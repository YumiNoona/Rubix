package com.cubeguide.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cubeguide.core.*
import com.cubeguide.rendering.CubeView

@Composable internal fun Done(vm: CubeViewModel) {
 CompletionFeedback(vm.moves)
 AdaptiveScreen(455.dp) {
  Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
   Icon(Icons.Rounded.Celebration,"Solved",Modifier.size(24.dp),tint=MaterialTheme.colorScheme.tertiary)
   Spacer(Modifier.width(8.dp))
   Text(if(vm.moves.isEmpty()) "Already solved" else "Cube solved",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.SemiBold)
  }
  CubeView(vm.cube,modifier=Modifier.fillMaxWidth().weight(1f))
  Row(Modifier.fillMaxWidth().padding(vertical=10.dp),horizontalArrangement=Arrangement.SpaceBetween) {
   Text("${vm.moves.size} " + if(vm.moves.size==1) "move" else "moves",style=MaterialTheme.typography.titleMedium)
   Text("Verified",style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.tertiary,fontWeight=FontWeight.SemiBold)
  }
  RubixPrimaryButton("Solve another",vm::openScanPicker,icon=Icons.Rounded.Refresh)
  if(vm.moves.isNotEmpty()) TextButton(onClick=vm::viewSolution,modifier=Modifier.fillMaxWidth()) { Text("Replay moves") }
 }
}
