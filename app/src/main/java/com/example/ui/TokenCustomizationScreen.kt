package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CoinEconomyCatalog
import com.example.data.LudoStats
import com.example.data.RankRewardSpec
import com.example.data.ShopCategory
import com.example.game.PlayerColor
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
import kotlin.math.sin

private enum class StudioSection {
  TOKENS,
  BOARDS,
  DICE,
}

private enum class StudioStyleFilter(val label: String) {
  ALL("All"),
  WOOD("Wood"),
  NEON("Neon"),
  MARBLE("Marble"),
  RANK("Rank Only"),
  PRESTIGE("25-Win+"),
}

private fun matchesStyleFilter(
  filter: StudioStyleFilter,
  title: String,
  subtitle: String,
  badgeLabel: String,
  cost: Int,
  rankRewardId: String?,
): Boolean {
  val text = "$title $subtitle $badgeLabel".lowercase()
  return when (filter) {
    StudioStyleFilter.ALL -> true
    StudioStyleFilter.WOOD -> "wood" in text || "oak" in text || "bamboo" in text || "mahogany" in text || "walnut" in text || "teak" in text || "ebony" in text
    StudioStyleFilter.NEON -> "neon" in text || "cyber" in text || "plasma" in text
    StudioStyleFilter.MARBLE -> "marble" in text || "carrara" in text || "obsidian" in text
    StudioStyleFilter.RANK -> rankRewardId != null
    StudioStyleFilter.PRESTIGE -> cost >= 2400 || "25-win" in text || "30-win" in text || "35-win" in text || "mythic" in text || "25w" in text
  }
}

@Composable
fun TokenCustomizationScreen(
  stats: LudoStats,
  returnLabel: String = "Apply & Done",
  economyMessage: String? = null,
  onClearEconomyMessage: () -> Unit = {},
  onBack: () -> Unit,
  onUnlockOrEquipItem: (itemId: String, cost: Int, category: ShopCategory) -> Unit,
  onOpenQuestsFromLockedToken: () -> Unit = {},
  onClaimRankReward: (RankRewardSpec) -> Unit = {},
) {
  BackHandler(onBack = onBack)

  var activeSection by remember { mutableStateOf(StudioSection.TOKENS) }
  var styleFilter by remember { mutableStateOf(StudioStyleFilter.ALL) }
  var previewTokenId by remember(stats.equippedTokenStyle) { mutableStateOf(stats.equippedTokenStyle) }
  var previewBoardId by remember(stats.equippedBoardTheme) { mutableStateOf(stats.equippedBoardTheme) }
  var previewDiceId by remember(stats.equippedDiceTheme) { mutableStateOf(stats.equippedDiceTheme) }
  var previewColor by remember { mutableStateOf(PlayerColor.RED) }
  var previewDieFace by remember { mutableIntStateOf(5) }
  var bounceTick by remember { mutableIntStateOf(0) }
  var diceSpinTick by remember { mutableIntStateOf(0) }
  val bounceAnim = remember { Animatable(1f) }
  val dieSpinAnim = remember { Animatable(1f) }

  LaunchedEffect(bounceTick) {
    if (bounceTick > 0) {
      bounceAnim.snapTo(0.84f)
      bounceAnim.animateTo(
        targetValue = 1f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      )
    }
  }

  LaunchedEffect(diceSpinTick) {
    if (diceSpinTick > 0) {
      dieSpinAnim.snapTo(0f)
      dieSpinAnim.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
      )
    }
  }

  val rankProgressById = remember(stats.rankRewardProgressList) {
    stats.rankRewardProgressList.associateBy { it.spec.id }
  }

  val previewTokenOpt = TOKEN_SKIN_OPTIONS.firstOrNull { it.id == previewTokenId } ?: TOKEN_SKIN_OPTIONS.first()
  val previewBoardOpt = BOARD_SKIN_OPTIONS.firstOrNull { it.id == previewBoardId } ?: BOARD_SKIN_OPTIONS.first()
  val previewDiceOpt = DICE_SKIN_OPTIONS.firstOrNull { it.id == previewDiceId } ?: DICE_SKIN_OPTIONS.first()

  val isTokenOwned = previewTokenOpt.id in stats.unlockedItems ||
    (previewTokenOpt.cost == 0 && previewTokenOpt.questRewardHint == null && previewTokenOpt.rankRewardId == null)
  val isBoardOwned = previewBoardOpt.id in stats.unlockedItems ||
    (previewBoardOpt.cost == 0 && previewBoardOpt.rankRewardId == null)
  val isDiceOwned = previewDiceOpt.id in stats.unlockedItems ||
    (previewDiceOpt.cost == 0 && previewDiceOpt.rankRewardId == null)

  val isTokenEquipped = stats.equippedTokenStyle == previewTokenOpt.id
  val isBoardEquipped = stats.equippedBoardTheme == previewBoardOpt.id
  val isDiceEquipped = stats.equippedDiceTheme == previewDiceOpt.id

  val tokenMinTrophies = CoinEconomyCatalog.requiredTrophiesOf(previewTokenOpt.id)
  val tokenMinWins = CoinEconomyCatalog.requiredWinsOf(previewTokenOpt.id)
  val tokenMilestoneLocked = !isTokenOwned && previewTokenOpt.rankRewardId == null && previewTokenOpt.questRewardHint == null &&
    (stats.leagueTrophies < tokenMinTrophies || stats.quickOnlineWins < tokenMinWins)

  val boardMinTrophies = CoinEconomyCatalog.requiredTrophiesOf(previewBoardOpt.id)
  val boardMinWins = CoinEconomyCatalog.requiredWinsOf(previewBoardOpt.id)
  val boardMilestoneLocked = !isBoardOwned && previewBoardOpt.rankRewardId == null &&
    (stats.leagueTrophies < boardMinTrophies || stats.quickOnlineWins < boardMinWins)

  val diceMinTrophies = CoinEconomyCatalog.requiredTrophiesOf(previewDiceOpt.id)
  val diceMinWins = CoinEconomyCatalog.requiredWinsOf(previewDiceOpt.id)
  val diceMilestoneLocked = !isDiceOwned && previewDiceOpt.rankRewardId == null &&
    (stats.leagueTrophies < diceMinTrophies || stats.quickOnlineWins < diceMinWins)

  val canAffordToken = stats.isBackendEconomySynced && stats.coins >= previewTokenOpt.cost && !tokenMilestoneLocked
  val canAffordBoard = stats.isBackendEconomySynced && stats.coins >= previewBoardOpt.cost && !boardMilestoneLocked
  val canAffordDice = stats.isBackendEconomySynced && stats.coins >= previewDiceOpt.cost && !diceMilestoneLocked

  Scaffold(
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets.safeDrawing,
    bottomBar = {
      Surface(
        color = ArenaSurface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, ArenaOutline),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          val (ctaLabel, ctaEnabled, ctaAction) = when (activeSection) {
            StudioSection.TOKENS -> {
              val rankProg = previewTokenOpt.rankRewardId?.let { rankProgressById[it] }
              when {
                !isTokenOwned && previewTokenOpt.questRewardHint != null ->
                  Triple("Unlock ${previewTokenOpt.title} in Daily Quests", true) { onOpenQuestsFromLockedToken() }
                !isTokenOwned && rankProg != null ->
                  if (rankProg.canClaim) {
                    Triple("Claim ${previewTokenOpt.title} (${rankProg.spec.tierTitle})", true) {
                      onClaimRankReward(rankProg.spec)
                    }
                  } else {
                    Triple("Rank Exclusive: Reach ${previewTokenOpt.rankRequirementLabel ?: rankProg.spec.tierTitle}", false) {}
                  }
                !isTokenOwned ->
                  Triple(
                    when {
                      tokenMilestoneLocked -> "Requires ${CoinEconomyCatalog.requiredMilestoneLabelOf(previewTokenOpt.id) ?: "Milestone"} (${previewTokenOpt.cost} Coins)"
                      canAffordToken -> "Unlock & Equip ${previewTokenOpt.title} (${previewTokenOpt.cost} Coins)"
                      !stats.isBackendEconomySynced -> "Sign in to Unlock (${previewTokenOpt.cost} Coins)"
                      else -> "Need ${previewTokenOpt.cost} Coins"
                    },
                    (canAffordToken || !stats.isBackendEconomySynced) && !tokenMilestoneLocked,
                  ) {
                    onUnlockOrEquipItem(previewTokenOpt.id, previewTokenOpt.cost, ShopCategory.TOKEN)
                  }
                !isTokenEquipped ->
                  Triple("Equip ${previewTokenOpt.title}", true) {
                    onUnlockOrEquipItem(previewTokenOpt.id, previewTokenOpt.cost, ShopCategory.TOKEN)
                  }
                else -> Triple(returnLabel, true, onBack)
              }
            }
            StudioSection.BOARDS -> {
              val rankProg = previewBoardOpt.rankRewardId?.let { rankProgressById[it] }
              when {
                !isBoardOwned && rankProg != null ->
                  if (rankProg.canClaim) {
                    Triple("Claim ${previewBoardOpt.title} (${rankProg.spec.tierTitle})", true) {
                      onClaimRankReward(rankProg.spec)
                    }
                  } else {
                    Triple("Rank Exclusive: Reach ${previewBoardOpt.rankRequirementLabel ?: rankProg.spec.tierTitle}", false) {}
                  }
                !isBoardOwned ->
                  Triple(
                    when {
                      boardMilestoneLocked -> "Requires ${CoinEconomyCatalog.requiredMilestoneLabelOf(previewBoardOpt.id) ?: "Milestone"} (${previewBoardOpt.cost} Coins)"
                      canAffordBoard -> "Unlock & Equip ${previewBoardOpt.title} (${previewBoardOpt.cost} Coins)"
                      !stats.isBackendEconomySynced -> "Sign in to Unlock (${previewBoardOpt.cost} Coins)"
                      else -> "Need ${previewBoardOpt.cost} Coins"
                    },
                    (canAffordBoard || !stats.isBackendEconomySynced) && !boardMilestoneLocked,
                  ) {
                    onUnlockOrEquipItem(previewBoardOpt.id, previewBoardOpt.cost, ShopCategory.BOARD)
                  }
                !isBoardEquipped ->
                  Triple("Equip ${previewBoardOpt.title}", true) {
                    onUnlockOrEquipItem(previewBoardOpt.id, previewBoardOpt.cost, ShopCategory.BOARD)
                  }
                else -> Triple(returnLabel, true, onBack)
              }
            }
            StudioSection.DICE -> {
              val rankProg = previewDiceOpt.rankRewardId?.let { rankProgressById[it] }
              when {
                !isDiceOwned && rankProg != null ->
                  if (rankProg.canClaim) {
                    Triple("Claim ${previewDiceOpt.title} (${rankProg.spec.tierTitle})", true) {
                      onClaimRankReward(rankProg.spec)
                    }
                  } else {
                    Triple("Rank Exclusive: Reach ${previewDiceOpt.rankRequirementLabel ?: rankProg.spec.tierTitle}", false) {}
                  }
                !isDiceOwned ->
                  Triple(
                    when {
                      diceMilestoneLocked -> "Requires ${CoinEconomyCatalog.requiredMilestoneLabelOf(previewDiceOpt.id) ?: "Milestone"} (${previewDiceOpt.cost} Coins)"
                      canAffordDice -> "Unlock & Equip ${previewDiceOpt.title} (${previewDiceOpt.cost} Coins)"
                      !stats.isBackendEconomySynced -> "Sign in to Unlock (${previewDiceOpt.cost} Coins)"
                      else -> "Need ${previewDiceOpt.cost} Coins"
                    },
                    (canAffordDice || !stats.isBackendEconomySynced) && !diceMilestoneLocked,
                  ) {
                    onUnlockOrEquipItem(previewDiceOpt.id, previewDiceOpt.cost, ShopCategory.DICE)
                  }
                !isDiceEquipped ->
                  Triple("Equip ${previewDiceOpt.title}", true) {
                    onUnlockOrEquipItem(previewDiceOpt.id, previewDiceOpt.cost, ShopCategory.DICE)
                  }
                else -> Triple(returnLabel, true, onBack)
              }
            }
          }

          val allEquipped = isTokenEquipped && isBoardEquipped && isDiceEquipped
          Button(
            onClick = ctaAction,
            enabled = ctaEnabled,
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = 580.dp)
              .height(54.dp)
              .testTag("token_custom_apply_button"),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GoldAccent,
              contentColor = Color(0xFF231900),
              disabledContainerColor = ArenaSurfaceElevated,
              disabledContentColor = ArenaTextSecondary,
            ),
          ) {
            Icon(
              imageVector = if (allEquipped) Icons.Rounded.Check else Icons.Rounded.Palette,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = ctaLabel,
              style = MaterialTheme.typography.titleSmall,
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
      boardThemeId = previewBoardId,
      contentModifier = Modifier.padding(innerPadding),
    ) {
      val filteredTokens = remember(styleFilter) {
        TOKEN_SKIN_OPTIONS
          .filter { it.id in SHOP_VISIBLE_TOKEN_IDS }
          .filter { opt ->
            matchesStyleFilter(
              filter = styleFilter,
              title = opt.title,
              subtitle = opt.subtitle,
              badgeLabel = opt.rankRequirementLabel ?: opt.questRewardHint ?: "Default",
              cost = opt.cost,
              rankRewardId = opt.rankRewardId,
            )
          }
      }
      val filteredBoards = remember(styleFilter) {
        BOARD_SKIN_OPTIONS
          .filter { it.id in SHOP_VISIBLE_BOARD_IDS }
          .filter { opt ->
            matchesStyleFilter(
              filter = styleFilter,
              title = opt.title,
              subtitle = opt.subtitle,
              badgeLabel = opt.badgeLabel,
              cost = opt.cost,
              rankRewardId = opt.rankRewardId,
            )
          }
      }
      val filteredDice = remember(styleFilter) {
        DICE_SKIN_OPTIONS
          .filter { it.id in SHOP_VISIBLE_DICE_IDS }
          .filter { opt ->
            matchesStyleFilter(
              filter = styleFilter,
              title = opt.title,
              subtitle = opt.subtitle,
              badgeLabel = opt.badgeLabel,
              cost = opt.cost,
              rankRewardId = opt.rankRewardId,
            )
          }
      }

      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 18.dp)
          .testTag("studio_lazy_list"),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item(key = "studio_top_bar", contentType = "studio_chrome") {
          Column(
            modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
          // Top Bar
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
                onClick = onBack,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("token_custom_back_button"),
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
                  text = "Theme Customizer",
                  style = MaterialTheme.typography.headlineSmall,
                  color = ArenaTextPrimary,
                )
                Text(
                  text = "Boards, Neon Aesthetics, Wooden Dice & Tokens",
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
                modifier = Modifier.testTag("studio_coins_pill"),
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
                .testTag("token_economy_banner"),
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

          // Live Interactive Studio Preview Card (Board + Token + Interactive 3D Cube Die)
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .shadow(12.dp, RoundedCornerShape(24.dp))
              .testTag("token_custom_preview_card"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = ArenaSurface),
            border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.7f)),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .background(
                  Brush.horizontalGradient(
                    colors = listOf(ArenaSurface, ArenaSurfaceElevated),
                  ),
                )
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              // Mini board + hero pawn preview
              Box(
                modifier = Modifier
                  .size(96.dp)
                  .clip(RoundedCornerShape(18.dp))
                  .border(2.dp, previewBoardOpt.accentColor.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
                  .clickable(role = Role.Button) { bounceTick++ }
                  .semantics { contentDescription = "Preview board and pawn" },
                contentAlignment = Alignment.Center,
              ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                  drawBoardThemeMiniPreview(previewBoardId)
                }
                Canvas(
                  modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer {
                      scaleX = bounceAnim.value
                      scaleY = bounceAnim.value
                    },
                ) {
                  drawTokenPiece(
                    center = center,
                    radius = size.minDimension * 0.42f,
                    color = previewColor,
                    tokenStyleId = previewTokenId,
                    isMoving = bounceAnim.value < 0.99f,
                  )
                }
              }

              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Text(
                  text = "LIVE STUDIO PREVIEW",
                  style = MaterialTheme.typography.labelSmall,
                  color = GoldAccent,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${previewTokenOpt.title} • ${previewBoardOpt.title}",
                  style = MaterialTheme.typography.titleSmall,
                  color = ArenaTextPrimary,
                  fontWeight = FontWeight.Bold,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Die: ${previewDiceOpt.title} (${previewDiceOpt.badgeLabel})",
                  style = MaterialTheme.typography.bodySmall,
                  color = previewDiceOpt.accentColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                  PlayerColor.CLASSIC_COLORS.forEach { seatColor ->
                    val pal = seatColor.palette()
                    val selected = previewColor == seatColor
                    Box(
                      modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(pal.primary)
                        .border(
                          width = if (selected) 2.5.dp else 1.dp,
                          color = if (selected) GoldAccent else Color.White.copy(alpha = 0.45f),
                          shape = CircleShape,
                        )
                        .clickable {
                          previewColor = seatColor
                          bounceTick++
                        }
                        .semantics { contentDescription = "Preview ${seatColor.displayName} token" }
                        .testTag("preview_color_${seatColor.name.lowercase()}"),
                    )
                  }
                }
              }

              // Interactive 3D Cube Die Preview (tap to spin!)
              val spinProgress = dieSpinAnim.value
              val diePulse = 1f + sin(spinProgress * PI).toFloat() * 0.12f
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(62.dp)
                    .graphicsLayer {
                      scaleX = diePulse
                      scaleY = diePulse
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(ArenaSurfaceElevated)
                    .border(1.5.dp, previewDiceOpt.accentColor.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button) {
                      previewDieFace = (previewDieFace % 6) + 1
                      diceSpinTick++
                    }
                    .semantics { contentDescription = "Tap to spin 3D die preview" }
                    .padding(6.dp)
                    .testTag("studio_dice_preview"),
                  contentAlignment = Alignment.Center,
                ) {
                  Canvas(modifier = Modifier.fillMaxSize()) {
                    draw3DDiceCube(
                      frontValue = previewDieFace,
                      diceThemeId = previewDiceId,
                      rotXDeg = 16f - (1f - spinProgress) * 360f,
                      rotYDeg = -18f - (1f - spinProgress) * 360f,
                      rotZDeg = (1f - spinProgress) * 180f,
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

          // Section Toggle: Avatar Tokens vs Board Themes vs Dice Skins
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(ArenaSurface)
              .border(1.dp, ArenaOutline, RoundedCornerShape(16.dp))
              .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(
              StudioSection.TOKENS to ("Tokens" to "tab_token_pieces"),
              StudioSection.BOARDS to ("Boards" to "tab_board_themes"),
              StudioSection.DICE to ("Dice" to "tab_dice_skins"),
            ).forEach { (section, meta) ->
              val (label, tag) = meta
              val selected = activeSection == section
              Surface(
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable(role = Role.Tab) { activeSection = section }
                  .testTag(tag),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) GoldAccent else Color.Transparent,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color(0xFF231900) else ArenaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
        }

        item(key = "studio_filter_chips", contentType = "studio_filters") {
          Row(
            modifier = Modifier
              .widthIn(max = 580.dp)
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            StudioStyleFilter.entries.forEach { filter ->
              val selected = styleFilter == filter
              FilterChip(
                selected = selected,
                onClick = { styleFilter = filter },
                label = {
                  Text(
                    text = filter.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                },
                modifier = Modifier.testTag("studio_filter_${filter.name.lowercase()}"),
                colors = FilterChipDefaults.filterChipColors(
                  containerColor = ArenaSurface,
                  labelColor = ArenaTextSecondary,
                  selectedContainerColor = GoldAccent.copy(alpha = 0.22f),
                  selectedLabelColor = GoldAccent,
                ),
                border = FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = ArenaOutline,
                  selectedBorderColor = GoldAccent,
                ),
              )
            }
          }
        }

        when (activeSection) {
          StudioSection.TOKENS -> {
            if (filteredTokens.isEmpty()) {
              item(key = "tokens_empty", contentType = "empty_hint") {
                Box(modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth()) {
                  EmptyFilterHint(onReset = { styleFilter = StudioStyleFilter.ALL })
                }
              }
            }
            items(
              items = filteredTokens,
              key = { "studio_token_${it.id}" },
              contentType = { "studio_token_item" },
            ) { opt ->
              val owned = opt.id in stats.unlockedItems ||
                (opt.cost == 0 && opt.questRewardHint == null && opt.rankRewardId == null)
              val equipped = stats.equippedTokenStyle == opt.id
              val previewing = previewTokenId == opt.id
              val isQuestLocked = !owned && opt.questRewardHint != null
              val rankProg = if (!owned) opt.rankRewardId?.let { rankProgressById[it] } else null
              val minTrophies = CoinEconomyCatalog.requiredTrophiesOf(opt.id)
              val minWins = CoinEconomyCatalog.requiredWinsOf(opt.id)
              val rankGateLocked = !owned && rankProg == null && (stats.leagueTrophies < minTrophies || stats.quickOnlineWins < minWins)
              val canAfford = stats.isBackendEconomySynced && stats.coins >= opt.cost && !rankGateLocked

              Surface(
                modifier = Modifier
                  .widthIn(max = 580.dp)
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(18.dp))
                    .clickable {
                      previewTokenId = opt.id
                      bounceTick++
                    }
                    .testTag("token_option_${opt.id}"),
                  shape = RoundedCornerShape(18.dp),
                  color = when {
                    equipped -> MintSuccess.copy(alpha = 0.12f)
                    previewing -> GoldAccent.copy(alpha = 0.10f)
                    else -> ArenaSurface
                  },
                  border = BorderStroke(
                    width = if (equipped || previewing) 1.6.dp else 1.dp,
                    color = when {
                      equipped -> MintSuccess
                      previewing -> GoldAccent
                      else -> ArenaOutline
                    },
                  ),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(opt.swatchColor)
                        .border(1.5.dp, opt.accentColor.copy(alpha = 0.8f), RoundedCornerShape(14.dp)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        drawTokenPiece(
                          center = center,
                          radius = size.minDimension * 0.44f,
                          color = previewColor,
                          tokenStyleId = opt.id,
                        )
                      }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = opt.title,
                          style = MaterialTheme.typography.titleSmall,
                          color = ArenaTextPrimary,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        if (opt.rankRequirementLabel != null) {
                          StudioTagChip(label = opt.rankRequirementLabel, accent = opt.accentColor)
                        } else if (opt.cost >= 2400) {
                          StudioTagChip(label = "25-Win", accent = GoldAccent)
                        }
                      }
                      Text(
                        text = opt.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }

                    Button(
                      onClick = {
                        previewTokenId = opt.id
                        bounceTick++
                        when {
                          isQuestLocked -> onOpenQuestsFromLockedToken()
                          rankProg != null -> if (rankProg.canClaim) onClaimRankReward(rankProg.spec)
                          equipped -> Unit
                          owned || canAfford || !stats.isBackendEconomySynced ->
                            onUnlockOrEquipItem(opt.id, opt.cost, ShopCategory.TOKEN)
                        }
                      },
                      enabled = !equipped && (owned || canAfford || isQuestLocked || rankProg?.canClaim == true || (!stats.isBackendEconomySynced && rankProg == null)),
                      modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("token_action_${opt.id}"),
                      shape = RoundedCornerShape(12.dp),
                      colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                          isQuestLocked -> Color(0xFFC084FC)
                          owned -> ArenaSurfaceElevated
                          else -> GoldAccent
                        },
                        contentColor = when {
                          isQuestLocked -> Color.White
                          owned -> ArenaTextPrimary
                          else -> Color(0xFF231900)
                        },
                        disabledContainerColor = if (equipped) MintSuccess.copy(alpha = 0.22f) else ArenaSurfaceElevated,
                        disabledContentColor = if (equipped) MintSuccess else ArenaTextSecondary,
                      ),
                    ) {
                      when {
                        equipped -> {
                          Icon(imageVector = Icons.Rounded.Check, contentDescription = "Equipped", modifier = Modifier.size(16.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("Equipped", style = MaterialTheme.typography.labelMedium)
                        }
                        owned -> Text("Equip", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        isQuestLocked -> {
                          Icon(imageVector = Icons.Rounded.TaskAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("Quest", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        rankProg != null -> {
                          Icon(
                            imageVector = if (rankProg.canClaim) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                          )
                          Spacer(modifier = Modifier.width(4.dp))
                          Text(
                            text = if (rankProg.canClaim) "Claim" else opt.rankRequirementLabel ?: "Rank",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                          )
                        }
                        !stats.isBackendEconomySynced -> Text("Sign in", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        rankGateLocked -> {
                          Icon(imageVector = Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("${CoinEconomyCatalog.requiredRankLabelOf(opt.id) ?: "Champion II"} • ${opt.cost}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        else -> {
                          Icon(imageVector = if (canAfford) Icons.Rounded.MonetizationOn else Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("${opt.cost}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                      }
                    }
                  }
                }
            }
          }

          StudioSection.BOARDS -> {
            if (filteredBoards.isEmpty()) {
              item(key = "boards_empty", contentType = "empty_hint") {
                Box(modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth()) {
                  EmptyFilterHint(onReset = { styleFilter = StudioStyleFilter.ALL })
                }
              }
            }
            items(
              items = filteredBoards,
              key = { "studio_board_${it.id}" },
              contentType = { "studio_board_item" },
            ) { opt ->
              val owned = opt.id in stats.unlockedItems || (opt.cost == 0 && opt.rankRewardId == null)
              val equipped = stats.equippedBoardTheme == opt.id
              val previewing = previewBoardId == opt.id
              val rankProg = if (!owned) opt.rankRewardId?.let { rankProgressById[it] } else null
              val minTrophies = CoinEconomyCatalog.requiredTrophiesOf(opt.id)
              val minWins = CoinEconomyCatalog.requiredWinsOf(opt.id)
              val rankGateLocked = !owned && rankProg == null && (stats.leagueTrophies < minTrophies || stats.quickOnlineWins < minWins)
              val canAfford = stats.isBackendEconomySynced && stats.coins >= opt.cost && !rankGateLocked

              Surface(
                modifier = Modifier
                  .widthIn(max = 580.dp)
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(18.dp))
                    .clickable {
                      previewBoardId = opt.id
                      bounceTick++
                    }
                    .testTag("board_custom_option_${opt.id}"),
                  shape = RoundedCornerShape(18.dp),
                  color = when {
                    equipped -> MintSuccess.copy(alpha = 0.12f)
                    previewing -> GoldAccent.copy(alpha = 0.10f)
                    else -> ArenaSurface
                  },
                  border = BorderStroke(
                    width = if (equipped || previewing) 1.6.dp else 1.dp,
                    color = when {
                      equipped -> MintSuccess
                      previewing -> GoldAccent
                      else -> ArenaOutline
                    },
                  ),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, opt.accentColor.copy(alpha = 0.85f), RoundedCornerShape(14.dp)),
                    ) {
                      Canvas(modifier = Modifier.fillMaxSize()) {
                        drawBoardThemeMiniPreview(opt.id)
                      }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = opt.title,
                          style = MaterialTheme.typography.titleSmall,
                          color = ArenaTextPrimary,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        StudioTagChip(label = opt.badgeLabel, accent = opt.accentColor)
                      }
                      Text(
                        text = opt.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }

                    Button(
                      onClick = {
                        previewBoardId = opt.id
                        bounceTick++
                        when {
                          rankProg != null -> if (rankProg.canClaim) onClaimRankReward(rankProg.spec)
                          !equipped && (owned || canAfford || !stats.isBackendEconomySynced) ->
                            onUnlockOrEquipItem(opt.id, opt.cost, ShopCategory.BOARD)
                        }
                      },
                      enabled = !equipped && (owned || canAfford || rankProg?.canClaim == true || (!stats.isBackendEconomySynced && rankProg == null)),
                      modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("board_custom_action_${opt.id}"),
                      shape = RoundedCornerShape(12.dp),
                      colors = ButtonDefaults.buttonColors(
                        containerColor = if (owned) ArenaSurfaceElevated else GoldAccent,
                        contentColor = if (owned) ArenaTextPrimary else Color(0xFF231900),
                        disabledContainerColor = if (equipped) MintSuccess.copy(alpha = 0.22f) else ArenaSurfaceElevated,
                        disabledContentColor = if (equipped) MintSuccess else ArenaTextSecondary,
                      ),
                    ) {
                      when {
                        equipped -> {
                          Icon(imageVector = Icons.Rounded.Check, contentDescription = "Equipped", modifier = Modifier.size(16.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("Equipped", style = MaterialTheme.typography.labelMedium)
                        }
                        owned -> Text("Equip", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        rankProg != null -> {
                          Icon(
                            imageVector = if (rankProg.canClaim) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                          )
                          Spacer(modifier = Modifier.width(4.dp))
                          Text(
                            text = if (rankProg.canClaim) "Claim" else opt.rankRequirementLabel ?: "Rank",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                          )
                        }
                        !stats.isBackendEconomySynced -> Text("Sign in", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        rankGateLocked -> {
                          Icon(imageVector = Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("${CoinEconomyCatalog.requiredRankLabelOf(opt.id) ?: "Champion II"} • ${opt.cost}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        else -> {
                          Icon(imageVector = if (canAfford) Icons.Rounded.MonetizationOn else Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("${opt.cost}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                      }
                    }
                  }
                }
            }
          }

          StudioSection.DICE -> {
            if (filteredDice.isEmpty()) {
              item(key = "dice_empty", contentType = "empty_hint") {
                Box(modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth()) {
                  EmptyFilterHint(onReset = { styleFilter = StudioStyleFilter.ALL })
                }
              }
            }
            items(
              items = filteredDice,
              key = { "studio_dice_${it.id}" },
              contentType = { "studio_dice_item" },
            ) { opt ->
              val owned = opt.id in stats.unlockedItems || (opt.cost == 0 && opt.rankRewardId == null)
              val equipped = stats.equippedDiceTheme == opt.id
              val previewing = previewDiceId == opt.id
              val rankProg = if (!owned) opt.rankRewardId?.let { rankProgressById[it] } else null
              val minTrophies = CoinEconomyCatalog.requiredTrophiesOf(opt.id)
              val minWins = CoinEconomyCatalog.requiredWinsOf(opt.id)
              val rankGateLocked = !owned && rankProg == null && (stats.leagueTrophies < minTrophies || stats.quickOnlineWins < minWins)
              val canAfford = stats.isBackendEconomySynced && stats.coins >= opt.cost && !rankGateLocked

              Surface(
                modifier = Modifier
                  .widthIn(max = 580.dp)
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(18.dp))
                    .clickable {
                      previewDiceId = opt.id
                      diceSpinTick++
                    }
                    .testTag("dice_custom_option_${opt.id}"),
                  shape = RoundedCornerShape(18.dp),
                  color = when {
                    equipped -> MintSuccess.copy(alpha = 0.12f)
                    previewing -> GoldAccent.copy(alpha = 0.10f)
                    else -> ArenaSurface
                  },
                  border = BorderStroke(
                    width = if (equipped || previewing) 1.6.dp else 1.dp,
                    color = when {
                      equipped -> MintSuccess
                      previewing -> GoldAccent
                      else -> ArenaOutline
                    },
                  ),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ArenaSurfaceElevated)
                        .border(1.5.dp, opt.accentColor.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                        .padding(6.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Canvas(modifier = Modifier.fillMaxSize()) {
                        draw3DDiceCube(
                          frontValue = if (previewing) previewDieFace else 5,
                          diceThemeId = opt.id,
                          rotXDeg = 16f,
                          rotYDeg = -18f,
                        )
                      }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = opt.title,
                          style = MaterialTheme.typography.titleSmall,
                          color = ArenaTextPrimary,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        StudioTagChip(label = opt.badgeLabel, accent = opt.accentColor)
                      }
                      Text(
                        text = opt.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }

                    Button(
                      onClick = {
                        previewDiceId = opt.id
                        diceSpinTick++
                        when {
                          rankProg != null -> if (rankProg.canClaim) onClaimRankReward(rankProg.spec)
                          !equipped && (owned || canAfford || !stats.isBackendEconomySynced) ->
                            onUnlockOrEquipItem(opt.id, opt.cost, ShopCategory.DICE)
                        }
                      },
                      enabled = !equipped && (owned || canAfford || rankProg?.canClaim == true || (!stats.isBackendEconomySynced && rankProg == null)),
                      modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("dice_custom_action_${opt.id}"),
                      shape = RoundedCornerShape(12.dp),
                      colors = ButtonDefaults.buttonColors(
                        containerColor = if (owned) ArenaSurfaceElevated else GoldAccent,
                        contentColor = if (owned) ArenaTextPrimary else Color(0xFF231900),
                        disabledContainerColor = if (equipped) MintSuccess.copy(alpha = 0.22f) else ArenaSurfaceElevated,
                        disabledContentColor = if (equipped) MintSuccess else ArenaTextSecondary,
                      ),
                    ) {
                      when {
                        equipped -> {
                          Icon(imageVector = Icons.Rounded.Check, contentDescription = "Equipped", modifier = Modifier.size(16.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("Equipped", style = MaterialTheme.typography.labelMedium)
                        }
                        owned -> Text("Equip", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        rankProg != null -> {
                          Icon(
                            imageVector = if (rankProg.canClaim) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                          )
                          Spacer(modifier = Modifier.width(4.dp))
                          Text(
                            text = if (rankProg.canClaim) "Claim" else opt.rankRequirementLabel ?: "Rank",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                          )
                        }
                        !stats.isBackendEconomySynced -> Text("Sign in", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        rankGateLocked -> {
                          Icon(imageVector = Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("${CoinEconomyCatalog.requiredRankLabelOf(opt.id) ?: "Champion II"} • ${opt.cost}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        else -> {
                          Icon(imageVector = if (canAfford) Icons.Rounded.MonetizationOn else Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("${opt.cost}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                      }
                    }
                  }
            }
          }
        }
      }
    }
  }
}
}

@Composable
private fun StudioTagChip(
  label: String,
  accent: Color,
) {
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = accent.copy(alpha = 0.16f),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = accent,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
    )
  }
}

@Composable
private fun EmptyFilterHint(
  onReset: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(role = Role.Button, onClick = onReset),
    shape = RoundedCornerShape(16.dp),
    color = ArenaSurface,
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = "No items match this filter in this tab.",
        style = MaterialTheme.typography.titleSmall,
        color = ArenaTextPrimary,
      )
      Text(
        text = "Tap to show All styles",
        style = MaterialTheme.typography.labelMedium,
        color = GoldAccent,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}
