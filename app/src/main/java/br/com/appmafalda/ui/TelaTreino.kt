package br.com.appmafalda.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.appmafalda.EstadoDoApp
import br.com.appmafalda.dados.Dados
import br.com.appmafalda.dominio.Exercicio

@Composable
fun TelaTreino(app: EstadoDoApp, dados: Dados) {
    val treino = app.treino ?: return
    var querParar by remember { mutableStateOf(false) }
    BackHandler { querParar = !querParar }
    val progresso by animateFloatAsState(treino.progresso, label = "progresso")

    Fundo {
        if (querParar) {
            QuerParar(continuar = { querParar = false }, parar = app::parar)
            return@Fundo
        }
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                BotaoClaro("Parar") { app.voz.calar(); querParar = true }
                BarraDeProgresso(progresso, Modifier.weight(1f))
                Icone("premio", 72.dp)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                key(treino.indice) {
                    val fim = app::responder
                    when (val e = treino.atual) {
                        is Exercicio.Apresentar -> ExApresentar(e, app.voz) { fim(null) }
                        is Exercicio.ApresentarLetra -> ExApresentarLetra(e, app.voz) { fim(null) }
                        is Exercicio.Escolha -> ExEscolha(e, app.voz, fim)
                        is Exercicio.Nomear -> ExNomear(e, app.voz, if (dados.ajustes.microfone) app.repositorio else null, fim)
                        is Exercicio.Dizer -> ExDizer(e, app.voz, if (dados.ajustes.microfone) app.repositorio else null, fim)
                        is Exercicio.Ordenar -> ExOrdenar(e, app.voz, fim)
                        is Exercicio.QuemFaz -> ExQuemFaz(e, app.voz, fim)
                        is Exercicio.Cacar -> ExCacar(e, app.voz) { fim(null) }
                        is Exercicio.Tracar -> ExTracar(e, app.voz) { fim(null) }
                        is Exercicio.FalarJunto -> ExFalarJunto(e, app.voz) { fim(null) }
                        is Exercicio.Repetir -> ExRepetir(e, app.voz) { fim(null) }
                        null -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun QuerParar(continuar: () -> Unit, parar: () -> Unit) = Column(
    Modifier.fillMaxSize().padding(48.dp), Arrangement.spacedBy(48.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
) {
    Texto("Quer parar agora?", tamanho = Tamanho.Palavra, peso = FontWeight.ExtraBold)
    Texto("O que você já treinou fica guardado.", cor = Cores.TextoSuave)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(32.dp)) {
        BotaoClaro("Quero parar", Modifier.weight(1f), "descansar", parar)
        BotaoGrande("Continuar", Modifier.weight(1f), onClick = continuar)
    }
}
