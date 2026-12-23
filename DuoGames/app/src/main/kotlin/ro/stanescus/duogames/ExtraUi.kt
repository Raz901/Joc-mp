package ro.stanescus.duogames

import kotlin.math.*

/** Cruce de direcții (0 sus, 1 dreapta, 2 jos, 3 stânga) ca butoane atinse. */
fun CardView.dpad(s: Scene, cx: Float, cy: Float, bs: Float) {
    val names = arrayOf("▲", "▶", "▼", "◀"); val ox = intArrayOf(0, 1, 0, -1); val oy = intArrayOf(-1, 0, 1, 0)
    for (d in 0..3) { val x = cx + ox[d] * bs * 1.15f - bs / 2; val y = cy + oy[d] * bs * 1.15f - bs / 2; val on = ctx.isLegal(d)
        s.rect(x, y, bs, bs, if (on) Pal.SAGE else C.alpha(Pal.SAGE, 0.3f), bs * 0.28f, C.alpha(C.WHITE, 0.4f), 1.5f); s.text(names[d], x + bs / 2, y + bs * 0.68f, bs * 0.5f, C.WHITE, 1, true)
        if (on) addHit(x, y, bs, bs, BTN + d) }
}

// ============================================================ Sudoku duel
class SudokuView(ctx: Ctx) : CardView(ctx) {
    private var sel = -1
    private var given: IntArray? = null
    override fun reset() { sel = -1 }
    override fun draw(s: Scene) {
        begin(s, 2); val gm = g as SudokuDuel
        if (given == null) given = SudokuDuel(gm.seed, gm.holes).grid
        lab(s, "${ctx.names[0]}: ${gm.score[0]}", W * 0.27f, H * 0.04f, col = if (gm.turn == 0) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f)); lab(s, "${ctx.names[1]}: ${gm.score[1]}", W * 0.73f, H * 0.04f, col = if (gm.turn == 1) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f))
        val cs = min(W * 0.96f / 9, H * 0.56f / 9); val x0 = (W - cs * 9) / 2; val y0 = H * 0.07f
        s.softShadowRect(x0, y0, cs * 9, cs * 9, cs * 0.2f, cs * 0.3f, 0.45f, cs * 0.1f); s.rect(x0, y0, cs * 9, cs * 9, C.hex(0xF7F1E1), cs * 0.12f)
        if (sel >= 0) { s.rect(x0 + (sel % 9) * cs, y0 + (sel / 9) * cs, cs, cs, C.alpha(C.hex(0xFFD54F), 0.5f)) }
        for (i in 0..9) { val w = if (i % 3 == 0) 3f else 1f; s.line(x0 + i * cs, y0, x0 + i * cs, y0 + 9 * cs, C.alpha(C.BLACK, if (i % 3 == 0) 0.8f else 0.3f), w); s.line(x0, y0 + i * cs, x0 + 9 * cs, y0 + i * cs, C.alpha(C.BLACK, if (i % 3 == 0) 0.8f else 0.3f), w) }
        for (i in 0 until 81) { val v = gm.grid[i]; if (v == 0) { if (ctx.isLegal(i * 9) && sel < 0) { } ; addHit(x0 + (i % 9) * cs, y0 + (i / 9) * cs, cs, cs, i); continue }
            val gv = given!![i] != 0; s.text(v.toString(), x0 + (i % 9 + 0.5f) * cs, y0 + (i / 9 + 0.74f) * cs, cs * 0.62f, if (gv) C.hex(0x23201C) else Pal.TEAL, 1, true) }
        if (gm.lastCell >= 0) s.rect(x0 + (gm.lastCell % 9) * cs + 2, y0 + (gm.lastCell / 9) * cs + 2, cs - 4, cs - 4, null, 4f, if (gm.lastOk) C.hex(0x66BB6A) else C.hex(0xEF5350), 3f)
        // tastatură
        val ky = y0 + cs * 9 + H * 0.04f; val kw = min(W * 0.1f, H * 0.065f); val gap = kw * 0.15f; val kx = (W - (9 * kw + 8 * gap)) / 2
        for (d in 1..9) { val x = kx + (d - 1) * (kw + gap); val on = sel >= 0 && ctx.isLegal(sel * 9 + d - 1) && gm.grid[sel] == 0 && !gm.wrong[sel][d]
            s.rect(x, ky, kw, kw * 1.2f, if (on) Pal.SAGE else C.alpha(Pal.SAGE, 0.3f), kw * 0.2f, C.alpha(C.WHITE, 0.4f), 1.5f); s.text(d.toString(), x + kw / 2, ky + kw * 0.85f, kw * 0.6f, C.WHITE, 1, true); if (on) addHit(x, ky, kw, kw * 1.2f, BTN + sel * 9 + d - 1) }
        lab(s, "Alege celula, apoi cifra • corect +1, greșit −1", W / 2, ky + kw * 1.2f + H * 0.045f, H * 0.02f, C.alpha(C.WHITE, 0.7f))
    }
    override fun onTag(tag: Int) { sel = if (sel == tag) -1 else tag }
    override fun tap(x: Float, y: Float) { val t = hitAt(x, y) ?: return; if (t >= BTN) { if (ctx.tryMove(t - BTN)) sel = -1; return }; onTag(t) }
}

// ============================================================ Puzzle glisant
class SlidingView(ctx: Ctx) : CardView(ctx) {
    override fun draw(s: Scene) {
        begin(s, 2); val gm = g as SlidingDuel; val n = gm.n
        val bi = if (ctx.mode == 0) ctx.seat else gm.turn
        lab(s, "${ctx.names[1 - bi]}: ${gm.movesMade[1 - bi]} mutări", W / 2, H * 0.04f, H * 0.024f, C.alpha(C.WHITE, 0.75f))
        mini(s, gm.b[1 - bi], n, W / 2 - W * 0.12f, H * 0.055f, W * 0.24f)
        val sz = min(W * 0.92f, H * 0.62f); val x0 = (W - sz) / 2; val y0 = H * 0.2f; val cs = sz / n
        lab(s, "${ctx.names[bi]}: ${gm.movesMade[bi]} mutări${if (bi == gm.turn) "  •  rândul tău" else ""}", W / 2, y0 - H * 0.015f, H * 0.026f)
        s.softShadowRect(x0, y0, sz, sz, cs * 0.15f, cs * 0.2f, 0.5f, cs * 0.06f); Tex.wood(s, x0 - 6, y0 - 6, sz + 12, sz + 12, C.hex(0x6B4429), 3L, false, cs * 0.12f, 30)
        s.rect(x0, y0, sz, sz, C.hex(0x2A1F18))
        for (i in 0 until n * n) { val v = gm.b[bi][i]; if (v == 0) continue; val x = x0 + (i % n) * cs; val y = y0 + (i / n) * cs
            s.softShadowRect(x + 3, y + 3, cs - 6, cs - 6, cs * 0.1f, cs * 0.06f, 0.4f, cs * 0.03f)
            s.rect(x + 3, y + 3, cs - 6, cs - 6, Fill.Lin(x, y, x + cs, y + cs, intArrayOf(C.hex(0xE9D6A8), C.hex(0xC9A86C))), cs * 0.1f, C.alpha(C.BLACK, 0.35f), 1.2f)
            s.text(v.toString(), x + cs / 2, y + cs * 0.67f, cs * 0.46f, C.hex(0x3A2412), 1, true); if (bi == gm.turn) addHit(x, y, cs, cs, i) }
    }
    private fun mini(s: Scene, a: IntArray, n: Int, x0: Float, y0: Float, sz: Float) { val cs = sz / n; s.rect(x0, y0, sz, sz, C.alpha(C.BLACK, 0.3f), 6f); for (i in 0 until n * n) if (a[i] != 0) s.rect(x0 + (i % n) * cs + 1, y0 + (i / n) * cs + 1, cs - 2, cs - 2, C.alpha(C.hex(0xE9D6A8), if (a[i] == i + 1) 0.95f else 0.5f), 3f) }
    override fun onTag(tag: Int) { ctx.tryMove(tag) }
}

// ============================================================ Duel de calcul
class MathView(ctx: Ctx) : CardView(ctx) {
    override fun draw(s: Scene) {
        begin(s, 2); val gm = g as MathDuel
        lab(s, "${ctx.names[0]}: ${gm.score[0]}", W * 0.27f, H * 0.05f, col = if (gm.turn == 0) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f)); lab(s, "${ctx.names[1]}: ${gm.score[1]}", W * 0.73f, H * 0.05f, col = if (gm.turn == 1) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f))
        val q = gm.qs.getOrNull(gm.idx[gm.turn] * 2 + gm.turn) ?: gm.qs.getOrNull(gm.idx[gm.turn]) ?: return
        s.softShadowRect(W * 0.08f, H * 0.14f, W * 0.84f, H * 0.2f, 24f, 14f, 0.4f, 6f); s.rect(W * 0.08f, H * 0.14f, W * 0.84f, H * 0.2f, C.hex(0xF6F0E1), 24f)
        s.text(q.text + " = ?", W / 2, H * 0.265f, min(H * 0.07f, W * 0.1f), C.hex(0x23201C), 1, true)
        lab(s, "${ctx.names[gm.turn]} răspunde  •  întrebarea ${gm.idx[gm.turn] + 1}", W / 2, H * 0.4f, H * 0.024f)
        for (k in 0..3) { val x = W * 0.08f + (k % 2) * W * 0.44f; val y = H * 0.47f + (k / 2) * H * 0.17f; val w = W * 0.4f; val h = H * 0.14f
            btn(s, x, y, w, h, q.opts[k].toString()); addHit(x, y, w, h, BTN + k) }
        if (gm.idx[gm.turn] > 0 || gm.score[0] + gm.score[1] > 0) lab(s, if (gm.lastCorrect) "Corect!" else "Greșit", W / 2, H * 0.86f, H * 0.03f, if (gm.lastCorrect) C.hex(0x9CCC65) else C.hex(0xEF9A9A))
    }
}

// ============================================================ Simon
class SimonView(ctx: Ctx) : CardView(ctx) {
    private var playKey = -1; private var playStart = -1f
    private var flash = -1
    override val busy: Boolean get() = playStart >= 0
    private val pc = intArrayOf(C.hex(0x43A047), C.hex(0xE53935), C.hex(0xFDD835), C.hex(0x1E88E5))
    private var pressed = -1; private var pressT = -1f
    override fun draw(s: Scene) {
        begin(s, 2); val gm = g as Simon
        val key = gm.seq.size * 2 + gm.turn
        if (gm.pos == 0 && key != playKey && !ctx.over) { playKey = key; playStart = ctx.tms + 0.4f }
        flash = -1
        if (playStart >= 0) { val i = ((ctx.tms - playStart) / 0.7f); if (i >= gm.seq.size) { playStart = -1f } else if (i >= 0 && (i - floor(i)) < 0.55f) flash = gm.seq[i.toInt()] }
        if (pressed >= 0 && ctx.tms - pressT < 0.25f) flash = pressed else if (pressed >= 0) pressed = -1
        lab(s, "Secvența: ${gm.seq.size}  •  ${ctx.names[gm.turn]}", W / 2, H * 0.06f, H * 0.03f)
        lab(s, if (busy) "Privește secvența…" else if (gm.pos < gm.seq.size) "Repetă secvența (${gm.pos}/${gm.seq.size})" else "Adaugă o culoare nouă", W / 2, H * 0.1f, H * 0.024f, C.alpha(C.WHITE, 0.8f))
        val sz = min(W * 0.9f, H * 0.62f); val x0 = (W - sz) / 2; val y0 = H * 0.17f; val h = sz / 2
        for (k in 0..3) { val x = x0 + (k % 2) * h; val y = y0 + (k / 2) * h; val on = flash == k; val col = pc[k]
            s.rect(x + 5, y + 5, h - 10, h - 10, Fill.Rad(x + h / 2, y + h / 2, h * 0.7f, intArrayOf(C.light(col, if (on) 0.7f else 0.1f), if (on) col else C.dark(col, 0.35f))), h * 0.18f, C.alpha(C.WHITE, if (on) 0.9f else 0.25f), if (on) 4f else 1.5f)
            addHit(x, y, h, h, BTN + k) }
        if (gm.lastWrong) lab(s, "Greșit!", W / 2, H * 0.9f, H * 0.03f, C.hex(0xEF9A9A))
    }
    override fun tap(x: Float, y: Float) { if (busy) return; val t = hitAt(x, y) ?: return; if (t >= BTN) { pressed = t - BTN; pressT = ctx.tms; ctx.tryMove(t - BTN) } }
}

// ============================================================ Labirint
class MazeView(ctx: Ctx) : CardView(ctx) {
    private var d0: FloatArray? = null
    override fun draw(s: Scene) {
        begin(s, 2); val gm = g as MazeDuel; val n = gm.n
        val sz = min(W * 0.96f, H * 0.66f); val cs = sz / n; val x0 = (W - sz) / 2; val y0 = H * 0.06f
        s.softShadowRect(x0, y0, sz, sz, cs * 0.2f, cs * 0.3f, 0.45f, cs * 0.1f); s.rect(x0, y0, sz, sz, C.hex(0xF3ECDC), cs * 0.1f)
        val gx = gm.goal % n; val gy = gm.goal / n; s.rect(x0 + gx * cs + 2, y0 + gy * cs + 2, cs - 4, cs - 4, C.alpha(C.hex(0xFFD54F), 0.7f), cs * 0.2f)
        for (i in 0 until n * n) { val w = gm.walls[i]; val x = x0 + (i % n) * cs; val y = y0 + (i / n) * cs
            if (w and 1 != 0) s.line(x, y, x + cs, y, C.hex(0x3A2F24), 3f); if (w and 2 != 0) s.line(x + cs, y, x + cs, y + cs, C.hex(0x3A2F24), 3f)
            if (w and 4 != 0) s.line(x, y + cs, x + cs, y + cs, C.hex(0x3A2F24), 3f); if (w and 8 != 0) s.line(x, y, x, y + cs, C.hex(0x3A2F24), 3f) }
        for (p in 0..1) { val c = gm.pos[p]; Piece.checker(s, x0 + (c % n + 0.5f) * cs, y0 + (c / n + 0.5f) * cs, cs * 0.34f, if (p == 0) Pal.TEAL else Pal.TERRA, false, p == gm.turn) }
        lab(s, "${ctx.names[0]}: ${gm.steps[0]} pași   ${ctx.names[1]}: ${gm.steps[1]} pași", W / 2, y0 + sz + H * 0.035f, H * 0.024f)
        dpad(s, W / 2, H * 0.88f - H * 0.02f, min(W * 0.15f, H * 0.075f))
    }
    override fun down(x: Float, y: Float) { d0 = floatArrayOf(x, y) }
    override fun up(x: Float, y: Float) { val a = d0 ?: return; d0 = null; val dx = x - a[0]; val dy = y - a[1]; if (hypot(dx, dy) > 30f) ctx.tryMove(if (abs(dx) > abs(dy)) (if (dx > 0) 1 else 3) else (if (dy > 0) 2 else 0)) }
}

// ============================================================ 2048
class G2048View(ctx: Ctx) : CardView(ctx) {
    private var d0: FloatArray? = null
    private fun col(v: Int): Int = when (v) { 2 -> C.hex(0xEEE4DA); 4 -> C.hex(0xEDE0C8); 8 -> C.hex(0xF2B179); 16 -> C.hex(0xF59563); 32 -> C.hex(0xF67C5F); 64 -> C.hex(0xF65E3B); 128 -> C.hex(0xEDCF72); 256 -> C.hex(0xEDCC61); 512 -> C.hex(0xEDC850); 1024 -> C.hex(0xEDC53F); else -> C.hex(0xEDC22E) }
    override fun draw(s: Scene) {
        begin(s, 2); val gm = g as Game2048
        val bi = if (ctx.mode == 0) ctx.seat else gm.turn
        lab(s, "${ctx.names[1 - bi]}: ${gm.score[1 - bi]}", W * 0.27f, H * 0.045f, H * 0.024f, C.alpha(C.WHITE, 0.75f)); lab(s, "${ctx.names[bi]}: ${gm.score[bi]}", W * 0.73f, H * 0.045f, H * 0.03f, if (bi == gm.turn) C.hex(0xFFD54F) else C.WHITE)
        val sz = min(W * 0.94f, H * 0.6f); val x0 = (W - sz) / 2; val y0 = H * 0.09f; val cs = sz / 4
        s.softShadowRect(x0, y0, sz, sz, cs * 0.15f, cs * 0.2f, 0.45f, cs * 0.06f); s.rect(x0, y0, sz, sz, C.hex(0xBBADA0), cs * 0.1f)
        for (i in 0 until 16) { val v = gm.bd[bi][i]; val x = x0 + (i % 4) * cs + cs * 0.05f; val y = y0 + (i / 4) * cs + cs * 0.05f
            s.rect(x, y, cs * 0.9f, cs * 0.9f, if (v == 0) C.hex(0xCDC1B4) else col(v), cs * 0.08f)
            if (v > 0) s.text(v.toString(), x + cs * 0.45f, y + cs * 0.58f, cs * (if (v < 100) 0.45f else if (v < 1000) 0.36f else 0.28f), if (v <= 4) C.hex(0x776E65) else C.WHITE, 1, true) }
        lab(s, "Mutări: ${gm.moves[bi]}/${gm.cap}${if (bi == gm.turn) "" else "  •  așteaptă"}", W / 2, y0 + sz + H * 0.035f, H * 0.022f, C.alpha(C.WHITE, 0.8f))
        dpad(s, W / 2, H * 0.84f, min(W * 0.14f, H * 0.07f))
    }
    override fun down(x: Float, y: Float) { d0 = floatArrayOf(x, y) }
    override fun up(x: Float, y: Float) { val a = d0 ?: return; d0 = null; val dx = x - a[0]; val dy = y - a[1]; if (hypot(dx, dy) > 40f) ctx.tryMove(if (abs(dx) > abs(dy)) (if (dx > 0) 1 else 3) else (if (dy > 0) 2 else 0)) }
}

// ============================================================ Bătălia navală
class BattleshipView(ctx: Ctx) : CardView(ctx) {
    private var ori = 0
    private var gOpp = floatArrayOf(0f, 0f, 1f); private var gOwn = floatArrayOf(0f, 0f, 1f)
    override fun reset() { }
    private fun grid(s: Scene, x0: Float, y0: Float, cs: Float, n: Int, ship: IntArray?, shots: IntArray, own: Boolean, gm: Battleship) {
        s.softShadowRect(x0, y0, cs * n, cs * n, cs * 0.2f, cs * 0.2f, 0.4f, cs * 0.08f); s.rect(x0, y0, cs * n, cs * n, if (own) C.hex(0x2E6E8F) else C.hex(0x1F5875), cs * 0.12f)
        for (i in 0..n) { s.line(x0 + i * cs, y0, x0 + i * cs, y0 + n * cs, C.alpha(C.WHITE, 0.2f), 1f); s.line(x0, y0 + i * cs, x0 + n * cs, y0 + i * cs, C.alpha(C.WHITE, 0.2f), 1f) }
        for (i in 0 until n * n) { val cx = x0 + (i % n + 0.5f) * cs; val cy = y0 + (i / n + 0.5f) * cs
            if (ship != null && ship[i] >= 0) s.rect(cx - cs * 0.46f, cy - cs * 0.4f, cs * 0.92f, cs * 0.8f, Fill.Lin(cx, cy - cs * 0.4f, cx, cy + cs * 0.4f, intArrayOf(C.hex(0xB0B8BF), C.hex(0x6E777F))), cs * 0.2f)
            when (shots[i]) { 1 -> s.circle(cx, cy, cs * 0.12f, C.alpha(C.WHITE, 0.8f)); 2 -> { s.circle(cx, cy, cs * 0.3f, Fill.Rad(cx, cy, cs * 0.3f, intArrayOf(C.hex(0xFFEB3B), C.hex(0xE53935), C.hex(0x7F0000)), floatArrayOf(0f, 0.5f, 1f))) } } }
    }
    override fun draw(s: Scene) {
        begin(s, 1); val gm = g as Battleship; val n = gm.n; val v = ctx.viewer()
        if (v == -1) { lab(s, "Pasează telefonul", W / 2, H * 0.5f, H * 0.04f); return }
        val me = if (v == 2) gm.turn else v; val opp = 1 - me
        val cs = min(W * 0.78f / n, H * 0.34f / n)
        gOpp = floatArrayOf((W - cs * n) / 2, H * 0.07f, cs); gOwn = floatArrayOf((W - cs * n) / 2, H * 0.07f + cs * n + H * 0.08f, cs)
        val phase0 = gm.phase == 0
        if (phase0) {
            lab(s, "Amplasează nava ${gm.placed[gm.turn] + 1}/5 (lungime ${gm.lens[min(4, gm.placed[gm.turn])]})", W / 2, H * 0.05f, H * 0.026f)
            gOwn = floatArrayOf((W - cs * n) / 2, H * 0.1f, cs * 1.2f)
            val c2 = cs * 1.2f; grid(s, gOwn[0], gOwn[1], c2, n, gm.ship[gm.turn], IntArray(n * n), true, gm)
            for (i in 0 until n * n) addHit(gOwn[0] + (i % n) * c2, gOwn[1] + (i / n) * c2, c2, c2, i)
            bar(s, listOf(if (ori == 0) "Orizontal" to -1 else "Vertical" to -1), H * 0.1f + c2 * n + H * 0.04f)
            hits.add(Hit(W * 0.36f, H * 0.1f + c2 * n + H * 0.04f, W * 0.28f, H * 0.07f, -5))
            val gg = ctx.legal.count { it % 2 == ori }
            if (gg == 0) lab(s, "Nu mai există loc pe această orientare", W / 2, H * 0.1f + c2 * n + H * 0.15f, H * 0.02f, C.alpha(C.WHITE, 0.7f))
            return
        }
        lab(s, "Apele adversarului (${ctx.names[opp]})", W / 2, H * 0.05f, H * 0.024f)
        grid(s, gOpp[0], gOpp[1], cs, n, null, gm.shots[me], false, gm)
        for (i in 0 until n * n) if (gm.shots[me][i] == 0) addHit(gOpp[0] + (i % n) * cs, gOpp[1] + (i / n) * cs, cs, cs, i)
        lab(s, "Flota ta", W / 2, gOwn[1] - H * 0.012f, H * 0.024f)
        grid(s, gOwn[0], gOwn[1], cs, n, gm.ship[me], gm.shots[opp], true, gm)
        if (gm.lastSunk >= 0) lab(s, "Scufundat!", W / 2, H * 0.95f, H * 0.03f, C.hex(0xFFD54F)) else if (gm.lastHit) lab(s, "Lovit!", W / 2, H * 0.95f, H * 0.03f, C.hex(0xEF9A9A))
    }
    override fun tap(x: Float, y: Float) { val t = hitAt(x, y) ?: return; val gm = g as Battleship
        if (t == -5) { ori = 1 - ori; return }
        if (t >= BTN && t - BTN == -1) { ori = 1 - ori; return }
        if (gm.phase == 0) { ctx.tryMove(t * 2 + ori); return }
        ctx.tryMove(t) }
}

// ============================================================ Tangram duel
class TangramView(ctx: Ctx) : CardView(ctx) {
    private var selP = -1; private var ori = 0
    private var gx = 0f; private var gy = 0f; private var cs = 10f
    private val pcol = intArrayOf(C.hex(0x4FC3F7), C.hex(0xFFD54F), C.hex(0xBA68C8), C.hex(0x81C784), C.hex(0xE57373), C.hex(0x7986CB), C.hex(0xFFB74D))
    private fun distinct(p: Int): List<Int> { val seen = HashSet<List<Pair<Int, Int>>>(); val l = ArrayList<Int>(); for (o in 0..7) if (seen.add(TangramDuel.ORI[p][o])) l.add(o); return l }
    override fun reset() { }
    private fun piece(s: Scene, p: Int, o: Int, x: Float, y: Float, u: Float, alpha: Float = 1f) { for ((dr, dc) in TangramDuel.ORI[p][o]) s.rect(x + dc * u + 1, y + dr * u + 1, u - 2, u - 2, C.alpha(pcol[p], alpha), u * 0.2f, C.alpha(C.BLACK, 0.3f), 1f) }
    override fun draw(s: Scene) {
        begin(s, 2); val gm = g as TangramDuel
        lab(s, "${ctx.names[0]}: ${gm.cells[0]}", W * 0.27f, H * 0.045f, col = if (gm.turn == 0) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f)); lab(s, "${ctx.names[1]}: ${gm.cells[1]}", W * 0.73f, H * 0.045f, col = if (gm.turn == 1) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f))
        cs = min(W * 0.96f / gm.W, H * 0.36f / gm.H); gx = (W - cs * gm.W) / 2; gy = H * 0.08f
        s.softShadowRect(gx, gy, cs * gm.W, cs * gm.H, cs * 0.15f, cs * 0.2f, 0.45f, cs * 0.06f); s.rect(gx, gy, cs * gm.W, cs * gm.H, C.hex(0xF3ECDC), cs * 0.12f)
        for (i in 0 until gm.W * gm.H) { val o = gm.owner[i]; val x = gx + (i % gm.W) * cs; val y = gy + (i / gm.W) * cs
            if (o >= 0) { s.rect(x + 1, y + 1, cs - 2, cs - 2, pcol[gm.pieceAt[i]], cs * 0.16f, if (o == 0) Pal.TEAL else Pal.TERRA, 3f) } else s.rect(x, y, cs, cs, null, 0f, C.alpha(C.BLACK, 0.12f), 1f); addHit(x, y, cs, cs, 1000 + i) }
        // rezervă
        val ty = gy + cs * gm.H + H * 0.05f; val u = min(W * 0.03f, H * 0.022f)
        for (p in 0..6) { val x = W * 0.05f + (p % 4) * W * 0.235f; val y = ty + (p / 4) * H * 0.13f; val used = gm.used[p]
            if (selP == p) s.rect(x - 6, y - 6, u * 4 + 12, u * 3 + 12, null, 10f, C.hex(0xFFD54F), 3f)
            if (!used) { piece(s, p, if (selP == p) ori else 0, x, y, u); addHit(x - 6, y - 6, u * 4 + 12, u * 3 + 12, p) } else piece(s, p, 0, x, y, u, 0.18f) }
        if (selP >= 0) { bar(s, listOf("Rotește" to -2), ty + H * 0.27f); hits.add(Hit(W * 0.35f, ty + H * 0.27f, W * 0.3f, H * 0.07f, -2)) }
        bar(s, listOf("Pas" to PASS), H * 0.93f, H * 0.06f)
        lab(s, "Alege o piesă, rotește, atinge pătratul", W / 2, H * 0.915f, H * 0.019f, C.alpha(C.WHITE, 0.65f))
    }
    override fun tap(x: Float, y: Float) {
        val t = hitAt(x, y) ?: return; val gm = g as TangramDuel
        if (t >= BTN) { ctx.tryMove(t - BTN); return }
        if (t == -2) { val d = distinct(selP); ori = d[(d.indexOf(ori) + 1) % d.size]; return }
        if (t in 0..6) { selP = t; ori = distinct(t)[0]; return }
        if (t >= 1000 && selP >= 0) { val i = t - 1000; val r = i / gm.W; val c = i % gm.W
            for ((dr, dc) in TangramDuel.ORI[selP][ori]) { val ar = r - dr; val ac = c - dc; if (ar < 0 || ac < 0 || ar >= gm.H || ac >= gm.W) continue
                for (o in distinct(selP)) if (TangramDuel.ORI[selP][o] == TangramDuel.ORI[selP][ori]) { if (ctx.tryMove(((selP * 8 + o) * gm.H + ar) * gm.W + ac)) { selP = -1; return } } } }
    }
}

// ============================================================ Mahjong duel
class MahjongView(ctx: Ctx) : CardView(ctx) {
    private var sel = -1
    override fun reset() { sel = -1 }
    private fun glyph(s: Scene, t: Int, cx: Float, cy: Float, r: Float) {
        val col = when (t / 6) { 0 -> C.hex(0xC62828); 1 -> C.hex(0x1565C0); else -> C.hex(0x2E7D32) }
        when (t % 6) { 0 -> s.circle(cx, cy, r, col); 1 -> s.rect(cx - r, cy - r, r * 2, r * 2, col, r * 0.2f); 2 -> s.poly(floatArrayOf(cx, cy - r, cx + r, cy + r, cx - r, cy + r), Fill.Solid(col)); 3 -> s.poly(floatArrayOf(cx, cy - r * 1.15f, cx + r * 1.0f, cy, cx, cy + r * 1.15f, cx - r * 1.0f, cy), Fill.Solid(col))
            4 -> s.poly(P.star(cx, cy, r * 1.1f), Fill.Solid(col)); else -> { s.line(cx - r, cy - r, cx + r, cy + r, col, r * 0.5f); s.line(cx - r, cy + r, cx + r, cy - r, col, r * 0.5f) } }
        s.circle(cx, cy, r * 0.28f, C.alpha(C.WHITE, 0.85f)) }
    override fun draw(s: Scene) {
        begin(s, 1); val gm = g as MahjongDuel
        lab(s, "${ctx.names[0]}: ${gm.pairs[0]} perechi", W * 0.27f, H * 0.045f, col = if (gm.turn == 0) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f)); lab(s, "${ctx.names[1]}: ${gm.pairs[1]} perechi", W * 0.73f, H * 0.045f, col = if (gm.turn == 1) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f))
        val u = min(W * 0.96f / 17f, H * 0.7f / 13f); val tw = u * 1.9f; val th = u * 2.4f; val x0 = (W - u * 16f - tw) / 2 ; val y0 = H * 0.09f; val dz = u * 0.22f
        val order = (0 until 72).filter { gm.alive[it] }.sortedWith(compareBy({ gm.zs[it] }, { gm.ys[it] }, { gm.xs[it] }))
        for (i in order) { val x = x0 + gm.xs[i] * u - gm.zs[i] * dz; val y = y0 + gm.ys[i] * u * 1.0f * 1.2f - gm.zs[i] * dz; val free = gm.free(i); val sl = sel == i
            s.rect(x + dz * 0.6f, y + dz * 0.6f, tw, th, C.hex(0x9C8A5E), u * 0.2f); s.rect(x, y, tw, th, Fill.Lin(x, y, x + tw, y + th, intArrayOf(C.hex(0xFBF7EC), C.hex(0xE3D9BE))), u * 0.2f, if (sl) C.hex(0xFFD54F) else C.alpha(C.BLACK, 0.5f), if (sl) 4f else 1.2f)
            glyph(s, gm.face[i], x + tw / 2, y + th / 2, u * 0.6f); if (!free) s.rect(x, y, tw, th, C.alpha(C.BLACK, 0.28f), u * 0.2f)
            addHit(x, y, tw, th, i) }
        bar(s, listOf("Pas" to PASS), H * 0.92f, H * 0.06f)
    }
    override fun onTag(tag: Int) { val gm = g as MahjongDuel; if (!gm.free(tag)) { sel = -1; return }
        if (sel >= 0 && sel != tag) { val a = min(sel, tag); val b = max(sel, tag); if (ctx.tryMove(a * 100 + b)) { sel = -1; return } }
        sel = if (sel == tag) -1 else tag }
    override fun tap(x: Float, y: Float) { var best: Int? = null; for (i in hits.indices.reversed()) { val h = hits[i]; if (inRect(x, y, h.x, h.y, h.w, h.h)) { best = h.tag; break } }; val t = best ?: return; if (t >= BTN) { ctx.tryMove(t - BTN); return }; onTag(t) }
}

// ============================================================ Diferențe
class SpotView(ctx: Ctx) : CardView(ctx) {
    private var pa = floatArrayOf(0f, 0f, 1f); private var pb = floatArrayOf(0f, 0f, 1f)
    private fun shape(s: Scene, sh: SpotDiff.Shape, x0: Float, y0: Float, sz: Float) {
        if (!sh.present) return; val cx = x0 + sh.x * sz; val cy = y0 + sh.y * sz; val r = sh.size * sz; val col = intArrayOf(C.hex(0xE53935), C.hex(0xFB8C00), C.hex(0xFDD835), C.hex(0x43A047), C.hex(0x00ACC1), C.hex(0x1E88E5), C.hex(0x8E24AA), C.hex(0xEC407A))[sh.color]
        val f = Fill.Lin(cx - r, cy - r, cx + r, cy + r, intArrayOf(C.light(col, 0.3f), C.dark(col, 0.2f)))
        when (sh.kind) { 0 -> s.circle(cx, cy, r, f, C.alpha(C.BLACK, 0.3f), 1.2f); 1 -> s.rect(cx - r, cy - r, r * 2, r * 2, f, r * 0.15f, C.alpha(C.BLACK, 0.3f), 1.2f); 2 -> s.poly(floatArrayOf(cx, cy - r, cx + r, cy + r, cx - r, cy + r), f, C.alpha(C.BLACK, 0.3f), 1.2f)
            3 -> s.poly(floatArrayOf(cx, cy - r * 1.2f, cx + r, cy, cx, cy + r * 1.2f, cx - r, cy), f, C.alpha(C.BLACK, 0.3f), 1.2f); 4 -> s.poly(P.star(cx, cy, r * 1.15f), f, C.alpha(C.BLACK, 0.3f), 1.2f); else -> s.oval(cx, cy, r * 1.3f, r * 0.75f, f, C.alpha(C.BLACK, 0.3f), 1.2f) } }
    override fun draw(s: Scene) {
        begin(s, 2); val gm = g as SpotDiff
        lab(s, "${ctx.names[0]}: ${gm.score[0]}", W * 0.27f, H * 0.04f, col = if (gm.turn == 0) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f)); lab(s, "${ctx.names[1]}: ${gm.score[1]}", W * 0.73f, H * 0.04f, col = if (gm.turn == 1) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f))
        val sz = min(W * 0.92f, H * 0.4f); val x0 = (W - sz) / 2
        pa = floatArrayOf(x0, H * 0.065f, sz); pb = floatArrayOf(x0, H * 0.065f + sz + H * 0.03f, sz)
        for ((k, p) in listOf(pa, pb).withIndex()) { s.softShadowRect(p[0], p[1], sz, sz, 16f, 10f, 0.4f, 4f); s.rect(p[0], p[1], sz, sz, C.hex(0xF6F0E1), 16f)
            val list = if (k == 0) gm.a else gm.b; for (sh in list) shape(s, sh, p[0], p[1], sz)
            for (i in 0 until gm.n) { if (gm.found[i]) { val sh = gm.a[i]; s.circle(p[0] + sh.x * sz, p[1] + sh.y * sz, sh.size * sz * 1.5f, null, C.hex(0x2E7D32), 4f) } else if (gm.tried[i]) { val sh = gm.a[i]; val cx = p[0] + sh.x * sz; val cy = p[1] + sh.y * sz; val q = sh.size * sz; s.line(cx - q, cy - q, cx + q, cy + q, C.alpha(C.hex(0xC62828), 0.7f), 3f); s.line(cx - q, cy + q, cx + q, cy - q, C.alpha(C.hex(0xC62828), 0.7f), 3f) } } }
        lab(s, "Atinge locul unde diferă imaginile • ${gm.diff.count { it } - gm.found.count { it }} rămase", W / 2, H * 0.065f + 2 * sz + H * 0.07f, H * 0.022f, C.alpha(C.WHITE, 0.8f))
    }
    override fun tap(x: Float, y: Float) { val gm = g as SpotDiff; for (p in listOf(pa, pb)) if (inRect(x, y, p[0], p[1], p[2], p[2])) { var best = -1; var bd = 1e9f
        for (i in 0 until gm.n) { val sh = gm.a[i]; val d = hypot(x - (p[0] + sh.x * p[2]), y - (p[1] + sh.y * p[2])); if (d < bd) { bd = d; best = i } }
        if (best >= 0 && bd < p[2] * 0.11f) ctx.tryMove(best); return } }
}
