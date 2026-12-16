package com.cubeguide.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cubeguide.camera.CameraPreview
import com.cubeguide.vision.*
import kotlinx.coroutines.*

/** One camera/gallery lifecycle and capture gate for all regular cube sizes. */
@Composable internal fun FaceScanner(gridSize: Int, onCapture: (Detection) -> String?) {
 val context=LocalContext.current
 val lifecycle=LocalLifecycleOwner.current
 val scope=rememberCoroutineScope()
 val feedback=rememberTouchFeedback()
 var permission by remember { mutableStateOf(false) }
 var aligned by rememberSaveable { mutableStateOf(false) }
 var torch by remember { mutableStateOf(false) }
 var flash by remember { mutableStateOf(false) }
 var importing by remember { mutableStateOf(false) }
 var loading by remember { mutableStateOf(false) }
 var photo by remember { mutableStateOf<Bitmap?>(null) }
 var detected by remember { mutableStateOf<Detection?>(null) }
 var message by remember { mutableStateOf("") }
 var progress by remember { mutableFloatStateOf(0f) }
 val gate=remember(gridSize,aligned,importing) { LiveFaceCapture(gridSize*gridSize) }
 val callback by rememberUpdatedState(onCapture)
 val request=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permission=it }
 DisposableEffect(lifecycle,context) {
  fun refresh() { permission=ContextCompat.checkSelfPermission(context,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED }
  refresh()
  val observer=LifecycleEventObserver { _,event -> if(event==Lifecycle.Event.ON_RESUME) refresh() }
  lifecycle.lifecycle.addObserver(observer)
  onDispose { lifecycle.lifecycle.removeObserver(observer) }
 }
 fun capture(value:Detection) {
  val error=callback(value)
  gate.captured(value.samples);progress=0f;detected=null
  message=error ?: "Face captured. Rotate to a different face."
  if(error==null) {
   feedback()
   if(importing) { photo=null;importing=false }
  }
 }
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
  if(uri==null) importing=false else scope.launch {
   loading=true
   try {
    photo=withContext(Dispatchers.IO) { decodeScanPhoto(context,uri) }
   } catch(cancelled:CancellationException) { throw cancelled }
   catch(error:Exception) { message=error.message ?: "Couldn't open this photo. Try another image." }
   finally { loading=false }
  }
 }
 DisposableEffect(photo) { val current=photo;onDispose { current?.recycle() } }
 LaunchedEffect(photo,aligned) {
  val bitmap=photo ?: return@LaunchedEffect
  loading=true;detected=null
  try {
   // A private copy keeps native analysis safe if the user closes the photo.
   val copy=bitmap.copy(Bitmap.Config.ARGB_8888,false)
   val value=try { withContext(Dispatchers.Default) {
     check(org.opencv.android.OpenCVLoader.initLocal()) { "Image processing unavailable. Enter colors manually from Solve." }
     FaceDetector(gridSize).detect(copy,aligned)
   } } finally { copy.recycle() }
   detected=value;message=if(value.samples.size==gridSize*gridSize) "Check the grid and colors, then add this face." else value.message
  } catch(cancelled:CancellationException) { throw cancelled }
  catch(error:Exception) { message=error.message ?: "Couldn't analyze this photo." }
  finally { loading=false }
 }
 Column {
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
   FilterChip(selected=!aligned,onClick={aligned=false;detected=null;progress=0f},label={Text("Auto detect")},enabled=!loading)
   FilterChip(selected=aligned,onClick={aligned=true;detected=null;progress=0f},label={Text("Align grid")},enabled=!loading)
  }
  Text(if(aligned) "Fit the face exactly inside the grid. Tap to capture." else if(importing) "Check the detected face, or try Align grid for a centered photo." else "Hold one face steady. Capture is automatic when ready.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Spacer(Modifier.height(12.dp))
  Box(Modifier.fillMaxWidth().height(310.dp).clip(RoundedCornerShape(24.dp)).background(Color.Black),contentAlignment=Alignment.Center) {
   when {
    importing -> {
     photo?.let { Image(it.asImageBitmap(),"Selected cube face",Modifier.fillMaxSize(),contentScale=androidx.compose.ui.layout.ContentScale.Fit) }
     if(loading) CircularProgressIndicator()
    }
    permission -> CameraPreview(Modifier.fillMaxSize(),onDetection={ value ->
     detected=value
     if(aligned) { progress=0f;message=value.message }
     else {
      progress=gate.accept(value,android.os.SystemClock.elapsedRealtime())
      if(!gate.waitingForNextFace) message=value.message
      if(progress>=1f) capture(value.copy(samples=gate.stableSamples))
     }
    },torch=torch,onFlashAvailable={flash=it},gridSize=gridSize,aligned=aligned)
    else -> Column(Modifier.padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally) {
     Icon(Icons.Rounded.PhotoCamera,null,Modifier.size(36.dp),tint=Color.White)
     Spacer(Modifier.height(12.dp))
     Text("Allow the camera to scan your cube, or choose a photo below.",color=Color.White)
     Spacer(Modifier.height(16.dp))
     Button(onClick={request.launch(Manifest.permission.CAMERA)}) { Text("Allow camera") }
    }
   }
   if((permission&&!importing) || photo!=null) Canvas(Modifier.fillMaxSize()) {
    val ratio=if(importing) photo?.let { it.width.toFloat()/it.height } ?: .75f else detected?.aspectRatio ?: .75f
    val width=minOf(size.width,size.height*ratio);val height=width/ratio
    val left=(size.width-width)/2;val top=(size.height-height)/2
    val points=detected?.corners.orEmpty()
    val edge=minOf(width,height)*.7f
    val rect=if(points.size==4) points.map { Offset(left+it.first*width,top+it.second*height) }
     else listOf(Offset(left+(width-edge)/2,top+(height-edge)/2),Offset(left+(width+edge)/2,top+(height-edge)/2),Offset(left+(width+edge)/2,top+(height+edge)/2),Offset(left+(width-edge)/2,top+(height+edge)/2))
    val path=Path().apply { moveTo(rect[0].x,rect[0].y);rect.drop(1).forEach { lineTo(it.x,it.y) };close() }
    drawPath(path,Color.White.copy(alpha=.85f),style=Stroke(2.dp.toPx()))
    if(aligned) for(i in 1 until gridSize) {
     val t=i.toFloat()/gridSize
     drawLine(Color.White.copy(alpha=.5f),rect[0]+(rect[1]-rect[0])*t,rect[3]+(rect[2]-rect[3])*t,1.dp.toPx())
     drawLine(Color.White.copy(alpha=.5f),rect[0]+(rect[3]-rect[0])*t,rect[1]+(rect[2]-rect[1])*t,1.dp.toPx())
    }
   }
  }
  Spacer(Modifier.height(12.dp))
  if(!aligned&&!importing) LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth())
  Text(message.ifBlank { "Use even light and keep all stickers visible." },Modifier.padding(vertical=12.dp),style=MaterialTheme.typography.bodyMedium)
  RubixPrimaryButton(if(importing) "Add this face" else "Capture face",onClick={detected?.let(::capture)},icon=Icons.Rounded.PhotoCamera,enabled=!loading&&detected?.samples?.size==gridSize*gridSize)
  Spacer(Modifier.height(8.dp))
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
   if(importing) OutlinedButton(onClick={photo=null;detected=null;importing=false;message=""},enabled=!loading,modifier=Modifier.weight(1f)) { Text("Back to camera") }
   else OutlinedButton(onClick={torch=!torch},enabled=permission&&flash,modifier=Modifier.weight(1f)) { Icon(if(torch) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,null);Spacer(Modifier.width(6.dp));Text("Flash") }
   OutlinedButton(onClick={torch=false;photo=null;detected=null;progress=0f;message="";importing=true;picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))},enabled=!loading,modifier=Modifier.weight(1f)) { Icon(Icons.Rounded.PhotoLibrary,null);Spacer(Modifier.width(6.dp));Text("Gallery") }
  }
  Spacer(Modifier.height(12.dp))
 }
}

private fun decodeScanPhoto(context:android.content.Context,uri:android.net.Uri):Bitmap {
 if(android.os.Build.VERSION.SDK_INT>=28) return android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(context.contentResolver,uri)) { decoder,info,_ ->
  decoder.allocator=android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
  val scale=minOf(1f,1280f/maxOf(info.size.width,info.size.height))
  decoder.setTargetSize((info.size.width*scale).toInt().coerceAtLeast(1),(info.size.height*scale).toInt().coerceAtLeast(1))
 }
 val bounds=android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds=true }
 context.contentResolver.openInputStream(uri).use { android.graphics.BitmapFactory.decodeStream(it,null,bounds) }
 val options=android.graphics.BitmapFactory.Options().apply { while(maxOf(bounds.outWidth,bounds.outHeight)/inSampleSize>1280) inSampleSize*=2 }
 val original=context.contentResolver.openInputStream(uri).use { android.graphics.BitmapFactory.decodeStream(it,null,options) } ?: error("Couldn't open this photo.")
 try {
  val exif=context.contentResolver.openInputStream(uri).use { it?.let { stream -> androidx.exifinterface.media.ExifInterface(stream) } }
  val matrix=android.graphics.Matrix().apply { if(exif?.isFlipped==true) postScale(-1f,1f);postRotate(exif?.rotationDegrees?.toFloat() ?: 0f) }
  return android.graphics.Bitmap.createBitmap(original,0,0,original.width,original.height,matrix,true).also { if(it!==original) original.recycle() }
 } catch(error:Exception) { original.recycle();throw error }
}
