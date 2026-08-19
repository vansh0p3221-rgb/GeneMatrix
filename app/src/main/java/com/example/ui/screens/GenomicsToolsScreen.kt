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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.service.BioinformaticsEngine
import com.example.ui.components.AgaroseGelCanvas
import com.example.ui.theme.*
import com.example.ui.viewmodel.BioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenomicsToolsScreen(
    viewModel: BioViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedToolTab by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("Restriction & Gel", "PCR Primers", "CpG Islands", "SNP / Mutation", "Codon Bias", "MSA Consensus")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Genomics & Molecular Biology Tools") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedToolTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = BioTealPrimary,
                edgePadding = 16.dp
            ) {
                tabTitles.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedToolTab == idx,
                        onClick = { selectedToolTab = idx },
                        text = { Text(title) }
                    )
                }
            }

            when (selectedToolTab) {
                0 -> RestrictionGelTab(viewModel)
                1 -> PcrPrimerTab(viewModel)
                2 -> CpGIslandTab(viewModel)
                3 -> MutationAnalyzerTab(viewModel)
                4 -> CodonBiasTab(viewModel)
                5 -> MsaConsensusTab(viewModel)
            }
        }
    }
}

// 1. Restriction Enzyme & Virtual Agarose Gel
@Composable
fun RestrictionGelTab(viewModel: BioViewModel) {
    val digestResult by viewModel.restrictionDigest.collectAsState()
    val selectedEnzyme by viewModel.selectedEnzyme.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Select Restriction Endonuclease", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BioinformaticsEngine.RESTRICTION_ENZYMES.forEach { enz ->
                            FilterChip(
                                selected = selectedEnzyme.name == enz.name,
                                onClick = { viewModel.selectEnzyme(enz) },
                                label = { Text("${enz.name} (${enz.recognitionSite})") }
                            )
                        }
                    }
                }
            }
        }

        item {
            AgaroseGelCanvas(digestResult = digestResult)
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Cleavage Sites & Fragment Map", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (digestResult.cuts.isEmpty()) {
                        Text("No cleavage sites found for ${selectedEnzyme.name} in this sequence.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        digestResult.cuts.forEachIndexed { i, pos ->
                            Text("Cut #${i + 1} at position $pos bp", style = MaterialTheme.typography.bodySmall, color = BioTealPrimary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Resulting Fragments: ${digestResult.fragmentSizes.joinToString(", ") { "${it} bp" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// 2. PCR Primer Designer
@Composable
fun PcrPrimerTab(viewModel: BioViewModel) {
    val primers by viewModel.pcrPrimers.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Optimal PCR Primer Pairs (Forward & Reverse)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("Automated Tm balancing (55-62°C), GC clamps, and amplicon sizing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (primers.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("Sequence too short for PCR primer design (requires ≥100 bp).")
                }
            }
        } else {
            items(primers) { pair ->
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
                            Text("Primer Pair (Score: ${pair.qualityScore})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = BioTealPrimary)
                            Surface(shape = RoundedCornerShape(4.dp), color = BioCyanAccent.copy(alpha = 0.2f)) {
                                Text("Amplicon: ${pair.productSizeBp} bp", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = BioCyanAccent)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        // Forward
                        Text("Forward Primer (5' → 3'):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(pair.forwardPrimer.sequence, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = BaseAdenine)
                        Text("Tm: ${String.format("%.1f", pair.forwardPrimer.tm)}°C | GC: ${String.format("%.1f", pair.forwardPrimer.gcPct)}% | Len: ${pair.forwardPrimer.length}nt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Spacer(modifier = Modifier.height(8.dp))

                        // Reverse
                        Text("Reverse Primer (5' → 3'):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(pair.reversePrimer.sequence, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = BaseGuanine)
                        Text("Tm: ${String.format("%.1f", pair.reversePrimer.tm)}°C | GC: ${String.format("%.1f", pair.reversePrimer.gcPct)}% | Len: ${pair.reversePrimer.length}nt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// 3. CpG Island Finder
@Composable
fun CpGIslandTab(viewModel: BioViewModel) {
    val islands by viewModel.cpgIslands.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("CpG Island Promoter & Methylation Analysis", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("Criteria: Length ≥ 100 bp, GC Content ≥ 50%, Obs/Exp Ratio > 0.6", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (islands.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No canonical CpG islands detected matching Gardinier-Frommer criteria.")
                    }
                }
            }
        } else {
            items(islands) { island ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("CpG Island (${island.length} bp)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = BioTealPrimary)
                            Text("Coords: ${island.startPos}..${island.endPos}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricBox(label = "GC Ratio", value = "${String.format("%.1f", island.gcPct)}%", subtext = "High GC", modifier = Modifier.weight(1f))
                            MetricBox(label = "Obs/Exp Ratio", value = String.format("%.2f", island.obsExpRatio), subtext = "Threshold >0.6", modifier = Modifier.weight(1f))
                            MetricBox(label = "Span Length", value = "${island.length} bp", subtext = "Dense CpG", modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

// 4. SNP & Mutation Analyzer
@Composable
fun MutationAnalyzerTab(viewModel: BioViewModel) {
    val refSeq by viewModel.refMutationSeq.collectAsState()
    val altSeq by viewModel.altMutationSeq.collectAsState()
    val mutations by viewModel.mutationResults.collectAsState()

    var inputRef by remember { mutableStateOf(refSeq) }
    var inputAlt by remember { mutableStateOf(altSeq) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Variant & SNP Analysis", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Wild-Type / Reference DNA:", style = MaterialTheme.typography.labelSmall, color = BioTealPrimary)
                    OutlinedTextField(
                        value = inputRef,
                        onValueChange = {
                            inputRef = it.uppercase()
                            viewModel.refMutationSeq.value = inputRef
                        },
                        modifier = Modifier.fillMaxWidth().height(70.dp),
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Mutant / Alternate DNA:", style = MaterialTheme.typography.labelSmall, color = BioCyanAccent)
                    OutlinedTextField(
                        value = inputAlt,
                        onValueChange = {
                            inputAlt = it.uppercase()
                            viewModel.altMutationSeq.value = inputAlt
                        },
                        modifier = Modifier.fillMaxWidth().height(70.dp),
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    )
                }
            }
        }

        item {
            Text("Identified Point Mutations (${mutations.size} Variant(s))", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }

        if (mutations.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("Sequences are identical (0 point mutations).")
                    }
                }
            }
        } else {
            items(mutations) { mut ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Position ${mut.position} bp: ${mut.refBase} → ${mut.altBase}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = BioTealPrimary)
                            Surface(shape = RoundedCornerShape(4.dp), color = BioTealPrimary.copy(alpha = 0.2f)) {
                                Text(mut.mutationType, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(mut.effect, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Codon ${mut.codonNumber}: ${mut.refCodon}(${mut.refAminoAcid}) → ${mut.altCodon}(${mut.altAminoAcid})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

// 5. Codon Bias & Usage
@Composable
fun CodonBiasTab(viewModel: BioViewModel) {
    val codons by viewModel.codonUsageList.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Codon Usage & Frequency Table", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("Codon distribution in current active coding DNA sequence", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        items(codons) { codon ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(codon.codon, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BioTealPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("(${codon.aminoAcid})", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                    Text("${codon.count} occurrences", style = MaterialTheme.typography.bodySmall)
                    Text("${String.format("%.1f", codon.frequencyPerThousand)} / 1000", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BioCyanAccent)
                }
            }
        }
    }
}

// 6. Multiple Sequence Alignment (MSA)
@Composable
fun MsaConsensusTab(viewModel: BioViewModel) {
    val msa by viewModel.msaResult.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Multiple Sequence Alignment (MSA)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("Progressive consensus alignment across taxa", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Consensus & Conservation Sequence", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = BioTealPrimary)
                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        Column {
                            msa.alignedSequences.forEach { (taxon, seq) ->
                                Row {
                                    Text("${taxon.take(15).padEnd(16)} ", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BioTealPrimary)
                                    Text(seq, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row {
                                Text("Consensus        ", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BioCyanAccent)
                                Text(msa.consensusSequence, fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BioCyanAccent)
                            }
                        }
                    }
                }
            }
        }
    }
}
