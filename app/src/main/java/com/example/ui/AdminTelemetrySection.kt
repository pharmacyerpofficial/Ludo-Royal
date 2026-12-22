package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminTelemetrySnapshot
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RedPalette

@Composable
fun AdminTelemetrySection(
  telemetry: AdminTelemetrySnapshot?,
  isLoading: Boolean,
  onRunHealthProbe: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("admin_telemetry_section"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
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
            imageVector = Icons.Rounded.MonitorHeart,
            contentDescription = null,
            tint = GoldAccent,
            modifier = Modifier.size(20.dp),
          )
          Column {
            Text(
              text = "Deployment Checks & Telemetry",
              style = MaterialTheme.typography.titleSmall,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.ExtraBold,
            )
            Text(
              text = if (telemetry != null) {
                "Backend v${telemetry.backendVersion.ifBlank { "—" }} • Probe ${telemetry.probeLatencyMs}ms"
              } else {
                "Run a live backend health & readiness probe"
              },
              style = MaterialTheme.typography.labelSmall,
              color = ArenaTextSecondary,
            )
          }
        }
        Button(
          onClick = onRunHealthProbe,
          enabled = !isLoading,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("admin_run_health_probe_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
          ),
        ) {
          Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (isLoading) "Probing…" else "Probe", fontWeight = FontWeight.Bold)
        }
      }

      if (telemetry == null) {
        Text(
          text = "Tap Probe to verify Firestore connectivity, App Check enforcement, AdMob SSV readiness, and live room/club telemetry.",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          DeploymentCheckRow(
            label = "Firestore Database Probe",
            ok = telemetry.firestoreOk,
            detail = if (telemetry.firestoreOk) "Healthy (${telemetry.probeLatencyMs}ms)" else "Unreachable",
          )
          DeploymentCheckRow(
            label = "Backend App Check Enforcement",
            ok = telemetry.enforceAppCheck,
            detail = if (telemetry.enforceAppCheck) "Enforced" else "Optional / Dev",
          )
          DeploymentCheckRow(
            label = "AdMob SSV Verification Keys",
            ok = telemetry.admobSsvKeyConfigured,
            detail = if (telemetry.admobSsvKeyConfigured) "Configured" else "Missing SSV Env",
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TelemetryStatPill("Online Now", "${telemetry.onlineNowCount}", MintSuccess, Modifier.weight(1f))
          TelemetryStatPill("Active 24h", "${telemetry.activeUsers24h}", GoldAccent, Modifier.weight(1f))
          TelemetryStatPill("Clubs", "${telemetry.clubsCount}", ArenaTextPrimary, Modifier.weight(1f))
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TelemetryStatPill("Playing", "${telemetry.activeRooms}", MintSuccess, Modifier.weight(1f))
          TelemetryStatPill("Waiting", "${telemetry.waitingRooms}", GoldAccent, Modifier.weight(1f))
          TelemetryStatPill("Open Cups", "${telemetry.openTournaments}", ArenaTextPrimary, Modifier.weight(1f))
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TelemetryStatPill("Total Users", "${telemetry.totalUsers}", ArenaTextPrimary, Modifier.weight(1f))
          TelemetryStatPill(
            "Open Reports",
            "${telemetry.openReportsCount}",
            if (telemetry.openReportsCount > 0) RedPalette.highlight else MintSuccess,
            Modifier.weight(1f),
          )
          TelemetryStatPill("Audits 24h", "${telemetry.auditEvents24h}", GoldAccent, Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun DeploymentCheckRow(
  label: String,
  ok: Boolean,
  detail: String,
) {
  val accent = if (ok) MintSuccess else RedPalette.highlight
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = ArenaSurfaceElevated,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f),
      ) {
        Icon(
          imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
          contentDescription = if (ok) "Healthy" else "Warning",
          tint = accent,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.SemiBold,
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (ok) {
          Icon(
            imageVector = Icons.Rounded.CloudDone,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(14.dp),
          )
        }
        Text(
          text = detail,
          style = MaterialTheme.typography.labelSmall,
          color = accent,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun TelemetryStatPill(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = ArenaSurfaceElevated,
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        color = accent,
        fontWeight = FontWeight.ExtraBold,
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
