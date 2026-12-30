package br.com.appmafalda.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

internal val elogios = listOf("Muito bem!", "Isso mesmo!", "Que beleza!", "Perfeito!", "Ótimo!", "Acertou!")

private fun emDuasLinhas(texto: String): String {
    val i = texto.lastIndexOf(". ")
    return if (i < 0) texto else texto.take(i + 1) + "\n" + texto.drop(i + 2)
}

/** Estrutura de todo exercício: instrução curta em cima, atividade no meio, um botão embaixo. */
@Composable
internal fun Moldura(
    instrucao: String,
    ouvir: (() -> Unit)?,
    rodape: @Composable () -> Unit,
    atividade: @Composable () -> Unit,
) = Column(Modifier.fillMaxSize().padding(start = 32.dp, end = 32.dp, bottom = 20.dp)) {
    Row(
        Modifier.fillMaxWidth().height(96.dp), Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        // A situação numa linha e a pergunta na outra.
        TextoQueCabe(emDuasLinhas(instrucao), Modifier.weight(1f, fill = false), Tamanho.Titulo, linhas = 2)
        if (ouvir != null) BotaoClaro("Ouvir", icone = "ouvir", onClick = ouvir)
    }
    Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp).testTag("atividade"), Alignment.Center) { atividade() }
    Box(Modifier.fillMaxWidth().heightIn(min = 104.dp), Alignment.Center) { rodape() }
}

@Composable
private fun Continuar(texto: String = "Continuar", onClick: () -> Unit) =
    BotaoGrande(texto, Modifier.fillMaxWidth().testTag("continuar"), onClick = onClick)

/** Depois de acertar: elogio e um botão. Nada avança sozinho; ela é quem dita o ritmo. */
@Composable
internal fun Acertou(elogio: String, seguir: () -> Unit) = Row(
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
            (e.textoCerto.takeIf { acertou } ?: e.estimulo?.texto)?.let { TextoQueCabe(treinado(it), Modifier.weight(.8f).wrapContentHeight(), linhas = 3) }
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

@Composable
fun ExNomear(e: Exercicio.Nomear, voz: Falante, gravarCom: Repositorio?, fim: (Resultado?) -> Unit) {
    val item = e.item
    FalarComAjuda(
        e, item.pergunta, item.dica, item.comeco, item.texto, item.fala, item.figura, "Você falou assim?", voz, gravarCom, fim,
    )
}

/** A mesma ajuda crescente, para uma frase inteira. A situação já é a pista de significado. */
@Composable
fun ExDizer(e: Exercicio.Dizer, voz: Falante, gravarCom: Repositorio?, fim: (Resultado?) -> Unit) = FalarComAjuda(
    // Há mais de um jeito certo de responder: o modelo é uma sugestão, não um gabarito.
    e, e.situacao, null, e.comeco, e.texto, Fala.Texto(e.texto), e.figura, "Pode falar assim:", voz, gravarCom, fim,
)

/**
 * Falar com ajuda crescente, como o fonoaudiólogo faz:
 * 1) pista de significado, se houver  2) começo  3) resposta inteira, para repetir junto.
 *
 * O app não julga a fala: reconhecimento automático erra muito com fala pós-AVC, e dizer
 * "errado" para quem falou certo desanima. Quem confere é ela, ouvindo a resposta no fim.
 */
@Composable
private fun FalarComAjuda(
    e: Exercicio,
    pergunta: String,
    dica: String?,
    comeco: String,
    resposta: String,
    fala: Fala,
    figura: Figura?,
    tituloAoConferir: String,
    voz: Falante,
    gravarCom: Repositorio?,
    fim: (Resultado?) -> Unit,
) {
    var ajuda by remember { mutableIntStateOf(0) }
    var fase by remember { mutableStateOf(Fase.TENTANDO) }
    val inteira = if (dica == null) 2 else 3
    val frase = ' ' in resposta

    fun falarAjuda() = when {
        fase == Fase.CONFERINDO || ajuda >= inteira -> voz.falar(listOf(fala))
        ajuda == inteira - 1 -> voz.falar(listOf(Fala.Texto("Começa com"), Fala.Texto(comeco, lenta = true)))
        ajuda == 1 && dica != null -> voz.falar(dica)
        else -> voz.falar(pergunta)
    }
    LaunchedEffect(e) { delay(250); falarAjuda() }

    Moldura(
        if (fase == Fase.TENTANDO) pergunta else tituloAoConferir, ::falarAjuda,
        rodape = {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(28.dp)) {
                if (fase == Fase.TENTANDO) {
                    if (ajuda < inteira) BotaoClaro("Me ajuda", Modifier.weight(1f).testTag("ajuda"), "ajuda") { ajuda++; falarAjuda() }
                    BotaoGrande("Já falei", Modifier.weight(1f).testTag("falei")) {
                        fase = Fase.CONFERINDO
                        voz.falar(listOf(fala))
                    }
                } else {
                    BotaoClaro("Ainda não", Modifier.weight(1f).testTag("ainda-nao")) {
                        // Volta com a resposta inteira à vista, para repetir junto.
                        ajuda = inteira
                        fase = Fase.TENTANDO
                        voz.falar(listOf(Fala.Texto("Tudo bem. Vamos falar juntos."), Fala.Pausa(300), fala))
                    }
                    BotaoGrande("Falei, sim!", Modifier.weight(1f).testTag("sim"), "sim") {
                        voz.efeito(Efeito.ACERTO)
                        fim(if (ajuda == 0) Resultado.ACERTOU else Resultado.COM_AJUDA)
                    }
                }
            }
        },
    ) {
        AoLadoDaFigura(figura) {
            if (fase == Fase.CONFERINDO || ajuda >= inteira) {
                TextoQueCabe(treinado(resposta), tamanho = if (frase) Tamanho.Palavra else Tamanho.Palavra * 1.35f, linhas = if (frase) 3 else 1)
            } else {
                if (ajuda == 0) Texto("Fale em voz alta. Não tenha pressa.", tamanho = Tamanho.Titulo, cor = Cores.TextoSuave)
                if (ajuda >= 1 && dica != null) Texto(dica, tamanho = Tamanho.Titulo)
                if (ajuda == inteira - 1) TextoQueCabe(
                    treinado(comeco) + "…", tamanho = if (frase) Tamanho.Palavra else Tamanho.Palavra * 1.35f, cor = Cores.Terra,
                )
            }
            if (gravarCom != null) MinhaVoz(gravarCom, voz)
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
        if (e.itens.any { it.length > 14 }) Versos(e.titulo, e.itens, atual)
        else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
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

/** Oração ou poesia: um verso de cada vez, grande, entre o anterior e o próximo. */
@Composable
private fun Versos(titulo: String, versos: List<String>, atual: Int) = Column(
    Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally,
) {
    val acabou = atual >= versos.size
    @Composable
    fun Vizinho(texto: String?) = Box(Modifier.weight(1f), Alignment.Center) {
        TextoQueCabe(treinado(texto.orEmpty()), tamanho = Tamanho.Botao, cor = Cores.TextoSuave, peso = FontWeight.Normal, linhas = 2)
    }
    Vizinho(versos.getOrNull(atual - 1).takeIf { !acabou })
    Box(Modifier.weight(2f), Alignment.Center) {
        TextoQueCabe(treinado(if (acabou) titulo else versos.getOrNull(atual) ?: titulo), cor = Cores.Verde, linhas = 2)
    }
    Vizinho(versos.getOrNull(atual + 1).takeIf { atual >= 0 })
}

// ---------------------------------------------------------------- montar

@Composable
fun ExOrdenar(e: Exercicio.Ordenar, voz: Falante, fim: (Resultado?) -> Unit) {
    val usadas = remember { mutableStateListOf<Int>() }
    var erros by remember { mutableIntStateOf(0) }
    var pediuAjuda by remember { mutableStateOf(false) }
    var errada by remember { mutableIntStateOf(-1) }
    val elogio = remember { elogios.random() }
    // Funções, e não valores: os toques precisam enxergar sempre o estado de agora.
    fun montadas() = usadas.map { e.embaralhadas[it] }
    fun pronto() = usadas.size == e.partes.size
    fun falaCerta() = e.textoDe(montadas())?.let { Fala.Texto(it) } ?: e.falaFinal
    fun ouvir() = voz.falar(listOf(if (pronto() || e.pista == null || pediuAjuda) falaCerta() else Fala.Texto(e.pista)))
    LaunchedEffect(e) { delay(250); ouvir() }
    LaunchedEffect(errada, erros) { if (errada >= 0) { delay(900); errada = -1 } }

    fun tocar(i: Int) {
        if (pronto() || i in usadas) return
        if (e.cabe(montadas(), e.embaralhadas[i])) {
            usadas += i
            if (pronto()) {
                voz.efeito(Efeito.ACERTO)
                voz.falar(listOf(Fala.Pausa(500), falaCerta()))
            } else {
                voz.falar(e.embaralhadas[i])
            }
        } else {
            erros++
            errada = i
            // No segundo engano a frase é falada: insistir no escuro só cansa.
            if (erros >= 2) pediuAjuda = true
            ouvir()
        }
    }

    val pronto = pronto()
    val texto = e.textoDe(montadas())
    Moldura(e.pista ?: e.instrucao, ::ouvir, rodape = {
        // Um deslize ao montar é normal; só conta como dificuldade quando se repete.
        if (pronto) Acertou(elogio) {
            fim(if (erros > 2) Resultado.ERROU else if (erros > 0 || pediuAjuda) Resultado.COM_AJUDA else Resultado.ACERTOU)
        } else if (e.pista != null && !pediuAjuda) {
            BotaoClaro("Me ajuda: ouvir a frase", Modifier.testTag("ajuda"), "ajuda") { pediuAjuda = true; ouvir() }
        }
    }) {
        if (pronto && texto != null) {
            AoLadoDaFigura(e.figura) {
                TextoQueCabe(treinado(texto), linhas = 3)
                Texto("Agora fale você, em voz alta.", tamanho = Tamanho.Botao, cor = Cores.TextoSuave)
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val (comFigura, letra) = arrumacao(e, maxWidth, maxHeight)
                AoLadoDaFigura(e.figura.takeIf { comFigura }) { Pecas(e, montadas(), usadas, errada, pronto, letra, ::tocar) }
            }
        }
    }
}

private val MARGEM_DO_ESPACO = 20.dp
private val MARGEM_DA_PECA = 28.dp

/**
 * Mede as peças antes de desenhar: a frase pronta tem de caber em uma linha e as peças em duas,
 * senão alguma sairia da tela. Primeiro abre mão da figura; só depois diminui a letra.
 */
@Composable
private fun arrumacao(e: Exercicio.Ordenar, largura: Dp, altura: Dp): Pair<Boolean, TextUnit> {
    val medidor = rememberTextMeasurer(cacheSize = 32)
    val densidade = LocalDensity.current
    val maiusculas = LocalMaiusculas.current
    return remember(e, largura, altura, densidade, maiusculas) {
        fun linhas(textos: List<String>, letra: TextUnit, margem: Dp, minimo: Dp, vao: Dp, cabe: Dp): Int {
            var linhas = 1
            var usado = 0.dp
            textos.forEach { t ->
                val estilo = TextStyle(fontFamily = Letra, fontSize = letra, fontWeight = FontWeight.ExtraBold)
                val texto = medidor.measure(if (maiusculas) t.uppercase() else t, estilo).size.width
                val peca = maxOf(minimo, with(densidade) { texto.toDp() } + margem * 2 + 1.dp)
                if (usado > 0.dp && usado + vao + peca > cabe) { linhas++; usado = peca }
                else usado += if (usado > 0.dp) vao + peca else peca
            }
            return linhas
        }
        fun cabe(letra: TextUnit, l: Dp) =
            linhas(e.partes, letra, MARGEM_DO_ESPACO, 120.dp, 12.dp, l) == 1 && linhas(e.embaralhadas, letra, MARGEM_DA_PECA, 140.dp, 20.dp, l) <= 2
        val aoLado = largura - altura - 40.dp
        if (e.figura != null && cabe(Tamanho.Titulo, aoLado)) true to Tamanho.Titulo
        else false to (listOf(Tamanho.Titulo, Tamanho.Botao, Tamanho.Texto).firstOrNull { cabe(it, largura) } ?: 26.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Pecas(
    e: Exercicio.Ordenar, montadas: List<String>, usadas: List<Int>, errada: Int, pronto: Boolean, letra: TextUnit, tocar: (Int) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(e.partes.size) { i ->
            val parte = montadas.getOrNull(i)
            val vez = i == montadas.size
            Cartao(
                Modifier.widthIn(min = 120.dp).height(96.dp),
                fundo = if (parte != null) Cores.VerdeClaro else Cores.Fundo,
                borda = if (vez) Cores.Terra else if (parte != null) Cores.Verde else Cores.Borda,
                espessura = if (vez) 5.dp else 3.dp,
            ) { Texto(parte?.let { treinado(it) } ?: " ", Modifier.padding(horizontal = MARGEM_DO_ESPACO), letra) }
        }
    }
    if (!pronto) FlowRow(
        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        e.embaralhadas.forEachIndexed { i, parte ->
            Cartao(
                Modifier.widthIn(min = 140.dp).height(110.dp).alpha(if (i in usadas) .15f else 1f).testTag("peca:$parte"),
                fundo = if (errada == i) Cores.Fundo else Cores.QueijoClaro,
                borda = if (errada == i) Cores.Borda else Cores.Queijo,
                onClick = { tocar(i) },
            ) { Texto(treinado(parte), Modifier.padding(horizontal = MARGEM_DA_PECA), letra, peso = FontWeight.ExtraBold) }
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
