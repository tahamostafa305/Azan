package com.taha.azanquran.domain.zakat

import kotlin.math.max

enum class ZakatCurrency(
  val code: String,
  val symbol: String,
  val displayNameEn: String,
  val displayNameAr: String,
  val defaultGold24kPerGram: Double,
  val defaultSilverPerGram: Double,
) {
  EGP("EGP", "E£", "Egyptian Pound", "جنيه مصري", 4250.0, 52.0),
  SAR("SAR", "﷼", "Saudi Riyal", "ريال سعودي", 320.0, 4.0),
  AED("AED", "د.إ", "UAE Dirham", "درهم إماراتي", 315.0, 3.9),
  USD("USD", "$", "US Dollar", "دولار أمريكي", 85.0, 1.05),
  EUR("EUR", "€", "Euro", "يورو", 79.0, 0.98),
  GBP("GBP", "£", "British Pound", "جنيه إسترليني", 67.0, 0.83),
  TRY("TRY", "₺", "Turkish Lira", "ليرة تركية", 2950.0, 36.0),
  IDR("IDR", "Rp", "Indonesian Rupiah", "روبية إندونيسية", 1360000.0, 16800.0),
  PKR("PKR", "₨", "Pakistani Rupee", "روبية باكستانية", 23800.0, 295.0),
}

enum class NisabStandard(val gramsThreshold: Double) {
  GOLD_85G(85.0),
  SILVER_595G(595.0),
}

data class ZakatInput(
  val currency: ZakatCurrency = ZakatCurrency.USD,
  val nisabStandard: NisabStandard = NisabStandard.GOLD_85G,
  val gold24kPricePerGram: Double = ZakatCurrency.USD.defaultGold24kPerGram,
  val silverPricePerGram: Double = ZakatCurrency.USD.defaultSilverPerGram,
  val cashSavings: Double = 0.0,
  val gold24kGrams: Double = 0.0,
  val gold21kGrams: Double = 0.0,
  val gold18kGrams: Double = 0.0,
  val silverGrams: Double = 0.0,
  val investmentsAndTrade: Double = 0.0,
  val deductibleDebts: Double = 0.0,
)

data class ZakatResult(
  val currency: ZakatCurrency,
  val goldValue: Double,
  val silverValue: Double,
  val totalAssetsValue: Double,
  val deductibleDebts: Double,
  val netZakatableWealth: Double,
  val nisabThreshold: Double,
  val isZakatDue: Boolean,
  val zakatDueAmount: Double,
  val remainingToNisab: Double,
)

object ZakatCalculator {
  const val ZAKAT_RATE = 0.025

  fun calculate(input: ZakatInput): ZakatResult {
    val gold24kPrice = max(0.0, input.gold24kPricePerGram)
    val silverPrice = max(0.0, input.silverPricePerGram)

    val pureGoldEquivGrams =
      max(0.0, input.gold24kGrams) +
        (max(0.0, input.gold21kGrams) * (21.0 / 24.0)) +
        (max(0.0, input.gold18kGrams) * (18.0 / 24.0))

    val goldValue = pureGoldEquivGrams * gold24kPrice
    val silverValue = max(0.0, input.silverGrams) * silverPrice

    val totalAssets = max(0.0, input.cashSavings) +
      goldValue +
      silverValue +
      max(0.0, input.investmentsAndTrade)

    val debts = max(0.0, input.deductibleDebts)
    val netWealth = max(0.0, totalAssets - debts)

    val nisab = when (input.nisabStandard) {
      NisabStandard.GOLD_85G -> NisabStandard.GOLD_85G.gramsThreshold * gold24kPrice
      NisabStandard.SILVER_595G -> NisabStandard.SILVER_595G.gramsThreshold * silverPrice
    }

    val zakatDue = nisab > 0.0 && netWealth >= nisab
    val dueAmount = if (zakatDue) netWealth * ZAKAT_RATE else 0.0
    val remaining = if (zakatDue || nisab <= 0.0) 0.0 else (nisab - netWealth)

    return ZakatResult(
      currency = input.currency,
      goldValue = goldValue,
      silverValue = silverValue,
      totalAssetsValue = totalAssets,
      deductibleDebts = debts,
      netZakatableWealth = netWealth,
      nisabThreshold = nisab,
      isZakatDue = zakatDue,
      zakatDueAmount = dueAmount,
      remainingToNisab = remaining,
    )
  }
}
