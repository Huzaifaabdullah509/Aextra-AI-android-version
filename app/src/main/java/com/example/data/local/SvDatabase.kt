package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" | "model"
    val personaId: String,
    val intentTag: String,
    val content: String,
    val modelUsed: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "enterprise_tasks")
data class EnterpriseTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val assignedRole: String,
    val priority: String = "normal",
    val state: String = "backlog", // backlog | in_progress | review | approved | done
    val deliverable: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "enterprise_approvals")
data class EnterpriseApprovalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val requestedBy: String,
    val reviewerRole: String = "manager",
    val decision: String = "pending", // pending | approved | rejected
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "enterprise_sops")
data class EnterpriseSopEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String,
    val stepsDelimited: String, // newline-separated steps
    val completedMask: Int = 0, // bitmask of completed steps
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "collab_messages")
data class CollabMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val room: String = "general",
    val sender: String,
    val role: String,
    val body: String,
    val mentionRole: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "collab_notes")
data class CollabNoteEntity(
    @PrimaryKey val room: String = "general",
    val content: String,
    val version: Int = 1,
    val updatedBy: String = "assistant",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val scheduleText: String,
    val targetRole: String,
    val promptToRun: String,
    val enabled: Boolean = true,
    val lastRunAt: Long = 0L
)

@Entity(tableName = "timeline_clips")
data class TimelineClipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val uriString: String,
    val aspectPreset: String = "16:9",
    val speedFactor: Float = 1.0f,
    val trimStartSec: Float = 0.0f,
    val trimEndSec: Float = 10.0f,
    val muted: Boolean = false,
    val captionOverlay: String = "",
    val sortOrder: Int = 0
)

@Entity(tableName = "media_assets")
data class MediaAssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val assetType: String = "image", // "image" | "brief" | "scaffold"
    val prompt: String = "",
    val modelUsed: String = "",
    val filePath: String = "",
    val aspectRatio: String = "1:1",
    val projectName: String = "SV Default",
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "studio_jobs")
data class StudioJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val toolId: String,
    val commandSummary: String,
    val status: String = "running", // queued | running | completed | failed | cancelled
    val progress: Float = 0f,
    val resultMessage: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "project_memory")
data class ProjectMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectName: String,
    val agentId: String,
    val noteType: String, // architecture | security | fix | dependency
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "paired_devices")
data class PairedDeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val deviceType: String = "desktop", // desktop | android
    val endpointUrl: String = "",
    val authToken: String = "",
    val environmentLabel: String = "Ubuntu / Linux (Wayland/X11)",
    val maxAllowedLevel: Int = 3, // 1..4
    val authorized: Boolean = true,
    val lastStatus: String = "Pending Probe",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actor: String,
    val commandSummary: String,
    val targetDevice: String,
    val permissionLevel: Int,
    val decision: String, // ALLOWED | BLOCKED | APPROVED | DENIED
    val detail: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "voice_logs")
data class VoiceCommandLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transcript: String,
    val languageProfile: String,
    val wakeMatched: Boolean,
    val intentTag: String,
    val outcome: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "background_jobs")
data class BackgroundJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetDevice: String,
    val priority: String = "NORMAL", // HIGH | NORMAL | LOW
    val state: String = "QUEUED", // QUEUED | RUNNING | PAUSED | AWAITING_APPROVAL | COMPLETED | FAILED | CANCELLED
    val progress: Float = 0f,
    val retryCount: Int = 0,
    val errorDetail: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "companion_memory")
data class CompanionMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // GOAL | PREFERENCE | PROJECT | ROUTINE | DECISION | NOTE
    val title: String,
    val content: String,
    val userApproved: Boolean = true,
    val encrypted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wellbeing_entries")
data class WellbeingEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryType: String, // JOURNAL | MOOD | BREATHING | FOCUS
    val moodLabel: String = "",
    val stressScore: Int = 3, // 1..5
    val encryptedContent: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "project_contexts")
data class ProjectContextEntity(
    @PrimaryKey val projectName: String,
    val activeModeId: String = "developer",
    val lastSummary: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface SvDao {
    // Chat
    @Query("SELECT * FROM chat_messages ORDER BY id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insertMessage(msg: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearMessages()

    // Enterprise Tasks
    @Query("SELECT * FROM enterprise_tasks ORDER BY updatedAt DESC")
    fun observeTasks(): Flow<List<EnterpriseTaskEntity>>

    @Insert
    suspend fun insertTask(task: EnterpriseTaskEntity): Long

    @Update
    suspend fun updateTask(task: EnterpriseTaskEntity)

    @Query("DELETE FROM enterprise_tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)

    // Approvals
    @Query("SELECT * FROM enterprise_approvals ORDER BY updatedAt DESC")
    fun observeApprovals(): Flow<List<EnterpriseApprovalEntity>>

    @Insert
    suspend fun insertApproval(approval: EnterpriseApprovalEntity): Long

    @Update
    suspend fun updateApproval(approval: EnterpriseApprovalEntity)

    // SOPs
    @Query("SELECT * FROM enterprise_sops ORDER BY id ASC")
    fun observeSops(): Flow<List<EnterpriseSopEntity>>

    @Insert
    suspend fun insertSop(sop: EnterpriseSopEntity): Long

    @Update
    suspend fun updateSop(sop: EnterpriseSopEntity)

    // Collab
    @Query("SELECT * FROM collab_messages WHERE room = :room ORDER BY id ASC")
    fun observeCollabMessages(room: String = "general"): Flow<List<CollabMessageEntity>>

    @Insert
    suspend fun insertCollabMessage(msg: CollabMessageEntity): Long

    @Query("SELECT * FROM collab_notes WHERE room = :room LIMIT 1")
    fun observeCollabNote(room: String = "general"): Flow<CollabNoteEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollabNote(note: CollabNoteEntity)

    // Routines
    @Query("SELECT * FROM routines ORDER BY id ASC")
    fun observeRoutines(): Flow<List<RoutineEntity>>

    @Insert
    suspend fun insertRoutine(routine: RoutineEntity): Long

    @Update
    suspend fun updateRoutine(routine: RoutineEntity)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutine(id: Long)

    // Timeline Clips
    @Query("SELECT * FROM timeline_clips ORDER BY sortOrder ASC, id ASC")
    fun observeTimelineClips(): Flow<List<TimelineClipEntity>>

    @Insert
    suspend fun insertClip(clip: TimelineClipEntity): Long

    @Update
    suspend fun updateClip(clip: TimelineClipEntity)

    @Query("DELETE FROM timeline_clips WHERE id = :id")
    suspend fun deleteClip(id: Long)

    // Shared Media Library
    @Query("SELECT * FROM media_assets ORDER BY isFavorite DESC, createdAt DESC")
    fun observeMediaAssets(): Flow<List<MediaAssetEntity>>

    @Insert
    suspend fun insertMediaAsset(asset: MediaAssetEntity): Long

    @Update
    suspend fun updateMediaAsset(asset: MediaAssetEntity)

    @Query("DELETE FROM media_assets WHERE id = :id")
    suspend fun deleteMediaAsset(id: Long)

    // Job Queue & Logs
    @Query("SELECT * FROM studio_jobs ORDER BY id DESC LIMIT 40")
    fun observeStudioJobs(): Flow<List<StudioJobEntity>>

    @Insert
    suspend fun insertStudioJob(job: StudioJobEntity): Long

    @Update
    suspend fun updateStudioJob(job: StudioJobEntity)

    // Project Memory
    @Query("SELECT * FROM project_memory ORDER BY updatedAt DESC LIMIT 50")
    fun observeProjectMemory(): Flow<List<ProjectMemoryEntity>>

    @Insert
    suspend fun insertProjectMemory(entry: ProjectMemoryEntity): Long

    @Query("DELETE FROM project_memory WHERE id = :id")
    suspend fun deleteProjectMemory(id: Long)

    // Paired Devices
    @Query("SELECT * FROM paired_devices ORDER BY updatedAt DESC")
    fun observePairedDevices(): Flow<List<PairedDeviceEntity>>

    @Insert
    suspend fun insertPairedDevice(device: PairedDeviceEntity): Long

    @Update
    suspend fun updatePairedDevice(device: PairedDeviceEntity)

    @Query("DELETE FROM paired_devices WHERE id = :id")
    suspend fun deletePairedDevice(id: Long)

    // Audit Logs
    @Query("SELECT * FROM audit_logs ORDER BY id DESC LIMIT 80")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert
    suspend fun insertAuditLog(log: AuditLogEntity): Long

    // Voice Command Logs
    @Query("SELECT * FROM voice_logs ORDER BY id DESC LIMIT 60")
    fun observeVoiceLogs(): Flow<List<VoiceCommandLogEntity>>

    @Insert
    suspend fun insertVoiceLog(log: VoiceCommandLogEntity): Long

    // Background Jobs
    @Query("SELECT * FROM background_jobs ORDER BY id DESC LIMIT 40")
    fun observeBackgroundJobs(): Flow<List<BackgroundJobEntity>>

    @Insert
    suspend fun insertBackgroundJob(job: BackgroundJobEntity): Long

    @Update
    suspend fun updateBackgroundJob(job: BackgroundJobEntity)

    // Personal Companion Memory
    @Query("SELECT * FROM companion_memory ORDER BY updatedAt DESC")
    fun observeCompanionMemory(): Flow<List<CompanionMemoryEntity>>

    @Insert
    suspend fun insertCompanionMemory(item: CompanionMemoryEntity): Long

    @Update
    suspend fun updateCompanionMemory(item: CompanionMemoryEntity)

    @Query("DELETE FROM companion_memory WHERE id = :id")
    suspend fun deleteCompanionMemory(id: Long)

    @Query("DELETE FROM companion_memory WHERE category = :category")
    suspend fun deleteCompanionMemoryByCategory(category: String)

    // Encrypted Wellbeing & Journal
    @Query("SELECT * FROM wellbeing_entries ORDER BY createdAt DESC LIMIT 60")
    fun observeWellbeingEntries(): Flow<List<WellbeingEntryEntity>>

    @Insert
    suspend fun insertWellbeingEntry(entry: WellbeingEntryEntity): Long

    @Query("DELETE FROM wellbeing_entries WHERE id = :id")
    suspend fun deleteWellbeingEntry(id: Long)

    // Multi-Project Context Continuity
    @Query("SELECT * FROM project_contexts ORDER BY updatedAt DESC")
    fun observeProjectContexts(): Flow<List<ProjectContextEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProjectContext(ctx: ProjectContextEntity)
}

@Database(
    entities = [
        ChatMessageEntity::class,
        EnterpriseTaskEntity::class,
        EnterpriseApprovalEntity::class,
        EnterpriseSopEntity::class,
        CollabMessageEntity::class,
        CollabNoteEntity::class,
        RoutineEntity::class,
        TimelineClipEntity::class,
        MediaAssetEntity::class,
        StudioJobEntity::class,
        ProjectMemoryEntity::class,
        PairedDeviceEntity::class,
        AuditLogEntity::class,
        VoiceCommandLogEntity::class,
        BackgroundJobEntity::class,
        CompanionMemoryEntity::class,
        WellbeingEntryEntity::class,
        ProjectContextEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class SvDatabase : RoomDatabase() {
    abstract fun svDao(): SvDao

    companion object {
        @Volatile
        private var INSTANCE: SvDatabase? = null

        fun getInstance(context: Context): SvDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SvDatabase::class.java,
                    "sv_ai_enterprise.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
