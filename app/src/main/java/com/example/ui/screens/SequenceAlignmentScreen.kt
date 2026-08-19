package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AlignmentMode
import com.example.ui.theme.*
import com.example.ui.viewmodel.BioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SequenceAlignmentScreen(
    viewModel: BioViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val alignRes by viewModel.alignmentResult.collectAsState()
    val seq1 by viewModel.alignSeq1.collectAsState()
    val seq2 by viewModel.alignSeq2.collectAsState()
    val mode by viewModel.alignMode.collectAsState()

    var input1 by remember { mutableStateOf(seq1) }
    var input2 by remember { mutableStateOf(seq2) }
    val clipboardManager = LocalClipboardManager.current
    var snackbarMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pairwise Sequence Alignment") },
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
            // Algorithm Mode Switcher
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Alignment Algorithm",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = mode == AlignmentMode.GLOBAL_NEEDLEMAN_WUNSCH,
                                onClick = { viewModel.alignMode.value = AlignmentMode.GLOBAL_NEEDLEMAN_WUNSCH },
                                label = { Text("Global (Needleman-Wunsch)") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = mode == AlignmentMode.LOCAL_SMITH_WATERMAN,
                                onClick = { viewModel.alignMode.value = AlignmentMode.LOCAL_SMITH_WATERMAN },
                                label = { Text("Local (Smith-Waterman)") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Input Sequences Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Sequence 1 (Query)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = BioTealPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = input1,
                            onValueChange = {
                                input1 = it.uppercase()
                                viewModel.alignSeq1.value = input1
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp),
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                            placeholder = { Text("Enter Sequence 1...") }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            "Sequence 2 (Subject)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = BioCyanAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = input2,
                            onValueChange = {
                                input2 = it.uppercase()
                                viewModel.alignSeq2.value = input2
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp),
                            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                            placeholder = { Text("Enter Sequence 2...") }
                        )
                    }
                }
            }

            // Metrics Summary
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Alignment Statistics",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricBox(
                                label = "Identity %",
                                value = "${String.format("%.1f", alignRes.identityPct)}%",
                                subtext = "${alignRes.identityCount} Identical",
                                modifier = Modifier.weight(1f)
                            )
                            MetricBox(
                                label = "Score",
                                value = "${alignRes.score}",
                                subtext = "Matrix score",
                                modifier = Modifier.weight(1f)
                            )
                            MetricBox(
                                label = "Gaps",
                                value = "${alignRes.gapCount}",
                                subtext = "${alignRes.totalLength - alignRes.identityCount - alignRes.gapCount} Mismatches",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Formatted Alignment Visual Display
            item {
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
                            Text(
                                "Alignment View (${alignRes.alignedQuery.length} columns)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    val formatted = "Query:   ${alignRes.alignedQuery}\nMatch:   ${alignRes.matchLine}\nSubject: ${alignRes.alignedSubject}\nScore: ${alignRes.score} | Identity: ${alignRes.identityPct}%"
                                    clipboardManager.setText(AnnotatedString(formatted))
                                    snackbarMsg = "Alignment copied"
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, "Copy", modifier = Modifier.size(16.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Column {
                                Row {
                                    Text("Query:   ", fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BioTealPrimary)
                                    Text(alignRes.alignedQuery, fontFamily = FontFamily.Monospace, fontSize = 12.sp, letterSpacing = 2.sp)
                                }
                                Row {
                                    Text("Match:   ", fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Transparent)
                                    Text(alignRes.matchLine, fontFamily = FontFamily.Monospace, fontSize = 12.sp, letterSpacing = 2.sp, color = BioTealPrimary)
                                }
                                Row {
                                    Text("Subject: ", fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BioCyanAccent)
                                    Text(alignRes.alignedSubject, fontFamily = FontFamily.Monospace, fontSize = 12.sp, letterSpacing = 2.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
