package com.gramai.app

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.util.Scanner

class ScamDetector(private val context: Context) {
    private var interpreter: Interpreter? = null
    private val vocab = mutableMapOf<String, Int>()

    init {
        try {
            interpreter = Interpreter(loadModelFile())
            loadVocab()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadModelFile(): MappedByteBuffer {
        val fileDescriptor = context.assets.openFd("gramai_fraud_model.tflite")
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, fileDescriptor.startOffset, fileDescriptor.declaredLength)
    }

    private fun loadVocab() {
        try {
            val scanner = Scanner(context.assets.open("vocab.txt"))
            var index = 0
            while (scanner.hasNextLine()) {
                val word = scanner.nextLine().trim()
                vocab[word] = index
                index++
            }
            scanner.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun isScam(message: String): Boolean {
        if (interpreter == null) return false

        // DistilBERT expects input_ids and attention_mask of shape [1, 128]
        val maxLen = 128
        val inputIds = IntArray(maxLen) { 0 }
        val attentionMask = IntArray(maxLen) { 0 }

        // Very basic tokenization (split by space)
        val tokens = message.lowercase().split(Regex("\\s+"))
        
        // Add CLS token
        val clsTokenId = vocab["[CLS]"] ?: 101
        val sepTokenId = vocab["[SEP]"] ?: 102
        val unkTokenId = vocab["[UNK]"] ?: 100
        
        inputIds[0] = clsTokenId
        attentionMask[0] = 1

        var idx = 1
        for (token in tokens) {
            if (idx >= maxLen - 1) break
            val tokenId = vocab[token] ?: unkTokenId
            inputIds[idx] = tokenId
            attentionMask[idx] = 1
            idx++
        }
        
        // Add SEP token
        if (idx < maxLen) {
            inputIds[idx] = sepTokenId
            attentionMask[idx] = 1
        }

        // TFLite Interpreter expects multidimensional arrays matching tensor shapes
        val inputs = arrayOf(
            arrayOf(inputIds),
            arrayOf(attentionMask)
        )
        
        // Output is [1, 2] for sequence classification (2 labels: 0=Normal, 1=Scam)
        val output = Array(1) { FloatArray(2) }

        // Run inference
        try {
            interpreter?.runForMultipleInputsOutputs(inputs, mapOf(0 to output))
            
            val normalScore = output[0][0]
            val scamScore = output[0][1]
            
            // Return true if it's predicted as scam
            if (scamScore > normalScore) return true
            
            // Fallback: Rule-based check if model misses it (e.g., Hinglish keywords not in vocab)
            val lowerMsg = message.lowercase()
            
            // 1. Highly dangerous specific scam phrases (Flag instantly as scam)
            val highRiskPhrases = listOf(
                "kyc", "केवाईसी", "aadhaar", "pan card", "pancard", "update kyc",
                "lottery winner", "won lottery", "cash prize", "cash reward", "crore",
                "unpaid bill", "electricity bill", "power disconnected", "power disconnect",
                "account suspended", "account blocked", "verify account", "bank blocked",
                "part time job", "part-time job", "work from home job", "free gift", "free reward",
                "ancient coin", "old coin", "coin buyer", "antique coin", "lakhs for coin",
                "hacker", "hacked your", "got your information", "leak your info", "pay ransom",
                "credit card", "card limit", "cvv", "card block", "creditcard",
                "fibe personal loan", "personal loan", "loan up to", "quick approval", "cashkaro",
                "subway offer", "jiohome promo", "flat 50% off", "limited time offer"
            )
            for (phrase in highRiskPhrases) {
                if (lowerMsg.contains(phrase)) return true
            }

            // 1.5 Malicious file extensions in links (Flag instantly)
            if (lowerMsg.contains(".apk") || lowerMsg.contains(".pdf") || lowerMsg.contains(".zip") || lowerMsg.contains(".exe")) {
                if (lowerMsg.contains("http") || lowerMsg.contains("https") || lowerMsg.contains("www.") || lowerMsg.contains("drive.google")) {
                    return true
                }
            }

            // 2. Standard scam keywords
            val scamKeywords = listOf(
                "winner", "won", "prize", "gift", "reward", "free", "cash", "claim", 
                "congratulations", "blocked", "suspend", "expire", "otp", "verify", 
                "bank", "account", "card", "loan", "job", "offer", "salary", "click", 
                "urgent", "लॉटरी", "lakhs", "apply now", "fibe", "crores", "win cash"
            )
            
            var matchCount = 0
            for (keyword in scamKeywords) {
                if (lowerMsg.contains(keyword)) matchCount++
            }

            val hasLink = lowerMsg.contains("http") || lowerMsg.contains("https") || 
                          lowerMsg.contains("bit.ly") || lowerMsg.contains("tinyurl") ||
                          lowerMsg.contains(".com/") || lowerMsg.contains(".in/")

            if ((hasLink && matchCount >= 1) || matchCount >= 2) {
                return true
            }
            
            return false
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    fun close() {
        interpreter?.close()
    }

    fun maskSensitiveData(message: String): String {
        // Mask 12-digit numbers (like Aadhaar)
        var masked = message.replace(Regex("\\b\\d{12}\\b"), "[HIDDEN AADHAAR]")
        // Mask 16-digit numbers (like Credit Cards)
        masked = masked.replace(Regex("\\b\\d{16}\\b"), "[HIDDEN CARD]")
        // Mask 10-digit phone numbers
        masked = masked.replace(Regex("\\b\\d{10}\\b"), "[HIDDEN PHONE]")
        return masked
    }
}
