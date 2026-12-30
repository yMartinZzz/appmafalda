package br.com.appmafalda.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.appmafalda.EstadoDoApp
import br.com.appmafalda.Tela
import br.com.appmafalda.conteudo.Fazenda
import br.com.appmafalda.conteudo.Quadro
import br.com.appmafalda.conteudo.Recado
import br.com.appmafalda.conteudo.Vocabulario
import br.com.appmafalda.dados.Dados
import br.com.appmafalda.dados.Pessoa
import br.com.appmafalda.dominio.Conteudo
import br.com.appmafalda.dominio.Fala
import br.com.appmafalda.dominio.Figura
import br.com.appmafalda.dominio.NivelDeCaca
import br.com.appmafalda.som.Efeito
import br.com.appmafalda.som.falar
import kotlin.random.Random

// ---------------------------------------------------------------- escolher treino

@Composable
fun TelaCaminho(app: EstadoDoApp, dados: Dados) = Fundo {
    val proxima = remember(dados) { app.proximaLicao(dados) }
    val modulos = remember(dados) {
        app.trilha.modulos.filter { m -> m.licoes.any { it.conteudo != Conteudo.Familia } || dados.pessoas.any { it.foto != null } }
    }
    val lista = rememberLazyListState(modulos.indexOfFirst { m -> m.licoes.any { it.id == proxima?.id } }.coerceAtLeast(0))
    Column(Modifier.fillMaxSize()) {
        Topo("Escolher treino", { app.ir(Tela.Inicio) })
        LazyColumn(
            state = lista, contentPadding = PaddingValues(horizontal = 32.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp), modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(modulos, key = { _, m -> m.id }) { _, modulo ->
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Texto(modulo.titulo, tamanho = Tamanho.Titulo, peso = FontWeight.ExtraBold)
                    modulo.licoes.chunked(4).forEach { linha ->
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            linha.forEach { licao ->
                                val feita = licao.id in dados.licoesFeitas
                                val livre = app.liberada(licao, dados)
                                val agora = licao.id == proxima?.id
                                Cartao(
                                    Modifier.weight(1f).height(230.dp).alpha(if (livre) 1f else .35f),
                                    fundo = if (agora) Cores.QueijoClaro else if (feita) Cores.VerdeClaro else Cores.Cartao,
                                    borda = if (agora) Cores.Queijo else if (feita) Cores.Verde else Cores.Borda,
                                    espessura = if (agora) 6.dp else 3.dp,
                                    onClick = if (livre) ({ app.comecar(licao) }) else null,
                                ) {
                                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        FiguraView(Figura.Desenho(licao.figura), Modifier.size(112.dp))
                                        Spacer(Modifier.height(8.dp))
                                        TextoQueCabe(licao.titulo, tamanho = Tamanho.Texto, linhas = 2, peso = FontWeight.Bold)
                                    }
                                    if (feita) Box(Modifier.fillMaxSize().padding(10.dp), Alignment.TopEnd) { Icone("sim", 44.dp) }
                                }
                            }
                            repeat(4 - linha.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- jogos

@Composable
fun TelaJogos(app: EstadoDoApp) = Fundo {
    Column(Modifier.fillMaxSize()) {
        Topo("Jogos", { app.ir(Tela.Inicio) })
        Row(Modifier.fillMaxSize().padding(start = 32.dp, end = 32.dp, top = 8.dp, bottom = 32.dp), Arrangement.spacedBy(28.dp)) {
            Jogo("Caça-palavras", "Achar a palavra e falar", "ui_busca", Modifier.weight(1f)) { app.ir(Tela.Caca) }
            Jogo("Quem faz o quê?", "Montar a frase e falar", "fazendeira", Modifier.weight(1f)) { app.quemFaz() }
        }
    }
}

@Composable
private fun Jogo(titulo: String, explicacao: String, figura: String, modifier: Modifier, abrir: () -> Unit) =
    Cartao(modifier.fillMaxHeight(), onClick = abrir) {
        Column(Modifier.padding(24.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
            FiguraView(Figura.Desenho(figura), Modifier.size(270.dp))
            TextoQueCabe(titulo, tamanho = Tamanho.Palavra)
            Texto(explicacao, cor = Cores.TextoSuave)
        }
    }

// ---------------------------------------------------------------- caça-palavras

@Composable
fun TelaCaca(app: EstadoDoApp, dados: Dados) = Fundo {
    val temas = remember(dados) { app.temasDeCaca(dados) }
    val nivel = dados.ajustes.nivelDoCaca
    Column(Modifier.fillMaxSize()) {
        Topo("Caça-palavras", { app.ir(Tela.Jogos) })
        LazyVerticalGrid(
            GridCells.Fixed(4), Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 32.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            items(temas, key = { it.id }) { t ->
                Cartao(Modifier.height(222.dp), onClick = { app.cacar(t) }) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        FiguraView(Figura.Desenho(t.figura), Modifier.size(120.dp))
                        Spacer(Modifier.height(8.dp))
                        TextoQueCabe(t.titulo, tamanho = Tamanho.Texto, peso = FontWeight.Bold)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 18.dp), Arrangement.spacedBy(20.dp)) {
            NivelDeCaca.entries.forEach { n ->
                BotaoGrande(
                    n.titulo, Modifier.weight(1f), tamanho = Tamanho.Texto,
                    cor = if (n == nivel) Cores.Azul else Cores.Cartao,
                    corDoTexto = if (n == nivel) Color.White else Cores.Texto,
                    borda = if (n == nivel) Cores.Azul else Cores.Borda,
                ) { app.repositorio.mudar { it.copy(ajustes = it.ajustes.copy(nivelDoCaca = n)) } }
            }
        }
    }
}

// ---------------------------------------------------------------- quero falar

/** Quadro de comunicação: um toque fala por ela. Serve no dia a dia, não é exercício. */
@Composable
fun TelaFalar(app: EstadoDoApp) = Fundo {
    var pagina by remember { mutableIntStateOf(0) }
    var dita by remember { mutableStateOf<Recado?>(null) }
    fun dizer(r: Recado) {
        dita = r
        app.voz.falar(r.frase)
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 14.dp),
            Arrangement.spacedBy(20.dp), Alignment.CenterVertically,
        ) {
            BotaoClaro("Voltar", icone = "voltar") { app.ir(Tela.Inicio) }
            Cartao(
                Modifier.weight(1f).height(110.dp), Cores.QueijoClaro, Cores.Queijo,
                onClick = dita?.let { r -> { dizer(r) } },
            ) { TextoQueCabe(dita?.frase ?: "Toque no que você quer falar", Modifier.padding(horizontal = 20.dp), Tamanho.Titulo, linhas = 2) }
            BotaoGrande("Sim", icone = "sim") { dizer(Quadro.sim) }
            BotaoGrande("Não", icone = "nao", cor = Cores.Terra) { dizer(Quadro.nao) }
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp), Arrangement.spacedBy(18.dp)) {
            Quadro.paginas[pagina].recados.chunked(4).forEach { linha ->
                Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(18.dp)) {
                    linha.forEach { r ->
                        Cartao(
                            Modifier.weight(1f).fillMaxSize(),
                            fundo = if (dita == r) Cores.VerdeClaro else Cores.Cartao,
                            borda = if (dita == r) Cores.Verde else Cores.Borda,
                            onClick = { dizer(r) },
                        ) {
                            Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                FiguraView(Figura.Desenho(r.figura), Modifier.weight(1f).aspectRatio(1f))
                                Texto(r.rotulo, tamanho = Tamanho.Botao)
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 18.dp), Arrangement.spacedBy(18.dp)) {
            Quadro.paginas.forEachIndexed { i, p ->
                BotaoGrande(
                    p.titulo, Modifier.weight(1f), tamanho = Tamanho.Texto,
                    cor = if (i == pagina) Cores.Azul else Cores.Cartao,
                    corDoTexto = if (i == pagina) Color.White else Cores.Texto,
                    borda = if (i == pagina) Cores.Azul else Cores.Borda,
                ) { pagina = i }
            }
        }
    }
}

// ---------------------------------------------------------------- família

@Composable
fun TelaFamilia(app: EstadoDoApp, dados: Dados) = Fundo {
    var aberta by remember { mutableStateOf<Pessoa?>(null) }
    fun ouvir(p: Pessoa) = app.voz.falar(listOf(p.comoItem().fala))
    Column(Modifier.fillMaxSize()) {
        Topo("Minha família", { if (aberta != null) aberta = null else app.ir(Tela.Inicio) }) {
            if (dados.pessoas.any { it.foto != null }) BotaoGrande("Treinar nomes") { app.treinarFamilia() }
        }
        val p = aberta
        when {
            dados.pessoas.isEmpty() -> Column(
                Modifier.fillMaxSize().padding(48.dp), Arrangement.spacedBy(24.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
            ) {
                Icone("familia", 220.dp)
                Texto("Aqui vão ficar as fotos da família.", tamanho = Tamanho.Titulo)
                Texto("Para colocar: na tela inicial, segure o botão de ajustes.", cor = Cores.TextoSuave)
            }
            p != null -> Row(Modifier.fillMaxSize().padding(32.dp), Arrangement.spacedBy(48.dp), Alignment.CenterVertically) {
                Cartao(Modifier.weight(1f).aspectRatio(1f, matchHeightConstraintsFirst = true), onClick = { ouvir(p) }) {
                    FiguraView(p.comoItem().figura, Modifier.fillMaxSize().padding(8.dp), p.nome)
                }
                Column(Modifier.weight(1f), Arrangement.spacedBy(20.dp), Alignment.CenterHorizontally) {
                    TextoQueCabe(treinado(p.nome), tamanho = Tamanho.Palavra * 1.35f)
                    if (p.nomeCompleto.isNotBlank()) TextoQueCabe(p.nomeCompleto, tamanho = Tamanho.Titulo, cor = Cores.Terra, linhas = 2)
                    if (p.parentesco.isNotBlank()) Texto(p.parentesco, tamanho = Tamanho.Titulo, cor = Cores.TextoSuave)
                    BotaoClaro("Ouvir", icone = "ouvir") { ouvir(p) }
                }
            }
            else -> LazyVerticalGrid(
                GridCells.Fixed(4), Modifier.fillMaxSize(), contentPadding = PaddingValues(28.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp), verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                items(dados.pessoas, key = { it.id }) { pessoa ->
                    Cartao(onClick = { aberta = pessoa; ouvir(pessoa) }) {
                        Column(Modifier.padding(10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                            FiguraView(pessoa.comoItem().figura, Modifier.fillMaxWidth().aspectRatio(1f), pessoa.nome)
                            TextoQueCabe(pessoa.nome, tamanho = Tamanho.Botao, peso = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- fazenda

@Composable
fun TelaFazenda(app: EstadoDoApp, dados: Dados) {
    val treinos = dados.sessoes.size
    var tocada by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize()) {
        Paisagem()
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Quem pisa mais embaixo está mais perto, então é desenhado por último.
            Fazenda.itens.take(treinos).sortedBy { it.y }.forEach { i ->
                val lado = maxHeight * i.tamanho * 1.15f
                val item = Vocabulario.porId(i.palavra)
                FiguraView(
                    item.figura,
                    Modifier.offset(maxWidth * i.x - lado / 2, maxHeight * i.y - lado).size(lado).tocavel(descricao = item.texto) {
                        tocada = item.texto
                        app.voz.falar(listOf(item.fala))
                    },
                    item.texto,
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 16.dp),
            Arrangement.spacedBy(28.dp), Alignment.CenterVertically,
        ) {
            BotaoClaro("Voltar", icone = "voltar") { app.ir(Tela.Inicio) }
            Box(Modifier.weight(1f), Alignment.Center) {
                val aviso = tocada?.let { treinado(it) } ?: if (treinos == 0) "Treine para encher a fazenda!" else null
                aviso?.let { Cartao { Texto(it, Modifier.padding(horizontal = 32.dp, vertical = 12.dp), Tamanho.Titulo, peso = FontWeight.ExtraBold) } }
            }
            Queijos(treinos)
        }
    }
}

@Composable
private fun Queijos(quantos: Int) = Cartao(fundo = Cores.QueijoClaro, borda = Cores.Queijo) {
    Row(Modifier.padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icone("premio", 64.dp)
        Spacer(Modifier.width(14.dp))
        Texto(if (quantos == 1) "1 queijo" else "$quantos queijos", tamanho = Tamanho.Botao)
    }
}

@Composable
private fun Paisagem() = Canvas(Modifier.fillMaxSize()) {
    val (l, a) = size.width to size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF9FD3F0), Color(0xFFFDF1D3)), endY = a * .5f))
    drawCircle(Color(0x55FFD75E), a * .13f, Offset(l * .5f, a * .30f))
    drawCircle(Color(0xFFFFD75E), a * .085f, Offset(l * .5f, a * .30f))
    fun morro(cor: Color, base: Float, vararg pontos: Pair<Float, Float>) = drawPath(
        Path().apply {
            moveTo(0f, a * base)
            pontos.toList().chunked(2).forEach { (c, p) -> quadraticTo(l * c.first, a * c.second, l * p.first, a * p.second) }
            lineTo(l, a); lineTo(0f, a); close()
        },
        cor,
    )
    morro(Color(0xFFA9CF8B), .44f, .18f to .30f, .40f to .43f, .70f to .30f, 1f to .42f)
    morro(Color(0xFF8BBF6B), .52f, .30f to .42f, .55f to .52f, .80f to .60f, 1f to .47f)
    morro(Color(0xFF74AE57), .68f, .25f to .60f, .55f to .67f, .80f to .72f, 1f to .64f)
    // cerca
    val madeira = Color(0xFFA9744A)
    for (altura in listOf(.545f, .575f)) drawRect(madeira, Offset(0f, a * altura), Size(l, a * .010f))
    for (k in 0..16) drawRect(Color(0xFF8E5D38), Offset(l * k / 16f - a * .007f, a * .525f), Size(a * .014f, a * .085f))
}

// ---------------------------------------------------------------- fim do treino

@Composable
fun TelaFim(app: EstadoDoApp, dados: Dados, fim: Tela.Fim) = Fundo {
    val item = fim.novidade?.let { Vocabulario.porId(it.palavra) }
    val mensagem = when {
        item != null -> "Chegou na sua fazenda:"
        else -> "Mais um queijo para a sua banca!"
    }
    val tamanho = remember { Animatable(.3f) }
    LaunchedEffect(Unit) {
        app.voz.efeito(Efeito.CONCLUIU)
        val nome = dados.nome.ifBlank { null }
        app.voz.falar(
            buildList {
                add(Fala.Pausa(900))
                add(Fala.Texto(if (nome != null) "Parabéns, $nome!" else "Parabéns!"))
                add(Fala.Texto(mensagem))
                item?.let { add(it.fala) }
            },
        )
        tamanho.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
    }
    Confete()
    Column(
        Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 24.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally,
    ) {
        Texto("Parabéns!", tamanho = Tamanho.Palavra, cor = Cores.Verde, peso = FontWeight.ExtraBold)
        Texto(mensagem, tamanho = Tamanho.Titulo)
        FiguraView(item?.figura ?: Figura.Desenho("queijo"), Modifier.weight(1f).aspectRatio(1f).scale(tamanho.value))
        item?.let { TextoQueCabe(treinado(it.texto)) }
        if (fim.descansar) Texto("Você treinou bastante hoje. Que tal descansar?", cor = Cores.TextoSuave)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(28.dp)) {
            BotaoClaro("Ver a fazenda", Modifier.weight(1f), "fazenda") { app.ir(Tela.Fazenda) }
            // No fim do dia de treino, o caminho mais fácil passa a ser descansar.
            if (fim.descansar) BotaoGrande("Descansar", Modifier.weight(1f).testTag("seguir"), "descansar") { app.ir(Tela.Inicio) }
            else BotaoGrande("Treinar mais", Modifier.weight(1f).testTag("seguir")) { app.comecar(app.sugestao(dados)) }
        }
    }
}

/** Uma chuva só, curta e atrás do texto: festeja sem atrapalhar a leitura. */
@Composable
private fun Confete() {
    data class Papel(val x: Float, val atraso: Float, val giro: Float, val cor: Color, val lado: Float)
    val cores = listOf(Cores.Queijo, Cores.Verde, Cores.Terra, Color(0xFF6FB1DD), Color(0xFFE58FA8))
    val papeis = remember { List(70) { Papel(Random.nextFloat(), Random.nextFloat() * .4f, Random.nextFloat() * 720, cores.random(), 10 + Random.nextFloat() * 14) } }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1.4f, tween(4_500, easing = LinearEasing)) }
    Canvas(Modifier.fillMaxSize()) {
        papeis.forEach { p ->
            val y = (t.value - p.atraso) * size.height * 1.1f - 40
            if (y > -40 && y < size.height) rotate(p.giro * t.value, Offset(p.x * size.width, y)) {
                drawRect(p.cor, Offset(p.x * size.width, y), Size(p.lado.dp.toPx(), p.lado.dp.toPx() * .6f))
            }
        }
    }
}
