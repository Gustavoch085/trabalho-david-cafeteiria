package br.com.cafeteria.domain.model

data class Pedido(
    val id: Long,
    val cliente: String,
    /** Nulo quando o cliente retira no balcão. */
    val endereco: String?,
    val totalCentavos: Long,
    val criadoEm: Long,
    val itens: List<ItemPedido>,
)

data class ItemPedido(
    val nomeProduto: String,
    val quantidade: Int,
    val precoUnitarioCentavos: Long,
) {
    val subtotalCentavos: Long get() = precoUnitarioCentavos * quantidade
}

data class ResumoVendas(
    val quantidadePedidos: Int = 0,
    val totalCentavos: Long = 0,
)
