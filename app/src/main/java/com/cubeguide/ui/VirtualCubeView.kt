package com.cubeguide.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.cubeguide.core.*
import com.cubeguide.play.VirtualCube
import com.cubeguide.play.VirtualMove
import kotlin.math.*

private data class VP(val x: Float, val y: Float, val z: Float) {
    operator fun plus(v: VP) = VP(x + v.x, y + v.y, z + v.z)
    operator fun times(k: Float) = VP(x * k, y * k, z * k)
    fun cross(v: VP) = VP(y * v.z - z * v.y, z * v.x - x * v.z, x * v.y - y * v.x)
    fun dot(v: VP) = x * v.x + y * v.y + z * v.z
}

private fun Vec.vp() = VP(x.toFloat(), y.toFloat(), z.toFloat())
private data class VQuad(val points: List<VP>, val color: Color, val sticker: Boolean, val highlighted: Boolean, val depth: Float)

private data class Tile(val position: VP, val normal: VP, val center: VP, val corners: List<VP>, val sticker: Int)

private fun cubeMesh(size: Int): List<Tile> = buildList {
    val edge = size - 1
    fun tile(position: VP, face: Face, sticker: Int) {
        val normal = Geometry.normals[face.ordinal].vp()
        val center = position + normal * (if(sticker < 0) .97f else .985f)
        val half = if(sticker < 0) .97f else .82f
        val right = Geometry.rights[face.ordinal].vp() * half
        val down = Geometry.downs[face.ordinal].vp() * half
        add(Tile(position, normal, center, listOf(center + right * -1f + down * -1f,
            center + right + down * -1f, center + right + down, center + right * -1f + down), sticker))
    }
    for(x in -edge..edge step 2) for(y in -edge..edge step 2) for(z in -edge..edge step 2) {
        if(maxOf(abs(x),abs(y),abs(z)) == edge) {
            val position = VP(x.toFloat(), y.toFloat(), z.toFloat())
            Face.entries.forEach { tile(position,it,-1) }
        }
    }
    VirtualCube.geometry(size).forEachIndexed { index,geometry ->
        tile(geometry.position.vp(),Face.entries[index/(size*size)],index)
    }
}

/**
 * One renderer for every regular cube size. Its camera target and scale remain fixed
 * while the user rotates the view or a layer animates, preventing zoom and drift.
 */
@Composable
internal fun VirtualCubeView(
    cube: VirtualCube,
    modifier: Modifier = Modifier,
    move: VirtualMove? = null,
    replay: Int = 0,
    viewReset: Int = 0,
    highlightFace: Face? = null,
    highlightMove: VirtualMove? = null,
    focusFace: Face? = null,
    pauseHalfTurns: Boolean = true,
    onAnimationProgress: (Float) -> Unit = {},
) {
    val preferences = LocalAppPreferences.current
    val highlightColor = Color(preferences.highlightColor)
    var yaw by remember { mutableFloatStateOf(-0.58f) }
    var pitch by remember { mutableFloatStateOf(0.48f) }
    val mesh = remember(cube.size) { cubeMesh(cube.size) }
    val turn = remember(cube.stickers, move) { Animatable(0f) }
    val progressCallback by rememberUpdatedState(onAnimationProgress)

    LaunchedEffect(viewReset) { yaw=-0.58f;pitch=0.48f }
    LaunchedEffect(focusFace) {
        when(focusFace) {
            Face.U -> { yaw=-0.58f;pitch=0.82f }
            Face.D -> { yaw=-0.58f;pitch=-0.82f }
            Face.F -> { yaw=0f;pitch=0.22f }
            Face.B -> { yaw=PI.toFloat();pitch=0.22f }
            Face.R -> { yaw=(-PI/2).toFloat();pitch=0.22f }
            Face.L -> { yaw=(PI/2).toFloat();pitch=0.22f }
            null -> Unit
        }
    }

    LaunchedEffect(turn) {
        snapshotFlow { turn.value }.collect { progressCallback(it) }
    }
    LaunchedEffect(turn, replay) {
        if (move != null) {
            turn.snapTo(0f)
            if (move.turns == 2 && pauseHalfTurns) {
                turn.animateTo(.5f, tween(preferences.animationMillis))
                delay(180)
            }
            turn.animateTo(1f,tween(preferences.animationMillis))
        }
    }

    Canvas(
        modifier
            .clipToBounds()
            .semantics {
                contentDescription = "Interactive ${cube.size} by ${cube.size} virtual cube. Drag to rotate."
            }
            .pointerInput(preferences.cameraSensitivity) {
                detectDragGestures { change, drag ->
                    change.consume()
                    yaw = (yaw + drag.x * preferences.cameraSensitivity) % (2 * PI.toFloat())
                    pitch = (pitch + drag.y * preferences.cameraSensitivity).coerceIn(-1.05f, 1.05f)
                }
            },
    ) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x2939E4BB), Color.Transparent),
                center = Offset(size.width * .5f, size.height * .46f),
                radius = size.minDimension * .46f,
            ),
            radius = size.minDimension * .46f,
            center = Offset(size.width * .5f, size.height * .46f),
        )
        drawOval(
            Color(0x5C000000),
            topLeft = Offset(size.width * .24f, size.height * .79f),
            size = androidx.compose.ui.geometry.Size(size.width * .52f, size.height * .07f),
        )

        val edge = cube.size - 1f
        val axis = move?.let { Geometry.normals[it.face.ordinal].vp() }
        val movingLayers = move?.let { value ->
            (value.depth until value.depth + value.width).map { edge - 2f * it }
        }.orEmpty()
        val quarterTurns = move?.let { if (it.turns == 3) -1 else it.turns } ?: 0
        val angle = -turn.value * quarterTurns * PI.toFloat() / 2f

        fun isMoving(position: VP) =
            axis != null && movingLayers.any { abs(position.dot(axis) - it) < .01f }

        val highlightAxis = highlightMove?.let { Geometry.normals[it.face.ordinal].vp() }
        val highlightedLayers = highlightMove?.let { value ->
            (value.depth until value.depth + value.width).map { edge - 2f * it }
        }.orEmpty()
        fun isHighlighted(position: VP) = highlightAxis != null &&
            highlightedLayers.any { abs(position.dot(highlightAxis) - it) < .01f }

        val ca=cos(angle);val sa=sin(angle)
        val cy=cos(yaw);val sy=sin(yaw);val cp=cos(pitch);val sp=sin(pitch)
        fun rotate(point: VP, position: VP): VP {
            if (axis == null || !isMoving(position)) return point
            return point * ca + axis.cross(point) * sa +
                axis * (axis.dot(point) * (1 - ca))
        }

        fun camera(point: VP): VP {
            val x = point.x * cy + point.z * sy
            val z = -point.x * sy + point.z * cy
            return VP(
                x,
                point.y * cp - z * sp,
                point.y * sp + z * cp,
            )
        }

        val cameraDistance = max(8f, edge * 3.2f + 7f)
        val eye = VP(0f,0f,cameraDistance)
        val quads = mutableListOf<VQuad>()
        for(tile in mesh) {
            if (tile.sticker < 0 && tile.position.dot(tile.normal) < edge) {
                // Internal plastic is visible only at a rotating layer boundary.
                if (axis == null || tile.normal.dot(axis) == 0f ||
                    isMoving(tile.position) == isMoving(tile.position + tile.normal * 2f)) continue
            }
            val center = camera(rotate(tile.center,tile.position))
            val normal = camera(rotate(tile.normal,tile.position))
            if(normal.dot(eye + center * -1f) <= 0f) continue
            val sticker=tile.sticker
            val highlight=sticker >= 0 && (sticker/(cube.size*cube.size)==highlightFace?.ordinal || isHighlighted(tile.position))
            val color=if(sticker<0) Color(0xFF131513) else Color(preferences.color(cube.stickers[sticker]))
            quads += VQuad(tile.corners.map { camera(rotate(it,tile.position)) },color,sticker>=0,highlight,center.z)
        }
        fun perspective(point: VP): Pair<Float, Float> {
            val factor = cameraDistance / (cameraDistance - point.z)
            return point.x * factor to -point.y * factor
        }

        val fitScale = size.minDimension * .285f / cube.size
        fun project(point: VP): Offset {
            val raw = perspective(point)
            return Offset(
                size.width * .5f + raw.first * fitScale,
                size.height * .48f + raw.second * fitScale,
            )
        }

        quads
            .sortedBy { it.depth }
            .forEach { quad ->
                val points = quad.points.map(::project)
                val path = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    points.drop(1).forEach { lineTo(it.x, it.y) }
                    close()
                }
                drawPath(path, quad.color)
                if (quad.sticker) {
                    drawPath(path, if(quad.highlighted) highlightColor else Color(0xFF07100E), style = Stroke(if(quad.highlighted) max(3.2f,6f-cube.size*.2f) else max(1.2f, 4.2f - cube.size * .32f)))
                }
            }
    }
}
