package com.example.novelviewer

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


@Composable
fun BackupSettingScreen(
    onSetupComplete: (String) -> Unit   // 설정 완료 시 선택된 경로 전달
) {
    val context = LocalContext.current
    val pointColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant

    // 사용자가 선택한 폴더의 Uri 문자열을 저장하는 상태
    var selectedUriString by remember { mutableStateOf("/storage/emulated/0/Novelier/Backup") }

    // 안드로이드 폴더 선택기(SAF) 런처
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let {
            // 지속적인 권한 획득(앱을 재시작해도 해당 폴더에 접근할 수 있도록 권한 유지)
            val flag = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(it, flag)
            selectedUriString = it.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceColor)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        // 상단 아이콘 및 타이틀
        Icon(
            imageVector = Icons.Default.CloudUpload,
            contentDescription = null,
            tint = pointColor,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "백업 저장 위치 설정",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = onSurfaceColor,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 18.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "백업 기록은 앱 외부의 저장 위치에 보관됩니다.\n앱을 삭제한 후 다시 설치해도 백업을 복원할 수 있습니다.",
            fontSize = 13.sp,
            color = onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 1. 저장 위치 선택 카드
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = surfaceColor),
            border = BorderStroke(1.dp, onSurfaceColor.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(pointColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("1", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("저장 위치 선택", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("백업 데이터를 저장할 폴더를 선택해주세요.", fontSize = 12.sp, color = onSurfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))

                // 경로 표시 박스 및 폴더 선택 버튼
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(surfaceVariantColor, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = pointColor, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = selectedUriString,
                            fontSize = 12.sp,
                            color = onSurfaceColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { folderPickerLauncher.launch(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = pointColor),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("폴더 선택", fontSize = 12.sp, color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 안내 상자
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pointColor.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = pointColor, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("새 폴더를 생성하여 사용하시면 백업 관리가 더 편리합니다.", fontSize = 12.sp, color = onSurfaceColor)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. 안내 사항 카드
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = surfaceColor),
            border = BorderStroke(1.dp, onSurfaceColor.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(pointColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("2", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("안내 사항", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                }
                Spacer(modifier = Modifier.height(16.dp))

                InfoRow(icon = Icons.Default.CheckCircle, title = "앱 삭제 후에도 백업 유지", desc = "앱을 삭제해도 선택한 폴더의 백업 파일은 유지됩니다.")
                Spacer(modifier = Modifier.height(12.dp))
                InfoRow(icon = Icons.Default.Sync, title = "여러 기기에서 복원 가능", desc = "같은 폴더를 선택하면 다른 기기에서도 백업을 복원할 수 있습니다.")
                Spacer(modifier = Modifier.height(12.dp))
                InfoRow(icon = Icons.Default.Lock, title = "개인 정보 보호", desc = "백업 데이터는 사용자의 기기 외부로 전송되지 않습니다.")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 하단 안내 및 완료 버튼
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(surfaceVariantColor, RoundedCornerShape(8.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = pointColor, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text("설정은 나중에 변경할 수 있습니다.", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = onSurfaceColor)
                Text("설정 > 데이터 백업 메뉴에서 저장 위치를 변경할 수 있습니다.", fontSize = 11.sp, color = onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { onSetupComplete(selectedUriString) },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = pointColor),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("설정 완료", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, desc: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}