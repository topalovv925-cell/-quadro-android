package com.quadro.vpn.data.storage

import android.content.Context
import com.quadro.vpn.data.model.AppSettings
import com.quadro.vpn.data.model.AppThemeMode
import com.quadro.vpn.data.model.ServerNode
import org.json.JSONArray
import org.json.JSONObject

class QuadroStorage(context: Context) {

    private val prefs = context.getSharedPreferences("quadro_prefs", Context.MODE_PRIVATE)

    fun saveServers(servers: List<ServerNode>) {
        val array = JSONArray()
        servers.forEach { node ->
            val obj = JSONObject().apply {
                put("id", node.id)
                put("providerId", node.providerId)
                put("name", node.name)
                put("flag", node.flag)
                put("protocol", node.protocol)
                put("transport", node.transport)
                put("security", node.security)
                put("rawUrl", node.rawUrl)
                put("tag", node.tag)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_SERVERS, array.toString()).apply()
    }

    fun loadServers(): List<ServerNode> {
        val raw = prefs.getString(KEY_SERVERS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val list = mutableListOf<ServerNode>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    ServerNode(
                        id = obj.getString("id"),
                        providerId = obj.optString("providerId", "manual"),
                        name = obj.optString("name", "Server"),
                        flag = obj.optString("flag", "🌐"),
                        protocol = obj.optString("protocol", "VLESS"),
                        transport = obj.optString("transport", ""),
                        security = obj.optString("security", ""),
                        rawUrl = obj.getString("rawUrl"),
                        tag = obj.optString("tag", "")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSelectedServerId(id: String?) {
        prefs.edit().putString(KEY_SELECTED_SERVER, id).apply()
    }

    fun loadSelectedServerId(): String? = prefs.getString(KEY_SELECTED_SERVER, null)

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putBoolean(KEY_AMOLED, settings.amoledBlack)
            .putBoolean(KEY_KILL_SWITCH, settings.killSwitch)
            .putBoolean(KEY_ALLOW_LAN, settings.allowLan)
            .putBoolean(KEY_HOTSPOT, settings.hotspotEnabled)
            .putBoolean(KEY_MUX, settings.muxEnabled)
            .putBoolean(KEY_BLOCK_UDP, settings.blockUdp)
            .putBoolean(KEY_ROUTE_ONLY, settings.routeOnly)
            .apply()
    }

    fun loadSettings(): AppSettings {
        val themeName = prefs.getString(KEY_THEME, AppThemeMode.OBSIDIAN_GOLD.name)
        val themeMode = try {
            AppThemeMode.valueOf(themeName ?: AppThemeMode.OBSIDIAN_GOLD.name)
        } catch (_: Exception) {
            AppThemeMode.OBSIDIAN_GOLD
        }
        return AppSettings(
            themeMode = themeMode,
            amoledBlack = prefs.getBoolean(KEY_AMOLED, false),
            killSwitch = prefs.getBoolean(KEY_KILL_SWITCH, false),
            allowLan = prefs.getBoolean(KEY_ALLOW_LAN, true),
            hotspotEnabled = prefs.getBoolean(KEY_HOTSPOT, false),
            muxEnabled = prefs.getBoolean(KEY_MUX, false),
            blockUdp = prefs.getBoolean(KEY_BLOCK_UDP, false),
            routeOnly = prefs.getBoolean(KEY_ROUTE_ONLY, true)
        )
    }

    companion object {
        private const val KEY_SERVERS = "servers_json"
        private const val KEY_SELECTED_SERVER = "selected_server_id"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_AMOLED = "amoled_black"
        private const val KEY_KILL_SWITCH = "kill_switch"
        private const val KEY_ALLOW_LAN = "allow_lan"
        private const val KEY_HOTSPOT = "hotspot_enabled"
        private const val KEY_MUX = "mux_enabled"
        private const val KEY_BLOCK_UDP = "block_udp"
        private const val KEY_ROUTE_ONLY = "route_only"
    }
}
