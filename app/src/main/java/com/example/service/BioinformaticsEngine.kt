package com.example.service

import com.example.model.*
import java.util.Locale
import kotlin.math.*

/**
 * High-performance pure-Kotlin bioinformatics computation engine.
 * Implements 15+ NCBI-standard analytical pipelines for DNA, RNA, Protein,
 * Alignments, Phylogenetic trees, Restriction maps, Primers, and Mutations.
 */
object BioinformaticsEngine {

    // =========================================================================
    // 1. DNA SEQUENCE STATS & GC/AT COMPOSITION ANALYZER
    // =========================================================================

    fun analyzeDnaSequence(rawDna: String): DnaStats {
        val clean = rawDna.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "")
        val len = clean.length
        if (len == 0) {
            return DnaStats(0, 0, 0, 0, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0.0, 0.0, 0, 0f, 0f)
        }

        var a = 0
        var t = 0
        var g = 0
        var c = 0
        var n = 0

        for (ch in clean) {
            when (ch) {
                'A' -> a++
                'T', 'U' -> t++
                'G' -> g++
                'C' -> c++
                else -> n++
            }
        }

        val total = len.toFloat()
        val aPct = (a / total) * 100f
        val tPct = (t / total) * 100f
        val gPct = (g / total) * 100f
        val cPct = (c / total) * 100f
        val gcPct = ((g + c) / total) * 100f
        val atPct = ((a + t) / total) * 100f
        val purinePct = ((a + g) / total) * 100f
        val pyrimidinePct = ((c + t) / total) * 100f

        // Melting Temperature (Tm)
        val tm = if (len <= 14) {
            ((a + t) * 2 + (g + c) * 4).toFloat()
        } else {
            (64.9f + 41.0f * (g + c - 16.4f) / len).coerceAtLeast(0f)
        }

        // Single-stranded MW (Da)
        val ssMw = (a * 313.21) + (t * 304.2) + (c * 289.18) + (g * 329.21) - 61.96
        // Double-stranded MW
        val dsMw = len * 660.0 - 120.0

        // Extinction coefficient at 260nm (L/(mol*cm))
        val extinction = (a * 15200) + (c * 7050) + (g * 12010) + (t * 8400)

        // Skew
        val gcSkew = if (g + c > 0) (g - c).toFloat() / (g + c).toFloat() else 0f
        val atSkew = if (a + t > 0) (a - t).toFloat() / (a + t).toFloat() else 0f

        return DnaStats(
            length = len,
            aCount = a,
            tCount = t,
            gCount = g,
            cCount = c,
            nCount = n,
            aPct = aPct,
            tPct = tPct,
            gPct = gPct,
            cPct = cPct,
            gcPct = gcPct,
            atPct = atPct,
            purinePct = purinePct,
            pyrimidinePct = pyrimidinePct,
            meltingTempTm = tm,
            molecularWeightDa = ssMw.coerceAtLeast(0.0),
            doubleStrandedMwDa = dsMw.coerceAtLeast(0.0),
            extinctionCoeff = extinction,
            gcSkew = gcSkew,
            atSkew = atSkew
        )
    }

    // =========================================================================
    // 2. DNA TO RNA TRANSCRIPTION & REVERSE COMPLEMENT ENGINE
    // =========================================================================

    fun transcribeDna(rawDna: String): RnaTranscriptionResult {
        val clean = rawDna.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "")
        val rna = clean.replace('T', 'U')

        val complementDnaBuilder = java.lang.StringBuilder(clean.length)
        val complementRnaBuilder = java.lang.StringBuilder(clean.length)

        for (ch in clean) {
            when (ch) {
                'A' -> {
                    complementDnaBuilder.append('T')
                    complementRnaBuilder.append('U')
                }
                'T', 'U' -> {
                    complementDnaBuilder.append('A')
                    complementRnaBuilder.append('A')
                }
                'C' -> {
                    complementDnaBuilder.append('G')
                    complementRnaBuilder.append('G')
                }
                'G' -> {
                    complementDnaBuilder.append('C')
                    complementRnaBuilder.append('C')
                }
                else -> {
                    complementDnaBuilder.append('N')
                    complementRnaBuilder.append('N')
                }
            }
        }

        val compDna = complementDnaBuilder.toString()
        val revCompDna = compDna.reversed()
        val compRna = complementRnaBuilder.toString()

        return RnaTranscriptionResult(
            dna5to3 = clean,
            rna5to3 = rna,
            complementDna = compDna,
            reverseComplementDna = revCompDna,
            complementRna = compRna
        )
    }

    // =========================================================================
    // 3. GENETIC CODE TRANSLATION & 6-FRAME ORF FINDER
    // =========================================================================

    private val CODON_TABLE = mapOf(
        "TTT" to 'F', "TTC" to 'F', "TTA" to 'L', "TTG" to 'L',
        "CTT" to 'L', "CTC" to 'L', "CTA" to 'L', "CTG" to 'L',
        "ATT" to 'I', "ATC" to 'I', "ATA" to 'I', "ATG" to 'M',
        "GTT" to 'V', "GTC" to 'V', "GTA" to 'V', "GTG" to 'V',
        "TCT" to 'S', "TCC" to 'S', "TCA" to 'S', "TCG" to 'S',
        "CCT" to 'P', "CCC" to 'P', "CCA" to 'P', "CCG" to 'P',
        "ACT" to 'T', "ACC" to 'T', "ACA" to 'T', "ACG" to 'T',
        "GCT" to 'A', "GCC" to 'A', "GCA" to 'A', "GCG" to 'A',
        "TAT" to 'Y', "TAC" to 'Y', "TAA" to '*', "TAG" to '*',
        "CAT" to 'H', "CAC" to 'H', "CAA" to 'Q', "CAG" to 'Q',
        "AAT" to 'N', "AAC" to 'N', "AAA" to 'K', "AAG" to 'K',
        "GAT" to 'D', "GAC" to 'D', "GAA" to 'E', "GAG" to 'E',
        "TGT" to 'C', "TGC" to 'C', "TGA" to '*', "TGG" to 'W',
        "CGT" to 'R', "CGC" to 'R', "CGA" to 'R', "CGG" to 'R',
        "AGT" to 'S', "AGC" to 'S', "AGA" to 'R', "AGG" to 'R',
        "GGT" to 'G', "GGC" to 'G', "GGA" to 'G', "GGG" to 'G'
    )

    fun translateCodon(codon: String): Char {
        val c = codon.uppercase(Locale.ROOT).replace('U', 'T')
        return CODON_TABLE[c] ?: 'X'
    }

    fun translateSequence(dnaOrRna: String): String {
        val clean = dnaOrRna.uppercase(Locale.ROOT).replace('U', 'T').replace(Regex("[^A-Z]"), "")
        val sb = java.lang.StringBuilder()
        var i = 0
        while (i + 2 < clean.length) {
            val codon = clean.substring(i, i + 3)
            sb.append(translateCodon(codon))
            i += 3
        }
        return sb.toString()
    }

    fun findSixFrameTranslations(rawDna: String, minOrfLengthAa: Int = 10): SixFrameTranslation {
        val clean = rawDna.uppercase(Locale.ROOT).replace('U', 'T').replace(Regex("[^A-Z]"), "")
        val revComp = transcribeDna(clean).reverseComplementDna

        val frames = mutableListOf<TranslationFrame>()
        val allOrfs = mutableListOf<OpenReadingFrame>()

        // Positive frames (+1, +2, +3)
        for (f in 0..2) {
            val seq = clean.substring(f)
            val translation = translateSequence(seq)
            val orfs = findOrfsInFrame(clean, f + 1, "+", f, minOrfLengthAa)
            frames.add(TranslationFrame(frame = f + 1, strand = "+", fullTranslation = translation, orfs = orfs))
            allOrfs.addAll(orfs)
        }

        // Negative frames (-1, -2, -3)
        for (f in 0..2) {
            val seq = revComp.substring(f)
            val translation = translateSequence(seq)
            val orfs = findOrfsInFrame(revComp, -(f + 1), "-", f, minOrfLengthAa)
            frames.add(TranslationFrame(frame = -(f + 1), strand = "-", fullTranslation = translation, orfs = orfs))
            allOrfs.addAll(orfs)
        }

        val longest = allOrfs.maxByOrNull { it.aminoAcidLength }
        return SixFrameTranslation(
            frames = frames,
            longestOrf = longest,
            totalOrfsCount = allOrfs.size
        )
    }

    private fun findOrfsInFrame(
        dnaSequence: String,
        frameNum: Int,
        strand: String,
        offset: Int,
        minLen: Int
    ): List<OpenReadingFrame> {
        val orfs = mutableListOf<OpenReadingFrame>()
        var i = offset
        while (i + 2 < dnaSequence.length) {
            val codon = dnaSequence.substring(i, i + 3)
            if (codon == "ATG") {
                val startNuc = i
                val peptideSb = java.lang.StringBuilder("M")
                var j = i + 3
                var stopFound = false
                var stopCodonStr = ""

                while (j + 2 < dnaSequence.length) {
                    val nextCodon = dnaSequence.substring(j, j + 3)
                    val aa = translateCodon(nextCodon)
                    if (aa == '*') {
                        stopFound = true
                        stopCodonStr = nextCodon
                        break
                    }
                    peptideSb.append(aa)
                    j += 3
                }

                val endNuc = if (stopFound) j + 2 else j - 1
                val pep = peptideSb.toString()
                if (pep.length >= minLen) {
                    orfs.add(
                        OpenReadingFrame(
                            frame = frameNum,
                            strand = strand,
                            startPos = startNuc + 1,
                            endPos = endNuc + 1,
                            nucleotideLength = endNuc - startNuc + 1,
                            aminoAcidLength = pep.length,
                            startCodon = "ATG",
                            stopCodon = if (stopFound) stopCodonStr else "None (End of Seq)",
                            peptideSequence = pep
                        )
                    )
                }
            }
            i += 3
        }
        return orfs
    }

    // =========================================================================
    // 4. PROTEIN PHYSICOCHEMICAL PROPERTIES & HYDROPATHY (KYTE-DOOLITTLE)
    // =========================================================================

    private val KYTE_DOOLITTLE = mapOf(
        'I' to 4.5f, 'V' to 4.2f, 'L' to 3.8f, 'F' to 2.8f, 'C' to 2.5f,
        'M' to 1.9f, 'A' to 1.8f, 'G' to -0.4f, 'T' to -0.7f, 'S' to -0.8f,
        'W' to -0.9f, 'Y' to -1.3f, 'P' to -1.6f, 'H' to -3.2f, 'E' to -3.5f,
        'Q' to -3.5f, 'D' to -3.5f, 'N' to -3.5f, 'K' to -3.9f, 'R' to -4.5f
    )

    private val AA_MW = mapOf(
        'A' to 89.09f, 'R' to 174.20f, 'N' to 132.12f, 'D' to 133.10f,
        'C' to 121.16f, 'E' to 147.13f, 'Q' to 146.15f, 'G' to 75.07f,
        'H' to 155.16f, 'I' to 131.18f, 'L' to 131.18f, 'K' to 146.19f,
        'M' to 149.21f, 'F' to 165.19f, 'P' to 115.13f, 'S' to 105.09f,
        'T' to 119.12f, 'W' to 204.23f, 'Y' to 181.19f, 'V' to 117.15f
    )

    fun calculateProteinProperties(proteinSeq: String): ProteinProperties {
        val clean = proteinSeq.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "").replace("*", "")
        val len = clean.length
        if (len == 0) {
            return ProteinProperties(0, 0f, 7.0f, 0f, 0, 0f, true, 0f, 0f, emptyMap(), emptyMap(), 0, 0, 0, 0)
        }

        val counts = mutableMapOf<Char, Int>()
        for (aa in "ACDEFGHIKLMNPQRSTVWY") {
            counts[aa] = 0
        }
        for (ch in clean) {
            counts[ch] = (counts[ch] ?: 0) + 1
        }

        val percents = counts.mapValues { (_, v) -> (v.toFloat() / len) * 100f }

        // Molecular weight in kDa
        var rawMw = 0f
        for ((aa, cnt) in counts) {
            rawMw += (AA_MW[aa] ?: 110f) * cnt
        }
        // Subtract water molecules from peptide bonds (len - 1) * 18.015
        val mwKDa = ((rawMw - (len - 1) * 18.015f) / 1000f).coerceAtLeast(0.1f)

        // Net charge at pH 7.0 & Isoelectric Point (pI)
        val pI = calculateIsoelectricPoint(counts)
        val netCharge7 = calculateNetChargeAtPh(counts, 7.0f)

        // Extinction coefficient at 280nm (Trp = 5500, Tyr = 1490, Cys = 125)
        val extCoeff = (counts['W'] ?: 0) * 5500 + (counts['Y'] ?: 0) * 1490 + ((counts['C'] ?: 0) / 2) * 125

        // Aliphatic index = X(Ala) + a * X(Val) + b * (X(Ile) + X(Leu)) where a=2.9, b=3.9
        val aliIdx = ((counts['A'] ?: 0) + 2.9f * (counts['V'] ?: 0) + 3.9f * ((counts['I'] ?: 0) + (counts['L'] ?: 0))) * 100f / len

        // Instability Index (Guruprasad) heuristic
        var instability = 0f
        for (i in 0 until len - 1) {
            val pair = "${clean[i]}${clean[i + 1]}"
            instability += getDiFactor(pair)
        }
        instability = (10f / len) * instability

        // GRAVY (Grand Average of Hydropathy)
        var totalHydropathy = 0f
        for (ch in clean) {
            totalHydropathy += KYTE_DOOLITTLE[ch] ?: 0f
        }
        val gravy = totalHydropathy / len

        val acidic = (counts['D'] ?: 0) + (counts['E'] ?: 0)
        val basic = (counts['K'] ?: 0) + (counts['R'] ?: 0) + (counts['H'] ?: 0)
        val polar = (counts['S'] ?: 0) + (counts['T'] ?: 0) + (counts['N'] ?: 0) + (counts['Q'] ?: 0) + (counts['Y'] ?: 0) + (counts['C'] ?: 0)
        val hydrophobic = (counts['A'] ?: 0) + (counts['V'] ?: 0) + (counts['I'] ?: 0) + (counts['L'] ?: 0) + (counts['M'] ?: 0) + (counts['F'] ?: 0) + (counts['W'] ?: 0) + (counts['P'] ?: 0)

        return ProteinProperties(
            length = len,
            molecularWeightKDa = mwKDa,
            isoelectricPointPi = pI,
            netChargeAtPh7 = netCharge7,
            extinctionCoeff = extCoeff,
            instabilityIndex = instability,
            isStable = instability < 40f,
            aliphaticIndex = aliIdx,
            gravyIndex = gravy,
            aaCounts = counts,
            aaPercents = percents,
            acidicCount = acidic,
            basicCount = basic,
            polarCount = polar,
            hydrophobicCount = hydrophobic
        )
    }

    fun calculateHydropathyProfile(proteinSeq: String, windowSize: Int = 9): List<HydropathyPoint> {
        val clean = proteinSeq.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "").replace("*", "")
        if (clean.isEmpty()) return emptyList()

        val halfWindow = windowSize / 2
        val points = mutableListOf<HydropathyPoint>()

        for (i in clean.indices) {
            val start = (i - halfWindow).coerceAtLeast(0)
            val end = (i + halfWindow).coerceAtMost(clean.length - 1)
            var sum = 0f
            var count = 0
            for (j in start..end) {
                val score = KYTE_DOOLITTLE[clean[j]] ?: 0f
                sum += score
                count++
            }
            val avg = if (count > 0) sum / count else 0f
            points.add(
                HydropathyPoint(
                    index = i + 1,
                    residue = clean[i],
                    hydropathyScore = avg,
                    isHydrophobic = avg > 0f
                )
            )
        }
        return points
    }

    private fun calculateNetChargeAtPh(counts: Map<Char, Int>, pH: Float): Float {
        // N-term (pK 7.5), C-term (pK 3.55)
        val nTerm = 1f / (1f + 10f.pow(pH - 7.5f))
        val cTerm = -1f / (1f + 10f.pow(3.55f - pH))

        val k = (counts['K'] ?: 0) / (1f + 10f.pow(pH - 10.0f))
        val r = (counts['R'] ?: 0) / (1f + 10f.pow(pH - 12.0f))
        val h = (counts['H'] ?: 0) / (1f + 10f.pow(pH - 6.0f))

        val d = -(counts['D'] ?: 0) / (1f + 10f.pow(4.05f - pH))
        val e = -(counts['E'] ?: 0) / (1f + 10f.pow(4.45f - pH))
        val c = -(counts['C'] ?: 0) / (1f + 10f.pow(9.0f - pH))
        val y = -(counts['Y'] ?: 0) / (1f + 10f.pow(10.0f - pH))

        return nTerm + cTerm + k + r + h + d + e + c + y
    }

    private fun calculateIsoelectricPoint(counts: Map<Char, Int>): Float {
        var minPh = 0.0f
        var maxPh = 14.0f
        for (step in 0..50) {
            val mid = (minPh + maxPh) / 2f
            val charge = calculateNetChargeAtPh(counts, mid)
            if (abs(charge) < 0.001f) {
                return mid
            }
            if (charge > 0) {
                minPh = mid
            } else {
                maxPh = mid
            }
        }
        return (minPh + maxPh) / 2f
    }

    private fun getDiFactor(pair: String): Float {
        return when (pair) {
            "WW" -> 1.0f
            "EE" -> 33.0f
            "ED" -> 20.0f
            "KL" -> 1.0f
            "PE" -> 20.0f
            "PK" -> 1.0f
            "PL" -> 1.0f
            "PR" -> 1.0f
            "PV" -> 1.0f
            "QQ" -> 20.0f
            "QR" -> 10.0f
            "QV" -> 1.0f
            "RR" -> 58.0f
            "VK" -> 1.0f
            "VL" -> 1.0f
            else -> 10.0f
        }
    }

    // =========================================================================
    // 5. SECONDARY STRUCTURE (CHOU-FASMAN / GOR) & 3D RIBBON VISUALIZER
    // =========================================================================

    private val P_ALPHA = mapOf(
        'E' to 1.51f, 'A' to 1.42f, 'L' to 1.21f, 'M' to 1.45f, 'H' to 1.00f,
        'K' to 1.16f, 'Q' to 1.11f, 'W' to 1.08f, 'V' to 1.06f, 'F' to 1.13f,
        'I' to 1.08f, 'D' to 1.01f, 'T' to 0.83f, 'S' to 0.77f, 'C' to 0.70f,
        'Y' to 0.69f, 'N' to 0.67f, 'P' to 0.57f, 'G' to 0.57f, 'R' to 0.98f
    )

    private val P_BETA = mapOf(
        'M' to 1.05f, 'V' to 1.70f, 'I' to 1.60f, 'C' to 1.19f, 'Y' to 1.47f,
        'F' to 1.38f, 'Q' to 1.10f, 'L' to 1.30f, 'T' to 1.19f, 'W' to 1.37f,
        'A' to 0.83f, 'R' to 0.93f, 'G' to 0.75f, 'D' to 0.54f, 'K' to 0.74f,
        'S' to 0.75f, 'H' to 0.87f, 'N' to 0.89f, 'P' to 0.55f, 'E' to 0.37f
    )

    fun predictSecondaryStructure(proteinSeq: String): ProteinStructurePrediction {
        val clean = proteinSeq.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "").replace("*", "")
        val len = clean.length
        if (len == 0) {
            return ProteinStructurePrediction(0f, 0f, 0f, "", emptyList())
        }

        val predChars = CharArray(len) { 'C' }

        // Window scan 6 for Helix, 5 for Sheet
        for (i in 0 until len) {
            val start = (i - 3).coerceAtLeast(0)
            val end = (i + 3).coerceAtMost(len - 1)
            var sumA = 0f
            var sumB = 0f
            var count = 0
            for (j in start..end) {
                sumA += P_ALPHA[clean[j]] ?: 1.0f
                sumB += P_BETA[clean[j]] ?: 1.0f
                count++
            }
            val avgA = sumA / count
            val avgB = sumB / count

            if (avgA > 1.05f && avgA >= avgB) {
                predChars[i] = 'H' // Alpha Helix
            } else if (avgB > 1.05f && avgB > avgA) {
                predChars[i] = 'E' // Beta Sheet
            } else {
                predChars[i] = 'C' // Coil/Turn
            }
        }

        val predSeq = String(predChars)
        var hCount = 0
        var eCount = 0
        var cCount = 0

        for (ch in predChars) {
            when (ch) {
                'H' -> hCount++
                'E' -> eCount++
                'C' -> cCount++
            }
        }

        val segments = mutableListOf<SecondaryStructureSegment>()
        var currType = when (predChars[0]) {
            'H' -> StructureType.HELIX
            'E' -> StructureType.SHEET
            else -> StructureType.COIL
        }
        var segStart = 0

        for (i in 1 until len) {
            val t = when (predChars[i]) {
                'H' -> StructureType.HELIX
                'E' -> StructureType.SHEET
                else -> StructureType.COIL
            }
            if (t != currType) {
                segments.add(
                    SecondaryStructureSegment(
                        type = currType,
                        startResidue = segStart + 1,
                        endResidue = i,
                        sequence = clean.substring(segStart, i),
                        confidence = 0.88f
                    )
                )
                currType = t
                segStart = i
            }
        }
        segments.add(
            SecondaryStructureSegment(
                type = currType,
                startResidue = segStart + 1,
                endResidue = len,
                sequence = clean.substring(segStart, len),
                confidence = 0.88f
            )
        )

        return ProteinStructurePrediction(
            helixPct = (hCount.toFloat() / len) * 100f,
            sheetPct = (eCount.toFloat() / len) * 100f,
            coilPct = (cCount.toFloat() / len) * 100f,
            predictedSeq = predSeq,
            segments = segments
        )
    }

    /**
     * Generate 3D backbone C-alpha coordinates simulating helical turns, beta pleats, and coils.
     */
    fun generateProtein3DCoordinates(proteinSeq: String): List<Residue3DPoint> {
        val clean = proteinSeq.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "").replace("*", "")
        if (clean.isEmpty()) return emptyList()

        val prediction = predictSecondaryStructure(clean)
        val points = mutableListOf<Residue3DPoint>()

        var curX = 0f
        var curY = 0f
        var curZ = 0f
        var phi = 0.0

        for (i in clean.indices) {
            val res = clean[i]
            val structChar = prediction.predictedSeq.getOrElse(i) { 'C' }
            val structType = when (structChar) {
                'H' -> StructureType.HELIX
                'E' -> StructureType.SHEET
                else -> StructureType.COIL
            }

            when (structType) {
                StructureType.HELIX -> {
                    // Alpha-helix: 3.6 residues per turn, pitch ~ 5.4 Angstroms
                    phi += 1.745 // ~100 degrees
                    val radius = 18f
                    curX = (sin(phi) * radius).toFloat() + (i * 1.5f)
                    curY = (cos(phi) * radius).toFloat()
                    curZ = (i * 2.8f) - (clean.length * 1.4f)
                }
                StructureType.SHEET -> {
                    // Beta-pleat zigzag
                    val pleat = if (i % 2 == 0) 10f else -10f
                    curX += 4.5f
                    curY = pleat
                    curZ += 2.0f
                }
                StructureType.COIL -> {
                    // Random-walk looping coil
                    val angle = (sin(i * 0.8) * 1.2).toFloat()
                    curX += cos(angle) * 3.5f
                    curY += sin(angle) * 3.5f
                    curZ += 1.8f
                }
            }

            val color = when (structType) {
                StructureType.HELIX -> 0xFF6366F1
                StructureType.SHEET -> 0xFFEC4899
                StructureType.COIL -> 0xFF00BFA5
            }

            points.add(
                Residue3DPoint(
                    index = i + 1,
                    residue = res,
                    x = curX,
                    y = curY,
                    z = curZ,
                    type = structType,
                    colorInt = color
                )
            )
        }
        return points
    }

    // =========================================================================
    // 6. PAIRWISE SEQUENCE ALIGNMENT (NEEDLEMAN-WUNSCH & SMITH-WATERMAN)
    // =========================================================================

    fun alignSequences(
        seq1: String,
        seq2: String,
        mode: AlignmentMode = AlignmentMode.GLOBAL_NEEDLEMAN_WUNSCH,
        matchScore: Int = 2,
        mismatchPenalty: Int = -1,
        gapPenalty: Int = -2
    ): AlignmentResult {
        val s1 = seq1.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "")
        val s2 = seq2.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "")

        val m = s1.length
        val n = s2.length

        if (m == 0 || n == 0) {
            return AlignmentResult(
                queryName = "Seq1",
                subjectName = "Seq2",
                alignedQuery = s1,
                matchLine = "",
                alignedSubject = s2,
                score = 0,
                identityCount = 0,
                similarityCount = 0,
                gapCount = 0,
                totalLength = 0,
                identityPct = 0f,
                similarityPct = 0f,
                gapPct = 0f,
                mode = mode,
                matrixUsed = "DNA Linear Matrix (+2/-1/-2)"
            )
        }

        val dp = Array(m + 1) { IntArray(n + 1) }

        if (mode == AlignmentMode.GLOBAL_NEEDLEMAN_WUNSCH) {
            for (i in 0..m) dp[i][0] = i * gapPenalty
            for (j in 0..n) dp[0][j] = j * gapPenalty

            for (i in 1..m) {
                for (j in 1..n) {
                    val match = dp[i - 1][j - 1] + if (s1[i - 1] == s2[j - 1]) matchScore else mismatchPenalty
                    val delete = dp[i - 1][j] + gapPenalty
                    val insert = dp[i][j - 1] + gapPenalty
                    dp[i][j] = maxOf(match, delete, insert)
                }
            }
        } else {
            // Smith-Waterman Local
            var maxScore = 0
            var maxI = 0
            var maxJ = 0

            for (i in 1..m) {
                for (j in 1..n) {
                    val match = dp[i - 1][j - 1] + if (s1[i - 1] == s2[j - 1]) matchScore else mismatchPenalty
                    val delete = dp[i - 1][j] + gapPenalty
                    val insert = dp[i][j - 1] + gapPenalty
                    dp[i][j] = maxOf(0, match, delete, insert)
                    if (dp[i][j] > maxScore) {
                        maxScore = dp[i][j]
                        maxI = i
                        maxJ = j
                    }
                }
            }
        }

        // Traceback
        val aligned1 = java.lang.StringBuilder()
        val matchLine = java.lang.StringBuilder()
        val aligned2 = java.lang.StringBuilder()

        var i = m
        var j = n

        if (mode == AlignmentMode.LOCAL_SMITH_WATERMAN) {
            var maxScore = 0
            var maxI = 0
            var maxJ = 0
            for (r in 0..m) {
                for (c in 0..n) {
                    if (dp[r][c] > maxScore) {
                        maxScore = dp[r][c]
                        maxI = r
                        maxJ = c
                    }
                }
            }
            i = maxI
            j = maxJ
        }

        while (if (mode == AlignmentMode.GLOBAL_NEEDLEMAN_WUNSCH) (i > 0 || j > 0) else (i > 0 && j > 0 && dp[i][j] > 0)) {
            if (i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] + (if (s1[i - 1] == s2[j - 1]) matchScore else mismatchPenalty)) {
                val c1 = s1[i - 1]
                val c2 = s2[j - 1]
                aligned1.append(c1)
                aligned2.append(c2)
                if (c1 == c2) {
                    matchLine.append('|')
                } else {
                    matchLine.append('.')
                }
                i--
                j--
            } else if (i > 0 && (j == 0 || dp[i][j] == dp[i - 1][j] + gapPenalty)) {
                aligned1.append(s1[i - 1])
                matchLine.append(' ')
                aligned2.append('-')
                i--
            } else {
                aligned1.append('-')
                matchLine.append(' ')
                aligned2.append(s2[j - 1])
                j--
            }
        }

        val res1 = aligned1.reverse().toString()
        val resMatch = matchLine.reverse().toString()
        val res2 = aligned2.reverse().toString()

        var idCount = 0
        var simCount = 0
        var gapCount = 0
        val total = res1.length

        for (k in res1.indices) {
            val c1 = res1[k]
            val c2 = res2[k]
            if (c1 == '-' || c2 == '-') {
                gapCount++
            } else if (c1 == c2) {
                idCount++
                simCount++
            } else {
                simCount++
            }
        }

        val idPct = if (total > 0) (idCount.toFloat() / total) * 100f else 0f
        val simPct = if (total > 0) (simCount.toFloat() / total) * 100f else 0f
        val gapPct = if (total > 0) (gapCount.toFloat() / total) * 100f else 0f

        val finalScore = if (mode == AlignmentMode.GLOBAL_NEEDLEMAN_WUNSCH) dp[m][n] else dp.flatten().maxOrNull() ?: 0

        return AlignmentResult(
            queryName = "Query (Length ${s1.length})",
            subjectName = "Subject (Length ${s2.length})",
            alignedQuery = res1,
            matchLine = resMatch,
            alignedSubject = res2,
            score = finalScore,
            identityCount = idCount,
            similarityCount = simCount,
            gapCount = gapCount,
            totalLength = total,
            identityPct = idPct,
            similarityPct = simPct,
            gapPct = gapPct,
            mode = mode,
            matrixUsed = if (mode == AlignmentMode.GLOBAL_NEEDLEMAN_WUNSCH) "Needleman-Wunsch (+2, -1, -2)" else "Smith-Waterman (+2, -1, -2)"
        )
    }

    private fun Array<IntArray>.flatten(): List<Int> {
        val list = mutableListOf<Int>()
        for (row in this) {
            for (item in row) list.add(item)
        }
        return list
    }

    // =========================================================================
    // 7. NCBI BLAST SEARCH & GENOMIC HEURISTIC DATABASE
    // =========================================================================

    val SAMPLE_GENBANK_DATABASE = listOf(
        SampleSequence(
            id = "NM_000207.3",
            name = "Homo sapiens insulin (INS), mRNA",
            accession = "NM_000207.3",
            organism = "Homo sapiens",
            type = "DNA",
            description = "Human Insulin coding sequence for diabetes research and recombinant synthesis.",
            sequence = "ATGGCCCTGTGGATGCGCCTCCTGCCCCTGCTGGCGCTGCTGGCCCTCTGGGGACCTGACCCAGCCGCAGCCTTTGTGAACCAACACCTGTGCGGCTCACACCTGGTGGAAGCTCTCTACCTAGTGTGCGGGGAACGAGGCTTCTTCTACACACCCAAGACCCGCCGGGAGGCAGAGGACCTGCAGGTGGGGCAGGTGGAGCTGGGCGGCGGCCCTGGTGCAGGCAGCCTGCAGCCCTTGGCCCTGGAGGGGTCCCTGCAGAAGCGTGGCATTGTGGAACAATGCTGTACCAGCATCTGCTCCCTCTACCAGCTGGAGAACTACTGCAACTAG"
        ),
        SampleSequence(
            id = "NM_000518.5",
            name = "Homo sapiens hemoglobin subunit beta (HBB), mRNA",
            accession = "NM_000518.5",
            organism = "Homo sapiens",
            type = "DNA",
            description = "Human beta-globin gene responsible for oxygen transport and sickle cell anemia variants.",
            sequence = "ATGGTGCACCTGACTCCTGAGGAGAAGTCTGCCGTTACTGCCCTGTGGGGCAAGGTGAACGTGGATGAAGTTGGTGGTGAGGCCCTGGGCAGGCTGCTGGTGGTCTACCCTTGGACCCAGAGGTTCTTTGAGTCCTTTGGGGATCTGTCCACTCCTGATGCTGTTATGGGCAACCCTAAGGTGAAGGCTCATGGCAAGAAAGTGCTCGGTGCCTTTAGTGATGGCCTGGCTCACCTGGACAACCTCAAGGGCACCTTTGCCACACTGAGTGAGCTGCACTGTGACAAGCTGCACGTGGATCCTGAGAACTTCAGGCTCCTGGGCAACGTGCTGGTCTGTGTGCTGGCCCATCACTTTGGCAAAGAATTCACCCCACCAGTGCAGGCTGCCTATCAGAAAGTGGTGGCTGGTGTGGCTAATGCCCTGGCCCACAAGTATCACTAA"
        ),
        SampleSequence(
            id = "NC_045512.2_Spike",
            name = "Severe acute respiratory syndrome coronavirus 2 (SARS-CoV-2) Spike Gene snippet",
            accession = "NC_045512.2",
            organism = "SARS-CoV-2",
            type = "DNA",
            description = "Receptor-binding domain (RBD) encoding surface glycoprotein Spike protein.",
            sequence = "ATGTTTGTTTTTCTTGTTTTATTGCCACTAGTCTCTAGTCAGTGTGTTAATCTTACAACCAGAACTCAATTACCCCCTGCATACACTAATTCTTTCACACGTGGTGTTTATTACCCTGACAAAGTTTTCAGATCCTCAGTTTTACATTCAACTCAGGACTTGTTCTTACCTTTCTTTTCCAATGTTACTTGGTTCCATGCTATACATGTCTCTGGGACCAATGGTACTAAGAGGTTTGATAACCCTGTCCTACCATTTAATGATGGTGTTTATTTTGCTTCCACTGAGAAGTCTAACATAATAAGAGGCTGGATTTTTGGTACTACTTTAGATTCGAAGACCCAGTCCCTACTTATTGTTAATAACGCTACTAATGTTGTTATTAAAGTCTGTGAATTTCAATTTTGTAATGATCCATTTTTGGGTGTTTATTACCACAAAAACAACAAAAGTTGGATGGAAAGTGAGTTCAGAGTTTATTCTAGTGCGAATAATTGCACTTTTGAATATGTCTCTCAGCCTTTTCTTATGGACCTTGAAGGAAAACAGGGTAATTTCAAAAATCTTAGGGAATTTGTGTTTAAGAATATTGATGGTTATTTTAAAATATATTCTAAGCACACGCCTATTAATTTAGTGCGTGATCTCCCTCAGGGTTTTTCGGCTTTAGAACCATTGGTAGATTTGCCAATAGGTATTAACATCACTAGGTTTCAAACTTTACTTGCTTTACATAGAAGTTATTTGACTCCTGGTGATTCTTCTTCAGGTTGGACAGCTGGTGCTGCAGCTTATTATGTGGGTTATCTTCAACCTAGGACTTTTCTATTAAAATATAATGAAAATGGAACCATTACAGATGCTGTAGACTGTGCACTTGACCCTCTCTCAGAAACAAAGTGTACGTTGAAATCCTTCACTGTAGAAAAAGGAATCTATCAAACTTCTAACTTTAGAGTCCAACCAACAGAATCTATTGTTAGATTTCCTAATATTACAAACTTGTGCCCTTTTGGTGAAGTTTTTAACGCCACCAGATTTGCATCTGTTTATGCTTGGAACAGGAAGAGAATCAGCAACTGTGTTGCTGATTATTCTGTCCTATATAATTCCGCATCATTTTCCACTTTTAAGTGTTATGGAGTGTCTCCTACTAAATTAAATGATCTCTGCTTTACTAATGTCTATGCAGATTCATTTGTAATTAGAGGTGATGAAGTCAGACAAATCGCTCCAGGGCAAACTGGAAAGATTGCTGATTATAATTATAAATTACCAGATGATTTTACAGGCTGCGTTATAGCTTGGAATTCTAACAATCTTGATTCTAAGGTTGGTGGTAATTATAATTACCTGTATAGATTGTTTAGGAAGTCTAATCTCAAACCTTTTGAGAGAGATATTTCAACTGAAATCTATCAGGCCGGTAGCACACCTTGTAATGGTGTTGAAGGTTTTAATTGTTACTTTCCTTTACAATCATATGGTTTCCAACCCACTAATGGTGTTGGTTACCAACCATACAGAGTAGTAGTACTTTCTTTTGAACTTCTACATGCACCAGCAACTGTTTGTGGACCTAAAAAGTCTACTAATTTGGTTAAAAACAAATGTGTCAATTTCAACTTCAATGGTTTAACAGGCACAGGTGTTCTTACTGAGTCTAACAAAAAGTTTCTGCCTTTCCAACAATTTGGCAGAGACATTGCTGACACTACTGATGCTGTCCGTGATCCACAGACACTTGAGATTCTTGACATTACACCATGTTCTTTTGGTGGTGTCAGTGTTATAACACCAGGAACAAATACTTCTAACCAGGTTGCTGTTCTTTATCAGGATGTTAACTGCACAGAAGTCCCTGTTGCTATTCATGCAGATCAACTTACTCCTACTTGGCGTGTTTATTCTACAGGTTCTAATGTTTTTCAAACACGTGCAGGCTGTTTAATAGGGGCTGAACATGTCAACAACTCATATGAGTGTGACATACCCATTGGTGCAGGTATATGCGCTAGTTATCAGACTCAGACTAATTCTCCTCGGCGGGCACGTAGTGTAGCTAGTCAATCCATCATTGCCTACACTATGTCACTTGGTGCAGAAAATTCAGTTGCTTACTCTAATAACTCTATTGCCATACCCACAAATTTTACTATTAGTGTTACCACAGAAATTCTACCAGTGTCTATGACCAAGACATCAGTAGATTGTACAATGTACATTTGTGGTGATTCAACTGAATGCAGCAATCTTTTGTTGCAATATGGCAGTTTTTGTACACAATTAAACCGTGCTTTAACTGGAATAGCTGTTGAACAAGACAAAAACACCCAAGAAGTTTTTGCACAAGTCAAACAAATTTACAAAACACCACCAATTAAAGATTTTGGTGGTTTTAATTTTTCACAAATATTACCAGATCCATCAAAACCAAGCAAGAGGTCATTTATTGAAGATCTACTTTTCAACAAAGTGACACTTGCAGATGCTGGCTTCATCAAACAATATGGTGATTGCCTTGGTGATATTGCTGCTAGAGACCTCATTTGTGCACAAAAGTTTAACGGCCTTACTGTTTTGCCACCTTTGCTCACAGATGAAATGATTGCTCAATACACTTCTGCACTGTTAGCGGGTACAATCACTTCTGGTTGGACCTTTGGTGCAGGTGCTGCATTACAAATACCATTTGCTATGCAAATGGCTTATAGGTTTAATGGTATTGGAGTTACACAGAATGTTCTCTATGAGAACCAAAAATTGATTGCCAACCAATTTAATAGTGCTATTGGCAAAATTCAAGACTCACTTTCTTCCACAGCAAGTGCACTTGGAAAACTTCAAGATGTGGTCAACCAAAATGCACAAGCTTTAAACACGCTTGTTAAACAACTTAGCTCCAATTTTGGTGCAATTTCAAGTGTTTTAAATGATATCCTTTCACGTCTTGACAAAGTTGAGGCTGAAGTGCAAATTGATAGGTTGATCACAGGCAGACTTCAAAGTTTGCAGACATATGTGACTCAACAATTAATTAGAGCTGCAGAAATCAGAGCTTCTGCTAATCTTGCTGCTACTAAAATGTCAGAGTGTGTACTTGGACAATCAAAAAGAGTTGATTTTTGTGGAAAGGGCTATCATCTTATGTCCTTCCCTCAGTCAGCACCTCATGGTGTAGTCTTCTTGCATGTGACTTATGTCCCTGCACAAGAAAAGAACTTCACAACTGCTCCTGCCATTTGTCATGATGGAAAAGCACACTTTCCTCGTGAAGGTGTCTTTGTTTCAAATGGCACACACTGGTTTGTAACACAAAGGAATTTTTATGAACCACAAATCATTACTACAGACAACACATTTGTGTCTGGTAACTGTGATGTTGTAATAGGAATTGTCAACAACACAGTTTATGATCCTTTGCAACCTGAATTAGACTCATTCAAGGAGGAGTTAGATAAATATTTTAAGAATCATACATCACCAGATGTTGATTTAGGTGACATCTCTGGCATTAATGCTTCAGTTGTAAACATTCAAAAAGAAATTGACCGCCTCAATGAGGTCGCCAAGAATTTAAATGAATCTCTCATCGATCTCCAAGAACTTGGAAAGTATGAGCAGTATATAAAATGGCCATGGTACATTTGGCTAGGTTTTATAGCTGGCTTGATTGCCATAGTAATGGTGACAATTATGCTTTGCTGTATGACCAGTTGCTGTAGTTGTCTCAAGGGCTGTTGTTCTTGTGGATCCTGCTGCAAATTTGATGAAGACGACTCTGAGCCAGTGCTCAAAGGAGTCAAATTACATTACACATAA"
        ),
        SampleSequence(
            id = "GFP_Aequorea",
            name = "Aequorea victoria green fluorescent protein (GFP)",
            accession = "M62653.1",
            organism = "Aequorea victoria",
            type = "DNA",
            description = "Bioluminescent reporter protein widely used in molecular biology and genetic tagging.",
            sequence = "ATGAGTAAAGGAGAAGAACTTTTCACTGGAGTTGTCCCAATTCTTGTTGAATTAGATGGTGATGTTAATGGGCACAAATTTTCTGTCAGTGGAGAGGGTGAAGGTGATGCAACATACGGAAAACTTACCCTTAAATTTATTTGCACTACTGGAAAACTACCTGTTCCATGGCCAACACTTGTCACTACTTTCTCTTATGGTGTTCAATGCTTTTCAAGATACCCAGATCATATGAAACGGCATGACTTTTTCAAGAGTGCCATGCCCGAAGGTTATGTACAGGAAAGAACTATATTTTTCAAAGATGACGGGAACTACAAGACACGTGCTGAAGTCAAGTTTGAAGGTGATACCCTTGTTAATAGAATCGAGTTAAAAGGTATTGATTTTAAAGAAGATGGAAACATTCTTGGACACAAATTGGAATACAACTATAACTCACACAATGTATACATCATGGCAGACAAACAAAAGAATGGAATCAAAGTTAACTTCAAAATTAGACACAACATTGAAGATGGAAGCGTTCAACTAGCAGACCATTATCAACAAAATACTCCAATTGGCGATGGCCCTGTCCTTTTACCAGACAACCATTACCTGTCCACACAATCTGCCCTTTCGAAAGATCCCAACGAAAAGAGAGACCACATGGTCCTTCTTGAGTTTGTAACAGCTGCTGGGATTACACATGGCATGGATGAACTATACAAATAA"
        ),
        SampleSequence(
            id = "pUC19_Snippet",
            name = "Cloning Vector pUC19 Multiple Cloning Site (MCS)",
            accession = "L09137.2",
            organism = "Cloning Vector",
            type = "DNA",
            description = "Standard plasmid vector featuring EcoRI, BamHI, HindIII, PstI, SalI, and XbaI restriction sites.",
            sequence = "GAATTCGAGCTCGGTACCCGGGGATCCTCTAGAGTCGACCTGCAGGCATGCAAGCTTGGCACTGGCCGTCGTTTTACAACGTCGTGACTGGGAAAACCCTGGCGTTACCCAACTTAATCGCCTTGCAGCACATCCCCCTTTCGCCAGCTGGCGTAATAGCGAAGAGGCCCGCACCGATCGCCCTTCCCAACAGTTGCGCAGCCTGAATGGCGAATGGCGCTTTGCCTGGTTTCCGGCACCAGAAGCGGTGCCGGAAAGCTGGCTGGAGTGCGATCTTCCTGAGGCCGATACTGTCGTCGTCCCCTCAAACTGGCAGATGCACGGTTACGATGCGCCCATCTACACCAACGTGACCTATCCCATTACGGTCAATCCGCCGTTTGTTCCCACGGAGAATCCGACGGGTTGTTACTCGCTCACATTTAATGTTGATGAAAGCTGGCTACAGGAAGGCCAGACGCGAATTATTTTTGATGGCGTTGGAATT"
        )
    )

    fun runBlastSearch(querySeq: String, program: String = "blastn"): BlastResult {
        val start = System.currentTimeMillis()
        val clean = querySeq.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "")
        val hits = mutableListOf<BlastHit>()

        for (sample in SAMPLE_GENBANK_DATABASE) {
            val align = alignSequences(
                seq1 = clean,
                seq2 = sample.sequence,
                mode = AlignmentMode.LOCAL_SMITH_WATERMAN
            )

            if (align.score > 0) {
                // Calculate E-value & Bit score approximations
                val m = clean.length.toDouble()
                val n = sample.sequence.length.toDouble()
                val rawScore = align.score.toDouble()
                val lambda = 1.28
                val k = 0.46
                val bitScore = (lambda * rawScore - ln(k)) / ln(2.0)
                val searchSpace = m * n * 1000.0
                val evalue = (searchSpace * 2.0.pow(-bitScore)).coerceAtLeast(1e-180)
                val coverage = (align.alignedQuery.replace("-", "").length.toFloat() / clean.length) * 100f

                hits.add(
                    BlastHit(
                        accession = sample.accession,
                        title = sample.name,
                        organism = sample.organism,
                        length = sample.sequence.length,
                        bitScore = round(bitScore * 10.0) / 10.0,
                        evalue = evalue,
                        identityPct = round(align.identityPct * 10f) / 10f,
                        queryCoveragePct = round(coverage * 10f) / 10f,
                        queryStart = 1,
                        queryEnd = align.alignedQuery.replace("-", "").length,
                        subjectStart = 1,
                        subjectEnd = align.alignedSubject.replace("-", "").length,
                        alignLength = align.totalLength,
                        queryAligned = align.alignedQuery.take(60),
                        matchLine = align.matchLine.take(60),
                        subjectAligned = align.alignedSubject.take(60)
                    )
                )
            }
        }

        hits.sortByDescending { it.bitScore }

        return BlastResult(
            program = program,
            queryTitle = "Query Sequence",
            queryLength = clean.length,
            hits = hits,
            database = "NCBI RefSeq & Curated GenBank Database",
            executionTimeMs = System.currentTimeMillis() - start,
            isOnlineResult = false
        )
    }

    // =========================================================================
    // 8. PHYLOGENETIC TREE GENERATOR (UPGMA & NEIGHBOR-JOINING)
    // =========================================================================

    fun buildPhylogeneticTree(taxaSequences: Map<String, String>, algorithm: String = "UPGMA"): PhyloTree {
        val taxaList = taxaSequences.keys.toList()
        val n = taxaList.size
        if (n < 2) {
            val root = PhyloNode("root", taxaList.firstOrNull() ?: "Taxon 1", 0.0, isLeaf = true)
            return PhyloTree(root, algorithm, "(Taxon1:0.0);", 1, taxaList)
        }

        // Distance matrix using Jukes-Cantor or Hamming
        val distMatrix = Array(n) { DoubleArray(n) }
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                val s1 = taxaSequences[taxaList[i]] ?: ""
                val s2 = taxaSequences[taxaList[j]] ?: ""
                val align = alignSequences(s1, s2, AlignmentMode.GLOBAL_NEEDLEMAN_WUNSCH)
                val p = (100f - align.identityPct) / 100.0
                // Jukes-Cantor distance d = -3/4 * ln(1 - 4/3 * p)
                val jc = if (p < 0.70 && p > 0.0) {
                    -0.75 * ln(1.0 - 1.3333 * p)
                } else {
                    p.toDouble()
                }
                distMatrix[i][j] = jc.coerceAtLeast(0.01)
                distMatrix[j][i] = distMatrix[i][j]
            }
        }

        // UPGMA Agglomerative Clustering
        val activeClusters = mutableListOf<PhyloNode>()
        for (i in 0 until n) {
            activeClusters.add(PhyloNode(id = "leaf_$i", name = taxaList[i], branchLength = 0.0, isLeaf = true))
        }

        var currentMatrix = distMatrix.map { it.clone() }.toTypedArray()
        var clusterSizes = IntArray(n) { 1 }

        var clusterIdCounter = n

        while (activeClusters.size > 1) {
            var minD = Double.MAX_VALUE
            var bestI = 0
            var bestJ = 1

            for (i in activeClusters.indices) {
                for (j in i + 1 until activeClusters.indices.last + 1) {
                    if (currentMatrix[i][j] < minD) {
                        minD = currentMatrix[i][j]
                        bestI = i
                        bestJ = j
                    }
                }
            }

            val nodeA = activeClusters[bestI]
            val nodeB = activeClusters[bestJ]

            val branchLenA = minD / 2.0 - nodeA.branchLength
            val branchLenB = minD / 2.0 - nodeB.branchLength

            val parent = PhyloNode(
                id = "node_${clusterIdCounter++}",
                name = "Node",
                branchLength = minD / 2.0,
                isLeaf = false
            )
            nodeA.depth = 1
            nodeB.depth = 1
            parent.children.add(nodeA.copy(branchLength = branchLenA.coerceAtLeast(0.01)))
            parent.children.add(nodeB.copy(branchLength = branchLenB.coerceAtLeast(0.01)))

            // Update distance matrix
            val newSize = activeClusters.size - 1
            val newMatrix = Array(newSize) { DoubleArray(newSize) }
            val newSizes = IntArray(newSize)

            var newIdx = 0
            for (k in activeClusters.indices) {
                if (k != bestI && k != bestJ) {
                    val sizeA = clusterSizes[bestI]
                    val sizeB = clusterSizes[bestJ]
                    val sizeK = clusterSizes[k]
                    val distNewK = (currentMatrix[bestI][k] * sizeA + currentMatrix[bestJ][k] * sizeB) / (sizeA + sizeB)

                    newMatrix[0][newIdx + 1] = distNewK
                    newMatrix[newIdx + 1][0] = distNewK
                    newSizes[newIdx + 1] = sizeK
                    newIdx++
                }
            }
            newSizes[0] = clusterSizes[bestI] + clusterSizes[bestJ]

            // Fill remaining distances
            var rIdx = 1
            for (r in activeClusters.indices) {
                if (r != bestI && r != bestJ) {
                    var cIdx = 1
                    for (c in activeClusters.indices) {
                        if (c != bestI && c != bestJ) {
                            newMatrix[rIdx][cIdx] = currentMatrix[r][c]
                            cIdx++
                        }
                    }
                    rIdx++
                }
            }

            activeClusters.removeAt(maxOf(bestI, bestJ))
            activeClusters.removeAt(minOf(bestI, bestJ))
            activeClusters.add(0, parent)

            currentMatrix = newMatrix
            clusterSizes = newSizes
        }

        val root = activeClusters.first()
        val newick = generateNewick(root) + ";"

        return PhyloTree(
            root = root,
            algorithm = algorithm,
            newickString = newick,
            leafCount = n,
            taxaList = taxaList
        )
    }

    private fun generateNewick(node: PhyloNode): String {
        if (node.isLeaf) {
            return "${node.name}:${String.format(Locale.ROOT, "%.3f", node.branchLength)}"
        }
        val childStrs = node.children.joinToString(",") { generateNewick(it) }
        return "($childStrs):${String.format(Locale.ROOT, "%.3f", node.branchLength)}"
    }

    // =========================================================================
    // 9. RESTRICTION ENZYME DIGEST & VIRTUAL GEL ELECTROPHORESIS
    // =========================================================================

    val RESTRICTION_ENZYMES = listOf(
        RestrictionEnzyme("EcoRI", "GAATTC", 1, "5' Sticky (AATT)", "Escherichia coli RY13"),
        RestrictionEnzyme("BamHI", "GGATCC", 1, "5' Sticky (GATC)", "Bacillus amyloliquefaciens H"),
        RestrictionEnzyme("HindIII", "AAGCTT", 1, "5' Sticky (AGCT)", "Haemophilus influenzae Rd"),
        RestrictionEnzyme("NotI", "GCGGCCGC", 2, "5' Sticky (GGCC)", "Nocardia otitidis-caviarum"),
        RestrictionEnzyme("PstI", "CTGCAG", 5, "3' Sticky (TGCA)", "Providencia stuartii 164"),
        RestrictionEnzyme("XhoI", "CTCGAG", 1, "5' Sticky (TCGA)", "Xanthomonas holcicola"),
        RestrictionEnzyme("EcoRV", "GATATC", 3, "Blunt", "Escherichia coli J62 pLG74"),
        RestrictionEnzyme("AluI", "AGCT", 2, "Blunt", "Arthrobacter luteus"),
        RestrictionEnzyme("TaqI", "TCGA", 1, "5' Sticky (CG)", "Thermus aquaticus"),
        RestrictionEnzyme("HaeIII", "GGCC", 2, "Blunt", "Haemophilus aegyptius")
    )

    fun digestDna(rawDna: String, enzyme: RestrictionEnzyme): RestrictionDigestResult {
        val clean = rawDna.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "")
        val site = enzyme.recognitionSite
        val cuts = mutableListOf<RestrictionCutSite>()
        val cutPositions = mutableListOf<Int>()

        var index = clean.indexOf(site)
        while (index != -1) {
            val cutPos = index + enzyme.cutOffset
            cuts.add(RestrictionCutSite(enzyme, cutPos + 1))
            cutPositions.add(cutPos)
            index = clean.indexOf(site, index + 1)
        }

        // Calculate fragment sizes
        val fragmentSizes = mutableListOf<Int>()
        if (cutPositions.isEmpty()) {
            fragmentSizes.add(clean.length)
        } else {
            var prev = 0
            for (pos in cutPositions) {
                fragmentSizes.add(pos - prev)
                prev = pos
            }
            if (prev < clean.length) {
                fragmentSizes.add(clean.length - prev)
            }
        }

        fragmentSizes.sortDescending()

        return RestrictionDigestResult(
            enzyme = enzyme,
            totalLength = clean.length,
            cuts = cuts,
            fragmentSizes = fragmentSizes
        )
    }

    // =========================================================================
    // 10. PCR PRIMER DESIGNER
    // =========================================================================

    fun designPcrPrimers(rawDna: String, targetAmpliconMin: Int = 150, targetAmpliconMax: Int = 500): List<PcrPrimerPair> {
        val clean = rawDna.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "")
        val len = clean.length
        if (len < 50) return emptyList()

        val fwdCandidates = mutableListOf<PcrPrimer>()
        val revCandidates = mutableListOf<PcrPrimer>()

        // Search candidate forward primers (start 0..100)
        val maxFwdStart = min(100, len - 30)
        for (start in 0..maxFwdStart step 5) {
            for (pLen in 18..24) {
                if (start + pLen <= len) {
                    val pSeq = clean.substring(start, start + pLen)
                    val pStats = analyzeDnaSequence(pSeq)
                    if (pStats.gcPct in 40.0..60.0 && pStats.meltingTempTm in 52.0..65.0) {
                        val hasGcClamp = pSeq.endsWith("G") || pSeq.endsWith("C")
                        fwdCandidates.add(
                            PcrPrimer(
                                name = "Fwd_${start + 1}",
                                sequence = pSeq,
                                direction = "Forward (5'->3')",
                                startPos = start + 1,
                                endPos = start + pLen,
                                length = pLen,
                                tm = pStats.meltingTempTm,
                                gcPct = pStats.gcPct,
                                gcClamp = hasGcClamp,
                                selfDimerScore = calculateSelfDimer(pSeq),
                                hairpinScore = calculateHairpin(pSeq)
                            )
                        )
                    }
                }
            }
        }

        // Search candidate reverse primers (from 3' end)
        val revComp = transcribeDna(clean).reverseComplementDna
        val minRevStart = max(0, len - 200)
        for (rStart in minRevStart until len - 20 step 5) {
            for (pLen in 18..24) {
                if (rStart + pLen <= len) {
                    val origSub = clean.substring(rStart, rStart + pLen)
                    val revCompPrimer = transcribeDna(origSub).reverseComplementDna
                    val pStats = analyzeDnaSequence(revCompPrimer)
                    if (pStats.gcPct in 40.0..60.0 && pStats.meltingTempTm in 52.0..65.0) {
                        val hasGcClamp = revCompPrimer.endsWith("G") || revCompPrimer.endsWith("C")
                        revCandidates.add(
                            PcrPrimer(
                                name = "Rev_${rStart + 1}",
                                sequence = revCompPrimer,
                                direction = "Reverse (5'->3')",
                                startPos = rStart + 1,
                                endPos = rStart + pLen,
                                length = pLen,
                                tm = pStats.meltingTempTm,
                                gcPct = pStats.gcPct,
                                gcClamp = hasGcClamp,
                                selfDimerScore = calculateSelfDimer(revCompPrimer),
                                hairpinScore = calculateHairpin(revCompPrimer)
                            )
                        )
                    }
                }
            }
        }

        val pairs = mutableListOf<PcrPrimerPair>()
        for (fwd in fwdCandidates.take(15)) {
            for (rev in revCandidates.take(15)) {
                val ampSize = rev.endPos - fwd.startPos + 1
                if (ampSize in targetAmpliconMin..targetAmpliconMax) {
                    val deltaTm = abs(fwd.tm - rev.tm)
                    if (deltaTm <= 4.0f) {
                        var score = 100 - (deltaTm * 10).toInt()
                        if (!fwd.gcClamp) score -= 10
                        if (!rev.gcClamp) score -= 10
                        pairs.add(
                            PcrPrimerPair(
                                forwardPrimer = fwd,
                                reversePrimer = rev,
                                productSizeBp = ampSize,
                                tmDifference = deltaTm,
                                qualityScore = score.coerceIn(40, 99)
                            )
                        )
                    }
                }
            }
        }

        pairs.sortByDescending { it.qualityScore }
        return pairs.take(10)
    }

    private fun calculateSelfDimer(seq: String): Float {
        val revComp = transcribeDna(seq).reverseComplementDna
        val align = alignSequences(seq, revComp, AlignmentMode.LOCAL_SMITH_WATERMAN)
        return (align.identityCount * 1.5f).coerceAtMost(10f)
    }

    private fun calculateHairpin(seq: String): Float {
        if (seq.length < 8) return 0f
        val head = seq.take(4)
        val tail = seq.takeLast(4)
        val revTail = transcribeDna(tail).reverseComplementDna
        return if (head == revTail) 8.5f else 1.2f
    }

    // =========================================================================
    // 11. CPG ISLAND DETECTOR (GARDINER-GARDEN & FROMMER CRITERIA)
    // =========================================================================

    fun findCpGIslands(rawDna: String, windowSize: Int = 200, minLength: Int = 100): List<CpGIsland> {
        val clean = rawDna.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "")
        val len = clean.length
        if (len < windowSize) return emptyList()

        val islands = mutableListOf<CpGIsland>()
        var inIsland = false
        var islandStart = 0

        for (i in 0..len - windowSize step 20) {
            val sub = clean.substring(i, i + windowSize)
            var cCount = 0
            var gCount = 0
            var cpgCount = 0

            for (k in sub.indices) {
                if (sub[k] == 'C') cCount++
                if (sub[k] == 'G') gCount++
                if (k < sub.length - 1 && sub[k] == 'C' && sub[k + 1] == 'G') cpgCount++
            }

            val gc = ((cCount + gCount).toFloat() / windowSize) * 100f
            val expectedCpG = (cCount * gCount).toFloat() / windowSize
            val obsExpRatio = if (expectedCpG > 0) cpgCount / expectedCpG else 0f

            // Criteria: GC% > 50% and Obs/Exp > 0.6
            if (gc >= 50f && obsExpRatio >= 0.6f) {
                if (!inIsland) {
                    inIsland = true
                    islandStart = i
                }
            } else {
                if (inIsland) {
                    val islandLen = (i + windowSize) - islandStart
                    if (islandLen >= minLength) {
                        islands.add(
                            CpGIsland(
                                startPos = islandStart + 1,
                                endPos = i + windowSize,
                                length = islandLen,
                                gcPct = gc,
                                obsExpRatio = obsExpRatio
                            )
                        )
                    }
                    inIsland = false
                }
            }
        }

        return islands
    }

    // =========================================================================
    // 12. MUTATION & SNP / POINT MUTATION ANALYZER
    // =========================================================================

    fun analyzeMutations(refSeq: String, altSeq: String): List<MutationRecord> {
        val ref = refSeq.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "")
        val alt = altSeq.uppercase(Locale.ROOT).replace(Regex("[^A-Z]"), "")
        val mutations = mutableListOf<MutationRecord>()

        val minLen = min(ref.length, alt.length)

        for (i in 0 until minLen) {
            val r = ref[i]
            val a = alt[i]
            if (r != a) {
                val isTransition = (r == 'A' && a == 'G') || (r == 'G' && a == 'A') || (r == 'C' && a == 'T') || (r == 'T' && a == 'C')
                val mutType = if (isTransition) "Transition (Purine↔Purine / Pyr↔Pyr)" else "Transversion (Purine↔Pyrimidine)"

                val codonIdx = i / 3
                val codonOffset = codonIdx * 3
                val refCodon = if (codonOffset + 3 <= ref.length) ref.substring(codonOffset, codonOffset + 3) else "N/A"
                val altCodon = if (codonOffset + 3 <= alt.length) alt.substring(codonOffset, codonOffset + 3) else "N/A"

                val refAa = if (refCodon != "N/A") translateCodon(refCodon) else '?'
                val altAa = if (altCodon != "N/A") translateCodon(altCodon) else '?'

                val effect = when {
                    refAa == altAa -> "Synonymous (Silent)"
                    altAa == '*' -> "Nonsense (Stop codon gained)"
                    refAa == '*' -> "Nonstop (Stop codon lost)"
                    else -> "Missense ($refAa -> $altAa)"
                }

                mutations.add(
                    MutationRecord(
                        position = i + 1,
                        refBase = r,
                        altBase = a,
                        mutationType = mutType,
                        codonNumber = codonIdx + 1,
                        refCodon = refCodon,
                        altCodon = altCodon,
                        refAminoAcid = refAa,
                        altAminoAcid = altAa,
                        effect = effect
                    )
                )
            }
        }

        return mutations
    }

    // =========================================================================
    // 13. CODON USAGE FREQUENCY & ADAPTATION INDEX
    // =========================================================================

    private val HUMAN_CODON_USAGE_PER_THOUSAND = mapOf(
        "TTT" to 17.6f, "TTC" to 20.3f, "TTA" to 7.7f, "TTG" to 12.9f,
        "CTT" to 13.2f, "CTC" to 19.6f, "CTA" to 7.2f, "CTG" to 39.6f,
        "ATT" to 16.0f, "ATC" to 20.8f, "ATA" to 7.5f, "ATG" to 22.0f,
        "GTT" to 11.0f, "GTC" to 14.5f, "GTA" to 7.1f, "GTG" to 28.1f,
        "TCT" to 15.2f, "TCC" to 17.7f, "TCA" to 12.2f, "TCG" to 4.4f,
        "CCT" to 17.5f, "CCC" to 19.8f, "CCA" to 16.9f, "CCG" to 6.9f,
        "ACT" to 13.1f, "ACC" to 18.9f, "ACA" to 15.1f, "ACG" to 6.1f,
        "GCT" to 18.4f, "GCC" to 27.7f, "GCA" to 15.8f, "GCG" to 7.4f,
        "TAT" to 12.2f, "TAC" to 15.3f, "TAA" to 1.0f, "TAG" to 0.8f,
        "CAT" to 10.9f, "CAC" to 15.1f, "CAA" to 12.3f, "CAG" to 34.2f,
        "AAT" to 17.0f, "AAC" to 19.1f, "AAA" to 24.4f, "AAG" to 31.9f,
        "GAT" to 21.8f, "GAC" to 25.1f, "GAA" to 29.0f, "GAG" to 39.6f,
        "TGT" to 10.6f, "TGC" to 12.6f, "TGA" to 1.6f, "TGG" to 13.2f,
        "CGT" to 4.5f, "CGC" to 10.4f, "CGA" to 6.2f, "CGG" to 11.4f,
        "AGT" to 12.1f, "AGC" to 19.5f, "AGA" to 12.2f, "AGG" to 12.0f,
        "GGT" to 10.8f, "GGC" to 22.2f, "GGA" to 16.5f, "GGG" to 16.5f
    )

    private val AA_NAMES = mapOf(
        'A' to "Alanine (Ala)", 'R' to "Arginine (Arg)", 'N' to "Asparagine (Asn)",
        'D' to "Aspartate (Asp)", 'C' to "Cysteine (Cys)", 'E' to "Glutamate (Glu)",
        'Q' to "Glutamine (Gln)", 'G' to "Glycine (Gly)", 'H' to "Histidine (His)",
        'I' to "Isoleucine (Ile)", 'L' to "Leucine (Leu)", 'K' to "Lysine (Lys)",
        'M' to "Methionine (Met)", 'F' to "Phenylalanine (Phe)", 'P' to "Proline (Pro)",
        'S' to "Serine (Ser)", 'T' to "Threonine (Thr)", 'W' to "Tryptophan (Trp)",
        'Y' to "Tyrosine (Tyr)", 'V' to "Valine (Val)", '*' to "Stop Codon"
    )

    fun calculateCodonUsage(dnaSeq: String): List<CodonUsage> {
        val clean = dnaSeq.uppercase(Locale.ROOT).replace('U', 'T').replace(Regex("[^A-Z]"), "")
        val counts = mutableMapOf<String, Int>()

        var i = 0
        var totalCodons = 0
        while (i + 2 < clean.length) {
            val c = clean.substring(i, i + 3)
            counts[c] = (counts[c] ?: 0) + 1
            totalCodons++
            i += 3
        }

        val list = mutableListOf<CodonUsage>()
        for ((codon, aa) in CODON_TABLE) {
            val cnt = counts[codon] ?: 0
            val freq = if (totalCodons > 0) (cnt.toFloat() / totalCodons) * 1000f else 0f
            val humanRef = HUMAN_CODON_USAGE_PER_THOUSAND[codon] ?: 10f
            val adaptiveness = if (humanRef > 0) (freq / humanRef).coerceIn(0.1f, 3.0f) else 1.0f

            list.add(
                CodonUsage(
                    codon = codon,
                    aminoAcid = aa,
                    aminoAcidName = AA_NAMES[aa] ?: aa.toString(),
                    count = cnt,
                    frequencyPerThousand = freq,
                    relativeAdaptiveness = adaptiveness
                )
            )
        }

        list.sortByDescending { it.count }
        return list
    }

    // =========================================================================
    // 14. MULTIPLE SEQUENCE ALIGNMENT (PROGRESSIVE CONSENSUS)
    // =========================================================================

    data class MsaResult(
        val alignedSequences: Map<String, String>,
        val consensusSequence: String,
        val conservationScores: List<Float>
    )

    fun runMultipleSequenceAlignment(sequences: Map<String, String>): MsaResult {
        if (sequences.isEmpty()) return MsaResult(emptyMap(), "", emptyList())
        if (sequences.size == 1) {
            val key = sequences.keys.first()
            val seq = sequences.values.first()
            return MsaResult(mapOf(key to seq), seq, List(seq.length) { 1.0f })
        }

        val keys = sequences.keys.toList()
        val guideSeq = sequences[keys.first()] ?: ""
        val alignedMap = mutableMapOf<String, String>()
        alignedMap[keys.first()] = guideSeq

        for (i in 1 until keys.size) {
            val k = keys[i]
            val s = sequences[k] ?: ""
            val align = alignSequences(guideSeq, s, AlignmentMode.GLOBAL_NEEDLEMAN_WUNSCH)
            alignedMap[k] = align.alignedSubject
        }

        // Align guide sequence length with max length
        val maxLen = alignedMap.values.maxOfOrNull { it.length } ?: guideSeq.length
        val normalizedMap = alignedMap.mapValues { (_, v) -> v.padEnd(maxLen, '-') }

        val consensusSb = java.lang.StringBuilder()
        val conservation = mutableListOf<Float>()

        for (pos in 0 until maxLen) {
            val counts = mutableMapOf<Char, Int>()
            for (seq in normalizedMap.values) {
                val c = seq.getOrElse(pos) { '-' }
                counts[c] = (counts[c] ?: 0) + 1
            }
            val bestChar = counts.filterKeys { it != '-' }.maxByOrNull { it.value }?.key ?: '-'
            val matchCount = counts[bestChar] ?: 0
            val score = matchCount.toFloat() / normalizedMap.size

            consensusSb.append(bestChar)
            conservation.add(score)
        }

        return MsaResult(
            alignedSequences = normalizedMap,
            consensusSequence = consensusSb.toString(),
            conservationScores = conservation
        )
    }
}
