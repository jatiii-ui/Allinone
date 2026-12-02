package com.example.allinone.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "info_entries")
data class InfoEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val imageUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface InfoDao {
    @Query("SELECT * FROM info_entries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<InfoEntry>>

    @Insert
    suspend fun insert(entry: InfoEntry): Long

    @Delete
    suspend fun delete(entry: InfoEntry)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<TaskItem>>

    @Insert
    suspend fun insert(task: TaskItem): Long

    @Delete
    suspend fun delete(task: TaskItem)
}

@Database(entities = [InfoEntry::class, TaskItem::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun infoDao(): InfoDao
    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "allinone.db"
            ).build().also { INSTANCE = it }
        }
    }
}
