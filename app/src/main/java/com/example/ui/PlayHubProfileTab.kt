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
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldInk
import com.example.ui.theme.GoldInkDeep
import com.example.ui.theme.GreenPalette
import com.example.ui.theme.LilitaOneFontFamily
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RarityCommonGreen
import com.example.ui.theme.RarityEpicPurple
import com.example.ui.theme.RarityLegendaryGold
import com.example.ui.theme.RarityRareBlue
import com.example.ui.theme.ToyboxButton
import com.example.ui.theme.ToyboxCandyGreen
import com.example.ui.theme.ToyboxCandyGreenLip
import com.example.ui.theme.ToyboxGoldLip
import com.example.ui.theme.ToyboxIndigoLip
import com.example.ui.theme.ToyboxPanel
import com.example.ui.theme.ToyboxPanelBorder
import com.example.ui.theme.ToyboxPanelBottom
import com.example.ui.theme.ToyboxPanelTop
import com.example.ui.theme.ToyboxPuffyIceBlue
import com.example.ui.theme.ToyboxPuffyLip
import com.example.ui.theme.ToyboxPuffyWhite
import com.example.ui.theme.ToyboxPurpleLip
import com.example.ui.theme.ToyboxShadowNavy
import com.example.ui.theme.ToyboxStatBadge
import com.example.ui.theme.ToyboxStickerInk
import com.example.ui.theme.VibgyorLavender
import com.example.ui.theme.VibgyorRed
import com.example.ui.theme.VibgyorSkyBlue
import com.example.ui.theme.darkenColor
import com.example.ui.theme.palette

@Composable
internal fun ProfileTabContent(
  currentUser: FirebaseUser?,
  isOnline: Boolean = true,
  isBackendAdminVerified: Boolean,
  stats: LudoStats,
  onOpenProfileCustomization: () -> Unit,
  onOpenTokenCustomization: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenAdminConsole: () -> Unit,
  onOpenPrivacyPolicy: () -> Unit,
  onRequestDeleteAccount: () -> Unit,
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
      ToyboxPanel(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("profile_signup_required_card"),
        cornerRadius = 22.dp,
        borderWidth = 3.dp,
        borderColor = GoldAccent,
        shadowDepth = 6.dp,
        contentPadding = PaddingValues(16.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(GoldContainer)
                .border(1.5.dp, GoldAccent, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Login,
                contentDescription = "Sign up required",
                tint = GoldInkDeep,
                modifier = Modifier.size(22.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Sign Up Required",
                style = MaterialTheme.typography.titleMedium,
                color = ArenaTextPrimary,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(
                text = "Unlock Stats, Global Rank, Coins & Cloud Sync",
                style = MaterialTheme.typography.labelSmall,
                color = GoldInk,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          Text(
            text = "Sign in or create an account with Google to access Player Stats, Global Rank, online rewards, and save your progress.",
            style = MaterialTheme.typography.bodySmall,
            color = ArenaTextSecondary,
          )
          if (!isOnline) {
            Text(
              text = "Offline — connect to the internet to sign in with Google.",
              style = MaterialTheme.typography.bodySmall,
              color = GoldInkDeep,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.testTag("profile_offline_signin_notice"),
            )
          }
          if (authError != null) {
            Text(
              text = authError.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = com.example.ui.theme.RedPalette.deep,
              fontWeight = FontWeight.SemiBold,
            )
          }
          ToyboxButton(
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
            enabled = !isSigningIn && isOnline,
            faceColor = ToyboxCandyGreen,
            lipColor = ToyboxCandyGreenLip,
            borderColor = Color.White,
            contentColor = Color.White,
            cornerRadius = 16.dp,
            lipDepth = 5.dp,
            minHeight = 50.dp,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("profile_google_signin_button"),
          ) {
            if (isSigningIn) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.5.dp,
              )
            } else {
              Icon(imageVector = Icons.AutoMirrored.Rounded.Login, contentDescription = null, tint = Color.White)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.sign_in_with_google),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
              )
            }
          }
        }
      }
    }

    if (isVerifiedAdmin && isOnline) {
      ToyboxButton(
        onClick = onOpenAdminConsole,
        faceColor = VibgyorLavender,
        lipColor = darkenColor(VibgyorLavender, 0.70f),
        borderColor = Color.White,
        contentColor = Color.White,
        cornerRadius = 18.dp,
        minHeight = 52.dp,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("profile_admin_console_button"),
      ) {
        Icon(imageVector = Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = Color.White)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Admin Overview & Moderation Console",
          fontFamily = LilitaOneFontFamily,
          color = GoldAccent,
        )
      }
    }

    ToyboxPanel(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("profile_summary_card"),
      cornerRadius = 22.dp,
      borderWidth = 2.dp,
      borderColor = ToyboxPanelBorder,
      contentPadding = PaddingValues(18.dp),
    ) {
      Column(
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
              color = GoldContainer,
              border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
            ) {
              Text(
                text = "${stats.rankTitle}  •  ${stats.leagueTrophies} Trophies",
                style = MaterialTheme.typography.labelMedium,
                color = GoldInkDeep,
                fontWeight = FontWeight.Bold,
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
          border = BorderStroke(1.5.dp, ToyboxPanelBorder.copy(alpha = 0.7f)),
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
              color = GoldInk,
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
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ToyboxButton(
            onClick = onOpenProfileCustomization,
            faceColor = ToyboxCandyGreen,
            lipColor = ToyboxCandyGreenLip,
            borderColor = Color.White,
            contentColor = Color.White,
            cornerRadius = 18.dp,
            lipDepth = 7.dp,
            minHeight = 48.dp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("profile_open_customizer_button"),
          ) {
            Text(
              text = "Edit Profile & Dice",
              fontFamily = LilitaOneFontFamily,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          ToyboxButton(
            onClick = onOpenTokenCustomization,
            faceColor = VibgyorSkyBlue,
            lipColor = darkenColor(VibgyorSkyBlue, 0.70f),
            borderColor = Color.White,
            contentColor = Color.White,
            cornerRadius = 18.dp,
            lipDepth = 7.dp,
            minHeight = 48.dp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("profile_open_studio_button"),
          ) {
            Text(
              text = "Boards & Pawns",
              fontFamily = LilitaOneFontFamily,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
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

    OwnedShopItemsCard(stats = stats)

    ToyboxButton(
      onClick = onOpenSettings,
      faceColor = ToyboxPanelTop,
      lipColor = ToyboxShadowNavy,
      borderColor = ToyboxPanelBorder,
      contentColor = ArenaTextPrimary,
      cornerRadius = 18.dp,
      minHeight = 50.dp,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("profile_settings_button"),
    ) {
      Icon(imageVector = Icons.Rounded.Settings, contentDescription = null, tint = GoldAccent)
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "Audio & Vibration Settings",
        fontFamily = LilitaOneFontFamily,
        color = ArenaTextPrimary,
      )
    }

    ToyboxButton(
      onClick = onOpenPrivacyPolicy,
      faceColor = ToyboxPanelTop,
      lipColor = ToyboxShadowNavy,
      borderColor = ToyboxPanelBorder,
      contentColor = ArenaTextPrimary,
      cornerRadius = 18.dp,
      minHeight = 50.dp,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("profile_privacy_policy_button"),
    ) {
      Icon(imageVector = Icons.Rounded.PrivacyTip, contentDescription = null, tint = GoldAccent)
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = stringResource(R.string.privacy_policy_button),
        fontFamily = LilitaOneFontFamily,
        color = ArenaTextPrimary,
      )
    }

    if (currentUser != null && isOnline) {
      ToyboxButton(
        onClick = onRequestDeleteAccount,
        faceColor = VibgyorRed,
        lipColor = darkenColor(VibgyorRed, 0.70f),
        borderColor = Color.White,
        contentColor = Color.White,
        cornerRadius = 18.dp,
        minHeight = 50.dp,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("profile_delete_account_button"),
      ) {
        Icon(imageVector = Icons.Rounded.DeleteForever, contentDescription = null, tint = Color.White)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.delete_account_button),
          fontFamily = LilitaOneFontFamily,
          color = Color.White,
        )
      }
    }
  }
}

@Composable
internal fun ProfileStatBox(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  ToyboxPanel(
    modifier = modifier,
    cornerRadius = 22.dp,
    borderWidth = 2.5.dp,
    borderColor = Color.White,
    topColor = ToyboxPuffyWhite,
    bottomColor = ToyboxPuffyIceBlue,
    shadowColor = ToyboxPuffyLip,
    shadowDepth = 6.dp,
    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = ToyboxStickerInk,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color(0xFF475569),
        maxLines = 1,
      )
    }
  }
}

@Composable
internal fun OwnedShopItemsCard(
  stats: LudoStats,
) {
  val boughtItems = remember(stats.unlockedItems, stats.equippedBoardTheme, stats.equippedDiceTheme, stats.equippedTokenStyle) {
    stats.unlockedItems
      .distinct()
      .filter { it !in com.example.data.CoinEconomyCatalog.STARTER_FREE_ITEMS }
      .sorted()
  }

  ToyboxPanel(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("profile_owned_items_card"),
    cornerRadius = 20.dp,
    borderWidth = 2.dp,
    borderColor = ToyboxPanelBorder,
    shadowDepth = 6.dp,
    contentPadding = PaddingValues(16.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "OWNED SHOP ITEMS",
          style = MaterialTheme.typography.labelSmall,
          color = GoldInk,
          fontWeight = FontWeight.Bold,
        )
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = GoldContainer,
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
        ) {
          Text(
            text = "${boughtItems.size} Bought",
            style = MaterialTheme.typography.labelSmall,
            color = GoldInkDeep,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }

      if (boughtItems.isEmpty()) {
        Text(
          text = "No purchased items yet. Reach Champion II (3,600+ Trophies) to buy the Chess Arena board, Black & White die, or Chess Small Pawn for 4,000 Coins each.",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          boughtItems.forEach { itemId ->
            val category = com.example.data.CoinEconomyCatalog.categoryOf(itemId)
            val title = when (category) {
              ShopCategory.BOARD -> boardSkinTitle(itemId)
              ShopCategory.DICE -> diceSkinTitle(itemId)
              ShopCategory.TOKEN -> tokenSkinTitle(itemId)
              ShopCategory.AVATAR, null -> itemId
            }
            val categoryLabel = category?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Item"
            val equipped = itemId == stats.equippedBoardTheme ||
              itemId == stats.equippedDiceTheme ||
              itemId == stats.equippedTokenStyle
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (equipped) MintSuccess.copy(alpha = 0.14f) else ArenaSurfaceElevated,
              border = BorderStroke(1.dp, if (equipped) MintSuccess else ArenaOutline),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_owned_item_$itemId"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = ArenaTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = categoryLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaTextSecondary,
                  )
                }
                Text(
                  text = if (equipped) "Equipped" else "Owned",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (equipped) MintSuccess else GoldInkDeep,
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

@Composable
internal fun PlayerValueCard(
  breakdown: PlayerValueBreakdown,
  seasonTitle: String,
  daysLeftInSeason: Int,
  onOpenInfo: () -> Unit,
) {
  ToyboxPanel(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("player_value_card"),
    cornerRadius = 20.dp,
    borderWidth = 2.dp,
    borderColor = GoldAccent.copy(alpha = 0.8f),
    shadowDepth = 6.dp,
    contentPadding = PaddingValues(16.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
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
            color = GoldInk,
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
              color = GoldContainer,
              border = BorderStroke(1.5.dp, GoldAccent),
            ) {
              Text(
                text = breakdown.tierLabel,
                style = MaterialTheme.typography.labelSmall,
                color = GoldInkDeep,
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
            containerColor = GoldContainer,
            contentColor = GoldInkDeep,
          ),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
            contentDescription = "How Player Value is calculated",
          )
        }
      }

      // Colorful RPG stat badges
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        ToyboxStatBadge(
          label = "Trophies",
          points = breakdown.trophyPoints,
          icon = Icons.Rounded.EmojiEvents,
          accentColor = RarityLegendaryGold,
          modifier = Modifier.weight(1f),
        )
        ToyboxStatBadge(
          label = "Skill",
          points = breakdown.skillPoints,
          icon = Icons.Rounded.Bolt,
          accentColor = RarityCommonGreen,
          modifier = Modifier.weight(1f),
        )
        ToyboxStatBadge(
          label = "Cups",
          points = breakdown.tournamentPoints,
          icon = Icons.Rounded.Star,
          accentColor = RarityRareBlue,
          modifier = Modifier.weight(1f),
        )
        ToyboxStatBadge(
          label = "Activity",
          points = breakdown.activityPoints,
          icon = Icons.Rounded.SportsEsports,
          accentColor = Color(0xFFFF8F00),
          modifier = Modifier.weight(1f),
        )
        ToyboxStatBadge(
          label = "Gear",
          points = breakdown.progressionPoints,
          icon = Icons.Rounded.Palette,
          accentColor = RarityEpicPurple,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
internal fun PlayerValueExplanationDialog(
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
internal fun PlayerValuePill(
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
internal fun PlayerValueFactorRow(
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

