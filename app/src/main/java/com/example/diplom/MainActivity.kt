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
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import java.util.concurrent.Executors

private const val TAG_LOG = "ЛогАзбука"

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

@Composable
fun DactylRecognitionScreen(navController: NavController) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) navController.navigate(Destinations.CAMERA_SCREEN)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFF0F0FF)).padding(horizontal = 24.dp),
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
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(20.dp)) {
                Text("Как использовать:", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(16.dp))
                listOf(
                    UsageStep(1, "Нажмите «Начать распознавание»"),
                    UsageStep(2, "Разрешите доступ к камере"),
                    UsageStep(3, "Покажите руку и удерживайте жест 3 сек."),
                    UsageStep(4, "Текст появится в окне снизу")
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
            shape = RoundedCornerShape(16.dp)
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

@Composable
fun CameraRecognitionScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    var cameraSelector by remember { mutableStateOf(CameraSelector.DEFAULT_BACK_CAMERA) }
    val isFrontCamera by derivedStateOf { cameraSelector == CameraSelector.DEFAULT_FRONT_CAMERA }
    var resultState by remember { mutableStateOf<HandLandmarkerResult?>(null) }
    val hasHand by derivedStateOf { resultState?.landmarks()?.isNotEmpty() == true }
    var lastBitmap by remember { mutableStateOf<Bitmap?>(null) }

    //  накопление текста
    var recognizedText by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    //  3-х секундная задержка
    var currentCandidate by remember { mutableStateOf("") }
    var candidateStartTime by remember { mutableLongStateOf(0L) }
    var analysisProgress by remember { mutableFloatStateOf(0f) }

    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

    val handLandmarker = remember {
        try {
            HandLandmarker.createFromOptions(context, HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build())
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setResultListener { res, _ -> resultState = res }
                .build())
        } catch (e: Exception) { Log.e(TAG_LOG, "E HandLandmarker: ${e.message}"); null }
    }

    // Инициализация классификатора
    val gestureClassifier = remember {
        try { SignClassifier(context) } catch (e: Exception) { Log.e(TAG_LOG, "Error SignClassifier: ${e.message}"); null }
    }

    LaunchedEffect(cameraSelector) {
        val cameraProvider = ProcessCameraProvider.getInstance(context).get()
        cameraProvider.unbindAll()
        val resSelector = ResolutionSelector.Builder()
            .setResolutionStrategy(ResolutionStrategy(Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)).build()

        val preview = Preview.Builder().setResolutionSelector(resSelector).build().apply { setSurfaceProvider(previewView.surfaceProvider) }
        val imageAnalysis = ImageAnalysis.Builder()
            .setResolutionSelector(resSelector)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888).build()
            .also { analysis ->
                analysis.setAnalyzer(cameraExecutor) { proxy ->
                    try {
                        val bitmap = proxy.toBitmap()
                        val matrix = Matrix().apply { postRotate(proxy.imageInfo.rotationDegrees.toFloat()) }
                        val rotatedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)

                        handLandmarker?.detectAsync(BitmapImageBuilder(rotatedBitmap).build(), proxy.imageInfo.timestamp)

                        if (hasHand && gestureClassifier != null && resultState != null) {
                            val skeletonBmp = createSkeletonBitmap(resultState!!, rotatedBitmap.width, rotatedBitmap.height, isFrontCamera)
                            val char = gestureClassifier.classify(skeletonBmp)

                            val currentTime = System.currentTimeMillis()
                            if (char.isNotEmpty()) {
                                if (char != currentCandidate) {
                                    currentCandidate = char
                                    candidateStartTime = currentTime
                                } else {
                                    val elapsed = currentTime - candidateStartTime
                                    analysisProgress = (elapsed / 2000f).coerceIn(0f, 1f)

                                    if (elapsed >= 2000L) {
                                        if (recognizedText.isEmpty() || recognizedText.last().toString() != char) {
                                            recognizedText += char
                                        }
                                        candidateStartTime = currentTime // Сброс таймера после успеха
                                    }
                                }
                            } else {
                                currentCandidate = ""
                                analysisProgress = 0f
                            }
                            skeletonBmp.recycle()
                        } else {
                            currentCandidate = ""
                            analysisProgress = 0f
                        }

                        lastBitmap = rotatedBitmap
                        bitmap.recycle()
                    } catch (e: Exception) { Log.e(TAG_LOG, "Analyzer error: ${e.message}") }
                    finally { proxy.close() }
                }
            }
        cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageAnalysis)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        // Отрисовка скелета на экране
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawContext.canvas.nativeCanvas.apply {
                resultState?.let { res ->
                    save()
                    val vW = lastBitmap?.width?.toFloat() ?: 720f
                    val vH = lastBitmap?.height?.toFloat() ?: 1280f
                    val scale = maxOf(size.width / vW, size.height / vH)
                    translate((size.width - vW * scale) / 2f, (size.height - vH * scale) / 2f)
                    scale(scale, scale)
                    drawHandSkeleton(this, res, vW, vH, isFrontCamera)
                    restore()
                }
            }
        }

        // Интерфейс управления
        IconButton(onClick = { navController.popBackStack() }, modifier = Modifier.align(Alignment.TopStart).padding(48.dp)) {
            Icon(Icons.Filled.ArrowBack, null, tint = Color.White, modifier = Modifier.size(32.dp))
        }
        IconButton(onClick = { cameraSelector = if (isFrontCamera) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA }, modifier = Modifier.align(Alignment.TopEnd).padding(48.dp)) {
            Icon(Icons.Filled.FlipCameraAndroid, null, tint = Color.White, modifier = Modifier.size(32.dp))
        }

        // Индикатор процесса распознавания
        if (currentCandidate.isNotEmpty()) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(bottom = 200.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(color = Color.Black.copy(alpha = 0.6f), shape = RoundedCornerShape(16.dp)) {
                    Text(
                        "Жест: $currentCandidate",
                        color = Color.Yellow,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { analysisProgress },
                    modifier = Modifier.width(180.dp).height(10.dp).clip(RoundedCornerShape(5.dp)),
                    color = Color(0xFF4CAF50),
                    trackColor = Color.White.copy(alpha = 0.3f)
                )
            }
        }

        // Текстовое окно
        Box(
            modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp)
                .fillMaxWidth().height(180.dp).background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(24.dp)).padding(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = recognizedText.ifEmpty { "Удерживайте жест 3 секунды..." },
                    color = if (recognizedText.isEmpty()) Color.Gray else Color.White,
                    fontSize = 22.sp,
                    modifier = Modifier.weight(1f).verticalScroll(scrollState)
                )
                Column {
                    IconButton(onClick = { recognizedText = "" }, modifier = Modifier.background(Color.White.copy(alpha = 0.1f), CircleShape)) {
                        Icon(Icons.Filled.Delete, null, tint = Color.White)
                    }
                    Spacer(Modifier.height(8.dp))
                    IconButton(onClick = { recognizedText += " " }, modifier = Modifier.background(Color.White.copy(alpha = 0.1f), CircleShape)) {
                        Icon(Icons.Filled.SpaceBar, null, tint = Color.White)
                    }
                }
            }
        }
    }
}

fun drawHandSkeleton(canvas: android.graphics.Canvas, result: HandLandmarkerResult, width: Float, height: Float, isMirror: Boolean) {
    val linePaint = Paint().apply {
        color = android.graphics.Color.WHITE
        strokeWidth = 6f
        isAntiAlias = true
        strokeCap = Paint.Cap.ROUND
        setShadowLayer(3f, 0f, 0f, android.graphics.Color.BLACK) // Тень для линий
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
        val getX = { x: Float -> if (isMirror) (1f - x) * width else x * width }
        val getY = { y: Float -> y * height }

        HAND_CONNECTIONS.forEach { (a, b) ->
            if (a < landmarks.size && b < landmarks.size) {
                canvas.drawLine(getX(landmarks[a].x()), getY(landmarks[a].y()), getX(landmarks[b].x()), getY(landmarks[b].y()), linePaint)
            }
        }
        landmarks.forEach { pt ->
            val cx = getX(pt.x())
            val cy = getY(pt.y())
            canvas.drawCircle(cx, cy, 8f, dotPaint)
            canvas.drawCircle(cx, cy, 8f, dotOutlinePaint) // Черный контур
        }
    }
}

fun createSkeletonBitmap(result: HandLandmarkerResult, width: Int, height: Int, isMirror: Boolean): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.BLACK)
    drawHandSkeleton(canvas, result, width.toFloat(), height.toFloat(), isMirror)
    return bitmap
}

fun openWebPage(context: Context, url: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}