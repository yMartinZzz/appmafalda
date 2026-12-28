package br.com.appmafalda.conteudo

/** "Quero falar": quadro de comunicação. Tocar numa figura fala a frase por ela. */
data class Recado(val rotulo: String, val frase: String, val figura: String)
data class PaginaDoQuadro(val titulo: String, val recados: List<Recado>)

object Quadro {
    val paginas = listOf(
        PaginaDoQuadro(
            "Eu preciso",
            listOf(
                Recado("Água", "Eu quero água, por favor.", "agua"),
                Recado("Comer", "Eu estou com fome.", "ui_comer"),
                Recado("Banheiro", "Eu preciso ir ao banheiro.", "ui_banheiro"),
                Recado("Remédio", "Está na hora do meu remédio?", "remedio"),
                Recado("Ajuda", "Me ajuda, por favor.", "ui_ajudar"),
                Recado("Café", "Eu quero um café.", "cafe"),
                Recado("Deitar", "Eu quero deitar um pouco.", "cama"),
                Recado("Óculos", "Pega os meus óculos, por favor.", "oculos"),
            ),
        ),
        PaginaDoQuadro(
            "Eu sinto",
            listOf(
                Recado("Dor", "Eu estou com dor.", "dor"),
                Recado("Frio", "Eu estou com frio.", "frio"),
                Recado("Calor", "Eu estou com calor.", "calor"),
                Recado("Sono", "Eu estou com sono.", "sono"),
                Recado("Doente", "Eu não estou me sentindo bem.", "doente"),
                Recado("Triste", "Eu estou triste.", "triste"),
                Recado("Brava", "Eu estou brava.", "brava"),
                Recado("Feliz", "Eu estou feliz!", "feliz"),
            ),
        ),
        PaginaDoQuadro(
            "Onde dói",
            listOf(
                Recado("Cabeça", "Está doendo a minha cabeça.", "dor"),
                Recado("Braço", "Está doendo o meu braço.", "braco"),
                Recado("Perna", "Está doendo a minha perna.", "perna"),
                Recado("Mão", "Está doendo a minha mão.", "mao"),
                Recado("Pé", "Está doendo o meu pé.", "pe"),
                Recado("Olho", "Está doendo o meu olho.", "olho"),
                Recado("Dente", "Está doendo o meu dente.", "dente"),
                Recado("Ouvido", "Está doendo o meu ouvido.", "orelha"),
            ),
        ),
        PaginaDoQuadro(
            "Conversa",
            listOf(
                Recado("Oi", "Oi! Tudo bem?", "ui_oi"),
                Recado("Obrigada", "Muito obrigada!", "rezar"),
                Recado("Te amo", "Eu te amo.", "ui_coracao"),
                Recado("Saudade", "Eu estava com saudade.", "abracar"),
                Recado("Devagar", "Fala mais devagar, por favor.", "ui_devagar"),
                Recado("De novo", "Não entendi. Fala de novo?", "orelha"),
                Recado("Espera", "Espera um pouco, eu estou pensando.", "mao"),
                Recado("Tchau", "Tchau, vai com Deus!", "igreja"),
            ),
        ),
    )

    val sim = Recado("Sim", "Sim.", "ui_sim")
    val nao = Recado("Não", "Não.", "ui_nao")
}
