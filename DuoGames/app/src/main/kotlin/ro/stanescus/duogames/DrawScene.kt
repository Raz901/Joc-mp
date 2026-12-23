package ro.stanescus.duogames

import kotlin.math.*

/** Culori ARGB ca Int + utilitare. */
object C {
    fun argb(a: Int, r: Int, g: Int, b: Int) = (a shl 24) or (r shl 16) or (g shl 8) or b
    fun rgb(r: Int, g: Int, b: Int) = argb(255, r, g, b)
    fun hex(v: Int) = (0xFF shl 24) or v
    fun a(c: Int) = (c ushr 24) and 255
    fun r(c: Int) = (c shr 16) and 255
    fun g(c: Int) = (c shr 8) and 255
    fun b(c: Int) = c and 255
    fun mix(c1: Int, c2: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        return argb((a(c1) + (a(c2) - a(c1)) * k).toInt(), (r(c1) + (r(c2) - r(c1)) * k).toInt(), (g(c1) + (g(c2) - g(c1)) * k).toInt(), (b(c1) + (b(c2) - b(c1)) * k).toInt())
    }
    fun light(c: Int, t: Float) = mix(c, WHITE, t)
    fun dark(c: Int, t: Float) = mix(c, BLACK, t)
    fun alpha(c: Int, a: Float) = (c and 0xFFFFFF) or ((a.coerceIn(0f, 1f) * 255).toInt() shl 24)
    const val WHITE = -1
    const val BLACK = 0xFF000000.toInt()
    const val TRANSPARENT = 0
}

/** Pensule. */
sealed class Fill {
    class Solid(val c: Int) : Fill()
    class Lin(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val cols: IntArray, val stops: FloatArray? = null) : Fill()
    class Rad(val cx: Float, val cy: Float, val r: Float, val cols: IntArray, val stops: FloatArray? = null) : Fill()
}

/** Comenzi de cale. */
sealed class PathCmd {
    class Move(val x: Float, val y: Float) : PathCmd()
    class Line(val x: Float, val y: Float) : PathCmd()
    class Cubic(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val x: Float, val y: Float) : PathCmd()
    class Quad(val x1: Float, val y1: Float, val x: Float, val y: Float) : PathCmd()
    object Close : PathCmd()
}

sealed class Op {
    class Rect(val x: Float, val y: Float, val w: Float, val h: Float, val r: Float, val fill: Fill?, val stroke: Int, val sw: Float) : Op()
    class Oval(val cx: Float, val cy: Float, val rx: Float, val ry: Float, val fill: Fill?, val stroke: Int, val sw: Float) : Op()
    class Line(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val c: Int, val w: Float, val round: Boolean) : Op()
    class Path(val cmds: List<PathCmd>, val fill: Fill?, val stroke: Int, val sw: Float) : Op()
    class Text(val s: String, val x: Float, val y: Float, val size: Float, val c: Int, val align: Int, val bold: Boolean) : Op()   // align: 0 stânga, 1 centru, 2 dreapta
    class Push(val tx: Float, val ty: Float, val rot: Float, val sc: Float) : Op()    // rotire în grade în jurul (tx,ty)
    object Pop : Op()
    class Clip(val x: Float, val y: Float, val w: Float, val h: Float) : Op()
    object Unclip : Op()
    class Img(val name: String, val x: Float, val y: Float, val w: Float, val h: Float, val a: Float) : Op()   // imagine din resurse (drawable/<name>)
}

/** Descriere hartă de atingere (ID pentru zonă). */
class Scene {
    val ops = ArrayList<Op>(512)
    fun clear() = ops.clear()
    fun rect(x: Float, y: Float, w: Float, h: Float, fill: Fill?, r: Float = 0f, stroke: Int = 0, sw: Float = 0f) { ops.add(Op.Rect(x, y, w, h, r, fill, stroke, sw)) }
    fun rect(x: Float, y: Float, w: Float, h: Float, color: Int, r: Float = 0f, stroke: Int = 0, sw: Float = 0f) { ops.add(Op.Rect(x, y, w, h, r, Fill.Solid(color), stroke, sw)) }
    fun oval(cx: Float, cy: Float, rx: Float, ry: Float, fill: Fill?, stroke: Int = 0, sw: Float = 0f) { ops.add(Op.Oval(cx, cy, rx, ry, fill, stroke, sw)) }
    fun circle(cx: Float, cy: Float, r: Float, color: Int, stroke: Int = 0, sw: Float = 0f) { ops.add(Op.Oval(cx, cy, r, r, Fill.Solid(color), stroke, sw)) }
    fun circle(cx: Float, cy: Float, r: Float, fill: Fill?, stroke: Int = 0, sw: Float = 0f) { ops.add(Op.Oval(cx, cy, r, r, fill, stroke, sw)) }
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, c: Int, w: Float, round: Boolean = true) { ops.add(Op.Line(x1, y1, x2, y2, c, w, round)) }
    fun path(cmds: List<PathCmd>, fill: Fill?, stroke: Int = 0, sw: Float = 0f) { ops.add(Op.Path(cmds, fill, stroke, sw)) }
    fun poly(pts: FloatArray, fill: Fill?, stroke: Int = 0, sw: Float = 0f) {
        val c = ArrayList<PathCmd>(); c.add(PathCmd.Move(pts[0], pts[1])); var i = 2; while (i < pts.size) { c.add(PathCmd.Line(pts[i], pts[i + 1])); i += 2 }; c.add(PathCmd.Close); ops.add(Op.Path(c, fill, stroke, sw))
    }
    fun text(s: String, x: Float, y: Float, size: Float, c: Int, align: Int = 1, bold: Boolean = false) { ops.add(Op.Text(s, x, y, size, c, align, bold)) }
    fun push(tx: Float, ty: Float, rot: Float = 0f, sc: Float = 1f) { ops.add(Op.Push(tx, ty, rot, sc)) }
    fun pop() { ops.add(Op.Pop) }
    fun clip(x: Float, y: Float, w: Float, h: Float) { ops.add(Op.Clip(x, y, w, h)) }
    fun unclip() { ops.add(Op.Unclip) }
    fun image(name: String, x: Float, y: Float, w: Float, h: Float, a: Float = 1f) { ops.add(Op.Img(name, x, y, w, h, a)) }

    /** Umbră moale: straturi concentrice cu alfa mic (fără blur nativ). */
    fun softShadowRect(x: Float, y: Float, w: Float, h: Float, r: Float, spread: Float, alpha: Float = 0.22f, dy: Float = 0f, dx: Float = 0f) {
        val n = 5
        for (i in n downTo 1) { val k = i / n.toFloat(); val s = spread * k; rect(x - s + dx, y - s + dy, w + 2 * s, h + 2 * s, C.alpha(C.BLACK, alpha / n * (1.15f - k * 0.5f)), r + s) }
    }
    fun softShadowOval(cx: Float, cy: Float, rx: Float, ry: Float, spread: Float, alpha: Float = 0.25f) {
        val n = 5
        for (i in n downTo 1) { val k = i / n.toFloat(); val s = spread * k; oval(cx, cy, rx + s, ry + s * 0.7f, Fill.Solid(C.alpha(C.BLACK, alpha / n * (1.15f - k * 0.5f)))) }
    }
}

// =============================================================== Căi utile
object P {
    fun circle(cx: Float, cy: Float, r: Float): List<PathCmd> {
        val k = 0.5523f * r
        return listOf(PathCmd.Move(cx + r, cy), PathCmd.Cubic(cx + r, cy + k, cx + k, cy + r, cx, cy + r), PathCmd.Cubic(cx - k, cy + r, cx - r, cy + k, cx - r, cy), PathCmd.Cubic(cx - r, cy - k, cx - k, cy - r, cx, cy - r), PathCmd.Cubic(cx + k, cy - r, cx + r, cy - k, cx + r, cy), PathCmd.Close)
    }
    /** Inimă, centrată în (cx,cy), lățime ~2s. */
    fun heart(cx: Float, cy: Float, s: Float): List<PathCmd> = listOf(
        PathCmd.Move(cx, cy + s), PathCmd.Cubic(cx - s * 1.5f, cy - s * 0.1f, cx - s * 0.95f, cy - s * 1.25f, cx, cy - s * 0.4f),
        PathCmd.Cubic(cx + s * 0.95f, cy - s * 1.25f, cx + s * 1.5f, cy - s * 0.1f, cx, cy + s), PathCmd.Close)
    fun diamond(cx: Float, cy: Float, s: Float): List<PathCmd> = listOf(PathCmd.Move(cx, cy - s * 1.15f), PathCmd.Cubic(cx + s * 0.2f, cy - s * 0.5f, cx + s * 0.6f, cy - s * 0.2f, cx + s * 0.8f, cy),
        PathCmd.Cubic(cx + s * 0.6f, cy + s * 0.2f, cx + s * 0.2f, cy + s * 0.5f, cx, cy + s * 1.15f), PathCmd.Cubic(cx - s * 0.2f, cy + s * 0.5f, cx - s * 0.6f, cy + s * 0.2f, cx - s * 0.8f, cy),
        PathCmd.Cubic(cx - s * 0.6f, cy - s * 0.2f, cx - s * 0.2f, cy - s * 0.5f, cx, cy - s * 1.15f), PathCmd.Close)
    fun spade(cx: Float, cy: Float, s: Float): List<PathCmd> = listOf(
        PathCmd.Move(cx, cy - s * 1.1f), PathCmd.Cubic(cx + s * 0.4f, cy - s * 0.5f, cx + s * 1.35f, cy - s * 0.1f, cx + s * 0.95f, cy + s * 0.5f),
        PathCmd.Cubic(cx + s * 0.7f, cy + s * 0.85f, cx + s * 0.25f, cy + s * 0.7f, cx + s * 0.18f, cy + s * 0.55f),
        PathCmd.Cubic(cx + s * 0.2f, cy + s * 0.9f, cx + s * 0.35f, cy + s * 1.05f, cx + s * 0.55f, cy + s * 1.1f), PathCmd.Line(cx - s * 0.55f, cy + s * 1.1f),
        PathCmd.Cubic(cx - s * 0.35f, cy + s * 1.05f, cx - s * 0.2f, cy + s * 0.9f, cx - s * 0.18f, cy + s * 0.55f),
        PathCmd.Cubic(cx - s * 0.25f, cy + s * 0.7f, cx - s * 0.7f, cy + s * 0.85f, cx - s * 0.95f, cy + s * 0.5f),
        PathCmd.Cubic(cx - s * 1.35f, cy - s * 0.1f, cx - s * 0.4f, cy - s * 0.5f, cx, cy - s * 1.1f), PathCmd.Close)
    fun club(cx: Float, cy: Float, s: Float): List<PathCmd> {
        val l = ArrayList<PathCmd>()
        l.addAll(circle(cx, cy - s * 0.55f, s * 0.5f)); l.addAll(circle(cx - s * 0.58f, cy + s * 0.18f, s * 0.5f)); l.addAll(circle(cx + s * 0.58f, cy + s * 0.18f, s * 0.5f))
        l.add(PathCmd.Move(cx - s * 0.12f, cy)); l.add(PathCmd.Line(cx + s * 0.12f, cy)); l.add(PathCmd.Cubic(cx + s * 0.12f, cy + s * 0.7f, cx + s * 0.35f, cy + s * 1.0f, cx + s * 0.55f, cy + s * 1.1f))
        l.add(PathCmd.Line(cx - s * 0.55f, cy + s * 1.1f)); l.add(PathCmd.Cubic(cx - s * 0.35f, cy + s * 1.0f, cx - s * 0.12f, cy + s * 0.7f, cx - s * 0.12f, cy)); l.add(PathCmd.Close)
        return l
    }
    fun star(cx: Float, cy: Float, r: Float, points: Int = 5, inner: Float = 0.45f): FloatArray {
        val a = FloatArray(points * 4); for (i in 0 until points * 2) { val rr = if (i % 2 == 0) r else r * inner; val t = -PI / 2 + i * PI / points; a[i * 2] = cx + (rr * cos(t)).toFloat(); a[i * 2 + 1] = cy + (rr * sin(t)).toFloat() }
        return a
    }
    fun roundedRect(x: Float, y: Float, w: Float, h: Float, r: Float): List<PathCmd> {
        val k = r * 0.5523f
        return listOf(PathCmd.Move(x + r, y), PathCmd.Line(x + w - r, y), PathCmd.Cubic(x + w - r + k, y, x + w, y + r - k, x + w, y + r), PathCmd.Line(x + w, y + h - r),
            PathCmd.Cubic(x + w, y + h - r + k, x + w - r + k, y + h, x + w - r, y + h), PathCmd.Line(x + r, y + h), PathCmd.Cubic(x + r - k, y + h, x, y + h - r + k, x, y + h - r),
            PathCmd.Line(x, y + r), PathCmd.Cubic(x, y + r - k, x + r - k, y, x + r, y), PathCmd.Close)
    }
}

/** Generator determinist de zgomot pentru texturi. */
class Noise(var s: Long) {
    fun next(): Float { s = s * 6364136223846793005L + 1442695040888963407L; return ((s ushr 33).toInt() and 0xFFFFF) / 1048575f }
    fun range(a: Float, b: Float) = a + (b - a) * next()
}

// =============================================================== Texturi procedurale
object Tex {
    /** Lemn cu fibre: gradient + vene sinusoidale + noduri. */
    fun wood(s: Scene, x: Float, y: Float, w: Float, h: Float, base: Int, seed: Long, vertical: Boolean = false, radius: Float = 0f, grain: Int = 26) {
        val n = Noise(seed)
        s.rect(x, y, w, h, Fill.Lin(x, y, if (vertical) x + w else x, if (vertical) y else y + h, intArrayOf(C.light(base, 0.12f), base, C.dark(base, 0.16f)), floatArrayOf(0f, 0.5f, 1f)), radius)
        s.clip(x, y, w, h)
        val len = if (vertical) h else w; val thick = if (vertical) w else h
        for (i in 0 until grain) {
            val o = n.range(0f, thick); val amp = n.range(0.4f, 3.0f); val fr = n.range(0.004f, 0.016f); val ph = n.range(0f, 6.28f)
            val tone = if (n.next() > 0.5f) C.dark(base, n.range(0.1f, 0.3f)) else C.light(base, n.range(0.05f, 0.15f))
            val steps = 12; var px = 0f; var py = 0f
            for (k in 0..steps) {
                val t = k / steps.toFloat() * len; val off = o + sin(t * fr * 6.28f + ph) * amp
                val X = if (vertical) x + off else x + t; val Y = if (vertical) y + t else y + off
                if (k > 0) s.line(px, py, X, Y, C.alpha(tone, 0.22f), n.range(0.6f, 1.6f), false)
                px = X; py = Y
            }
        }
        s.unclip()
    }
    fun felt(s: Scene, x: Float, y: Float, w: Float, h: Float, base: Int, seed: Long, radius: Float = 0f) {
        s.rect(x, y, w, h, Fill.Rad(x + w / 2, y + h / 2, hypot(w, h) * 0.62f, intArrayOf(C.light(base, 0.12f), base, C.dark(base, 0.35f)), floatArrayOf(0f, 0.55f, 1f)), radius)
        val n = Noise(seed); s.clip(x, y, w, h)
        for (i in 0 until 110) { val px = x + n.next() * w; val py = y + n.next() * h; s.circle(px, py, n.range(0.5f, 1.2f), C.alpha(if (n.next() > 0.5f) C.WHITE else C.BLACK, 0.045f)) }
        s.unclip()
    }
    fun marble(s: Scene, x: Float, y: Float, w: Float, h: Float, base: Int, seed: Long, radius: Float = 0f) {
        s.rect(x, y, w, h, Fill.Lin(x, y, x + w, y + h, intArrayOf(C.light(base, 0.2f), base, C.light(base, 0.08f)), floatArrayOf(0f, 0.55f, 1f)), radius)
        val n = Noise(seed); s.clip(x, y, w, h)
        for (i in 0 until 7) {
            var px = x + n.next() * w; var py = y + n.next() * h; val cmds = ArrayList<PathCmd>(); cmds.add(PathCmd.Move(px, py))
            for (k in 0 until 4) { val nx = px + n.range(-w * 0.4f, w * 0.4f); val ny = py + n.range(-h * 0.4f, h * 0.4f); cmds.add(PathCmd.Quad(px + n.range(-30f, 30f), py + n.range(-30f, 30f), nx, ny)); px = nx; py = ny }
            s.path(cmds, null, C.alpha(C.dark(base, 0.35f), 0.16f), n.range(0.6f, 2.0f))
        }
        s.unclip()
    }
    fun leather(s: Scene, x: Float, y: Float, w: Float, h: Float, base: Int, seed: Long, radius: Float = 0f) {
        s.rect(x, y, w, h, Fill.Lin(x, y, x + w, y + h, intArrayOf(C.light(base, 0.08f), C.dark(base, 0.12f)), null), radius)
        val n = Noise(seed); s.clip(x, y, w, h)
        for (i in 0 until 90) s.circle(x + n.next() * w, y + n.next() * h, n.range(0.7f, 1.6f), C.alpha(C.BLACK, 0.10f))
        s.unclip()
    }
    fun velvet(s: Scene, x: Float, y: Float, w: Float, h: Float, base: Int, radius: Float = 0f) {
        s.rect(x, y, w, h, Fill.Rad(x + w / 2, y + h / 2, hypot(w, h) * 0.6f, intArrayOf(C.light(base, 0.1f), base, C.dark(base, 0.4f)), floatArrayOf(0f, 0.5f, 1f)), radius)
    }
    fun metal(s: Scene, x: Float, y: Float, w: Float, h: Float, base: Int, radius: Float = 0f) {
        s.rect(x, y, w, h, Fill.Lin(x, y, x, y + h, intArrayOf(C.light(base, 0.45f), base, C.dark(base, 0.25f), C.light(base, 0.2f)), floatArrayOf(0f, 0.35f, 0.7f, 1f)), radius)
    }
}

// =============================================================== Piese 2.5D
object Piece {
    /** Disc / dame: cilindru văzut oblic. */
    fun checker(s: Scene, cx: Float, cy: Float, r: Float, base: Int, crown: Boolean = false, hi: Boolean = false) {
        val th = r * 0.34f
        s.softShadowOval(cx + r * 0.1f, cy + th + r * 0.12f, r * 0.95f, r * 0.5f, r * 0.2f, 0.35f)
        s.oval(cx, cy + th, r, r * 0.86f, Fill.Solid(C.dark(base, 0.45f)))
        s.rect(cx - r, cy, r * 2, th, Fill.Lin(cx - r, cy, cx + r, cy, intArrayOf(C.dark(base, 0.35f), C.light(base, 0.1f), C.dark(base, 0.45f)), floatArrayOf(0f, 0.4f, 1f)))
        s.oval(cx, cy, r, r * 0.86f, Fill.Rad(cx - r * 0.3f, cy - r * 0.3f, r * 1.3f, intArrayOf(C.light(base, 0.35f), base, C.dark(base, 0.3f)), floatArrayOf(0f, 0.5f, 1f)), C.alpha(C.dark(base, 0.5f), 0.9f), 1.2f)
        s.oval(cx, cy, r * 0.72f, r * 0.62f, null, C.alpha(C.dark(base, 0.4f), 0.5f), 1.2f)
        s.oval(cx, cy, r * 0.46f, r * 0.4f, null, C.alpha(C.light(base, 0.4f), 0.35f), 1f)
        if (crown) crownShape(s, cx, cy - r * 0.05f, r * 0.42f, C.hex(0xE8C45A))
        if (hi) s.oval(cx, cy, r * 1.08f, r * 0.94f, null, C.hex(0xFFD54F), 2.5f)
    }
    fun crownShape(s: Scene, cx: Float, cy: Float, k: Float, col: Int) {
        val p = floatArrayOf(cx - k, cy + k * 0.6f, cx - k, cy - k * 0.5f, cx - k * 0.5f, cy, cx, cy - k * 0.7f, cx + k * 0.5f, cy, cx + k, cy - k * 0.5f, cx + k, cy + k * 0.6f)
        s.poly(p, Fill.Lin(cx, cy - k, cx, cy + k, intArrayOf(C.light(col, 0.4f), C.dark(col, 0.15f))), C.alpha(C.dark(col, 0.5f), 0.9f), 1f)
    }
    /** Piatră de Go: sferă aplatizată cu reflexie. */
    fun goStone(s: Scene, cx: Float, cy: Float, r: Float, black: Boolean, alpha: Float = 1f) {
        s.softShadowOval(cx + r * 0.12f, cy + r * 0.18f, r * 0.95f, r * 0.9f, r * 0.22f, 0.45f * alpha)
        val cols = if (black) intArrayOf(C.hex(0x6B6B70), C.hex(0x1A1A1E), C.hex(0x050507)) else intArrayOf(C.hex(0xFFFFFF), C.hex(0xEAE6DA), C.hex(0xB9B2A0))
        s.circle(cx, cy, r, Fill.Rad(cx - r * 0.35f, cy - r * 0.35f, r * 1.45f, cols.map { C.alpha(it, alpha) }.toIntArray(), floatArrayOf(0f, 0.55f, 1f)))
        s.oval(cx - r * 0.3f, cy - r * 0.38f, r * 0.34f, r * 0.2f, Fill.Solid(C.alpha(C.WHITE, (if (black) 0.28f else 0.65f) * alpha)))
    }
    /** Bilă (biliard/bile colorate): sferă cu reflexie. */
    fun ball(s: Scene, cx: Float, cy: Float, r: Float, col: Int, stripe: Boolean = false, number: Int = -1, rot: Float = 0f) {
        s.softShadowOval(cx + r * 0.12f, cy + r * 0.2f, r * 0.95f, r * 0.9f, r * 0.2f, 0.5f)
        s.circle(cx, cy, r, Fill.Rad(cx - r * 0.35f, cy - r * 0.35f, r * 1.5f, intArrayOf(C.light(col, 0.55f), col, C.dark(col, 0.55f)), floatArrayOf(0f, 0.5f, 1f)))
        if (stripe) { s.clip(cx - r, cy - r * 0.45f, r * 2, r * 0.9f); s.circle(cx, cy, r, Fill.Rad(cx - r * 0.35f, cy - r * 0.35f, r * 1.5f, intArrayOf(C.hex(0xFFFFFF), C.hex(0xEEEEEE), C.hex(0xA8A8A8)), floatArrayOf(0f, 0.5f, 1f))); s.unclip()
            s.clip(cx - r, cy - r * 0.45f, r * 2, r * 0.9f); s.rect(cx - r, cy - r * 0.45f, r * 2, r * 0.9f, Fill.Lin(cx - r, cy, cx + r, cy, intArrayOf(C.alpha(col, 0f), C.alpha(col, 0f)))); s.unclip() }
        if (number > 0) { s.circle(cx, cy, r * 0.5f, C.hex(0xF8F8F8)); s.text(number.toString(), cx, cy + r * 0.2f, r * 0.62f, C.BLACK, 1, true) }
        s.oval(cx - r * 0.35f, cy - r * 0.4f, r * 0.3f, r * 0.18f, Fill.Solid(C.alpha(C.WHITE, 0.55f)))
    }
    // Piese de șah Staunton din primitive suprapuse. unit: dimensiunea unei căsuțe. (cx, by) = centrul bazei.
    fun chess(s: Scene, type: Int, white: Boolean, cx: Float, by: Float, u: Float) {
        val body = if (white) C.hex(0xF1E6CE) else C.hex(0x2B2522)
        val dark = C.dark(body, if (white) 0.32f else 0.45f); val lite = C.light(body, if (white) 0.3f else 0.3f)
        val f = Fill.Lin(cx - u * 0.4f, 0f, cx + u * 0.4f, 0f, intArrayOf(dark, lite, body, dark), floatArrayOf(0f, 0.3f, 0.6f, 1f))
        val ol = C.alpha(C.dark(body, 0.65f), 0.85f)
        s.softShadowOval(cx + u * 0.05f, by - u * 0.02f, u * 0.38f, u * 0.12f, u * 0.08f, 0.5f)
        fun base(w: Float) { s.rect(cx - u * w, by - u * 0.13f, u * w * 2, u * 0.13f, f, u * 0.05f, ol, 1f); s.rect(cx - u * (w - 0.07f), by - u * 0.2f, u * (w - 0.07f) * 2, u * 0.08f, f, u * 0.04f, ol, 1f) }
        fun trapezoid(yb: Float, yt: Float, wb: Float, wt: Float) { s.poly(floatArrayOf(cx - u * wb, by - u * yb, cx - u * wt, by - u * yt, cx + u * wt, by - u * yt, cx + u * wb, by - u * yb), f, ol, 1f) }
        fun ball(yc: Float, rr: Float) { s.circle(cx, by - u * yc, u * rr, Fill.Rad(cx - u * rr * 0.4f, by - u * yc - u * rr * 0.4f, u * rr * 1.7f, intArrayOf(lite, body, dark), floatArrayOf(0f, 0.5f, 1f)), ol, 1f) }
        fun collar(y: Float, w: Float) { s.rect(cx - u * w, by - u * (y + 0.05f), u * w * 2, u * 0.07f, f, u * 0.03f, ol, 1f) }
        when (type) {
            0 -> { base(0.3f); trapezoid(0.2f, 0.45f, 0.18f, 0.1f); collar(0.43f, 0.15f); ball(0.58f, 0.15f) }                       // pion
            1 -> { base(0.33f); trapezoid(0.2f, 0.62f, 0.23f, 0.17f); s.rect(cx - u * 0.27f, by - u * 0.78f, u * 0.54f, u * 0.17f, f, u * 0.02f, ol, 1f)
                for (i in -1..1) s.rect(cx + u * (i * 0.185f - 0.065f), by - u * 0.88f, u * 0.13f, u * 0.12f, f, 0f, ol, 1f) }                                    // turn
            2 -> { base(0.33f)
                val p = floatArrayOf(cx - u * 0.26f, by - u * 0.2f, cx - u * 0.2f, by - u * 0.5f, cx - u * 0.3f, by - u * 0.62f, cx - u * 0.28f, by - u * 0.82f, cx - u * 0.15f, by - u * 0.92f,
                    cx - u * 0.06f, by - u * 0.88f, cx + u * 0.18f, by - u * 0.93f, cx + u * 0.3f, by - u * 0.7f, cx + u * 0.34f, by - u * 0.42f, cx + u * 0.26f, by - u * 0.2f,
                    cx + u * 0.05f, by - u * 0.52f, cx - u * 0.02f, by - u * 0.6f, cx - u * 0.1f, by - u * 0.7f, cx - u * 0.24f, by - u * 0.66f, cx - u * 0.2f, by - u * 0.72f)
                s.poly(p, f, ol, 1f); s.circle(cx - u * 0.1f, by - u * 0.77f, u * 0.025f, if (white) C.BLACK else C.WHITE) }                                          // cal
            3 -> { base(0.3f); trapezoid(0.2f, 0.55f, 0.19f, 0.09f); collar(0.5f, 0.14f)
                s.oval(cx, by - u * 0.72f, u * 0.14f, u * 0.2f, f, ol, 1f); s.line(cx - u * 0.05f, by - u * 0.8f, cx + u * 0.06f, by - u * 0.88f, ol, 1.8f); s.circle(cx, by - u * 0.95f, u * 0.045f, f, ol, 1f) } // nebun
            4 -> { base(0.33f); trapezoid(0.2f, 0.62f, 0.22f, 0.11f); collar(0.58f, 0.18f)
                s.oval(cx, by - u * 0.76f, u * 0.17f, u * 0.2f, f, ol, 1f); for (i in -2..2) s.circle(cx + u * i * 0.07f, by - u * 0.98f - (if (i % 2 == 0) 0f else u * 0.03f), u * 0.04f, f, ol, 1f) }       // regină
            else -> { base(0.33f); trapezoid(0.2f, 0.66f, 0.22f, 0.12f); collar(0.62f, 0.19f)
                s.oval(cx, by - u * 0.78f, u * 0.17f, u * 0.17f, f, ol, 1f); s.rect(cx - u * 0.025f, by - u * 1.12f, u * 0.05f, u * 0.2f, f, 0f, ol, 1f); s.rect(cx - u * 0.09f, by - u * 1.05f, u * 0.18f, u * 0.05f, f, 0f, ol, 1f) }     // rege
        }
        s.oval(cx - u * 0.1f, by - u * 0.42f, u * 0.03f, u * 0.14f, Fill.Solid(C.alpha(C.WHITE, if (white) 0.55f else 0.16f)))
    }
    fun die(s: Scene, x: Float, y: Float, sz: Float, v: Int, body: Int = C.hex(0xFBF7EC), pip: Int = C.hex(0x23201C), rot: Float = 0f) {
        if (rot != 0f) s.push(x + sz / 2, y + sz / 2, rot)
        s.softShadowRect(x, y, sz, sz, sz * 0.18f, sz * 0.12f, 0.35f, sz * 0.06f)
        s.rect(x, y, sz, sz, Fill.Lin(x, y, x + sz, y + sz, intArrayOf(C.light(body, 0.4f), body, C.dark(body, 0.14f))), sz * 0.18f, C.alpha(C.dark(body, 0.5f), 0.6f), 1f)
        val g = sz * 0.26f; val cx = x + sz / 2; val cy = y + sz / 2
        val pos = when (v) { 1 -> listOf(0 to 0); 2 -> listOf(-1 to -1, 1 to 1); 3 -> listOf(-1 to -1, 0 to 0, 1 to 1); 4 -> listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1); 5 -> listOf(-1 to -1, 1 to -1, 0 to 0, -1 to 1, 1 to 1); else -> listOf(-1 to -1, 1 to -1, -1 to 0, 1 to 0, -1 to 1, 1 to 1) }
        for ((a, b) in pos) s.circle(cx + a * g, cy + b * g, sz * 0.085f, Fill.Rad(cx + a * g - sz * 0.02f, cy + b * g - sz * 0.02f, sz * 0.12f, intArrayOf(C.light(pip, 0.3f), pip)))
        if (rot != 0f) s.pop()
    }
    /** Jeton de poker. */
    fun chip(s: Scene, cx: Float, cy: Float, r: Float, col: Int) {
        s.oval(cx, cy + r * 0.16f, r, r * 0.5f, Fill.Solid(C.dark(col, 0.5f)))
        s.oval(cx, cy, r, r * 0.5f, Fill.Rad(cx - r * 0.3f, cy - r * 0.15f, r * 1.2f, intArrayOf(C.light(col, 0.25f), col, C.dark(col, 0.25f))), C.alpha(C.BLACK, 0.3f), 1f)
        for (i in 0 until 8) { val a = i * PI / 4; s.circle(cx + (cos(a) * r * 0.82).toFloat(), cy + (sin(a) * r * 0.41).toFloat(), r * 0.07f, C.alpha(C.WHITE, 0.85f)) }
        s.oval(cx, cy, r * 0.55f, r * 0.28f, null, C.alpha(C.WHITE, 0.7f), 1.2f)
    }
}

/** Fețe de cărți. */
object CardArt {
    val SUITCOL = intArrayOf(C.hex(0x1F2A2E), C.hex(0xC62828), C.hex(0xC62828), C.hex(0x1F2A2E))
    fun suitPath(suit: Int, cx: Float, cy: Float, sz: Float): List<PathCmd> = when (suit) { 0 -> P.club(cx, cy, sz); 1 -> P.diamond(cx, cy, sz); 2 -> P.heart(cx, cy, sz); else -> P.spade(cx, cy, sz) }
    fun face(s: Scene, x: Float, y: Float, w: Float, h: Float, card: Int, glow: Boolean = false, dim: Boolean = false) {
        val suit = Cards.suit(card); val rank = Cards.rank(card); val col = SUITCOL[suit]
        s.softShadowRect(x, y, w, h, w * 0.08f, w * 0.07f, 0.35f, w * 0.03f)
        s.rect(x, y, w, h, Fill.Lin(x, y, x + w, y + h, intArrayOf(C.hex(0xFFFFFF), C.hex(0xF6F1E4)), null), w * 0.08f, if (glow) C.hex(0xFFC83D) else C.alpha(C.BLACK, 0.35f), if (glow) 3f else 1f)
        val nm = Cards.RANK_NAMES[rank]; val fs = w * 0.26f
        s.text(nm, x + w * 0.14f, y + h * 0.17f, fs, col, 1, true)
        s.path(suitPath(suit, x + w * 0.14f, y + h * 0.30f, w * 0.085f), Fill.Solid(col))
        s.push(x + w / 2, y + h / 2, 180f)
        s.text(nm, x + w * 0.14f, y + h * 0.17f, fs, col, 1, true); s.path(suitPath(suit, x + w * 0.14f, y + h * 0.30f, w * 0.085f), Fill.Solid(col))
        s.pop()
        // centru
        if (rank in 10..12) {
            s.rect(x + w * 0.2f, y + h * 0.2f, w * 0.6f, h * 0.6f, null, w * 0.04f, C.alpha(col, 0.55f), 1.5f)
            s.rect(x + w * 0.24f, y + h * 0.24f, w * 0.52f, h * 0.52f, Fill.Lin(x, y, x + w, y + h, intArrayOf(C.alpha(col, 0.12f), C.alpha(col, 0.05f))), w * 0.03f)
            s.text(nm, x + w / 2, y + h * 0.58f, w * 0.52f, col, 1, true)
            s.path(suitPath(suit, x + w * 0.5f, y + h * 0.32f, w * 0.1f), Fill.Solid(col)); s.path(suitPath(suit, x + w * 0.5f, y + h * 0.72f, w * 0.1f), Fill.Solid(col))
        } else if (rank == 0) s.path(suitPath(suit, x + w / 2, y + h / 2, w * 0.28f), Fill.Solid(col))
        else pips(s, x, y, w, h, rank + 1, suit, col)
        if (dim) s.rect(x, y, w, h, C.alpha(C.BLACK, 0.35f), w * 0.08f)
    }
    private fun pips(s: Scene, x: Float, y: Float, w: Float, h: Float, n: Int, suit: Int, col: Int) {
        val ps = w * 0.1f; val cx0 = x + w * 0.34f; val cx1 = x + w * 0.66f; val cm = x + w * 0.5f
        val top = y + h * 0.22f; val bot = y + h * 0.78f; val mid = (top + bot) / 2
        val l = ArrayList<Pair<Float, Float>>()
        fun col2(yy: Float) { l.add(cx0 to yy); l.add(cx1 to yy) }
        when (n) {
            2 -> { l.add(cm to top); l.add(cm to bot) }
            3 -> { l.add(cm to top); l.add(cm to mid); l.add(cm to bot) }
            4 -> { col2(top); col2(bot) }
            5 -> { col2(top); col2(bot); l.add(cm to mid) }
            6 -> { col2(top); col2(mid); col2(bot) }
            7 -> { col2(top); col2(mid); col2(bot); l.add(cm to (top + mid) / 2) }
            8 -> { col2(top); col2(mid); col2(bot); l.add(cm to (top + mid) / 2); l.add(cm to (mid + bot) / 2) }
            9 -> { col2(top); col2(top + (bot - top) / 3); col2(top + 2 * (bot - top) / 3); col2(bot); l.add(cm to mid) }
            else -> { col2(top); col2(top + (bot - top) / 3); col2(top + 2 * (bot - top) / 3); col2(bot); l.add(cm to (top + top + (bot - top) / 3) / 2 + 0f); l.add(cm to (bot + bot - (bot - top) / 3) / 2) }
        }
        for ((px, py) in l) s.path(suitPath(suit, px, py, ps), Fill.Solid(col))
    }
    fun back(s: Scene, x: Float, y: Float, w: Float, h: Float, col: Int = C.hex(0x2E5E57)) {
        s.softShadowRect(x, y, w, h, w * 0.08f, w * 0.07f, 0.35f, w * 0.03f)
        s.rect(x, y, w, h, C.hex(0xFAF6EA), w * 0.08f, C.alpha(C.BLACK, 0.35f), 1f)
        val m = w * 0.07f
        s.rect(x + m, y + m, w - 2 * m, h - 2 * m, Fill.Lin(x, y, x + w, y + h, intArrayOf(C.light(col, 0.15f), C.dark(col, 0.2f))), w * 0.05f)
        s.clip(x + m, y + m, w - 2 * m, h - 2 * m)
        val step = w * 0.17f; var k = -h
        while (k < w + h) { s.line(x + k, y, x + k + h, y + h, C.alpha(C.WHITE, 0.2f), 1f, false); s.line(x + k + h, y, x + k, y + h, C.alpha(C.WHITE, 0.2f), 1f, false); k += step }
        s.unclip()
        s.circle(x + w / 2, y + h / 2, w * 0.17f, C.alpha(C.WHITE, 0.22f), C.alpha(C.WHITE, 0.5f), 1.5f)
        s.poly(P.star(x + w / 2, y + h / 2, w * 0.12f, 6, 0.5f), Fill.Solid(C.alpha(C.WHITE, 0.45f)))
    }
}
