package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ChatMessageDto
import com.example.data.model.ConversationThread
import com.example.data.model.Formatters
import com.example.data.model.MessageHubTab
import com.example.data.model.NotificationDto
import com.example.ui.components.EmojiQuickBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ReplyPreviewBar
import com.example.ui.components.StudentAvatar
import com.example.ui.components.VerifiedStudentBadge
import com.example.ui.theme.LocalCampusColors
import com.example.ui.viewmodel.CampusLoopUiState

private sealed interface UnifiedHubRow {
  val sortKey: String
  data class PrivateThread(val thread: ConversationThread, override val sortKey: String) : UnifiedHubRow
  data class CampusRoom(val id: String, val name: String, val subtitle: String, val unread: Int, override val sortKey: String) : UnifiedHubRow
  data class GroupItem(val id: String, val name: String, val avatar: String?, val subtitle: String, val unread: Int, override val sortKey: String) : UnifiedHubRow
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
  uiState: CampusLoopUiState,
  onOpenConversation: (String) -> Unit,
  onOpenCampusRoom: (String) -> Unit,
  onOpenCampusDirectory: () -> Unit,
  onOpenGroup: (String) -> Unit,
  onOpenGroupsDirectory: () -> Unit,
  onExploreClick: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  var selectedTab by remember { mutableStateOf(MessageHubTab.ALL) }
  var searchQuery by remember { mutableStateOf("") }

  val q = searchQuery.trim()
  val productEnquiries = remember(uiState.conversations, q) {
    uiState.conversations
      .filter { it.conversation.conversationType != "auction" }
      .filter {
        q.isBlank() ||
          (it.peerProfile?.fullName?.contains(q, true) == true) ||
          it.conversation.listingTitle.contains(q, true) ||
          it.conversation.lastMessageText.contains(q, true)
      }
  }
  val auctionThreads = remember(uiState.conversations, q) {
    uiState.conversations
      .filter { it.conversation.conversationType == "auction" }
      .filter {
        q.isBlank() ||
          (it.peerProfile?.fullName?.contains(q, true) == true) ||
          it.conversation.listingTitle.contains(q, true) ||
          it.conversation.lastMessageText.contains(q, true)
      }
  }
  val campusRooms = remember(uiState.campusRooms, q) {
    uiState.campusRooms.filter {
      q.isBlank() || it.room.name.contains(q, true) || it.room.lastMessageText.contains(q, true)
    }
  }
  val joinedGroups = remember(uiState.groups, q) {
    uiState.groups.filter { it.isJoined }.filter {
      q.isBlank() || it.group.name.contains(q, true) || it.group.lastMessageText.contains(q, true)
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    TopAppBar(
      title = { Text("Messaging Centre", color = MaterialTheme.colorScheme.primary) },
      actions = {
        TextButton(onClick = onOpenCampusDirectory) { Text("Campus") }
        TextButton(onClick = onOpenGroupsDirectory) { Text("Groups") }
      },
    )

    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = { Text("Search messages, enquiries, rooms, groups...") },
      leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
      trailingIcon = {
        if (searchQuery.isNotBlank()) {
          IconButton(onClick = { searchQuery = "" }) {
            Icon(Icons.Default.Close, contentDescription = "Clear search")
          }
        }
      },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 4.dp)
        .testTag("messages_search_input"),
    )

    ScrollableTabRow(
      selectedTabIndex = selectedTab.ordinal,
      edgePadding = 12.dp,
    ) {
      MessageHubTab.entries.forEach { tab ->
        val badgeCount = when (tab) {
          MessageHubTab.ALL -> uiState.unreadMessagesCount
          MessageHubTab.ENQUIRIES -> uiState.conversations.filter { it.conversation.conversationType != "auction" }.sumOf { it.unreadCount }
          MessageHubTab.CAMPUS_CHAT -> uiState.unreadCampusChatCount
          MessageHubTab.GROUPS -> uiState.unreadGroupsCount
          MessageHubTab.AUCTIONS -> uiState.conversations.filter { it.conversation.conversationType == "auction" }.sumOf { it.unreadCount }
        }
        Tab(
          selected = selectedTab == tab,
          onClick = { selectedTab = tab },
          text = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(tab.label)
              if (badgeCount > 0) {
                Badge(containerColor = campusColors.mintHighlight, contentColor = MaterialTheme.colorScheme.primary) {
                  Text(badgeCount.toString())
                }
              }
            }
          },
        )
      }
    }

    when (selectedTab) {
      MessageHubTab.ALL -> {
        val combined = buildList {
          uiState.conversations
            .filter {
              q.isBlank() ||
                (it.peerProfile?.fullName?.contains(q, true) == true) ||
                it.conversation.listingTitle.contains(q, true)
            }
            .forEach { add(UnifiedHubRow.PrivateThread(it, it.conversation.lastMessageAt)) }
          campusRooms.forEach {
            add(UnifiedHubRow.CampusRoom(it.room.id, it.room.name, it.room.lastMessageText.ifBlank { it.room.description }, it.unreadCount, it.room.lastMessageAt))
          }
          joinedGroups.forEach {
            add(UnifiedHubRow.GroupItem(it.group.id, it.group.name, it.group.avatarUrl, it.group.lastMessageText.ifBlank { "${it.group.memberCount} members" }, it.unreadCount, it.group.lastMessageAt))
          }
        }.sortedByDescending { it.sortKey }

        if (combined.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
              title = "Your Messaging Centre is ready",
              subtitle = "Browse listings to contact sellers, or join Campus Chat rooms and Student Groups.",
              ctaLabel = "Open Campus Chat",
              onCtaClick = onOpenCampusDirectory,
            )
          }
        } else {
          LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(combined, key = { row ->
              when (row) {
                is UnifiedHubRow.PrivateThread -> "priv_${row.thread.conversation.id}"
                is UnifiedHubRow.CampusRoom -> "room_${row.id}"
                is UnifiedHubRow.GroupItem -> "grp_${row.id}"
              }
            }) { row ->
              when (row) {
                is UnifiedHubRow.PrivateThread -> ConversationRowCard(row.thread, onClick = { onOpenConversation(row.thread.conversation.id) })
                is UnifiedHubRow.CampusRoom -> HubChannelCard(
                  title = row.name,
                  tag = "Campus Room",
                  subtitle = row.subtitle,
                  time = row.sortKey,
                  unread = row.unread,
                  isGroup = false,
                  avatarUrl = null,
                  onClick = { onOpenCampusRoom(row.id) },
                )
                is UnifiedHubRow.GroupItem -> HubChannelCard(
                  title = row.name,
                  tag = "Student Group",
                  subtitle = row.subtitle,
                  time = row.sortKey,
                  unread = row.unread,
                  isGroup = true,
                  avatarUrl = row.avatar,
                  onClick = { onOpenGroup(row.id) },
                )
              }
            }
          }
        }
      }

      MessageHubTab.ENQUIRIES -> {
        if (productEnquiries.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
              title = "No product enquiries yet",
              subtitle = "Tap Contact Seller or Make Offer on any item to chat directly with campus sellers.",
              ctaLabel = "Browse Listings",
              onCtaClick = onExploreClick,
            )
          }
        } else {
          LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(productEnquiries, key = { it.conversation.id }) { thread ->
              ConversationRowCard(thread, onClick = { onOpenConversation(thread.conversation.id) })
            }
          }
        }
      }

      MessageHubTab.CAMPUS_CHAT -> {
        if (campusRooms.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
              title = "Campus Chat Rooms",
              subtitle = "Connect with students from your college across 6 topic channels.",
              ctaLabel = "Load Campus Rooms",
              onCtaClick = onOpenCampusDirectory,
            )
          }
        } else {
          LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(campusRooms, key = { it.room.id }) { room ->
              HubChannelCard(
                title = room.room.name,
                tag = room.room.collegeName,
                subtitle = room.room.lastMessageText.ifBlank { room.room.description },
                time = room.room.lastMessageAt,
                unread = room.unreadCount,
                isGroup = false,
                avatarUrl = null,
                onClick = { onOpenCampusRoom(room.room.id) },
              )
            }
          }
        }
      }

      MessageHubTab.GROUPS -> {
        if (joinedGroups.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
              title = "No joined groups yet",
              subtitle = "Join CSE Students, Books Exchange, Hostel Essentials, or create your own group.",
              ctaLabel = "Explore Groups",
              onCtaClick = onOpenGroupsDirectory,
            )
          }
        } else {
          LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(joinedGroups, key = { it.group.id }) { summary ->
              HubChannelCard(
                title = summary.group.name,
                tag = summary.group.category,
                subtitle = summary.group.lastMessageText.ifBlank { "${summary.group.memberCount} members" },
                time = summary.group.lastMessageAt,
                unread = summary.unreadCount,
                isGroup = true,
                avatarUrl = summary.group.avatarUrl,
                onClick = { onOpenGroup(summary.group.id) },
              )
            }
          }
        }
      }

      MessageHubTab.AUCTIONS -> {
        if (auctionThreads.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
              title = "No auction conversations yet",
              subtitle = "When you win an auction or close an auction as a seller, your private handoff chat appears here.",
            )
          }
        } else {
          LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(auctionThreads, key = { it.conversation.id }) { thread ->
              ConversationRowCard(thread, onClick = { onOpenConversation(thread.conversation.id) })
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ConversationRowCard(
  thread: ConversationThread,
  onClick: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  val isAuction = thread.conversation.conversationType == "auction"
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("conversation_card_${thread.conversation.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
      StudentAvatar(
        name = thread.peerProfile?.fullName ?: "Student",
        avatarUrl = thread.peerProfile?.avatarUrl,
        sizeDp = 46,
        isOnline = thread.peerProfile?.isOnline == true,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = thread.peerProfile?.fullName ?: "Campus Student",
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (thread.peerProfile?.isVerified == true) VerifiedStudentBadge(compact = true)
          Surface(shape = RoundedCornerShape(999.dp), color = if (isAuction) campusColors.sandContainer else campusColors.mintContainer) {
            Text(
              text = if (isAuction) "AUCTION" else "PRODUCT",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = "${thread.conversation.listingTitle} • ${Formatters.formatInr(thread.conversation.listingPrice)}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = thread.conversation.lastMessageText.ifBlank { "Tap to start chatting" },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = Formatters.relativeTime(thread.conversation.lastMessageAt),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (thread.unreadCount > 0) {
          Badge(containerColor = campusColors.mintHighlight, contentColor = MaterialTheme.colorScheme.primary) {
            Text(thread.unreadCount.toString())
          }
        }
      }
    }
  }
}

@Composable
private fun HubChannelCard(
  title: String,
  tag: String,
  subtitle: String,
  time: String,
  unread: Int,
  isGroup: Boolean,
  avatarUrl: String?,
  onClick: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  Card(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
      if (isGroup) {
        StudentAvatar(name = title, avatarUrl = avatarUrl, sizeDp = 46)
      } else {
        Box(
          modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(campusColors.mintContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Default.Forum, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(tag, style = MaterialTheme.typography.labelSmall, color = campusColors.oliveAccent)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      Spacer(modifier = Modifier.width(8.dp))
      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (time.isNotBlank()) {
          Text(Formatters.relativeTime(time), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (unread > 0) {
          Badge(containerColor = campusColors.mintHighlight, contentColor = MaterialTheme.colorScheme.primary) {
            Text(unread.toString())
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
  uiState: CampusLoopUiState,
  onSendMessage: (body: String, imageUri: Uri?, offerAmount: Double?, replyToId: String?, replyPreview: String?) -> Unit,
  onEditMessage: (messageId: String, newBody: String) -> Unit,
  onDeleteMessage: (messageId: String) -> Unit,
  onToggleBlock: (peerId: String?, block: Boolean) -> Unit,
  onReportUser: (targetUserId: String, reason: String, details: String) -> Unit,
  onOpenListing: (String) -> Unit,
  onOpenAuction: (String) -> Unit,
  onOpenPeerProfile: (String) -> Unit,
  onBack: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  val thread = uiState.activeConversation
  val listState = rememberLazyListState()
  var messageDraft by remember { mutableStateOf("") }
  var menuExpanded by remember { mutableStateOf(false) }
  var showReportDialog by remember { mutableStateOf(false) }
  var showOfferDialog by remember { mutableStateOf(false) }
  var showEmojiBar by remember { mutableStateOf(false) }
  var replyingTo by remember { mutableStateOf<ChatMessageDto?>(null) }
  var editingMessage by remember { mutableStateOf<ChatMessageDto?>(null) }

  val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      onSendMessage(messageDraft, uri, null, replyingTo?.id, replyingTo?.body?.take(60))
      messageDraft = ""
      replyingTo = null
    }
  }

  BackHandler { onBack() }

  LaunchedEffect(uiState.activeMessages.size) {
    if (uiState.activeMessages.isNotEmpty()) {
      listState.animateScrollToItem(uiState.activeMessages.lastIndex)
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.clickable { thread?.peerProfile?.id?.let(onOpenPeerProfile) },
          ) {
            StudentAvatar(
              name = thread?.peerProfile?.fullName ?: "Student",
              avatarUrl = thread?.peerProfile?.avatarUrl,
              sizeDp = 34,
              isOnline = thread?.peerProfile?.isOnline == true,
            )
            Column {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = thread?.peerProfile?.fullName ?: "Chat",
                  style = MaterialTheme.typography.titleMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (thread?.peerProfile?.isVerified == true) VerifiedStudentBadge(compact = true)
              }
              Text(
                text = thread?.peerProfile?.let { "${it.collegeName} • ${if (it.isOnline) "Online" else it.academicYear}" } ?: "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (thread?.conversation?.conversationType != "auction" && thread?.conversation?.isBlocked != true) {
            IconButton(onClick = { showOfferDialog = true }, modifier = Modifier.testTag("chat_make_offer_btn")) {
              Icon(Icons.Default.LocalOffer, contentDescription = "Send price offer", tint = MaterialTheme.colorScheme.primary)
            }
          }
          Box {
            IconButton(onClick = { menuExpanded = true }) {
              Icon(Icons.Default.MoreVert, contentDescription = "Chat options")
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
              val isBlocked = thread?.conversation?.isBlocked == true
              DropdownMenuItem(
                text = { Text(if (isBlocked) "Unblock User" else "Block User") },
                leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onToggleBlock(thread?.peerProfile?.id, !isBlocked)
                },
              )
              DropdownMenuItem(
                text = { Text("Report User") },
                leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                onClick = {
                  menuExpanded = false
                  showReportDialog = true
                },
              )
            }
          }
        },
      )
    },
  ) { padding ->
    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
      if (thread != null) {
        Surface(
          color = campusColors.sandContainer,
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              val conv = thread.conversation
              if (conv.auctionId != null) onOpenAuction(conv.auctionId)
              else conv.listingId?.let(onOpenListing)
            },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (!thread.conversation.listingImageUrl.isNullOrBlank()) {
              AsyncImage(
                model = thread.conversation.listingImageUrl,
                contentDescription = thread.conversation.listingTitle,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop,
              )
              Spacer(modifier = Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(thread.conversation.listingTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(Formatters.formatInr(thread.conversation.listingPrice), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                thread.conversation.negotiatedOffer?.let { offer ->
                  Surface(shape = RoundedCornerShape(6.dp), color = campusColors.mintContainer) {
                    Text("Latest Offer: ${Formatters.formatInr(offer)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                  }
                }
              }
            }
            Text(
              if (thread.conversation.auctionId != null) "View Auction" else "View Item",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(uiState.activeMessages, key = { it.id }) { msg ->
          val isMine = msg.senderId == uiState.currentUserId
          var msgMenu by remember { mutableStateOf(false) }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
          ) {
            Surface(
              shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp,
              ),
              color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
              border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.widthIn(max = 296.dp),
            ) {
              Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!msg.replyPreview.isNullOrBlank()) {
                  Surface(
                    color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f) else campusColors.sandContainer,
                    shape = RoundedCornerShape(8.dp),
                  ) {
                    Text(
                      text = msg.replyPreview,
                      style = MaterialTheme.typography.labelSmall,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }

                if (msg.offerAmount != null && !msg.isDeleted) {
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = campusColors.mintContainer,
                  ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Default.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("Offer: ${Formatters.formatInr(msg.offerAmount)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                  }
                }

                if (!msg.imageUrl.isNullOrBlank() && !msg.isDeleted) {
                  AsyncImage(
                    model = msg.imageUrl,
                    contentDescription = "Shared photo",
                    modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                  )
                }

                if (msg.body.isNotBlank() || msg.isDeleted) {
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
                        IconButton(onClick = { msgMenu = true }, modifier = Modifier.size(22.dp)) {
                          Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "Message actions",
                            tint = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                          )
                        }
                        DropdownMenu(expanded = msgMenu, onDismissRequest = { msgMenu = false }) {
                          DropdownMenuItem(
                            text = { Text("Reply") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null) },
                            onClick = { msgMenu = false; replyingTo = msg },
                          )
                          if (isMine) {
                            DropdownMenuItem(
                              text = { Text("Edit") },
                              leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                              onClick = { msgMenu = false; editingMessage = msg },
                            )
                            DropdownMenuItem(
                              text = { Text("Delete") },
                              leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                              onClick = { msgMenu = false; onDeleteMessage(msg.id) },
                            )
                          }
                        }
                      }
                    }
                  }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(
                    text = buildString {
                      append(Formatters.relativeTime(msg.createdAt))
                      if (msg.editedAt != null && !msg.isDeleted) append(" • edited")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (isMine) {
                    Icon(
                      imageVector = Icons.Default.DoneAll,
                      contentDescription = if (msg.isRead) "Read" else "Sent",
                      tint = if (msg.isRead) campusColors.mintHighlight else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f),
                      modifier = Modifier.size(14.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (thread?.conversation?.isBlocked == true) {
        Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "This conversation is blocked. Unblock from the menu to resume messaging.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(14.dp),
          )
        }
      } else {
        replyingTo?.let { target ->
          ReplyPreviewBar(
            senderName = if (target.senderId == uiState.currentUserId) "You" else (thread?.peerProfile?.fullName ?: "Student"),
            previewText = target.body.ifBlank { "Photo / Offer" },
            onClear = { replyingTo = null },
          )
        }

        AnimatedVisibility(visible = showEmojiBar) {
          EmojiQuickBar(onEmojiSelected = { emoji -> messageDraft += emoji })
        }

        Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(onClick = { showEmojiBar = !showEmojiBar }) {
              Icon(Icons.Default.EmojiEmotions, contentDescription = "Toggle emoji bar")
            }
            IconButton(onClick = {
              imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
              Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Send photo")
            }
            OutlinedTextField(
              value = messageDraft,
              onValueChange = { messageDraft = it },
              placeholder = { Text("Ask about condition or meetup spot...") },
              maxLines = 3,
              shape = RoundedCornerShape(24.dp),
              modifier = Modifier.weight(1f).testTag("chat_message_input"),
            )
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
              onClick = {
                if (messageDraft.isNotBlank()) {
                  onSendMessage(messageDraft, null, null, replyingTo?.id, replyingTo?.body?.take(60))
                  messageDraft = ""
                  replyingTo = null
                  showEmojiBar = false
                }
              },
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .testTag("chat_send_btn"),
            ) {
              Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = MaterialTheme.colorScheme.onPrimary)
            }
          }
        }
      }
    }
  }

  if (showOfferDialog && thread != null) {
    var offerText by remember { mutableStateOf((thread.conversation.listingPrice * 0.9).toInt().toString()) }
    AlertDialog(
      onDismissRequest = { showOfferDialog = false },
      title = { Text("Send Price Offer (₹)") },
      text = {
        OutlinedTextField(
          value = offerText,
          onValueChange = { offerText = it.filter(Char::isDigit) },
          prefix = { Text("₹ ") },
          label = { Text("Your offer amount") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
        )
      },
      confirmButton = {
        Button(onClick = {
          val amt = offerText.toDoubleOrNull()
          if (amt != null && amt > 0) {
            showOfferDialog = false
            onSendMessage("Hi! I'd like to offer ${Formatters.formatInr(amt)} for ${thread.conversation.listingTitle}.", null, amt, null, null)
          }
        }) { Text("Send Offer") }
      },
      dismissButton = { OutlinedButton(onClick = { showOfferDialog = false }) { Text("Cancel") } },
    )
  }

  editingMessage?.let { target ->
    var editedText by remember(target.id) { mutableStateOf(target.body) }
    AlertDialog(
      onDismissRequest = { editingMessage = null },
      title = { Text("Edit Message") },
      text = { OutlinedTextField(value = editedText, onValueChange = { editedText = it }, minLines = 2) },
      confirmButton = {
        Button(onClick = {
          onEditMessage(target.id, editedText)
          editingMessage = null
        }) { Text("Save") }
      },
      dismissButton = { OutlinedButton(onClick = { editingMessage = null }) { Text("Cancel") } },
    )
  }

  if (showReportDialog && thread?.peerProfile != null) {
    var reason by remember { mutableStateOf("Spam or unsafe behavior") }
    var details by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showReportDialog = false },
      title = { Text("Report ${thread.peerProfile.fullName}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") })
          OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Details") }, minLines = 2)
        }
      },
      confirmButton = {
        Button(onClick = {
          onReportUser(thread.peerProfile.id, reason, details)
          showReportDialog = false
        }) { Text("Submit") }
      },
      dismissButton = {
        OutlinedButton(onClick = { showReportDialog = false }) { Text("Cancel") }
      },
    )
  }
}

private fun notificationIconFor(type: String) = when (type) {
  "auction_new_bid", "auction_outbid", "auction_ending", "auction_won", "auction_lost" -> Icons.Default.Gavel
  "group_invite", "group_message" -> Icons.Default.Groups
  "group_announcement" -> Icons.Default.Campaign
  "campus_reply" -> Icons.Default.Forum
  "review" -> Icons.Default.Star
  "sold", "listing_status" -> Icons.Default.CheckCircle
  else -> Icons.Default.Notifications
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
  uiState: CampusLoopUiState,
  onMarkRead: (String) -> Unit,
  onMarkAllRead: () -> Unit,
  onNotificationClick: (NotificationDto) -> Unit,
  onBack: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Notifications", color = MaterialTheme.colorScheme.primary) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (uiState.unreadNotificationsCount > 0) {
            TextButton(onClick = onMarkAllRead, modifier = Modifier.testTag("mark_all_notifications_read_btn")) {
              Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Mark all read")
            }
          }
        },
      )
    },
  ) { padding ->
    if (uiState.notifications.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp), contentAlignment = Alignment.Center) {
        EmptyStateCard(
          title = "All caught up",
          subtitle = "You'll receive alerts here for messages, group invites, live auction bids, outbid alerts, and reviews.",
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(uiState.notifications, key = { it.id }) { notif ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                if (!notif.isRead) onMarkRead(notif.id)
                onNotificationClick(notif)
              },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (notif.isRead) MaterialTheme.colorScheme.surface else campusColors.mintContainer,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(notificationIconFor(notif.type), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(notif.body, style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(Formatters.relativeTime(notif.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              if (!notif.isRead) {
                Box(
                  modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                )
              }
            }
          }
        }
      }
    }
  }
}
