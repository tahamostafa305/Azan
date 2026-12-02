package com.taha.azanquran.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.MushafPageData
import com.taha.azanquran.domain.quran.RecitationMatchHelper
import com.taha.azanquran.domain.quran.RecitationMatchResult

private data class VoiceCoachCopy(
  val title: String,
  val startMicLabel: String,
  val listeningLabel: String,
  val idleHint: String,
  val unavailableMsg: String,
  val permissionDeniedMsg: String,
  val openSettingsLabel: String,
  val networkErrorMsg: String,
  val noMatchErrorMsg: String,
  val speechTimeoutMsg: String,
  val languageNotSupportedMsg: String,
  val accuracyLabel: (Int) -> String,
  val matchedCountLabel: (Int) -> String,
  val clearDesc: String,
  val closeDesc: String,
) {
  companion object {
    fun forLanguage(lang: AppLanguage): VoiceCoachCopy = when (lang) {
      AppLanguage.AR -> VoiceCoachCopy(
        title = "مدقق التلاوة والحفظ الصوتي",
        startMicLabel = "ابدأ التسميع",
        listeningLabel = "جارٍ الاستماع...",
        idleHint = "اضغط ابدأ التسميع واقرأ الآيات ليتم مطابقتها وتظليلها تلقائياً",
        unavailableMsg = "خدمة التعرف الصوتي غير متوفرة على هذا الجهاز.",
        permissionDeniedMsg = "يرجى منح إذن الميكروفون لاستخدام مدقق التلاوة.",
        openSettingsLabel = "فتح الإعدادات",
        networkErrorMsg = "تعذر الاتصال بخدمة التعرف الصوتي. تحقق من اتصال الإنترنت.",
        noMatchErrorMsg = "لم يتم التعرف على التلاوة، حاول القراءة بوضوح مجدداً.",
        speechTimeoutMsg = "لم يتم سماع صوت. اضغط ابدأ التسميع وحاول مجدداً.",
        languageNotSupportedMsg = "التعرف الصوتي باللغة العربية غير مدعوم على هذا الجهاز.",
        accuracyLabel = { p -> "الدقة $p%" },
        matchedCountLabel = { n -> "$n آيات مطابقة" },
        clearDesc = "مسح النتيجة",
        closeDesc = "إغلاق مدقق التلاوة",
      )
      AppLanguage.UR -> VoiceCoachCopy(
        title = "صوتی تلاوت و حفظ کوچ",
        startMicLabel = "تلاوت شروع کریں",
        listeningLabel = "سن رہا ہے...",
        idleHint = "شروع دبائیں اور آیات تلاوت کریں تاکہ خودکار جانچ ہو سکے",
        unavailableMsg = "اس ڈیوائس پر آواز کی شناخت دستیاب نہیں ہے۔",
        permissionDeniedMsg = "تلاوت کی جانچ کے لیے مائیکروفون کی اجازت دیں۔",
        openSettingsLabel = "فتح الإعدادات",
        networkErrorMsg = "آواز کی شناخت کے لیے انٹرنیٹ کنکشن درکار ہے۔",
        noMatchErrorMsg = "تلاوت کی شناخت نہ ہو سکی، براہ کرم واضح آواز میں دوبارہ پڑھیں۔",
        speechTimeoutMsg = "کوئی آواز سنائی نہیں دی، دوبارہ کوشش کریں۔",
        languageNotSupportedMsg = "اس ڈیوائس پر عربی آواز کی شناخت دستیاب نہیں ہے۔",
        accuracyLabel = { p -> "درستگی $p%" },
        matchedCountLabel = { n -> "$n آیات درست" },
        clearDesc = "صاف کریں",
        closeDesc = "بند کریں",
      )
      AppLanguage.TR -> VoiceCoachCopy(
        title = "Sesli Kıraat ve Hıfz Koçu",
        startMicLabel = "Okumayı Başlat",
        listeningLabel = "Dinleniyor...",
        idleHint = "Sayfadaki ayetleri otomatik doğrulamak için mikrofona dokunun",
        unavailableMsg = "Bu cihazda ses tanıma hizmeti kullanılamıyor.",
        permissionDeniedMsg = "Kıraat koçu için mikrofon izni gereklidir.",
        openSettingsLabel = "Open Settings",
        networkErrorMsg = "Network error during voice recognition. Check your connection.",
        noMatchErrorMsg = "Could not recognize recitation. Please try speaking clearly.",
        speechTimeoutMsg = "No speech detected. Tap Recite and try again.",
        languageNotSupportedMsg = "Arabic voice recognition is not supported on this device.",
        accuracyLabel = { p -> "Doğruluk %$p" },
        matchedCountLabel = { n -> "$n ayet eşleşti" },
        clearDesc = "Sıfırla",
        closeDesc = "Kapat",
      )
      AppLanguage.ID -> VoiceCoachCopy(
        title = "Pelatih Hafalan & Tilawah Suara",
        startMicLabel = "Mulai Rekam",
        listeningLabel = "Mendengarkan...",
        idleHint = "Ketuk mikrofon lalu baca ayat di halaman ini untuk verifikasi otomatis",
        unavailableMsg = "Pengenalan suara tidak tersedia di perangkat ini.",
        permissionDeniedMsg = "Izin mikrofon diperlukan untuk pelatih tilawah.",
        openSettingsLabel = "Open Settings",
        networkErrorMsg = "Network error during voice recognition. Check your connection.",
        noMatchErrorMsg = "Could not recognize recitation. Please try speaking clearly.",
        speechTimeoutMsg = "No speech detected. Tap Recite and try again.",
        languageNotSupportedMsg = "Arabic voice recognition is not supported on this device.",
        accuracyLabel = { p -> "Akurasi $p%" },
        matchedCountLabel = { n -> "$n ayat cocok" },
        clearDesc = "Hapus",
        closeDesc = "Tutup",
      )
      AppLanguage.MS -> VoiceCoachCopy(
        title = "Jurulatih Tilawah & Hafazan Suara",
        startMicLabel = "Mula Bacaan",
        listeningLabel = "Mendengar...",
        idleHint = "Ketik mikrofon dan baca ayat pada halaman ini untuk semakan automatik",
        unavailableMsg = "Pengecaman suara tidak tersedia pada peranti ini.",
        permissionDeniedMsg = "Kebenaran mikrofon diperlukan untuk menyemak bacaan.",
        openSettingsLabel = "Open Settings",
        networkErrorMsg = "Network error during voice recognition. Check your connection.",
        noMatchErrorMsg = "Could not recognize recitation. Please try speaking clearly.",
        speechTimeoutMsg = "No speech detected. Tap Recite and try again.",
        languageNotSupportedMsg = "Arabic voice recognition is not supported on this device.",
        accuracyLabel = { p -> "Ketepatan $p%" },
        matchedCountLabel = { n -> "$n ayat sepadan" },
        clearDesc = "Kosongkan",
        closeDesc = "Tutup",
      )
      AppLanguage.BN -> VoiceCoachCopy(
        title = "ভয়েস তিলাওয়াত ও হিফজ কোচ",
        startMicLabel = "তিলাওয়াত শুরু",
        listeningLabel = "শুনছে...",
        idleHint = "স্বয়ংক্রিয়ভাবে আয়াত যাচাই করতে মাইক্রোফোনে ট্যাপ করে তিলাওয়াত করুন",
        unavailableMsg = "এই ডিভাইসে ভয়েস রিকগনিশন উপলব্ধ নয়।",
        permissionDeniedMsg = "তিলাওয়াত যাচাইয়ের জন্য মাইক্রোফোনের অনুমতি দিন।",
        openSettingsLabel = "Open Settings",
        networkErrorMsg = "Network error during voice recognition. Check your connection.",
        noMatchErrorMsg = "Could not recognize recitation. Please try speaking clearly.",
        speechTimeoutMsg = "No speech detected. Tap Recite and try again.",
        languageNotSupportedMsg = "Arabic voice recognition is not supported on this device.",
        accuracyLabel = { p -> "সঠিকতা $p%" },
        matchedCountLabel = { n -> "$n টি আয়াত মিলেছে" },
        clearDesc = "মুছুন",
        closeDesc = "বন্ধ করুন",
      )
      AppLanguage.FR -> VoiceCoachCopy(
        title = "Coach Vocal de Récitation & Hifz",
        startMicLabel = "Réciter",
        listeningLabel = "Écoute...",
        idleHint = "Touchez le micro et récitez la page pour vérifier vos versets",
        unavailableMsg = "La reconnaissance vocale n'est pas disponible sur cet appareil.",
        permissionDeniedMsg = "L'autorisation du microphone est requise pour le coach vocal.",
        openSettingsLabel = "Open Settings",
        networkErrorMsg = "Network error during voice recognition. Check your connection.",
        noMatchErrorMsg = "Could not recognize recitation. Please try speaking clearly.",
        speechTimeoutMsg = "No speech detected. Tap Recite and try again.",
        languageNotSupportedMsg = "Arabic voice recognition is not supported on this device.",
        accuracyLabel = { p -> "Précision $p%" },
        matchedCountLabel = { n -> "$n versets validés" },
        clearDesc = "Effacer",
        closeDesc = "Fermer",
      )
      AppLanguage.DE -> VoiceCoachCopy(
        title = "Sprach-Rezitations- & Hifz-Coach",
        startMicLabel = "Rezitieren",
        listeningLabel = "Hört zu...",
        idleHint = "Mikrofon antippen und Verse dieser Seite zur Prüfung vorlesen",
        unavailableMsg = "Spracherkennung ist auf diesem Gerät nicht verfügbar.",
        permissionDeniedMsg = "Mikrofonberechtigung ist für den Rezitations-Coach erforderlich.",
        openSettingsLabel = "Open Settings",
        networkErrorMsg = "Network error during voice recognition. Check your connection.",
        noMatchErrorMsg = "Could not recognize recitation. Please try speaking clearly.",
        speechTimeoutMsg = "No speech detected. Tap Recite and try again.",
        languageNotSupportedMsg = "Arabic voice recognition is not supported on this device.",
        accuracyLabel = { p -> "Treffer $p%" },
        matchedCountLabel = { n -> "$n Verse erkannt" },
        clearDesc = "Zurücksetzen",
        closeDesc = "Schließen",
      )
      AppLanguage.ES -> VoiceCoachCopy(
        title = "Coach de Recitación y Hifz por Voz",
        startMicLabel = "Recitar",
        listeningLabel = "Escuchando...",
        idleHint = "Pulsa el micrófono y recita los versos para verificarlos automáticamente",
        unavailableMsg = "El reconocimiento de voz no está disponible en este dispositivo.",
        permissionDeniedMsg = "Se requiere permiso de micrófono para verificar tu recitación.",
        openSettingsLabel = "Open Settings",
        networkErrorMsg = "Network error during voice recognition. Check your connection.",
        noMatchErrorMsg = "Could not recognize recitation. Please try speaking clearly.",
        speechTimeoutMsg = "No speech detected. Tap Recite and try again.",
        languageNotSupportedMsg = "Arabic voice recognition is not supported on this device.",
        accuracyLabel = { p -> "Precisión $p%" },
        matchedCountLabel = { n -> "$n aleyas coinciden" },
        clearDesc = "Limpiar",
        closeDesc = "Cerrar",
      )
      AppLanguage.EN -> VoiceCoachCopy(
        title = "Voice Recitation & Hifz Coach",
        startMicLabel = "Recite",
        listeningLabel = "Listening...",
        idleHint = "Tap Recite and read aloud in Arabic to verify & highlight Ayahs",
        unavailableMsg = "Voice recognition service is unavailable on this device.",
        permissionDeniedMsg = "Microphone permission is required for voice recitation check.",
        openSettingsLabel = "Open Settings",
        networkErrorMsg = "Network error during voice recognition. Check your connection.",
        noMatchErrorMsg = "Could not recognize recitation. Please try speaking clearly.",
        speechTimeoutMsg = "No speech detected. Tap Recite and try again.",
        languageNotSupportedMsg = "Arabic voice recognition is not supported on this device.",
        accuracyLabel = { p -> "Accuracy $p%" },
        matchedCountLabel = { n -> "$n Ayahs matched" },
        clearDesc = "Reset",
        closeDesc = "Close voice coach",
      )
    }
  }
}

@Composable
internal fun MushafVoiceCoachBar(
  pageData: MushafPageData?,
  language: AppLanguage,
  inkColor: Color,
  goldAccent: Color,
  emeraldAccent: Color,
  onMatchedAyahsChanged: (Set<String>) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val copy = remember(language) { VoiceCoachCopy.forLanguage(language) }
  val isRecognitionAvailable = remember(context) {
    runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
  }

  var isListening by remember { mutableStateOf(false) }
  var micPermissionDenied by remember { mutableStateOf(false) }
  var statusError by remember { mutableStateOf<String?>(null) }
  var transcript by remember { mutableStateOf("") }
  var matchResult by remember { mutableStateOf(RecitationMatchResult.EMPTY) }

  val latestCopy by rememberUpdatedState(copy)
  val latestPageAyahs by rememberUpdatedState(
    pageData?.sections?.flatMap { sec -> sec.ayahs.map { sec.meta.number to it } } ?: emptyList()
  )
  val latestOnMatched by rememberUpdatedState(onMatchedAyahsChanged)

  val speechRecognizer = remember(context, isRecognitionAvailable) {
    if (isRecognitionAvailable) {
      runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
    } else {
      null
    }
  }

  fun processSpokenText(rawText: String) {
    transcript = rawText.trim()
    val res = RecitationMatchHelper.matchTranscriptToPage(transcript, latestPageAyahs)
    matchResult = res
    latestOnMatched(res.matchedAyahKeys)
  }

  DisposableEffect(speechRecognizer) {
    if (speechRecognizer != null) {
      speechRecognizer.setRecognitionListener(
        object : RecognitionListener {
          override fun onReadyForSpeech(params: Bundle?) {
            isListening = true
            statusError = null
          }

          override fun onBeginningOfSpeech() = Unit
          override fun onRmsChanged(rmsdB: Float) = Unit
          override fun onBufferReceived(buffer: ByteArray?) = Unit
          override fun onEndOfSpeech() {
            isListening = false
          }

          override fun onError(error: Int) {
            isListening = false
            when (error) {
              SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                micPermissionDenied = true
                statusError = latestCopy.permissionDeniedMsg
              }
              SpeechRecognizer.ERROR_NETWORK,
              SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                statusError = latestCopy.networkErrorMsg
              }
              SpeechRecognizer.ERROR_NO_MATCH -> {
                statusError = latestCopy.noMatchErrorMsg
              }
              SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                statusError = latestCopy.speechTimeoutMsg
              }
              SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> {
                statusError = latestCopy.languageNotSupportedMsg
              }
            }
          }

          override fun onResults(results: Bundle?) {
            isListening = false
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull().orEmpty()
            if (best.isNotBlank()) {
              processSpokenText(best)
            }
          }

          override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val partial = matches?.firstOrNull().orEmpty()
            if (partial.isNotBlank()) {
              processSpokenText(partial)
            }
          }

          override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }
      )
    }
    onDispose {
      runCatching { speechRecognizer?.cancel() }
      runCatching { speechRecognizer?.destroy() }
    }
  }

  fun startSpeechSession() {
    val recognizer = speechRecognizer
    if (recognizer == null) {
      statusError = copy.unavailableMsg
      return
    }
    statusError = null
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
      putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar")
      putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
      putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
    }
    runCatching {
      recognizer.startListening(intent)
      isListening = true
    }.onFailure {
      isListening = false
      statusError = copy.unavailableMsg
    }
  }

  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      micPermissionDenied = false
      startSpeechSession()
    } else {
      micPermissionDenied = true
      statusError = copy.permissionDeniedMsg
    }
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = emeraldAccent.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.45f)),
    modifier = Modifier
      .fillMaxWidth()
      .padding(bottom = 6.dp)
      .testTag("mushaf_voice_coach_bar"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = copy.title,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = emeraldAccent,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (transcript.isNotBlank() || matchResult.matchedAyahKeys.isNotEmpty()) {
          IconButton(
            onClick = {
              transcript = ""
              matchResult = RecitationMatchResult.EMPTY
              onMatchedAyahsChanged(emptySet())
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("mushaf_voice_clear_button"),
          ) {
            Icon(Icons.Default.Refresh, contentDescription = copy.clearDesc, tint = goldAccent, modifier = Modifier.size(18.dp))
          }
        }
        IconButton(
          onClick = {
            runCatching { speechRecognizer?.stopListening() }
            isListening = false
            onDismiss()
          },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("mushaf_voice_close_button"),
        ) {
          Icon(Icons.Default.Close, contentDescription = copy.closeDesc, tint = inkColor, modifier = Modifier.size(18.dp))
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = {
            if (isListening) {
              runCatching { speechRecognizer?.stopListening() }
              isListening = false
            } else {
              val hasMic = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
              ) == PackageManager.PERMISSION_GRANTED
              if (hasMic) {
                micPermissionDenied = false
                startSpeechSession()
              } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
              }
            }
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isListening) MaterialTheme.colorScheme.error else emeraldAccent,
          ),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("mushaf_voice_mic_toggle"),
        ) {
          Icon(
            imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
            contentDescription = if (isListening) copy.listeningLabel else copy.startMicLabel,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (isListening) copy.listeningLabel else copy.startMicLabel,
            maxLines = 1,
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          when {
            !isRecognitionAvailable -> {
              Text(
                text = copy.unavailableMsg,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
              )
            }
            !statusError.isNullOrBlank() -> {
              Text(
                text = statusError.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
              )
              if (micPermissionDenied) {
                TextButton(
                  onClick = {
                    val settingsIntent = Intent(
                      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                      Uri.fromParts("package", context.packageName, null),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(settingsIntent) }
                  },
                  modifier = Modifier.testTag("mushaf_voice_open_settings_button"),
                ) {
                  Text(
                    text = copy.openSettingsLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  )
                }
              }
            }
            transcript.isNotBlank() -> {
              Text(
                text = transcript,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = inkColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("mushaf_voice_transcript"),
              )
            }
            else -> {
              Text(
                text = copy.idleHint,
                style = MaterialTheme.typography.labelSmall,
                color = inkColor.copy(alpha = 0.72f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      if (matchResult.totalSpokenWords > 0) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = emeraldAccent.copy(alpha = 0.22f),
            modifier = Modifier.testTag("mushaf_voice_accuracy"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, tint = emeraldAccent, modifier = Modifier.size(14.dp))
              Text(
                text = copy.accuracyLabel(matchResult.accuracyPercent),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = emeraldAccent,
              )
            }
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = goldAccent.copy(alpha = 0.2f),
          ) {
            Text(
              text = copy.matchedCountLabel(matchResult.matchedAyahKeys.size),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = goldAccent,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }
    }
  }
}
