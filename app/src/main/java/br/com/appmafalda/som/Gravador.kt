package br.com.appmafalda.som

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

/** Grava trechos curtos de voz, só no tablet. */
class Gravador(private val contexto: Context) {
    private var gravador: MediaRecorder? = null
    private var destino: File? = null

    fun comecar(arquivo: File): Boolean {
        parar()
        @Suppress("DEPRECATION")
        val g = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(contexto) else MediaRecorder()
        return try {
            g.setAudioSource(MediaRecorder.AudioSource.MIC)
            g.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            g.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            g.setAudioSamplingRate(44_100)
            g.setAudioEncodingBitRate(96_000)
            g.setMaxDuration(12_000)
            g.setOutputFile(arquivo.path)
            g.prepare()
            g.start()
            gravador = g
            destino = arquivo
            true
        } catch (e: Exception) {
            Log.w("Mafalda", "Não consegui gravar", e)
            g.release()
            arquivo.delete()
            false
        }
    }

    /** Devolve o arquivo gravado, ou null se não houve gravação aproveitável. */
    fun parar(): File? {
        val g = gravador ?: return null
        val arquivo = destino
        gravador = null
        destino = null
        return try {
            g.stop()
            arquivo
        } catch (e: RuntimeException) {
            // Parar logo depois de começar não gera áudio válido.
            arquivo?.delete()
            null
        } finally {
            g.release()
        }
    }
}
