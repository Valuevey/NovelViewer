package com.example.novelviewer.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "chapter_covers",
    foreignKeys = [
        ForeignKey(
            entity = NovelEntity::class,
            parentColumns = arrayOf("id"),
            childColumns = arrayOf("novelId"),
            onDelete = ForeignKey.CASCADE   //작품 삭제 시 구간 표지 데이터도 함께 삭제
        )
    ]
)
data class ChapterCoverEntity(
    @PrimaryKey(autoGenerate = true) val coverId: Long = 0,
    val novelId: Long,
    val startChapter: Int,
    val endChapter: Int,
    val coverImagePath: String
)