package ro.stanescus.duogames

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

/** Sunete sintetizate în cod (fără fișiere, fără permisiuni). */
class Sfx {
    var enabled = true
    private val rate = 22050
    private val tracks = HashMap<Int, AudioTrack>()

    companion object { const val MOVE = 0; const val CAPTURE = 1; const val WIN = 2; const val LOSE = 3; const val DRAW = 4; const val TICK = 5 }

    private fun synth(notes: List<Triple<Float, Float, Float>>): ShortArray {
        var total = 0; for (n in notes) total += (n.second * rate).toInt()
        val out = ShortArray(total); var pos = 0
        for ((f, d, v) in notes) {
            val n = (d * rate).toInt()
            for (i in 0 until n) {
                val t = i / rate.toFloat()
                val env = minOf(1f, i / (0.004f * rate), (n - i) / (0.02f * rate + 1f))
                val s = if (f <= 0f) 0.0 else (sin(2.0 * PI * f * t) * 0.7 + sin(4.0 * PI * f * t) * 0.2)
                out[pos + i] = (s * env * v * 12000).toInt().toShort()
            }
            pos += n
        }
        return out
    }

    private fun samples(kind: Int): ShortArray = when (kind) {
        MOVE -> synth(listOf(Triple(520f, 0.035f, 0.9f), Triple(380f, 0.03f, 0.6f)))
        CAPTURE -> synth(listOf(Triple(300f, 0.04f, 1f), Triple(210f, 0.07f, 0.9f)))
        WIN -> synth(listOf(Triple(523f, 0.12f, 0.8f), Triple(659f, 0.12f, 0.8f), Triple(784f, 0.12f, 0.8f), Triple(1047f, 0.3f, 0.9f)))
        LOSE -> synth(listOf(Triple(392f, 0.16f, 0.8f), Triple(330f, 0.16f, 0.8f), Triple(262f, 0.34f, 0.8f)))
        DRAW -> synth(listOf(Triple(440f, 0.15f, 0.7f), Triple(440f, 0.2f, 0.6f)))
        else -> synth(listOf(Triple(900f, 0.02f, 0.5f)))
    }

    fun play(kind: Int) {
        if (!enabled) return
        try {
            var t = tracks[kind]
            if (t == null) {
                val data = samples(kind)
                t = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(data.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                t.write(data, 0, data.size)
                tracks[kind] = t
            } else {
                t.stop(); t.reloadStaticData()
            }
            t.play()
        } catch (e: Throwable) { /* sunetul e opțional */ }
    }

    fun release() { for (t in tracks.values) try { t.release() } catch (e: Throwable) {} ; tracks.clear() }
}
