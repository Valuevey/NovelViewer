package com.example.novelviewer.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "text_chunks",
    foreignKeys = [
        ForeignKey(
            entity = NovelEntity::class,
            parentColumns = arrayOf("id"),
            childColumns = arrayOf("novelId"),
            onDelete = ForeignKey.CASCADE   //작품 삭제 시 종속된 텍스트 조각도 함께 삭제 됨
        )
    ]
)
data class TextChunkEntity(
    @PrimaryKey(autoGenerate = true) val chunkId: Long = 0,
    val novelId: Long,
    val chapterIndex: Int,  //분할된 순서 번호
    val chapterTitle: String,   // 파일명을 저장할 새로운 필드 추가
    val content: String,     // 분할된 텍스트 내용
    val isBookmarked: Boolean = false,   // 책갈피 여부(기본은 false)
    val isRead: Boolean = false         // 열람 여부 필드
)