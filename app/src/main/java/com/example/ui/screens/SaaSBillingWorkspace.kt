package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.InvoiceEntity
import com.example.data.model.InvoiceItem
import com.example.ui.viewmodel.InvoiceViewModel
import com.example.ui.viewmodel.SyncState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaaSBillingWorkspace(
    viewModel: InvoiceViewModel,
    modifier: Modifier = Modifier
) {
    // Collect states
    val invoices by viewModel.filteredInvoices.collectAsStateWithLifecycle()
    val filterType by viewModel.filterType.collectAsStateWithLifecycle()
    val filterStatus by viewModel.filterStatus.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    val supabaseUrl by viewModel.supabaseUrl.collectAsStateWithLifecycle()
    val supabaseKey by viewModel.supabaseKey.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val connectionTestResult by viewModel.connectionTestResult.collectAsStateWithLifecycle()

    // Senders info (Company profile)
    val senderName by viewModel.senderName.collectAsStateWithLifecycle()
    val senderNif by viewModel.senderNif.collectAsStateWithLifecycle()
    val senderAddress by viewModel.senderAddress.collectAsStateWithLifecycle()
    val senderEmail by viewModel.senderEmail.collectAsStateWithLifecycle()
    val senderPhone by viewModel.senderPhone.collectAsStateWithLifecycle()

    // Workspace Navigation State
    var activeTab by remember { mutableStateOf("DASHBOARD") } // "DASHBOARD", "EDITOR", "PREVIEW", "SETTINGS"
    var selectedInvoiceForPreview by remember { mutableStateOf<InvoiceEntity?>(null) }

    // Dialog flags
    var showAddItemDialog by remember { mutableStateOf(false) }
    var showSenderProfileDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Column {
                            Text(
                                text = "NormaFacture SaaS",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Factures Normalisées & Quittances",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.syncInvoices()
                        },
                        modifier = Modifier.testTag("action_sync")
                    ) {
                        val isSyncing = syncState is SyncState.Syncing
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = "Synchroniser avec Supabase",
                            tint = if (isSyncing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = if (isSyncing) Modifier.size(28.dp) else Modifier.size(24.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = activeTab == "DASHBOARD",
                    onClick = { activeTab = "DASHBOARD" },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                    label = { Text("Tableau") },
                    modifier = Modifier.testTag("nav_dashboard")
                )
                NavigationBarItem(
                    selected = activeTab == "EDITOR",
                    onClick = { 
                        viewModel.resetInvoiceForm()
                        activeTab = "EDITOR" 
                    },
                    icon = { Icon(Icons.Default.AddCircle, contentDescription = "Créer") },
                    label = { Text("Nouveau") },
                    modifier = Modifier.testTag("nav_create")
                )
                NavigationBarItem(
                    selected = activeTab == "SETTINGS",
                    onClick = { activeTab = "SETTINGS" },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Paramètres") },
                    label = { Text("SaaS Sync") },
                    modifier = Modifier.testTag("nav_settings")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (activeTab) {
                "DASHBOARD" -> {
                    DashboardScreen(
                        invoices = invoices,
                        filterType = filterType,
                        filterStatus = filterStatus,
                        searchQuery = searchQuery,
                        syncState = syncState,
                        onFilterTypeChange = { viewModel.setFilterType(it) },
                        onFilterStatusChange = { viewModel.setFilterStatus(it) },
                        onSearchChange = { viewModel.setSearchQuery(it) },
                        onInvoiceClick = { invoice ->
                            selectedInvoiceForPreview = invoice
                            activeTab = "PREVIEW"
                        },
                        onEditInvoice = { invoice ->
                            viewModel.loadInvoiceForEditing(invoice)
                            activeTab = "EDITOR"
                        },
                        onDeleteInvoice = { id -> viewModel.deleteInvoice(id) },
                        onClearSyncState = { viewModel.clearSyncState() },
                        onCreateClick = {
                            viewModel.resetInvoiceForm()
                            activeTab = "EDITOR"
                        }
                    )
                }
                "EDITOR" -> {
                    InvoiceEditorScreen(
                        viewModel = viewModel,
                        onSaveSuccess = {
                            activeTab = "DASHBOARD"
                        },
                        onShowAddItemDialog = { showAddItemDialog = true },
                        onShowSenderDialog = { showSenderProfileDialog = true }
                    )
                }
                "PREVIEW" -> {
                    selectedInvoiceForPreview?.let { invoice ->
                        // Re-fetch standard live calculations if selected invoice changed
                        InvoicePreviewScreen(
                            invoice = invoice,
                            onBack = { activeTab = "DASHBOARD" }
                        )
                    } ?: run {
                        activeTab = "DASHBOARD"
                    }
                }
                "SETTINGS" -> {
                    SettingsAndSyncScreen(
                        supabaseUrl = supabaseUrl,
                        supabaseKey = supabaseKey,
                        connectionTestResult = connectionTestResult,
                        syncState = syncState,
                        senderName = senderName,
                        senderNif = senderNif,
                        senderAddress = senderAddress,
                        senderEmail = senderEmail,
                        senderPhone = senderPhone,
                        onConfigChange = { url, key -> viewModel.updateSupabaseConfig(url, key) },
                        onTestConnection = { viewModel.testSupabaseConnection() },
                        onManualSync = { viewModel.syncInvoices() },
                        onShowSenderDialog = { showSenderProfileDialog = true }
                    )
                }
            }

            // Global Dialog for Adding Line Items
            if (showAddItemDialog) {
                AddItemDialog(
                    onDismiss = { showAddItemDialog = false },
                    onItemAdded = { item ->
                        viewModel.addInvoiceItem(item)
                        showAddItemDialog = false
                    }
                )
            }

            // Global Dialog for Company Profile
            if (showSenderProfileDialog) {
                SenderProfileDialog(
                    initialName = senderName,
                    initialNif = senderNif,
                    initialAddress = senderAddress,
                    initialEmail = senderEmail,
                    initialPhone = senderPhone,
                    onDismiss = { showSenderProfileDialog = false },
                    onSave = { name, nif, address, email, phone ->
                        viewModel.updateSenderProfile(name, nif, address, email, phone)
                        showSenderProfileDialog = false
                    }
                )
            }
        }
    }
}

// ==========================================
// SCREEN 1: DASHBOARD & LISTING
// ==========================================
@Composable
fun DashboardScreen(
    invoices: List<InvoiceEntity>,
    filterType: String,
    filterStatus: String,
    searchQuery: String,
    syncState: SyncState,
    onFilterTypeChange: (String) -> Unit,
    onFilterStatusChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onInvoiceClick: (InvoiceEntity) -> Unit,
    onEditInvoice: (InvoiceEntity) -> Unit,
    onDeleteInvoice: (Long) -> Unit,
    onClearSyncState: () -> Unit,
    onCreateClick: () -> Unit
) {
    // Compute KPI Totals
    val totalHT = invoices.sumOf { it.totalHT }
    val totalTTC = invoices.sumOf { it.finalTotalTTC }
    val totalVat = invoices.sumOf { it.totalVat }
    val docCount = invoices.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero SaaS Banner & KPI Widgets
        item {
            Spacer(modifier = Modifier.height(8.dp))
            SaaSHeroBanner(onCreateClick = onCreateClick)
        }

        item {
            SyncStateNotifier(syncState = syncState, onDismiss = onClearSyncState)
        }

        item {
            KPIDashboardBlock(
                totalHT = totalHT,
                totalTTC = totalTTC,
                totalVat = totalVat,
                docCount = docCount
            )
        }

        // Filters UI
        item {
            FilterWidget(
                filterType = filterType,
                filterStatus = filterStatus,
                searchQuery = searchQuery,
                onFilterTypeChange = onFilterTypeChange,
                onFilterStatusChange = onFilterStatusChange,
                onSearchChange = onSearchChange
            )
        }

        // List Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Documents Récents",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${invoices.size} trouvé(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (invoices.isEmpty()) {
            item {
                EmptyStateWidget()
            }
        } else {
            itemsIndexed(invoices) { _, invoice ->
                InvoiceListItem(
                    invoice = invoice,
                    onClick = { onInvoiceClick(invoice) },
                    onEdit = { onEditInvoice(invoice) },
                    onDelete = { onDeleteInvoice(invoice.id) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun SaaSHeroBanner(onCreateClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Procedural gradient decoration
                    val brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color(0x11000000)),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                    drawRect(brush = brush)
                }
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Espace Client Pro",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.8f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                
                Text(
                    text = "Générez vos factures certifiées",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Conforme aux régulations fiscales internationales et normalisées. Archivage sécurisé sur base Supabase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onCreateClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("hero_create_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nouvelle Facture / Quittance", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SyncStateNotifier(syncState: SyncState, onDismiss: () -> Unit) {
    AnimatedVisibility(
        visible = syncState !is SyncState.Idle,
        enter = fadeIn() + slideInVertically(),
        exit = fadeOut() + slideOutVertically()
    ) {
        val containerColor = when (syncState) {
            is SyncState.Syncing -> MaterialTheme.colorScheme.secondaryContainer
            is SyncState.Success -> Color(0xFFE8F5E9) // soft green
            is SyncState.Error -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surface
        }

        val textColor = when (syncState) {
            is SyncState.Syncing -> MaterialTheme.colorScheme.onSecondaryContainer
            is SyncState.Success -> Color(0xFF1B5E20)
            is SyncState.Error -> MaterialTheme.colorScheme.onErrorContainer
            else -> MaterialTheme.colorScheme.onSurface
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor)
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    when (syncState) {
                        is SyncState.Syncing -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = textColor
                            )
                            Text("Synchronisation en cours avec Supabase...", color = textColor, style = MaterialTheme.typography.bodyMedium)
                        }
                        is SyncState.Success -> {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32))
                            Text("Succès: ${syncState.count} document(s) synchronisé(s) !", color = Color(0xFF2E7D32), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        }
                        is SyncState.Error -> {
                            Icon(Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(syncState.message, color = textColor, style = MaterialTheme.typography.bodyMedium)
                        }
                        else -> {}
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer", tint = textColor)
                }
            }
        }
    }
}

@Composable
fun KPIDashboardBlock(
    totalHT: Double,
    totalTTC: Double,
    totalVat: Double,
    docCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Card(
            modifier = Modifier.weight(1.5f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Chiffre d'Affaires (TTC)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatCurrency(totalTTC, "EUR"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "HT: ${formatCurrency(totalHT, "EUR")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "TVA: ${formatCurrency(totalVat, "EUR")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Documents",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$docCount",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Factures & Reçus",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun FilterWidget(
    filterType: String,
    filterStatus: String,
    searchQuery: String,
    onFilterTypeChange: (String) -> Unit,
    onFilterStatusChange: (String) -> Unit,
    onSearchChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Search textfield
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Rechercher client, N° de facture...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_field"),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            )
        )

        // Type filter rows (Chips)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "Tous", "FACTURE" to "Factures", "QUITTANCE" to "Quittances").forEach { (value, label) ->
                val selected = filterType == value
                FilterChip(
                    selected = selected,
                    onClick = { onFilterTypeChange(value) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        // Status filters (Chips)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "Tous États", "PAID" to "Payé", "UNPAID" to "Impayé", "CANCELED" to "Annulé").forEach { (value, label) ->
                val selected = filterStatus == value
                FilterChip(
                    selected = selected,
                    onClick = { onFilterStatusChange(value) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
            }
        }
    }
}

@Composable
fun InvoiceListItem(
    invoice: InvoiceEntity,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isFacture = invoice.type == "FACTURE"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("invoice_item_${invoice.documentNumber}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val icon = if (isFacture) Icons.Default.Description else Icons.Default.Receipt
                    val iconColor = if (isFacture) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    Box(
                        modifier = Modifier
                            .background(iconColor.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                            .padding(8.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(
                            text = invoice.documentNumber,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isFacture) "Facture Normalisée" else "Quittance de paiement",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Sync status icon
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (invoice.isSynced) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = "Synchronisé sur Supabase",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.CloudQueue,
                            contentDescription = "Local uniquement",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    StatusBadge(status = invoice.paymentStatus)
                }
            }

            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Client : ${invoice.clientName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Émis le : ${invoice.issueDate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatCurrency(invoice.finalTotalTTC, invoice.currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${invoice.items.size} article(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Slide out actions: delete and edit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Modifier",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Supprimer",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun StatusBadge(status: String) {
    val (text, containerColor, textColor) = when (status) {
        "PAID" -> Triple("Payé", Color(0xFFE8F5E9), Color(0xFF2E7D32))
        "UNPAID" -> Triple("Impayé", Color(0xFFFFEBEE), Color(0xFFC62828))
        "CANCELED" -> Triple("Annulé", Color(0xFFECEFF1), Color(0xFF37474F))
        "DRAFT" -> Triple("Brouillon", Color(0xFFFFF8E1), Color(0xFFF57F17))
        else -> Triple(status, Color.Gray.copy(alpha = 0.2f), Color.DarkGray)
    }

    Box(
        modifier = Modifier
            .background(containerColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
fun EmptyStateWidget() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(32.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Inbox,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.outline
            )
            Text(
                text = "Aucun document trouvé",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Générez votre première facture normalisée ou quittance de paiement pour démarrer.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ==========================================
// SCREEN 2: EDITOR (CREATION / MODIFICATION)
// ==========================================
@Composable
fun InvoiceEditorScreen(
    viewModel: InvoiceViewModel,
    onSaveSuccess: () -> Unit,
    onShowAddItemDialog: () -> Unit,
    onShowSenderDialog: () -> Unit
) {
    val docType by viewModel.docType.collectAsStateWithLifecycle()
    val docNumber by viewModel.docNumber.collectAsStateWithLifecycle()
    val clientName by viewModel.clientName.collectAsStateWithLifecycle()
    val clientEmail by viewModel.clientEmail.collectAsStateWithLifecycle()
    val clientNif by viewModel.clientNif.collectAsStateWithLifecycle()
    val clientPhone by viewModel.clientPhone.collectAsStateWithLifecycle()
    val clientAddress by viewModel.clientAddress.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val discountPercent by viewModel.discountPercent.collectAsStateWithLifecycle()
    val invoiceItems by viewModel.invoiceItems.collectAsStateWithLifecycle()
    val paymentStatus by viewModel.paymentStatus.collectAsStateWithLifecycle()
    val paymentMethod by viewModel.paymentMethod.collectAsStateWithLifecycle()
    val note by viewModel.note.collectAsStateWithLifecycle()

    val senderName by viewModel.senderName.collectAsStateWithLifecycle()
    val senderNif by viewModel.senderNif.collectAsStateWithLifecycle()

    val currentId by viewModel.currentInvoiceId.collectAsStateWithLifecycle()

    // Calculated fields
    val subtotalHT = invoiceItems.sumOf { it.totalHT }
    val totalVat = invoiceItems.sumOf { it.totalVat }
    val totalTTCBeforeDiscount = subtotalHT + totalVat
    val discountAmount = totalTTCBeforeDiscount * (discountPercent / 100.0)
    val finalTTC = totalTTCBeforeDiscount - discountAmount

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("invoice_editor"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (currentId == null) "Nouveau Document" else "Modifier le Document",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                // Doc type selectors
                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                        .padding(4.dp)
                ) {
                    listOf("FACTURE" to "Facture", "QUITTANCE" to "Quittance").forEach { (value, label) ->
                        val selected = docType == value
                        Box(
                            modifier = Modifier
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    viewModel.docType.value = value
                                    viewModel.generateNewDocumentNumber()
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Issuer Info (Preview / Quick update)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Émetteur (Votre Profil SaaS)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        TextButton(onClick = onShowSenderDialog) {
                            Text("Modifier le Profil")
                        }
                    }
                    Text("$senderName", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("NIF / IFU : $senderNif", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Primary metadata fields
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Détails du document", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = docNumber,
                        onValueChange = { viewModel.docNumber.value = it },
                        label = { Text("Numéro unique de document") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Currency field
                        OutlinedTextField(
                            value = currency,
                            onValueChange = { viewModel.currency.value = it },
                            label = { Text("Devise (EUR, XOF...)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )

                        // Discount field
                        OutlinedTextField(
                            value = if (discountPercent == 0.0) "" else discountPercent.toString(),
                            onValueChange = { viewModel.discountPercent.value = it.toDoubleOrNull() ?: 0.0 },
                            label = { Text("Remise globale (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            }
        }

        // Buyer / Client fields
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Client (Acheteur)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = clientName,
                        onValueChange = { viewModel.clientName.value = it },
                        label = { Text("Nom de l'entreprise ou Client *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = clientNif,
                        onValueChange = { viewModel.clientNif.value = it },
                        label = { Text("NIF / IFU / SIRET Client") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = clientEmail,
                            onValueChange = { viewModel.clientEmail.value = it },
                            label = { Text("Email") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = clientPhone,
                            onValueChange = { viewModel.clientPhone.value = it },
                            label = { Text("Téléphone") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    OutlinedTextField(
                        value = clientAddress,
                        onValueChange = { viewModel.clientAddress.value = it },
                        label = { Text("Adresse Complète") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Invoice items listing section
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Articles / Services", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = onShowAddItemDialog,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier.testTag("add_item_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ajouter", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (invoiceItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Aucun article ajouté", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        invoiceItems.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.description, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${item.quantity} x ${formatCurrency(item.unitPrice, currency)} | TVA ${item.vatRate}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        formatCurrency(item.totalTTC, currency),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(onClick = { viewModel.removeInvoiceItem(index) }) {
                                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Retirer", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Calculations Overview and Save Actions
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Récapitulatif financier", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Montant total Hors Taxes (HT) :", style = MaterialTheme.typography.bodyMedium)
                        Text(formatCurrency(subtotalHT, currency), fontWeight = FontWeight.Bold)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total TVA collectée :", style = MaterialTheme.typography.bodyMedium)
                        Text(formatCurrency(totalVat, currency), fontWeight = FontWeight.Bold)
                    }

                    if (discountPercent > 0.0) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Remise ($discountPercent%) :", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            Text("- ${formatCurrency(discountAmount, currency)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                    }

                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Montant net à payer (TTC) :", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            formatCurrency(finalTTC, currency),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Document Status & Payment Methods
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Statut de paiement & Mode", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

                    // Payment status selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("UNPAID" to "Impayé", "PAID" to "Payé", "CANCELED" to "Annulé").forEach { (value, label) ->
                            val selected = paymentStatus == value
                            OutlinedButton(
                                onClick = { viewModel.paymentStatus.value = value },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                ),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Payment method selection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("VIREMENT" to "Virement", "CARTE" to "Carte", "ESPECES" to "Espèces", "MOBILE_MONEY" to "Mobile Money").forEach { (value, label) ->
                            val selected = paymentMethod == value
                            OutlinedButton(
                                onClick = { viewModel.paymentMethod.value = value },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
                                ),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall, fontSize = 10.sp)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { viewModel.note.value = it },
                        label = { Text("Conditions de paiement / Notes complémentaires") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Action Buttons: Cancel and Save
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.resetInvoiceForm() ; onSaveSuccess() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Annuler")
                }

                Button(
                    onClick = {
                        viewModel.saveInvoice(onSuccess = onSaveSuccess)
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .testTag("submit_invoice_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Enregistrer le document", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// ==========================================
// SCREEN 3: PDF / A4 STANDARD PREVIEW
// ==========================================
@Composable
fun InvoicePreviewScreen(
    invoice: InvoiceEntity,
    onBack: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Retour")
            }

            Text(
                text = "Aperçu de la Facture",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Copy Invoice details summary
            IconButton(
                onClick = {
                    val summaryText = """
                        --- DOCUMENT FISCAL NORMALISÉ ---
                        Type: ${invoice.type}
                        Numéro: ${invoice.documentNumber}
                        Émis par: ${invoice.senderName} (NIF: ${invoice.senderNif})
                        Client: ${invoice.clientName} (NIF: ${invoice.clientNif})
                        Total TTC: ${formatCurrency(invoice.finalTotalTTC, invoice.currency)}
                        Statut: ${invoice.paymentStatus}
                        Signature Certifiée: sb_${invoice.documentNumber}
                    """.trimIndent()
                    clipboardManager.setText(AnnotatedString(summaryText))
                }
            ) {
                Icon(Icons.Default.Share, contentDescription = "Partager les données")
            }
        }

        // Normalized Paper / Invoice Card Simulation
        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(4.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header standard block
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = invoice.senderName.uppercase(),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Black,
                                color = Color.Black
                            )
                            Text(
                                text = "NIF/IFU : ${invoice.senderNif}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray,
                                fontWeight = FontWeight.Bold
                            )
                            Text(text = invoice.senderAddress, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                            Text(text = "Email : ${invoice.senderEmail}", style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                            Text(text = "Tél : ${invoice.senderPhone}", style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                        }

                        // Status stamp
                        Box(
                            modifier = Modifier
                                .border(
                                    3.dp,
                                    if (invoice.paymentStatus == "PAID") Color(0xFF2E7D32) else Color(0xFFC62828),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (invoice.paymentStatus == "PAID") "PAYÉ" else "IMPAYÉ",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = if (invoice.paymentStatus == "PAID") Color(0xFF2E7D32) else Color(0xFFC62828),
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // Decorative Divider
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(Color.Black)
                    )
                }

                // Document Metadata & Buyer Metadata
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (invoice.type == "FACTURE") "FACTURE NORMALISÉE" else "QUITTANCE DE PAIEMENT",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = Color.Black
                            )
                            Text("Référence : ${invoice.documentNumber}", style = MaterialTheme.typography.bodyMedium, color = Color.Black, fontWeight = FontWeight.Bold)
                            Text("Date d'émission : ${invoice.issueDate}", style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                            if (invoice.type == "FACTURE") {
                                Text("Date d'échéance : ${invoice.dueDate}", style = MaterialTheme.typography.bodySmall, color = Color.DarkGray, fontWeight = FontWeight.Bold)
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("DESTINATAIRE / CLIENT", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.Gray)
                            Text(invoice.clientName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.Black)
                            if (invoice.clientNif.isNotBlank()) {
                                Text("IFU/NIF Client : ${invoice.clientNif}", style = MaterialTheme.typography.bodySmall, color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                            Text(invoice.clientAddress, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray, textAlign = TextAlign.End)
                            Text("Email : ${invoice.clientEmail}", style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                            Text("Tél : ${invoice.clientPhone}", style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                        }
                    }
                }

                // Grid Table headers
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF1F5F9))
                            .padding(8.dp)
                    ) {
                        Text("Description", modifier = Modifier.weight(2f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.Black)
                        Text("Qté", modifier = Modifier.weight(0.5f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.Black, textAlign = TextAlign.End)
                        Text("P.U. HT", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.Black, textAlign = TextAlign.End)
                        Text("TVA", modifier = Modifier.weight(0.6f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.Black, textAlign = TextAlign.End)
                        Text("Total HT", modifier = Modifier.weight(1.2f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.Black, textAlign = TextAlign.End)
                    }
                }

                // Table Rows
                if (invoice.items.isEmpty()) {
                    item {
                        Text(
                            text = "Aucun article dans ce document.",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            textAlign = TextAlign.Center,
                            color = Color.Gray
                        )
                    }
                } else {
                    itemsIndexed(invoice.items) { _, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(item.description, modifier = Modifier.weight(2f), style = MaterialTheme.typography.bodySmall, color = Color.Black)
                            Text("${item.quantity}", modifier = Modifier.weight(0.5f), style = MaterialTheme.typography.bodySmall, color = Color.Black, textAlign = TextAlign.End)
                            Text(formatCurrency(item.unitPrice, invoice.currency), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Color.Black, textAlign = TextAlign.End)
                            Text("${item.vatRate}%", modifier = Modifier.weight(0.6f), style = MaterialTheme.typography.bodySmall, color = Color.Black, textAlign = TextAlign.End)
                            Text(formatCurrency(item.totalHT, invoice.currency), modifier = Modifier.weight(1.2f), style = MaterialTheme.typography.bodySmall, color = Color.Black, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                        }
                    }
                }

                // Thin separator
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.LightGray)
                    )
                }

                // Totals summary blocks & Certified QR-code side-by-side
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Dynamic Fiscal QR-Code procedural drawing (Mandatory standard for "Facture Normalisée")
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FiscalQRCodeCanvas(
                                docNumber = invoice.documentNumber,
                                senderName = invoice.senderName,
                                clientName = invoice.clientName,
                                totalTTC = invoice.finalTotalTTC
                            )
                            Text(
                                text = "Signature Fiscal Certifiée",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 8.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "System ID: sb_${invoice.documentNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 7.sp,
                                color = Color.LightGray,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        // Financial totals block
                        Column(
                            modifier = Modifier.width(220.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total HT :", style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                                Text(formatCurrency(invoice.totalHT, invoice.currency), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total TVA :", style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                                Text(formatCurrency(invoice.totalVat, invoice.currency), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                            if (invoice.discountPercent > 0.0) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Remise (${invoice.discountPercent}%) :", style = MaterialTheme.typography.bodySmall, color = Color.Red)
                                    Text("- ${formatCurrency(invoice.discountAmount, invoice.currency)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.Red)
                                }
                            }
                            Divider(color = Color.LightGray)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total TTC :", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Black, color = Color.Black)
                                Text(formatCurrency(invoice.finalTotalTTC, invoice.currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Color.Black)
                            }
                        }
                    }
                }

                // Terms and Conditions footer
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF8FAFC), RoundedCornerShape(4.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Mentions Légales & Conditions de Règlement",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Text(
                            text = invoice.note.ifBlank { "Le règlement s'effectue à réception de la facture par virement ou mobile money sans escompte. Conforme aux standards d'identification fiscale en vigueur." },
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 9.sp,
                            color = Color.DarkGray
                        )
                    }
                }
            }
        }
    }
}

/**
 * Rendu graphique dynamique d'un QR code de certification fiscale.
 * Dessine un code matriciel pixelisé unique sur un composant Canvas de 80dp.
 */
@Composable
fun FiscalQRCodeCanvas(
    docNumber: String,
    senderName: String,
    clientName: String,
    totalTTC: Double
) {
    Canvas(
        modifier = Modifier
            .size(80.dp)
            .background(Color.White)
            .border(1.dp, Color.LightGray, RoundedCornerShape(4.dp))
            .padding(4.dp)
    ) {
        val sizePx = size.width
        val blocks = 8
        val blockSize = sizePx / blocks

        // Générer un hash simple basé sur les données de la facture pour dessiner un pattern unique mais déterministe
        val dataString = "$docNumber|$senderName|$clientName|$totalTTC"
        val hash = dataString.hashCode()

        // Dessiner le QR Code certifié
        for (row in 0 until blocks) {
            for (col in 0 until blocks) {
                // Créer des coins d'ancrage fixes comme sur un vrai QR Code
                val isAnchor = (row < 2 && col < 2) || (row < 2 && col >= blocks - 2) || (row >= blocks - 2 && col < 2)
                
                if (isAnchor) {
                    // Dessiner l'ancrage externe
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(col * blockSize, row * blockSize),
                        size = Size(blockSize, blockSize)
                    )
                } else {
                    // Pattern pseudo-aléatoire mais stable basé sur le hash
                    val bitIndex = (row * blocks + col) % 32
                    val isBlack = ((hash ushr bitIndex) and 1) == 1
                    if (isBlack) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(col * blockSize, row * blockSize),
                            size = Size(blockSize, blockSize)
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN 4: SETTINGS & SUPABASE INTEGRATOR
// ==========================================
@Composable
fun SettingsAndSyncScreen(
    supabaseUrl: String,
    supabaseKey: String,
    connectionTestResult: Boolean?,
    syncState: SyncState,
    senderName: String,
    senderNif: String,
    senderAddress: String,
    senderEmail: String,
    senderPhone: String,
    onConfigChange: (String, String) -> Unit,
    onTestConnection: () -> Unit,
    onManualSync: () -> Unit,
    onShowSenderDialog: () -> Unit
) {
    var urlInput by remember { mutableStateOf(supabaseUrl) }
    var keyInput by remember { mutableStateOf(supabaseKey) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("settings_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Intégration SaaS & Paramètres",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // Issuer profile card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Business, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Identité de votre Entreprise", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onShowSenderDialog) {
                            Icon(Icons.Default.Edit, contentDescription = "Modifier")
                        }
                    }

                    Text(
                        text = "Ces informations figureront automatiquement sur toutes vos factures normalisées et quittances comme l'émetteur légal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Divider()

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Dénomination Sociale: $senderName", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text("NIF / IFU / SIRET: $senderNif", style = MaterialTheme.typography.bodyMedium)
                        Text("Adresse: $senderAddress", style = MaterialTheme.typography.bodySmall)
                        Text("Contact: $senderEmail | $senderPhone", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Supabase Settings Block
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Synchronisation Supabase", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        text = "Liez l'application à votre instance Supabase pour stocker et consolider de manière centralisée toutes les factures normalisées générées.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = {
                            urlInput = it
                            onConfigChange(it, keyInput)
                        },
                        label = { Text("Supabase Project URL") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("supabase_url_input"),
                        singleLine = true,
                        placeholder = { Text("https://xxxx.supabase.co") }
                    )

                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = {
                            keyInput = it
                            onConfigChange(urlInput, it)
                        },
                        label = { Text("Supabase API Anon Key") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("supabase_key_input"),
                        singleLine = true,
                        placeholder = { Text("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...") }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onTestConnection,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_conn_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Tester connexion")
                        }

                        Button(
                            onClick = onManualSync,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_sync_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Sinc. Maintenant", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Connection feedback result UI
                    if (connectionTestResult != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (connectionTestResult) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.errorContainer,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (connectionTestResult) "Connexion à Supabase établie avec succès ! ✅" else "Échec de connexion : Vérifiez vos identifiants ❌",
                                color = if (connectionTestResult) Color(0xFF1B5E20) else MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // SQL table setup guide helper (User guidance)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Configuration de votre base Supabase", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Pour activer la synchronisation, ouvrez l'éditeur SQL de votre console Supabase et exécutez ce script pour créer la table correspondante :",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val sqlScript = """
                        CREATE TABLE public.invoices (
                            id bigint GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
                            document_number text UNIQUE NOT NULL,
                            type text NOT NULL,
                            issue_date date NOT NULL,
                            due_date date,
                            client_name text NOT NULL,
                            client_email text,
                            client_nif text,
                            client_phone text,
                            client_address text,
                            sender_name text NOT NULL,
                            sender_nif text,
                            sender_address text,
                            sender_email text,
                            sender_phone text,
                            currency text DEFAULT 'EUR'::text,
                            discount_percent double precision DEFAULT 0,
                            total_ht double precision NOT NULL,
                            total_vat double precision NOT NULL,
                            final_total_ttc double precision NOT NULL,
                            items_json text NOT NULL,
                            payment_status text DEFAULT 'UNPAID'::text,
                            payment_method text DEFAULT 'VIREMENT'::text,
                            note text,
                            local_id bigint,
                            created_at timestamp with time zone DEFAULT now()
                        );
                    """.trimIndent()

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = sqlScript,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// ==========================================
// COMPONENT: ADD ITEM DIALOG
// ==========================================
@Composable
fun AddItemDialog(
    onDismiss: () -> Unit,
    onItemAdded: (InvoiceItem) -> Unit
) {
    var description by remember { mutableStateOf("") }
    var quantityInput by remember { mutableStateOf("") }
    var priceInput by remember { mutableStateOf("") }
    var taxRateInput by remember { mutableStateOf("18") } // standard default WAEMU tax (18%) or standard international

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Ajouter un article / service",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description du service / produit") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = quantityInput,
                        onValueChange = { quantityInput = it },
                        label = { Text("Quantité") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = it },
                        label = { Text("P.U. Hors Taxe") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.5f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = taxRateInput,
                    onValueChange = { taxRateInput = it },
                    label = { Text("Taux TVA (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Annuler")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val q = quantityInput.toDoubleOrNull() ?: 1.0
                            val p = priceInput.toDoubleOrNull() ?: 0.0
                            val t = taxRateInput.toDoubleOrNull() ?: 18.0
                            if (description.isNotBlank()) {
                                onItemAdded(InvoiceItem(description, q, p, t))
                            }
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Ajouter", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==========================================
// COMPONENT: SENDER PROFILE DIALOG
// ==========================================
@Composable
fun SenderProfileDialog(
    initialName: String,
    initialNif: String,
    initialAddress: String,
    initialEmail: String,
    initialPhone: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var nif by remember { mutableStateOf(initialNif) }
    var address by remember { mutableStateOf(initialAddress) }
    var email by remember { mutableStateOf(initialEmail) }
    var phone by remember { mutableStateOf(initialPhone) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Profil Émetteur (Votre Entreprise)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Dénomination Sociale") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = nif,
                    onValueChange = { nif = it },
                    label = { Text("Numéro NIF / IFU / SIRET") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Adresse d'exploitation") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Téléphone") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Fermer")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onSave(name, nif, address, email, phone)
                            }
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Enregistrer", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==========================================
// UTILITY FUNCTIONS
// ==========================================
fun formatCurrency(amount: Double, currencyCode: String): String {
    val symbol = when (currencyCode.uppercase()) {
        "EUR" -> "€"
        "USD" -> "$"
        "CAD" -> "CA$"
        "XOF" -> "F CFA"
        else -> currencyCode.uppercase()
    }
    return if (currencyCode.uppercase() == "XOF") {
        String.format(Locale.FRANCE, "%,.0f %s", amount, symbol)
    } else {
        String.format(Locale.FRANCE, "%,.2f %s", amount, symbol)
    }
}
