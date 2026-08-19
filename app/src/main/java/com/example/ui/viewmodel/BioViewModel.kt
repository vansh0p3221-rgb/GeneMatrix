package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.BioDatabase
import com.example.data.db.SavedAnalysisEntity
import com.example.data.db.SavedSequenceEntity
import com.example.data.repository.BioRepository
import com.example.model.*
import com.example.service.BioinformaticsEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class BioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BioRepository

    init {
        val db = BioDatabase.getDatabase(application)
        repository = BioRepository(db.bioDao())
    }

    val savedSequences = repository.savedSequences.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val savedAnalyses = repository.savedAnalyses.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    // Current primary sequence input
    private val _dnaInput = MutableStateFlow(
        "ATGGCCCTGTGGATGCGCCTCCTGCCCCTGCTGGCGCTGCTGGCCCTCTGGGGACCTGACCCAGCCGCAGCCTTTGTGAACCAACACCTGTGCGGCTCACACCTGGTGGAAGCTCTCTACCTAGTGTGCGGGGAACGAGGCTTCTTCTACACACCCAAGACCCGCCGGGAGGCAGAGGACCTGCAGGTGGGGCAGGTGGAGCTGGGCGGCGGCCCTGGTGCAGGCAGCCTGCAGCCCTTGGCCCTGGAGGGGTCCCTGCAGAAGCGTGGCATTGTGGAACAATGCTGTACCAGCATCTGCTCCCTCTACCAGCTGGAGAACTACTGCAACTAG"
    )
    val dnaInput: StateFlow<String> = _dnaInput.asStateFlow()

    private val _sequenceTitle = MutableStateFlow("Human Insulin (INS) Gene")
    val sequenceTitle: StateFlow<String> = _sequenceTitle.asStateFlow()

    // 1. DNA Stats
    val dnaStats: StateFlow<DnaStats> = _dnaInput.map { seq ->
        BioinformaticsEngine.analyzeDnaSequence(seq)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.analyzeDnaSequence(_dnaInput.value)
    )

    // 2. RNA Transcription & Complements
    val transcriptionResult: StateFlow<RnaTranscriptionResult> = _dnaInput.map { seq ->
        BioinformaticsEngine.transcribeDna(seq)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.transcribeDna(_dnaInput.value)
    )

    // 3. 6-Frame Translations & ORFs
    val sixFrameTranslation: StateFlow<SixFrameTranslation> = _dnaInput.map { seq ->
        BioinformaticsEngine.findSixFrameTranslations(seq)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.findSixFrameTranslations(_dnaInput.value)
    )

    // Protein sequence for protein tools
    private val _proteinInput = MutableStateFlow("MALWMRLLPLLALLALWGPDPAAAFVNQHLCGSHLVEALYLVCGERGFFYTPKTRREAEDLQVGQVELGGGPGAGSLQPLALEGSLQKRGIVEQCCTSICSLYQLENYCN")
    val proteinInput: StateFlow<String> = _proteinInput.asStateFlow()

    // 4. Protein Properties
    val proteinProperties: StateFlow<ProteinProperties> = _proteinInput.map { pSeq ->
        BioinformaticsEngine.calculateProteinProperties(pSeq)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.calculateProteinProperties(_proteinInput.value)
    )

    // 5. Hydropathy Profile
    val hydropathyPoints: StateFlow<List<HydropathyPoint>> = _proteinInput.map { pSeq ->
        BioinformaticsEngine.calculateHydropathyProfile(pSeq)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.calculateHydropathyProfile(_proteinInput.value)
    )

    // 6. Secondary Structure & 3D points
    val structurePrediction: StateFlow<ProteinStructurePrediction> = _proteinInput.map { pSeq ->
        BioinformaticsEngine.predictSecondaryStructure(pSeq)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.predictSecondaryStructure(_proteinInput.value)
    )

    val protein3DPoints: StateFlow<List<Residue3DPoint>> = _proteinInput.map { pSeq ->
        BioinformaticsEngine.generateProtein3DCoordinates(pSeq)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.generateProtein3DCoordinates(_proteinInput.value)
    )

    // =========================================================================
    // 7. PAIRWISE ALIGNMENT STATE
    // =========================================================================
    var alignSeq1 = MutableStateFlow("ATGGCCCTGTGGATGCGCCTCCTGCCCCTGCTGGCGCTGCTGGCC")
    var alignSeq2 = MutableStateFlow("ATGGCCCTGTGGACGCGCCTCCTGCCCCTGCTGGTGCTGCTGGCA")
    var alignMode = MutableStateFlow(AlignmentMode.GLOBAL_NEEDLEMAN_WUNSCH)

    val alignmentResult: StateFlow<AlignmentResult> = combine(alignSeq1, alignSeq2, alignMode) { s1, s2, mode ->
        BioinformaticsEngine.alignSequences(s1, s2, mode)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.alignSequences(alignSeq1.value, alignSeq2.value, alignMode.value)
    )

    // =========================================================================
    // 8. NCBI BLAST STATE
    // =========================================================================
    private val _blastQuery = MutableStateFlow("ATGGCCCTGTGGATGCGCCTCCTGCCCCTGCTGGCGCTGCTGGCCCTCTGGGGACCTGACCCAGCCGCAGCCTTTGTGAACCAACACCTGTGCGGCTCACACCTGGTGG")
    val blastQuery: StateFlow<String> = _blastQuery.asStateFlow()

    private val _blastLoading = MutableStateFlow(false)
    val blastLoading: StateFlow<Boolean> = _blastLoading.asStateFlow()

    private val _blastResult = MutableStateFlow<BlastResult?>(null)
    val blastResult: StateFlow<BlastResult?> = _blastResult.asStateFlow()

    fun runBlast(program: String = "blastn") {
        viewModelScope.launch(Dispatchers.Default) {
            _blastLoading.value = true
            val res = BioinformaticsEngine.runBlastSearch(_blastQuery.value, program)
            _blastResult.value = res
            _blastLoading.value = false
            logAnalysis("NCBI BLAST ($program)", "Query: ${_blastQuery.value.take(30)}...", "Found ${res.hits.size} matching records in database")
        }
    }

    fun setBlastQuery(query: String) {
        _blastQuery.value = query
    }

    // =========================================================================
    // 9. PHYLOGENETIC TREE STATE
    // =========================================================================
    private val _phyloAlgorithm = MutableStateFlow("UPGMA")
    val phyloAlgorithm: StateFlow<String> = _phyloAlgorithm.asStateFlow()

    private val _phyloSequences = MutableStateFlow<Map<String, String>>(
        mapOf(
            "Homo sapiens (Human)" to "ATGGTGCACCTGACTCCTGAGGAGAAGTCTGCCGTTACTGCCCTGTGGGGCAAGGTGAACGTGGATGAAGTTGGTGGT",
            "Pan troglodytes (Chimp)" to "ATGGTGCACCTGACTCCTGAGGAGAAGTCTGCCGTTACTGCCCTGTGGGGCAAGGTGAACGTGGATGAAGTTGGTGGT",
            "Gorilla gorilla (Gorilla)" to "ATGGTGCACCTGACTCCTGAGGAGAAGTCTGCCGTTACTGCCCTGTGGGGCAAGGTGAACGTGGATGAAGTTGGTGGT",
            "Macaca mulatta (Macaque)" to "ATGGTGCATCTGACTCCTGAGGAGAAGAATGCCGTTACTGCCCTGTGGGGCAAGGTGAACGTGGATGAAGTTGGTGGT",
            "Mus musculus (Mouse)" to "ATGGTGCACCTGACTGATGCTGAGAAGGCTGCTGTCTCTGCCCTGTGGGGCAAAGTGAACCCCGATGATGTTGGTGGT"
        )
    )
    val phyloSequences: StateFlow<Map<String, String>> = _phyloSequences.asStateFlow()

    val phyloTree: StateFlow<PhyloTree> = combine(_phyloSequences, _phyloAlgorithm) { seqs, alg ->
        BioinformaticsEngine.buildPhylogeneticTree(seqs, alg)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.buildPhylogeneticTree(_phyloSequences.value, _phyloAlgorithm.value)
    )

    fun setPhyloAlgorithm(alg: String) {
        _phyloAlgorithm.value = alg
    }

    fun setPhyloSequences(seqs: Map<String, String>) {
        _phyloSequences.value = seqs
    }

    // =========================================================================
    // 10. RESTRICTION DIGEST STATE
    // =========================================================================
    private val _selectedEnzyme = MutableStateFlow(BioinformaticsEngine.RESTRICTION_ENZYMES[0])
    val selectedEnzyme: StateFlow<RestrictionEnzyme> = _selectedEnzyme.asStateFlow()

    val restrictionDigest: StateFlow<RestrictionDigestResult> = combine(_dnaInput, _selectedEnzyme) { dna, enz ->
        BioinformaticsEngine.digestDna(dna, enz)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.digestDna(_dnaInput.value, _selectedEnzyme.value)
    )

    fun selectEnzyme(enzyme: RestrictionEnzyme) {
        _selectedEnzyme.value = enzyme
    }

    // =========================================================================
    // 11. PCR PRIMERS STATE
    // =========================================================================
    val pcrPrimers: StateFlow<List<PcrPrimerPair>> = _dnaInput.map { dna ->
        BioinformaticsEngine.designPcrPrimers(dna)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.designPcrPrimers(_dnaInput.value)
    )

    // =========================================================================
    // 12. CPG ISLANDS STATE
    // =========================================================================
    val cpgIslands: StateFlow<List<CpGIsland>> = _dnaInput.map { dna ->
        BioinformaticsEngine.findCpGIslands(dna)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.findCpGIslands(_dnaInput.value)
    )

    // =========================================================================
    // 13. MUTATION / SNP STATE
    // =========================================================================
    var refMutationSeq = MutableStateFlow("ATGGTGCACCTGACTCCTGAGGAGAAGTCTGCCGTTACTGCCCTGTGG")
    var altMutationSeq = MutableStateFlow("ATGGTGCACCTGACTCCTGTGGAGAAGTCTGCCGTTACTGCCCTGTGG")

    val mutationResults: StateFlow<List<MutationRecord>> = combine(refMutationSeq, altMutationSeq) { ref, alt ->
        BioinformaticsEngine.analyzeMutations(ref, alt)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.analyzeMutations(refMutationSeq.value, altMutationSeq.value)
    )

    // =========================================================================
    // 14. CODON USAGE STATE
    // =========================================================================
    val codonUsageList: StateFlow<List<CodonUsage>> = _dnaInput.map { dna ->
        BioinformaticsEngine.calculateCodonUsage(dna)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.calculateCodonUsage(_dnaInput.value)
    )

    // =========================================================================
    // 15. MULTIPLE SEQUENCE ALIGNMENT (MSA)
    // =========================================================================
    val msaResult: StateFlow<BioinformaticsEngine.MsaResult> = _phyloSequences.map { seqs ->
        BioinformaticsEngine.runMultipleSequenceAlignment(seqs)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BioinformaticsEngine.runMultipleSequenceAlignment(_phyloSequences.value)
    )

    // =========================================================================
    // ACTIONS & WORKSPACE
    // =========================================================================

    fun updateDnaSequence(seq: String, title: String? = null) {
        val clean = seq.replace(Regex("[\\r\\n\\s0-9>]"), "").uppercase()
        _dnaInput.value = clean
        if (title != null) {
            _sequenceTitle.value = title
        }
        // Auto-translate to protein if applicable
        val translated = BioinformaticsEngine.translateSequence(clean)
        if (translated.isNotEmpty()) {
            _proteinInput.value = translated.replace("*", "")
        }
    }

    fun updateProteinSequence(pSeq: String) {
        val clean = pSeq.replace(Regex("[\\r\\n\\s0-9]"), "").uppercase()
        _proteinInput.value = clean
    }

    fun loadSampleSequence(sample: SampleSequence) {
        _sequenceTitle.value = sample.name
        updateDnaSequence(sample.sequence, sample.name)
        _blastQuery.value = sample.sequence.take(200)
    }

    fun saveCurrentSequenceToHistory(notes: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            val stats = dnaStats.value
            repository.saveSequence(
                SavedSequenceEntity(
                    title = _sequenceTitle.value,
                    sequenceType = "DNA",
                    rawSequence = _dnaInput.value,
                    notes = notes,
                    gcContent = stats.gcPct,
                    length = stats.length
                )
            )
        }
    }

    fun deleteSequence(entity: SavedSequenceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSequence(entity)
        }
    }

    private fun logAnalysis(toolName: String, queryName: String, summary: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.logAnalysis(
                SavedAnalysisEntity(
                    toolName = toolName,
                    queryName = queryName,
                    summary = summary
                )
            )
        }
    }

    fun deleteAnalysis(entity: SavedAnalysisEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteAnalysis(entity)
        }
    }
}
