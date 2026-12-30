package br.com.appmafalda

import br.com.appmafalda.conteudo.FrasesDaFamilia
import br.com.appmafalda.conteudo.Trilha
import br.com.appmafalda.conteudo.Vocabulario
import br.com.appmafalda.dominio.CacaPalavras
import br.com.appmafalda.dominio.Conteudo
import br.com.appmafalda.dominio.Direcao
import br.com.appmafalda.dominio.Exercicio
import br.com.appmafalda.dominio.Montador
import br.com.appmafalda.dominio.NivelDeCaca
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class CacaPalavrasTest {
    private val privado = File("src/main/assets/privado/frases.json")
    private val trilha = Trilha(if (privado.exists()) FrasesDaFamilia.ler(privado.readText()) else emptyList())

    @Test
    fun `todo quadro sorteado e correto`() {
        NivelDeCaca.entries.forEach { n ->
            val usadas = mutableSetOf<Direcao>()
            trilha.temasDeCaca(emptyList()).filter { it.id != "familia" }.forEach { t ->
                repeat(60) { semente ->
                    val m = Montador(trilha, emptyList(), forca = { (it.hashCode() and 7) % 5 }, sorteio = Random(semente))
                    val ex = m.montar(Conteudo.Caca(t.itens, t.frases, n))
                    val c = ex.first() as Exercicio.Cacar
                    val onde = "${t.id} $n $semente ${c.palavras.map { it.texto }}"
                    assertTrue(onde, c.palavras.size in CacaPalavras.MINIMO..n.palavras)
                    if (t.itens.isNotEmpty()) assertEquals(onde, n.palavras, c.palavras.size)
                    assertEquals(onde, n.colunas * n.linhas, c.grade.letras.length)
                    assertTrue(onde, c.grade.letras.all { it.isLetter() && it.isUpperCase() })
                    c.palavras.forEachIndexed { i, p ->
                        val casas = c.grade.lugares[i]
                        assertEquals(onde, p.texto.uppercase(), casas.map { c.grade.letras[it] }.joinToString(""))
                        assertEquals("$onde: ${p.texto} repetida", 1, CacaPalavras.vezes(p.texto, c.grade.letras, n.colunas))
                        assertEquals(onde, i, c.grade.achar(casas.first(), casas.last()))
                        assertEquals("de trás para a frente também vale", i, c.grade.achar(casas.last(), casas.first()))
                        val passo = casas[1] - casas[0]
                        usadas += Direcao.entries.first { it.linha * n.colunas + it.coluna == passo }
                    }
                    assertEquals("fala três no fim", 3, ex.size - 1)
                    assertTrue(onde, ex.drop(1).all { if (t.frases.isEmpty()) it is Exercicio.Nomear else it is Exercicio.Dizer })
                }
            }
            assertEquals(n.direcoes.toSet(), usadas)
        }
    }

    @Test
    fun `a mira pode falhar por uma casa, mas nao inventa acerto`() {
        val g = CacaPalavras.montar(listOf("queijo", "boi", "vaca"), NivelDeCaca.MEDIO, Random(3))!!
        val (queijo, boi) = g.lugares
        assertEquals(0, g.achar(queijo[0], queijo[4]))
        assertEquals(0, g.achar(queijo[1], queijo[5]))
        assertNull("palavra curta precisa estar inteira", g.achar(boi[0], boi[1]))
        assertNull(g.achar(queijo[0], queijo[3]))
        // Marcar a linha toda não vale como atalho.
        val linha = queijo[0] / g.colunas
        if (queijo[1] == queijo[0] + 1) assertNull(g.achar(linha * g.colunas, linha * g.colunas + g.colunas - 1))
    }

    @Test
    fun `palavra da familia igual a uma filtrada nao trava o sorteio`() =
        assertNotNull(CacaPalavras.montar(listOf("morte", "vida", "luz"), NivelDeCaca.MEDIO, Random(1)))

    @Test
    fun `palavras que nao cabem devolvem nulo em vez de insistir`() =
        assertNull(CacaPalavras.montar(List(7) { "abcdef" }, NivelDeCaca.FACIL, Random(1)))

    @Test
    fun `nao mistura palavra que esta dentro de outra`() {
        val itens = listOf("chuva", "uva", "gato", "boi", "bolo", "milho").map(Vocabulario::porId)
        repeat(30) { s ->
            val c = Montador(trilha, emptyList(), { 0 }, sorteio = Random(s)).montar(Conteudo.Caca(itens, emptyList(), NivelDeCaca.MEDIO)).first() as Exercicio.Cacar
            assertTrue(c.palavras.map { it.texto }.toSet().intersect(setOf("chuva", "uva")).size <= 1)
        }
    }
}
