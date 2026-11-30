package com.taha.azanquran.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.zakat.NisabStandard
import com.taha.azanquran.domain.zakat.ZakatCalculator
import com.taha.azanquran.domain.zakat.ZakatCurrency
import com.taha.azanquran.domain.zakat.ZakatInput
import com.taha.azanquran.localization.QuranPlusCopy
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZakatCalculatorBottomSheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val copy = remember(language) { QuranPlusCopy.forLanguage(language) }
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var selectedCurrency by remember { mutableStateOf(ZakatCurrency.USD) }
  var nisabStandard by remember { mutableStateOf(NisabStandard.GOLD_85G) }
  var goldPriceText by remember { mutableStateOf(selectedCurrency.defaultGold24kPerGram.toInt().toString()) }
  var silverPriceText by remember { mutableStateOf(selectedCurrency.defaultSilverPerGram.toString()) }
  var cashText by remember { mutableStateOf("") }
  var gold24kText by remember { mutableStateOf("") }
  var gold21kText by remember { mutableStateOf("") }
  var gold18kText by remember { mutableStateOf("") }
  var silverGramsText by remember { mutableStateOf("") }
  var investmentsText by remember { mutableStateOf("") }
  var debtsText by remember { mutableStateOf("") }

  fun parseNum(s: String): Double = s.trim().replace(",", "").toDoubleOrNull() ?: 0.0

  val result = remember(
    selectedCurrency,
    nisabStandard,
    goldPriceText,
    silverPriceText,
    cashText,
    gold24kText,
    gold21kText,
    gold18kText,
    silverGramsText,
    investmentsText,
    debtsText,
  ) {
    ZakatCalculator.calculate(
      ZakatInput(
        currency = selectedCurrency,
        nisabStandard = nisabStandard,
        gold24kPricePerGram = parseNum(goldPriceText),
        silverPricePerGram = parseNum(silverPriceText),
        cashSavings = parseNum(cashText),
        gold24kGrams = parseNum(gold24kText),
        gold21kGrams = parseNum(gold21kText),
        gold18kGrams = parseNum(gold18kText),
        silverGrams = parseNum(silverGramsText),
        investmentsAndTrade = parseNum(investmentsText),
        deductibleDebts = parseNum(debtsText),
      )
    )
  }

  val formatter = remember {
    NumberFormat.getNumberInstance(Locale.US).apply {
      minimumFractionDigits = 2
      maximumFractionDigits = 2
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("zakat_calculator_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 26.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.Calculate,
              contentDescription = copy.zakatTitle,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(22.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = copy.zakatTitle,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          )
          Text(
            text = copy.zakatSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Live Result Summary Card at Top for Immediate Visibility
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("zakat_result_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
          containerColor = if (result.isZakatDue) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
          }
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(copy.zakatNetWealthLabel, style = MaterialTheme.typography.labelLarge)
            Text(
              text = "${selectedCurrency.symbol} ${formatter.format(result.netZakatableWealth)}",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              modifier = Modifier.testTag("zakat_net_wealth_text"),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(copy.zakatNisabThresholdLabel, style = MaterialTheme.typography.labelMedium)
            Text(
              text = "${selectedCurrency.symbol} ${formatter.format(result.nisabThreshold)}",
              style = MaterialTheme.typography.labelMedium,
            )
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = copy.zakatDueLabel,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
              text = "${selectedCurrency.symbol} ${formatter.format(result.zakatDueAmount)}",
              style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("zakat_due_amount_text"),
            )
          }
          if (!result.isZakatDue) {
            Text(
              text = "${copy.zakatBelowNisabLabel} ${selectedCurrency.symbol} ${formatter.format(result.remainingToNisab)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Currency Selector
      Text(
        text = copy.zakatCurrencyLabel,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ZakatCurrency.entries.forEach { currency ->
          FilterChip(
            selected = selectedCurrency == currency,
            onClick = {
              selectedCurrency = currency
              goldPriceText = currency.defaultGold24kPerGram.toInt().toString()
              silverPriceText = currency.defaultSilverPerGram.toString()
            },
            label = { Text("${currency.code} (${currency.symbol})") },
            modifier = Modifier.testTag("zakat_currency_${currency.code}"),
          )
        }
      }

      // Nisab Standard Selector
      Text(
        text = copy.zakatNisabStandardLabel,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = nisabStandard == NisabStandard.GOLD_85G,
          onClick = { nisabStandard = NisabStandard.GOLD_85G },
          label = { Text(copy.zakatGoldNisabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.weight(1f).testTag("zakat_nisab_gold"),
        )
        FilterChip(
          selected = nisabStandard == NisabStandard.SILVER_595G,
          onClick = { nisabStandard = NisabStandard.SILVER_595G },
          label = { Text(copy.zakatSilverNisabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
          modifier = Modifier.weight(1f).testTag("zakat_nisab_silver"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ZakatNumberField(
          label = copy.zakatGoldPricePerGramLabel,
          value = goldPriceText,
          onValueChange = { goldPriceText = it },
          modifier = Modifier.weight(1f).testTag("zakat_gold_price_input"),
        )
        ZakatNumberField(
          label = copy.zakatSilverPricePerGramLabel,
          value = silverPriceText,
          onValueChange = { silverPriceText = it },
          modifier = Modifier.weight(1f).testTag("zakat_silver_price_input"),
        )
      }

      ZakatNumberField(
        label = "${copy.zakatCashSavingsLabel} (${selectedCurrency.code})",
        value = cashText,
        onValueChange = { cashText = it },
        modifier = Modifier.fillMaxWidth().testTag("zakat_cash_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ZakatNumberField(
          label = copy.zakatGold24kGramsLabel,
          value = gold24kText,
          onValueChange = { gold24kText = it },
          modifier = Modifier.weight(1f).testTag("zakat_gold24_input"),
        )
        ZakatNumberField(
          label = copy.zakatGold21kGramsLabel,
          value = gold21kText,
          onValueChange = { gold21kText = it },
          modifier = Modifier.weight(1f).testTag("zakat_gold21_input"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ZakatNumberField(
          label = copy.zakatGold18kGramsLabel,
          value = gold18kText,
          onValueChange = { gold18kText = it },
          modifier = Modifier.weight(1f).testTag("zakat_gold18_input"),
        )
        ZakatNumberField(
          label = copy.zakatSilverGramsLabel,
          value = silverGramsText,
          onValueChange = { silverGramsText = it },
          modifier = Modifier.weight(1f).testTag("zakat_silver_input"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ZakatNumberField(
          label = copy.zakatInvestmentsLabel,
          value = investmentsText,
          onValueChange = { investmentsText = it },
          modifier = Modifier.weight(1f).testTag("zakat_investments_input"),
        )
        ZakatNumberField(
          label = copy.zakatDebtsLabel,
          value = debtsText,
          onValueChange = { debtsText = it },
          modifier = Modifier.weight(1f).testTag("zakat_debts_input"),
        )
      }

      FilledTonalButton(
        onClick = {
          val summary = buildString {
            appendLine(copy.zakatTitle)
            appendLine("${copy.zakatNetWealthLabel}: ${selectedCurrency.symbol} ${formatter.format(result.netZakatableWealth)}")
            appendLine("${copy.zakatNisabThresholdLabel}: ${selectedCurrency.symbol} ${formatter.format(result.nisabThreshold)}")
            appendLine("${copy.zakatDueLabel}: ${selectedCurrency.symbol} ${formatter.format(result.zakatDueAmount)}")
          }
          val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, summary)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
          runCatching {
            context.startActivity(Intent.createChooser(intent, copy.zakatShareSummaryLabel))
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("zakat_share_button"),
      ) {
        Icon(Icons.Default.Share, contentDescription = copy.zakatShareSummaryLabel, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(copy.zakatShareSummaryLabel)
      }
    }
  }
}

@Composable
private fun ZakatNumberField(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  OutlinedTextField(
    value = value,
    onValueChange = { next ->
      val filtered = next.filter { it.isDigit() || it == '.' }
      if (filtered.count { it == '.' } <= 1) {
        onValueChange(filtered)
      }
    },
    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    placeholder = { Text("0") },
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier,
  )
}
