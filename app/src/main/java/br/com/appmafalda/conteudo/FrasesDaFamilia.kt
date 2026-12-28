package br.com.appmafalda.conteudo

import br.com.appmafalda.dominio.Conteudo
import br.com.appmafalda.dominio.Conversa
import br.com.appmafalda.dominio.Frase
import br.com.appmafalda.dominio.Licao
import br.com.appmafalda.dominio.Modulo
import br.com.appmafalda.dominio.Sequencia
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Treinos escritos pela família em assets/privado/frases.json: histórias, costumes e fé são
 * pessoais demais para um repositório público. Formato em docs/FAMILIA.md.
 */
object FrasesDaFamilia {
    @Serializable
    private data class Arquivo(val modulos: List<ModuloEscrito>)

    @Serializable
    private data class ModuloEscrito(
        val id: String, val titulo: String, val figura: String, val depoisDe: String? = null, val licoes: List<LicaoEscrita>,
    )

    /** Preencher só um: frases, conversas ou falarJunto. */
    @Serializable
    private data class LicaoEscrita(
        val titulo: String,
        val figura: String,
        val frases: List<Frase> = emptyList(),
        val conversas: List<Conversa> = emptyList(),
        val falarJunto: List<String> = emptyList(),
    )

    private val json = Json { ignoreUnknownKeys = true }

    fun ler(texto: String): List<Extra> = json.decodeFromString(Arquivo.serializer(), texto).modulos.map { m ->
        Extra(
            m.depoisDe,
            Modulo(m.id, m.titulo, m.figura, m.licoes.mapIndexed { i, l ->
                val id = "${m.id}-${i + 1}"
                Licao(
                    id, l.titulo, l.figura,
                    when {
                        l.frases.isNotEmpty() -> Conteudo.Frases(l.frases)
                        l.conversas.isNotEmpty() -> Conteudo.Conversas(l.conversas)
                        else -> Conteudo.Juntos(listOf(Sequencia(id, l.titulo, l.falarJunto)))
                    },
                )
            }),
        )
    }
}
