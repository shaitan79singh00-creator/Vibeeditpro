package com.example.data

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "export_records")
data class ExportRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val outputUriString: String,
    val filePath: String,
    val resolutionLabel: String,
    val formatLabel: String,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val filterName: String,
    val watermarkEnabled: Boolean,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "project_drafts")
data class ProjectDraft(
    @PrimaryKey val videoUriString: String,
    val title: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val filterName: String,
    val voiceVolume: Float,
    val effectName: String,
    val transitionName: String,
    val watermarkText: String,
    val watermarkEnabled: Boolean,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Dao
interface StudioDao {
    @Query("SELECT * FROM export_records ORDER BY createdAtMs DESC LIMIT 20")
    fun observeExports(): Flow<List<ExportRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExport(record: ExportRecord): Long

    @Query("DELETE FROM export_records WHERE id = :id")
    suspend fun deleteExport(id: Long)

    @Query("SELECT * FROM project_drafts ORDER BY updatedAtMs DESC LIMIT 12")
    fun observeDrafts(): Flow<List<ProjectDraft>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: ProjectDraft)

    @Query("DELETE FROM project_drafts WHERE videoUriString = :uriString")
    suspend fun deleteDraft(uriString: String)
}

@Database(
    entities = [ExportRecord::class, ProjectDraft::class],
    version = 1,
    exportSchema = false,
)
abstract class CineForgeDatabase : RoomDatabase() {
    abstract fun studioDao(): StudioDao

    companion object {
        @Volatile
        private var INSTANCE: CineForgeDatabase? = null

        fun getInstance(context: Context): CineForgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CineForgeDatabase::class.java,
                    "cineforge_studio.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
