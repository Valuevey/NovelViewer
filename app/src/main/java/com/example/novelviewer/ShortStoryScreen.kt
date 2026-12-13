package com.example.novelviewer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.novelviewer.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.foundation.horizontalScroll

import androidx.compose.ui.text.style.TextAlign


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortStoryScreen(
    searchText: String,
    submittedText: String,
    onSearchTextChange: (String) -> Unit,
    onSearchSubmitChange: (String) -> Unit,
    platformFilters: Set<String>,
    statusFilters: Set<String>,
    storyTypeFilters: Set<String>,
    onPlatformFiltersChange: (Set<String>) -> Unit,
    onStatusFiltersChange: (Set<String>) -> Unit,
    onStoryTypeFiltersChange: (Set<String>) -> Unit,
    onNavigateToDetail: (Long) -> Unit,
    onNavigateToViewer: (Long, Int) -> Unit,
    onNavigateToEdit: (Long) -> Unit
) {
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }
    val shortStoryPlatforms by settingsManager.shortStoryPlatformsFlow.collectAsState(initial = emptySet())

    // "전체" + 사용자가 등록한 플랫폼 이름들
    val platformFilterList = listOf("전체") + shortStoryPlatforms.map { it.split("|")[0] }

    val database = remember { AppDatabase.getDatabase(context) }
    val shortStoryItems by database.novelDao().getShortStoriesWithPreview("단편/썰 서재").collectAsState(initial = emptyList())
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

    // 사이드바 및 필터 상태
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var selectedOriginalWork by remember { mutableStateOf("전체보기") }

    // 다중 선택 및 필터 창 노출 상태 변수
    var sortOption by remember { mutableStateOf("최근 읽은 순") }
    var showFilterDialog by remember { mutableStateOf(false) }

    // 확장형 검색바 상태
    var isSearchExpanded by remember { mutableStateOf(false) }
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

    // 원작 목록 추출
    val originalWorks = remember(shortStoryItems) {
        val works = shortStoryItems.map { it.novel.originalWork }.filter { it.isNotBlank() }.distinct().sorted()
        listOf("전체보기") + works
    }

    // 필터링 연산
    val filteredItems = remember(localSubmittedText, selectedOriginalWork, storyTypeFilters, platformFilters, statusFilters, sortOption, shortStoryItems) {
        var result = shortStoryItems

        if(selectedOriginalWork != "전체보기") {
            result = result.filter { it.novel.originalWork == selectedOriginalWork }
        }

        // 연재 종류 필터
        if (storyTypeFilters.isEmpty()) {
            result = emptyList()
        } else if (!storyTypeFilters.contains("전체")) {
            result = result.filter { it.novel.storyType in storyTypeFilters }
        }

        // 플랫폼 필터
        if (platformFilters.isEmpty()) {
            result = emptyList()
        } else if (!platformFilters.contains("전체")) {
            result = result.filter { item ->
                platformFilters.any { filter -> item.novel.platform.contains(filter, ignoreCase = true) }
            }
        }

        // 연재 상황 필터
        if (statusFilters.isEmpty()) {
            result = emptyList()
        } else if (!statusFilters.contains("전체")) {
            result = result.filter { it.novel.status in statusFilters }
        }

        val query = localSubmittedText.trim()
        if(query.isNotEmpty()) {
            result = result.filter { item ->
                item.novel.title.contains(query, ignoreCase = true) || item.novel.author.contains(query, ignoreCase = true)
            }
        }

        when (sortOption) {
            "최근 읽은 순" -> result.sortedByDescending { it.novel.timestamp }
            "등록순" -> result.sortedBy { it.novel.id }
            "제목순" -> result.sortedBy { it.novel.title }
            "안 읽은 작품" -> result.filter { it.novel.currentChapter <= 1 }.sortedByDescending { it.novel.timestamp }
            "관심 작품" -> result.filter { it.novel.isFavorite }.sortedByDescending { it.novel.timestamp }
            else -> result
        }
    }


    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(280.dp),
                drawerContainerColor = surfaceColor
            ) {
                Text(
                    text = "원작 목록",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = onSurfaceColor,
                    modifier = Modifier.padding(24.dp)
                )
                HorizontalDivider(color = dividerColor)

                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(originalWorks, key = { it }) { work ->
                        val isSelected = work == selectedOriginalWork
                        val count = if (work == "전체보기") shortStoryItems.size else shortStoryItems.count { it.novel.originalWork == work }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedOriginalWork = work
                                    coroutineScope.launch { drawerState.close() }
                                }
                                .background(if (isSelected) primaryColor.copy(alpha = 0.1f) else surfaceColor)
                                .padding(horizontal = 24.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = work,
                                fontSize = 16.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) primaryColor else onSurfaceColor
                            )
                            Text(
                                text = count.toString(),
                                fontSize = 14.sp,
                                color = onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().background(surfaceColor)) {
            // 커스텀 상단바 (검색 활장형)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(primaryContainerColor)
                    .padding(horizontal = 16.dp)
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if(!isSearchExpanded) {
                    IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "원작 목록 열기", tint = primaryColor)
                    }
                    Text(
                        text = if(selectedOriginalWork == "전체보기") "단편/썰 서재" else selectedOriginalWork,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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

            // 필터 및 종류 선택 패널
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceColor)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "${filteredItems.size}개", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                Spacer(modifier = Modifier.width(8.dp))

                OutlinedButton(
                    onClick = {
                        isEditMode = !isEditMode
                        if (!isEditMode) selectedNovelIdsForDeletion = emptySet()
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp), // 8.dp -> 12.dp
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if(isEditMode) primaryColor else Color.Transparent
                    ),
                    modifier = Modifier.height(32.dp) // 28.dp -> 32.dp
                ){
                    Text(text = if(isEditMode) "완료" else "편집", fontSize = 12.sp, color = if(isEditMode) surfaceColor else onSurfaceVariant) // 11.sp -> 12.sp
                }

                Spacer(modifier = Modifier.weight(1f))

                // 정렬 드롭다운
                Box {
                    var sortExpanded by remember { mutableStateOf(false) }
                    OutlinedButton(onClick = { sortExpanded = true }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp), modifier = Modifier.height(32.dp)) { // 28.dp -> 32.dp
                        Text("$sortOption ⌵", fontSize = 12.sp, color = onSurfaceVariant) // 11.sp -> 12.sp
                    }
                    DropdownMenu(expanded = sortExpanded, onDismissRequest = { sortExpanded = false }, modifier = Modifier.background(surfaceColor)) {
                        listOf("최근 읽은 순", "등록순", "제목순", "안 읽은 작품", "관심 작품").forEach { option ->
                            DropdownMenuItem(text = { Text(option, fontSize = 12.sp, color = onSurfaceColor) }, onClick = { sortOption = option; sortExpanded = false })
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))

                // 필터 아이콘 버튼 (클릭 시 다이얼로그 호출)
                IconButton(
                    onClick = { showFilterDialog = true },
                    modifier = Modifier.size(32.dp) // 버튼 높이와 맞춤
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.FilterAlt,
                        contentDescription = "필터 열기",
                        tint = onSurfaceVariant
                    )
                }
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
                        Text("${selectedNovelIdsForDeletion.size}개 선택됨", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                        Row {
                            OutlinedButton(
                                onClick = {
                                    selectedNovelIdsForDeletion = emptySet()
                                    isEditMode = false
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = surfaceColor, contentColor = onSurfaceVariant),
                                border = BorderStroke(1.dp, dividerColor)
                            ) { Text("취소", fontSize = 12.sp) }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { if (selectedNovelIdsForDeletion.isNotEmpty()) showDeleteDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = errorColor),
                                modifier = Modifier.height(36.dp)
                            ) { Text("삭제", fontSize = 12.sp, color = onErrorColor) }
                        }
                    }
                }
            }

            if (showFilterDialog) {
                AdvancedFilterDialog(
                    platformOptions = platformFilterList,
                    initialPlatforms = platformFilters,
                    initialStatuses = statusFilters,
                    initialTypes = storyTypeFilters,
                    onDismiss = { showFilterDialog = false },
                    onApply = { platforms, statuses, types ->
                        onPlatformFiltersChange(platforms)
                        onStatusFiltersChange(statuses)
                        onStoryTypeFiltersChange(types)
                        showFilterDialog = false
                    }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredItems, key = { it.novel.id }) { item ->
                    val novel = item.novel
                    ShortStoryCard(
                        item = item,
                        isEditMode = isEditMode,
                        isSelected = selectedNovelIdsForDeletion.contains(novel.id),
                        onClick = {
                            if (isEditMode) {
                                selectedNovelIdsForDeletion = if (selectedNovelIdsForDeletion.contains(novel.id)) {
                                    selectedNovelIdsForDeletion - novel.id
                                } else selectedNovelIdsForDeletion + novel.id
                            } else {
                                // 단편, 썰, 연작 모두 상세 정보 창을 거치지 않고 뷰어로 직행
                                val chapterToOpen = if (novel.currentChapter > 0) novel.currentChapter else 1
                                onNavigateToViewer(novel.id, chapterToOpen)
                            }
                        },
                        onLongClick = {
                            if (!isEditMode) {
                                isEditMode = true
                                selectedNovelIdsForDeletion = setOf(novel.id)
                            }
                        },
                        onEditClick = { onNavigateToEdit(novel.id) },
                        onFavoriteClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                database.novelDao().updateFavorite(novel.id, !novel.isFavorite)
                            }
                        }
                    )
                }
            }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    title = { Text("작품 삭제", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = onSurfaceColor) },
                    text = { Text("선택한 ${selectedNovelIdsForDeletion.size}개의 작품을 삭제하시겠습니까?\n작업은 되돌릴 수 없습니다.", fontSize = 14.sp, color = onSurfaceVariant) },
                    confirmButton = {
                        TextButton(onClick = {
                            val idsToDelete = selectedNovelIdsForDeletion.toList()
                            coroutineScope.launch(Dispatchers.IO) {
                                database.novelDao().deleteNovelsByIds(idsToDelete)
                            }
                            selectedNovelIdsForDeletion = emptySet()
                            isEditMode = false
                            showDeleteDialog = false
                        }) { Text("삭제", color = errorColor) }
                    },
                    dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("취소", color = onSurfaceColor) } },
                    containerColor = surfaceColor
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShortStoryCard(
    item: com.example.novelviewer.data.ShortStoryItemDto,
    isEditMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEditClick: () -> Unit,
    onFavoriteClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val novel = item.novel

    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    val surfaceVariantColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
    val onSurfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val errorColor = androidx.compose.material3.MaterialTheme.colorScheme.error
    val dividerColor = onSurfaceColor.copy(alpha = 0.1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        colors = CardDefaults.cardColors(containerColor = if (isSelected) surfaceVariantColor else surfaceColor),
        shape = RoundedCornerShape(0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // 1. 상단: 분류 뱃지 및 더보기(수정/선택) 메뉴
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 분류 뱃지 색상 및 텍스트 설정
                val (badgeBg, badgeTextCol) = when (novel.storyType) {
                    "단편" -> Color(0xFFE8EAF6) to Color(0xFF1A237E)
                    "썰" -> Color(0xFFFBE9E7) to Color(0xFFBF360C)
                    "연작" -> Color(0xFFE8F5E9) to Color(0xFF1B5E20)
                    else -> Color(0xFFF5F5F5) to Color(0xFF616161)
                }
                val typeText = if (novel.storyType == "연작") "연작(${item.chapterCount ?: 0})" else novel.storyType.ifBlank { "미분류" }

                Box(
                    modifier = Modifier
                        .background(badgeBg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 5.dp, vertical = 0.dp)
                ) {
                    Text(text = typeText, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = badgeTextCol)
                }

                // 우측 메뉴/선택 박스
                if (isEditMode) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(if (isSelected) errorColor else onSurfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "선택", tint = surfaceColor, modifier = Modifier.size(12.dp))
                    }
                } else {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(24.dp).offset(x = 8.dp)
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "더보기", tint = onSurfaceVariant)
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(surfaceColor)
                        ) {
                            DropdownMenuItem(
                                text = { Text("수정", fontSize = 14.sp, color = onSurfaceColor) },
                                onClick = {
                                    menuExpanded = false
                                    onEditClick()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2. 제목
            Text(
                text = novel.title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = onSurfaceColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(0.dp))

            // 3. 작품 정보 (작가 · 글자수 · 연재상황)
            val wordCountStr = java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(novel.wordCount)
            Text(
                text = "${novel.author} · ${wordCountStr}자 · ${novel.status}",
                fontSize = 13.sp,
                color = onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(0.dp))

            // 4. 내용 미리보기 (빈 줄 제거 후 소제목과 본문 내용 병합)
            val contentText = item.firstChapterContent?.trim() ?: "내용이 없습니다."
            val rawPreview = if (novel.subTitle.isNotBlank()) {
                "${novel.subTitle}\n$contentText"
            } else {
                contentText
            }

            // 공백으로만 이루어진 줄이나 연속된 줄바꿈을 필터링하여 하나의 줄바꿈으로 통일
            val previewText = rawPreview.lines().filter { it.isNotBlank() }.joinToString("\n")

            Text(
                text = previewText,
                fontSize = 13.sp,
                color = onSurfaceVariant,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 5. 하단: 태그 리스트 및 관심 작품(하트) 아이콘
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 태그 (가로 스크롤)
                val tags = novel.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .background(surfaceVariantColor, RoundedCornerShape(6.dp))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text("#$tag", fontSize = 12.sp, color = onSurfaceVariant)
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 하트 아이콘
                Icon(
                    imageVector = if (novel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "즐겨찾기",
                    tint = if (novel.isFavorite) errorColor else onSurfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onFavoriteClick() }
                )
            }
        }
        HorizontalDivider(color = dividerColor)
    }
}

// 단편/썰 서재 전용 다중 필터 다이얼로그 컴포넌트 추가
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedFilterDialog(
    platformOptions: List<String>,
    initialPlatforms: Set<String>,
    initialStatuses: Set<String>,
    initialTypes: Set<String>,
    onDismiss: () -> Unit,
    onApply: (Set<String>, Set<String>, Set<String>) -> Unit
) {
    var localPlatforms by remember { mutableStateOf(initialPlatforms) }
    var localStatuses by remember { mutableStateOf(initialStatuses) }
    var localTypes by remember { mutableStateOf(initialTypes) }
    val statusOptions = listOf("전체", "연재중", "완결", "연재중단")
    val typeOptions = listOf("전체", "단편", "썰", "연작")

    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    val onSurfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val primaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = onSurfaceColor.copy(alpha = 0.1f)

    // 통합 토글 로직 ([전체] 체크/해제 시 나머지 항목 연동)
    fun toggleWithAll(currentSet: Set<String>, item: String, allOptions: List<String>): Set<String> {
        return if (item == "전체") {
            if (currentSet.contains("전체")) emptySet() else allOptions.toSet()
        } else {
            val newSet = if (currentSet.contains(item)) currentSet - item - "전체" else currentSet + item
            // '전체'를 제외한 모든 항목이 선택되었는지 확인
            val allExceptAll = allOptions.filter { it != "전체" }.toSet()
            if (newSet.containsAll(allExceptAll)) newSet + "전체" else newSet
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surfaceColor,
        modifier = Modifier.fillMaxWidth(0.9f),
        shape = RoundedCornerShape(12.dp),
        title = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                // 제목은 정중앙에 배치
                Text("필터", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)

                // X 버튼은 우측 상단 끝으로 배치 후 offset으로 기본 여백 무시
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 16.dp, y = (-12).dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "닫기", tint = onSurfaceVariant)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                // 플랫폼 섹션
                Text("플랫폼", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                Spacer(modifier = Modifier.height(8.dp))
                platformOptions.forEach { option ->
                    Row(modifier = Modifier.fillMaxWidth().clickable { localPlatforms = toggleWithAll(localPlatforms, option, platformOptions) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = localPlatforms.contains(option), onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = primaryColor, uncheckedColor = onSurfaceVariant))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(option, fontSize = 14.sp, color = onSurfaceColor)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = dividerColor)

                // 연재 상황 섹션
                Text("연재 상황", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                Spacer(modifier = Modifier.height(8.dp))
                statusOptions.forEach { option ->
                    Row(modifier = Modifier.fillMaxWidth().clickable { localStatuses = toggleWithAll(localStatuses, option, statusOptions) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = localStatuses.contains(option), onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = primaryColor, uncheckedColor = onSurfaceVariant))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(option, fontSize = 14.sp, color = onSurfaceColor)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = dividerColor)

                // 연재 종류 섹션
                Text("연재 종류", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                Spacer(modifier = Modifier.height(8.dp))
                typeOptions.forEach { option ->
                    Row(modifier = Modifier.fillMaxWidth().clickable { localTypes = toggleWithAll(localTypes, option, typeOptions) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = localTypes.contains(option), onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = primaryColor, uncheckedColor = onSurfaceVariant))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(option, fontSize = 14.sp, color = onSurfaceColor)
                    }
                }
            }
        },
        confirmButton = {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        // 초기화 버튼 클릭 시 모든 항목 다시 체크
                        localPlatforms = platformOptions.toSet()
                        localStatuses = statusOptions.toSet()
                        localTypes = typeOptions.toSet()
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    border = BorderStroke(1.dp, dividerColor),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("초기화", color = onSurfaceVariant) }

                Button(
                    onClick = { onApply(localPlatforms, localStatuses, localTypes) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("적용하기", color = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary) }
            }
        }
    )
}