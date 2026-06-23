package com.example.diplom

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.channels.FileChannel

class SignClassifier(context: Context) {

    private val interpreter: Interpreter

    private val labels = listOf(
        "A","B","C","CH","D","E","EH","F","G","JJ",
        "Hard sign","I","JA","K","L","M","N","O","P","PRo",
        "R","S","Sh","Shh","Soft sign","T","U","V","Y",
        "JU","Z","Zh","KH"
    )

    private val labelToRussian = mapOf(
        "A" to "А", "B" to "Б", "V" to "В", "G" to "Г", "D" to "Д",
        "E" to "Е", "JO" to "Ё", "Zh" to "Ж", "Z" to "З", "I" to "И",
        "JJ" to "Й", "K" to "К", "L" to "Л", "M" to "М", "N" to "Н",
        "O" to "О", "P" to "П", "R" to "Р", "S" to "С", "T" to "Т",
        "U" to "У", "F" to "Ф", "KH" to "Х", "C" to "Ц", "CH" to "Ч",
        "Sh" to "Ш", "Shh" to "Щ", "Hard sign" to "Ъ", "Y" to "Ы",
        "Soft sign" to "Ь", "EH" to "Э", "JU" to "Ю", "JA" to "Я",
        "PRo" to "  "
    )

    init {
        val fileDescriptor = context.assets.openFd("best3.tflite")
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val model = fileChannel.map(
            FileChannel.MapMode.READ_ONLY,
            fileDescriptor.startOffset,
            fileDescriptor.declaredLength
        )

        interpreter = Interpreter(model)
    }

    fun classify(bitmap: Bitmap): String {
        val resized = Bitmap.createScaledBitmap(bitmap, 224, 224, true)
        val input = Array(1) { Array(224) { Array(224) { FloatArray(3) } } }

        for (y in 0 until 224) {
            for (x in 0 until 224) {
                val px = resized.getPixel(x, y)
                // Нормализация пикселей
                input[0][y][x][0] = Color.red(px) / 255f
                input[0][y][x][1] = Color.green(px) / 255f
                input[0][y][x][2] = Color.blue(px) / 255f
            }
        }

        val output = Array(1) { FloatArray(labels.size) }
        interpreter.run(input, output)

        val maxIndex = output[0].indices.maxByOrNull { output[0][it] } ?: 0
        val englishLabel = labels[maxIndex]
        return labelToRussian[englishLabel] ?: englishLabel
    }
}