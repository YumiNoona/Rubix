package com.cubeguide.core

import kotlin.test.*
import org.junit.Test

class PuzzleCapturePlanTest {
 @Test fun everyPuzzleHasOneCompleteCaptureContract() {
  assertEquals(PuzzleId.entries.toSet(),PuzzleCapturePlans.all.map { it.puzzle }.toSet())
  PuzzleCapturePlans.all.forEach { plan ->
   assertTrue(plan.steps.all { it.title.isNotBlank() && it.instruction.isNotBlank() && it.observedValues>0 })
  }
 }
 @Test fun squareFacePlansMatchRegistryObservationCounts() {
  PuzzleId.entries.forEach { id ->
   assertEquals(PuzzleRegistry.get(id).totalObservedStickers,PuzzleCapturePlans.get(id).observedValues)
  }
 }
 @Test fun captureOrderAndTopEdgesMatchTheSolversGeometry() {
  PuzzleCapturePlans.all.forEach { plan ->
   assertEquals(Face.entries,plan.steps.map { it.face })
   plan.steps.forEach { step ->
    val face=step.face!!;val top=step.top!!
    assertEquals(Geometry.downs[face.ordinal]*-1,Geometry.normals[top.ordinal])
    assertTrue(step.instruction.contains(CubeColor.entries[top.ordinal].label,ignoreCase=true))
   }
  }
 }
}
