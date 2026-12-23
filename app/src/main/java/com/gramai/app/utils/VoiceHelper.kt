package com.gramai.app.utils

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.*

class VoiceHelper(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false

    init {
        try {
            tts = TextToSpeech(context, this)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            Log.d("VoiceHelper", "TextToSpeech engine initialized successfully")
        } else {
            Log.e("VoiceHelper", "Failed to initialize TextToSpeech engine")
        }
    }

    fun speakWarning(scamType: String, messageSource: String, fullMessage: String, languageCode: String) {
        if (!isInitialized) {
            Log.w("VoiceHelper", "TTS not initialized yet")
            return
        }

        val cleanedMsg = cleanMessageForSpeech(fullMessage)
        val localSource = getLocalSource(messageSource, languageCode)
        val localScamName = getScamTypeName(scamType, languageCode)

        val textToSpeak = when (languageCode) {
            "hi" -> "चेतावनी! $localSource से एक $localScamName पाया गया है। संदेश इस प्रकार है: $cleanedMsg। आवश्यक कार्रवाई, किसी भी संदिग्ध लिंक पर क्लिक न करें।"
            "kn" -> "ಎಚ್ಚರಿಕೆ! $localSource ನಿಂದ ಒಂದು $localScamName ಪತ್ತೆಯಾಗಿದೆ. ಸಂದೇಶ ಹೀಗಿದೆ: $cleanedMsg. ಅಗತ್ಯ ಕ್ರಮ, ದಯವಿಟ್ಟು ಯಾವುದೇ ಲಿಂಕ್‌ಗಳನ್ನು ಕ್ಲಿक ಮಾಡಬೇಡಿ."
            "mr" -> "सावधान! $localSource वरून एक $localScamName आढळला आहे. संदेश असा आहे: $cleanedMsg. आवश्यक कृती, कृपया कोणत्याही संशयास्पद लिंकवर क्लिक करू नका."
            "bn" -> "সতর্কতা! $localSource থেকে একটি $localScamName সনাক্ত করা হয়েছে। বার্তাটি হল: $cleanedMsg। প্রয়োজনীয় পদক্ষেপ, দয়া করে কোনও সন্দেহজনক লিঙ্কে ক্লিক করবেন না।"
            "te" -> "హెచ్చరిక! $localSource నుండి ఒక $localScamName కనుగొనబడింది. ఆ సందేశం: $cleanedMsg. చేయవలసిన పని, దయచేసి ఎటువంటి లింక్‌లను క్లిక్ చేయవద్దు."
            "ta" -> "எச்சரிக்கை! $localSource இலிருந்து ஒரு $localScamName கண்டறியப்பட்டுள்ளது. செய்தி பின்வருமாறு: $cleanedMsg. செய்ய வேண்டிய நடவடிக்கை, தயவுசெய்து எந்த இணைப்புகளையும் கிளிக் செய்ய வேண்டாம்."
            else -> "Warning! A $localScamName has been intercepted from $localSource. The message is: $cleanedMsg. Action required: Please do not click any links or share your private details."
        }

        val locale = when (languageCode) {
            "hi" -> Locale("hi", "IN")
            "kn" -> Locale("kn", "IN")
            "mr" -> Locale("mr", "IN")
            "bn" -> Locale("bn", "IN")
            "te" -> Locale("te", "IN")
            "ta" -> Locale("ta", "IN")
            else -> Locale.US
        }

        try {
            tts?.language = locale
            tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "GramAIScamAlert")
            Log.d("VoiceHelper", "Speaking alert in $languageCode: $textToSpeak")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun cleanMessageForSpeech(msg: String): String {
        val urlRegex = "(https?://[^\\s]+|www\\.[^\\s]+|[a-zA-Z0-9.-]+\\.(com|in|org|net|co|gov|edu|mil)/?[^\\s]*)".toRegex(RegexOption.IGNORE_CASE)
        var cleaned = msg.replace(urlRegex, "link")
        if (cleaned.length > 120) {
            cleaned = cleaned.substring(0, 120) + "..."
        }
        return cleaned
    }

    private fun getLocalSource(source: String, lang: String): String {
        val lowerSource = source.lowercase()
        return when (lang) {
            "hi" -> when {
                lowerSource.contains("whatsapp") -> "व्हाट्सएप"
                lowerSource.contains("gmail") || lowerSource.contains("email") -> "जीमेल"
                lowerSource.contains("telegram") -> "टेलीग्राम"
                else -> "संदेश"
            }
            "kn" -> when {
                lowerSource.contains("whatsapp") -> "ವಾಟ್ಸಾಪ್"
                lowerSource.contains("gmail") || lowerSource.contains("email") -> "ಜಿಮೇಲ್"
                lowerSource.contains("telegram") -> "ಟೆಲಿಗ್ರಾಮ್"
                else -> "ಸಂದೇಶ"
            }
            "mr" -> when {
                lowerSource.contains("whatsapp") -> "व्हॉट्सॲप"
                lowerSource.contains("gmail") || lowerSource.contains("email") -> "जीमेल"
                lowerSource.contains("telegram") -> "टेलिग्राम"
                else -> "संदेश"
            }
            "bn" -> when {
                lowerSource.contains("whatsapp") -> "হোয়াটসঅ্যাপ"
                lowerSource.contains("gmail") || lowerSource.contains("email") -> "জিমেইল"
                lowerSource.contains("telegram") -> "টেলিগ্রাম"
                else -> "বার্তা"
            }
            "te" -> when {
                lowerSource.contains("whatsapp") -> "వాట్సాప్"
                lowerSource.contains("gmail") || lowerSource.contains("email") -> "జీమెయిల్"
                lowerSource.contains("telegram") -> "టెలిగ్రామ్"
                else -> "సందేశం"
            }
            "ta" -> when {
                lowerSource.contains("whatsapp") -> "வாட்ஸ்அப்"
                lowerSource.contains("gmail") || lowerSource.contains("email") -> "ஜிமெயில்"
                lowerSource.contains("telegram") -> "டெலிகிராம்"
                else -> "செய்தி"
            }
            else -> source
        }
    }

    private fun getScamTypeName(scamType: String, lang: String): String {
        return when (lang) {
            "hi" -> when (scamType) {
                "KYC Scam" -> "केवाईसी घोटाला"
                "Lottery Scam" -> "लॉटरी घोटाला"
                "Banking Scam" -> "बैंकिंग घोटाला"
                "OTP Scam" -> "ओटीपी घोटाला"
                else -> "एक संदिग्ध संदेश"
            }
            "kn" -> when (scamType) {
                "KYC Scam" -> "ಕೆವೈಸಿ ವಂಚನೆ"
                "Lottery Scam" -> "ಲಾಟರಿ ವಂಚನೆ"
                "Banking Scam" -> "ಬ್ಯಾಂಕಿಂಗ್ ವಂಚನೆ"
                "OTP Scam" -> "ಒಟಿಪಿ ವಂಚನೆ"
                else -> "ಒಂದು ಶಂಕಿತ ಸಂದೇಶ"
            }
            "mr" -> when (scamType) {
                "KYC Scam" -> "केवायसी घोटाळा"
                "Lottery Scam" -> "लॉटरी घोटाळा"
                "Banking Scam" -> "बँकिंग घोटाळा"
                "OTP Scam" -> "ओटीपी घोटाळा"
                else -> "एक संशयास्पद संदेश"
            }
            "bn" -> when (scamType) {
                "KYC Scam" -> "কেওয়াইসি প্রতারণা"
                "Lottery Scam" -> "লটারি প্রতারণা"
                "Banking Scam" -> "ব্যাংকিং প্রতারণা"
                "OTP Scam" -> "ওটিপি প্রতারণা"
                else -> "একটি সন্দেহজনক বার্তা"
            }
            "te" -> when (scamType) {
                "KYC Scam" -> "కేవైసీ మోసం"
                "Lottery Scam" -> "లాటరీ మోసం"
                "Banking Scam" -> "బ్యాంకింగ్ మోసం"
                "OTP Scam" -> "ఓటీపీ మోసం"
                else -> "ఒక అనుమానాస్పద సందేశం"
            }
            "ta" -> when (scamType) {
                "KYC Scam" -> "கேஒய்சி மோசடி"
                "Lottery Scam" -> "லாட்டரி மோசடி"
                "Banking Scam" -> "வங்கி மோசடி"
                "OTP Scam" -> "ஓடிபி மோசடி"
                else -> "ஒரு சந்தேகத்திற்குரிய செய்தி"
            }
            else -> scamType
        }
    }

    companion object {
        fun speakOneShot(context: Context, scamType: String, messageSource: String, fullMessage: String, languageCode: String) {
            var ttsTemp: TextToSpeech? = null
            ttsTemp = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val locale = when (languageCode) {
                        "hi" -> Locale("hi", "IN")
                        "kn" -> Locale("kn", "IN")
                        "mr" -> Locale("mr", "IN")
                        "bn" -> Locale("bn", "IN")
                        "te" -> Locale("te", "IN")
                        "ta" -> Locale("ta", "IN")
                        else -> Locale.US
                    }
                    ttsTemp?.language = locale
                    
                    // Clean message
                    val urlRegex = "(https?://[^\\s]+|www\\.[^\\s]+|[a-zA-Z0-9.-]+\\.(com|in|org|net|co|gov|edu|mil)/?[^\\s]*)".toRegex(RegexOption.IGNORE_CASE)
                    var cleanedMsg = fullMessage.replace(urlRegex, "link")
                    if (cleanedMsg.length > 120) {
                        cleanedMsg = cleanedMsg.substring(0, 120) + "..."
                    }
                    
                    // Map scam type
                    val localScamName = when (languageCode) {
                        "hi" -> when (scamType) {
                            "KYC Scam" -> "केवाईसी घोटाला"
                            "Lottery Scam" -> "लॉटरी घोटाला"
                            "Banking Scam" -> "बैंकिंग घोटाला"
                            "OTP Scam" -> "ओटीपी घोटाला"
                            else -> "एक संदिग्ध संदेश"
                        }
                        "kn" -> when (scamType) {
                            "KYC Scam" -> "ಕೆವೈಸಿ ವಂಚನೆ"
                            "Lottery Scam" -> "ಲಾಟರಿ ವಂಚನೆ"
                            "Banking Scam" -> "ಬ್ಯಾಂಕಿಂಗ್ ವಂಚನೆ"
                            "OTP Scam" -> "ಒಟಿಪಿ ವಂಚನೆ"
                            else -> "ಒಂದು ಶಂಕಿತ ಸಂದೇಶ"
                        }
                        "mr" -> when (scamType) {
                            "KYC Scam" -> "केवायसी घोटाळा"
                            "Lottery Scam" -> "लॉटरी घोटाळा"
                            "Banking Scam" -> "बँकिंग घोटाळा"
                            "OTP Scam" -> "ओटीपी घोटाळा"
                            else -> "एक संशयास्पद संदेश"
                        }
                        "bn" -> when (scamType) {
                            "KYC Scam" -> "কেওয়াইসি প্রতারণা"
                            "Lottery Scam" -> "লটারি প্রতারণা"
                            "Banking Scam" -> "ব্যাংকিং প্রতারণা"
                            "OTP Scam" -> "ওটিপি প্রতারণা"
                            else -> "একটি সন্দেহজনক বার্তা"
                        }
                        "te" -> when (scamType) {
                            "KYC Scam" -> "కేవైసీ మోసం"
                            "Lottery Scam" -> "లాటరీ మోసం"
                            "Banking Scam" -> "బ్యాంకింగ్ మోసం"
                            "OTP Scam" -> "ఓటీపీ మోసం"
                            else -> "ఒక అనుమానాస్పద సందేశం"
                        }
                        "ta" -> when (scamType) {
                            "KYC Scam" -> "கேஒய்சி மோசடி"
                            "Lottery Scam" -> "லாட்டரி மோசடி"
                            "Banking Scam" -> "வங்கி மோசடி"
                            "OTP Scam" -> "ஓடிபி மோசடி"
                            else -> "ஒரு சந்தேகத்திற்குரிய செய்தி"
                        }
                        else -> scamType
                    }

                    // Map source
                    val lowerSource = messageSource.lowercase()
                    val localSource = when (languageCode) {
                        "hi" -> when {
                            lowerSource.contains("whatsapp") -> "व्हाट्सएप"
                            lowerSource.contains("gmail") || lowerSource.contains("email") -> "जीमेल"
                            lowerSource.contains("telegram") -> "टेलीग्राम"
                            else -> "संदेश"
                        }
                        "kn" -> when {
                            lowerSource.contains("whatsapp") -> "ವಾಟ್ಸಾಪ್"
                            lowerSource.contains("gmail") || lowerSource.contains("email") -> "ಜಿಮೇಲ್"
                            lowerSource.contains("telegram") -> "ಟೆಲಿಗ್ರಾಮ್"
                            else -> "ಸಂದೇಶ"
                        }
                        "mr" -> when {
                            lowerSource.contains("whatsapp") -> "व्हॉट्सॲप"
                            lowerSource.contains("gmail") || lowerSource.contains("email") -> "जीमेल"
                            lowerSource.contains("telegram") -> "टेलिग्राम"
                            else -> "संदेश"
                        }
                        "bn" -> when {
                            lowerSource.contains("whatsapp") -> "হোয়াটসঅ্যাপ"
                            lowerSource.contains("gmail") || lowerSource.contains("email") -> "জিমেইল"
                            lowerSource.contains("telegram") -> "টেলিগ্রাম"
                            else -> "বার্তা"
                        }
                        "te" -> when {
                            lowerSource.contains("whatsapp") -> "వాట్సాప్"
                            lowerSource.contains("gmail") || lowerSource.contains("email") -> "జీమెయిల్"
                            lowerSource.contains("telegram") -> "టెలిగ్రామ్"
                            else -> "సందేశం"
                        }
                        "ta" -> when {
                            lowerSource.contains("whatsapp") -> "வாட்ஸ்அப்"
                            lowerSource.contains("gmail") || lowerSource.contains("email") -> "ஜிமெயில்"
                            lowerSource.contains("telegram") -> "டெலிகிராம்"
                            else -> "செய்தி"
                        }
                        else -> messageSource
                    }

                    val textToSpeak = when (languageCode) {
                        "hi" -> "चेतावनी! $localSource से एक $localScamName पाया गया है। संदेश इस प्रकार है: $cleanedMsg। आवश्यक कार्रवाई, किसी भी संदिग्ध लिंक पर क्लिक न करें।"
                        "kn" -> "ಎಚ್ಚರಿಕೆ! $localSource ನಿಂದ ಒಂದು $localScamName ಪತ್ತೆಯಾಗಿದೆ. ಸಂದೇಶ ಹೀಗಿದೆ: $cleanedMsg. ಅಗತ್ಯ ಕ್ರಮ, ದಯವಿಟ್ಟು ಯಾವುದೇ ಲಿಂಕ್‌ಗಳನ್ನು ಕ್ಲಿಕ್ ಮಾಡಬೇಡಿ."
                        "mr" -> "सावधान! $localSource वरून एक $localScamName आढळला आहे. संदेश असा आहे: $cleanedMsg. आवश्यक कृती, कृपया कोणत्याही संशयास्पद लिंकवर क्लिक करू नका."
                        "bn" -> "সতর্কতা! $localSource থেকে একটি $localScamName সনাক্ত করা হয়েছে। বার্তাটি হল: $cleanedMsg। প্রয়োজনীয় পদক্ষেপ, দয়া করে কোনও সন্দেহজনক লিঙ্কে ক্লিক করবেন না।"
                        "te" -> "హెచ్చరిక! $localSource నుండి ఒక $localScamName కనుగొనబడింది. ఆ సందేశం: $cleanedMsg. చేయవలసిన పని, దయచేసి ఎటువంటి లింక్‌లను క్లిక్ చేయవద్దు."
                        "ta" -> "எಚ್ಚரிக்கை! $localSource இலிருந்து ஒரு $localScamName கண்டறியப்பட்டுள்ளது. செய்தி பின்வருமாறு: $cleanedMsg. செய்ய வேண்டிய நடவடிக்கை, தயవుசெய்து எந்த இணைப்புகளையும் கிளிக் செய்ய வேண்டாம்."
                        else -> "Warning! A $localScamName has been intercepted from $localSource. The message is: $cleanedMsg. Action required: Please do not click any links or share your private details."
                    }

                    try {
                        ttsTemp?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "GramAIScamAlertOneShot")
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    
                    // Stop and shutdown after speaking completes to release resource
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        try {
                            ttsTemp?.stop()
                            ttsTemp?.shutdown()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }, 12000) // Keep alive long enough to read the message details
                }
            }
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
