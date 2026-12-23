package ro.stanescus.duogames

import kotlin.random.Random

// ======================================================================= Gin Rummy
/**
 * Gin Rummy complet: 10 cărți, extragere (pachet/aruncate), aruncare sau bătaie (knock) cu deadwood <= 10, gin, undercut,
 * lay-off automat al adversarului, meci până la 100 de puncte.
 * Mutări: 1 = trag din pachet, 2 = iau cartea aruncată, 100+c = arunc, 200+c = bat cu aruncarea cărții c.
 */
class GinRummy(seed: Long = 41L, val target: Int = 100) : TurnGame() {
    override val id = "gin"
    override fun scoreStrings(): Array<String>? = arrayOf("${score[0]}", "${score[1]}")
    val hands = arrayOf(ArrayList<Int>(), ArrayList<Int>())
    var stock = ArrayList<Int>()
    val discard = ArrayList<Int>()
    val score = IntArray(2)
    var phase = 0                  // 0 = trebuie să tragă, 1 = trebuie să arunce/bată
    var dealer = 1
    var takenFromDiscard = -1
    var rng = Rng(seed)
    var rounds = 0
    var firstTurnOfRound = true
    // rezumatul ultimei runde (pentru afișare)
    var lastResult = ""            // "knock", "gin", "undercut", "draw"
    var lastKnocker = -1
    var lastKnockerDW = 0; var lastOppDW = 0; var lastDelta = 0
    var lastKnockerHand: List<Int> = emptyList(); var lastOppHand: List<Int> = emptyList()
    var roundEnded = false
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val hidden get() = true
    init { deal() }
    private fun deal() {
        stock = Cards.shuffled(rng)
        for (p in 0..1) hands[p].clear()
        for (i in 0 until 10) for (p in 0..1) hands[p].add(stock.removeAt(stock.size - 1))
        discard.clear(); discard.add(stock.removeAt(stock.size - 1))
        dealer = 1 - dealer; turn = 1 - dealer; phase = 0; takenFromDiscard = -1; firstTurnOfRound = true
        for (p in 0..1) hands[p].sort()
    }
    override fun copy(): TurnGame {
        val g = GinRummy(1, target)
        for (i in 0..1) { g.hands[i].clear(); g.hands[i].addAll(hands[i]) }
        g.stock = ArrayList(stock); g.discard.clear(); g.discard.addAll(discard); score.copyInto(g.score); g.phase = phase; g.dealer = dealer; g.takenFromDiscard = takenFromDiscard
        g.rng = rng.copy(); g.rounds = rounds; g.firstTurnOfRound = firstTurnOfRound; g.lastResult = lastResult; g.lastKnocker = lastKnocker; g.lastKnockerDW = lastKnockerDW; g.lastOppDW = lastOppDW; g.lastDelta = lastDelta
        g.lastKnockerHand = lastKnockerHand; g.lastOppHand = lastOppHand; g.roundEnded = roundEnded; g.turn = turn; g.winner = winner; return g
    }
    override fun determinize(p: Int, r: Rng): TurnGame {
        val g = copy() as GinRummy
        val unknown = ArrayList<Int>(g.hands[1 - p]); unknown.addAll(g.stock)
        Rng(r.next().toLong() * 3 + 13).shuffle(unknown)
        val n = g.hands[1 - p].size
        g.hands[1 - p].clear(); g.hands[1 - p].addAll(unknown.subList(0, n)); g.hands[1 - p].sort(); g.stock = ArrayList(unknown.subList(n, unknown.size))
        return g
    }
    // ----------------------------------------------------------------- melds
    class Analysis(val deadwood: Int, val melds: List<List<Int>>, val leftover: List<Int>)
    companion object {
        fun dwValue(c: Int): Int { val r = Cards.rank(c); return if (r >= 9) 10 else r + 1 }
        fun analyze(cards: List<Int>): Analysis {
            val cs = cards.sorted()
            val cand = ArrayList<List<Int>>()
            // seturi
            for (r in 0..12) {
                val same = cs.filter { Cards.rank(it) == r }
                if (same.size >= 3) { cand.add(same.take(3)); if (same.size == 4) { cand.add(same); for (skip in 0..3) cand.add(same.filterIndexed { i, _ -> i != skip }) } }
            }
            // secvențe
            for (s in 0..3) {
                val rs = cs.filter { Cards.suit(it) == s }.map { Cards.rank(it) }.sorted()
                for (i in rs.indices) { var j = i; while (j + 1 < rs.size && rs[j + 1] == rs[j] + 1) j++; for (a in i..j) for (b in a + 2..j) cand.add((a..b).map { s * 13 + rs[it] }) }
            }
            var best = Int.MAX_VALUE; var bestMelds: List<List<Int>> = emptyList()
            fun rec(start: Int, used: Set<Int>, chosen: List<List<Int>>) {
                val dw = cs.filter { it !in used }.sumOf { dwValue(it) }
                if (dw < best) { best = dw; bestMelds = chosen }
                for (i in start until cand.size) { val m = cand[i]; if (m.none { it in used }) rec(i + 1, used + m, chosen + listOf(m)) }
            }
            rec(0, emptySet(), emptyList())
            val usedAll = bestMelds.flatten().toSet()
            return Analysis(best, bestMelds, cs.filter { it !in usedAll })
        }
        /** Cărți din [left] care se pot lipi pe meldurile [melds] (lay-off). */
        fun layoff(melds: List<List<Int>>, left: List<Int>): Pair<List<List<Int>>, List<Int>> {
            val ms = melds.map { ArrayList(it) }; val rest = ArrayList(left); var changed = true
            while (changed) {
                changed = false
                for (c in ArrayList(rest)) {
                    for (m in ms) {
                        val sameRank = m.all { Cards.rank(it) == Cards.rank(m[0]) }
                        val ok = if (sameRank) Cards.rank(c) == Cards.rank(m[0]) && m.size < 4
                        else { val s = Cards.suit(m[0]); val rk = m.map { Cards.rank(it) }; Cards.suit(c) == s && (Cards.rank(c) == rk.min() - 1 || Cards.rank(c) == rk.max() + 1) }
                        if (ok) { m.add(c); rest.remove(c); changed = true; break }
                    }
                }
            }
            return ms.map { it.toList() } to rest.toList()
        }
    }
    fun deadwood(h: List<Int>) = analyze(h).deadwood
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        if (roundEnded) return intArrayOf(PASS)
        val h = hands[turn]
        if (phase == 0) { val l = ArrayList<Int>(); l.add(1); l.add(2); return l.toIntArray() }
        val l = ArrayList<Int>()
        for (c in h) {
            if (c == takenFromDiscard) continue
            l.add(100 + c)
            val rest = h.filter { it != c }
            if (analyze(rest).deadwood <= 10) l.add(200 + c)
        }
        return l.toIntArray()
    }
    override fun play(m: Int) {
        if (roundEnded) { roundEnded = false; deal(); return }
        when {
            m == 1 -> { hands[turn].add(stock.removeAt(stock.size - 1)); phase = 1; takenFromDiscard = -1; firstTurnOfRound = false }
            m == 2 -> { val c = discard.removeAt(discard.size - 1); hands[turn].add(c); phase = 1; takenFromDiscard = c; firstTurnOfRound = false }
            m >= 200 -> { val c = m - 200; hands[turn].remove(c); discard.add(c); showdown(turn) }
            else -> {
                val c = m - 100; hands[turn].remove(c); discard.add(c)
                phase = 0; takenFromDiscard = -1; turn = 1 - turn
                if (stock.size <= 2) { lastResult = "draw"; lastKnocker = -1; lastDelta = 0; endRound() }
            }
        }
    }
    private fun showdown(k: Int) {
        val o = 1 - k
        val ka = analyze(hands[k]); val oa = analyze(hands[o])
        var oppDW = oa.deadwood
        lastKnockerHand = ArrayList(hands[k]); lastOppHand = ArrayList(hands[o])
        if (ka.deadwood > 0) { val (_, rest) = layoff(ka.melds, oa.leftover); oppDW = rest.sumOf { dwValue(it) } }
        lastKnocker = k; lastKnockerDW = ka.deadwood; lastOppDW = oppDW
        if (ka.deadwood == 0) { lastResult = "gin"; lastDelta = 25 + oppDW; score[k] += lastDelta }
        else if (ka.deadwood < oppDW) { lastResult = "knock"; lastDelta = oppDW - ka.deadwood; score[k] += lastDelta }
        else { lastResult = "undercut"; lastDelta = 25 + (ka.deadwood - oppDW); score[o] += lastDelta; lastKnocker = o }
        endRound()
    }
    private fun endRound() {
        rounds++
        if (score[0] >= target || score[1] >= target || rounds >= 30) { winner = if (score[0] > score[1]) 0 else if (score[1] > score[0]) 1 else DRAWN; return }
        roundEnded = true
    }
    override fun eval(p: Int): Int = (score[p] - score[1 - p]) * 10 - (deadwood(hands[p]) - 0)
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves()
        if (roundEnded) return PASS
        val h = hands[turn]
        if (phase == 0) {
            if (level == 0) return if (r.nextBoolean()) 1 else 2
            val d0 = deadwood(h); val top = discard.last()
            val trial = h + top
            var bestAfter = Int.MAX_VALUE
            for (c in trial) { if (c == top) continue; val dw = analyze(trial.filter { it != c }).deadwood; if (dw < bestAfter) bestAfter = dw }
            val need = if (level >= 2) 1 else 2
            return if (bestAfter <= d0 - need) 2 else 1
        }
        if (r.nextInt(100) < intArrayOf(25, 5, 0, 0)[level]) return ms[r.nextInt(ms.size)]
        val thr = intArrayOf(3, 7, 10, 10)[level]
        var bestC = -1; var bestDW = Int.MAX_VALUE
        for (c in h) {
            if (c == takenFromDiscard) continue
            val dw = analyze(h.filter { it != c }).deadwood
            if (dw < bestDW || (dw == bestDW && dwValue(c) > dwValue(bestC))) { bestDW = dw; bestC = c }
        }
        if (bestDW <= thr && (200 + bestC) in ms) return 200 + bestC
        return 100 + bestC
    }
}

// ======================================================================= Texas Hold'em Heads-Up
/**
 * Heads-up cu jetoane virtuale (fără bani reali). Mutări: 1 = fold, 2 = check/call, 10 = raise minim, 11 = jumătate din pot,
 * 12 = pot, 13 = all-in. Blinduri 10/20 care cresc la fiecare 6 mâini. Câștigă cine rămâne cu toate jetoanele.
 */
class Holdem(seed: Long = 42L, val start: Int = 1000, val maxHands: Int = 80) : TurnGame() {
    override val id = "holdem"
    override fun scoreStrings(): Array<String>? = arrayOf("${stacks[0]}", "${stacks[1]}")
    val stacks = IntArray(2)
    val hole = Array(2) { IntArray(2) }
    val board = ArrayList<Int>()
    var deck = ArrayList<Int>()
    val bets = IntArray(2)
    var pot = 0
    var street = 0                 // 0 preflop, 1 flop, 2 turn, 3 river, 4 showdown/încheiat
    var button = 0
    val acted = BooleanArray(2)
    var lastRaise = 20
    var handNo = 0
    var sb = 10; var bb = 20
    var rng = Rng(seed)
    var handOver = false           // mâna s-a încheiat, se așteaptă confirmarea (PASS)
    var lastWinner = -1            // -1 egal
    var lastPotWon = 0
    var showdown = false
    var lastDesc = arrayOf("", "")
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val hidden get() = true
    init { stacks[0] = start; stacks[1] = start; newHand() }
    private fun newHand() {
        handNo++
        if (handNo > 1) button = 1 - button
        sb = 10 * (1 shl minOf((handNo - 1) / 6, 6)); bb = sb * 2
        deck = Cards.shuffled(rng); board.clear(); pot = 0; street = 0; handOver = false; showdown = false
        for (p in 0..1) { hole[p][0] = deck.removeAt(deck.size - 1); hole[p][1] = deck.removeAt(deck.size - 1); bets[p] = 0; acted[p] = false }
        val sbP = button; val bbP = 1 - button
        post(sbP, sb); post(bbP, bb)
        lastRaise = bb
        turn = sbP
        if (stacks[0] == 0 || stacks[1] == 0) runoutIfNeeded()
    }
    private fun post(p: Int, amt: Int) { val a = minOf(amt, stacks[p]); stacks[p] -= a; bets[p] += a }
    override fun copy(): TurnGame {
        val g = Holdem(1, start, maxHands)
        stacks.copyInto(g.stacks); for (i in 0..1) hole[i].copyInto(g.hole[i]); g.board.clear(); g.board.addAll(board); g.deck = ArrayList(deck)
        bets.copyInto(g.bets); g.pot = pot; g.street = street; g.button = button; acted.copyInto(g.acted); g.lastRaise = lastRaise; g.handNo = handNo; g.sb = sb; g.bb = bb
        g.rng = rng.copy(); g.handOver = handOver; g.lastWinner = lastWinner; g.lastPotWon = lastPotWon; g.showdown = showdown; g.lastDesc = lastDesc.copyOf(); g.turn = turn; g.winner = winner
        return g
    }
    override fun determinize(p: Int, r: Rng): TurnGame {
        val g = copy() as Holdem
        val rr = Rng(r.next().toLong() * 3 + 17)
        val unknown = ArrayList<Int>(g.deck); unknown.add(g.hole[1 - p][0]); unknown.add(g.hole[1 - p][1])
        rr.shuffle(unknown)
        g.hole[1 - p][0] = unknown.removeAt(unknown.size - 1); g.hole[1 - p][1] = unknown.removeAt(unknown.size - 1); g.deck = unknown
        return g
    }
    private fun toCall(p: Int) = maxOf(0, bets[1 - p] - bets[p])
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        if (handOver) return intArrayOf(PASS)
        val p = turn; val l = ArrayList<Int>()
        val c = toCall(p)
        if (c > 0) l.add(1)
        l.add(2)
        if (stacks[p] > c && stacks[1 - p] > 0) {
            val seen = HashSet<Int>()
            for (code in intArrayOf(10, 11, 12, 13)) { val t = raiseTo(p, code); if (t > bets[1 - p] && t <= bets[p] + stacks[p] && seen.add(t)) l.add(code) }
        }
        return l.toIntArray()
    }
    /** Totalul pariat în tura curentă după raise. */
    fun raiseTo(p: Int, code: Int): Int {
        val maxTotal = bets[p] + stacks[p]
        val minTo = bets[1 - p] + maxOf(lastRaise, bb)
        val potNow = pot + bets[0] + bets[1]
        val t = when (code) {
            10 -> minTo
            11 -> bets[1 - p] + toCall(p) + (potNow + toCall(p)) / 2
            12 -> bets[1 - p] + toCall(p) + potNow + toCall(p)
            else -> maxTotal
        }
        return minOf(maxOf(t, minTo), maxTotal).let { if (it < minTo && it != maxTotal) minTo else it }
    }
    override fun play(m: Int) {
        if (handOver) { if (winner == ONGOING) newHand(); return }
        val p = turn; val o = 1 - p
        when {
            m == 1 -> { finishHand(o, false); return }
            m == 2 -> { val c = minOf(toCall(p), stacks[p]); stacks[p] -= c; bets[p] += c; acted[p] = true }
            else -> {
                val t = raiseTo(p, m); val add = t - bets[p]
                lastRaise = maxOf(t - bets[o], lastRaise.coerceAtLeast(0)).let { t - bets[o] }
                stacks[p] -= add; bets[p] = t; acted[p] = true; acted[o] = false
            }
        }
        val settled = bets[0] == bets[1] || stacks[0] == 0 || stacks[1] == 0
        if (acted[0] && acted[1] && settled || (settled && (stacks[0] == 0 || stacks[1] == 0) && bets[0] == bets[1])) { endStreet(); return }
        if ((stacks[p] == 0 || stacks[o] == 0) && bets[o] <= bets[p] && acted[p]) { if (acted[o] || stacks[o] == 0 || bets[o] == bets[p]) { endStreet(); return } }
        turn = o
    }
    private fun endStreet() {
        pot += bets[0] + bets[1]
        // excedentul necontrat se returnează
        if (bets[0] != bets[1]) { val over = Math.abs(bets[0] - bets[1]); val big = if (bets[0] > bets[1]) 0 else 1; pot -= over; stacks[big] += over }
        bets[0] = 0; bets[1] = 0; acted[0] = false; acted[1] = false; lastRaise = bb
        if (street == 3) { street = 4; showdownNow(); return }
        street++
        if (street == 1) repeat(3) { board.add(deck.removeAt(deck.size - 1)) } else board.add(deck.removeAt(deck.size - 1))
        turn = 1 - button
        runoutIfNeeded()
    }
    private fun runoutIfNeeded() {
        if (stacks[0] == 0 || stacks[1] == 0) {
            if (bets[0] != bets[1] && street == 0) { /* blind all-in: egalizăm */ }
            while (board.size < 5) board.add(deck.removeAt(deck.size - 1))
            if (bets[0] != 0 || bets[1] != 0) { pot += bets[0] + bets[1]; val over = Math.abs(bets[0] - bets[1]); val big = if (bets[0] > bets[1]) 0 else 1; pot -= over; stacks[big] += over; bets[0] = 0; bets[1] = 0 }
            street = 4; showdownNow()
        }
    }
    private fun showdownNow() {
        showdown = true
        val a = rank7(hole[0], board); val b = rank7(hole[1], board)
        lastDesc = arrayOf(describe(a), describe(b))
        if (a > b) finishHand(0, true) else if (b > a) finishHand(1, true) else finishHand(-1, true)
    }
    private fun finishHand(w: Int, sd: Boolean) {
        val total = pot + bets[0] + bets[1]
        showdown = sd; lastPotWon = total
        if (w >= 0) stacks[w] += total else { stacks[0] += total / 2; stacks[1] += total - total / 2 }
        lastWinner = w; pot = 0; bets[0] = 0; bets[1] = 0
        handOver = true; street = 4
        if (stacks[0] == 0) winner = 1 else if (stacks[1] == 0) winner = 0
        else if (handNo >= maxHands) winner = if (stacks[0] > stacks[1]) 0 else if (stacks[1] > stacks[0]) 1 else DRAWN
    }
    override fun eval(p: Int): Int = stacks[p] - stacks[1 - p]
    override val evalScale get() = 400.0
    // ------------------------------------------------------------- evaluator
    fun describe(score: Int): String = when (score shr 20) { 8 -> "Chintă de culoare"; 7 -> "Careu"; 6 -> "Full"; 5 -> "Culoare"; 4 -> "Chintă"; 3 -> "Trei de un fel"; 2 -> "Două perechi"; 1 -> "Pereche"; else -> "Carte mare" }
    override fun aiMove(level: Int, r: Random): Int? {
        if (handOver) return PASS
        val ms = moves(); val p = turn
        if (r.nextInt(100) < intArrayOf(18, 6, 0, 0)[level]) return ms[r.nextInt(ms.size)]
        val sims = intArrayOf(25, 80, 200, 450)[level]
        val known = ArrayList<Int>(board); known.add(hole[p][0]); known.add(hole[p][1])
        val pool = ArrayList<Int>(); for (c in 0 until 52) if (c !in known) pool.add(c)
        var win = 0.0
        val need = 5 - board.size
        for (s in 0 until sims) {
            // extragem 2 + need cărți distincte
            for (k in 0 until 2 + need) { val j = k + r.nextInt(pool.size - k); val t = pool[k]; pool[k] = pool[j]; pool[j] = t }
            val bd = IntArray(5); for (i in board.indices) bd[i] = board[i]; for (i in 0 until need) bd[board.size + i] = pool[2 + i]
            val mine = rank7(hole[p], bd.toList()); val opp = rank7(intArrayOf(pool[0], pool[1]), bd.toList())
            win += if (mine > opp) 1.0 else if (mine == opp) 0.5 else 0.0
        }
        val eq = win / sims
        val c = toCall(p); val potNow = pot + bets[0] + bets[1]
        val odds = if (c == 0) 0.0 else c.toDouble() / (potNow + c)
        val aggr = doubleArrayOf(-0.05, 0.0, 0.03, 0.05)[level]
        val bluff = r.nextInt(100) < doubleArrayOf(2.0, 5.0, 8.0, 12.0)[level]
        val raises = ms.filter { it in 10..13 }
        fun pick(strong: Boolean): Int {
            if (raises.isEmpty()) return 2
            return if (strong && eq > 0.85 && 13 in raises && stacks[p] <= potNow * 1.5) 13 else if (eq > 0.78 && 12 in raises) 12 else if (11 in raises) 11 else raises[0]
        }
        if (c == 0) {
            if (eq > 0.62 - aggr || (bluff && street < 3 && eq < 0.35)) return pick(eq > 0.62)
            return 2
        }
        if (eq > 0.72 - aggr && raises.isNotEmpty()) return pick(true)
        if (eq > odds + 0.04 - aggr) return 2
        if (bluff && raises.isNotEmpty() && street < 3) return 10
        return 1
    }
    companion object {
        /** Evaluare 7 cărți (2 hole + 5 board). Scorul: categorie<<20 | kickere. */
        fun rank7(h: IntArray, b: List<Int>): Int {
            val cards = IntArray(h.size + b.size); var n = 0
            for (c in h) cards[n++] = c; for (c in b) cards[n++] = c
            val cnt = IntArray(13); val suitCnt = IntArray(4)
            for (i in 0 until n) { val c = cards[i]; val r = (Cards.rank(c) + 12) % 13; cnt[r]++; suitCnt[Cards.suit(c)]++ }  // 0 = 2 ... 12 = as
            fun straightHigh(mask: Int): Int {
                var m = mask or ((mask shr 12) and 1)    // as ca 1 jos
                // verificăm de la sus
                for (hi in 12 downTo 3) { if (((mask shr (hi - 4)) and 31) == 31) return hi }
                if ((mask and 0b1000000001111) == 0b1000000001111) return 3   // A-2-3-4-5
                return -1
            }
            var flushSuit = -1; for (s in 0..3) if (suitCnt[s] >= 5) flushSuit = s
            if (flushSuit >= 0) {
                var mask = 0
                for (i in 0 until n) if (Cards.suit(cards[i]) == flushSuit) mask = mask or (1 shl ((Cards.rank(cards[i]) + 12) % 13))
                val sh = straightHigh(mask)
                if (sh >= 0) return (8 shl 20) or sh
            }
            val quads = (12 downTo 0).filter { cnt[it] == 4 }
            val trips = (12 downTo 0).filter { cnt[it] == 3 }
            val pairs = (12 downTo 0).filter { cnt[it] == 2 }
            fun kick(ex: List<Int>, k: Int): Int { var v = 0; var c = 0; for (r in 12 downTo 0) { if (cnt[r] > 0 && r !in ex) { v = v * 16 + r; c++; if (c == k) break } }; while (c < k) { v *= 16; c++ }; return v }
            if (quads.isNotEmpty()) return (7 shl 20) or (quads[0] shl 16) or kick(listOf(quads[0]), 1)
            if (trips.isNotEmpty() && (pairs.isNotEmpty() || trips.size > 1)) { val pr = if (trips.size > 1) maxOf(trips[1], if (pairs.isNotEmpty()) pairs[0] else -1) else pairs[0]; return (6 shl 20) or (trips[0] shl 4) or pr }
            if (flushSuit >= 0) {
                val rs = (0 until n).filter { Cards.suit(cards[it]) == flushSuit }.map { (Cards.rank(cards[it]) + 12) % 13 }.sortedDescending().take(5)
                var v = 0; for (r in rs) v = v * 16 + r; return (5 shl 20) or v
            }
            var mask = 0; for (r in 0..12) if (cnt[r] > 0) mask = mask or (1 shl r)
            val st = straightHigh(mask); if (st >= 0) return (4 shl 20) or st
            if (trips.isNotEmpty()) return (3 shl 20) or (trips[0] shl 8) or kick(listOf(trips[0]), 2)
            if (pairs.size >= 2) return (2 shl 20) or (pairs[0] shl 8) or (pairs[1] shl 4) or kick(listOf(pairs[0], pairs[1]), 1)
            if (pairs.size == 1) return (1 shl 20) or (pairs[0] shl 12) or kick(listOf(pairs[0]), 3)
            return kick(emptyList(), 5)
        }
    }
}
