package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.credentials.CredentialManager
import com.google.firebase.auth.FirebaseUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import com.example.R
import com.example.ads.AdRestrictionState
import com.example.auth.onGoogleSignInClicked
import com.example.data.AchievementSpec
import com.example.data.AdPlacementConfig
import com.example.data.ClubFeedSnapshot
import com.example.data.DailyMissionType
import com.example.data.FriendRecord
import com.example.data.FriendRequestRecord
import com.example.data.InboxNotificationItem
import com.example.data.LeaderboardEntry
import com.example.data.LiveOpsBannerConfig
import com.example.data.LudoStats
import com.example.data.PlayerValueBreakdown
import com.example.data.RankRewardSpec
import com.example.data.ReportReason
import com.example.data.RoomInviteRecord
import com.example.data.SeasonRecapInfo
import com.example.data.SeasonSystem
import com.example.data.ShopCategory
import com.example.game.PlayerColor
import com.example.security.ProductionLockdownStatus
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBackgroundDeep
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.BluePalette
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GreenPalette
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.ToyboxButton
import com.example.ui.theme.ToyboxCandyGreen
import com.example.ui.theme.ToyboxCandyGreenLip
import com.example.ui.theme.ToyboxCandyOrange
import com.example.ui.theme.ToyboxCandyOrangeLip
import com.example.ui.theme.ToyboxGoldLip
import com.example.ui.theme.ToyboxGreenLip
import com.example.ui.theme.ToyboxIndigoLip
import com.example.ui.theme.ToyboxPanel
import com.example.ui.theme.ToyboxPanelBorder
import com.example.ui.theme.ToyboxPanelBottom
import com.example.ui.theme.ToyboxPanelTop
import com.example.ui.theme.ToyboxPillToggle
import com.example.ui.theme.ToyboxPuffyIceBlue
import com.example.ui.theme.ToyboxPuffyLip
import com.example.ui.theme.ToyboxPuffyWhite
import com.example.ui.theme.ToyboxPurpleLip
import com.example.ui.theme.ToyboxShadowNavy
import com.example.ui.theme.ToyboxStickerInk
import com.example.ui.theme.ToyboxSunnyGold
import com.example.ui.theme.ToyboxSunnyGoldLip
import com.example.ui.theme.ToyboxVanillaCream
import com.example.ui.theme.VibgyorCyan
import com.example.ui.theme.VibgyorGreen
import com.example.ui.theme.VibgyorLavender
import com.example.ui.theme.VibgyorOrange
import com.example.ui.theme.VibgyorRed
import com.example.ui.theme.VibgyorSkyBlue
import com.example.ui.theme.VibgyorYellow
import com.example.ui.theme.darkenColor
import com.example.ui.theme.vibgyorColorAt
import com.example.ui.theme.vibgyorInkFor
import com.example.ui.theme.drawLitPedestal
import com.example.ui.theme.palette
import com.example.ui.theme.rarityForCosmetic

@Composable
internal fun ShopTabContent(
  stats: LudoStats,
  isOnline: Boolean = true,
  adConfig: AdPlacementConfig,
  rewardedAdReady: Boolean,
  isWatchingRewardedAd: Boolean,
  onWatchRewardedAd: () -> Unit,
  onPurchaseOrEquip: (itemId: String, cost: Int, category: ShopCategory) -> Unit,
  onClaimRankReward: (RankRewardSpec) -> Unit,
  onOpenRankMilestones: () -> Unit,
  onOpenDailyMissions: () -> Unit,
  onOpenBoardThemes: () -> Unit,
  onOpenTokenCustomization: () -> Unit,
  onPreviewCosmetic: (ShopCosmetic) -> Unit = {},
) {
  var selectedFilter by remember { mutableStateOf(ShopFilterChip.BOARDS) }
  val rankProgressById = remember(stats.rankRewardProgressList) {
    stats.rankRewardProgressList.associateBy { it.spec.id }
  }

  val shownTokens = remember(selectedFilter) {
    when (selectedFilter) {
      ShopFilterChip.TOKENS -> TOKEN_COSMETICS
      ShopFilterChip.RANK -> TOKEN_COSMETICS.filter { it.rankRewardId != null }
      else -> emptyList()
    }
  }

  val shownBoards = remember(selectedFilter) {
    when (selectedFilter) {
      ShopFilterChip.BOARDS -> BOARD_COSMETICS
      ShopFilterChip.RANK -> BOARD_COSMETICS.filter { it.rankRewardId != null }
      else -> emptyList()
    }
  }

  val shownDice = remember(selectedFilter) {
    when (selectedFilter) {
      ShopFilterChip.DICE -> DICE_COSMETICS
      ShopFilterChip.RANK -> DICE_COSMETICS.filter { it.rankRewardId != null }
      else -> emptyList()
    }
  }

  val shownAvatars = remember(selectedFilter) {
    if (selectedFilter == ShopFilterChip.AVATARS) {
      AVATAR_COSMETICS
    } else {
      emptyList()
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("shop_lazy_list"),
    contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "shop_wallet_card", contentType = "shop_wallet") {
      ToyboxPanel(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        borderWidth = 2.dp,
        borderColor = GoldAccent.copy(alpha = 0.72f),
        shadowDepth = 6.dp,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = when {
                  !isOnline -> "Offline — Connect to the internet for Online Wallet & Ads"
                  stats.isBackendEconomySynced -> "Online Wallet Synced • Earn in Random Match & Coin Cups"
                  else -> "Sign in on Profile tab to unlock Coins & Cloud Shop"
                },
                style = MaterialTheme.typography.titleSmall,
                color = ArenaTextPrimary,
              )
              Text(
                text = "Common, Milestone, Unique & Champion items • Backend verified",
                style = MaterialTheme.typography.bodySmall,
                color = ArenaTextSecondary,
              )
            }
            if (isOnline && stats.isBackendEconomySynced) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("shop_coins_balance"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.MonetizationOn,
                  contentDescription = null,
                  tint = GoldAccent,
                  modifier = Modifier.size(22.dp),
                )
                Text(
                  text = "${stats.coins}",
                  style = MaterialTheme.typography.titleLarge,
                  color = GoldAccent,
                )
              }
            }
          }
          ToyboxButton(
            onClick = onOpenDailyMissions,
            faceColor = VibgyorSkyBlue,
            lipColor = darkenColor(VibgyorSkyBlue, 0.72f),
            borderColor = Color.White,
            contentColor = Color.White,
            cornerRadius = 18.dp,
            lipDepth = 6.dp,
            minHeight = 48.dp,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("shop_daily_missions_button"),
          ) {
            Icon(imageVector = Icons.Rounded.TaskAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            val readyCount = stats.totalUnclaimedMissionAndAchievementCount
            val claimLabel = if (readyCount > 0) {
              "Quests & Achievements ($readyCount Ready!)"
            } else {
              "Quests & Achievements (${stats.completedMissionCount}/${DailyMissionType.entries.size} Today)"
            }
            Text(text = claimLabel, style = MaterialTheme.typography.labelLarge, color = GoldAccent)
          }
          ToyboxButton(
            onClick = onOpenTokenCustomization,
            faceColor = GoldAccent,
            lipColor = ToyboxGoldLip,
            borderColor = Color(0xFFFFF3B0),
            contentColor = Color(0xFF231900),
            cornerRadius = 14.dp,
            lipDepth = 5.dp,
            minHeight = 48.dp,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("shop_open_studio_button"),
          ) {
            Icon(imageVector = Icons.Rounded.Palette, contentDescription = null, tint = Color(0xFF231900), modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Open Theme Customizer Studio",
              style = MaterialTheme.typography.labelLarge,
              color = Color(0xFF231900),
            )
          }
        }
      }
    }

    val isAdRestricted = stats.isAdRestrictedAt()
    if (isOnline && adConfig.adsEnabled && adConfig.rewardedCoinsEnabled && isAdRestricted) {
      item(key = "ad_restriction_banner", contentType = "ad_restriction") {
        val remText = AdRestrictionState.formatRemainingDuration(stats.adRestrictionState.remainingMillisAt())
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("ad_restriction_banner"),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = ArenaSurface),
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = GoldAccent)
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Ad Rewards Temporarily Paused ($remText left)",
                style = MaterialTheme.typography.labelLarge,
                color = GoldAccent,
                fontWeight = FontWeight.Bold,
              )
              if (stats.adRestrictionReason.isNotBlank()) {
                Text(
                  text = stats.adRestrictionReason,
                  style = MaterialTheme.typography.bodySmall,
                  color = ArenaTextSecondary,
                )
              }
            }
          }
        }
      }
    } else if (isOnline && adConfig.adsEnabled && adConfig.rewardedCoinsEnabled && rewardedAdReady && !isAdRestricted) {
      item(key = "shop_rewarded_ad_card", contentType = "shop_rewarded_ad") {
        val remaining = (AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY - stats.rewardedAdsClaimedToday).coerceAtLeast(0)
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("shop_rewarded_ad_card"),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = ArenaSurface),
          border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.65f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MintSuccess.copy(alpha = 0.18f))
                .border(1.dp, MintSuccess.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Campaign,
                contentDescription = null,
                tint = MintSuccess,
                modifier = Modifier.size(22.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Free Video Coin Bonus",
                style = MaterialTheme.typography.titleSmall,
                color = ArenaTextPrimary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "+${AdPlacementConfig.REWARDED_AD_COINS} Coins per ad • ${stats.rewardedAdsClaimedToday}/${AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY} claimed today",
                style = MaterialTheme.typography.bodySmall,
                color = ArenaTextSecondary,
              )
            }
            Button(
              onClick = onWatchRewardedAd,
              enabled = !isWatchingRewardedAd && remaining > 0,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("shop_watch_ad_button"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = MintSuccess,
                contentColor = Color(0xFF06210E),
                disabledContainerColor = ArenaSurfaceElevated,
                disabledContentColor = ArenaTextSecondary,
              ),
            ) {
              if (isWatchingRewardedAd) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  color = ArenaTextPrimary,
                  strokeWidth = 2.dp,
                )
              } else {
                Icon(
                  imageVector = Icons.Rounded.PlayArrow,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (remaining > 0) "+${AdPlacementConfig.REWARDED_AD_COINS}" else "Maxed",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }

    item(key = "shop_filter_chips", contentType = "shop_filters") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val filters = remember {
          buildList {
            if (BOARD_COSMETICS.isNotEmpty()) add(ShopFilterChip.BOARDS)
            if (DICE_COSMETICS.isNotEmpty()) add(ShopFilterChip.DICE)
            if (TOKEN_COSMETICS.isNotEmpty()) add(ShopFilterChip.TOKENS)
            if (AVATAR_COSMETICS.isNotEmpty()) add(ShopFilterChip.AVATARS)
            if (
              BOARD_COSMETICS.any { it.rankRewardId != null } ||
              DICE_COSMETICS.any { it.rankRewardId != null } ||
              TOKEN_COSMETICS.any { it.rankRewardId != null }
            ) {
              add(ShopFilterChip.RANK)
            }
          }
        }
        filters.forEachIndexed { idx, chip ->
          val selected = selectedFilter == chip
          val cColor = vibgyorColorAt(idx, filters.size)
          val lip = (3.5f + idx * 1.1f).dp
          ToyboxPillToggle(
            selected = selected,
            onClick = { selectedFilter = chip },
            activeFaceColor = cColor,
            activeLipColor = darkenColor(cColor, 0.70f),
            inactiveFaceColor = ToyboxPuffyWhite,
            inactiveLipColor = ToyboxPuffyLip,
            cornerRadius = 14.dp,
            lipDepth = if (selected) lip + 1.5.dp else lip,
            minHeight = 48.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            modifier = Modifier.testTag("shop_filter_${chip.name.lowercase()}"),
          ) {
            Text(
              text = chip.label,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) vibgyorInkFor(cColor) else ToyboxStickerInk,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
            )
          }
        }
      }
    }

    item(key = "shop_default_only_notice", contentType = "shop_notice") {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("shop_default_only_notice"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ToyboxPuffyWhite),
        border = BorderStroke(1.5.dp, ArenaOutline),
      ) {
        Text(
          text = "Includes Common, Rare, Milestone (25–35 Wins), Unique home-effect tokens, Rank Exclusives, and Champion II Chess (4,000 Coins each). Prices & milestones are verified by the backend.",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
      }
    }

    if (shownTokens.isNotEmpty()) {
      item(key = "shop_tokens_header", contentType = "shop_section_header") {
        Text(
          text = "Token Styles (${shownTokens.size})",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
        )
      }
      val tokenRows = shownTokens.withIndex().toList().chunked(2)
      items(
        items = tokenRows,
        key = { row -> "token_row_${row.first().value.id}" },
        contentType = { "shop_item_grid_row" },
      ) { row ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          row.forEach { (index, item) ->
            val previewColor = PlayerColor.CLASSIC_COLORS[index % PlayerColor.CLASSIC_COLORS.size]
            val owned = item.id in stats.unlockedItems ||
              (item.cost == 0 && item.questRewardHint == null && item.rankRewardId == null)
            val rankProg = if (!owned) item.rankRewardId?.let { rankProgressById[it] } else null
            val minTrophies = com.example.data.CoinEconomyCatalog.requiredTrophiesOf(item.id)
            val minWins = com.example.data.CoinEconomyCatalog.requiredWinsOf(item.id)
            val meetsMilestoneGate = owned || (stats.leagueTrophies >= minTrophies && stats.quickOnlineWins >= minWins)
            Box(modifier = Modifier.weight(1f)) {
              ShopItemCard(
                item = item,
                owned = owned,
                equipped = item.id == stats.equippedTokenStyle,
                canAfford = when {
                  item.questRewardHint != null -> owned
                  rankProg != null -> rankProg.canClaim
                  else -> meetsMilestoneGate && stats.isBackendEconomySynced && stats.coins >= item.cost
                },
                requiresSignIn = !owned && item.cost > 0 && !stats.isBackendEconomySynced,
                rankGateLocked = !owned && !meetsMilestoneGate,
                tokenPreviewColor = previewColor,
                rankReadyToClaim = rankProg?.canClaim == true,
                onPreview = { onPreviewCosmetic(item) },
                onAction = {
                  when {
                    !owned && item.questRewardHint != null -> onOpenDailyMissions()
                    !owned && rankProg != null -> {
                      if (rankProg.canClaim) onClaimRankReward(rankProg.spec) else onOpenRankMilestones()
                    }
                    else -> onPurchaseOrEquip(item.id, item.cost, ShopCategory.TOKEN)
                  }
                },
              )
            }
          }
          if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
      }
    }

    if (shownBoards.isNotEmpty()) {
      item(key = "shop_boards_header", contentType = "shop_section_header") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Board Themes (${shownBoards.size})",
            style = MaterialTheme.typography.titleMedium,
            color = ArenaTextPrimary,
          )
        }
      }
      val boardRows = shownBoards.chunked(2)
      items(
        items = boardRows,
        key = { row -> "board_row_${row.first().id}" },
        contentType = { "shop_item_grid_row" },
      ) { row ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          row.forEach { item ->
            val owned = item.id in stats.unlockedItems || (item.cost == 0 && item.rankRewardId == null)
            val rankProg = if (!owned) item.rankRewardId?.let { rankProgressById[it] } else null
            val minTrophies = com.example.data.CoinEconomyCatalog.requiredTrophiesOf(item.id)
            val minWins = com.example.data.CoinEconomyCatalog.requiredWinsOf(item.id)
            val meetsMilestoneGate = owned || (stats.leagueTrophies >= minTrophies && stats.quickOnlineWins >= minWins)
            Box(modifier = Modifier.weight(1f)) {
              ShopItemCard(
                item = item,
                owned = owned,
                equipped = item.id == stats.equippedBoardTheme,
                canAfford = if (rankProg != null) rankProg.canClaim else (meetsMilestoneGate && stats.isBackendEconomySynced && stats.coins >= item.cost),
                requiresSignIn = !owned && item.cost > 0 && !stats.isBackendEconomySynced,
                rankGateLocked = !owned && !meetsMilestoneGate,
                rankReadyToClaim = rankProg?.canClaim == true,
                onPreview = { onPreviewCosmetic(item) },
                onAction = {
                  if (!owned && rankProg != null) {
                    if (rankProg.canClaim) onClaimRankReward(rankProg.spec) else onOpenRankMilestones()
                  } else {
                    onPurchaseOrEquip(item.id, item.cost, ShopCategory.BOARD)
                  }
                },
              )
            }
          }
          if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
      }
    }

    if (shownDice.isNotEmpty()) {
      item(key = "shop_dice_header", contentType = "shop_section_header") {
        Text(
          text = "Dice Styles (${shownDice.size})",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
        )
      }
      val diceRows = shownDice.chunked(2)
      items(
        items = diceRows,
        key = { row -> "dice_row_${row.first().id}" },
        contentType = { "shop_item_grid_row" },
      ) { row ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          row.forEach { item ->
            val owned = item.id in stats.unlockedItems || (item.cost == 0 && item.rankRewardId == null)
            val rankProg = if (!owned) item.rankRewardId?.let { rankProgressById[it] } else null
            val minTrophies = com.example.data.CoinEconomyCatalog.requiredTrophiesOf(item.id)
            val minWins = com.example.data.CoinEconomyCatalog.requiredWinsOf(item.id)
            val meetsMilestoneGate = owned || (stats.leagueTrophies >= minTrophies && stats.quickOnlineWins >= minWins)
            Box(modifier = Modifier.weight(1f)) {
              ShopItemCard(
                item = item,
                owned = owned,
                equipped = item.id == stats.equippedDiceTheme,
                canAfford = if (rankProg != null) rankProg.canClaim else (meetsMilestoneGate && stats.isBackendEconomySynced && stats.coins >= item.cost),
                requiresSignIn = !owned && item.cost > 0 && !stats.isBackendEconomySynced,
                rankGateLocked = !owned && !meetsMilestoneGate,
                rankReadyToClaim = rankProg?.canClaim == true,
                onPreview = { onPreviewCosmetic(item) },
                onAction = {
                  if (!owned && rankProg != null) {
                    if (rankProg.canClaim) onClaimRankReward(rankProg.spec) else onOpenRankMilestones()
                  } else {
                    onPurchaseOrEquip(item.id, item.cost, ShopCategory.DICE)
                  }
                },
              )
            }
          }
          if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
      }
    }

    if (shownAvatars.isNotEmpty()) {
      item(key = "shop_avatars_header", contentType = "shop_section_header") {
        Text(
          text = "Custom Avatars (${shownAvatars.size})",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
        )
      }
      val avatarRows = shownAvatars.chunked(2)
      items(
        items = avatarRows,
        key = { row -> "avatar_row_${row.first().id}" },
        contentType = { "shop_item_grid_row" },
      ) { row ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          row.forEach { item ->
            val owned = item.id in stats.unlockedItems
            val avatarId = com.example.data.CoinEconomyCatalog.avatarIdForShopItem(item.id)
            val equipped = avatarId != null && stats.avatarId == avatarId
            Box(modifier = Modifier.weight(1f)) {
              ShopItemCard(
                item = item,
                owned = owned,
                equipped = equipped,
                canAfford = stats.isBackendEconomySynced && stats.coins >= item.cost,
                requiresSignIn = !owned && item.cost > 0 && !stats.isBackendEconomySynced,
                onPreview = { onPreviewCosmetic(item) },
                onAction = {
                  onPurchaseOrEquip(item.id, item.cost, ShopCategory.AVATAR)
                },
              )
            }
          }
          if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
internal fun ShopItemCard(
  item: ShopCosmetic,
  owned: Boolean,
  equipped: Boolean,
  canAfford: Boolean,
  requiresSignIn: Boolean = false,
  rankGateLocked: Boolean = false,
  tokenPreviewColor: PlayerColor = PlayerColor.RED,
  rankReadyToClaim: Boolean = false,
  onPreview: (() -> Unit)? = null,
  onAction: () -> Unit,
) {
  val rarity = remember(item.cost, item.questRewardHint, item.rankRewardId) {
    rarityForCosmetic(item.cost, item.questRewardHint, item.rankRewardId)
  }

  ToyboxPanel(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 22.dp,
    borderWidth = 3.dp,
    borderColor = if (equipped) ToyboxCandyGreen else rarity.borderColor,
    topColor = ToyboxPuffyWhite,
    bottomColor = ToyboxPuffyIceBlue,
    shadowColor = if (equipped) ToyboxCandyGreenLip else ToyboxPuffyLip,
    shadowDepth = 6.dp,
    contentPadding = PaddingValues(10.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Top Rarity Tag + Preview Eye (48dp touch target)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(9.dp),
          color = rarity.borderColor,
          border = BorderStroke(2.dp, Color.White),
        ) {
          Text(
            text = item.badgeLabel?.takeIf { it.isNotBlank() } ?: rarity.label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          )
        }
        if (onPreview != null) {
          IconButton(
            onClick = onPreview,
            modifier = Modifier
              .size(48.dp)
              .testTag("shop_preview_${item.id}"),
            colors = IconButtonDefaults.iconButtonColors(
              containerColor = Color.Transparent,
              contentColor = Color(0xFF4F46E5),
            ),
          ) {
            Box(
              modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color(0xFFEEF2FF))
                .border(2.dp, Color.White, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Visibility,
                contentDescription = "Preview ${item.title}",
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      // Lit Collectible Pedestal Showcase
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(90.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(
            brush = Brush.verticalGradient(
              colors = listOf(ToyboxVanillaCream, rarity.borderColor.copy(alpha = 0.20f)),
            ),
          )
          .border(2.dp, Color.White, RoundedCornerShape(16.dp))
          .drawBehind { drawLitPedestal(rarity) },
        contentAlignment = Alignment.Center,
      ) {
        when (item.category) {
          ShopCategory.TOKEN -> {
            Canvas(
              modifier = Modifier
                .size(58.dp)
                .padding(bottom = 10.dp),
            ) {
              drawTokenPiece(
                center = center,
                radius = size.minDimension * 0.45f,
                color = tokenPreviewColor,
                tokenStyleId = item.id,
              )
            }
          }
          ShopCategory.DICE -> {
            Canvas(
              modifier = Modifier
                .size(54.dp)
                .padding(bottom = 8.dp),
            ) {
              drawDieFace(
                value = 5,
                diceThemeId = item.id,
              )
            }
          }
          ShopCategory.BOARD -> {
            Box(
              modifier = Modifier
                .size(58.dp)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(2.5.dp, Color.White, RoundedCornerShape(12.dp)),
            ) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                drawBoardThemeMiniPreview(item.id)
              }
            }
          }
          ShopCategory.AVATAR -> {
            Box(
              modifier = Modifier
                .size(52.dp)
                .padding(bottom = 8.dp)
                .clip(CircleShape)
                .background(item.swatchColor)
                .border(3.dp, Color.White, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = item.avatarIcon ?: Icons.Rounded.Person,
                contentDescription = item.title,
                tint = Color.White,
                modifier = Modifier.size(28.dp),
              )
            }
          }
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleSmall,
          color = ToyboxStickerInk,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = item.subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = Color(0xFF475569),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // Chunky Candy-Gloss Action Button (7.dp darker bottom lip, bouncy spring)
      val isQuestLocked = !owned && item.questRewardHint != null
      val isRankLocked = !owned && item.rankRewardId != null
      val enabled = (equipped || owned || (canAfford && !rankGateLocked) || isQuestLocked || isRankLocked) && !equipped
      val btnFace = when {
        equipped -> ToyboxCandyGreen
        owned -> ToyboxCandyGreen
        isQuestLocked -> VibgyorLavender
        isRankLocked && !rankReadyToClaim -> VibgyorSkyBlue
        rankGateLocked -> Color(0xFF334155)
        else -> ToyboxCandyOrange
      }
      val btnLip = when {
        equipped -> ToyboxCandyGreenLip
        owned -> ToyboxCandyGreenLip
        isQuestLocked -> darkenColor(VibgyorLavender, 0.70f)
        isRankLocked && !rankReadyToClaim -> darkenColor(VibgyorSkyBlue, 0.70f)
        rankGateLocked -> Color(0xFF1E293B)
        else -> ToyboxCandyOrangeLip
      }
      val btnContent = Color.White

      ToyboxButton(
        onClick = onAction,
        enabled = enabled,
        faceColor = if (equipped) Color(0xFF4ADE80) else btnFace,
        lipColor = btnLip,
        borderColor = Color.White,
        contentColor = btnContent,
        cornerRadius = 18.dp,
        lipDepth = 7.dp,
        minHeight = 48.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("shop_item_${item.id}"),
      ) {
        when {
          equipped -> {
            Icon(imageVector = Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Equipped", style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
          }
          owned -> Text("EQUIP", style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
          isQuestLocked -> Text(
            item.questRewardHint.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          isRankLocked -> Text(
            text = if (rankReadyToClaim) "CLAIM" else item.rankRequirementLabel ?: "Rank",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          rankGateLocked -> Text(
            text = "${item.rankRequirementLabel ?: "Champion"} • ${item.cost}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          requiresSignIn -> Text("Sign in", style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
          else -> {
            Icon(imageVector = Icons.Rounded.MonetizationOn, contentDescription = null, tint = ToyboxSunnyGold, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("${item.cost}", style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
          }
        }
      }
    }
  }
}

