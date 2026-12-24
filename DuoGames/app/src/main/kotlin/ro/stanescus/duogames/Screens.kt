package ro.stanescus.duogames

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

// ====================================================================== Rădăcină

@Composable
fun AppRoot(app: AppState) {
    val dark = when (app.settings.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val view = LocalView.current
    SideEffect { app.haptic = { k -> view.performHapticFeedback(if (k == 1) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.VIRTUAL_KEY) } }
    DisposableEffect(Unit) { onDispose { app.haptic = {} } }
    BackHandler(enabled = app.screen != Screen.MENU && app.screen != Screen.PLAY) { app.screen = Screen.MENU }
    DuoTheme(dark) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                when (app.screen) {
                    Screen.MENU -> MenuScreen(app)
                    Screen.PLAY -> PlayScreen(app, dark)
                    Screen.STATS -> StatsScreen(app)
                    Screen.SETTINGS -> SettingsScreen(app)
                    Screen.ONLINE -> OnlineScreen(app)
                }
                OnlineOverlays(app)
                val e = app.setup
                if (e != null) SetupDialog(app, e)
            }
        }
    }
}

// ====================================================================== Meniu principal

@Composable
fun MenuScreen(app: AppState) {
    val cs = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    val list = remember(query, filter, app.favs) {
        Registry.search(query).filter { when (filter) { "ALL" -> true; "FAV" -> app.favs.contains(it.id); else -> it.cat == filter } }
    }
    val browsing = query.isEmpty() && filter == "ALL"
    LazyVerticalGrid(
        columns = GridCells.Adaptive(96.dp), modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("DUO Games", color = cs.primary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("${Registry.all.size} de jocuri pentru doi · fără internet", color = cs.onSurfaceVariant, fontSize = 13.sp)
                }
                Pill(if (app.onlineOn && app.hubRev.intValue >= 0 && app.hub?.connected == true) "● Online" else "Online", app.onlineOn, { app.onlineGame = null; app.screen = Screen.ONLINE })
                IconBtn(Glyph.STATS, { app.screen = Screen.STATS })
                IconBtn(Glyph.SETTINGS, { app.screen = Screen.SETTINGS })
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Caută un joc…") }, shape = RoundedCornerShape(28.dp),
                leadingIcon = { GlyphIcon(Glyph.SEARCH, cs.onSurfaceVariant, 22.dp) },
                trailingIcon = { if (query.isNotEmpty()) IconBtn(Glyph.CLOSE, { query = "" }, size = 40.dp) }
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Pill("Toate", filter == "ALL", { filter = "ALL" }) }
                item { Pill("Favorite (${app.favs.size})", filter == "FAV", { filter = "FAV" }) }
                items(Registry.categories.size) { i -> val c = Registry.categories[i]; Pill(c, filter == c, { filter = c }) }
            }
        }
        if (browsing && app.saves.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    SectionTitle("Continuă")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(app.saves.size) { i ->
                            val sg = app.saves[i]; val e = Registry.find(sg.id)
                            if (e != null) ResumeCard(e, "${sg.moves.size} mutări · " + (if (sg.mode == 0) Levels.names[sg.level.coerceIn(0, 3)] else "2 jucători"), { app.resume(sg) })
                        }
                    }
                }
            }
        }
        if (browsing) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(cs.primaryContainer).clickable { app.setup = Registry.all.random() }.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlyphIcon(Glyph.DICE, cs.onPrimaryContainer, 28.dp)
                        Spacer(Modifier.width(12.dp))
                        Column { Text("Surprinde-mă", color = cs.onPrimaryContainer, fontSize = 17.sp, fontWeight = FontWeight.SemiBold); Text("Alege un joc la întâmplare", color = cs.onPrimaryContainer.copy(alpha = 0.75f), fontSize = 12.sp) }
                    }
                }
            }
            val rec = app.recent.mapNotNull { Registry.find(it) }
            if (rec.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        SectionTitle("Recente")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(rec.size) { i -> val e = rec[i]; GameCard(e, app.favs.contains(e.id), { app.setup = e }, { app.toggleFav(e.id) }, Modifier.width(96.dp)) }
                        }
                    }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionTitle(if (browsing) "Toate jocurile (${list.size})" else "${list.size} rezultate")
        }
        if (list.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { Text("Niciun joc găsit.", color = cs.onSurfaceVariant, modifier = Modifier.padding(16.dp)) }
        items(list, key = { it.id }) { e -> GameCard(e, app.favs.contains(e.id), { app.setup = e }, { app.toggleFav(e.id) }) }
    }
}

// ====================================================================== Configurare partidă

@Composable
fun SetupDialog(app: AppState, e: Entry) {
    val cs = MaterialTheme.colorScheme
    val modes = remember(e) { ArrayList<Int>().also { it.add(0); if (!e.hidden) it.add(1); if (!e.realtime) it.add(2); if (!e.realtime && app.bt != null) it.add(3); if (!e.realtime) it.add(4) } }
    var showBt by remember(e) { mutableStateOf(false) }
    var mode by remember(e) { mutableIntStateOf(if (modes.contains(app.lastMode)) app.lastMode else 0) }
    var level by remember(e) { mutableIntStateOf(app.settings.level) }
    var variant by remember(e) { mutableStateOf(e.variants.firstOrNull() ?: "") }
    var n0 by remember(e) { mutableStateOf(app.settings.name0) }
    var n1 by remember(e) { mutableStateOf(app.settings.name1) }
    val saved = remember(e, app.saves) { app.saves.firstOrNull { it.id == e.id } }
    if (showBt) BtDialog(app, e, variant, n0.trim().ifEmpty { "Jucător 1" }) { showBt = false }
    AlertDialog(
        onDismissRequest = { app.setup = null },
        title = { Text(e.name, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(e.rules, color = cs.onSurfaceVariant, fontSize = 14.sp)
                if (saved != null) { Spacer(Modifier.height(10.dp)); BigButton("Continuă partida salvată (${saved.moves.size} mutări)", { app.setup = null; app.resume(saved) }, primary = false) }
                Label("Mod de joc")
                for (m in modes) { Pill(Modes.names[m], mode == m, { mode = m }, Modifier.fillMaxWidth().padding(vertical = 2.dp)) }
                if (e.hidden) Text("Joc cu informații ascunse: nu se joacă față în față.", color = cs.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                if (mode == 4) Text("Prin internet: alegi jocul, apoi inviți un jucător care e online (ecranul Online). Fiecare joacă pe telefonul lui.", color = cs.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                if (mode == 3) Text("Doi telefoane, prin Bluetooth: tu alegi jocul și varianta, prietenul intră din lista de dispozitive asociate.", color = cs.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                if (mode == 0) {
                    Label("Dificultate")
                    for (row in 0..1) Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (k in 0..1) { val lv = row * 2 + k; Pill(Levels.names[lv], level == lv, { level = lv }, Modifier.weight(1f)) }
                    }
                }
                if (e.variants.isNotEmpty()) {
                    Label("Variantă")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (v in e.variants) Pill(v, variant == v, { variant = v }) }
                }
                Label(if (mode == 0 || mode == 3 || mode == 4) "Numele tău" else "Numele jucătorilor")
                OutlinedTextField(n0, { n0 = it.take(14) }, singleLine = true, modifier = Modifier.fillMaxWidth(), label = { Text(if (mode == 0) "Jucător" else "Jucător 1") }, shape = RoundedCornerShape(16.dp))
                if (mode == 1 || mode == 2) { Spacer(Modifier.height(6.dp)); OutlinedTextField(n1, { n1 = it.take(14) }, singleLine = true, modifier = Modifier.fillMaxWidth(), label = { Text("Jucător 2") }, shape = RoundedCornerShape(16.dp)) }
                if (e.realtime) Text(if (mode == 1) "Fiecare joacă pe jumătatea lui de ecran, cu degetul." else "Tu joci în partea de jos a ecranului.", color = cs.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
        },
        confirmButton = {
            Button(onClick = {
                val a = n0.trim().ifEmpty { "Jucător 1" }; val b = if (mode == 0) "Calculator" else n1.trim().ifEmpty { "Jucător 2" }
                app.updateSettings { name0 = a; if (mode == 1 || mode == 2) name1 = b; this.level = level }
                if (mode == 4) { app.onlineGame = e.id; app.onlineVariant = variant; app.setup = null; app.screen = Screen.ONLINE } else if (mode == 3) showBt = true else { app.setup = null; app.start(e, variant, mode, level, a, b) }
            }) { Text(if (mode == 3) "Bluetooth…" else if (mode == 4) "Online…" else "Începe") }
        },
        dismissButton = { TextButton(onClick = { app.setup = null }) { Text("Anulează") } }
    )
}

// ====================================================================== Ecran de joc

class Bar(
    val canUndo: Boolean, val canRedo: Boolean, val onUndo: () -> Unit, val onRedo: () -> Unit,
    val onBack: () -> Unit, val onInfo: () -> Unit, val onPause: () -> Unit, val onRestart: () -> Unit, val onSettings: () -> Unit
)

@Composable
fun ControlBar(b: Bar, label: String, modifier: Modifier = Modifier, rotated: Boolean = false, vertical: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val m = (if (rotated) modifier.rotate(180f) else modifier)
    if (!vertical) {
        Row(m.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Glyph.BACK, b.onBack, size = 40.dp)
            IconBtn(Glyph.UNDO, b.onUndo, enabled = b.canUndo, size = 40.dp)
            IconBtn(Glyph.REDO, b.onRedo, enabled = b.canRedo, size = 40.dp)
            Text(label, Modifier.weight(1f).padding(horizontal = 4.dp), color = cs.onBackground, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            IconBtn(Glyph.INFO, b.onInfo, size = 40.dp)
            IconBtn(Glyph.PAUSE, b.onPause, size = 40.dp)
            IconBtn(Glyph.RESTART, b.onRestart, size = 40.dp)
            IconBtn(Glyph.SETTINGS, b.onSettings, size = 40.dp)
        }
    } else {
        Column(m.fillMaxHeight().width(56.dp).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            IconBtn(Glyph.BACK, b.onBack, size = 44.dp)
            IconBtn(Glyph.UNDO, b.onUndo, enabled = b.canUndo, size = 44.dp)
            IconBtn(Glyph.REDO, b.onRedo, enabled = b.canRedo, size = 44.dp)
            IconBtn(Glyph.INFO, b.onInfo, size = 44.dp)
            IconBtn(Glyph.PAUSE, b.onPause, size = 44.dp)
            IconBtn(Glyph.RESTART, b.onRestart, size = 44.dp)
            IconBtn(Glyph.SETTINGS, b.onSettings, size = 44.dp)
        }
    }
}

/** Cadrul comun: bare de control (rotite pentru jucătorul de sus în modul față în față), adaptat la ecrane late / pliate. */
@Composable
fun GameFrame(mode: Int, bar: Bar, labelBottom: String, labelTop: String, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight * 1.2f && maxWidth >= 600.dp
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                ControlBar(bar, labelBottom, vertical = true)
                Box(Modifier.weight(1f).fillMaxHeight()) { content() }
                if (mode == 1) ControlBar(bar, labelTop, vertical = true, rotated = true)
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                if (mode == 1) ControlBar(bar, labelTop, rotated = true) else ControlBar(bar, labelBottom)
                Box(Modifier.weight(1f).fillMaxWidth()) { content() }
                if (mode == 1) ControlBar(bar, labelBottom)
            }
        }
    }
}

@Composable
fun PlayScreen(app: AppState, dark: Boolean) {
    val r = app.rev.intValue
    val s = app.session; val rt = app.rt
    if (s != null) TurnPlay(app, s, dark, r) else if (rt != null) RtPlay(app, rt, dark, r)
    else LaunchedEffect(Unit) { app.screen = Screen.MENU }
}

private fun resultTitle(mode: Int, winner: Int, n0: String, n1: String, seat: Int = 0): String = when {
    winner == DRAWN -> "Remiză"
    mode == 3 -> if (winner == seat) "Ai câștigat! 🎉" else "A câștigat ${if (seat == 0) n1 else n0}"
    mode == 0 -> if (winner == 0) "Ai câștigat! 🎉" else "A câștigat calculatorul"
    else -> "A câștigat ${if (winner == 0) n0 else n1}"
}

@Composable
fun ResultCard(mode: Int, title: String, subtitle: String, onAgain: (() -> Unit)?, onMenu: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Dual(mode) {
        Column(Modifier.padding(24.dp).clip(RoundedCornerShape(28.dp)).background(cs.surface).padding(22.dp).widthIn280(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = cs.primary, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (subtitle.isNotEmpty()) Text(subtitle, color = cs.onSurfaceVariant, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp), textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            if (onAgain != null) { BigButton("Revanșă", onAgain); Spacer(Modifier.height(8.dp)) }
            BigButton("Meniu principal", onMenu, primary = false)
        }
    }
}

/** Fundal întunecat + conținutul de două ori (unul întors spre fiecare jucător) în modul față în față. */
@Composable
fun Dual(mode: Int, content: @Composable () -> Unit) {
    Scrim {
        if (mode == 1) Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth().rotate(180f), contentAlignment = Alignment.Center) { content() }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
        } else content()
    }
}

private fun Modifier.widthIn280(): Modifier = this.width(280.dp)

@Composable
fun PauseCard(mode: Int, onResume: () -> Unit, onRestart: () -> Unit, onMenu: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Dual(mode) {
        Column(Modifier.padding(24.dp).clip(RoundedCornerShape(28.dp)).background(cs.surface).padding(22.dp).width(280.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Pauză", color = cs.primary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            BigButton("Continuă", onResume)
            Spacer(Modifier.height(8.dp))
            BigButton("De la capăt", onRestart, primary = false)
            Spacer(Modifier.height(8.dp))
            BigButton("Meniu principal", onMenu, primary = false)
        }
    }
}

@Composable
fun SettingsDialog(app: AppState, entry: Entry, mode: Int, level: Int, onLevel: (Int) -> Unit, rotate: Boolean?, onRotate: (Boolean) -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose, title = { Text("Setări rapide", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                SwitchRow("Sunete", app.settings.sound) { v -> app.updateSettings { sound = v } }
                SwitchRow("Vibrații", app.settings.haptics) { v -> app.updateSettings { haptics = v } }
                if (rotate != null) SwitchRow("Întoarce jocul 180° spre jucătorul la rând", rotate) { v -> onRotate(v) }
                if (mode == 0 && !entry.realtime) {
                    Label("Dificultate (de la următoarea mutare)")
                    for (row in 0..1) Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (k in 0..1) { val lv = row * 2 + k; Pill(Levels.names[lv], level == lv, { onLevel(lv) }, Modifier.weight(1f)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Gata") } }
    )
}

@Composable
fun SwitchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), fontSize = 16.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun InfoDialog(e: Entry, mode: Int, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose, title = { Text(e.name, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(e.cat + if (e.realtime) " · timp real" else "", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Text(e.rules, fontSize = 15.sp)
                Spacer(Modifier.height(10.dp))
                Text(when (mode) { 1 -> if (e.rotates) "Față în față: la fiecare mutare jocul se întoarce cu scrisul spre jucătorul la rând; butoanele din ambele capete sunt identice." else "Față în față: tabla rămâne fixă, iar piesele și textul fiecărui jucător sunt orientate spre el; butoanele din ambele capete sunt identice."; 2 -> "Pasând telefonul: între mutări apare un ecran de acoperire pentru informațiile ascunse."; else -> "Joci contra calculatorului; schimbi nivelul din Setări rapide." }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Închide") } }
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(title, fontWeight = FontWeight.Bold) }, text = { Text(text) },
        confirmButton = { Button(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anulează") } }
    )
}

@Composable
fun TurnPlay(app: AppState, s: Session, dark: Boolean, rev: Int) {
    val e = s.entry
    var showInfo by remember(s) { mutableStateOf(false) }
    var showRestart by remember(s) { mutableStateOf(false) }
    var showSettings by remember(s) { mutableStateOf(false) }
    val tick = remember(s) { mutableIntStateOf(0) }
    val overlay = showInfo || showRestart || showSettings || app.pauseUi
    LaunchedEffect(overlay, s) { s.paused = overlay; app.bump() }
    LaunchedEffect(s) {
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now; s.update(dt); tick.intValue = tick.intValue + 1
            }
        }
    }
    BackHandler { app.exitToMenu() }
    s.ctx.dark = dark
    val bar = Bar(s.canUndo, s.canRedo, { s.undo() }, { s.redo() }, { app.exitToMenu() }, { showInfo = true }, { app.pauseUi = true }, { showRestart = true }, { showSettings = true })
    fun label(p: Int): String {
        val name = if (p == 0) s.n0 else s.n1
        if (s.winner != ONGOING) return resultTitle(s.mode, s.winner, s.n0, s.n1, s.net?.seat ?: 0)
        return when (s.mode) {
            3 -> if (s.netLost) "Conexiune pierdută" else if (s.game.turn == s.net?.seat) "Rândul tău" else "Rândul lui ${if (s.game.turn == 0) s.n0 else s.n1}"
            0 -> if (s.aiTurn) "Calculatorul gândește…" else "Rândul tău"
            1 -> if (s.game.turn == p) "$name · rândul tău" else name
            else -> "Rândul lui ${if (s.game.turn == 0) s.n0 else s.n1}"
        }
    }
    Box(Modifier.fillMaxSize()) {
        GameFrame(s.mode, bar, label(0), label(1)) { TurnCanvas(s, tick) }
        if (s.hasCover) {
            val cs = MaterialTheme.colorScheme
            Box(Modifier.fillMaxSize().background(cs.background).clickable(enabled = true, indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}, contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Text("Predă telefonul", color = cs.onSurfaceVariant, fontSize = 16.sp)
                    Text(if (s.game.turn == 0) s.n0 else s.n1, color = cs.primary, fontSize = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text("Informațiile tale sunt ascunse până apeși butonul.", color = cs.onSurfaceVariant, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(24.dp))
                    BigButton("Sunt gata", { s.ctx.coverHidden = true; app.bump() }, Modifier.width(220.dp))
                }
            }
        }
        if (s.finished && s.winner != ONGOING) ResultCard(s.mode, resultTitle(s.mode, s.winner, s.n0, s.n1, s.net?.seat ?: 0), e.name + (s.game.scoreStrings()?.let { "\n" + s.n0 + ": " + it[0] + "  •  " + s.n1 + ": " + it[1] } ?: ""), if (s.net == null) ({ app.restartCurrent() }) else null, { app.exitToMenu() })
        else if (s.netLost) ResultCard(0, "Conexiune pierdută", "Bluetooth s-a întrerupt", null, { app.exitToMenu() })
        else if (app.pauseUi) PauseCard(s.mode, { app.pauseUi = false }, { app.pauseUi = false; showRestart = true }, { app.exitToMenu() })
        if (showInfo) InfoDialog(e, s.mode) { showInfo = false }
        if (showSettings) SettingsDialog(app, e, s.mode, s.level, { s.level = it; app.bump() }, if (s.mode == 1) s.rotateFace else null, { v -> s.setRotate(v); app.updateSettings { setRot(e.id, v) } }) { showSettings = false }
        if (showRestart) ConfirmDialog("Începi de la capăt?", "Partida curentă se pierde.", "Da, de la capăt", { showRestart = false; app.restartCurrent() }, { showRestart = false })
    }
}

/** Suprafața de desen + gesturi pentru un joc pe rând. */
@Composable
fun TurnCanvas(s: Session, tick: MutableIntState) {
    val scene = remember(s) { Scene() }
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true } }
    Canvas(
        Modifier.fillMaxSize().pointerInput(s) {
            awaitEachGesture {
                val d = awaitFirstDown(requireUnconsumed = false)
                val v = s.view
                val active = !s.paused && !s.finished && !s.hasCover && !s.rotating
                val flip = s.angle >= 179.5f; val fw = size.width.toFloat(); val fh = size.height.toFloat()
                fun px(x: Float) = if (flip) fw - x else x
                fun py(y: Float) = if (flip) fh - y else y
                if (!active) {
                    while (true) { val ev = awaitPointerEvent(); if (ev.changes.none { it.pressed }) break }
                } else if (v.dragOnly) {
                    if (!v.busy) {
                        v.down(px(d.position.x), py(d.position.y)); d.consume()
                        while (true) {
                            val ev = awaitPointerEvent(); val c = ev.changes.firstOrNull { it.id == d.id } ?: break
                            if (c.changedToUp() || !c.pressed) { v.up(px(c.position.x), py(c.position.y)); c.consume(); break }
                            if (c.positionChanged()) { v.drag(px(c.position.x), py(c.position.y)); c.consume() }
                        }
                    } else { while (true) { val ev = awaitPointerEvent(); if (ev.changes.none { it.pressed }) break } }
                } else {
                    var moved = false
                    while (true) {
                        val ev = awaitPointerEvent(); val c = ev.changes.firstOrNull { it.id == d.id } ?: break
                        val dx = c.position.x - d.position.x; val dy = c.position.y - d.position.y
                        if (dx * dx + dy * dy > viewConfiguration.touchSlop * viewConfiguration.touchSlop * 4f) moved = true
                        if (c.changedToUp()) { if (!moved) v.tap(px(d.position.x), py(d.position.y)); c.consume(); break }
                        if (!c.pressed) break
                    }
                }
            }
        }
    ) {
        val t = tick.intValue
        val v = s.view
        v.W = size.width; v.H = size.height
        scene.clear()
        try { v.draw(scene) } catch (ex: Throwable) { scene.clear() }
        if (t >= 0) {
            val a = s.angle
            if (a != 0f) {
                val rad = a * 3.1415927f / 180f; val co = kotlin.math.abs(kotlin.math.cos(rad)); val si = kotlin.math.abs(kotlin.math.sin(rad))
                val k = minOf(v.W / (v.W * co + v.H * si), v.H / (v.W * si + v.H * co))
                val cv = drawContext.canvas
                cv.save(); cv.translate(v.W / 2, v.H / 2); cv.rotate(a); cv.scale(k, k); cv.translate(-v.W / 2, -v.H / 2)
                renderScene(scene.ops, paint); cv.restore()
            } else renderScene(scene.ops, paint)
        }
    }
}

// ====================================================================== Jocuri în timp real

@Composable
fun RtPlay(app: AppState, r: RtSession, dark: Boolean, rev: Int) {
    val e = r.entry
    var showInfo by remember(r) { mutableStateOf(false) }
    var showRestart by remember(r) { mutableStateOf(false) }
    var showSettings by remember(r) { mutableStateOf(false) }
    val tick = remember(r) { mutableIntStateOf(0) }
    val overlay = showInfo || showRestart || showSettings || app.pauseUi
    LaunchedEffect(overlay, r) { r.paused = overlay }
    LaunchedEffect(r) {
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now; r.update(dt); tick.intValue = tick.intValue + 1
            }
        }
    }
    BackHandler { app.exitToMenu() }
    r.ctx.dark = dark
    val bar = Bar(false, false, {}, {}, { app.exitToMenu() }, { showInfo = true }, { app.pauseUi = true }, { showRestart = true }, { showSettings = true })
    val lab0 = if (r.finished) resultTitle(r.mode, r.winner, r.n0, r.n1) else e.name
    Box(Modifier.fillMaxSize()) {
        GameFrame(r.mode, bar, lab0, lab0) { RtCanvas(r, tick) }
        if (r.finished && r.winner != ONGOING) ResultCard(r.mode, resultTitle(r.mode, r.winner, r.n0, r.n1), r.game.scoreText, { app.restartCurrent() }, { app.exitToMenu() })
        else if (app.pauseUi) PauseCard(r.mode, { app.pauseUi = false }, { app.pauseUi = false; showRestart = true }, { app.exitToMenu() })
        if (showInfo) InfoDialog(e, r.mode) { showInfo = false }
        if (showSettings) SettingsDialog(app, e, r.mode, r.level, {}, null, {}) { showSettings = false }
        if (showRestart) ConfirmDialog("Începi de la capăt?", "Partida curentă se pierde.", "Da, de la capăt", { showRestart = false; app.restartCurrent() }, { showRestart = false })
    }
}

@Composable
fun RtCanvas(r: RtSession, tick: MutableIntState) {
    val scene = remember(r) { Scene() }
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true } }
    Canvas(
        Modifier.fillMaxSize().pointerInput(r) {
            awaitPointerEventScope {
                while (true) {
                    val ev = awaitPointerEvent()
                    for (c in ev.changes) {
                        val id = c.id.value.toInt()
                        if (r.paused || r.finished) { if (c.changedToUp()) r.view.pointerUp(id); continue }
                        if (c.changedToDown()) r.view.pointerDown(id, c.position.x, c.position.y)
                        else if (c.changedToUp()) r.view.pointerUp(id)
                        else if (c.pressed && c.positionChanged()) r.view.pointerMove(id, c.position.x, c.position.y)
                        c.consume()
                    }
                }
            }
        }
    ) {
        val t = tick.intValue
        val v = r.view
        v.W = size.width; v.H = size.height
        scene.clear()
        try { v.draw(scene) } catch (ex: Throwable) { scene.clear() }
        if (r.countdown > 0f && !r.finished) {
            val n = kotlin.math.ceil(r.countdown.toDouble()).toInt().coerceAtLeast(1)
            scene.rect(0f, 0f, v.W, v.H, 0x66000000)
            scene.text(n.toString(), v.W / 2, v.H / 2 + v.H * 0.05f, v.H * 0.16f, -1, 1, true)
            scene.text(r.entry.name, v.W / 2, v.H * 0.36f, v.H * 0.035f, -1, 1, true)
        }
        if (t >= 0) renderScene(scene.ops, paint)
    }
}

// ====================================================================== Statistici

private fun resultText(h: HistoryItem): String = when {
    h.result == DRAWN -> "remiză"
    h.mode == 0 -> if (h.result == 0) "victorie" else "înfrângere"
    else -> "a câștigat ${if (h.result == 0) h.n0 else h.n1}"
}

@Composable
fun StatsScreen(app: AppState) {
    val cs = MaterialTheme.colorScheme
    val rev = app.statsRev
    val rows = remember(rev) { Registry.all.map { it to app.store.stat(it.id) }.filter { it.second.played > 0 }.sortedByDescending { it.second.played } }
    val hist = remember(rev) { app.store.history().take(40) }
    val fmt = remember { SimpleDateFormat("dd.MM HH:mm", Locale("ro")) }
    val total = rows.sumOf { it.second.played }
    val aiW = rows.sumOf { it.second.vsAiWins }; val aiP = rows.sumOf { it.second.vsAiPlayed }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Row(verticalAlignment = Alignment.CenterVertically) { IconBtn(Glyph.BACK, { app.screen = Screen.MENU }); Text("Statistici", color = cs.primary, fontSize = 26.sp, fontWeight = FontWeight.Bold) } }
        item {
            Card2(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    StatBlock(total.toString(), "partide")
                    StatBlock("$aiW / $aiP", "victorii vs calculator")
                    StatBlock(rows.size.toString(), "jocuri încercate")
                }
            }
        }
        if (rows.isEmpty()) item { Text("Încă nu ai terminat nicio partidă. Joacă una și apare aici.", color = cs.onSurfaceVariant, modifier = Modifier.padding(8.dp)) }
        items(rows.size) { i ->
            val (e, st) = rows[i]
            Card2(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.icon, fontSize = 24.sp, modifier = Modifier.width(40.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.name, color = cs.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("${st.played} partide · vs calculator ${st.vsAiWins}/${st.vsAiPlayed} · remize ${st.draws}", color = cs.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Text("${st.seconds / 60} min", color = cs.onSurfaceVariant, fontSize = 12.sp)
                }
            }
        }
        if (hist.isNotEmpty()) {
            item { SectionTitle("Istoric recent") }
            items(hist.size) { i ->
                val h = hist[i]; val e = Registry.find(h.id)
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(fmt.format(Date(h.time)), color = cs.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.width(78.dp))
                    Text(e?.name ?: h.id, color = cs.onSurface, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(resultText(h), color = cs.primary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun StatBlock(big: String, small: String) {
    val cs = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(big, color = cs.primary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(small, color = cs.onSurfaceVariant, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

// ====================================================================== Setări

@Composable
fun SettingsScreen(app: AppState) {
    val cs = MaterialTheme.colorScheme
    var confirmStats by remember { mutableStateOf(false) }
    var confirmSaves by remember { mutableStateOf(false) }
    val st = app.settings
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { IconBtn(Glyph.BACK, { app.screen = Screen.MENU }); Text("Setări", color = cs.primary, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
        Card2(Modifier.fillMaxWidth()) {
            Column {
                Label("Aspect")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("Sistem", st.theme == 0, { app.updateSettings { theme = 0 } }, Modifier.weight(1f))
                    Pill("Deschis", st.theme == 1, { app.updateSettings { theme = 1 } }, Modifier.weight(1f))
                    Pill("Întunecat", st.theme == 2, { app.updateSettings { theme = 2 } }, Modifier.weight(1f))
                }
                SwitchRow("Sunete", st.sound) { v -> app.updateSettings { sound = v } }
                SwitchRow("Vibrații", st.haptics) { v -> app.updateSettings { haptics = v } }
                SwitchRow("Față în față: implicit, întoarce jocurile fără tablă (Yahtzee, cărți…); fiecare joc se poate schimba din Setări rapide", st.rotateFace) { v -> app.updateSettings { rotateFace = v } }
                SwitchRow("Pauză scurtă înainte de mutarea calculatorului", st.aiDelay) { v -> app.updateSettings { aiDelay = v } }
            }
        }
        Card2(Modifier.fillMaxWidth()) {
            Column {
                Label("Dificultate implicită")
                for (row in 0..1) Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (k in 0..1) { val lv = row * 2 + k; Pill(Levels.names[lv], st.level == lv, { app.updateSettings { level = lv } }, Modifier.weight(1f)) }
                }
                Label("Nume implicite")
                OutlinedTextField(st.name0, { v -> app.updateSettings { name0 = v.take(14) } }, singleLine = true, modifier = Modifier.fillMaxWidth(), label = { Text("Jucător 1") }, shape = RoundedCornerShape(16.dp))
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(st.name1, { v -> app.updateSettings { name1 = v.take(14) } }, singleLine = true, modifier = Modifier.fillMaxWidth(), label = { Text("Jucător 2") }, shape = RoundedCornerShape(16.dp))
            }
        }
        Card2(Modifier.fillMaxWidth()) {
            Column {
                Label("Date")
                BigButton("Șterge partidele salvate", { confirmSaves = true }, primary = false)
                Spacer(Modifier.height(8.dp))
                BigButton("Șterge statisticile și istoricul", { confirmStats = true }, primary = false)
            }
        }
        Text("DUO Games $APP_VERSION · funcționează complet offline, fără permisiuni.", color = cs.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(8.dp))
    }
    if (confirmSaves) ConfirmDialog("Ștergi partidele salvate?", "Nu se mai pot relua.", "Șterge", { app.store.clearSaves(); app.refreshSaves(); confirmSaves = false }, { confirmSaves = false })
    if (confirmStats) ConfirmDialog("Ștergi statisticile?", "Statisticile și istoricul se pierd.", "Șterge", { app.store.clearStats(); app.statsRev++; confirmStats = false }, { confirmStats = false })
}
