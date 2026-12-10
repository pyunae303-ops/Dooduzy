package com.gangku.dooduzy

import android.app.PendingIntent
import android.content.Context
import android.media.*
import android.os.*
import kotlin.concurrent.thread
import kotlin.math.*

object SoundAndAlertHelper {
    var lastMatchedRoom = ""
    var lastMatchedText = ""
    var lastMatchedSummary = ""
    var lastContentIntent: PendingIntent? = null

    fun playCashRegisterSound(context: Context) {
        try {
            val v = if (Build.VERSION.SDK_INT >= 31) (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 200, 100, 400), -1))
        } catch (_: Exception) {}

        thread {
            try {
                val sr = 44100
                val n = (sr * 0.85).toInt()
                val buf = ShortArray(n)
                for (i in 0 until n) {
                    val t = i.toDouble() / sr
                    var s = 0.0
                    if (t < 0.08) s += exp(-t * 45.0) * (sin(2 * PI * 320 * t) * 0.5 + (Math.random() * 2 - 1) * 0.4)
                    if (t >= 0.12) {
                        val dt = t - 0.12
                        s += exp(-dt * 4.5) * (sin(2 * PI * 1567.98 * dt) * 0.45 + sin(2 * PI * 2093.0 * dt) * 0.35)
                    }
                    buf[i] = (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                }
                val at = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(buf.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
                at.write(buf, 0, buf.size); at.play(); Thread.sleep(950); at.release()
            } catch (_: Exception) {}
        }
    }
}
