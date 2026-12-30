package br.com.appmafalda.conteudo

import br.com.appmafalda.dominio.Ator
import br.com.appmafalda.dominio.Cena
import br.com.appmafalda.dominio.Figura
import br.com.appmafalda.dominio.Montador.Companion.semAcento
import br.com.appmafalda.dominio.Peca
import br.com.appmafalda.dominio.Verbo

/**
 * Verbos do dia a dia, com quem costuma fazer e o quê.
 *
 * O que está em `naoQuem` e `naoOQue` não pode servir para ninguém da lista, nem em sentido figurado
 * ("cortar o leite" existe, por isso não aparece). E os dois lados usam artigo do mesmo jeito, para
 * a gramática não entregar a resposta.
 */
object Verbos {
    private const val AVO_ELA = "A avó@avo_ela"
    private const val AVO_ELE = "O avô@avo_ele"
    private const val COZINHEIRA = "A cozinheira@cozinhar"

    /** "O gato" usa a figura "gato"; quando o nome é outro, ele vem depois da arroba. */
    private fun peca(t: String): Peca {
        val texto = t.substringBefore('@')
        val figura = if ('@' in t) t.substringAfter('@') else semAcento(texto.substringAfterLast(' ')).lowercase()
        return Peca(texto, Figura.Desenho(figura))
    }

    private fun ator(quem: String, vararg oQue: String) = Ator(peca(quem), oQue.map(::peca))

    /** Pergunta que estica a frase, a resposta e duas que não servem. */
    private class Mais(val quem: String, val oQue: String, val pergunta: String, val resposta: String, vararg val erradas: String)

    private fun verbo(
        forma: String, atores: List<Ator>, gente: List<String>, naoQuem: List<String>, naoOQue: List<String>, vararg mais: Mais,
    ) = Verbo(
        id = semAcento(forma), forma = forma, atores = atores, gente = gente.map(::peca),
        naoQuem = naoQuem.map(::peca), naoOQue = naoOQue.map(::peca),
        cenas = mais.map { m ->
            val a = atores.first { it.quem.texto == m.quem }
            Cena(a.quem, a.oQue.first { it.texto == m.oQue }, m.pergunta, m.resposta, m.erradas.toList())
        },
    )

    val todos: List<Verbo> = listOf(
        verbo(
            // Sem o bebê: "o bebê bebe" é um trava-língua.
            "bebe",
            listOf(ator(AVO_ELA, "café", "água", "leite"), ator("O cavalo", "água"), ator("O gato", "leite", "água"), ator("O menino", "suco", "leite", "água")),
            gente = listOf("café", "água", "suco"),
            naoQuem = listOf("A cadeira", "O sapato", "A porta", "O chapéu"),
            naoOQue = listOf("pão", "queijo", "arroz", "milho"),
            Mais("A avó", "café", "Quando?", "de manhã", "no telhado", "na gaveta"),
            Mais("O gato", "leite", "Onde?", "na cozinha", "na lua", "no guarda-chuva"),
        ),
        verbo(
            "come",
            listOf(ator("O cavalo", "milho", "cenoura"), ator("O menino", "bolo", "banana", "pão"), ator("O coelho", "cenoura"), ator("O rato", "queijo", "pão"), ator(AVO_ELE, "arroz", "feijão", "carne")),
            gente = listOf("bolo", "pão", "queijo"),
            naoQuem = listOf("O trator", "O chapéu", "A janela", "O relógio"),
            naoOQue = listOf("sapato", "livro", "chave", "sabonete"),
            Mais("O menino", "bolo", "Onde?", "na festa", "na lua", "na gaveta"),
            Mais("O avô", "feijão", "Quando?", "no almoço", "no telhado", "na janela"),
        ),
        verbo(
            "planta",
            listOf(ator("O fazendeiro", "milho", "feijão", "arroz"), ator("A fazendeira", "feijão", "cenoura", "milho"), ator(AVO_ELA, "flores@flor", "cebola", "alho"), ator(AVO_ELE, "tomate", "milho")),
            gente = listOf("flores@flor", "milho", "tomate"),
            naoQuem = listOf("O gato", "A vaca", "O peixe", "O galo"),
            naoOQue = listOf("queijo", "leite", "pão", "sapato"),
            Mais("O fazendeiro", "milho", "Onde?", "na roça", "no sofá", "na geladeira"),
            Mais("A avó", "flores", "Onde?", "no jardim", "na panela", "na gaveta"),
        ),
        verbo(
            "vende",
            listOf(ator("A fazendeira", "queijo", "leite", "ovos@ovo"), ator("O fazendeiro", "milho", "feijão", "ovos@ovo"), ator("O homem", "melancia", "laranja", "banana"), ator("A mulher", "bolo", "pão", "queijo")),
            gente = listOf("queijo", "bolo"),
            naoQuem = listOf("A ovelha", "O sapo", "A árvore", "O cavalo"),
            naoOQue = listOf("sono", "chuva", "lua", "medo"),
            Mais("A fazendeira", "queijo", "Onde?", "na feira", "no céu", "na cama"),
            Mais("O homem", "melancia", "Quando?", "no sábado", "na gaveta", "no telhado"),
        ),
        verbo(
            "faz",
            listOf(ator(AVO_ELA, "queijo", "bolo", "café"), ator(COZINHEIRA, "pão", "bolo", "arroz"), ator("A abelha", "mel"), ator("O pássaro", "ninho")),
            gente = listOf("café", "bolo", "pão"),
            naoQuem = listOf("O cavalo", "A cadeira", "O peixe", "O sapato"),
            naoOQue = listOf("estrela", "rio", "lua", "chuva"),
            Mais("A avó", "queijo", "Com o quê?", "com leite", "com areia", "com sabão"),
            Mais("O pássaro", "ninho", "Onde?", "na árvore", "na panela", "na geladeira"),
        ),
        verbo(
            "corta",
            listOf(ator(COZINHEIRA, "a cebola", "o tomate", "a carne"), ator("O homem", "a lenha", "a carne"), ator(AVO_ELA, "o bolo", "o queijo", "o pão"), ator(AVO_ELE, "a melancia", "o queijo")),
            gente = listOf("o bolo", "o queijo", "a melancia"),
            naoQuem = listOf("O gato", "A galinha", "O peixe", "A cadeira"),
            naoOQue = listOf("o fogo", "a lua", "o mel", "o suco"),
            Mais("A cozinheira", "a cebola", "Com o quê?", "com a faca", "com a colher", "com a flor"),
            Mais("O homem", "a lenha", "Com o quê?", "com o machado", "com o sabonete", "com a vela"),
        ),
        verbo(
            "abre",
            listOf(ator(AVO_ELA, "a janela", "a porta", "a bolsa"), ator("O homem", "a porta", "a janela"), ator("A menina", "o livro", "a porta"), ator("A mulher", "a bolsa", "a janela")),
            gente = listOf("a porta", "a janela"),
            naoQuem = listOf("A cama", "O peixe", "A flor", "O ovo"),
            naoOQue = listOf("a colher", "o cavalo", "a lua", "a chuva"),
            Mais("A avó", "a janela", "Quando?", "de manhã", "no prato", "na panela"),
            Mais("O homem", "a porta", "Com o quê?", "com a chave", "com a banana", "com o pão"),
        ),
        verbo(
            "lava",
            listOf(ator("A mulher", "a panela", "a blusa", "a colher"), ator("O homem", "o carro", "o trator"), ator("O menino", "as mãos@mao", "os pés@pe"), ator(AVO_ELE, "o chapéu", "o balde")),
            gente = listOf("a panela", "a colher"),
            naoQuem = listOf("O peixe", "O relógio", "A árvore", "O sapato"),
            naoOQue = listOf("o sol", "o fogo", "a chuva", "o sono"),
            Mais("O menino", "as mãos", "Com o quê?", "com sabonete", "com manteiga", "com mel"),
            Mais("O homem", "o carro", "Quando?", "no domingo", "na panela", "na gaveta"),
        ),
        verbo(
            "compra",
            listOf(ator("A mulher", "pão", "carne", "sapato"), ator(AVO_ELE, "remédio", "chapéu", "café"), ator("O homem", "carne", "arroz", "leite"), ator(AVO_ELA, "café", "remédio", "vestido")),
            gente = listOf("pão", "carne", "leite"),
            naoQuem = listOf("O galo", "A ovelha", "O sapo", "A janela"),
            naoOQue = listOf("chuva", "sono", "medo", "lua"),
            Mais("A mulher", "pão", "Onde?", "na padaria", "na cama", "no telhado"),
            Mais("O avô", "remédio", "Onde?", "na farmácia", "no galinheiro", "no céu"),
        ),
        verbo(
            "dirige",
            listOf(ator("O fazendeiro", "o trator", "o caminhão"), ator("O homem", "o caminhão", "o carro"), ator("A mulher", "o carro"), ator("A fazendeira", "o trator", "o carro")),
            gente = listOf("o carro"),
            naoQuem = listOf("O cachorro", "O bebê", "A galinha", "O gato"),
            naoOQue = listOf("a cama", "o bolo", "a panela", "a cadeira"),
            Mais("O fazendeiro", "o trator", "Onde?", "na roça", "na cozinha", "na cama"),
            Mais("O homem", "o caminhão", "Onde?", "na estrada", "no telhado", "na geladeira"),
        ),
        verbo(
            "lê",
            listOf(ator(AVO_ELA, "a carta", "o livro"), ator(AVO_ELE, "o jornal", "o livro"), ator("A professora", "o livro", "o jornal", "a carta"), ator("A menina", "o livro", "a carta")),
            gente = listOf("o jornal", "o livro"),
            naoQuem = listOf("O porco", "A vaca", "O pato", "A panela"),
            naoOQue = listOf("o ovo", "a colher", "o pão", "a laranja"),
            Mais("A avó", "a carta", "Com o quê?", "com os óculos", "com a panela", "com a vassoura"),
            Mais("A menina", "o livro", "Quando?", "antes de dormir", "dentro do ovo", "na panela"),
        ),
        verbo(
            "costura",
            listOf(ator(AVO_ELA, "o vestido", "a blusa"), ator("A mulher", "a blusa", "a calça"), ator("O homem", "a calça", "a bolsa"), ator("A fazendeira", "o vestido", "a calça")),
            gente = listOf("a blusa", "a calça"),
            naoQuem = listOf("O boi", "A galinha", "O peixe", "O trator"),
            naoOQue = listOf("a água", "o ovo", "o leite", "a uva"),
            Mais("A avó", "o vestido", "Com o quê?", "com a agulha", "com a colher", "com o alho"),
            Mais("A mulher", "a blusa", "Quando?", "de tarde", "na panela", "dentro do ovo"),
        ),
    )

    private val porChave = todos.associateBy { it.chave }
    fun porChave(chave: String): Verbo? = porChave[chave]
}
