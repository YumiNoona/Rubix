package com.cubeguide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cubeguide.core.CubeColor
import com.cubeguide.core.CubeState
import com.cubeguide.core.PuzzleId
import com.cubeguide.core.PuzzleRegistry
import com.cubeguide.core.PuzzleSpec
import com.cubeguide.core.PuzzleCapturePlans
import com.cubeguide.play.VirtualCube
import com.cubeguide.rendering.CubeView

@Composable
internal fun ThreeByThreeScanPreparation(onStart: () -> Unit) {
    RegularCubeScanPreparation(PuzzleRegistry.get(PuzzleId.THREE_BY_THREE),onStart)
}

@Composable
internal fun RegularCubeScanPreparation(
    spec: PuzzleSpec,
    onStart: () -> Unit,
    onManual: (() -> Unit)? = null,
) {
    val feedback = rememberTouchFeedback()
    val preferences = LocalAppPreferences.current
    val size = spec.squareSize ?: 3
    AdaptiveScreen(475.dp) {
        Text(if(size==3) "Scan all six faces" else "Capture order",style=MaterialTheme.typography.titleLarge,modifier=Modifier.padding(top=6.dp))
        Text(if(size==3) "Any order · Any rotation" else "White on top · Green facing you",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        if(size==3) CubeView(CubeState.solved(),Modifier.fillMaxWidth().weight(1f),showInitials=false)
        else VirtualCubeView(VirtualCube.solved(size),Modifier.fillMaxWidth().weight(1f))
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp), horizontalArrangement=Arrangement.SpaceEvenly) {
            val colors=if(size==3) listOf(CubeColor.GREEN,CubeColor.RED,CubeColor.BLUE,CubeColor.ORANGE,CubeColor.WHITE,CubeColor.YELLOW)
                else PuzzleCapturePlans.get(spec.id).steps.map { CubeColor.entries[it.face!!.ordinal] }
            colors.forEachIndexed { index,color ->
                Box(Modifier.size(32.dp).background(Color(preferences.color(color)),CircleShape),contentAlignment=Alignment.Center) {
                    if(size!=3) Text((index+1).toString(),color=Color(preferences.ink(color)),fontWeight=FontWeight.Bold)
                }
            }
        }
        RubixPrimaryButton("Start scan",onStart,icon=Icons.Rounded.PhotoCamera)
        if(onManual!=null) TextButton(onClick={feedback();onManual()},modifier=Modifier.fillMaxWidth()) { Text("Enter colors manually") }
        Spacer(Modifier.height(8.dp))
    }
}
