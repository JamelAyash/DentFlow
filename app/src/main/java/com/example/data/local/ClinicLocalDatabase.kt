package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PatientCacheEntity::class,
        AppointmentCacheEntity::class,
        DiagnosisCacheEntity::class,
        TreatmentPlanCacheEntity::class,
        TreatmentCacheEntity::class,
        PaymentCacheEntity::class,
        ExpenseCacheEntity::class,
        AttachmentCacheEntity::class,
        PatientAuditLogCacheEntity::class,
        InventoryCacheEntity::class,
        InvoiceCacheEntity::class,
        PurchaseCacheEntity::class,
        ActivityLogCacheEntity::class,
        MaterialDeductionEntity::class,
        IdempotencyKeyEntity::class,
        PendingSyncEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class ClinicLocalDatabase : RoomDatabase() {
    abstract fun clinicDao(): ClinicLocalDao

    companion object {
        @Volatile
        private var INSTANCE: ClinicLocalDatabase? = null

        fun getInstance(context: Context): ClinicLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClinicLocalDatabase::class.java,
                    "clinic_hybrid_cache.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also {
                    INSTANCE = it
                }
            }
        }
    }
}
