package com.monoinfinito.precofacil.data.repository

import com.monoinfinito.precofacil.core.domain.ProductLine
import com.monoinfinito.precofacil.core.domain.SheetSummary
import com.monoinfinito.precofacil.core.domain.PricingEngine
import com.monoinfinito.precofacil.data.local.db.ClientDao
import com.monoinfinito.precofacil.data.local.db.ClientEntity
import com.monoinfinito.precofacil.data.local.db.ProductDao
import com.monoinfinito.precofacil.data.local.db.ProductEntity
import com.monoinfinito.precofacil.data.local.db.SheetHistoryDao
import com.monoinfinito.precofacil.data.local.db.SheetHistoryEntity

class PrecoFacilRepository(
    private val productDao: ProductDao,
    private val clientDao: ClientDao,
    private val historyDao: SheetHistoryDao
) {
    suspend fun getCurrentLines(): List<ProductLine> =
        productDao.getAll().map { it.toDomain() }

    suspend fun addLine(line: ProductLine): Long =
        productDao.insert(line.toEntity())

    suspend fun updateLine(line: ProductLine) =
        productDao.update(line.toEntity())

    suspend fun removeLine(id: Long) =
        productDao.deleteById(id)

    suspend fun clearCurrentSheet() =
        productDao.clearAll()

    suspend fun getSummary(): SheetSummary =
        PricingEngine.summarize(getCurrentLines())

    suspend fun getClients(): List<ClientEntity> = clientDao.getAll()
    suspend fun saveClient(client: ClientEntity) = clientDao.upsert(client)
    suspend fun deleteClient(id: Long) = clientDao.deleteById(id)

    suspend fun getHistory(): List<SheetHistoryEntity> = historyDao.getAll()
    suspend fun recordHistory(entry: SheetHistoryEntity): Long = historyDao.insert(entry)

    private fun ProductEntity.toDomain() = ProductLine(
        id = id,
        invoiceNumber = invoiceNumber,
        description = description,
        quantity = quantity,
        weightKg = weightKg,
        units = units,
        purchasePrice = purchasePrice,
        exchangeRate = exchangeRate,
        freight = freight,
        marginRate = marginRate,
        dtRate = dtRate
    )

    private fun ProductLine.toEntity() = ProductEntity(
        id = id,
        invoiceNumber = invoiceNumber,
        description = description,
        quantity = quantity,
        weightKg = weightKg,
        units = units,
        purchasePrice = purchasePrice,
        exchangeRate = exchangeRate,
        freight = freight,
        marginRate = marginRate,
        dtRate = dtRate
    )
}
