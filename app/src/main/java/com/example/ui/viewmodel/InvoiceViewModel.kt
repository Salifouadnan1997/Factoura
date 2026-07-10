package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.AppDatabase
import com.example.data.local.InvoiceEntity
import com.example.data.model.InvoiceItem
import com.example.data.repository.InvoiceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class SyncState {
    object Idle : SyncState()
    object Syncing : SyncState()
    data class Success(val count: Int) : SyncState()
    data class Error(val message: String) : SyncState()
}

class InvoiceViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = InvoiceRepository(database.invoiceDao())

    // Liste complète des factures locales
    val allInvoices: StateFlow<List<InvoiceEntity>> = repository.allInvoices
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Filtres
    private val _filterType = MutableStateFlow("ALL") // "ALL", "FACTURE", "QUITTANCE"
    val filterType = _filterType.asStateFlow()

    private val _filterStatus = MutableStateFlow("ALL") // "ALL", "PAID", "UNPAID", "CANCELED"
    val filterStatus = _filterStatus.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    // Liste filtrée des factures
    val filteredInvoices: StateFlow<List<InvoiceEntity>> = combine(
        allInvoices,
        _filterType,
        _filterStatus,
        _searchQuery
    ) { invoices, type, status, query ->
        invoices.filter { invoice ->
            val matchesType = type == "ALL" || invoice.type == type
            val matchesStatus = status == "ALL" || invoice.paymentStatus == status
            val matchesSearch = query.isBlank() || 
                    invoice.clientName.contains(query, ignoreCase = true) ||
                    invoice.documentNumber.contains(query, ignoreCase = true) ||
                    invoice.clientNif.contains(query, ignoreCase = true)
            matchesType && matchesStatus && matchesSearch
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Émetteur par défaut (Informations de l'entreprise SaaS / Émetteur)
    private val _senderName = MutableStateFlow("SaaS Global Solutions E.U.")
    val senderName = _senderName.asStateFlow()

    private val _senderNif = MutableStateFlow("IFU-12026849310")
    val senderNif = _senderNif.asStateFlow()

    private val _senderAddress = MutableStateFlow("100 Rue des Entrepreneurs, Paris, France")
    val senderAddress = _senderAddress.asStateFlow()

    private val _senderEmail = MutableStateFlow("billing@saasglobalsolutions.com")
    val senderEmail = _senderEmail.asStateFlow()

    private val _senderPhone = MutableStateFlow("+33 1 47 20 00 01")
    val senderPhone = _senderPhone.asStateFlow()

    // Configuration Supabase (Pré-remplie avec le BuildConfig injecté depuis .env, sinon vide)
    private val _supabaseUrl = MutableStateFlow(
        if (BuildConfig.SUPABASE_URL != "https://your-project-ref.supabase.co") BuildConfig.SUPABASE_URL else ""
    )
    val supabaseUrl = _supabaseUrl.asStateFlow()

    private val _supabaseKey = MutableStateFlow(
        if (BuildConfig.SUPABASE_KEY != "your-supabase-anon-key") BuildConfig.SUPABASE_KEY else ""
    )
    val supabaseKey = _supabaseKey.asStateFlow()

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState = _syncState.asStateFlow()

    private val _connectionTestResult = MutableStateFlow<Boolean?>(null)
    val connectionTestResult = _connectionTestResult.asStateFlow()

    // State pour l'édition/création d'un document
    private val _currentInvoiceId = MutableStateFlow<Long?>(null)
    val currentInvoiceId = _currentInvoiceId.asStateFlow()

    val docType = MutableStateFlow("FACTURE") // "FACTURE" ou "QUITTANCE"
    val docNumber = MutableStateFlow("")
    val clientName = MutableStateFlow("")
    val clientEmail = MutableStateFlow("")
    val clientNif = MutableStateFlow("")
    val clientPhone = MutableStateFlow("")
    val clientAddress = MutableStateFlow("")
    val currency = MutableStateFlow("EUR") // EUR, USD, XOF, CAD
    val discountPercent = MutableStateFlow(0.0)
    val invoiceItems = MutableStateFlow<List<InvoiceItem>>(emptyList())
    val paymentStatus = MutableStateFlow("UNPAID") // "UNPAID", "PAID", "DRAFT", "CANCELED"
    val paymentMethod = MutableStateFlow("VIREMENT") // "VIREMENT", "CARTE", "ESPECES", "MOBILE_MONEY"
    val note = MutableStateFlow("")

    init {
        generateNewDocumentNumber()
    }

    fun setFilterType(type: String) {
        _filterType.value = type
    }

    fun setFilterStatus(status: String) {
        _filterStatus.value = status
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSenderProfile(name: String, nif: String, address: String, email: String, phone: String) {
        _senderName.value = name
        _senderNif.value = nif
        _senderAddress.value = address
        _senderEmail.value = email
        _senderPhone.value = phone
    }

    fun updateSupabaseConfig(url: String, key: String) {
        _supabaseUrl.value = url.trim()
        _supabaseKey.value = key.trim()
        _connectionTestResult.value = null
    }

    fun generateNewDocumentNumber() {
        val dateFormat = SimpleDateFormat("yyyyMM", Locale.getDefault())
        val dateString = dateFormat.format(Date())
        val prefix = if (docType.value == "FACTURE") "FAC" else "QUI"
        val randomNumber = (1000..9999).random() // Garantit un ID unique
        docNumber.value = "$prefix-$dateString-$randomNumber"
    }

    fun addInvoiceItem(item: InvoiceItem) {
        invoiceItems.value = invoiceItems.value + item
    }

    fun removeInvoiceItem(index: Int) {
        val current = invoiceItems.value.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            invoiceItems.value = current
        }
    }

    fun resetInvoiceForm() {
        _currentInvoiceId.value = null
        clientName.value = ""
        clientEmail.value = ""
        clientNif.value = ""
        clientPhone.value = ""
        clientAddress.value = ""
        currency.value = "EUR"
        discountPercent.value = 0.0
        invoiceItems.value = emptyList()
        paymentStatus.value = "UNPAID"
        paymentMethod.value = "VIREMENT"
        note.value = ""
        generateNewDocumentNumber()
    }

    fun loadInvoiceForEditing(invoice: InvoiceEntity) {
        _currentInvoiceId.value = invoice.id
        docType.value = invoice.type
        docNumber.value = invoice.documentNumber
        clientName.value = invoice.clientName
        clientEmail.value = invoice.clientEmail
        clientNif.value = invoice.clientNif
        clientPhone.value = invoice.clientPhone
        clientAddress.value = invoice.clientAddress
        currency.value = invoice.currency
        discountPercent.value = invoice.discountPercent
        invoiceItems.value = invoice.items
        paymentStatus.value = invoice.paymentStatus
        paymentMethod.value = invoice.paymentMethod
        note.value = invoice.note
    }

    fun saveInvoice(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val invoice = InvoiceEntity(
                id = _currentInvoiceId.value ?: 0L,
                documentNumber = docNumber.value.ifBlank { "DOC-${System.currentTimeMillis()}" },
                type = docType.value,
                issueDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
                dueDate = if (docType.value == "FACTURE") {
                    // Échéance standard à 30 jours
                    val thirtyDaysMs = 30L * 24 * 60 * 60 * 1000
                    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(System.currentTimeMillis() + thirtyDaysMs))
                } else {
                    ""
                },
                clientName = clientName.value.ifBlank { "Client Anonyme" },
                clientEmail = clientEmail.value,
                clientNif = clientNif.value,
                clientPhone = clientPhone.value,
                clientAddress = clientAddress.value,
                senderName = _senderName.value,
                senderNif = _senderNif.value,
                senderAddress = _senderAddress.value,
                senderEmail = _senderEmail.value,
                senderPhone = _senderPhone.value,
                currency = currency.value,
                discountPercent = discountPercent.value,
                items = invoiceItems.value,
                paymentStatus = paymentStatus.value,
                paymentMethod = paymentMethod.value,
                note = note.value,
                isSynced = false, // Sera défini à true après sync réussie
                syncedAt = 0L
            )

            if (invoice.id == 0L) {
                repository.insertInvoice(invoice)
            } else {
                repository.updateInvoice(invoice)
            }
            resetInvoiceForm()
            onSuccess()
        }
    }

    fun deleteInvoice(id: Long) {
        viewModelScope.launch {
            repository.deleteInvoiceById(id)
        }
    }

    fun testSupabaseConnection() {
        viewModelScope.launch {
            _connectionTestResult.value = null
            val success = repository.testSupabaseConnection(_supabaseUrl.value, _supabaseKey.value)
            _connectionTestResult.value = success
        }
    }

    fun syncInvoices() {
        viewModelScope.launch {
            val url = _supabaseUrl.value
            val key = _supabaseKey.value
            if (url.isBlank() || key.isBlank()) {
                _syncState.value = SyncState.Error("Veuillez configurer l'URL et la clé API Supabase dans les paramètres.")
                return@launch
            }

            _syncState.value = SyncState.Syncing
            try {
                val syncedCount = repository.syncUnsyncedInvoices(url, key)
                _syncState.value = SyncState.Success(syncedCount)
            } catch (e: Exception) {
                _syncState.value = SyncState.Error(e.localizedMessage ?: "Erreur de synchronisation inconnue.")
            }
        }
    }

    fun clearSyncState() {
        _syncState.value = SyncState.Idle
    }
}
