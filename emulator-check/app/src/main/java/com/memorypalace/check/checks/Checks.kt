package com.memorypalace.check.checks

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SAMPLE_RATE = 16_000
private const val RECORD_SECONDS = 3

/** Any HTTP answer proves DNS, TLS and routing work. A 401 is expected: no key is sent. */
suspend fun checkNetwork() = withContext(Dispatchers.IO) {
    try {
        val connection =
            URL("https://api.anthropic.com/v1/models").openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        val started = System.currentTimeMillis()
        val status = connection.responseCode
        connection.disconnect()
        CheckLog.pass("network", "HTTPS answered $status in ${System.currentTimeMillis() - started} ms")
    } catch (e: Exception) {
        CheckLog.fail("network", e.toString())
    }
}

/** Writes a one-page PDF, renders it with PdfRenderer and confirms the page has ink on it. */
suspend fun checkPdf(context: Context): Bitmap? = withContext(Dispatchers.IO) {
    try {
        val file = File(context.cacheDir, "check.pdf")
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        page.canvas.drawText("Memory Palace PDF check", 60f, 120f, Paint().apply { textSize = 32f })
        document.finishPage(page)
        file.outputStream().use(document::writeTo)
        document.close()

        val bitmap = Bitmap.createBitmap(595, 842, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)
        PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use {
            it.openPage(0).use { rendered ->
                rendered.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
        }
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val ink = pixels.count { it != Color.WHITE }
        if (ink > 0) CheckLog.pass("pdf", "page rendered, $ink dark pixels")
        else CheckLog.fail("pdf", "page came out blank")
        bitmap
    } catch (e: Exception) {
        CheckLog.fail("pdf", e.toString())
        null
    }
}

/** Records for a few seconds. Silence is a failure: the emulator may supply an empty microphone. */
@SuppressLint("MissingPermission")
suspend fun checkMicrophone() = withContext(Dispatchers.IO) {
    CheckLog.waiting("mic", "recording $RECORD_SECONDS s, please speak")
    var recorder: AudioRecord? = null
    try {
        val minimum = AudioRecord.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION, SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minimum, 4096))
        recorder.startRecording()
        val buffer = ShortArray(1600)
        var total = 0
        var peak = 0
        while (total < SAMPLE_RATE * RECORD_SECONDS) {
            val read = recorder.read(buffer, 0, buffer.size)
            if (read <= 0) error("AudioRecord.read returned $read")
            for (i in 0 until read) peak = maxOf(peak, abs(buffer[i].toInt()))
            total += read
        }
        if (peak > 500) CheckLog.pass("mic", "peak level $peak of 32767")
        else CheckLog.fail("mic", "only silence, peak level $peak of 32767")
    } catch (e: Exception) {
        CheckLog.fail("mic", e.toString())
    } finally {
        recorder?.release()
    }
}

/** Must be called on the main thread, as SpeechRecognizer requires. */
fun checkSpeech(context: Context) {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
        CheckLog.fail("speech", "no speech recognition service installed")
        return
    }
    CheckLog.waiting("speech", "listening, please say a sentence")
    val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
    recognizer.setRecognitionListener(object : RecognitionListener {
        override fun onResults(results: Bundle) {
            val heard = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            if (heard.isNullOrEmpty()) CheckLog.fail("speech", "empty result")
            else CheckLog.pass("speech", "recognised ${heard.first().length} characters")
            recognizer.destroy()
        }

        override fun onError(error: Int) {
            CheckLog.fail("speech", "SpeechRecognizer error $error")
            recognizer.destroy()
        }

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onPartialResults(partialResults: Bundle?) = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    })
    recognizer.startListening(
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM))
}
