package com.monoinfinito.precofacil.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.Index
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "product_lines",
    indices = [Index(value = ["sheetId"])]
)
data class ProductLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @androidx.room.ColumnInfo(defaultValue = "1") val sheetId: Long = 1L,
    val invoiceNumber: String,
    val description: String,
    val quantity: Double,
    val weightKg: Double,
    val units: Int,
    val purchasePrice: Double,
    val exchangeRate: Double,
    val freight: Double,
    val marginRate: Double,
    @androidx.room.ColumnInfo(defaultValue = "0.2")
    val secondMarginRate: Double = 0.20,
    val createdAtEpochMs: Long,
    @androidx.room.ColumnInfo(defaultValue = "0")
    val updatedAtEpochMs: Long = 0L
)

@Dao
interface ProductLineDao {
    @Query("SELECT * FROM product_lines WHERE sheetId = :sheetId ORDER BY id DESC")
    fun observeBySheet(sheetId: Long): Flow<List<ProductLineEntity>>

    @Query("SELECT * FROM product_lines WHERE sheetId = :sheetId ORDER BY id DESC")
    suspend fun getBySheet(sheetId: Long): List<ProductLineEntity>

    @Query("SELECT * FROM product_lines WHERE id = :id AND sheetId = :sheetId LIMIT 1")
    suspend fun getById(id: Long, sheetId: Long): ProductLineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(line: ProductLineEntity): Long

    @Update
    suspend fun update(line: ProductLineEntity)

    @Query("DELETE FROM product_lines WHERE id = :id AND sheetId = :sheetId")
    suspend fun deleteById(id: Long, sheetId: Long)

    @Query("DELETE FROM product_lines WHERE sheetId = :sheetId")
    suspend fun clearSheet(sheetId: Long)
}

@Entity(tableName = "sheets")
data class SheetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val clonedFromSheetId: Long? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Dao
interface SheetDao {
    @Query("SELECT * FROM sheets ORDER BY createdAtEpochMs DESC, id DESC")
    fun observeAll(): Flow<List<SheetEntity>>

    @Query("SELECT * FROM sheets ORDER BY createdAtEpochMs DESC, id DESC")
    suspend fun getAll(): List<SheetEntity>

    @Query("SELECT * FROM sheets WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SheetEntity?

    @Insert
    suspend fun insert(sheet: SheetEntity): Long
}
