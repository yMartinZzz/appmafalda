package br.com.appmafalda.conteudo

/** Cada treino concluído traz algo novo para a fazenda. Posições em fração da tela. */
data class ItemDaFazenda(val palavra: String, val x: Float, val y: Float, val tamanho: Float)

object Fazenda {
    /** Em ordem de chegada. y é onde o item pisa no chão; itens mais embaixo ficam na frente. */
    val itens = listOf(
        ItemDaFazenda("gato", .42f, .93f, .15f),
        ItemDaFazenda("arvore", .09f, .63f, .27f),
        ItemDaFazenda("casa", .47f, .56f, .20f),
        ItemDaFazenda("galinha", .56f, .92f, .12f),
        ItemDaFazenda("vaca", .30f, .76f, .20f),
        ItemDaFazenda("flor", .05f, .95f, .12f),
        ItemDaFazenda("milho", .93f, .80f, .15f),
        ItemDaFazenda("cavalo", .72f, .72f, .20f),
        ItemDaFazenda("cachorro", .20f, .95f, .15f),
        ItemDaFazenda("queijo", .69f, .95f, .12f),
        ItemDaFazenda("trator", .87f, .62f, .18f),
        ItemDaFazenda("galo", .49f, .74f, .13f),
        ItemDaFazenda("porco", .82f, .95f, .15f),
        ItemDaFazenda("ovelha", .15f, .76f, .15f),
        ItemDaFazenda("borboleta", .83f, .78f, .08f),
        ItemDaFazenda("pato", .60f, .78f, .11f),
        ItemDaFazenda("passaro", .22f, .40f, .08f),
        ItemDaFazenda("boi", .24f, .60f, .13f),
        ItemDaFazenda("cabra", .59f, .61f, .12f),
        ItemDaFazenda("coelho", .31f, .96f, .11f),
        ItemDaFazenda("balde", .95f, .96f, .12f),
        ItemDaFazenda("abelha", .12f, .84f, .07f),
        ItemDaFazenda("burro", .36f, .62f, .13f),
        ItemDaFazenda("igreja", .78f, .47f, .15f),
    )
}
