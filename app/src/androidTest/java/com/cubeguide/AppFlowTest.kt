package com.cubeguide

import androidx.activity.compose.setContent
import androidx.lifecycle.SavedStateHandle
import com.cubeguide.ui.CubeApp
import com.cubeguide.ui.CubeViewModel
import com.cubeguide.core.CubeState
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.runner.RunWith
import android.graphics.*
import com.cubeguide.core.CubeColor
import com.cubeguide.vision.*
import org.opencv.android.OpenCVLoader
import com.cubeguide.core.*
import com.cubeguide.ui.*

@RunWith(AndroidJUnit4::class)
class AppFlowTest {
 @get:Rule val compose=createAndroidComposeRule<MainActivity>()
 @Before fun resetDisplayPreferences() {
  compose.activity.getSharedPreferences("display_preferences",0).edit().clear().commit()
 }
 private fun screenshot(name: String) {
  compose.waitForIdle()
  val instrumentation=InstrumentationRegistry.getInstrumentation()
  val bitmap=instrumentation.uiAutomation.takeScreenshot()
  val file=java.io.File(instrumentation.targetContext.getExternalFilesDir(null),"$name.png")
  file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }; bitmap.recycle()
 }
 @Test fun mainDockOrdersPracticeSolveAndLearn() {
  val practice=compose.onNodeWithText("Practice",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot.center.x
  val solve=compose.onAllNodesWithContentDescription("Solve",useUnmergedTree=true).onFirst().fetchSemanticsNode().boundsInRoot.center.x
  val learn=compose.onNodeWithText("Learn",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot.center.x
  Assert.assertTrue(practice<solve)
  Assert.assertTrue(solve<learn)
 }
 @Test fun learnOpensAPathBeforeShowingLessons() {
  compose.onNodeWithText("Learn",useUnmergedTree=true).performClick()
  compose.onNodeWithText("Rookie").assertIsDisplayed()
  compose.onNodeWithText("Rookie").performClick()
  compose.onNodeWithText("How the cube moves").assertIsDisplayed()
  compose.onNodeWithContentDescription("Back to learning paths").performClick()
  compose.onNodeWithText("Rookie").assertIsDisplayed()
 }
 @Test fun editingAnUncertainFrontStickerKeepsFrontSelected() {
  val vm=CubeViewModel(SavedStateHandle())
  val anchors=listOf(
   Sample(90.0,0.0,2.0,0.0,20.0,230.0),Sample(45.0,60.0,35.0,2.0,220.0,200.0),
   Sample(60.0,-50.0,35.0,65.0,200.0,190.0),Sample(90.0,-10.0,80.0,30.0,220.0,240.0),
   Sample(65.0,40.0,65.0,15.0,225.0,240.0),Sample(40.0,20.0,-65.0,115.0,220.0,200.0)
  )
  val ambiguous=Sample(55.0,50.0,50.0,8.5,222.0,220.0)
  compose.activity.runOnUiThread {
   vm.scan()
   repeat(6) {
    val face=vm.pose.face
    val samples=CubeState.solved().stickers.drop(face.ordinal*9).take(9).map { anchors[it.ordinal] }.toMutableList()
    if(face.ordinal==1 || face.ordinal==2) samples[0]=ambiguous
    Assert.assertTrue(vm.importFace(Detection(samples,emptyList(),"")))
   }
   compose.activity.setContent { CubeApp(vm) }
  }
  compose.onAllNodesWithContentDescription("front row 1 column 1",substring=true,useUnmergedTree=true).onFirst().performScrollTo().performClick()
  compose.onNodeWithText("Front · Green").assertIsDisplayed()
  compose.onNodeWithContentDescription("Green").performClick()
  compose.onAllNodesWithContentDescription("front row 1 column 1",substring=true,useUnmergedTree=true).onFirst().performScrollTo().performClick()
  compose.onNodeWithText("Front · Green").assertIsDisplayed()
 }
 @Test fun practiceFlowReachesSolved() {
  val vm=CubeViewModel(SavedStateHandle())
  compose.activity.runOnUiThread { vm.demo();compose.activity.setContent { CubeApp(vm) } }
  screenshot("home")
  screenshot("review")
  compose.onNodeWithText("Continue").assertIsDisplayed().performClick()
  compose.waitUntil(30000) { compose.onAllNodesWithText("Start guide").fetchSemanticsNodes().isNotEmpty() }
  compose.onNodeWithText("FACING YOU").assertIsDisplayed()
  compose.onNodeWithText("White").assertIsDisplayed()
  compose.onNodeWithText("Start guide").performClick()
  compose.onNodeWithContentDescription("Pause autoplay").performClick()
  compose.waitForIdle(); screenshot("guide")
  for(step in 0 until 30) {
   if(compose.onAllNodesWithText("Cube solved").fetchSemanticsNodes().isNotEmpty()) break
   compose.waitUntil(5000) { compose.onAllNodesWithText("Next").fetchSemanticsNodes().any { !it.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled) } }
   compose.onNodeWithText("Next").assertIsDisplayed().performClick()
  }
  compose.onNodeWithText("Cube solved").assertExists()
  screenshot("solved")
 }
 @Test fun invalidReviewKeepsContinueDisabledAndEditAvailable() {
  val vm=CubeViewModel(SavedStateHandle())
  compose.activity.runOnUiThread {
   vm.demo()
   val target=vm.cube.stickers.indices.first { it%9!=4 && vm.cube.stickers[it]!=CubeColor.RED }
   vm.edit(target,CubeColor.RED)
   compose.activity.setContent { CubeApp(vm) }
  }
  compose.onNodeWithText("Check this scan").performScrollTo().assertIsDisplayed()
  compose.onNodeWithText("Edit").performScrollTo().assertIsEnabled()
  compose.onNodeWithText("Continue").performScrollTo().assertIsNotEnabled()
 }
 @Test fun manualCorrectionRejectsBadCounts() {
  val vm=CubeViewModel(SavedStateHandle())
  compose.activity.runOnUiThread {
   vm.manual()
   vm.edit(0,CubeColor.RED)
   compose.activity.setContent { CubeApp(vm) }
  }
  compose.onNodeWithText("Solve cube").assertIsDisplayed().performClick()
  compose.onNodeWithText("This cube needs a check").assertIsDisplayed()
  compose.onAllNodesWithText("exactly 9",substring=true).onLast().assertIsDisplayed()
 }
 @Test fun scanKeepsGalleryAndBackWithoutDuplicatingManualEntry() {
  compose.onNodeWithText("Scan puzzle").performClick()
  compose.onNodeWithText("Choose puzzle").assertExists()
  compose.onNodeWithText("3×3").performClick()
  compose.onNodeWithText("Start scan").performScrollTo().performClick()
  compose.onNodeWithText("Gallery").assertExists()
  compose.onNodeWithText("Enter colors instead").assertDoesNotExist()
  compose.onNodeWithContentDescription("Back").performClick()
  compose.onNodeWithText("Choose puzzle").assertExists()
 }
 @Test fun outOfOrderCaptureImmediatelyUpdatesTheVisibleCounter() {
  val vm=CubeViewModel(SavedStateHandle())
  compose.runOnUiThread { vm.scan();compose.activity.setContent { CubeApp(vm) } }
  compose.onNodeWithText("0 of 6 faces captured",substring=true).assertIsDisplayed()
  compose.runOnUiThread {
   val red=Sample(45.0,60.0,35.0,2.0,220.0,200.0)
   Assert.assertTrue(vm.importFace(Detection(List(9) { red },emptyList(),"")))
   Assert.assertEquals(0,vm.scanIndex)
  }
  compose.onNodeWithText("1 of 6 faces captured",substring=true).assertIsDisplayed()
 }

 @Test fun homePreviewIsLabelFreeAndScanUsesPuzzlePicker() {
  compose.onNodeWithContentDescription("Cube scrambling and solving itself").assertExists()
  compose.onNodeWithText("Demo").assertDoesNotExist()
  compose.onNodeWithText("Scan puzzle").performClick()
  compose.onNodeWithText("Choose puzzle").assertExists()
  compose.onNodeWithText("2×2").assertExists()
  compose.onNodeWithText("6×6").assertExists()
  compose.onNodeWithText("7×7").assertExists()
 }

 @Test fun guideAutoplayAdvancesAndManualControlsRemainAvailable() {
  val vm=CubeViewModel(SavedStateHandle())
  compose.activity.runOnUiThread {
   vm.demo()
   vm.solve()
   compose.activity.setContent { CubeApp(vm) }
  }
  compose.waitUntil(30000) { vm.screen==com.cubeguide.ui.Screen.SETUP }
  compose.onNodeWithText("Start guide").performClick()
  compose.onNodeWithText("Previous").assertExists()
  compose.onNodeWithText("Next").assertExists()
  compose.waitUntil(8000) { vm.step>0 || vm.screen==com.cubeguide.ui.Screen.DONE }
 }

 @Test fun pocketReviewSolveSurvivesScreenTransition() = assertMultiPuzzleSolve(PuzzleId.TWO_BY_TWO)
 @Test fun fourByFourReviewSolveSurvivesScreenTransition() = assertMultiPuzzleSolve(PuzzleId.FOUR_BY_FOUR)

 private fun assertMultiPuzzleSolve(puzzle:PuzzleId) {
  val vm=CubeViewModel(SavedStateHandle())
  val colors=if(puzzle==PuzzleId.TWO_BY_TWO) PocketCube.solved().apply(Move.parse("R U F2")).stickers
   else FourByFourState.solved().apply(FourByFourMove.parse("Rw U F2")).stickers
  val anchors=listOf(Sample(90.0,0.0,2.0,0.0,20.0,230.0),Sample(45.0,60.0,35.0,2.0,220.0,200.0),Sample(60.0,-50.0,35.0,65.0,200.0,190.0),Sample(90.0,-10.0,80.0,30.0,220.0,240.0),Sample(65.0,40.0,65.0,15.0,225.0,240.0),Sample(40.0,20.0,-65.0,115.0,220.0,200.0))
  compose.runOnUiThread {
   vm.scanPuzzle(puzzle)
   val session=vm.puzzleSession();session.beginScan()
   colors.chunked(session.faceSize).forEach { Assert.assertTrue(session.addCapture(it.map { color -> anchors[color.ordinal] })) }
   compose.activity.setContent { CubeApp(vm) }
  }
  compose.onNodeWithText("Solve",useUnmergedTree=true).performScrollTo().performClick()
  compose.waitUntil(120000) { vm.puzzleSession().stage==MultiPuzzleStage.SETUP }
  Assert.assertFalse(vm.puzzleSession().busy)
  compose.onNodeWithText("Start solving").performClick()
  compose.onNodeWithContentDescription("Pause autoplay").performClick()
  compose.waitUntil(8000) { compose.onAllNodesWithText("Next").fetchSemanticsNodes().any { !it.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled) } }
  compose.onNodeWithText("Next").performClick()
  Assert.assertEquals(1,vm.puzzleSession().step)
  compose.onNodeWithText("Previous").performClick()
  Assert.assertEquals(0,vm.puzzleSession().step)
  screenshot("guide-${puzzle.storageId}")
 }

 @Test fun virtualMovesAndUndoWorkAtEverySize() {
  val vm=CubeViewModel(SavedStateHandle())
  compose.runOnUiThread { vm.open(Screen.VIRTUAL);vm.selectVirtualMode(VirtualMode.FREE);compose.activity.setContent { CubeApp(vm) } }
  for(size in 2..7) {
   compose.onNodeWithText("${if(size==2) 3 else size-1}×${if(size==2) 3 else size-1}").performClick()
   compose.onNodeWithText("$size×$size").performClick()
   compose.onNodeWithContentDescription("Interactive $size by $size virtual cube. Drag to rotate.").assertExists().performTouchInput { swipeLeft() }
   compose.onAllNodesWithText("90°").onLast().performClick()
   compose.waitUntil(8000) { compose.onAllNodesWithText("1 moves · drag to inspect").fetchSemanticsNodes().isNotEmpty() }
   compose.onNodeWithText("Undo").performClick()
   compose.waitUntil(8000) { compose.onAllNodesWithText("Solved · drag to inspect").fetchSemanticsNodes().isNotEmpty() }
   screenshot("virtual-$size")
  }
 }

 @Test fun challengeHintsStayHiddenUntilRequestedAndAfterScramble() {
  val vm=CubeViewModel(SavedStateHandle())
  compose.runOnUiThread { vm.open(Screen.VIRTUAL);vm.selectVirtualMode(VirtualMode.CHALLENGE);compose.activity.setContent { CubeApp(vm) } }
  compose.onNodeWithText("New challenge").performClick()
  compose.onNodeWithText("Preview").assertDoesNotExist()
  compose.onNodeWithText("Hint").performClick()
  compose.waitUntil(30000) { compose.onAllNodesWithText("Preview").fetchSemanticsNodes().isNotEmpty() }
  compose.onNodeWithText("Preview").assertIsDisplayed()
  compose.onNodeWithText("New challenge").performClick()
  compose.onNodeWithText("Preview").assertDoesNotExist()
 }
}

@RunWith(AndroidJUnit4::class)
class VisionInstrumentedTest {
 @Test fun autoDetectFindsSeparatedStickersWithoutFaceOutline() {
  Assert.assertTrue(OpenCVLoader.initLocal())
  for(grid in 2..7) {
   val colors=List(grid*grid) { CubeColor.entries[it%6] }
   val bitmap=alignedFixture(grid,colors)
   val detected=try { FaceDetector(grid).detect(bitmap) } finally { bitmap.recycle() }
   Assert.assertEquals("Grid $grid: " + detected.message,colors,detected.samples.map(ColorClassifier::nominal))
  }
  // A solved dark face can have lighter gaps. Its sticker contours are already
  // independent evidence of the grid, even when the samples share one color.
  val bitmap=alignedFixture(3,List(9) { CubeColor.GREEN },Color.rgb(22,128,76))
  val detected=try { FaceDetector().detect(bitmap) } finally { bitmap.recycle() }
  Assert.assertEquals(detected.message,List(9) { CubeColor.GREEN },detected.samples.map(ColorClassifier::nominal))
 }
 @Test fun alignedGridSamplesWithoutAnOuterBorderAtEverySize() {
  Assert.assertTrue(OpenCVLoader.initLocal())
  for(grid in 2..7) {
   val colors=List(grid*grid) { CubeColor.entries[it%6] }
   val bitmap=alignedFixture(grid,colors)
   val detection=try { FaceDetector(grid).detect(bitmap,aligned=true) } finally { bitmap.recycle() }
   Assert.assertEquals("$grid: ${detection.message}",grid*grid,detection.samples.size)
   detection.samples.forEachIndexed { index,sample -> Assert.assertEquals(colors[index],ColorClassifier.nominal(sample)) }
   Assert.assertEquals(.15f,detection.corners.first().first,.001f)
  }
 }

 @Test fun nativeAlignedScansReachAVerifiedThreeByThreeSolution() {
  Assert.assertTrue(OpenCVLoader.initLocal())
  val target=CubeState.solved().apply(Move.parse("R U F2 L D"))
  val vm=CubeViewModel(SavedStateHandle())
  val instrumentation=InstrumentationRegistry.getInstrumentation()
  instrumentation.runOnMainSync { vm.scan() }
  // Scan in a deliberately different order, using pixels rather than prebuilt samples.
  for(face in listOf(Face.B,Face.D,Face.R,Face.U,Face.L,Face.F)) {
   val bitmap=alignedFixture(3,target.stickers.subList(face.ordinal*9,face.ordinal*9+9))
   val detection=try { FaceDetector().detect(bitmap,aligned=true) } finally { bitmap.recycle() }
   Assert.assertEquals(9,detection.samples.size)
   instrumentation.runOnMainSync { Assert.assertTrue(vm.importFace(detection)) }
  }
  Assert.assertEquals(Screen.REVIEW,vm.screen)
  Assert.assertEquals(target,vm.cube)
  val solution=PuzzleSolverGate.solve(ThreeByThreeEngine,vm.cube)
  Assert.assertTrue(solution is VerifiedSolution.Ready)
  val ready=solution as VerifiedSolution.Ready
  Assert.assertTrue(target.apply(Move.parse(ready.moves.joinToString(" "))).solved)
 }

 private fun alignedFixture(grid:Int,colors:List<CubeColor>,stickerColor:Int?=null):Bitmap {
  val bitmap=Bitmap.createBitmap(600,800,Bitmap.Config.ARGB_8888)
  val canvas=Canvas(bitmap);canvas.drawColor(Color.rgb(95,95,95))
  val edge=420f;val cell=edge/grid
  colors.forEachIndexed { index,color ->
   val x=90f+index%grid*cell;val y=190f+index/grid*cell
   canvas.drawRect(x+cell*.06f,y+cell*.06f,x+cell*.94f,y+cell*.94f,Paint().apply { this.color=stickerColor ?: color.argb.toInt() })
  }
  return bitmap
 }

 @Test fun everySupportedGridRecognizesEachSticker() {
  Assert.assertTrue(OpenCVLoader.initLocal())
  for(grid in 2..7) for(light in listOf(.65f,1f)) for(tilt in listOf(false,true)) {
   val bitmap=gridFixture(grid,light,tilt)
   val detection=try { FaceDetector(grid).detect(bitmap) } finally { bitmap.recycle() }
   Assert.assertEquals("$grid grid $light $tilt: ${detection.message}",grid*grid,detection.samples.size)
   detection.samples.forEachIndexed { i,sample -> Assert.assertEquals("$grid grid sticker $i",CubeColor.entries[i%6],ColorClassifier.nominal(sample)) }
   val stability=Stability(grid*grid)
   var progress=0f
   repeat(9) { progress=stability.accept(detection.samples,it*150L,detection.corners) }
   Assert.assertEquals(1f,progress,0f)
  }
 }

 private fun gridFixture(grid:Int,light:Float,tilt:Boolean):Bitmap {
  val face=Bitmap.createBitmap(420,420,Bitmap.Config.ARGB_8888)
  val canvas=Canvas(face);canvas.drawColor(Color.rgb(15,18,16))
  val cell=420f/grid
  repeat(grid*grid) { i ->
   val color=CubeColor.entries[i%6].argb.toInt()
   val paint=Paint().apply { this.color=Color.rgb((Color.red(color)*light).toInt(),(Color.green(color)*light).toInt(),(Color.blue(color)*light).toInt()) }
   val x=i%grid*cell;val y=i/grid*cell
   canvas.drawRect(x+cell*.07f,y+cell*.07f,x+cell*.93f,y+cell*.93f,paint)
  }
  val result=Bitmap.createBitmap(600,800,Bitmap.Config.ARGB_8888)
  val target=Canvas(result);target.drawColor(Color.rgb(95,95,95))
  val corners=if(tilt) floatArrayOf(90f,170f,515f,205f,490f,630f,100f,595f) else floatArrayOf(90f,190f,510f,190f,510f,610f,90f,610f)
  val matrix=Matrix().apply { setPolyToPoly(floatArrayOf(0f,0f,420f,0f,420f,420f,0f,420f),0,corners,0,4) }
  target.drawBitmap(face,matrix,Paint(Paint.ANTI_ALIAS_FLAG));face.recycle();return result
 }
 @Test fun perspectiveAndLightingSamplesRecognizeAllStickers() {
  Assert.assertTrue(OpenCVLoader.initLocal())
  val detector=FaceDetector()
  for(light in listOf(0.65f,0.85f,1f)) for(tilt in listOf(false,true)) {
   val bitmap=fixture(light,tilt)
   val result=try { detector.detect(bitmap) } finally { bitmap.recycle() }
   Assert.assertEquals("$light $tilt: ${result.message}",9,result.samples.size)
   val expected=listOf(CubeColor.WHITE,CubeColor.RED,CubeColor.BLUE,CubeColor.YELLOW,CubeColor.GREEN,CubeColor.ORANGE,CubeColor.RED,CubeColor.BLUE,CubeColor.WHITE)
   expected.forEachIndexed { i,c -> Assert.assertEquals("Sticker $i at $light / $tilt",c,ColorClassifier.nominal(result.samples[i])) }
  }
 }
 @Test fun uniformSurfaceAndDarkFrameAreRejected() {
  Assert.assertTrue(OpenCVLoader.initLocal()); val detector=FaceDetector()
  val black=Bitmap.createBitmap(480,640,Bitmap.Config.ARGB_8888); black.eraseColor(Color.BLACK)
  Assert.assertTrue(detector.detect(black).samples.isEmpty()); black.recycle()
  val blank=Bitmap.createBitmap(480,640,Bitmap.Config.ARGB_8888); val canvas=Canvas(blank); canvas.drawColor(Color.GRAY)
  canvas.drawRect(60f,140f,420f,500f,Paint().apply { color=Color.rgb(180,170,150) })
  Assert.assertTrue(detector.detect(blank).samples.isEmpty()); blank.recycle()
 }
 private fun fixture(light: Float,tilt: Boolean): Bitmap {
  val face=Bitmap.createBitmap(360,360,Bitmap.Config.ARGB_8888); val c=Canvas(face); c.drawColor(Color.rgb(15,18,16))
  val colors=listOf(CubeColor.WHITE,CubeColor.RED,CubeColor.BLUE,CubeColor.YELLOW,CubeColor.GREEN,CubeColor.ORANGE,CubeColor.RED,CubeColor.BLUE,CubeColor.WHITE)
  colors.forEachIndexed { i,color ->
   val value=color.argb.toInt(); val paint=Paint().apply { this.color=Color.rgb((Color.red(value)*light).toInt(),(Color.green(value)*light).toInt(),(Color.blue(value)*light).toInt()) }
   val x=i%3*120f; val y=i/3*120f; c.drawRect(x+8,y+8,x+112,y+112,paint)
  }
  val out=Bitmap.createBitmap(480,640,Bitmap.Config.ARGB_8888); val canvas=Canvas(out); canvas.drawColor(Color.rgb(95,95,95))
  val matrix=Matrix()
  val corners=if(tilt) floatArrayOf(70f,130f,410f,165f,390f,510f,80f,485f) else floatArrayOf(60f,140f,420f,140f,420f,500f,60f,500f)
  matrix.setPolyToPoly(floatArrayOf(0f,0f,360f,0f,360f,360f,0f,360f),0,corners,0,4)
  canvas.drawBitmap(face,matrix,Paint(Paint.ANTI_ALIAS_FLAG)); face.recycle(); return out
 }
}
