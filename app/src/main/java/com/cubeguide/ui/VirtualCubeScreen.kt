package com.cubeguide.ui

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cubeguide.core.*
import com.cubeguide.play.VirtualCube
import com.cubeguide.play.VirtualMove
import com.cubeguide.play.virtualScramble
import com.cubeguide.rendering.CubeView
import kotlinx.coroutines.*

private data class PendingTurn(val move: VirtualMove, val result: VirtualCube)

@Composable
internal fun VirtualCubeScreen(vm: CubeViewModel) {
    val preferences = LocalAppPreferences.current
    val feedback = rememberTouchFeedback()
    val lessonTitle = vm.virtualLessonTitle
    val lessonScramble = vm.virtualLessonScramble
    val mode = vm.virtualMode
    if (mode == null) {
        VirtualCubeHub(preferences.puzzleSize, vm::selectVirtualMode)
        return
    }
    val size = if (lessonTitle != null) 3 else preferences.puzzleSize
    val cubeSaver = remember(size) {
        Saver<VirtualCube, String>(
            save = { it.encode() },
            restore = { VirtualCube.decode(it)?.takeIf { cube -> cube.size == size } ?: VirtualCube.solved(size) },
        )
    }
    var cube by rememberSaveable(size, lessonTitle, lessonScramble, stateSaver = cubeSaver) {
        val start = Move.parse(lessonScramble).fold(VirtualCube.solved(size)) { state, move -> state.apply(move) }
        mutableStateOf(start)
    }
    var selectedFace by rememberSaveable { mutableStateOf(Face.R) }
    var focusedFace by remember { mutableStateOf<Face?>(null) }
    var layerDepth by rememberSaveable(size) { mutableIntStateOf(0) }
    var wideTurn by rememberSaveable(size) { mutableStateOf(false) }
    var pending by remember(size,mode) { mutableStateOf<PendingTurn?>(null) }
    var replay by remember { mutableIntStateOf(0) }
    var redo by remember(size) { mutableStateOf<List<VirtualMove>>(emptyList()) }
    var hintVisible by rememberSaveable(size, mode) { mutableStateOf(false) }
    var hintInfo by rememberSaveable { mutableStateOf(false) }
    var hintPlan by remember(size) { mutableStateOf<List<VirtualMove>>(emptyList()) }
    var hintLoading by remember { mutableStateOf(false) }
    var challengeStart by rememberSaveable(size, mode) { mutableStateOf<Long?>(null) }
    var challengeElapsed by rememberSaveable(size, mode) { mutableLongStateOf(0L) }
    var challengeNow by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var challengeMoves by rememberSaveable(size, mode) { mutableIntStateOf(0) }
    var challengeHints by rememberSaveable(size, mode) { mutableIntStateOf(0) }

    LaunchedEffect(challengeStart) {
        while (challengeStart != null) {
            challengeNow = SystemClock.elapsedRealtime()
            delay(31)
        }
    }
    LaunchedEffect(cube.encode(),hintVisible) {
        if(!hintVisible || cube.solved) { hintPlan=emptyList();hintLoading=false }
        else {
            hintLoading=true
            hintPlan=withContext(Dispatchers.Default) { smartHintPlan(cube) }
            hintLoading=false
        }
    }

    fun begin(move: VirtualMove, result: VirtualCube) {
        if (pending != null) return
        feedback()
        pending = PendingTurn(move, result)
        replay++
    }

    fun selectedMove(turns: Int): VirtualMove {
        val width = if (wideTurn && layerDepth == 0 && size >= 4) 2 else 1
        return VirtualMove(selectedFace, depth = layerDepth, width = width, turns = turns)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
    val compact=maxHeight<700.dp
    Column(if(compact) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxSize()) {
        if (lessonTitle != null) {
            Surface(
                color = if (cube.solved) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if(cube.solved) Icons.Rounded.AutoAwesome else Icons.Rounded.School, null, tint = if (cube.solved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(lessonTitle, fontWeight = FontWeight.SemiBold)
                        Text(if (cube.solved) "Practice complete" else "Try the idea from the lesson", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    mode == VirtualMode.CHALLENGE && challengeStart != null ->
                        "${formatTime(challengeNow - challengeStart!!)}  ·  $challengeMoves moves"
                    mode == VirtualMode.CHALLENGE && challengeElapsed > 0L ->
                        "${formatTime(challengeElapsed)}  ·  $challengeMoves moves  ·  $challengeHints hints"
                    cube.solved -> "Solved · drag to inspect"
                    pending != null -> "Turning ${pending!!.move.notation}"
                    else -> "${cube.history.size} moves · drag to inspect"
                },
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
            )
        }

        val finishTurn: (Float) -> Unit = { progress ->
            if (progress >= .999f) {
                pending?.let {
                    cube = it.result
                    pending = null
                    if (mode == VirtualMode.CHALLENGE && it.result.solved && challengeStart != null) {
                        challengeElapsed = SystemClock.elapsedRealtime() - challengeStart!!
                        challengeStart = null
                    }
                    feedback()
                }
            }
        }
        val activeHintMove = pending?.move ?: hintPlan.firstOrNull().takeIf { hintVisible }
        val highlightedMove=activeHintMove ?: selectedMove(1)
        val cubeModifier = if(compact) Modifier.fillMaxWidth().height(240.dp) else Modifier.fillMaxWidth().weight(1f).heightIn(min = 220.dp)
        if (size == 3) {
            CubeView(
                cube = CubeState(cube.stickers),
                modifier = cubeModifier,
                move = pending?.move?.let { Move(it.face, it.turns) },
                replay = replay,
                highlightMove = highlightedMove,
                focusFace = focusedFace.takeIf { preferences.cameraFollowsFace },
                showInitials = false,
                onAnimationProgress = finishTurn,
            )
        } else {
            VirtualCubeView(
                cube = cube,
                modifier = cubeModifier,
                move = pending?.move,
                replay = replay,
                highlightMove = highlightedMove,
                focusFace = focusedFace.takeIf { preferences.cameraFollowsFace },
                onAnimationProgress = finishTurn,
            )
        }

        if (hintVisible && !cube.solved) {
            Surface(
                shape = RubixTokens.cardShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if(hintLoading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical=12.dp))
                    else hintPlan.firstOrNull()?.let { hint ->
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Surface(shape=RoundedCornerShape(14.dp),color=MaterialTheme.colorScheme.surface) { Text(hint.notation,Modifier.padding(horizontal=16.dp,vertical=10.dp),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold) }
                            Spacer(Modifier.width(12.dp));Text("${hint.face.name} face · ${turnDescription(hint)}",fontWeight=FontWeight.Medium,modifier=Modifier.weight(1f),maxLines=1)
                            IconButton(onClick={hintInfo=true}) { Icon(Icons.Rounded.Info,"About this hint") }
                            IconButton(onClick={hintVisible=false}) { Icon(Icons.Rounded.Close,"Hide hint") }
                        }
                        Row(Modifier.fillMaxWidth().padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                            OutlinedButton(enabled=pending==null,onClick={begin(hint,cube)},modifier=Modifier.weight(1f).height(48.dp),shape=RubixTokens.controlShape) { Icon(Icons.Rounded.PlayArrow,null);Spacer(Modifier.width(6.dp));Text("Preview",maxLines=1) }
                            Button(enabled=pending==null,onClick={
                                val undoing=cube.history.lastOrNull()?.inverse()==hint
                                val result=if(undoing) cube.apply(hint,record=false).withoutLastHistory() else cube.apply(hint)
                                begin(hint,result);redo=emptyList();if(mode==VirtualMode.CHALLENGE) challengeHints++
                            },modifier=Modifier.weight(1f).height(48.dp),shape=RubixTokens.controlShape) { Icon(Icons.Rounded.Check,null);Spacer(Modifier.width(6.dp));Text("Apply",maxLines=1) }
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(12.dp)) {
                FaceSelector(selectedFace, pending == null) { selectedFace = it;focusedFace=it;feedback() }

                if (size >= 4) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Layer", style = MaterialTheme.typography.labelLarge)
                        (0 until (size + 1) / 2).forEach { depth ->
                            FilterChip(
                                selected = layerDepth == depth,
                                onClick = { layerDepth = depth; if (depth > 0) wideTurn = false; feedback() },
                                enabled = pending == null,
                                label = { Text(if (depth == 0) "Outer" else "${depth + 1}") },
                            )
                        }
                        FilterChip(
                            selected = wideTurn,
                            onClick = { wideTurn = !wideTurn; layerDepth = 0; feedback() },
                            enabled = pending == null,
                            label = { Text("Wide") },
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { val move = selectedMove(3); begin(move, cube.apply(move)); redo = emptyList();if(mode==VirtualMode.CHALLENGE && challengeStart!=null) challengeMoves++ },
                        enabled = pending == null,
                        modifier = Modifier.weight(1f),
                    ) { Icon(Icons.AutoMirrored.Rounded.RotateLeft, null, Modifier.size(20.dp));Spacer(Modifier.width(5.dp));Text("90°",maxLines=1) }
                    OutlinedButton(
                        onClick = { val move = selectedMove(2); begin(move, cube.apply(move)); redo = emptyList();if(mode==VirtualMode.CHALLENGE && challengeStart!=null) challengeMoves++ },
                        enabled = pending == null,
                        modifier = Modifier.weight(1f),
                    ) { Text("180°",maxLines=1) }
                    Button(
                        onClick = { val move = selectedMove(1); begin(move, cube.apply(move)); redo = emptyList();if(mode==VirtualMode.CHALLENGE && challengeStart!=null) challengeMoves++ },
                        enabled = pending == null,
                        modifier = Modifier.weight(1f),
                    ) { Text("90°",maxLines=1);Spacer(Modifier.width(5.dp));Icon(Icons.AutoMirrored.Rounded.RotateRight,null,Modifier.size(20.dp)) }
                }

                Spacer(Modifier.height(8.dp))
                Button(
                        enabled = pending == null,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(15.dp),
                        onClick = {
                            feedback()
                            cube = virtualScramble(size).fold(VirtualCube.solved(size)) { state, move -> state.apply(move) }
                            redo = emptyList()
                            hintVisible = false
                            if(mode==VirtualMode.CHALLENGE) {
                                challengeMoves=0;challengeHints=0;challengeElapsed=0L
                                challengeNow=SystemClock.elapsedRealtime();challengeStart=challengeNow
                            }
                        },
                    ) {
                        Icon(Icons.Rounded.Shuffle, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (mode == VirtualMode.CHALLENGE) "New challenge" else "Scramble cube",
                            maxLines = 1,
                        )
                    }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = pending == null && cube.history.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        onClick = {
                            val last = cube.history.last()
                            redo = redo + last
                            begin(last.inverse(), cube.apply(last.inverse(), record = false).withoutLastHistory())
                        },
                    ) { Icon(Icons.AutoMirrored.Rounded.Undo,null,Modifier.size(19.dp));Spacer(Modifier.width(5.dp));Text("Undo", maxLines = 1) }
                    OutlinedButton(
                        enabled = pending == null && redo.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        onClick = {
                            val move = redo.last()
                            redo = redo.dropLast(1)
                            begin(move, cube.apply(move))
                        },
                    ) { Icon(Icons.AutoMirrored.Rounded.Redo,null,Modifier.size(19.dp));Spacer(Modifier.width(5.dp));Text("Redo", maxLines = 1) }
                    if (mode != VirtualMode.FREE) {
                        OutlinedButton(
                            enabled = pending == null && !cube.solved,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            onClick = { hintVisible = !hintVisible; feedback() },
                        ) { Icon(Icons.Rounded.Lightbulb,null,Modifier.size(19.dp));Spacer(Modifier.width(5.dp));Text("Hint", maxLines = 1) }
                    } else {
                        OutlinedButton(
                            enabled = pending == null && !cube.solved,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            onClick = { feedback(); cube = cube.reset(); redo = emptyList() },
                        ) { Icon(Icons.Rounded.RestartAlt,null,Modifier.size(19.dp));Spacer(Modifier.width(5.dp));Text("Reset", maxLines = 1) }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
    }
    if(hintInfo) AlertDialog(
        onDismissRequest={hintInfo=false},
        icon={Icon(Icons.Rounded.AutoAwesome,null)},
        title={Text("Verified hint")},
        text={Text(if(size<=3) "Rubix recalculates a solution from the current stickers. ${hintPlan.size} move${if(hintPlan.size==1) " remains" else "s remain"}." else "This cube returns safely through your recorded turns. ${hintPlan.size} move${if(hintPlan.size==1) " remains" else "s remain"}.")},
        confirmButton={TextButton(onClick={hintInfo=false}) { Text("Close") }},
    )
}

@Composable
private fun VirtualCubeHub(size: Int, onMode: (VirtualMode) -> Unit) {
    val feedback = rememberTouchFeedback()
    val preview = remember(size) {
        Move.parse("R U2 F' L D R2").fold(VirtualCube.solved(size)) { cube, move -> cube.apply(move) }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact=maxHeight<680.dp
        Column(
            if(compact) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val previewModifier=if(compact) Modifier.fillMaxWidth().height(180.dp) else Modifier.fillMaxWidth().weight(1f).heightIn(min=190.dp,max=300.dp)
            if(size==3) CubeView(CubeState(preview.stickers),previewModifier,showInitials=false)
            else VirtualCubeView(preview,previewModifier)
            Spacer(Modifier.height(if(compact) 10.dp else 18.dp))
            RubixActionCard("Free play",icon=Icons.Rounded.TouchApp,onClick={feedback();onMode(VirtualMode.FREE)})
            Spacer(Modifier.height(10.dp))
            RubixActionCard("Timed challenge",icon=Icons.Rounded.Timer,onClick={feedback();onMode(VirtualMode.CHALLENGE)},accent=MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.height(10.dp))
            RubixActionCard("Hint mode",icon=Icons.Rounded.Lightbulb,onClick={feedback();onMode(VirtualMode.GUIDED)},accent=MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun VirtualModeCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 86.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(27.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
            Icon(Icons.Rounded.ChevronRight, "Open", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun FaceSelector(selected: Face, enabled: Boolean, onSelect: (Face) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val rows = if (maxWidth < 430.dp) Face.entries.chunked(3) else listOf(Face.entries)
        Column {
            rows.forEach { faces ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    faces.forEach { face ->
                        FilterChip(
                            selected = selected == face,
                            onClick = { onSelect(face) },
                            enabled = enabled,
                            modifier = Modifier.weight(1f),
                            shape = CircleShape,
                            label = { Text(face.name, fontWeight = FontWeight.Bold) },
                        )
                    }
                }
            }
        }
    }
}

private fun turnDescription(move: VirtualMove) = when (move.turns) {
    2 -> "180°"
    3 -> "90° ↺"
    else -> "90° ↻"
}

internal fun smartHintPlan(cube: VirtualCube): List<VirtualMove> {
    if (cube.solved) return emptyList()
    if (cube.size == 2 || cube.size == 3) {
        val solution = runCatching {
            if(cube.size==2) TwoByTwoEngine.solve(PocketCube(cube.stickers)).flatMap(Move::parse)
            else Solver.solve(CubeState(cube.stickers))
        }.getOrNull()
        if (!solution.isNullOrEmpty()) return solution.map(VirtualMove::from)
    }
    return simplifyPlan(cube.history.asReversed().map(VirtualMove::inverse))
}

private fun simplifyPlan(moves: List<VirtualMove>): List<VirtualMove> {
    val result=mutableListOf<VirtualMove>()
    moves.forEach { move ->
        val previous=result.lastOrNull()
        if(previous!=null && previous.face==move.face && previous.depth==move.depth && previous.width==move.width) {
            result.removeAt(result.lastIndex)
            val turns=(previous.turns+move.turns)%4
            if(turns!=0) result+=move.copy(turns=turns)
        } else result+=move
    }
    return result
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PuzzleSizeMenu(size: Int, onSelect: (Int) -> Unit,enabled:Boolean=true) {
    var open by remember { mutableStateOf(false) }
    AssistChip(onClick={if(enabled) open=true},enabled=enabled,modifier=Modifier.height(44.dp),label={Text("${size}×$size",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold)},leadingIcon={Icon(Icons.Rounded.ViewInAr,null,Modifier.size(21.dp))})
    if(open) ModalBottomSheet(onDismissRequest={open=false},shape=RubixTokens.modalShape) {
        Column(Modifier.fillMaxWidth().padding(horizontal=20.dp).navigationBarsPadding()) {
            Text("Cube size",style=MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                (2..4).forEach { value -> FilterChip(selected=size==value,onClick={open=false;onSelect(value)},label={Text("${value}×$value")},modifier=Modifier.weight(1f)) }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                (5..7).forEach { value -> FilterChip(selected=size==value,onClick={open=false;onSelect(value)},label={Text("${value}×$value")},modifier=Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
