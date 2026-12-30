package br.com.appmafalda.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import br.com.appmafalda.EstadoDoApp
import br.com.appmafalda.Tela

@Composable
fun AppMafalda(app: EstadoDoApp) {
    val dados by app.repositorio.dados.collectAsState()
    LaunchedEffect(dados.ajustes.velocidade) { app.voz.velocidade = dados.ajustes.velocidade }
    TemaMafalda(dados.ajustes.letrasMaiusculas, dados.ajustes.escala) {
        // Na tela inicial, o "voltar" do Android não faz nada: evita que ela saia do app sem querer.
        BackHandler { if (app.tela != Tela.Inicio) app.ir(Tela.Inicio) }
        when (val t = app.tela) {
            Tela.Inicio -> TelaInicio(app, dados)
            Tela.Caminho -> TelaCaminho(app, dados)
            Tela.Jogos -> TelaJogos(app)
            Tela.Caca -> TelaCaca(app, dados)
            Tela.Falar -> TelaFalar(app)
            Tela.Familia -> TelaFamilia(app, dados)
            Tela.Fazenda -> TelaFazenda(app, dados)
            Tela.Treino -> TelaTreino(app, dados)
            is Tela.Fim -> TelaFim(app, dados, t)
            Tela.Adulto -> TelaAdulto(app, dados)
        }
    }
}
