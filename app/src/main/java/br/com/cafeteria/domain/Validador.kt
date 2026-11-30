package br.com.cafeteria.domain

import br.com.cafeteria.util.Moeda

/**
 * Regras de validação dos formulários. Cada função devolve a mensagem de erro
 * ou null quando o valor é válido. Não depende de Android, então é testável
 * com JUnit puro.
 */
object Validador {
    const val TAMANHO_MAXIMO_NOME = 40
    const val TAMANHO_MAXIMO_DESCRICAO = 80
    const val PRECO_MAXIMO_CENTAVOS = 99_999L

    fun nomeCliente(nome: String): String? = when {
        nome.isBlank() -> "Informe o nome do cliente"
        nome.trim().length < 2 -> "O nome precisa ter pelo menos 2 letras"
        else -> null
    }

    fun cep(cep: String): String? = when {
        cep.isBlank() -> "Informe o CEP"
        cep.length != 8 || !cep.all(Char::isDigit) -> "O CEP precisa ter 8 números"
        else -> null
    }

    fun logradouro(logradouro: String): String? =
        if (logradouro.isBlank()) "Informe a rua" else null

    fun numero(numero: String): String? =
        if (numero.isBlank()) "Obrigatório" else null

    fun nomeProduto(nome: String): String? = when {
        nome.isBlank() -> "Informe o nome do produto"
        nome.trim().length < 3 -> "O nome precisa ter pelo menos 3 letras"
        else -> null
    }

    fun preco(texto: String): String? {
        if (texto.isBlank()) return "Informe o preço"
        val centavos = Moeda.paraCentavos(texto) ?: return "Preço inválido. Exemplo: 12,50"
        return when {
            centavos <= 0 -> "O preço precisa ser maior que zero"
            centavos > PRECO_MAXIMO_CENTAVOS -> "O preço máximo é ${Moeda.formatar(PRECO_MAXIMO_CENTAVOS)}"
            else -> null
        }
    }
}
