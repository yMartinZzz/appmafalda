package br.com.appmafalda.dominio

import br.com.appmafalda.dominio.Montador.Companion.semAcento
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sign
import kotlin.random.Random

/** Passo entre uma letra e a próxima. Nunca de trás para a frente: isso treinaria a leitura ao contrário. */
enum class Direcao(val coluna: Int, val linha: Int) { DEITADA(1, 0), EM_PE(0, 1), INCLINADA(1, 1) }

@Serializable
enum class NivelDeCaca(
    val titulo: String, val colunas: Int, val linhas: Int, val palavras: Int, val maiorPalavra: Int, val direcoes: List<Direcao>,
) {
    FACIL("Fácil", 7, 6, 4, 6, listOf(Direcao.DEITADA)),
    MEDIO("Médio", 9, 7, 5, 8, listOf(Direcao.DEITADA, Direcao.EM_PE)),
    DIFICIL("Difícil", 10, 8, 5, 9, Direcao.entries),
}

data class PalavraEscondida(
    val chave: String,
    val texto: String,
    val figura: Figura?,
    /** Sem figura, a pista escrita: a frase com um espaço no lugar da palavra. */
    val pista: String,
    /** O que a voz diz ao tocar na pista, sem entregar a palavra. */
    val dica: String,
    val fala: Fala,
    /** A frase de onde a palavra saiu, para voltar a ela depois de achar. */
    val frase: String?,
    /** A palavra já aparece escrita? Senão é preciso lembrar dela antes de procurar. */
    val escrita: Boolean,
)

/** O quadro de letras. As casas são numeradas da esquerda para a direita, linha por linha. */
data class Grade(val colunas: Int, val letras: String, val lugares: List<List<Int>>, val inclina: Boolean) {
    val linhas: Int get() = letras.length / colunas

    fun distancia(a: Int, b: Int) = max(abs(a % colunas - b % colunas), abs(a / colunas - b / colunas))

    /** Linha reta mais próxima do gesto: o dedo pode sair um pouco do caminho. */
    fun linha(de: Int, ate: Int): List<Int> {
        var c = ate % colunas - de % colunas
        var l = ate / colunas - de / colunas
        val torta = inclina && abs(c) < 2 * abs(l) && abs(l) < 2 * abs(c)
        if (!torta) if (abs(c) >= abs(l)) l = 0 else c = 0
        val passos = max(abs(c), abs(l))
        return (0..passos).mapNotNull { i ->
            val coluna = de % colunas + i * c.sign
            val linha = de / colunas + i * l.sign
            if (coluna in 0 until colunas && linha in 0 until linhas) linha * colunas + coluna else null
        }
    }

    /**
     * Qual palavra foi marcada, em qualquer sentido. Aceita uma letra a mais em cada ponta e, em
     * palavra comprida, uma a menos: a mira pode falhar, e o que importa é ter achado.
     */
    fun achar(de: Int, ate: Int): Int? {
        val marcadas = linha(de, ate).toSet()
        return lugares.indices.firstOrNull { i ->
            val palavra = lugares[i].toSet()
            (palavra - marcadas).size <= (if (palavra.size >= 5) 1 else 0) && (marcadas - palavra).size <= 2
        }
    }
}

object CacaPalavras {
    const val MINIMO = 3

    /** Mais vogais e consoantes comuns, para o quadro parecer português. Sem K, W e Y. */
    private const val ENCHIMENTO = "AAAAAAEEEEEEOOOOOIIIIUUSSSRRRNNNDDDMMMTTTLLLCCCPPVVGBFHJQZX"

    /** O sorteio não pode escrever isto por acaso. */
    private val proibidas = listOf("PUTA", "PUTO", "MERDA", "BOSTA", "PORRA", "FODA", "FODE", "BUNDA", "MORTE", "MORRE")

    fun serve(texto: String, nivel: NivelDeCaca) = texto.length in 3..nivel.maiorPalavra && texto.all { it.isLetter() }

    /** Na ordem dada, sem repetir e sem palavra dentro de outra ("uva" em "chuva"). */
    fun escolher(candidatas: List<PalavraEscondida>, nivel: NivelDeCaca): List<PalavraEscondida> {
        val escolhidas = mutableListOf<PalavraEscondida>()
        for (p in candidatas) {
            if (escolhidas.size == nivel.palavras) break
            val t = simples(p.texto)
            val confunde = escolhidas.any { o -> simples(o.texto).let { t in it || it in t || t.reversed() in it || it.reversed() in t } }
            if (serve(p.texto, nivel) && !confunde) escolhidas += p
        }
        return escolhidas
    }

    /** Quase sempre dá certo de primeira. Nulo, em vez de insistir para sempre, se as palavras não couberem juntas. */
    fun montar(textos: List<String>, nivel: NivelDeCaca, sorteio: Random): Grade? {
        repeat(200) { tentar(textos.map { it.uppercase() }, nivel, sorteio)?.let { return it } }
        return null
    }

    private fun tentar(textos: List<String>, nivel: NivelDeCaca, sorteio: Random): Grade? {
        val casas = CharArray(nivel.colunas * nivel.linhas) { ' ' }
        val lugares = arrayOfNulls<List<Int>>(textos.size)
        val direcoes = nivel.direcoes.shuffled(sorteio)
        // As compridas primeiro; as direções se revezam para todas aparecerem.
        textos.indices.sortedByDescending { textos[it].length }.forEachIndexed { vez, i ->
            val preferidas = List(direcoes.size) { direcoes[(vez + it) % direcoes.size] }
            val lugar = preferidas.firstNotNullOfOrNull { d ->
                casas.indices.mapNotNull { caminho(it, d.coluna, d.linha, textos[i].length, nivel.colunas, nivel.linhas) }
                    .filter { c -> c.withIndex().all { (k, casa) -> casas[casa] == ' ' || casas[casa] == textos[i][k] } }
                    .randomOrNull(sorteio)
            } ?: return null
            lugar.forEachIndexed { k, casa -> casas[casa] = textos[i][k] }
            lugares[i] = lugar
        }
        val evitar = proibidas.filter { p -> textos.none { p in simples(it) } }
        repeat(20) {
            val letras = casas.map { if (it == ' ') ENCHIMENTO.random(sorteio) else it }.joinToString("")
            val limpa = textos.all { vezes(it, letras, nivel.colunas) == 1 } && evitar.all { vezes(it, letras, nivel.colunas) == 0 }
            if (limpa) return Grade(nivel.colunas, letras, lugares.map { it!! }, Direcao.INCLINADA in nivel.direcoes)
        }
        return null
    }

    private fun caminho(inicio: Int, dc: Int, dl: Int, tamanho: Int, colunas: Int, linhas: Int): List<Int>? {
        val c = inicio % colunas
        val l = inicio / colunas
        if (c + dc * (tamanho - 1) !in 0 until colunas || l + dl * (tamanho - 1) !in 0 until linhas) return null
        return List(tamanho) { (l + dl * it) * colunas + c + dc * it }
    }

    /** Em quantos lugares a palavra aparece, em todos os sentidos e sem olhar acento. */
    fun vezes(palavra: String, letras: String, colunas: Int): Int {
        val alvo = simples(palavra)
        val quadro = letras.map { simples(it.toString()) }.joinToString("")
        val achadas = mutableSetOf<Set<Int>>()
        for (inicio in quadro.indices) {
            if (quadro[inicio] != alvo[0]) continue
            for (dc in -1..1) for (dl in -1..1) {
                if (dc == 0 && dl == 0) continue
                val c = caminho(inicio, dc, dl, alvo.length, colunas, quadro.length / colunas) ?: continue
                if (c.withIndex().all { (k, casa) -> quadro[casa] == alvo[k] }) achadas += c.toSet()
            }
        }
        return achadas.size
    }

    private fun simples(t: String) = semAcento(t).uppercase()
}
