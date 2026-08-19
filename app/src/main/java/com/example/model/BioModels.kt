package com.example.model

/**
 * Data structures for BioGenomix bioinformatics analysis suite.
 */

data class DnaStats(
    val length: Int,
    val aCount: Int,
    val tCount: Int,
    val gCount: Int,
    val cCount: Int,
    val nCount: Int,
    val aPct: Float,
    val tPct: Float,
    val gPct: Float,
    val cPct: Float,
    val gcPct: Float,
    val atPct: Float,
    val purinePct: Float,    // (A + G) / Total
    val pyrimidinePct: Float, // (C + T) / Total
    val meltingTempTm: Float, // °C
    val molecularWeightDa: Double, // Daltons (single-stranded)
    val doubleStrandedMwDa: Double, // Double-stranded
    val extinctionCoeff: Int, // L/(mol·cm) at 260nm
    val gcSkew: Float, // (G - C) / (G + C)
    val atSkew: Float  // (A - T) / (A + T)
)

data class RnaTranscriptionResult(
    val dna5to3: String,
    val rna5to3: String,
    val complementDna: String,
    val reverseComplementDna: String,
    val complementRna: String
)

data class OpenReadingFrame(
    val frame: Int, // +1, +2, +3, -1, -2, -3
    val strand: String, // "+" or "-"
    val startPos: Int, // 1-based index in DNA
    val endPos: Int, // 1-based index in DNA
    val nucleotideLength: Int,
    val aminoAcidLength: Int,
    val startCodon: String,
    val stopCodon: String,
    val peptideSequence: String
)

data class TranslationFrame(
    val frame: Int,
    val strand: String,
    val fullTranslation: String,
    val orfs: List<OpenReadingFrame>
)

data class SixFrameTranslation(
    val frames: List<TranslationFrame>,
    val longestOrf: OpenReadingFrame?,
    val totalOrfsCount: Int
)

data class ProteinProperties(
    val length: Int,
    val molecularWeightKDa: Float,
    val isoelectricPointPi: Float,
    val netChargeAtPh7: Float,
    val extinctionCoeff: Int,
    val instabilityIndex: Float, // < 40 stable, > 40 unstable (Guruprasad et al.)
    val isStable: Boolean,
    val aliphaticIndex: Float, // Ikai et al.
    val gravyIndex: Float, // Grand Average of Hydropathy (Kyte-Doolittle)
    val aaCounts: Map<Char, Int>,
    val aaPercents: Map<Char, Float>,
    val acidicCount: Int, // D, E
    val basicCount: Int,  // K, R, H
    val polarCount: Int,  // S, T, N, Q, Y, C
    val hydrophobicCount: Int // A, V, I, L, M, F, W, P
)

data class HydropathyPoint(
    val index: Int,
    val residue: Char,
    val hydropathyScore: Float,
    val isHydrophobic: Boolean
)

enum class StructureType {
    HELIX, SHEET, COIL
}

data class SecondaryStructureSegment(
    val type: StructureType,
    val startResidue: Int,
    val endResidue: Int,
    val sequence: String,
    val confidence: Float
)

data class ProteinStructurePrediction(
    val helixPct: Float,
    val sheetPct: Float,
    val coilPct: Float,
    val predictedSeq: String, // String of 'H', 'E', 'C'
    val segments: List<SecondaryStructureSegment>
)

data class Residue3DPoint(
    val index: Int,
    val residue: Char,
    val x: Float,
    val y: Float,
    val z: Float,
    val type: StructureType,
    val colorInt: Long
)

enum class AlignmentMode {
    GLOBAL_NEEDLEMAN_WUNSCH,
    LOCAL_SMITH_WATERMAN
}

data class AlignmentResult(
    val queryName: String,
    val subjectName: String,
    val alignedQuery: String,
    val matchLine: String,
    val alignedSubject: String,
    val score: Int,
    val identityCount: Int,
    val similarityCount: Int,
    val gapCount: Int,
    val totalLength: Int,
    val identityPct: Float,
    val similarityPct: Float,
    val gapPct: Float,
    val mode: AlignmentMode,
    val matrixUsed: String
)

data class BlastHit(
    val accession: String,
    val title: String,
    val organism: String,
    val length: Int,
    val bitScore: Double,
    val evalue: Double,
    val identityPct: Float,
    val queryCoveragePct: Float,
    val queryStart: Int,
    val queryEnd: Int,
    val subjectStart: Int,
    val subjectEnd: Int,
    val alignLength: Int,
    val queryAligned: String,
    val matchLine: String,
    val subjectAligned: String
)

data class BlastResult(
    val program: String, // "blastn" or "blastp"
    val queryTitle: String,
    val queryLength: Int,
    val hits: List<BlastHit>,
    val database: String,
    val executionTimeMs: Long,
    val isOnlineResult: Boolean = false,
    val errorMessage: String? = null
)

data class PhyloNode(
    val id: String,
    val name: String,
    val branchLength: Double,
    val children: MutableList<PhyloNode> = mutableListOf(),
    val isLeaf: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var depth: Int = 0
)

data class PhyloTree(
    val root: PhyloNode,
    val algorithm: String, // "UPGMA" or "Neighbor-Joining"
    val newickString: String,
    val leafCount: Int,
    val taxaList: List<String>
)

data class RestrictionEnzyme(
    val name: String,
    val recognitionSite: String,
    val cutOffset: Int, // 0-based offset in recognition site
    val overhang: String, // "5' Sticky", "3' Sticky", "Blunt"
    val organism: String
)

data class RestrictionCutSite(
    val enzyme: RestrictionEnzyme,
    val position: Int // 1-based base position
)

data class RestrictionDigestResult(
    val enzyme: RestrictionEnzyme,
    val totalLength: Int,
    val cuts: List<RestrictionCutSite>,
    val fragmentSizes: List<Int> // sorted descending or by sequence order
)

data class PcrPrimer(
    val name: String,
    val sequence: String,
    val direction: String, // "Forward (5'->3')" or "Reverse (5'->3')"
    val startPos: Int,
    val endPos: Int,
    val length: Int,
    val tm: Float,
    val gcPct: Float,
    val gcClamp: Boolean,
    val selfDimerScore: Float,
    val hairpinScore: Float
)

data class PcrPrimerPair(
    val forwardPrimer: PcrPrimer,
    val reversePrimer: PcrPrimer,
    val productSizeBp: Int,
    val tmDifference: Float,
    val qualityScore: Int // 0-100
)

data class CpGIsland(
    val startPos: Int,
    val endPos: Int,
    val length: Int,
    val gcPct: Float,
    val obsExpRatio: Float
)

data class MutationRecord(
    val position: Int,
    val refBase: Char,
    val altBase: Char,
    val mutationType: String, // "Transition (Purine <-> Purine)", "Transversion", "Insertion", "Deletion"
    val codonNumber: Int,
    val refCodon: String,
    val altCodon: String,
    val refAminoAcid: Char,
    val altAminoAcid: Char,
    val effect: String // "Synonymous (Silent)", "Missense", "Nonsense (Stop gained)"
)

data class CodonUsage(
    val codon: String,
    val aminoAcid: Char,
    val aminoAcidName: String,
    val count: Int,
    val frequencyPerThousand: Float,
    val relativeAdaptiveness: Float
)

data class SampleSequence(
    val id: String,
    val name: String,
    val accession: String,
    val organism: String,
    val type: String, // "DNA" or "Protein"
    val description: String,
    val sequence: String
)
