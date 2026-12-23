import 'dart:math' as math;

import 'clinic_enums.dart';

int _asInt(Object? value, [int fallback = 0]) {
  if (value is int) return value;
  if (value is num) return value.toInt();
  if (value is String) return int.tryParse(value) ?? fallback;
  return fallback;
}

bool _asBool(Object? value, [bool fallback = false]) {
  if (value is bool) return value;
  if (value is String) return value.toLowerCase() == 'true';
  return fallback;
}

String _asString(Object? value, [String fallback = '']) {
  if (value == null) return fallback;
  return value.toString();
}

List<String> _asStringList(Object? value) {
  if (value is List) {
    return value.map((e) => e.toString()).where((s) => s.isNotEmpty).toList();
  }
  return const [];
}

class Clinic {
  final String id;
  final String ownerId;
  final String name;
  final String city;
  final String phone;
  final String currency;
  final List<String> memberUids;

  const Clinic({
    required this.id,
    required this.ownerId,
    this.name = 'عيادة DentFlow لطب الأسنان',
    this.city = 'دمشق',
    this.phone = '',
    this.currency = 'SYP',
    this.memberUids = const [],
  });

  factory Clinic.fromMap(String id, Map<String, dynamic> map) {
    return Clinic(
      id: id,
      ownerId: _asString(map['ownerId'], id),
      name: _asString(map['name'], 'عيادة DentFlow لطب الأسنان'),
      city: _asString(map['city'], 'دمشق'),
      phone: _asString(map['phone']),
      currency: _asString(map['currency'], 'SYP'),
      memberUids: _asStringList(map['memberUids']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'ownerId': ownerId,
        'name': name,
        'city': city,
        'phone': phone,
        'currency': currency,
        'memberUids': memberUids,
      };
}

class Patient {
  final String id;
  final String clinicId;
  final String ownerId;
  final List<String> memberUids;
  final String fileNumber;
  final bool archived;
  final String fullName;
  final String phone;
  final int age;
  final String gender;
  final String allergies;
  final String medicalNotes;
  final int totalChargedSyp;
  final int totalPaidSyp;
  final bool pendingSync;

  const Patient({
    required this.id,
    required this.clinicId,
    required this.ownerId,
    this.memberUids = const [],
    this.fileNumber = '',
    this.archived = false,
    required this.fullName,
    required this.phone,
    this.age = 0,
    this.gender = 'female',
    this.allergies = '',
    this.medicalNotes = '',
    this.totalChargedSyp = 0,
    this.totalPaidSyp = 0,
    this.pendingSync = false,
  });

  int get balanceSyp => math.max(0, totalChargedSyp - totalPaidSyp);

  Patient copyWith({
    String? fileNumber,
    bool? archived,
    String? fullName,
    String? phone,
    int? age,
    String? gender,
    String? allergies,
    String? medicalNotes,
    int? totalChargedSyp,
    int? totalPaidSyp,
    bool? pendingSync,
  }) {
    return Patient(
      id: id,
      clinicId: clinicId,
      ownerId: ownerId,
      memberUids: memberUids,
      fileNumber: fileNumber ?? this.fileNumber,
      archived: archived ?? this.archived,
      fullName: fullName ?? this.fullName,
      phone: phone ?? this.phone,
      age: age ?? this.age,
      gender: gender ?? this.gender,
      allergies: allergies ?? this.allergies,
      medicalNotes: medicalNotes ?? this.medicalNotes,
      totalChargedSyp: totalChargedSyp ?? this.totalChargedSyp,
      totalPaidSyp: totalPaidSyp ?? this.totalPaidSyp,
      pendingSync: pendingSync ?? this.pendingSync,
    );
  }

  factory Patient.fromMap(String id, Map<String, dynamic> map) {
    return Patient(
      id: id,
      clinicId: _asString(map['clinicId']),
      ownerId: _asString(map['ownerId']),
      memberUids: _asStringList(map['memberUids']),
      fileNumber: _asString(map['fileNumber']),
      archived: _asBool(map['archived']),
      fullName: _asString(map['fullName']),
      phone: _asString(map['phone']),
      age: _asInt(map['age']),
      gender: _asString(map['gender'], Gender.female.key),
      allergies: _asString(map['allergies']),
      medicalNotes: _asString(map['medicalNotes']),
      totalChargedSyp: _asInt(map['totalChargedSyp']),
      totalPaidSyp: _asInt(map['totalPaidSyp']),
      pendingSync: _asBool(map['pendingSync']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'ownerId': ownerId,
        'memberUids': memberUids,
        'fileNumber': fileNumber,
        'archived': archived,
        'fullName': fullName,
        'phone': phone,
        'age': age,
        'gender': gender,
        'allergies': allergies,
        'medicalNotes': medicalNotes,
        'totalChargedSyp': totalChargedSyp,
        'totalPaidSyp': totalPaidSyp,
        'pendingSync': pendingSync,
      };
}

class Appointment {
  final String id;
  final String clinicId;
  final String ownerId;
  final List<String> memberUids;
  final String patientId;
  final String patientName;
  final String appointmentDate;
  final String timeSlot;
  final String procedureType;
  final String status;
  final String notes;
  final bool pendingSync;

  const Appointment({
    required this.id,
    required this.clinicId,
    required this.ownerId,
    this.memberUids = const [],
    required this.patientId,
    required this.patientName,
    required this.appointmentDate,
    required this.timeSlot,
    required this.procedureType,
    this.status = 'scheduled',
    this.notes = '',
    this.pendingSync = false,
  });

  Appointment copyWith({
    String? appointmentDate,
    String? timeSlot,
    String? procedureType,
    String? status,
    String? notes,
    bool? pendingSync,
  }) {
    return Appointment(
      id: id,
      clinicId: clinicId,
      ownerId: ownerId,
      memberUids: memberUids,
      patientId: patientId,
      patientName: patientName,
      appointmentDate: appointmentDate ?? this.appointmentDate,
      timeSlot: timeSlot ?? this.timeSlot,
      procedureType: procedureType ?? this.procedureType,
      status: status ?? this.status,
      notes: notes ?? this.notes,
      pendingSync: pendingSync ?? this.pendingSync,
    );
  }

  factory Appointment.fromMap(String id, Map<String, dynamic> map) {
    return Appointment(
      id: id,
      clinicId: _asString(map['clinicId']),
      ownerId: _asString(map['ownerId']),
      memberUids: _asStringList(map['memberUids']),
      patientId: _asString(map['patientId']),
      patientName: _asString(map['patientName']),
      appointmentDate: _asString(map['appointmentDate']),
      timeSlot: _asString(map['timeSlot']),
      procedureType: _asString(map['procedureType']),
      status: _asString(map['status'], AppointmentStatus.scheduled.key),
      notes: _asString(map['notes']),
      pendingSync: _asBool(map['pendingSync']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'ownerId': ownerId,
        'memberUids': memberUids,
        'patientId': patientId,
        'patientName': patientName,
        'appointmentDate': appointmentDate,
        'timeSlot': timeSlot,
        'procedureType': procedureType,
        'status': status,
        'notes': notes,
        'pendingSync': pendingSync,
      };
}

class DiagnosisRecord {
  final String id;
  final String clinicId;
  final String ownerId;
  final List<String> memberUids;
  final String patientId;
  final String toothNumber;
  final String findings;
  final String notes;
  final String doctorUid;
  final String recordedDate;
  final bool pendingSync;

  const DiagnosisRecord({
    required this.id,
    required this.clinicId,
    required this.ownerId,
    this.memberUids = const [],
    required this.patientId,
    required this.toothNumber,
    required this.findings,
    this.notes = '',
    required this.doctorUid,
    required this.recordedDate,
    this.pendingSync = false,
  });

  factory DiagnosisRecord.fromMap(String id, Map<String, dynamic> map) {
    return DiagnosisRecord(
      id: id,
      clinicId: _asString(map['clinicId']),
      ownerId: _asString(map['ownerId']),
      memberUids: _asStringList(map['memberUids']),
      patientId: _asString(map['patientId']),
      toothNumber: _asString(map['toothNumber']),
      findings: _asString(map['findings']),
      notes: _asString(map['notes']),
      doctorUid: _asString(map['doctorUid']),
      recordedDate: _asString(map['recordedDate']),
      pendingSync: _asBool(map['pendingSync']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'ownerId': ownerId,
        'memberUids': memberUids,
        'patientId': patientId,
        'toothNumber': toothNumber,
        'findings': findings,
        'notes': notes,
        'doctorUid': doctorUid,
        'recordedDate': recordedDate,
        'pendingSync': pendingSync,
      };
}

class TreatmentPlanItem {
  final String id;
  final String toothNumber;
  final String procedureName;
  final int estimatedCostSyp;
  final String status;

  const TreatmentPlanItem({
    required this.id,
    required this.toothNumber,
    required this.procedureName,
    this.estimatedCostSyp = 0,
    this.status = 'required',
  });

  TreatmentPlanItem copyWith({String? status}) {
    return TreatmentPlanItem(
      id: id,
      toothNumber: toothNumber,
      procedureName: procedureName,
      estimatedCostSyp: estimatedCostSyp,
      status: status ?? this.status,
    );
  }

  factory TreatmentPlanItem.fromMap(Map<String, dynamic> map) {
    return TreatmentPlanItem(
      id: _asString(map['id']),
      toothNumber: _asString(map['toothNumber']),
      procedureName: _asString(map['procedureName']),
      estimatedCostSyp: _asInt(map['estimatedCostSyp']),
      status: _asString(map['status'], PlanItemStatus.required.key),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'toothNumber': toothNumber,
        'procedureName': procedureName,
        'estimatedCostSyp': estimatedCostSyp,
        'status': status,
      };
}

class TreatmentPlan {
  final String id;
  final String clinicId;
  final String ownerId;
  final List<String> memberUids;
  final String patientId;
  final String title;
  final String status;
  final List<TreatmentPlanItem> items;
  final String doctorUid;
  final bool pendingSync;

  const TreatmentPlan({
    required this.id,
    required this.clinicId,
    required this.ownerId,
    this.memberUids = const [],
    required this.patientId,
    required this.title,
    this.status = 'active',
    this.items = const [],
    required this.doctorUid,
    this.pendingSync = false,
  });

  int get estimatedTotalSyp => items
      .where((e) => e.status != PlanItemStatus.cancelled.key)
      .fold(0, (sum, e) => sum + e.estimatedCostSyp);

  factory TreatmentPlan.fromMap(String id, Map<String, dynamic> map) {
    final rawItems = map['items'];
    final parsedItems = <TreatmentPlanItem>[];
    if (rawItems is List) {
      for (final item in rawItems) {
        if (item is Map) {
          parsedItems.add(
            TreatmentPlanItem.fromMap(Map<String, dynamic>.from(item)),
          );
        }
      }
    }
    return TreatmentPlan(
      id: id,
      clinicId: _asString(map['clinicId']),
      ownerId: _asString(map['ownerId']),
      memberUids: _asStringList(map['memberUids']),
      patientId: _asString(map['patientId']),
      title: _asString(map['title']),
      status: _asString(map['status'], 'active'),
      items: parsedItems,
      doctorUid: _asString(map['doctorUid']),
      pendingSync: _asBool(map['pendingSync']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'ownerId': ownerId,
        'memberUids': memberUids,
        'patientId': patientId,
        'title': title,
        'status': status,
        'items': items.map((e) => e.toMap()).toList(),
        'doctorUid': doctorUid,
        'pendingSync': pendingSync,
      };
}

class Treatment {
  final String id;
  final String clinicId;
  final String ownerId;
  final List<String> memberUids;
  final String patientId;
  final String patientName;
  final String toothNumber;
  final String diagnosis;
  final String procedure;
  final String notes;
  final int costSyp;
  final String consumedSummary;
  final String doctorUid;
  final bool pendingSync;

  const Treatment({
    required this.id,
    required this.clinicId,
    required this.ownerId,
    this.memberUids = const [],
    required this.patientId,
    required this.patientName,
    required this.toothNumber,
    required this.diagnosis,
    required this.procedure,
    this.notes = '',
    this.costSyp = 0,
    this.consumedSummary = '',
    required this.doctorUid,
    this.pendingSync = false,
  });

  factory Treatment.fromMap(String id, Map<String, dynamic> map) {
    return Treatment(
      id: id,
      clinicId: _asString(map['clinicId']),
      ownerId: _asString(map['ownerId']),
      memberUids: _asStringList(map['memberUids']),
      patientId: _asString(map['patientId']),
      patientName: _asString(map['patientName']),
      toothNumber: _asString(map['toothNumber']),
      diagnosis: _asString(map['diagnosis']),
      procedure: _asString(map['procedure']),
      notes: _asString(map['notes']),
      costSyp: _asInt(map['costSyp']),
      consumedSummary: _asString(map['consumedSummary']),
      doctorUid: _asString(map['doctorUid']),
      pendingSync: _asBool(map['pendingSync']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'ownerId': ownerId,
        'memberUids': memberUids,
        'patientId': patientId,
        'patientName': patientName,
        'toothNumber': toothNumber,
        'diagnosis': diagnosis,
        'procedure': procedure,
        'notes': notes,
        'costSyp': costSyp,
        'consumedSummary': consumedSummary,
        'doctorUid': doctorUid,
        'pendingSync': pendingSync,
      };
}

class Payment {
  final String id;
  final String clinicId;
  final String ownerId;
  final List<String> memberUids;
  final String patientId;
  final String patientName;
  final int amountSyp;
  final String method;
  final String referenceCode;
  final String notes;
  final String recordedByUid;
  final String recordedDate;
  final bool pendingSync;

  const Payment({
    required this.id,
    required this.clinicId,
    required this.ownerId,
    this.memberUids = const [],
    required this.patientId,
    required this.patientName,
    required this.amountSyp,
    this.method = 'cash',
    this.referenceCode = '',
    this.notes = '',
    required this.recordedByUid,
    required this.recordedDate,
    this.pendingSync = false,
  });

  factory Payment.fromMap(String id, Map<String, dynamic> map) {
    return Payment(
      id: id,
      clinicId: _asString(map['clinicId']),
      ownerId: _asString(map['ownerId']),
      memberUids: _asStringList(map['memberUids']),
      patientId: _asString(map['patientId']),
      patientName: _asString(map['patientName']),
      amountSyp: _asInt(map['amountSyp']),
      method: _asString(map['method'], PaymentMethod.cash.key),
      referenceCode: _asString(map['referenceCode']),
      notes: _asString(map['notes']),
      recordedByUid: _asString(map['recordedByUid']),
      recordedDate: _asString(map['recordedDate']),
      pendingSync: _asBool(map['pendingSync']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'ownerId': ownerId,
        'memberUids': memberUids,
        'patientId': patientId,
        'patientName': patientName,
        'amountSyp': amountSyp,
        'method': method,
        'referenceCode': referenceCode,
        'notes': notes,
        'recordedByUid': recordedByUid,
        'recordedDate': recordedDate,
        'pendingSync': pendingSync,
      };
}

class ClinicExpense {
  final String id;
  final String clinicId;
  final String ownerId;
  final List<String> memberUids;
  final String title;
  final String category;
  final int amountSyp;
  final String paymentStatus;
  final String method;
  final String expenseDate;
  final String notes;
  final String recordedByUid;
  final bool pendingSync;

  const ClinicExpense({
    required this.id,
    required this.clinicId,
    required this.ownerId,
    this.memberUids = const [],
    required this.title,
    this.category = 'supplies',
    required this.amountSyp,
    this.paymentStatus = 'paid',
    this.method = 'cash',
    required this.expenseDate,
    this.notes = '',
    required this.recordedByUid,
    this.pendingSync = false,
  });

  factory ClinicExpense.fromMap(String id, Map<String, dynamic> map) {
    return ClinicExpense(
      id: id,
      clinicId: _asString(map['clinicId']),
      ownerId: _asString(map['ownerId']),
      memberUids: _asStringList(map['memberUids']),
      title: _asString(map['title']),
      category: _asString(map['category'], ExpenseCategory.supplies.key),
      amountSyp: _asInt(map['amountSyp']),
      paymentStatus: _asString(map['paymentStatus'], 'paid'),
      method: _asString(map['method'], PaymentMethod.cash.key),
      expenseDate: _asString(map['expenseDate']),
      notes: _asString(map['notes']),
      recordedByUid: _asString(map['recordedByUid']),
      pendingSync: _asBool(map['pendingSync']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'ownerId': ownerId,
        'memberUids': memberUids,
        'title': title,
        'category': category,
        'amountSyp': amountSyp,
        'paymentStatus': paymentStatus,
        'method': method,
        'expenseDate': expenseDate,
        'notes': notes,
        'recordedByUid': recordedByUid,
        'pendingSync': pendingSync,
      };
}

class ClinicInvoice {
  final String id;
  final String clinicId;
  final String ownerId;
  final List<String> memberUids;
  final String invoiceNumber;
  final String patientId;
  final String patientName;
  final String description;
  final int totalSyp;
  final int paidSyp;
  final String status;
  final String invoiceDate;
  final String notes;
  final String recordedByUid;
  final bool pendingSync;

  const ClinicInvoice({
    required this.id,
    required this.clinicId,
    required this.ownerId,
    this.memberUids = const [],
    required this.invoiceNumber,
    required this.patientId,
    required this.patientName,
    required this.description,
    required this.totalSyp,
    this.paidSyp = 0,
    this.status = 'unpaid',
    required this.invoiceDate,
    this.notes = '',
    required this.recordedByUid,
    this.pendingSync = false,
  });

  int get remainingSyp => math.max(0, totalSyp - paidSyp);

  factory ClinicInvoice.fromMap(String id, Map<String, dynamic> map) {
    return ClinicInvoice(
      id: id,
      clinicId: _asString(map['clinicId']),
      ownerId: _asString(map['ownerId']),
      memberUids: _asStringList(map['memberUids']),
      invoiceNumber: _asString(map['invoiceNumber']),
      patientId: _asString(map['patientId']),
      patientName: _asString(map['patientName']),
      description: _asString(map['description']),
      totalSyp: _asInt(map['totalSyp']),
      paidSyp: _asInt(map['paidSyp']),
      status: _asString(map['status'], InvoiceStatus.unpaid.key),
      invoiceDate: _asString(map['invoiceDate']),
      notes: _asString(map['notes']),
      recordedByUid: _asString(map['recordedByUid']),
      pendingSync: _asBool(map['pendingSync']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'ownerId': ownerId,
        'memberUids': memberUids,
        'invoiceNumber': invoiceNumber,
        'patientId': patientId,
        'patientName': patientName,
        'description': description,
        'totalSyp': totalSyp,
        'paidSyp': paidSyp,
        'status': status,
        'invoiceDate': invoiceDate,
        'notes': notes,
        'recordedByUid': recordedByUid,
        'pendingSync': pendingSync,
      };
}

class InventoryItem {
  final String id;
  final String clinicId;
  final String ownerId;
  final List<String> memberUids;
  final String name;
  final String category;
  final int quantity;
  final String unit;
  final int minThreshold;
  final String supplier;
  final bool pendingSync;

  const InventoryItem({
    required this.id,
    required this.clinicId,
    required this.ownerId,
    this.memberUids = const [],
    required this.name,
    this.category = 'consumables',
    this.quantity = 0,
    this.unit = 'قطعة',
    this.minThreshold = 5,
    this.supplier = '',
    this.pendingSync = false,
  });

  bool get lowStock => quantity <= minThreshold;

  InventoryItem copyWith({int? quantity, bool? pendingSync}) {
    return InventoryItem(
      id: id,
      clinicId: clinicId,
      ownerId: ownerId,
      memberUids: memberUids,
      name: name,
      category: category,
      quantity: quantity ?? this.quantity,
      unit: unit,
      minThreshold: minThreshold,
      supplier: supplier,
      pendingSync: pendingSync ?? this.pendingSync,
    );
  }

  factory InventoryItem.fromMap(String id, Map<String, dynamic> map) {
    return InventoryItem(
      id: id,
      clinicId: _asString(map['clinicId']),
      ownerId: _asString(map['ownerId']),
      memberUids: _asStringList(map['memberUids']),
      name: _asString(map['name']),
      category: _asString(map['category'], InventoryCategory.consumables.key),
      quantity: _asInt(map['quantity']),
      unit: _asString(map['unit'], 'قطعة'),
      minThreshold: _asInt(map['minThreshold'], 5),
      supplier: _asString(map['supplier']),
      pendingSync: _asBool(map['pendingSync']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'ownerId': ownerId,
        'memberUids': memberUids,
        'name': name,
        'category': category,
        'quantity': quantity,
        'unit': unit,
        'minThreshold': minThreshold,
        'supplier': supplier,
        'pendingSync': pendingSync,
      };
}

class PurchaseRecord {
  final String id;
  final String clinicId;
  final String ownerId;
  final List<String> memberUids;
  final String inventoryItemId;
  final String itemName;
  final int quantity;
  final int unitCostSyp;
  final int totalCostSyp;
  final String supplier;
  final String method;
  final String purchaseDate;
  final String notes;
  final String recordedByUid;
  final bool pendingSync;

  const PurchaseRecord({
    required this.id,
    required this.clinicId,
    required this.ownerId,
    this.memberUids = const [],
    required this.inventoryItemId,
    required this.itemName,
    required this.quantity,
    required this.unitCostSyp,
    required this.totalCostSyp,
    this.supplier = '',
    this.method = 'cash',
    required this.purchaseDate,
    this.notes = '',
    required this.recordedByUid,
    this.pendingSync = false,
  });

  factory PurchaseRecord.fromMap(String id, Map<String, dynamic> map) {
    return PurchaseRecord(
      id: id,
      clinicId: _asString(map['clinicId']),
      ownerId: _asString(map['ownerId']),
      memberUids: _asStringList(map['memberUids']),
      inventoryItemId: _asString(map['inventoryItemId']),
      itemName: _asString(map['itemName']),
      quantity: _asInt(map['quantity']),
      unitCostSyp: _asInt(map['unitCostSyp']),
      totalCostSyp: _asInt(map['totalCostSyp']),
      supplier: _asString(map['supplier']),
      method: _asString(map['method'], PaymentMethod.cash.key),
      purchaseDate: _asString(map['purchaseDate']),
      notes: _asString(map['notes']),
      recordedByUid: _asString(map['recordedByUid']),
      pendingSync: _asBool(map['pendingSync']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'ownerId': ownerId,
        'memberUids': memberUids,
        'inventoryItemId': inventoryItemId,
        'itemName': itemName,
        'quantity': quantity,
        'unitCostSyp': unitCostSyp,
        'totalCostSyp': totalCostSyp,
        'supplier': supplier,
        'method': method,
        'purchaseDate': purchaseDate,
        'notes': notes,
        'recordedByUid': recordedByUid,
        'pendingSync': pendingSync,
      };
}

class MedicalAttachment {
  final String id;
  final String clinicId;
  final String ownerId;
  final List<String> memberUids;
  final String patientId;
  final String category;
  final String title;
  final String fileName;
  final String mimeType;
  final String linkedTo;
  final String localUri;
  final String addedByName;
  final String addedDate;

  const MedicalAttachment({
    required this.id,
    required this.clinicId,
    required this.ownerId,
    this.memberUids = const [],
    required this.patientId,
    this.category = 'document',
    required this.title,
    required this.fileName,
    this.mimeType = '',
    this.linkedTo = '',
    this.localUri = '',
    required this.addedByName,
    required this.addedDate,
  });

  factory MedicalAttachment.fromMap(String id, Map<String, dynamic> map) {
    return MedicalAttachment(
      id: id,
      clinicId: _asString(map['clinicId']),
      ownerId: _asString(map['ownerId']),
      memberUids: _asStringList(map['memberUids']),
      patientId: _asString(map['patientId']),
      category: _asString(map['category'], AttachmentCategory.document.key),
      title: _asString(map['title']),
      fileName: _asString(map['fileName']),
      mimeType: _asString(map['mimeType']),
      linkedTo: _asString(map['linkedTo']),
      localUri: _asString(map['localUri']),
      addedByName: _asString(map['addedByName']),
      addedDate: _asString(map['addedDate']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'ownerId': ownerId,
        'memberUids': memberUids,
        'patientId': patientId,
        'category': category,
        'title': title,
        'fileName': fileName,
        'mimeType': mimeType,
        'linkedTo': linkedTo,
        'localUri': localUri,
        'addedByName': addedByName,
        'addedDate': addedDate,
      };
}

class PatientAuditLog {
  final String id;
  final String clinicId;
  final String ownerId;
  final List<String> memberUids;
  final String patientId;
  final String action;
  final String actorName;
  final String actorUid;
  final String details;
  final int timestampMillis;

  const PatientAuditLog({
    required this.id,
    required this.clinicId,
    required this.ownerId,
    this.memberUids = const [],
    required this.patientId,
    required this.action,
    required this.actorName,
    required this.actorUid,
    required this.details,
    required this.timestampMillis,
  });

  factory PatientAuditLog.fromMap(String id, Map<String, dynamic> map) {
    return PatientAuditLog(
      id: id,
      clinicId: _asString(map['clinicId']),
      ownerId: _asString(map['ownerId']),
      memberUids: _asStringList(map['memberUids']),
      patientId: _asString(map['patientId']),
      action: _asString(map['action']),
      actorName: _asString(map['actorName']),
      actorUid: _asString(map['actorUid']),
      details: _asString(map['details']),
      timestampMillis: _asInt(map['timestampMillis']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'ownerId': ownerId,
        'memberUids': memberUids,
        'patientId': patientId,
        'action': action,
        'actorName': actorName,
        'actorUid': actorUid,
        'details': details,
        'timestampMillis': timestampMillis,
      };
}

class ActivityLog {
  final String id;
  final String clinicId;
  final String ownerId;
  final List<String> memberUids;
  final String section;
  final String action;
  final String actorName;
  final String actorUid;
  final String details;
  final String recordedDate;
  final int timestampMillis;
  final bool pendingSync;

  const ActivityLog({
    required this.id,
    required this.clinicId,
    required this.ownerId,
    this.memberUids = const [],
    required this.section,
    required this.action,
    required this.actorName,
    required this.actorUid,
    required this.details,
    required this.recordedDate,
    required this.timestampMillis,
    this.pendingSync = false,
  });

  factory ActivityLog.fromMap(String id, Map<String, dynamic> map) {
    return ActivityLog(
      id: id,
      clinicId: _asString(map['clinicId']),
      ownerId: _asString(map['ownerId']),
      memberUids: _asStringList(map['memberUids']),
      section: _asString(map['section'], ActivitySection.settings.key),
      action: _asString(map['action']),
      actorName: _asString(map['actorName']),
      actorUid: _asString(map['actorUid']),
      details: _asString(map['details']),
      recordedDate: _asString(map['recordedDate']),
      timestampMillis: _asInt(map['timestampMillis']),
      pendingSync: _asBool(map['pendingSync']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'ownerId': ownerId,
        'memberUids': memberUids,
        'section': section,
        'action': action,
        'actorName': actorName,
        'actorUid': actorUid,
        'details': details,
        'recordedDate': recordedDate,
        'timestampMillis': timestampMillis,
        'pendingSync': pendingSync,
      };
}

class ConsumedMaterialRequest {
  final InventoryItem item;
  final int quantity;

  const ConsumedMaterialRequest({
    required this.item,
    required this.quantity,
  });
}

class PendingSyncOperation {
  final String id;
  final String clinicId;
  final String collection;
  final String docId;
  final String operation; // CREATE | UPDATE | DELETE
  final String labelAr;
  final Map<String, dynamic> payload;
  final int createdAtMillis;

  const PendingSyncOperation({
    required this.id,
    required this.clinicId,
    required this.collection,
    required this.docId,
    required this.operation,
    required this.labelAr,
    required this.payload,
    required this.createdAtMillis,
  });

  factory PendingSyncOperation.fromMap(Map<String, dynamic> map) {
    return PendingSyncOperation(
      id: _asString(map['id']),
      clinicId: _asString(map['clinicId']),
      collection: _asString(map['collection']),
      docId: _asString(map['docId']),
      operation: _asString(map['operation']),
      labelAr: _asString(map['labelAr']),
      payload: map['payload'] is Map
          ? Map<String, dynamic>.from(map['payload'] as Map)
          : <String, dynamic>{},
      createdAtMillis: _asInt(map['createdAtMillis']),
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'clinicId': clinicId,
        'collection': collection,
        'docId': docId,
        'operation': operation,
        'labelAr': labelAr,
        'payload': payload,
        'createdAtMillis': createdAtMillis,
      };
}

class SyncStatusState {
  final bool isOnline;
  final bool isManualOfflineMode;
  final bool isSyncing;
  final int pendingCount;
  final String? lastSyncMessage;
  final int lastOnlineMillis;
  final int lastSyncMillis;
  final int offlineStartedMillis;
  final int offlineDurationMinutes;

  const SyncStatusState({
    this.isOnline = true,
    this.isManualOfflineMode = false,
    this.isSyncing = false,
    this.pendingCount = 0,
    this.lastSyncMessage,
    this.lastOnlineMillis = 0,
    this.lastSyncMillis = 0,
    this.offlineStartedMillis = 0,
    this.offlineDurationMinutes = 0,
  });

  bool get canSyncCloud => isOnline && !isManualOfflineMode;
  bool get isThirtyMinOutageAlert =>
      !canSyncCloud && offlineDurationMinutes >= 30;
}

class PinConfigState {
  final bool isDoctorPinSet;
  final bool isReceptionPinSet;
  final bool lockOnLaunch;

  const PinConfigState({
    this.isDoctorPinSet = false,
    this.isReceptionPinSet = false,
    this.lockOnLaunch = true,
  });
}
