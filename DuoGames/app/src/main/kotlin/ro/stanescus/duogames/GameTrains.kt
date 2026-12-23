package ro.stanescus.duogames

import kotlin.random.Random

const val TR_NC = 8       // culori de cărți
const val TR_LOCO = 8     // indexul locomotivei

/** Harta României pentru „Trasee feroviare”: 33 de orașe la poziții geografice, rute simple și duble (în doi se poate ocupa una singură din două). */
object TrMap {
    class R(val a: Int, val b: Int, val len: Int, val col: Int, val twin: Int)   // col: 0..4 culori, -1 gri; twin: indexul rutei paralele sau -1
    private class C(val n: String, val lon: Double, val lat: Double)
    private val cs = listOf(
        C("Satu Mare", 22.88, 47.79), C("Baia Mare", 23.58, 47.66), C("Sighet", 23.89, 47.93), C("Oradea", 21.92, 47.05), C("Cluj", 23.60, 46.77), C("Bistrița", 24.49, 47.13),
        C("Suceava", 26.25, 47.65), C("Iași", 27.59, 47.16), C("Piatra Neamț", 26.37, 46.93), C("Bacău", 26.91, 46.57), C("Tg. Mureș", 24.56, 46.54), C("Alba Iulia", 23.57, 46.07),
        C("Arad", 21.31, 46.18), C("Timișoara", 21.23, 45.75), C("Deva", 22.90, 45.88), C("Sibiu", 24.15, 45.80), C("Brașov", 25.60, 45.65), C("M. Ciuc", 25.80, 46.36),
        C("Ploiești", 26.03, 44.94), C("Pitești", 24.87, 44.86), C("Rm. Vâlcea", 24.37, 45.10), C("Tg. Jiu", 23.28, 45.04), C("Drobeta", 22.66, 44.63), C("Craiova", 23.80, 44.32),
        C("București", 26.10, 44.43), C("Giurgiu", 25.97, 43.90), C("Buzău", 26.82, 45.15), C("Focșani", 27.18, 45.70), C("Galați", 28.05, 45.43), C("Brăila", 27.97, 45.27),
        C("Tulcea", 28.80, 45.18), C("Constanța", 28.65, 44.18), C("Călărași", 27.33, 44.20))
    val names: List<String> = cs.map { it.n }
    private const val LON0 = 20.1; private const val LON1 = 29.9; private const val LAT0 = 48.35; private const val LAT1 = 43.6
    fun nx(lon: Double) = ((lon - LON0) / (LON1 - LON0)).toFloat()
    fun ny(lat: Double) = ((LAT0 - lat) / (LAT0 - LAT1)).toFloat()
    val pos: List<Pair<Float, Float>> = cs.map { nx(it.lon) to ny(it.lat) }
    /** Orașe mari: capete de bilete. */
    val majors = setOf(0, 3, 4, 6, 7, 9, 12, 13, 15, 16, 18, 19, 23, 24, 28, 30, 31, 22, 11, 10, 5, 1)
    internal fun km(a: Int, b: Int): Double { val dx = (cs[a].lon - cs[b].lon) * 0.695 * 111.0; val dy = (cs[a].lat - cs[b].lat) * 111.0; return Math.sqrt(dx * dx + dy * dy) }
    /** Conturul aproximativ al țării (lon, lat), în sensul acelor de ceasornic. */
    val outline: List<DoubleArray> = listOf(
        doubleArrayOf(21.0, 48.0), doubleArrayOf(22.3, 48.4), doubleArrayOf(23.5, 47.98), doubleArrayOf(24.6, 47.95), doubleArrayOf(25.5, 47.95), doubleArrayOf(26.3, 48.25), doubleArrayOf(26.9, 48.2), doubleArrayOf(27.4, 47.7),
        doubleArrayOf(27.8, 47.2), doubleArrayOf(28.2, 46.6), doubleArrayOf(28.1, 45.6), doubleArrayOf(28.6, 45.3), doubleArrayOf(29.65, 45.25), doubleArrayOf(29.7, 44.85), doubleArrayOf(28.9, 44.65), doubleArrayOf(28.65, 43.75),
        doubleArrayOf(27.9, 43.95), doubleArrayOf(27.0, 44.15), doubleArrayOf(26.1, 43.7), doubleArrayOf(25.0, 43.7), doubleArrayOf(23.4, 43.8), doubleArrayOf(22.7, 44.2), doubleArrayOf(22.4, 44.6), doubleArrayOf(21.5, 44.85),
        doubleArrayOf(21.1, 45.3), doubleArrayOf(20.3, 45.8), doubleArrayOf(20.3, 46.2), doubleArrayOf(21.3, 46.5), doubleArrayOf(21.5, 47.0), doubleArrayOf(22.0, 47.6))
    /** Dunărea (lon, lat) și arcul Carpaților. */
    val danube: List<DoubleArray> = listOf(doubleArrayOf(20.3, 45.8), doubleArrayOf(21.3, 44.9), doubleArrayOf(22.5, 44.6), doubleArrayOf(23.0, 44.0), doubleArrayOf(24.5, 43.75), doubleArrayOf(26.0, 43.8), doubleArrayOf(27.3, 44.1), doubleArrayOf(28.0, 44.5),
        doubleArrayOf(27.95, 45.2), doubleArrayOf(28.3, 45.4), doubleArrayOf(29.2, 45.35), doubleArrayOf(29.65, 45.2))
    val carpathians: List<DoubleArray> = listOf(doubleArrayOf(24.0, 47.7), doubleArrayOf(24.9, 47.5), doubleArrayOf(25.6, 47.2), doubleArrayOf(25.95, 46.7), doubleArrayOf(26.0, 46.0), doubleArrayOf(26.1, 45.6), doubleArrayOf(25.5, 45.4),
        doubleArrayOf(24.7, 45.55), doubleArrayOf(23.8, 45.5), doubleArrayOf(22.9, 45.4), doubleArrayOf(22.1, 45.3))
    val mountainsWest: List<DoubleArray> = listOf(doubleArrayOf(22.4, 46.6), doubleArrayOf(22.9, 46.4), doubleArrayOf(23.3, 46.4), doubleArrayOf(23.6, 46.3))

  val pts = intArrayOf(0, 1, 2, 4, 7, 10)
    private val cache = HashMap<Int, TrNet>()
    /** Rețeaua de rute: 0 = puține drumuri, 1 = normal, 2 = multe drumuri. */
    @Synchronized fun net(level: Int): TrNet = cache.getOrPut(level.coerceIn(0, 2)) { TrNet(level.coerceIn(0, 2)) }
}

/** O rețea de rute (variantă de densitate). */
class TrNet(val level: Int) {
    private val base = listOf(
        intArrayOf(0, 1, 1), intArrayOf(0, 3, 0), intArrayOf(1, 2, 0), intArrayOf(1, 4, 0), intArrayOf(1, 5, 0), intArrayOf(3, 4, 1), intArrayOf(3, 12, 0), intArrayOf(4, 5, 0), intArrayOf(4, 10, 0), intArrayOf(4, 11, 0),
        intArrayOf(5, 6, 0), intArrayOf(5, 10, 0), intArrayOf(6, 7, 0), intArrayOf(6, 8, 0), intArrayOf(7, 8, 0), intArrayOf(7, 9, 0), intArrayOf(8, 9, 0), intArrayOf(8, 10, 0), intArrayOf(8, 17, 0), intArrayOf(9, 27, 0),
        intArrayOf(27, 28, 0), intArrayOf(27, 26, 0), intArrayOf(28, 29, 1), intArrayOf(29, 26, 0), intArrayOf(29, 30, 0), intArrayOf(28, 30, 0), intArrayOf(30, 31, 0), intArrayOf(31, 32, 0), intArrayOf(31, 24, 1), intArrayOf(32, 24, 0),
        intArrayOf(26, 18, 0), intArrayOf(26, 24, 0), intArrayOf(24, 18, 0), intArrayOf(24, 25, 0), intArrayOf(24, 19, 1), intArrayOf(24, 23, 0), intArrayOf(18, 16, 1), intArrayOf(16, 17, 0), intArrayOf(16, 15, 0), intArrayOf(16, 10, 0),
        intArrayOf(16, 26, 0), intArrayOf(16, 27, 0), intArrayOf(17, 10, 0), intArrayOf(15, 14, 0), intArrayOf(15, 11, 0), intArrayOf(15, 20, 0), intArrayOf(11, 10, 0), intArrayOf(11, 14, 0), intArrayOf(14, 13, 0), intArrayOf(14, 12, 0),
        intArrayOf(12, 13, 1), intArrayOf(20, 19, 0), intArrayOf(20, 21, 0), intArrayOf(19, 18, 0), intArrayOf(19, 23, 0), intArrayOf(21, 23, 0), intArrayOf(21, 22, 0), intArrayOf(22, 23, 0), intArrayOf(22, 13, 0), intArrayOf(21, 14, 0),
        intArrayOf(25, 23, 0), intArrayOf(32, 29, 0), intArrayOf(32, 28, 0), intArrayOf(2, 5, 0), intArrayOf(3, 14, 0), intArrayOf(10, 15, 0))
    private val extra = listOf(intArrayOf(0, 2, 0), intArrayOf(3, 13, 0), intArrayOf(4, 14, 0), intArrayOf(5, 8, 0), intArrayOf(6, 9, 0), intArrayOf(7, 28, 0), intArrayOf(9, 26, 0), intArrayOf(15, 19, 0), intArrayOf(14, 22, 0),
        intArrayOf(21, 19, 0), intArrayOf(27, 29, 0), intArrayOf(32, 25, 0), intArrayOf(17, 5, 0), intArrayOf(20, 24, 0), intArrayOf(12, 11, 0), intArrayOf(18, 27, 0))
    private fun connected(ls: List<IntArray>, skip: Int, n: Int): Boolean {
        val par = IntArray(n) { it }; fun f(x: Int): Int { var y = x; while (par[y] != y) y = par[y]; return y }
        for ((i, k) in ls.withIndex()) if (i != skip) par[f(k[0])] = f(k[1])
        val r = f(0); return (0 until n).all { f(it) == r }
    }
    private val links: List<IntArray> = run {
        val n = TrMap.names.size
        when (level) {
            2 -> { val l = ArrayList<IntArray>(); for ((i, k) in (base + extra).withIndex()) l.add(intArrayOf(k[0], k[1], if (k[2] == 1 || (i % 4 == 1 && TrMap.km(k[0], k[1]) > 100)) 1 else 0)); l }
            0 -> {
                var l = base.map { intArrayOf(it[0], it[1], 0) }.toMutableList()
                val orig = l.toList(); val order = orig.indices.sortedBy { (it * 37 + 11) % 61 }
                val target = (base.size * 0.68).toInt()
                for (idx in order) { if (l.size <= target) break; val cand = orig[idx]; val k = l.indexOf(cand); if (k < 0) continue
                    val deg = IntArray(n); for (e in l) { deg[e[0]]++; deg[e[1]]++ }
                    if (deg[cand[0]] <= 2 || deg[cand[1]] <= 2) continue
                    if (connected(l, k, n)) l.removeAt(k) }
                l
            }
            else -> base
        }
    }
    val routes: List<TrMap.R> = run {
        val l = ArrayList<TrMap.R>(); val seen = HashSet<Long>()
        for ((i, k) in links.withIndex()) {
            val a = k[0]; val b = k[1]; val key = minOf(a, b) * 100L + maxOf(a, b); if (!seen.add(key)) continue
            val len = Math.round(TrMap.km(a, b) / 62.0).toInt().coerceIn(1, 5)
            val c0 = (a * 3 + b * 5 + i) % TR_NC
            val gray = (a + b + i) % 4 == 0
            val col0 = if (gray) -1 else c0
            if (k[2] == 1) { val t = l.size; l.add(TrMap.R(a, b, len, col0, t + 1)); l.add(TrMap.R(a, b, len, if (gray) c0 else (c0 + 3) % TR_NC, t)) }
            else l.add(TrMap.R(a, b, len, col0, -1))
        }
        l
    }
    val dist: Array<IntArray> by lazy {
        val n = TrMap.names.size; val d = Array(n) { IntArray(n) { 99 } }
        for (i in 0 until n) d[i][i] = 0
        for (r in routes) { d[r.a][r.b] = minOf(d[r.a][r.b], r.len); d[r.b][r.a] = d[r.a][r.b] }
        for (k in 0 until n) for (i in 0 until n) for (j in 0 until n) if (d[i][k] + d[k][j] < d[i][j]) d[i][j] = d[i][k] + d[k][j]
        d
    }
    /** Perechi de orașe mari suficient de îndepărtate: (a, b, puncte). */
    val ticketPool: List<IntArray> by lazy {
        var th = 9; var l = ArrayList<IntArray>()
        while (th >= 4) { l = ArrayList(); val n = TrMap.names.size
            for (i in 0 until n) for (j in i + 1 until n) if (i in TrMap.majors && j in TrMap.majors && dist[i][j] >= th && dist[i][j] < 99) l.add(intArrayOf(i, j, dist[i][j] + 2 + maxOf(0, dist[i][j] - 8) / 3))
            if (l.size >= 24) break; th-- }
        l
    }
}

/**
 * Cărți: 8 culori (câte 12) și 14 locomotive. 45 de vagoane fiecare. La start fiecare primește 3 bilete și păstrează cel puțin 2;
 * mai târziu o acțiune de bilete oferă 3 și păstrezi cel puțin 1. Din două rute paralele se poate ocupa una singură.
 */
class Trains(val seed: Long = 81L, val level: Int = 1) : TurnGame() {
    val net = TrMap.net(level)
    override val id = "trasee"
    override val hidden get() = true
    val nR = net.routes.size
    var rng = Rng(seed)
    var deck = ArrayList<Int>()
    var discard = ArrayList<Int>()
    val face = IntArray(5) { -1 }
    val hand = Array(2) { IntArray(TR_NC + 1) }
    val tickets = arrayOf(ArrayList<Int>(), ArrayList<Int>())
    var ticketDeck = ArrayList<Int>()
    val owner = IntArray(nR) { -1 }
    val trains = intArrayOf(45, 45)
    val rp = IntArray(2)
    var drawn = 0
    var closing = -1
    var passes = 0
    var moveNo = 0
    var offer = ArrayList<Int>()        // bilete oferite jucătorului la rând
    var offerMin = 1
    var init1 = ArrayList<Int>()        // oferta de start a jucătorului 1
    var setupStage = 0                  // 0: alege jucătorul 0, 1: alege jucătorul 1, 2: joc
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    val finalScore = IntArray(2)
    val bonus = IntArray(2)             // bonus drum cel mai lung
    val ticketSum = IntArray(2)

    init {
        for (c in 0 until TR_NC) repeat(12) { deck.add(c) }; repeat(14) { deck.add(TR_LOCO) }; rng.shuffle(deck)
        for (i in 0..4) face[i] = deck.removeAt(deck.size - 1)
        for (p in 0..1) repeat(4) { hand[p][deck.removeAt(deck.size - 1)]++ }
        val pool = ArrayList(net.ticketPool.indices.toList()); rng.shuffle(pool); ticketDeck = ArrayList(pool.take(30))
        repeat(3) { offer.add(ticketDeck.removeAt(ticketDeck.size - 1)) }; offerMin = 2
        repeat(3) { init1.add(ticketDeck.removeAt(ticketDeck.size - 1)) }
    }

    override fun scoreStrings(): Array<String>? = if (winner != ONGOING) arrayOf("${finalScore[0]}", "${finalScore[1]}") else arrayOf("${rp[0]}", "${rp[1]}")

    override fun copy(): TurnGame {
        val g = Trains(1L, level)
        g.rng = rng.copy(); g.deck = ArrayList(deck); g.discard = ArrayList(discard); face.copyInto(g.face)
        for (p in 0..1) { hand[p].copyInto(g.hand[p]); g.tickets[p].clear(); g.tickets[p].addAll(tickets[p]) }
        g.ticketDeck = ArrayList(ticketDeck); owner.copyInto(g.owner); trains.copyInto(g.trains); rp.copyInto(g.rp)
        g.drawn = drawn; g.closing = closing; g.passes = passes; g.moveNo = moveNo; g.turn = turn; g.winner = winner
        g.offer = ArrayList(offer); g.offerMin = offerMin; g.init1 = ArrayList(init1); g.setupStage = setupStage
        finalScore.copyInto(g.finalScore); bonus.copyInto(g.bonus); ticketSum.copyInto(g.ticketSum)
        return g
    }

    // ---- mutări: 0..4 carte vizibilă, 5 pachet, 90 bilete noi, 100 + r*5 + c = ocupă ruta r cu culoarea c, 1000 + mască = păstrează biletele din ofertă
    fun claimMove(r: Int, c: Int) = 100 + r * TR_NC + c
    fun canPay(p: Int, r: Int, c: Int): Boolean { val len = net.routes[r].len; return hand[p][c] + hand[p][TR_LOCO] >= len && hand[p][c] > 0 }
    private fun cardsLeft() = deck.size + discard.size
    fun dist(a: Int, b: Int) = net.dist[a][b]
    fun hasDrawable(): Boolean = face.any { it >= 0 } || cardsLeft() > 0
    fun blocked(r: Int): Boolean { val t = net.routes[r].twin; return owner[r] >= 0 || (t >= 0 && owner[t] >= 0) }

    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>(); val p = turn
        if (offer.isNotEmpty()) { for (mask in 1 until (1 shl offer.size)) if (Integer.bitCount(mask) >= offerMin) l.add(1000 + mask); return l.toIntArray() }
        for (i in 0..4) if (face[i] >= 0 && !(drawn == 1 && face[i] == TR_LOCO)) l.add(i)
        if (cardsLeft() > 0) l.add(5)
        if (drawn == 0) {
            if (ticketDeck.isNotEmpty()) l.add(90)
            for (r in 0 until nR) {
                if (blocked(r)) continue; val rt = net.routes[r]; if (rt.len > trains[p]) continue
                if (rt.col >= 0) { if (canPay(p, r, rt.col)) l.add(claimMove(r, rt.col)) } else for (c in 0 until TR_NC) if (canPay(p, r, c)) l.add(claimMove(r, c))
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
        if (m in 1000..9000) {
            val mask = m - 1000
            val keep = ArrayList<Int>(); val back = ArrayList<Int>()
            for (i in offer.indices) if ((mask shr i) and 1 == 1) keep.add(offer[i]) else back.add(offer[i])
            if (keep.size < offerMin) return
            tickets[p].addAll(keep); for (t in back) ticketDeck.add(0, t)
            offer = ArrayList()
            if (setupStage == 0) { setupStage = 1; turn = 1; offer = ArrayList(init1); offerMin = 2; init1 = ArrayList() }
            else if (setupStage == 1) { setupStage = 2; turn = 0; offerMin = 1 }
            else endTurn()
            return
        }
        if (offer.isNotEmpty()) return
        if (m == PASS) { passes++; endTurn(); return }
        passes = 0
        when {
            m in 0..4 -> {
                val c = face[m]; if (c < 0) return
                hand[p][c]++; face[m] = draw()
                if (c == TR_LOCO || drawn == 1 || !hasDrawable()) endTurn() else drawn = 1
            }
            m == 5 -> { val c = draw(); if (c >= 0) hand[p][c]++; if (drawn == 1 || !hasDrawable()) endTurn() else drawn = 1 }
            m == 90 -> { repeat(minOf(3, ticketDeck.size)) { offer.add(ticketDeck.removeAt(ticketDeck.size - 1)) }; offerMin = 1 }
            m in 100..999 -> {
                val r = (m - 100) / TR_NC; val c = (m - 100) % TR_NC; val len = net.routes[r].len
                val k = minOf(len, hand[p][c]); val loco = len - k
                hand[p][c] -= k; hand[p][TR_LOCO] -= loco; repeat(k) { discard.add(c) }; repeat(loco) { discard.add(TR_LOCO) }
                owner[r] = p; trains[p] -= len; rp[p] += TrMap.pts[len.coerceAtMost(5)]
                endTurn()
            }
        }
    }

    // ---- scor final
    fun connected(p: Int, a: Int, b: Int): Boolean {
        val par = IntArray(TrMap.names.size) { it }
        fun f(x: Int): Int { var y = x; while (par[y] != y) y = par[y]; return y }
        for (r in 0 until nR) if (owner[r] == p) par[f(net.routes[r].a)] = f(net.routes[r].b)
        return f(a) == f(b)
    }
    fun ticketDone(p: Int, t: Int): Boolean { val tk = net.ticketPool[t]; return connected(p, tk[0], tk[1]) }
    fun longest(p: Int): Int {
        val used = BooleanArray(nR); var best = 0; var nodes = 0
        fun dfs(v: Int, acc: Int) {
            if (acc > best) best = acc
            if (++nodes > 400000) return
            for (r in 0 until nR) if (owner[r] == p && !used[r]) { val rt = net.routes[r]; val w = if (rt.a == v) rt.b else if (rt.b == v) rt.a else -1; if (w >= 0) { used[r] = true; dfs(w, acc + rt.len); used[r] = false } }
        }
        for (v in TrMap.names.indices) dfs(v, 0)
        return best
    }
    fun ticketPoints(p: Int): Int = tickets[p].sumOf { if (ticketDone(p, it)) net.ticketPool[it][2] else -net.ticketPool[it][2] }

    private fun finish() {
        val l0 = longest(0); val l1 = longest(1); val mx = maxOf(l0, l1)
        for (p in 0..1) { ticketSum[p] = ticketPoints(p); bonus[p] = if ((if (p == 0) l0 else l1) == mx && mx > 0) 10 else 0; finalScore[p] = rp[p] + ticketSum[p] + bonus[p] }
        winner = if (finalScore[0] > finalScore[1]) 0 else if (finalScore[1] > finalScore[0]) 1 else DRAWN
    }

    override fun eval(p: Int): Int = (rp[p] + ticketPoints(p) / 2 - rp[1 - p]) * 10

    // ---- adversarul calculator
    /** Costul (în vagoane) rămas ca să legi biletul t pentru p: rutele proprii costă 0, ale adversarului sunt blocate. */
    private fun pathInfo(p: Int, t: Int, out: HashSet<Int>?): Int {
        val n = TrMap.names.size; val tk = net.ticketPool[t]; val d = IntArray(n) { 999 }; val from = IntArray(n) { -1 }; val done = BooleanArray(n); d[tk[0]] = 0
        repeat(n) {
            var u = -1; for (i in 0 until n) if (!done[i] && (u < 0 || d[i] < d[u])) u = i
            if (u < 0 || d[u] >= 999) return@repeat; done[u] = true
            for (r in 0 until nR) { val rt = net.routes[r]; val v = if (rt.a == u) rt.b else if (rt.b == u) rt.a else continue
                if (owner[r] == 1 - p || (owner[r] < 0 && blocked(r))) continue; val w = if (owner[r] == p) 0 else rt.len
                if (d[u] + w < d[v]) { d[v] = d[u] + w; from[v] = r } }
        }
        val total = d[tk[1]]; if (total >= 999) return 999
        if (out != null) { var v = tk[1]; while (v != tk[0]) { val r = from[v]; if (r < 0) break; if (owner[r] < 0) out.add(r); val rt = net.routes[r]; v = if (rt.a == v) rt.b else rt.a } }
        return total
    }
    private fun targets(p: Int): Set<Int> { val out = HashSet<Int>(); for (t in tickets[p]) if (!ticketDone(p, t)) pathInfo(p, t, out); return out }

    override fun aiMove(level: Int, r: Random): Int? {
        val mv = legal(); if (mv.size == 1) return mv[0]
        val p = turn; val lv = level.coerceIn(0, 3)
        if (offer.isNotEmpty()) {
            val sc = offer.map { net.ticketPool[it][2] - pathInfo(p, it, null) * (if (lv >= 2) 1.0 else 0.6) }
            val idx = offer.indices.sortedByDescending { sc[it] }
            var mask = 0; var kept = 0; var budget = trains[p].toDouble()
            for (i in idx) { val cost = pathInfo(p, offer[i], null); if (kept < offerMin || (sc[i] > 1 && cost <= budget * 0.5 && lv >= 1)) { mask = mask or (1 shl i); kept++; budget -= cost * 0.7 } }
            return 1000 + mask
        }
        if (r.nextDouble() < doubleArrayOf(0.4, 0.2, 0.08, 0.0)[lv]) return mv[r.nextInt(mv.size)]
        val tg = targets(p)
        var best = -1; var bs = -1.0
        for (m in mv) if (m in 100..999) { val ri = (m - 100) / TR_NC; val rt = net.routes[ri]
            val s = TrMap.pts[rt.len.coerceAtMost(5)] + rt.len * 0.4 + (if (tg.contains(ri)) 6.0 else 0.0) + (if (trains[p] - rt.len < 0) -99 else 0) + r.nextDouble() * 0.5
            if (s > bs) { bs = s; best = m } }
        if (best >= 0 && (tg.isNotEmpty() || r.nextDouble() < 0.7 || trains[p] < 10)) return best
        val want = HashSet<Int>(); for (ri in tg) { val c = net.routes[ri].col; if (c >= 0) want.add(c) else for (k in 0 until TR_NC) want.add(k) }
        var pick = -1
        for (i in 0..4) if (mv.contains(i) && face[i] >= 0 && (want.contains(face[i]) || (face[i] == TR_LOCO && drawn == 0 && lv >= 1))) { pick = i; break }
        if (pick >= 0) return pick
        if (drawn == 0 && mv.contains(90) && tickets[p].all { ticketDone(p, it) } && trains[p] > 18) return 90
        return if (mv.contains(5)) 5 else mv.first { it in 0..4 || it == 90 || it in 100..999 }
    }
}
