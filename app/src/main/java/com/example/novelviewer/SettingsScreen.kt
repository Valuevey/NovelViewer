package com.example.novelviewer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

@Composable
fun SettingScreen(
    onNavigateToPlatformManagement: () -> Unit
) {
    val pointColor = MaterialTheme.colorScheme.primary
    val backgroundColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = onSurfaceColor.copy(alpha = 0.1f)
    val primaryContainerColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer
    val primaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary

    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }
    val coroutineScope = rememberCoroutineScope()

    val isDarkMode by settingsManager.isDarkModeFlow.collectAsState(initial = false)
    val selectedScreen by settingsManager.startScreenFlow.collectAsState(initial = "내 서재")

    // 백업 매니저, 경로 상태, 처리 중 상태 변수
    val backupPath by settingsManager.backupPathFlow.collectAsState(initial = null)
    val backupManager = remember { BackupManager(context) }
    var isProcessing by remember { mutableStateOf(false) }

    // 최근 백업 날짜 상태 변수
    var recentBackupDate by remember { mutableStateOf("기록 없음") }

    var showAppInfoDialog by remember { mutableStateOf(false) }

    // 백업 경로가 있거나 처리 상태가 변할 때 최신 파일 스캔
    LaunchedEffect(backupPath, isProcessing) {
        if (backupPath != null && !isProcessing) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val folderUri = android.net.Uri.parse(backupPath!!)
                    val documentFile = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, folderUri)
                    val latestFile = documentFile?.listFiles()?.filter {
                        it.name?.startsWith("NovelViewer_Backup_") == true && it.name?.endsWith(".json") == true
                    }?.maxByOrNull { it.lastModified() }

                    if (latestFile != null) {
                        val formatter = java.text.SimpleDateFormat("yyyy. MM. dd. (E) HH:mm", java.util.Locale.KOREAN)
                        recentBackupDate = formatter.format(java.util.Date(latestFile.lastModified()))
                    } else {
                        recentBackupDate = "기록 없음"
                    }
                } catch (e: Exception) {
                    recentBackupDate = "확인 불가"
                }
            }
        }
    }

    // 백업 목록 팝업 관리를 위한 상태 변수
    var showBackupListDialog by remember { mutableStateOf(false) }
    var backupFilesList by remember { mutableStateOf<List<androidx.documentfile.provider.DocumentFile>>(emptyList()) }
    var isLoadingList by remember { mutableStateOf(false) }

    // 캐시 삭제 팝업 관리를 위한 상태 변수 추가
    var showCacheClearDialog by remember { mutableStateOf(false) }
    var isClearingCache by remember { mutableStateOf(false) }

    // 복원용 파일 선택기(런처)
    val restoreLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isProcessing = true
                val success = backupManager.importBackup(uri)
                isProcessing = false
                if (success) android.widget.Toast.makeText(context, "데이터가 성공적으로 복원되었습니다.", android.widget.Toast.LENGTH_SHORT).show()
                else android.widget.Toast.makeText(context, "복원에 실패했습니다. 파일을 확인해주세요.", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        // 상단 바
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
                text = "설정",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
                modifier = Modifier.weight(1f).padding(start = 8.dp)
            )
        }

        // 설정 내용 영역
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // 1. 데이터 백업 카드
            item {
                SettingsCard(surfaceColor, dividerColor) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SettingItemHeader(
                            icon = Icons.Default.CloudUpload,
                            title = "데이터 백업",
                            description = "매일 오전 0시에 자동으로 백업됩니다.\n최근 30개의 백업 기록이 보관됩니다.",
                            iconBgColor = pointColor.copy(alpha = 0.1f),
                            iconTintColor = pointColor,
                            onSurfaceColor = onSurfaceColor,
                            onSurfaceVariant = onSurfaceVariant,
                            onClick = {}
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, tint = onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("최근 백업: $recentBackupDate", fontSize = 13.sp, color = onSurfaceVariant) // ⭕️ 상태 변수 연동
                            }
                            Box(
                                modifier = Modifier
                                    .border(1.dp, pointColor, RoundedCornerShape(4.dp))
                                    .clickable { // 백업 로직 연결
                                        if (isProcessing) return@clickable
                                        if (backupPath != null) {
                                            coroutineScope.launch {
                                                isProcessing = true
                                                val success = backupManager.exportBackup(backupPath!!)
                                                isProcessing = false
                                                if (success) android.widget.Toast.makeText(context, "백업이 완료되었습니다.", android.widget.Toast.LENGTH_SHORT).show()
                                                else android.widget.Toast.makeText(context, "백업에 실패했습니다.", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        } else {
                                            android.widget.Toast.makeText(context, "저장 위치가 설정되지 않았습니다.", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(if(isProcessing) "처리 중..." else "지금 백업하기", fontSize = 12.sp, color = pointColor) // 상태 텍스트 연동
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, pointColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .clickable {
                                    if (backupPath != null) {
                                        showBackupListDialog = true // 팝업 띄우기 활성화
                                    } else {
                                        android.widget.Toast.makeText(context, "저장 위치가 설정되지 않았습니다.", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = pointColor, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("백업 목록 확인하기", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("저장된 백업 기록을 확인할 수 있습니다.", fontSize = 13.sp, color = onSurfaceVariant)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        // 안내 문구
                        val guideTexts = listOf(
                            "매일 오전 0시에 자동으로 백업이 생성됩니다.",
                            "백업 기록은 최근 30개까지 보관되며, 30개를 초과할 경우 가장 오래된 백업부터 자동으로 삭제됩니다.",
                            "원할 때 수동으로 백업을 생성할 수 있습니다."
                        )
                        guideTexts.forEach { text ->
                            Row(modifier = Modifier.padding(bottom = 4.dp)) {
                                Text("•", fontSize = 12.sp, color = onSurfaceVariant, modifier = Modifier.padding(end = 4.dp))
                                Text(text, fontSize = 12.sp, color = onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // 2. 데이터 복원 및 캐시 삭제 카드
            item {
                SettingsCard(surfaceColor, dividerColor) {
                    Column {
                        SettingItemRow(
                            icon = Icons.Default.CloudDownload,
                            title = "데이터 복원",
                            description = "백업 파일을 선택하여 서재 데이터를 복원합니다.",
                            iconBgColor = pointColor.copy(alpha = 0.1f),
                            iconTintColor = pointColor,
                            onSurfaceColor = onSurfaceColor,
                            onSurfaceVariant = onSurfaceVariant,
                            onClick = { restoreLauncher.launch(arrayOf("application/json")) } // 런처 실행 연결
                        )
                        HorizontalDivider(color = dividerColor)
                        SettingItemRow(
                            icon = Icons.Default.DeleteOutline,
                            title = "캐시 삭제",
                            description = "임시 데이터를 삭제하여 용량을 확보합니다.",
                            iconBgColor = pointColor.copy(alpha = 0.1f),
                            iconTintColor = pointColor,
                            onSurfaceColor = onSurfaceColor,
                            onSurfaceVariant = onSurfaceVariant,
                            onClick = { showCacheClearDialog = true }
                        )
                    }
                }
            }

            // 3. 다크 모드 카드
            item {
                SettingsCard(surfaceColor, dividerColor) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(pointColor.copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.DarkMode, contentDescription = null, tint = pointColor)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("다크 모드", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("앱의 테마를 다크 모드로 변경합니다.", fontSize = 13.sp, color = onSurfaceVariant)
                        }
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { isChecked ->
                                coroutineScope.launch { settingsManager.saveDarkMode(isChecked) }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = pointColor)
                        )
                    }
                }
            }

            // 4. 시작 화면 지정 카드
            item {
                SettingsCard(surfaceColor, dividerColor) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(pointColor.copy(alpha = 0.1f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Home, contentDescription = null, tint = pointColor)
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text("시작 화면 지정", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("앱을 켤 때 가장 먼저 표시할 기본 화면을 지정합니다.", fontSize = 13.sp, color = onSurfaceVariant)
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        val screens = listOf(
                            Pair("내 서재", Icons.Default.BookmarkBorder),
                            Pair("패러디 서재", Icons.Default.PeopleOutline),
                            Pair("단편/썰 서재", Icons.Default.Article),
                            Pair("작품 추가", Icons.Default.AddCircleOutline),
                            Pair("설정", Icons.Default.Settings)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            screens.forEach { (title, icon) ->
                                val isSelected = selectedScreen == title
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp)
                                        .height(70.dp)
                                        .background(
                                            if(isSelected) pointColor.copy(alpha = 0.1f) else Color.Transparent,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .border(
                                            1.dp,
                                            if(isSelected) pointColor else dividerColor,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            coroutineScope.launch { settingsManager.saveStartScreen(title) }
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = title,
                                        tint = if(isSelected) pointColor else onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = title,
                                        fontSize = 10.sp,
                                        color = if(isSelected) pointColor else onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // 플랫폼 관리 카드 (시작 화면 지정과 앱 정보 사이)
            item {
                SettingsCard(surfaceColor, dividerColor) {
                    SettingItemRow(
                        icon = Icons.Default.Public,
                        title = "플랫폼 관리",
                        description = "각 서재별로 사용하는 플랫폼을 추가하고 관리합니다.",
                        iconBgColor = pointColor.copy(alpha = 0.1f),
                        iconTintColor = pointColor,
                        onSurfaceColor = onSurfaceColor,
                        onSurfaceVariant = onSurfaceVariant,
                        onClick = { onNavigateToPlatformManagement() }
                    )
                }
            }

            // 5. 앱 정보 카드
            item {
                SettingsCard(surfaceColor, dividerColor) {
                    val versionName = try {
                        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
                    } catch (e: Exception) {
                        "1.0.0"
                    }

                    SettingItemRow(
                        icon = Icons.Default.Info,
                        title = "앱 정보",
                        description = "현재 버전: v$versionName\n오픈소스 라이선스 고지를 확인할 수 있습니다.",
                        iconBgColor = pointColor.copy(alpha = 0.1f),
                        iconTintColor = pointColor,
                        onSurfaceColor = onSurfaceColor,
                        onSurfaceVariant = onSurfaceVariant,
                        onClick = { showAppInfoDialog = true }
                    )
                }
            }
        }

        // 백업 파일 목록을 보여주는 팝업 창
        if (showBackupListDialog && backupPath != null) {
            // 비동기로 폴더 내부의 파일 목록 읽어오기
            LaunchedEffect(backupPath) {
                isLoadingList = true
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        val folderUri = android.net.Uri.parse(backupPath!!)
                        val documentFile = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, folderUri)
                        // JSON 백업 파일만 필터링 후 최신순 정렬
                        val files = documentFile?.listFiles()?.filter {
                            it.name?.startsWith("NovelViewer_Backup_") == true && it.name?.endsWith(".json") == true
                        }?.sortedByDescending { it.lastModified() } ?: emptyList()
                        backupFilesList = files
                    } catch(e: Exception) {
                        backupFilesList = emptyList()
                    }
                    isLoadingList = false
                }
            }

            AlertDialog(
                onDismissRequest = { showBackupListDialog = false },
                title = { Text("백업 파일 목록", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = onSurfaceColor) },
                containerColor = surfaceColor,
                text = {
                    if (isLoadingList) {
                        Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = pointColor)
                        }
                    } else if (backupFilesList.isEmpty()) {
                        Text("저장된 백업 파일이 없습니다.", color = onSurfaceVariant)
                    } else {
                        androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                            items(backupFilesList, key = { it.uri.toString() }) { file ->
                                val index = backupFilesList.indexOf(file)
                                val formatter = remember { java.text.SimpleDateFormat("yyyy.MM.dd HH:mm", java.util.Locale.KOREAN) }
                                val date = formatter.format(java.util.Date(file.lastModified()))

                                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                    Text(file.name ?: "Unknown", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(date, fontSize = 12.sp, color = onSurfaceVariant)
                                }
                                if (index < backupFilesList.size - 1) {
                                    HorizontalDivider(color = dividerColor)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showBackupListDialog = false }) {
                        Text("닫기", color = pointColor, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        //  앱 정보 및 오픈소스 라이선스 다이얼로그
        if (showAppInfoDialog) {
            val versionName = try {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
            } catch (e: Exception) {
                "1.0.0"
            }

            AlertDialog(
                onDismissRequest = { showAppInfoDialog = false },
                title = { Text("앱 정보", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = onSurfaceColor) },
                containerColor = surfaceColor,
                text = {
                    androidx.compose.foundation.text.selection.SelectionContainer {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 400.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text("NovelViewer v$versionName", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = onSurfaceColor)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("개인 소장용 웹소설 뷰어 및 서재 관리 앱입니다.", fontSize = 13.sp, color = onSurfaceVariant)

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = dividerColor)
                            Spacer(modifier = Modifier.height(16.dp))

                            // 피드백 및 이메일 영역 추가
                            Text("피드백 및 버그 제보", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "문의사항이나 오류 제보는 아래 이메일로 보내주시기 바랍니다.\nseohyun13357@gmail.com",
                                fontSize = 12.sp,
                                color = onSurfaceVariant,
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = dividerColor)
                            Spacer(modifier = Modifier.height(16.dp))

                            Text("오픈소스 라이선스", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "• Coil (Square, Inc.)\n- Apache License 2.0\n\n• Android Jetpack / Room / Compose\n- Apache License 2.0",
                                fontSize = 12.sp,
                                color = onSurfaceVariant,
                                lineHeight = 18.sp
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAppInfoDialog = false }) {
                        Text("확인", color = pointColor, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // 캐시 삭제 다이얼로그 팝업
        if (showCacheClearDialog) {
            AlertDialog(
                onDismissRequest = { if (!isClearingCache) showCacheClearDialog = false },
                title = { Text("캐시 삭제", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = onSurfaceColor) },
                containerColor = surfaceColor,
                text = { Text("데이터베이스와 연결되지 않은 잉여 표지 이미지 파일들을 삭제하여 기기 용량을 확보하시겠습니까?", color = onSurfaceVariant, fontSize = 14.sp) },
                confirmButton = {
                    TextButton(onClick = {
                        if (isClearingCache) return@TextButton
                        isClearingCache = true

                        coroutineScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            val db = com.example.novelviewer.data.AppDatabase.getDatabase(context)
                            val dao = db.novelDao()

                            // DB에 등록된 모든 정상적인 이미지 경로 수집
                            val validNovelCovers = dao.getAllNovelCoverPaths()
                            val validChapterCovers = dao.getAllChapterCoverPaths()
                            val allValidPaths = (validNovelCovers + validChapterCovers).toSet()

                            val filesDir = context.filesDir
                            val files = filesDir.listFiles()
                            var deletedCount = 0

                            files?.forEach { file ->
                                // DB에 존재하지 않는 파일 중, 이미지 포맷(또는 표지 접두사)을 가진 파일 식별 후 삭제
                                if (file.isFile && !allValidPaths.contains(file.absolutePath)) {
                                    val name = file.name
                                    if (name.endsWith(".jpg", ignoreCase = true) ||
                                        name.endsWith(".png", ignoreCase = true) ||
                                        name.startsWith("cover_", ignoreCase = true)
                                    ) {
                                        if (file.delete()) deletedCount++
                                    }
                                }
                            }

                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                isClearingCache = false
                                showCacheClearDialog = false
                                android.widget.Toast.makeText(context, "${deletedCount}개의 불필요한 파일을 삭제했습니다.", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }) {
                        Text(if (isClearingCache) "삭제 중..." else "삭제", color = pointColor, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { if (!isClearingCache) showCacheClearDialog = false }) {
                        Text("취소", color = onSurfaceVariant)
                    }
                }
            )
        }
    }
}

@Composable
fun SettingsCard(surfaceColor: Color, borderColor: Color, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = surfaceColor,
        shadowElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        content()
    }
}

@Composable
fun SettingItemHeader(
    icon: ImageVector,
    title: String,
    description: String,
    iconBgColor: Color,
    iconTintColor: Color,
    onSurfaceColor: Color,
    onSurfaceVariant: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(iconBgColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTintColor)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
            Spacer(modifier = Modifier.height(2.dp))
            Text(description, fontSize = 13.sp, color = onSurfaceVariant)
        }
    }
}

@Composable
fun SettingItemRow(
    icon: ImageVector,
    title: String,
    description: String,
    iconBgColor: Color,
    iconTintColor: Color,
    onSurfaceColor: Color,
    onSurfaceVariant: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(iconBgColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTintColor)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
            Spacer(modifier = Modifier.height(2.dp))
            Text(description, fontSize = 13.sp, color = onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null , tint = onSurfaceVariant)
    }
}