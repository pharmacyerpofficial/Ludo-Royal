package com.example.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.OutlinedCandyText
import com.example.ui.theme.RedPalette
import com.example.ui.theme.StickerIconBadge
import com.example.ui.theme.SunnyGoldToyFrame
import com.example.ui.theme.ToyboxButton
import com.example.ui.theme.ToyboxCandyGreen
import com.example.ui.theme.ToyboxCandyGreenLip
import com.example.ui.theme.ToyboxCandyOrange
import com.example.ui.theme.ToyboxCandyOrangeLip
import com.example.ui.theme.ToyboxCherryRed
import com.example.ui.theme.ToyboxCherryRedLip
import com.example.ui.theme.ToyboxPuffyLip
import com.example.ui.theme.ToyboxPuffyWhite
import com.example.ui.theme.ToyboxStickerInk
import com.example.ui.theme.ToyboxSunnyGold
import com.example.ui.theme.ToyboxSunnyGoldFill
import com.example.ui.theme.VibgyorSkyBlue
import com.example.ui.theme.darkenColor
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
        // Hero Showcase framed inside chunky sunny-gold toy-box border featuring the new Ludo Royale logo emblem
        val floatTransition = rememberInfiniteTransition(label = "welcome_logo_float")
        val emblemFloatY by floatTransition.animateFloat(
          initialValue = -3.5f,
          targetValue = 3.5f,
          animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
          ),
          label = "emblem_float_y",
        )
        val emblemTilt by floatTransition.animateFloat(
          initialValue = -2.0f,
          targetValue = 2.0f,
          animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
          ),
          label = "emblem_tilt",
        )

        SunnyGoldToyFrame(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 32.dp,
          contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(258.dp)
              .clip(RoundedCornerShape(26.dp))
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
                      Color(0x332071F8),
                      Color(0xCCFFFDF7),
                      Color(0xF5FFFDF7),
                    ),
                  ),
                ),
            )
            Column(
              modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 18.dp, vertical = 14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Box(
                modifier = Modifier
                  .size(108.dp)
                  .graphicsLayer {
                    translationY = emblemFloatY.dp.toPx()
                    rotationZ = emblemTilt
                  }
                  .shadow(elevation = 14.dp, shape = RoundedCornerShape(30.dp), ambientColor = Color(0x441E3A8A), spotColor = Color(0x661E3A8A))
                  .clip(RoundedCornerShape(30.dp))
                  .background(Color(0xFF2071F8))
                  .border(4.dp, Color.White, RoundedCornerShape(30.dp))
                  .padding(3.dp)
                  .clip(RoundedCornerShape(27.dp))
                  .border(2.5.dp, ToyboxSunnyGoldFill, RoundedCornerShape(27.dp))
                  .testTag("welcome_logo_emblem"),
                contentAlignment = Alignment.Center,
              ) {
                Image(
                  painter = painterResource(id = R.drawable.ic_ludo_emblem),
                  contentDescription = "Ludo Royale logo",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              OutlinedCandyText(
                text = stringResource(R.string.app_name),
                fontSize = 34.sp,
                fillColor = ToyboxSunnyGoldFill,
                outlineColor = Color(0xFF92400E),
                outlineWidthPx = 7f,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                PlayerColor.CLASSIC_COLORS.forEach { color ->
                  Box(
                    modifier = Modifier
                      .size(10.dp)
                      .clip(CircleShape)
                      .background(color.palette().primary)
                      .border(1.8.dp, Color.White, CircleShape),
                  )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "2–4 Player Classic Tabletop Ludo",
                  style = MaterialTheme.typography.bodyMedium,
                  color = ToyboxStickerInk,
                  fontWeight = FontWeight.Bold,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // 1. High-Energy Hero PLAY Button (9.dp 3D bottom lip, squash-and-bounce, bubble pop)
        ToyboxButton(
          onClick = onPlay,
          faceColor = ToyboxCandyOrange,
          lipColor = ToyboxCandyOrangeLip,
          borderColor = Color.White,
          contentColor = Color.White,
          cornerRadius = 28.dp,
          lipDepth = 9.dp,
          minHeight = 66.dp,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("welcome_play_button"),
        ) {
          StickerIconBadge(accentColor = ToyboxSunnyGoldFill, size = 38.dp) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = null,
              tint = ToyboxStickerInk,
              modifier = Modifier.size(24.dp),
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          OutlinedCandyText(
            text = "PLAY",
            fontSize = 26.sp,
            fillColor = Color.White,
            outlineColor = Color(0xFF9A3412),
            outlineWidthPx = 6f,
          )
        }

        // 2. Cheerful Sky-Blue SETTINGS Button
        ToyboxButton(
          onClick = {
            if (modalGuard.canOpen()) showSettings = true
          },
          faceColor = VibgyorSkyBlue,
          lipColor = darkenColor(VibgyorSkyBlue, 0.72f),
          borderColor = Color.White,
          contentColor = Color.White,
          cornerRadius = 22.dp,
          lipDepth = 6.dp,
          minHeight = 52.dp,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("welcome_settings_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          OutlinedCandyText(
            text = "Settings",
            fontSize = 18.sp,
            fillColor = Color.White,
            outlineColor = Color(0xFF1E3A8A),
            outlineWidthPx = 4f,
          )
        }

        // 3. Bright White/Cherry-Red EXIT Button
        ToyboxButton(
          onClick = onExit,
          faceColor = Color.White,
          lipColor = Color(0xFFFCA5A5),
          borderColor = ToyboxCherryRed,
          contentColor = ToyboxCherryRedLip,
          cornerRadius = 20.dp,
          lipDepth = 4.dp,
          minHeight = 48.dp,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("welcome_exit_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
            contentDescription = null,
            tint = ToyboxCherryRedLip,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Exit",
            style = MaterialTheme.typography.titleMedium,
            color = ToyboxCherryRedLip,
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
