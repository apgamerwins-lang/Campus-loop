package com.example.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.components.CampusLoopLogo
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuctionCentreScreen
import com.example.ui.screens.AuctionDetailScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CampusChatRoomScreen
import com.example.ui.screens.CampusChatRoomsScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.CreateAuctionScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.GroupDetailScreen
import com.example.ui.screens.GroupsDirectoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotFoundScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PublicSellerProfileScreen
import com.example.ui.screens.SellItemScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.LocalCampusColors
import com.example.ui.viewmodel.CampusLoopViewModel
import com.example.ui.viewmodel.FeedUiState
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object ExploreRoute
@Serializable data object AuctionsRoute
@Serializable data object SellRoute
@Serializable data object MessagesRoute
@Serializable data object ProfileRoute
@Serializable data object WishlistRoute
@Serializable data object NotificationsRoute
@Serializable data object AdminRoute
@Serializable data object CampusChatRoomsRoute
@Serializable data class CampusChatRoomRoute(val roomId: String)
@Serializable data object GroupsRoute
@Serializable data class GroupDetailRoute(val groupId: String)
@Serializable data class AuctionDetailRoute(val auctionId: String)
@Serializable data class CreateAuctionRoute(val fromListingId: String? = null)
@Serializable data class ProductDetailRoute(val listingId: String)
@Serializable data class EditListingRoute(val listingId: String)
@Serializable data class ChatThreadRoute(val conversationId: String)
@Serializable data class PublicProfileRoute(val userId: String)
@Serializable data object NotFoundRoute

private enum class RootGateState {
  CHECKING,
  UNAUTHENTICATED,
  AUTHENTICATED,
}

@Composable
fun CampusLoopApp(viewModel: CampusLoopViewModel = viewModel()) {
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val campusColors = LocalCampusColors.current

  LaunchedEffect(Unit) {
    viewModel.loadRememberedCredentials(context)
  }

  LaunchedEffect(uiState.snackbarMessage) {
    uiState.snackbarMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  val gateState = when {
    uiState.isSessionChecking -> RootGateState.CHECKING
    uiState.isSignedIn -> RootGateState.AUTHENTICATED
    else -> RootGateState.UNAUTHENTICATED
  }

  AnimatedContent(
    targetState = gateState,
    transitionSpec = {
      fadeIn(tween(320)) togetherWith fadeOut(tween(220))
    },
    label = "auth_root_gate",
  ) { state ->
    when (state) {
      RootGateState.CHECKING -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(campusColors.sakuraWarmCanvas),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            CampusLoopLogo()
            Spacer(modifier = Modifier.height(4.dp))
            CircularProgressIndicator(
              modifier = Modifier.size(28.dp),
              color = MaterialTheme.colorScheme.primary,
              strokeWidth = 2.5.dp,
            )
          }
        }
      }

      RootGateState.UNAUTHENTICATED -> {
        Scaffold(
          snackbarHost = { SnackbarHost(snackbarHostState) },
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
          Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            AuthScreen(
              uiState = uiState,
              onSignIn = { email, pwd, rememberMe ->
                viewModel.saveRememberMe(context, rememberMe, email)
                viewModel.signIn(email, pwd) { }
              },
              onSignUp = { name, email, pwd, col, customCol, course, branch, year, uri ->
                viewModel.signUp(
                  context = context,
                  fullName = name,
                  email = email,
                  password = pwd,
                  college = col,
                  customCollegeName = customCol,
                  course = course,
                  branch = branch,
                  academicYear = year,
                  avatarUri = uri,
                  onSuccess = { },
                )
              },
              onSendPasswordReset = viewModel::sendPasswordReset,
              onResendVerification = viewModel::resendVerificationEmail,
              onClearError = viewModel::clearAuthError,
            )
          }
        }
      }

      RootGateState.AUTHENTICATED -> {
        AuthenticatedMarketplaceShell(
          viewModel = viewModel,
          uiState = uiState,
          snackbarHostState = snackbarHostState,
        )
      }
    }
  }
}

@Composable
private fun AuthenticatedMarketplaceShell(
  viewModel: CampusLoopViewModel,
  uiState: com.example.ui.viewmodel.CampusLoopUiState,
  snackbarHostState: SnackbarHostState,
) {
  val context = LocalContext.current
  val navController = rememberNavController()
  val campusColors = LocalCampusColors.current
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDest = navBackStackEntry?.destination
  var showQuickCreateMenu by remember { mutableStateOf(false) }

  val showTopLevelNav = currentDest?.let { dest ->
    dest.hasRoute<HomeRoute>() ||
      dest.hasRoute<ExploreRoute>() ||
      dest.hasRoute<AuctionsRoute>() ||
      dest.hasRoute<MessagesRoute>() ||
      dest.hasRoute<ProfileRoute>()
  } ?: true

  fun navigateTopTab(route: Any) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 680.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useRail && showTopLevelNav) {
        NavigationRail(
          containerColor = MaterialTheme.colorScheme.surface,
          modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
        ) {
          NavigationRailItem(
            selected = currentDest?.hasRoute<HomeRoute>() == true,
            onClick = { navigateTopTab(HomeRoute) },
            icon = { Icon(if (currentDest?.hasRoute<HomeRoute>() == true) Icons.Filled.Home else Icons.Outlined.Home, contentDescription = "Home") },
            label = { Text("Home") },
          )
          NavigationRailItem(
            selected = currentDest?.hasRoute<ExploreRoute>() == true,
            onClick = { navigateTopTab(ExploreRoute) },
            icon = { Icon(if (currentDest?.hasRoute<ExploreRoute>() == true) Icons.Filled.Explore else Icons.Outlined.Explore, contentDescription = "Explore") },
            label = { Text("Explore") },
          )
          NavigationRailItem(
            selected = currentDest?.hasRoute<AuctionsRoute>() == true,
            onClick = { navigateTopTab(AuctionsRoute) },
            icon = { Icon(if (currentDest?.hasRoute<AuctionsRoute>() == true) Icons.Filled.Gavel else Icons.Outlined.Gavel, contentDescription = "Auctions") },
            label = { Text("Auctions") },
          )
          NavigationRailItem(
            selected = currentDest?.hasRoute<MessagesRoute>() == true,
            onClick = { navigateTopTab(MessagesRoute) },
            icon = {
              BadgedBox(badge = { if (uiState.unreadMessagesCount > 0) Badge { Text(uiState.unreadMessagesCount.toString()) } }) {
                Icon(if (currentDest?.hasRoute<MessagesRoute>() == true) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Outlined.Chat, contentDescription = "Messages")
              }
            },
            label = { Text("Messages") },
          )
          NavigationRailItem(
            selected = currentDest?.hasRoute<ProfileRoute>() == true,
            onClick = { navigateTopTab(ProfileRoute) },
            icon = { Icon(if (currentDest?.hasRoute<ProfileRoute>() == true) Icons.Filled.Person else Icons.Outlined.Person, contentDescription = "Profile") },
            label = { Text("Profile") },
          )
        }
      }

      Scaffold(
        modifier = Modifier.weight(1f),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.statusBars,
        floatingActionButton = {
          if (useRail && showTopLevelNav && (currentDest?.hasRoute<HomeRoute>() == true || currentDest?.hasRoute<ExploreRoute>() == true)) {
            Box {
              FloatingActionButton(
                onClick = { showQuickCreateMenu = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_quick_create"),
              ) {
                Icon(Icons.Default.Add, contentDescription = "Create listing, auction, or group")
              }
              DropdownMenu(expanded = showQuickCreateMenu, onDismissRequest = { showQuickCreateMenu = false }) {
                DropdownMenuItem(
                  text = { Text("Sell Fixed-Price Item") },
                  leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null) },
                  onClick = { showQuickCreateMenu = false; navController.navigate(SellRoute) },
                )
                DropdownMenuItem(
                  text = { Text("Start Live Auction") },
                  leadingIcon = { Icon(Icons.Default.Gavel, contentDescription = null) },
                  onClick = { showQuickCreateMenu = false; navController.navigate(CreateAuctionRoute()) },
                )
                DropdownMenuItem(
                  text = { Text("Browse / Create Group") },
                  leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null) },
                  onClick = { showQuickCreateMenu = false; navController.navigate(GroupsRoute) },
                )
              }
            }
          }
        },
        bottomBar = {
          if (!useRail && showTopLevelNav) {
            CampusCenterFabBottomBar(
              isHomeSelected = currentDest?.hasRoute<HomeRoute>() == true,
              isExploreSelected = currentDest?.hasRoute<ExploreRoute>() == true,
              isMessagesSelected = currentDest?.hasRoute<MessagesRoute>() == true,
              isProfileSelected = currentDest?.hasRoute<ProfileRoute>() == true,
              unreadMessagesCount = uiState.unreadMessagesCount,
              showQuickCreateMenu = showQuickCreateMenu,
              onToggleQuickCreateMenu = { showQuickCreateMenu = it },
              onHomeClick = { navigateTopTab(HomeRoute) },
              onExploreClick = { navigateTopTab(ExploreRoute) },
              onMessagesClick = { navigateTopTab(MessagesRoute) },
              onProfileClick = { navigateTopTab(ProfileRoute) },
              onSellFixedClick = {
                showQuickCreateMenu = false
                navController.navigate(SellRoute)
              },
              onStartAuctionClick = {
                showQuickCreateMenu = false
                navController.navigate(CreateAuctionRoute())
              },
              onAuctionCentreClick = {
                showQuickCreateMenu = false
                navigateTopTab(AuctionsRoute)
              },
              onGroupsClick = {
                showQuickCreateMenu = false
                navController.navigate(GroupsRoute)
              },
            )
          }
        },
      ) { innerPadding ->
        NavHost(
          navController = navController,
          startDestination = HomeRoute,
          modifier = Modifier.padding(innerPadding),
        ) {
          composable<HomeRoute> {
            HomeScreen(
              uiState = uiState,
              onSearchSubmit = { query ->
                viewModel.updateFilter { it.copy(query = query) }
                navigateTopTab(ExploreRoute)
              },
              onCategorySelect = { categoryName ->
                viewModel.updateFilter { it.copy(categoryName = categoryName) }
                navigateTopTab(ExploreRoute)
              },
              onSellClick = { navController.navigate(SellRoute) },
              onListingClick = { id -> navController.navigate(ProductDetailRoute(id)) },
              onWishlistToggle = viewModel::toggleWishlist,
              onExploreClick = { navigateTopTab(ExploreRoute) },
              onOpenCampusChat = { navController.navigate(CampusChatRoomsRoute) },
              onOpenGroups = { navController.navigate(GroupsRoute) },
              onOpenAuctions = { navigateTopTab(AuctionsRoute) },
              onOpenAuctionDetail = { id -> navController.navigate(AuctionDetailRoute(id)) },
              onCreateAuctionClick = { navController.navigate(CreateAuctionRoute()) },
              onNotificationsClick = { navController.navigate(NotificationsRoute) },
              onWishlistPageClick = { navController.navigate(WishlistRoute) },
              onProfileClick = { navigateTopTab(ProfileRoute) },
              onCampusSelect = { collegeName -> viewModel.updateFilter { it.copy(collegeName = collegeName) } },
              onAdminClick = { navController.navigate(AdminRoute) },
              onAuthClick = { },
              onRetryFeed = { viewModel.refreshMarketplace() },
            )
          }

          composable<ExploreRoute> {
            ExploreScreen(
              uiState = uiState,
              onUpdateFilter = viewModel::updateFilter,
              onClearFilters = viewModel::clearFilters,
              onListingClick = { id -> navController.navigate(ProductDetailRoute(id)) },
              onWishlistToggle = viewModel::toggleWishlist,
              onSellClick = { navController.navigate(SellRoute) },
            )
          }

          composable<AuctionsRoute> {
            AuctionCentreScreen(
              uiState = uiState,
              onRefreshAuctions = viewModel::refreshAuctions,
              onFinalizeDueAuctions = viewModel::finalizeDueAuctionsNow,
              onOpenAuction = { id -> navController.navigate(AuctionDetailRoute(id)) },
              onCreateAuctionClick = { navController.navigate(CreateAuctionRoute()) },
            )
          }

          composable<AuctionDetailRoute> { entry ->
            val route = entry.toRoute<AuctionDetailRoute>()
            LaunchedEffect(route.auctionId) { viewModel.openAuctionDetail(route.auctionId) }
            AuctionDetailScreen(
              uiState = uiState,
              auctionId = route.auctionId,
              onPlaceBid = viewModel::placeBid,
              onCancelAuction = viewModel::cancelAuction,
              onFinalizeNow = viewModel::finalizeDueAuctionsNow,
              onContactCounterparty = { auctionItem ->
                viewModel.startChatFromAuction(auctionItem) { convId ->
                  navController.navigate(ChatThreadRoute(convId))
                }
              },
              onOpenUserProfile = { userId -> navController.navigate(PublicProfileRoute(userId)) },
              onReportAuction = { auctionId, sellerId, reason, details ->
                viewModel.submitReport(targetType = "auction", targetUserId = sellerId, targetReferenceId = auctionId, reason = reason, details = details)
              },
              onBack = {
                viewModel.closeAuctionDetail()
                navController.popBackStack()
              },
            )
          }

          composable<CreateAuctionRoute> { entry ->
            val route = entry.toRoute<CreateAuctionRoute>()
            val sourceListing = route.fromListingId?.let { id ->
              uiState.selectedListing?.takeIf { it.listing.id == id }
                ?: uiState.myListings.firstOrNull { it.listing.id == id }
                ?: (uiState.feedState as? FeedUiState.Success)?.items?.firstOrNull { it.listing.id == id }
            }
            CreateAuctionScreen(
              uiState = uiState,
              sourceListing = sourceListing,
              onCreateAuction = { listingId, title, desc, cat, cond, meetup, startP, minInc, resP, startIso, endIso, uris, copied, onCreated ->
                viewModel.createAuction(
                  context = context,
                  listingId = listingId,
                  title = title,
                  description = desc,
                  categoryName = cat,
                  condition = cond,
                  meetupLocation = meetup,
                  startingPrice = startP,
                  minIncrement = minInc,
                  reservePrice = resP,
                  startTimeIso = startIso,
                  endTimeIso = endIso,
                  imageUris = uris,
                  copiedListingImages = copied,
                  onSuccess = onCreated,
                )
              },
              onAuctionCreated = { newId ->
                navController.navigate(AuctionDetailRoute(newId)) {
                  popUpTo<CreateAuctionRoute> { inclusive = true }
                }
              },
              onBack = { navController.popBackStack() },
            )
          }

          composable<CampusChatRoomsRoute> {
            CampusChatRoomsScreen(
              uiState = uiState,
              onRefreshRooms = viewModel::refreshCampusRooms,
              onOpenRoom = { roomId -> navController.navigate(CampusChatRoomRoute(roomId)) },
              onBack = { navController.popBackStack() },
            )
          }

          composable<CampusChatRoomRoute> { entry ->
            val route = entry.toRoute<CampusChatRoomRoute>()
            LaunchedEffect(route.roomId) { viewModel.openCampusRoom(route.roomId) }
            CampusChatRoomScreen(
              uiState = uiState,
              roomId = route.roomId,
              onSendMessage = { body, replyId, replyPreview ->
                viewModel.sendCampusMessage(route.roomId, body, replyId, replyPreview)
              },
              onEditMessage = { msgId, newBody -> viewModel.editCampusMessage(route.roomId, msgId, newBody) },
              onDeleteMessage = { msgId -> viewModel.deleteCampusMessage(route.roomId, msgId) },
              onBlockUser = { targetId -> viewModel.toggleBlockUser(targetId, true) },
              onReportMessage = { msgId, senderId, reason, details ->
                viewModel.submitReport(targetType = "campus_message", targetUserId = senderId, targetReferenceId = msgId, reason = reason, details = details)
              },
              onOpenUserProfile = { userId -> navController.navigate(PublicProfileRoute(userId)) },
              onBack = {
                viewModel.closeCampusRoom()
                navController.popBackStack()
              },
            )
          }

          composable<GroupsRoute> {
            GroupsDirectoryScreen(
              uiState = uiState,
              onRefreshGroups = viewModel::refreshGroups,
              onCreateGroup = { name, desc, cat, isPriv, uri, onCreated ->
                viewModel.createGroup(context, name, desc, cat, isPriv, uri, onCreated)
              },
              onJoinOrRequest = viewModel::joinOrRequestGroup,
              onRespondInvite = viewModel::respondToGroupInvite,
              onOpenGroup = { groupId -> navController.navigate(GroupDetailRoute(groupId)) },
              onBack = { navController.popBackStack() },
            )
          }

          composable<GroupDetailRoute> { entry ->
            val route = entry.toRoute<GroupDetailRoute>()
            LaunchedEffect(route.groupId) { viewModel.openGroupDetail(route.groupId) }
            GroupDetailScreen(
              uiState = uiState,
              groupId = route.groupId,
              onJoinOrRequest = viewModel::joinOrRequestGroup,
              onLeaveGroup = {
                viewModel.leaveGroup(route.groupId) { navController.popBackStack() }
              },
              onSendMessage = { msgType, body, sharedListing, imageUri, replyId, replyPreview ->
                viewModel.sendGroupMessage(context, route.groupId, msgType, body, sharedListing, imageUri, replyId, replyPreview)
              },
              onEditMessage = { msgId, newBody -> viewModel.editGroupMessage(route.groupId, msgId, newBody) },
              onDeleteMessage = { msgId -> viewModel.deleteGroupMessage(route.groupId, msgId) },
              onManageMember = { targetId, newStatus, newRole -> viewModel.manageGroupMember(route.groupId, targetId, newStatus, newRole) },
              onSearchInviteStudents = viewModel::searchStudentsForInvite,
              onInviteStudent = { targetId -> viewModel.inviteStudentToGroup(route.groupId, targetId) },
              onOpenListing = { listingId -> navController.navigate(ProductDetailRoute(listingId)) },
              onReportGroupOrMessage = { tType, refId, targetUserId, reason, details ->
                viewModel.submitReport(targetType = tType, targetUserId = targetUserId, targetReferenceId = refId, reason = reason, details = details)
              },
              onBack = {
                viewModel.closeGroupDetail()
                navController.popBackStack()
              },
            )
          }

          composable<SellRoute> {
            SellItemScreen(
              uiState = uiState,
              onPublishOrSave = { title, brand, desc, college, campus, cat, sell, orig, cond, neg, meetup, contact, tag, mediaSlots, _, publish ->
                viewModel.createListing(
                  context = context,
                  title = title,
                  brand = brand,
                  description = desc,
                  collegeName = college,
                  campusName = campus,
                  categoryName = cat,
                  sellingPrice = sell,
                  originalPrice = orig,
                  condition = cond,
                  isNegotiable = neg,
                  meetupLocation = meetup,
                  contactPreference = contact,
                  academicTag = tag,
                  mediaSlots = mediaSlots,
                  publishImmediately = publish,
                  onSuccess = { newId ->
                    navController.navigate(ProductDetailRoute(newId)) {
                      popUpTo<SellRoute> { inclusive = true }
                    }
                  },
                )
              },
              onBack = { navController.popBackStack() },
            )
          }

          composable<EditListingRoute> { entry ->
            val route = entry.toRoute<EditListingRoute>()
            val editing = uiState.selectedListing?.takeIf { it.listing.id == route.listingId }
              ?: uiState.myListings.firstOrNull { it.listing.id == route.listingId }
            LaunchedEffect(route.listingId) {
              if (editing == null) viewModel.loadListingDetail(route.listingId)
            }
            SellItemScreen(
              uiState = uiState,
              editingListing = editing,
              onPublishOrSave = { title, brand, desc, college, campus, cat, sell, orig, cond, neg, meetup, contact, tag, mediaSlots, removedImages, publish ->
                viewModel.updateExistingListing(
                  context = context,
                  listingId = route.listingId,
                  title = title,
                  brand = brand,
                  description = desc,
                  collegeName = college,
                  campusName = campus,
                  categoryName = cat,
                  sellingPrice = sell,
                  originalPrice = orig,
                  condition = cond,
                  isNegotiable = neg,
                  meetupLocation = meetup,
                  contactPreference = contact,
                  academicTag = tag,
                  status = if (publish) "active" else "draft",
                  mediaSlots = mediaSlots,
                  removedImages = removedImages,
                  onSuccess = { navController.popBackStack() },
                )
              },
              onChangeStatus = viewModel::changeListingStatus,
              onMarkSoldWithBuyer = viewModel::markAsSoldWithBuyer,
              onDeleteListing = { listingId ->
                viewModel.deleteListing(listingId) { navController.popBackStack() }
              },
              onBack = { navController.popBackStack() },
            )
          }

          composable<ProductDetailRoute> { entry ->
            val route = entry.toRoute<ProductDetailRoute>()
            LaunchedEffect(route.listingId) { viewModel.loadListingDetail(route.listingId) }
            ProductDetailScreen(
              uiState = uiState,
              onBack = { navController.popBackStack() },
              onWishlistToggle = viewModel::toggleWishlist,
              onChatWithSeller = { item, initialOffer ->
                viewModel.startChatFromListing(item, initialOffer, context) { convId ->
                  navController.navigate(ChatThreadRoute(convId))
                }
              },
              onShareInGroup = { groupId, item ->
                viewModel.shareListingInGroup(context, groupId, item)
              },
              onOpenGroupsDirectory = { navController.navigate(GroupsRoute) },
              onStartAuctionFromListing = { listingId -> navController.navigate(CreateAuctionRoute(listingId)) },
              onOpenAuctionDetail = { auctionId -> navController.navigate(AuctionDetailRoute(auctionId)) },
              onOpenSellerProfile = { sellerId -> navController.navigate(PublicProfileRoute(sellerId)) },
              onEditListing = { id -> navController.navigate(EditListingRoute(id)) },
              onChangeStatus = viewModel::changeListingStatus,
              onMarkSoldWithBuyer = viewModel::markAsSoldWithBuyer,
              onDeleteListing = { id -> viewModel.deleteListing(id) { navController.popBackStack() } },
              onReportListing = { id, reason, details ->
                viewModel.submitReport(targetType = "listing", targetListingId = id, reason = reason, details = details)
              },
            )
          }

          composable<MessagesRoute> {
            MessagesScreen(
              uiState = uiState,
              onOpenConversation = { convId -> navController.navigate(ChatThreadRoute(convId)) },
              onOpenCampusRoom = { roomId -> navController.navigate(CampusChatRoomRoute(roomId)) },
              onOpenCampusDirectory = { navController.navigate(CampusChatRoomsRoute) },
              onOpenGroup = { groupId -> navController.navigate(GroupDetailRoute(groupId)) },
              onOpenGroupsDirectory = { navController.navigate(GroupsRoute) },
              onExploreClick = { navigateTopTab(ExploreRoute) },
            )
          }

          composable<ChatThreadRoute> { entry ->
            val route = entry.toRoute<ChatThreadRoute>()
            LaunchedEffect(route.conversationId) { viewModel.openConversation(route.conversationId) }
            ChatDetailScreen(
              uiState = uiState,
              onSendMessage = { text, imgUri, offerAmt, replyId, replyPreview ->
                viewModel.sendMessage(context, route.conversationId, text, imgUri, offerAmt, replyId, replyPreview)
              },
              onEditMessage = { msgId, newBody -> viewModel.editPrivateMessage(route.conversationId, msgId, newBody) },
              onDeleteMessage = { msgId -> viewModel.deletePrivateMessage(route.conversationId, msgId) },
              onToggleBlock = { peerId, block -> viewModel.toggleBlockConversation(route.conversationId, peerId, block) },
              onReportUser = { userId, reason, details ->
                viewModel.submitReport(targetType = "user", targetUserId = userId, reason = reason, details = details)
              },
              onOpenListing = { listingId -> navController.navigate(ProductDetailRoute(listingId)) },
              onOpenAuction = { auctionId -> navController.navigate(AuctionDetailRoute(auctionId)) },
              onOpenPeerProfile = { userId -> navController.navigate(PublicProfileRoute(userId)) },
              onBack = {
                viewModel.closeConversation()
                navController.popBackStack()
              },
            )
          }

          composable<ProfileRoute> {
            ProfileScreen(
              uiState = uiState,
              onListingClick = { id -> navController.navigate(ProductDetailRoute(id)) },
              onWishlistToggle = viewModel::toggleWishlist,
              onUpdateProfile = { name, col, fallback, course, branch, year, bio, uri ->
                viewModel.updateProfile(context, name, col, fallback, course, branch, year, bio, uri)
              },
              onSubmitReview = viewModel::submitReview,
              onOpenWishlist = { navController.navigate(WishlistRoute) },
              onOpenAdmin = { navController.navigate(AdminRoute) },
              onSellClick = { navController.navigate(SellRoute) },
              onSignOut = { viewModel.signOut { } },
            )
          }

          composable<PublicProfileRoute> { entry ->
            val route = entry.toRoute<PublicProfileRoute>()
            LaunchedEffect(route.userId) { viewModel.loadPublicProfile(route.userId) }
            PublicSellerProfileScreen(
              uiState = uiState,
              onListingClick = { id -> navController.navigate(ProductDetailRoute(id)) },
              onWishlistToggle = viewModel::toggleWishlist,
              onBack = { navController.popBackStack() },
            )
          }

          composable<WishlistRoute> {
            WishlistScreen(
              uiState = uiState,
              onListingClick = { id -> navController.navigate(ProductDetailRoute(id)) },
              onWishlistToggle = viewModel::toggleWishlist,
              onExploreClick = { navigateTopTab(ExploreRoute) },
              onBack = { navController.popBackStack() },
            )
          }

          composable<NotificationsRoute> {
            NotificationsScreen(
              uiState = uiState,
              onMarkRead = viewModel::markNotificationRead,
              onMarkAllRead = viewModel::markAllNotificationsRead,
              onNotificationClick = { notif ->
                val rel = notif.relatedId
                if (!rel.isNullOrBlank()) {
                  when (notif.type) {
                    "message", "enquiry" -> navController.navigate(ChatThreadRoute(rel))
                    "listing_status", "sold" -> navController.navigate(ProductDetailRoute(rel))
                    "campus_reply" -> navController.navigate(CampusChatRoomRoute(rel))
                    "group_invite", "group_message", "group_announcement" -> navController.navigate(GroupDetailRoute(rel))
                    "auction_new_bid", "auction_outbid", "auction_ending", "auction_won", "auction_lost" -> navController.navigate(AuctionDetailRoute(rel))
                    "review" -> navigateTopTab(ProfileRoute)
                  }
                }
              },
              onBack = { navController.popBackStack() },
            )
          }

          composable<AdminRoute> {
            AdminDashboardScreen(
              uiState = uiState,
              onLoadAdminData = viewModel::loadAdminDashboard,
              onResolveReport = viewModel::adminResolveReport,
              onRemoveListing = viewModel::adminRemoveListing,
              onToggleSuspension = viewModel::adminToggleSuspension,
              onAddCategory = viewModel::adminAddCategory,
              onBack = { navController.popBackStack() },
            )
          }

          composable<NotFoundRoute> {
            NotFoundScreen(onGoHome = { navigateTopTab(HomeRoute) })
          }
        }
      }
    }
  }
}

@Composable
private fun CampusCenterFabBottomBar(
  isHomeSelected: Boolean,
  isExploreSelected: Boolean,
  isMessagesSelected: Boolean,
  isProfileSelected: Boolean,
  unreadMessagesCount: Int,
  showQuickCreateMenu: Boolean,
  onToggleQuickCreateMenu: (Boolean) -> Unit,
  onHomeClick: () -> Unit,
  onExploreClick: () -> Unit,
  onMessagesClick: () -> Unit,
  onProfileClick: () -> Unit,
  onSellFixedClick: () -> Unit,
  onStartAuctionClick: () -> Unit,
  onAuctionCentreClick: () -> Unit,
  onGroupsClick: () -> Unit,
) {
  val campusColors = LocalCampusColors.current

  Box(
    modifier = Modifier.fillMaxWidth(),
    contentAlignment = Alignment.BottomCenter,
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 16.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.navigationBars),
      ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          BottomNavTabItem(
            label = "Home",
            selected = isHomeSelected,
            icon = if (isHomeSelected) Icons.Filled.Home else Icons.Outlined.Home,
            onClick = onHomeClick,
            modifier = Modifier.weight(1f).testTag("nav_home"),
          )
          BottomNavTabItem(
            label = "Explore",
            selected = isExploreSelected,
            icon = if (isExploreSelected) Icons.Filled.Explore else Icons.Outlined.Explore,
            onClick = onExploreClick,
            modifier = Modifier.weight(1f).testTag("nav_explore"),
          )

          // Center label slot beneath the elevated "+" circle
          Box(
            modifier = Modifier
              .weight(1f)
              .height(60.dp)
              .clickable { onToggleQuickCreateMenu(true) },
            contentAlignment = Alignment.BottomCenter,
          ) {
            Text(
              text = "Sell",
              style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
              ),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              modifier = Modifier.padding(bottom = 8.dp),
            )
          }

          BottomNavTabItem(
            label = "Messages",
            selected = isMessagesSelected,
            icon = if (isMessagesSelected) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Outlined.Chat,
            badgeCount = unreadMessagesCount,
            badgeColor = campusColors.emeraldAction,
            onClick = onMessagesClick,
            modifier = Modifier.weight(1f).testTag("nav_messages"),
          )
          BottomNavTabItem(
            label = "Profile",
            selected = isProfileSelected,
            icon = if (isProfileSelected) Icons.Filled.Person else Icons.Outlined.Person,
            onClick = onProfileClick,
            modifier = Modifier.weight(1f).testTag("nav_profile"),
          )
        }
      }
    }

    // Elevated center "+" circular button overlapping the top divider cleanly
    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 0.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        border = BorderStroke(3.dp, MaterialTheme.colorScheme.surface),
        shadowElevation = 6.dp,
        modifier = Modifier
          .size(50.dp)
          .clip(CircleShape)
          .clickable { onToggleQuickCreateMenu(true) }
          .testTag("nav_sell_center_btn"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Sell item or start auction",
            tint = Color.White,
            modifier = Modifier.size(26.dp),
          )
        }
      }

      DropdownMenu(
        expanded = showQuickCreateMenu,
        onDismissRequest = { onToggleQuickCreateMenu(false) },
      ) {
        DropdownMenuItem(
          text = { Text("Sell Fixed-Price Item") },
          leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null) },
          onClick = onSellFixedClick,
        )
        DropdownMenuItem(
          text = { Text("Start Live Auction") },
          leadingIcon = { Icon(Icons.Default.Gavel, contentDescription = null) },
          onClick = onStartAuctionClick,
        )
        DropdownMenuItem(
          text = { Text("Browse Live Auctions") },
          leadingIcon = { Icon(Icons.Outlined.Gavel, contentDescription = null) },
          onClick = onAuctionCentreClick,
        )
        DropdownMenuItem(
          text = { Text("Browse / Create Group") },
          leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null) },
          onClick = onGroupsClick,
        )
      }
    }
  }
}

@Composable
private fun BottomNavTabItem(
  label: String,
  selected: Boolean,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badgeCount: Int = 0,
  badgeColor: Color = MaterialTheme.colorScheme.primary,
) {
  val contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
  Column(
    modifier = modifier
      .height(62.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    BadgedBox(
      badge = {
        if (badgeCount > 0) {
          Badge(containerColor = badgeColor, contentColor = Color.White) {
            Text(badgeCount.toString(), fontSize = 9.sp)
          }
        }
      },
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = contentColor,
        modifier = Modifier.size(22.dp),
      )
    }
    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontSize = 11.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      ),
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

