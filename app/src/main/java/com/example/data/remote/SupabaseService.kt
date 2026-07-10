package com.example.data.remote

import com.example.data.local.InvoiceConverters
import com.example.data.local.InvoiceEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class SupabaseService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val invoiceConverters = InvoiceConverters()

    /**
     * Teste la validité de l'URL Supabase et de la clé API (Anon Key).
     * Effectue une requête HEAD ou un GET minimal sur l'API racine de PostgREST.
     */
    suspend fun testConnection(url: String, key: String): Boolean = withContext(Dispatchers.IO) {
        if (url.isBlank() || key.isBlank()) return@withContext false
        
        // Nettoyer l'URL
        val cleanUrl = url.trim().removeSuffix("/")
        val requestUrl = "$cleanUrl/rest/v1/"
        
        val request = Request.Builder()
            .url(requestUrl)
            .addHeader("apikey", key.trim())
            .addHeader("Authorization", "Bearer ${key.trim()}")
            .get()
            .build()
            
        try {
            client.newCall(request).execute().use { response ->
                // Un code 200 indique que l'API est accessible et que les clés sont valides
                response.isSuccessful
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Synchronise une facture unique vers la table Supabase `invoices`.
     * Utilise le mode Upsert (Mise à jour si le document existe déjà).
     */
    suspend fun syncInvoiceToSupabase(
        url: String,
        key: String,
        invoice: InvoiceEntity
    ): Boolean = withContext(Dispatchers.IO) {
        if (url.isBlank() || key.isBlank()) return@withContext false

        val cleanUrl = url.trim().removeSuffix("/")
        val requestUrl = "$cleanUrl/rest/v1/invoices"

        // Préparer les données sérialisables pour Supabase
        val itemsJson = invoiceConverters.fromItemsList(invoice.items)
        val payloadMap = mapOf(
            "document_number" to invoice.documentNumber,
            "type" to invoice.type,
            "issue_date" to invoice.issueDate,
            "due_date" to invoice.dueDate,
            "client_name" to invoice.clientName,
            "client_email" to invoice.clientEmail,
            "client_nif" to invoice.clientNif,
            "client_phone" to invoice.clientPhone,
            "client_address" to invoice.clientAddress,
            "sender_name" to invoice.senderName,
            "sender_nif" to invoice.senderNif,
            "sender_address" to invoice.senderAddress,
            "sender_email" to invoice.senderEmail,
            "sender_phone" to invoice.senderPhone,
            "currency" to invoice.currency,
            "discount_percent" to invoice.discountPercent,
            "total_ht" to invoice.totalHT,
            "total_vat" to invoice.totalVat,
            "final_total_ttc" to invoice.finalTotalTTC,
            "items_json" to itemsJson,
            "payment_status" to invoice.paymentStatus,
            "payment_method" to invoice.paymentMethod,
            "note" to invoice.note,
            "local_id" to invoice.id
        )

        val jsonAdapter = moshi.adapter(Map::class.java)
        val jsonString = try {
            jsonAdapter.toJson(payloadMap)
        } catch (e: Exception) {
            return@withContext false
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = jsonString.toRequestBody(mediaType)

        // Supabase supporte l'upsert via PostgREST avec l'en-tête Prefer: resolution=merge-duplicates et on-conflict
        val request = Request.Builder()
            .url(requestUrl)
            .addHeader("apikey", key.trim())
            .addHeader("Authorization", "Bearer ${key.trim()}")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "resolution=merge-duplicates, return=minimal")
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                // Si la table n'existe pas encore ou retourne 404, on va logguer l'erreur.
                // Supabase requiert que la table 'invoices' soit créée au préalable par l'utilisateur.
                if (response.code == 404) {
                    System.err.println("Table 'invoices' non trouvée sur Supabase. L'utilisateur doit la créer.")
                }
                response.isSuccessful || response.code == 201
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
