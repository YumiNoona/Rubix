package com.cubeguide.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cubeguide.core.*
import kotlin.math.max

@Composable internal fun ScanPuzzlePickerScreen(onScan:(PuzzleId)->Unit) {
 val preferences=LocalAppPreferences.current
 BoxWithConstraints(Modifier.fillMaxSize()) {
  val cardHeight=((maxHeight-50.dp)/3).coerceIn(142.dp,240.dp)
  Column(Modifier.fillMaxSize()) {
  LazyVerticalGrid(columns=GridCells.Adaptive(140.dp),modifier=Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(top=8.dp,bottom=18.dp)) {
   items(PuzzleRegistry.all,key={it.id}) { puzzle ->
    val active=puzzle.id==preferences.puzzleId
    Surface(onClick={preferences.updatePuzzle(puzzle.id);onScan(puzzle.id)},shape=RubixTokens.cardShape,
     color=if(active) MaterialTheme.colorScheme.primaryContainer.copy(alpha=.72f) else MaterialTheme.colorScheme.surfaceContainer,
     border=BorderStroke(1.dp,if(active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
     modifier=Modifier.height(cardHeight)) {
     Column(Modifier.fillMaxSize().padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
      PuzzleGlyph(puzzle,Modifier.fillMaxWidth().weight(1f));Spacer(Modifier.height(6.dp))
      Text(puzzle.shortName,style=MaterialTheme.typography.titleMedium,textAlign=TextAlign.Center,maxLines=1)
      if((puzzle.squareSize ?: 3)>4) Text("Scan & review",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
     }
    }
   }
  }
  }
 }
}

@Composable internal fun ManualPuzzleMenu(selected:PuzzleId,onSelect:(PuzzleId)->Unit) {
 var expanded by remember { mutableStateOf(false) }
 val feedback=rememberTouchFeedback()
 val preferences=LocalAppPreferences.current
 Box {
  FilledTonalButton(onClick={feedback();expanded=true},modifier=Modifier.height(40.dp),shape=RoundedCornerShape(14.dp),contentPadding=PaddingValues(horizontal=12.dp)) {
   Text(PuzzleRegistry.get(selected).shortName,fontWeight=FontWeight.SemiBold,maxLines=1)
   Spacer(Modifier.width(3.dp));Icon(Icons.Rounded.ExpandMore,"Change cube type",Modifier.size(18.dp))
  }
  DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
   PuzzleRegistry.all.forEach { puzzle ->
    DropdownMenuItem(text={Text(puzzle.shortName,color=if(puzzle.id==selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)},onClick={expanded=false;feedback();preferences.updatePuzzle(puzzle.id);onSelect(puzzle.id)})
   }
  }
 }
}

@Composable private fun PuzzleGlyph(puzzle:PuzzleSpec,modifier:Modifier) {
 val n=puzzle.squareSize ?: 3
 Canvas(modifier) {
  val scale=size.minDimension
  val origin=Offset((size.width-scale)/2,(size.height-scale)/2)
  fun point(x:Float,y:Float)=origin+Offset(x*scale,y*scale)
  fun face(origin:Offset,across:Offset,down:Offset,color:Color) {
   for(row in 0 until n) for(col in 0 until n) {
    val start=origin+across*(col.toFloat()/n)+down*(row.toFloat()/n)
    val dx=across/n.toFloat();val dy=down/n.toFloat()
    val tile=androidx.compose.ui.graphics.Path().apply {
     moveTo(start.x,start.y);lineTo(start.x+dx.x,start.y+dx.y)
     lineTo(start.x+dx.x+dy.x,start.y+dx.y+dy.y);lineTo(start.x+dy.x,start.y+dy.y);close()
    }
    drawPath(tile,color)
    drawPath(tile,Color(0xFF131311),style=androidx.compose.ui.graphics.drawscope.Stroke(scale*.014f))
   }
  }
  val left=point(.03f,.26f);val a=point(.47f,.22f);val b=point(.47f,-.22f);val vertical=point(0f,.50f)
  face(left,a,b,Color(0xFFFFD600));face(left,a,vertical,Color(0xFF00AF69));face(left+a,b,vertical,Color(0xFFEF392D))
 }
}
