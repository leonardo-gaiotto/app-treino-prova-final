package com.leonardo.apptreino.domain

import com.leonardo.apptreino.TestData
import com.leonardo.apptreino.data.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogSearchTest {

    private val catalog = TestData.catalog

    @Test
    fun `busca ignora maiusculas e acentos`() {
        val results = CatalogSearch.search(catalog, "ELEVACAO", group = null)
        assertEquals(listOf("lateral_raise"), results.map { it.id })
    }

    @Test
    fun `filtra pelo grupo muscular`() {
        val results = CatalogSearch.search(catalog, "", MuscleGroup.CHEST)
        assertEquals(listOf("bench_press", "pec_deck"), results.map { it.id })
    }

    @Test
    fun `combina texto e grupo`() {
        assertEquals(listOf("pull_up"), CatalogSearch.search(catalog, "barra", MuscleGroup.BACK).map { it.id })
        assertTrue(CatalogSearch.search(catalog, "barra", MuscleGroup.CHEST).isEmpty())
    }

    @Test
    fun `busca vazia traz o catalogo inteiro`() {
        assertEquals(catalog, CatalogSearch.search(catalog, "   ", group = null))
    }

    @Test
    fun `normalizacao remove acentos e espacos nas pontas`() {
        assertEquals("elevacao lateral", "  Elevação Lateral ".normalizeForSearch())
    }
}
