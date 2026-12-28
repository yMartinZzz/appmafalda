package br.com.appmafalda.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import br.com.appmafalda.conteudo.Letras
import br.com.appmafalda.dados.Repositorio
import br.com.appmafalda.dominio.Categoria
import br.com.appmafalda.dominio.Exercicio
import br.com.appmafalda.dominio.Fala
import br.com.appmafalda.dominio.Figura
import br.com.appmafalda.dominio.Opcao
import br.com.appmafalda.dominio.Resultado
import br.com.appmafalda.som.Efeito
import br.com.appmafalda.som.Falante
import br.com.appmafalda.som.Gravador
import br.com.appmafalda.som.falar
import kotlinx.coroutines.delay

private val elogios = listOf("Muito bem!", "Isso mesmo!", "Que beleza!", "Perfeito!", "Ótimo!", "Acertou!")

/** Estrutura de todo exercício: instrução curta em cima, atividade no meio, um botão embaixo. */
@Composable
private fun Moldura(
    instrucao: String,
    ouvir: (() -> Unit)?,
    rodape: @Composable () -> Unit,
    atividade: @Composable () -> Unit,
) = Column(Modifier.fillMaxSize().padding(start = 32.dp, end = 32.dp, bottom = 20.dp)) {
    Row(
        Modifier.fillMaxWidth().height(96.dp), Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        Texto(instrucao, tamanho = Tamanho.Titulo, peso = FontWeight.ExtraBold)
        if (ouvir != null) BotaoClaro("Ouvir", icone = "ouvir", onClick = ouvir)
    }
    Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp), Alignment.Center) { atividade() }
    Box(Modifier.fillMaxWidth().heightIn(min = 104.dp), Alignment.Center) { rodape() }
}

@Composable
private fun Continuar(texto: String = "Continuar", onClick: () -> Unit) =
    BotaoGrande(texto, Modifier.fillMaxWidth().testTag("continuar"), onClick = onClick)

/** Depois de acertar: elogio e um botão. Nada avança sozinho; ela é quem dita o ritmo. */
@Composable
private fun Acertou(elogio: String, seguir: () -> Unit) = Row(
    Modifier.fillMaxWidth(), Arrangement.spacedBy(28.dp), Alignment.CenterVertically,
) {
    Icone("sim", 80.dp)
    Texto(elogio, Modifier.weight(1f), Tamanho.Titulo, Cores.Verde, FontWeight.ExtraBold)
    BotaoGrande("Continuar", Modifier.weight(1.2f).testTag("continuar"), onClick = seguir)
}

/** Figura grande à esquerda, atividade à direita. Sem figura, a atividade ocupa tudo. */
@Composable
private fun AoLadoDaFigura(figura: Figura?, atividade: @Composable ColumnScope.() -> Unit) = Row(
    Modifier.fillMaxSize(), Arrangement.spacedBy(40.dp), Alignment.CenterVertically,
) {
    if (figura != null) {
        Cartao(Modifier.fillMaxHeight().aspectRatio(1f)) {
            FiguraView(figura, Modifier.fillMaxSize().padding(if (figura is Figura.Foto) 8.dp else 28.dp))
        }
    }
    Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(20.dp, Alignment.CenterVertically), Alignment.CenterHorizontally, atividade)
}

// ---------------------------------------------------------------- conhecer

@Composable
fun ExApresentar(e: Exercicio.Apresentar, voz: Falante, seguir: () -> Unit) {
    val item = e.item
    val pessoa = item.categoria == Categoria.FAMILIA
    fun ouvir() = voz.falar(listOf(item.fala, Fala.Pausa(900), item.fala))
    LaunchedEffect(e) { ouvir() }
    Moldura("Ouça e repita", ::ouvir, { Continuar(onClick = seguir) }) {
        Row(Modifier.fillMaxSize(), Arrangement.spacedBy(48.dp), Alignment.CenterVertically) {
            Cartao(Modifier.fillMaxHeight().aspectRatio(1f), onClick = ::ouvir) {
                FiguraView(item.figura, Modifier.fillMaxSize().padding(if (pessoa) 8.dp else 28.dp), item.texto)
            }
            Column(Modifier.weight(1f), Arrangement.spacedBy(20.dp), Alignment.CenterHorizontally) {
                TextoQueCabe(treinado(item.texto), tamanho = Tamanho.Palavra * 1.35f)
                if (!pessoa && item.silabas.size > 1) {
                    TextoQueCabe(treinado(item.silabas.joinToString(" · ")), tamanho = Tamanho.Titulo, cor = Cores.Terra, peso = FontWeight.Bold)
                }
                if (pessoa) {
                    item.textoCompleto?.let { TextoQueCabe(it, tamanho = Tamanho.Titulo, cor = Cores.Terra, linhas = 2) }
                }
                Texto(item.dica, cor = Cores.TextoSuave)
            }
        }
    }
}

@Composable
fun ExApresentarLetra(e: Exercicio.ApresentarLetra, voz: Falante, seguir: () -> Unit) {
    val nome = Fala.Texto(Letras.nome(e.letra))
    fun ouvir() = voz.falar(listOf(nome, Fala.Pausa(600), nome, Fala.Texto("de"), e.exemplo.fala))
    LaunchedEffect(e) { ouvir() }
    Moldura("Ouça e repita", ::ouvir, { Continuar(onClick = seguir) }) {
        Row(Modifier.fillMaxSize(), Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            Cartao(Modifier.fillMaxHeight().aspectRatio(1f), Cores.QueijoClaro, Cores.Queijo, onClick = ::ouvir) {
                Texto(e.letra, tamanho = Tamanho.Gigante * 1.8f, peso = FontWeight.ExtraBold)
            }
            Column(Modifier.weight(1f), Arrangement.spacedBy(20.dp), Alignment.CenterHorizontally) {
                FiguraView(e.exemplo.figura, Modifier.size(230.dp))
                TextoQueCabe(treinado(e.exemplo.texto))
            }
        }
    }
}

// ---------------------------------------------------------------- escolher

@Composable
fun ExEscolha(e: Exercicio.Escolha, voz: Falante, fim: (Resultado?) -> Unit) {
    val apagadas = remember { mutableStateListOf<Int>() }
    var acertou by remember { mutableStateOf(false) }
    val elogio = remember { elogios.random() }
    fun ouvir() = voz.falar(e.falas)
    LaunchedEffect(e) { delay(250); ouvir() }

    fun tocar(i: Int) {
        if (acertou || i in apagadas) return
        if (i == e.certa) {
            acertou = true
            voz.efeito(Efeito.ACERTO)
            voz.falar(listOf(Fala.Pausa(500)) + e.falaCerta)
        } else {
            // Sem X vermelho nem buzina: a opção só se apaga, e a pergunta é repetida.
            apagadas += i
            voz.falar(listOf(Fala.Texto("Quase. Vamos de novo.")) + e.falas)
        }
    }

    Moldura(
        e.instrucao, ::ouvir,
        rodape = {
            if (acertou) Acertou(elogio) { fim(if (apagadas.isEmpty()) Resultado.ACERTOU else Resultado.ERROU) }
            else if (apagadas.isNotEmpty()) Texto("Quase! Vamos de novo.", tamanho = Tamanho.Titulo, cor = Cores.Terra)
        },
    ) {
        AoLadoDaFigura(e.estimulo?.figura) {
            e.estimulo?.texto?.let { TextoQueCabe(treinado(it), Modifier.weight(.8f).wrapContentHeight(), linhas = 3) }
            val letras = e.opcoes.all { (it.texto?.length ?: 2) == 1 }
            val empilhar = !letras && (e.estimulo?.figura != null || e.opcoes.any { (it.texto?.length ?: 0) > 12 })
            if (empilhar) {
                Column(Modifier.weight(1.7f).fillMaxWidth(), Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
                    e.opcoes.forEachIndexed { i, o ->
                        OpcaoView(
                            o, i, e.certa, acertou, i in apagadas,
                            Modifier.weight(1f, fill = false).heightIn(max = 170.dp).fillMaxSize(),
                        ) { tocar(i) }
                    }
                }
            } else {
                Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)) {
                    e.opcoes.forEachIndexed { i, o ->
                        OpcaoView(
                            o, i, e.certa, acertou, i in apagadas,
                            Modifier.weight(1f, fill = false).widthIn(max = 480.dp).fillMaxSize(),
                        ) { tocar(i) }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpcaoView(o: Opcao, i: Int, certa: Int, acertou: Boolean, apagada: Boolean, modifier: Modifier, tocar: () -> Unit) {
    val ehCerta = i == certa && acertou
    Cartao(
        modifier.testTag(if (i == certa) "certa" else "errada").alpha(if (apagada || (acertou && !ehCerta)) .25f else 1f),
        fundo = if (ehCerta) Cores.VerdeClaro else Cores.Cartao,
        borda = if (ehCerta) Cores.Verde else Cores.Borda,
        espessura = if (ehCerta) 8.dp else 3.dp,
        onClick = tocar,
    ) {
        val figura = o.figura
        if (figura != null) FiguraView(figura, Modifier.fillMaxSize().padding(20.dp))
        else TextoQueCabe(
            treinado(o.texto.orEmpty()), Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            tamanho = if (o.texto.orEmpty().length == 1) Tamanho.Gigante else Tamanho.Palavra,
        )
    }
}

// ---------------------------------------------------------------- falar

private enum class Fase { TENTANDO, CONFERINDO }

/**
 * Nomear com ajuda crescente, como o fonoaudiólogo faz:
 * 1) pista de significado  2) começo da palavra  3) a palavra inteira, para repetir junto.
 *
 * O app não julga a fala: reconhecimento automático erra muito com fala pós-AVC, e dizer
 * "errado" para quem falou certo desanima. Quem confere é ela, ouvindo a palavra no fim.
 */
@Composable
fun ExNomear(e: Exercicio.Nomear, voz: Falante, gravarCom: Repositorio?, fim: (Resultado?) -> Unit) {
    val item = e.item
    var ajuda by remember { mutableIntStateOf(0) }
    var fase by remember { mutableStateOf(Fase.TENTANDO) }

    fun falarAjuda() = when {
        fase == Fase.CONFERINDO || ajuda >= 3 -> voz.falar(listOf(item.fala))
        ajuda == 2 -> voz.falar(listOf(Fala.Texto("Começa com"), Fala.Texto(item.comeco, lenta = true)))
        ajuda == 1 -> voz.falar(item.dica)
        else -> voz.falar(item.pergunta)
    }
    LaunchedEffect(e) { delay(250); falarAjuda() }

    Moldura(
        if (fase == Fase.TENTANDO) item.pergunta else "Você falou assim?", ::falarAjuda,
        rodape = {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(28.dp)) {
                if (fase == Fase.TENTANDO) {
                    if (ajuda < 3) BotaoClaro("Me ajuda", Modifier.weight(1f).testTag("ajuda"), "ajuda") { ajuda++; falarAjuda() }
                    BotaoGrande("Já falei", Modifier.weight(1f).testTag("falei")) {
                        fase = Fase.CONFERINDO
                        voz.falar(listOf(item.fala))
                    }
                } else {
                    BotaoClaro("Ainda não", Modifier.weight(1f).testTag("ainda-nao")) {
                        // Volta com a palavra inteira à vista, para repetir junto.
                        ajuda = 3
                        fase = Fase.TENTANDO
                        voz.falar(listOf(Fala.Texto("Tudo bem. Vamos falar juntos."), Fala.Pausa(300), item.fala))
                    }
                    BotaoGrande("Falei, sim!", Modifier.weight(1f).testTag("sim"), "sim") {
                        voz.efeito(Efeito.ACERTO)
                        fim(if (ajuda == 0) Resultado.ACERTOU else Resultado.COM_AJUDA)
                    }
                }
            }
        },
    ) {
        Row(Modifier.fillMaxSize(), Arrangement.spacedBy(48.dp), Alignment.CenterVertically) {
            Cartao(Modifier.fillMaxHeight().aspectRatio(1f)) {
                FiguraView(item.figura, Modifier.fillMaxSize().padding(if (item.categoria == Categoria.FAMILIA) 8.dp else 28.dp))
            }
            Column(Modifier.weight(1f), Arrangement.spacedBy(28.dp), Alignment.CenterHorizontally) {
                if (fase == Fase.CONFERINDO || ajuda >= 3) {
                    TextoQueCabe(treinado(item.texto), tamanho = Tamanho.Palavra * 1.35f)
                } else {
                    if (ajuda == 0) Texto("Fale em voz alta. Não tenha pressa.", tamanho = Tamanho.Titulo, cor = Cores.TextoSuave)
                    if (ajuda >= 1) Texto(item.dica, tamanho = Tamanho.Titulo)
                    if (ajuda >= 2) TextoQueCabe(treinado(item.comeco) + "…", tamanho = Tamanho.Palavra * 1.35f, cor = Cores.Terra)
                }
                if (gravarCom != null) MinhaVoz(gravarCom, voz)
            }
        }
    }
}

/** Opcional (desligado de fábrica): gravar e ouvir a própria voz. A gravação é apagada ao sair do exercício. */
@Composable
private fun MinhaVoz(repositorio: Repositorio, voz: Falante) {
    val contexto = LocalContext.current
    val gravador = remember { Gravador(contexto) }
    var gravando by remember { mutableStateOf(false) }
    var arquivo by remember { mutableStateOf<String?>(null) }

    fun comecar() {
        voz.calar()
        repositorio.apagar(arquivo)
        arquivo = null
        gravando = gravador.comecar(repositorio.novoArquivo("m4a"))
    }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) comecar() }
    DisposableEffect(Unit) {
        onDispose {
            repositorio.apagar(gravador.parar()?.path)
            repositorio.apagar(arquivo)
        }
    }
    BotaoClaro(if (gravando) "Parar e ouvir" else "Gravar minha voz", icone = "microfone") {
        if (gravando) {
            gravando = false
            arquivo = gravador.parar()?.path
            arquivo?.let { voz.falar(listOf(Fala.Gravacao(it, ""))) }
        } else if (contexto.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            comecar()
        } else {
            pedir.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}

@Composable
fun ExRepetir(e: Exercicio.Repetir, voz: Falante, seguir: () -> Unit) {
    fun ouvir() = voz.falar(listOf(Fala.Texto(e.texto, lenta = true)))
    LaunchedEffect(e) { delay(250); ouvir() }
    Moldura("Fale junto comigo", ::ouvir, { Continuar(onClick = seguir) }) {
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(24.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            e.figura?.let { FiguraView(it, Modifier.weight(1.3f).aspectRatio(1f)) }
            TextoQueCabe(treinado(e.texto), Modifier.weight(1f, fill = false), linhas = 3)
        }
    }
}

/** Sequências automáticas (números, dias, meses): costumam sair com mais facilidade e destravam a fala. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExFalarJunto(e: Exercicio.FalarJunto, voz: Falante, seguir: () -> Unit) {
    var atual by remember { mutableIntStateOf(-1) }
    var rodada by remember { mutableIntStateOf(0) }
    LaunchedEffect(rodada) {
        atual = -1
        voz.dizer(listOf(Fala.Texto("Vamos falar juntos")))
        delay(500)
        e.itens.forEachIndexed { i, t ->
            atual = i
            voz.dizer(listOf(Fala.Texto(if (t.length == 1) Letras.nome(t) else t)))
            delay(550)
        }
        atual = e.itens.size
    }
    Moldura("Fale junto comigo", ouvir = null, rodape = {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(28.dp)) {
            BotaoClaro("De novo", Modifier.weight(1f), "ouvir") { voz.calar(); rodada++ }
            BotaoGrande("Continuar", Modifier.weight(1f).testTag("continuar"), onClick = seguir)
        }
    }) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            // A palavra da vez, bem grande, no mesmo lugar: não é preciso procurá-la na lista.
            Box(Modifier.height(170.dp), Alignment.Center) {
                TextoQueCabe(treinado(e.itens.getOrNull(atual) ?: e.titulo), tamanho = Tamanho.Palavra * 1.5f, cor = Cores.Verde)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                e.itens.forEachIndexed { i, t ->
                    Cartao(
                        fundo = if (i == atual) Cores.Queijo else if (i < atual) Cores.VerdeClaro else Cores.Cartao,
                        borda = if (i == atual) Cores.Terra else Cores.Borda,
                    ) { Texto(treinado(t), Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- montar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExOrdenar(e: Exercicio.Ordenar, voz: Falante, fim: (Resultado?) -> Unit) {
    var prontas by remember { mutableIntStateOf(0) }
    val usadas = remember { mutableStateListOf<Int>() }
    var erros by remember { mutableIntStateOf(0) }
    var errada by remember { mutableIntStateOf(-1) }
    val elogio = remember { elogios.random() }
    val pronto = prontas == e.partes.size
    fun ouvir() = voz.falar(listOf(e.falaFinal))
    LaunchedEffect(e) { delay(250); ouvir() }
    LaunchedEffect(errada, erros) { if (errada >= 0) { delay(900); errada = -1 } }

    fun tocar(i: Int) {
        if (pronto || i in usadas) return
        if (e.embaralhadas[i] == e.partes[prontas]) {
            usadas += i
            prontas++
            if (prontas == e.partes.size) {
                voz.efeito(Efeito.ACERTO)
                voz.falar(listOf(Fala.Pausa(500), e.falaFinal))
            } else {
                voz.falar(e.embaralhadas[i])
            }
        } else {
            erros++
            errada = i
            ouvir()
        }
    }

    Moldura(e.instrucao, ::ouvir, rodape = {
        // Um deslize ao montar é normal; só conta como dificuldade quando se repete.
        if (pronto) Acertou(elogio) {
            fim(if (erros == 0) Resultado.ACERTOU else if (erros <= 2) Resultado.COM_AJUDA else Resultado.ERROU)
        }
    }) {
        // Frases longas precisam da largura toda para as peças.
        AoLadoDaFigura(e.figura.takeIf { e.partes.size <= 4 }) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                e.partes.forEachIndexed { i, parte ->
                    val cheia = i < prontas
                    Cartao(
                        Modifier.widthIn(min = 120.dp).height(96.dp),
                        fundo = if (cheia) Cores.VerdeClaro else Cores.Fundo,
                        borda = if (i == prontas) Cores.Terra else if (cheia) Cores.Verde else Cores.Borda,
                        espessura = if (i == prontas) 5.dp else 3.dp,
                    ) { Texto(if (cheia) treinado(parte) else " ", Modifier.padding(horizontal = 20.dp), Tamanho.Titulo) }
                }
            }
            if (!pronto) FlowRow(
                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                e.embaralhadas.forEachIndexed { i, parte ->
                    val usada = i in usadas
                    Cartao(
                        Modifier.widthIn(min = 140.dp).height(110.dp).alpha(if (usada) .15f else 1f).testTag("peca:$parte"),
                        fundo = if (errada == i) Cores.Fundo else Cores.QueijoClaro,
                        borda = if (errada == i) Cores.Borda else Cores.Queijo,
                        onClick = { tocar(i) },
                    ) { Texto(treinado(parte), Modifier.padding(horizontal = 28.dp), Tamanho.Titulo, peso = FontWeight.ExtraBold) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- escrever

/** Escrever por cima da letra, com o dedo ou a S Pen. Traço livre: não há certo nem errado. */
@Composable
fun ExTracar(e: Exercicio.Tracar, voz: Falante, seguir: () -> Unit) {
    val tracos = remember { mutableStateListOf<List<Offset>>() }
    val medidor = rememberTextMeasurer()
    fun ouvir() = voz.falar(Letras.nome(e.letra))
    LaunchedEffect(e) { delay(250); voz.falar("Escreva a letra", Letras.nome(e.letra)) }
    Moldura("Escreva a letra", ::ouvir, rodape = {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(28.dp)) {
            BotaoClaro("Apagar", Modifier.weight(1f), "apagar") { tracos.clear() }
            BotaoGrande("Pronto", Modifier.weight(1f).testTag("continuar"), onClick = seguir)
        }
    }) {
        Cartao(Modifier.fillMaxHeight().aspectRatio(1.5f)) {
            Canvas(
                Modifier.fillMaxSize().testTag("lousa").pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { tracos += listOf(it) },
                        onDrag = { mudanca, _ ->
                            mudanca.consume()
                            if (tracos.isNotEmpty()) tracos[tracos.lastIndex] = tracos.last() + mudanca.position
                        },
                    )
                },
            ) {
                val letra = medidor.measure(
                    e.letra, TextStyle(fontFamily = Letra, fontWeight = FontWeight.Normal, fontSize = (size.height * .98f).toSp(), color = Cores.Borda),
                )
                drawText(letra, topLeft = Offset((size.width - letra.size.width) / 2, (size.height - letra.size.height) / 2))
                val pincel = Stroke(26.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                tracos.forEach { pontos ->
                    if (pontos.size == 1) drawCircle(Cores.Verde, 13.dp.toPx(), pontos.first())
                    else drawPath(
                        Path().apply {
                            moveTo(pontos.first().x, pontos.first().y)
                            pontos.drop(1).forEach { lineTo(it.x, it.y) }
                        },
                        Cores.Verde, style = pincel,
                    )
                }
            }
        }
    }
}
