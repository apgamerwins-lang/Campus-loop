package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CampusPresets
import com.example.data.model.College
import com.example.data.model.Formatters
import com.example.data.model.MarketplaceListing
import com.example.data.model.ReportDto
import com.example.data.model.TransactionDto
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ListingCard
import com.example.ui.components.StudentAvatar
import com.example.ui.components.VerifiedStudentBadge
import com.example.ui.theme.LocalCampusColors
import com.example.ui.viewmodel.CampusLoopUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
  uiState: CampusLoopUiState,
  onListingClick: (String) -> Unit,
  onWishlistToggle: (MarketplaceListing) -> Unit,
  onUpdateProfile: (
    fullName: String,
    college: College?,
    collegeFallback: String,
    course: String,
    branch: String,
    academicYear: String,
    bio: String,
    newAvatarUri: Uri?,
  ) -> Unit,
  onSubmitReview: (TransactionDto, Int, String) -> Unit,
  onOpenWishlist: () -> Unit,
  onOpenAdmin: () -> Unit,
  onSellClick: () -> Unit,
  onSignOut: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  val profile = uiState.currentProfile
  var selectedTab by remember { mutableIntStateOf(0) }
  var showEditDialog by remember { mutableStateOf(false) }
  var reviewTargetTxn by remember { mutableStateOf<TransactionDto?>(null) }

  val activeListings = uiState.myListings.filter { it.listing.status == "active" }
  val draftPausedListings = uiState.myListings.filter { it.listing.status == "draft" || it.listing.status == "paused" }
  val soldListings = uiState.myListings.filter { it.listing.status == "sold" }

  Column(modifier = Modifier.fillMaxSize()) {
    TopAppBar(
      title = { Text("Student Profile", color = MaterialTheme.colorScheme.primary) },
      actions = {
        if (profile?.isAdmin == true) {
          IconButton(onClick = onOpenAdmin, modifier = Modifier.testTag("profile_admin_btn")) {
            Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin Dashboard", tint = MaterialTheme.colorScheme.primary)
          }
        }
        IconButton(onClick = onOpenWishlist, modifier = Modifier.testTag("profile_wishlist_btn")) {
          Icon(Icons.Default.Favorite, contentDescription = "Saved wishlist", tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = onSignOut, modifier = Modifier.testTag("profile_logout_btn")) {
          Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out", tint = MaterialTheme.colorScheme.error)
        }
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (profile == null) {
        item {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = campusColors.sandContainer),
            border = BorderStroke(1.dp, campusColors.sandAccent),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Complete Your Campus Profile", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
              Text("Add your college, branch, and year so you can unlock Campus Chat rooms, Student Groups, and Auctions.", style = MaterialTheme.typography.bodySmall)
              Button(onClick = { showEditDialog = true }, shape = RoundedCornerShape(12.dp)) {
                Text("Set Up Student Profile")
              }
            }
          }
        }
      }

      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              StudentAvatar(
                name = profile?.fullName ?: "Student",
                avatarUrl = profile?.avatarUrl,
                sizeDp = 68,
              )
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(
                    text = profile?.fullName?.ifBlank { "Campus Student" } ?: "Campus Student",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  if (profile?.isVerified == true) VerifiedStudentBadge()
                }
                Text(
                  text = profile?.collegeName?.ifBlank { "College not set" } ?: "College not set",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                )
                Text(
                  text = "${profile?.course ?: "B.Tech"} • ${profile?.branch?.ifBlank { "General" } ?: "General"} • ${profile?.academicYear ?: ""}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            if (!profile?.bio.isNullOrBlank()) {
              Text(profile?.bio ?: "", style = MaterialTheme.typography.bodyMedium)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = null, tint = campusColors.starAmber, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if ((profile?.ratingCount ?: 0) > 0) "${profile?.ratingAvg} (${profile?.ratingCount} reviews)" else "New Member",
                  style = MaterialTheme.typography.labelLarge,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "Since ${Formatters.memberSinceYear(profile?.memberSince ?: "")}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              OutlinedButton(
                onClick = { showEditDialog = true },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("edit_profile_btn"),
              ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (profile == null) "Complete" else "Edit")
              }
            }

            if (profile?.isAdmin == true) {
              Button(
                onClick = onOpenAdmin,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("open_admin_dashboard_btn"),
              ) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Admin Moderation Dashboard")
              }
            }
          }
        }
      }

      if (uiState.eligibleReviewTxns.isNotEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = campusColors.mintContainer),
            border = BorderStroke(1.dp, campusColors.mintHighlight),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Default.RateReview, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("Pending Campus Review", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text("Rate your completed exchange (${Formatters.formatInr(uiState.eligibleReviewTxns.first().agreedPrice)})", style = MaterialTheme.typography.bodySmall)
              }
              Button(onClick = { reviewTargetTxn = uiState.eligibleReviewTxns.first() }) {
                Text("Rate")
              }
            }
          }
        }
      }

      item {
        val tabs = listOf(
          "Active (${activeListings.size})",
          "Drafts (${draftPausedListings.size})",
          "Sold (${soldListings.size})",
          "Saved (${uiState.wishlistListings.size})",
          "Reviews (${uiState.myReviews.size})",
        )
        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
          tabs.forEachIndexed { idx, label ->
            Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label) })
          }
        }
      }

      when (selectedTab) {
        0 -> {
          if (activeListings.isEmpty()) {
            item {
              EmptyStateCard(
                title = "No active listings",
                subtitle = "Turn your unused semester books or electronics into cash.",
                ctaLabel = "Sell an Item",
                onCtaClick = onSellClick,
              )
            }
          } else {
            items(activeListings.chunked(2)) { pair ->
              Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { item ->
                  ListingCard(item = item, onClick = { onListingClick(item.listing.id) }, onWishlistClick = { onWishlistToggle(item) }, modifier = Modifier.weight(1f), showStatusPill = true)
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
        1 -> {
          if (draftPausedListings.isEmpty()) {
            item { EmptyStateCard(title = "No drafts or paused items", subtitle = "Saved drafts and paused listings appear here.") }
          } else {
            items(draftPausedListings.chunked(2)) { pair ->
              Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { item ->
                  ListingCard(item = item, onClick = { onListingClick(item.listing.id) }, onWishlistClick = { onWishlistToggle(item) }, modifier = Modifier.weight(1f), showStatusPill = true)
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
        2 -> {
          if (soldListings.isEmpty()) {
            item { EmptyStateCard(title = "No sold items yet", subtitle = "Items you mark as sold will be archived here.") }
          } else {
            items(soldListings.chunked(2)) { pair ->
              Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { item ->
                  ListingCard(item = item, onClick = { onListingClick(item.listing.id) }, onWishlistClick = { onWishlistToggle(item) }, modifier = Modifier.weight(1f), showStatusPill = true)
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
        3 -> {
          if (uiState.wishlistListings.isEmpty()) {
            item { EmptyStateCard(title = "Wishlist is empty", subtitle = "Tap the heart on any item to save it for later.") }
          } else {
            items(uiState.wishlistListings.chunked(2)) { pair ->
              Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { item ->
                  ListingCard(item = item, onClick = { onListingClick(item.listing.id) }, onWishlistClick = { onWishlistToggle(item) }, modifier = Modifier.weight(1f), showStatusPill = true)
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
        else -> {
          if (uiState.myReviews.isEmpty()) {
            item { EmptyStateCard(title = "No reviews yet", subtitle = "Completed campus deals unlock 1–5 star ratings and reviews.") }
          } else {
            items(uiState.myReviews, key = { it.review.id }) { rev ->
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    StudentAvatar(name = rev.reviewerName, avatarUrl = rev.reviewerAvatar, sizeDp = 32)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(rev.reviewerName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Row {
                      repeat(rev.review.rating) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = campusColors.starAmber, modifier = Modifier.size(16.dp))
                      }
                    }
                  }
                  if (rev.review.comment.isNotBlank()) {
                    Text(rev.review.comment, style = MaterialTheme.typography.bodyMedium)
                  }
                  Text(Formatters.relativeTime(rev.review.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showEditDialog) {
    var name by remember { mutableStateOf(profile?.fullName ?: "") }
    var selectedCollege by remember {
      mutableStateOf(
        uiState.colleges.firstOrNull { it.name == profile?.collegeName } ?: uiState.colleges.firstOrNull()
      )
    }
    var collegeExpanded by remember { mutableStateOf(false) }
    var branch by remember { mutableStateOf(profile?.branch ?: "") }
    var bio by remember { mutableStateOf(profile?.bio ?: "") }
    var course by remember { mutableStateOf(profile?.course ?: "B.Tech") }
    var year by remember { mutableStateOf(profile?.academicYear ?: "1st Year") }
    var newAvatarUri by remember { mutableStateOf<Uri?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) newAvatarUri = uri
    }

    AlertDialog(
      onDismissRequest = { showEditDialog = false },
      title = { Text(if (profile == null) "Complete Student Profile" else "Edit Student Profile") },
      text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (newAvatarUri != null) {
              AsyncImage(model = newAvatarUri, contentDescription = "New avatar", modifier = Modifier.size(52.dp).clip(RoundedCornerShape(26.dp)), contentScale = ContentScale.Crop)
            } else {
              StudentAvatar(name = name.ifBlank { "Student" }, avatarUrl = profile?.avatarUrl, sizeDp = 52)
            }
            Spacer(modifier = Modifier.width(10.dp))
            OutlinedButton(onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
              Text("Change Photo")
            }
          }
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true)
          ExposedDropdownMenuBox(expanded = collegeExpanded, onExpandedChange = { collegeExpanded = !collegeExpanded }) {
            OutlinedTextField(
              value = selectedCollege?.name ?: (profile?.collegeName ?: ""),
              onValueChange = {},
              readOnly = true,
              label = { Text("College / University") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = collegeExpanded) },
              modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = collegeExpanded, onDismissRequest = { collegeExpanded = false }) {
              uiState.colleges.forEach { col ->
                DropdownMenuItem(text = { Text(col.name) }, onClick = { selectedCollege = col; collegeExpanded = false })
              }
            }
          }
          OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("Branch / Dept") }, singleLine = true)
          OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Short Bio") }, maxLines = 3)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CampusPresets.academicYears.forEach { y ->
              FilterChip(selected = year == y, onClick = { year = y }, label = { Text(y) })
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (name.trim().length >= 2) {
              val colName = selectedCollege?.name ?: profile?.collegeName ?: "IIT Bombay"
              onUpdateProfile(name, selectedCollege, colName, course, branch, year, bio, newAvatarUri)
              showEditDialog = false
            }
          },
          enabled = name.trim().length >= 2,
        ) { Text("Save") }
      },
      dismissButton = {
        OutlinedButton(onClick = { showEditDialog = false }) { Text("Cancel") }
      },
    )
  }

  reviewTargetTxn?.let { txn ->
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { reviewTargetTxn = null },
      title = { Text("Rate Campus Exchange") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("How was your experience for this ${Formatters.formatInr(txn.agreedPrice)} deal?")
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (1..5).forEach { star ->
              IconButton(onClick = { rating = star }) {
                Icon(
                  imageVector = if (star <= rating) Icons.Default.Star else Icons.Outlined.StarOutline,
                  contentDescription = "$star stars",
                  tint = campusColors.starAmber,
                )
              }
            }
          }
          OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("Write a short review") }, minLines = 2)
        }
      },
      confirmButton = {
        Button(onClick = {
          onSubmitReview(txn, rating, comment)
          reviewTargetTxn = null
        }) { Text("Submit Review") }
      },
      dismissButton = {
        OutlinedButton(onClick = { reviewTargetTxn = null }) { Text("Cancel") }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicSellerProfileScreen(
  uiState: CampusLoopUiState,
  onListingClick: (String) -> Unit,
  onWishlistToggle: (MarketplaceListing) -> Unit,
  onBack: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  val profile = uiState.viewedPublicProfile

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Seller Profile", color = MaterialTheme.colorScheme.primary) },
        navigationIcon = {
          IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
        },
      )
    },
  ) { padding ->
    if (profile == null) {
      Box(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp), contentAlignment = Alignment.Center) {
        EmptyStateCard(title = "Student profile unavailable", subtitle = "Could not load this student's public profile.", ctaLabel = "Back", onCtaClick = onBack)
      }
      return@Scaffold
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              StudentAvatar(name = profile.fullName, avatarUrl = profile.avatarUrl, sizeDp = 64, isOnline = profile.isOnline)
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(profile.fullName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                  if (profile.isVerified) VerifiedStudentBadge()
                }
                Text(profile.collegeName, style = MaterialTheme.typography.bodyMedium)
                Text("${profile.course} • ${profile.branch} • ${profile.academicYear}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
            if (profile.bio.isNotBlank()) Text(profile.bio, style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Star, contentDescription = null, tint = campusColors.starAmber, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (profile.ratingCount > 0) "${profile.ratingAvg} (${profile.ratingCount} reviews)" else "No reviews yet",
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }

      item { Text("Active Listings (${uiState.viewedPublicListings.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
      items(uiState.viewedPublicListings.chunked(2)) { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
          pair.forEach { item ->
            ListingCard(item = item, onClick = { onListingClick(item.listing.id) }, onWishlistClick = { onWishlistToggle(item) }, modifier = Modifier.weight(1f))
          }
          if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
      }

      if (uiState.viewedPublicReviews.isNotEmpty()) {
        item { Text("Student Reviews", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
        items(uiState.viewedPublicReviews, key = { it.review.id }) { rev ->
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(rev.reviewerName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text("${rev.review.rating} ★", style = MaterialTheme.typography.labelLarge, color = campusColors.starAmber)
              }
              if (rev.review.comment.isNotBlank()) Text(rev.review.comment, style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistScreen(
  uiState: CampusLoopUiState,
  onListingClick: (String) -> Unit,
  onWishlistToggle: (MarketplaceListing) -> Unit,
  onExploreClick: () -> Unit,
  onBack: () -> Unit,
) {
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Saved Items (${uiState.wishlistListings.size})", color = MaterialTheme.colorScheme.primary) },
        navigationIcon = {
          IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
        },
      )
    },
  ) { padding ->
    if (uiState.wishlistListings.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp), contentAlignment = Alignment.Center) {
        EmptyStateCard(
          title = "Your wishlist is empty",
          subtitle = "Save books, calculators, or hostel items you want to track. You'll be notified if a saved item is sold.",
          ctaLabel = "Explore Marketplace",
          onCtaClick = onExploreClick,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(uiState.wishlistListings.chunked(2)) { pair ->
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            pair.forEach { item ->
              ListingCard(
                item = item,
                onClick = { onListingClick(item.listing.id) },
                onWishlistClick = { onWishlistToggle(item) },
                modifier = Modifier.weight(1f),
                showStatusPill = true,
              )
            }
            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
  uiState: CampusLoopUiState,
  onLoadAdminData: () -> Unit,
  onResolveReport: (String, String, String) -> Unit,
  onRemoveListing: (String) -> Unit,
  onToggleSuspension: (String, Boolean) -> Unit,
  onAddCategory: (String, String) -> Unit,
  onBack: () -> Unit,
) {
  LaunchedEffect(Unit) { onLoadAdminData() }

  if (uiState.currentProfile?.isAdmin != true) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text("Access Denied") },
          navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
        )
      },
    ) { padding ->
      Box(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp), contentAlignment = Alignment.Center) {
        EmptyStateCard(
          title = "Admin Privileges Required",
          subtitle = "Only authorized CampusLoop moderators with role = 'admin' can access this dashboard.",
          ctaLabel = "Back to Profile",
          onCtaClick = onBack,
        )
      }
    }
    return
  }

  val campusColors = LocalCampusColors.current
  var activeTab by remember { mutableIntStateOf(0) }
  var newCategoryName by remember { mutableStateOf("") }
  var resolveDialogTarget by remember { mutableStateOf<Pair<ReportDto, String>?>(null) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("CampusLoop Admin Console", color = MaterialTheme.colorScheme.primary) },
        navigationIcon = {
          IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
        },
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        val stats = uiState.adminStats
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AdminStatCard("Students", "${stats.totalStudents} (${stats.verifiedStudents} verified)", Modifier.weight(1f))
            AdminStatCard("Active / Sold", "${stats.activeListings} / ${stats.soldListings}", Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AdminStatCard("Live Auctions / Groups", "${stats.liveAuctions} / ${stats.totalGroups}", Modifier.weight(1f))
            AdminStatCard("Open Reports", stats.openReports.toString(), Modifier.weight(1f), highlightError = stats.openReports > 0)
          }
        }
      }

      item {
        TabRow(selectedTabIndex = activeTab) {
          Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Reports") })
          Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Listings") })
          Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Students") })
          Tab(selected = activeTab == 3, onClick = { activeTab = 3 }, text = { Text("Categories") })
        }
      }

      when (activeTab) {
        0 -> {
          if (uiState.adminReports.isEmpty()) {
            item { EmptyStateCard(title = "No reports in queue", subtitle = "All campus listings, groups, auctions, and student chats are clear.") }
          } else {
            items(uiState.adminReports, key = { it.id }) { report ->
              Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("${report.targetType.uppercase()} REPORT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(report.status.uppercase(), style = MaterialTheme.typography.labelSmall, color = campusColors.oliveAccent)
                  }
                  Text(report.reason, style = MaterialTheme.typography.titleSmall)
                  if (report.details.isNotBlank()) Text(report.details, style = MaterialTheme.typography.bodySmall)
                  if (report.adminNote.isNotBlank()) {
                    Text("Admin note: ${report.adminNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (report.targetListingId != null) {
                      OutlinedButton(onClick = { onRemoveListing(report.targetListingId) }) { Text("Remove Item") }
                    }
                    if (report.targetUserId != null) {
                      OutlinedButton(onClick = { onToggleSuspension(report.targetUserId, true) }) { Text("Ban User") }
                    }
                    OutlinedButton(onClick = { resolveDialogTarget = report to "dismissed" }) { Text("Dismiss") }
                    Button(onClick = { resolveDialogTarget = report to "resolved" }) { Text("Resolve") }
                  }
                }
              }
            }
          }
        }
        1 -> {
          items(uiState.adminListings, key = { it.listing.id }) { item ->
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.listing.title, style = MaterialTheme.typography.titleSmall)
                  Text("${Formatters.formatInr(item.listing.sellingPrice)} • ${item.listing.status} • ${item.listing.collegeName}", style = MaterialTheme.typography.bodySmall)
                }
                if (item.listing.status != "removed") {
                  IconButton(onClick = { onRemoveListing(item.listing.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove listing", tint = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }
        2 -> {
          items(uiState.adminStudents, key = { it.id }) { student ->
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                StudentAvatar(name = student.fullName, avatarUrl = student.avatarUrl, sizeDp = 40)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(student.fullName, style = MaterialTheme.typography.titleSmall)
                    if (student.isVerified) VerifiedStudentBadge(compact = true)
                  }
                  Text("${student.collegeName} • ${student.role}", style = MaterialTheme.typography.bodySmall)
                }
                if (student.id != uiState.currentUserId) {
                  OutlinedButton(onClick = { onToggleSuspension(student.id, !student.isSuspended) }) {
                    Icon(
                      if (student.isSuspended) Icons.Default.CheckCircle else Icons.Default.Block,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (student.isSuspended) "Restore" else "Suspend")
                  }
                }
              }
            }
          }
        }
        else -> {
          item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              OutlinedTextField(
                value = newCategoryName,
                onValueChange = { newCategoryName = it },
                label = { Text("New category name") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              Button(
                onClick = {
                  if (newCategoryName.trim().length >= 3) {
                    onAddCategory(newCategoryName, "category")
                    newCategoryName = ""
                  }
                },
              ) {
                Icon(Icons.Default.Add, contentDescription = "Add category")
              }
            }
          }
          items(uiState.categories, key = { it.name }) { cat ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(cat.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(14.dp))
            }
          }
        }
      }
    }
  }

  resolveDialogTarget?.let { (report, targetStatus) ->
    var adminNote by remember { mutableStateOf("Reviewed by campus moderator") }
    AlertDialog(
      onDismissRequest = { resolveDialogTarget = null },
      title = { Text("Mark Report ${targetStatus.replaceFirstChar { it.uppercase() }}") },
      text = {
        OutlinedTextField(value = adminNote, onValueChange = { adminNote = it }, label = { Text("Moderator Note") }, minLines = 2)
      },
      confirmButton = {
        Button(onClick = {
          onResolveReport(report.id, targetStatus, adminNote)
          resolveDialogTarget = null
        }) { Text("Confirm") }
      },
      dismissButton = { OutlinedButton(onClick = { resolveDialogTarget = null }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun AdminStatCard(title: String, value: String, modifier: Modifier = Modifier, highlightError: Boolean = false) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (highlightError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface,
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(modifier = Modifier.height(4.dp))
      Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
  }
}

@Composable
fun NotFoundScreen(onGoHome: () -> Unit) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 420.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("404", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
      EmptyStateCard(
        title = "Page not found on campus",
        subtitle = "The item or page you were looking for doesn't exist or has moved.",
        ctaLabel = "Back to CampusLoop Home",
        onCtaClick = onGoHome,
      )
    }
  }
}
