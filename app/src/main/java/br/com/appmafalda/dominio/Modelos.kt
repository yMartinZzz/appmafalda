package br.com.appmafalda.dominio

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
    ) : Exercicio

    /** Falar o nome da figura, com três níveis de ajuda. */
    data class Nomear(override val chave: String, val item: Item) : Exercicio

    /** Colocar pedaços (sílabas ou palavras) em ordem. */
    data class Ordenar(
        override val chave: String,
        val instrucao: String,
        val figura: Figura?,
        val partes: List<String>,
        val embaralhadas: List<String>,
        val separador: String,
        val falaFinal: Fala,
    ) : Exercicio

    /** Escrever a letra com o dedo ou a caneta, por cima do modelo. */
    data class Tracar(override val chave: String, val letra: String) : Exercicio

    /** Falar junto com o app sequências que a memória guarda "de cor". */
    data class FalarJunto(override val chave: String, val titulo: String, val itens: List<String>) : Exercicio

    /** Ouvir e repetir uma frase inteira. */
    data class Repetir(override val chave: String, val texto: String, val figura: Figura?) : Exercicio
}

data class Frase(val id: String, val texto: String, val figura: String, val lacuna: String, val errada: List<String>)
data class Conversa(val id: String, val pergunta: String, val resposta: String, val erradas: List<String>)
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
    /** Treino montado na hora com o que já está na época de relembrar. */
    data class Revisao(val chaves: List<String>) : Conteudo
}

data class Licao(val id: String, val titulo: String, val figura: String, val conteudo: Conteudo)
data class Modulo(val id: String, val titulo: String, val figura: String, val licoes: List<Licao>)
