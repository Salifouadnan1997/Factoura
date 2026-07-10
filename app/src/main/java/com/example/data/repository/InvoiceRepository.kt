package com.example.data.repository

import com.example.data.local.InvoiceDao
import com.example.data.local.InvoiceEntity
import com.example.data.remote.SupabaseService
import kotlinx.coroutines.flow.Flow

class InvoiceRepository(
    private val invoiceDao: InvoiceDao,
    private val supabaseService: SupabaseService = SupabaseService()
) {
    val allInvoices: Flow<List<InvoiceEntity>> = invoiceDao.getAllInvoices()

    fun getInvoiceById(id: Long): Flow<InvoiceEntity?> {
        return invoiceDao.getInvoiceById(id)
    }

    suspend fun getInvoiceByIdSuspend(id: Long): InvoiceEntity? {
        return invoiceDao.getInvoiceByIdSuspend(id)
    }

    suspend fun insertInvoice(invoice: InvoiceEntity): Long {
        return invoiceDao.insertInvoice(invoice)
    }

    suspend fun updateInvoice(invoice: InvoiceEntity) {
        invoiceDao.updateInvoice(invoice)
    }

    suspend fun deleteInvoiceById(id: Long) {
        invoiceDao.deleteInvoiceById(id)
    }

    /**
     * Synchronise toutes les factures non synchronisées vers Supabase.
     * Met à jour le flag de synchronisation local en cas de succès.
     * @return Le nombre de factures synchronisées avec succès.
     */
    suspend fun syncUnsyncedInvoices(supabaseUrl: String, supabaseKey: String): Int {
        if (supabaseUrl.isBlank() || supabaseKey.isBlank()) return 0
        
        val unsynced = invoiceDao.getUnsyncedInvoices()
        if (unsynced.isEmpty()) return 0

        var successCount = 0
        for (invoice in unsynced) {
            val success = supabaseService.syncInvoiceToSupabase(supabaseUrl, supabaseKey, invoice)
            if (success) {
                // Mettre à jour l'état de synchronisation en local
                invoiceDao.updateSyncStatus(
                    id = invoice.id,
                    isSynced = true,
                    syncedAt = System.currentTimeMillis(),
                    supabaseId = "sb_${invoice.documentNumber}"
                )
                successCount++
            }
        }
        return successCount
    }

    /**
     * Teste la connexion à Supabase.
     */
    suspend fun testSupabaseConnection(supabaseUrl: String, supabaseKey: String): Boolean {
        return supabaseService.testConnection(supabaseUrl, supabaseKey)
    }
}
