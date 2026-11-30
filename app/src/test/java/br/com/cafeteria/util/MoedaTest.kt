package br.com.cafeteria.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoedaTest {

    @Test
    fun `formata centavos em reais`() {
        assertEquals("R$ 0,05", Moeda.formatar(5))
        assertEquals("R$ 6,50", Moeda.formatar(650))
        assertEquals("R$ 12,00", Moeda.formatar(1200))
        assertEquals("R$ 999,99", Moeda.formatar(99_999))
        assertEquals("R$ 1.234,56", Moeda.formatar(123_456))
        assertEquals("R$ 1.000.000,00", Moeda.formatar(100_000_000))
    }

    @Test
    fun `converte texto digitado para centavos`() {
        assertEquals(1200L, Moeda.paraCentavos("12"))
        assertEquals(1250L, Moeda.paraCentavos("12,5"))
        assertEquals(1250L, Moeda.paraCentavos("12,50"))
        assertEquals(1250L, Moeda.paraCentavos("12.50"))
        assertEquals(1205L, Moeda.paraCentavos(" 12,05 "))
        assertEquals(0L, Moeda.paraCentavos("0"))
    }

    @Test
    fun `rejeita texto que nao e preco`() {
        assertNull(Moeda.paraCentavos(""))
        assertNull(Moeda.paraCentavos("abc"))
        assertNull(Moeda.paraCentavos("-5"))
        assertNull(Moeda.paraCentavos("12,"))
        assertNull(Moeda.paraCentavos(",50"))
        assertNull(Moeda.paraCentavos("12,505"))
        assertNull(Moeda.paraCentavos("1.234,56"))
        assertNull(Moeda.paraCentavos("12345678"))
    }

    @Test
    fun `remove acentos para a busca`() {
        assertEquals("pao de queijo", "Pão de Queijo".semAcento())
        assertEquals("cafe gelado", "CAFÉ gelado".semAcento())
    }

    @Test
    fun `formata cep com hifen`() {
        assertEquals("01001-000", formatarCep("01001000"))
        assertEquals("0100", formatarCep("0100"))
    }
}
