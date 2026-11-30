package br.com.cafeteria.domain.model

/** A ordem do enum é a mesma ordem alfabética usada no ORDER BY do banco. */
enum class Categoria(val rotulo: String) {
    CAFE("Cafés"),
    DOCE("Doces"),
    GELADO("Gelados"),
    SALGADO("Salgados"),
}

/**
 * Preço guardado em centavos (inteiro) para não ter erro de arredondamento
 * de Double em soma de dinheiro.
 */
data class Produto(
    val id: Long = 0,
    val nome: String,
    val descricao: String,
    val categoria: Categoria,
    val precoCentavos: Long,
)

data class ItemCarrinho(
    val produto: Produto,
    val quantidade: Int,
) {
    val subtotalCentavos: Long get() = produto.precoCentavos * quantidade
}
