package ro.stanescus.duogames

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private var app: AppState? = null
    private val btPerm = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> app?.bt?.permResult(r.values.all { it }) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Art.res = resources; Art.pkg = packageName
        val st = AppHolder.state ?: AppState(Storage(applicationContext), Sfx()).also { AppHolder.state = it }
        st.sfx.enabled = st.settings.sound
        app = st
        val bt = st.bt ?: BtController(applicationContext).also { st.attachBt(it) }
        bt.askPermission = { if (Build.VERSION.SDK_INT >= 31) btPerm.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT)) else bt.permResult(true) }
        if (st.onlineOn && st.hub?.running != true) st.setOnline(true)
        setContent { AppRoot(st) }
    }

    override fun onPause() {
        super.onPause()
        app?.onBackground()
    }
}
