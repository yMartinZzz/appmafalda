package br.com.appmafalda.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.os.SystemClock
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import br.com.appmafalda.dominio.Figura

val Canto: Shape = RoundedCornerShape(28.dp)

/** Ignora toques repetidos sem querer (tremor, dedo que escorrega). */
fun Modifier.tocavel(habilitado: Boolean = true, descricao: String? = null, onClick: () -> Unit): Modifier = composed {
    var ultimo by remember { mutableLongStateOf(-1_000L) }
    clickable(enabled = habilitado, role = Role.Button, onClickLabel = descricao) {
        val agora = SystemClock.uptimeMillis()
        if (agora - ultimo > 450) {
            ultimo = agora
            onClick()
        }
    }
}

private val memoria = LruCache<String, ImageBitmap>(80)

private fun abrir(contexto: Context, f: Figura): ImageBitmap? {
    val chave = when (f) {
        is Figura.Desenho -> "a:${f.nome}"
        is Figura.Foto -> "f:${f.caminho}"
        is Figura.Inicial -> return null
    }
    memoria.get(chave)?.let { return it }
    val bitmap = when (f) {
        is Figura.Desenho -> contexto.assets.open("figuras/${f.nome}.webp").use(BitmapFactory::decodeStream)
        is Figura.Foto -> BitmapFactory.decodeFile(f.caminho)
        is Figura.Inicial -> null
    } ?: return null
    return bitmap.asImageBitmap().also { memoria.put(chave, it) }
}

@Composable
fun FiguraView(figura: Figura, modifier: Modifier = Modifier, descricao: String? = null) {
    val contexto = LocalContext.current
    val imagem = remember(figura) { abrir(contexto, figura) }
    when {
        imagem == null -> Box(modifier.clip(Canto).background(Cores.QueijoClaro), Alignment.Center) {
            Texto((figura as? Figura.Inicial)?.letra ?: "?", tamanho = Tamanho.Palavra, peso = FontWeight.ExtraBold)
        }
        // Foto preenche o quadro; o corte privilegia a parte de cima, onde fica o rosto.
        figura is Figura.Foto -> Image(
            imagem, descricao, modifier.clip(Canto),
            contentScale = ContentScale.Crop, alignment = BiasAlignment(0f, -0.4f), filterQuality = FilterQuality.High,
        )
        else -> Image(imagem, descricao, modifier, contentScale = ContentScale.Fit, filterQuality = FilterQuality.High)
    }
}

@Composable
fun Icone(nome: String, tamanho: Dp, modifier: Modifier = Modifier) =
    FiguraView(Figura.Desenho("ui_$nome"), modifier.size(tamanho))

@Composable
fun Texto(
    texto: String,
    modifier: Modifier = Modifier,
    tamanho: TextUnit = Tamanho.Texto,
    cor: Color = Cores.Texto,
    peso: FontWeight = FontWeight.Bold,
    alinhamento: TextAlign = TextAlign.Center,
) = Text(
    texto, modifier, color = cor, textAlign = alinhamento,
    style = TextStyle(fontFamily = Letra, fontSize = tamanho, fontWeight = peso, lineHeight = 1.15.em),
)

/** Texto que diminui o necessário para caber na largura, sem nunca quebrar uma palavra no meio. */
@Composable
fun TextoQueCabe(
    texto: String,
    modifier: Modifier = Modifier,
    tamanho: TextUnit = Tamanho.Palavra,
    cor: Color = Cores.Texto,
    peso: FontWeight = FontWeight.ExtraBold,
    linhas: Int = 1,
) = androidx.compose.foundation.text.BasicText(
    texto, modifier,
    style = TextStyle(fontFamily = Letra, fontWeight = peso, color = cor, textAlign = TextAlign.Center, lineHeight = 1.15.em),
    maxLines = linhas,
    softWrap = linhas > 1,
    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(Tamanho.Adulto, tamanho),
)

@Composable
fun BotaoGrande(
    texto: String,
    modifier: Modifier = Modifier,
    icone: String? = null,
    cor: Color = Cores.Verde,
    corDoTexto: Color = Color.White,
    borda: Color? = null,
    tamanho: TextUnit = Tamanho.Botao,
    onClick: () -> Unit,
) = Surface(
    modifier.heightIn(min = 96.dp), shape = Canto, color = cor, shadowElevation = 3.dp,
    border = borda?.let { BorderStroke(3.dp, it) },
) {
    Row(
        Modifier.tocavel(onClick = onClick).padding(horizontal = 28.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) {
            Icone(icone, 56.dp)
            Spacer(Modifier.width(18.dp))
        }
        Texto(texto, tamanho = tamanho, cor = corDoTexto)
    }
}

/** Botão secundário: fundo claro, para que só uma ação chame atenção por vez. */
@Composable
fun BotaoClaro(texto: String, modifier: Modifier = Modifier, icone: String? = null, onClick: () -> Unit) =
    BotaoGrande(texto, modifier, icone, Cores.Cartao, Cores.Texto, Cores.Borda, Tamanho.Texto, onClick)

@Composable
fun Cartao(
    modifier: Modifier = Modifier,
    fundo: Color = Cores.Cartao,
    borda: Color = Cores.Borda,
    espessura: Dp = 3.dp,
    onClick: (() -> Unit)? = null,
    conteudo: @Composable () -> Unit,
) = Box(
    modifier.clip(Canto).background(fundo).border(espessura, borda, Canto)
        .then(if (onClick != null) Modifier.tocavel(onClick = onClick) else Modifier),
    Alignment.Center,
) { conteudo() }

@Composable
fun BarraDeProgresso(fracao: Float, modifier: Modifier = Modifier) = Box(
    modifier.height(26.dp).clip(RoundedCornerShape(13.dp)).background(Cores.QueijoClaro)
        .border(2.dp, Cores.Borda, RoundedCornerShape(13.dp)),
) {
    Box(
        Modifier.fillMaxHeight().fillMaxWidth(fracao.coerceIn(0.03f, 1f))
            .background(Cores.Queijo, RoundedCornerShape(13.dp)),
    )
}

/** Topo das telas secundárias: um "Voltar" escrito e o título. */
@Composable
fun Topo(titulo: String, voltar: () -> Unit, aoLado: @Composable () -> Unit = {}) = Row(
    Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(28.dp),
) {
    BotaoClaro("Voltar", icone = "voltar", onClick = voltar)
    Texto(titulo, Modifier.weight(1f), Tamanho.Titulo, peso = FontWeight.ExtraBold, alinhamento = TextAlign.Start)
    aoLado()
}

@Composable
fun Fundo(conteudo: @Composable () -> Unit) = Box(Modifier.fillMaxSize().background(Cores.Fundo)) { conteudo() }
