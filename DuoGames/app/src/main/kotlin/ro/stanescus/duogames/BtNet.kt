package ro.stanescus.duogames

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.UUID

/**
 * Bluetooth clasic (RFCOMM) între două telefoane deja asociate. Gazda alege jocul; oaspetele se conectează
 * la gazdă din lista de dispozitive asociate. Pe Android 12+ cere permisiunea BLUETOOTH_CONNECT.
 */
@SuppressLint("MissingPermission")
class BtController(private val appCtx: Context) {
    /** 0 inactiv, 1 aștept oaspetele, 2 mă conectez, 3 eroare. */
    var state by mutableIntStateOf(0)
    var message by mutableStateOf("")
    var devices by mutableStateOf<List<Pair<String, String>>>(emptyList())
    var askPermission: () -> Unit = {}
    var onReady: (NetStart, NetLink) -> Unit = { _, _ -> }

    private val main = Handler(Looper.getMainLooper())
    private var pending: (() -> Unit)? = null
    private var server: BluetoothServerSocket? = null
    private var socket: BluetoothSocket? = null
    @Volatile private var token = 0

    companion object { val SERVICE: UUID = UUID.fromString("6c1e5a40-9b7d-4f3a-8e21-5d0a6b7c9e11") }

    private val adapter: BluetoothAdapter? get() = (appCtx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private fun hasPermission() = Build.VERSION.SDK_INT < 31 || appCtx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    fun permResult(ok: Boolean) {
        val p = pending; pending = null
        if (ok) p?.invoke() else fail("Permisiunea Bluetooth a fost refuzată. Dacă aplicația nu o poate cere (compilată fără permisiuni), jocul prin Bluetooth nu este disponibil.")
    }

    private fun withPermission(a: () -> Unit) { if (hasPermission()) a() else { pending = a; askPermission() } }

    private fun fail(msg: String) { state = 3; message = msg }

    fun refreshDevices() = withPermission {
        try { devices = adapter?.bondedDevices?.map { (it.name ?: it.address) to it.address }?.sortedBy { it.first } ?: emptyList() }
        catch (e: Throwable) { fail("Nu pot citi lista Bluetooth: ${e.javaClass.simpleName}") }
    }

    private fun ready(): BluetoothAdapter? {
        val a = adapter
        if (a == null) { fail("Telefonul nu are Bluetooth."); return null }
        if (!a.isEnabled) { fail("Pornește Bluetooth și încearcă din nou."); return null }
        return a
    }

    /** Gazdă: aștept un oaspete; când apare, trimit jocul și numele. */
    fun host(id: String, variant: String, seed: Long, name: String) = withPermission {
        val a = ready() ?: return@withPermission
        val my = ++token; state = 1; message = ""
        Thread {
            try {
                val srv = a.listenUsingInsecureRfcommWithServiceRecord("DUO Games", SERVICE); server = srv
                val sock = srv.accept(); socket = sock; try { srv.close() } catch (e: Throwable) { }
                val r = Net.reader(sock.inputStream); val out = sock.outputStream
                val si = Net.hostHandshake(r, out, id, variant, seed, name)
                if (si == null || my != token) { sock.close(); if (my == token) main.post { fail("Conexiune eșuată.") }; return@Thread }
                val link = StreamLink(0, r, out) { sock.close() }.start()
                main.post { state = 0; onReady(si, link) }
            } catch (e: Throwable) { if (my == token) main.post { fail("Gazdă oprită: ${e.message ?: e.javaClass.simpleName}") } }
        }.also { it.isDaemon = true }.start()
    }

    /** Oaspete: mă conectez la telefonul gazdă (asociat în prealabil). */
    fun join(address: String, name: String) = withPermission {
        val a = ready() ?: return@withPermission
        val my = ++token; state = 2; message = ""
        Thread {
            try {
                a.cancelDiscovery()
                val sock = a.getRemoteDevice(address).createInsecureRfcommSocketToServiceRecord(SERVICE); socket = sock
                sock.connect()
                val r = Net.reader(sock.inputStream); val out = sock.outputStream
                val si = Net.guestHandshake(r, out, name)
                if (si == null || my != token) { sock.close(); if (my == token) main.post { fail("Gazda nu a pornit un joc compatibil.") }; return@Thread }
                val link = StreamLink(1, r, out) { sock.close() }.start()
                main.post { state = 0; onReady(si, link) }
            } catch (e: Throwable) { if (my == token) main.post { fail("Nu m-am putut conecta: ${e.message ?: e.javaClass.simpleName}. Gazda trebuie să fi apăsat „Găzduiește”.") } }
        }.also { it.isDaemon = true }.start()
    }

    fun cancel() {
        token++; state = 0; message = ""
        try { server?.close() } catch (e: Throwable) { }
        try { socket?.close() } catch (e: Throwable) { }
        server = null; socket = null
    }
}
