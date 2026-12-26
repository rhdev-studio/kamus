package com.example.data.db

import android.content.Context
import androidx.room.ColumnInfo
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

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey @ColumnInfo(name = "entry_id") val entryId: Int,
    val headword: String,
    val lang: Int,
    val pos: String,
    @ColumnInfo(name = "short_gloss") val shortGloss: String,
    @ColumnInfo(name = "bookmarked_at") val bookmarkedAt: Long,
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey @ColumnInfo(name = "entry_id") val entryId: Int,
    val headword: String,
    val lang: Int,
    val pos: String,
    @ColumnInfo(name = "short_gloss") val shortGloss: String,
    @ColumnInfo(name = "searched_at") val searchedAt: Long,
)

@Dao
interface UserDataDao {
    @Query("SELECT * FROM bookmarks ORDER BY bookmarked_at DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE entry_id = :entryId)")
    fun observeIsBookmarked(entryId: Int): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE entry_id = :entryId)")
    suspend fun isBookmarked(entryId: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE entry_id = :entryId")
    suspend fun deleteBookmark(entryId: Int)

    @Query("SELECT * FROM search_history ORDER BY searched_at DESC LIMIT 80")
    fun observeHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(item: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE entry_id = :entryId")
    suspend fun deleteHistoryItem(entryId: Int)

    @Query("DELETE FROM search_history")
    suspend fun clearAllHistory()
}

@Database(
    entities = [
        BookmarkEntity::class,
        SearchHistoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class UserDataDatabase : RoomDatabase() {
    abstract fun userDataDao(): UserDataDao

    companion object {
        const val DB_NAME = "user_data.db"

        fun create(context: Context): UserDataDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                UserDataDatabase::class.java,
                DB_NAME,
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
