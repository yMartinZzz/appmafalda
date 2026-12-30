package br.com.appmafalda.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.appmafalda.EstadoDoApp
import br.com.appmafalda.Tela
import br.com.appmafalda.dados.Dados
import br.com.appmafalda.dominio.Figura
import br.com.appmafalda.som.EstadoDaVoz
import java.time.LocalTime

fun saudacao(hora: Int, nome: String): String {
    val base = when (hora) {
        in 5..11 -> "Bom dia"
        in 12..17 -> "Boa tarde"
        else -> "Boa noite"
    }
    return if (nome.isBlank()) "$base!" else "$base, $nome!"
}

@Composable
fun TelaInicio(app: EstadoDoApp, dados: Dados, hora: Int = LocalTime.now().hour) {
    val sugestao = remember(dados) { app.sugestao(dados) }
    val voz by app.voz.estado.collectAsState()
    Fundo {
        Column(Modifier.fillMaxSize().padding(32.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Texto(
                    saudacao(hora, dados.nome), Modifier.weight(1f), Tamanho.Titulo,
                    peso = FontWeight.ExtraBold, alinhamento = TextAlign.Start,
                )
                if (voz == EstadoDaVoz.SEM_PORTUGUES) {
                    // Aviso para a família: sem voz o treino perde quase todo o sentido.
                    Texto("Tablet sem voz em português: abra os ajustes", tamanho = Tamanho.Adulto, cor = Cores.Terra)
                }
                BotaoDoAdulto { app.ir(Tela.Adulto) }
            }
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                // Uma única ação principal, bem maior que as outras.
                Cartao(
                    Modifier.weight(1.25f).fillMaxHeight(), Cores.Verde, Cores.Verde,
                    onClick = { app.comecar(sugestao) },
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        FiguraView(Figura.Desenho(sugestao.figura), Modifier.size(270.dp))
                        Spacer(Modifier.height(20.dp))
                        TextoQueCabe("Treinar", tamanho = Tamanho.Palavra, cor = Cores.Cartao)
                        Spacer(Modifier.height(8.dp))
                        Texto(sugestao.titulo, cor = Cores.QueijoClaro)
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    val linha = Modifier.fillMaxWidth().weight(1f)
                    Atalho("Quero falar", "conversa", linha) { app.ir(Tela.Falar) }
                    Atalho("Minha família", "familia", linha) { app.ir(Tela.Familia) }
                    Atalho("Minha fazenda", "fazenda", linha) { app.ir(Tela.Fazenda) }
                    Atalho("Escolher treino", "caminho", linha) { app.ir(Tela.Caminho) }
                    Atalho("Caça-palavras", "busca", linha) { app.ir(Tela.Caca) }
                }
            }
        }
    }
}

@Composable
private fun Atalho(texto: String, icone: String, modifier: Modifier, onClick: () -> Unit) =
    Cartao(modifier, onClick = onClick) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 32.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Icone(icone, 80.dp)
            Texto(texto, tamanho = Tamanho.Botao, alinhamento = TextAlign.Start)
        }
    }

private const val TEMPO_SEGURANDO = 2_000L

/** Só abre segurando por 2 segundos, para ela não cair nos ajustes sem querer. */
@Composable
private fun BotaoDoAdulto(abrir: () -> Unit) {
    var apertando by remember { mutableStateOf(false) }
    val progresso by animateFloatAsState(
        if (apertando) 1f else 0f, tween(if (apertando) TEMPO_SEGURANDO.toInt() else 0, easing = LinearEasing), label = "segurar",
    )
    val aoAbrir by rememberUpdatedState(abrir)
    Row(
        Modifier
            .semantics { onLongClick("Abrir ajustes da família") { aoAbrir(); true } }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    apertando = true
                    try {
                        withTimeout(TEMPO_SEGURANDO) { waitForUpOrCancellation() }
                    } catch (_: PointerEventTimeoutCancellationException) {
                        aoAbrir()
                    } finally {
                        apertando = false
                    }
                }
            }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Texto(if (apertando) "Continue segurando…" else "Segure: ajustes", tamanho = Tamanho.Adulto, cor = Cores.TextoSuave)
        Spacer(Modifier.width(12.dp))
        if (apertando) CircularProgressIndicator({ progresso }, Modifier.size(44.dp)) else Icone("ajustes", 44.dp)
    }
}
