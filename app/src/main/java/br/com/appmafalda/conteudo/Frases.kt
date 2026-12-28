package br.com.appmafalda.conteudo

import br.com.appmafalda.dominio.Frase

/** Frases reunidas pelo momento em que são usadas. */
data class GrupoDeFrases(val titulo: String, val figura: String, val frases: List<Frase>)

/**
 * O coração do app: frases que servem no mesmo dia em que são treinadas.
 *
 * A situação nunca contém a palavra-chave da resposta, e as palavras erradas não cabem nela.
 */
object Frases {
    val doDia = listOf(
        GrupoDeFrases(
            "De manhã", "ui_manha",
            listOf(
                Frase("bom-dia", "Bom dia, dormiu bem?", "ui_manha", "Você encontra a família logo cedo. O que você fala?", "dormiu", listOf("custou", "fechou")),
                Frase("quero-cafe", "Eu quero café com leite", "cafe", "A mesa da manhã está posta. O que você pede para beber?", "leite", listOf("sabão", "milho")),
                Frase("que-dia", "Que dia é hoje?", "ui_calendario", "Você quer saber se é segunda ou terça. O que você pergunta?", "dia", listOf("pão", "trem"), listOf("Hoje é que dia?")),
            ),
        ),
        GrupoDeFrases(
            "Na mesa", "ui_comer",
            listOf(
                Frase("quero-agua", "Eu quero um copo de água", "agua", "Você está com sede. O que você pede?", "água", listOf("areia", "telha")),
                Frase("estou-fome", "Eu estou com fome", "ui_comer", "Já passou da hora do almoço. Como você está?", "fome", listOf("chuva", "porta")),
                Frase("comida-gostosa", "A comida está gostosa", "ui_prato", "Fizeram o almoço e você adorou. O que você fala?", "gostosa", listOf("molhada", "quebrada"), listOf("Está gostosa a comida")),
            ),
        ),
        GrupoDeFrases(
            "Pedir ajuda", "ui_ajudar",
            listOf(
                Frase("ajuda", "Me ajuda, por favor", "ui_ajudar", "Você não consegue abrir uma tampa. O que você fala?", "ajuda", listOf("canta", "chove"), listOf("Por favor, me ajuda")),
                Frase("banheiro", "Eu preciso ir ao banheiro", "ui_banheiro", "Você quer lavar o rosto. O que você avisa?", "banheiro", listOf("mercado", "galinheiro")),
                Frase("devagar", "Fala mais devagar, por favor", "ui_devagar", "Falaram rápido e você não entendeu. O que você pede?", "devagar", listOf("azul", "ontem"), listOf("Por favor, fala mais devagar")),
            ),
        ),
        GrupoDeFrases(
            "Como eu estou", "feliz",
            listOf(
                Frase("estou-dor", "Eu estou com dor de cabeça", "dor", "Está latejando perto da testa. O que você avisa?", "cabeça", listOf("janela", "colher")),
                Frase("estou-frio", "Eu estou com frio", "frio", "O tempo virou e você quer uma blusa. Como você está?", "frio", listOf("calor", "livro")),
                Frase("estou-feliz", "Eu estou muito feliz hoje", "feliz", "A família veio almoçar com você. Como você se sente?", "feliz", listOf("brava", "doente"), listOf("Hoje eu estou muito feliz", "Eu hoje estou muito feliz")),
            ),
        ),
        GrupoDeFrases(
            "Pela casa", "casa",
            listOf(
                Frase("oculos", "Onde estão os meus óculos?", "oculos", "Você quer ler e não enxerga direito. O que você pergunta?", "óculos", listOf("ovos", "bois"), listOf("Os meus óculos estão onde?")),
                Frase("porta", "Fecha a porta, por favor", "porta", "Está entrando vento na sala. O que você pede?", "porta", listOf("uva", "vaca"), listOf("Por favor, fecha a porta")),
                Frase("remedio", "Está na hora do remédio", "remedio", "O relógio despertou para você se cuidar. O que você fala?", "remédio", listOf("trator", "sapo")),
            ),
        ),
        GrupoDeFrases(
            "Hora de descansar", "ui_descansar",
            listOf(
                Frase("descansar", "Eu quero descansar um pouco", "ui_descansar", "Você trabalhou bastante e cansou. O que você fala?", "descansar", listOf("chover", "custar")),
                Frase("estou-sono", "Eu estou com muito sono", "sono", "Já é tarde e você não para de bocejar. Como você está?", "sono", listOf("milho", "galo")),
                Frase("boa-noite", "Boa noite, até amanhã", "lua", "Você vai se deitar. O que você fala para todos?", "noite", listOf("tarde", "mesa"), listOf("Até amanhã, boa noite")),
            ),
        ),
    )

    val comAFamilia = listOf(
        GrupoDeFrases(
            "Dar carinho", "ui_coracao",
            listOf(
                Frase("gosto-de-voce", "Eu gosto muito de você", "ui_coracao", "Uma pessoa querida cuidou de você. O que você fala?", "gosto", listOf("chovo", "custo")),
                Frase("saudade", "Eu estava com saudade de você", "abracar", "Chegou alguém que você não via faz tempo. O que você fala?", "saudade", listOf("panela", "cebola")),
                Frase("abraco", "Me dá um abraço", "abracar", "Você quer um carinho de quem chegou. O que você pede?", "abraço", listOf("balde", "trator")),
            ),
        ),
        GrupoDeFrases(
            "Receber visita", "porta",
            listOf(
                Frase("pode-entrar", "Pode entrar, a casa é sua", "casa", "Bateram palmas no portão e é gente amiga. O que você fala?", "casa", listOf("chuva", "faca"), listOf("A casa é sua, pode entrar")),
                Frase("aceita-cafe", "Você aceita um café?", "cafe", "A visita já se sentou. O que você oferece?", "aceita", listOf("chove", "acende")),
                Frase("volte-sempre", "Vai com Deus, volte sempre", "ui_oi", "A visita está indo embora. O que você fala?", "sempre", listOf("nunca", "ontem"), listOf("Volte sempre, vai com Deus")),
            ),
        ),
        GrupoDeFrases(
            "Saber da família", "telefone",
            listOf(
                Frase("que-horas", "Que horas você chega?", "relogio", "Avisaram que vêm visitar você. O que você pergunta?", "chega", listOf("ferve", "nasce"), listOf("Você chega que horas?")),
                Frase("ja-almocou", "Você já almoçou?", "ui_comer", "Alguém chega na sua casa ao meio-dia. O que você pergunta?", "almoçou", listOf("choveu", "latiu")),
                Frase("seu-dia", "Como foi o seu dia?", "sol", "A família voltou do trabalho. O que você pergunta?", "dia", listOf("pé", "sal"), listOf("O seu dia foi como?")),
            ),
        ),
    )

    val naRua = listOf(
        GrupoDeFrases(
            "Na feira", "ui_dinheiro",
            listOf(
                Frase("quanto-custa", "Quanto custa o queijo?", "queijo", "Você quer saber o preço. O que você pergunta?", "custa", listOf("corre", "nasce"), listOf("O queijo custa quanto?")),
                Frase("um-quilo", "Eu quero um quilo de arroz", "arroz", "Chegou a sua vez no balcão. O que você pede?", "quilo", listOf("sino", "galho")),
                Frase("troco", "Pode me dar o troco?", "ui_dinheiro", "Você pagou com uma nota alta. O que você pede?", "troco", listOf("sono", "vento")),
            ),
        ),
        GrupoDeFrases(
            "No médico", "ui_medica",
            listOf(
                Frase("consulta", "Eu tenho consulta hoje", "ui_medica", "É dia de ver a doutora. O que você avisa em casa?", "consulta", listOf("panela", "galinha"), listOf("Hoje eu tenho consulta", "Eu hoje tenho consulta")),
                Frase("doendo-aqui", "Está doendo bem aqui", "mao", "A doutora quer saber onde é a dor. Mostre e fale.", "doendo", listOf("cantando", "chovendo"), listOf("Bem aqui está doendo")),
                Frase("tomo-remedio", "Que horas eu tomo o remédio?", "remedio", "A doutora fez uma receita. O que você pergunta?", "tomo", listOf("planto", "varro"), listOf("Eu tomo o remédio que horas?")),
            ),
        ),
    )

    val daRoca = listOf(
        GrupoDeFrases(
            "Bichos da roça", "galinha",
            listOf(
                Frase("vaca-leite", "A vaca dá leite", "vaca", "De onde vem o que vira queijo?", "leite", listOf("milho", "ovo")),
                Frase("galinha", "A galinha botou um ovo", "galinha", "A galinha cantou no ninho. O que aconteceu?", "ovo", listOf("queijo", "balde")),
                Frase("gato-dorme", "O gato quer carinho", "gato", "O gato se esfrega na sua perna. O que ele quer?", "carinho", listOf("trator", "chapéu")),
            ),
        ),
        GrupoDeFrases(
            "Dia na roça", "trator",
            listOf(
                Frase("chuva", "Hoje vai chover na roça", "chuva", "O céu está escuro, cheio de nuvem. O que você avisa?", "chover", listOf("latir", "comer"), listOf("Vai chover na roça hoje", "Vai chover hoje na roça")),
                Frase("queijo-bom", "O queijo ficou gostoso", "queijo", "Você provou o que fez com o leite. Como ficou?", "gostoso", listOf("triste", "doente"), listOf("Ficou gostoso o queijo")),
                Frase("bolo", "Vou fazer um bolo de milho", "bolo", "O forno está quente e tem espiga na mesa. O que você vai fazer?", "bolo", listOf("livro", "tijolo")),
            ),
        ),
    )

    val todos = doDia + comAFamilia + naRua + daRoca
}
