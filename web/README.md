# Genomica — Python & Biopython Web Application

This directory contains the full **Flask + Biopython** web application for genomic and bioinformatics analysis with the **Sophisticated Dark** aesthetic.

## Quick Start (Run Locally)

### 1. Prerequisites
Ensure Python 3.9+ is installed.

### 2. Install Dependencies
```bash
cd web
pip install -r requirements.txt
```

### 3. Run Web Server
```bash
python app.py
```

Open your browser and navigate to: **`http://localhost:5000`**

---

## 15+ Integrated Bioinformatics Modules & APIs

1. **DNA Composition & Stats**: Length, GC/AT ratios, nucleotide counts, Marmur/Wallace melting temperatures ($T_m$), and molecular weight ($M_w$).
2. **Genomic Skew & Purine Analysis**: GC-skew and AT-skew metrics for replication origin detection.
3. **RNA Transcription**: Automatic transcription to mRNA and reverse complement generation.
4. **6-Frame Translation**: Full forward ($+1, +2, +3$) and reverse ($-1, -2, -3$) reading frame processing.
5. **ORF Finder**: Detection and ranking of Open Reading Frames ($M \dots *$) by amino acid length.
6. **Protein Physicochemical Properties**: Isoelectric point ($pI$), net charge at pH 7, and Kyte-Doolittle hydropathy profile.
7. **3D Protein Ribbon Visualizer**: Interactive canvas rendering of alpha-helices, beta-sheets, and coils.
8. **Needleman-Wunsch Pairwise Alignment**: Global sequence alignment with custom match/mismatch/gap scoring.
9. **Smith-Waterman Alignment**: Local sequence alignment for conserved high-scoring motifs.
10. **NCBI BLASTn Search**: High-throughput $k$-mer seed alignment and E-value evaluation against GenBank records.
11. **Restriction Digest Simulator**: Virtual endonuclease cleavage for EcoRI, BamHI, HindIII, NotI, XhoI, EcoRV, and PstI.
12. **Virtual Agarose Gel Simulator**: Fragment size calculation and electrophoresis band migration simulator.
13. **PCR Primer Designer**: Forward and reverse primer generation with $T_m$ and GC clamp validation.
14. **CpG Island Finder**: Observed/Expected methylation density clustering.
15. **Codon Bias Analyzer**: Codon adaptation index and frequency analysis.
