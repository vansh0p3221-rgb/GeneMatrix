package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DnaStats
import com.example.ui.components.DnaCompositionDonutChart
import com.example.ui.theme.*
import com.example.ui.viewmodel.BioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DnaAnalyzerScreen(
    viewModel: BioViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stats by viewModel.dnaStats.collectAsState()
    val dnaSeq by viewModel.dnaInput.collectAsState()
    val seqTitle by viewModel.sequenceTitle.collectAsState()
    val clipboardManager = LocalClipboardManager.current
    var snackbarMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("DNA Composition & Thermals") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val report = "BioGenomix DNA Report\nTitle: $seqTitle\nLength: ${stats.length} bp\nGC: ${stats.gcPct}%\nAT: ${stats.atPct}%\nTm: ${stats.meltingTempTm}°C\nMW: ${stats.molecularWeightDa} Da"
                        clipboardManager.setText(AnnotatedString(report))
                        snackbarMsg = "Full analysis report copied"
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share Report")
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
        ) {
            // Sequence info card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(seqTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${stats.length} Base Pairs | ${stats.length / 3} Codons", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Donut Chart
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Base Distribution Overview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        DnaCompositionDonutChart(stats = stats)
                    }
                }
            }

            // Detailed Base Breakdown Bars
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Nucleotide Frequency Breakdown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))

                        BaseProgressBar("Adenine (A)", stats.aCount, stats.aPct, BaseAdenine)
                        Spacer(modifier = Modifier.height(8.dp))
                        BaseProgressBar("Thymine (T)", stats.tCount, stats.tPct, BaseThymine)
                        Spacer(modifier = Modifier.height(8.dp))
                        BaseProgressBar("Guanine (G)", stats.gCount, stats.gPct, BaseGuanine)
                        Spacer(modifier = Modifier.height(8.dp))
                        BaseProgressBar("Cytosine (C)", stats.cCount, stats.cPct, BaseCytosine)
                        if (stats.nCount > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            BaseProgressBar("Ambiguous / N", stats.nCount, (stats.nCount.toFloat() / stats.length) * 100f, Color.Gray)
                        }
                    }
                }
            }

            // Biochemical & Thermodynamic Parameters
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Physical & Thermodynamic Constants", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))

                        ParameterRow("Melting Temperature (Tm)", "${String.format("%.2f", stats.meltingTempTm)} °C", "Nearest-Neighbor / Marmur-Doty")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ParameterRow("Single-Stranded MW", "${String.format("%.2f", stats.molecularWeightDa)} Da", "Sum of dNMP minus terminal water")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ParameterRow("Double-Stranded MW", "${String.format("%.2f", stats.doubleStrandedMwDa)} Da", "dsDNA mass estimate")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ParameterRow("Molar Extinction ε260", "${stats.extinctionCoeff} L/(mol·cm)", "Optical density at 260 nm")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ParameterRow("GC Skew (G-C)/(G+C)", String.format("%.4f", stats.gcSkew), "Leading vs lagging strand bias")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ParameterRow("AT Skew (A-T)/(A+T)", String.format("%.4f", stats.atSkew), "Purine / pyrimidine strand skew")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ParameterRow("Purine (A+G) Ratio", "${String.format("%.1f", stats.purinePct)}%", "Total purine content")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ParameterRow("Pyrimidine (C+T) Ratio", "${String.format("%.1f", stats.pyrimidinePct)}%", "Total pyrimidine content")
                    }
                }
            }
        }
    }
}

@Composable
fun BaseProgressBar(
    name: String,
    count: Int,
    pct: Float,
    color: Color
) {
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(pct) {
        animProgress.snapTo(0f)
        animProgress.animateTo(pct / 100f, tween(600))
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            Text("$count (${String.format("%.1f", pct)}%)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = color)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { animProgress.value },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = color,
            trackColor = color.copy(alpha = 0.2f),
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
}

@Composable
fun ParameterRow(
    label: String,
    value: String,
    annotation: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(annotation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = BioTealPrimary)
    }
}
