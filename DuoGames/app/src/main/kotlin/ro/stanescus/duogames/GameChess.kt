package ro.stanescus.duogames

import kotlin.math.abs

/**
 * Șah complet: rocadă, en passant, promovare, mat, pat, regula celor 50 de mutări,
 * triplă repetiție, material insuficient. Motor propriu (căutare Alpha-Beta + liniștire).
 * Piese: 1=pion 2=cal 3=nebun 4=turn 5=damă 6=rege; alb pozitiv, negru negativ. Rândul 0 = rândul 8.
 * Mutare: from | to<<6 | promovare<<12 (2..5).
 */
class Chess : TurnGame() {
    override val id = "chess"
    val b = IntArray(64)
    override var turn = 0
        private set
    var castle = 15      // 1=O-O alb, 2=O-O-O alb, 4=O-O negru, 8=O-O-O negru
    var ep = -1
    var half = 0
    var full = 1
    var hash = 0L
    var lastMove = -1
    private var hist: Hist? = null
    private val king = intArrayOf(60, 4)
    private class Hist(val h: Long, val prev: Hist?)
    private var cache: IntArray? = null
    private var wcache = -3

    init { load(START) }

    fun load(fen: String) {
        java.util.Arrays.fill(b, 0)
        val parts = fen.split(" ")
        var r = 0; var c = 0
        for (ch in parts[0]) {
            when {
                ch == '/' -> { r++; c = 0 }
                ch.isDigit() -> c += ch.digitToInt()
                else -> {
                    val t = "pnbrqk".indexOf(ch.lowercaseChar()) + 1
                    b[r * 8 + c] = if (ch.isUpperCase()) t else -t
                    if (t == 6) king[if (ch.isUpperCase()) 0 else 1] = r * 8 + c
                    c++
                }
            }
        }
        turn = if (parts.getOrElse(1) { "w" } == "w") 0 else 1
        val cs = parts.getOrElse(2) { "-" }
        castle = (if ('K' in cs) 1 else 0) or (if ('Q' in cs) 2 else 0) or (if ('k' in cs) 4 else 0) or (if ('q' in cs) 8 else 0)
        val e = parts.getOrElse(3) { "-" }
        ep = if (e == "-") -1 else (8 - e[1].digitToInt()) * 8 + (e[0] - 'a')
        half = parts.getOrElse(4) { "0" }.toInt(); full = parts.getOrElse(5) { "1" }.toInt()
        hash = computeHash(); hist = Hist(hash, null); cache = null; wcache = -3
    }

    override fun copy(): TurnGame {
        val g = Chess()
        b.copyInto(g.b); g.turn = turn; g.castle = castle; g.ep = ep; g.half = half; g.full = full
        g.hash = hash; g.hist = hist; g.lastMove = lastMove; king.copyInto(g.king)
        return g
    }

    private fun computeHash(): Long {
        var h = 0L
        for (i in 0 until 64) if (b[i] != 0) h = h xor Z[(b[i] + 6) * 64 + i]
        h = h xor Z[13 * 64 + castle]
        if (ep >= 0) h = h xor Z[13 * 64 + 16 + (ep and 7)]
        if (turn == 1) h = h xor Z[13 * 64 + 30]
        return h
    }

    // -------------------------------------------------------------- atacuri
    fun attacked(sq: Int, by: Int): Boolean {
        val r = sq / 8; val c = sq % 8
        val sgn = if (by == 0) 1 else -1
        val pr = if (by == 0) r + 1 else r - 1
        if (pr in 0..7) {
            if (c > 0 && b[pr * 8 + c - 1] == sgn) return true
            if (c < 7 && b[pr * 8 + c + 1] == sgn) return true
        }
        for (k in 0 until 8) {
            val rr = r + KR[k]; val cc = c + KC[k]
            if (rr in 0..7 && cc in 0..7 && b[rr * 8 + cc] == 2 * sgn) return true
            val r2 = r + DR[k]; val c2 = c + DC[k]
            if (r2 in 0..7 && c2 in 0..7 && b[r2 * 8 + c2] == 6 * sgn) return true
        }
        for (k in 0 until 8) {
            val dr = DR[k]; val dc = DC[k]
            val diag = k >= 4
            var rr = r + dr; var cc = c + dc
            while (rr in 0..7 && cc in 0..7) {
                val v = b[rr * 8 + cc]
                if (v != 0) {
                    if (v * sgn > 0) { val t = abs(v); if (t == 5 || (diag && t == 3) || (!diag && t == 4)) return true }
                    break
                }
                rr += dr; cc += dc
            }
        }
        return false
    }
    fun inCheck(p: Int): Boolean = attacked(king[p], 1 - p)

    // -------------------------------------------------------------- generare
    private fun gen(): IntArray {
        cache?.let { return it }
        val caps = ArrayList<Long>(); val quiet = ArrayList<Int>()
        val sgn = if (turn == 0) 1 else -1
        fun add(f: Int, t: Int, promo: Int = 0) {
            val m = f or (t shl 6) or (promo shl 12)
            if (!legalMove(m)) return
            val cap = abs(b[t]); val moved = abs(b[f])
            if (cap != 0 || promo != 0 || (moved == 1 && t == ep)) {
                val vic = if (cap == 0) 1 else cap
                caps.add(((vic * 10 - moved + (if (promo != 0) 8 else 0) + 100).toLong() shl 32) or m.toLong())
            } else quiet.add(m)
        }
        for (f in 0 until 64) {
            val v = b[f]
            if (v == 0 || v * sgn < 0) continue
            val r = f / 8; val c = f % 8
            when (abs(v)) {
                1 -> {
                    val dir = -sgn
                    val nr = r + dir
                    val startRow = if (turn == 0) 6 else 1
                    val lastRow = if (turn == 0) 0 else 7
                    if (nr in 0..7) {
                        if (b[nr * 8 + c] == 0) {
                            if (nr == lastRow) for (p in 5 downTo 2) add(f, nr * 8 + c, p) else add(f, nr * 8 + c)
                            if (r == startRow && b[(r + 2 * dir) * 8 + c] == 0) add(f, (r + 2 * dir) * 8 + c)
                        }
                        for (dc in intArrayOf(-1, 1)) {
                            val nc = c + dc; if (nc !in 0..7) continue
                            val t = nr * 8 + nc
                            if (b[t] * sgn < 0 || t == ep) {
                                if (b[t] * sgn < 0 && nr == lastRow) for (p in 5 downTo 2) add(f, t, p) else if (t != ep || b[t] == 0) add(f, t)
                            }
                        }
                    }
                }
                2 -> for (k in 0 until 8) {
                    val rr = r + KR[k]; val cc = c + KC[k]
                    if (rr in 0..7 && cc in 0..7 && b[rr * 8 + cc] * sgn <= 0) add(f, rr * 8 + cc)
                }
                6 -> {
                    for (k in 0 until 8) {
                        val rr = r + DR[k]; val cc = c + DC[k]
                        if (rr in 0..7 && cc in 0..7 && b[rr * 8 + cc] * sgn <= 0) add(f, rr * 8 + cc)
                    }
                    // rocadă
                    if (turn == 0 && f == 60 && !attacked(60, 1)) {
                        if (castle and 1 != 0 && b[61] == 0 && b[62] == 0 && b[63] == 4 && !attacked(61, 1)) add(60, 62)
                        if (castle and 2 != 0 && b[59] == 0 && b[58] == 0 && b[57] == 0 && b[56] == 4 && !attacked(59, 1)) add(60, 58)
                    }
                    if (turn == 1 && f == 4 && !attacked(4, 0)) {
                        if (castle and 4 != 0 && b[5] == 0 && b[6] == 0 && b[7] == -4 && !attacked(5, 0)) add(4, 6)
                        if (castle and 8 != 0 && b[3] == 0 && b[2] == 0 && b[1] == 0 && b[0] == -4 && !attacked(3, 0)) add(4, 2)
                    }
                }
                else -> {
                    val t = abs(v)
                    val from = if (t == 4) 0 else if (t == 3) 4 else 0
                    val to = if (t == 4) 4 else if (t == 3) 8 else 8
                    for (k in from until to) {
                        var rr = r + DR[k]; var cc = c + DC[k]
                        while (rr in 0..7 && cc in 0..7) {
                            val w = b[rr * 8 + cc]
                            if (w * sgn > 0) break
                            add(f, rr * 8 + cc)
                            if (w != 0) break
                            rr += DR[k]; cc += DC[k]
                        }
                    }
                }
            }
        }
        caps.sortByDescending { it }
        val out = IntArray(caps.size + quiet.size)
        var i = 0
        for (x in caps) out[i++] = (x and 0xffffffffL).toInt()
        for (x in quiet) out[i++] = x
        cache = out
        return out
    }

    private fun legalMove(m: Int): Boolean {
        val f = m and 63; val t = (m shr 6) and 63; val promo = m shr 12
        val pc = b[f]; val cap = b[t]
        var epSq = -1; var epPiece = 0
        b[t] = if (promo != 0) (if (pc > 0) promo else -promo) else pc
        b[f] = 0
        if (abs(pc) == 1 && t == ep && cap == 0 && (f and 7) != (t and 7)) { epSq = (f / 8) * 8 + (t and 7); epPiece = b[epSq]; b[epSq] = 0 }
        val ks = if (abs(pc) == 6) t else king[turn]
        val ok = !attacked(ks, 1 - turn)
        b[f] = pc; b[t] = cap
        if (epSq >= 0) b[epSq] = epPiece
        return ok
    }

    override fun moves(): IntArray { if (winner != ONGOING) return IntArray(0); return gen() }
    override fun legal(): IntArray = moves()
    override val usesQuiescence get() = true
    override fun captures(): IntArray = gen().filter { m -> val t = (m shr 6) and 63; b[t] != 0 || (m shr 12) != 0 || (abs(b[m and 63]) == 1 && t == ep) }.toIntArray()

    override fun play(m: Int) {
        val f = m and 63; val t = (m shr 6) and 63; val promo = m shr 12
        val pc = b[f]; val cap = b[t]
        val sgn = if (pc > 0) 1 else -1
        val type = abs(pc)
        var capture = cap != 0
        if (type == 1 && t == ep && cap == 0 && (f and 7) != (t and 7)) { b[(f / 8) * 8 + (t and 7)] = 0; capture = true }
        b[t] = if (promo != 0) sgn * promo else pc
        b[f] = 0
        if (type == 6) {
            king[turn] = t
            if (t - f == 2) { b[t - 1] = b[t + 1]; b[t + 1] = 0 }
            if (f - t == 2) { b[t + 1] = b[t - 2]; b[t - 2] = 0 }
            castle = castle and (if (turn == 0) 12 else 3)
        }
        if (f == 63 || t == 63) castle = castle and 14
        if (f == 56 || t == 56) castle = castle and 13
        if (f == 7 || t == 7) castle = castle and 11
        if (f == 0 || t == 0) castle = castle and 7
        ep = if (type == 1 && abs(t - f) == 16) (f + t) / 2 else -1
        half = if (type == 1 || capture) 0 else half + 1
        if (turn == 1) full++
        turn = 1 - turn
        lastMove = m
        hash = computeHash(); hist = Hist(hash, hist)
        cache = null; wcache = -3
    }

    override val winner: Int
        get() {
            if (wcache != -3) return wcache
            var w = ONGOING
            if (half >= 100) w = DRAWN
            else if (repetitions() >= 3) w = DRAWN
            else if (insufficient()) w = DRAWN
            else if (gen().isEmpty()) w = if (inCheck(turn)) 1 - turn else DRAWN
            wcache = w
            return w
        }

    private fun repetitions(): Int {
        var n = 0; var node = hist; var steps = 0
        while (node != null && steps <= half) { if (node.h == hash) n++; node = node.prev; steps++ }
        return n
    }
    private fun insufficient(): Boolean {
        var minors = 0; var bishopsW = 0
        for (i in 0 until 64) {
            val t = abs(b[i])
            if (t == 1 || t == 4 || t == 5) return false
            if (t == 2 || t == 3) { minors++; if (t == 3) bishopsW++ }
        }
        return minors <= 1 || (minors == bishopsW && minors == 2 && sameColorBishops())
    }
    private fun sameColorBishops(): Boolean {
        var col = -1
        for (i in 0 until 64) if (abs(b[i]) == 3) { val c = ((i / 8) + (i % 8)) and 1; if (col == -1) col = c else if (col != c) return false }
        return true
    }
    fun drawReason(): String = when {
        half >= 100 -> "Regula celor 50 de mutări"
        repetitions() >= 3 -> "Triplă repetiție"
        insufficient() -> "Material insuficient"
        else -> "Pat"
    }

    override fun eval(p: Int): Int {
        var s = 0; var mat = 0
        for (i in 0 until 64) { val v = b[i]; if (v != 0) { val t = abs(v); if (t in 2..5) mat += PV[t] } }
        val endgame = mat < 2600
        for (i in 0 until 64) {
            val v = b[i]; if (v == 0) continue
            val t = abs(v)
            val idx = if (v > 0) i else (7 - i / 8) * 8 + (i % 8)
            val pst = when (t) { 1 -> PP[idx]; 2 -> PN[idx]; 3 -> PB[idx]; 4 -> PR[idx]; 5 -> PQ[idx]; else -> if (endgame) PKE[idx] else PK[idx] }
            val x = PV[t] + pst
            if ((v > 0) == (p == 0)) s += x else s -= x
        }
        return s
    }

    companion object {
        const val START = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
        val KR = intArrayOf(-2, -2, -1, -1, 1, 1, 2, 2); val KC = intArrayOf(-1, 1, -2, 2, -2, 2, -1, 1)
        // 0..3 ortogonal, 4..7 diagonal
        val DR = intArrayOf(-1, 1, 0, 0, -1, -1, 1, 1); val DC = intArrayOf(0, 0, -1, 1, -1, 1, -1, 1)
        val PV = intArrayOf(0, 100, 320, 330, 500, 900, 0)
        val Z = LongArray(13 * 64 + 40).also { var x = 88172645463325252L; for (i in it.indices) { x = x xor (x shl 13); x = x xor (x ushr 7); x = x xor (x shl 17); it[i] = x } }
        val PP = intArrayOf(0,0,0,0,0,0,0,0, 50,50,50,50,50,50,50,50, 10,10,20,30,30,20,10,10, 5,5,10,25,25,10,5,5, 0,0,0,20,20,0,0,0, 5,-5,-10,0,0,-10,-5,5, 5,10,10,-20,-20,10,10,5, 0,0,0,0,0,0,0,0)
        val PN = intArrayOf(-50,-40,-30,-30,-30,-30,-40,-50, -40,-20,0,0,0,0,-20,-40, -30,0,10,15,15,10,0,-30, -30,5,15,20,20,15,5,-30, -30,0,15,20,20,15,0,-30, -30,5,10,15,15,10,5,-30, -40,-20,0,5,5,0,-20,-40, -50,-40,-30,-30,-30,-30,-40,-50)
        val PB = intArrayOf(-20,-10,-10,-10,-10,-10,-10,-20, -10,0,0,0,0,0,0,-10, -10,0,5,10,10,5,0,-10, -10,5,5,10,10,5,5,-10, -10,0,10,10,10,10,0,-10, -10,10,10,10,10,10,10,-10, -10,5,0,0,0,0,5,-10, -20,-10,-10,-10,-10,-10,-10,-20)
        val PR = intArrayOf(0,0,0,0,0,0,0,0, 5,10,10,10,10,10,10,5, -5,0,0,0,0,0,0,-5, -5,0,0,0,0,0,0,-5, -5,0,0,0,0,0,0,-5, -5,0,0,0,0,0,0,-5, -5,0,0,0,0,0,0,-5, 0,0,0,5,5,0,0,0)
        val PQ = intArrayOf(-20,-10,-10,-5,-5,-10,-10,-20, -10,0,0,0,0,0,0,-10, -10,0,5,5,5,5,0,-10, -5,0,5,5,5,5,0,-5, 0,0,5,5,5,5,0,-5, -10,5,5,5,5,5,0,-10, -10,0,5,0,0,0,0,-10, -20,-10,-10,-5,-5,-10,-10,-20)
        val PK = intArrayOf(-30,-40,-40,-50,-50,-40,-40,-30, -30,-40,-40,-50,-50,-40,-40,-30, -30,-40,-40,-50,-50,-40,-40,-30, -30,-40,-40,-50,-50,-40,-40,-30, -20,-30,-30,-40,-40,-30,-30,-20, -10,-20,-20,-20,-20,-20,-20,-10, 20,20,0,0,0,0,20,20, 20,30,10,0,0,10,30,20)
        val PKE = intArrayOf(-50,-40,-30,-20,-20,-30,-40,-50, -30,-20,-10,0,0,-10,-20,-30, -30,-10,20,30,30,20,-10,-30, -30,-10,30,40,40,30,-10,-30, -30,-10,30,40,40,30,-10,-30, -30,-10,20,30,30,20,-10,-30, -30,-30,0,0,0,0,-30,-30, -50,-30,-30,-30,-30,-30,-30,-50)
        fun sq(i: Int): String = "" + ('a' + i % 8) + (8 - i / 8)
        fun name(m: Int): String = sq(m and 63) + sq((m shr 6) and 63) + (if ((m shr 12) != 0) "?nbrq"[(m shr 12) - 1].toString() else "")
    }
}
