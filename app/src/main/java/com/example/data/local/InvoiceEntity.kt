package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.InvoiceItem

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentNumber: String, // ex: FAC-2026-0001 ou QUI-2026-0001
    val type: String, // "FACTURE" (Facture normalisée) ou "QUITTANCE" (Reçu de paiement)
    val issueDate: String, // ex: "2026-07-02"
    val dueDate: String, // ex: "2026-08-02" (Non applicable aux quittances)
    
    // Client (Acheteur)
    val clientName: String,
    val clientEmail: String,
    val clientNif: String, // Identifiant fiscal / IFU / SIRET
    val clientPhone: String,
    val clientAddress: String,
    
    // Émetteur (Vendeur / Entreprise SaaS)
    val senderName: String,
    val senderNif: String, // Identifiant fiscal / IFU / Siret
    val senderAddress: String,
    val senderEmail: String,
    val senderPhone: String,
    
    // Tarification & Items
    val currency: String = "EUR", // EUR, USD, XOF, CAD, etc.
    val discountPercent: Double = 0.0, // Remise globale en %
    val items: List<InvoiceItem> = emptyList(), // Liste d'articles sérialisée
    
    // Statuts & Paiement
    val paymentStatus: String = "UNPAID", // "UNPAID", "PAID", "DRAFT", "CANCELED"
    val paymentMethod: String = "VIREMENT", // "VIREMENT", "CARTE", "ESPECES", "MOBILE_MONEY"
    val note: String = "",
    
    // Supabase Sync Metadata
    val isSynced: Boolean = false,
    val syncedAt: Long = 0L,
    val supabaseId: String? = null // ID unique sur Supabase pour la fusion de doublons
) {
    // Calculs de facture conformes aux normes internationales
    val totalHT: Double
        get() = items.sumOf { it.totalHT }

    val totalVat: Double
        get() = items.sumOf { it.totalVat }

    val totalTTCBeforeDiscount: Double
        get() = totalHT + totalVat

    val discountAmount: Double
        get() = totalTTCBeforeDiscount * (discountPercent / 100.0)

    val finalTotalTTC: Double
        get() = totalTTCBeforeDiscount - discountAmount
}
