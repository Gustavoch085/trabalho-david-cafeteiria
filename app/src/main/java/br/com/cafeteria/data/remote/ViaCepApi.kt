package br.com.cafeteria.data.remote

import br.com.cafeteria.domain.model.Endereco
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Cliente REST da API pública ViaCEP (https://viacep.com.br).
 * GET {baseUrl}/{cep}/json/ devolve o endereço em JSON.
 */
class ViaCepApi(
    private val baseUrl: String = "https://viacep.com.br/ws",
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {

    /**
     * Retorna o endereço do CEP ou null se o CEP não existir.
     * A chamada de rede roda no dispatcher de IO, nunca na thread da interface.
     *
     * @throws IOException em falha de rede, timeout ou resposta inesperada.
     */
    suspend fun buscar(cep: String): Endereco? = withContext(io) {
        val conexao = URL("$baseUrl/$cep/json/").openConnection() as HttpURLConnection
        try {
            conexao.requestMethod = "GET"
            conexao.connectTimeout = TIMEOUT_MS
            conexao.readTimeout = TIMEOUT_MS
            conexao.setRequestProperty("Accept", "application/json")

            when (val status = conexao.responseCode) {
                HttpURLConnection.HTTP_OK -> {
                    val corpo = conexao.inputStream.bufferedReader().use { it.readText() }
                    interpretar(corpo)
                }
                // A ViaCEP responde 400 quando o CEP tem formato inválido.
                HttpURLConnection.HTTP_BAD_REQUEST, HttpURLConnection.HTTP_NOT_FOUND -> null
                else -> throw IOException("Resposta HTTP $status da ViaCEP")
            }
        } finally {
            conexao.disconnect()
        }
    }

    companion object {
        private const val TIMEOUT_MS = 8_000

        /** CEP inexistente volta como HTTP 200 com {"erro": true}. */
        fun interpretar(corpo: String): Endereco? {
            try {
                val json = JSONObject(corpo)
                if (json.has("erro")) return null
                return Endereco(
                    cep = json.optString("cep").filter(Char::isDigit),
                    logradouro = json.optString("logradouro"),
                    bairro = json.optString("bairro"),
                    cidade = json.optString("localidade"),
                    uf = json.optString("uf"),
                )
            } catch (e: JSONException) {
                throw IOException("JSON inválido recebido da ViaCEP", e)
            }
        }
    }
}
