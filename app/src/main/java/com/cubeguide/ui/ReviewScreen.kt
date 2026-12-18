package com.cubeguide.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cubeguide.core.*
import com.cubeguide.rendering.CubeView

@Composable internal fun Review(vm: CubeViewModel) {
 if(vm.manualEntry && vm.screen!=Screen.CORRECT) { ManualEditor(vm);return }
 val feedback=rememberTouchFeedback()
 val preferences=LocalAppPreferences.current
 val correcting=vm.screen==Screen.CORRECT
 var selected by rememberSaveable { mutableStateOf<Int?>(null) }
 var faceOrdinal by rememberSaveable { mutableIntStateOf(vm.lowConfidence.firstOrNull()?.div(9) ?: Face.U.ordinal) }
 val face=Face.entries[faceOrdinal]
 val editing=correcting
 var show3D by rememberSaveable { mutableStateOf(false) }
 val selectSticker: (Int)->Unit = { index -> if(!vm.busy) { feedback();faceOrdinal=index/9;if(correcting && index%9!=4) selected=index else if(!correcting) vm.beginEdit(Face.entries[index/9]) } }
 val issue=vm.validationIssue
 val orientationCanBeChecked=!vm.manualEntry && CubeColor.entries.all { color -> vm.cube.stickers.count { it==color }==9 } && Face.entries.map { vm.cube.stickers[it.ordinal*9+4] }.toSet().size==6
 val highlighted=vm.lowConfidence+(issue?.suspectStickers ?: emptyList())
 val uncertainCount=vm.lowConfidence.size
 AdaptiveScreen(if(correcting) 680.dp else 490.dp) {
   if(!editing) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
     Text(if(show3D) "3D preview" else "Cube net",style=MaterialTheme.typography.titleMedium,modifier=Modifier.weight(1f))
     ReviewModeSelector(show3D) { show3D=it }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
     if(show3D) CubeView(vm.cube,modifier=Modifier.fillMaxSize().semantics { contentDescription="3D preview of your scanned cube. Drag to inspect all sides." })
     else Box(Modifier.width(minOf(maxWidth,maxHeight*1.32f))) { CubeNet(vm.cube,highlighted,selectSticker) }
    }
   } else {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
     Text("Edit one face",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
     Spacer(Modifier.width(1.dp))
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
     Face.entries.forEach { f -> RubixChoice("${f.name} / ${vm.cube.stickers[f.ordinal*9+4].label}",face==f,{faceOrdinal=f.ordinal},enabled=!vm.busy) }
    }
    Spacer(Modifier.height(8.dp))
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) { Box(Modifier.width(minOf(maxWidth,maxHeight))) { LargeFace(vm.cube,face,highlighted,select=selectSticker) } }

    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) { Text("Show color initials",modifier=Modifier.weight(1f));RubixToggle(preferences.initials) { preferences.updateInitials(it) } }
    TextButton(onClick=vm::undoEdit,enabled=vm.canUndoEdit && !vm.busy) { Text("Undo") }
    if(!correcting) Row {
     TextButton(onClick={vm.rotateFace(face)},enabled=!vm.busy,modifier=Modifier.weight(1f)) { Text("Rotate scan") }
     TextButton(onClick={vm.scan(face)},enabled=!vm.busy,modifier=Modifier.weight(1f)) { Text("Rescan face") }
    }
   }
   Spacer(Modifier.height(8.dp))
   StickerCounts(vm.cube.stickers,9)
   Spacer(Modifier.height(8.dp))
  Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
   Icon(if(issue==null) Icons.Rounded.Shield else Icons.Rounded.ErrorOutline,null,Modifier.size(18.dp),tint=if(issue==null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error)
   Spacer(Modifier.width(8.dp))
   Column(Modifier.weight(1f)) {
    Text(if(vm.busy) "Preparing guide" else if(issue!=null) "Check this scan" else if(uncertainCount>0) "$uncertainCount to review" else "Ready to solve",fontWeight=FontWeight.SemiBold,style=MaterialTheme.typography.labelLarge,color=if(issue==null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error)
    if(issue!=null) Text(if(orientationCanBeChecked) "Continue to check face orientation." else issue.message,style=MaterialTheme.typography.bodySmall)
    else if(uncertainCount>0) Text("Check highlighted stickers.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   }
  }
  if(vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
  Spacer(Modifier.height(6.dp))
  if(correcting) {
   Primary(if(vm.busy) "Preparing your guide..." else "Update solution",!vm.busy) { selected=null;vm.solve() }
   TextButton(onClick=vm::cancelCorrection,enabled=!vm.busy,modifier=Modifier.fillMaxWidth()) { Text("Cancel changes") }
  } else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
   FilledTonalButton(onClick={vm.beginEdit(Face.entries[faceOrdinal])},enabled=!vm.busy,modifier=Modifier.weight(1f).height(54.dp),shape=RubixTokens.controlShape) { Icon(Icons.Rounded.Edit,null,Modifier.size(19.dp));Spacer(Modifier.width(7.dp));Text("Edit",maxLines=1) }
   Button(onClick={selected=null;vm.solve()},enabled=!vm.busy&&(issue==null||orientationCanBeChecked),modifier=Modifier.weight(1f).height(54.dp),shape=RubixTokens.controlShape) { Icon(Icons.AutoMirrored.Rounded.ArrowForward,null,Modifier.size(19.dp));Spacer(Modifier.width(7.dp));Text(if(vm.busy) "Checking…" else "Continue",maxLines=1) }
  }
  Spacer(Modifier.height(12.dp))
 }
 vm.solveError?.let { error ->
  AlertDialog(
   onDismissRequest=vm::dismissSolveError,
   title={Text("Check the scan before solving")},
   text={Text(error)},
   confirmButton={TextButton(onClick={vm.dismissSolveError();val target=highlighted.firstOrNull()?.div(9) ?: faceOrdinal;if(correcting) faceOrdinal=target else vm.beginEdit(Face.entries[target])}) { Text("Check colors") }},
   dismissButton={TextButton(onClick={vm.dismissSolveError(); vm.scan()}) { Text("Rescan cube") }}
  )
 }

 selected?.let { index -> StickerColorPicker(
  index=index,current=vm.cube.stickers[index],enabled=!vm.busy,
  onSelect={color -> feedback(); vm.edit(index,color);selected=null},onDismiss={selected=null}
 ) }
}

@Composable internal fun ReviewModeSelector(show3D:Boolean,onSelect:(Boolean)->Unit) {
 RubixSegmented("Cube net view","3D cube view",show3D,onSelect,Modifier.width(112.dp),Icons.Rounded.GridView,Icons.Rounded.ViewInAr,iconOnly=true)
}

@Composable internal fun StickerCounts(stickers:List<CubeColor>,expected:Int) {
 val preferences=LocalAppPreferences.current
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
  CubeColor.entries.forEach { color ->
   val count=stickers.count { it==color }
   Row(Modifier.weight(1f).background(MaterialTheme.colorScheme.surfaceContainer,CircleShape).padding(vertical=8.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
    Box(Modifier.size(12.dp).background(Color(preferences.color(color)),CircleShape))
    Spacer(Modifier.width(4.dp))
    Text(count.toString(),style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.SemiBold,color=if(count==expected) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error)
   }
  }
 }
}
