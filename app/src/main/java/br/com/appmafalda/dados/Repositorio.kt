package br.com.appmafalda.dados

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.AtomicFile
import android.util.Log
import br.com.appmafalda.conteudo.Extra
import br.com.appmafalda.conteudo.FrasesDaFamilia
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/** Guarda tudo num único arquivo JSON na memória interna. Não usa internet. */
class Repositorio(private val contexto: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val arquivo = AtomicFile(File(contexto.filesDir, "dados.json"))
    private val pasta = File(contexto.filesDir, "pessoas").apply { mkdirs() }

    private val _dados = MutableStateFlow(carregar())
    val dados: StateFlow<Dados> = _dados

    fun mudar(transformar: (Dados) -> Dados) {
        val novos = transformar(_dados.value)
        if (novos == _dados.value) return
        _dados.value = novos
        gravar(novos)
    }

    private fun gravar(d: Dados) {
        val saida = arquivo.startWrite()
        try {
            saida.write(json.encodeToString(Dados.serializer(), d).toByteArray())
            arquivo.finishWrite(saida)
        } catch (e: Exception) {
            arquivo.failWrite(saida)
            Log.e("Mafalda", "Não consegui salvar", e)
        }
    }

    private fun carregar(): Dados {
        val base = arquivo.baseFile
        if (!base.exists()) return dadosIniciais()
        return try {
            json.decodeFromString(Dados.serializer(), arquivo.readFully().decodeToString())
        } catch (e: Exception) {
            // Nunca jogar fora o progresso: guarda o arquivo ilegível antes de recomeçar.
            Log.e("Mafalda", "Arquivo de dados ilegível", e)
            base.copyTo(File(contexto.filesDir, "dados-com-defeito-${System.currentTimeMillis()}.json"), overwrite = true)
            dadosIniciais()
        }
    }

    @Serializable
    private data class Inicial(val nome: String = "", val pessoas: List<Pessoa> = emptyList())

    /**
     * Se o APK foi montado com assets/privado/familia.json (arquivo que o git ignora),
     * o app já abre com essas pessoas. Ver docs/FAMILIA.md.
     */
    private fun dadosIniciais(): Dados {
        val inicial = try {
            val texto = contexto.assets.open("privado/familia.json").use { it.readBytes().decodeToString() }
            json.decodeFromString(Inicial.serializer(), texto)
        } catch (e: java.io.FileNotFoundException) {
            Inicial()
        }
        val pessoas = inicial.pessoas.map { p ->
            p.copy(foto = p.foto?.let(::copiarPrivado), gravacao = p.gravacao?.let(::copiarPrivado))
        }
        return Dados(nome = inicial.nome, pessoas = pessoas).also { if (it != Dados()) gravar(it) }
    }

    /**
     * Treinos que a família escreveu. Lidos do APK a cada abertura, e não só na primeira,
     * para que uma atualização do app traga as frases novas.
     */
    fun treinosDaFamilia(): List<Extra> = try {
        FrasesDaFamilia.ler(contexto.assets.open("privado/frases.json").use { it.readBytes().decodeToString() })
    } catch (e: java.io.FileNotFoundException) {
        emptyList()
    } catch (e: kotlinx.serialization.SerializationException) {
        // Um erro de digitação no arquivo não pode impedir o treino.
        Log.e("Mafalda", "frases.json com defeito", e)
        emptyList()
    }

    private fun copiarPrivado(nome: String): String {
        val destino = novoArquivo(nome.substringAfterLast('.'))
        contexto.assets.open("privado/$nome").use { entrada -> destino.outputStream().use { entrada.copyTo(it) } }
        return destino.path
    }

    fun novoArquivo(extensao: String) = File(pasta, "${UUID.randomUUID()}.$extensao")

    /** Copia a foto escolhida, já reduzida e com a rotação correta. */
    fun importarFoto(uri: Uri): String {
        val imagem = ImageDecoder.decodeBitmap(ImageDecoder.createSource(contexto.contentResolver, uri)) { d, info, _ ->
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val maior = maxOf(info.size.width, info.size.height)
            if (maior > LADO_MAXIMO) {
                val f = LADO_MAXIMO.toFloat() / maior
                d.setTargetSize((info.size.width * f).toInt().coerceAtLeast(1), (info.size.height * f).toInt().coerceAtLeast(1))
            }
        }
        val destino = novoArquivo("jpg")
        destino.outputStream().use { imagem.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        return destino.path
    }

    fun salvarPessoa(p: Pessoa) {
        val antiga = _dados.value.pessoas.find { it.id == p.id }
        mudar { d ->
            d.copy(pessoas = if (antiga == null) d.pessoas + p else d.pessoas.map { if (it.id == p.id) p else it })
        }
        if (antiga != null) {
            if (antiga.foto != p.foto) apagar(antiga.foto)
            if (antiga.gravacao != p.gravacao) apagar(antiga.gravacao)
        }
    }

    fun removerPessoa(p: Pessoa) {
        mudar { d -> d.copy(pessoas = d.pessoas.filter { it.id != p.id }, memorias = d.memorias - p.chave) }
        apagar(p.foto)
        apagar(p.gravacao)
    }

    fun apagar(caminho: String?) {
        if (caminho != null) File(caminho).delete()
    }

    private companion object {
        const val LADO_MAXIMO = 1280
    }
}
