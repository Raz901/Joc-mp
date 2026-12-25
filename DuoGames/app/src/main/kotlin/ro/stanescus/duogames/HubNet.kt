package ro.stanescus.duogames

import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.LinkedBlockingQueue

const val APP_VER = "1.0.16"
const val HUB_URL = "https://duogames-hub.stanescuraz.workers.dev"

/** JSON minimal (doar ce trimite hub-ul): obiecte, liste, șiruri, numere, true/false/null. */
object MiniJson {
    fun parse(s: String): Any? { val p = P(s); val v = p.value(); return v }
    fun quote(s: String): String { val b = StringBuilder("\""); for (c in s) when { c == '"' -> b.append("\\\""); c == '\\' -> b.append("\\\\"); c < ' ' -> b.append(' '); else -> b.append(c) }; return b.append('"').toString() }
    private class P(val s: String) {
        var i = 0
        fun ws() { while (i < s.length && s[i].isWhitespace()) i++ }
        fun value(): Any? {
            ws(); if (i >= s.length) return null
            return when (s[i]) {
                '{' -> { i++; val m = HashMap<String, Any?>(); ws(); if (s[i] == '}') { i++; return m }
                    while (true) { ws(); val k = str(); ws(); i++; m[k] = value(); ws(); if (s[i] == ',') { i++; continue }; i++; break }; m }
                '[' -> { i++; val l = ArrayList<Any?>(); ws(); if (s[i] == ']') { i++; return l }
                    while (true) { l.add(value()); ws(); if (s[i] == ',') { i++; continue }; i++; break }; l }
                '"' -> str()
                't' -> { i += 4; true }
                'f' -> { i += 5; false }
                'n' -> { i += 4; null }
                else -> { val st = i; while (i < s.length && (s[i].isDigit() || s[i] == '-' || s[i] == '.' || s[i] == 'e' || s[i] == 'E' || s[i] == '+')) i++; s.substring(st, i).toDouble() }
            }
        }
        fun str(): String {
            i++; val b = StringBuilder()
            while (s[i] != '"') {
                if (s[i] == '\\') { i++; when (s[i]) { 'n' -> b.append('\n'); 't' -> b.append('\t'); 'u' -> { b.append(s.substring(i + 1, i + 5).toInt(16).toChar()); i += 4 }; else -> b.append(s[i]) } } else b.append(s[i])
                i++
            }
            i++; return b.toString()
        }
    }
}

class OnlinePlayer(val id: String, val name: String, val busy: Boolean)
class Invite(val iid: Int, val from: String, val name: String, val game: String, val variant: String)
class HubStart(val room: Int, val seat: Int, val game: String, val variant: String, val seed: Long, val me: String, val opp: String)

/** Legătura de joc prin hub: mutările se trimit în ordine (cu număr de secvență), cele primite vin prin sondajul hub-ului. */
class HttpLink(private val hub: HubClient, val room: Int, override val seat: Int) : NetLink {
    private val inQ = ConcurrentLinkedQueue<Int>()
    private val outQ = LinkedBlockingQueue<IntArray>()
    @Volatile private var open = true
    private var n = 0
    override val alive: Boolean get() = open || inQ.isNotEmpty()
    init {
        Thread {
            try {
                while (open || outQ.isNotEmpty()) {
                    val x = outQ.poll(500, java.util.concurrent.TimeUnit.MILLISECONDS) ?: continue
                    var tries = 0
                    while (tries < 40) { val r = hub.post("/move", "{\"id\":\"${hub.id}\",\"room\":$room,\"m\":${x[0]},\"n\":${x[1]}}"); if (r != null && r["ok"] == true) break; if (r != null && r["err"] == "room") break; tries++; Thread.sleep(1000) }
                }
            } catch (e: Throwable) { }
        }.also { it.isDaemon = true }.start()
    }
    fun deliver(m: Int) { inQ.add(m) }
    fun remoteEnded() { open = false }
    override fun send(m: Int) { n++; outQ.add(intArrayOf(m, n)) }
    override fun poll(): Int? = inQ.poll()
    override fun close() {
        if (!open) return
        open = false; hub.links.remove(room)
        Thread { hub.post("/leave", "{\"id\":\"${hub.id}\"}") }.also { it.isDaemon = true }.start()
    }
}

/** Clientul hub-ului online: prezență, lista de jucători, invitații. Rulează un fir de sondaj lung. */
class HubClient(val base: String, val id: String, @Volatile var name: String) {
    @Volatile var running = false
    @Volatile var connected = false
    @Volatile var players: List<OnlinePlayer> = emptyList()
    val invites = CopyOnWriteArrayList<Invite>()
    @Volatile var notice: String? = null
    @Volatile var err: String = ""
    @Volatile var raw: String = ""
    @Volatile var sentIid = -1
    @Volatile var sentTo = ""
    var onChange: () -> Unit = {}
    var onStart: (HubStart, HttpLink) -> Unit = { _, _ -> }
    internal val links = ConcurrentHashMap<Int, HttpLink>()
    private var ack = 0
    private var thread: Thread? = null

    @Synchronized fun start() {
        if (running) return
        running = true; ack = 0
        thread = Thread { loop() }.also { it.isDaemon = true; it.start() }
    }

    fun stop() {
        if (!running) return
        running = false; connected = false; players = emptyList(); invites.clear(); sentIid = -1
        for (l in links.values) l.remoteEnded(); links.clear()
        Thread { post("/bye", "{\"id\":\"$id\"}") }.also { it.isDaemon = true }.start()
        changed()
    }

    private fun changed() { try { onChange() } catch (e: Throwable) { } }

    fun post(path: String, json: String): Map<String, Any?>? {
        return try {
            val c = URL(base + path).openConnection() as HttpURLConnection
            c.requestMethod = "POST"; c.connectTimeout = 8000; c.readTimeout = 12000; c.doOutput = true
            c.setRequestProperty("content-type", "application/json")
            c.outputStream.use { it.write(json.toByteArray()) }
            val code = c.responseCode
            val txt = (if (code in 200..299) c.inputStream else c.errorStream).bufferedReader().use { it.readText() }
            raw = "$code " + txt.take(60)
            if (code !in 200..299 && code != 401) err = "HTTP $code"
            @Suppress("UNCHECKED_CAST") (MiniJson.parse(txt) as? Map<String, Any?>)
        } catch (e: Throwable) { err = e.javaClass.simpleName + ": " + (e.message ?: ""); null }
    }

    private fun get(path: String, readMs: Int): Map<String, Any?>? {
        return try {
            val c = URL(base + path).openConnection() as HttpURLConnection
            c.connectTimeout = 8000; c.readTimeout = readMs
            val code = c.responseCode
            val txt = (if (code in 200..299) c.inputStream else c.errorStream).bufferedReader().use { it.readText() }
            if (code !in 200..299 && code != 401) err = "HTTP $code"
            @Suppress("UNCHECKED_CAST") (MiniJson.parse(txt) as? Map<String, Any?>)
        } catch (e: Throwable) { err = e.javaClass.simpleName + ": " + (e.message ?: ""); null }
    }

    private fun hello(): Boolean { val r = post("/hello", "{\"id\":\"$id\",\"name\":${MiniJson.quote(name)}}"); return r != null && r["ok"] == true }

    private fun loop() {
        var registered = false; var fails = 0
        while (running) {
            if (!registered) {
                if (hello()) { registered = true; ack = 0; fails = 0; connected = true; changed() } else { if (connected) { connected = false; changed() }; sleep(2000 + 1000L * minOf(fails++, 4)); continue }
            }
            val r = get("/poll?id=$id&ack=$ack", 30000)
            if (!running) break
            if (r == null) { fails++; if (connected && fails >= 2) { connected = false; changed() }; sleep(1500); if (fails >= 3) registered = false; continue }
            if (r["ok"] != true) { registered = false; continue }
            fails = 0; if (!connected) { connected = true }
            var ch = false
            @Suppress("UNCHECKED_CAST") val ev = (r["ev"] as? List<Map<String, Any?>>) ?: emptyList()
            for (e in ev) {
                val s = (e["s"] as? Double)?.toInt() ?: continue
                if (s <= ack) continue
                ack = s; ch = true
                when (e["t"]) {
                    "invite" -> { val iid = (e["iid"] as Double).toInt(); invites.removeAll { it.iid == iid }; invites.add(Invite(iid, e["from"] as String, e["name"] as String, e["game"] as String, (e["variant"] as? String) ?: "")) }
                    "invite_gone" -> { val iid = (e["iid"] as Double).toInt(); invites.removeAll { it.iid == iid } }
                    "declined" -> { notice = (e["name"] as? String ?: "Jucătorul") + " a refuzat invitația."; sentIid = -1 }
                    "start" -> { val hs = HubStart((e["room"] as Double).toInt(), (e["seat"] as Double).toInt(), e["game"] as String, (e["variant"] as? String) ?: "", (e["seed"] as Double).toLong(), e["me"] as String, e["opp"] as String)
                        invites.clear(); sentIid = -1; val l = HttpLink(this, hs.room, hs.seat); links[hs.room] = l; try { onStart(hs, l) } catch (x: Throwable) { } }
                    "move" -> links[(e["room"] as Double).toInt()]?.deliver((e["m"] as Double).toInt())
                    "end" -> { val l = links.remove((e["room"] as Double).toInt()); l?.remoteEnded() }
                }
            }
            @Suppress("UNCHECKED_CAST") val on = (r["online"] as? List<Map<String, Any?>>) ?: emptyList()
            val np = on.map { OnlinePlayer(it["id"] as String, it["name"] as String, it["st"] == "game") }
            if (np.size != players.size || np.indices.any { np[it].id != players[it].id || np[it].busy != players[it].busy || np[it].name != players[it].name }) { players = np; ch = true }
            if (ch) changed()
        }
    }

    private fun sleep(ms: Long) { try { Thread.sleep(ms) } catch (e: Throwable) { } }

    /** Trimite o invitație; returnează false dacă jucătorul nu mai e disponibil. */
    /** Apelată din interfață: rețeaua nu are voie pe firul principal, deci rulează pe un fir separat. */
    fun invite(to: OnlinePlayer, game: String, variant: String) { Thread { inviteSync(to, game, variant) }.also { it.isDaemon = true }.start() }
    fun inviteSync(to: OnlinePlayer, game: String, variant: String): Boolean {
        notice = null
        val body = "{\"id\":\"$id\",\"to\":${MiniJson.quote(to.id)},\"game\":${MiniJson.quote(game)},\"variant\":${MiniJson.quote(variant)}}"
        var r = post("/invite", body)
        if (r != null && r["err"] == "hello") { hello(); r = post("/invite", body) }
        if (r != null && r["ok"] == true) { sentIid = (r["iid"] as Double).toInt(); sentTo = to.name; changed(); return true }
        notice = when {
            r == null -> "Nu pot contacta serverul ($err). Verifică internetul."
            r["err"] == "busy" -> "${to.name} este într-un joc."
            else -> "${to.name} nu mai e conectat. Lista se actualizează; încearcă din nou. [v$APP_VER · $raw]"
        }
        changed(); return false
    }
    fun rename(n: String) { name = n; if (running) Thread { hello() }.also { it.isDaemon = true }.start() }
    fun cancelInvite() { val i = sentIid; sentIid = -1; if (i >= 0) Thread { post("/cancel", "{\"id\":\"$id\",\"iid\":$i}") }.also { it.isDaemon = true }.start(); changed() }
    fun respond(inv: Invite, yes: Boolean) { invites.remove(inv); changed(); Thread { post("/respond", "{\"id\":\"$id\",\"iid\":${inv.iid},\"yes\":$yes}") }.also { it.isDaemon = true }.start() }
}

fun randomOnlineId(): String { val a = "abcdefghijklmnopqrstuvwxyz0123456789"; val r = java.security.SecureRandom(); return (1..20).map { a[r.nextInt(a.length)] }.joinToString("") }
