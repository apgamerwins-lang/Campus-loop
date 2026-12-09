package com.example

import com.example.data.model.AdminDashboardStats
import com.example.data.model.AuctionDto
import com.example.data.model.AuctionItem
import com.example.data.model.AuctionRulesEngine
import com.example.data.model.AuctionStatus
import com.example.data.model.CampusChatRoomDto
import com.example.data.model.CampusChatRoomSummary
import com.example.data.model.CampusGroupDto
import com.example.data.model.CampusGroupSummary
import com.example.data.model.CampusPresets
import com.example.data.model.ConversationDto
import com.example.data.model.ConversationThread
import com.example.data.model.Formatters
import com.example.data.model.GroupMemberDto
import com.example.data.model.ListingDto
import com.example.data.model.MarketplaceFilter
import com.example.data.model.MarketplaceListing
import com.example.data.model.NotificationDto
import com.example.data.model.StudentProfile
import com.example.ui.viewmodel.CampusLoopUiState
import com.example.ui.viewmodel.FeedUiState
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CampusLoopCoreTest {

  private val sampleStudent = StudentProfile(
    id = "stu-1",
    fullName = "Aarav Sharma",
    collegeName = "IIT Bombay",
    course = "B.Tech",
    branch = "CSE",
    academicYear = "3rd Year",
    isVerified = true,
    role = "student",
    lastSeenAt = Instant.now().toString(),
  )

  private val sampleOtherStudent = StudentProfile(
    id = "stu-2",
    fullName = "Diya Verma",
    collegeName = "IIT Bombay",
    course = "B.Tech",
    branch = "EE",
    academicYear = "2nd Year",
    isVerified = true,
  )

  private val otherCollegeStudent = StudentProfile(
    id = "stu-3",
    fullName = "Rohan Das",
    collegeName = "NIT Trichy",
    isVerified = true,
  )

  private val suspendedStudent = sampleStudent.copy(id = "stu-4", isSuspended = true, role = "admin")

  // Journey 1: Student verification, online presence & admin role security checks
  @Test
  fun `student profile online status and admin gate enforce suspension`() {
    assertTrue(sampleStudent.isOnline)
    assertFalse(sampleOtherStudent.isOnline)
    assertFalse(sampleStudent.isAdmin)
    assertFalse(suspendedStudent.isAdmin)
    assertTrue(sampleStudent.copy(role = "admin", isSuspended = false).isAdmin)
  }

  // Journey 2: Marketplace listing, INR formatting, discount & mode filter checks
  @Test
  fun `currency formatting, auction badge flag, and marketplace filters work accurately`() {
    assertEquals("₹1,250", Formatters.formatInr(1250.0))
    val fixedListing = MarketplaceListing(
      listing = ListingDto(id = "l1", title = "Casio fx-991EX", sellingPrice = 600.0, originalPrice = 1200.0, listingMode = "fixed"),
    )
    assertEquals(50, fixedListing.discountPercent)
    assertFalse(fixedListing.isAuctionListing)

    val auctionListing = MarketplaceListing(
      listing = ListingDto(id = "l2", title = "Laptop", listingMode = "auction", auctionId = "auc-1"),
    )
    assertTrue(auctionListing.isAuctionListing)
    assertTrue(MarketplaceFilter(listingMode = "auction").hasActiveFilters)
    assertFalse(MarketplaceFilter().hasActiveFilters)
  }

  // Journey 3: Product enquiry & conversation aggregation
  @Test
  fun `unified messaging hub unread counts aggregate private enquiries, campus chat, and groups`() {
    val state = CampusLoopUiState(
      isSupabaseConfigured = true,
      isSessionChecking = false,
      currentUserId = sampleStudent.id,
      currentProfile = sampleStudent,
      feedState = FeedUiState.Success(emptyList()),
      campusRooms = listOf(
        CampusChatRoomSummary(
          room = CampusChatRoomDto(id = "room-1", collegeName = "IIT Bombay", slug = "general", name = "General Campus Discussion"),
          unreadCount = 3,
          onlineCount = 4,
        ),
      ),
      groups = listOf(
        CampusGroupSummary(
          group = CampusGroupDto(id = "grp-1", name = "CSE Students", category = "Academic & Year", collegeName = "IIT Bombay", memberCount = 18),
          myMembership = GroupMemberDto(id = "gm-1", groupId = "grp-1", userId = "stu-1", role = "admin", status = "active"),
          unreadCount = 2,
        ),
        CampusGroupSummary(
          group = CampusGroupDto(id = "grp-2", name = "Private Club", isPrivate = true),
          myMembership = GroupMemberDto(id = "gm-2", groupId = "grp-2", userId = "stu-1", role = "member", status = "pending"),
          unreadCount = 9,
        ),
      ),
      conversations = listOf(
        ConversationThread(
          conversation = ConversationDto(id = "conv-1", conversationType = "product", listingTitle = "Graph Theory Book", listingPrice = 350.0),
          peerProfile = sampleOtherStudent,
          unreadCount = 1,
        ),
        ConversationThread(
          conversation = ConversationDto(id = "conv-2", conversationType = "auction", auctionId = "auc-1", listingTitle = "Monitor", listingPrice = 5000.0),
          peerProfile = sampleOtherStudent,
          unreadCount = 2,
        ),
      ),
      notifications = listOf(
        NotificationDto(id = "n1", type = "auction_new_bid", title = "New bid!", isRead = false),
        NotificationDto(id = "n2", type = "group_invite", title = "Group invite", isRead = true),
      ),
    )

    assertEquals(3, state.unreadPrivateCount)
    assertEquals(3, state.unreadCampusChatCount)
    assertEquals(11, state.unreadGroupsCount)
    assertEquals(17, state.unreadMessagesCount)
    assertEquals(1, state.unreadNotificationsCount)
    assertTrue(state.groups[0].isJoined)
    assertTrue(state.groups[0].isAdminOrMod)
    assertTrue(state.groups[1].isPending)
    assertFalse(state.groups[1].isJoined)
  }

  // Journey 6, 7, 8: Auction creation, bidding rules, countdown, reserve & winner state
  @Test
  fun `auction rules enforce minimum increment, seller exclusion, college match, schedule and reserve`() {
    val now = Instant.now()
    val upcomingAuction = AuctionDto(
      id = "auc-0",
      sellerId = "stu-2",
      collegeName = "IIT Bombay",
      title = "Upcoming Cycle",
      startingPrice = 3000.0,
      minIncrement = 100.0,
      startTime = now.plus(1, ChronoUnit.HOURS).toString(),
      endTime = now.plus(5, ChronoUnit.HOURS).toString(),
      status = "upcoming",
    )
    assertEquals(AuctionStatus.UPCOMING, AuctionRulesEngine.effectiveStatus(upcomingAuction, now))
    assertNotNull(AuctionRulesEngine.validateBidClientSide(upcomingAuction, sampleStudent, 3000.0, now))

    val liveAuction = upcomingAuction.copy(
      id = "auc-1",
      reservePrice = 3500.0,
      startTime = now.minus(1, ChronoUnit.HOURS).toString(),
      endTime = now.plus(2, ChronoUnit.HOURS).toString(),
      status = "live",
    )

    assertEquals(AuctionStatus.LIVE, AuctionRulesEngine.effectiveStatus(liveAuction, now))
    assertEquals(3000.0, AuctionRulesEngine.minimumNextBid(liveAuction), 0.01)
    assertTrue(AuctionRulesEngine.remainingMillis(liveAuction, now) > 0L)
    assertTrue(Formatters.formatCountdown(3_665_000L).contains("h"))

    // Seller cannot bid on own auction
    assertNotNull(AuctionRulesEngine.validateBidClientSide(liveAuction, sampleOtherStudent, 3100.0, now))

    // Student from different college cannot bid
    assertNotNull(AuctionRulesEngine.validateBidClientSide(liveAuction, otherCollegeStudent, 3100.0, now))

    // Valid first bid allowed at startingPrice
    assertNull(AuctionRulesEngine.validateBidClientSide(liveAuction, sampleStudent, 3000.0, now))

    // Subsequent bid below currentHighest + minIncrement rejected
    val afterFirstBid = liveAuction.copy(currentHighestBid = 3000.0, bidCount = 1, highestBidderId = "stu-1")
    assertEquals(3100.0, AuctionRulesEngine.minimumNextBid(afterFirstBid), 0.01)
    assertNotNull(AuctionRulesEngine.validateBidClientSide(afterFirstBid, sampleStudent, 3050.0, now))
    assertNull(AuctionRulesEngine.validateBidClientSide(afterFirstBid, sampleStudent, 3100.0, now))

    // Ended auction below reserve -> UNSUCCESSFUL; at/above reserve -> ENDED
    val endedBelowReserve = afterFirstBid.copy(endTime = now.minus(1, ChronoUnit.MINUTES).toString())
    assertEquals(AuctionStatus.UNSUCCESSFUL, AuctionRulesEngine.effectiveStatus(endedBelowReserve, now))

    val endedMetReserve = endedBelowReserve.copy(currentHighestBid = 3500.0)
    assertEquals(AuctionStatus.ENDED, AuctionRulesEngine.effectiveStatus(endedMetReserve, now))
  }

  // Journey 10: Auction categories & Admin stats defaults
  @Test
  fun `presets cover all required auction categories, group categories, and admin stats`() {
    assertTrue(
      CampusPresets.auctionCategories.containsAll(
        listOf("Books", "Electronics", "Calculators", "Laptops", "Cycles", "Gaming equipment", "Hostel items", "Other products")
      )
    )
    assertTrue(CampusPresets.groupCategories.containsAll(listOf("Books Exchange", "Hostel Essentials", "Gaming Community", "Sports Community")))
    val stats = AdminDashboardStats(totalStudents = 10, verifiedStudents = 8, liveAuctions = 3, totalGroups = 5, openReports = 1)
    assertEquals(3, stats.liveAuctions)
    assertEquals(5, stats.totalGroups)
  }

  @Test
  fun `sell presets support 8 images, brand new condition, and brand campus fields`() {
    assertEquals(8, CampusPresets.MAX_LISTING_IMAGES)
    assertEquals(listOf("Brand New", "Like New", "Good", "Fair"), CampusPresets.conditions)
    val dto = ListingDto(
      id = "l-brand",
      title = "Casio fx-991EX",
      brand = "Casio",
      campusName = "Main Campus",
      condition = "Brand New",
      sellingPrice = 750.0,
      originalPrice = 1500.0,
    )
    assertEquals("Casio", dto.brand)
    assertEquals("Main Campus", dto.campusName)
    assertEquals("Brand New", dto.condition)
  }
}
