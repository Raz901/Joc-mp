package ro.stanescus.duogames

import kotlin.math.*

/** Transformare lume → ecran, cu rotire opțională de 90° (rot: 0 nimic, 1 orar, -1 antiorar). */
class Fit(val ww: Double, val wh: Double) {
    var rot = 0; var s = 1f; var ox = 0f; var oy = 0f
    fun layout(W: Float, H: Float, rot0: Int, margin: Float = 0.96f) {
        rot = rot0
        val a = if (rot == 0) ww else wh; val b = if (rot == 0) wh else ww
        s = min(W * margin / a, H * margin / b).toFloat()
        ox = (W - (a * s).toFloat()) / 2; oy = (H - (b * s).toFloat()) / 2
    }
    fun x(wx: Double, wy: Double): Float = when (rot) { 0 -> ox + (wx * s).toFloat(); 1 -> ox + ((wh - wy) * s).toFloat(); else -> ox + (wy * s).toFloat() }
    fun y(wx: Double, wy: Double): Float = when (rot) { 0 -> oy + (wy * s).toFloat(); 1 -> oy + (wx * s).toFloat(); else -> oy + ((ww - wx) * s).toFloat() }
    fun wx(px: Float, py: Float): Double = when (rot) { 0 -> ((px - ox) / s).toDouble(); 1 -> ((py - oy) / s).toDouble(); else -> ww - (py - oy) / s }
    fun wy(px: Float, py: Float): Double = when (rot) { 0 -> ((py - oy) / s).toDouble(); 1 -> wh - (px - ox) / s; else -> ((px - ox) / s).toDouble() }
    fun r(v: Double) = (v * s).toFloat()
}

/** Bază pentru jocurile cu fizică: înregistrează cadre ale simulării și le redă. */
abstract class PhysView(ctx: Ctx) : GameView(ctx) {
    abstract val world: World
    private var hooked: World? = null
    private val frames = ArrayList<FloatArray>()
    private var tick = 0
    private var playStart = -1f
    private var cur: FloatArray? = null
    override val busy: Boolean get() = frames.isNotEmpty()
    override val dragOnly get() = true
    protected fun ensureHook() {
        val w = world
        if (hooked !== w) { hooked?.frameHook = null; hooked = w; w.frameHook = { tick++; if (tick % 4 == 0 && frames.size < 700) { val b = w.bodies; val f = FloatArray(b.size * 3); for (i in b.indices) { f[i * 3] = b[i].x.toFloat(); f[i * 3 + 1] = b[i].y.toFloat(); f[i * 3 + 2] = if (b[i].on) 1f else 0f }; frames.add(f) } } }
    }
    /** Alege cadrul curent al animației (sau null = starea reală). */
    protected fun advance() {
        ensureHook()
        cur = null
        if (frames.isEmpty()) { playStart = -1f; return }
        if (playStart < 0) playStart = ctx.tms
        val i = ((ctx.tms - playStart) * 30f).toInt()
        if (i >= frames.size) { frames.clear(); playStart = -1f; tick = 0 } else cur = frames[i]
    }
    protected fun bx(i: Int, b: Body) = cur?.let { if (i * 3 < it.size) it[i * 3].toDouble() else b.x } ?: b.x
    protected fun by(i: Int, b: Body) = cur?.let { if (i * 3 < it.size) it[i * 3 + 1].toDouble() else b.y } ?: b.y
    protected fun bon(i: Int, b: Body) = cur?.let { if (i * 3 < it.size) it[i * 3 + 2] > 0.5f else b.on } ?: b.on
    override fun reset() { frames.clear(); playStart = -1f; tick = 0 }
    override fun tap(x: Float, y: Float) { if (busy) return; down(x, y); up(x, y) }
}

// ============================================================ Biliard
class BilliardsView(ctx: Ctx) : PhysView(ctx) {
    private val fit = Fit(200.0, 100.0)
    override val world get() = (g as Billiards).world
    private var d0: FloatArray? = null; private var d1: FloatArray? = null
    private val cols = intArrayOf(C.hex(0xF2F2EA), C.hex(0xF2C230), C.hex(0x2A5DB0), C.hex(0xD6342B), C.hex(0x6B2F8F), C.hex(0xEE7B22), C.hex(0x2E8B57), C.hex(0x7A1F26), C.hex(0x151515))
    private fun colOf(i: Int) = if (i == 0) cols[0] else if (i == 8) cols[8] else cols[if (i < 8) i else i - 8]
    private fun aim(): Triple<Double, Double, Int>? { // dx, dy, putere
        val a = d0 ?: return null; val b = d1 ?: return null
        val vx = fit.wx(a[0], a[1]) - fit.wx(b[0], b[1]); val vy = fit.wy(a[0], a[1]) - fit.wy(b[0], b[1]); val l = hypot(vx, vy); if (l < 3.0) return null
        return Triple(vx / l, vy / l, ((l - 3.0) / 37.0 * 15.0).roundToInt().coerceIn(0, 15))
    }
    override fun draw(s: Scene) {
        advance(); val gm = g as Billiards
        table(s, 2)
        fit.layout(W, H, if (W < H) 1 else 0, 0.95f)
        val f = fit; val m = 5.5
        val x0 = f.x(-m, -m); val y0 = f.y(-m, -m); val x1 = f.x(200 + m, 100 + m); val y1 = f.y(200 + m, 100 + m)
        val rx = min(x0, x1); val ry = min(y0, y1); val rw = abs(x1 - x0); val rh = abs(y1 - y0)
        s.softShadowRect(rx, ry, rw, rh, f.r(4.0), f.r(6.0), 0.5f, f.r(2.0))
        Tex.wood(s, rx, ry, rw, rh, C.hex(0x5A3320), 101L, W < H, f.r(4.0), 34)
        val fx0 = min(f.x(0.0, 0.0), f.x(200.0, 100.0)); val fy0 = min(f.y(0.0, 0.0), f.y(200.0, 100.0)); val fw = abs(f.x(200.0, 100.0) - f.x(0.0, 0.0)); val fh = abs(f.y(200.0, 100.0) - f.y(0.0, 0.0))
        Tex.felt(s, fx0, fy0, fw, fh, C.hex(0x1D7A4D), 13L)
        s.rect(fx0, fy0, fw, fh, null, 0f, C.alpha(C.BLACK, 0.45f), 3f)
        // linia de start și punctul
        s.line(f.x(50.0, 0.0), f.y(50.0, 0.0), f.x(50.0, 100.0), f.y(50.0, 100.0), C.alpha(C.WHITE, 0.18f), 1.5f)
        for (p in Billiards.POCKETS) { s.circle(f.x(p[0], p[1]), f.y(p[0], p[1]), f.r(5.0), Fill.Rad(f.x(p[0], p[1]), f.y(p[0], p[1]), f.r(5.0), intArrayOf(C.hex(0x000000), C.hex(0x151515)))) }
        val b = world.bodies
        for (i in b.indices) { if (!bon(i, b[i])) continue; val bd = b[i]; val cx = f.x(bx(i, bd), by(i, bd)); val cy = f.y(bx(i, bd), by(i, bd)); val r = f.r(Billiards.R)
            s.softShadowOval(cx + r * 0.1f, cy + r * 0.2f, r, r * 0.85f, r * 0.2f, 0.4f)
            Piece.ball(s, cx, cy, r, colOf(i), i in 9..15, if (i == 0) -1 else i, bd.ang.toFloat()) }
        // aim
        val cue = b[0]
        val ap = if (!gm.inHand && !busy) aim() else null
        if (ap != null && cue.on) { val (dx, dy, pw) = ap
            var tmax = 300.0; var ghost: DoubleArray? = null; var hitId = -1
            for (i in 1..15) { val o = b[i]; if (!o.on) continue; val ox = o.x - cue.x; val oy = o.y - cue.y; val pr = ox * dx + oy * dy; if (pr <= 0) continue; val perp2 = ox * ox + oy * oy - pr * pr; val rr = 2 * Billiards.R
                if (perp2 < rr * rr) { val t = pr - sqrt(rr * rr - perp2); if (t < tmax) { tmax = t; hitId = i; ghost = doubleArrayOf(cue.x + dx * t, cue.y + dy * t) } } }
            val tw = (if (dx > 0) (200 - Billiards.R - cue.x) / dx else if (dx < 0) (Billiards.R - cue.x) / dx else 1e9).let { it }; val th = (if (dy > 0) (100 - Billiards.R - cue.y) / dy else if (dy < 0) (Billiards.R - cue.y) / dy else 1e9)
            tmax = min(tmax, min(tw, th))
            val ex = cue.x + dx * tmax; val ey = cue.y + dy * tmax
            s.line(f.x(cue.x, cue.y), f.y(cue.x, cue.y), f.x(ex, ey), f.y(ex, ey), C.alpha(C.WHITE, 0.55f), 2f)
            s.circle(f.x(ex, ey), f.y(ex, ey), f.r(Billiards.R), null, C.alpha(C.WHITE, 0.7f), 1.5f)
            if (hitId > 0) { val o = b[hitId]; val nx = o.x - ex; val ny = o.y - ey; val l = hypot(nx, ny); s.line(f.x(o.x, o.y), f.y(o.x, o.y), f.x(o.x + nx / l * 14, o.y + ny / l * 14), f.y(o.x + nx / l * 14, o.y + ny / l * 14), C.alpha(C.hex(0xFFD54F), 0.6f), 2f) }
            // tacul
            val back = 6.0 + pw * 1.6
            val sx = cue.x - dx * back; val sy = cue.y - dy * back; val ex2 = cue.x - dx * (back + 90); val ey2 = cue.y - dy * (back + 90)
            s.line(f.x(sx, sy), f.y(sx, sy), f.x(ex2, ey2), f.y(ex2, ey2), C.hex(0xD9B073), f.r(1.5)); s.line(f.x(sx, sy), f.y(sx, sy), f.x(sx - dx * 3, sy - dy * 3), f.y(sx - dx * 3, sy - dy * 3), C.hex(0x4DB6E0), f.r(1.55))
            val pw01 = pw / 15f; s.rect(W * 0.1f, H * 0.95f, W * 0.8f, H * 0.012f, C.alpha(C.WHITE, 0.2f), 6f); s.rect(W * 0.1f, H * 0.95f, W * 0.8f * pw01, H * 0.012f, if (pw01 < 0.6f) C.hex(0x9CCC65) else C.hex(0xEF5350), 6f) }
        // bilă în mână: puncte de plasare
        if (gm.inHand && !busy) { for (m in ctx.legal) { val (px, py) = gm.placement(m); s.circle(f.x(px, py), f.y(px, py), f.r(0.7), C.alpha(C.WHITE, 0.25f)) }; s.text("Plasează bila albă", W / 2, H * 0.06f, H * 0.03f, C.alpha(C.WHITE, 0.85f), 1, true) }
        // grupe
        val gy = H * 0.03f; val tg = arrayOf("pline", "ștr."); 
        val p0 = if (gm.grp[0] >= 0) tg[gm.grp[0]] else "?"; val p1 = if (gm.grp[1] >= 0) tg[gm.grp[1]] else "?"
        s.text("${ctx.names[0]} ($p0)", W * 0.25f, gy, H * 0.024f, if (gm.turn == 0) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f), 1, true); s.text("${ctx.names[1]} ($p1)", W * 0.75f, gy, H * 0.024f, if (gm.turn == 1) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f), 1, true)
        if (gm.foul && gm.lastFoulReason.isNotEmpty()) s.text("Fault: ${gm.lastFoulReason}", W / 2, H * 0.92f, H * 0.024f, C.hex(0xEF9A9A), 1, true)
    }
    override fun down(x: Float, y: Float) { if (busy) return; val gm = g as Billiards
        if (gm.inHand) { var best = -1; var bd = 1e9; val wx = fit.wx(x, y); val wy = fit.wy(x, y); for (m in ctx.legal) { val (px, py) = gm.placement(m); val d = hypot(px - wx, py - wy); if (d < bd) { bd = d; best = m } }; if (best >= 0 && bd < 14.0) ctx.tryMove(best); return }
        d0 = floatArrayOf(x, y); d1 = null }
    override fun drag(x: Float, y: Float) { if (d0 != null) d1 = floatArrayOf(x, y) }
    override fun up(x: Float, y: Float) { if (busy) return; if (d0 != null) { d1 = floatArrayOf(x, y); val a = aim(); d0 = null; d1 = null
        if (a != null) { var ang = atan2(a.second, a.first) * 180.0 / PI * 2.0; var ai = ang.roundToInt() % 720; if (ai < 0) ai += 720; ctx.tryMove(ai * 16 + a.third) } } }
}

// ============================================================ Minigolf
class GolfView(ctx: Ctx) : PhysView(ctx) {
    private val fit = Fit(100.0, 160.0)
    override val world get() = (g as MiniGolf).world
    private var d0: FloatArray? = null; private var d1: FloatArray? = null
    private var cacheHole = -1; private var runs = ArrayList<FloatArray>()
    private fun buildFairway(h: GolfHole) {
        cacheHole = (g as MiniGolf).hole; runs.clear()
        val cs = 2.0; val nx = 50; val ny = 80; val wall = BooleanArray(nx * ny)
        for (sg in h.walls) { val l = hypot(sg.x2 - sg.x1, sg.y2 - sg.y1); val n = max(1, (l / 0.5).toInt()); for (i in 0..n) { val t = i / n.toDouble(); val x = sg.x1 + (sg.x2 - sg.x1) * t; val y = sg.y1 + (sg.y2 - sg.y1) * t; val cx = (x / cs).toInt(); val cy = (y / cs).toInt(); if (cx in 0 until nx && cy in 0 until ny) wall[cy * nx + cx] = true } }
        val seen = BooleanArray(nx * ny); val st = ArrayList<Int>(); val sx = (h.tee[0] / cs).toInt(); val sy = (h.tee[1] / cs).toInt(); st.add(sy * nx + sx); seen[sy * nx + sx] = true
        while (st.isNotEmpty()) { val c = st.removeAt(st.size - 1); val cx = c % nx; val cy = c / nx
            for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) { val a = cx + dx; val b = cy + dy; if (a !in 0 until nx || b !in 0 until ny) continue; val k = b * nx + a; if (seen[k] || wall[k]) continue; seen[k] = true; st.add(k) } }
        for (cy in 0 until ny) { var cx = 0; while (cx < nx) { if (seen[cy * nx + cx]) { var e = cx; while (e < nx && seen[cy * nx + e]) e++; runs.add(floatArrayOf((cx * cs).toFloat(), (cy * cs).toFloat(), ((e - cx) * cs).toFloat(), cs.toFloat())); cx = e } else cx++ } }
    }
    private fun aim(): Pair<Int, Int>? {
        val a = d0 ?: return null; val b = d1 ?: return null
        val vx = fit.wx(a[0], a[1]) - fit.wx(b[0], b[1]); val vy = fit.wy(a[0], a[1]) - fit.wy(b[0], b[1]); val l = hypot(vx, vy); if (l < 2.5) return null
        var ang = (atan2(vy, vx) * 180 / PI).roundToInt() % 360; if (ang < 0) ang += 360
        return ang to ((l - 2.5) / 27.5 * 19).roundToInt().coerceIn(0, 19)
    }
    override fun draw(s: Scene) {
        advance(); val gm = g as MiniGolf; val h = gm.cur
        table(s, 1); fit.layout(W, H * 0.92f, 0, 0.96f); val f = fit
        if (cacheHole != gm.hole) buildFairway(h)
        val rx = f.x(0.0, 0.0); val ry = f.y(0.0, 0.0)
        s.rect(rx, ry, f.r(100.0), f.r(160.0), Fill.Solid(C.hex(0x2F5A33)), f.r(3.0))
        for (r in runs) s.rect(f.x(r[0].toDouble(), r[1].toDouble()) - 0.5f, f.y(r[0].toDouble(), r[1].toDouble()) - 0.5f, f.r(r[2].toDouble()) + 1f, f.r(r[3].toDouble()) + 1f, C.hex(0x5FAE56))
        for (z in h.sand) s.rect(f.x(z[0], z[1]), f.y(z[0], z[1]), f.r(z[2] - z[0]), f.r(z[3] - z[1]), C.hex(0xE3C98B), 6f, C.alpha(C.BLACK, 0.2f), 1f)
        for (sg in h.walls) { s.line(f.x(sg.x1, sg.y1), f.y(sg.x1, sg.y1), f.x(sg.x2, sg.y2), f.y(sg.x2, sg.y2), C.hex(0x6B4429), f.r(1.8)); s.line(f.x(sg.x1, sg.y1), f.y(sg.x1, sg.y1) - 1.5f, f.x(sg.x2, sg.y2), f.y(sg.x2, sg.y2) - 1.5f, C.alpha(C.hex(0xC49A66), 0.8f), f.r(0.6)) }
        val b = world.bodies
        for (i in b.indices) { if (i < 2 || !b[i].fixed) continue; val cx = f.x(b[i].x, b[i].y); val cy = f.y(b[i].x, b[i].y); val r = f.r(b[i].r); s.softShadowOval(cx + 2f, cy + 3f, r, r, 3f, 0.35f); s.circle(cx, cy, r, Fill.Rad(cx - r * 0.3f, cy - r * 0.3f, r * 1.4f, intArrayOf(C.hex(0xFFB74D), C.hex(0xE65100), C.hex(0x7A2F00)), floatArrayOf(0f, 0.5f, 1f))) }
        val cup = h.cup; s.circle(f.x(cup[0], cup[1]), f.y(cup[0], cup[1]), f.r(MiniGolf.CUP * 0.75), C.hex(0x0D0D0D)); val fx = f.x(cup[0], cup[1]); val fy = f.y(cup[0], cup[1])
        s.line(fx, fy, fx, fy - f.r(14.0), C.hex(0xEEEEEE), 2f); s.poly(floatArrayOf(fx, fy - f.r(14.0), fx + f.r(7.0), fy - f.r(11.5), fx, fy - f.r(9.0)), Fill.Solid(C.hex(0xE53935)))
        s.circle(f.x(h.tee[0], h.tee[1]), f.y(h.tee[0], h.tee[1]), f.r(2.2), C.alpha(C.WHITE, 0.25f))
        for (p in 0..1) { if (gm.holed[p] && !busy) continue; val bd = gm.ball[p]; val cx = f.x(bx(p, bd), by(p, bd)); val cy = f.y(bx(p, bd), by(p, bd)); val r = f.r(MiniGolf.R); s.softShadowOval(cx + 1f, cy + 2f, r, r, 2f, 0.4f); Piece.ball(s, cx, cy, r, if (p == 0) Pal.TEAL else Pal.TERRA) }
        val ap = if (!busy) aim() else null; val tb = gm.ball[gm.turn]
        if (ap != null) { val a = ap.first * PI / 180; val pw = ap.second; val len = 10.0 + pw * 2.0; s.line(f.x(tb.x, tb.y), f.y(tb.x, tb.y), f.x(tb.x + cos(a) * len, tb.y + sin(a) * len), f.y(tb.x + cos(a) * len, tb.y + sin(a) * len), C.alpha(C.WHITE, 0.85f), 3f)
            s.rect(W * 0.1f, H * 0.955f, W * 0.8f, H * 0.012f, C.alpha(C.WHITE, 0.2f), 6f); s.rect(W * 0.1f, H * 0.955f, W * 0.8f * pw / 19f, H * 0.012f, if (pw < 12) C.hex(0x9CCC65) else C.hex(0xEF5350), 6f) }
        s.text("Groapa ${gm.hole + 1}/${gm.holesCount} • par ${h.par}", W / 2, H * 0.96f - (if (ap != null) H * 0.03f else 0f), H * 0.024f, C.alpha(C.WHITE, 0.85f), 1, true)
        s.text("${ctx.names[0]}: ${gm.strokes[0][gm.hole]} (tot ${gm.total(0)})", W * 0.27f, H * 0.02f, H * 0.022f, if (gm.turn == 0) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f), 1, true); s.text("${ctx.names[1]}: ${gm.strokes[1][gm.hole]} (tot ${gm.total(1)})", W * 0.73f, H * 0.02f, H * 0.022f, if (gm.turn == 1) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f), 1, true)
    }
    override fun down(x: Float, y: Float) { if (!busy) { d0 = floatArrayOf(x, y); d1 = null } }
    override fun drag(x: Float, y: Float) { if (d0 != null) d1 = floatArrayOf(x, y) }
    override fun up(x: Float, y: Float) { if (busy) return; if (d0 != null) { d1 = floatArrayOf(x, y); val a = aim(); d0 = null; d1 = null; if (a != null) ctx.tryMove(a.first * 20 + a.second) } }
}

// ============================================================ Curling
class CurlingView(ctx: Ctx) : PhysView(ctx) {
    private val fit = Fit(36.0, 140.0)
    override val world get() = (g as Curling).world
    private var curl = 0
    private var tgt: FloatArray? = null
    private var sw = floatArrayOf(0f, 0f, 0f, 0f)
    override fun draw(s: Scene) {
        advance(); val gm = g as Curling
        table(s, 1); fit.layout(W, H * 0.86f, 0, 0.98f); val f = fit
        val x0 = f.x(0.0, 0.0); val y0 = f.y(0.0, 0.0)
        Tex.marble(s, x0, y0, f.r(36.0), f.r(140.0), C.hex(0xE4F1F5), 3L)
        s.rect(x0, y0, f.r(36.0), f.r(140.0), null, 0f, C.alpha(C.hex(0x3A5F73), 0.9f), 4f)
        val cx = f.x(18.0, 0.0); val hy = f.y(18.0, Curling.HOUSE_Y)
        val ringCols = intArrayOf(C.hex(0xC62828), C.hex(0xFAFAFA), C.hex(0x1E5FA8), C.hex(0xFAFAFA))
        for (i in 3 downTo 0) s.circle(cx, hy, f.r(Curling.RINGS[i] + (if (i == 3) 0.0 else 0.0)), Fill.Solid(if (i == 3) C.hex(0x1E5FA8) else if (i == 2) C.hex(0xFAFAFA) else if (i == 1) C.hex(0xC62828) else C.hex(0xFAFAFA)), C.alpha(C.BLACK, 0.2f), 1f)
        s.circle(cx, hy, f.r(0.5), C.alpha(C.BLACK, 0.5f))
        s.line(x0, f.y(0.0, Curling.HOG), x0 + f.r(36.0), f.y(0.0, Curling.HOG), C.alpha(C.hex(0xC62828), 0.8f), 3f)
        s.line(x0, hy, x0 + f.r(36.0), hy, C.alpha(C.BLACK, 0.25f), 1.5f); s.line(cx, y0, cx, y0 + f.r(140.0), C.alpha(C.BLACK, 0.25f), 1.5f)
        val b = world.bodies
        for (i in b.indices) { if (!bon(i, b[i])) continue; val bd = b[i]; val px = f.x(bx(i, bd), by(i, bd)); val py = f.y(bx(i, bd), by(i, bd)); val r = f.r(Curling.R); val col = if (gm.owner(i) == 0) Pal.TEAL else Pal.TERRA
            s.softShadowOval(px + 1.5f, py + 3f, r, r, 3f, 0.4f); s.circle(px, py, r, Fill.Rad(px - r * 0.3f, py - r * 0.3f, r * 1.5f, intArrayOf(C.hex(0xD6D6D6), C.hex(0x8A8A8A), C.hex(0x4B4B4B)), floatArrayOf(0f, 0.5f, 1f)))
            s.circle(px, py, r * 0.72f, col); s.circle(px, py, r * 0.72f, null, C.alpha(C.WHITE, 0.4f), 1.2f); s.line(px - r * 0.35f, py, px + r * 0.35f, py, C.alpha(C.WHITE, 0.8f), r * 0.14f) }
        tgt?.let { t -> s.circle(t[0], t[1], 9f, null, C.alpha(C.hex(0xFFD54F), 0.9f), 3f); s.line(cx, y0 + f.r(1.0), t[0], t[1], C.alpha(C.hex(0xFFD54F), 0.6f), 2f) }
        // control curl
        sw = floatArrayOf(W * 0.1f, H * 0.89f, W * 0.8f, H * 0.075f)
        s.rect(sw[0], sw[1], sw[2], sw[3], C.alpha(C.WHITE, 0.15f), sw[3] * 0.4f)
        val hw = sw[2] / 2
        s.rect(sw[0] + (if (curl == 0) 0f else hw), sw[1], hw, sw[3], Pal.SAGE, sw[3] * 0.4f)
        s.text("↶ Curl stânga", sw[0] + hw / 2, sw[1] + sw[3] * 0.64f, sw[3] * 0.4f, C.WHITE, 1, true); s.text("Curl dreapta ↷", sw[0] + hw * 1.5f, sw[1] + sw[3] * 0.64f, sw[3] * 0.4f, C.WHITE, 1, true)
        s.text("${ctx.names[0]} ${gm.score[0]}   —   ${gm.score[1]} ${ctx.names[1]}  •  end ${gm.endNo + 1}/${gm.ends}  •  pietre ${gm.thrown[0] + gm.thrown[1]}/8", W / 2, H * 0.025f, H * 0.022f, C.alpha(C.WHITE, 0.9f), 1, true)
        s.text(ctx.names[gm.turn], W / 2, H * 0.05f, H * 0.026f, if (gm.turn == 0) Pal.SAGE_L else C.hex(0xFFCCBC), 1, true)
    }
    private fun commit(x: Float, y: Float) {
        val t = fit.wx(x, y); val ty = fit.wy(x, y).coerceAtLeast(20.0)
        val i = ((t - 6.0) / 0.6).roundToInt().coerceIn(0, 40); val tx = Curling.targetX(i)
        val dist = hypot(tx - 18.0, ty); val v = sqrt(2.0 * 2.6 * dist); val p = ((v - 21.0) / 0.55).roundToInt().coerceIn(0, 20)
        ctx.tryMove((i * 21 + p) * 2 + curl)
    }
    override fun down(x: Float, y: Float) { if (busy) return; if (inRect(x, y, sw[0], sw[1], sw[2], sw[3])) { curl = if (x < sw[0] + sw[2] / 2) 0 else 1; tgt = null; return }; tgt = floatArrayOf(x, y) }
    override fun drag(x: Float, y: Float) { if (tgt != null) tgt = floatArrayOf(x, y) }
    override fun up(x: Float, y: Float) { if (busy) return; if (tgt != null) { commit(x, y); tgt = null } }
}

// ============================================================ Bowling
class BowlingView(ctx: Ctx) : PhysView(ctx) {
    private val fit = Fit(42.0, 215.0)
    override val world get() = (g as Bowling).world
    private var d0: FloatArray? = null; private var d1: FloatArray? = null
    private fun parse(): IntArray? { // poziție, unghi, putere
        val a = d0 ?: return null; val b = d1 ?: return null
        val sx = fit.wx(a[0], a[1]).coerceIn(6.0, 36.0); val pos = ((sx - 6.0) / 2.0).roundToInt().coerceIn(0, 15)
        val dx = fit.wx(b[0], b[1]) - fit.wx(a[0], a[1]); val dy = fit.wy(b[0], b[1]) - fit.wy(a[0], a[1]); if (dy < 12.0) return null
        val ang = (atan2(dx, dy) * 180 / PI * 0.5).roundToInt().coerceIn(-7, 7) + 7
        val pw = if (dy < 45) 0 else if (dy < 80) 1 else 2
        return intArrayOf(pos, ang, pw)
    }
    override fun draw(s: Scene) {
        advance(); val gm = g as Bowling
        table(s, 0); fit.layout(W, H * 0.84f, 0, 0.98f); val f = fit
        val x0 = f.x(0.0, 0.0); val y0 = f.y(0.0, 0.0)
        Tex.wood(s, x0 - f.r(4.0), y0, f.r(50.0), f.r(215.0), C.hex(0xC8964F), 17L, true, 0f, 40)
        s.rect(x0 - f.r(4.0), y0, f.r(4.0), f.r(215.0), C.hex(0x23201C)); s.rect(x0 + f.r(42.0), y0, f.r(4.0), f.r(215.0), C.hex(0x23201C))
        for (i in 1..6) s.line(x0 + f.r(42.0 * i / 7), y0 + f.r(60.0), x0 + f.r(42.0 * i / 7), y0 + f.r(150.0), C.alpha(C.BLACK, 0.06f), 1f)
        for (k in 0 until 7) s.poly(floatArrayOf(f.x(21.0 + (k - 3) * 5.0, 90.0 - k % 2 * 0.0), f.y(21.0, 100.0 - abs(k - 3) * 2.0), f.x(21.0 + (k - 3) * 5.0 + 1.2, 100.0), f.y(0.0, 106.0 - abs(k - 3) * 2.0), f.x(21.0 + (k - 3) * 5.0 - 1.2, 100.0), f.y(0.0, 106.0 - abs(k - 3) * 2.0)), Fill.Solid(C.alpha(C.BLACK, 0.35f)))
        s.line(x0, f.y(0.0, 8.0), x0 + f.r(42.0), f.y(0.0, 8.0), C.alpha(C.hex(0x23201C), 0.5f), 2f)
        val b = world.bodies
        for (i in b.indices) { if (!bon(i, b[i])) continue; val bd = b[i]; val px = f.x(bx(i, bd), by(i, bd)); val py = f.y(bx(i, bd), by(i, bd)); val r = f.r(bd.r)
            if (i == 0) { s.softShadowOval(px + 2f, py + 3f, r, r, 3f, 0.4f); Piece.ball(s, px, py, r, C.hex(0x1D3C78), false, -1, bd.ang.toFloat()) }
            else { s.softShadowOval(px + 1f, py + 2f, r, r, 2f, 0.35f); s.circle(px, py, r * 1.1f, Fill.Rad(px - r * 0.3f, py - r * 0.3f, r * 2f, intArrayOf(C.WHITE, C.hex(0xE8E2D2), C.hex(0xB0A890)), floatArrayOf(0f, 0.6f, 1f))); s.circle(px, py, r * 0.55f, C.alpha(C.hex(0xC62828), 0.9f)) } }
        // aim
        parse()?.let { p -> val sx = 6.0 + p[0] * 2.0; val a = (p[1] - 7) * PI / 180; val l = 150.0; s.line(f.x(sx, 0.0), f.y(sx, 0.0), f.x(sx + sin(a) * l, cos(a) * l), f.y(sx + sin(a) * l, cos(a) * l), C.alpha(C.WHITE, 0.8f), 3f); s.circle(f.x(sx, 0.0), f.y(sx, 0.0), f.r(Bowling.BR), C.alpha(C.hex(0x1D3C78), 0.7f)) }
        // tabelă
        val ty = H * 0.86f
        for (p in 0..1) { val rs = gm.rolls[p]; s.text("${ctx.names[p]}: ${rs.sum()}  [${rs.takeLast(6).joinToString(" ")}]", W * (0.27f + 0.46f * p), ty + H * 0.03f, H * 0.022f, if (gm.turn == p) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f), 1, true) }
        s.text("Cadrul ${gm.frame + 1}/10 • în picioare ${gm.standing()}", W / 2, ty + H * 0.07f, H * 0.022f, C.alpha(C.WHITE, 0.8f), 1, true)
        s.text("Atinge poziția de pornire și trage spre popice", W / 2, ty + H * 0.105f, H * 0.019f, C.alpha(C.WHITE, 0.6f), 1, false)
    }
    override fun down(x: Float, y: Float) { if (!busy) { d0 = floatArrayOf(x, y); d1 = null } }
    override fun drag(x: Float, y: Float) { if (d0 != null) d1 = floatArrayOf(x, y) }
    override fun up(x: Float, y: Float) { if (busy) return; if (d0 != null) { d1 = floatArrayOf(x, y); val p = parse(); d0 = null; d1 = null; if (p != null) ctx.tryMove((p[0] * 15 + p[1]) * 3 + p[2]) } }
}

// ============================================================ Fotbal cu degetele
class FootballView(ctx: Ctx) : PhysView(ctx) {
    private val fit = Fit(120.0, 80.0)
    override val world get() = (g as FingerFootball).world
    private var sel = -1; private var d1: FloatArray? = null
    private fun aim(): Triple<Int, Int, Int>? {
        val gm = g as FingerFootball; if (sel < 0) return null; val b = d1 ?: return null; val d = gm.discs[gm.turn * 5 + sel]
        val vx = d.x - fit.wx(b[0], b[1]); val vy = d.y - fit.wy(b[0], b[1]); val l = hypot(vx, vy); if (l < 3.0) return null
        var ai = ((atan2(vy, vx) * 180 / PI) / 5.0).roundToInt() % 72; if (ai < 0) ai += 72
        return Triple(sel, ai, ((l - 3.0) / 27.0 * 7).roundToInt().coerceIn(0, 7))
    }
    override fun draw(s: Scene) {
        advance(); val gm = g as FingerFootball
        table(s, 1); fit.layout(W, H * 0.9f, if (W < H) -1 else 0, 0.92f); val f = fit
        val ax = min(f.x(-8.0, 0.0), f.x(128.0, 80.0)); val ay = min(f.y(-8.0, 0.0), f.y(128.0, 80.0)); val aw = abs(f.x(128.0, 80.0) - f.x(-8.0, 0.0)); val ah = abs(f.y(128.0, 80.0) - f.y(-8.0, 0.0))
        val fx = min(f.x(0.0, 0.0), f.x(120.0, 80.0)); val fy = min(f.y(0.0, 0.0), f.y(120.0, 80.0)); val fw = abs(f.x(120.0, 80.0) - f.x(0.0, 0.0)); val fh = abs(f.y(120.0, 80.0) - f.y(0.0, 0.0))
        for (k in 0 until 8) { val c = if (W < H) k else k; if (W >= H) s.rect(fx + fw * k / 8, fy, fw / 8, fh, if (k % 2 == 0) C.hex(0x3E9B4A) else C.hex(0x449F50)) else s.rect(fx, fy + fh * k / 8, fw, fh / 8, if (k % 2 == 0) C.hex(0x3E9B4A) else C.hex(0x449F50)) }
        s.rect(fx, fy, fw, fh, null, 0f, C.alpha(C.WHITE, 0.85f), 3f)
        s.line(f.x(60.0, 0.0), f.y(60.0, 0.0), f.x(60.0, 80.0), f.y(60.0, 80.0), C.alpha(C.WHITE, 0.8f), 2.5f); s.circle(f.x(60.0, 40.0), f.y(60.0, 40.0), f.r(10.0), null, C.alpha(C.WHITE, 0.8f), 2.5f)
        for (side in 0..1) { val gx = if (side == 0) 0.0 else 120.0; val dir = if (side == 0) -1.0 else 1.0
            val p1x = f.x(gx, FingerFootball.GY0); val p1y = f.y(gx, FingerFootball.GY0); val p2x = f.x(gx + dir * 7, FingerFootball.GY1); val p2y = f.y(gx + dir * 7, FingerFootball.GY1)
            s.rect(min(p1x, p2x), min(p1y, p2y), abs(p2x - p1x), abs(p2y - p1y), C.alpha(C.WHITE, 0.25f), 2f, C.alpha(C.WHITE, 0.9f), 2f)
            val bx0 = f.x(gx + dir * 16, FingerFootball.GY0 - 8); val by0 = f.y(gx + dir * 16, FingerFootball.GY0 - 8); val bx1 = f.x(gx, FingerFootball.GY1 + 8); val by1 = f.y(gx, FingerFootball.GY1 + 8); s.rect(min(bx0, bx1), min(by0, by1), abs(bx1 - bx0), abs(by1 - by0), null, 0f, C.alpha(C.WHITE, 0.6f), 2f) }
        val b = world.bodies
        for (i in b.indices) { if (!bon(i, b[i])) continue; val bd = b[i]; val px = f.x(bx(i, bd), by(i, bd)); val py = f.y(bx(i, bd), by(i, bd)); val r = f.r(bd.r)
            if (i == 0) { s.softShadowOval(px + 1f, py + 2f, r, r, 2f, 0.4f); Piece.ball(s, px, py, r, C.hex(0xF8F8F2), false, -1, bd.ang.toFloat()) }
            else { val pl = (i - 1) / 5; val col = if (pl == 0) Pal.TEAL else Pal.TERRA; val mine = pl == gm.turn && !busy; s.softShadowOval(px + 1.5f, py + 3f, r, r, 3f, 0.4f)
                s.circle(px, py, r, Fill.Rad(px - r * 0.3f, py - r * 0.3f, r * 1.6f, intArrayOf(C.light(col, 0.35f), col, C.dark(col, 0.35f)), floatArrayOf(0f, 0.5f, 1f)), if (mine && (i - 1) % 5 == sel) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.7f), if (mine && (i - 1) % 5 == sel) 4f else 1.5f)
                s.circle(px, py, r * 0.55f, null, C.alpha(C.WHITE, 0.6f), 1.5f) } }
        aim()?.let { a -> val d = gm.discs[gm.turn * 5 + a.first]; val ang = a.second * 5.0 * PI / 180; val len = 8.0 + a.third * 3.0; s.line(f.x(d.x, d.y), f.y(d.x, d.y), f.x(d.x + cos(ang) * len, d.y + sin(ang) * len), f.y(d.x + cos(ang) * len, d.y + sin(ang) * len), C.alpha(C.WHITE, 0.9f), 3f) }
        s.text("${ctx.names[0]} ${gm.goals[0]} : ${gm.goals[1]} ${ctx.names[1]}", W / 2, H * 0.035f, H * 0.03f, C.WHITE, 1, true)
        s.text("Rândul: ${ctx.names[gm.turn]} • lovituri ${gm.shots[gm.turn]}/${gm.maxShots}", W / 2, H * 0.96f, H * 0.022f, C.alpha(C.WHITE, 0.85f), 1, true)
    }
    override fun down(x: Float, y: Float) { if (busy) return; val gm = g as FingerFootball; var best = -1; var bd = 1e9
        val wx = fit.wx(x, y); val wy = fit.wy(x, y); for (i in 0..4) { val d = gm.discs[gm.turn * 5 + i]; val dd = hypot(d.x - wx, d.y - wy); if (dd < bd) { bd = dd; best = i } }
        sel = if (bd < 12.0) best else -1; d1 = null }
    override fun drag(x: Float, y: Float) { if (sel >= 0) d1 = floatArrayOf(x, y) }
    override fun up(x: Float, y: Float) { if (busy) return; if (sel >= 0) { d1 = floatArrayOf(x, y); val a = aim(); val s0 = sel; sel = -1; d1 = null; if (a != null) ctx.tryMove((a.first * 72 + a.second) * 8 + a.third) } }
}
