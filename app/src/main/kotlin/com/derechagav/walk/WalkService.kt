package com.derechagav.walk

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.content.ContextCompat

class WalkService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY

    companion object {
        const val ACTION_START = "com.derechagav.walk.START"
        const val ACTION_END = "com.derechagav.walk.END"

        fun startIntent(context: Context) = Intent(context, WalkService::class.java).setAction(ACTION_START)

        fun endIntent(context: Context) = Intent(context, WalkService::class.java).setAction(ACTION_END)

        fun start(context: Context) = ContextCompat.startForegroundService(context, startIntent(context))

        fun end(context: Context) {
            context.startService(endIntent(context))
        }
    }
}
