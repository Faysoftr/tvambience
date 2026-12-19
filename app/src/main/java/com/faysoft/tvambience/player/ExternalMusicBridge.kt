package com.faysoft.tvambience.player

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import com.faysoft.tvambience.data.model.AudioMode

enum class ExternalMusicApp(
    val packageCandidates: List<String>,
    val playStorePackage: String
) {
    SPOTIFY(
        packageCandidates = listOf("com.spotify.tv.android", "com.spotify.music"),
        playStorePackage = "com.spotify.tv.android"
    ),
    YOUTUBE_MUSIC(
        packageCandidates = listOf(
            "com.google.android.apps.youtube.music",
            "com.google.android.youtube.tvmusic",
            "com.google.android.youtube.tv"
        ),
        playStorePackage = "com.google.android.youtube.tv"
    )
}

object ExternalMusicBridge {

    fun resolveTargetModeForExternalMusic(hasAmbience: Boolean): AudioMode =
        if (hasAmbience) AudioMode.AMBIENCE_ONLY else AudioMode.SILENT

    fun launchApp(context: Context, app: ExternalMusicApp): Boolean {
        val pm = context.packageManager
        for (pkg in app.packageCandidates) {
            val launchIntent = pm.getLeanbackLaunchIntentForPackage(pkg)
                ?: pm.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                return runCatching {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    true
                }.getOrDefault(false)
            }
        }
        return runCatching {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=${app.playStorePackage}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(marketIntent)
            true
        }.recoverCatching {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=${app.playStorePackage}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(webIntent)
            true
        }.getOrDefault(false)
    }

    fun dispatchMediaKey(context: Context, keyCode: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val now = SystemClock.uptimeMillis()
        runCatching {
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }
}
