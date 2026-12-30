package br.com.appmafalda

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.com.appmafalda.conteudo.Fazenda
import br.com.appmafalda.conteudo.ItemDaFazenda
import br.com.appmafalda.conteudo.TemaDeCaca
import br.com.appmafalda.conteudo.Trilha
import br.com.appmafalda.conteudo.Verbos
import br.com.appmafalda.dados.Dados
import br.com.appmafalda.dados.Repositorio
import br.com.appmafalda.dados.Sessao
import br.com.appmafalda.dominio.CacaPalavras
import br.com.appmafalda.dominio.Conteudo
import br.com.appmafalda.dominio.Exercicio
import br.com.appmafalda.dominio.Licao
import br.com.appmafalda.dominio.Memoria
import br.com.appmafalda.dominio.Montador
import br.com.appmafalda.dominio.Resultado
import br.com.appmafalda.dominio.Revisao
import br.com.appmafalda.som.Falante
import java.time.LocalDate
import kotlin.random.Random

sealed interface Tela {
    data object Inicio : Tela
    data object Caminho : Tela
    data object Jogos : Tela
    data object Caca : Tela
    data object Falar : Tela
    data object Familia : Tela
    data object Fazenda : Tela
    data object Treino : Tela
    data class Fim(val novidade: ItemDaFazenda?, val treinos: Int, val descansar: Boolean) : Tela
    data object Adulto : Tela
}

/** Um treino em andamento. */
class Treino(val licao: Licao, exercicios: List<Exercicio>, private val sorteio: Random) {
    val fila = mutableStateListOf<Exercicio>().apply { addAll(exercicios) }
    var indice by mutableIntStateOf(0)
        private set
    val atual: Exercicio? get() = fila.getOrNull(indice)
    val progresso: Float get() = indice / fila.size.toFloat()

    private val piores = mutableMapOf<String, Resultado>()
    val resultados: Map<String, Resultado> get() = piores
    private val repetidos = mutableSetOf<Exercicio>()

    fun responder(resultado: Resultado?) {
        val e = atual ?: return
        if (resultado != null) {
            piores[e.chave] = maxOf(piores[e.chave] ?: resultado, resultado)
            // O que foi difícil volta uma única vez, mais fácil, para terminar com acerto.
            if (resultado == Resultado.ERROU && e !in repetidos) {
                val volta = Montador.facilitar(e, sorteio)
                repetidos += e
                repetidos += volta
                fila += volta
            }
        }
        indice++
    }
}

/** Todo o estado e as regras de navegação do app. */
class EstadoDoApp(
    val repositorio: Repositorio,
    val voz: Falante,
    private val hoje: () -> Long = { LocalDate.now().toEpochDay() },
    private val relogio: () -> Long = { android.os.SystemClock.elapsedRealtime() },
    private val sorteio: Random = Random.Default,
    val trilha: Trilha = Trilha(repositorio.treinosDaFamilia()),
) {
    var tela by mutableStateOf<Tela>(Tela.Inicio)
        private set
    var treino by mutableStateOf<Treino?>(null)
        private set
    private var comecou = 0L

    val dados: Dados get() = repositorio.dados.value

    fun ir(destino: Tela) {
        voz.calar()
        tela = destino
    }

    private fun familiaComFoto(d: Dados) = d.pessoas.filter { it.foto != null }.map { it.comoItem() }

    private fun montador(d: Dados = dados) = Montador(
        trilha = trilha,
        familia = familiaComFoto(d),
        forca = { d.memorias[it]?.forca ?: 0 },
        maximoDeOpcoes = d.ajustes.maximoDeOpcoes,
        sorteio = sorteio,
    )

    // ---- o que vem agora ----

    private fun disponivel(l: Licao, d: Dados) = l.conteudo != Conteudo.Familia || d.pessoas.any { it.foto != null }

    fun proximaLicao(d: Dados): Licao? = trilha.licoes.firstOrNull { it.id !in d.licoesFeitas && disponivel(it, d) }

    /** Dentro de cada assunto os treinos abrem em ordem, mas qualquer assunto pode ser começado: escolher também motiva. */
    fun liberada(l: Licao, d: Dados): Boolean = disponivel(l, d) && (
        d.ajustes.tudoLiberado || l.id in d.licoesFeitas ||
            trilha.modulos.any { m -> m.licoes.firstOrNull { it.id !in d.licoesFeitas }?.id == l.id }
        )

    private fun relembrar(d: Dados): Licao {
        val m = montador(d)
        val vencidas = Revisao.paraRelembrar(d.memorias, hoje(), m::conhece)
        val chaves = (vencidas + Revisao.maisFracas(d.memorias, m::conhece)).distinct().take(5)
        return Licao("relembrar", "Relembrar", "ui_estrela", Conteudo.Revisao(chaves))
    }

    /**
     * O botão grande decide sozinho: uma vez por dia, se houver bastante coisa na época de
     * relembrar, começa por ela; senão, segue o caminho. O primeiro treino vem antes de tudo,
     * para que quem vem de uma versão antiga já caia nas frases.
     */
    fun sugestao(d: Dados): Licao {
        val vencidas = Revisao.paraRelembrar(d.memorias, hoje(), montador(d)::conhece)
        val jaRelembrou = d.sessoes.any { it.dia == hoje() && it.licao == "relembrar" }
        val proxima = proximaLicao(d)
        val comecando = proxima != null && proxima == trilha.licoes.first()
        return if (proxima == null || (!comecando && vencidas.size >= 4 && !jaRelembrou)) relembrar(d) else proxima
    }

    fun treinarFamilia() = comecar(trilha.licoes.first { it.conteudo == Conteudo.Familia })

    /** Só os assuntos com palavras suficientes para o nível escolhido. */
    fun temasDeCaca(d: Dados): List<TemaDeCaca> = trilha.temasDeCaca(familiaComFoto(d)).filter { t ->
        val textos = t.itens.map { it.texto } + t.frases.map { it.lacuna }
        textos.map { it.lowercase() }.distinct().count { CacaPalavras.serve(it, d.ajustes.nivelDoCaca) } >= CacaPalavras.MINIMO + 1
    }

    fun cacar(t: TemaDeCaca) =
        comecar(Licao("caca-${t.id}", "Caça-palavras", t.figura, Conteudo.Caca(t.itens, t.frases, dados.ajustes.nivelDoCaca)))

    /** O próximo treino de verbos que falta; depois do último, os dois verbos mais fracos ou há mais tempo parados. */
    fun quemFaz() = comecar(
        trilha.licoes.firstOrNull { it.conteudo is Conteudo.Verbos && it.id !in dados.licoesFeitas } ?: run {
            val memorias = dados.memorias
            val fracos = Verbos.todos.sortedWith(compareBy({ memorias[it.chave]?.forca ?: 0 }, { memorias[it.chave]?.proximoDia ?: 0 }))
            Licao("quemfaz-livre", "Quem faz o quê?", "fazendeira", Conteudo.Verbos(fracos.take(2)))
        },
    )

    fun comecar(l: Licao) {
        val exercicios = montador().montar(l.conteudo)
        if (exercicios.isEmpty()) return
        voz.calar()
        treino = Treino(l, exercicios, sorteio)
        comecou = relogio()
        tela = Tela.Treino
    }

    fun responder(resultado: Resultado?) {
        val t = treino ?: return
        t.responder(resultado)
        if (t.atual == null) terminar(t)
    }

    /** Parar no meio não apaga o que já foi treinado. */
    fun parar() {
        treino?.let { guardar(it, completo = false) }
        treino = null
        ir(Tela.Inicio)
    }

    private fun terminar(t: Treino) {
        val antes = dados.sessoes.size
        guardar(t, completo = true)
        treino = null
        val minutos = minutosHoje(dados)
        ir(Tela.Fim(Fazenda.itens.getOrNull(antes), antes + 1, minutos >= dados.ajustes.minutosPorDia))
    }

    private fun guardar(t: Treino, completo: Boolean) {
        val dia = hoje()
        repositorio.mudar { d ->
            val memorias = d.memorias.toMutableMap()
            t.resultados.forEach { (chave, r) ->
                memorias[chave] = Revisao.atualizar(memorias[chave] ?: Memoria(), r, dia)
            }
            if (!completo) return@mudar d.copy(memorias = memorias)
            val sessao = Sessao(
                dia = dia,
                licao = t.licao.id,
                // Tablet esquecido ligado não conta como treino de horas.
                segundos = ((relogio() - comecou) / 1000).coerceIn(0, 30 * 60).toInt(),
                sozinha = t.resultados.count { it.value == Resultado.ACERTOU },
                total = t.resultados.size,
            )
            d.copy(memorias = memorias, sessoes = d.sessoes + sessao, licoesFeitas = d.licoesFeitas + t.licao.id)
        }
    }

    fun minutosHoje(d: Dados): Int = d.sessoes.filter { it.dia == hoje() }.sumOf { it.segundos } / 60

    fun diaDeHoje() = hoje()
}
