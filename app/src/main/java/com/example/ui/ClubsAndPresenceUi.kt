package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClubFeedSnapshot
import com.example.data.PresenceState
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RedPalette
import com.example.ui.theme.palette

@Composable
fun PresenceIndicatorBadge(
  status: PresenceState,
  roomCode: String = "",
  modifier: Modifier = Modifier,
) {
  val dotColor = when (status) {
    PresenceState.ONLINE -> MintSuccess
    PresenceState.IN_MATCH -> GoldAccent
    PresenceState.OFFLINE -> Color(0xFF8E99B8)
  }
  val text = if (status == PresenceState.IN_MATCH && roomCode.isNotBlank()) {
    "In Match • $roomCode"
  } else {
    status.label
  }
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(dotColor),
    )
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = dotColor,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun ClubsDialog(
  visible: Boolean,
  myUid: String?,
  snapshot: ClubFeedSnapshot,
  isBusy: Boolean,
  statusMessage: String?,
  onRefresh: (String) -> Unit,
  onCreateClub: (name: String, tag: String, description: String, minTrophies: Int) -> Unit,
  onJoinClub: (clubId: String) -> Unit,
  onLeaveClub: () -> Unit,
  onSendMessage: (clubId: String, text: String) -> Unit,
  onChallengePlayer: (uid: String, name: String) -> Unit = { _, _ -> },
  onDismiss: () -> Unit,
) {
  if (!visible) return

  var tabIdx by remember { mutableIntStateOf(if (snapshot.myClub != null) 0 else 1) }
  var searchQuery by remember { mutableStateOf("") }
  var chatInput by remember { mutableStateOf("") }
  var clubNameInput by remember { mutableStateOf("") }
  var clubTagInput by remember { mutableStateOf("") }
  var clubDescInput by remember { mutableStateOf("") }
  var minTrophiesInput by remember { mutableStateOf("0") }

  LaunchedEffect(visible) {
    if (visible && !myUid.isNullOrBlank()) {
      onRefresh(searchQuery)
    }
  }
  LaunchedEffect(snapshot.myClub?.id) {
    if (snapshot.myClub != null) {
      if (tabIdx == 1 || tabIdx == 2) tabIdx = 0
      clubNameInput = ""
      clubTagInput = ""
      clubDescInput = ""
      minTrophiesInput = "0"
    }
  }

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
          Icon(imageVector = Icons.Rounded.Groups, contentDescription = null, tint = GoldAccent)
          Text(
            text = "Royal Clubs",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
          )
        }
        Row {
          IconButton(
            onClick = { onRefresh(searchQuery) },
            enabled = !isBusy && !myUid.isNullOrBlank(),
            modifier = Modifier
              .size(48.dp)
              .testTag("clubs_refresh_button"),
          ) {
            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Refresh clubs", tint = GoldAccent)
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(48.dp)
              .testTag("clubs_close_button"),
          ) {
            Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close clubs", tint = ArenaTextSecondary)
          }
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 460.dp)
          .verticalScroll(rememberScrollState())
          .testTag("clubs_dialog"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (myUid.isNullOrBlank()) {
          Text(
            text = "Sign in with Google to create or join clubs, track online clubmates, and chat.",
            style = MaterialTheme.typography.bodySmall,
            color = ArenaTextSecondary,
          )
          return@Column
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
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          val tabs = listOf(
            Triple(0, "Club", "clubs_tab_my_club"),
            Triple(1, "Browse", "clubs_tab_browse"),
            Triple(3, "Ranks", "clubs_tab_leaderboard"),
            Triple(2, "New", "clubs_tab_create"),
          )
          tabs.forEach { (idx, label, tag) ->
            val selected = tabIdx == idx
            Surface(
              onClick = { tabIdx = idx },
              shape = RoundedCornerShape(12.dp),
              color = if (selected) GoldAccent else ArenaSurface,
              border = BorderStroke(1.dp, if (selected) GoldAccent else ArenaOutline),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag(tag),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) Color(0xFF231900) else ArenaTextSecondary,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        when (tabIdx) {
          0 -> {
            val club = snapshot.myClub
            if (club == null) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArenaSurfaceElevated,
                border = BorderStroke(1.dp, ArenaOutline),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Icon(imageVector = Icons.Rounded.Shield, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(32.dp))
                  Text(
                    text = "You haven't joined a Club yet.",
                    style = MaterialTheme.typography.titleSmall,
                    color = ArenaTextPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "Browse open clubs or found your own squad to see live teammate presence and climb together.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ArenaTextSecondary,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                      onClick = { tabIdx = 1 },
                      modifier = Modifier.heightIn(min = 48.dp),
                      colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF231900)),
                    ) { Text("Browse Clubs", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                      onClick = { tabIdx = 2 },
                      modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Create Club") }
                  }
                }
              }
            } else {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = ArenaSurfaceElevated,
                border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.7f)),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${club.name} [${club.tag}]",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldAccent,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "${club.memberCount}/30 members • ${club.totalTrophies} Trophies",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaTextPrimary,
                      )
                    }
                    OutlinedButton(
                      onClick = onLeaveClub,
                      enabled = !isBusy,
                      modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("leave_club_button"),
                      border = BorderStroke(1.dp, RedPalette.highlight),
                    ) {
                      Text("Leave", color = RedPalette.highlight, fontWeight = FontWeight.Bold)
                    }
                  }
                  if (club.description.isNotBlank()) {
                    Text(
                      text = club.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = ArenaTextSecondary,
                    )
                  }
                }
              }

              ClubChestGoalCard(
                totalTrophies = club.totalTrophies,
                memberCount = club.memberCount,
              )

              Text(
                text = "Members (${snapshot.myClubMembers.size})",
                style = MaterialTheme.typography.labelLarge,
                color = ArenaTextPrimary,
                fontWeight = FontWeight.Bold,
              )
              snapshot.myClubMembers.forEach { member ->
                val (avIcon, avColor) = AVATAR_ICONS[member.avatarId.coerceIn(AVATAR_ICONS.indices)]
                val avPal = avColor.palette()
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = ArenaSurfaceElevated,
                  border = BorderStroke(1.dp, ArenaOutline),
                  modifier = Modifier.testTag("club_member_${member.uid}"),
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
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = member.displayName,
                          style = MaterialTheme.typography.labelLarge,
                          color = ArenaTextPrimary,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        if (member.role == "LEADER") {
                          Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = GoldAccent.copy(alpha = 0.2f),
                          ) {
                            Text(
                              text = "LEADER",
                              style = MaterialTheme.typography.labelSmall,
                              color = GoldAccent,
                              fontWeight = FontWeight.Bold,
                              modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                          }
                        }
                      }
                      PresenceIndicatorBadge(status = member.presenceStatus)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                      Text(
                        text = "${member.trophies} T",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text = member.leagueTitle.ifBlank { "Bronze III" },
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    if (member.uid != myUid) {
                      IconButton(
                        onClick = { onChallengePlayer(member.uid, member.displayName) },
                        enabled = !isBusy,
                        modifier = Modifier
                          .size(48.dp)
                          .testTag("club_challenge_member_${member.uid}"),
                        colors = IconButtonDefaults.iconButtonColors(
                          containerColor = GoldAccent.copy(alpha = 0.2f),
                          contentColor = GoldAccent,
                        ),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.SportsEsports,
                          contentDescription = "Challenge ${member.displayName}",
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                  }
                }
              }

              HorizontalDivider(color = ArenaOutline.copy(alpha = 0.45f))
              Text(
                text = "Club Chat",
                style = MaterialTheme.typography.labelLarge,
                color = ArenaTextPrimary,
                fontWeight = FontWeight.Bold,
              )
              if (snapshot.myClubMessages.isEmpty()) {
                Text(
                  text = "No club messages yet — say hi to your squad!",
                  style = MaterialTheme.typography.bodySmall,
                  color = ArenaTextSecondary,
                )
              } else {
                snapshot.myClubMessages.takeLast(10).forEach { msg ->
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ArenaSurfaceElevated,
                    border = BorderStroke(1.dp, ArenaOutline.copy(alpha = 0.6f)),
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                      verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      Text(
                        text = msg.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (msg.senderRole == "LEADER") GoldAccent else MintSuccess,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextPrimary,
                      )
                    }
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = chatInput,
                  onValueChange = { chatInput = it.take(160) },
                  label = { Text("Message club") },
                  singleLine = true,
                  colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldAccent,
                    unfocusedBorderColor = ArenaOutline,
                    focusedTextColor = ArenaTextPrimary,
                    unfocusedTextColor = ArenaTextPrimary,
                  ),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("club_chat_input"),
                )
                IconButton(
                  onClick = {
                    val trimmed = chatInput.trim()
                    if (trimmed.isNotEmpty()) {
                      onSendMessage(club.id, trimmed)
                      chatInput = ""
                    }
                  },
                  enabled = !isBusy && chatInput.isNotBlank(),
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("club_chat_send_button"),
                  colors = IconButtonDefaults.iconButtonColors(
                    containerColor = GoldAccent,
                    contentColor = Color(0xFF231900),
                  ),
                ) {
                  Icon(imageVector = Icons.AutoMirrored.Rounded.Send, contentDescription = "Send club message")
                }
              }
            }
          }

          1 -> {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(28) },
                label = { Text("Search name or tag") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = GoldAccent,
                  unfocusedBorderColor = ArenaOutline,
                  focusedTextColor = ArenaTextPrimary,
                  unfocusedTextColor = ArenaTextPrimary,
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("clubs_search_input"),
              )
              Button(
                onClick = { onRefresh(searchQuery) },
                enabled = !isBusy,
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("clubs_search_button"),
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF231900)),
              ) { Text("Find", fontWeight = FontWeight.Bold) }
            }

            if (snapshot.openClubs.isEmpty()) {
              Text(
                text = "No open clubs found yet. Be the first to create one!",
                style = MaterialTheme.typography.bodySmall,
                color = ArenaTextSecondary,
              )
            } else {
              snapshot.openClubs.forEach { club ->
                val isMine = snapshot.myClub?.id == club.id
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = ArenaSurfaceElevated,
                  border = BorderStroke(1.dp, if (isMine) GoldAccent else ArenaOutline),
                  modifier = Modifier.testTag("club_card_${club.id}"),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${club.name} [${club.tag}]",
                        style = MaterialTheme.typography.titleSmall,
                        color = ArenaTextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Icon(imageVector = Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(14.dp))
                        Text(
                          text = "${club.totalTrophies} • ${club.memberCount}/30 • Min ${club.minTrophies}",
                          style = MaterialTheme.typography.labelSmall,
                          color = GoldAccent,
                        )
                      }
                      if (club.description.isNotBlank()) {
                        Text(
                          text = club.description,
                          style = MaterialTheme.typography.labelSmall,
                          color = ArenaTextSecondary,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                    Button(
                      onClick = { onJoinClub(club.id) },
                      enabled = !isBusy && !isMine && snapshot.myClub == null && club.memberCount < 30,
                      modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("join_club_button_${club.id}"),
                      colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMine) MintSuccess.copy(alpha = 0.25f) else GoldAccent,
                        contentColor = if (isMine) MintSuccess else Color(0xFF231900),
                      ),
                    ) {
                      Text(if (isMine) "Joined" else "Join", fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            }
          }

          3 -> {
            val rankedClubs = remember(snapshot.openClubs, snapshot.myClub) {
              buildList {
                addAll(snapshot.openClubs)
                snapshot.myClub?.let { mine ->
                  if (none { it.id == mine.id }) add(mine)
                }
              }.sortedByDescending { it.totalTrophies }
            }
            Text(
              text = "Top Royal Clubs by Trophies",
              style = MaterialTheme.typography.labelLarge,
              color = GoldAccent,
              fontWeight = FontWeight.ExtraBold,
            )
            if (rankedClubs.isEmpty()) {
              Text(
                text = "No clubs ranked yet. Create a club to claim #1!",
                style = MaterialTheme.typography.bodySmall,
                color = ArenaTextSecondary,
              )
            } else {
              rankedClubs.forEachIndexed { idx, club ->
                val rank = idx + 1
                val isMine = snapshot.myClub?.id == club.id
                val rankTint = when (rank) {
                  1 -> GoldAccent
                  2 -> Color(0xFFD5E1FF)
                  3 -> Color(0xFFFFB074)
                  else -> ArenaTextSecondary
                }
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = ArenaSurfaceElevated,
                  border = BorderStroke(if (isMine || rank == 1) 1.5.dp else 1.dp, if (isMine) GoldAccent else ArenaOutline),
                  modifier = Modifier.testTag("club_rank_row_${club.id}"),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(rankTint.copy(alpha = 0.2f)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelMedium,
                        color = rankTint,
                        fontWeight = FontWeight.Black,
                      )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${club.name} [${club.tag}]",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isMine) GoldAccent else ArenaTextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "${club.memberCount}/30 members${if (isMine) " • Your Club" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaTextSecondary,
                      )
                    }
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = "${club.totalTrophies}",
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

          else -> {
            if (snapshot.myClub != null) {
              Text(
                text = "Leave your current club before creating a new club.",
                style = MaterialTheme.typography.bodySmall,
                color = GoldAccent,
              )
            } else {
              OutlinedTextField(
                value = clubNameInput,
                onValueChange = { clubNameInput = it.take(28) },
                label = { Text("Club Name (3–28 chars)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = GoldAccent,
                  unfocusedBorderColor = ArenaOutline,
                  focusedTextColor = ArenaTextPrimary,
                  unfocusedTextColor = ArenaTextPrimary,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("create_club_name_input"),
              )
              OutlinedTextField(
                value = clubTagInput,
                onValueChange = { raw -> clubTagInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(5) },
                label = { Text("Tag (2–5 chars, e.g. RYL)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = GoldAccent,
                  unfocusedBorderColor = ArenaOutline,
                  focusedTextColor = ArenaTextPrimary,
                  unfocusedTextColor = ArenaTextPrimary,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("create_club_tag_input"),
              )
              OutlinedTextField(
                value = clubDescInput,
                onValueChange = { clubDescInput = it.take(140) },
                label = { Text("Description (optional)") },
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = GoldAccent,
                  unfocusedBorderColor = ArenaOutline,
                  focusedTextColor = ArenaTextPrimary,
                  unfocusedTextColor = ArenaTextPrimary,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("create_club_desc_input"),
              )
              OutlinedTextField(
                value = minTrophiesInput,
                onValueChange = { raw -> minTrophiesInput = raw.filter { it.isDigit() }.take(4) },
                label = { Text("Minimum Trophies to Join") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = GoldAccent,
                  unfocusedBorderColor = ArenaOutline,
                  focusedTextColor = ArenaTextPrimary,
                  unfocusedTextColor = ArenaTextPrimary,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("create_club_min_trophies_input"),
              )
              Button(
                onClick = {
                  onCreateClub(
                    clubNameInput.trim(),
                    clubTagInput.trim(),
                    clubDescInput.trim(),
                    minTrophiesInput.toIntOrNull() ?: 0,
                  )
                },
                enabled = !isBusy && clubNameInput.trim().length >= 3 && clubTagInput.trim().length >= 2,
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .testTag("create_club_submit_button"),
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF231900)),
              ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Create Club", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    },
    confirmButton = {},
  )
}
