package br.com.appmafalda

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import br.com.appmafalda.dados.Dados
import br.com.appmafalda.dados.Pessoa
import br.com.appmafalda.dados.Repositorio
import br.com.appmafalda.dados.Sessao
import br.com.appmafalda.dominio.Conteudo
import br.com.appmafalda.dominio.Exercicio
import br.com.appmafalda.dominio.Fala
import br.com.appmafalda.dominio.Grade
import br.com.appmafalda.dominio.Memoria
import br.com.appmafalda.dominio.NivelDeCaca
import br.com.appmafalda.dominio.Resultado
import br.com.appmafalda.som.Efeito
import br.com.appmafalda.som.EstadoDaVoz
import br.com.appmafalda.som.Falante
import br.com.appmafalda.ui.AppMafalda
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

class VozMuda : Falante {
    val ditas = mutableListOf<Fala>()
    override val estado = MutableStateFlow(EstadoDaVoz.PRONTA)
    override var velocidade = 1f
    override fun falar(falas: List<Fala>) { ditas += falas }
    override suspend fun dizer(falas: List<Fala>) { ditas += falas }
    override fun efeito(efeito: Efeito) = Unit
    override fun calar() = Unit
    override fun verificar() = Unit
    override fun encerrar() = Unit
}

/** Percorre o app de verdade, no tamanho de tela do Galaxy Tab S7 FE. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-land-xhdpi", application = Application::class)
abstract class TelaTestBase {
    @get:Rule
    val tela = createAndroidComposeRule<ComponentActivity>()

    protected lateinit var repo: Repositorio
    protected lateinit var app: EstadoDoApp
    protected val voz = VozMuda()
    protected var dia = 20_000L

    @Before
    fun preparar() {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        repo = Repositorio(contexto)
        repo.mudar { Dados(nome = "Maria") }
        app = EstadoDoApp(repo, voz, hoje = { dia }, relogio = { 0 }, sorteio = Random(7))
    }

    protected fun abrir() = tela.setContent { AppMafalda(app) }
    protected fun foto(nome: String) = tela.onRoot().captureRoboImage("build/telas/$nome.png")

    protected fun fotoFalsa(cor: Int): String {
        val b = Bitmap.createBitmap(600, 800, Bitmap.Config.ARGB_8888)
        Canvas(b).apply {
            drawColor(cor)
            drawCircle(300f, 300f, 160f, Paint().apply { color = Color.rgb(230, 190, 160) })
            drawOval(80f, 480f, 520f, 1000f, Paint().apply { color = Color.DKGRAY })
        }
        return repo.novoArquivo("jpg").apply { outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) } }.path
    }

    protected fun comFamilia() = repo.mudar {
        it.copy(
            pessoas = listOf(
                Pessoa("1", "João", "João Exemplo da Silva", "neto", "É seu neto mais velho.", fotoFalsa(Color.rgb(120, 170, 210))),
                Pessoa("2", "Ana", "Ana Exemplo", "filha", "", fotoFalsa(Color.rgb(220, 170, 150))),
                Pessoa("3", "Pedro", parentesco = "marido"),
            ),
        )
    }

    /** Resolve o exercício atual como ela faria. */
    protected fun resolver(errarPrimeiro: Boolean = false) {
        when (val e = app.treino!!.atual!!) {
            is Exercicio.Escolha -> {
                if (errarPrimeiro) {
                    tela.onAllNodesWithTag("errada")[0].performClick()
                    tela.onNodeWithText("Quase! Vamos de novo.").assertIsDisplayed()
                }
                tela.onNodeWithTag("certa").performClick()
                tela.onNodeWithTag("continuar").performClick()
            }
            is Exercicio.Nomear, is Exercicio.Dizer -> {
                tela.onNodeWithTag("falei").performClick()
                tela.onNodeWithTag("sim").performClick()
            }
            is Exercicio.Ordenar -> {
                conferirQueCabe()
                e.partes.forEachIndexed { i, p ->
                    val jaUsadas = e.partes.take(i).count { it == p }
                    tela.onAllNodesWithTag("peca:$p")[jaUsadas].performClick()
                    // As peças colocadas alargam a linha de cima: o resto precisa continuar visível.
                    conferirQueCabe()
                }
                tela.onNodeWithTag("continuar").performClick()
            }
            is Exercicio.Cacar -> {
                conferirPistas(e)
                // Metade tocando nas pontas, metade arrastando, como ela preferir.
                e.grade.lugares.forEachIndexed { i, casas -> if (i % 2 == 0) tocarNasPontas(e, casas) else arrastar(e, casas) }
                conferirPistas(e)
                tela.onNodeWithTag("continuar").performClick()
            }
            is Exercicio.QuemFaz -> {
                if (errarPrimeiro) {
                    tela.onAllNodesWithTag("nao-serve")[0].performClick()
                    tela.onNodeWithText("Quase! Vamos de novo.").assertIsDisplayed()
                    avancarRelogio()
                }
                repeat(2) { conferirCartoes(); tela.onAllNodesWithTag("serve")[0].performClick(); avancarRelogio() }
                tela.onNodeWithTag("continuar").performClick()
            }
            else -> tela.onNodeWithTag("continuar").performClick()
        }
        tela.waitForIdle()
    }

    /** Cartões grandes o bastante para uma mão trêmula, e inteiros na tela. */
    private fun conferirCartoes() {
        val area = tela.onNodeWithTag("atividade").fetchSemanticsNode().boundsInRoot
        (tela.onAllNodesWithTag("serve").fetchSemanticsNodes() + tela.onAllNodesWithTag("nao-serve").fetchSemanticsNodes()).forEach { n ->
            val b = n.boundsInRoot
            with(tela.density) { assertTrue("$b em $area", b.width >= 200.dp.toPx() && b.height >= 180.dp.toPx() && b.bottom <= area.bottom + 1 && b.right <= area.right + 1) }
        }
    }

    private fun centro(g: Grade, casa: Int, tamanho: IntSize) = Offset(
        (casa % g.colunas + .5f) * tamanho.width / g.colunas, (casa / g.colunas + .5f) * tamanho.height / g.linhas,
    )

    protected fun tocarNaCasa(e: Exercicio.Cacar, casa: Int) =
        tela.onNodeWithTag("quadro").performTouchInput { down(centro(e.grade, casa, visibleSize)); up() }

    protected fun tocarNasPontas(e: Exercicio.Cacar, casas: List<Int>) { tocarNaCasa(e, casas.first()); tocarNaCasa(e, casas.last()) }

    protected fun arrastar(e: Exercicio.Cacar, casas: List<Int>) = tela.onNodeWithTag("quadro").performTouchInput {
        down(centro(e.grade, casas.last(), visibleSize))
        casas.reversed().drop(1).forEach { moveTo(centro(e.grade, it, visibleSize)) }
        up()
    }

    /** Letras e pistas grandes o bastante, e nada fora da tela. */
    private fun conferirPistas(e: Exercicio.Cacar) {
        val area = tela.onNodeWithTag("atividade").fetchSemanticsNode().boundsInRoot
        val quadro = tela.onNodeWithTag("quadro").fetchSemanticsNode().boundsInRoot
        with(tela.density) {
            assertTrue("letra pequena: $quadro", quadro.height / e.grade.linhas >= 68.dp.toPx() && quadro.width / e.grade.colunas >= 68.dp.toPx())
            e.palavras.indices.forEach { i ->
                val b = tela.onNodeWithTag("pista:$i").fetchSemanticsNode().boundsInRoot
                assertTrue("pista $i: $b em $area", b.height >= 72.dp.toPx() && b.width >= 300.dp.toPx() && b.bottom <= area.bottom && b.right <= area.right + 1)
            }
        }
    }

    /** Nenhuma peça pode ficar cortada, espremida ou cair embaixo do botão de ajuda. */
    private fun conferirQueCabe() {
        val area = tela.onNodeWithTag("atividade").fetchSemanticsNode().boundsInRoot
        val inteira = with(tela.density) { 105.dp.toPx() }
        tela.onAllNodes(SemanticsMatcher("peça") { n -> n.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("peca:") == true })
            .fetchSemanticsNodes().forEach { n ->
                val b = n.boundsInRoot
                assertTrue("${app.treino!!.atual}: $b fora de $area", b.height >= inteira && b.bottom <= area.bottom + 1 && b.right <= area.right + 1)
            }
    }

    protected fun terminarTreino(maximo: Int = 40) {
        var passos = 0
        while (app.tela == Tela.Treino) {
            resolver()
            assertTrue("treino não termina", passos++ < maximo)
        }
    }

    /** O filtro de toque duplo usa o relógio do sistema, que no Robolectric só anda se mandarmos. */
    protected fun avancarRelogio() = org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(600))

}

class PrimeirosTreinosTest : TelaTestBase() {
    @Test
    fun `do inicio ao fim do primeiro treino`() {
        abrir()
        foto("01-inicio")
        tela.onNodeWithText("Treinar").performClick()
        var i = 0
        while (app.tela == Tela.Treino) { foto("02-frases-%02d".format(i++)); resolver() }
        tela.mainClock.advanceTimeBy(1_500)
        foto("03-fim")
        assertEquals(setOf("dia-1"), repo.dados.value.licoesFeitas)
        assertEquals(1, repo.dados.value.memorias.getValue("f:quero-cafe").forca)
        tela.onNodeWithText("Ver a fazenda").performClick()
        foto("04-fazenda-1")
    }

    @Test
    fun `treino de palavras com erro e com ajuda`() {
        abrir()
        app.comecar(app.trilha.licoes.first { it.id == "bichos-1" })
        tela.waitForIdle()
        var i = 0
        var errou = false
        var pediuAjuda = false
        while (app.tela == Tela.Treino) {
            val e = app.treino!!.atual
            foto("05-palavras-%02d".format(i++))
            if (e is Exercicio.Escolha && !errou) { errou = true; resolver(errarPrimeiro = true); continue }
            if (e is Exercicio.Nomear && !pediuAjuda) {
                pediuAjuda = true
                repeat(3) { n -> tela.onNodeWithTag("ajuda").performClick(); tela.mainClock.advanceTimeBy(600); foto("06-ajuda-${n + 1}"); avancarRelogio() }
                tela.onNodeWithTag("falei").performClick()
                foto("07-conferir")
                tela.onNodeWithTag("sim").performClick()
                tela.waitForIdle()
                continue
            }
            resolver()
        }
        assertEquals(3, repo.dados.value.memorias.size)
        assertTrue(repo.dados.value.memorias.values.all { it.forca == 1 })
    }
}

class TrilhaInteiraTest : TelaTestBase() {
    @Test
    fun `toda a trilha pode ser concluida`() {
        comFamilia()
        abrir()
        app.trilha.licoes.forEach { l ->
            app.comecar(l)
            tela.waitForIdle()
            assertEquals(l.id, Tela.Treino, app.tela)
            terminarTreino()
            assertTrue(l.id, app.tela is Tela.Fim)
        }
        assertEquals(app.trilha.licoes.map { it.id }.toSet(), repo.dados.value.licoesFeitas)
        assertEquals("relembrar", app.sugestao(repo.dados.value).id)
        app.ir(Tela.Fazenda)
        foto("08-fazenda-cheia")
    }
}

/** Com a letra maior e as frases já firmes (mais palavras sobrando), nada pode sair da tela. */
class LetraMaiorTest : TelaTestBase() {
    @Test
    fun `toda frase cabe com a letra maior ainda`() {
        val comFrases = app.trilha.licoes.filter { it.conteudo is Conteudo.Frases }
        val chaves = comFrases.flatMap { l -> (l.conteudo as Conteudo.Frases).frases.map { "f:${it.id}" } }
        repo.mudar { d -> d.copy(ajustes = d.ajustes.copy(escala = 1.12f), memorias = chaves.associateWith { Memoria(4) }) }
        abrir()
        comFrases.forEach { l ->
            app.comecar(l)
            tela.waitForIdle()
            terminarTreino()
        }
    }
}

class TiposDeExercicioTest : TelaTestBase() {
    @Test
    fun `fotos de um exercicio de cada tipo`() {
        comFamilia()
        abrir()
        val vistos = mutableSetOf<String>()
        listOf("familia-1", "letras1-1", "comida-1", "juntos-dias", "juntos-alfabeto", "silabas-4", "dia-3", "ditados-1", "conversas-1", "gente-1").forEach { id ->
            app.comecar(app.trilha.licoes.first { it.id == id })
            tela.waitForIdle()
            while (app.tela == Tela.Treino) {
                val tipo = "$id-${app.treino!!.atual!!::class.simpleName}"
                if (vistos.add(tipo)) foto("10-$tipo")
                resolver()
            }
        }
    }

    @Test
    fun `quatro opcoes e palavras firmes`() {
        repo.mudar { d -> d.copy(memorias = listOf("p:gato", "p:vaca", "p:cavalo").associateWith { Memoria(5) }) }
        abrir()
        app.comecar(app.trilha.licoes.first { it.id == "bichos-1" })
        tela.waitForIdle()
        foto("11-quatro-figuras")
        repeat(3) { resolver() }
        foto("11-letra-inicial")
    }
}

class CacaPalavrasTelaTest : TelaTestBase() {
    @Test
    fun `todo tema em todo nivel pode ser concluido, tambem com a letra maior`() {
        comFamilia()
        repo.mudar { d -> d.copy(ajustes = d.ajustes.copy(escala = 1.12f)) }
        abrir()
        NivelDeCaca.entries.forEach { n ->
            repo.mudar { d -> d.copy(ajustes = d.ajustes.copy(nivelDoCaca = n)) }
            app.temasDeCaca(repo.dados.value).forEach { t ->
                app.cacar(t)
                tela.waitForIdle()
                assertEquals("${t.id} $n", Tela.Treino, app.tela)
                terminarTreino()
                assertTrue("${t.id} $n", app.tela is Tela.Fim)
            }
        }
        assertEquals("Caça-palavras", app.trilha.tituloDe(repo.dados.value.sessoes.last().licao))
    }

    @Test
    fun `do inicio ao fim, com engano e ajuda, e so a fala conta`() {
        repo.mudar { d -> d.copy(memorias = listOf("quero-cafe", "quero-agua", "estou-fome").associate { "f:$it" to Memoria(2) }) }
        abrir()
        tela.onNodeWithText("Jogos").performClick()
        tela.onNodeWithText("Caça-palavras").performClick()
        foto("50-caca-temas")
        tela.onNodeWithText("Difícil").performClick()
        assertEquals(NivelDeCaca.DIFICIL, repo.dados.value.ajustes.nivelDoCaca)
        avancarRelogio()
        tela.onNodeWithText("Minhas frases").performClick()
        tela.waitForIdle()
        val e = app.treino!!.atual as Exercicio.Cacar
        foto("51-caca-inicio")

        // Um engano não conta, não trava e não apaga nada.
        val vazia = e.grade.letras.indices.first { c -> e.grade.lugares.none { c in it } }
        val longe = e.grade.letras.indices.last { c -> e.grade.achar(vazia, c) == null && e.grade.distancia(vazia, c) > 1 }
        tocarNaCasa(e, vazia); tocarNaCasa(e, longe)
        tela.onNodeWithText("Quase! Tente de novo.").assertIsDisplayed()
        tocarNaCasa(e, longe) // desmarca

        // A pista fala a situação; a ajuda, a palavra. Depois acende a primeira letra e a palavra toda.
        tela.onNodeWithTag("pista:1").performClick()
        assertEquals(Fala.Texto(e.palavras[1].dica), voz.ditas.last())
        repeat(2) { avancarRelogio(); tela.onNodeWithTag("ajuda").performClick() }
        assertEquals(e.palavras[1].fala, voz.ditas.last())
        foto("52-caca-primeira-letra")
        avancarRelogio(); tela.onNodeWithTag("ajuda").performClick()
        tocarNasPontas(e, e.grade.lugares[1])
        assertEquals("ao achar, volta à frase inteira", Fala.Texto(e.palavras[1].frase!!), voz.ditas.last())
        tocarNaCasa(e, e.grade.lugares[0].first())
        foto("53-caca-achou-uma")
        tocarNaCasa(e, e.grade.lugares[0].first())
        assertTrue("achar no quadro não é falar", app.treino!!.resultados.isEmpty())
        resolverRestantes(e, setOf(1))
        foto("54-caca-achou-todas")
        tela.onNodeWithTag("continuar").performClick()
        tela.waitForIdle()

        val falas = app.treino!!.fila.drop(1)
        assertEquals(3, falas.size)
        assertTrue(falas.all { it is Exercicio.Dizer && e.palavras.any { p -> p.chave == it.chave } })
        foto("55-caca-falar")
        terminarTreino()
        assertEquals(1, repo.dados.value.sessoes.size)
        assertEquals("dia-1", app.sugestao(repo.dados.value).id)
    }

    @Test
    fun `figuras e nivel facil`() {
        comFamilia()
        abrir()
        fun ver(tema: String, nivel: NivelDeCaca, nome: String) {
            repo.mudar { d -> d.copy(ajustes = d.ajustes.copy(nivelDoCaca = nivel), memorias = mapOf("p:gato" to Memoria(3), "p:vaca" to Memoria(2))) }
            app.cacar(app.temasDeCaca(repo.dados.value).first { it.id == tema })
            tela.waitForIdle()
            foto(nome)
        }
        ver("bichos", NivelDeCaca.FACIL, "56-caca-facil")
        ver("bichos", NivelDeCaca.MEDIO, "57-caca-medio")
        ver("comida", NivelDeCaca.DIFICIL, "58-caca-dificil")
    }

    private fun resolverRestantes(e: Exercicio.Cacar, menos: Set<Int>) =
        e.grade.lugares.forEachIndexed { i, casas -> if (i !in menos) tocarNasPontas(e, casas) }
}

class QuemFazTelaTest : TelaTestBase() {
    @Test
    fun `do inicio ao fim, pelos jogos`() {
        comFamilia()
        abrir()
        foto("60-inicio")
        tela.onNodeWithText("Jogos").performClick()
        foto("61-jogos")
        tela.onNodeWithText("Quem faz o quê?").performClick()
        tela.waitForIdle()
        assertEquals("quemfaz-1", app.treino!!.licao.id)
        val total = app.treino!!.fila.size
        foto("62-quem")

        // Toque duplo: o segundo não pode escolher a coisa que apareceu embaixo do dedo.
        val e = app.treino!!.atual as Exercicio.QuemFaz
        tela.onAllNodesWithTag("serve")[0].performClick()
        val escolhido = e.quem.first { it.serve }
        assertEquals(Fala.Texto("${escolhido.peca.texto} ${e.forma} o quê?"), voz.ditas.last())
        val posicao = e.quem.indexOf(escolhido)
        tela.onAllNodesWithTag(if (escolhido.oQue[posicao].serve) "serve" else "nao-serve")[escolhido.oQue.take(posicao).count { it.serve == escolhido.oQue[posicao].serve }].performClick()
        tela.onNodeWithText("${escolhido.peca.texto} ${e.forma} o quê?").assertIsDisplayed()
        assertEquals(0, tela.onAllNodesWithText("Quase! Vamos de novo.").fetchSemanticsNodes().size)
        foto("63-o-que")
        avancarRelogio()

        // Um engano só apaga o cartão; a frase certa vem inteira no fim.
        tela.onAllNodesWithTag("nao-serve")[0].performClick()
        foto("64-quase")
        tela.onAllNodesWithTag("serve")[0].performClick()
        assertEquals(Fala.Texto("${escolhido.peca.texto} ${e.forma} ${escolhido.oQue.first { it.serve }.peca.texto}"), voz.ditas.last())
        foto("65-frase")
        tela.onNodeWithTag("continuar").performClick()
        tela.waitForIdle()
        assertEquals("um deslize não faz o exercício voltar", total, app.treino!!.fila.size)

        val vistos = mutableSetOf<String>()
        while (app.tela == Tela.Treino) {
            val a = app.treino!!.atual!!
            val tipo = if (a is Exercicio.Escolha) a.instrucao.filter(Char::isLetter) else a::class.simpleName!!
            if (vistos.add(tipo)) foto("66-$tipo")
            if (a is Exercicio.Escolha) {
                tela.onNodeWithTag("certa").performClick()
                tela.onNodeWithText(a.textoCerto!!.uppercase()).assertIsDisplayed()
                if (vistos.add("$tipo-certo")) foto("67-$tipo-certo")
                tela.onNodeWithTag("continuar").performClick()
                tela.waitForIdle()
            } else resolver()
        }
        assertEquals(setOf("v:bebe", "v:come"), repo.dados.value.memorias.keys)
        assertEquals("verbo bebe", app.trilha.textoDe("v:bebe"))
    }

    @Test
    fun `depois do ultimo treino voltam os verbos mais fracos`() {
        val verbos = app.trilha.licoes.filter { it.conteudo is Conteudo.Verbos }
        repo.mudar { d ->
            d.copy(
                licoesFeitas = verbos.map { it.id }.toSet(),
                memorias = verbos.flatMap { (it.conteudo as Conteudo.Verbos).verbos }.associate { it.chave to Memoria(if (it.id in setOf("faz", "abre")) 1 else 4) },
            )
        }
        abrir()
        app.quemFaz()
        assertEquals(setOf("v:faz", "v:abre"), app.treino!!.fila.map { it.chave }.toSet())
        assertEquals("Quem faz o quê?", app.trilha.tituloDe(app.treino!!.licao.id))
    }

    @Test
    fun `tudo cabe com a letra maior, verbos firmes e enganos`() {
        comFamilia()
        val verbos = app.trilha.licoes.filter { it.conteudo is Conteudo.Verbos }
        val chaves = verbos.flatMap { l -> (l.conteudo as Conteudo.Verbos).verbos.map { it.chave } }
        repo.mudar { d -> d.copy(ajustes = d.ajustes.copy(escala = 1.12f), memorias = chaves.associateWith { Memoria(4) }) }
        abrir()
        app.ir(Tela.Jogos)
        foto("68-jogos-letra-maior")
        verbos.forEach { l ->
            app.comecar(l)
            tela.waitForIdle()
            foto("69-letra-maior-${l.id}")
            resolver(errarPrimeiro = true)
            terminarTreino()
        }
    }
}

class NavegacaoTest : TelaTestBase() {
    @Test
    fun `outras telas`() {
        comFamilia()
        repo.mudar { d ->
            d.copy(
                licoesFeitas = setOf("vogais-1", "dia-1", "dia-2", "bichos-1"),
                memorias = mapOf("p:gato" to Memoria(4, 5, 5, 99_999), "p:vaca" to Memoria(1, 4, 1, 99_999), "f:bom-dia" to Memoria(5, 6, 5, 99_999), "l:A" to Memoria(1, 3, 1, 0)),
                sessoes = List(4) { Sessao(dia - it, "bichos-1", 300, 3, 4) },
            )
        }
        abrir()
        foto("20-inicio-com-dados")
        tela.onNodeWithText("Escolher treino").performClick(); foto("21-caminho")
        app.ir(Tela.Falar); tela.waitForIdle()
        tela.onNodeWithText("Água").performClick()
        assertEquals(Fala.Texto("Eu quero água, por favor."), voz.ditas.last())
        foto("22-quero-falar")
        tela.onNodeWithText("Onde dói").performClick(); foto("22-onde-doi")
        app.ir(Tela.Familia); tela.waitForIdle(); foto("23-familia")
        tela.onNodeWithText("João").performClick(); foto("24-pessoa")
        app.ir(Tela.Adulto); tela.waitForIdle(); foto("25-adulto-pessoas")
        tela.onNodeWithText("Acompanhamento").performClick(); foto("26-acompanhamento")
        tela.onNodeWithText("Ajustes").performClick(); foto("27-ajustes")
        tela.onNodeWithText("Pessoas").performClick()
        tela.onNodeWithText("Adicionar pessoa").performClick(); foto("28-nova-pessoa")
    }

    @Test
    @Config(qualifiers = "w960dp-h600dp-land-xhdpi")
    fun `tela com zoom do Android maior continua inteira`() {
        repo.mudar { it.copy(ajustes = it.ajustes.copy(escala = 1.12f)) }
        abrir()
        foto("30-zoom-inicio")
        app.ir(Tela.Falar); tela.waitForIdle(); foto("31-zoom-falar")
        app.comecar(app.trilha.licoes.first { it.id == "casa-3" }); tela.waitForIdle(); foto("32-zoom-apresentar")
    }

    @Test
    fun `ajustes so abrem segurando`() {
        abrir()
        tela.onNodeWithText("Segure: ajustes").performClick()
        tela.waitForIdle()
        assertEquals(Tela.Inicio, app.tela)
        tela.mainClock.autoAdvance = false
        tela.onNodeWithText("Segure: ajustes").performTouchInput { down(center) }
        tela.mainClock.advanceTimeBy(1_000)
        foto("41-segurando")
        tela.mainClock.advanceTimeBy(2_000)
        assertEquals(Tela.Adulto, app.tela)
    }

    @Test
    fun `parar no meio guarda o que foi treinado`() {
        abrir()
        app.comecar(app.trilha.licoes.first { it.id == "dia-1" })
        tela.waitForIdle()
        while (app.treino!!.resultados.isEmpty()) resolver()
        tela.onNodeWithText("Parar").performClick()
        foto("40-quer-parar")
        tela.onNodeWithText("Quero parar").performClick()
        assertEquals(Tela.Inicio, app.tela)
        assertEquals(1, repo.dados.value.memorias.size)
        assertTrue(repo.dados.value.sessoes.isEmpty())
    }

    @Test
    fun `dados sobrevivem a reabertura e arquivo estragado nao derruba o app`() {
        comFamilia()
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        assertEquals(repo.dados.value, Repositorio(contexto).dados.value)
        File(contexto.filesDir, "dados.json").writeText("{estragado")
        assertTrue(Repositorio(contexto).dados.value.sessoes.isEmpty())
        assertTrue(contexto.filesDir.list()!!.any { it.startsWith("dados-com-defeito") })
    }

    @Test
    fun `uma vez por dia relembra antes de seguir`() {
        val chaves = listOf("p:gato", "p:vaca", "p:cavalo", "f:bom-dia")
        repo.mudar { d -> d.copy(licoesFeitas = setOf("dia-1"), memorias = chaves.associateWith { Memoria(1, proximoDia = dia) }) }
        assertEquals("relembrar", app.sugestao(repo.dados.value).id)
        repo.mudar { d -> d.copy(sessoes = listOf(Sessao(dia, "relembrar", 60, 1, 1))) }
        assertEquals("dia-2", app.sugestao(repo.dados.value).id)
    }

    /** O tablet dela já tem a versão 1.0: a atualização precisa abrir nas frases sem perder nada. */
    @Test
    fun `quem vem da versao antiga cai direto nas frases e nao reve vogais`() {
        File(ApplicationProvider.getApplicationContext<Application>().filesDir, "dados.json").writeText(
            """{"versao":1,"nome":"Maria","pessoas":[{"id":"1","nome":"João"}],"licoesFeitas":["vogais-1","vogais-2","bichos-1","frases1-1"],
               "memorias":{"l:A":{"forca":1,"treinos":2},"l:E":{"forca":1},"p:gato":{"forca":1},"p:vaca":{"forca":1},"p:cavalo":{"forca":1},"f:quero-agua":{"forca":2}},
               "sessoes":[{"dia":19999,"licao":"vogais-1","segundos":200,"sozinha":3,"total":3}]}""",
        )
        repo = Repositorio(ApplicationProvider.getApplicationContext())
        app = EstadoDoApp(repo, voz, hoje = { dia }, relogio = { 0 }, sorteio = Random(7))
        val d = repo.dados.value
        assertEquals("João", d.pessoas.single().nome)
        assertEquals("dia-1", app.sugestao(d).id)
        abrir()
        app.comecar(app.sugestao(d))
        tela.waitForIdle()
        terminarTreino()
        val relembrar = app.sugestao(repo.dados.value)
        assertEquals("relembrar", relembrar.id)
        app.comecar(relembrar)
        assertTrue(app.treino!!.fila.none { it.chave.startsWith("l:") })
        assertEquals("f:quero-agua", app.treino!!.fila.first().chave)
        assertEquals(2, repo.dados.value.sessoes.size)
    }

    @Test
    fun `qualquer assunto pode ser comecado, em ordem dentro dele`() {
        val d = repo.dados.value
        val livres = app.trilha.licoes.filter { app.liberada(it, d) }.map { it.id }
        assertTrue(livres.containsAll(listOf("dia-1", "gente-1", "bichos-1")))
        assertTrue("dia-2" !in livres)
    }

    @Test
    fun `montar resposta com engano e com ajuda`() {
        abrir()
        app.comecar(app.trilha.licoes.first { it.id == "dia-3" })
        tela.waitForIdle()
        while ((app.treino!!.atual as? Exercicio.Ordenar)?.pista == null) resolver()
        tela.mainClock.advanceTimeBy(600)
        val e = app.treino!!.atual as Exercicio.Ordenar
        assertEquals(Fala.Texto(e.pista!!), voz.ditas.last())
        val sobra = e.embaralhadas.first { it !in e.partes }
        tela.onNodeWithTag("peca:$sobra").performClick()
        assertEquals("o primeiro engano repete a situação", Fala.Texto(e.pista!!), voz.ditas.last())
        foto("12-resposta-engano")
        tela.mainClock.advanceTimeBy(1_000)
        tela.onNodeWithTag("ajuda").performClick()
        assertEquals("a ajuda fala a frase", Fala.Texto(e.texto!!), voz.ditas.last())
        resolver()
        assertEquals(Resultado.COM_AJUDA, app.treino!!.resultados[e.chave])
    }
}
