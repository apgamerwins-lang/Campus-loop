package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CampusChatMessageItem
import com.example.data.model.Formatters
import com.example.ui.components.EmojiQuickBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ReplyPreviewBar
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.StudentAvatar
import com.example.ui.components.VerifiedStudentBadge
import com.example.ui.theme.LocalCampusColors
import com.example.ui.viewmodel.CampusLoopUiState

private fun campusRoomIcon(categoryKey: String): ImageVector = when (categoryKey) {
  "books" -> Icons.AutoMirrored.Filled.MenuBook
  "electronics" -> Icons.Default.Laptop
  "trade" -> Icons.Default.Storefront
  "hostel" -> Icons.Default.Apartment
  "sports" -> Icons.Default.SportsCricket
  else -> Icons.Default.Forum
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusChatRoomsScreen(
  uiState: CampusLoopUiState,
  onRefreshRooms: () -> Unit,
  onOpenRoom: (String) -> Unit,
  onBack: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  val collegeName = uiState.currentProfile?.collegeName?.ifBlank { "Your College" } ?: "Your College"

  LaunchedEffect(Unit) { onRefreshRooms() }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Campus Chat Rooms", color = MaterialTheme.colorScheme.primary) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("campus_rooms_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = onRefreshRooms) {
            Icon(Icons.Default.Refresh, contentDescription = "Refresh rooms")
          }
        },
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(campusColors.mintHighlight.copy(alpha = 0.22f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Default.Lock, contentDescription = null, tint = campusColors.mintHighlight)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = collegeName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "College-exclusive channels. Only verified students from $collegeName can read or send messages here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
              )
            }
          }
        }
      }

      if (uiState.isCampusChatLoading && uiState.campusRooms.isEmpty()) {
        item {
          Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
          }
        }
      } else if (uiState.campusRooms.isEmpty()) {
        item {
          EmptyStateCard(
            title = "Complete college details first",
            subtitle = "Verify your college profile so CampusLoop can unlock your campus discussion rooms.",
            ctaLabel = "Refresh Rooms",
            onCtaClick = onRefreshRooms,
          )
        }
      } else {
        items(uiState.campusRooms, key = { it.room.id }) { summary ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onOpenRoom(summary.room.id) }
              .testTag("campus_room_card_${summary.room.slug}"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .size(46.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(campusColors.mintContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = campusRoomIcon(summary.room.categoryKey),
                  contentDescription = summary.room.name,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(summary.room.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text(
                  text = summary.room.lastMessageText.ifBlank { summary.room.description },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (summary.onlineCount > 0) {
                  Text(
                    text = "${summary.onlineCount} active on campus",
                    style = MaterialTheme.typography.labelSmall,
                    color = campusColors.oliveAccent,
                  )
                }
              }
              Spacer(modifier = Modifier.width(8.dp))
              Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (summary.room.lastMessageAt.isNotBlank()) {
                  Text(
                    text = Formatters.relativeTime(summary.room.lastMessageAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (summary.unreadCount > 0) {
                  Badge(containerColor = campusColors.mintHighlight, contentColor = MaterialTheme.colorScheme.primary) {
                    Text(summary.unreadCount.toString())
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusChatRoomScreen(
  uiState: CampusLoopUiState,
  roomId: String,
  onSendMessage: (body: String, replyToId: String?, replyPreview: String?) -> Unit,
  onEditMessage: (messageId: String, newBody: String) -> Unit,
  onDeleteMessage: (messageId: String) -> Unit,
  onBlockUser: (userId: String) -> Unit,
  onReportMessage: (messageId: String, senderId: String?, reason: String, details: String) -> Unit,
  onOpenUserProfile: (String) -> Unit,
  onBack: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  val room = uiState.activeCampusRoom?.room
  val listState = rememberLazyListState()

  var messageDraft by remember { mutableStateOf("") }
  var showEmojiBar by remember { mutableStateOf(false) }
  var replyingTo by remember { mutableStateOf<CampusChatMessageItem?>(null) }
  var editingMessage by remember { mutableStateOf<CampusChatMessageItem?>(null) }
  var reportingMessage by remember { mutableStateOf<CampusChatMessageItem?>(null) }

  val visibleMessages = remember(uiState.activeCampusMessages, uiState.blockedUserIds) {
    uiState.activeCampusMessages.filterNot { it.message.senderId in uiState.blockedUserIds }
  }

  BackHandler { onBack() }

  LaunchedEffect(visibleMessages.size) {
    if (visibleMessages.isNotEmpty()) {
      listState.animateScrollToItem(visibleMessages.lastIndex)
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = room?.name ?: "Campus Room",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${room?.collegeName ?: uiState.currentProfile?.collegeName ?: ""} • Live Room",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("campus_room_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { padding ->
    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
      if (uiState.isCampusChatLoading && visibleMessages.isEmpty()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
      } else if (visibleMessages.isEmpty()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
          EmptyStateCard(
            title = "Start the conversation",
            subtitle = "Ask a question, share study notes, or post what you're looking to buy in ${room?.name ?: "this room"}.",
          )
        }
      } else {
        LazyColumn(
          state = listState,
          modifier = Modifier.weight(1f).fillMaxWidth(),
          contentPadding = PaddingValues(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(visibleMessages, key = { it.message.id }) { item ->
            val msg = item.message
            val isMine = msg.senderId == uiState.currentUserId
            var menuExpanded by remember { mutableStateOf(false) }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
              verticalAlignment = Alignment.Top,
            ) {
              if (!isMine) {
                StudentAvatar(
                  name = item.sender?.fullName ?: "Student",
                  avatarUrl = item.sender?.avatarUrl,
                  sizeDp = 34,
                  isOnline = item.sender?.isOnline == true,
                  modifier = Modifier.clickable { item.sender?.id?.let(onOpenUserProfile) },
                )
                Spacer(modifier = Modifier.width(8.dp))
              }

              Column(horizontalAlignment = if (isMine) Alignment.End else Alignment.Start) {
                if (!isMine) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(bottom = 3.dp),
                  ) {
                    Text(
                      text = item.sender?.fullName ?: "Campus Student",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    if (item.sender?.isVerified == true) {
                      VerifiedStudentBadge(compact = true)
                    }
                    Text(
                      text = item.sender?.academicYear ?: "",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                Surface(
                  shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isMine) 16.dp else 4.dp,
                    bottomEnd = if (isMine) 4.dp else 16.dp,
                  ),
                  color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                  border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.widthIn(max = 290.dp),
                ) {
                  Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (!msg.replyPreview.isNullOrBlank()) {
                      Surface(
                        color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f) else campusColors.sandContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                      ) {
                        Text(
                          text = msg.replyPreview,
                          style = MaterialTheme.typography.labelSmall,
                          color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                      }
                    }

                    Row(verticalAlignment = Alignment.Top) {
                      Text(
                        text = if (msg.isDeleted) "Message deleted" else msg.body,
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = if (msg.isDeleted) FontStyle.Italic else FontStyle.Normal,
                        color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                      )
                      if (!msg.isDeleted) {
                        Box {
                          IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(24.dp)) {
                            Icon(
                              Icons.Default.MoreVert,
                              contentDescription = "Message actions",
                              tint = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
                              modifier = Modifier.size(16.dp),
                            )
                          }
                          DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                              text = { Text("Reply") },
                              leadingIcon = { Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null) },
                              onClick = { menuExpanded = false; replyingTo = item },
                            )
                            if (isMine) {
                              DropdownMenuItem(
                                text = { Text("Edit") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = { menuExpanded = false; editingMessage = item },
                              )
                              DropdownMenuItem(
                                text = { Text("Delete") },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { menuExpanded = false; onDeleteMessage(msg.id) },
                              )
                            } else {
                              DropdownMenuItem(
                                text = { Text("Report Message") },
                                leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { menuExpanded = false; reportingMessage = item },
                              )
                              DropdownMenuItem(
                                text = { Text("Block User") },
                                leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { menuExpanded = false; onBlockUser(msg.senderId) },
                              )
                            }
                          }
                        }
                      }
                    }

                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                      text = buildString {
                        append(Formatters.relativeTime(msg.createdAt))
                        if (msg.isEdited && !msg.isDeleted) append(" • edited")
                      },
                      style = MaterialTheme.typography.labelSmall,
                      color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }

      replyingTo?.let { target ->
        ReplyPreviewBar(
          senderName = target.sender?.fullName ?: "Student",
          previewText = target.message.body,
          onClear = { replyingTo = null },
        )
      }

      AnimatedVisibility(visible = showEmojiBar) {
        EmojiQuickBar(onEmojiSelected = { emoji -> messageDraft += emoji })
      }

      Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = { showEmojiBar = !showEmojiBar }) {
            Icon(
              Icons.Default.EmojiEmotions,
              contentDescription = "Toggle emoji bar",
              tint = if (showEmojiBar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          OutlinedTextField(
            value = messageDraft,
            onValueChange = { messageDraft = it },
            placeholder = { Text("Message ${room?.name ?: "campus room"}...") },
            maxLines = 3,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.weight(1f).testTag("campus_chat_input"),
          )
          Spacer(modifier = Modifier.width(8.dp))
          IconButton(
            onClick = {
              if (messageDraft.isNotBlank()) {
                val preview = replyingTo?.let { "${it.sender?.fullName ?: "Student"}: ${it.message.body.take(70)}" }
                onSendMessage(messageDraft, replyingTo?.message?.id, preview)
                messageDraft = ""
                replyingTo = null
                showEmojiBar = false
              }
            },
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary)
              .testTag("campus_chat_send_btn"),
          ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send campus message", tint = MaterialTheme.colorScheme.onPrimary)
          }
        }
      }
    }
  }

  editingMessage?.let { target ->
    var editedText by remember(target.message.id) { mutableStateOf(target.message.body) }
    AlertDialog(
      onDismissRequest = { editingMessage = null },
      title = { Text("Edit Message") },
      text = {
        OutlinedTextField(value = editedText, onValueChange = { editedText = it }, minLines = 2, modifier = Modifier.fillMaxWidth())
      },
      confirmButton = {
        Button(onClick = {
          onEditMessage(target.message.id, editedText)
          editingMessage = null
        }) { Text("Save") }
      },
      dismissButton = {
        OutlinedButton(onClick = { editingMessage = null }) { Text("Cancel") }
      },
    )
  }

  reportingMessage?.let { target ->
    ReportContentDialog(
      title = "Report Campus Message",
      defaultReason = "Inappropriate or spam message",
      onDismiss = { reportingMessage = null },
      onSubmit = { reason, details ->
        onReportMessage(target.message.id, target.message.senderId, reason, details)
        reportingMessage = null
      },
    )
  }
}
