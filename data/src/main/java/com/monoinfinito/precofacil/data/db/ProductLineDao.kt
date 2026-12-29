package com.monoinfinito.precofacil.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "product_lines")
data class ProductLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val description: String,
    val quantity: Double,
    val weightKg: Double,
    val units: Int,
    val purchasePrice: Double,
    val exchangeRate: Double,
    val freight: Double,
    val marginRate: Double,
    val createdAtEpochMs: Long
)

@Dao
interface ProductLineDao {
    @Query("SELECT * FROM product_lines ORDER BY id DESC")
    fun observeAll(): Flow<List<ProductLineEntity>>

    @Query("SELECT * FROM product_lines ORDER BY id DESC")
    suspend fun getAllOnce(): List<ProductLineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(line: ProductLineEntity): Long

    @Query("DELETE FROM product_lines WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM product_lines")
    suspend fun clearAll()
}
