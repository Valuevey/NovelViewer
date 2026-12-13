package com.example.novelviewer


import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.novelviewer.data.AppDatabase
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.BoxWithConstraints
import kotlinx.coroutines.withContext
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ViewerScreen(novelId: Long, chapterIndex: Int, onBack: () -> Unit, onNavigateToEdit: (Long) -> Unit) {
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }

    // 현재 보고 있는 작품 ID 상태 (목차에서 다른 단편으로 이동 시 업데이트 됨)
    var currentNovelId by remember(novelId) { mutableStateOf(novelId) }

    // DB 데이터 상태(실제 연동 시 사용)
    val novelEntity by database.novelDao().getNovelById(currentNovelId).collectAsState(initial = null)

    // 단편/썰 서재 작가 연동을 위한 전체 소설 목록 로드 (단편/썰 서재일 때만 구독하여 불필요한 리컴포지션 방지)
    val isShortStoryCategory = novelEntity?.category == "단편/썰 서재"
    val allLibraryNovels by (if (isShortStoryCategory) database.novelDao().getNovelsByCategory("단편/썰 서재") else kotlinx.coroutines.flow.flowOf(emptyList()))
        .collectAsState(initial = emptyList())

    // 청크 리스트를 가져와 현재 회차 데이터 추출
    val textChunks by database.novelDao().getTextChunksFlowByNovelId(currentNovelId)
        .collectAsState(initial = emptyList())

    // 현재 보고 있는 회차 번호를 내부 상태로 관리(최초 진입 시 chapterIndex로 초기화)
    var currentChapterIndex by remember(chapterIndex) { mutableStateOf(chapterIndex) }
    val currentChunk = textChunks.find { it.chapterIndex == currentChapterIndex }

    // DB에서 메모 데이터 수집
    val allMemos by database.novelDao().getAllMemosByNovelId(novelId).collectAsState(initial = emptyList())
    val chapterMemos by database.novelDao().getMemosByChapter(novelId, currentChapterIndex).collectAsState(initial = emptyList())

    // UI 토글 상태(상/하단 툴바 표시 여부)
    var isOverlayVisible by remember { mutableStateOf(false) }
    var isSettingsVisible by remember { mutableStateOf(false) }
    var isTocVisible by remember { mutableStateOf(false) }
    var isMemoVisible by remember { mutableStateOf(false) }

    // 화면 설정 상태 변수
    var brightness by remember { mutableStateOf(50f) }
    var scrollMode by remember { mutableStateOf("↕ 스크롤") }
    var margin by remember { mutableStateOf("보통") }
    var pageEffect by remember { mutableStateOf("없음") }
    var touchArea by remember { mutableStateOf("좌/우") }

    // 글자 설정 상태 변수
    var fontSize by remember { mutableStateOf(16) }
    var fontStyle by remember { mutableStateOf("맑은고딕") }
    var lineHeight by remember { mutableStateOf(4) }

    // 배경 설정 상태 변수
    var textTheme by remember { mutableStateOf("흰색") }
    var hideCover by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    // 페이저 상태 변수
    var pageCount by remember { mutableStateOf(1) }
    val pagerState = rememberPagerState(pageCount = { pageCount })

    val coroutineScope = rememberCoroutineScope()
    val activity = context as? android.app.Activity

    // 테마 연동 색상 변수 추가
    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    val onSurfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val primaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = onSurfaceColor.copy(alpha = 0.1f)

    // 밝기 값이 변경될 때마다 실제 기기 화면 밝기 조절
    LaunchedEffect(brightness) {
        activity?.window?.attributes = activity?.window?.attributes?.apply {
            //0.0 ~ 0.1 사이의 값으로 변환. (0.01 미만은 화면 꺼질 수 있어서 방지)
            screenBrightness = (brightness / 100f).coerceAtLeast(0.01f)
        }
    }

    // 테마에 따른 배경색과 글자색 동적 할당
    val (themeBgColor, themeTextColor) = when (textTheme) {
        "베이지" -> Color(0xFFEFE7D7) to Color(0xFF222222)
        "세이지 그린" -> Color(0xFFDDE6D5) to Color(0xFF222222)
        "회색" -> Color.LightGray to Color.Black
        "검은색" -> Color.Black to Color.LightGray
        else -> Color.White to Color(0xFF222222) // 흰색 기본값
    }

    // DB데이터가 없을 경우를 대비한 기본값 처리
    val chapterTitleText = currentChunk?.chapterTitle ?: "제목 없음"
    val contentText = currentChunk?.content ?: "내용을 불러오는 중입니다..."

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(themeBgColor)
    ) {
        // 1. 본문 영역
        ViewerContentArea(
            title = novelEntity?.title ?: "로딩중...",
            chapterTitle = chapterTitleText,
            textContent = contentText,
            pointColor = primaryColor, // 테마 포인트 컬러로 연동
            currentChapterIndex = currentChapterIndex,
            category = novelEntity?.category ?: "",
            author = novelEntity?.author ?: "",
            subTitle = novelEntity?.subTitle ?: "",
            storyType = novelEntity?.storyType ?: "",
            wordCount = novelEntity?.wordCount ?: 0,
            platform = novelEntity?.platform ?: "",
            scrollState = scrollState,
            margin = margin,    //여백 설정값 전달
            fontSize = fontSize,
            fontStyle = fontStyle,
            lineHeight = lineHeight,
            textColor = themeTextColor,
            // 단편/썰 서재면 무조건 hideCover를 true로 강제
            hideCover = if (novelEntity?.category == "단편/썰 서재") true else hideCover,
            coverImagePath = novelEntity?.coverImagePath,
            scrollMode = scrollMode,
            pageEffect = pageEffect,
            touchArea = touchArea,
            pagerState = pagerState,
            onPageCountUpdate = { pageCount = it },
            onClick = {
                if (isOverlayVisible) {
                    isOverlayVisible = false
                    isSettingsVisible = false
                } else {
                    isOverlayVisible = true
                }
            }
        )

        // 2. 상단 툴바 오버레이
        AnimatedVisibility(
            visible = isOverlayVisible,
            enter = slideInVertically(initialOffsetY = { -it }),
            exit = slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ViewerTopBar(
                    title = novelEntity?.title ?: "작품명",
                    chapterTitle = chapterTitleText,
                    isBookmarked = currentChunk?.isBookmarked ?: false,
                    isFavorite = novelEntity?.isFavorite ?: false,
                    category = novelEntity?.category ?: "",
                    onBack = {
                        //뒤로가기 시 밝기를 시스템 기본값으로 본구
                        activity?.window?.attributes = activity?.window?.attributes?.apply { screenBrightness = -1f }
                        onBack()
                    },
                    onSettingsClick = { isSettingsVisible = !isSettingsVisible },
                    onBookmarkClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            val currentState = currentChunk?.isBookmarked ?: false
                            database.novelDao().updateBookmarkState(currentNovelId, currentChapterIndex, !currentState)
                        }
                    },
                    onFavoriteClick = { // 하트 클릭 시 DB 업데이트
                        coroutineScope.launch(Dispatchers.IO) {
                            val currentFav = novelEntity?.isFavorite ?: false
                            database.novelDao().updateFavorite(currentNovelId, !currentFav)
                        }
                    },
                    onEditClick = { onNavigateToEdit(currentNovelId) },
                    pointColor = primaryColor, // 테마 포인트 컬러로 연동
                    surfaceColor = surfaceColor, // 테마 표면 컬러 연동
                    onSurfaceColor = onSurfaceColor,
                    onSurfaceVariant = onSurfaceVariant
                )

                //설정 창 패널 표시
                if (isSettingsVisible) {
                    Divider(color = dividerColor, thickness = 1.dp) // 상단바와 설정창 사이 구분선
                    // 끌어올린 상태 변수들을 패널에 파라미터로 전달
                    ViewerSettingsPanel(
                        pointColor = primaryColor,
                        surfaceColor = surfaceColor,
                        onSurfaceColor = onSurfaceColor,
                        onSurfaceVariant = onSurfaceVariant,
                        dividerColor = dividerColor,
                        brightness = brightness,
                        onBrightnessChange = { brightness = it },
                        scrollMode = scrollMode,
                        onScrollModeChange = { scrollMode = it },
                        margin = margin,
                        onMarginChange = { margin = it },
                        pageEffect = pageEffect,
                        onPageEffectChange = { pageEffect = it },
                        touchArea = touchArea,
                        onTouchAreaChange = { touchArea = it },
                        fontSize = fontSize,
                        onFontSizeChange = { fontSize = it },
                        fontStyle = fontStyle,
                        onFontStyleChange = { fontStyle = it },
                        lineHeight = lineHeight,
                        onLineHeightChange = { lineHeight = it },
                        textTheme = textTheme,
                        onTextThemeChange = { textTheme = it },
                        hideCover = hideCover,
                        onHideCoverChange = { hideCover = it }
                    )
                    Divider(color = dividerColor, thickness = 2.dp)
                }
            }
        }

        // 3. 하단 툴바 오버레이
        AnimatedVisibility(
            visible = isOverlayVisible && !isSettingsVisible,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            ViewerBottomBar(
                pointColor = primaryColor,
                surfaceColor = surfaceColor,
                dividerColor = dividerColor,
                scrollState = scrollState,
                coroutineScope = coroutineScope,
                scrollMode = scrollMode,
                pagerState = pagerState,
                pageCount = pageCount,
                onTocClick = { isTocVisible = true },
                onMemoClick = { isMemoVisible = true },
                onPreviousClick = {
                    if (currentChapterIndex > 1) {
                        currentChapterIndex--
                    } else {
                        Toast.makeText(context, "첫 회차입니다.", Toast.LENGTH_SHORT).show()
                    }
                },
                onNextClick = {
                    if (currentChapterIndex < textChunks.size) {
                        currentChapterIndex++
                    } else {
                        Toast.makeText(context, "마지막 회차입니다.", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        // 4. 목차 패널(좌측에서 팝업)
        if(isTocVisible){
            val isAggregatedMode = novelEntity?.category == "단편/썰 서재" && (novelEntity?.storyType == "단편" || novelEntity?.storyType == "썰")

            // 단편/썰일 경우 같은 작가의 다른 작품들을 가져와 Triple(고유ID, 출력번호, 제목) 리스트로 구성
            // remember로 감싸서 패널이 열려있는 동안 부모 리컴포지션마다 재연산되는 것을 방지
            val tocItems = remember(isAggregatedMode, allLibraryNovels, textChunks, novelEntity?.author) {
                if (isAggregatedMode) {
                    val authorWorks = allLibraryNovels.filter {
                        it.author == novelEntity?.author && (it.storyType == "단편" || it.storyType == "썰")
                    }.sortedBy { it.id }
                    authorWorks.mapIndexed { index, work ->
                        Triple(work.id, index + 1, work.title)
                    }
                } else {
                    // 기존 연작이나 다른 서재일 경우는 회차 리스트 구성
                    textChunks.map { Triple(it.chapterIndex.toLong(), it.chapterIndex, it.chapterTitle ?: "제목 없음") }
                }
            }

            val currentItemId = if(isAggregatedMode) currentNovelId else currentChapterIndex.toLong()

            TocPanel(
                category = novelEntity?.category ?: "",
                genre = novelEntity?.genre ?: "",
                storyType = novelEntity?.storyType ?: "",
                novelTitle = novelEntity?.title ?: "작품명",
                authorName = novelEntity?.author ?: "작가 미상",
                novelDesc = novelEntity?.description ?: "작품 소개 없음",
                coverImagePath = novelEntity?.coverImagePath,
                chapterList = tocItems,
                currentItemId = currentItemId,
                pointColor = primaryColor,
                surfaceColor = surfaceColor,
                onSurfaceColor = onSurfaceColor,
                onSurfaceVariant = onSurfaceVariant,
                dividerColor = dividerColor,
                onItemSelect = { selectedId ->
                    if (isAggregatedMode) {
                        currentNovelId = selectedId // 작품 통째로 변경
                        currentChapterIndex = 1
                    } else {
                        currentChapterIndex = selectedId.toInt() // 기존 회차 이동
                    }
                    isTocVisible = false
                },
                onClose = { isTocVisible = false },
                onNavigateToDetail = onBack
            )
        }

        // 5. 메모 패널(우측에서 팝업)
        if(isMemoVisible) {
            val chapterList = remember(textChunks) { textChunks.map{ it.chapterIndex to (it.chapterTitle ?: "제목 없음") } }

            MemoPanel(
                chapterList = chapterList,
                currentChapterIndex = currentChapterIndex,
                pointColor = primaryColor,
                surfaceColor = surfaceColor,
                onSurfaceColor = onSurfaceColor,
                onSurfaceVariant = onSurfaceVariant,
                dividerColor = dividerColor,
                allMemos = allMemos,
                chapterMemos = chapterMemos,
                onSaveMemo = { memoContent ->
                    coroutineScope.launch(Dispatchers.IO) {
                        database.novelDao().insertMemo(
                            com.example.novelviewer.data.MemoEntity(
                                novelId = novelId,
                                chapterIndex = currentChapterIndex,
                                content = memoContent
                            )
                        )
                    }
                },
                onUpdateMemo = { memoId, newContent ->
                    coroutineScope.launch(Dispatchers.IO) {
                        database.novelDao().updateMemoContent(memoId, newContent)
                    }
                },
                onDeleteMemo = { memoId ->
                    coroutineScope.launch(Dispatchers.IO) {
                        database.novelDao().deleteMemoById(memoId)
                    }
                },
                onClose = { isMemoVisible = false }     //바깥 영역이나 닫기 버튼 터치 시
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerSettingsPanel(
    pointColor: Color,
    surfaceColor: Color,
    onSurfaceColor: Color,
    onSurfaceVariant: Color,
    dividerColor: Color,
    brightness: Float,
    onBrightnessChange: (Float) -> Unit,
    scrollMode: String,
    onScrollModeChange: (String) -> Unit,
    margin: String,
    onMarginChange: (String) -> Unit,
    pageEffect: String,
    onPageEffectChange: (String) -> Unit,
    touchArea: String,
    onTouchAreaChange: (String) -> Unit,
    fontSize: Int,
    onFontSizeChange: (Int) -> Unit,
    fontStyle: String,
    onFontStyleChange: (String) -> Unit,
    lineHeight: Int,
    onLineHeightChange: (Int) -> Unit,
    textTheme: String,
    onTextThemeChange: (String) -> Unit,
    hideCover: Boolean,
    onHideCoverChange: (Boolean) -> Unit
){
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // 우측 스크롤 위치에 따라 좌측 메뉴 하이라이트 동기화
    val currentSection by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    val menuItems = listOf("화면 설정", "글자 설정", "배경 설정")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(380.dp)
            .background(surfaceColor)
    ){
        //좌측 메뉴 탭
        Column(
            modifier = Modifier
                .weight(0.25f)
                .fillMaxHeight()
                .background(surfaceColor) // 테마 연동
        ){
            menuItems.forEachIndexed { index, title ->
                val isSelected = currentSection == index
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSelected) pointColor.copy(alpha = 0.1f) else Color.Transparent)
                        .clickable {
                            coroutineScope.launch {
                                listState.animateScrollToItem(index)
                            }
                        }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ){
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) pointColor else onSurfaceVariant
                    )
                }
            }
        }

        Divider(modifier = Modifier.width(1.dp).fillMaxHeight(), color = dividerColor)

        //우측 영역
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(0.75f)
                .fillMaxHeight()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 200.dp)
        ){
            // 1. 화면 설정
            item{
                SettingsSectionTitle("화면 설정", onSurfaceColor)

                Text("밝기", fontSize = 12.sp, color = onSurfaceVariant, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.WbSunny, contentDescription = "밝기 낮춤", tint = onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Slider(
                        value = brightness,
                        onValueChange = onBrightnessChange,
                        valueRange = 1f..100f,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = pointColor,
                            activeTrackColor = pointColor,
                            inactiveTrackColor = dividerColor
                        )
                    )
                    Icon(Icons.Default.DarkMode, contentDescription = "밝기 높임", tint = onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Text("${brightness.toInt()}%", fontSize = 12.sp, color = onSurfaceColor, modifier = Modifier.padding(start = 8.dp))
                }
                Spacer(modifier = Modifier.height(16.dp))

                SettingOptionGroup("넘김방식", listOf("↔ 페이지", "↕ 스크롤"), scrollMode, pointColor, surfaceColor, onSurfaceColor, onSurfaceVariant, dividerColor, onOptionSelect = onScrollModeChange)
                SettingOptionGroup("화면 양쪽 여백", listOf("좁게", "보통", "넓게"), margin, pointColor, surfaceColor, onSurfaceColor, onSurfaceVariant, dividerColor, onOptionSelect = onMarginChange)
                SettingOptionGroup("페이지 넘김 효과", listOf("없음", "슬라이드", "페이드"), pageEffect, pointColor, surfaceColor, onSurfaceColor, onSurfaceVariant, dividerColor, onOptionSelect = onPageEffectChange)
                SettingOptionGroup(
                    title = "터치 영역",
                    options = listOf("좌/우", "상/하"),
                    selectedOption = touchArea,
                    pointColor = pointColor,
                    surfaceColor = surfaceColor,
                    onSurfaceColor = onSurfaceColor,
                    onSurfaceVariant = onSurfaceVariant,
                    dividerColor = dividerColor,
                    enabled = (scrollMode == "↔ 페이지"), // 페이저 모드일 때만 활성화
                    onOptionSelect = onTouchAreaChange
                )
                Spacer(modifier = Modifier.height(32.dp))
            }

            // 2. 글자 설정
            item {
                SettingsSectionTitle("글자 설정", onSurfaceColor)
                SettingNumberAdjust("글자 크기",
                    value = fontSize,
                    max = 25,
                    surfaceColor = surfaceColor,
                    onSurfaceColor = onSurfaceColor,
                    onSurfaceVariant = onSurfaceVariant,
                    dividerColor = dividerColor,
                    onValueChange = onFontSizeChange,
                    onDecrease = { if (fontSize > 10) onFontSizeChange(fontSize - 1) },
                    onIncrease = { if (fontSize < 25) onFontSizeChange(fontSize + 1) }
                )
                Spacer(modifier = Modifier.height(16.dp))
                SettingOptionGroup("글꼴", listOf("맑은고딕", "나눔고딕", "바탕체", "돋움", "굴림"), fontStyle, pointColor, surfaceColor, onSurfaceColor, onSurfaceVariant, dividerColor, onOptionSelect = onFontStyleChange)
                Spacer(modifier = Modifier.height(16.dp))
                SettingNumberAdjust("줄 간격",
                    value = lineHeight,
                    max = 7,
                    surfaceColor = surfaceColor,
                    onSurfaceColor = onSurfaceColor,
                    onSurfaceVariant = onSurfaceVariant,
                    dividerColor = dividerColor,
                    onValueChange = onLineHeightChange,
                    onDecrease = { if (lineHeight > 1) onLineHeightChange(lineHeight - 1) },
                    onIncrease = { if (lineHeight < 7) onLineHeightChange(lineHeight + 1) }
                )
                Spacer(modifier = Modifier.height(32.dp))
            }

            // 3. 배경 설정
            item {
                SettingsSectionTitle("배경 설정", onSurfaceColor)
                Text("테마", fontSize = 12.sp, color = onSurfaceVariant, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val themes = listOf(
                        "흰색" to Color.White,
                        "베이지" to Color(0xFFEFE7D7),
                        "세이지 그린" to Color(0xFFDDE6D5),
                        "회색" to Color.LightGray,
                        "검은색" to Color.Black
                    )
                    themes.forEach { (themeName, color) ->
                        val isSelected = textTheme == themeName
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) pointColor else Color.LightGray,
                                    shape = CircleShape
                                )
                                .clickable { onTextThemeChange(themeName) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("첫장 표지 숨기기", fontSize = 14.sp, color = onSurfaceColor)
                    Switch(
                        checked = hideCover,
                        onCheckedChange = onHideCoverChange,
                        colors = SwitchDefaults.colors(checkedThumbColor = surfaceColor, checkedTrackColor = pointColor)
                    )
                }
                Spacer(modifier = Modifier.height(32.dp)) // 하단 여유 공간
            }

            //4. 초기화 버튼 영역 추가
            item {
                Divider(modifier = Modifier.fillMaxWidth(), color = dividerColor)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            // 모든 상태 변수를 처음 기본값으로 초기화
                            onBrightnessChange(50f)
                            onScrollModeChange("↕ 스크롤")
                            onMarginChange("보통")
                            onPageEffectChange("없음")
                            onTouchAreaChange("좌/우")
                            onFontSizeChange(16)
                            onFontStyleChange("맑은 고딕")
                            onLineHeightChange(4)
                            onTextThemeChange("흰색")
                            onHideCoverChange(false)

                            Toast.makeText(context, "설정이 초기화되었습니다.", Toast.LENGTH_SHORT).show()
                        }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "맨 처음으로 초기화",
                        fontSize = 14.sp,
                        color = onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsSectionTitle(title: String, color: Color) {
    Text(
        text = title,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)
    )
}

@Composable
fun SettingOptionGroup(
    title: String,
    options: List<String>,
    selectedOption: String,
    pointColor: Color,
    surfaceColor: Color,
    onSurfaceColor: Color,
    onSurfaceVariant: Color,
    dividerColor: Color,
    enabled: Boolean = true,
    onOptionSelect: (String) -> Unit
) {
    val titleColor = if (enabled) onSurfaceVariant else dividerColor
    Column(modifier = Modifier.padding(bottom = 16.dp)) {
        Text(title, fontSize = 12.sp, color = titleColor, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { option ->
                val isSelected = option == selectedOption

                // 활성화 여부에 따른 색상 연산
                val borderColor = if (!enabled) dividerColor else if (isSelected) pointColor else dividerColor
                val backgroundColor = if (!enabled) surfaceColor else if (isSelected) pointColor.copy(alpha = 0.1f) else surfaceColor
                val textColor = if (!enabled) onSurfaceVariant.copy(alpha = 0.5f) else if (isSelected) pointColor else onSurfaceColor

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, borderColor, RoundedCornerShape(4.dp))
                        .background(backgroundColor, RoundedCornerShape(4.dp))
                        .then(if (enabled) Modifier.clickable { onOptionSelect(option) } else Modifier)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(option, fontSize = 12.sp, color = textColor)
                }
            }
        }
    }
}

@Composable
fun SettingNumberAdjust(
    title: String,
    value: Int,
    max: Int,
    surfaceColor: Color,
    onSurfaceColor: Color,
    onSurfaceVariant: Color,
    dividerColor: Color,
    onValueChange: (Int) -> Unit,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
){
    // 키보드 입력을 위한 로컬 상태
    var textValue by remember(value) { mutableStateOf(value.toString()) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title, fontSize = 12.sp, color = onSurfaceVariant, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 좌측 자식 Row: 숫자 입력 영역 (BasicTextField + " / max")
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = textValue,
                    onValueChange = { newText ->
                        val digitsOnly = newText.filter { it.isDigit() }
                        textValue = digitsOnly

                        digitsOnly.toIntOrNull()?.let { intValue ->
                            if (intValue <= max) {
                                onValueChange(intValue)
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = TextStyle(fontSize = 14.sp, color = onSurfaceColor, textAlign = TextAlign.Center),
                    modifier = Modifier
                        .width(28.dp)
                        .background(dividerColor, RoundedCornerShape(4.dp))
                        .padding(vertical = 4.dp)
                )
                Text(" / $max", fontSize = 14.sp, color = onSurfaceColor, modifier = Modifier.padding(start = 4.dp))
            }

            // 우측 자식 Row: +/- 버튼 영역
            Row(modifier = Modifier.border(1.dp, dividerColor, RoundedCornerShape(4.dp)).background(surfaceColor)) {
                Box(modifier = Modifier.clickable(onClick = onDecrease).padding(horizontal = 16.dp, vertical = 6.dp)) { Text("-", fontSize = 16.sp, color = onSurfaceColor) }
                Divider(modifier = Modifier.width(1.dp).height(32.dp), color = dividerColor)
                Box(modifier = Modifier.clickable(onClick = onIncrease).padding(horizontal = 16.dp, vertical = 6.dp)) { Text("+", fontSize = 16.sp, color = onSurfaceColor) }
            }
        }
    }
}

@Composable
fun ViewerContentArea(
    title: String,
    chapterTitle: String,
    textContent: String,
    pointColor: Color,
    currentChapterIndex: Int,
    category: String,
    author: String,
    subTitle: String,
    storyType: String,
    wordCount: Int,
    platform: String,
    scrollState: ScrollState,
    margin: String,
    fontSize: Int,
    fontStyle: String,
    lineHeight: Int,
    textColor: Color,
    hideCover: Boolean,
    coverImagePath: String?,
    scrollMode: String,
    pageEffect: String,
    touchArea: String,
    pagerState: androidx.compose.foundation.pager.PagerState,
    onPageCountUpdate: (Int) -> Unit,
    onClick: () -> Unit
){
    val interactionSource = remember { MutableInteractionSource() }
    val textMeasurer = rememberTextMeasurer()
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    //설정된 여백 문자열을 실제 dp 값으로 변환
    val horizontalPadding = when(margin) {
        "좁게" -> 16.dp
        "넓게" -> 32.dp
        else -> 24.dp   //"보통"
    }

    // 글꼴 매핑 (안드로이드 기본 폰트 패밀리 활용)
    val fontFamily = when (fontStyle) {
        "바탕체" -> FontFamily.Serif
        else -> FontFamily.SansSerif
    }

    // 줄 간격 계산 로직(단계별로 배수 설정. 기본 4단계 = 1.6배)
    val calculatedLineHeight = (fontSize * (1.0f + (lineHeight * 0.15f))).sp

    val textStyle = TextStyle(
        fontSize = fontSize.sp,
        fontFamily = fontFamily,
        color = textColor,
        lineHeight = calculatedLineHeight,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None
        )
    )

    //회차가 변경될 때마다 스크롤을 맨 위(0)으로 초기화
    androidx.compose.runtime.LaunchedEffect(currentChapterIndex) {
        scrollState.scrollTo(0)
    }

    // 너치 이벤트를 처리하는 공통 Modifier 로직
    val touchModifier = Modifier.pointerInput(touchArea, scrollMode) {
        detectTapGestures { offset ->
            // 1. 스크롤 모드일 때는 터치 이동 기능 완전 비활성화 (무조건 상/하단 바 호출)
            if (scrollMode != "↔ 페이지") {
                onClick()
                return@detectTapGestures
            }

            // 2. 페이지 모드일 때만 터치 영역 30% 분할 연산 적용
            val width = size.width
            val height = size.height

            val isPrev = if (touchArea == "좌/우") offset.x < width * 0.3f else offset.y < height * 0.3f
            val isNext = if (touchArea == "좌/우") offset.x > width * 0.7f else offset.y > height * 0.7f

            when {
                isPrev -> {
                    coroutineScope.launch {
                        if (pagerState.currentPage > 0) {
                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    }
                }
                isNext -> {
                    coroutineScope.launch {
                        if (pagerState.currentPage < pagerState.pageCount - 1) {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                }
                else -> { onClick() } // 중앙 영역 터치 시 상/하단 바 호출
            }
        }
    }

    if(scrollMode == "↔ 페이지") {
        // [페이지 뷰 모드]
        val density = androidx.compose.ui.platform.LocalDensity.current

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(touchModifier)
        ) {
            // 패딩 값을 px 단위로 변환하여 실제 텍스트가 그려질 공간 연산
            val horizontalPaddingPx = with(density) { horizontalPadding.roundToPx() }
            val verticalPaddingPx = with(density) { 40.dp.roundToPx() }

            val width = constraints.maxWidth - (horizontalPaddingPx * 2)
            val height = constraints.maxHeight - (verticalPaddingPx * 2)

            // 키워드 분리로 인한 빈 리스트 자동 초기화 방지
            var pages by remember { mutableStateOf<List<String>>(emptyList()) }
            var lastChapterIndex by remember { mutableStateOf(currentChapterIndex) } // 회차 변경 추적용 변수

            LaunchedEffect(textContent, fontSize, fontStyle, lineHeight, width, height, currentChapterIndex) {
                // 회차가 변경되었는지 확인
                val isChapterChanged = lastChapterIndex != currentChapterIndex
                lastChapterIndex = currentChapterIndex // 갱신

                // 재연산 전 현재 페이지 진척도 비율(0.0 ~ 1.0) 연산
                val currentProgress = if (isChapterChanged) {
                    0f // 회차 변경 시 무조건 첫 페이지(0%)로 초기화
                } else {
                    // 설정 변경 시에는 기존 진척도 유지
                    if (pagerState.pageCount > 1) {
                        pagerState.currentPage.toFloat() / (pagerState.pageCount - 1)
                    } else 0f
                }
// 백그라운드 스레드에서 텍스트 분할 연산
                val newPages = withContext(Dispatchers.Default) {
                    paginateText(textContent, textMeasurer, textStyle, width, height)
                }
                pages = newPages

                val totalPages = if (!hideCover) newPages.size + 1 else newPages.size
                val finalPageCount = if (totalPages == 0) 1 else totalPages
                onPageCountUpdate(finalPageCount)

                // 연산 완료 후, 목표 페이지 번호로 이동
                val targetPage = (currentProgress * (finalPageCount - 1)).toInt().coerceIn(0, maxOf(0, finalPageCount - 1))
                pagerState.scrollToPage(targetPage)
            }

            if(pages.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.CircularProgressIndicator(color = pointColor)
                }
            } else {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    //현재 페이지와 페이저 상태 간의 위치 오프셋 계산
                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = horizontalPadding, vertical = 40.dp)
                            .graphicsLayer {
                                //페이지 넘김 효과 동적 적용
                                when (pageEffect) {
                                    "페이드" -> {
                                        translationX = pageOffset * size.width  //슬라이드 이동 상쇄
                                        alpha = (1f - kotlin.math.abs(pageOffset)).coerceIn(0f, 1f)
                                    }
                                    "없음" -> {
                                        translationX = pageOffset * size.width  //슬라이드 이동 상쇄
                                        alpha = if(kotlin.math.abs(pageOffset) < 0.5f) 1f else 0f
                                    }
                                    else -> {
                                        //"슬라이드" 기본 동작: 투명도 및 오프셋 변형 없음
                                        alpha = 1f
                                    }
                                }
                            }
                    ) {
                        if(!hideCover && page == 0) {
                            //첫 페이지: 표지 렌더링
                            if(coverImagePath != null) {
                                coil.compose.AsyncImage(
                                    model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                                        .data(coverImagePath)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "표지",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                                )
                            } else{
                                Box(
                                    modifier = Modifier.fillMaxSize().background(Color(0xFFEEEEEE),
                                        RoundedCornerShape(8.dp)).border(1.dp, Color(0xFFDDDDDD), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) { Text("표지 이미지 없음", color = Color.Gray, fontSize = 16.sp) }
                            }
                        } else {
                            //텍스트 본문 렌더링
                            val textIndex = if (!hideCover) page - 1 else page

                            // OutOfBounds 에러 방지 안전장치
                            if(textIndex in pages.indices) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // 각 페이지 최상단 커스텀 헤더 분기 (첫 페이지에만 표시)
                                    if(textIndex == 0) {
                                        if (category == "단편/썰 서재") {
                                            // [단편/썰 서재 전용 커스텀 헤더]
                                            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp)) {
                                                Spacer(modifier = Modifier.height(48.dp))
                                                val displayTitle = if (storyType == "연작") chapterTitle else title
                                                Text(text = displayTitle, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = textColor)
                                                if (subTitle.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(text = subTitle, fontSize = 16.sp, color = textColor.copy(alpha = 0.7f))
                                                }
                                                Spacer(modifier = Modifier.height(24.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Box(modifier = Modifier.border(1.dp, textColor.copy(alpha = 0.5f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                                        Text(text = storyType.ifBlank { "단편" }, fontSize = 12.sp, color = textColor.copy(alpha = 0.8f))
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    val wordCountStr = java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(wordCount)
                                                    Column {
                                                        Text(
                                                            text = author,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = textColor
                                                        )
                                                        Text(
                                                            text = "$wordCountStr 자${if (platform.isNotBlank()) " ㆍ$platform" else ""}",
                                                            fontSize = 12.sp,
                                                            color = textColor.copy(alpha = 0.7f)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(16.dp))
                                                Divider(color = textColor.copy(alpha = 0.2f), thickness = 1.dp)
                                            }
                                        } else {
                                            // [기존 회차 제목 헤더]
                                            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Box(modifier = Modifier.width(4.dp).height(20.dp).background(pointColor))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(text = chapterTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = pointColor)
                                            }
                                        }
                                    }
                                    Text(text = pages[textIndex], style = textStyle)
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        //[기존 세로 스크롤 모드]
        val configuration = androidx.compose.ui.platform.LocalConfiguration.current
        val screenHeight = configuration.screenHeightDp.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .then(touchModifier)
        ) {
            if(!hideCover) {
                // 표지 영역: 기기 화면 높이(screenHeight)만큼 공간을 강제 할당하여 본문을 밀어냄
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(screenHeight)
                        .padding(horizontal = horizontalPadding, vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if(coverImagePath != null) {
                        coil.compose.AsyncImage(
                            model = coverImagePath,
                            contentDescription = "표지",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFEEEEEE), RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFFDDDDDD), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) { Text("표지 이미지 없음", color = Color.Gray, fontSize = 16.sp) }
                    }
                }
            } else {
                // 표지가 숨김 상태일 때 본문 상단 여백 확보
                Spacer(modifier = Modifier.height(40.dp))
            }

            // 본문 영역
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
            ) {
                // 최상단 커스텀 헤더 분기
                if (category == "단편/썰 서재") {
                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp)) {
                        Spacer(modifier = Modifier.height(48.dp))
                        val displayTitle = if (storyType == "연작") chapterTitle else title
                        Text(text = displayTitle, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = textColor)
                        if (subTitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = subTitle, fontSize = 16.sp, color = textColor.copy(alpha = 0.7f))
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.border(1.dp, textColor.copy(alpha = 0.5f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                Text(text = storyType.ifBlank { "단편" }, fontSize = 12.sp, color = textColor.copy(alpha = 0.8f))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            val wordCountStr = java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(wordCount)
                            Column {
                                Text(
                                    text = author,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                                Text(
                                    text = "$wordCountStr 자${if (platform.isNotBlank()) " ㆍ$platform" else ""}",
                                    fontSize = 12.sp,
                                    color = textColor.copy(alpha = 0.7f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Divider(color = textColor.copy(alpha = 0.2f), thickness = 1.dp)
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically){
                        Box(modifier = Modifier.width(4.dp).height(20.dp).background(pointColor))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = chapterTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = pointColor)
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }

                Text(text = textContent, style = textStyle)
                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }
}

@Composable
fun ViewerTopBar(
    title: String,
    chapterTitle: String,
    isBookmarked: Boolean,  //책갈피 상태 파라미터
    isFavorite: Boolean,
    category: String,
    onBack: () -> Unit,
    onSettingsClick: () -> Unit,
    onBookmarkClick: () -> Unit,    //책갈피 클릭 이벤트 추가
    onFavoriteClick: () -> Unit,
    onEditClick: () -> Unit,
    pointColor: Color,
    surfaceColor: Color,
    onSurfaceColor: Color,
    onSurfaceVariant: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = surfaceColor.copy(alpha = 0.95f),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBackIosNew, contentDescription = "뒤로가기", tint = pointColor)
            }

            Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = onSurfaceColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = chapterTitle,
                    fontSize = 12.sp,
                    color = onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onFavoriteClick) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "관심",
                    tint = if (isFavorite) Color.Red else pointColor
                )
            }
            if (category == "단편/썰 서재") {
                IconButton(onClick = onEditClick) {
                    Icon(Icons.Default.Edit, contentDescription = "수정", tint = pointColor)
                }
            } else {
                IconButton(onClick = onBookmarkClick) {
                    Icon(
                        imageVector = if(isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "책갈피",
                        tint = pointColor
                    )
                }
            }
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Default.Settings, contentDescription = "설정", tint = pointColor)
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ViewerBottomBar(
    pointColor: Color,
    surfaceColor: Color,
    dividerColor: Color,
    scrollState: ScrollState,
    coroutineScope: CoroutineScope,
    scrollMode: String,
    pagerState: androidx.compose.foundation.pager.PagerState,
    pageCount: Int,
    onTocClick: () -> Unit = {},
    onMemoClick: () -> Unit = {},
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = surfaceColor.copy(alpha = 0.95f),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            //버튼 영역
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomBarButton(icon = Icons.Default.FormatListBulleted, text = "목차", pointColor = pointColor, modifier = Modifier.weight(1f), onClick = onTocClick)
                Divider(modifier = Modifier.height(16.dp).width(1.dp), color = dividerColor)
                BottomBarButton(icon = Icons.Default.EditNote, text = "메모", pointColor = pointColor, modifier = Modifier.weight(1f), onClick = onMemoClick)
                Divider(modifier = Modifier.height(16.dp).width(1.dp), color = dividerColor)
                BottomBarButton(icon = Icons.Default.KeyboardArrowLeft, text = "이전", pointColor = pointColor, modifier = Modifier.weight(1f), onClick = onPreviousClick)
                Divider(modifier = Modifier.height(16.dp).width(1.dp), color = dividerColor)
                BottomBarButton(icon = Icons.Default.KeyboardArrowRight, text = "다음", pointColor = pointColor, modifier = Modifier.weight(1f), onClick = onNextClick)
            }

            // 진척도 슬라이더 영역
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 모드에 따라 진행률 및 슬라이더 조작 로직 분기
                if(scrollMode == "↔ 페이지") {
                    val progressPercent = if (pageCount > 1) ((pagerState.currentPage.toFloat() / (pageCount - 1)) * 100).toInt() else 100
                    Slider(
                        value = pagerState.currentPage.toFloat(),
                        onValueChange = { newValue ->
                            coroutineScope.launch { pagerState.scrollToPage(newValue.toInt()) }
                        },
                        valueRange = 0f..maxOf(0f, (pageCount - 1).toFloat()),
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = pointColor,
                            activeTrackColor = pointColor,
                            inactiveTrackColor = dividerColor
                        )
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(text = "$progressPercent%", fontSize = 12.sp, color = pointColor)
                } else {
                    val maxScroll = scrollState.maxValue.toFloat().let { if (it == 0f) 1f else it }
                    val currentScroll = scrollState.value.toFloat().coerceIn(0f, maxScroll)
                    val progressPercent = ((currentScroll / maxScroll) * 100).toInt()
                    Slider(
                        value = currentScroll,
                        onValueChange = { newValue ->
                            coroutineScope.launch { scrollState.scrollTo(newValue.toInt()) }
                        },
                        valueRange = 0f..maxScroll,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = pointColor,
                            activeTrackColor = pointColor,
                            inactiveTrackColor = dividerColor
                        )
                    )
                    Spacer(modifier = Modifier.width(16.dp))

                    // 현재 회차/전체 회차 텍스트 출력
                    Text(text = "$progressPercent%", fontSize = 12.sp, color = pointColor)
                }
            }
        }
    }
}

@Composable
fun BottomBarButton(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, pointColor: Color, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Column(
        modifier = modifier.clickable { onClick() }.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = text, tint = pointColor, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = text, fontSize = 10.sp, color = pointColor)
    }
}

@Composable
fun TocPanel(
    category: String,
    genre: String,
    storyType: String,
    novelTitle: String,
    authorName: String,
    novelDesc: String,
    coverImagePath: String?,
    chapterList: List<Triple<Long, Int, String>>,
    currentItemId: Long,
    pointColor: Color,
    surfaceColor: Color,
    onSurfaceColor: Color,
    onSurfaceVariant: Color,
    dividerColor: Color,
    onItemSelect: (Long) -> Unit,
    onClose: () -> Unit,
    onNavigateToDetail: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()){
        // 1. 반투명한 검은색 배경(클릭 시 목차 닫힘)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.4f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onClose() }
        )

        // 2. 좌측 목차 패널 영역
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.8f)
                .background(surfaceColor)
                .align(Alignment.CenterStart)
                .clickable(
                    //빈 클릭 이벤트를 추가하여 뒤쪽(어두운 배경)으로 터치가 관통하는 것을 방지
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            // [상단 영역] 작품 정보 헤더
            Column(modifier = Modifier.padding(16.dp)){
                if (category == "단편/썰 서재") {
                    // 단편/썰 서재 전용 레이아웃
                    Text(text = novelTitle, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "$authorName 총 ${chapterList.size}화", fontSize = 14.sp, color = onSurfaceVariant)
                } else {
                    // 기존 레이아웃
                    // 장르 및 작품 제목
                    val genreText = if (genre.isNotBlank()) "[$genre] " else ""
                    Text(text = "$genreText$novelTitle", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {

                        // 실제 DB 표지 연동 (AsyncImage 사용)
                        if (coverImagePath != null) {
                            coil.compose.AsyncImage(
                                model = coverImagePath,
                                contentDescription = "표지",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(104.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .border(1.dp, dividerColor, RoundedCornerShape(4.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(104.dp)
                                    .background(pointColor.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                    .border(1.dp, dividerColor, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("표지", color = onSurfaceVariant, fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))

                        // 작가명, 작품 소개, 더보기
                        Column(modifier = Modifier.weight(1f).height(104.dp)) {
                            // DB에서 받아온 작가명 출력
                            Text(text = authorName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pointColor)
                            Spacer(modifier = Modifier.height(4.dp))
                            // DB에서 받아온 작품 소개 출력
                            Text(
                                text = novelDesc,
                                fontSize = 12.sp,
                                color = onSurfaceVariant,
                                lineHeight = 18.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "더보기 >",
                                fontSize = 12.sp,
                                color = pointColor,
                                modifier = Modifier.align(Alignment.End).clickable { onNavigateToDetail() }
                            )
                        }
                    }
                }
            }
            Divider(color = dividerColor, thickness = 4.dp)

            // [하단 영역] 회차 리스트
            val reversedList = remember(chapterList) { chapterList.reversed() }
            androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(reversedList, key = { it.first }) { chapter ->
                    val itemId = chapter.first
                    val displayIdx = chapter.second
                    val title = chapter.third
                    val isSelected = itemId == currentItemId

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onItemSelect(itemId) }
                            .background(if (isSelected) pointColor.copy(alpha = 0.1f) else surfaceColor)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 회차 번호
                        Text(
                            text = "$displayIdx",
                            fontSize = 13.sp,
                            color = if (isSelected) pointColor else onSurfaceVariant,
                            modifier = Modifier.width(40.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        //회차 제목
                        Text(
                            text = title,
                            fontSize = 14.sp,
                            fontWeight = if(isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if(isSelected) pointColor else onSurfaceColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Divider(color = dividerColor, thickness = 1.dp)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MemoPanel(
    chapterList: List<Pair<Int, String>>,
    currentChapterIndex: Int,
    pointColor: Color,
    surfaceColor: Color,
    onSurfaceColor: Color,
    onSurfaceVariant: Color,
    dividerColor: Color,
    allMemos: List<com.example.novelviewer.data.MemoEntity>,
    chapterMemos: List<com.example.novelviewer.data.MemoEntity>,
    onSaveMemo: (String) -> Unit,
    onUpdateMemo: (Long, String) -> Unit,
    onDeleteMemo: (Long) -> Unit,
    onClose: () -> Unit
) {
    // UI 상태 관리 변수들
    var isWritingMode by remember { mutableStateOf(false) } //작성 모드 여부
    var selectedTab by remember { mutableStateOf(0) }   // 0: 전체 메모, 1: 이번 화 메모
    var memoText by remember { mutableStateOf("") } //작성 중인 메모 텍스트

    // 메모 수정 및 다이얼로그용 상태 변수 추가
    var editingMemoId by remember { mutableStateOf<Long?>(null) }
    var editingChapterIndex by remember { mutableStateOf(currentChapterIndex) }
    var memoToModify by remember { mutableStateOf<com.example.novelviewer.data.MemoEntity?>(null) }

    //탭 상태에 따라 보여줄 메모 리스트 선택 및 날짜 포맷 설정
    val displayMemos = if (selectedTab == 0) allMemos else chapterMemos
    val dateFormat = SimpleDateFormat("yyyy. MM. dd", Locale.getDefault())

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. 반투명 배경(클릭 시 닫힘)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.4f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() }
        )

        // 2. 우측 메모 패널 영역
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.85f)
                .background(surfaceColor)
                .align(Alignment.CenterEnd) //우측 정렬
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}   //터치 관통 방지
        ) {
            // [헤더 영역]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if(isWritingMode) {
                    IconButton(onClick = {
                        isWritingMode = false
                        memoText = ""
                        editingMemoId = null
                    }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.ArrowBackIosNew, contentDescription = "취소", tint = onSurfaceColor)
                    }
                    Text("메모", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor, modifier = Modifier.weight(1f).padding(start = 16.dp))
                    Text(
                        text = "저장",
                        color = pointColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            if(memoText.isNotBlank()) {
                                if (editingMemoId != null) {
                                    onUpdateMemo(editingMemoId!!, memoText)
                                } else {
                                    onSaveMemo(memoText)
                                }
                                isWritingMode = false
                                memoText = ""
                                editingMemoId = null
                            }
                        }.padding(8.dp)
                    )
                } else {
                    Text("메모", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                        Icon(androidx.compose.material.icons.Icons.Default.Close, contentDescription = "닫기", tint = onSurfaceColor)
                    }
                }
            }
            Divider(color = dividerColor)

            // [작성 모드일 때만 보이는 입력 영역]
            AnimatedVisibility(visible = isWritingMode) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "${editingChapterIndex}화 ⌵", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    BasicTextField(
                        value = memoText,
                        onValueChange = { if (it.length <= 100) memoText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .border(1.dp, dividerColor, RoundedCornerShape(4.dp))
                            .padding(12.dp),
                        textStyle = TextStyle(fontSize = 14.sp, color = onSurfaceColor)
                    )
                    Text(
                        text = "${memoText.length}/100",
                        fontSize = 12.sp,
                        color = onSurfaceVariant,
                        modifier = Modifier.align(Alignment.End).padding(top = 4.dp)
                    )
                }
            }

            // [탭 영역]
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                val tabs = listOf("전체 메모", "이번 화 메모")
                tabs.forEachIndexed { index, title ->
                    Column(
                        modifier = Modifier.weight(1f).clickable { selectedTab = index },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = title,
                            fontSize = 14.sp,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == index) pointColor else onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        if(selectedTab == index){
                            Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(pointColor))
                        }
                    }
                }
            }
            Divider(color = dividerColor)

            // [정렬 및 리스트 영역]
            Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Spacer(modifier = Modifier.height(12.dp))
                //정렬 버튼
                Box(
                    modifier = Modifier.border(1.dp, dividerColor, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("최신순 ⌵", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                }
                Spacer(modifier = Modifier.height(16.dp))

                // 메모 리스트 렌더링
                LazyColumn {
                    items(displayMemos, key = { it.memoId }) { memo ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = { memoToModify = memo }
                                )
                                .padding(vertical = 8.dp)
                        ) {
                            // 회차 제목 찾기
                            val chapterTitle = chapterList.find { it.first == memo.chapterIndex }?.second ?: "제목 없음"

                            Text(
                                text = chapterTitle,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = onSurfaceColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = memo.content,
                                fontSize = 13.sp,
                                color = onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = dateFormat.format(Date(memo.timestamp)),
                                fontSize = 11.sp,
                                color = onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Divider(color = dividerColor)
                        }
                    }
                }
            }

            // [하단 새 메모 작성 버튼]
            if(!isWritingMode) {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .border(1.dp, dividerColor, RoundedCornerShape(8.dp))
                            .clickable {
                                isWritingMode = true
                                editingMemoId = null
                                editingChapterIndex = currentChapterIndex
                                memoText = ""
                            }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.EditNote, contentDescription = "작성", tint = onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("새 메모 작성", fontSize = 14.sp, color = onSurfaceColor, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 메모 수정 및 삭제 다이얼로그
        if (memoToModify != null) {
            AlertDialog(
                onDismissRequest = { memoToModify = null },
                title = { Text("메모 관리", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = onSurfaceColor) },
                containerColor = surfaceColor,
                text = { Text("선택한 메모를 수정하거나 삭제하시겠습니까?", color = onSurfaceVariant, fontSize = 14.sp) },
                confirmButton = {
                    TextButton(onClick = {
                        editingMemoId = memoToModify!!.memoId
                        editingChapterIndex = memoToModify!!.chapterIndex
                        memoText = memoToModify!!.content
                        isWritingMode = true
                        memoToModify = null
                    }) {
                        Text("수정", color = pointColor, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = {
                            onDeleteMemo(memoToModify!!.memoId)
                            memoToModify = null
                        }) {
                            Text("삭제", color = Color.Red, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { memoToModify = null }) {
                            Text("취소", color = onSurfaceVariant)
                        }
                    }
                }
            )
        }
    }
}

// 텍스트를 기기 화면 크기에 맞게 페이지 단위로 자르는 연산 함수
fun paginateText(
    text: String,
    measurer: androidx.compose.ui.text.TextMeasurer,
    style: TextStyle,
    width: Int,
    height: Int
): List<String> {
    if (text.isEmpty()) return listOf("")
    val pages = mutableListOf<String>()
    var startIndex = 0

    while(startIndex < text.length) {
        var low = startIndex
        var high = text.length
        var lastFit = startIndex

        while (low <= high) {
            val mid = low + (high - low) / 2
            val substring = text.substring(startIndex, mid)
            val layoutResult = measurer.measure(
                text = substring,
                style = style,
                constraints = androidx.compose.ui.unit.Constraints(maxWidth = width)
            )

            // 연산된 실제 높이가 화면 높이 이하인지 판별
            if(layoutResult.size.height <= height) {
                lastFit = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }

        //최소 1글자 보장 (무한루프 방지)
        if (lastFit == startIndex) lastFit = startIndex + 1

        pages.add(text.substring(startIndex, lastFit))
        startIndex = lastFit
    }
    return pages
}