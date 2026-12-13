package com.example.novelviewer.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "memos",
    foreignKeys = [
        ForeignKey(
            entity = NovelEntity::class,
            parentColumns = arrayOf("id"),
            childColumns = arrayOf("novelId"),
            onDelete = ForeignKey.CASCADE   //작품 삭제 시 종속된 메모도 함께 삭제됨
        )
    ]
)
data class MemoEntity(
    @PrimaryKey(autoGenerate = true) val memoId: Long = 0,
    val novelId: Long,
    val chapterIndex: Int,      //몇 화에 작성된 메모인지 저장
    val content: String,        //메모 내용
    val timestamp: Long = System.currentTimeMillis()    //작성 시간 (최신순 정렬에 사용)
)