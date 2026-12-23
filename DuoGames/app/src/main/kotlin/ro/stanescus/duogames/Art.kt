package ro.stanescus.duogames

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.util.concurrent.ConcurrentHashMap

/** Imagini din resurse (drawable-nodpi), încărcate la cerere și ținute în memorie. */
object Art {
    @Volatile var res: Resources? = null
    @Volatile var pkg: String = ""
    private val cache = ConcurrentHashMap<String, Bitmap>()
    fun get(name: String): Bitmap? {
        val c = cache[name]; if (c != null) return c
        val r = res ?: return null
        val id = r.getIdentifier(name, "drawable", pkg); if (id == 0) return null
        val b = BitmapFactory.decodeResource(r, id) ?: return null
        cache[name] = b; return b
    }
}
