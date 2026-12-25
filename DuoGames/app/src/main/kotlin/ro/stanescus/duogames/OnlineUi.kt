package ro.stanescus.duogames

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Ecranul „Online”: cine e conectat, cine e în joc, invitații către orice joc pentru doi. */
@Composable
fun OnlineScreen(app: AppState) {
    val cs = MaterialTheme.colorScheme
    val rev = app.hubRev.intValue
    val hub = app.hub
    var pick by remember { mutableStateOf<OnlinePlayer?>(null) }
    var name by remember { mutableStateOf(app.onlineName) }
    val chosen = app.onlineGame?.let { Registry.find(it) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Glyph.BACK, { app.onlineGame = null; app.screen = Screen.MENU })
            Text("Online", color = cs.primary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("  v$APP_VER", color = cs.onSurfaceVariant, fontSize = 12.sp)
        }
        Card2(Modifier.fillMaxWidth()) {
            Column {
                SwitchRow("Sunt online (văd jucători și primesc invitații)", app.onlineOn) { v -> app.setOnline(v) }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(name, { name = it.take(16); if (it.isNotBlank()) app.renameOnline(it.trim().take(16)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), label = { Text("Numele tău online") }, shape = RoundedCornerShape(16.dp))
                if (app.onlineOn) {
                    val ok = hub?.connected == true
                    Text(if (ok) "Conectat la server." else "Mă conectez la server… (e nevoie de internet)", color = if (ok) cs.primary else cs.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                    if (!ok && hub?.err?.isNotEmpty() == true) Text("Detalii: ${hub.err}", color = cs.error, fontSize = 12.sp)
                }
            }
        }
        if (chosen != null) Text("Joc ales: ${chosen.name}${if (app.onlineVariant.isNotEmpty()) " · " + app.onlineVariant else ""}. Atinge un jucător ca să-l inviți.", color = cs.onSurface, fontSize = 14.sp)
        if (!app.onlineOn) Text("Pornește „Sunt online” ca să vezi cine e conectat.", color = cs.onSurfaceVariant, fontSize = 14.sp)
        else {
            Label("Jucători conectați (${hub?.players?.size ?: 0})")
            val pl = hub?.players ?: emptyList()
            if (pl.isEmpty()) Text("Nimeni altcineva nu e online acum. Roagă-l pe prieten să deschidă Online și să pornească „Sunt online”.", color = cs.onSurfaceVariant, fontSize = 13.sp)
            for (p in pl) {
                Card2(Modifier.fillMaxWidth().clickable(enabled = !p.busy) { if (chosen != null) hub?.invite(p, chosen.id, app.onlineVariant) else pick = p }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (p.busy) "●" else "●", color = if (p.busy) cs.error else cs.primary, fontSize = 18.sp)
                        Spacer(Modifier.padding(horizontal = 6.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                            Text(if (p.busy) "într-un joc" else "liber · atinge pentru a invita", color = cs.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
    val p = pick
    if (p != null) GamePickDialog(app, p) { pick = null }
}

/** Alege jocul (și varianta) pentru invitație. */
@Composable
fun GamePickDialog(app: AppState, p: OnlinePlayer, onClose: () -> Unit) {
    var game by remember { mutableStateOf<Entry?>(null) }
    val g = game
    val games = remember { Registry.all.filter { !it.realtime } }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (g == null) "Invită pe ${p.name}: alege jocul" else g.name, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (g == null) {
                    for (e in games) Text("${e.icon}  ${e.name}", fontSize = 16.sp, modifier = Modifier.fillMaxWidth().clickable {
                        if (e.variants.size > 1) game = e else { app.hub?.invite(p, e.id, ""); onClose() }
                    }.padding(vertical = 9.dp))
                } else {
                    Label("Varianta")
                    for (v in g.variants) BigButton(v, { app.hub?.invite(p, g.id, v); onClose() }, Modifier.padding(vertical = 2.dp), primary = false)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { if (g != null) game = null else onClose() }) { Text(if (g != null) "Înapoi" else "Închide") } }
    )
}

/** Peste tot în aplicație: invitații primite, invitația trimisă (așteptare) și mesaje. */
@Composable
fun OnlineOverlays(app: AppState) {
    val rev = app.hubRev.intValue
    val hub = app.hub ?: return
    if (!app.onlineOn || rev < 0) return
    val inv = hub.invites.firstOrNull()
    if (inv != null && app.screen != Screen.PLAY) {
        val e = Registry.find(inv.game)
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Invitație", fontWeight = FontWeight.Bold) },
            text = { Text("${inv.name} te invită la ${e?.name ?: inv.game}${if (inv.variant.isNotEmpty()) " (" + inv.variant + ")" else ""}.", fontSize = 16.sp) },
            confirmButton = { TextButton(onClick = { hub.respond(inv, true) }) { Text("Acceptă") } },
            dismissButton = { TextButton(onClick = { hub.respond(inv, false) }) { Text("Refuză") } }
        )
    } else if (hub.sentIid >= 0) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Invitație trimisă", fontWeight = FontWeight.Bold) },
            text = { Text("Aștept răspunsul lui ${hub.sentTo}…", fontSize = 16.sp) },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { hub.cancelInvite() }) { Text("Anulează") } }
        )
    } else {
        val n = hub.notice
        if (n != null) AlertDialog(onDismissRequest = { hub.notice = null; app.hubRev.intValue++ }, text = { Text(n, fontSize = 16.sp) },
            confirmButton = { TextButton(onClick = { hub.notice = null; app.hubRev.intValue++ }) { Text("OK") } })
    }
}
