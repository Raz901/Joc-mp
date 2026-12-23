package ro.stanescus.duogames

import java.util.concurrent.ConcurrentHashMap

/** Imagini reprezentative pentru plăcuțele din meniu: o scenă desenată de vizualizarea jocului, după câteva mutări. Kotlin pur. */
object Preview {
    const val S = 300f
    val cache = ConcurrentHashMap<String, List<Op>>()

    fun ops(e: Entry): List<Op> = cache.getOrPut(e.id) { try { build(e) } catch (t: Throwable) { emptyList() } }

    private fun build(e: Entry): List<Op> {
        val sc = Scene()
        if (e.realtime) {
            val g = e.rt!!(); val c = Ctx(); c.mode = 0; c.names = arrayOf("A", "B")
            val v = e.rtView!!(g, c); v.W = S; v.H = S
            for (i in 0 until 70) g.step(1.0 / 60)
            v.draw(sc)
        } else {
            val s = Session(e, e.variants.firstOrNull() ?: "", 7L, 1, 0, "A", "B", false); s.minThink = 0f
            var k = 0
            val maxPly = if (e.id == "nim" || e.id == "nimrev" || e.id == "chomp") 1 else 6
            while (k < maxPly && s.game.winner == ONGOING) {
                val l = s.game.legal(); if (l.isEmpty() || (l.size == 1 && l[0] == PASS)) break
                s.applyMove(l[(k * 7 + 3) % l.size]); k++
            }
            s.ctx.peekAll = true; s.view.W = S; s.view.H = S
            s.view.draw(sc)
        }
        return ArrayList(sc.ops)
    }
}
