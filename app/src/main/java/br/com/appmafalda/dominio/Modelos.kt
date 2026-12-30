package br.com.appmafalda.dominio

import kotlinx.serialization.Serializable

/** De onde vem a imagem de um cartão. */
sealed interface Figura {
    /** Figura que acompanha o app, em assets/figuras/<nome>.webp */
    data class Desenho(val nome: String) : Figura

    /** Foto guardada só no tablet. */
    data class Foto(val caminho: String) : Figura

    /** Pessoa ainda sem foto: mostra a primeira letra do nome. */
    data class Inicial(val letra: String) : Figura
}

/** Um pedaço de fala. O app sempre fala em pedaços curtos, com pausas. */
sealed interface Fala {
    data class Texto(val texto: String, val lenta: Boolean = false) : Fala

    /** Gravação de um familiar; se o arquivo falhar, fala [alternativa]. */
    data class Gravacao(val caminho: String, val alternativa: String) : Fala
    data class Pausa(val ms: Long) : Fala
}

enum class Categoria { BICHOS, COMIDA, CASA, ROUPA, CORPO, ROCA, SENTIR, FAZER, GENTE, OUTROS, FAMILIA }

/** Qualquer coisa que se treina a nomear: um objeto, um bicho ou um parente. */
data class Item(
    val chave: String,
    val texto: String,
    val silabas: List<String>,
    /** Pista de significado: ajuda a lembrar sem dizer a palavra. */
    val dica: String,
    val figura: Figura,
    val categoria: Categoria,
    val fala: Fala = Fala.Texto(texto),
    val pergunta: String = "O que é isto?",
    val textoCompleto: String? = null,
) {
    /** Pista de som: o comecinho da palavra. */
    val comeco: String get() = silabas.first()
}

enum class Resultado { ACERTOU, COM_AJUDA, ERROU }

data class Estimulo(
    val texto: String? = null,
    val figura: Figura? = null,
)

data class Opcao(val texto: String? = null, val figura: Figura? = null, val fala: Fala)

sealed interface Exercicio {
    val chave: String

    /** Conhecer a palavra: ver, ouvir e repetir. Não tem erro possível. */
    data class Apresentar(override val chave: String, val item: Item) : Exercicio

    data class ApresentarLetra(override val chave: String, val letra: String, val exemplo: Item) : Exercicio

    /** Tocar na resposta certa entre 2 a 4 opções. */
    data class Escolha(
        override val chave: String,
        val instrucao: String,
        val falas: List<Fala>,
        val estimulo: Estimulo?,
        val opcoes: List<Opcao>,
        val certa: Int,
        val falaCerta: List<Fala>,
        /** Depois do acerto, a frase inteira e certa toma o lugar da pergunta, para ler e falar. */
        val textoCerto: String? = null,
    ) : Exercicio

    /** Falar o nome da figura, com três níveis de ajuda. */
    data class Nomear(override val chave: String, val item: Item) : Exercicio

    /** Colocar pedaços (sílabas ou palavras) em ordem. */
    data class Ordenar(
        override val chave: String,
        val instrucao: String,
        val figura: Figura?,
        val partes: List<String>,
        /** As partes fora de ordem e, no nível difícil, palavras que sobram. */
        val embaralhadas: List<String>,
        val falaFinal: Fala,
        /** A situação que pede a frase. Com ela, a frase não é falada antes: é preciso pensar na resposta. */
        val pista: String? = null,
        /** A frase inteira, com pontuação, para ler e falar no fim. */
        val texto: String? = null,
        /** Outros jeitos certos de dizer com as mesmas palavras ("Por favor, me ajuda"). */
        val outrasOrdens: List<OutraOrdem> = emptyList(),
    ) : Exercicio {
        private val aceitas get() = listOf(partes) + outrasOrdens.map { it.partes }

        /** A [peca] pode vir depois das que já foram colocadas? */
        fun cabe(montadas: List<String>, peca: String): Boolean {
            val tentativa = (montadas + peca).map(String::lowercase)
            return aceitas.any { ordem -> ordem.take(tentativa.size).map(String::lowercase) == tentativa }
        }

        /** O texto da ordem que ela escolheu, com a pontuação certa. */
        fun textoDe(montadas: List<String>): String? {
            val feita = montadas.map(String::lowercase)
            return outrasOrdens.find { it.partes.map(String::lowercase) == feita }?.texto ?: texto
        }
    }

    /** Falar uma frase a partir da situação ("Você está com sede. O que você pede?"), com ajuda crescente. */
    data class Dizer(
        override val chave: String,
        val situacao: String,
        val texto: String,
        val comeco: String,
        val figura: Figura?,
    ) : Exercicio

    /** Escrever a letra com o dedo ou a caneta, por cima do modelo. */
    data class Tracar(override val chave: String, val letra: String) : Exercicio

    /** Falar junto com o app sequências que a memória guarda "de cor". */
    data class FalarJunto(override val chave: String, val titulo: String, val itens: List<String>) : Exercicio

    /** Achar no quadro de letras as palavras das figuras ou das frases. Não conta como acerto de fala. */
    data class Cacar(override val chave: String, val palavras: List<PalavraEscondida>, val grade: Grade) : Exercicio

    /**
     * "Quem planta? Planta o quê?" Montar a frase em volta do verbo. Há mais de uma resposta certa:
     * o que se treina é ligar quem faz, a ação e a coisa, e não adivinhar um gabarito.
     */
    data class QuemFaz(override val chave: String, val forma: String, val pergunta: String, val quem: List<Candidato>) : Exercicio {
        /** Quem não combina com o verbo vem sem [oQue]. */
        data class Candidato(val peca: Peca, val oQue: List<Coisa>) { val serve get() = oQue.isNotEmpty() }
        data class Coisa(val peca: Peca, val serve: Boolean)
    }

    /** Ouvir e repetir uma frase inteira. */
    data class Repetir(override val chave: String, val texto: String, val figura: Figura?) : Exercicio
}

data class OutraOrdem(val partes: List<String>, val texto: String)

@Serializable
data class Frase(
    val id: String,
    val texto: String,
    val figura: String,
    /** Um momento da vida em que se fala essa frase, sem entregar a resposta. */
    val situacao: String,
    val lacuna: String,
    /** Palavras que não servem nessa situação. */
    val errada: List<String>,
    val outrasOrdens: List<String> = emptyList(),
)

@Serializable
data class Conversa(val id: String, val pergunta: String, val resposta: String, val erradas: List<String>)

/** Alguém ou alguma coisa que entra na frase: o texto como aparece nela e a figura. */
data class Peca(val texto: String, val figura: Figura)

/** Quem faz e o que essa pessoa ou esse bicho pode fazer com o verbo. */
data class Ator(val quem: Peca, val oQue: List<Peca>)

/** Uma frase completa, com a pergunta que a estica ("Onde?" "na roça"). */
data class Cena(val quem: Peca, val oQue: Peca, val pergunta: String, val complemento: String, val erradas: List<String>)

data class Verbo(
    val id: String,
    /** Como aparece na frase: "planta". */
    val forma: String,
    val atores: List<Ator>,
    /** O que se pode dizer de qualquer pessoa da família. */
    val gente: List<Peca>,
    val naoQuem: List<Peca>,
    val naoOQue: List<Peca>,
    val cenas: List<Cena>,
) {
    val chave: String get() = "v:$id"
    fun frase(quem: Peca, oQue: Peca) = "${quem.texto} $forma ${oQue.texto}"
    fun frase(c: Cena) = "${frase(c.quem, c.oQue)} ${c.complemento}"
}

data class Ditado(val id: String, val comeco: String, val fim: String, val erradas: List<String>)
data class Sequencia(val id: String, val titulo: String, val itens: List<String>)

sealed interface Conteudo {
    data class Letras(val letras: List<String>) : Conteudo
    data class Palavras(val ids: List<String>) : Conteudo
    data class Silabas(val ids: List<String>) : Conteudo
    data class Juntos(val sequencias: List<Sequencia>) : Conteudo
    data class Frases(val frases: List<Frase>) : Conteudo
    data class Conversas(val conversas: List<Conversa>) : Conteudo
    data class Ditados(val ditados: List<Ditado>) : Conteudo
    data object Familia : Conteudo
    data class Verbos(val verbos: List<Verbo>) : Conteudo
    /** Caça-palavras: no fim, fala o que achou (o nome da figura ou a frase inteira). */
    data class Caca(val itens: List<Item>, val frases: List<Frase>, val nivel: NivelDeCaca) : Conteudo
    /** Treino montado na hora com o que já está na época de relembrar. */
    data class Revisao(val chaves: List<String>) : Conteudo
}

data class Licao(val id: String, val titulo: String, val figura: String, val conteudo: Conteudo)
data class Modulo(val id: String, val titulo: String, val figura: String, val licoes: List<Licao>)
