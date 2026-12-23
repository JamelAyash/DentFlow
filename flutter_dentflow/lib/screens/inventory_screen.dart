import 'package:flutter/material.dart';

import '../core/theme/dentflow_colors.dart';
import '../models/clinic_enums.dart';
import '../models/clinic_models.dart';
import '../state/clinic_controller.dart';
import '../widgets/clinic_components.dart';
import '../widgets/clinic_dialogs.dart';
import '../widgets/dentflow_brand.dart';

class InventoryScreen extends StatefulWidget {
  final ClinicController controller;

  const InventoryScreen({super.key, required this.controller});

  @override
  State<InventoryScreen> createState() => _InventoryScreenState();
}

class _InventoryScreenState extends State<InventoryScreen> {
  String _filter = 'all'; // all | low | category key

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    final s = c.strings;
    final isAr = s.isAr;
    final isDoctor = c.activeRole == UserRole.doctor;
    final lowCount = c.inventory.where((i) => i.lowStock).length;

    final filtered = c.inventory.where((item) {
      if (_filter == 'all') return true;
      if (_filter == 'low') return item.lowStock;
      return item.category == _filter;
    }).toList();

    return Stack(
      children: [
        ListView(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 96),
          children: [
            DentFlowScreenHeader(
              title: s.inventoryTitle,
              subtitle: s.inventoryScopeNote,
              icon: Icons.inventory_2_outlined,
              iconTint: DentFlowColors.amberTertiary,
              iconBackground: DentFlowColors.kpiPeachTint,
            ),
            const SizedBox(height: 12),
            if (lowCount > 0)
              Container(
                margin: const EdgeInsets.only(bottom: 12),
                padding: const EdgeInsets.all(12),
                decoration: BoxDecoration(
                  color: DentFlowColors.amberContainer,
                  borderRadius: BorderRadius.circular(16),
                  border: Border.all(
                    color: DentFlowColors.amberTertiary.withOpacity(0.35),
                  ),
                ),
                child: Row(
                  children: [
                    const Icon(
                      Icons.warning_amber_rounded,
                      color: DentFlowColors.amberTertiary,
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: Text(
                        isAr
                            ? 'يوجد $lowCount صنف وصل إلى حد إعادة الطلب'
                            : '$lowCount item(s) at or below low-stock threshold',
                        style: const TextStyle(
                          color: DentFlowColors.onAmberContainer,
                          fontSize: 13,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            SingleChildScrollView(
              scrollDirection: Axis.horizontal,
              child: Row(
                children: [
                  DentFlowFilterChip(
                    label: '${s.allLabel} (${c.inventory.length})',
                    selected: _filter == 'all',
                    onTap: () => setState(() => _filter = 'all'),
                  ),
                  const SizedBox(width: 6),
                  DentFlowFilterChip(
                    label: '${isAr ? 'منخفض' : 'Low Stock'} ($lowCount)',
                    selected: _filter == 'low',
                    onTap: () => setState(() => _filter = 'low'),
                  ),
                  for (final cat in InventoryCategory.values) ...[
                    const SizedBox(width: 6),
                    DentFlowFilterChip(
                      label: cat.label(isAr),
                      selected: _filter == cat.key,
                      onTap: () => setState(() => _filter = cat.key),
                    ),
                  ],
                ],
              ),
            ),
            const SizedBox(height: 12),
            if (filtered.isEmpty)
              ClinicEmptyState(
                icon: Icons.inventory_2_outlined,
                title: s.noInventoryTitle,
                subtitle: isDoctor ? s.noInventoryDoctorSub : s.noInventoryReceptionSub,
                actionLabel: isDoctor ? s.addInventoryItem : null,
                onAction: isDoctor
                    ? () => showDialog<void>(
                          context: context,
                          builder: (_) => InventoryFormDialog(
                            strings: s,
                            onSubmit: c.saveInventoryItem,
                          ),
                        )
                    : null,
              )
            else
              for (final item in filtered)
                _InventoryCard(
                  item: item,
                  isAr: isAr,
                  isDoctor: isDoctor,
                  alertThresholdLabel: s.alertThresholdLabel,
                  onAdjust: (delta) => c.adjustInventoryStock(item, delta),
                  onPurchase: () => showDialog<void>(
                    context: context,
                    builder: (_) => PurchaseFormDialog(
                      item: item,
                      strings: s,
                      onSubmit: c.savePurchase,
                    ),
                  ),
                  onEdit: () => showDialog<void>(
                    context: context,
                    builder: (_) => InventoryFormDialog(
                      existing: item,
                      strings: s,
                      onSubmit: c.saveInventoryItem,
                    ),
                  ),
                  onDelete: () => c.deleteInventoryItem(item),
                ),
          ],
        ),
        if (isDoctor)
          PositionedDirectional(
            end: 16,
            bottom: 16,
            child: FloatingActionButton.extended(
              onPressed: () => showDialog<void>(
                context: context,
                builder: (_) => InventoryFormDialog(
                  strings: s,
                  onSubmit: c.saveInventoryItem,
                ),
              ),
              icon: const Icon(Icons.add),
              label: Text(s.addInventoryItem),
            ),
          ),
      ],
    );
  }
}

class _InventoryCard extends StatelessWidget {
  final InventoryItem item;
  final bool isAr;
  final bool isDoctor;
  final String alertThresholdLabel;
  final ValueChanged<int> onAdjust;
  final VoidCallback onPurchase;
  final VoidCallback onEdit;
  final VoidCallback onDelete;

  const _InventoryCard({
    required this.item,
    required this.isAr,
    required this.isDoctor,
    required this.alertThresholdLabel,
    required this.onAdjust,
    required this.onPurchase,
    required this.onEdit,
    required this.onDelete,
  });

  @override
  Widget build(BuildContext context) {
    final low = item.lowStock;
    return Card(
      color: DentFlowColors.pureSurface,
      elevation: 0,
      margin: const EdgeInsets.only(bottom: 10),
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(18),
        side: BorderSide(
          color: low
              ? DentFlowColors.amberTertiary.withOpacity(0.55)
              : DentFlowColors.subtleOutline,
          width: low ? 1.3 : 1.0,
        ),
      ),
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        item.name,
                        style: const TextStyle(
                          color: DentFlowColors.navy,
                          fontWeight: FontWeight.bold,
                          fontSize: 15,
                        ),
                      ),
                      Text(
                        '${InventoryCategory.fromKey(item.category).label(isAr)} • $alertThresholdLabel: ${item.minThreshold}',
                        style: const TextStyle(
                          color: DentFlowColors.textGray,
                          fontSize: 11,
                        ),
                      ),
                    ],
                  ),
                ),
                if (low)
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 8,
                      vertical: 3,
                    ),
                    decoration: BoxDecoration(
                      color: DentFlowColors.amberContainer,
                      borderRadius: BorderRadius.circular(8),
                    ),
                    child: Text(
                      isAr ? 'مخزون منخفض' : 'Low',
                      style: const TextStyle(
                        color: DentFlowColors.onAmberContainer,
                        fontSize: 10,
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                  ),
              ],
            ),
            const SizedBox(height: 10),
            Row(
              children: [
                IconButton.outlined(
                  onPressed: item.quantity > 0 ? () => onAdjust(-1) : null,
                  icon: const Icon(Icons.remove, size: 18),
                ),
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 10),
                  child: Text(
                    '${item.quantity} ${item.unit}',
                    style: const TextStyle(
                      color: DentFlowColors.navy,
                      fontWeight: FontWeight.bold,
                      fontSize: 15,
                    ),
                  ),
                ),
                IconButton.outlined(
                  onPressed: () => onAdjust(1),
                  icon: const Icon(Icons.add, size: 18),
                ),
                const Spacer(),
                if (isDoctor) ...[
                  TextButton.icon(
                    onPressed: onPurchase,
                    icon: const Icon(Icons.shopping_cart_outlined, size: 17),
                    label: Text(
                      isAr ? 'شراء' : 'Buy',
                      style: const TextStyle(fontSize: 12),
                    ),
                  ),
                  IconButton(
                    onPressed: onEdit,
                    icon: const Icon(Icons.edit_outlined, size: 19),
                  ),
                  IconButton(
                    onPressed: onDelete,
                    icon: const Icon(
                      Icons.delete_outline,
                      size: 19,
                      color: DentFlowColors.alertRed,
                    ),
                  ),
                ],
              ],
            ),
          ],
        ),
      ),
    );
  }
}
