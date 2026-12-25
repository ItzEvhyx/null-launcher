package com.nullos.launcher.core.system.browser

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import com.nullos.launcher.core.domain.model.BrowserApp
import com.nullos.launcher.core.domain.model.MusicApp
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BrowserResolver @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        private val KNOWN_MUSIC_PACKAGES = listOf(
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.apple.android.music",
            "com.soundcloud.android",
            "com.transsion.music",
            "com.boomplay.music",
            "com.amazon.mp3",
            "com.maxmpz.audioplayer",
            "in.krosbits.musicolet",
            "deezer.android.app",
            "com.aspiro.tidal",
            "org.videolan.vlc",
            "com.google.android.youtube",
            "com.netease.cloudmusic",
            "com.tencent.qqmusic",
        )
    }

    fun getInstalledBrowsers(): List<BrowserApp> {
        val pm = context.packageManager
        val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
        val resolved = pm.queryIntentActivities(probe, PackageManager.MATCH_ALL)
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                BrowserApp(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun getInstalledMusicApps(): List<MusicApp> {
        val pm = context.packageManager
        val byPkg = LinkedHashMap<String, MusicApp>()

        // 1. Prioritize popular installed music apps in curated order
        for (pkg in KNOWN_MUSIC_PACKAGES) {
            if (pkg == context.packageName) continue
            val launch = pm.getLaunchIntentForPackage(pkg) ?: continue
            val label = runCatching {
                val appInfo = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(appInfo)?.toString()?.trim().orEmpty()
            }.getOrDefault("").ifBlank {
                launch.resolveActivityInfo(pm, 0)?.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
            }
            byPkg[pkg] = MusicApp(packageName = pkg, label = label)
        }

        // 2. Discover any CATEGORY_APP_MUSIC apps
        val catIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC)
        pm.queryIntentActivities(catIntent, PackageManager.MATCH_ALL).forEach { info ->
            val pkg = info.activityInfo?.packageName ?: return@forEach
            if (pkg == context.packageName || byPkg.containsKey(pkg)) return@forEach
            if (pm.getLaunchIntentForPackage(pkg) == null) return@forEach
            val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
            byPkg[pkg] = MusicApp(packageName = pkg, label = label)
        }

        // 3. Only fall back to generic audio/* VIEW handlers if no dedicated music apps were found
        if (byPkg.isEmpty()) {
            val audioIntent = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("file:///audio.mp3"), "audio/*")
            pm.queryIntentActivities(audioIntent, PackageManager.MATCH_ALL).forEach { info ->
                val pkg = info.activityInfo?.packageName ?: return@forEach
                if (pkg == context.packageName || byPkg.containsKey(pkg)) return@forEach
                if (pm.getLaunchIntentForPackage(pkg) == null) return@forEach
                val label = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0))?.toString()?.trim().orEmpty()
                }.getOrDefault("").ifBlank { info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg } }
                byPkg[pkg] = MusicApp(packageName = pkg, label = label)
            }
        }

        return byPkg.values.toList()
    }

    fun openPackage(packageName: String): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(launch) }.isSuccess
    }

    fun openWebSearch(query: String, browserPackage: String? = null) {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val uri = Uri.parse("https://www.google.com/search?q=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (!browserPackage.isNullOrBlank()) {
                setPackage(browserPackage)
            }
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Intent.ACTION_VIEW, uri).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(fallback) }
        }
    }
}
