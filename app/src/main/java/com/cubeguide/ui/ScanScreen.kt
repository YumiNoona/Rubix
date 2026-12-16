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
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
  PageIntro("Scan your cube", subtitle="${vm.capturedFaces.size} of 6 faces captured · Any face, any rotation")
  Spacer(Modifier.height(16.dp))
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
   Face.entries.forEach { face ->
    val done=face in vm.capturedFaces
    Surface(Modifier.weight(1f).height(8.dp),shape=RoundedCornerShape(4.dp),color=if(done) Color(LocalAppPreferences.current.color(CubeColor.entries[face.ordinal])) else MaterialTheme.colorScheme.surfaceContainerHighest) {}
   }
  }
  Spacer(Modifier.height(12.dp))
  FaceScanner(3) { value -> if(vm.importFace(value)) null else vm.message }
 }
}
