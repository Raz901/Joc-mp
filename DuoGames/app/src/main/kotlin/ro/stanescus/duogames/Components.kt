package ro.stanescus.duogames

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill as DFill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.sqrt

// ====================================================================== Randare Scene -> Canvas Compose

private fun cl(c: Int) = Color(c)

/** Convertește o pensulă a scenei într-o pensulă Compose. */
private fun brushOf(f: ro.stanescus.duogames.Fill): Brush = when (f) {
    is ro.stanescus.duogames.Fill.Solid -> SolidColor(cl(f.c))
    is ro.stanescus.duogames.Fill.Lin -> {
        val cs = f.cols.map { cl(it) }
        val dx = f.x1 - f.x0; val dy = f.y1 - f.y0
        if (cs.size < 2 || sqrt(dx * dx + dy * dy) < 0.5f) SolidColor(cs.lastOrNull() ?: Color.Transparent)
        else if (f.stops != null && f.stops.size == cs.size) Brush.linearGradient(colorStops = Array(cs.size) { f.stops[it] to cs[it] }, start = Offset(f.x0, f.y0), end = Offset(f.x1, f.y1))
        else Brush.linearGradient(colors = cs, start = Offset(f.x0, f.y0), end = Offset(f.x1, f.y1))
    }
    is ro.stanescus.duogames.Fill.Rad -> {
        val cs = f.cols.map { cl(it) }
        if (cs.size < 2 || f.r < 0.5f) SolidColor(cs.lastOrNull() ?: Color.Transparent)
        else if (f.stops != null && f.stops.size == cs.size) Brush.radialGradient(colorStops = Array(cs.size) { f.stops[it] to cs[it] }, center = Offset(f.cx, f.cy), radius = f.r)
        else Brush.radialGradient(colors = cs, center = Offset(f.cx, f.cy), radius = f.r)
    }
}

private fun toPath(cmds: List<PathCmd>): Path {
    val p = Path()
    for (c in cmds) when (c) {
        is PathCmd.Move -> p.moveTo(c.x, c.y)
        is PathCmd.Line -> p.lineTo(c.x, c.y)
        is PathCmd.Cubic -> p.cubicTo(c.x1, c.y1, c.x2, c.y2, c.x, c.y)
        is PathCmd.Quad -> p.quadraticBezierTo(c.x1, c.y1, c.x, c.y)
        PathCmd.Close -> p.close()
    }
    return p
}

/** Desenează o scenă înregistrată (Kotlin pur) pe suprafața Compose. */
fun DrawScope.renderScene(ops: List<Op>, paint: android.graphics.Paint) {
    val cv = drawContext.canvas
    for (o in ops) when (o) {
        is Op.Rect -> {
            var x = o.x; var y = o.y; var w = o.w; var h = o.h
            if (w < 0) { x += w; w = -w }; if (h < 0) { y += h; h = -h }
            if (w > 0f && h > 0f) {
                val tl = Offset(x, y); val sz = Size(w, h)
                if (o.fill != null) { val b = brushOf(o.fill); if (o.r > 0f) drawRoundRect(b, tl, sz, CornerRadius(o.r, o.r)) else drawRect(b, tl, sz) }
                if (o.stroke != 0 && o.sw > 0f) { val c = cl(o.stroke); if (o.r > 0f) drawRoundRect(c, tl, sz, CornerRadius(o.r, o.r), style = Stroke(o.sw)) else drawRect(c, tl, sz, style = Stroke(o.sw)) }
            }
        }
        is Op.Oval -> {
            if (o.rx > 0f && o.ry > 0f) {
                val tl = Offset(o.cx - o.rx, o.cy - o.ry); val sz = Size(o.rx * 2, o.ry * 2)
                if (o.fill != null) drawOval(brushOf(o.fill), tl, sz)
                if (o.stroke != 0 && o.sw > 0f) drawOval(cl(o.stroke), tl, sz, style = Stroke(o.sw))
            }
        }
        is Op.Line -> drawLine(cl(o.c), Offset(o.x1, o.y1), Offset(o.x2, o.y2), strokeWidth = max(0.5f, o.w), cap = if (o.round) StrokeCap.Round else StrokeCap.Butt)
        is Op.Path -> {
            val p = toPath(o.cmds)
            if (o.fill != null) drawPath(p, brushOf(o.fill), style = DFill)
            if (o.stroke != 0 && o.sw > 0f) drawPath(p, cl(o.stroke), style = Stroke(width = o.sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        is Op.Text -> {
            paint.textSize = max(1f, o.size); paint.color = o.c
            paint.isFakeBoldText = o.bold
            paint.textAlign = when (o.align) { 0 -> android.graphics.Paint.Align.LEFT; 2 -> android.graphics.Paint.Align.RIGHT; else -> android.graphics.Paint.Align.CENTER }
            cv.nativeCanvas.drawText(o.s, o.x, o.y, paint)
        }
        is Op.Push -> { cv.save(); cv.translate(o.tx, o.ty); if (o.rot != 0f) cv.rotate(o.rot); if (o.sc != 1f) cv.scale(o.sc, o.sc); cv.translate(-o.tx, -o.ty) }
        Op.Pop -> cv.restore()
        is Op.Clip -> { cv.save(); cv.clipRect(o.x, o.y, o.x + o.w, o.y + o.h) }
        Op.Unclip -> cv.restore()
        is Op.Img -> { val b = Art.get(o.name); if (b != null) { paint.isFilterBitmap = true; paint.alpha = (o.a * 255).toInt().coerceIn(0, 255); cv.nativeCanvas.drawBitmap(b, null, android.graphics.RectF(o.x, o.y, o.x + o.w, o.y + o.h), paint); paint.alpha = 255 } }
    }
}

// ====================================================================== Pictograme desenate (fără pachete de iconițe)

enum class Glyph { BACK, UNDO, REDO, INFO, PAUSE, PLAY, RESTART, SETTINGS, STAR, STAR_OUT, SEARCH, CLOSE, STATS, HOME, DICE, TRASH }

fun DrawScope.drawGlyph(g: Glyph, c: Color) {
    val s = size.minDimension
    val st = Stroke(width = s * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun pt(x: Float, y: Float) = Offset(x * s, y * s)
    when (g) {
        Glyph.BACK -> { val p = Path(); p.moveTo(0.62f * s, 0.18f * s); p.lineTo(0.3f * s, 0.5f * s); p.lineTo(0.62f * s, 0.82f * s); drawPath(p, c, style = st) }
        Glyph.UNDO -> {
            drawArc(c, 200f, 230f, false, pt(0.18f, 0.3f), Size(0.64f * s, 0.5f * s), style = st)
            val p = Path(); p.moveTo(0.12f * s, 0.22f * s); p.lineTo(0.17f * s, 0.46f * s); p.lineTo(0.38f * s, 0.36f * s); drawPath(p, c, style = st)
        }
        Glyph.REDO -> scale(-1f, 1f, pivot = center) { drawGlyph(Glyph.UNDO, c) }
        Glyph.INFO -> { drawCircle(c, 0.4f * s, center, style = st); drawLine(c, pt(0.5f, 0.44f), pt(0.5f, 0.7f), strokeWidth = s * 0.09f, cap = StrokeCap.Round); drawCircle(c, 0.05f * s, pt(0.5f, 0.3f)) }
        Glyph.PAUSE -> { drawRoundRect(c, pt(0.27f, 0.2f), Size(0.15f * s, 0.6f * s), CornerRadius(0.05f * s)); drawRoundRect(c, pt(0.58f, 0.2f), Size(0.15f * s, 0.6f * s), CornerRadius(0.05f * s)) }
        Glyph.PLAY -> { val p = Path(); p.moveTo(0.32f * s, 0.2f * s); p.lineTo(0.8f * s, 0.5f * s); p.lineTo(0.32f * s, 0.8f * s); p.close(); drawPath(p, c, style = DFill) }
        Glyph.RESTART -> {
            drawArc(c, -60f, 300f, false, pt(0.2f, 0.2f), Size(0.6f * s, 0.6f * s), style = st)
            val p = Path(); p.moveTo(0.62f * s, 0.12f * s); p.lineTo(0.72f * s, 0.3f * s); p.lineTo(0.5f * s, 0.34f * s); drawPath(p, c, style = st)
        }
        Glyph.SETTINGS -> {
            for (i in 0..2) { val y = (0.25f + i * 0.25f) * s; drawLine(c, Offset(0.15f * s, y), Offset(0.85f * s, y), strokeWidth = s * 0.07f, cap = StrokeCap.Round); drawCircle(c, 0.075f * s, Offset((0.3f + 0.2f * ((i * 2) % 3)) * s, y)) }
        }
        Glyph.STAR, Glyph.STAR_OUT -> {
            val pts = P.star(0.5f * s, 0.54f * s, 0.42f * s); val p = Path(); p.moveTo(pts[0], pts[1]); var i = 2; while (i < pts.size) { p.lineTo(pts[i], pts[i + 1]); i += 2 }; p.close()
            if (g == Glyph.STAR) drawPath(p, c, style = DFill) else drawPath(p, c, style = Stroke(width = s * 0.07f, join = StrokeJoin.Round))
        }
        Glyph.SEARCH -> { drawCircle(c, 0.26f * s, pt(0.43f, 0.43f), style = st); drawLine(c, pt(0.63f, 0.63f), pt(0.85f, 0.85f), strokeWidth = s * 0.09f, cap = StrokeCap.Round) }
        Glyph.CLOSE -> { drawLine(c, pt(0.25f, 0.25f), pt(0.75f, 0.75f), strokeWidth = s * 0.09f, cap = StrokeCap.Round); drawLine(c, pt(0.75f, 0.25f), pt(0.25f, 0.75f), strokeWidth = s * 0.09f, cap = StrokeCap.Round) }
        Glyph.STATS -> { for (i in 0..2) { val h = (0.3f + 0.2f * i) * s; drawRoundRect(c, Offset((0.2f + i * 0.24f) * s, 0.82f * s - h), Size(0.15f * s, h), CornerRadius(0.04f * s)) } }
        Glyph.HOME -> { val p = Path(); p.moveTo(0.15f * s, 0.48f * s); p.lineTo(0.5f * s, 0.18f * s); p.lineTo(0.85f * s, 0.48f * s); p.moveTo(0.25f * s, 0.42f * s); p.lineTo(0.25f * s, 0.8f * s); p.lineTo(0.75f * s, 0.8f * s); p.lineTo(0.75f * s, 0.42f * s); drawPath(p, c, style = st) }
        Glyph.DICE -> { drawRoundRect(c, pt(0.15f, 0.15f), Size(0.7f * s, 0.7f * s), CornerRadius(0.15f * s), style = st); for (q in listOf(0.33f to 0.33f, 0.67f to 0.67f, 0.5f to 0.5f)) drawCircle(c, 0.055f * s, pt(q.first, q.second)) }
        Glyph.TRASH -> { drawLine(c, pt(0.2f, 0.28f), pt(0.8f, 0.28f), strokeWidth = s * 0.08f, cap = StrokeCap.Round); val p = Path(); p.moveTo(0.28f * s, 0.34f * s); p.lineTo(0.33f * s, 0.84f * s); p.lineTo(0.67f * s, 0.84f * s); p.lineTo(0.72f * s, 0.34f * s); drawPath(p, c, style = st); drawLine(c, pt(0.4f, 0.2f), pt(0.6f, 0.2f), strokeWidth = s * 0.08f, cap = StrokeCap.Round) }
    }
}

@Composable
fun GlyphIcon(g: Glyph, tint: Color, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawGlyph(g, tint) }
}

@Composable
fun IconBtn(g: Glyph, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, tint: Color = MaterialTheme.colorScheme.onSurface, size: Dp = 44.dp) {
    Box(modifier.size(size).clip(CircleShape).clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        GlyphIcon(g, if (enabled) tint else tint.copy(alpha = 0.28f), size * 0.55f)
    }
}

// ====================================================================== Elemente de interfață

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    val bg = if (selected) cs.primary else cs.surfaceVariant
    val fg = if (selected) cs.onPrimary else cs.onSurfaceVariant
    Box(
        modifier.clip(RoundedCornerShape(50)).background(if (enabled) bg else bg.copy(alpha = 0.4f)).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = if (enabled) fg else fg.copy(alpha = 0.5f), fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1) }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(top = 8.dp, bottom = 2.dp), color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
fun GamePreview(e: Entry, modifier: Modifier = Modifier) {
    val st = remember(e.id) { androidx.compose.runtime.mutableStateOf<List<Op>?>(Preview.cache[e.id]).also { s -> if (s.value == null) Thread { s.value = Preview.ops(e) }.also { it.isDaemon = true }.start() } }
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true } }
    val ops = st.value
    Canvas(modifier) {
        if (ops != null && ops.isNotEmpty()) {
            val k = size.width / Preview.S; val cv = drawContext.canvas
            cv.save(); cv.scale(k, k); renderScene(ops, paint); cv.restore()
        }
    }
}

/** Plăcuță mică: imaginea jocului (scena reală, după câteva mutări), numele dedesubt și steluța pentru favorite. */
@Composable
fun GameCard(e: Entry, fav: Boolean, onClick: () -> Unit, onFav: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val tone = Cx.category(e.cat)
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(tone.copy(alpha = 0.16f)).clickable(onClick = onClick).padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(tone.copy(alpha = 0.3f))) {
            GamePreview(e, Modifier.fillMaxSize())
            IconBtn(if (fav) Glyph.STAR else Glyph.STAR_OUT, onFav, Modifier.align(Alignment.TopEnd), tint = if (fav) Cx.Gold else Color.White.copy(alpha = 0.85f), size = 30.dp)
        }
        Text(e.name, Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp).height(30.dp), color = cs.onSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
fun ResumeCard(e: Entry, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier.clip(RoundedCornerShape(22.dp)).background(cs.primaryContainer).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(cs.surface.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) { Text(e.icon, fontSize = 22.sp, maxLines = 1) }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(e.name, color = cs.onPrimaryContainer, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(subtitle, color = cs.onPrimaryContainer.copy(alpha = 0.75f), fontSize = 12.sp, maxLines = 1)
        }
        Spacer(Modifier.width(10.dp))
        GlyphIcon(Glyph.PLAY, cs.onPrimaryContainer, 22.dp)
    }
}

@Composable
fun Card2(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface).padding(16.dp)) { content() }
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(top = 10.dp, bottom = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.Medium)
}

@Composable
fun Scrim(onTap: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(enabled = true, indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { onTap?.invoke() }, contentAlignment = Alignment.Center) { content() }
}

@Composable
fun BigButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(26.dp)).background(if (primary) cs.primary else cs.surfaceVariant).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(text, color = if (primary) cs.onPrimary else cs.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
}
