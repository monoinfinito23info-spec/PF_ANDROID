package com.monoinfinito.precofacil.data.repository

import com.monoinfinito.precofacil.core.domain.ProductLine
import com.monoinfinito.precofacil.data.db.ProductLineDao
import com.monoinfinito.precofacil.data.db.ProductLineEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface PrecoFacilRepository {
    fun observeLines(): Flow<List<ProductLine>>
    suspend fun getCurrentLines(): List<ProductLine>
    suspend fun addLine(line: ProductLine, invoiceNumber: String): Long
    suspend fun deleteLine(id: Long)
    suspend fun clearLines()
}

class RoomPrecoFacilRepository(
    private val dao: ProductLineDao
) : PrecoFacilRepository {

    override fun observeLines(): Flow<List<ProductLine>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getCurrentLines(): List<ProductLine> =
        dao.getAllOnce().map { it.toDomain() }

    override suspend fun addLine(line: ProductLine, invoiceNumber: String): Long =
        dao.insert(line.toEntity(invoiceNumber))

    override suspend fun deleteLine(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun clearLines() {
        dao.clearAll()
    }
}

private fun ProductLineEntity.toDomain(): ProductLine = ProductLine(
    id = id,
    description = description,
    quantity = quantity,
    weightKg = weightKg,
    units = units,
    purchasePrice = purchasePrice,
    exchangeRate = exchangeRate,
    freight = freight,
    marginRate = marginRate
)

private fun ProductLine.toEntity(invoiceNumber: String): ProductLineEntity = ProductLineEntity(
    id = if (id > 0L) id else 0L,
    invoiceNumber = invoiceNumber.trim(),
    description = description.trim(),
    quantity = quantity,
    weightKg = weightKg,
    units = units,
    purchasePrice = purchasePrice,
    exchangeRate = exchangeRate,
    freight = freight,
    marginRate = marginRate,
    createdAtEpochMs = System.currentTimeMillis()
)
