package ro.stanescus.duogames

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

/** Trasee feroviare: hartă modernă a României (relief, râuri, vagoane), cărți, bilete. Atingi o rută ca s-o ocupi, sau o carte ca s-o tragi. */
class TrainsView(ctx: Ctx) : GameView(ctx) {
    private val cardCol = intArrayOf(C.hex(0xD9534F), C.hex(0x3F7FD0), C.hex(0x4CA35A), C.hex(0xE8B93A), C.hex(0x4A4F57), C.hex(0x9B6BC4))
    private val ink = C.hex(0x2B302B); private val inkSoft = C.hex(0x6B7268); private val paper = C.hex(0xFBF8EE)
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
    private fun colorOf(p: Int) = if (p == 0) Pal.TEAL else Pal.TERRA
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

    /** Capetele rutei, deplasate lateral când are o rută paralelă. */
    private fun rseg(ri: Int, off: Float): FloatArray {
        val rt = net.routes[ri]; var x1 = cx(rt.a); var y1 = cy(rt.a); var x2 = cx(rt.b); var y2 = cy(rt.b)
        if (rt.twin >= 0) {
            val dx = x2 - x1; val dy = y2 - y1; val l = hypot(dx, dy).coerceAtLeast(1f); val sg = if (ri < rt.twin) 1f else -1f
            val ox = -dy / l * off * sg; val oy = dx / l * off * sg; x1 += ox; y1 += oy; x2 += ox; y2 += oy
        }
        return floatArrayOf(x1, y1, x2, y2)
    }

    // ---------------------------------------------------------------- pictograme
    private fun wagonIcon(s: Scene, x: Float, y: Float, w: Float, c: Int) {   // x,y = stânga-sus
        val h = w * 0.55f
        s.rect(x, y + h * 0.1f, w, h * 0.7f, c, h * 0.2f)
        s.circle(x + w * 0.26f, y + h * 0.92f, h * 0.17f, c); s.circle(x + w * 0.74f, y + h * 0.92f, h * 0.17f, c)
        s.rect(x + w * 0.14f, y + h * 0.28f, w * 0.2f, h * 0.22f, C.alpha(C.WHITE, 0.75f), h * 0.05f); s.rect(x + w * 0.4f, y + h * 0.28f, w * 0.2f, h * 0.22f, C.alpha(C.WHITE, 0.75f), h * 0.05f); s.rect(x + w * 0.66f, y + h * 0.28f, w * 0.2f, h * 0.22f, C.alpha(C.WHITE, 0.75f), h * 0.05f)
    }
    private fun cardIcon(s: Scene, x: Float, y: Float, w: Float, c: Int) { s.rect(x + w * 0.1f, y, w * 0.62f, w * 0.85f, C.alpha(c, 0.55f), w * 0.12f); s.rect(x + w * 0.26f, y + w * 0.1f, w * 0.62f, w * 0.85f, c, w * 0.12f) }
    private fun ticketIcon(s: Scene, x: Float, y: Float, w: Float, c: Int) { val h = w * 0.62f; s.rect(x, y + h * 0.15f, w, h, c, h * 0.18f); s.circle(x, y + h * 0.65f, h * 0.17f, paper); s.circle(x + w, y + h * 0.65f, h * 0.17f, paper) }
    private fun loco(s: Scene, cx: Float, cy: Float, w: Float, c: Int) {
        val h = w * 0.7f
        s.rect(cx - w * 0.5f, cy - h * 0.1f, w * 0.62f, h * 0.45f, c, h * 0.1f); s.rect(cx + w * 0.1f, cy - h * 0.5f, w * 0.38f, h * 0.85f, c, h * 0.12f)
        s.rect(cx - w * 0.38f, cy - h * 0.42f, w * 0.12f, h * 0.35f, c, h * 0.04f)
        s.rect(cx + w * 0.17f, cy - h * 0.38f, w * 0.24f, h * 0.28f, C.alpha(C.BLACK, 0.35f), h * 0.05f)
        for (k in 0..2) s.circle(cx - w * 0.3f + k * w * 0.3f, cy + h * 0.42f, h * 0.16f, c)
    }
    private val cardName = arrayOf("ROȘU", "ALBASTRU", "VERDE", "GALBEN", "NEGRU", "LOCO")
    /** Vagon de tipuri diferite: marfar, vagon de pasageri, cisternă, vagon de serviciu. */
    private fun railcar(s: Scene, c: Int, x: Float, y: Float, w: Float) {
        val h = w * 0.5f; val body = C.alpha(C.WHITE, 0.94f); val dk = C.alpha(C.BLACK, 0.3f)
        when (c) {
            0 -> { s.rect(x, y + h * 0.1f, w, h * 0.65f, body, h * 0.08f); for (k in 1..4) s.line(x + w * k / 5f, y + h * 0.16f, x + w * k / 5f, y + h * 0.7f, dk, 1f) }
            1, 2 -> { s.rect(x, y + h * 0.05f, w, h * 0.7f, body, h * 0.22f); for (k in 0..4) s.rect(x + w * (0.1f + k * 0.17f), y + h * 0.2f, w * 0.11f, h * 0.22f, dk, h * 0.04f) }
            3 -> { s.rect(x + w * 0.08f, y + h * 0.18f, w * 0.84f, h * 0.57f, body, h * 0.08f); s.rect(x + w * 0.3f, y - h * 0.08f, w * 0.4f, h * 0.3f, body, h * 0.08f); s.rect(x + w * 0.4f, y + h * 0.02f, w * 0.2f, h * 0.14f, dk, h * 0.03f) }
            else -> { s.rect(x + w * 0.05f, y + h * 0.15f, w * 0.9f, h * 0.55f, body, h * 0.27f); s.rect(x + w * 0.42f, y + h * 0.02f, w * 0.16f, h * 0.2f, body, h * 0.04f) }
        }
        s.line(x - w * 0.02f, y + h * 0.82f, x + w * 1.02f, y + h * 0.82f, body, h * 0.07f)
        s.circle(x + w * 0.2f, y + h * 0.9f, h * 0.12f, body); s.circle(x + w * 0.8f, y + h * 0.9f, h * 0.12f, body)
    }
    private fun cardFace(s: Scene, x: Float, y: Float, w: Float, h: Float, c: Int, dim: Boolean = false) {
        s.softShadowRect(x, y, w, h, h * 0.14f, h * 0.06f, 0.28f, h * 0.04f)
        s.rect(x, y, w, h, Fill.Lin(x, y, x + w, y + h, intArrayOf(C.light(cardCol[c], 0.22f), C.dark(cardCol[c], 0.1f))), h * 0.14f, C.alpha(C.BLACK, 0.35f), 1.2f)
        s.rect(x + w * 0.07f, y + h * 0.06f, w * 0.86f, h * 0.88f, null, h * 0.1f, C.alpha(C.WHITE, 0.45f), 1.2f)
        s.rect(x + w * 0.1f, y + h * 0.08f, w * 0.8f, h * 0.28f, C.alpha(C.WHITE, 0.15f), h * 0.1f)
        if (c == 5) loco(s, x + w / 2, y + h * 0.4f, w * 0.66f, C.alpha(C.WHITE, 0.96f)) else railcar(s, c, x + w * 0.14f, y + h * 0.22f, w * 0.72f)
        s.text(cardName[c], x + w / 2, y + h * 0.84f, w * 0.15f, C.alpha(C.WHITE, 0.95f), 1, true)
        if (dim) s.rect(x, y, w, h, C.alpha(paper, 0.6f), h * 0.14f)
    }
    /** Harta mică a României cu linia dintre cele două orașe ale biletului. */
    private fun miniMap(s: Scene, x: Float, y: Float, w: Float, h: Float, a: Int, b: Int, done: Boolean) {
        val ol = TrMap.outline; val xy = FloatArray(ol.size * 2)
        for (i in ol.indices) { xy[i * 2] = x + TrMap.nx(ol[i][0]) * w; xy[i * 2 + 1] = y + TrMap.ny(ol[i][1]) * h }
        s.poly(xy, Fill.Solid(C.hex(0xE9E0BD)), C.hex(0xB9AE86), 1f)
        val x1 = x + TrMap.pos[a].first * w; val y1 = y + TrMap.pos[a].second * h; val x2 = x + TrMap.pos[b].first * w; val y2 = y + TrMap.pos[b].second * h
        val lc = if (done) C.hex(0x4CA35A) else C.hex(0xC0623A)
        s.line(x1, y1, x2, y2, lc, w * 0.045f); s.circle(x1, y1, w * 0.07f, lc); s.circle(x2, y2, w * 0.07f, lc)
    }
    private fun pill(s: Scene, t: String, x: Float, y: Float, fs: Float, bold: Boolean, align: Int) {
        val w = t.length * fs * 0.52f + fs * 0.9f; val h = fs * 1.5f
        val x0 = when (align) { 1 -> x - w / 2; 2 -> x - w; else -> x }
        s.rect(x0, y - h * 0.62f, w, h, C.alpha(paper, 0.72f), h * 0.5f)
        s.text(t, x0 + w / 2, y + fs * 0.33f, fs, ink, 1, bold)
    }

    override fun draw(s: Scene) {
        val gm = g as Trains; val who = me(gm); net = gm.net
        u = min(W, H * 0.5f)
        s.rect(0f, 0f, W, H, Fill.Lin(0f, 0f, 0f, H, intArrayOf(C.hex(0xF8F3E4), C.hex(0xE7EEDD))))
        // ---- antet
        val hdrY = H * 0.012f; val hdrH = min(H * 0.08f, W * 0.18f)
        for (p in 0..1) {
            val x = W * (if (p == 0) 0.03f else 0.515f); val w = W * 0.455f; val on = gm.turn == p && gm.winner == ONGOING
            s.softShadowRect(x, hdrY, w, hdrH, hdrH * 0.28f, hdrH * 0.08f, 0.22f, hdrH * 0.04f)
            s.rect(x, hdrY, w, hdrH, paper, hdrH * 0.28f, if (on) colorOf(p) else C.alpha(C.BLACK, 0.08f), if (on) 2.5f else 1f)
            s.circle(x + hdrH * 0.5f, hdrY + hdrH * 0.5f, hdrH * 0.3f, Fill.Lin(x, hdrY, x + hdrH, hdrY + hdrH, intArrayOf(C.light(colorOf(p), 0.25f), C.dark(colorOf(p), 0.1f))))
            s.text(ctx.names[p].take(1).uppercase(), x + hdrH * 0.5f, hdrY + hdrH * 0.6f, hdrH * 0.32f, C.WHITE, 1, true)
            s.text(ctx.names[p].take(8), x + hdrH * 0.95f, hdrY + hdrH * 0.36f, hdrH * 0.27f, ink, 0, true)
            s.text("${gm.rp[p]}", x + w - hdrH * 0.25f, hdrY + hdrH * 0.4f, hdrH * 0.4f, colorOf(p), 2, true)
            val iy = hdrY + hdrH * 0.6f; val fs = hdrH * 0.22f; val iw = hdrH * 0.21f
            val slot = (w - hdrH * 0.95f - hdrH * 0.1f) / 3; var ix = x + hdrH * 0.95f
            wagonIcon(s, ix, iy, iw, inkSoft); s.text("${gm.trains[p]}", ix + iw * 1.2f, iy + fs * 0.85f, fs, ink, 0, true); ix += slot
            cardIcon(s, ix, iy, iw * 0.8f, inkSoft); s.text("${gm.hand[p].sum()}", ix + iw * 1.1f, iy + fs * 0.85f, fs, ink, 0, true); ix += slot
            ticketIcon(s, ix, iy, iw, inkSoft); s.text("${gm.tickets[p].size}", ix + iw * 1.25f, iy + fs * 0.85f, fs, ink, 0, true)
        }
        // ---- harta
        val cardX = W * 0.03f; val cardW = W * 0.94f; val cardY = hdrY + hdrH + H * 0.014f
        val aspect = 1.05f
        mw = cardW * 0.94f; mh = min(mw / aspect, H * 0.5f); if (mh * aspect < mw) mw = mh * aspect
        val boxH = mh + cardW * 0.06f
        mx = cardX + (cardW - mw) / 2; my = cardY + (boxH - mh) / 2
        s.softShadowRect(cardX, cardY, cardW, boxH, W * 0.04f, W * 0.012f, 0.25f, W * 0.006f)
        s.rect(cardX, cardY, cardW, boxH, Fill.Lin(0f, cardY, 0f, cardY + boxH, intArrayOf(C.hex(0xD6EAF1), C.hex(0xB5D6E4))), W * 0.04f)
        s.clip(cardX, cardY, cardW, boxH)
        // valuri discrete în mare
        for (k in 0 until 9) { val wx = px(28.9 + (k % 3) * 0.35); val wy = py(43.85 + (k / 3) * 0.28 + 0.15); s.line(wx - u * 0.02f, wy, wx, wy - u * 0.008f, C.alpha(C.WHITE, 0.6f), u * 0.004f); s.line(wx, wy - u * 0.008f, wx + u * 0.02f, wy, C.alpha(C.WHITE, 0.6f), u * 0.004f) }
        val ol = TrMap.outline; val xy = FloatArray(ol.size * 2); for (i in ol.indices) { xy[i * 2] = px(ol[i][0]); xy[i * 2 + 1] = py(ol[i][1]) }
        val sh = FloatArray(xy.size); for (i in xy.indices step 2) { sh[i] = xy[i] + u * 0.008f; sh[i + 1] = xy[i + 1] + u * 0.012f }
        s.poly(sh, Fill.Solid(C.alpha(C.hex(0x2A5A70), 0.22f)))
        s.poly(xy, Fill.Lin(mx, my, mx + mw, my + mh, intArrayOf(C.hex(0xF3EAC9), C.hex(0xE6E3BC))), C.hex(0xFFFFFF), u * 0.012f)
        s.poly(xy, null, C.hex(0xB9AE86), u * 0.0035f)
        // zone de relief (pete moi)
        fun blob(lon: Double, lat: Double, r: Float, c: Int, a: Float) { s.circle(px(lon), py(lat), r, Fill.Rad(px(lon), py(lat), r, intArrayOf(C.alpha(c, a), C.alpha(c, 0f)))) }
        blob(21.6, 46.0, mw * 0.16f, C.hex(0x9CCB86), 0.55f); blob(26.0, 44.5, mw * 0.2f, C.hex(0x9CCB86), 0.5f); blob(27.0, 47.0, mw * 0.12f, C.hex(0xB7D68E), 0.45f); blob(24.0, 46.6, mw * 0.1f, C.hex(0xB7D68E), 0.4f)
        blob(25.6, 46.2, mw * 0.17f, C.hex(0xB69A6C), 0.4f); blob(24.4, 45.65, mw * 0.18f, C.hex(0xB69A6C), 0.4f); blob(23.0, 45.4, mw * 0.14f, C.hex(0xB69A6C), 0.35f); blob(24.6, 47.6, mw * 0.12f, C.hex(0xB69A6C), 0.35f); blob(22.9, 46.45, mw * 0.1f, C.hex(0xB69A6C), 0.3f)
        blob(29.2, 45.0, mw * 0.1f, C.hex(0x8EC9A0), 0.6f)
        // râuri
        for ((k, rv) in rivers.withIndex()) for (i in 0 until rv.size - 1) { val a = rv[i]; val b = rv[i + 1]; s.line(px(a[0]), py(a[1]), px(b[0]), py(b[1]), C.alpha(C.hex(0x7FB6D6), 0.9f), u * (if (k == 5) 0.0035f else 0.0055f)) }
        for (i in 0 until TrMap.danube.size - 1) { val a = TrMap.danube[i]; val b = TrMap.danube[i + 1]; s.line(px(a[0]), py(a[1]), px(b[0]), py(b[1]), C.hex(0xFFFFFF), u * 0.02f); s.line(px(a[0]), py(a[1]), px(b[0]), py(b[1]), C.hex(0x7FB6D6), u * 0.014f) }
        // munți
        for (list in listOf(TrMap.carpathians, TrMap.mountainsWest)) {
            for (i in 0 until list.size - 1) {
                val a = list[i]; val b = list[i + 1]
                for (k in 0..4) { val t = k / 5f + 0.05f * ((i * 3 + k) % 3 - 1); val x = px(a[0] + (b[0] - a[0]) * t); val y = py(a[1] + (b[1] - a[1]) * t) + (if ((i + k) % 2 == 0) -u * 0.012f else u * 0.014f); val sz = u * (0.02f + 0.008f * ((i + k * 2) % 3))
                    s.poly(floatArrayOf(x - sz, y + sz * 0.7f, x, y - sz * 1.0f, x, y + sz * 0.7f), Fill.Solid(C.hex(0xCDBE98)))
                    s.poly(floatArrayOf(x, y - sz * 1.0f, x + sz, y + sz * 0.7f, x, y + sz * 0.7f), Fill.Solid(C.hex(0xA99A74)))
                    s.poly(floatArrayOf(x - sz * 0.28f, y - sz * 0.3f, x, y - sz * 1.0f, x + sz * 0.28f, y - sz * 0.3f), Fill.Solid(C.alpha(C.WHITE, 0.9f))) }
            }
        }
        s.text("Marea Neagră", px(28.95), py(44.55), u * 0.026f, C.hex(0x5C8CA6), 1, false)
        s.text("Dunărea", px(25.3), py(43.72), u * 0.024f, C.hex(0x5C8CA6), 1, false)
        s.text("CARPAȚI", px(25.55), py(46.78), u * 0.022f, C.alpha(C.hex(0x7E7152), 0.8f), 1, true)
        val car = u * 0.0118f
        // ---- rute
        for ((ri, rt) in net.routes.withIndex()) {
            val sg = rseg(ri, car * 1.45f); val x1 = sg[0]; val y1 = sg[1]; val x2 = sg[2]; val y2 = sg[3]; val o = gm.owner[ri]
            val dead = o < 0 && rt.twin >= 0 && gm.owner[rt.twin] >= 0
            if (ctx.lastMove in 100..999 && (ctx.lastMove - 100) / 5 == ri) s.line(x1, y1, x2, y2, C.alpha(C.hex(0xFFC83D), 0.6f), car * 4.2f)
            if (dead) { s.line(x1, y1, x2, y2, C.alpha(C.hex(0x8A7F5E), 0.3f), car * 0.5f); continue }
            s.line(x1, y1, x2, y2, C.alpha(C.hex(0x40382A), 0.22f), car * 2.7f)
            val ang = Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).toFloat()
            val seg = hypot(x2 - x1, y2 - y1) / rt.len; val wl = seg * 0.8f; val wh = car * 1.55f
            val base = if (o >= 0) colorOf(o) else if (rt.col < 0) C.hex(0xCFCAB9) else cardCol[rt.col]
            for (k in 0 until rt.len) {
                val t = (k + 0.5f) / rt.len; val ccx = x1 + (x2 - x1) * t; val ccy = y1 + (y2 - y1) * t
                s.push(ccx, ccy, ang)
                s.rect(ccx - wl / 2 + 0.8f, ccy - wh / 2 + 1.4f, wl, wh, C.alpha(C.BLACK, 0.25f), wh * 0.3f)
                s.rect(ccx - wl / 2, ccy - wh / 2, wl, wh, Fill.Lin(0f, ccy - wh / 2, 0f, ccy + wh / 2, intArrayOf(C.light(base, 0.3f), C.dark(base, if (o >= 0) 0.15f else 0.08f))), wh * 0.3f, C.alpha(C.dark(base, 0.5f), 0.9f), 1.1f)
                if (o >= 0) { s.rect(ccx - wl * 0.3f, ccy - wh * 0.2f, wl * 0.2f, wh * 0.4f, C.alpha(C.WHITE, 0.85f), wh * 0.08f); s.rect(ccx + wl * 0.1f, ccy - wh * 0.2f, wl * 0.2f, wh * 0.4f, C.alpha(C.WHITE, 0.85f), wh * 0.08f) }
                else s.rect(ccx - wl * 0.38f, ccy - wh * 0.38f, wl * 0.76f, wh * 0.2f, C.alpha(C.WHITE, 0.3f), wh * 0.1f)
                s.pop()
            }
        }
        // ---- orașe
        val goal = HashSet<Int>(); if (who in 0..1) for (t in gm.tickets[who]) if (!gm.ticketDone(who, t)) { goal.add(net.ticketPool[t][0]); goal.add(net.ticketPool[t][1]) }
        for (i in TrMap.names.indices) {
            val big = i in TrMap.majors; val r = car * (if (big) 1.55f else 1.1f)
            if (i in goal) s.circle(cx(i), cy(i), r * 2.3f, Fill.Rad(cx(i), cy(i), r * 2.3f, intArrayOf(C.alpha(C.hex(0xFFB300), 0.9f), C.alpha(C.hex(0xFFB300), 0f))))
            s.circle(cx(i) + 0.8f, cy(i) + 1.6f, r, C.alpha(C.BLACK, 0.3f))
            s.circle(cx(i), cy(i), r, C.WHITE, C.hex(0x4A4A3C), 1.6f)
            s.circle(cx(i), cy(i), r * 0.62f, if (big) Fill.Lin(cx(i), cy(i) - r, cx(i), cy(i) + r, intArrayOf(C.hex(0xFFD968), C.hex(0xE0A21F))) else Fill.Solid(C.hex(0x7FAA84)))
        }
        for (i in TrMap.names.indices) {
            val big = i in TrMap.majors; val r = car * (if (big) 1.55f else 1.1f); val fs = u * (if (big) 0.025f else 0.02f); val gap = r + fs * 0.3f
            when (dirs[i]) {
                0 -> pill(s, TrMap.names[i], cx(i), cy(i) - gap - fs * 0.4f, fs, big, 1)
                1 -> pill(s, TrMap.names[i], cx(i), cy(i) + gap + fs * 0.7f, fs, big, 1)
                2 -> pill(s, TrMap.names[i], cx(i) - gap, cy(i), fs, big, 2)
                else -> pill(s, TrMap.names[i], cx(i) + gap, cy(i), fs, big, 0)
            }
        }
        s.unclip()
        s.rect(cardX, cardY, cardW, boxH, null, W * 0.04f, C.hex(0x23364F), 5f)
        s.rect(cardX + 4f, cardY + 4f, cardW - 8f, boxH - 8f, null, W * 0.037f, C.alpha(C.hex(0xE0B44A), 0.9f), 1.4f)
        val tw0 = u * 0.32f; val th0 = u * 0.07f
        val rx0 = cardX + u * 0.05f; val ry0 = cardY + u * 0.05f
        s.rect(rx0, ry0, tw0, th0, C.alpha(paper, 0.92f), th0 * 0.3f, C.hex(0xB9954A), 1.3f)
        s.text("Trasee feroviare", rx0 + tw0 / 2, ry0 + th0 * 0.52f, th0 * 0.42f, C.hex(0x7A2E22), 1, true)
        s.text("România", rx0 + tw0 / 2, ry0 + th0 * 0.86f, th0 * 0.3f, inkSoft, 1, false)
        // ---- indiciu
        val hintY = cardY + boxH + H * 0.027f; val fsH = min(H * 0.019f, W * 0.036f)
        val hint = when {
            gm.winner != ONGOING -> "Partidă încheiată"
            gm.offer.isNotEmpty() -> ctx.names[gm.turn] + " alege biletele"
            gm.closing >= 0 -> "Ultima rundă!"
            gm.drawn == 1 -> ctx.names[gm.turn] + ": mai trage o carte"
            else -> ctx.names[gm.turn] + ": trage cărți, ocupă o rută sau ia bilete"
        }
        s.text(hint, W / 2, hintY, fsH, if (gm.closing >= 0 && gm.winner == ONGOING) C.hex(0xC0623A) else inkSoft, 1, true)
        // ---- piața de cărți
        val gap = W * 0.012f; val cw = (W * 0.94f - gap * 6) / 7; val chh = min(cw * 1.3f, H * 0.09f); val y0 = hintY + H * 0.014f
        var x = W * 0.03f
        deckR = floatArrayOf(x, y0, cw, chh)
        s.softShadowRect(x - 2f, y0 - 3f, cw, chh, chh * 0.14f, chh * 0.04f, 0.2f)
        s.rect(x + cw * 0.05f, y0 - chh * 0.04f, cw, chh, C.hex(0x2C4A66), chh * 0.14f)
        s.rect(x, y0, cw, chh, Fill.Lin(x, y0, x + cw, y0 + chh, intArrayOf(C.hex(0x4E7699), C.hex(0x2F5273))), chh * 0.14f, C.alpha(C.WHITE, 0.5f), 1.5f)
        s.rect(x + cw * 0.1f, y0 + chh * 0.1f, cw * 0.8f, chh * 0.8f, null, chh * 0.1f, C.alpha(C.WHITE, 0.35f), 1.2f)
        s.text("${gm.deck.size + gm.discard.size}", x + cw / 2, y0 + chh * 0.62f, chh * 0.38f, C.WHITE, 1, true)
        for (i in 0..4) {
            x += cw + gap; faceR[i] = floatArrayOf(x, y0, cw, chh)
            if (gm.face[i] >= 0) cardFace(s, x, y0, cw, chh, gm.face[i], gm.drawn == 1 && gm.face[i] == 5) else s.rect(x, y0, cw, chh, null, chh * 0.14f, C.alpha(C.BLACK, 0.2f), 1.5f)
        }
        x += cw + gap; tickR = floatArrayOf(x, y0, cw, chh)
        val canT = gm.ticketDeck.isNotEmpty() && ctx.isLegal(90)
        s.softShadowRect(x, y0, cw, chh, chh * 0.14f, chh * 0.05f, 0.22f, chh * 0.03f)
        s.rect(x, y0, cw, chh, if (canT) Fill.Lin(x, y0, x + cw, y0 + chh, intArrayOf(C.hex(0xF1CF6B), C.hex(0xD9A62E))) else Fill.Solid(C.alpha(C.BLACK, 0.12f)), chh * 0.14f, C.alpha(C.BLACK, 0.2f), 1f)
        ticketIcon(s, x + cw * 0.22f, y0 + chh * 0.22f, cw * 0.56f, if (canT) C.hex(0x5A4210) else C.alpha(C.BLACK, 0.3f))
        s.text("+ ${gm.ticketDeck.size}", x + cw / 2, y0 + chh * 0.82f, chh * 0.2f, if (canT) C.hex(0x5A4210) else C.alpha(C.BLACK, 0.4f), 1, true)
        // ---- mâna mea
        val hy = y0 + chh + H * 0.016f; val hh = chh * 0.9f
        s.text(if (who == 0 || who == 1) "Cărțile tale" else "", W * 0.035f, hy - H * 0.004f, fsH * 0.9f, inkSoft, 0, true)
        val hy2 = hy + H * 0.006f
        for (c in 0..5) { val hx = W * 0.03f + c * (cw + gap); val n = gm.hand[who][c]
            cardFace(s, hx, hy2, cw, hh, c, n == 0)
            if (n > 0) { s.circle(hx + cw * 0.84f, hy2 + hh * 0.12f, cw * 0.22f, C.WHITE, C.alpha(C.BLACK, 0.3f), 1.2f); s.text("$n", hx + cw * 0.84f, hy2 + hh * 0.12f + cw * 0.08f, cw * 0.27f, ink, 1, true) } }
        // ---- bilete
        val tyTitle = hy2 + hh + H * 0.03f
        s.text("Biletele tale", W * 0.035f, tyTitle, fsH * 0.9f, inkSoft, 0, true)
        val tl = gm.tickets[who]; val order = tl.sortedBy { gm.ticketDone(who, it) }
        val rh = min(H * 0.044f, W * 0.095f); val rg = rh * 0.16f; var ty = tyTitle + H * 0.01f
        val room = ((H - H * 0.012f - ty) / (rh + rg)).toInt().coerceAtLeast(1)
        val shown = if (order.size > room) room - 1 else order.size
        for (k in 0 until shown) {
            val t = net.ticketPool[order[k]]; val done = gm.ticketDone(who, order[k]); val tw = W * 0.94f; val tx = W * 0.03f
            s.softShadowRect(tx, ty, tw, rh, rh * 0.25f, rh * 0.08f, 0.16f, rh * 0.03f)
            s.rect(tx, ty, tw, rh, paper, rh * 0.25f, C.alpha(C.BLACK, 0.08f), 1f)
            s.rect(tx, ty, rh * 0.28f, rh, if (done) C.hex(0x4CA35A) else C.hex(0xE0A21F), rh * 0.25f)
            miniMap(s, tx + rh * 0.5f, ty + rh * 0.12f, rh * 1.05f, rh * 0.76f, t[0], t[1], done)
            s.text(TrMap.names[t[0]] + "  →  " + TrMap.names[t[1]], tx + rh * 1.8f, ty + rh * 0.64f, rh * 0.42f, if (done) inkSoft else ink, 0, !done)
            s.circle(tx + tw - rh * 0.55f, ty + rh / 2, rh * 0.34f, if (done) C.hex(0x4CA35A) else C.hex(0xE0A21F))
            s.text("${t[2]}", tx + tw - rh * 0.55f, ty + rh * 0.64f, rh * 0.38f, C.WHITE, 1, true)
            if (done) s.text("✓", tx + tw - rh * 1.3f, ty + rh * 0.68f, rh * 0.5f, C.hex(0x4CA35A), 1, true)
            ty += rh + rg
        }
        if (order.size > shown) s.text("+ ${order.size - shown} bilete", W / 2, ty + rh * 0.6f, fsH, inkSoft, 1, true)
        if (gm.winner != ONGOING) s.text("Trasee ${gm.rp[0]}/${gm.rp[1]}  •  bilete ${gm.ticketSum[0]}/${gm.ticketSum[1]}  •  drum lung ${gm.bonus[0]}/${gm.bonus[1]}", W / 2, hintY + fsH * 1.5f, fsH * 0.9f, inkSoft, 1, false)
        // ---- alegerea biletelor
        if (gm.offer.isNotEmpty() && gm.winner == ONGOING) {
            val key = gm.offer.joinToString(","); if (key != selKey) { selKey = key; sel = (1 shl gm.offer.size) - 1 }
            s.rect(0f, 0f, W, H, C.alpha(C.hex(0x1D261F), 0.62f))
            val pw = W * 0.92f; val ph = min(H * 0.52f, W * 1.25f); val pxx = W * 0.04f; val pyy = H * 0.5f - ph / 2
            s.softShadowRect(pxx, pyy, pw, ph, W * 0.05f, W * 0.02f, 0.35f, W * 0.01f)
            s.rect(pxx, pyy, pw, ph, paper, W * 0.05f)
            val fs2 = min(ph * 0.06f, W * 0.05f)
            if (who == gm.turn) {
                s.text("Alege biletele", pxx + pw / 2, pyy + ph * 0.09f, fs2 * 1.15f, ink, 1, true)
                s.text("păstrează cel puțin ${gm.offerMin}", pxx + pw / 2, pyy + ph * 0.145f, fs2 * 0.8f, inkSoft, 1, false)
                for (i in gm.offer.indices) { val t = net.ticketPool[gm.offer[i]]; val rh2 = ph * 0.17f; val ry = pyy + ph * 0.19f + i * (rh2 + ph * 0.025f); val on = (sel shr i) and 1 == 1
                    offR[i] = floatArrayOf(pxx + pw * 0.04f, ry, pw * 0.92f, rh2)
                    s.rect(offR[i][0], ry, offR[i][2], rh2, if (on) C.hex(0xE4F1E4) else C.hex(0xF0EBDD), rh2 * 0.2f, if (on) C.hex(0x4CA35A) else C.alpha(C.BLACK, 0.1f), if (on) 2.5f else 1f)
                    miniMap(s, offR[i][0] + pw * 0.03f, ry + rh2 * 0.1f, rh2 * 1.1f, rh2 * 0.8f, t[0], t[1], false)
                    s.text(TrMap.names[t[0]] + " → " + TrMap.names[t[1]], offR[i][0] + rh2 * 1.35f, ry + rh2 * 0.45f, fs2 * 0.76f, ink, 0, true)
                    s.text("${t[2]} puncte  •  ${gm.dist(t[0], t[1])} vagoane", offR[i][0] + rh2 * 1.35f, ry + rh2 * 0.8f, fs2 * 0.72f, inkSoft, 0, false)
                    val kx = offR[i][0] + offR[i][2] - rh2 * 0.36f; s.circle(kx, ry + rh2 / 2, rh2 * 0.19f, if (on) C.hex(0x4CA35A) else C.WHITE, C.alpha(C.BLACK, 0.25f), 1.5f)
                    if (on) s.text("✓", kx, ry + rh2 * 0.62f, rh2 * 0.26f, C.WHITE, 1, true) }
                okR = floatArrayOf(pxx + pw * 0.2f, pyy + ph * 0.84f, pw * 0.6f, ph * 0.1f)
                val ok = Integer.bitCount(sel) >= gm.offerMin
                s.rect(okR[0], okR[1], okR[2], okR[3], if (ok) Fill.Lin(0f, okR[1], 0f, okR[1] + okR[3], intArrayOf(C.hex(0x5BB36A), C.hex(0x3E8E4D))) else Fill.Solid(C.alpha(C.BLACK, 0.12f)), okR[3] * 0.5f)
                s.text("Păstrează ${Integer.bitCount(sel)}", okR[0] + okR[2] / 2, okR[1] + okR[3] * 0.64f, fs2 * 1.05f, if (ok) C.WHITE else C.alpha(C.BLACK, 0.4f), 1, true)
            } else s.text("${ctx.names[gm.turn]} alege biletele…", pxx + pw / 2, pyy + ph / 2, fs2, ink, 1, true)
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
            for (c in 0..4) if (ctx.isLegal(gm.claimMove(best, c)) && gm.hand[gm.turn][c] > bn) { bn = gm.hand[gm.turn][c]; bc = c }
            if (bc >= 0) ctx.tryMove(gm.claimMove(best, bc))
        }
    }
    private fun seg(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float { val ex = x2 - x1; val ey = y2 - y1; val l2 = ex * ex + ey * ey; val t = (((px - x1) * ex + (py - y1) * ey) / l2).coerceIn(0f, 1f); return hypot(px - (x1 + ex * t), py - (y1 + ey * t)) }
}
