package ro.stanescus.duogames

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Dialogul Bluetooth: gazdă (cu jocul ales) sau oaspete (din dispozitivele asociate). */
@Composable
fun BtDialog(app: AppState, e: Entry, variant: String, name: String, onClose: () -> Unit) {
    val bt = app.bt ?: return
    val cs = MaterialTheme.colorScheme
    LaunchedEffect(Unit) { bt.refreshDevices() }
    AlertDialog(
        onDismissRequest = { bt.cancel(); onClose() },
        title = { Text("Bluetooth", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Asociați mai întâi cele două telefoane din Setări → Bluetooth.", color = cs.onSurfaceVariant, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                if (bt.state == 1) Text("Aștept al doilea jucător… (${e.name})", color = cs.primary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                else if (bt.state == 2) Text("Mă conectez…", color = cs.primary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                else {
                    if (bt.state == 3) { Text(bt.message, color = cs.error, fontSize = 13.sp); Spacer(Modifier.height(8.dp)) }
                    BigButton("Găzduiește: ${e.name}", { bt.host(e.id, variant, randomNetSeed(), name) })
                    Label("Intră în jocul unui prieten")
                    if (bt.devices.isEmpty()) Text("Niciun dispozitiv asociat găsit.", color = cs.onSurfaceVariant, fontSize = 13.sp)
                    for ((n, a) in bt.devices) { BigButton(n, { bt.join(a, name) }, Modifier.padding(vertical = 2.dp), primary = false) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { bt.cancel(); onClose() }) { Text(if (bt.state == 1 || bt.state == 2) "Anulează" else "Închide") } }
    )
}

fun randomNetSeed(): Long = (System.nanoTime() xor (System.currentTimeMillis() * 31L)) and 0x7FFFFFFFFFFFL
