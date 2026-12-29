package com.monoinfinito.precofacil.data.repository

import com.monoinfinito.precofacil.core.domain.ProductLine
import com.monoinfinito.precofacil.data.db.AppDatabase
import com.monoinfinito.precofacil.data.db.ProductLineDao
import com.monoinfinito.precofacil.data.db.ProductLineEntity
import com.monoinfinito.precofacil.data.db.SheetEntity
import com.monoinfinito.precofacil.data.db.SheetDao
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class EditableSheetLine(
    val id: Long,
    val invoiceNumber: String,
    val line: ProductLine,
    val firstMarginRate: Double,
    val secondMarginRate: Double,
    val updatedAtEpochMs: Long
)

interface PrecoFacilRepository {
    fun observeSheets(): Flow<List<SheetEntity>>
    fun observeSheetLines(sheetId: Long): Flow<List<EditableSheetLine>>
    suspend fun ensureDefaultSheet(): Long
    suspend fun cloneSheet(sheetId: Long): Long
    suspend fun getSheetLines(sheetId: Long): List<ProductLine>
    suspend fun addLine(
        sheetId: Long,
        line: ProductLine,
        invoiceNumber: String,
        firstMarginRate: Double,
        secondMarginRate: Double
    ): Long
    suspend fun updateLine(sheetId: Long, item: EditableSheetLine)
    suspend fun deleteLine(sheetId: Long, id: Long)
}

class RoomPrecoFacilRepository(
    private val database: AppDatabase,
    private val dao: ProductLineDao = database.productLineDao(),
    private val sheetDao: SheetDao = database.sheetDao()
) : PrecoFacilRepository {

    override fun observeSheets(): Flow<List<SheetEntity>> = sheetDao.observeAll()

    override fun observeSheetLines(sheetId: Long): Flow<List<EditableSheetLine>> =
        dao.observeBySheet(sheetId).map { entities -> entities.map { it.toEditable() } }

    override suspend fun ensureDefaultSheet(): Long = database.withTransaction {
        sheetDao.getAll().firstOrNull()?.id
            ?: sheetDao.insert(SheetEntity(title = "Folha 1"))
    }

    override suspend fun cloneSheet(sheetId: Long): Long = database.withTransaction {
        val source = requireNotNull(sheetDao.getById(sheetId)) {
            "A folha $sheetId não existe."
        }
        val newSheetId = sheetDao.insert(
            SheetEntity(
                title = "${source.title} (cópia)",
                clonedFromSheetId = source.id
            )
        )
        dao.getBySheet(sheetId).forEach { sourceLine ->
            dao.insert(sourceLine.copy(id = 0L, sheetId = newSheetId))
        }
        newSheetId
    }

    override suspend fun getSheetLines(sheetId: Long): List<ProductLine> =
        dao.getBySheet(sheetId).map { it.toDomain() }

    override suspend fun addLine(
        sheetId: Long,
        line: ProductLine,
        invoiceNumber: String,
        firstMarginRate: Double,
        secondMarginRate: Double
    ): Long = dao.insert(
        line.copy(
            marginRate = firstMarginRate,
            secondMarginRate = secondMarginRate
        ).toEntity(sheetId, invoiceNumber)
    )

    override suspend fun updateLine(sheetId: Long, item: EditableSheetLine) {
        val existing = requireNotNull(dao.getById(item.id, sheetId)) {
            "A linha ${item.id} não pertence à folha $sheetId."
        }
        dao.update(
            item.line.copy(
                id = existing.id,
                marginRate = item.firstMarginRate,
                secondMarginRate = item.secondMarginRate
            ).toEntity(
                sheetId = sheetId,
                invoiceNumber = item.invoiceNumber,
                createdAtEpochMs = existing.createdAtEpochMs,
                updatedAtEpochMs = item.updatedAtEpochMs
            )
        )
    }

    override suspend fun deleteLine(sheetId: Long, id: Long) {
        dao.deleteById(id, sheetId)
    }
}

private fun ProductLineEntity.toDomain(): ProductLine = ProductLine(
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
    secondMarginRate = secondMarginRate
)

private fun ProductLineEntity.toEditable(): EditableSheetLine {
    val line = toDomain()
    return EditableSheetLine(
        id = id,
        invoiceNumber = invoiceNumber,
        line = line,
        firstMarginRate = marginRate,
        secondMarginRate = secondMarginRate,
        updatedAtEpochMs = updatedAtEpochMs
    )
}

private fun ProductLine.toEntity(
    sheetId: Long,
    invoiceNumber: String,
    createdAtEpochMs: Long = System.currentTimeMillis(),
    updatedAtEpochMs: Long = createdAtEpochMs
): ProductLineEntity = ProductLineEntity(
    id = if (id > 0L) id else 0L,
    sheetId = sheetId,
    invoiceNumber = invoiceNumber.trim(),
    description = description.trim(),
    quantity = quantity,
    weightKg = weightKg,
    units = units,
    purchasePrice = purchasePrice,
    exchangeRate = exchangeRate,
    freight = freight,
    marginRate = marginRate,
    secondMarginRate = secondMarginRate,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)
