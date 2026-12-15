package com.kora.app.services

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import android.util.LruCache
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/** Opción de voz para el selector de Configuración. */
data class VoiceOption(val id: String, val label: String)

/**
 * Síntesis de voz de Kora.
 *
 * Voz principal: Piper (red neuronal, offline) `es_ES-sharvard-medium` con dos hablantes,
 * hombre y mujer, ejecutada con sherpa-onnx. Si el modelo no carga, se usa el TTS nativo de
 * Android (español) como respaldo. El selector ofrece solo las dos voces Piper.
 */
object KoraTts {

    const val PIPER_MALE = "piper:0"
    const val PIPER_FEMALE = "piper:1"
    private const val PIPER_DIR = "piper"
    private const val PIPER_MODEL = "es_ES-sharvard-medium.onnx"
    private const val DATA_VERSION = "2" // 2: solo el diccionario de español
    private const val TAG = "KoraTts"

    private var appContext: Context? = null

    // --- TTS nativo de Android (respaldo y voces del sistema) ---
    private var tts: TextToSpeech? = null
    private var initialized = false
    private var defaultVoice: Voice? = null

    // --- Piper ---
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "kora-piper").apply { isDaemon = true } }
    private val requestId = AtomicInteger()
    private var piper: OfflineTts? = null
    private var piperFailed = false
    private var track: AudioTrack? = null
    private val cache = LruCache<String, FloatArray>(32)

    private var selectedVoiceName: String = ""

    fun ensure(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
            worker.execute { loadPiper() }
        }
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("es")
                tts?.setSpeechRate(0.9f)
                tts?.setPitch(1.1f)
                defaultVoice = tts?.voice
                initialized = true
                applySelectedVoice()
            }
        }
    }

    /** Voces en español del sistema (sin conexión). */
    fun voices(): List<Voice> = try {
        tts?.voices
            ?.filter { it.locale.language.startsWith("es") && !it.isNetworkConnectionRequired }
            ?.sortedBy { it.name }
            ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    /** Voces disponibles para elegir: por ahora solo las dos de Kora (mujer y hombre). */
    fun options(): List<VoiceOption> = listOf(
        VoiceOption(PIPER_FEMALE, "Kora · mujer (voz natural)"),
        VoiceOption(PIPER_MALE, "Kora · hombre (voz natural)"),
    )

    /** Etiqueta de la voz activa (vacío = voz natural mujer por defecto). */
    fun labelFor(id: String): String? = options().firstOrNull { it.id == id }?.label

    fun selectedVoice(): String = selectedVoiceName

    /** `name` vacío = voz automática (Piper mujer si está disponible). */
    fun setVoice(name: String) {
        selectedVoiceName = name
        applySelectedVoice()
    }

    private fun applySelectedVoice() {
        val engine = tts ?: return
        if (!initialized) return
        if (selectedVoiceName.isBlank() || selectedVoiceName.startsWith("piper:")) {
            engine.voice = defaultVoice
            return
        }
        val match = voices().firstOrNull { it.name == selectedVoiceName }
        if (match != null) {
            engine.voice = match
        }
    }

    fun speak(text: String) {
        val phrase = text.trim()
        if (phrase.isEmpty()) return
        val id = requestId.incrementAndGet()
        stopPlayback()
        tts?.stop()

        val voiceId = selectedVoiceName.ifBlank { PIPER_FEMALE }
        if (voiceId.startsWith("piper:") && !piperFailed && appContext != null) {
            val speaker = if (voiceId == PIPER_MALE) 0 else 1
            worker.execute {
                // Un error aquí no debe cerrar la app: se intenta con la voz del sistema
                try {
                    speakWithPiper(id, phrase, speaker)
                } catch (t: Throwable) {
                    Log.w(TAG, "Falló la voz Piper; se usa la del sistema", t)
                    speakWithSystem(phrase)
                }
            }
        } else {
            speakWithSystem(phrase)
        }
    }

    private fun speakWithSystem(text: String) {
        if (!initialized) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kora-card")
    }

    // ---------- Piper ----------

    /** Corre en el hilo `worker`. */
    private fun loadPiper() {
        val ctx = appContext ?: return
        if (piper != null || piperFailed) return
        try {
            val dataDir = copyEspeakData(ctx)
            val vits = OfflineTtsVitsModelConfig(
                model = "$PIPER_DIR/$PIPER_MODEL",
                tokens = "$PIPER_DIR/tokens.txt",
                dataDir = dataDir.absolutePath,
            )
            val config = OfflineTtsConfig(
                model = OfflineTtsModelConfig(vits = vits, numThreads = 2, debug = false, provider = "cpu"),
            )
            piper = OfflineTts(ctx.assets, config)
            Log.d(TAG, "Voz Piper cargada (${piper?.numSpeakers()} hablantes, ${piper?.sampleRate()} Hz)")
        } catch (t: Throwable) {
            piperFailed = true
            Log.w(TAG, "No se pudo cargar la voz Piper; se usa la voz del sistema", t)
        }
    }

    /** espeak-ng necesita una carpeta real en disco: se copia desde assets una sola vez. */
    private fun copyEspeakData(ctx: Context): File {
        val target = File(ctx.filesDir, "$PIPER_DIR/espeak-ng-data")
        val marker = File(ctx.filesDir, "$PIPER_DIR/espeak-ng-data.ok")
        if (marker.exists() && marker.readText() == DATA_VERSION) return target
        target.deleteRecursively()
        copyAssetDir(ctx, "$PIPER_DIR/espeak-ng-data", target)
        marker.writeText(DATA_VERSION)
        return target
    }

    private fun copyAssetDir(ctx: Context, assetPath: String, dest: File) {
        val children = ctx.assets.list(assetPath) ?: emptyArray()
        if (children.isEmpty()) {
            dest.parentFile?.mkdirs()
            ctx.assets.open(assetPath).use { input -> dest.outputStream().use { input.copyTo(it) } }
            return
        }
        dest.mkdirs()
        children.forEach { copyAssetDir(ctx, "$assetPath/$it", File(dest, it)) }
    }

    /** Corre en el hilo `worker`. */
    private fun speakWithPiper(id: Int, text: String, speaker: Int) {
        if (id != requestId.get()) return
        if (piper == null) loadPiper()
        val engine = piper
        if (engine == null) {
            speakWithSystem(text)
            return
        }
        val key = "$speaker|$text"
        val samples = cache.get(key) ?: try {
            val started = System.currentTimeMillis()
            engine.generateWithConfig(
                text,
                GenerationConfig(sid = speaker, speed = 0.95f, silenceScale = 0.15f),
            ).samples.also {
                cache.put(key, it)
                Log.d(TAG, "Piper generó \"$text\" (voz $speaker): ${it.size} muestras en ${System.currentTimeMillis() - started} ms")
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Piper falló al generar el audio", t)
            speakWithSystem(text)
            return
        }
        if (id != requestId.get() || samples.isEmpty()) return
        // A veces Android no entrega la salida de audio a tiempo (p. ej. justo al volver a la app):
        // se reintenta una vez y, si sigue fallando, habla la voz del sistema.
        for (attempt in 1..2) {
            try {
                play(samples, engine.sampleRate())
                return
            } catch (t: Throwable) {
                Log.w(TAG, "No se pudo reproducir el audio (intento $attempt)", t)
                if (id != requestId.get()) return
                Thread.sleep(150)
            }
        }
        speakWithSystem(text)
    }

    private fun play(samples: FloatArray, sampleRate: Int) {
        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(samples.size * 4)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            // En modo estático el estado es NO_STATIC_DATA hasta escribir las muestras
            check(audioTrack.state != AudioTrack.STATE_UNINITIALIZED) { "AudioTrack sin inicializar" }
            audioTrack.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING)
            check(audioTrack.state == AudioTrack.STATE_INITIALIZED) { "AudioTrack sin datos" }
            synchronized(this) {
                releaseTrack()
                track = audioTrack
            }
            audioTrack.play()
        } catch (t: Throwable) {
            synchronized(this) { if (track === audioTrack) track = null }
            runCatching { audioTrack.release() }
            throw t
        }
    }

    @Synchronized
    private fun stopPlayback() = releaseTrack()

    private fun releaseTrack() {
        track?.let {
            runCatching { it.stop() }
            it.release()
        }
        track = null
    }

    fun shutdown() {
        requestId.incrementAndGet()
        stopPlayback()
        tts?.stop()
        tts?.shutdown()
        tts = null
        initialized = false
    }
}
