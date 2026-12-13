package com.example.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArenaBackgroundDeep
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary

@Stable
class ModalDismissGuard {
  private var lastDismissedAtMs by mutableLongStateOf(-1L)

  fun markDismissed() {
    lastDismissedAtMs = SystemClock.uptimeMillis()
  }

  fun canOpen(cooldownMs: Long = 280L): Boolean {
    if (lastDismissedAtMs < 0L) return true
    return (SystemClock.uptimeMillis() - lastDismissedAtMs) >= cooldownMs
  }
}

@Composable
fun rememberModalDismissGuard(): ModalDismissGuard {
  return remember { ModalDismissGuard() }
}

/**
 * In-window Material 3 modal dialog overlay that avoids separate OS Dialog window teardown
 * and absorbs trailing pointer events during dismissal so underlying buttons cannot be re-clicked.
 */
@Composable
fun LudoModalDialog(
  visible: Boolean,
  onDismissRequest: () -> Unit,
  title: @Composable () -> Unit,
  text: @Composable () -> Unit,
  confirmButton: @Composable () -> Unit,
  dismissButton: (@Composable () -> Unit)? = null,
) {
  BackHandler(enabled = visible) {
    onDismissRequest()
  }

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(durationMillis = 140)),
    exit = fadeOut(tween(durationMillis = 180)),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(ArenaBackgroundDeep.copy(alpha = 0.78f))
        .pointerInput(visible) {
          if (!visible) {
            awaitPointerEventScope {
              while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
              }
            }
          }
        }
        .clickable(
          enabled = visible,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismissRequest,
        )
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 420.dp)
          .animateEnterExit(
            enter = scaleIn(initialScale = 0.94f, animationSpec = tween(140)),
            exit = scaleOut(targetScale = 0.94f, animationSpec = tween(160)),
          )
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          ),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
        border = BorderStroke(1.5.dp, ArenaOutline),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          ProvideTextStyle(
            value = MaterialTheme.typography.headlineSmall.copy(color = ArenaTextPrimary),
          ) {
            title()
          }

          Box(modifier = Modifier.weight(1f, fill = false)) {
            ProvideTextStyle(
              value = MaterialTheme.typography.bodyMedium.copy(color = ArenaTextSecondary),
            ) {
              text()
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (dismissButton != null) {
              dismissButton()
              Spacer(modifier = Modifier.width(8.dp))
            }
            confirmButton()
          }
        }
      }
    }
  }
}
