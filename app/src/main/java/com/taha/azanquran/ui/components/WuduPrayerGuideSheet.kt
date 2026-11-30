package com.taha.azanquran.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.AppLanguage

data class WorshipGuideStep(
  val titleAr: String,
  val titleEn: String,
  val detailAr: String,
  val detailEn: String,
  val dhikrArabic: String? = null,
)

object WuduPrayerGuideCatalog {

  val wuduSteps: List<WorshipGuideStep> = listOf(
    WorshipGuideStep(
      titleAr = "النية والتسمية",
      titleEn = "Intention & Bismillah",
      detailAr = "انوِ الوضوء بقلبك لرفع الحدث، ثم قل بسم الله.",
      detailEn = "Make intention in your heart for purification, then say Bismillah.",
      dhikrArabic = "بِسْمِ اللَّهِ",
    ),
    WorshipGuideStep(
      titleAr = "غسل الكفين ثلاثاً",
      titleEn = "Wash Both Hands (3x)",
      detailAr = "اغسل كفيك إلى الرسغين ثلاث مرات مع تخليل الأصابع.",
      detailEn = "Wash both hands up to the wrists three times, cleaning between fingers.",
    ),
    WorshipGuideStep(
      titleAr = "المضمضة والاستنشاق ثلاثاً",
      titleEn = "Rinse Mouth & Nose (3x)",
      detailAr = "تمضمض بالماء ثلاثاً، ثم استنشق باليد اليمنى واستنثر باليسرى ثلاثاً.",
      detailEn = "Rinse your mouth thoroughly three times, then sniff water gently into the nose and blow it out three times.",
    ),
    WorshipGuideStep(
      titleAr = "غسل الوجه ثلاثاً",
      titleEn = "Wash the Face (3x)",
      detailAr = "اغسل وجهك كاملاً من منبت الشعر المعتاد إلى أسفل الذقن ومن الأذن إلى الأذن ثلاثاً.",
      detailEn = "Wash the entire face from hairline to chin and ear to ear three times.",
    ),
    WorshipGuideStep(
      titleAr = "غسل اليدين إلى المرفقين ثلاثاً",
      titleEn = "Wash Arms to Elbows (3x)",
      detailAr = "اغسل يدك اليمنى من أطراف الأصابع إلى المرفق ثلاثاً، ثم اليسرى مثل ذلك.",
      detailEn = "Wash your right arm from fingertips including the elbow three times, then the left arm.",
    ),
    WorshipGuideStep(
      titleAr = "مسح الرأس والأذنين مرة",
      titleEn = "Wipe Head & Ears (1x)",
      detailAr = "امسح رأسك بيديك المبلولتين مقبلاً ومدبراً، ثم امسح داخل الأذنين بالسبابتين وخارجهما بالإبهامين.",
      detailEn = "Wipe wet hands over your head from front to back and back to front, then wipe the inside and outside of both ears once.",
    ),
    WorshipGuideStep(
      titleAr = "غسل الرجلين إلى الكعبين ثلاثاً",
      titleEn = "Wash Feet to Ankles (3x)",
      detailAr = "اغسل قدمك اليمنى مع الكعبين وتخليل الأصابع ثلاثاً، ثم اليسرى مثل ذلك.",
      detailEn = "Wash the right foot thoroughly including the ankle and between toes three times, then the left foot.",
    ),
    WorshipGuideStep(
      titleAr = "الترتيب والموالاة",
      titleEn = "Order & Continuity",
      detailAr = "احرص على الترتيب المذكور وعدم إطالة الفاصل بين غسل الأعضاء حتى يجف العضو السابق.",
      detailEn = "Maintain the sequence above without long pauses between washing each limb.",
    ),
    WorshipGuideStep(
      titleAr = "الدعاء بعد الوضوء",
      titleEn = "Closing Dua After Wudu",
      detailAr = "تفتح لمن قاله أبواب الجنة الثمانية يدخل من أيها شاء.",
      detailEn = "Recite the Shahadah and supplication after completing Wudu.",
      dhikrArabic = "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ، اللَّهُمَّ اجْعَلْنِي مِنَ التَّوَّابِينَ وَاجْعَلْنِي مِنَ الْمُتَطَهِّرِينَ",
    ),
  )

  val prayerSteps: List<WorshipGuideStep> = listOf(
    WorshipGuideStep(
      titleAr = "استقبال القبلة والنية",
      titleEn = "Face Qibla & Intention",
      detailAr = "استقبل القبلة بخشوع وانوِ الصلاة التي تريد أداءها بقلبك.",
      detailEn = "Stand calmly facing the Qibla and establish intention in your heart for the specific prayer.",
    ),
    WorshipGuideStep(
      titleAr = "تكبيرة الإحرام",
      titleEn = "Opening Takbir (Takbiratul Ihram)",
      detailAr = "ارفع يديك حذو منكبيك أو أذنيك وقل الله أكبر، ثم ضع اليمنى على اليسرى على صدرك.",
      detailEn = "Raise your hands to shoulder or ear level, say Allahu Akbar, and place the right hand over the left on your chest.",
      dhikrArabic = "اللَّهُ أَكْبَرُ",
    ),
    WorshipGuideStep(
      titleAr = "دعاء الاستفتاح والفاتحة",
      titleEn = "Opening Dua & Surah Al-Fatihah",
      detailAr = "اقرأ دعاء الاستفتاح، ثم استعذ بالله واقرأ سورة الفاتحة ثم ما تيسر من القرآن في الركعتين الأوليين.",
      detailEn = "Recite the opening supplication, seek refuge, read Surah Al-Fatihah, followed by another Surah in the first two rak'ahs.",
      dhikrArabic = "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، وَتَبَارَكَ اسْمُكَ، وَتَعَالَى جَدُّكَ، وَلَا إِلَهَ غَيْرُكَ",
    ),
    WorshipGuideStep(
      titleAr = "الركوع",
      titleEn = "Bowing (Ruku')",
      detailAr = "كبّر واركع مع استواء الظهر ووضع اليدين على الركبتين وقل التسبيح ثلاث مرات.",
      detailEn = "Say Allahu Akbar, bow with a straight back and hands gripping the knees, and glorify Allah three times.",
      dhikrArabic = "سُبْحَانَ رَبِّيَ الْعَظِيمِ (٣ مرات)",
    ),
    WorshipGuideStep(
      titleAr = "الرفع من الركوع والاعتدال",
      titleEn = "Rising from Ruku' (I'tidal)",
      detailAr = "ارفع رأسك حتى تعتدل قائماً بطمأنينة وقل التحميد.",
      detailEn = "Stand upright calmly while praising Allah.",
      dhikrArabic = "سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ • رَبَّنَا وَلَكَ الْحَمْدُ حَمْدًا كَثِيرًا طَيِّبًا مُبَارَكًا فِيهِ",
    ),
    WorshipGuideStep(
      titleAr = "السجود الأول",
      titleEn = "First Prostration (Sujud)",
      detailAr = "كبّر واسجد على الأعضاء السبعة (الجبهة مع الأنف، الكفين، الركبتين، أطراف القدمين) وسبّح ثلاثاً وادعُ.",
      detailEn = "Prostrate on seven bones (forehead & nose, palms, knees, toes), glorify Allah three times, and make Dua.",
      dhikrArabic = "سُبْحَانَ رَبِّيَ الْأَعْلَى (٣ مرات)",
    ),
    WorshipGuideStep(
      titleAr = "الجلوس بين السجدتين",
      titleEn = "Sitting Between Two Sujuds",
      detailAr = "ارفع مكبراً واجلس مطمئناً واطلب المغفرة من الله.",
      detailEn = "Sit calmly between the two prostrations asking Allah for forgiveness.",
      dhikrArabic = "رَبِّ اغْفِرْ لِي، رَبِّ اغْفِرْ لِي",
    ),
    WorshipGuideStep(
      titleAr = "السجود الثاني ثم القيام",
      titleEn = "Second Sujud & Next Rak'ah",
      detailAr = "اسجد الثانية مثل الأولى، ثم قم للركعة التالية وكرر ما سبق.",
      detailEn = "Perform the second prostration just like the first, then rise for the next rak'ah.",
    ),
    WorshipGuideStep(
      titleAr = "التشهد والصلاة الإبراهيمية",
      titleEn = "Tashahhud & Salawat Ibrahimiyyah",
      detailAr = "في التشهد الأخير اقرأ التحيات والصلاة على النبي ﷺ ثم استعذ من أربع وادعُ بما شئت.",
      detailEn = "In the final sitting recite Tashahhud, send blessings on the Prophet ﷺ, seek refuge from four trials, and make Dua.",
      dhikrArabic = "التَّحِيَّاتُ لِلَّهِ وَالصَّلَوَاتُ وَالطَّيِّبَاتُ، السَّلَامُ عَلَيْكَ أَيُّهَا النَّبِيُّ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ، السَّلَامُ عَلَيْنَا وَعَلَى عِبَادِ اللَّهِ الصَّالِحِينَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ",
    ),
    WorshipGuideStep(
      titleAr = "التسليم وأذكار ما بعد الصلاة",
      titleEn = "Taslim (Ending Prayer)",
      detailAr = "سلّم عن يمينك ثم عن يسارك، ثم استغفر الله ثلاثاً وابدأ بأذكار ما بعد الصلاة.",
      detailEn = "Turn your head right then left offering peace, then say Astaghfirullah 3x and begin post-prayer Athkar.",
      dhikrArabic = "السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ",
    ),
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WuduPrayerGuideSheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  var selectedTab by remember { mutableIntStateOf(0) }
  val steps = if (selectedTab == 0) WuduPrayerGuideCatalog.wuduSteps else WuduPrayerGuideCatalog.prayerSteps
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("wudu_prayer_guide_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (isAr) "دليل الوضوء والصلاة خطوة بخطوة" else "Step-by-Step Wudu & Prayer Guide",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FilterChip(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          leadingIcon = { Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp)) },
          label = { Text(if (isAr) "صفة الوضوء (٩ خطوات)" else "Wudu (9 Steps)") },
          modifier = Modifier
            .weight(1f)
            .testTag("guide_tab_wudu"),
        )
        FilterChip(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          leadingIcon = { Icon(Icons.Default.Mosque, contentDescription = null, modifier = Modifier.size(16.dp)) },
          label = { Text(if (isAr) "صفة الصلاة (١٠ خطوات)" else "Prayer (10 Steps)") },
          modifier = Modifier
            .weight(1f)
            .testTag("guide_tab_prayer"),
        )
      }

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .height(440.dp)
          .testTag("wudu_prayer_steps_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        itemsIndexed(steps) { idx, step ->
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("guide_step_${selectedTab}_${idx + 1}"),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.size(30.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = "${idx + 1}",
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }
                }
                Text(
                  text = if (isAr) step.titleAr else step.titleEn,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
              }
              Text(
                text = if (isAr) step.detailAr else step.detailEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              step.dhikrArabic?.let { dhikr ->
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = dhikr,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp),
                  )
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(14.dp))
    }
  }
}
