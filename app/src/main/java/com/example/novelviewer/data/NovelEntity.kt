package com.example.novelviewer.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "novels")
data class NovelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val category: String,           //내 서재, 단편/썰 서재, 패러디 서재
    val coverImagePath: String?,

    val platform: String = "",
    val status: String = "연재중", //연재중, 완결, 연재중단
    val genre: String = "",
    val tags: String = "",
    val description: String = "",

    val currentChapter: Int = 0,    // 현재 읽고 있는 회차 또는 청크 번호
    val timestamp: Long = System.currentTimeMillis(),

    val isFavorite: Boolean = false,

    val originalWork: String = "",
    val storyType: String = "", // 단편, 썰, 연작
    val subTitle: String = "",
    val wordCount: Int = 0  //총 글자 수 변수
)