package br.com.appmafalda.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import br.com.appmafalda.dominio.Exercicio
import br.com.appmafalda.dominio.Fala
import br.com.appmafalda.dominio.Grade
import br.com.appmafalda.dominio.PalavraEscondida
import br.com.appmafalda.som.Efeito
import br.com.appmafalda.som.Falante
import br.com.appmafalda.som.falar
import kotlinx.coroutines.delay

/** Ajuda crescente para achar uma palavra. */
private const val PALAVRA_ESCRITA = 1
private const val PRIMEIRA_LETRA = 2
private const val PALAVRA_ACESA = 3

/**
 * Caça-palavras. Marca-se arrastando o dedo ou tocando na primeira e na última letra: quem está com
 * a mão fraca ou trêmula não precisa arrastar.
 */
@Composable
fun ExCacar(e: Exercicio.Cacar, voz: Falante, seguir: () -> Unit) {
    val achadas = remember { mutableStateListOf<Int>() }
    val ajudas = remember { mutableStateMapOf<Int, Int>() }
    var escolhida by remember { mutableIntStateOf(-1) }
    var ancora by remember { mutableStateOf<Int?>(null) }
    var gesto by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var errou by remember { mutableStateOf(false) }

    // Funções, e não valores: os toques precisam enxergar sempre o estado de agora.
    fun pronto() = achadas.size == e.palavras.size
    fun ajuda(i: Int) = maxOf(ajudas[i] ?: 0, if (e.palavras[i].escrita) PALAVRA_ESCRITA else 0)
    fun alvo() = if (escolhida >= 0 && escolhida !in achadas) escolhida else e.palavras.indices.first { it !in achadas }

    LaunchedEffect(e) {
        delay(250)
        voz.falar("Ache as palavras. Toque na primeira e na última letra.")
    }

    fun marcar(de: Int, ate: Int): Boolean {
        val i = e.grade.achar(de, ate)?.takeIf { it !in achadas }
        errou = i == null
        if (i == null) return false
        achadas += i
        escolhida = i
        voz.efeito(Efeito.ACERTO)
        voz.falar(listOf(Fala.Pausa(400), e.palavras[i].falaInteira()))
        return true
    }

    fun soltar(de: Int, ate: Int) {
        if (pronto()) return
        val inicio = ancora
        when {
            // Nenhuma palavra tem duas letras: andar uma casa só é um toque que escorregou.
            e.grade.distancia(de, ate) > 1 -> { marcar(de, ate); ancora = null }
            inicio == null -> { ancora = de; errou = false }
            inicio == de -> ancora = null
            else -> ancora = if (marcar(inicio, de)) null else de
        }
    }

    fun tocarNaPista(i: Int) {
        escolhida = i
        errou = false
        val p = e.palavras[i]
        voz.falar(listOf(if (i in achadas) p.falaInteira() else if (ajuda(i) >= PALAVRA_ESCRITA) p.fala else Fala.Texto(p.dica)))
    }

    fun ajudar() {
        val i = alvo()
        escolhida = i
        errou = false
        ajudas[i] = minOf(ajuda(i) + 1, PALAVRA_ACESA)
        voz.falar(listOf(e.palavras[i].fala))
    }

    Row(
        Modifier.fillMaxSize().padding(start = 32.dp, end = 32.dp, bottom = 20.dp).testTag("atividade"),
        Arrangement.spacedBy(28.dp),
    ) {
        val acesas = e.palavras.indices.filter { it !in achadas && ajuda(it) >= PRIMEIRA_LETRA }
        Quadro(
            e.grade,
            achadas = achadas.map { e.grade.lugares[it] },
            acesas = acesas.map { i -> e.grade.lugares[i].let { if (ajuda(i) >= PALAVRA_ACESA) it else it.take(1) } },
            marcando = gesto?.let { (a, b) -> ancora?.takeIf { e.grade.distancia(a, b) <= 1 }?.let { e.grade.linha(it, a) } ?: e.grade.linha(a, b) }
                ?: ancora?.let { listOf(it) },
            aoMarcar = { gesto = it },
            aoSoltar = ::soltar,
        )
        Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(12.dp)) {
            val ultima = escolhida.takeIf { it in achadas }
            Box(Modifier.fillMaxWidth().height(48.dp), Alignment.Center) {
                TextoQueCabe(
                    when {
                        errou -> "Quase! Tente de novo."
                        ultima != null -> if (e.palavras[ultima].frase != null) "Agora fale a frase" else "Agora fale o nome"
                        else -> "Ache as palavras"
                    },
                    tamanho = Tamanho.Botao, cor = if (ultima != null && !errou) Cores.Verde else Cores.Texto,
                )
            }
            e.palavras.forEachIndexed { i, p ->
                Pista(
                    p, achada = i in achadas, escrita = ajuda(i) >= PALAVRA_ESCRITA,
                    daVez = !pronto() && i == escolhida && i !in achadas, Modifier.weight(1f).testTag("pista:$i"),
                ) { tocarNaPista(i) }
            }
            if (pronto()) BotaoGrande("Continuar", Modifier.fillMaxWidth().testTag("continuar"), onClick = seguir)
            else BotaoClaro("Me ajuda", Modifier.fillMaxWidth().testTag("ajuda"), "ajuda", ::ajudar)
        }
    }
}

private fun PalavraEscondida.falaInteira(): Fala = frase?.let { Fala.Texto(it) } ?: fala

@Composable
private fun Pista(p: PalavraEscondida, achada: Boolean, escrita: Boolean, daVez: Boolean, modifier: Modifier, tocar: () -> Unit) = Cartao(
    modifier.fillMaxWidth().heightIn(max = 112.dp),
    fundo = if (achada) Cores.VerdeClaro else Cores.Cartao,
    borda = if (achada) Cores.Verde else if (daVez) Cores.Terra else Cores.Borda,
    espessura = if (daVez) 5.dp else 3.dp,
    onClick = tocar,
) {
    Row(
        Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 6.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        p.figura?.let { FiguraView(it, Modifier.fillMaxHeight().aspectRatio(1f)) }
        Box(Modifier.weight(1f), Alignment.Center) {
            when {
                achada && p.frase != null -> TextoQueCabe(treinado(p.frase), tamanho = Tamanho.Texto, linhas = 2)
                achada || escrita -> TextoQueCabe(treinado(p.texto), tamanho = Tamanho.Botao)
                // Um traço por letra: ajuda a lembrar sem escrever a palavra.
                p.figura != null -> TextoQueCabe(List(p.texto.length) { "_" }.joinToString(" "), tamanho = Tamanho.Botao, cor = Cores.TextoSuave)
                else -> TextoQueCabe(p.pista, tamanho = Tamanho.Texto, linhas = 2, peso = FontWeight.Bold)
            }
        }
        // A frase precisa da largura toda para a letra não encolher; o verde já diz que achou.
        if (achada && p.frase == null) Icone("sim", 48.dp)
    }
}

@Composable
private fun Quadro(
    grade: Grade,
    achadas: List<List<Int>>,
    acesas: List<List<Int>>,
    marcando: List<Int>?,
    aoMarcar: (Pair<Int, Int>?) -> Unit,
    aoSoltar: (Int, Int) -> Unit,
) {
    val medidor = rememberTextMeasurer(cacheSize = 40)
    val letras = grade.letras.map { treinado(it.toString().lowercase()) }
    Cartao(Modifier.fillMaxHeight().aspectRatio(grade.colunas / grade.linhas.toFloat())) {
        Canvas(
            Modifier.fillMaxSize().padding(10.dp).testTag("quadro").pointerInput(grade) {
                fun casa(o: Offset): Int {
                    val c = (o.x / size.width * grade.colunas).toInt().coerceIn(0, grade.colunas - 1)
                    val l = (o.y / size.height * grade.linhas).toInt().coerceIn(0, grade.linhas - 1)
                    return l * grade.colunas + c
                }
                awaitEachGesture {
                    val dedo = awaitFirstDown().also { it.consume() }
                    val inicio = casa(dedo.position)
                    var fim = inicio
                    aoMarcar(inicio to fim)
                    try {
                        while (true) {
                            // Só o primeiro dedo vale: a palma apoiada na tela não atrapalha.
                            val m = awaitPointerEvent().changes.firstOrNull { it.id == dedo.id } ?: break
                            m.consume()
                            fim = casa(m.position)
                            aoMarcar(inicio to fim)
                            if (!m.pressed) { aoSoltar(inicio, fim); break }
                        }
                    } finally {
                        aoMarcar(null)
                    }
                }
            },
        ) {
            val w = size.width / grade.colunas
            val h = size.height / grade.linhas
            fun centro(casa: Int) = Offset((casa % grade.colunas + .5f) * w, (casa / grade.colunas + .5f) * h)
            fun faixa(casas: List<Int>, fundo: Color, contorno: Color) {
                val largura = minOf(w, h) * .84f
                fita(centro(casas.first()), centro(casas.last()), contorno, largura)
                fita(centro(casas.first()), centro(casas.last()), fundo, largura - 7.dp.toPx())
            }
            acesas.forEach { faixa(it, Cores.QueijoClaro, Cores.Terra) }
            achadas.forEach { faixa(it, Cores.VerdeClaro, Cores.Verde) }
            marcando?.let { faixa(it, Cores.Queijo, Cores.Queijo) }
            val estilo = TextStyle(fontFamily = Letra, fontWeight = FontWeight.Bold, fontSize = (minOf(w, h) * .62f).toSp(), color = Cores.Texto)
            letras.forEachIndexed { i, letra ->
                val texto = medidor.measure(letra, estilo)
                drawText(texto, topLeft = centro(i) - Offset(texto.size.width / 2f, texto.size.height / 2f))
            }
        }
    }
}

private fun DrawScope.fita(de: Offset, ate: Offset, cor: Color, largura: Float) =
    if (de == ate) drawCircle(cor, largura / 2, de) else drawLine(cor, de, ate, largura, StrokeCap.Round)
