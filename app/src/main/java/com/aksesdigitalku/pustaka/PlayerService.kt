package com.aksesdigitalku.pustaka

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.session.*
import android.os.*

class PlayerService : Service() {
    private lateinit var session: MediaSession
    private lateinit var wake: PowerManager.WakeLock

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("play", "Pemutaran", NotificationManager.IMPORTANCE_LOW))
        session = MediaSession(this, "pustaka")
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() = Player.resume()
            override fun onPause() = Player.pause()
            override fun onSkipToNext() = Player.step(1)
            override fun onSkipToPrevious() = Player.step(-1)
        })
        session.isActive = true
        wake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pustaka:play")
        wake.setReferenceCounted(false)
        Player.onChange = { update() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, id: Int): Int {
        when (intent?.action) {
            "toggle" -> if (Player.playing) Player.pause() else Player.resume()
            "next" -> Player.step(1)
            "prev" -> Player.step(-1)
        }
        val n = notification()
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(1, n)
        update()
        return START_NOT_STICKY
    }

    private fun action(name: String, icon: Int, label: String) = Notification.Action.Builder(
        android.graphics.drawable.Icon.createWithResource(this, icon), label,
        PendingIntent.getService(this, name.hashCode(),
            Intent(this, PlayerService::class.java).setAction(name), PendingIntent.FLAG_IMMUTABLE)
    ).build()

    private fun notification(): Notification {
        val p = Player.playing
        return Notification.Builder(this, "play")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Pustaka Suara")
            .setContentText("Aksesdigitalku")
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(PendingIntent.getActivity(this, 0,
                Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .addAction(action("prev", android.R.drawable.ic_media_previous, "Mundur"))
            .addAction(action("toggle",
                if (p) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (p) "Jeda" else "Putar"))
            .addAction(action("next", android.R.drawable.ic_media_next, "Maju"))
            .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken)
                .setShowActionsInCompactView(0, 1, 2))
            .build()
    }

    private fun update() {
        val p = Player.playing
        if (p) wake.acquire(4 * 60 * 60 * 1000L) else if (wake.isHeld) wake.release()
        session.setPlaybackState(PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
                PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or
                PlaybackState.ACTION_SKIP_TO_PREVIOUS)
            .setState(if (p) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f).build())
        getSystemService(NotificationManager::class.java).notify(1, notification())
    }

    override fun onDestroy() {
        Player.onChange = {}
        Player.pause()
        if (wake.isHeld) wake.release()
        session.release()
        super.onDestroy()
    }
}
