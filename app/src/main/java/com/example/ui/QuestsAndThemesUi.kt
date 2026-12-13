package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AchievementProgress
import com.example.data.AchievementSpec
import com.example.data.DailyLoginCatalog
import com.example.data.DailyLoginDayReward
import com.example.data.DailyMissionProgress
import com.example.data.DailyMissionType
import com.example.data.DailyQuestConstants
import com.example.data.LudoStats
import com.example.data.PowerUpType
import com.example.data.ProfileBadge
import com.example.data.ShopCategory
import com.example.game.PlayerColor
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintSuccess

internal fun ProfileBadge.icon(): ImageVector = when (this) {
  ProfileBadge.LUCKY_SIX -> Icons.Rounded.Casino
  ProfileBadge.HOMEBOUND_ACE -> Icons.Rounded.Flag
  ProfileBadge.ARENA_VETERAN -> Icons.Rounded.Shield
  ProfileBadge.QUEST_LEGEND -> Icons.Rounded.AutoAwesome
  ProfileBadge.FIRST_VICTOR -> Icons.Rounded.EmojiEvents
  ProfileBadge.DECATHLON_STAR -> Icons.Rounded.Star
  ProfileBadge.TWENTY_FIVE_MASTER -> Icons.Rounded.WorkspacePremium
  ProfileBadge.TACTICAL_HUNTER -> Icons.Rounded.Bolt
  ProfileBadge.UNSTOPPABLE_STREAK -> Icons.Rounded.LocalFireDepartment
  ProfileBadge.ARENA_MARATHON -> Icons.Rounded.SportsEsports
  ProfileBadge.QUEST_DEVOTEE -> Icons.Rounded.TaskAlt
  ProfileBadge.ROYAL_COLLECTOR -> Icons.Rounded.Palette
  ProfileBadge.SILVER_VANGUARD -> Icons.Rounded.Shield
  ProfileBadge.GOLD_CHALLENGER -> Icons.Rounded.Star
  ProfileBadge.PLATINUM_ELITE -> Icons.Rounded.Bolt
  ProfileBadge.DIAMOND_MASTER -> Icons.Rounded.Diamond
  ProfileBadge.CROWN_SOVEREIGN -> Icons.Rounded.WorkspacePremium
  ProfileBadge.CHAMPION_LEGEND -> Icons.Rounded.EmojiEvents
  ProfileBadge.CONQUEROR_SUPREME -> Icons.Rounded.AutoAwesome
}

@Composable
internal fun ProfileBadgeChip(
  badge: ProfileBadge,
  modifier: Modifier = Modifier,
) {
  val accent = Color(badge.accentHex)
  val deep = Color(badge.deepHex)
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = deep.copy(alpha = 0.85f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.8f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = badge.icon(),
        contentDescription = badge.title,
        tint = accent,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = badge.title,
        style = MaterialTheme.typography.labelSmall,
        color = accent,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
internal fun ProfileBadgeSelectorSection(
  stats: LudoStats,
  onEquipBadge: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Bonus Profile Badges",
        style = MaterialTheme.typography.labelLarge,
        color = ArenaTextSecondary,
      )
      Text(
        text = "${stats.unlockedBadges.size}/${ProfileBadge.entries.size} Unlocked",
        style = MaterialTheme.typography.labelSmall,
        color = GoldAccent,
        fontWeight = FontWeight.Bold,
      )
    }

    val orderedBadges = remember(stats.unlockedBadges) {
      ProfileBadge.entries.sortedByDescending { it.id in stats.unlockedBadges }
    }
    orderedBadges.chunked(2).forEach { pair ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        pair.forEach { badge ->
          val unlocked = badge.id in stats.unlockedBadges
          val equipped = stats.equippedBadgeId == badge.id && unlocked
          val accent = Color(badge.accentHex)
          val deep = Color(badge.deepHex)

          Surface(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 56.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable(enabled = unlocked, role = Role.Button) {
                onEquipBadge(if (equipped) "" else badge.id)
              }
              .testTag("profile_badge_${badge.id}"),
            shape = RoundedCornerShape(14.dp),
            color = when {
              equipped -> deep.copy(alpha = 0.85f)
              unlocked -> ArenaSurfaceElevated
              else -> ArenaSurfaceElevated.copy(alpha = 0.45f)
            },
            border = BorderStroke(
              width = if (equipped) 1.5.dp else 1.dp,
              color = when {
                equipped -> accent
                unlocked -> accent.copy(alpha = 0.45f)
                else -> ArenaOutline
              },
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .background(if (unlocked) accent.copy(alpha = 0.2f) else ArenaSurface),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = if (unlocked) badge.icon() else Icons.Rounded.Lock,
                  contentDescription = badge.title,
                  tint = if (unlocked) accent else ArenaTextSecondary,
                  modifier = Modifier.size(18.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = badge.title,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (unlocked) ArenaTextPrimary else ArenaTextSecondary,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = when {
                    equipped -> "Equipped"
                    unlocked -> "Tap to equip"
                    else -> badge.sourceCategory
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = if (equipped) accent else ArenaTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
        if (pair.size == 1) {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
internal fun BoardThemeSelectorDialog(
  visible: Boolean,
  stats: LudoStats,
  economyMessage: String? = null,
  onSelectOrPurchaseBoardTheme: (itemId: String, cost: Int, category: ShopCategory) -> Unit,
  onOpenThemeStudio: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  LudoModalDialog(
    visible = visible,
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Palette,
          contentDescription = null,
          tint = GoldAccent,
        )
        Text(
          text = "Board Theme Menu",
          style = MaterialTheme.typography.headlineSmall,
          modifier = Modifier.testTag("board_theme_selector_dialog"),
        )
      }
    },
    text = {
      val signatureIds = remember {
        listOf("board_classic_wood", "board_futuristic_neon", "board_royal_marble")
      }
      val signatureOptions = remember {
        signatureIds.mapNotNull { id -> BOARD_SKIN_OPTIONS.firstOrNull { it.id == id } }
      }
      val otherBoardOptions = remember {
        BOARD_SKIN_OPTIONS.filter { it.id !in signatureIds }
      }

      Column(
        modifier = Modifier
          .heightIn(max = 460.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Pick your board design — Classic Wood, Neon Futuristic, Royal Marble, or unlockable arena boards.",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )

        if (!economyMessage.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = ArenaSurfaceElevated,
            border = BorderStroke(1.dp, GoldAccent),
          ) {
            Text(
              text = economyMessage,
              style = MaterialTheme.typography.labelSmall,
              color = GoldAccent,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
          }
        }

        Text(
          text = "Signature Board Designs",
          style = MaterialTheme.typography.labelLarge,
          color = GoldAccent,
          fontWeight = FontWeight.Bold,
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("signature_board_themes_row"),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          signatureOptions.forEach { option ->
            val equipped = stats.equippedBoardTheme == option.id
            Surface(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = !equipped, role = Role.Button) {
                  onSelectOrPurchaseBoardTheme(option.id, option.cost, ShopCategory.BOARD)
                }
                .testTag("signature_theme_card_${option.id}"),
              shape = RoundedCornerShape(16.dp),
              color = if (equipped) MintSuccess.copy(alpha = 0.14f) else ArenaSurfaceElevated,
              border = BorderStroke(
                width = if (equipped) 1.8.dp else 1.dp,
                color = if (equipped) MintSuccess else option.accentColor.copy(alpha = 0.55f),
              ),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                      width = 1.5.dp,
                      color = if (equipped) MintSuccess else option.accentColor.copy(alpha = 0.85f),
                      shape = RoundedCornerShape(12.dp),
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  Canvas(modifier = Modifier.fillMaxSize()) {
                    drawBoardThemeMiniPreview(option.id)
                  }
                }
                Text(
                  text = option.title,
                  style = MaterialTheme.typography.labelMedium,
                  color = ArenaTextPrimary,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = if (equipped) MintSuccess.copy(alpha = 0.22f) else option.accentColor.copy(alpha = 0.18f),
                ) {
                  Text(
                    text = if (equipped) "Active" else "Select",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (equipped) MintSuccess else option.accentColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
            }
          }
        }

        Text(
          text = "More Arena Themes",
          style = MaterialTheme.typography.labelLarge,
          color = ArenaTextSecondary,
          fontWeight = FontWeight.SemiBold,
        )

        otherBoardOptions.forEach { option ->
          val owned = option.id in stats.unlockedItems || (option.cost == 0 && option.rankRewardId == null)
          val isRankLocked = !owned && option.rankRewardId != null
          val equipped = stats.equippedBoardTheme == option.id
          val canAfford = stats.isBackendEconomySynced && stats.coins >= option.cost
          val clickable = !equipped && (owned || (canAfford && !isRankLocked))

          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable(enabled = clickable, role = Role.Button) {
                onSelectOrPurchaseBoardTheme(option.id, option.cost, ShopCategory.BOARD)
              }
              .testTag("board_theme_option_${option.id}"),
            shape = RoundedCornerShape(16.dp),
            color = if (equipped) MintSuccess.copy(alpha = 0.12f) else ArenaSurfaceElevated,
            border = BorderStroke(
              width = if (equipped) 1.8.dp else 1.dp,
              color = if (equipped) MintSuccess else ArenaOutline,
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
                  .clip(RoundedCornerShape(12.dp))
                  .border(1.5.dp, option.accentColor.copy(alpha = 0.8f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
              ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                  drawBoardThemeMiniPreview(option.id)
                }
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
                    text = option.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ArenaTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = option.accentColor.copy(alpha = 0.16f),
                  ) {
                    Text(
                      text = option.badgeLabel,
                      style = MaterialTheme.typography.labelSmall,
                      color = option.accentColor,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                  }
                }
                Text(
                  text = option.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = ArenaTextSecondary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Button(
                onClick = { onSelectOrPurchaseBoardTheme(option.id, option.cost, ShopCategory.BOARD) },
                enabled = clickable,
                modifier = Modifier
                  .heightIn(min = 42.dp)
                  .testTag("board_theme_btn_${option.id}"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = GoldAccent,
                  contentColor = Color(0xFF231900),
                  disabledContainerColor = if (equipped) MintSuccess.copy(alpha = 0.22f) else ArenaSurface,
                  disabledContentColor = if (equipped) MintSuccess else ArenaTextSecondary,
                ),
              ) {
                when {
                  equipped -> {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = "Equipped",
                      modifier = Modifier.size(16.dp),
                    )
                  }
                  owned -> {
                    Text(
                      text = "Use",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  isRankLocked -> {
                    Text(
                      text = option.rankRequirementLabel ?: "Rank",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  else -> {
                    Text(
                      text = "${option.cost}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (onOpenThemeStudio != null) {
          TextButton(
            onClick = onOpenThemeStudio,
            modifier = Modifier.testTag("board_theme_open_studio_button"),
          ) {
            Text(text = "Tokens & Dice", color = ArenaTextPrimary)
          }
        }
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("board_theme_close_button"),
        ) {
          Text(text = stringResource(R.string.close), color = GoldAccent)
        }
      }
    },
  )
}

private enum class QuestsModalTab {
  DAILY_QUESTS,
  ACHIEVEMENTS,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DailyQuestsDialog(
  visible: Boolean,
  stats: LudoStats,
  economyMessage: String? = null,
  onClaimMission: (DailyMissionType) -> Unit,
  onClaimGrandBonus: () -> Unit,
  onClaimAchievement: (AchievementSpec) -> Unit = {},
  onDismiss: () -> Unit,
) {
  val missions = stats.dailyProgressForAll()
  val claimedCount = missions.count { it.claimed }
  val achievements = stats.achievementProgressList
  var activeTab by remember { mutableStateOf(QuestsModalTab.DAILY_QUESTS) }

  LudoModalDialog(
    visible = visible,
    onDismissRequest = onDismiss,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = if (activeTab == QuestsModalTab.DAILY_QUESTS) Icons.Rounded.TaskAlt else Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = GoldAccent,
          )
          Text(
            text = "Quests & Milestones",
            style = MaterialTheme.typography.titleLarge,
          )
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = GoldAccent.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.LocalFireDepartment,
              contentDescription = null,
              tint = GoldAccent,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "${stats.dailyQuestStreak}d Streak",
              style = MaterialTheme.typography.labelSmall,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .heightIn(max = 440.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // 2-Tab Segmented Switcher: Daily Quests vs Achievements
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ArenaSurfaceElevated)
            .border(1.dp, ArenaOutline, RoundedCornerShape(14.dp))
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          val questReady = stats.unclaimedMissionCount
          val achReady = stats.unclaimedAchievementCount
          listOf(
            QuestsModalTab.DAILY_QUESTS to (
              (if (questReady > 0) "Daily Quests ($questReady)" else "Daily Quests") to "tab_daily_quests"
              ),
            QuestsModalTab.ACHIEVEMENTS to (
              (if (achReady > 0) "Achievements ($achReady)" else "Achievements") to "tab_career_achievements"
              ),
          ).forEach { (tab, meta) ->
            val (label, tag) = meta
            val selected = activeTab == tab
            Surface(
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Tab) { activeTab = tab }
                .testTag(tag),
              shape = RoundedCornerShape(10.dp),
              color = if (selected) GoldAccent else Color.Transparent,
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = if (selected) Color(0xFF231900) else ArenaTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        Text(
          text = if (stats.isBackendEconomySynced) {
            "Online Only: Progress counts in Random Match & Online Coin Cups (Offline & Friends = 0)."
          } else {
            "Sign in with Google to track Online Quests & Achievements and claim Coins & Badges."
          },
          style = MaterialTheme.typography.bodySmall,
          color = if (stats.isBackendEconomySynced) ArenaTextSecondary else GoldAccent,
        )

        if (!economyMessage.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = ArenaSurfaceElevated,
            border = BorderStroke(1.dp, GoldAccent),
          ) {
            Text(
              text = economyMessage,
              style = MaterialTheme.typography.labelSmall,
              color = GoldAccent,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
          }
        }

        if (activeTab == QuestsModalTab.DAILY_QUESTS) {
          // Daily Grand Chest Completion Card
          val grandBadge = DailyQuestConstants.GRAND_CHEST_BADGE
          val grandAccent = Color(grandBadge.accentHex)
          val canClaimChest = stats.canClaimDailyGrandBonus
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color(grandBadge.deepHex).copy(alpha = 0.55f),
            border = BorderStroke(
              width = if (canClaimChest) 1.6.dp else 1.dp,
              color = if (canClaimChest) GoldAccent else grandAccent.copy(alpha = 0.5f),
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(grandAccent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.CardGiftcard,
                  contentDescription = "Daily Quest Grand Chest",
                  tint = grandAccent,
                  modifier = Modifier.size(22.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Daily Master Chest ($claimedCount/${missions.size})",
                  style = MaterialTheme.typography.titleSmall,
                  color = ArenaTextPrimary,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "+${DailyQuestConstants.GRAND_CHEST_BASE_COINS} Coins & ${grandBadge.title} Badge",
                  style = MaterialTheme.typography.labelSmall,
                  color = grandAccent,
                )
              }
              Button(
                onClick = onClaimGrandBonus,
                enabled = canClaimChest,
                modifier = Modifier
                  .heightIn(min = 40.dp)
                  .testTag("claim_daily_grand_bonus"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = GoldAccent,
                  contentColor = Color(0xFF231900),
                  disabledContainerColor = if (stats.dailyGrandBonusClaimed) MintSuccess.copy(alpha = 0.22f) else ArenaSurface,
                  disabledContentColor = if (stats.dailyGrandBonusClaimed) MintSuccess else ArenaTextSecondary,
                ),
              ) {
                Text(
                  text = if (stats.dailyGrandBonusClaimed) "Claimed" else "Open",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }

          missions.forEach { mission: DailyMissionProgress ->
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(
                width = 1.dp,
                color = when {
                  mission.canClaim -> GoldAccent
                  mission.claimed -> MintSuccess.copy(alpha = 0.55f)
                  else -> ArenaOutline
                },
              ),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = mission.title,
                      style = MaterialTheme.typography.titleSmall,
                      color = ArenaTextPrimary,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = mission.subtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = ArenaTextSecondary,
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Button(
                    onClick = { onClaimMission(mission.type) },
                    enabled = mission.canClaim,
                    modifier = Modifier
                      .heightIn(min = 40.dp)
                      .testTag("claim_mission_${mission.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                      containerColor = GoldAccent,
                      contentColor = Color(0xFF231900),
                      disabledContainerColor = if (mission.claimed) MintSuccess.copy(alpha = 0.20f) else ArenaSurface,
                      disabledContentColor = if (mission.claimed) MintSuccess else ArenaTextSecondary,
                    ),
                  ) {
                    when {
                      mission.claimed -> Text("Claimed", style = MaterialTheme.typography.labelMedium)
                      mission.canClaim -> Text("Claim", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                      else -> Text("+${mission.rewardCoins}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                  }
                }

                // Reward chips (Coins + Custom Token Skin or Profile Badge)
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GoldAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(13.dp),
                      )
                      Text(
                        text = "+${mission.rewardCoins} Coins",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }

                  val skinId = mission.bonusTokenSkinId
                  val skinTitle = mission.bonusTokenSkinTitle
                  if (skinId != null && skinTitle != null) {
                    val alreadyOwned = skinId in stats.unlockedItems
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = Color(0xFF231C48),
                      border = BorderStroke(1.dp, Color(0xFFA78BFA).copy(alpha = 0.7f)),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Canvas(modifier = Modifier.size(14.dp)) {
                          drawTokenPiece(
                            center = center,
                            radius = size.minDimension * 0.42f,
                            color = if (skinId == "token_candy_swirl") PlayerColor.PINK else PlayerColor.CYAN,
                            tokenStyleId = skinId,
                          )
                        }
                        Text(
                          text = if (alreadyOwned) "+${mission.type.repeatBonusCoins} Bonus Coins" else "$skinTitle Skin",
                          style = MaterialTheme.typography.labelSmall,
                          color = Color(0xFFD8CCFF),
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  }

                  val badge = mission.bonusBadge
                  if (badge != null) {
                    val badgeOwned = badge.id in stats.unlockedBadges
                    if (badgeOwned) {
                      Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ArenaSurface,
                        border = BorderStroke(1.dp, Color(badge.accentHex).copy(alpha = 0.55f)),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color(badge.accentHex),
                            modifier = Modifier.size(13.dp),
                          )
                          Text(
                            text = "+${mission.type.repeatBonusCoins} Bonus Coins",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(badge.accentHex),
                            fontWeight = FontWeight.Bold,
                          )
                        }
                      }
                    } else {
                      ProfileBadgeChip(badge = badge)
                    }
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  LinearProgressIndicator(
                    progress = { mission.progressFraction },
                    modifier = Modifier
                      .weight(1f)
                      .height(8.dp)
                      .clip(RoundedCornerShape(4.dp)),
                    color = if (mission.isCompleted) MintSuccess else GoldAccent,
                    trackColor = ArenaSurface,
                  )
                  Text(
                    text = "${mission.clampedCurrent}/${mission.target}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (mission.isCompleted) MintSuccess else ArenaTextSecondary,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        } else {
          achievements.forEach { ach: AchievementProgress ->
            val spec = ach.spec
            val canClaimAch = stats.isBackendEconomySynced && ach.canClaim
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("achievement_card_${spec.id}"),
              shape = RoundedCornerShape(16.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(
                width = 1.dp,
                color = when {
                  canClaimAch -> GoldAccent
                  ach.claimed -> MintSuccess.copy(alpha = 0.55f)
                  else -> ArenaOutline
                },
              ),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = spec.title,
                      style = MaterialTheme.typography.titleSmall,
                      color = ArenaTextPrimary,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = spec.subtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = ArenaTextSecondary,
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Button(
                    onClick = { onClaimAchievement(spec) },
                    enabled = canClaimAch,
                    modifier = Modifier
                      .heightIn(min = 40.dp)
                      .testTag("claim_achievement_${spec.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                      containerColor = GoldAccent,
                      contentColor = Color(0xFF231900),
                      disabledContainerColor = if (ach.claimed) MintSuccess.copy(alpha = 0.20f) else ArenaSurface,
                      disabledContentColor = if (ach.claimed) MintSuccess else ArenaTextSecondary,
                    ),
                  ) {
                    when {
                      ach.claimed -> Text("Claimed", style = MaterialTheme.typography.labelMedium)
                      canClaimAch -> Text("Claim", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                      else -> Text("+${spec.rewardCoins}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                  }
                }

                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GoldAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(13.dp),
                      )
                      Text(
                        text = "+${spec.rewardCoins} Coins",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                  ProfileBadgeChip(badge = spec.rewardBadge)
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  LinearProgressIndicator(
                    progress = { ach.progressFraction },
                    modifier = Modifier
                      .weight(1f)
                      .height(8.dp)
                      .clip(RoundedCornerShape(4.dp)),
                    color = if (ach.isCompleted) MintSuccess else GoldAccent,
                    trackColor = ArenaSurface,
                  )
                  Text(
                    text = "${ach.clampedCurrent}/${spec.target}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (ach.isCompleted) MintSuccess else ArenaTextSecondary,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("close_daily_quests_button"),
      ) {
        Text(text = stringResource(R.string.close), color = GoldAccent)
      }
    },
  )
}

@Composable
internal fun DailyLoginRewardDialog(
  visible: Boolean,
  stats: LudoStats,
  economyMessage: String? = null,
  onClaimReward: () -> Unit,
  onDismiss: () -> Unit,
) {
  val todayKey = DailyLoginCatalog.currentUtcDayKey()
  val alreadyClaimedToday = stats.lastLoginRewardDayKey == todayKey
  val nextCycleDay = stats.nextDailyLoginCycleDay
  val activeDayNum = if (alreadyClaimedToday) {
    ((stats.dailyLoginStreak - 1).coerceAtLeast(0) % 7) + 1
  } else {
    nextCycleDay
  }

  LudoModalDialog(
    visible = visible,
    onDismissRequest = onDismiss,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CardGiftcard,
            contentDescription = null,
            tint = GoldAccent,
          )
          Text(
            text = "Daily Rewards",
            style = MaterialTheme.typography.headlineSmall,
          )
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = GoldAccent.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.LocalFireDepartment,
              contentDescription = null,
              tint = GoldAccent,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "${stats.dailyLoginStreak}d Streak",
              style = MaterialTheme.typography.labelSmall,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .heightIn(max = 440.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = if (stats.isBackendEconomySynced) {
            "Log in on consecutive UTC days for escalating bonus Coins and offline Power-Ups (Re-Roll, Safe Shield & Lucky 6)!"
          } else {
            "Sign in with Google to claim Daily Login bonus Coins & Power-Ups safely synced to your cloud wallet."
          },
          style = MaterialTheme.typography.bodySmall,
          color = if (stats.isBackendEconomySynced) ArenaTextSecondary else GoldAccent,
        )

        // Power-Up Inventory Summary
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PowerUpType.entries.forEach { type ->
            val count = stats.powerUpCount(type)
            Surface(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(1.dp, ArenaOutline),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = "$count",
                  style = MaterialTheme.typography.titleMedium,
                  color = GoldAccent,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = type.shortLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = ArenaTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        if (!economyMessage.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = ArenaSurfaceElevated,
            border = BorderStroke(1.dp, GoldAccent),
          ) {
            Text(
              text = economyMessage,
              style = MaterialTheme.typography.labelSmall,
              color = GoldAccent,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
          }
        }

        // Days 1..6 in 2-column rows
        DailyLoginCatalog.SEVEN_DAY_REWARDS.take(6).chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            pair.forEach { reward ->
              DailyLoginDayTile(
                reward = reward,
                isClaimedPast = reward.cycleDay < activeDayNum || (alreadyClaimedToday && reward.cycleDay == activeDayNum),
                isReadyToday = !alreadyClaimedToday && reward.cycleDay == activeDayNum,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        // Day 7 Jackpot card
        val day7 = DailyLoginCatalog.SEVEN_DAY_REWARDS.last()
        DailyLoginDayTile(
          reward = day7,
          isClaimedPast = alreadyClaimedToday && activeDayNum == 7,
          isReadyToday = !alreadyClaimedToday && activeDayNum == 7,
          isJackpot = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("close_daily_login_button"),
        ) {
          Text(text = stringResource(R.string.close), color = ArenaTextSecondary)
        }
        Button(
          onClick = onClaimReward,
          enabled = !alreadyClaimedToday,
          modifier = Modifier
            .heightIn(min = 44.dp)
            .testTag("claim_daily_login_button"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
            disabledContainerColor = MintSuccess.copy(alpha = 0.22f),
            disabledContentColor = MintSuccess,
          ),
        ) {
          Text(
            text = when {
              alreadyClaimedToday -> "Claimed Today"
              !stats.isBackendEconomySynced -> "Sign In to Claim"
              else -> "Claim Day $activeDayNum"
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    },
  )
}

@Composable
private fun DailyLoginDayTile(
  reward: DailyLoginDayReward,
  isClaimedPast: Boolean,
  isReadyToday: Boolean,
  isJackpot: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.testTag("daily_login_day_${reward.cycleDay}"),
    shape = RoundedCornerShape(14.dp),
    color = when {
      isReadyToday -> GoldAccent.copy(alpha = 0.16f)
      isClaimedPast -> MintSuccess.copy(alpha = 0.12f)
      else -> ArenaSurfaceElevated
    },
    border = BorderStroke(
      width = if (isReadyToday) 1.8.dp else 1.dp,
      color = when {
        isReadyToday -> GoldAccent
        isClaimedPast -> MintSuccess.copy(alpha = 0.65f)
        else -> ArenaOutline
      },
    ),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (isJackpot) "Day 7 Royal Jackpot" else "Day ${reward.cycleDay}",
          style = MaterialTheme.typography.labelMedium,
          color = if (isReadyToday) GoldAccent else ArenaTextPrimary,
          fontWeight = FontWeight.Bold,
        )
        if (isClaimedPast) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Claimed",
            tint = MintSuccess,
            modifier = Modifier.size(16.dp),
          )
        } else if (isReadyToday) {
          Text(
            text = "TODAY",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
          )
        }
      }
      Text(
        text = "+${reward.coins} Coins",
        style = MaterialTheme.typography.labelLarge,
        color = GoldAccent,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = reward.summaryLabel().substringAfter("• ", ""),
        style = MaterialTheme.typography.labelSmall,
        color = ArenaTextSecondary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
