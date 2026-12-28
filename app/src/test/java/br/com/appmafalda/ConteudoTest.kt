package br.com.appmafalda

import br.com.appmafalda.conteudo.Fazenda
import br.com.appmafalda.conteudo.Letras
import br.com.appmafalda.conteudo.Quadro
import br.com.appmafalda.conteudo.Trilha
import br.com.appmafalda.conteudo.Vocabulario
import br.com.appmafalda.dominio.Conteudo
import br.com.appmafalda.dominio.Figura
import br.com.appmafalda.dominio.Montador.Companion.semAcento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Protege o material didático: um erro aqui ensinaria errado. */
class ConteudoTest {
    private val figuras = File("src/main/assets/figuras").list()!!.map { it.removeSuffix(".webp") }.toSet()

    @Test
    fun `toda figura citada existe`() {
        val citadas = Vocabulario.todos.map { (it.figura as Figura.Desenho).nome } +
            Trilha.modulos.map { it.figura } + Trilha.licoes.map { it.figura } +
            (Trilha.frasesCurtas + Trilha.frasesMaiores).map { it.figura } +
            Quadro.paginas.flatMap { p -> p.recados.map { it.figura } } + Quadro.sim.figura + Quadro.nao.figura
        assertEquals(emptySet<String>(), citadas.toSet() - figuras)
    }

    @Test
    fun `id e texto combinam e nao ha repeticao`() {
        Vocabulario.todos.forEach {
            assertEquals(it.chave.removePrefix("p:"), semAcento(it.texto))
        }
        assertEquals(Vocabulario.todos.size, Vocabulario.todos.map { it.texto }.toSet().size)
    }

    @Test
    fun `toda silaba tem vogal`() {
        Vocabulario.todos.forEach { i ->
            i.silabas.forEach { s -> assertTrue("${i.texto}: $s", semAcento(s).any { it in "aeiou" }) }
        }
    }

    @Test
    fun `a pista nunca entrega a palavra`() {
        Vocabulario.todos.forEach { i ->
            val palavras = i.dica.lowercase().split(Regex("[^\\p{L}]+"))
            assertTrue("${i.texto}: ${i.dica}", i.texto !in palavras)
        }
    }

    @Test
    fun `licoes nao se repetem e toda palavra existe`() {
        val ids = Trilha.licoes.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        Trilha.licoes.forEach { l ->
            when (val c = l.conteudo) {
                is Conteudo.Palavras -> c.ids.forEach(Vocabulario::porId)
                is Conteudo.Silabas -> c.ids.forEach { assertTrue(it, Vocabulario.porId(it).silabas.size >= 2) }
                else -> Unit
            }
        }
        Fazenda.itens.forEach { Vocabulario.porId(it.palavra) }
    }

    @Test
    fun `todo exemplo comeca com a letra`() {
        Letras.treinadas.forEach { assertEquals(it, semAcento(Letras.exemplo(it).texto.take(1)).uppercase()) }
        assertEquals(26, Letras.nomes.size)
    }

    @Test
    fun `todas as letras treinaveis estao na trilha, menos o K`() {
        val naTrilha = Trilha.licoes.mapNotNull { it.conteudo as? Conteudo.Letras }.flatMap { it.letras }.toSet()
        assertEquals(setOf("K"), Letras.treinadas - naTrilha)
    }

    @Test
    fun `a lacuna faz parte da frase`() {
        (Trilha.frasesCurtas + Trilha.frasesMaiores).forEach { assertTrue(it.texto, it.lacuna in it.texto.split(Regex("[ ,?]+"))) }
    }
}
