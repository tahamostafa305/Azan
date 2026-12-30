# Recording sources and licence status

This file records what is actually known about where each bundled adhan recording came from.
It is deliberately incomplete: for most of the recordings the origin was never written down, and
**no licence is documented for any of them**. Nothing in this repository grants a licence to
redistribute any of these recordings.

Last updated: 2026-12-30 (v4.6.1).

## Summary

| | Count |
|---|---|
| Recordings with a recorded source | 9 |
| Recordings with no recorded source, needing confirmation | 15 |
| Recordings with a documented licence | 0 |

## Recordings added in v4.6.0 — source: prayertime.live

These nine files were obtained in December 2026 from prayertime.live. The table gives the original
file name as it was downloaded, so the source can be checked again later.

| File in `app/src/main/res/raw` | Original file name on prayertime.live | Voice |
|---|---|---|
| `azan_tubar.mp3` | `192-nasreddine-toubar.mp3` | نصر الدين طوبار |
| `azan_abdullah_dhahabi.mp3` | `014-abdulah-al-dahbe.mp3` | عبدالله الذهبي |
| `azan_abu_ainain_shuaisha.mp3` | `024-abul-ainain-shuaisha.mp3` | أبو العينين شعيشع |
| `azan_adel_malek.mp3` | `026-adal-malek-abdulah-al-massre.mp3` | عادل مالك المصري |
| `azan_ahmad_ali.mp3` | `070-ahmad-ali-2.mp3` | أحمد علي |
| `azan_ahmed_nainaa.mp3` | `082-ahmed-nuinaa-1.mp3` | أحمد نعينع |
| `azan_mahmoud_hijazi.mp3` | `146-mahmoud-hijazi.mp3` | محمود حجازي |
| `azan_mahmoud_tawwakh.mp3` | `149-mahmud-al-tawakh-2.mp3` | محمود الطواخ |
| `azan_omran_mansour.mp3` | `204-omran-mansur.mp3` | عمران منصور |

No licence statement was recorded from prayertime.live for these files either. The source is known;
the right to redistribute them is not documented and still needs to be confirmed.

## Recordings with no recorded source

For these fifteen files there is no record of where the audio came from. They were already in the
project before the provenance was ever tracked. Each one needs its source identified, or the file
replaced with a recording whose origin and licence are known.

| File in `app/src/main/res/raw` | Voice | Source | Licence |
|---|---|---|---|
| `azan_nasser_qatami.mp3` | ناصر القطامي | not recorded — needs confirmation | not documented |
| `azan_makkah.mp3` | أذان الحرم المكي | not recorded — needs confirmation | not documented |
| `azan_madinah.mp3` | أذان المسجد النبوي | not recorded — needs confirmation | not documented |
| `azan_al_aqsa.mp3` | أذان المسجد الأقصى | not recorded — needs confirmation | not documented |
| `azan_alafasy.mp3` | مشاري راشد العفاسي | not recorded — needs confirmation | not documented |
| `azan_abdul_basit.mp3` | عبد الباسط عبد الصمد | not recorded — needs confirmation | not documented |
| `azan_minshawi.mp3` | محمد صديق المنشاوي | not recorded — needs confirmation | not documented |
| `azan_husary.mp3` | محمود خليل الحصري | not recorded — needs confirmation | not documented |
| `azan_yasser_dosari.mp3` | ياسر الدوسري | not recorded — needs confirmation | not documented |
| `azan_mustafa_ismail.mp3` | مصطفى إسماعيل | not recorded — needs confirmation | not documented |
| `azan_mahmud_banna.mp3` | محمود علي البنا | not recorded — needs confirmation | not documented |
| `azan_naqshabandi.mp3` | سيد النقشبندي | not recorded — needs confirmation | not documented |
| `azan_cairo.mp3` | محمد رفعت (أذان القاهرة التراثي) | not recorded — needs confirmation | not documented |
| `azan_fajr.mp3` | أذان الفجر (الصلاة خير من النوم) | not recorded — needs confirmation | not documented |
| `azan_two_takbeers.mp3` | تكبيرتان (تنبيه قصير) | not recorded — needs confirmation | not documented |

## What is still open

1. Confirm a source and a redistribution licence for the fifteen recordings above, or replace them.
2. Record the licence terms for the nine prayertime.live recordings, if any are granted.
3. Keep this file updated whenever a recording is added, replaced or re-sourced.

Audio processing (mono, 22.05 kHz, 32 kbps, −16 LUFS with a true-peak ceiling, applied in v4.6.1)
does not change any of the above: re-encoding a recording gives no rights to it.
