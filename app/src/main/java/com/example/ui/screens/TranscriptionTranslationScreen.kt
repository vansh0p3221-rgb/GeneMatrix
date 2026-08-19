package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.OpenReadingFrame
import com.example.ui.theme.*
import com.example.ui.viewmodel.BioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranscriptionTranslationScreen(
    viewModel: BioViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rnaRes by viewModel.transcriptionResult.collectAsState()
    val sixFrames by viewModel.sixFrameTranslation.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Transcription & Strands, 1: 6-Frame Translation, 2: Open Reading Frames (ORFs)
    var selectedFrameIdx by remember { mutableIntStateOf(0) }
    var snackbarMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transcription & 6-Frame ORFs") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = {
            snackbarMsg?.let { msg ->
                Snackbar(modifier = Modifier.padding(16.dp)) { Text(msg) }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = BioTealPrimary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Strand Mapping") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("6-Frame Translation") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("ORFs (${sixFrames.totalOrfsCount})") }
                )
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            SequenceStrandCard(
                                title = "1. Original Coding DNA (5' → 3')",
                                sequence = rnaRes.dna5to3,
                                badge = "Sense Strand",
                                badgeColor = BaseAdenine,
                                onCopy = {
                                    clipboardManager.setText(AnnotatedString(rnaRes.dna5to3))
                                    snackbarMsg = "Copied 5'->3' DNA"
                                }
                            )
                        }
                        item {
                            SequenceStrandCard(
                                title = "2. Transcribed mRNA (5' → 3')",
                                sequence = rnaRes.rna5to3,
                                badge = "mRNA (Uracil)",
                                badgeColor = BaseUracil,
                                onCopy = {
                                    clipboardManager.setText(AnnotatedString(rnaRes.rna5to3))
                                    snackbarMsg = "Copied 5'->3' mRNA"
                                }
                            )
                        }
                        item {
                            SequenceStrandCard(
                                title = "3. Reverse Complement DNA (5' → 3')",
                                sequence = rnaRes.reverseComplementDna,
                                badge = "Antisense / Primer",
                                badgeColor = BaseGuanine,
                                onCopy = {
                                    clipboardManager.setText(AnnotatedString(rnaRes.reverseComplementDna))
                                    snackbarMsg = "Copied Reverse Complement DNA"
                                }
                            )
                        }
                        item {
                            SequenceStrandCard(
                                title = "4. Complementary DNA (3' → 5')",
                                sequence = rnaRes.complementDna,
                                badge = "Template Strand",
                                badgeColor = BaseCytosine,
                                onCopy = {
                                    clipboardManager.setText(AnnotatedString(rnaRes.complementDna))
                                    snackbarMsg = "Copied Complementary DNA"
                                }
                            )
                        }
                    }
                }
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Text(
                            "Select Translation Frame",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // 6 Frame selection buttons (+1, +2, +3, -1, -2, -3)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            sixFrames.frames.forEachIndexed { idx, fr ->
                                val isSel = selectedFrameIdx == idx
                                FilterChip(
                                    selected = isSel,
                                    onClick = { selectedFrameIdx = idx },
                                    label = {
                                        Text(
                                            "Frame ${if (fr.frame > 0) "+${fr.frame}" else "${fr.frame}"}",
                                            fontSize = 11.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val activeFrame = sixFrames.frames.getOrNull(selectedFrameIdx)
                        if (activeFrame != null) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                "Frame ${if (activeFrame.frame > 0) "+${activeFrame.frame}" else "${activeFrame.frame}"} (${activeFrame.strand} Strand)",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = BioTealPrimary
                                            )
                                            Text(
                                                "${activeFrame.fullTranslation.length} Amino Acids | ${activeFrame.orfs.size} ORF(s)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(activeFrame.fullTranslation))
                                                snackbarMsg = "Copied Frame translation"
                                            }
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .background(
                                                MaterialTheme.colorScheme.surfaceVariant,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(12.dp)
                                    ) {
                                        LazyColumn {
                                            item {
                                                Text(
                                                    text = activeFrame.fullTranslation,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 13.sp,
                                                    lineHeight = 20.sp,
                                                    letterSpacing = 1.2.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // Open Reading Frames (ORFs) Table
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text(
                                "Detected Open Reading Frames (ORFs: ATG → Stop)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Sorted by peptide length in 6 reading frames",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val allOrfs = sixFrames.frames.flatMap { it.orfs }.sortedByDescending { it.aminoAcidLength }
                        if (allOrfs.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "No valid ORFs (≥10 aa) detected in this sequence.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(allOrfs) { orf ->
                                OrfCard(
                                    orf = orf,
                                    onCopy = {
                                        clipboardManager.setText(AnnotatedString(orf.peptideSequence))
                                        snackbarMsg = "Copied peptide sequence (${orf.aminoAcidLength} aa)"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SequenceStrandCard(
    title: String,
    sequence: String,
    badge: String,
    badgeColor: Color,
    onCopy: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = badgeColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            badge,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                }
                IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.ContentCopy, "Copy", modifier = Modifier.size(16.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = sequence,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun OrfCard(
    orf: OpenReadingFrame,
    onCopy: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = BioTealPrimary.copy(alpha = 0.2f)
                    ) {
                        Text(
                            "Frame ${if (orf.frame > 0) "+${orf.frame}" else "${orf.frame}"}",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BioTealPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Coords: ${orf.startPos}..${orf.endPos} (${orf.nucleotideLength} nt)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onCopy, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.ContentCopy, "Copy", modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Peptide: ${orf.aminoAcidLength} aa | Start: ${orf.startCodon} | Stop: ${orf.stopCodon}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                    .padding(8.dp)
            ) {
                Text(
                    text = orf.peptideSequence,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
