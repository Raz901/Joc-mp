package ro.stanescus.duogames

import kotlin.random.Random

/** Un tablou Klondike (draw-1, 3 treceri prin pachet). */
class KBoard {
    val tab = Array(7) { ArrayList<Int>() }     // ultimele `up[i]` cărți sunt vizibile
    val up = IntArray(7)
    val found = IntArray(4)                      // numărul de cărți pe fiecare fundație (0 = gol)
    var stock = ArrayList<Int>()
    var waste = ArrayList<Int>()
    var passes = 0
    var moves = 0
    fun deal(deck: List<Int>) {
        var k = 0
        for (i in 0 until 7) { tab[i].clear(); for (j in 0..i) tab[i].add(deck[k++]); up[i] = 1 }
        stock = ArrayList(deck.subList(k, 52)); waste.clear(); found.fill(0); passes = 0; moves = 0
    }
    fun copyTo(o: KBoard) {
        for (i in 0 until 7) { o.tab[i].clear(); o.tab[i].addAll(tab[i]) }
        up.copyInto(o.up); found.copyInto(o.found); o.stock = ArrayList(stock); o.waste = ArrayList(waste); o.passes = passes; o.moves = moves
    }
    fun score() = found.sum()
    private fun red(c: Int) = Cards.suit(c) == 1 || Cards.suit(c) == 2
    fun canFound(c: Int) = found[Cards.suit(c)] == Cards.rank(c)
    fun canTab(c: Int, t: Int): Boolean {
        val col = tab[t]
        if (col.isEmpty()) return Cards.rank(c) == 12
        val top = col.last()
        return red(top) != red(c) && Cards.rank(top) == Cards.rank(c) + 1
    }
    /** Mutări: 1 = pachet (trage/întoarce), 10 = deșeu→fundație, 20+t = deșeu→coloană, 30+t = coloană→fundație,
     *  1000 + (from*7+to)*20 + idx = mută secvența începând de la poziția idx. */
    fun moveList(): IntArray {
        val l = ArrayList<Int>()
        if (stock.isNotEmpty() || (waste.isNotEmpty() && passes < 3)) l.add(1)
        if (waste.isNotEmpty()) {
            val w = waste.last()
            if (canFound(w)) l.add(10)
            for (t in 0..6) if (canTab(w, t)) l.add(20 + t)
        }
        for (f in 0..6) {
            val col = tab[f]; if (col.isEmpty()) continue
            if (canFound(col.last())) l.add(30 + f)
            for (idx in col.size - up[f] until col.size) {
                val c = col[idx]
                for (t in 0..6) if (t != f && canTab(c, t)) {
                    if (col.size > 0 && idx == 0 && Cards.rank(c) == 12 && tab[t].isEmpty()) continue   // rege pe loc gol, inutil
                    l.add(1000 + (f * 7 + t) * 20 + idx)
                }
            }
        }
        return l.toIntArray()
    }
    private fun flip(f: Int) { if (tab[f].isNotEmpty() && up[f] == 0) up[f] = 1 }
    fun apply(m: Int) {
        moves++
        when {
            m == 1 -> {
                if (stock.isNotEmpty()) waste.add(stock.removeAt(stock.size - 1))
                else { stock = ArrayList(waste.reversed()); waste.clear(); passes++; if (stock.isNotEmpty()) waste.add(stock.removeAt(stock.size - 1)) }
            }
            m == 10 -> { val c = waste.removeAt(waste.size - 1); found[Cards.suit(c)]++ }
            m in 20..26 -> { val c = waste.removeAt(waste.size - 1); tab[m - 20].add(c); up[m - 20]++ }
            m in 30..36 -> { val f = m - 30; val c = tab[f].removeAt(tab[f].size - 1); found[Cards.suit(c)]++; up[f]--; flip(f) }
            else -> {
                val v = m - 1000; val idx = v % 20; val ft = v / 20; val f = ft / 7; val t = ft % 7
                val seq = ArrayList(tab[f].subList(idx, tab[f].size))
                repeat(seq.size) { tab[f].removeAt(tab[f].size - 1) }
                tab[t].addAll(seq); up[t] += seq.size; up[f] -= seq.size; flip(f)
            }
        }
    }
}

/**
 * Solitaire competitiv: ambii joacă aceeași donă (același seed), fiecare pe propriul tablou, pe rând câte o mutare.
 * Câștigă cine are mai multe cărți pe fundații când se termină limita de 140 de mutări/jucător sau nu mai sunt mutări.
 * Un jucător fără mutări dă PASS; partida se termină când ambii sunt blocați sau unul a terminat.
 */
class SolitaireDuel(val seed: Long = 51L, val cap: Int = 140) : TurnGame() {
    override val id = "solitaire"
    override fun scoreStrings(): Array<String>? = arrayOf("${boards[0].score()}", "${boards[1].score()}")
    val boards = arrayOf(KBoard(), KBoard())
    val stuck = BooleanArray(2)
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    init { val d = Cards.shuffled(Rng(seed)); boards[0].deal(d); boards[1].deal(d) }
    override fun copy(): TurnGame { val g = SolitaireDuel(1, cap); boards[0].copyTo(g.boards[0]); boards[1].copyTo(g.boards[1]); stuck.copyInto(g.stuck); g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val b = boards[turn]
        if (b.moves >= cap) return intArrayOf(PASS)
        val l = b.moveList(); return if (l.isEmpty()) intArrayOf(PASS) else l
    }
    override fun play(m: Int) {
        val b = boards[turn]
        if (m == PASS) stuck[turn] = true else { b.apply(m); stuck[turn] = false }
        if (b.score() == 52) { winner = turn; return }
        if (stuck[0] && stuck[1]) { finish(); return }
        if (boards[0].moves >= cap && boards[1].moves >= cap) { finish(); return }
        turn = 1 - turn
    }
    private fun finish() { val a = boards[0].score(); val b = boards[1].score(); winner = if (a > b) 0 else if (b > a) 1 else DRAWN }
    override fun eval(p: Int): Int = (boards[p].score() - boards[1 - p].score()) * 100
    private fun value(b: KBoard, m: Int, r: Random, noise: Int): Int {
        var v = when {
            m == 10 || m in 30..36 -> 100
            m in 20..26 -> 40
            m == 1 -> 5
            else -> { val x = m - 1000; val idx = x % 20; val f = x / 20 / 7; if (idx == b.tab[f].size - b.up[f] && b.up[f] < b.tab[f].size) 70 else if (idx == b.tab[f].size - 1 && b.up[f] >= 2 && b.tab[f].size - b.up[f] == 0) 3 else -1 }
        }
        if (m in 30..36 && b.tab[m - 30].size >= 2 && b.up[m - 30] == 1) v += 25
        return v + (if (noise > 0) r.nextInt(noise) else 0)
    }
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves(); if (ms.size == 1) return ms[0]
        val b = boards[turn]; val noise = intArrayOf(120, 60, 15, 0)[level]
        if (r.nextInt(100) < intArrayOf(30, 10, 0, 0)[level]) return ms[r.nextInt(ms.size)]
        // evită ciclurile: dacă ultima mișcare a fost pachet și nu e nimic mai bun, continuă să tragi
        return ms.maxByOrNull { value(b, it, r, noise) }
    }
}
