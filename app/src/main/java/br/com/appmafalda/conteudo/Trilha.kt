package br.com.appmafalda.conteudo

import br.com.appmafalda.dominio.Categoria
import br.com.appmafalda.dominio.Conteudo
import br.com.appmafalda.dominio.Conversa
import br.com.appmafalda.dominio.Ditado
import br.com.appmafalda.dominio.Figura
import br.com.appmafalda.dominio.Frase
import br.com.appmafalda.dominio.Item
import br.com.appmafalda.dominio.Licao
import br.com.appmafalda.dominio.Modulo
import br.com.appmafalda.dominio.Sequencia

/** Módulo acrescentado pela família, e depois de qual módulo ele entra. */
data class Extra(val depoisDe: String?, val modulo: Modulo)

/** Um assunto do caça-palavras: figuras para nomear ou frases com uma palavra escondida. */
data class TemaDeCaca(
    val id: String, val titulo: String, val figura: String,
    val itens: List<Item> = emptyList(), val frases: List<Frase> = emptyList(),
)

/**
 * O caminho completo. Começa por frases que servem no dia a dia (falar e pôr em ordem), que é o
 * que mais motiva; palavras, sílabas e consoantes vêm depois, como reforço.
 */
class Trilha(extras: List<Extra> = emptyList()) {
    val modulos: List<Modulo> = extras.fold(padrao) { lista, extra ->
        val i = lista.indexOfFirst { it.id == extra.depoisDe }
        if (i < 0) lista + extra.modulo else lista.take(i + 1) + extra.modulo + lista.drop(i + 1)
    }
    val licoes: List<Licao> = modulos.flatMap { it.licoes }

    /** Assuntos do caça-palavras. Os escritos pela família ganham um cartão próprio, logo depois das frases. */
    fun temasDeCaca(familia: List<Item>): List<TemaDeCaca> {
        fun frases(ms: List<Modulo>) = ms.flatMap { it.licoes }.mapNotNull { it.conteudo as? Conteudo.Frases }.flatMap { it.frases }
        val daFamilia = modulos.filter { m -> m !in padrao }
        fun figuras(id: String, titulo: String, figura: String, vararg categorias: Categoria) =
            TemaDeCaca(id, titulo, figura, itens = Vocabulario.todos.filter { it.categoria in categorias })
        return listOf(TemaDeCaca("frases", "Minhas frases", "ui_conversa", frases = frases(modulos - daFamilia.toSet()))) +
            daFamilia.map { TemaDeCaca(it.id, it.titulo, it.figura, frases = frases(listOf(it))) } +
            listOf(
                TemaDeCaca("familia", "Minha família", "ui_familia", itens = familia),
                figuras("bichos", "Bichos", "gato", Categoria.BICHOS),
                figuras("comida", "Na cozinha", "queijo", Categoria.COMIDA),
                figuras("casa", "Dentro de casa", "casa", Categoria.CASA, Categoria.ROUPA),
                figuras("roca", "A roça", "trator", Categoria.ROCA),
            )
    }

    private val frases = licoes.mapNotNull { it.conteudo as? Conteudo.Frases }.flatMap { it.frases }.associateBy { "f:${it.id}" }
    private val conversas = licoes.mapNotNull { it.conteudo as? Conteudo.Conversas }.flatMap { it.conversas }.associateBy { "c:${it.id}" }
    private val ditados = licoes.mapNotNull { it.conteudo as? Conteudo.Ditados }.flatMap { it.ditados }.associateBy { "d:${it.id}" }

    fun frase(chave: String): Frase? = frases[chave]
    fun conversa(chave: String): Conversa? = conversas[chave]
    fun ditado(chave: String): Ditado? = ditados[chave]

    /** Como a família lê essa chave no acompanhamento. */
    fun textoDe(chave: String): String? = when {
        chave.startsWith("l:") -> "letra ${chave.removePrefix("l:")}"
        else -> frase(chave)?.texto ?: conversa(chave)?.resposta ?: ditado(chave)?.let { "${it.comeco} ${it.fim}" }
            ?: Verbos.porChave(chave)?.let { "verbo ${it.forma}" } ?: Vocabulario.porChave(chave)?.texto
    }

    /** O histórico pode citar treinos que saíram do caminho em versões novas. */
    fun tituloDe(licao: String): String = licoes.find { it.id == licao }?.titulo ?: when {
        licao == "relembrar" -> "Relembrar"
        licao.startsWith("caca-") -> "Caça-palavras"
        licao.startsWith("quemfaz-") -> "Quem faz o quê?"
        licao.startsWith("vogais") -> "Vogais"
        licao.startsWith("frases") -> "Frases"
        else -> "Outro treino"
    }

    companion object {
        private fun palavras(modulo: String, vararg grupos: String) = grupos.mapIndexed { i, grupo ->
            val ids = grupo.split(" ")
            Licao("$modulo-${i + 1}", ids.joinToString(", ") { Vocabulario.porId(it).texto }, ids.first(), Conteudo.Palavras(ids))
        }

        private fun letras(modulo: String, vararg grupos: String) = grupos.mapIndexed { i, grupo ->
            val letras = grupo.map { it.toString() }
            val chave = Letras.exemplo(letras.first()).chave.removePrefix("p:")
            Licao("$modulo-${i + 1}", letras.joinToString("  "), chave, Conteudo.Letras(letras))
        }

        private fun silabas(modulo: String, vararg grupos: String) = grupos.mapIndexed { i, grupo ->
            val ids = grupo.split(" ")
            Licao("$modulo-${i + 1}", ids.joinToString(", ") { Vocabulario.porId(it).texto }, ids.first(), Conteudo.Silabas(ids))
        }

        private fun <T> emGrupos(modulo: String, titulo: String, figura: String, itens: List<T>, tamanho: Int, criar: (List<T>) -> Conteudo) =
            itens.chunked(tamanho).mapIndexed { i, grupo -> Licao("$modulo-${i + 1}", "$titulo ${i + 1}", figura, criar(grupo)) }

        val sequencias = listOf(
            Sequencia("numeros", "Contar até dez", listOf("um", "dois", "três", "quatro", "cinco", "seis", "sete", "oito", "nove", "dez")),
            Sequencia("dias", "Dias da semana", listOf("segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo")),
            Sequencia("meses", "Meses do ano", listOf("janeiro", "fevereiro", "março", "abril", "maio", "junho", "julho", "agosto", "setembro", "outubro", "novembro", "dezembro")),
            Sequencia("alfabeto", "O alfabeto", Letras.nomes.keys.toList()),
            Sequencia("cumprimentos", "Cumprimentos", listOf("Oi!", "Bom dia!", "Boa tarde!", "Boa noite!", "Tudo bem?", "Até logo!")),
        )

        val conversas = listOf(
            Conversa("bom-dia", "Bom dia!", "Bom dia!", listOf("Queijo.", "Amanhã.")),
            Conversa("tudo-bem", "Tudo bem com você?", "Tudo bem!", listOf("Na panela.", "Amarelo.")),
            Conversa("quer-cafe", "Você quer café?", "Quero, sim.", listOf("É domingo.", "Boa noite.")),
            Conversa("obrigada", "Trouxe um bolo para você.", "Muito obrigada!", listOf("Estou com frio.", "Segunda-feira.")),
            Conversa("dor", "Está doendo alguma coisa?", "Não, estou bem.", listOf("É de leite.", "Bom dia!")),
            Conversa("dormiu", "Você dormiu bem?", "Dormi bem.", listOf("Na geladeira.", "São três ovos.")),
            Conversa("tchau", "Já vou embora. Tchau!", "Tchau, vai com Deus!", listOf("Com açúcar.", "É um cavalo.")),
            Conversa("fome", "Você está com fome?", "Estou com fome.", listOf("É azul.", "Foi ontem.")),
            Conversa("tempo", "Será que vai chover?", "Acho que vai.", listOf("Com manteiga.", "Meu sapato.")),
        )

        val ditados = listOf(
            Ditado("agua-mole", "Água mole em pedra dura, tanto bate até que", "fura", listOf("canta", "dorme")),
            Ditado("passarinho", "Mais vale um pássaro na mão do que dois", "voando", listOf("comendo", "lendo")),
            Ditado("canta", "Quem canta, seus males", "espanta", listOf("cozinha", "compra")),
            Ditado("cavalo-dado", "A cavalo dado não se olha os", "dentes", listOf("sapatos", "livros")),
            Ditado("grao", "De grão em grão a galinha enche o", "papo", listOf("carro", "rádio")),
            Ditado("deus-ajuda", "Deus ajuda quem cedo", "madruga", listOf("janta", "vende")),
            Ditado("casa-ferreiro", "Casa de ferreiro, espeto de", "pau", listOf("queijo", "flor")),
            Ditado("devagar", "Devagar se vai ao", "longe", listOf("doce", "gato")),
            Ditado("agulha", "Quem espera sempre", "alcança", listOf("lava", "chove")),
        )

        private fun frases(modulo: String, grupos: List<GrupoDeFrases>) = grupos.mapIndexed { i, g ->
            Licao("$modulo-${i + 1}", g.titulo, g.figura, Conteudo.Frases(g.frases))
        }

        private val padrao: List<Modulo> = listOf(
            Modulo("dia", "Frases do dia a dia", "cafe", frases("dia", Frases.doDia)),
            Modulo(
                "quemfaz", "Quem faz o quê?", "fazendeira",
                Verbos.todos.chunked(2).mapIndexed { i, vs ->
                    val figura = (vs.first().cenas.first().oQue.figura as Figura.Desenho).nome
                    Licao("quemfaz-${i + 1}", vs.joinToString(" ") { "Quem ${it.forma}?" }, figura, Conteudo.Verbos(vs))
                },
            ),
            Modulo("gente", "Falar com a família", "ui_coracao", frases("gente", Frases.comAFamilia)),
            Modulo(
                "familia", "Minha família", "ui_familia",
                listOf(
                    Licao("familia-1", "Minha família", "ui_familia", Conteudo.Familia),
                    Licao("familia-2", "Gente que eu amo", "ui_coracao", Conteudo.Familia),
                ),
            ),
            Modulo("conversas", "Conversar", "telefone", emGrupos("conversas", "Conversa", "telefone", conversas, 3) { Conteudo.Conversas(it) }),
            Modulo("rua", "Sair de casa", "ui_dinheiro", frases("rua", Frases.naRua)),
            Modulo("campo", "Frases da roça", "trator", frases("campo", Frases.daRoca)),
            Modulo("ditados", "Ditados", "passaro", emGrupos("ditados", "Ditados", "passaro", ditados, 3) { Conteudo.Ditados(it) }),
            Modulo(
                "silabas", "Montar palavras", "bolo",
                silabas("silabas", "gato vaca bolo", "pato milho uva", "leite queijo casa", "cavalo panela banana", "galinha janela tomate"),
            ),
            Modulo(
                "juntos", "Falar junto", "ui_conversa",
                sequencias.map { Licao("juntos-${it.id}", it.titulo, "ui_conversa", Conteudo.Juntos(listOf(it))) },
            ),
            Modulo(
                "bichos", "Bichos da fazenda", "gato",
                palavras("bichos", "gato vaca cavalo", "galinha porco cachorro", "boi pato ovelha", "galo cabra peixe", "coelho abelha burro"),
            ),
            Modulo(
                "comida", "Na cozinha", "queijo",
                palavras("comida", "queijo leite cafe", "pao ovo bolo", "arroz feijao carne", "milho agua mel", "banana laranja uva", "manga melancia abacaxi", "tomate cebola alho"),
            ),
            Modulo(
                "casa", "Dentro de casa", "casa",
                palavras("casa", "cama porta cadeira", "colher faca panela", "relogio televisao telefone", "oculos remedio chave", "vassoura balde sabonete", "chapeu sapato vestido", "agulha tesoura radio"),
            ),
            Modulo("corpo", "O corpo", "mao", palavras("corpo", "mao pe olho", "boca nariz orelha", "perna braco dente")),
            Modulo(
                "roca", "A roça e o mundo", "trator",
                palavras("roca", "trator arvore sol", "chuva flor lua", "rio fogo ninho", "carro igreja estrela"),
            ),
            Modulo("sentir", "O que eu sinto", "feliz", palavras("sentir", "feliz triste brava", "frio calor sono", "dor doente medo")),
            Modulo("fazer", "O que a gente faz", "cozinhar", palavras("fazer", "dormir andar cozinhar", "escrever abracar cantar", "dancar correr rezar")),
            // Só consoantes, sempre com uma palavra de exemplo, e por último: letra solta desanimou no primeiro uso.
            Modulo("letras1", "Letras", "milho", letras("letras1", "MPV", "LTB", "CDF")),
            Modulo("letras2", "Outras letras", "sol", letras("letras2", "GNR", "SJQ", "ZXH")),
        )
    }
}
