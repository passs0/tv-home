package com.tvhome.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ContinueSyncReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "com.tvhome.app.UPDATE_CONTINUE") return
        val pkg = intent.getStringExtra("packageName")?.takeIf { it.isNotEmpty() } ?: return
        val title = intent.getStringExtra("title")?.takeIf { it.isNotEmpty() } ?: return
        val subtitle = intent.getStringExtra("subtitle") ?: ""
        val artUrl = intent.getStringExtra("artUrl") ?: ""
        val intentUri = intent.getStringExtra("intentUri") ?: ""

        val prefs = context.getSharedPreferences("apple_tv_launcher_prefs", Context.MODE_PRIVATE)
        val safeTitle = title.replace("|", " ").replace("\n", " ").trim()
        val safeSub = subtitle.replace("|", " ").replace("\n", " ").trim()
        val existing = prefs.getString("cached_cw_list", "") ?: ""
        val baseTitle = safeTitle.substringBefore(" · ").trim()
        val entries = existing.split("\n").filter { line ->
            if (line.isBlank()) return@filter false
            val p = line.split("|")
            if (p.size < 2 || p[0] != pkg) return@filter true
            if (pkg == "com.tvmedia.app") {
                !p[1].substringBefore(" · ").trim().equals(baseTitle, ignoreCase = true)
            } else {
                !p[1].equals(safeTitle, ignoreCase = true)
            }
        }.toMutableList()
        entries.add(0, "$pkg|$safeTitle|$safeSub|false")
        val ed = prefs.edit()
            .putString("cached_cw_list", entries.take(6).joinToString("\n"))
            .putLong("cached_cw_ts_${pkg}_${safeTitle.hashCode()}", System.currentTimeMillis())
        if (artUrl.isNotEmpty()) {
            val prevArt = prefs.getString("cached_cw_art_${pkg}_${safeTitle.hashCode()}", null)
            if (prevArt != artUrl) {
                val safe = safeTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(60)
                val dir = java.io.File(context.cacheDir, "cw_posters")
                java.io.File(dir, "${safe}_hd.jpg").delete()
                java.io.File(dir, "$safe.jpg").delete()
            }
            ed.putString("cached_cw_art_${pkg}_${safeTitle.hashCode()}", artUrl)
        }
        if (intentUri.isNotEmpty()) {
            ed.putString("cached_cw_intent_${pkg}_${safeTitle.hashCode()}", intentUri)
        }
        ed.apply()
    }
}
