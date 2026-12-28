package br.com.appmafalda

import android.app.Application
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.AndroidViewModel
import br.com.appmafalda.dados.Repositorio
import br.com.appmafalda.som.VozDoTablet
import br.com.appmafalda.ui.AppMafalda

/** Mantém o treino vivo se o Android recriar a tela. */
class ModeloDoApp(app: Application) : AndroidViewModel(app) {
    val estado = EstadoDoApp(Repositorio(app), VozDoTablet(app))
    override fun onCleared() = estado.voz.encerrar()
}

class MainActivity : ComponentActivity() {
    private val modelo: ModeloDoApp by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Pensar numa palavra leva tempo: a tela não pode apagar no meio.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { AppMafalda(modelo.estado) }
    }

    override fun onResume() {
        super.onResume()
        modelo.estado.voz.verificar()
    }

    override fun onPause() {
        super.onPause()
        modelo.estado.voz.calar()
    }

    override fun onWindowFocusChanged(temFoco: Boolean) {
        super.onWindowFocusChanged(temFoco)
        // Sem barras do Android: menos distração e menos toques que saem do app.
        if (temFoco) WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
