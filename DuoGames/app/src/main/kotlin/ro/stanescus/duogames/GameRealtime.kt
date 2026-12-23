package ro.stanescus.duogames

import kotlin.math.*
import kotlin.random.Random

/** Joc în timp real: UI-ul apelează step(dt) la ~60 FPS și trimite intrări; AI-ul controlează un jucător prin ai(). */
abstract class RtGame {
    abstract val id: String
    var winner = ONGOING
    var time = 0.0
    abstract fun step(dt: Double)
    abstract fun ai(p: Int, level: Int, r: Random, dt: Double)
    open val scoreText: String get() = ""
}

// ======================================================================= Air Hockey
class AirHockey(val toGoals: Int = 7, val timeLimit: Double = 180.0) : RtGame() {
    override val id = "airhockey"
    var strikeLen = 14.0
    val strikeSpeed = doubleArrayOf(90.0, 140.0, 200.0, 260.0)
    companion object { const val W = 100.0; const val H = 160.0; const val PR = 3.6; const val MR = 7.5; const val G0 = 30.0; const val G1 = 70.0; const val MAXV = 280.0 }
    val world = World()
    val puck = Body(0, W / 2, H / 2, PR, 1.0)
    val mallet = arrayOf(Body(1, W / 2, H - 22.0, MR, 60.0), Body(2, W / 2, 22.0, MR, 60.0))
    val target = arrayOf(doubleArrayOf(W / 2, H - 22.0), doubleArrayOf(W / 2, 22.0))
    val score = IntArray(2)
    var serveTimer = 0.8
    var lastGoal = -1
    var hitFlash = 0.0; var wallFlash = 0.0
    var stillTimer = 0.0; var lastTouch = 0
    var maxMalletSpeed = doubleArrayOf(MAXV, MAXV)
    init {
        world.decel = 5.0; world.bodyRest = 0.96; world.stopSpeed = 0.1
        world.add(puck); world.add(mallet[0]); world.add(mallet[1])
        for (s in listOf(Seg(0.0, 0.0, G0, 0.0, 0.9), Seg(G1, 0.0, W, 0.0, 0.9), Seg(0.0, H, G0, H, 0.9), Seg(G1, H, W, H, 0.9), Seg(0.0, 0.0, 0.0, H, 0.9), Seg(W, 0.0, W, H, 0.9),
            Seg(G0, 0.0, G0, -10.0, 0.4), Seg(G1, 0.0, G1, -10.0, 0.4), Seg(G0, -10.0, G1, -10.0, 0.3), Seg(G0, H, G0, H + 10.0, 0.4), Seg(G1, H, G1, H + 10.0, 0.4), Seg(G0, H + 10.0, G1, H + 10.0, 0.3))) world.walls.add(s)
        serve(0)
        world.onBody = { a, b -> if (a.id == 0 || b.id == 0) { hitFlash = 0.12; val o = if (a.id == 0) b else a; if (o.id >= 1) lastTouch = o.id - 1 } }
        world.onWall = { b, _ -> if (b.id == 0) wallFlash = 0.1 }
    }
    private fun serve(toward: Int) { puck.x = W / 2; puck.y = H / 2 + (if (toward == 0) 25.0 else -25.0); puck.vx = 0.0; puck.vy = 0.0; serveTimer = 0.8 }
    fun setTarget(p: Int, x: Double, y: Double) { target[p][0] = x; target[p][1] = y }
    override fun step(dt: Double) {
        if (winner != ONGOING) return
        time += dt; hitFlash = max(0.0, hitFlash - dt); wallFlash = max(0.0, wallFlash - dt)
        for (p in 0..1) {
            val m = mallet[p]
            var tx = target[p][0].coerceIn(MR, W - MR); var ty = if (p == 0) target[p][1].coerceIn(H / 2 + MR * 0.5, H - MR) else target[p][1].coerceIn(MR, H / 2 - MR * 0.5)
            val dx = tx - m.x; val dy = ty - m.y; val d = hypot(dx, dy)
            val vmax = maxMalletSpeed[p]
            val sp = min(vmax, d / dt)
            if (d > 1e-6) { m.vx = dx / d * sp; m.vy = dy / d * sp } else { m.vx = 0.0; m.vy = 0.0 }
        }
        if (serveTimer > 0) serveTimer -= dt
        world.step(dt)
        // mânerele nu trec de jumătatea lor
        for (p in 0..1) { val m = mallet[p]; m.x = m.x.coerceIn(MR, W - MR); if (p == 0) m.y = m.y.coerceIn(H / 2 + MR * 0.5, H - MR) else m.y = m.y.coerceIn(MR, H / 2 - MR * 0.5) }
        val sp = puck.speed(); if (sp > MAXV * 1.4) { puck.vx *= MAXV * 1.4 / sp; puck.vy *= MAXV * 1.4 / sp }
        if (puck.speed() < 4.0 && serveTimer <= 0.0) stillTimer += dt else stillTimer = 0.0
        if (stillTimer > 3.5) { stillTimer = 0.0; serve(lastTouch) }
        if (puck.y < -1.0 && puck.x in G0..G1) goal(0) else if (puck.y > H + 1.0 && puck.x in G0..G1) goal(1)
        // siguranță: puc ieșit
        if (puck.x < -10 || puck.x > W + 10 || puck.y < -20 || puck.y > H + 20) serve(0)
        // puc blocat într-o poziție fără viteză lângă mâner: împingere
        if (winner == ONGOING && time > timeLimit) { if (score[0] != score[1]) winner = if (score[0] > score[1]) 0 else 1 else if (time > timeLimit + 40) winner = DRAWN }
    }
    private fun goal(p: Int) { score[p]++; lastGoal = p; if (score[p] >= toGoals) { winner = p; return }; serve(1 - p) }
    override val scoreText get() = "${score[0]} : ${score[1]}"
    override fun ai(p: Int, level: Int, r: Random, dt: Double) {
        val moveSpd = doubleArrayOf(120.0, 170.0, 220.0, 270.0)[level]; var strike = false
        maxMalletSpeed[p] = moveSpd
        val m = mallet[p]; val sgn = if (p == 0) 1.0 else -1.0
        val home = if (p == 0) H - 20.0 else 20.0
        val ownHalf = if (p == 0) puck.y >= H / 2 - 12.0 else puck.y < H / 2 + 12.0
        val err = doubleArrayOf(9.0, 5.0, 2.0, 0.6)[level]
        val enemyGoalY = if (p == 0) 0.0 else H
        var tx: Double; var ty: Double
        val toward = if (p == 0) puck.vy > 8 else puck.vy < -8
        if (ownHalf && puck.speed() < (if (level >= 2) 95.0 else 60.0) && serveTimer <= 0.0 || (serveTimer > 0 && ownHalf)) {
            // atac: ne punem în spatele pucului pe linia către poartă și lovim puternic
            val aimX = if (level >= 2) (if (puck.x < W / 2) W / 2 + 14 else W / 2 - 14) else W / 2
            val dx = aimX - puck.x; val dy = enemyGoalY - puck.y; val l = hypot(dx, dy).coerceAtLeast(1e-6)
            val ux = dx / l; val uy = dy / l
            val back = PR + MR + 2.0
            val bxp = puck.x - ux * back; val byp = puck.y - uy * back
            val aheadOfPuck = (p == 0 && m.y < puck.y + 3.0) || (p == 1 && m.y > puck.y - 3.0)
            if (aheadOfPuck) {         // ocolește pucul lateral
                tx = puck.x + (if (m.x < puck.x) -1.0 else 1.0) * (MR + PR + 6.0); ty = puck.y - uy * (MR + 10.0)
            } else if (hypot(m.x - bxp, m.y - byp) < 6.0 + (3 - level) * 2.0) {
                tx = puck.x + ux * strikeLen; ty = puck.y + uy * strikeLen; strike = true         // lovitură
            } else { tx = bxp; ty = byp }
        } else {
            // apărare: prezice x la linia noastră
            var px = puck.x; var py = puck.y; var vx = puck.vx; var vy = puck.vy
            if (toward && abs(vy) > 1e-3) {
                val t = (home - py) / vy; px += vx * t
                var xx = px; var guard = 0
                while ((xx < PR || xx > W - PR) && guard++ < 4) { if (xx < PR) xx = 2 * PR - xx; if (xx > W - PR) xx = 2 * (W - PR) - xx }
                tx = xx; ty = home
            } else { tx = W / 2 + (puck.x - W / 2) * 0.55; ty = home }
        }
        if (strike) maxMalletSpeed[p] = strikeSpeed[level]
        target[p][0] = tx + r.nextDouble(-err, err); target[p][1] = ty
    }
}

// ======================================================================= Ping-Pong
class PingPong(val to: Int = 11) : RtGame() {
    override val id = "pingpong"
    companion object { const val W = 100.0; const val L = 200.0; const val NET = 7.0; const val G = 420.0; const val BR = 2.0; const val PRAD = 9.0 }
    var bx = 50.0; var by = 150.0; var bz = 12.0; var bvx = 0.0; var bvy = 0.0; var bvz = 0.0
    val px = doubleArrayOf(50.0, 50.0); val py = doubleArrayOf(215.0, -15.0); val pvx = DoubleArray(2); val pvy = DoubleArray(2)
    val tx = doubleArrayOf(50.0, 50.0); val ty = doubleArrayOf(215.0, -15.0)
    val score = IntArray(2)
    var server = 0
    var lastHitter = -1
    var oppBounces = 0
    var phase = 0            // 0 = așteptare serviciu, 1 = schimb
    var timer = 1.0
    var rallyHits = 0
    var lastPoint = -1
    var bounceEvent = 0.0; var hitEvent = 0.0
    var maxSpeed = doubleArrayOf(300.0, 300.0)
    private val missFlag = BooleanArray(2); private var missHit = -1
    init { placeServe() }
    private fun side(y: Double) = if (y > L / 2) 0 else 1
    private fun placeServe() {
        phase = 0; timer = 1.0; lastHitter = -1; oppBounces = 0; rallyHits = 0
        bx = px[server]; by = if (server == 0) 170.0 else 30.0; bz = 14.0; bvx = 0.0; bvy = 0.0; bvz = 0.0
    }
    fun setTarget(p: Int, x: Double, y: Double) { tx[p] = x; ty[p] = y }
    /** Calculează viteza inițială pentru ca mingea să cadă în (lx, ly) în timpul T trecând peste fileu. */
    private fun launch(hitter: Int, lx: Double, ly: Double, hs: Double) {
        val dx = lx - bx; val dy = ly - by; val dist = hypot(dx, dy).coerceAtLeast(1.0)
        var T = dist / hs
        var vz = 0.0
        for (k in 0 until 40) {
            vz = (0.5 * G * T * T - bz) / T
            // înălțimea la fileu
            val tn = (L / 2 - by) / (dy / T).let { if (abs(it) < 1e-6) 1e-6 else it }
            val zn = bz + vz * tn - 0.5 * G * tn * tn
            if (tn <= 0 || zn > NET + 4.0) break
            T += 0.04
        }
        bvx = dx / T; bvy = dy / T; bvz = vz
    }
    private fun point(p: Int) {
        score[p]++; lastPoint = p
        val total = score[0] + score[1]
        val a = score[0]; val b = score[1]
        if ((a >= to || b >= to) && abs(a - b) >= 2 || a >= to + 4 || b >= to + 4) { winner = if (a > b) 0 else 1; return }
        server = if (total / 2 % 2 == 0) 0 else 1
        if (total >= 2 * (to - 1)) server = total % 2
        placeServe()
    }
    override val scoreText get() = "${score[0]} : ${score[1]}"
    override fun step(dt: Double) {
        if (winner != ONGOING) return
        time += dt; bounceEvent = max(0.0, bounceEvent - dt); hitEvent = max(0.0, hitEvent - dt)
        for (p in 0..1) {
            val x = tx[p].coerceIn(-5.0, W + 5.0); val y = if (p == 0) ty[p].coerceIn(L / 2 + 14.0, L + 45.0) else ty[p].coerceIn(-45.0, L / 2 - 14.0)
            val dx = x - px[p]; val dy = y - py[p]; val d = hypot(dx, dy); val sp = min(maxSpeed[p], d / dt)
            if (d > 1e-6) { pvx[p] = dx / d * sp; pvy[p] = dy / d * sp } else { pvx[p] = 0.0; pvy[p] = 0.0 }
            px[p] += pvx[p] * dt; py[p] += pvy[p] * dt
        }
        if (phase == 0) {
            timer -= dt; bx = px[server]; by = if (server == 0) maxOf(py[server] - 25, 150.0) else minOf(py[server] + 25, 50.0); bz = 14.0
            if (timer <= 0) { // serviciu automat: aterizează în jumătatea adversarului
                val lx = (50.0 + (px[server] - 50.0) * -0.3).coerceIn(15.0, 85.0); val ly = if (server == 0) 55.0 else 145.0
                launch(server, lx, ly, 120.0); phase = 1; lastHitter = server; oppBounces = 0; hitEvent = 0.1 }
            return
        }
        // integrare cu pași mici
        val n = 3; val h = dt / n
        repeat(n) {
            val oldY = by
            bx += bvx * h; by += bvy * h; bz += bvz * h; bvz -= G * h
            // fileu
            if ((oldY - L / 2) * (by - L / 2) < 0 && bz < NET && bx > -4 && bx < W + 4) { point(1 - lastHitter.coerceAtLeast(0)); return }
            if (bz <= 0.0 && bvz < 0) {
                bounceEvent = 0.1
                val onTable = bx in 0.0..W && by in 0.0..L
                if (!onTable) { // în afara mesei
                    if (oppBounces >= 1) point(lastHitter) else point(1 - lastHitter)
                    return
                }
                val s = side(by); bz = 0.0; bvz = -bvz * 0.86; bvx *= 0.985; bvy *= 0.985
                if (s == lastHitter) { // a căzut pe jumătatea proprie
                    point(1 - lastHitter); return }
                oppBounces++
                if (oppBounces >= 2) { point(lastHitter); return }
            }
            // lovire cu paletă
            val other = 1 - lastHitter
            if (lastHitter >= 0 && oppBounces == 1) {
                val p = other
                if (hypot(bx - px[p], by - py[p]) < PRAD + BR && bz < 20.0) {
                    val off = ((bx - px[p]) / (PRAD + BR)).coerceIn(-1.0, 1.0)
                    val speedP = hypot(pvx[p], pvy[p])
                    val hs = (125.0 + speedP * 0.5).coerceIn(110.0, 290.0)
                    val depth = (50.0 + max(0.0, if (p == 0) -pvy[p] else pvy[p]) * 0.18).coerceIn(30.0, 92.0)
                    val lx = (50.0 + off * 34.0 + pvx[p] * 0.12 - (px[p] - 50.0) * 0.25).coerceIn(8.0, 92.0)
                    val ly = if (p == 0) L / 2 - depth else L / 2 + depth
                    launch(p, lx, ly, hs); lastHitter = p; oppBounces = 0; rallyHits++; hitEvent = 0.12
                }
            }
            if (by < -80 || by > L + 80 || bx < -80 || bx > W + 80) { if (oppBounces >= 1) point(lastHitter) else point(1 - lastHitter); return }
        }
    }
    override fun ai(p: Int, level: Int, r: Random, dt: Double) {
        maxSpeed[p] = doubleArrayOf(110.0, 160.0, 210.0, 270.0)[level]
        val err = doubleArrayOf(9.0, 5.0, 2.0, 0.5)[level]
        val homeY = if (p == 0) L / 2 + 55.0 else L / 2 - 55.0
        if (phase == 0) { tx[p] = 50.0 + r.nextDouble(-15.0, 15.0); ty[p] = if (p == 0) 210.0 else -10.0; return }
        // dacă mingea vine spre noi: prezicem punctul în care e la înălțimea lovirii după al doilea contact
        val coming = (lastHitter != p)
        if (coming && missHit != rallyHits + 1000 * score[0] + 100000 * score[1]) { missHit = rallyHits + 1000 * score[0] + 100000 * score[1]; missFlag[p] = r.nextInt(100) < intArrayOf(32, 16, 7, 3)[level] }
        if (coming) {
            var x = bx; var y = by; var z = bz; var vx = bvx; var vy = bvy; var vz = bvz; var bounced = oppBounces
            var hitX = x; var hitY = y; var found = false
            for (k in 0 until 500) { val h = 0.01; x += vx * h; y += vy * h; z += vz * h; vz -= G * h
                if (z <= 0 && vz < 0) { z = 0.0; vz = -vz * 0.86; bounced++; if (side(y) == p && bounced >= 1 && !found) { hitX = x; hitY = y; found = true } }
                if (found && vz > 0 && z > 4.0) { hitX = x; hitY = y; break }
                if (y < -100 || y > L + 100) break }
            val wantY = if (p == 0) hitY + 6.0 else hitY - 6.0
            tx[p] = hitX + r.nextDouble(-err, err) + (if (missFlag[p]) 34.0 else 0.0); ty[p] = wantY.coerceIn(if (p == 0) L / 2 + 20.0 else -40.0, if (p == 0) L + 40.0 else L / 2 - 20.0)
        } else { tx[p] = 50.0; ty[p] = homeY }
    }
}

// ======================================================================= Trage de frânghie
class TugOfWar : RtGame() {
    override val id = "frangie"
    var pos = 0.0           // −1 = jucătorul 0 a câștigat (a tras la stânga/jos), +1 = jucătorul 1
    var vel = 0.0
    val power = DoubleArray(2)
    val lastTap = DoubleArray(2)
    val taps = IntArray(2)
    val aiAcc = DoubleArray(2)
    fun tap(p: Int) {
        if (winner != ONGOING) return
        val gap = time - lastTap[p]; lastTap[p] = time; taps[p]++
        val eff = if (gap < 0.07) 0.25 else 1.0         // fără auto-clicker: apăsările prea rapide valorează puțin
        vel += (if (p == 0) -1.0 else 1.0) * 0.075 * eff
    }
    override fun step(dt: Double) {
        if (winner != ONGOING) return
        time += dt
        vel *= exp(-3.2 * dt); pos += vel * dt * 9.0
        pos *= 1.0 - 0.02 * dt           // ușoară readucere la centru
        if (pos <= -1.0) winner = 0 else if (pos >= 1.0) winner = 1
        if (time > 90.0 && winner == ONGOING) winner = if (pos < 0) 0 else if (pos > 0) 1 else DRAWN
    }
    override fun ai(p: Int, level: Int, r: Random, dt: Double) {
        val rate = doubleArrayOf(3.2, 4.6, 6.0, 7.4)[level] * (0.85 + 0.3 * sin(time * 1.7 + p))
        aiAcc[p] += rate * dt * (0.8 + 0.4 * r.nextDouble())
        while (aiAcc[p] >= 1.0) { aiAcc[p] -= 1.0; tap(p) }
    }
}

// ======================================================================= Duel de reflexe
class ReflexDuel(val seed: Long = 81L, val best: Int = 3) : RtGame() {
    override val id = "reflexe"
    val rng = Rng(seed)
    var phase = 0                   // 0 așteptare, 1 SEMNAL, 2 rezultat rundă
    var wait = 2.0; var sinceGo = 0.0; var pause = 0.0
    val wins = IntArray(2)
    var roundWinner = -1; var falseStart = false
    val reaction = DoubleArray(2) { -1.0 }
    val aiTime = DoubleArray(2) { -1.0 }
    var rounds = 0
    init { newRound() }
    private fun newRound() { phase = 0; wait = 1.5 + rng.nextInt(3500) / 1000.0; sinceGo = 0.0; roundWinner = -1; falseStart = false; reaction[0] = -1.0; reaction[1] = -1.0; aiTime[0] = -1.0; aiTime[1] = -1.0; time = 0.0 }
    fun tap(p: Int) {
        if (winner != ONGOING) return
        when (phase) {
            0 -> { roundWinner = 1 - p; falseStart = true; endRound() }
            1 -> if (roundWinner < 0) { roundWinner = p; reaction[p] = sinceGo; endRound() }
        }
    }
    private fun endRound() { phase = 2; pause = 1.8; wins[roundWinner]++; rounds++; if (wins[roundWinner] >= best) winner = roundWinner }
    override fun step(dt: Double) {
        if (winner != ONGOING) return
        when (phase) {
            0 -> { time += dt; wait -= dt; if (wait <= 0) { phase = 1; sinceGo = 0.0 } }
            1 -> { sinceGo += dt }
            2 -> { pause -= dt; if (pause <= 0) newRound() }
        }
    }
    override val scoreText get() = "${wins[0]} : ${wins[1]}"
    override fun ai(p: Int, level: Int, r: Random, dt: Double) {
        if (phase == 0) {
            if (aiTime[p] < 0 && level == 0 && r.nextInt(2000) == 0) tap(p)      // rar: start greșit la nivelul începător
        } else if (phase == 1) {
            if (aiTime[p] < 0) aiTime[p] = max(0.12, (doubleArrayOf(0.62, 0.46, 0.34, 0.25)[level] + r.nextDouble(-1.0, 1.0) * doubleArrayOf(0.12, 0.09, 0.06, 0.03)[level]))
            if (sinceGo >= aiTime[p]) tap(p)
        }
    }
}

// ======================================================================= Curse de apăsări
class TapRace(val length: Int = 70) : RtGame() {
    override val id = "curse"
    val progress = DoubleArray(2)
    val heat = DoubleArray(2)
    val stall = DoubleArray(2)
    val aiAcc = DoubleArray(2)
    val taps = IntArray(2)
    fun tap(p: Int) {
        if (winner != ONGOING || stall[p] > 0) return
        taps[p]++; progress[p] += if (heat[p] < 0.6) 1.0 else 0.65; heat[p] += 0.075
        if (heat[p] >= 1.0) { stall[p] = 1.1; heat[p] = 0.45 }
        if (progress[p] >= length) winner = p
    }
    override fun step(dt: Double) {
        if (winner != ONGOING) return
        time += dt
        for (p in 0..1) { heat[p] = max(0.0, heat[p] - 0.30 * dt); if (stall[p] > 0) stall[p] = max(0.0, stall[p] - dt) }
        if (time > 90.0) winner = if (progress[0] > progress[1]) 0 else if (progress[1] > progress[0]) 1 else DRAWN
    }
    override fun ai(p: Int, level: Int, r: Random, dt: Double) {
        val maxRate = doubleArrayOf(4.0, 5.5, 7.0, 8.5)[level]
        val sustain = 0.30 / 0.075
        val rate = if (level == 0) maxRate * 0.7 else if (heat[p] < (0.55 + level * 0.1)) maxRate else (sustain * (0.95 + 0.05 * level))
        aiAcc[p] += rate * dt * (0.85 + 0.3 * r.nextDouble())
        while (aiAcc[p] >= 1.0) { aiAcc[p] -= 1.0; tap(p) }
    }
}
