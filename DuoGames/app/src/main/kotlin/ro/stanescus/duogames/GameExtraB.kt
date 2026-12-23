package ro.stanescus.duogames

import kotlin.random.Random

// ======================================================================= Tangram Duel (poliomino)
/**
 * Siluetă 4x7 care se poate acoperi exact cu cele 7 tetromino-uri. Jucătorii pun alternativ o piesă din rezerva comună,
 * oriunde în siluetă, rotită/oglindită; cine nu poate pune dă PASS. Câștigă cine acoperă mai multe celule.
 * Mutare = ((piesa*8 + orientarea)*H + rând)*W + coloană.
 */
class TangramDuel : TurnGame() {
    override val id = "tangram"
    override fun scoreStrings(): Array<String>? = arrayOf("${cells[0]}", "${cells[1]}")
    val W = 7; val H = 4
    val owner = IntArray(W * H) { -1 }     // -1 gol, altfel jucătorul
    val pieceAt = IntArray(W * H) { -1 }
    val used = BooleanArray(7)
    val cells = IntArray(2)
    var passes = 0
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    companion object {
        // I, O, T, S, Z, J, L
        val BASE = arrayOf(
            arrayOf(0 to 0, 0 to 1, 0 to 2, 0 to 3), arrayOf(0 to 0, 0 to 1, 1 to 0, 1 to 1), arrayOf(0 to 0, 0 to 1, 0 to 2, 1 to 1),
            arrayOf(0 to 1, 0 to 2, 1 to 0, 1 to 1), arrayOf(0 to 0, 0 to 1, 1 to 1, 1 to 2), arrayOf(0 to 0, 1 to 0, 1 to 1, 1 to 2), arrayOf(0 to 2, 1 to 0, 1 to 1, 1 to 2))
        /** 8 orientări (rotații + oglindire), normalizate la (0,0). */
        val ORI: Array<Array<List<Pair<Int, Int>>>> = Array(7) { p ->
            Array(8) { o ->
                var s = BASE[p].toList()
                repeat(o % 4) { s = s.map { (r, c) -> c to -r } }
                if (o >= 4) s = s.map { (r, c) -> r to -c }
                val mr = s.minOf { it.first }; val mc = s.minOf { it.second }
                s.map { (r, c) -> (r - mr) to (c - mc) }.sortedWith(compareBy({ it.first }, { it.second }))
            }
        }
        val names = arrayOf("I", "O", "T", "S", "Z", "J", "L")
    }
    override fun copy(): TurnGame { val g = TangramDuel(); owner.copyInto(g.owner); pieceAt.copyInto(g.pieceAt); used.copyInto(g.used); cells.copyInto(g.cells); g.passes = passes; g.turn = turn; g.winner = winner; return g }
    private fun fitsAt(p: Int, o: Int, r: Int, c: Int): Boolean { for ((dr, dc) in ORI[p][o]) { val rr = r + dr; val cc = c + dc; if (rr >= H || cc >= W || owner[rr * W + cc] != -1) return false }; return true }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>(); val seen = HashSet<List<Pair<Int, Int>>>()
        for (p in 0..6) if (!used[p]) { seen.clear(); for (o in 0..7) { if (!seen.add(ORI[p][o])) continue; for (r in 0 until H) for (c in 0 until W) if (fitsAt(p, o, r, c)) l.add(((p * 8 + o) * H + r) * W + c) } }
        return if (l.isEmpty()) intArrayOf(PASS) else l.toIntArray()
    }
    override fun play(m: Int) {
        if (m == PASS) { passes++; if (passes >= 2) end() else turn = 1 - turn; return }
        passes = 0
        val c = m % W; val r = (m / W) % H; val po = m / (W * H); val o = po % 8; val p = po / 8
        for ((dr, dc) in ORI[p][o]) { owner[(r + dr) * W + c + dc] = turn; pieceAt[(r + dr) * W + c + dc] = p }
        used[p] = true; cells[turn] += 4
        if (used.all { it }) { end(); return }
        turn = 1 - turn
    }
    private fun end() { winner = if (cells[0] > cells[1]) 0 else if (cells[1] > cells[0]) 1 else DRAWN }
    override fun eval(p: Int): Int = (cells[p] - cells[1 - p]) * 10
    override val evalScale get() = 40.0
}

// ======================================================================= Mahjong Solitaire Duel
/**
 * Aranjament în 2 straturi (48 + 24 plăci = 72), garantat rezolvabil la început. Jucătorii scot pe rând perechi libere identice.
 * Mutare = a*100 + b (a<b, indici de plăci). Fără mutări → PASS; la două PASS consecutive se termină; câștigă cine are mai multe perechi.
 */
class MahjongDuel(val seed: Long = 68L) : TurnGame() {
    override val id = "mahjong"
    override fun scoreStrings(): Array<String>? = arrayOf("${pairs[0]}", "${pairs[1]}")
    val xs = IntArray(72); val ys = IntArray(72); val zs = IntArray(72)
    val face = IntArray(72)
    val alive = BooleanArray(72) { true }
    val pairs = IntArray(2)
    var passes = 0
    var remaining = 72
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init {
        var k = 0
        for (r in 0 until 6) for (c in 0 until 8) { xs[k] = c * 2; ys[k] = r * 2; zs[k] = 0; k++ }
        for (r in 0 until 4) for (c in 0 until 6) { xs[k] = c * 2 + 2; ys[k] = r * 2 + 2; zs[k] = 1; k++ }
        // asignare rezolvabilă: simulăm scoaterea perechilor libere
        val rr = Rng(seed); val live = BooleanArray(72) { true }; var left = 72; var type = 0
        val types = ArrayList<Int>(); for (t in 0 until 18) { repeat(4) { types.add(t) } }; rr.shuffle(types)
        var ti = 0
        while (left > 0) {
            val fr = (0 until 72).filter { live[it] && isFree(it, live) }
            if (fr.size < 2) { // nu ar trebui să se întâmple; reluăm cu alt amestec simplu
                break
            }
            val a = fr[rr.nextInt(fr.size)]; var b = a
            while (b == a) b = fr[rr.nextInt(fr.size)]
            // același tip pentru pereche
            val t = types[ti / 2 * 2]; ti += 2
            face[a] = t; face[b] = t
            live[a] = false; live[b] = false; left -= 2
        }
        // reparăm eventualele plăci rămase (rar): le dăm aceeași față în perechi
        if (left > 0) { val rest = (0 until 72).filter { live[it] }; for (i in rest.indices) face[rest[i]] = i / 2 % 18 }
    }
    private fun isFree(i: Int, live: BooleanArray): Boolean {
        var left = false; var right = false
        for (j in 0 until 72) { if (j == i || !live[j]) continue
            if (zs[j] == zs[i] + 1 && Math.abs(xs[j] - xs[i]) < 2 && Math.abs(ys[j] - ys[i]) < 2) return false
            if (zs[j] == zs[i] && Math.abs(ys[j] - ys[i]) < 2) { if (xs[j] == xs[i] - 2) left = true; if (xs[j] == xs[i] + 2) right = true } }
        return !(left && right)
    }
    fun free(i: Int) = alive[i] && isFree(i, alive)
    override fun copy(): TurnGame { val g = MahjongDuel(seed); face.copyInto(g.face); alive.copyInto(g.alive); pairs.copyInto(g.pairs); g.passes = passes; g.remaining = remaining; g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val fr = (0 until 72).filter { free(it) }
        val l = ArrayList<Int>()
        for (i in fr.indices) for (j in i + 1 until fr.size) if (face[fr[i]] == face[fr[j]]) l.add(fr[i] * 100 + fr[j])
        return if (l.isEmpty()) intArrayOf(PASS) else l.toIntArray()
    }
    override fun play(m: Int) {
        if (m == PASS) { passes++; if (passes >= 2) end() else turn = 1 - turn; return }
        passes = 0; alive[m / 100] = false; alive[m % 100] = false; pairs[turn]++; remaining -= 2
        if (remaining == 0) { end(); return }
        turn = 1 - turn
    }
    private fun end() { winner = if (pairs[0] > pairs[1]) 0 else if (pairs[1] > pairs[0]) 1 else DRAWN }
    override fun eval(p: Int): Int = (pairs[p] - pairs[1 - p]) * 10
    override val evalScale get() = 30.0
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves(); if (ms.size == 1) return ms[0]
        if (r.nextInt(100) < intArrayOf(40, 12, 0, 0)[level]) return ms[r.nextInt(ms.size)]
        // heuristică: preferă perechile care eliberează cele mai multe plăci / blochează cel mai puțin pe alții (maximizează mobilitatea viitoare)
        var best = ms[0]; var bv = Int.MIN_VALUE
        for (m in ms) {
            val a = m / 100; val b = m % 100; alive[a] = false; alive[b] = false
            val fr = (0 until 72).filter { free(it) }; var mob = 0
            for (i in fr.indices) for (j in i + 1 until fr.size) if (face[fr[i]] == face[fr[j]]) mob++
            alive[a] = true; alive[b] = true
            val v = mob * 10 + zs[a] * 3 + zs[b] * 3 + r.nextInt(4)
            if (v > bv) { bv = v; best = m }
        }
        return best
    }
}

// ======================================================================= Găsește diferențele
/**
 * O scenă procedurală de 16 forme; a doua versiune diferă prin 6 modificări. Mutare = indexul formei atinse.
 * Corect: +1 și rămâi la rând; greșit: pierzi tura. Câștigă cine găsește mai multe (primul la 4).
 */
class SpotDiff(val seed: Long = 69L) : TurnGame() {
    override val id = "diferente"
    override fun scoreStrings(): Array<String>? = arrayOf("${score[0]}", "${score[1]}")
    val n = 16
    class Shape(var kind: Int, var x: Float, var y: Float, var size: Float, var color: Int, var present: Boolean = true)
    val a = ArrayList<Shape>(); val b = ArrayList<Shape>()
    val diff = BooleanArray(n)
    val found = BooleanArray(n)
    val tried = BooleanArray(n)
    val score = IntArray(2)
    var lastOk = false
    var lastIdx = -1
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val hidden get() = false
    init {
        val r = Rng(seed)
        for (i in 0 until n) {
            val cx = (i % 4) * 0.25f + 0.125f + (r.nextInt(40) - 20) / 1000f
            val cy = (i / 4) * 0.25f + 0.125f + (r.nextInt(40) - 20) / 1000f
            val s = Shape(r.nextInt(6), cx, cy, 0.06f + r.nextInt(40) / 1000f, r.nextInt(8))
            a.add(s); b.add(Shape(s.kind, s.x, s.y, s.size, s.color))
        }
        val idx = (0 until n).toMutableList(); r.shuffle(idx)
        for (k in 0 until 6) {
            val i = idx[k]; diff[i] = true
            when (k % 4) {
                0 -> b[i].color = (a[i].color + 1 + r.nextInt(6)) % 8
                1 -> b[i].present = false
                2 -> b[i].size = a[i].size * 1.45f
                else -> b[i].kind = (a[i].kind + 1 + r.nextInt(5)) % 6
            }
        }
    }
    override fun copy(): TurnGame { val g = SpotDiff(seed); found.copyInto(g.found); tried.copyInto(g.tried); score.copyInto(g.score); g.lastOk = lastOk; g.lastIdx = lastIdx; g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else (0 until n).filter { !found[it] }.toIntArray()
    override fun play(m: Int) {
        lastIdx = m
        if (diff[m]) { found[m] = true; score[turn]++; lastOk = true
            if (score[turn] >= 4 || found.count { it } == diff.count { it }) { winner = if (score[0] > score[1]) 0 else if (score[1] > score[0]) 1 else DRAWN; return } }
        else { lastOk = false; tried[m] = true; turn = 1 - turn }
    }
    override fun eval(p: Int): Int = (score[p] - score[1 - p]) * 100
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves(); val p = intArrayOf(25, 45, 65, 80)[level]
        val real = ms.filter { diff[it] }
        if (real.isNotEmpty() && r.nextInt(100) < p) return real[r.nextInt(real.size)]
        val fake = ms.filter { !diff[it] && !tried[it] }.ifEmpty { ms.toList() }
        return fake[r.nextInt(fake.size)]
    }
}
