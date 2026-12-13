package com.example.novelviewer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 라이트 모드 색상 팔레트
private val LightColors = lightColorScheme(
    primary = Color(0xFF4A7055), // 포인트 컬러 (연두/녹색)
    background = Color(0xFFF7F7F7), // 앱 전체 배경
    surface = Color.White, // 카드, 다이얼로그, 상/하단 바 배경
    onPrimary = Color.White,
    onBackground = Color.Black, // 배경 위 기본 글자색
    onSurface = Color.Black, // 서페이스 위 기본 글자색
    surfaceVariant = Color(0xFFF0F0F0), // 선택된 아이템 배경 등
    onSurfaceVariant = Color.DarkGray, // 보조 텍스트 색상
    primaryContainer = Color(0xFFD3E3D3)
)

// 다크 모드 색상 팔레트
private val DarkColors = darkColorScheme(
    primary = Color(0xFF81C784), // 다크 모드용 더 밝은 포인트 컬러
    background = Color(0xFF121212),
    surface = Color(0xFF1E1E1E),
    onPrimary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF2C2C2C),
    onSurfaceVariant = Color.LightGray,
    primaryContainer = Color.DarkGray // 다크 모드용 상단바 배경(짙은 녹색) — 새로 추가
)

@Composable
fun NovelViewerTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}