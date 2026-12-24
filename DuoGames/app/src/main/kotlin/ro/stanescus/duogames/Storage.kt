package ro.stanescus.duogames

import android.content.Context
import android.content.SharedPreferences

/** Persistență locală (SharedPreferences): setări, favorite, recente, statistici, istoric, salvări automate. */
class Storage(context: Context) {
    private val sp: SharedPreferences = context.getSharedPreferences("duogames", Context.MODE_PRIVATE)

    fun settings(): Settings = Settings.decode(sp.getString("settings", null))
    fun saveSettings(s: Settings) { sp.edit().putString("settings", s.encode()).apply() }

    fun onlineId(): String { var v = sp.getString("on_id", null); if (v.isNullOrEmpty()) { v = randomOnlineId(); sp.edit().putString("on_id", v).apply() }; return v }
    fun onlineName(): String = sp.getString("on_name", null) ?: ""
    fun setOnlineName(n: String) { sp.edit().putString("on_name", n).apply() }
    fun onlineOn(): Boolean = sp.getBoolean("on_on", false)
    fun setOnlineOn(v: Boolean) { sp.edit().putBoolean("on_on", v).apply() }

    fun favorites(): Set<String> = (sp.getString("fav", "") ?: "").split(",").filter { it.isNotEmpty() }.toSet()
    fun setFavorites(f: Set<String>) { sp.edit().putString("fav", f.joinToString(",")).apply() }

    fun recent(): List<String> = (sp.getString("recent", "") ?: "").split(",").filter { it.isNotEmpty() }
    fun pushRecent(id: String): List<String> {
        val l = ArrayList<String>(); l.add(id); for (x in recent()) if (x != id && l.size < 12) l.add(x)
        sp.edit().putString("recent", l.joinToString(",")).apply(); return l
    }

    fun stat(id: String): GameStat = GameStat.decode(sp.getString("stat_$id", null))
    fun record(id: String, result: Int, mode: Int, secs: Long) { val s = stat(id); s.add(result, mode, secs); sp.edit().putString("stat_$id", s.encode()).apply() }
    fun clearStats() { val e = sp.edit(); for (en in Registry.all) e.remove("stat_${en.id}"); e.remove("hist"); e.apply() }

    fun history(): List<HistoryItem> = Codec.splitRows(sp.getString("hist", "") ?: "").mapNotNull { HistoryItem.decode(it) }
    fun addHistory(h: HistoryItem) {
        val rows = ArrayList<String>(); rows.add(h.encode()); for (r in Codec.splitRows(sp.getString("hist", "") ?: "")) if (rows.size < 100) rows.add(r)
        sp.edit().putString("hist", Codec.joinRows(rows)).apply()
    }

    fun save(g: SaveGame) { sp.edit().putString("save_${g.id}", g.encode()).apply() }
    fun loadSave(id: String): SaveGame? = SaveGame.decode(sp.getString("save_$id", null))
    fun deleteSave(id: String) { sp.edit().remove("save_$id").apply() }
    fun saves(): List<SaveGame> = Registry.all.mapNotNull { loadSave(it.id) }.sortedByDescending { it.updated }
    fun clearSaves() { val e = sp.edit(); for (en in Registry.all) e.remove("save_${en.id}"); e.apply() }
}
