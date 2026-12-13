package com.example.novelviewer

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.novelviewer.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit




//화면 상태를 구분하기 위한 열거형 클래스
enum class NavScreen{
    LIBRARY, PARODY, SHORT_STORY, ADD, ADD_FORM, SETTINGS, DETAIL, VIEWER, EDIT, BACKUP_SETTING, PLATFORM_MANAGEMENT
}


// 안드로이드 앱이 실행될 때 가장 먼저 호출되는 진입점(메인화면) 클래스
class MainActivity : ComponentActivity() {
    // 화면이 생성(초기화)될 때 실행되는 생명주기 함수
    override fun onCreate(savedInstanceState: Bundle?){
        super.onCreate(savedInstanceState)

        // DataStore 매니저 초기화
        val settingsManager = SettingsManager(this)

        // 매일 자정 자동 백업 스케줄링 등록
        scheduleDailyBackup()

        setContent {
            // 다크 모드 상태 구독
            val isDarkMode by settingsManager.isDarkModeFlow.collectAsState(initial = false)

            // 커스텀 테마 적용
            com.example.novelviewer.ui.theme.NovelViewerTheme(darkTheme = isDarkMode) {
                MainAppScreen()
            }
        }
    }

    // 매일 자정에 백업을 실행하도록 WorkManager 설정하는 함수
    private fun scheduleDailyBackup() {
        val currentDate = Calendar.getInstance()
        val dueDate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (before(currentDate)) {
                add(Calendar.HOUR_OF_DAY, 24)
            }
        }
        val timeDiff = dueDate.timeInMillis - currentDate.timeInMillis

        val backupWorkRequest = PeriodicWorkRequestBuilder<BackupWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(timeDiff, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "DailyBackupWork",
            ExistingPeriodicWorkPolicy.UPDATE,
            backupWorkRequest
        )
    }
}

@Composable
fun MainAppScreen(){
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }
    val coroutineScope = rememberCoroutineScope()

    // 백업 설정 완료 여부 및 초기 시작 화면 값 읽어오기
    val isBackupConfigured by settingsManager.isBackupConfiguredFlow.collectAsState(initial = null)
    val initialScreenStr by settingsManager.startScreenFlow.collectAsState(initial = null)

    // 현재 선택된 탭 상태를 저장
    var currentScreen by remember { mutableStateOf(NavScreen.LIBRARY) }
    var isInitialized by remember { mutableStateOf(false) }

    // 앱 최초 실행 시 백업 설정 여부 확인 후 라우팅 분기
    LaunchedEffect(isBackupConfigured, initialScreenStr) {
        if (!isInitialized && isBackupConfigured != null && initialScreenStr != null) {
            if (!isBackupConfigured!!) {
                // 백업 설정이 안 되어 있다면 백업 설정 화면으로 진입 (별도 화면 상태 필요 시 NavScreen에 추가 가능)
                currentScreen = NavScreen.BACKUP_SETTING
            } else {
                currentScreen = when (initialScreenStr) {
                    "패러디 서재" -> NavScreen.PARODY
                    "단편/썰 서재" -> NavScreen.SHORT_STORY
                    "작품 추가" -> NavScreen.ADD
                    "설정" -> NavScreen.SETTINGS
                    else -> NavScreen.LIBRARY
                }
            }
            isInitialized = true
        }
    }

    var selectedNovelId by remember { mutableStateOf(-1L) } //선택된 작품 ID 저장
    var selectedChapterIndex by remember { mutableStateOf(1) }  // 뷰어 진입 시 사용할 회차 인덱스 변수
    var detailSortDescending by remember { mutableStateOf(true)}    //정렬 상태 변수 추가

    var initialCategoryForAdd by remember { mutableStateOf("내 서재") }

    // 상세 창 진입 전 어느 서재에 있었는지 기억하는 변수
    var lastLibraryScreen by remember { mutableStateOf(NavScreen.LIBRARY) }

    // 상세 정보 창을 건너뛰었는지 판별하는 변수 추가
    var skippedDetail by remember { mutableStateOf(false) }

    // 수정 창 진입 직전 화면을 기억하는 변수 추가
    var previousScreenForEdit by remember { mutableStateOf(NavScreen.LIBRARY) }

    var librarySearchText by remember { mutableStateOf("") }
    var librarySubmittedText by remember { mutableStateOf("") }
    var libraryPlatformFilters by remember { mutableStateOf(setOf("전체", "카카오페이지", "네이버 시리즈", "리디북스", "조아라")) }
    var libraryStatusFilters by remember { mutableStateOf(setOf("전체", "연재중", "완결", "연재중단")) }

    var libraryPlatformFilter by remember { mutableStateOf("전체") }
    var libraryStatusFilter by remember { mutableStateOf("전체") }
    var librarySortOption by remember { mutableStateOf("최근 읽은 순") }

    // 패러디 서재 상태
    var parodySearchText by remember { mutableStateOf("") }
    var parodySubmittedText by remember { mutableStateOf("") }
    var parodyPlatformFilters by remember { mutableStateOf(setOf("전체", "조아라", "노벨피아", "디리토")) }
    var parodyStatusFilters by remember { mutableStateOf(setOf("전체", "연재중", "완결", "연재중단")) }
    var parodySortOption by remember { mutableStateOf("최근 읽은 순") }

    // 단편/썰 서재 상태
    var shortStorySearchText by remember { mutableStateOf("") }
    var shortStorySubmittedText by remember { mutableStateOf("") }
    var shortStoryPlatformFilters by remember { mutableStateOf(setOf("전체", "포스타입", "트위터", "픽시브")) }
    var shortStoryStatusFilters by remember { mutableStateOf(setOf("전체", "연재중", "완결", "연재중단")) }
    var shortStoryTypeFilters by remember { mutableStateOf(setOf("전체", "단편", "썰", "연작")) }

    var backPressedTime by remember { mutableStateOf(0L) }

    // 시스템 뒤로가기 버튼 동작 제어
    BackHandler(enabled = true) {
        val isRootScreen = currentScreen == NavScreen.LIBRARY ||
                currentScreen == NavScreen.PARODY ||
                currentScreen == NavScreen.SHORT_STORY ||
                currentScreen == NavScreen.SETTINGS

        if (isRootScreen) {
            if (System.currentTimeMillis() - backPressedTime <= 5000) {
                (context as? Activity)?.finish()
            } else {
                backPressedTime = System.currentTimeMillis()
                Toast.makeText(context, "'뒤로' 버튼을 한 번 더 누르시면 종료됩니다.", Toast.LENGTH_SHORT).show()
            }
        } else {
            if (currentScreen == NavScreen.EDIT) {
                currentScreen = previousScreenForEdit // 진입했던 화면으로 복귀
            } else if (currentScreen == NavScreen.VIEWER) {
                if (skippedDetail) {
                    currentScreen = lastLibraryScreen
                } else {
                    currentScreen = NavScreen.DETAIL
                }
            } else if (currentScreen == NavScreen.DETAIL) {
                currentScreen = lastLibraryScreen   // 마지막에 있던 서재로 복귀
            } else if (currentScreen == NavScreen.ADD_FORM) {
                currentScreen = NavScreen.ADD       // 작품 추가 화면에서 추가 탭으로 복귀
            } else if (currentScreen == NavScreen.PLATFORM_MANAGEMENT) {
                currentScreen = NavScreen.SETTINGS
            }

        }
    }

    Scaffold(
        bottomBar = {
            if (currentScreen != NavScreen.DETAIL && currentScreen != NavScreen.ADD_FORM && currentScreen != NavScreen.VIEWER) {
                BottomNavArea(
                    currentScreen = currentScreen,
                    onScreenSelected = { screen -> currentScreen = screen }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background // 테마 배경색으로 교체
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentScreen) {
                NavScreen.LIBRARY -> LibraryScreen(
                    searchText = librarySearchText,
                    submittedText = librarySubmittedText,
                    onSearchTextChange = { librarySearchText = it },
                    onSearchSubmitChange = { librarySubmittedText = it },
                    platformFilters = libraryPlatformFilters,
                    statusFilters = libraryStatusFilters,
                    onPlatformFiltersChange = { libraryPlatformFilters = it },
                    onStatusFiltersChange = { libraryStatusFilters = it },
                    sortOption = librarySortOption,
                    onSortOptionChange = { librarySortOption = it },
                    onNavigateToDetail = { novelId ->
                        selectedNovelId = novelId
                        lastLibraryScreen = NavScreen.LIBRARY
                        currentScreen = NavScreen.DETAIL
                    },
                    onNavigateToViewer = { novelId, chapterIndex ->
                        selectedNovelId = novelId
                        val targetChapter = if (chapterIndex <= 0) 1 else chapterIndex
                        selectedChapterIndex = targetChapter

                        val db = AppDatabase.getDatabase(context)
                        coroutineScope.launch(Dispatchers.IO) {
                            db.novelDao().updateCurrentChapterAndTimestamp(
                                novelId = selectedNovelId,
                                chapterIndex = targetChapter,
                                currentTime = System.currentTimeMillis()
                            )
                        }
                        lastLibraryScreen = NavScreen.LIBRARY
                        currentScreen = NavScreen.VIEWER
                    }
                )
                NavScreen.PARODY -> ParodyScreen(
                    searchText = parodySearchText,
                    submittedText = parodySubmittedText,
                    onSearchTextChange = { parodySearchText = it },
                    onSearchSubmitChange = { parodySubmittedText = it },
                    platformFilters = parodyPlatformFilters,
                    statusFilters = parodyStatusFilters,
                    onPlatformFiltersChange = { parodyPlatformFilters = it },
                    onStatusFiltersChange = { parodyStatusFilters = it },
                    sortOption = parodySortOption,
                    onSortOptionChange = { parodySortOption = it },
                    onNavigateToDetail = { novelId ->
                        selectedNovelId = novelId
                        lastLibraryScreen = NavScreen.PARODY
                        currentScreen = NavScreen.DETAIL
                    },
                    onNavigateToViewer = { novelId, chapterIndex ->
                        selectedNovelId = novelId
                        val targetChapter = if (chapterIndex <= 0) 1 else chapterIndex
                        selectedChapterIndex = targetChapter

                        val db = AppDatabase.getDatabase(context)
                        coroutineScope.launch(Dispatchers.IO) {
                            db.novelDao().updateCurrentChapterAndTimestamp(
                                novelId = selectedNovelId,
                                chapterIndex = targetChapter,
                                currentTime = System.currentTimeMillis()
                            )
                        }
                        lastLibraryScreen = NavScreen.PARODY
                        currentScreen = NavScreen.VIEWER
                    }
                )
                NavScreen.SHORT_STORY -> ShortStoryScreen(
                    searchText = shortStorySearchText,
                    submittedText = shortStorySubmittedText,
                    onSearchTextChange = { shortStorySearchText = it },
                    onSearchSubmitChange = { shortStorySubmittedText = it },
                    platformFilters = shortStoryPlatformFilters,
                    statusFilters = shortStoryStatusFilters,
                    storyTypeFilters = shortStoryTypeFilters,
                    onPlatformFiltersChange = { shortStoryPlatformFilters = it },
                    onStatusFiltersChange = { shortStoryStatusFilters = it },
                    onStoryTypeFiltersChange = { shortStoryTypeFilters = it },
                    onNavigateToDetail = { novelId ->
                        selectedNovelId = novelId
                        lastLibraryScreen = NavScreen.SHORT_STORY
                        currentScreen = NavScreen.DETAIL
                    },
                    onNavigateToViewer = { novelId, chapterIndex ->
                        selectedNovelId = novelId
                        skippedDetail = true // 상세 창 건너뜀 표시
                        val targetChapter = if(chapterIndex <= 0) 1 else chapterIndex
                        selectedChapterIndex = targetChapter

                        val db = AppDatabase.getDatabase(context)
                        coroutineScope.launch(Dispatchers.IO) {
                            db.novelDao().updateCurrentChapterAndTimestamp(
                                novelId = selectedNovelId,
                                chapterIndex = targetChapter,
                                currentTime = System.currentTimeMillis()
                            )
                        }
                        lastLibraryScreen = NavScreen.SHORT_STORY
                        currentScreen = NavScreen.VIEWER
                    },
                    // 수정 창 이동 콜백
                    onNavigateToEdit = { novelId ->
                        selectedNovelId = novelId
                        skippedDetail = true // 상세 창 건너뜀 표시
                        lastLibraryScreen = NavScreen.SHORT_STORY
                        previousScreenForEdit = NavScreen.SHORT_STORY
                        currentScreen = NavScreen.EDIT
                    }
                )
                NavScreen.ADD -> AddNovelScreen(
                    onNavigateToForm = { category ->
                        initialCategoryForAdd = category
                        currentScreen = NavScreen.ADD_FORM
                    }
                )
                NavScreen.ADD_FORM -> NovelFormScreen(
                    initialCategory = initialCategoryForAdd,
                    onBack = { currentScreen = NavScreen.ADD })
                NavScreen.SETTINGS -> SettingScreen(
                    onNavigateToPlatformManagement = { currentScreen = NavScreen.PLATFORM_MANAGEMENT }
                )

                // 플랫폼 관리 화면 라우팅 추가
                NavScreen.PLATFORM_MANAGEMENT -> PlatformManagementScreen(
                    onBack = { currentScreen = NavScreen.SETTINGS }
                )
                NavScreen.DETAIL -> NovelDetailScreen(
                    novelId = selectedNovelId,
                    isDescending = detailSortDescending,
                    onSortChange = { detailSortDescending = it },
                    onSearchRequest = { query ->
                        // 현재 서재에 맞춰 검색어 전달 및 화면 전환
                        when (lastLibraryScreen) {
                            NavScreen.PARODY -> {
                                parodySearchText = query
                                parodySubmittedText = query
                                currentScreen = NavScreen.PARODY
                            }
                            NavScreen.SHORT_STORY -> {
                                shortStorySearchText = query
                                shortStorySubmittedText = query
                                currentScreen = NavScreen.SHORT_STORY
                            }
                            else -> {
                                librarySearchText = query
                                librarySubmittedText = query
                                currentScreen = NavScreen.LIBRARY
                            }
                        }
                    },
                    onBack = { currentScreen = lastLibraryScreen },
                    onNavigateToViewer = { chapterIndex ->
                        selectedChapterIndex = chapterIndex
                        skippedDetail = false

                        val db = AppDatabase.getDatabase(context)
                        coroutineScope.launch(Dispatchers.IO) {
                            db.novelDao().updateCurrentChapterAndTimestamp(
                                novelId = selectedNovelId,
                                chapterIndex = chapterIndex,
                                currentTime = System.currentTimeMillis()
                            )
                            db.novelDao().markChapterAsRead(
                                novelId = selectedNovelId,
                                chapterIndex = chapterIndex
                            )
                        }
                        currentScreen = NavScreen.VIEWER
                    },
                    onNavigateToEdit = {
                        skippedDetail = false
                        previousScreenForEdit = NavScreen.DETAIL
                        currentScreen = NavScreen.EDIT
                    }
                )
                NavScreen.VIEWER -> ViewerScreen(
                    novelId = selectedNovelId,
                    chapterIndex = selectedChapterIndex,
                    onBack = {
                        // 건너뛰기 여부에 따라 돌아갈 화면 분기 처리
                        if (skippedDetail) currentScreen = lastLibraryScreen
                        else currentScreen = NavScreen.DETAIL
                    },
                    // 수정 창 이동 콜백
                    onNavigateToEdit = { novelId ->
                        selectedNovelId = novelId
                        previousScreenForEdit = NavScreen.VIEWER
                        currentScreen = NavScreen.EDIT
                    }
                )
                NavScreen.EDIT -> NovelEditScreen(
                    novelId = selectedNovelId,
                    onBack = {
                        currentScreen = previousScreenForEdit
                    }
                )

                NavScreen.BACKUP_SETTING -> BackupSettingScreen(
                    onSetupComplete = { path ->
                        coroutineScope.launch {
                            settingsManager.saveBackupConfigured(true) // 설정 완료 저장
                            settingsManager.saveBackupPath(path) // 선택된 경로를 SettingsManager에 저장
                            currentScreen = when (initialScreenStr) {
                                "패러디 서재" -> NavScreen.PARODY
                                "단편/썰 서재" -> NavScreen.SHORT_STORY
                                "작품 추가" -> NavScreen.ADD
                                "설정" -> NavScreen.SETTINGS
                                else -> NavScreen.LIBRARY
                            }
                        }
                    }
                )
            }
        }
    }
}

