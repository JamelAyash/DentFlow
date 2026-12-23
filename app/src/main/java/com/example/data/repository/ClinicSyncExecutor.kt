package com.example.data.repository

import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.firestore.isTransientNetworkError
import com.example.data.local.ClinicLocalDao
import com.example.data.local.PendingSyncEntity
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class ClinicSyncExecutor(
    private val db: FirebaseFirestore,
    private val localDao: ClinicLocalDao
) {
    data class SyncSummary(
        val syncedCount: Int,
        val failedCount: Int,
        val lastErrorMessage: String?
    )

    suspend fun drainQueue(clinicId: String): SyncSummary {
        val pending = localDao.getPendingQueueSnapshot(clinicId)
        var synced = 0
        var failed = 0
        var lastError: String? = null

        for (item in pending) {
            val path = "clinics/${item.clinicId}/${item.collectionName}/${item.documentId}"
            val docRef = db.collection("clinics")
                .document(item.clinicId)
                .collection(item.collectionName)
                .document(item.documentId)

            val includeUpdatedAt = item.collectionName != "patient_audit_logs" && item.collectionName != "activity_logs"

            try {
                when (item.operation) {
                    "CREATE" -> {
                        val map = jsonToFirestoreMap(item.payloadJson, isCreate = true, includeUpdatedAt = includeUpdatedAt)
                        docRef.set(map).await()
                    }
                    "UPDATE" -> {
                        val map = jsonToFirestoreMap(item.payloadJson, isCreate = false, includeUpdatedAt = includeUpdatedAt)
                        docRef.update(map).await()
                    }
                    "DELETE" -> {
                        docRef.delete().await()
                    }
                }
                localDao.removeSyncItem(item.queueId)
                markEntitySynced(item.collectionName, item.documentId)
                synced++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val op = when (item.operation) {
                    "CREATE" -> OperationType.CREATE
                    "UPDATE" -> OperationType.UPDATE
                    "DELETE" -> OperationType.DELETE
                    else -> OperationType.WRITE
                }
                handleFirestoreError(e, op, path)
                failed++
                lastError = if (isTransientNetworkError(e)) {
                    "تعذر الاتصال بالسحابة حالياً، ستُعاد المزامنة تلقائياً"
                } else {
                    e.localizedMessage ?: "تعذرت مزامنة عملية: ${item.labelAr}"
                }
                localDao.updateSyncItemStatus(
                    queueId = item.queueId,
                    status = if (isTransientNetworkError(e)) "PENDING" else "FAILED",
                    retryCount = item.retryCount + 1,
                    lastError = lastError
                )
            }
        }
        return SyncSummary(synced, failed, lastError)
    }

    suspend fun enqueue(
        clinicId: String,
        collectionName: String,
        documentId: String,
        operation: String,
        labelAr: String,
        payload: Map<String, Any>
    ) {
        val json = mapToJsonString(payload)
        localDao.enqueueSync(
            PendingSyncEntity(
                clinicId = clinicId,
                collectionName = collectionName,
                documentId = documentId,
                operation = operation,
                labelAr = labelAr,
                payloadJson = json
            )
        )
    }

    private suspend fun markEntitySynced(collectionName: String, documentId: String) {
        when (collectionName) {
            "patients" -> localDao.markPatientSynced(documentId)
            "appointments" -> localDao.markAppointmentSynced(documentId)
            "diagnoses" -> localDao.markDiagnosisSynced(documentId)
            "treatment_plans" -> localDao.markTreatmentPlanSynced(documentId)
            "treatments" -> localDao.markTreatmentSynced(documentId)
            "payments" -> localDao.markPaymentSynced(documentId)
            "expenses" -> localDao.markExpenseSynced(documentId)
            "attachments" -> localDao.markAttachmentSynced(documentId)
            "patient_audit_logs" -> localDao.markAuditLogSynced(documentId)
            "invoices" -> localDao.markInvoiceSynced(documentId)
            "purchases" -> localDao.markPurchaseSynced(documentId)
            "activity_logs" -> localDao.markActivityLogSynced(documentId)
            "inventory" -> localDao.markInventorySynced(documentId)
        }
    }

    private fun toJsonValue(value: Any?): Any = when (value) {
        is Map<*, *> -> {
            val nested = JSONObject()
            value.forEach { (k, v) ->
                if (k != null && v != null && v !is FieldValue) {
                    nested.put(k.toString(), toJsonValue(v))
                }
            }
            nested
        }
        is List<*> -> {
            val arr = JSONArray()
            value.forEach { elem ->
                if (elem != null && elem !is FieldValue) {
                    arr.put(toJsonValue(elem))
                }
            }
            arr
        }
        else -> value ?: JSONObject.NULL
    }

    private fun mapToJsonString(payload: Map<String, Any>): String {
        val obj = JSONObject()
        payload.forEach { (key, value) ->
            if (value !is FieldValue) {
                obj.put(key, toJsonValue(value))
            }
        }
        return obj.toString()
    }

    private fun fromJsonValue(value: Any): Any = when (value) {
        is JSONObject -> {
            val map = mutableMapOf<String, Any>()
            val keys = value.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = value.get(k)
                if (v != JSONObject.NULL) {
                    map[k] = fromJsonValue(v)
                }
            }
            map
        }
        is JSONArray -> {
            val list = mutableListOf<Any>()
            for (i in 0 until value.length()) {
                list.add(fromJsonValue(value.get(i)))
            }
            list
        }
        is Int -> value.toLong()
        else -> value
    }

    private fun jsonToFirestoreMap(
        rawJson: String,
        isCreate: Boolean,
        includeUpdatedAt: Boolean
    ): Map<String, Any> {
        val obj = JSONObject(rawJson)
        val result = mutableMapOf<String, Any>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val v = obj.get(key)
            if (v != JSONObject.NULL) {
                result[key] = fromJsonValue(v)
            }
        }
        if (isCreate) {
            result["createdAt"] = FieldValue.serverTimestamp()
        }
        if (includeUpdatedAt) {
            result["updatedAt"] = FieldValue.serverTimestamp()
        }
        return result
    }
}
