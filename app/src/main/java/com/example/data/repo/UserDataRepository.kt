package com.example.data.repo

import com.example.data.db.BookmarkEntity
import com.example.data.db.SearchHistoryEntity
import com.example.data.db.UserDataDao
import com.example.data.model.EntrySummary
import kotlinx.coroutines.flow.Flow

class UserDataRepository(private val dao: UserDataDao) {
    val bookmarksFlow: Flow<List<BookmarkEntity>> = dao.observeBookmarks()
    val historyFlow: Flow<List<SearchHistoryEntity>> = dao.observeHistory()

    fun observeIsBookmarked(entryId: Int): Flow<Boolean> = dao.observeIsBookmarked(entryId)

    suspend fun toggleBookmark(entry: EntrySummary): Boolean {
        val currentlySaved = dao.isBookmarked(entry.id)
        return if (currentlySaved) {
            dao.deleteBookmark(entry.id)
            false
        } else {
            dao.upsertBookmark(
                BookmarkEntity(
                    entryId = entry.id,
                    headword = entry.headword,
                    lang = entry.lang,
                    pos = entry.pos,
                    shortGloss = entry.shortGloss,
                    bookmarkedAt = System.currentTimeMillis(),
                ),
            )
            true
        }
    }

    suspend fun restoreBookmark(item: BookmarkEntity) {
        dao.upsertBookmark(item)
    }

    suspend fun removeBookmark(entryId: Int) {
        dao.deleteBookmark(entryId)
    }

    suspend fun recordHistory(entry: EntrySummary) {
        dao.upsertHistory(
            SearchHistoryEntity(
                entryId = entry.id,
                headword = entry.headword,
                lang = entry.lang,
                pos = entry.pos,
                shortGloss = entry.shortGloss,
                searchedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun removeHistoryItem(entryId: Int) {
        dao.deleteHistoryItem(entryId)
    }

    suspend fun clearAllHistory() {
        dao.clearAllHistory()
    }
}
