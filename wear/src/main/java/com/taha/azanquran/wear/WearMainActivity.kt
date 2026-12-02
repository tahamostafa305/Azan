package com.taha.azanquran.wear

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material.HorizontalPageIndicator
import androidx.wear.compose.material.PageIndicatorState
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import com.taha.azanquran.wear.theme.TahaWearColors
import com.taha.azanquran.wear.theme.TahaWearTheme
import com.taha.azanquran.wear.tile.WearTileDeepLinks
import com.taha.azanquran.wear.ui.WearNextPrayerPage
import com.taha.azanquran.wear.ui.WearQiblaPage
import com.taha.azanquran.wear.ui.WearSchedulePage
import com.taha.azanquran.wear.ui.WearTasbeehPage
import com.taha.azanquran.wear.ui.WearViewModel

class WearMainActivity : ComponentActivity() {

  private val viewModel: WearViewModel by viewModels()
  private var requestedPageIndex by mutableIntStateOf(0)
  private var navigationRequestNonce by mutableIntStateOf(0)

  private val requestNotificationPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { _ -> }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    applyDeepLinkIntent(intent)
    requestPostNotificationsPermissionIfNeeded()
    setContent {
      TahaWearTheme {
        WearCompanionApp(
          viewModel = viewModel,
          requestedPageIndex = requestedPageIndex,
          navigationRequestNonce = navigationRequestNonce,
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    applyDeepLinkIntent(intent)
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshFromPhone()
  }

  private fun applyDeepLinkIntent(intent: Intent?) {
    val pageKey = intent?.getStringExtra(WearTileDeepLinks.EXTRA_WEAR_PAGE) ?: return
    requestedPageIndex = WearTileDeepLinks.resolvePageIndex(pageKey)
    navigationRequestNonce += 1
  }

  private fun requestPostNotificationsPermissionIfNeeded() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val granted = ContextCompat.checkSelfPermission(
      this,
      Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
    if (!granted) {
      requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }
}

@Composable
private fun WearCompanionApp(
  viewModel: WearViewModel,
  requestedPageIndex: Int,
  navigationRequestNonce: Int,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val pagerState = rememberPagerState(initialPage = requestedPageIndex, pageCount = { 4 })

  LaunchedEffect(navigationRequestNonce, requestedPageIndex) {
    if (navigationRequestNonce > 0 && pagerState.currentPage != requestedPageIndex) {
      pagerState.scrollToPage(requestedPageIndex)
    }
  }

  val pageIndicatorState = remember(pagerState) {
    object : PageIndicatorState {
      override val pageOffset: Float get() = pagerState.currentPageOffsetFraction
      override val selectedPage: Int get() = pagerState.currentPage
      override val pageCount: Int get() = pagerState.pageCount
    }
  }

  Scaffold(
    timeText = { TimeText() },
    vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
    pageIndicator = {
      HorizontalPageIndicator(
        pageIndicatorState = pageIndicatorState,
        modifier = Modifier.padding(bottom = 4.dp),
        selectedColor = TahaWearColors.AmberPrimary,
        unselectedColor = TahaWearColors.MutedSand.copy(alpha = 0.35f),
      )
    },
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(TahaWearColors.OledBlack),
    ) {
      HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
      ) { page ->
        when (page) {
          0 -> WearNextPrayerPage(
            uiState = uiState,
            onSyncNow = { viewModel.refreshFromPhone() },
            onSilenceAzan = { viewModel.silenceAzanOnPhone() },
          )
          1 -> WearSchedulePage(
            uiState = uiState,
            isActive = pagerState.currentPage == 1,
            onSyncNow = { viewModel.refreshFromPhone() },
          )
          2 -> WearQiblaPage(
            qiblaBearingDegrees = uiState.snapshot.qiblaBearingDegrees,
            isActive = pagerState.currentPage == 2,
          )
          else -> WearTasbeehPage(
            uiState = uiState,
            onTapCount = { viewModel.incrementTasbeeh() },
            onCyclePhrase = { viewModel.cycleTasbeehPhrase() },
            onReset = { viewModel.resetTasbeeh() },
          )
        }
      }
    }
  }
}
