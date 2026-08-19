package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_sequences")
data class SavedSequenceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val sequenceType: String, // "DNA", "RNA", "PROTEIN"
    val rawSequence: String,
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String = "",
    val gcContent: Float = 0f,
    val length: Int = 0
)

@Entity(tableName = "saved_analyses")
data class SavedAnalysisEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val toolName: String,
    val queryName: String,
    val summary: String,
    val timestamp: Long = System.currentTimeMillis()
)
