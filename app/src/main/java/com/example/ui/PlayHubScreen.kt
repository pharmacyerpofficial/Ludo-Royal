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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.example.ui.theme.palette

private data class ShopCosmetic(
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

private val PAID_AVATAR_OPTIONS: List<AvatarOption> = AVATAR_OPTIONS.filter { it.shopId != null }

private enum class ShopFilterChip(val label: String) {
  ALL("All (${TOKEN_SKIN_OPTIONS.size + BOARD_SKIN_OPTIONS.size + DICE_SKIN_OPTIONS.size + PAID_AVATAR_OPTIONS.size})"),
  BOARDS("Boards"),
  DICE("Dice"),
  TOKENS("Tokens"),
  AVATARS("Avatars"),
  RANK("Rank Exclusives"),
}

private val AVATAR_COSMETICS: List<ShopCosmetic> = PAID_AVATAR_OPTIONS.map { opt ->
  val pal = opt.color.palette()
  ShopCosmetic(
    id = opt.shopId!!,
    title = opt.title,
    subtitle = opt.subtitle,
    cost = opt.cost,
    category = ShopCategory.AVATAR,
    swatchColor = pal.primary,
    accentColor = GoldAccent,
    badgeLabel = "Avatar",
    avatarIcon = opt.icon,
  )
}

private val TOKEN_COSMETICS = TOKEN_SKIN_OPTIONS.map { opt ->
  ShopCosmetic(
    id = opt.id,
    title = opt.title,
    subtitle = opt.subtitle,
    cost = opt.cost,
    category = ShopCategory.TOKEN,
    swatchColor = opt.swatchColor,
    accentColor = opt.accentColor,
    badgeLabel = if (opt.rankRequirementLabel != null) opt.rankRequirementLabel else if (opt.cost >= 2400) "25-Win" else null,
    questRewardHint = opt.questRewardHint,
    rankRewardId = opt.rankRewardId,
    rankRequirementLabel = opt.rankRequirementLabel,
  )
}

private val BOARD_COSMETICS = BOARD_SKIN_OPTIONS.map { opt ->
  ShopCosmetic(
    id = opt.id,
    title = opt.title,
    subtitle = opt.subtitle,
    cost = opt.cost,
    category = ShopCategory.BOARD,
    swatchColor = opt.swatchColor,
    accentColor = opt.accentColor,
    badgeLabel = opt.badgeLabel,
    rankRewardId = opt.rankRewardId,
    rankRequirementLabel = opt.rankRequirementLabel,
  )
}

private val DICE_COSMETICS = DICE_SKIN_OPTIONS.map { opt ->
  ShopCosmetic(
    id = opt.id,
    title = opt.title,
    subtitle = opt.subtitle,
    cost = opt.cost,
    category = ShopCategory.DICE,
    swatchColor = opt.swatchColor,
    accentColor = opt.accentColor,
    badgeLabel = opt.badgeLabel,
    rankRewardId = opt.rankRewardId,
    rankRequirementLabel = opt.rankRequirementLabel,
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
  onMarkInboxItemRead: (InboxNotificationItem) -> Unit = {},
  onDismissSeasonRecap: () -> Unit = {},
  onSendFriendRequest: (String) -> Unit = {},
  onRespondFriendRequest: (String, Boolean) -> Unit = { _, _ -> },
  onRemoveFriend: (String) -> Unit = {},
  onSendRoomInvite: (String, String) -> Unit = { _, _ -> },
  onRespondRoomInvite: (RoomInviteRecord, Boolean) -> Unit = { _, _ -> },
) {
  val context = LocalContext.current
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var showSettings by remember { mutableStateOf(false) }
  var showConfirmResetStats by remember { mutableStateOf(false) }
  var showDailyMissions by remember { mutableStateOf(false) }
  var showDailyLoginDialog by remember { mutableStateOf(false) }
  var showBoardThemes by remember { mutableStateOf(false) }
  var showPrivacyPolicy by remember { mutableStateOf(false) }
  var showPlayerValueInfo by remember { mutableStateOf(false) }
  var showDeleteAccountDialog by remember { mutableStateOf(false) }
  var showInboxDialog by remember { mutableStateOf(false) }
  var showFriendsDialog by remember { mutableStateOf(false) }
  var isDeletingAccount by remember { mutableStateOf(false) }
  var deleteAccountError by remember { mutableStateOf<String?>(null) }
  var autoShownDailyLoginSession by rememberSaveable { mutableStateOf(false) }
  val modalGuard = rememberModalDismissGuard()

  val isSignedInSynced = currentUser != null && stats.isBackendEconomySynced
  LaunchedEffect(currentUser?.uid, stats.isBackendEconomySynced, stats.canClaimDailyLoginReward) {
    if (currentUser == null) {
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
    } else if (showFriendsDialog) {
      modalGuard.markDismissed()
      showFriendsDialog = false
    } else if (showInboxDialog) {
      modalGuard.markDismissed()
      showInboxDialog = false
    } else if (showSeasonRecapDialog) {
      modalGuard.markDismissed()
      onDismissSeasonRecap()
    } else if (showPlayerValueInfo) {
      modalGuard.markDismissed()
      showPlayerValueInfo = false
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

  LudoColorfulBackground(
    modifier = Modifier.fillMaxSize(),
    boardThemeId = stats.equippedBoardTheme,
  ) {
    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
    bottomBar = {
      Surface(
        color = Color(0xFF2144A8),
        border = BorderStroke(1.dp, ArenaOutline),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("hub_bottom_nav"),
      ) {
        val navItems = listOf(
          Triple(HubTab.PLAY, "Play", Icons.Rounded.SportsEsports) to "nav_play",
          Triple(HubTab.SHOP, "Shop", Icons.Rounded.Storefront) to "nav_shop",
          Triple(HubTab.STATS, "Stats", Icons.Rounded.BarChart) to "nav_stats",
          Triple(HubTab.RANK, stringResource(R.string.nav_rank_label), Icons.Rounded.Leaderboard) to "nav_rank",
          Triple(HubTab.PROFILE, "Profile", Icons.Rounded.Person) to "nav_profile",
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 6.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          navItems.forEach { (item, tag) ->
            val (tab, label, icon) = item
            val selected = activeTab == tab
            Column(
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Tab) {
                  if (activeTab != tab) onSelectTab(tab)
                }
                .semantics { this.selected = selected }
                .padding(vertical = 4.dp)
                .testTag(tag),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Box(
                modifier = Modifier
                  .width(52.dp)
                  .height(30.dp)
                  .clip(RoundedCornerShape(15.dp))
                  .background(if (selected) GoldAccent else Color.Transparent),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = icon,
                  contentDescription = label,
                  tint = if (selected) Color(0xFF231900) else Color(0xFFD6E2FF),
                  modifier = Modifier.size(22.dp),
                )
              }
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) GoldAccent else Color(0xFFD6E2FF),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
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
          .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(
          modifier = Modifier
            .widthIn(max = 580.dp)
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
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              IconButton(
                onClick = onBackToWelcome,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("hub_back_button"),
                colors = IconButtonDefaults.iconButtonColors(
                  containerColor = ArenaSurfaceElevated,
                  contentColor = ArenaTextPrimary,
                ),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = "Back to main menu",
                )
              }
              Text(
                text = when (activeTab) {
                  HubTab.PLAY -> stringResource(R.string.app_name)
                  HubTab.SHOP -> "Royal Shop"
                  HubTab.STATS -> "Player Stats"
                  HubTab.RANK -> stringResource(R.string.global_rank_title)
                  HubTab.PROFILE -> "Profile"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = ArenaTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (isSignedInSynced) {
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = ArenaSurfaceElevated,
                  border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                  modifier = Modifier.testTag("hub_coins_pill"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.MonetizationOn,
                      contentDescription = "Coins",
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

              if (isBackendAdminVerified) {
                IconButton(
                  onClick = onOpenAdminConsole,
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("hub_admin_console_button"),
                  colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color(0xFF4D2BC2),
                    contentColor = GoldAccent,
                  ),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = "Open Admin Console",
                  )
                }
              }

              IconButton(
                onClick = {
                  if (modalGuard.canOpen()) showInboxDialog = true
                },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("hub_inbox_button"),
                colors = IconButtonDefaults.iconButtonColors(
                  containerColor = ArenaSurfaceElevated,
                  contentColor = if (unreadInboxCount > 0) GoldAccent else ArenaTextPrimary,
                ),
              ) {
                Box(contentAlignment = Alignment.TopEnd) {
                  Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = if (unreadInboxCount > 0) "Inbox ($unreadInboxCount unread)" else "Inbox",
                  )
                  if (unreadInboxCount > 0) {
                    Box(
                      modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(com.example.ui.theme.RedPalette.highlight),
                    )
                  }
                }
              }

              IconButton(
                onClick = {
                  if (modalGuard.canOpen()) showFriendsDialog = true
                },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("hub_friends_button"),
                colors = IconButtonDefaults.iconButtonColors(
                  containerColor = ArenaSurfaceElevated,
                  contentColor = if (roomInvites.isNotEmpty() || friendRequests.isNotEmpty()) GoldAccent else ArenaTextPrimary,
                ),
              ) {
                Icon(
                  imageVector = Icons.Rounded.GroupAdd,
                  contentDescription = "Friends and invites",
                )
              }

              IconButton(
                onClick = {
                  if (modalGuard.canOpen()) showBoardThemes = true
                },
                modifier = Modifier
                  .size(48.dp)
                  .testTag("hub_board_themes_button"),
                colors = IconButtonDefaults.iconButtonColors(
                  containerColor = ArenaSurfaceElevated,
                  contentColor = GoldAccent,
                ),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Palette,
                  contentDescription = "Board themes",
                )
              }

              IconButton(
                onClick = onOpenRules,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("hub_rules_button"),
                colors = IconButtonDefaults.iconButtonColors(
                  containerColor = ArenaSurfaceElevated,
                  contentColor = ArenaTextPrimary,
                ),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                  contentDescription = "Ludo rules",
                )
              }
            }
          }

          if (!economyMessage.isNullOrBlank()) {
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
                      topLeaderboardEntries = topLeaderboardEntries,
                      liveOpsBanner = liveOpsBanner,
                      productionLockdownStatus = productionLockdownStatus,
                      onBannerCtaClick = { target ->
                        when (target.lowercase()) {
                          "online" -> onOpenOnline()
                          "shop" -> onSelectTab(HubTab.SHOP)
                          "inbox" -> if (modalGuard.canOpen()) showInboxDialog = true
                          else -> Unit
                        }
                      },
                      onOpenGlobalRank = { onSelectTab(HubTab.RANK) },
                      onOpenOfflineSetup = onOpenOfflineSetup,
                      onOpenOnline = onOpenOnline,
                      onOpenBluetooth = onOpenBluetooth,
                    )
                  }
                  HubTab.STATS -> {
                    StatsContent(
                      stats = stats,
                      onRequestResetStats = {
                        if (modalGuard.canOpen()) showConfirmResetStats = true
                      },
                      onClaimRankReward = onClaimRankReward,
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
                      onOpenPlayerValueInfo = {
                        if (modalGuard.canOpen()) showPlayerValueInfo = true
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
      },
    )
    DailyLoginRewardDialog(
      visible = showDailyLoginDialog,
      stats = stats,
      economyMessage = economyMessage,
      onClaimReward = onClaimDailyLoginReward,
      onDismiss = {
        modalGuard.markDismissed()
        showDailyLoginDialog = false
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
        onOpenTokenCustomization()
      },
      onDismiss = {
        modalGuard.markDismissed()
        showBoardThemes = false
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
    PlayerValueExplanationDialog(
      visible = showPlayerValueInfo,
      breakdown = stats.playerValueBreakdown,
      onDismiss = {
        modalGuard.markDismissed()
        showPlayerValueInfo = false
      },
    )
    PlayerInboxDialog(
      visible = showInboxDialog,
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
    FriendsAndInvitesDialog(
      visible = showFriendsDialog,
      myUid = currentUser?.uid,
      friends = friends,
      friendRequests = friendRequests,
      roomInvites = roomInvites,
      activeWaitingRoomCode = activeWaitingRoomCode,
      isBusy = socialBusy,
      statusMessage = socialStatusMessage,
      onSendFriendRequest = onSendFriendRequest,
      onRespondFriendRequest = onRespondFriendRequest,
      onRemoveFriend = onRemoveFriend,
      onSendRoomInvite = onSendRoomInvite,
      onRespondRoomInvite = { inv, accept ->
        onRespondRoomInvite(inv, accept)
        if (accept) showFriendsDialog = false
      },
      onDismiss = {
        modalGuard.markDismissed()
        showFriendsDialog = false
      },
    )
  }
}

@Composable
private fun PlayModeContent(
  topLeaderboardEntries: List<LeaderboardEntry>,
  liveOpsBanner: LiveOpsBannerConfig? = null,
  productionLockdownStatus: ProductionLockdownStatus = ProductionLockdownStatus(),
  onBannerCtaClick: (String) -> Unit = {},
  onOpenGlobalRank: () -> Unit,
  onOpenOfflineSetup: () -> Unit,
  onOpenOnline: () -> Unit,
  onOpenBluetooth: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    if (liveOpsBanner != null && liveOpsBanner.isActiveAt()) {
      LiveOpsAnnouncementBanner(
        banner = liveOpsBanner,
        onCtaClick = onBannerCtaClick,
      )
    }
    if (productionLockdownStatus.blocked) {
      ProductionLockdownCard(status = productionLockdownStatus)
    }
    TopRankedPlayersHeroCard(
      topPlayers = topLeaderboardEntries.take(3),
      onClick = onOpenGlobalRank,
    )

    HubModeButton(
      title = "Offline",
      subtitle = "Bots, Pass & Play & Local Tournament",
      icon = Icons.Rounded.Smartphone,
      accentColor = GoldAccent,
      iconContentColor = Color(0xFF231900),
      featured = true,
      badgeText = "Local & Bots",
      onClick = onOpenOfflineSetup,
      modifier = Modifier.testTag("menu_offline_button"),
    )

    HubModeButton(
      title = "Online",
      subtitle = if (productionLockdownStatus.blocked) "Locked in unverified release build" else stringResource(R.string.online_mode_subtitle),
      icon = Icons.Rounded.Public,
      accentColor = BluePalette.primary,
      iconContentColor = Color.White,
      featured = false,
      badgeText = if (productionLockdownStatus.blocked) "Locked" else stringResource(R.string.online_live_badge),
      onClick = onOpenOnline,
      modifier = Modifier.testTag("menu_online_button"),
    )

    HubModeButton(
      title = "Bluetooth",
      subtitle = "Nearby wireless matches & Bluetooth Cups",
      icon = Icons.Rounded.Bluetooth,
      accentColor = GreenPalette.primary,
      iconContentColor = Color.White,
      featured = false,
      badgeText = stringResource(R.string.bluetooth_live_badge),
      onClick = onOpenBluetooth,
      modifier = Modifier.testTag("menu_bluetooth_button"),
    )
  }
}

@Composable
private fun TopRankedPlayersHeroCard(
  topPlayers: List<LeaderboardEntry>,
  onClick: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .clickable(onClick = onClick)
      .testTag("play_top_players_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.7f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = listOf(Color(0xFF2F58C9), Color(0xFF3E35A3)),
          ),
        )
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = GoldAccent,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "TOP 3 RANKED PLAYERS",
            style = MaterialTheme.typography.labelMedium,
            color = GoldAccent,
            fontWeight = FontWeight.ExtraBold,
          )
        }
        Text(
          text = "View Leaderboard →",
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
          fontWeight = FontWeight.Bold,
        )
      }

      if (topPlayers.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = ArenaSurfaceElevated.copy(alpha = 0.75f),
          border = BorderStroke(1.dp, ArenaOutline),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Leaderboard,
              contentDescription = null,
              tint = GoldAccent,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = "Open Global Rank to view the Top 3 ranked champions and win rates.",
              style = MaterialTheme.typography.bodySmall,
              color = ArenaTextPrimary,
            )
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          topPlayers.forEachIndexed { idx, entry ->
            val rank = idx + 1
            val medalColor = when (rank) {
              1 -> GoldAccent
              2 -> Color(0xFFE2E8F0)
              else -> Color(0xFFFFB273)
            }
            val (avatarIcon, avatarColor) = AVATAR_ICONS[entry.avatarId.coerceIn(AVATAR_ICONS.indices)]
            val avatarPal = avatarColor.palette()
            Surface(
              modifier = Modifier
                .weight(1f)
                .testTag("play_top_player_$rank"),
              shape = RoundedCornerShape(14.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(1.dp, medalColor.copy(alpha = 0.7f)),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(avatarPal.primary)
                    .border(1.5.dp, medalColor, CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = avatarIcon,
                    contentDescription = null,
                    tint = avatarPal.onPrimary,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Text(
                  text = "#$rank ${entry.displayName}",
                  style = MaterialTheme.typography.labelMedium,
                  color = ArenaTextPrimary,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${entry.wins}W • ${entry.winRatePercent}%",
                  style = MaterialTheme.typography.labelSmall,
                  color = MintSuccess,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                )
                Text(
                  text = "${entry.trophies} 🏆",
                  style = MaterialTheme.typography.labelSmall,
                  color = medalColor,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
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
private fun HubModeButton(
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
    color = if (featured) Color(0xFF3456B8) else ArenaSurface,
    border = BorderStroke(
      width = if (featured) 2.dp else 1.dp,
      color = if (featured) GoldAccent else ArenaOutline,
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

@Composable
private fun ShopTabContent(
  stats: LudoStats,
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
) {
  var selectedFilter by remember { mutableStateOf(ShopFilterChip.ALL) }
  val rankProgressById = remember(stats.rankRewardProgressList) {
    stats.rankRewardProgressList.associateBy { it.spec.id }
  }

  val shownTokens = remember(selectedFilter) {
    if (selectedFilter == ShopFilterChip.ALL || selectedFilter == ShopFilterChip.TOKENS) {
      TOKEN_COSMETICS
    } else if (selectedFilter == ShopFilterChip.RANK) {
      TOKEN_COSMETICS.filter { it.rankRewardId != null }
    } else {
      emptyList()
    }
  }

  val shownBoards = remember(selectedFilter) {
    if (selectedFilter == ShopFilterChip.ALL || selectedFilter == ShopFilterChip.BOARDS) {
      BOARD_COSMETICS
    } else if (selectedFilter == ShopFilterChip.RANK) {
      BOARD_COSMETICS.filter { it.rankRewardId != null }
    } else {
      emptyList()
    }
  }

  val shownDice = remember(selectedFilter) {
    if (selectedFilter == ShopFilterChip.ALL || selectedFilter == ShopFilterChip.DICE) {
      DICE_COSMETICS
    } else if (selectedFilter == ShopFilterChip.RANK) {
      DICE_COSMETICS.filter { it.rankRewardId != null }
    } else {
      emptyList()
    }
  }

  val shownAvatars = remember(selectedFilter) {
    if (selectedFilter == ShopFilterChip.ALL || selectedFilter == ShopFilterChip.AVATARS) {
      AVATAR_COSMETICS
    } else {
      emptyList()
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "shop_wallet_card", contentType = "shop_wallet") {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaSurfaceElevated),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (stats.isBackendEconomySynced) {
                  "Online Wallet Synced • Earn in Random Match & Coin Cups"
                } else {
                  "Sign in on Online / Rank tab to unlock Coins & Cloud Shop"
                },
                style = MaterialTheme.typography.titleSmall,
                color = ArenaTextPrimary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "1st +100 Coins • 25-Win Masterworks (2,500–3,500) & Rank Exclusives",
                style = MaterialTheme.typography.bodySmall,
                color = ArenaTextSecondary,
              )
            }
            if (stats.isBackendEconomySynced) {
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
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
          OutlinedButton(
            onClick = onOpenDailyMissions,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("shop_daily_missions_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = ArenaSurface,
              contentColor = GoldAccent,
            ),
          ) {
            Icon(imageVector = Icons.Rounded.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            val readyCount = stats.totalUnclaimedMissionAndAchievementCount
            val claimLabel = if (readyCount > 0) {
              "Quests & Achievements ($readyCount Ready!)"
            } else {
              "Quests & Achievements (${stats.completedMissionCount}/${DailyMissionType.entries.size} Today)"
            }
            Text(text = claimLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = onOpenTokenCustomization,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("shop_open_studio_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GoldAccent,
              contentColor = Color(0xFF231900),
            ),
          ) {
            Icon(imageVector = Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Open Theme Customizer Studio",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    val isAdRestricted = stats.isAdRestrictedAt()
    if (adConfig.adsEnabled && adConfig.rewardedCoinsEnabled && isAdRestricted) {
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
    } else if (adConfig.adsEnabled && adConfig.rewardedCoinsEnabled && rewardedAdReady && !isAdRestricted) {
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
        ShopFilterChip.entries.forEach { chip ->
          val selected = selectedFilter == chip
          FilterChip(
            selected = selected,
            onClick = { selectedFilter = chip },
            label = {
              Text(
                text = chip.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
            },
            modifier = Modifier.testTag("shop_filter_${chip.name.lowercase()}"),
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

    if (shownTokens.isNotEmpty()) {
      item(key = "shop_tokens_header", contentType = "shop_section_header") {
        Text(
          text = "Token Styles (${shownTokens.size})",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
        )
      }
      itemsIndexed(
        items = shownTokens,
        key = { _, item -> "token_${item.id}" },
        contentType = { _, _ -> "shop_item_card" },
      ) { index, item ->
        val previewColor = PlayerColor.CLASSIC_COLORS[index % PlayerColor.CLASSIC_COLORS.size]
        val owned = item.id in stats.unlockedItems ||
          (item.cost == 0 && item.questRewardHint == null && item.rankRewardId == null)
        val rankProg = if (!owned) item.rankRewardId?.let { rankProgressById[it] } else null
        ShopItemCard(
          item = item,
          owned = owned,
          equipped = item.id == stats.equippedTokenStyle,
          canAfford = when {
            item.questRewardHint != null -> owned
            rankProg != null -> rankProg.canClaim
            else -> stats.isBackendEconomySynced && stats.coins >= item.cost
          },
          requiresSignIn = !owned && item.cost > 0 && !stats.isBackendEconomySynced,
          tokenPreviewColor = previewColor,
          rankReadyToClaim = rankProg?.canClaim == true,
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
          TextButton(
            onClick = onOpenBoardThemes,
            modifier = Modifier.testTag("shop_open_theme_menu_button"),
          ) {
            Icon(imageVector = Icons.Rounded.Palette, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Theme Menu", color = GoldAccent, style = MaterialTheme.typography.labelLarge)
          }
        }
      }
      items(
        items = shownBoards,
        key = { "board_${it.id}" },
        contentType = { "shop_item_card" },
      ) { item ->
        val owned = item.id in stats.unlockedItems || (item.cost == 0 && item.rankRewardId == null)
        val rankProg = if (!owned) item.rankRewardId?.let { rankProgressById[it] } else null
        ShopItemCard(
          item = item,
          owned = owned,
          equipped = item.id == stats.equippedBoardTheme,
          canAfford = if (rankProg != null) rankProg.canClaim else (stats.isBackendEconomySynced && stats.coins >= item.cost),
          requiresSignIn = !owned && item.cost > 0 && !stats.isBackendEconomySynced,
          rankReadyToClaim = rankProg?.canClaim == true,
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

    if (shownDice.isNotEmpty()) {
      item(key = "shop_dice_header", contentType = "shop_section_header") {
        Text(
          text = "Dice Styles (${shownDice.size})",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
        )
      }
      items(
        items = shownDice,
        key = { "dice_${it.id}" },
        contentType = { "shop_item_card" },
      ) { item ->
        val owned = item.id in stats.unlockedItems || (item.cost == 0 && item.rankRewardId == null)
        val rankProg = if (!owned) item.rankRewardId?.let { rankProgressById[it] } else null
        ShopItemCard(
          item = item,
          owned = owned,
          equipped = item.id == stats.equippedDiceTheme,
          canAfford = if (rankProg != null) rankProg.canClaim else (stats.isBackendEconomySynced && stats.coins >= item.cost),
          requiresSignIn = !owned && item.cost > 0 && !stats.isBackendEconomySynced,
          rankReadyToClaim = rankProg?.canClaim == true,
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

    if (shownAvatars.isNotEmpty()) {
      item(key = "shop_avatars_header", contentType = "shop_section_header") {
        Text(
          text = "Custom Avatars (${shownAvatars.size})",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
        )
      }
      items(
        items = shownAvatars,
        key = { "avatar_${it.id}" },
        contentType = { "shop_item_card" },
      ) { item ->
        val owned = item.id in stats.unlockedItems
        val avatarId = com.example.data.CoinEconomyCatalog.avatarIdForShopItem(item.id)
        val equipped = avatarId != null && stats.avatarId == avatarId
        ShopItemCard(
          item = item,
          owned = owned,
          equipped = equipped,
          canAfford = stats.isBackendEconomySynced && stats.coins >= item.cost,
          requiresSignIn = !owned && item.cost > 0 && !stats.isBackendEconomySynced,
          onAction = {
            onPurchaseOrEquip(item.id, item.cost, ShopCategory.AVATAR)
          },
        )
      }
    }
  }
}

@Composable
private fun ShopItemCard(
  item: ShopCosmetic,
  owned: Boolean,
  equipped: Boolean,
  canAfford: Boolean,
  requiresSignIn: Boolean = false,
  tokenPreviewColor: PlayerColor = PlayerColor.RED,
  rankReadyToClaim: Boolean = false,
  onAction: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(
      width = if (equipped) 1.5.dp else 1.dp,
      color = if (equipped) MintSuccess else ArenaOutline,
    ),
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
          .size(48.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(if (item.category == ShopCategory.DICE) ArenaSurfaceElevated else item.swatchColor)
          .border(2.dp, item.accentColor, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
      ) {
        when (item.category) {
          ShopCategory.TOKEN -> {
            Canvas(
              modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            ) {
              drawTokenPiece(
                center = center,
                radius = size.minDimension * 0.44f,
                color = tokenPreviewColor,
                tokenStyleId = item.id,
              )
            }
          }
          ShopCategory.DICE -> {
            Canvas(
              modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            ) {
              drawDieFace(
                value = 5,
                diceThemeId = item.id,
              )
            }
          }
          ShopCategory.BOARD -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
              drawBoardThemeMiniPreview(item.id)
            }
          }
          ShopCategory.AVATAR -> {
            Icon(
              imageVector = item.avatarIcon ?: Icons.Rounded.Person,
              contentDescription = item.title,
              tint = Color.White,
              modifier = Modifier.size(26.dp),
            )
          }
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (!item.badgeLabel.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = item.accentColor.copy(alpha = 0.16f),
            ) {
              Text(
                text = item.badgeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = item.accentColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
              )
            }
          }
        }
        Text(
          text = item.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
      }

      val isQuestLocked = !owned && item.questRewardHint != null
      val isRankLocked = !owned && item.rankRewardId != null
      val enabled = equipped || owned || canAfford || isQuestLocked || isRankLocked
      Button(
        onClick = onAction,
        enabled = enabled && !equipped,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("shop_item_${item.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = when {
            equipped -> MintSuccess.copy(alpha = 0.2f)
            owned -> ArenaSurfaceElevated
            isQuestLocked -> Color(0xFF4C3599)
            isRankLocked && !rankReadyToClaim -> item.swatchColor
            else -> GoldAccent
          },
          contentColor = when {
            equipped -> MintSuccess
            owned -> ArenaTextPrimary
            isQuestLocked -> Color(0xFFD8CCFF)
            isRankLocked && !rankReadyToClaim -> item.accentColor
            else -> Color(0xFF231900)
          },
          disabledContainerColor = if (equipped) MintSuccess.copy(alpha = 0.18f) else ArenaSurfaceElevated,
          disabledContentColor = if (equipped) MintSuccess else ArenaTextSecondary,
        ),
      ) {
        when {
          equipped -> {
            Icon(imageVector = Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Equipped", style = MaterialTheme.typography.labelMedium)
          }
          owned -> Text("Equip", style = MaterialTheme.typography.labelMedium)
          isQuestLocked -> Text(item.questRewardHint.orEmpty(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          isRankLocked -> Text(
            text = if (rankReadyToClaim) "Claim" else item.rankRequirementLabel ?: "Rank",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
          )
          requiresSignIn -> Text("Sign in", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          else -> Text("${item.cost}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun ProfileTabContent(
  currentUser: FirebaseUser?,
  isBackendAdminVerified: Boolean,
  stats: LudoStats,
  onOpenProfileCustomization: () -> Unit,
  onOpenTokenCustomization: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenAdminConsole: () -> Unit,
  onOpenPrivacyPolicy: () -> Unit,
  onRequestDeleteAccount: () -> Unit,
  onOpenPlayerValueInfo: () -> Unit,
) {
  val (avatarIcon, avatarColor) = AVATAR_ICONS[stats.avatarId.coerceIn(AVATAR_ICONS.indices)]
  val avatarPal = avatarColor.palette()
  val isVerifiedAdmin = isBackendAdminVerified
  val boardTitle = boardSkinTitle(stats.equippedBoardTheme)
  val diceTitle = diceSkinTitle(stats.equippedDiceTheme)
  val tokenTitle = tokenSkinTitle(stats.equippedTokenStyle)

  val context = LocalContext.current
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val scope = rememberCoroutineScope()
  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    if (stats.isAccountBlocked) {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("profile_blocked_banner"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.RedPalette.primary.copy(alpha = 0.2f)),
        border = BorderStroke(1.5.dp, com.example.ui.theme.RedPalette.highlight),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = com.example.ui.theme.RedPalette.highlight,
          )
          Column {
            Text(
              text = "Online Account Restricted",
              style = MaterialTheme.typography.titleSmall,
              color = com.example.ui.theme.RedPalette.highlight,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = stats.blockedReason.ifBlank { "Online multiplayer and Coin Cups are suspended for this account." },
              style = MaterialTheme.typography.bodySmall,
              color = ArenaTextPrimary,
            )
          }
        }
      }
    }

    if (currentUser == null) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Sign in to sync Online Rank, Coins, and verified Admin access.",
            style = MaterialTheme.typography.bodySmall,
            color = ArenaTextSecondary,
          )
          if (authError != null) {
            Text(
              text = authError.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = com.example.ui.theme.RedPalette.highlight,
            )
          }
          Button(
            onClick = {
              authError = null
              isSigningIn = true
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { isSigningIn = false },
                onAuthError = { msg ->
                  isSigningIn = false
                  authError = msg
                },
                scope = scope,
                onAuthCancelled = { isSigningIn = false },
              )
            },
            enabled = !isSigningIn,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("profile_google_signin_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GoldAccent,
              contentColor = Color(0xFF231900),
            ),
          ) {
            if (isSigningIn) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color(0xFF231900),
                strokeWidth = 2.5.dp,
              )
            } else {
              Icon(imageVector = Icons.AutoMirrored.Rounded.Login, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.sign_in_with_google),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }

    if (isVerifiedAdmin) {
      Button(
        onClick = onOpenAdminConsole,
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("profile_admin_console_button"),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = Color(0xFF4D2BC2),
          contentColor = GoldAccent,
        ),
        border = BorderStroke(1.5.dp, GoldAccent),
      ) {
        Icon(imageVector = Icons.Rounded.AdminPanelSettings, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Admin Overview & Moderation Console",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.ExtraBold,
        )
      }
    }

    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("profile_summary_card"),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.dp, ArenaOutline),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier = Modifier
              .size(64.dp)
              .clip(CircleShape)
              .background(avatarPal.primary)
              .border(2.5.dp, GoldAccent, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = avatarIcon,
              contentDescription = "Profile avatar",
              tint = avatarPal.onPrimary,
              modifier = Modifier.size(34.dp),
            )
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = stats.profileName,
              style = MaterialTheme.typography.titleLarge,
              color = ArenaTextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = GoldAccent.copy(alpha = 0.16f),
            ) {
              Text(
                text = "${stats.rankTitle}  •  ${stats.leagueTrophies} Trophies",
                style = MaterialTheme.typography.labelMedium,
                color = GoldAccent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            stats.equippedBadge?.let { badge ->
              ProfileBadgeChip(badge = badge)
            }
          }
        }

        // Superficial always-visible equipped style strip
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = ArenaSurfaceElevated,
          border = BorderStroke(1.dp, ArenaOutline),
          modifier = Modifier.testTag("profile_equipped_style_strip"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "EQUIPPED STYLE",
              style = MaterialTheme.typography.labelSmall,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Board: $boardTitle  •  Dice: $diceTitle  •  Pawn: $tokenTitle",
              style = MaterialTheme.typography.bodySmall,
              color = ArenaTextPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onOpenProfileCustomization,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("profile_open_customizer_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GoldAccent,
              contentColor = Color(0xFF231900),
            ),
          ) {
            Text(
              text = "Edit Profile & Dice",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
          OutlinedButton(
            onClick = onOpenTokenCustomization,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("profile_open_studio_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = ArenaSurfaceElevated,
              contentColor = GoldAccent,
            ),
          ) {
            Text(
              text = "Boards & Pawns",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }
      }
    }

    // Online career summary row (Playtime removed from normal player UI)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      ProfileStatBox("Online Matches", "${stats.gamesPlayed}", Modifier.weight(1f))
      ProfileStatBox("Online Wins", "${stats.gamesWon}", Modifier.weight(1f))
      ProfileStatBox("Best Streak", "${stats.bestWinStreak}", Modifier.weight(1f))
    }

    PlayerValueCard(
      breakdown = stats.playerValueBreakdown,
      seasonTitle = SeasonSystem.seasonDisplayTitle(),
      daysLeftInSeason = SeasonSystem.daysRemainingInSeason(),
      onOpenInfo = onOpenPlayerValueInfo,
    )

    OutlinedButton(
      onClick = onOpenSettings,
      modifier = Modifier
        .fillMaxWidth()
        .height(54.dp)
        .testTag("profile_settings_button"),
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(1.dp, ArenaOutline),
      colors = ButtonDefaults.outlinedButtonColors(
        containerColor = ArenaSurface,
        contentColor = ArenaTextPrimary,
      ),
    ) {
      Icon(imageVector = Icons.Rounded.Settings, contentDescription = null, tint = GoldAccent)
      Spacer(modifier = Modifier.width(8.dp))
      Text(text = "Audio & Vibration Settings", style = MaterialTheme.typography.labelLarge)
    }

    OutlinedButton(
      onClick = onOpenPrivacyPolicy,
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("profile_privacy_policy_button"),
      shape = RoundedCornerShape(18.dp),
      border = BorderStroke(1.dp, ArenaOutline),
      colors = ButtonDefaults.outlinedButtonColors(
        containerColor = ArenaSurface,
        contentColor = ArenaTextPrimary,
      ),
    ) {
      Icon(imageVector = Icons.Rounded.PrivacyTip, contentDescription = null, tint = GoldAccent)
      Spacer(modifier = Modifier.width(8.dp))
      Text(text = stringResource(R.string.privacy_policy_button), style = MaterialTheme.typography.labelLarge)
    }

    if (currentUser != null) {
      OutlinedButton(
        onClick = onRequestDeleteAccount,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("profile_delete_account_button"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, com.example.ui.theme.RedPalette.highlight.copy(alpha = 0.7f)),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = ArenaSurface,
          contentColor = com.example.ui.theme.RedPalette.highlight,
        ),
      ) {
        Icon(imageVector = Icons.Rounded.DeleteForever, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.delete_account_button), style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
private fun ProfileStatBox(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = GoldAccent,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = ArenaTextSecondary,
      )
    }
  }
}

@Composable
private fun PlayerValueCard(
  breakdown: PlayerValueBreakdown,
  seasonTitle: String,
  daysLeftInSeason: Int,
  onOpenInfo: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("player_value_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.65f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "PLAYER VALUE INDEX",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "${breakdown.score} PV",
              style = MaterialTheme.typography.headlineSmall,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.ExtraBold,
            )
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = GoldAccent.copy(alpha = 0.18f),
              border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
            ) {
              Text(
                text = breakdown.tierLabel,
                style = MaterialTheme.typography.labelSmall,
                color = GoldAccent,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
          Text(
            text = "$seasonTitle (${daysLeftInSeason}d left) • In-game prestige score (not real money)",
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
          )
        }

        IconButton(
          onClick = onOpenInfo,
          modifier = Modifier
            .size(48.dp)
            .testTag("player_value_info_button"),
          colors = IconButtonDefaults.iconButtonColors(
            containerColor = ArenaSurfaceElevated,
            contentColor = GoldAccent,
          ),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
            contentDescription = "How Player Value is calculated",
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        PlayerValuePill("Trophies", breakdown.trophyPoints, Modifier.weight(1f))
        PlayerValuePill("Skill", breakdown.skillPoints, Modifier.weight(1f))
        PlayerValuePill("Cups", breakdown.tournamentPoints, Modifier.weight(1f))
        PlayerValuePill("Activity", breakdown.activityPoints, Modifier.weight(1f))
        PlayerValuePill("Gear", breakdown.progressionPoints, Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun PlayerValueExplanationDialog(
  visible: Boolean,
  breakdown: PlayerValueBreakdown,
  onDismiss: () -> Unit,
) {
  LudoModalDialog(
    visible = visible,
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = "How Player Value Works",
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("player_value_explanation_dialog"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = breakdown.disclaimer,
          style = MaterialTheme.typography.bodySmall,
          color = GoldAccent,
          fontWeight = FontWeight.SemiBold,
        )
        PlayerValueFactorRow("Trophies & League Standing (up to 4,500)", "${breakdown.trophyPoints} pts")
        PlayerValueFactorRow("Win Rate & Streak Skill (up to 2,200)", "${breakdown.skillPoints} pts")
        PlayerValueFactorRow("Tournament Titles & Podiums (up to 2,000)", "${breakdown.tournamentPoints} pts")
        PlayerValueFactorRow("Match Activity, KOs & Sixes (up to 1,400)", "${breakdown.activityPoints} pts")
        PlayerValueFactorRow("Unlocked Skins, Badges & Quests (up to 1,900)", "${breakdown.progressionPoints} pts")
        Text(
          text = "All authoritative scores are computed server-side from verified online matches and admin-protected records.",
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
        )
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Got it", color = GoldAccent, fontWeight = FontWeight.Bold)
      }
    },
  )
}

@Composable
private fun PlayerValuePill(
  label: String,
  points: Int,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = ArenaSurfaceElevated,
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = "$points",
        style = MaterialTheme.typography.labelMedium,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = ArenaTextSecondary,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun PlayerValueFactorRow(
  label: String,
  valueText: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = ArenaTextSecondary,
      modifier = Modifier.weight(1f),
    )
    Text(
      text = valueText,
      style = MaterialTheme.typography.labelMedium,
      color = ArenaTextPrimary,
      fontWeight = FontWeight.Bold,
    )
  }
}

