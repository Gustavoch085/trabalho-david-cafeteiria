package br.com.cafeteria.domain

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadorTest {

    @Test
    fun `nome do cliente vazio ou curto e invalido`() {
        assertNotNull(Validador.nomeCliente(""))
        assertNotNull(Validador.nomeCliente("   "))
        assertNotNull(Validador.nomeCliente(" A "))
        assertNull(Validador.nomeCliente("Ana"))
    }

    @Test
    fun `cep precisa ter 8 numeros`() {
        assertNotNull(Validador.cep(""))
        assertNotNull(Validador.cep("1234567"))
        assertNotNull(Validador.cep("1234567a"))
        assertNull(Validador.cep("01001000"))
    }

    @Test
    fun `rua e numero sao obrigatorios`() {
        assertNotNull(Validador.logradouro(" "))
        assertNull(Validador.logradouro("Praça da Sé"))
        assertNotNull(Validador.numero(""))
        assertNull(Validador.numero("S/N"))
    }

    @Test
    fun `nome do produto vazio ou curto e invalido`() {
        assertNotNull(Validador.nomeProduto(""))
        assertNotNull(Validador.nomeProduto("ab"))
        assertNull(Validador.nomeProduto("Chá"))
    }

    @Test
    fun `preco precisa ser numero maior que zero`() {
        assertNotNull(Validador.preco(""))
        assertNotNull(Validador.preco("abc"))
        assertNotNull(Validador.preco("0"))
        assertNotNull(Validador.preco("0,00"))
        assertNotNull(Validador.preco("1000"))
        assertNull(Validador.preco("0,50"))
        assertNull(Validador.preco("12,50"))
        assertNull(Validador.preco("999,99"))
    }
}
