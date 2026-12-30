package br.com.appmafalda.dominio

import kotlinx.serialization.Serializable

/** O que o app sabe sobre cada palavra, letra ou pessoa treinada. */
@Serializable
data class Memoria(
    /** 0 = nunca vista; 5 = bem firme. */
    val forca: Int = 0,
    val treinos: Int = 0,
    val sozinha: Int = 0,
    /** Dia (epoch day) em que deve ser relembrada. */
    val proximoDia: Long = 0,
)

/**
 * Repetição espaçada: o que está firme volta cada vez mais tarde,
 * o que está difícil volta logo.
 */
object Revisao {
    const val FORCA_MAXIMA = 5
    private val intervaloEmDias = longArrayOf(0, 1, 2, 4, 8, 16)

    fun atualizar(antes: Memoria, resultado: Resultado, hoje: Long): Memoria {
        val forca = when (resultado) {
            Resultado.ACERTOU -> antes.forca + 1
            Resultado.COM_AJUDA -> antes.forca
            Resultado.ERROU -> antes.forca - 1
        }.coerceIn(1, FORCA_MAXIMA)
        return Memoria(
            forca = forca,
            treinos = antes.treinos + 1,
            sozinha = antes.sozinha + if (resultado == Resultado.ACERTOU) 1 else 0,
            proximoDia = hoje + intervaloEmDias[forca],
        )
    }

    /** Parentes, depois frases (o que ela mais gosta e mais usa), depois o resto. */
    private fun prioridade(chave: String) = when (chave.substringBefore(':')) { "g" -> 0; "f", "c", "v" -> 1; else -> 2 }

    /** Chaves na época de relembrar: por prioridade e, em cada grupo, as mais fracas. */
    fun paraRelembrar(memorias: Map<String, Memoria>, hoje: Long, conhecida: (String) -> Boolean): List<String> =
        memorias.entries
            .filter { it.value.forca > 0 && it.value.proximoDia <= hoje && conhecida(it.key) }
            .sortedWith(compareBy({ prioridade(it.key) }, { it.value.forca }, { it.value.proximoDia }))
            .map { it.key }

    /** Quando nada venceu, relembra as mais fracas. */
    fun maisFracas(memorias: Map<String, Memoria>, conhecida: (String) -> Boolean): List<String> =
        memorias.entries.filter { it.value.forca > 0 && conhecida(it.key) }
            .sortedWith(compareBy({ it.value.forca }, { it.value.proximoDia }))
            .map { it.key }
}
