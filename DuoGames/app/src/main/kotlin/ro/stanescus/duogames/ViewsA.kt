package ro.stanescus.duogames

import kotlin.math.*

// ============================================================ X și 0
class XoView(ctx: Ctx) : GameView(ctx) {
    private fun grid(): Grid { val f = bs * 0.04f; return Grid(bx + f * 2, by + f * 2, bs - f * 4, bs - f * 4, 3, 3) }
    override fun draw(s: Scene) {
        table(s)
        val f = frame(s, bx, by, bs, bs, bs * 0.05f, C.hex(0x7C5230), 0)
        Tex.marble(s, f[0], f[1], f[2], f[3], C.hex(0xEDE6D6), 3L)
        val gr = Grid(f[0] + f[2] * 0.04f, f[1] + f[3] * 0.04f, f[2] * 0.92f, f[3] * 0.92f, 3, 3)
        for (i in 1..2) { s.line(gr.x + gr.cw * i, gr.y, gr.x + gr.cw * i, gr.y + gr.h, C.alpha(C.BLACK, 0.55f), 5f); s.line(gr.x, gr.y + gr.ch * i, gr.x + gr.w, gr.y + gr.ch * i, C.alpha(C.BLACK, 0.55f), 5f)
            s.line(gr.x + gr.cw * i + 2, gr.y, gr.x + gr.cw * i + 2, gr.y + gr.h, C.alpha(C.WHITE, 0.5f), 2f) }
        val gm = g as TicTacToe
        for (i in 0..8) { val c = i % 3; val r = i / 3; val cx = gr.cx(c); val cy = gr.cy(r); val k = gr.cw * 0.3f
            when (gm.b[i]) {
                0 -> for (d in intArrayOf(45, -45)) { s.push(cx, cy, d.toFloat()); s.softShadowRect(cx - k * 1.15f, cy - k * 0.17f, k * 2.3f, k * 0.34f, k * 0.17f, k * 0.12f, 0.3f, k * 0.08f)
                    s.rect(cx - k * 1.15f, cy - k * 0.17f, k * 2.3f, k * 0.34f, Fill.Lin(cx, cy - k * 0.17f, cx, cy + k * 0.17f, intArrayOf(C.light(Pal.TERRA, 0.3f), Pal.TERRA, C.dark(Pal.TERRA, 0.3f))), k * 0.17f); s.pop() }
                1 -> { s.softShadowOval(cx, cy + k * 0.1f, k * 1.05f, k * 1.05f, k * 0.15f, 0.3f); s.circle(cx, cy, k * 1.05f, Fill.Lin(cx - k, cy - k, cx + k, cy + k, intArrayOf(C.light(Pal.TEAL, 0.35f), Pal.TEAL, C.dark(Pal.TEAL, 0.3f))))
                    s.circle(cx, cy, k * 0.62f, Fill.Solid(C.hex(0xEDE6D6))); s.circle(cx, cy, k * 0.62f, null, C.alpha(C.BLACK, 0.3f), 1.5f) }
            }
            if (ctx.lastMove == i) hl(s, cx, cy, gr.cw * 0.44f, C.hex(0xFFD54F), 0.6f)
            if (gm.b[i] < 0 && ctx.isLegal(i)) s.circle(cx, cy, gr.cw * 0.06f, C.alpha(C.BLACK, 0.18f))
        }
        // linie câștigătoare
        if (gm.winner >= 0) for (l in TicTacToe.LINES) if (l.all { gm.b[it] == gm.winner }) { s.line(gr.cx(l[0] % 3), gr.cy(l[0] / 3), gr.cx(l[2] % 3), gr.cy(l[2] / 3), C.alpha(C.hex(0xFFC107), 0.9f), 9f) }
        cache = gr
    }
    private var cache: Grid? = null
    override fun tap(x: Float, y: Float) { val gr = cache ?: return; if (!gr.inside(x, y)) return; ctx.tryMove(gr.row(y) * 3 + gr.col(x)) }
}

// ============================================================ Patru în linie
class C4View(ctx: Ctx) : GameView(ctx) {
    private var gr = Grid(0f, 0f, 1f, 1f, 7, 6)
    override fun draw(s: Scene) {
        table(s)
        val bw = min(W * 0.96f, H * 0.92f * 7f / 6f); val bh = bw * 6f / 7f
        val x0 = (W - bw) / 2; val y0 = (H - bh) / 2 - bw * 0.02f
        gr = Grid(x0 + bw * 0.03f, y0 + bw * 0.03f, bw * 0.94f, bh - bw * 0.06f, 7, 6)
        val gm = g as ConnectFour
        s.softShadowRect(x0, y0, bw, bh, bw * 0.04f, bw * 0.04f, 0.5f, bw * 0.02f)
        // piese în spatele panoului
        val r = gr.cw * 0.4f
        s.rect(x0, y0, bw, bh, Fill.Lin(x0, y0, x0, y0 + bh, intArrayOf(C.hex(0x2F5E9E), C.hex(0x1E4378))), bw * 0.035f, C.alpha(C.WHITE, 0.25f), 2f)
        // stativ
        s.rect(x0 - bw * 0.015f, y0 + bh - 4, bw * 0.05f, bw * 0.05f, C.hex(0x153357), 4f); s.rect(x0 + bw * 0.975f, y0 + bh - 4, bw * 0.05f, bw * 0.05f, C.hex(0x153357), 4f)
        for (rr in 0 until 6) for (c in 0 until 7) {
            val cx = gr.cx(c); val cy = gr.cy(5 - rr); val v = gm.b[rr * 7 + c]
            s.circle(cx, cy, r * 1.04f, C.hex(0x10294A));
            if (v >= 0) { val col = if (v == 0) C.hex(0xD9372B) else C.hex(0xF2C230)
                s.circle(cx, cy, r, Fill.Rad(cx - r * 0.3f, cy - r * 0.3f, r * 1.4f, intArrayOf(C.light(col, 0.35f), col, C.dark(col, 0.3f)), floatArrayOf(0f, 0.5f, 1f)))
                s.circle(cx, cy, r * 0.68f, null, C.alpha(C.dark(col, 0.4f), 0.7f), 2f); s.circle(cx, cy, r * 0.5f, null, C.alpha(C.light(col, 0.3f), 0.35f), 1.5f)
            } else s.circle(cx, cy, r, Fill.Rad(cx, cy - r * 0.4f, r * 1.2f, intArrayOf(C.hex(0x0A1A33), C.hex(0x16355F))))
            s.circle(cx, cy, r * 1.04f, null, C.alpha(C.WHITE, 0.14f), 2f)
            if (ctx.lastMove == rr * 7 + c) hl(s, cx, cy, r * 1.08f)
        }
        if (gm.winner >= 0) for (c in 0 until 7) for (rr in 0 until 6) { }
        // indicator de coloană legală
        for (c in 0 until 7) if (ctx.isLegal(c)) s.poly(floatArrayOf(gr.cx(c) - r * 0.35f, y0 - bw * 0.035f, gr.cx(c) + r * 0.35f, y0 - bw * 0.035f, gr.cx(c), y0 - bw * 0.005f), Fill.Solid(C.alpha(C.hex(0xFFF3D0), 0.55f)))
    }
    override fun tap(x: Float, y: Float) { val c = gr.col(x); if (c in 0..6) ctx.tryMove(c) }
}

// ============================================================ Gomoku / Pente
class FiveView(ctx: Ctx) : GameView(ctx) {
    private var f = floatArrayOf(0f, 0f, 1f, 1f)
    override fun draw(s: Scene) {
        val gm = g as FiveGame; val n = gm.n
        table(s)
        f = frame(s, bx, by, bs, bs, bs * 0.035f, C.hex(0x6D4426), 0)
        Tex.wood(s, f[0], f[1], f[2], f[3], C.hex(0xD9B073), 21L, false, 0f, 30)
        val m = f[2] / (n + 0.4f); val x0 = f[0] + f[2] / 2 - m * (n - 1) / 2; val y0 = f[1] + f[3] / 2 - m * (n - 1) / 2
        for (i in 0 until n) { s.line(x0 + i * m, y0, x0 + i * m, y0 + (n - 1) * m, C.alpha(C.BLACK, 0.7f), 1.3f, false); s.line(x0, y0 + i * m, x0 + (n - 1) * m, y0 + i * m, C.alpha(C.BLACK, 0.7f), 1.3f, false) }
        val st = if (n == 15) intArrayOf(3, 7, 11) else intArrayOf(3, 9, 15)
        for (a in st) for (b in st) s.circle(x0 + a * m, y0 + b * m, m * 0.1f, C.alpha(C.BLACK, 0.8f))
        for (i in 0 until n * n) { val v = gm.b[i]; if (v < 0) continue; Piece.goStone(s, x0 + (i % n) * m, y0 + (i / n) * m, m * 0.46f, v == 1) }
        if (gm.last >= 0) { val i = gm.last; s.circle(x0 + (i % n) * m, y0 + (i / n) * m, m * 0.14f, C.hex(0xE53935)) }
        if (gm.winner >= 0) { /* evidențiere simplă a ultimei */ }
        meta = floatArrayOf(x0, y0, m, n.toFloat())
    }
    private var meta = floatArrayOf(0f, 0f, 1f, 15f)
    override fun tap(x: Float, y: Float) { val n = meta[3].toInt(); val c = ((x - meta[0]) / meta[2]).roundToInt(); val r = ((y - meta[1]) / meta[2]).roundToInt(); if (c in 0 until n && r in 0 until n) ctx.tryMove(r * n + c) }
}

// ============================================================ Reversi
class ReversiView(ctx: Ctx) : GameView(ctx) {
    private var gr = Grid(0f, 0f, 1f, 1f, 8, 8)
    override fun draw(s: Scene) {
        table(s)
        val f = frame(s, bx, by, bs, bs, bs * 0.04f, C.hex(0x5B3A22))
        gr = Grid(f[0], f[1], f[2], f[3], 8, 8)
        Tex.felt(s, f[0], f[1], f[2], f[3], C.hex(0x1F7A4A), 9L)
        for (i in 0..8) { s.line(gr.x + i * gr.cw, gr.y, gr.x + i * gr.cw, gr.y + gr.h, C.alpha(C.BLACK, 0.45f), 1.6f, false); s.line(gr.x, gr.y + i * gr.ch, gr.x + gr.w, gr.y + i * gr.ch, C.alpha(C.BLACK, 0.45f), 1.6f, false) }
        val gm = g as Reversi
        for (i in 0 until 64) { val v = gm.b[i]; val cx = gr.cx(i % 8); val cy = gr.cy(i / 8); val r = gr.cw * 0.4f
            if (v >= 0) { val th = r * 0.22f
                s.softShadowOval(cx + r * 0.08f, cy + th + r * 0.12f, r, r * 0.9f, r * 0.16f, 0.4f)
                val base = if (v == 0) C.hex(0x1B1B1D) else C.hex(0xF2EFE6)
                s.circle(cx, cy + th, r, C.dark(base, 0.4f)); s.circle(cx, cy, r, Fill.Rad(cx - r * 0.3f, cy - r * 0.3f, r * 1.5f, intArrayOf(C.light(base, if (v == 0) 0.3f else 0.1f), base, C.dark(base, 0.25f)), floatArrayOf(0f, 0.5f, 1f)))
                s.circle(cx, cy, r, null, C.alpha(C.BLACK, 0.4f), 1.2f)
                if (i in gm.lastFlips) s.circle(cx, cy, r * 0.5f, null, C.alpha(C.hex(0xFFD54F), 0.8f), 2f) }
            else if (ctx.isLegal(i)) dot(s, cx, cy, r * 0.22f)
            if (ctx.lastMove == i) hl(s, cx, cy, r * 1.1f) }
    }
    override fun tap(x: Float, y: Float) { if (!gr.inside(x, y)) return; ctx.tryMove(gr.row(y) * 8 + gr.col(x)) }
}

// ============================================================ Hex
class HexView(ctx: Ctx) : GameView(ctx) {
    private var ox = 0f; private var oy = 0f; private var r = 10f
    private fun pos(rr: Int, c: Int, n: Int): Pair<Float, Float> = (ox + (c + rr * 0.5f) * r * 1.732f) to (oy + rr * r * 1.5f)
    override fun draw(s: Scene) {
        val gm = g as Hex; val n = gm.n
        table(s)
        r = min(W / ((n * 1.5f + 1.5f) * 1.732f), H / (n * 1.5f + 1.2f)) * 0.98f
        val totalW = (n + (n - 1) * 0.5f) * r * 1.732f; val totalH = ((n - 1) * 1.5f + 2f) * r
        ox = (W - totalW) / 2 + r * 0.866f; oy = (H - totalH) / 2 + r
        // bordurile colorate: jucător 0 sus-jos (roșu), jucător 1 stânga-dreapta (albastru)
        val tw = r * 0.5f
        s.rect(ox - r, oy - r * 1.35f, (n + (n - 1) * 0.5f) * r * 1.732f + r * 0.7f, tw, Pal.RED, 4f)
        s.rect(ox - r + (n - 1) * 0.5f * r * 1.732f, oy + (n - 1) * r * 1.5f + r * 0.85f, (n + (n - 1) * 0.5f) * r * 1.732f + r * 0.7f - (n - 1) * 0.5f * r * 1.732f * 0f, tw, Pal.RED, 4f)
        val hexTop = ArrayList<Pair<Float, Float>>()
        for (rr in 0 until n) { val (lx, ly) = pos(rr, 0, n); val (rx, ry) = pos(rr, n - 1, n)
            s.line(lx - r * 0.95f, ly - r * 0.5f, lx - r * 0.95f, ly + r * 0.5f, Pal.NAVY, tw * 0.9f, true); s.line(rx + r * 0.95f, ry - r * 0.5f, rx + r * 0.95f, ry + r * 0.5f, Pal.NAVY, tw * 0.9f, true) }
        for (rr in 0 until n) for (c in 0 until n) {
            val (cx, cy) = pos(rr, c, n); val v = gm.b[rr * n + c]
            val pts = FloatArray(12); for (k in 0 until 6) { val a = Math.PI / 6 + k * Math.PI / 3; pts[k * 2] = cx + (r * 0.98f * cos(a)).toFloat(); pts[k * 2 + 1] = cy + (r * 0.98f * sin(a)).toFloat() }
            s.poly(pts, Fill.Lin(cx, cy - r, cx, cy + r, intArrayOf(C.hex(0xDDBB84), C.hex(0xC49A5E))), C.alpha(C.hex(0x5A3A1C), 0.85f), 1.6f)
            if (v >= 0) { val col = if (v == 0) Pal.RED else Pal.NAVY; s.softShadowOval(cx + r * 0.05f, cy + r * 0.15f, r * 0.66f, r * 0.66f, r * 0.12f, 0.4f)
                s.circle(cx, cy, r * 0.68f, Fill.Rad(cx - r * 0.25f, cy - r * 0.25f, r * 1.1f, intArrayOf(C.light(col, 0.4f), col, C.dark(col, 0.35f)), floatArrayOf(0f, 0.5f, 1f)))
                s.oval(cx - r * 0.2f, cy - r * 0.26f, r * 0.2f, r * 0.12f, Fill.Solid(C.alpha(C.WHITE, 0.45f))) }
            if (ctx.lastMove == rr * n + c) hl(s, cx, cy, r * 0.82f)
        }
    }
    override fun tap(x: Float, y: Float) {
        val n = (g as Hex).n; var best = -1; var bd = 1e9f
        for (rr in 0 until n) for (c in 0 until n) { val (cx, cy) = pos(rr, c, n); val d = hypot(x - cx, y - cy); if (d < bd) { bd = d; best = rr * n + c } }
        if (bd < r * 1.05f) ctx.tryMove(best)
    }
}

// ============================================================ Go
class GoView(ctx: Ctx) : GameView(ctx) {
    private var meta = floatArrayOf(0f, 0f, 1f)
    var showTerritory = true
    override fun draw(s: Scene) {
        val gm = g as Go; val n = gm.n
        table(s)
        val f = frame(s, bx, by, bs, bs, bs * 0.03f, C.hex(0x6D4426))
        Tex.wood(s, f[0], f[1], f[2], f[3], C.hex(0xE0B572), 31L, false, 0f, 34)
        val m = f[2] / (n + 0.2f); val x0 = f[0] + f[2] / 2 - m * (n - 1) / 2; val y0 = f[1] + f[3] / 2 - m * (n - 1) / 2
        for (i in 0 until n) { s.line(x0 + i * m, y0, x0 + i * m, y0 + (n - 1) * m, C.alpha(C.BLACK, 0.8f), 1.2f, false); s.line(x0, y0 + i * m, x0 + (n - 1) * m, y0 + i * m, C.alpha(C.BLACK, 0.8f), 1.2f, false) }
        val star = when (n) { 19 -> intArrayOf(3, 9, 15); 13 -> intArrayOf(3, 6, 9); else -> intArrayOf(2, 4, 6) }
        for (a in star) for (b in star) s.circle(x0 + a * m, y0 + b * m, m * 0.11f, C.alpha(C.BLACK, 0.85f))
        var own: IntArray? = null
        if (gm.isOver() && showTerritory) own = gm.ownership(gm.currentDead())
        val dead = if (own != null) gm.currentDead() else null
        for (i in 0 until n * n) { val v = gm.b[i]; val cx = x0 + (i % n) * m; val cy = y0 + (i / n) * m
            if (v >= 0) Piece.goStone(s, cx, cy, m * 0.47f, v == 0, if (dead != null && dead[i]) 0.45f else 1f)
            else if (own != null && own[i] != 0) s.rect(cx - m * 0.17f, cy - m * 0.17f, m * 0.34f, m * 0.34f, C.alpha(if (own[i] > 0) C.BLACK else C.WHITE, 0.8f), 2f)
            if (v < 0 && ctx.isLegal(i) && !gm.isOver()) { }
        }
        if (gm.lastMove >= 0 && gm.lastMove != PASS) { val i = gm.lastMove; s.circle(x0 + (i % n) * m, y0 + (i / n) * m, m * 0.17f, null, C.hex(0xE53935), 2.2f) }
        meta = floatArrayOf(x0, y0, m)
    }
    override fun tap(x: Float, y: Float) { val n = (g as Go).n; val c = ((x - meta[0]) / meta[2]).roundToInt(); val r = ((y - meta[1]) / meta[2]).roundToInt(); if (c in 0 until n && r in 0 until n) ctx.tryMove(r * n + c) }
}

// ============================================================ Nim / Nim invers
class NimView(ctx: Ctx) : GameView(ctx) {
    private var hit = ArrayList<FloatArray>()    // x,y,w,h,row,idx
    override fun draw(s: Scene) {
        val gm = g as Nim
        table(s, 1); hit.clear()
        val rows = gm.h.size; val maxN = gm.start.max()
        val cw = min(W * 0.9f / (maxN + 0.5f), H * 0.9f / (rows * 1.3f)) ; val st = cw * 0.9f
        val y0 = (H - rows * cw * 1.25f) / 2
        for (r in 0 until rows) { val cnt = gm.start[r]; val x0 = (W - cnt * cw) / 2
            for (k in 0 until cnt) { val x = x0 + k * cw + cw * 0.5f; val y = y0 + r * cw * 1.25f + cw * 0.55f
                val alive = k < gm.h[r]
                if (alive) { val sel = sel[0] == r && k >= sel[1] && sel[1] >= 0
                    s.softShadowRect(x - st * 0.12f, y - st * 0.4f, st * 0.24f, st * 0.8f, st * 0.1f, st * 0.1f, 0.4f, st * 0.05f)
                    s.rect(x - st * 0.12f, y - st * 0.4f, st * 0.24f, st * 0.8f, Fill.Lin(x - st * 0.12f, y, x + st * 0.12f, y, intArrayOf(C.hex(0xB68A55), C.hex(0xE6C28A), C.hex(0xA67840))), st * 0.1f, C.alpha(C.BLACK, 0.35f), 1f)
                    s.rect(x - st * 0.14f, y - st * 0.46f, st * 0.28f, st * 0.18f, Fill.Rad(x, y - st * 0.4f, st * 0.25f, intArrayOf(C.hex(0xFF7A59), C.hex(0xB3392E))), st * 0.09f)
                    if (sel) s.rect(x - st * 0.2f, y - st * 0.5f, st * 0.4f, st * 1.0f, null, st * 0.12f, C.hex(0xFFD54F), 3f)
                    hit.add(floatArrayOf(x - cw / 2, y - cw / 2, cw, cw, r.toFloat(), k.toFloat())) }
                else s.circle(x, y + st * 0.35f, st * 0.07f, C.alpha(C.WHITE, 0.12f)) } }
    }
    private var sel = intArrayOf(-1, -1)
    override fun reset() { sel = intArrayOf(-1, -1) }
    override fun tap(x: Float, y: Float) {
        for (h in hit) if (inRect(x, y, h[0], h[1], h[2], h[3])) { val r = h[4].toInt(); val k = h[5].toInt(); val gm = g as Nim
            if (sel[0] == r && sel[1] == k) { val cnt = gm.h[r] - k; if (ctx.tryMove(r * 100 + cnt)) sel = intArrayOf(-1, -1) } else sel = intArrayOf(r, k); return }
    }
}

// ============================================================ Chomp
class ChompView(ctx: Ctx) : GameView(ctx) {
    private var gr = Grid(0f, 0f, 1f, 1f, 1, 1)
    override fun draw(s: Scene) {
        val gm = g as Chomp
        table(s, 2)
        val cw = min(W * 0.92f / gm.cols, H * 0.9f / gm.rows); val w = cw * gm.cols; val h = cw * gm.rows
        gr = Grid((W - w) / 2, (H - h) / 2, w, h, gm.cols, gm.rows)
        s.softShadowRect(gr.x, gr.y, w, h, cw * 0.08f, cw * 0.18f, 0.45f, cw * 0.05f)
        for (r in 0 until gm.rows) for (c in 0 until gm.cols) {
            if (c >= gm.len[r]) continue
            val x = gr.x + c * cw; val y = gr.y + r * cw
            val poison = r == 0 && c == 0
            val base = if (poison) C.hex(0x5F7F3A) else C.hex(0x5B3523)
            s.rect(x + 1.5f, y + 1.5f, cw - 3f, cw - 3f, Fill.Lin(x, y, x + cw, y + cw, intArrayOf(C.light(base, 0.18f), base, C.dark(base, 0.25f))), cw * 0.07f)
            s.rect(x + cw * 0.14f, y + cw * 0.14f, cw * 0.72f, cw * 0.72f, Fill.Lin(x, y, x + cw, y + cw, intArrayOf(C.dark(base, 0.12f), C.light(base, 0.1f))), cw * 0.05f, C.alpha(C.BLACK, 0.2f), 1f)
            s.line(x + cw * 0.18f, y + cw * 0.16f, x + cw * 0.82f, y + cw * 0.16f, C.alpha(C.WHITE, 0.15f), 1.4f)
            if (poison) { s.circle(x + cw / 2, y + cw / 2, cw * 0.2f, C.alpha(C.BLACK, 0.5f)); s.text("✕", x + cw / 2, y + cw * 0.62f, cw * 0.3f, C.hex(0xE8E2C8), 1, true) }
            if (ctx.lastMove == r * 100 + c) s.rect(x + 2f, y + 2f, cw - 4f, cw - 4f, null, cw * 0.07f, C.hex(0xFFD54F), 2.5f)
        }
    }
    override fun tap(x: Float, y: Float) { if (!gr.inside(x, y)) return; ctx.tryMove(gr.row(y) * 100 + gr.col(x)) }
}

// ============================================================ Domineering / Cram
class DominoGridView(ctx: Ctx) : GameView(ctx) {
    private var gr = Grid(0f, 0f, 1f, 1f, 1, 1)
    private var sel = -1
    override fun reset() { sel = -1 }
    override fun draw(s: Scene) {
        val gm = g as Domino2; val n = gm.n
        table(s)
        val f = frame(s, bx, by, bs, bs, bs * 0.04f, C.hex(0x6B4429))
        gr = Grid(f[0], f[1], f[2], f[3], n, n)
        for (r in 0 until n) for (c in 0 until n) s.rect(gr.x + c * gr.cw, gr.y + r * gr.ch, gr.cw, gr.ch, if ((r + c) % 2 == 0) C.hex(0xE9DAB8) else C.hex(0xC9AF7C))
        // piese plasate: reconstruim din b[] perechi — afișăm celule ocupate, colorate după proprietar (aproximăm prin paritate de plasare)
        for (r in 0 until n) for (c in 0 until n) if (gm.b[r * n + c]) {
            val own = owner(r, c); val col = if (own == 0) Pal.TEAL else Pal.TERRA
            s.rect(gr.x + c * gr.cw + 2, gr.y + r * gr.ch + 2, gr.cw - 4, gr.ch - 4, Fill.Lin(0f, gr.y + r * gr.ch, 0f, gr.y + (r + 1) * gr.ch, intArrayOf(C.light(col, 0.25f), C.dark(col, 0.2f))), gr.cw * 0.12f, C.alpha(C.BLACK, 0.35f), 1f) }
        if (sel >= 0) s.rect(gr.x + (sel % n) * gr.cw, gr.y + (sel / n) * gr.ch, gr.cw, gr.ch, null, 2f, C.hex(0xFFD54F), 3f)
        if (!ctx.over) for (m in ctx.legal) { val c0 = (m / 2) % n; val r0 = (m / 2) / n; if (sel in 0 until n * n && (m / 2 == sel || otherCell(m, n) == sel)) { val a = if (m / 2 == sel) otherCell(m, n) else m / 2; dot(s, gr.cx(a % n), gr.cy(a / n), gr.cw * 0.14f) } }
    }
    private val ownerMap = HashMap<Int, Int>()
    private var lastSeen = -1
    private fun owner(r: Int, c: Int): Int { val v = ownerMap[r * 100 + c]; return v ?: 0 }
    private fun otherCell(m: Int, n: Int): Int { val i = m / 2; return if (m % 2 == 0) i + n else i + 1 }
    /** Apelat de gazdă după fiecare mutare pentru a ține culorile pieselor. */
    fun noted(m: Int, player: Int) { val n = (g as Domino2).n; val i = m / 2; val j = otherCell(m, n); ownerMap[(i / n) * 100 + i % n] = player; ownerMap[(j / n) * 100 + j % n] = player }
    override fun tap(x: Float, y: Float) {
        if (!gr.inside(x, y)) return; val n = (g as Domino2).n; val cell = gr.row(y) * n + gr.col(x)
        if (sel >= 0) { for (m in ctx.legal) { if ((m / 2 == sel && otherCell(m, n) == cell) || (m / 2 == cell && otherCell(m, n) == sel)) { sel = -1; ctx.tryMove(m); return } } }
        // o singură piesă posibilă pe celula atinsă?
        val ms = ctx.legal.filter { it / 2 == cell || otherCell(it, n) == cell }
        if (ms.size == 1) { sel = -1; ctx.tryMove(ms[0]) } else if (ms.isNotEmpty()) sel = cell else sel = -1
    }
}

// ============================================================ Breakthrough
class BreakthroughView(ctx: Ctx) : GameView(ctx) {
    private var gr = Grid(0f, 0f, 1f, 1f, 8, 8)
    private var sel = -1
    override fun reset() { sel = -1 }
    override fun draw(s: Scene) {
        table(s)
        val f = frame(s, bx, by, bs, bs, bs * 0.04f, C.hex(0x4E3220))
        gr = Grid(f[0], f[1], f[2], f[3], 8, 8)
        for (r in 0 until 8) for (c in 0 until 8) s.rect(gr.x + c * gr.cw, gr.y + r * gr.ch, gr.cw, gr.ch, if ((r + c) % 2 == 0) C.hex(0xE4D3AF) else C.hex(0x8A6A47))
        val gm = g as Breakthrough
        for (i in 0 until 64) { val v = gm.b[i]; if (v < 0) continue; Piece.checker(s, gr.cx(i % 8), gr.cy(i / 8) - gr.cw * 0.08f, gr.cw * 0.36f, if (v == 0) C.hex(0xE8DCC0) else C.hex(0x3A2F2A), false, sel == i) }
        if (sel >= 0) for (m in ctx.legal) if (m / 64 == sel) dot(s, gr.cx(m % 64 % 8), gr.cy(m % 64 / 8), gr.cw * 0.16f)
        if (ctx.lastMove >= 0) { val a = ctx.lastMove / 64; val b = ctx.lastMove % 64; s.rect(gr.x + (a % 8) * gr.cw, gr.y + (a / 8) * gr.ch, gr.cw, gr.ch, C.alpha(C.hex(0xFFD54F), 0.25f)); s.rect(gr.x + (b % 8) * gr.cw, gr.y + (b / 8) * gr.ch, gr.cw, gr.ch, C.alpha(C.hex(0xFFD54F), 0.3f)) }
    }
    override fun tap(x: Float, y: Float) {
        if (!gr.inside(x, y)) return; val i = gr.row(y) * 8 + gr.col(x)
        if (sel >= 0 && ctx.isLegal(sel * 64 + i)) { val m = sel * 64 + i; sel = -1; ctx.tryMove(m); return }
        sel = if (ctx.legal.any { it / 64 == i }) i else -1
    }
}

// ============================================================ Moară
class MorrisView(ctx: Ctx) : GameView(ctx) {
    private var pts = Array(24) { floatArrayOf(0f, 0f) }
    private var u = 10f
    private var sel = -1
    override fun reset() { sel = -1 }
    override fun draw(s: Scene) {
        val gm = g as Morris
        table(s)
        val f = frame(s, bx, by, bs, bs, bs * 0.035f, C.hex(0x6A4228))
        Tex.wood(s, f[0], f[1], f[2], f[3], C.hex(0xCDA46A), 41L, false, 0f, 30)
        u = f[2] / 7.2f; val cx = f[0] + f[2] / 2; val cy = f[1] + f[3] / 2
        val dxs = intArrayOf(-1, 0, 1, 1, 1, 0, -1, -1); val dys = intArrayOf(-1, -1, -1, 0, 1, 1, 1, 0)
        for (i in 0 until 24) { val ring = i / 8; val k = i % 8; val r = (3 - ring) * u; pts[i] = floatArrayOf(cx + dxs[k] * r, cy + dys[k] * r) }
        for (ring in 0..2) { val r = (3 - ring) * u; s.rect(cx - r, cy - r, 2 * r, 2 * r, null, 0f, C.alpha(C.BLACK, 0.75f), 3f) }
        for (k in intArrayOf(1, 3, 5, 7)) s.line(pts[k][0], pts[k][1], pts[16 + k][0], pts[16 + k][1], C.alpha(C.BLACK, 0.75f), 3f, false)
        for (i in 0 until 24) { s.circle(pts[i][0], pts[i][1], u * 0.12f, C.alpha(C.BLACK, 0.8f)) }
        for (i in 0 until 24) { val v = gm.b[i]; if (v < 0) continue; Piece.checker(s, pts[i][0], pts[i][1] - u * 0.06f, u * 0.38f, if (v == 0) C.hex(0xEADFC4) else C.hex(0x2E2622), false, sel == i || (gm.pending && ctx.isLegal(2500 + i))) }
        if (sel >= 0) for (m in ctx.legal) if (m / 100 == sel) dot(s, pts[m % 100][0], pts[m % 100][1], u * 0.17f)
        if (gm.hand[0] + gm.hand[1] > 0 || true) { // piese rămase în mână
            for (p in 0..1) for (k in 0 until gm.hand[p]) { val x = f[0] + u * 0.4f + k * u * 0.28f; val y = if (p == 0) f[1] + f[3] - u * 0.35f else f[1] + u * 0.35f; Piece.checker(s, x, y, u * 0.2f, if (p == 0) C.hex(0xEADFC4) else C.hex(0x2E2622)) } }
        if (gm.pending) s.text("Elimină o piesă", W / 2, f[1] + f[3] * 0.5f + u * 3.45f, u * 0.38f, C.alpha(C.BLACK, 0.7f), 1, true)
    }
    override fun tap(x: Float, y: Float) {
        val gm = g as Morris; var best = -1; var bd = 1e9f
        for (i in 0 until 24) { val d = hypot(x - pts[i][0], y - pts[i][1]); if (d < bd) { bd = d; best = i } }
        if (bd > u * 0.6f) { sel = -1; return }
        if (gm.pending) { ctx.tryMove(2500 + best); return }
        if (gm.hand[gm.turn] > 0) { ctx.tryMove(2400 + best); return }
        if (sel >= 0 && ctx.isLegal(sel * 100 + best)) { val m = sel * 100 + best; sel = -1; ctx.tryMove(m); return }
        sel = if (ctx.legal.any { it / 100 == best }) best else -1
    }
}

// ============================================================ Mancala (Oware) și Kalah
class OwareView(ctx: Ctx) : GameView(ctx) {
    private val hit = Array(12) { floatArrayOf(0f, 0f, 0f) }
    override fun draw(s: Scene) {
        val gm = g as Oware
        table(s)
        val bw = min(W * 0.96f, H * 0.62f * 3f); val bh = bw * 0.36f; val x0 = (W - bw) / 2; val y0 = (H - bh) / 2
        s.softShadowRect(x0, y0, bw, bh, bh * 0.25f, bh * 0.15f, 0.5f, bh * 0.05f)
        Tex.wood(s, x0, y0, bw, bh, C.hex(0x9B6B3E), 51L, false, bh * 0.2f, 40)
        val pw = bw / 7f; val pr = pw * 0.4f
        pit(s, gm.p, gm.store, x0, y0, bw, bh, pw, pr, true)
    }
    private fun pit(s: Scene, p: IntArray, store: IntArray, x0: Float, y0: Float, bw: Float, bh: Float, pw: Float, pr: Float, oware: Boolean) {
        for (i in 0 until 12) {
            val c = if (i < 6) i else 11 - i; val bottom = i < 6
            val cx = x0 + pw * (1.0f + c + 0.5f) - pw * 0.0f; val cy = y0 + (if (bottom) bh * 0.7f else bh * 0.3f)
            hit[i][0] = cx; hit[i][1] = cy; hit[i][2] = pr
            Seeds.pit(s, cx, cy, pr, p[i], i * 31L + 5)
            if (ctx.isLegal(i)) s.circle(cx, cy, pr * 1.12f, null, C.alpha(C.hex(0xFFD54F), 0.8f), 2.5f)
            if (ctx.lastMove == i) s.circle(cx, cy, pr * 1.18f, null, C.alpha(C.WHITE, 0.55f), 2f)
            s.text(p[i].toString(), cx, if (bottom) cy + pr * 1.7f else cy - pr * 1.35f, pr * 0.5f, C.alpha(C.WHITE, 0.85f), 1, true)
        }
        // magazii: jucător 0 în dreapta (după groapa 5), jucător 1 în stânga
        for (pl in 0..1) { val cx = if (pl == 0) x0 + bw - pw * 0.5f else x0 + pw * 0.5f; Seeds.store(s, cx, y0 + bh / 2, pw * 0.38f, bh * 0.38f, store[pl], pl * 17L + 3); s.text(store[pl].toString(), cx, if (pl == 0) y0 + bh * 0.97f else y0 + bh * 0.09f, pr * 0.55f, C.alpha(C.WHITE, 0.9f), 1, true) }
    }
    override fun tap(x: Float, y: Float) { for (i in 0 until 12) if (hypot(x - hit[i][0], y - hit[i][1]) < hit[i][2] * 1.25f) { ctx.tryMove(i); return } }
}

class KalahView(ctx: Ctx) : GameView(ctx) {
    private val hit = Array(12) { floatArrayOf(0f, 0f, 0f) }
    override fun draw(s: Scene) {
        val gm = g as Kalah
        table(s)
        val bw = min(W * 0.96f, H * 0.62f * 3f); val bh = bw * 0.36f; val x0 = (W - bw) / 2; val y0 = (H - bh) / 2
        s.softShadowRect(x0, y0, bw, bh, bh * 0.25f, bh * 0.15f, 0.5f, bh * 0.05f)
        Tex.wood(s, x0, y0, bw, bh, C.hex(0x8A5B33), 61L, false, bh * 0.2f, 40)
        val pw = bw / 8f; val pr = pw * 0.4f
        for (pl in 0..1) for (c in 0 until 6) {
            val cx = x0 + pw * (1.5f + c) ; val cy = y0 + (if (pl == 0) bh * 0.7f else bh * 0.3f)
            // jucătorul 1: gropi numerotate de la dreapta la stânga (sensul de semănare)
            val px = if (pl == 0) cx else x0 + bw - pw * (1.5f + c)
            val idx = pl * 6 + c; hit[idx][0] = px; hit[idx][1] = cy; hit[idx][2] = pr
            Seeds.pit(s, px, cy, pr, gm.p[pl][c], idx * 29L + 7)
            if (pl == gm.turn && ctx.isLegal(c)) s.circle(px, cy, pr * 1.12f, null, C.alpha(C.hex(0xFFD54F), 0.8f), 2.5f)
            s.text(gm.p[pl][c].toString(), px, if (pl == 0) cy + pr * 1.7f else cy - pr * 1.35f, pr * 0.5f, C.alpha(C.WHITE, 0.85f), 1, true)
        }
        for (pl in 0..1) { val cx = if (pl == 0) x0 + bw - pw * 0.55f else x0 + pw * 0.55f; Seeds.store(s, cx, y0 + bh / 2, pw * 0.4f, bh * 0.4f, gm.store[pl], pl * 13L + 9); s.text(gm.store[pl].toString(), cx, if (pl == 0) y0 + bh * 0.97f else y0 + bh * 0.09f, pr * 0.55f, C.alpha(C.WHITE, 0.9f), 1, true) }
    }
    override fun tap(x: Float, y: Float) { val gm = g as Kalah; for (c in 0 until 6) { val idx = gm.turn * 6 + c; if (hypot(x - hit[idx][0], y - hit[idx][1]) < hit[idx][2] * 1.25f) { ctx.tryMove(c); return } } }
}

object Seeds {
    private val cols = intArrayOf(C.hex(0xE8DCC0), C.hex(0xC25A3C), C.hex(0x4F7F9E), C.hex(0x7A9E5A), C.hex(0xD6A53A))
    fun pit(s: Scene, cx: Float, cy: Float, r: Float, n: Int, seed: Long) {
        s.circle(cx, cy, r * 1.06f, C.alpha(C.WHITE, 0.18f))
        s.circle(cx, cy, r, Fill.Rad(cx, cy - r * 0.35f, r * 1.3f, intArrayOf(C.hex(0x2A1A10), C.hex(0x5B3A20)), floatArrayOf(0f, 1f)))
        s.circle(cx, cy, r, null, C.alpha(C.BLACK, 0.5f), 2f)
        val no = Noise(seed + n)
        for (k in 0 until min(n, 28)) { val a = no.range(0f, 6.28f); val d = sqrt(no.next()) * r * 0.62f; val x = cx + cos(a) * d; val y = cy + sin(a) * d; val col = cols[(k + seed.toInt()) % cols.size]
            s.circle(x + 1.5f, y + 2f, r * 0.15f, C.alpha(C.BLACK, 0.35f)); s.circle(x, y, r * 0.15f, Fill.Rad(x - r * 0.04f, y - r * 0.05f, r * 0.2f, intArrayOf(C.light(col, 0.55f), col, C.dark(col, 0.3f)), floatArrayOf(0f, 0.5f, 1f))) }
    }
    fun store(s: Scene, cx: Float, cy: Float, rx: Float, ry: Float, n: Int, seed: Long) {
        s.oval(cx, cy, rx * 1.05f, ry * 1.05f, Fill.Solid(C.alpha(C.WHITE, 0.15f)))
        s.oval(cx, cy, rx, ry, Fill.Rad(cx, cy - ry * 0.3f, ry * 1.3f, intArrayOf(C.hex(0x2A1A10), C.hex(0x5B3A20))), C.alpha(C.BLACK, 0.5f), 2f)
        val no = Noise(seed + n)
        for (k in 0 until min(n, 40)) { val x = cx + (no.next() - 0.5f) * rx * 1.3f; val y = cy + (no.next() - 0.5f) * ry * 1.5f; val col = cols[k % cols.size]
            s.circle(x + 1.2f, y + 1.8f, rx * 0.12f, C.alpha(C.BLACK, 0.35f)); s.circle(x, y, rx * 0.12f, Fill.Rad(x - 1f, y - 1f, rx * 0.16f, intArrayOf(C.light(col, 0.55f), col, C.dark(col, 0.3f)), floatArrayOf(0f, 0.5f, 1f))) }
    }
}

// ============================================================ Quarto
class QuartoView(ctx: Ctx) : GameView(ctx) {
    private var gr = Grid(0f, 0f, 1f, 1f, 4, 4)
    private val trayHit = Array(16) { floatArrayOf(0f, 0f, 0f, 0f) }
    /** Piesa p: bit0 înaltă, bit1 închisă la culoare, bit2 pătrată, bit3 cu gaură. */
    private fun pieceArt(s: Scene, p: Int, cx: Float, cy: Float, u: Float, glow: Boolean = false) {
        val tall = p and 1 == 1; val dark = (p shr 1) and 1 == 1; val square = (p shr 2) and 1 == 1; val hollow = (p shr 3) and 1 == 1
        val col = if (dark) C.hex(0x6B3F22) else C.hex(0xE3C48E); val h = if (tall) u * 0.95f else u * 0.55f; val w = u * 0.68f
        s.softShadowOval(cx, cy + u * 0.05f, w * 0.5f, w * 0.2f, u * 0.1f, 0.45f)
        if (square) { s.rect(cx - w / 2, cy - h, w, h, Fill.Lin(cx - w / 2, cy, cx + w / 2, cy, intArrayOf(C.dark(col, 0.25f), C.light(col, 0.2f), C.dark(col, 0.3f)), floatArrayOf(0f, 0.4f, 1f)), u * 0.04f, C.alpha(C.BLACK, 0.4f), 1f)
            s.rect(cx - w / 2, cy - h - u * 0.1f, w, u * 0.14f, Fill.Solid(C.light(col, 0.2f)), u * 0.04f, C.alpha(C.BLACK, 0.35f), 1f)
            if (hollow) s.rect(cx - w * 0.28f, cy - h - u * 0.08f, w * 0.56f, u * 0.1f, C.dark(col, 0.6f), u * 0.03f) }
        else { s.rect(cx - w / 2, cy - h, w, h, Fill.Lin(cx - w / 2, cy, cx + w / 2, cy, intArrayOf(C.dark(col, 0.25f), C.light(col, 0.25f), C.dark(col, 0.3f)), floatArrayOf(0f, 0.4f, 1f)), w * 0.12f, C.alpha(C.BLACK, 0.4f), 1f)
            s.oval(cx, cy - h, w / 2, u * 0.12f, Fill.Solid(C.light(col, 0.2f)), C.alpha(C.BLACK, 0.35f), 1f)
            if (hollow) s.oval(cx, cy - h, w * 0.28f, u * 0.07f, Fill.Solid(C.dark(col, 0.6f))) }
        if (glow) s.rect(cx - w * 0.62f, cy - h - u * 0.16f, w * 1.24f, h + u * 0.25f, null, u * 0.06f, C.hex(0xFFD54F), 3f)
    }
    override fun draw(s: Scene) {
        val gm = g as Quarto
        table(s)
        val land = W > H * 1.15f
        val sz = if (land) min(H * 0.9f, W * 0.5f) else min(W * 0.92f, H * 0.5f)
        val bx0 = if (land) W * 0.04f else (W - sz) / 2; val by0 = if (land) (H - sz) / 2 else H * 0.03f
        val f = frame(s, bx0, by0, sz, sz, sz * 0.04f, C.hex(0x5C3A20)); Tex.leather(s, f[0], f[1], f[2], f[3], C.hex(0x3B4A3F), 8L)
        gr = Grid(f[0], f[1], f[2], f[3], 4, 4)
        for (i in 0..4) { s.line(gr.x + i * gr.cw, gr.y, gr.x + i * gr.cw, gr.y + gr.h, C.alpha(C.WHITE, 0.25f), 1.5f); s.line(gr.x, gr.y + i * gr.ch, gr.x + gr.w, gr.y + i * gr.ch, C.alpha(C.WHITE, 0.25f), 1.5f) }
        for (i in 0 until 16) { val cx = gr.cx(i % 4); val cy = gr.cy(i / 4)
            if (gm.b[i] >= 0) pieceArt(s, gm.b[i], cx, cy + gr.ch * 0.3f, gr.cw * 0.9f) else if (gm.placing && ctx.isLegal(i)) dot(s, cx, cy, gr.cw * 0.09f, C.hex(0xFFD54F)) }
        // rezerva de piese
        val tx = if (land) bx0 + sz + W * 0.04f else W * 0.04f; val ty = if (land) H * 0.06f else by0 + sz + H * 0.03f
        val tw = if (land) W - tx - W * 0.03f else W * 0.92f; val th = if (land) H * 0.88f else H - ty - H * 0.02f
        s.rect(tx, ty, tw, th, C.alpha(C.BLACK, 0.3f), 14f)
        val cols = 8; val rows = 2
        val cwd = tw / (if (land) 4 else cols); val chd = th / (if (land) 4 else rows)
        for (p in 0 until 16) { val c = if (land) p % 4 else p % cols; val r = if (land) p / 4 else p / cols; val cx = tx + (c + 0.5f) * cwd; val cy = ty + (r + 0.8f) * chd
            trayHit[p][0] = tx + c * cwd; trayHit[p][1] = ty + r * chd; trayHit[p][2] = cwd; trayHit[p][3] = chd
            if (!gm.used[p]) pieceArt(s, p, cx, cy, min(cwd, chd) * 0.95f, !gm.placing && ctx.isLegal(100 + p) && false) }
        if (gm.placing && gm.given >= 0) { s.text("Piesa de plasat", tx + tw / 2, ty - 6f, min(cwd, chd) * 0.22f, C.alpha(C.WHITE, 0.8f), 1, true) }
    }
    override fun tap(x: Float, y: Float) {
        val gm = g as Quarto
        if (gm.placing) { if (gr.inside(x, y)) ctx.tryMove(gr.row(y) * 4 + gr.col(x)) }
        else for (p in 0 until 16) if (inRect(x, y, trayHit[p][0], trayHit[p][1], trayHit[p][2], trayHit[p][3]) && ctx.isLegal(100 + p)) { ctx.tryMove(100 + p); return }
    }
}

// ============================================================ Dots and Boxes
class DotsView(ctx: Ctx) : GameView(ctx) {
    private var ox = 0f; private var oy = 0f; private var m = 10f
    override fun draw(s: Scene) {
        val gm = g as DotsBoxes; val w = gm.w; val h = gm.h
        table(s, 2)
        m = min(W * 0.86f / w, H * 0.86f / h); ox = (W - m * w) / 2; oy = (H - m * h) / 2
        s.rect(ox - m * 0.35f, oy - m * 0.35f, m * w + m * 0.7f, m * h + m * 0.7f, Fill.Solid(C.hex(0xF3ECDC)), m * 0.2f)
        for (r in 0 until h) for (c in 0 until w) { val o = gm.owner[r * w + c]; if (o >= 0) { val col = if (o == 0) Pal.TEAL else Pal.TERRA; s.rect(ox + c * m + m * 0.12f, oy + r * m + m * 0.12f, m * 0.76f, m * 0.76f, Fill.Lin(0f, oy + r * m, 0f, oy + (r + 1) * m, intArrayOf(C.light(col, 0.3f), C.dark(col, 0.1f))), m * 0.12f)
            s.text(if (o == 0) "A" else "B", ox + (c + 0.5f) * m, oy + (r + 0.66f) * m, m * 0.4f, C.alpha(C.WHITE, 0.85f), 1, true) } }
        for (e in 0 until gm.nE) { val (x1, y1, x2, y2) = edge(e, w, gm.nH); val taken = gm.e[e]
            if (taken) { s.line(x1, y1, x2, y2, C.hex(0x3A3028), m * 0.1f); } else s.line(x1, y1, x2, y2, C.alpha(C.BLACK, 0.12f), m * 0.04f)
            if (ctx.lastMove == e) s.line(x1, y1, x2, y2, C.hex(0xFFB300), m * 0.1f) }
        for (r in 0..h) for (c in 0..w) s.circle(ox + c * m, oy + r * m, m * 0.085f, Fill.Rad(ox + c * m - 2f, oy + r * m - 2f, m * 0.12f, intArrayOf(C.hex(0x6A5A48), C.hex(0x2A2218))))
    }
    private fun edge(e: Int, w: Int, nH: Int): FloatArray = if (e < nH) { val r = e / w; val c = e % w; floatArrayOf(ox + c * m, oy + r * m, ox + (c + 1) * m, oy + r * m) } else { val k = e - nH; val r = k / (w + 1); val c = k % (w + 1); floatArrayOf(ox + c * m, oy + r * m, ox + c * m, oy + (r + 1) * m) }
    private operator fun FloatArray.component4() = this[3]
    override fun tap(x: Float, y: Float) {
        val gm = g as DotsBoxes; var best = -1; var bd = 1e9f
        for (e in 0 until gm.nE) { if (gm.e[e]) continue; val a = edge(e, gm.w, gm.nH); val d = distSeg(x, y, a[0], a[1], a[2], a[3]); if (d < bd) { bd = d; best = e } }
        if (best >= 0 && bd < m * 0.4f) ctx.tryMove(best)
    }
    private fun distSeg(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float { val ex = x2 - x1; val ey = y2 - y1; val l2 = ex * ex + ey * ey; var t = ((px - x1) * ex + (py - y1) * ey) / l2; t = t.coerceIn(0f, 1f); return hypot(px - (x1 + ex * t), py - (y1 + ey * t)) }
}

// ============================================================ SOS
class SosView(ctx: Ctx) : GameView(ctx) {
    private var gr = Grid(0f, 0f, 1f, 1f, 7, 7)
    var letter = 0
    private var btn = floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    override fun draw(s: Scene) {
        val gm = g as Sos; val n = gm.n
        table(s)
        val sz = min(W * 0.94f, H * 0.82f); val bx0 = (W - sz) / 2; val by0 = H * 0.03f
        val f = frame(s, bx0, by0, sz, sz, sz * 0.035f, C.hex(0x69442A)); Tex.marble(s, f[0], f[1], f[2], f[3], C.hex(0xEDE5D2), 5L)
        gr = Grid(f[0], f[1], f[2], f[3], n, n)
        for (i in 0..n) { s.line(gr.x + i * gr.cw, gr.y, gr.x + i * gr.cw, gr.y + gr.h, C.alpha(C.BLACK, 0.35f), 1.4f); s.line(gr.x, gr.y + i * gr.ch, gr.x + gr.w, gr.y + i * gr.ch, C.alpha(C.BLACK, 0.35f), 1.4f) }
        for (i in 0 until n * n) { val v = gm.b[i]; if (v < 0) continue; s.text(if (v == 0) "S" else "O", gr.cx(i % n), gr.cy(i / n) + gr.ch * 0.22f, gr.ch * 0.62f, C.hex(0x35312C), 1, true)
            if (ctx.lastMove / 2 == i) s.rect(gr.x + (i % n) * gr.cw + 3, gr.y + (i / n) * gr.ch + 3, gr.cw - 6, gr.ch - 6, null, 6f, C.hex(0xFFB300), 2.5f) }
        for (k in 0..1) { val x = W / 2 - sz * 0.22f + k * sz * 0.26f; val y = by0 + sz + (H - by0 - sz) * 0.15f; val bw = sz * 0.2f; val bh = (H - by0 - sz) * 0.6f
            btn[k * 4] = x; btn[k * 4 + 1] = y; btn[k * 4 + 2] = bw; btn[k * 4 + 3] = bh
            s.rect(x, y, bw, bh, if (letter == k) Pal.SAGE else C.hex(0xE7E0D0), bh * 0.25f, if (letter == k) C.hex(0xFFD54F) else C.alpha(C.BLACK, 0.2f), 2f)
            s.text(if (k == 0) "S" else "O", x + bw / 2, y + bh * 0.68f, bh * 0.55f, if (letter == k) C.WHITE else C.hex(0x35312C), 1, true) }
    }
    override fun tap(x: Float, y: Float) {
        for (k in 0..1) if (inRect(x, y, btn[k * 4], btn[k * 4 + 1], btn[k * 4 + 2], btn[k * 4 + 3])) { letter = k; return }
        val n = (g as Sos).n; if (gr.inside(x, y)) ctx.tryMove((gr.row(y) * n + gr.col(x)) * 2 + letter)
    }
}

// ============================================================ Șahul cailor (Knight duel) și Isolation
class CaiView(ctx: Ctx) : GameView(ctx) {
    private var gr = Grid(0f, 0f, 1f, 1f, 8, 8)
    override fun draw(s: Scene) {
        val gm = g as KnightDuel
        table(s)
        val f = frame(s, bx, by, bs, bs, bs * 0.04f, C.hex(0x5B3A22)); gr = Grid(f[0], f[1], f[2], f[3], 8, 8)
        for (r in 0 until 8) for (c in 0 until 8) { val i = r * 8 + c; s.rect(gr.x + c * gr.cw, gr.y + r * gr.ch, gr.cw, gr.ch, if ((r + c) % 2 == 0) C.hex(0xE8D9B5) else C.hex(0x9C7A52))
            if (gm.blocked[i] && gm.pos[0] != i && gm.pos[1] != i) { s.rect(gr.x + c * gr.cw + 3, gr.y + r * gr.ch + 3, gr.cw - 6, gr.ch - 6, Fill.Rad(gr.cx(c), gr.cy(r), gr.cw * 0.7f, intArrayOf(C.hex(0x3C3C3C), C.hex(0x151515))), 5f); s.line(gr.cx(c) - gr.cw * 0.25f, gr.cy(r) - gr.cw * 0.25f, gr.cx(c) + gr.cw * 0.25f, gr.cy(r) + gr.cw * 0.25f, C.alpha(C.WHITE, 0.2f), 2f) } }
        for (p in 0..1) Piece.chess(s, 2, p == 0, gr.cx(gm.pos[p] % 8), gr.cy(gm.pos[p] / 8) + gr.ch * 0.4f, gr.cw)
        for (m in ctx.legal) dot(s, gr.cx(m % 8), gr.cy(m / 8), gr.cw * 0.16f)
    }
    override fun tap(x: Float, y: Float) { if (gr.inside(x, y)) ctx.tryMove(gr.row(y) * 8 + gr.col(x)) }
}

class IsolationView(ctx: Ctx) : GameView(ctx) {
    private var gr = Grid(0f, 0f, 1f, 1f, 7, 7)
    override fun draw(s: Scene) {
        val gm = g as Isolation; val n = gm.n
        table(s)
        val f = frame(s, bx, by, bs, bs, bs * 0.04f, C.hex(0x4B3320)); gr = Grid(f[0], f[1], f[2], f[3], n, n)
        for (r in 0 until n) for (c in 0 until n) { val i = r * n + c; if (gm.blocked[i] && gm.pos[0] != i && gm.pos[1] != i) { s.rect(gr.x + c * gr.cw, gr.y + r * gr.ch, gr.cw, gr.ch, Fill.Solid(C.hex(0x22201E))); s.rect(gr.x + c * gr.cw + 3, gr.y + r * gr.ch + 3, gr.cw - 6, gr.ch - 6, null, 4f, C.alpha(C.WHITE, 0.08f), 1f) }
            else s.rect(gr.x + c * gr.cw, gr.y + r * gr.ch, gr.cw, gr.ch, if ((r + c) % 2 == 0) C.hex(0xDFD2B2) else C.hex(0xB69B6F)) }
        for (p in 0..1) { val cx = gr.cx(gm.pos[p] % n); val cy = gr.cy(gm.pos[p] / n); Piece.checker(s, cx, cy - gr.cw * 0.05f, gr.cw * 0.34f, if (p == 0) Pal.TEAL else Pal.TERRA); s.text(if (p == 0) "A" else "B", cx, cy + gr.cw * 0.08f, gr.cw * 0.3f, C.WHITE, 1, true) }
        for (m in ctx.legal) { val t = if (m >= 10000) m - 10000 else m % 100; if (m >= 10000) { s.rect(gr.x + (t % n) * gr.cw + 4, gr.y + (t / n) * gr.ch + 4, gr.cw - 8, gr.ch - 8, null, 6f, C.alpha(C.hex(0xE53935), 0.55f), 2f) } else dot(s, gr.cx(t % n), gr.cy(t / n), gr.cw * 0.12f) }
        if (gm.removing && !ctx.over) s.text("Elimină un pătrat", W / 2, by + bs + 0f, bs * 0.03f, C.alpha(C.WHITE, 0.8f), 1, true)
    }
    override fun tap(x: Float, y: Float) {
        if (!gr.inside(x, y)) return; val gm = g as Isolation; val n = gm.n; val i = gr.row(y) * n + gr.col(x)
        if (gm.removing) ctx.tryMove(10000 + i) else for (m in ctx.legal) if (m % 100 == i) { ctx.tryMove(m); return }
    }
}
