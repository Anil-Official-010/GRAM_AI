package com.gramai.app.utils

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfReader
import com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor
import java.io.InputStream

class MediaScanner(private val context: Context) {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    fun scanImage(uri: Uri, onResult: (String) -> Unit, onError: (Exception) -> Unit) {
        try {
            val image = InputImage.fromFilePath(context, uri)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    onResult(visionText.text)
                }
                .addOnFailureListener { e ->
                    onError(e)
                }
        } catch (e: Exception) {
            onError(e)
        }
    }

    fun scanPdf(uri: Uri, onResult: (String) -> Unit, onError: (Exception) -> Unit) {
        try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            if (inputStream == null) {
                onError(Exception("Could not open PDF file"))
                return
            }
            val reader = PdfReader(inputStream)
            val pdfDoc = PdfDocument(reader)
            val textBuilder = java.lang.StringBuilder()

            for (i in 1..pdfDoc.numberOfPages) {
                val page = pdfDoc.getPage(i)
                textBuilder.append(PdfTextExtractor.getTextFromPage(page))
                textBuilder.append("\n")
            }
            pdfDoc.close()
            onResult(textBuilder.toString())
        } catch (e: Exception) {
            onError(e)
        }
    }
}
