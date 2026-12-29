package com.monoinfinito.precofacil.data.local.db

interface ProductDao {
    suspend fun getAll(): List<ProductEntity>
    suspend fun insert(item: ProductEntity): Long
    suspend fun update(item: ProductEntity)
    suspend fun deleteById(id: Long)
    suspend fun clearAll()
}

interface ClientDao {
    suspend fun getAll(): List<ClientEntity>
    suspend fun upsert(client: ClientEntity)
    suspend fun deleteById(id: Long)
}

interface SheetHistoryDao {
    suspend fun getAll(): List<SheetHistoryEntity>
    suspend fun insert(entry: SheetHistoryEntity): Long
    suspend fun deleteById(id: Long)
}
