package com.example.data.model

import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class College(
  val id: String = "",
  val name: String = "",
  @SerialName("short_name") val shortName: String = "",
  val city: String = "",
  val state: String = "",
  @SerialName("email_domains") val emailDomains: List<String> = emptyList(),
  @SerialName("is_active") val isActive: Boolean = true,
)

@Serializable
data class Category(
  val id: String = "",
  val name: String = "",
  val slug: String = "",
  @SerialName("icon_key") val iconKey: String = "category",
  @SerialName("sort_order") val sortOrder: Int = 0,
  @SerialName("is_active") val isActive: Boolean = true,
)

@Serializable
data class StudentProfile(
  val id: String = "",
  @SerialName("full_name") val fullName: String = "",
  @SerialName("college_id") val collegeId: String? = null,
  @SerialName("college_name") val collegeName: String = "",
  val course: String = "B.Tech",
  val branch: String = "",
  @SerialName("academic_year") val academicYear: String = "1st Year",
  val bio: String = "",
  @SerialName("avatar_url") val avatarUrl: String? = null,
  @SerialName("is_verified") val isVerified: Boolean = false,
  @SerialName("email_verified") val emailVerified: Boolean = false,
  val role: String = "student",
  @SerialName("is_suspended") val isSuspended: Boolean = false,
  @SerialName("rating_avg") val ratingAvg: Double = 0.0,
  @SerialName("rating_count") val ratingCount: Int = 0,
  @SerialName("last_seen_at") val lastSeenAt: String = "",
  @SerialName("member_since") val memberSince: String = "",
) {
  val isAdmin: Boolean
    get() = role == "admin" && !isSuspended

  val isOnline: Boolean
    get() {
      if (lastSeenAt.isBlank()) return false
      return runCatching {
        val seen = Instant.parse(lastSeenAt)
        ChronoUnit.MINUTES.between(seen, Instant.now()) in 0..5
      }.getOrDefault(false)
    }
}

@Serializable
data class ListingDto(
  val id: String = "",
  @SerialName("seller_id") val sellerId: String = "",
  @SerialName("college_id") val collegeId: String? = null,
  @SerialName("college_name") val collegeName: String = "",
  @SerialName("campus_name") val campusName: String = "",
  @SerialName("category_id") val categoryId: String? = null,
  @SerialName("category_name") val categoryName: String = "Others",
  val title: String = "",
  val brand: String = "",
  val description: String = "",
  @SerialName("selling_price") val sellingPrice: Double = 0.0,
  @SerialName("original_price") val originalPrice: Double? = null,
  val condition: String = "Good",
  @SerialName("is_negotiable") val isNegotiable: Boolean = true,
  @SerialName("meetup_location") val meetupLocation: String = "",
  @SerialName("contact_preference") val contactPreference: String = "In-App Chat",
  @SerialName("academic_tag") val academicTag: String = "",
  @SerialName("listing_mode") val listingMode: String = "fixed",
  @SerialName("auction_id") val auctionId: String? = null,
  val status: String = "active",
  @SerialName("view_count") val viewCount: Int = 0,
  @SerialName("created_at") val createdAt: String = "",
  @SerialName("updated_at") val updatedAt: String = "",
)

@Serializable
data class ListingInsertDto(
  @SerialName("seller_id") val sellerId: String,
  @SerialName("college_id") val collegeId: String? = null,
  @SerialName("college_name") val collegeName: String,
  @SerialName("campus_name") val campusName: String = "",
  @SerialName("category_id") val categoryId: String? = null,
  @SerialName("category_name") val categoryName: String,
  val title: String,
  val brand: String = "",
  val description: String,
  @SerialName("selling_price") val sellingPrice: Double,
  @SerialName("original_price") val originalPrice: Double? = null,
  val condition: String,
  @SerialName("is_negotiable") val isNegotiable: Boolean,
  @SerialName("meetup_location") val meetupLocation: String,
  @SerialName("contact_preference") val contactPreference: String,
  @SerialName("academic_tag") val academicTag: String = "",
  @SerialName("listing_mode") val listingMode: String = "fixed",
  val status: String = "active",
)

@Serializable
data class ListingImageDto(
  val id: String = "",
  @SerialName("listing_id") val listingId: String = "",
  @SerialName("image_url") val imageUrl: String = "",
  @SerialName("storage_path") val storagePath: String = "",
  @SerialName("sort_order") val sortOrder: Int = 0,
)

@Serializable
data class ListingImageInsertDto(
  @SerialName("listing_id") val listingId: String,
  @SerialName("image_url") val imageUrl: String,
  @SerialName("storage_path") val storagePath: String,
  @SerialName("sort_order") val sortOrder: Int = 0,
)

sealed interface SellMediaSlot {
  val stableKey: String
  data class Existing(val image: ListingImageDto) : SellMediaSlot {
    override val stableKey: String = "existing_${image.id}"
  }
  data class Local(val uriString: String, val slotId: String) : SellMediaSlot {
    override val stableKey: String = "local_$slotId"
  }
}

data class MarketplaceListing(
  val listing: ListingDto,
  val images: List<ListingImageDto> = emptyList(),
  val seller: StudentProfile? = null,
  val isWishlisted: Boolean = false,
) {
  val primaryImageUrl: String?
    get() = images.sortedBy { it.sortOrder }.firstOrNull()?.imageUrl

  val discountPercent: Int?
    get() {
      val orig = listing.originalPrice ?: return null
      if (orig <= listing.sellingPrice || orig <= 0) return null
      return (((orig - listing.sellingPrice) / orig) * 100).toInt().coerceIn(1, 99)
    }

  val isAuctionListing: Boolean
    get() = listing.listingMode == "auction" || listing.auctionId != null
}

// ============================================================================
// PART 4 & PART 5 — PRIVATE PRODUCT & AUCTION CONVERSATIONS
// ============================================================================

@Serializable
data class ConversationDto(
  val id: String = "",
  @SerialName("listing_id") val listingId: String? = null,
  @SerialName("auction_id") val auctionId: String? = null,
  @SerialName("conversation_type") val conversationType: String = "product",
  @SerialName("listing_title") val listingTitle: String = "",
  @SerialName("listing_price") val listingPrice: Double = 0.0,
  @SerialName("listing_image_url") val listingImageUrl: String? = null,
  @SerialName("buyer_id") val buyerId: String = "",
  @SerialName("seller_id") val sellerId: String = "",
  @SerialName("negotiated_offer") val negotiatedOffer: Double? = null,
  @SerialName("is_blocked") val isBlocked: Boolean = false,
  @SerialName("blocked_by") val blockedBy: String? = null,
  @SerialName("last_message_text") val lastMessageText: String = "",
  @SerialName("last_message_at") val lastMessageAt: String = "",
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class ConversationInsertDto(
  @SerialName("listing_id") val listingId: String? = null,
  @SerialName("auction_id") val auctionId: String? = null,
  @SerialName("conversation_type") val conversationType: String = "product",
  @SerialName("listing_title") val listingTitle: String,
  @SerialName("listing_price") val listingPrice: Double,
  @SerialName("listing_image_url") val listingImageUrl: String? = null,
  @SerialName("buyer_id") val buyerId: String,
  @SerialName("seller_id") val sellerId: String,
)

data class ConversationThread(
  val conversation: ConversationDto,
  val peerProfile: StudentProfile?,
  val unreadCount: Int = 0,
)

@Serializable
data class ChatMessageDto(
  val id: String = "",
  @SerialName("conversation_id") val conversationId: String = "",
  @SerialName("sender_id") val senderId: String = "",
  val body: String = "",
  @SerialName("image_url") val imageUrl: String? = null,
  @SerialName("offer_amount") val offerAmount: Double? = null,
  @SerialName("reply_to_id") val replyToId: String? = null,
  @SerialName("reply_preview") val replyPreview: String? = null,
  @SerialName("is_read") val isRead: Boolean = false,
  @SerialName("is_deleted") val isDeleted: Boolean = false,
  @SerialName("edited_at") val editedAt: String? = null,
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class ChatMessageInsertDto(
  @SerialName("conversation_id") val conversationId: String,
  @SerialName("sender_id") val senderId: String,
  val body: String = "",
  @SerialName("image_url") val imageUrl: String? = null,
  @SerialName("offer_amount") val offerAmount: Double? = null,
  @SerialName("reply_to_id") val replyToId: String? = null,
  @SerialName("reply_preview") val replyPreview: String? = null,
)

@Serializable
data class UserBlockDto(
  val id: String = "",
  @SerialName("blocker_id") val blockerId: String = "",
  @SerialName("blocked_id") val blockedId: String = "",
  @SerialName("created_at") val createdAt: String = "",
)

// ============================================================================
// PART 1 — CAMPUS CHAT MODELS
// ============================================================================

@Serializable
data class CampusChatRoomDto(
  val id: String = "",
  @SerialName("college_id") val collegeId: String? = null,
  @SerialName("college_name") val collegeName: String = "",
  val slug: String = "",
  val name: String = "",
  val description: String = "",
  @SerialName("category_key") val categoryKey: String = "general",
  @SerialName("sort_order") val sortOrder: Int = 0,
  @SerialName("is_active") val isActive: Boolean = true,
  @SerialName("last_message_text") val lastMessageText: String = "",
  @SerialName("last_message_at") val lastMessageAt: String = "",
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class CampusChatMemberDto(
  val id: String = "",
  @SerialName("room_id") val roomId: String = "",
  @SerialName("user_id") val userId: String = "",
  @SerialName("last_read_at") val lastReadAt: String = "",
  @SerialName("joined_at") val joinedAt: String = "",
)

@Serializable
data class CampusChatMessageDto(
  val id: String = "",
  @SerialName("room_id") val roomId: String = "",
  @SerialName("sender_id") val senderId: String = "",
  val body: String = "",
  @SerialName("reply_to_id") val replyToId: String? = null,
  @SerialName("reply_preview") val replyPreview: String? = null,
  @SerialName("is_edited") val isEdited: Boolean = false,
  @SerialName("is_deleted") val isDeleted: Boolean = false,
  @SerialName("created_at") val createdAt: String = "",
  @SerialName("updated_at") val updatedAt: String = "",
)

@Serializable
data class CampusChatMessageInsertDto(
  @SerialName("room_id") val roomId: String,
  @SerialName("sender_id") val senderId: String,
  val body: String,
  @SerialName("reply_to_id") val replyToId: String? = null,
  @SerialName("reply_preview") val replyPreview: String? = null,
)

data class CampusChatMessageItem(
  val message: CampusChatMessageDto,
  val sender: StudentProfile?,
)

data class CampusChatRoomSummary(
  val room: CampusChatRoomDto,
  val unreadCount: Int = 0,
  val onlineCount: Int = 0,
)

// ============================================================================
// PART 2 — STUDENT GROUPS MODELS
// ============================================================================

@Serializable
data class CampusGroupDto(
  val id: String = "",
  val name: String = "",
  val description: String = "",
  val category: String = "Community",
  @SerialName("avatar_url") val avatarUrl: String? = null,
  @SerialName("college_id") val collegeId: String? = null,
  @SerialName("college_name") val collegeName: String = "",
  @SerialName("is_private") val isPrivate: Boolean = false,
  @SerialName("created_by") val createdBy: String = "",
  @SerialName("member_count") val memberCount: Int = 1,
  @SerialName("last_message_text") val lastMessageText: String = "",
  @SerialName("last_message_at") val lastMessageAt: String = "",
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class CampusGroupInsertDto(
  val name: String,
  val description: String,
  val category: String,
  @SerialName("avatar_url") val avatarUrl: String? = null,
  @SerialName("college_id") val collegeId: String? = null,
  @SerialName("college_name") val collegeName: String,
  @SerialName("is_private") val isPrivate: Boolean,
  @SerialName("created_by") val createdBy: String,
)

@Serializable
data class GroupMemberDto(
  val id: String = "",
  @SerialName("group_id") val groupId: String = "",
  @SerialName("user_id") val userId: String = "",
  val role: String = "member",
  val status: String = "active",
  @SerialName("last_read_at") val lastReadAt: String = "",
  @SerialName("joined_at") val joinedAt: String = "",
)

data class GroupMemberItem(
  val membership: GroupMemberDto,
  val profile: StudentProfile?,
)

@Serializable
data class GroupMessageDto(
  val id: String = "",
  @SerialName("group_id") val groupId: String = "",
  @SerialName("sender_id") val senderId: String = "",
  @SerialName("message_type") val messageType: String = "text",
  val body: String = "",
  @SerialName("shared_listing_id") val sharedListingId: String? = null,
  @SerialName("shared_listing_title") val sharedListingTitle: String? = null,
  @SerialName("shared_listing_price") val sharedListingPrice: Double? = null,
  @SerialName("shared_listing_image_url") val sharedListingImageUrl: String? = null,
  @SerialName("image_url") val imageUrl: String? = null,
  @SerialName("reply_to_id") val replyToId: String? = null,
  @SerialName("reply_preview") val replyPreview: String? = null,
  @SerialName("is_edited") val isEdited: Boolean = false,
  @SerialName("is_deleted") val isDeleted: Boolean = false,
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class GroupMessageInsertDto(
  @SerialName("group_id") val groupId: String,
  @SerialName("sender_id") val senderId: String,
  @SerialName("message_type") val messageType: String = "text",
  val body: String = "",
  @SerialName("shared_listing_id") val sharedListingId: String? = null,
  @SerialName("shared_listing_title") val sharedListingTitle: String? = null,
  @SerialName("shared_listing_price") val sharedListingPrice: Double? = null,
  @SerialName("shared_listing_image_url") val sharedListingImageUrl: String? = null,
  @SerialName("image_url") val imageUrl: String? = null,
  @SerialName("reply_to_id") val replyToId: String? = null,
  @SerialName("reply_preview") val replyPreview: String? = null,
)

data class GroupMessageItem(
  val message: GroupMessageDto,
  val sender: StudentProfile?,
)

data class CampusGroupSummary(
  val group: CampusGroupDto,
  val myMembership: GroupMemberDto? = null,
  val unreadCount: Int = 0,
) {
  val isJoined: Boolean get() = myMembership?.status == "active"
  val isPending: Boolean get() = myMembership?.status == "pending"
  val isInvited: Boolean get() = myMembership?.status == "invited"
  val isAdminOrMod: Boolean get() = myMembership?.status == "active" && myMembership.role in setOf("admin", "moderator")
}

// ============================================================================
// PART 3 — AUCTION CENTRE MODELS & DETERMINISTIC RULES ENGINE
// ============================================================================

enum class AuctionStatus(val label: String) {
  UPCOMING("Upcoming"),
  LIVE("Live"),
  ENDED("Ended"),
  CANCELLED("Cancelled"),
  UNSUCCESSFUL("Reserve Not Met / No Bids"),
}

@Serializable
data class AuctionDto(
  val id: String = "",
  @SerialName("seller_id") val sellerId: String = "",
  @SerialName("listing_id") val listingId: String? = null,
  @SerialName("college_id") val collegeId: String? = null,
  @SerialName("college_name") val collegeName: String = "",
  @SerialName("category_name") val categoryName: String = "Others",
  val title: String = "",
  val description: String = "",
  val condition: String = "Good",
  @SerialName("meetup_location") val meetupLocation: String = "Central Library / Main Canteen",
  @SerialName("starting_price") val startingPrice: Double = 0.0,
  @SerialName("min_increment") val minIncrement: Double = 50.0,
  @SerialName("reserve_price") val reservePrice: Double? = null,
  @SerialName("current_highest_bid") val currentHighestBid: Double = 0.0,
  @SerialName("highest_bidder_id") val highestBidderId: String? = null,
  @SerialName("bid_count") val bidCount: Int = 0,
  @SerialName("start_time") val startTime: String = "",
  @SerialName("end_time") val endTime: String = "",
  val status: String = "live",
  @SerialName("winner_id") val winnerId: String? = null,
  @SerialName("final_transaction_id") val finalTransactionId: String? = null,
  @SerialName("created_at") val createdAt: String = "",
  @SerialName("updated_at") val updatedAt: String = "",
)

@Serializable
data class AuctionInsertDto(
  @SerialName("seller_id") val sellerId: String,
  @SerialName("listing_id") val listingId: String? = null,
  @SerialName("college_id") val collegeId: String? = null,
  @SerialName("college_name") val collegeName: String,
  @SerialName("category_name") val categoryName: String,
  val title: String,
  val description: String,
  val condition: String,
  @SerialName("meetup_location") val meetupLocation: String,
  @SerialName("starting_price") val startingPrice: Double,
  @SerialName("min_increment") val minIncrement: Double,
  @SerialName("reserve_price") val reservePrice: Double? = null,
  @SerialName("start_time") val startTime: String,
  @SerialName("end_time") val endTime: String,
  val status: String = "live",
)

@Serializable
data class AuctionImageDto(
  val id: String = "",
  @SerialName("auction_id") val auctionId: String = "",
  @SerialName("image_url") val imageUrl: String = "",
  @SerialName("storage_path") val storagePath: String = "",
  @SerialName("sort_order") val sortOrder: Int = 0,
)

@Serializable
data class AuctionImageInsertDto(
  @SerialName("auction_id") val auctionId: String,
  @SerialName("image_url") val imageUrl: String,
  @SerialName("storage_path") val storagePath: String,
  @SerialName("sort_order") val sortOrder: Int = 0,
)

@Serializable
data class AuctionBidDto(
  val id: String = "",
  @SerialName("auction_id") val auctionId: String = "",
  @SerialName("bidder_id") val bidderId: String = "",
  val amount: Double = 0.0,
  @SerialName("created_at") val createdAt: String = "",
)

data class AuctionBidWithBidder(
  val bid: AuctionBidDto,
  val bidder: StudentProfile?,
)

data class AuctionItem(
  val auction: AuctionDto,
  val images: List<AuctionImageDto> = emptyList(),
  val seller: StudentProfile? = null,
  val highestBidder: StudentProfile? = null,
  val winner: StudentProfile? = null,
) {
  val primaryImageUrl: String?
    get() = images.sortedBy { it.sortOrder }.firstOrNull()?.imageUrl

  val minimumNextBid: Double
    get() = AuctionRulesEngine.minimumNextBid(auction)

  fun effectiveStatus(now: Instant = Instant.now()): AuctionStatus =
    AuctionRulesEngine.effectiveStatus(auction, now)

  fun remainingMillis(now: Instant = Instant.now()): Long =
    AuctionRulesEngine.remainingMillis(auction, now)
}

object AuctionRulesEngine {
  fun minimumNextBid(auction: AuctionDto): Double =
    if (auction.bidCount <= 0 || auction.currentHighestBid <= 0.0) {
      auction.startingPrice
    } else {
      auction.currentHighestBid + auction.minIncrement
    }

  fun effectiveStatus(auction: AuctionDto, now: Instant = Instant.now()): AuctionStatus {
    return when (auction.status.lowercase()) {
      "cancelled" -> AuctionStatus.CANCELLED
      "ended" -> AuctionStatus.ENDED
      "unsuccessful" -> AuctionStatus.UNSUCCESSFUL
      else -> {
        val start = runCatching { Instant.parse(auction.startTime) }.getOrNull()
        val end = runCatching { Instant.parse(auction.endTime) }.getOrNull()
        when {
          start != null && now.isBefore(start) -> AuctionStatus.UPCOMING
          end != null && !now.isBefore(end) -> {
            if (auction.bidCount > 0 && (auction.reservePrice == null || auction.currentHighestBid >= auction.reservePrice)) {
              AuctionStatus.ENDED
            } else {
              AuctionStatus.UNSUCCESSFUL
            }
          }
          else -> AuctionStatus.LIVE
        }
      }
    }
  }

  fun remainingMillis(auction: AuctionDto, now: Instant = Instant.now()): Long {
    val target = when (effectiveStatus(auction, now)) {
      AuctionStatus.UPCOMING -> runCatching { Instant.parse(auction.startTime) }.getOrNull()
      AuctionStatus.LIVE -> runCatching { Instant.parse(auction.endTime) }.getOrNull()
      else -> null
    } ?: return 0L
    return Duration.between(now, target).toMillis().coerceAtLeast(0L)
  }

  fun validateBidClientSide(
    auction: AuctionDto,
    bidderProfile: StudentProfile?,
    amount: Double,
    now: Instant = Instant.now(),
  ): String? {
    if (bidderProfile == null) return "Sign in with a verified student account to bid."
    if (bidderProfile.isSuspended) return "Your account is currently suspended."
    if (auction.sellerId == bidderProfile.id) return "You cannot bid on your own auction."
    if (auction.collegeName.isNotBlank() &&
      bidderProfile.collegeName.isNotBlank() &&
      !auction.collegeName.equals(bidderProfile.collegeName, ignoreCase = true)
    ) {
      return "Only students from ${auction.collegeName} can bid here."
    }
    val status = effectiveStatus(auction, now)
    if (status == AuctionStatus.UPCOMING) return "Bidding has not started yet."
    if (status != AuctionStatus.LIVE) return "Auction is ${status.label.lowercase()}."
    val minBid = minimumNextBid(auction)
    if (amount < minBid) return "Minimum next bid is ${Formatters.formatInr(minBid)}."
    return null
  }
}

// ============================================================================
// EXISTING MARKETPLACE & MODERATION MODELS
// ============================================================================

@Serializable
data class WishlistDto(
  val id: String = "",
  @SerialName("user_id") val userId: String = "",
  @SerialName("listing_id") val listingId: String = "",
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class TransactionDto(
  val id: String = "",
  @SerialName("listing_id") val listingId: String? = null,
  @SerialName("auction_id") val auctionId: String? = null,
  @SerialName("seller_id") val sellerId: String = "",
  @SerialName("buyer_id") val buyerId: String = "",
  @SerialName("agreed_price") val agreedPrice: Double = 0.0,
  val status: String = "completed",
  @SerialName("completed_at") val completedAt: String = "",
)

@Serializable
data class TransactionInsertDto(
  @SerialName("listing_id") val listingId: String? = null,
  @SerialName("auction_id") val auctionId: String? = null,
  @SerialName("seller_id") val sellerId: String,
  @SerialName("buyer_id") val buyerId: String,
  @SerialName("agreed_price") val agreedPrice: Double,
  val status: String = "completed",
)

@Serializable
data class ReviewDto(
  val id: String = "",
  @SerialName("transaction_id") val transactionId: String = "",
  @SerialName("reviewer_id") val reviewerId: String = "",
  @SerialName("reviewee_id") val revieweeId: String = "",
  val rating: Int = 5,
  val comment: String = "",
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class ReviewInsertDto(
  @SerialName("transaction_id") val transactionId: String,
  @SerialName("reviewer_id") val reviewerId: String,
  @SerialName("reviewee_id") val revieweeId: String,
  val rating: Int,
  val comment: String,
)

data class ReviewWithAuthor(
  val review: ReviewDto,
  val reviewerName: String,
  val reviewerAvatar: String?,
  val reviewerVerified: Boolean,
)

@Serializable
data class ReportDto(
  val id: String = "",
  @SerialName("reporter_id") val reporterId: String = "",
  @SerialName("target_type") val targetType: String = "listing",
  @SerialName("target_listing_id") val targetListingId: String? = null,
  @SerialName("target_user_id") val targetUserId: String? = null,
  @SerialName("target_reference_id") val targetReferenceId: String? = null,
  val reason: String = "",
  val details: String = "",
  val status: String = "open",
  @SerialName("admin_note") val adminNote: String = "",
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class ReportInsertDto(
  @SerialName("reporter_id") val reporterId: String,
  @SerialName("target_type") val targetType: String,
  @SerialName("target_listing_id") val targetListingId: String? = null,
  @SerialName("target_user_id") val targetUserId: String? = null,
  @SerialName("target_reference_id") val targetReferenceId: String? = null,
  val reason: String,
  val details: String,
)

@Serializable
data class NotificationDto(
  val id: String = "",
  @SerialName("user_id") val userId: String = "",
  val type: String = "system",
  val title: String = "",
  val body: String = "",
  @SerialName("related_id") val relatedId: String? = null,
  @SerialName("is_read") val isRead: Boolean = false,
  @SerialName("created_at") val createdAt: String = "",
)

enum class ListingSortOption(val label: String) {
  NEWEST_FIRST("Newest First"),
  RECENTLY_ADDED("Recently Added"),
  LOWEST_PRICE("Lowest Price"),
  HIGHEST_PRICE("Highest Price"),
}

data class MarketplaceFilter(
  val query: String = "",
  val categoryName: String? = null,
  val collegeName: String? = null,
  val condition: String? = null,
  val academicTag: String? = null,
  val listingMode: String? = null,
  val minPrice: Double? = null,
  val maxPrice: Double? = null,
  val negotiableOnly: Boolean = false,
  val availableOnly: Boolean = true,
  val sortBy: ListingSortOption = ListingSortOption.NEWEST_FIRST,
) {
  val hasActiveFilters: Boolean
    get() =
      query.isNotBlank() ||
        categoryName != null ||
        collegeName != null ||
        condition != null ||
        academicTag != null ||
        listingMode != null ||
        minPrice != null ||
        maxPrice != null ||
        negotiableOnly ||
        !availableOnly ||
        sortBy != ListingSortOption.NEWEST_FIRST
}

enum class MessageHubTab(val label: String) {
  ALL("All Messages"),
  ENQUIRIES("Product Enquiries"),
  CAMPUS_CHAT("Campus Chat"),
  GROUPS("Groups"),
  AUCTIONS("Auction Conversations"),
}

data class AdminDashboardStats(
  val totalStudents: Int = 0,
  val verifiedStudents: Int = 0,
  val totalListings: Int = 0,
  val activeListings: Int = 0,
  val soldListings: Int = 0,
  val liveAuctions: Int = 0,
  val totalGroups: Int = 0,
  val openReports: Int = 0,
  val totalTransactions: Int = 0,
)

object CampusPresets {
  const val MAX_LISTING_IMAGES = 8
  val courses = listOf("B.Tech", "B.E.", "BBA", "BCA", "B.Sc", "B.Com", "BA", "M.Tech", "MBA", "MCA", "Ph.D")
  val academicYears = listOf("1st Year", "2nd Year", "3rd Year", "4th Year", "PG / Other")
  val conditions = listOf("Brand New", "Like New", "Good", "Fair")
  val campusNames = listOf("Main Campus", "North Campus", "South Campus", "East Campus", "Hostel Zone")
  val meetupSpots = listOf("Central Library", "Main Canteen", "Academic Block", "Student Center", "Main Gate")
  val academicTags = listOf("1st Year Common", "CSE / IT", "ECE / EEE", "Mechanical", "Civil", "Management / Commerce", "GATE / CAT Prep", "Hostel & General")
  val contactPreferences = listOf("In-App Chat", "In-App Chat (Meet at Library)", "In-App Chat (Meet at Main Gate)")

  val auctionCategories = listOf(
    "Books",
    "Electronics",
    "Calculators",
    "Laptops",
    "Cycles",
    "Gaming equipment",
    "Hostel items",
    "Other products",
  )

  val groupCategories = listOf(
    "Academic & Year",
    "Books Exchange",
    "Hostel Essentials",
    "Used Electronics Marketplace",
    "Gaming Community",
    "Sports Community",
    "Clubs & Placement",
  )

  val exampleGroupNames = listOf(
    "First Year Engineering",
    "Second Year Engineering",
    "CSE Students",
    "Mechanical Engineering",
    "Books Exchange",
    "Hostel Essentials",
    "Gaming Community",
    "Sports Community",
    "Used Electronics Marketplace",
  )

  val quickEmojis = listOf("👍", "🔥", "📚", "💸", "🤝", "😊", "🎉", "⚡", "✅", "👀")

  val defaultCategories = listOf(
    Category(id = "cat-1", name = "Books & Study Material", slug = "books-study-material", iconKey = "menu_book", sortOrder = 1),
    Category(id = "cat-2", name = "Electronics", slug = "electronics", iconKey = "laptop", sortOrder = 2),
    Category(id = "cat-3", name = "Engineering Equipment", slug = "engineering-equipment", iconKey = "architecture", sortOrder = 3),
    Category(id = "cat-4", name = "Calculators", slug = "calculators", iconKey = "calculate", sortOrder = 4),
    Category(id = "cat-5", name = "Cycles & Transportation", slug = "cycles-transportation", iconKey = "pedal_bike", sortOrder = 5),
    Category(id = "cat-6", name = "Hostel Essentials", slug = "hostel-essentials", iconKey = "bed", sortOrder = 6),
    Category(id = "cat-7", name = "Fashion & Accessories", slug = "fashion-accessories", iconKey = "checkroom", sortOrder = 7),
    Category(id = "cat-8", name = "Sports Equipment", slug = "sports-equipment", iconKey = "sports_cricket", sortOrder = 8),
    Category(id = "cat-9", name = "Others", slug = "others", iconKey = "category", sortOrder = 9),
  )

  val defaultColleges = listOf(
    College(id = "col-1", name = "IIT Bombay", shortName = "IITB", city = "Mumbai", state = "Maharashtra", emailDomains = listOf("iitb.ac.in")),
    College(id = "col-2", name = "IIT Delhi", shortName = "IITD", city = "New Delhi", state = "Delhi", emailDomains = listOf("iitd.ac.in")),
    College(id = "col-3", name = "IIT Madras", shortName = "IITM", city = "Chennai", state = "Tamil Nadu", emailDomains = listOf("iitm.ac.in", "smail.iitm.ac.in")),
    College(id = "col-4", name = "NIT Trichy", shortName = "NITT", city = "Tiruchirappalli", state = "Tamil Nadu", emailDomains = listOf("nitt.edu")),
    College(id = "col-5", name = "NIT Surathkal", shortName = "NITK", city = "Mangaluru", state = "Karnataka", emailDomains = listOf("nitk.edu.in")),
    College(id = "col-6", name = "BITS Pilani", shortName = "BITS", city = "Pilani", state = "Rajasthan", emailDomains = listOf("pilani.bits-pilani.ac.in", "bits-pilani.ac.in")),
    College(id = "col-7", name = "VIT Vellore", shortName = "VIT", city = "Vellore", state = "Tamil Nadu", emailDomains = listOf("vitstudent.ac.in", "vit.ac.in")),
    College(id = "col-8", name = "University of Delhi", shortName = "DU", city = "New Delhi", state = "Delhi", emailDomains = listOf("du.ac.in")),
    College(id = "col-9", name = "Anna University", shortName = "CEG", city = "Chennai", state = "Tamil Nadu", emailDomains = listOf("annauniv.edu")),
    College(id = "col-10", name = "SRM Institute of Science & Technology", shortName = "SRMIST", city = "Chennai", state = "Tamil Nadu", emailDomains = listOf("srmist.edu.in")),
    College(id = "col-11", name = "Manipal Institute of Technology", shortName = "MIT", city = "Manipal", state = "Karnataka", emailDomains = listOf("learner.manipal.edu", "manipal.edu")),
    College(id = "col-12", name = "Delhi Technological University", shortName = "DTU", city = "New Delhi", state = "Delhi", emailDomains = listOf("dtu.ac.in")),
  )
}

object Formatters {
  private val inrFormatter = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
    maximumFractionDigits = 0
  }

  fun formatInr(amount: Double): String = inrFormatter.format(amount.coerceAtLeast(0.0))

  fun formatCountdown(millis: Long): String {
    if (millis <= 0L) return "00s"
    val totalSeconds = millis / 1000L
    val days = totalSeconds / 86400
    val hours = (totalSeconds % 86400) / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return when {
      days > 0 -> "${days}d ${hours}h ${minutes}m"
      hours > 0 -> "${hours}h ${minutes}m ${seconds}s"
      else -> "${minutes}m ${seconds}s"
    }
  }

  fun relativeTime(isoString: String): String {
    if (isoString.isBlank()) return "Just now"
    return try {
      val instant = Instant.parse(isoString)
      val now = Instant.now()
      val mins = ChronoUnit.MINUTES.between(instant, now)
      val hours = ChronoUnit.HOURS.between(instant, now)
      val days = ChronoUnit.DAYS.between(instant, now)
      when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("en", "IN"))
          .withZone(ZoneId.systemDefault())
          .format(instant)
      }
    } catch (_: Exception) {
      isoString.take(10)
    }
  }

  fun exactDateTime(isoString: String): String {
    if (isoString.isBlank()) return ""
    return try {
      val instant = Instant.parse(isoString)
      DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale("en", "IN"))
        .withZone(ZoneId.systemDefault())
        .format(instant)
    } catch (_: Exception) {
      isoString.take(16)
    }
  }

  fun memberSinceYear(isoString: String): String {
    if (isoString.isBlank()) return "2026"
    return try {
      val instant = Instant.parse(isoString)
      DateTimeFormatter.ofPattern("MMM yyyy", Locale("en", "IN"))
        .withZone(ZoneId.systemDefault())
        .format(instant)
    } catch (_: Exception) {
      isoString.take(10)
    }
  }
}
