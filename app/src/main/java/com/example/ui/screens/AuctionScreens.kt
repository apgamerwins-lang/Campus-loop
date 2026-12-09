package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AuctionItem
import com.example.data.model.AuctionStatus
import com.example.data.model.CampusPresets
import com.example.data.model.Formatters
import com.example.data.model.ListingImageDto
import com.example.data.model.MarketplaceListing
import com.example.ui.components.CampusSafetyBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.StudentAvatar
import com.example.ui.components.VerifiedStudentBadge
import com.example.ui.components.categoryIconForName
import com.example.ui.theme.LocalCampusColors
import com.example.ui.viewmodel.CampusLoopUiState
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuctionCentreScreen(
  uiState: CampusLoopUiState,
  onRefreshAuctions: (categoryFilter: String?, statusFilter: String?) -> Unit,
  onFinalizeDueAuctions: () -> Unit,
  onOpenAuction: (String) -> Unit,
  onCreateAuctionClick: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  var selectedCategory by remember { mutableStateOf<String?>(null) }
  var selectedStatus by remember { mutableStateOf<String?>(null) }
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(Unit) {
    onRefreshAuctions(selectedCategory, selectedStatus)
    while (true) {
      delay(1000L)
      nowMillis = System.currentTimeMillis()
    }
  }

  val nowInstant = remember(nowMillis) { Instant.ofEpochMilli(nowMillis) }

  // Auto-trigger server finalization if a live auction crosses end_time while viewing
  val hasDueAuction = uiState.auctions.any {
    it.auction.status == "live" && it.effectiveStatus(nowInstant) != AuctionStatus.LIVE && it.effectiveStatus(nowInstant) != AuctionStatus.UPCOMING
  }
  LaunchedEffect(hasDueAuction) {
    if (hasDueAuction) onFinalizeDueAuctions()
  }

  val visibleAuctions = remember(uiState.auctions, selectedCategory, selectedStatus, nowMillis) {
    uiState.auctions.filter { item ->
      val catOk = selectedCategory == null || item.auction.categoryName == selectedCategory
      val st = item.effectiveStatus(nowInstant)
      val statusOk = when (selectedStatus) {
        "live" -> st == AuctionStatus.LIVE
        "upcoming" -> st == AuctionStatus.UPCOMING
        "ended" -> st == AuctionStatus.ENDED || st == AuctionStatus.UNSUCCESSFUL
        else -> true
      }
      catOk && statusOk
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    TopAppBar(
      title = { Text("Auction Centre", color = MaterialTheme.colorScheme.primary) },
      actions = {
        Button(
          onClick = onCreateAuctionClick,
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.padding(end = 10.dp).testTag("start_auction_btn"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Start Auction")
        }
      },
    )

    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = campusColors.sandContainer,
        border = BorderStroke(1.dp, campusColors.sandAccent),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Live timed bidding for ${uiState.currentProfile?.collegeName?.ifBlank { "your campus" } ?: "your campus"}. Server-validated atomic bids & automated winner selection.",
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val statusOptions = listOf(null to "All", "live" to "Live", "upcoming" to "Upcoming", "ended" to "Ended")
        items(statusOptions) { (key, label) ->
          FilterChip(
            selected = selectedStatus == key,
            onClick = { selectedStatus = key },
            label = { Text(label) },
          )
        }
      }

      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = selectedCategory == null,
            onClick = { selectedCategory = null },
            label = { Text("All Categories") },
          )
        }
        items(CampusPresets.auctionCategories) { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
            label = { Text(cat) },
          )
        }
      }

      if (uiState.isAuctionsLoading && uiState.auctions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
      } else if (visibleAuctions.isEmpty()) {
        EmptyStateCard(
          title = "No auctions match",
          subtitle = "Auction your textbooks, scientific calculators, laptops, or cycles to get the best campus bids.",
          ctaLabel = "Start an Auction",
          onCtaClick = onCreateAuctionClick,
        )
      } else {
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(12.dp),
          contentPadding = PaddingValues(bottom = 24.dp),
        ) {
          items(visibleAuctions, key = { it.auction.id }) { item ->
            AuctionCard(
              item = item,
              nowInstant = nowInstant,
              onClick = { onOpenAuction(item.auction.id) },
            )
          }
        }
      }
    }
  }
}

@Composable
fun AuctionCard(
  item: AuctionItem,
  nowInstant: Instant,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val campusColors = LocalCampusColors.current
  val status = item.effectiveStatus(nowInstant)
  val remaining = item.remainingMillis(nowInstant)

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("auction_card_${item.auction.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier
          .size(96.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(campusColors.sandContainer),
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
            modifier = Modifier.size(34.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = when (status) {
              AuctionStatus.LIVE -> campusColors.mintHighlight
              AuctionStatus.UPCOMING -> campusColors.sandContainer
              else -> MaterialTheme.colorScheme.surfaceVariant
            },
          ) {
            Text(
              text = status.label.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }

          if (status == AuctionStatus.LIVE || status == AuctionStatus.UPCOMING) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = if (status == AuctionStatus.UPCOMING) "Starts ${Formatters.formatCountdown(remaining)}" else Formatters.formatCountdown(remaining),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        Text(
          text = item.auction.title,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        val displayPrice = if (item.auction.bidCount > 0) item.auction.currentHighestBid else item.auction.startingPrice
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = Formatters.formatInr(displayPrice),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = if (item.auction.bidCount > 0) "(${item.auction.bidCount} bids)" else "Starting bid",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Text(
          text = "${item.auction.categoryName} • ${item.seller?.fullName ?: "Student"}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuctionDetailScreen(
  uiState: CampusLoopUiState,
  auctionId: String,
  onPlaceBid: (AuctionItem, Double) -> Unit,
  onCancelAuction: (String, String) -> Unit,
  onFinalizeNow: () -> Unit,
  onContactCounterparty: (AuctionItem) -> Unit,
  onOpenUserProfile: (String) -> Unit,
  onReportAuction: (auctionId: String, sellerId: String?, reason: String, details: String) -> Unit,
  onBack: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  val item = uiState.activeAuction
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var showReportDialog by remember { mutableStateOf(false) }
  var showCancelDialog by remember { mutableStateOf(false) }
  var customBidText by remember { mutableStateOf("") }
  var pendingConfirmBid by remember { mutableStateOf<Double?>(null) }

  BackHandler { onBack() }

  LaunchedEffect(auctionId) {
    while (true) {
      delay(1000L)
      nowMillis = System.currentTimeMillis()
    }
  }

  val nowInstant = remember(nowMillis) { Instant.ofEpochMilli(nowMillis) }

  LaunchedEffect(item?.auction?.status, nowMillis / 5000L) {
    if (item != null && item.auction.status == "live" && item.effectiveStatus(nowInstant) != AuctionStatus.LIVE) {
      onFinalizeNow()
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Auction Details", color = MaterialTheme.colorScheme.primary) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("auction_detail_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (item != null && item.auction.sellerId != uiState.currentUserId) {
            IconButton(onClick = { showReportDialog = true }) {
              Icon(Icons.Default.Flag, contentDescription = "Report auction", tint = MaterialTheme.colorScheme.error)
            }
          }
        },
      )
    },
  ) { padding ->
    if (uiState.isAuctionDetailLoading && item == null) {
      Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
      }
      return@Scaffold
    }

    if (item == null) {
      Box(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp), contentAlignment = Alignment.Center) {
        EmptyStateCard(title = "Auction not found", subtitle = "This auction may have been removed.", ctaLabel = "Back", onCtaClick = onBack)
      }
      return@Scaffold
    }

    val a = item.auction
    val status = item.effectiveStatus(nowInstant)
    val remaining = item.remainingMillis(nowInstant)
    val minNextBid = item.minimumNextBid
    val isOwner = uiState.currentUserId == a.sellerId
    val isWinner = a.winnerId != null && uiState.currentUserId == a.winnerId
    val isHighestBidder = a.highestBidderId != null && uiState.currentUserId == a.highestBidderId

    LaunchedEffect(minNextBid) {
      if (customBidText.isBlank() || (customBidText.toDoubleOrNull() ?: 0.0) < minNextBid) {
        customBidText = minNextBid.toInt().toString()
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        val imgs = item.images.sortedBy { it.sortOrder }
        if (imgs.isNotEmpty()) {
          val pagerState = rememberPagerState(pageCount = { imgs.size })
          HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().height(250.dp).background(MaterialTheme.colorScheme.surfaceVariant),
          ) { page ->
            AsyncImage(
              model = imgs[page].imageUrl,
              contentDescription = a.title,
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop,
            )
          }
        } else {
          Box(
            modifier = Modifier.fillMaxWidth().height(170.dp).background(campusColors.sandContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(categoryIconForName(a.categoryName), contentDescription = a.categoryName, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), modifier = Modifier.size(54.dp))
          }
        }
      }

      item {
        Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = if (status == AuctionStatus.LIVE) campusColors.mintHighlight else campusColors.sandContainer,
            ) {
              Text(status.label.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
              Text(a.categoryName, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
              Text(a.condition, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
          }

          Text(a.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)

          // Live Bid & Countdown Card
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                  Text(
                    text = if (a.bidCount > 0) "Current Highest Bid" else "Starting Price",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                  )
                  Text(
                    text = Formatters.formatInr(if (a.bidCount > 0) a.currentHighestBid else a.startingPrice),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = campusColors.mintHighlight,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = if (status == AuctionStatus.UPCOMING) "Starts In" else if (status == AuctionStatus.LIVE) "Time Left" else "Closed",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                  )
                  Text(
                    text = if (status == AuctionStatus.LIVE || status == AuctionStatus.UPCOMING) Formatters.formatCountdown(remaining) else status.label,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                }
              }

              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Min Increment: ${Formatters.formatInr(a.minIncrement)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
                Text("${a.bidCount} total bids", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
              }
              a.reservePrice?.let { reserve ->
                val met = a.currentHighestBid >= reserve
                Text(
                  text = if (met) "Reserve price met" else "Reserve price set by seller",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (met) campusColors.mintHighlight else campusColors.sandAccent,
                )
              }
            }
          }

          if (status == AuctionStatus.ENDED && (isWinner || (isOwner && a.winnerId != null))) {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = campusColors.mintContainer),
              border = BorderStroke(1.dp, campusColors.mintHighlight),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = if (isWinner) "You won this auction!" else "Winner: ${item.winner?.fullName ?: "Campus Buyer"}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Button(
                  onClick = { onContactCounterparty(item) },
                  modifier = Modifier.fillMaxWidth().testTag("auction_winner_chat_btn"),
                ) {
                  Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(if (isWinner) "Chat with Seller for Meetup" else "Chat with Winner")
                }
              }
            }
          }

          // Bidding Controls for eligible buyers
          if (!isOwner && status == AuctionStatus.LIVE) {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isHighestBidder) {
                  Text("You currently hold the highest bid!", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Text("Place Your Bid (Min ${Formatters.formatInr(minNextBid)})", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  listOf(minNextBid, minNextBid + a.minIncrement, minNextBid + a.minIncrement * 2).forEach { quickAmt ->
                    OutlinedButton(
                      onClick = { customBidText = quickAmt.toInt().toString() },
                      shape = RoundedCornerShape(10.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                      Text(Formatters.formatInr(quickAmt), style = MaterialTheme.typography.labelMedium)
                    }
                  }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                  OutlinedTextField(
                    value = customBidText,
                    onValueChange = { customBidText = it.filter(Char::isDigit) },
                    prefix = { Text("₹ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("auction_bid_input"),
                  )
                  Button(
                    onClick = {
                      val amt = customBidText.toDoubleOrNull() ?: minNextBid
                      pendingConfirmBid = amt
                    },
                    enabled = !uiState.isActionBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(52.dp).testTag("place_bid_btn"),
                  ) {
                    Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Place Bid")
                  }
                }
              }
            }
          }

          if (isOwner && (status == AuctionStatus.LIVE || status == AuctionStatus.UPCOMING) && a.bidCount == 0) {
            OutlinedButton(
              onClick = { showCancelDialog = true },
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Cancel Auction (No bids yet)")
            }
          }

          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Item Description & Meetup", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
              Text(a.description, style = MaterialTheme.typography.bodyMedium)
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("${a.meetupLocation} • ${a.collegeName}", style = MaterialTheme.typography.bodySmall)
              }
              Text("Ends: ${Formatters.exactDateTime(a.endTime)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }

          // Seller Card
          Card(
            modifier = Modifier.fillMaxWidth().clickable { item.seller?.id?.let(onOpenUserProfile) },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
              StudentAvatar(name = item.seller?.fullName ?: "Seller", avatarUrl = item.seller?.avatarUrl, sizeDp = 44)
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(item.seller?.fullName ?: "Campus Seller", style = MaterialTheme.typography.titleSmall)
                  if (item.seller?.isVerified == true) VerifiedStudentBadge(compact = true)
                }
                Text(item.seller?.collegeName ?: a.collegeName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }

          Text("Live Bid History (${uiState.activeAuctionBids.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
          if (uiState.activeAuctionBids.isEmpty()) {
            Text("No bids placed yet. Be the first student to bid!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }

      items(uiState.activeAuctionBids, key = { it.bid.id }) { bidRow ->
        Card(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            StudentAvatar(name = bidRow.bidder?.fullName ?: "Bidder", avatarUrl = bidRow.bidder?.avatarUrl, sizeDp = 34)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(bidRow.bidder?.fullName ?: "Student Bidder", style = MaterialTheme.typography.titleSmall)
                if (bidRow.bidder?.isVerified == true) VerifiedStudentBadge(compact = true)
              }
              Text(Formatters.relativeTime(bidRow.bid.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
              text = Formatters.formatInr(bidRow.bid.amount),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
          CampusSafetyBanner()
        }
      }
    }
  }

  pendingConfirmBid?.let { amount ->
    AlertDialog(
      onDismissRequest = { pendingConfirmBid = null },
      title = { Text("Confirm Auction Bid") },
      text = { Text("Place a binding campus bid of ${Formatters.formatInr(amount)} on \"${item?.auction?.title}\"? Bids cannot be deleted once placed.") },
      confirmButton = {
        Button(onClick = {
          item?.let { onPlaceBid(it, amount) }
          pendingConfirmBid = null
        }) { Text("Confirm Bid") }
      },
      dismissButton = { OutlinedButton(onClick = { pendingConfirmBid = null }) { Text("Cancel") } },
    )
  }

  if (showCancelDialog && item != null) {
    var reason by remember { mutableStateOf("No longer available") }
    AlertDialog(
      onDismissRequest = { showCancelDialog = false },
      title = { Text("Cancel Auction?") },
      text = { OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }) },
      confirmButton = {
        Button(
          onClick = { showCancelDialog = false; onCancelAuction(item.auction.id, reason) },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Cancel Auction") }
      },
      dismissButton = { OutlinedButton(onClick = { showCancelDialog = false }) { Text("Keep Live") } },
    )
  }

  if (showReportDialog && item != null) {
    ReportContentDialog(
      title = "Report Auction",
      defaultReason = "Suspicious or prohibited auction item",
      onDismiss = { showReportDialog = false },
      onSubmit = { reason, details ->
        onReportAuction(item.auction.id, item.auction.sellerId, reason, details)
        showReportDialog = false
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateAuctionScreen(
  uiState: CampusLoopUiState,
  sourceListing: MarketplaceListing? = null,
  onCreateAuction: (
    listingId: String?,
    title: String,
    description: String,
    categoryName: String,
    condition: String,
    meetupLocation: String,
    startingPrice: Double,
    minIncrement: Double,
    reservePrice: Double?,
    startTimeIso: String,
    endTimeIso: String,
    imageUris: List<Uri>,
    copiedListingImages: List<ListingImageDto>,
    onSuccess: (String) -> Unit,
  ) -> Unit,
  onAuctionCreated: (String) -> Unit,
  onBack: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  var title by remember(sourceListing) { mutableStateOf(sourceListing?.listing?.title ?: "") }
  var description by remember(sourceListing) { mutableStateOf(sourceListing?.listing?.description ?: "") }
  var category by remember(sourceListing) {
    val srcCat = sourceListing?.listing?.categoryName
    mutableStateOf(
      CampusPresets.auctionCategories.firstOrNull { srcCat != null && srcCat.contains(it.take(4), ignoreCase = true) }
        ?: CampusPresets.auctionCategories.first()
    )
  }
  var condition by remember(sourceListing) { mutableStateOf(sourceListing?.listing?.condition ?: "Like New") }
  var meetupLocation by remember(sourceListing) { mutableStateOf(sourceListing?.listing?.meetupLocation ?: "Central Library / Main Canteen") }
  var startingPriceText by remember(sourceListing) { mutableStateOf(sourceListing?.listing?.sellingPrice?.toInt()?.toString() ?: "") }
  var minIncrementText by remember { mutableStateOf("50") }
  var reservePriceText by remember { mutableStateOf("") }
  var startDelayHours by remember { mutableStateOf(0L) }
  var durationHours by remember { mutableStateOf(24L) }
  var categoryExpanded by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val selectedImageUris = remember { mutableStateListOf<Uri>() }
  val copiedImages = remember(sourceListing) { sourceListing?.images.orEmpty() }

  val multiPhotoLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
  ) { uris ->
    if (uris.isNotEmpty()) {
      val remaining = (5 - selectedImageUris.size).coerceAtLeast(0)
      selectedImageUris.addAll(uris.take(remaining))
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Start Campus Auction", color = MaterialTheme.colorScheme.primary) },
        navigationIcon = {
          IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
        },
      )
    },
  ) { padding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (validationError != null) {
          Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
            Text(validationError ?: "", color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
          }
        }

        Text("Auction Photos (Up to 5)", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          item {
            Card(
              modifier = Modifier.size(88.dp).clickable {
                multiPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = campusColors.mintContainer),
              border = BorderStroke(1.dp, campusColors.mintHighlight),
            ) {
              Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Add auction photos", tint = MaterialTheme.colorScheme.primary)
                Text("Add Photos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
              }
            }
          }
          items(copiedImages) { img ->
            AsyncImage(model = img.imageUrl, contentDescription = "Listing photo", modifier = Modifier.size(88.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
          }
          items(selectedImageUris) { uri ->
            Box(modifier = Modifier.size(88.dp)) {
              AsyncImage(model = uri, contentDescription = "Selected photo", modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
              IconButton(
                onClick = { selectedImageUris.remove(uri) },
                modifier = Modifier.align(Alignment.TopEnd).size(24.dp).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), CircleShape),
              ) { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) }
            }
          }
        }

        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Auction Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("auction_title_input"))
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description *") }, minLines = 3, modifier = Modifier.fillMaxWidth())

        ExposedDropdownMenuBox(expanded = categoryExpanded, onExpandedChange = { categoryExpanded = !categoryExpanded }) {
          OutlinedTextField(
            value = category,
            onValueChange = {},
            readOnly = true,
            label = { Text("Auction Category *") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
            CampusPresets.auctionCategories.forEach { cat ->
              DropdownMenuItem(text = { Text(cat) }, onClick = { category = cat; categoryExpanded = false })
            }
          }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          CampusPresets.conditions.forEach { cond ->
            FilterChip(selected = condition == cond, onClick = { condition = cond }, label = { Text(cond) })
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = startingPriceText,
            onValueChange = { startingPriceText = it.filter(Char::isDigit) },
            label = { Text("Starting Price (₹) *") },
            prefix = { Text("₹ ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("auction_start_price_input"),
          )
          OutlinedTextField(
            value = minIncrementText,
            onValueChange = { minIncrementText = it.filter(Char::isDigit) },
            label = { Text("Min Increment (₹) *") },
            prefix = { Text("₹ ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }

        OutlinedTextField(
          value = reservePriceText,
          onValueChange = { reservePriceText = it.filter(Char::isDigit) },
          label = { Text("Reserve Price (₹, optional)") },
          prefix = { Text("₹ ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Text("Start Time", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(0L to "Start Now", 1L to "In 1 Hour", 24L to "Tomorrow").forEach { (hrs, label) ->
            FilterChip(selected = startDelayHours == hrs, onClick = { startDelayHours = hrs }, label = { Text(label) })
          }
        }

        Text("Auction Duration", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(6L to "6 Hours", 12L to "12 Hours", 24L to "24 Hours", 72L to "3 Days", 168L to "7 Days").forEach { (hrs, label) ->
            FilterChip(selected = durationHours == hrs, onClick = { durationHours = hrs }, label = { Text(label) })
          }
        }

        OutlinedTextField(
          value = meetupLocation,
          onValueChange = { meetupLocation = it },
          label = { Text("Campus Meetup Location *") },
          leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Button(
          onClick = {
            val startP = startingPriceText.toDoubleOrNull()
            val minInc = minIncrementText.toDoubleOrNull()
            val resP = reservePriceText.toDoubleOrNull()
            validationError = when {
              title.trim().length < 3 -> "Enter a clear auction title (min 3 characters)."
              description.trim().length < 10 -> "Add item details (min 10 characters)."
              startP == null || startP <= 0 -> "Enter a valid starting bid price in ₹."
              minInc == null || minInc <= 0 -> "Minimum bid increment must be > ₹0."
              resP != null && resP < startP -> "Reserve price must be >= starting price."
              meetupLocation.trim().length < 3 -> "Specify a safe campus meetup location."
              else -> null
            }
            if (validationError == null && startP != null && minInc != null) {
              val startInstant = Instant.now().plus(startDelayHours, ChronoUnit.HOURS)
              val endInstant = startInstant.plus(durationHours, ChronoUnit.HOURS)
              onCreateAuction(
                sourceListing?.listing?.id,
                title,
                description,
                category,
                condition,
                meetupLocation,
                startP,
                minInc,
                resP,
                startInstant.toString(),
                endInstant.toString(),
                selectedImageUris.toList(),
                copiedImages,
                onAuctionCreated,
              )
            }
          },
          enabled = !uiState.isActionBusy,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("publish_auction_btn"),
        ) {
          if (uiState.isActionBusy) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
          } else {
            Text("Launch Auction")
          }
        }
      }
    }
  }
}
