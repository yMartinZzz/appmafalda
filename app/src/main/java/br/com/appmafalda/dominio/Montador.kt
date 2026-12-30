package br.com.appmafalda.dominio

import br.com.appmafalda.conteudo.Letras
import br.com.appmafalda.conteudo.Trilha
import br.com.appmafalda.conteudo.Verbos
import br.com.appmafalda.conteudo.Vocabulario
import br.com.appmafalda.dominio.Exercicio.Escolha
import kotlin.random.Random

/**
 * Monta a sequência de exercícios de um treino.
 *
 * Ordem de cada frase: ouvir e repetir -> montar ouvindo -> montar a resposta para uma situação -> falar.
 * Ordem de cada palavra: conhecer -> entender (ouvir e tocar) -> ler -> falar.
 * Quanto mais firme a palavra, mais opções aparecem e mais parecidas elas são.
 */
class Montador(
    private val trilha: Trilha,
    /** Pessoas da família que já têm foto. */
    private val familia: List<Item>,
    private val forca: (String) -> Int,
    private val maximoDeOpcoes: Int = 4,
    private val sorteio: Random = Random.Default,
) {
    fun item(chave: String): Item? = Vocabulario.porChave(chave) ?: familia.find { it.chave == chave }

    /** O que pode voltar em "Relembrar". Letras soltas ficam de fora: só aparecem se ela escolher o treino. */
    fun conhece(chave: String): Boolean =
        item(chave) != null || trilha.frase(chave) != null || trilha.conversa(chave) != null || trilha.ditado(chave) != null ||
            Verbos.porChave(chave) != null

    fun montar(conteudo: Conteudo): List<Exercicio> = when (conteudo) {
        is Conteudo.Letras -> letras(conteudo.letras)
        is Conteudo.Palavras -> palavras(conteudo.ids.map(Vocabulario::porId))
        is Conteudo.Silabas -> silabas(conteudo.ids.map(Vocabulario::porId))
        is Conteudo.Juntos -> conteudo.sequencias.flatMap(::juntos)
        is Conteudo.Frases -> frases(conteudo.frases)
        is Conteudo.Conversas -> conversas(conteudo.conversas)
        is Conteudo.Ditados -> conteudo.ditados.flatMap(::ditado)
        Conteudo.Familia -> familia()
        is Conteudo.Revisao -> revisao(conteudo.chaves)
        is Conteudo.Caca -> caca(conteudo)
        is Conteudo.Verbos -> verbos(conteudo.verbos)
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
            if (forca(f.chave) == 0) {
                add(Exercicio.Repetir(f.chave, f.texto, Figura.Desenho(f.figura)))
                add(montarOuvindo(f))
            } else {
                add(completar(f))
            }
        }
        frases.shuffled(sorteio).forEach { add(montarResposta(it)) }
        frases.shuffled(sorteio).forEach { add(dizer(it)) }
    }

    private val Frase.chave get() = "f:$id"

    private fun completar(f: Frase): Escolha = escolhaDeTexto(
        chave = f.chave,
        instrucao = "Complete a frase",
        falas = listOf(Fala.Texto(f.situacao)),
        estimulo = Estimulo(f.texto.replaceFirst(f.lacuna, "____"), Figura.Desenho(f.figura)),
        certa = f.lacuna,
        erradas = f.errada,
        falaCerta = listOf(Fala.Texto(f.texto)),
    )

    private fun montarOuvindo(f: Frase): Exercicio.Ordenar {
        val partes = pedacos(f.texto)
        return Exercicio.Ordenar(
            f.chave, "Monte a frase", Figura.Desenho(f.figura), partes, embaralhar(partes), Fala.Texto(f.texto),
            texto = f.texto, outrasOrdens = f.outrasOrdens.map { OutraOrdem(pedacos(it), it) },
        )
    }

    /** Sem ouvir a frase antes e com palavras que sobram: é preciso entender a situação e construir a resposta. */
    private fun montarResposta(f: Frase): Exercicio.Ordenar {
        val base = montarOuvindo(f)
        val sobras = f.errada.shuffled(sorteio).take(if (forca(f.chave) >= 2) 2 else 1)
        return base.copy(pista = f.situacao, embaralhadas = embaralhar(base.partes + sobras))
    }

    private fun dizer(f: Frase) = Exercicio.Dizer(f.chave, f.situacao, f.texto, comecoDaFrase(f.texto), Figura.Desenho(f.figura))

    private fun conversas(conversas: List<Conversa>): List<Exercicio> = buildList {
        conversas.forEach {
            add(responder(it))
            add(Exercicio.Repetir("c:${it.id}", it.resposta, null))
        }
        conversas.shuffled(sorteio).forEach { add(dizer(it)) }
    }

    private fun responder(c: Conversa): Escolha = escolhaDeTexto(
        chave = "c:${c.id}",
        instrucao = "O que você responde?",
        falas = listOf(Fala.Texto(c.pergunta)),
        estimulo = Estimulo(texto = c.pergunta),
        certa = c.resposta,
        erradas = c.erradas,
        falaCerta = listOf(Fala.Texto(c.resposta)),
    )

    private fun dizer(c: Conversa) = Exercicio.Dizer("c:${c.id}", c.pergunta, c.resposta, comecoDaFrase(c.resposta), null)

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
        validas.forEach { add(relembrar(it)) }
        validas.shuffled(sorteio).forEach { add(relembrarFalando(it)) }
        validas.mapNotNull(::item).filter { it.silabas.size in 2..3 && forca(it.chave) >= 2 && it.categoria != Categoria.FAMILIA }
            .take(2).forEach { add(ordenarSilabas(it)) }
    }

    /**
     * Segue os passos da terapia centrada no verbo (docs/PEDAGOGIA.md): achar quem faz e o quê, duas
     * vezes; esticar a frase com "onde", "quando" ou "com o quê"; julgar se uma frase faz sentido;
     * montar a frase inteira; e, no fim, dizer uma sem as opções à vista.
     */
    private fun verbos(verbos: List<Verbo>): List<Exercicio> = buildList {
        val cenas = verbos.associateWith { it.cenas.random(sorteio) }
        verbos.forEach { v ->
            addAll(quemFaz(v))
            add(esticar(v, cenas.getValue(v)))
        }
        // Sempre há uma frase absurda no treino: além de fazer pensar, costuma fazer rir.
        val sentido = verbos.indices.map { it % 2 == 0 }.shuffled(sorteio)
        verbos.forEachIndexed { i, v -> add(fazSentido(v, cenas.getValue(v), sentido[i])) }
        cenas.entries.shuffled(sorteio).forEach { (v, c) -> add(montarCena(v, c)) }
        cenas.entries.shuffled(sorteio).forEach { (v, c) -> add(dizer(v, c)) }
    }

    /** Dois exercícios com gente diferente: "Quem planta?" e "Quem mais planta?". No segundo entra alguém da família. */
    private fun quemFaz(v: Verbo): List<Exercicio.QuemFaz> {
        val atores = v.atores.shuffled(sorteio)
        val metade = (atores.size + 1) / 2
        val parente = familia.shuffled(sorteio).take(1).map { Ator(Peca(it.texto, it.figura), v.gente) }
        return listOf(
            quemFaz(v, "Quem ${v.forma}?", atores.take(metade)),
            quemFaz(v, "Quem mais ${v.forma}?", parente + atores.drop(metade)),
        )
    }

    /** Verbo novo: duas respostas servem e ela escolhe a sua. Verbo conhecido: só uma serve. */
    private fun quemFaz(v: Verbo, pergunta: String, atores: List<Ator>): Exercicio.QuemFaz {
        val opcoes = maximoDeOpcoes.coerceIn(2, 4)
        val certas = if (opcoes > 2 && forca(v.chave) < 2) 2 else 1
        fun coisas(a: Ator): List<Exercicio.QuemFaz.Coisa> {
            val servem = a.oQue.shuffled(sorteio).take(certas)
            return (servem.map { Exercicio.QuemFaz.Coisa(it, true) } +
                v.naoOQue.shuffled(sorteio).take(opcoes - servem.size).map { Exercicio.QuemFaz.Coisa(it, false) }).shuffled(sorteio)
        }
        val servem = atores.take(certas).map { Exercicio.QuemFaz.Candidato(it.quem, coisas(it)) }
        val naoServem = v.naoQuem.shuffled(sorteio).take(opcoes - servem.size).map { Exercicio.QuemFaz.Candidato(it, emptyList()) }
        return Exercicio.QuemFaz(v.chave, v.forma, pergunta, (servem + naoServem).shuffled(sorteio))
    }

    private fun esticar(v: Verbo, c: Cena): Escolha = escolhaDeTexto(
        chave = v.chave,
        instrucao = c.pergunta,
        falas = listOf(Fala.Texto(v.frase(c.quem, c.oQue)), Fala.Pausa(300), Fala.Texto(c.pergunta)),
        estimulo = Estimulo("${v.frase(c.quem, c.oQue)} ____", c.quem.figura),
        certa = c.complemento,
        erradas = c.erradas,
        falaCerta = listOf(Fala.Texto(v.frase(c))),
    ).copy(textoCerto = v.frase(c))

    private fun fazSentido(v: Verbo, c: Cena, sentido: Boolean): Escolha {
        val certa = v.frase(c.quem, c.oQue)
        val frase = when {
            sentido -> certa
            sorteio.nextBoolean() -> v.frase(v.naoQuem.random(sorteio), c.oQue)
            else -> v.frase(c.quem, v.naoOQue.random(sorteio))
        }
        // Como numa conversa: "A cadeira bebe café?" "Não, a avó bebe café."
        val resposta = "${if (sentido) "Sim" else "Não"}, ${certa.replaceFirstChar(Char::lowercase)}"
        return Escolha(
            v.chave, "Faz sentido?", listOf(Fala.Texto(frase), Fala.Pausa(300), Fala.Texto("Faz sentido?")), Estimulo(frase),
            // Sempre no mesmo lugar: aqui o que se treina é a frase, não achar o botão.
            opcoes = listOf("Sim", "Não").map { Opcao(texto = it, fala = Fala.Texto(it)) }, certa = if (sentido) 0 else 1,
            falaCerta = listOf(Fala.Texto(resposta)), textoCerto = resposta,
        )
    }

    private fun montarCena(v: Verbo, c: Cena): Exercicio.Ordenar {
        val partes = listOf(c.quem.texto, v.forma, c.oQue.texto, c.complemento)
        val sobras = listOf(v.naoOQue.random(sorteio), v.naoQuem.random(sorteio)).map { it.texto }.take(if (forca(v.chave) >= 2) 2 else 1)
        val aoContrario = "${c.complemento.replaceFirstChar(Char::uppercase)}, ${v.frase(c.quem, c.oQue).replaceFirstChar(Char::lowercase)}"
        return Exercicio.Ordenar(
            v.chave, "Monte a frase", c.quem.figura, partes, embaralhar(partes + sobras), Fala.Texto(v.frase(c)),
            pista = "Quem ${v.forma} o quê? ${c.pergunta}", texto = v.frase(c),
            outrasOrdens = listOf(OutraOrdem(listOf(c.complemento, c.quem.texto, v.forma, c.oQue.texto), aoContrario)),
        )
    }

    /** Verbo firme: nem a figura ajuda. Qualquer frase dela serve; a do app é só um exemplo. */
    private fun dizer(v: Verbo, c: Cena) = Exercicio.Dizer(
        v.chave, "Fale uma frase inteira. Quem ${v.forma} o quê?", v.frase(c), comecoDaFrase(v.frase(c)),
        c.quem.figura.takeIf { forca(v.chave) < 3 },
    )

    /**
     * Passatempo sozinho não mostrou melhora da fala (docs/PEDAGOGIA.md), então cada quadro usa o que
     * ela treina e termina com ela falando. Metade das palavras são as que ainda estão fracas.
     */
    private fun caca(c: Conteudo.Caca): List<Exercicio> {
        fun aVista(chave: String) = c.nivel == NivelDeCaca.FACIL || (c.nivel == NivelDeCaca.MEDIO && forca(chave) == 0)
        val candidatas = c.itens.map { PalavraEscondida(it.chave, it.texto, it.figura, "", it.dica, it.fala, null, aVista(it.chave)) } +
            c.frases.map { f ->
                PalavraEscondida(
                    f.chave, f.lacuna, null, f.texto.replaceFirst(f.lacuna, "____"), f.situacao, Fala.Texto(f.lacuna), f.texto, aVista(f.chave),
                )
            }
        val sorteadas = candidatas.shuffled(sorteio)
        val fracas = sorteadas.filter { forca(it.chave) in 1..3 }.take(c.nivel.palavras / 2)
        val palavras = CacaPalavras.escolher((fracas + sorteadas).distinctBy { it.texto.lowercase() }, c.nivel).shuffled(sorteio)
        if (palavras.size < CacaPalavras.MINIMO) return emptyList()
        val grade = CacaPalavras.montar(palavras.map { it.texto }, c.nivel, sorteio) ?: return emptyList()
        return buildList {
            add(Exercicio.Cacar("caca", palavras, grade))
            palavras.sortedBy { forca(it.chave) }.take(3).forEach { p ->
                add(c.frases.find { it.chave == p.chave }?.let(::dizer) ?: Exercicio.Nomear(p.chave, c.itens.first { it.chave == p.chave }))
            }
        }
    }

    private fun relembrar(chave: String): Exercicio =
        item(chave)?.let(::ouvirETocar)
            ?: trilha.frase(chave)?.let(::montarResposta)
            ?: trilha.conversa(chave)?.let(::responder)
            ?: Verbos.porChave(chave)?.let { quemFaz(it).first() }
            ?: ditado(trilha.ditado(chave)!!).first()

    private fun relembrarFalando(chave: String): Exercicio =
        item(chave)?.let { Exercicio.Nomear(chave, it) }
            ?: trilha.frase(chave)?.let(::dizer)
            ?: trilha.conversa(chave)?.let(::dizer)
            ?: Verbos.porChave(chave)?.let { dizer(it, it.cenas.random(sorteio)) }
            ?: ditado(trilha.ditado(chave)!!).last()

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
        else Exercicio.Ordenar(item.chave, "Monte a palavra", item.figura, item.silabas, embaralhar(item.silabas), item.fala)

    private fun nomeCompleto(p: Item): Exercicio? {
        val partes = p.textoCompleto?.trim()?.split(Regex("\\s+")).orEmpty()
        if (partes.size < 2) return null
        return Exercicio.Ordenar(p.chave, "Monte o nome completo", p.figura, partes, embaralhar(partes), Fala.Texto(partes.joinToString(" ")))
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

        private val ligam = setOf("o", "a", "os", "as", "um", "uma", "de", "do", "da", "no", "na", "ao", "à", "com")
        private const val MAXIMO_DE_PECAS = 5

        /**
         * Divide a frase em peças para montar. "por favor" anda sempre junto e, em frase comprida,
         * palavrinhas como "do" e "um" se juntam à seguinte: menos peças, todas com sentido.
         */
        fun pedacos(texto: String): List<String> {
            val p = texto.split(" ").map { it.trim(',', '.', '?', '!') }.toMutableList()
            fun juntar(i: Int) { p[i] = "${p[i]} ${p.removeAt(i + 1)}" }
            p.indexOfFirst { it.equals("por", ignoreCase = true) }.let { if (it >= 0 && p.getOrNull(it + 1) == "favor") juntar(it) }
            while (p.size > MAXIMO_DE_PECAS) {
                val i = p.dropLast(1).indexOfFirst { it.lowercase() in ligam }
                if (i < 0) break
                juntar(i)
            }
            return p
        }

        /** Pista de começo: as duas primeiras palavras, sem nunca entregar a frase toda. */
        fun comecoDaFrase(texto: String): String {
            val palavras = texto.split(" ")
            return palavras.take(minOf(2, palavras.size - 1).coerceAtLeast(1)).joinToString(" ").trimEnd(',', '.', '?', '!')
        }

        /** Depois de um erro, o mesmo exercício volta mais fácil: só duas opções, ou a frase falada antes e sem sobras. */
        fun facilitar(e: Exercicio, sorteio: Random = Random.Default): Exercicio = when {
            e is Escolha && e.opcoes.size > 2 -> {
                val certa = e.opcoes[e.certa]
                val errada = e.opcoes.filter { it !== certa }.random(sorteio)
                val novas = listOf(certa, errada).shuffled(sorteio)
                e.copy(opcoes = novas, certa = novas.indexOfFirst { it === certa })
            }
            e is Exercicio.QuemFaz -> {
                fun <T> duas(lista: List<T>, serve: (T) -> Boolean) =
                    listOf(lista.filter(serve).random(sorteio), lista.filterNot(serve).random(sorteio)).shuffled(sorteio)
                e.copy(quem = duas(e.quem) { it.serve }.map { c -> if (c.serve) c.copy(oQue = duas(c.oQue) { it.serve }) else c })
            }
            e is Exercicio.Ordenar && e.pista != null -> {
                val sobram = e.partes.toMutableList()
                e.copy(instrucao = "Monte a frase", pista = null, embaralhadas = e.embaralhadas.filter { sobram.remove(it) })
            }
            else -> e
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
