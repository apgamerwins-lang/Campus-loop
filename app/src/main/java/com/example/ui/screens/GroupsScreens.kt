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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CampusGroupSummary
import com.example.data.model.CampusPresets
import com.example.data.model.Formatters
import com.example.data.model.GroupMessageItem
import com.example.data.model.MarketplaceListing
import com.example.ui.components.EmojiQuickBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductSharePreviewCard
import com.example.ui.components.ReplyPreviewBar
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.StudentAvatar
import com.example.ui.components.VerifiedStudentBadge
import com.example.ui.theme.LocalCampusColors
import com.example.ui.viewmodel.CampusLoopUiState
import com.example.ui.viewmodel.FeedUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GroupsDirectoryScreen(
  uiState: CampusLoopUiState,
  onRefreshGroups: () -> Unit,
  onCreateGroup: (name: String, description: String, category: String, isPrivate: Boolean, avatarUri: Uri?, onCreated: (String) -> Unit) -> Unit,
  onJoinOrRequest: (CampusGroupSummary) -> Unit,
  onRespondInvite: (groupId: String, accept: Boolean) -> Unit,
  onOpenGroup: (String) -> Unit,
  onBack: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  var query by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf<String?>(null) }
  var showCreateDialog by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) { onRefreshGroups() }

  val filteredGroups = remember(uiState.groups, query, selectedCategory) {
    uiState.groups.filter { summary ->
      val g = summary.group
      val matchesQuery = query.isBlank() ||
        g.name.contains(query, ignoreCase = true) ||
        g.description.contains(query, ignoreCase = true) ||
        g.category.contains(query, ignoreCase = true)
      val matchesCat = selectedCategory == null || g.category == selectedCategory
      matchesQuery && matchesCat
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Student Groups", color = MaterialTheme.colorScheme.primary) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("groups_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          Button(
            onClick = { showCreateDialog = true },
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.padding(end = 10.dp).testTag("create_group_open_btn"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Create")
          }
        },
      )
    },
  ) { padding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Search CSE, First Year, Books Exchange, Gaming...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("groups_search_input"),
      )

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = selectedCategory == null,
            onClick = { selectedCategory = null },
            label = { Text("All") },
          )
        }
        items(CampusPresets.groupCategories) { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
            label = { Text(cat) },
          )
        }
      }

      if (uiState.isGroupLoading && uiState.groups.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
      } else if (filteredGroups.isEmpty()) {
        EmptyStateCard(
          title = "No campus groups yet",
          subtitle = "Start a group for CSE Students, Books Exchange, Hostel Essentials, or Sports Community.",
          ctaLabel = "Create First Group",
          onCtaClick = { showCreateDialog = true },
        )
      } else {
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(bottom = 24.dp),
        ) {
          items(filteredGroups, key = { it.group.id }) { summary ->
            val g = summary.group
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenGroup(g.id) }
                .testTag("group_card_${g.id}"),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  StudentAvatar(name = g.name, avatarUrl = g.avatarUrl, sizeDp = 48)
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      Text(g.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      Icon(
                        imageVector = if (g.isPrivate) Icons.Default.Lock else Icons.Default.Public,
                        contentDescription = if (g.isPrivate) "Private group" else "Public group",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                      )
                    }
                    Text("${g.category} • ${g.memberCount} members", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (g.description.isNotBlank()) {
                      Text(g.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                  }
                  if (summary.unreadCount > 0) {
                    Badge(containerColor = campusColors.mintHighlight, contentColor = MaterialTheme.colorScheme.primary) {
                      Text(summary.unreadCount.toString())
                    }
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = g.lastMessageText.ifBlank { "No posts yet" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  when {
                    summary.isJoined -> {
                      OutlinedButton(onClick = { onOpenGroup(g.id) }, shape = RoundedCornerShape(10.dp)) {
                        Text("Open")
                      }
                    }
                    summary.isInvited -> {
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onRespondInvite(g.id, false) }) { Text("Decline") }
                        Button(onClick = { onRespondInvite(g.id, true) }) { Text("Accept") }
                      }
                    }
                    summary.isPending -> {
                      Surface(shape = RoundedCornerShape(10.dp), color = campusColors.sandContainer) {
                        Text("Requested", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                      }
                    }
                    else -> {
                      Button(
                        onClick = { onJoinOrRequest(summary) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                      ) {
                        Text(if (g.isPrivate) "Request Join" else "Join Group")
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
  }

  if (showCreateDialog) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(CampusPresets.groupCategories.first()) }
    var isPrivate by remember { mutableStateOf(false) }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) avatarUri = uri
    }

    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      title = { Text("Create Student Group") },
      text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (avatarUri != null) {
              AsyncImage(model = avatarUri, contentDescription = "Group picture", modifier = Modifier.size(50.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            } else {
              StudentAvatar(name = name.ifBlank { "Group" }, avatarUrl = null, sizeDp = 50)
            }
            Spacer(modifier = Modifier.width(10.dp))
            OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
              Text("Upload Group Photo")
            }
          }
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Group Name *") }, placeholder = { Text("e.g., CSE Students") }, singleLine = true)
          OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2)
          Text("Category", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CampusPresets.groupCategories.forEach { cat ->
              FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Private Group", style = MaterialTheme.typography.titleSmall)
              Text(if (isPrivate) "Requires admin approval or invite" else "Any college student can join", style = MaterialTheme.typography.labelSmall)
            }
            Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (name.trim().length >= 3) {
              showCreateDialog = false
              onCreateGroup(name, desc, category, isPrivate, avatarUri) { newId ->
                onOpenGroup(newId)
              }
            }
          },
          enabled = name.trim().length >= 3 && !uiState.isActionBusy,
        ) { Text("Create Group") }
      },
      dismissButton = {
        OutlinedButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
  uiState: CampusLoopUiState,
  groupId: String,
  onJoinOrRequest: (CampusGroupSummary) -> Unit,
  onLeaveGroup: () -> Unit,
  onSendMessage: (messageType: String, body: String, sharedListing: MarketplaceListing?, imageUri: Uri?, replyToId: String?, replyPreview: String?) -> Unit,
  onEditMessage: (messageId: String, newBody: String) -> Unit,
  onDeleteMessage: (messageId: String) -> Unit,
  onManageMember: (targetUserId: String, newStatus: String?, newRole: String?) -> Unit,
  onSearchInviteStudents: (String) -> Unit,
  onInviteStudent: (String) -> Unit,
  onOpenListing: (String) -> Unit,
  onReportGroupOrMessage: (targetType: String, refId: String, targetUserId: String?, reason: String, details: String) -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val campusColors = LocalCampusColors.current
  val summary = uiState.activeGroup
  val group = summary?.group
  val listState = rememberLazyListState()

  var messageDraft by remember { mutableStateOf("") }
  var showEmojiBar by remember { mutableStateOf(false) }
  var showAnnouncementsOnly by remember { mutableStateOf(false) }
  var postAsAnnouncement by remember { mutableStateOf(false) }
  var replyingTo by remember { mutableStateOf<GroupMessageItem?>(null) }
  var editingMessage by remember { mutableStateOf<GroupMessageItem?>(null) }
  var reportingMessage by remember { mutableStateOf<GroupMessageItem?>(null) }
  var showReportGroupDialog by remember { mutableStateOf(false) }
  var showMembersSheet by remember { mutableStateOf(false) }
  var showShareListingSheet by remember { mutableStateOf(false) }
  var menuExpanded by remember { mutableStateOf(false) }

  val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      onSendMessage("image", messageDraft, null, uri, replyingTo?.message?.id, replyingTo?.message?.body?.take(60))
      messageDraft = ""
      replyingTo = null
    }
  }

  val visibleMessages = remember(uiState.activeGroupMessages, showAnnouncementsOnly, uiState.blockedUserIds) {
    uiState.activeGroupMessages
      .filterNot { it.message.senderId in uiState.blockedUserIds }
      .filter { !showAnnouncementsOnly || it.message.messageType == "announcement" }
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
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudentAvatar(name = group?.name ?: "Group", avatarUrl = group?.avatarUrl, sizeDp = 34)
            Column {
              Text(group?.name ?: "Student Group", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text("${group?.memberCount ?: 0} members • ${if (group?.isPrivate == true) "Private" else "Public"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("group_detail_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = { showMembersSheet = true }, modifier = Modifier.testTag("group_members_btn")) {
            Icon(Icons.Default.Group, contentDescription = "Group members & roles", tint = MaterialTheme.colorScheme.primary)
          }
          Box {
            IconButton(onClick = { menuExpanded = true }) {
              Icon(Icons.Default.MoreVert, contentDescription = "Group options")
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
              DropdownMenuItem(
                text = { Text("Report Group") },
                leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                onClick = { menuExpanded = false; showReportGroupDialog = true },
              )
              if (summary?.isJoined == true) {
                DropdownMenuItem(
                  text = { Text("Leave Group") },
                  leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                  onClick = { menuExpanded = false; onLeaveGroup() },
                )
              }
            }
          }
        },
      )
    },
  ) { padding ->
    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
      if (summary == null && uiState.isGroupLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return@Column
      }

      if (summary == null) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
          EmptyStateCard(title = "Group not found", subtitle = "This student group may have been removed.", ctaLabel = "Back", onCtaClick = onBack)
        }
        return@Column
      }

      if (!summary.isJoined) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
          EmptyStateCard(
            title = summary.group.name,
            subtitle = "${summary.group.description}\n\n${if (summary.group.isPrivate) "This is a private student group. Request membership or accept an invite to read & post." else "Join this group to connect, post announcements, and share product listings."}",
            ctaLabel = when {
              summary.isPending -> null
              summary.group.isPrivate -> "Request to Join"
              else -> "Join Group"
            },
            onCtaClick = { onJoinOrRequest(summary) },
          )
        }
        return@Column
      }

      // Filter strip: All / Announcements
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilterChip(
          selected = !showAnnouncementsOnly,
          onClick = { showAnnouncementsOnly = false },
          label = { Text("All Posts") },
        )
        FilterChip(
          selected = showAnnouncementsOnly,
          onClick = { showAnnouncementsOnly = true },
          leadingIcon = { Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(16.dp)) },
          label = { Text("Announcements") },
        )
        Spacer(modifier = Modifier.weight(1f))
        TextButton(onClick = { showShareListingSheet = true }) {
          Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Share Listing")
        }
      }

      if (visibleMessages.isEmpty()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
          EmptyStateCard(
            title = if (showAnnouncementsOnly) "No announcements yet" else "Welcome to ${summary.group.name}",
            subtitle = "Say hello or share a useful product listing with fellow students.",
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
            val isAnnouncement = msg.messageType == "announcement"
            var msgMenu by remember { mutableStateOf(false) }

            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = if (isMine && !isAnnouncement) Alignment.End else Alignment.Start,
            ) {
              if (!isMine || isAnnouncement) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.padding(bottom = 3.dp),
                ) {
                  StudentAvatar(
                    name = item.sender?.fullName ?: "Member",
                    avatarUrl = item.sender?.avatarUrl,
                    sizeDp = 24,
                    isOnline = item.sender?.isOnline == true,
                  )
                  Text(item.sender?.fullName ?: "Group Member", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                  if (item.sender?.isVerified == true) VerifiedStudentBadge(compact = true)
                  if (isAnnouncement) {
                    Surface(shape = RoundedCornerShape(999.dp), color = campusColors.sandContainer) {
                      Text("ANNOUNCEMENT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                  }
                }
              }

              Surface(
                shape = RoundedCornerShape(16.dp),
                color = when {
                  isAnnouncement -> campusColors.sandContainer
                  isMine -> MaterialTheme.colorScheme.primary
                  else -> MaterialTheme.colorScheme.surface
                },
                border = if (isMine && !isAnnouncement) null else BorderStroke(1.dp, if (isAnnouncement) campusColors.sandAccent else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.widthIn(max = 310.dp),
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  if (!msg.replyPreview.isNullOrBlank()) {
                    Surface(
                      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.25f),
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

                  if (!msg.imageUrl.isNullOrBlank() && !msg.isDeleted) {
                    AsyncImage(
                      model = msg.imageUrl,
                      contentDescription = "Shared group photo",
                      modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)),
                      contentScale = ContentScale.Crop,
                    )
                  }

                  if (msg.sharedListingId != null && !msg.sharedListingTitle.isNullOrBlank() && !msg.isDeleted) {
                    ProductSharePreviewCard(
                      title = msg.sharedListingTitle,
                      price = msg.sharedListingPrice ?: 0.0,
                      imageUrl = msg.sharedListingImageUrl,
                      onViewListingClick = { onOpenListing(msg.sharedListingId) },
                    )
                  }

                  if (msg.body.isNotBlank() || msg.isDeleted) {
                    Row(verticalAlignment = Alignment.Top) {
                      Text(
                        text = if (msg.isDeleted) "Message deleted" else msg.body,
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = if (msg.isDeleted) FontStyle.Italic else FontStyle.Normal,
                        color = if (isMine && !isAnnouncement) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                      )
                      if (!msg.isDeleted) {
                        Box {
                          IconButton(onClick = { msgMenu = true }, modifier = Modifier.size(24.dp)) {
                            Icon(
                              Icons.Default.MoreVert,
                              contentDescription = "Message options",
                              tint = if (isMine && !isAnnouncement) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                              modifier = Modifier.size(16.dp),
                            )
                          }
                          DropdownMenu(expanded = msgMenu, onDismissRequest = { msgMenu = false }) {
                            DropdownMenuItem(
                              text = { Text("Reply") },
                              leadingIcon = { Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null) },
                              onClick = { msgMenu = false; replyingTo = item },
                            )
                            if (isMine) {
                              DropdownMenuItem(
                                text = { Text("Edit") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = { msgMenu = false; editingMessage = item },
                              )
                              DropdownMenuItem(
                                text = { Text("Delete") },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { msgMenu = false; onDeleteMessage(msg.id) },
                              )
                            } else {
                              DropdownMenuItem(
                                text = { Text("Report Message") },
                                leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { msgMenu = false; reportingMessage = item },
                              )
                            }
                          }
                        }
                      }
                    }
                  }

                  Text(
                    text = buildString {
                      append(Formatters.relativeTime(msg.createdAt))
                      if (msg.isEdited && !msg.isDeleted) append(" • edited")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMine && !isAnnouncement) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      replyingTo?.let { target ->
        ReplyPreviewBar(
          senderName = target.sender?.fullName ?: "Member",
          previewText = target.message.body.ifBlank { target.message.sharedListingTitle ?: "Attachment" },
          onClear = { replyingTo = null },
        )
      }

      AnimatedVisibility(visible = showEmojiBar) {
        EmojiQuickBar(onEmojiSelected = { emoji -> messageDraft += emoji })
      }

      if (summary.isAdminOrMod) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Post as pinned group announcement", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
          Switch(checked = postAsAnnouncement, onCheckedChange = { postAsAnnouncement = it })
        }
      }

      Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = { showEmojiBar = !showEmojiBar }) {
            Icon(Icons.Default.EmojiEmotions, contentDescription = "Emoji bar")
          }
          IconButton(onClick = {
            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          }) {
            Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Share image in group")
          }
          OutlinedTextField(
            value = messageDraft,
            onValueChange = { messageDraft = it },
            placeholder = { Text(if (postAsAnnouncement) "Write announcement..." else "Message group...") },
            maxLines = 3,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.weight(1f).testTag("group_chat_input"),
          )
          Spacer(modifier = Modifier.width(6.dp))
          IconButton(
            onClick = {
              if (messageDraft.isNotBlank()) {
                val type = if (postAsAnnouncement && summary.isAdminOrMod) "announcement" else "text"
                val preview = replyingTo?.let { "${it.sender?.fullName ?: "Member"}: ${it.message.body.take(60)}" }
                onSendMessage(type, messageDraft, null, null, replyingTo?.message?.id, preview)
                messageDraft = ""
                replyingTo = null
                postAsAnnouncement = false
                showEmojiBar = false
              }
            },
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary)
              .testTag("group_chat_send_btn"),
          ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send group message", tint = MaterialTheme.colorScheme.onPrimary)
          }
        }
      }
    }
  }

  if (showMembersSheet && summary != null) {
    var inviteQuery by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = { showMembersSheet = false }) {
      LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item {
          Text("Group Members (${uiState.activeGroupMembers.count { it.membership.status == "active" }})", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }

        if (summary.isAdminOrMod) {
          item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              OutlinedTextField(
                value = inviteQuery,
                onValueChange = {
                  inviteQuery = it
                  onSearchInviteStudents(it)
                },
                label = { Text("Invite college student by name") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
          }
          if (inviteQuery.isNotBlank() && uiState.inviteSearchResults.isNotEmpty()) {
            items(uiState.inviteSearchResults, key = { "inv_${it.id}" }) { student ->
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                StudentAvatar(name = student.fullName, avatarUrl = student.avatarUrl, sizeDp = 34)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(student.fullName, style = MaterialTheme.typography.titleSmall)
                  Text("${student.course} • ${student.academicYear}", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = { onInviteStudent(student.id) }) {
                  Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Invite")
                }
              }
            }
          }
        }

        items(uiState.activeGroupMembers, key = { it.membership.id }) { member ->
          val m = member.membership
          Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StudentAvatar(
                name = member.profile?.fullName ?: "Student",
                avatarUrl = member.profile?.avatarUrl,
                sizeDp = 38,
                isOnline = member.profile?.isOnline == true,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(member.profile?.fullName ?: "Student", style = MaterialTheme.typography.titleSmall)
                Text("${m.role.uppercase()} • ${m.status.uppercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
              }
              if (summary.isAdminOrMod && m.userId != uiState.currentUserId) {
                if (m.status == "pending") {
                  IconButton(onClick = { onManageMember(m.userId, "active", null) }) {
                    Icon(Icons.Default.Check, contentDescription = "Approve join request", tint = MaterialTheme.colorScheme.primary)
                  }
                  IconButton(onClick = { onManageMember(m.userId, "removed", null) }) {
                    Icon(Icons.Default.Close, contentDescription = "Decline request", tint = MaterialTheme.colorScheme.error)
                  }
                } else if (m.status == "active" && m.role != "admin") {
                  TextButton(onClick = {
                    val nextRole = if (m.role == "moderator") "member" else "moderator"
                    onManageMember(m.userId, null, nextRole)
                  }) {
                    Text(if (m.role == "moderator") "Demote" else "Make Mod")
                  }
                  IconButton(onClick = { onManageMember(m.userId, "removed", null) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove member", tint = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showShareListingSheet) {
    val allListings = ((uiState.feedState as? FeedUiState.Success)?.items.orEmpty() + uiState.myListings)
      .distinctBy { it.listing.id }
      .filter { it.listing.status == "active" }
    ModalBottomSheet(onDismissRequest = { showShareListingSheet = false }) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Text("Share a Product Card", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(10.dp))
        if (allListings.isEmpty()) {
          Text("No active listings available to share right now.", style = MaterialTheme.typography.bodyMedium)
        } else {
          LazyColumn(
            modifier = Modifier.height(340.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(allListings, key = { "share_${it.listing.id}" }) { listing ->
              Card(
                modifier = Modifier.fillMaxWidth().clickable {
                  showShareListingSheet = false
                  onSendMessage("listing", "Check out this campus item:", listing, null, null, null)
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                  if (!listing.primaryImageUrl.isNullOrBlank()) {
                    AsyncImage(model = listing.primaryImageUrl, contentDescription = listing.listing.title, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                    Spacer(modifier = Modifier.width(10.dp))
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(listing.listing.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(Formatters.formatInr(listing.listing.sellingPrice), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                  }
                  Text("Share", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }

  editingMessage?.let { target ->
    var editedText by remember(target.message.id) { mutableStateOf(target.message.body) }
    AlertDialog(
      onDismissRequest = { editingMessage = null },
      title = { Text("Edit Group Message") },
      text = { OutlinedTextField(value = editedText, onValueChange = { editedText = it }, minLines = 2) },
      confirmButton = {
        Button(onClick = {
          onEditMessage(target.message.id, editedText)
          editingMessage = null
        }) { Text("Save") }
      },
      dismissButton = { OutlinedButton(onClick = { editingMessage = null }) { Text("Cancel") } },
    )
  }

  reportingMessage?.let { target ->
    ReportContentDialog(
      title = "Report Group Message",
      defaultReason = "Inappropriate or spam post",
      onDismiss = { reportingMessage = null },
      onSubmit = { reason, details ->
        onReportGroupOrMessage("group_message", target.message.id, target.message.senderId, reason, details)
        reportingMessage = null
      },
    )
  }

  if (showReportGroupDialog && group != null) {
    ReportContentDialog(
      title = "Report Group",
      defaultReason = "Spam or violates campus guidelines",
      onDismiss = { showReportGroupDialog = false },
      onSubmit = { reason, details ->
        onReportGroupOrMessage("group", group.id, group.createdBy, reason, details)
        showReportGroupDialog = false
      },
    )
  }
}
