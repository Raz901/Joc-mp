package ro.stanescus.duogames

import kotlin.random.Random

/** Blocare comună: motorul AI folosește stare statică, deci rulează câte un calcul odată. */
object AiLock

/**
 * Sesiune de joc pe rând: ține jocul, istoricul pentru undo/redo, gândirea AI (fir separat),
 * pasul automat și rezultatul. Kotlin pur, testabil în afara Android.
 */
class Session(val entry: Entry, val variant: String, val seed: Long, val mode: Int, var level: Int, val n0: String, val n1: String, var rotateFace: Boolean = true, val net: NetLink? = null) {
    val ctx = Ctx()
    /** Față în față: întregul joc se rotește la 180° spre jucătorul la rând (butoanele rămân simetrice). */
    val faceRot get() = mode == 1 && rotateFace
    /** Schimbă rotirea în timpul jocului. */
    fun setRotate(v: Boolean) { rotateFace = v; ctx.mode = if (faceRot || net != null) 0 else mode; if (!faceRot) angle = 0f else if (game.winner == ONGOING) angle = targetAngle; version++; refreshCtx(); onChanged?.invoke() }
    var angle = 0f
    val targetAngle get() = if (!faceRot) 0f else if (game.winner != ONGOING) angle else if (game.turn == 1) 180f else 0f
    val rotating get() = Math.abs(angle - targetAngle) > 0.5f
    var game: TurnGame = entry.newTurn(variant, seed)
    val view: GameView
    val moves = ArrayList<Int>()
    private val movers = ArrayList<Int>()
    private val undoStack = ArrayList<TurnGame>()
    private val redoMoves = ArrayList<Int>()
    private val redoMovers = ArrayList<Int>()
    var paused = false
    var finished = false
    var elapsed = 0f
    var thinking = false
    var minThink = 0.45f
    var onMove: ((mover: Int, move: Int) -> Unit)? = null
    var onFinished: ((Session) -> Unit)? = null
    var onChanged: (() -> Unit)? = null
    private var version = 0
    private var shownVersion = -1
    private var shownCan = false
    private var gen = 0
    @Volatile private var aiResult = -1
    @Volatile private var aiGen = -1
    private var aiWait = 0f
    private var aiStartedGen = -1
    private var passWait = 0f
    private var lastTurn = -1
    var cachedLegal = IntArray(0)

    init {
        ctx.mode = if (faceRot || net != null) 0 else mode; ctx.names = arrayOf(n0, n1); ctx.game = game
        ctx.seat = net?.seat ?: 0
        ctx.submit = { m -> if (net == null) applyMove(m) else if (game.turn == net.seat) { applyMove(m); net.send(m) } }
        view = entry.view!!(ctx)
        coverReset()
        refreshCtx()
    }

    val winner get() = game.winner
    val aiTurn get() = mode == 0 && game.turn == 1 && game.winner == ONGOING
    val hasCover get() = mode == 2 && game.hidden && game.winner == ONGOING && !ctx.coverHidden
    /** Rețea: pot muta doar la rândul meu și cât timp conexiunea trăiește. */
    private val netOk get() = net == null || (game.turn == net.seat && net.alive)
    val netLost get() = net != null && !net.alive && game.winner == ONGOING
    val canUndo get() = net == null && (undoStack.isNotEmpty() && !hasCover || (undoStack.isNotEmpty() && mode != 2))
    val canRedo get() = net == null && redoMoves.isNotEmpty()

    private fun coverReset() { ctx.coverHidden = false; lastTurn = game.turn }

    private fun refreshCtx() {
        ctx.game = game
        ctx.canMove = !paused && !finished && game.winner == ONGOING && !aiTurn && !view.busy && !hasCover && !rotating && netOk
        ctx.refresh(); cachedLegal = if (ctx.canMove) ctx.legal else game.legal()
        shownVersion = version; shownCan = ctx.canMove
    }

    fun applyMove(m: Int) {
        val mover = game.turn
        undoStack.add(game.snapshot()); game.play(m); moves.add(m); movers.add(mover)
        redoMoves.clear(); redoMovers.clear()
        ctx.lastMove = m; version++; passWait = 0f; aiResult = -1; aiWait = 0f
        if (game.turn != lastTurn) { lastTurn = game.turn; if (mode == 2 && game.hidden) ctx.coverHidden = false }
        onMove?.invoke(mover, m); onChanged?.invoke()
        refreshCtx()
    }

    private fun humanSide(p: Int) = mode != 0 || p == 0

    fun undo(): Boolean {
        if (undoStack.isEmpty()) return false
        gen++; thinking = false; aiResult = -1; finished = false
        var popped = false
        while (undoStack.isNotEmpty()) {
            val g = undoStack.removeAt(undoStack.size - 1); val mv = moves.removeAt(moves.size - 1); val who = movers.removeAt(movers.size - 1)
            redoMoves.add(mv); redoMovers.add(who); game = g; popped = true
            if (humanSide(who)) break
        }
        afterRewind(); return popped
    }

    fun redo(): Boolean {
        if (redoMoves.isEmpty()) return false
        gen++; thinking = false; aiResult = -1
        var first = true
        while (redoMoves.isNotEmpty()) {
            val who = redoMovers[redoMovers.size - 1]
            if (!first && humanSide(who)) break
            val mv = redoMoves.removeAt(redoMoves.size - 1); redoMovers.removeAt(redoMovers.size - 1)
            val keepR = ArrayList(redoMoves); val keepP = ArrayList(redoMovers)
            applyMove(mv); redoMoves.addAll(keepR); redoMovers.addAll(keepP)
            first = false
        }
        return true
    }

    private fun afterRewind() {
        view.reset(); ctx.lastMove = if (moves.isEmpty()) -1 else moves.last()
        lastTurn = game.turn; if (mode == 2 && game.hidden) ctx.coverHidden = false
        version++; refreshCtx(); onChanged?.invoke()
    }

    fun restart(newSeed: Long = seed): Session = Session(entry, variant, newSeed, mode, level, n0, n1, rotateFace, null)

    /** Reia mutările dintr-o salvare; se oprește la prima mutare invalidă. */
    fun replay(ms: IntArray) {
        val savedMove = onMove; val savedChange = onChanged; onMove = null; onChanged = null
        for (m in ms) { if (game.winner != ONGOING) break; if (!game.legal().contains(m)) break; applyMove(m) }
        onMove = savedMove; onChanged = savedChange
        view.reset(); ctx.tms = 0f; ctx.lastMove = if (moves.isEmpty()) -1 else moves.last()
        if (game.winner != ONGOING) finished = true
        angle = targetAngle; coverReset(); refreshCtx()
    }

    fun toSave(now: Long) = SaveGame(entry.id, variant, seed, mode, level, n0, n1, moves.toIntArray(), now)

    /** Un cadru: avansează timpul, rulează AI-ul, pasul automat și rezultatul. */
    fun update(dt: Float) {
        if (paused) { refreshIfNeeded(); return }
        ctx.tms += dt
        if (view.busy) { refreshIfNeeded(); return }
        net?.let { n -> val m = if (game.winner == ONGOING) n.poll() else null; if (m != null && game.turn != n.seat && (game.legal().contains(m) || game.moves().contains(m))) applyMove(m) }
        if (faceRot && game.winner == ONGOING) { val t = targetAngle; val st = 600f * dt; angle = if (Math.abs(t - angle) <= st) t else angle + (if (t > angle) st else -st) }
        if (game.winner != ONGOING) {
            if (!finished) { finished = true; refreshCtx(); onFinished?.invoke(this); onChanged?.invoke() }
            return
        }
        elapsed += dt
        if (!hasCover) {
            if (cachedLegal.size == 1 && cachedLegal[0] == PASS) {
                passWait += dt
                if (passWait > 0.8f) { passWait = 0f; applyMove(PASS) }
                refreshIfNeeded(); return
            }
            if (aiTurn) runAi(dt)
        }
        refreshIfNeeded()
    }

    private fun refreshIfNeeded() {
        val can = !paused && !finished && game.winner == ONGOING && !aiTurn && !view.busy && !hasCover && !rotating && netOk
        if (shownVersion != version || shownCan != can) refreshCtx()
    }

    private fun runAi(dt: Float) {
        if (aiStartedGen != gen || !thinking) {
            thinking = true; aiStartedGen = gen; aiWait = 0f; aiResult = -1
            val snapshot = game.copy(); val myGen = gen; val lv = level; val rnd = Random(seed xor (moves.size * 7919L))
            Thread {
                val m = try { synchronized(AiLock) { Ai.choose(snapshot, lv, rnd) } } catch (e: Throwable) { val l = snapshot.moves(); if (l.isEmpty()) -1 else l[rnd.nextInt(l.size)] }
                if (myGen == gen) { aiGen = myGen; aiResult = m }
            }.also { it.isDaemon = true }.start()
        }
        aiWait += dt
        if (aiWait >= minThink && aiResult != -1 && aiGen == gen) { val m = aiResult; aiResult = -1; thinking = false; if (game.legal().contains(m) || game.moves().contains(m)) applyMove(m) else { val l = game.moves(); if (l.isNotEmpty()) applyMove(l[0]) } }
    }

    /** Rezultat din perspectiva jucătorului 1: 0 = a câștigat jucătorul 1, 1 = jucătorul 2/calculatorul, -1 = remiză. */
    val result get() = game.winner

    fun dispose() { gen++; paused = true; net?.close() }
}

/** Sesiune pentru jocurile în timp real (pas fix de simulare). */
class RtSession(val entry: Entry, val mode: Int, val level: Int, val n0: String, val n1: String) {
    val ctx = Ctx()
    val game: RtGame = entry.rt!!()
    val view: RtView
    var paused = false
    var finished = false
    var elapsed = 0f
    var countdown = 2.4f
    var onFinished: ((RtSession) -> Unit)? = null
    private val rnd = Random(System.nanoTime())
    private var acc = 0.0
    val step = 1.0 / 120
    init { ctx.mode = mode; ctx.names = arrayOf(n0, n1); view = entry.rtView!!(game, ctx) }
    val winner get() = game.winner
    fun update(dt: Float) {
        if (paused || finished) return
        ctx.tms += dt
        if (countdown > 0f) { countdown -= dt; return }
        if (game.winner != ONGOING) { finished = true; onFinished?.invoke(this); return }
        elapsed += dt
        acc += dt.toDouble().coerceAtMost(0.1)
        var n = 0
        while (acc >= step && n < 20) { game.step(step); if (mode == 0) game.ai(1, level, rnd, step); acc -= step; n++; if (game.winner != ONGOING) break }
        if (n == 20) acc = 0.0
    }
}
