package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InventoryCategory
import com.example.data.model.InventoryItem
import com.example.data.model.PaymentMethod
import com.example.data.model.PurchaseRecord
import com.example.data.model.UserRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.ClinicEmptyState
import com.example.ui.components.DentFlowScreenHeader
import com.example.ui.components.PendingSyncChip
import com.example.ui.components.dentFlowFilterChipBorder
import com.example.ui.components.dentFlowFilterChipColors
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.DentFlowAqua
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowNavy
import com.example.ui.theme.DentFlowWaveMist
import com.example.ui.theme.KpiAquaTint
import com.example.ui.theme.KpiBlueTint
import com.example.ui.theme.KpiPeachTint
import com.example.ui.theme.SubtleOutline
import com.example.util.SypFormatter

@Composable
fun InventoryScreen(
    items: List<InventoryItem>,
    purchases: List<PurchaseRecord>,
    activeRole: UserRole,
    onAdjustStock: (InventoryItem, Long) -> Unit,
    onEditItem: (InventoryItem) -> Unit,
    onDeleteItem: (InventoryItem) -> Unit,
    onAddItemClick: () -> Unit,
    onRecordPurchaseClick: () -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Stock, 1 = Purchases
    var selectedCategory by remember { mutableStateOf<InventoryCategory?>(null) }
    val lowStockCount = remember(items) { items.count { it.lowStock } }
    val filtered = remember(items, selectedCategory) {
        if (selectedCategory == null) items
        else items.filter { it.category == selectedCategory?.key }
    }

    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        DentFlowScreenHeader(
            title = s.inventoryTitle,
            subtitle = s.inventoryScopeNote,
            icon = Icons.Outlined.Inventory2,
            iconTint = AmberTertiary,
            iconBackground = KpiPeachTint,
            trailingContent = {
                Surface(
                    color = if (lowStockCount > 0) KpiPeachTint else KpiAquaTint,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, (if (lowStockCount > 0) AmberTertiary else DentFlowAqua).copy(alpha = 0.25f))
                ) {
                    Text(
                        text = if (lowStockCount > 0) "$lowStockCount !" else items.size.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (lowStockCount > 0) AmberTertiary else DentFlowNavy,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        )

        if (lowStockCount > 0) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = KpiPeachTint,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AmberTertiary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(AmberTertiary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = AmberTertiary, modifier = Modifier.size(19.dp))
                    }
                    Text(
                        if (isAr) "يوجد $lowStockCount أصناف دون حد التنبيه الأدنى" else "$lowStockCount items below minimum threshold",
                        style = MaterialTheme.typography.bodySmall,
                        color = DentFlowNavy,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    0 to (if (isAr) "المواد (${items.size})" else "Stock (${items.size})"),
                    1 to (if (isAr) "المشتريات (${purchases.size})" else "Purchases (${purchases.size})")
                ).forEach { (idx, label) ->
                    val isSelected = selectedSection == idx
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedSection = idx },
                        colors = dentFlowFilterChipColors(),
                        border = dentFlowFilterChipBorder(selected = isSelected),
                        shape = RoundedCornerShape(12.dp),
                        label = { Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) }
                    )
                }
            }
            if (selectedSection == 1 && activeRole == UserRole.DOCTOR && items.isNotEmpty()) {
                Button(
                    onClick = onRecordPurchaseClick,
                    colors = ButtonDefaults.buttonColors(containerColor = DentFlowBlue),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("record_purchase_button")
                ) {
                    Icon(Icons.Outlined.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "شراء" else "Buy", maxLines = 1, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (selectedSection == 1) {
            Spacer(modifier = Modifier.height(10.dp))
            if (purchases.isEmpty()) {
                ClinicEmptyState(
                    icon = Icons.Outlined.ShoppingCart,
                    title = if (isAr) "لا توجد مشتريات مسجلة" else "No purchases logged",
                    subtitle = if (isAr) "تزيد عمليات الشراء رصيد المخزون تلقائياً" else "Purchases automatically replenish stock",
                    actionLabel = if (activeRole == UserRole.DOCTOR && items.isNotEmpty()) (if (isAr) "تسجيل عملية شراء" else "Record Purchase") else null,
                    onAction = if (activeRole == UserRole.DOCTOR && items.isNotEmpty()) onRecordPurchaseClick else null
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
                    items(purchases, key = { it.id }) { p ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, SubtleOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(KpiAquaTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.ShoppingCart, contentDescription = null, tint = CashEmerald, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(p.itemName, style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Surface(color = KpiAquaTint, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                "+${p.quantity}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = CashEmerald,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        "${SypFormatter.format(p.totalCostSyp, isAr)} • ${PaymentMethod.fromKey(p.method).label(isAr)} • ${p.purchaseDate}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (p.supplier.isNotBlank()) {
                                        Text("${if (isAr) "المورّد" else "Supplier"}: ${p.supplier}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (p.pendingSync) PendingSyncChip()
                                }
                            }
                        }
                    }
                }
            }
            return@Column
        }

        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                val isSelected = selectedCategory == null
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCategory = null },
                    colors = dentFlowFilterChipColors(),
                    border = dentFlowFilterChipBorder(selected = isSelected),
                    shape = RoundedCornerShape(12.dp),
                    label = {
                        Text(
                            if (isAr) "الكل (${items.size})" else "All (${items.size})",
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
            items(InventoryCategory.entries) { cat ->
                val isSelected = selectedCategory == cat
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCategory = cat },
                    colors = dentFlowFilterChipColors(),
                    border = dentFlowFilterChipBorder(selected = isSelected),
                    shape = RoundedCornerShape(12.dp),
                    label = { Text(cat.label(isAr), fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        if (filtered.isEmpty()) {
            ClinicEmptyState(
                icon = Icons.Outlined.Inventory2,
                title = s.noInventoryTitle,
                subtitle = if (activeRole == UserRole.DOCTOR) s.noInventoryDoctorSub else s.noInventoryReceptionSub,
                actionLabel = if (activeRole == UserRole.DOCTOR) s.addInventoryItem else null,
                onAction = if (activeRole == UserRole.DOCTOR) onAddItemClick else null
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    val maxGauge = (item.minThreshold * 4L).coerceAtLeast(10L)
                    val progress = (item.quantity.toFloat() / maxGauge.toFloat()).coerceIn(0f, 1f)
                    val barColor = if (item.lowStock) AlertRed else DentFlowAqua

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, if (item.lowStock) AlertRed.copy(alpha = 0.28f) else SubtleOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (item.lowStock) KpiPeachTint else KpiBlueTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (item.lowStock) Icons.Outlined.WarningAmber else Icons.Outlined.Inventory2,
                                        contentDescription = null,
                                        tint = if (item.lowStock) AmberTertiary else DentFlowBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${InventoryCategory.fromKey(item.category).label(isAr)} • ${s.alertThresholdLabel}: ${item.minThreshold} ${item.unit}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (item.supplier.isNotBlank()) {
                                        Text("${s.supplierLabel}: ${item.supplier}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (activeRole == UserRole.DOCTOR) {
                                    Row {
                                        IconButton(onClick = { onEditItem(item) }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = s.editInventoryItem, tint = DentFlowBlue, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { onDeleteItem(item) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = s.deleteInventoryItem, tint = AlertRed, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { progress },
                                color = barColor,
                                trackColor = DentFlowWaveMist,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (item.lowStock) AlertRedContainer else KpiBlueTint)
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "${item.quantity} ${item.unit}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (item.lowStock) AlertRed else DentFlowBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Accessible 48dp touch target steppers
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(
                                        onClick = { onAdjustStock(item, -1L) },
                                        modifier = Modifier.testTag("stock_dec_${item.id}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.Remove, contentDescription = s.decreaseQty, tint = DentFlowNavy, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(
                                        onClick = { onAdjustStock(item, 1L) },
                                        modifier = Modifier.testTag("stock_inc_${item.id}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(KpiBlueTint),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = s.increaseQty, tint = DentFlowBlue, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
