package br.com.appmafalda.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import br.com.appmafalda.R

/** Poucas cores, todas com contraste alto (AAA para texto) sobre fundo creme, que ofusca menos que branco. */
object Cores {
    val Fundo = Color(0xFFFBF5E6)
    val Cartao = Color(0xFFFFFFFF)
    val Texto = Color(0xFF231A10)
    val TextoSuave = Color(0xFF54483A)
    val Verde = Color(0xFF1F5B33)
    val VerdeClaro = Color(0xFFDDEFD9)
    val Queijo = Color(0xFFF7C948)
    val QueijoClaro = Color(0xFFFFEDB8)
    val Terra = Color(0xFF8A3B1E)
    val Azul = Color(0xFF1D4E79)
    val Borda = Color(0xFFCDBFA5)
}

/** Atkinson Hyperlegible: desenhada para baixa visão, com letras difíceis de confundir (I l 1). O zero foi redesenhado sem risco. */
val Letra = FontFamily(
    Font(R.font.atkinson_regular, FontWeight.Normal),
    Font(R.font.atkinson_bold, FontWeight.Bold),
    Font(R.font.atkinson_extrabold, FontWeight.ExtraBold),
)

object Tamanho {
    val Gigante = 150.sp
    val Palavra = 76.sp
    val Titulo = 46.sp
    val Botao = 38.sp
    val Texto = 32.sp
    val Adulto = 20.sp
}

val LocalMaiusculas = staticCompositionLocalOf { true }

/** Texto de treino: em letra de forma maiúscula, se a família assim preferir. */
@Composable
fun treinado(texto: String): String = if (LocalMaiusculas.current) texto.uppercase() else texto

private val LARGURA = 1280f
private val ALTURA = 752f

/**
 * O desenho é feito para o Galaxy Tab S7 FE deitado (1280 x 800 dp, menos a barra do Android).
 * Se o "zoom da tela" do aparelho estiver em outro valor, tudo é reduzido ou ampliado por igual,
 * então nada sai da tela nem fica cortado.
 */
@Composable
fun TemaMafalda(maiusculas: Boolean, escala: Float, conteudo: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Cores.Verde, onPrimary = Color.White,
            background = Cores.Fundo, onBackground = Cores.Texto,
            surface = Cores.Cartao, onSurface = Cores.Texto,
            secondary = Cores.Azul, tertiary = Cores.Terra,
            secondaryContainer = Cores.Queijo, onSecondaryContainer = Cores.Texto,
            surfaceContainerHigh = Cores.Cartao, surfaceContainerHighest = Cores.QueijoClaro, onSurfaceVariant = Cores.TextoSuave,
        ),
        typography = Typography().run {
            fun TextStyle.nossa() = copy(fontFamily = Letra)
            copy(
                bodyLarge = bodyLarge.nossa(), bodyMedium = bodyMedium.nossa(), bodySmall = bodySmall.nossa(),
                labelLarge = labelLarge.nossa(), labelMedium = labelMedium.nossa(), labelSmall = labelSmall.nossa(),
                titleLarge = titleLarge.nossa(), titleMedium = titleMedium.nossa(), headlineSmall = headlineSmall.nossa(),
            )
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val atual = LocalDensity.current
            val fator = minOf(maxWidth.value / LARGURA, maxHeight.value / ALTURA)
            CompositionLocalProvider(
                LocalDensity provides Density(atual.density * fator, escala),
                LocalMaiusculas provides maiusculas,
                content = conteudo,
            )
        }
    }
}
