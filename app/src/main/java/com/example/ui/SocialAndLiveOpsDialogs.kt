package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FriendRecord
import com.example.data.FriendRequestRecord
import com.example.data.InboxNotificationItem
import com.example.data.LiveOpsBannerConfig
import com.example.data.PlayerSearchResult
import com.example.data.RoomInviteRecord
import com.example.data.SeasonRecapInfo
import com.example.data.SeasonSystem
import com.example.data.SocialRepository
import com.example.security.ProductionLockdownStatus
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.BluePalette
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RedPalette
import com.example.ui.theme.palette

@Composable
fun LiveOpsAnnouncementBanner(
  banner: LiveOpsBannerConfig,
  onCtaClick: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val accent = when (banner.severity.lowercase()) {
    "warning" -> RedPalette.highlight
    "event" -> GoldAccent
    else -> BluePalette.highlight
  }
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("liveops_announcement_banner"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.3.dp, accent.copy(alpha = 0.85f)),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Campaign,
          contentDescription = "Announcement",
          tint = accent,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = banner.title,
          style = MaterialTheme.typography.titleSmall,
          color = accent,
          fontWeight = FontWeight.ExtraBold,
          modifier = Modifier.weight(1f),
        )
      }
      Text(
        text = banner.message,
        style = MaterialTheme.typography.bodySmall,
        color = ArenaTextPrimary,
      )
      if (banner.ctaLabel.isNotBlank() && banner.ctaTarget != "none") {
        Button(
          onClick = { onCtaClick(banner.ctaTarget) },
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("liveops_banner_cta_button"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = if (accent == GoldAccent) Color(0xFF231900) else Color.White,
          ),
        ) {
          Text(
            text = banner.ctaLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
fun ProductionLockdownCard(
  status: ProductionLockdownStatus,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("production_lockdown_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = RedPalette.primary.copy(alpha = 0.16f)),
    border = BorderStroke(1.5.dp, RedPalette.highlight),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Security,
          contentDescription = "Release security check",
          tint = RedPalette.highlight,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = "Online Play Locked in This Release Build",
          style = MaterialTheme.typography.titleSmall,
          color = RedPalette.highlight,
          fontWeight = FontWeight.ExtraBold,
        )
      }
      status.reasons.forEach { reason ->
        Text(
          text = "• $reason",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextPrimary,
        )
      }
      Text(
        text = "Offline vs Bots, Pass & Play, and local Bluetooth remain unlocked.",
        style = MaterialTheme.typography.labelSmall,
        color = ArenaTextSecondary,
      )
    }
  }
}

@Composable
fun PlayerInboxDialog(
  visible: Boolean,
  items: List<InboxNotificationItem>,
  onMarkRead: (InboxNotificationItem) -> Unit,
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
        Icon(imageVector = Icons.Rounded.Notifications, contentDescription = null, tint = GoldAccent)
        Text("Player Inbox", style = MaterialTheme.typography.headlineSmall)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 380.dp)
          .verticalScroll(rememberScrollState())
          .testTag("player_inbox_dialog"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (items.isEmpty()) {
          Text(
            text = "No announcements or personal messages yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = ArenaTextSecondary,
          )
        } else {
          items.forEach { item ->
            val accent = when (item.category.lowercase()) {
              "reward" -> GoldAccent
              "alert", "maintenance" -> RedPalette.highlight
              "season", "event" -> MintSuccess
              else -> BluePalette.highlight
            }
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onMarkRead(item) }
                .testTag("inbox_item_${item.id}"),
              shape = RoundedCornerShape(14.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(
                width = if (!item.read) 1.4.dp else 1.dp,
                color = if (!item.read) accent else ArenaOutline,
              ),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ArenaTextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                  )
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.18f),
                  ) {
                    Text(
                      text = if (item.read) item.category.uppercase() else "NEW • ${item.category.uppercase()}",
                      style = MaterialTheme.typography.labelSmall,
                      color = accent,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
                Text(
                  text = item.body,
                  style = MaterialTheme.typography.bodySmall,
                  color = ArenaTextSecondary,
                )
                if (!item.read) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                  ) {
                    TextButton(
                      onClick = { onMarkRead(item) },
                      modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.MarkEmailRead,
                        contentDescription = null,
                        tint = MintSuccess,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("Mark read", color = MintSuccess, fontWeight = FontWeight.Bold)
                    }
                  }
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
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text("Close", color = GoldAccent, fontWeight = FontWeight.Bold)
      }
    },
  )
}

@Composable
fun SeasonRecapDialog(
  visible: Boolean,
  recap: SeasonRecapInfo?,
  onDismiss: () -> Unit,
) {
  if (!visible || recap == null || !recap.hasRecap) return
  LudoModalDialog(
    visible = true,
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(imageVector = Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldAccent)
        Text(
          text = "${SeasonSystem.seasonDisplayTitle(recap.seasonKey)} Recap",
          style = MaterialTheme.typography.headlineSmall,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .testTag("season_recap_dialog"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val mine = recap.myRanking
        if (mine != null) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = ArenaSurfaceElevated,
            border = BorderStroke(1.2.dp, GoldAccent),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = "Your Final Finish: #${mine.rank} of ${recap.playerCount}",
                style = MaterialTheme.typography.titleSmall,
                color = GoldAccent,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(
                text = "Trophies: ${mine.previousTrophies} -> ${mine.newTrophies} (${mine.newTierTitle})",
                style = MaterialTheme.typography.bodySmall,
                color = ArenaTextPrimary,
              )
              if (mine.payoutCoins > 0) {
                Text(
                  text = "Podium Reward Credited: +${mine.payoutCoins} Coins!",
                  style = MaterialTheme.typography.labelMedium,
                  color = MintSuccess,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        } else {
          Text(
            text = "A new ranked season (${SeasonSystem.seasonDisplayTitle(recap.currentSeasonKey)}) is underway after settling ${recap.playerCount} players.",
            style = MaterialTheme.typography.bodySmall,
            color = ArenaTextSecondary,
          )
        }

        if (recap.podium.isNotEmpty()) {
          Text(
            text = "Season Podium",
            style = MaterialTheme.typography.labelLarge,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          recap.podium.forEach { p ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(1.dp, ArenaOutline),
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
                    text = "#${p.rank} ${p.displayName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArenaTextPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${p.previousTrophies} Trophies • ${p.previousTierTitle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaTextSecondary,
                  )
                }
                if (p.payoutCoins > 0) {
                  Text(
                    text = "+${p.payoutCoins}",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldAccent,
                    fontWeight = FontWeight.ExtraBold,
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("season_recap_continue_button"),
        colors = ButtonDefaults.buttonColors(
          containerColor = GoldAccent,
          contentColor = Color(0xFF231900),
        ),
      ) {
        Text("Enter New Season", fontWeight = FontWeight.Bold)
      }
    },
  )
}

@Composable
fun FriendsAndInvitesDialog(
  visible: Boolean,
  myUid: String?,
  friends: List<FriendRecord>,
  friendRequests: List<FriendRequestRecord>,
  roomInvites: List<RoomInviteRecord>,
  activeWaitingRoomCode: String?,
  isBusy: Boolean,
  statusMessage: String?,
  suggestedPlayers: List<PlayerSearchResult> = emptyList(),
  searchResults: List<PlayerSearchResult> = emptyList(),
  isSearching: Boolean = false,
  onSearchPlayers: (String) -> Unit = {},
  onSendFriendRequest: (String) -> Unit,
  onRespondFriendRequest: (String, Boolean) -> Unit,
  onRemoveFriend: (String) -> Unit,
  onSendRoomInvite: (String, String) -> Unit,
  onChallengePlayer: (String, String) -> Unit = { _, _ -> },
  onRespondRoomInvite: (RoomInviteRecord, Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  var queryInput by remember { mutableStateOf("") }
  var hasSearched by remember { mutableStateOf(false) }
  var copiedFeedback by remember { mutableStateOf(false) }
  val clipboardManager = LocalClipboardManager.current
  val incomingFriendReqs = remember(friendRequests, myUid) {
    friendRequests.filter { it.toUid == myUid && it.status == "pending" }
  }
  val outgoingFriendReqs = remember(friendRequests, myUid) {
    friendRequests.filter { it.fromUid == myUid && it.status == "pending" }
  }
  val friendUidSet = remember(friends) { friends.map { it.uid }.toSet() }
  val pendingUidSet = remember(friendRequests, myUid) {
    friendRequests.filter { it.status == "pending" }
      .flatMap { listOf(it.fromUid, it.toUid) }
      .filter { it != myUid }
      .toSet()
  }
  val discoveredPlayers = remember(hasSearched, queryInput, searchResults, suggestedPlayers, myUid, friendUidSet, pendingUidSet) {
    val source = if (hasSearched || queryInput.isNotBlank()) {
      searchResults
    } else {
      suggestedPlayers
    }
    source.filter { it.uid != myUid && it.uid !in friendUidSet && !it.displayName.equals("Deleted Player", ignoreCase = true) }
      .map { it.copy(isPending = it.isPending || it.uid in pendingUidSet) }
      .take(10)
  }

  LudoModalDialog(
    visible = visible,
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(imageVector = Icons.Rounded.GroupAdd, contentDescription = null, tint = GoldAccent)
        Text("Friends & Room Invites", style = MaterialTheme.typography.headlineSmall)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 460.dp)
          .verticalScroll(rememberScrollState())
          .testTag("friends_invites_dialog"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (myUid.isNullOrBlank()) {
          Text(
            text = "Sign in with Google inside the Online Lobby or Profile tab to add friends and send room invites.",
            style = MaterialTheme.typography.bodySmall,
            color = ArenaTextSecondary,
          )
        } else {
          // My Copyable Friend ID Card
          val myFriendCode = remember(myUid) { SocialRepository.formatFriendCode(myUid) }
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = ArenaSurfaceElevated,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "My Friend ID",
                  style = MaterialTheme.typography.labelSmall,
                  color = ArenaTextSecondary,
                )
                Text(
                  text = "#$myFriendCode",
                  style = MaterialTheme.typography.titleMedium,
                  color = GoldAccent,
                  fontWeight = FontWeight.ExtraBold,
                )
                Text(
                  text = myUid,
                  style = MaterialTheme.typography.labelSmall,
                  color = ArenaTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              OutlinedButton(
                onClick = {
                  clipboardManager.setText(AnnotatedString(myUid))
                  copiedFeedback = true
                },
                modifier = Modifier
                  .height(48.dp)
                  .testTag("copy_my_friend_id_button"),
                border = BorderStroke(1.dp, if (copiedFeedback) MintSuccess else GoldAccent),
                colors = ButtonDefaults.outlinedButtonColors(
                  contentColor = if (copiedFeedback) MintSuccess else GoldAccent,
                ),
              ) {
                Icon(
                  imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                  contentDescription = "Copy my Friend ID",
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (copiedFeedback) "Copied" else "Copy", fontWeight = FontWeight.Bold)
              }
            }
          }

          if (!statusMessage.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
            ) {
              Text(
                text = statusMessage,
                style = MaterialTheme.typography.labelSmall,
                color = GoldAccent,
                modifier = Modifier.padding(10.dp),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = queryInput,
              onValueChange = {
                queryInput = it.take(64)
                if (it.isBlank()) {
                  hasSearched = false
                }
              },
              label = { Text("Search name or Friend ID") },
              singleLine = true,
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoldAccent,
                unfocusedBorderColor = ArenaOutline,
                focusedTextColor = ArenaTextPrimary,
                unfocusedTextColor = ArenaTextPrimary,
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("add_friend_uid_input"),
            )
            IconButton(
              onClick = {
                val trimmed = queryInput.trim()
                if (trimmed.isNotBlank()) {
                  hasSearched = true
                  onSearchPlayers(trimmed)
                }
              },
              enabled = !isBusy && !isSearching && queryInput.isNotBlank(),
              modifier = Modifier
                .size(48.dp)
                .testTag("search_players_button"),
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = ArenaSurfaceElevated,
                contentColor = GoldAccent,
              ),
            ) {
              Icon(imageVector = Icons.Rounded.Search, contentDescription = "Search players")
            }
            if (queryInput.trim().length >= 16 && !queryInput.trim().contains(" ")) {
              IconButton(
                onClick = {
                  onSendFriendRequest(queryInput.trim())
                  queryInput = ""
                  hasSearched = false
                },
                enabled = !isBusy,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("send_friend_request_button"),
                colors = IconButtonDefaults.iconButtonColors(
                  containerColor = GoldAccent,
                  contentColor = Color(0xFF231900),
                ),
              ) {
                Icon(imageVector = Icons.Rounded.PersonAdd, contentDescription = "Add friend by ID")
              }
            }
          }

          if (roomInvites.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MintSuccess.copy(alpha = 0.08f),
              border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.7f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("incoming_room_invites_banner"),
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "Incoming Room Invites (${roomInvites.size})",
                  style = MaterialTheme.typography.labelLarge,
                  color = MintSuccess,
                  fontWeight = FontWeight.ExtraBold,
                )
                roomInvites.forEach { inv ->
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ArenaSurfaceElevated,
                    border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.55f)),
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = "${inv.fromName} invited you",
                          style = MaterialTheme.typography.labelLarge,
                          color = ArenaTextPrimary,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = "Room ${inv.roomCode} • ${inv.maxPlayers}P",
                          style = MaterialTheme.typography.labelSmall,
                          color = GoldAccent,
                        )
                      }
                      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                          onClick = { onRespondRoomInvite(inv, false) },
                          enabled = !isBusy,
                          modifier = Modifier.size(48.dp),
                        ) {
                          Icon(imageVector = Icons.Rounded.Close, contentDescription = "Decline invite", tint = RedPalette.highlight)
                        }
                        IconButton(
                          onClick = { onRespondRoomInvite(inv, true) },
                          enabled = !isBusy,
                          modifier = Modifier.size(48.dp),
                          colors = IconButtonDefaults.iconButtonColors(containerColor = MintSuccess, contentColor = Color(0xFF06210E)),
                        ) {
                          Icon(imageVector = Icons.Rounded.Check, contentDescription = "Accept room invite")
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          if (isSearching) {
            Text(
              text = "Searching players...",
              style = MaterialTheme.typography.labelSmall,
              color = GoldAccent,
            )
          } else if (discoveredPlayers.isNotEmpty()) {
            Text(
              text = if (hasSearched || queryInput.isNotBlank()) "Matching Players" else "Suggested Players",
              style = MaterialTheme.typography.labelLarge,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )
            discoveredPlayers.forEach { player ->
              val (avIcon, avColor) = AVATAR_ICONS[player.avatarId.coerceIn(AVATAR_ICONS.indices)]
              val avPal = avColor.palette()
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = ArenaSurfaceElevated,
                border = BorderStroke(1.dp, ArenaOutline),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(32.dp)
                      .clip(CircleShape)
                      .background(avPal.primary)
                      .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(imageVector = avIcon, contentDescription = null, tint = avPal.onPrimary, modifier = Modifier.size(16.dp))
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = player.displayName,
                      style = MaterialTheme.typography.labelLarge,
                      color = ArenaTextPrimary,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "#${player.shortCode.ifBlank { SocialRepository.formatFriendCode(player.uid) }} • ${player.trophies} Trophies",
                      style = MaterialTheme.typography.labelSmall,
                      color = ArenaTextSecondary,
                    )
                  }
                  if (player.isPending) {
                    Text(
                      text = "Pending",
                      style = MaterialTheme.typography.labelSmall,
                      color = GoldAccent,
                      fontWeight = FontWeight.Bold,
                    )
                  } else {
                    Button(
                      onClick = { onSendFriendRequest(player.uid) },
                      enabled = !isBusy,
                      modifier = Modifier
                        .height(48.dp)
                        .testTag("add_suggested_friend_${player.uid}"),
                      colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = Color(0xFF231900),
                      ),
                    ) {
                      Icon(imageVector = Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Add", fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            }
          } else if (hasSearched) {
            Text(
              text = "No matching players found.",
              style = MaterialTheme.typography.labelSmall,
              color = ArenaTextSecondary,
            )
          }

          if (incomingFriendReqs.isNotEmpty()) {
            HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))
            Text(
              text = "Friend Requests (${incomingFriendReqs.size})",
              style = MaterialTheme.typography.labelLarge,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.Bold,
            )
            incomingFriendReqs.forEach { req ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = ArenaSurfaceElevated,
                border = BorderStroke(1.dp, ArenaOutline),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = req.fromName,
                    style = MaterialTheme.typography.labelLarge,
                    color = ArenaTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                      onClick = { onRespondFriendRequest(req.id, false) },
                      enabled = !isBusy,
                      modifier = Modifier.size(48.dp),
                    ) {
                      Icon(imageVector = Icons.Rounded.Close, contentDescription = "Decline friend request", tint = RedPalette.highlight)
                    }
                    IconButton(
                      onClick = { onRespondFriendRequest(req.id, true) },
                      enabled = !isBusy,
                      modifier = Modifier.size(48.dp),
                      colors = IconButtonDefaults.iconButtonColors(containerColor = GoldAccent, contentColor = Color(0xFF231900)),
                    ) {
                      Icon(imageVector = Icons.Rounded.Check, contentDescription = "Accept friend request")
                    }
                  }
                }
              }
            }
          }

          if (outgoingFriendReqs.isNotEmpty()) {
            Text(
              text = "Pending outgoing: ${outgoingFriendReqs.joinToString { it.toName }}",
              style = MaterialTheme.typography.labelSmall,
              color = ArenaTextSecondary,
            )
          }

          HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))
          Text(
            text = "Friends (${friends.size})",
            style = MaterialTheme.typography.labelLarge,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          if (friends.isEmpty()) {
            Text(
              text = "No friends added yet.",
              style = MaterialTheme.typography.bodySmall,
              color = ArenaTextSecondary,
            )
          } else {
            friends.forEach { friend ->
              val (avIcon, avColor) = AVATAR_ICONS[friend.avatarId.coerceIn(AVATAR_ICONS.indices)]
              val avPal = avColor.palette()
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = ArenaSurfaceElevated,
                border = BorderStroke(1.dp, ArenaOutline),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(34.dp)
                      .clip(CircleShape)
                      .background(avPal.primary)
                      .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(imageVector = avIcon, contentDescription = null, tint = avPal.onPrimary, modifier = Modifier.size(18.dp))
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = friend.displayName,
                      style = MaterialTheme.typography.labelLarge,
                      color = ArenaTextPrimary,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${friend.leagueTitle} • ${friend.trophies} Trophies",
                      style = MaterialTheme.typography.labelSmall,
                      color = GoldAccent,
                    )
                    PresenceIndicatorBadge(
                      status = friend.presenceStatus,
                      roomCode = friend.currentRoomCode,
                      modifier = Modifier.testTag("friend_presence_${friend.uid}"),
                    )
                  }
                  if (!activeWaitingRoomCode.isNullOrBlank()) {
                    IconButton(
                      onClick = { onSendRoomInvite(friend.uid, activeWaitingRoomCode) },
                      enabled = !isBusy,
                      modifier = Modifier.size(48.dp),
                      colors = IconButtonDefaults.iconButtonColors(containerColor = GoldAccent.copy(alpha = 0.2f), contentColor = GoldAccent),
                    ) {
                      Icon(imageVector = Icons.AutoMirrored.Rounded.Send, contentDescription = "Invite ${friend.displayName} to room")
                    }
                  } else {
                    IconButton(
                      onClick = { onChallengePlayer(friend.uid, friend.displayName) },
                      enabled = !isBusy,
                      modifier = Modifier
                        .size(48.dp)
                        .testTag("friend_challenge_${friend.uid}"),
                      colors = IconButtonDefaults.iconButtonColors(containerColor = GoldAccent.copy(alpha = 0.2f), contentColor = GoldAccent),
                    ) {
                      Icon(imageVector = Icons.Rounded.SportsEsports, contentDescription = "Challenge ${friend.displayName}")
                    }
                  }
                  IconButton(
                    onClick = { onRemoveFriend(friend.uid) },
                    enabled = !isBusy,
                    modifier = Modifier.size(48.dp),
                  ) {
                    Icon(imageVector = Icons.Rounded.PersonRemove, contentDescription = "Remove ${friend.displayName}", tint = RedPalette.highlight)
                  }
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
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text("Done", color = GoldAccent, fontWeight = FontWeight.Bold)
      }
    },
  )
}
