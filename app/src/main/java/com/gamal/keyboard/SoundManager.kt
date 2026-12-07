package com.gamal.keyboard

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.media.ToneGenerator

object SoundManager {
    const val PACK_CLASSIC = "classic"
    const val PACK_SOFT = "soft"
    const val PACK_RETRO = "retro"
    const val PACK_CRYSTAL = "crystal"

    enum class Event {
        KEY,
        SPACE,
        BACKSPACE,
        ENTER
    }

    private val packs = linkedMapOf(
        PACK_CLASSIC to intArrayOf(
            ToneGenerator.TONE_PROP_BEEP,
            ToneGenerator.TONE_PROP_BEEP2,
            ToneGenerator.TONE_PROP_NACK,
            ToneGenerator.TONE_PROP_ACK
        ),
        PACK_SOFT to intArrayOf(
            ToneGenerator.TONE_PROP_PROMPT,
            ToneGenerator.TONE_PROP_BEEP,
            ToneGenerator.TONE_PROP_NACK,
            ToneGenerator.TONE_PROP_PROMPT
        ),
        PACK_RETRO to intArrayOf(
            ToneGenerator.TONE_DTMF_1,
            ToneGenerator.TONE_DTMF_3,
            ToneGenerator.TONE_DTMF_7,
            ToneGenerator.TONE_DTMF_9
        ),
        PACK_CRYSTAL to intArrayOf(
            ToneGenerator.TONE_DTMF_2,
            ToneGenerator.TONE_DTMF_4,
            ToneGenerator.TONE_DTMF_6,
            ToneGenerator.TONE_DTMF_8
        )
    )

    @Volatile
    private var toneGenerator: ToneGenerator? = null
    @Volatile
    private var soundPool: SoundPool? = null
    private val extraSounds = mutableMapOf<Pair<String, Event>, Int>()
    private val loadedExtraSounds = mutableSetOf<Int>()

    fun packIds(): List<String> = synchronized(this) {
        val extras = R.raw::class.java.fields.mapNotNull { field ->
            val resourceName = field.name
            if (!resourceName.startsWith("sound_")) return@mapNotNull null
            val suffix = listOf("_key", "_space", "_backspace", "_enter")
                .firstOrNull { resourceName.endsWith(it) } ?: return@mapNotNull null
            resourceName.removePrefix("sound_").removeSuffix(suffix)
        }
        (packs.keys + extras).distinct()
    }

    @Synchronized
    fun play(context: Context, packId: String, event: Event) {
        val extraResource = context.resources.getIdentifier(
            "sound_${packId}_${event.name.lowercase()}",
            "raw",
            context.packageName
        )
        if (extraResource != 0) {
            val pool = soundPool ?: createSoundPool().also { soundPool = it }
            val key = packId to event
            val soundId = extraSounds[key] ?: pool.load(context, extraResource, 1).also {
                extraSounds[key] = it
            }
            if (soundId in loadedExtraSounds) {
                pool.play(soundId, 1f, 1f, 1, 0, 1f)
                return
            }
        }
        val selectedPack = packs[packId] ?: packs.getValue(PACK_CLASSIC)
        val generator = toneGenerator ?: ToneGenerator(AudioManager.STREAM_MUSIC, 80).also {
            toneGenerator = it
        }
        val tone = selectedPack[event.ordinal]
        val duration = if (event == Event.SPACE) 45 else 35
        generator.startTone(tone, duration)
    }

    @Synchronized
    fun release() {
        toneGenerator?.release()
        toneGenerator = null
        soundPool?.release()
        soundPool = null
        extraSounds.clear()
        loadedExtraSounds.clear()
    }

    private fun createSoundPool(): SoundPool =
        SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
            .apply {
                setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) synchronized(this@SoundManager) {
                        loadedExtraSounds.add(sampleId)
                    }
                }
            }
}
