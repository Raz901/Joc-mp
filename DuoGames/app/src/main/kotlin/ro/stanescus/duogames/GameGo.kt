package ro.stanescus.duogames

import kotlin.random.Random

/**
 * Go: libertăți, capturi, sinucidere interzisă, Ko simplu + Superko pozițional (în partida reală),
 * Komi configurabil, scor pe suprafață (reguli chinezești) cu marcarea grupurilor moarte.
 * Negrul = jucătorul 0 (mută primul). Mutare = punct (r*n+c) sau PASS.
 */
class Go(val n: Int, val komi: Double = if (n >= 19) 7.5 else 6.5) : TurnGame() {
    override val id = "go$n"
    override fun scoreStrings(): Array<String>? = arrayOf("${"%.1f".format(areaScore().first)}", "${"%.1f".format(areaScore().second)}")
    private val nn = n * n
    val b = IntArray(nn) { -1 }
    override var turn = 0
        private set
    var passes = 0
    var ko = -1
    val caps = IntArray(2)
    var moveCount = 0
    var lastMove = -1
    var hash = 0L
    var hist: HashSet<Long>? = HashSet<Long>().also { it.add(0L) }
    var deadMask: BooleanArray? = null
    private var autoDead: BooleanArray? = null
    private var resultCache = -3
    private val nb: Array<IntArray> = nbrCache.getOrPut(n) { Array(n * n) { i ->
        val r = i / n; val c = i % n
        val l = ArrayList<Int>(4)
        if (r > 0) l.add(i - n); if (r < n - 1) l.add(i + n); if (c > 0) l.add(i - 1); if (c < n - 1) l.add(i + 1)
        l.toIntArray()
    } }
    private val stack = IntArray(nn)
    private val seen = IntArray(nn)
    private var stamp = 0
    private val grp = IntArray(nn)
    private var grpN = 0
    private val capBuf = IntArray(nn)
    private var capN = 0

    override fun copy(): TurnGame {
        val g = Go(n, komi)
        b.copyInto(g.b); g.turn = turn; g.passes = passes; g.ko = ko; caps.copyInto(g.caps)
        g.moveCount = moveCount; g.lastMove = lastMove; g.hash = hash; g.hist = null
        return g
    }
    override fun snapshot(): TurnGame {
        val g = copy() as Go
        g.hist = hist?.let { HashSet(it) }; g.deadMask = deadMask?.copyOf(); g.resultCache = resultCache; g.autoDead = autoDead
        return g
    }

    fun load(rows: List<String>, next: Int) {
        for (r in 0 until n) for (c in 0 until n) b[r * n + c] = -1
        for ((r, row) in rows.withIndex()) for ((c, ch) in row.withIndex()) b[r * n + c] = when (ch) { 'X' -> 0; 'O' -> 1; else -> -1 }
        turn = next; ko = -1; passes = 0; hash = 0
        for (i in 0 until nn) if (b[i] >= 0) hash = hash xor zob(i, b[i])
        hist = HashSet<Long>().also { it.add(hash) }; resultCache = -3
    }

    private fun zob(pt: Int, p: Int): Long {
        var x = (pt * 2 + p + 1).toLong() * -0x61c8864680b583ebL
        x = x xor (x ushr 32); x *= -0x4b47d4a97a7d2ad1L; x = x xor (x ushr 29)
        return x
    }

    /** Colectează grupul din [pt]; returnează numărul de libertăți (grupul rămâne în grp/grpN). */
    private fun libs(pt: Int): Int {
        val col = b[pt]
        stamp++
        var sp = 0; stack[sp++] = pt; seen[pt] = stamp
        grpN = 0
        var libs = 0
        val libMark = stamp
        while (sp > 0) {
            val x = stack[--sp]
            grp[grpN++] = x
            for (y in nb[x]) {
                if (b[y] < 0) { if (seen[y] != -libMark) { seen[y] = -libMark; libs++ } }
                else if (b[y] == col && seen[y] != stamp) { seen[y] = stamp; stack[sp++] = y }
            }
        }
        return libs
    }

    private fun legalBasic(pt: Int, p: Int): Boolean {
        if (b[pt] >= 0 || pt == ko) return false
        for (y in nb[pt]) if (b[y] < 0) return true
        for (y in nb[pt]) if (b[y] == 1 - p && libs(y) == 1) return true
        for (y in nb[pt]) if (b[y] == p && libs(y) >= 2) return true
        return false
    }

    /** Aplică mutarea; returnează false (și anulează) dacă e sinucidere. */
    private fun apply(pt: Int, p: Int): Boolean {
        b[pt] = p; hash = hash xor zob(pt, p)
        capN = 0
        for (y in nb[pt]) {
            if (b[y] == 1 - p && libs(y) == 0) {
                for (k in 0 until grpN) { val s = grp[k]; capBuf[capN++] = s; b[s] = -1; hash = hash xor zob(s, 1 - p) }
            }
        }
        if (capN == 0 && libs(pt) == 0) { b[pt] = -1; hash = hash xor zob(pt, p); return false }
        return true
    }
    private fun undo(pt: Int, p: Int) {
        for (k in 0 until capN) { b[capBuf[k]] = 1 - p; hash = hash xor zob(capBuf[k], 1 - p) }
        b[pt] = -1; hash = hash xor zob(pt, p); capN = 0
    }

    private fun repeats(pt: Int, p: Int): Boolean {
        val h = hist ?: return false
        if (!apply(pt, p)) return false
        val rep = hash in h
        undo(pt, p)
        return rep
    }

    fun isLegalPoint(pt: Int): Boolean = legalBasic(pt, turn) && !repeats(pt, turn)

    private fun isOwnEye(pt: Int, p: Int): Boolean {
        for (y in nb[pt]) if (b[y] != p) return false
        val r = pt / n; val c = pt % n
        var total = 0; var own = 0
        for (dr in -1..1 step 2) for (dc in -1..1 step 2) {
            val rr = r + dr; val cc = c + dc
            if (rr in 0 until n && cc in 0 until n) { total++; if (b[rr * n + cc] == p) own++ }
        }
        return if (total == 4) own >= 3 else own == total
    }

    override fun legal(): IntArray {
        if (isOver()) return IntArray(0)
        val l = ArrayList<Int>()
        for (i in 0 until nn) if (isLegalPoint(i)) l.add(i)
        l.add(PASS)
        return l.toIntArray()
    }

    override fun moves(): IntArray {
        if (isOver()) return IntArray(0)
        val l = ArrayList<Int>()
        val any = b.any { it >= 0 }
        for (i in 0 until nn) {
            if (b[i] >= 0) continue
            if (any) {
                var near = false
                val r = i / n; val c = i % n
                loop@ for (dr in -2..2) for (dc in -2..2) { val rr = r + dr; val cc = c + dc; if (rr in 0 until n && cc in 0 until n && b[rr * n + cc] >= 0) { near = true; break@loop } }
                if (!near) continue
            }
            if (isLegalPoint(i) && !isOwnEye(i, turn)) l.add(i)
        }
        if (l.isEmpty()) { for (i in 0 until nn) if (b[i] < 0 && isLegalPoint(i) && !isOwnEye(i, turn)) l.add(i) }
        if (l.isEmpty()) l.add(PASS)
        return l.toIntArray()
    }

    override fun randomMove(r: Random): Int? {
        if (isOver()) return null
        for (t in 0 until 40) {
            val i = r.nextInt(nn)
            if (b[i] < 0 && legalBasic(i, turn) && !isOwnEye(i, turn)) return i
        }
        val l = ArrayList<Int>()
        for (i in 0 until nn) if (b[i] < 0 && legalBasic(i, turn) && !isOwnEye(i, turn)) l.add(i)
        return if (l.isEmpty()) PASS else l[r.nextInt(l.size)]
    }

    override fun play(m: Int) {
        moveCount++
        lastMove = m
        if (m == PASS) { passes++; ko = -1; turn = 1 - turn; resultCache = -3; return }
        passes = 0
        val p = turn
        apply(m, p)
        val captured = capN
        val firstCap = if (captured == 1) capBuf[0] else -1
        ko = -1
        if (captured == 1) {
            val lb = libs(m)
            if (grpN == 1 && lb == 1) ko = firstCap
        }
        caps[p] += captured
        hist?.add(hash)
        turn = 1 - turn
        resultCache = -3
    }

    fun isOver(): Boolean = passes >= 2 || moveCount >= 6 * nn

    // ------------------------------------------------------------ scor
    /** Estimează grupurile moarte prin simulări aleatorii (pozițional). */
    fun estimateDead(rnd: Random = Random(1)): BooleanArray {
        val own = IntArray(nn)
        val sims = if (n <= 9) 160 else if (n <= 13) 80 else 40
        for (s in 0 until sims) {
            val g = copy() as Go
            g.passes = 0
            var steps = 0
            var passesInRow = 0
            while (passesInRow < 2 && steps < 3 * nn) {
                val m = g.randomMove(rnd) ?: PASS
                g.play(m); steps++
                passesInRow = if (m == PASS) passesInRow + 1 else 0
            }
            val o = g.ownership()
            for (i in 0 until nn) own[i] += o[i]
        }
        val dead = BooleanArray(nn)
        for (i in 0 until nn) {
            val v = b[i]; if (v < 0) continue
            val sign = if (v == 0) 1 else -1
            if (own[i] * sign < 0) dead[i] = true   // în majoritatea simulărilor aparține adversarului
        }
        // grupul moare doar dacă majoritatea pietrelor sale sunt moarte
        val done = BooleanArray(nn)
        for (i in 0 until nn) {
            if (b[i] < 0 || done[i]) continue
            libs(i)
            var d = 0
            for (k in 0 until grpN) if (dead[grp[k]]) d++
            val kill = d * 2 > grpN
            for (k in 0 until grpN) { dead[grp[k]] = kill; done[grp[k]] = true }
        }
        return dead
    }

    /** +1 negru, -1 alb, 0 neutru pentru fiecare punct (reguli pe suprafață). */
    fun ownership(dead: BooleanArray? = null): IntArray {
        val o = IntArray(nn)
        val bd = IntArray(nn) { if (dead != null && dead[it]) -1 else b[it] }
        val vis = BooleanArray(nn)
        for (i in 0 until nn) {
            if (bd[i] >= 0) { o[i] = if (bd[i] == 0) 1 else -1; continue }
            if (vis[i]) continue
            val region = ArrayList<Int>(); val st = ArrayList<Int>(); st.add(i); vis[i] = true
            var touchB = false; var touchW = false
            while (st.isNotEmpty()) {
                val x = st.removeAt(st.size - 1); region.add(x)
                for (y in nb[x]) {
                    if (bd[y] == 0) touchB = true else if (bd[y] == 1) touchW = true
                    else if (!vis[y]) { vis[y] = true; st.add(y) }
                }
            }
            val v = if (touchB && !touchW) 1 else if (touchW && !touchB) -1 else 0
            for (x in region) o[x] = v
        }
        return o
    }

    fun areaScore(dead: BooleanArray? = null): Pair<Double, Double> {
        val o = ownership(dead)
        var bl = 0.0; var wh = komi
        for (v in o) if (v > 0) bl += 1 else if (v < 0) wh += 1
        return bl to wh
    }

    fun setDead(d: BooleanArray?) { deadMask = d; resultCache = -3 }
    fun currentDead(): BooleanArray {
        deadMask?.let { return it }
        autoDead?.let { return it }
        return estimateDead().also { autoDead = it }
    }

    override val winner: Int
        get() {
            if (!isOver()) return ONGOING
            if (resultCache != -3) return resultCache
            val (bl, wh) = areaScore(currentDead())
            resultCache = if (bl > wh) 0 else if (wh > bl) 1 else DRAWN
            return resultCache
        }

    override fun eval(p: Int): Int {
        val o = ownership()
        var s = 0
        for (v in o) s += v
        val diff = s - komi
        return ((if (p == 0) diff else -diff) * 10).toInt()
    }
    override val evalScale get() = 40.0
    override val preferMcts get() = true
    override val playoutCap get() = 2 * nn

    override fun aiMove(level: Int, r: Random): Int? {
        if (passes == 1) {
            // adversarul a dat pas: pasăm dacă suntem înainte
            val (bl, wh) = areaScore(estimateDead(r))
            val lead = if (turn == 0) bl - wh else wh - bl
            if (lead > 0) return PASS
        }
        return null
    }

    companion object { val nbrCache = HashMap<Int, Array<IntArray>>() }
}
