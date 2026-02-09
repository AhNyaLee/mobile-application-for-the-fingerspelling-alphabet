package com.example.diplom

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.util.Size
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.diplom.ui.theme.DiplomTheme
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.Executors

// ──────────────────────────────── КОНСТАНТЫ ────────────────────────────────

object Destinations {
    const val HOME_SCREEN = "home"
    const val CAMERA_SCREEN = "camera"
}

data class UsageStep(val number: Int, val description: String)

val HAND_CONNECTIONS = listOf(
    0 to 1, 1 to 2, 2 to 3, 3 to 4,
    0 to 5, 5 to 6, 6 to 7, 7 to 8,
    0 to 9, 9 to 10, 10 to 11, 11 to 12,
    0 to 13, 13 to 14, 14 to 15, 15 to 16,
    0 to 17, 17 to 18, 18 to 19, 19 to 20,
    5 to 9, 9 to 13, 13 to 17
)

// ──────────────────────────────── MAIN ACTIVITY ────────────────────────────────

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DiplomTheme {
                MainApp()
            }
        }
    }
}

@Composable
fun MainApp() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Destinations.HOME_SCREEN) {
        composable(Destinations.HOME_SCREEN) { DactylRecognitionScreen(navController) }
        composable(Destinations.CAMERA_SCREEN) { CameraRecognitionScreen(navController) }
    }
}

// ──────────────────────────────── СТАРТОВЫЙ ЭКРАН ────────────────────────────────

@Composable
fun DactylRecognitionScreen(navController: NavController) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) navController.navigate(Destinations.CAMERA_SCREEN)
    }

    Column(
        modifier = Modifier.fillMaxSize()
            .background(Color(0xFFF0F0FF))
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(0.5f))

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 32.dp)) {
            Box(Modifier.size(96.dp).clip(CircleShape).background(Color(0xFF6C63FF)), Alignment.Center) {
                Icon(Icons.Filled.WavingHand, null, tint = Color.White, modifier = Modifier.size(56.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text("Распознавание дактильной азбуки", fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("Изучайте и практикуйте русскую\nдактильную азбуку с ИИ", fontSize = 16.sp, color = Color.Gray, textAlign = TextAlign.Center)
        }

        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(Color.White)) {
            Column(Modifier.padding(20.dp)) {
                Text("Как использовать:", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(16.dp))
                listOf(
                    UsageStep(1, "Нажмите «Начать распознавание»"),
                    UsageStep(2, "Разрешите доступ к камере"),
                    UsageStep(3, "Покажите жест дактильной азбуки"),
                    UsageStep(4, "Увидите распознанную букву")
                ).forEachIndexed { i, step ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFF6C63FF)), Alignment.Center) {
                            Text(step.number.toString(), color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(16.dp))
                        Text(step.description, fontSize = 16.sp)
                    }
                    if (i < 3) Spacer(Modifier.height(16.dp))
                }
            }
        }

        Spacer(Modifier.weight(0.5f))

        OutlinedButton(
            onClick = { openWebPage(context, "http://www.nisor.ru/french/culture/1.html") },
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(2.dp, Color(0xFF6C63FF)),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF6C63FF))
        ) {
            Icon(Icons.Filled.Info, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Что такое дактильная азбука?", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    navController.navigate(Destinations.CAMERA_SCREEN)
                } else {
                    launcher.launch(Manifest.permission.CAMERA)
                }
            },
            modifier = Modifier.fillMaxWidth().height(64.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C63FF)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Filled.CameraAlt, null)
            Spacer(Modifier.width(12.dp))
            Text("Начать распознавание", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))
    }
}

// ──────────────────────────────── ЭКРАН КАМЕРЫ ────────────────────────────────

@Composable
fun CameraRecognitionScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var cameraSelector by remember { mutableStateOf(CameraSelector.DEFAULT_BACK_CAMERA) }
    val isFrontCamera by derivedStateOf { cameraSelector == CameraSelector.DEFAULT_FRONT_CAMERA }

    var resultState by remember { mutableStateOf<HandLandmarkerResult?>(null) }
    val hasHand by derivedStateOf { resultState?.landmarks()?.isNotEmpty() == true }

    var lastBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val handLandmarker = remember {
        HandLandmarker.createFromOptions(
            context,
            HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build())
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setResultListener { res, _ -> resultState = res }
                .build()
        )
    }

    val videoCapture = remember {
        val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD)).build()
        VideoCapture.withOutput(recorder)
    }
    var currentRecording by remember { mutableStateOf<Recording?>(null) }

    LaunchedEffect(cameraSelector) {
        val cameraProvider = ProcessCameraProvider.getInstance(context).get()
        cameraProvider.unbindAll()

        val resSelector = ResolutionSelector.Builder()
            .setResolutionStrategy(ResolutionStrategy(Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
            .build()

        val preview = Preview.Builder().setResolutionSelector(resSelector).build().apply { setSurfaceProvider(previewView.surfaceProvider) }

        val imageAnalysis = ImageAnalysis.Builder()
            .setResolutionSelector(resSelector)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
            .also {
                it.setAnalyzer(Executors.newSingleThreadExecutor()) { proxy ->
                    val bitmap = proxy.toBitmap()
                    val rotation = proxy.imageInfo.rotationDegrees
                    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                    val rotatedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)

                    val mpImage = BitmapImageBuilder(rotatedBitmap).build()
                    handLandmarker.detectAsync(mpImage, proxy.imageInfo.timestamp)
                    lastBitmap = rotatedBitmap
                    proxy.close()
                }
            }

        cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageAnalysis, videoCapture)
    }

    var showMenu by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        AndroidView({ previewView }, Modifier.fillMaxSize())

        // ФИНАЛЬНАЯ ОТРИСОВКА С КОРРЕКЦИЕЙ СМЕЩЕНИЯ
        Canvas(Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height

            drawContext.canvas.nativeCanvas.apply {
                resultState?.let { res ->
                    save()

                    // Динамически определяем размеры кадра для точности
                    val vW = lastBitmap?.width?.toFloat() ?: 720f
                    val vH = lastBitmap?.height?.toFloat() ?: 1280f

                    // Математика FILL_CENTER
                    val scale = maxOf(canvasWidth / vW, canvasHeight / vH)
                    val offsetX = (canvasWidth - vW * scale) / 2f
                    val offsetY = (canvasHeight - vH * scale) / 2f

                    translate(offsetX, offsetY)
                    scale(scale, scale)

                    // Рисуем скелет
                    drawHandSkeleton(this, res, vW, vH, isFrontCamera)

                    restore()
                }
            }
        }

        IconButton(onClick = { navController.popBackStack() }, Modifier.align(Alignment.TopStart).padding(16.dp)) {
            Icon(Icons.Filled.ArrowBack, null, tint = Color.White, modifier = Modifier.size(32.dp))
        }

        Text(
            text = if (hasHand) "Рука обнаружена" else "Покажите руку",
            color = if (hasHand) Color(0xFF4CAF50) else Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 80.dp)
                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(12.dp)).padding(12.dp)
        )

        IconButton(
            onClick = { showMenu = !showMenu },
            modifier = Modifier.align(Alignment.BottomCenter).padding(32.dp).size(64.dp).background(Color(0xFF6C63FF), CircleShape)
        ) {
            Icon(Icons.Filled.MoreVert, null, tint = Color.White, modifier = Modifier.size(32.dp))
        }

        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text("Быстрый скриншот") },
                onClick = {
                    showMenu = false
                    captureScreenshotOptimized(context, lastBitmap, resultState, scope, isFrontCamera)
                },
                leadingIcon = { Icon(Icons.Filled.FlashOn, null) }
            )
            DropdownMenuItem(
                text = { Text("Запись видео (10 сек)") },
                onClick = {
                    showMenu = false
                    toggleVideoRecording(context, videoCapture, scope, currentRecording) { currentRecording = it }
                },
                leadingIcon = { Icon(Icons.Filled.Videocam, null) }
            )
        }
    }
}

// ──────────────────────────────── ЕДИНАЯ ФУНКЦИЯ ОТРИСОВКИ ────────────────────────────────

fun drawHandSkeleton(
    canvas: android.graphics.Canvas,
    result: HandLandmarkerResult,
    width: Float,
    height: Float,
    isMirror: Boolean
) {

    val linePaint = Paint().apply {
        color = android.graphics.Color.WHITE
        strokeWidth = 6f
        isAntiAlias = true
        strokeCap = Paint.Cap.ROUND
        setShadowLayer(3f, 0f, 0f, android.graphics.Color.BLACK)
    }
    val dotPaint = Paint().apply {
        color = android.graphics.Color.CYAN
        isAntiAlias = true
    }
    val dotOutlinePaint = Paint().apply {
        color = android.graphics.Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 2f
        isAntiAlias = true
    }

    result.landmarks().forEach { landmarks ->
        val getX = { x: Float ->
            if (isMirror) (1f - x) * width else x * width
        }
        val getY = { y: Float -> y * height }

        HAND_CONNECTIONS.forEach { (a, b) ->
            if (a < landmarks.size && b < landmarks.size) {
                val p1 = landmarks[a]
                val p2 = landmarks[b]
                canvas.drawLine(getX(p1.x()), getY(p1.y()), getX(p2.x()), getY(p2.y()), linePaint)
            }
        }

        landmarks.forEach { pt ->
            val cx = getX(pt.x())
            val cy = getY(pt.y())
            canvas.drawCircle(cx, cy, 8f, dotPaint)
            canvas.drawCircle(cx, cy, 8f, dotOutlinePaint)
        }
    }
}

// ──────────────────────────────── ЛОГИКА ЗАГРУЗКИ ────────────────────────────────

private fun captureScreenshotOptimized(
    context: Context,
    bitmap: Bitmap?,
    result: HandLandmarkerResult?,
    scope: CoroutineScope,
    isMirror: Boolean
) {
    if (bitmap == null || result == null || result.landmarks().isEmpty()) {
        Toast.makeText(context, "Кадр не готов", Toast.LENGTH_SHORT).show()
        return
    }

    scope.launch(Dispatchers.Default) {
        val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = android.graphics.Canvas(mutableBitmap)

        // Для фото isMirror всегда false, так как Bitmap уже корректно повернут анализатором
        drawHandSkeleton(canvas, result, mutableBitmap.width.toFloat(), mutableBitmap.height.toFloat(), false)

        val baos = ByteArrayOutputStream()
        mutableBitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos)
        val data = baos.toByteArray()
        mutableBitmap.recycle()

        withContext(Dispatchers.IO) {
            try {
                val userFolder = SupabaseClient.getUserFolder(context)
                val path = "$userFolder/screenshots/${System.currentTimeMillis()}.jpg"
                SupabaseClient.client.storage.from("dactyl_dataset").upload(path, data)
                withContext(Dispatchers.Main) { Toast.makeText(context, "Отправлено!", Toast.LENGTH_SHORT).show() }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { Log.e("LOG", "Upload failed: ${e.message}") }
            }
        }
    }
}

private fun toggleVideoRecording(context: Context, videoCapture: VideoCapture<Recorder>, scope: CoroutineScope, current: Recording?, onRecord: (Recording?) -> Unit) {
    if (current != null) { current.stop(); onRecord(null); return }

    val file = File(context.externalCacheDir, "${System.currentTimeMillis()}.mp4")
    val recording = videoCapture.output.prepareRecording(context, FileOutputOptions.Builder(file).build())
        .start(ContextCompat.getMainExecutor(context)) { event ->
            if (event is VideoRecordEvent.Finalize && !event.hasError()) {
                scope.launch(Dispatchers.IO) {
                    try {
                        val userFolder = SupabaseClient.getUserFolder(context)
                        SupabaseClient.client.storage.from("dactyl_dataset").upload("$userFolder/videos/${file.name}", file.readBytes())
                        file.delete()
                    } catch (e: Exception) { Log.e("LOG", "Video error: ${e.message}") }
                }
            }
        }
    onRecord(recording)
    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ recording.stop(); onRecord(null) }, 10000)
}

fun openWebPage(context: Context, url: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}