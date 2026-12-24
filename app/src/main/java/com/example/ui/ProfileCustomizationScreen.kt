package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LudoStats
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBackgroundDeep
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.palette
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

@Composable
fun ProfileCustomizationScreen(
  stats: LudoStats,
  returnLabel: String = "Save & Continue",
  showsPreGameSyncNote: Boolean = true,
  economyMessage: String? = null,
  onClearEconomyMessage: () -> Unit = {},
  onBack: () -> Unit,
  onSaveLoadout: (playerName: String, avatarId: Int, diceThemeId: String) -> Unit,
  onUnlockAndEquipDice: (diceId: String, cost: Int) -> Unit,
  onUnlockAndEquipAvatar: (avatarShopId: String, cost: Int) -> Unit = { _, _ -> },
  onEquipBadge: (String) -> Unit,
  onOpenTokenCustomization: (() -> Unit)? = null,
) {
  BackHandler(onBack = onBack)

  val focusManager = LocalFocusManager.current
  var draftName by remember(stats.profileName) { mutableStateOf(stats.profileName) }
  var draftAvatarId by remember(stats.avatarId) {
    mutableIntStateOf(stats.avatarId.coerceIn(AVATAR_OPTIONS.indices))
  }
  var draftDiceId by remember(stats.equippedDiceTheme) { mutableStateOf(stats.equippedDiceTheme) }
  var previewDieFace by remember { mutableIntStateOf(5) }
  var bounceTick by remember { mutableIntStateOf(0) }
  val previewSpin = remember { Animatable(1f) }
  val previewDieInteraction = remember { MutableInteractionSource() }
  val isPreviewDiePressed by previewDieInteraction.collectIsPressedAsState()

  LaunchedEffect(bounceTick) {
    if (bounceTick > 0) {
      previewSpin.snapTo(0f)
      previewSpin.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
      )
    }
  }
  val dieScale by animateFloatAsState(
    targetValue = if (isPreviewDiePressed) 0.90f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessHigh,
    ),
    label = "diePreviewBounce",
  )

  val selectedAvatar = avatarOptionFor(draftAvatarId)
  val avatarPal = selectedAvatar.color.palette()
  val effectiveNamePreview = draftName.trim().ifEmpty { "Player 1" }.take(16)
  val selectedDiceOption = DICE_SKIN_OPTIONS.firstOrNull { it.id == draftDiceId } ?: DICE_SKIN_OPTIONS.first()

  Scaffold(
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets.safeDrawing,
    bottomBar = {
      Surface(
        color = ArenaSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, ArenaOutline),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Button(
            onClick = {
              focusManager.clearFocus()
              onSaveLoadout(effectiveNamePreview, draftAvatarId, draftDiceId)
            },
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = 580.dp)
              .height(56.dp)
              .testTag("profile_custom_save_button"),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GoldAccent,
              contentColor = Color(0xFF231900),
            ),
          ) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = null,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = returnLabel,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    },
  ) { innerPadding ->
    LudoColorfulBackground(
      boardThemeId = stats.equippedBoardTheme,
      contentModifier = Modifier.padding(innerPadding),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(
          modifier = Modifier.widthIn(max = 580.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Top Header
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              IconButton(
                onClick = {
                  focusManager.clearFocus()
                  onBack()
                },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("profile_custom_back_button"),
                colors = IconButtonDefaults.iconButtonColors(
                  containerColor = ArenaSurfaceElevated,
                  contentColor = ArenaTextPrimary,
                ),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = "Back",
                )
              }
              Column {
                Text(
                  text = "Player Loadout",
                  style = MaterialTheme.typography.headlineSmall,
                  color = ArenaTextPrimary,
                )
                Text(
                  text = "Customize avatar, name & dice skin",
                  style = MaterialTheme.typography.bodySmall,
                  color = ArenaTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            if (stats.isBackendEconomySynced) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArenaSurfaceElevated,
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("profile_coins_pill"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = "Coins balance",
                    tint = GoldAccent,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "${stats.coins}",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }

          if (!economyMessage.isNullOrBlank()) {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_economy_banner"),
              shape = RoundedCornerShape(14.dp),
              color = ArenaSurface,
              border = BorderStroke(1.dp, GoldAccent),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(imageVector = Icons.Rounded.MonetizationOn, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                Text(
                  text = economyMessage,
                  style = MaterialTheme.typography.bodySmall,
                  color = ArenaTextPrimary,
                  modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClearEconomyMessage, modifier = Modifier.size(48.dp)) {
                  Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Dismiss coin message", tint = ArenaTextSecondary, modifier = Modifier.size(16.dp))
                }
              }
            }
          }

          // Hero Live Pre-Game Preview Card
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .shadow(10.dp, RoundedCornerShape(24.dp))
              .testTag("profile_custom_preview_card"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = ArenaSurface),
            border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.65f)),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .background(
                  Brush.horizontalGradient(
                    colors = listOf(
                      avatarPal.primary.copy(alpha = 0.22f),
                      ArenaSurface,
                      selectedDiceOption.swatchColor.copy(alpha = 0.16f),
                    ),
                  ),
                )
                .padding(16.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(68.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(avatarPal.primary)
                    .border(2.5.dp, GoldAccent, CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = selectedAvatar.icon,
                    contentDescription = "Selected avatar ${selectedAvatar.title}",
                    tint = avatarPal.onPrimary,
                    modifier = Modifier.size(34.dp),
                  )
                }

                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = effectiveNamePreview,
                    style = MaterialTheme.typography.titleLarge,
                    color = ArenaTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${selectedAvatar.title} Emblem • ${selectedDiceOption.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = ArenaSurfaceElevated,
                      border = BorderStroke(1.dp, ArenaOutline),
                    ) {
                      Text(
                        text = stats.rankTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaTextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                    stats.equippedBadge?.let { badge ->
                      ProfileBadgeChip(badge = badge)
                    }
                  }
                }

                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  val spinT = previewSpin.value
                  val spinEase = 1f - (1f - spinT).pow(1.65f)
                  val previewScale = dieScale * (1f + sin(spinT * PI).toFloat() * 0.14f)
                  Box(
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .size(58.dp)
                      .graphicsLayer {
                        scaleX = previewScale
                        scaleY = previewScale
                      }
                      .clip(RoundedCornerShape(14.dp))
                      .background(ArenaSurfaceElevated)
                      .border(1.5.dp, GoldAccent.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                      .clickable(
                        interactionSource = previewDieInteraction,
                        indication = androidx.compose.foundation.LocalIndication.current,
                        role = Role.Button,
                      ) {
                        previewDieFace = (previewDieFace % 6) + 1
                        bounceTick++
                      }
                      .semantics { contentDescription = "Tap to roll preview die" }
                      .padding(6.dp)
                      .testTag("profile_custom_dice_preview"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                      draw3DDiceCube(
                        frontValue = previewDieFace,
                        diceThemeId = draftDiceId,
                        rotXDeg = 14f - (1f - spinEase) * 360f,
                        rotYDeg = -14f - (1f - spinEase) * 360f,
                        rotZDeg = (1f - spinEase) * 180f,
                      )
                    }
                  }
                  Text(
                    text = "Tap Die",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaTextSecondary,
                  )
                }
              }
            }
          }

          // Section 1: Player Name
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = ArenaSurface),
            border = BorderStroke(1.dp, ArenaOutline),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Person,
                  contentDescription = null,
                  tint = GoldAccent,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = "Player Name",
                  style = MaterialTheme.typography.titleMedium,
                  color = ArenaTextPrimary,
                )
              }

              OutlinedTextField(
                value = draftName,
                onValueChange = { draftName = it.take(16) },
                label = { Text("Display Name") },
                placeholder = { Text("Player 1") },
                singleLine = true,
                trailingIcon = {
                  if (draftName.isNotEmpty()) {
                    IconButton(
                      onClick = { draftName = "" },
                      modifier = Modifier.size(48.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = "Clear player name",
                        tint = ArenaTextSecondary,
                      )
                    }
                  }
                },
                keyboardOptions = KeyboardOptions(
                  capitalization = KeyboardCapitalization.Words,
                  imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                  onDone = { focusManager.clearFocus() },
                ),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = GoldAccent,
                  unfocusedBorderColor = ArenaOutline,
                  focusedTextColor = ArenaTextPrimary,
                  unfocusedTextColor = ArenaTextPrimary,
                  focusedLabelColor = GoldAccent,
                  unfocusedLabelColor = ArenaTextSecondary,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("profile_custom_name_input"),
              )

              if (showsPreGameSyncNote) {
                Text(
                  text = "Updates Player 1 in Offline Setup, Tournament Cup, Online & Bluetooth lobbies.",
                  style = MaterialTheme.typography.bodySmall,
                  color = ArenaTextSecondary,
                )
              }
            }
          }

          // Section 2: Custom Avatar Icons (12 icons in 4x3 grid)
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = ArenaSurface),
            border = BorderStroke(1.dp, ArenaOutline),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Custom Avatar Icon",
                  style = MaterialTheme.typography.titleMedium,
                  color = ArenaTextPrimary,
                )
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = GoldAccent.copy(alpha = 0.16f),
                ) {
                  Text(
                    text = selectedAvatar.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }

              AVATAR_OPTIONS.filter { it.shopId == null }.chunked(4).forEach { rowOptions ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  rowOptions.forEach { option ->
                    val isSelected = draftAvatarId == option.id
                    val isOwned = option.shopId == null ||
                      option.shopId in stats.unlockedItems ||
                      option.cost == 0
                    val canAfford = !isOwned && stats.isBackendEconomySynced && stats.coins >= option.cost
                    val optionPal = option.color.palette()
                    Surface(
                      modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 82.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = isOwned || canAfford, role = Role.Button) {
                          if (isOwned) {
                            draftAvatarId = option.id
                          } else if (canAfford && option.shopId != null) {
                            onUnlockAndEquipAvatar(option.shopId, option.cost)
                          }
                        }
                        .testTag("profile_custom_avatar_${option.id}"),
                      shape = RoundedCornerShape(16.dp),
                      color = when {
                        isSelected -> optionPal.primary.copy(alpha = 0.2f)
                        !isOwned -> ArenaSurfaceElevated.copy(alpha = 0.72f)
                        else -> ArenaSurfaceElevated
                      },
                      border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = when {
                          isSelected -> GoldAccent
                          !isOwned && canAfford -> GoldAccent.copy(alpha = 0.55f)
                          else -> ArenaOutline
                        },
                      ),
                    ) {
                      Column(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Box(
                          modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) optionPal.primary else ArenaSurface),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(
                            imageVector = option.icon,
                            contentDescription = option.title,
                            tint = when {
                              isSelected -> optionPal.onPrimary
                              isOwned -> optionPal.highlight
                              else -> ArenaTextSecondary
                            },
                            modifier = Modifier.size(20.dp),
                          )
                        }
                        Text(
                          text = option.title,
                          style = MaterialTheme.typography.labelSmall,
                          color = if (isSelected) GoldAccent else ArenaTextSecondary,
                          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        if (!isOwned) {
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                          ) {
                            Icon(
                              imageVector = if (canAfford) Icons.Rounded.MonetizationOn else Icons.Rounded.Lock,
                              contentDescription = if (canAfford) "Unlock for ${option.cost} Coins" else "Locked",
                              tint = if (canAfford) GoldAccent else ArenaTextSecondary,
                              modifier = Modifier.size(11.dp),
                            )
                            Text(
                              text = "${option.cost}",
                              style = MaterialTheme.typography.labelSmall,
                              color = if (canAfford) GoldAccent else ArenaTextSecondary,
                              fontWeight = FontWeight.Bold,
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          // Section 3: Custom Dice Skins
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = ArenaSurface),
            border = BorderStroke(1.dp, ArenaOutline),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Casino,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = "Custom Dice Skin",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArenaTextPrimary,
                  )
                }
                Text(
                  text = selectedDiceOption.title,
                  style = MaterialTheme.typography.labelMedium,
                  color = MintSuccess,
                  fontWeight = FontWeight.Bold,
                )
              }

              DICE_SKIN_OPTIONS.filter { it.id in SHOP_VISIBLE_DICE_IDS }.forEach { skin ->
                val isOwned = skin.id in stats.unlockedItems || (skin.cost == 0 && skin.rankRewardId == null)
                val minTrophies = com.example.data.CoinEconomyCatalog.requiredTrophiesOf(skin.id)
                val minWins = com.example.data.CoinEconomyCatalog.requiredWinsOf(skin.id)
                val isRankLocked = !isOwned && (skin.rankRewardId != null || stats.leagueTrophies < minTrophies || stats.quickOnlineWins < minWins)
                val isSelected = draftDiceId == skin.id
                val canAfford = !isRankLocked && stats.isBackendEconomySynced && stats.coins >= skin.cost

                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 66.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = isOwned || canAfford, role = Role.Button) {
                      if (isOwned) {
                        draftDiceId = skin.id
                        bounceTick++
                      } else if (canAfford) {
                        onUnlockAndEquipDice(skin.id, skin.cost)
                        bounceTick++
                      }
                    }
                    .testTag("profile_custom_dice_${skin.id}"),
                  shape = RoundedCornerShape(16.dp),
                  color = if (isSelected) MintSuccess.copy(alpha = 0.14f) else ArenaSurfaceElevated,
                  border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = when {
                      isSelected -> MintSuccess
                      isOwned -> ArenaOutline
                      canAfford -> GoldAccent.copy(alpha = 0.45f)
                      else -> ArenaOutline.copy(alpha = 0.5f)
                    },
                  ),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ArenaSurface)
                        .border(1.5.dp, skin.accentColor, RoundedCornerShape(12.dp))
                        .padding(6.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Canvas(modifier = Modifier.fillMaxSize()) {
                        drawDieFace(
                          value = if (isSelected) previewDieFace else 5,
                          diceThemeId = skin.id,
                        )
                      }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = skin.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = ArenaTextPrimary,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text = skin.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }

                    when {
                      isSelected -> {
                        Surface(
                          shape = RoundedCornerShape(10.dp),
                          color = MintSuccess.copy(alpha = 0.22f),
                          border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.6f)),
                        ) {
                          Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                          ) {
                            Icon(
                              imageVector = Icons.Rounded.Check,
                              contentDescription = null,
                              tint = MintSuccess,
                              modifier = Modifier.size(14.dp),
                            )
                            Text(
                              text = "Selected",
                              style = MaterialTheme.typography.labelMedium,
                              color = MintSuccess,
                              fontWeight = FontWeight.Bold,
                            )
                          }
                        }
                      }
                      isOwned -> {
                        Surface(
                          shape = RoundedCornerShape(10.dp),
                          color = ArenaSurface,
                          border = BorderStroke(1.dp, ArenaOutline),
                        ) {
                          Text(
                            text = if (skin.cost == 0) "Free" else "Owned",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArenaTextPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                          )
                        }
                      }
                      isRankLocked -> {
                        Surface(
                          shape = RoundedCornerShape(10.dp),
                          color = skin.swatchColor.copy(alpha = 0.7f),
                          border = BorderStroke(1.dp, skin.accentColor.copy(alpha = 0.6f)),
                        ) {
                          Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                          ) {
                            Icon(
                              imageVector = Icons.Rounded.Lock,
                              contentDescription = "Rank Exclusive",
                              tint = skin.accentColor,
                              modifier = Modifier.size(14.dp),
                            )
                            Text(
                              text = skin.rankRequirementLabel ?: "Rank",
                              style = MaterialTheme.typography.labelSmall,
                              color = skin.accentColor,
                              fontWeight = FontWeight.Bold,
                            )
                          }
                        }
                      }
                      canAfford -> {
                        Surface(
                          shape = RoundedCornerShape(10.dp),
                          color = GoldAccent,
                        ) {
                          Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                          ) {
                            Icon(
                              imageVector = Icons.Rounded.MonetizationOn,
                              contentDescription = null,
                              tint = Color(0xFF231900),
                              modifier = Modifier.size(14.dp),
                            )
                            Text(
                              text = "${skin.cost}",
                              style = MaterialTheme.typography.labelMedium,
                              color = Color(0xFF231900),
                              fontWeight = FontWeight.Bold,
                            )
                          }
                        }
                      }
                      else -> {
                        Surface(
                          shape = RoundedCornerShape(10.dp),
                          color = ArenaSurface.copy(alpha = 0.7f),
                          border = BorderStroke(1.dp, ArenaOutline.copy(alpha = 0.6f)),
                        ) {
                          Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                          ) {
                            Icon(
                              imageVector = Icons.Rounded.Lock,
                              contentDescription = "Locked",
                              tint = ArenaTextSecondary,
                              modifier = Modifier.size(14.dp),
                            )
                            Text(
                              text = "${skin.cost}",
                              style = MaterialTheme.typography.labelMedium,
                              color = ArenaTextSecondary,
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          if (onOpenTokenCustomization != null) {
            OutlinedButton(
              onClick = onOpenTokenCustomization,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("profile_open_token_board_button"),
              shape = RoundedCornerShape(18.dp),
              border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = ArenaSurface,
                contentColor = GoldAccent,
              ),
            ) {
              Icon(imageVector = Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Theme Customizer Studio (Boards, Dice & Tokens)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          if (stats.unlockedBadges.isNotEmpty()) {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(22.dp),
              colors = CardDefaults.cardColors(containerColor = ArenaSurface),
              border = BorderStroke(1.dp, ArenaOutline),
            ) {
              Box(modifier = Modifier.padding(16.dp)) {
                ProfileBadgeSelectorSection(
                  stats = stats,
                  onEquipBadge = onEquipBadge,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun PlayerLoadoutBannerCard(
  stats: LudoStats,
  displayNameOverride: String? = null,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val avatar = avatarOptionFor(stats.avatarId)
  val avatarPal = avatar.color.palette()
  val effectiveName = displayNameOverride?.trim()?.ifEmpty { stats.profileName } ?: stats.profileName
  val boardTitle = boardSkinTitle(stats.equippedBoardTheme)
  val diceTitle = diceSkinTitle(stats.equippedDiceTheme)
  val tokenTitle = tokenSkinTitle(stats.equippedTokenStyle)

  Card(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 64.dp)
      .clip(RoundedCornerShape(18.dp))
      .clickable(role = Role.Button, onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(avatarPal.primary)
          .border(2.dp, GoldAccent, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = avatar.icon,
          contentDescription = "Your avatar ${avatar.title}",
          tint = avatarPal.onPrimary,
          modifier = Modifier.size(22.dp),
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = effectiveName,
            style = MaterialTheme.typography.titleSmall,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = ArenaSurfaceElevated,
          ) {
            Text(
              text = stats.rankTitle,
              style = MaterialTheme.typography.labelSmall,
              color = GoldAccent,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
            )
          }
        }
        Text(
          text = "$boardTitle • $diceTitle • $tokenTitle",
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ArenaSurfaceElevated)
            .border(1.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(3.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            drawDieFace(value = 5, diceThemeId = stats.equippedDiceTheme)
          }
        }
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ArenaSurfaceElevated)
            .border(1.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(3.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            drawTokenPiece(
              center = center,
              radius = size.minDimension * 0.44f,
              color = com.example.game.PlayerColor.RED,
              tokenStyleId = stats.equippedTokenStyle,
            )
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = GoldAccent.copy(alpha = 0.16f),
      ) {
        Text(
          text = "Style",
          style = MaterialTheme.typography.labelMedium,
          color = GoldAccent,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }
  }
}
