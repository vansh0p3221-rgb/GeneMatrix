package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.*

/**
 * 1. Base Composition Donut & Bar Chart
 */
@Composable
fun DnaCompositionDonutChart(
    stats: DnaStats,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(stats) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(700))
    }

    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = min(size.width, size.height) * 0.38f
            val strokeWidth = 32f

            if (stats.length == 0) {
                drawCircle(
                    color = Color.Gray.copy(alpha = 0.2f),
                    radius = radius,
                    center = center,
                    style = Stroke(strokeWidth)
                )
                return@Canvas
            }

            var startAngle = -90f
            val bases = listOf(
                Pair(BaseAdenine, stats.aPct),
                Pair(BaseThymine, stats.tPct),
                Pair(BaseGuanine, stats.gPct),
                Pair(BaseCytosine, stats.cPct)
            )

            for ((color, pct) in bases) {
                val sweep = (pct / 100f) * 360f * progress.value
                if (sweep > 0f) {
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2, radius * 2),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    startAngle += sweep
                }
            }

            // Center Text: GC Content
            val gcText = "${String.format("%.1f", stats.gcPct)}%"
            val labelText = "GC Ratio"

            val measuredGc = textMeasurer.measure(
                text = AnnotatedString(gcText),
                style = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = BioNeonGreenPrimary
                )
            )
            val measuredLabel = textMeasurer.measure(
                text = AnnotatedString(labelText),
                style = TextStyle(
                    fontSize = 11.sp,
                    color = BioMutedText
                )
            )

            drawText(
                textLayoutResult = measuredGc,
                topLeft = Offset(center.x - measuredGc.size.width / 2f, center.y - measuredGc.size.height / 2f - 10f)
            )
            drawText(
                textLayoutResult = measuredLabel,
                topLeft = Offset(center.x - measuredLabel.size.width / 2f, center.y + 12f)
            )
        }
    }
}

/**
 * 2. Kyte-Doolittle Hydrophobicity Profile Canvas Plot
 */
@Composable
fun HydropathyPlotCanvas(
    points: List<HydropathyPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    val textMeasurer = rememberTextMeasurer()

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Kyte-Doolittle Hydropathy Profile",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Window: 9 aa",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val padLeft = 40f
                            val padRight = 20f
                            val plotWidth = size.width - padLeft - padRight
                            val fraction = (offset.x - padLeft) / plotWidth
                            val index = (fraction * points.size).toInt().coerceIn(0, points.size - 1)
                            selectedIndex = index
                        }
                    }
                    .pointerInput(points) {
                        detectDragGestures { change, _ ->
                            val padLeft = 40f
                            val padRight = 20f
                            val plotWidth = size.width - padLeft - padRight
                            val fraction = (change.position.x - padLeft) / plotWidth
                            val index = (fraction * points.size).toInt().coerceIn(0, points.size - 1)
                            selectedIndex = index
                        }
                    }
            ) {
                val padLeft = 40f
                val padRight = 20f
                val padTop = 20f
                val padBottom = 30f

                val plotWidth = size.width - padLeft - padRight
                val plotHeight = size.height - padTop - padBottom

                // Kyte-Doolittle scale bounds [-4.5 to +4.5]
                val minVal = -4.5f
                val maxVal = 4.5f
                val range = maxVal - minVal

                val zeroY = padTop + plotHeight * (maxVal / range)

                // Draw background grid lines
                drawLine(
                    color = Color.Gray.copy(alpha = 0.3f),
                    start = Offset(padLeft, padTop),
                    end = Offset(size.width - padRight, padTop),
                    strokeWidth = 1f
                )
                drawLine(
                    color = Color.Gray.copy(alpha = 0.5f),
                    start = Offset(padLeft, zeroY),
                    end = Offset(size.width - padRight, zeroY),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                )
                drawLine(
                    color = Color.Gray.copy(alpha = 0.3f),
                    start = Offset(padLeft, padTop + plotHeight),
                    end = Offset(size.width - padRight, padTop + plotHeight),
                    strokeWidth = 1f
                )

                // Draw Axis Labels
                val lblPlus = textMeasurer.measure("+4.5", TextStyle(fontSize = 9.sp, color = HydrophobicColor))
                val lblZero = textMeasurer.measure("0.0", TextStyle(fontSize = 9.sp, color = Color.Gray))
                val lblMinus = textMeasurer.measure("-4.5", TextStyle(fontSize = 9.sp, color = HydrophilicColor))

                drawText(lblPlus, topLeft = Offset(4f, padTop - 6f))
                drawText(lblZero, topLeft = Offset(4f, zeroY - 6f))
                drawText(lblMinus, topLeft = Offset(4f, padTop + plotHeight - 6f))

                // Build curve path
                val curvePath = Path()
                val fillPath = Path()

                points.forEachIndexed { i, pt ->
                    val x = padLeft + (i.toFloat() / (points.size - 1).coerceAtLeast(1)) * plotWidth
                    val normalized = (maxVal - pt.hydropathyScore) / range
                    val y = padTop + normalized * plotHeight

                    if (i == 0) {
                        curvePath.moveTo(x, y)
                        fillPath.moveTo(x, zeroY)
                        fillPath.lineTo(x, y)
                    } else {
                        curvePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }

                fillPath.lineTo(padLeft + plotWidth, zeroY)
                fillPath.close()

                // Draw gradient shaded area
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            HydrophobicColor.copy(alpha = 0.35f),
                            Color.Transparent,
                            HydrophilicColor.copy(alpha = 0.35f)
                        ),
                        startY = padTop,
                        endY = padTop + plotHeight
                    )
                )

                // Draw main profile line
                drawPath(
                    path = curvePath,
                    color = BioTealPrimary,
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Draw Selected Tooltip
                selectedIndex?.let { idx ->
                    val selPt = points.getOrNull(idx) ?: return@let
                    val selX = padLeft + (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * plotWidth
                    val normY = (maxVal - selPt.hydropathyScore) / range
                    val selY = padTop + normY * plotHeight

                    // Vertical indicator line
                    drawLine(
                        color = Color.White,
                        start = Offset(selX, padTop),
                        end = Offset(selX, padTop + plotHeight),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    )

                    // Target Dot
                    drawCircle(
                        color = if (selPt.isHydrophobic) HydrophobicColor else HydrophilicColor,
                        radius = 6f,
                        center = Offset(selX, selY)
                    )
                    drawCircle(color = Color.White, radius = 3f, center = Offset(selX, selY))

                    // Tooltip text box
                    val tooltipStr = "Pos ${selPt.index} (${selPt.residue}): ${String.format("%.2f", selPt.hydropathyScore)}"
                    val measuredTooltip = textMeasurer.measure(
                        tooltipStr,
                        TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    )
                    val boxX = (selX - measuredTooltip.size.width / 2f).coerceIn(padLeft, size.width - padRight - measuredTooltip.size.width)
                    val boxY = (selY - 32f).coerceAtLeast(padTop)

                    drawRoundRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(boxX - 6f, boxY - 4f),
                        size = Size(measuredTooltip.size.width + 12f, measuredTooltip.size.height + 8f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                    )
                    drawText(measuredTooltip, topLeft = Offset(boxX, boxY))
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).background(HydrophobicColor, RoundedCornerShape(2.dp)))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hydrophobic (> 0)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).background(HydrophilicColor, RoundedCornerShape(2.dp)))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hydrophilic (< 0)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

/**
 * 3. Interactive 3D Protein Ribbon & Conformation Visualizer
 */
@Composable
fun Protein3DRibbonCanvas(
    coords: List<Residue3DPoint>,
    modifier: Modifier = Modifier
) {
    if (coords.isEmpty()) return

    var rotX by remember { mutableStateOf(25f) }
    var rotY by remember { mutableStateOf(45f) }
    var zoomScale by remember { mutableStateOf(1.0f) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "3D Protein Backbone Ribbon",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Drag to 3D rotate",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .background(Color(0xFF0A0A0A), RoundedCornerShape(12.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            rotY += dragAmount.x * 0.7f
                            rotX -= dragAmount.y * 0.7f
                        }
                    }
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f

                val radX = Math.toRadians(rotX.toDouble())
                val radY = Math.toRadians(rotY.toDouble())

                val cosX = cos(radX).toFloat()
                val sinX = sin(radX).toFloat()
                val cosY = cos(radY).toFloat()
                val sinY = sin(radY).toFloat()

                // Calculate projected points
                val projected = coords.map { pt ->
                    // Rotate Y
                    val x1 = pt.x * cosY + pt.z * sinY
                    val z1 = -pt.x * sinY + pt.z * cosY
                    // Rotate X
                    val y2 = pt.y * cosX - z1 * sinX
                    val z2 = pt.y * sinX + z1 * cosX

                    // Perspective divide
                    val perspective = 400f
                    val scale = (perspective / (perspective + z2 + 200f)) * zoomScale * 1.8f

                    val screenX = cx + x1 * scale
                    val screenY = cy + y2 * scale

                    Triple(Offset(screenX, screenY), pt, z2)
                }

                // Draw secondary structure ribbon backbone connecting C-alpha atoms
                for (i in 0 until projected.size - 1) {
                    val p1 = projected[i]
                    val p2 = projected[i + 1]

                    val segColor = Color(p1.second.colorInt)
                    val width = when (p1.second.type) {
                        StructureType.HELIX -> 7f * zoomScale
                        StructureType.SHEET -> 9f * zoomScale
                        StructureType.COIL -> 3.5f * zoomScale
                    }

                    drawLine(
                        color = segColor,
                        start = p1.first,
                        end = p2.first,
                        strokeWidth = width,
                        cap = StrokeCap.Round
                    )

                    // Draw atomic C-alpha sphere node
                    drawCircle(
                        color = Color.White,
                        radius = 2.5f * zoomScale,
                        center = p1.first
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Structure Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(10.dp).background(HelixColor, RoundedCornerShape(2.dp)))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Alpha Helix (H)", style = MaterialTheme.typography.labelSmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(10.dp).background(SheetColor, RoundedCornerShape(2.dp)))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Beta Sheet (E)", style = MaterialTheme.typography.labelSmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(10.dp).background(BioTealPrimary, RoundedCornerShape(2.dp)))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Coil / Loop (C)", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/**
 * 4. Interactive Phylogenetic Tree Cladogram Canvas
 */
@Composable
fun PhylogeneticTreeCanvas(
    tree: PhyloTree,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Phylogenetic Tree (${tree.algorithm})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "${tree.leafCount} Taxa",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(Color(0xFF0A0A0A), RoundedCornerShape(12.dp))
            ) {
                val padLeft = 30f
                val padRight = 130f
                val padTop = 24f
                val padBottom = 24f

                val treeWidth = size.width - padLeft - padRight
                val treeHeight = size.height - padTop - padBottom

                // Assign positions
                var currentLeafY = padTop
                val leafStep = if (tree.leafCount > 1) treeHeight / (tree.leafCount - 1) else treeHeight / 2

                fun layoutTree(node: PhyloNode, curX: Float): Float {
                    if (node.isLeaf) {
                        node.x = curX
                        node.y = currentLeafY
                        currentLeafY += leafStep
                        return node.y
                    }

                    val branchStep = treeWidth / 3.5f
                    val childYs = node.children.map { child ->
                        layoutTree(child, curX + branchStep)
                    }
                    node.x = curX
                    node.y = childYs.average().toFloat()
                    return node.y
                }

                layoutTree(tree.root, padLeft)

                // Draw tree branches
                fun drawNode(node: PhyloNode) {
                    if (node.isLeaf) {
                        // Leaf node circle
                        drawCircle(
                            color = BioCyanAccent,
                            radius = 5f,
                            center = Offset(node.x, node.y)
                        )
                        // Leaf Taxon Label
                        val nameStr = node.name.take(18)
                        val textRes = textMeasurer.measure(
                            nameStr,
                            TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        )
                        drawText(textRes, topLeft = Offset(node.x + 10f, node.y - 7f))
                        return
                    }

                    // Internal node dot
                    drawCircle(
                        color = BioTealPrimary,
                        radius = 4f,
                        center = Offset(node.x, node.y)
                    )

                    // Draw cladogram square brackets
                    for (child in node.children) {
                        // Horizontal from internal node to child X
                        // Vertical bar along child Y
                        drawLine(
                            color = BioTealPrimary,
                            start = Offset(node.x, node.y),
                            end = Offset(node.x, child.y),
                            strokeWidth = 2.5f
                        )
                        drawLine(
                            color = BioTealPrimary,
                            start = Offset(node.x, child.y),
                            end = Offset(child.x, child.y),
                            strokeWidth = 2.5f
                        )
                        drawNode(child)
                    }
                }

                drawNode(tree.root)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Newick Format: ${tree.newickString.take(60)}...",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 5. Agarose Gel Electrophoresis Simulator Canvas
 */
@Composable
fun AgaroseGelCanvas(
    digestResult: RestrictionDigestResult,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Virtual Agarose Gel (1.2% EtBr)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Enzyme: ${digestResult.enzyme.name}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(Color(0xFF0A0A0A), RoundedCornerShape(12.dp))
            ) {
                val padTop = 25f
                val padBottom = 20f
                val laneWidth = 70f
                val gelHeight = size.height - padTop - padBottom

                // Gel wells at top
                drawRect(
                    color = Color(0xFF1A1A1A),
                    topLeft = Offset(40f, 10f),
                    size = Size(laneWidth, 10f)
                )
                drawRect(
                    color = Color(0xFF1A1A1A),
                    topLeft = Offset(140f, 10f),
                    size = Size(laneWidth, 10f)
                )

                // Lane 1: 1kb DNA Ladder
                val ladderBands = listOf(10000, 6000, 4000, 3000, 2000, 1500, 1000, 500, 250)

                // Migration formula: distance ~ -log10(size)
                fun getMigrationY(bp: Int): Float {
                    val logMin = log10(200.0)
                    val logMax = log10(12000.0)
                    val logVal = log10(bp.toDouble().coerceIn(200.0, 12000.0))
                    val fraction = (logMax - logVal) / (logMax - logMin)
                    return padTop + (fraction * gelHeight).toFloat()
                }

                // Draw Lane 1 Title
                val lblL1 = textMeasurer.measure("1kb Ladder", TextStyle(fontSize = 9.sp, color = BioMutedText))
                drawText(lblL1, topLeft = Offset(40f, padTop - 18f))

                ladderBands.forEach { bp ->
                    val y = getMigrationY(bp)
                    // Fluorescent orange-red EtBr band
                    drawRoundRect(
                        color = Color(0xFFFF7A00).copy(alpha = 0.85f),
                        topLeft = Offset(45f, y),
                        size = Size(laneWidth - 10f, 4.5f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
                    )
                    // Size label
                    val lbl = textMeasurer.measure("${bp}bp", TextStyle(fontSize = 8.sp, color = Color.White.copy(alpha = 0.6f)))
                    drawText(lbl, topLeft = Offset(115f, y - 5f))
                }

                // Lane 2: Digest Sample
                val lblL2 = textMeasurer.measure("${digestResult.enzyme.name} Cut", TextStyle(fontSize = 9.sp, color = BioNeonGreenPrimary))
                drawText(lblL2, topLeft = Offset(140f, padTop - 18f))

                digestResult.fragmentSizes.forEach { fragBp ->
                    val y = getMigrationY(fragBp)
                    // Intense glowing neon band
                    drawRoundRect(
                        color = BioNeonGreenPrimary,
                        topLeft = Offset(145f, y),
                        size = Size(laneWidth - 10f, 5.5f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
                    )
                    // Size annotation
                    val fragLbl = textMeasurer.measure("${fragBp} bp", TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White))
                    drawText(fragLbl, topLeft = Offset(215f, y - 5f))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Cuts: ${digestResult.cuts.size} site(s) | Fragments: ${digestResult.fragmentSizes.joinToString(", ") { "${it}bp" }}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
