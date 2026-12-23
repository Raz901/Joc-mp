package ro.stanescus.duogames

import kotlin.math.hypot
import kotlin.math.min

/** Bucla (Slitherlink): atingi o muchie între două puncte. Corect = linie în culoarea ta; greșit = ✕ și pierzi rândul. */
class BuclaView(ctx: Ctx) : GameView(ctx) {
    private var ox = 0f; private var oy = 0f; private var m = 10f
    private fun ends(e: Int, w: Int, nH: Int): FloatArray =
        if (e < nH) { val r = e / w; val c = e % w; floatArrayOf(ox + c * m, oy + r * m, ox + (c + 1) * m, oy + r * m) }
        else { val k = e - nH; val r = k / (w + 1); val c = k % (w + 1); floatArrayOf(ox + c * m, oy + r * m, ox + c * m, oy + (r + 1) * m) }
    private fun colorOf(p: Int) = if (p == 0) Pal.TEAL else Pal.TERRA

    override fun draw(s: Scene) {
        val gm = g as Bucla; val w = gm.w; val h = gm.h
        table(s, 2)
        // antet cu punctele
        val hy = H * 0.07f; val sz = min(W, H) * 0.05f
        for (p in 0..1) {
            val x = W * (if (p == 0) 0.27f else 0.73f); val on = gm.turn == p && gm.winner == ONGOING
            s.rect(x - W * 0.21f, hy - sz * 1.15f, W * 0.42f, sz * 1.9f, if (on) C.alpha(colorOf(p), 0.9f) else C.alpha(C.BLACK, 0.25f), sz * 0.6f)
            s.text(ctx.names[p].take(10) + "  " + gm.score[p], x, hy + sz * 0.1f, sz * 0.95f, C.WHITE, 1, true)
        }
        m = min(W * 0.88f / w, H * 0.78f / h); ox = (W - m * w) / 2; oy = H * 0.14f + (H * 0.84f - m * h) / 2
        s.rect(ox - m * 0.5f, oy - m * 0.5f, m * w + m, m * h + m, Fill.Solid(C.hex(0xF3ECDC)), m * 0.25f)
        // indicii
        for (r in 0 until h) for (c in 0 until w) {
            val k = gm.puzzle.clue[r * w + c]; if (k < 0) continue
            val have = intArrayOf(Slither.top(w, r, c), Slither.bottom(w, r, c), Slither.left(w, h, r, c), Slither.right(w, h, r, c)).count { gm.st[it] == 1 || gm.st[it] == 2 }
            s.text("$k", ox + (c + 0.5f) * m, oy + (r + 0.5f) * m + m * 0.18f, m * 0.5f, if (have == k) C.alpha(Pal.SAGE, 0.9f) else C.hex(0x3A3028), 1, true)
        }
        // muchii
        for (e in 0 until gm.nE) {
            val a = ends(e, w, gm.nH); val v = gm.st[e]
            when (v) {
                1, 2 -> s.line(a[0], a[1], a[2], a[3], colorOf(v - 1), m * 0.13f)
                3, 4 -> { val cx = (a[0] + a[2]) / 2; val cy = (a[1] + a[3]) / 2; val d = m * 0.11f; val col = C.alpha(colorOf(v - 3), 0.8f)
                    s.line(cx - d, cy - d, cx + d, cy + d, col, m * 0.05f); s.line(cx - d, cy + d, cx + d, cy - d, col, m * 0.05f) }
                else -> s.line(a[0], a[1], a[2], a[3], C.alpha(C.BLACK, 0.06f), m * 0.03f)
            }
            if (ctx.lastMove == e) s.line(a[0], a[1], a[2], a[3], C.alpha(C.hex(0xFFB300), 0.55f), m * 0.2f)
        }
        for (r in 0..h) for (c in 0..w) s.circle(ox + c * m, oy + r * m, m * 0.075f, C.hex(0x4A4034))
    }

    override fun tap(x: Float, y: Float) {
        val gm = g as Bucla; var best = -1; var bd = 1e9f
        for (e in 0 until gm.nE) { if (gm.st[e] != 0) continue; val a = ends(e, gm.w, gm.nH); val d = distSeg(x, y, a[0], a[1], a[2], a[3]); if (d < bd) { bd = d; best = e } }
        if (best >= 0 && bd < m * 0.42f) ctx.tryMove(best)
    }
    private fun distSeg(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float { val ex = x2 - x1; val ey = y2 - y1; val l2 = ex * ex + ey * ey; val t = (((px - x1) * ex + (py - y1) * ey) / l2).coerceIn(0f, 1f); return hypot(px - (x1 + ex * t), py - (y1 + ey * t)) }
}
