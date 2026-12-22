package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.PlayerColor
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.palette

internal fun emoteAlignmentForSeat(
  boardSlot: Int,
  color: PlayerColor,
  isHexBoard: Boolean,
): Alignment {
  if (isHexBoard) {
    return when (color) {
      PlayerColor.CYAN -> Alignment.TopStart
      PlayerColor.RED -> Alignment.TopCenter
      PlayerColor.GREEN -> Alignment.TopEnd
      PlayerColor.PURPLE -> Alignment.BottomStart
      PlayerColor.BLUE -> Alignment.BottomCenter
      PlayerColor.YELLOW -> Alignment.BottomEnd
      else -> Alignment.TopCenter
    }
  }
  return when (boardSlot.coerceIn(0, 3)) {
    0 -> Alignment.TopStart
    1 -> Alignment.TopEnd
    2 -> Alignment.BottomEnd
    else -> Alignment.BottomStart
  }
}

@Composable
internal fun BoardEmoteBubblesOverlay(
  bubbles: List<BoardEmoteBubble>,
  isHexBoard: Boolean,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize()) {
    bubbles.forEach { bubble ->
      val align = emoteAlignmentForSeat(bubble.boardSlot, bubble.playerColor, isHexBoard)
      val pal = bubble.playerColor.palette()
      AnimatedVisibility(
        visible = true,
        enter = scaleIn(
          initialScale = 0.4f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
          ),
        ) + fadeIn(),
        exit = scaleOut(targetScale = 0.7f) + fadeOut(),
        modifier = Modifier
          .align(align)
          .padding(horizontal = 10.dp, vertical = 14.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = ArenaSurfaceElevated.copy(alpha = 0.96f),
          shadowElevation = 10.dp,
          border = BorderStroke(2.dp, pal.primary),
          modifier = Modifier.testTag("board_emote_bubble_${bubble.playerColor.name.lowercase()}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(pal.primary),
            )
            Text(
              text = bubble.emoji,
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = bubble.label,
              style = MaterialTheme.typography.labelMedium,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}
