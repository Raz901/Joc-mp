package ro.stanescus.duogames

import kotlin.math.hypot
import kotlin.math.min

/** Trasee feroviare: harta României cu relief, Dunăre și rute duble; cărți de vagoane; bilete cu alegere. */
class TrainsView(ctx: Ctx) : GameView(ctx) {
    private val cardCol = intArrayOf(C.hex(0xC0392B), C.hex(0x2F6DB5), C.hex(0x3E8E41), C.hex(0xE0B72E), C.hex(0x3A3A3A), C.hex(0x8E5BB5))
    private var mx = 0f; private var my = 0f; private var mw = 1f; private var mh = 1f
    private val faceR = Array(5) { FloatArray(4) }
    private var deckR = FloatArray(4); private var tickR = FloatArray(4)
    private var offR = Array(3) { FloatArray(4) }; private var okR = FloatArray(4)
    private var sel = 0; private var selKey = ""
    private fun cx(i: Int) = mx + TrMap.pos[i].first * mw
    private fun cy(i: Int) = my + TrMap.pos[i].second * mh
    private fun px(lon: Double) = mx + TrMap.nx(lon) * mw
    private fun py(lat: Double) = my + TrMap.ny(lat) * mh
    private fun colorOf(p: Int) = if (p == 0) Pal.TEAL else Pal.TERRA
    private fun inR(r: FloatArray, x: Float, y: Float) = x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3]
    private fun me(gm: Trains): Int { val v = ctx.viewer(); return if (v == 0 || v == 1) v else if (gm.winner != ONGOING) 0 else gm.turn }

    /** Capetele rutei, deplasate lateral când are o rută paralelă. */
    private fun rseg(ri: Int, off: Float): FloatArray {
        val rt = TrMap.routes[ri]; var x1 = cx(rt.a); var y1 = cy(rt.a); var x2 = cx(rt.b); var y2 = cy(rt.b)
        if (rt.twin >= 0) {
            val dx = x2 - x1; val dy = y2 - y1; val l = hypot(dx, dy).coerceAtLeast(1f); val sg = if (ri < rt.twin) 1f else -1f
            val ox = -dy / l * off * sg; val oy = dx / l * off * sg; x1 += ox; y1 += oy; x2 += ox; y2 += oy
        }
        return floatArrayOf(x1, y1, x2, y2)
    }

    private fun card(s: Scene, x: Float, y: Float, w: Float, h: Float, c: Int) {
        s.rect(x, y, w, h, Fill.Lin(0f, y, 0f, y + h, intArrayOf(C.light(cardCol[c], 0.25f), C.dark(cardCol[c], 0.12f))), h * 0.14f, C.alpha(C.BLACK, 0.45f), 1.5f)
        if (c == 5) s.text("★", x + w / 2, y + h * 0.68f, h * 0.5f, C.WHITE, 1, true)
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
        // ---- harta
        val boxX = W * 0.02f; val boxW = W * 0.96f; val boxY = H * 0.088f
        mw = boxW * 0.94f; mh = min(mw / 1.12f, H * 0.5f); mx = boxX + (boxW - mw) / 2; my = boxY + H * 0.012f
        val boxH = mh + H * 0.024f
        s.rect(boxX, boxY, boxW, boxH, Fill.Solid(C.hex(0xBFD9E3)), W * 0.03f)
        s.clip(boxX, boxY, boxW, boxH)
        val ol = TrMap.outline; val xy = FloatArray(ol.size * 2); for (i in ol.indices) { xy[i * 2] = px(ol[i][0]); xy[i * 2 + 1] = py(ol[i][1]) }
        s.poly(xy, Fill.Solid(C.hex(0xF1E9CF)), C.hex(0x9C8F6A), 2f)
        // câmpie / dealuri: pete de culoare
        s.circle(px(21.8), py(45.9), mw * 0.13f, C.alpha(C.hex(0xD9E6B8), 0.55f)); s.circle(px(26.0), py(44.5), mw * 0.17f, C.alpha(C.hex(0xD9E6B8), 0.55f))
        // Carpați
        for (list in listOf(TrMap.carpathians, TrMap.mountainsWest)) {
            for (i in 0 until list.size - 1) {
                val a = list[i]; val b = list[i + 1]
                for (k in 0..3) { val t = k / 4f; val x = px(a[0] + (b[0] - a[0]) * t); val y = py(a[1] + (b[1] - a[1]) * t); val sz = mw * 0.022f
                    s.poly(floatArrayOf(x - sz, y + sz * 0.7f, x, y - sz * 0.9f, x + sz, y + sz * 0.7f), Fill.Solid(C.hex(0xB9AE8E)), C.hex(0x8C805F), 1f) }
            }
        }
        // Dunărea
        for (i in 0 until TrMap.danube.size - 1) { val a = TrMap.danube[i]; val b = TrMap.danube[i + 1]; s.line(px(a[0]), py(a[1]), px(b[0]), py(b[1]), C.hex(0x6FA8C8), min(W, H) * 0.012f) }
        s.text("Marea Neagră", px(29.35), py(44.0), min(W, H) * 0.02f, C.hex(0x4F7F99), 1, false)
        s.text("Dunărea", px(23.9), py(43.72), min(W, H) * 0.02f, C.hex(0x4F7F99), 1, false)
        s.text("Carpați", px(25.1), py(46.4), min(W, H) * 0.02f, C.hex(0x8C805F), 1, false)
        val car = min(W, H) * 0.0125f
        // rute
        for ((ri, rt) in TrMap.routes.withIndex()) {
            val sg = rseg(ri, car * 1.3f); val x1 = sg[0]; val y1 = sg[1]; val x2 = sg[2]; val y2 = sg[3]; val o = gm.owner[ri]
            val dead = o < 0 && rt.twin >= 0 && gm.owner[rt.twin] >= 0
            if (ctx.lastMove in 100..999 && (ctx.lastMove - 100) / 5 == ri) s.line(x1, y1, x2, y2, C.alpha(C.hex(0xFFB300), 0.55f), car * 3.4f)
            for (k in 0 until rt.len) {
                val t0 = (k + 0.1f) / rt.len; val t1 = (k + 0.9f) / rt.len
                val ax = x1 + (x2 - x1) * t0; val ay = y1 + (y2 - y1) * t0; val bx = x1 + (x2 - x1) * t1; val by = y1 + (y2 - y1) * t1
                if (o >= 0) { s.line(ax, ay, bx, by, C.dark(colorOf(o), 0.35f), car * 2.1f); s.line(ax, ay, bx, by, colorOf(o), car * 1.5f) }
                else if (dead) s.line(ax, ay, bx, by, C.alpha(C.hex(0x8C805F), 0.35f), car * 0.8f)
                else { s.line(ax, ay, bx, by, C.alpha(C.BLACK, 0.55f), car * 1.9f); s.line(ax, ay, bx, by, if (rt.col < 0) C.hex(0xCFC9B8) else cardCol[rt.col], car * 1.35f) }
            }
        }
        // orașe; ținte de bilete evidențiate
        val goal = HashSet<Int>(); if (who in 0..1) for (t in gm.tickets[who]) if (!gm.ticketDone(who, t)) { goal.add(TrMap.ticketPool[t][0]); goal.add(TrMap.ticketPool[t][1]) }
        for (i in TrMap.names.indices) {
            val big = i in TrMap.majors
            if (i in goal) s.circle(cx(i), cy(i), car * 2.5f, C.alpha(C.hex(0xFFB300), 0.55f))
            s.circle(cx(i), cy(i), car * (if (big) 1.5f else 1.15f), C.hex(0x2E2A24)); s.circle(cx(i), cy(i), car * (if (big) 1.0f else 0.7f), if (big) C.hex(0xFFD54F) else C.hex(0xF6F0E1))
            s.text(TrMap.names[i], cx(i), cy(i) - car * 2.0f, min(W, H) * (if (big) 0.021f else 0.018f), C.hex(0x3A3028), 1, big)
        }
        s.unclip()
        // ---- cărți
        val gap = W * 0.01f; val cw = (W * 0.96f - gap * 6) / 7; val chh = H * 0.075f; val y0 = boxY + boxH + H * 0.012f
        var x = W * 0.02f
        deckR = floatArrayOf(x, y0, cw, chh)
        s.rect(x, y0, cw, chh, Fill.Solid(C.hex(0x35506B)), chh * 0.14f, C.alpha(C.BLACK, 0.5f), 1.5f)
        s.text("${gm.deck.size + gm.discard.size}", x + cw / 2, y0 + chh * 0.62f, chh * 0.4f, C.WHITE, 1, true)
        for (i in 0..4) {
            x += cw + gap; faceR[i] = floatArrayOf(x, y0, cw, chh)
            if (gm.face[i] >= 0) card(s, x, y0, cw, chh, gm.face[i]) else s.rect(x, y0, cw, chh, null, chh * 0.14f, C.alpha(C.WHITE, 0.3f), 1.5f)
        }
        x += cw + gap; tickR = floatArrayOf(x, y0, cw, chh)
        val canT = gm.ticketDeck.isNotEmpty() && ctx.isLegal(90)
        s.rect(x, y0, cw, chh, if (canT) Pal.GOLD else C.alpha(C.BLACK, 0.3f), chh * 0.14f)
        s.text("🎫+", x + cw / 2, y0 + chh * 0.62f, chh * 0.38f, if (canT) C.hex(0x2A2218) else C.alpha(C.WHITE, 0.6f), 1, true)
        // mâna mea
        val hy = y0 + chh + H * 0.012f; val hh = H * 0.072f
        for (c in 0..5) { val hx = W * 0.02f + c * (cw + gap); val n = gm.hand[who][c]
            card(s, hx, hy, cw, hh, c); s.text("$n", hx + cw / 2, hy + hh * 0.72f, hh * 0.55f, C.WHITE, 1, true)
            if (n == 0) s.rect(hx, hy, cw, hh, C.alpha(C.BLACK, 0.45f), hh * 0.14f) }
        // bilete
        val fs = min(H * 0.024f, W * 0.04f); var ty = hy + hh + fs * 1.6f
        val tl = gm.tickets[who]; val room = ((H - ty) / (fs * 1.3f)).toInt().coerceAtLeast(1)
        val order = tl.sortedBy { gm.ticketDone(who, it) }
        for (k in 0 until min(order.size, room - (if (order.size > room) 1 else 0))) {
            val t = TrMap.ticketPool[order[k]]; val done = gm.ticketDone(who, order[k])
            s.text((if (done) "✓ " else "• ") + TrMap.names[t[0]] + " – " + TrMap.names[t[1]] + "  " + t[2], W * 0.03f, ty, fs, if (done) C.hex(0x9BD39F) else C.WHITE, 0, done); ty += fs * 1.3f
        }
        if (order.size > room) s.text("+ ${order.size - room + 1} bilete", W * 0.03f, ty, fs, C.alpha(C.WHITE, 0.7f), 0, false)
        if (gm.closing >= 0 && gm.winner == ONGOING) s.text("Ultima rundă!", W * 0.98f, hy + hh + fs * 1.2f, fs * 1.1f, Pal.GOLD, 2, true)
        if (gm.winner != ONGOING) {
            val oy = hy + hh + fs * 0.2f
            s.text("Trasee ${gm.rp[0]}/${gm.rp[1]} · bilete ${gm.ticketSum[0]}/${gm.ticketSum[1]} · drum lung ${gm.bonus[0]}/${gm.bonus[1]}", W * 0.98f, oy + fs * 0.9f, fs * 0.9f, C.alpha(C.WHITE, 0.85f), 2, false)
        }
        // ---- alegerea biletelor
        if (gm.offer.isNotEmpty() && gm.winner == ONGOING) {
            val key = gm.offer.joinToString(","); if (key != selKey) { selKey = key; sel = (1 shl gm.offer.size) - 1 }
            s.rect(0f, 0f, W, H, C.alpha(C.BLACK, 0.55f))
            val pw = W * 0.92f; val ph = H * 0.5f; val pxx = W * 0.04f; val pyy = H * 0.2f
            s.rect(pxx, pyy, pw, ph, Fill.Solid(C.hex(0xF6F0E1)), W * 0.04f, C.hex(0x9C8F6A), 2f)
            val fs2 = min(H * 0.028f, W * 0.05f)
            if (who == gm.turn) {
                s.text("${ctx.names[gm.turn]}: alege bilete (cel puțin ${gm.offerMin})", pxx + pw / 2, pyy + ph * 0.1f, fs2, C.hex(0x2A2218), 1, true)
                for (i in gm.offer.indices) { val t = TrMap.ticketPool[gm.offer[i]]; val ry = pyy + ph * (0.17f + 0.2f * i); val on = (sel shr i) and 1 == 1
                    offR[i] = floatArrayOf(pxx + pw * 0.04f, ry, pw * 0.92f, ph * 0.17f)
                    s.rect(offR[i][0], ry, offR[i][2], offR[i][3], if (on) C.alpha(Pal.TEAL, 0.9f) else C.alpha(C.BLACK, 0.12f), ph * 0.04f)
                    s.text((if (on) "✓ " else "") + TrMap.names[t[0]] + " – " + TrMap.names[t[1]], pxx + pw * 0.08f, ry + ph * 0.075f, fs2, if (on) C.WHITE else C.hex(0x2A2218), 0, true)
                    s.text("${t[2]} puncte · ${gm.dist(t[0], t[1])} vagoane", pxx + pw * 0.08f, ry + ph * 0.14f, fs2 * 0.8f, if (on) C.alpha(C.WHITE, 0.9f) else C.hex(0x6B5E48), 0, false) }
                okR = floatArrayOf(pxx + pw * 0.25f, pyy + ph * 0.8f, pw * 0.5f, ph * 0.14f)
                val ok = Integer.bitCount(sel) >= gm.offerMin
                s.rect(okR[0], okR[1], okR[2], okR[3], if (ok) Pal.GOLD else C.alpha(C.BLACK, 0.2f), ph * 0.05f)
                s.text("Păstrează", okR[0] + okR[2] / 2, okR[1] + okR[3] * 0.68f, fs2, if (ok) C.hex(0x2A2218) else C.alpha(C.BLACK, 0.4f), 1, true)
            } else s.text("${ctx.names[gm.turn]} alege biletele…", pxx + pw / 2, pyy + ph / 2, fs2, C.hex(0x2A2218), 1, true)
        }
    }

    override fun tap(x: Float, y: Float) {
        val gm = g as Trains
        if (gm.offer.isNotEmpty()) {
            if (me(gm) != gm.turn) return
            for (i in gm.offer.indices) if (inR(offR[i], x, y)) { sel = sel xor (1 shl i); return }
            if (inR(okR, x, y) && Integer.bitCount(sel) >= gm.offerMin) ctx.tryMove(1000 + sel)
            return
        }
        for (i in 0..4) if (inR(faceR[i], x, y)) { ctx.tryMove(i); return }
        if (inR(deckR, x, y)) { ctx.tryMove(5); return }
        if (inR(tickR, x, y)) { ctx.tryMove(90); return }
        val car = min(W, H) * 0.0125f
        var best = -1; var bd = 1e9f
        for (ri in TrMap.routes.indices) { if (gm.blocked(ri)) continue; val sg = rseg(ri, car * 1.3f); val d = seg(x, y, sg[0], sg[1], sg[2], sg[3]); if (d < bd) { bd = d; best = ri } }
        if (best >= 0 && bd < min(W, H) * 0.03f) {
            var bc = -1; var bn = -1
            for (c in 0..4) if (ctx.isLegal(gm.claimMove(best, c)) && gm.hand[gm.turn][c] > bn) { bn = gm.hand[gm.turn][c]; bc = c }
            if (bc >= 0) ctx.tryMove(gm.claimMove(best, bc))
        }
    }
    private fun seg(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float { val ex = x2 - x1; val ey = y2 - y1; val l2 = ex * ex + ey * ey; val t = (((px - x1) * ex + (py - y1) * ey) / l2).coerceIn(0f, 1f); return hypot(px - (x1 + ex * t), py - (y1 + ey * t)) }
}
