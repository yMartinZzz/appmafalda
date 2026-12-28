package br.com.appmafalda

import br.com.appmafalda.conteudo.Trilha
import br.com.appmafalda.conteudo.Vocabulario
import br.com.appmafalda.dados.Pessoa
import br.com.appmafalda.dominio.Conteudo
import br.com.appmafalda.dominio.Exercicio
import br.com.appmafalda.dominio.Memoria
import br.com.appmafalda.dominio.Montador
import br.com.appmafalda.dominio.Resultado
import br.com.appmafalda.dominio.Revisao
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TreinoTest {
    private val gente = listOf(
        Pessoa("1", "Exemplo", "Exemplo de Souza", "neto", foto = "/a.jpg"),
        Pessoa("2", "Outra", foto = "/b.jpg"),
    ).map { it.comoItem() }

    private fun cada(verificar: (Exercicio, forca: Int, maximo: Int) -> Unit) {
        for (forca in 0..5) for (maximo in 2..4) for (semente in 0..15) {
            val m = Montador(gente, { forca }, maximo, Random(semente))
            Trilha.licoes.forEach { l ->
                val treino = m.montar(l.conteudo)
                assertTrue("${l.id}: ${treino.size}", treino.size in 5..15)
                treino.forEach { verificar(it, forca, maximo) }
            }
        }
    }

    @Test
    fun `toda escolha tem uma unica resposta certa e opcoes distintas`() = cada { e, forca, maximo ->
        if (e is Exercicio.Escolha) {
            val rotulos = e.opcoes.map { it.texto ?: it.figura }
            assertEquals("$e", rotulos.size, rotulos.toSet().size)
            val esperadas = minOf(if (forca <= 1) 2 else if (forca <= 3) 3 else 4, maximo)
            assertTrue("$e", rotulos.size in 2..esperadas)
            assertTrue(e.certa in e.opcoes.indices)
        }
    }

    @Test
    fun `pecas embaralhadas sao as mesmas e nunca ja vem na ordem`() = cada { e, _, _ ->
        if (e is Exercicio.Ordenar) {
            assertEquals(e.partes.sorted(), e.embaralhadas.sorted())
            assertNotEquals(e.partes, e.embaralhadas)
        }
    }

    @Test
    fun `palavra nova e apresentada antes de ser cobrada`() {
        Trilha.licoes.filter { it.conteudo is Conteudo.Palavras || it.conteudo is Conteudo.Letras }.forEach { l ->
            val treino = Montador(gente, { 0 }, 4, Random(1)).montar(l.conteudo)
            val vistas = mutableSetOf<String>()
            treino.forEach { e ->
                if (e is Exercicio.Apresentar || e is Exercicio.ApresentarLetra) vistas += e.chave
                else assertTrue("${l.id}: ${e.chave}", e.chave in vistas)
            }
        }
    }

    @Test
    fun `erro volta uma vez so, mais facil`() {
        val m = Montador(gente, { 5 }, 4, Random(3))
        val e = m.ouvirETocar(Vocabulario.porId("gato"))
        assertEquals(4, e.opcoes.size)
        val treino = Treino(Trilha.licoes.first(), listOf(e), Random(3))
        treino.responder(Resultado.ERROU)
        val volta = treino.atual as Exercicio.Escolha
        assertEquals(2, volta.opcoes.size)
        assertEquals(e.opcoes[e.certa], volta.opcoes[volta.certa])
        treino.responder(Resultado.ERROU)
        assertEquals(null, treino.atual)
        assertEquals(Resultado.ERROU, treino.resultados[e.chave])
    }

    @Test
    fun `repeticao espacada cresce com acerto e encolhe com erro`() {
        var m = Memoria()
        val dias = mutableListOf<Long>()
        repeat(6) { m = Revisao.atualizar(m, Resultado.ACERTOU, 100); dias += m.proximoDia - 100 }
        assertEquals(listOf(1L, 2L, 4L, 8L, 16L, 16L), dias)
        m = Revisao.atualizar(m, Resultado.ERROU, 100)
        assertEquals(4, m.forca)
        assertEquals(1, Revisao.atualizar(Memoria(), Resultado.ERROU, 100).forca)
        assertEquals(7, m.treinos)
        assertEquals(6, m.sozinha)
    }

    @Test
    fun `relembrar comeca pela familia e ignora o que nao venceu`() {
        val memorias = mapOf(
            "p:gato" to Memoria(1, proximoDia = 10), "g:1" to Memoria(3, proximoDia = 10),
            "p:vaca" to Memoria(1, proximoDia = 11), "p:nova" to Memoria(0),
        )
        assertEquals(listOf("g:1", "p:gato"), Revisao.paraRelembrar(memorias, 10) { true })
    }

    @Test
    fun `revisao monta exercicios para palavras, letras e pessoas`() {
        val m = Montador(gente, { 2 }, 4, Random(1))
        val treino = m.montar(Conteudo.Revisao(listOf("p:gato", "l:A", "g:1", "p:nao-existe")))
        assertEquals(setOf("p:gato", "l:A", "g:1"), treino.map { it.chave }.toSet())
    }

    @Test
    fun `comeco do nome`() {
        assertEquals("Ma", Montador.comecoDoNome("Marina"))
        assertEquals("Á", Montador.comecoDoNome("Ávila"))
        assertEquals("Cla", Montador.comecoDoNome("Clara"))
        assertEquals("Z", Montador.comecoDoNome("Zé"))
    }
}
