package com.example.novelviewer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.novelviewer.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovelDetailScreen(
    novelId: Long,
    isDescending: Boolean,
    onSortChange: (Boolean) -> Unit,
    onSearchRequest: (String) -> Unit,
    onBack: () -> Unit,
    onNavigateToViewer: (Int) -> Unit,
    onNavigateToEdit: () -> Unit
){
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }

    // 리스트 스크롤 제어를 위한 상태 변수
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // 화면 깜빡임(플래시) 투명도를 관리할 애니메이션 상태 변수 추가
    val flashAlpha = remember { Animatable(0f) }

    //DB 실시간 데이터 수집
    val novelEntity by database.novelDao().getNovelById(novelId).collectAsState(initial = null)
    val textChunks by database.novelDao().getTextChunksFlowByNovelId(novelId).collectAsState(initial = emptyList())

    // 정렬된 회차 리스트 및 이어보기 타겟 회차를 화면 전체에서 공유하도록 사전에 계산
    val sortedChunks = if (isDescending) textChunks.reversed() else textChunks
    //currentChapter가 0 이하면 아직 안 읽은 상태이므로 1화로 설정
    val targetChapter = novelEntity?.currentChapter?.let { if (it <= 0) 1 else it } ?: 1

    // 메모 데이터 수집 및 UI 제어용 상태 변수
    val allMemos by database.novelDao().getAllMemosByNovelId(novelId).collectAsState(initial = emptyList())
    val chapterMemos by database.novelDao().getMemosByChapter(novelId, targetChapter).collectAsState(initial = emptyList())

    // 구간별 표지 데이터 수집
    val chapterCovers by database.novelDao().getChapterCoversByNovelId(novelId).collectAsState(initial = emptyList())

    var isMenuExpanded by remember { mutableStateOf(false) }
    var isMemoVisible by remember { mutableStateOf(false) }
    var localIsFavorite by remember(novelEntity) { mutableStateOf(novelEntity?.isFavorite == true) }

    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    val primaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val onSurfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceVariantColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
    val errorColor = androidx.compose.material3.MaterialTheme.colorScheme.error
    val onPrimaryColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
    val dividerColor = onSurfaceColor.copy(alpha = 0.1f)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("작품 상세 정보", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.KeyboardArrowLeft, contentDescription = " 뒤로가기", tint = onSurfaceColor) }
                },
                actions = {
                    IconButton(onClick = {
                        val newValue = !localIsFavorite
                        localIsFavorite = newValue

                        coroutineScope.launch(Dispatchers.IO) {
                            database.openHelper.writableDatabase.execSQL(
                                "UPDATE novels SET isFavorite = ? WHERE id = ?",
                                arrayOf(if (newValue) 1 else 0, novelId)
                            )
                        }
                    }) {
                        Icon(
                            imageVector = if (localIsFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "관심",
                            tint = errorColor
                        )
                    }
                    IconButton(onClick = onNavigateToEdit) { Icon(Icons.Default.Edit, contentDescription = "수정", tint = onSurfaceColor) }

                    // 점 3개(메뉴)
                    Box{
                        IconButton(onClick = { isMenuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "메뉴", tint = onSurfaceColor)
                        }
                        DropdownMenu(
                            expanded = isMenuExpanded,
                            onDismissRequest = { isMenuExpanded = false },
                            modifier = Modifier.background(surfaceColor)
                        ) {
                            DropdownMenuItem(
                                text = { Text("메모", color = onSurfaceColor) },
                                onClick = {
                                    isMenuExpanded = false
                                    isMemoVisible = true    //메모 패널 활성화
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = surfaceColor)
            )
        },
        bottomBar = {
            //하단 이어보기 고정 바
            Surface(
                shadowElevation = 8.dp,
                color = surfaceColor,
                modifier = Modifier.fillMaxWidth()
            ){
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ){
                    // 터치 상태 추적을 위한 변수 선언
                    val menuInteractionSource = remember { MutableInteractionSource() }
                    val isMenuPressed by menuInteractionSource.collectIsPressedAsState()

                    // 눌렸을 때 더 짙은 색(예: 0xFFC8DFC8)으로 전환
                    val menuBgColor = if (isMenuPressed) primaryColor.copy(alpha = 0.2f) else primaryColor.copy(alpha = 0.1f)

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                // 타겟 회차가 정렬된 리스트 중 몇 번째에 있는지 찾음
                                val targetIndex = sortedChunks.indexOfFirst { it.chapterIndex == targetChapter }
                                if(targetIndex != -1) {
                                    val finalIndex = 3 + targetIndex
                                    val viewportHeight = listState.layoutInfo.viewportSize.height
                                    val centerOffset = -(viewportHeight / 3)
                                    // 화면을 하얗게 밝힘
                                    flashAlpha.animateTo(1f, animationSpec = tween(150))

                                    // 애니메이션 없이 즉시 순간이동
                                    listState.scrollToItem(
                                        index = finalIndex,
                                        scrollOffset = centerOffset
                                    )

                                    // 다시 원래 화면으로 부드럽게 복귀
                                    flashAlpha.animateTo(0f, animationSpec = tween(200))
                                }
                            }
                        },
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = menuBgColor),
                        contentPadding = PaddingValues(0.dp),
                        interactionSource = menuInteractionSource
                    ) {
                        Icon(Icons.Default.Menu, contentDescription = "목록", tint = primaryColor, modifier = Modifier.size(24.dp))
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Button(
                        onClick = {
                            if (textChunks.isNotEmpty()) {
                                onNavigateToViewer(targetChapter)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                        shape = RoundedCornerShape(8.dp)
                    ){
                        Icon(Icons.Default.PlayArrow, contentDescription = "재생", tint = onPrimaryColor)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("이어보기 (${targetChapter}화)", color = onPrimaryColor, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        containerColor = surfaceColor
    ){
            innerPadding ->
        novelEntity?.let { novel ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                LazyColumn(
                    state = listState,  // LazyColumn에 스크롤 상태 연결
                    modifier = Modifier
                        .fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    // 1. 상단 표지 및 정보 영역
                    item{
                        Row(modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                        ){
                            //표지 렌더링
                            if(novel.coverImagePath != null){
                                AsyncImage(
                                    model = novel.coverImagePath,
                                    contentDescription = "표지",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(100.dp)
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, dividerColor, RoundedCornerShape(8.dp))
                                )
                            } else{
                                //이미지가 없을 때의 기본 박스
                                Box(
                                    modifier = Modifier
                                        .width(100.dp)
                                        .height(140.dp)
                                        .background(primaryColor.copy(alpha = 0.1f), shape = RoundedCornerShape(8.dp))
                                        .border(1.dp, dividerColor, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ){
                                    Text("표지", color = onSurfaceVariant)
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            // 텍스트 정보 및 태그 스플릿 로직
                            Column(modifier = Modifier.weight(1f)){
                                Text(text = novel.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                                Spacer(modifier = Modifier.height(8.dp))

                                // 장르와 작가 텍스트를 개별 분리하여 터치 검색 이벤트 할당
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if(novel.genre.isNotBlank()) {
                                        Text(
                                            text = novel.genre,
                                            fontSize = 14.sp,
                                            color = onSurfaceVariant,
                                            modifier = Modifier.clickable { onSearchRequest("!${novel.genre}") }
                                        )
                                        Text(" ㆍ ", fontSize = 14.sp, color = onSurfaceVariant)
                                    }

                                    Text(
                                        text = novel.author,
                                        fontSize = 14.sp,
                                        color = onSurfaceVariant,
                                        modifier = Modifier.clickable { onSearchRequest("@${novel.author}") }
                                    )
                                    if(novel.platform.isNotBlank()) {
                                        Text(" ㆍ ${novel.platform}", fontSize = 14.sp, color = onSurfaceVariant)
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))

                                Text(text = "총 ${textChunks.size}화", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                                Spacer(modifier = Modifier.height(8.dp))

                                //상태 태그
                                Row(verticalAlignment = Alignment.CenterVertically){
                                    Text(novel.status, fontSize = 12.sp, color = onSurfaceVariant)

                                    if(novel.tags.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        // 쉼표로 분할하여 개별 박스 생성
                                        Row{
                                            novel.tags.split(",").forEach { tag ->
                                                val trimmedTag = tag.trim()
                                                if(trimmedTag.isNotEmpty()) {
                                                    Box(modifier = Modifier
                                                        .border(1.dp, dividerColor, RoundedCornerShape(4.dp))
                                                        .clickable { onSearchRequest("#$trimmedTag") }
                                                        .padding(horizontal = 4.dp, vertical = 2.dp)){
                                                        Text("#$trimmedTag", fontSize = 10.sp, color = onSurfaceVariant)
                                                    }
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    // 2. 작품 소개 영역
                    item{
                        var isDescExpanded by remember { mutableStateOf(false) }
                        //클릭 시 기존 56dp에서 1.5배인 84dp로 높이 변경
                        val descHeight by animateDpAsState(if (isDescExpanded) 84.dp else 56.dp)
                        val scrollState = rememberScrollState()

                        //자식 스크롤 이후 남은 이벤트를 소비하여 부모(LazyColumn) 스크롤 차단
                        val nestedScrollConnection = remember {
                            object : NestedScrollConnection {
                                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                    return Offset.Zero
                                }
                                override fun onPostScroll(
                                    consummed: Offset,
                                    available: Offset,
                                    source: NestedScrollSource
                                ): Offset {
                                    return available
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(IntrinsicSize.Min)  //내부 자식 높이에 맞춤
                                .background(surfaceVariantColor)
                                .border(1.dp, dividerColor)
                        ){
                            //좌측 연두색 강조 선
                            Box(modifier = Modifier
                                .width(4.dp)
                                .fillMaxHeight()
                                .background(primaryColor)
                            )
                            // 텍스트 영역
                            Box(modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth()
                                .height(descHeight)
                                .clickable { isDescExpanded = !isDescExpanded }
                            ){
                                //작품 소개 연동
                                Text(
                                    text = if(novel.description.isNotBlank()) novel.description else "작품 소개가 없습니다.",
                                    fontSize = 14.sp,
                                    color = onSurfaceColor,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .nestedScroll(nestedScrollConnection)
                                        .verticalScroll(scrollState)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    // 3. 회차 목록 헤더
                    item {
                        Row(modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ){
                            Text("전체 ${textChunks.size}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                            // 정렬 텍스트 클릭 시 상태 반전
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { onSortChange(!isDescending) }
                            ){
                                Icon(
                                    imageVector = if(isDescending) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                    contentDescription = "정렬",
                                    tint = onSurfaceColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(text = if (isDescending) "최신순" else "1화부터", fontSize = 14.sp, color = onSurfaceColor)
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // 4. 개별 회차 리스트 렌더링
                    //isDescending이 true면 리스트를 역순으로 뒤집고, false면 그대로 사용
                    items(sortedChunks, key = { it.chunkId }) { chunk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (chunk.isRead) surfaceVariantColor else Color.Transparent)
                                .clickable { onNavigateToViewer(chunk.chapterIndex) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            //회차 좌측 작은 표지 렌더링 (투명도 조건 추가)
                            val imageAlpha = if (chunk.isRead) 0.4f else 1.0f

                            // 현재 회차가 포함된 구간 표지가 있는지 검색
                            val matchedCover = chapterCovers.find { chunk.chapterIndex in it.startChapter..it.endChapter }
                            // 매칭된 구간 표지가 있으면 그것을, 없으면 대표 표지를 사용
                            val displayCoverPath = matchedCover?.coverImagePath ?: novel.coverImagePath

                            if(displayCoverPath != null) {
                                AsyncImage(
                                    model = displayCoverPath,
                                    contentDescription = "표지",
                                    contentScale = ContentScale.Crop,
                                    alpha = imageAlpha, //이미지 명암 처리
                                    modifier = Modifier
                                        .width(48.dp)
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .border(1.dp, dividerColor, RoundedCornerShape(4.dp))
                                )
                            } else{
                                Box(
                                    modifier = Modifier
                                        .width(48.dp)
                                        .height(68.dp)
                                        .alpha(imageAlpha)      //대체 박스 명암 처리
                                        .background(primaryColor.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp))
                                        .border(1.dp, dividerColor, RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ){
                                    Text("표지", fontSize = 10.sp, color = onSurfaceVariant)
                                }
                            }
                            Spacer(modifier = Modifier.width(24.dp))

                            Column(modifier = Modifier.weight(1f)){
                                //파일명과 책갈피 아이콘을 가로로 배치
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    //파일명 출력 및 말줄임표 처리 적용
                                    Text(
                                        text = chunk.chapterTitle,
                                        fontSize = 16.sp,
                                        color = onSurfaceColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)    //글자가 길면 잘림
                                    )
                                    //책갈피가 켜져 있다면 제목 옆에 아이콘 표시
                                    if(chunk.isBookmarked) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Bookmark,
                                            contentDescription = "책갈피됨",
                                            tint = primaryColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                //텍스트 파일 용량(바이트 단위)을 가상으로 계산하여 노출
                                Text("${String.format("%.1f", chunk.content.toByteArray().size / 1024.0)}KB", fontSize = 12.sp, color = onSurfaceVariant)
                            }
                            Icon(Icons.Default.Download, contentDescription = "다운로드", tint = onSurfaceVariant)
                        }
                    }
                }

                if(flashAlpha.value > 0f){
                    Box(modifier = Modifier
                        .fillMaxSize()
                        .background(surfaceColor.copy(alpha = flashAlpha.value))
                    )
                }

                // 뷰어에서 사용한 메모 패널 재사용
                if(isMemoVisible) {
                    val chapterList = textChunks.map { it.chapterIndex to it.chapterTitle }

                    MemoPanel(
                        chapterList = chapterList,
                        currentChapterIndex = targetChapter,    //이어보기 화수 기준
                        pointColor = primaryColor,
                        allMemos = allMemos,
                        chapterMemos = chapterMemos,
                        onSaveMemo = { memoContent ->
                            coroutineScope.launch(Dispatchers.IO) {
                                database.novelDao().insertMemo(
                                    com.example.novelviewer.data.MemoEntity(
                                        novelId = novelId,
                                        chapterIndex = targetChapter,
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
                        onClose = { isMemoVisible = false },
                        surfaceColor = surfaceColor,
                        onSurfaceColor = onSurfaceColor,
                        onSurfaceVariant = onSurfaceVariant,
                        dividerColor = dividerColor
                    )
                }
            }
        }
    }
}