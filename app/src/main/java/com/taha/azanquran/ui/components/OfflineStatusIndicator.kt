package com.taha.azanquran.ui.components

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf

/**
 * Observes live internet connectivity changes as a cold [Flow] of booleans
 * (`true` = connected, `false` = offline).
 */
fun ConnectivityManager.observeNetwork(): Flow<Boolean> = callbackFlow {
  val sendCurrentState = {
    val active = runCatching {
      val network = activeNetwork ?: return@runCatching false
      val caps = getNetworkCapabilities(network) ?: return@runCatching false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)
    trySend(active)
  }

  sendCurrentState()

  val callback = object : ConnectivityManager.NetworkCallback() {
    override fun onAvailable(network: Network) {
      trySend(true)
    }

    override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
      val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      trySend(hasInternet)
    }

    override fun onLost(network: Network) {
      sendCurrentState()
    }
  }

  val registered = runCatching {
    val request = NetworkRequest.Builder()
      .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      .build()
    registerNetworkCallback(request, callback)
    true
  }.getOrDefault(false)

  awaitClose {
    if (registered) {
      runCatching { unregisterNetworkCallback(callback) }
    }
  }
}.distinctUntilChanged()

@Composable
fun OfflineStatusIndicator(
  isOffline: Boolean,
  modifier: Modifier = Modifier,
  label: String = "تعمل في وضع الأوفلاين",
) {
  AnimatedVisibility(
    visible = isOffline,
    enter = fadeIn() + expandVertically(),
    exit = fadeOut() + shrinkVertically(),
    modifier = modifier,
  ) {
    Surface(
      color = MaterialTheme.colorScheme.error,
      contentColor = MaterialTheme.colorScheme.onError,
      shape = RoundedCornerShape(8.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp)
        .testTag("offline_status_indicator"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Default.WifiOff,
          contentDescription = label,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onError,
        )
      }
    }
  }
}

@Composable
fun rememberIsNetworkConnected(): State<Boolean> {
  val context = LocalContext.current
  val networkFlow = remember(context) {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    cm?.observeNetwork() ?: flowOf(true)
  }
  return networkFlow.collectAsState(initial = true)
}

@Composable
fun rememberIsDeviceOffline(): State<Boolean> {
  val isConnected by rememberIsNetworkConnected()
  return remember {
    derivedStateOf { !isConnected }
  }
}
