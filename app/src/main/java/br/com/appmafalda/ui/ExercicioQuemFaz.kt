package br.com.appmafalda.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.appmafalda.dominio.Exercicio
import br.com.appmafalda.dominio.Fala
import br.com.appmafalda.dominio.Peca
import br.com.appmafalda.dominio.Resultado
import br.com.appmafalda.som.Efeito
import br.com.appmafalda.som.Falante
import br.com.appmafalda.som.falar
import kotlinx.coroutines.delay

/** Montar a frase em volta do verbo: primeiro quem faz, depois o quê, e no fim falar a frase inteira. */
@Composable
fun ExQuemFaz(e: Exercicio.QuemFaz, voz: Falante, fim: (Resultado?) -> Unit) {
    var quem by remember { mutableStateOf<Exercicio.QuemFaz.Candidato?>(null) }
    var oQue by remember { mutableStateOf<Peca?>(null) }
    val apagadas = remember { mutableStateListOf<Peca>() }
    var erros by remember { mutableIntStateOf(0) }
    val elogio = remember { elogios.random() }

    // Funções, e não valores: os toques precisam enxergar sempre o estado de agora.
    fun texto(): String = listOfNotNull(quem?.peca?.texto, e.forma, oQue?.texto).joinToString(" ")
    fun pergunta() = if (quem == null) e.pergunta else "${texto()} o quê?"
    fun ouvir() = voz.falar(if (oQue == null) pergunta() else texto())
    LaunchedEffect(e) { delay(250); ouvir() }

    fun tocar(p: Peca, serve: Boolean, colocar: () -> Unit) {
        if (oQue != null || p in apagadas) return
        if (!serve) {
            erros++
            apagadas += p
            voz.falar("${p.texto}? Quase. Vamos de novo.", pergunta())
            return
        }
        apagadas.clear()
        colocar()
        if (oQue == null) ouvir()
        else {
            voz.efeito(Efeito.ACERTO)
            voz.falar(listOf(Fala.Pausa(500), Fala.Texto(texto())))
        }
    }

    val pronta = oQue
    Moldura(if (pronta == null) pergunta() else "Agora fale a frase", ::ouvir, rodape = {
        // São duas escolhas: um deslize é normal, só conta como dificuldade quando se repete.
        if (pronta != null) Acertou(elogio) {
            fim(if (erros == 0) Resultado.ACERTOU else if (erros == 1) Resultado.COM_AJUDA else Resultado.ERROU)
        } else if (apagadas.isNotEmpty()) Texto("Quase! Vamos de novo.", tamanho = Tamanho.Titulo, cor = Cores.Terra)
    }) {
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(20.dp), Alignment.CenterHorizontally) {
            val escolhido = quem
            if (escolhido != null && pronta != null) {
                Row(Modifier.weight(1.7f), Arrangement.spacedBy(40.dp)) {
                    listOf(escolhido.peca, pronta).forEach { p ->
                        Cartao(Modifier.fillMaxHeight().aspectRatio(1.25f), Cores.VerdeClaro, Cores.Verde) {
                            FiguraView(p.figura, Modifier.fillMaxSize().padding(16.dp))
                        }
                    }
                }
                Box(Modifier.weight(1f), Alignment.Center) { TextoQueCabe(treinado(texto()), linhas = 2) }
            } else {
                Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
                    Vaga(escolhido?.peca, "Quem?", daVez = escolhido == null, Modifier.weight(1.3f))
                    Cartao(Modifier.weight(1f).fillMaxHeight(), Cores.QueijoClaro, Cores.Queijo) {
                        TextoQueCabe(treinado(e.forma), Modifier.padding(horizontal = 16.dp))
                    }
                    Vaga(null, "O quê?", daVez = escolhido != null, Modifier.weight(1.3f))
                }
                Row(Modifier.weight(2f).fillMaxWidth(), Arrangement.spacedBy(20.dp)) {
                    // Uma lista só, sem `key`: ao trocar a pergunta o cartão continua o mesmo, e o segundo
                    // toque de uma mão trêmula é ignorado em vez de escolher o que apareceu embaixo do dedo.
                    val opcoes = escolhido?.oQue?.map { c -> Opcao(c.peca, c.serve) { oQue = c.peca } }
                        ?: e.quem.map { c -> Opcao(c.peca, c.serve) { quem = c } }
                    opcoes.forEach { o ->
                        Escolhivel(o.peca, o.serve, o.peca in apagadas, Modifier.weight(1f)) { tocar(o.peca, o.serve, o.colocar) }
                    }
                }
            }
        }
    }
}

private class Opcao(val peca: Peca, val serve: Boolean, val colocar: () -> Unit)

/** Lugar da frase: vazio, com a pergunta, ou já com a escolha dela. */
@Composable
private fun Vaga(peca: Peca?, pergunta: String, daVez: Boolean, modifier: Modifier) = Cartao(
    modifier.fillMaxHeight(),
    fundo = if (peca != null) Cores.VerdeClaro else Cores.Fundo,
    borda = if (daVez) Cores.Terra else if (peca != null) Cores.Verde else Cores.Borda,
    espessura = if (daVez) 5.dp else 3.dp,
) {
    if (peca == null) TextoQueCabe(pergunta, tamanho = Tamanho.Titulo, cor = if (daVez) Cores.Terra else Cores.TextoSuave)
    else Row(Modifier.fillMaxSize().padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        FiguraView(peca.figura, Modifier.fillMaxHeight().aspectRatio(1f))
        Box(Modifier.weight(1f), Alignment.Center) { TextoQueCabe(treinado(peca.texto), tamanho = Tamanho.Titulo) }
    }
}

@Composable
private fun Escolhivel(peca: Peca, serve: Boolean, apagada: Boolean, modifier: Modifier, tocar: () -> Unit) = Cartao(
    modifier.fillMaxHeight().alpha(if (apagada) .25f else 1f).testTag(if (serve) "serve" else "nao-serve"), onClick = tocar,
) {
    Column(Modifier.fillMaxSize().padding(12.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        FiguraView(peca.figura, Modifier.weight(1f).aspectRatio(1f))
        TextoQueCabe(treinado(peca.texto), tamanho = Tamanho.Botao)
    }
}
