package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BlastHit
import com.example.ui.theme.*
import com.example.ui.viewmodel.BioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlastSearchScreen(
    viewModel: BioViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val query by viewModel.blastQuery.collectAsState()
    val isLoading by viewModel.blastLoading.collectAsState()
    val blastResult by viewModel.blastResult.collectAsState()

    var inputQuery by remember { mutableStateOf(query) }
    var selectedProgram by remember { mutableStateOf("blastn") }
    val clipboardManager = LocalClipboardManager.current
    var snackbarMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(query) {
        inputQuery = query
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("NCBI BLAST Search") },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
        ) {
            // Program selection and Query input
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "BLAST Program & Database",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedProgram == "blastn",
                                onClick = { selectedProgram = "blastn" },
                                label = { Text("blastn (Nucleotide)") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = selectedProgram == "blastp",
                                onClick = { selectedProgram = "blastp" },
                                label = { Text("blastp (Protein)") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            "Query Sequence (FASTA or raw)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = BioTealPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = inputQuery,
                            onValueChange = {
                                inputQuery = it
                                viewModel.setBlastQuery(it)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .testTag("blast_query_input"),
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                            placeholder = { Text("Enter query sequence to search NCBI database...") }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                viewModel.setBlastQuery(inputQuery)
                                viewModel.runBlast(selectedProgram)
                            },
                            enabled = !isLoading && inputQuery.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("run_blast_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Searching GenBank Database...")
                            } else {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Run $selectedProgram Search")
                            }
                        }
                    }
                }
            }

            // Results Section
            if (blastResult != null) {
                val res = blastResult!!
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                "Database Search Summary",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Database: ${res.database} | Hits Found: ${res.hits.size}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                if (res.hits.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No significant similarity found in database.")
                        }
                    }
                } else {
                    items(res.hits) { hit ->
                        BlastHitCard(
                            hit = hit,
                            onCopyHit = {
                                val text = "Hit: ${hit.title} (${hit.accession})\nE-value: ${hit.evalue} | Bit Score: ${hit.bitScore} | Identity: ${hit.identityPct}%"
                                clipboardManager.setText(AnnotatedString(text))
                                snackbarMsg = "Copied hit info"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BlastHitCard(
    hit: BlastHit,
    onCopyHit: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        hit.accession,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = BioTealPrimary
                    )
                    Text(
                        hit.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        hit.organism,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onCopyHit, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.ContentCopy, "Copy", modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Scores Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MetricBox(
                    label = "Max Score",
                    value = "${hit.bitScore}",
                    subtext = "bits",
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = "E-Value",
                    value = "${hit.evalue}",
                    subtext = "Expect",
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = "Identity",
                    value = "${String.format("%.1f", hit.identityPct)}%",
                    subtext = "${hit.queryCoveragePct}% Cover",
                    modifier = Modifier.weight(1f)
                )
            }

            // Expanded HSP Alignment block
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Text(
                        "High-Scoring Segment Pair (HSP Alignment)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = BioCyanAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(8.dp)
                    ) {
                        Column {
                            Row {
                                Text("Query  1  ", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = BioTealPrimary)
                                Text(hit.queryAligned, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                            }
                            Row {
                                Text("          ", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                                Text(hit.matchLine, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = BioTealPrimary)
                            }
                            Row {
                                Text("Sbjct  1  ", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = BioCyanAccent)
                                Text(hit.subjectAligned, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
