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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.StarOutline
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CampusPresets
import com.example.data.model.Formatters
import com.example.data.model.ListingImageDto
import com.example.data.model.MarketplaceListing
import com.example.data.model.SellMediaSlot
import com.example.data.remote.ImageUploadHelper
import com.example.ui.components.CampusSafetyBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ListingModeBadge
import com.example.ui.components.StudentAvatar
import com.example.ui.components.VerifiedStudentBadge
import com.example.ui.theme.LocalCampusColors
import com.example.ui.viewmodel.CampusLoopUiState
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SellItemScreen(
  uiState: CampusLoopUiState,
  editingListing: MarketplaceListing? = null,
  onPublishOrSave: (
    title: String,
    brand: String,
    description: String,
    collegeName: String,
    campusName: String,
    categoryName: String,
    sellingPrice: Double,
    originalPrice: Double?,
    condition: String,
    isNegotiable: Boolean,
    meetupLocation: String,
    contactPreference: String,
    academicTag: String,
    mediaSlots: List<SellMediaSlot>,
    removedImages: List<ListingImageDto>,
    publishImmediately: Boolean,
  ) -> Unit,
  onChangeStatus: (String, String) -> Unit = { _, _ -> },
  onMarkSoldWithBuyer: (MarketplaceListing, String, Double) -> Unit = { _, _, _ -> },
  onDeleteListing: (String) -> Unit = {},
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val campusColors = LocalCampusColors.current
  val isEditMode = editingListing != null

  val listingKey = editingListing?.listing?.id
  var title by remember(listingKey) { mutableStateOf(editingListing?.listing?.title ?: "") }
  var brand by remember(listingKey) { mutableStateOf(editingListing?.listing?.brand ?: "") }
  var description by remember(listingKey) { mutableStateOf(editingListing?.listing?.description ?: "") }
  var selectedCategory by remember(listingKey) {
    mutableStateOf(editingListing?.listing?.categoryName ?: uiState.categories.firstOrNull()?.name ?: "Books & Study Material")
  }
  var sellingPriceText by remember(listingKey) {
    mutableStateOf(
      editingListing?.listing?.sellingPrice?.takeIf { it > 0 }?.toInt()?.toString() ?: ""
    )
  }
  var originalPriceText by remember(listingKey) {
    mutableStateOf(
      editingListing?.listing?.originalPrice?.takeIf { it > 0 }?.toInt()?.toString() ?: ""
    )
  }
  var condition by remember(listingKey) {
    val raw = editingListing?.listing?.condition ?: "Like New"
    mutableStateOf(if (raw == "New") "Brand New" else raw)
  }
  var isNegotiable by remember(listingKey) { mutableStateOf(editingListing?.listing?.isNegotiable ?: true) }
  var collegeName by remember(listingKey, uiState.currentProfile?.collegeName) {
    mutableStateOf(
      editingListing?.listing?.collegeName?.ifBlank { uiState.currentProfile?.collegeName.orEmpty() }
        ?: uiState.currentProfile?.collegeName.orEmpty()
    )
  }
  var campusName by remember(listingKey) {
    mutableStateOf(editingListing?.listing?.campusName?.ifBlank { "Main Campus" } ?: "Main Campus")
  }
  var meetupLocation by remember(listingKey) {
    mutableStateOf(editingListing?.listing?.meetupLocation?.ifBlank { "Central Library" } ?: "Central Library")
  }
  var contactPreference by remember(listingKey) {
    mutableStateOf(editingListing?.listing?.contactPreference ?: CampusPresets.contactPreferences.first())
  }
  var academicTag by remember(listingKey) {
    mutableStateOf(editingListing?.listing?.academicTag?.ifBlank { CampusPresets.academicTags.first() } ?: CampusPresets.academicTags.first())
  }

  val mediaSlots = remember(listingKey) {
    mutableStateListOf<SellMediaSlot>().apply {
      editingListing?.images
        ?.sortedBy { it.sortOrder }
        ?.take(CampusPresets.MAX_LISTING_IMAGES)
        ?.forEach { add(SellMediaSlot.Existing(it)) }
    }
  }
  val removedExistingImages = remember(listingKey) { mutableStateListOf<ListingImageDto>() }

  var categoryExpanded by remember { mutableStateOf(false) }
  var collegeExpanded by remember { mutableStateOf(false) }
  var academicExpanded by remember { mutableStateOf(false) }
  var contactExpanded by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }
  var showPreviewSheet by remember { mutableStateOf(false) }
  var replaceTargetIndex by remember { mutableIntStateOf(-1) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var showMarkSoldDialog by remember { mutableStateOf(false) }

  val totalImages = mediaSlots.size

  val multiPhotoLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = CampusPresets.MAX_LISTING_IMAGES),
  ) { uris ->
    if (uris.isNotEmpty()) {
      val remaining = (CampusPresets.MAX_LISTING_IMAGES - mediaSlots.size).coerceAtLeast(0)
      val rejectedMessages = mutableListOf<String>()
      uris.take(remaining).forEach { uri ->
        val check = ImageUploadHelper.validateSelection(context, uri)
        if (check.isSuccess) {
          mediaSlots.add(SellMediaSlot.Local(uri.toString(), UUID.randomUUID().toString()))
        } else {
          rejectedMessages += check.exceptionOrNull()?.localizedMessage ?: "Unsupported file"
        }
      }
      if (rejectedMessages.isNotEmpty()) {
        validationError = rejectedMessages.first()
      } else {
        validationError = null
      }
    }
  }

  val singleAddLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null && mediaSlots.size < CampusPresets.MAX_LISTING_IMAGES) {
      val check = ImageUploadHelper.validateSelection(context, uri)
      if (check.isSuccess) {
        mediaSlots.add(SellMediaSlot.Local(uri.toString(), UUID.randomUUID().toString()))
        validationError = null
      } else {
        validationError = check.exceptionOrNull()?.localizedMessage ?: "Unsupported image file"
      }
    }
  }

  val replacePhotoLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    val targetIdx = replaceTargetIndex
    replaceTargetIndex = -1
    if (uri != null && targetIdx in mediaSlots.indices) {
      val check = ImageUploadHelper.validateSelection(context, uri)
      if (check.isSuccess) {
        val oldSlot = mediaSlots[targetIdx]
        if (oldSlot is SellMediaSlot.Existing) {
          removedExistingImages.add(oldSlot.image)
        }
        mediaSlots[targetIdx] = SellMediaSlot.Local(uri.toString(), UUID.randomUUID().toString())
        validationError = null
      } else {
        validationError = check.exceptionOrNull()?.localizedMessage ?: "Unsupported image file"
      }
    }
  }

  fun validateForm(): Pair<Double, Double?>? {
    val sell = sellingPriceText.toDoubleOrNull()
    val orig = if (originalPriceText.isBlank()) null else originalPriceText.toDoubleOrNull()
    validationError = when {
      mediaSlots.isEmpty() -> "Please add at least 1 product photo (up to 8 supported)."
      title.trim().length < 3 -> "Product name must be at least 3 characters."
      description.trim().length < 10 -> "Add a detailed description (at least 10 characters)."
      selectedCategory.isBlank() -> "Select a product category."
      condition.isBlank() -> "Select the item condition."
      sell == null || sell <= 0.0 -> "Enter a valid positive selling price in ₹."
      originalPriceText.isNotBlank() && (orig == null || orig <= 0.0) -> "Original purchase price must be a positive number."
      orig != null && orig < sell -> "Original purchase price should be greater than or equal to selling price."
      collegeName.trim().length < 2 -> "Enter or select your college name."
      meetupLocation.trim().length < 3 -> "Specify a preferred public campus meetup location."
      else -> null
    }
    return if (validationError == null && sell != null) sell to orig else null
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = if (isEditMode) "Edit Listing" else "Sell an Item",
              color = MaterialTheme.colorScheme.primary,
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = if (isEditMode) "Update details, photos, or status" else "List directly to your campus marketplace",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("sell_back_btn")) {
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
          .widthIn(max = 680.dp)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        if (uiState.isActionBusy || uiState.uploadProgress != null) {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = campusColors.mintContainer),
            border = BorderStroke(1.dp, campusColors.mintHighlight),
            modifier = Modifier.fillMaxWidth().testTag("upload_progress_card"),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CloudUpload, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = uiState.uploadStatusText ?: "Saving your listing...",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.weight(1f),
                )
                uiState.uploadProgress?.let { pct ->
                  Text(
                    text = "${(pct * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              val progress = uiState.uploadProgress
              if (progress != null) {
                LinearProgressIndicator(
                  progress = { progress },
                  modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                  color = MaterialTheme.colorScheme.primary,
                  trackColor = MaterialTheme.colorScheme.surface,
                )
              } else {
                LinearProgressIndicator(
                  modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                  color = MaterialTheme.colorScheme.primary,
                  trackColor = MaterialTheme.colorScheme.surface,
                )
              }
            }
          }
        }

        if (validationError != null) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth().testTag("sell_validation_error"),
          ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = validationError ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
              )
              IconButton(onClick = { validationError = null }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss error", tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(16.dp))
              }
            }
          }
        }

        // SECTION 1 — PRODUCT IMAGES
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Product Images ($totalImages/${CampusPresets.MAX_LISTING_IMAGES})",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "JPG, PNG, WEBP • Tap ★ Cover to change primary photo",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (totalImages > 0) {
                Surface(shape = RoundedCornerShape(999.dp), color = campusColors.mintContainer) {
                  Text(
                    text = "Cover: #1",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              if (totalImages < CampusPresets.MAX_LISTING_IMAGES) {
                item(key = "add_photo_tile") {
                  Card(
                    modifier = Modifier
                      .width(120.dp)
                      .height(152.dp)
                      .clickable(enabled = !uiState.isActionBusy) {
                        val remaining = CampusPresets.MAX_LISTING_IMAGES - totalImages
                        if (remaining <= 1) {
                          singleAddLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        } else {
                          multiPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                      }
                      .testTag("add_listing_photos_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = campusColors.mintContainer),
                    border = BorderStroke(1.dp, campusColors.mintHighlight),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxSize().padding(10.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.Center,
                    ) {
                      Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Add product photos", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                        }
                      }
                      Spacer(modifier = Modifier.height(8.dp))
                      Text("Add Photos", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                      Text(
                        "${CampusPresets.MAX_LISTING_IMAGES - totalImages} slots left",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }

              itemsIndexed(mediaSlots, key = { _, slot -> slot.stableKey }) { index, slot ->
                val isCover = index == 0
                val model: Any = when (slot) {
                  is SellMediaSlot.Existing -> slot.image.imageUrl
                  is SellMediaSlot.Local -> Uri.parse(slot.uriString)
                }
                Card(
                  modifier = Modifier.width(128.dp).height(152.dp),
                  shape = RoundedCornerShape(14.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                  border = BorderStroke(
                    width = if (isCover) 2.dp else 1.dp,
                    color = if (isCover) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                  ),
                ) {
                  Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxWidth().height(108.dp)) {
                      AsyncImage(
                        model = model,
                        contentDescription = "Product image ${index + 1}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                      )
                      Surface(
                        shape = RoundedCornerShape(bottomEnd = 10.dp),
                        color = if (isCover) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        modifier = Modifier.align(Alignment.TopStart),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          if (isCover) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(11.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                          }
                          Text(
                            text = if (isCover) "COVER" else "#${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isCover) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                          )
                        }
                      }
                      IconButton(
                        onClick = {
                          if (!uiState.isActionBusy) {
                            val removed = mediaSlots.removeAt(index)
                            if (removed is SellMediaSlot.Existing) {
                              removedExistingImages.add(removed.image)
                            }
                          }
                        },
                        modifier = Modifier
                          .align(Alignment.TopEnd)
                          .padding(4.dp)
                          .size(28.dp)
                          .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), CircleShape)
                          .testTag("remove_photo_$index"),
                      ) {
                        Icon(Icons.Default.Close, contentDescription = "Remove photo", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                      }
                    }

                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 4.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      if (isCover) {
                        Text(
                          text = "Primary",
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.SemiBold,
                          color = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.padding(start = 6.dp),
                        )
                      } else {
                        TextButton(
                          onClick = {
                            if (!uiState.isActionBusy) {
                              val moved = mediaSlots.removeAt(index)
                              mediaSlots.add(0, moved)
                            }
                          },
                          modifier = Modifier.testTag("set_cover_$index"),
                          contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        ) {
                          Icon(Icons.Outlined.StarOutline, contentDescription = "Set as cover", modifier = Modifier.size(13.dp))
                          Spacer(modifier = Modifier.width(2.dp))
                          Text("Cover", style = MaterialTheme.typography.labelSmall)
                        }
                      }

                      IconButton(
                        onClick = {
                          if (!uiState.isActionBusy) {
                            replaceTargetIndex = index
                            replacePhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                          }
                        },
                        modifier = Modifier.size(34.dp).testTag("replace_photo_$index"),
                      ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = "Replace photo", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // SECTION 2 — PRODUCT DETAILS
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Product Details", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            OutlinedTextField(
              value = title,
              onValueChange = { title = it },
              label = { Text("Product Name *") },
              placeholder = { Text("e.g., Casio fx-991EX Scientific Calculator") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("sell_title_input"),
            )

            OutlinedTextField(
              value = description,
              onValueChange = { description = it },
              label = { Text("Detailed Description *") },
              placeholder = { Text("Include semester usage, specs, warranty, accessories, or any wear & tear...") },
              supportingText = { Text("${description.trim().length} characters (min 10)") },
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
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth().testTag("sell_category_dropdown"),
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

            OutlinedTextField(
              value = brand,
              onValueChange = { brand = it },
              label = { Text("Brand (Optional)") },
              placeholder = { Text("e.g., Casio, Apple, HP, Atlas, Pearson") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("sell_brand_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Product Condition *", style = MaterialTheme.typography.titleSmall)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CampusPresets.conditions.forEach { cond ->
                  FilterChip(
                    selected = condition == cond,
                    onClick = { condition = cond },
                    label = { Text(cond) },
                    modifier = Modifier.testTag("condition_chip_${cond.lowercase().replace(" ", "_")}"),
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = campusColors.mintContainer,
                      selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                  )
                }
              }
            }

            ExposedDropdownMenuBox(expanded = academicExpanded, onExpandedChange = { academicExpanded = !academicExpanded }) {
              OutlinedTextField(
                value = academicTag,
                onValueChange = {},
                readOnly = true,
                label = { Text("Academic Stream / Tag") },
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
          }
        }

        // SECTION 3 — PRICING (INR)
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Pricing (INR)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
              val sellVal = sellingPriceText.toDoubleOrNull()
              val origVal = originalPriceText.toDoubleOrNull()
              if (sellVal != null && origVal != null && origVal > sellVal && origVal > 0) {
                val pct = (((origVal - sellVal) / origVal) * 100).toInt().coerceIn(1, 99)
                Surface(shape = RoundedCornerShape(8.dp), color = campusColors.mintHighlight) {
                  Text(
                    text = "$pct% OFF MRP",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
                modifier = Modifier.weight(1f).testTag("sell_original_price_input"),
              )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Price Type *", style = MaterialTheme.typography.titleSmall)
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .clickable { isNegotiable = true }
                    .testTag("pricing_negotiable_card"),
                  shape = RoundedCornerShape(14.dp),
                  color = if (isNegotiable) campusColors.mintContainer else MaterialTheme.colorScheme.surface,
                  border = BorderStroke(
                    width = if (isNegotiable) 1.5.dp else 1.dp,
                    color = if (isNegotiable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                  ),
                ) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = "Negotiable",
                      style = MaterialTheme.typography.titleSmall,
                      color = if (isNegotiable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "Buyers can send offers",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .clickable { isNegotiable = false }
                    .testTag("pricing_fixed_card"),
                  shape = RoundedCornerShape(14.dp),
                  color = if (!isNegotiable) campusColors.mintContainer else MaterialTheme.colorScheme.surface,
                  border = BorderStroke(
                    width = if (!isNegotiable) 1.5.dp else 1.dp,
                    color = if (!isNegotiable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                  ),
                ) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = "Fixed Price",
                      style = MaterialTheme.typography.titleSmall,
                      color = if (!isNegotiable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "Non-negotiable price",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }

        // SECTION 4 — LOCATION & MEETUP
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Location & Meetup", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            ExposedDropdownMenuBox(expanded = collegeExpanded, onExpandedChange = { collegeExpanded = !collegeExpanded }) {
              OutlinedTextField(
                value = collegeName,
                onValueChange = { collegeName = it },
                label = { Text("College Name *") },
                placeholder = { Text("Select or enter your college") },
                leadingIcon = { Icon(Icons.Default.School, contentDescription = null) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = collegeExpanded) },
                singleLine = true,
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth().testTag("sell_college_input"),
              )
              ExposedDropdownMenu(expanded = collegeExpanded, onDismissRequest = { collegeExpanded = false }) {
                uiState.colleges.forEach { col ->
                  DropdownMenuItem(
                    text = { Text("${col.name} (${col.city})") },
                    onClick = { collegeName = col.name; collegeExpanded = false },
                  )
                }
              }
            }

            OutlinedTextField(
              value = campusName,
              onValueChange = { campusName = it },
              label = { Text("Campus Name") },
              placeholder = { Text("e.g., Main Campus, Shirpur Campus, North Campus") },
              leadingIcon = { Icon(Icons.Default.LocationCity, contentDescription = null) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("sell_campus_input"),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              CampusPresets.campusNames.forEach { preset ->
                SuggestionChip(
                  onClick = { campusName = preset },
                  label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                )
              }
            }

            OutlinedTextField(
              value = meetupLocation,
              onValueChange = { meetupLocation = it },
              label = { Text("Preferred Public Meetup Location *") },
              placeholder = { Text("e.g., Central Library Entrance, Main Canteen") },
              leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("sell_meetup_input"),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              CampusPresets.meetupSpots.forEach { spot ->
                SuggestionChip(
                  onClick = { meetupLocation = spot },
                  label = { Text(spot, style = MaterialTheme.typography.labelSmall) },
                )
              }
            }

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
          }
        }

        // SECTION 5 — EDIT LISTING STATUS MANAGEMENT
        if (isEditMode && editingListing != null) {
          val listingStatus = editingListing.listing.status
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = campusColors.sandContainer),
            border = BorderStroke(1.dp, campusColors.sandAccent),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Listing Controls", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = when (listingStatus) {
                    "active" -> campusColors.mintContainer
                    "sold" -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surface
                  },
                ) {
                  Text(
                    text = listingStatus.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                  onClick = {
                    val next = if (listingStatus == "paused") "active" else "paused"
                    onChangeStatus(editingListing.listing.id, next)
                  },
                  enabled = !uiState.isActionBusy && listingStatus != "sold",
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f).testTag("edit_pause_resume_btn"),
                ) {
                  Icon(
                    if (listingStatus == "paused") Icons.Default.PlayArrow else Icons.Default.PauseCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(if (listingStatus == "paused") "Resume" else "Pause")
                }
                if (listingStatus != "sold") {
                  Button(
                    onClick = { showMarkSoldDialog = true },
                    enabled = !uiState.isActionBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("edit_mark_sold_btn"),
                  ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Mark Sold")
                  }
                }
              }
              OutlinedButton(
                onClick = { showDeleteConfirm = true },
                enabled = !uiState.isActionBusy,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("edit_delete_listing_btn"),
              ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete Listing")
              }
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
                title,
                brand,
                description,
                collegeName,
                campusName,
                selectedCategory,
                prices.first,
                prices.second,
                condition,
                isNegotiable,
                meetupLocation,
                contactPreference,
                academicTag,
                mediaSlots.toList(),
                removedExistingImages.toList(),
                false,
              )
            },
            enabled = !uiState.isActionBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(52.dp).testTag("save_draft_btn"),
          ) {
            Text("Save Draft")
          }
          Button(
            onClick = {
              val prices = validateForm() ?: return@Button
              onPublishOrSave(
                title,
                brand,
                description,
                collegeName,
                campusName,
                selectedCategory,
                prices.first,
                prices.second,
                condition,
                isNegotiable,
                meetupLocation,
                contactPreference,
                academicTag,
                mediaSlots.toList(),
                removedExistingImages.toList(),
                true,
              )
            },
            enabled = !uiState.isActionBusy,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1.35f).height(52.dp).testTag("publish_listing_btn"),
          ) {
            if (uiState.isActionBusy) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            } else {
              Text(if (isEditMode) "Update & Publish" else "Publish Listing")
            }
          }
        }
        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }

  if (showPreviewSheet) {
    val sell = sellingPriceText.toDoubleOrNull() ?: 0.0
    val orig = originalPriceText.toDoubleOrNull()
    val discount = if (orig != null && orig > sell && orig > 0) {
      (((orig - sell) / orig) * 100).toInt().coerceIn(1, 99)
    } else null
    ModalBottomSheet(onDismissRequest = { showPreviewSheet = false }) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Listing Preview", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
          Surface(shape = RoundedCornerShape(999.dp), color = campusColors.mintContainer) {
            Text(
              text = "${mediaSlots.size} photo${if (mediaSlots.size == 1) "" else "s"}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        if (mediaSlots.isNotEmpty()) {
          val pagerState = rememberPagerState(pageCount = { mediaSlots.size })
          Box {
            HorizontalPager(
              state = pagerState,
              modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(16.dp)),
            ) { page ->
              val model: Any = when (val slot = mediaSlots[page]) {
                is SellMediaSlot.Existing -> slot.image.imageUrl
                is SellMediaSlot.Local -> Uri.parse(slot.uriString)
              }
              AsyncImage(
                model = model,
                contentDescription = "$title preview ${page + 1}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
              )
            }
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
              modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
            ) {
              Text(
                text = if (pagerState.currentPage == 0) "Cover • 1/${mediaSlots.size}" else "${pagerState.currentPage + 1}/${mediaSlots.size}",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Surface(shape = RoundedCornerShape(999.dp), color = campusColors.mintContainer) {
            Text(selectedCategory, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
          }
          Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Text(condition, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
          }
          if (brand.isNotBlank()) {
            Surface(shape = RoundedCornerShape(999.dp), color = campusColors.sandContainer) {
              Text(brand.trim(), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
          }
        }

        Text(title.ifBlank { "Untitled Item" }, style = MaterialTheme.typography.headlineSmall)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(Formatters.formatInr(sell), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
          if (orig != null && orig > sell) {
            Text(Formatters.formatInr(orig), style = MaterialTheme.typography.bodyMedium, textDecoration = TextDecoration.LineThrough, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          if (discount != null) {
            Surface(shape = RoundedCornerShape(8.dp), color = campusColors.mintHighlight) {
              Text("$discount% OFF", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
            }
          }
        }

        Text(
          text = if (isNegotiable) "Negotiable • Offers welcome" else "Fixed Price",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.secondary,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(description, style = MaterialTheme.typography.bodyMedium)
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = campusColors.sandContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val locationTitle = listOf(collegeName.trim(), campusName.trim()).filter { it.isNotBlank() }.joinToString(" • ")
            Text(locationTitle.ifBlank { "Campus Listing" }, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text("Meetup: $meetupLocation ($contactPreference)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        uiState.currentProfile?.let { seller ->
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            StudentAvatar(name = seller.fullName, avatarUrl = seller.avatarUrl, sizeDp = 40, isOnline = true)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(seller.fullName, style = MaterialTheme.typography.titleSmall)
                if (seller.isVerified) VerifiedStudentBadge()
              }
              Text("${seller.course} • ${seller.academicYear}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
          OutlinedButton(
            onClick = { showPreviewSheet = false },
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) { Text("Keep Editing") }
          Button(
            onClick = {
              val prices = validateForm() ?: return@Button
              showPreviewSheet = false
              onPublishOrSave(
                title,
                brand,
                description,
                collegeName,
                campusName,
                selectedCategory,
                prices.first,
                prices.second,
                condition,
                isNegotiable,
                meetupLocation,
                contactPreference,
                academicTag,
                mediaSlots.toList(),
                removedExistingImages.toList(),
                true,
              )
            },
            enabled = !uiState.isActionBusy,
            modifier = Modifier.weight(1.2f).height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) { Text(if (isEditMode) "Update & Publish" else "Publish Now") }
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (showDeleteConfirm && editingListing != null) {
    ListingDeleteDialog(
      title = editingListing.listing.title,
      onDismiss = { showDeleteConfirm = false },
      onConfirm = {
        showDeleteConfirm = false
        onDeleteListing(editingListing.listing.id)
      },
    )
  }

  if (showMarkSoldDialog && editingListing != null) {
    ListingMarkSoldDialog(
      item = editingListing,
      uiState = uiState,
      onDismiss = { showMarkSoldDialog = false },
      onMarkSoldWithBuyer = onMarkSoldWithBuyer,
      onMarkSoldStatusOnly = { onChangeStatus(editingListing.listing.id, "sold") },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
            if (item.listing.brand.isNotBlank()) {
              Surface(shape = RoundedCornerShape(999.dp), color = campusColors.sandContainer) {
                Text(
                  item.listing.brand,
                  style = MaterialTheme.typography.labelMedium,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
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
              if (item.listing.brand.isNotBlank()) {
                Text("Brand: ${item.listing.brand}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              if (item.listing.academicTag.isNotBlank()) {
                Text("Stream: ${item.listing.academicTag}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
              }
              val campusLabel = listOf(item.listing.collegeName, item.listing.campusName)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
              if (campusLabel.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(campusLabel, style = MaterialTheme.typography.bodySmall)
                }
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
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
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
                modifier = Modifier.weight(1f).testTag("detail_edit_listing_btn"),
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
                enabled = item.listing.status != "sold",
                modifier = Modifier.weight(1f).testTag("detail_pause_resume_btn"),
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
    ListingDeleteDialog(
      title = item.listing.title,
      onDismiss = { showDeleteConfirm = false },
      onConfirm = {
        showDeleteConfirm = false
        onDeleteListing(item.listing.id)
      },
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
    ListingMarkSoldDialog(
      item = item,
      uiState = uiState,
      onDismiss = { showMarkSoldDialog = false },
      onMarkSoldWithBuyer = onMarkSoldWithBuyer,
      onMarkSoldStatusOnly = { onChangeStatus(item.listing.id, "sold") },
    )
  }
}

@Composable
private fun ListingDeleteDialog(
  title: String,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Delete Listing?") },
    text = { Text("Are you sure you want to permanently remove \"$title\" and its uploaded photos? This cannot be undone.") },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
      ) { Text("Delete") }
    },
    dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun ListingMarkSoldDialog(
  item: MarketplaceListing,
  uiState: CampusLoopUiState,
  onDismiss: () -> Unit,
  onMarkSoldWithBuyer: (MarketplaceListing, String, Double) -> Unit,
  onMarkSoldStatusOnly: () -> Unit,
) {
  val interestedBuyers = uiState.conversations
    .filter { it.conversation.listingId == item.listing.id }
    .mapNotNull { thread -> thread.peerProfile?.let { it to thread.conversation.buyerId } }
  var selectedBuyerId by remember { mutableStateOf(interestedBuyers.firstOrNull()?.second ?: "") }
  var agreedPriceText by remember { mutableStateOf(item.listing.sellingPrice.toInt().toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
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
          onDismiss()
          if (selectedBuyerId.isNotBlank()) {
            onMarkSoldWithBuyer(item, selectedBuyerId, agreedPriceText.toDoubleOrNull() ?: item.listing.sellingPrice)
          } else {
            onMarkSoldStatusOnly()
          }
        },
      ) { Text("Confirm Sold") }
    },
    dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
