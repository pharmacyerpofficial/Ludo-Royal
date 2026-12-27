package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ShopCategory
import com.example.game.PlayerColor
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintSuccess

data class CosmeticPreviewItem(
  val id: String,
  val title: String,
  val subtitle: String,
  val cost: Int,
  val category: ShopCategory,
  val swatchColor: Color,
  val accentColor: Color,
  val badgeLabel: String? = null,
  val questRewardHint: String? = null,
  val rankRequirementLabel: String? = null,
  val isRankExclusive: Boolean = false,
  val milestoneLockLabel: String? = null,
  val avatarIcon: ImageVector? = null,
)

/**
 * Interactive live preview modal for Boards, Dice (with tap-to-roll 3D feel),
 * Tokens (color-switchable showcase), and Avatars before purchase.
 */
@Composable
fun CosmeticPreviewDialog(
  visible: Boolean,
  item: CosmeticPreviewItem?,
  owned: Boolean,
  equipped: Boolean,
  canAfford: Boolean,
  requiresSignIn: Boolean,
  equippedBoardThemeId: String,
  rankReadyToClaim: Boolean = false,
  onPrimaryAction: () -> Unit,
  onDismiss: () -> Unit,
) {
  if (!visible || item == null) return

  var sampleDieFace by remember(item.id) { mutableIntStateOf(6) }
  var rollCount by remember(item.id) { mutableIntStateOf(0) }
  var selectedTokenColorIdx by remember(item.id) { mutableIntStateOf(0) }
  val previewColors = PlayerColor.CLASSIC_COLORS
  val activeTokenColor = previewColors[selectedTokenColorIdx % previewColors.size]

  val dieRotationZ by animateFloatAsState(
    targetValue = rollCount * 90f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "previewDieSpin",
  )

  LudoModalDialog(
    visible = true,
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
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.Visibility,
            contentDescription = null,
            tint = GoldAccent,
          )
          Text(
            text = "Live Skin Preview",
            style = MaterialTheme.typography.titleLarge,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.ExtraBold,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(48.dp)
            .testTag("cosmetic_preview_close_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Close preview",
            tint = ArenaTextSecondary,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("cosmetic_preview_dialog"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = ArenaSurfaceElevated,
          border = BorderStroke(1.5.dp, item.accentColor.copy(alpha = 0.85f)),
          modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
        ) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(14.dp),
            contentAlignment = Alignment.Center,
          ) {
            when (item.category) {
              ShopCategory.BOARD -> {
                Box(
                  modifier = Modifier
                    .size(172.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(2.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
                ) {
                  Canvas(modifier = Modifier.fillMaxSize()) {
                    drawBoardThemeMiniPreview(item.id)
                  }
                }
              }

              ShopCategory.DICE -> {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(116.dp)
                      .clip(RoundedCornerShape(22.dp))
                      .background(ArenaSurface)
                      .border(2.dp, GoldAccent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                      .clickable {
                        sampleDieFace = (sampleDieFace % 6) + 1
                        rollCount += 1
                      }
                      .padding(14.dp)
                      .graphicsLayer { rotationZ = dieRotationZ }
                      .testTag("cosmetic_preview_roll_die"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                      drawDieFace(
                        value = sampleDieFace,
                        diceThemeId = item.id,
                      )
                    }
                  }
                  Text(
                    text = "Tap die to test-roll (showing $sampleDieFace)",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("cosmetic_preview_die_label"),
                  )
                }
              }

              ShopCategory.TOKEN -> {
                Box(
                  modifier = Modifier
                    .size(172.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, ArenaOutline, RoundedCornerShape(18.dp)),
                  contentAlignment = Alignment.Center,
                ) {
                  Canvas(modifier = Modifier.fillMaxSize()) {
                    drawBoardThemeMiniPreview(equippedBoardThemeId)
                  }
                  Canvas(
                    modifier = Modifier
                      .size(92.dp)
                      .testTag("cosmetic_preview_token_canvas"),
                  ) {
                    drawTokenPiece(
                      center = center,
                      radius = size.minDimension * 0.44f,
                      color = activeTokenColor,
                      tokenStyleId = item.id,
                    )
                  }
                }
              }

              ShopCategory.AVATAR -> {
                Box(
                  modifier = Modifier
                    .size(118.dp)
                    .clip(CircleShape)
                    .background(item.swatchColor)
                    .border(4.dp, item.accentColor, CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = item.avatarIcon ?: Icons.Rounded.Person,
                    contentDescription = item.title,
                    tint = Color.White,
                    modifier = Modifier.size(62.dp),
                  )
                }
              }
            }
          }
        }

        if (item.category == ShopCategory.TOKEN) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            previewColors.forEachIndexed { idx, pColor ->
              val selected = idx == selectedTokenColorIdx
              Surface(
                shape = CircleShape,
                color = when (pColor) {
                  PlayerColor.RED -> Color(0xFFE53935)
                  PlayerColor.GREEN -> Color(0xFF43A047)
                  PlayerColor.YELLOW -> Color(0xFFFBC02D)
                  else -> Color(0xFF1E88E5)
                },
                border = BorderStroke(
                  width = if (selected) 3.dp else 1.dp,
                  color = if (selected) Color.White else ArenaOutline,
                ),
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .clickable { selectedTokenColorIdx = idx }
                  .testTag("cosmetic_preview_color_${pColor.name.lowercase()}"),
              ) {}
            }
          }
        }

        if (item.category == ShopCategory.DICE) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = ArenaSurfaceElevated,
            border = BorderStroke(1.dp, ArenaOutline),
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                sampleDieFace = (sampleDieFace % 6) + 1
                rollCount += 1
              }
              .heightIn(min = 48.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Casino,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Roll Next Face",
                style = MaterialTheme.typography.labelLarge,
                color = ArenaTextPrimary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = item.title,
              style = MaterialTheme.typography.titleMedium,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.ExtraBold,
            )
            if (!item.badgeLabel.isNullOrBlank()) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = item.accentColor.copy(alpha = 0.2f),
              ) {
                Text(
                  text = item.badgeLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = item.accentColor,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
          }
          Text(
            text = item.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = ArenaTextSecondary,
            textAlign = TextAlign.Center,
          )
        }
      }
    },
    confirmButton = {
      val isQuestLocked = !owned && item.questRewardHint != null
      val isRankExclusiveLocked = !owned && item.isRankExclusive && item.rankRequirementLabel != null
      val isMilestoneLocked = !owned && !item.isRankExclusive && !item.milestoneLockLabel.isNullOrBlank()
      val actionEnabled = !equipped && (owned || (canAfford && !isMilestoneLocked) || isQuestLocked || isRankExclusiveLocked)
      Button(
        onClick = {
          onPrimaryAction()
          onDismiss()
        },
        enabled = actionEnabled,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("cosmetic_preview_action_button"),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (equipped) MintSuccess.copy(alpha = 0.2f) else GoldAccent,
          contentColor = if (equipped) MintSuccess else Color(0xFF231900),
          disabledContainerColor = if (equipped) MintSuccess.copy(alpha = 0.18f) else ArenaSurfaceElevated,
          disabledContentColor = if (equipped) MintSuccess else ArenaTextSecondary,
        ),
      ) {
        when {
          equipped -> {
            Icon(imageVector = Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Equipped", fontWeight = FontWeight.Bold)
          }
          owned -> Text("Equip Now", fontWeight = FontWeight.Bold)
          isQuestLocked -> Text(item.questRewardHint.orEmpty(), fontWeight = FontWeight.Bold)
          isRankExclusiveLocked -> Text(
            text = if (rankReadyToClaim) "Claim Rank Reward" else item.rankRequirementLabel.orEmpty(),
            fontWeight = FontWeight.Bold,
          )
          isMilestoneLocked -> Text(
            text = item.milestoneLockLabel.orEmpty(),
            fontWeight = FontWeight.Bold,
          )
          requiresSignIn -> Text("Sign in to Unlock", fontWeight = FontWeight.Bold)
          else -> {
            Icon(imageVector = Icons.Rounded.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Unlock for ${item.cost} Coins", fontWeight = FontWeight.Bold)
          }
        }
      }
    },
  )
}
