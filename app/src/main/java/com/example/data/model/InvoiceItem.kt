package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class InvoiceItem(
    val description: String,
    val quantity: Double,
    val unitPrice: Double,
    val vatRate: Double // Pourcentage TVA (e.g., 18.0 ou 20.0)
) {
    val totalHT: Double get() = quantity * unitPrice
    val totalVat: Double get() = totalHT * (vatRate / 100.0)
    val totalTTC: Double get() = totalHT + totalVat
}
