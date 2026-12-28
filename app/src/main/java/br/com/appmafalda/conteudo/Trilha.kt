package br.com.appmafalda.conteudo

import br.com.appmafalda.dominio.Conteudo
import br.com.appmafalda.dominio.Conversa
import br.com.appmafalda.dominio.Ditado
import br.com.appmafalda.dominio.Frase
import br.com.appmafalda.dominio.Licao
import br.com.appmafalda.dominio.Modulo
import br.com.appmafalda.dominio.Sequencia

/** O caminho completo, do mais simples (vogais) até conversas e frases maiores. */
object Trilha {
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

    val frasesCurtas = listOf(
        Frase("quero-cafe", "Eu quero café", "cafe", "café", listOf("sapato", "trator")),
        Frase("quero-agua", "Eu quero água", "agua", "água", listOf("janela", "chave")),
        Frase("estou-dor", "Eu estou com dor", "dor", "dor", listOf("queijo", "porta")),
        Frase("estou-sono", "Eu estou com sono", "sono", "sono", listOf("milho", "galo")),
        Frase("estou-frio", "Eu estou com frio", "frio", "frio", listOf("livro", "pato")),
        Frase("estou-feliz", "Eu estou feliz", "feliz", "feliz", listOf("balde", "ovo")),
        Frase("vaca-leite", "A vaca dá leite", "vaca", "leite", listOf("sapato", "relógio")),
        Frase("gato-dorme", "O gato quer carinho", "gato", "carinho", listOf("trator", "chapéu")),
        Frase("queijo-bom", "O queijo está gostoso", "queijo", "gostoso", listOf("triste", "correndo")),
    )

    val frasesMaiores = listOf(
        Frase("banheiro", "Eu preciso ir ao banheiro", "chuveiro", "banheiro", listOf("queijo", "milho")),
        Frase("oculos", "Onde estão os meus óculos?", "oculos", "óculos", listOf("bois", "ovos")),
        Frase("remedio", "Está na hora do remédio", "remedio", "remédio", listOf("trator", "sapo")),
        Frase("ajuda", "Me ajuda, por favor", "abracar", "ajuda", listOf("chove", "canta")),
        Frase("porta", "Fecha a porta, por favor", "porta", "porta", listOf("uva", "vaca")),
        Frase("bolo", "Vou fazer um bolo hoje", "bolo", "bolo", listOf("cavalo", "sol")),
        Frase("galinha", "A galinha botou um ovo", "galinha", "ovo", listOf("carro", "rio")),
        Frase("chuva", "Hoje vai chover na roça", "chuva", "chover", listOf("comer", "latir")),
        Frase("saudade", "Eu estava com saudade de você", "abracar", "saudade", listOf("panela", "cebola")),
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

    val modulos: List<Modulo> = listOf(
        Modulo("vogais", "As vogais", "abelha", letras("vogais", "AEO", "IUA", "EOI")),
        Modulo(
            "bichos", "Bichos da fazenda", "gato",
            palavras("bichos", "gato vaca cavalo", "galinha porco cachorro", "boi pato ovelha", "galo cabra peixe", "coelho abelha burro"),
        ),
        Modulo(
            "familia", "Minha família", "ui_familia",
            listOf(
                Licao("familia-1", "Minha família", "ui_familia", Conteudo.Familia),
                Licao("familia-2", "Gente que eu amo", "ui_coracao", Conteudo.Familia),
            ),
        ),
        Modulo(
            "comida", "Na cozinha", "queijo",
            palavras("comida", "queijo leite cafe", "pao ovo bolo", "arroz feijao carne", "milho agua mel", "banana laranja uva", "manga melancia abacaxi", "tomate cebola alho"),
        ),
        Modulo("letras1", "Mais letras", "milho", letras("letras1", "MPV", "LTB", "CDF")),
        Modulo(
            "casa", "Dentro de casa", "casa",
            palavras("casa", "cama porta cadeira", "colher faca panela", "relogio televisao telefone", "oculos remedio chave", "vassoura balde sabonete", "chapeu sapato vestido", "agulha tesoura radio"),
        ),
        Modulo(
            "juntos", "Falar junto", "ui_conversa",
            sequencias.map { Licao("juntos-${it.id}", it.titulo, "ui_conversa", Conteudo.Juntos(listOf(it))) },
        ),
        Modulo("corpo", "O corpo", "mao", palavras("corpo", "mao pe olho", "boca nariz orelha", "perna braco dente")),
        Modulo("letras2", "Outras letras", "sol", letras("letras2", "GNR", "SJQ", "ZXH")),
        Modulo(
            "roca", "A roça e o mundo", "trator",
            palavras("roca", "trator arvore sol", "chuva flor lua", "rio fogo ninho", "carro igreja estrela"),
        ),
        Modulo(
            "silabas", "Montar palavras", "bolo",
            silabas("silabas", "gato vaca bolo", "pato milho uva", "leite queijo casa", "cavalo panela banana", "galinha janela tomate"),
        ),
        Modulo("sentir", "O que eu sinto", "feliz", palavras("sentir", "feliz triste brava", "frio calor sono", "dor doente medo")),
        Modulo("fazer", "O que a gente faz", "cozinhar", palavras("fazer", "dormir andar cozinhar", "escrever abracar cantar", "dancar correr rezar")),
        Modulo("frases1", "Primeiras frases", "cafe", emGrupos("frases1", "Frases", "cafe", frasesCurtas, 3) { Conteudo.Frases(it) }),
        Modulo("ditados", "Ditados", "passaro", emGrupos("ditados", "Ditados", "passaro", ditados, 3) { Conteudo.Ditados(it) }),
        Modulo("conversas", "Conversar", "telefone", emGrupos("conversas", "Conversa", "telefone", conversas, 3) { Conteudo.Conversas(it) }),
        Modulo("frases2", "Frases maiores", "galinha", emGrupos("frases2", "Frases", "galinha", frasesMaiores, 3) { Conteudo.Frases(it) }),
    )

    val licoes: List<Licao> = modulos.flatMap { it.licoes }
}
