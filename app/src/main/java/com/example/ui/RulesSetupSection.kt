package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.CaptureMode
import com.example.game.CapturePenalty
import com.example.game.LudoRules
import com.example.game.ThreeSixesPenalty
import com.example.game.WinCondition
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintSuccess

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RulesSetupSection(
  rules: LudoRules,
  playerCount: Int,
  onRulesChanged: ((LudoRules) -> LudoRules) -> Unit,
) {
  var customSelectedExplicitly by remember { mutableStateOf(!rules.isClassicPreset) }
  val isClassic = rules.isClassicPreset && !customSelectedExplicitly

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // Classic / Custom Preset Selector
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
        Text(
          text = "Rules Preset",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PresetCard(
            title = "Classic",
            subtitle = "Standard Ludo rules",
            icon = Icons.Rounded.AutoAwesome,
            selected = isClassic,
            onClick = {
              customSelectedExplicitly = false
              onRulesChanged { LudoRules.classic() }
            },
            modifier = Modifier
              .weight(1f)
              .testTag("preset_classic"),
          )
          PresetCard(
            title = "Custom",
            subtitle = "Tailor every rule",
            icon = Icons.Rounded.Tune,
            selected = !isClassic,
            onClick = { customSelectedExplicitly = true },
            modifier = Modifier
              .weight(1f)
              .testTag("preset_custom"),
          )
        }
      }
    }

    // 1. STARTING
    RulesGroupCard(title = "Starting", icon = Icons.Rounded.Flag) {
      RuleSwitchRow(
        title = "Need a 6 to leave home",
        subtitle = "Only a 6 moves tokens out of the home yard",
        checked = rules.needSixToLeaveHome && !rules.needOneOrSixToLeaveHome,
        onCheckedChange = { enabled ->
          customSelectedExplicitly = true
          onRulesChanged {
            it.copy(
              needSixToLeaveHome = enabled,
              needOneOrSixToLeaveHome = false,
            )
          }
        },
        testTag = "rule_need_six",
      )
      RuleDivider()
      RuleSwitchRow(
        title = "Need a 1 or 6 to leave home",
        subtitle = "Either a 1 or a 6 lets tokens exit the yard",
        checked = rules.needOneOrSixToLeaveHome,
        onCheckedChange = { enabled ->
          customSelectedExplicitly = true
          onRulesChanged {
            if (enabled) {
              it.copy(needOneOrSixToLeaveHome = true, needSixToLeaveHome = false)
            } else {
              it.copy(needOneOrSixToLeaveHome = false)
            }
          }
        },
        testTag = "rule_need_one_or_six",
      )
      RuleDivider()
      RuleDropdownRow(
        title = "Tokens per player",
        subtitle = "Play with 1 (quick), 2, 3, or 4 pawns per seat",
        selectedLabel = if (rules.tokensPerPlayer == 1) "1 Token" else "${rules.tokensPerPlayer} Tokens",
        options = listOf(1, 2, 3, 4),
        optionLabel = { if (it == 1) "1 Token (Quick)" else "$it Tokens" },
        onSelected = { count ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(tokensPerPlayer = count) }
        },
        testTag = "rule_tokens_per_player",
      )
    }

    // 2. CAPTURING
    val captureActive = rules.captureMode != CaptureMode.DISABLED
    RulesGroupCard(title = "Capturing", icon = Icons.Rounded.GpsFixed) {
      RuleDropdownRow(
        title = "Capture mode",
        subtitle = rules.captureMode.description,
        selectedLabel = rules.captureMode.label,
        options = CaptureMode.entries,
        optionLabel = {
          when (it) {
            CaptureMode.NORMAL -> "Normal"
            CaptureMode.FORCED -> "Forced (must capture)"
            CaptureMode.DISABLED -> "Disabled (no capturing)"
          }
        },
        onSelected = { mode ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(captureMode = mode) }
        },
        testTag = "rule_capture_mode",
      )
      RuleDivider()
      RuleSwitchRow(
        title = "Need a 6 to capture",
        subtitle = if (captureActive) "Can only capture opponents when moving with a 6" else "Capture is disabled",
        checked = rules.needSixToCapture && captureActive,
        enabled = captureActive,
        onCheckedChange = { enabled ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(needSixToCapture = enabled) }
        },
        testTag = "rule_need_six_capture",
      )
      RuleDivider()
      RuleDropdownRow(
        title = "When captured",
        subtitle = if (captureActive) "Effect on the captured token" else "Capture is disabled",
        selectedLabel = rules.capturePenalty.label,
        options = CapturePenalty.entries,
        optionLabel = { it.label },
        enabled = captureActive,
        onSelected = { penalty ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(capturePenalty = penalty) }
        },
        testTag = "rule_capture_penalty",
      )
      RuleDivider()
      RuleSwitchRow(
        title = "Safe star & start squares",
        subtitle = "Star squares and colored start squares protect tokens",
        checked = rules.safeStarSquares,
        onCheckedChange = { enabled ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(safeStarSquares = enabled) }
        },
        testTag = "rule_safe_stars",
      )
    }

    // 3. DICE
    RulesGroupCard(title = "Dice", icon = Icons.Rounded.Casino) {
      RuleSwitchRow(
        title = "Extra turn on 6",
        subtitle = "Rolling a 6 grants another roll",
        checked = rules.extraTurnOnSix,
        onCheckedChange = { enabled ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(extraTurnOnSix = enabled) }
        },
        testTag = "rule_extra_turn_six",
      )
      RuleDivider()
      RuleSwitchRow(
        title = "Extra turn after a capture",
        subtitle = "Capturing an opponent grants a bonus roll",
        checked = rules.extraTurnOnCapture,
        onCheckedChange = { enabled ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(extraTurnOnCapture = enabled) }
        },
        testTag = "rule_extra_turn_capture",
      )
      RuleDivider()
      RuleSwitchRow(
        title = "Extra turn on reaching center",
        subtitle = "Getting a token home grants a bonus roll",
        checked = rules.extraTurnOnCenter,
        onCheckedChange = { enabled ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(extraTurnOnCenter = enabled) }
        },
        testTag = "rule_extra_turn_center",
      )
      RuleDivider()
      RuleDropdownRow(
        title = "Three 6s in a row",
        subtitle = "Penalty on rolling a third consecutive 6",
        selectedLabel = rules.threeSixesPenalty.label,
        options = ThreeSixesPenalty.entries,
        optionLabel = { it.label },
        onSelected = { pen ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(threeSixesPenalty = pen) }
        },
        testTag = "rule_three_sixes",
      )
      RuleDivider()
      RuleDropdownRow(
        title = "Number of dice",
        subtitle = "Roll 1 die or 2 dice per turn",
        selectedLabel = "${rules.diceCount} ${if (rules.diceCount == 1) "Die" else "Dice"}",
        options = listOf(1, 2),
        optionLabel = { "$it ${if (it == 1) "Die" else "Dice"}" },
        onSelected = { count ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(diceCount = count) }
        },
        testTag = "rule_dice_count",
      )
    }

    // 4. MOVEMENT
    RulesGroupCard(title = "Movement", icon = Icons.AutoMirrored.Rounded.DirectionsRun) {
      RuleSwitchRow(
        title = "Blocking",
        subtitle = "Two tokens of the same color on a square can't be passed",
        checked = rules.blockingEnabled,
        onCheckedChange = { enabled ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(blockingEnabled = enabled) }
        },
        testTag = "rule_blocking",
      )
      RuleDivider()
      RuleSwitchRow(
        title = "Exact roll needed for center",
        subtitle = "Must roll exact steps to reach the finish",
        checked = rules.exactRollToCenter,
        onCheckedChange = { enabled ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(exactRollToCenter = enabled) }
        },
        testTag = "rule_exact_center",
      )
      RuleDivider()
      RuleSwitchRow(
        title = "Must move if available",
        subtitle = "Turn off to allow skipping a move",
        checked = rules.mustMoveIfAvailable,
        onCheckedChange = { enabled ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(mustMoveIfAvailable = enabled) }
        },
        testTag = "rule_must_move",
      )
      RuleDivider()
      RuleSwitchRow(
        title = "Stacked tokens move together",
        subtitle = "Own tokens sharing a square advance as a single group",
        checked = rules.stackedTokensMoveTogether,
        onCheckedChange = { enabled ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(stackedTokensMoveTogether = enabled) }
        },
        testTag = "rule_stacked_move",
      )
    }

    // 5. WINNING
    val canUseTeamMode = LudoRules.isTeamModeSupported(playerCount)
    RulesGroupCard(title = "Winning", icon = Icons.Rounded.EmojiEvents) {
      RuleDropdownRow(
        title = "Win condition",
        subtitle = "How a match concludes",
        selectedLabel = rules.winCondition.label,
        options = WinCondition.entries,
        optionLabel = { it.label },
        enabled = !(rules.teamMode && canUseTeamMode),
        onSelected = { cond ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(winCondition = cond) }
        },
        testTag = "rule_win_condition",
      )
      RuleDivider()
      RuleSwitchRow(
        title = "Team mode (2 vs 2)",
        subtitle = if (playerCount == 4) {
          "Seat 1+3 vs Seat 2+4 — win when both partners finish"
        } else {
          "Available with 4 players"
        },
        checked = rules.teamMode && canUseTeamMode,
        enabled = canUseTeamMode,
        onCheckedChange = { enabled ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(teamMode = enabled) }
        },
        testTag = "rule_team_mode",
      )
    }

    // 6. EXTRAS
    RulesGroupCard(title = "Extras", icon = Icons.Rounded.Timer) {
      RuleDropdownRow(
        title = "Turn timer",
        subtitle = "Auto-moves when time runs out",
        selectedLabel = if (rules.turnTimerSeconds == 0) "Off" else "${rules.turnTimerSeconds}s",
        options = listOf(0, 15, 30, 60),
        optionLabel = { if (it == 0) "Off" else "$it seconds" },
        onSelected = { sec ->
          customSelectedExplicitly = true
          onRulesChanged { it.copy(turnTimerSeconds = sec) }
        },
        testTag = "rule_turn_timer",
      )
    }

    // Active Rules Summary Card right before Start Game
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("active_rules_summary_card"),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurfaceElevated),
      border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.55f)),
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
          Text(
            text = "Active Rules Summary",
            style = MaterialTheme.typography.titleMedium,
            color = GoldAccent,
          )
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (rules.isClassicPreset) MintSuccess.copy(alpha = 0.16f) else GoldAccent.copy(alpha = 0.16f),
          ) {
            Text(
              text = if (rules.isClassicPreset) "Classic" else "Custom",
              style = MaterialTheme.typography.labelMedium,
              color = if (rules.isClassicPreset) MintSuccess else GoldAccent,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          rules.summaryTags(playerCount).forEach { tag ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = ArenaSurface,
              border = BorderStroke(1.dp, ArenaOutline),
            ) {
              Text(
                text = tag,
                style = MaterialTheme.typography.labelMedium,
                color = ArenaTextPrimary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PresetCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .height(68.dp)
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    color = if (selected) GoldAccent.copy(alpha = 0.16f) else ArenaSurfaceElevated,
    border = BorderStroke(
      width = if (selected) 2.dp else 1.dp,
      color = if (selected) GoldAccent else ArenaOutline,
    ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(if (selected) GoldAccent else ArenaSurface),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (selected) Color(0xFF231900) else ArenaTextSecondary,
          modifier = Modifier.size(20.dp),
        )
      }
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = if (selected) GoldAccent else ArenaTextPrimary,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun RulesGroupCard(
  title: String,
  icon: ImageVector,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 6.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = GoldAccent,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
        )
      }
      content()
    }
  }
}

@Composable
private fun RuleDivider() {
  HorizontalDivider(color = ArenaOutline.copy(alpha = 0.45f))
}

@Composable
private fun RuleSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  enabled: Boolean = true,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .alpha(if (enabled) 1f else 0.48f)
      .clickable(enabled = enabled) { onCheckedChange(!checked) }
      .padding(vertical = 10.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(end = 12.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = ArenaTextSecondary,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = if (enabled) onCheckedChange else null,
      enabled = enabled,
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color(0xFF231900),
        checkedTrackColor = GoldAccent,
        uncheckedThumbColor = ArenaTextSecondary,
        uncheckedTrackColor = ArenaSurfaceElevated,
        uncheckedBorderColor = ArenaOutline,
      ),
    )
  }
}

@Composable
private fun <T> RuleDropdownRow(
  title: String,
  subtitle: String,
  selectedLabel: String,
  options: List<T>,
  optionLabel: (T) -> String,
  enabled: Boolean = true,
  onSelected: (T) -> Unit,
  testTag: String,
) {
  var expanded by remember { mutableStateOf(false) }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .alpha(if (enabled) 1f else 0.48f)
      .clickable(enabled = enabled) { expanded = true }
      .padding(vertical = 10.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(end = 12.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = ArenaTextSecondary,
      )
    }

    Box {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = ArenaSurfaceElevated,
        border = BorderStroke(1.dp, ArenaOutline),
        modifier = Modifier.height(42.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = selectedLabel,
            style = MaterialTheme.typography.labelMedium,
            color = GoldAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Rounded.ArrowDropDown,
            contentDescription = "Choose $title",
            tint = ArenaTextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      DropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false },
        containerColor = ArenaSurfaceElevated,
      ) {
        options.forEach { opt ->
          DropdownMenuItem(
            text = {
              Text(
                text = optionLabel(opt),
                color = ArenaTextPrimary,
                style = MaterialTheme.typography.bodyMedium,
              )
            },
            onClick = {
              expanded = false
              onSelected(opt)
            },
          )
        }
      }
    }
  }
}
