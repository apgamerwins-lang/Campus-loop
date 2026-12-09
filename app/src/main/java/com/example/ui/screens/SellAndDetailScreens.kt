package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.FavoriteBorder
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
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CampusPresets
import com.example.data.model.Formatters
import com.example.data.model.ListingImageDto
import com.example.data.model.MarketplaceListing
import com.example.ui.components.CampusSafetyBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ListingModeBadge
import com.example.ui.components.StudentAvatar
import com.example.ui.components.VerifiedStudentBadge
import com.example.ui.theme.LocalCampusColors
import com.example.ui.viewmodel.CampusLoopUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SellItemScreen(
  uiState: CampusLoopUiState,
  editingListing: MarketplaceListing? = null,
  onPublishOrSave: (
    title: String,
    description: String,
    categoryName: String,
    sellingPrice: Double,
    originalPrice: Double?,
    condition: String,
    isNegotiable: Boolean,
    meetupLocation: String,
    contactPreference: String,
    academicTag: String,
    newImageUris: List<Uri>,
    removedImageIds: List<String>,
    remainingExistingCount: Int,
    publishImmediately: Boolean,
  ) -> Unit,
  onBack: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  val isEditMode = editingListing != null

  var title by remember(editingListing) { mutableStateOf(editingListing?.listing?.title ?: "") }
  var description by remember(editingListing) { mutableStateOf(editingListing?.listing?.description ?: "") }
  var selectedCategory by remember(editingListing) {
    mutableStateOf(editingListing?.listing?.categoryName ?: uiState.categories.firstOrNull()?.name ?: "Books & Study Material")
  }
  var sellingPriceText by remember(editingListing) {
    mutableStateOf(editingListing?.listing?.sellingPrice?.toInt()?.toString() ?: "")
  }
  var originalPriceText by remember(editingListing) {
    mutableStateOf(editingListing?.listing?.originalPrice?.toInt()?.toString() ?: "")
  }
  var condition by remember(editingListing) { mutableStateOf(editingListing?.listing?.condition ?: "Like New") }
  var isNegotiable by remember(editingListing) { mutableStateOf(editingListing?.listing?.isNegotiable ?: true) }
  var meetupLocation by remember(editingListing) {
    mutableStateOf(editingListing?.listing?.meetupLocation ?: "Central Library / Main Canteen")
  }
  var contactPreference by remember(editingListing) {
    mutableStateOf(editingListing?.listing?.contactPreference ?: CampusPresets.contactPreferences.first())
  }
  var academicTag by remember(editingListing) {
    mutableStateOf(editingListing?.listing?.academicTag?.ifBlank { CampusPresets.academicTags.first() } ?: CampusPresets.academicTags.first())
  }

  val keptExistingImages = remember(editingListing) {
    mutableStateListOf<ListingImageDto>().apply {
      addAll(editingListing?.images?.sortedBy { it.sortOrder }.orEmpty())
    }
  }
  val removedImageIds = remember(editingListing) { mutableStateListOf<String>() }
  val selectedImageUris = remember(editingListing) { mutableStateListOf<Uri>() }

  var categoryExpanded by remember { mutableStateOf(false) }
  var academicExpanded by remember { mutableStateOf(false) }
  var contactExpanded by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }
  var showPreviewSheet by remember { mutableStateOf(false) }

  val totalImages = keptExistingImages.size + selectedImageUris.size

  val multiPhotoLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
  ) { uris ->
    if (uris.isNotEmpty()) {
      val remaining = (5 - totalImages).coerceAtLeast(0)
      selectedImageUris.addAll(uris.take(remaining))
    }
  }

  fun validateForm(): Pair<Double, Double?>? {
    val sell = sellingPriceText.toDoubleOrNull()
    val orig = originalPriceText.toDoubleOrNull()
    validationError = when {
      title.trim().length < 3 -> "Product title must be at least 3 characters."
      description.trim().length < 10 -> "Add a helpful description (at least 10 characters)."
      sell == null || sell <= 0 -> "Enter a valid selling price in ₹."
      orig != null && orig < sell -> "Original price should be greater than or equal to selling price."
      meetupLocation.trim().length < 3 -> "Specify a safe public campus meetup location."
      else -> null
    }
    return if (validationError == null && sell != null) sell to orig else null
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(if (isEditMode) "Edit Listing" else "Sell an Item", color = MaterialTheme.colorScheme.primary) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          TextButton(
            onClick = { if (validateForm() != null) showPreviewSheet = true },
            modifier = Modifier.testTag("preview_listing_btn"),
          ) {
            Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Preview")
          }
        },
      )
    },
  ) { padding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .verticalScroll(rememberScrollState()),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 620.dp)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (validationError != null) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = validationError ?: "",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Text("Product Photos ($totalImages/5)", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          if (totalImages < 5) {
            item {
              Card(
                modifier = Modifier
                  .size(96.dp)
                  .clickable {
                    multiPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                  }
                  .testTag("add_listing_photos_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = campusColors.mintContainer),
                border = BorderStroke(1.dp, campusColors.mintHighlight),
              ) {
                Column(
                  modifier = Modifier.fillMaxSize(),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                ) {
                  Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Upload product photos", tint = MaterialTheme.colorScheme.primary)
                  Spacer(modifier = Modifier.height(4.dp))
                  Text("Add Photos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
              }
            }
          }
          items(keptExistingImages, key = { "existing_${it.id}" }) { img ->
            Box(modifier = Modifier.size(96.dp)) {
              AsyncImage(
                model = img.imageUrl,
                contentDescription = "Existing product photo",
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop,
              )
              IconButton(
                onClick = {
                  keptExistingImages.remove(img)
                  removedImageIds.add(img.id)
                },
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .size(26.dp)
                  .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), CircleShape),
              ) {
                Icon(Icons.Default.Close, contentDescription = "Remove photo", modifier = Modifier.size(14.dp))
              }
            }
          }
          items(selectedImageUris) { uri ->
            Box(modifier = Modifier.size(96.dp)) {
              AsyncImage(
                model = uri,
                contentDescription = "Selected product photo",
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop,
              )
              IconButton(
                onClick = { selectedImageUris.remove(uri) },
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .size(26.dp)
                  .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), CircleShape),
              ) {
                Icon(Icons.Default.Close, contentDescription = "Remove photo", modifier = Modifier.size(14.dp))
              }
            }
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Product Title *") },
          placeholder = { Text("e.g., Casio fx-991EX Scientific Calculator") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("sell_title_input"),
        )

        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description *") },
          placeholder = { Text("Mention semester usage, accessories included, scratches if any...") },
          minLines = 3,
          maxLines = 6,
          modifier = Modifier.fillMaxWidth().testTag("sell_description_input"),
        )

        ExposedDropdownMenuBox(expanded = categoryExpanded, onExpandedChange = { categoryExpanded = !categoryExpanded }) {
          OutlinedTextField(
            value = selectedCategory,
            onValueChange = {},
            readOnly = true,
            label = { Text("Category *") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
            uiState.categories.forEach { cat ->
              DropdownMenuItem(
                text = { Text(cat.name) },
                onClick = { selectedCategory = cat.name; categoryExpanded = false },
              )
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = sellingPriceText,
            onValueChange = { sellingPriceText = it.filter(Char::isDigit) },
            label = { Text("Selling Price (₹) *") },
            prefix = { Text("₹ ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("sell_price_input"),
          )
          OutlinedTextField(
            value = originalPriceText,
            onValueChange = { originalPriceText = it.filter(Char::isDigit) },
            label = { Text("Original MRP (₹)") },
            prefix = { Text("₹ ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }

        Text("Condition *", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          CampusPresets.conditions.forEach { cond ->
            FilterChip(
              selected = condition == cond,
              onClick = { condition = cond },
              label = { Text(cond) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = campusColors.mintContainer,
                selectedLabelColor = MaterialTheme.colorScheme.primary,
              ),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Price Negotiable", style = MaterialTheme.typography.titleSmall)
            Text(
              if (isNegotiable) "Buyers can negotiate in chat" else "Fixed price listing",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(checked = isNegotiable, onCheckedChange = { isNegotiable = it })
        }

        ExposedDropdownMenuBox(expanded = academicExpanded, onExpandedChange = { academicExpanded = !academicExpanded }) {
          OutlinedTextField(
            value = academicTag,
            onValueChange = {},
            readOnly = true,
            label = { Text("Academic Department / Tag") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = academicExpanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = academicExpanded, onDismissRequest = { academicExpanded = false }) {
            CampusPresets.academicTags.forEach { tag ->
              DropdownMenuItem(
                text = { Text(tag) },
                onClick = { academicTag = tag; academicExpanded = false },
              )
            }
          }
        }

        OutlinedTextField(
          value = meetupLocation,
          onValueChange = { meetupLocation = it },
          label = { Text("Campus Meetup Spot *") },
          leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        ExposedDropdownMenuBox(expanded = contactExpanded, onExpandedChange = { contactExpanded = !contactExpanded }) {
          OutlinedTextField(
            value = contactPreference,
            onValueChange = {},
            readOnly = true,
            label = { Text("Contact Preference") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = contactExpanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = contactExpanded, onDismissRequest = { contactExpanded = false }) {
            CampusPresets.contactPreferences.forEach { pref ->
              DropdownMenuItem(
                text = { Text(pref) },
                onClick = { contactPreference = pref; contactExpanded = false },
              )
            }
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = campusColors.sandContainer,
          border = BorderStroke(1.dp, campusColors.sandAccent),
        ) {
          Text(
            text = "Campus Safety Policy: Illegal, stolen, counterfeit, weapons, or hazardous items are strictly prohibited and will result in account suspension.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(12.dp),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(
            onClick = {
              val prices = validateForm() ?: return@OutlinedButton
              onPublishOrSave(
                title, description, selectedCategory, prices.first, prices.second,
                condition, isNegotiable, meetupLocation, contactPreference, academicTag,
                selectedImageUris.toList(), removedImageIds.toList(), keptExistingImages.size, false,
              )
            },
            enabled = !uiState.isActionBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(50.dp).testTag("save_draft_btn"),
          ) {
            Text("Save Draft")
          }
          Button(
            onClick = {
              val prices = validateForm() ?: return@Button
              onPublishOrSave(
                title, description, selectedCategory, prices.first, prices.second,
                condition, isNegotiable, meetupLocation, contactPreference, academicTag,
                selectedImageUris.toList(), removedImageIds.toList(), keptExistingImages.size, true,
              )
            },
            enabled = !uiState.isActionBusy,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1.3f).height(50.dp).testTag("publish_listing_btn"),
          ) {
            if (uiState.isActionBusy) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            } else {
              Text(if (isEditMode) "Update & Publish" else "Publish Listing")
            }
          }
        }
        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }

  if (showPreviewSheet) {
    val sell = sellingPriceText.toDoubleOrNull() ?: 0.0
    val orig = originalPriceText.toDoubleOrNull()
    ModalBottomSheet(onDismissRequest = { showPreviewSheet = false }) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Listing Preview", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        val previewModel: Any? = selectedImageUris.firstOrNull() ?: keptExistingImages.firstOrNull()?.imageUrl
        if (previewModel != null) {
          AsyncImage(
            model = previewModel,
            contentDescription = title,
            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Crop,
          )
        }
        Text(title.ifBlank { "Untitled Item" }, style = MaterialTheme.typography.headlineSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(Formatters.formatInr(sell), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
          if (orig != null && orig > sell) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(Formatters.formatInr(orig), style = MaterialTheme.typography.bodyMedium, textDecoration = TextDecoration.LineThrough)
          }
        }
        Text("$selectedCategory • $condition • ${if (isNegotiable) "Negotiable" else "Fixed Price"}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        Text(description, style = MaterialTheme.typography.bodyMedium)
        Text("Meetup: $meetupLocation", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(14.dp))
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
  uiState: CampusLoopUiState,
  onBack: () -> Unit,
  onWishlistToggle: (MarketplaceListing) -> Unit,
  onChatWithSeller: (MarketplaceListing, initialOfferAmount: Double?) -> Unit,
  onShareInGroup: (groupId: String, MarketplaceListing) -> Unit,
  onOpenGroupsDirectory: () -> Unit,
  onStartAuctionFromListing: (String) -> Unit,
  onOpenAuctionDetail: (String) -> Unit,
  onOpenSellerProfile: (String) -> Unit,
  onEditListing: (String) -> Unit,
  onChangeStatus: (String, String) -> Unit,
  onMarkSoldWithBuyer: (MarketplaceListing, String, Double) -> Unit,
  onDeleteListing: (String) -> Unit,
  onReportListing: (listingId: String, reason: String, details: String) -> Unit,
) {
  val context = LocalContext.current
  val campusColors = LocalCampusColors.current
  val item = uiState.selectedListing

  var showDeleteConfirm by remember { mutableStateOf(false) }
  var showReportDialog by remember { mutableStateOf(false) }
  var showMarkSoldDialog by remember { mutableStateOf(false) }
  var showMakeOfferDialog by remember { mutableStateOf(false) }
  var showShareGroupSheet by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Item Details", color = MaterialTheme.colorScheme.primary) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (item != null) {
            IconButton(onClick = { onWishlistToggle(item) }, modifier = Modifier.testTag("detail_wishlist_btn")) {
              Icon(
                if (item.isWishlisted) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Save to wishlist",
                tint = if (item.isWishlisted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(onClick = { showShareGroupSheet = true }, modifier = Modifier.testTag("detail_share_group_btn")) {
              Icon(Icons.Default.Groups, contentDescription = "Share in student group", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(
              onClick = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(
                    Intent.EXTRA_TEXT,
                    "Check out ${item.listing.title} for ${Formatters.formatInr(item.listing.sellingPrice)} on CampusLoop (${item.listing.collegeName})!",
                  )
                }
                runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share listing")) }
              },
              modifier = Modifier.testTag("detail_share_btn"),
            ) {
              Icon(Icons.Default.Share, contentDescription = "Share listing", tint = MaterialTheme.colorScheme.primary)
            }
            if (uiState.currentUserId != item.listing.sellerId) {
              IconButton(onClick = { showReportDialog = true }, modifier = Modifier.testTag("detail_report_btn")) {
                Icon(Icons.Default.Flag, contentDescription = "Report listing", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        },
      )
    },
  ) { padding ->
    if (uiState.isDetailLoading) {
      Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
      }
      return@Scaffold
    }

    if (item == null) {
      Box(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp), contentAlignment = Alignment.Center) {
        EmptyStateCard(
          title = "Listing not found",
          subtitle = "This item may have been removed or marked private by the seller.",
          ctaLabel = "Go Back",
          onCtaClick = onBack,
        )
      }
      return@Scaffold
    }

    val isOwner = uiState.currentUserId == item.listing.sellerId
    val images = item.images.sortedBy { it.sortOrder }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .verticalScroll(rememberScrollState()),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxWidth()
          .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        if (images.isNotEmpty()) {
          val pagerState = rememberPagerState(pageCount = { images.size })
          Box {
            HorizontalPager(
              state = pagerState,
              modifier = Modifier.fillMaxWidth().height(290.dp).background(MaterialTheme.colorScheme.surfaceVariant),
            ) { page ->
              AsyncImage(
                model = images[page].imageUrl,
                contentDescription = "${item.listing.title} photo ${page + 1}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
              )
            }
            if (images.size > 1) {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
              ) {
                Text(
                  text = "${pagerState.currentPage + 1} / ${images.size}",
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }
        } else {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(210.dp)
              .background(campusColors.sandContainer),
            contentAlignment = Alignment.Center,
          ) {
            Text("No photos uploaded", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ListingModeBadge(isAuction = item.isAuctionListing)
            Surface(shape = RoundedCornerShape(999.dp), color = campusColors.mintContainer) {
              Text(
                item.listing.categoryName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
              Text(
                item.listing.condition,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            if (item.listing.status != "active") {
              Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.errorContainer) {
                Text(
                  item.listing.status.uppercase(),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }

          Text(item.listing.title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = Formatters.formatInr(item.listing.sellingPrice),
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.primary,
            )
            item.listing.originalPrice?.let { orig ->
              if (orig > item.listing.sellingPrice) {
                Text(
                  text = Formatters.formatInr(orig),
                  style = MaterialTheme.typography.titleMedium,
                  textDecoration = TextDecoration.LineThrough,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            item.discountPercent?.let { pct ->
              Surface(shape = RoundedCornerShape(8.dp), color = campusColors.mintHighlight) {
                Text(
                  "$pct% OFF",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = if (item.isAuctionListing) "Timed Auction" else if (item.listing.isNegotiable) "Negotiable" else "Fixed Price",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.secondary,
            )
            Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              text = "Posted ${Formatters.relativeTime(item.listing.createdAt)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
              Spacer(modifier = Modifier.width(4.dp))
              Text("${item.listing.viewCount} views", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }

          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("About This Item", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
              Text(item.listing.description, style = MaterialTheme.typography.bodyMedium)
              if (item.listing.academicTag.isNotBlank()) {
                Text("Stream: ${item.listing.academicTag}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Meetup: ${item.listing.meetupLocation} (${item.listing.contactPreference})", style = MaterialTheme.typography.bodySmall)
              }
            }
          }

          // Seller Card (Public details only)
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { item.seller?.id?.let(onOpenSellerProfile) },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StudentAvatar(
                name = item.seller?.fullName ?: "Campus Student",
                avatarUrl = item.seller?.avatarUrl,
                sizeDp = 50,
                isOnline = item.seller?.isOnline == true,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(
                    text = item.seller?.fullName ?: "Campus Student",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  if (item.seller?.isVerified == true) {
                    VerifiedStudentBadge()
                  }
                }
                Text(
                  text = "${item.seller?.collegeName?.ifBlank { item.listing.collegeName } ?: item.listing.collegeName} • ${item.seller?.course ?: ""} ${item.seller?.academicYear ?: ""}".trim(),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if ((item.seller?.ratingCount ?: 0) > 0) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = campusColors.starAmber, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      "${item.seller?.ratingAvg} (${item.seller?.ratingCount} reviews)",
                      style = MaterialTheme.typography.labelMedium,
                    )
                  }
                }
              }
            }
          }

          if (isOwner) {
            Text("Manage Your Listing", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedButton(
                onClick = { onEditListing(item.listing.id) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Edit")
              }
              OutlinedButton(
                onClick = {
                  val next = if (item.listing.status == "paused") "active" else "paused"
                  onChangeStatus(item.listing.id, next)
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(
                  if (item.listing.status == "paused") Icons.Default.PlayArrow else Icons.Default.PauseCircle,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (item.listing.status == "paused") "Resume" else "Pause")
              }
            }
            if (!item.isAuctionListing && item.listing.status != "sold") {
              OutlinedButton(
                onClick = { onStartAuctionFromListing(item.listing.id) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("start_auction_from_listing_btn"),
              ) {
                Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Convert to Timed Auction")
              }
            } else if (item.listing.auctionId != null) {
              Button(
                onClick = { onOpenAuctionDetail(item.listing.auctionId) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Linked Auction")
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              if (item.listing.status != "sold") {
                Button(
                  onClick = { showMarkSoldDialog = true },
                  colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f).testTag("mark_sold_btn"),
                ) {
                  Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Mark as Sold")
                }
              }
              OutlinedButton(
                onClick = { showDeleteConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("delete_listing_btn"),
              ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete")
              }
            }
          } else {
            if (item.listing.auctionId != null) {
              Button(
                onClick = { onOpenAuctionDetail(item.listing.auctionId) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp),
              ) {
                Icon(Icons.Default.Gavel, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("View Live Auction & Bid", style = MaterialTheme.typography.titleMedium)
              }
            } else {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                  onClick = { onChatWithSeller(item, null) },
                  enabled = item.listing.status == "active" && !uiState.isActionBusy,
                  colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).height(54.dp).testTag("chat_with_seller_btn"),
                ) {
                  Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(if (item.listing.status == "active") "Contact Seller" else "Item ${item.listing.status}")
                }
                if (item.listing.status == "active" && item.listing.isNegotiable) {
                  OutlinedButton(
                    onClick = { showMakeOfferDialog = true },
                    enabled = !uiState.isActionBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(54.dp).testTag("make_offer_btn"),
                  ) {
                    Icon(Icons.Default.LocalOffer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Make Offer")
                  }
                }
              }
            }
          }

          CampusSafetyBanner()
        }
      }
    }
  }

  if (showMakeOfferDialog && item != null) {
    var offerText by remember { mutableStateOf((item.listing.sellingPrice * 0.9).toInt().toString()) }
    AlertDialog(
      onDismissRequest = { showMakeOfferDialog = false },
      title = { Text("Make an Offer (₹)") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Asking price is ${Formatters.formatInr(item.listing.sellingPrice)}. Send a polite offer directly in private product chat:")
          OutlinedTextField(
            value = offerText,
            onValueChange = { offerText = it.filter(Char::isDigit) },
            prefix = { Text("₹ ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          val amt = offerText.toDoubleOrNull()
          if (amt != null && amt > 0) {
            showMakeOfferDialog = false
            onChatWithSeller(item, amt)
          }
        }) { Text("Send Offer") }
      },
      dismissButton = { OutlinedButton(onClick = { showMakeOfferDialog = false }) { Text("Cancel") } },
    )
  }

  if (showShareGroupSheet && item != null) {
    val joinedGroups = uiState.groups.filter { it.isJoined }
    ModalBottomSheet(onDismissRequest = { showShareGroupSheet = false }) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Share in Student Group", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        if (joinedGroups.isEmpty()) {
          Text("Join a Student Group first to share this listing with fellow students.", style = MaterialTheme.typography.bodyMedium)
          Button(
            onClick = { showShareGroupSheet = false; onOpenGroupsDirectory() },
            modifier = Modifier.fillMaxWidth(),
          ) { Text("Browse Student Groups") }
        } else {
          LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(joinedGroups, key = { it.group.id }) { summary ->
              Card(
                modifier = Modifier.fillMaxWidth().clickable {
                  showShareGroupSheet = false
                  onShareInGroup(summary.group.id, item)
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                  StudentAvatar(name = summary.group.name, avatarUrl = summary.group.avatarUrl, sizeDp = 38)
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(summary.group.name, style = MaterialTheme.typography.titleSmall)
                    Text("${summary.group.memberCount} members • ${summary.group.category}", style = MaterialTheme.typography.labelSmall)
                  }
                  Text("Post", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (showDeleteConfirm && item != null) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Delete Listing?") },
      text = { Text("Are you sure you want to permanently remove \"${item.listing.title}\"? This cannot be undone.") },
      confirmButton = {
        Button(
          onClick = { showDeleteConfirm = false; onDeleteListing(item.listing.id) },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Delete") }
      },
      dismissButton = { OutlinedButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
    )
  }

  if (showReportDialog && item != null) {
    var reason by remember { mutableStateOf("Misleading or prohibited item") }
    var details by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showReportDialog = false },
      title = { Text("Report Listing") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, singleLine = true)
          OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Additional details") }, minLines = 2)
        }
      },
      confirmButton = {
        Button(onClick = { onReportListing(item.listing.id, reason, details); showReportDialog = false }) { Text("Submit Report") }
      },
      dismissButton = { OutlinedButton(onClick = { showReportDialog = false }) { Text("Cancel") } },
    )
  }

  if (showMarkSoldDialog && item != null) {
    val interestedBuyers = uiState.conversations
      .filter { it.conversation.listingId == item.listing.id }
      .mapNotNull { thread -> thread.peerProfile?.let { it to thread.conversation.buyerId } }
    var selectedBuyerId by remember { mutableStateOf(interestedBuyers.firstOrNull()?.second ?: "") }
    var agreedPriceText by remember { mutableStateOf(item.listing.sellingPrice.toInt().toString()) }

    AlertDialog(
      onDismissRequest = { showMarkSoldDialog = false },
      title = { Text("Mark Item as Sold") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (interestedBuyers.isEmpty()) {
            Text("No chat enquiries found for this item yet. Marking it sold will close the listing and notify wishlisters.")
          } else {
            Text("Select the campus buyer so both of you can leave a verified transaction review:", style = MaterialTheme.typography.bodySmall)
            interestedBuyers.forEach { (profile, buyerId) ->
              FilterChip(
                selected = selectedBuyerId == buyerId,
                onClick = { selectedBuyerId = buyerId },
                label = { Text("${profile.fullName} (${profile.collegeName})") },
              )
            }
            OutlinedTextField(
              value = agreedPriceText,
              onValueChange = { agreedPriceText = it.filter(Char::isDigit) },
              label = { Text("Final Agreed Price (₹)") },
              singleLine = true,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showMarkSoldDialog = false
            if (selectedBuyerId.isNotBlank()) {
              onMarkSoldWithBuyer(item, selectedBuyerId, agreedPriceText.toDoubleOrNull() ?: item.listing.sellingPrice)
            } else {
              onChangeStatus(item.listing.id, "sold")
            }
          },
        ) { Text("Confirm Sold") }
      },
      dismissButton = { OutlinedButton(onClick = { showMarkSoldDialog = false }) { Text("Cancel") } },
    )
  }
}
