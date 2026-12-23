package ro.stanescus.duogames

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sign

/**
 * Dame englezești (8x8, piese care capturează doar înainte, regi pe un pas) și
 * dame internaționale (10x10, regi zburători, captură înapoi, regula majorității).
 * Capturile multiple se joacă pas cu pas (același jucător continuă). Mutare = from*n*n + to.
 * Piese: 1/2 = om/rege al jucătorului 0, 3/4 = om/rege al jucătorului 1.
 */
class Draughts(val n: Int, val intl: Boolean) : TurnGame() {
    override val id = if (intl) "dame10" else "dame8"
    val nn = n * n
    val b = IntArray(nn)
    val dead = BooleanArray(nn)
    var chain = -1
    var quiet = 0
    var plies = 0
    var lastCapture = false
    override var turn = 0
        private set
    override var winner = ONGOING
        private set

    init {
        val rows = if (intl) 4 else 3
        for (r in 0 until n) for (c in 0 until n) {
            if ((r + c) % 2 != 1) continue
            if (r < rows) b[r * n + c] = 3 else if (r >= n - rows) b[r * n + c] = 1
        }
    }

    private fun owner(v: Int) = (v - 1) / 2
    private fun isKing(v: Int) = v % 2 == 0
    private fun promoRow(p: Int) = if (p == 0) 0 else n - 1

    override fun copy(): TurnGame {
        val g = Draughts(n, intl)
        b.copyInto(g.b); dead.copyInto(g.dead)
        g.chain = chain; g.quiet = quiet; g.plies = plies; g.turn = turn; g.winner = winner; g.lastCapture = lastCapture
        return g
    }

    private fun inb(r: Int, c: Int) = r in 0 until n && c in 0 until n

    /** Adaugă în [out] salturile piesei v de pe sq, codificate (to shl 12) or capturat. */
    private fun jumps(sq: Int, v: Int, out: ArrayList<Int>) {
        val p = owner(v); val king = isKing(v)
        val r = sq / n; val c = sq % n
        for (k in 0 until 4) {
            val dr = DR[k]; val dc = DC[k]
            if (!king && !intl && dr != (if (p == 0) -1 else 1)) continue
            if (king && intl) {
                var rr = r + dr; var cc = c + dc
                while (inb(rr, cc) && b[rr * n + cc] == 0) { rr += dr; cc += dc }
                if (!inb(rr, cc)) continue
                val x = rr * n + cc; val w = b[x]
                if (owner(w) == p || dead[x]) continue
                var lr = rr + dr; var lc = cc + dc
                while (inb(lr, lc) && b[lr * n + lc] == 0) { out.add(((lr * n + lc) shl 12) or x); lr += dr; lc += dc }
            } else {
                val rr = r + dr; val cc = c + dc; val lr = r + 2 * dr; val lc = c + 2 * dc
                if (!inb(lr, lc)) continue
                val x = rr * n + cc; val w = b[x]
                if (w != 0 && owner(w) != p && !dead[x] && b[lr * n + lc] == 0) out.add(((lr * n + lc) shl 12) or x)
            }
        }
    }

    private fun dfs(sq: Int, v: Int): Int {
        val out = ArrayList<Int>(); jumps(sq, v, out)
        var best = 0
        for (e in out) {
            val to = e shr 12; val cap = e and 4095
            b[sq] = 0; b[to] = v; dead[cap] = true
            best = max(best, 1 + dfs(to, v))
            b[to] = 0; b[sq] = v; dead[cap] = false
        }
        return best
    }

    private fun gen(): IntArray {
        val res = ArrayList<Int>()
        if (chain >= 0) {
            val v = b[chain]; val out = ArrayList<Int>(); jumps(chain, v, out)
            if (intl) {
                var mx = 0; val vals = IntArray(out.size)
                for ((i, e) in out.withIndex()) {
                    val to = e shr 12; val cap = e and 4095
                    b[chain] = 0; b[to] = v; dead[cap] = true
                    vals[i] = 1 + dfs(to, v)
                    b[to] = 0; b[chain] = v; dead[cap] = false
                    mx = max(mx, vals[i])
                }
                for ((i, e) in out.withIndex()) if (vals[i] == mx) res.add(chain * nn + (e shr 12))
            } else for (e in out) res.add(chain * nn + (e shr 12))
            return res.toIntArray()
        }
        // capturi
        val steps = ArrayList<IntArray>() // from, to, value
        var mx = 0
        for (sq in 0 until nn) {
            val v = b[sq]; if (v == 0 || owner(v) != turn) continue
            val out = ArrayList<Int>(); jumps(sq, v, out)
            for (e in out) {
                val to = e shr 12; val cap = e and 4095
                var value = 1
                if (intl) { b[sq] = 0; b[to] = v; dead[cap] = true; value = 1 + dfs(to, v); b[to] = 0; b[sq] = v; dead[cap] = false }
                steps.add(intArrayOf(sq, to, value)); mx = max(mx, value)
            }
        }
        if (steps.isNotEmpty()) {
            for (s in steps) if (!intl || s[2] == mx) res.add(s[0] * nn + s[1])
            return res.toIntArray()
        }
        // mutări simple
        for (sq in 0 until nn) {
            val v = b[sq]; if (v == 0 || owner(v) != turn) continue
            val r = sq / n; val c = sq % n
            for (k in 0 until 4) {
                val dr = DR[k]; val dc = DC[k]
                if (isKing(v)) {
                    var rr = r + dr; var cc = c + dc
                    while (inb(rr, cc) && b[rr * n + cc] == 0) { res.add(sq * nn + rr * n + cc); if (!intl) break; rr += dr; cc += dc }
                } else if (dr == (if (turn == 0) -1 else 1)) {
                    val rr = r + dr; val cc = c + dc
                    if (inb(rr, cc) && b[rr * n + cc] == 0) res.add(sq * nn + rr * n + cc)
                }
            }
        }
        return res.toIntArray()
    }

    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else gen()

    override fun play(m: Int) {
        val f = m / nn; val t = m % nn
        val v = b[f]; val p = owner(v)
        val fr = f / n; val fc = f % n; val tr = t / n; val tc = t % n
        val dr = sign((tr - fr).toDouble()).toInt(); val dc = sign((tc - fc).toDouble()).toInt()
        var cap = -1
        var rr = fr + dr; var cc = fc + dc
        while (rr != tr || cc != tc) { val x = rr * n + cc; if (b[x] != 0) cap = x; rr += dr; cc += dc }
        b[f] = 0; b[t] = v
        plies++
        if (cap >= 0) {
            if (intl) dead[cap] = true else b[cap] = 0
            lastCapture = true
            var crowned = false
            if (!intl && !isKing(v) && promoRow(p) == tr) { b[t] = v + 1; crowned = true }
            if (!crowned) {
                val out = ArrayList<Int>(); jumps(t, b[t], out)
                if (out.isNotEmpty()) { chain = t; return }
            }
            quiet = 0
            endTurn(t)
        } else {
            lastCapture = false
            quiet = if (!isKing(v)) 0 else quiet + 1
            endTurn(t)
        }
    }

    private fun endTurn(t: Int) {
        for (x in 0 until nn) if (dead[x]) { b[x] = 0; dead[x] = false }
        val v = b[t]
        if (v != 0 && !isKing(v) && t / n == promoRow(owner(v))) b[t] = v + 1
        chain = -1
        val prev = turn
        turn = 1 - turn
        if (gen().isEmpty()) winner = prev
        else if (quiet >= (if (intl) 50 else 80) || plies > 600) winner = DRAWN
    }

    override fun eval(p: Int): Int {
        var s = 0
        for (i in 0 until nn) {
            val v = b[i]; if (v == 0) continue
            val o = owner(v); val r = i / n
            val adv = if (o == 0) (n - 1 - r) else r
            val base = if (isKing(v)) (if (intl) 300 else 180) else 100 + adv * 3
            val center = if (i % n in 2 until n - 2) 2 else 0
            if (o == p) s += base + center else s -= base + center
        }
        return s
    }

    companion object {
        val DR = intArrayOf(-1, -1, 1, 1); val DC = intArrayOf(-1, 1, -1, 1)
    }
}
