package ro.stanescus.duogames

import kotlin.math.*

/** Corp circular 2D. [fixed] = fix (bumper). [tag] liber pentru reguli. */
class Body(val id: Int, var x: Double, var y: Double, val r: Double, val m: Double, var fixed: Boolean = false) {
    var vx = 0.0; var vy = 0.0
    var on = true
    var tag = 0
    var ang = 0.0; var spin = 0.0          // doar vizual (rotire de rulare)
    fun speed() = hypot(vx, vy)
    fun copyTo(o: Body) { o.x = x; o.y = y; o.vx = vx; o.vy = vy; o.on = on; o.tag = tag; o.fixed = fixed; o.ang = ang; o.spin = spin }
}
class Seg(val x1: Double, val y1: Double, val x2: Double, val y2: Double, val rest: Double = 0.8)

/** Lume fizică deterministă, pași fixi. Folosită de biliard, golf, curling, bowling, fotbal, air hockey. */
class World {
    val bodies = ArrayList<Body>()
    val walls = ArrayList<Seg>()
    var decel = 20.0
    var drag = 0.0
    var bodyRest = 0.95
    var stopSpeed = 0.35
    var frictionAt: ((Double, Double) -> Double)? = null
    var onBody: ((Body, Body) -> Unit)? = null
    var onWall: ((Body, Seg) -> Unit)? = null
    var contacts = 0
    /** Apelat după fiecare pas de simulare (folosit de interfață pentru a înregistra animația). */
    var frameHook: (() -> Unit)? = null
    fun add(b: Body): Body { bodies.add(b); return b }
    fun moving(): Boolean { for (b in bodies) if (b.on && !b.fixed && b.speed() > stopSpeed) return true; return false }

    fun step(dt: Double) {
        var vmax = 0.0; var rmin = 1e9
        for (b in bodies) if (b.on && !b.fixed) { val s = b.speed(); if (s > vmax) vmax = s; if (b.r < rmin) rmin = b.r }
        if (rmin > 1e8) return
        val n = max(1, ceil(vmax * dt / (rmin * 0.35)).toInt()); val h = dt / n
        repeat(n) { sub(h) }
        frameHook?.invoke()
    }
    private fun sub(h: Double) {
        for (b in bodies) {
            if (!b.on || b.fixed) continue
            b.x += b.vx * h; b.y += b.vy * h
            val s = b.speed()
            if (s > 0.0) {
                val mul = frictionAt?.invoke(b.x, b.y) ?: 1.0
                var ns = s - decel * mul * h
                if (drag > 0) ns *= (1.0 - drag * h)
                if (ns < stopSpeed * 0.5) { b.vx = 0.0; b.vy = 0.0 } else { val k = ns / s; b.vx *= k; b.vy *= k }
                b.ang += b.speed() * h / b.r
            }
        }
        val n = bodies.size
        for (i in 0 until n) { val a = bodies[i]; if (!a.on) continue
            for (j in i + 1 until n) { val c = bodies[j]; if (!c.on) continue
                if (a.fixed && c.fixed) continue
                val dx = c.x - a.x; val dy = c.y - a.y; val rr = a.r + c.r
                if (abs(dx) > rr || abs(dy) > rr) continue
                val d2 = dx * dx + dy * dy
                if (d2 >= rr * rr) continue
                val d = sqrt(d2).coerceAtLeast(1e-9); val nx = dx / d; val ny = dy / d
                val ia = if (a.fixed) 0.0 else 1.0 / a.m; val ic = if (c.fixed) 0.0 else 1.0 / c.m
                val pen = rr - d; val tot = ia + ic
                a.x -= nx * pen * ia / tot; a.y -= ny * pen * ia / tot; c.x += nx * pen * ic / tot; c.y += ny * pen * ic / tot
                val vn = (a.vx - c.vx) * nx + (a.vy - c.vy) * ny
                if (vn > 0) {
                    val imp = (1 + bodyRest) * vn / tot
                    a.vx -= imp * ia * nx; a.vy -= imp * ia * ny; c.vx += imp * ic * nx; c.vy += imp * ic * ny
                    contacts++; onBody?.invoke(a, c)
                }
            }
        }
        for (b in bodies) { if (!b.on || b.fixed) continue
            for (w in walls) {
                val ex = w.x2 - w.x1; val ey = w.y2 - w.y1; val l2 = ex * ex + ey * ey
                var t = if (l2 > 0) ((b.x - w.x1) * ex + (b.y - w.y1) * ey) / l2 else 0.0; t = t.coerceIn(0.0, 1.0)
                val cx = w.x1 + ex * t; val cy = w.y1 + ey * t
                val dx = b.x - cx; val dy = b.y - cy; val d2 = dx * dx + dy * dy
                if (d2 >= b.r * b.r) continue
                var d = sqrt(d2); var nx: Double; var ny: Double
                if (d < 1e-9) { val l = sqrt(l2).coerceAtLeast(1e-9); nx = -ey / l; ny = ex / l; d = 0.0 } else { nx = dx / d; ny = dy / d }
                b.x += nx * (b.r - d); b.y += ny * (b.r - d)
                val vn = b.vx * nx + b.vy * ny
                if (vn < 0) { b.vx -= (1 + w.rest) * vn * nx; b.vy -= (1 + w.rest) * vn * ny; onWall?.invoke(b, w) }
            }
        }
    }
    /** Rulează până se oprește totul (sau max pași). Întoarce numărul de pași. */
    fun settle(dt: Double, maxSteps: Int, each: (() -> Unit)? = null): Int {
        var k = 0
        while (k < maxSteps && moving()) { step(dt); each?.invoke(); k++ }
        return k
    }
    fun copyFrom(o: World) {
        for (i in bodies.indices) o.bodies[i].copyTo(bodies[i])
    }
}

fun rectWalls(x0: Double, y0: Double, x1: Double, y1: Double, rest: Double = 0.8): List<Seg> =
    listOf(Seg(x0, y0, x1, y0, rest), Seg(x1, y0, x1, y1, rest), Seg(x1, y1, x0, y1, rest), Seg(x0, y1, x0, y0, rest))
