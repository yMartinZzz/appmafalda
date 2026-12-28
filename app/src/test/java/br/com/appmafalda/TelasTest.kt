package br.com.appmafalda

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.unit.dp
import br.com.appmafalda.dados.Dados
import br.com.appmafalda.dados.Pessoa
import br.com.appmafalda.dados.Repositorio
import br.com.appmafalda.dados.Sessao
import br.com.appmafalda.dominio.Conteudo
import br.com.appmafalda.dominio.Exercicio
import br.com.appmafalda.dominio.Fala
import br.com.appmafalda.dominio.Memoria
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
            else -> tela.onNodeWithTag("continuar").performClick()
        }
        tela.waitForIdle()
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
