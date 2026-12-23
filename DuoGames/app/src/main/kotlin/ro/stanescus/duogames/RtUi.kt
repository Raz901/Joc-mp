package ro.stanescus.duogames

import kotlin.math.*

/** Vizualizare pentru jocurile în timp real: intrări multi-touch, jucătorul de jos = 0, cel de sus = 1 (în modul față în față). */
abstract class RtView(val rt: RtGame, val ctx: Ctx) {
    var W = 1000f; var H = 1000f
    abstract fun draw(s: Scene)
    open fun pointerDown(id: Int, x: Float, y: Float) {}
    open fun pointerMove(id: Int, x: Float, y: Float) {}
    open fun pointerUp(id: Int) {}
    /** Cine controlează o atingere în (x,y): în modul 1 (față în față) jumătatea de sus e jucătorul 1, altfel mereu 0. */
    fun playerAt(y: Float): Int = if (ctx.mode == 1 && y < H / 2) 1 else 0
    fun text(s: Scene, t: String, x: Float, y: Float, size: Float, col: Int, rot180: Boolean = false) { if (rot180) { s.push(x, y, 180f); s.text(t, x, y, size, col, 1, true); s.pop() } else s.text(t, x, y, size, col, 1, true) }
    fun table(s: Scene, base: Int) { Tex.felt(s, 0f, 0f, W, H, base, 3L); s.rect(0f, 0f, W, H, Fill.Rad(W / 2, H / 2, max(W, H) * 0.75f, intArrayOf(C.alpha(C.BLACK, 0f), C.alpha(C.BLACK, 0.35f)), floatArrayOf(0.5f, 1f))) }
}

// ============================================================ Air hockey
class AirHockeyView(rt: AirHockey, ctx: Ctx) : RtView(rt, ctx) {
    private val fit = Fit(100.0, 160.0)
    private val owner = HashMap<Int, Int>()
    private val g get() = rt as AirHockey
    override fun draw(s: Scene) {
        table(s, C.hex(0x1F2A3A)); fit.layout(W, H, 0, 0.9f); val f = fit; val gm = g
        val x0 = f.x(0.0, 0.0); val y0 = f.y(0.0, 0.0); val fw = f.r(100.0); val fh = f.r(160.0)
        s.softShadowRect(x0, y0, fw, fh, f.r(6.0), f.r(8.0), 0.5f, f.r(3.0))
        s.rect(x0 - f.r(4.0), y0 - f.r(4.0), fw + f.r(8.0), fh + f.r(8.0), Fill.Lin(x0, y0, x0 + fw, y0 + fh, intArrayOf(C.hex(0xF4F6F8), C.hex(0xB9C2CC))), f.r(8.0))
        s.rect(x0, y0, fw, fh, Fill.Lin(x0, y0, x0, y0 + fh, intArrayOf(C.hex(0xEAF4FB), C.hex(0xD3E6F3))), f.r(5.0))
        s.line(x0, f.y(0.0, 80.0), x0 + fw, f.y(0.0, 80.0), C.alpha(C.hex(0xD32F2F), 0.7f), 3f); s.circle(f.x(50.0, 80.0), f.y(50.0, 80.0), f.r(14.0), null, C.alpha(C.hex(0xD32F2F), 0.7f), 3f)
        for (side in 0..1) { val gy = if (side == 0) 160.0 else 0.0; val cx = f.x(50.0, gy); val cy = f.y(50.0, gy); s.circle(cx, cy, f.r(22.0), null, C.alpha(C.hex(0x1565C0), 0.6f), 3f)
            val a = f.x(30.0, gy); val b = f.x(70.0, gy); s.rect(a, if (side == 0) cy else cy - f.r(5.0), b - a, f.r(5.0), C.hex(0x263238), 3f) }
        val w = gm.world
        val p = gm.puck; val px = f.x(p.x, p.y); val py = f.y(p.x, p.y); val pr = f.r(AirHockey.PR)
        s.softShadowOval(px + 2f, py + 4f, pr, pr, 3f, 0.4f)
        s.circle(px, py, pr, Fill.Rad(px - pr * 0.3f, py - pr * 0.3f, pr * 1.6f, intArrayOf(C.hex(0x546E7A), C.hex(0x212B30)), floatArrayOf(0f, 1f)), if (gm.hitFlash > 0) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.4f), 2f)
        for (i in 0..1) { val m = gm.mallet[i]; val mx = f.x(m.x, m.y); val my = f.y(m.x, m.y); val r = f.r(AirHockey.MR); val col = if (i == 0) Pal.TEAL else Pal.TERRA
            s.softShadowOval(mx + 3f, my + 6f, r, r, 5f, 0.4f); s.circle(mx, my, r, Fill.Rad(mx - r * 0.3f, my - r * 0.3f, r * 1.7f, intArrayOf(C.light(col, 0.4f), col, C.dark(col, 0.4f)), floatArrayOf(0f, 0.5f, 1f)), C.alpha(C.BLACK, 0.4f), 1.5f)
            s.circle(mx, my, r * 0.45f, Fill.Rad(mx - r * 0.1f, my - r * 0.1f, r * 0.6f, intArrayOf(C.light(col, 0.5f), C.dark(col, 0.2f))), C.alpha(C.BLACK, 0.3f), 1f) }
        text(s, "${gm.score[1]}", W * 0.88f, H * 0.12f, H * 0.07f, C.alpha(Pal.TERRA, 0.55f), ctx.mode == 1)
        text(s, "${gm.score[0]}", W * 0.88f, H * 0.93f, H * 0.07f, C.alpha(Pal.TEAL, 0.55f))
        val t = max(0.0, gm.timeLimit - gm.time).toInt(); text(s, "${t / 60}:${"%02d".format(t % 60)}", W * 0.12f, H * 0.5f, H * 0.025f, C.alpha(C.WHITE, 0.7f))
    }
    private fun setTarget(p: Int, x: Float, y: Float) { val wx = fit.wx(x, y).coerceIn(AirHockey.MR, 100.0 - AirHockey.MR); var wy = fit.wy(x, y); wy = if (p == 0) wy.coerceIn(80.0 + AirHockey.MR, 160.0 - AirHockey.MR) else wy.coerceIn(AirHockey.MR, 80.0 - AirHockey.MR); (rt as AirHockey).setTarget(p, wx, wy) }
    override fun pointerDown(id: Int, x: Float, y: Float) { val p = playerAt(y); owner[id] = p; setTarget(p, x, y) }
    override fun pointerMove(id: Int, x: Float, y: Float) { val p = owner[id] ?: return; setTarget(p, x, y) }
    override fun pointerUp(id: Int) { owner.remove(id) }
}

// ============================================================ Ping-pong
class PingPongView(rt: PingPong, ctx: Ctx) : RtView(rt, ctx) {
    private val fit = Fit(130.0, 300.0)
    private val owner = HashMap<Int, Int>()
    private val g get() = rt as PingPong
    private fun fx(x: Double, y: Double) = fit.x(x + 15.0, y + 50.0); private fun fy(x: Double, y: Double) = fit.y(x + 15.0, y + 50.0)
    override fun draw(s: Scene) {
        table(s, C.hex(0x2B3A33)); fit.layout(W, H, 0, 0.97f); val f = fit; val gm = g
        val x0 = fx(0.0, 0.0); val y0 = fy(0.0, 0.0); val tw = f.r(100.0); val th = f.r(200.0)
        s.softShadowRect(x0, y0, tw, th, f.r(3.0), f.r(8.0), 0.5f, f.r(4.0))
        s.rect(x0, y0, tw, th, Fill.Lin(x0, y0, x0, y0 + th, intArrayOf(C.hex(0x1E5FA8), C.hex(0x174A85))), f.r(2.0), C.alpha(C.WHITE, 0.9f), f.r(1.2))
        s.line(x0 + tw / 2, y0, x0 + tw / 2, y0 + th, C.alpha(C.WHITE, 0.5f), 2f)
        // fileu
        val ny = fy(0.0, 100.0); s.rect(x0 - f.r(4.0), ny - f.r(3.0), tw + f.r(8.0), f.r(6.0), C.alpha(C.BLACK, 0.35f), 2f); s.rect(x0 - f.r(2.0), ny - f.r(3.5), tw + f.r(4.0), f.r(4.0), C.alpha(C.WHITE, 0.85f), 2f)
        // palete
        for (p in 0..1) { val x = fx(gm.px[p], gm.py[p]); val y = fy(gm.px[p], gm.py[p]); val r = f.r(PingPong.PRAD); val col = if (p == 0) Pal.TEAL else Pal.TERRA
            s.softShadowOval(x + 3f, y + 6f, r, r, 4f, 0.3f); s.circle(x, y, r, Fill.Rad(x - r * 0.3f, y - r * 0.3f, r * 1.6f, intArrayOf(C.light(col, 0.3f), col, C.dark(col, 0.4f)), floatArrayOf(0f, 0.5f, 1f)), C.alpha(C.BLACK, 0.4f), 1.5f) }
        // minge: umbra pe masă + minge ridicată
        val sx = fx(gm.bx, gm.by); val sy = fy(gm.bx, gm.by); val r = f.r(PingPong.BR) * (1f + gm.bz.toFloat() * 0.01f); val lift = f.r(gm.bz) * 0.55f
        s.circle(sx, sy, f.r(PingPong.BR), C.alpha(C.BLACK, 0.3f)); s.circle(sx, sy - lift, r, Fill.Rad(sx - r * 0.3f, sy - lift - r * 0.3f, r * 1.6f, intArrayOf(C.WHITE, C.hex(0xFFE0B2), C.hex(0xFF9800)), floatArrayOf(0f, 0.5f, 1f)))
        text(s, "${gm.score[1]}", W * 0.9f, H * 0.1f, H * 0.06f, C.alpha(Pal.TERRA, 0.6f), ctx.mode == 1); text(s, "${gm.score[0]}", W * 0.9f, H * 0.95f, H * 0.06f, C.alpha(Pal.TEAL, 0.6f))
        if (gm.phase == 0) text(s, "Pregătește-te…", W / 2, H * 0.5f, H * 0.03f, C.alpha(C.WHITE, 0.75f))
    }
    private fun setTarget(p: Int, x: Float, y: Float) { (rt as PingPong).setTarget(p, fit.wx(x, y) - 15.0, fit.wy(x, y) - 50.0) }
    override fun pointerDown(id: Int, x: Float, y: Float) { val p = playerAt(y); owner[id] = p; setTarget(p, x, y) }
    override fun pointerMove(id: Int, x: Float, y: Float) { val p = owner[id] ?: return; setTarget(p, x, y) }
    override fun pointerUp(id: Int) { owner.remove(id) }
}

// ============================================================ Trage de frânghie
class TugView(rt: TugOfWar, ctx: Ctx) : RtView(rt, ctx) {
    private val g get() = rt as TugOfWar
    override fun draw(s: Scene) {
        val gm = g
        s.rect(0f, 0f, W, H / 2, Fill.Lin(0f, 0f, 0f, H / 2, intArrayOf(C.hex(0xE98A68), C.hex(0xF2B49C)))); s.rect(0f, H / 2, W, H / 2, Fill.Lin(0f, H / 2, 0f, H, intArrayOf(C.hex(0x6FB3AE), C.hex(0x4E9A94))))
        val cx = W / 2; val top = H * 0.08f; val bot = H * 0.92f
        s.line(cx, top, cx, bot, C.alpha(C.BLACK, 0.25f), 2f); s.line(cx - W * 0.2f, H / 2, cx + W * 0.2f, H / 2, C.alpha(C.WHITE, 0.8f), 3f)
        val my = (H / 2 - gm.pos * (H * 0.4)).toFloat()
        val seg = 14; for (i in 0 until seg) { val y1 = top + (bot - top) * i / seg; s.line(cx + (if (i % 2 == 0) -4f else 4f), y1, cx + (if (i % 2 == 0) 4f else -4f), y1 + (bot - top) / seg, C.hex(0xC9A25E), 9f) }
        s.circle(cx, my, W * 0.06f, Fill.Rad(cx - 6f, my - 6f, W * 0.09f, intArrayOf(C.hex(0xFFE082), C.hex(0xE53935)))); s.circle(cx, my, W * 0.06f, null, C.WHITE, 3f)
        text(s, "${gm.taps[1]} apăsări", W / 2, H * 0.04f, H * 0.026f, C.alpha(C.WHITE, 0.9f), ctx.mode == 1); text(s, "${gm.taps[0]} apăsări", W / 2, H * 0.97f, H * 0.026f, C.alpha(C.WHITE, 0.9f))
        text(s, "TRAGE!", W / 2, H * 0.3f, H * 0.06f, C.alpha(C.WHITE, 0.55f), ctx.mode == 1); text(s, "TRAGE!", W / 2, H * 0.72f, H * 0.06f, C.alpha(C.WHITE, 0.55f))
    }
    override fun pointerDown(id: Int, x: Float, y: Float) { g.tap(playerAt(y)) }
}

// ============================================================ Duel de reflexe
class ReflexView(rt: ReflexDuel, ctx: Ctx) : RtView(rt, ctx) {
    private val g get() = rt as ReflexDuel
    override fun draw(s: Scene) {
        val gm = g
        val col = when (gm.phase) { 0 -> C.hex(0xC0392B); 1 -> C.hex(0x2ECC71); else -> C.hex(0x34495E) }
        s.rect(0f, 0f, W, H, col)
        val msg = when (gm.phase) { 0 -> "Așteaptă…"; 1 -> "ATINGE!"; else -> if (gm.falseStart) "Start greșit!" else "Rundă câștigată" }
        text(s, msg, W / 2, H * 0.27f, H * 0.06f, C.WHITE, ctx.mode == 1); if (ctx.mode != 1) text(s, msg, W / 2, H * 0.5f, H * 0.06f, C.WHITE) else text(s, msg, W / 2, H * 0.73f, H * 0.06f, C.WHITE)
        s.line(0f, H / 2, W, H / 2, C.alpha(C.WHITE, 0.4f), 3f)
        text(s, "${gm.wins[1]}", W * 0.12f, H * 0.12f, H * 0.07f, C.alpha(C.WHITE, 0.8f), ctx.mode == 1); text(s, "${gm.wins[0]}", W * 0.12f, H * 0.93f, H * 0.07f, C.alpha(C.WHITE, 0.8f))
        if (gm.phase == 2) for (p in 0..1) if (gm.reaction[p] >= 0) text(s, "${(gm.reaction[p] * 1000).toInt()} ms", W / 2, if (p == 0) H * 0.86f else H * 0.14f, H * 0.035f, C.WHITE, p == 1 && ctx.mode == 1)
    }
    override fun pointerDown(id: Int, x: Float, y: Float) { g.tap(playerAt(y)) }
}

// ============================================================ Curse de apăsări
class RaceView(rt: TapRace, ctx: Ctx) : RtView(rt, ctx) {
    private val g get() = rt as TapRace
    override fun draw(s: Scene) {
        val gm = g
        s.rect(0f, 0f, W, H / 2, C.hex(0xF0D7C8)); s.rect(0f, H / 2, W, H / 2, C.hex(0xCFE5DF))
        for (p in 0..1) { val up = p == 1; val y = if (up) H * 0.26f else H * 0.74f; val x0 = W * 0.08f; val len = W * 0.84f; val pr = (gm.progress[p] / gm.length).coerceIn(0.0, 1.0).toFloat()
            val px = if (up) x0 + len * (1 - pr) else x0 + len * pr
            s.rect(x0, y - H * 0.025f, len, H * 0.05f, C.alpha(C.BLACK, 0.12f), H * 0.025f); s.rect(if (up) px else x0, y - H * 0.025f, if (up) x0 + len - px else px - x0, H * 0.05f, if (p == 0) Pal.TEAL else Pal.TERRA, H * 0.025f)
            s.circle(px, y, H * 0.035f, Fill.Rad(px - 3f, y - 3f, H * 0.05f, intArrayOf(C.WHITE, if (p == 0) Pal.TEAL else Pal.TERRA)))
            val hx = W * 0.5f; val hy = y + (if (up) H * 0.08f else -H * 0.08f); s.rect(hx - W * 0.2f, hy - H * 0.01f, W * 0.4f, H * 0.02f, C.alpha(C.BLACK, 0.15f), 8f); s.rect(hx - W * 0.2f, hy - H * 0.01f, W * 0.4f * gm.heat[p].coerceIn(0.0, 1.0).toFloat(), H * 0.02f, if (gm.heat[p] < 0.6) C.hex(0x66BB6A) else if (gm.heat[p] < 0.9) C.hex(0xFFA726) else C.hex(0xE53935), 8f)
            text(s, if (gm.stall[p] > 0) "Supraîncălzit!" else "ATINGE REPEDE", W / 2, if (up) H * 0.4f else H * 0.6f, H * 0.03f, C.alpha(C.BLACK, 0.55f), up && ctx.mode == 1) }
        s.line(0f, H / 2, W, H / 2, C.alpha(C.BLACK, 0.4f), 3f)
    }
    override fun pointerDown(id: Int, x: Float, y: Float) { g.tap(playerAt(y)) }
}
