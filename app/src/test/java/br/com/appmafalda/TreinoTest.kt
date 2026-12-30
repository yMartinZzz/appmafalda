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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TreinoTest {
    private val trilha = Trilha()
    private val gente = listOf(
        Pessoa("1", "Exemplo", "Exemplo de Souza", "neto", foto = "/a.jpg"),
        Pessoa("2", "Outra", foto = "/b.jpg"),
    ).map { it.comoItem() }

    private fun cada(verificar: (Exercicio, forca: Int, maximo: Int) -> Unit) {
        for (forca in 0..5) for (maximo in 2..4) for (semente in 0..15) {
            val m = Montador(trilha, gente, { forca }, maximo, Random(semente))
            trilha.licoes.forEach { l ->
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
            val sobras = e.embaralhadas.toMutableList().apply { e.partes.forEach { assertTrue("$e", remove(it)) } }
            assertTrue("$e", if (e.pista == null) sobras.isEmpty() else sobras.size in 1..2)
            assertNotEquals(e.partes, e.embaralhadas)
        }
    }

    @Test
    fun `palavra nova e apresentada antes de ser cobrada`() {
        trilha.licoes.filter { it.conteudo is Conteudo.Palavras || it.conteudo is Conteudo.Letras }.forEach { l ->
            val treino = Montador(trilha, gente, { 0 }, 4, Random(1)).montar(l.conteudo)
            val vistas = mutableSetOf<String>()
            treino.forEach { e ->
                if (e is Exercicio.Apresentar || e is Exercicio.ApresentarLetra) vistas += e.chave
                else assertTrue("${l.id}: ${e.chave}", e.chave in vistas)
            }
        }
    }

    @Test
    fun `erro volta uma vez so, mais facil`() {
        val m = Montador(trilha, gente, { 5 }, 4, Random(3))
        val e = m.ouvirETocar(Vocabulario.porId("gato"))
        assertEquals(4, e.opcoes.size)
        val treino = Treino(trilha.licoes.first(), listOf(e), Random(3))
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
    fun `revisao treina palavras, frases, conversas e pessoas, mas nunca letra solta`() {
        val m = Montador(trilha, gente, { 2 }, 4, Random(1))
        val treino = m.montar(Conteudo.Revisao(listOf("p:gato", "l:A", "g:1", "f:quero-agua", "c:fome", "d:agulha", "f:sumiu", "p:nao-existe")))
        assertEquals(setOf("p:gato", "g:1", "f:quero-agua", "c:fome", "d:agulha"), treino.map { it.chave }.toSet())
    }

    @Test
    fun `frase nova e ouvida antes de ser cobrada, e termina na fala`() {
        val treino = Montador(trilha, gente, { 0 }, 4, Random(1)).montar(trilha.licoes.first().conteudo)
        val vistas = mutableSetOf<String>()
        treino.forEach { e -> if (e is Exercicio.Repetir) vistas += e.chave else assertTrue(e.chave, e.chave in vistas) }
        assertEquals(6, treino.count { it is Exercicio.Ordenar })
        assertTrue(treino.takeLast(3).all { it is Exercicio.Dizer })
    }

    @Test
    fun `aceita outra ordem certa e recusa a errada`() {
        val treino = Montador(trilha, gente, { 0 }, 4, Random(1)).montar(Conteudo.Frases(listOf(trilha.frase("f:ajuda")!!)))
        val e = treino.filterIsInstance<Exercicio.Ordenar>().last()
        assertTrue(e.cabe(emptyList(), "Me"))
        assertTrue(e.cabe(emptyList(), "por favor"))
        assertFalse(e.cabe(emptyList(), "ajuda"))
        assertFalse(e.cabe(listOf("Me"), "por favor"))
        assertTrue(e.cabe(listOf("por favor"), "Me"))
        assertEquals("Por favor, me ajuda", e.textoDe(listOf("por favor", "Me", "ajuda")))
        assertEquals("Me ajuda, por favor", e.textoDe(listOf("Me", "ajuda", "por favor")))
    }

    @Test
    fun `montar a resposta volta mais facil depois do erro`() {
        val treino = Montador(trilha, gente, { 3 }, 4, Random(1)).montar(Conteudo.Frases(listOf(trilha.frase("f:quero-agua")!!)))
        val e = treino.filterIsInstance<Exercicio.Ordenar>().single()
        assertEquals(e.partes.size + 2, e.embaralhadas.size)
        val volta = Montador.facilitar(e) as Exercicio.Ordenar
        assertEquals(null, volta.pista)
        assertEquals(e.partes.sorted(), volta.embaralhadas.sorted())
    }

    @Test
    fun `pedacos e comeco da frase`() {
        assertEquals(listOf("Me", "ajuda", "por favor"), Montador.pedacos("Me ajuda, por favor"))
        assertEquals(listOf("Onde", "estão", "os", "meus", "óculos"), Montador.pedacos("Onde estão os meus óculos?"))
        assertEquals(listOf("Eu", "quero", "um copo", "de", "água"), Montador.pedacos("Eu quero um copo de água"))
        assertEquals("Eu quero", Montador.comecoDaFrase("Eu quero café"))
        assertEquals("Muito", Montador.comecoDaFrase("Muito obrigada!"))
    }

    @Test
    fun `comeco do nome`() {
        assertEquals("Ma", Montador.comecoDoNome("Marina"))
        assertEquals("Á", Montador.comecoDoNome("Ávila"))
        assertEquals("Cla", Montador.comecoDoNome("Clara"))
        assertEquals("Z", Montador.comecoDoNome("Zé"))
    }

    @Test
    fun `quem faz o que tem resposta para tudo que ela puder escolher`() {
        val licoes = trilha.licoes.filter { it.conteudo is Conteudo.Verbos }
        assertEquals(6, licoes.size)
        for (forca in 0..5) for (maximo in 2..4) for (semente in 0..15) licoes.forEach { l ->
            val treino = Montador(trilha, gente, { forca }, maximo, Random(semente)).montar(l.conteudo)
            val onde = "${l.id} $forca $maximo $semente"
            val jogos = treino.filterIsInstance<Exercicio.QuemFaz>()
            assertEquals(onde, 4, jogos.size)
            (jogos + jogos.map { Montador.facilitar(it, Random(semente)) as Exercicio.QuemFaz }).forEachIndexed { i, e ->
                val opcoes = if (i < jogos.size) maximo else 2
                assertEquals(onde, opcoes, e.quem.map { it.peca.texto }.toSet().size)
                assertTrue(onde, e.quem.any { it.serve } && e.quem.any { !it.serve })
                e.quem.filter { it.serve }.forEach { q ->
                    assertTrue("$onde $q", q.oQue.any { it.serve } && q.oQue.any { !it.serve } && q.oQue.map { it.peca.texto }.toSet().size == q.oQue.size)
                    assertTrue("$onde $q", q.oQue.size == opcoes)
                }
            }
            jogos.chunked(2).forEach { (a, b) ->
                assertTrue("gente diferente na segunda vez", (a.quem.filter { it.serve } intersect b.quem.filter { it.serve }.toSet()).isEmpty())
                assertTrue("alguém da família", b.quem.any { q -> q.serve && gente.any { it.texto == q.peca.texto } })
            }
            // Uma frase com sentido e uma absurda, e termina falando.
            val sentido = treino.filterIsInstance<Exercicio.Escolha>().filter { it.instrucao == "Faz sentido?" }
            assertEquals(onde, setOf(0, 1), sentido.map { it.certa }.toSet())
            sentido.forEach {
                val certa = it.textoCerto!!.substringAfter(", ").replaceFirstChar(Char::uppercase)
                assertTrue(it.textoCerto!!, it.textoCerto!!.startsWith(if (it.certa == 0) "Sim, " else "Não, "))
                assertEquals(onde, it.certa == 0, it.estimulo!!.texto == certa)
            }
            assertTrue(onde, treino.takeLast(2).all { it is Exercicio.Dizer })
        }
    }

    @Test
    fun `frase com verbo aceita comecar pelo lugar`() {
        val v = br.com.appmafalda.conteudo.Verbos.todos.first { it.id == "planta" }
        val e = Montador(trilha, emptyList(), { 0 }, 4, Random(1)).montar(Conteudo.Verbos(listOf(v))).filterIsInstance<Exercicio.Ordenar>().single()
        val (quem, verbo, oQue, onde) = e.partes
        assertTrue(e.cabe(emptyList(), onde) && e.cabe(listOf(onde), quem) && !e.cabe(listOf(quem), oQue))
        assertEquals("${onde.replaceFirstChar(Char::uppercase)}, ${quem.lowercase()} $verbo $oQue", e.textoDe(listOf(onde, quem, verbo, oQue)))
    }
}
