package com.taha.azanquran.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.data.local.OfflineScheduleEntity
import com.taha.azanquran.data.local.SavedCityEntity
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.TravelerCity
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.localization.AppStrings
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.ui.components.MultiPaneLayout
import kotlinx.coroutines.flow.Flow

@Composable
fun OfflineTravelerScreen(
  activeCity: TravelerCity,
  savedCities: List<SavedCityEntity>,
  observeSchedules: (String) -> Flow<List<OfflineScheduleEntity>>,
  onSelectCity: (TravelerCity) -> Unit,
  onCache30Days: (TravelerCity) -> Unit,
  onRemoveCachedCity: (String) -> Unit,
  calculationMethod: CalculationMethod = CalculationMethod.EGYPT,
  asrJuristic: AsrJuristic = AsrJuristic.STANDARD,
) {
  val strings = LocalAppStrings.current
  var query by remember { mutableStateOf("") }
  var previewCity by remember(activeCity.id) { mutableStateOf(activeCity) }

  val cachedSchedules by remember(previewCity.id, calculationMethod, asrJuristic) {
    observeSchedules(previewCity.id)
  }.collectAsStateWithLifecycle(initialValue = emptyList())

  val filteredCities = remember(query) {
    val q = query.trim().lowercase()
    if (q.isEmpty()) OfflineCities.all else OfflineCities.all.filter {
      it.name.lowercase().contains(q) || it.country.lowercase().contains(q)
    }
  }

  MultiPaneLayout(
    maxTwoPaneWidth = 1100.dp,
    primaryWeight = 0.46f,
    secondaryWeight = 0.54f,
    showPaneDivider = true,
    primaryPane = { paneModifier ->
      Column(
        modifier = paneModifier
          .verticalScroll(rememberScrollState())
          .testTag("offline_left_pane"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        TravelerHeroCard(
          previewCity = previewCity,
          cachedCount = cachedSchedules.size,
          strings = strings,
          onCacheCity = {
            onSelectCity(previewCity)
            onCache30Days(previewCity)
          },
        )
        SavedCitiesSection(
          savedCities = savedCities,
          previewCity = previewCity,
          strings = strings,
          onSelect = {
            previewCity = it
            onSelectCity(it)
          },
          onRemoveCachedCity = onRemoveCachedCity,
        )
        CitySearchSection(
          query = query,
          onQueryChange = { query = it },
          filteredCities = filteredCities,
          previewCity = previewCity,
          strings = strings,
          onSelect = {
            previewCity = it
            onSelectCity(it)
          },
        )
      }
    },
    secondaryPane = { paneModifier ->
      val rightListState = rememberLazyListState()
      LazyColumn(
        state = rightListState,
        modifier = paneModifier.testTag("offline_right_pane"),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (cachedSchedules.isEmpty()) {
          item(key = "offline_empty_state", contentType = "empty_state") {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.DownloadForOffline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(36.dp),
                )
                Text(
                  text = "${previewCity.name}, ${previewCity.country}",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = strings.offlineTravelerSubtitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        } else {
          items(cachedSchedules, key = { it.key }, contentType = { "cached_day" }) { day ->
            CachedScheduleCard(day = day, strings = strings)
          }
        }
      }
    },
    singleColumnContent = { singleModifier ->
      val singleListState = rememberLazyListState()
      val scrollScope = rememberCoroutineScope()
      val showScrollToTop by remember(singleListState) {
        derivedStateOf { singleListState.firstVisibleItemIndex > 2 }
      }
      Box(modifier = singleModifier) {
      LazyColumn(
        state = singleListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "traveler_hero", contentType = "hero") {
          TravelerHeroCard(
            previewCity = previewCity,
            cachedCount = cachedSchedules.size,
            strings = strings,
            onCacheCity = {
              onSelectCity(previewCity)
              onCache30Days(previewCity)
            },
          )
        }

        if (savedCities.isNotEmpty()) {
          item(key = "saved_cities", contentType = "chips_section") {
            SavedCitiesSection(
              savedCities = savedCities,
              previewCity = previewCity,
              strings = strings,
              onSelect = {
                previewCity = it
                onSelectCity(it)
              },
              onRemoveCachedCity = onRemoveCachedCity,
            )
          }
        }

        item(key = "city_search", contentType = "search_section") {
          CitySearchSection(
            query = query,
            onQueryChange = { query = it },
            filteredCities = filteredCities,
            previewCity = previewCity,
            strings = strings,
            onSelect = {
              previewCity = it
              onSelectCity(it)
            },
          )
        }

        if (cachedSchedules.isNotEmpty()) {
          items(cachedSchedules, key = { it.key }, contentType = { "cached_day" }) { day ->
            CachedScheduleCard(day = day, strings = strings)
          }
        }

        item(key = "offline_bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(16.dp)) }
      }
      com.taha.azanquran.ui.components.TahaScrollToTopButton(
        visible = showScrollToTop,
        onClick = { scrollScope.launch { singleListState.animateScrollToItem(0) } },
        contentDescription = strings.navTravel,
        testTag = "offline_scroll_top_button",
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(16.dp),
      )
      }
    },
  )
}

@Composable
private fun TravelerHeroCard(
  previewCity: TravelerCity,
  cachedCount: Int,
  strings: AppStrings,
  onCacheCity: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.FlightTakeoff,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = strings.offlineTravelerTitle,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
      Spacer(Modifier.height(6.dp))
      Text(
        text = strings.offlineTravelerSubtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
      )
      Spacer(Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${previewCity.name}, ${previewCity.country}",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = if (cachedCount > 0) {
              "$cachedCount ${strings.cachedDaysReady}"
            } else {
              previewCity.timeZoneId
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
          )
        }
        Spacer(Modifier.width(8.dp))
        Button(
          onClick = onCacheCity,
          modifier = Modifier.testTag("cache_30_days_button"),
        ) {
          Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.cache30Days)
        }
      }
    }
  }
}

@Composable
private fun SavedCitiesSection(
  savedCities: List<SavedCityEntity>,
  previewCity: TravelerCity,
  strings: AppStrings,
  onSelect: (TravelerCity) -> Unit,
  onRemoveCachedCity: (String) -> Unit,
) {
  if (savedCities.isEmpty()) return
  Column {
    Text(
      text = strings.savedCities,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(6.dp))
    val savedRowState = rememberLazyListState()
    LazyRow(state = savedRowState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(savedCities, key = { it.id }, contentType = { "saved_city_chip" }) { saved ->
        val cityObj = remember(saved.id) { OfflineCities.findById(saved.id) }
        FilterChip(
          selected = previewCity.id == saved.id,
          onClick = { onSelect(cityObj) },
          label = { Text(saved.name) },
          leadingIcon = {
            Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          trailingIcon = {
            IconButton(
              onClick = { onRemoveCachedCity(saved.id) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = strings.cancel,
                modifier = Modifier.size(18.dp),
              )
            }
          },
        )
      }
    }
  }
}

@Composable
private fun CitySearchSection(
  query: String,
  onQueryChange: (String) -> Unit,
  filteredCities: List<TravelerCity>,
  previewCity: TravelerCity,
  strings: AppStrings,
  onSelect: (TravelerCity) -> Unit,
) {
  Column {
    OutlinedTextField(
      value = query,
      onValueChange = onQueryChange,
      label = { Text(strings.searchCity) },
      leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("offline_city_search"),
      shape = RoundedCornerShape(16.dp),
    )
    Spacer(Modifier.height(8.dp))
    val cityRowState = rememberLazyListState()
    LazyRow(state = cityRowState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(filteredCities, key = { it.id }, contentType = { "city_chip" }) { city ->
        FilterChip(
          selected = previewCity.id == city.id,
          onClick = { onSelect(city) },
          label = { Text("${city.name} (${city.country})") },
          modifier = Modifier.testTag("city_chip_${city.id}"),
        )
      }
    }
  }
}

@Composable
private fun CachedScheduleCard(
  day: OfflineScheduleEntity,
  strings: AppStrings,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(day.gregorianDate, style = MaterialTheme.typography.titleMedium)
        Text(day.hijriDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
      }
      Spacer(Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        MiniTimeCol(strings.prayerFajr, day.fajrTime)
        MiniTimeCol(strings.prayerDhuhr, day.dhuhrTime)
        MiniTimeCol(strings.prayerAsr, day.asrTime)
        MiniTimeCol(strings.prayerMaghrib, day.maghribTime)
        MiniTimeCol(strings.prayerIsha, day.ishaTime)
      }
    }
  }
}

@Composable
private fun MiniTimeCol(label: String, time: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(time, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
  }
}
