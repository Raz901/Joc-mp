package ro.stanescus.duogames

import kotlin.random.Random

/** Generator de puzzle-uri Slitherlink (Bucla) cu soluție unică. Kotlin pur. */
object Slither {
    class Puzzle(val w: Int, val h: Int, val clue: IntArray, val sol: BooleanArray) {
        val nH = (h + 1) * w
        val nE = nH + h * (w + 1)
    }

    fun top(w: Int, r: Int, c: Int) = r * w + c
    fun bottom(w: Int, r: Int, c: Int) = (r + 1) * w + c
    fun left(w: Int, h: Int, r: Int, c: Int) = (h + 1) * w + r * (w + 1) + c
    fun right(w: Int, h: Int, r: Int, c: Int) = left(w, h, r, c) + 1

    private fun cellEdges(w: Int, h: Int, r: Int, c: Int) = intArrayOf(top(w, r, c), bottom(w, r, c), left(w, h, r, c), right(w, h, r, c))

    /** Capetele fiecărei muchii (vârfuri r*(w+1)+c). */
    private fun ends(w: Int, h: Int): Array<IntArray> {
        val nH = (h + 1) * w; val nE = nH + h * (w + 1)
        return Array(nE) { e ->
            if (e < nH) { val r = e / w; val c = e % w; intArrayOf(r * (w + 1) + c, r * (w + 1) + c + 1) }
            else { val k = e - nH; val r = k / (w + 1); val c = k % (w + 1); intArrayOf(r * (w + 1) + c, (r + 1) * (w + 1) + c) }
        }
    }

    /** Buclă aleatoare: regiune de celule conexă, cu complement conex și fără atingeri doar în colț. */
    private fun randomLoop(w: Int, h: Int, rnd: Random): BooleanArray {
        val pw = w + 2; val ph = h + 2
        val ins = BooleanArray(pw * ph)
        fun idx(r: Int, c: Int) = (r + 1) * pw + (c + 1)
        fun inside(r: Int, c: Int) = r in 0 until h && c in 0 until w && ins[idx(r, c)]
        val target = (w * h * (0.50 + rnd.nextDouble() * 0.12)).toInt().coerceAtLeast(3)
        ins[idx(rnd.nextInt(h), rnd.nextInt(w))] = true; var count = 1; var fails = 0
        val d = arrayOf(intArrayOf(0, 1), intArrayOf(1, 0), intArrayOf(0, -1), intArrayOf(-1, 0))
        while (count < target && fails < 400) {
            val r = rnd.nextInt(h); val c = rnd.nextInt(w)
            if (ins[idx(r, c)] || d.none { inside(r + it[0], c + it[1]) }) { fails++; continue }
            ins[idx(r, c)] = true
            var ok = true
            // fără modele „șah” în blocuri 2×2 (vârfuri pe care bucla s-ar atinge)
            for (dr in 0..1) for (dc in 0..1) {
                val r0 = r - 1 + dr; val c0 = c - 1 + dc
                val a = inside(r0, c0); val b = inside(r0, c0 + 1); val e = inside(r0 + 1, c0); val f = inside(r0 + 1, c0 + 1)
                if ((a && f && !b && !e) || (b && e && !a && !f)) ok = false
            }
            if (ok) { // complementul (cu inelul exterior) trebuie să rămână conex
                val seen = BooleanArray(pw * ph); val st = ArrayList<Int>(); st.add(0); seen[0] = true; var outs = 1
                var total = 0; for (rr in 0 until ph) for (cc in 0 until pw) { val i = rr * pw + cc; val real = rr in 1..h && cc in 1..w; if (!real || !ins[i]) total++ }
                while (st.isNotEmpty()) {
                    val v = st.removeAt(st.size - 1); val vr = v / pw; val vc = v % pw
                    for (k in d) { val nr = vr + k[0]; val nc = vc + k[1]; if (nr < 0 || nc < 0 || nr >= ph || nc >= pw) continue; val ni = nr * pw + nc; if (seen[ni] || ins[ni]) continue; seen[ni] = true; outs++; st.add(ni) }
                }
                if (outs != total) ok = false
            }
            if (ok) { count++ } else { ins[idx(r, c)] = false; fails++ }
        }
        val nH = (h + 1) * w; val sol = BooleanArray(nH + h * (w + 1))
        for (r in 0..h) for (c in 0 until w) sol[r * w + c] = inside(r - 1, c) != inside(r, c)
        for (r in 0 until h) for (c in 0..w) sol[nH + r * (w + 1) + c] = inside(r, c - 1) != inside(r, c)
        return sol
    }

    /** Numără soluțiile (maximum 2) cu propagare + căutare; peste limita de noduri întoarce 2 (prudent). */
    fun countSolutions(w: Int, h: Int, clue: IntArray, limit: Int = 4000): Int {
        val nE = (h + 1) * w + h * (w + 1); val en = ends(w, h); val nV = (h + 1) * (w + 1)
        val vEdges = Array(nV) { ArrayList<Int>() }; for (e in 0 until nE) { vEdges[en[e][0]].add(e); vEdges[en[e][1]].add(e) }
        val cEdges = Array(w * h) { cellEdges(w, h, it / w, it % w) }
        var nodes = 0; var found = 0; var aborted = false

        fun propagate(v: IntArray): Boolean {
            var changed = true
            while (changed) {
                changed = false
                for (i in 0 until w * h) {
                    val c = clue[i]; if (c < 0) continue
                    var on = 0; var unk = 0; for (e in cEdges[i]) { if (v[e] == 1) on++ else if (v[e] < 0) unk++ }
                    if (on > c || on + unk < c) return false
                    if (unk > 0 && (on == c || on + unk == c)) { val s = if (on == c) 0 else 1; for (e in cEdges[i]) if (v[e] < 0) v[e] = s; changed = true }
                }
                for (x in 0 until nV) {
                    var on = 0; var unk = 0; for (e in vEdges[x]) { if (v[e] == 1) on++ else if (v[e] < 0) unk++ }
                    if (on > 2) return false
                    if (on == 1 && unk == 0) return false
                    if (unk > 0) {
                        if (on == 2) { for (e in vEdges[x]) if (v[e] < 0) v[e] = 0; changed = true }
                        else if (on == 1 && unk == 1) { for (e in vEdges[x]) if (v[e] < 0) v[e] = 1; changed = true }
                        else if (on == 0 && unk == 1) { for (e in vEdges[x]) if (v[e] < 0) v[e] = 0; changed = true }
                    }
                }
            }
            return true
        }

        fun singleLoop(v: IntArray): Boolean {
            var start = -1; var total = 0; for (e in 0 until nE) if (v[e] == 1) { total++; if (start < 0) start = e }
            if (start < 0) return false
            val seen = BooleanArray(nE); val st = ArrayList<Int>(); st.add(start); seen[start] = true; var n = 1
            while (st.isNotEmpty()) {
                val e = st.removeAt(st.size - 1)
                for (x in en[e]) for (f in vEdges[x]) if (v[f] == 1 && !seen[f]) { seen[f] = true; n++; st.add(f) }
            }
            return n == total
        }

        fun dfs(v: IntArray) {
            if (found >= 2 || aborted) return
            if (++nodes > limit) { aborted = true; return }
            if (!propagate(v)) return
            // alege o muchie necunoscută lângă un vârf cu grad 1, altfel prima necunoscută
            var pick = -1
            for (x in 0 until nV) { var on = 0; for (e in vEdges[x]) if (v[e] == 1) on++; if (on == 1) { for (e in vEdges[x]) if (v[e] < 0) { pick = e; break } }; if (pick >= 0) break }
            if (pick < 0) for (e in 0 until nE) if (v[e] < 0) { pick = e; break }
            if (pick < 0) { if (singleLoop(v)) found++; return }
            for (s in intArrayOf(1, 0)) { val c = v.copyOf(); c[pick] = s; dfs(c) }
        }
        dfs(IntArray(nE) { -1 })
        return if (aborted) 2 else found
    }

    fun generate(w: Int, h: Int, seed: Long): Puzzle {
        val rnd = Random(seed)
        var best: Puzzle? = null
        for (attempt in 0 until 60) {
            val sol = randomLoop(w, h, rnd)
            val clue = IntArray(w * h) { i -> cellEdges(w, h, i / w, i % w).count { sol[it] } }
            if (countSolutions(w, h, clue, 20000) != 1) continue
            val order = (0 until w * h).shuffled(rnd)
            for (i in order) { val keep = clue[i]; clue[i] = -1; if (countSolutions(w, h, clue) != 1) clue[i] = keep }
            best = Puzzle(w, h, clue, sol); break
        }
        return best ?: run { // plan de rezervă: indicii complete ale ultimei bucle (poate avea mai multe soluții, dar sol rămâne validă)
            val sol = randomLoop(w, h, rnd); Puzzle(w, h, IntArray(w * h) { i -> cellEdges(w, h, i / w, i % w).count { sol[it] } }, sol)
        }
    }
}

/**
 * Bucla (Slitherlink) pe două: ambii caută aceeași buclă. O muchie corectă = +1 și mai muți; una greșită = −1,
 * muchia rămâne marcată ca „nu e în buclă” și rândul trece la celălalt. Câștigă cine are mai multe puncte când bucla e completă.
 */
class Bucla(val n: Int = 7, val seed: Long = 71L) : TurnGame() {
    override val id = "bucla"
    override fun scoreStrings(): Array<String>? = arrayOf("${score[0]}", "${score[1]}")
    val puzzle: Slither.Puzzle = cache.getOrPut(Triple(n, n, seed)) { Slither.generate(n, n, seed) }.also { if (cache.size > 6) cache.clear() }
    val w = puzzle.w; val h = puzzle.h; val nH = puzzle.nH; val nE = puzzle.nE
    /** 0 necunoscut, 1/2 găsită de jucătorul 0/1, 3/4 greșită de jucătorul 0/1. */
    val st = IntArray(nE)
    val score = IntArray(2)
    var total = puzzle.sol.count { it }
    var foundCount = 0
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    companion object { private val cache = HashMap<Triple<Int, Int, Long>, Slither.Puzzle>() }

    override fun copy(): TurnGame { val g = Bucla(n, seed); st.copyInto(g.st); score.copyInto(g.score); g.foundCount = foundCount; g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray { if (winner != ONGOING) return IntArray(0); var k = 0; for (e in 0 until nE) if (st[e] == 0) k++; val r = IntArray(k); k = 0; for (e in 0 until nE) if (st[e] == 0) r[k++] = e; return r }
    override fun play(m: Int) {
        if (st[m] != 0 || winner != ONGOING) return
        if (puzzle.sol[m]) {
            st[m] = 1 + turn; score[turn]++; foundCount++
            if (foundCount == total) winner = if (score[0] > score[1]) 0 else if (score[1] > score[0]) 1 else DRAWN
        } else { st[m] = 3 + turn; score[turn]--; turn = 1 - turn }
    }
    override fun eval(p: Int): Int = (score[p] - score[1 - p]) * 10
    /** Adversarul „simte” bucla cu o probabilitate care crește cu nivelul. */
    override fun aiMove(level: Int, r: Random): Int? {
        val good = ArrayList<Int>(); val bad = ArrayList<Int>()
        for (e in 0 until nE) if (st[e] == 0) { if (puzzle.sol[e]) good.add(e) else bad.add(e) }
        if (good.isEmpty() && bad.isEmpty()) return null
        val p = doubleArrayOf(0.55, 0.72, 0.85, 0.94)[level.coerceIn(0, 3)]
        return if ((r.nextDouble() < p && good.isNotEmpty()) || bad.isEmpty()) good[r.nextInt(good.size)] else bad[r.nextInt(bad.size)]
    }
}
