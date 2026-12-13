package com.example.novelviewer

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Context의 확장 프로퍼티로 DataStore 인스턴스 생성( 앱 전체에서 싱글톤으로 유지됨)
val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsManager(private val context: Context) {
    companion object {
        val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        val START_SCREEN_KEY = stringPreferencesKey("start_screen")
        val IS_BACKUP_CONFIGURED_KEY = booleanPreferencesKey("is_backup_configured")
        val BACKUP_PATH_KEY = androidx.datastore.preferences.core.stringPreferencesKey("backup_path")

        // 서재별 플랫폼 저장을 위한 키
        val LIBRARY_PLATFORMS_KEY = androidx.datastore.preferences.core.stringSetPreferencesKey("library_platforms")
        val PARODY_PLATFORMS_KEY = androidx.datastore.preferences.core.stringSetPreferencesKey("parody_platforms")
        val SHORT_STORY_PLATFORMS_KEY = androidx.datastore.preferences.core.stringSetPreferencesKey("short_story_platforms")
    }

    // 내 서재 플랫폼 (기본값 설정)
    val libraryPlatformsFlow: kotlinx.coroutines.flow.Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[LIBRARY_PLATFORMS_KEY] ?: setOf("네이버 시리즈", "카카오페이지", "리디북스", "조아라")
    }
    suspend fun saveLibraryPlatforms(platforms: Set<String>) {
        context.dataStore.edit { preferences -> preferences[LIBRARY_PLATFORMS_KEY] = platforms }
    }

    // 패러디 서재 플랫폼
    val parodyPlatformsFlow: kotlinx.coroutines.flow.Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[PARODY_PLATFORMS_KEY] ?: setOf("조아라", "노벨피아", "디리토")
    }
    suspend fun saveParodyPlatforms(platforms: Set<String>) {
        context.dataStore.edit { preferences -> preferences[PARODY_PLATFORMS_KEY] = platforms }
    }

    // 단편/썰 서재 플랫폼
    val shortStoryPlatformsFlow: kotlinx.coroutines.flow.Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[SHORT_STORY_PLATFORMS_KEY] ?: setOf("포스타입", "트위터", "픽시브")
    }
    suspend fun saveShortStoryPlatforms(platforms: Set<String>) {
        context.dataStore.edit { preferences -> preferences[SHORT_STORY_PLATFORMS_KEY] = platforms }
    }

    // 백업 설정 완료 여부 가져오기 (초기 기본값: false)
    val isBackupConfiguredFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[IS_BACKUP_CONFIGURED_KEY] ?: false
    }

    // 백업 설정 완료 상태 저장
    suspend fun saveBackupConfigured(isConfigured: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[IS_BACKUP_CONFIGURED_KEY] = isConfigured
        }
    }

    // 백업 경로 불러오기 및 저장 함수 추가
    val backupPathFlow: kotlinx.coroutines.flow.Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[BACKUP_PATH_KEY]
    }

    suspend fun saveBackupPath(path: String) {
        context.dataStore.edit { preferences ->
            preferences[BACKUP_PATH_KEY] = path
        }
    }

    // 다크 모드 상태 가져오기 (초기 기본값: false)
    val isDarkModeFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[DARK_MODE_KEY] ?: false
    }

    // 시작 화면 상태 가져오기 (초기 기본값: "내 서재")
    val startScreenFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[START_SCREEN_KEY] ?: "내 서재"
    }

    // 다크 모드 상태 저장
    suspend fun saveDarkMode(isDarkMode: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[DARK_MODE_KEY] = isDarkMode
        }
    }

    // 시작 화면 상태 저장
    suspend fun saveStartScreen(screen: String) {
        context.dataStore.edit { preferences ->
            preferences[START_SCREEN_KEY] = screen
        }
    }
}