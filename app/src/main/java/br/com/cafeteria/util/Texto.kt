package br.com.cafeteria.util

import java.text.Normalizer

private val ACENTOS = Regex("\\p{Mn}+")

/** "Pão de Queijo" -> "pao de queijo". Usado para a busca ignorar acento e maiúscula. */
fun String.semAcento(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(ACENTOS, "").lowercase()

/** "01001000" -> "01001-000" */
fun formatarCep(cep: String): String =
    if (cep.length == 8) "${cep.substring(0, 5)}-${cep.substring(5)}" else cep
