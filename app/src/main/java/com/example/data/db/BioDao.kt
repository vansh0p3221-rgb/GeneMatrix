package com.example.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BioDao {
    @Query("SELECT * FROM saved_sequences ORDER BY timestamp DESC")
    fun getAllSavedSequences(): Flow<List<SavedSequenceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSequence(sequence: SavedSequenceEntity): Long

    @Delete
    suspend fun deleteSequence(sequence: SavedSequenceEntity)

    @Query("SELECT * FROM saved_analyses ORDER BY timestamp DESC")
    fun getAllSavedAnalyses(): Flow<List<SavedAnalysisEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalysis(analysis: SavedAnalysisEntity): Long

    @Delete
    suspend fun deleteAnalysis(analysis: SavedAnalysisEntity)

    @Query("DELETE FROM saved_sequences")
    suspend fun clearAllSequences()
}
