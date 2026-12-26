package ro.stanescus.duogames

import kotlin.math.*

/** Bază simplă pentru jocurile cu zaruri: reutilizăm lista de atingeri și bara de butoane din CardView. */
abstract class DiceView(ctx: Ctx) : CardView(ctx) {
    fun score2(s: Scene, a: String, b: String, y: Float, turn: Int) {
        lab(s, a, W * 0.27f, y, H * 0.026f, if (turn == 0) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f)); lab(s, b, W * 0.73f, y, H * 0.026f, if (turn == 1) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.85f))
    }
}

// ============================================================ Yahtzee
class YahtzeeView(ctx: Ctx) : DiceView(ctx) {
    private var turnKey = -1
    private var keep = 0     // zarurile păstrate rămân selectate între aruncări, până le deselectezi tu sau se termină tura
    private val cat = arrayOf("Ași", "Doi", "Trei", "Patru", "Cinci", "Șase", "Trei la fel", "Careu", "Full", "Chintă mică", "Chintă mare", "Yahtzee", "Șansă")
    override fun reset() { keep = 0; turnKey = -1 }
    override fun draw(s: Scene) {
        begin(s); val gm = g as Yahtzee; val S = gm.sheets
        val tk = gm.rounds * 2 + gm.turn; if (tk != turnKey) { turnKey = tk; keep = 0 }
        val ds = min(W * 0.15f, H * 0.1f); val x0 = (W - (ds * 5 + ds * 0.3f * 4)) / 2
        for (i in 0..4) { val x = x0 + i * ds * 1.3f; val held = (keep shr i) and 1 == 1 && gm.rollsLeft > 0
            if (held) s.rect(x - 4, H * 0.07f - 4, ds + 8, ds + 8, null, ds * 0.2f, C.hex(0xFFD54F), 3f)
            Piece.die(s, x, H * 0.07f, ds, gm.dice[i]); addHit(x, H * 0.07f, ds, ds, i) }
        lab(s, "Aruncări rămase: ${gm.rollsLeft}  •  ${ctx.names[gm.turn]}", W / 2, H * 0.07f + ds + H * 0.035f, H * 0.026f)
        bar(s, listOf("Aruncă" to 300 + keep), H * 0.07f + ds + H * 0.05f, H * 0.065f)
        val y0 = H * 0.07f + ds + H * 0.14f; val rh = (H - y0 - H * 0.03f) / 16f
        s.rect(W * 0.04f, y0, W * 0.92f, rh * 16f, C.alpha(C.hex(0xF6F0E1), 0.94f), rh * 0.4f)
        // poziția coloanelor: o foaie = două coloane (câte una pe jucător); trei foi = șase coloane
        val cw = if (S == 1) W * 0.22f else W * 0.1f
        fun colX(p: Int, sh: Int) = if (S == 1) W * (0.62f + 0.22f * p) else W * 0.36f + cw * (p * S + sh + 0.5f)
        val fs = if (S == 1) 1f else 0.82f
        if (S == 1) { for (p in 0..1) lab(s, ctx.names[p], colX(p, 0), y0 + rh * 0.75f, rh * 0.6f, C.hex(0x333333)) }
        else for (p in 0..1) {
            val cx = W * 0.36f + cw * (p * S + S / 2f)
            lab(s, ctx.names[p], cx, y0 + rh * 0.45f, rh * 0.42f, C.hex(0x333333))
            for (sh in 0 until S) lab(s, "×${gm.mult(sh)}", colX(p, sh), y0 + rh * 0.9f, rh * 0.3f, C.hex(0x777777))
            if (p == 0) s.line(W * 0.36f + cw * S, y0 + rh * 0.1f, W * 0.36f + cw * S, y0 + rh * 15.9f, C.alpha(C.hex(0x333333), 0.25f), 2f)
        }
        for (c in 0..12) { val y = y0 + rh * (c + 1 + (if (c >= 6) 1 else 0))
            if (S == 1) { val legal = ctx.isLegal(200 + c)
                if (legal) { s.rect(W * 0.05f, y, W * 0.9f, rh, C.alpha(Pal.SAGE, 0.25f), rh * 0.3f); addHit(W * 0.05f, y, W * 0.9f, rh, BTN + 200 + c) } }
            s.text(cat[c], W * 0.08f, y + rh * 0.72f, rh * 0.58f * fs, C.hex(0x333333), 0, false)
            for (p in 0..1) for (sh in 0 until S) { val v = gm.sheet[p][sh * 13 + c]; val x = colX(p, sh); val k = sh * 13 + c
                val legal = p == gm.turn && ctx.isLegal(200 + k)
                if (S > 1 && legal) { s.rect(x - cw * 0.47f, y + rh * 0.04f, cw * 0.94f, rh * 0.92f, C.alpha(Pal.SAGE, 0.3f), rh * 0.25f); addHit(x - cw * 0.5f, y, cw, rh, BTN + 200 + k) }
                if (v >= 0) s.text(v.toString(), x, y + rh * 0.72f, rh * 0.6f * fs, C.hex(0x222222), 1, true)
                else if (legal) s.text(gm.score(c, gm.dice, false).toString(), x, y + rh * 0.72f, rh * 0.6f * fs, C.alpha(C.hex(0x2E7D32), 0.8f), 1, false) } }
        val yb = y0 + rh * 7
        s.text("Bonus (≥63)", W * 0.08f, yb + rh * 0.72f, rh * 0.5f * fs, C.hex(0x777777), 0, false)
        for (p in 0..1) for (sh in 0 until S) s.text("${gm.upperSum(p, sh)}/63", colX(p, sh), yb + rh * 0.72f, rh * 0.5f * (if (S == 1) 1f else 0.7f), C.hex(0x777777), 1, false)
        val yt = y0 + rh * 15
        s.text("TOTAL", W * 0.08f, yt + rh * 0.72f, rh * 0.62f * fs, C.hex(0x222222), 0, true)
        for (p in 0..1) { if (S == 1) s.text(gm.total(p).toString(), colX(p, 0), yt + rh * 0.72f, rh * 0.66f, C.hex(0x222222), 1, true)
            else s.text(gm.total(p).toString(), W * 0.36f + cw * (p * S + S / 2f), yt + rh * 0.72f, rh * 0.66f, C.hex(0x222222), 1, true) }
    }
    override fun tap(x: Float, y: Float) {
        val t = hitAt(x, y) ?: return
        if (t >= BTN) { val m = t - BTN; val ok = ctx.tryMove(m); if (ok && m in 200..299) keep = 0; return }
        if (t in 0..4 && (g as Yahtzee).rollsLeft > 0) keep = keep xor (1 shl t)
    }
}

// ============================================================ Farkle
class FarkleView(ctx: Ctx) : DiceView(ctx) {
    private var mask = 0
    override fun reset() { mask = 0 }
    override fun draw(s: Scene) {
        begin(s); val gm = g as Farkle
        score2(s, "${ctx.names[0]}: ${gm.total[0]}", "${ctx.names[1]}: ${gm.total[1]}", H * 0.06f, gm.turn)
        lab(s, "Ținta ${gm.target}", W / 2, H * 0.1f, H * 0.022f, C.alpha(C.WHITE, 0.6f))
        val ds = min(W * 0.26f, H * 0.14f)
        for (i in 0..5) { val c = i % 3; val r = i / 3; val x = W / 2 + (c - 1) * ds * 1.35f - ds / 2; val y = H * 0.22f + r * ds * 1.4f
            if (gm.dice[i] > 0) { if ((mask shr i) and 1 == 1) s.rect(x - 5, y - 5, ds + 10, ds + 10, null, ds * 0.22f, C.hex(0xFFD54F), 4f); Piece.die(s, x, y, ds, gm.dice[i]); addHit(x, y, ds, ds, i) }
            else s.rect(x, y, ds, ds, null, ds * 0.2f, C.alpha(C.WHITE, 0.2f), 2f) }
        lab(s, "Punctaj tură: ${gm.turnScore}", W / 2, H * 0.62f, H * 0.032f, C.hex(0xFFD54F))
        if (gm.lastFarkle) lab(s, "Farkle! ${ctx.names[gm.lastFarkleBy]} pierde tura", W / 2, H * 0.68f, H * 0.026f, C.hex(0xEF9A9A))
        lab(s, "Alege zaruri care punctează", W / 2, H * 0.74f, H * 0.022f, C.alpha(C.WHITE, 0.6f))
        bar(s, listOf("Aruncă restul" to mask * 2, "Bancă" to mask * 2 + 1), H * 0.82f, H * 0.08f)
    }
    override fun tap(x: Float, y: Float) { val t = hitAt(x, y) ?: return; if (t >= BTN) { if (ctx.tryMove(t - BTN)) mask = 0; return }; mask = mask xor (1 shl t) }
}

// ============================================================ Porcul
class PigView(ctx: Ctx) : DiceView(ctx) {
    override fun draw(s: Scene) {
        begin(s); val gm = g as Pig
        score2(s, "${ctx.names[0]}: ${gm.total[0]}", "${ctx.names[1]}: ${gm.total[1]}", H * 0.07f, gm.turn)
        lab(s, "Primul la ${gm.target}", W / 2, H * 0.11f, H * 0.022f, C.alpha(C.WHITE, 0.6f))
        val ds = min(W * 0.35f, H * 0.2f); if (gm.lastRoll > 0) Piece.die(s, W / 2 - ds / 2, H * 0.22f, ds, gm.lastRoll)
        lab(s, "Puncte în această tură: ${gm.turnScore}", W / 2, H * 0.22f + ds + H * 0.07f, H * 0.032f, C.hex(0xFFD54F))
        if (gm.lastRoll == 1) lab(s, "1! Tura se pierde", W / 2, H * 0.22f + ds + H * 0.12f, H * 0.026f, C.hex(0xEF9A9A))
        lab(s, "Rândul: ${ctx.names[gm.turn]}", W / 2, H * 0.62f, H * 0.03f)
        bar(s, listOf("Aruncă" to 1, "Păstrează" to 2), H * 0.72f, H * 0.1f)
    }
}

// ============================================================ Închide cutia
class ShutBoxView(ctx: Ctx) : DiceView(ctx) {
    private var mask = 0
    override fun reset() { mask = 0 }
    override fun draw(s: Scene) {
        begin(s, 0); val gm = g as ShutBox
        score2(s, "${ctx.names[0]}: ${gm.total[0]}", "${ctx.names[1]}: ${gm.total[1]}", H * 0.05f, gm.turn)
        lab(s, "Runda ${gm.round + 1}/${gm.roundsTotal} • scor mic câștigă", W / 2, H * 0.085f, H * 0.022f, C.alpha(C.WHITE, 0.7f))
        val ds = min(W * 0.2f, H * 0.12f)
        Piece.die(s, W / 2 - ds * 1.15f, H * 0.14f, ds, gm.d1); if (gm.d2 > 0) Piece.die(s, W / 2 + ds * 0.15f, H * 0.14f, ds, gm.d2)
        lab(s, "Suma: ${gm.diceTotal()}", W / 2, H * 0.14f + ds + H * 0.04f, H * 0.03f, C.hex(0xFFD54F))
        // cutia
        val bw = W * 0.94f; val bh = bw * 0.38f; val bx0 = (W - bw) / 2; val by0 = H * 0.46f
        s.softShadowRect(bx0, by0, bw, bh, bh * 0.1f, bh * 0.1f, 0.5f, bh * 0.04f); Tex.wood(s, bx0, by0, bw, bh, C.hex(0x8A5B33), 91L, false, bh * 0.1f, 40)
        val fw = bw / 10f
        for (i in 0..8) { val x = bx0 + fw * (0.5f + i); val y = by0 + bh * 0.12f; val open = (gm.open shr i) and 1 == 1; val sel = (mask shr i) and 1 == 1
            if (open) { s.softShadowRect(x, y + 4, fw * 0.9f, bh * 0.76f, 6f, 5f, 0.4f, 4f); s.rect(x, y + (if (sel) 4 else 0), fw * 0.9f, bh * 0.76f, Fill.Lin(x, y, x + fw, y, intArrayOf(C.hex(0xE6C28A), C.hex(0xC79A5B), C.hex(0xA67840))), 8f, if (sel) C.hex(0xFFD54F) else C.alpha(C.BLACK, 0.4f), if (sel) 4f else 1.2f)
                s.text((i + 1).toString(), x + fw * 0.45f, y + bh * 0.5f, fw * 0.55f, C.hex(0x3A2412), 1, true); addHit(x, y, fw * 0.9f, bh * 0.76f, i) }
            else { s.rect(x, y + bh * 0.5f, fw * 0.9f, bh * 0.26f, C.alpha(C.BLACK, 0.45f), 8f) } }
        bar(s, listOf("Confirmă" to mask), by0 + bh + H * 0.04f, H * 0.075f)
        if (mask != 0 && !ctx.isLegal(mask)) lab(s, "Suma trebuie să fie ${gm.diceTotal()}", W / 2, by0 + bh + H * 0.12f, H * 0.024f, C.alpha(C.WHITE, 0.7f))
    }
    override fun tap(x: Float, y: Float) { val t = hitAt(x, y) ?: return; if (t >= BTN) { if (ctx.tryMove(t - BTN)) mask = 0; return }; mask = mask xor (1 shl t) }
}

// ============================================================ Șerpi și scări
class SnakesView(ctx: Ctx) : DiceView(ctx) {
    private fun cell(n: Int, x0: Float, y0: Float, cs: Float): FloatArray { val i = n - 1; val r = i / 10; val c = if (r % 2 == 0) i % 10 else 9 - i % 10; return floatArrayOf(x0 + (c + 0.5f) * cs, y0 + (9 - r + 0.5f) * cs) }
    override fun draw(s: Scene) {
        begin(s, 0); val gm = g as SnakesLadders
        val sz = min(W * 0.94f, H * 0.74f); val f = frame(s, (W - sz) / 2, H * 0.03f, sz, sz, sz * 0.025f, C.hex(0x6B4429)); val cs = f[2] / 10
        for (n in 1..100) { val p = cell(n, f[0], f[1], cs); val i = n - 1; s.rect(p[0] - cs / 2, p[1] - cs / 2, cs, cs, if ((i / 10 + i % 10) % 2 == 0) C.hex(0xE8D9B5) else C.hex(0xD3BE8F)); s.text(n.toString(), p[0] - cs * 0.4f, p[1] - cs * 0.22f, cs * 0.22f, C.alpha(C.BLACK, 0.45f), 0, false) }
        for ((a, b) in SnakesLadders.JUMPS) { val p = cell(a, f[0], f[1], cs); val q = cell(b, f[0], f[1], cs); val up = b > a
            if (up) { val dx = q[0] - p[0]; val dy = q[1] - p[1]; val l = hypot(dx, dy); val nx = -dy / l * cs * 0.12f; val ny = dx / l * cs * 0.12f
                s.line(p[0] + nx, p[1] + ny, q[0] + nx, q[1] + ny, C.hex(0x8A5A2B), cs * 0.07f); s.line(p[0] - nx, p[1] - ny, q[0] - nx, q[1] - ny, C.hex(0x8A5A2B), cs * 0.07f)
                val k = (l / (cs * 0.4f)).toInt(); for (j in 1 until k) { val t = j / k.toFloat(); s.line(p[0] + dx * t + nx, p[1] + dy * t + ny, p[0] + dx * t - nx, p[1] + dy * t - ny, C.hex(0xA8743F), cs * 0.05f) } }
            else { s.line(p[0], p[1], q[0], q[1], C.alpha(C.hex(0x2E7D32), 0.8f), cs * 0.16f); s.circle(p[0], p[1], cs * 0.17f, C.hex(0x1B5E20)); s.circle(q[0], q[1], cs * 0.1f, C.hex(0xC62828)) } }
        for (p in 0..1) { val n = max(1, gm.pos[p]); val c = cell(n, f[0], f[1], cs); Piece.checker(s, c[0] + (p * 2 - 1) * cs * 0.15f, c[1], cs * 0.3f, if (p == 0) Pal.TEAL else Pal.TERRA) }
        val y = H * 0.03f + sz + H * 0.03f
        if (gm.lastRoll > 0) Piece.die(s, W / 2 - H * 0.05f - W * 0.25f, y, H * 0.08f, gm.lastRoll)
        lab(s, "${ctx.names[0]}: ${gm.pos[0]}   ${ctx.names[1]}: ${gm.pos[1]}", W / 2, y + H * 0.03f, H * 0.026f)
        bar(s, listOf("Aruncă zarul" to 1), y + H * 0.05f, H * 0.075f)
    }
}

// ============================================================ Nu te supăra, frate!
class LudoView(ctx: Ctx) : DiceView(ctx) {
    private fun perim(a: Int, x0: Float, y0: Float, cs: Float): FloatArray { // 40 de celule pe marginea unui pătrat 11x11, sens orar începând din colțul stânga-sus
        val (c, r) = when { a < 10 -> a to 0; a < 20 -> 10 to (a - 10); a < 30 -> (10 - (a - 20)) to 10; else -> 0 to (10 - (a - 30)) }
        return floatArrayOf(x0 + (c + 0.5f) * cs, y0 + (r + 0.5f) * cs) }
    override fun draw(s: Scene) {
        begin(s, 0); val gm = g as Ludo
        val sz = min(W * 0.96f, H * 0.7f); val f = frame(s, (W - sz) / 2, H * 0.04f, sz, sz, sz * 0.02f, C.hex(0x6B4429), C.hex(0xEFE3C8)); val cs = f[2] / 11
        for (a in 0 until 40) { val p = perim(a, f[0], f[1], cs); val st = a == 0 || a == 20; s.circle(p[0], p[1], cs * 0.42f, if (a == 0) C.alpha(Pal.TEAL, 0.7f) else if (a == 20) C.alpha(Pal.TERRA, 0.7f) else C.hex(0xFFFFFF), C.alpha(C.BLACK, 0.35f), 1.5f) }
        // case: spre centru
        for (pl in 0..1) for (k in 0..3) { val st = Ludo.START[pl]; val base = perim(st, f[0], f[1], cs); val cx = f[0] + f[2] / 2; val cy = f[1] + f[3] / 2; val t = (k + 1) / 5.5f
            s.circle(base[0] + (cx - base[0]) * t, base[1] + (cy - base[1]) * t, cs * 0.34f, C.alpha(if (pl == 0) Pal.TEAL else Pal.TERRA, 0.35f), C.alpha(C.BLACK, 0.3f), 1.2f) }
        val pawnPos = Array(2) { Array(4) { floatArrayOf(0f, 0f) } }
        for (pl in 0..1) for (i in 0..3) { val v = gm.pawn[pl][i]
            val q: FloatArray = when { v < 0 -> { val corner = if (pl == 0) floatArrayOf(f[0] + cs * 1.5f, f[1] + cs * 1.5f) else floatArrayOf(f[0] + f[2] - cs * 1.5f, f[1] + f[3] - cs * 1.5f); floatArrayOf(corner[0] + (i % 2) * cs * 0.9f - cs * 0.45f, corner[1] + (i / 2) * cs * 0.9f - cs * 0.45f) }
                v < 40 -> perim(gm.absOf(pl, v), f[0], f[1], cs)
                else -> { val st = Ludo.START[pl]; val base = perim(st, f[0], f[1], cs); val cx = f[0] + f[2] / 2; val cy = f[1] + f[3] / 2; val t = (v - 39) / 5.5f; floatArrayOf(base[0] + (cx - base[0]) * t, base[1] + (cy - base[1]) * t) } }
            pawnPos[pl][i] = q }
        for (pl in 0..1) for (i in 0..3) { val q = pawnPos[pl][i]; val mine = pl == gm.turn && ctx.isLegal(i)
            Piece.checker(s, q[0], q[1], cs * 0.36f, if (pl == 0) Pal.TEAL else Pal.TERRA, false, mine); if (mine) addHit(q[0] - cs * 0.5f, q[1] - cs * 0.5f, cs, cs, i) }
        val y = H * 0.04f + sz + H * 0.03f
        Piece.die(s, W / 2 - H * 0.04f, y, H * 0.08f, gm.dice)
        lab(s, "Rândul: ${ctx.names[gm.turn]}${if (gm.autoPassed) " (a sărit)" else ""}", W / 2, y + H * 0.115f, H * 0.026f)
    }
    override fun onTag(tag: Int) { ctx.tryMove(tag) }
}

// ============================================================ Domino
class DominoView(ctx: Ctx) : DiceView(ctx) {
    private var sel = -1
    override fun reset() { sel = -1 }
    private fun tile(s: Scene, x: Float, y: Float, w: Float, h: Float, a: Int, b: Int, glow: Boolean = false, dim: Boolean = false) {
        s.softShadowRect(x, y, w, h, w * 0.2f, w * 0.06f, 0.35f, w * 0.04f)
        s.rect(x, y, w, h, Fill.Lin(x, y, x + w, y + h, intArrayOf(C.hex(0xFBF7EC), C.hex(0xE7DFC8))), w * 0.14f, if (glow) C.hex(0xFFD54F) else C.alpha(C.BLACK, 0.45f), if (glow) 3f else 1.2f)
        s.line(x + w * 0.12f, y + h / 2, x + w * 0.88f, y + h / 2, C.alpha(C.BLACK, 0.5f), 1.5f)
        pips(s, x, y, w, h / 2, a); pips(s, x, y + h / 2, w, h / 2, b)
        if (dim) s.rect(x, y, w, h, C.alpha(C.BLACK, 0.35f), w * 0.14f)
    }
    private fun pips(s: Scene, x: Float, y: Float, w: Float, h: Float, n: Int) {
        val r = min(w, h) * 0.1f; val cx = x + w / 2; val cy = y + h / 2; val dx = w * 0.24f; val dy = h * 0.25f
        val p = ArrayList<FloatArray>()
        if (n in intArrayOf(1, 3, 5)) p.add(floatArrayOf(0f, 0f))
        if (n >= 2) { p.add(floatArrayOf(-1f, -1f)); p.add(floatArrayOf(1f, 1f)) }
        if (n >= 4) { p.add(floatArrayOf(1f, -1f)); p.add(floatArrayOf(-1f, 1f)) }
        if (n == 6) { p.add(floatArrayOf(-1f, 0f)); p.add(floatArrayOf(1f, 0f)) }
        for (q in p) s.circle(cx + q[0] * dx, cy + q[1] * dy, r, C.hex(0x23201C))
    }
    override fun draw(s: Scene) {
        begin(s); val gm = g as Domino; val b = bottomP(); val t = 1 - b
        lab(s, "${ctx.names[t]} (${gm.hand[t].size}) • rezervă ${gm.boneyard.size}", W / 2, H * 0.04f)
        val tw = min(W / 9f, H * 0.075f); val th = tw * 2f
        if (ctx.viewer() == 2) row(s, gm.hand[t], W / 2, H * 0.06f, W * 0.95f, true, w = tw, h = th) else { val n = gm.hand[t].size; val step = min(tw * 1.1f, (W * 0.9f - tw) / max(1, n - 1)); val x0 = W / 2 - (tw + step * (n - 1)) / 2; for (i in 0 until n) { s.rect(x0 + i * step, H * 0.06f, tw, th, C.hex(0x2E5E57), tw * 0.14f, C.alpha(C.WHITE, 0.3f), 1.2f) } }
        // lanț: rânduri de plăci mici orizontale
        val cwid = min(W * 0.96f / 8.5f, H * 0.06f); val chh = cwid * 0.5f; val perRow = max(1, (W * 0.96f / cwid).toInt())
        val n = gm.chain.size; val rows = (n + perRow - 1) / perRow; val y0 = H * 0.3f
        for (i in 0 until n) { val r = i / perRow; val c = i % perRow; val inRow = min(perRow, n - r * perRow); val x = (W - inRow * cwid) / 2 + c * cwid; val y = y0 + r * (chh + 6f)
            val e = gm.chain[i]; val dbl = e[0] == e[1]
            s.rect(x + 1.5f, y, cwid - 3f, chh, Fill.Solid(C.hex(0xFBF7EC)), chh * 0.2f, C.alpha(C.BLACK, 0.45f), 1f); s.line(x + cwid / 2, y + 3f, x + cwid / 2, y + chh - 3f, C.alpha(C.BLACK, 0.5f), 1.2f)
            val rr = chh * 0.07f
            fun pp(px: Float, py: Float, v: Int) { if (v == 0) return; val o = chh * 0.2f; val pts = when (v) { 1 -> listOf(0 to 0); 2 -> listOf(-1 to -1, 1 to 1); 3 -> listOf(0 to 0, -1 to -1, 1 to 1); 4 -> listOf(-1 to -1, 1 to 1, 1 to -1, -1 to 1); 5 -> listOf(0 to 0, -1 to -1, 1 to 1, 1 to -1, -1 to 1); else -> listOf(-1 to -1, 1 to 1, 1 to -1, -1 to 1, -1 to 0, 1 to 0) }
                for (q in pts) s.circle(px + q.second * o * 0.9f, py + q.first * o * 0.8f, rr, C.hex(0x23201C)) }
            pp(x + cwid * 0.25f, y + chh / 2, e[0]); pp(x + cwid * 0.75f, y + chh / 2, e[1]) }
        lab(s, "${ctx.names[b]} (${gm.hand[b].size})${if (b == gm.turn) "  •  rândul tău" else ""}", W / 2, H * 0.66f)
        val tw2 = min(W / 8.5f, H * 0.09f)
        if (ctx.sees(b)) row(s, gm.hand[b].sorted(), W / 2, H * 0.7f, W * 0.97f, true, { it }, { sel == it }, { b != gm.turn || (ctx.legal.none { m -> m < 1000 && m / 2 == it } ) }, { sel == it }, tw2, tw2 * 2f) else { val n2 = gm.hand[b].size; val step = min(tw2 * 1.1f, (W * 0.9f - tw2) / max(1, n2 - 1)); val x0 = W / 2 - (tw2 + step * (n2 - 1)) / 2; for (i in 0 until n2) s.rect(x0 + i * step, H * 0.7f, tw2, tw2 * 2, C.hex(0x2E5E57), tw2 * 0.14f) }
        if (sel >= 0 && gm.chain.isNotEmpty()) bar(s, listOf("Stânga" to sel * 2, "Dreapta" to sel * 2 + 1), H * 0.9f, H * 0.07f)
        bar(s, listOf("Piocă" to 1000, "Pas" to PASS), H * 0.9f, H * 0.07f)
    }
    override fun onTag(tag: Int) {
        val gm = g as Domino
        val opts = ctx.legal.filter { it < 1000 && it / 2 == tag }
        if (opts.isEmpty()) { sel = -1; return }
        if (opts.size == 1) { sel = -1; ctx.tryMove(opts[0]); return }
        sel = tag
    }
    override fun tap(x: Float, y: Float) { val t = hitAt(x, y) ?: return; if (t >= BTN) { if (ctx.tryMove(t - BTN)) sel = -1; return }; onTag(t) }
}
