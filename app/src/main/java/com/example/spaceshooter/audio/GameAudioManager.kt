package com.example.spaceshooter.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundEffect {
    LASER,
    RAIL_LASER,
    EXPLOSION_SMALL,
    EXPLOSION_BOSS,
    POWERUP,
    SHIELD_HIT,
    SHIELD_BREAK,
    HULL_HIT,
    EMP_WAVE,
    BOSS_WARNING,
    LEVEL_CLEAR,
    MENU_CLICK
}

/**
 * Self-contained procedural arcade audio engine using SoundPool for zero-latency SFX
 * and an AudioTrack synth pad/bass loop for background music with independent volume controls.
 */
class GameAudioManager(private val context: Context) {

    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<SoundEffect, Int>()
    private var musicTrack: AudioTrack? = null
    private var musicThread: Thread? = null
    @Volatile private var isReleased = false
    @Volatile private var isMusicPlaying = false
    @Volatile private var musicVolume = 0.65f
    @Volatile private var sfxVolume = 0.85f
    private var lastLaserSoundMs = 0L

    fun initialize() {
        if (soundPool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val pool = SoundPool.Builder()
            .setMaxStreams(10)
            .setAudioAttributes(attrs)
            .build()
        soundPool = pool

        runCatching {
            val cacheDir = File(context.cacheDir, "synth_sfx").apply { mkdirs() }
            SoundEffect.entries.forEach { effect ->
                val wavFile = File(cacheDir, "${effect.name.lowercase()}.wav")
                if (!wavFile.exists()) {
                    writeWav(wavFile, synthesizeSfx(effect))
                }
                val id = pool.load(wavFile.absolutePath, 1)
                soundIds[effect] = id
            }
        }
    }

    fun setVolumes(music: Float, sfx: Float) {
        musicVolume = music.coerceIn(0f, 1f)
        sfxVolume = sfx.coerceIn(0f, 1f)
        runCatching {
            musicTrack?.setVolume(musicVolume * 0.35f)
        }
    }

    fun playSfx(effect: SoundEffect) {
        val vol = sfxVolume
        if (vol <= 0.01f || isReleased) return
        if (effect == SoundEffect.LASER || effect == SoundEffect.RAIL_LASER) {
            val now = System.currentTimeMillis()
            if (now - lastLaserSoundMs < 75L) return
            lastLaserSoundMs = now
        }
        val pool = soundPool ?: return
        val id = soundIds[effect] ?: return
        val rate = if (effect == SoundEffect.LASER) 0.96f + (System.nanoTime() % 9) * 0.01f else 1f
        pool.play(id, vol * 0.65f, vol * 0.65f, 1, 0, rate)
    }

    fun startMusic() {
        if (isReleased || isMusicPlaying) return
        isMusicPlaying = true
        musicThread = Thread({
            val sampleRate = 22050
            val loopSamples = synthesizeSpaceMusicLoop(sampleRate)
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(sampleRate / 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@Thread

            musicTrack = track
            runCatching {
                track.setVolume(musicVolume * 0.35f)
                track.play()
                var offset = 0
                val chunkSize = 2048
                while (isMusicPlaying && !isReleased) {
                    val remaining = loopSamples.size - offset
                    val toWrite = minOf(chunkSize, remaining)
                    val written = track.write(loopSamples, offset, toWrite)
                    if (written <= 0) break
                    offset += written
                    if (offset >= loopSamples.size) offset = 0
                }
            }
            runCatching {
                track.stop()
                track.release()
            }
            if (musicTrack === track) musicTrack = null
        }, "SpaceMusicThread").apply {
            isDaemon = true
            start()
        }
    }

    fun pauseMusic() {
        isMusicPlaying = false
        musicThread?.interrupt()
        musicThread = null
    }

    fun resumeMusic() {
        if (!isReleased) startMusic()
    }

    fun release() {
        isReleased = true
        pauseMusic()
        soundPool?.release()
        soundPool = null
        soundIds.clear()
    }

    private fun synthesizeSfx(effect: SoundEffect): ShortArray {
        val sr = 22050
        return when (effect) {
            SoundEffect.LASER -> genSamples(sr, 0.09f) { t, n ->
                val f = 980.0 - 650.0 * n
                sin(2.0 * PI * f * t) * exp(-t * 28.0) * 0.45
            }
            SoundEffect.RAIL_LASER -> genSamples(sr, 0.14f) { t, n ->
                val f = 1320.0 - 780.0 * n
                (sin(2.0 * PI * f * t) + 0.4 * sin(4.0 * PI * f * t)) * exp(-t * 18.0) * 0.42
            }
            SoundEffect.EXPLOSION_SMALL -> genSamples(sr, 0.24f) { t, _ ->
                val noise = ((sin(t * 9137.0) * 43758.5453) % 1.0)
                val rumble = sin(2.0 * PI * 95.0 * t)
                (noise * 0.65 + rumble * 0.5) * exp(-t * 11.0) * 0.65
            }
            SoundEffect.EXPLOSION_BOSS -> genSamples(sr, 0.65f) { t, _ ->
                val noise = ((sin(t * 7823.0) * 32419.17) % 1.0)
                val sub = sin(2.0 * PI * 62.0 * t)
                (noise * 0.6 + sub * 0.65) * exp(-t * 4.2) * 0.8
            }
            SoundEffect.POWERUP -> genSamples(sr, 0.28f) { t, n ->
                val step = when {
                    n < 0.33 -> 523.25
                    n < 0.66 -> 659.25
                    else -> 783.99
                }
                sin(2.0 * PI * step * t) * exp(-t * 5.0) * 0.55
            }
            SoundEffect.SHIELD_HIT -> genSamples(sr, 0.14f) { t, _ ->
                sin(2.0 * PI * 420.0 * t) * sin(2.0 * PI * 180.0 * t) * exp(-t * 18.0) * 0.55
            }
            SoundEffect.SHIELD_BREAK -> genSamples(sr, 0.32f) { t, n ->
                val f = 540.0 - 410.0 * n
                sin(2.0 * PI * f * t) * exp(-t * 8.0) * 0.65
            }
            SoundEffect.HULL_HIT -> genSamples(sr, 0.18f) { t, _ ->
                val noise = ((sin(t * 5123.0) * 19234.5) % 1.0)
                (sin(2.0 * PI * 120.0 * t) * 0.6 + noise * 0.5) * exp(-t * 14.0) * 0.65
            }
            SoundEffect.EMP_WAVE -> genSamples(sr, 0.42f) { t, n ->
                val f = 180.0 + 720.0 * (1.0 - n)
                sin(2.0 * PI * f * t) * exp(-t * 6.0) * 0.7
            }
            SoundEffect.BOSS_WARNING -> genSamples(sr, 0.55f) { t, _ ->
                val pulse = if (((t * 5.0).toInt() % 2) == 0) 320.0 else 240.0
                sin(2.0 * PI * pulse * t) * 0.55
            }
            SoundEffect.LEVEL_CLEAR -> genSamples(sr, 0.52f) { t, n ->
                val freq = when {
                    n < 0.25 -> 523.25
                    n < 0.50 -> 659.25
                    n < 0.75 -> 783.99
                    else -> 1046.5
                }
                sin(2.0 * PI * freq * t) * exp(-t * 3.0) * 0.55
            }
            SoundEffect.MENU_CLICK -> genSamples(sr, 0.045f) { t, _ ->
                sin(2.0 * PI * 840.0 * t) * exp(-t * 55.0) * 0.4
            }
        }
    }

    private fun synthesizeSpaceMusicLoop(sampleRate: Int): ShortArray {
        val durationSec = 4.0f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        // Driving 4-bar minor synth bass + cosmic pad
        val bassNotes = doubleArrayOf(110.0, 110.0, 130.81, 146.83, 98.0, 98.0, 130.81, 123.47)
        val arpNotes = doubleArrayOf(440.0, 523.25, 659.25, 523.25, 392.0, 493.88, 587.33, 493.88)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val step = ((t / durationSec) * bassNotes.size).toInt().coerceIn(0, bassNotes.lastIndex)
            val stepLocalT = t - (step * (durationSec / bassNotes.size))
            val bassEnv = exp(-stepLocalT * 4.5)
            val bass = sin(2.0 * PI * bassNotes[step] * t) * bassEnv * 0.35
            val arp = sin(2.0 * PI * arpNotes[step] * t) * exp(-stepLocalT * 6.5) * 0.16
            val pad = (sin(2.0 * PI * 220.0 * t) + sin(2.0 * PI * 329.63 * t)) * 0.08
            val sample = (bass + arp + pad).coerceIn(-0.95, 0.95)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private inline fun genSamples(
        sampleRate: Int,
        durationSec: Float,
        fn: (t: Double, norm: Double) -> Double
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val n = i.toDouble() / count
            val v = fn(t, n).coerceIn(-0.98, 0.98)
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun writeWav(file: File, pcm: ShortArray) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(22050)
            putInt(22050 * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
        }
        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            val bytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            for (s in pcm) bytes.putShort(s)
            fos.write(bytes.array())
        }
    }
}
