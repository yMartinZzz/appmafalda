package br.com.appmafalda.som

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import br.com.appmafalda.R
import br.com.appmafalda.dominio.Fala
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

/**
 * Fala com a voz em português do Brasil instalada no tablet (funciona sem internet)
 * e toca as gravações da família.
 */
class VozDoTablet(private val contexto: Context) : Falante {
    override val estado = MutableStateFlow(EstadoDaVoz.CARREGANDO)
    override var velocidade = 0.8f

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var trabalho: Job? = null
    private val umaPorVez = Mutex()
    private val esperando = ConcurrentHashMap<String, CancellableContinuation<Unit>>()
    private val contador = AtomicInteger()
    private var tts: TextToSpeech? = null

    private val audio = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val efeitos = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(audio).build()
    private val sons = mapOf(
        Efeito.ACERTO to efeitos.load(contexto, R.raw.acerto, 1),
        Efeito.CONCLUIU to efeitos.load(contexto, R.raw.concluiu, 1),
    )

    init {
        verificar()
    }

    /** (Re)liga o motor de voz. Chamado de novo quando a família volta das configurações do Android. */
    override fun verificar() {
        if (estado.value == EstadoDaVoz.PRONTA) return
        tts?.shutdown()
        tts = TextToSpeech(contexto) { situacao -> escopo.launch { configurar(situacao) } }
    }

    private fun configurar(situacao: Int) {
        val motor = tts
        if (motor == null || situacao != TextToSpeech.SUCCESS) {
            estado.value = EstadoDaVoz.SEM_PORTUGUES
            return
        }
        val brasil = Locale.forLanguageTag("pt-BR")
        val suporte = motor.setLanguage(brasil)
        if (suporte < TextToSpeech.LANG_COUNTRY_AVAILABLE) {
            estado.value = EstadoDaVoz.SEM_PORTUGUES
            return
        }
        melhorVoz(motor)?.let { motor.voice = it }
        motor.setAudioAttributes(audio)
        motor.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String) = Unit
            override fun onDone(id: String) = terminou(id)

            @Deprecated("Deprecated in Java")
            override fun onError(id: String) = terminou(id)
            override fun onError(id: String, codigo: Int) = terminou(id)
            override fun onStop(id: String, interrompida: Boolean) = terminou(id)
        })
        estado.value = EstadoDaVoz.PRONTA
    }

    /** A melhor voz brasileira que já está no aparelho; nunca uma que dependa de internet. */
    private fun melhorVoz(motor: TextToSpeech): Voice? = try {
        motor.voices.orEmpty()
            .filter { it.locale.language == "pt" || it.locale.language == "por" }
            .filter { it.locale.country == "BR" || it.locale.country == "BRA" }
            .filter { !it.isNetworkConnectionRequired && TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty() }
            .maxByOrNull { it.quality }
    } catch (e: Exception) {
        Log.w("Mafalda", "Motor de voz não listou as vozes", e)
        null
    }

    private fun terminou(id: String) {
        esperando.remove(id)?.let { if (it.isActive) it.resume(Unit) }
    }

    override fun falar(falas: List<Fala>) {
        trabalho?.cancel()
        trabalho = escopo.launch { dizer(falas) }
    }

    override suspend fun dizer(falas: List<Fala>) = umaPorVez.withLock {
        for (f in falas) when (f) {
            is Fala.Pausa -> delay(f.ms)
            is Fala.Texto -> texto(f)
            is Fala.Gravacao -> if (!gravacao(f.caminho)) texto(Fala.Texto(f.alternativa))
        }
    }

    private suspend fun texto(f: Fala.Texto) {
        // Se a voz ainda está ligando, espera um pouco em vez de ficar muda.
        withTimeoutOrNull(4_000) { while (estado.value == EstadoDaVoz.CARREGANDO) delay(50) }
        val motor = tts ?: return
        if (estado.value != EstadoDaVoz.PRONTA) return
        motor.setSpeechRate(if (f.lenta) velocidade * 0.75f else velocidade)
        val limite = 4_000L + f.texto.length * 250L
        withTimeoutOrNull(limite) {
            suspendCancellableCoroutine { c ->
                val id = "f${contador.incrementAndGet()}"
                esperando[id] = c
                c.invokeOnCancellation { esperando.remove(id); motor.stop() }
                if (motor.speak(f.texto, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) terminou(id)
            }
        }
        delay(120)
    }

    private suspend fun gravacao(caminho: String): Boolean {
        if (!File(caminho).exists()) return false
        val tocador = MediaPlayer()
        return try {
            tocador.setAudioAttributes(audio)
            tocador.setDataSource(caminho)
            tocador.prepare()
            withTimeoutOrNull(15_000) {
                suspendCancellableCoroutine { c ->
                    tocador.setOnCompletionListener { if (c.isActive) c.resume(Unit) }
                    tocador.setOnErrorListener { _, _, _ -> if (c.isActive) c.resume(Unit); true }
                    tocador.start()
                }
            }
            true
        } catch (e: java.io.IOException) {
            Log.w("Mafalda", "Gravação não tocou", e)
            false
        } finally {
            tocador.release()
        }
    }

    override fun efeito(efeito: Efeito) {
        efeitos.play(sons.getValue(efeito), .55f, .55f, 1, 0, 1f)
    }

    override fun calar() {
        trabalho?.cancel()
        tts?.stop()
    }

    override fun encerrar() {
        escopo.cancel()
        tts?.shutdown()
        tts = null
        efeitos.release()
    }
}
