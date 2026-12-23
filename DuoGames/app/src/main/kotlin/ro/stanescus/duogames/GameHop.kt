package ro.stanescus.duogames

import kotlin.random.Random

// ======================================================================= Halma 16x16
/**
 * Halma pentru doi jucători (19 piese, 16x16). Pas sau salturi înlănțuite (se joacă salt cu salt;
 * după un salt jucătorul poate continua sau încheia mutarea cu PASS). Mutare = from*256 + to.
 * Jucătorul 0 pornește jos-dreapta, jucătorul 1 sus-stânga.
 */
class Halma(val n: Int = 16) : TurnGame() {
    override val id = "halma"
    val b = IntArray(n * n) { -1 }
    var chain = -1
    val visited = BooleanArray(n * n)
    var plies = 0
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    private val shape = intArrayOf(5, 5, 4, 3, 2)
    val camp1: IntArray = campCells(false)
    val camp0: IntArray = campCells(true)
    private fun campCells(bottomRight: Boolean): IntArray {
        val l = ArrayList<Int>()
        for ((r, len) in shape.withIndex()) for (c in 0 until len) l.add(if (bottomRight) (n - 1 - r) * n + (n - 1 - c) else r * n + c)
        return l.toIntArray()
    }
    init { for (i in camp0) b[i] = 0; for (i in camp1) b[i] = 1 }
    override fun copy(): TurnGame { val g = Halma(n); b.copyInto(g.b); visited.copyInto(g.visited); g.chain = chain; g.plies = plies; g.turn = turn; g.winner = winner; return g }
    private fun hops(from: Int, out: ArrayList<Int>) {
        val r = from / n; val c = from % n
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val mr = r + dr; val mc = c + dc; val tr = r + 2 * dr; val tc = c + 2 * dc
            if (tr !in 0 until n || tc !in 0 until n) continue
            if (b[mr * n + mc] >= 0 && b[tr * n + tc] < 0 && !visited[tr * n + tc]) out.add(from * 256 + tr * n + tc)
        }
    }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        if (chain >= 0) { hops(chain, l); l.add(PASS); return l.toIntArray() }
        for (i in 0 until n * n) {
            if (b[i] != turn) continue
            val r = i / n; val c = i % n
            for (dr in -1..1) for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val rr = r + dr; val cc = c + dc
                if (rr in 0 until n && cc in 0 until n && b[rr * n + cc] < 0) l.add(i * 256 + rr * n + cc)
            }
            hops(i, l)
        }
        return l.toIntArray()
    }
    override fun play(m: Int) {
        if (m == PASS) { finish(); return }
        val f = m / 256; val t = m % 256
        b[t] = turn; b[f] = -1
        val hop = Math.abs(t / n - f / n) == 2 || Math.abs(t % n - f % n) == 2
        if (hop) {
            if (chain < 0) { java.util.Arrays.fill(visited, false); visited[f] = true }
            visited[t] = true; chain = t
            val l = ArrayList<Int>(); hops(t, l)
            if (l.isEmpty()) finish()
        } else finish()
    }
    private fun finish() {
        chain = -1; java.util.Arrays.fill(visited, false); plies++
        val goal = if (turn == 0) camp1 else camp0
        if (goal.all { b[it] == turn }) winner = turn
        else if (plies > 500) { val a = progress(0); val c = progress(1); winner = if (a < c) 0 else if (c < a) 1 else DRAWN }
        turn = 1 - turn
    }
    private fun progress(p: Int): Int { var s = 0; for (i in 0 until n * n) if (b[i] == p) s += dist(p, i); return s }
    /** Cât de departe e [i] de colțul țintă (mai mic = mai bine). */
    private fun dist(p: Int, i: Int): Int { val r = i / n; val c = i % n; return if (p == 0) r + c else 2 * (n - 1) - r - c }
    override fun eval(p: Int): Int {
        var mine = 0; var theirs = 0; var worstMine = 0; var worstTheirs = 0
        for (i in 0 until n * n) {
            val v = b[i]; if (v < 0) continue
            val d = dist(v, i)
            if (v == p) { mine += d; if (d > worstMine) worstMine = d } else { theirs += d; if (d > worstTheirs) worstTheirs = d }
        }
        return (theirs - mine) * 10 + (worstTheirs - worstMine) * 3
    }
}

// ======================================================================= Chinese Checkers (2 jucători)
/** Stea cu 121 de puncte, 10 piese pe jucător. Mutare = from*128 + to; salt înlănțuit ca la Halma (PASS încheie). */
class ChineseCheckers : TurnGame() {
    override val id = "chinese"
    val b = IntArray(N) { -1 }
    var chain = -1
    val visited = BooleanArray(N)
    var plies = 0
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init { for (i in 0 until N) { if (X[i] >= 5) b[i] = 0 else if (X[i] <= -5) b[i] = 1 } }
    override fun copy(): TurnGame { val g = ChineseCheckers(); b.copyInto(g.b); visited.copyInto(g.visited); g.chain = chain; g.plies = plies; g.turn = turn; g.winner = winner; return g }
    private fun hops(from: Int, out: ArrayList<Int>) {
        for (d in 0 until 6) {
            val m = NB[from][d]; if (m < 0 || b[m] < 0) continue
            val t = NB[m][d]; if (t < 0 || b[t] >= 0 || visited[t]) continue
            out.add(from * 128 + t)
        }
    }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        if (chain >= 0) { hops(chain, l); l.add(PASS); return l.toIntArray() }
        for (i in 0 until N) {
            if (b[i] != turn) continue
            for (d in 0 until 6) { val t = NB[i][d]; if (t >= 0 && b[t] < 0) l.add(i * 128 + t) }
            hops(i, l)
        }
        return l.toIntArray()
    }
    override fun play(m: Int) {
        if (m == PASS) { finish(); return }
        val f = m / 128; val t = m % 128
        b[t] = turn; b[f] = -1
        val adjacent = NB[f].any { it == t }
        if (!adjacent) {
            if (chain < 0) { java.util.Arrays.fill(visited, false); visited[f] = true }
            visited[t] = true; chain = t
            val l = ArrayList<Int>(); hops(t, l)
            if (l.isEmpty()) finish()
        } else finish()
    }
    private fun finish() {
        chain = -1; java.util.Arrays.fill(visited, false); plies++
        val ok = (0 until N).all { b[it] != turn || (if (turn == 0) X[it] <= -5 else X[it] >= 5) } &&
                 (0 until N).count { b[it] == turn && (if (turn == 0) X[it] <= -5 else X[it] >= 5) } == 10
        if (ok) winner = turn
        else if (plies > 400) { val a = prog(0); val c = prog(1); winner = if (a > c) 0 else if (c > a) 1 else DRAWN }
        turn = 1 - turn
    }
    private fun prog(p: Int): Int { var s = 0; for (i in 0 until N) if (b[i] == p) s += if (p == 0) 8 - X[i] else X[i] + 8; return s }
    override fun eval(p: Int): Int {
        var mine = 0; var theirs = 0
        for (i in 0 until N) {
            val v = b[i]; if (v < 0) continue
            val remaining = if (v == 0) X[i] + 8 else 8 - X[i]   // distanța rămasă până în colțul țintă
            val side = Math.abs(Y[i] - Z[i]) / 2
            if (v == p) mine += remaining * 3 + side else theirs += remaining * 3 + side
        }
        return (theirs - mine) * 5
    }
    companion object {
        val X: IntArray; val Y: IntArray; val Z: IntArray; val NB: Array<IntArray>; val N: Int
        init {
            val xs = ArrayList<Int>(); val ys = ArrayList<Int>(); val zs = ArrayList<Int>()
            val map = HashMap<Int, Int>()
            for (x in -8..8) for (y in -8..8) {
                val z = -x - y
                if (z < -8 || z > 8) continue
                if (maxOf(x, y, z) <= 4 || minOf(x, y, z) >= -4) { map[(x + 8) * 17 + (y + 8)] = xs.size; xs.add(x); ys.add(y); zs.add(z) }
            }
            N = xs.size
            X = xs.toIntArray(); Y = ys.toIntArray(); Z = zs.toIntArray()
            val dx = intArrayOf(1, 1, 0, -1, -1, 0); val dy = intArrayOf(-1, 0, 1, 1, 0, -1)
            NB = Array(N) { i -> IntArray(6) { d -> val nx = X[i] + dx[d]; val ny = Y[i] + dy[d]; if (nx < -8 || nx > 8 || ny < -8 || ny > 8) -1 else map[(nx + 8) * 17 + (ny + 8)] ?: -1 } }
        }
    }
}

// ======================================================================= Quoridor
/** Mutare pion = celulă (0..80); perete = 100 + orient*64 + r*8 + c (orient 0 orizontal, 1 vertical). */
class Quoridor : TurnGame() {
    override val id = "quoridor"
    val pos = intArrayOf(76, 4)         // jucătorul 0 jos (rând 8), jucătorul 1 sus (rând 0)
    val walls = intArrayOf(10, 10)
    val hw = BooleanArray(64)           // orizontal: între rândurile r și r+1, coloanele c..c+1
    val vw = BooleanArray(64)           // vertical: între coloanele c și c+1, rândurile r..r+1
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = Quoridor(); pos.copyInto(g.pos); walls.copyInto(g.walls); hw.copyInto(g.hw); vw.copyInto(g.vw); g.turn = turn; g.winner = winner; return g }
    /** Mișcarea dintre celulele adiacente (r,c)->(r+dr,c+dc) este blocată de un perete? */
    fun blocked(r: Int, c: Int, dr: Int, dc: Int): Boolean {
        if (dr == 1) return (c < 8 && hw[r * 8 + c]) || (c > 0 && hw[r * 8 + c - 1])
        if (dr == -1) return (r > 0 && ((c < 8 && hw[(r - 1) * 8 + c]) || (c > 0 && hw[(r - 1) * 8 + c - 1])))
        if (dc == 1) return (r < 8 && vw[r * 8 + c]) || (r > 0 && vw[(r - 1) * 8 + c])
        return (c > 0 && ((r < 8 && vw[r * 8 + c - 1]) || (r > 0 && vw[(r - 1) * 8 + c - 1])))
    }
    fun pawnMoves(p: Int): ArrayList<Int> {
        val l = ArrayList<Int>()
        val r = pos[p] / 9; val c = pos[p] % 9; val o = pos[1 - p]
        for ((dr, dc) in D) {
            val rr = r + dr; val cc = c + dc
            if (rr !in 0..8 || cc !in 0..8 || blocked(r, c, dr, dc)) continue
            if (rr * 9 + cc != o) { l.add(rr * 9 + cc); continue }
            val r2 = rr + dr; val c2 = cc + dc
            if (r2 in 0..8 && c2 in 0..8 && !blocked(rr, cc, dr, dc)) { l.add(r2 * 9 + c2); continue }
            for ((er, ec) in D) {
                if (er == dr && ec == dc) continue
                if (er == -dr && ec == -dc) continue
                val r3 = rr + er; val c3 = cc + ec
                if (r3 in 0..8 && c3 in 0..8 && !blocked(rr, cc, er, ec)) l.add(r3 * 9 + c3)
            }
        }
        return l
    }
    /** Lungimea celui mai scurt drum (ignorând pionii); -1 dacă nu există. */
    fun pathLen(p: Int, from: Int = pos[p]): Int {
        val goal = if (p == 0) 0 else 8
        val dist = IntArray(81) { -1 }
        val q = IntArray(81); var h = 0; var t = 0
        q[t++] = from; dist[from] = 0
        while (h < t) {
            val x = q[h++]; val r = x / 9; val c = x % 9
            if (r == goal) return dist[x]
            for ((dr, dc) in D) {
                val rr = r + dr; val cc = c + dc
                if (rr !in 0..8 || cc !in 0..8 || blocked(r, c, dr, dc)) continue
                val y = rr * 9 + cc
                if (dist[y] < 0) { dist[y] = dist[x] + 1; q[t++] = y }
            }
        }
        return -1
    }
    private fun wallFree(o: Int, r: Int, c: Int): Boolean {
        if (r !in 0..7 || c !in 0..7) return false
        val i = r * 8 + c
        return if (o == 0) !hw[i] && !vw[i] && !(c > 0 && hw[i - 1]) && !(c < 7 && hw[i + 1])
        else !vw[i] && !hw[i] && !(r > 0 && vw[i - 8]) && !(r < 7 && vw[i + 8])
    }
    fun canPlaceWall(o: Int, r: Int, c: Int): Boolean {
        if (walls[turn] <= 0 || !wallFree(o, r, c)) return false
        val i = r * 8 + c
        if (o == 0) hw[i] = true else vw[i] = true
        val ok = pathLen(0) >= 0 && pathLen(1) >= 0
        if (o == 0) hw[i] = false else vw[i] = false
        return ok
    }
    override fun legal(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>(pawnMoves(turn))
        if (walls[turn] > 0) for (o in 0..1) for (r in 0..7) for (c in 0..7) if (canPlaceWall(o, r, c)) l.add(100 + o * 64 + r * 8 + c)
        return l.toIntArray()
    }
    /** Candidați pentru AI: mutările pionului + pereți care blochează primii pași ai drumului adversarului. */
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>(pawnMoves(turn))
        if (walls[turn] > 0) {
            val opp = 1 - turn
            val path = shortestPath(opp)
            val cand = LinkedHashSet<Int>()
            fun addWall(o: Int, r: Int, c: Int) { if (r in 0..7 && c in 0..7) cand.add(100 + o * 64 + r * 8 + c) }
            for (k in 0 until minOf(path.size - 1, 7)) {
                val a = path[k]; val c2 = path[k + 1]
                val r = a / 9; val c = a % 9; val dr = c2 / 9 - r; val dc = c2 % 9 - c
                if (dr != 0) { val rr = if (dr == 1) r else r - 1; addWall(0, rr, c); addWall(0, rr, c - 1) }
                else { val cc = if (dc == 1) c else c - 1; addWall(1, r, cc); addWall(1, r - 1, cc) }
            }
            for (w in cand) {
                val o = (w - 100) / 64; val r = ((w - 100) % 64) / 8; val c = (w - 100) % 8
                if (canPlaceWall(o, r, c)) l.add(w)
            }
        }
        return l.toIntArray()
    }
    private fun shortestPath(p: Int): IntArray {
        val goal = if (p == 0) 0 else 8
        val par = IntArray(81) { -2 }
        val q = IntArray(81); var h = 0; var t = 0
        q[t++] = pos[p]; par[pos[p]] = -1
        while (h < t) {
            val x = q[h++]; val r = x / 9; val c = x % 9
            if (r == goal) { val out = ArrayList<Int>(); var y = x; while (y >= 0) { out.add(y); y = par[y] }; out.reverse(); return out.toIntArray() }
            for ((dr, dc) in D) {
                val rr = r + dr; val cc = c + dc
                if (rr !in 0..8 || cc !in 0..8 || blocked(r, c, dr, dc)) continue
                val y = rr * 9 + cc
                if (par[y] == -2) { par[y] = x; q[t++] = y }
            }
        }
        return intArrayOf(pos[p])
    }
    override fun play(m: Int) {
        if (m >= 100) {
            val o = (m - 100) / 64; val i = (m - 100) % 64
            if (o == 0) hw[i] = true else vw[i] = true
            walls[turn]--
        } else {
            pos[turn] = m
            if ((turn == 0 && m / 9 == 0) || (turn == 1 && m / 9 == 8)) { winner = turn }
        }
        turn = 1 - turn
    }
    override fun eval(p: Int): Int {
        val mine = pathLen(p); val theirs = pathLen(1 - p)
        return (theirs - mine) * 20 + (walls[p] - walls[1 - p]) * 4
    }
    companion object { val D = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1) }
}

// ======================================================================= Abalone
/**
 * Tablă hexagonală cu 61 de celule, 14 bile pe jucător. Câștigă cine scoate 6 bile adverse.
 * Mutare = (((celulă*3 + axă)*3 + (nr-1))*6 + direcție), unde grupul pornește din celulă pe axa (0..2).
 */
class Abalone : TurnGame() {
    override val id = "abalone"
    val b = IntArray(NC) { -1 }
    val out = IntArray(2)      // bile ale jucătorului scoase de pe tablă
    var plies = 0
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init {
        for (i in 0 until NC) {
            val r = RR[i]; val q = QQ[i]
            if (r == -4 || r == -3) b[i] = 1
            if (r == -2 && q in 0..2) b[i] = 1
            if (r == 4 || r == 3) b[i] = 0
            if (r == 2 && q in -2..0) b[i] = 0
        }
    }
    override fun copy(): TurnGame { val g = Abalone(); b.copyInto(g.b); out.copyInto(g.out); g.plies = plies; g.turn = turn; g.winner = winner; return g }
    private fun step(cell: Int, d: Int): Int = NBR[cell][d]
    /** Decodifică mutarea: returnează (celule grup, direcție) */
    fun decode(m: Int): Triple<IntArray, Int, Int> {
        val mdir = m % 6; val rest = m / 6
        val cnt = rest % 3 + 1; val rest2 = rest / 3
        val axis = rest2 % 3; val cell = rest2 / 3
        val cells = IntArray(cnt); var c = cell
        for (k in 0 until cnt) { cells[k] = c; if (k < cnt - 1) c = step(c, axis) }
        return Triple(cells, mdir, axis)
    }
    private fun legalInline(cells: IntArray, axis: Int, mdir: Int): Boolean {
        val cnt = cells.size
        val lead = if (mdir == axis) cells[cnt - 1] else cells[0]
        var x = step(lead, mdir)
        if (x < 0) return false
        if (b[x] < 0) return true
        if (b[x] == turn) return false
        var k = 0
        while (x >= 0 && b[x] == 1 - turn) { k++; x = step(x, mdir); if (k > 2) return false }
        if (cnt <= k) return false
        return x < 0 || b[x] < 0
    }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val push = ArrayList<Int>(); val quiet = ArrayList<Int>()
        for (cell in 0 until NC) {
            if (b[cell] != turn) continue
            for (axis in 0..2) {
                var c = cell
                for (cnt in 1..3) {
                    if (cnt > 1) { c = step(c, axis); if (c < 0 || b[c] != turn) break }
                    if (cnt == 1 && axis != 0) continue
                    val cells = IntArray(cnt); var cc = cell
                    for (k in 0 until cnt) { cells[k] = cc; if (k < cnt - 1) cc = step(cc, axis) }
                    for (mdir in 0..5) {
                        val inline = cnt >= 2 && (mdir == axis || mdir == (axis + 3) % 6)
                        val code = (((cell * 3 + axis) * 3 + (cnt - 1)) * 6 + mdir)
                        if (inline) {
                            if (legalInline(cells, axis, mdir)) {
                                val lead = if (mdir == axis) cells[cnt - 1] else cells[0]
                                val beyond = step(lead, mdir)
                                if (b[beyond] == 1 - turn) push.add(code) else quiet.add(code)
                            }
                        } else {
                            var ok = true
                            for (x in cells) { val t = step(x, mdir); if (t < 0 || b[t] >= 0) { ok = false; break } }
                            if (ok) quiet.add(code)
                        }
                    }
                }
            }
        }
        push.addAll(quiet)
        return push.toIntArray()
    }
    override fun play(m: Int) {
        val (cells, mdir, axis) = decode(m)
        val cnt = cells.size
        val inline = cnt >= 2 && (mdir == axis || mdir == (axis + 3) % 6)
        val p = turn
        if (inline || cnt == 1) {
            // linia: grupul propriu + bilele adverse împinse, în ordinea mișcării
            val line = ArrayList<Int>()
            val ordered = if (mdir == axis) cells.toList() else cells.reversed()
            if (cnt == 1) { line.add(cells[0]) } else line.addAll(ordered)
            if (inline || cnt == 1) {
                var x = step(line.last(), mdir)
                while (x >= 0 && b[x] == 1 - p && inline) { line.add(x); x = step(x, mdir) }
                val colors = IntArray(line.size) { b[line[it]] }
                val beyond = step(line.last(), mdir)
                for (i in line.size - 1 downTo 0) {
                    val dest = if (i == line.size - 1) beyond else line[i + 1]
                    if (dest >= 0) b[dest] = colors[i] else if (colors[i] >= 0) out[colors[i]]++
                }
                b[line[0]] = -1
            }
        } else {
            for (x in cells) b[x] = -1
            for (x in cells) b[step(x, mdir)] = p
        }
        plies++
        turn = 1 - turn
        if (out[1 - p] >= 6) winner = p
        else if (plies > 500) winner = if (out[1] > out[0]) 0 else if (out[0] > out[1]) 1 else DRAWN
    }
    override fun eval(p: Int): Int {
        var s = 1000 * (out[1 - p] - out[p])
        for (i in 0 until NC) {
            val v = b[i]; if (v < 0) continue
            val cen = 4 - DIST[i]
            var adj = 0; for (d in 0..5) { val y = NBR[i][d]; if (y >= 0 && b[y] == v) adj++ }
            val x = 10 * cen + 3 * adj
            if (v == p) s += x else s -= x
        }
        return s
    }
    companion object {
        val NC: Int; val QQ: IntArray; val RR: IntArray; val NBR: Array<IntArray>; val DIST: IntArray
        val DQ = intArrayOf(1, 1, 0, -1, -1, 0); val DR = intArrayOf(0, -1, -1, 0, 1, 1)
        init {
            val qs = ArrayList<Int>(); val rs = ArrayList<Int>(); val map = HashMap<Int, Int>()
            for (r in -4..4) for (q in -4..4) { if (Math.abs(q + r) <= 4) { map[(q + 4) * 9 + (r + 4)] = qs.size; qs.add(q); rs.add(r) } }
            NC = qs.size; QQ = qs.toIntArray(); RR = rs.toIntArray()
            NBR = Array(NC) { i -> IntArray(6) { d -> val nq = QQ[i] + DQ[d]; val nr = RR[i] + DR[d]; if (nq < -4 || nq > 4 || nr < -4 || nr > 4) -1 else map[(nq + 4) * 9 + (nr + 4)] ?: -1 } }
            DIST = IntArray(NC) { maxOf(Math.abs(QQ[it]), Math.abs(RR[it]), Math.abs(QQ[it] + RR[it])) }
        }
    }
}

// ======================================================================= Amazons
/** 10x10, 4 regine pe jucător. Mutare regină = from*100+to, apoi săgeată = 20000 + țintă. Pierde cine nu poate muta. */
class Amazons : TurnGame() {
    override val id = "amazons"
    val n = 10
    val b = IntArray(100) { -1 }     // -1 liber, 0/1 regine, 2 săgeată
    var queen = -1                    // regina mutată în pasul curent
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init {
        for (c in intArrayOf(3, 6)) { b[c] = 1; b[90 + c] = 0 }
        b[30] = 1; b[39] = 1; b[60] = 0; b[69] = 0
    }
    override fun copy(): TurnGame { val g = Amazons(); b.copyInto(g.b); g.queen = queen; g.turn = turn; g.winner = winner; return g }
    private fun rays(from: Int, out: ArrayList<Int>?): Int {
        var k = 0; val r = from / n; val c = from % n
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            var rr = r + dr; var cc = c + dc
            while (rr in 0 until n && cc in 0 until n && b[rr * n + cc] < 0) { k++; out?.add(rr * n + cc); rr += dr; cc += dc }
        }
        return k
    }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        if (queen >= 0) { val t = ArrayList<Int>(); rays(queen, t); for (x in t) l.add(20000 + x); return l.toIntArray() }
        for (i in 0 until 100) {
            if (b[i] != turn) continue
            val t = ArrayList<Int>(); rays(i, t); for (x in t) l.add(i * 100 + x)
        }
        return l.toIntArray()
    }
    private fun anyMove(p: Int): Boolean { for (i in 0 until 100) if (b[i] == p && rays(i, null) > 0) return true; return false }
    override fun play(m: Int) {
        if (m >= 20000) {
            b[m - 20000] = 2; queen = -1
            val prev = turn; turn = 1 - turn
            if (!anyMove(turn)) winner = prev
            return
        }
        val f = m / 100; val t = m % 100
        b[t] = turn; b[f] = -1; queen = t
    }
    override fun eval(p: Int): Int {
        var mine = 0; var theirs = 0
        for (i in 0 until 100) { if (b[i] == p) mine += rays(i, null) else if (b[i] == 1 - p) theirs += rays(i, null) }
        return (mine - theirs) * 4
    }
    override val preferMcts get() = true
    override val playoutCap get() = 140
}
