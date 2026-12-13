package com.example.novelviewer

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.documentfile.provider.DocumentFile
import com.example.novelviewer.data.*
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.*

// 백업 데이터를 담을 래퍼(Wrapper) 데이터 클래스들
data class BackupData(
    val version: Int = 1,
    val backupDate: Long = System.currentTimeMillis(),
    val novels: List<BackupNovelData>
)

data class BackupNovelData(
    val novel: NovelEntity,
    val coverBase64: String?,               // 앱 내부 저장소 이미지를 텍스트로 압축한 값
    val chunks: List<TextChunkEntity>,
    val memos: List<MemoEntity>,
    val covers: List<BackupChapterCover>
)

data class BackupChapterCover(
    val coverEntity: ChapterCoverEntity,
    val coverBase64: String?
)

class BackupManager(private val context: Context) {

    // 1. 백업 내보내기 (Export)
    suspend fun exportBackup(targetFolderUriString: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val db = AppDatabase.getDatabase(context)
            val dao = db.novelDao()
            val allNovels = dao.getAllNovelsForBackup()

            val backupNovels = allNovels.map { novel ->
                BackupNovelData(
                    novel = novel,
                    coverBase64 = encodeImageToBase64(novel.coverImagePath),
                    chunks = dao.getChunksListByNovelId(novel.id),
                    memos = dao.getMemosListByNovelId(novel.id),
                    covers = dao.getCoversListByNovelId(novel.id).map { cover ->
                        BackupChapterCover(cover, encodeImageToBase64(cover.coverImagePath))
                    }
                )
            }

            val backupData = BackupData(novels = backupNovels)
            val jsonString = Gson().toJson(backupData)

            // SAF 폴더 권한 확인 및 파일 생성
            val folderUri = Uri.parse(targetFolderUriString)
            val documentFile = DocumentFile.fromTreeUri(context, folderUri) ?: return@withContext false

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
            val fileName = "NovelViewer_Backup_$timeStamp.json"

            val file = documentFile.createFile("application/json", fileName) ?: return@withContext false

            context.contentResolver.openOutputStream(file.uri)?.use { outputStream ->
                OutputStreamWriter(outputStream).use { writer ->
                    writer.write(jsonString)
                }
            }

            // 백업 완료 직후 오래된 백업 파일 정리 로직 호출
            cleanUpOldBackups(targetFolderUriString)

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // 2. 백업 불러오기 (Import/Restore)
    suspend fun importBackup(backupFileUri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            // JSON 읽기
            val jsonString = context.contentResolver.openInputStream(backupFileUri)?.use { inputStream ->
                InputStreamReader(inputStream).use { reader ->
                    reader.readText()
                }
            } ?: return@withContext false

            val backupData = Gson().fromJson(jsonString, BackupData::class.java)
            val db = AppDatabase.getDatabase(context)
            val dao = db.novelDao()

            // 충돌 방지를 위해 기존 ID 무시하고 새로운 데이터로 병합 삽입(Append)
            backupData.novels.forEach { backupNovel ->
                val restoredCoverPath = decodeBase64ToImage(backupNovel.coverBase64, backupNovel.novel.coverImagePath)

                // 기존 Primary Key(id)를 0으로 초기화하여 자동 채번 유도
                val newNovel = backupNovel.novel.copy(id = 0, coverImagePath = restoredCoverPath)
                val newNovelId = dao.insertNovel(newNovel)

                // 종속 데이터들도 새로운 novelId로 매핑하여 삽입
                if (backupNovel.chunks.isNotEmpty()) {
                    val newChunks = backupNovel.chunks.map { it.copy(chunkId = 0, novelId = newNovelId) }
                    dao.insertTextChunks(newChunks)
                }

                if (backupNovel.memos.isNotEmpty()) {
                    backupNovel.memos.forEach { memo ->
                        dao.insertMemo(memo.copy(memoId = 0, novelId = newNovelId))
                    }
                }

                if (backupNovel.covers.isNotEmpty()) {
                    val newCovers = backupNovel.covers.map { backupCover ->
                        val restoredChapterCoverPath = decodeBase64ToImage(backupCover.coverBase64, backupCover.coverEntity.coverImagePath)
                        backupCover.coverEntity.copy(
                            coverId = 0,
                            novelId = newNovelId,
                            coverImagePath = restoredChapterCoverPath ?: ""
                        )
                    }
                    dao.insertChapterCovers(newCovers)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    // --- 내부 유틸 함수: 이미지 압축 및 해제 ---

    // 오래된 백업 파일 삭제 함수 (최대 30개 유지)
    private suspend fun cleanUpOldBackups(targetFolderUriString: String) = withContext(Dispatchers.IO) {
        try {
            val folderUri = Uri.parse(targetFolderUriString)
            val documentFile = DocumentFile.fromTreeUri(context, folderUri) ?: return@withContext

            // "NovelViewer_Backup_"으로 시작하는 백업 파일들만 필터링
            val backupFiles = documentFile.listFiles().filter {
                it.name?.startsWith("NovelViewer_Backup_") == true && it.name?.endsWith(".json") == true
            }

            // 수정 시간(최신순)으로 정렬
            val sortedFiles = backupFiles.sortedByDescending { it.lastModified() }

            // 30개를 초과하는 파일들 삭제
            if (sortedFiles.size > 30) {
                val filesToDelete = sortedFiles.drop(30)
                filesToDelete.forEach { it.delete() }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // 로컬 경로의 이미지 파일을 Base64 문자열로 압축 변환
    private fun encodeImageToBase64(path: String?): String? {
        if (path == null) return null
        if (path.startsWith("android.resource://")) return null // 앱 기본 내장 임시 표지는 변환 생략

        return try {
            val file = File(path)
            if (file.exists()) {
                val bytes = file.readBytes()
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            } else null
        } catch (e: Exception) {
            null
        }
    }

    // Base64 문자열을 실제 로컬 파일로 복구하고 새 절대 경로 반환
    private fun decodeBase64ToImage(base64Str: String?, originalPath: String?): String? {
        if (originalPath?.startsWith("android.resource://") == true) return originalPath
        if (base64Str == null) return originalPath

        return try {
            val bytes = Base64.decode(base64Str, Base64.NO_WRAP)
            val fileName = "cover_restored_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}.jpg"
            val file = File(context.filesDir, fileName)
            file.writeBytes(bytes)
            file.absolutePath
        } catch(e: Exception) {
            null
        }
    }


}