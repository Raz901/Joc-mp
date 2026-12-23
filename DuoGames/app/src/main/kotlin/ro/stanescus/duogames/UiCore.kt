package ro.stanescus.duogames

import kotlin.math.*

/** Context partajat între ecranul de joc și vizualizări (Kotlin pur, testabil fără Android). */
class Ctx {
    var game: TurnGame = TicTacToe()
    var submit: (Int) -> Unit = {}
    var canMove = true
    var lastMove = -1
    var mode = 0                   // 0 un jucător, 1 față în față, 2 pasează telefonul
    var seat = 0                   // jucătorul văzut „jos”
    var dark = false
    var tms = 0f
    var names = arrayOf("Jucător 1", "Jucător 2")
    var legal: IntArray = IntArray(0)
    var coverHidden = false        // true = informația ascunsă se afișează (pasare telefon confirmat)
    fun refresh() { legal = if (canMove && game.winner == ONGOING) game.legal() else IntArray(0) }
    fun isLegal(m: Int): Boolean { for (x in legal) if (x == m) return true; return false }
    fun tryMove(m: Int): Boolean { if (canMove && game.winner == ONGOING && isLegal(m)) { submit(m); return true }; return false }
    val over get() = game.winner != ONGOING
    var peekAll = false
    /** Cine are voie să vadă informația ascunsă: 0/1 = jucătorul, 2 = toți, -1 = nimeni (ecran de acoperire). */
    fun viewer(): Int = if (game.winner != ONGOING || peekAll) 2 else if (mode == 2) (if (coverHidden) game.turn else -1) else seat
    fun sees(p: Int): Boolean { val v = viewer(); return v == 2 || v == p }
}

/** Bază pentru toate vizualizările pe rând. Coordonate în pixeli ai suprafeței [W]×[H]. */
abstract class GameView(val ctx: Ctx) {
    var W = 1000f; var H = 1000f
    abstract fun draw(s: Scene)
    open fun tap(x: Float, y: Float) {}
    open fun down(x: Float, y: Float) {}
    open fun drag(x: Float, y: Float) {}
    open fun up(x: Float, y: Float) {}
    open fun reset() {}
    /** true cât timp se redă o animație (intrarea este blocată). */
    open val busy: Boolean get() = false
    /** true pentru vizualizările care se joacă prin tragere (nu prin atingere). */
    open val dragOnly: Boolean get() = false
    val g: TurnGame get() = ctx.game
    // geometrie pătrată centrată
    val bs: Float get() = min(W, H) * 0.94f
    val bx: Float get() = (W - bs) / 2
    val by: Float get() = (H - bs) / 2
    fun inRect(x: Float, y: Float, rx: Float, ry: Float, rw: Float, rh: Float) = x >= rx && x <= rx + rw && y >= ry && y <= ry + rh
    fun hl(s: Scene, cx: Float, cy: Float, r: Float, col: Int = C.hex(0xFFD54F), a: Float = 0.9f) { s.circle(cx, cy, r, null, C.alpha(col, a), max(2f, r * 0.12f)) }
    fun dot(s: Scene, cx: Float, cy: Float, r: Float, col: Int = C.hex(0x66BB6A)) { s.circle(cx, cy, r, C.alpha(col, 0.78f)); s.circle(cx, cy, r * 0.55f, C.alpha(C.WHITE, 0.35f)) }
    /** Masa pe care stă tabla. */
    fun table(s: Scene, tone: Int = 0) {
        val base = when (tone) { 1 -> C.hex(0x23412F); 2 -> C.hex(0x3A2B33); else -> if (ctx.dark) C.hex(0x2B2119) else C.hex(0x6B4A32) }
        if (tone == 0) Tex.wood(s, 0f, 0f, W, H, base, 11L, false, 0f, 34) else Tex.felt(s, 0f, 0f, W, H, base, 5L)
        s.rect(0f, 0f, W, H, Fill.Rad(W / 2, H / 2, max(W, H) * 0.75f, intArrayOf(C.alpha(C.BLACK, 0f), C.alpha(C.BLACK, 0.38f)), floatArrayOf(0.55f, 1f)))
    }
    /** Cadru de lemn cu bizotare și interior. */
    fun frame(s: Scene, x: Float, y: Float, w: Float, h: Float, thick: Float, wood: Int = C.hex(0x7A4B2A), inner: Int = 0, seed: Long = 7L): FloatArray {
        s.softShadowRect(x, y, w, h, thick * 0.3f, thick * 0.9f, 0.5f, thick * 0.25f)
        Tex.wood(s, x, y, w, h, wood, seed, false, thick * 0.3f)
        s.rect(x, y, w, h, null, thick * 0.3f, C.alpha(C.WHITE, 0.22f), 1.5f)
        val ix = x + thick; val iy = y + thick; val iw = w - 2 * thick; val ih = h - 2 * thick
        s.rect(ix - 2, iy - 2, iw + 4, ih + 4, C.alpha(C.BLACK, 0.35f), 2f)
        if (inner != 0) s.rect(ix, iy, iw, ih, inner)
        return floatArrayOf(ix, iy, iw, ih)
    }
}

/** Utilitar: celulele unui tablou n×m în interiorul unui dreptunghi. */
class Grid(val x: Float, val y: Float, val w: Float, val h: Float, val cols: Int, val rows: Int) {
    val cw = w / cols; val ch = h / rows
    fun cx(c: Int) = x + (c + 0.5f) * cw
    fun cy(r: Int) = y + (r + 0.5f) * ch
    fun col(px: Float) = floor((px - x) / cw).toInt()
    fun row(py: Float) = floor((py - y) / ch).toInt()
    fun inside(px: Float, py: Float) = px >= x && px < x + w && py >= y && py < y + h
}

// ===================================================================== Paletă
object Pal {
    val IVORY = C.hex(0xEFE3C8); val EBONY = C.hex(0x2A2623); val RED = C.hex(0xB3392E); val SAGE = C.hex(0x6E9A76); val GOLD = C.hex(0xD9B04A); val NAVY = C.hex(0x27466B)
    val CREAM = C.hex(0xF6F0E1); val SAGE_L = C.hex(0xCADBC8); val TEAL = C.hex(0x2F7F7A); val TERRA = C.hex(0xC0623A)
    fun seat(p: Int) = if (p == 0) IVORY else EBONY
}
