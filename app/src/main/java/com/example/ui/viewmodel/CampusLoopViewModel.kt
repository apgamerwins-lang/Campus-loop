package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AuthPreferences
import com.example.data.local.RememberedCredentials
import com.example.data.model.AdminDashboardStats
import com.example.data.model.AuctionBidWithBidder
import com.example.data.model.AuctionItem
import com.example.data.model.AuctionRulesEngine
import com.example.data.model.CampusChatMessageItem
import com.example.data.model.CampusChatRoomSummary
import com.example.data.model.CampusGroupSummary
import com.example.data.model.CampusPresets
import com.example.data.model.Category
import com.example.data.model.ChatMessageDto
import com.example.data.model.College
import com.example.data.model.ConversationThread
import com.example.data.model.GroupMemberItem
import com.example.data.model.GroupMessageItem
import com.example.data.model.ListingImageDto
import com.example.data.model.MarketplaceFilter
import com.example.data.model.MarketplaceListing
import com.example.data.model.NotificationDto
import com.example.data.model.ReportDto
import com.example.data.model.ReviewWithAuthor
import com.example.data.model.SellMediaSlot
import com.example.data.model.StudentProfile
import com.example.data.model.TransactionDto
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthSessionState
import com.example.data.repository.CommunityAndAuctionRepository
import com.example.data.repository.MarketplaceRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface FeedUiState {
  data object Loading : FeedUiState
  data class Success(val items: List<MarketplaceListing>) : FeedUiState
  data class Error(val message: String) : FeedUiState
}

data class CampusLoopUiState(
  val isSupabaseConfigured: Boolean = false,
  val isSessionChecking: Boolean = true,
  val isAuthLoading: Boolean = false,
  val currentUserId: String? = null,
  val currentUserEmail: String? = null,
  val currentProfile: StudentProfile? = null,
  val rememberedCredentials: RememberedCredentials = RememberedCredentials(),
  val pendingEmailVerification: String? = null,
  val colleges: List<College> = CampusPresets.defaultColleges,
  val categories: List<Category> = CampusPresets.defaultCategories,
  val feedState: FeedUiState = FeedUiState.Loading,
  val exploreState: FeedUiState = FeedUiState.Loading,
  val filter: MarketplaceFilter = MarketplaceFilter(),
  val recentlyViewedIds: List<String> = emptyList(),
  val selectedListing: MarketplaceListing? = null,
  val isDetailLoading: Boolean = false,
  val myListings: List<MarketplaceListing> = emptyList(),
  val wishlistListings: List<MarketplaceListing> = emptyList(),
  val blockedUserIds: Set<String> = emptySet(),
  // Messaging Hub & Private Chat
  val conversations: List<ConversationThread> = emptyList(),
  val activeConversation: ConversationThread? = null,
  val activeMessages: List<ChatMessageDto> = emptyList(),
  // Campus Chat (Part 1)
  val campusRooms: List<CampusChatRoomSummary> = emptyList(),
  val activeCampusRoom: CampusChatRoomSummary? = null,
  val activeCampusMessages: List<CampusChatMessageItem> = emptyList(),
  val isCampusChatLoading: Boolean = false,
  // Student Groups (Part 2)
  val groups: List<CampusGroupSummary> = emptyList(),
  val activeGroup: CampusGroupSummary? = null,
  val activeGroupMembers: List<GroupMemberItem> = emptyList(),
  val activeGroupMessages: List<GroupMessageItem> = emptyList(),
  val inviteSearchResults: List<StudentProfile> = emptyList(),
  val isGroupLoading: Boolean = false,
  // Auction Centre (Part 3)
  val auctions: List<AuctionItem> = emptyList(),
  val isAuctionsLoading: Boolean = false,
  val activeAuction: AuctionItem? = null,
  val activeAuctionBids: List<AuctionBidWithBidder> = emptyList(),
  val isAuctionDetailLoading: Boolean = false,
  // Notifications & Reviews
  val notifications: List<NotificationDto> = emptyList(),
  val myReviews: List<ReviewWithAuthor> = emptyList(),
  val eligibleReviewTxns: List<TransactionDto> = emptyList(),
  val viewedPublicProfile: StudentProfile? = null,
  val viewedPublicListings: List<MarketplaceListing> = emptyList(),
  val viewedPublicReviews: List<ReviewWithAuthor> = emptyList(),
  // Admin Console
  val adminStats: AdminDashboardStats = AdminDashboardStats(),
  val adminReports: List<ReportDto> = emptyList(),
  val adminStudents: List<StudentProfile> = emptyList(),
  val adminListings: List<MarketplaceListing> = emptyList(),
  val isActionBusy: Boolean = false,
  val uploadProgress: Float? = null,
  val uploadStatusText: String? = null,
  val snackbarMessage: String? = null,
  val authErrorMessage: String? = null,
) {
  val isSignedIn: Boolean
    get() = currentUserId != null

  val unreadNotificationsCount: Int
    get() = notifications.count { !it.isRead }

  val unreadPrivateCount: Int
    get() = conversations.sumOf { it.unreadCount }

  val unreadCampusChatCount: Int
    get() = campusRooms.sumOf { it.unreadCount }

  val unreadGroupsCount: Int
    get() = groups.sumOf { it.unreadCount }

  val unreadMessagesCount: Int
    get() = unreadPrivateCount + unreadCampusChatCount + unreadGroupsCount

  val liveAuctionsCount: Int
    get() = auctions.count { it.effectiveStatus() == com.example.data.model.AuctionStatus.LIVE }

  val popularListings: List<MarketplaceListing>
    get() =
      (feedState as? FeedUiState.Success)
        ?.items
        ?.sortedByDescending { it.listing.viewCount }
        ?.take(6)
        .orEmpty()

  val recentlyViewedListings: List<MarketplaceListing>
    get() {
      val all = (feedState as? FeedUiState.Success)?.items.orEmpty().associateBy { it.listing.id }
      return recentlyViewedIds.mapNotNull { all[it] }
    }
}

class CampusLoopViewModel(
  private val authRepo: AuthRepository = AuthRepository(),
  private val marketRepo: MarketplaceRepository = MarketplaceRepository(),
  private val communityRepo: CommunityAndAuctionRepository = CommunityAndAuctionRepository(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(CampusLoopUiState(isSupabaseConfigured = authRepo.isConfigured))
  val uiState: StateFlow<CampusLoopUiState> = _uiState.asStateFlow()

  private var chatSubscriptionJob: Job? = null
  private var campusChatSubscriptionJob: Job? = null
  private var groupSubscriptionJob: Job? = null
  private var auctionSubscriptionJob: Job? = null
  private var notifSubscriptionJob: Job? = null
  private var searchFilterJob: Job? = null

  init {
    observeSession()
    loadReferenceData()
  }

  override fun onCleared() {
    super.onCleared()
    cancelRealtimeSubscriptions()
  }

  private fun cancelRealtimeSubscriptions() {
    chatSubscriptionJob?.cancel()
    campusChatSubscriptionJob?.cancel()
    groupSubscriptionJob?.cancel()
    auctionSubscriptionJob?.cancel()
    notifSubscriptionJob?.cancel()
  }

  private fun observeSession() {
    if (!authRepo.isConfigured) {
      _uiState.update { it.copy(isSessionChecking = false) }
      return
    }
    viewModelScope.launch {
      authRepo.observeAuthSession().collect { sessionState ->
        when (sessionState) {
          AuthSessionState.Initializing -> {
            _uiState.update { it.copy(isSessionChecking = true) }
          }
          is AuthSessionState.Authenticated -> {
            _uiState.update {
              it.copy(
                isSessionChecking = false,
                currentUserId = sessionState.userId,
                currentUserEmail = authRepo.currentUserEmail(),
              )
            }
            loadSignedInUserData(sessionState.userId)
            startNotificationRealtime(sessionState.userId)
          }
          AuthSessionState.Unauthenticated -> {
            cancelRealtimeSubscriptions()
            _uiState.update {
              it.copy(
                isSessionChecking = false,
                currentUserId = null,
                currentUserEmail = null,
                currentProfile = null,
                myListings = emptyList(),
                wishlistListings = emptyList(),
                blockedUserIds = emptySet(),
                conversations = emptyList(),
                activeConversation = null,
                activeMessages = emptyList(),
                campusRooms = emptyList(),
                activeCampusRoom = null,
                activeCampusMessages = emptyList(),
                groups = emptyList(),
                activeGroup = null,
                activeGroupMembers = emptyList(),
                activeGroupMessages = emptyList(),
                auctions = emptyList(),
                activeAuction = null,
                activeAuctionBids = emptyList(),
                notifications = emptyList(),
                myReviews = emptyList(),
                eligibleReviewTxns = emptyList(),
              )
            }
          }
        }
      }
    }
  }

  private fun startNotificationRealtime(userId: String) {
    notifSubscriptionJob?.cancel()
    notifSubscriptionJob = viewModelScope.launch {
      marketRepo.observeNotificationsRealtime(userId).collect { notif ->
        _uiState.update { state ->
          if (state.notifications.any { it.id == notif.id }) state
          else state.copy(notifications = listOf(notif) + state.notifications)
        }
      }
    }
  }

  fun loadRememberedCredentials(context: Context) {
    viewModelScope.launch {
      AuthPreferences.observe(context).collect { creds ->
        _uiState.update { it.copy(rememberedCredentials = creds) }
      }
    }
  }

  fun saveRememberMe(context: Context, rememberMe: Boolean, email: String) {
    viewModelScope.launch {
      AuthPreferences.save(context, rememberMe, email)
    }
  }

  private fun loadReferenceData() {
    viewModelScope.launch {
      val cols = authRepo.fetchColleges()
      val cats = marketRepo.fetchCategories()
      _uiState.update { it.copy(colleges = cols, categories = cats) }
    }
  }

  private fun loadSignedInUserData(userId: String) {
    viewModelScope.launch {
      val profile = authRepo.fetchProfile(userId)
      if (profile?.isSuspended == true) {
        authRepo.signOut()
        _uiState.update {
          it.copy(authErrorMessage = "Your CampusLoop account is suspended. Contact campus moderation.")
        }
        return@launch
      }
      authRepo.heartbeatPresence()
      _uiState.update { it.copy(currentProfile = profile) }
      refreshUserCollections(userId, profile)
      refreshMarketplace()
      refreshAuctions()
    }
  }

  fun refreshUserCollections(
    userId: String = _uiState.value.currentUserId ?: "",
    profileOverride: StudentProfile? = _uiState.value.currentProfile,
  ) {
    if (userId.isBlank()) return
    viewModelScope.launch {
      val myListings = marketRepo.fetchUserListings(userId, userId).getOrDefault(_uiState.value.myListings)
      val wishlist = marketRepo.fetchWishlistedListings(userId).getOrDefault(_uiState.value.wishlistListings)
      val convs = marketRepo.fetchConversations(userId).getOrDefault(_uiState.value.conversations)
      val notifs = marketRepo.fetchNotifications(userId).getOrDefault(_uiState.value.notifications)
      val reviews = marketRepo.fetchUserReviews(userId).getOrDefault(_uiState.value.myReviews)
      val eligibleTxns = marketRepo.fetchEligibleTransactionsForReview(userId).getOrDefault(_uiState.value.eligibleReviewTxns)
      val blockedIds = marketRepo.fetchBlockedUserIds(userId)
      val rooms = if (profileOverride != null) {
        communityRepo.ensureAndFetchCampusRooms(profileOverride).getOrDefault(_uiState.value.campusRooms)
      } else emptyList()
      val groups = communityRepo.fetchGroups(userId).getOrDefault(_uiState.value.groups)

      _uiState.update {
        it.copy(
          myListings = myListings,
          wishlistListings = wishlist,
          conversations = convs,
          notifications = notifs,
          myReviews = reviews,
          eligibleReviewTxns = eligibleTxns,
          blockedUserIds = blockedIds,
          campusRooms = rooms,
          groups = groups,
        )
      }
    }
  }

  fun refreshMarketplace() {
    viewModelScope.launch {
      _uiState.update { it.copy(feedState = FeedUiState.Loading, exploreState = FeedUiState.Loading) }
      val uid = _uiState.value.currentUserId
      val homeResult = marketRepo.fetchMarketplaceFeed(MarketplaceFilter(), uid)
      val exploreResult = marketRepo.fetchMarketplaceFeed(_uiState.value.filter, uid)

      _uiState.update { state ->
        state.copy(
          feedState = homeResult.fold(
            onSuccess = { FeedUiState.Success(it) },
            onFailure = { FeedUiState.Error(it.localizedMessage ?: "Failed to load campus feed") },
          ),
          exploreState = exploreResult.fold(
            onSuccess = { FeedUiState.Success(it) },
            onFailure = { FeedUiState.Error(it.localizedMessage ?: "Failed to filter listings") },
          ),
        )
      }
    }
  }

  fun updateFilter(transform: (MarketplaceFilter) -> MarketplaceFilter) {
    val previous = _uiState.value.filter
    val updated = transform(previous)
    _uiState.update { it.copy(filter = updated) }
    searchFilterJob?.cancel()
    searchFilterJob = viewModelScope.launch {
      // Debounce rapid text typing; immediate for chip/sheet selections
      if (previous.query != updated.query) delay(280)
      _uiState.update { it.copy(exploreState = FeedUiState.Loading) }
      val res = marketRepo.fetchMarketplaceFeed(updated, _uiState.value.currentUserId)
      _uiState.update { state ->
        state.copy(
          exploreState = res.fold(
            onSuccess = { FeedUiState.Success(it) },
            onFailure = { FeedUiState.Error(it.localizedMessage ?: "Search error") },
          )
        )
      }
    }
  }

  fun clearFilters() = updateFilter { MarketplaceFilter() }

  // --- AUTH ---

  fun signIn(email: String, password: String, onSuccess: () -> Unit) {
    viewModelScope.launch {
      _uiState.update { it.copy(isAuthLoading = true, authErrorMessage = null) }
      val result = authRepo.signIn(email, password)
      _uiState.update { it.copy(isAuthLoading = false) }
      result.fold(
        onSuccess = { profile ->
          _uiState.update {
            it.copy(
              currentProfile = profile,
              pendingEmailVerification = null,
              snackbarMessage = "Welcome back${profile?.fullName?.let { n -> ", $n" } ?: ""}!",
            )
          }
          onSuccess()
        },
        onFailure = { err ->
          _uiState.update { it.copy(authErrorMessage = err.localizedMessage ?: "Sign in failed") }
        },
      )
    }
  }

  fun signUp(
    context: Context,
    fullName: String,
    email: String,
    password: String,
    college: College?,
    customCollegeName: String,
    course: String,
    branch: String,
    academicYear: String,
    avatarUri: Uri?,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isAuthLoading = true, authErrorMessage = null) }
      val result = authRepo.signUpStudent(
        context = context,
        fullName = fullName,
        emailInput = email,
        passwordInput = password,
        college = college,
        customCollegeName = customCollegeName,
        course = course,
        branch = branch,
        academicYear = academicYear,
        avatarUri = avatarUri,
      )
      _uiState.update { it.copy(isAuthLoading = false) }
      result.fold(
        onSuccess = { immediateSession ->
          if (immediateSession) {
            _uiState.update { it.copy(snackbarMessage = "Student account created!") }
            onSuccess()
          } else {
            _uiState.update {
              it.copy(
                pendingEmailVerification = email.trim(),
                snackbarMessage = "Verification link sent to ${email.trim()}. Verify your email then log in.",
              )
            }
          }
        },
        onFailure = { err ->
          _uiState.update { it.copy(authErrorMessage = err.localizedMessage ?: "Registration failed") }
        },
      )
    }
  }

  fun sendPasswordReset(email: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isAuthLoading = true, authErrorMessage = null) }
      val res = authRepo.sendPasswordReset(email)
      _uiState.update { state ->
        state.copy(
          isAuthLoading = false,
          snackbarMessage = res.fold(
            onSuccess = { "Password reset link sent to $email" },
            onFailure = { it.localizedMessage ?: "Failed to send reset link" },
          ),
        )
      }
    }
  }

  fun resendVerificationEmail(email: String) {
    viewModelScope.launch {
      val res = authRepo.resendVerificationEmail(email)
      _uiState.update { state ->
        state.copy(
          snackbarMessage = res.fold(
            onSuccess = { "Verification email resent to $email" },
            onFailure = { it.localizedMessage ?: "Could not resend email" },
          )
        )
      }
    }
  }

  fun signOut(onDone: () -> Unit) {
    viewModelScope.launch {
      cancelRealtimeSubscriptions()
      authRepo.signOut()
      _uiState.update { it.copy(snackbarMessage = "Logged out") }
      onDone()
    }
  }

  fun updateProfile(
    context: Context,
    fullName: String,
    college: College?,
    collegeNameFallback: String,
    course: String,
    branch: String,
    academicYear: String,
    bio: String,
    newAvatarUri: Uri?,
  ) {
    val uid = _uiState.value.currentUserId ?: return
    val existingAvatar = _uiState.value.currentProfile?.avatarUrl
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true) }
      val res = authRepo.updateProfile(
        context = context,
        userId = uid,
        fullName = fullName,
        college = college,
        collegeNameFallback = collegeNameFallback,
        course = course,
        branch = branch,
        academicYear = academicYear,
        bio = bio,
        existingAvatarUrl = existingAvatar,
        newAvatarUri = newAvatarUri,
      )
      _uiState.update { state ->
        state.copy(
          isActionBusy = false,
          currentProfile = res.getOrNull() ?: state.currentProfile,
          snackbarMessage = res.fold(
            onSuccess = { "Profile updated" },
            onFailure = { it.localizedMessage ?: "Update failed" },
          ),
        )
      }
      res.getOrNull()?.let { refreshUserCollections(uid, it) }
    }
  }

  // --- LISTINGS & DETAILS ---

  fun loadListingDetail(listingId: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isDetailLoading = true) }
      val res = marketRepo.fetchListingById(listingId, _uiState.value.currentUserId)
      marketRepo.incrementViewCount(listingId)
      _uiState.update { state ->
        val updatedRecent = (listOf(listingId) + state.recentlyViewedIds.filterNot { it == listingId }).take(8)
        state.copy(
          isDetailLoading = false,
          selectedListing = res.getOrNull(),
          recentlyViewedIds = updatedRecent,
          snackbarMessage = res.exceptionOrNull()?.localizedMessage,
        )
      }
    }
  }

  fun createListing(
    context: Context,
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
    publishImmediately: Boolean,
    onSuccess: (String) -> Unit,
  ) {
    val profile = _uiState.value.currentProfile ?: run {
      _uiState.update { it.copy(snackbarMessage = "Complete your student profile before posting.") }
      return
    }
    val categoryId = _uiState.value.categories.firstOrNull { it.name == categoryName }?.id
    val collegeId = _uiState.value.colleges.firstOrNull { it.name.equals(collegeName.trim(), ignoreCase = true) }?.id
      ?: profile.collegeId
    val totalLocal = mediaSlots.count { it is SellMediaSlot.Local }
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isActionBusy = true,
          uploadProgress = if (totalLocal > 0) 0.05f else null,
          uploadStatusText = if (totalLocal > 0) "Starting upload ($totalLocal photos)..." else "Saving listing...",
        )
      }
      val res = marketRepo.createListing(
        context = context,
        sellerProfile = profile,
        title = title,
        brand = brand,
        description = description,
        collegeId = collegeId,
        collegeName = collegeName,
        campusName = campusName,
        categoryId = categoryId,
        categoryName = categoryName,
        sellingPrice = sellingPrice,
        originalPrice = originalPrice,
        condition = condition,
        isNegotiable = isNegotiable,
        meetupLocation = meetupLocation,
        contactPreference = contactPreference,
        academicTag = academicTag,
        mediaSlots = mediaSlots,
        publishImmediately = publishImmediately,
        onUploadProgress = { completed, total, statusText ->
          val progress = if (total > 0) (completed.toFloat() / total.toFloat()).coerceIn(0.05f, 1f) else null
          _uiState.update { it.copy(uploadProgress = progress, uploadStatusText = statusText) }
        },
      )
      _uiState.update { it.copy(isActionBusy = false, uploadProgress = null, uploadStatusText = null) }
      res.fold(
        onSuccess = { created ->
          _uiState.update {
            it.copy(
              selectedListing = created,
              snackbarMessage = if (publishImmediately) "Listing published to campus!" else "Saved as draft",
            )
          }
          refreshMarketplace()
          refreshUserCollections(profile.id)
          onSuccess(created.listing.id)
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Failed to create listing") }
        },
      )
    }
  }

  fun updateExistingListing(
    context: Context,
    listingId: String,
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
    status: String,
    mediaSlots: List<SellMediaSlot>,
    removedImages: List<ListingImageDto>,
    onSuccess: () -> Unit,
  ) {
    val uid = _uiState.value.currentUserId ?: return
    val categoryId = _uiState.value.categories.firstOrNull { it.name == categoryName }?.id
    val collegeId = _uiState.value.colleges.firstOrNull { it.name.equals(collegeName.trim(), ignoreCase = true) }?.id
      ?: _uiState.value.currentProfile?.collegeId
    val totalLocal = mediaSlots.count { it is SellMediaSlot.Local }
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isActionBusy = true,
          uploadProgress = if (totalLocal > 0) 0.05f else null,
          uploadStatusText = if (totalLocal > 0) "Uploading $totalLocal new photo(s)..." else "Updating listing...",
        )
      }
      val res = marketRepo.updateListing(
        context = context,
        sellerId = uid,
        listingId = listingId,
        title = title,
        brand = brand,
        description = description,
        collegeId = collegeId,
        collegeName = collegeName,
        campusName = campusName,
        categoryId = categoryId,
        categoryName = categoryName,
        sellingPrice = sellingPrice,
        originalPrice = originalPrice,
        condition = condition,
        isNegotiable = isNegotiable,
        meetupLocation = meetupLocation,
        contactPreference = contactPreference,
        academicTag = academicTag,
        status = status,
        mediaSlots = mediaSlots,
        removedImages = removedImages,
        onUploadProgress = { completed, total, statusText ->
          val progress = if (total > 0) (completed.toFloat() / total.toFloat()).coerceIn(0.05f, 1f) else null
          _uiState.update { it.copy(uploadProgress = progress, uploadStatusText = statusText) }
        },
      )
      _uiState.update { it.copy(isActionBusy = false, uploadProgress = null, uploadStatusText = null) }
      res.fold(
        onSuccess = {
          _uiState.update { it.copy(snackbarMessage = "Listing updated") }
          refreshMarketplace()
          refreshUserCollections(uid)
          loadListingDetail(listingId)
          onSuccess()
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Update failed") }
        },
      )
    }
  }

  fun changeListingStatus(listingId: String, newStatus: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true) }
      val res = marketRepo.updateListingStatus(listingId, newStatus)
      _uiState.update { it.copy(isActionBusy = false) }
      res.fold(
        onSuccess = {
          _uiState.update { it.copy(snackbarMessage = "Listing marked $newStatus") }
          loadListingDetail(listingId)
          refreshMarketplace()
          refreshUserCollections()
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Status update failed") }
        },
      )
    }
  }

  fun markAsSoldWithBuyer(listing: MarketplaceListing, buyerId: String, agreedPrice: Double) {
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true) }
      val res = marketRepo.markListingAsSold(listing.listing, buyerId, agreedPrice)
      _uiState.update { it.copy(isActionBusy = false) }
      res.fold(
        onSuccess = {
          _uiState.update { it.copy(snackbarMessage = "Marked as sold! Transaction recorded.") }
          loadListingDetail(listing.listing.id)
          refreshMarketplace()
          refreshUserCollections()
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Could not mark sold") }
        },
      )
    }
  }

  fun deleteListing(listingId: String, onDeleted: () -> Unit) {
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true) }
      val res = marketRepo.deleteListing(listingId)
      _uiState.update { it.copy(isActionBusy = false) }
      res.fold(
        onSuccess = {
          _uiState.update { it.copy(selectedListing = null, snackbarMessage = "Listing deleted") }
          refreshMarketplace()
          refreshUserCollections()
          onDeleted()
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Delete failed") }
        },
      )
    }
  }

  fun toggleWishlist(listing: MarketplaceListing) {
    val uid = _uiState.value.currentUserId ?: run {
      _uiState.update { it.copy(snackbarMessage = "Sign in to save items to your wishlist") }
      return
    }
    viewModelScope.launch {
      val res = marketRepo.toggleWishlist(uid, listing.listing.id, listing.isWishlisted)
      res.fold(
        onSuccess = { nowSaved ->
          _uiState.update { state ->
            val updateItem: (MarketplaceListing) -> MarketplaceListing = {
              if (it.listing.id == listing.listing.id) it.copy(isWishlisted = nowSaved) else it
            }
            state.copy(
              selectedListing = state.selectedListing?.let(updateItem),
              feedState = (state.feedState as? FeedUiState.Success)?.let {
                FeedUiState.Success(it.items.map(updateItem))
              } ?: state.feedState,
              exploreState = (state.exploreState as? FeedUiState.Success)?.let {
                FeedUiState.Success(it.items.map(updateItem))
              } ?: state.exploreState,
              snackbarMessage = if (nowSaved) "Saved to wishlist" else "Removed from wishlist",
            )
          }
          refreshUserCollections(uid)
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Wishlist error") }
        },
      )
    }
  }

  // --- PRIVATE PRODUCT & AUCTION CHAT (Part 4 & Part 5) ---

  fun startChatFromListing(
    listing: MarketplaceListing,
    initialOfferAmount: Double? = null,
    context: Context? = null,
    onOpenThread: (String) -> Unit,
  ) {
    val uid = _uiState.value.currentUserId ?: run {
      _uiState.update { it.copy(snackbarMessage = "Please sign in to chat with the seller.") }
      return
    }
    if (uid == listing.listing.sellerId) {
      _uiState.update { it.copy(snackbarMessage = "You cannot contact yourself about your own listing.") }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true) }
      val res = marketRepo.getOrCreateConversation(listing, uid)
      _uiState.update { it.copy(isActionBusy = false) }
      res.fold(
        onSuccess = { conv ->
          if (initialOfferAmount != null && context != null) {
            marketRepo.sendMessage(
              context = context,
              conversationId = conv.id,
              senderId = uid,
              body = "Hi! Would you consider an offer of ${com.example.data.model.Formatters.formatInr(initialOfferAmount)}?",
              offerAmount = initialOfferAmount,
            )
          }
          refreshUserCollections(uid)
          onOpenThread(conv.id)
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Could not start chat") }
        },
      )
    }
  }

  fun startChatFromAuction(auctionItem: AuctionItem, onOpenThread: (String) -> Unit) {
    val uid = _uiState.value.currentUserId ?: return
    val a = auctionItem.auction
    val targetBuyerId = when {
      uid == a.sellerId && a.winnerId != null -> a.winnerId
      uid != a.sellerId -> uid
      else -> {
        _uiState.update { it.copy(snackbarMessage = "No winning bidder assigned yet.") }
        return
      }
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true) }
      val res = marketRepo.getOrCreateAuctionConversation(a, auctionItem.primaryImageUrl, targetBuyerId)
      _uiState.update { it.copy(isActionBusy = false) }
      res.fold(
        onSuccess = { conv ->
          refreshUserCollections(uid)
          onOpenThread(conv.id)
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Could not open auction chat") }
        },
      )
    }
  }

  fun openConversation(conversationId: String) {
    val uid = _uiState.value.currentUserId ?: return
    chatSubscriptionJob?.cancel()
    viewModelScope.launch {
      val convs = marketRepo.fetchConversations(uid).getOrDefault(_uiState.value.conversations)
      val thread = convs.firstOrNull { it.conversation.id == conversationId }
      val messages = marketRepo.fetchMessages(conversationId).getOrDefault(emptyList())
      marketRepo.markMessagesAsRead(conversationId, uid)
      _uiState.update {
        it.copy(
          conversations = convs,
          activeConversation = thread,
          activeMessages = messages,
        )
      }
      chatSubscriptionJob = viewModelScope.launch {
        marketRepo.observeIncomingMessages(conversationId).collect { incoming ->
          _uiState.update { state ->
            if (state.activeMessages.any { it.id == incoming.id }) state
            else state.copy(activeMessages = state.activeMessages + incoming)
          }
          marketRepo.markMessagesAsRead(conversationId, uid)
        }
      }
    }
  }

  fun closeConversation() {
    chatSubscriptionJob?.cancel()
    chatSubscriptionJob = null
    _uiState.update { it.copy(activeConversation = null, activeMessages = emptyList()) }
    refreshUserCollections()
  }

  fun sendMessage(
    context: Context,
    conversationId: String,
    text: String,
    imageUri: Uri? = null,
    offerAmount: Double? = null,
    replyToId: String? = null,
    replyPreview: String? = null,
  ) {
    val uid = _uiState.value.currentUserId ?: return
    val trimmed = text.trim()
    if (trimmed.isBlank() && imageUri == null && offerAmount == null) return
    viewModelScope.launch {
      val res = marketRepo.sendMessage(context, conversationId, uid, trimmed, imageUri, offerAmount, replyToId, replyPreview)
      res.fold(
        onSuccess = { msg ->
          _uiState.update { state ->
            if (state.activeMessages.any { it.id == msg.id }) state
            else state.copy(activeMessages = state.activeMessages + msg)
          }
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Message failed") }
        },
      )
    }
  }

  fun editPrivateMessage(conversationId: String, messageId: String, newBody: String) {
    if (newBody.isBlank()) return
    viewModelScope.launch {
      marketRepo.editPrivateMessage(messageId, newBody).onSuccess {
        openConversation(conversationId)
      }
    }
  }

  fun deletePrivateMessage(conversationId: String, messageId: String) {
    viewModelScope.launch {
      marketRepo.softDeletePrivateMessage(messageId).onSuccess {
        openConversation(conversationId)
      }
    }
  }

  fun toggleBlockConversation(conversationId: String, peerId: String?, block: Boolean) {
    val uid = _uiState.value.currentUserId ?: return
    viewModelScope.launch {
      val res = marketRepo.toggleBlockConversation(conversationId, uid, peerId, block)
      res.fold(
        onSuccess = {
          _uiState.update { it.copy(snackbarMessage = if (block) "User blocked" else "User unblocked") }
          openConversation(conversationId)
          refreshUserCollections(uid)
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Action failed") }
        },
      )
    }
  }

  fun toggleBlockUser(targetUserId: String, block: Boolean) {
    val uid = _uiState.value.currentUserId ?: return
    viewModelScope.launch {
      val res = marketRepo.toggleUserBlock(uid, targetUserId, block)
      res.fold(
        onSuccess = {
          _uiState.update { state ->
            val updated = if (block) state.blockedUserIds + targetUserId else state.blockedUserIds - targetUserId
            state.copy(
              blockedUserIds = updated,
              snackbarMessage = if (block) "Blocked user's messages" else "User unblocked",
            )
          }
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Failed to update block list") }
        },
      )
    }
  }

  // --- PART 1: CAMPUS CHAT ---

  fun refreshCampusRooms() {
    val profile = _uiState.value.currentProfile ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isCampusChatLoading = true) }
      val res = communityRepo.ensureAndFetchCampusRooms(profile)
      _uiState.update { state ->
        state.copy(
          isCampusChatLoading = false,
          campusRooms = res.getOrDefault(state.campusRooms),
          snackbarMessage = res.exceptionOrNull()?.localizedMessage,
        )
      }
    }
  }

  fun openCampusRoom(roomId: String) {
    val uid = _uiState.value.currentUserId ?: return
    campusChatSubscriptionJob?.cancel()
    viewModelScope.launch {
      _uiState.update { it.copy(isCampusChatLoading = true) }
      val rooms = _uiState.value.campusRooms.ifEmpty {
        _uiState.value.currentProfile?.let { communityRepo.ensureAndFetchCampusRooms(it).getOrDefault(emptyList()) } ?: emptyList()
      }
      val summary = rooms.firstOrNull { it.room.id == roomId }
      val msgs = communityRepo.fetchCampusRoomMessages(roomId).getOrDefault(emptyList())
      communityRepo.markCampusRoomRead(roomId, uid)

      _uiState.update {
        it.copy(
          isCampusChatLoading = false,
          campusRooms = rooms.map { r -> if (r.room.id == roomId) r.copy(unreadCount = 0) else r },
          activeCampusRoom = summary,
          activeCampusMessages = msgs,
        )
      }

      campusChatSubscriptionJob = viewModelScope.launch {
        communityRepo.observeCampusRoomMessages(roomId).collect { incoming ->
          val item = communityRepo.hydrateCampusMessages(listOf(incoming)).firstOrNull() ?: return@collect
          _uiState.update { state ->
            if (state.activeCampusMessages.any { it.message.id == incoming.id }) state
            else state.copy(activeCampusMessages = state.activeCampusMessages + item)
          }
          communityRepo.markCampusRoomRead(roomId, uid)
        }
      }
    }
  }

  fun closeCampusRoom() {
    campusChatSubscriptionJob?.cancel()
    campusChatSubscriptionJob = null
    _uiState.update { it.copy(activeCampusRoom = null, activeCampusMessages = emptyList()) }
    refreshCampusRooms()
  }

  fun sendCampusMessage(roomId: String, body: String, replyToId: String? = null, replyPreview: String? = null) {
    val uid = _uiState.value.currentUserId ?: return
    if (body.isBlank()) return
    viewModelScope.launch {
      val res = communityRepo.sendCampusMessage(roomId, uid, body, replyToId, replyPreview)
      res.fold(
        onSuccess = { dto ->
          val item = CampusChatMessageItem(message = dto, sender = _uiState.value.currentProfile)
          _uiState.update { state ->
            if (state.activeCampusMessages.any { it.message.id == dto.id }) state
            else state.copy(activeCampusMessages = state.activeCampusMessages + item)
          }
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Failed to send message") }
        },
      )
    }
  }

  fun editCampusMessage(roomId: String, messageId: String, newBody: String) {
    if (newBody.isBlank()) return
    viewModelScope.launch {
      communityRepo.editCampusMessage(messageId, newBody).onSuccess { openCampusRoom(roomId) }
    }
  }

  fun deleteCampusMessage(roomId: String, messageId: String) {
    viewModelScope.launch {
      communityRepo.softDeleteCampusMessage(messageId).onSuccess { openCampusRoom(roomId) }
    }
  }

  // --- PART 2: STUDENT GROUPS ---

  fun refreshGroups() {
    val uid = _uiState.value.currentUserId ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isGroupLoading = true) }
      val res = communityRepo.fetchGroups(uid)
      _uiState.update { state ->
        state.copy(
          isGroupLoading = false,
          groups = res.getOrDefault(state.groups),
          snackbarMessage = res.exceptionOrNull()?.localizedMessage,
        )
      }
    }
  }

  fun createGroup(
    context: Context,
    name: String,
    description: String,
    category: String,
    isPrivate: Boolean,
    avatarUri: Uri?,
    onCreated: (String) -> Unit,
  ) {
    val creator = _uiState.value.currentProfile ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true) }
      val res = communityRepo.createGroup(context, creator, name, description, category, isPrivate, avatarUri)
      _uiState.update { it.copy(isActionBusy = false) }
      res.fold(
        onSuccess = { grp ->
          _uiState.update { it.copy(snackbarMessage = "Group \"${grp.name}\" created!") }
          refreshGroups()
          onCreated(grp.id)
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Group creation failed") }
        },
      )
    }
  }

  fun joinOrRequestGroup(summary: CampusGroupSummary) {
    val uid = _uiState.value.currentUserId ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true) }
      val res = communityRepo.joinOrRequestGroup(summary.group, uid)
      _uiState.update { it.copy(isActionBusy = false) }
      res.fold(
        onSuccess = { status ->
          _uiState.update {
            it.copy(
              snackbarMessage = if (status == "active") "Joined ${summary.group.name}!" else "Join request sent to group admins.",
            )
          }
          refreshGroups()
          if (_uiState.value.activeGroup?.group?.id == summary.group.id) {
            openGroupDetail(summary.group.id)
          }
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Failed to join group") }
        },
      )
    }
  }

  fun respondToGroupInvite(groupId: String, accept: Boolean) {
    val uid = _uiState.value.currentUserId ?: return
    viewModelScope.launch {
      communityRepo.respondToGroupInvite(groupId, uid, accept).onSuccess {
        _uiState.update { it.copy(snackbarMessage = if (accept) "Invitation accepted" else "Invitation declined") }
        refreshGroups()
        if (accept) openGroupDetail(groupId)
      }
    }
  }

  fun leaveGroup(groupId: String, onLeft: () -> Unit = {}) {
    val uid = _uiState.value.currentUserId ?: return
    viewModelScope.launch {
      communityRepo.leaveGroup(groupId, uid).onSuccess {
        _uiState.update { it.copy(snackbarMessage = "Left group") }
        refreshGroups()
        onLeft()
      }
    }
  }

  fun openGroupDetail(groupId: String) {
    val uid = _uiState.value.currentUserId ?: return
    groupSubscriptionJob?.cancel()
    viewModelScope.launch {
      _uiState.update { it.copy(isGroupLoading = true) }
      val allGroups = communityRepo.fetchGroups(uid).getOrDefault(_uiState.value.groups)
      val summary = allGroups.firstOrNull { it.group.id == groupId }
      val members = communityRepo.fetchGroupMembers(groupId).getOrDefault(emptyList())
      val msgs = if (summary?.isJoined == true) {
        communityRepo.markGroupRead(groupId, uid)
        communityRepo.fetchGroupMessages(groupId).getOrDefault(emptyList())
      } else emptyList()

      _uiState.update {
        it.copy(
          isGroupLoading = false,
          groups = allGroups.map { g -> if (g.group.id == groupId) g.copy(unreadCount = 0) else g },
          activeGroup = summary,
          activeGroupMembers = members,
          activeGroupMessages = msgs,
        )
      }

      if (summary?.isJoined == true) {
        groupSubscriptionJob = viewModelScope.launch {
          communityRepo.observeGroupMessages(groupId).collect { incoming ->
            val item = communityRepo.hydrateGroupMessages(listOf(incoming)).firstOrNull() ?: return@collect
            _uiState.update { state ->
              if (state.activeGroupMessages.any { it.message.id == incoming.id }) state
              else state.copy(activeGroupMessages = state.activeGroupMessages + item)
            }
            communityRepo.markGroupRead(groupId, uid)
          }
        }
      }
    }
  }

  fun closeGroupDetail() {
    groupSubscriptionJob?.cancel()
    groupSubscriptionJob = null
    _uiState.update {
      it.copy(activeGroup = null, activeGroupMembers = emptyList(), activeGroupMessages = emptyList())
    }
    refreshGroups()
  }

  fun sendGroupMessage(
    context: Context,
    groupId: String,
    messageType: String = "text",
    body: String,
    sharedListing: MarketplaceListing? = null,
    imageUri: Uri? = null,
    replyToId: String? = null,
    replyPreview: String? = null,
  ) {
    val uid = _uiState.value.currentUserId ?: return
    if (body.isBlank() && sharedListing == null && imageUri == null) return
    viewModelScope.launch {
      val res = communityRepo.sendGroupMessage(
        context = context,
        groupId = groupId,
        senderId = uid,
        messageType = messageType,
        body = body,
        sharedListing = sharedListing,
        imageUri = imageUri,
        replyToId = replyToId,
        replyPreview = replyPreview,
      )
      res.fold(
        onSuccess = { dto ->
          val item = GroupMessageItem(message = dto, sender = _uiState.value.currentProfile)
          _uiState.update { state ->
            if (state.activeGroupMessages.any { it.message.id == dto.id }) state
            else state.copy(activeGroupMessages = state.activeGroupMessages + item)
          }
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Failed to post in group") }
        },
      )
    }
  }

  fun shareListingInGroup(context: Context, groupId: String, listing: MarketplaceListing, note: String = "") {
    val uid = _uiState.value.currentUserId ?: return
    viewModelScope.launch {
      val msgBody = note.ifBlank { "Shared a campus listing in the group" }
      val res = communityRepo.sendGroupMessage(
        context = context,
        groupId = groupId,
        senderId = uid,
        messageType = "listing",
        body = msgBody,
        sharedListing = listing,
      )
      _uiState.update { state ->
        state.copy(
          snackbarMessage = res.fold(
            onSuccess = { "Product shared in group!" },
            onFailure = { it.localizedMessage ?: "Could not share to group" },
          )
        )
      }
      refreshGroups()
    }
  }

  fun editGroupMessage(groupId: String, messageId: String, newBody: String) {
    if (newBody.isBlank()) return
    viewModelScope.launch {
      communityRepo.editGroupMessage(messageId, newBody).onSuccess { openGroupDetail(groupId) }
    }
  }

  fun deleteGroupMessage(groupId: String, messageId: String) {
    viewModelScope.launch {
      communityRepo.softDeleteGroupMessage(messageId).onSuccess { openGroupDetail(groupId) }
    }
  }

  fun manageGroupMember(groupId: String, targetUserId: String, newStatus: String? = null, newRole: String? = null) {
    viewModelScope.launch {
      communityRepo.updateGroupMember(groupId, targetUserId, newStatus, newRole).fold(
        onSuccess = {
          _uiState.update { it.copy(snackbarMessage = "Group membership updated") }
          openGroupDetail(groupId)
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Update failed") }
        },
      )
    }
  }

  fun searchStudentsForInvite(query: String) {
    val college = _uiState.value.currentProfile?.collegeName ?: ""
    viewModelScope.launch {
      val res = communityRepo.searchCollegeStudentsForInvite(college, query).getOrDefault(emptyList())
      _uiState.update { it.copy(inviteSearchResults = res) }
    }
  }

  fun inviteStudentToGroup(groupId: String, targetUserId: String) {
    viewModelScope.launch {
      communityRepo.inviteStudentToGroup(groupId, targetUserId).fold(
        onSuccess = {
          _uiState.update { it.copy(snackbarMessage = "Student invited to group") }
          openGroupDetail(groupId)
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Invite failed") }
        },
      )
    }
  }

  // --- PART 3: AUCTION CENTRE ---

  fun refreshAuctions(categoryFilter: String? = null, statusFilter: String? = null) {
    val college = _uiState.value.currentProfile?.collegeName
    viewModelScope.launch {
      _uiState.update { it.copy(isAuctionsLoading = true) }
      val res = communityRepo.fetchAuctions(collegeName = college, categoryFilter = categoryFilter, statusFilter = statusFilter)
      _uiState.update { state ->
        state.copy(
          isAuctionsLoading = false,
          auctions = res.getOrDefault(state.auctions),
          snackbarMessage = res.exceptionOrNull()?.localizedMessage,
        )
      }
    }
  }

  fun openAuctionDetail(auctionId: String) {
    auctionSubscriptionJob?.cancel()
    viewModelScope.launch {
      _uiState.update { it.copy(isAuctionDetailLoading = true) }
      val res = communityRepo.fetchAuctionDetail(auctionId)
      _uiState.update { state ->
        val pair = res.getOrNull()
        state.copy(
          isAuctionDetailLoading = false,
          activeAuction = pair?.first,
          activeAuctionBids = pair?.second.orEmpty(),
          snackbarMessage = res.exceptionOrNull()?.localizedMessage,
        )
      }
      auctionSubscriptionJob = viewModelScope.launch {
        communityRepo.observeAuctionUpdates(auctionId).collect {
          val refreshed = communityRepo.fetchAuctionDetail(auctionId).getOrNull()
          if (refreshed != null) {
            _uiState.update {
              it.copy(activeAuction = refreshed.first, activeAuctionBids = refreshed.second)
            }
          }
        }
      }
    }
  }

  fun closeAuctionDetail() {
    auctionSubscriptionJob?.cancel()
    auctionSubscriptionJob = null
    _uiState.update { it.copy(activeAuction = null, activeAuctionBids = emptyList()) }
    refreshAuctions()
  }

  fun finalizeDueAuctionsNow() {
    viewModelScope.launch {
      communityRepo.finalizeDueAuctions()
      _uiState.value.activeAuction?.auction?.id?.let { id ->
        val pair = communityRepo.fetchAuctionDetail(id).getOrNull()
        if (pair != null) {
          _uiState.update { it.copy(activeAuction = pair.first, activeAuctionBids = pair.second) }
        }
      }
      refreshAuctions()
      refreshUserCollections()
    }
  }

  fun createAuction(
    context: Context,
    listingId: String? = null,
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
    onSuccess: (String) -> Unit,
  ) {
    val seller = _uiState.value.currentProfile ?: run {
      _uiState.update { it.copy(snackbarMessage = "Complete your student profile before creating an auction.") }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true) }
      val res = communityRepo.createAuction(
        context = context,
        seller = seller,
        listingId = listingId,
        title = title,
        description = description,
        categoryName = categoryName,
        condition = condition,
        meetupLocation = meetupLocation,
        startingPrice = startingPrice,
        minIncrement = minIncrement,
        reservePrice = reservePrice,
        startTimeIso = startTimeIso,
        endTimeIso = endTimeIso,
        imageUris = imageUris,
        copiedListingImages = copiedListingImages,
      )
      _uiState.update { it.copy(isActionBusy = false) }
      res.fold(
        onSuccess = { item ->
          _uiState.update { it.copy(activeAuction = item, snackbarMessage = "Auction created!") }
          refreshAuctions()
          refreshMarketplace()
          onSuccess(item.auction.id)
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Failed to create auction") }
        },
      )
    }
  }

  fun placeBid(auctionItem: AuctionItem, amount: Double) {
    val localError = AuctionRulesEngine.validateBidClientSide(auctionItem.auction, _uiState.value.currentProfile, amount)
    if (localError != null) {
      _uiState.update { it.copy(snackbarMessage = localError) }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true) }
      val res = communityRepo.placeBid(auctionItem.auction.id, amount)
      _uiState.update { it.copy(isActionBusy = false) }
      res.fold(
        onSuccess = {
          _uiState.update { it.copy(snackbarMessage = "Bid placed! You are the highest bidder.") }
          val refreshed = communityRepo.fetchAuctionDetail(auctionItem.auction.id).getOrNull()
          if (refreshed != null) {
            _uiState.update { it.copy(activeAuction = refreshed.first, activeAuctionBids = refreshed.second) }
          }
          refreshAuctions()
          refreshUserCollections()
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Could not place bid") }
        },
      )
    }
  }

  fun cancelAuction(auctionId: String, reason: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true) }
      val res = communityRepo.cancelAuction(auctionId, reason)
      _uiState.update { it.copy(isActionBusy = false) }
      res.fold(
        onSuccess = {
          _uiState.update { it.copy(snackbarMessage = "Auction cancelled") }
          openAuctionDetail(auctionId)
          refreshAuctions()
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Cancel failed") }
        },
      )
    }
  }

  // --- REVIEWS, NOTIFICATIONS & REPORTS ---

  fun submitReview(transaction: TransactionDto, rating: Int, comment: String) {
    val uid = _uiState.value.currentUserId ?: return
    val revieweeId = if (transaction.buyerId == uid) transaction.sellerId else transaction.buyerId
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true) }
      val res = marketRepo.submitReview(transaction.id, uid, revieweeId, rating, comment)
      _uiState.update { it.copy(isActionBusy = false) }
      res.fold(
        onSuccess = {
          _uiState.update { it.copy(snackbarMessage = "Thank you for reviewing!") }
          refreshUserCollections(uid)
        },
        onFailure = { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Review failed") }
        },
      )
    }
  }

  fun markNotificationRead(notificationId: String) {
    viewModelScope.launch {
      marketRepo.markNotificationRead(notificationId)
      _uiState.update { state ->
        state.copy(
          notifications = state.notifications.map {
            if (it.id == notificationId) it.copy(isRead = true) else it
          }
        )
      }
    }
  }

  fun markAllNotificationsRead() {
    val uid = _uiState.value.currentUserId ?: return
    viewModelScope.launch {
      marketRepo.markAllNotificationsRead(uid)
      _uiState.update { state ->
        state.copy(notifications = state.notifications.map { it.copy(isRead = true) })
      }
    }
  }

  fun submitReport(
    targetType: String,
    targetListingId: String? = null,
    targetUserId: String? = null,
    targetReferenceId: String? = null,
    reason: String,
    details: String,
  ) {
    val uid = _uiState.value.currentUserId ?: run {
      _uiState.update { it.copy(snackbarMessage = "Sign in to submit a report.") }
      return
    }
    viewModelScope.launch {
      val res = marketRepo.submitReport(uid, targetType, targetListingId, targetUserId, targetReferenceId, reason, details)
      _uiState.update { state ->
        state.copy(
          snackbarMessage = res.fold(
            onSuccess = { "Report submitted to campus moderators." },
            onFailure = { it.localizedMessage ?: "Could not submit report" },
          )
        )
      }
    }
  }

  fun loadPublicProfile(userId: String) {
    viewModelScope.launch {
      val profile = authRepo.fetchProfile(userId)
      val listings = marketRepo.fetchUserListings(userId, _uiState.value.currentUserId)
        .getOrDefault(emptyList())
        .filter { it.listing.status == "active" }
      val reviews = marketRepo.fetchUserReviews(userId).getOrDefault(emptyList())
      _uiState.update {
        it.copy(
          viewedPublicProfile = profile,
          viewedPublicListings = listings,
          viewedPublicReviews = reviews,
        )
      }
    }
  }

  // --- ADMIN DASHBOARD ---

  fun loadAdminDashboard() {
    if (_uiState.value.currentProfile?.isAdmin != true) return
    viewModelScope.launch {
      _uiState.update { it.copy(isActionBusy = true) }
      val overview = marketRepo.fetchAdminOverview()
      val listings = marketRepo.fetchAllListingsForAdmin().getOrDefault(emptyList())
      overview.fold(
        onSuccess = { (stats, reports, students) ->
          _uiState.update {
            it.copy(
              isActionBusy = false,
              adminStats = stats,
              adminReports = reports,
              adminStudents = students,
              adminListings = listings,
            )
          }
        },
        onFailure = { err ->
          _uiState.update {
            it.copy(isActionBusy = false, snackbarMessage = err.localizedMessage ?: "Admin fetch failed")
          }
        },
      )
    }
  }

  fun adminRemoveListing(listingId: String) {
    viewModelScope.launch {
      val res = marketRepo.adminRemoveListing(listingId)
      _uiState.update {
        it.copy(snackbarMessage = res.fold(onSuccess = { "Listing removed" }, onFailure = { it.localizedMessage ?: "Failed" }))
      }
      loadAdminDashboard()
      refreshMarketplace()
    }
  }

  fun adminToggleSuspension(userId: String, suspend: Boolean) {
    viewModelScope.launch {
      val res = marketRepo.adminToggleUserSuspension(userId, suspend)
      _uiState.update {
        it.copy(
          snackbarMessage = res.fold(
            onSuccess = { if (suspend) "Account suspended" else "Account restored" },
            onFailure = { it.localizedMessage ?: "Failed" },
          )
        )
      }
      loadAdminDashboard()
    }
  }

  fun adminResolveReport(reportId: String, status: String, note: String) {
    viewModelScope.launch {
      val res = marketRepo.adminResolveReport(reportId, status, note)
      _uiState.update {
        it.copy(snackbarMessage = res.fold(onSuccess = { "Report marked $status" }, onFailure = { it.localizedMessage ?: "Failed" }))
      }
      loadAdminDashboard()
    }
  }

  fun adminAddCategory(name: String, iconKey: String) {
    val nextOrder = (_uiState.value.categories.maxOfOrNull { it.sortOrder } ?: 9) + 1
    viewModelScope.launch {
      val res = marketRepo.adminAddCategory(name, iconKey, nextOrder)
      _uiState.update {
        it.copy(snackbarMessage = res.fold(onSuccess = { "Category added" }, onFailure = { it.localizedMessage ?: "Failed" }))
      }
      loadReferenceData()
    }
  }

  fun clearSnackbar() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }

  fun clearAuthError() {
    _uiState.update { it.copy(authErrorMessage = null) }
  }
}
