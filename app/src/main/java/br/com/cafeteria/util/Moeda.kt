package br.com.cafeteria.util

object Moeda {

    private val FORMATO_PRECO = Regex("""\d{1,6}([.,]\d{1,2})?""")

    /** 1250 -> "R$ 12,50" | 123456 -> "R$ 1.234,56" */
    fun formatar(centavos: Long): String {
        val reais = (centavos / 100).toString()
        val comMilhar = StringBuilder(reais.length + reais.length / 3)
        for ((indice, digito) in reais.withIndex()) {
            if (indice > 0 && (reais.length - indice) % 3 == 0) comMilhar.append('.')
            comMilhar.append(digito)
        }
        val resto = centavos % 100
        return "R$ $comMilhar,${if (resto < 10) "0" else ""}$resto"
    }

    /**
     * Converte o texto digitado ("12", "12,5", "12.50") para centavos.
     * Retorna null se o texto não for um preço válido.
     */
    fun paraCentavos(texto: String): Long? {
        val limpo = texto.trim()
        if (!FORMATO_PRECO.matches(limpo)) return null
        val partes = limpo.split(',', '.')
        val reais = partes[0].toLong()
        val centavos = partes.getOrNull(1)?.padEnd(2, '0')?.toLong() ?: 0L
        return reais * 100 + centavos
    }
}
