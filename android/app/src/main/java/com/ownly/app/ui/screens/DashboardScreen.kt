package com.ownly.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ownly.app.data.remote.dto.DashboardDto
import com.ownly.app.ui.components.*
import com.ownly.app.ui.theme.*
import com.ownly.app.ui.utils.Formatters

@Composable
fun DashboardScreen(
    dashboard: DashboardDto?,
    currency: String,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onNavigateAssets: () -> Unit,
    onOpenAsset: (String) -> Unit,
    onNavigateAddAsset: () -> Unit,
    onNavigatePersonalVault: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Portfolio Overview", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Live totals computed from your cloud records",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                }
            }
        }

        if (isLoading && dashboard == null) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AntiqueGold)
                }
            }
            return@LazyColumn
        }

        if (dashboard == null || (dashboard.totalAssets == 0L && dashboard.totalPersonalDocuments == 0L && dashboard.totalAssetDocuments == 0L)) {
            item {
                OwnlyEmptyState(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = "Welcome to your private OWNLY vault",
                    description = "Register your first asset or upload an identity document to start tracking valuations, warranties, insurance, and reminders.",
                    actionLabel = "Register First Asset",
                    onAction = onNavigateAddAsset
                )
            }
            item {
                OutlinedButton(onClick = onNavigatePersonalVault, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Badge, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Open Personal Document Vault")
                }
            }
            return@LazyColumn
        }

        // Hero Net Worth Summary Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = RoyalNavy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Estimated Current Asset Value", style = MaterialTheme.typography.labelLarge, color = AntiqueGold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        Formatters.currency(dashboard.totalCurrentValue, currency),
                        style = MaterialTheme.typography.displaySmall,
                        color = Ivory,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Purchase Basis", style = MaterialTheme.typography.labelSmall, color = Slate)
                            Text(
                                Formatters.currency(dashboard.totalPurchaseValue, currency),
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val delta = dashboard.totalCurrentValue - dashboard.totalPurchaseValue
                            Text("Net Value Delta", style = MaterialTheme.typography.labelSmall, color = Slate)
                            Text(
                                (if (delta >= 0) "+" else "") + Formatters.currency(delta, currency),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (delta >= 0) MutedEmerald else AntiqueGold
                            )
                        }
                    }
                }
            }
        }

        // KPI Grid Rows (All required counts)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile(
                    title = "Registered Assets",
                    value = dashboard.totalAssets.toString(),
                    icon = Icons.Outlined.Inventory2,
                    accentColor = RoyalNavy,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    title = "Asset Docs",
                    value = dashboard.totalAssetDocuments.toString(),
                    icon = Icons.Outlined.Description,
                    accentColor = DeepBlue,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    title = "Personal Vault",
                    value = dashboard.totalPersonalDocuments.toString(),
                    icon = Icons.Outlined.Badge,
                    accentColor = AntiqueGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile(
                    title = "Active Warranties",
                    value = dashboard.activeWarranties.toString(),
                    subtitle = "${dashboard.expiringWarranties} expiring soon",
                    icon = Icons.Outlined.Verified,
                    accentColor = MutedEmerald,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    title = "Active Insurance",
                    value = dashboard.activeInsurancePolicies.toString(),
                    subtitle = "${dashboard.upcomingDocumentExpirationsCount} doc expiries",
                    icon = Icons.Outlined.Security,
                    accentColor = AntiqueGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile(
                    title = "Upcoming Service",
                    value = dashboard.upcomingMaintenanceCount.toString(),
                    subtitle = "Scheduled checks",
                    icon = Icons.Outlined.Build,
                    accentColor = DeepBlue,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    title = "Maintenance Spend",
                    value = Formatters.currency(dashboard.totalMaintenanceExpenditure, currency),
                    subtitle = "Total recorded",
                    icon = Icons.Outlined.Payments,
                    accentColor = MutedEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Charts
        if (dashboard.categoryDistribution.isNotEmpty()) {
            item {
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader("Asset Distribution", "Current estimated value by category")
                    Spacer(Modifier.height(14.dp))
                    CategoryDonutChart(dashboard.categoryDistribution, currency)
                }
            }
            item {
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader("Purchase vs Current Valuation", "Category comparison")
                    Spacer(Modifier.height(14.dp))
                    PurchaseVsCurrentBarChart(dashboard.categoryDistribution, currency)
                }
            }
        }

        if (dashboard.maintenanceExpenditureSeries.isNotEmpty()) {
            item {
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader("Maintenance Expenditure", "Monthly service outlay")
                    Spacer(Modifier.height(12.dp))
                    MaintenanceSpendChart(dashboard.maintenanceExpenditureSeries, currency)
                }
            }
        }

        if (dashboard.acquisitionHistory.isNotEmpty()) {
            item {
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader("Acquisition History", "Assets registered by period")
                    Spacer(Modifier.height(10.dp))
                    dashboard.acquisitionHistory.takeLast(6).forEach { pt ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${pt.period} (${pt.count} asset${if (pt.count == 1L) "" else "s"})")
                            Text(Formatters.currency(pt.totalPurchaseValue, currency), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Upcoming Expirations
        if (dashboard.upcomingExpirations.isNotEmpty()) {
            item { SectionHeader("Upcoming Expirations", "Warranties, policies & documents") }
            items(dashboard.upcomingExpirations.take(6)) { item ->
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.SemiBold)
                            Text("${Formatters.formatEnum(item.type)} · ${item.expiryDate}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            label = if (item.daysRemaining <= 0) "Due Today" else "${item.daysRemaining}d left",
                            color = if (item.daysRemaining <= 14) CrimsonAlert else AmberWarning
                        )
                    }
                }
            }
        }

        // Upcoming Maintenance
        if (dashboard.upcomingMaintenance.isNotEmpty()) {
            item { SectionHeader("Upcoming Maintenance", "Scheduled service dates") }
            items(dashboard.upcomingMaintenance.take(5)) { m ->
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${m.assetName} · ${m.serviceType}", fontWeight = FontWeight.SemiBold)
                            Text("Due ${m.nextMaintenanceDate}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Outlined.BuildCircle, contentDescription = null, tint = AntiqueGold)
                    }
                }
            }
        }

        // Recent Assets & Recent Documents
        if (dashboard.recentAssets.isNotEmpty()) {
            item {
                SectionHeader("Recent Asset Additions", action = {
                    TextButton(onClick = onNavigateAssets) { Text("View All") }
                })
            }
            items(dashboard.recentAssets.take(4)) { asset ->
                OwnlySurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenAsset(asset.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(asset.name, fontWeight = FontWeight.SemiBold)
                            Text(Formatters.formatEnum(asset.category), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(Formatters.currency(asset.currentEstimatedValue, currency), fontWeight = FontWeight.Bold, color = MutedEmerald)
                    }
                }
            }
        }

        if (dashboard.recentDocuments.isNotEmpty()) {
            item { SectionHeader("Recent Document Uploads") }
            items(dashboard.recentDocuments.take(4)) { doc ->
                OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(doc.title, fontWeight = FontWeight.SemiBold)
                            Text("${doc.originalFilename} · ${Formatters.formatFileSize(doc.fileSize)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill("AES-256", MutedEmerald)
                    }
                }
            }
        }
    }
}
