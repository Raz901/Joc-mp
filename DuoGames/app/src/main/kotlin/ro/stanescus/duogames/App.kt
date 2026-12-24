package ro.stanescus.duogames

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

const val APP_VERSION = "1.0.0"

enum class Screen { MENU, PLAY, STATS, SETTINGS, ONLINE }

/** Starea aplicației. Obiectul supraviețuiește recreării activității (rotire/pliere) prin [AppHolder]. */
class AppState(val store: Storage, val sfx: Sfx) {
    var settings by mutableStateOf(store.settings())
    var screen by mutableStateOf(Screen.MENU)
    var session by mutableStateOf<Session?>(null)
    var rt by mutableStateOf<RtSession?>(null)
    var favs by mutableStateOf(store.favorites())
    var recent by mutableStateOf(store.recent())
    var saves by mutableStateOf(store.saves())
    var setup by mutableStateOf<Entry?>(null)
    var statsRev by mutableIntStateOf(0)
    /** Crește la orice schimbare a sesiunii (câmpurile sesiunii nu sunt state Compose). */
    val rev = mutableIntStateOf(0)
    var haptic: (Int) -> Unit = {}
    var lastMode = 0
    var pauseUi by mutableStateOf(false)

    /** Bluetooth: controlorul Android (setat din MainActivity). */
    var bt: BtController? = null

    // ---- online (internet): prezență, invitații
    var hub: HubClient? = null
    val hubRev = mutableIntStateOf(0)
    var onlineOn by mutableStateOf(store.onlineOn())
    var onlineName by mutableStateOf(store.onlineName().ifBlank { settings.name0 })
    var onlineGame by mutableStateOf<String?>(null)   // jocul ales din fereastra de pornire (invitații merg cu el)
    var onlineVariant = ""
    private val mainH = android.os.Handler(android.os.Looper.getMainLooper())
    fun setOnline(on: Boolean) {
        onlineOn = on; store.setOnlineOn(on)
        if (on) {
            val h = hub ?: HubClient(HUB_URL, store.onlineId(), onlineName).also { hub = it }
            h.name = onlineName
            h.onChange = { hubRev.intValue = hubRev.intValue + 1 }
            h.onStart = { hs, link ->
                mainH.post {
                    val me = hs.me; val op = hs.opp
                    startNet(NetStart(hs.game, hs.variant, hs.seed, if (hs.seat == 0) me else op, if (hs.seat == 0) op else me, hs.seat), link)
                }
            }
            h.start()
        } else { hub?.stop() }
        hubRev.intValue = hubRev.intValue + 1
    }
    fun renameOnline(n: String) { onlineName = n; store.setOnlineName(n); hub?.rename(n) }
    fun attachBt(c: BtController) { bt = c; c.onReady = { si, link -> startNet(si, link) } }

    /** Partidă în rețea: jocul, varianta și seed-ul vin de la gazdă; ambii simulează la fel, se schimbă doar mutările. */
    fun startNet(si: NetStart, link: NetLink) {
        val e = Registry.find(si.id) ?: return
        closeSession(); recent = store.pushRecent(e.id)
        val s = Session(e, si.variant, si.seed, 3, 0, si.n0, si.n1, false, link); s.minThink = 0f
        wire(s); session = s; rt = null; setup = null; screen = Screen.PLAY; pauseUi = false; bump()
    }

    fun bump() { rev.intValue = rev.intValue + 1 }

    fun applySettings() { store.saveSettings(settings); sfx.enabled = settings.sound }
    fun updateSettings(block: Settings.() -> Unit) {
        val s = Settings(settings.theme, settings.sound, settings.haptics, settings.level, settings.name0, settings.name1, settings.aiDelay, settings.rotateFace, settings.rot)
        s.block(); settings = s; applySettings()
    }

    /** Rotirea 180° față în față pentru un joc: alegerea per joc, altfel implicit (jocuri fără tablă). */
    fun rotFor(e: Entry): Boolean = settings.rotFor(e.id) ?: (settings.rotateFace && e.rotates)

    fun toggleFav(id: String) { val n = if (favs.contains(id)) favs - id else favs + id; favs = n; store.setFavorites(n) }
    fun refreshSaves() { saves = store.saves() }

    private fun randomSeed(): Long = (System.nanoTime() xor (System.currentTimeMillis() * 31L)) and 0x7FFFFFFFFFFFL

    fun start(e: Entry, variant: String, mode: Int, level: Int, n0: String, n1: String) {
        closeSession()
        recent = store.pushRecent(e.id); lastMode = mode
        if (e.realtime) {
            val r = RtSession(e, mode, level, n0, n1); r.ctx.dark = false
            r.onFinished = { rs -> onRtFinished(rs) }
            rt = r; session = null
        } else {
            val s = Session(e, variant, randomSeed(), mode, level, n0, n1, rotFor(e)); s.minThink = if (settings.aiDelay) 0.45f else 0f
            wire(s); session = s; rt = null; store.deleteSave(e.id)
        }
        screen = Screen.PLAY; pauseUi = false; bump()
    }

    fun resume(sg: SaveGame) {
        val e = Registry.find(sg.id) ?: return
        closeSession()
        val s = Session(e, sg.variant, sg.seed, sg.mode, sg.level, sg.n0, sg.n1, rotFor(e)); s.minThink = if (settings.aiDelay) 0.45f else 0f
        s.replay(sg.moves); wire(s)
        recent = store.pushRecent(e.id); session = s; rt = null; screen = Screen.PLAY; pauseUi = false; bump()
    }

    /** Aceeași configurație, partidă nouă. */
    fun restartCurrent() {
        val s = session; val r = rt
        if (s != null && s.net != null) return
        if (s != null) start(s.entry, s.variant, s.mode, s.level, s.n0, s.n1)
        else if (r != null) start(r.entry, "", r.mode, r.level, r.n0, r.n1)
    }

    private fun wire(s: Session) {
        s.onChanged = { bump() }
        s.onMove = { mover, _ ->
            sfx.play(if (s.moves.size % 7 == 0) Sfx.CAPTURE else Sfx.MOVE)
            if (settings.haptics && (s.mode != 0 || mover == 0)) haptic(0)
            if (s.net == null && s.game.winner == ONGOING) store.save(s.toSave(System.currentTimeMillis()))
        }
        s.onFinished = { fin ->
            if (fin.net != null) { sfx.play(if (fin.winner == DRAWN) Sfx.DRAW else if (fin.winner == fin.net.seat) Sfx.WIN else Sfx.LOSE); if (settings.haptics) haptic(1) } else {
            val secs = fin.elapsed.toLong()
            store.record(fin.entry.id, fin.winner, fin.mode, secs)
            store.addHistory(HistoryItem(System.currentTimeMillis(), fin.entry.id, fin.mode, fin.level, fin.winner, fin.n0, fin.n1, fin.moves.size, secs))
            store.deleteSave(fin.entry.id); refreshSaves(); statsRev++
            sfx.play(if (fin.winner == DRAWN) Sfx.DRAW else if (fin.mode == 0 && fin.winner == 1) Sfx.LOSE else Sfx.WIN)
            if (settings.haptics) haptic(1)
            }
        }
    }

    private fun onRtFinished(r: RtSession) {
        val secs = r.elapsed.toLong()
        store.record(r.entry.id, r.winner, r.mode, secs)
        store.addHistory(HistoryItem(System.currentTimeMillis(), r.entry.id, r.mode, r.level, r.winner, r.n0, r.n1, 0, secs))
        statsRev++; sfx.play(if (r.winner == DRAWN) Sfx.DRAW else if (r.mode == 0 && r.winner == 1) Sfx.LOSE else Sfx.WIN)
        if (settings.haptics) haptic(1); bump()
    }

    /** Salvează partida curentă (la ieșire / trecere în fundal). */
    fun persist() {
        val s = session
        if (s != null && s.net == null && !s.finished && s.game.winner == ONGOING && s.moves.isNotEmpty()) { store.save(s.toSave(System.currentTimeMillis())); refreshSaves() }
    }

    fun closeSession() { persist(); session?.dispose(); session = null; rt = null }

    fun exitToMenu() { closeSession(); screen = Screen.MENU; refreshSaves(); bump() }

    fun onBackground() { persist(); if (screen == Screen.PLAY && (session != null || rt != null)) pauseUi = true; bump() }
}

/** Păstrează starea între recreările activității. */
object AppHolder { var state: AppState? = null }
