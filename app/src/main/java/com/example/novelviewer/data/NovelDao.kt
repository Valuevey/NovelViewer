package com.example.novelviewer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import androidx.room.ColumnInfo
import androidx.room.Embedded

@Dao
interface NovelDao {
    @Insert
    suspend fun insertNovel(novel: NovelEntity): Long

    @Insert
    suspend fun insertTextChunks(chunks: List<TextChunkEntity>): List<Long>

    // 카테고리별 작품 목록을 최신순으로 조회
    @Query("SELECT * FROM novels WHERE category = :category ORDER BY timestamp DESC")
    fun getNovelsByCategory(category: String): Flow<List<NovelEntity>>

    //특정 작품의 텍스트 조각들을 순서대로 조회
    @Query("SELECT content FROM text_chunks WHERE novelId = :novelId ORDER BY chapterIndex ASC")
    suspend fun getTextChunksByNovelId(novelId: Long): List<String>

    //특정 작품 상세 정보 조회
    @Query("SELECT * FROM novels WHERE id = :novelId")
    fun getNovelById(novelId: Long): Flow<NovelEntity>

    //특정 작품의 전체 회차(텍스트 조각) 목록 조회
    @Query("SELECT * FROM text_chunks WHERE novelId = :novelId ORDER BY chapterIndex ASC")
    fun getTextChunksFlowByNovelId(novelId: Long): Flow<List<TextChunkEntity>>

    //특정 회차의 책갈피 상태를 업데이트하는 명령어
    @Query("UPDATE text_chunks SET isBookmarked = :isBookmarked WHERE novelId = :novelId AND chapterIndex = :chapterIndex")
    suspend fun updateBookmarkState(novelId: Long, chapterIndex: Int, isBookmarked: Boolean): Int

    // 메모 관련 명령어
    @Insert
    suspend fun insertMemo(memo: MemoEntity): Long

    // 특정 작품의 전체 메모 가져오기 (전체 메모 탭 용도 - 최신순)
    @Query("SELECT * FROM memos WHERE novelId = :novelId ORDER BY timestamp DESC")
    fun getAllMemosByNovelId(novelId: Long): kotlinx.coroutines.flow.Flow<List<MemoEntity>>

    // 특정 작품의 특정 회차 메모만 가져오기 (이번 화 메모 탭 용도 - 최신순)
    @Query("SELECT * FROM memos WHERE novelId = :novelId AND chapterIndex = :chapterIndex ORDER BY timestamp DESC")
    fun getMemosByChapter(novelId: Long, chapterIndex: Int): kotlinx.coroutines.flow.Flow<List<MemoEntity>>

    @Query(value = "UPDATE novels SET timestamp = :currentTime WHERE id = :novelId")
    suspend fun updateNovelTimestamp(novelId: Long, currentTime: Long): Int

    @Query("DELETE FROM novels WHERE id IN (:ids)")
    suspend fun deleteNovelsByIds(ids: List<Long>): Int

    // 특정 작품의 현재 읽는 회차와 열람 시간을 동시에 업데이트
    @Query("UPDATE novels SET currentChapter = :chapterIndex, timestamp = :currentTime WHERE id = :novelId")
    suspend fun updateCurrentChapterAndTimestamp(novelId: Long, chapterIndex: Int, currentTime: Long): Int

    // 특정 회차의 읽음 상태를 true로 업데이트
    @Query("UPDATE text_chunks SET isRead = 1 WHERE novelId = :novelId AND chapterIndex = :chapterIndex")
    suspend fun markChapterAsRead(novelId: Long, chapterIndex: Int): Int

    // 작품 수정 기능 구간별 표지 관련 명령어
    @Insert
    suspend fun insertChapterCovers(covers: List<ChapterCoverEntity>): List<Long>

    @Query("SELECT * FROM chapter_covers WHERE novelId = :novelId ORDER BY startChapter ASC")
    fun getChapterCoversByNovelId(novelId: Long): kotlinx.coroutines.flow.Flow<List<ChapterCoverEntity>>

    @Query("DELETE FROM chapter_covers WHERE novelId = :novelId")
    suspend fun deleteChapterCoversByNovelId(novelId: Long): Int

    // NovelDao 인터페이스 내부에 추가할 쿼리
    @Query("""
        SELECT n.*, 
               (SELECT COUNT(chunkId) FROM text_chunks c WHERE c.novelId = n.id) AS chapterCount,
               (SELECT content FROM text_chunks c WHERE c.novelId = n.id ORDER BY chapterIndex ASC LIMIT 1) AS firstChapterContent
        FROM novels n 
        WHERE n.category = :category
    """)
    fun getShortStoriesWithPreview(category: String): Flow<List<ShortStoryItemDto>>

    @Query("UPDATE novels SET wordCount = :wordCount WHERE id = :novelId")
    suspend fun updateWordCount(novelId: Long, wordCount: Int): Int

    @Query("UPDATE novels SET isFavorite = :isFavorite WHERE id = :novelId")
    suspend fun updateFavorite(novelId: Long, isFavorite: Boolean): Int

    // --- 백업용 쿼리 ---
    @Query("SELECT * FROM novels")
    suspend fun getAllNovelsForBackup(): List<NovelEntity>

    @Query("SELECT * FROM text_chunks WHERE novelId = :novelId ORDER BY chapterIndex ASC")
    suspend fun getChunksListByNovelId(novelId: Long): List<TextChunkEntity>

    @Query("SELECT * FROM memos WHERE novelId = :novelId")
    suspend fun getMemosListByNovelId(novelId: Long): List<MemoEntity>

    @Query("SELECT * FROM chapter_covers WHERE novelId = :novelId ORDER BY startChapter ASC")
    suspend fun getCoversListByNovelId(novelId: Long): List<ChapterCoverEntity>

    // --- 캐시 삭제용 쿼리 ---
    @Query("SELECT coverImagePath FROM novels WHERE coverImagePath IS NOT NULL")
    suspend fun getAllNovelCoverPaths(): List<String>

    @Query("SELECT coverImagePath FROM chapter_covers WHERE coverImagePath IS NOT NULL")
    suspend fun getAllChapterCoverPaths(): List<String>

    @Query("UPDATE memos SET content = :newContent WHERE memoId = :memoId")
    suspend fun updateMemoContent(memoId: Long, newContent: String): Int

    @Query("DELETE FROM memos WHERE memoId = :memoId")
    suspend fun deleteMemoById(memoId: Long): Int
}

// 본문 미리보기와 회차 수를 포함하는 DTO
data class ShortStoryItemDto(
    @Embedded val novel: NovelEntity,
    @ColumnInfo(name = "chapterCount") val chapterCount: Int?,
    @ColumnInfo(name = "firstChapterContent") val firstChapterContent: String?
)

