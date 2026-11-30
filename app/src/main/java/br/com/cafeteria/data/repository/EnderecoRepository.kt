package br.com.cafeteria.data.repository

import android.util.LruCache
import br.com.cafeteria.data.remote.ViaCepApi
import br.com.cafeteria.domain.model.Endereco
import java.io.IOException

sealed interface ResultadoCep {
    data class Encontrado(val endereco: Endereco) : ResultadoCep
    data object NaoEncontrado : ResultadoCep
    data object FalhaDeRede : ResultadoCep
}

class EnderecoRepository(private val api: ViaCepApi) {

    // CEP já consultado não gera outra requisição: a resposta fica em memória.
    private val cache = LruCache<String, Endereco>(TAMANHO_CACHE)

    suspend fun buscarPorCep(cep: String): ResultadoCep {
        cache.get(cep)?.let { return ResultadoCep.Encontrado(it) }

        return try {
            val endereco = api.buscar(cep)
            if (endereco == null) {
                ResultadoCep.NaoEncontrado
            } else {
                cache.put(cep, endereco)
                ResultadoCep.Encontrado(endereco)
            }
        } catch (e: IOException) {
            ResultadoCep.FalhaDeRede
        }
    }

    private companion object {
        const val TAMANHO_CACHE = 20
    }
}
