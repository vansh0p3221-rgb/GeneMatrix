package com.example.data.repository

import com.example.data.db.BioDao
import com.example.data.db.SavedAnalysisEntity
import com.example.data.db.SavedSequenceEntity
import kotlinx.coroutines.flow.Flow

class BioRepository(private val dao: BioDao) {
    val savedSequences: Flow<List<SavedSequenceEntity>> = dao.getAllSavedSequences()
    val savedAnalyses: Flow<List<SavedAnalysisEntity>> = dao.getAllSavedAnalyses()

    suspend fun saveSequence(sequence: SavedSequenceEntity): Long {
        return dao.insertSequence(sequence)
    }

    suspend fun deleteSequence(sequence: SavedSequenceEntity) {
        dao.deleteSequence(sequence)
    }

    suspend fun logAnalysis(analysis: SavedAnalysisEntity): Long {
        return dao.insertAnalysis(analysis)
    }

    suspend fun deleteAnalysis(analysis: SavedAnalysisEntity) {
        dao.deleteAnalysis(analysis)
    }

    suspend fun clearSequences() {
        dao.clearAllSequences()
    }
}
