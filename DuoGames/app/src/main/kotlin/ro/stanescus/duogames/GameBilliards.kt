package ro.stanescus.duogames

import kotlin.math.*
import kotlin.random.Random

/**
 * Biliard 8-ball (fără efecte). Masă 200x100, 6 buzunare. Mutări:
 *  - șut: unghi(0..719, pas 0,5°)*16 + putere(0..15)
 *  - plasare bilă albă (bilă în mână): 100000 + gx*1000 + gy (celule de 6 unități)
 * Reguli: grupe (pline 1–7 / ștrangulate 9–15), prima lovitură trebuie să fie în grupa proprie, faulturi → bilă în mână adversarului,
 * 8 introdusă înainte de a-ți epuiza grupa sau cu fault = pierzi.
 */
class Billiards(val seed: Long = 71L) : TurnGame() {
    override val id = "biliard"
    companion object {
        const val W = 200.0; const val H = 100.0; const val R = 3.2
        val POCKETS = arrayOf(doubleArrayOf(0.0, 0.0, 8.6), doubleArrayOf(100.0, -1.5, 7.4), doubleArrayOf(200.0, 0.0, 8.6), doubleArrayOf(0.0, 100.0, 8.6), doubleArrayOf(100.0, 101.5, 7.4), doubleArrayOf(200.0, 100.0, 8.6))
        const val DT = 1.0 / 120.0
        fun speedFor(p: Int) = 25.0 + p * 15.0
        fun group(b: Int) = if (b in 1..7) 0 else if (b in 9..15) 1 else -1
    }
    val world = World()
    val ball: Array<Body>
    val grp = intArrayOf(-1, -1)
    var inHand = true
    var breakShot = true
    var foul = false
    var lastFoulReason = ""
    var lastPocketed = ArrayList<Int>()
    var shots = 0
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    var endReason = ""
    init {
        world.decel = 21.0; world.bodyRest = 0.96; world.stopSpeed = 0.5
        val s = 8.0
        world.walls.add(Seg(s, 0.0, 100 - 6.5, 0.0, 0.78)); world.walls.add(Seg(100 + 6.5, 0.0, W - s, 0.0, 0.78))
        world.walls.add(Seg(s, H, 100 - 6.5, H, 0.78)); world.walls.add(Seg(100 + 6.5, H, W - s, H, 0.78))
        world.walls.add(Seg(0.0, s, 0.0, H - s, 0.78)); world.walls.add(Seg(W, s, W, H - s, 0.78))
        val list = ArrayList<Body>()
        for (i in 0..15) list.add(world.add(Body(i, 0.0, 0.0, R, 1.0)))
        ball = list.toTypedArray()
        rack(Rng(seed))
        ball[0].on = false      // la început: bila albă în mână în zona de start
    }
    private fun rack(r: Rng) {
        // triunghi cu vârful la (150,50); 8 în mijlocul rândului 3; colțurile: o plină, una ștrangulată
        val order = IntArray(15)
        val solids = (1..7).toMutableList(); val stripes = (9..15).toMutableList(); r.shuffle(solids); r.shuffle(stripes)
        val rest = ArrayList<Int>(); rest.addAll(solids.drop(1)); rest.addAll(stripes.drop(1)); r.shuffle(rest)
        // pozițiile în triunghi: index rând-poziție
        val pos = ArrayList<Pair<Int, Int>>(); for (row in 0..4) for (k in 0..row) pos.add(row to k)
        val corner1 = pos.indexOf(4 to 0); val corner2 = pos.indexOf(4 to 4); val center = pos.indexOf(2 to 1)
        order[corner1] = solids[0]; order[corner2] = stripes[0]; order[center] = 8
        var ri = 0
        for (i in 0 until 15) if (i != corner1 && i != corner2 && i != center) order[i] = rest[ri++]
        val dx = R * 2 * 0.8660254 + 0.02
        for (i in 0 until 15) { val (row, k) = pos[i]; val b = ball[order[i]]; b.x = 150.0 + row * dx; b.y = 50.0 + (k - row / 2.0) * (R * 2 + 0.02); b.on = true; b.vx = 0.0; b.vy = 0.0 }
    }
    override fun copy(): TurnGame {
        val g = Billiards(1)
        for (i in 0..15) ball[i].copyTo(g.ball[i])
        grp.copyInto(g.grp); g.inHand = inHand; g.breakShot = breakShot; g.foul = foul; g.lastFoulReason = lastFoulReason; g.lastPocketed = ArrayList(lastPocketed); g.shots = shots
        g.turn = turn; g.winner = winner; g.endReason = endReason; return g
    }
    fun remaining(g: Int): Int { var n = 0; for (b in 1..15) if (ball[b].on && group(b) == g) n++; return n }
    private fun overlaps(x: Double, y: Double): Boolean { for (b in 1..15) if (ball[b].on && hypot(ball[b].x - x, ball[b].y - y) < 2 * R + 0.2) return true; return false }
    private fun placeOk(x: Double, y: Double): Boolean {
        if (x < R + 0.5 || x > W - R - 0.5 || y < R + 0.5 || y > H - R - 0.5) return false
        if (breakShot && x > 50.0) return false
        return !overlaps(x, y)
    }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        if (inHand) {
            val l = ArrayList<Int>()
            for (gx in 0..33) for (gy in 0..16) { val x = gx * 6.0 + 3.0 - 0.0; val y = gy * 6.0 + 2.0; if (placeOk(x, y)) l.add(100000 + gx * 1000 + gy) }
            if (l.isEmpty()) l.add(100000 + 5 * 1000 + 8)
            return l.toIntArray()
        }
        val l = IntArray(720 * 16); var k = 0
        for (a in 0 until 720) for (p in 0 until 16) l[k++] = a * 16 + p
        return l
    }
    override fun legal(): IntArray = moves()
    fun placement(m: Int): Pair<Double, Double> = ((m - 100000) / 1000) * 6.0 + 3.0 to ((m - 100000) % 1000) * 6.0 + 2.0
    fun placeAt(x: Double, y: Double) { val b = ball[0]; b.x = x; b.y = y; b.vx = 0.0; b.vy = 0.0; b.on = true }
    private fun mustHit(p: Int): Int = if (grp[p] < 0) -1 else if (remaining(grp[p]) == 0) 8 else grp[p]   // -1 = oricare ≠ 8
    // rezultatul ultimei simulări (pentru UI/animații)
    var firstContact = -1; private var railAfter = false
    private fun simulate(): ArrayList<Int> {
        firstContact = -1; railAfter = false
        val pocketed = ArrayList<Int>()
        world.onBody = { a, b -> if (firstContact < 0 && (a.id == 0 || b.id == 0)) firstContact = if (a.id == 0) b.id else a.id }
        world.onWall = { _, _ -> if (firstContact >= 0) railAfter = true }
        var k = 0
        while (k < 4200 && world.moving()) {
            world.step(DT); k++
            for (b in ball) if (b.on) for (p in POCKETS) if (hypot(b.x - p[0], b.y - p[1]) < p[2]) { b.on = false; b.vx = 0.0; b.vy = 0.0; pocketed.add(b.id); break }
            // bile ieșite din masă (siguranță)
            for (b in ball) if (b.on && (b.x < -5 || b.x > W + 5 || b.y < -5 || b.y > H + 5)) { b.on = false; pocketed.add(b.id) }
        }
        world.onBody = null; world.onWall = null
        return pocketed
    }
    override fun play(m: Int) {
        if (m >= 100000) { val (x, y) = placement(m); placeAt(x, y); inHand = false; return }
        shots++
        val a = (m / 16) * Math.PI / 360.0; val v = speedFor(m % 16)
        val c = ball[0]; c.vx = cos(a) * v; c.vy = sin(a) * v
        val pk = simulate(); lastPocketed = pk
        val me = turn; val other = 1 - me
        var foulNow = false; var reason = ""
        val cueScratch = 0 in pk
        if (cueScratch) { foulNow = true; reason = "Bila albă a căzut" }
        val need = mustHit(me)
        if (firstContact < 0) { foulNow = true; reason = "Nicio bilă atinsă" }
        else if (need == 8 && firstContact != 8) { foulNow = true; reason = "Trebuia lovită bila 8" }
        else if (need >= 0 && need != 8 && group(firstContact) != need) { foulNow = true; reason = "Bilă greșită lovită prima" }
        else if (need == -1 && firstContact == 8) { foulNow = true; reason = "Bila 8 lovită prima" }
        val objPk = pk.filter { it != 0 }
        if (!foulNow && firstContact >= 0 && objPk.isEmpty() && !railAfter) { foulNow = true; reason = "Nicio bilă nu a atins banda" }
        // 8 introdusă
        if (8 in pk) {
            if (breakShot) { // respotare
                val b = ball[8]; b.x = 150.0; b.y = 50.0; b.on = true; b.vx = 0.0; b.vy = 0.0
                if (overlaps(150.0, 50.0).let { false }) {}
            } else {
                val legit = !foulNow && need == 8
                winner = if (legit) me else other; endReason = if (legit) "A introdus bila 8" else "Bila 8 introdusă greșit"; foul = foulNow; lastFoulReason = reason; return
            }
        }
        // asignare grupe
        var keep = false
        if (!foulNow) {
            if (grp[me] < 0 && !breakShot) {
                val first = objPk.firstOrNull { it != 8 && group(it) >= 0 }
                if (first != null) { grp[me] = group(first); grp[other] = 1 - group(first) }
            }
            if (grp[me] >= 0) keep = objPk.any { group(it) == grp[me] }
            else keep = objPk.any { it != 8 } && breakShot       // spargere: continuă dacă a băgat ceva
        }
        // bile adversarului introduse: rămân introduse
        foul = foulNow; lastFoulReason = reason
        breakShot = false
        if (foulNow) { inHand = true; if (cueScratch) ball[0].on = false else ball[0].on = true; turn = other; if (!ball[0].on) {} else { /* albă rămâne unde s-a oprit, dar adversarul o poate muta */ } }
        else { if (!keep) turn = other; inHand = false }
        if (foulNow) { ball[0].on = false }   // bilă în mână: va fi plasată
        if (shots > 400) winner = if (remaining(0).let { grp[0] }.let { true }) { if (grp[0] >= 0 && grp[1] >= 0) (if (remaining(grp[0]) <= remaining(grp[1])) 0 else 1) else DRAWN } else DRAWN
    }
    override fun eval(p: Int): Int {
        if (grp[p] < 0) return 0
        return (remaining(grp[1 - p]) - remaining(grp[p])) * 20
    }
    /** AI: eșantionează lovituri țintite spre buzunare + o pornire de siguranță. */
    override fun aiMove(level: Int, r: Random): Int? {
        if (winner != ONGOING) return null
        if (inHand) {
            val ms = moves(); if (level == 0) return ms[r.nextInt(ms.size)]
            // alege o poziție bună: aproape de o țintă cu linie liberă
            var best = ms[0]; var bv = -1e9
            val sample = ms.toList().shuffled(r).take(40 + level * 25)
            for (c in sample) { val (x, y) = placement(c); var v = 0.0
                val targets = targetsFor(turn)
                for (t in targets) { val b = ball[t]; val d = hypot(b.x - x, b.y - y); v += 100.0 / (d + 10) }
                v += r.nextDouble() * 2
                if (v > bv) { bv = v; best = c } }
            return best
        }
        val me = turn
        val targets = targetsFor(me)
        val sims = intArrayOf(3, 10, 24, 48)[level]
        val sigma = doubleArrayOf(4.5, 1.8, 0.5, 0.12)[level] * Math.PI / 180.0
        val cue = ball[0]
        data class Cand(val a: Double, val p: Int)
        val cands = ArrayList<Cand>()
        for (t in targets) { val tb = ball[t]
            for (pk in POCKETS) {
                val px = pk[0] + (if (pk[0] == 0.0) 3.0 else if (pk[0] == W) -3.0 else 0.0); val py = pk[1] + (if (pk[1] <= 0.0) 3.0 else if (pk[1] >= H) -3.0 else 0.0)
                val dx = px - tb.x; val dy = py - tb.y; val dl = hypot(dx, dy); if (dl < 1e-6) continue
                val gx = tb.x - dx / dl * 2 * R; val gy = tb.y - dy / dl * 2 * R
                val cx = gx - cue.x; val cy = gy - cue.y; val cl = hypot(cx, cy); if (cl < 1e-6) continue
                val cut = (cx * dx + cy * dy) / (cl * dl); if (cut < 0.25) continue
                // linie liberă către poziția „fantomă”
                var blocked = false
                for (o in 1..15) if (o != t && ball[o].on) { val d = distSeg(cue.x, cue.y, gx, gy, ball[o].x, ball[o].y); if (d < 2 * R - 0.3) { blocked = true; break } }
                if (blocked) continue
                val dist = cl + dl
                val need = sqrt(2 * 21.0 * dist * 1.25) + 8.0
                val pw = ((need - 25.0) / 15.0).roundToInt().coerceIn(0, 15)
                cands.add(Cand(atan2(cy, cx), pw))
            } }
        val scored = ArrayList<Pair<Double, Int>>()
        val tried = cands.shuffled(r).take(sims)
        for (c in tried) {
            val ang = c.a + r.nextGaussian() * sigma
            val idx = Math.round(((ang % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI) / (Math.PI / 360.0)).toInt() % 720
            val pw = (c.p + (if (level < 2) r.nextInt(3) - 1 else 0)).coerceIn(0, 15)
            val mv = idx * 16 + pw
            scored.add(rate(mv, me) to mv)
        }
        // lovituri de siguranță / aleatorii
        val extra = if (tried.isEmpty()) sims.coerceAtLeast(6) else 2
        for (k in 0 until extra) { val mv = r.nextInt(720) * 16 + (3 + r.nextInt(8)); scored.add(rate(mv, me) to mv) }
        // preferă lovitura cu cel mai bun scor; la egal, aleator
        return scored.maxByOrNull { it.first + r.nextDouble() * 0.5 }!!.second
    }
    private fun Random.nextGaussian(): Double { var u = 0.0; var v = 0.0; while (u == 0.0) u = nextDouble(); while (v == 0.0) v = nextDouble(); return sqrt(-2.0 * ln(u)) * cos(2.0 * Math.PI * v) }
    private fun targetsFor(p: Int): List<Int> {
        val need = mustHit(p)
        return when { need == 8 -> listOf(8).filter { ball[8].on }; need >= 0 -> (1..15).filter { ball[it].on && group(it) == need }; else -> (1..15).filter { ball[it].on && it != 8 } }
    }
    private fun distSeg(x1: Double, y1: Double, x2: Double, y2: Double, px: Double, py: Double): Double {
        val ex = x2 - x1; val ey = y2 - y1; val l2 = ex * ex + ey * ey; var t = if (l2 > 0) ((px - x1) * ex + (py - y1) * ey) / l2 else 0.0; t = t.coerceIn(0.0, 1.0)
        return hypot(px - (x1 + ex * t), py - (y1 + ey * t))
    }
    private fun rate(mv: Int, me: Int): Double {
        val g = copy() as Billiards; g.play(mv)
        if (g.winner == me) return 1000.0; if (g.winner == 1 - me) return -1000.0
        var s = 0.0
        val mine = if (grp[me] >= 0) grp[me] else -1
        for (b in g.lastPocketed) { if (b == 0) s -= 60.0 else if (b == 8) s -= 500.0 else if (mine >= 0) s += if (group(b) == mine) 40.0 else -25.0 else s += 20.0 }
        if (g.foul) s -= 70.0
        if (g.turn == me && !g.foul) s += 15.0
        // bonus: bila albă rămâne în centru
        val c = g.ball[0]; if (c.on) s -= abs(c.x - 100) * 0.01
        return s
    }
}
