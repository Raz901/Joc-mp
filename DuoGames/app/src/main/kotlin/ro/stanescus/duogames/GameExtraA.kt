package ro.stanescus.duogames

import kotlin.random.Random

// ======================================================================= Sudoku Duel
/** Același puzzle, jucători alternativ. Mutare = celulă*9 + (cifră-1). Corect +1, greșit −1 (celula rămâne goală). */
class SudokuDuel(val seed: Long = 61L, val holes: Int = 40) : TurnGame() {
    override val id = "sudoku"
    override fun scoreStrings(): Array<String>? = arrayOf("${score[0]}", "${score[1]}")
    var grid = IntArray(81)
    var sol = IntArray(81)
    val score = IntArray(2)
    var lastOk = true; var lastCell = -1
    val wrong = Array(81) { BooleanArray(10) }
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init { generate(Rng(seed)) }
    private fun ok(g: IntArray, c: Int, d: Int): Boolean {
        val r = c / 9; val k = c % 9
        for (i in 0 until 9) { if (g[r * 9 + i] == d || g[i * 9 + k] == d) return false }
        val br = r / 3 * 3; val bc = k / 3 * 3
        for (i in 0 until 3) for (j in 0 until 3) if (g[(br + i) * 9 + bc + j] == d) return false
        return true
    }
    /** Numără soluțiile până la [limit]. */
    private fun count(g: IntArray, limit: Int): Int {
        var best = -1; var bestN = 10; var bestMask = 0
        for (c in 0 until 81) if (g[c] == 0) {
            var m = 0; var n = 0
            for (d in 1..9) if (ok(g, c, d)) { m = m or (1 shl d); n++ }
            if (n < bestN) { bestN = n; best = c; bestMask = m; if (n <= 1) break }
        }
        if (best < 0) return 1
        if (bestN == 0) return 0
        var total = 0
        for (d in 1..9) if ((bestMask shr d) and 1 == 1) { g[best] = d; total += count(g, limit - total); g[best] = 0; if (total >= limit) break }
        return total
    }
    private fun fill(g: IntArray, r: Rng): Boolean {
        val c = g.indexOf(0); if (c < 0) return true
        val ds = (1..9).toMutableList(); r.shuffle(ds)
        for (d in ds) if (ok(g, c, d)) { g[c] = d; if (fill(g, r)) return true; g[c] = 0 }
        return false
    }
    private fun generate(r: Rng) {
        val g = IntArray(81); fill(g, r); sol = g.copyOf()
        val order = (0 until 81).toMutableList(); r.shuffle(order)
        var removed = 0
        for (c in order) {
            if (removed >= holes) break
            val v = g[c]; g[c] = 0
            if (count(g.copyOf(), 2) == 1) removed++ else g[c] = v
        }
        grid = g
    }
    override fun copy(): TurnGame { val g = SudokuDuel(1, 0); g.grid = grid.copyOf(); g.sol = sol.copyOf(); score.copyInto(g.score); g.lastOk = lastOk; g.lastCell = lastCell; for (i in 0 until 81) wrong[i].copyInto(g.wrong[i]); g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        for (c in 0 until 81) if (grid[c] == 0) for (d in 1..9) if (ok(grid, c, d) && !wrong[c][d]) l.add(c * 9 + d - 1)
        return if (l.isEmpty()) intArrayOf(PASS) else l.toIntArray()
    }
    override fun play(m: Int) {
        if (m == PASS) { winner = if (score[0] > score[1]) 0 else if (score[1] > score[0]) 1 else DRAWN; return }
        val c = m / 9; val d = m % 9 + 1; lastCell = c
        if (sol[c] == d) { grid[c] = d; score[turn]++; lastOk = true } else { score[turn]--; wrong[c][d] = true; lastOk = false }
        if (grid.all { it != 0 }) { winner = if (score[0] > score[1]) 0 else if (score[1] > score[0]) 1 else DRAWN; return }
        turn = 1 - turn
    }
    override fun eval(p: Int): Int = (score[p] - score[1 - p]) * 100
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves(); if (ms.size == 1) return ms[0]
        val good = ms.filter { sol[it / 9] == it % 9 + 1 }
        val err = intArrayOf(45, 20, 6, 0)[level]
        if (r.nextInt(100) < err || good.isEmpty()) return ms[r.nextInt(ms.size)]
        // preferă celula cu cei mai puțini candidați (logică „single”)
        return good.minByOrNull { c -> (1..9).count { ok(grid, it / 9, it % 9 + 1).let { _ -> ok(grid, c / 9, it) } } * 10 + r.nextInt(5) }
    }
}

// ======================================================================= Puzzle glisant
/** Fiecare jucător are propriul puzzle (același amestec), pe rând; primul care rezolvă câștigă. Mutare = indexul plăcii mutate. */
class SlidingDuel(val n: Int = 3, val seed: Long = 62L) : TurnGame() {
    override val id = "puzzle"
    val b = Array(2) { IntArray(n * n) }
    val movesMade = IntArray(2)
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init {
        val r = Rng(seed); val s = IntArray(n * n) { (it + 1) % (n * n) }
        var e = n * n - 1; var prev = -1
        repeat(if (n == 3) 90 else 55) {
            val nb = neighbors(e).filter { it != prev }; val t = nb[r.nextInt(nb.size)]
            s[e] = s[t]; s[t] = 0; prev = e; e = t
        }
        s.copyInto(b[0]); s.copyInto(b[1])
        if (solved(b[0])) { b[0][0] = b[0][1].also { b[0][1] = b[0][0] }.let { b[0][0] }; }
    }
    fun neighbors(i: Int): List<Int> { val r = i / n; val c = i % n; val l = ArrayList<Int>(); if (r > 0) l.add(i - n); if (r < n - 1) l.add(i + n); if (c > 0) l.add(i - 1); if (c < n - 1) l.add(i + 1); return l }
    fun solved(a: IntArray): Boolean { for (i in 0 until n * n - 1) if (a[i] != i + 1) return false; return true }
    override fun copy(): TurnGame { val g = SlidingDuel(n, 1); b[0].copyInto(g.b[0]); b[1].copyInto(g.b[1]); movesMade.copyInto(g.movesMade); g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val a = b[turn]; val e = a.indexOf(0)
        return neighbors(e).toIntArray()
    }
    override fun play(m: Int) {
        val a = b[turn]; val e = a.indexOf(0); a[e] = a[m]; a[m] = 0; movesMade[turn]++
        if (solved(a)) { winner = turn; return }
        if (movesMade[0] + movesMade[1] > 600) { winner = if (manh(b[0]) <= manh(b[1])) 0 else 1; return }
        turn = 1 - turn
    }
    fun manh(a: IntArray): Int { var s = 0; for (i in a.indices) { val v = a[i]; if (v != 0) s += Math.abs((v - 1) / n - i / n) + Math.abs((v - 1) % n - i % n) }; return s }
    override fun eval(p: Int): Int = manh(b[1 - p]) - manh(b[p])
    // IDA* pentru puzzle-uri mici
    private var nodes = 0
    private fun dfs(a: IntArray, e: Int, g: Int, bound: Int, prev: Int, path: IntArray): Int {
        val f = g + manh(a); if (f > bound) return f
        if (solved(a)) return -1
        if (++nodes > 400000) return Int.MAX_VALUE
        var mn = Int.MAX_VALUE
        for (t in neighbors(e)) { if (t == prev) continue
            a[e] = a[t]; a[t] = 0; path[g] = t
            val r = dfs(a, t, g + 1, bound, e, path)
            a[t] = a[e]; a[e] = 0
            if (r == -1) return -1
            if (r < mn) mn = r
        }
        return mn
    }
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves(); val a = b[turn].copyOf()
        if (r.nextInt(100) < intArrayOf(35, 12, 2, 0)[level]) return ms[r.nextInt(ms.size)]
        if (level >= 2 && n == 3) {
            nodes = 0; var bound = manh(a); val path = IntArray(80)
            while (bound < 60) { val res = dfs(a.copyOf(), a.indexOf(0), 0, bound, -1, path); if (res == -1) return path[0]; if (res == Int.MAX_VALUE) break; bound = res }
        }
        // greedy: minimizează Manhattan, fără a anula mutarea anterioară
        return ms.minByOrNull { t -> val c = a.copyOf(); c[a.indexOf(0)] = c[t]; c[t] = 0; manh(c) * 10 + r.nextInt(7) }
    }
}

// ======================================================================= Duel matematic
/** 10 întrebări pentru fiecare jucător, 4 variante. Mutare = indexul variantei (0..3). Timpul rămâne în UI (bonus de viteză: +0). */
class MathDuel(val seed: Long = 63L, val perPlayer: Int = 10) : TurnGame() {
    override val id = "matematic"
    override fun scoreStrings(): Array<String>? = arrayOf("${score[0]}", "${score[1]}")
    class Q(val text: String, val opts: IntArray, val right: Int)
    val qs: List<Q>
    val idx = IntArray(2)
    val score = IntArray(2)
    var lastCorrect = false
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init {
        val r = Rng(seed); val l = ArrayList<Q>()
        for (i in 0 until perPlayer * 2) {
            val k = i / 2          // dificultate crescătoare
            val a: Int; val b: Int; val ans: Int; val t: String
            when (r.nextInt(4)) {
                0 -> { a = 5 + r.nextInt(20 + k * 8); b = 5 + r.nextInt(20 + k * 8); ans = a + b; t = "$a + $b" }
                1 -> { a = 20 + r.nextInt(60 + k * 10); b = 5 + r.nextInt(a - 4); ans = a - b; t = "$a − $b" }
                2 -> { a = 2 + r.nextInt(8 + k / 2); b = 2 + r.nextInt(8 + k / 2); ans = a * b; t = "$a × $b" }
                else -> { b = 2 + r.nextInt(8); ans = 2 + r.nextInt(8 + k); a = ans * b; t = "$a ÷ $b" }
            }
            val opts = ArrayList<Int>(); opts.add(ans)
            while (opts.size < 4) { val d = ans + (r.nextInt(11) - 5).let { if (it == 0) 7 else it }; if (d > 0 && d !in opts) opts.add(d) }
            r.shuffle(opts); l.add(Q(t, opts.toIntArray(), opts.indexOf(ans)))
        }
        qs = l
    }
    fun current(p: Int): Q = qs[idx[p] * 2 + p]
    override fun copy(): TurnGame { val g = MathDuel(seed, perPlayer); idx.copyInto(g.idx); score.copyInto(g.score); g.lastCorrect = lastCorrect; g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else intArrayOf(0, 1, 2, 3)
    override fun play(m: Int) {
        val q = current(turn); lastCorrect = m == q.right; if (lastCorrect) score[turn]++
        idx[turn]++
        if (idx[0] >= perPlayer && idx[1] >= perPlayer) { winner = if (score[0] > score[1]) 0 else if (score[1] > score[0]) 1 else DRAWN; return }
        turn = 1 - turn
    }
    override fun eval(p: Int): Int = (score[p] - score[1 - p]) * 100
    override fun aiMove(level: Int, r: Random): Int? {
        val q = current(turn); val p = intArrayOf(55, 75, 90, 98)[level]
        return if (r.nextInt(100) < p) q.right else r.nextInt(4)
    }
}

// ======================================================================= Simon Memory
/** Jucătorii repetă secvența și adaugă o culoare nouă; cine greșește pierde. Mutare = culoarea 0..3. */
class Simon(val seed: Long = 64L, val maxLen: Int = 24) : TurnGame() {
    override val id = "simon"
    val seq = ArrayList<Int>()
    var pos = 0
    var rng = Rng(seed)
    var lastWrong = false
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init { seq.add(rng.nextInt(4)) }
    override fun copy(): TurnGame { val g = Simon(1, maxLen); g.seq.clear(); g.seq.addAll(seq); g.pos = pos; g.rng = rng.copy(); g.lastWrong = lastWrong; g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else intArrayOf(0, 1, 2, 3)
    override fun play(m: Int) {
        if (pos < seq.size) {
            if (m != seq[pos]) { lastWrong = true; winner = 1 - turn; return }
            pos++
        } else {
            seq.add(m); pos = 0; turn = 1 - turn
            if (seq.size > maxLen) winner = DRAWN
        }
    }
    override fun eval(p: Int): Int = 0
    override fun aiMove(level: Int, r: Random): Int? {
        if (pos < seq.size) {
            val err = intArrayOf(6, 3, 1, 0)[level] + (if (level < 3) seq.size / (2 + level * 2) else 0)
            return if (r.nextInt(100) < err) (seq[pos] + 1 + r.nextInt(3)) % 4 else seq[pos]
        }
        return r.nextInt(4)
    }
}

// ======================================================================= Labirint Duel
/** Același labirint, fiecare jucător își mișcă piesa; primul la ieșire câștigă. Mutare = direcție 0 sus, 1 dreapta, 2 jos, 3 stânga. */
class MazeDuel(val n: Int = 13, val seed: Long = 65L) : TurnGame() {
    override val id = "labirint"
    /** pereți: bit0 sus, bit1 dreapta, bit2 jos, bit3 stânga (1 = perete) */
    val walls = IntArray(n * n) { 15 }
    val pos = intArrayOf(0, 0)
    val steps = IntArray(2)
    val exit = n * n - 1
    var start0 = 0; var start1 = n - 1
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    val dr = intArrayOf(-1, 0, 1, 0); val dc = intArrayOf(0, 1, 0, -1)
    init {
        val r = Rng(seed); val seen = BooleanArray(n * n); val st = ArrayList<Int>()
        val start = (n / 2) * n + n / 2
        st.add(start); seen[start] = true
        while (st.isNotEmpty()) {
            val c = st.last(); val rr = c / n; val cc = c % n
            val ds = (0..3).filter { d -> val nr = rr + dr[d]; val nc = cc + dc[d]; nr in 0 until n && nc in 0 until n && !seen[nr * n + nc] }
            if (ds.isEmpty()) { st.removeAt(st.size - 1); continue }
            val d = ds[r.nextInt(ds.size)]; val nx = (rr + dr[d]) * n + cc + dc[d]
            walls[c] = walls[c] and (1 shl d).inv(); walls[nx] = walls[nx] and (1 shl ((d + 2) % 4)).inv()
            seen[nx] = true; st.add(nx)
        }
        // câteva pasaje suplimentare (labirint cu bucle)
        repeat(n) { val c = r.nextInt(n * n); val d = r.nextInt(4); val nr = c / n + dr[d]; val nc = c % n + dc[d]; if (nr in 0 until n && nc in 0 until n) { walls[c] = walls[c] and (1 shl d).inv(); walls[nr * n + nc] = walls[nr * n + nc] and (1 shl ((d + 2) % 4)).inv() } }
        pos[0] = 0; pos[1] = n * n - n   // colțuri stânga-sus și stânga-jos; ieșirea în centru
    }
    val goal get() = (n / 2) * n + n / 2
    override fun copy(): TurnGame { val g = MazeDuel(n, 1); walls.copyInto(g.walls); pos.copyInto(g.pos); steps.copyInto(g.steps); g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val w = walls[pos[turn]]; return (0..3).filter { (w shr it) and 1 == 0 }.toIntArray()
    }
    override fun play(m: Int) {
        val c = pos[turn]; pos[turn] = (c / n + dr[m]) * n + c % n + dc[m]; steps[turn]++
        if (pos[turn] == goal) { winner = turn; return }
        if (steps[0] + steps[1] > 800) { winner = if (dist(pos[0]) <= dist(pos[1])) 0 else 1; return }
        turn = 1 - turn
    }
    fun dist(from: Int): Int {
        val d = IntArray(n * n) { -1 }; val q = ArrayDeque<Int>(); q.add(from); d[from] = 0
        while (q.isNotEmpty()) { val c = q.removeFirst(); if (c == goal) return d[c]; for (k in 0..3) if ((walls[c] shr k) and 1 == 0) { val nx = (c / n + dr[k]) * n + c % n + dc[k]; if (d[nx] < 0) { d[nx] = d[c] + 1; q.add(nx) } } }
        return 999
    }
    override fun eval(p: Int): Int = dist(pos[1 - p]) - dist(pos[p])
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves(); if (r.nextInt(100) < intArrayOf(45, 20, 5, 0)[level]) return ms[r.nextInt(ms.size)]
        return ms.minByOrNull { m -> val c = pos[turn]; dist((c / n + dr[m]) * n + c % n + dc[m]) * 10 + r.nextInt(3) }
    }
}

// ======================================================================= 2048 Duel
/** Fiecare jucător are propriul tablou 4x4, cu aceleași apariții de piese. Câștigă cine are scor mai mare după 120 mutări/jucător sau blocaj; 2048 câștigă direct. Mutare = 0 sus, 1 dreapta, 2 jos, 3 stânga. */
class Game2048(val seed: Long = 66L, val cap: Int = 120) : TurnGame() {
    override val id = "2048"
    override fun scoreStrings(): Array<String>? = arrayOf("${score[0]}", "${score[1]}")
    val bd = Array(2) { IntArray(16) }
    val score = IntArray(2)
    val spawnIdx = IntArray(2)
    val moves = IntArray(2)
    val stuck = BooleanArray(2)
    var rng = Rng(seed)
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val stochastic get() = true
    init { for (p in 0..1) { spawn(p); spawn(p) } }
    /** piesele apar determinist din (seed, spawnIdx) ca ambii jucători să primească aceeași secvență */
    private fun spawn(p: Int) {
        val e = (0 until 16).filter { bd[p][it] == 0 }; if (e.isEmpty()) return
        val h = Rng(seed * 7919 + spawnIdx[p] * 104729L + 17); h.next(); h.next()
        bd[p][e[h.nextInt(e.size)]] = if (h.nextInt(10) == 0) 4 else 2; spawnIdx[p]++
    }
    private fun slide(b: IntArray, d: Int, apply: Boolean): Int {
        // întoarce punctele câștigate sau -1 dacă nu se schimbă nimic
        val out = b.copyOf(); var pts = 0
        for (line in 0 until 4) {
            val idx = IntArray(4) { k -> when (d) { 3 -> line * 4 + k; 1 -> line * 4 + 3 - k; 0 -> k * 4 + line; else -> (3 - k) * 4 + line } }
            val vals = idx.map { b[it] }.filter { it != 0 }.toMutableList(); val res = ArrayList<Int>(); var i = 0
            while (i < vals.size) { if (i + 1 < vals.size && vals[i] == vals[i + 1]) { res.add(vals[i] * 2); pts += vals[i] * 2; i += 2 } else { res.add(vals[i]); i++ } }
            for (k in 0 until 4) out[idx[k]] = if (k < res.size) res[k] else 0
        }
        if (out.contentEquals(b)) return -1
        if (apply) out.copyInto(b)
        return pts
    }
    override fun copy(): TurnGame { val g = Game2048(seed, cap); for (p in 0..1) bd[p].copyInto(g.bd[p]); score.copyInto(g.score); spawnIdx.copyInto(g.spawnIdx); moves.copyInto(g.moves); stuck.copyInto(g.stuck); g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        if (moves[turn] >= cap) return intArrayOf(PASS)
        val l = (0..3).filter { slide(bd[turn], it, false) >= 0 }; return if (l.isEmpty()) intArrayOf(PASS) else l.toIntArray()
    }
    override fun play(m: Int) {
        if (m == PASS) stuck[turn] = true
        else { val pts = slide(bd[turn], m, true); score[turn] += pts; spawn(turn); moves[turn]++; stuck[turn] = false; if (bd[turn].any { it >= 2048 }) { winner = turn; return } }
        if ((stuck[0] || moves[0] >= cap) && (stuck[1] || moves[1] >= cap)) { winner = if (score[0] > score[1]) 0 else if (score[1] > score[0]) 1 else DRAWN; return }
        turn = 1 - turn
        if ((stuck[turn] || moves[turn] >= cap)) turn = 1 - turn
    }
    override fun eval(p: Int): Int = score[p] - score[1 - p]
    private fun heur(b: IntArray): Double {
        var e = 0; var mono = 0.0; var mx = 0
        for (v in b) { if (v == 0) e++; if (v > mx) mx = v }
        for (r in 0 until 4) for (c in 0 until 3) { val a = Math.log((b[r * 4 + c] + 1).toDouble()); val d = Math.log((b[r * 4 + c + 1] + 1).toDouble()); mono -= Math.abs(a - d) }
        for (c in 0 until 4) for (r in 0 until 3) { val a = Math.log((b[r * 4 + c] + 1).toDouble()); val d = Math.log((b[(r + 1) * 4 + c] + 1).toDouble()); mono -= Math.abs(a - d) }
        val corner = if (b[0] == mx || b[3] == mx || b[12] == mx || b[15] == mx) 2.0 else 0.0
        return e * 2.7 + mono * 1.0 + corner + Math.log(mx.toDouble() + 1)
    }
    private fun lookahead(b: IntArray, depth: Int, r: Random): Double {
        var best = -1e9
        for (d in 0..3) { val c = b.copyOf(); val pts = slide(c, d, true); if (pts < 0) continue
            var v = pts * 0.01 + heur(c)
            if (depth > 1) { val e = (0 until 16).filter { c[it] == 0 }; if (e.isNotEmpty()) { var s = 0.0; val n = minOf(3, e.size); for (k in 0 until n) { val cc = c.copyOf(); cc[e[r.nextInt(e.size)]] = 2; s += lookahead(cc, depth - 1, r) }; v = pts * 0.01 + s / n } }
            if (v > best) best = v }
        return if (best < -1e8) -50.0 else best
    }
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves(); if (ms.size == 1) return ms[0]
        if (r.nextInt(100) < intArrayOf(40, 12, 2, 0)[level]) return ms[r.nextInt(ms.size)]
        val depth = if (level >= 3) 3 else if (level == 2) 2 else 1
        var best = ms[0]; var bv = -1e18
        for (m in ms) { val c = bd[turn].copyOf(); val pts = slide(c, m, true); var v = pts * 0.01 + heur(c)
            if (depth > 1) { val e = (0 until 16).filter { c[it] == 0 }; if (e.isNotEmpty()) { var s = 0.0; val n = minOf(4, e.size); for (k in 0 until n) { val cc = c.copyOf(); cc[e[r.nextInt(e.size)]] = 2; s += lookahead(cc, depth - 1, r) }; v = pts * 0.01 + s / n } }
            if (v > bv) { bv = v; best = m } }
        return best
    }
}

// ======================================================================= Battleship (grilă abstractă)
/** Faza 0: amplasare (m = celulă*2 + orientare, orientare 0 orizontal, 1 vertical); faza 1: tragere (m = celulă). */
class Battleship(val n: Int = 10, val seed: Long = 67L) : TurnGame() {
    override val id = "battleship"
    val lens = intArrayOf(5, 4, 3, 3, 2)
    val ship = Array(2) { IntArray(n * n) { -1 } }      // indexul navei pe celulă
    val placed = IntArray(2)
    val shots = Array(2) { IntArray(n * n) }            // trageri ale jucătorului p asupra adversarului: 0 nimic, 1 ratat, 2 lovit
    val hitsOn = Array(2) { IntArray(5) }
    var phase = 0
    var lastSunk = -1; var lastHit = false
    var rng = Rng(seed)
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val hidden get() = true
    override fun copy(): TurnGame { val g = Battleship(n, 1); for (p in 0..1) { ship[p].copyInto(g.ship[p]); shots[p].copyInto(g.shots[p]); hitsOn[p].copyInto(g.hitsOn[p]) }; placed.copyInto(g.placed); g.phase = phase; g.lastSunk = lastSunk; g.lastHit = lastHit; g.rng = rng.copy(); g.turn = turn; g.winner = winner; return g }
    fun fits(p: Int, c: Int, o: Int, len: Int): Boolean {
        val r = c / n; val k = c % n
        if (o == 0 && k + len > n) return false; if (o == 1 && r + len > n) return false
        for (i in 0 until len) { val q = if (o == 0) c + i else c + i * n; if (ship[p][q] >= 0) return false }
        return true
    }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        if (phase == 0) { val len = lens[placed[turn]]; for (c in 0 until n * n) for (o in 0..1) if (fits(turn, c, o, len)) l.add(c * 2 + o) }
        else for (c in 0 until n * n) if (shots[turn][c] == 0) l.add(c)
        return l.toIntArray()
    }
    override fun play(m: Int) {
        if (phase == 0) {
            val len = lens[placed[turn]]; val c = m / 2; val o = m % 2
            for (i in 0 until len) ship[turn][if (o == 0) c + i else c + i * n] = placed[turn]
            placed[turn]++
            if (placed[turn] == 5) { if (turn == 0) turn = 1 else { phase = 1; turn = 0 } }
            return
        }
        val o = 1 - turn; val s = ship[o][m]
        if (s >= 0) { shots[turn][m] = 2; hitsOn[o][s]++; lastHit = true; lastSunk = if (hitsOn[o][s] == lens[s]) s else -1
            if ((0..4).all { hitsOn[o][it] == lens[it] }) { winner = turn; return } }
        else { shots[turn][m] = 1; lastHit = false; lastSunk = -1 }
        turn = 1 - turn
    }
    override fun eval(p: Int): Int = (0..4).sumOf { hitsOn[1 - p][it] } - (0..4).sumOf { hitsOn[p][it] }
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves()
        if (phase == 0) return ms[r.nextInt(ms.size)]
        if (r.nextInt(100) < intArrayOf(25, 8, 0, 0)[level]) return ms[r.nextInt(ms.size)]
        val o = 1 - turn; val sh = shots[turn]
        val sunk = BooleanArray(5) { hitsOn[o][it] == lens[it] }
        // celule lovite dar nescufundate: nu știm ce navă e; presupunem că aparțin celor nescufundate
        val liveHits = (0 until n * n).filter { sh[it] == 2 && !sunkCell(o, it, sunk) }
        val remaining = (0..4).filter { !sunk[it] }.map { lens[it] }
        val score = IntArray(n * n)
        for (len in remaining) for (c in 0 until n * n) for (ori in 0..1) {
            val r0 = c / n; val k0 = c % n
            if (ori == 0 && k0 + len > n) continue; if (ori == 1 && r0 + len > n) continue
            var ok = true; var hitsIn = 0
            for (i in 0 until len) { val q = if (ori == 0) c + i else c + i * n; if (sh[q] == 1 || (sh[q] == 2 && sunkCell(o, q, sunk))) { ok = false; break }; if (sh[q] == 2) hitsIn++ }
            if (!ok) continue
            val w = if (liveHits.isNotEmpty()) (if (hitsIn > 0) 1 + hitsIn * hitsIn * 40 else 1) else 1
            for (i in 0 until len) { val q = if (ori == 0) c + i else c + i * n; if (sh[q] == 0) score[q] += w }
        }
        if (level == 1 && liveHits.isEmpty()) return ms[r.nextInt(ms.size)]
        var best = ms[0]; var bv = -1
        for (c in ms) { var v = score[c] * 4 + (if (level >= 3 && liveHits.isEmpty() && (c / n + c % n) % 2 == 0) 2 else 0) + r.nextInt(3); if (v > bv) { bv = v; best = c } }
        return best
    }
    private fun sunkCell(o: Int, cell: Int, sunk: BooleanArray): Boolean { val s = ship[o][cell]; return s >= 0 && sunk[s] }
}
