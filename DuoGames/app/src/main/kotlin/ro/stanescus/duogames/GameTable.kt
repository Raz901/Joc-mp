package ro.stanescus.duogames

import kotlin.math.max

/**
 * Table (backgammon): 15 pucuri, zaruri cu dubluri (4 mutări), bară și reintrare, scoatere,
 * regula utilizării maxime a zarurilor, marț (gammon) și marț dublu (backgammon).
 * Jucătorul 0 (albe) mută de la 23 spre 0, jucătorul 1 (negre) de la 0 spre 23.
 * Mutare = from*8 + zar, from = 0..23 sau 24 = bara.
 */
class Table(seed: Long = 20260612L) : TurnGame() {
    override val id = "table"
    val pts = IntArray(24)            // + = albe (jucător 0), - = negre (jucător 1)
    val bar = IntArray(2)
    val off = IntArray(2)
    val rem = IntArray(4)
    var remN = 0
    val dice = IntArray(2)
    var rng = Rng(seed)
    var skipped = 0                   // ture sărite automat (pentru afișare)
    var lastSkippedPlayer = -1
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    private var cache: IntArray? = null

    init {
        pts[23] = 2; pts[12] = 5; pts[7] = 3; pts[5] = 5
        pts[0] = -2; pts[11] = -5; pts[16] = -3; pts[18] = -5
        roll()
        settle()
    }

    override val stochastic get() = true
    override val playoutCap get() = 140
    override val evalScale get() = 40.0

    override fun copy(): TurnGame {
        val g = Table(1)
        pts.copyInto(g.pts); bar.copyInto(g.bar); off.copyInto(g.off); rem.copyInto(g.rem); g.remN = remN
        dice.copyInto(g.dice); g.rng = rng.copy(); g.skipped = skipped; g.lastSkippedPlayer = lastSkippedPlayer; g.turn = turn; g.winner = winner
        return g
    }
    override fun determinize(p: Int, r: Rng): TurnGame { val g = copy() as Table; g.rng = Rng(r.next().toLong() * 31 + 7); return g }

    private fun roll() {
        dice[0] = rng.nextInt(6) + 1; dice[1] = rng.nextInt(6) + 1
        if (dice[0] == dice[1]) { remN = 4; for (i in 0..3) rem[i] = dice[0] } else { remN = 2; rem[0] = dice[0]; rem[1] = dice[1] }
        cache = null
    }

    private fun own(p: Int, idx: Int, a: IntArray = pts): Int = if (p == 0) a[idx] else -a[idx]
    private fun allHome(p: Int, a: IntArray, br: IntArray): Boolean {
        if (br[p] > 0) return false
        if (p == 0) { for (i in 6..23) if (a[i] > 0) return false } else { for (i in 0..17) if (a[i] < 0) return false }
        return true
    }
    private fun destOf(p: Int, from: Int, die: Int): Int = if (p == 0) (if (from == 24) 24 - die else from - die) else (if (from == 24) die - 1 else from + die)

    private fun legalStep(p: Int, from: Int, die: Int, a: IntArray, br: IntArray): Boolean {
        if (br[p] > 0 && from != 24) return false
        if (from == 24) { if (br[p] == 0) return false } else if (own(p, from, a) <= 0) return false
        val d = destOf(p, from, die)
        if (d in 0..23) return own(1 - p, d, a) < 2
        if (!allHome(p, a, br)) return false
        if (p == 0) { if (d == -1) return true; for (i in from + 1..23) if (a[i] > 0) return false; return true }
        if (d == 24) return true
        for (i in 0 until from) if (a[i] < 0) return false
        return true
    }

    private fun applyStep(p: Int, from: Int, die: Int, a: IntArray, br: IntArray, of: IntArray) {
        if (from == 24) br[p]-- else a[from] += if (p == 0) -1 else 1
        val d = destOf(p, from, die)
        if (d in 0..23) {
            if (own(1 - p, d, a) == 1) { a[d] = 0; br[1 - p]++ }
            a[d] += if (p == 0) 1 else -1
        } else of[p]++
    }

    private fun maxUse(p: Int, a: IntArray, br: IntArray, of: IntArray, r: IntArray, n: Int): Int {
        if (n == 0) return 0
        var best = 0
        val tried = BooleanArray(7)
        for (i in 0 until n) {
            val d = r[i]; if (tried[d]) continue
            tried[d] = true
            val rest = IntArray(n - 1); var k = 0; for (j in 0 until n) if (j != i) rest[k++] = r[j]
            val froms = if (br[p] > 0) intArrayOf(24) else IntArray(24) { it }
            for (f in froms) {
                if (!legalStep(p, f, d, a, br)) continue
                val a2 = a.copyOf(); val b2 = br.copyOf(); val o2 = of.copyOf()
                applyStep(p, f, d, a2, b2, o2)
                best = max(best, 1 + maxUse(p, a2, b2, o2, rest, n - 1))
                if (best == n) return best
            }
        }
        return best
    }

    private fun computeMoves(): IntArray {
        if (winner != ONGOING || remN == 0) return IntArray(0)
        val p = turn
        val remArr = rem.copyOf(remN)
        val best = maxUse(p, pts, bar, off, remArr, remN)
        if (best == 0) return IntArray(0)
        val res = ArrayList<Int>()
        val tried = BooleanArray(7)
        for (i in 0 until remN) {
            val d = rem[i]; if (tried[d]) continue
            tried[d] = true
            val rest = IntArray(remN - 1); var k = 0; for (j in 0 until remN) if (j != i) rest[k++] = rem[j]
            val froms = if (bar[p] > 0) intArrayOf(24) else IntArray(24) { it }
            for (f in froms) {
                if (!legalStep(p, f, d, pts, bar)) continue
                val a2 = pts.copyOf(); val b2 = bar.copyOf(); val o2 = off.copyOf()
                applyStep(p, f, d, a2, b2, o2)
                if (1 + maxUse(p, a2, b2, o2, rest, remN - 1) == best) res.add(f * 8 + d)
            }
        }
        if (best == 1 && remN == 2 && rem[0] != rem[1]) {
            val hi = max(rem[0], rem[1])
            if (res.any { it % 8 == hi }) return res.filter { it % 8 == hi }.toIntArray()
        }
        return res.toIntArray()
    }

    override fun moves(): IntArray { cache?.let { return it }; val m = computeMoves(); cache = m; return m }

    /** Dacă jucătorul curent nu poate muta, trece automat și aruncă pentru următorul. */
    private fun settle() {
        var guard = 0
        while (winner == ONGOING && moves().isEmpty() && guard < 40) {
            skipped++; lastSkippedPlayer = turn
            turn = 1 - turn; roll(); guard++
        }
    }

    override fun play(m: Int) {
        val from = m / 8; val die = m % 8
        val p = turn
        applyStep(p, from, die, pts, bar, off)
        var k = 0; var removed = false
        for (i in 0 until remN) { if (!removed && rem[i] == die) { removed = true } else rem[k++] = rem[i] }
        remN = k
        cache = null
        skipped = 0
        if (off[p] == 15) { winner = p; return }
        if (remN == 0 || moves().isEmpty()) { turn = 1 - turn; roll(); settle() }
    }

    /** Puncte de meci: 1 simplă, 2 marț, 3 marț dublu. */
    fun matchPoints(): Int {
        if (winner < 0) return 0
        val l = 1 - winner
        if (off[l] > 0) return 1
        var back = bar[l] > 0
        if (winner == 0) { for (i in 0..5) if (pts[i] < 0) back = true } else { for (i in 18..23) if (pts[i] > 0) back = true }
        return if (back) 3 else 2
    }

    fun pip(p: Int): Int {
        var s = bar[p] * 25
        for (i in 0 until 24) { val c = own(p, i); if (c > 0) s += c * (if (p == 0) i + 1 else 24 - i) }
        return s
    }

    override fun eval(p: Int): Int {
        if (winner != ONGOING) return if (winner == p) 100000 else -100000
        val o = 1 - p
        var s = pip(o) - pip(p)
        s += 25 * (off[p] - off[o])
        var blots = 0; var blotsO = 0; var made = 0; var madeO = 0
        for (i in 0 until 24) {
            val a = own(p, i); val b = own(o, i)
            if (a == 1) blots++ else if (a >= 2) made++
            if (b == 1) blotsO++ else if (b >= 2) madeO++
        }
        s += 4 * (made - madeO) - 5 * (blots - blotsO) + 12 * (bar[o] - bar[p])
        return s
    }
}
