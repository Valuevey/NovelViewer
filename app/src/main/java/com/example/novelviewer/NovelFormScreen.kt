package com.example.novelviewer

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.novelviewer.data.AppDatabase
import com.example.novelviewer.data.NovelEntity
import com.example.novelviewer.data.TextChunkEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.text.ifEmpty
import androidx.compose.runtime.collectAsState

@Composable
fun AddNovelScreen(onNavigateToForm: (String) -> Unit){
    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    val onSurfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val primaryContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer // 상단바 배경 테마 변수
    val primaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceColor),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        //상단바 텍스트 변경 호출
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(primaryContainerColor)
                .padding(horizontal = 16.dp)
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { }) {
                Icon(Icons.Default.Menu, contentDescription = "메뉴", tint = primaryColor)
            }
            Text(
                text = "작품 추가",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
                modifier = Modifier.weight(1f).padding(start = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        //상단 장식용 아이콘 (책, + 추가 기호)
        Box(contentAlignment = Alignment.BottomEnd, modifier = Modifier.size(72.dp)){
            Icon(
                imageVector = Icons.Default.Book,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                tint = primaryColor.copy(alpha = 0.2f) //연한 배경색
            )
            Icon(
                imageVector = Icons.Default.AddCircle,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = primaryColor    //진한 포인트색
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 안내 문구
        Text("어디에 작품을 추가하시겠어요?", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
        Spacer(modifier = Modifier.height(8.dp))
        Text("추가하실 서재를 선택해주세요.", fontSize = 14.sp, color = onSurfaceVariant)

        Spacer(modifier = Modifier.height(32.dp))

        //선택 카드 리스트
        LibrarySelectionCard(
            title = "내 서재",
            description = "연재 또는 완결된 장편 작품들을\n 관리하는 공간이에요.",
            icon = Icons.Default.Book,
            onClick = { onNavigateToForm("내 서재") }
        )
        Spacer(modifier = Modifier.height(16.dp))

        LibrarySelectionCard(
            title = "패러디 서재",
            description = "패러디 작품을 관리하는 공간이에요.",
            icon = Icons.Default.Edit,
            onClick = { onNavigateToForm("패러디 서재") }
        )
        Spacer(modifier = Modifier.height(16.dp))

        LibrarySelectionCard(
            title = "단편/썰 서재",
            description = "단편 소설이나 썰, 연작들을\n 관리하는 공간이에요.",
            icon = Icons.Default.LibraryBooks,
            onClick = { onNavigateToForm("단편/썰 서재") }
        )
    }
}

@Composable
fun LibrarySelectionCard(title: String, description: String, icon: ImageVector, onClick: () -> Unit){
    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    val primaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clickable { onClick() },    //터치 가능 처리
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, dividerColor)
    ){
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ){
            // 좌측 원형 아이콘 배경
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(primaryColor.copy(alpha = 0.1f), shape = RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ){
                Icon(imageVector = icon, contentDescription = title, tint = primaryColor, modifier = Modifier.size(24.dp))
            }

            Spacer(modifier = Modifier.width(16.dp))

            // 중앙 텍스트 영역
            Column(modifier = Modifier.weight(1f)){
                Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = description, fontSize = 12.sp, color = onSurfaceVariant, lineHeight = 18.sp)
            }

            //우측 화살표
            Icon(imageVector = Icons.Default.KeyboardArrowRight, contentDescription = null, tint = onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovelFormScreen(
    initialCategory: String,
    onBack: () -> Unit
){
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }

    // 선택된 카테고리에 따른 플랫폼 목록 구독
    val libraryPlatforms by settingsManager.libraryPlatformsFlow.collectAsState(initial = emptySet())
    val parodyPlatforms by settingsManager.parodyPlatformsFlow.collectAsState(initial = emptySet())
    val shortStoryPlatforms by settingsManager.shortStoryPlatformsFlow.collectAsState(initial = emptySet())

    // 현재 선택된 카테고리에 맞춰 플랫폼 리스트 결정 (데이터 포맷 "이름|경로"에서 이름만 추출)
    val currentPlatforms = when (initialCategory) {
        "패러디 서재" -> parodyPlatforms.map { it.split("|")[0] }
        "단편/썰 서재" -> shortStoryPlatforms.map { it.split("|")[0] }
        else -> libraryPlatforms.map { it.split("|")[0] }
    }

    // 내 서재 데이터 호출 및 원작명 검색용 상태 변수
    val database = remember { AppDatabase.getDatabase(context) }
    val libraryNovels by database.novelDao().getNovelsByCategory("내 서재").collectAsState(initial = emptyList())
    var originalWorkExpanded by remember { mutableStateOf(false) }
    var selectedOriginalWorkCover by remember { mutableStateOf<String?>(null) }

    //상태 관리 변수들
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var titleText by remember { mutableStateOf("") }
    var authorText by remember { mutableStateOf("") }

    var selectedPlatforms by remember { mutableStateOf(setOf<String>()) }
    var platformExpanded by remember { mutableStateOf(false) }

    // 선택된 카테고리에 따라 플랫폼 옵션을 동적으로 변경
    val platformOptions = if (selectedCategory == "패러디 서재") {
        parodyPlatforms.map { it.split("|")[0] }
    } else if (selectedCategory == "단편/썰 서재") {
        shortStoryPlatforms.map { it.split("|")[0] }
    } else {
        libraryPlatforms.map { it.split("|")[0] }
    }

    // 카테고리가 변경될 때, 새 플랫폼 목록에 없는 기존 선택 항목 초기화
    LaunchedEffect(selectedCategory) {
        selectedPlatforms = selectedPlatforms.filter { it in platformOptions }.toSet()
    }

    //표지 이미지 Uri 저장 변수 및 런처 추가
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        coverUri = uri
    }

    var statusState by remember { mutableStateOf("연재중") }
    var genreText by remember { mutableStateOf("") }

    var originalWorkText by remember { mutableStateOf("") }
    var storyTypeState by remember { mutableStateOf("단편") }
    var subtitleText by remember { mutableStateOf("") } //소제목 상태 변수

    var tagText by remember { mutableStateOf("") }
    var descriptionText by remember { mutableStateOf("") }

    var selectedFileUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var selectedFileName by remember { mutableStateOf("") }

    // 저장 중 상태를 관리하는 변수
    var isSaving by remember { mutableStateOf(false) }
    var showTitleOnCover by remember { mutableStateOf(false) }

    //파일 탐색기(SAF)를 띄우고 결과를 받아오는 런처 + 다중 파일 선택 런처로 변경 및 파일명 텍스트 가공 로직 추가
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if(uris.isNotEmpty()) {
            selectedFileUris = uris
            selectedFileName = if(uris.size == 1){
                getFileName(context, uris[0])
            } else{
                "${getFileName(context, uris[0])} 외 ${uris.size - 1}개"
            }
        }
    }

    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    val onSurfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val primaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val onPrimaryColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
    val dividerColor = onSurfaceColor.copy(alpha = 0.1f)
    val primaryContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("작품 추가", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E5936)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "뒤로가기", tint = primaryColor)}
                },
                actions = {
                    TextButton(onClick = { /* 저장 가이드 동작 */ }) {
                        Icon(Icons.Default.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = primaryColor)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("저장 가이드", color = primaryColor, fontSize = 12.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = primaryContainerColor)
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp, color = surfaceColor){
                Column(modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)) {
                    Button(
                        onClick = {
                            if(isSaving) return@Button

                            // 필수 항목 누락 시 알림 출력
                            when {
                                titleText.isBlank() -> {
                                    Toast.makeText(context, "제목을 입력해주세요.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                authorText.isBlank() -> {
                                    Toast.makeText(context, "작가 이름을 입력해주세요.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                selectedFileUris.isEmpty() -> {
                                    Toast.makeText(context, "텍스트 파일을 선택해주세요.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                            }

                            CoroutineScope(Dispatchers.IO).launch {
                                // 표지에 제목 표시가 체크되어 있고 텍스트가 있을 경우 합성 저장, 아니면 원본 복사
                                val savedCoverPath = if (showTitleOnCover && titleText.isNotBlank() && coverUri != null) {
                                    saveImageWithTextToInternalStorage(context, coverUri!!, titleText) ?: saveImageToInternalStorage(context, coverUri!!)
                                } else {
                                    coverUri?.let { saveImageToInternalStorage(context, it) }
                                }
                                val db = AppDatabase.getDatabase(context)

                                val novelEntity = NovelEntity(
                                    title = titleText,
                                    author = authorText,
                                    category = selectedCategory,    //선택된 탭 정보 반영
                                    coverImagePath = if (selectedCategory == "단편/썰 서재") null else savedCoverPath,
                                    platform = selectedPlatforms.joinToString(", "),
                                    status = statusState,
                                    genre = genreText,
                                    tags = tagText,
                                    description = descriptionText,
                                    originalWork = originalWorkText,
                                    storyType = storyTypeState,
                                    subTitle = subtitleText
                                )
                                val novelId = db.novelDao().insertNovel(novelEntity)

                                val chunkList = mutableListOf<TextChunkEntity>()
                                var globalChapterIndex = 1

                                // 파일명 내부의 숫자를 추출하여 비교하는 자연 정렬 적용
                                val sortedUris = selectedFileUris.sortedWith(Comparator { uri1, uri2 ->
                                    val name1 = getFileName(context, uri1)
                                    val name2 = getFileName(context, uri2)

                                    val num1 = Regex("\\d+").find(name1)?.value?.toIntOrNull() ?: Int.MAX_VALUE
                                    val num2 = Regex("\\d+").find(name2)?.value?.toIntOrNull() ?: Int.MAX_VALUE

                                    if(num1 != num2){
                                        num1.compareTo(num2)    //숫자가 다르면 숫자 기준 오름차순
                                    } else{
                                        name1.compareTo(name2)  //숫자가 같거나 없으면 문자열 기준 오름차순
                                    }
                                })

                                var totalWordCount = 0

                                for(uri in sortedUris) {
                                    val inputStream = context.contentResolver.openInputStream(uri)
                                    val textContent = inputStream?.bufferedReader()?.use { it.readText() } ?: ""

                                    totalWordCount += textContent.length

                                    // 파일명 추출 및 .txt 확장자 제거
                                    var fileName = getFileName(context, uri)
                                    if(fileName.endsWith(".txt", ignoreCase = true)) {
                                        fileName = fileName.substringBeforeLast(".")
                                    }

                                    chunkList.add(
                                        TextChunkEntity(
                                            novelId = novelId,
                                            chapterIndex = globalChapterIndex++,
                                            chapterTitle = fileName,    //파일명 저장
                                            content = textContent
                                        )
                                    )
                                }
                                if(chunkList.isNotEmpty()) {
                                    db.novelDao().insertTextChunks(chunkList) // 텍스트 청크 저장
                                    db.novelDao().updateWordCount(novelId, totalWordCount) // 합산된 총 글자 수를 DB에 업데이트
                                }

                                withContext(Dispatchers.Main) {
                                    isSaving = false    //저장 완료 시 상태 해제
                                    onBack()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if(isSaving) Color.Gray else primaryColor),
                        shape = RoundedCornerShape(8.dp),
                        enabled = !isSaving     //저장 중일 때 클릭 방지

                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = onPrimaryColor,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "작품을 추가하는 중...",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = onPrimaryColor
                            )
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null, tint = onPrimaryColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "저장하기",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = onPrimaryColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("저장 후 언제든지 수정할 수 있습니다.", fontSize = 12.sp, color = onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        },
        containerColor =  surfaceColor
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
        ) {
            // 상단 카테고리 탭
            Row(modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryTab(title = "내 서재", icon = Icons.Default.Book, isSelected = selectedCategory == "내 서재", onClick = { selectedCategory = "내 서재" }, modifier = Modifier.weight(1f))
                CategoryTab(title = "패러디 서재", icon = Icons.Default.Edit, isSelected = selectedCategory == "패러디 서재", onClick = { selectedCategory = "패러디 서재" }, modifier = Modifier.weight(1f))
                CategoryTab(title = "단편/썰 서재", icon = Icons.Default.LibraryBooks, isSelected = selectedCategory == "단편/썰 서재", onClick = { selectedCategory = "단편/썰 서재" }, modifier = Modifier.weight(1f))
            }

            // 입력 폼 영역
            Column(modifier = Modifier.padding(horizontal = 16.dp)){
                //단편/썰 서재가 아닐 때만 표지 표시
                if (selectedCategory != "단편/썰 서재") {
                    //표지 렌더링 및 임시 표지 선택 기능
                    Text("표지", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                    Spacer(modifier = Modifier.height(8.dp))

                    var showTempCovers by remember { mutableStateOf(false) }
                    val tempCovers = listOf(
                        R.drawable.no_cover_image1, R.drawable.no_cover_image2,
                        R.drawable.no_cover_image3, R.drawable.no_cover_image4,
                        R.drawable.no_cover_image5, R.drawable.no_cover_image6,
                        R.drawable.no_cover_image7, R.drawable.no_cover_image8
                    )

                    Row(modifier = Modifier.fillMaxWidth()) {
                        // 좌측: 미리보기 및 버튼
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(180.dp)
                                    .background(primaryColor.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                    .border(1.dp, dividerColor, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if(coverUri != null) {
                                    AsyncImage(
                                        model = coverUri,
                                        contentDescription = "표지 미리보기",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                                    )

                                    // 텍스트 미리보기 오버레이
                                    if(showTitleOnCover && titleText.isNotBlank()) {
                                        Text(
                                            text = titleText,
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            style = androidx.compose.ui.text.TextStyle(
                                                shadow = androidx.compose.ui.graphics.Shadow(color = Color.Black, offset = Offset(2f, 2f), blurRadius = 4f)
                                            ),
                                            modifier = Modifier.padding(8.dp).align(Alignment.Center)
                                        )
                                    }
                                } else {
                                    Text("표지", color = onSurfaceVariant, fontSize = 12.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { imagePickerLauncher.launch("image/*") },
                                modifier = Modifier.width(120.dp).height(32.dp),
                                contentPadding = PaddingValues(0.dp),
                                border = BorderStroke(1.dp, dividerColor)
                            ) {
                                Text("표지 등록", fontSize = 12.sp, color = onSurfaceColor)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = { showTempCovers = !showTempCovers },
                                modifier = Modifier.width(120.dp).height(32.dp),
                                contentPadding = PaddingValues(0.dp),
                                border = BorderStroke(1.dp, dividerColor)
                            ) {
                                Text("임시 표지 등록", fontSize = 12.sp, color = onSurfaceColor)
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        // 우측: 임시 표지 템플릿 리스트
                        if(showTempCovers) {
                            Column(modifier = Modifier.weight(1f)) {
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    tempCovers.forEach { resId ->
                                        Image(
                                            painter = painterResource(id = resId),
                                            contentDescription = "임시 표지",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .width(50.dp)
                                                .height(70.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .border(1.dp, dividerColor, RoundedCornerShape(4.dp))
                                                .clickable {
                                                    coverUri =
                                                        Uri.parse("android.resource://${context.packageName}/$resId")
                                                }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))

                                // 표지 제목 표시 체크박스
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable {
                                        showTitleOnCover = !showTitleOnCover
                                    }
                                ) {
                                    Checkbox(
                                        checked = showTitleOnCover,
                                        onCheckedChange = {
                                            showTitleOnCover = it
                                        },
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("표지에 제목 띄우기", fontSize = 13.sp, color = onSurfaceColor)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 단편/썰 서재일 경우에만 표시할 폼
                if(selectedCategory == "단편/썰 서재") {
                    Text("원작명 *", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        // 좌측: 원작 표지 미리보기 박스
                        Box(
                            modifier = Modifier
                                .width(90.dp)
                                .height(135.dp)
                                .background(primaryColor.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                .border(1.dp, dividerColor, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedOriginalWorkCover != null) {
                                AsyncImage(
                                    model = selectedOriginalWorkCover,
                                    contentDescription = "원작 표지",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp))
                                )
                            } else {
                                Text("표지", color = onSurfaceVariant, fontSize = 10.sp)
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // 우측: 검색창 및 힌트 텍스트
                        Column(modifier = Modifier.weight(1f)) {
                            Box {
                                OutlinedTextField(
                                    value = originalWorkText,
                                    onValueChange = { text ->
                                        if (text.length <= 50) {
                                            originalWorkText = text
                                            originalWorkExpanded = true
                                            // 텍스트 수정 시 일치하는 원작 표지 실시간 반영
                                            val matched = libraryNovels.find { it.title == text.trim() }
                                            selectedOriginalWorkCover = matched?.coverImagePath
                                        }
                                    },
                                    placeholder = { Text("원작명을 입력하세요", color = onSurfaceVariant, fontSize = 14.sp) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = surfaceColor,
                                        unfocusedContainerColor = surfaceColor,
                                        focusedIndicatorColor = dividerColor,
                                        unfocusedIndicatorColor = dividerColor,
                                        focusedTextColor = onSurfaceColor,
                                        unfocusedTextColor = onSurfaceColor
                                    ),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { originalWorkExpanded = false })
                                )

                                // 연관 검색어 최대 5개 추출
                                val suggestions = libraryNovels
                                    .filter { it.title.contains(originalWorkText.trim(), ignoreCase = true) }
                                    .take(5)

                                DropdownMenu(
                                    expanded = originalWorkExpanded && originalWorkText.isNotEmpty() && suggestions.isNotEmpty(),
                                    onDismissRequest = { originalWorkExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.6f).background(surfaceColor),
                                    properties = androidx.compose.ui.window.PopupProperties(focusable = false)
                                ) {
                                    suggestions.forEach { novel ->
                                        DropdownMenuItem(
                                            text = { Text(novel.title, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = onSurfaceColor) },
                                            onClick = {
                                                originalWorkText = novel.title
                                                selectedOriginalWorkCover = novel.coverImagePath
                                                originalWorkExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "※ '내 서재'에 작품이 없는 경우 검색창에 원작명을 적으면 자동으로 추가됩니다.",
                                fontSize = 11.sp,
                                color = onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    Text("작품 종류 *", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusButton("단편", Icons.Default.Book, storyTypeState == "단편", { storyTypeState = "단편" }, Modifier.weight(1f))
                        StatusButton("썰", Icons.Default.Edit, storyTypeState == "썰", { storyTypeState = "썰" }, Modifier.weight(1f))
                        StatusButton("연작", Icons.Default.LibraryBooks, storyTypeState == "연작", { storyTypeState = "연작" }, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
                // 제목
                FormTextField(label = "제목 *", value = titleText, onValueChange = { if(it.length <= 50) titleText = it }, placeholder = "작품 제목을 입력해주세요.", maxLength = 50)
                Spacer(modifier = Modifier.height(24.dp))

                // 소제목
                if(selectedCategory == "단편/썰 서재") {
                    FormTextField(
                        label = "소제목 (선택)",
                        value = subtitleText,
                        onValueChange = { if (it.length <= 50) subtitleText = it },
                        placeholder = "소제목을 입력해주세요. (없으면 출력X)",
                        maxLength = 50
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // 작가 이름
                FormTextField(label = "작가 이름 *", value = authorText, onValueChange = { if(it.length <= 30) authorText = it }, placeholder = "작가 이름을 입력해주세요.", maxLength = 30)
                Spacer(modifier = Modifier.height(24.dp))

                // 플랫폼
                Text("플랫폼 (복수 선택)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                Spacer(modifier = Modifier.height(8.dp))

                Box {
                    OutlinedTextField(
                        value = selectedPlatforms.joinToString(", "),
                        onValueChange = {},
                        readOnly = true,
                        placeholder = { Text("플랫폼을 선택하세요", color = onSurfaceVariant, fontSize = 14.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = { platformExpanded = !platformExpanded }) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = onSurfaceColor)
                            }
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = surfaceColor,
                            unfocusedContainerColor = surfaceColor,
                            focusedIndicatorColor = dividerColor,
                            unfocusedIndicatorColor = dividerColor,
                            focusedTextColor = onSurfaceColor,
                            unfocusedTextColor = onSurfaceColor
                        )
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { platformExpanded = true }
                    )
                    DropdownMenu(
                        expanded = platformExpanded,
                        onDismissRequest = { platformExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.9f).background(surfaceColor)
                    ) {
                        platformOptions.forEach { platform ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = selectedPlatforms.contains(platform),
                                            onCheckedChange = null
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(platform, color = onSurfaceColor)
                                    }
                                },
                                onClick = {
                                    selectedPlatforms = if (selectedPlatforms.contains(platform)) {
                                        selectedPlatforms - platform
                                    } else {
                                        selectedPlatforms + platform
                                    }
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))

                // 연재 유형
                Text("연재 유형 *", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusButton("연재중", Icons.Default.CalendarToday, statusState == "연재중", { statusState = "연재중" }, Modifier.weight(1f))
                    StatusButton("완결", Icons.Default.CheckCircleOutline, statusState == "완결", { statusState = "완결" }, Modifier.weight(1f))
                    StatusButton("연재중단", Icons.Default.Cancel, statusState == "연재중단", { statusState = "연재중단" }, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(24.dp))

                // 장르
                FormTextField(label = "장르", value = genreText, onValueChange = { if(it.length <= 20) genreText = it }, placeholder = "장르를 입력해주세요. (예: 판타지, 로맨스)", maxLength = 20)
                Spacer(modifier = Modifier.height(24.dp))

                // 텍스트 파일
                Text("텍스트 파일 *", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier
                        .weight(1f)
                        .border(
                            1.dp,
                            dividerColor,
                            RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
                        )
                        .padding(16.dp)) {
                        Text(text = selectedFileName.ifEmpty { "작품의 텍스트 파일을 선택해주세요." }, color = if (selectedFileName.isNotEmpty()) onSurfaceColor else onSurfaceVariant, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        modifier = Modifier
                            .background(
                                primaryColor.copy(alpha = 0.1f),
                                RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)
                            )
                            .border(
                                1.dp,
                                primaryColor.copy(alpha = 0.1f),
                                RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)
                            )
                            .clickable { filePickerLauncher.launch(arrayOf("text/plain")) }
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("파일 찾아보기", color = primaryColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
                Text("여러 파일 선택 또는 폴더 선택이 가능합니다.", fontSize = 12.sp, color = onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                Spacer(modifier = Modifier.height(24.dp))

                // 태그
                FormTextField(label = "태그 (선택)", value = tagText, onValueChange = { if(it.length <= 500) tagText = it }, placeholder = "태그를 입력하고 Enter", maxLength = 500)
                Spacer(modifier = Modifier.height(24.dp))

                // 작품 소개 (단편/썰 서재 제외)
                if (selectedCategory != "단편/썰 서재") {
                    Text("작품 소개 (선택)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = descriptionText,
                        onValueChange = { if(it.length <= 500) descriptionText = it },
                        placeholder = { Text("작품에 대한 간단한 소개를 입력해주세요.", color = onSurfaceVariant, fontSize = 14.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = surfaceColor,
                            unfocusedContainerColor = surfaceColor,
                            focusedIndicatorColor = dividerColor,
                            unfocusedIndicatorColor = dividerColor,
                            focusedTextColor = onSurfaceColor,
                            unfocusedTextColor = onSurfaceColor
                        ),
                        supportingText = { Text("${descriptionText.length}/500", color = onSurfaceColor, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth()) }
                    )
                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NovelEditScreen(
    novelId: Long,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val settingsManager = remember { SettingsManager(context) }

    val libraryPlatforms by settingsManager.libraryPlatformsFlow.collectAsState(initial = emptySet())
    val parodyPlatforms by settingsManager.parodyPlatformsFlow.collectAsState(initial = emptySet())
    val shortStoryPlatforms by settingsManager.shortStoryPlatformsFlow.collectAsState(initial = emptySet())

    var selectedCategory by remember { mutableStateOf("내 서재") }
    var titleText by remember { mutableStateOf("") }
    var authorText by remember { mutableStateOf("") }
    var genreText by remember { mutableStateOf("") }
    var statusState by remember { mutableStateOf("연재중") }
    var descriptionText by remember { mutableStateOf("") }

    var originalWorkText by remember { mutableStateOf("") }
    var storyTypeState by remember { mutableStateOf("단편") }
    var subtitleText by remember { mutableStateOf("") }

    // 태그를 리스트 형태로 관리하기 위한 변수
    var tagList by remember { mutableStateOf(listOf<String>()) }
    var tagInput by remember { mutableStateOf("") }

    var selectedPlatforms by remember { mutableStateOf(setOf<String>()) }
    var platformExpanded by remember { mutableStateOf(false) }

    // 선택된 카테고리에 따라 플랫폼 옵션을 동적으로 변경
    val platformOptions = if (selectedCategory == "패러디 서재") {
        parodyPlatforms.map { it.split("|")[0] }
    } else if (selectedCategory == "단편/썰 서재") {
        shortStoryPlatforms.map { it.split("|")[0] }
    } else {
        libraryPlatforms.map { it.split("|")[0] }
    }

    // 카테고리가 변경될 때, 새 플랫폼 목록에 없는 기존 선택 항목 초기화
    LaunchedEffect(selectedCategory) {
        selectedPlatforms = selectedPlatforms.filter { it in platformOptions }.toSet()
    }

    var coverUri by remember { mutableStateOf<Uri?>(null) }
    var existingCoverPath by remember { mutableStateOf<String?>(null) }
    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) coverUri = uri
    }

    // 구간 표지 리스트 상태
    var coverIntervals by remember { mutableStateOf(listOf<CoverIntervalData>()) }
    var currentIntervalIndexForPicker by remember { mutableStateOf(-1) }

    // 구간 표지용 이미지 런처
    val intervalImagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && currentIntervalIndexForPicker >= 0) {
            val newList = coverIntervals.toMutableList()
            newList[currentIntervalIndexForPicker] = newList[currentIntervalIndexForPicker].copy(imageUri = uri)
            coverIntervals = newList
        }
    }

    var isSaving by remember { mutableStateOf(false) }
    var showTitleOnCover by remember { mutableStateOf(false) }

    var showTempCovers by remember { mutableStateOf(false) }

    // 데이터를 불러오기 전 화면을 가려줄 로딩 상태 변수 추가
    var isLoading by remember { mutableStateOf(true) }

    // 테마 연동 색상 변수 추가
    val surfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
    val onSurfaceColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val primaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val onSurfaceVariant = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = onSurfaceColor.copy(alpha = 0.1f)

    // DB에서 기존 데이터 로드하여 폼에 채우기
    LaunchedEffect(novelId) {
        database.novelDao().getNovelById(novelId).collect { novel ->
            if (novel != null) {
                selectedCategory = novel.category
                titleText = novel.title
                authorText = novel.author
                genreText = novel.genre
                statusState = novel.status
                // 쉼표로 분리된 기존 태그 문자열을 리스트로 변환
                tagList = novel.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                descriptionText = novel.description

                originalWorkText = novel.originalWork
                storyTypeState = novel.storyType.ifBlank { "단편" }
                subtitleText = novel.subTitle

                existingCoverPath = novel.coverImagePath
                selectedPlatforms = novel.platform.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

                existingCoverPath?.let { path ->
                    val fileName = File(path).name
                    if (fileName.startsWith("cover_textres_")) {
                        showTempCovers = true
                        showTitleOnCover = true
                        // 파일명에서 리소스 ID 추출 후 coverUri에 원본 이미지 할당
                        val resIdStr = fileName.split("_").getOrNull(2)
                        if (resIdStr != null) {
                            coverUri = Uri.parse("android.resource://${context.packageName}/$resIdStr")
                        }
                    } else if (fileName.startsWith("cover_text_")) {
                        showTempCovers = true
                        showTitleOnCover = true
                    }
                }

                // 데이터 할당이 모두 끝나면 로딩 화면 해제
                isLoading = false
            }
        }
    }

    // 기존 구간 표지 로드
    LaunchedEffect(novelId, existingCoverPath) {
        database.novelDao().getChapterCoversByNovelId(novelId).collect { covers ->
            if (covers.isEmpty()) {
                // 표지 구간이 없으면 기본 구간 1개 노출
                coverIntervals = listOf(CoverIntervalData(startChapter = "1", endChapter = "", existingPath = existingCoverPath))
            } else {
                coverIntervals = covers.map { cover ->
                    CoverIntervalData(
                        startChapter = cover.startChapter.toString(),
                        endChapter = cover.endChapter.toString(),
                        existingPath = cover.coverImagePath
                    )
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("작품 정보 수정", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = primaryColor) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "취소", tint = primaryColor) }
                },
                actions = {
                    TextButton(onClick = {
                        if (isSaving || titleText.isBlank() || authorText.isBlank()) {
                            Toast.makeText(context, "필수 항목(* 표시)을 입력해주세요.", Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }
                        isSaving = true

                        coroutineScope.launch(Dispatchers.IO) {
                            val finalCoverPath = if (coverUri != null) {
                                if (showTitleOnCover && titleText.isNotBlank()) {
                                    saveImageWithTextToInternalStorage(context, coverUri!!, titleText) ?: saveImageToInternalStorage(context, coverUri!!)
                                } else {
                                    saveImageToInternalStorage(context, coverUri!!)
                                }
                            } else {
                                if (showTitleOnCover && titleText.isNotBlank() && existingCoverPath != null) {
                                    val fileName = File(existingCoverPath!!).name
                                    // 이미 글자가 합성된 이미지인 경우 추가 합성을 차단하여 글자 겹침 현상 방지
                                    if (fileName.startsWith("cover_text")) {
                                        existingCoverPath
                                    } else {
                                        val fileUri = Uri.fromFile(File(existingCoverPath))
                                        saveImageWithTextToInternalStorage(context, fileUri, titleText) ?: existingCoverPath
                                    }
                                } else {
                                    existingCoverPath
                                }
                            }

                            // 리스트로 관리되던 태그를 다시 쉼표 문자열로 결합하여 쿼리 실행
                            val finalTags = tagList.joinToString(", ")

                            database.openHelper.writableDatabase.execSQL(
                                "UPDATE novels SET title=?, author=?, category=?, genre=?, status=?, tags=?, description=?, platform=?, coverImagePath=?, originalWork=?, storyType=?, subTitle=? WHERE id=?",
                                arrayOf(titleText, authorText, selectedCategory, genreText, statusState, finalTags, descriptionText, selectedPlatforms.joinToString(", "), finalCoverPath, originalWorkText, storyTypeState, subtitleText, novelId)
                            )

                            database.novelDao().deleteChapterCoversByNovelId(novelId)
                            val newIntervals = coverIntervals.mapNotNull { interval ->
                                val start = interval.startChapter.toIntOrNull()
                                val end = interval.endChapter.toIntOrNull()
                                val finalPath = if (interval.imageUri != null) {
                                    saveImageToInternalStorage(context, interval.imageUri!!)
                                } else {
                                    interval.existingPath
                                }

                                if (start != null && end != null && finalPath != null) {
                                    com.example.novelviewer.data.ChapterCoverEntity(
                                        novelId = novelId,
                                        startChapter = start,
                                        endChapter = end,
                                        coverImagePath = finalPath
                                    )
                                } else null
                            }

                            if (newIntervals.isNotEmpty()) {
                                database.novelDao().insertChapterCovers(newIntervals)
                            }

                            withContext(Dispatchers.Main) {
                                isSaving = false
                                Toast.makeText(context, "작품이 수정되었습니다.", Toast.LENGTH_SHORT).show()
                                onBack()
                            }
                        }
                    }) {
                        Text("저장", fontWeight = FontWeight.Bold, color = primaryColor, fontSize = 16.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = surfaceColor)
            )
        },
        containerColor = surfaceColor
    ) { innerPadding ->
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = primaryColor)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(scrollState)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Spacer(modifier = Modifier.height(16.dp))

                    // 단편/썰 서재가 아닐 때만 표지 표시
                    if (selectedCategory != "단편/썰 서재") {
                        // 표지 렌더링 및 임시 표지 선택 기능 교체
                        Text("표지", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                        Spacer(modifier = Modifier.height(8.dp))

                        val tempCovers = listOf(
                            R.drawable.no_cover_image1, R.drawable.no_cover_image2,
                            R.drawable.no_cover_image3, R.drawable.no_cover_image4,
                            R.drawable.no_cover_image5, R.drawable.no_cover_image6,
                            R.drawable.no_cover_image7, R.drawable.no_cover_image8
                        )

                        Row(modifier = Modifier.fillMaxWidth()) {
                            // 좌측: 미리보기 및 버튼
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .height(180.dp)
                                        .background(primaryColor.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                        .border(1.dp, dividerColor, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val displayModel = coverUri ?: existingCoverPath
                                    if (displayModel != null) {
                                        AsyncImage(
                                            model = displayModel,
                                            contentDescription = "대표 표지",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                                        )
                                        // 텍스트 미리보기 오버레이
                                        if (showTitleOnCover && titleText.isNotBlank()) {
                                            Text(
                                                text = titleText,
                                                color = Color.White,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                style = androidx.compose.ui.text.TextStyle(
                                                    shadow = androidx.compose.ui.graphics.Shadow(
                                                        color = Color.Black,
                                                        offset = Offset(2f, 2f),
                                                        blurRadius = 4f
                                                    )
                                                ),
                                                modifier = Modifier.padding(8.dp).align(Alignment.Center)
                                            )
                                        }
                                    } else {
                                        Text("표지", color = onSurfaceVariant, fontSize = 12.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { imagePickerLauncher.launch("image/*") },
                                    modifier = Modifier.width(150.dp).height(32.dp),
                                    contentPadding = PaddingValues(0.dp),
                                    border = BorderStroke(1.dp, dividerColor)
                                ) {
                                    Text("표지 등록", fontSize = 12.sp, color = onSurfaceColor)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedButton(
                                    onClick = { showTempCovers = !showTempCovers },
                                    modifier = Modifier.width(150.dp).height(32.dp),
                                    contentPadding = PaddingValues(0.dp),
                                    border = BorderStroke(1.dp, dividerColor)
                                ) {
                                    Text("임시 표지 등록", fontSize = 12.sp, color = onSurfaceColor)
                                }
                            }
                            Spacer(modifier = Modifier.width(16.dp))

                            // 우측: 임시 표지 템플릿 리스트 및 제목 표시 옵션
                            if (showTempCovers) {
                                Column(modifier = Modifier.weight(1f)) {
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        tempCovers.forEach { resId ->
                                            Image(
                                                painter = painterResource(id = resId),
                                                contentDescription = "임시 표지",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .width(50.dp)
                                                    .height(70.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .border(1.dp, dividerColor, RoundedCornerShape(4.dp))
                                                    .clickable {
                                                        coverUri =
                                                            Uri.parse("android.resource://${context.packageName}/$resId")
                                                    }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))

                                    // 표지 제목 표시 체크박스
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable {
                                            showTitleOnCover = !showTitleOnCover
                                        }
                                    ) {
                                        Checkbox(
                                            checked = showTitleOnCover,
                                            onCheckedChange = { showTitleOnCover = it },
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("표지에 제목 띄우기", fontSize = 13.sp, color = onSurfaceColor)
                                    }
                                }
                            }
                        }
                        Text(
                            text = "이 표지는 서재와 작품 정보에 출력되는 기본(대표) 표지입니다.",
                            color = onSurfaceVariant,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    if (selectedCategory == "단편/썰 서재") {
                        FormTextField(label = "원작명 *", value = originalWorkText, onValueChange = { if(it.length <= 50) originalWorkText = it }, placeholder = "원작명을 입력해주세요.", maxLength = 50)
                        Spacer(modifier = Modifier.height(24.dp))

                        Text("작품 종류 *", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusButton("단편", Icons.Default.Book, storyTypeState == "단편", { storyTypeState = "단편" }, Modifier.weight(1f))
                            StatusButton("썰", Icons.Default.Edit, storyTypeState == "썰", { storyTypeState = "썰" }, Modifier.weight(1f))
                            StatusButton("연작", Icons.Default.LibraryBooks, storyTypeState == "연작", { storyTypeState = "연작" }, Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    FormTextField(label = "제목 *", value = titleText, onValueChange = { if(it.length <= 50) titleText = it }, placeholder = "작품 제목을 입력해주세요.", maxLength = 50)
                    Spacer(modifier = Modifier.height(24.dp))

                    if (selectedCategory == "단편/썰 서재") {
                        FormTextField(label = "소제목 (선택)", value = subtitleText, onValueChange = { if (it.length <= 50) subtitleText = it }, placeholder = "소제목을 입력해주세요. (없으면 출력X)", maxLength = 50)
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    FormTextField(label = "작가 이름 *", value = authorText, onValueChange = { if(it.length <= 30) authorText = it }, placeholder = "작가 이름을 입력해주세요.", maxLength = 30)
                    Spacer(modifier = Modifier.height(24.dp))

                    Text("플랫폼 (복수 선택)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                    Spacer(modifier = Modifier.height(8.dp))

                    Box {
                        OutlinedTextField(
                            value = selectedPlatforms.joinToString(", "),
                            onValueChange = {},
                            readOnly = true,
                            placeholder = { Text("플랫폼을 선택하세요", color = onSurfaceVariant, fontSize = 14.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = { platformExpanded = !platformExpanded }) {
                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = onSurfaceColor)
                                }
                            },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = surfaceColor,
                                unfocusedContainerColor = surfaceColor,
                                focusedIndicatorColor = dividerColor,
                                unfocusedIndicatorColor = dividerColor,
                                focusedTextColor = onSurfaceColor,
                                unfocusedTextColor = onSurfaceColor
                            )
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { platformExpanded = true }
                        )
                        DropdownMenu(
                            expanded = platformExpanded,
                            onDismissRequest = { platformExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.9f).background(surfaceColor)
                        ) {
                            platformOptions.forEach { platform ->
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = selectedPlatforms.contains(platform),
                                                onCheckedChange = null
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(platform, color = onSurfaceColor)
                                        }
                                    },
                                    onClick = {
                                        selectedPlatforms = if (selectedPlatforms.contains(platform)) {
                                            selectedPlatforms - platform
                                        } else {
                                            selectedPlatforms + platform
                                        }
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    Text("연재 유형 *", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusButton("연재중", Icons.Default.CalendarToday, statusState == "연재중", { statusState = "연재중" }, Modifier.weight(1f))
                        StatusButton("완결", Icons.Default.CheckCircleOutline, statusState == "완결", { statusState = "완결" }, Modifier.weight(1f))
                        StatusButton("연재중단", Icons.Default.Cancel, statusState == "연재중단", { statusState = "연재중단" }, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    FormTextField(label = "장르", value = genreText, onValueChange = { if(it.length <= 20) genreText = it }, placeholder = "장르를 입력해주세요. (예: 판타지, 로맨스)", maxLength = 20)
                    Spacer(modifier = Modifier.height(24.dp))

                    // 태그 폼 변경
                    Text("태그 (선택)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = { newValue ->
                            if (newValue.endsWith(",") || newValue.endsWith("\n") || newValue.endsWith(" ")) {
                                val newTag = newValue.dropLast(1).trim()
                                if (newTag.isNotEmpty() && !tagList.contains(newTag)) {
                                    tagList = tagList + newTag
                                }
                                tagInput = ""
                            } else {
                                if (newValue.length <= 50) tagInput = newValue
                            }
                        },
                        placeholder = { Text("태그 입력 (쉼표 또는 엔터로 구분)", color = onSurfaceVariant, fontSize = 14.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            val newTag = tagInput.trim()
                            if (newTag.isNotEmpty() && !tagList.contains(newTag)) {
                                tagList = tagList + newTag
                            }
                            tagInput = ""
                        }),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = surfaceColor,
                            unfocusedContainerColor = surfaceColor,
                            focusedIndicatorColor = dividerColor,
                            unfocusedIndicatorColor = dividerColor,
                            focusedTextColor = onSurfaceColor,
                            unfocusedTextColor = onSurfaceColor
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // 등록된 태그 칩 노출
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        tagList.forEach { tag ->
                            Box(modifier = Modifier.background(primaryColor.copy(alpha = 0.1f), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("# $tag", fontSize = 13.sp, color = primaryColor)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Default.Close, contentDescription = "삭제", modifier = Modifier.size(14.dp).clickable { tagList = tagList - tag }, tint = primaryColor)
                                }

                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    // 작품 소개 (단편/썰 서재 제외)
                    if (selectedCategory != "단편/썰 서재") {
                        Text("작품 소개 (선택)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = descriptionText,
                            onValueChange = { if(it.length <= 500) descriptionText = it },
                            placeholder = { Text("작품에 대한 간단한 소개를 입력해주세요.", color = onSurfaceVariant, fontSize = 14.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = surfaceColor,
                                unfocusedContainerColor = surfaceColor,
                                focusedIndicatorColor = dividerColor,
                                unfocusedIndicatorColor = dividerColor,
                                focusedTextColor = onSurfaceColor,
                                unfocusedTextColor = onSurfaceColor
                            ),
                            supportingText = { Text("${descriptionText.length}/500", color = onSurfaceColor, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth()) }
                        )
                        Spacer(modifier = Modifier.height(40.dp))
                    }

                    // 단편/썰 서재가 아닐 때만 표지 관리 영역 표시
                    if (selectedCategory != "단편/썰 서재") {
                        HorizontalDivider(modifier = Modifier.fillMaxWidth(), thickness = 1.dp, color = dividerColor)
                        Spacer(modifier = Modifier.height(24.dp))

                        Text("표지 관리", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = onSurfaceColor)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("특정 회차부터 표지가 변경되도록 설정할 수 있습니다.", color = onSurfaceVariant, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(16.dp))

                        coverIntervals.forEachIndexed { index, interval ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(50.dp)
                                        .height(72.dp)
                                        .background(primaryColor.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                        .border(1.dp, dividerColor, RoundedCornerShape(4.dp))
                                        .clickable {
                                            currentIntervalIndexForPicker = index
                                            intervalImagePickerLauncher.launch("image/*")
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val intCoverModel = interval.imageUri ?: interval.existingPath
                                    if (intCoverModel != null) {
                                        AsyncImage(
                                            model = intCoverModel,
                                            contentDescription = "구간 표지",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp))
                                        )
                                    } else {
                                        Icon(Icons.Default.Add, contentDescription = null, tint = onSurfaceVariant, modifier = Modifier.size(24.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))

                                BasicTextField(
                                    value = interval.startChapter,
                                    onValueChange = { newText ->
                                        val newList = coverIntervals.toMutableList()
                                        newList[index] = newList[index].copy(startChapter = newText.filter { it.isDigit() })
                                        coverIntervals = newList
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                                    modifier = Modifier.width(50.dp).border(1.dp, dividerColor, RoundedCornerShape(4.dp)).padding(8.dp),
                                    textStyle = androidx.compose.ui.text.TextStyle(textAlign = TextAlign.Center, color = onSurfaceColor)
                                )
                                Text(" 화 부터", fontSize = 12.sp, color = onSurfaceColor, modifier = Modifier.padding(horizontal = 8.dp))

                                BasicTextField(
                                    value = interval.endChapter,
                                    onValueChange = { newText ->
                                        val newList = coverIntervals.toMutableList()
                                        newList[index] = newList[index].copy(endChapter = newText.filter { it.isDigit() })
                                        coverIntervals = newList
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                                    modifier = Modifier.width(50.dp).border(1.dp, dividerColor, RoundedCornerShape(4.dp)).padding(8.dp),
                                    textStyle = androidx.compose.ui.text.TextStyle(textAlign = TextAlign.Center, color = onSurfaceColor)
                                )
                                Text(" 화 까지", fontSize = 12.sp, color = onSurfaceColor, modifier = Modifier.padding(horizontal = 8.dp))

                                Spacer(modifier = Modifier.weight(1f))

                                OutlinedButton(
                                    onClick = {
                                        val newList = coverIntervals.toMutableList()
                                        newList.add(CoverIntervalData())
                                        coverIntervals = newList
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryColor),
                                    border = BorderStroke(1.dp, primaryColor)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("구간 추가", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }

                                Spacer(modifier = Modifier.height(40.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}