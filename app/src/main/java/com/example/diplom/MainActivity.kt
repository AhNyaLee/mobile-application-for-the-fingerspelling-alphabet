package com.example.diplom

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap as AndroidBitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ImageFormat
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.YuvImage
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.Executors

// ──────────────────────────────── КОНСТАНТЫ ────────────────────────────────

object Destinations {
    const val HOME_SCREEN = "home"
    const val CAMERA_SCREEN = "camera"
}

object StoragePaths {
    const val BUCKET_NAME = "dactyl_dataset"
    const val SCREENSHOTS_FOLDER = "screenshots"
    const val VIDEOS_FOLDER = "videos"
}

data class UsageStep(val number: Int, val description: String)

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
            Text("Что такое дактильная азбука?", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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
            Spacer(Modifier.weight(1f))
            Icon(Icons.Filled.ArrowForwardIos, null)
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

    var result by remember { mutableStateOf<HandLandmarkerResult?>(null) }
    val hasHand by derivedStateOf { result?.landmarks()?.isNotEmpty() == true }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val handLandmarker = remember {
        HandLandmarker.createFromOptions(
            context,
            HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(BaseOptions.builder().setDelegate(Delegate.CPU).setModelAssetPath("hand_landmarker.task").build())
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumHands(1)
                .setMinHandDetectionConfidence(0.5f)
                .setMinHandPresenceConfidence(0.5f)
                .setResultListener { res, _ -> result = res }
                .setErrorListener { Log.e("MP", it.message ?: "") }
                .build()
        )
    }

    val videoCapture = remember {
        val recorder = Recorder.Builder()
            .setQualitySelector(QualitySelector.from(Quality.HD))
            .build()
        VideoCapture.withOutput(recorder)
    }

    var currentRecording by remember { mutableStateOf<Recording?>(null) }

    // Храним последний результат анализа для использования в скриншоте
    var lastAnalysisResult by remember { mutableStateOf<HandLandmarkerResult?>(null) }

    LaunchedEffect(cameraSelector) {
        val cameraProvider = ProcessCameraProvider.getInstance(context).get()
        cameraProvider.unbindAll()

        val preview = Preview.Builder()
            .setTargetRotation(previewView.display.rotation)
            .build()
            .apply { setSurfaceProvider(previewView.surfaceProvider) }

        val imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setTargetRotation(previewView.display.rotation)
            .build()
            .also {
                it.setAnalyzer(Executors.newSingleThreadExecutor()) { proxy ->
                    handLandmarker.detectAsync(proxy.toMPImage(), proxy.imageInfo.timestamp)
                    proxy.close()
                }
            }

        cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageAnalysis, videoCapture)
    }

    // Обновляем lastAnalysisResult каждый раз, когда приходит новый результат
    LaunchedEffect(result) {
        lastAnalysisResult = result
    }

    var showMenu by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        AndroidView({ previewView }, Modifier.fillMaxSize())

        Canvas(Modifier.fillMaxSize()) {
            result?.let { drawPerfectHand(it, size.width, size.height, isFrontCamera) }
        }

        IconButton(onClick = { navController.popBackStack() }, Modifier.align(Alignment.TopStart).padding(16.dp)) {
            Icon(Icons.Filled.ArrowBack, "Назад", tint = Color.White, modifier = Modifier.size(32.dp))
        }

        IconButton(onClick = {
            cameraSelector = if (isFrontCamera) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
        }, Modifier.align(Alignment.TopEnd).padding(16.dp)) {
            Icon(Icons.Filled.FlipCameraAndroid, "Переключить камеру", tint = Color.White, modifier = Modifier.size(32.dp))
        }

        Text(
            text = if (hasHand) "Рука обнаружена" else "Покажите руку",
            color = if (hasHand) Color(0xFF4CAF50) else Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 100.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .padding(horizontal = 32.dp, vertical = 16.dp)
        )

        IconButton(
            onClick = { showMenu = !showMenu },
            modifier = Modifier.align(Alignment.BottomCenter)
                .padding(32.dp)
                .size(64.dp)
                .background(Color(0xFF6C63FF), CircleShape)
        ) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Меню", tint = Color.White, modifier = Modifier.size(40.dp))
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            modifier = Modifier.background(Color(0xFF2D2D2D))
        ) {
            DropdownMenuItem(
                text = { Text("Сделать скриншот экрана с жестом") },
                onClick = {
                    showMenu = false
                    captureScreenshotWithSkeleton(context, lastAnalysisResult, previewView, scope, isFrontCamera)
                },
                leadingIcon = { Icon(Icons.Filled.PhotoCamera, null, tint = Color.White) }
            )
            DropdownMenuItem(
                text = { Text("Записать видео экрана с жестом (10 сек)") },
                onClick = {
                    showMenu = false
                    toggleVideoRecording(context, videoCapture, scope, currentRecording) { currentRecording = it }
                },
                leadingIcon = { Icon(Icons.Filled.Videocam, null, tint = Color.White) }
            )
        }
    }
}

// ──────────────────────────────── СКРИНШОТ С РУКОЙ И СКЕЛЕТОМ ────────────────────────────────

private fun captureScreenshotWithSkeleton(
    context: Context,
    analysisResult: HandLandmarkerResult?,
    previewView: PreviewView,
    scope: CoroutineScope,
    isFrontCamera: Boolean
) {
    Log.d("ЛОГ", "Скриншот: начало захвата с наложением скелета")

    val rawBitmap = previewView.bitmap ?: run {
        Log.d("ЛОГ", "Скриншот: raw bitmap == null — камера не готова")
        Toast.makeText(context, "Камера ещё не готова, подождите", Toast.LENGTH_SHORT).show()
        return
    }

    Log.d("ЛОГ", "Скриншот: raw bitmap получен, размер = ${rawBitmap.width}x${rawBitmap.height}")

    // Копируем bitmap, чтобы можно было рисовать
    val mutableBitmap = rawBitmap.copy(AndroidBitmap.Config.ARGB_8888, true)

    // Если есть результат анализа — рисуем скелет на bitmap
    analysisResult?.let { result ->
        if (result.landmarks().isNotEmpty()) {
            Log.d("ЛОГ", "Скриншот: найден результат анализа — рисуем скелет на bitmap")
            drawHandOnBitmap(mutableBitmap, result, isFrontCamera)
        } else {
            Log.d("ЛОГ", "Скриншот: рука не обнаружена в текущем кадре")
        }
    } ?: run {
        Log.d("ЛОГ", "Скриншот: анализ ещё не готов (result == null)")
    }

    scope.launch {
        val baos = ByteArrayOutputStream()
        mutableBitmap.compress(AndroidBitmap.CompressFormat.JPEG, 90, baos)
        val data = baos.toByteArray()
        baos.close()

        Log.d("ЛОГ", "Скриншот: изображение сжато, размер = ${data.size} байт")

        val userFolder = SupabaseClient.getUserFolder(context)
        val fileName = "screenshots/${System.currentTimeMillis()}.jpg"
        val fullPath = "$userFolder/$fileName"

        Log.d("ЛОГ", "Скриншот: путь загрузки = $fullPath")

        try {
            SupabaseClient.client.storage.from("dactyl_dataset").upload(
                path = fullPath,
                data = data,
                upsert = false
            )
            Log.d("ЛОГ", "Скриншот: УСПЕШНО ЗАГРУЖЕН на Supabase!")
            Toast.makeText(context, "Фото руки со скелетом загружено!", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Log.e("ЛОГ", "Скриншот: ОШИБКА загрузки: ${e.message}", e)
            Toast.makeText(context, "Ошибка загрузки фото: ${e.message}", Toast.LENGTH_LONG).show()
        }

        // Освобождаем память
        mutableBitmap.recycle()
    }
}

// ──────────────────────────────── РИСОВАНИЕ СКЕЛЕТА НА BITMAP ────────────────────────────────

private fun drawHandOnBitmap(bitmap: AndroidBitmap, result: HandLandmarkerResult, isFrontCamera: Boolean) {
    val canvas = Canvas(bitmap)
    val width = bitmap.width.toFloat()
    val height = bitmap.height.toFloat()

    val connections = listOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 4,
        0 to 5, 5 to 6, 6 to 7, 7 to 8,
        0 to 9, 9 to 10, 10 to 11, 11 to 12,
        0 to 13, 13 to 14, 14 to 15, 15 to 16,
        0 to 17, 17 to 18, 18 to 19, 19 to 20,
        5 to 9, 9 to 13, 13 to 17
    )

    val linePaint = Paint().apply {
        color = AndroidColor.WHITE
        strokeWidth = 14f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    val circleStrokePaint = Paint().apply {
        color = AndroidColor.BLACK
        strokeWidth = 6f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    val circleFillPaint = Paint().apply {
        color = AndroidColor.CYAN
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    result.landmarks().forEach { landmarks ->
        val getX = { x: Float -> if (isFrontCamera) (1f - x) * width else x * width }
        val getY = { y: Float -> y * height }

        connections.forEach { (a, b) ->
            val p1 = landmarks[a]
            val p2 = landmarks[b]
            canvas.drawLine(getX(p1.x()), getY(p1.y()), getX(p2.x()), getY(p2.y()), linePaint)
        }

        landmarks.forEach { lm ->
            val x = getX(lm.x())
            val y = getY(lm.y())
            canvas.drawCircle(x, y, 23f, circleStrokePaint)
            canvas.drawCircle(x, y, 20f, circleFillPaint)
        }
    }
}

// ──────────────────────────────── ЗАПИСЬ ВИДЕО (ПОКА БЕЗ ИЗМЕНЕНИЙ) ────────────────────────────────

private fun toggleVideoRecording(
    context: Context,
    videoCapture: VideoCapture<Recorder>,
    scope: CoroutineScope,
    currentRecording: Recording?,
    onRecordingChange: (Recording?) -> Unit
) {
    Log.d("ЛОГ", "Видео: начало")

    if (currentRecording != null) {
        currentRecording.stop()
        onRecordingChange(null)
        Log.d("ЛОГ", "Видео: остановлено вручную")
        return
    }

    val file = File(context.externalCacheDir, "gesture_${System.currentTimeMillis()}.mp4")
    val outputOptions = FileOutputOptions.Builder(file).build()

    Log.d("ЛОГ", "Видео: файл = ${file.absolutePath}")

    val recording = videoCapture.output
        .prepareRecording(context, outputOptions)
        .start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    Log.d("ЛОГ", "Видео: запись началась")
                    Toast.makeText(context, "Запись началась (10 сек)", Toast.LENGTH_SHORT).show()
                }
                is VideoRecordEvent.Finalize -> {
                    if (!event.hasError()) {
                        Log.d("ЛОГ", "Видео: запись завершена успешно")
                        scope.launch {
                            uploadVideoToSupabase(file, context)
                        }
                    } else {
                        Log.e("ЛОГ", "Видео: ошибка записи: ${event.error}")
                        Toast.makeText(context, "Ошибка записи видео", Toast.LENGTH_LONG).show()
                    }
                    onRecordingChange(null)
                }
            }
        }

    onRecordingChange(recording)

    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
        recording.stop()
        Log.d("ЛОГ", "Видео: автоостановка через 10 секунд")
    }, 10000)
}

private suspend fun uploadVideoToSupabase(file: File, context: Context) {
    Log.d("ЛОГ", "Видео загрузка: начало")

    val data = file.readBytes()
    Log.d("ЛОГ", "Видео загрузка: файл прочитан, размер = ${data.size} байт")

    val userFolder = SupabaseClient.getUserFolder(context)
    val fileName = "videos/${file.name}"
    val fullPath = "$userFolder/$fileName"

    Log.d("ЛОГ", "Видео загрузка: путь = $fullPath")

    try {
        SupabaseClient.client.storage.from("dactyl_dataset").upload(
            path = fullPath,
            data = data,
            upsert = false
        )
        Log.d("ЛОГ", "Видео загрузка: УСПЕШНО ЗАГРУЖЕНО!")
        Toast.makeText(context, "Видео с жестом и скелетом загружено!", Toast.LENGTH_LONG).show()
        file.delete()
    } catch (e: Exception) {
        Log.e("ЛОГ", "Видео загрузка: ОШИБКА: ${e.message}", e)
        Toast.makeText(context, "Ошибка загрузки видео: ${e.message}", Toast.LENGTH_LONG).show()
    }
}

// ──────────────────────────────── ОСТАЛЬНЫЕ ФУНКЦИИ ────────────────────────────────

fun openWebPage(context: Context, url: String) {
    val webpage: Uri = Uri.parse(url)
    val intent = Intent(Intent.ACTION_VIEW, webpage)
    if (intent.resolveActivity(context.packageManager) != null) {
        context.startActivity(intent)
    }
}

fun DrawScope.drawPerfectHand(
    result: HandLandmarkerResult,
    viewWidth: Float,
    viewHeight: Float,
    isFrontCamera: Boolean
) {
    if (result.landmarks().isEmpty()) return

    val connections = listOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 4,
        0 to 5, 5 to 6, 6 to 7, 7 to 8,
        0 to 9, 9 to 10, 10 to 11, 11 to 12,
        0 to 13, 13 to 14, 14 to 15, 15 to 16,
        0 to 17, 17 to 18, 18 to 19, 19 to 20,
        5 to 9, 9 to 13, 13 to 17
    )

    result.landmarks().forEach { landmarks ->
        val getX = { x: Float -> if (isFrontCamera) (1f - x) * viewWidth else x * viewWidth }
        val getY = { y: Float -> y * viewHeight }

        connections.forEach { (a, b) ->
            val p1 = landmarks[a]
            val p2 = landmarks[b]
            drawLine(Color.White, Offset(getX(p1.x()), getY(p1.y())), Offset(getX(p2.x()), getY(p2.y())), strokeWidth = 14f)
        }

        landmarks.forEach { lm ->
            val x = getX(lm.x())
            val y = getY(lm.y())
            drawCircle(Color.Black, radius = 23f, center = Offset(x, y), style = Stroke(6f))
            drawCircle(Color.Cyan, radius = 20f, center = Offset(x, y))
        }
    }
}

@SuppressLint("UnsafeOptInUsageError")
private fun ImageProxy.toMPImage(): MPImage {
    val bitmap = toBitmapRotated()
    return BitmapImageBuilder(bitmap).build()
}

private fun ImageProxy.toBitmapRotated(): AndroidBitmap {
    val sourceBitmap = toBitmapFixed()
    if (this.imageInfo.rotationDegrees == 0) return sourceBitmap

    val matrix = android.graphics.Matrix().apply {
        postRotate(this@toBitmapRotated.imageInfo.rotationDegrees.toFloat())
    }
    return AndroidBitmap.createBitmap(sourceBitmap, 0, 0, sourceBitmap.width, sourceBitmap.height, matrix, true).also {
        sourceBitmap.recycle()
    }
}

private fun ImageProxy.toBitmapFixed(): AndroidBitmap {
    val yBuffer = planes[0].buffer
    val uBuffer = planes[1].buffer
    val vBuffer = planes[2].buffer

    val ySize = yBuffer.remaining()
    val uSize = uBuffer.remaining()
    val vSize = vBuffer.remaining()

    val nv21 = ByteArray(ySize + uSize + vSize)
    yBuffer.get(nv21, 0, ySize)
    vBuffer.get(nv21, ySize, vSize)
    uBuffer.get(nv21, ySize + vSize, uSize)

    val yuvImage = YuvImage(nv21, ImageFormat.NV21, width, height, null)
    val out = ByteArrayOutputStream()
    yuvImage.compressToJpeg(Rect(0, 0, width, height), 100, out)
    val imageBytes = out.toByteArray()
    return android.graphics.BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
}