package ro.stanescus.duogames

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.concurrent.ConcurrentLinkedQueue

/** Legătura cu adversarul la distanță: trimite/primește mutări (numere întregi). Kotlin pur, testabil. */
interface NetLink {
    /** Locul meu: 0 = gazda (primul), 1 = oaspetele. */
    val seat: Int
    /** false după ce conexiunea s-a întrerupt și toate mutările primite au fost consumate. */
    val alive: Boolean
    fun send(m: Int)
    fun poll(): Int?
    fun close()
}

/** Datele partidei stabilite la strângerea de mână. */
class NetStart(val id: String, val variant: String, val seed: Long, val n0: String, val n1: String, val seat: Int)

/** Legătură peste fluxuri (Bluetooth RFCOMM sau, în teste, fluxuri în memorie). Linii de text: „M<număr>”. */
class StreamLink(override val seat: Int, private val reader: BufferedReader, private val out: OutputStream, private val closer: () -> Unit = {}) : NetLink {
    private val q = ConcurrentLinkedQueue<Int>()
    @Volatile private var open = true
    override val alive: Boolean get() = open || q.isNotEmpty()

    fun start(): StreamLink {
        Thread {
            try {
                while (true) {
                    val l = reader.readLine() ?: break
                    if (l.length > 1 && l[0] == 'M') { val v = l.substring(1).toIntOrNull(); if (v != null) q.add(v) }
                    else if (l == "Q") break
                }
            } catch (e: Throwable) { }
            open = false
        }.also { it.isDaemon = true }.start()
        return this
    }

    override fun send(m: Int) {
        try { synchronized(out) { out.write(("M$m\n").toByteArray()); out.flush() } } catch (e: Throwable) { open = false }
    }

    override fun poll(): Int? = q.poll()

    override fun close() {
        open = false
        try { synchronized(out) { out.write("Q\n".toByteArray()); out.flush() } } catch (e: Throwable) { }
        try { closer() } catch (e: Throwable) { }
    }
}

object Net {
    private fun clean(s: String) = s.replace('|', ' ').replace('\n', ' ').trim()

    /** Gazda: trimite jocul ales și primește numele oaspetelui. */
    fun hostHandshake(r: BufferedReader, out: OutputStream, id: String, variant: String, seed: Long, name: String): NetStart? {
        val n = clean(name).ifEmpty { "Jucător 1" }
        out.write("H|$id|${clean(variant)}|$seed|$n\n".toByteArray()); out.flush()
        val p = (r.readLine() ?: return null).split('|')
        if (p.size < 2 || p[0] != "N") return null
        return NetStart(id, variant, seed, n, p[1].ifEmpty { "Jucător 2" }, 0)
    }

    /** Oaspetele: primește jocul gazdei (doar jocuri pe rând cunoscute) și răspunde cu numele lui. */
    fun guestHandshake(r: BufferedReader, out: OutputStream, name: String): NetStart? {
        val p = (r.readLine() ?: return null).split('|')
        if (p.size < 5 || p[0] != "H") return null
        val e = Registry.find(p[1]) ?: return null
        if (e.turn == null) return null
        val seed = p[3].toLongOrNull() ?: return null
        val n = clean(name).ifEmpty { "Jucător 2" }
        out.write("N|$n\n".toByteArray()); out.flush()
        return NetStart(p[1], p[2], seed, p[4].ifEmpty { "Jucător 1" }, n, 1)
    }

    fun reader(i: InputStream) = BufferedReader(InputStreamReader(i, Charsets.UTF_8))
}
