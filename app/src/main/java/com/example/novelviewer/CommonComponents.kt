package com.example.novelviewer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import coil.compose.AsyncImage
import java.io.File
import java.io.FileOutputStream
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider


// NovelItem 데이터 클래스에 id 필드 추가
data class NovelItem(
    val id: Long = 0,
    val title: String,
    val authorInfo: String,
    val genre: String,
    val coverImagePath: String?,
    val platformLabel: String,
    val currentChapter: Int,
    val status: String,
    val timestamp: Long,
    val isFavorite: Boolean = false,
    val originalWork: String = "",
    val storyType: String = ""
)

data class CoverIntervalData(
    val id: Long = System.currentTimeMillis(),
    var startChapter: String = "",
    var endChapter: String = "",
    var imageUri: Uri? = null,
    var existingPath: String? = null
)

// @optIn : 아직 실험 단계인 기능(Experimental)을 사용할 때 뜨는 경고를 숨기는 어노테이션
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBarArea(
    titleText: String = "내 서재",
    searchText: String = "",
    onSearchTextChanged: (String) -> Unit = {},
    onSearchSubmit: (String) -> Unit = {},
    suggestions: List<String> = emptyList()
){
    val focusManager = LocalFocusManager.current
    var isDropdownExpanded by remember { mutableStateOf(false) }
    // 검색창의 실제 너비를 저장할 상태 변수
    var textFieldSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }

    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface // 테마 표면 배경색 변수
    val primaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary // 테마 포인트 색상 변수
    val surfaceVariantColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant // 텍스트 필드 배경 테마 변수
    val onSurfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface // 테마 텍스트 기본 색상 변수
    val primaryContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer // 상단바 배경 테마 변수

    Row(    // 내부 요소들을 좌측에서 우측(가로방향)으로 나란히 배치하는 레이아웃
        modifier = Modifier
            .fillMaxWidth() // 가로 길이를 화면 끝까지 채움
            .background(primaryContainerColor) // 배경색 연동
            .padding(horizontal = 16.dp, vertical = 12.dp), //horizontal:가로, vertical:세로, dp: 여백
        verticalAlignment = Alignment.CenterVertically  //내부 요소들의 세로 중심을 일직선으로 맞춤
    ){
        Text(   // 화면에 글자를 보여주는 컴포넌트
            text = titleText,
            fontSize = 24.sp,   // 글자 크기(글꼴 크기는 sp 단위를 사용)
            fontWeight = FontWeight.Bold,
            color = primaryColor,
            modifier = Modifier.weight(1f)      //weight(1f) : 가로 남은 공간에서 특정 비율(1)만큼 차지하도록 공간을 확보
        )

        // 검색창과 드롭다운을 묶는 Box 레이아웃
        Box(modifier = Modifier.weight(2f)) {
            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    onSearchTextChanged(it)
                    isDropdownExpanded = true   //글자 입력 시 드롭다운 활성화
                },
                placeholder = { Text("제목, @작가, #태그, !장르", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "검색", tint = Color.Gray) },
                // 입력된 텍스트가 있을 때만 활성화되는 X 버튼(trailingIcon) 추가
                trailingIcon = {
                    if (searchText.isNotEmpty()) {
                        IconButton(onClick = {
                            onSearchTextChanged("") // 검색어 초기화
                            onSearchSubmit("")      // 실제 리스트 필터링 초기화
                            isDropdownExpanded = false // 드롭다운 닫기
                        }) {
                            Icon(Icons.Default.Clear, contentDescription = "검색어 지우기", tint = Color.Gray)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    // 렌더링 시 검색창의 실제 크기 측정 및 저장
                    .onGloballyPositioned { coordinates ->
                        textFieldSize = coordinates.size.toSize()
                    }
                    .onFocusChanged { focusState ->
                        if (!focusState.isFocused) isDropdownExpanded = false
                    },
                shape = RoundedCornerShape(8.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = surfaceVariantColor, // 입력창 배경색 연동
                    unfocusedContainerColor = surfaceVariantColor, // 입력창 배경색 연동
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = onSurfaceColor, // 입력 글자색 연동
                    unfocusedTextColor = onSurfaceColor // 입력 글자색 연동
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),    //키보드 엔터터키를 돋보기(검색) 모양으로 변경
                keyboardActions = KeyboardActions(onSearch = {
                    onSearchSubmit(searchText)
                    isDropdownExpanded = false
                    focusManager.clearFocus()   //키보드 내리기
                })
            )

            // 연관 검색어 드롭다운 메뉴
            DropdownMenu(
                expanded = isDropdownExpanded && suggestions.isNotEmpty(),
                onDismissRequest = { isDropdownExpanded = false },
                modifier = Modifier
                    // 측정된 검색창의 픽셀 너비를 dp로 변환하여 동일하게 적용
                    .width(with(LocalDensity.current) { textFieldSize.width.toDp() })
                    .background(surfaceColor), // 드롭다운 배경색 연동
                properties = androidx.compose.ui.window.PopupProperties(focusable = false)
            ) {
                suggestions.forEach { suggestion ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = suggestion,
                                color = onSurfaceColor,
                                fontSize = 14.sp,
                                maxLines = 1, // 한 줄 고정
                                overflow = TextOverflow.Ellipsis // 영역 초과 시 말줄임표 처리
                            )
                        },
                        onClick = {
                            onSearchTextChanged(suggestion)
                            onSearchSubmit(suggestion)
                            isDropdownExpanded = false
                            focusManager.clearFocus()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FilterAndSortArea(
    novelCount: Int,
    platformFilter: String,
    platformOptions: List<String>,
    onPlatformChange: (String) -> Unit,
    statusFilter: String,
    onStatusChange: (String) -> Unit,
    sortOption: String,
    onSortChange: (String) -> Unit,
    isEditMode: Boolean,
    onEditModeToggle: () -> Unit
) {
    // 각 드롭다운 메뉴의 확장 상태 변수
    var platformExpanded by remember { mutableStateOf(false) }
    var statusExpanded by remember { mutableStateOf(false) }
    var sortExpanded by remember { mutableStateOf(false) }

    // 메뉴 옵션 리스트
    val statusOptions = listOf("전체", "연재중", "완결", "연재중단")
    val sortOptions = listOf("최근 읽은 순", "등록순", "제목순", "안 읽은 작품", "관심 작품")

    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    val primaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val onSurfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(surfaceColor)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "${novelCount}개", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryColor)
        Spacer(modifier = Modifier.width(8.dp))

        OutlinedButton(
            onClick = onEditModeToggle,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if(isEditMode) primaryColor else Color.Transparent
            ),
            modifier = Modifier.height(32.dp)
        ){
            Text(
                text = if(isEditMode) "완료" else "편집",
                fontSize = 12.sp,
                color = if(isEditMode) surfaceColor else onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.weight(1f))

        // 1. 플랫폼 필터 버튼 및 드롭다운
        Box {
            OutlinedButton(
                onClick = { platformExpanded = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text("$platformFilter ⌵", fontSize = 12.sp, color = Color.DarkGray)
            }
            DropdownMenu(
                expanded = platformExpanded,
                onDismissRequest = { platformExpanded = false },
                modifier = Modifier.background(surfaceColor)
            ) {
                platformOptions.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, fontSize = 12.sp, color = onSurfaceColor) },
                        onClick = {
                            onPlatformChange(option)
                            platformExpanded = false
                        }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(4.dp))

        // 2. 연재 상태 필터 버튼 및 드롭다운
        Box {
            OutlinedButton(
                onClick = { statusExpanded = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text("$statusFilter ⌵", fontSize = 12.sp, color = Color.DarkGray)
            }
            DropdownMenu(
                expanded = statusExpanded,
                onDismissRequest = { statusExpanded = false },
                modifier = Modifier.background(surfaceColor)
            ) {
                statusOptions.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, fontSize = 12.sp, color = onSurfaceColor) },
                        onClick = {
                            onStatusChange(option)
                            statusExpanded = false
                        }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        // 3. 정렬 기준 버튼 및 드롭다운
        Box {
            OutlinedButton(
                onClick = { sortExpanded = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text("$sortOption ⌵", fontSize = 12.sp, color = Color.DarkGray)
            }
            DropdownMenu(
                expanded = sortExpanded,
                onDismissRequest = { sortExpanded = false },
                modifier = Modifier.background(surfaceColor)
            ) {
                sortOptions.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, fontSize = 12.sp, color = onSurfaceColor) },
                        onClick = {
                            onSortChange(option)
                            sortExpanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavArea(currentScreen: NavScreen, onScreenSelected: (NavScreen) -> Unit) {
    val pointColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val indicatorColor = pointColor.copy(alpha = 0.1f)

    NavigationBar(
        containerColor = surfaceColor
    ) {
        NavigationBarItem(
            selected = currentScreen == NavScreen.LIBRARY,
            onClick = { onScreenSelected(NavScreen.LIBRARY) },
            icon = { Icon(Icons.Default.Book, contentDescription = "내 서재") },
            label = { Text("내 서재", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = pointColor,
                selectedTextColor = pointColor,
                unselectedIconColor = onSurfaceVariant,
                unselectedTextColor = onSurfaceVariant,
                indicatorColor = indicatorColor
            )
        )
        NavigationBarItem(
            selected = currentScreen == NavScreen.PARODY,
            onClick = {  onScreenSelected(NavScreen.PARODY) },
            icon = { Icon(Icons.Default.People, contentDescription = "패러디 서재") },
            label = { Text("패러디 서재", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = pointColor,
                selectedTextColor = pointColor,
                unselectedIconColor = onSurfaceVariant,
                unselectedTextColor = onSurfaceVariant,
                indicatorColor = indicatorColor
            )
        )
        NavigationBarItem(
            selected = currentScreen == NavScreen.SHORT_STORY,
            onClick = { onScreenSelected(NavScreen.SHORT_STORY) },
            icon = { Icon(Icons.Default.LibraryBooks, contentDescription = "단편/썰 서재") },
            label = { Text("단편/썰 서재", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = pointColor,
                selectedTextColor = pointColor,
                unselectedIconColor = onSurfaceVariant,
                unselectedTextColor = onSurfaceVariant,
                indicatorColor = indicatorColor
            )
        )
        NavigationBarItem(
            selected = currentScreen == NavScreen.ADD,
            onClick = { onScreenSelected(NavScreen.ADD) },
            icon = { Icon(Icons.Default.AddCircleOutline, contentDescription = "작품 추가") },
            label = { Text("작품 추가", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = pointColor,
                selectedTextColor = pointColor,
                unselectedIconColor = onSurfaceVariant,
                unselectedTextColor = onSurfaceVariant,
                indicatorColor = indicatorColor
            )
        )
        NavigationBarItem(
            selected = currentScreen == NavScreen.SETTINGS,
            onClick = { onScreenSelected(NavScreen.SETTINGS) },
            icon = { Icon(Icons.Default.Settings, contentDescription = "설정") },
            label = { Text("설정", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = pointColor,
                selectedTextColor = pointColor,
                unselectedIconColor = onSurfaceVariant,
                unselectedTextColor = onSurfaceVariant,
                indicatorColor = indicatorColor
            )
        )
    }
}

@Composable
fun NovelListArea(
    novels: List<NovelItem>,
    isEditMode: Boolean,
    selectedIds: Set<Long>,
    onNovelClick: (Long) -> Unit,
    onNovelLongClick: (Long) -> Unit,
    onContinueReading: (Long, Int) -> Unit
){
    //LazyColumn: 자바의 RecyclearView 역할을 하며, 화면에 보이는 만큼한 리스트를 렌더링하여 메모리를 절약함
    LazyColumn(
        modifier = Modifier
            .fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        items(novels, key = { it.id }){ novel ->
            NovelCard(
                novel = novel,
                isEditMode = isEditMode,
                isSelected = selectedIds.contains(novel.id),
                onClick = { onNovelClick(novel.id) },
                onLongClick = { onNovelLongClick(novel.id) },
                onContinueReading = { onContinueReading(novel.id, novel.currentChapter) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NovelCard(
    novel: NovelItem,
    isEditMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onContinueReading: () -> Unit
){
    // timestamp를 000.00.00 형식으로 변환
    val dateFormat = java.text.SimpleDateFormat("yyyy.MM.dd", java.util.Locale.getDefault())
    val dateString = dateFormat.format(java.util.Date(novel.timestamp))

    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface // 기본 카드 표면 배경색
    val surfaceVariantColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant // 선택된 카드 배경색 및 테두리용
    val primaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary // 기본 포인트 색상
    val onSurfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface // 메인 글자색
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant // 서브 글자색 및 아이콘 색상

    // Card: 모서리가 둥글고 그림자나 테두리를 가질 수 있는 컨테이너
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) surfaceVariantColor else surfaceColor // 선택 상태 배경색 연동
        )
    ){
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ){
            // 표지와 하트 아이콘을 겹치기 위해 Box로 감쌈
            Box(
                modifier = Modifier
                    .width(85.dp)
                    .height(114.dp)
            ) {
                // 등록한 표지 이미지 출력
                if(novel.coverImagePath != null) {
                    AsyncImage(
                        model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                            .data(novel.coverImagePath)
                            .size(170, 228) // 표시 크기(85x114dp)의 2배로 디코딩 크기 제한 -> 스크롤 버벅임 완화
                            .crossfade(true)
                            .build(),
                        contentDescription = "표지",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFFEBEBEB), RoundedCornerShape(10.dp))
                    )
                } else {
                    // 좌측: 표지 이미지 영역
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(primaryColor.copy(alpha = 0.1f), shape = RoundedCornerShape(10.dp)) // 표지 영역 배경 연동
                            .border(1.dp, surfaceVariantColor, RoundedCornerShape(10.dp)), // 표지 영역 테두리 연동
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "표지", color = onSurfaceVariant, fontSize = 10.sp) // 글자색 연동
                    }
                }

                // 관심 작품일 경우 좌측 상단에 빨간 하트 표시
                if (novel.isFavorite) {
                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .background(Color.White.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(2.dp)
                            .align(Alignment.TopStart)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "관심 작품",
                            tint = Color.Red,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // 중앙: 작품 텍스트 정보 영역
            Column(
                modifier = Modifier.weight(1f)
            ){
                // 제목 (최대 2줄 허용)
                Text(
                    text = novel.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 20.sp,
                    color = onSurfaceColor, // 제목 글자색 연동
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(0.dp))

                // [장르ㆍ작가이름] 형태로 출력 조합
                val genreDisplay = if(novel.genre.isNotBlank()) "${novel.genre}ㆍ" else ""
                Text(
                    text = "$genreDisplay${novel.authorInfo}",
                    fontSize = 11.sp,
                    color = onSurfaceVariant, // 부가 정보 글자색 연동
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(0.dp))

                // 0000.00.00 열람ㆍ[연재상태]
                Text(
                    text = "$dateString 열람ㆍ${novel.status}",
                    fontSize = 11.sp,
                    color = onSurfaceVariant,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(1.dp))

                // 복수 플랫폼 출력을 위해 가로 배열(Row) 생성 및 아이콘 간격 설정
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // 문자열을 쉼표 기준으로 분리 후 빈 공백 제거
                    val platforms = novel.platformLabel.split(",").map { it.trim() }.filter { it.isNotEmpty() }

                    if(platforms.isEmpty()) {
                        //선택된 플랫폼이 없을 경우의 기본 출력
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .border(1.dp, Color(0xFF4CAF50), RoundedCornerShape(3.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "P", fontSize = 9.sp, color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        // 등록된 각각의 플랫폼별로 로고 출력 반복
                        platforms.forEach { platform ->
                            val logoResId = when {
                                platform.contains("카카오페이지") -> R.drawable.logo_kakao
                                platform.contains("네이버 시리즈") -> R.drawable.logo_series
                                platform.contains("리디북스") -> R.drawable.logo_ridi
                                platform.contains("조아라") -> R.drawable.logo_joara
                                platform.contains("노벨피아") -> R.drawable.logo_novelpia
                                platform.contains("디리토") -> R.drawable.logo_diritto
                                else -> null
                            }
                            // 플랫폼 로고
                            if(logoResId != null) {
                                // 매핑된 이미지가 있을 경우 해당 아이콘 출력
                                Image(
                                    painter = painterResource(id = logoResId),
                                    contentDescription = platform,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            } else {
                                // 등록되지 않은 플랫폼일 경우 기존처럼 이름의 첫 글자를 텍스트로 출력(예비용)
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .border(1.dp, Color(0xFF4CAF50), RoundedCornerShape(3.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = platform.take(1), //이름의 첫 글자 추출
                                        fontSize = 9.sp,
                                        color = Color(0xFF4CAF50),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))

            // 이어보기 / 편집모드 선택
            if (isEditMode) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(
                            if(isSelected) Color.Red else Color.LightGray,
                            shape = RoundedCornerShape(11.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "선택",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onContinueReading() }
                ){
                    Text(text = "이어보기", fontSize = 11.sp, color = onSurfaceVariant)
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = "이어보기 화살표",
                        tint = onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${novel.currentChapter}화",
                        fontSize = 12.sp,
                        color = onSurfaceColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

//탭 버튼 재사용 컴포저블
@Composable
fun CategoryTab(title: String, icon: ImageVector, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val pointColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = if (isSelected) pointColor else onSurfaceVariant.copy(alpha = 0.2f)
    val contentColor = if (isSelected) pointColor else onSurfaceVariant
    val bgColor = if (isSelected) pointColor.copy(alpha = 0.1f) else Color.Transparent

    Box(
        modifier = modifier
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .background(bgColor, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(title, color = contentColor, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

// 텍스트 필드 재사용 컴포저블
@Composable
fun FormTextField(label: String, value: String, onValueChange: (String) -> Unit, placeholder: String, maxLength: Int) {
    val onSurfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = onSurfaceColor.copy(alpha = 0.1f)

    Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = onSurfaceVariant, fontSize = 14.sp) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = surfaceColor,
            unfocusedContainerColor = surfaceColor,
            focusedIndicatorColor = borderColor,
            unfocusedIndicatorColor = borderColor,
            focusedTextColor = onSurfaceColor,
            unfocusedTextColor = onSurfaceColor,
            cursorColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
        ),
        trailingIcon = { Text("${value.length}/$maxLength", color = onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(end = 12.dp)) }
    )
}

// 상태 버튼 재사용 컴포저블
@Composable
fun StatusButton(title: String, icon: ImageVector, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val pointColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = if (isSelected) pointColor else onSurfaceVariant.copy(alpha = 0.2f)
    val contentColor = if (isSelected) pointColor else onSurfaceVariant
    val bgColor = if (isSelected) pointColor.copy(alpha = 0.1f) else Color.Transparent

    Box(
        modifier = modifier
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .background(bgColor, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(title, color = contentColor, fontSize = 14.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

//URI에서 실제 파일 이름을 추출하는 헬퍼 함수
fun getFileName(context: Context, uri: Uri): String {
    var result: String? = null
    if(uri.scheme == "content") {
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if(it.moveToFirst()) {
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if(index != -1) result = it.getString(index)
            }
        }
    }
    if(result == null) {
        result = uri.path
        val cut = result?.lastIndexOf('/') ?: -1
        if(cut != -1) result = result?.substring(cut + 1)
    }
    return result ?: "알 수 없는 파일"
}

// 외부 Uri 이미지를 앱 내부 저장소로 복사하고 절대 경로를 반환하는 함수
fun saveImageToInternalStorage(context: Context, uri:Uri): String?{
    return try{
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val fileName = "cover_${System.currentTimeMillis()}.jpg"
        val file = File(context.filesDir, fileName)
        val outputStream = FileOutputStream(file)
        inputStream.copyTo(outputStream)
        inputStream.close()
        outputStream.close()
        file.absolutePath
    } catch (e: Exception){
        null
    }
}

// 이미지 위에 텍스트를 합성하여 앱 내부 저장소로 복사하고 절대 경로를 반환하는 함수
fun saveImageWithTextToInternalStorage(context: Context, uri: Uri, title: String): String? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val originalBitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
        inputStream.close()

        val mutableBitmap = originalBitmap.copy(android.graphics.Bitmap.Config.ARGB_8888, true)
        val canvas = android.graphics.Canvas(mutableBitmap)

        val textPaint = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = mutableBitmap.width / 6f     //이미지 너비에 비례해 폰트 크기 동적 조절
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            setShadowLayer(8f, 0f, 0f, android.graphics.Color.BLACK)    //글자 가독성을 위한 검은색 외곽선/그림자 효과
        }

        val textWidth = (mutableBitmap.width * 0.9f).toInt()
        val staticLayout = android.text.StaticLayout.Builder.obtain(title, 0, title.length, textPaint, textWidth)
            .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
            .build()

        val xPos = (mutableBitmap.width - textWidth) / 2f
        val yPos = (mutableBitmap.height - staticLayout.height) / 2f

        canvas.save()
        canvas.translate(xPos, yPos)
        staticLayout.draw(canvas)
        canvas.restore()

        // 임시 표지(리소스)인 경우 파일명에 원본 ID를 기록
        val fileName = if (uri.scheme == "android.resource") {
            "cover_textres_${uri.lastPathSegment}_${System.currentTimeMillis()}.jpg"
        } else {
            "cover_text_${System.currentTimeMillis()}.jpg"
        }
        val file = File(context.filesDir, fileName)
        val outputStream = FileOutputStream(file)
        mutableBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, outputStream)
        outputStream.close()

        file.absolutePath
    } catch (e: Exception) {
        null
    }
}

// 공용 다중 필터 다이얼로그 컴포넌트
@Composable
fun AdvancedFilterDialog(
    platformOptions: List<String>,
    showStoryType: Boolean = false,
    initialPlatforms: Set<String>,
    initialStatuses: Set<String>,
    initialTypes: Set<String> = setOf("전체", "단편", "썰", "연작"),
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
    val primaryContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer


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

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surfaceColor,
        modifier = Modifier.fillMaxWidth(0.9f),
        shape = RoundedCornerShape(12.dp),
        title = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("필터", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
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
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                // 플랫폼 섹션
                Text("플랫폼", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                Spacer(modifier = Modifier.height(8.dp))
                platformOptions.forEach { option ->
                    Row(modifier = Modifier.fillMaxWidth().clickable { localPlatforms = toggleWithAll(localPlatforms, option, platformOptions) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(checked = localPlatforms.contains(option), onCheckedChange = null, colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = primaryColor))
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
                        androidx.compose.material3.Checkbox(checked = localStatuses.contains(option), onCheckedChange = null, colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = primaryColor))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(option, fontSize = 14.sp, color = onSurfaceColor)
                    }
                }

                // 연재 종류 섹션 (단편/썰 서재에서만 출력)
                if (showStoryType) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = dividerColor)
                    Text("연재 종류", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    typeOptions.forEach { option ->
                        Row(modifier = Modifier.fillMaxWidth().clickable { localTypes = toggleWithAll(localTypes, option, typeOptions) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Checkbox(checked = localTypes.contains(option), onCheckedChange = null, colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = primaryColor))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(option, fontSize = 14.sp, color = onSurfaceColor)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        localPlatforms = platformOptions.toSet()
                        localStatuses = statusOptions.toSet()
                        if (showStoryType) localTypes = typeOptions.toSet()
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    border = BorderStroke(1.dp, dividerColor),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("초기화", color = onSurfaceColor) }

                androidx.compose.material3.Button(
                    onClick = { onApply(localPlatforms, localStatuses, localTypes) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("적용하기", color = surfaceColor) }
            }
        }
    )
}