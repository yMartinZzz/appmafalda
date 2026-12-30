package br.com.appmafalda.dados

import br.com.appmafalda.dominio.Categoria
import br.com.appmafalda.dominio.Fala
import br.com.appmafalda.dominio.Figura
import br.com.appmafalda.dominio.Item
import br.com.appmafalda.dominio.Memoria
import br.com.appmafalda.dominio.Montador
import br.com.appmafalda.dominio.NivelDeCaca
import kotlinx.serialization.Serializable

/** Um parente ou amigo. Foto e gravação ficam só na memória interna do tablet. */
@Serializable
data class Pessoa(
    val id: String,
    /** Como ela chama a pessoa no dia a dia. */
    val nome: String,
    val nomeCompleto: String = "",
    /** "neto", "marido", "vizinha"… do ponto de vista dela. */
    val parentesco: String = "",
    val dica: String = "",
    val foto: String? = null,
    val gravacao: String? = null,
) {
    val chave: String get() = "g:$id"

    fun comoItem(): Item = Item(
        chave = chave,
        texto = nome,
        silabas = listOf(Montador.comecoDoNome(nome)),
        dica = dica.ifBlank { if (parentesco.isBlank()) "É alguém que gosta muito de você." else "Parentesco: $parentesco." },
        figura = foto?.let { Figura.Foto(it) } ?: Figura.Inicial(nome.take(1).uppercase()),
        categoria = Categoria.FAMILIA,
        fala = gravacao?.let { Fala.Gravacao(it, nome) } ?: Fala.Texto(nome),
        pergunta = "Quem é?",
        textoCompleto = nomeCompleto.ifBlank { null },
    )
}

@Serializable
data class Ajustes(
    val letrasMaiusculas: Boolean = true,
    /** 1 = normal. Mais baixo = mais devagar. */
    val velocidade: Float = 0.8f,
    val escala: Float = 1f,
    val maximoDeOpcoes: Int = 4,
    val microfone: Boolean = false,
    val tudoLiberado: Boolean = false,
    val minutosPorDia: Int = 30,
    val nivelDoCaca: NivelDeCaca = NivelDeCaca.MEDIO,
)

@Serializable
data class Sessao(val dia: Long, val licao: String, val segundos: Int, val sozinha: Int, val total: Int)

@Serializable
data class Dados(
    val versao: Int = 1,
    val nome: String = "",
    val pessoas: List<Pessoa> = emptyList(),
    val memorias: Map<String, Memoria> = emptyMap(),
    val licoesFeitas: Set<String> = emptySet(),
    val sessoes: List<Sessao> = emptyList(),
    val ajustes: Ajustes = Ajustes(),
)
