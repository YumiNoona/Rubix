package com.cubeguide.vision

/** A held face must not be automatically added again as the next scan view. */
class LiveFaceCapture(expectedSamples: Int) {
 private val stability=Stability(expectedSamples)
 private var lastCaptured:List<Sample>?=null
 val stableSamples get()=stability.stableSamples
 var waitingForNextFace=false;private set

 fun captured(samples:List<Sample>) { lastCaptured=samples.toList();waitingForNextFace=true;stability.reset() }
 fun accept(detection:Detection,now:Long):Float {
  val previous=lastCaptured
  waitingForNextFace=previous!=null && detection.samples.size==previous.size &&
   detection.samples.indices.all { detection.samples[it].distance(previous[it])<10.0 }
  if(waitingForNextFace) { stability.reset();return 0f }
  return stability.accept(detection.samples,now,detection.corners)
 }
}
