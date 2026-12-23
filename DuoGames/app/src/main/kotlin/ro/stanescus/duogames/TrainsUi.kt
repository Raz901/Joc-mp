package ro.stanescus.duogames

import kotlin.math.hypot
import kotlin.math.min

/** Trasee feroviare: harta României, cărți de vagoane, bilete. Atingi o rută ca s-o ocupi, sau o carte ca s-o tragi. */
class TrainsView(ctx: Ctx) : GameView(ctx) {
    private val cardCol = intArrayOf(C.hex(0xC0392B), C.hex(0x2F6DB5), C.hex(0x3E8E41), C.hex(0xE0B72E), C.hex(0x3A3A3A), C.hex(0x8E5BB5))
    private val cardName = arrayOf("roșu", "albastru", "verde", "galben", "negru", "loco")
    private var mx = 0f; private var my = 0f; private var mw = 1f; private var mh = 1f
    private val faceR = Array(5) { FloatArray(4) }
    private var deckR = FloatArray(4); private var tickR = FloatArray(4)
    private fun cx(i: Int) = mx + TrMap.pos[i].first * mw
    private fun cy(i: Int) = my + TrMap.pos[i].second * mh
    private fun colorOf(p: Int) = if (p == 0) Pal.TEAL else Pal.TERRA
    private fun inR(r: FloatArray, x: Float, y: Float) = x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3]

    private fun me(gm: Trains): Int { val v = ctx.viewer(); return if (v == 0 || v == 1) v else if (gm.winner != ONGOING) 0 else gm.turn }

    private fun card(s: Scene, x: Float, y: Float, w: Float, h: Float, c: Int, label: String? = null) {
        s.rect(x, y, w, h, Fill.Lin(0f, y, 0f, y + h, intArrayOf(C.light(cardCol[c], 0.25f), C.dark(cardCol[c], 0.12f))), h * 0.14f, C.alpha(C.BLACK, 0.45f), 1.5f)
        s.text(if (c == 5) "★" else "", x + w / 2, y + h * 0.66f, h * 0.5f, C.WHITE, 1, true)
        if (label != null) s.text(label, x + w / 2, y + h * 0.68f, h * 0.5f, C.WHITE, 1, true)
    }

    override fun draw(s: Scene) {
        val gm = g as Trains; val who = me(gm)
        table(s, 1)
        val hdrH = H * 0.07f
        for (p in 0..1) {
            val x = W * (if (p == 0) 0.02f else 0.51f); val on = gm.turn == p && gm.winner == ONGOING
            s.rect(x, H * 0.008f, W * 0.47f, hdrH, if (on) C.alpha(colorOf(p), 0.92f) else C.alpha(C.BLACK, 0.3f), hdrH * 0.4f)
            s.text(ctx.names[p].take(9) + " · " + gm.rp[p], x + W * 0.235f, H * 0.008f + hdrH * 0.46f, hdrH * 0.4f, C.WHITE, 1, true)
            s.text("🚂 ${gm.trains[p]}  🂠 ${gm.hand[p].sum()}  🎫 ${gm.tickets[p].size}", x + W * 0.235f, H * 0.008f + hdrH * 0.86f, hdrH * 0.3f, C.alpha(C.WHITE, 0.9f), 1, false)
        }
        mx = W * 0.07f; my = H * 0.105f; mw = W * 0.86f; mh = H * 0.47f
        s.rect(W * 0.02f, H * 0.088f, W * 0.96f, H * 0.5f, Fill.Solid(C.hex(0xEADFC4)), W * 0.03f)
        val car = min(W, H) * 0.017f
        // rute
        for ((ri, rt) in TrMap.routes.withIndex()) {
            val x1 = cx(rt.a); val y1 = cy(rt.a); val x2 = cx(rt.b); val y2 = cy(rt.b); val o = gm.owner[ri]
            for (k in 0 until rt.len) {
                val t0 = (k + 0.12f) / rt.len; val t1 = (k + 0.88f) / rt.len
                val ax = x1 + (x2 - x1) * t0; val ay = y1 + (y2 - y1) * t0; val bx = x1 + (x2 - x1) * t1; val by = y1 + (y2 - y1) * t1
                if (o >= 0) { s.line(ax, ay, bx, by, C.dark(colorOf(o), 0.3f), car * 2.2f); s.line(ax, ay, bx, by, colorOf(o), car * 1.6f) }
                else { s.line(ax, ay, bx, by, C.alpha(C.BLACK, 0.5f), car * 1.9f); s.line(ax, ay, bx, by, if (rt.col < 0) C.hex(0xC9C2B0) else cardCol[rt.col], car * 1.4f) }
            }
            if (ctx.lastMove >= 100 && (ctx.lastMove - 100) / 5 == ri) s.line(x1, y1, x2, y2, C.alpha(C.hex(0xFFB300), 0.5f), car * 3f)
        }
        for (i in TrMap.names.indices) {
            s.circle(cx(i), cy(i), car * 1.5f, C.hex(0x2E2A24)); s.circle(cx(i), cy(i), car * 1.0f, C.hex(0xF6F0E1))
            s.text(TrMap.names[i], cx(i), cy(i) - car * 1.9f, min(W, H) * 0.026f, C.hex(0x3A3028), 1, true)
        }
        // cărți vizibile + pachet
        val cw = W * 0.135f; val chh = H * 0.095f; val gap = W * 0.012f; val y0 = H * 0.605f
        var x = W * 0.02f
        deckR = floatArrayOf(x, y0, cw, chh)
        s.rect(x, y0, cw, chh, Fill.Solid(C.hex(0x35506B)), chh * 0.14f, C.alpha(C.BLACK, 0.5f), 1.5f)
        s.text("${gm.deck.size + gm.discard.size}", x + cw / 2, y0 + chh * 0.62f, chh * 0.42f, C.WHITE, 1, true)
        for (i in 0..4) {
            x += cw + gap; faceR[i] = floatArrayOf(x, y0, cw, chh)
            if (gm.face[i] >= 0) card(s, x, y0, cw, chh, gm.face[i]) else s.rect(x, y0, cw, chh, null, chh * 0.14f, C.alpha(C.WHITE, 0.3f), 1.5f)
        }
        // bilet nou
        tickR = floatArrayOf(W * 0.02f, H * 0.715f, W * 0.2f, H * 0.045f)
        s.rect(tickR[0], tickR[1], tickR[2], tickR[3], if (gm.ticketDeck.isNotEmpty() && ctx.isLegal(90)) Pal.GOLD else C.alpha(C.BLACK, 0.3f), tickR[3] * 0.4f)
        s.text("+ bilet", tickR[0] + tickR[2] / 2, tickR[1] + tickR[3] * 0.68f, tickR[3] * 0.5f, if (ctx.isLegal(90)) C.hex(0x2A2218) else C.alpha(C.WHITE, 0.6f), 1, true)
        // mâna mea
        val hy = H * 0.775f; val hw = W * 0.135f; val hh = H * 0.085f
        for (c in 0..5) { val hx = W * 0.02f + c * (hw + gap); val n = gm.hand[who][c]
            card(s, hx, hy, hw, hh, c, null); s.text("$n", hx + hw / 2, hy + hh * 0.72f, hh * 0.55f, C.WHITE, 1, true)
            if (n == 0) s.rect(hx, hy, hw, hh, C.alpha(C.BLACK, 0.45f), hh * 0.14f) }
        // bilete
        val fs = min(H * 0.027f, W * 0.043f); var ty = H * 0.885f
        val tl = gm.tickets[who]
        for (k in 0 until min(tl.size, 4)) {
            val t = TrMap.ticketPool[tl[k]]; val done = gm.ticketDone(who, tl[k])
            s.text((if (done) "✓ " else "• ") + TrMap.names[t[0]] + " – " + TrMap.names[t[1]] + "  " + t[2], W * 0.03f, ty, fs, if (done) C.hex(0x9BD39F) else C.WHITE, 0, done); ty += fs * 1.25f
        }
        if (tl.size > 4) s.text("+ ${tl.size - 4} bilete", W * 0.03f, ty, fs, C.alpha(C.WHITE, 0.7f), 0, false)
        if (gm.closing >= 0 && gm.winner == ONGOING) s.text("Ultima rundă!", W * 0.98f, H * 0.742f, fs * 1.1f, Pal.GOLD, 2, true)
    }

    override fun tap(x: Float, y: Float) {
        val gm = g as Trains
        for (i in 0..4) if (inR(faceR[i], x, y)) { ctx.tryMove(i); return }
        if (inR(deckR, x, y)) { ctx.tryMove(5); return }
        if (inR(tickR, x, y)) { ctx.tryMove(90); return }
        var best = -1; var bd = 1e9f
        for ((ri, rt) in TrMap.routes.withIndex()) { val d = seg(x, y, cx(rt.a), cy(rt.a), cx(rt.b), cy(rt.b)); if (d < bd) { bd = d; best = ri } }
        if (best >= 0 && bd < min(W, H) * 0.035f) {
            var bc = -1; var bn = -1
            for (c in 0..4) if (ctx.isLegal(gm.claimMove(best, c)) && gm.hand[gm.turn][c] > bn) { bn = gm.hand[gm.turn][c]; bc = c }
            if (bc >= 0) ctx.tryMove(gm.claimMove(best, bc))
        }
    }
    private fun seg(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float { val ex = x2 - x1; val ey = y2 - y1; val l2 = ex * ex + ey * ey; val t = (((px - x1) * ex + (py - y1) * ey) / l2).coerceIn(0f, 1f); return hypot(px - (x1 + ex * t), py - (y1 + ey * t)) }
}
