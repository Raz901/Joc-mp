package ro.stanescus.duogames

import kotlin.math.*

const val BTN = 1_000_000

/** Bază pentru jocurile de cărți: aranjare, mâini, butoane, zone de atingere. */
abstract class CardView(ctx: Ctx) : GameView(ctx) {
    class Hit(val x: Float, val y: Float, val w: Float, val h: Float, val tag: Int)
    val hits = ArrayList<Hit>()
    var cw = 60f; var ch = 90f
    protected fun begin(s: Scene, tone: Int = 1) { hits.clear(); table(s, tone); ch = min(H * 0.2f, W * 0.28f); cw = ch * 0.68f }
    fun hitAt(x: Float, y: Float): Int? { for (i in hits.indices.reversed()) { val h = hits[i]; if (inRect(x, y, h.x, h.y, h.w, h.h)) return h.tag }; return null }
    fun addHit(x: Float, y: Float, w: Float, h: Float, tag: Int) { hits.add(Hit(x, y, w, h, tag)) }
    fun lab(s: Scene, t: String, x: Float, y: Float, size: Float = H * 0.028f, col: Int = C.alpha(C.WHITE, 0.9f), align: Int = 1) { s.text(t, x, y, size, col, align, true) }
    /** Un rând de cărți centrat în [cx], pe [y]. Returnează pasul. */
    fun row(s: Scene, cards: List<Int>, cx: Float, y: Float, availW: Float, up: Boolean, tag: ((Int) -> Int)? = null, glow: (Int) -> Boolean = { false }, dim: (Int) -> Boolean = { false }, lift: (Int) -> Boolean = { false }, w: Float = cw, h: Float = ch) {
        val n = cards.size; if (n == 0) return
        val step = if (n == 1) 0f else min(w * 1.08f, (availW - w) / (n - 1))
        val total = w + step * (n - 1); val x0 = cx - total / 2
        for ((i, c) in cards.withIndex()) {
            val x = x0 + i * step; val yy = y - (if (lift(c)) h * 0.18f else 0f)
            s.softShadowRect(x, yy, w, h, w * 0.08f, w * 0.05f, 0.3f, w * 0.03f)
            if (up) CardArt.face(s, x, yy, w, h, c, glow(c), dim(c)) else CardArt.back(s, x, yy, w, h)
            if (tag != null && up) addHit(x, yy, if (i == n - 1) w else max(step, 8f), h, tag(c))
        }
    }
    fun backs(s: Scene, n: Int, cx: Float, y: Float, availW: Float, w: Float = cw * 0.8f, h: Float = ch * 0.8f) { row(s, List(n) { 0 }, cx, y, availW, false, null, w = w, h = h) }
    fun pile(s: Scene, n: Int, x: Float, y: Float, tag: Int = -1) { if (n <= 0) { s.rect(x, y, cw, ch, null, cw * 0.1f, C.alpha(C.WHITE, 0.3f), 2f) } else { for (k in min(n, 4) - 1 downTo 0) CardArt.back(s, x + k * 1.5f, y - k * 1.5f, cw, ch) }; if (tag >= 0) addHit(x, y, cw, ch, tag) }
    /** Bară de butoane pentru mutările din [items] (etichetă, mutare) care sunt legale. */
    fun bar(s: Scene, items: List<Pair<String, Int>>, y: Float, h: Float = H * 0.07f) {
        val l = items.filter { ctx.isLegal(it.second) }; if (l.isEmpty()) return
        val gap = W * 0.02f; val bw = min(W * 0.28f, (W * 0.94f - gap * (l.size - 1)) / l.size); val tot = bw * l.size + gap * (l.size - 1); var x = (W - tot) / 2
        for (it in l) { btn(s, x, y, bw, h, it.first); addHit(x, y, bw, h, BTN + it.second); x += bw + gap }
    }
    fun cardLayoutY() = H * 0.72f
    open fun onTag(tag: Int) {}
    override fun tap(x: Float, y: Float) {
        val t = hitAt(x, y) ?: return
        if (t >= BTN) { ctx.tryMove(t - BTN); return }
        onTag(t)
    }
    /** Jucătorul afișat jos și cel de sus. */
    fun bottomP(): Int { val v = ctx.viewer(); return if (v == 0 || v == 1) v else ctx.seat }
    fun cover(s: Scene) { if (ctx.viewer() == -1) { s.rect(0f, 0f, W, H, C.alpha(C.BLACK, 0.0f)) } }
    fun suitName(sv: Int) = arrayOf("Treflă", "Caro", "Cupă", "Pică")[sv]
    fun suitBtns(s: Scene, y: Float, base: Int, cardId: Int) { // alegere culoare
        s.rect(0f, 0f, W, H, C.alpha(C.BLACK, 0.5f)); lab(s, "Alege culoarea", W / 2, y - H * 0.06f, H * 0.035f)
        val bw = min(W * 0.2f, H * 0.12f); val gap = bw * 0.2f; val x0 = (W - (4 * bw + 3 * gap)) / 2
        for (k in 0..3) { val x = x0 + k * (bw + gap); s.rect(x, y, bw, bw, C.hex(0xF6F0E1), bw * 0.15f, C.alpha(C.WHITE, 0.6f), 2f)
            val red = k == 1 || k == 2; s.path(CardArt.suitPath(k, x + bw / 2, y + bw * 0.5f, bw * 0.3f), Fill.Solid(if (red) C.hex(0xC62828) else C.hex(0x222222))); addHit(x, y, bw, bw, BTN + base + k) }
    }
}

object SuitName { }

// ============================================================ Război
class WarView(ctx: Ctx) : CardView(ctx) {
    override fun draw(s: Scene) {
        begin(s); val gm = g as War
        pile(s, gm.deck[1].size, W / 2 - cw / 2, H * 0.06f); lab(s, "${ctx.names[1]}: ${gm.deck[1].size}", W / 2, H * 0.06f + ch + H * 0.035f)
        pile(s, gm.deck[0].size, W / 2 - cw / 2, H * 0.74f); lab(s, "${ctx.names[0]}: ${gm.deck[0].size}", W / 2, H * 0.74f - H * 0.012f)
        if (gm.lastA >= 0) { CardArt.face(s, W / 2 - cw * 1.1f, H * 0.4f, cw, ch, gm.lastA); CardArt.face(s, W / 2 + cw * 0.1f, H * 0.4f, cw, ch, gm.lastB)
            if (gm.lastWarDepth > 0) lab(s, "RĂZBOI!", W / 2, H * 0.4f - H * 0.02f, H * 0.04f, C.hex(0xFFD54F)) }
        lab(s, "Atinge pentru a întoarce cartea", W / 2, H * 0.96f, H * 0.024f, C.alpha(C.WHITE, 0.6f))
    }
    override fun tap(x: Float, y: Float) { ctx.tryMove(1) }
}

// ============================================================ Mai mare / Mai mică
class HiLoView(ctx: Ctx) : CardView(ctx) {
    override fun draw(s: Scene) {
        begin(s); val gm = g as HigherLower
        lab(s, "${ctx.names[0]}: ${gm.score[0]}", W * 0.25f, H * 0.06f); lab(s, "${ctx.names[1]}: ${gm.score[1]}", W * 0.75f, H * 0.06f)
        pile(s, 52 - gm.idx, W * 0.14f, H * 0.3f)
        CardArt.face(s, W / 2 - cw / 2, H * 0.3f, cw * 1.0f, ch, gm.cur)
        if (gm.lastNext >= 0) { lab(s, if (gm.lastCorrect) "Corect!" else "Greșit", W / 2, H * 0.3f + ch + H * 0.045f, H * 0.034f, if (gm.lastCorrect) C.hex(0x9CCC65) else C.hex(0xEF9A9A)) }
        lab(s, "Rândul: ${ctx.names[gm.turn]}", W / 2, H * 0.62f, H * 0.03f)
        bar(s, listOf("Mai mare" to 1, "Mai mică" to 2), H * 0.7f, H * 0.09f)
    }
}

// ============================================================ Blackjack
class BlackjackView(ctx: Ctx) : CardView(ctx) {
    override fun draw(s: Scene) {
        begin(s); val gm = g as Blackjack
        val w = cw * 0.8f; val h = ch * 0.8f
        lab(s, "Dealer ${if (gm.revealDealer || gm.phase != 1) gm.total(gm.dealer).toString() else ""}", W / 2, H * 0.05f)
        val dc = gm.dealer
        if (dc.isNotEmpty()) { if (gm.revealDealer || gm.phase != 1) row(s, dc, W / 2, H * 0.07f, W * 0.8f, true, w = w, h = h) else { row(s, listOf(dc[0]), W / 2 - w * 0.6f, H * 0.07f, w, true, w = w, h = h); CardArt.back(s, W / 2 + w * 0.1f, H * 0.07f, w, h) } }
        for (p in 0..1) { val x = W * (0.27f + 0.46f * p); val y = H * 0.34f
            lab(s, "${ctx.names[p]}${if (p == gm.turn && gm.phase == 1) " •" else ""}", x, y, H * 0.026f, if (p == gm.turn) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.9f))
            lab(s, "Bancă ${gm.bank[p]}  Pariu ${gm.bet[p]}", x, y + H * 0.032f, H * 0.022f, C.alpha(C.WHITE, 0.75f))
            row(s, gm.hands[p], x, y + H * 0.05f, W * 0.46f, true, w = w * 0.9f, h = h * 0.9f)
            if (gm.hands[p].isNotEmpty()) lab(s, "Total ${gm.total(gm.hands[p])}", x, y + H * 0.05f + h * 0.9f + H * 0.04f, H * 0.026f)
            if (gm.phase == 2 && gm.lastDelta[p] != 0) lab(s, (if (gm.lastDelta[p] > 0) "+" else "") + gm.lastDelta[p], x, y + H * 0.05f + h * 0.9f + H * 0.075f, H * 0.03f, if (gm.lastDelta[p] > 0) C.hex(0x9CCC65) else C.hex(0xEF9A9A)) }
        lab(s, "Runda ${gm.round + 1}/${gm.rounds}", W / 2, H * 0.94f, H * 0.022f, C.alpha(C.WHITE, 0.6f))
        bar(s, listOf("Pariu 10" to 10, "Pariu 25" to 25, "Pariu 50" to 50, "Pariu 100" to 100), H * 0.78f)
        bar(s, listOf("Cer" to 1, "Stau" to 2, "Dublez" to 3, "Continuă" to PASS), H * 0.86f)
    }
}

// ============================================================ Septica
class SepticaView(ctx: Ctx) : CardView(ctx) {
    override fun onTag(tag: Int) { ctx.tryMove(tag) }
    override fun draw(s: Scene) {
        begin(s); val gm = g as Septica; val b = bottomP(); val t = 1 - b
        lab(s, "${ctx.names[t]}  •  puncte ${gm.taken[t]}", W / 2, H * 0.04f)
        if (ctx.viewer() == -1) { backs(s, gm.hands[t].size, W / 2, H * 0.06f, W * 0.8f) } else row(s, gm.hands[t], W / 2, H * 0.06f, W * 0.8f, ctx.sees(t), w = cw * 0.8f, h = ch * 0.8f)
        pile(s, gm.stock.size, W * 0.06f, H * 0.36f); lab(s, "${gm.stock.size}", W * 0.06f + cw / 2, H * 0.36f + ch + H * 0.03f, H * 0.024f)
        if (gm.table.isNotEmpty()) row(s, gm.table, W / 2 + cw * 0.3f, H * 0.36f, W * 0.7f, true, w = cw * 0.9f, h = ch * 0.9f)
        lab(s, "${ctx.names[b]}  •  puncte ${gm.taken[b]}${if (b == gm.turn) "  •  rândul tău" else ""}", W / 2, H * 0.68f)
        if (ctx.sees(b)) row(s, gm.hands[b], W / 2, cardLayoutY() + H * 0.04f, W * 0.94f, true, { it }, { b == gm.turn && ctx.isLegal(it) }, { b != gm.turn || !ctx.isLegal(it) }) else backs(s, gm.hands[b].size, W / 2, cardLayoutY() + H * 0.04f, W * 0.8f)
        bar(s, listOf("Ia cărțile" to PASS), H * 0.9f)
    }
}

// ============================================================ Whist
class WhistView(ctx: Ctx) : CardView(ctx) {
    override fun onTag(tag: Int) { ctx.tryMove(tag) }
    override fun draw(s: Scene) {
        begin(s); val gm = g as Whist; val b = bottomP(); val t = 1 - b
        lab(s, "${ctx.names[t]} — levate ${gm.won[t]}", W / 2, H * 0.04f)
        if (ctx.sees(t)) row(s, gm.hands[t], W / 2, H * 0.06f, W * 0.95f, true, w = cw * 0.7f, h = ch * 0.7f) else backs(s, gm.hands[t].size, W / 2, H * 0.06f, W * 0.8f, cw * 0.7f, ch * 0.7f)
        val tx = W / 2; val ty = H * 0.34f
        s.rect(W * 0.18f, ty - H * 0.02f, W * 0.64f, ch * 1.25f, C.alpha(C.BLACK, 0.18f), ch * 0.1f)
        for (p in 0..1) { val c = gm.trick[p]; val x = tx + (if (p == b) -cw * 0.55f else cw * 0.55f) - cw / 2 ; if (c >= 0) CardArt.face(s, x, ty, cw, ch, c) }
        // atuul
        s.rect(W * 0.04f, H * 0.34f, cw * 0.9f, ch * 0.9f, C.hex(0xF6F0E1), cw * 0.1f); s.path(CardArt.suitPath(gm.trump, W * 0.04f + cw * 0.45f, H * 0.34f + ch * 0.4f, cw * 0.28f), Fill.Solid(if (gm.trump == 1 || gm.trump == 2) C.hex(0xC62828) else C.hex(0x222222))); lab(s, "Atu", W * 0.04f + cw * 0.45f, H * 0.34f + ch * 0.82f, H * 0.02f, C.hex(0x333333))
        lab(s, "${ctx.names[b]} — levate ${gm.won[b]}${if (b == gm.turn) "  •  rândul tău" else ""}", W / 2, H * 0.68f)
        if (ctx.sees(b)) row(s, gm.hands[b], W / 2, cardLayoutY() + H * 0.04f, W * 0.97f, true, { it }, { b == gm.turn && ctx.isLegal(it) }, { b != gm.turn || !ctx.isLegal(it) }) else backs(s, gm.hands[b].size, W / 2, cardLayoutY() + H * 0.04f, W * 0.8f)
    }
}

// ============================================================ Macao și Nouă nebun (Crazy eights)
class MacaoView(ctx: Ctx, val crazy: Boolean = false) : CardView(ctx) {
    private var pickCard = -1
    override fun reset() { pickCard = -1 }
    override fun onTag(tag: Int) {
        if (pickCard >= 0) return
        val special = if (crazy) Cards.rank(tag) == 7 else (Cards.rank(tag) == 6 || Cards.rank(tag) == 0)
        if (special && ctx.legal.any { it >= 1000 && it < 2000 && (it - 1000) / 4 == tag }) { pickCard = tag; return }
        ctx.tryMove(tag)
    }
    override fun draw(s: Scene) {
        begin(s)
        val hands: Array<ArrayList<Int>>; val stock: List<Int>; val discard: List<Int>; val suit: Int
        if (crazy) { val gm = g as CrazyEights; hands = gm.hands; stock = gm.stock; discard = gm.discard; suit = gm.suit } else { val gm = g as Macao; hands = gm.hands; stock = gm.stock; discard = gm.discard; suit = gm.suit }
        val b = bottomP(); val t = 1 - b; val turn = g.turn
        lab(s, "${ctx.names[t]} (${hands[t].size})", W / 2, H * 0.04f)
        if (ctx.sees(t) && ctx.viewer() == 2) row(s, hands[t], W / 2, H * 0.06f, W * 0.9f, true, w = cw * 0.75f, h = ch * 0.75f) else backs(s, hands[t].size, W / 2, H * 0.06f, W * 0.9f, cw * 0.75f, ch * 0.75f)
        pile(s, stock.size, W * 0.5f - cw * 1.2f, H * 0.34f, BTN + 2000)
        if (discard.isNotEmpty()) CardArt.face(s, W * 0.5f + cw * 0.2f, H * 0.34f, cw, ch, discard.last())
        // culoarea cerută
        val red = suit == 1 || suit == 2
        s.rect(W * 0.84f, H * 0.36f, cw * 0.6f, cw * 0.6f, C.hex(0xF6F0E1), cw * 0.1f); s.path(CardArt.suitPath(suit, W * 0.84f + cw * 0.3f, H * 0.36f + cw * 0.3f, cw * 0.2f), Fill.Solid(if (red) C.hex(0xC62828) else C.hex(0x222222)))
        if (!crazy) { val gm = g as Macao; if (gm.drawPending > 0) lab(s, "Tragi +${gm.drawPending}", W / 2, H * 0.34f - H * 0.02f, H * 0.03f, C.hex(0xFFAB91)); if (gm.skipPending > 0) lab(s, "Pierzi tura", W / 2, H * 0.34f - H * 0.02f, H * 0.03f, C.hex(0xFFAB91)) }
        lab(s, "${ctx.names[b]}${if (b == turn) "  •  rândul tău" else ""}", W / 2, H * 0.68f)
        if (ctx.sees(b)) row(s, hands[b], W / 2, cardLayoutY() + H * 0.04f, W * 0.97f, true, { it }, { b == turn && ctx.legal.any { m -> m == it || (m in 1000..1999 && (m - 1000) / 4 == it) } }, { b != turn || ctx.legal.none { m -> m == it || (m in 1000..1999 && (m - 1000) / 4 == it) } }) else backs(s, hands[b].size, W / 2, cardLayoutY() + H * 0.04f, W * 0.8f)
        if (crazy) bar(s, listOf("Pas" to PASS), H * 0.9f) else bar(s, listOf("Primesc" to 2001), H * 0.9f)
        if (pickCard >= 0) { hits.clear(); suitBtns(s, H * 0.45f, 1000 + pickCard * 4, pickCard) }
    }
    override fun tap(x: Float, y: Float) { val t = hitAt(x, y) ?: return; if (t >= BTN) { val m = t - BTN; pickCard = -1; ctx.tryMove(m); return }; if (pickCard >= 0) { pickCard = -1; return }; onTag(t) }
}

// ============================================================ Pescuit (Go Fish)
class GoFishView(ctx: Ctx) : CardView(ctx) {
    override fun onTag(tag: Int) { ctx.tryMove(Cards.rank(tag)) }
    override fun draw(s: Scene) {
        begin(s); val gm = g as GoFish; val b = bottomP(); val t = 1 - b
        lab(s, "${ctx.names[t]} • seturi ${gm.books[t].size}", W / 2, H * 0.04f)
        if (ctx.viewer() == 2) row(s, gm.hands[t], W / 2, H * 0.06f, W * 0.9f, true, w = cw * 0.7f, h = ch * 0.7f) else backs(s, gm.hands[t].size, W / 2, H * 0.06f, W * 0.9f, cw * 0.7f, ch * 0.7f)
        pile(s, gm.stock.size, W / 2 - cw / 2, H * 0.34f); lab(s, "${gm.stock.size}", W / 2, H * 0.34f + ch + H * 0.03f, H * 0.024f)
        if (gm.lastAsked >= 0) lab(s, "Ultima cerere: ${Cards.RANK_NAMES[gm.lastAsked]}${if (gm.lastFished) " — pescuit" else " — primit ${gm.lastGot}"}", W / 2, H * 0.58f, H * 0.024f, C.alpha(C.WHITE, 0.8f))
        lab(s, "${ctx.names[b]} • seturi ${gm.books[b].size}${if (b == gm.turn) "  •  cere un rang" else ""}", W / 2, H * 0.68f)
        if (ctx.sees(b)) row(s, gm.hands[b].sortedBy { Cards.rank(it) }, W / 2, cardLayoutY() + H * 0.04f, W * 0.97f, true, { it }, { b == gm.turn }) else backs(s, gm.hands[b].size, W / 2, cardLayoutY() + H * 0.04f, W * 0.8f)
    }
}

// ============================================================ Memorie
class MemoryView(ctx: Ctx) : CardView(ctx) {
    private var gr = Grid(0f, 0f, 1f, 1f, 4, 6)
    override fun draw(s: Scene) {
        begin(s, 2); val gm = g as CardMemory
        lab(s, "${ctx.names[0]}: ${gm.score[0]}", W * 0.25f, H * 0.04f, col = if (gm.turn == 0) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.8f)); lab(s, "${ctx.names[1]}: ${gm.score[1]}", W * 0.75f, H * 0.04f, col = if (gm.turn == 1) C.hex(0xFFD54F) else C.alpha(C.WHITE, 0.8f))
        val cols = if (W > H) 6 else 4; val rows = 24 / cols
        val aw = W * 0.96f; val ah = H * 0.86f; val c0 = min(aw / cols / 0.72f, ah / rows) * 0.92f; val ww = c0 * 0.68f
        val gx = (W - cols * c0 * 0.76f) / 2; val gy = H * 0.07f + (ah - rows * c0) / 2
        gr = Grid(gx, gy, cols * c0 * 0.76f, rows * c0, cols, rows)
        for (i in 0 until 24) { val c = i % cols; val r = i / cols; val x = gr.x + c * gr.cw + (gr.cw - ww) / 2; val y = gr.y + r * gr.ch + (gr.ch - c0 * 0.96f) / 2
            if (gm.matched[i]) { s.rect(x, y, ww, c0 * 0.96f, C.alpha(C.WHITE, 0.06f), ww * 0.1f); continue }
            if (gm.up[i]) CardArt.face(s, x, y, ww, c0 * 0.96f, gm.card[i], i == gm.first) else CardArt.back(s, x, y, ww, c0 * 0.96f) }
    }
    override fun tap(x: Float, y: Float) { if (gr.inside(x, y)) ctx.tryMove(gr.row(y) * gr.cols + gr.col(x)) }
}

// ============================================================ Gin Rummy
class GinView(ctx: Ctx) : CardView(ctx) {
    private var sel = -1
    override fun reset() { sel = -1 }
    override fun onTag(tag: Int) { if (tag == -77) return; sel = if (sel == tag) -1 else tag }
    override fun draw(s: Scene) {
        begin(s); val gm = g as GinRummy; val b = bottomP(); val t = 1 - b
        lab(s, "${ctx.names[t]} • ${gm.score[t]}", W / 2, H * 0.04f)
        if (ctx.viewer() == 2) row(s, gm.hands[t], W / 2, H * 0.06f, W * 0.95f, true, w = cw * 0.7f, h = ch * 0.7f) else backs(s, gm.hands[t].size, W / 2, H * 0.06f, W * 0.95f, cw * 0.7f, ch * 0.7f)
        pile(s, gm.stock.size, W / 2 - cw * 1.2f, H * 0.34f, BTN + 1); if (gm.discard.isNotEmpty()) { CardArt.face(s, W / 2 + cw * 0.2f, H * 0.34f, cw, ch, gm.discard.last()); addHit(W / 2 + cw * 0.2f, H * 0.34f, cw, ch, BTN + 2) }
        lab(s, "${ctx.names[b]} • ${gm.score[b]}", W / 2, H * 0.68f)
        if (gm.roundEnded) lab(s, "Runda încheiată: ${gm.lastResult} (${gm.lastDelta} pct)", W / 2, H * 0.6f, H * 0.026f, C.hex(0xFFD54F))
        if (ctx.sees(b)) row(s, gm.hands[b], W / 2, cardLayoutY() + H * 0.05f, W * 0.97f, true, { it }, { sel == it }, { false }, { sel == it }) else backs(s, gm.hands[b].size, W / 2, cardLayoutY() + H * 0.05f, W * 0.8f)
        if (sel >= 0) bar(s, listOf("Aruncă" to 100 + sel, "Bat" to 200 + sel), H * 0.9f)
        bar(s, listOf("Runda următoare" to PASS), H * 0.9f)
    }
    override fun tap(x: Float, y: Float) { val t = hitAt(x, y) ?: return; if (t >= BTN) { val m = t - BTN; if (ctx.tryMove(m)) sel = -1; return }; onTag(t) }
}

// ============================================================ Poker (Texas Hold'em)
class HoldemView(ctx: Ctx) : CardView(ctx) {
    override fun draw(s: Scene) {
        begin(s, 1); val gm = g as Holdem; val b = bottomP(); val t = 1 - b
        lab(s, "${ctx.names[t]} • jetoane ${gm.stacks[t]}${if (gm.bets[t] > 0) "  (pariu ${gm.bets[t]})" else ""}", W / 2, H * 0.04f)
        if (ctx.viewer() == 2 || gm.showdown) row(s, gm.hole[t].toList(), W / 2, H * 0.06f, cw * 2.2f, true, w = cw * 0.8f, h = ch * 0.8f) else backs(s, 2, W / 2, H * 0.06f, cw * 2.2f)
        row(s, gm.board, W / 2, H * 0.34f, W * 0.95f, true, w = cw * 0.85f, h = ch * 0.85f)
        if (gm.board.isEmpty()) s.rect(W * 0.2f, H * 0.34f, W * 0.6f, ch * 0.85f, null, 14f, C.alpha(C.WHITE, 0.25f), 2f)
        lab(s, "Pot ${gm.pot}  •  blind ${gm.sb}/${gm.bb}  •  mâna ${gm.handNo}", W / 2, H * 0.34f + ch * 0.85f + H * 0.045f, H * 0.026f, C.hex(0xFFD54F))
        if (gm.handOver && gm.lastDesc[0].isNotEmpty()) lab(s, if (gm.lastWinner < 0) "Egalitate" else "${ctx.names[gm.lastWinner]} câștigă ${gm.lastPotWon}", W / 2, H * 0.34f + ch * 0.85f + H * 0.085f, H * 0.03f, C.hex(0x9CCC65))
        lab(s, "${ctx.names[b]} • jetoane ${gm.stacks[b]}${if (gm.bets[b] > 0) "  (pariu ${gm.bets[b]})" else ""}${if (b == gm.button) "  •  D" else ""}", W / 2, H * 0.66f)
        if (ctx.sees(b)) row(s, gm.hole[b].toList(), W / 2, H * 0.69f, cw * 2.4f, true) else backs(s, 2, W / 2, H * 0.69f, cw * 2.4f)
        val bet = gm.bets[1 - gm.turn] - gm.bets[gm.turn]
        bar(s, listOf("Fold" to 1, (if (bet > 0) "Call $bet" else "Check") to 2, "Continuă" to PASS), H * 0.86f)
        bar(s, listOf("Raise" to 10, "½ pot" to 11, "Pot" to 12, "All-in" to 13), H * 0.94f, H * 0.055f)
    }
}

// ============================================================ Solitaire duel
class SolitaireView(ctx: Ctx) : CardView(ctx) {
    private val colHit = Array(7) { floatArrayOf(0f, 0f, 0f, 0f) }
    private var stockHit = floatArrayOf(0f, 0f, 0f, 0f); private var wasteHit = floatArrayOf(0f, 0f, 0f, 0f)
    private var bi = 0
    private var cardRects = ArrayList<FloatArray>()  // x,y,w,h,col,idx
    override fun draw(s: Scene) {
        begin(s); val gm = g as SolitaireDuel; cardRects.clear()
        bi = if (ctx.mode == 0) ctx.seat else gm.turn
        val b = gm.boards[bi]; val o = gm.boards[1 - bi]
        val w = min(W / 7.6f, H * 0.14f); val h = w * 1.42f; val gap = (W - w * 7) / 8
        lab(s, "${ctx.names[1 - bi]}: ${o.score()}/52 • mutări ${o.moves}", W / 2, H * 0.03f, H * 0.022f, C.alpha(C.WHITE, 0.75f))
        lab(s, "${ctx.names[bi]}: ${b.score()}/52 • mutări ${b.moves}", W / 2, H * 0.065f, H * 0.026f)
        val y0 = H * 0.08f
        // pachet + deșeu
        stockHit = floatArrayOf(gap, y0, w, h)
        if (b.stock.isNotEmpty()) { CardArt.back(s, gap, y0, w, h) } else s.rect(gap, y0, w, h, null, w * 0.1f, C.alpha(C.WHITE, 0.3f), 2f)
        wasteHit = floatArrayOf(gap * 2 + w, y0, w, h); if (b.waste.isNotEmpty()) CardArt.face(s, gap * 2 + w, y0, w, h, b.waste.last())
        for (f in 0..3) { val x = gap + (3 + f) * (w + gap); s.rect(x, y0, w, h, null, w * 0.1f, C.alpha(C.WHITE, 0.3f), 2f); if (b.found[f] > 0) CardArt.face(s, x, y0, w, h, f * 13 + b.found[f] - 1) }
        val ty = y0 + h + H * 0.03f; val room = H - ty - H * 0.02f
        for (c in 0..6) { val x = gap + c * (w + gap); val col = b.tab[c]; val n = col.size; val nUp = b.up[c]
            colHit[c] = floatArrayOf(x, ty, w, room)
            if (n == 0) { s.rect(x, ty, w, h, null, w * 0.1f, C.alpha(C.WHITE, 0.25f), 2f); continue }
            val down = n - nUp; val dStep = h * 0.12f; var uStep = min(h * 0.3f, (room - h - down * dStep) / max(1, nUp - 1)); uStep = max(uStep, h * 0.14f)
            var y = ty
            for (i in 0 until n) { if (i < down) { CardArt.back(s, x, y, w, h); y += dStep } else { CardArt.face(s, x, y, w, h, col[i]); cardRects.add(floatArrayOf(x, y, w, if (i == n - 1) h else uStep, c.toFloat(), i.toFloat())); y += uStep } } }
    }
    override fun tap(x: Float, y: Float) {
        val gm = g as SolitaireDuel; val b = gm.boards[bi]
        if (inRect(x, y, stockHit[0], stockHit[1], stockHit[2], stockHit[3])) { ctx.tryMove(1); return }
        if (inRect(x, y, wasteHit[0], wasteHit[1], wasteHit[2], wasteHit[3])) { if (ctx.tryMove(10)) return; for (t in 0..6) if (ctx.tryMove(20 + t)) return; return }
        for (k in cardRects.indices.reversed()) { val r = cardRects[k]; if (inRect(x, y, r[0], r[1], r[2], r[3])) { val c = r[4].toInt(); val idx = r[5].toInt()
            if (idx == b.tab[c].size - 1 && ctx.tryMove(30 + c)) return
            for (t in 0..6) if (ctx.tryMove(1000 + (c * 7 + t) * 20 + idx)) return; return } }
    }
}
