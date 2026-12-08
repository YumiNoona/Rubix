package com.cubeguide.core

data class CaptureStep(
 val key:String,
 val title:String,
 val instruction:String,
 val observedValues:Int,
 val face:Face?=null,
 val top:Face?=null,
)

data class PuzzleCapturePlan(
 val puzzle:PuzzleId,
 val preparation:String,
 val steps:List<CaptureStep>,
) {
 init { require(steps.isNotEmpty());require(steps.map { it.key }.distinct().size==steps.size) }
 val observedValues get()=steps.sumOf { it.observedValues }
}

/** Capture contracts used by the picker, scanner, restoration and review layers. */
object PuzzleCapturePlans {
 private fun faces(puzzle:PuzzleId,size:Int)=PuzzleCapturePlan(
  puzzle,"Keep the same physical orientation while moving through all six faces.",
  Face.entries.map { face ->
   val top=when(face) { Face.U->Face.B;Face.D->Face.F;else->Face.U }
   val name=face.label.replaceFirstChar { it.uppercase() }
   val reference=CubeColor.entries[top.ordinal].label.lowercase()
   CaptureStep("face-${face.ordinal}","$name face","Keep the $reference side above this face. Show all ${size*size} stickers.",size*size,face,top)
  }
 )
 val all=listOf(
  faces(PuzzleId.TWO_BY_TWO,2),faces(PuzzleId.THREE_BY_THREE,3),faces(PuzzleId.FOUR_BY_FOUR,4),
  faces(PuzzleId.FIVE_BY_FIVE,5),faces(PuzzleId.SIX_BY_SIX,6),faces(PuzzleId.SEVEN_BY_SEVEN,7),
 )
 fun get(id:PuzzleId)=all.first { it.puzzle==id }
}
