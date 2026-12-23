package ro.stanescus.duogames

import kotlin.random.Random

/** Harta originală a României pentru „Trasee feroviare” (joc de tip construit rute, fără legătură cu vreo hartă existentă). */
object TrMap {
    class R(val a: Int, val b: Int, val len: Int, val col: Int)   // col: 0..4 culori, -1 gri
    val names = listOf("Satu Mare", "Oradea", "Baia Mare", "Suceava", "Cluj", "Iași", "Bacău", "Tg. Mureș", "Brașov", "Arad", "Timișoara", "Sibiu", "Craiova", "București", "Galați", "Constanța", "Ploiești")
    val pos = listOf(0.20f to 0.05f, 0.07f to 0.25f, 0.38f to 0.07f, 0.70f to 0.06f, 0.30f to 0.34f, 0.90f to 0.18f, 0.80f to 0.37f, 0.52f to 0.38f, 0.63f to 0.57f,
        0.07f to 0.50f, 0.10f to 0.70f, 0.40f to 0.62f, 0.30f to 0.88f, 0.72f to 0.90f, 0.93f to 0.55f, 0.95f to 0.88f, 0.69f to 0.74f)
    val routes = listOf(
        R(0, 1, 2, -1), R(0, 2, 1, 0), R(1, 4, 2, 1), R(2, 4, 2, 2), R(2, 3, 4, 3), R(4, 7, 2, -1), R(7, 3, 3, 0), R(3, 5, 2, 1), R(3, 6, 2, 2), R(5, 6, 2, 3),
        R(5, 14, 3, 0), R(6, 14, 2, -1), R(6, 8, 3, 1), R(7, 8, 2, 3), R(7, 11, 2, 2), R(4, 11, 2, 0), R(1, 9, 2, 3), R(9, 10, 1, 1), R(9, 11, 3, -1), R(10, 12, 3, 2),
        R(11, 12, 2, 3), R(10, 11, 4, 4), R(11, 8, 2, 0), R(12, 13, 3, 1), R(8, 16, 1, 2), R(16, 13, 1, 3), R(8, 13, 2, -1), R(14, 15, 3, 3), R(14, 13, 3, 0), R(13, 15, 3, -1),
        R(8, 14, 3, 4), R(4, 9, 3, 4), R(11, 16, 3, 1)
    )
    val pts = intArrayOf(0, 1, 2, 4, 7)
    val dist: Array<IntArray> by lazy {
        val n = names.size; val d = Array(n) { IntArray(n) { 99 } }
        for (i in 0 until n) d[i][i] = 0
        for (r in routes) { d[r.a][r.b] = minOf(d[r.a][r.b], r.len); d[r.b][r.a] = d[r.a][r.b] }
        for (k in 0 until n) for (i in 0 until n) for (j in 0 until n) if (d[i][k] + d[k][j] < d[i][j]) d[i][j] = d[i][k] + d[k][j]
        d
    }
    /** Toate perechile de orașe suficient de îndepărtate: (a, b, valoare). */
    val ticketPool: List<IntArray> by lazy {
        val l = ArrayList<IntArray>(); val n = names.size
        for (i in 0 until n) for (j in i + 1 until n) if (dist[i][j] >= 8) l.add(intArrayOf(i, j, dist[i][j] + 1))
        l
    }
}

/** Cărți: 0..4 culori (câte 10), 5 = locomotivă (8). */
class Trains(val seed: Long = 81L) : TurnGame() {
    override val id = "trasee"
    override val hidden get() = true
    val nR = TrMap.routes.size
    var rng = Rng(seed)
    var deck = ArrayList<Int>()
    var discard = ArrayList<Int>()
    val face = IntArray(5) { -1 }
    val hand = Array(2) { IntArray(6) }
    val tickets = arrayOf(ArrayList<Int>(), ArrayList<Int>())
    var ticketDeck = ArrayList<Int>()
    val owner = IntArray(nR) { -1 }
    val trains = intArrayOf(20, 20)
    val rp = IntArray(2)            // puncte din rute
    var drawn = 0                   // cărți trase în tura curentă (0/1)
    var closing = -1                // jucătorul care a declanșat ultima rundă
    var passes = 0
    var moveNo = 0
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    var finalScore = IntArray(2)

    init {
        for (c in 0..4) repeat(10) { deck.add(c) }; repeat(8) { deck.add(5) }; rng.shuffle(deck)
        for (i in 0..4) face[i] = deck.removeAt(deck.size - 1)
        for (p in 0..1) repeat(4) { hand[p][deck.removeAt(deck.size - 1)]++ }
        val pool = ArrayList(TrMap.ticketPool.indices.toList()); rng.shuffle(pool); ticketDeck = ArrayList(pool.take(14))
        for (p in 0..1) { tickets[p].add(ticketDeck.removeAt(ticketDeck.size - 1)); tickets[p].add(ticketDeck.removeAt(ticketDeck.size - 1)) }
    }

    override fun scoreStrings(): Array<String>? = if (winner != ONGOING) arrayOf("${finalScore[0]}", "${finalScore[1]}") else arrayOf("${rp[0]}", "${rp[1]}")

    override fun copy(): TurnGame {
        val g = Trains(1L)
        g.rng = rng.copy(); g.deck = ArrayList(deck); g.discard = ArrayList(discard); face.copyInto(g.face)
        for (p in 0..1) { hand[p].copyInto(g.hand[p]); g.tickets[p].clear(); g.tickets[p].addAll(tickets[p]) }
        g.ticketDeck = ArrayList(ticketDeck); owner.copyInto(g.owner); trains.copyInto(g.trains); rp.copyInto(g.rp)
        g.drawn = drawn; g.closing = closing; g.passes = passes; g.moveNo = moveNo; g.turn = turn; g.winner = winner; finalScore.copyInto(g.finalScore)
        return g
    }

    // ---- mutări: 0..4 carte vizibilă, 5 pachet, 90 bilet, 100 + r*5 + c = ocupă ruta r cu culoarea c
    fun claimMove(r: Int, c: Int) = 100 + r * 5 + c
    fun canPay(p: Int, r: Int, c: Int): Boolean { val len = TrMap.routes[r].len; return hand[p][c] + hand[p][5] >= len && hand[p][c] > 0 }
    private fun cardsLeft() = deck.size + discard.size
    fun hasDrawable(): Boolean = face.any { it >= 0 } || cardsLeft() > 0

    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>(); val p = turn
        for (i in 0..4) if (face[i] >= 0 && !(drawn == 1 && face[i] == 5)) l.add(i)
        if (cardsLeft() > 0) l.add(5)
        if (drawn == 0) {
            if (ticketDeck.isNotEmpty()) l.add(90)
            for (r in 0 until nR) {
                if (owner[r] >= 0) continue; val rt = TrMap.routes[r]; if (rt.len > trains[p]) continue
                if (rt.col >= 0) { if (canPay(p, r, rt.col)) l.add(claimMove(r, rt.col)) } else for (c in 0..4) if (canPay(p, r, c)) l.add(claimMove(r, c))
            }
        }
        if (l.isEmpty()) l.add(PASS)
        return l.toIntArray()
    }

    private fun draw(): Int {
        if (deck.isEmpty() && discard.isNotEmpty()) { deck = ArrayList(discard); discard.clear(); rng.shuffle(deck) }
        return if (deck.isEmpty()) -1 else deck.removeAt(deck.size - 1)
    }

    private fun endTurn() {
        drawn = 0
        if (trains[turn] <= 2 && closing < 0) closing = turn
        val was = turn; turn = 1 - turn
        if (closing >= 0 && was != closing) finish()
        else if (passes >= 2) finish()
    }

    override fun play(m: Int) {
        if (winner != ONGOING) return
        val p = turn; moveNo++
        if (m == PASS) { passes++; endTurn(); return }
        passes = 0
        when {
            m in 0..4 -> {
                val c = face[m]; if (c < 0) return
                hand[p][c]++; face[m] = draw()
                if (c == 5 || drawn == 1 || !hasDrawable()) endTurn() else drawn = 1
            }
            m == 5 -> { val c = draw(); if (c >= 0) hand[p][c]++; if (drawn == 1 || !hasDrawable()) endTurn() else drawn = 1 }
            m == 90 -> { tickets[p].add(ticketDeck.removeAt(ticketDeck.size - 1)); endTurn() }
            m >= 100 -> {
                val r = (m - 100) / 5; val c = (m - 100) % 5; val len = TrMap.routes[r].len
                val k = minOf(len, hand[p][c]); val loco = len - k
                hand[p][c] -= k; hand[p][5] -= loco; repeat(k) { discard.add(c) }; repeat(loco) { discard.add(5) }
                owner[r] = p; trains[p] -= len; rp[p] += TrMap.pts[len.coerceAtMost(4)]
                endTurn()
            }
        }
    }

    // ---- scor final
    fun connected(p: Int, a: Int, b: Int): Boolean {
        val par = IntArray(TrMap.names.size) { it }
        fun f(x: Int): Int { var y = x; while (par[y] != y) y = par[y]; return y }
        for (r in 0 until nR) if (owner[r] == p) par[f(TrMap.routes[r].a)] = f(TrMap.routes[r].b)
        return f(a) == f(b)
    }
    fun ticketDone(p: Int, t: Int): Boolean { val tk = TrMap.ticketPool[t]; return connected(p, tk[0], tk[1]) }
    fun longest(p: Int): Int {
        val used = BooleanArray(nR); var best = 0
        fun dfs(v: Int, acc: Int) {
            if (acc > best) best = acc
            for (r in 0 until nR) if (owner[r] == p && !used[r]) { val rt = TrMap.routes[r]; val w = if (rt.a == v) rt.b else if (rt.b == v) rt.a else -1; if (w >= 0) { used[r] = true; dfs(w, acc + rt.len); used[r] = false } }
        }
        for (v in TrMap.names.indices) dfs(v, 0)
        return best
    }
    fun ticketPoints(p: Int): Int = tickets[p].sumOf { if (ticketDone(p, it)) TrMap.ticketPool[it][2] else -TrMap.ticketPool[it][2] }

    private fun finish() {
        val l0 = longest(0); val l1 = longest(1)
        for (p in 0..1) finalScore[p] = rp[p] + ticketPoints(p) + (if (longest(p) == maxOf(l0, l1) && maxOf(l0, l1) > 0) 10 else 0)
        winner = if (finalScore[0] > finalScore[1]) 0 else if (finalScore[1] > finalScore[0]) 1 else DRAWN
    }

    override fun eval(p: Int): Int = (rp[p] + ticketPoints(p) / 2 - rp[1 - p]) * 10

    // ---- adversarul calculator
    private fun targets(p: Int): Set<Int> {
        val n = TrMap.names.size; val out = HashSet<Int>()
        for (t in tickets[p]) {
            if (ticketDone(p, t)) continue
            val tk = TrMap.ticketPool[t]; val d = IntArray(n) { 999 }; val from = IntArray(n) { -1 }; val done = BooleanArray(n); d[tk[0]] = 0
            repeat(n) {
                var u = -1; for (i in 0 until n) if (!done[i] && (u < 0 || d[i] < d[u])) u = i
                if (u < 0 || d[u] >= 999) return@repeat; done[u] = true
                for (r in 0 until nR) { val rt = TrMap.routes[r]; val v = if (rt.a == u) rt.b else if (rt.b == u) rt.a else continue
                    if (owner[r] == 1 - p) continue; val w = if (owner[r] == p) 0 else rt.len
                    if (d[u] + w < d[v]) { d[v] = d[u] + w; from[v] = r } }
            }
            var v = tk[1]; if (d[v] >= 999) continue
            while (v != tk[0]) { val r = from[v]; if (r < 0) break; if (owner[r] < 0) out.add(r); val rt = TrMap.routes[r]; v = if (rt.a == v) rt.b else rt.a }
        }
        return out
    }

    override fun aiMove(level: Int, r: Random): Int? {
        val mv = legal(); if (mv.size == 1) return mv[0]
        val p = turn; val lv = level.coerceIn(0, 3)
        if (r.nextDouble() < doubleArrayOf(0.4, 0.2, 0.08, 0.0)[lv]) return mv[r.nextInt(mv.size)]
        val tg = targets(p)
        var best = -1; var bs = -1.0
        for (m in mv) if (m >= 100) { val ri = (m - 100) / 5; val rt = TrMap.routes[ri]
            val s = TrMap.pts[rt.len.coerceAtMost(4)] + rt.len * 0.4 + (if (tg.contains(ri)) 6.0 else 0.0) - (if (trains[p] - rt.len < 0) 99 else 0) + r.nextDouble() * 0.5
            if (s > bs) { bs = s; best = m } }
        if (best >= 0 && (tg.isNotEmpty() || r.nextDouble() < 0.7 || trains[p] < 8)) return best
        // altfel trage cărți utile pentru rutele țintă
        val want = HashSet<Int>(); for (ri in tg) { val c = TrMap.routes[ri].col; if (c >= 0) want.add(c) else for (k in 0..4) want.add(k) }
        var pick = -1
        for (i in 0..4) if (mv.contains(i) && face[i] >= 0 && (want.contains(face[i]) || (face[i] == 5 && drawn == 0 && lv >= 1))) { pick = i; break }
        if (pick >= 0) return pick
        if (drawn == 0 && mv.contains(90) && tickets[p].all { ticketDone(p, it) } && trains[p] > 10) return 90
        return if (mv.contains(5)) 5 else mv.first { it in 0..4 || it == 90 || it >= 100 }
    }
}
