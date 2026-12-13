package com.example.novelviewer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.novelviewer.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ArrowBack


@Composable         // 이 함수가 화면 UI를 그리는 함수임을 컴파일러에 알려주는 필수 어노테이션
fun LibraryScreen(
    searchText: String,
    submittedText: String,
    onSearchTextChange: (String) -> Unit,
    onSearchSubmitChange: (String) -> Unit,
    platformFilters: Set<String>,
    statusFilters: Set<String>,
    onPlatformFiltersChange: (Set<String>) -> Unit,
    onStatusFiltersChange: (Set<String>) -> Unit,
    sortOption: String,
    onSortOptionChange: (String) -> Unit,
    onNavigateToDetail: (Long) -> Unit,
    onNavigateToViewer: (Long, Int) -> Unit
){
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }
    val libraryPlatforms by settingsManager.libraryPlatformsFlow.collectAsState(initial = emptySet())

    // "전체" + 사용자가 등록한 플랫폼 이름들
    val platformFilterList = listOf("전체") + libraryPlatforms.map { it.split("|")[0] }

    val database = remember { AppDatabase.getDatabase(context) }
    val novelEntities by database.novelDao().getNovelsByCategory("내 서재").collectAsState(initial = emptyList())
    val coroutineScope = rememberCoroutineScope()


    var localSearchText by remember(searchText) { mutableStateOf(searchText) }
    var localSubmittedText by remember(submittedText) { mutableStateOf(submittedText) }

    // 편집 모드 및 삭제 선택 상자 관리 변수
    var isEditMode by remember { mutableStateOf(false) }
    var selectedNovelIdsForDeletion by remember { mutableStateOf(setOf<Long>()) }

    BackHandler(enabled = isEditMode) {
        isEditMode = false
        selectedNovelIdsForDeletion = emptySet()
    }

    // 삭제 경고 창 표시 상태 변수
    var showDeleteDialog by remember { mutableStateOf(false) }

    var isSearchExpanded by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var sortExpanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    // 테마 연동 색상 변수
    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    val primaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val onSurfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceVariantColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
    val errorColor = androidx.compose.material3.MaterialTheme.colorScheme.error
    val onErrorColor = androidx.compose.material3.MaterialTheme.colorScheme.onError
    val dividerColor = onSurfaceColor.copy(alpha = 0.1f)
    val primaryContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer

    // 2. 연관 검색어(자동완성) 리스트 연산 (입력 중인 searchText 기준)
    val suggestions = remember(localSearchText, novelEntities) {
        val query = localSearchText.trim()
        if(query.isEmpty()) {
            emptyList()
        } else {
            novelEntities.filter { novel ->
                when {
                    query.startsWith("@") -> {
                        val target = query.drop(1).trim()
                        target.isNotEmpty() && novel.author.contains(target, ignoreCase = true)
                    }
                    query.startsWith("#") -> {
                        val target = query.drop(1).trim()
                        target.isNotEmpty() && novel.tags.contains(target, ignoreCase = true)
                    }
                    query.startsWith("!") -> {
                        val target = query.drop(1).trim()
                        target.isNotEmpty() && novel.genre.contains(target, ignoreCase = true)
                    }
                    else -> novel.title.contains(query, ignoreCase = true)
                }
            }.map { it.title }.distinct().take(5)
        }
    }

    // 3. 다중 조건 필터링 및 정렬 연산 (확정된 submittedText 기준)
    val filteredEntities = remember(localSubmittedText, platformFilters, statusFilters, sortOption, novelEntities) {
        var result = novelEntities

        // 검색 필터 적용
        val query = localSubmittedText.trim()
        if (query.isNotEmpty()) {
            result = result.filter { novel ->
                when {
                    query.startsWith("@") -> {
                        val target = query.drop(1).trim()
                        target.isNotEmpty() && novel.author.contains(target, ignoreCase = true)
                    }
                    query.startsWith("#") -> {
                        val target = query.drop(1).trim()
                        target.isNotEmpty() && novel.tags.contains(target, ignoreCase = true)
                    }
                    query.startsWith("!") -> {
                        val target = query.drop(1).trim()
                        target.isNotEmpty() && novel.genre.contains(target, ignoreCase = true)
                    }
                    else -> novel.title.contains(query, ignoreCase = true)
                }
            }
        }

        // 플랫폼 필터
        if (platformFilters.isEmpty()) {
            result = emptyList()
        } else if (!platformFilters.contains("전체")) {
            result = result.filter { novel ->
                platformFilters.any { filter -> novel.platform.contains(filter, ignoreCase = true) }
            }
        }

        // 연재 상황 필터
        if (statusFilters.isEmpty()) {
            result = emptyList()
        } else if (!statusFilters.contains("전체")) {
            result = result.filter { it.status in statusFilters }
        }

        // 정렬 연산
        when (sortOption) {
            "최근 읽은 순" -> result.sortedByDescending { it.timestamp }
            "등록순" -> result.sortedBy { it.id }
            "제목순" -> result.sortedBy { it.title }
            "안 읽은 작품" -> result.filter { it.currentChapter <= 1 }.sortedByDescending { it.timestamp }
            "관심 작품" -> result.filter { it.isFavorite }.sortedByDescending { it.timestamp }
            else -> result
        }
    }

    val novelItems = filteredEntities.map { entity ->
        NovelItem(
            id = entity.id,
            title = entity.title,
            authorInfo = entity.author,
            genre = entity.genre,
            coverImagePath = entity.coverImagePath,
            platformLabel = entity.platform,
            currentChapter = entity.currentChapter,
            status = entity.status,
            timestamp = entity.timestamp,
            isFavorite = entity.isFavorite
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(surfaceColor)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(primaryContainerColor)
                .padding(horizontal = 16.dp)
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isSearchExpanded) {
                // 기능 없는 메뉴 버튼 추가
                IconButton(onClick = { }) {
                    Icon(Icons.Default.Menu, contentDescription = "메뉴", tint = primaryColor)
                }
                Text(
                    text = "내 서재",
                    fontSize = 24.sp, // 글자 크기 확대
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    modifier = Modifier.weight(1f).padding(start = 8.dp)
                )
                IconButton(onClick = { isSearchExpanded = true }) {
                    Icon(Icons.Default.Search, contentDescription = "검색", tint = primaryColor)
                }
            } else {
                // 좌측 뒤로가기(검색종료) 버튼
                IconButton(
                    onClick = {
                        isSearchExpanded = false
                        localSearchText = ""
                        onSearchTextChange("")
                        onSearchSubmitChange("")
                        focusManager.clearFocus()
                    },
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "검색 닫기", tint = primaryColor)
                }

                // 검색창
                OutlinedTextField(
                    value = localSearchText,
                    onValueChange = {
                        localSearchText = it
                        onSearchTextChange(it)
                    },
                    placeholder = { Text("제목, @작가, #태그, !장르", fontSize = 12.sp) },
                    modifier = Modifier
                        .fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = surfaceVariantColor,
                        unfocusedContainerColor = surfaceVariantColor,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = onSurfaceColor,
                        unfocusedTextColor = onSurfaceColor
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        onSearchSubmitChange(localSearchText)
                        focusManager.clearFocus()
                    }),
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = "검색 아이콘", tint = onSurfaceVariant)
                    },
                    trailingIcon = {
                        if(localSearchText.isNotEmpty()) {
                            // X 아이콘: 텍스트 지우기 역할
                            IconButton(onClick = {
                                localSearchText = ""
                                onSearchTextChange("")
                                onSearchSubmitChange("")
                            }) {
                                Icon(Icons.Default.Clear, contentDescription = "지우기", tint = onSurfaceVariant)
                            }
                        }
                    }
                )
            }
        }

        // 상단 조작 패널 (편집, 정렬, 필터)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(surfaceColor)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "${novelItems.size}개", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryColor)
            Spacer(modifier = Modifier.width(8.dp))

            OutlinedButton(
                onClick = {
                    isEditMode = !isEditMode
                    if (!isEditMode) selectedNovelIdsForDeletion = emptySet()
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if(isEditMode) primaryColor else Color.Transparent
                ),
                modifier = Modifier.height(32.dp)
            ){
                Text(text = if(isEditMode) "완료" else "편집", fontSize = 12.sp, color = if(isEditMode) surfaceColor else onSurfaceVariant)
            }

            Spacer(modifier = Modifier.weight(1f))

            Box {
                OutlinedButton(onClick = { sortExpanded = true }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp), modifier = Modifier.height(32.dp)) {
                    Text("$sortOption ⌵", fontSize = 12.sp, color = onSurfaceVariant)
                }
                DropdownMenu(expanded = sortExpanded, onDismissRequest = { sortExpanded = false }, modifier = Modifier.background(surfaceColor)) {
                    listOf("최근 읽은 순", "등록순", "제목순", "안 읽은 작품", "관심 작품").forEach { option ->
                        DropdownMenuItem(text = { Text(option, fontSize = 12.sp, color = onSurfaceColor) }, onClick = { onSortOptionChange(option); sortExpanded = false })
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = { showFilterDialog = true },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FilterAlt,
                    contentDescription = "필터 열기",
                    tint = onSurfaceVariant
                )
            }
        }

        if (showFilterDialog) {
            AdvancedFilterDialog(
                platformOptions = platformFilterList,
                showStoryType = false, // 내 서재는 연재 종류 필터 제외
                initialPlatforms = platformFilters,
                initialStatuses = statusFilters,
                onDismiss = { showFilterDialog = false },
                onApply = { platforms, statuses, _ ->
                    onPlatformFiltersChange(platforms)
                    onStatusFiltersChange(statuses)
                    showFilterDialog = false
                }
            )
        }
        //편집 모드일 때 하단에 삭제 실행 바 노출
        if (isEditMode) {
            Surface(
                color = surfaceVariantColor,
                modifier = Modifier.fillMaxWidth()
            ){
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedNovelIdsForDeletion.size}개 선택됨",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )

                    // 취소 버튼과 삭제 버튼을 묶는 가로 Row
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // 취소 버튼
                        OutlinedButton(
                            onClick = {
                                selectedNovelIdsForDeletion = emptySet()    //선택 초기화
                                isEditMode = false
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = surfaceColor,
                                contentColor = onSurfaceVariant
                            ),
                            border = BorderStroke(1.dp, dividerColor)
                        ) {
                            Text("취소", fontSize = 12.sp)
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = {
                                // 삭제 로직을 바로 실행하지 않고 경고 창 상태를 켬
                                if (selectedNovelIdsForDeletion.isNotEmpty()) {
                                    showDeleteDialog = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = errorColor),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("삭제", fontSize = 12.sp, color = onErrorColor)
                        }
                    }
                }
            }
        }

        // 삭제 확인 경고 창
        if(showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text(text = "작품 삭제", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = onSurfaceColor) },
                text = { Text(text = "선택한 ${selectedNovelIdsForDeletion.size}개의 작품을 삭제하시겠습니까?\n작업은 되돌릴 수 없습니다.", fontSize = 14.sp, color = onSurfaceVariant) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val idsToDelete = selectedNovelIdsForDeletion.toList()
                            coroutineScope.launch(Dispatchers.IO) {
                                database.novelDao().deleteNovelsByIds(idsToDelete)
                            }
                            selectedNovelIdsForDeletion = emptySet()
                            isEditMode = false
                            showDeleteDialog = false
                        }
                    ) {
                        Text("삭제", color = errorColor)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {showDeleteDialog = false }) {
                        Text("취소", color = onSurfaceColor)
                    }
                },
                containerColor = surfaceColor
            )
        }

        NovelListArea(
            novels = novelItems,
            isEditMode = isEditMode,
            selectedIds = selectedNovelIdsForDeletion,
            onNovelClick = { novelId ->
                if(isEditMode) {
                    selectedNovelIdsForDeletion = if(selectedNovelIdsForDeletion.contains(novelId)) {
                        selectedNovelIdsForDeletion - novelId
                    } else {
                        selectedNovelIdsForDeletion + novelId
                    }
                } else {
                    onNavigateToDetail(novelId)
                }
            },
            onNovelLongClick = { novelId ->
                if(!isEditMode) {
                    isEditMode = true
                    selectedNovelIdsForDeletion = setOf(novelId)
                }
            },
            // 이어보기 동작 처리
            onContinueReading = { novelId, chapterIndex ->
                if(!isEditMode) onNavigateToViewer(novelId, chapterIndex)
            }
        )
    }
}