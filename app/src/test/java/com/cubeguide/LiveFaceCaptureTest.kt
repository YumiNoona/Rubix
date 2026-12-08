package com.cubeguide

import com.cubeguide.vision.*
import org.junit.Assert.*
import org.junit.Test

class LiveFaceCaptureTest {
 @Test fun heldFaceIsNotCapturedTwiceForAnySupportedGrid() {
  for(size in 2..7) {
   val gate=LiveFaceCapture(size*size)
   val green=Detection(List(size*size) { Sample(60.0,-50.0,35.0,65.0,200.0,190.0) },emptyList(),"")
   var progress=0f
   repeat(9) { progress=gate.accept(green,it*150L) }
   assertEquals(1f,progress,0f)
   gate.captured(gate.stableSamples)
   repeat(12) { assertEquals(0f,gate.accept(green,1500L+it*150L),0f) }
   assertTrue(gate.waitingForNextFace)
   val blue=green.copy(samples=List(size*size) { Sample(40.0,20.0,-65.0,115.0,220.0,200.0) })
   repeat(9) { progress=gate.accept(blue,4000L+it*150L) }
   assertFalse(gate.waitingForNextFace)
   assertEquals(1f,progress,0f)
   assertEquals(size*size,gate.stableSamples.size)
  }
 }
}
