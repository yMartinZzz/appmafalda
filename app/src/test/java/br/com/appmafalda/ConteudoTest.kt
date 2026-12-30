package br.com.appmafalda

import br.com.appmafalda.conteudo.Fazenda
import br.com.appmafalda.conteudo.FrasesDaFamilia
import br.com.appmafalda.conteudo.Letras
import br.com.appmafalda.conteudo.Quadro
import br.com.appmafalda.conteudo.Trilha
import br.com.appmafalda.conteudo.Verbos
import br.com.appmafalda.conteudo.Vocabulario
import br.com.appmafalda.dominio.Conteudo
import br.com.appmafalda.dominio.Figura
import br.com.appmafalda.dominio.Montador.Companion.pedacos
import br.com.appmafalda.dominio.Montador.Companion.semAcento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Protege o material didático: um erro aqui ensinaria errado. */
class ConteudoTest {
    private val figuras = File("src/main/assets/figuras").list()!!.map { it.removeSuffix(".webp") }.toSet()

    /** Com as frases da família, se este APK as levar: elas passam pelas mesmas conferências. */
    private val privado = File("src/main/assets/privado/frases.json")
    private val trilha = Trilha(if (privado.exists()) FrasesDaFamilia.ler(privado.readText()) else emptyList())
    private val frases = trilha.licoes.mapNotNull { it.conteudo as? Conteudo.Frases }.flatMap { it.frases }

    @Test
    fun `toda figura citada existe`() {
        val citadas = Vocabulario.todos.map { (it.figura as Figura.Desenho).nome } +
            trilha.modulos.map { it.figura } + trilha.licoes.map { it.figura } + frases.map { it.figura } +
            Quadro.paginas.flatMap { p -> p.recados.map { it.figura } } + Quadro.sim.figura + Quadro.nao.figura +
            Verbos.todos.flatMap { v -> v.atores.flatMap { it.oQue + it.quem } + v.gente + v.naoQuem + v.naoOQue }.map { (it.figura as Figura.Desenho).nome }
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
        val ids = trilha.licoes.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        trilha.licoes.forEach { l ->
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
    fun `consoantes ficam para o fim e nao ha vogal solta`() {
        val comLetras = trilha.modulos.filter { m -> m.licoes.any { it.conteudo is Conteudo.Letras } }
        assertEquals(trilha.modulos.takeLast(comLetras.size), comLetras)
        val letras = comLetras.flatMap { m -> m.licoes.flatMap { (it.conteudo as Conteudo.Letras).letras } }
        assertEquals(letras.toSet(), Letras.treinadas - setOf("K", "A", "E", "I", "O", "U"))
    }

    @Test
    fun `o caminho comeca com frases do dia a dia`() {
        assertEquals("dia", trilha.modulos.first().id)
        val antesDasPalavras = trilha.licoes.takeWhile { it.conteudo !is Conteudo.Silabas && it.conteudo !is Conteudo.Palavras }
        assertTrue("${antesDasPalavras.size}", antesDasPalavras.size >= 20)
    }

    @Test
    fun `frases bem formadas`() {
        assertEquals(frases.size, frases.map { it.id }.toSet().size)
        frases.forEach { f ->
            fun palavras(t: String) = t.lowercase().split(Regex("[^\\p{L}-]+")).filter { it.isNotEmpty() }
            assertTrue("lacuna: ${f.texto}", f.lacuna.lowercase() in palavras(f.texto))
            assertTrue("a situação entrega a resposta: ${f.situacao}", f.lacuna.lowercase() !in palavras(f.situacao))
            assertEquals(f.texto, 2, f.errada.size)
            f.errada.forEach { assertTrue("${f.texto}: $it", it.lowercase() !in palavras(f.texto)) }
            assertTrue("situação longa demais: ${f.situacao}", f.situacao.length <= 80)

            val partes = pedacos(f.texto)
            assertTrue("$partes", partes.size in 3..5)
            f.outrasOrdens.forEach { o ->
                assertEquals(f.texto, partes.map { it.lowercase() }.sorted(), pedacos(o).map { it.lowercase() }.sorted())
            }
        }
    }

    @Test
    fun `verbos bem formados`() {
        val artigo = Regex("^(o|a|os|as) ")
        assertEquals(Verbos.todos.size, Verbos.todos.map { it.id }.toSet().size)
        Verbos.todos.forEach { v ->
            val quem = v.atores.map { it.quem.texto }
            val coisas = (v.atores.flatMap { it.oQue } + v.gente).map { it.texto }.toSet()
            val naoQuem = v.naoQuem.map { it.texto }
            val naoOQue = v.naoOQue.map { it.texto }
            assertTrue(v.id, quem.toSet().size >= 4 && naoQuem.toSet().size >= 3 && naoOQue.toSet().size >= 3)
            assertEquals(v.id, emptySet<String>(), quem.toSet() intersect naoQuem.toSet())
            assertEquals(v.id, emptySet<String>(), coisas intersect naoOQue.toSet())
            // Se só as respostas certas tivessem artigo, daria para acertar sem entender.
            assertEquals("${v.id}: artigo", 1, (coisas + naoOQue).map { artigo.containsMatchIn(it) }.toSet().size)
            (quem + naoQuem).forEach { assertTrue(it, it.startsWith("O ") || it.startsWith("A ")) }
            assertTrue(v.id, v.cenas.size >= 2)
            v.cenas.forEach { c ->
                assertEquals(v.frase(c), 2, (c.erradas.toSet() - c.complemento).size)
                assertTrue(v.frase(c), c.pergunta in setOf("Onde?", "Quando?", "Com o quê?") && (c.pergunta != "Com o quê?" || c.complemento.startsWith("com ")))
            }
        }
    }

    @Test
    fun `frases da familia entram depois do modulo pedido`() {
        val extras = FrasesDaFamilia.ler(
            """{"modulos":[{"id":"x","titulo":"X","figura":"sol","depoisDe":"gente","licoes":[
               {"titulo":"A","figura":"sol","frases":[{"id":"f","texto":"Eu gosto de sol","figura":"sol","situacao":"?","lacuna":"sol","errada":["a","b"]}]},
               {"titulo":"B","figura":"sol","falarJunto":["um","dois","três","quatro"]}]}]}""",
        )
        val t = Trilha(extras)
        assertEquals(listOf("dia", "quemfaz", "gente", "x"), t.modulos.take(4).map { it.id })
        assertEquals("Eu gosto de sol", t.textoDe("f:f"))
        assertEquals("B", t.tituloDe("x-2"))
        assertEquals("Vogais", t.tituloDe("vogais-1"))
    }
}
