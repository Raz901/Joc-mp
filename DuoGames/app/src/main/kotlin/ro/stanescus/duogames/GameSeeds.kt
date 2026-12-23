package ro.stanescus.duogames

import kotlin.random.Random

// ======================================================================= Moară (Nine Men's Morris)
/**
 * Puncte 0..23: inel*8 + k, k = 0 stânga-sus, 1 sus, 2 dreapta-sus, 3 dreapta, 4 dreapta-jos, 5 jos, 6 stânga-jos, 7 stânga.
 * Mutări: plasare = 2400 + punct (24*100+to); mutare = from*100+to; eliminare = 2500 + punct.
 * Faza de zbor când jucătorului îi rămân 3 piese.
 */
class Morris : TurnGame() {
    override val id = "morris"
    val b = IntArray(24) { -1 }
    val hand = intArrayOf(9, 9)
    var pending = false      // urmează eliminarea unei piese adverse
    var sinceCapture = 0
    var lastMillBy = -1
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = Morris(); b.copyInto(g.b); hand.copyInto(g.hand); g.pending = pending; g.sinceCapture = sinceCapture; g.turn = turn; g.winner = winner; return g }
    fun onBoard(p: Int) = b.count { it == p }
    fun flying(p: Int) = hand[p] == 0 && onBoard(p) == 3
    private fun inMill(pt: Int, p: Int): Boolean = MILLS.any { m -> pt in m && m.all { b[it] == p } }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        if (pending) {
            val opp = 1 - turn
            val free = (0 until 24).filter { b[it] == opp && !inMill(it, opp) }
            val tg = if (free.isEmpty()) (0 until 24).filter { b[it] == opp } else free
            for (t in tg) l.add(2500 + t)
            return l.toIntArray()
        }
        if (hand[turn] > 0) { for (i in 0 until 24) if (b[i] < 0) l.add(2400 + i); return l.toIntArray() }
        val fly = flying(turn)
        for (i in 0 until 24) {
            if (b[i] != turn) continue
            if (fly) { for (j in 0 until 24) if (b[j] < 0) l.add(i * 100 + j) }
            else for (j in ADJ[i]) if (b[j] < 0) l.add(i * 100 + j)
        }
        return l.toIntArray()
    }
    override fun play(m: Int) {
        val a = m / 100; val t = m % 100
        val p = turn
        if (a == 25) {
            b[t] = -1; pending = false; sinceCapture = 0
            endTurn(p)
            return
        }
        if (a == 24) { b[t] = p; hand[p]--; sinceCapture = 0 } else { b[a] = -1; b[t] = p; sinceCapture++ }
        if (inMill(t, p)) { pending = true; lastMillBy = p; return }
        endTurn(p)
    }
    private fun endTurn(p: Int) {
        val o = 1 - p
        if (hand[o] + onBoard(o) < 3) { winner = p; turn = o; return }
        turn = o
        if (hand[o] == 0 && moves().isEmpty()) { winner = p; return }
        if (sinceCapture >= 60) winner = DRAWN
    }
    override fun eval(p: Int): Int {
        val o = 1 - p
        var s = 120 * ((onBoard(p) + hand[p]) - (onBoard(o) + hand[o]))
        var two = 0; var twoO = 0
        for (m in MILLS) {
            val a = m.count { b[it] == p }; val c = m.count { b[it] == o }; val e = m.count { b[it] < 0 }
            if (a == 2 && e == 1) two++
            if (c == 2 && e == 1) twoO++
        }
        s += 30 * (two - twoO)
        var mob = 0; var mobO = 0
        for (i in 0 until 24) { if (b[i] == p) mob += ADJ[i].count { b[it] < 0 } else if (b[i] == o) mobO += ADJ[i].count { b[it] < 0 } }
        s += 4 * (mob - mobO)
        return s
    }
    companion object {
        val ADJ: Array<IntArray> = Array(24) { i ->
            val ring = i / 8; val k = i % 8
            val l = ArrayList<Int>()
            l.add(ring * 8 + (k + 1) % 8); l.add(ring * 8 + (k + 7) % 8)
            if (k % 2 == 1) { if (ring > 0) l.add((ring - 1) * 8 + k); if (ring < 2) l.add((ring + 1) * 8 + k) }
            l.toIntArray()
        }
        val MILLS: List<IntArray> = buildList {
            for (r in 0..2) { add(intArrayOf(r * 8, r * 8 + 1, r * 8 + 2)); add(intArrayOf(r * 8 + 2, r * 8 + 3, r * 8 + 4)); add(intArrayOf(r * 8 + 4, r * 8 + 5, r * 8 + 6)); add(intArrayOf(r * 8 + 6, r * 8 + 7, r * 8)) }
            for (k in intArrayOf(1, 3, 5, 7)) add(intArrayOf(k, 8 + k, 16 + k))
        }
    }
}

// ======================================================================= Mancala (Oware)
/** Oware: 12 gropi, 4 semințe, 2 sau 3 capturate înapoi, grand slam, obligația de a hrăni. Mutare = groapa (0..5 jucător 0, 6..11 jucător 1). */
class Oware : TurnGame() {
    override val id = "mancala"
    override fun scoreStrings(): Array<String>? = arrayOf("${store[0]}", "${store[1]}")
    val p = IntArray(12) { 4 }
    val store = IntArray(2)
    var plies = 0
    var lastCaptured = 0
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = Oware(); p.copyInto(g.p); store.copyInto(g.store); g.turn = turn; g.winner = winner; g.plies = plies; return g }
    private fun range(pl: Int) = if (pl == 0) 0..5 else 6..11
    private fun sow(pit: Int, apply: Boolean, arr: IntArray): Int {   // returnează ultima groapă
        var n = arr[pit]; var pos = pit
        if (apply) arr[pit] = 0
        while (n > 0) { pos = (pos + 1) % 12; if (pos == pit) continue; if (apply) arr[pos]++; n-- }
        return pos
    }
    private fun feeds(pl: Int, pit: Int): Boolean {
        val tmp = p.copyOf(); sow(pit, true, tmp)
        return range(1 - pl).any { tmp[it] > 0 }
    }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val cand = range(turn).filter { p[it] > 0 }
        val oppEmpty = range(1 - turn).all { p[it] == 0 }
        val l = if (oppEmpty) cand.filter { feeds(turn, it) } else cand
        return l.toIntArray()
    }
    override fun play(m: Int) {
        plies++
        val pl = turn
        val last = sow(m, true, p)
        lastCaptured = 0
        if (last in range(1 - pl)) {
            var pos = last; val got = ArrayList<Int>()
            while (pos in range(1 - pl) && (p[pos] == 2 || p[pos] == 3)) { got.add(pos); pos = (pos + 11) % 12 }
            val total = got.sumOf { p[it] }
            val oppTotal = range(1 - pl).sumOf { p[it] }
            if (got.isNotEmpty() && total < oppTotal) { for (g in got) { store[pl] += p[g]; lastCaptured += p[g]; p[g] = 0 } }
        }
        turn = 1 - turn
        if (store[0] >= 25) { winner = 0; return }
        if (store[1] >= 25) { winner = 1; return }
        if (store[0] == 24 && store[1] == 24) { winner = DRAWN; return }
        if (moves().isEmpty()) {
            // jucătorul la mutare nu poate muta: semințele rămase merg la proprietarul gropilor
            for (i in 0 until 6) store[0] += p[i]; for (i in 6 until 12) store[1] += p[i]
            java.util.Arrays.fill(p, 0)
            winner = if (store[0] > store[1]) 0 else if (store[1] > store[0]) 1 else DRAWN
            return
        }
        if (plies > 400) {
            for (i in 0 until 6) store[0] += p[i]; for (i in 6 until 12) store[1] += p[i]
            java.util.Arrays.fill(p, 0)
            winner = if (store[0] > store[1]) 0 else if (store[1] > store[0]) 1 else DRAWN
        }
    }
    override fun eval(p0: Int): Int {
        val o = 1 - p0
        return 100 * (store[p0] - store[o]) + 4 * (range(p0).sumOf { p[it] } - range(o).sumOf { p[it] }) + 3 * (range(p0).count { p[it] > 0 } - range(o).count { p[it] > 0 })
    }
}

// ======================================================================= Kalah
/** Kalah(6,4): extra mutare dacă ultima sămânță cade în magazie, captură pe groapă proprie goală. Mutare = groapa locală 0..5. */
class Kalah : TurnGame() {
    override val id = "kalah"
    override fun scoreStrings(): Array<String>? = arrayOf("${store[0]}", "${store[1]}")
    val p = Array(2) { IntArray(6) { 4 } }
    val store = IntArray(2)
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = Kalah(); for (i in 0..1) p[i].copyInto(g.p[i]); store.copyInto(g.store); g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else (0..5).filter { p[turn][it] > 0 }.toIntArray()
    override fun play(m: Int) {
        val pl = turn
        var n = p[pl][m]; p[pl][m] = 0
        // poziții: 0..5 gropile proprii, 6 magazia proprie, 7..12 gropile adversarului
        var pos = m
        while (n > 0) {
            pos = (pos + 1) % 13
            if (pos < 6) p[pl][pos]++ else if (pos == 6) store[pl]++ else p[1 - pl][pos - 7]++
            n--
        }
        var extra = false
        if (pos == 6) extra = true
        else if (pos < 6 && p[pl][pos] == 1 && p[1 - pl][5 - pos] > 0) {
            store[pl] += 1 + p[1 - pl][5 - pos]; p[pl][pos] = 0; p[1 - pl][5 - pos] = 0
        }
        if (p[0].all { it == 0 } || p[1].all { it == 0 }) {
            for (i in 0..1) { store[i] += p[i].sum(); java.util.Arrays.fill(p[i], 0) }
            winner = if (store[0] > store[1]) 0 else if (store[1] > store[0]) 1 else DRAWN
            turn = 1 - pl; return
        }
        if (!extra) turn = 1 - pl
    }
    override fun eval(p0: Int): Int { val o = 1 - p0; return 100 * (store[p0] - store[o]) + 3 * (p[p0].sum() - p[o].sum()) }
}

// ======================================================================= Hex
/** Hex 11x11 (fără regula de schimb). Jucătorul 0 unește sus-jos, jucătorul 1 stânga-dreapta. */
class Hex(val n: Int = 11) : TurnGame() {
    override val id = "hex"
    val b = IntArray(n * n) { -1 }
    var count = 0
    private val par = Array(2) { IntArray(n * n + 2) { it } }   // n*n, n*n+1 = margini
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = Hex(n); b.copyInto(g.b); for (i in 0..1) par[i].copyInto(g.par[i]); g.count = count; g.turn = turn; g.winner = winner; return g }
    private fun find(pl: Int, x: Int): Int { var a = x; val d = par[pl]; while (d[a] != a) { d[a] = d[d[a]]; a = d[a] }; return a }
    private fun union(pl: Int, a: Int, c: Int) { val x = find(pl, a); val y = find(pl, c); if (x != y) par[pl][x] = y }
    override fun moves(): IntArray { if (winner != ONGOING) return IntArray(0); return (0 until n * n).filter { b[it] < 0 }.toIntArray() }
    override fun play(m: Int) {
        val r = m / n; val c = m % n; val p = turn
        b[m] = p; count++
        for ((dr, dc) in NB) { val rr = r + dr; val cc = c + dc; if (rr in 0 until n && cc in 0 until n && b[rr * n + cc] == p) union(p, m, rr * n + cc) }
        if (p == 0) { if (r == 0) union(0, m, n * n); if (r == n - 1) union(0, m, n * n + 1) }
        else { if (c == 0) union(1, m, n * n); if (c == n - 1) union(1, m, n * n + 1) }
        if (find(p, n * n) == find(p, n * n + 1)) winner = p
        turn = 1 - turn
    }
    /** Distanța minimă (număr de piese de adăugat) pentru p, ca evaluare. */
    private fun dist(p: Int): Int {
        val INF = 1 shl 20
        val d = IntArray(n * n) { INF }
        val dq = java.util.ArrayDeque<Int>()
        // 0-1 BFS
        val order = ArrayList<Int>()
        for (i in 0 until n) {
            val s = if (p == 0) i else i * n
            val cost = if (b[s] == p) 0 else if (b[s] < 0) 1 else INF
            if (cost < INF) { d[s] = cost; if (cost == 0) dq.addFirst(s) else dq.addLast(s) }
        }
        while (dq.isNotEmpty()) {
            val x = dq.pollFirst(); val r = x / n; val c = x % n
            for ((dr, dc) in NB) {
                val rr = r + dr; val cc = c + dc; if (rr !in 0 until n || cc !in 0 until n) continue
                val y = rr * n + cc; if (b[y] == 1 - p) continue
                val w = if (b[y] == p) 0 else 1
                if (d[x] + w < d[y]) { d[y] = d[x] + w; if (w == 0) dq.addFirst(y) else dq.addLast(y) }
            }
        }
        var best = INF
        for (i in 0 until n) { val e = if (p == 0) (n - 1) * n + i else i * n + n - 1; if (d[e] < best) best = d[e] }
        return best
    }
    override fun eval(p: Int): Int = (dist(1 - p) - dist(p)) * 30
    override val preferMcts get() = true
    override val playoutCap get() = n * n
    companion object { val NB = listOf(0 to -1, 0 to 1, -1 to 0, 1 to 0, -1 to 1, 1 to -1) }
}

// ======================================================================= Quarto
/** Fiecare jucător: plasează piesa primită, apoi alege piesa pentru adversar. Plasare = celulă 0..15; alegere = 100 + piesă. */
class Quarto : TurnGame() {
    override val id = "quarto"
    val b = IntArray(16) { -1 }
    val used = BooleanArray(16)
    var given = -1        // piesa de plasat
    var placing = false
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = Quarto(); b.copyInto(g.b); used.copyInto(g.used); g.given = given; g.placing = placing; g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        return if (placing) (0..15).filter { b[it] < 0 }.toIntArray() else (0..15).filter { !used[it] }.map { 100 + it }.toIntArray()
    }
    private fun lineWins(cells: IntArray): Boolean {
        for (c in cells) if (b[c] < 0) return false
        return (0..3).any { bit -> cells.all { (b[it] shr bit) and 1 == 1 } || cells.all { (b[it] shr bit) and 1 == 0 } }
    }
    fun wouldWin(cell: Int, piece: Int): Boolean { b[cell] = piece; val w = LINES.any { cell in it && lineWins(it) }; b[cell] = -1; return w }
    override fun play(m: Int) {
        if (m >= 100) { given = m - 100; used[given] = true; placing = true; turn = 1 - turn; return }
        b[m] = given; placing = false; given = -1
        if (LINES.any { m in it && lineWins(it) }) { winner = turn; return }
        if (b.none { it < 0 }) winner = DRAWN
    }
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves()
        if (r.nextInt(100) < intArrayOf(70, 30, 8, 0)[level]) return ms[r.nextInt(ms.size)]
        if (placing) {
            val win = ms.filter { wouldWin(it, given) }
            if (win.isNotEmpty()) return win[r.nextInt(win.size)]
            return null
        }
        // alegerea piesei: să nu permită victoria imediată
        val safe = ms.filter { m -> val pc = m - 100; (0..15).none { c -> b[c] < 0 && wouldWin(c, pc) } }
        if (safe.isNotEmpty()) return safe[r.nextInt(safe.size)]
        return ms[r.nextInt(ms.size)]
    }
    companion object {
        val LINES: List<IntArray> = buildList {
            for (i in 0..3) { add(IntArray(4) { i * 4 + it }); add(IntArray(4) { it * 4 + i }) }
            add(IntArray(4) { it * 5 }); add(IntArray(4) { 3 + it * 3 })
        }
    }
}

// ======================================================================= Dots and Boxes
/** 5x5 casete. Muchii: 0..29 orizontale (rând*5+col, rând 0..5), 30..59 verticale (30 + rând*6 + col, rând 0..4, col 0..5). */
class DotsBoxes(val w: Int = 5, val h: Int = 5) : TurnGame() {
    override val id = "dots"
    override fun scoreStrings(): Array<String>? = arrayOf("${score[0]}", "${score[1]}")
    val nH = (h + 1) * w
    val nE = nH + h * (w + 1)
    val e = BooleanArray(nE)
    val owner = IntArray(w * h) { -1 }
    val score = IntArray(2)
    var left = nE
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = DotsBoxes(w, h); e.copyInto(g.e); owner.copyInto(g.owner); score.copyInto(g.score); g.left = left; g.turn = turn; g.winner = winner; return g }
    fun boxEdges(bx: Int): IntArray { val r = bx / w; val c = bx % w; return intArrayOf(r * w + c, (r + 1) * w + c, nH + r * (w + 1) + c, nH + r * (w + 1) + c + 1) }
    fun sides(bx: Int): Int = boxEdges(bx).count { e[it] }
    fun boxesOf(edge: Int): IntArray {
        if (edge < nH) { val r = edge / w; val c = edge % w; val l = ArrayList<Int>(); if (r > 0) l.add((r - 1) * w + c); if (r < h) l.add(r * w + c); return l.toIntArray() }
        val k = edge - nH; val r = k / (w + 1); val c = k % (w + 1); val l = ArrayList<Int>(); if (c > 0) l.add(r * w + c - 1); if (c < w) l.add(r * w + c); return l.toIntArray()
    }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else (0 until nE).filter { !e[it] }.toIntArray()
    override fun play(m: Int) {
        e[m] = true; left--
        var got = 0
        for (bx in boxesOf(m)) if (sides(bx) == 4 && owner[bx] < 0) { owner[bx] = turn; score[turn]++; got++ }
        if (left == 0) { winner = if (score[0] > score[1]) 0 else if (score[1] > score[0]) 1 else DRAWN; return }
        if (got == 0) turn = 1 - turn
    }
    override fun eval(p: Int): Int = (score[p] - score[1 - p]) * 100
    /** Numărul de casete câștigate dacă adversarul ia lanțul în care ar intra mutarea m. */
    private fun givesThird(m: Int): Boolean = boxesOf(m).any { sides(it) == 2 }
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves()
        if (level == 0) return ms[r.nextInt(ms.size)]
        val taking = ms.filter { m -> boxesOf(m).any { sides(it) == 3 } }
        if (level >= 3 && left <= 14) return null           // căutare exactă în final
        if (taking.isNotEmpty()) {
            // la nivel avansat nu închidem ultimul lanț dacă ne costă (dublu-dealing nu e implementat) -> luăm mereu
            return taking[r.nextInt(taking.size)]
        }
        if (level == 1) return ms[r.nextInt(ms.size)]
        val safe = ms.filter { !givesThird(it) }
        if (safe.isNotEmpty()) return safe[r.nextInt(safe.size)]
        // sacrificiu minim: alegem muchia care oferă cel mai mic lanț
        var best = ms[0]; var bs = Int.MAX_VALUE
        for (m in ms) { val c = copy() as DotsBoxes; var cnt = 0; c.play(m); while (c.turn != turn && c.winner == ONGOING) { val t = c.moves().filter { x -> c.boxesOf(x).any { c.sides(it) == 3 } }; if (t.isEmpty()) break; c.play(t[0]); cnt++ }; if (cnt < bs) { bs = cnt; best = m } }
        return best
    }
}

// ======================================================================= SOS
/** 7x7. Mutare = celulă*2 + (0 = S, 1 = O). Formarea unui SOS aduce un punct și încă o mutare. */
class Sos(val n: Int = 7) : TurnGame() {
    override val id = "sos"
    override fun scoreStrings(): Array<String>? = arrayOf("${score[0]}", "${score[1]}")
    val b = IntArray(n * n) { -1 }   // 0 = S, 1 = O
    val score = IntArray(2)
    var filled = 0
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override fun copy(): TurnGame { val g = Sos(n); b.copyInto(g.b); score.copyInto(g.score); g.filled = filled; g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray { if (winner != ONGOING) return IntArray(0); val l = ArrayList<Int>(); for (i in 0 until n * n) if (b[i] < 0) { l.add(i * 2); l.add(i * 2 + 1) }; return l.toIntArray() }
    fun count(cell: Int, letter: Int): Int {
        val old = b[cell]; b[cell] = letter
        val r = cell / n; val c = cell % n; var k = 0
        for ((dr, dc) in D4) {
            if (letter == 1) {
                val r1 = r - dr; val c1 = c - dc; val r2 = r + dr; val c2 = c + dc
                if (r1 in 0 until n && c1 in 0 until n && r2 in 0 until n && c2 in 0 until n && b[r1 * n + c1] == 0 && b[r2 * n + c2] == 0) k++
            } else {
                for (s in intArrayOf(-1, 1)) {
                    val r1 = r + s * dr; val c1 = c + s * dc; val r2 = r + 2 * s * dr; val c2 = c + 2 * s * dc
                    if (r1 in 0 until n && c1 in 0 until n && r2 in 0 until n && c2 in 0 until n && b[r1 * n + c1] == 1 && b[r2 * n + c2] == 0) k++
                }
            }
        }
        b[cell] = old
        return k
    }
    override fun play(m: Int) {
        val cell = m / 2; val letter = m % 2
        val k = count(cell, letter)
        b[cell] = letter; filled++
        score[turn] += k
        if (filled == n * n) { winner = if (score[0] > score[1]) 0 else if (score[1] > score[0]) 1 else DRAWN; return }
        if (k == 0) turn = 1 - turn
    }
    override fun eval(p: Int): Int = (score[p] - score[1 - p]) * 100
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves()
        if (level == 0 && r.nextInt(100) < 70) return ms[r.nextInt(ms.size)]
        var bestK = 0; val best = ArrayList<Int>()
        for (m in ms) { val k = count(m / 2, m % 2); if (k > bestK) { bestK = k; best.clear(); best.add(m) } else if (k == bestK && k > 0) best.add(m) }
        if (bestK > 0) return best[r.nextInt(best.size)]
        if (level == 1) return ms[r.nextInt(ms.size)]
        // mutare sigură: după ea adversarul nu poate marca
        val safe = ArrayList<Int>()
        for (m in ms) {
            val cell = m / 2; b[cell] = m % 2
            var opp = false
            for (x in 0 until n * n) { if (b[x] >= 0) continue; if (count(x, 0) > 0 || count(x, 1) > 0) { opp = true; break } }
            b[cell] = -1
            if (!opp) safe.add(m)
        }
        if (safe.isNotEmpty()) return safe[r.nextInt(safe.size)]
        // altfel: mutarea care oferă cel mai puține puncte
        var bm = ms[0]; var bv = Int.MAX_VALUE
        for (m in ms) {
            val cell = m / 2; b[cell] = m % 2
            var mx = 0
            for (x in 0 until n * n) { if (b[x] >= 0) continue; mx = maxOf(mx, count(x, 0), count(x, 1)) }
            b[cell] = -1
            if (mx < bv) { bv = mx; bm = m }
        }
        return bm
    }
    companion object { val D4 = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1) }
}

// ======================================================================= Duelul cailor (Șahul cailor)
/** Doi cai pe tabla de șah; fiecare pătrat părăsit devine blocat. Pierde cine nu mai poate muta. Mutare = pătratul destinație. */
class KnightDuel : TurnGame() {
    override val id = "cai"
    val blocked = BooleanArray(64)
    val pos = intArrayOf(57, 6)      // b1 și g8
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init { blocked[57] = true; blocked[6] = true }
    override fun copy(): TurnGame { val g = KnightDuel(); blocked.copyInto(g.blocked); pos.copyInto(g.pos); g.turn = turn; g.winner = winner; return g }
    private fun gen(p: Int): IntArray {
        val l = ArrayList<Int>(); val r = pos[p] / 8; val c = pos[p] % 8
        for (k in 0 until 8) { val rr = r + KR[k]; val cc = c + KC[k]; if (rr in 0..7 && cc in 0..7 && !blocked[rr * 8 + cc]) l.add(rr * 8 + cc) }
        return l.toIntArray()
    }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else gen(turn)
    override fun play(m: Int) {
        pos[turn] = m; blocked[m] = true
        val prev = turn
        turn = 1 - turn
        if (gen(turn).isEmpty()) winner = prev
    }
    override fun eval(p: Int): Int = (gen(p).size - gen(1 - p).size) * 10
    companion object { val KR = intArrayOf(-2, -2, -1, -1, 1, 1, 2, 2); val KC = intArrayOf(-1, 1, -2, 2, -2, 2, -1, 1) }
}

// ======================================================================= Isolation
/** 7x7. Mută ca regina, apoi elimină un pătrat liber. Mutare = from*100+to, apoi 10000 + pătrat. Pierde cine nu poate muta. */
class Isolation(val n: Int = 7) : TurnGame() {
    override val id = "isolation"
    val blocked = BooleanArray(n * n)
    val pos = intArrayOf((n / 2) * n, (n / 2) * n + n - 1)
    var removing = false
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init { blocked[pos[0]] = true; blocked[pos[1]] = true }
    override fun copy(): TurnGame { val g = Isolation(n); blocked.copyInto(g.blocked); pos.copyInto(g.pos); g.removing = removing; g.turn = turn; g.winner = winner; return g }
    private fun reach(p: Int, out: ArrayList<Int>?): Int {
        var k = 0; val r = pos[p] / n; val c = pos[p] % n
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            var rr = r + dr; var cc = c + dc
            while (rr in 0 until n && cc in 0 until n && !blocked[rr * n + cc]) { k++; out?.add(pos[p] * 100 + rr * n + cc); rr += dr; cc += dc }
        }
        return k
    }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        if (removing) { for (i in 0 until n * n) if (!blocked[i]) l.add(10000 + i) } else reach(turn, l)
        return l.toIntArray()
    }
    override fun play(m: Int) {
        if (m >= 10000) {
            blocked[m - 10000] = true; removing = false
            val prev = turn; turn = 1 - turn
            if (reach(turn, null) == 0) winner = prev
            return
        }
        pos[turn] = m % 100; blocked[m % 100] = true; removing = true
        // dacă nu mai există pătrate libere de eliminat, trecem direct
        if ((0 until n * n).none { !blocked[it] }) { removing = false; val prev = turn; turn = 1 - turn; if (reach(turn, null) == 0) winner = prev }
    }
    override fun eval(p: Int): Int = (reach(p, null) - 2 * reach(1 - p, null)) * 5
}
