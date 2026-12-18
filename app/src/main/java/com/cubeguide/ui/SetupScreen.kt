package com.cubeguide.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cubeguide.core.*
import com.cubeguide.rendering.CubeView

@Composable internal fun HoldingSetup(vm: CubeViewModel) {
 var choose by remember { mutableStateOf(false) }
 val preview=vm.holdingPreview
 val front=preview.stickers[22]; val top=preview.stickers[4]
 AdaptiveScreen(470.dp) {
  Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
   Text("Match this position",style=MaterialTheme.typography.titleLarge,modifier=Modifier.weight(1f))
   Text("${vm.moves.size} " + if(vm.moves.size==1) "move" else "moves",color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelLarge)
  }
  CubeView(preview,modifier=Modifier.fillMaxWidth().weight(1f))
  HoldingLabels(front,top)
  TextButton(onClick={choose=true},modifier=Modifier.align(Alignment.CenterHorizontally)) { Text("Choose another front color") }
  RubixPrimaryButton("Start guide",vm::startGuide,icon=Icons.Rounded.PlayArrow)
  Spacer(Modifier.height(6.dp))
 }
 if(choose) AlertDialog(onDismissRequest={choose=false},title={Text("Which center should face you?")},text={
  Column(Modifier.heightIn(max=340.dp).verticalScroll(rememberScrollState())) {
   Face.entries.forEach { face -> val color=vm.initial.stickers[face.ordinal*9+4]
    TextButton(onClick={vm.chooseStartingFace(face);choose=false},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {
     Box(Modifier.size(22.dp).background(Color(LocalAppPreferences.current.color(color)),RoundedCornerShape(6.dp)))
     Spacer(Modifier.width(12.dp)); Text(color.label,modifier=Modifier.weight(1f),textAlign=TextAlign.Start)
    }
   }
  }
 },confirmButton={TextButton(onClick={choose=false}) { Text("Cancel") }})
}
