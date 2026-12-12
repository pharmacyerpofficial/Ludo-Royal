package com.example.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.R
import com.example.data.LudoStats
import com.example.game.PlayerColor
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBackgroundDeep
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.RedPalette
import com.example.ui.theme.palette

@Composable
fun WelcomeScreen(
  stats: LudoStats,
  onPlay: () -> Unit,
  onToggleMusic: (Boolean) -> Unit,
  onToggleSound: (Boolean) -> Unit,
  onToggleVibration: (Boolean) -> Unit,
  onExit: () -> Unit,
) {
  var showSettings by remember { mutableStateOf(false) }
  val modalGuard = rememberModalDismissGuard()

  LudoColorfulBackground(
    boardThemeId = stats.equippedBoardTheme,
    contentModifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 440.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        // Hero Showcase Card
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(28.dp)),
          shape = RoundedCornerShape(28.dp),
          colors = CardDefaults.cardColors(containerColor = ArenaSurface),
          elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
          border = BorderStroke(1.5.dp, ArenaOutline),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(220.dp)
              .background(ArenaSurfaceElevated),
          ) {
            val heroBitmap = rememberHeroBannerBitmap()
            if (heroBitmap != null) {
              Image(
                bitmap = heroBitmap,
                contentDescription = "Ludo Royale hero board",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
              )
            }
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    colors = listOf(
                      Color.Transparent,
                      ArenaBackgroundDeep.copy(alpha = 0.94f),
                    ),
                  ),
                ),
            )
            Column(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                PlayerColor.CLASSIC_COLORS.forEach { color ->
                  Box(
                    modifier = Modifier
                      .size(11.dp)
                      .clip(CircleShape)
                      .background(color.palette().primary)
                      .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                  )
                }
              }
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = GoldAccent,
                textAlign = TextAlign.Center,
              )
              Text(
                text = "2–4 Player Classic Tabletop Ludo",
                style = MaterialTheme.typography.bodyMedium,
                color = ArenaTextSecondary,
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 1. PLAY Button -> tactile 3D push-button look
        Button(
          onClick = onPlay,
          modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .drawBehind {
              drawRoundRect(
                color = Color(0xFF9E7000),
                topLeft = Offset(0f, 4.dp.toPx()),
                size = size,
                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
              )
            }
            .testTag("welcome_play_button"),
          shape = RoundedCornerShape(20.dp),
          elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 10.dp,
            pressedElevation = 3.dp,
          ),
          colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
          ),
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(30.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Play",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        }

        // 2. SETTINGS Button -> Music, Sound, Vibrates
        OutlinedButton(
          onClick = {
            if (modalGuard.canOpen()) showSettings = true
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(8.dp, RoundedCornerShape(18.dp))
            .testTag("welcome_settings_button"),
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.5.dp, ArenaOutline),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ArenaSurface,
            contentColor = ArenaTextPrimary,
          ),
        ) {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = null,
            tint = GoldAccent,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Settings",
            style = MaterialTheme.typography.titleMedium,
          )
        }

        // 3. EXIT Button
        OutlinedButton(
          onClick = onExit,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(6.dp, RoundedCornerShape(18.dp))
            .testTag("welcome_exit_button"),
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.dp, RedPalette.primary.copy(alpha = 0.5f)),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = RedPalette.primary.copy(alpha = 0.14f),
            contentColor = RedPalette.highlight,
          ),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Exit",
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    }

    SettingsDialog(
      visible = showSettings,
      stats = stats,
      onToggleMusic = onToggleMusic,
      onToggleSound = onToggleSound,
      onToggleVibration = onToggleVibration,
      onDismiss = {
        modalGuard.markDismissed()
        showSettings = false
      },
    )
  }
}

@Composable
fun SettingsDialog(
  visible: Boolean,
  stats: LudoStats,
  onToggleMusic: (Boolean) -> Unit,
  onToggleSound: (Boolean) -> Unit,
  onToggleVibration: (Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  LudoModalDialog(
    visible = visible,
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Settings,
          contentDescription = null,
          tint = GoldAccent,
        )
        Text(
          text = "Settings",
          style = MaterialTheme.typography.headlineSmall,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SettingsToggleRow(
          title = "Music",
          subtitle = "Ambient tabletop background melody",
          icon = Icons.Rounded.MusicNote,
          checked = stats.isMusicEnabled,
          onCheckedChange = onToggleMusic,
          testTag = "setting_music_switch",
        )
        HorizontalDivider(color = ArenaOutline.copy(alpha = 0.45f))
        SettingsToggleRow(
          title = "Sound",
          subtitle = "Dice rolls, hops, and capture effects",
          icon = Icons.AutoMirrored.Rounded.VolumeUp,
          checked = !stats.isMuted,
          onCheckedChange = onToggleSound,
          testTag = "setting_sound_switch",
        )
        HorizontalDivider(color = ArenaOutline.copy(alpha = 0.45f))
        SettingsToggleRow(
          title = "Vibrates",
          subtitle = "Haptic feedback on rolls and captures",
          icon = Icons.Rounded.Vibration,
          checked = stats.isVibrationEnabled,
          onCheckedChange = onToggleVibration,
          testTag = "setting_vibrate_switch",
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("settings_close_button"),
      ) {
        Text(text = stringResource(R.string.close), color = GoldAccent)
      }
    },
  )
}

@Composable
private fun SettingsToggleRow(
  title: String,
  subtitle: String,
  icon: ImageVector,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 8.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (checked) GoldAccent else ArenaTextSecondary,
        modifier = Modifier.size(22.dp),
      )
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color(0xFF231900),
        checkedTrackColor = GoldAccent,
        uncheckedThumbColor = ArenaTextSecondary,
        uncheckedTrackColor = ArenaSurfaceElevated,
        uncheckedBorderColor = ArenaOutline,
      ),
    )
  }
}

@Volatile
private var cachedHeroBannerBitmap: ImageBitmap? = null

@Composable
internal fun rememberHeroBannerBitmap(): ImageBitmap? {
  val context = LocalContext.current
  val bitmapState = produceState<ImageBitmap?>(initialValue = cachedHeroBannerBitmap, context) {
    if (value != null) return@produceState
    val decoded = withContext(Dispatchers.IO) {
      runCatching {
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
        BitmapFactory.decodeResource(context.resources, R.drawable.img_ludo_hero, opts)?.asImageBitmap()
      }.getOrNull()
    }
    if (decoded != null) {
      cachedHeroBannerBitmap = decoded
      value = decoded
    }
  }
  return bitmapState.value
}
