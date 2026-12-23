package ro.stanescus.duogames

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

/** Trasee feroviare: tablă de joc cu hartă pe pergament și pistă de scor, cărți ilustrate, bilete de destinație. */
class TrainsView(ctx: Ctx) : GameView(ctx) {
    private val cardCol = intArrayOf(C.hex(0xD9453F), C.hex(0x3D78C8), C.hex(0xE9BC2E), C.hex(0x479E54), C.hex(0xEE8A2E), C.hex(0x8E58B8), C.hex(0x3E434B), C.hex(0xEDEBE4))
    private val cardName = arrayOf("ROȘU", "ALBASTRU", "GALBEN", "VERDE", "PORTOCALIU", "MOV", "NEGRU", "ALB", "LOCOMOTIVĂ")
    private val navy = C.hex(0x0E1A2E); private val navy2 = C.hex(0x18284A); private val gold = C.hex(0xC9A24A); private val goldL = C.hex(0xE6C877)
    private val parch = C.hex(0xEEDFB5); private val brown = C.hex(0x3B2A1A); private val cream = C.hex(0xF6EBCB)
    private val pCol = intArrayOf(C.hex(0xE0468C), C.hex(0x19B5C9))
    private var mx = 0f; private var my = 0f; private var mw = 1f; private var mh = 1f; private var u = 1f
    private val faceR = Array(5) { FloatArray(4) }
    private var deckR = FloatArray(4); private var tickR = FloatArray(4)
    private var offR = Array(3) { FloatArray(4) }; private var okR = FloatArray(4)
    private var net: TrNet = TrMap.net(1)
    private var sel = 0; private var selKey = ""
    private fun cx(i: Int) = mx + TrMap.pos[i].first * mw
    private fun cy(i: Int) = my + TrMap.pos[i].second * mh
    private fun px(lon: Double) = mx + TrMap.nx(lon) * mw
    private fun py(lat: Double) = my + TrMap.ny(lat) * mh
    private fun inR(r: FloatArray, x: Float, y: Float) = x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3]
    private fun me(gm: Trains): Int { val v = ctx.viewer(); return if (v == 0 || v == 1) v else if (gm.winner != ONGOING) 0 else gm.turn }
    // poziția etichetei: 0 sus, 1 jos, 2 stânga, 3 dreapta
    private val dirs = intArrayOf(2, 3, 0, 2, 2, 0, 0, 3, 2, 3, 1, 2, 2, 1, 1, 1, 3, 3, 2, 1, 2, 2, 2, 1, 1, 1, 1, 3, 0, 1, 0, 1, 1)
    private val rivers = listOf(
        listOf(doubleArrayOf(25.55, 46.6), doubleArrayOf(24.6, 46.5), doubleArrayOf(24.0, 46.3), doubleArrayOf(23.6, 46.1), doubleArrayOf(22.6, 46.1), doubleArrayOf(21.9, 46.3), doubleArrayOf(21.3, 46.15), doubleArrayOf(20.7, 46.2)),
        listOf(doubleArrayOf(25.9, 46.4), doubleArrayOf(25.6, 45.8), doubleArrayOf(24.9, 45.6), doubleArrayOf(24.4, 45.3), doubleArrayOf(24.4, 44.8), doubleArrayOf(24.5, 44.3), doubleArrayOf(24.45, 43.75)),
        listOf(doubleArrayOf(25.95, 47.9), doubleArrayOf(26.3, 47.5), doubleArrayOf(26.8, 47.0), doubleArrayOf(26.95, 46.5), doubleArrayOf(27.1, 46.0), doubleArrayOf(27.4, 45.65), doubleArrayOf(27.95, 45.45)),
        listOf(doubleArrayOf(26.6, 48.2), doubleArrayOf(27.3, 47.7), doubleArrayOf(27.7, 47.1), doubleArrayOf(28.1, 46.3), doubleArrayOf(28.15, 45.7), doubleArrayOf(28.2, 45.45)),
        listOf(doubleArrayOf(23.25, 45.4), doubleArrayOf(23.4, 44.9), doubleArrayOf(23.8, 44.4), doubleArrayOf(23.85, 43.8)),
        listOf(doubleArrayOf(24.3, 47.9), doubleArrayOf(23.9, 47.3), doubleArrayOf(23.6, 46.75), doubleArrayOf(23.2, 46.5))
    )

    private fun rseg(ri: Int, off: Float): FloatArray {
        val rt = net.routes[ri]; var x1 = cx(rt.a); var y1 = cy(rt.a); var x2 = cx(rt.b); var y2 = cy(rt.b)
        if (rt.twin >= 0) {
            val dx = x2 - x1; val dy = y2 - y1; val l = hypot(dx, dy).coerceAtLeast(1f); val sg = if (ri < rt.twin) 1f else -1f
            val ox = -dy / l * off * sg; val oy = dx / l * off * sg; x1 += ox; y1 += oy; x2 += ox; y2 += oy
        }
        return floatArrayOf(x1, y1, x2, y2)
    }

    // ---------------------------------------------------------------- elemente de decor
    private fun panel(s: Scene, x: Float, y: Float, w: Float, h: Float, title: String?) {
        s.softShadowRect(x, y, w, h, W * 0.03f, W * 0.012f, 0.4f, W * 0.006f)
        s.rect(x, y, w, h, Fill.Lin(0f, y, 0f, y + h, intArrayOf(navy2, navy)), W * 0.03f, gold, 1.6f)
        s.rect(x + 3.5f, y + 3.5f, w - 7f, h - 7f, null, W * 0.027f, C.alpha(gold, 0.4f), 1f)
        if (title != null) { val fs = min(W * 0.034f, H * 0.017f); s.text(title, x + w / 2, y + fs * 1.55f, fs, goldL, 1, true)
            val tw = title.length * fs * 0.62f / 2 + fs; s.line(x + w * 0.04f, y + fs * 1.2f, x + w / 2 - tw, y + fs * 1.2f, C.alpha(gold, 0.6f), 1f); s.line(x + w / 2 + tw, y + fs * 1.2f, x + w * 0.96f, y + fs * 1.2f, C.alpha(gold, 0.6f), 1f) }
    }
    private fun halo(s: Scene, t: String, x: Float, y: Float, fs: Float, align: Int, bold: Boolean) {
        val h = fs * 0.07f
        for (d in listOf(-1f to 0f, 1f to 0f, 0f to -1f, 0f to 1f)) s.text(t, x + d.first * h * 2, y + d.second * h * 2, fs, C.alpha(parch, 0.95f), align, bold)
        s.text(t, x, y, fs, brown, align, bold)
    }
    private fun wagonIcon(s: Scene, x: Float, y: Float, w: Float, c: Int) {
        val h = w * 0.55f
        s.rect(x, y + h * 0.1f, w, h * 0.7f, c, h * 0.2f)
        s.circle(x + w * 0.26f, y + h * 0.92f, h * 0.17f, c); s.circle(x + w * 0.74f, y + h * 0.92f, h * 0.17f, c)
        for (k in 0..2) s.rect(x + w * (0.14f + 0.26f * k), y + h * 0.28f, w * 0.2f, h * 0.22f, C.alpha(C.WHITE, 0.75f), h * 0.05f)
    }
    private fun cardIcon(s: Scene, x: Float, y: Float, w: Float, c: Int) { s.rect(x + w * 0.1f, y, w * 0.62f, w * 0.85f, C.alpha(c, 0.55f), w * 0.12f); s.rect(x + w * 0.26f, y + w * 0.1f, w * 0.62f, w * 0.85f, c, w * 0.12f) }
    private fun ticketIcon(s: Scene, x: Float, y: Float, w: Float, c: Int, bg: Int) { val h = w * 0.62f; s.rect(x, y + h * 0.15f, w, h, c, h * 0.18f); s.circle(x, y + h * 0.65f, h * 0.17f, bg); s.circle(x + w, y + h * 0.65f, h * 0.17f, bg) }
    private fun loco(s: Scene, cx: Float, cy: Float, w: Float, c: Int) {
        val h = w * 0.7f
        s.rect(cx - w * 0.5f, cy - h * 0.1f, w * 0.62f, h * 0.45f, c, h * 0.1f); s.rect(cx + w * 0.1f, cy - h * 0.5f, w * 0.38f, h * 0.85f, c, h * 0.12f)
        s.rect(cx - w * 0.38f, cy - h * 0.42f, w * 0.12f, h * 0.35f, c, h * 0.04f)
        s.rect(cx + w * 0.17f, cy - h * 0.38f, w * 0.24f, h * 0.28f, C.alpha(C.BLACK, 0.35f), h * 0.05f)
        for (k in 0..2) s.circle(cx - w * 0.3f + k * w * 0.3f, cy + h * 0.42f, h * 0.16f, c)
    }
    /** Siluete de vagoane: marfar, pasageri, cisternă, serviciu, frigorific etc. */
    private fun railcar(s: Scene, c: Int, x: Float, y: Float, w: Float, col: Int) {
        val h = w * 0.5f; val win = C.alpha(C.WHITE, 0.55f)
        when (c) {
            0 -> { s.rect(x, y + h * 0.1f, w, h * 0.65f, col, h * 0.08f); for (k in 1..4) s.line(x + w * k / 5f, y + h * 0.16f, x + w * k / 5f, y + h * 0.7f, C.alpha(C.WHITE, 0.4f), 1f) }
            1, 3 -> { s.rect(x, y + h * 0.05f, w, h * 0.7f, col, h * 0.22f); for (k in 0..4) s.rect(x + w * (0.1f + k * 0.17f), y + h * 0.2f, w * 0.11f, h * 0.22f, win, h * 0.04f) }
            2 -> { s.rect(x + w * 0.08f, y + h * 0.18f, w * 0.84f, h * 0.57f, col, h * 0.08f); s.rect(x + w * 0.3f, y - h * 0.08f, w * 0.4f, h * 0.3f, col, h * 0.08f); s.rect(x + w * 0.4f, y + h * 0.02f, w * 0.2f, h * 0.14f, win, h * 0.03f) }
            4 -> { s.rect(x + w * 0.05f, y + h * 0.15f, w * 0.9f, h * 0.55f, col, h * 0.27f); s.rect(x + w * 0.42f, y + h * 0.02f, w * 0.16f, h * 0.2f, col, h * 0.04f) }
            5 -> { s.rect(x, y + h * 0.05f, w, h * 0.7f, col, h * 0.12f); s.rect(x + w * 0.1f, y + h * 0.15f, w * 0.8f, h * 0.2f, win, h * 0.04f); s.line(x + w * 0.5f, y + h * 0.05f, x + w * 0.5f, y + h * 0.75f, C.alpha(C.BLACK, 0.2f), 1f) }
            6 -> { s.rect(x, y + h * 0.12f, w, h * 0.63f, col, h * 0.08f); s.line(x, y + h * 0.3f, x + w, y + h * 0.3f, win, 1.2f); s.line(x, y + h * 0.55f, x + w, y + h * 0.55f, win, 1.2f) }
            else -> { s.rect(x + w * 0.05f, y + h * 0.12f, w * 0.9f, h * 0.62f, col, h * 0.1f); for (k in 0..2) s.rect(x + w * (0.15f + 0.28f * k), y + h * 0.22f, w * 0.2f, h * 0.2f, win, h * 0.04f) }
        }
        s.line(x - w * 0.02f, y + h * 0.82f, x + w * 1.02f, y + h * 0.82f, col, h * 0.07f)
        s.circle(x + w * 0.2f, y + h * 0.9f, h * 0.12f, col); s.circle(x + w * 0.8f, y + h * 0.9f, h * 0.12f, col)
    }
    private fun cardFace(s: Scene, x: Float, y: Float, w: Float, h: Float, c: Int, dim: Boolean = false, label: Boolean = true) {
        s.softShadowRect(x, y, w, h, h * 0.12f, h * 0.05f, 0.4f, h * 0.03f)
        s.rect(x, y, w, h, C.hex(0xF8F6EE), h * 0.12f, C.alpha(C.BLACK, 0.4f), 1f)
        val bx = x + w * 0.06f; val by = y + h * 0.045f; val bw = w * 0.88f; val bh = h * 0.91f
        if (c == TR_LOCO) s.rect(bx, by, bw, bh, Fill.Lin(bx, by, bx + bw, by + bh, intArrayOf(C.hex(0xFF7A7A), C.hex(0xFFC857), C.hex(0x7BE08A), C.hex(0x66B7FF), C.hex(0xB48CFF))), h * 0.09f)
        else s.rect(bx, by, bw, bh, Fill.Lin(bx, by, bx, by + bh, intArrayOf(C.light(cardCol[c], 0.35f), C.light(cardCol[c], 0.1f))), h * 0.09f)
        if (c == TR_LOCO) loco(s, x + w / 2, y + h * 0.42f, w * 0.62f, C.alpha(C.WHITE, 0.97f))
        else railcar(s, c, x + w * 0.14f, y + h * 0.22f, w * 0.72f, if (c == 7) C.hex(0x7C7A72) else C.dark(cardCol[c], 0.45f))
        if (label) { val t = cardName[c]; val fs = min(w * 0.16f, w * 0.86f / (t.length * 0.62f))
            s.rect(bx + bw * 0.05f, y + h * 0.7f, bw * 0.9f, h * 0.2f, C.alpha(C.hex(0xFBF9F2), 0.93f), h * 0.05f)
            s.text(t, x + w / 2, y + h * 0.7f + h * 0.2f * 0.68f, fs, C.hex(0x23262B), 1, true) }
        if (dim) s.rect(x, y, w, h, C.alpha(navy, 0.62f), h * 0.12f)
    }
    private fun miniMap(s: Scene, x: Float, y: Float, w: Float, h: Float, a: Int, b: Int, done: Boolean) {
        val ol = TrMap.outline; val xy = FloatArray(ol.size * 2)
        for (i in ol.indices) { xy[i * 2] = x + TrMap.nx(ol[i][0]) * w; xy[i * 2 + 1] = y + TrMap.ny(ol[i][1]) * h }
        s.poly(xy, Fill.Solid(C.hex(0xE6D7A8)), C.hex(0xA8946A), 1f)
        val x1 = x + TrMap.pos[a].first * w; val y1 = y + TrMap.pos[a].second * h; val x2 = x + TrMap.pos[b].first * w; val y2 = y + TrMap.pos[b].second * h
        val lc = if (done) C.hex(0x2F9A48) else C.hex(0x2F6BB5)
        s.line(x1, y1, x2, y2, lc, w * 0.035f); s.circle(x1, y1, w * 0.055f, lc, C.WHITE, 1f); s.circle(x2, y2, w * 0.055f, lc, C.WHITE, 1f)
    }
    private fun ticket(s: Scene, x: Float, y: Float, w: Float, h: Float, t: IntArray, done: Boolean, bg: Int) {
        s.softShadowRect(x, y, w, h, h * 0.1f, h * 0.05f, 0.4f, h * 0.03f)
        s.rect(x, y, w, h, Fill.Lin(0f, y, 0f, y + h, intArrayOf(C.hex(0xFBF2D8), C.hex(0xEAD9AA))), h * 0.1f, if (done) C.hex(0x2F9A48) else C.hex(0xB69A58), if (done) 2.5f else 1.2f)
        s.circle(x, y + h * 0.5f, h * 0.09f, bg); s.circle(x + w, y + h * 0.5f, h * 0.09f, bg)
        val fs = h * 0.15f
        s.text(TrMap.names[t[0]] + " — " + TrMap.names[t[1]], x + w / 2, y + h * 0.2f, min(fs, w * 0.88f / ((TrMap.names[t[0]].length + TrMap.names[t[1]].length + 3) * 0.55f)), brown, 1, true)
        s.text("${t[2]} PCT", x + w / 2, y + h * 0.36f, fs * 0.95f, if (done) C.hex(0x2F9A48) else C.hex(0xA3452B), 1, true)
        val mmH = h * 0.52f; val mmW = min(w * 0.6f, mmH * 1.25f); miniMap(s, x + (w - mmW) / 2, y + h * 0.42f, mmW, mmH, t[0], t[1], done)
    }

    override fun draw(s: Scene) {
        val gm = g as Trains; val who = me(gm); net = gm.net
        u = min(W, H * 0.5f)
        s.rect(0f, 0f, W, H, Fill.Lin(0f, 0f, 0f, H, intArrayOf(C.hex(0x142340), C.hex(0x0A1322))))
        s.rect(5f, 5f, W - 10f, H - 10f, null, W * 0.03f, C.alpha(gold, 0.55f), 1.4f)
        val pad = W * 0.03f; val pw = W - 2 * pad
        // ---- antet jucători
        val hdrY = H * 0.012f; val hdrH = min(H * 0.07f, W * 0.16f)
        for (p in 0..1) {
            val x = pad + p * (pw * 0.515f); val w = pw * 0.485f; val on = gm.turn == p && gm.winner == ONGOING
            s.rect(x, hdrY, w, hdrH, Fill.Lin(0f, hdrY, 0f, hdrY + hdrH, intArrayOf(navy2, navy)), hdrH * 0.25f, if (on) pCol[p] else C.alpha(gold, 0.6f), if (on) 2.6f else 1.2f)
            s.circle(x + hdrH * 0.5f, hdrY + hdrH * 0.5f, hdrH * 0.3f, Fill.Lin(x, hdrY, x + hdrH, hdrY + hdrH, intArrayOf(C.light(pCol[p], 0.25f), C.dark(pCol[p], 0.1f))), C.WHITE, 1.5f)
            s.text(ctx.names[p].take(1).uppercase(), x + hdrH * 0.5f, hdrY + hdrH * 0.6f, hdrH * 0.3f, C.WHITE, 1, true)
            s.text(ctx.names[p].take(8), x + hdrH * 0.95f, hdrY + hdrH * 0.36f, hdrH * 0.27f, C.WHITE, 0, true)
            s.text("${gm.rp[p]}", x + w - hdrH * 0.25f, hdrY + hdrH * 0.4f, hdrH * 0.4f, goldL, 2, true)
            val iy = hdrY + hdrH * 0.6f; val fs = hdrH * 0.22f; val iw = hdrH * 0.21f
            val slot = (w - hdrH * 0.95f - hdrH * 0.1f) / 3; var ix = x + hdrH * 0.95f
            wagonIcon(s, ix, iy, iw, C.alpha(C.WHITE, 0.7f)); s.text("${gm.trains[p]}", ix + iw * 1.2f, iy + fs * 0.85f, fs, C.WHITE, 0, true); ix += slot
            cardIcon(s, ix, iy, iw * 0.8f, C.alpha(C.WHITE, 0.7f)); s.text("${gm.hand[p].sum()}", ix + iw * 1.1f, iy + fs * 0.85f, fs, C.WHITE, 0, true); ix += slot
            ticketIcon(s, ix, iy, iw, C.alpha(C.WHITE, 0.7f), navy); s.text("${gm.tickets[p].size}", ix + iw * 1.25f, iy + fs * 0.85f, fs, C.WHITE, 0, true)
        }
        // ---- panoul cu harta și pista de scor
        val pY = hdrY + hdrH + H * 0.01f; val titleH = min(W * 0.034f, H * 0.017f) * 2.4f
        val tx = pad + W * 0.02f; val tw = pw - W * 0.04f; val t = tw / 30f
        val inW = tw - 2.2f * t
        mw = inW; mh = min(inW / 1.05f, H * 0.4f); if (mh * 1.05f < mw) mw = mh * 1.05f
        val th = mh + 2.2f * t; val ty = pY + titleH + 2f
        val mapPanelH = titleH + th + W * 0.04f
        panel(s, pad, pY, pw, mapPanelH, "HARTA ROMÂNIEI — TABLA DE JOC")
        // pista de scor
        val sideH = (th - 2 * t) / 22f
        val cellRect = FloatArray(4 * 104)
        fun cell(k: Int, x: Float, y: Float, w: Float, h: Float) { cellRect[k * 4] = x; cellRect[k * 4 + 1] = y; cellRect[k * 4 + 2] = w; cellRect[k * 4 + 3] = h
            s.rect(x + 0.5f, y + 0.5f, w - 1f, h - 1f, Fill.Solid(C.hex(0x1E3358)), 1.5f, C.alpha(gold, 0.75f), 0.8f)
            s.text("$k", x + w / 2, y + h / 2 + min(w, h) * 0.17f, min(w, h) * 0.42f, goldL, 1, false) }
        for (i in 0 until 30) cell(i, tx + i * t, ty, t, t)
        for (j in 0 until 22) cell(30 + j, tx + tw - t, ty + t + j * sideH, t, sideH)
        for (i in 0 until 30) cell(52 + i, tx + tw - (i + 1) * t, ty + th - t, t, t)
        for (j in 0 until 22) cell(82 + j, tx, ty + th - t - (j + 1) * sideH, t, sideH)
        mx = tx + 1.1f * t; my = ty + 1.1f * t
        val mapX = mx; val mapY = my
        s.clip(mapX, mapY, mw, mh)
        s.rect(mapX, mapY, mw, mh, Fill.Lin(0f, mapY, 0f, mapY + mh, intArrayOf(C.hex(0xC5DDE8), C.hex(0xA6CADB))))
        for (k in 0 until 9) { val wx = px(28.9 + (k % 3) * 0.35); val wy = py(43.85 + (k / 3) * 0.28 + 0.15); s.line(wx - u * 0.02f, wy, wx, wy - u * 0.008f, C.alpha(C.WHITE, 0.6f), u * 0.004f); s.line(wx, wy - u * 0.008f, wx + u * 0.02f, wy, C.alpha(C.WHITE, 0.6f), u * 0.004f) }
        val ol = TrMap.outline; val xy = FloatArray(ol.size * 2); for (i in ol.indices) { xy[i * 2] = px(ol[i][0]); xy[i * 2 + 1] = py(ol[i][1]) }
        s.poly(FloatArray(xy.size) { xy[it] + (if (it % 2 == 0) u * 0.006f else u * 0.01f) }, Fill.Solid(C.alpha(C.hex(0x1F4A60), 0.25f)))
        s.poly(xy, Fill.Lin(mx, my, mx + mw, my + mh, intArrayOf(C.hex(0xEFE0B4), C.hex(0xE2D29E))), C.hex(0x8C7A4C), u * 0.004f)
        fun blob(lon: Double, lat: Double, r: Float, c: Int, a: Float) { s.circle(px(lon), py(lat), r, Fill.Rad(px(lon), py(lat), r, intArrayOf(C.alpha(c, a), C.alpha(c, 0f)))) }
        blob(21.6, 46.0, mw * 0.16f, C.hex(0xB9CF8A), 0.5f); blob(26.0, 44.5, mw * 0.2f, C.hex(0xB9CF8A), 0.5f); blob(27.0, 47.0, mw * 0.12f, C.hex(0xC8D894), 0.4f)
        blob(25.6, 46.2, mw * 0.17f, C.hex(0xA98255), 0.5f); blob(24.4, 45.65, mw * 0.18f, C.hex(0xA98255), 0.5f); blob(23.0, 45.4, mw * 0.14f, C.hex(0xA98255), 0.45f); blob(24.6, 47.6, mw * 0.12f, C.hex(0xA98255), 0.4f); blob(22.9, 46.45, mw * 0.1f, C.hex(0xA98255), 0.35f)
        blob(29.2, 45.0, mw * 0.1f, C.hex(0x9ECFA9), 0.6f)
        // curbe de nivel discrete în jurul munților
        for (list in listOf(TrMap.carpathians, TrMap.mountainsWest)) for (i in 0 until list.size - 1) for (d in listOf(-1, 1)) { val a = list[i]; val b = list[i + 1]; s.line(px(a[0]) + d * u * 0.03f, py(a[1]), px(b[0]) + d * u * 0.03f, py(b[1]), C.alpha(C.hex(0x8C6F44), 0.28f), u * 0.0025f) }
        for ((k, rv) in rivers.withIndex()) for (i in 0 until rv.size - 1) { val a = rv[i]; val b = rv[i + 1]; s.line(px(a[0]), py(a[1]), px(b[0]), py(b[1]), C.alpha(C.hex(0x7FB6D6), 0.95f), u * (if (k == 5) 0.0035f else 0.0055f)) }
        for (i in 0 until TrMap.danube.size - 1) { val a = TrMap.danube[i]; val b = TrMap.danube[i + 1]; s.line(px(a[0]), py(a[1]), px(b[0]), py(b[1]), C.hex(0xF4F1E4), u * 0.02f); s.line(px(a[0]), py(a[1]), px(b[0]), py(b[1]), C.hex(0x7FB6D6), u * 0.014f) }
        for (list in listOf(TrMap.carpathians, TrMap.mountainsWest)) {
            for (i in 0 until list.size - 1) {
                val a = list[i]; val b = list[i + 1]
                for (k in 0..4) { val tt = k / 5f + 0.05f * ((i * 3 + k) % 3 - 1); val x = px(a[0] + (b[0] - a[0]) * tt); val y = py(a[1] + (b[1] - a[1]) * tt) + (if ((i + k) % 2 == 0) -u * 0.012f else u * 0.014f); val sz = u * (0.02f + 0.008f * ((i + k * 2) % 3))
                    s.poly(floatArrayOf(x - sz, y + sz * 0.7f, x, y - sz * 1.0f, x, y + sz * 0.7f), Fill.Solid(C.hex(0xC9B58A)))
                    s.poly(floatArrayOf(x, y - sz * 1.0f, x + sz, y + sz * 0.7f, x, y + sz * 0.7f), Fill.Solid(C.hex(0x9B8359)))
                    s.poly(floatArrayOf(x - sz * 0.28f, y - sz * 0.3f, x, y - sz * 1.0f, x + sz * 0.28f, y - sz * 0.3f), Fill.Solid(C.alpha(C.WHITE, 0.9f))) }
            }
        }
        s.text("Marea Neagră", px(28.95), py(44.55), u * 0.024f, C.hex(0x4F7F99), 1, false)
        s.text("Dunărea", px(25.3), py(43.72), u * 0.022f, C.hex(0x4F7F99), 1, false)
        s.text("CARPAȚI", px(25.55), py(46.78), u * 0.02f, C.alpha(C.hex(0x6E5A38), 0.8f), 1, true)
        val car = u * 0.0118f
        // ---- rute
        for ((ri, rt) in net.routes.withIndex()) {
            val sg = rseg(ri, car * 1.45f); val x1 = sg[0]; val y1 = sg[1]; val x2 = sg[2]; val y2 = sg[3]; val o = gm.owner[ri]
            val dead = o < 0 && rt.twin >= 0 && gm.owner[rt.twin] >= 0
            if (ctx.lastMove in 100..999 && (ctx.lastMove - 100) / TR_NC == ri) s.line(x1, y1, x2, y2, C.alpha(C.hex(0xFFC83D), 0.6f), car * 4.2f)
            if (dead) { s.line(x1, y1, x2, y2, C.alpha(C.hex(0x6E5A38), 0.3f), car * 0.5f); continue }
            s.line(x1, y1, x2, y2, C.alpha(C.hex(0x40382A), 0.22f), car * 2.7f)
            val ang = Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).toFloat()
            val seg = hypot(x2 - x1, y2 - y1) / rt.len; val wl = seg * 0.8f; val wh = car * 1.55f
            val base = if (o >= 0) pCol[o] else if (rt.col < 0) C.hex(0xB9B8B2) else cardCol[rt.col]
            for (k in 0 until rt.len) {
                val tt = (k + 0.5f) / rt.len; val ccx = x1 + (x2 - x1) * tt; val ccy = y1 + (y2 - y1) * tt
                s.push(ccx, ccy, ang)
                s.rect(ccx - wl / 2 + 0.8f, ccy - wh / 2 + 1.4f, wl, wh, C.alpha(C.BLACK, 0.25f), wh * 0.3f)
                s.rect(ccx - wl / 2, ccy - wh / 2, wl, wh, Fill.Lin(0f, ccy - wh / 2, 0f, ccy + wh / 2, intArrayOf(C.light(base, 0.3f), C.dark(base, if (o >= 0) 0.15f else 0.08f))), wh * 0.3f, if (o >= 0) C.WHITE else C.alpha(C.dark(base, 0.55f), 0.95f), if (o >= 0) 1.4f else 1.1f)
                if (o >= 0) { s.rect(ccx - wl * 0.3f, ccy - wh * 0.2f, wl * 0.2f, wh * 0.4f, C.alpha(C.WHITE, 0.9f), wh * 0.08f); s.rect(ccx + wl * 0.1f, ccy - wh * 0.2f, wl * 0.2f, wh * 0.4f, C.alpha(C.WHITE, 0.9f), wh * 0.08f) }
                else s.rect(ccx - wl * 0.38f, ccy - wh * 0.38f, wl * 0.76f, wh * 0.2f, C.alpha(C.WHITE, 0.3f), wh * 0.1f)
                s.pop()
            }
        }
        // ---- orașe
        val goal = HashSet<Int>(); if (who in 0..1) for (tk in gm.tickets[who]) if (!gm.ticketDone(who, tk)) { goal.add(net.ticketPool[tk][0]); goal.add(net.ticketPool[tk][1]) }
        for (i in TrMap.names.indices) {
            val big = i in TrMap.majors; val r = car * (if (big) 1.5f else 1.05f)
            if (i in goal) s.circle(cx(i), cy(i), r * 2.4f, Fill.Rad(cx(i), cy(i), r * 2.4f, intArrayOf(C.alpha(C.hex(0xFFB300), 0.9f), C.alpha(C.hex(0xFFB300), 0f))))
            s.circle(cx(i) + 0.8f, cy(i) + 1.6f, r, C.alpha(C.BLACK, 0.3f))
            s.circle(cx(i), cy(i), r, C.hex(0xFBF4DE), C.hex(0x4A3A22), 1.4f)
            s.circle(cx(i), cy(i), r * 0.6f, Fill.Lin(cx(i), cy(i) - r, cx(i), cy(i) + r, intArrayOf(C.hex(0xD98B4A), C.hex(0x9A4F22))))
        }
        for (i in TrMap.names.indices) {
            val big = i in TrMap.majors; val r = car * (if (big) 1.5f else 1.05f); val fs = u * (if (big) 0.022f else 0.017f); val gap = r + fs * 0.35f; val nm = TrMap.names[i].uppercase()
            when (dirs[i]) {
                0 -> halo(s, nm, cx(i), cy(i) - gap, fs, 1, big)
                1 -> halo(s, nm, cx(i), cy(i) + gap + fs * 0.8f, fs, 1, big)
                2 -> halo(s, nm, cx(i) - gap, cy(i) + fs * 0.33f, fs, 2, big)
                else -> halo(s, nm, cx(i) + gap, cy(i) + fs * 0.33f, fs, 0, big)
            }
        }
        // titlu și legendă pe hartă
        val tw0 = u * 0.27f; val th0 = u * 0.07f; val rx0 = mapX + mw - tw0 - u * 0.015f; val ry0 = mapY + u * 0.015f
        s.rect(rx0, ry0, tw0, th0, Fill.Lin(0f, ry0, 0f, ry0 + th0, intArrayOf(C.hex(0xF7EBC6), C.hex(0xE6D29A))), th0 * 0.2f, C.hex(0x8C6B2E), 1.4f)
        s.text("TRASEE FEROVIARE", rx0 + tw0 / 2, ry0 + th0 * 0.48f, th0 * 0.34f, C.hex(0x8A2A1C), 1, true)
        s.text("ROMÂNIA", rx0 + tw0 / 2, ry0 + th0 * 0.84f, th0 * 0.3f, C.hex(0x8A2A1C), 1, true)
        val lgW = mw * 0.28f; val lgH = mh * 0.17f; val lgX = mapX + 3f; val lgY = mapY + mh - lgH - 3f
        s.rect(lgX, lgY, lgW, lgH, C.alpha(C.hex(0xF7EBC6), 0.93f), 4f, C.hex(0x8C6B2E), 1f)
        s.text("LEGENDĂ", lgX + lgW / 2, lgY + lgH * 0.17f, lgH * 0.14f, brown, 1, true)
        for (c in 0 until 8) { val col = c / 4; val row = c % 4; val ex = lgX + lgW * (0.07f + 0.5f * col); val ey = lgY + lgH * (0.27f + 0.17f * row)
            s.rect(ex, ey, lgW * 0.16f, lgH * 0.12f, cardCol[c], 2f, C.alpha(C.BLACK, 0.5f), 0.8f); s.text(cardName[c].take(5).lowercase(), ex + lgW * 0.2f, ey + lgH * 0.105f, lgH * 0.11f, brown, 0, false) }
        s.unclip()
        s.rect(mapX, mapY, mw, mh, null, 0f, C.alpha(gold, 0.9f), 1.5f)
        // jetoane scor
        for (p in 0..1) { val k = min(gm.rp[p], 103); val cr = cellRect.copyOfRange(k * 4, k * 4 + 4); val r = min(cr[2], cr[3]) * 0.3f
            s.circle(cr[0] + cr[2] * (0.33f + 0.34f * p), cr[1] + cr[3] / 2, r, pCol[p], C.WHITE, 1.4f) }
        // ---- indiciu
        val hintY = pY + mapPanelH + H * 0.02f; val fsH = min(H * 0.018f, W * 0.036f)
        val hint = when {
            gm.winner != ONGOING -> "Partidă încheiată"
            gm.offer.isNotEmpty() -> ctx.names[gm.turn] + " alege biletele"
            gm.closing >= 0 -> "Ultima rundă!"
            gm.drawn == 1 -> ctx.names[gm.turn] + ": mai trage o carte"
            else -> ctx.names[gm.turn] + ": trage cărți, ocupă o rută sau ia bilete"
        }
        s.text(hint, W / 2, hintY, fsH, if (gm.closing >= 0 && gm.winner == ONGOING) C.hex(0xFFB080) else goldL, 1, true)
        if (gm.winner != ONGOING) s.text("Trasee ${gm.rp[0]}/${gm.rp[1]}  •  bilete ${gm.ticketSum[0]}/${gm.ticketSum[1]}  •  drum lung ${gm.bonus[0]}/${gm.bonus[1]}", W / 2, hintY + fsH * 1.5f, fsH * 0.9f, C.alpha(C.WHITE, 0.8f), 1, false)
        // ---- panoul de cărți
        val cpY = hintY + H * 0.012f; val gap = pw * 0.012f; val cpPad = pw * 0.03f; val inner = pw - 2 * cpPad
        val cw = (inner - gap * 6) / 7; val chh = min(cw * 1.35f, H * 0.085f)
        val hw = (inner - gap * 8) / 9; val hhh = min(hw * 1.4f, chh * 0.9f)
        val cpH = titleH + chh + gap * 1.5f + hhh + W * 0.035f
        panel(s, pad, cpY, pw, cpH, "CĂRȚI DE TREN")
        val y0 = cpY + titleH + 2f; var x = pad + cpPad
        deckR = floatArrayOf(x, y0, cw, chh)
        s.rect(x + cw * 0.05f, y0 - chh * 0.03f, cw, chh, C.hex(0x0A1424), chh * 0.12f)
        s.rect(x, y0, cw, chh, Fill.Lin(x, y0, x + cw, y0 + chh, intArrayOf(C.hex(0x27395E), C.hex(0x14203A))), chh * 0.12f, gold, 1.4f)
        s.rect(x + cw * 0.1f, y0 + chh * 0.08f, cw * 0.8f, chh * 0.84f, null, chh * 0.08f, C.alpha(gold, 0.5f), 1f)
        s.text("${gm.deck.size + gm.discard.size}", x + cw / 2, y0 + chh * 0.6f, chh * 0.36f, goldL, 1, true)
        for (i in 0..4) {
            x += cw + gap; faceR[i] = floatArrayOf(x, y0, cw, chh)
            if (gm.face[i] >= 0) cardFace(s, x, y0, cw, chh, gm.face[i], gm.drawn == 1 && gm.face[i] == TR_LOCO) else s.rect(x, y0, cw, chh, null, chh * 0.12f, C.alpha(gold, 0.4f), 1.2f)
        }
        x += cw + gap; tickR = floatArrayOf(x, y0, cw, chh)
        val canT = gm.ticketDeck.isNotEmpty() && ctx.isLegal(90)
        s.rect(x, y0, cw, chh, if (canT) Fill.Lin(x, y0, x + cw, y0 + chh, intArrayOf(C.hex(0xF1CF6B), C.hex(0xC9962A))) else Fill.Solid(C.alpha(C.WHITE, 0.1f)), chh * 0.12f, gold, 1.2f)
        ticketIcon(s, x + cw * 0.22f, y0 + chh * 0.2f, cw * 0.56f, if (canT) C.hex(0x4A3510) else C.alpha(C.WHITE, 0.3f), if (canT) C.hex(0xE0B650) else navy)
        s.text("+ ${gm.ticketDeck.size}", x + cw / 2, y0 + chh * 0.84f, chh * 0.2f, if (canT) C.hex(0x4A3510) else C.alpha(C.WHITE, 0.4f), 1, true)
        // mâna
        val hy = y0 + chh + gap * 1.5f
        for (c in 0..8) { val hx = pad + cpPad + c * (hw + gap); val n = gm.hand[who][c]
            cardFace(s, hx, hy, hw, hhh, c, n == 0, true)
            if (n > 0) { s.circle(hx + hw * 0.8f, hy + hhh * 0.1f, hw * 0.24f, C.WHITE, C.alpha(C.BLACK, 0.4f), 1.2f); s.text("$n", hx + hw * 0.8f, hy + hhh * 0.1f + hw * 0.09f, hw * 0.3f, C.hex(0x23262B), 1, true) } }
        // ---- bilete
        val tpY = cpY + cpH + H * 0.01f
        val tpAvail = H - 0.012f * H - tpY
        val tkW = (inner - gap) / 2; val tkH = tkW * 0.5f
        val tl = gm.tickets[who]; val order = tl.sortedBy { gm.ticketDone(who, it) }
        val piecesH = min(H * 0.065f, W * 0.15f)
        val rowsFit = ((tpAvail - titleH - piecesH - H * 0.03f - W * 0.03f) / (tkH + gap)).toInt().coerceAtLeast(1)
        val rowsNeed = (order.size + 1) / 2; val rows = min(rowsFit, rowsNeed).coerceAtLeast(1)
        val tpH = titleH + rows * (tkH + gap) + W * 0.02f
        panel(s, pad, tpY, pw, tpH, "BILETE DE DESTINAȚIE")
        for (k in 0 until min(order.size, rows * 2)) { val t = net.ticketPool[order[k]]
            ticket(s, pad + cpPad + (k % 2) * (tkW + gap), tpY + titleH + 3f + (k / 2) * (tkH + gap), tkW, tkH, t, gm.ticketDone(who, order[k]), navy) }
        if (order.size > rows * 2) s.text("+ ${order.size - rows * 2}", pad + pw - cpPad, tpY + fsH * 1.6f, fsH, goldL, 2, true)
        if (order.isEmpty()) s.text("Nu ai bilete", W / 2, tpY + titleH + tkH / 2, fsH, C.alpha(C.WHITE, 0.6f), 1, false)
        // ---- piese
        val ppY = tpY + tpH + H * 0.01f; val ppH = min(piecesH + titleH * 0.2f, H - ppY - H * 0.012f)
        if (ppH > piecesH * 0.6f) {
            s.rect(pad, ppY, pw, ppH, Fill.Lin(0f, ppY, 0f, ppY + ppH, intArrayOf(navy2, navy)), W * 0.03f, gold, 1.4f)
            for (p in 0..1) { val ry = ppY + ppH * (0.28f + 0.46f * p); val x0 = pad + pw * 0.05f
                s.circle(x0 + ppH * 0.08f, ry, ppH * 0.13f, pCol[p], C.WHITE, 1f)
                val bw = pw * 0.7f; s.rect(x0 + ppH * 0.3f, ry - ppH * 0.07f, bw, ppH * 0.14f, C.alpha(C.WHITE, 0.12f), ppH * 0.07f)
                s.rect(x0 + ppH * 0.3f, ry - ppH * 0.07f, bw * gm.trains[p] / 45f, ppH * 0.14f, Fill.Lin(0f, ry, bw, ry, intArrayOf(C.dark(pCol[p], 0.15f), C.light(pCol[p], 0.2f))), ppH * 0.07f)
                s.text("${gm.trains[p]} vagoane", pad + pw * 0.95f, ry + ppH * 0.06f, ppH * 0.17f, C.WHITE, 2, true) }
        }
        // ---- alegerea biletelor
        if (gm.offer.isNotEmpty() && gm.winner == ONGOING) {
            val key = gm.offer.joinToString(","); if (key != selKey) { selKey = key; sel = (1 shl gm.offer.size) - 1 }
            s.rect(0f, 0f, W, H, C.alpha(C.BLACK, 0.7f))
            val ow = W * 0.92f; val oh = min(H * 0.56f, W * 1.35f); val oxx = W * 0.04f; val oyy = H * 0.5f - oh / 2
            panel(s, oxx, oyy, ow, oh, null)
            val fs2 = min(oh * 0.055f, W * 0.05f)
            if (who == gm.turn) {
                s.text("ALEGE BILETELE", oxx + ow / 2, oyy + oh * 0.09f, fs2 * 1.15f, goldL, 1, true)
                s.text("păstrează cel puțin ${gm.offerMin}", oxx + ow / 2, oyy + oh * 0.145f, fs2 * 0.8f, C.alpha(C.WHITE, 0.7f), 1, false)
                for (i in gm.offer.indices) { val tk = net.ticketPool[gm.offer[i]]; val rh2 = oh * 0.2f; val ry = oyy + oh * 0.18f + i * (rh2 + oh * 0.02f); val on = (sel shr i) and 1 == 1
                    offR[i] = floatArrayOf(oxx + ow * 0.05f, ry, ow * 0.9f, rh2)
                    ticket(s, offR[i][0], ry, offR[i][2], rh2, tk, false, navy)
                    if (!on) s.rect(offR[i][0], ry, offR[i][2], rh2, C.alpha(navy, 0.72f), rh2 * 0.1f)
                    val kx = offR[i][0] + offR[i][2] - rh2 * 0.3f; s.circle(kx, ry + rh2 * 0.3f, rh2 * 0.15f, if (on) C.hex(0x2F9A48) else C.WHITE, C.alpha(C.BLACK, 0.3f), 1.4f)
                    if (on) s.text("✓", kx, ry + rh2 * 0.3f + rh2 * 0.06f, rh2 * 0.2f, C.WHITE, 1, true) }
                okR = floatArrayOf(oxx + ow * 0.2f, oyy + oh * 0.85f, ow * 0.6f, oh * 0.09f)
                val ok = Integer.bitCount(sel) >= gm.offerMin
                s.rect(okR[0], okR[1], okR[2], okR[3], if (ok) Fill.Lin(0f, okR[1], 0f, okR[1] + okR[3], intArrayOf(C.hex(0xF1CF6B), C.hex(0xC9962A))) else Fill.Solid(C.alpha(C.WHITE, 0.12f)), okR[3] * 0.5f, gold, 1.2f)
                s.text("Păstrează ${Integer.bitCount(sel)}", okR[0] + okR[2] / 2, okR[1] + okR[3] * 0.64f, fs2 * 1.05f, if (ok) C.hex(0x3A2A08) else C.alpha(C.WHITE, 0.4f), 1, true)
            } else s.text("${ctx.names[gm.turn]} alege biletele…", oxx + ow / 2, oyy + oh / 2, fs2, C.WHITE, 1, true)
        }
    }

    override fun tap(x: Float, y: Float) {
        val gm = g as Trains; net = gm.net
        if (gm.offer.isNotEmpty()) {
            if (me(gm) != gm.turn) return
            for (i in gm.offer.indices) if (inR(offR[i], x, y)) { sel = sel xor (1 shl i); return }
            if (inR(okR, x, y) && Integer.bitCount(sel) >= gm.offerMin) ctx.tryMove(1000 + sel)
            return
        }
        for (i in 0..4) if (inR(faceR[i], x, y)) { ctx.tryMove(i); return }
        if (inR(deckR, x, y)) { ctx.tryMove(5); return }
        if (inR(tickR, x, y)) { ctx.tryMove(90); return }
        val car = u * 0.0118f
        var best = -1; var bd = 1e9f
        for (ri in net.routes.indices) { if (gm.blocked(ri)) continue; val sg = rseg(ri, car * 1.45f); val d = seg(x, y, sg[0], sg[1], sg[2], sg[3]); if (d < bd) { bd = d; best = ri } }
        if (best >= 0 && bd < u * 0.04f) {
            var bc = -1; var bn = -1
            for (c in 0 until TR_NC) if (ctx.isLegal(gm.claimMove(best, c)) && gm.hand[gm.turn][c] > bn) { bn = gm.hand[gm.turn][c]; bc = c }
            if (bc >= 0) ctx.tryMove(gm.claimMove(best, bc))
        }
    }
    private fun seg(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float { val ex = x2 - x1; val ey = y2 - y1; val l2 = ex * ex + ey * ey; val t = (((px - x1) * ex + (py - y1) * ey) / l2).coerceIn(0f, 1f); return hypot(px - (x1 + ex * t), py - (y1 + ey * t)) }
}
