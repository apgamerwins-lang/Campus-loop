package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.model.AuctionBidDto
import com.example.data.model.AuctionBidWithBidder
import com.example.data.model.AuctionDto
import com.example.data.model.AuctionImageDto
import com.example.data.model.AuctionImageInsertDto
import com.example.data.model.AuctionInsertDto
import com.example.data.model.AuctionItem
import com.example.data.model.CampusChatMemberDto
import com.example.data.model.CampusChatMessageDto
import com.example.data.model.CampusChatMessageInsertDto
import com.example.data.model.CampusChatMessageItem
import com.example.data.model.CampusChatRoomDto
import com.example.data.model.CampusChatRoomSummary
import com.example.data.model.CampusGroupDto
import com.example.data.model.CampusGroupInsertDto
import com.example.data.model.CampusGroupSummary
import com.example.data.model.GroupMemberDto
import com.example.data.model.GroupMemberItem
import com.example.data.model.GroupMessageDto
import com.example.data.model.GroupMessageInsertDto
import com.example.data.model.GroupMessageItem
import com.example.data.model.ListingImageDto
import com.example.data.model.MarketplaceListing
import com.example.data.model.StudentProfile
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
private data class CampusMsgEditPatch(
  val body: String,
  @SerialName("is_edited") val isEdited: Boolean = true,
  @SerialName("updated_at") val updatedAt: String,
)

@Serializable
private data class CampusMsgDeletePatch(
  val body: String = "This message was deleted",
  @SerialName("is_deleted") val isDeleted: Boolean = true,
  @SerialName("updated_at") val updatedAt: String,
)

@Serializable
private data class GroupMemberPatch(
  val role: String? = null,
  val status: String? = null,
)

@Serializable
private data class GroupMsgDeletePatch(
  val body: String = "This message was deleted",
  @SerialName("is_deleted") val isDeleted: Boolean = true,
  @SerialName("updated_at") val updatedAt: String,
)

@Serializable
private data class GroupMsgEditPatch(
  val body: String,
  @SerialName("is_edited") val isEdited: Boolean = true,
  @SerialName("updated_at") val updatedAt: String,
)

@Serializable
private data class ListingAuctionLinkPatch(
  @SerialName("listing_mode") val listingMode: String = "auction",
  @SerialName("auction_id") val auctionId: String,
)

class CommunityAndAuctionRepository {
  private val client
    get() = SupabaseClientProvider.client

  private val isConfigured: Boolean
    get() = SupabaseConfig.isConfigured

  // ==========================================================================
  // PART 1 — CAMPUS CHAT (College-Exclusive Public Rooms)
  // ==========================================================================

  suspend fun ensureAndFetchCampusRooms(
    profile: StudentProfile,
  ): Result<List<CampusChatRoomSummary>> = runCatching {
    if (!isConfigured || profile.collegeName.isBlank()) return@runCatching emptyList()

    val rooms = client.postgrest.rpc(
      "ensure_college_chat_rooms",
      buildJsonObject {
        put("p_college_name", profile.collegeName)
        profile.collegeId?.takeIf { it.isNotBlank() && !it.startsWith("col-") }?.let {
          put("p_college_id", it)
        }
      },
    ).decodeList<CampusChatRoomDto>()

    if (rooms.isEmpty()) return@runCatching emptyList()

    val memberships = runCatching {
      client.from("campus_chat_members")
        .select {
          filter {
            eq("user_id", profile.id)
            isIn("room_id", rooms.map { it.id })
          }
        }
        .decodeList<CampusChatMemberDto>()
        .associateBy { it.roomId }
    }.getOrDefault(emptyMap())

    val onlineCollegePeers = runCatching {
      client.from("profiles")
        .select { filter { eq("college_name", profile.collegeName) } }
        .decodeList<StudentProfile>()
        .count { it.isOnline }
    }.getOrDefault(1)

    val recentMsgs = runCatching {
      client.from("campus_chat_messages")
        .select {
          filter { isIn("room_id", rooms.map { it.id }) }
          order("created_at", Order.DESCENDING)
          limit(120)
        }
        .decodeList<CampusChatMessageDto>()
    }.getOrDefault(emptyList())

    rooms.sortedBy { it.sortOrder }.map { room ->
      val lastRead = memberships[room.id]?.lastReadAt
      val unread = recentMsgs.count { msg ->
        msg.roomId == room.id &&
          msg.senderId != profile.id &&
          !msg.isDeleted &&
          (lastRead == null || msg.createdAt > lastRead)
      }
      CampusChatRoomSummary(
        room = room,
        unreadCount = unread,
        onlineCount = onlineCollegePeers.coerceAtLeast(1),
      )
    }
  }

  suspend fun fetchCampusRoomMessages(roomId: String): Result<List<CampusChatMessageItem>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    val raw = client.from("campus_chat_messages")
      .select {
        filter { eq("room_id", roomId) }
        order("created_at", Order.ASCENDING)
        limit(150)
      }
      .decodeList<CampusChatMessageDto>()
    hydrateCampusMessages(raw)
  }

  suspend fun hydrateCampusMessages(raw: List<CampusChatMessageDto>): List<CampusChatMessageItem> {
    if (raw.isEmpty()) return emptyList()
    val senders = fetchProfilesByIds(raw.map { it.senderId }.distinct()).associateBy { it.id }
    return raw.map { CampusChatMessageItem(message = it, sender = senders[it.senderId]) }
  }

  suspend fun sendCampusMessage(
    roomId: String,
    senderId: String,
    body: String,
    replyToId: String? = null,
    replyPreview: String? = null,
  ): Result<CampusChatMessageDto> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("campus_chat_messages")
      .insert(
        CampusChatMessageInsertDto(
          roomId = roomId,
          senderId = senderId,
          body = body.trim(),
          replyToId = replyToId,
          replyPreview = replyPreview?.take(90),
        )
      ) { select() }
      .decodeSingle<CampusChatMessageDto>()
  }

  suspend fun editCampusMessage(messageId: String, newBody: String): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("campus_chat_messages").update(
      CampusMsgEditPatch(body = newBody.trim(), updatedAt = Instant.now().toString())
    ) { filter { eq("id", messageId) } }
  }

  suspend fun softDeleteCampusMessage(messageId: String): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("campus_chat_messages").update(
      CampusMsgDeletePatch(updatedAt = Instant.now().toString())
    ) { filter { eq("id", messageId) } }
  }

  suspend fun markCampusRoomRead(roomId: String, userId: String) {
    if (!isConfigured) return
    runCatching {
      client.from("campus_chat_members").upsert(
        buildJsonObject {
          put("room_id", roomId)
          put("user_id", userId)
          put("last_read_at", Instant.now().toString())
        }
      )
    }
  }

  fun observeCampusRoomMessages(roomId: String): Flow<CampusChatMessageDto> = flow {
    if (!isConfigured) return@flow
    val channel = client.channel("campus_room_${roomId}_${System.currentTimeMillis()}")
    val changes = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
      table = "campus_chat_messages"
    }
    try {
      client.realtime.connect()
      channel.subscribe()
      changes.collect { action ->
        val msg = runCatching { action.decodeRecord<CampusChatMessageDto>() }.getOrNull()
        if (msg != null && msg.roomId == roomId) emit(msg)
      }
    } catch (_: Exception) {
    } finally {
      runCatching { channel.unsubscribe() }
    }
  }

  // ==========================================================================
  // PART 2 — STUDENT GROUPS
  // ==========================================================================

  suspend fun fetchGroups(userId: String): Result<List<CampusGroupSummary>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    val groups = client.from("groups")
      .select { order("last_message_at", Order.DESCENDING) }
      .decodeList<CampusGroupDto>()

    val myMemberships = client.from("group_members")
      .select { filter { eq("user_id", userId) } }
      .decodeList<GroupMemberDto>()
      .associateBy { it.groupId }

    val joinedIds = myMemberships.values.filter { it.status == "active" }.map { it.groupId }
    val recentMsgs = if (joinedIds.isEmpty()) emptyList() else {
      runCatching {
        client.from("group_messages")
          .select {
            filter { isIn("group_id", joinedIds) }
            order("created_at", Order.DESCENDING)
            limit(120)
          }
          .decodeList<GroupMessageDto>()
      }.getOrDefault(emptyList())
    }

    groups.map { g ->
      val m = myMemberships[g.id]
      val unread = if (m?.status == "active") {
        recentMsgs.count { msg ->
          msg.groupId == g.id && msg.senderId != userId && !msg.isDeleted && msg.createdAt > m.lastReadAt
        }
      } else 0
      CampusGroupSummary(group = g, myMembership = m, unreadCount = unread)
    }
  }

  suspend fun createGroup(
    context: Context,
    creator: StudentProfile,
    name: String,
    description: String,
    category: String,
    isPrivate: Boolean,
    avatarUri: Uri?,
  ): Result<CampusGroupDto> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    val avatarUrl = avatarUri?.let { uri ->
      uploadGroupImage(context, creator.id, uri).getOrThrow()
    }
    client.from("groups")
      .insert(
        CampusGroupInsertDto(
          name = name.trim(),
          description = description.trim(),
          category = category,
          avatarUrl = avatarUrl,
          collegeId = creator.collegeId?.takeIf { it.isNotBlank() && !it.startsWith("col-") },
          collegeName = creator.collegeName,
          isPrivate = isPrivate,
          createdBy = creator.id,
        )
      ) { select() }
      .decodeSingle<CampusGroupDto>()
  }

  suspend fun joinOrRequestGroup(group: CampusGroupDto, userId: String): Result<String> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    val targetStatus = if (group.isPrivate) "pending" else "active"
    client.from("group_members").upsert(
      buildJsonObject {
        put("group_id", group.id)
        put("user_id", userId)
        put("role", "member")
        put("status", targetStatus)
      }
    )
    targetStatus
  }

  suspend fun respondToGroupInvite(groupId: String, userId: String, accept: Boolean): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    if (accept) {
      client.from("group_members").update(GroupMemberPatch(status = "active")) {
        filter {
          eq("group_id", groupId)
          eq("user_id", userId)
        }
      }
    } else {
      leaveGroup(groupId, userId).getOrThrow()
    }
  }

  suspend fun leaveGroup(groupId: String, userId: String): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("group_members").delete {
      filter {
        eq("group_id", groupId)
        eq("user_id", userId)
      }
    }
  }

  suspend fun fetchGroupMembers(groupId: String): Result<List<GroupMemberItem>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    val members = client.from("group_members")
      .select {
        filter { eq("group_id", groupId) }
        order("joined_at", Order.ASCENDING)
      }
      .decodeList<GroupMemberDto>()
    val profiles = fetchProfilesByIds(members.map { it.userId }.distinct()).associateBy { it.id }
    members.map { GroupMemberItem(membership = it, profile = profiles[it.userId]) }
  }

  suspend fun updateGroupMember(
    groupId: String,
    targetUserId: String,
    newStatus: String? = null,
    newRole: String? = null,
  ): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("group_members").update(GroupMemberPatch(role = newRole, status = newStatus)) {
      filter {
        eq("group_id", groupId)
        eq("user_id", targetUserId)
      }
    }
  }

  suspend fun searchCollegeStudentsForInvite(collegeName: String, query: String): Result<List<StudentProfile>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    val list = client.from("profiles")
      .select {
        if (collegeName.isNotBlank()) filter { eq("college_name", collegeName) }
        limit(40)
      }
      .decodeList<StudentProfile>()
    if (query.isBlank()) list else {
      val q = query.trim().lowercase()
      list.filter { it.fullName.lowercase().contains(q) || it.branch.lowercase().contains(q) }
    }
  }

  suspend fun inviteStudentToGroup(groupId: String, targetUserId: String): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("group_members").upsert(
      buildJsonObject {
        put("group_id", groupId)
        put("user_id", targetUserId)
        put("role", "member")
        put("status", "invited")
      }
    )
  }

  suspend fun fetchGroupMessages(groupId: String): Result<List<GroupMessageItem>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    val raw = client.from("group_messages")
      .select {
        filter { eq("group_id", groupId) }
        order("created_at", Order.ASCENDING)
        limit(150)
      }
      .decodeList<GroupMessageDto>()
    hydrateGroupMessages(raw)
  }

  suspend fun hydrateGroupMessages(raw: List<GroupMessageDto>): List<GroupMessageItem> {
    if (raw.isEmpty()) return emptyList()
    val senders = fetchProfilesByIds(raw.map { it.senderId }.distinct()).associateBy { it.id }
    return raw.map { GroupMessageItem(message = it, sender = senders[it.senderId]) }
  }

  suspend fun sendGroupMessage(
    context: Context,
    groupId: String,
    senderId: String,
    messageType: String,
    body: String,
    sharedListing: MarketplaceListing? = null,
    imageUri: Uri? = null,
    replyToId: String? = null,
    replyPreview: String? = null,
  ): Result<GroupMessageDto> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    val imageUrl = imageUri?.let { uri -> uploadGroupImage(context, senderId, uri).getOrThrow() }
    client.from("group_messages")
      .insert(
        GroupMessageInsertDto(
          groupId = groupId,
          senderId = senderId,
          messageType = messageType,
          body = body.trim(),
          sharedListingId = sharedListing?.listing?.id,
          sharedListingTitle = sharedListing?.listing?.title,
          sharedListingPrice = sharedListing?.listing?.sellingPrice,
          sharedListingImageUrl = sharedListing?.primaryImageUrl,
          imageUrl = imageUrl,
          replyToId = replyToId,
          replyPreview = replyPreview?.take(90),
        )
      ) { select() }
      .decodeSingle<GroupMessageDto>()
  }

  suspend fun editGroupMessage(messageId: String, newBody: String): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("group_messages").update(
      GroupMsgEditPatch(body = newBody.trim(), updatedAt = Instant.now().toString())
    ) { filter { eq("id", messageId) } }
  }

  suspend fun softDeleteGroupMessage(messageId: String): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.from("group_messages").update(
      GroupMsgDeletePatch(updatedAt = Instant.now().toString())
    ) { filter { eq("id", messageId) } }
  }

  suspend fun markGroupRead(groupId: String, userId: String) {
    if (!isConfigured) return
    runCatching {
      client.from("group_members").update(
        buildJsonObject { put("last_read_at", Instant.now().toString()) }
      ) {
        filter {
          eq("group_id", groupId)
          eq("user_id", userId)
        }
      }
    }
  }

  fun observeGroupMessages(groupId: String): Flow<GroupMessageDto> = flow {
    if (!isConfigured) return@flow
    val channel = client.channel("group_${groupId}_${System.currentTimeMillis()}")
    val changes = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
      table = "group_messages"
    }
    try {
      client.realtime.connect()
      channel.subscribe()
      changes.collect { action ->
        val msg = runCatching { action.decodeRecord<GroupMessageDto>() }.getOrNull()
        if (msg != null && msg.groupId == groupId) emit(msg)
      }
    } catch (_: Exception) {
    } finally {
      runCatching { channel.unsubscribe() }
    }
  }

  private suspend fun uploadGroupImage(context: Context, userId: String, uri: Uri): Result<String> = runCatching {
    val payload = ImageUploadHelper.validateAndCompress(context, uri).getOrThrow()
    val path = "$userId/grp_${UUID.randomUUID()}.${payload.extension}"
    val bucket = client.storage.from("group-images")
    bucket.upload(path, payload.bytes) {
      upsert = false
      contentType = ContentType.Image.JPEG
    }
    bucket.publicUrl(path)
  }

  // ==========================================================================
  // PART 3 — AUCTION CENTRE (Atomic Bids + Server-Determined Winners)
  // ==========================================================================

  suspend fun finalizeDueAuctions() {
    if (!isConfigured) return
    runCatching { client.postgrest.rpc("finalize_due_auctions") }
  }

  suspend fun fetchAuctions(
    collegeName: String? = null,
    categoryFilter: String? = null,
    statusFilter: String? = null,
  ): Result<List<AuctionItem>> = runCatching {
    if (!isConfigured) return@runCatching emptyList()
    finalizeDueAuctions()

    val raw = client.from("auctions")
      .select {
        filter {
          if (!collegeName.isNullOrBlank()) eq("college_name", collegeName)
          if (!categoryFilter.isNullOrBlank()) eq("category_name", categoryFilter)
          if (!statusFilter.isNullOrBlank()) eq("status", statusFilter)
        }
        order("end_time", Order.ASCENDING)
        limit(100)
      }
      .decodeList<AuctionDto>()

    hydrateAuctions(raw)
  }

  suspend fun fetchAuctionDetail(auctionId: String): Result<Pair<AuctionItem?, List<AuctionBidWithBidder>>> = runCatching {
    if (!isConfigured) return@runCatching null to emptyList()
    finalizeDueAuctions()

    val dto = client.from("auctions")
      .select { filter { eq("id", auctionId) } }
      .decodeSingleOrNull<AuctionDto>() ?: return@runCatching null to emptyList()

    val hydrated = hydrateAuctions(listOf(dto)).firstOrNull()
    val rawBids = client.from("auction_bids")
      .select {
        filter { eq("auction_id", auctionId) }
        order("amount", Order.DESCENDING)
      }
      .decodeList<AuctionBidDto>()

    val bidderProfiles = fetchProfilesByIds(rawBids.map { it.bidderId }.distinct()).associateBy { it.id }
    val bids = rawBids.map { b -> AuctionBidWithBidder(bid = b, bidder = bidderProfiles[b.bidderId]) }
    hydrated to bids
  }

  suspend fun createAuction(
    context: Context,
    seller: StudentProfile,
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
    copiedListingImages: List<ListingImageDto> = emptyList(),
  ): Result<AuctionItem> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    val now = Instant.now()
    val start = Instant.parse(startTimeIso)
    val initialStatus = if (start.isAfter(now.plusSeconds(30))) "upcoming" else "live"

    val inserted = client.from("auctions")
      .insert(
        AuctionInsertDto(
          sellerId = seller.id,
          listingId = listingId,
          collegeId = seller.collegeId?.takeIf { it.isNotBlank() && !it.startsWith("col-") },
          collegeName = seller.collegeName,
          categoryName = categoryName,
          title = title.trim(),
          description = description.trim(),
          condition = condition,
          meetupLocation = meetupLocation.trim(),
          startingPrice = startingPrice,
          minIncrement = minIncrement,
          reservePrice = reservePrice,
          startTime = startTimeIso,
          endTime = endTimeIso,
          status = initialStatus,
        )
      ) { select() }
      .decodeSingle<AuctionDto>()

    if (listingId != null) {
      runCatching {
        client.from("listings").update(
          ListingAuctionLinkPatch(listingMode = "auction", auctionId = inserted.id)
        ) { filter { eq("id", listingId) } }
      }
    }

    val images = mutableListOf<AuctionImageDto>()
    copiedListingImages.sortedBy { it.sortOrder }.forEachIndexed { idx, img ->
      val saved = client.from("auction_images")
        .insert(
          AuctionImageInsertDto(
            auctionId = inserted.id,
            imageUrl = img.imageUrl,
            storagePath = img.storagePath,
            sortOrder = idx,
          )
        ) { select() }
        .decodeSingle<AuctionImageDto>()
      images += saved
    }

    val bucket = client.storage.from("listing-images")
    val offset = images.size
    imageUris.forEachIndexed { idx, uri ->
      val payload = ImageUploadHelper.validateAndCompress(context, uri).getOrThrow()
      val storagePath = "${seller.id}/auction_${inserted.id}/${offset + idx}_${UUID.randomUUID()}.${payload.extension}"
      bucket.upload(storagePath, payload.bytes) {
        upsert = false
        contentType = ContentType.Image.JPEG
      }
      val url = bucket.publicUrl(storagePath)
      val saved = client.from("auction_images")
        .insert(
          AuctionImageInsertDto(
            auctionId = inserted.id,
            imageUrl = url,
            storagePath = storagePath,
            sortOrder = offset + idx,
          )
        ) { select() }
        .decodeSingle<AuctionImageDto>()
      images += saved
    }

    AuctionItem(auction = inserted, images = images, seller = seller)
  }

  suspend fun placeBid(auctionId: String, amount: Double): Result<AuctionDto> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.postgrest.rpc(
      "place_auction_bid",
      buildJsonObject {
        put("p_auction_id", auctionId)
        put("p_amount", amount)
      },
    ).decodeSingle<AuctionDto>()
  }

  suspend fun cancelAuction(auctionId: String, reason: String): Result<AuctionDto> = runCatching {
    require(isConfigured) { "Supabase is not configured." }
    client.postgrest.rpc(
      "cancel_auction",
      buildJsonObject {
        put("p_auction_id", auctionId)
        put("p_reason", reason.trim())
      },
    ).decodeSingle<AuctionDto>()
  }

  fun observeAuctionUpdates(auctionId: String): Flow<Unit> = flow {
    if (!isConfigured) return@flow
    val channel = client.channel("auction_${auctionId}_${System.currentTimeMillis()}")
    val bidChanges = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
      table = "auction_bids"
    }
    try {
      client.realtime.connect()
      channel.subscribe()
      bidChanges.collect { action ->
        val bid = runCatching { action.decodeRecord<AuctionBidDto>() }.getOrNull()
        if (bid != null && bid.auctionId == auctionId) emit(Unit)
      }
    } catch (_: Exception) {
    } finally {
      runCatching { channel.unsubscribe() }
    }
  }

  private suspend fun hydrateAuctions(raw: List<AuctionDto>): List<AuctionItem> {
    if (raw.isEmpty()) return emptyList()
    val ids = raw.map { it.id }
    val imgsByAuction = client.from("auction_images")
      .select { filter { isIn("auction_id", ids) } }
      .decodeList<AuctionImageDto>()
      .groupBy { it.auctionId }

    val profileIds = (raw.map { it.sellerId } + raw.mapNotNull { it.highestBidderId } + raw.mapNotNull { it.winnerId }).distinct()
    val profiles = fetchProfilesByIds(profileIds).associateBy { it.id }

    return raw.map { dto ->
      AuctionItem(
        auction = dto,
        images = imgsByAuction[dto.id].orEmpty(),
        seller = profiles[dto.sellerId],
        highestBidder = dto.highestBidderId?.let { profiles[it] },
        winner = dto.winnerId?.let { profiles[it] },
      )
    }
  }

  private suspend fun fetchProfilesByIds(ids: List<String>): List<StudentProfile> {
    if (ids.isEmpty()) return emptyList()
    return runCatching {
      client.from("profiles")
        .select { filter { isIn("id", ids) } }
        .decodeList<StudentProfile>()
    }.getOrDefault(emptyList())
  }
}
