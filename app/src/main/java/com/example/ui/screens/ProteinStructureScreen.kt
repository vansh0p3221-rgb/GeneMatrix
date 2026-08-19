package com.example.ui.screens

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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.HydropathyPlotCanvas
import com.example.ui.components.Protein3DRibbonCanvas
import com.example.ui.theme.*
import com.example.ui.viewmodel.BioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProteinStructureScreen(
    viewModel: BioViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val proteinSeq by viewModel.proteinInput.collectAsState()
    val properties by viewModel.proteinProperties.collectAsState()
    val hydropathyPoints by viewModel.hydropathyPoints.collectAsState()
    val secondaryPred by viewModel.structurePrediction.collectAsState()
    val points3D by viewModel.protein3DPoints.collectAsState()

    val clipboardManager = LocalClipboardManager.current
    var isEditing by remember { mutableStateOf(false) }
    var tempProteinInput by remember { mutableStateOf(proteinSeq) }
    var snackbarMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(proteinSeq) {
        tempProteinInput = proteinSeq
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Protein Structure & Properties") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val rep = "Protein Report\nLength: ${properties.length} aa\nMW: ${properties.molecularWeightKDa} kDa\npI: ${properties.isoelectricPointPi}\nNet Charge: ${properties.netChargeAtPh7}\nGRAVY: ${properties.gravyIndex}"
                        clipboardManager.setText(AnnotatedString(rep))
                        snackbarMsg = "Protein report copied"
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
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
            // Protein sequence input / editor card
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
                                "Target Polypeptide (${properties.length} aa)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { isEditing = !isEditing }, modifier = Modifier.size(32.dp)) {
                                Icon(if (isEditing) Icons.Default.Check else Icons.Default.Edit, "Edit", modifier = Modifier.size(16.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        if (isEditing) {
                            OutlinedTextField(
                                value = tempProteinInput,
                                onValueChange = { tempProteinInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp),
                                placeholder = { Text("Single-letter amino acid sequence (e.g. MALWMRLLP...)") },
                                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Button(onClick = {
                                    viewModel.updateProteinSequence(tempProteinInput)
                                    isEditing = false
                                    snackbarMsg = "Protein sequence updated"
                                }) {
                                    Text("Apply")
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = if (proteinSeq.length > 200) "${proteinSeq.take(200)}... [${proteinSeq.length} aa]" else proteinSeq,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 3D Protein Backbone Ribbon Visualizer
            item {
                Protein3DRibbonCanvas(coords = points3D)
            }

            // Secondary Structure Predicted Composition
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Secondary Structure Propensity (Chou-Fasman / GOR)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricBox(
                                label = "Alpha Helix",
                                value = "${String.format("%.1f", secondaryPred.helixPct)}%",
                                subtext = "Spiral (H)",
                                modifier = Modifier.weight(1f)
                            )
                            MetricBox(
                                label = "Beta Sheet",
                                value = "${String.format("%.1f", secondaryPred.sheetPct)}%",
                                subtext = "Pleated (E)",
                                modifier = Modifier.weight(1f)
                            )
                            MetricBox(
                                label = "Coil / Turn",
                                value = "${String.format("%.1f", secondaryPred.coilPct)}%",
                                subtext = "Loop (C)",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Kyte-Doolittle Hydropathy Profile Plot
            item {
                HydropathyPlotCanvas(points = hydropathyPoints)
            }

            // Physicochemical Parameters
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Physicochemical & Biochemical Constants",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        ParameterRow("Molecular Weight (MW)", "${String.format("%.2f", properties.molecularWeightKDa)} kDa", "Sum of residues - peptide waters")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ParameterRow("Isoelectric Point (pI)", String.format("%.2f", properties.isoelectricPointPi), "Theoretical zero net-charge pH")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ParameterRow("Net Charge at pH 7.0", "${if (properties.netChargeAtPh7 > 0) "+" else ""}${String.format("%.2f", properties.netChargeAtPh7)}", "Physiological net electrical charge")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ParameterRow("GRAVY Index", String.format("%.3f", properties.gravyIndex), if (properties.gravyIndex > 0) "Hydrophobic overall" else "Hydrophilic overall")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ParameterRow("Instability Index (II)", String.format("%.2f", properties.instabilityIndex), if (properties.isStable) "Stable in vitro (<40)" else "Unstable in vitro (>40)")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ParameterRow("Aliphatic Index", String.format("%.2f", properties.aliphaticIndex), "Relative volume of aliphatic side chains")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ParameterRow("Molar Extinction ε280", "${properties.extinctionCoeff} M⁻¹cm⁻¹", "Absorbance at 280nm (Trp, Tyr, Cys)")
                    }
                }
            }

            // Amino Acid Composition Breakdown
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Amino Acid Class Composition",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricBox(
                                label = "Acidic (D, E)",
                                value = "${properties.acidicCount} aa",
                                subtext = "${String.format("%.1f", (properties.acidicCount.toFloat() / properties.length.coerceAtLeast(1)) * 100f)}%",
                                modifier = Modifier.weight(1f)
                            )
                            MetricBox(
                                label = "Basic (K, R, H)",
                                value = "${properties.basicCount} aa",
                                subtext = "${String.format("%.1f", (properties.basicCount.toFloat() / properties.length.coerceAtLeast(1)) * 100f)}%",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricBox(
                                label = "Polar (S,T,N,Q,Y,C)",
                                value = "${properties.polarCount} aa",
                                subtext = "${String.format("%.1f", (properties.polarCount.toFloat() / properties.length.coerceAtLeast(1)) * 100f)}%",
                                modifier = Modifier.weight(1f)
                            )
                            MetricBox(
                                label = "Hydrophobic",
                                value = "${properties.hydrophobicCount} aa",
                                subtext = "${String.format("%.1f", (properties.hydrophobicCount.toFloat() / properties.length.coerceAtLeast(1)) * 100f)}%",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
