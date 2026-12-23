package ro.stanescus.duogames

import kotlin.math.*
import kotlin.random.Random

private fun Random.gauss(): Double { var u = 0.0; var v = 0.0; while (u == 0.0) u = nextDouble(); while (v == 0.0) v = nextDouble(); return sqrt(-2.0 * ln(u)) * cos(2.0 * PI * v) }

// ======================================================================= Mini Golf
class GolfHole(val tee: DoubleArray, val cup: DoubleArray, val par: Int, val walls: List<Seg>, val bumpers: List<DoubleArray>, val sand: List<DoubleArray>)

/** 6 gropi pe un teren 100x160. Mutare = unghi(0..359)*20 + putere(0..19). Loviturile alternează; cine a terminat nu mai joacă. */
class MiniGolf(val holesCount: Int = 6) : TurnGame() {
    override val id = "golf"
    override fun scoreStrings(): Array<String>? = arrayOf("${total(0)}", "${total(1)}")
    companion object {
        const val W = 100.0; const val H = 160.0; const val R = 1.7; const val CUP = 3.4; const val MAXS = 7
        fun speed(p: Int) = 14.0 + p * 6.3
        private fun box(x0: Double, y0: Double, x1: Double, y1: Double) = rectWalls(x0, y0, x1, y1, 0.75)
        val HOLES: List<GolfHole> = listOf(
            GolfHole(doubleArrayOf(50.0, 140.0), doubleArrayOf(50.0, 22.0), 2, box(28.0, 8.0, 72.0, 152.0), emptyList(), emptyList()),
            GolfHole(doubleArrayOf(20.0, 142.0), doubleArrayOf(82.0, 22.0), 3,
                listOf(Seg(8.0, 150.0, 8.0, 80.0, .75), Seg(8.0, 80.0, 28.0, 80.0, .75), Seg(28.0, 80.0, 28.0, 126.0, .75), Seg(28.0, 126.0, 40.0, 126.0, .75), Seg(8.0, 150.0, 40.0, 150.0, .75), Seg(40.0, 150.0, 40.0, 126.0, .75)) +
                listOf(Seg(28.0, 80.0, 28.0, 10.0, .75), Seg(28.0, 10.0, 92.0, 10.0, .75), Seg(92.0, 10.0, 92.0, 80.0, .75), Seg(92.0, 80.0, 72.0, 80.0, .75), Seg(72.0, 80.0, 72.0, 40.0, .75), Seg(72.0, 40.0, 28.0, 40.0, .75)).let { emptyList() } +
                listOf(Seg(8.0, 80.0, 8.0, 10.0, .75), Seg(8.0, 10.0, 92.0, 10.0, .75), Seg(92.0, 10.0, 92.0, 80.0, .75), Seg(92.0, 80.0, 28.0, 80.0, .75)), emptyList(), emptyList()),
            GolfHole(doubleArrayOf(50.0, 144.0), doubleArrayOf(50.0, 18.0), 3, box(10.0, 8.0, 90.0, 152.0), listOf(doubleArrayOf(34.0, 100.0, 6.0), doubleArrayOf(66.0, 100.0, 6.0), doubleArrayOf(50.0, 70.0, 7.0), doubleArrayOf(30.0, 44.0, 5.0), doubleArrayOf(70.0, 44.0, 5.0)), emptyList()),
            GolfHole(doubleArrayOf(24.0, 144.0), doubleArrayOf(76.0, 20.0), 3, box(10.0, 8.0, 90.0, 152.0) + listOf(Seg(10.0, 96.0, 62.0, 96.0, .75)), emptyList(), listOf(doubleArrayOf(40.0, 50.0, 60.0, 82.0))),
            GolfHole(doubleArrayOf(50.0, 144.0), doubleArrayOf(50.0, 18.0), 4, box(14.0, 8.0, 86.0, 152.0) + listOf(Seg(14.0, 112.0, 62.0, 112.0, .75), Seg(38.0, 72.0, 86.0, 72.0, .75)), listOf(doubleArrayOf(50.0, 40.0, 5.0)), emptyList()),
            GolfHole(doubleArrayOf(50.0, 144.0), doubleArrayOf(50.0, 18.0), 3, box(10.0, 8.0, 90.0, 152.0) + listOf(Seg(34.0, 100.0, 66.0, 100.0, .75), Seg(34.0, 100.0, 34.0, 60.0, .75), Seg(66.0, 100.0, 66.0, 60.0, .75), Seg(34.0, 60.0, 66.0, 60.0, .75)), listOf(doubleArrayOf(24.0, 34.0, 4.0), doubleArrayOf(76.0, 34.0, 4.0)), listOf(doubleArrayOf(30.0, 28.0, 70.0, 40.0)))
        )
    }
    val world = World()
    val ball = Array(2) { Body(it, 0.0, 0.0, R, 1.0) }
    val strokes = Array(2) { IntArray(holesCount) }
    val holed = BooleanArray(2)
    var hole = 0
    var lastTurnOrder = 0
    var cupHit = -1
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init { world.decel = 18.0; world.bodyRest = 0.9; world.stopSpeed = 0.6; world.bodies.add(ball[0]); world.bodies.add(ball[1]); loadHole() }
    val cur get() = HOLES[hole % HOLES.size]
    private fun loadHole() {
        val h = cur
        world.walls.clear(); world.walls.addAll(h.walls)
        while (world.bodies.size > 2) world.bodies.removeAt(world.bodies.size - 1)
        var id = 10; for (b in h.bumpers) world.bodies.add(Body(id++, b[0], b[1], b[2], 1.0, true))
        world.frictionAt = { x, y -> var m = 1.0; for (s in h.sand) if (x in s[0]..s[2] && y in s[1]..s[3]) m = 5.0; m }
        for (p in 0..1) { ball[p].x = h.tee[0]; ball[p].y = h.tee[1]; ball[p].vx = 0.0; ball[p].vy = 0.0; ball[p].on = true; holed[p] = false }
    }
    override fun copy(): TurnGame {
        val g = MiniGolf(holesCount); g.hole = hole; g.loadHole()
        for (p in 0..1) { ball[p].copyTo(g.ball[p]); strokes[p].copyInto(g.strokes[p]) }
        holed.copyInto(g.holed); g.turn = turn; g.winner = winner; g.cupHit = cupHit; return g
    }
    fun total(p: Int) = (0..hole.coerceAtMost(holesCount - 1)).sumOf { strokes[p][it] }
    override fun moves(): IntArray { if (winner != ONGOING) return IntArray(0); val l = IntArray(360 * 20); var k = 0; for (a in 0 until 360) for (p in 0 until 20) l[k++] = a * 20 + p; return l }
    private fun sim(p: Int, m: Int): Boolean {
        val b = ball[p]; val a = (m / 20) * PI / 180.0; val v = speed(m % 20)
        // celelalte bile nu interacționează: doar bila p este în lumea cu bumperi
        val other = ball[1 - p]; val savedOn = other.on; other.on = false
        b.vx = cos(a) * v; b.vy = sin(a) * v
        var k = 0; var sunk = false
        val cup = cur.cup
        while (k < 3600 && world.moving()) {
            world.step(1.0 / 120); k++
            val d = hypot(b.x - cup[0], b.y - cup[1])
            if (d < CUP && b.speed() < 75.0) { sunk = true; break }
            if (d < CUP * 2.2 && b.speed() < 40.0) { // atracție ușoară în gaură
                val pull = 0.6; b.vx += (cup[0] - b.x) / max(d, 0.1) * pull; b.vy += (cup[1] - b.y) / max(d, 0.1) * pull }
        }
        if (sunk) { b.vx = 0.0; b.vy = 0.0; b.x = cup[0]; b.y = cup[1] }
        other.on = savedOn
        return sunk
    }
    override fun play(m: Int) {
        val p = turn; strokes[p][hole]++
        val sunk = sim(p, m)
        if (sunk) holed[p] = true else if (strokes[p][hole] >= MAXS) { holed[p] = true; strokes[p][hole] = MAXS }
        endTurn()
    }
    private fun endTurn() {
        if (holed[0] && holed[1]) {
            if (hole + 1 >= holesCount) { val a = total(0); val b = total(1); winner = if (a < b) 0 else if (b < a) 1 else DRAWN; return }
            val first = if (strokes[0][hole] <= strokes[1][hole]) 0 else 1     // cine a avut mai puține lovituri începe
            hole++; loadHole(); turn = first; return
        }
        val o = 1 - turn
        turn = if (!holed[o]) o else turn
    }
    // ------- AI: eșantionare + câmp de distanță (BFS) până la gaură
    private var field: DoubleArray? = null; private var fieldHole = -1
    private fun distField(): DoubleArray {
        if (field != null && fieldHole == hole) return field!!
        val g = 2.0; val nx = (W / g).toInt(); val ny = (H / g).toInt(); val d = DoubleArray(nx * ny) { 1e9 }
        fun blocked(x: Double, y: Double): Boolean {
            for (w in cur.walls) { val ex = w.x2 - w.x1; val ey = w.y2 - w.y1; val l2 = ex * ex + ey * ey; var t = ((x - w.x1) * ex + (y - w.y1) * ey) / l2; t = t.coerceIn(0.0, 1.0); if (hypot(x - (w.x1 + ex * t), y - (w.y1 + ey * t)) < R + 0.8) return true }
            for (b in cur.bumpers) if (hypot(x - b[0], y - b[1]) < b[2] + R + 0.5) return true
            return false
        }
        val q = ArrayDeque<Int>(); val sx = (cur.cup[0] / g).toInt(); val sy = (cur.cup[1] / g).toInt(); d[sy * nx + sx] = 0.0; q.add(sy * nx + sx)
        while (q.isNotEmpty()) { val c = q.removeFirst(); val cx = c % nx; val cy = c / nx
            for (dx in -1..1) for (dy in -1..1) { if (dx == 0 && dy == 0) continue; val x = cx + dx; val y = cy + dy; if (x !in 0 until nx || y !in 0 until ny) continue
                val nd = d[c] + hypot(dx.toDouble(), dy.toDouble()) * g; if (nd < d[y * nx + x] && !blocked(x * g + g / 2, y * g + g / 2)) { d[y * nx + x] = nd; q.add(y * nx + x) } } }
        field = d; fieldHole = hole; return d
    }
    private fun fieldAt(x: Double, y: Double): Double { val f = distField(); val g = 2.0; val nx = (W / g).toInt(); val ny = (H / g).toInt(); val cx = (x / g).toInt().coerceIn(0, nx - 1); val cy = (y / g).toInt().coerceIn(0, ny - 1); return f[cy * nx + cx] }
    override fun aiMove(level: Int, r: Random): Int? {
        val p = turn; val b = ball[p]
        val n = intArrayOf(10, 40, 110, 260)[level]
        val sigma = doubleArrayOf(7.0, 3.0, 0.9, 0.2)[level]
        var best = 0; var bv = 1e18
        val sx = b.x; val sy = b.y
        // direct la gaură + unghiuri eșantionate + unghiuri spre nodurile BFS cu cost mai mic
        val ang = ArrayList<Int>()
        ang.add(((atan2(cur.cup[1] - sy, cur.cup[0] - sx) * 180 / PI + 360) % 360).roundToInt() % 360)
        for (i in 0 until n) ang.add(r.nextInt(360))
        for (a0 in ang) for (pw in intArrayOf(2, 5, 8, 11, 14, 17, 19).let { if (level >= 2) it else intArrayOf(5, 11, 17) }) {
            val a = ((a0 + (r.gauss() * sigma).roundToInt()) % 360 + 360) % 360; val mv = a * 20 + (pw + (if (level < 2) r.nextInt(3) - 1 else 0)).coerceIn(0, 19)
            val saveB = Body(0, b.x, b.y, R, 1.0); b.copyTo(saveB)
            val sunk = sim(p, mv); val v = if (sunk) -1e6 else fieldAt(b.x, b.y) + r.nextDouble() * 0.5
            b.x = saveB.x; b.y = saveB.y; b.vx = 0.0; b.vy = 0.0
            if (v < bv) { bv = v; best = mv }
            if (sunk && level < 3) { /* continuă pentru cel mai bun */ }
        }
        return best
    }
    override fun eval(p: Int): Int = total(1 - p) - total(p)
}

// ======================================================================= Curling
/** 8 pietre (4 per jucător) pe end, 3 end-uri. Mutare = (țintă 0..40)*21*2 + putere(0..20)*2 + curl(0/1). */
class Curling(val ends: Int = 3) : TurnGame() {
    override val id = "curling"
    override fun scoreStrings(): Array<String>? = arrayOf("${score[0]}", "${score[1]}")
    companion object {
        const val W = 36.0; const val HOUSE_Y = 118.0; const val R = 1.8; const val BACK = 134.0; const val HOG = 84.0
        val RINGS = doubleArrayOf(1.6, 4.5, 8.5, 12.5)
        fun targetX(i: Int) = 6.0 + i * 0.6
        fun speed(p: Int) = 21.0 + p * 0.55
    }
    val world = World()
    val stones = Array(8) { Body(it, 18.0, -50.0, R, 1.0) }
    val thrown = IntArray(2)
    var endNo = 0
    val score = IntArray(2)
    var lastEndPoints = IntArray(2)
    var lastEndOver = false
    var startOwner = 0
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init { world.decel = 2.6; world.bodyRest = 0.92; world.stopSpeed = 0.15; for (s in stones) { world.bodies.add(s); s.on = false }; turn = 0; startOwner = 0 }
    fun owner(i: Int) = stones[i].tag
    override fun copy(): TurnGame {
        val g = Curling(ends); for (i in 0 until 8) stones[i].copyTo(g.stones[i]); thrown.copyInto(g.thrown); g.endNo = endNo; score.copyInto(g.score); g.lastEndPoints = lastEndPoints.copyOf(); g.lastEndOver = lastEndOver; g.startOwner = startOwner; g.turn = turn; g.winner = winner; return g
    }
    override fun moves(): IntArray { if (winner != ONGOING) return IntArray(0); val l = IntArray(41 * 21 * 2); var k = 0; for (a in 0..40) for (p in 0..20) for (c in 0..1) l[k++] = (a * 21 + p) * 2 + c; return l }
    private fun d(i: Int) = hypot(stones[i].x - 18.0, stones[i].y - HOUSE_Y)
    /** Punctele curente: (jucător, puncte) pentru piesele din casă. */
    fun counting(): Pair<Int, Int> {
        val inH = (0 until 8).filter { stones[it].on && d(it) < RINGS[3] + R }.sortedBy { d(it) }
        if (inH.isEmpty()) return -1 to 0
        val w = owner(inH[0]); var pts = 0
        for (i in inH) { if (owner(i) == w) pts++ else break }
        return w to pts
    }
    override fun play(m: Int) {
        val k = thrown[0] + thrown[1]; val p = turn
        val st = stones[k]; st.tag = p; st.on = true; st.x = 18.0; st.y = 0.0
        val tgt = targetX(m / 42); val pw = (m / 2) % 21; val curl = m % 2
        val dx = tgt - 18.0; val dy = HOUSE_Y; val l = hypot(dx, dy); val v = speed(pw)
        st.vx = dx / l * v; st.vy = dy / l * v
        var steps = 0; val c = if (curl == 0) -0.35 else 0.35
        while (steps < 6000 && world.moving()) {
            for (s in stones) if (s.on && s.speed() > 0.4 && s.y < HOG + 20) { s.vx += c * (1.0 / 120) * 1.0 }
            world.step(1.0 / 120); steps++
            for (s in stones) if (s.on && (s.x < R || s.x > W - R || s.y > BACK + R)) { s.on = false; s.vx = 0.0; s.vy = 0.0 }
        }
        // regula „hog line”: piatra care nu a trecut linia îndepărtată iese din joc
        for (s in stones) if (s.on && s.y < HOG && s.speed() < 0.5 && s.y > -10) { s.on = false }
        thrown[p]++
        if (thrown[0] + thrown[1] == 8) { finishEnd(); return }
        turn = 1 - turn
    }
    private fun finishEnd() {
        val (w, pts) = counting(); lastEndPoints = intArrayOf(0, 0); if (w >= 0) { score[w] += pts; lastEndPoints[w] = pts }
        lastEndOver = true; endNo++
        if (endNo >= ends) { winner = if (score[0] > score[1]) 0 else if (score[1] > score[0]) 1 else DRAWN; return }
        for (s in stones) { s.on = false; s.x = 18.0; s.y = -50.0; s.vx = 0.0; s.vy = 0.0 }
        thrown[0] = 0; thrown[1] = 0; startOwner = if (w >= 0) 1 - w else 1 - startOwner; turn = startOwner
    }
    override fun eval(p: Int): Int {
        val (w, pts) = counting(); var s = if (w < 0) 0 else if (w == p) pts * 30 else -pts * 30
        val mine = (0 until 8).filter { stones[it].on && stones[it].tag == p }.minOfOrNull { d(it) } ?: 99.0
        val theirs = (0 until 8).filter { stones[it].on && stones[it].tag != p }.minOfOrNull { d(it) } ?: 99.0
        return s + ((theirs - mine).coerceIn(-30.0, 30.0)).toInt() + (score[p] - score[1 - p]) * 40
    }
    override fun aiMove(level: Int, r: Random): Int? {
        val n = intArrayOf(8, 30, 80, 160)[level]; val me = turn
        var best = (20 * 21 + 12) * 2; var bv = -1e9
        for (i in 0 until n) {
            val mv = (r.nextInt(41) * 21 + r.nextInt(21)) * 2 + r.nextInt(2)
            val g = copy() as Curling; g.play(mv)
            val v = g.eval(me).toDouble() + r.nextDouble()
            if (v > bv) { bv = v; best = mv }
        }
        if (level == 0 && r.nextInt(100) < 40) return (r.nextInt(41) * 21 + r.nextInt(21)) * 2 + r.nextInt(2)
        return best
    }
}

// ======================================================================= Bowling
/** 10 cadre, 2 jucători. Mutare = (poziție 0..15)*15*3 + (unghi 0..14)*3 + putere 0..2. */
class Bowling : TurnGame() {
    override val id = "bowling"
    override fun scoreStrings(): Array<String>? = arrayOf("${total(0)}", "${total(1)}")
    companion object {
        const val LW = 42.0; const val LEN = 200.0; const val BR = 4.3; const val PR = 2.5
        fun startX(i: Int) = 6.0 + i * 2.0
        fun angle(i: Int) = (i - 7) * 1.0
        fun speed(i: Int) = doubleArrayOf(120.0, 160.0, 200.0)[i]
        val HOME: Array<DoubleArray> = Array(10) { i ->
            val rows = intArrayOf(0, 1, 1, 2, 2, 2, 3, 3, 3, 3); val idx = intArrayOf(0, 0, 1, 0, 1, 2, 0, 1, 2, 3)
            val r = rows[i]; doubleArrayOf(21.0 + (idx[i] - r / 2.0) * 12.2, 152.0 + r * 10.6)
        }
    }
    val world = World()
    val ball = Body(0, 21.0, 0.0, BR, 6.0)
    val pins = Array(10) { Body(it + 1, HOME[it][0], HOME[it][1], PR, 1.5) }
    val down = BooleanArray(10)
    val rolls = Array(2) { ArrayList<Int>() }
    var frame = 0; var rollInFrame = 0
    var lastDown = 0
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init { world.decel = 0.0; world.bodyRest = 0.7; world.stopSpeed = 0.8; world.add(ball); for (p in pins) { world.add(p) } ; world.walls.add(Seg(-4.0, LEN + 20, LW + 4, LEN + 20, 0.2)); setup() }
    private fun setup() { for (i in 0 until 10) { pins[i].x = HOME[i][0]; pins[i].y = HOME[i][1]; pins[i].vx = 0.0; pins[i].vy = 0.0; pins[i].on = true; down[i] = false }; }
    override fun copy(): TurnGame {
        val g = Bowling(); for (i in 0 until 10) { pins[i].copyTo(g.pins[i]) }; down.copyInto(g.down)
        for (p in 0..1) { g.rolls[p].clear(); g.rolls[p].addAll(rolls[p]) }; g.frame = frame; g.rollInFrame = rollInFrame; g.lastDown = lastDown; g.turn = turn; g.winner = winner; return g
    }
    fun standing() = (0 until 10).count { !down[it] }
    override fun moves(): IntArray { if (winner != ONGOING) return IntArray(0); val l = IntArray(16 * 15 * 3); var k = 0; for (a in 0 until 16) for (b in 0 until 15) for (c in 0 until 3) l[k++] = (a * 15 + b) * 3 + c; return l }
    private fun roll(m: Int) {
        val sx = startX(m / 45); val ang = angle((m / 3) % 15) * PI / 180.0; val v = speed(m % 3)
        ball.on = true; ball.x = sx; ball.y = 0.0; ball.vx = sin(ang) * v; ball.vy = cos(ang) * v
        var gutter = false; var k = 0
        for (p in pins) if (!down[p.id - 1]) p.on = true
        while (k < 1500) {
            world.step(1.0 / 120); k++
            if (!gutter && (ball.x < BR * 0.2 || ball.x > LW - BR * 0.2) && ball.y < 150) { gutter = true }
            if (gutter) { ball.x = if (ball.x < LW / 2) -2.0 else LW + 2.0; ball.vx = 0.0 }
            for (p in pins) if (p.on && !down[p.id - 1]) { val dh = hypot(p.x - HOME[p.id - 1][0], p.y - HOME[p.id - 1][1]); if (dh > 3.0 || (abs(p.vx) + abs(p.vy)) > 40.0) down[p.id - 1] = true }
            for (p in pins) if (down[p.id - 1] && p.on && (p.y > LEN + 10 || p.x < -2 || p.x > LW + 2)) { p.on = false; p.vx = 0.0; p.vy = 0.0 }
            if (k > 100 && ball.y > LEN + 12) ball.on = false
            var mv = false; for (p in pins) if (p.on && p.speed() > 0.8) mv = true
            if (k > 60 && !mv && (!ball.on || ball.speed() < 0.5 || ball.y > LEN)) break
        }
        // pinii căzuți dispar de pe masă
        for (p in pins) if (down[p.id - 1]) { p.on = false; p.vx = 0.0; p.vy = 0.0 } else { p.vx = 0.0; p.vy = 0.0 }
        ball.on = false
    }
    override fun play(m: Int) {
        val before = standing(); roll(m); val knocked = before - standing(); lastDown = knocked
        val p = turn; rolls[p].add(knocked); rollInFrame++
        val last = frame == 9
        var frameOver: Boolean
        if (!last) frameOver = knocked == 10 && rollInFrame == 1 || rollInFrame == 2
        else frameOver = when (rollInFrame) { 2 -> rolls[p].takeLast(2).sum() < 10; 3 -> true; else -> false }
        if (last && !frameOver) { if (standing() == 0) setup() }     // bonus: se re-așază popicele după strike/spare în cadrul 10
        if (last && frameOver) { /* nimic */ }
        if (frameOver) {
            setup(); rollInFrame = 0
            if (p == 1 || false) { if (p == 1) { if (frame == 9) { finish(); return }; frame++ } }
            turn = 1 - p
        } else if (standing() == 0 && !last) { setup() }
    }
    private fun finish() { val a = total(0); val b = total(1); winner = if (a > b) 0 else if (b > a) 1 else DRAWN }
    /** Scor standard. */
    fun frameScores(p: Int): IntArray {
        val r = rolls[p]; val out = IntArray(10) { -1 }; var i = 0; var run = 0
        for (f in 0 until 10) {
            if (i >= r.size) break
            if (f < 9) {
                if (r[i] == 10) { if (i + 2 >= r.size) break; run += 10 + r[i + 1] + r[i + 2]; i += 1 }
                else { if (i + 1 >= r.size) break; if (r[i] + r[i + 1] == 10) { if (i + 2 >= r.size) break; run += 10 + r[i + 2] } else run += r[i] + r[i + 1]; i += 2 }
            } else { val rest = r.drop(i); if (rest.size < 2) break; if (rest[0] == 10 || rest[0] + rest[1] == 10) { if (rest.size < 3) break; run += rest.take(3).sum() } else run += rest[0] + rest[1] }
            out[f] = run
        }
        return out
    }
    fun total(p: Int): Int = frameScores(p).filter { it >= 0 }.maxOrNull() ?: 0
    override fun eval(p: Int): Int = total(p) - total(1 - p) + (10 - standing())
    override fun aiMove(level: Int, r: Random): Int? {
        val n = intArrayOf(10, 40, 120, 300)[level]; var best = (8 * 15 + 7) * 3 + 1; var bv = -1e9
        val pool = ArrayList<Int>(); pool.add((7 * 15 + 7) * 3 + 2); pool.add((8 * 15 + 7) * 3 + 2); pool.add((7 * 15 + 8) * 3 + 2)
        for (i in 0 until n) pool.add((r.nextInt(16) * 15 + r.nextInt(15)) * 3 + r.nextInt(3))
        val before = standing()
        for (mv in pool) {
            val g = copy() as Bowling; val me = turn; g.play(mv)
            val knocked = before - (if (g.rollInFrame == 0) (before - g.lastDown) else g.standing())
            var v = g.lastDown.toDouble() * 10 + r.nextDouble()
            if (g.lastDown == before) v += 30.0
            if (v > bv) { bv = v; best = mv }
        }
        if (level == 0 && r.nextInt(100) < 35) return (r.nextInt(16) * 15 + r.nextInt(15)) * 3 + r.nextInt(3)
        return best
    }
}

// ======================================================================= Fotbal cu degetele
/** 5 discuri pe echipă pe un teren 120x80. Mutare = (disc 0..4)*576 + unghi(0..71)*8 + putere(0..7). Primul la 3 goluri sau cel mai bun la 30 de lovituri/jucător. */
class FingerFootball(val toGoals: Int = 3, val maxShots: Int = 30) : TurnGame() {
    override val id = "fotbal"
    override fun scoreStrings(): Array<String>? = arrayOf("${goals[0]}", "${goals[1]}")
    companion object {
        const val W = 120.0; const val H = 80.0; const val GY0 = 30.0; const val GY1 = 50.0; const val DR = 4.6; const val BR = 2.2
        fun speed(p: Int) = 30.0 + p * 18.0
        fun formation(p: Int, i: Int): DoubleArray {
            val s = if (p == 0) 1.0 else -1.0; val bx = if (p == 0) 0.0 else W
            return when (i) { 0 -> doubleArrayOf(bx + s * 8.0, H / 2); 1 -> doubleArrayOf(bx + s * 28.0, 20.0); 2 -> doubleArrayOf(bx + s * 28.0, 60.0); 3 -> doubleArrayOf(bx + s * 44.0, 32.0); else -> doubleArrayOf(bx + s * 44.0, 48.0) }
        }
    }
    val world = World()
    val ball = Body(0, W / 2, H / 2, BR, 0.5)
    val discs = Array(10) { Body(it + 1, 0.0, 0.0, DR, 2.0) }
    val goals = IntArray(2)
    val shots = IntArray(2)
    var lastGoal = -1
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init {
        world.decel = 34.0; world.bodyRest = 0.9; world.stopSpeed = 1.2
        world.add(ball); for (d in discs) world.add(d)
        // terenul: pereți cu deschideri pentru porți + fundul porții
        world.walls.add(Seg(0.0, 0.0, W, 0.0, 0.85)); world.walls.add(Seg(0.0, H, W, H, 0.85))
        world.walls.add(Seg(0.0, 0.0, 0.0, GY0, 0.85)); world.walls.add(Seg(0.0, GY1, 0.0, H, 0.85))
        world.walls.add(Seg(W, 0.0, W, GY0, 0.85)); world.walls.add(Seg(W, GY1, W, H, 0.85))
        world.walls.add(Seg(-7.0, GY0, -7.0, GY1, 0.3)); world.walls.add(Seg(-7.0, GY0, 0.0, GY0, 0.5)); world.walls.add(Seg(-7.0, GY1, 0.0, GY1, 0.5))
        world.walls.add(Seg(W + 7.0, GY0, W + 7.0, GY1, 0.3)); world.walls.add(Seg(W, GY0, W + 7.0, GY0, 0.5)); world.walls.add(Seg(W, GY1, W + 7.0, GY1, 0.5))
        reset()
    }
    private fun reset() {
        ball.x = W / 2; ball.y = H / 2; ball.vx = 0.0; ball.vy = 0.0; ball.on = true
        for (p in 0..1) for (i in 0..4) { val d = discs[p * 5 + i]; val f = formation(p, i); d.x = f[0]; d.y = f[1]; d.vx = 0.0; d.vy = 0.0 }
    }
    override fun copy(): TurnGame {
        val g = FingerFootball(toGoals, maxShots); ball.copyTo(g.ball); for (i in 0 until 10) discs[i].copyTo(g.discs[i])
        goals.copyInto(g.goals); shots.copyInto(g.shots); g.lastGoal = lastGoal; g.turn = turn; g.winner = winner; return g
    }
    override fun moves(): IntArray { if (winner != ONGOING) return IntArray(0); val l = IntArray(5 * 72 * 8); var k = 0; for (d in 0..4) for (a in 0 until 72) for (p in 0..7) l[k++] = (d * 72 + a) * 8 + p; return l }
    override fun play(m: Int) {
        val p = turn; val d = discs[p * 5 + m / 576]; val a = ((m / 8) % 72) * 5.0 * PI / 180.0; val v = speed(m % 8)
        d.vx = cos(a) * v; d.vy = sin(a) * v; shots[p]++
        lastGoal = -1; var k = 0
        while (k < 2400 && world.moving()) {
            world.step(1.0 / 120); k++
            if (ball.x < -1.0) { lastGoal = 1; break }       // gol în poarta stângă → marchează jucătorul 1
            if (ball.x > W + 1.0) { lastGoal = 0; break }
            for (dd in discs) if (dd.x < -DR * 2 || dd.x > W + DR * 2) { dd.x = dd.x.coerceIn(DR, W - DR) }
        }
        if (lastGoal >= 0) {
            goals[lastGoal]++; reset()
            if (goals[lastGoal] >= toGoals) { winner = lastGoal; return }
            turn = 1 - lastGoal; endCheck(); return
        }
        turn = 1 - p; endCheck()
    }
    private fun endCheck() { if (shots[0] >= maxShots && shots[1] >= maxShots) winner = if (goals[0] > goals[1]) 0 else if (goals[1] > goals[0]) 1 else DRAWN }
    override fun eval(p: Int): Int {
        val dir = if (p == 0) 1.0 else -1.0; val prog = (ball.x - W / 2) * dir
        return (goals[p] - goals[1 - p]) * 1000 + (prog * 4).toInt()
    }
    override fun aiMove(level: Int, r: Random): Int? {
        val me = turn; val goalX = if (me == 0) W else 0.0
        val n = intArrayOf(12, 40, 100, 220)[level]; val sigma = doubleArrayOf(14.0, 6.0, 2.5, 1.0)[level]
        var best = 0; var bv = -1e18
        for (i in 0 until n) {
            val di = r.nextInt(5); val d = discs[me * 5 + di]
            val ghostMode = r.nextInt(100) < 70
            var angDeg: Double
            if (ghostMode) {
                // țintește ghost-ul în spatele mingii pe linia către poartă
                val tx = goalX - ball.x; val ty = H / 2 - ball.y; val tl = hypot(tx, ty).coerceAtLeast(1e-6)
                val gx = ball.x - tx / tl * (DR + BR); val gy = ball.y - ty / tl * (DR + BR)
                angDeg = atan2(gy - d.y, gx - d.x) * 180 / PI
            } else angDeg = r.nextDouble() * 360
            angDeg += r.gauss() * sigma
            val ai = (((angDeg / 5.0).roundToInt() % 72) + 72) % 72
            val mv = (di * 72 + ai) * 8 + (3 + r.nextInt(5))
            val g = copy() as FingerFootball; g.play(mv)
            var v = g.eval(me).toDouble() + r.nextDouble()
            // cost: nu lăsa discul prea departe de joc
            if (v > bv) { bv = v; best = mv }
        }
        return best
    }
}
