package br.com.appmafalda.som

import br.com.appmafalda.dominio.Fala
import kotlinx.coroutines.flow.StateFlow

enum class Efeito { ACERTO, CONCLUIU }

enum class EstadoDaVoz { CARREGANDO, PRONTA, SEM_PORTUGUES }

/** A voz do app. Uma interface, para os testes rodarem sem som. */
interface Falante {
    val estado: StateFlow<EstadoDaVoz>
    var velocidade: Float

    /** Fala e volta na hora. O que estava sendo dito é interrompido. */
    fun falar(falas: List<Fala>)

    /** Fala e só volta quando terminar. */
    suspend fun dizer(falas: List<Fala>)
    fun efeito(efeito: Efeito)
    fun calar()
    fun verificar()
    fun encerrar()
}

fun Falante.falar(vararg textos: String) = falar(textos.map { Fala.Texto(it) })
