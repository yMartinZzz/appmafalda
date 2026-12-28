package br.com.appmafalda.conteudo

import br.com.appmafalda.dominio.Categoria
import br.com.appmafalda.dominio.Categoria.*
import br.com.appmafalda.dominio.Fala
import br.com.appmafalda.dominio.Figura
import br.com.appmafalda.dominio.Item

/**
 * Banco de palavras. Uma linha por palavra:
 *   p(id, sílabas separadas por hífen, figura, pista de significado)
 *
 * Para acrescentar uma palavra, inclua a linha e rode tools/gerar_recursos.py,
 * que copia a figura do emoji indicado para assets/figuras/<id>.webp.
 * A pista não pode conter a própria palavra (há um teste que confere).
 */
object Vocabulario {
    private val lista = mutableListOf<Item>()
    private var categoria: Categoria = OUTROS

    @Suppress("UNUSED_PARAMETER")
    private fun p(id: String, silabas: String, emoji: String, dica: String, pergunta: String = "O que é isto?") {
        val partes = silabas.split("-")
        val texto = partes.joinToString("")
        lista += Item(chave(id), texto, partes, dica, Figura.Desenho(id), categoria, Fala.Texto(texto), pergunta)
    }

    fun chave(id: String) = "p:$id"

    init {
        categoria = BICHOS
        p("gato", "ga-to", "🐈", "Ele mia e gosta de carinho.")
        p("vaca", "va-ca", "🐄", "Dá leite e vive no pasto.")
        p("cavalo", "ca-va-lo", "🐎", "A gente monta nele com a sela.")
        p("galinha", "ga-li-nha", "🐔", "Ela bota ovo no terreiro.")
        p("porco", "por-co", "🐖", "Vive no chiqueiro.")
        p("cachorro", "ca-chor-ro", "🐕", "Ele late e cuida da casa.")
        p("boi", "boi", "🐂", "Puxa o carro na fazenda.")
        p("ovelha", "o-ve-lha", "🐑", "Dá a lã.")
        p("pato", "pa-to", "🦆", "Nada na lagoa e faz quá-quá.")
        p("galo", "ga-lo", "🐓", "Canta quando o dia nasce.")
        p("cabra", "ca-bra", "🐐", "Tem chifre e faz bé.")
        p("peixe", "pei-xe", "🐟", "Vive dentro do rio.")
        p("coelho", "co-e-lho", "🐇", "Tem orelha grande e come cenoura.")
        p("abelha", "a-be-lha", "🐝", "Ela faz o mel.")
        p("burro", "bur-ro", "🫏", "Parece cavalo e carrega peso.")
        p("sapo", "sa-po", "🐸", "Pula e canta perto da lagoa.")
        p("rato", "ra-to", "🐁", "É pequeno e foge do gato.")
        p("passaro", "pás-sa-ro", "🐦", "Tem asa e canta na árvore.")
        p("borboleta", "bor-bo-le-ta", "🦋", "Tem asas coloridas e pousa na flor.")
        p("zebra", "ze-bra", "🦓", "É parecida com cavalo, com listras.")

        categoria = COMIDA
        p("queijo", "quei-jo", "🧀", "É feito com leite e vai bem com goiabada..")
        p("leite", "lei-te", "🥛", "A gente tira da vaca.")
        p("cafe", "ca-fé", "☕", "Bebida preta e quente, de manhã cedo.")
        p("pao", "pão", "🥖", "Compra na padaria e passa manteiga.")
        p("ovo", "o-vo", "🥚", "A galinha é que bota.")
        p("bolo", "bo-lo", "🍰", "É doce, a gente assa no forno.")
        p("arroz", "ar-roz", "🍚", "Vai no prato junto com o feijão.")
        p("feijao", "fei-jão", "🫘", "Cozinha na panela de pressão.")
        p("carne", "car-ne", "🥩", "Vai na brasa, no churrasco.")
        p("milho", "mi-lho", "🌽", "Dele se faz pamonha.")
        p("agua", "á-gua", "💧", "A gente bebe quando tem sede.")
        p("mel", "mel", "🍯", "É bem doce. A abelha é que faz.")
        p("manteiga", "man-tei-ga", "🧈", "A gente passa no pão.")
        p("banana", "ba-na-na", "🍌", "Fruta amarela que dá em cacho.")
        p("laranja", "la-ran-ja", "🍊", "Fruta boa para fazer suco.")
        p("uva", "u-va", "🍇", "Frutinha roxa que faz vinho.")
        p("manga", "man-ga", "🥭", "Fruta que suja a boca e tem fiapo.")
        p("melancia", "me-lan-ci-a", "🍉", "Fruta grande, vermelha por dentro.")
        p("abacaxi", "a-ba-ca-xi", "🍍", "Fruta com coroa e casca que espeta.")
        p("tomate", "to-ma-te", "🍅", "É vermelho e vai na salada.")
        p("cenoura", "ce-nou-ra", "🥕", "O coelho gosta. É cor de laranja.")
        p("alho", "a-lho", "🧄", "Tempero de cheiro forte, tem dente.")
        p("cebola", "ce-bo-la", "🧅", "Faz chorar quando a gente corta.")
        p("sal", "sal", "🧂", "Tempera a comida. É branco.")

        categoria = CASA
        p("casa", "ca-sa", "🏠", "É onde a gente mora.")
        p("cama", "ca-ma", "🛏️", "A gente deita nela para dormir.")
        p("porta", "por-ta", "🚪", "A gente abre para entrar.")
        p("cadeira", "ca-dei-ra", "🪑", "Serve para sentar.")
        p("janela", "ja-ne-la", "🪟", "A gente abre para entrar vento.")
        p("colher", "co-lher", "🥄", "Serve para tomar sopa.")
        p("faca", "fa-ca", "🔪", "Serve para cortar.")
        p("panela", "pa-ne-la", "🍲", "Vai no fogão para cozinhar.")
        p("relogio", "re-ló-gio", "⏰", "Mostra as horas.")
        p("televisao", "te-le-vi-são", "📺", "Nela a gente vê a novela.")
        p("telefone", "te-le-fo-ne", "☎️", "Toca e a gente diz alô.")
        p("oculos", "ó-cu-los", "👓", "Põe no rosto para enxergar bem.")
        p("remedio", "re-mé-dio", "💊", "A gente toma para sarar.")
        p("chave", "cha-ve", "🔑", "Serve para trancar a porta.")
        p("vassoura", "vas-sou-ra", "🧹", "Serve para varrer o chão.")
        p("sabonete", "sa-bo-ne-te", "🧼", "Faz espuma na hora do banho.")
        p("chuveiro", "chu-vei-ro", "🚿", "Dele cai água para o banho.")
        p("balde", "bal-de", "🪣", "Serve para carregar água.")
        p("tesoura", "te-sou-ra", "✂️", "Serve para cortar pano e papel.")
        p("agulha", "a-gu-lha", "🪡", "Fininha, serve para costurar.")
        p("livro", "li-vro", "📖", "Tem páginas para ler.")
        p("vela", "ve-la", "🕯️", "A gente acende quando falta luz.")
        p("radio", "rá-dio", "📻", "Nele a gente ouve moda de viola.")

        categoria = ROUPA
        p("chapeu", "cha-péu", "👒", "Protege a cabeça do sol.")
        p("sapato", "sa-pa-to", "👞", "A gente calça no pé.")
        p("vestido", "ves-ti-do", "👗", "Roupa de mulher, de uma peça só.")
        p("blusa", "blu-sa", "👚", "Veste a parte de cima do corpo.")
        p("bota", "bo-ta", "👢", "Calçado alto, bom para andar no curral.")
        p("bolsa", "bol-sa", "👜", "Nela a mulher carrega as coisas.")

        categoria = CORPO
        p("mao", "mão", "✋", "Tem cinco dedos.", "Que parte do corpo é esta?")
        p("pe", "pé", "🦶", "Fica dentro do sapato.", "Que parte do corpo é esta?")
        p("olho", "o-lho", "👁️", "Serve para enxergar.", "Que parte do corpo é esta?")
        p("boca", "bo-ca", "👄", "Serve para comer e falar.", "Que parte do corpo é esta?")
        p("nariz", "na-riz", "👃", "Serve para sentir cheiro.", "Que parte do corpo é esta?")
        p("orelha", "o-re-lha", "👂", "Fica do lado da cabeça e usa brinco.", "Que parte do corpo é esta?")
        p("perna", "per-na", "🦵", "Serve para andar. Tem o joelho.", "Que parte do corpo é esta?")
        p("braco", "bra-ço", "💪", "Vai do ombro até a mão.", "Que parte do corpo é esta?")
        p("dente", "den-te", "🦷", "Serve para mastigar.", "Que parte do corpo é esta?")

        categoria = ROCA
        p("trator", "tra-tor", "🚜", "Máquina que prepara a terra.")
        p("arvore", "ár-vo-re", "🌳", "Dá sombra e fruta.")
        p("sol", "sol", "☀️", "Brilha no céu e esquenta o dia.")
        p("chuva", "chu-va", "🌧️", "Cai do céu e molha a plantação.")
        p("flor", "flor", "🌹", "É cheirosa e enfeita o jardim.")
        p("lua", "lu-a", "🌙", "Aparece no céu, de noite.")
        p("estrela", "es-tre-la", "⭐", "Brilha no céu, de noite. São muitas.")
        p("fogo", "fo-go", "🔥", "Queima a lenha e esquenta.")
        p("rio", "ri-o", "🏞️", "Tem água corrente e peixe.")
        p("ninho", "ni-nho", "🪺", "O passarinho faz para pôr os ovos.")
        p("machado", "ma-cha-do", "🪓", "Serve para rachar lenha.")
        p("carro", "car-ro", "🚗", "Tem quatro rodas e anda na estrada.")
        p("caminhao", "ca-mi-nhão", "🚚", "É grande e leva carga na estrada.")
        p("igreja", "i-gre-ja", "⛪", "Tem sino e a missa de domingo.")
        p("hospital", "hos-pi-tal", "🏥", "Lugar que tem médico e enfermeira.")
        p("xicara", "xí-ca-ra", "🍵", "Nela a gente toma café.")
        p("kiwi", "ki-wi", "🥝", "Fruta verde de casca peluda.")

        categoria = SENTIR
        p("feliz", "fe-liz", "😊", "Quando a gente está contente.", "Como a pessoa está?")
        p("triste", "tris-te", "😢", "Quando dá vontade de chorar.", "Como a pessoa está?")
        p("brava", "bra-va", "😠", "Quando a gente fica com raiva.", "Como a pessoa está?")
        p("frio", "fri-o", "🥶", "A gente sente no inverno e põe blusa.", "O que a pessoa sente?")
        p("calor", "ca-lor", "🥵", "A gente sente no sol quente.", "O que a pessoa sente?")
        p("sono", "so-no", "🥱", "Dá quando chega a hora de dormir.", "O que a pessoa sente?")
        p("dor", "dor", "🤕", "A gente sente quando machuca.", "O que a pessoa sente?")
        p("doente", "do-en-te", "🤒", "Quando tem febre e precisa de médico.", "Como a pessoa está?")
        p("medo", "me-do", "😨", "A gente sente quando leva um susto.", "O que a pessoa sente?")

        categoria = FAZER
        p("dormir", "dor-mir", "🛌", "A gente faz de noite, na cama.", "O que a pessoa faz?")
        p("andar", "an-dar", "🚶‍♀️", "A gente faz com as pernas, devagar.", "O que a pessoa faz?")
        p("correr", "cor-rer", "🏃‍♀️", "É ir bem depressa, com as pernas.", "O que a pessoa faz?")
        p("cozinhar", "co-zi-nhar", "👩‍🍳", "É fazer o almoço no fogão.", "O que a pessoa faz?")
        p("escrever", "es-cre-ver", "✍️", "A gente faz com o lápis no papel.", "O que a pessoa faz?")
        p("abracar", "a-bra-çar", "🤗", "É apertar com carinho quem a gente ama.", "O que a pessoa faz?")
        p("cantar", "can-tar", "🎤", "É soltar a voz com a música.", "O que se faz com isto?")
        p("dancar", "dan-çar", "💃", "A gente faz no baile, com a música.", "O que a pessoa faz?")
        p("rezar", "re-zar", "🙏", "É conversar com Deus.", "O que a pessoa faz?")

        categoria = GENTE
        p("mulher", "mu-lher", "👩", "Senhora, moça.", "Quem é?")
        p("homem", "ho-mem", "👨", "Senhor, moço.", "Quem é?")
        p("menino", "me-ni-no", "👦", "Garoto, criança.", "Quem é?")
        p("menina", "me-ni-na", "👧", "Garota, criança.", "Quem é?")
        p("bebe", "be-bê", "👶", "Acabou de nascer e mama.", "Quem é?")
    }

    val todos: List<Item> = lista.toList()
    private val porChave = todos.associateBy { it.chave }

    fun porId(id: String): Item = requireNotNull(porChave[chave(id)]) { "Palavra desconhecida: $id" }
    fun porChave(chave: String): Item? = porChave[chave]
}

/** Letras, o nome falado de cada uma e a palavra-exemplo. */
object Letras {
    /** O nome por extenso evita que a voz do tablet leia "E" ou "A" como palavra solta. */
    val nomes: Map<String, String> = linkedMapOf(
        "A" to "á", "B" to "bê", "C" to "cê", "D" to "dê", "E" to "é", "F" to "éfe", "G" to "gê",
        "H" to "agá", "I" to "i", "J" to "jota", "K" to "cá", "L" to "éle", "M" to "ême", "N" to "ene",
        "O" to "ó", "P" to "pê", "Q" to "quê", "R" to "érre", "S" to "ésse", "T" to "tê", "U" to "u",
        "V" to "vê", "W" to "dáblio", "X" to "xis", "Y" to "ípsilon", "Z" to "zê",
    )

    private val exemplos = mapOf(
        "A" to "abelha", "E" to "estrela", "I" to "igreja", "O" to "ovo", "U" to "uva",
        "M" to "milho", "P" to "pato", "V" to "vaca", "L" to "leite", "T" to "trator", "B" to "bolo",
        "C" to "casa", "D" to "dente", "F" to "fogo", "G" to "gato", "N" to "ninho", "R" to "rato",
        "S" to "sol", "J" to "janela", "Z" to "zebra", "Q" to "queijo", "X" to "xicara", "H" to "hospital",
        "K" to "kiwi",
    )

    val treinadas: Set<String> get() = exemplos.keys

    /** Letras de som ou desenho parecido não aparecem juntas no começo do aprendizado. */
    private val parecidas = listOf("BDP", "MN", "CQKG", "SZX", "GJ", "FV", "TD", "EI", "OU", "OQC", "UV", "IL", "VA")

    fun chave(letra: String) = "l:$letra"
    fun nome(letra: String) = nomes.getValue(letra)
    fun exemplo(letra: String): Item = Vocabulario.porId(exemplos.getValue(letra))
    fun saoParecidas(a: String, b: String) = parecidas.any { a in it && b in it }
}
