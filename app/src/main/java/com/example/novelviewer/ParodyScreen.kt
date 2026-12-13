package com.example.novelviewer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.novelviewer.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.filled.ArrowBack
import androidx.activity.compose.BackHandler


@Composable
fun ParodyScreen(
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
) {
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }
    val parodyPlatforms by settingsManager.parodyPlatformsFlow.collectAsState(initial = emptySet())

    // "전체" + 사용자가 등록한 플랫폼 이름들
    val platformFilterList = listOf("전체") + parodyPlatforms.map { it.split("|")[0] }

    val database = remember { AppDatabase.getDatabase(context) }
    // "패러디 서재" 카테고리로 필터링하여 DB에서 호출
    val novelEntities by database.novelDao().getNovelsByCategory("패러디 서재").collectAsState(initial = emptyList())
    val coroutineScope = rememberCoroutineScope()

    var localSearchText by remember(searchText) { mutableStateOf(searchText) }
    var localSubmittedText by remember(submittedText) { mutableStateOf(submittedText) }

    var isEditMode by remember { mutableStateOf(false) }
    var selectedNovelIdsForDeletion by remember { mutableStateOf(setOf<Long>()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = isEditMode) {
        isEditMode = false
        selectedNovelIdsForDeletion = emptySet()
    }

    // 새 UI용 상태 변수 추가
    var isSearchExpanded by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var sortExpanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    val primaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val onSurfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceVariantColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
    val errorColor = androidx.compose.material3.MaterialTheme.colorScheme.error
    val onErrorColor = androidx.compose.material3.MaterialTheme.colorScheme.onError
    val dividerColor = onSurfaceColor.copy(alpha = 0.1f)
    val primaryContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer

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

    val filteredEntities = remember(localSubmittedText, platformFilters, statusFilters, sortOption, novelEntities) {
        var result = novelEntities

        val query = localSubmittedText.trim()
        if(query.isNotEmpty()) {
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
        // 커스텀 상단바
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(primaryContainerColor)
                .padding(horizontal = 16.dp)
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isSearchExpanded) {
                IconButton(onClick = { }) {
                    Icon(Icons.Default.Menu, contentDescription = "메뉴", tint = primaryColor)
                }
                Text(
                    text = "패러디 서재",
                    fontSize = 24.sp,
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
                showStoryType = false, // 패러디 서재는 연재 종류 필터 제외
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

        if (isEditMode) {
            Surface(
                color = surfaceVariantColor,
                modifier = Modifier.fillMaxWidth()
            ) {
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

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                selectedNovelIdsForDeletion = emptySet()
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
            onContinueReading = { novelId, chapterIndex ->
                if(!isEditMode) onNavigateToViewer(novelId, chapterIndex)
            }
        )
    }
}