package ro.stanescus.duogames

import kotlin.random.Random

// ======================================================================= Yahtzee
/**
 * Yahtzee complet (13 categorii, bonus superior 35, bonus Yahtzee 100 și reguli Joker).
 * Variantă „3 tabele”: fiecare jucător are trei foi (înmulțite cu 1, 2, 3) și la fiecare tură alege orice casetă liberă din oricare.
 * Mutare: 200+(foaie*13+categorie) (scor) sau 300+mască (păstrează zarurile din mască și aruncă restul).
 * Zarurile primei aruncări se aruncă automat la începutul turei.
 */
class Yahtzee(seed: Long = 99L, val sheets: Int = 1) : TurnGame() {
    override val id = "yahtzee"
    override fun scoreStrings(): Array<String>? = arrayOf("${total(0)}", "${total(1)}")
    val dice = IntArray(5)
    var rollsLeft = 2
    val sheet = Array(2) { IntArray(13 * sheets) { -1 } }    // [jucător][foaie*13 + categorie]
    val bonuses = IntArray(2 * sheets)                          // [jucător*foi + foaie]
    var rng = Rng(seed)
    var rounds = 0
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val stochastic get() = true
    init { roll(31.inv() and 31) }
    fun mult(sh: Int) = sh + 1
    private fun roll(keep: Int) { for (i in 0..4) if ((keep shr i) and 1 == 0) dice[i] = rng.nextInt(6) + 1 }
    override fun copy(): TurnGame {
        val g = Yahtzee(1, sheets); dice.copyInto(g.dice); g.rollsLeft = rollsLeft; for (i in 0..1) sheet[i].copyInto(g.sheet[i]); bonuses.copyInto(g.bonuses)
        g.rng = rng.copy(); g.rounds = rounds; g.turn = turn; g.winner = winner; return g
    }
    override fun determinize(p: Int, r: Rng): TurnGame { val g = copy() as Yahtzee; g.rng = Rng(r.next().toLong() * 17 + 3); return g }
    private fun isYahtzee(d: IntArray) = d.all { it == d[0] }
    fun score(cat: Int, d: IntArray = dice, joker: Boolean = false): Int {
        val c = IntArray(7); for (v in d) c[v]++
        val sum = d.sum()
        return when (cat) {
            in 0..5 -> c[cat + 1] * (cat + 1)
            6 -> if (c.any { it >= 3 }) sum else 0
            7 -> if (c.any { it >= 4 }) sum else 0
            8 -> if (joker || (c.any { it == 3 } && c.any { it == 2 })) 25 else 0
            9 -> if (joker || ((c[3] > 0 && c[4] > 0) && ((c[1] > 0 && c[2] > 0) || (c[2] > 0 && c[5] > 0) || (c[5] > 0 && c[6] > 0)))) 30 else 0
            10 -> if (joker || ((c[2] == 1 && c[3] == 1 && c[4] == 1 && c[5] == 1) && (c[1] == 1 || c[6] == 1))) 40 else 0
            11 -> if (c.any { it == 5 }) 50 else 0
            else -> sum
        }
    }
    /** Casetele permise acum, ca index foaie*13+categorie (cu regulile Joker aplicate pe fiecare foaie). */
    fun openCats(p: Int = turn): List<Int> {
        val res = ArrayList<Int>()
        for (sh in 0 until sheets) {
            val base = sh * 13
            val open = (0..12).filter { sheet[p][base + it] < 0 }
            if (open.isEmpty()) continue
            if (isYahtzee(dice) && sheet[p][base + 11] >= 0) {
                val up = dice[0] - 1
                if (sheet[p][base + up] < 0) { res.add(base + up); continue }
                val lower = open.filter { it >= 6 }
                if (lower.isNotEmpty()) { lower.forEach { res.add(base + it) }; continue }
            }
            open.forEach { res.add(base + it) }
        }
        return res
    }
    private fun jokerNow(p: Int, sh: Int, cat: Int) = isYahtzee(dice) && sheet[p][sh * 13 + 11] >= 0 && cat >= 8 && cat <= 10
    fun upperSum(p: Int, sh: Int = 0) = (0..5).sumOf { maxOf(sheet[p][sh * 13 + it], 0) }
    fun sheetTotal(p: Int, sh: Int) = (0..12).sumOf { maxOf(sheet[p][sh * 13 + it], 0) } + (if (upperSum(p, sh) >= 63) 35 else 0) + 100 * bonuses[p * sheets + sh]
    fun total(p: Int) = (0 until sheets).sumOf { sheetTotal(p, it) * mult(it) }
    override fun legal(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        for (c in openCats()) l.add(200 + c)
        if (rollsLeft > 0) for (m in 0..30) l.add(300 + m)
        return l.toIntArray()
    }
    override fun moves(): IntArray = legal()
    override fun play(m: Int) {
        val p = turn
        if (m >= 300) { roll(m - 300); rollsLeft--; return }
        val k = m - 200; val sh = k / 13; val cat = k % 13
        if (isYahtzee(dice) && sheet[p][sh * 13 + 11] == 50) bonuses[p * sheets + sh]++
        sheet[p][k] = score(cat, dice, jokerNow(p, sh, cat))
        if (turn == 1) rounds++
        if (rounds >= 13 * sheets) { val a = total(0); val b = total(1); winner = if (a > b) 0 else if (b > a) 1 else DRAWN; return }
        turn = 1 - turn; rollsLeft = 2; roll(0)
    }
    override fun eval(p: Int): Int = total(p) - total(1 - p)
    override fun aiMove(level: Int, r: Random): Int? {
        if (r.nextInt(100) < intArrayOf(35, 10, 0, 0)[level]) { val l = legal(); return l[r.nextInt(l.size)] }
        val cats = openCats()
        val tp = turn
        fun kv(k: Int, d: IntArray): Double {
            val sh = k / 13; val c = k % 13; val y = isYahtzee(d)
            val jk = y && sheet[tp][sh * 13 + 11] >= 0 && c >= 8 && c <= 10
            var v = (score(c, d, jk) - EV[c]).toDouble()
            if (c < 6 && score(c, d, false) >= 3 * (c + 1)) v += 5.0
            if (c == 11 && y) v += 30.0
            return v * mult(sh)
        }
        fun catValue(d: IntArray): Double { var best = -1e9; for (k in cats) { val v = kv(k, d); if (v > best) best = v }; return best }
        if (rollsLeft == 0) {
            var bc = cats[0]; var bv = -1e9
            for (k in cats) { val v = kv(k, dice); if (v > bv) { bv = v; bc = k } }
            return 200 + bc
        }
        val sims = intArrayOf(8, 30, 90, 260)[level]
        var bm = 0; var bv = -1e9
        val cur = catValue(dice.copyOf())
        val rr = Random(dice.fold(7) { a, b -> a * 7 + b } + rollsLeft)
        for (mask in 0..30) {
            var sum = 0.0
            for (s in 0 until sims) {
                val d = dice.copyOf()
                for (i in 0..4) if ((mask shr i) and 1 == 0) d[i] = rr.nextInt(6) + 1
                var v = catValue(d)
                if (rollsLeft == 2) {   // a doua aruncare: strategie simplă (păstrăm cele mai frecvente)
                    val cnt = IntArray(7); for (x in d) cnt[x]++
                    var bestFace = 1; for (f in 1..6) if (cnt[f] >= cnt[bestFace]) bestFace = f
                    val d2 = d.copyOf(); for (i in 0..4) if (d2[i] != bestFace) d2[i] = rr.nextInt(6) + 1
                    v = maxOf(v, catValue(d2) * 0.9)
                }
                sum += v
            }
            val v = sum / sims
            if (v > bv) { bv = v; bm = mask }
        }
        // dacă păstrarea tuturor e mai bună decât orice rearuncare, notăm
        val bestCat = cats.maxByOrNull { kv(it, dice) }!!
        if (cur >= bv + 2.0) return 200 + bestCat
        return 300 + bm
    }
    companion object { val EV = doubleArrayOf(2.1, 5.3, 8.6, 12.2, 15.7, 19.2, 21.7, 13.1, 22.6, 29.5, 32.7, 16.9, 22.0) }
}

// ======================================================================= Farkle
/** Farkle (6 zaruri). Mutare = mască*2 + bancă (0 = păstrează și aruncă din nou, 1 = păstrează și bancă). */
class Farkle(val target: Int = 5000, seed: Long = 5L) : TurnGame() {
    override val id = "farkle"
    override fun scoreStrings(): Array<String>? = arrayOf("${total[0]}", "${total[1]}")
    val dice = IntArray(6)       // 0 = pus deoparte / nearuncat
    var turnScore = 0
    val total = IntArray(2)
    var rng = Rng(seed)
    var lastFarkleBy = -1
    var farkles = 0
    val lastFarkle: Boolean get() = lastFarkleBy >= 0
    var hot = false
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val stochastic get() = true
    init { startRoll(6) }
    override fun copy(): TurnGame { val g = Farkle(target, 1); dice.copyInto(g.dice); g.turnScore = turnScore; total.copyInto(g.total); g.rng = rng.copy(); g.lastFarkleBy = lastFarkleBy; g.farkles = farkles; g.hot = hot; g.turn = turn; g.winner = winner; return g }
    override fun determinize(p: Int, r: Rng): TurnGame { val g = copy() as Farkle; g.rng = Rng(r.next().toLong() * 13 + 1); return g }
    private fun startRoll(n: Int) {
        var guard = 0
        var cnt = n
        while (guard++ < 50) {
            if (cnt == 6) { for (i in 0..5) dice[i] = rng.nextInt(6) + 1 } else { for (i in 0..5) if (dice[i] > 0) dice[i] = rng.nextInt(6) + 1 }
            if (hasScoring()) return
            lastFarkleBy = turn; farkles++
            turnScore = 0; turn = 1 - turn; cnt = 6
        }
    }
    private fun hasScoring(): Boolean {
        val vals = dice.filter { it > 0 }
        val c = IntArray(7); for (v in vals) c[v]++
        if (c[1] > 0 || c[5] > 0) return true
        for (f in 1..6) if (c[f] >= 3) return true
        if (vals.size == 6 && (1..6).all { c[it] == 1 }) return true
        if (vals.size == 6 && (1..6).count { c[it] == 2 } == 3) return true
        return false
    }
    /** Scorul unui subset dacă TOATE zarurile din el punctează, altfel 0. */
    fun exact(vals: List<Int>): Int {
        if (vals.isEmpty()) return 0
        val c = IntArray(7); for (v in vals) c[v]++
        if (vals.size == 6) {
            if ((1..6).all { c[it] == 1 }) return 1500
            if ((1..6).count { c[it] == 2 } == 3) return 1500
        }
        var s = 0
        for (f in 1..6) {
            val n = c[f]; if (n == 0) continue
            s += when {
                n >= 6 -> 3000
                n == 5 -> 2000
                n == 4 -> 1000
                n == 3 -> if (f == 1) 1000 else f * 100
                f == 1 -> 100 * n
                f == 5 -> 50 * n
                else -> return 0
            }
        }
        return s
    }
    private fun maskScore(mask: Int): Int = exact((0..5).filter { (mask shr it) and 1 == 1 && dice[it] > 0 }.map { dice[it] })
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        val avail = (0..5).filter { dice[it] > 0 }
        val k = avail.size
        for (sub in 1 until (1 shl k)) {
            var mask = 0; for (j in 0 until k) if ((sub shr j) and 1 == 1) mask = mask or (1 shl avail[j])
            val sc = maskScore(mask); if (sc <= 0) continue
            // dacă subsetul nu e „curat" (conține zaruri nepunctate) scorul e 0 și s-a sărit
            l.add(mask * 2)
            if (total[turn] > 0 || turnScore + sc >= 500) l.add(mask * 2 + 1)
        }
        return l.toIntArray()
    }
    override fun play(m: Int) {
        val mask = m / 2; val bank = m % 2 == 1
        lastFarkleBy = -1
        val sc = maskScore(mask)
        turnScore += sc
        for (i in 0..5) if ((mask shr i) and 1 == 1) dice[i] = 0
        if (bank) {
            total[turn] += turnScore; turnScore = 0
            if (total[turn] >= target) { winner = turn; return }
            turn = 1 - turn; hot = false; startRoll(6); return
        }
        val left = dice.count { it > 0 }
        if (left == 0) { hot = true; startRoll(6) } else { hot = false; startRoll(left) }
    }
    override fun eval(p: Int): Int = total[p] - total[1 - p] + (if (turn == p) turnScore else -turnScore) / 2
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves()
        if (r.nextInt(100) < intArrayOf(30, 10, 0, 0)[level]) return ms[r.nextInt(ms.size)]
        // alege subsetul cu cel mai bun raport scor / zaruri consumate
        var best = ms[0]; var bv = -1.0
        for (mm in ms) {
            if (mm % 2 == 1) continue
            val mask = mm / 2; val sc = maskScore(mask); val used = Integer.bitCount(mask)
            val left = dice.count { it > 0 } - used
            val v = sc.toDouble() + (if (left == 0) 400.0 else left * 25.0) - used * 20.0
            if (v > bv) { bv = v; best = mm }
        }
        val mask = best / 2; val sc = maskScore(mask)
        val left = dice.count { it > 0 } - Integer.bitCount(mask)
        val ts = turnScore + sc
        val th = when (left) { 0 -> 100000; 1 -> 300; 2 -> 350; 3 -> 450; 4 -> 700; else -> 1200 } * (if (level == 0) 0.6 else if (level == 1) 0.85 else 1.0)
        val canBank = (best + 1) in ms
        if (canBank && (ts >= th || total[turn] + ts >= target)) return best + 1
        return best
    }
}

// ======================================================================= Pig
class Pig(val target: Int = 100, seed: Long = 3L) : TurnGame() {
    override val id = "pig"
    override fun scoreStrings(): Array<String>? = arrayOf("${total[0]}", "${total[1]}")
    val total = IntArray(2)
    var turnScore = 0
    var lastRoll = 0
    var rng = Rng(seed)
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val stochastic get() = true
    override fun copy(): TurnGame { val g = Pig(target, 1); total.copyInto(g.total); g.turnScore = turnScore; g.lastRoll = lastRoll; g.rng = rng.copy(); g.turn = turn; g.winner = winner; return g }
    override fun determinize(p: Int, r: Rng): TurnGame { val g = copy() as Pig; g.rng = Rng(r.next().toLong() * 11 + 5); return g }
    /** 1 = aruncă, 2 = păstrează (bancă) */
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else if (turnScore == 0) intArrayOf(1) else intArrayOf(1, 2)
    override fun play(m: Int) {
        if (m == 1) {
            val d = rng.nextInt(6) + 1; lastRoll = d
            if (d == 1) { turnScore = 0; turn = 1 - turn } else { turnScore += d; if (total[turn] + turnScore >= target) { total[turn] += turnScore; turnScore = 0; winner = turn } }
        } else { total[turn] += turnScore; turnScore = 0; turn = 1 - turn }
    }
    override fun eval(p: Int): Int = total[p] - total[1 - p] + (if (turn == p) turnScore else -turnScore)
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves(); if (ms.size == 1) return 1
        if (r.nextInt(100) < intArrayOf(25, 8, 0, 0)[level]) return ms[r.nextInt(2)]
        val opp = total[1 - turn]; val me = total[turn]
        var hold = when (level) { 0 -> 15; 1 -> 20; else -> 20 }
        if (level >= 2) { if (opp >= 71 || me >= 71) hold = target - me; else if (opp - me >= 25) hold = 28; else if (me - opp >= 25) hold = 16 }
        return if (turnScore >= hold || me + turnScore >= target) 2 else 1
    }
}

// ======================================================================= Shut the Box
/** 9 clapete, 3 runde, scorul = suma clapetelor deschise; cel mai mic total câștigă. Mutare = mască de clapete (1..511). */
class ShutBox(val roundsTotal: Int = 3, seed: Long = 8L) : TurnGame() {
    override val id = "shutbox"
    override fun scoreStrings(): Array<String>? = arrayOf("${total[0]}", "${total[1]}")
    var open = 511                     // bit i = clapeta i+1 deschisă
    val total = IntArray(2)
    var d1 = 0; var d2 = 0             // d2 = 0 dacă se aruncă un singur zar
    var round = 0
    var rng = Rng(seed)
    var lastScore = -1                 // scorul tocmai încheiat (pentru afișare)
    var lastScorer = -1
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val stochastic get() = true
    init { rollDice(); settle() }
    override fun copy(): TurnGame { val g = ShutBox(roundsTotal, 1); g.open = open; total.copyInto(g.total); g.d1 = d1; g.d2 = d2; g.round = round; g.rng = rng.copy(); g.turn = turn; g.winner = winner; g.lastScore = lastScore; g.lastScorer = lastScorer; return g }
    override fun determinize(p: Int, r: Rng): TurnGame { val g = copy() as ShutBox; g.rng = Rng(r.next().toLong() * 19 + 11); return g }
    fun diceTotal() = d1 + d2
    private fun rollDice() { d1 = rng.nextInt(6) + 1; d2 = if ((open and 0b111000000) == 0) 0 else rng.nextInt(6) + 1 }
    fun openSum(o: Int = open): Int { var s = 0; for (i in 0..8) if ((o shr i) and 1 == 1) s += i + 1; return s }
    private fun subsetsFor(sum: Int, o: Int): IntArray { val l = ArrayList<Int>(); var sub = o; while (sub > 0) { if (openSum(sub) == sum) l.add(sub); sub = (sub - 1) and o }; return l.toIntArray() }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else subsetsFor(diceTotal(), open).also { it.sort() }
    private fun endTurn() {
        val sc = openSum()
        total[turn] += sc; lastScore = sc; lastScorer = turn
        open = 511
        if (turn == 1) { round++; if (round >= roundsTotal) { winner = if (total[0] < total[1]) 0 else if (total[1] < total[0]) 1 else DRAWN; return } }
        turn = 1 - turn
        rollDice(); settle()
    }
    private fun settle() { if (winner == ONGOING && subsetsFor(diceTotal(), open).isEmpty()) endTurn() }
    override fun play(m: Int) {
        open = open and m.inv()
        if (open == 0) { endTurn(); return }
        rollDice(); settle()
    }
    override fun eval(p: Int): Int = total[1 - p] - total[p]
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves()
        if (r.nextInt(100) < intArrayOf(40, 15, 0, 0)[level]) return ms[r.nextInt(ms.size)]
        var best = ms[0]; var bv = Double.MAX_VALUE
        for (m in ms) { val v = if (level >= 2) expected(open and m.inv()) else openSum(open and m.inv()).toDouble(); if (v < bv) { bv = v; best = m } }
        return best
    }
    companion object {
        private val memo = DoubleArray(512) { -1.0 }
        private val P2 = doubleArrayOf(0.0, 0.0, 1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 5.0, 4.0, 3.0, 2.0, 1.0).map { it / 36.0 }
        fun expected(o: Int): Double {
            if (o == 0) return 0.0
            if (memo[o] >= 0) return memo[o]
            var s = 0.0
            fun sumOf(x: Int): Int { var t = 0; for (i in 0..8) if ((x shr i) and 1 == 1) t += i + 1; return t }
            fun best(sum: Int): Double {
                var b = sumOf(o).toDouble(); var sub = o
                while (sub > 0) { if (sumOf(sub) == sum) b = minOf(b, expected(o and sub.inv())); sub = (sub - 1) and o }
                return b
            }
            if ((o and 0b111000000) == 0) { for (d in 1..6) s += best(d) / 6.0 }
            else for (t in 2..12) s += P2[t] * best(t)
            memo[o] = s; return s
        }
    }
}

// ======================================================================= Șerpi și scări
class SnakesLadders(seed: Long = 4L) : TurnGame() {
    override val id = "serpi"
    val pos = IntArray(2)
    var lastRoll = 0; var lastFrom = 0; var landed = 0; var lastPlayer = 0
    var count = 0
    var rng = Rng(seed)
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val stochastic get() = true
    override fun copy(): TurnGame { val g = SnakesLadders(1); pos.copyInto(g.pos); g.lastRoll = lastRoll; g.lastFrom = lastFrom; g.landed = landed; g.lastPlayer = lastPlayer; g.count = count; g.rng = rng.copy(); g.turn = turn; g.winner = winner; return g }
    override fun determinize(p: Int, r: Rng): TurnGame { val g = copy() as SnakesLadders; g.rng = Rng(r.next().toLong() * 7 + 2); return g }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else intArrayOf(1)
    override fun play(m: Int) {
        val d = rng.nextInt(6) + 1
        lastRoll = d; lastPlayer = turn; lastFrom = pos[turn]; count++
        var np = pos[turn] + d
        if (np > 100) np = pos[turn]
        landed = np
        np = JUMPS[np] ?: np
        pos[turn] = np
        if (np == 100) { winner = turn; return }
        if (count > 1000) { winner = if (pos[0] > pos[1]) 0 else if (pos[1] > pos[0]) 1 else DRAWN; return }
        turn = 1 - turn
    }
    override fun eval(p: Int): Int = pos[p] - pos[1 - p]
    companion object {
        val JUMPS: Map<Int, Int> = mapOf(1 to 38, 4 to 14, 9 to 31, 21 to 42, 28 to 84, 36 to 44, 51 to 67, 71 to 91, 80 to 100,
            16 to 6, 47 to 26, 49 to 11, 56 to 53, 62 to 19, 64 to 60, 87 to 24, 93 to 73, 95 to 75, 98 to 78)
    }
}

// ======================================================================= Nu te supăra, frate!
/** 2 jucători, 4 piese fiecare. 6 scoate o piesă, 6 = încă o aruncare, capturarea trimite piesa în bază. Mutare = piesa 0..3. */
class Ludo(seed: Long = 6L) : TurnGame() {
    override val id = "ludo"
    val pawn = Array(2) { IntArray(4) { -1 } }      // -1 bază, 0..39 pe pistă (relativ), 40..43 casă
    var dice = 0
    var tries = 0
    var sixes = 0
    var rng = Rng(seed)
    var lastCaptured = false
    var autoPassed = false
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val stochastic get() = true
    init { rollForTurn() }
    override fun copy(): TurnGame { val g = Ludo(1); for (i in 0..1) pawn[i].copyInto(g.pawn[i]); g.dice = dice; g.tries = tries; g.sixes = sixes; g.rng = rng.copy(); g.lastCaptured = lastCaptured; g.autoPassed = autoPassed; g.turn = turn; g.winner = winner; return g }
    override fun determinize(p: Int, r: Rng): TurnGame { val g = copy() as Ludo; g.rng = Rng(r.next().toLong() * 23 + 9); return g }
    fun absOf(p: Int, rel: Int) = (START[p] + rel) % 40
    private fun targetOf(p: Int, i: Int, d: Int): Int {
        val cur = pawn[p][i]
        if (cur < 0) return if (d == 6) 0 else -1
        val t = cur + d
        return if (t > 43) -1 else t
    }
    private fun canMove(p: Int, i: Int, d: Int): Boolean {
        val t = targetOf(p, i, d); if (t < 0) return false
        for (j in 0..3) if (j != i && pawn[p][j] == t) return false
        return true
    }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else (0..3).filter { canMove(turn, it, dice) }.toIntArray()
    private fun rollForTurn() {
        var guard = 0
        autoPassed = false
        while (guard++ < 100) {
            dice = rng.nextInt(6) + 1
            if (winner == ONGOING && (0..3).any { canMove(turn, it, dice) }) return
            val allBase = pawn[turn].all { it < 0 || it >= 40 } && pawn[turn].any { it < 0 }
            if (allBase && tries < 2) { tries++; continue }
            autoPassed = true; tries = 0; sixes = 0; turn = 1 - turn
        }
    }
    override fun play(m: Int) {
        val p = turn; val d = dice
        val t = targetOf(p, m, d)
        lastCaptured = false
        pawn[p][m] = t
        if (t in 0..39) {
            val a = absOf(p, t)
            for (j in 0..3) { val q = pawn[1 - p][j]; if (q in 0..39 && absOf(1 - p, q) == a) { pawn[1 - p][j] = -1; lastCaptured = true } }
        }
        if (pawn[p].all { it >= 40 }) { winner = p; return }
        tries = 0
        if (d == 6) { sixes++; if (sixes >= 3) { sixes = 0; turn = 1 - turn } } else { sixes = 0; turn = 1 - turn }
        rollForTurn()
    }
    override fun eval(p: Int): Int {
        var s = 0
        for (i in 0..3) { val a = pawn[p][i]; val b = pawn[1 - p][i]; s += (if (a < 0) -5 else a) - (if (b < 0) -5 else b) }
        return s * 3
    }
    companion object { val START = intArrayOf(0, 20) }
}

// ======================================================================= Domino (clasic cu pioceală și blocat)
/**
 * Set dublu-șase (28 piese). Clasic: 7 piese, pioceală din rezervă; blocat: fără pioceală, se trece.
 * Mutare = piesă*2 + capăt (0 stânga, 1 dreapta); 1000 = pioceală; PASS.
 */
class Domino(val blockedVariant: Boolean, seed: Long = 12L) : TurnGame() {
    override val id = if (blockedVariant) "domino_blocat" else "domino"
    val hand = Array(2) { ArrayList<Int>() }
    val boneyard = ArrayList<Int>()
    val chain = ArrayList<IntArray>()          // (x,y) citite de la stânga la dreapta
    var rng = Rng(seed)
    var passes = 0
    var firstDone = false
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val hidden get() = true
    init {
        val all = ArrayList<Int>((0 until 28).toList()); rng.shuffle(all)
        for (i in 0 until 7) { hand[0].add(all[i]); hand[1].add(all[7 + i]) }
        for (i in 14 until 28) boneyard.add(all[i])
        // începe cine are cel mai mare dublu
        var best = -1; var who = 0
        for (p in 0..1) for (t in hand[p]) if (A[t] == B[t] && A[t] > best) { best = A[t]; who = p }
        if (best < 0) { var bs = -1; for (p in 0..1) for (t in hand[p]) if (A[t] + B[t] > bs) { bs = A[t] + B[t]; who = p } }
        turn = who
    }
    override fun copy(): TurnGame {
        val g = Domino(blockedVariant, 1)
        for (i in 0..1) { g.hand[i].clear(); g.hand[i].addAll(hand[i]) }
        g.boneyard.clear(); g.boneyard.addAll(boneyard); g.chain.clear(); for (c in chain) g.chain.add(c.copyOf())
        g.rng = rng.copy(); g.passes = passes; g.firstDone = firstDone; g.turn = turn; g.winner = winner
        return g
    }
    override fun determinize(p: Int, r: Rng): TurnGame {
        val g = copy() as Domino
        val unknown = ArrayList<Int>(g.hand[1 - p]); unknown.addAll(g.boneyard)
        val rr = Rng(r.next().toLong() * 3 + 1); rr.shuffle(unknown)
        val n = g.hand[1 - p].size
        g.hand[1 - p].clear(); g.hand[1 - p].addAll(unknown.subList(0, n))
        g.boneyard.clear(); g.boneyard.addAll(unknown.subList(n, unknown.size))
        return g
    }
    fun leftEnd() = chain.first()[0]
    fun rightEnd() = chain.last()[1]
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        if (chain.isEmpty()) { for (t in hand[turn]) l.add(t * 2); return l.toIntArray() }
        for (t in hand[turn]) {
            if (A[t] == leftEnd() || B[t] == leftEnd()) l.add(t * 2)
            if (A[t] == rightEnd() || B[t] == rightEnd()) l.add(t * 2 + 1)
        }
        if (l.isEmpty()) { if (!blockedVariant && boneyard.isNotEmpty()) l.add(1000) else l.add(PASS) }
        return l.toIntArray()
    }
    override fun play(m: Int) {
        if (m == 1000) { hand[turn].add(boneyard.removeAt(boneyard.size - 1)); return }
        if (m == PASS) { passes++; turn = 1 - turn; checkBlocked(); return }
        passes = 0
        val t = m / 2; val end = m % 2
        hand[turn].remove(t)
        if (chain.isEmpty()) chain.add(intArrayOf(A[t], B[t]))
        else if (end == 0) { val le = leftEnd(); chain.add(0, if (B[t] == le) intArrayOf(A[t], B[t]) else intArrayOf(B[t], A[t])) }
        else { val re = rightEnd(); chain.add(if (A[t] == re) intArrayOf(A[t], B[t]) else intArrayOf(B[t], A[t])) }
        if (hand[turn].isEmpty()) { winner = turn; return }
        turn = 1 - turn
    }
    private fun checkBlocked() {
        if (passes >= 2) { val a = pips(0); val b = pips(1); winner = if (a < b) 0 else if (b < a) 1 else DRAWN }
    }
    fun pips(p: Int) = hand[p].sumOf { A[it] + B[it] }
    override fun eval(p: Int): Int = pips(1 - p) - pips(p)
    companion object {
        val A = IntArray(28); val B = IntArray(28)
        init { var k = 0; for (a in 0..6) for (b in a..6) { A[k] = a; B[k] = b; k++ } }
    }
}
