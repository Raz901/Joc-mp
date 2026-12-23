package ro.stanescus.duogames

import kotlin.random.Random

/** Cărțile sunt întregi 0..51: culoare = id/13 (0 treflă, 1 caro, 2 cupă, 3 pică), rang = id%13 (0 = as, 10 = valet, 11 = damă, 12 = rege). */
object Cards {
    fun suit(c: Int) = c / 13
    fun rank(c: Int) = c % 13
    /** Valoare cu asul mare: 2..14 */
    fun high(c: Int): Int { val r = rank(c); return if (r == 0) 14 else r + 1 }
    fun deck(): ArrayList<Int> = ArrayList((0 until 52).toList())
    fun shuffled(r: Rng): ArrayList<Int> { val d = deck(); r.shuffle(d); return d }
    val RANK_NAMES = arrayOf("A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K")
}

// ======================================================================= Război
/** Războiul cărților: singura acțiune este întoarcerea cărții de sus (mutare 1). La egalitate: „război". */
class War(seed: Long = 31L) : TurnGame() {
    override val id = "razboi"
    override fun scoreStrings(): Array<String>? = arrayOf("${deck[0].size}", "${deck[1].size}")
    val deck = arrayOf(ArrayList<Int>(), ArrayList<Int>())
    var rng = Rng(seed)
    var battles = 0
    var lastA = -1; var lastB = -1; var lastWarDepth = 0; var lastWinner = -1; var lastPot = 0
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val stochastic get() = true
    init { val d = Cards.shuffled(rng); for (i in 0 until 52) deck[i % 2].add(d[i]) }
    override fun copy(): TurnGame { val g = War(1); for (i in 0..1) { g.deck[i].clear(); g.deck[i].addAll(deck[i]) }; g.rng = rng.copy(); g.battles = battles; g.lastA = lastA; g.lastB = lastB; g.lastWarDepth = lastWarDepth; g.lastWinner = lastWinner; g.lastPot = lastPot; g.turn = turn; g.winner = winner; return g }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else intArrayOf(1)
    override fun play(m: Int) {
        battles++
        val pot = ArrayList<Int>()
        lastWarDepth = 0
        while (true) {
            if (deck[0].isEmpty()) { winner = 1; return }
            if (deck[1].isEmpty()) { winner = 0; return }
            val a = deck[0].removeAt(0); val b = deck[1].removeAt(0)
            pot.add(a); pot.add(b); lastA = a; lastB = b
            val va = Cards.high(a); val vb = Cards.high(b)
            if (va != vb) {
                val w = if (va > vb) 0 else 1
                rng.shuffle(pot); deck[w].addAll(pot); lastWinner = w; lastPot = pot.size
                break
            }
            lastWarDepth++
            // război: câte 3 cărți închise (cel puțin una rămâne pentru carte deschisă)
            for (p in 0..1) { var k = 0; while (k < 3 && deck[p].size > 1) { pot.add(deck[p].removeAt(0)); k++ } }
        }
        if (deck[0].isEmpty()) winner = 1 else if (deck[1].isEmpty()) winner = 0
        else if (battles > 1500) winner = if (deck[0].size > deck[1].size) 0 else if (deck[1].size > deck[0].size) 1 else DRAWN
        turn = 1 - turn
    }
    override fun eval(p: Int): Int = (deck[p].size - deck[1 - p].size) * 5
}

// ======================================================================= Mai mare sau mai mică
/** Se ghicește dacă următoarea carte e mai mare (1) sau mai mică (2). Egalitatea e greșeală. Un punct per ghicire corectă. */
class HigherLower(seed: Long = 32L) : TurnGame() {
    override val id = "hilo"
    override fun scoreStrings(): Array<String>? = arrayOf("${score[0]}", "${score[1]}")
    var deck = ArrayList<Int>()
    var cur = -1
    var idx = 0
    var rng = Rng(seed)
    val score = IntArray(2)
    var lastCorrect = false
    var lastNext = -1
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val hidden get() = true
    init { deck = Cards.shuffled(rng); cur = deck[0]; idx = 1 }
    override fun copy(): TurnGame { val g = HigherLower(1); g.deck = ArrayList(deck); g.cur = cur; g.idx = idx; g.rng = rng.copy(); score.copyInto(g.score); g.lastCorrect = lastCorrect; g.lastNext = lastNext; g.turn = turn; g.winner = winner; return g }
    override fun determinize(p: Int, r: Rng): TurnGame { val g = copy() as HigherLower; val rest = ArrayList(g.deck.subList(idx, g.deck.size)); Rng(r.next().toLong() * 5 + 1).shuffle(rest); for (i in rest.indices) g.deck[idx + i] = rest[i]; return g }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else intArrayOf(1, 2)
    override fun play(m: Int) {
        val next = deck[idx++]
        val a = Cards.high(cur); val b = Cards.high(next)
        lastCorrect = (m == 1 && b > a) || (m == 2 && b < a)
        if (lastCorrect) score[turn]++
        lastNext = next; cur = next
        if (idx >= deck.size) { winner = if (score[0] > score[1]) 0 else if (score[1] > score[0]) 1 else DRAWN; return }
        turn = 1 - turn
    }
    override fun eval(p: Int): Int = score[p] - score[1 - p]
    override fun aiMove(level: Int, r: Random): Int? {
        if (r.nextInt(100) < intArrayOf(40, 15, 0, 0)[level]) return 1 + r.nextInt(2)
        val seen = BooleanArray(52); for (i in 0 until idx) seen[deck[i]] = true
        var hi = 0; var lo = 0; val v = Cards.high(cur)
        for (c in 0 until 52) if (!seen[c]) { val x = Cards.high(c); if (x > v) hi++ else if (x < v) lo++ }
        return if (hi >= lo) 1 else 2
    }
}

// ======================================================================= Blackjack
/**
 * Doi jucători contra dealerului, 10 runde, 1000 jetoane. Pariuri 10/25/50/100; acțiuni: 1 = carte, 2 = stau, 3 = dublare.
 * Dealerul trage la 16 și stă la 17 (inclusiv soft 17). Blackjack plătește 3:2.
 */
class Blackjack(val rounds: Int = 10, seed: Long = 33L) : TurnGame() {
    override val id = "blackjack"
    override fun scoreStrings(): Array<String>? = arrayOf("${bank[0]}", "${bank[1]}")
    val hands = arrayOf(ArrayList<Int>(), ArrayList<Int>())
    val dealer = ArrayList<Int>()
    var deck = ArrayList<Int>()
    val bank = intArrayOf(1000, 1000)
    val bet = IntArray(2)
    val done = BooleanArray(2)
    val doubled = BooleanArray(2)
    val lastDelta = IntArray(2)
    var phase = 0          // 0 pariere, 1 joc, 2 runda încheiată (se afișează)
    var round = 0
    var rng = Rng(seed)
    var revealDealer = false
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val hidden get() = true
    override fun copy(): TurnGame {
        val g = Blackjack(rounds, 1)
        for (i in 0..1) { g.hands[i].clear(); g.hands[i].addAll(hands[i]) }
        g.dealer.clear(); g.dealer.addAll(dealer); g.deck = ArrayList(deck); bank.copyInto(g.bank); bet.copyInto(g.bet); done.copyInto(g.done); doubled.copyInto(g.doubled); lastDelta.copyInto(g.lastDelta)
        g.phase = phase; g.round = round; g.rng = rng.copy(); g.revealDealer = revealDealer; g.turn = turn; g.winner = winner; return g
    }
    override fun determinize(p: Int, r: Rng): TurnGame {
        val g = copy() as Blackjack
        val rr = Rng(r.next().toLong() * 9 + 4)
        if (g.dealer.size >= 2 && !g.revealDealer) { g.deck.add(g.dealer[1]); rr.shuffle(g.deck); g.dealer[1] = g.deck.removeAt(g.deck.size - 1) } else rr.shuffle(g.deck)
        return g
    }
    fun total(h: List<Int>): Int { var s = 0; var aces = 0; for (c in h) { val r = Cards.rank(c); if (r == 0) { aces++; s += 11 } else s += minOf(r + 1, 10) }; while (s > 21 && aces > 0) { s -= 10; aces-- }; return s }
    fun soft(h: List<Int>): Boolean { var s = 0; var aces = 0; for (c in h) { val r = Cards.rank(c); if (r == 0) { aces++; s += 11 } else s += minOf(r + 1, 10) }; var a = aces; while (s > 21 && a > 0) { s -= 10; a-- }; return a > 0 }
    fun isBJ(h: List<Int>) = h.size == 2 && total(h) == 21
    private fun draw(): Int { if (deck.size < 12) { deck = Cards.shuffled(rng) }; return deck.removeAt(deck.size - 1) }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        if (phase == 2) return intArrayOf(PASS)      // confirmare: se trece la runda următoare
        if (phase == 0) return intArrayOf(10, 25, 50, 100).filter { it <= bank[turn] }.toIntArray().let { if (it.isEmpty()) intArrayOf(bank[turn]) else it }
        val l = arrayListOf(1, 2)
        if (hands[turn].size == 2 && bank[turn] >= bet[turn] * 2) l.add(3)
        return l.toIntArray()
    }
    private fun nextActor(): Int { for (p in 0..1) if (!done[p]) return p; return -1 }
    override fun play(m: Int) {
        if (phase == 2) { newRound(); return }
        if (phase == 0) {
            bet[turn] = m
            if (turn == 0) { turn = 1; return }
            deal(); return
        }
        when (m) {
            1 -> { hands[turn].add(draw()); if (total(hands[turn]) >= 21) done[turn] = true }
            2 -> done[turn] = true
            3 -> { bet[turn] *= 2; doubled[turn] = true; hands[turn].add(draw()); done[turn] = true }
        }
        val n = nextActor()
        if (n >= 0) { turn = n; return }
        dealerPlay()
    }
    private fun deal() {
        deck = Cards.shuffled(rng)
        for (i in 0..1) { hands[i].clear(); done[i] = false; doubled[i] = false }
        dealer.clear(); revealDealer = false
        for (k in 0..1) { for (i in 0..1) hands[i].add(draw()); dealer.add(draw()) }
        phase = 1
        for (i in 0..1) if (isBJ(hands[i])) done[i] = true
        val n = nextActor()
        if (n >= 0) turn = n else dealerPlay()
    }
    private fun dealerPlay() {
        revealDealer = true
        if (hands.any { total(it) <= 21 && !isBJ(it) }) while (total(dealer) < 17) dealer.add(draw())
        val dt = total(dealer); val dbj = isBJ(dealer)
        for (p in 0..1) {
            val pt = total(hands[p]); var delta: Int
            delta = when {
                pt > 21 -> -bet[p]
                isBJ(hands[p]) -> if (dbj) 0 else bet[p] * 3 / 2
                dbj -> -bet[p]
                dt > 21 -> bet[p]
                pt > dt -> bet[p]
                pt < dt -> -bet[p]
                else -> 0
            }
            bank[p] += delta; lastDelta[p] = delta
        }
        round++
        phase = 2; turn = 0
        if (round >= rounds || bank[0] < 10 || bank[1] < 10) {
            winner = if (bank[0] > bank[1]) 0 else if (bank[1] > bank[0]) 1 else DRAWN
        }
    }
    private fun newRound() { phase = 0; turn = 0; bet[0] = 0; bet[1] = 0; revealDealer = false }
    override fun eval(p: Int): Int = bank[p] - bank[1 - p]
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves()
        if (phase == 2) return PASS
        if (phase == 0) {
            if (level == 0) return ms[r.nextInt(ms.size)]
            val lead = bank[turn] - bank[1 - turn]
            val want = if (lead < -100) 100 else if (lead > 150) 25 else 50
            return ms.filter { it <= want }.maxOrNull() ?: ms.min()
        }
        if (r.nextInt(100) < intArrayOf(30, 8, 0, 0)[level]) return ms[r.nextInt(ms.size)]
        val h = hands[turn]; val t = total(h); val up = Cards.high(dealer[0]).let { if (it == 14) 11 else minOf(it, 10) }
        val s = soft(h)
        if (3 in ms && level >= 1) { if (!s && (t == 11 || (t == 10 && up <= 9) || (t == 9 && up in 3..6))) return 3; if (s && t in 17..18 && up in 4..6 && level >= 2) return 3 }
        return if (s) { if (t <= 17 || (t == 18 && up >= 9)) 1 else 2 }
        else { if (t <= 11) 1 else if (t >= 17) 2 else if (t >= 13 && up in 2..6) 2 else if (t == 12 && up in 4..6) 2 else 1 }
    }
}

// ======================================================================= Șeptică
/**
 * Șeptică (32 de cărți: 7..as). Se atacă cu o carte; adversarul poate „tăia" cu aceeași valoare sau cu un 7.
 * Cine taie ultimul ia cărțile când celălalt renunță (PASS). Puncte: zecile și așii (8 cărți).
 * Mutare = id carte, sau PASS (renunț).
 */
class Septica(seed: Long = 34L) : TurnGame() {
    override val id = "septica"
    override fun scoreStrings(): Array<String>? = arrayOf("${taken[0]}", "${taken[1]}")
    val hands = arrayOf(ArrayList<Int>(), ArrayList<Int>())
    var stock = ArrayList<Int>()
    val table = ArrayList<Int>()
    val taken = IntArray(2)          // puncte (zeci și ași)
    val takenCards = IntArray(2)
    var leadRank = -1
    var lastPlayer = -1
    var rng = Rng(seed)
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val hidden get() = true
    init {
        val d = Cards.shuffled(rng).filter { Cards.rank(it) == 0 || Cards.rank(it) in 6..12 }.toMutableList()
        stock = ArrayList(d)
        for (i in 0 until 4) for (p in 0..1) hands[p].add(stock.removeAt(stock.size - 1))
        turn = rng.nextInt(2)
    }
    override fun copy(): TurnGame { val g = Septica(1); for (i in 0..1) { g.hands[i].clear(); g.hands[i].addAll(hands[i]) }; g.stock = ArrayList(stock); g.table.clear(); g.table.addAll(table); taken.copyInto(g.taken); takenCards.copyInto(g.takenCards); g.leadRank = leadRank; g.lastPlayer = lastPlayer; g.rng = rng.copy(); g.turn = turn; g.winner = winner; return g }
    override fun determinize(p: Int, r: Rng): TurnGame {
        val g = copy() as Septica
        val unknown = ArrayList<Int>(g.hands[1 - p]); unknown.addAll(g.stock)
        Rng(r.next().toLong() * 3 + 2).shuffle(unknown)
        val n = g.hands[1 - p].size
        g.hands[1 - p].clear(); g.hands[1 - p].addAll(unknown.subList(0, n)); g.stock = ArrayList(unknown.subList(n, unknown.size))
        return g
    }
    private fun isPoint(c: Int) = Cards.rank(c) == 0 || Cards.rank(c) == 9
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val h = hands[turn]
        if (table.isEmpty()) return h.toIntArray()
        val l = ArrayList<Int>()
        for (c in h) if (Cards.rank(c) == leadRank || Cards.rank(c) == 6) l.add(c)
        l.add(PASS)
        return l.toIntArray()
    }
    override fun play(m: Int) {
        if (m == PASS) {
            // jucătorul curent renunță; ultimul jucător a cărui carte e pe masă ia cărțile
            val taker = lastPlayer
            for (c in table) if (isPoint(c)) taken[taker]++
            takenCards[taker] += table.size
            table.clear(); leadRank = -1
            refill(taker)
            turn = taker
            fixTurn()
            return
        }
        hands[turn].remove(m)
        if (table.isEmpty()) leadRank = Cards.rank(m)
        table.add(m); lastPlayer = turn
        turn = 1 - turn
    }
    private fun refill(first: Int) {
        for (p in intArrayOf(first, 1 - first)) while (hands[p].size < 4 && stock.isNotEmpty()) hands[p].add(stock.removeAt(stock.size - 1))
    }
    private fun fixTurn() {
        if (hands[0].isEmpty() && hands[1].isEmpty()) {
            val a = taken[0]; val b = taken[1]
            winner = if (a > b) 0 else if (b > a) 1 else DRAWN
        } else if (hands[turn].isEmpty()) turn = 1 - turn
    }
    override fun eval(p: Int): Int = (taken[p] - taken[1 - p]) * 100 + (if (turn == p) 0 else 0)
}

// ======================================================================= Whist pentru doi
/** 13 cărți pe jucător, atuul = culoarea cărții de sus din pachetul rămas. 13 levate; câștigă cine ia cel puțin 7. Mutare = id carte. */
class Whist(seed: Long = 35L) : TurnGame() {
    override val id = "whist"
    override fun scoreStrings(): Array<String>? = arrayOf("${won[0]}", "${won[1]}")
    val hands = arrayOf(ArrayList<Int>(), ArrayList<Int>())
    var stock = ArrayList<Int>()
    var trump = 0
    val trick = intArrayOf(-1, -1)
    var leader = 0
    val won = IntArray(2)
    var rng = Rng(seed)
    var lastTrickWinner = -1
    var lastTrick = intArrayOf(-1, -1)
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val hidden get() = true
    init {
        val d = Cards.shuffled(rng)
        for (i in 0 until 13) { hands[0].add(d[i]); hands[1].add(d[13 + i]) }
        stock = ArrayList(d.subList(26, 52)); trump = Cards.suit(stock[0])
        hands[0].sort(); hands[1].sort()
        turn = rng.nextInt(2); leader = turn
    }
    override fun copy(): TurnGame { val g = Whist(1); for (i in 0..1) { g.hands[i].clear(); g.hands[i].addAll(hands[i]) }; g.stock = ArrayList(stock); g.trump = trump; trick.copyInto(g.trick); g.leader = leader; won.copyInto(g.won); g.rng = rng.copy(); g.lastTrickWinner = lastTrickWinner; g.lastTrick = lastTrick.copyOf(); g.turn = turn; g.winner = winner; return g }
    override fun determinize(p: Int, r: Rng): TurnGame {
        val g = copy() as Whist
        val unknown = ArrayList<Int>(g.hands[1 - p]); unknown.addAll(g.stock.drop(1))   // cartea de atu e vizibilă
        val rr = Rng(r.next().toLong() * 7 + 3); rr.shuffle(unknown)
        val n = g.hands[1 - p].size
        if (trick[1 - p] >= 0 && false) return g
        g.hands[1 - p].clear(); g.hands[1 - p].addAll(unknown.subList(0, n)); g.hands[1 - p].sort()
        return g
    }
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val h = hands[turn]
        val led = trick[1 - turn]
        if (led >= 0 && h.any { Cards.suit(it) == Cards.suit(led) }) return h.filter { Cards.suit(it) == Cards.suit(led) }.toIntArray()
        return h.toIntArray()
    }
    override fun play(m: Int) {
        hands[turn].remove(m); trick[turn] = m
        if (trick[1 - turn] < 0) { turn = 1 - turn; return }
        val a = trick[leader]; val b = trick[1 - leader]
        val w = if (Cards.suit(a) == Cards.suit(b)) (if (Cards.high(b) > Cards.high(a)) 1 - leader else leader)
                else if (Cards.suit(b) == trump) 1 - leader else leader
        won[w]++; lastTrickWinner = w; lastTrick = intArrayOf(trick[0], trick[1])
        trick[0] = -1; trick[1] = -1; leader = w; turn = w
        if (hands[0].isEmpty()) winner = if (won[0] > won[1]) 0 else 1
    }
    override fun eval(p: Int): Int = (won[p] - won[1 - p]) * 100
}

// ======================================================================= Crazy Eights
/** Mutări: id carte; 1000+id*4+culoare pentru un 8 (alegi culoarea); 2000 = trag; PASS. */
class CrazyEights(seed: Long = 36L) : TurnGame() {
    override val id = "crazy8"
    val hands = arrayOf(ArrayList<Int>(), ArrayList<Int>())
    var stock = ArrayList<Int>()
    val discard = ArrayList<Int>()
    var suit = 0
    var passes = 0
    var rng = Rng(seed)
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val hidden get() = true
    init {
        stock = Cards.shuffled(rng)
        for (i in 0 until 7) for (p in 0..1) hands[p].add(stock.removeAt(stock.size - 1))
        var t = stock.removeAt(stock.size - 1)
        while (Cards.rank(t) == 7) { stock.add(0, t); t = stock.removeAt(stock.size - 1) }
        discard.add(t); suit = Cards.suit(t)
    }
    override fun copy(): TurnGame { val g = CrazyEights(1); for (i in 0..1) { g.hands[i].clear(); g.hands[i].addAll(hands[i]) }; g.stock = ArrayList(stock); g.discard.clear(); g.discard.addAll(discard); g.suit = suit; g.passes = passes; g.rng = rng.copy(); g.turn = turn; g.winner = winner; return g }
    override fun determinize(p: Int, r: Rng): TurnGame {
        val g = copy() as CrazyEights
        val unknown = ArrayList<Int>(g.hands[1 - p]); unknown.addAll(g.stock)
        Rng(r.next().toLong() * 3 + 7).shuffle(unknown)
        val n = g.hands[1 - p].size
        g.hands[1 - p].clear(); g.hands[1 - p].addAll(unknown.subList(0, n)); g.stock = ArrayList(unknown.subList(n, unknown.size))
        g.rng = Rng(r.next().toLong() * 5 + 1)
        return g
    }
    fun top() = discard.last()
    private fun playable(c: Int) = Cards.rank(c) == 7 || Cards.suit(c) == suit || Cards.rank(c) == Cards.rank(top())
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val l = ArrayList<Int>()
        for (c in hands[turn]) { if (Cards.rank(c) == 7) { for (s in 0..3) l.add(1000 + c * 4 + s) } else if (playable(c)) l.add(c) }
        if (l.isEmpty()) { if (stock.isNotEmpty() || discard.size > 1) l.add(2000) else l.add(PASS) }
        return l.toIntArray()
    }
    override fun play(m: Int) {
        if (m == PASS) { passes++; turn = 1 - turn; if (passes >= 2) endBlocked(); return }
        if (m == 2000) {
            if (stock.isEmpty()) { val t = discard.removeAt(discard.size - 1); stock = ArrayList(discard); rng.shuffle(stock); discard.clear(); discard.add(t) }
            hands[turn].add(stock.removeAt(stock.size - 1)); return
        }
        passes = 0
        val c: Int
        if (m >= 1000) { c = (m - 1000) / 4; suit = (m - 1000) % 4 } else { c = m; suit = Cards.suit(m) }
        hands[turn].remove(c); discard.add(c)
        if (hands[turn].isEmpty()) { winner = turn; return }
        turn = 1 - turn
    }
    private fun endBlocked() { winner = if (hands[0].size < hands[1].size) 0 else if (hands[1].size < hands[0].size) 1 else DRAWN }
    override fun eval(p: Int): Int = (hands[1 - p].size - hands[p].size) * 20
}

// ======================================================================= Go Fish
/** Mutare = rangul cerut (0..12), trebuie să ai cel puțin o carte de acel rang. */
class GoFish(seed: Long = 37L) : TurnGame() {
    override val id = "gofish"
    override fun scoreStrings(): Array<String>? = arrayOf("${books[0].size}", "${books[1].size}")
    val hands = arrayOf(ArrayList<Int>(), ArrayList<Int>())
    var stock = ArrayList<Int>()
    val books = arrayOf(ArrayList<Int>(), ArrayList<Int>())
    val known = IntArray(2)      // ranguri despre care se știe că jucătorul le deține (din cererile lui)
    var rng = Rng(seed)
    var lastAsked = -1; var lastGot = 0; var lastFished = false; var lastLucky = false
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val hidden get() = true
    init {
        stock = Cards.shuffled(rng)
        for (i in 0 until 7) for (p in 0..1) hands[p].add(stock.removeAt(stock.size - 1))
        for (p in 0..1) makeBooks(p)
    }
    override fun copy(): TurnGame { val g = GoFish(1); for (i in 0..1) { g.hands[i].clear(); g.hands[i].addAll(hands[i]); g.books[i].clear(); g.books[i].addAll(books[i]) }; g.stock = ArrayList(stock); known.copyInto(g.known); g.rng = rng.copy(); g.lastAsked = lastAsked; g.lastGot = lastGot; g.lastFished = lastFished; g.lastLucky = lastLucky; g.turn = turn; g.winner = winner; return g }
    override fun determinize(p: Int, r: Rng): TurnGame {
        val g = copy() as GoFish
        val unknown = ArrayList<Int>(g.hands[1 - p]); unknown.addAll(g.stock)
        Rng(r.next().toLong() * 3 + 9).shuffle(unknown)
        val n = g.hands[1 - p].size
        g.hands[1 - p].clear(); g.hands[1 - p].addAll(unknown.subList(0, n)); g.stock = ArrayList(unknown.subList(n, unknown.size))
        return g
    }
    private fun makeBooks(p: Int) {
        for (r in 0..12) if (hands[p].count { Cards.rank(it) == r } == 4) { hands[p].removeAll { Cards.rank(it) == r }; books[p].add(r); known[p] = known[p] and (1 shl r).inv() }
    }
    private fun drawIfEmpty(p: Int) { if (hands[p].isEmpty()) { var k = 0; while (k < 5 && stock.isNotEmpty()) { hands[p].add(stock.removeAt(stock.size - 1)); k++ }; makeBooks(p) } }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else hands[turn].map { Cards.rank(it) }.distinct().sorted().toIntArray()
    override fun play(m: Int) {
        val p = turn; val o = 1 - p
        lastAsked = m; lastFished = false; lastLucky = false
        known[p] = known[p] or (1 shl m)
        val give = hands[o].filter { Cards.rank(it) == m }
        var again = false
        if (give.isNotEmpty()) { hands[o].removeAll(give); hands[p].addAll(give); lastGot = give.size; again = true }
        else {
            lastGot = 0; lastFished = true
            if (stock.isNotEmpty()) { val c = stock.removeAt(stock.size - 1); hands[p].add(c); if (Cards.rank(c) == m) { again = true; lastLucky = true } }
        }
        makeBooks(p); makeBooks(o)
        if (books[0].size + books[1].size == 13) { finish(); return }
        drawIfEmpty(p); drawIfEmpty(o)
        if (hands[0].isEmpty() && hands[1].isEmpty()) { finish(); return }
        if (stock.isEmpty() && (hands[0].isEmpty() || hands[1].isEmpty())) { finish(); return }
        if (!again || hands[p].isEmpty()) turn = o
        if (hands[turn].isEmpty()) turn = 1 - turn
    }
    private fun finish() { winner = if (books[0].size > books[1].size) 0 else if (books[1].size > books[0].size) 1 else DRAWN }
    override fun eval(p: Int): Int = (books[p].size - books[1 - p].size) * 100 + (hands[p].size - hands[1 - p].size)
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves()
        if (r.nextInt(100) < intArrayOf(45, 20, 3, 0)[level]) return ms[r.nextInt(ms.size)]
        val o = 1 - turn
        val sure = ms.filter { (known[o] shr it) and 1 == 1 && hands[o].any { c -> Cards.rank(c) == it } }
        if (sure.isNotEmpty()) return sure.maxByOrNull { rk -> hands[turn].count { Cards.rank(it) == rk } }
        return ms.maxByOrNull { rk -> hands[turn].count { Cards.rank(it) == rk } * 10 + r.nextInt(10) }
    }
}

// ======================================================================= Memorie cu cărți
/** 24 de cărți (12 perechi de aceeași valoare și culoare roșie/neagră). Mutare = poziția cărții întoarse. */
class CardMemory(seed: Long = 38L) : TurnGame() {
    override val id = "memorie"
    override fun scoreStrings(): Array<String>? = arrayOf("${score[0]}", "${score[1]}")
    val card = IntArray(24)
    val matched = BooleanArray(24)
    val up = BooleanArray(24)
    val seen = BooleanArray(24)
    val score = IntArray(2)
    var first = -1
    var mismatch = false
    var m1 = -1; var m2 = -1
    var rng = Rng(seed)
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val hidden get() = true
    init {
        val l = ArrayList<Int>()
        for (r in 0 until 12) { val (s1, s2) = if (r % 2 == 0) 0 to 3 else 1 to 2; l.add(s1 * 13 + r); l.add(s2 * 13 + r) }
        rng.shuffle(l); for (i in 0 until 24) card[i] = l[i]
    }
    override fun copy(): TurnGame { val g = CardMemory(1); card.copyInto(g.card); matched.copyInto(g.matched); up.copyInto(g.up); seen.copyInto(g.seen); score.copyInto(g.score); g.first = first; g.mismatch = mismatch; g.m1 = m1; g.m2 = m2; g.rng = rng.copy(); g.turn = turn; g.winner = winner; return g }
    override fun determinize(p: Int, r: Rng): TurnGame {
        val g = copy() as CardMemory
        val pos = (0 until 24).filter { !g.seen[it] && !g.matched[it] }
        val vals = pos.map { g.card[it] }.toMutableList(); Rng(r.next().toLong() * 3 + 5).shuffle(vals)
        for ((i, q) in pos.withIndex()) g.card[q] = vals[i]
        return g
    }
    override fun moves(): IntArray = if (winner != ONGOING) IntArray(0) else (0 until 24).filter { !matched[it] && (!up[it] || mismatch) && it != first }.toIntArray()
    override fun play(m: Int) {
        if (mismatch) { up[m1] = false; up[m2] = false; mismatch = false; m1 = -1; m2 = -1 }
        up[m] = true; seen[m] = true
        if (first < 0) { first = m; return }
        val a = first; first = -1
        if (Cards.rank(card[a]) == Cards.rank(card[m])) {
            matched[a] = true; matched[m] = true; up[a] = false; up[m] = false; score[turn]++
            if (score[0] + score[1] == 12) winner = if (score[0] > score[1]) 0 else if (score[1] > score[0]) 1 else DRAWN
        } else { mismatch = true; m1 = a; m2 = m; turn = 1 - turn }
    }
    override fun eval(p: Int): Int = (score[p] - score[1 - p]) * 100
    override fun aiMove(level: Int, r: Random): Int? {
        val ms = moves()
        val keep = intArrayOf(25, 55, 85, 100)[level]
        val mem = BooleanArray(24) { seen[it] && !matched[it] && r.nextInt(100) < keep }
        if (first >= 0) {
            val v = Cards.rank(card[first])
            val hit = ms.firstOrNull { mem[it] && Cards.rank(card[it]) == v && it != first }
            if (hit != null) return hit
            val unseen = ms.filter { !mem[it] }.ifEmpty { ms.toList() }; return unseen[r.nextInt(unseen.size)]
        }
        // pereche cunoscută?
        for (a in 0 until 24) if (mem[a] && a in ms) for (b in a + 1 until 24) if (mem[b] && Cards.rank(card[a]) == Cards.rank(card[b])) return a
        val unseen = ms.filter { !mem[it] }.ifEmpty { ms.toList() }
        return unseen[r.nextInt(unseen.size)]
    }
}

// ======================================================================= Macao
/**
 * Macao (2 jucători). 2 = +2 cărți, 3 = +3 (se pot însuma cu alt 2 sau 3), 4 = adversarul pierde tura (se contrează cu alt 4),
 * 7 și As = alegi culoarea. Nu poți închide cu o carte specială. Mutări: id carte; 1000+id*4+culoare (7/As);
 * 2000 = trag o carte (nu ai ce juca); 2001 = accept (iau cărțile / pierd tura).
 */
class Macao(seed: Long = 39L) : TurnGame() {
    override val id = "macao"
    val hands = arrayOf(ArrayList<Int>(), ArrayList<Int>())
    var stock = ArrayList<Int>()
    val discard = ArrayList<Int>()
    var suit = 0
    var drawPending = 0
    var skipPending = 0
    var rng = Rng(seed)
    var lastEvent = 0      // 1 = a tras, 2 = a pierdut tura, 3 = a luat penalizare
    override var turn = 0
        private set
    override var winner = ONGOING
        private set
    override val hidden get() = true
    init {
        stock = Cards.shuffled(rng)
        for (i in 0 until 5) for (p in 0..1) hands[p].add(stock.removeAt(stock.size - 1))
        var t = stock.removeAt(stock.size - 1)
        while (isAction(t)) { stock.add(0, t); t = stock.removeAt(stock.size - 1) }
        discard.add(t); suit = Cards.suit(t)
    }
    override fun copy(): TurnGame { val g = Macao(1); for (i in 0..1) { g.hands[i].clear(); g.hands[i].addAll(hands[i]) }; g.stock = ArrayList(stock); g.discard.clear(); g.discard.addAll(discard); g.suit = suit; g.drawPending = drawPending; g.skipPending = skipPending; g.rng = rng.copy(); g.lastEvent = lastEvent; g.turn = turn; g.winner = winner; return g }
    override fun determinize(p: Int, r: Rng): TurnGame {
        val g = copy() as Macao
        val unknown = ArrayList<Int>(g.hands[1 - p]); unknown.addAll(g.stock)
        Rng(r.next().toLong() * 3 + 11).shuffle(unknown)
        val n = g.hands[1 - p].size
        g.hands[1 - p].clear(); g.hands[1 - p].addAll(unknown.subList(0, n)); g.stock = ArrayList(unknown.subList(n, unknown.size))
        g.rng = Rng(r.next().toLong() * 5 + 3)
        return g
    }
    companion object { fun isAction(c: Int): Boolean { val r = Cards.rank(c); return r == 1 || r == 2 || r == 3 || r == 6 || r == 0 } }
    fun top() = discard.last()
    override fun moves(): IntArray {
        if (winner != ONGOING) return IntArray(0)
        val h = hands[turn]; val l = ArrayList<Int>()
        val last = h.size == 1
        for (c in h) {
            val rk = Cards.rank(c)
            if (last && isAction(c)) continue
            if (drawPending > 0) { if (rk == 1 || rk == 2) l.add(c); continue }
            if (skipPending > 0) { if (rk == 3) l.add(c); continue }
            if (rk == 6 || rk == 0) { for (s in 0..3) l.add(1000 + c * 4 + s); continue }
            if (Cards.suit(c) == suit || rk == Cards.rank(top())) l.add(c)
        }
        if (drawPending > 0 || skipPending > 0) l.add(2001)
        else if (l.isEmpty()) l.add(2000)
        return l.toIntArray()
    }
    private fun drawCards(p: Int, n: Int) {
        repeat(n) {
            if (stock.isEmpty()) { val t = discard.removeAt(discard.size - 1); stock = ArrayList(discard); rng.shuffle(stock); discard.clear(); discard.add(t) }
            if (stock.isNotEmpty()) hands[p].add(stock.removeAt(stock.size - 1))
        }
    }
    override fun play(m: Int) {
        lastEvent = 0
        if (m == 2000) { drawCards(turn, 1); lastEvent = 1; turn = 1 - turn; return }
        if (m == 2001) {
            if (drawPending > 0) { drawCards(turn, drawPending); drawPending = 0; lastEvent = 3 }
            else { skipPending = 0; lastEvent = 2 }
            // cine acceptă penalizarea își continuă tura? nu: pierde mutarea
            turn = 1 - turn
            if (skipPending > 0) skipPending = 0
            return
        }
        val c: Int
        if (m >= 1000) { c = (m - 1000) / 4; suit = (m - 1000) % 4 } else { c = m; suit = Cards.suit(m) }
        hands[turn].remove(c); discard.add(c)
        when (Cards.rank(c)) {
            1 -> drawPending += 2
            2 -> drawPending += 3
            3 -> skipPending += 1
        }
        if (hands[turn].isEmpty()) { winner = turn; return }
        turn = 1 - turn
    }
    override fun eval(p: Int): Int = (hands[1 - p].size - hands[p].size) * 20
}
