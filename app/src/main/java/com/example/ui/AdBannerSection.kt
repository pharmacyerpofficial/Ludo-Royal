package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ads.AdMobManager
import com.example.data.AdPlacementConfig
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

@Composable
fun AdBannerSection(
  placementLabel: String,
  adUnitId: String,
  visible: Boolean,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  if (!visible) return

  val isRobolectric = remember { AdMobManager.isRobolectricEnvironment() }
  val safeUnitId = remember(adUnitId) {
    AdPlacementConfig.sanitizeAdUnitId(adUnitId, AdPlacementConfig.DEFAULT_TEST_BANNER_ID)
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag(testTag),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = GoldAccent.copy(alpha = 0.16f),
        ) {
          Text(
            text = "SPONSORED AD",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
        Text(
          text = placementLabel,
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 52.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(ArenaSurfaceElevated),
        contentAlignment = Alignment.Center,
      ) {
        if (isRobolectric) {
          Text(
            text = "Ad Banner Slot • $placementLabel",
            style = MaterialTheme.typography.labelMedium,
            color = ArenaTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        } else {
          AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
              AdMobManager.initialize(ctx)
              AdView(ctx).apply {
                setAdSize(AdSize.BANNER)
                this.adUnitId = safeUnitId
                runCatching { loadAd(AdRequest.Builder().build()) }
              }
            },
            onRelease = { adView ->
              runCatching { adView.destroy() }
            },
          )
        }
      }
    }
  }
}
