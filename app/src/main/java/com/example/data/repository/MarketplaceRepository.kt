package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.model.AdminDashboardStats
import com.example.data.model.AuctionDto
import com.example.data.model.CampusGroupDto
import com.example.data.model.CampusPresets
import com.example.data.model.Category
import com.example.data.model.ChatMessageDto
import com.example.data.model.ChatMessageInsertDto
import com.example.data.model.ConversationDto
import com.example.data.model.ConversationInsertDto
import com.example.data.model.ConversationThread
import com.example.data.model.ListingDto
import com.example.data.model.ListingImageDto
import com.example.data.model.ListingImageInsertDto
import com.example.data.model.ListingInsertDto
import com.example.data.model.ListingSortOption
import com.example.data.model.MarketplaceFilter
import com.example.data.model.MarketplaceListing
import com.example.data.model.NotificationDto
import com.example.data.model.ReportDto
import com.example.data.model.ReportInsertDto
import com.example.data.model.ReviewDto
import com.example.data.model.ReviewInsertDto
import com.example.data.model.ReviewWithAuthor
import com.example.data.model.SellMediaSlot
import com.example.data.model.StudentProfile
import com.example.data.model.TransactionDto
import com.example.data.model.TransactionInsertDto
import com.example.data.model.UserBlockDto
import com.example.data.model.WishlistDto
import com.example.data.remote.ImageUploadHelper
import com.example.data.remote.SupabaseClientProvider
import com.example.data.remote.SupabaseConfig
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
private data class ListingStatusPatch(val status: String)

@Serializable
private data class ListingEditPatch(
  val title: String,
  val brand: String = "",
  val description: String,
  @SerialName("college_id") val collegeId: String? = null,
  @SerialName("college_name") val collegeName: String,
  @SerialName("campus_name") val campusName: String = "",
  @SerialName("category_id") val categoryId: String? = null,
  @SerialName("category_name") val categoryName: String,
  @SerialName("selling_price") val sellingPrice: Double,
  @SerialName("original_price") val originalPrice: Double? = null,
  val condition: String,
  @SerialName("is_negotiable") val isNegotiable: Boolean,
  @SerialName("meetup_location") val meetupLocation: String,
  @SerialName("contact_preference") val contactPreference: String,
  @SerialName("academic_tag") val academicTag: String,
  val status: String,
)

@Serializable
private data class ImageSortOrderPatch(
  @SerialName("sort_order") val sortOrder: Int,
)

@Serializable
private data class BlockPatch(
  @SerialName("is_blocked") val isBlocked: Boolean,
  @SerialName("blocked_by") val blockedBy: String? = null,
)

@Serializable
private data class ReadPatch(@SerialName("is_read") val isRead: Boolean = true)

@Serializable
private data class MessageEditPatch(
  val body: String,
  @SerialName("edited_at") val editedAt: String,
)

@Serializable
private data class MessageSoftDeletePatch(
  val body: String = "This message was deleted",
  @SerialName("is_deleted") val isDeleted: Boolean = true,
)

@Serializable
private data class SuspendPatch(@SerialName("is_suspended") val isSuspended: Boolean)

@Serializable
private data class ReportResolutionPatch(
  val status: String,
  @SerialName("admin_note") val adminNote: String,
)

@Serializable
private data class CategoryInsertDto(
  val name: String,
  val slug: String,
  @SerialName("icon_key") val iconKey: String,
  @SerialName("sort_order") val sortOrder: Int,
)

class MarketplaceRepository {
  private val client
    get() = SupabaseClientProvider.client

  private val isConfigured: Boolean
    get() = SupabaseConfig.isConfigured

  suspend fun fetchCategories(): List<Category> {
    if (!isConfigured) return CampusPresets.defaultCategories
    return runCatching {
      client.from("categories")
        .select {
          filter { eq("is_active", true) }
          order("sort_order", Order.ASCENDING)
        }
        .decodeList<Category>()
        .ifEmpty { CampusPresets.defaultCategories }
    }.getOrDefault(CampusPresets.defaultCategories)
  }

  suspend fun fetchMarketplaceFeed(
    filter: MarketplaceFilter,
    currentUserId: String?,
  ): Result<List<MarketplaceListing>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()

    val rawListings = client.from("listings")
      .select {
        filter {
          if (filter.availableOnly) eq("status", "active")
          filter.categoryName?.let { eq("category_name", it) }
          filter.collegeName?.let { eq("college_name", it) }
          filter.condition?.let { eq("condition", it) }
          filter.academicTag?.let { eq("academic_tag", it) }
          filter.listingMode?.let { eq("listing_mode", it) }
          if (filter.negotiableOnly) eq("is_negotiable", true)
          filter.minPrice?.let { gte("selling_price", it) }
          filter.maxPrice?.let { lte("selling_price", it) }
        }
        when (filter.sortBy) {
          ListingSortOption.NEWEST_FIRST, ListingSortOption.RECENTLY_ADDED ->
            order("created_at", Order.DESCENDING)
          ListingSortOption.LOWEST_PRICE -> order("selling_price", Order.ASCENDING)
          ListingSortOption.HIGHEST_PRICE -> order("selling_price", Order.DESCENDING)
        }
        limit(120)
      }
      .decodeList<ListingDto>()

    val searched = if (filter.query.isBlank()) rawListings else {
      val q = filter.query.trim().lowercase()
      rawListings.filter {
        it.title.lowercase().contains(q) ||
          it.brand.lowercase().contains(q) ||
          it.description.lowercase().contains(q) ||
          it.categoryName.lowercase().contains(q) ||
          it.collegeName.lowercase().contains(q) ||
          it.campusName.lowercase().contains(q) ||
          it.academicTag.lowercase().contains(q)
      }
    }

    hydrateListings(searched, currentUserId)
  }

  suspend fun fetchUserListings(sellerId: String, currentUserId: String?): Result<List<MarketplaceListing>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    val raw = client.from("listings")
      .select {
        filter { eq("seller_id", sellerId) }
        order("created_at", Order.DESCENDING)
      }
      .decodeList<ListingDto>()
    hydrateListings(raw, currentUserId)
  }

  suspend fun fetchListingById(listingId: String, currentUserId: String?): Result<MarketplaceListing?> = runCatching {
    if (!isConfigured) return@runCatching null
    val dto = client.from("listings")
      .select { filter { eq("id", listingId) } }
      .decodeSingleOrNull<ListingDto>() ?: return@runCatching null
    hydrateListings(listOf(dto), currentUserId).firstOrNull()
  }

  suspend fun incrementViewCount(listingId: String) {
    if (!isConfigured) return
    runCatching {
      client.postgrest.rpc("increment_listing_views", buildJsonObject { put("p_listing_id", listingId) })
    }
  }

  suspend fun createListing(
    context: Context,
    sellerProfile: StudentProfile,
    title: String,
    brand: String,
    description: String,
    collegeId: String?,
    collegeName: String,
    campusName: String,
    categoryId: String?,
    categoryName: String,
    sellingPrice: Double,
    originalPrice: Double?,
    condition: String,
    isNegotiable: Boolean,
    meetupLocation: String,
    contactPreference: String,
    academicTag: String,
    mediaSlots: List<SellMediaSlot>,
    publishImmediately: Boolean,
    onUploadProgress: (completed: Int, total: Int, statusText: String) -> Unit = { _, _, _ -> },
  ): Result<MarketplaceListing> = runCatching {
    require(isConfigured) { "Configure SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets first." }
    val resolvedCatId = categoryId?.takeIf { it.isNotBlank() && !it.startsWith("cat-") }
    val resolvedCollegeId = (collegeId ?: sellerProfile.collegeId)?.takeIf { it.isNotBlank() && !it.startsWith("col-") }
    val resolvedCollegeName = collegeName.trim().ifBlank { sellerProfile.collegeName }
    val inserted = client.from("listings")
      .insert(
        ListingInsertDto(
          sellerId = sellerProfile.id,
          collegeId = resolvedCollegeId,
          collegeName = resolvedCollegeName,
          campusName = campusName.trim(),
          categoryId = resolvedCatId,
          categoryName = categoryName,
          title = title.trim(),
          brand = brand.trim(),
          description = description.trim(),
          sellingPrice = sellingPrice,
          originalPrice = originalPrice,
          condition = condition,
          isNegotiable = isNegotiable,
          meetupLocation = meetupLocation.trim(),
          contactPreference = contactPreference,
          academicTag = academicTag,
          status = if (publishImmediately) "active" else "draft",
        )
      ) { select() }
      .decodeSingle<ListingDto>()

    val localUrisWithOrder = mediaSlots.mapIndexedNotNull { idx, slot ->
      (slot as? SellMediaSlot.Local)?.let { idx to Uri.parse(it.uriString) }
    }
    val uploadedImages = uploadImagesWithOrder(
      context = context,
      sellerId = sellerProfile.id,
      listingId = inserted.id,
      orderedUris = localUrisWithOrder,
      onUploadProgress = onUploadProgress,
    )
    MarketplaceListing(listing = inserted, images = uploadedImages, seller = sellerProfile, isWishlisted = false)
  }

  private fun resolveImageContentType(mimeType: String): ContentType = when (mimeType.lowercase()) {
    "image/png" -> ContentType.Image.PNG
    "image/webp" -> ContentType("image", "webp")
    else -> ContentType.Image.JPEG
  }

  private suspend fun uploadImagesWithOrder(
    context: Context,
    sellerId: String,
    listingId: String,
    orderedUris: List<Pair<Int, Uri>>,
    onUploadProgress: (completed: Int, total: Int, statusText: String) -> Unit = { _, _, _ -> },
  ): List<ListingImageDto> {
    if (orderedUris.isEmpty()) return emptyList()
    val uploaded = mutableListOf<ListingImageDto>()
    val bucket = client.storage.from("listing-images")
    val total = orderedUris.size
    orderedUris.forEachIndexed { uploadIdx, (sortOrder, uri) ->
      onUploadProgress(uploadIdx, total, "Preparing & uploading photo ${uploadIdx + 1} of $total...")
      val payload = ImageUploadHelper.validateAndCompress(context, uri).getOrThrow()
      val storagePath = "$sellerId/$listingId/${sortOrder}_${UUID.randomUUID()}.${payload.extension}"
      bucket.upload(storagePath, payload.bytes) {
        upsert = false
        contentType = resolveImageContentType(payload.mimeType)
      }
      val url = bucket.publicUrl(storagePath)
      val savedImg = client.from("listing_images")
        .insert(
          ListingImageInsertDto(
            listingId = listingId,
            imageUrl = url,
            storagePath = storagePath,
            sortOrder = sortOrder,
          )
        ) { select() }
        .decodeSingle<ListingImageDto>()
      uploaded += savedImg
      onUploadProgress(uploadIdx + 1, total, "Uploaded photo ${uploadIdx + 1} of $total")
    }
    return uploaded
  }

  suspend fun updateListing(
    context: Context,
    sellerId: String,
    listingId: String,
    title: String,
    brand: String,
    description: String,
    collegeId: String?,
    collegeName: String,
    campusName: String,
    categoryId: String?,
    categoryName: String,
    sellingPrice: Double,
    originalPrice: Double?,
    condition: String,
    isNegotiable: Boolean,
    meetupLocation: String,
    contactPreference: String,
    academicTag: String,
    status: String,
    mediaSlots: List<SellMediaSlot>,
    removedImages: List<ListingImageDto>,
    onUploadProgress: (completed: Int, total: Int, statusText: String) -> Unit = { _, _, _ -> },
  ): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    val resolvedCatId = categoryId?.takeIf { it.isNotBlank() && !it.startsWith("cat-") }
    val resolvedCollegeId = collegeId?.takeIf { it.isNotBlank() && !it.startsWith("col-") }
    client.from("listings").update(
      ListingEditPatch(
        title = title.trim(),
        brand = brand.trim(),
        description = description.trim(),
        collegeId = resolvedCollegeId,
        collegeName = collegeName.trim(),
        campusName = campusName.trim(),
        categoryId = resolvedCatId,
        categoryName = categoryName,
        sellingPrice = sellingPrice,
        originalPrice = originalPrice,
        condition = condition,
        isNegotiable = isNegotiable,
        meetupLocation = meetupLocation.trim(),
        contactPreference = contactPreference,
        academicTag = academicTag,
        status = status,
      )
    ) { filter { eq("id", listingId) } }

    if (removedImages.isNotEmpty()) {
      val removedIds = removedImages.map { it.id }.filter(String::isNotBlank)
      if (removedIds.isNotEmpty()) {
        client.from("listing_images").delete {
          filter { isIn("id", removedIds) }
        }
      }
      val paths = removedImages.mapNotNull { it.storagePath.takeIf(String::isNotBlank) }
      if (paths.isNotEmpty()) {
        runCatching { client.storage.from("listing-images").delete(paths) }
      }
    }

    // Update cover/sort order for retained existing photos
    mediaSlots.forEachIndexed { idx, slot ->
      if (slot is SellMediaSlot.Existing && slot.image.sortOrder != idx) {
        client.from("listing_images").update(ImageSortOrderPatch(sortOrder = idx)) {
          filter { eq("id", slot.image.id) }
        }
      }
    }

    // Upload newly added/replaced local photos with their exact slot sortOrder
    val localUrisWithOrder = mediaSlots.mapIndexedNotNull { idx, slot ->
      (slot as? SellMediaSlot.Local)?.let { idx to Uri.parse(it.uriString) }
    }
    if (localUrisWithOrder.isNotEmpty()) {
      uploadImagesWithOrder(
        context = context,
        sellerId = sellerId,
        listingId = listingId,
        orderedUris = localUrisWithOrder,
        onUploadProgress = onUploadProgress,
      )
    }
  }

  suspend fun updateListingStatus(listingId: String, newStatus: String): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("listings").update(ListingStatusPatch(newStatus)) {
      filter { eq("id", listingId) }
    }
  }

  suspend fun markListingAsSold(
    listing: ListingDto,
    buyerId: String,
    agreedPrice: Double,
  ): Result<TransactionDto> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("listings").update(ListingStatusPatch("sold")) {
      filter { eq("id", listing.id) }
    }
    client.from("transactions")
      .insert(
        TransactionInsertDto(
          listingId = listing.id,
          sellerId = listing.sellerId,
          buyerId = buyerId,
          agreedPrice = agreedPrice,
          status = "completed",
        )
      ) { select() }
      .decodeSingle<TransactionDto>()
  }

  suspend fun deleteListing(listingId: String): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    val existingImages = runCatching {
      client.from("listing_images")
        .select { filter { eq("listing_id", listingId) } }
        .decodeList<ListingImageDto>()
    }.getOrDefault(emptyList())
    val paths = existingImages.mapNotNull { it.storagePath.takeIf(String::isNotBlank) }
    if (paths.isNotEmpty()) {
      runCatching { client.storage.from("listing-images").delete(paths) }
    }
    client.from("listings").delete { filter { eq("id", listingId) } }
  }

  suspend fun toggleWishlist(userId: String, listingId: String, currentlyWishlisted: Boolean): Result<Boolean> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    if (currentlyWishlisted) {
      client.from("wishlists").delete {
        filter {
          eq("user_id", userId)
          eq("listing_id", listingId)
        }
      }
      false
    } else {
      client.from("wishlists").insert(
        buildJsonObject {
          put("user_id", userId)
          put("listing_id", listingId)
        }
      )
      true
    }
  }

  suspend fun fetchWishlistedListings(userId: String): Result<List<MarketplaceListing>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    val wishlistRows = client.from("wishlists")
      .select { filter { eq("user_id", userId) } }
      .decodeList<WishlistDto>()
    if (wishlistRows.isEmpty()) return@runCatching emptyList()
    val ids = wishlistRows.map { it.listingId }
    val listings = client.from("listings")
      .select { filter { isIn("id", ids) } }
      .decodeList<ListingDto>()
    hydrateListings(listings, userId)
  }

  // --- PRIVATE PRODUCT & AUCTION CHAT + REALTIME ---

  suspend fun getOrCreateConversation(
    listing: MarketplaceListing,
    buyerId: String,
  ): Result<ConversationDto> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    require(buyerId != listing.listing.sellerId) { "You cannot contact yourself about your own listing." }
    val existing = client.from("conversations")
      .select {
        filter {
          eq("listing_id", listing.listing.id)
          eq("buyer_id", buyerId)
          eq("seller_id", listing.listing.sellerId)
        }
      }
      .decodeSingleOrNull<ConversationDto>()

    if (existing != null) return@runCatching existing

    client.from("conversations")
      .insert(
        ConversationInsertDto(
          listingId = listing.listing.id,
          conversationType = "product",
          listingTitle = listing.listing.title,
          listingPrice = listing.listing.sellingPrice,
          listingImageUrl = listing.primaryImageUrl,
          buyerId = buyerId,
          sellerId = listing.listing.sellerId,
        )
      ) { select() }
      .decodeSingle<ConversationDto>()
  }

  suspend fun getOrCreateAuctionConversation(
    auction: AuctionDto,
    primaryImageUrl: String?,
    buyerId: String,
  ): Result<ConversationDto> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    require(buyerId != auction.sellerId) { "You cannot contact yourself." }
    val existing = client.from("conversations")
      .select {
        filter {
          eq("auction_id", auction.id)
          eq("buyer_id", buyerId)
          eq("seller_id", auction.sellerId)
        }
      }
      .decodeSingleOrNull<ConversationDto>()

    if (existing != null) return@runCatching existing

    val agreed = if (auction.currentHighestBid > 0) auction.currentHighestBid else auction.startingPrice
    client.from("conversations")
      .insert(
        ConversationInsertDto(
          listingId = auction.listingId,
          auctionId = auction.id,
          conversationType = "auction",
          listingTitle = auction.title,
          listingPrice = agreed,
          listingImageUrl = primaryImageUrl,
          buyerId = buyerId,
          sellerId = auction.sellerId,
        )
      ) { select() }
      .decodeSingle<ConversationDto>()
  }

  suspend fun fetchConversations(userId: String): Result<List<ConversationThread>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    val convs = client.from("conversations")
      .select {
        filter {
          or {
            eq("buyer_id", userId)
            eq("seller_id", userId)
          }
        }
        order("last_message_at", Order.DESCENDING)
      }
      .decodeList<ConversationDto>()

    if (convs.isEmpty()) return@runCatching emptyList()
    val peerIds = convs.map { if (it.buyerId == userId) it.sellerId else it.buyerId }.distinct()
    val profiles = fetchProfilesByIds(peerIds).associateBy { it.id }

    val unreadMessages = client.from("messages")
      .select {
        filter {
          isIn("conversation_id", convs.map { it.id })
          eq("is_read", false)
          neq("sender_id", userId)
        }
      }
      .decodeList<ChatMessageDto>()
      .groupBy { it.conversationId }

    convs.map { conv ->
      val peerId = if (conv.buyerId == userId) conv.sellerId else conv.buyerId
      ConversationThread(
        conversation = conv,
        peerProfile = profiles[peerId],
        unreadCount = unreadMessages[conv.id]?.size ?: 0,
      )
    }
  }

  suspend fun fetchMessages(conversationId: String): Result<List<ChatMessageDto>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    client.from("messages")
      .select {
        filter { eq("conversation_id", conversationId) }
        order("created_at", Order.ASCENDING)
      }
      .decodeList<ChatMessageDto>()
  }

  suspend fun sendMessage(
    context: Context,
    conversationId: String,
    senderId: String,
    body: String,
    imageUri: Uri? = null,
    offerAmount: Double? = null,
    replyToId: String? = null,
    replyPreview: String? = null,
  ): Result<ChatMessageDto> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    val imageUrl = imageUri?.let { uri -> uploadChatImage(context, senderId, uri).getOrThrow() }
    client.from("messages")
      .insert(
        ChatMessageInsertDto(
          conversationId = conversationId,
          senderId = senderId,
          body = body.trim(),
          imageUrl = imageUrl,
          offerAmount = offerAmount,
          replyToId = replyToId,
          replyPreview = replyPreview,
        )
      ) {
        select()
      }
      .decodeSingle<ChatMessageDto>()
  }

  suspend fun editPrivateMessage(messageId: String, newBody: String): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("messages").update(
      MessageEditPatch(body = newBody.trim(), editedAt = Instant.now().toString())
    ) { filter { eq("id", messageId) } }
  }

  suspend fun softDeletePrivateMessage(messageId: String): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("messages").update(MessageSoftDeletePatch()) {
      filter { eq("id", messageId) }
    }
  }

  private suspend fun uploadChatImage(context: Context, userId: String, uri: Uri): Result<String> = runCatching {
    val payload = ImageUploadHelper.validateAndCompress(context, uri).getOrThrow()
    val path = "$userId/chat_${UUID.randomUUID()}.${payload.extension}"
    val bucket = client.storage.from("chat-media")
    bucket.upload(path, payload.bytes) {
      upsert = false
      contentType = ContentType.Image.JPEG
    }
    bucket.publicUrl(path)
  }

  suspend fun markMessagesAsRead(conversationId: String, currentUserId: String) {
    if (!isConfigured) return
    runCatching {
      client.from("messages").update(ReadPatch(true)) {
        filter {
          eq("conversation_id", conversationId)
          neq("sender_id", currentUserId)
          eq("is_read", false)
        }
      }
    }
  }

  suspend fun toggleBlockConversation(conversationId: String, userId: String, peerId: String?, block: Boolean): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("conversations").update(
      BlockPatch(isBlocked = block, blockedBy = if (block) userId else null)
    ) { filter { eq("id", conversationId) } }
    if (peerId != null && peerId != userId) {
      toggleUserBlock(userId, peerId, block)
    }
  }

  suspend fun fetchBlockedUserIds(userId: String): Set<String> {
    if (!isConfigured) return emptySet()
    return runCatching {
      client.from("user_blocks")
        .select { filter { eq("blocker_id", userId) } }
        .decodeList<UserBlockDto>()
        .map { it.blockedId }
        .toSet()
    }.getOrDefault(emptySet())
  }

  suspend fun toggleUserBlock(blockerId: String, blockedId: String, block: Boolean): Result<Boolean> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    require(blockerId != blockedId) { "Cannot block yourself." }
    if (block) {
      client.from("user_blocks").upsert(
        buildJsonObject {
          put("blocker_id", blockerId)
          put("blocked_id", blockedId)
        }
      )
      true
    } else {
      client.from("user_blocks").delete {
        filter {
          eq("blocker_id", blockerId)
          eq("blocked_id", blockedId)
        }
      }
      false
    }
  }

  fun observeIncomingMessages(conversationId: String): Flow<ChatMessageDto> = flow {
    if (!isConfigured) return@flow
    val channel = client.channel("chat_${conversationId}_${System.currentTimeMillis()}")
    val changes = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
      table = "messages"
    }
    try {
      client.realtime.connect()
      channel.subscribe()
      changes.collect { action ->
        val msg = runCatching { action.decodeRecord<ChatMessageDto>() }.getOrNull()
        if (msg != null && msg.conversationId == conversationId) emit(msg)
      }
    } catch (_: Exception) {
    } finally {
      runCatching { channel.unsubscribe() }
    }
  }

  fun observeNotificationsRealtime(userId: String): Flow<NotificationDto> = flow {
    if (!isConfigured) return@flow
    val channel = client.channel("notifs_${userId}")
    val changes = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
      table = "notifications"
    }
    try {
      client.realtime.connect()
      channel.subscribe()
      changes.collect { action ->
        val notif = runCatching { action.decodeRecord<NotificationDto>() }.getOrNull()
        if (notif != null && notif.userId == userId) emit(notif)
      }
    } catch (_: Exception) {
    } finally {
      runCatching { channel.unsubscribe() }
    }
  }

  // --- REVIEWS & TRANSACTIONS ---

  suspend fun fetchUserReviews(userId: String): Result<List<ReviewWithAuthor>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    val reviews = client.from("reviews")
      .select {
        filter { eq("reviewee_id", userId) }
        order("created_at", Order.DESCENDING)
      }
      .decodeList<ReviewDto>()
    if (reviews.isEmpty()) return@runCatching emptyList()
    val authors = fetchProfilesByIds(reviews.map { it.reviewerId }.distinct()).associateBy { it.id }
    reviews.map { r ->
      val p = authors[r.reviewerId]
      ReviewWithAuthor(
        review = r,
        reviewerName = p?.fullName ?: "Campus Student",
        reviewerAvatar = p?.avatarUrl,
        reviewerVerified = p?.isVerified ?: false,
      )
    }
  }

  suspend fun fetchEligibleTransactionsForReview(userId: String): Result<List<TransactionDto>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    val txns = client.from("transactions")
      .select {
        filter {
          eq("status", "completed")
          or {
            eq("buyer_id", userId)
            eq("seller_id", userId)
          }
        }
        order("completed_at", Order.DESCENDING)
      }
      .decodeList<TransactionDto>()

    val mySubmitted = client.from("reviews")
      .select { filter { eq("reviewer_id", userId) } }
      .decodeList<ReviewDto>()
      .map { it.transactionId }
      .toSet()

    txns.filter { it.id !in mySubmitted }
  }

  suspend fun submitReview(
    transactionId: String,
    reviewerId: String,
    revieweeId: String,
    rating: Int,
    comment: String,
  ): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    require(reviewerId != revieweeId) { "You cannot review yourself." }
    client.from("reviews").insert(
      ReviewInsertDto(
        transactionId = transactionId,
        reviewerId = reviewerId,
        revieweeId = revieweeId,
        rating = rating.coerceIn(1, 5),
        comment = comment.trim(),
      )
    )
  }

  // --- NOTIFICATIONS & REPORTS ---

  suspend fun fetchNotifications(userId: String): Result<List<NotificationDto>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    client.from("notifications")
      .select {
        filter { eq("user_id", userId) }
        order("created_at", Order.DESCENDING)
        limit(80)
      }
      .decodeList<NotificationDto>()
  }

  suspend fun markNotificationRead(notificationId: String) {
    if (!isConfigured) return
    runCatching {
      client.from("notifications").update(ReadPatch(true)) {
        filter { eq("id", notificationId) }
      }
    }
  }

  suspend fun markAllNotificationsRead(userId: String) {
    if (!isConfigured) return
    runCatching {
      client.from("notifications").update(ReadPatch(true)) {
        filter {
          eq("user_id", userId)
          eq("is_read", false)
        }
      }
    }
  }

  suspend fun submitReport(
    reporterId: String,
    targetType: String,
    targetListingId: String? = null,
    targetUserId: String? = null,
    targetReferenceId: String? = null,
    reason: String,
    details: String,
  ): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("reports").insert(
      ReportInsertDto(
        reporterId = reporterId,
        targetType = targetType,
        targetListingId = targetListingId,
        targetUserId = targetUserId,
        targetReferenceId = targetReferenceId,
        reason = reason.trim(),
        details = details.trim(),
      )
    )
  }

  // --- ADMIN DASHBOARD ---

  suspend fun fetchAdminOverview(): Result<Triple<AdminDashboardStats, List<ReportDto>, List<StudentProfile>>> = runCatching {
    if (!isConfigured) return@runCatching Triple(AdminDashboardStats(), emptyList(), emptyList())
    val students = client.from("profiles").select().decodeList<StudentProfile>()
    val listings = client.from("listings").select().decodeList<ListingDto>()
    val reports = client.from("reports")
      .select { order("created_at", Order.DESCENDING) }
      .decodeList<ReportDto>()
    val txns = client.from("transactions").select().decodeList<TransactionDto>()
    val auctions = runCatching { client.from("auctions").select().decodeList<AuctionDto>() }.getOrDefault(emptyList())
    val groups = runCatching { client.from("groups").select().decodeList<CampusGroupDto>() }.getOrDefault(emptyList())

    val stats = AdminDashboardStats(
      totalStudents = students.size,
      verifiedStudents = students.count { it.isVerified },
      totalListings = listings.size,
      activeListings = listings.count { it.status == "active" },
      soldListings = listings.count { it.status == "sold" },
      liveAuctions = auctions.count { it.status == "live" },
      totalGroups = groups.size,
      openReports = reports.count { it.status == "open" },
      totalTransactions = txns.size,
    )
    Triple(stats, reports, students)
  }

  suspend fun fetchAllListingsForAdmin(): Result<List<MarketplaceListing>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    val raw = client.from("listings")
      .select { order("created_at", Order.DESCENDING) }
      .decodeList<ListingDto>()
    hydrateListings(raw, null)
  }

  suspend fun adminRemoveListing(listingId: String): Result<Unit> =
    updateListingStatus(listingId, "removed")

  suspend fun adminToggleUserSuspension(userId: String, suspend: Boolean): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("profiles").update(SuspendPatch(suspend)) {
      filter { eq("id", userId) }
    }
  }

  suspend fun adminResolveReport(reportId: String, status: String, note: String): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("reports").update(ReportResolutionPatch(status = status, adminNote = note.trim())) {
      filter { eq("id", reportId) }
    }
  }

  suspend fun adminAddCategory(name: String, iconKey: String, sortOrder: Int): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    val slug = name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
    require(slug.length >= 2) { "Enter a valid category name." }
    client.from("categories").insert(
      CategoryInsertDto(name = name.trim(), slug = slug, iconKey = iconKey, sortOrder = sortOrder)
    )
  }

  // --- HYDRATION HELPERS ---

  private suspend fun hydrateListings(
    raw: List<ListingDto>,
    currentUserId: String?,
  ): List<MarketplaceListing> {
    if (raw.isEmpty()) return emptyList()
    val listingIds = raw.map { it.id }
    val sellerIds = raw.map { it.sellerId }.distinct()

    val imagesByListing = client.from("listing_images")
      .select { filter { isIn("listing_id", listingIds) } }
      .decodeList<ListingImageDto>()
      .groupBy { it.listingId }

    val sellersById = fetchProfilesByIds(sellerIds).associateBy { it.id }

    val wishlistedIds = if (currentUserId != null) {
      client.from("wishlists")
        .select { filter { eq("user_id", currentUserId) } }
        .decodeList<WishlistDto>()
        .map { it.listingId }
        .toSet()
    } else emptySet()

    return raw.map { dto ->
      MarketplaceListing(
        listing = dto,
        images = imagesByListing[dto.id].orEmpty(),
        seller = sellersById[dto.sellerId],
        isWishlisted = dto.id in wishlistedIds,
      )
    }
  }

  suspend fun fetchProfilesByIds(ids: List<String>): List<StudentProfile> {
    if (ids.isEmpty()) return emptyList()
    return runCatching {
      client.from("profiles")
        .select { filter { isIn("id", ids) } }
        .decodeList<StudentProfile>()
    }.getOrDefault(emptyList())
  }
}
