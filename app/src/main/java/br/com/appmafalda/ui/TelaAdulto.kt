package br.com.appmafalda.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import br.com.appmafalda.EstadoDoApp
import br.com.appmafalda.Tela
import br.com.appmafalda.conteudo.Trilha
import br.com.appmafalda.conteudo.Vocabulario
import br.com.appmafalda.dados.Ajustes
import br.com.appmafalda.dados.Dados
import br.com.appmafalda.dados.Pessoa
import br.com.appmafalda.dominio.Fala
import br.com.appmafalda.som.EstadoDaVoz
import br.com.appmafalda.som.Gravador
import br.com.appmafalda.som.falar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

/** Área da família: pessoas, acompanhamento e ajustes. Usa textos de tamanho comum. */
@Composable
fun TelaAdulto(app: EstadoDoApp, dados: Dados) = Fundo {
    var aba by rememberSaveable { mutableIntStateOf(0) }
    var editando by remember { mutableStateOf<Pessoa?>(null) }
    BackHandler { if (editando != null) editando = null else app.ir(Tela.Inicio) }

    val pessoa = editando
    if (pessoa != null) {
        EditarPessoa(app, pessoa, nova = dados.pessoas.none { it.id == pessoa.id }) { editando = null }
        return@Fundo
    }
    Column(Modifier.fillMaxSize()) {
        Topo("Ajustes da família", { app.ir(Tela.Inicio) })
        TabRow(aba, containerColor = Cores.Fundo) {
            listOf("Pessoas", "Acompanhamento", "Ajustes").forEachIndexed { i, t ->
                Tab(aba == i, { aba = i }, text = { Text(t, fontSize = 22.sp) })
            }
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
            Arrangement.spacedBy(20.dp),
        ) {
            when (aba) {
                0 -> AbaPessoas(app, dados) { editando = it }
                1 -> AbaAcompanhamento(app, dados)
                else -> AbaAjustes(app, dados)
            }
        }
    }
}

@Composable
private fun Paragrafo(texto: String, forte: Boolean = false) = Texto(
    texto, tamanho = Tamanho.Adulto, alinhamento = TextAlign.Start,
    peso = if (forte) FontWeight.Bold else FontWeight.Normal, cor = if (forte) Cores.Texto else Cores.TextoSuave,
)

// ---------------------------------------------------------------- pessoas

@Composable
private fun ColumnScope.AbaPessoas(app: EstadoDoApp, dados: Dados, editar: (Pessoa) -> Unit) {
    Paragrafo("Cadastre quem faz parte da vida dela. Só entra no treino quem tem foto. As fotos e gravações ficam guardadas apenas neste tablet.")
    Button({ editar(Pessoa(id = UUID.randomUUID().toString(), nome = "")) }) { Text("Adicionar pessoa", fontSize = 22.sp) }
    dados.pessoas.forEach { p ->
        Cartao(Modifier.fillMaxWidth(), onClick = { editar(p) }) {
            Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
                FiguraView(p.comoItem().figura, Modifier.size(96.dp))
                Column(Modifier.weight(1f)) {
                    Paragrafo(p.nome, forte = true)
                    Paragrafo(listOf(p.nomeCompleto, p.parentesco).filter { it.isNotBlank() }.joinToString(" · "))
                    val falta = listOfNotNull("foto".takeIf { p.foto == null }, "voz gravada".takeIf { p.gravacao == null })
                    if (falta.isNotEmpty()) Paragrafo("Falta: ${falta.joinToString(" e ")}")
                }
                Paragrafo("Editar", forte = true)
            }
        }
    }
}

@Composable
private fun EditarPessoa(app: EstadoDoApp, original: Pessoa, nova: Boolean, fechar: () -> Unit) {
    val contexto = LocalContext.current
    val repo = app.repositorio
    val escopo = rememberCoroutineScope()
    var p by remember { mutableStateOf(original) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var gravando by remember { mutableStateOf(false) }
    var confirmarRemocao by remember { mutableStateOf(false) }
    val gravador = remember { Gravador(contexto) }
    // Arquivos criados aqui e não salvos são apagados ao sair.
    var salvou by remember { mutableStateOf(false) }

    fun trocarFoto(caminho: String) {
        if (p.foto != original.foto) repo.apagar(p.foto)
        p = p.copy(foto = caminho)
    }
    fun importar(uri: Uri) {
        escopo.launch {
            try {
                trocarFoto(withContext(Dispatchers.IO) { repo.importarFoto(uri) })
                aviso = null
            } catch (e: java.io.IOException) {
                aviso = "Não consegui abrir essa foto. Tente outra."
            }
        }
    }
    val escolherFoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { it?.let(::importar) }
    val temporaria = remember { File(File(contexto.cacheDir, "camera").apply { mkdirs() }, "foto.jpg") }
    val uriTemporaria = remember { FileProvider.getUriForFile(contexto, "${contexto.packageName}.arquivos", temporaria) }
    val tirarFoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { if (it) importar(uriTemporaria) }

    fun comecarGravacao() {
        app.voz.calar()
        gravando = gravador.comecar(repo.novoArquivo("m4a"))
        if (!gravando) aviso = "O microfone não respondeu. Feche outros apps que estejam gravando."
    }
    val pedirMicrofone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) comecarGravacao() else aviso = "Sem permissão do microfone não dá para gravar a voz."
    }
    DisposableEffect(Unit) {
        onDispose {
            repo.apagar(gravador.parar()?.path)
            if (!salvou) {
                if (p.foto != original.foto) repo.apagar(p.foto)
                if (p.gravacao != original.gravacao) repo.apagar(p.gravacao)
            }
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Topo(if (nova) "Adicionar pessoa" else p.nome.ifBlank { "Editar pessoa" }, fechar) {
            Button({
                if (p.nome.isBlank()) aviso = "Escreva como ela chama essa pessoa."
                else {
                    salvou = true
                    repo.salvarPessoa(p.copy(nome = p.nome.trim(), nomeCompleto = p.nomeCompleto.trim(), parentesco = p.parentesco.trim(), dica = p.dica.trim()))
                    fechar()
                }
            }) { Text("Salvar", fontSize = 24.sp) }
        }
        Row(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
            Arrangement.spacedBy(40.dp),
        ) {
            Column(Modifier.widthIn(max = 340.dp), Arrangement.spacedBy(14.dp)) {
                FiguraView(p.copy(nome = p.nome.ifBlank { "?" }).comoItem().figura, Modifier.size(320.dp))
                OutlinedButton({ escolherFoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.fillMaxWidth()) {
                    Text("Escolher foto", fontSize = 20.sp)
                }
                OutlinedButton({
                    try {
                        tirarFoto.launch(uriTemporaria)
                    } catch (e: ActivityNotFoundException) {
                        aviso = "Não encontrei um app de câmera neste aparelho."
                    }
                }, Modifier.fillMaxWidth()) { Text("Tirar foto agora", fontSize = 20.sp) }
                Paragrafo("Melhor uma foto só do rosto, sem outras pessoas.")
            }
            Column(Modifier.weight(1f), Arrangement.spacedBy(16.dp)) {
                aviso?.let { Texto(it, tamanho = Tamanho.Adulto, cor = Cores.Terra) }
                Campo("Como ela chama (obrigatório)", p.nome) { p = p.copy(nome = it) }
                Campo("Nome completo", p.nomeCompleto) { p = p.copy(nomeCompleto = it) }
                Campo("O que é dela: neto, marido, vizinha…", p.parentesco) { p = p.copy(parentesco = it) }
                Campo("Pista, sem dizer o nome. Ex.: \"É seu neto mais velho.\"", p.dica) { p = p.copy(dica = it) }
                Paragrafo("Voz: peça para a própria pessoa gravar o nome dela. Ouvir uma voz conhecida ajuda. Sem gravação, o tablet fala o nome.")
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Button({
                        if (gravando) {
                            gravando = false
                            val arquivo = gravador.parar()
                            if (arquivo == null) aviso = "A gravação ficou curta demais. Tente de novo."
                            else {
                                if (p.gravacao != original.gravacao) repo.apagar(p.gravacao)
                                p = p.copy(gravacao = arquivo.path)
                                aviso = null
                            }
                        } else if (contexto.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) comecarGravacao()
                        else pedirMicrofone.launch(Manifest.permission.RECORD_AUDIO)
                    }) { Text(if (gravando) "Parar gravação" else "Gravar o nome", fontSize = 20.sp) }
                    if (p.nome.isNotBlank() || p.gravacao != null) {
                        OutlinedButton({ app.voz.falar(listOf(p.comoItem().fala)) }) { Text("Ouvir", fontSize = 20.sp) }
                    }
                    if (p.gravacao != null) OutlinedButton({
                        if (p.gravacao != original.gravacao) repo.apagar(p.gravacao)
                        p = p.copy(gravacao = null)
                    }) { Text("Tirar gravação", fontSize = 20.sp) }
                }
                if (!nova) TextButton({ confirmarRemocao = true }) { Text("Remover esta pessoa", fontSize = 20.sp, color = Cores.Terra) }
            }
        }
    }
    if (confirmarRemocao) AlertDialog(
        onDismissRequest = { confirmarRemocao = false },
        title = { Text("Remover ${original.nome}?") },
        text = { Text("A foto, a gravação e o progresso dessa pessoa serão apagados deste tablet.") },
        confirmButton = { TextButton({ repo.removerPessoa(original); fechar() }) { Text("Remover") } },
        dismissButton = { TextButton({ confirmarRemocao = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun Campo(rotulo: String, valor: String, mudar: (String) -> Unit) = OutlinedTextField(
    valor, mudar, Modifier.fillMaxWidth(), label = { Text(rotulo, fontSize = 18.sp) }, singleLine = true,
    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Letra, fontSize = 24.sp),
)

// ---------------------------------------------------------------- acompanhamento

@Composable
private fun ColumnScope.AbaAcompanhamento(app: EstadoDoApp, dados: Dados) {
    val hoje = app.diaDeHoje()
    val semana = dados.sessoes.filter { it.dia > hoje - 7 }
    Paragrafo("Últimos 7 dias: ${semana.map { it.dia }.distinct().size} dias de treino, ${semana.sumOf { it.segundos } / 60} minutos, ${semana.size} treinos.", forte = true)
    Paragrafo("Caminho: ${Trilha.licoes.count { it.id in dados.licoesFeitas }} de ${Trilha.licoes.size} treinos feitos. Total: ${dados.sessoes.sumOf { it.segundos } / 60} minutos.")

    val nomes = dados.memorias.mapNotNull { (chave, m) ->
        val nome = when {
            chave.startsWith("l:") -> "letra ${chave.removePrefix("l:")}"
            else -> Vocabulario.porChave(chave)?.texto ?: dados.pessoas.find { it.chave == chave }?.nome
        }
        nome?.let { it to m }
    }
    val dificeis = nomes.filter { it.second.treinos >= 2 && it.second.forca <= 1 }.sortedByDescending { it.second.treinos }
    val firmes = nomes.filter { it.second.forca >= 4 }
    Paragrafo("Precisam de mais ajuda (${dificeis.size})", forte = true)
    Paragrafo(if (dificeis.isEmpty()) "Nada por enquanto." else dificeis.joinToString(", ") { it.first })
    Paragrafo("Já estão firmes (${firmes.size})", forte = true)
    Paragrafo(if (firmes.isEmpty()) "Ainda nenhuma. Uma palavra fica firme depois de vários acertos sem ajuda, em dias diferentes." else firmes.joinToString(", ") { it.first })

    Paragrafo("Últimos treinos", forte = true)
    val formato = remember { DateTimeFormatter.ofPattern("dd/MM") }
    dados.sessoes.takeLast(15).reversed().forEach { s ->
        val titulo = Trilha.licoes.find { it.id == s.licao }?.titulo ?: "Relembrar"
        val nota = if (s.total > 0) " · sem ajuda: ${s.sozinha} de ${s.total}" else ""
        Paragrafo("${LocalDate.ofEpochDay(s.dia).format(formato)} · $titulo · ${(s.segundos / 60).coerceAtLeast(1)} min$nota")
    }
    Paragrafo("Na fala, \"sem ajuda\" é a resposta que ela mesma deu ao conferir. Leve esta tela para o fonoaudiólogo: ele pode sugerir o que reforçar.")
}

// ---------------------------------------------------------------- ajustes

@Composable
private fun ColumnScope.AbaAjustes(app: EstadoDoApp, dados: Dados) {
    val contexto = LocalContext.current
    val a = dados.ajustes
    val voz by app.voz.estado.collectAsState()
    fun mudar(f: (Ajustes) -> Ajustes) = app.repositorio.mudar { it.copy(ajustes = f(it.ajustes)) }
    var nome by remember { mutableStateOf(dados.nome) }

    if (voz == EstadoDaVoz.SEM_PORTUGUES) {
        Cartao(Modifier.fillMaxWidth(), Cores.QueijoClaro, Cores.Terra) {
            Column(Modifier.padding(20.dp), Arrangement.spacedBy(12.dp)) {
                Paragrafo("O tablet não tem a voz em português do Brasil instalada, então o app está mudo.", forte = true)
                Paragrafo("Instale uma vez, com internet: toque no botão, escolha o mecanismo do Google, Português (Brasil), e baixe a voz.")
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Button({
                        try {
                            contexto.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA))
                        } catch (e: ActivityNotFoundException) {
                            contexto.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                        }
                    }) { Text("Instalar a voz", fontSize = 20.sp) }
                    OutlinedButton({ app.voz.verificar() }) { Text("Já instalei", fontSize = 20.sp) }
                }
            }
        }
    }

    Campo("Nome dela (aparece na saudação)", nome) { v -> nome = v; app.repositorio.mudar { it.copy(nome = v.trim()) } }

    Paragrafo("Velocidade da voz", forte = true)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Paragrafo("Devagar")
        Slider(a.velocidade, { v -> mudar { it.copy(velocidade = v) } }, Modifier.widthIn(max = 460.dp).weight(1f, fill = false), valueRange = .5f..1.1f)
        Paragrafo("Normal")
        OutlinedButton({ app.voz.falar("Bom dia! Eu quero um pedaço de queijo.") }) { Text("Testar", fontSize = 20.sp) }
    }
    Opcoes("Quantas opções no máximo", listOf(2, 3, 4), a.maximoDeOpcoes, { "$it" }) { v -> mudar { it.copy(maximoDeOpcoes = v) } }
    Opcoes("Tamanho das letras", listOf(1f, 1.12f), a.escala, { if (it == 1f) "Grande" else "Maior ainda" }) { v -> mudar { it.copy(escala = v) } }
    Opcoes("Sugerir descanso depois de", listOf(15, 20, 30, 45), a.minutosPorDia, { "$it min" }) { v -> mudar { it.copy(minutosPorDia = v) } }
    Chave("Palavras em LETRAS MAIÚSCULAS", a.letrasMaiusculas) { v -> mudar { it.copy(letrasMaiusculas = v) } }
    Chave("Botão para gravar e ouvir a própria voz", a.microfone) { v -> mudar { it.copy(microfone = v) } }
    Chave("Liberar todos os treinos", a.tudoLiberado) { v -> mudar { it.copy(tudoLiberado = v) } }
    Paragrafo("Este app é um apoio para treinar em casa. Ele não substitui o acompanhamento do fonoaudiólogo e do médico.")
}

@Composable
private fun <T> Opcoes(titulo: String, valores: List<T>, atual: T, nome: (T) -> String, escolher: (T) -> Unit) = Row(
    horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Paragrafo(titulo, forte = true)
    valores.forEach { v -> FilterChip(v == atual, { escolher(v) }, { Text(nome(v), fontSize = 20.sp) }) }
}

@Composable
private fun Chave(titulo: String, ligada: Boolean, mudar: (Boolean) -> Unit) = Row(
    horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Switch(ligada, mudar)
    Paragrafo(titulo, forte = true)
}
