package ro.stanescus.duogames

/** Modele de date + codare text simplă (Kotlin pur, testabilă fără Android). */
object Codec {
    private const val F = '\u001F'
    private const val R = '\u001E'
    fun clean(s: String) = s.replace(F, ' ').replace(R, ' ').replace('\n', ' ')
    fun join(vararg f: Any) = f.joinToString(F.toString()) { clean(it.toString()) }
    fun split(s: String): List<String> = s.split(F)
    fun joinRows(rows: List<String>) = rows.joinToString(R.toString())
    fun splitRows(s: String): List<String> = if (s.isEmpty()) emptyList() else s.split(R)
}

class Settings(
    var theme: Int = 0,            // 0 sistem, 1 deschis, 2 întunecat
    var sound: Boolean = true,
    var haptics: Boolean = true,
    var level: Int = 1,            // nivel AI implicit 0..3
    var name0: String = "Jucător 1",
    var name1: String = "Jucător 2",
    var aiDelay: Boolean = true,
    var rotateFace: Boolean = true,  // implicit: jocurile fără tablă se întorc spre jucătorul la rând
    var rot: String = ""             // alegeri per joc: "id:1,id:0"
) {
    fun rotFor(id: String): Boolean? = rot.split(",").firstOrNull { it.startsWith("$id:") }?.substringAfter(":")?.let { it == "1" }
    fun setRot(id: String, v: Boolean) { rot = (rot.split(",").filter { it.isNotEmpty() && !it.startsWith("$id:") } + "$id:${if (v) 1 else 0}").joinToString(",") }
    fun encode() = Codec.join(theme, sound, haptics, level, name0, name1, aiDelay, rotateFace, rot)
    companion object {
        fun decode(s: String?): Settings {
            val d = Settings(); if (s.isNullOrEmpty()) return d
            return try { val f = Codec.split(s)
                Settings(f[0].toInt().coerceIn(0, 2), f[1].toBoolean(), f[2].toBoolean(), f[3].toInt().coerceIn(0, 3), f[4].ifBlank { d.name0 }, f[5].ifBlank { d.name1 }, f.getOrNull(6)?.toBoolean() ?: true, f.getOrNull(7)?.toBoolean() ?: true, f.getOrNull(8) ?: "")
            } catch (e: Exception) { d }
        }
    }
}

/** Partidă salvată: se reia prin reluarea mutărilor din starea inițială determinată de [seed]. */
class SaveGame(val id: String, val variant: String, val seed: Long, val mode: Int, val level: Int, val n0: String, val n1: String, val moves: IntArray, val updated: Long) {
    fun encode() = Codec.join(id, variant, seed, mode, level, n0, n1, updated, moves.joinToString(","))
    companion object {
        fun decode(s: String?): SaveGame? {
            if (s.isNullOrEmpty()) return null
            return try { val f = Codec.split(s)
                SaveGame(f[0], f[1], f[2].toLong(), f[3].toInt(), f[4].toInt(), f[5], f[6], if (f[8].isEmpty()) IntArray(0) else f[8].split(",").map { it.toInt() }.toIntArray(), f[7].toLong())
            } catch (e: Exception) { null }
        }
    }
}

/** Statistici per joc. rezultat 0 = a câștigat jucătorul 1 (sau omul), 1 = jucătorul 2 (sau calculatorul), -1 = remiză. */
class GameStat(var played: Int = 0, var w0: Int = 0, var w1: Int = 0, var draws: Int = 0, var vsAiWins: Int = 0, var vsAiPlayed: Int = 0, var seconds: Long = 0) {
    fun encode() = Codec.join(played, w0, w1, draws, vsAiWins, vsAiPlayed, seconds)
    fun add(result: Int, mode: Int, secs: Long) {
        played++; seconds += secs
        when (result) { 0 -> w0++; 1 -> w1++; else -> draws++ }
        if (mode == 0) { vsAiPlayed++; if (result == 0) vsAiWins++ }
    }
    companion object {
        fun decode(s: String?): GameStat { if (s.isNullOrEmpty()) return GameStat(); return try { val f = Codec.split(s); GameStat(f[0].toInt(), f[1].toInt(), f[2].toInt(), f[3].toInt(), f[4].toInt(), f[5].toInt(), f[6].toLong()) } catch (e: Exception) { GameStat() } }
    }
}

class HistoryItem(val time: Long, val id: String, val mode: Int, val level: Int, val result: Int, val n0: String, val n1: String, val moves: Int, val seconds: Long) {
    fun encode() = Codec.join(time, id, mode, level, result, n0, n1, moves, seconds)
    companion object {
        fun decode(s: String): HistoryItem? = try { val f = Codec.split(s); HistoryItem(f[0].toLong(), f[1], f[2].toInt(), f[3].toInt(), f[4].toInt(), f[5], f[6], f[7].toInt(), f[8].toLong()) } catch (e: Exception) { null }
    }
}

object Levels { val names = listOf("Începător", "Mediu", "Avansat", "Expert") }
object Modes { val names = listOf("Contra calculatorului", "Doi jucători, față în față", "Doi jucători, pasând telefonul", "Doi jucători, prin Bluetooth", "Doi jucători, online (internet)") }
