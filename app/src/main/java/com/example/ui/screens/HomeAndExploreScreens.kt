package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AuctionItem
import com.example.data.model.AuctionStatus
import com.example.data.model.CampusPresets
import com.example.data.model.Formatters
import com.example.data.model.ListingSortOption
import com.example.data.model.MarketplaceFilter
import com.example.data.model.MarketplaceListing
import com.example.ui.components.CampusLoopLogo
import com.example.ui.components.CampusSafetyBanner
import com.example.ui.components.CompactHomeListingCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroBannerArtworkCanvas
import com.example.ui.components.ListingCard
import com.example.ui.components.ListingSkeletonCard
import com.example.ui.components.StudentAvatar
import com.example.ui.components.SupabaseSetupBanner
import com.example.ui.components.categoryIconFor
import com.example.ui.components.categoryIconForName
import com.example.ui.theme.LocalCampusColors
import com.example.ui.viewmodel.CampusLoopUiState
import com.example.ui.viewmodel.FeedUiState
import java.time.Instant
import java.time.LocalTime

@Composable
fun HomeScreen(
  uiState: CampusLoopUiState,
  onSearchSubmit: (String) -> Unit,
  onCategorySelect: (String) -> Unit,
  onSellClick: () -> Unit,
  onListingClick: (String) -> Unit,
  onWishlistToggle: (MarketplaceListing) -> Unit,
  onExploreClick: () -> Unit,
  onOpenCampusChat: () -> Unit,
  onOpenGroups: () -> Unit,
  onOpenAuctions: () -> Unit,
  onOpenAuctionDetail: (String) -> Unit,
  onCreateAuctionClick: () -> Unit = onOpenAuctions,
  onNotificationsClick: () -> Unit,
  onWishlistPageClick: () -> Unit,
  onProfileClick: () -> Unit = {},
  onCampusSelect: (String?) -> Unit = {},
  onAdminClick: () -> Unit,
  onAuthClick: () -> Unit,
  onRetryFeed: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  var heroSearch by remember { mutableStateOf("") }
  var campusMenuExpanded by remember { mutableStateOf(false) }

  val liveAuctions = remember(uiState.auctions) {
    uiState.auctions.filter { it.effectiveStatus() == AuctionStatus.LIVE }.take(3)
  }

  val greetingText = remember(uiState.currentProfile?.fullName) {
    val hour = LocalTime.now().hour
    val prefix = when {
      hour < 12 -> "Good morning"
      hour < 17 -> "Good afternoon"
      else -> "Good evening"
    }
    val first = uiState.currentProfile?.fullName
      ?.trim()
      ?.substringBefore(" ")
      ?.takeIf { it.isNotBlank() }
      ?: "Student"
    "$prefix, $first! 👋"
  }

  val activeCampusLabel = uiState.filter.collegeName?.takeIf { it.isNotBlank() }
    ?: uiState.currentProfile?.collegeName?.takeIf { it.isNotBlank() }
    ?: "All Campuses"

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    // 1. Brand Header Row (CampusLoop + Tagline on left, Bell + Profile Avatar on right)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 14.dp, top = 8.dp, bottom = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      CampusLoopLogo(showTagline = true)

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        if (uiState.currentProfile?.isAdmin == true) {
          IconButton(onClick = onAdminClick, modifier = Modifier.testTag("home_admin_btn")) {
            Icon(
              Icons.Default.AdminPanelSettings,
              contentDescription = "Admin Dashboard",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
        IconButton(onClick = onNotificationsClick, modifier = Modifier.testTag("home_notifications_btn")) {
          BadgedBox(
            badge = {
              if (uiState.unreadNotificationsCount > 0) {
                Badge(
                  containerColor = campusColors.emeraldAction,
                  contentColor = Color.White,
                ) {
                  Text(uiState.unreadNotificationsCount.toString(), fontSize = 9.sp)
                }
              }
            },
          ) {
            Icon(
              Icons.Outlined.Notifications,
              contentDescription = "Notifications",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
        Box(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onProfileClick)
            .testTag("home_profile_avatar_btn"),
          contentAlignment = Alignment.Center,
        ) {
          StudentAvatar(
            name = uiState.currentProfile?.fullName ?: "Student",
            avatarUrl = uiState.currentProfile?.avatarUrl,
            sizeDp = 36,
          )
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      if (!uiState.isSupabaseConfigured) {
        item { SupabaseSetupBanner() }
      }

      // 2. Greeting + Search Bar + Campus Selector Pill
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = greetingText,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
            color = MaterialTheme.colorScheme.onBackground,
          )

          OutlinedTextField(
            value = heroSearch,
            onValueChange = { heroSearch = it },
            placeholder = {
              Text(
                "Search books, electronics, calculators...",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            leadingIcon = {
              Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            trailingIcon = {
              IconButton(
                onClick = {
                  if (heroSearch.isNotBlank()) onSearchSubmit(heroSearch) else onExploreClick()
                },
                modifier = Modifier.testTag("home_search_filter_btn"),
              ) {
                Icon(
                  Icons.Default.Tune,
                  contentDescription = "Filter and explore listings",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearchSubmit(heroSearch) }),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surface,
              unfocusedContainerColor = MaterialTheme.colorScheme.surface,
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth().testTag("home_search_input"),
          )

          Box {
            Surface(
              shape = CircleShape,
              color = campusColors.sandContainer,
              modifier = Modifier
                .clip(CircleShape)
                .clickable { campusMenuExpanded = true }
                .testTag("home_campus_pill"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  Icons.Outlined.LocationOn,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = activeCampusLabel,
                  style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Icon(
                  Icons.Default.KeyboardArrowDown,
                  contentDescription = "Select campus",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            DropdownMenu(
              expanded = campusMenuExpanded,
              onDismissRequest = { campusMenuExpanded = false },
            ) {
              DropdownMenuItem(
                text = { Text("All Campuses") },
                onClick = {
                  campusMenuExpanded = false
                  onCampusSelect(null)
                },
              )
              uiState.colleges.forEach { college ->
                DropdownMenuItem(
                  text = { Text(college.name) },
                  onClick = {
                    campusMenuExpanded = false
                    onCampusSelect(college.name)
                  },
                )
              }
            }
          }
        }
      }

      // 3. Explore Categories (Circular Pastel Tiles matching the mockup)
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          HomeSectionHeader(
            title = "Explore Categories",
            actionLabel = "See All",
            showArrow = true,
            onActionClick = onExploreClick,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            itemsIndexed(uiState.categories, key = { _, cat -> cat.name }) { idx, cat ->
              val circleColor = if (idx % 2 == 0) campusColors.mintContainer else campusColors.sandContainer
              val shortLabel = when {
                cat.name.contains("Book", ignoreCase = true) -> "Books"
                cat.name.contains("Calculator", ignoreCase = true) -> "Calculators"
                cat.name.contains("Hostel", ignoreCase = true) -> "Hostel"
                cat.name.contains("Sport", ignoreCase = true) -> "Sports"
                cat.name.contains("Fashion", ignoreCase = true) -> "Fashion"
                cat.name.contains("Cycle", ignoreCase = true) -> "Cycles"
                else -> cat.name.substringBefore(" ")
              }
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                  .width(64.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onCategorySelect(cat.name) }
                  .padding(vertical = 2.dp)
                  .testTag("category_card_${cat.slug}"),
              ) {
                Box(
                  modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(circleColor),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = categoryIconFor(cat.iconKey),
                    contentDescription = cat.name,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = shortLabel,
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }
      }

      // 4. Dark Forest-Green Hero Banner
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.linearGradient(
                  listOf(
                    Color(0xFF0A4833),
                    Color(0xFF0D573E),
                    Color(0xFF063424),
                  )
                )
              ),
          ) {
            HeroBannerArtworkCanvas(modifier = Modifier.matchParentSize())

            Column(
              modifier = Modifier
                .fillMaxWidth(0.76f)
                .padding(horizontal = 18.dp, vertical = 20.dp),
            ) {
              Text(
                text = stringResource(R.string.hero_title),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 25.sp),
                color = Color.White,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = stringResource(R.string.hero_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = Color.White.copy(alpha = 0.86f),
              )
              Spacer(modifier = Modifier.height(14.dp))
              Button(
                onClick = onSellClick,
                colors = ButtonDefaults.buttonColors(
                  containerColor = campusColors.mintHighlight,
                  contentColor = Color(0xFF062E20),
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.height(40.dp).testTag("hero_sell_btn"),
              ) {
                Text(stringResource(R.string.cta_sell_item), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }

      // 5. Live Auctions
      item {
        val now = Instant.now()
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          HomeSectionHeader(
            title = "🔥 Live Auctions",
            actionLabel = "View All",
            showArrow = false,
            onActionClick = onOpenAuctions,
          )
          if (liveAuctions.isEmpty()) {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth().clickable(onClick = onCreateAuctionClick),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                  Box(
                    modifier = Modifier
                      .size(44.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(campusColors.mintContainer),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.Outlined.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column {
                    Text("No live auctions right now", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("Put an item up for campus bidding", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
                Button(
                  onClick = onCreateAuctionClick,
                  shape = RoundedCornerShape(10.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = campusColors.emeraldAction),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  Text("Start Bid", fontSize = 12.sp)
                }
              }
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              liveAuctions.forEach { auctionItem ->
                HomeLiveAuctionRowCard(
                  item = auctionItem,
                  nowInstant = now,
                  onClick = { onOpenAuctionDetail(auctionItem.auction.id) },
                )
              }
            }
          }
        }
      }

      // 6. Recently Listed (Compact 2-column horizontal cards matching the reference)
      item {
        HomeSectionHeader(
          title = "Recently Listed",
          actionLabel = "See All",
          showArrow = true,
          onActionClick = onExploreClick,
        )
      }

      when (val feed = uiState.feedState) {
        FeedUiState.Loading -> {
          item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              ListingSkeletonCard(modifier = Modifier.weight(1f))
              ListingSkeletonCard(modifier = Modifier.weight(1f))
            }
          }
        }
        is FeedUiState.Error -> {
          item {
            EmptyStateCard(
              title = "Could not load campus listings",
              subtitle = feed.message,
              ctaLabel = "Retry",
              onCtaClick = onRetryFeed,
            )
          }
        }
        is FeedUiState.Success -> {
          if (feed.items.isEmpty()) {
            item {
              EmptyStateCard(
                title = "No campus listings yet",
                subtitle = "Be the first student on your campus to list textbooks, electronics, or hostel gear.",
                ctaLabel = "Sell First Item",
                onCtaClick = onSellClick,
              )
            }
          } else {
            val recentChunks = feed.items.take(6).chunked(2)
            items(recentChunks) { pair ->
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { item ->
                  CompactHomeListingCard(
                    item = item,
                    onClick = { onListingClick(item.listing.id) },
                    onWishlistClick = { onWishlistToggle(item) },
                    modifier = Modifier.weight(1f),
                  )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }

      // 7. CAMPUS COMMUNITY (2-column cards with Open Chat / Explore Groups buttons)
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "CAMPUS COMMUNITY",
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.6.sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            CommunityHubCard(
              title = "Campus Chat",
              description = "Connect with students on your campus",
              buttonLabel = "Open Chat",
              badgeCount = uiState.unreadCampusChatCount,
              icon = Icons.Outlined.Forum,
              onClick = onOpenCampusChat,
              modifier = Modifier.weight(1f).testTag("home_campus_chat_card"),
            )
            CommunityHubCard(
              title = "Student Groups",
              description = "Join communities & share interests",
              buttonLabel = "Explore Groups",
              badgeCount = uiState.unreadGroupsCount,
              icon = Icons.Outlined.Groups,
              onClick = onOpenGroups,
              modifier = Modifier.weight(1f).testTag("home_groups_card"),
            )
          }
        }
      }

      // Optional Popular & Safety Footer
      if (uiState.popularListings.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeSectionHeader(
              title = "Popular in Your Campus",
              actionLabel = "See All",
              showArrow = true,
              onActionClick = onExploreClick,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              items(uiState.popularListings, key = { "pop_${it.listing.id}" }) { item ->
                CompactHomeListingCard(
                  item = item,
                  onClick = { onListingClick(item.listing.id) },
                  onWishlistClick = { onWishlistToggle(item) },
                  modifier = Modifier.width(210.dp),
                )
              }
            }
          }
        }
      }

      item {
        CampusSafetyBanner()
        Spacer(modifier = Modifier.height(6.dp))
      }
    }
  }
}

@Composable
private fun HomeSectionHeader(
  title: String,
  actionLabel: String,
  showArrow: Boolean,
  onActionClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.5.sp),
      color = MaterialTheme.colorScheme.onBackground,
    )
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onActionClick)
        .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
      Text(
        text = actionLabel,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
      )
      if (showArrow) {
        Spacer(modifier = Modifier.width(3.dp))
        Icon(
          Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(14.dp),
        )
      }
    }
  }
}

@Composable
private fun HomeLiveAuctionRowCard(
  item: AuctionItem,
  nowInstant: Instant,
  onClick: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  val remaining = item.remainingMillis(nowInstant)
  val displayPrice = if (item.auction.bidCount > 0) item.auction.currentHighestBid else item.auction.startingPrice

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("home_live_auction_${item.auction.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(64.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
      ) {
        if (!item.primaryImageUrl.isNullOrBlank()) {
          AsyncImage(
            model = item.primaryImageUrl,
            contentDescription = item.auction.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
          )
        } else {
          Icon(
            imageVector = categoryIconForName(item.auction.categoryName),
            contentDescription = item.auction.categoryName,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            modifier = Modifier.size(28.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = item.auction.title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (item.auction.bidCount > 0) "Current Highest bid" else "Starting bid",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            Icons.Default.Schedule,
            contentDescription = null,
            tint = campusColors.urgentCoral,
            modifier = Modifier.size(13.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "${Formatters.formatCountdown(remaining)} remaining",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = campusColors.urgentCoral,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = Formatters.formatInr(displayPrice),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "${item.auction.bidCount} bids",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
          onClick = onClick,
          shape = RoundedCornerShape(8.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = campusColors.emeraldAction,
            contentColor = Color.White,
          ),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          modifier = Modifier.height(30.dp),
        ) {
          Text("Place Bid", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
        }
      }
    }
  }
}

@Composable
private fun CommunityHubCard(
  title: String,
  description: String,
  buttonLabel: String,
  badgeCount: Int,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val campusColors = LocalCampusColors.current
  Card(
    modifier = modifier.clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(campusColors.mintContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(19.dp),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            if (badgeCount > 0) {
              Badge(
                containerColor = campusColors.emeraldAction,
                contentColor = Color.White,
              ) {
                Text(badgeCount.toString(), fontSize = 9.sp)
              }
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = description,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        modifier = Modifier.align(Alignment.CenterHorizontally).height(32.dp),
      ) {
        Text(
          text = buttonLabel,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
  uiState: CampusLoopUiState,
  onUpdateFilter: ((MarketplaceFilter) -> MarketplaceFilter) -> Unit,
  onClearFilters: () -> Unit,
  onListingClick: (String) -> Unit,
  onWishlistToggle: (MarketplaceListing) -> Unit,
  onSellClick: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  var showFilterSheet by remember { mutableStateOf(false) }
  var pageLimit by remember(uiState.filter) { mutableIntStateOf(12) }

  Column(modifier = Modifier.fillMaxSize()) {
    TopAppBar(
      title = { Text("Explore Campus Deals", color = MaterialTheme.colorScheme.primary) },
      actions = {
        if (uiState.filter.hasActiveFilters) {
          TextButton(onClick = onClearFilters, modifier = Modifier.testTag("clear_filters_btn")) {
            Text("Clear")
          }
        }
        IconButton(onClick = { showFilterSheet = true }, modifier = Modifier.testTag("open_filters_btn")) {
          Icon(Icons.Default.FilterList, contentDescription = "Filter and sort", tint = MaterialTheme.colorScheme.primary)
        }
      },
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedTextField(
        value = uiState.filter.query,
        onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
        placeholder = { Text("Search product, college, branch or course...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          if (uiState.filter.query.isNotBlank()) {
            IconButton(onClick = { onUpdateFilter { it.copy(query = "") } }) {
              Icon(Icons.Default.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("explore_search_input"),
      )

      // Quick Mode + Category + Sort Row
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = false,
            onClick = { showFilterSheet = true },
            label = { Text(uiState.filter.sortBy.label) },
            leadingIcon = { Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp)) },
          )
        }
        val modeOptions = listOf(null to "All Types", "fixed" to "Fixed Price", "auction" to "Auctions")
        items(modeOptions) { (mode, label) ->
          FilterChip(
            selected = uiState.filter.listingMode == mode && mode != null,
            onClick = { onUpdateFilter { f -> f.copy(listingMode = if (f.listingMode == mode) null else mode) } },
            label = { Text(label) },
          )
        }
        items(uiState.categories, key = { "f_${it.name}" }) { cat ->
          val selected = uiState.filter.categoryName == cat.name
          FilterChip(
            selected = selected,
            onClick = {
              onUpdateFilter { f -> f.copy(categoryName = if (selected) null else cat.name) }
            },
            label = { Text(cat.name) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = campusColors.mintContainer,
              selectedLabelColor = MaterialTheme.colorScheme.primary,
            ),
          )
        }
      }

      when (val state = uiState.exploreState) {
        FeedUiState.Loading -> {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(3) {
              Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ListingSkeletonCard(modifier = Modifier.weight(1f))
                ListingSkeletonCard(modifier = Modifier.weight(1f))
              }
            }
          }
        }
        is FeedUiState.Error -> {
          EmptyStateCard(
            title = "Search failed",
            subtitle = state.message,
            ctaLabel = "Reset Filters",
            onCtaClick = onClearFilters,
          )
        }
        is FeedUiState.Success -> {
          if (state.items.isEmpty()) {
            EmptyStateCard(
              title = "No matching items",
              subtitle = "Try clearing filters or be the first to list this item on your campus!",
              ctaLabel = if (uiState.filter.hasActiveFilters) "Clear Filters" else "Sell an Item",
              onCtaClick = { if (uiState.filter.hasActiveFilters) onClearFilters() else onSellClick() },
            )
          } else {
            val visibleItems = state.items.take(pageLimit)
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
              val columns = if (maxWidth > 680.dp) 3 else 2
              val chunks = visibleItems.chunked(columns)
              LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
              ) {
                items(chunks) { rowItems ->
                  Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    rowItems.forEach { item ->
                      ListingCard(
                        item = item,
                        onClick = { onListingClick(item.listing.id) },
                        onWishlistClick = { onWishlistToggle(item) },
                        modifier = Modifier.weight(1f),
                      )
                    }
                    repeat(columns - rowItems.size) {
                      Spacer(modifier = Modifier.weight(1f))
                    }
                  }
                }
                if (state.items.size > pageLimit) {
                  item {
                    OutlinedButton(
                      onClick = { pageLimit += 12 },
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Text("Load More (${state.items.size - pageLimit} remaining)")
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

  if (showFilterSheet) {
    var minPriceText by remember(uiState.filter.minPrice) {
      mutableStateOf(uiState.filter.minPrice?.toInt()?.toString() ?: "")
    }
    var maxPriceText by remember(uiState.filter.maxPrice) {
      mutableStateOf(uiState.filter.maxPrice?.toInt()?.toString() ?: "")
    }

    ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Filter & Sort", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
          TextButton(onClick = {
            onClearFilters()
            showFilterSheet = false
          }) {
            Text("Clear All")
          }
        }

        Text("Sort By", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          ListingSortOption.entries.forEach { option ->
            FilterChip(
              selected = uiState.filter.sortBy == option,
              onClick = { onUpdateFilter { it.copy(sortBy = option) } },
              label = { Text(option.label) },
            )
          }
        }

        Text("Condition", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          CampusPresets.conditions.forEach { cond ->
            val selected = uiState.filter.condition == cond
            FilterChip(
              selected = selected,
              onClick = { onUpdateFilter { it.copy(condition = if (selected) null else cond) } },
              label = { Text(cond) },
            )
          }
        }

        Text("College Campus", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(uiState.colleges, key = { "fc_${it.name}" }) { col ->
            val selected = uiState.filter.collegeName == col.name
            FilterChip(
              selected = selected,
              onClick = { onUpdateFilter { it.copy(collegeName = if (selected) null else col.name) } },
              label = { Text(col.shortName) },
            )
          }
        }

        Text("Academic Stream", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(CampusPresets.academicTags) { tag ->
            val selected = uiState.filter.academicTag == tag
            FilterChip(
              selected = selected,
              onClick = { onUpdateFilter { it.copy(academicTag = if (selected) null else tag) } },
              label = { Text(tag) },
            )
          }
        }

        Text("Price Range (₹)", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = minPriceText,
            onValueChange = { minPriceText = it.filter(Char::isDigit) },
            label = { Text("Min ₹") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = maxPriceText,
            onValueChange = { maxPriceText = it.filter(Char::isDigit) },
            label = { Text("Max ₹") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Negotiable items only", style = MaterialTheme.typography.bodyMedium)
          Switch(
            checked = uiState.filter.negotiableOnly,
            onCheckedChange = { v -> onUpdateFilter { it.copy(negotiableOnly = v) } },
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Available products only", style = MaterialTheme.typography.bodyMedium)
          Switch(
            checked = uiState.filter.availableOnly,
            onCheckedChange = { v -> onUpdateFilter { it.copy(availableOnly = v) } },
          )
        }

        Button(
          onClick = {
            onUpdateFilter {
              it.copy(
                minPrice = minPriceText.toDoubleOrNull(),
                maxPrice = maxPriceText.toDoubleOrNull(),
              )
            }
            showFilterSheet = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
          Text("Apply Filters")
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}
