package ro.stanescus.duogames

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

/** AI local: Alpha-Beta iterativ, MCTS (UCT) și Monte Carlo cu determinizare. Nu accesează informații ascunse. */
object Ai {
    @JvmField var speed = 1.0   // 1.0 = timpi normali; testele îl micșorează
    private const val INF = 1_000_000_000
    private const val WIN = 1_000_000

    private var deadline = 0L
    private var aborted = false
    private var nodes = 0

    fun choose(g: TurnGame, level: Int, rnd: Random = Random.Default): Int {
        val ms = g.moves()
        require(ms.isNotEmpty()) { "Nu există mutări" }
        if (ms.size == 1) return ms[0]
        val lv = level.coerceIn(0, 3)
        g.aiMove(lv, rnd)?.let { return it }
        return when {
            g.hidden || g.stochastic -> monteCarlo(g, lv, rnd, ms)
            g.preferMcts -> mcts(g, lv, rnd, ms)
            else -> alphaBeta(g, lv, rnd, ms)
        }
    }

    private fun ms(base: Long): Long = (base * speed).toLong().coerceAtLeast(5)

    // ---------------------------------------------------------------- Alpha-Beta
    private fun alphaBeta(g: TurnGame, level: Int, rnd: Random, rootMoves: IntArray): Int {
        if (level == 0 && rnd.nextInt(100) < 30) return rootMoves[rnd.nextInt(rootMoves.size)]
        val maxDepth = intArrayOf(1, 2, 64, 64)[level]
        val budget = longArrayOf(0, 0, ms(500), ms(1800))[level]
        deadline = System.nanoTime() + budget * 1_000_000L
        aborted = false; nodes = 0
        var order = rootMoves.copyOf()
        var bestMove = order[0]
        var bestScores = IntArray(order.size)
        var depth = 1
        while (depth <= maxDepth) {
            val scores = IntArray(order.size) { -INF }
            var alpha = -INF
            var curBest = order[0]; var curVal = -INF
            for ((i, m) in order.withIndex()) {
                val c = g.copy(); c.play(m)
                val v = if (c.turn == g.turn) search(c, depth, alpha, INF) else -search(c, depth - 1, -INF, -alpha)
                if (aborted) break
                scores[i] = v
                if (v > curVal) { curVal = v; curBest = m }
                if (v > alpha) alpha = v
            }
            if (aborted) break
            bestMove = curBest; bestScores = scores
            val idx = (0 until order.size).sortedByDescending { scores[it] }
            order = IntArray(order.size) { order[idx[it]] }
            if (curVal >= WIN / 2 || curVal <= -WIN / 2) break
            if (depth >= maxDepth || System.nanoTime() > deadline) break
            depth++
        }
        if (level == 0) {
            // începătorul alege uneori a doua variantă
            val sorted = rootMoves.indices.sortedByDescending { i -> bestScores.getOrElse(i) { 0 } }
            if (bestScores.size == rootMoves.size && rnd.nextInt(100) < 25 && sorted.size > 1) return rootMoves.getOrElse(sorted[1]) { bestMove }
        }
        return bestMove
    }

    private fun search(g: TurnGame, depth: Int, alpha0: Int, beta: Int): Int {
        val w = g.winner
        if (w != ONGOING) return if (w == DRAWN) 0 else if (w == g.turn) WIN + depth else -(WIN + depth)
        if (depth <= 0) return if (g.usesQuiescence) qsearch(g, alpha0, beta, 6) else g.eval(g.turn)
        if ((++nodes and 511) == 0 && System.nanoTime() > deadline) { aborted = true; return 0 }
        val list = g.moves()
        if (list.isEmpty()) return g.eval(g.turn)
        var alpha = alpha0
        var best = -INF
        for (m in list) {
            val c = g.copy(); c.play(m)
            val v = if (c.turn == g.turn) search(c, depth, alpha, beta) else -search(c, depth - 1, -beta, -alpha)
            if (aborted) return 0
            if (v > best) best = v
            if (best > alpha) alpha = best
            if (alpha >= beta) break
        }
        return best
    }

    private fun qsearch(g: TurnGame, alpha0: Int, beta: Int, qd: Int): Int {
        val stand = g.eval(g.turn)
        if (stand >= beta || qd <= 0) return stand
        if ((++nodes and 511) == 0 && System.nanoTime() > deadline) { aborted = true; return 0 }
        var alpha = maxOf(alpha0, stand)
        val caps = g.captures() ?: return stand
        for (m in caps) {
            val c = g.copy(); c.play(m)
            val w = c.winner
            val v = if (w != ONGOING) { if (w == DRAWN) 0 else if (w == g.turn) WIN else -WIN }
                    else if (c.turn == g.turn) qsearch(c, alpha, beta, qd - 1) else -qsearch(c, -beta, -alpha, qd - 1)
            if (aborted) return 0
            if (v >= beta) return v
            if (v > alpha) alpha = v
        }
        return alpha
    }

    // ---------------------------------------------------------------- MCTS (UCT)
    private class Node(val move: Int, val parent: Node?, val mover: Int) {
        var wins = 0.0; var visits = 0
        val children = ArrayList<Node>()
        var untried: IntArray? = null
        var next = 0
    }

    private fun mcts(g: TurnGame, level: Int, rnd: Random, rootMoves: IntArray): Int {
        if (level == 0 && rnd.nextInt(100) < 35) return rootMoves[rnd.nextInt(rootMoves.size)]
        val iterations = intArrayOf(60, 300, 1_000_000, 1_000_000)[level]
        val budget = longArrayOf(ms(60), ms(250), ms(700), ms(2500))[level]
        val end = System.nanoTime() + budget * 1_000_000L
        val root = Node(-1, null, -1)
        root.untried = rootMoves.copyOf().also { shuffleArr(it, rnd) }
        var it = 0
        while (it < iterations && System.nanoTime() < end) {
            it++
            var node = root
            val s = g.copy()
            // selecție
            while (node.untried != null && node.next >= node.untried!!.size && node.children.isNotEmpty() && s.winner == ONGOING) {
                var bestC: Node? = null; var bestV = -1.0
                val lg = ln(node.visits.toDouble() + 1)
                for (c in node.children) {
                    val v = c.wins / (c.visits + 1e-9) + 1.2 * sqrt(lg / (c.visits + 1e-9))
                    if (v > bestV) { bestV = v; bestC = c }
                }
                node = bestC!!
                s.play(node.move)
            }
            // expansiune
            if (s.winner == ONGOING) {
                if (node.untried == null) node.untried = s.moves().also { shuffleArr(it, rnd) }
                val u = node.untried!!
                if (node.next < u.size) {
                    val m = u[node.next++]
                    val mover = s.turn
                    s.play(m)
                    val ch = Node(m, node, mover)
                    node.children.add(ch); node = ch
                }
            }
            // simulare
            var steps = 0
            val cap = s.playoutCap * 4
            while (s.winner == ONGOING && steps < cap) {
                val fast = s.randomMove(rnd)
                if (fast != null) { s.play(fast); steps++; continue }
                val ml = s.moves(); if (ml.isEmpty()) break
                s.play(ml[rnd.nextInt(ml.size)]); steps++
            }
            val w = s.winner
            var n: Node? = node
            while (n != null) {
                if (n.mover >= 0) {
                    n.visits++
                    n.wins += when {
                        w == ONGOING -> 1.0 / (1.0 + exp(-s.eval(n.mover) / s.evalScale))
                        w == DRAWN -> 0.5
                        w == n.mover -> 1.0
                        else -> 0.0
                    }
                } else n.visits++
                n = n.parent
            }
        }
        return root.children.maxByOrNull { it.visits }?.move ?: rootMoves[0]
    }

    private fun shuffleArr(a: IntArray, rnd: Random) {
        for (i in a.size - 1 downTo 1) { val j = rnd.nextInt(i + 1); val t = a[i]; a[i] = a[j]; a[j] = t }
    }

    // ---------------------------------------------------------------- Monte Carlo cu determinizare
    private fun monteCarlo(g: TurnGame, level: Int, rnd: Random, rootMoves: IntArray): Int {
        val me = g.turn
        val r = Rng(rnd.nextLong())
        if (level == 0) {
            if (rnd.nextInt(100) < 40) return rootMoves[rnd.nextInt(rootMoves.size)]
            var best = rootMoves[0]; var bv = Int.MIN_VALUE
            for (m in rootMoves) {
                val c = g.determinize(me, r); c.play(m)
                val v = c.eval(me) + rnd.nextInt(20)
                if (v > bv) { bv = v; best = m }
            }
            return best
        }
        val budget = longArrayOf(0, ms(120), ms(450), ms(1500))[level]
        val end = System.nanoTime() + budget * 1_000_000L
        val sum = DoubleArray(rootMoves.size); val cnt = IntArray(rootMoves.size)
        var round = 0
        val minRounds = intArrayOf(0, 2, 4, 8)[level]
        while (round < minRounds || System.nanoTime() < end) {
            for (i in rootMoves.indices) {
                val d = g.determinize(me, r)
                d.play(rootMoves[i])
                var steps = 0
                val cap = d.playoutCap
                while (d.winner == ONGOING && steps < cap) {
                    val ml = d.moves(); if (ml.isEmpty()) break
                    d.play(ml[r.nextInt(ml.size)]); steps++
                }
                val w = d.winner
                sum[i] += when {
                    w == ONGOING -> 1.0 / (1.0 + exp(-d.eval(me) / d.evalScale))
                    w == DRAWN -> 0.5
                    w == me -> 1.0
                    else -> 0.0
                }
                cnt[i]++
                if (System.nanoTime() >= end && round >= minRounds) break
            }
            round++
            if (round > 4000) break
        }
        var best = 0; var bv = -1.0
        for (i in rootMoves.indices) { val v = if (cnt[i] == 0) -1.0 else sum[i] / cnt[i]; if (v > bv) { bv = v; best = i } }
        return rootMoves[best]
    }
}
