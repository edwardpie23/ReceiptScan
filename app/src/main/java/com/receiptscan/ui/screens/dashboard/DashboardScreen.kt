package com.receiptscan.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.receiptscan.data.local.entities.Receipt
import com.receiptscan.domain.model.CategoryStat
import com.receiptscan.domain.model.DashboardStats
import com.receiptscan.ui.components.ReceiptCard
import com.receiptscan.ui.components.StatCard
import com.receiptscan.ui.theme.ChartColor1
import com.receiptscan.ui.theme.ChartColor10
import com.receiptscan.ui.theme.ChartColor2
import com.receiptscan.ui.theme.ChartColor3
import com.receiptscan.ui.theme.ChartColor4
import com.receiptscan.ui.theme.ChartColor5
import com.receiptscan.ui.theme.ChartColor6
import com.receiptscan.ui.theme.ChartColor7
import com.receiptscan.ui.theme.ChartColor8
import com.receiptscan.ui.theme.ChartColor9
import com.receiptscan.util.FormatUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val chartColors = listOf(
    ChartColor1, ChartColor2, ChartColor3, ChartColor4, ChartColor5,
    ChartColor6, ChartColor7, ChartColor8, ChartColor9, ChartColor10
)

private val monthNames = (1..12).map { m ->
    SimpleDateFormat("MMMM", Locale.US)
        .format(Calendar.getInstance().apply { set(Calendar.MONTH, m - 1) }.time)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onNavigateBack: () -> Unit,
    onNavigateToReceipt: (Long) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    // Upload results dialog
    if (uiState.uploadResults.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissUploadResults() },
            title = { Text("QuickBooks Upload Results") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    uiState.uploadResults.forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissUploadResults() }) {
                    Text("Done")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Expense Dashboard", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadDashboard() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    uiState.stats?.let { stats ->
                        DashboardStatsSection(stats = stats)
                    }
                }

                item {
                    uiState.stats?.let { stats ->
                        if (stats.categoryStats.isNotEmpty()) {
                            CategoryBreakdownCard(categoryStats = stats.categoryStats)
                        }
                    }
                }

                item {
                    uiState.stats?.let { stats ->
                        if (stats.topVendors.isNotEmpty()) {
                            TopVendorsCard(vendors = stats.topVendors)
                        }
                    }
                }

                // QuickBooks export card (month-filtered)
                item {
                    QuickBooksExportCard(
                        selectedYear = uiState.selectedYear,
                        selectedMonth = uiState.selectedMonth,
                        qbConnected = uiState.qbConnected,
                        isExporting = uiState.isExporting,
                        isUploading = uiState.isUploading,
                        uploadProgress = uiState.uploadProgress,
                        onMonthSelected = { y, m -> viewModel.setSelectedMonth(y, m) },
                        onExportZip = { viewModel.exportMonthToQuickBooksZip(context) },
                        onUploadToQB = { viewModel.uploadMonthToQuickBooks() },
                        onAuthorizeQB = { viewModel.authorizeQuickBooks(context) }
                    )
                }

                // General export (all receipts)
                item {
                    ExportCard(
                        onExportCsv = { viewModel.exportAllToCsv() },
                        onExportPdf = { viewModel.exportAllToPdf() }
                    )
                }

                if (uiState.recentReceipts.isNotEmpty()) {
                    item {
                        Text(
                            text = "Recent Receipts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(uiState.recentReceipts) { receipt ->
                        ReceiptCard(
                            receipt = receipt,
                            onClick = { onNavigateToReceipt(receipt.id) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

// ── QuickBooks export card ─────────────────────────────────────────────────────

@Composable
fun QuickBooksExportCard(
    selectedYear: Int,
    selectedMonth: Int,
    qbConnected: Boolean,
    isExporting: Boolean,
    isUploading: Boolean,
    uploadProgress: String,
    onMonthSelected: (Int, Int) -> Unit,
    onExportZip: () -> Unit,
    onUploadToQB: () -> Unit,
    onAuthorizeQB: () -> Unit
) {
    var monthMenuExpanded by remember { mutableStateOf(false) }
    var yearMenuExpanded by remember { mutableStateOf(false) }

    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    val years = (currentYear - 3..currentYear).toList().reversed()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Filled.CloudUpload,
                    contentDescription = null,
                    tint = Color(0xFF2CA01C),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "QuickBooks Export",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.weight(1f))
                if (qbConnected) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF2CA01C),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "Connected",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF2CA01C)
                        )
                    }
                }
            }

            // Month/year picker row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Month:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Month dropdown
                Box {
                    OutlinedButton(
                        onClick = { monthMenuExpanded = true },
                        modifier = Modifier.width(140.dp)
                    ) {
                        Text(monthNames[selectedMonth - 1], style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(
                        expanded = monthMenuExpanded,
                        onDismissRequest = { monthMenuExpanded = false }
                    ) {
                        monthNames.forEachIndexed { idx, name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    onMonthSelected(selectedYear, idx + 1)
                                    monthMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Year dropdown
                Box {
                    OutlinedButton(
                        onClick = { yearMenuExpanded = true },
                        modifier = Modifier.width(90.dp)
                    ) {
                        Text("$selectedYear", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(
                        expanded = yearMenuExpanded,
                        onDismissRequest = { yearMenuExpanded = false }
                    ) {
                        years.forEach { year ->
                            DropdownMenuItem(
                                text = { Text("$year") },
                                onClick = {
                                    onMonthSelected(year, selectedMonth)
                                    yearMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Divider()

            // Upload progress
            if (isUploading && uploadProgress.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(uploadProgress, style = MaterialTheme.typography.bodySmall)
                }
            }

            // Action buttons
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // ZIP download (works offline, no QB account needed)
                Button(
                    onClick = onExportZip,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isExporting && !isUploading
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Download QuickBooks ZIP")
                }

                // Direct QB Online upload (requires OAuth)
                if (qbConnected) {
                    Button(
                        onClick = onUploadToQB,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isExporting && !isUploading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2CA01C)
                        )
                    ) {
                        if (isUploading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upload to QuickBooks Online")
                    }
                } else {
                    OutlinedButton(
                        onClick = onAuthorizeQB,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Connect QuickBooks Online")
                    }
                }
            }

            Text(
                text = "ZIP contains IIF (Desktop), CSV, and receipt images. " +
                        "Direct upload sends to QuickBooks Online via API.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ── General export card ────────────────────────────────────────────────────────

@Composable
fun ExportCard(
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Export All Data",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExportCsv,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("CSV")
                }
                Button(
                    onClick = onExportPdf,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Report")
                }
            }
        }
    }
}

// ── Stats, categories, vendors (unchanged) ─────────────────────────────────────

@Composable
fun DashboardStatsSection(stats: DashboardStats) {
    val monthChange = if (stats.totalLastMonth > 0) {
        ((stats.totalThisMonth - stats.totalLastMonth) / stats.totalLastMonth * 100).toInt()
    } else 0

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard(
                title = "This Month",
                value = FormatUtils.formatCurrency(stats.totalThisMonth),
                subtitle = if (monthChange != 0) "${if (monthChange > 0) "+" else ""}$monthChange% vs last month" else "",
                icon = Icons.Outlined.TrendingUp,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Total Receipts",
                value = "${stats.receiptCount}",
                icon = Icons.Outlined.Receipt,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard(
                title = "Last Month",
                value = FormatUtils.formatCurrency(stats.totalLastMonth),
                icon = Icons.Outlined.AccountBalance,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Unmatched",
                value = "${stats.unmatchedCount}",
                subtitle = if (stats.unmatchedCount > 0) "Need attention" else "All matched",
                icon = Icons.Outlined.Warning,
                iconTint = if (stats.unmatchedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun CategoryBreakdownCard(categoryStats: List<CategoryStat>) {
    val total = categoryStats.sumOf { it.total }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Spending by Category",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            categoryStats.take(8).forEachIndexed { index, stat ->
                val fraction = if (total > 0) (stat.total / total).toFloat() else 0f
                val color = chartColors[index % chartColors.size]

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(color)
                            )
                            Text(
                                text = stat.category,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "(${stat.count})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = FormatUtils.formatCurrency(stat.total),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    LinearProgressIndicator(
                        progress = fraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = color,
                        trackColor = color.copy(alpha = 0.15f)
                    )
                }
            }
        }
    }
}

@Composable
fun TopVendorsCard(vendors: List<Pair<String, Double>>) {
    val maxAmount = vendors.maxOfOrNull { it.second } ?: 1.0

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Top Vendors",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            vendors.forEachIndexed { index, (vendor, amount) ->
                val fraction = (amount / maxAmount).toFloat()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${index + 1}. $vendor",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = FormatUtils.formatCurrency(amount),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    LinearProgressIndicator(
                        progress = fraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    )
                }
            }
        }
    }
}
