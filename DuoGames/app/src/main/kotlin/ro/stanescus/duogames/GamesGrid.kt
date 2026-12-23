package ro.stanescus.duogames

import kotlin.math.abs
import kotlin.random.Random

// ======================================================================= X și 0
class TicTacToe : TurnGame() {
    override val id = "xo"
    val b = IntArray(9) { -1 }
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = TicTacToe(); b.copyInto(g.b); g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else (0..8).filter { b[it] < 0 }.toIntArray()
    override fun play(m: Int) {
        b[m] = turn
        if (LINES.any { l -> l.all { b[it] == turn } }) winner = turn else if (b.none { it < 0 }) winner = DRAWN
        turn = 1 - turn
    }
    companion object {
        val LINES = arrayOf(intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8), intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8), intArrayOf(0, 4, 8), intArrayOf(2, 4, 6))
    }
}

// ======================================================================= Patru în linie
class ConnectFour : TurnGame() {
    override val id = "c4"
    val b = IntArray(42) { -1 }   // r*7+c, r=0 jos
    val h = IntArray(7)
    var count = 0
    var lastCell = -1
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = ConnectFour(); b.copyInto(g.b); h.copyInto(g.h); g.count = count; g.turn = turn; g.winner = winner; g.lastCell = lastCell; return g }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val o = intArrayOf(3, 2, 4, 1, 5, 0, 6)
        return o.filter { h[it] < 6 }.toIntArray()
    }
    override fun play(c: Int) {
        val r = h[c]++
        b[r * 7 + c] = turn; count++; lastCell = r * 7 + c
        if (wins(r, c)) winner = turn else if (count == 42) winner = DRAWN
        turn = 1 - turn
    }
    private fun wins(r: Int, c: Int): Boolean {
        val p = b[r * 7 + c]
        for ((dr, dc) in DIRS) {
            var n = 1
            var rr = r + dr; var cc = c + dc
            while (rr in 0..5 && cc in 0..6 && b[rr * 7 + cc] == p) { n++; rr += dr; cc += dc }
            rr = r - dr; cc = c - dc
            while (rr in 0..5 && cc in 0..6 && b[rr * 7 + cc] == p) { n++; rr -= dr; cc -= dc }
            if (n >= 4) return true
        }
        return false
    }
    override fun eval(p: Int): Int {
        var s = 0
        val t = intArrayOf(0, 1, 5, 25, 0)
        for (r in 0..5) for (c in 0..6) {
            for ((dr, dc) in DIRS) {
                val er = r + 3 * dr; val ec = c + 3 * dc
                if (er !in 0..5 || ec !in 0..6) continue
                var m = 0; var o = 0
                for (k in 0..3) { val v = b[(r + k * dr) * 7 + c + k * dc]; if (v == p) m++ else if (v >= 0) o++ }
                if (o == 0) s += t[m] else if (m == 0) s -= t[o]
            }
        }
        for (r in 0..5) { val v = b[r * 7 + 3]; if (v == p) s += 3 else if (v >= 0) s -= 3 }
        return s
    }
    companion object { val DIRS = arrayOf(intArrayOf(0, 1), intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(1, -1)).map { it[0] to it[1] } }
}

// ======================================================================= Gomoku / Pente
class FiveGame(val n: Int, val pente: Boolean) : TurnGame() {
    override val id = if (pente) "pente" else "gomoku"
    val b = IntArray(n * n) { -1 }
    val caps = IntArray(2)
    var stones = 0
    var last = -1
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = FiveGame(n, pente); b.copyInto(g.b); caps.copyInto(g.caps); g.stones = stones; g.turn = turn; g.winner = winner; g.last = last; return g }
    override fun legal(): IntArray = if (winner != ONGOING) IntArray(0) else (0 until n * n).filter { b[it] < 0 }.toIntArray()
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        if (stones == 0) return intArrayOf((n / 2) * n + n / 2)
        val cand = ArrayList<Pair<Int, Int>>()
        for (r in 0 until n) for (c in 0 until n) {
            val i = r * n + c
            if (b[i] >= 0) continue
            var near = false
            loop@ for (dr in -2..2) for (dc in -2..2) {
                val rr = r + dr; val cc = c + dc
                if (rr in 0 until n && cc in 0 until n && b[rr * n + cc] >= 0) { near = true; break@loop }
            }
            if (!near) continue
            val s = lineScore(i, turn) + (lineScore(i, 1 - turn) * 9) / 10 + (if (pente) capBonus(i, turn) * 400 else 0)
            cand.add(s to i)
        }
        cand.sortByDescending { it.first }
        val lim = if (pente) 14 else 12
        return cand.take(lim).map { it.second }.toIntArray()
    }
    private fun capBonus(i: Int, p: Int): Int {
        var k = 0
        val r = i / n; val c = i % n
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val r3 = r + 3 * dr; val c3 = c + 3 * dc
            if (r3 !in 0 until n || c3 !in 0 until n) continue
            if (b[(r + dr) * n + c + dc] == 1 - p && b[(r + 2 * dr) * n + c + 2 * dc] == 1 - p && b[r3 * n + c3] == p) k++
        }
        return k
    }
    private fun lineScore(i: Int, p: Int): Int {
        val r = i / n; val c = i % n
        var s = 0
        for ((dr, dc) in D4) {
            var a = 0; var rr = r + dr; var cc = c + dc
            while (rr in 0 until n && cc in 0 until n && b[rr * n + cc] == p) { a++; rr += dr; cc += dc }
            val o1 = rr in 0 until n && cc in 0 until n && b[rr * n + cc] < 0
            var d = 0; rr = r - dr; cc = c - dc
            while (rr in 0 until n && cc in 0 until n && b[rr * n + cc] == p) { d++; rr -= dr; cc -= dc }
            val o2 = rr in 0 until n && cc in 0 until n && b[rr * n + cc] < 0
            val tot = a + d + 1; val open = (if (o1) 1 else 0) + (if (o2) 1 else 0)
            s += when {
                tot >= 5 -> 100000
                tot == 4 -> if (open == 2) 10000 else if (open == 1) 1000 else 0
                tot == 3 -> if (open == 2) 1000 else if (open == 1) 100 else 0
                tot == 2 -> if (open == 2) 100 else if (open == 1) 10 else 0
                else -> if (open == 2) 10 else 1
            }
        }
        return s
    }
    override fun play(m: Int) {
        b[m] = turn; stones++; last = m
        val p = turn
        if (pente) {
            val r = m / n; val c = m % n
            for (dr in -1..1) for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val r3 = r + 3 * dr; val c3 = c + 3 * dc
                if (r3 !in 0 until n || c3 !in 0 until n) continue
                if (b[(r + dr) * n + c + dc] == 1 - p && b[(r + 2 * dr) * n + c + 2 * dc] == 1 - p && b[r3 * n + c3] == p) {
                    b[(r + dr) * n + c + dc] = -1; b[(r + 2 * dr) * n + c + 2 * dc] = -1; caps[p] += 2; stones -= 2
                }
            }
            if (caps[p] >= 10) winner = p
        }
        if (winner == ONGOING && five(m, p)) winner = p
        if (winner == ONGOING && stones >= n * n) winner = DRAWN
        turn = 1 - turn
    }
    fun five(m: Int, p: Int): Boolean {
        val r = m / n; val c = m % n
        for ((dr, dc) in D4) {
            var k = 1; var rr = r + dr; var cc = c + dc
            while (rr in 0 until n && cc in 0 until n && b[rr * n + cc] == p) { k++; rr += dr; cc += dc }
            rr = r - dr; cc = c - dc
            while (rr in 0 until n && cc in 0 until n && b[rr * n + cc] == p) { k++; rr -= dr; cc -= dc }
            if (k >= 5) return true
        }
        return false
    }
    override fun eval(p: Int): Int {
        var s = 0
        val t = intArrayOf(0, 1, 8, 60, 600, 100000)
        for ((dr, dc) in D4) for (r in 0 until n) for (c in 0 until n) {
            val er = r + 4 * dr; val ec = c + 4 * dc
            if (er !in 0 until n || ec !in 0 until n) continue
            var m = 0; var o = 0
            for (k in 0..4) { val v = b[(r + k * dr) * n + c + k * dc]; if (v == p) m++ else if (v >= 0) o++ }
            if (o == 0) s += t[m] else if (m == 0) s -= t[o]
        }
        if (pente) s += 300 * (caps[p] - caps[1 - p])
        return s
    }
    companion object { val D4 = arrayOf(intArrayOf(0, 1), intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(1, -1)).map { it[0] to it[1] } }
}

// ======================================================================= Reversi
class Reversi : TurnGame() {
    override val id = "reversi"
    override fun scoreStrings(): Array<String>? = arrayOf("${count(0)}", "${count(1)}")
    val b = IntArray(64) { -1 }
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    var lastFlips: List<Int> = emptyList()
    init { b[27] = 1; b[36] = 1; b[28] = 0; b[35] = 0 }
    override fun copy(): TurnGame { val g = Reversi(); b.copyInto(g.b); g.turn = turn; g.winner = winner; return g }
    private fun flipsAt(i: Int, p: Int, out: MutableList<Int>?): Int {
        if (b[i] >= 0) return 0
        var total = 0
        val r = i / 8; val c = i % 8
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            var rr = r + dr; var cc = c + dc; var k = 0
            while (rr in 0..7 && cc in 0..7 && b[rr * 8 + cc] == 1 - p) { rr += dr; cc += dc; k++ }
            if (k > 0 && rr in 0..7 && cc in 0..7 && b[rr * 8 + cc] == p) {
                total += k
                if (out != null) { var x = r + dr; var y = c + dc; repeat(k) { out.add(x * 8 + y); x += dr; y += dc } }
            }
        }
        return total
    }
    fun hasMoves(p: Int): Boolean { for (i in 0 until 64) if (flipsAt(i, p, null) > 0) return true; return false }
    fun count(p: Int): Int = b.count { it == p }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        for (i in 0 until 64) if (flipsAt(i, turn, null) > 0) l.add(i)
        if (l.isEmpty()) return intArrayOf(PASS)
        return l.toIntArray()
    }
    override fun play(m: Int) {
        if (m != PASS) {
            val out = ArrayList<Int>()
            flipsAt(m, turn, out)
            b[m] = turn; for (x in out) b[x] = turn
            lastFlips = out
        } else lastFlips = emptyList()
        turn = 1 - turn
        if (!hasMoves(turn) && !hasMoves(1 - turn)) {
            val a = count(0); val c = count(1)
            winner = if (a > c) 0 else if (c > a) 1 else DRAWN
        }
    }
    override fun eval(p: Int): Int {
        var s = 0
        for (i in 0 until 64) { val v = b[i]; if (v == p) s += W[i] else if (v >= 0) s -= W[i] }
        var mp = 0; var mo = 0
        for (i in 0 until 64) { if (flipsAt(i, p, null) > 0) mp++; if (flipsAt(i, 1 - p, null) > 0) mo++ }
        s += 8 * (mp - mo)
        val empties = b.count { it < 0 }
        if (empties < 10) s += 12 * (count(p) - count(1 - p))
        return s
    }
    companion object {
        val W = intArrayOf(
            100, -20, 10, 5, 5, 10, -20, 100,
            -20, -50, -2, -2, -2, -2, -50, -20,
            10, -2, 1, 1, 1, 1, -2, 10,
            5, -2, 1, 0, 0, 1, -2, 5,
            5, -2, 1, 0, 0, 1, -2, 5,
            10, -2, 1, 1, 1, 1, -2, 10,
            -20, -50, -2, -2, -2, -2, -50, -20,
            100, -20, 10, 5, 5, 10, -20, 100)
    }
}

// ======================================================================= Nim (și varianta inversă)
class Nim(val start: IntArray = intArrayOf(1, 3, 5, 7), val misere: Boolean = false) : TurnGame() {
    override val id = if (misere) "nimrev" else "nim"
    val h = start.copyOf()
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = Nim(start, misere); h.copyInto(g.h); g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        for (i in h.indices) for (k in 1..h[i]) l.add(i * 100 + k)
        return l.toIntArray()
    }
    override fun play(m: Int) {
        h[m / 100] -= m % 100
        if (h.all { it == 0 }) winner = if (misere) 1 - turn else turn
        turn = 1 - turn
    }
    /** Poziție pierzătoare pentru jucătorul care urmează la mutare. */
    private fun losing(x: IntArray): Boolean {
        if (misere && x.all { it <= 1 }) return x.count { it == 1 } % 2 == 1
        var s = 0; for (v in x) s = s xor v
        return s == 0
    }
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves()
        val perfect = intArrayOf(10, 55, 85, 100)[level]
        if (r.nextInt(100) >= perfect) return ms[r.nextInt(ms.size)]
        val good = ms.filter { m -> val x = h.copyOf(); x[m / 100] -= m % 100; losing(x) }
        return if (good.isNotEmpty()) good[r.nextInt(good.size)] else ms[r.nextInt(ms.size)]
    }
}

// ======================================================================= Chomp
class Chomp(val rows: Int = 6, val cols: Int = 8) : TurnGame() {
    override val id = "chomp"
    val len = IntArray(rows) { cols }
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = Chomp(rows, cols); len.copyInto(g.len); g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        for (r in 0 until rows) for (c in 0 until len[r]) l.add(r * 100 + c)
        return l.toIntArray()
    }
    override fun play(m: Int) {
        val r = m / 100; val c = m % 100
        if (r == 0 && c == 0) { winner = 1 - turn }
        for (x in r until rows) if (len[x] > c) len[x] = c
        turn = 1 - turn
    }
    private val memo = HashMap<Long, Boolean>()
    private fun key(x: IntArray): Long { var k = 0L; for (v in x) k = k * 16 + v; return k }
    private fun winning(x: IntArray): Boolean {   // jucătorul la mutare câștigă?
        if (x[0] == 1 && (1 until rows).all { x[it] == 0 }) return false
        val k = key(x)
        memo[k]?.let { return it }
        var res = false
        loop@ for (r in 0 until rows) for (c in 0 until x[r]) {
            if (r == 0 && c == 0) continue
            val y = x.copyOf(); for (q in r until rows) if (y[q] > c) y[q] = c
            if (!winning(y)) { res = true; break@loop }
        }
        memo[k] = res; return res
    }
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves()
        val perfect = intArrayOf(10, 50, 85, 100)[level]
        if (r.nextInt(100) >= perfect) { val ok = ms.filter { it != 0 }; return if (ok.isEmpty()) 0 else ok[r.nextInt(ok.size)] }
        val good = ms.filter { m -> if (m == 0) false else { val y = len.copyOf(); val rr = m / 100; val c = m % 100; for (q in rr until rows) if (y[q] > c) y[q] = c; !winning(y) } }
        if (good.isNotEmpty()) return good[r.nextInt(good.size)]
        val ok = ms.filter { it != 0 }
        return if (ok.isEmpty()) 0 else ok[r.nextInt(ok.size)]
    }
}

// ======================================================================= Domineering / Cram
class Domino2(val n: Int, val cram: Boolean) : TurnGame() {
    override val id = if (cram) "cram" else "domineering"
    val b = BooleanArray(n * n)
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = Domino2(n, cram); b.copyInto(g.b); g.turn = turn; g.winner = winner; return g }
    /** cod = (r*n+c)*2 + o ; o=0 vertical (r,c)-(r+1,c), o=1 orizontal (r,c)-(r,c+1) */
    private fun gen(p: Int, out: ArrayList<Int>?): Int {
        var k = 0
        for (r in 0 until n) for (c in 0 until n) {
            if (b[r * n + c]) continue
            if ((cram || p == 0) && r + 1 < n && !b[(r + 1) * n + c]) { k++; out?.add((r * n + c) * 2) }
            if ((cram || p == 1) && c + 1 < n && !b[r * n + c + 1]) { k++; out?.add((r * n + c) * 2 + 1) }
        }
        return k
    }
    override fun moves(): IntArray { if (winner != ONGOING) return IntArray(0); val l = ArrayList<Int>(); gen(turn, l); return l.toIntArray() }
    override fun play(m: Int) {
        val i = m / 2; b[i] = true; b[if (m % 2 == 0) i + n else i + 1] = true
        val prev = turn
        turn = 1 - turn
        if (gen(turn, null) == 0) winner = prev
    }
    override fun eval(p: Int): Int = if (cram) 0 else (gen(p, null) - gen(1 - p, null)) * 10
}

// ======================================================================= Breakthrough
class Breakthrough : TurnGame() {
    override val id = "breakthrough"
    val b = IntArray(64) { -1 }   // 0 = jos (urcă), 1 = sus (coboară)
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init { for (i in 0 until 16) { b[i] = 1; b[48 + i] = 0 } }
    override fun copy(): TurnGame { val g = Breakthrough(); b.copyInto(g.b); g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val caps = ArrayList<Int>(); val quiet = ArrayList<Int>()
        val dir = if (turn == 0) -1 else 1
        for (i in 0 until 64) {
            if (b[i] != turn) continue
            val r = i / 8; val c = i % 8; val nr = r + dir
            if (nr !in 0..7) continue
            for (dc in -1..1) {
                val nc = c + dc; if (nc !in 0..7) continue
                val t = b[nr * 8 + nc]
                if (dc == 0) { if (t < 0) quiet.add(i * 64 + nr * 8 + nc) }
                else if (t == 1 - turn) caps.add(i * 64 + nr * 8 + nc) else if (t < 0) quiet.add(i * 64 + nr * 8 + nc)
            }
        }
        caps.addAll(quiet); return caps.toIntArray()
    }
    override fun play(m: Int) {
        val f = m / 64; val t = m % 64
        b[t] = turn; b[f] = -1
        if ((turn == 0 && t / 8 == 0) || (turn == 1 && t / 8 == 7)) winner = turn
        else if (b.none { it == 1 - turn }) winner = turn
        turn = 1 - turn
    }
    override fun eval(p: Int): Int {
        var s = 0
        for (i in 0 until 64) {
            val v = b[i]; if (v < 0) continue
            val adv = if (v == 0) 7 - i / 8 else i / 8
            val x = 100 + adv * adv + (if (i % 8 == 0 || i % 8 == 7) 0 else 3)
            if (v == p) s += x else s -= x
        }
        return s
    }
}
