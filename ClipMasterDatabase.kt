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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sourceUri: String,
    val thumbnailUri: String,
    val durationMs: Long,
    val lastEditedAt: Long,
    val editConfigJson: String,
)

@Entity(tableName = "exported_videos")
data class ExportedVideoEntity(
    @PrimaryKey val uriString: String,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateModifiedSec: Long,
    val relativePath: String,
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY lastEditedAt DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: Long): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity): Long

    @Query("UPDATE projects SET name = :newName, lastEditedAt = :updatedAt WHERE id = :id")
    suspend fun renameProject(id: Long, newName: String, updatedAt: Long)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: Long)
}

@Dao
interface ExportedVideoDao {
    @Query("SELECT * FROM exported_videos ORDER BY dateModifiedSec DESC")
    fun observeAllVideos(): Flow<List<ExportedVideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideo(video: ExportedVideoEntity)

    @Query("UPDATE exported_videos SET displayName = :newName WHERE uriString = :uriString")
    suspend fun renameVideo(uriString: String, newName: String)

    @Query("DELETE FROM exported_videos WHERE uriString = :uriString")
    suspend fun deleteVideoByUri(uriString: String)
}

@Database(
    entities = [ProjectEntity::class, ExportedVideoEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ClipMasterDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun exportedVideoDao(): ExportedVideoDao

    companion object {
        @Volatile
        private var INSTANCE: ClipMasterDatabase? = null

        fun getInstance(context: Context): ClipMasterDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClipMasterDatabase::class.java,
                    "clipmaster_db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
