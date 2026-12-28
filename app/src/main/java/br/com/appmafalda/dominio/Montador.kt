package br.com.appmafalda.dominio

import br.com.appmafalda.conteudo.Letras
import br.com.appmafalda.conteudo.Vocabulario
import br.com.appmafalda.dominio.Exercicio.Escolha
import kotlin.random.Random

/**
 * Monta a sequência de exercícios de um treino.
 *
 * Ordem de cada palavra: conhecer -> entender (ouvir e tocar) -> ler -> falar.
 * Quanto mais firme a palavra, mais opções aparecem e mais parecidas elas são.
 */
class Montador(
    /** Pessoas da família que já têm foto. */
    private val familia: List<Item>,
    private val forca: (String) -> Int,
    private val maximoDeOpcoes: Int = 4,
    private val sorteio: Random = Random.Default,
) {
    fun item(chave: String): Item? = Vocabulario.porChave(chave) ?: familia.find { it.chave == chave }

    fun conhece(chave: String): Boolean =
        if (chave.startsWith("l:")) chave.removePrefix("l:") in Letras.treinadas else item(chave) != null

    fun montar(conteudo: Conteudo): List<Exercicio> = when (conteudo) {
        is Conteudo.Letras -> letras(conteudo.letras)
        is Conteudo.Palavras -> palavras(conteudo.ids.map(Vocabulario::porId))
        is Conteudo.Silabas -> silabas(conteudo.ids.map(Vocabulario::porId))
        is Conteudo.Juntos -> conteudo.sequencias.flatMap(::juntos)
        is Conteudo.Frases -> frases(conteudo.frases)
        is Conteudo.Conversas -> conteudo.conversas.flatMap(::conversa)
        is Conteudo.Ditados -> conteudo.ditados.flatMap(::ditado)
        Conteudo.Familia -> familia()
        is Conteudo.Revisao -> revisao(conteudo.chaves)
    }

    private fun palavras(itens: List<Item>): List<Exercicio> = buildList {
        itens.forEach { if (forca(it.chave) == 0) add(Exercicio.Apresentar(it.chave, it)) }
        itens.shuffled(sorteio).forEach { add(ouvirETocar(it)) }
        itens.shuffled(sorteio).forEach { add(if (forca(it.chave) >= 3) letraInicial(it) else escolherPalavra(it)) }
        itens.shuffled(sorteio).forEach { add(Exercicio.Nomear(it.chave, it)) }
    }

    private fun familia(): List<Exercicio> {
        val pessoas = familia.sortedBy { forca(it.chave) }.take(3)
        return buildList {
            pessoas.forEach { add(Exercicio.Apresentar(it.chave, it)) }
            pessoas.shuffled(sorteio).forEach { add(ouvirETocar(it)) }
            pessoas.shuffled(sorteio).forEach { add(escolherPalavra(it)) }
            pessoas.shuffled(sorteio).forEach { add(Exercicio.Nomear(it.chave, it)) }
            pessoas.filter { forca(it.chave) >= 2 }.forEach { p -> nomeCompleto(p)?.let(::add) }
        }
    }

    private fun letras(letras: List<String>): List<Exercicio> = buildList {
        letras.forEach { l ->
            if (forca(Letras.chave(l)) == 0) add(Exercicio.ApresentarLetra(Letras.chave(l), l, Letras.exemplo(l)))
            add(Exercicio.Tracar(Letras.chave(l), l))
        }
        letras.shuffled(sorteio).forEach { add(ouvirLetra(it)) }
        letras.shuffled(sorteio).forEach { add(letraInicial(Letras.exemplo(it), Letras.chave(it))) }
    }

    private fun silabas(itens: List<Item>): List<Exercicio> = buildList {
        itens.forEach { add(ordenarSilabas(it)) }
        itens.shuffled(sorteio).forEach { add(escolherPalavra(it)) }
        itens.shuffled(sorteio).forEach { add(Exercicio.Nomear(it.chave, it)) }
    }

    private fun juntos(s: Sequencia): List<Exercicio> = buildList {
        add(Exercicio.FalarJunto("s:${s.id}", s.titulo, s.itens))
        if (s.id == "cumprimentos") {
            // Não têm uma ordem certa: em vez de perguntar o que vem depois, treina um por um.
            s.itens.forEach { add(Exercicio.Repetir("s:${s.id}", it, null)) }
        } else {
            add(Exercicio.FalarJunto("s:${s.id}", s.titulo, s.itens))
            repeat(3) { add(oQueVemDepois(s)) }
        }
    }

    private fun oQueVemDepois(s: Sequencia): Exercicio {
        val i = sorteio.nextInt(1, s.itens.size - 1)
        val certa = s.itens[i + 1]
        val erradas = s.itens.filterIndexed { j, _ -> j !in (i - 1)..(i + 1) }.shuffled(sorteio)
        fun fala(t: String) = Fala.Texto(if (s.id == "alfabeto") Letras.nome(t) else t)
        return escolhaDeTexto(
            chave = "s:${s.id}",
            instrucao = "O que vem depois?",
            falas = listOf(Fala.Texto("O que vem depois?"), fala(s.itens[i - 1]), fala(s.itens[i])),
            estimulo = Estimulo(texto = "${s.itens[i - 1]}, ${s.itens[i]}, …"),
            certa = certa,
            erradas = erradas,
            falaDe = ::fala,
            falaCerta = listOf(fala(certa)),
        )
    }

    private fun frases(frases: List<Frase>): List<Exercicio> = buildList {
        frases.forEach { f ->
            val chave = "f:${f.id}"
            val figura = Figura.Desenho(f.figura)
            add(Exercicio.Repetir(chave, f.texto, figura))
            add(
                escolhaDeTexto(
                    chave = chave,
                    instrucao = "Complete a frase",
                    falas = listOf(Fala.Texto(f.texto.substringBefore(f.lacuna).trim())),
                    estimulo = Estimulo(f.texto.replaceFirst(f.lacuna, "____"), figura),
                    certa = f.lacuna,
                    erradas = f.errada,
                    falaCerta = listOf(Fala.Texto(f.texto)),
                ),
            )
        }
        frases.shuffled(sorteio).forEach { add(ordenarFrase(it)) }
        frases.shuffled(sorteio).forEach { add(Exercicio.Repetir("f:${it.id}", it.texto, Figura.Desenho(it.figura))) }
    }

    private fun conversa(c: Conversa): List<Exercicio> = listOf(
        escolhaDeTexto(
            chave = "c:${c.id}",
            instrucao = "O que você responde?",
            falas = listOf(Fala.Texto(c.pergunta)),
            estimulo = Estimulo(texto = c.pergunta),
            certa = c.resposta,
            erradas = c.erradas,
            falaCerta = listOf(Fala.Texto(c.resposta)),
        ),
        Exercicio.Repetir("c:${c.id}", c.resposta, null),
    )

    private fun ditado(d: Ditado): List<Exercicio> {
        val inteiro = "${d.comeco} ${d.fim}"
        return listOf(
            escolhaDeTexto(
                chave = "d:${d.id}",
                instrucao = "Complete o ditado",
                falas = listOf(Fala.Texto(d.comeco)),
                estimulo = Estimulo(texto = "${d.comeco} ____"),
                certa = d.fim,
                erradas = d.erradas,
                falaCerta = listOf(Fala.Texto(inteiro)),
            ),
            Exercicio.Repetir("d:${d.id}", inteiro, null),
        )
    }

    private fun revisao(chaves: List<String>): List<Exercicio> = buildList {
        val validas = chaves.filter(::conhece)
        validas.forEach { chave ->
            val item = item(chave)
            add(if (item != null) ouvirETocar(item) else ouvirLetra(chave.removePrefix("l:")))
        }
        validas.shuffled(sorteio).forEach { chave ->
            val item = item(chave)
            add(if (item != null) Exercicio.Nomear(chave, item) else letraInicial(Letras.exemplo(chave.removePrefix("l:")), chave))
        }
        validas.mapNotNull(::item).filter { it.silabas.size in 2..3 && forca(it.chave) >= 2 && it.categoria != Categoria.FAMILIA }
            .take(2).forEach { add(ordenarSilabas(it)) }
    }

    // ---- exercícios ----

    fun ouvirETocar(item: Item): Escolha {
        val erradas = distratores(item)
        return montarEscolha(
            chave = item.chave,
            instrucao = if (item.categoria == Categoria.FAMILIA) "Onde está?" else "Toque na figura",
            falas = listOf(Fala.Texto("Onde está?"), item.fala),
            estimulo = null,
            certa = Opcao(figura = item.figura, fala = item.fala),
            erradas = erradas.map { Opcao(figura = it.figura, fala = it.fala) },
            falaCerta = listOf(item.fala),
        )
    }

    fun escolherPalavra(item: Item): Escolha {
        val erradas = if (item.categoria == Categoria.FAMILIA) nomesErrados(item) else distratores(item).map { it.texto to it.fala }
        return montarEscolha(
            chave = item.chave,
            instrucao = item.pergunta,
            falas = listOf(Fala.Texto(item.pergunta)),
            estimulo = Estimulo(figura = item.figura),
            certa = Opcao(texto = item.texto, fala = item.fala),
            erradas = erradas.map { (texto, fala) -> Opcao(texto = texto, fala = fala) },
            falaCerta = listOf(item.fala),
        )
    }

    private fun letraInicial(item: Item, chave: String = item.chave): Escolha {
        val letra = semAcento(item.texto.first().toString().uppercase())
        return escolhaDeTexto(
            chave = chave,
            instrucao = "Com que letra começa?",
            falas = listOf(item.fala, Fala.Texto("Com que letra começa?")),
            estimulo = Estimulo(texto = "_" + item.texto.drop(1), figura = item.figura),
            certa = letra,
            erradas = letrasErradas(letra, chave),
            falaDe = { Fala.Texto(Letras.nome(it)) },
            falaCerta = listOf(Fala.Texto(Letras.nome(letra)), Fala.Pausa(250), item.fala),
        )
    }

    private fun ouvirLetra(letra: String): Escolha {
        val nome = Fala.Texto(Letras.nome(letra))
        return escolhaDeTexto(
            chave = Letras.chave(letra),
            instrucao = "Toque na letra",
            falas = listOf(Fala.Texto("Toque na letra"), nome),
            estimulo = null,
            certa = letra,
            erradas = letrasErradas(letra, Letras.chave(letra)),
            falaDe = { Fala.Texto(Letras.nome(it)) },
            falaCerta = listOf(nome),
        )
    }

    private fun ordenarSilabas(item: Item): Exercicio =
        if (item.silabas.size < 2) escolherPalavra(item)
        else Exercicio.Ordenar(
            item.chave, "Monte a palavra", item.figura, item.silabas, embaralhar(item.silabas), "", item.fala,
        )

    private fun ordenarFrase(f: Frase): Exercicio {
        val partes = f.texto.split(" ")
        return Exercicio.Ordenar(
            "f:${f.id}", "Monte a frase", Figura.Desenho(f.figura), partes, embaralhar(partes), " ", Fala.Texto(f.texto),
        )
    }

    private fun nomeCompleto(p: Item): Exercicio? {
        val partes = p.textoCompleto?.trim()?.split(Regex("\\s+")).orEmpty()
        if (partes.size < 2) return null
        return Exercicio.Ordenar(
            p.chave, "Monte o nome completo", p.figura, partes, embaralhar(partes), " ", Fala.Texto(partes.joinToString(" ")),
        )
    }

    // ---- opções erradas ----

    private fun quantasErradas(chave: String): Int {
        val opcoes = when (forca(chave)) {
            0, 1 -> 2
            2, 3 -> 3
            else -> 4
        }
        return opcoes.coerceIn(2, maximoDeOpcoes.coerceIn(2, 4)) - 1
    }

    private fun distratores(item: Item): List<Item> {
        val quantas = quantasErradas(item.chave)
        if (item.categoria == Categoria.FAMILIA) {
            val outros = familia.filter { it.chave != item.chave }.shuffled(sorteio)
            val genericos = Vocabulario.todos.filter { it.categoria == Categoria.GENTE }.shuffled(sorteio)
            return (outros + genericos).take(quantas)
        }
        val firme = forca(item.chave) >= 3
        return Vocabulario.todos
            .filter { it.chave != item.chave && it.texto.first() != item.texto.first() }
            .filter { if (firme) it.categoria == item.categoria else it.categoria != item.categoria }
            // Rostos e ações abstratas confundem quando aparecem como resposta errada de objetos.
            .filter { firme || it.categoria !in setOf(Categoria.SENTIR, Categoria.FAZER, Categoria.GENTE) }
            .filter { setOf(it.texto, item.texto) !in confundem }
            .shuffled(sorteio)
            .take(quantas)
    }

    private fun nomesErrados(item: Item): List<Pair<String, Fala>> {
        val outros = familia.filter { it.chave != item.chave && it.texto != item.texto }.shuffled(sorteio).map { it.texto to it.fala }
        val comuns = listOf("Sebastiana", "Raimundo", "Conceição", "Benedito")
            .filter { it != item.texto }.shuffled(sorteio).map { it to Fala.Texto(it) }
        return (outros + comuns).take(quantasErradas(item.chave))
    }

    private fun letrasErradas(letra: String, chave: String): List<String> {
        val firme = forca(chave) >= 3
        return Letras.treinadas
            .filter { it != letra && (firme || !Letras.saoParecidas(it, letra)) }
            .shuffled(sorteio)
            .take(quantasErradas(chave))
    }

    private fun escolhaDeTexto(
        chave: String,
        instrucao: String,
        falas: List<Fala>,
        estimulo: Estimulo?,
        certa: String,
        erradas: List<String>,
        falaDe: (String) -> Fala = { Fala.Texto(it) },
        falaCerta: List<Fala>,
    ) = montarEscolha(
        chave, instrucao, falas, estimulo,
        Opcao(texto = certa, fala = falaDe(certa)),
        erradas.take(quantasErradas(chave)).map { Opcao(texto = it, fala = falaDe(it)) },
        falaCerta,
    )

    private fun montarEscolha(
        chave: String, instrucao: String, falas: List<Fala>, estimulo: Estimulo?,
        certa: Opcao, erradas: List<Opcao>, falaCerta: List<Fala>,
    ): Escolha {
        val opcoes = (erradas + certa).shuffled(sorteio)
        return Escolha(chave, instrucao, falas, estimulo, opcoes, opcoes.indexOfFirst { it === certa }, falaCerta)
    }

    /** Embaralha garantindo que não saia já na ordem certa. */
    private fun embaralhar(partes: List<String>): List<String> {
        if (partes.distinct().size < 2) return partes
        while (true) {
            val nova = partes.shuffled(sorteio)
            if (nova != partes) return nova
        }
    }

    companion object {
        private val confundem = setOf(
            setOf("galo", "galinha"), setOf("boi", "vaca"), setOf("cavalo", "burro"), setOf("café", "xícara"),
            setOf("rio", "peixe"), setOf("feliz", "abraçar"), setOf("menino", "homem"), setOf("menina", "mulher"),
            setOf("triste", "doente"), setOf("dor", "doente"), setOf("casa", "igreja"),
        )

        /** Depois de um erro, o mesmo exercício volta mais fácil: só duas opções. */
        fun facilitar(e: Exercicio, sorteio: Random = Random.Default): Exercicio {
            if (e !is Escolha || e.opcoes.size <= 2) return e
            val certa = e.opcoes[e.certa]
            val errada = e.opcoes.filter { it !== certa }.random(sorteio)
            val novas = listOf(certa, errada).shuffled(sorteio)
            return e.copy(opcoes = novas, certa = novas.indexOfFirst { it === certa })
        }

        fun semAcento(s: String): String =
            java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

        /** Começo de um nome próprio: até a primeira vogal ("Marina" -> "Ma"). */
        fun comecoDoNome(nome: String): String {
            val i = nome.indexOfFirst { semAcento(it.toString()).lowercase() in listOf("a", "e", "i", "o", "u", "y") }
            return if (i < 0 || i == nome.lastIndex) nome.take(1) else nome.take(i + 1)
        }
    }
}
