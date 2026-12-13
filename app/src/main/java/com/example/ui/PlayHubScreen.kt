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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TaskAlt
import com.google.firebase.auth.FirebaseUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import com.example.R
import com.example.data.AchievementSpec
import com.example.data.DailyLoginCatalog
import com.example.data.DailyMissionProgress
import com.example.data.DailyMissionType
import com.example.data.LudoStats
import com.example.data.MatchReplay
import com.example.data.RankRewardSpec
import com.example.data.ShopCategory
import com.example.game.PlayerColor
import com.example.game.TournamentState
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
)

private enum class ShopFilterChip(val label: String) {
  ALL("All (${TOKEN_SKIN_OPTIONS.size + BOARD_SKIN_OPTIONS.size + DICE_SKIN_OPTIONS.size})"),
  BOARDS("Boards"),
  DICE("Dice"),
  TOKENS("Tokens"),
  RANK("Rank Exclusives"),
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
  onEquipBadge: (String) -> Unit = {},
  onUpdateProfile: (name: String, avatarId: Int) -> Unit,
  onResetStats: () -> Unit,
  currentUser: FirebaseUser? = null,
  lastReplay: MatchReplay? = null,
  activeTournament: TournamentState? = null,
  economyMessage: String? = null,
  onClearEconomyMessage: () -> Unit = {},
  onOpenTournament: () -> Unit = {},
  onOpenOnlineTournaments: () -> Unit = {},
  onOpenReplay: () -> Unit = {},
  onOpenProfileCustomization: () -> Unit = {},
  onOpenTokenCustomization: () -> Unit = {},
) {
  var showSettings by remember { mutableStateOf(false) }
  var showConfirmResetStats by remember { mutableStateOf(false) }
  var showDailyMissions by remember { mutableStateOf(false) }
  var showDailyLoginDialog by remember { mutableStateOf(false) }
  var showBoardThemes by remember { mutableStateOf(false) }
  val modalGuard = rememberModalDismissGuard()

  BackHandler {
    if (showBoardThemes) {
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
      NavigationBar(
        containerColor = ArenaSurface,
        contentColor = ArenaTextPrimary,
        tonalElevation = 0.dp,
        modifier = Modifier
          .border(1.dp, ArenaOutline)
          .testTag("hub_bottom_nav"),
      ) {
        val navItems = listOf(
          Triple(HubTab.PLAY, "Play", Icons.Rounded.SportsEsports) to "nav_play",
          Triple(HubTab.SHOP, "Shop", Icons.Rounded.Storefront) to "nav_shop",
          Triple(HubTab.STATS, "Stats", Icons.Rounded.BarChart) to "nav_stats",
          Triple(HubTab.RANK, stringResource(R.string.nav_rank_label), Icons.Rounded.Leaderboard) to "nav_rank",
          Triple(HubTab.PROFILE, "Profile", Icons.Rounded.Person) to "nav_profile",
        )
        navItems.forEach { (item, tag) ->
          val (tab, label, icon) = item
          val selected = activeTab == tab
          NavigationBarItem(
            selected = selected,
            onClick = { onSelectTab(tab) },
            icon = {
              Icon(imageVector = icon, contentDescription = label)
            },
            label = {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = Color(0xFF231900),
              selectedTextColor = GoldAccent,
              indicatorColor = GoldAccent,
              unselectedIconColor = ArenaTextSecondary,
              unselectedTextColor = ArenaTextSecondary,
            ),
            modifier = Modifier.testTag(tag),
          )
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
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(
          modifier = Modifier.widthIn(max = 580.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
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
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArenaSurfaceElevated,
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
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
          when (activeTab) {
            HubTab.PLAY -> {
              PlayModeContent(
                stats = stats,
                lastReplay = lastReplay,
                activeTournament = activeTournament,
                onOpenOfflineSetup = {
                  if (modalGuard.canOpen()) onOpenOfflineSetup()
                },
                onOpenTournament = {
                  if (modalGuard.canOpen()) onOpenTournament()
                },
                onOpenOnlineTournaments = {
                  if (modalGuard.canOpen()) onOpenOnlineTournaments()
                },
                onOpenOnline = {
                  if (modalGuard.canOpen()) onOpenOnline()
                },
                onOpenBluetooth = {
                  if (modalGuard.canOpen()) onOpenBluetooth()
                },
                onOpenBoardThemes = {
                  if (modalGuard.canOpen()) onOpenTokenCustomization()
                },
                onOpenBoardThemeMenu = {
                  if (modalGuard.canOpen()) showBoardThemes = true
                },
                onOpenDailyMissions = {
                  if (modalGuard.canOpen()) showDailyMissions = true
                },
                onOpenDailyLogin = {
                  if (modalGuard.canOpen()) showDailyLoginDialog = true
                },
                onOpenReplay = {
                  if (modalGuard.canOpen()) onOpenReplay()
                },
                onOpenProfileCustomization = {
                  if (modalGuard.canOpen()) onOpenProfileCustomization()
                },
              )
            }
            HubTab.SHOP -> {
              ShopTabContent(
                stats = stats,
                onPurchaseOrEquip = onPurchaseOrEquipShopItem,
                onClaimRankReward = onClaimRankReward,
                onOpenRankMilestones = { onSelectTab(HubTab.STATS) },
                onOpenDailyMissions = {
                  if (modalGuard.canOpen()) showDailyMissions = true
                },
                onOpenBoardThemes = {
                  if (modalGuard.canOpen()) showBoardThemes = true
                },
                onOpenTokenCustomization = {
                  if (modalGuard.canOpen()) onOpenTokenCustomization()
                },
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
              )
            }
            HubTab.PROFILE -> {
              ProfileTabContent(
                stats = stats,
                onUpdateProfile = onUpdateProfile,
                onEquipBadge = onEquipBadge,
                onOpenProfileCustomization = {
                  if (modalGuard.canOpen()) onOpenProfileCustomization()
                },
                onOpenSettings = {
                  if (modalGuard.canOpen()) showSettings = true
                },
              )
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
  }
}

@Composable
private fun PlayModeContent(
  stats: LudoStats,
  lastReplay: MatchReplay?,
  activeTournament: TournamentState?,
  onOpenOfflineSetup: () -> Unit,
  onOpenTournament: () -> Unit,
  onOpenOnlineTournaments: () -> Unit,
  onOpenOnline: () -> Unit,
  onOpenBluetooth: () -> Unit,
  onOpenBoardThemes: () -> Unit,
  onOpenBoardThemeMenu: () -> Unit,
  onOpenDailyMissions: () -> Unit,
  onOpenDailyLogin: () -> Unit,
  onOpenReplay: () -> Unit,
  onOpenProfileCustomization: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .shadow(12.dp, RoundedCornerShape(22.dp)),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
      border = BorderStroke(1.dp, ArenaOutline),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(150.dp)
          .background(ArenaSurfaceElevated),
      ) {
        val heroBitmap = rememberHeroBannerBitmap()
        if (heroBitmap != null) {
          Image(
            bitmap = heroBitmap,
            contentDescription = "Ludo Royale arena banner",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
          )
        }
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, ArenaBackgroundDeep.copy(alpha = 0.9f)),
              ),
            ),
        )
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(16.dp),
        ) {
          Text(
            text = "CHOOSE GAME MODE",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = stringResource(R.string.tagline),
            style = MaterialTheme.typography.titleMedium,
            color = ArenaTextPrimary,
          )
        }
      }
    }

    PlayerLoadoutBannerCard(
      stats = stats,
      onClick = onOpenProfileCustomization,
      modifier = Modifier.testTag("play_customize_profile_card"),
    )

    HubModeButton(
      title = "Offline",
      subtitle = "Bots & Pass & Play • Offline stats (0 Coins)",
      icon = Icons.Rounded.Smartphone,
      accentColor = GoldAccent,
      iconContentColor = Color(0xFF231900),
      featured = true,
      badgeText = "${stats.gamesPlayed}P • ${stats.gamesWon}W",
      onClick = onOpenOfflineSetup,
      modifier = Modifier.testTag("menu_offline_button"),
    )

    HubModeButton(
      title = "Online",
      subtitle = stringResource(R.string.online_mode_subtitle),
      icon = Icons.Rounded.Public,
      accentColor = BluePalette.primary,
      iconContentColor = Color.White,
      featured = false,
      badgeText = stringResource(R.string.online_live_badge),
      onClick = onOpenOnline,
      modifier = Modifier.testTag("menu_online_button"),
    )

    HubModeButton(
      title = "Online Coin Cup",
      subtitle = "Stake entry Coins in 4P/8P brackets • Win 75% / 25% Pot",
      icon = Icons.Rounded.EmojiEvents,
      accentColor = GoldAccent,
      iconContentColor = Color(0xFF231900),
      featured = false,
      badgeText = "Coins",
      onClick = onOpenOnlineTournaments,
      modifier = Modifier.testTag("menu_online_tournaments_button"),
    )

    HubModeButton(
      title = "Bluetooth",
      subtitle = "${stringResource(R.string.bluetooth_mode_subtitle)} • 0 Coins",
      icon = Icons.Rounded.Bluetooth,
      accentColor = GreenPalette.primary,
      iconContentColor = Color.White,
      featured = false,
      badgeText = stringResource(R.string.bluetooth_live_badge),
      onClick = onOpenBluetooth,
      modifier = Modifier.testTag("menu_bluetooth_button"),
    )

    HubModeButton(
      title = "Local Tournament",
      subtitle = if (activeTournament != null && !activeTournament.isFinished) {
        "${activeTournament.participants.size}-Player Local Cup live • Continue bracket"
      } else {
        "Offline 8P bracket • Free practice (0 Coins)"
      },
      icon = Icons.Rounded.EmojiEvents,
      accentColor = Color(0xFFFF8F00),
      iconContentColor = Color(0xFF231900),
      featured = false,
      badgeText = if (activeTournament != null && !activeTournament.isFinished) "Live Cup" else "Offline 8P",
      onClick = onOpenTournament,
      modifier = Modifier.testTag("menu_tournament_button"),
    )

    BoardThemeQuickCard(
      equippedThemeId = stats.equippedBoardTheme,
      equippedTokenStyleId = stats.equippedTokenStyle,
      onClick = onOpenBoardThemes,
    )

    BoardThemeMenuQuickCard(
      equippedThemeId = stats.equippedBoardTheme,
      onClick = onOpenBoardThemeMenu,
    )

    DailyLoginBannerCard(
      stats = stats,
      onClick = onOpenDailyLogin,
    )

    LastMatchReplayCard(
      lastReplay = lastReplay,
      onClick = onOpenReplay,
    )

    DailyMissionsBannerCard(
      stats = stats,
      onClick = onOpenDailyMissions,
    )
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
            color = Color(0xFF8C6400),
            topLeft = Offset(0f, 3.5.dp.toPx()),
            size = size,
            cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
          )
        }
      }
      .shadow(if (featured) 12.dp else 6.dp, RoundedCornerShape(22.dp))
      .clip(RoundedCornerShape(22.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(22.dp),
    color = if (featured) Color(0xFF282436) else ArenaSurface,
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
          .shadow(6.dp, RoundedCornerShape(14.dp))
          .clip(RoundedCornerShape(14.dp))
          .background(
            Brush.verticalGradient(
              colors = listOf(
                accentColor,
                Color(
                  red = (accentColor.red * 0.72f).coerceIn(0f, 1f),
                  green = (accentColor.green * 0.72f).coerceIn(0f, 1f),
                  blue = (accentColor.blue * 0.72f).coerceIn(0f, 1f),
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

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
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
        OutlinedButton(
          onClick = onOpenDailyMissions,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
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

    // Category filter bar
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

    val shownTokens = if (selectedFilter == ShopFilterChip.ALL || selectedFilter == ShopFilterChip.TOKENS) {
      TOKEN_COSMETICS
    } else if (selectedFilter == ShopFilterChip.RANK) {
      TOKEN_COSMETICS.filter { it.rankRewardId != null }
    } else {
      emptyList()
    }

    val shownBoards = if (selectedFilter == ShopFilterChip.ALL || selectedFilter == ShopFilterChip.BOARDS) {
      BOARD_COSMETICS
    } else if (selectedFilter == ShopFilterChip.RANK) {
      BOARD_COSMETICS.filter { it.rankRewardId != null }
    } else {
      emptyList()
    }

    val shownDice = if (selectedFilter == ShopFilterChip.ALL || selectedFilter == ShopFilterChip.DICE) {
      DICE_COSMETICS
    } else if (selectedFilter == ShopFilterChip.RANK) {
      DICE_COSMETICS.filter { it.rankRewardId != null }
    } else {
      emptyList()
    }

    if (shownTokens.isNotEmpty()) {
      Text(
        text = "Token Styles (${shownTokens.size})",
        style = MaterialTheme.typography.titleMedium,
        color = ArenaTextPrimary,
      )
      shownTokens.forEachIndexed { index, item ->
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
      shownBoards.forEach { item ->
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
      Text(
        text = "Dice Styles (${shownDice.size})",
        style = MaterialTheme.typography.titleMedium,
        color = ArenaTextPrimary,
      )
      shownDice.forEach { item ->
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
          .height(44.dp)
          .testTag("shop_item_${item.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = when {
            equipped -> MintSuccess.copy(alpha = 0.2f)
            owned -> ArenaSurfaceElevated
            isQuestLocked -> Color(0xFF28204C)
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
  stats: LudoStats,
  onUpdateProfile: (name: String, avatarId: Int) -> Unit,
  onEquipBadge: (String) -> Unit,
  onOpenProfileCustomization: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  var nameDraft by remember(stats.profileName) { mutableStateOf(stats.profileName) }
  val focusManager = LocalFocusManager.current
  val (avatarIcon, avatarColor) = AVATAR_ICONS[stats.avatarId.coerceIn(AVATAR_ICONS.indices)]
  val avatarPal = avatarColor.palette()

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Button(
      onClick = onOpenProfileCustomization,
      modifier = Modifier
        .fillMaxWidth()
        .height(54.dp)
        .testTag("profile_open_customizer_button"),
      shape = RoundedCornerShape(18.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = GoldAccent,
        contentColor = Color(0xFF231900),
      ),
    ) {
      Icon(imageVector = Icons.Rounded.Palette, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "Customize Avatar, Name & Dice Skin",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
      )
    }

    Card(
      modifier = Modifier.fillMaxWidth(),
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

          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = stats.profileName,
              style = MaterialTheme.typography.titleLarge,
              color = ArenaTextPrimary,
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

        // Choose Avatar Emblem
        Text(
          text = "Choose Emblem",
          style = MaterialTheme.typography.labelLarge,
          color = ArenaTextSecondary,
        )
        AVATAR_OPTIONS.chunked(6).forEach { rowOptions ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            rowOptions.forEach { option ->
              val selected = stats.avatarId == option.id
              val pal = option.color.palette()
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(if (selected) pal.primary else ArenaSurfaceElevated)
                  .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) GoldAccent else ArenaOutline,
                    shape = CircleShape,
                  )
                  .clickable { onUpdateProfile(nameDraft, option.id) }
                  .testTag("profile_avatar_${option.id}"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = option.icon,
                  contentDescription = option.title,
                  tint = if (selected) pal.onPrimary else ArenaTextSecondary,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }

        ProfileBadgeSelectorSection(
          stats = stats,
          onEquipBadge = onEquipBadge,
        )

        // Nickname edit
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = nameDraft,
            onValueChange = { nameDraft = it.take(16) },
            label = { Text("Nickname") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              capitalization = KeyboardCapitalization.Words,
              imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
              onDone = {
                focusManager.clearFocus()
                onUpdateProfile(nameDraft, stats.avatarId)
              },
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
              .weight(1f)
              .testTag("profile_name_input"),
          )
          Button(
            onClick = {
              focusManager.clearFocus()
              onUpdateProfile(nameDraft, stats.avatarId)
            },
            modifier = Modifier.height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GoldAccent,
              contentColor = Color(0xFF231900),
            ),
          ) {
            Text("Save", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }

    // Career summary row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      ProfileStatBox("Matches", "${stats.gamesPlayed}", Modifier.weight(1f))
      ProfileStatBox("Wins", "${stats.gamesWon}", Modifier.weight(1f))
      ProfileStatBox("Best Streak", "${stats.bestWinStreak}", Modifier.weight(1f))
    }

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
private fun BoardThemeQuickCard(
  equippedThemeId: String,
  equippedTokenStyleId: String,
  onClick: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onClick)
      .testTag("play_token_board_studio_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(12.dp))
          .border(1.5.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawBoardThemeMiniPreview(equippedThemeId)
        }
        Canvas(modifier = Modifier.size(26.dp)) {
          drawTokenPiece(
            center = center,
            radius = size.minDimension * 0.44f,
            color = PlayerColor.RED,
            tokenStyleId = equippedTokenStyleId,
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Theme Customizer Studio",
          style = MaterialTheme.typography.titleSmall,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${tokenSkinTitle(equippedTokenStyleId)} • ${boardSkinTitle(equippedThemeId)}",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Icon(
        imageVector = Icons.Rounded.Palette,
        contentDescription = "Customize themes, dice and tokens",
        tint = GoldAccent,
      )
    }
  }
}

@Composable
private fun BoardThemeMenuQuickCard(
  equippedThemeId: String,
  onClick: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onClick)
      .testTag("play_board_theme_menu_button"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf("board_classic_wood", "board_futuristic_neon", "board_royal_marble").forEach { id ->
          val active = equippedThemeId == id
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(RoundedCornerShape(8.dp))
              .border(
                width = if (active) 1.8.dp else 1.dp,
                color = if (active) MintSuccess else ArenaOutline,
                shape = RoundedCornerShape(8.dp),
              ),
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              drawBoardThemeMiniPreview(id)
            }
          }
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Board Theme Menu",
          style = MaterialTheme.typography.titleSmall,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Classic Wood • Neon Futuristic • Royal Marble",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Surface(
        shape = RoundedCornerShape(999.dp),
        color = GoldAccent.copy(alpha = 0.16f),
      ) {
        Text(
          text = boardSkinTitle(equippedThemeId),
          style = MaterialTheme.typography.labelSmall,
          color = GoldAccent,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }
  }
}

@Composable
private fun DailyLoginBannerCard(
  stats: LudoStats,
  onClick: () -> Unit,
) {
  val ready = stats.canClaimDailyLoginReward
  val nextDay = stats.nextDailyLoginCycleDay
  val dayPreview = DailyLoginCatalog.rewardForStreakDay(nextDay)
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onClick)
      .testTag("daily_login_banner_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(
      width = if (ready) 1.6.dp else 1.dp,
      color = if (ready) GoldAccent else ArenaOutline,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(GoldAccent.copy(alpha = 0.16f))
          .border(1.dp, GoldAccent.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.CardGiftcard,
          contentDescription = "Daily Login Rewards",
          tint = GoldAccent,
          modifier = Modifier.size(24.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Daily Login Rewards",
            style = MaterialTheme.typography.titleMedium,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (ready) GoldAccent else ArenaSurfaceElevated,
          ) {
            Text(
              text = if (ready) "Claim!" else "${stats.dailyLoginStreak}d Streak",
              style = MaterialTheme.typography.labelSmall,
              color = if (ready) Color(0xFF231900) else ArenaTextSecondary,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = if (stats.isBackendEconomySynced) {
            "Day $nextDay: ${dayPreview.summaryLabel()} (${stats.totalPowerUps} Power-Ups)"
          } else {
            "Sign in for consecutive Coins + Re-Roll, Shield & Lucky 6"
          },
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = null,
        tint = if (ready) GoldAccent else ArenaTextSecondary,
      )
    }
  }
}

@Composable
private fun DailyMissionsBannerCard(
  stats: LudoStats,
  onClick: () -> Unit,
) {
  val missions = stats.dailyProgressForAll()
  val completedCount = missions.count { it.isCompleted }
  val readyCount = stats.totalUnclaimedMissionAndAchievementCount
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onClick)
      .testTag("daily_missions_banner_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(
      width = if (readyCount > 0) 1.5.dp else 1.dp,
      color = if (readyCount > 0) GoldAccent else ArenaOutline,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(GoldAccent.copy(alpha = 0.16f))
          .border(1.dp, GoldAccent.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.TaskAlt,
          contentDescription = "Daily Quests and Achievements",
          tint = GoldAccent,
          modifier = Modifier.size(24.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Quests & Achievements",
            style = MaterialTheme.typography.titleMedium,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (readyCount > 0) GoldAccent else ArenaSurfaceElevated,
          ) {
            Text(
              text = if (readyCount > 0) "$readyCount Claim!" else "$completedCount/${missions.size}",
              style = MaterialTheme.typography.labelSmall,
              color = if (readyCount > 0) Color(0xFF231900) else ArenaTextSecondary,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = "Complete Daily Quests & Milestones for Coins, Skins & Badges",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = null,
        tint = if (readyCount > 0) GoldAccent else ArenaTextSecondary,
      )
    }
  }
}

@Composable
private fun LastMatchReplayCard(
  lastReplay: MatchReplay?,
  onClick: () -> Unit,
) {
  val hasReplay = lastReplay != null && lastReplay.frames.isNotEmpty()
  val winnerName = remember(lastReplay) {
    lastReplay?.winningColors?.firstOrNull()?.let { winColor ->
      lastReplay.players.firstOrNull { it.color == winColor }?.name ?: winColor.displayName
    }
  }
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .then(if (hasReplay) Modifier.clickable(onClick = onClick) else Modifier)
      .testTag("play_replay_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(
      width = if (hasReplay) 1.5.dp else 1.dp,
      color = if (hasReplay) MintSuccess.copy(alpha = 0.65f) else ArenaOutline,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(
            if (hasReplay) MintSuccess.copy(alpha = 0.16f) else ArenaSurfaceElevated,
          )
          .border(
            1.dp,
            if (hasReplay) MintSuccess.copy(alpha = 0.55f) else ArenaOutline,
            RoundedCornerShape(12.dp),
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.History,
          contentDescription = "Last match replay",
          tint = if (hasReplay) MintSuccess else ArenaTextSecondary,
          modifier = Modifier.size(24.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = if (hasReplay) "Last Match Replay" else "Match Replay Viewer",
            style = MaterialTheme.typography.titleSmall,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (hasReplay) MintSuccess.copy(alpha = 0.2f) else ArenaSurfaceElevated,
          ) {
            Text(
              text = if (hasReplay) "Watch" else "No Replay",
              style = MaterialTheme.typography.labelSmall,
              color = if (hasReplay) MintSuccess else ArenaTextSecondary,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = if (lastReplay != null && hasReplay) {
            val winLabel = winnerName ?: "Completed"
            "$winLabel won • ${lastReplay.modeLabel} • ${lastReplay.frames.size} steps"
          } else {
            "Finish any match to review rolls & token movements"
          },
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = null,
        tint = if (hasReplay) MintSuccess else ArenaTextSecondary.copy(alpha = 0.5f),
      )
    }
  }
}
