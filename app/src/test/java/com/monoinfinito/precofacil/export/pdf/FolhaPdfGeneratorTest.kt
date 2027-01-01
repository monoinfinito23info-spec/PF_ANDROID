package com.monoinfinito.precofacil.export.pdf

import com.monoinfinito.precofacil.core.domain.CalculatedLine
import com.monoinfinito.precofacil.core.domain.PricingEngine
import com.monoinfinito.precofacil.core.domain.ProductLine
import org.junit.Assert.assertEquals
import org.junit.Test

class FolhaPdfGeneratorTest {
    @Test
    fun bambaYaRowsWithoutGeneralCostsLeaveKgsAndGeneraisBlank() {
        val calculated = bambaYaLines(
            firstGeneralCosts = 0.0,
            secondGeneralCosts = 0.0
        )

        assertEquals("", FolhaPdfGenerator.lineCellValues(calculated[0])[3])
        assertEquals("", FolhaPdfGenerator.lineCellValues(calculated[0])[7])
        assertEquals("50.400,00", FolhaPdfGenerator.lineCellValues(calculated[0])[8])
        assertEquals(
            "TOTAIS | UNID: 55 | Compra: 107.000,00 | D.T: 21.400,00 | " +
                "P.C.A: 128.400,00 | Margem: 25.680,00 | P.V.G: 154.080,00 | P.V.R: —",
            FolhaPdfGenerator.totalsText(calculated)
        )
    }

    @Test
    fun bambaYaRowsWithGeneralCostsMatchExpectedPcaMarginAndTotalsAt20Percent() {
        val calculated = bambaYaLines(
            firstGeneralCosts = 5_000.0,
            secondGeneralCosts = 7_000.0
        )
        val firstLine = FolhaPdfGenerator.lineCellValues(calculated[0])
        val secondLine = FolhaPdfGenerator.lineCellValues(calculated[1])

        assertEquals("5.000,00", firstLine[7])
        assertEquals("55.400,00", firstLine[8])
        assertEquals("11.080,00", firstLine[10])
        assertEquals("66.480,00", firstLine[11])
        assertEquals("2.216,00", firstLine[12])
        assertEquals("7.000,00", secondLine[7])
        assertEquals("85.000,00", secondLine[8])
        assertEquals("17.000,00", secondLine[10])
        assertEquals("102.000,00", secondLine[11])
        assertEquals("4.080,00", secondLine[12])
        assertEquals(
            "TOTAIS | UNID: 55 | Compra: 107.000,00 | D.T: 21.400,00 | " +
                "Gerais: 12.000,00 | P.C.A: 140.400,00 | Margem: 28.080,00 | " +
                "P.V.G: 168.480,00 | P.V.R: —",
            FolhaPdfGenerator.totalsText(calculated)
        )
    }

    @Test
    fun bambaYaRowsRecalculateMarginAt30Percent() {
        val calculated = bambaYaLines(
            firstGeneralCosts = 5_000.0,
            secondGeneralCosts = 7_000.0,
            marginRate = 0.30
        )
        val firstLine = FolhaPdfGenerator.lineCellValues(calculated[0])
        val secondLine = FolhaPdfGenerator.lineCellValues(calculated[1])

        assertEquals("30%", firstLine[9])
        assertEquals("16.620,00", firstLine[10])
        assertEquals("72.020,00", firstLine[11])
        assertEquals("2.400,67", firstLine[12])
        assertEquals("25.500,00", secondLine[10])
        assertEquals("110.500,00", secondLine[11])
        assertEquals("4.420,00", secondLine[12])
        assertEquals(
            "TOTAIS | UNID: 55 | Compra: 107.000,00 | D.T: 21.400,00 | " +
                "Gerais: 12.000,00 | P.C.A: 140.400,00 | Margem: 42.120,00 | " +
                "P.V.G: 182.520,00 | P.V.R: —",
            FolhaPdfGenerator.totalsText(calculated)
        )
    }

    private fun bambaYaLines(
        firstGeneralCosts: Double,
        secondGeneralCosts: Double,
        marginRate: Double = 0.20
    ): List<CalculatedLine> =
        listOf(
            ProductLine(
                invoiceNumber = "FR 53746",
                description = "Chapéus Nike",
                quantity = 30.0,
                weightKg = 0.0,
                units = 30,
                purchasePrice = 42_000.0,
                exchangeRate = 1.0,
                freight = firstGeneralCosts,
                marginRate = marginRate
            ),
            ProductLine(
                invoiceNumber = "FR 53746",
                description = "Chinelas",
                quantity = 25.0,
                weightKg = 0.0,
                units = 25,
                purchasePrice = 65_000.0,
                exchangeRate = 1.0,
                freight = secondGeneralCosts,
                marginRate = marginRate
            )
        ).map(PricingEngine::calculateLine)
}
