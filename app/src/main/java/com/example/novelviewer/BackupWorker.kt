package com.example.novelviewer

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.firstOrNull

class BackupWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val settingsManager = SettingsManager(context)
        // DataStore에서 사용자가 지정한 백업 경로를 가져옴
        val backupPath = settingsManager.backupPathFlow.firstOrNull()

        return if (backupPath != null) {
            val backupManager = BackupManager(context)
            val success = backupManager.exportBackup(backupPath)

            if (success) Result.success() else Result.retry()
        } else {
            // 백업 경로가 설정되지 않았으면 실패 처리
            Result.failure()
        }
    }
}