package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.WifiOff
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
import androidx.compose.ui.unit.sp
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
import com.example.data.MatchReplay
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
import com.example.ui.theme.CartoonModeIllustration
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldInk
import com.example.ui.theme.GoldInkDeep
import com.example.ui.theme.GreenPalette
import com.example.ui.theme.LocalUiBubblePop
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.OutlinedCandyText
import com.example.ui.theme.PuffySquircleTile
import com.example.ui.theme.StickerIconBadge
import com.example.ui.theme.SunnyGoldToyFrame
import com.example.ui.theme.ToyboxAmberDropShadow
import com.example.ui.theme.ToyboxBlueLip
import com.example.ui.theme.ToyboxButton
import com.example.ui.theme.ToyboxCandyGreen
import com.example.ui.theme.ToyboxCandyGreenLip
import com.example.ui.theme.ToyboxCandyOrange
import com.example.ui.theme.ToyboxCandyOrangeLip
import com.example.ui.theme.ToyboxCherryRed
import com.example.ui.theme.ToyboxCherryRedLip
import com.example.ui.theme.ToyboxGoldLip
import com.example.ui.theme.ToyboxIndigoLip
import com.example.ui.theme.ToyboxPanel
import com.example.ui.theme.ToyboxPanelBorder
import com.example.ui.theme.ToyboxPanelBottom
import com.example.ui.theme.ToyboxPanelTop
import com.example.ui.theme.ToyboxPillToggle
import com.example.ui.theme.ToyboxPuffyLip
import com.example.ui.theme.ToyboxPuffyWhite
import com.example.ui.theme.ToyboxShadowNavy
import com.example.ui.theme.ToyboxStickerInk
import com.example.ui.theme.ToyboxSunnyGold
import com.example.ui.theme.ToyboxSunnyGoldFill
import com.example.ui.theme.ToyboxSunnyGoldLip
import com.example.ui.theme.ToyboxVanillaCream
import com.example.ui.theme.VibgyorCyan
import com.example.ui.theme.VibgyorGreen
import com.example.ui.theme.VibgyorLavender
import com.example.ui.theme.VibgyorOrange
import com.example.ui.theme.VibgyorRed
import com.example.ui.theme.VibgyorSkyBlue
import com.example.ui.theme.VibgyorYellow
import com.example.ui.theme.VibgyorEscalatingTile
import com.example.ui.theme.darkenColor
import com.example.ui.theme.palette
import com.example.ui.theme.vibgyorColorAt
import com.example.ui.theme.vibgyorInkFor

internal data class ShopCosmetic(
  val id: String,
  val title: String,
  val subtitle: String,
  val cost: Int,
  val category: ShopCategory,
  val swatchColor: Color,
  val accentColor: Color,
  val badgeLabel: String? = null,
  val questRewardHint: String? = null,
  val rankRewardId: String? = null,
  val rankRequirementLabel: String? = null,
  val avatarIcon: ImageVector? = null,
)

internal const val DEFAULT_SHOP_BOARD_ID = "board_classic"
internal const val DEFAULT_SHOP_DICE_ID = "dice_ivory"
internal const val DEFAULT_SHOP_TOKEN_ID = "token_classic"

internal val SHOP_VISIBLE_BOARD_IDS: Set<String> = BOARD_SKIN_OPTIONS.map { it.id }.toSet()
internal val SHOP_VISIBLE_DICE_IDS: Set<String> = DICE_SKIN_OPTIONS.map { it.id }.toSet()
internal val SHOP_VISIBLE_TOKEN_IDS: Set<String> = TOKEN_SKIN_OPTIONS.map { it.id }.toSet()

internal val PAID_AVATAR_OPTIONS: List<AvatarOption> = AVATAR_OPTIONS.filter { it.shopId != null }

internal enum class ShopFilterChip(val label: String) {
  BOARDS("Boards"),
  DICE("Dice"),
  TOKENS("Tokens"),
  AVATARS("Avatars"),
  RANK("Rank Exclusives"),
}

internal val AVATAR_COSMETICS: List<ShopCosmetic> = PAID_AVATAR_OPTIONS.map { opt ->
  ShopCosmetic(
    id = opt.shopId.orEmpty(),
    title = opt.title,
    subtitle = opt.subtitle,
    cost = opt.cost,
    category = ShopCategory.AVATAR,
    swatchColor = opt.color.palette().primary,
    accentColor = opt.color.palette().highlight,
    badgeLabel = when {
      opt.cost >= 2500 -> "Legendary"
      opt.cost >= 1800 -> "Epic"
      opt.cost >= 900 -> "Rare"
      else -> "Common"
    },
    avatarIcon = opt.icon,
  )
}

internal val TOKEN_COSMETICS = TOKEN_SKIN_OPTIONS
  .map { opt ->
    val milestoneLabel = com.example.data.CoinEconomyCatalog.requiredMilestoneLabelOf(opt.id)
    val isUnique = com.example.data.CoinEconomyCatalog.isUniqueToken(opt.id)
    ShopCosmetic(
      id = opt.id,
      title = opt.title,
      subtitle = opt.subtitle,
      cost = opt.cost,
      category = ShopCategory.TOKEN,
      swatchColor = opt.swatchColor,
      accentColor = opt.accentColor,
      badgeLabel = when {
        opt.rankRewardId != null -> opt.rankRequirementLabel ?: "Rank"
        opt.questRewardHint != null -> "Quest"
        opt.id == "token_champion_chess_pawn" -> "Champion II"
        isUnique && milestoneLabel != null -> "Unique • $milestoneLabel"
        isUnique && opt.cost > 0 -> "Unique"
        milestoneLabel != null -> milestoneLabel
        opt.cost == 0 -> "Default"
        opt.cost >= 2500 -> "Legendary"
        opt.cost >= 1700 -> "Epic"
        opt.cost >= 1000 -> "Rare"
        else -> "Common"
      },
      questRewardHint = opt.questRewardHint,
      rankRewardId = opt.rankRewardId,
      rankRequirementLabel = opt.rankRequirementLabel ?: milestoneLabel,
    )
  }

internal val BOARD_COSMETICS = BOARD_SKIN_OPTIONS
  .map { opt ->
    val milestoneLabel = com.example.data.CoinEconomyCatalog.requiredMilestoneLabelOf(opt.id)
    ShopCosmetic(
      id = opt.id,
      title = opt.title,
      subtitle = opt.subtitle,
      cost = opt.cost,
      category = ShopCategory.BOARD,
      swatchColor = opt.swatchColor,
      accentColor = opt.accentColor,
      badgeLabel = when {
        opt.rankRewardId != null -> opt.rankRequirementLabel ?: opt.badgeLabel
        milestoneLabel != null -> milestoneLabel
        opt.cost == 0 -> opt.badgeLabel
        else -> opt.badgeLabel
      },
      rankRewardId = opt.rankRewardId,
      rankRequirementLabel = opt.rankRequirementLabel ?: milestoneLabel,
    )
  }

internal val DICE_COSMETICS = DICE_SKIN_OPTIONS
  .map { opt ->
    val milestoneLabel = com.example.data.CoinEconomyCatalog.requiredMilestoneLabelOf(opt.id)
    ShopCosmetic(
      id = opt.id,
      title = opt.title,
      subtitle = opt.subtitle,
      cost = opt.cost,
      category = ShopCategory.DICE,
      swatchColor = opt.swatchColor,
      accentColor = opt.accentColor,
      badgeLabel = when {
        opt.rankRewardId != null -> opt.rankRequirementLabel ?: opt.badgeLabel
        milestoneLabel != null -> milestoneLabel
        opt.cost == 0 -> opt.badgeLabel
        else -> opt.badgeLabel
      },
      rankRewardId = opt.rankRewardId,
      rankRequirementLabel = opt.rankRequirementLabel ?: milestoneLabel,
    )
  }

@Composable
fun PlayHubScreen(
  activeTab: HubTab,
  stats: LudoStats,
  onSelectTab: (HubTab) -> Unit,
  onBackToWelcome: () -> Unit,
  onOpenOfflineSetup: () -> Unit,
  onOpenOnline: () -> Unit,
  onOpenBluetooth: () -> Unit,
  onOpenRules: () -> Unit,
  onToggleMusic: (Boolean) -> Unit,
  onToggleSound: (Boolean) -> Unit,
  onToggleVibration: (Boolean) -> Unit,
  onPurchaseOrEquipShopItem: (itemId: String, cost: Int, category: ShopCategory) -> Unit,
  onClaimDailyMission: (DailyMissionType) -> Unit = {},
  onClaimDailyGrandBonus: () -> Unit = {},
  onClaimAchievement: (AchievementSpec) -> Unit = {},
  onClaimRankReward: (RankRewardSpec) -> Unit = {},
  onClaimDailyLoginReward: () -> Unit = {},
  onResetStats: () -> Unit,
  currentUser: FirebaseUser? = null,
  topLeaderboardEntries: List<LeaderboardEntry> = emptyList(),
  economyMessage: String? = null,
  onClearEconomyMessage: () -> Unit = {},
  onOpenProfileCustomization: () -> Unit = {},
  onOpenTokenCustomization: () -> Unit = {},
  isBackendAdminVerified: Boolean = false,
  adConfig: AdPlacementConfig = AdPlacementConfig(),
  rewardedAdReady: Boolean = false,
  isWatchingRewardedAd: Boolean = false,
  onWatchRewardedAd: () -> Unit = {},
  onOpenAdminConsole: () -> Unit = {},
  onEraseAccountData: (android.content.Context, CredentialManager, (Result<Boolean>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success(false)) },
  onReportPlayer: (reportedUid: String, reportedName: String, reason: ReportReason, details: String, onResult: (Result<String>) -> Unit) -> Unit = { _, _, _, _, cb -> cb(Result.failure(IllegalStateException("Unavailable"))) },
  productionLockdownStatus: ProductionLockdownStatus = ProductionLockdownStatus(),
  liveOpsBanner: LiveOpsBannerConfig? = null,
  inboxItems: List<InboxNotificationItem> = emptyList(),
  unreadInboxCount: Int = 0,
  seasonRecap: SeasonRecapInfo? = null,
  showSeasonRecapDialog: Boolean = false,
  friends: List<FriendRecord> = emptyList(),
  friendRequests: List<FriendRequestRecord> = emptyList(),
  roomInvites: List<RoomInviteRecord> = emptyList(),
  activeWaitingRoomCode: String? = null,
  socialBusy: Boolean = false,
  socialStatusMessage: String? = null,
  clubsSnapshot: ClubFeedSnapshot = ClubFeedSnapshot(),
  clubsBusy: Boolean = false,
  clubsStatusMessage: String? = null,
  onMarkInboxItemRead: (InboxNotificationItem) -> Unit = {},
  onDismissSeasonRecap: () -> Unit = {},
  onSendFriendRequest: (String) -> Unit = {},
  onRespondFriendRequest: (String, Boolean) -> Unit = { _, _ -> },
  onRemoveFriend: (String) -> Unit = {},
  onSendRoomInvite: (String, String) -> Unit = { _, _ -> },
  onRespondRoomInvite: (RoomInviteRecord, Boolean) -> Unit = { _, _ -> },
  onRefreshPresence: () -> Unit = {},
  onRefreshClubs: (String) -> Unit = {},
  onCreateClub: (String, String, String, Int) -> Unit = { _, _, _, _ -> },
  onJoinClub: (String) -> Unit = {},
  onLeaveClub: () -> Unit = {},
  onSendClubMessage: (String, String) -> Unit = { _, _ -> },
  onQuickStartMatch: (QuickPlayMode, QuickRulePreset) -> Unit = { _, _ -> },
  onOpenTournament: () -> Unit = {},
  onChallengePlayer: (String, String) -> Unit = { _, _ -> },
  playerSearchResults: List<com.example.data.PlayerSearchResult> = emptyList(),
  playerSearchBusy: Boolean = false,
  onSearchPlayers: (String) -> Unit = {},
  onClearPlayerSearch: () -> Unit = {},
  recentReplays: List<MatchReplay> = emptyList(),
  onOpenReplay: (MatchReplay) -> Unit = {},
  isOnline: Boolean = rememberIsOnline(),
) {
  val context = LocalContext.current
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var showSettings by remember { mutableStateOf(false) }
  var showConfirmResetStats by remember { mutableStateOf(false) }
  var showDailyMissions by remember { mutableStateOf(false) }
  var showDailyLoginDialog by remember { mutableStateOf(false) }
  var showBoardThemes by remember { mutableStateOf(false) }
  var showPrivacyPolicy by remember { mutableStateOf(false) }
  var showDeleteAccountDialog by remember { mutableStateOf(false) }
  var showInboxDialog by remember { mutableStateOf(false) }
  var showFriendsDialog by remember { mutableStateOf(false) }
  var showClubsDialog by remember { mutableStateOf(false) }
  var previewCosmetic by remember { mutableStateOf<ShopCosmetic?>(null) }
  var isDeletingAccount by remember { mutableStateOf(false) }
  var deleteAccountError by remember { mutableStateOf<String?>(null) }
  var autoShownDailyLoginSession by rememberSaveable { mutableStateOf(false) }
  val modalGuard = rememberModalDismissGuard()

  val isSignedInSynced = currentUser != null && stats.isBackendEconomySynced
  LaunchedEffect(currentUser?.uid, isOnline, stats.isBackendEconomySynced, stats.canClaimDailyLoginReward) {
    if (currentUser == null || !isOnline) {
      showDailyLoginDialog = false
    } else if (!autoShownDailyLoginSession &&
      stats.isBackendEconomySynced &&
      stats.canClaimDailyLoginReward
    ) {
      autoShownDailyLoginSession = true
      showDailyLoginDialog = true
    }
  }

  BackHandler {
    if (showDeleteAccountDialog && !isDeletingAccount) {
      modalGuard.markDismissed()
      showDeleteAccountDialog = false
    } else if (previewCosmetic != null) {
      modalGuard.markDismissed()
      previewCosmetic = null
    } else if (showClubsDialog) {
      modalGuard.markDismissed()
      showClubsDialog = false
    } else if (showFriendsDialog) {
      modalGuard.markDismissed()
      showFriendsDialog = false
    } else if (showInboxDialog) {
      modalGuard.markDismissed()
      showInboxDialog = false
    } else if (showSeasonRecapDialog) {
      modalGuard.markDismissed()
      onDismissSeasonRecap()
    } else if (showPrivacyPolicy) {
      modalGuard.markDismissed()
      showPrivacyPolicy = false
    } else if (showBoardThemes) {
      modalGuard.markDismissed()
      showBoardThemes = false
    } else if (showDailyLoginDialog) {
      modalGuard.markDismissed()
      showDailyLoginDialog = false
    } else if (showDailyMissions) {
      modalGuard.markDismissed()
      showDailyMissions = false
    } else if (activeTab != HubTab.PLAY) {
      onSelectTab(HubTab.PLAY)
    } else {
      onBackToWelcome()
    }
  }

  val isSignedIn = currentUser != null
  val showOnlineTopActions = isSignedIn && isOnline
  val canShowOnlineNav = isSignedIn && isOnline

  LaunchedEffect(canShowOnlineNav, isSignedIn, activeTab) {
    if (!canShowOnlineNav && (activeTab == HubTab.STATS || activeTab == HubTab.RANK)) {
      onSelectTab(if (isSignedIn) HubTab.PLAY else HubTab.PROFILE)
    }
  }

  LaunchedEffect(showOnlineTopActions, isOnline) {
    if (!showOnlineTopActions) {
      showInboxDialog = false
      showFriendsDialog = false
    }
    if (!isOnline) {
      showClubsDialog = false
      showDailyLoginDialog = false
    }
  }

  LudoColorfulBackground(
    modifier = Modifier.fillMaxSize(),
    boardThemeId = stats.equippedBoardTheme,
  ) {
    val navItems = buildList {
      add(Triple(HubTab.PLAY, "Play", Icons.Rounded.SportsEsports) to "nav_play")
      add(Triple(HubTab.SHOP, "Shop", Icons.Rounded.Storefront) to "nav_shop")
      if (canShowOnlineNav) {
        add(Triple(HubTab.STATS, "Stats", Icons.Rounded.BarChart) to "nav_stats")
        add(Triple(HubTab.RANK, stringResource(R.string.nav_rank_label), Icons.Rounded.Leaderboard) to "nav_rank")
      }
      add(Triple(HubTab.PROFILE, "Profile", Icons.Rounded.Person) to "nav_profile")
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isTabletLayout = maxWidth >= 720.dp
      Row(modifier = Modifier.fillMaxSize()) {
        val bubblePop = LocalUiBubblePop.current
        if (isTabletLayout) {
          NavigationRail(
            containerColor = Color.White,
            contentColor = ToyboxStickerInk,
            modifier = Modifier
              .windowInsetsPadding(WindowInsets.safeDrawing)
              .testTag("hub_nav_rail"),
          ) {
            Spacer(modifier = Modifier.height(12.dp))
            navItems.forEachIndexed { idx, (item, tag) ->
              val (tab, label, icon) = item
              val selected = activeTab == tab
              val tabColor = vibgyorColorAt(idx, navItems.size)
              NavigationRailItem(
                selected = selected,
                onClick = {
                  bubblePop()
                  if (activeTab != tab) onSelectTab(tab)
                },
                icon = {
                  Icon(
                    imageVector = icon,
                    contentDescription = label,
                  )
                },
                label = {
                  Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                  )
                },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = vibgyorInkFor(tabColor),
                  selectedTextColor = darkenColor(tabColor, 0.70f),
                  indicatorColor = tabColor,
                  unselectedIconColor = darkenColor(tabColor, 0.85f),
                  unselectedTextColor = ArenaTextSecondary,
                ),
                modifier = Modifier.testTag(tag),
              )
            }
          }
        }
        Scaffold(
          containerColor = Color.Transparent,
          contentWindowInsets = WindowInsets.safeDrawing,
          modifier = Modifier.weight(1f),
          bottomBar = {
            if (!isTabletLayout) {
              Surface(
                color = Color.White,
                border = BorderStroke(4.dp, ToyboxSunnyGold),
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("hub_bottom_nav"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  navItems.forEachIndexed { idx, (item, tag) ->
                    val (tab, label, icon) = item
                    val selected = activeTab == tab
                    val tabColor = vibgyorColorAt(idx, navItems.size)
                    val tabLip = darkenColor(tabColor, 0.70f)
                    val iconTint = if (selected) vibgyorInkFor(tabColor) else darkenColor(tabColor, 0.82f)
                    Column(
                      modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Tab) {
                          bubblePop()
                          if (activeTab != tab) onSelectTab(tab)
                        }
                        .semantics { this.selected = selected }
                        .padding(vertical = 3.dp)
                        .testTag(tag),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                      Box(
                        modifier = Modifier
                          .width((46 + idx * 2).dp)
                          .height(32.dp)
                          .drawBehind {
                            if (selected) {
                              drawRoundRect(
                                color = tabLip,
                                topLeft = Offset(0f, (2.5f + idx * 0.4f).dp.toPx()),
                                size = size,
                                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                              )
                            }
                          }
                          .clip(RoundedCornerShape(14.dp))
                          .background(if (selected) tabColor else tabColor.copy(alpha = 0.16f))
                          .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) Color.White else tabColor.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                          ),
                        contentAlignment = Alignment.Center,
                      ) {
                        Icon(
                          imageVector = icon,
                          contentDescription = label,
                          tint = iconTint,
                          modifier = Modifier.size((20 + idx * 0.5f).dp),
                        )
                      }
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) darkenColor(tabColor, 0.65f) else ArenaTextSecondary,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }
          },
        ) { innerPadding ->
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding),
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Column(
                modifier = Modifier
                  .widthIn(max = if (isTabletLayout) 900.dp else 580.dp)
                  .fillMaxSize()
                  .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
          // Top Header Bar
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Text(
                text = when (activeTab) {
                  HubTab.PLAY -> stringResource(R.string.app_name)
                  HubTab.SHOP -> "Royal Shop"
                  HubTab.STATS -> "Player Stats"
                  HubTab.RANK -> stringResource(R.string.global_rank_title)
                  HubTab.PROFILE -> "Profile"
                },
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                color = ArenaTextPrimary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              if (!isOnline) {
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = Color.White,
                  border = BorderStroke(2.dp, Color(0xFF94A3B8)),
                  modifier = Modifier.testTag("hub_offline_badge"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.WifiOff,
                      contentDescription = "Offline mode",
                      tint = Color(0xFF475569),
                      modifier = Modifier.size(14.dp),
                    )
                    Text(
                      text = "Offline",
                      style = MaterialTheme.typography.labelMedium,
                      color = Color(0xFF334155),
                      fontWeight = FontWeight.ExtraBold,
                    )
                  }
                }
              }

              if (isSignedInSynced && isOnline) {
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = Color.White,
                  border = BorderStroke(2.5.dp, ToyboxSunnyGold),
                  modifier = Modifier.testTag("hub_coins_pill"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    StickerIconBadge(accentColor = ToyboxSunnyGold, size = 22.dp) {
                      Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = "Coins",
                        tint = Color(0xFF231900),
                        modifier = Modifier.size(14.dp),
                      )
                    }
                    Text(
                      text = "${stats.coins}",
                      style = MaterialTheme.typography.labelLarge,
                      color = ToyboxStickerInk,
                      fontWeight = FontWeight.ExtraBold,
                    )
                  }
                }
              }

              if (showOnlineTopActions && isBackendAdminVerified && activeTab != HubTab.PROFILE) {
                IconButton(
                  onClick = onOpenAdminConsole,
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("hub_admin_console_button"),
                  colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = ToyboxStickerInk,
                  ),
                ) {
                  Box(
                    modifier = Modifier
                      .size(36.dp)
                      .clip(CircleShape)
                      .background(ToyboxSunnyGoldFill)
                      .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.AdminPanelSettings,
                      contentDescription = "Open Admin Console",
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }

              if (showOnlineTopActions) {
                IconButton(
                  onClick = {
                    if (modalGuard.canOpen()) showInboxDialog = true
                  },
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("hub_inbox_button"),
                  colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = if (unreadInboxCount > 0) GoldInk else ArenaTextPrimary,
                  ),
                ) {
                  Box(
                    modifier = Modifier
                      .size(36.dp)
                      .clip(CircleShape)
                      .background(ArenaSurface)
                      .border(1.5.dp, Color(0xFFE2E8F0), CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                      Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = if (unreadInboxCount > 0) "Inbox ($unreadInboxCount unread)" else "Inbox",
                        modifier = Modifier.size(20.dp),
                      )
                      if (unreadInboxCount > 0) {
                        Box(
                          modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(com.example.ui.theme.RedPalette.primary),
                        )
                      }
                    }
                  }
                }

                IconButton(
                  onClick = {
                    if (modalGuard.canOpen()) {
                      onRefreshPresence()
                      showFriendsDialog = true
                    }
                  },
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("hub_friends_button"),
                  colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = if (roomInvites.isNotEmpty() || friendRequests.isNotEmpty()) GoldInk else ArenaTextPrimary,
                  ),
                ) {
                  Box(
                    modifier = Modifier
                      .size(36.dp)
                      .clip(CircleShape)
                      .background(ArenaSurface)
                      .border(1.5.dp, Color(0xFFE2E8F0), CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.GroupAdd,
                      contentDescription = "Friends and invites",
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }

              if (activeTab != HubTab.PLAY && activeTab != HubTab.RANK) {
                IconButton(
                  onClick = onOpenRules,
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("hub_rules_button"),
                  colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = ArenaTextPrimary,
                  ),
                ) {
                  Box(
                    modifier = Modifier
                      .size(36.dp)
                      .clip(CircleShape)
                      .background(ArenaSurface)
                      .border(1.5.dp, Color(0xFFE2E8F0), CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                      contentDescription = "Ludo rules",
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            }
          }

          val anyBonusDialogOpen = showDailyLoginDialog || showDailyMissions || showBoardThemes
          if (!economyMessage.isNullOrBlank() && !anyBonusDialogOpen) {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("hub_economy_banner"),
              shape = RoundedCornerShape(16.dp),
              color = ArenaSurface,
              border = BorderStroke(1.dp, GoldAccent),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.MonetizationOn,
                  contentDescription = null,
                  tint = GoldAccent,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = economyMessage,
                  style = MaterialTheme.typography.bodySmall,
                  color = ArenaTextPrimary,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = onClearEconomyMessage,
                  modifier = Modifier.size(48.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss coin message",
                    tint = ArenaTextSecondary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }

          // Tab Content
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
          ) {
            if (activeTab == HubTab.SHOP) {
              ShopTabContent(
                stats = stats,
                isOnline = isOnline,
                adConfig = adConfig,
                rewardedAdReady = rewardedAdReady,
                isWatchingRewardedAd = isWatchingRewardedAd,
                onWatchRewardedAd = onWatchRewardedAd,
                onPurchaseOrEquip = onPurchaseOrEquipShopItem,
                onClaimRankReward = onClaimRankReward,
                onOpenRankMilestones = { onSelectTab(HubTab.STATS) },
                onOpenDailyMissions = {
                  if (modalGuard.canOpen()) showDailyMissions = true
                },
                onOpenBoardThemes = {
                  if (modalGuard.canOpen()) showBoardThemes = true
                },
                onOpenTokenCustomization = onOpenTokenCustomization,
                onPreviewCosmetic = { item ->
                  if (modalGuard.canOpen()) previewCosmetic = item
                },
              )
            } else {
              key(activeTab) {
                val tabScrollState = rememberScrollState()
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(tabScrollState)
                    .padding(top = 4.dp, bottom = 16.dp),
                  verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                when (activeTab) {
                  HubTab.PLAY -> {
                    PlayModeContent(
                      stats = stats,
                      isOnline = isOnline,
                      liveOpsBanner = liveOpsBanner,
                      productionLockdownStatus = productionLockdownStatus,
                      myClubName = clubsSnapshot.myClub?.name,
                      onClaimRankReward = onClaimRankReward,
                      onBannerCtaClick = { target ->
                        when (target.lowercase()) {
                          "online", "online_lobby" -> if (isOnline) onOpenOnline()
                          "shop" -> onSelectTab(HubTab.SHOP)
                          "tournaments" -> if (isOnline) onOpenTournament()
                          "inbox" -> if (showOnlineTopActions && modalGuard.canOpen()) showInboxDialog = true
                          else -> Unit
                        }
                      },
                      onOpenOfflineSetup = onOpenOfflineSetup,
                      onOpenOnline = onOpenOnline,
                      onOpenBluetooth = onOpenBluetooth,
                      onOpenClubs = {
                        if (isOnline && modalGuard.canOpen()) {
                          onRefreshClubs("")
                          showClubsDialog = true
                        }
                      },
                      onQuickStartMatch = onQuickStartMatch,
                      onOpenTournament = onOpenTournament,
                    )
                  }
                  HubTab.STATS -> {
                    StatsContent(
                      stats = stats,
                      onRequestResetStats = {
                        if (modalGuard.canOpen()) showConfirmResetStats = true
                      },
                      onClaimRankReward = onClaimRankReward,
                      recentReplays = recentReplays,
                      onOpenReplay = onOpenReplay,
                    )
                  }
                  HubTab.RANK -> {
                    GlobalRankTabContent(
                      currentUser = currentUser,
                      stats = stats,
                      onReportPlayer = onReportPlayer,
                    )
                  }
                  HubTab.PROFILE -> {
                    ProfileTabContent(
                      currentUser = currentUser,
                      isOnline = isOnline,
                      isBackendAdminVerified = isBackendAdminVerified,
                      stats = stats,
                      onOpenProfileCustomization = onOpenProfileCustomization,
                      onOpenTokenCustomization = onOpenTokenCustomization,
                      onOpenSettings = {
                        if (modalGuard.canOpen()) showSettings = true
                      },
                      onOpenAdminConsole = onOpenAdminConsole,
                      onOpenPrivacyPolicy = {
                        if (modalGuard.canOpen()) showPrivacyPolicy = true
                      },
                      onRequestDeleteAccount = {
                        if (modalGuard.canOpen()) {
                          deleteAccountError = null
                          showDeleteAccountDialog = true
                        }
                      },
                    )
                  }
                  HubTab.SHOP -> Unit
                }
                }
              }
            }
          }
        }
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

    LudoModalDialog(
      visible = showConfirmResetStats,
      onDismissRequest = {
        modalGuard.markDismissed()
        showConfirmResetStats = false
      },
      title = { Text(text = stringResource(R.string.reset_stats)) },
      text = { Text(text = stringResource(R.string.reset_stats_confirm)) },
      confirmButton = {
        TextButton(
          onClick = {
            modalGuard.markDismissed()
            showConfirmResetStats = false
            onResetStats()
          },
        ) {
          Text(
            text = stringResource(R.string.confirm),
            color = com.example.ui.theme.RedPalette.highlight,
          )
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            modalGuard.markDismissed()
            showConfirmResetStats = false
          },
        ) {
          Text(text = stringResource(R.string.cancel), color = ArenaTextPrimary)
        }
      },
    )
    DailyQuestsDialog(
      visible = showDailyMissions,
      stats = stats,
      economyMessage = economyMessage,
      onClaimMission = onClaimDailyMission,
      onClaimGrandBonus = onClaimDailyGrandBonus,
      onClaimAchievement = onClaimAchievement,
      onDismiss = {
        modalGuard.markDismissed()
        showDailyMissions = false
        onClearEconomyMessage()
      },
    )
    DailyLoginRewardDialog(
      visible = showOnlineTopActions && showDailyLoginDialog,
      stats = stats,
      economyMessage = economyMessage,
      onClaimReward = onClaimDailyLoginReward,
      onDismiss = {
        modalGuard.markDismissed()
        showDailyLoginDialog = false
        onClearEconomyMessage()
      },
    )
    BoardThemeSelectorDialog(
      visible = showBoardThemes,
      stats = stats,
      economyMessage = economyMessage,
      onSelectOrPurchaseBoardTheme = onPurchaseOrEquipShopItem,
      onOpenThemeStudio = {
        modalGuard.markDismissed()
        showBoardThemes = false
        onClearEconomyMessage()
        onOpenTokenCustomization()
      },
      onDismiss = {
        modalGuard.markDismissed()
        showBoardThemes = false
        onClearEconomyMessage()
      },
    )
    PrivacyPolicyDialog(
      visible = showPrivacyPolicy,
      onDismiss = {
        modalGuard.markDismissed()
        showPrivacyPolicy = false
      },
    )
    DeleteAccountConfirmDialog(
      visible = showDeleteAccountDialog,
      isBusy = isDeletingAccount,
      errorMessage = deleteAccountError,
      onConfirmDelete = {
        isDeletingAccount = true
        deleteAccountError = null
        onEraseAccountData(context, credentialManager) { result ->
          isDeletingAccount = false
          result.onSuccess {
            modalGuard.markDismissed()
            showDeleteAccountDialog = false
          }.onFailure { err ->
            deleteAccountError = err.localizedMessage ?: "Unable to delete account data. Try again."
          }
        }
      },
      onDismiss = {
        if (!isDeletingAccount) {
          modalGuard.markDismissed()
          showDeleteAccountDialog = false
        }
      },
    )
    PlayerInboxDialog(
      visible = showOnlineTopActions && showInboxDialog,
      items = inboxItems,
      onMarkRead = onMarkInboxItemRead,
      onDismiss = {
        modalGuard.markDismissed()
        showInboxDialog = false
      },
    )
    SeasonRecapDialog(
      visible = showSeasonRecapDialog,
      recap = seasonRecap,
      onDismiss = {
        modalGuard.markDismissed()
        onDismissSeasonRecap()
      },
    )
    val suggestedFromLeaderboard = remember(topLeaderboardEntries, currentUser?.uid) {
      topLeaderboardEntries
        .filter { it.userId.isNotBlank() && it.userId != currentUser?.uid && !it.displayName.equals("Deleted Player", ignoreCase = true) }
        .map { entry ->
          com.example.data.PlayerSearchResult(
            uid = entry.userId,
            shortCode = com.example.data.SocialRepository.formatFriendCode(entry.userId),
            displayName = entry.displayName,
            avatarId = entry.avatarId,
            trophies = entry.trophies,
            leagueTitle = entry.leagueTitle,
          )
        }
    }
    FriendsAndInvitesDialog(
      visible = showOnlineTopActions && showFriendsDialog,
      myUid = currentUser?.uid,
      friends = friends,
      friendRequests = friendRequests,
      roomInvites = roomInvites,
      activeWaitingRoomCode = activeWaitingRoomCode,
      isBusy = socialBusy,
      statusMessage = socialStatusMessage,
      suggestedPlayers = suggestedFromLeaderboard,
      searchResults = playerSearchResults,
      isSearching = playerSearchBusy,
      onSearchPlayers = onSearchPlayers,
      onSendFriendRequest = onSendFriendRequest,
      onRespondFriendRequest = onRespondFriendRequest,
      onRemoveFriend = onRemoveFriend,
      onSendRoomInvite = onSendRoomInvite,
      onChallengePlayer = { uid, name ->
        showFriendsDialog = false
        onChallengePlayer(uid, name)
      },
      onRespondRoomInvite = { inv, accept ->
        onRespondRoomInvite(inv, accept)
        if (accept) showFriendsDialog = false
      },
      onDismiss = {
        modalGuard.markDismissed()
        showFriendsDialog = false
        onClearPlayerSearch()
      },
    )
    ClubsDialog(
      visible = isOnline && showClubsDialog,
      myUid = currentUser?.uid,
      snapshot = clubsSnapshot,
      isBusy = clubsBusy,
      statusMessage = clubsStatusMessage,
      onRefresh = onRefreshClubs,
      onCreateClub = onCreateClub,
      onJoinClub = onJoinClub,
      onLeaveClub = onLeaveClub,
      onSendMessage = onSendClubMessage,
      onChallengePlayer = { uid, name ->
        showClubsDialog = false
        onChallengePlayer(uid, name)
      },
      onDismiss = {
        modalGuard.markDismissed()
        showClubsDialog = false
      },
    )
    val activePreview = previewCosmetic
    if (activePreview != null) {
      val pOwned = when (activePreview.category) {
        ShopCategory.AVATAR -> activePreview.id in stats.unlockedItems
        else -> activePreview.id in stats.unlockedItems ||
          (activePreview.cost == 0 && activePreview.questRewardHint == null && activePreview.rankRewardId == null)
      }
      val pEquipped = when (activePreview.category) {
        ShopCategory.TOKEN -> activePreview.id == stats.equippedTokenStyle
        ShopCategory.BOARD -> activePreview.id == stats.equippedBoardTheme
        ShopCategory.DICE -> activePreview.id == stats.equippedDiceTheme
        ShopCategory.AVATAR -> com.example.data.CoinEconomyCatalog.avatarIdForShopItem(activePreview.id) == stats.avatarId
      }
      val pRankProg = if (!pOwned) activePreview.rankRewardId?.let { id -> stats.rankRewardProgressList.firstOrNull { it.spec.id == id } } else null
      val pIsRankExclusive = activePreview.rankRewardId != null
      val pMinTrophies = com.example.data.CoinEconomyCatalog.requiredTrophiesOf(activePreview.id)
      val pMinWins = com.example.data.CoinEconomyCatalog.requiredWinsOf(activePreview.id)
      val pMeetsMilestoneGate = pOwned || pIsRankExclusive || (stats.leagueTrophies >= pMinTrophies && stats.quickOnlineWins >= pMinWins)
      val pMilestoneLockLabel = if (!pOwned && !pIsRankExclusive && !pMeetsMilestoneGate) {
        when {
          stats.leagueTrophies < pMinTrophies ->
            "Requires ${com.example.data.CoinEconomyCatalog.requiredRankLabelOf(activePreview.id) ?: "higher rank"} ($pMinTrophies+)"
          stats.quickOnlineWins < pMinWins ->
            "Requires $pMinWins Online Wins (${stats.quickOnlineWins}/$pMinWins)"
          else -> activePreview.rankRequirementLabel
        }
      } else {
        null
      }
      val pCanAfford = when {
        activePreview.questRewardHint != null -> pOwned
        pRankProg != null -> pRankProg.canClaim
        else -> pMeetsMilestoneGate && stats.isBackendEconomySynced && stats.coins >= activePreview.cost
      }
      CosmeticPreviewDialog(
        visible = true,
        item = CosmeticPreviewItem(
          id = activePreview.id,
          title = activePreview.title,
          subtitle = activePreview.subtitle,
          cost = activePreview.cost,
          category = activePreview.category,
          swatchColor = activePreview.swatchColor,
          accentColor = activePreview.accentColor,
          badgeLabel = activePreview.badgeLabel,
          questRewardHint = activePreview.questRewardHint,
          rankRequirementLabel = activePreview.rankRequirementLabel,
          isRankExclusive = pIsRankExclusive,
          milestoneLockLabel = pMilestoneLockLabel,
          avatarIcon = activePreview.avatarIcon,
        ),
        owned = pOwned,
        equipped = pEquipped,
        canAfford = pCanAfford,
        requiresSignIn = !pOwned && activePreview.cost > 0 && !stats.isBackendEconomySynced,
        equippedBoardThemeId = stats.equippedBoardTheme,
        rankReadyToClaim = pRankProg?.canClaim == true,
        onPrimaryAction = {
          when {
            !pOwned && activePreview.questRewardHint != null -> {
              previewCosmetic = null
              showDailyMissions = true
            }
            !pOwned && pRankProg != null -> {
              previewCosmetic = null
              if (pRankProg.canClaim) onClaimRankReward(pRankProg.spec) else onSelectTab(HubTab.STATS)
            }
            else -> {
              onPurchaseOrEquipShopItem(activePreview.id, activePreview.cost, activePreview.category)
              previewCosmetic = null
            }
          }
        },
        onDismiss = {
          modalGuard.markDismissed()
          previewCosmetic = null
        },
      )
    }
      }
    }
  }
}

@Composable
private fun PlayModeContent(
  stats: LudoStats,
  isOnline: Boolean = true,
  liveOpsBanner: LiveOpsBannerConfig? = null,
  productionLockdownStatus: ProductionLockdownStatus = ProductionLockdownStatus(),
  myClubName: String? = null,
  onClaimRankReward: (RankRewardSpec) -> Unit = {},
  onBannerCtaClick: (String) -> Unit = {},
  onOpenOfflineSetup: () -> Unit,
  onOpenOnline: () -> Unit,
  onOpenBluetooth: () -> Unit,
  onOpenClubs: () -> Unit = {},
  onQuickStartMatch: (QuickPlayMode, QuickRulePreset) -> Unit = { _, _ -> },
  onOpenTournament: () -> Unit = {},
) {
  var selectedMode by rememberSaveable { mutableStateOf(QuickPlayMode.BOTS) }
  var selectedPreset by rememberSaveable { mutableStateOf(QuickRulePreset.BLITZ) }
  var showMoreModes by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(isOnline) {
    if (!isOnline && selectedMode == QuickPlayMode.ONLINE) {
      selectedMode = QuickPlayMode.BOTS
    }
  }

  val isLocalQuickMode = selectedMode == QuickPlayMode.BOTS || selectedMode == QuickPlayMode.PASS_AND_PLAY
  val battleBlocked = selectedMode == QuickPlayMode.ONLINE && productionLockdownStatus.blocked

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (isOnline && liveOpsBanner != null && liveOpsBanner.isActiveAt()) {
      LiveOpsAnnouncementBanner(
        banner = liveOpsBanner,
        onCtaClick = onBannerCtaClick,
      )
    }
    if (productionLockdownStatus.blocked) {
      ProductionLockdownCard(status = productionLockdownStatus)
    }

    // Chunky Glossy Sunny-Gold Toy-Box Frame (6.dp #FACC15 border, 32.dp radius, 3D crown & dice corners)
    SunnyGoldToyFrame(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("hub_arena_battle_card"),
      cornerRadius = 32.dp,
      contentPadding = PaddingValues(14.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Left-to-Right Expanding VIBGYOR Rainbow Mode Tiles (escalating 3.5dp->9dp lip, 1->3 stars + crown badge!)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(7.dp),
          verticalAlignment = Alignment.Bottom,
        ) {
          val modeItems = buildList {
            add(QuickPlayMode.BOTS to "Bots")
            add(QuickPlayMode.PASS_AND_PLAY to "2P Local")
            if (isOnline) {
              add(QuickPlayMode.ONLINE to "Online")
            }
            add(QuickPlayMode.BLUETOOTH to "BT")
          }
          modeItems.forEachIndexed { idx, (mode, shortLabel) ->
            val active = selectedMode == mode
            VibgyorEscalatingTile(
              stepIndex = idx,
              stepCount = modeItems.size,
              selected = active,
              onClick = { selectedMode = mode },
              cornerRadius = 20.dp,
              contentPadding = PaddingValues(vertical = 8.dp, horizontal = 3.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("hub_mode_${mode.name.lowercase()}"),
            ) { _, inkColor ->
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                CartoonModeIllustration(
                  modeKey = mode.name,
                  modifier = Modifier.size((30 + idx * 2).dp),
                )
                Text(
                  text = shortLabel,
                  style = if (idx >= 2) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
                  color = inkColor,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        // Bouncy Left-to-Right VIBGYOR Speed / Preset Pills with escalating bottom lips!
        if (isLocalQuickMode) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
          ) {
            val presets = QuickRulePreset.entries
            presets.forEachIndexed { idx, preset ->
              val active = selectedPreset == preset
              val pColor = vibgyorColorAt(idx, presets.size)
              val lip = (3.5f + idx * 2.2f).dp
              ToyboxPillToggle(
                selected = active,
                onClick = { selectedPreset = preset },
                activeFaceColor = pColor,
                activeLipColor = darkenColor(pColor, 0.70f),
                inactiveFaceColor = ToyboxPuffyWhite,
                inactiveLipColor = ToyboxPuffyLip,
                cornerRadius = 16.dp,
                lipDepth = if (active) lip + 1.5.dp else lip,
                minHeight = (48 + idx * 2).dp,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 5.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("hub_preset_${preset.name.lowercase()}"),
              ) {
                val activeInk = vibgyorInkFor(pColor)
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                ) {
                  Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) activeInk else ToyboxStickerInk,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                  )
                  Text(
                    text = preset.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) activeInk.copy(alpha = 0.85f) else ArenaTextSecondary,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }

        // High-Energy Juicy Orange/Red Hero PLAY CTA (9.dp 3D bottom lip, squash-and-bounce, OutlinedCandyText!)
        val ctaTitle = when {
          battleBlocked -> "ONLINE LOCKED"
          selectedMode == QuickPlayMode.BOTS -> "PLAY • ${selectedPreset.label.uppercase()}"
          selectedMode == QuickPlayMode.PASS_AND_PLAY -> "PLAY 2P • ${selectedPreset.label.uppercase()}"
          selectedMode == QuickPlayMode.ONLINE -> "FIND MATCH"
          else -> "BLUETOOTH PLAY"
        }
        val ctaSubtitle = when {
          battleBlocked -> "Backend verification required in release build"
          selectedMode == QuickPlayMode.BOTS -> "Tap once to jump straight into a match vs Bots!"
          selectedMode == QuickPlayMode.PASS_AND_PLAY -> "Share this phone — instant 2-player board!"
          selectedMode == QuickPlayMode.ONLINE -> "Quick match, private rooms & live cups"
          else -> "Play nearby friends with no internet"
        }

        ToyboxButton(
          onClick = {
            when (selectedMode) {
              QuickPlayMode.BOTS, QuickPlayMode.PASS_AND_PLAY -> onQuickStartMatch(selectedMode, selectedPreset)
              QuickPlayMode.ONLINE -> onOpenOnline()
              QuickPlayMode.BLUETOOTH -> onOpenBluetooth()
            }
          },
          faceColor = if (battleBlocked) Color(0xFF94A3B8) else ToyboxCandyOrange,
          lipColor = if (battleBlocked) Color(0xFF64748B) else ToyboxCandyOrangeLip,
          borderColor = Color.White,
          contentColor = Color.White,
          cornerRadius = 26.dp,
          lipDepth = 9.dp,
          minHeight = 66.dp,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("hub_quick_battle_button"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            StickerIconBadge(
              accentColor = if (battleBlocked) Color(0xFF64748B) else ToyboxSunnyGoldFill,
              size = 40.dp,
            ) {
              Icon(
                imageVector = if (battleBlocked) Icons.Rounded.Warning else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = if (battleBlocked) Color.White else ToyboxStickerInk,
                modifier = Modifier.size(25.dp),
              )
            }
            Column(horizontalAlignment = Alignment.Start) {
              OutlinedCandyText(
                text = ctaTitle,
                fontSize = 21.sp,
                fillColor = Color.White,
                outlineColor = if (battleBlocked) Color(0xFF334155) else Color(0xFF9A3412),
                outlineWidthPx = 5f,
              )
              Text(
                text = ctaSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFFFBEB),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // Trophy Road progression powered by real RANK_REWARDS and player trophies
    TrophyRoadSection(
      stats = stats,
      onClaimRankReward = onClaimRankReward,
    )

    if (isOnline) {
      HubCompactTile(
        title = "Royal Clubs",
        subtitle = if (!myClubName.isNullOrBlank()) "$myClubName • Open club chat & ranks" else "Create or join a squad • Club chat & ranks",
        icon = Icons.Rounded.Groups,
        accentColor = Color(0xFF9E70FF),
        onClick = onOpenClubs,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("hub_royal_club_shortcut"),
      )
    }

    // Chunky Candy-Orange More Modes toggle (7.dp lip)
    ToyboxButton(
      onClick = { showMoreModes = !showMoreModes },
      faceColor = ToyboxCandyOrange,
      lipColor = ToyboxCandyOrangeLip,
      borderColor = Color.White,
      contentColor = Color.White,
      cornerRadius = 22.dp,
      lipDepth = 7.dp,
      minHeight = 50.dp,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("hub_more_modes_toggle"),
    ) {
      Icon(
        imageVector = Icons.Rounded.SportsEsports,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = when {
          showMoreModes -> "Hide Extra Modes"
          isOnline -> "More Modes (Clubs, Cups & Setup)"
          else -> "More Modes (Setup & Cups)"
        },
        style = MaterialTheme.typography.labelLarge,
        color = Color.White,
      )
    }

    AnimatedVisibility(visible = showMoreModes) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HubCompactTile(
            title = "Custom Setup",
            subtitle = "3–4P • Teams • Rules",
            icon = Icons.Rounded.Smartphone,
            accentColor = GoldAccent,
            onClick = onOpenOfflineSetup,
            modifier = Modifier
              .weight(1f)
              .testTag("menu_offline_button"),
          )
          if (isOnline) {
            HubCompactTile(
              title = "Online Lobby",
              subtitle = if (productionLockdownStatus.blocked) "Locked" else "Rooms & Cups",
              icon = Icons.Rounded.Public,
              accentColor = BluePalette.primary,
              onClick = onOpenOnline,
              modifier = Modifier
                .weight(1f)
                .testTag("menu_online_button"),
            )
          } else {
            HubCompactTile(
              title = "Bluetooth",
              subtitle = "Nearby Wireless",
              icon = Icons.Rounded.Bluetooth,
              accentColor = GreenPalette.primary,
              onClick = onOpenBluetooth,
              modifier = Modifier
                .weight(1f)
                .testTag("menu_bluetooth_button"),
            )
          }
        }

        if (isOnline) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            HubCompactTile(
              title = "Bluetooth",
              subtitle = "Nearby Wireless",
              icon = Icons.Rounded.Bluetooth,
              accentColor = GreenPalette.primary,
              onClick = onOpenBluetooth,
              modifier = Modifier
                .weight(1f)
                .testTag("menu_bluetooth_button"),
            )
            HubCompactTile(
              title = "Royal Clubs",
              subtitle = if (!myClubName.isNullOrBlank()) myClubName else "Squad & Rank",
              icon = Icons.Rounded.Groups,
              accentColor = Color(0xFF9E70FF),
              onClick = onOpenClubs,
              modifier = Modifier
                .weight(1f)
                .testTag("hub_open_clubs_button"),
            )
          }
        }

        ToyboxButton(
          onClick = onOpenTournament,
          faceColor = VibgyorRed,
          lipColor = ToyboxCherryRedLip,
          borderColor = Color.White,
          contentColor = Color.White,
          cornerRadius = 20.dp,
          lipDepth = 8.dp,
          minHeight = 52.dp,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("hub_tournament_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = ToyboxSunnyGoldFill,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          OutlinedCandyText(
            text = "Local Tournament Cup",
            fontSize = 17.sp,
            fillColor = Color.White,
            outlineColor = Color(0xFF991B1B),
            outlineWidthPx = 4f,
          )
        }
      }
    }
  }
}

@Composable
internal fun HubCompactTile(
  title: String,
  subtitle: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  PuffySquircleTile(
    selected = false,
    onClick = onClick,
    accentColor = accentColor,
    cornerRadius = 22.dp,
    lipDepth = 6.dp,
    minHeight = 68.dp,
    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      StickerIconBadge(accentColor = accentColor, size = 38.dp) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(20.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = ToyboxStickerInk,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = Color(0xFF475569),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
internal fun HubModeButton(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  iconContentColor: Color,
  featured: Boolean,
  badgeText: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .height(82.dp)
      .drawBehind {
        if (featured) {
          drawRoundRect(
            color = Color(0xFFB37E00),
            topLeft = Offset(0f, 3.5.dp.toPx()),
            size = size,
            cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
          )
        }
      }
      .clip(RoundedCornerShape(22.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(22.dp),
    color = if (featured) Color(0xFFFFFBEB) else ArenaSurface,
    border = BorderStroke(
      width = if (featured) 3.dp else 2.dp,
      color = if (featured) ToyboxSunnyGold else ArenaOutline,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(
            Brush.verticalGradient(
              colors = listOf(
                accentColor,
                Color(
                  red = (accentColor.red * 0.78f).coerceIn(0f, 1f),
                  green = (accentColor.green * 0.78f).coerceIn(0f, 1f),
                  blue = (accentColor.blue * 0.78f).coerceIn(0f, 1f),
                ),
              ),
            ),
          )
          .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = iconContentColor,
          modifier = Modifier.size(26.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = if (featured) GoldAccent else ArenaTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (badgeText != null) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(1.dp, ArenaOutline),
            ) {
              Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = ArenaTextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
        }
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = null,
        tint = if (featured) GoldAccent else ArenaTextSecondary,
      )
    }
  }
}

