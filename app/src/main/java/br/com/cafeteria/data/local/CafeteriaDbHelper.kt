package br.com.cafeteria.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import br.com.cafeteria.domain.model.Categoria
import br.com.cafeteria.domain.model.Produto
import br.com.cafeteria.util.semAcento

/**
 * Cria e versiona o banco SQLite do app.
 * Passar [nomeBanco] nulo cria o banco só em memória (usado nos testes).
 */
class CafeteriaDbHelper(
    context: Context,
    nomeBanco: String? = NOME_BANCO,
) : SQLiteOpenHelper(context.applicationContext, nomeBanco, null, VERSAO) {

    init {
        // WAL: quem está lendo (listagens) não fica travado enquanto um pedido é gravado.
        setWriteAheadLoggingEnabled(true)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(SQL_CRIAR_PRODUTO)
        db.execSQL(SQL_CRIAR_PEDIDO)
        db.execSQL(SQL_CRIAR_ITEM_PEDIDO)
        db.execSQL(SQL_INDICE_PRODUTO)
        db.execSQL(SQL_INDICE_PEDIDO)
        db.execSQL(SQL_INDICE_ITEM_PEDIDO)
        popularCardapioInicial(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, versaoAntiga: Int, versaoNova: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABELA_ITEM_PEDIDO")
        db.execSQL("DROP TABLE IF EXISTS $TABELA_PEDIDO")
        db.execSQL("DROP TABLE IF EXISTS $TABELA_PRODUTO")
        onCreate(db)
    }

    /**
     * O onCreate já roda dentro de uma transação, então os inserts abaixo vão
     * para o disco de uma vez só. O statement é compilado uma única vez e
     * reaproveitado para todos os produtos.
     */
    private fun popularCardapioInicial(db: SQLiteDatabase) {
        db.compileStatement(SQL_INSERIR_PRODUTO).use { insert ->
            for (produto in CARDAPIO_INICIAL) {
                insert.bindString(1, produto.nome)
                insert.bindString(2, produto.nome.semAcento())
                insert.bindString(3, produto.descricao)
                insert.bindString(4, produto.categoria.name)
                insert.bindLong(5, produto.precoCentavos)
                insert.executeInsert()
                insert.clearBindings()
            }
        }
    }

    companion object {
        const val NOME_BANCO = "cafeteria.db"
        const val VERSAO = 1

        const val TABELA_PRODUTO = "produto"
        const val TABELA_PEDIDO = "pedido"
        const val TABELA_ITEM_PEDIDO = "item_pedido"

        private const val SQL_CRIAR_PRODUTO = """
            CREATE TABLE $TABELA_PRODUTO (
                id             INTEGER PRIMARY KEY AUTOINCREMENT,
                nome           TEXT    NOT NULL,
                nome_busca     TEXT    NOT NULL,
                descricao      TEXT    NOT NULL DEFAULT '',
                categoria      TEXT    NOT NULL,
                preco_centavos INTEGER NOT NULL CHECK (preco_centavos > 0)
            )"""

        private const val SQL_CRIAR_PEDIDO = """
            CREATE TABLE $TABELA_PEDIDO (
                id             INTEGER PRIMARY KEY AUTOINCREMENT,
                cliente        TEXT    NOT NULL,
                endereco       TEXT,
                total_centavos INTEGER NOT NULL CHECK (total_centavos >= 0),
                criado_em      INTEGER NOT NULL
            )"""

        // nome e preço são copiados para o item: se o produto mudar ou for
        // excluído depois, o histórico do pedido continua igual.
        private const val SQL_CRIAR_ITEM_PEDIDO = """
            CREATE TABLE $TABELA_ITEM_PEDIDO (
                id                      INTEGER PRIMARY KEY AUTOINCREMENT,
                pedido_id               INTEGER NOT NULL
                                        REFERENCES $TABELA_PEDIDO(id) ON DELETE CASCADE,
                produto_id              INTEGER
                                        REFERENCES $TABELA_PRODUTO(id) ON DELETE SET NULL,
                nome_produto            TEXT    NOT NULL,
                quantidade              INTEGER NOT NULL CHECK (quantidade > 0),
                preco_unitario_centavos INTEGER NOT NULL
            )"""

        // Índices nas colunas usadas em WHERE / ORDER BY / JOIN.
        private const val SQL_INDICE_PRODUTO =
            "CREATE INDEX idx_produto_categoria_nome ON $TABELA_PRODUTO(categoria, nome_busca)"
        private const val SQL_INDICE_PEDIDO =
            "CREATE INDEX idx_pedido_criado_em ON $TABELA_PEDIDO(criado_em)"
        private const val SQL_INDICE_ITEM_PEDIDO =
            "CREATE INDEX idx_item_pedido_pedido ON $TABELA_ITEM_PEDIDO(pedido_id)"

        const val SQL_INSERIR_PRODUTO = """
            INSERT INTO $TABELA_PRODUTO (nome, nome_busca, descricao, categoria, preco_centavos)
            VALUES (?, ?, ?, ?, ?)"""

        private val CARDAPIO_INICIAL = listOf(
            Produto(nome = "Espresso", descricao = "Café curto e encorpado, 50 ml", categoria = Categoria.CAFE, precoCentavos = 650),
            Produto(nome = "Cappuccino", descricao = "Espresso, leite vaporizado e canela", categoria = Categoria.CAFE, precoCentavos = 1200),
            Produto(nome = "Café com leite", descricao = "Café coado com leite quente", categoria = Categoria.CAFE, precoCentavos = 800),
            Produto(nome = "Mocha", descricao = "Espresso, chocolate e chantilly", categoria = Categoria.CAFE, precoCentavos = 1450),
            Produto(nome = "Latte", descricao = "Espresso com bastante leite cremoso", categoria = Categoria.CAFE, precoCentavos = 1100),
            Produto(nome = "Brownie", descricao = "Chocolate meio amargo com nozes", categoria = Categoria.DOCE, precoCentavos = 950),
            Produto(nome = "Bolo de cenoura", descricao = "Fatia com cobertura de chocolate", categoria = Categoria.DOCE, precoCentavos = 850),
            Produto(nome = "Cookie", descricao = "Baunilha com gotas de chocolate", categoria = Categoria.DOCE, precoCentavos = 700),
            Produto(nome = "Café gelado", descricao = "Cold brew com gelo, 300 ml", categoria = Categoria.GELADO, precoCentavos = 1300),
            Produto(nome = "Frappé de caramelo", descricao = "Café batido com gelo e caramelo", categoria = Categoria.GELADO, precoCentavos = 1690),
            Produto(nome = "Suco de laranja", descricao = "Natural, feito na hora, 400 ml", categoria = Categoria.GELADO, precoCentavos = 990),
            Produto(nome = "Pão de queijo", descricao = "Porção com 4 unidades", categoria = Categoria.SALGADO, precoCentavos = 900),
            Produto(nome = "Croissant", descricao = "Folhado na manteiga", categoria = Categoria.SALGADO, precoCentavos = 1050),
            Produto(nome = "Misto quente", descricao = "Presunto e queijo no pão de forma", categoria = Categoria.SALGADO, precoCentavos = 1150),
        )
    }
}
