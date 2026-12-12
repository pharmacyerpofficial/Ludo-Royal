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
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.DailyMissionProgress
import com.example.data.DailyMissionType
import com.example.data.DailyQuestConstants
import com.example.data.LudoStats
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

internal data class BoardSkinOption(
  val id: String,
  val title: String,
  val subtitle: String,
  val cost: Int,
  val badgeLabel: String,
  val swatchColor: Color,
  val accentColor: Color,
)

internal val BOARD_SKIN_OPTIONS = listOf(
  BoardSkinOption(
    id = "board_classic_wood",
    title = "Classic Wood",
    subtitle = "Warm oiled oak & carved mahogany board",
    cost = 0,
    badgeLabel = "Wood",
    swatchColor = Color(0xFF4F2D17),
    accentColor = Color(0xFFD4A359),
  ),
  BoardSkinOption(
    id = "board_futuristic_neon",
    title = "Futuristic Neon",
    subtitle = "Cyberpunk carbon grid with glowing cyan trim",
    cost = 0,
    badgeLabel = "Neon",
    swatchColor = Color(0xFF0C1228),
    accentColor = Color(0xFF00F5D4),
  ),
  BoardSkinOption(
    id = "board_candy",
    title = "Candy Kingdom",
    subtitle = "Frosted strawberry glaze & sugar sprinkles",
    cost = 0,
    badgeLabel = "Candy",
    swatchColor = Color(0xFFD94A88),
    accentColor = Color(0xFFFFD6E8),
  ),
  BoardSkinOption(
    id = "board_classic",
    title = "Classic Parchment",
    subtitle = "Traditional warm ivory tournament board",
    cost = 0,
    badgeLabel = "Parchment",
    swatchColor = Color(0xFFFFFDF7),
    accentColor = Color(0xFFD9D3C7),
  ),
  BoardSkinOption(
    id = "board_emerald",
    title = "Emerald Felt",
    subtitle = "Rich tabletop casino felt surface",
    cost = 150,
    badgeLabel = "Premium",
    swatchColor = Color(0xFF154B37),
    accentColor = Color(0xFF2EE59D),
  ),
  BoardSkinOption(
    id = "board_midnight",
    title = "Midnight Royal",
    subtitle = "Sleek dark obsidian & gold grid",
    cost = 250,
    badgeLabel = "Premium",
    swatchColor = Color(0xFF161B38),
    accentColor = Color(0xFFFFCA28),
  ),
)

internal fun boardSkinTitle(themeId: String): String {
  return BOARD_SKIN_OPTIONS.firstOrNull { it.id == themeId }?.title ?: "Classic Parchment"
}

internal fun ProfileBadge.icon(): ImageVector = when (this) {
  ProfileBadge.LUCKY_SIX -> Icons.Rounded.Casino
  ProfileBadge.HOMEBOUND_ACE -> Icons.Rounded.Flag
  ProfileBadge.ARENA_VETERAN -> Icons.Rounded.Shield
  ProfileBadge.QUEST_LEGEND -> Icons.Rounded.AutoAwesome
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

    ProfileBadge.entries.chunked(2).forEach { pair ->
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
                    else -> "Daily Quests"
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
          text = "Board Themes",
          style = MaterialTheme.typography.headlineSmall,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .heightIn(max = 430.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Choose your Ludo board skin — switch between Classic Wood, Futuristic Neon, Candy, and more!",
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

        BOARD_SKIN_OPTIONS.forEach { option ->
          val owned = option.id in stats.unlockedItems || option.cost == 0
          val equipped = stats.equippedBoardTheme == option.id
          val canAfford = stats.isBackendEconomySynced && stats.coins >= option.cost
          val clickable = equipped || owned || canAfford

          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable(enabled = clickable && !equipped, role = Role.Button) {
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
                enabled = clickable && !equipped,
                modifier = Modifier
                  .heightIn(min = 42.dp)
                  .testTag("board_theme_btn_${option.id}"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (owned) GoldAccent else GoldAccent,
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
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.close), color = GoldAccent)
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DailyQuestsDialog(
  visible: Boolean,
  stats: LudoStats,
  economyMessage: String? = null,
  onClaimMission: (DailyMissionType) -> Unit,
  onClaimGrandBonus: () -> Unit,
  onDismiss: () -> Unit,
) {
  val missions = stats.dailyProgressForAll()
  val claimedCount = missions.count { it.claimed }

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
            imageVector = Icons.Rounded.TaskAlt,
            contentDescription = null,
            tint = GoldAccent,
          )
          Text(
            text = "Daily Quests",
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
          .heightIn(max = 430.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = if (stats.isBackendEconomySynced) {
            "Online Only: Progress counts in Random Match & Online Coin Cups (Offline & Friends = 0)."
          } else {
            "Sign in with Google to track Online Daily Quests, claim Coins, Badges & Token Skins."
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
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.close), color = GoldAccent)
      }
    },
  )
}
