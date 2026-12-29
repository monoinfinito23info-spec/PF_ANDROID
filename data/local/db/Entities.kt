package com.monoinfinito.precofacil.data.local.db

data class ProductEntity(
    val id: Long = 0L,
    val invoiceNumber: String,
    val description: String,
    val quantity: Double,
    val weightKg: Double,
    val units: Int,
    val purchasePrice: Double,
    val exchangeRate: Double,
    val freight: Double,
    val marginRate: Double,
    val dtRate: Double = 0.20,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

data class ClientEntity(
    val id: Long = 0L,
    val name: String,
    val nif: String
)

data class SheetHistoryEntity(
    val id: Long = 0L,
    val title: String,
    val entityName: String,
    val nif: String,
    val itemCount: Int,
    val totalPvg: Double,
    val pdfPath: String,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
