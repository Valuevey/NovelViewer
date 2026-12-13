package com.example.novelviewer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.PeopleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource

@Composable
fun PlatformManagementScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }
    val coroutineScope = rememberCoroutineScope()

    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryContainerColor = MaterialTheme.colorScheme.primaryContainer
    val primaryColor = MaterialTheme.colorScheme.primary
    val dividerColor = onSurfaceColor.copy(alpha = 0.1f)

    // DataStore에서 플랫폼 목록 구독 (데이터 구조: "이름|이미지경로" 또는 "이름")
    val libraryPlatforms by settingsManager.libraryPlatformsFlow.collectAsState(initial = emptySet())
    val parodyPlatforms by settingsManager.parodyPlatformsFlow.collectAsState(initial = emptySet())
    val shortStoryPlatforms by settingsManager.shortStoryPlatformsFlow.collectAsState(initial = emptySet())

    // 삭제 대상 플랫폼을 저장하는 상태 변수
    var platformToDelete by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(primaryContainerColor)
                    .padding(horizontal = 16.dp)
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "뒤로가기", tint = primaryColor)
                }
                Text(
                    text = "플랫폼 관리",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        },
        containerColor = surfaceColor
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = "각 서재별로 사용하는 플랫폼을 추가하고 관리할 수 있습니다.",
                fontSize = 13.sp,
                color = onSurfaceVariant,
                modifier = Modifier.padding(bottom = 24.dp, start = 4.dp)
            )

            PlatformSectionCard(
                title = "내 서재",
                icon = Icons.Default.BookmarkBorder,
                platforms = libraryPlatforms.toList(),
                onSurfaceColor = onSurfaceColor,
                onSurfaceVariant = onSurfaceVariant,
                dividerColor = dividerColor,
                primaryColor = primaryColor,
                surfaceColor = surfaceColor,
                onAddClick = { newPlatform ->
                    coroutineScope.launch { settingsManager.saveLibraryPlatforms(libraryPlatforms + newPlatform) }
                },
                onDeleteClick = { platform ->
                    platformToDelete = "내 서재|$platform" // 서재 이름과 플랫폼 데이터를 묶어서 저장
                }
            )
            Spacer(modifier = Modifier.height(16.dp))

            PlatformSectionCard(
                title = "패러디 서재",
                icon = Icons.Default.PeopleOutline,
                platforms = parodyPlatforms.toList(),
                onSurfaceColor = onSurfaceColor,
                onSurfaceVariant = onSurfaceVariant,
                dividerColor = dividerColor,
                primaryColor = primaryColor,
                surfaceColor = surfaceColor,
                onAddClick = { newPlatform ->
                    coroutineScope.launch { settingsManager.saveParodyPlatforms(parodyPlatforms + newPlatform) }
                },
                onDeleteClick = { platform ->
                    platformToDelete = "패러디 서재|$platform" // 서재 이름과 플랫폼 데이터를 묶어서 저장
                }
            )
            Spacer(modifier = Modifier.height(16.dp))

            PlatformSectionCard(
                title = "단편/썰 서재",
                icon = Icons.Default.Article,
                platforms = shortStoryPlatforms.toList(),
                onSurfaceColor = onSurfaceColor,
                onSurfaceVariant = onSurfaceVariant,
                dividerColor = dividerColor,
                primaryColor = primaryColor,
                surfaceColor = surfaceColor,
                onAddClick = { newPlatform ->
                    coroutineScope.launch { settingsManager.saveShortStoryPlatforms(shortStoryPlatforms + newPlatform) }
                },
                onDeleteClick = { platform ->
                    platformToDelete = "단편/썰 서재|$platform" //서재 이름과 플랫폼 데이터를 묶어서 저장
                }
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        // 삭제 확인 경고 창
        if (platformToDelete != null) {
            val parts = platformToDelete!!.split("|", limit = 2)
            val category = parts[0]
            val platformData = parts[1]
            val platformName = platformData.split("|")[0]

            AlertDialog(
                onDismissRequest = { platformToDelete = null },
                title = { Text("플랫폼 삭제", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = onSurfaceColor) },
                containerColor = surfaceColor,
                text = { Text("'$platformName' 플랫폼을 삭제하시겠습니까?", color = onSurfaceVariant, fontSize = 14.sp) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            coroutineScope.launch {
                                when (category) {
                                    "내 서재" -> settingsManager.saveLibraryPlatforms(libraryPlatforms - platformData)
                                    "패러디 서재" -> settingsManager.saveParodyPlatforms(parodyPlatforms - platformData)
                                    "단편/썰 서재" -> settingsManager.saveShortStoryPlatforms(shortStoryPlatforms - platformData)
                                }
                                platformToDelete = null
                            }
                        }
                    ) {
                        Text("삭제", color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { platformToDelete = null }) {
                        Text("취소", color = onSurfaceVariant)
                    }
                }
            )
        }
    }
}

@Composable
fun PlatformSectionCard(
    title: String,
    icon: ImageVector,
    platforms: List<String>,
    onSurfaceColor: Color,
    onSurfaceVariant: Color,
    dividerColor: Color,
    primaryColor: Color,
    surfaceColor: Color,
    onAddClick: (String) -> Unit,
    onDeleteClick: (String) -> Unit
) {
    var isAdding by remember { mutableStateOf(false) }
    var tempName by remember { mutableStateOf("") }
    var tempImagePath by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current

    // 기본 플랫폼 로고 매핑
    val defaultLogos = mapOf(
        "네이버 시리즈" to R.drawable.logo_series,
        "카카오페이지" to R.drawable.logo_kakao,
        "리디북스" to R.drawable.logo_ridi,
        "조아라" to R.drawable.logo_joara,
        "노벨피아" to R.drawable.logo_novelpia,
        "디리토" to R.drawable.logo_diritto,
        "포스타입" to R.drawable.logo_postype,
        "트위터" to R.drawable.logo_twitter,
        "픽시브" to R.drawable.logo_pixiv
    )

    // 갤러리 이미지 선택 및 로컬 복사 런처
    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: android.net.Uri? ->
        if (uri != null) {
            try {
                val fileName = "platform_logo_${System.currentTimeMillis()}.jpg"
                val file = java.io.File(context.filesDir, fileName)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                }
                tempImagePath = file.absolutePath
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = androidx.compose.foundation.BorderStroke(1.dp, dividerColor)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // 서재 타이틀 영역
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = onSurfaceColor, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("등록된 플랫폼 ${platforms.size}개", fontSize = 12.sp, color = onSurfaceVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // 기존 등록된 플랫폼 목록 렌더링
            platforms.forEach { platformData ->
                val parts = platformData.split("|")
                val name = parts[0]
                val imagePath = parts.getOrNull(1)?.takeIf { it.isNotBlank() }
                val defaultLogoResId = defaultLogos[name]

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .border(1.dp, dividerColor, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(onSurfaceColor.copy(alpha = 0.03f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(onSurfaceColor.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (defaultLogoResId != null) { // 기본 제공 플랫폼 로고 출력
                            Image(
                                painter = painterResource(id = defaultLogoResId),
                                contentDescription = "플랫폼 로고",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                            )
                        } else if (imagePath != null) {
                            // 사용자가 추가한 갤러리 로고 출력
                            coil.compose.AsyncImage(
                                model = imagePath,
                                contentDescription = "플랫폼 로고",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Text(text = name.take(1), fontWeight = FontWeight.Bold, color = onSurfaceColor, fontSize = 16.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = onSurfaceColor, modifier = Modifier.weight(1f))

                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "삭제",
                        tint = onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onDeleteClick(platformData) }
                    )
                }
            }

            // 인라인 폼 (추가 버튼을 눌렀을 때 등장하는 입력 창)
            if (isAdding) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .border(1.dp, primaryColor, RoundedCornerShape(8.dp))
                        .background(surfaceColor)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 로고 이미지 선택 박스
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(onSurfaceColor.copy(alpha = 0.05f))
                            .border(1.dp, dividerColor, RoundedCornerShape(8.dp))
                            .clickable { imagePickerLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (tempImagePath != null) {
                            coil.compose.AsyncImage(
                                model = tempImagePath,
                                contentDescription = "로고 미리보기",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(Icons.Default.Add, contentDescription = null, tint = onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))

                    // 플랫폼 이름 입력 박스
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp) // 로고 박스와 높이 일치
                            .border(1.dp, dividerColor, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        BasicTextField(
                            value = tempName,
                            onValueChange = { if (it.length <= 15) tempName = it },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = onSurfaceColor),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            decorationBox = { innerTextField ->
                                if (tempName.isEmpty()) {
                                    Text("플랫폼 이름", color = onSurfaceVariant, fontSize = 14.sp)
                                }
                                innerTextField()
                            }
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))

                    // 저장(추가) 버튼
                    if (tempName.trim().isNotEmpty()) {
                        Text(
                            text = "추가",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor,
                            modifier = Modifier.clickable {
                                val trimmedName = tempName.trim()
                                val newData = if (tempImagePath != null) "$trimmedName|$tempImagePath" else trimmedName
                                onAddClick(newData)
                                isAdding = false
                                tempName = ""
                                tempImagePath = null
                            }
                        )
                    } else {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "취소",
                            tint = onSurfaceVariant,
                            modifier = Modifier.size(20.dp).clickable {
                                isAdding = false
                                tempName = ""
                                tempImagePath = null
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 점선 추가 버튼
            if (!isAdding) {
                val stroke = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .drawBehind {
                            drawRoundRect(color = dividerColor, style = stroke, cornerRadius = CornerRadius(8.dp.toPx()))
                        }
                        .clickable { isAdding = true },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("플랫폼 추가", fontSize = 14.sp, color = onSurfaceVariant)
                    }
                }
            }
        }
    }
}