package com.ownly.app.data.local

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_assets")
data class CachedAssetEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val category: String,
    val purchaseValue: Double,
    val currentEstimatedValue: Double,
    val status: String,
    val jsonPayload: String,
    val updatedAtMs: Long
)

@Entity(tableName = "cached_asset_documents")
data class CachedAssetDocumentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val assetId: String?,
    val title: String,
    val category: String,
    val expiryDate: String?,
    val jsonPayload: String,
    val updatedAtMs: Long
)

@Entity(tableName = "cached_personal_documents")
data class CachedPersonalDocumentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val category: String,
    val expiryDate: String?,
    val jsonPayload: String,
    val updatedAtMs: Long
)

@Entity(tableName = "cached_reminders")
data class CachedReminderEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val dueDate: String,
    val status: String,
    val jsonPayload: String,
    val updatedAtMs: Long
)

@Entity(tableName = "cached_dashboard")
data class CachedDashboardEntity(
    @PrimaryKey val userId: String,
    val jsonPayload: String,
    val updatedAtMs: Long
)

@Entity(
    tableName = "pending_sync_actions",
    indices = [Index(value = ["idempotencyKey"], unique = true)]
)
data class PendingSyncActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val idempotencyKey: String,
    val actionType: String, // CREATE_ASSET, CREATE_REMINDER, COMPLETE_REMINDER, UPLOAD_ASSET_PDF
    val payloadJson: String,
    val localFileUri: String? = null,
    val status: String = "PENDING", // PENDING, UPLOADING, FAILED
    val lastError: String? = null,
    val retryCount: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Dao
interface OwnlyDao {
    @Query("SELECT * FROM cached_assets WHERE userId = :userId ORDER BY updatedAtMs DESC")
    fun observeAssets(userId: String): Flow<List<CachedAssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssets(items: List<CachedAssetEntity>)

    @Query("DELETE FROM cached_assets WHERE userId = :userId")
    suspend fun clearAssets(userId: String)

    @Query("SELECT * FROM cached_asset_documents WHERE userId = :userId ORDER BY updatedAtMs DESC")
    fun observeAssetDocuments(userId: String): Flow<List<CachedAssetDocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssetDocuments(items: List<CachedAssetDocumentEntity>)

    @Query("DELETE FROM cached_asset_documents WHERE userId = :userId")
    suspend fun clearAssetDocuments(userId: String)

    @Query("SELECT * FROM cached_personal_documents WHERE userId = :userId ORDER BY updatedAtMs DESC")
    fun observePersonalDocuments(userId: String): Flow<List<CachedPersonalDocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPersonalDocuments(items: List<CachedPersonalDocumentEntity>)

    @Query("DELETE FROM cached_personal_documents WHERE userId = :userId")
    suspend fun clearPersonalDocuments(userId: String)

    @Query("SELECT * FROM cached_reminders WHERE userId = :userId ORDER BY dueDate ASC")
    fun observeReminders(userId: String): Flow<List<CachedReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminders(items: List<CachedReminderEntity>)

    @Query("DELETE FROM cached_reminders WHERE userId = :userId")
    suspend fun clearReminders(userId: String)

    @Query("SELECT * FROM cached_dashboard WHERE userId = :userId")
    fun observeDashboard(userId: String): Flow<CachedDashboardEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDashboard(item: CachedDashboardEntity)

    @Query("SELECT * FROM pending_sync_actions WHERE userId = :userId ORDER BY createdAtMs ASC")
    fun observePendingActions(userId: String): Flow<List<PendingSyncActionEntity>>

    @Query("SELECT * FROM pending_sync_actions WHERE userId = :userId ORDER BY createdAtMs ASC")
    suspend fun getPendingActionsOnce(userId: String): List<PendingSyncActionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPendingAction(action: PendingSyncActionEntity): Long

    @Update
    suspend fun updatePendingAction(action: PendingSyncActionEntity)

    @Query("DELETE FROM pending_sync_actions WHERE id = :id")
    suspend fun deletePendingAction(id: Long)

    @Query("DELETE FROM cached_assets WHERE userId = :userId")
    suspend fun wipeAssets(userId: String)

    @Query("DELETE FROM cached_dashboard WHERE userId = :userId")
    suspend fun wipeDashboard(userId: String)

    @Query("DELETE FROM pending_sync_actions WHERE userId = :userId")
    suspend fun wipePending(userId: String)
}

@Database(
    entities = [
        CachedAssetEntity::class,
        CachedAssetDocumentEntity::class,
        CachedPersonalDocumentEntity::class,
        CachedReminderEntity::class,
        CachedDashboardEntity::class,
        PendingSyncActionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class OwnlyDatabase : RoomDatabase() {
    abstract fun ownlyDao(): OwnlyDao

    companion object {
        fun build(context: Context): OwnlyDatabase =
            Room.databaseBuilder(context.applicationContext, OwnlyDatabase::class.java, "ownly_cache.db")
                .fallbackToDestructiveMigration(true)
                .build()
    }
}
