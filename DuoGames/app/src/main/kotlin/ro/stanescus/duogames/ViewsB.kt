package ro.stanescus.duogames

import kotlin.math.*

/** Buton rotunjit simplu desenat în scenă. */
fun btn(s: Scene, x: Float, y: Float, w: Float, h: Float, label: String, on: Boolean = true) {
    s.softShadowRect(x, y, w, h, h * 0.3f, h * 0.15f, 0.3f, h * 0.06f)
    s.rect(x, y, w, h, if (on) Pal.SAGE else C.alpha(Pal.SAGE, 0.4f), h * 0.3f, C.alpha(C.WHITE, 0.4f), 1.5f)
    s.text(label, x + w / 2, y + h * 0.66f, h * 0.46f, C.WHITE, 1, true)
}

// ============================================================ Șah
class ChessView(ctx: Ctx) : GameView(ctx) {
    /** cod motor (p1 n2 b3 r4 q5 k6) → tip desenat (0 pion, 1 turn, 2 cal, 3 nebun, 4 regină, 5 rege) */
    private val CMAP = intArrayOf(0, 0, 2, 3, 1, 4, 5)
    private var gr = Grid(0f, 0f, 1f, 1f, 8, 8)
    private var sel = -1
    private var promo = -1          // from | to<<6
    private val pbtn = Array(4) { floatArrayOf(0f, 0f, 0f, 0f) }
    override fun reset() { sel = -1; promo = -1 }
    override fun draw(s: Scene) {
        val gm = g as Chess
        table(s)
        val f = frame(s, bx, by, bs, bs, bs * 0.045f, C.hex(0x4A2E1B)); gr = Grid(f[0], f[1], f[2], f[3], 8, 8)
        for (r in 0 until 8) for (c in 0 until 8) s.rect(gr.x + c * gr.cw, gr.y + r * gr.ch, gr.cw, gr.ch, if ((r + c) % 2 == 0) C.hex(0xEBD9B4) else C.hex(0x8B6B49))
        val lm = gm.lastMove
        if (lm >= 0) for (q in intArrayOf(lm and 63, (lm shr 6) and 63)) s.rect(gr.x + (q % 8) * gr.cw, gr.y + (q / 8) * gr.ch, gr.cw, gr.ch, C.alpha(C.hex(0xFFD54F), 0.4f))
        if (!ctx.over && gm.inCheck(gm.turn)) for (i in 0 until 64) if (gm.b[i] == (if (gm.turn == 0) 6 else -6)) s.circle(gr.cx(i % 8), gr.cy(i / 8), gr.cw * 0.5f, Fill.Rad(gr.cx(i % 8), gr.cy(i / 8), gr.cw * 0.5f, intArrayOf(C.alpha(C.hex(0xE53935), 0.85f), C.alpha(C.hex(0xE53935), 0f))))
        if (sel >= 0) s.rect(gr.x + (sel % 8) * gr.cw, gr.y + (sel / 8) * gr.ch, gr.cw, gr.ch, C.alpha(C.hex(0x66BB6A), 0.55f))
        for (i in 0 until 64) { val v = gm.b[i]; if (v != 0) { val flip = ctx.mode == 1 && v < 0; if (flip) s.push(gr.cx(i % 8), gr.cy(i / 8), 180f); Piece.chess(s, CMAP[abs(v)], v > 0, gr.cx(i % 8), gr.y + (i / 8 + 0.93f) * gr.ch, gr.cw * 0.95f); if (flip) s.pop() } }
        if (sel >= 0) for (m in ctx.legal) if ((m and 63) == sel) { val t = (m shr 6) and 63; if (gm.b[t] != 0) s.circle(gr.cx(t % 8), gr.cy(t / 8), gr.cw * 0.46f, null, C.alpha(C.hex(0xE53935), 0.8f), 3f) else dot(s, gr.cx(t % 8), gr.cy(t / 8), gr.cw * 0.14f) }
        for (k in 0 until 8) { s.text(('a' + k).toString(), gr.cx(k), gr.y + gr.h - 3f, gr.cw * 0.18f, C.alpha(C.BLACK, 0.45f), 1, true); s.text((8 - k).toString(), gr.x + 3f, gr.cy(k) - gr.ch * 0.2f, gr.cw * 0.18f, C.alpha(C.BLACK, 0.45f), 0, true) }
        if (promo >= 0) { s.rect(gr.x, gr.y, gr.w, gr.h, C.alpha(C.BLACK, 0.55f)); val w = gr.cw * 1.4f; val x0 = W / 2 - w * 2; val white = gm.turn == 0
            for ((k, pc) in intArrayOf(5, 4, 3, 2).withIndex()) { val x = x0 + k * w; pbtn[k][0] = x; pbtn[k][1] = H / 2 - w / 2; pbtn[k][2] = w; pbtn[k][3] = w
                s.rect(x + 3, H / 2 - w / 2, w - 6, w, C.hex(0xF3EBD8), w * 0.12f); if (ctx.mode == 1 && !white) s.push(x + w / 2, H / 2, 180f); Piece.chess(s, CMAP[pc], white, x + w / 2, H / 2 + w * 0.42f, w * 0.9f); if (ctx.mode == 1 && !white) s.pop() } }
    }
    override fun tap(x: Float, y: Float) {
        val gm = g as Chess
        if (promo >= 0) { for ((k, pc) in intArrayOf(5, 4, 3, 2).withIndex()) if (inRect(x, y, pbtn[k][0], pbtn[k][1], pbtn[k][2], pbtn[k][3])) { val m = promo or (pc shl 12); promo = -1; sel = -1; ctx.tryMove(m) }; return }
        if (!gr.inside(x, y)) return; val i = gr.row(y) * 8 + gr.col(x)
        if (sel >= 0) { val ms = ctx.legal.filter { (it and 63) == sel && ((it shr 6) and 63) == i }
            if (ms.size == 1) { sel = -1; ctx.tryMove(ms[0]); return }
            if (ms.size > 1) { promo = sel or (i shl 6); return } }
        sel = if (ctx.legal.any { (it and 63) == i }) i else -1
    }
}

// ============================================================ Dame (8 și 10)
class DraughtsView(ctx: Ctx) : GameView(ctx) {
    private var gr = Grid(0f, 0f, 1f, 1f, 8, 8)
    private var sel = -1
    override fun reset() { sel = -1 }
    override fun draw(s: Scene) {
        val gm = g as Draughts; val n = gm.n; val nn = gm.nn
        table(s)
        val f = frame(s, bx, by, bs, bs, bs * 0.04f, C.hex(0x4A2E1B)); gr = Grid(f[0], f[1], f[2], f[3], n, n)
        for (r in 0 until n) for (c in 0 until n) s.rect(gr.x + c * gr.cw, gr.y + r * gr.ch, gr.cw, gr.ch, if ((r + c) % 2 == 0) C.hex(0xE8D8B2) else C.hex(0x6E4E32))
        if (gm.chain >= 0) sel = gm.chain
        if (ctx.lastMove >= 0) for (q in intArrayOf(ctx.lastMove / nn, ctx.lastMove % nn)) s.rect(gr.x + (q % n) * gr.cw, gr.y + (q / n) * gr.ch, gr.cw, gr.ch, C.alpha(C.hex(0xFFD54F), 0.3f))
        for (i in 0 until nn) { val v = gm.b[i]; if (v == 0) continue
            val cx = gr.cx(i % n); val cy = gr.cy(i / n)
            Piece.checker(s, cx, cy - gr.cw * 0.04f, gr.cw * 0.4f, if (v <= 2) C.hex(0xEADFC4) else C.hex(0x7E1F1F), v % 2 == 0, sel == i)
            if (gm.dead[i]) s.circle(cx, cy, gr.cw * 0.4f, C.alpha(C.BLACK, 0.5f)) }
        if (sel >= 0) for (m in ctx.legal) if (m / nn == sel) dot(s, gr.cx(m % nn % n), gr.cy(m % nn / n), gr.cw * 0.15f)
        else if (false) { }
    }
    override fun tap(x: Float, y: Float) {
        val gm = g as Draughts; val nn = gm.nn
        if (!gr.inside(x, y)) return; val i = gr.row(y) * gm.n + gr.col(x)
        if (sel >= 0 && ctx.isLegal(sel * nn + i)) { val m = sel * nn + i; sel = -1; ctx.tryMove(m); return }
        if (gm.chain >= 0) return
        sel = if (ctx.legal.any { it / nn == i }) i else -1
    }
}

// ============================================================ Halma
class HalmaView(ctx: Ctx) : GameView(ctx) {
    private var gr = Grid(0f, 0f, 1f, 1f, 16, 16)
    private var sel = -1
    private var pb = floatArrayOf(0f, 0f, 0f, 0f)
    override fun reset() { sel = -1 }
    override fun draw(s: Scene) {
        val gm = g as Halma; val n = gm.n
        table(s)
        val sz = min(W * 0.95f, H * 0.88f); val x0 = (W - sz) / 2; val y0 = H * 0.02f
        val f = frame(s, x0, y0, sz, sz, sz * 0.03f, C.hex(0x6B4429)); gr = Grid(f[0], f[1], f[2], f[3], n, n)
        for (r in 0 until n) for (c in 0 until n) s.rect(gr.x + c * gr.cw, gr.y + r * gr.ch, gr.cw, gr.ch, if ((r + c) % 2 == 0) C.hex(0xE9DBB9) else C.hex(0xCDB589))
        for (i in gm.camp0) s.rect(gr.x + (i % n) * gr.cw, gr.y + (i / n) * gr.ch, gr.cw, gr.ch, C.alpha(Pal.TEAL, 0.25f))
        for (i in gm.camp1) s.rect(gr.x + (i % n) * gr.cw, gr.y + (i / n) * gr.ch, gr.cw, gr.ch, C.alpha(Pal.TERRA, 0.25f))
        if (gm.chain >= 0) sel = gm.chain
        for (i in 0 until n * n) { val v = gm.b[i]; if (v < 0) continue; Piece.checker(s, gr.cx(i % n), gr.cy(i / n) - gr.cw * 0.03f, gr.cw * 0.4f, if (v == 0) Pal.TEAL else Pal.TERRA, false, sel == i) }
        if (sel >= 0) for (m in ctx.legal) if (m != PASS && m / 256 == sel) dot(s, gr.cx(m % 256 % n), gr.cy(m % 256 / n), gr.cw * 0.2f)
        pb = floatArrayOf(W / 2 - sz * 0.15f, y0 + sz + (H - y0 - sz) * 0.12f, sz * 0.3f, (H - y0 - sz) * 0.7f)
        if (gm.chain >= 0) btn(s, pb[0], pb[1], pb[2], pb[3], "Gata")
    }
    override fun tap(x: Float, y: Float) {
        val gm = g as Halma
        if (gm.chain >= 0 && inRect(x, y, pb[0], pb[1], pb[2], pb[3])) { sel = -1; ctx.tryMove(PASS); return }
        if (!gr.inside(x, y)) return; val i = gr.row(y) * gm.n + gr.col(x)
        if (sel >= 0 && ctx.isLegal(sel * 256 + i)) { val m = sel * 256 + i; ctx.tryMove(m); if (gm.chain < 0) sel = -1; return }
        if (gm.chain >= 0) return
        sel = if (ctx.legal.any { it != PASS && it / 256 == i }) i else -1
    }
}

// ============================================================ Dame chinezești
class ChineseView(ctx: Ctx) : GameView(ctx) {
    private var px = FloatArray(ChineseCheckers.N); private var py = FloatArray(ChineseCheckers.N); private var r = 10f
    private var sel = -1
    private var pb = floatArrayOf(0f, 0f, 0f, 0f)
    override fun reset() { sel = -1 }
    override fun draw(s: Scene) {
        val gm = g as ChineseCheckers; val N = ChineseCheckers.N
        table(s)
        val lx = FloatArray(N) { -(ChineseCheckers.Y[it] * 0.866f) }; val ly = FloatArray(N) { ChineseCheckers.X[it] + ChineseCheckers.Y[it] * 0.5f }
        // rotit: X mare jos
        val sx = FloatArray(N) { -(ChineseCheckers.Y[it] * 0.866f) }; val sy = FloatArray(N) { ChineseCheckers.X[it] + ChineseCheckers.Y[it] * 0.5f }
        val rawY = FloatArray(N) { sy[it] }
        val minX = sx.min(); val maxX = sx.max(); val minY = rawY.min(); val maxY = rawY.max()
        val avail = H * 0.84f; val sc = min(W * 0.96f / (maxX - minX + 1.2f), avail / (maxY - minY + 1.2f)); r = sc * 0.46f
        val ox = W / 2 - (minX + maxX) / 2 * sc; val oy = avail / 2 + H * 0.02f - (minY + maxY) / 2 * sc
        // tavă
        val hull = FloatArray(0)
        s.circle(W / 2, oy, min(W, avail) * 0.5f, Fill.Rad(W / 2, oy, min(W, avail) * 0.5f, intArrayOf(C.hex(0xC9A068), C.hex(0x9B6F3C)), floatArrayOf(0.4f, 1f)), C.alpha(C.BLACK, 0.4f), 3f)
        for (i in 0 until N) { px[i] = ox + sx[i] * sc; py[i] = oy + sy[i] * sc }
        for (i in 0 until N) { s.circle(px[i], py[i], r * 0.62f, Fill.Rad(px[i], py[i] - r * 0.2f, r, intArrayOf(C.hex(0x4A2E1B), C.hex(0x7C5230)))) }
        if (gm.chain >= 0) sel = gm.chain
        for (i in 0 until N) { val v = gm.b[i]; if (v < 0) continue; Piece.ball(s, px[i], py[i] - r * 0.05f, r * 0.82f, if (v == 0) Pal.TEAL else Pal.TERRA) ; if (sel == i) s.circle(px[i], py[i], r * 0.95f, null, C.hex(0xFFD54F), 3f) }
        if (sel >= 0) for (m in ctx.legal) if (m != PASS && m / 128 == sel) dot(s, px[m % 128], py[m % 128], r * 0.35f)
        pb = floatArrayOf(W / 2 - W * 0.15f, avail + H * 0.04f, W * 0.3f, H * 0.09f)
        if (gm.chain >= 0) btn(s, pb[0], pb[1], pb[2], pb[3], "Gata")
    }
    private fun nearest(x: Float, y: Float): Int { var b = -1; var bd = 1e9f; for (i in px.indices) { val d = hypot(x - px[i], y - py[i]); if (d < bd) { bd = d; b = i } }; return if (bd < r * 1.2f) b else -1 }
    override fun tap(x: Float, y: Float) {
        val gm = g as ChineseCheckers
        if (gm.chain >= 0 && inRect(x, y, pb[0], pb[1], pb[2], pb[3])) { sel = -1; ctx.tryMove(PASS); return }
        val i = nearest(x, y); if (i < 0) return
        if (sel >= 0 && ctx.isLegal(sel * 128 + i)) { ctx.tryMove(sel * 128 + i); if (gm.chain < 0) sel = -1; return }
        if (gm.chain >= 0) return
        sel = if (ctx.legal.any { it != PASS && it / 128 == i }) i else -1
    }
}

// ============================================================ Quoridor
class QuoridorView(ctx: Ctx) : GameView(ctx) {
    private var x0 = 0f; private var y0 = 0f; private var cs = 10f; private var gs = 3f
    override fun draw(s: Scene) {
        val gm = g as Quoridor
        table(s)
        val sz = min(W * 0.94f, H * 0.78f); gs = sz / (9 * 4.2f + 8); cs = gs * 4.2f
        val tot = cs * 9 + gs * 8; x0 = (W - tot) / 2; y0 = H * 0.11f
        val fr = frame(s, x0 - cs * 0.3f, y0 - cs * 0.3f, tot + cs * 0.6f, tot + cs * 0.6f, cs * 0.25f, C.hex(0x5A3922), C.hex(0x34261A))
        val pitch = cs + gs
        for (r in 0 until 9) for (c in 0 until 9) { val x = x0 + c * pitch; val y = y0 + r * pitch; s.rect(x, y, cs, cs, Fill.Lin(x, y, x, y + cs, intArrayOf(C.hex(0xD8BC8A), C.hex(0xB99764))), cs * 0.12f) }
        if (!ctx.over) for (m in ctx.legal) if (m < 100) { val r = m / 9; val c = m % 9; dot(s, x0 + c * pitch + cs / 2, y0 + r * pitch + cs / 2, cs * 0.15f) }
        for (r in 0 until 8) for (c in 0 until 8) {
            if (gm.hw[r * 8 + c]) { val x = x0 + c * pitch; val y = y0 + r * pitch + cs; s.rect(x, y, 2 * cs + gs, gs, Fill.Lin(x, y, x, y + gs, intArrayOf(C.hex(0xF0C14B), C.hex(0xB07A1E))), gs * 0.4f, C.alpha(C.BLACK, 0.4f), 1f) }
            if (gm.vw[r * 8 + c]) { val x = x0 + c * pitch + cs; val y = y0 + r * pitch; s.rect(x, y, gs, 2 * cs + gs, Fill.Lin(x, y, x + gs, y, intArrayOf(C.hex(0xF0C14B), C.hex(0xB07A1E))), gs * 0.4f, C.alpha(C.BLACK, 0.4f), 1f) }
        }
        for (p in 0..1) { val r = gm.pos[p] / 9; val c = gm.pos[p] % 9; Piece.checker(s, x0 + c * pitch + cs / 2, y0 + r * pitch + cs / 2 - cs * 0.04f, cs * 0.4f, if (p == 0) Pal.IVORY else C.hex(0x7E1F1F)) }
        // pereți rămași
        for (p in 0..1) { val y = if (p == 0) y0 + tot + cs * 0.9f else y0 - cs * 0.95f; for (k in 0 until gm.walls[p]) s.rect(x0 + k * (tot / 10.5f), y, tot / 12f, gs * 1.1f, C.hex(0xE3B03F), gs * 0.4f, C.alpha(C.BLACK, 0.4f), 1f)
            s.text("${gm.walls[p]}", x0 + tot - cs * 0.3f, y + gs * 1.0f + (if (p == 0) cs * 0.45f else -cs * 0.3f), cs * 0.45f, C.alpha(C.WHITE, 0.8f), 2, true) }
    }
    override fun tap(x: Float, y: Float) {
        val pitch = cs + gs; val fx = (x - x0) / pitch; val fy = (y - y0) / pitch
        if (fx < 0 || fy < 0 || fx >= 9.0f || fy >= 9.0f) return
        val c = floor(fx).toInt(); val r = floor(fy).toInt(); val ix = (fx - c) * pitch; val iy = (fy - r) * pitch
        val gx = ix > cs; val gy = iy > cs
        if (!gx && !gy) { ctx.tryMove(r * 9 + c); return }
        fun wall(o: Int, rr: Int, cc: Int) = if (rr in 0..7 && cc in 0..7) 100 + o * 64 + rr * 8 + cc else -1
        val cands = ArrayList<Int>()
        if (gy && !gx) { // groapă orizontală sub rândul r -> perete orizontal
            val left = ix < cs / 2; cands.add(wall(0, r, if (left) c - 1 else c)); cands.add(wall(0, r, if (left) c else c - 1)) }
        else if (gx && !gy) { val up = iy < cs / 2; cands.add(wall(1, if (up) r - 1 else r, c)); cands.add(wall(1, if (up) r else r - 1, c)) }
        else { cands.add(wall(0, r, c)); cands.add(wall(1, r, c)) }
        for (m in cands) if (m >= 0 && ctx.tryMove(m)) return
    }
}

// ============================================================ Abalone
class AbaloneView(ctx: Ctx) : GameView(ctx) {
    private var px = FloatArray(Abalone.NC); private var py = FloatArray(Abalone.NC); private var r = 10f
    private val sel = ArrayList<Int>()
    override fun reset() { sel.clear() }
    override fun draw(s: Scene) {
        val gm = g as Abalone; val N = Abalone.NC
        table(s)
        val lx = FloatArray(N) { Abalone.QQ[it] + Abalone.RR[it] * 0.5f }; val ly = FloatArray(N) { Abalone.RR[it] * 0.866f }
        val sc = min(W * 0.95f / 9.4f, H * 0.78f / 8.4f); r = sc * 0.47f
        val ox = W / 2; val oy = H * 0.47f
        for (i in 0 until N) { px[i] = ox + lx[i] * sc; py[i] = oy + ly[i] * sc }
        val br = sc * 5.25f
        val hex = FloatArray(12); for (k in 0 until 6) { val a = Math.PI / 6 + k * Math.PI / 3; hex[k * 2] = ox + (br * cos(a)).toFloat(); hex[k * 2 + 1] = oy + (br * sin(a)).toFloat() }
        s.poly(hex, Fill.Lin(ox, oy - br, ox, oy + br, intArrayOf(C.hex(0x3E3A36), C.hex(0x1F1D1B))), C.alpha(C.hex(0xB08D57), 0.9f), 4f)
        for (i in 0 until N) s.circle(px[i], py[i], r * 1.02f, Fill.Rad(px[i], py[i] - r * 0.4f, r * 1.4f, intArrayOf(C.hex(0x0E0D0C), C.hex(0x34312D))))
        for (i in 0 until N) { val v = gm.b[i]; if (v < 0) continue; Piece.ball(s, px[i], py[i] - r * 0.04f, r * 0.9f, if (v == 0) C.hex(0x2F3B66) else C.hex(0xE8E0C8)); if (i in sel) s.circle(px[i], py[i], r * 1.0f, null, C.hex(0xFFD54F), 3.5f) }
        for (p in 0..1) for (k in 0 until gm.out[p]) { val x = W * 0.06f + k * r * 0.9f; val y = if (p == 0) H * 0.95f else H * 0.04f; Piece.ball(s, x, y, r * 0.4f, if (p == 0) C.hex(0x2F3B66) else C.hex(0xE8E0C8)) }
    }
    private fun near(x: Float, y: Float): Int { var b = -1; var bd = 1e9f; for (i in px.indices) { val d = hypot(x - px[i], y - py[i]); if (d < bd) { bd = d; b = i } }; return if (bd < r * 1.15f) b else -1 }
    override fun tap(x: Float, y: Float) {
        val gm = g as Abalone; val i = near(x, y); if (i < 0) { sel.clear(); return }
        if (gm.b[i] == gm.turn) {
            if (i in sel) { sel.remove(i); return }
            if (sel.size >= 3) sel.clear()
            sel.add(i)
            // dacă nu e un grup valid (aliniat), păstrăm doar ultima
            if (sel.size > 1 && ctx.legal.none { m -> val (cells, _, _) = gm.decode(m); cells.size == sel.size && cells.all { it in sel } }) {
                val any = ctx.legal.any { m -> val (cells, _, _) = gm.decode(m); sel.all { it in cells } }
                if (!any) { sel.clear(); sel.add(i) } }
            return }
        if (sel.isEmpty()) return
        for (m in ctx.legal) { val (cells, mdir, _) = gm.decode(m); if (cells.size != sel.size || !cells.all { it in sel }) continue
            for (c in cells) if (Abalone.NBR[c][mdir] == i) { sel.clear(); ctx.tryMove(m); return } }
    }
}

// ============================================================ Amazoane
class AmazonsView(ctx: Ctx) : GameView(ctx) {
    private var gr = Grid(0f, 0f, 1f, 1f, 10, 10)
    private var sel = -1
    override fun reset() { sel = -1 }
    override fun draw(s: Scene) {
        val gm = g as Amazons
        table(s)
        val f = frame(s, bx, by, bs, bs, bs * 0.035f, C.hex(0x4A2E1B)); gr = Grid(f[0], f[1], f[2], f[3], 10, 10)
        for (r in 0 until 10) for (c in 0 until 10) s.rect(gr.x + c * gr.cw, gr.y + r * gr.ch, gr.cw, gr.ch, if ((r + c) % 2 == 0) C.hex(0xE6D7B3) else C.hex(0x9A7650))
        if (gm.queen >= 0) sel = gm.queen
        if (sel >= 0) s.rect(gr.x + (sel % 10) * gr.cw, gr.y + (sel / 10) * gr.ch, gr.cw, gr.ch, C.alpha(C.hex(0x66BB6A), 0.5f))
        for (i in 0 until 100) { val v = gm.b[i]; val cx = gr.cx(i % 10); val cy = gr.cy(i / 10)
            if (v == 2) { s.circle(cx, cy, gr.cw * 0.33f, Fill.Rad(cx, cy, gr.cw * 0.4f, intArrayOf(C.hex(0x6B2A18), C.hex(0x1D1009)))); s.line(cx - gr.cw * 0.18f, cy + gr.cw * 0.18f, cx + gr.cw * 0.18f, cy - gr.cw * 0.18f, C.alpha(C.hex(0xFF8A3D), 0.7f), 2f) }
            else if (v >= 0) Piece.chess(s, 4, v == 0, cx, gr.y + (i / 10 + 0.94f) * gr.ch, gr.cw * 0.95f) }
        for (m in ctx.legal) { if (m >= 20000) dot(s, gr.cx((m - 20000) % 10), gr.cy((m - 20000) / 10), gr.cw * 0.13f, C.hex(0xE53935)) else if (sel >= 0 && m / 100 == sel) dot(s, gr.cx(m % 100 % 10), gr.cy(m % 100 / 10), gr.cw * 0.13f) }
    }
    override fun tap(x: Float, y: Float) {
        val gm = g as Amazons; if (!gr.inside(x, y)) return; val i = gr.row(y) * 10 + gr.col(x)
        if (gm.queen >= 0) { ctx.tryMove(20000 + i); return }
        if (sel >= 0 && ctx.isLegal(sel * 100 + i)) { val m = sel * 100 + i; ctx.tryMove(m); if (gm.queen < 0) sel = -1; return }
        sel = if (ctx.legal.any { it < 20000 && it / 100 == i }) i else -1
    }
}

// ============================================================ Table (backgammon)
class TableView(ctx: Ctx) : GameView(ctx) {
    private var x0 = 0f; private var y0 = 0f; private var bw = 1f; private var bh = 1f; private var pw = 1f
    private var sel = -2
    override fun reset() { sel = -2 }
    private fun colX(idx: Int): Float { // centrul coloanei punctului idx
        val col = if (idx < 12) 11 - idx else idx - 12      // 0..11, stânga→dreapta
        val slot = if (col >= 6) col + 1 else col            // bara între 5 și 6
        return x0 + (slot + 0.5f) * pw
    }
    private fun dest(p: Int, from: Int, die: Int): Int { val d = if (p == 0) (if (from == 24) 24 - die else from - die) else (if (from == 24) die - 1 else from + die); return if (d < 0 || d > 23) 100 else d }
    override fun draw(s: Scene) {
        val gm = g as Table
        table(s, 1)
        bw = min(W * 0.97f, H * 0.9f * 1.3f); bh = min(H * 0.85f, bw * 0.82f); x0 = (W - bw) / 2; y0 = (H - bh) / 2
        pw = bw / 14f
        s.softShadowRect(x0, y0, bw, bh, bw * 0.02f, bw * 0.03f, 0.5f, bw * 0.01f)
        Tex.wood(s, x0 - bw * 0.01f, y0 - bw * 0.01f, bw * 1.02f, bh + bw * 0.02f, C.hex(0x5A3A22), 71L, false, bw * 0.015f, 34)
        Tex.leather(s, x0, y0, bw, bh, C.hex(0x2E4A3C), 12L)
        s.rect(x0 + 6 * pw, y0, pw, bh, C.hex(0x4A2E1B)); s.rect(x0 + 13 * pw, y0, pw, bh, C.alpha(C.BLACK, 0.3f))
        val ph = bh * 0.42f
        for (i in 0 until 24) { val cx = colX(i); val top = i >= 12; val col = if (i % 2 == 0) C.hex(0xC9A25E) else C.hex(0x8C3A2B)
            val y1 = if (top) y0 else y0 + bh; val y2 = if (top) y0 + ph else y0 + bh - ph
            s.poly(floatArrayOf(cx - pw * 0.46f, y1, cx + pw * 0.46f, y1, cx, y2), Fill.Solid(col), C.alpha(C.BLACK, 0.25f), 1f) }
        val sels = if (sel >= 0) ctx.legal.filter { it / 8 == sel } else emptyList()
        val destSet = HashSet<Int>(); for (m in sels) destSet.add(dest(gm.turn, m / 8, m % 8))
        for (i in 0 until 24) { val v = gm.pts[i]; val n = abs(v); val top = i >= 12; val cx = colX(i)
            for (k in 0 until min(n, 5)) { val cy = if (top) y0 + pw * (0.5f + k * 0.88f) else y0 + bh - pw * (0.5f + k * 0.88f); Piece.checker(s, cx, cy, pw * 0.43f, if (v > 0) C.hex(0xEADFC4) else C.hex(0x2E2622), false, sel == i) }
            if (n > 5) s.text(n.toString(), cx, if (top) y0 + pw * 4.9f else y0 + bh - pw * 4.5f, pw * 0.4f, if (v > 0) C.hex(0x222222) else C.WHITE, 1, true)
            if (i in destSet) dot(s, cx, if (top) y0 + pw * 0.5f else y0 + bh - pw * 0.5f, pw * 0.2f)
            if (ctx.isLegalFrom(i) && sel != i) s.circle(cx, if (top) y0 + ph + pw * 0.2f else y0 + bh - ph - pw * 0.2f, pw * 0.09f, C.alpha(C.hex(0xFFD54F), 0.8f)) }
        // bara
        for (p in 0..1) for (k in 0 until min(gm.bar[p], 4)) Piece.checker(s, x0 + 6.5f * pw, y0 + bh / 2 + (if (p == 0) 1 else -1) * pw * (0.7f + k * 0.85f), pw * 0.43f, if (p == 0) C.hex(0xEADFC4) else C.hex(0x2E2622), false, sel == 24 && p == gm.turn)
        // scoatere
        for (p in 0..1) for (k in 0 until gm.off[p]) { val y = if (p == 0) y0 + bh - 4 - k * pw * 0.2f else y0 + 4 + k * pw * 0.2f; s.rect(x0 + 13.1f * pw, if (p == 0) y - pw * 0.18f else y, pw * 0.8f, pw * 0.18f, if (p == 0) C.hex(0xEADFC4) else C.hex(0x2E2622), 3f, C.alpha(C.BLACK, 0.4f), 1f) }
        if (100 in destSet) s.rect(x0 + 13 * pw, y0, pw, bh, C.alpha(C.hex(0x66BB6A), 0.3f))
        // zaruri
        for (k in 0 until gm.remN) Piece.die(s, x0 + bw * 0.5f - gm.remN * pw * 0.6f + k * pw * 1.2f + pw * 0.1f, y0 + bh / 2 - pw * 0.5f, pw, gm.rem[k], if (gm.turn == 0) C.hex(0xFBF7EC) else C.hex(0xD9D2C0))
    }
    private fun Ctx.isLegalFrom(f: Int): Boolean { for (m in legal) if (m / 8 == f) return true; return false }
    override fun tap(x: Float, y: Float) {
        val gm = g as Table
        if (x < x0 || x > x0 + bw || y < y0 || y > y0 + bh) return
        val slot = ((x - x0) / pw).toInt()
        var idx: Int
        if (slot == 6) idx = 24 else if (slot == 13) idx = 100 else { val col = if (slot > 6) slot - 1 else slot; idx = if (y < y0 + bh / 2) 12 + col else 11 - col }
        if (sel != -2) { val from = sel
            val ms = ctx.legal.filter { it / 8 == from && dest(gm.turn, from, it % 8) == idx }
            if (ms.isNotEmpty()) { sel = -2; ctx.tryMove(ms[0]); return }
            if (idx == from) { val all = ctx.legal.filter { it / 8 == from }; if (all.size == 1) { sel = -2; ctx.tryMove(all[0]); return } } }
        sel = if (idx in 0..24 && ctx.legal.any { it / 8 == idx }) idx else -2
    }
}
