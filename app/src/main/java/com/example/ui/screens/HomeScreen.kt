package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SampleSequence
import com.example.service.BioinformaticsEngine
import com.example.ui.components.DnaCompositionDonutChart
import com.example.ui.theme.*
import com.example.ui.viewmodel.BioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: BioViewModel,
    onNavigateToTool: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dnaSeq by viewModel.dnaInput.collectAsState()
    val seqTitle by viewModel.sequenceTitle.collectAsState()
    val stats by viewModel.dnaStats.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    var isEditingSeq by remember { mutableStateOf(false) }
    var tempSeqInput by remember { mutableStateOf(dnaSeq) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveNotes by remember { mutableStateOf("") }
    var snackbarMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(dnaSeq) {
        tempSeqInput = dnaSeq
    }

    Scaffold(
        snackbarHost = {
            snackbarMsg?.let { msg ->
                Snackbar(
                    modifier = Modifier.padding(16.dp),
                    action = {
                        TextButton(onClick = { snackbarMsg = null }) {
                            Text("OK", color = BioCyanAccent)
                        }
                    }
                ) { Text(msg) }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "BIOINFORMATICS SUITE",
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.sp,
                                color = BioMutedText
                            )
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "Genomica",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Light,
                                color = Color.White,
                                letterSpacing = (-0.5).sp
                            )
                            Text(
                                text = ".",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = BioNeonGreenPrimary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(BioDarkSurfaceElevated, CircleShape)
                            .border(1.dp, BioDarkBorderHighlight, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = "Account",
                            tint = BioNeonGreenPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Sequence Input & Quick Loader Card (Sophisticated Dark Container)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = BioDarkSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, BioDarkBorder)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SEQUENCE INPUT (FASTA/RAW)",
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    color = BioSubtleText
                                )
                            )
                            Surface(
                                shape = CircleShape,
                                color = BioNeonGreenPrimary.copy(alpha = 0.12f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, BioNeonGreenPrimary.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "DNA",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = TextStyle(
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = BioNeonGreenPrimary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (isEditingSeq) {
                            OutlinedTextField(
                                value = tempSeqInput,
                                onValueChange = { tempSeqInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .testTag("dna_input_field"),
                                placeholder = { Text("Paste FASTA or raw DNA sequence (A, T, G, C)...", color = BioSubtleText) },
                                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = BioDnaGreen),
                                maxLines = 6
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { tempSeqInput = "" },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, BioDarkBorderHighlight)
                                ) {
                                    Text("Clear", color = Color.White)
                                }
                                Button(
                                    onClick = {
                                        viewModel.updateDnaSequence(tempSeqInput, "User Custom Sequence")
                                        isEditingSeq = false
                                        snackbarMsg = "Sequence updated & analyzed (${tempSeqInput.length} bp)"
                                    },
                                    modifier = Modifier
                                        .weight(2f)
                                        .testTag("apply_sequence_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BioNeonGreenPrimary,
                                        contentColor = Color.Black
                                    )
                                ) {
                                    Text("ANALYZE", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            // Sequence viewer preview container (#0A0A0A)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(BioDarkSurfaceInset, RoundedCornerShape(16.dp))
                                    .border(1.dp, BioDarkBorderSubtle, RoundedCornerShape(16.dp))
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = if (dnaSeq.length > 200) "${dnaSeq.take(200)}... [${dnaSeq.length} bp]" else dnaSeq,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    lineHeight = 17.sp,
                                    color = BioDnaGreen
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { isEditingSeq = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BioNeonGreenPrimary,
                                        contentColor = Color.Black
                                    )
                                ) {
                                    Text("ANALYZE", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                }

                                Surface(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            clipboardManager.setText(AnnotatedString(dnaSeq))
                                            snackbarMsg = "Sequence copied to clipboard"
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = BioDarkSurfaceElevated,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, BioDarkBorderHighlight)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.ContentCopy, "Copy", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { showSaveDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = BioDarkSurfaceElevated,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, BioDarkBorderHighlight)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.BookmarkBorder, "Save", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Preloaded Samples Carousel
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PRELOADED GENOMES",
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = BioSubtleText
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(BioinformaticsEngine.SAMPLE_GENBANK_DATABASE) { sample ->
                            SampleSequenceChip(
                                sample = sample,
                                isSelected = seqTitle == sample.name,
                                onClick = {
                                    viewModel.loadSampleSequence(sample)
                                    snackbarMsg = "Loaded ${sample.name}"
                                }
                            )
                        }
                    }
                }
            }

            // Quick Twin Metric Cards (Length & GC Content)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        color = BioDarkSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, BioDarkBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "LENGTH",
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp,
                                    color = BioSubtleText
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = String.format("%,d", stats.length),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Light,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("bp", style = TextStyle(fontSize = 10.sp, color = BioSubtleText))
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        color = BioDarkSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, BioDarkBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "GC CONTENT",
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp,
                                    color = BioSubtleText
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = String.format("%.1f", stats.gcPct),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Light,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("%", style = TextStyle(fontSize = 10.sp, color = BioSubtleText))
                            }
                        }
                    }
                }
            }

            // Overview Dashboard: Donut & KPI Cards
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = BioDarkSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, BioDarkBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "NUCLEOTIDE COMPOSITION & THERMALS",
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = BioSubtleText
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // Donut Chart
                        DnaCompositionDonutChart(stats = stats)

                        Spacer(modifier = Modifier.height(12.dp))

                        // Nucleotide percentage 4-grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BaseStatPill(
                                label = "Adenine (A)",
                                count = stats.aCount,
                                pct = stats.aPct,
                                color = BaseAdenine,
                                modifier = Modifier.weight(1f)
                            )
                            BaseStatPill(
                                label = "Thymine (T)",
                                count = stats.tCount,
                                pct = stats.tPct,
                                color = BaseThymine,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BaseStatPill(
                                label = "Guanine (G)",
                                count = stats.gCount,
                                pct = stats.gPct,
                                color = BaseGuanine,
                                modifier = Modifier.weight(1f)
                            )
                            BaseStatPill(
                                label = "Cytosine (C)",
                                count = stats.cCount,
                                pct = stats.cPct,
                                color = BaseCytosine,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Metrics Summary Cards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricBox(
                                label = "TOTAL LENGTH",
                                value = "${stats.length} bp",
                                subtext = "${stats.length / 3} Codons",
                                modifier = Modifier.weight(1f)
                            )
                            MetricBox(
                                label = "MELTING TM",
                                value = "${String.format("%.1f", stats.meltingTempTm)} °C",
                                subtext = "Wallace / Marmur",
                                modifier = Modifier.weight(1f)
                            )
                            MetricBox(
                                label = "MOL. WEIGHT",
                                value = "${String.format("%.1f", stats.molecularWeightDa / 1000.0)} kDa",
                                subtext = "ssDNA mass",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 15+ Specialized Bioinformatics Tools Grid Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RESEARCH TOOLS",
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = BioSubtleText
                        )
                    )
                    Text(
                        text = "View All (15)",
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BioNeonGreenPrimary
                        )
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Row 1
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolActionCard(
                            title = "DNA & GC Stats",
                            desc = "A/T/G/C %, Tm, Skew & MW",
                            icon = Icons.Default.Analytics,
                            badge = "1",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("dna_analyzer") }
                        )
                        ToolActionCard(
                            title = "RNA Transcription",
                            desc = "mRNA, Complement & RevComp",
                            icon = Icons.Default.Transform,
                            badge = "2",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("transcription") }
                        )
                    }

                    // Row 2
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolActionCard(
                            title = "6-Frame ORFs",
                            desc = "Open Reading Frames & Peptides",
                            icon = Icons.Default.Translate,
                            badge = "3",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("transcription") }
                        )
                        ToolActionCard(
                            title = "Protein & pI Scale",
                            desc = "Isoelectric point, MW, GRAVY",
                            icon = Icons.Default.Science,
                            badge = "4",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("protein_structure") }
                        )
                    }

                    // Row 3
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolActionCard(
                            title = "Kyte-Doolittle Plot",
                            desc = "Interactive hydropathy curves",
                            icon = Icons.Default.ShowChart,
                            badge = "5",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("protein_structure") }
                        )
                        ToolActionCard(
                            title = "3D Ribbon Visualizer",
                            desc = "Alpha helices, beta sheets & coils",
                            icon = Icons.Default.ViewInAr,
                            badge = "6",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("protein_structure") }
                        )
                    }

                    // Row 4
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolActionCard(
                            title = "Global Aligner",
                            desc = "Needleman-Wunsch pairwise",
                            icon = Icons.Default.CompareArrows,
                            badge = "7",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("alignment") }
                        )
                        ToolActionCard(
                            title = "Local Aligner",
                            desc = "Smith-Waterman high scoring",
                            icon = Icons.Default.LinearScale,
                            badge = "8",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("alignment") }
                        )
                    }

                    // Row 5
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolActionCard(
                            title = "NCBI BLAST Search",
                            desc = "blastn / blastp query database",
                            icon = Icons.Default.Search,
                            badge = "9",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("blast") }
                        )
                        ToolActionCard(
                            title = "Phylogenetic Tree",
                            desc = "UPGMA / NJ Cladogram canvas",
                            icon = Icons.Default.AccountTree,
                            badge = "10",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("phylo_tree") }
                        )
                    }

                    // Row 6
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolActionCard(
                            title = "Restriction Digest",
                            desc = "EcoRI, BamHI & virtual gel",
                            icon = Icons.Default.ContentCut,
                            badge = "11",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("genomics_tools") }
                        )
                        ToolActionCard(
                            title = "PCR Primer Designer",
                            desc = "Fwd/Rev primers & Tm clamp",
                            icon = Icons.Default.FilterAlt,
                            badge = "12",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("genomics_tools") }
                        )
                    }

                    // Row 7
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolActionCard(
                            title = "CpG Island Finder",
                            desc = "Obs/Exp methylation clusters",
                            icon = Icons.Default.Grain,
                            badge = "13",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("genomics_tools") }
                        )
                        ToolActionCard(
                            title = "SNP & Mutation Finder",
                            desc = "Transitions, Missense vs Silent",
                            icon = Icons.Default.BugReport,
                            badge = "14",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("genomics_tools") }
                        )
                    }

                    // Row 8
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolActionCard(
                            title = "Codon Bias & CAI",
                            desc = "Frequency per thousand table",
                            icon = Icons.Default.TableChart,
                            badge = "15",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("genomics_tools") }
                        )
                        ToolActionCard(
                            title = "MSA Consensus",
                            desc = "Multi-sequence alignment",
                            icon = Icons.Default.AlignHorizontalLeft,
                            badge = "16",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToTool("genomics_tools") }
                        )
                    }
                }
            }
        }
    }

    // Save Dialog
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Sequence Record") },
            text = {
                Column {
                    Text("Save \"$seqTitle\" (${dnaSeq.length} bp) to local database for offline recall.")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = saveNotes,
                        onValueChange = { saveNotes = it },
                        label = { Text("Notes / Annotations") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCurrentSequenceToHistory(saveNotes)
                    showSaveDialog = false
                    snackbarMsg = "Saved to local notebook"
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun SampleSequenceChip(
    sample: SampleSequence,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) BioNeonGreenPrimary else BioDarkBorder
        ),
        color = if (isSelected) BioNeonGreenPrimary.copy(alpha = 0.12f) else BioDarkSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Biotech,
                contentDescription = null,
                tint = if (isSelected) BioNeonGreenPrimary else BioSubtleText,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    sample.id,
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) BioNeonGreenPrimary else Color.White
                    )
                )
                Text(
                    sample.organism,
                    style = TextStyle(
                        fontSize = 10.sp,
                        color = BioMutedText
                    )
                )
            }
        }
    }
}

@Composable
fun BaseStatPill(
    label: String,
    count: Int,
    pct: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = BioDarkSurfaceInset,
        border = androidx.compose.foundation.BorderStroke(1.dp, BioDarkBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).background(color, CircleShape))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        label,
                        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
                    )
                }
                Text(
                    "${String.format("%.1f", pct)}%",
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "$count bases",
                style = TextStyle(fontSize = 10.sp, color = BioMutedText)
            )
        }
    }
}

@Composable
fun MetricBox(
    label: String,
    value: String,
    subtext: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = BioDarkSurfaceInset,
        border = androidx.compose.foundation.BorderStroke(1.dp, BioDarkBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                label,
                style = TextStyle(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = BioSubtleText
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                value,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
            Text(
                subtext,
                style = TextStyle(fontSize = 9.sp, color = BioNeonGreenPrimary)
            )
        }
    }
}

@Composable
fun ToolActionCard(
    title: String,
    desc: String,
    icon: ImageVector,
    badge: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = BioDarkSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, BioDarkBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(BioDarkSurfaceElevated, RoundedCornerShape(10.dp))
                        .border(1.dp, BioDarkBorderHighlight, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = BioNeonGreenPrimary, modifier = Modifier.size(18.dp))
                }
                Surface(
                    shape = CircleShape,
                    color = BioDarkSurfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, BioDarkBorderHighlight)
                ) {
                    Text(
                        badge,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = TextStyle(
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = BioNeonGreenPrimary
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                title,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                ),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                desc,
                style = TextStyle(
                    fontSize = 10.sp,
                    color = BioMutedText,
                    lineHeight = 14.sp
                ),
                maxLines = 2
            )
        }
    }
}
