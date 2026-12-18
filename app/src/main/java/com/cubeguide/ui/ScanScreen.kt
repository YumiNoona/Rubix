package com.cubeguide.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cubeguide.core.*

@Composable internal fun Scan(vm: CubeViewModel) {
 if(vm.capturedFaces.isNotEmpty()) CompletionFeedback(vm.capturedFaces.size)
 AdaptiveScreen(510.dp) {
  Text("${vm.capturedFaces.size} of 6 faces captured",style=MaterialTheme.typography.titleMedium,modifier=Modifier.padding(vertical=6.dp))
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
   Face.entries.forEach { face ->
    val done=face in vm.capturedFaces
    Surface(Modifier.weight(1f).height(8.dp),shape=RoundedCornerShape(4.dp),color=if(done) Color(LocalAppPreferences.current.color(CubeColor.entries[face.ordinal])) else MaterialTheme.colorScheme.surfaceContainerHighest) {}
   }
  }
  Spacer(Modifier.height(8.dp))
  FaceScanner(3,Modifier.weight(1f)) { value -> if(vm.importFace(value)) null else vm.message }
 }
}
