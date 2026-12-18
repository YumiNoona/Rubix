package com.cubeguide.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cubeguide.core.CubeColor
import com.cubeguide.core.Face
import com.cubeguide.rendering.CubeView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ManualEditor(vm: CubeViewModel) {
    val preferences=LocalAppPreferences.current
    val feedback=rememberTouchFeedback()
    var faceIndex by rememberSaveable { mutableIntStateOf(Face.F.ordinal) }
    var brushIndex by rememberSaveable { mutableIntStateOf(CubeColor.WHITE.ordinal) }
    var preview by rememberSaveable { mutableStateOf(false) }
    val face=Face.entries[faceIndex]
    val brush=CubeColor.entries[brushIndex]

    AdaptiveScreen(530.dp) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Text("Centers stay fixed",style=MaterialTheme.typography.bodySmall,modifier=Modifier.weight(1f))
            IconButton(onClick={feedback();preview=true}) { Icon(Icons.Rounded.ViewInAr,"Preview cube") }
            IconButton(onClick={feedback();vm.undoEdit()},enabled=vm.canUndoEdit) { Icon(Icons.AutoMirrored.Rounded.Undo,"Undo color change") }
        }
        Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                IconButton(onClick={feedback();faceIndex=(faceIndex+5)%6}) { Icon(Icons.Rounded.ChevronLeft,"Previous face") }
                Surface(Modifier.weight(1f),shape=RubixTokens.controlShape,color=MaterialTheme.colorScheme.surface) {
                    Row(Modifier.padding(horizontal=14.dp,vertical=10.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                        val center=vm.cube.stickers[faceIndex*9+4]
                        Box(Modifier.size(18.dp),contentAlignment=Alignment.Center) { Surface(Modifier.fillMaxSize(),shape=CircleShape,color=Color(preferences.color(center))) {} }
                        Spacer(Modifier.width(9.dp));Text("${face.label.replaceFirstChar { it.uppercase() }} face",fontWeight=FontWeight.SemiBold)
                    }
                }
                IconButton(onClick={feedback();faceIndex=(faceIndex+1)%6}) { Icon(Icons.Rounded.ChevronRight,"Next face") }
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
                Box(Modifier.width(minOf(maxWidth,maxHeight))) { LargeFace(vm.cube,face,vm.lowConfidence) { index -> if(index%9!=4) { feedback();vm.edit(index,brush) } } }
            }
            Row(Modifier.fillMaxWidth().padding(vertical=8.dp),horizontalArrangement=Arrangement.SpaceEvenly) {
                CubeColor.entries.forEach { color ->
                    val count=vm.cube.stickers.count { it==color }
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Surface(onClick={brushIndex=color.ordinal;feedback()},shape=CircleShape,color=Color(preferences.color(color)),
                         border=BorderStroke(if(brush==color) 3.dp else 1.dp,if(brush==color) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                         modifier=Modifier.size(48.dp).semantics { selected=brush==color;contentDescription="${color.label} brush, $count stickers" }) {
                            Box(contentAlignment=Alignment.Center) { if(brush==color) Icon(Icons.Rounded.Check,null,Modifier.size(22.dp),tint=Color(preferences.ink(color))) }
                        }
                        Text(count.toString(),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text("Color initials",modifier=Modifier.weight(1f),style=MaterialTheme.typography.bodySmall)
                RubixToggle(preferences.initials) { preferences.updateInitials(it);feedback() }
            }
            Spacer(Modifier.height(12.dp))
        }

        RubixPrimaryButton(if(vm.busy) "Checking cube…" else "Solve cube",vm::solve,icon=Icons.Rounded.AutoFixHigh,enabled=!vm.busy)
        Spacer(Modifier.height(8.dp))
    }

    vm.solveError?.let { error ->
        AlertDialog(
            onDismissRequest=vm::dismissSolveError,
            title={Text("This cube needs a check")},
            text={Text(error)},
            confirmButton={TextButton(onClick=vm::dismissSolveError) { Text("Keep editing") }},
        )
    }
    if(preview) ModalBottomSheet(onDismissRequest={preview=false},shape=RubixTokens.modalShape) {
        Column(Modifier.fillMaxWidth().padding(horizontal=20.dp).navigationBarsPadding(),horizontalAlignment=Alignment.CenterHorizontally) {
            Text("Cube preview",style=MaterialTheme.typography.headlineSmall)
            CubeView(vm.cube,Modifier.fillMaxWidth().height(340.dp))
            Spacer(Modifier.height(18.dp))
        }
    }
}
