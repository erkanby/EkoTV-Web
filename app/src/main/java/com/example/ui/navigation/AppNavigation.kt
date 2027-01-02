package com.example.ui.navigation

import android.app.Activity
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.delay
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.findActivity
import com.example.auth.signOut
import com.example.data.ChannelItem
import com.example.data.IptvRepository
import com.example.data.StreamContentType
import com.example.data.XtreamCatalogCache
import com.example.ui.components.ItemFavoriteActionDialog
import com.example.ui.components.LocalFavoriteMenuRequester
import com.example.ui.components.LocalNavigationRailFocusRequester
import com.example.ui.components.LocalSidebarFocusBridge
import com.example.ui.components.LocalUsingSideRail
import com.example.ui.components.SidebarFocusBridge
import com.example.ui.components.rememberIsTelevision
import com.example.ui.components.tvFocusHighlight
import com.example.ui.screens.AddPlaylistBottomSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CatalogBrowseScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MediaDetailSheet
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.state.IptvViewModel
import com.example.ui.theme.TiviMateDivider
import com.example.ui.theme.TiviMateEpgBorder
import com.example.ui.theme.TiviMateFloatingMenuBg
import com.example.ui.theme.TiviMateFocusAccent
import com.example.ui.theme.TiviMateHighlightBar
import com.example.ui.theme.TiviMateHighlightContent
import com.example.ui.theme.TiviMatePanelBg
import com.example.ui.theme.TiviMateSidebarBg
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    SEARCH("search", R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search),
    HOME("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    LIVE("live", R.string.nav_live, Icons.Rounded.LiveTv, Icons.Outlined.LiveTv),
    MOVIES("movies", R.string.nav_movies, Icons.Rounded.Movie, Icons.Outlined.Movie),
    SERIES("series", R.string.nav_series, Icons.Rounded.Tv, Icons.Outlined.Tv),
    FAVORITES("favorites", R.string.nav_favorites, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
}

@Composable
fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedAppShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty(),
                userPhotoUrl = user.photoUrl?.toString(),
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    userPhotoUrl: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: IptvViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val cache = XtreamCatalogCache(app)
                IptvViewModel(IptvRepository(db = db, catalogCache = cache), currentUserId)
            }
        }
    )

    val playlistsState by viewModel.playlistsState.collectAsStateWithLifecycle()
    val channelsState by viewModel.channelsState.collectAsStateWithLifecycle()
    val xtreamCatalogs by viewModel.xtreamCatalogs.collectAsStateWithLifecycle()
    val catalogLoadingIds by viewModel.catalogLoadingIds.collectAsStateWithLifecycle()
    val catalogErrors by viewModel.catalogErrors.collectAsStateWithLifecycle()
    val pendingJump by viewModel.pendingJump.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferencesState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val activePlayerChannel by viewModel.activePlayerChannel.collectAsStateWithLifecycle()
    val switchingEpisodeTitle by viewModel.switchingEpisodeTitle.collectAsStateWithLifecycle()
    val isPlayerMinimized by viewModel.isPlayerMinimized.collectAsStateWithLifecycle()
    val activeChannelEpgState by viewModel.activeChannelEpgState.collectAsStateWithLifecycle()
    val activeCatchUp by viewModel.activeCatchUp.collectAsStateWithLifecycle()
    val activeChannelSupportsTimeshift by viewModel.activeChannelSupportsTimeshift.collectAsStateWithLifecycle()
    val activeLiveArchiveWindowMs by viewModel.activeLiveArchiveWindowMs.collectAsStateWithLifecycle()
    val activeCategoryChannels by viewModel.activeCategoryChannels.collectAsStateWithLifecycle()
    val activeLiveCategories by viewModel.activeLiveCategories.collectAsStateWithLifecycle()
    val selectedDetailItem by viewModel.selectedDetailItem.collectAsStateWithLifecycle()
    val seriesDetailState by viewModel.seriesDetailState.collectAsStateWithLifecycle()
    val vodDetailInfo by viewModel.vodDetailInfo.collectAsStateWithLifecycle()
    val browsePreviewDetail by viewModel.browsePreviewDetail.collectAsStateWithLifecycle()
    val browseEpgMap by viewModel.browseEpgMap.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var showPlaylists by rememberSaveable { mutableStateOf(false) }
    var showProfile by rememberSaveable { mutableStateOf(false) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var pendingFavoriteMenuItem by remember { mutableStateOf<ChannelItem?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val liveStreamUrls = remember(xtreamCatalogs) {
        if (xtreamCatalogs.size == 1) {
            xtreamCatalogs.values.first().liveStreamUrlSet
        } else {
            buildSet {
                xtreamCatalogs.values.forEach { addAll(it.liveStreamUrlSet) }
            }
        }
    }

    val liveArchiveDays = remember(xtreamCatalogs) {
        if (xtreamCatalogs.size == 1) {
            xtreamCatalogs.values.first().liveArchiveDurationMap
        } else {
            buildMap {
                xtreamCatalogs.values.forEach { putAll(it.liveArchiveDurationMap) }
            }
        }
    }

    val isTv = rememberIsTelevision()
    val keyboardController = LocalSoftwareKeyboardController.current
    val rootContext = LocalContext.current
    val rootView = LocalView.current
    val playerChannel = activePlayerChannel
    var dockedMiniPlayer by remember { mutableStateOf<(@Composable (Boolean, Boolean) -> Unit)?>(null) }
    val isOnLiveTab = !showProfile && !showPlaylists && currentTab == AppTab.LIVE
    val isPlayerFullscreen = (playerChannel != null && !isPlayerMinimized) || switchingEpisodeTitle != null
    val isOverlayOpen = isPlayerFullscreen ||
        selectedDetailItem != null ||
        showExitConfirmDialog ||
        pendingFavoriteMenuItem != null
    val isShowingInlineMiniPlayer = playerChannel != null &&
        playerChannel.parsedType == StreamContentType.LIVE &&
        isPlayerMinimized &&
        isOnLiveTab &&
        dockedMiniPlayer != null

    // Dismiss soft keyboard (without clearing TV focus) whenever Player/Detail overlays open or leaving Search
    LaunchedEffect(
        isOverlayOpen,
        playerChannel?.id,
        isPlayerMinimized,
        selectedDetailItem?.id,
        currentTab,
    ) {
        if (isOverlayOpen || currentTab != AppTab.SEARCH) {
            keyboardController?.hide()
            val imm = rootContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(rootView.windowToken, 0)
        }
    }

    LaunchedEffect(playerChannel == null) {
        if (playerChannel == null) {
            dockedMiniPlayer = null
        }
    }

    // Never keep the docked Live TV mini-player open on Home, Series, Movies, Search, or Favorites
    LaunchedEffect(isOnLiveTab, isPlayerMinimized) {
        if (!isOnLiveTab && isPlayerMinimized) {
            viewModel.closePlayer()
        }
    }

    // Confirm before exiting the app when pressing Back at the root screen
    BackHandler(
        enabled = !showProfile &&
            !showPlaylists &&
            !showAddSheet &&
            selectedDetailItem == null &&
            pendingFavoriteMenuItem == null &&
            !isPlayerFullscreen,
    ) {
        showExitConfirmDialog = true
    }

    val railFocusRequesters = remember { AppTab.entries.associateWith { FocusRequester() } }
    val playlistsRailFocusRequester = remember { FocusRequester() }
    val settingsRailFocusRequester = remember { FocusRequester() }
    val sidebarFocusBridge = remember { SidebarFocusBridge() }
    val activeRailFocusRequester = when {
        showProfile -> settingsRailFocusRequester
        showPlaylists -> playlistsRailFocusRequester
        else -> railFocusRequesters[currentTab]
    }

    CompositionLocalProvider(
        LocalFavoriteMenuRequester provides { target -> pendingFavoriteMenuItem = target },
        LocalNavigationRailFocusRequester provides activeRailFocusRequester,
        LocalSidebarFocusBridge provides sidebarFocusBridge,
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompactLandscape = !isTv && maxWidth >= 560.dp && maxHeight < 500.dp
            val useRail = isTv || maxWidth >= 600.dp || isCompactLandscape

            CompositionLocalProvider(LocalUsingSideRail provides useRail) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (!showProfile && showPlaylists) {
                        FloatingActionButton(
                            onClick = { showAddSheet = true },
                            containerColor = TiviMateFocusAccent,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("fab_add_playlist"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.add_playlist),
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        Surface(
                            color = TiviMateSidebarBg,
                            tonalElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(color = TiviMateDivider, thickness = 1.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .padding(horizontal = 2.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppTab.entries.forEach { tab ->
                                        val selected = !showProfile && !showPlaylists && currentTab == tab
                                        val fgColor = if (selected) {
                                            TiviMateFocusAccent
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 50.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = ripple(bounded = true),
                                                    onClick = {
                                                        showProfile = false
                                                        showPlaylists = false
                                                        currentTab = tab
                                                    },
                                                )
                                                .testTag("nav_${tab.route}"),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(24.dp)
                                                    .height(2.dp)
                                                    .background(if (selected) TiviMateFocusAccent else Color.Transparent),
                                            )
                                            Spacer(Modifier.height(5.dp))
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                                tint = fgColor,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.5.sp,
                                                    lineHeight = 11.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = fgColor,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                val useOverlayTiviMateSidebar = useRail && !isCompactLandscape
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail && isCompactLandscape) {
                            CompactPhoneNavigationRail(
                                currentTab = currentTab,
                                showProfile = showProfile,
                                showPlaylists = showPlaylists,
                                railFocusRequesters = railFocusRequesters,
                                isOverlayOpen = isOverlayOpen,
                                onSelectTab = { tab ->
                                    showProfile = false
                                    showPlaylists = false
                                    currentTab = tab
                                },
                                onOpenPlaylists = {
                                    showProfile = false
                                    showPlaylists = true
                                },
                                onOpenProfile = {
                                    showPlaylists = false
                                    showProfile = true
                                },
                            )
                            VerticalDivider(
                                color = TiviMateDivider,
                                thickness = 1.dp,
                            )
                        }

                        // Main content keeps a 100% FIXED start offset (52.dp) on TV/Tablet so
                        // expanding/collapsing the floating TiviMate menu card NEVER causes relayouts!
                        val embedsMiniInLiveSplit = useRail && !isCompactLandscape
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .padding(start = if (useOverlayTiviMateSidebar) 52.dp else 0.dp),
                        ) {
                        val inlineMiniPlayer = dockedMiniPlayer
                        if (isShowingInlineMiniPlayer && inlineMiniPlayer != null && !embedsMiniInLiveSplit) {
                            inlineMiniPlayer(isCompactLandscape, false)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            val activeKey = when {
                                showProfile -> "PROFILE"
                                showPlaylists -> "PLAYLISTS"
                                else -> currentTab.name
                            }
                            when (activeKey) {
                                "PROFILE" -> ProfileScreen(
                                    displayName = userDisplayName,
                                    email = userEmail,
                                    photoUrl = userPhotoUrl,
                                    playlistsState = playlistsState,
                                    channelsState = channelsState,
                                    totalCatalogCount = xtreamCatalogs.values.sumOf { it.items.size },
                                    syncState = syncState,
                                    preferences = preferences,
                                    onUpdatePreferences = viewModel::updatePreferences,
                                    onSignOut = {
                                        signOut(credentialManager = credentialManager, scope = scope)
                                    },
                                    onBack = { showProfile = false },
                                )

                                "PLAYLISTS" -> PlaylistsScreen(
                                    playlistsState = playlistsState,
                                    channelsState = channelsState,
                                    xtreamCatalogs = xtreamCatalogs,
                                    catalogLoadingIds = catalogLoadingIds,
                                    catalogErrors = catalogErrors,
                                    pendingJump = pendingJump,
                                    onConsumeJump = viewModel::consumePendingJump,
                                    isBusy = isBusy,
                                    onPlayChannel = viewModel::onItemSelected,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onRefreshPlaylist = viewModel::refreshPlaylist,
                                    onDeletePlaylist = viewModel::deletePlaylist,
                                    onOpenAddSheet = { showAddSheet = true },
                                    onLoadDemoStreams = viewModel::loadDemoStreams,
                                    userDisplayName = userDisplayName,
                                    userPhotoUrl = userPhotoUrl,
                                    onOpenProfile = {
                                        showPlaylists = false
                                        showProfile = true
                                    },
                                    onBack = { showPlaylists = false },
                                    initialScrollState = viewModel.getPlaylistScrollState(),
                                    onUpdateScrollState = viewModel::updatePlaylistScrollState,
                                )

                                AppTab.HOME.name -> HomeScreen(
                                    channelsState = channelsState,
                                    xtreamCatalogs = xtreamCatalogs,
                                    liveStreamUrls = liveStreamUrls,
                                    liveArchiveDays = liveArchiveDays,
                                    isCatalogSyncing = catalogLoadingIds.any { it !in xtreamCatalogs },
                                    syncState = syncState,
                                    userDisplayName = userDisplayName,
                                    userPhotoUrl = userPhotoUrl,
                                    isBusy = isBusy,
                                    onSelectChannel = viewModel::onItemSelected,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onOpenAddPlaylist = { showAddSheet = true },
                                    onOpenPlaylists = {
                                        showProfile = false
                                        showPlaylists = true
                                    },
                                    onLoadDemoStreams = viewModel::loadDemoStreams,
                                    onOpenProfile = {
                                        showPlaylists = false
                                        showProfile = true
                                    },
                                    onRemoveRecent = viewModel::removeFromRecentlyWatched,
                                )

                                AppTab.SEARCH.name -> GlobalSearchScreen(
                                    playlistsState = playlistsState,
                                    channelsState = channelsState,
                                    xtreamCatalogs = xtreamCatalogs,
                                    userDisplayName = userDisplayName,
                                    userPhotoUrl = userPhotoUrl,
                                    onSelectChannel = viewModel::onItemSelected,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onOpenPlaylists = {
                                        showProfile = false
                                        showPlaylists = true
                                    },
                                    onOpenProfile = {
                                        showPlaylists = false
                                        showProfile = true
                                    },
                                    isOverlayOpen = isOverlayOpen,
                                )

                                AppTab.LIVE.name -> CatalogBrowseScreen(
                                    contentType = StreamContentType.LIVE,
                                    playlistsState = playlistsState,
                                    channelsState = channelsState,
                                    xtreamCatalogs = xtreamCatalogs,
                                    catalogLoadingIds = catalogLoadingIds,
                                    catalogErrors = catalogErrors,
                                    syncState = syncState,
                                    userDisplayName = userDisplayName,
                                    userPhotoUrl = userPhotoUrl,
                                    isBusy = isBusy,
                                    onSelectChannel = viewModel::onItemSelected,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onRefreshXtream = viewModel::refreshPlaylist,
                                    onOpenAddPlaylist = { showAddSheet = true },
                                    onOpenPlaylists = {
                                        showProfile = false
                                        showPlaylists = true
                                    },
                                    onLoadDemoStreams = viewModel::loadDemoStreams,
                                    onOpenProfile = {
                                        showPlaylists = false
                                        showProfile = true
                                    },
                                    initialScrollState = viewModel.getBrowseScrollState(StreamContentType.LIVE),
                                    onUpdateScrollState = { fn -> viewModel.updateBrowseScrollState(StreamContentType.LIVE, fn) },
                                    isOverlayOpen = isOverlayOpen,
                                    hasInlineMiniPlayer = isShowingInlineMiniPlayer,
                                    activePlayingChannelId = playerChannel?.id,
                                    browseEpgMap = browseEpgMap,
                                    onRequestEpgBatch = viewModel::requestBrowseEpgBatch,
                                    activePlayerEpgState = activeChannelEpgState,
                                    embeddedLiveVideoPreview = if (isShowingInlineMiniPlayer && inlineMiniPlayer != null && embedsMiniInLiveSplit) {
                                        { inlineMiniPlayer(isCompactLandscape, true) }
                                    } else {
                                        null
                                    },
                                )

                                AppTab.SERIES.name -> CatalogBrowseScreen(
                                    contentType = StreamContentType.SERIES,
                                    playlistsState = playlistsState,
                                    channelsState = channelsState,
                                    xtreamCatalogs = xtreamCatalogs,
                                    catalogLoadingIds = catalogLoadingIds,
                                    catalogErrors = catalogErrors,
                                    syncState = syncState,
                                    userDisplayName = userDisplayName,
                                    userPhotoUrl = userPhotoUrl,
                                    isBusy = isBusy,
                                    onSelectChannel = viewModel::onItemSelected,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onRefreshXtream = viewModel::refreshPlaylist,
                                    onOpenAddPlaylist = { showAddSheet = true },
                                    onOpenPlaylists = {
                                        showProfile = false
                                        showPlaylists = true
                                    },
                                    onLoadDemoStreams = viewModel::loadDemoStreams,
                                    onOpenProfile = {
                                        showPlaylists = false
                                        showProfile = true
                                    },
                                    initialScrollState = viewModel.getBrowseScrollState(StreamContentType.SERIES),
                                    onUpdateScrollState = { fn -> viewModel.updateBrowseScrollState(StreamContentType.SERIES, fn) },
                                    isOverlayOpen = isOverlayOpen,
                                    hasInlineMiniPlayer = false,
                                    activePlayingChannelId = null,
                                    browsePreviewDetail = browsePreviewDetail,
                                    onRequestBrowsePreview = viewModel::requestBrowsePreview,
                                )

                                AppTab.MOVIES.name -> CatalogBrowseScreen(
                                    contentType = StreamContentType.VOD,
                                    playlistsState = playlistsState,
                                    channelsState = channelsState,
                                    xtreamCatalogs = xtreamCatalogs,
                                    catalogLoadingIds = catalogLoadingIds,
                                    catalogErrors = catalogErrors,
                                    syncState = syncState,
                                    userDisplayName = userDisplayName,
                                    userPhotoUrl = userPhotoUrl,
                                    isBusy = isBusy,
                                    onSelectChannel = viewModel::onItemSelected,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onRefreshXtream = viewModel::refreshPlaylist,
                                    onOpenAddPlaylist = { showAddSheet = true },
                                    onOpenPlaylists = {
                                        showProfile = false
                                        showPlaylists = true
                                    },
                                    onLoadDemoStreams = viewModel::loadDemoStreams,
                                    onOpenProfile = {
                                        showPlaylists = false
                                        showProfile = true
                                    },
                                    initialScrollState = viewModel.getBrowseScrollState(StreamContentType.VOD),
                                    onUpdateScrollState = { fn -> viewModel.updateBrowseScrollState(StreamContentType.VOD, fn) },
                                    isOverlayOpen = isOverlayOpen,
                                    hasInlineMiniPlayer = false,
                                    activePlayingChannelId = null,
                                    browsePreviewDetail = browsePreviewDetail,
                                    onRequestBrowsePreview = viewModel::requestBrowsePreview,
                                )

                                AppTab.FAVORITES.name -> FavoritesScreen(
                                    channelsState = channelsState,
                                    liveStreamUrls = liveStreamUrls,
                                    liveArchiveDays = liveArchiveDays,
                                    onPlayChannel = viewModel::onItemSelected,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onClearProgress = viewModel::clearChannelProgress,
                                    userDisplayName = userDisplayName,
                                    userPhotoUrl = userPhotoUrl,
                                    onOpenPlaylists = {
                                        showProfile = false
                                        showPlaylists = true
                                    },
                                    onOpenProfile = {
                                        showPlaylists = false
                                        showProfile = true
                                    },
                                )
                            }
                        }
                    }
                    }

                    if (useOverlayTiviMateSidebar) {
                        val activeScreenKey = when {
                            showProfile -> "PROFILE"
                            showPlaylists -> "PLAYLISTS"
                            else -> currentTab.name
                        }
                        TiviMateCollapsibleSidebar(
                            activeScreenKey = activeScreenKey,
                            currentTab = currentTab,
                            showProfile = showProfile,
                            showPlaylists = showPlaylists,
                            railFocusRequesters = railFocusRequesters,
                            playlistsFocusRequester = playlistsRailFocusRequester,
                            settingsFocusRequester = settingsRailFocusRequester,
                            isOverlayOpen = isOverlayOpen,
                            onSelectTab = { tab ->
                                showProfile = false
                                showPlaylists = false
                                currentTab = tab
                            },
                            onOpenPlaylists = {
                                showProfile = false
                                showPlaylists = true
                            },
                            onOpenSettings = {
                                showPlaylists = false
                                showProfile = true
                            },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .zIndex(4f),
                        )
                    }
                }
            }
            } // end LocalUsingSideRail
        }

        if (playerChannel != null) {
            PlayerScreen(
                channel = playerChannel,
                autoResume = preferences.autoResume,
                seekStepSeconds = preferences.seekStepSeconds,
                onSaveProgress = { ch, pos, dur, vod, onSaved ->
                    viewModel.savePlaybackProgress(ch, pos, dur, vod, onSaved)
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onPreviousChannel = { viewModel.playAdjacentChannel(-1) },
                onNextChannel = { viewModel.playAdjacentChannel(1) },
                onPlaybackEnded = viewModel::onPlaybackEnded,
                onClose = viewModel::closePlayer,
                isMinimized = isPlayerMinimized,
                canMinimizeOnBack = isOnLiveTab,
                onMinimize = viewModel::minimizePlayer,
                onExpand = viewModel::expandPlayer,
                epgState = activeChannelEpgState,
                activeCatchUp = activeCatchUp,
                onPlayCatchUp = viewModel::playCatchUpProgram,
                onReturnToLive = viewModel::returnToLiveStream,
                onRefreshEpg = viewModel::refreshActiveChannelEpg,
                supportsLiveTimeshift = activeChannelSupportsTimeshift,
                liveArchiveWindowMs = activeLiveArchiveWindowMs,
                onSeekLiveTimeshift = viewModel::seekLiveTimeshift,
                categoryChannels = activeCategoryChannels,
                liveCategories = activeLiveCategories,
                onLoadCategoryChannels = viewModel::getLiveChannelsForCategory,
                onSelectChannel = viewModel::selectChannelFromPlayer,
                onDockedMiniPlayerChanged = { dockedMiniPlayer = it },
                isWindowHandoverInProgress = { viewModel.switchingEpisodeTitle.value != null },
            )
        } else if (switchingEpisodeTitle != null) {
            val transitionTitle = switchingEpisodeTitle.orEmpty()
            val transitionFocusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                runCatching { transitionFocusRequester.requestFocus() }
            }
            BackHandler {
                viewModel.closePlayer()
                var ctx = rootContext
                var hostActivity: Activity? = null
                while (ctx is ContextWrapper) {
                    if (ctx is Activity) {
                        hostActivity = ctx
                        break
                    }
                    ctx = ctx.baseContext
                }
                hostActivity?.window?.let { win ->
                    win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    val attrs = win.attributes
                    attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    win.attributes = attrs
                    WindowCompat.getInsetsController(win, win.decorView).show(WindowInsetsCompat.Type.systemBars())
                }
                hostActivity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .focusRequester(transitionFocusRequester)
                    .focusable()
                    .testTag("episode_switch_transition_overlay"),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(horizontal = 32.dp),
                ) {
                    CircularProgressIndicator(
                        color = TiviMateFocusAccent,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(38.dp),
                    )
                    if (transitionTitle.isNotBlank()) {
                        Text(
                            text = transitionTitle,
                            color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddPlaylistBottomSheet(
            isBusy = isBusy,
            onDismiss = { showAddSheet = false },
            onImportXtream = { name, serverUrl, username, password, includeLive, includeVod, includeSeries ->
                viewModel.importXtream(
                    name = name,
                    serverUrl = serverUrl,
                    username = username,
                    password = password,
                    includeLive = includeLive,
                    includeVod = includeVod,
                    includeSeries = includeSeries,
                ) { success ->
                    if (success) showAddSheet = false
                }
            },
            onImportUrl = { name, url ->
                viewModel.importFromUrl(name, url) { success ->
                    if (success) showAddSheet = false
                }
            },
            onImportText = { name, rawText ->
                viewModel.importFromText(name, rawText) { success ->
                    if (success) showAddSheet = false
                }
            },
            onAddSingleStream = { title, group, url, type ->
                viewModel.addSingleStream(title, group, url, type) { success ->
                    if (success) showAddSheet = false
                }
            },
            onLoadDemo = {
                viewModel.loadDemoStreams()
                showAddSheet = false
            },
        )
    }

    val detailItem = selectedDetailItem
    if (detailItem != null) {
        val watchedChannels = (channelsState as? com.example.data.UiState.Success)?.data.orEmpty()
        MediaDetailSheet(
            item = detailItem,
            seriesDetailState = seriesDetailState,
            vodDetailInfo = vodDetailInfo,
            watchedChannels = watchedChannels,
            onDismiss = viewModel::closeMediaDetail,
            onToggleFavorite = viewModel::toggleFavorite,
            onPlayVod = { ch, restart -> viewModel.openPlayer(ch, forceFromStart = restart) },
            onPlayEpisode = viewModel::playEpisode,
        )
    }

    if (showExitConfirmDialog) {
        ExitAppConfirmDialog(
            onDismiss = { showExitConfirmDialog = false },
            onConfirmExit = {
                showExitConfirmDialog = false
                viewModel.closePlayer()
                context.findActivity()?.finish()
            },
        )
    }

    val favMenuTarget = pendingFavoriteMenuItem
    if (favMenuTarget != null) {
        val cloudChannels = (channelsState as? com.example.data.UiState.Success)?.data.orEmpty()
        val liveRecord = cloudChannels.firstOrNull {
            it.id == favMenuTarget.id ||
                (favMenuTarget.streamUrl.isNotBlank() && it.streamUrl == favMenuTarget.streamUrl)
        }
        val effectiveFavorite = liveRecord?.favorite ?: favMenuTarget.favorite
        ItemFavoriteActionDialog(
            channel = favMenuTarget,
            isFavorite = effectiveFavorite,
            onToggleFavorite = {
                pendingFavoriteMenuItem = null
                viewModel.toggleFavorite(liveRecord ?: favMenuTarget)
            },
            onDismiss = { pendingFavoriteMenuItem = null },
        )
    }
    } // end CompositionLocalProvider(LocalFavoriteMenuRequester)
}

@Composable
private fun ExitAppConfirmDialog(
    onDismiss: () -> Unit,
    onConfirmExit: () -> Unit,
) {
    val cancelFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(60L)
        runCatching { cancelFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 280.dp, max = 356.dp)
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF151F2B),
            shadowElevation = 20.dp,
            border = BorderStroke(1.dp, Color(0xFF283A4E)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF2A1920)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = null,
                        tint = Color(0xFFF27681),
                        modifier = Modifier.size(23.dp),
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.exit_confirm_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color(0xFFF1F5FA),
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.exit_confirm_message),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    ),
                    color = Color(0xFF96AAC0),
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExitDialogActionButton(
                        label = stringResource(R.string.cancel_action),
                        destructive = false,
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(cancelFocusRequester)
                            .testTag("exit_dialog_cancel"),
                    )
                    ExitDialogActionButton(
                        label = stringResource(R.string.exit_confirm_action),
                        destructive = true,
                        onClick = onConfirmExit,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exit_dialog_confirm"),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExitDialogActionButton(
    label: String,
    destructive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(9.dp)
    val bgColor = when {
        isFocused && destructive -> Color(0xFFE55362)
        isFocused -> TiviMateHighlightBar
        destructive -> Color(0xFF2B1820)
        else -> Color(0xFF1F2C3B)
    }
    val borderColor = when {
        isFocused && destructive -> Color(0xFFFFA3AC)
        isFocused -> TiviMateHighlightBar
        destructive -> Color(0xFF5A2A34)
        else -> Color(0xFF314459)
    }
    val fgColor = when {
        isFocused && destructive -> Color.White
        isFocused -> TiviMateHighlightContent
        destructive -> Color(0xFFF58A94)
        else -> Color(0xFFDDE7F2)
    }

    Surface(
        onClick = onClick,
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .height(48.dp)
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            if (destructive) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.5.sp,
                    fontWeight = if (isFocused || destructive) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Authentic TiviMate v5.x zero-relayout floating navigation menu (matched directly to TV UI):
 * - Collapsed: clean borderless 52.dp vertically-centered white icon rail (no boxes, no dividers).
 * - Expanded: floating vertically-centered rounded slate card (#263244, 14.dp radius, soft shadow)
 *   hovering over the category column with EkoTV brand header and bright off-white pill focus!
 * - Main content keeps a fixed 52.dp start inset so zero relayout occurs on expand/collapse.
 */
@Composable
private fun TiviMateCollapsibleSidebar(
    activeScreenKey: String,
    currentTab: AppTab,
    showProfile: Boolean,
    showPlaylists: Boolean,
    railFocusRequesters: Map<AppTab, FocusRequester>,
    playlistsFocusRequester: FocusRequester,
    settingsFocusRequester: FocusRequester,
    isOverlayOpen: Boolean,
    onSelectTab: (AppTab) -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sidebarHasFocus by remember { mutableStateOf(false) }
    var forceCollapsed by remember { mutableStateOf(false) }
    var pendingCloseTick by remember { mutableIntStateOf(0) }
    var pendingTargetKey by remember { mutableStateOf("") }
    val sidebarFocusBridge = LocalSidebarFocusBridge.current
    val focusManager = LocalFocusManager.current

    val isExpandedTarget = sidebarHasFocus && !forceCollapsed && !isOverlayOpen
    val expandProgress by animateFloatAsState(
        targetValue = if (isExpandedTarget) 1f else 0f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "tivimate_sidebar_expand",
    )
    val collapsedWidth = 52.dp
    val expandedWidth = 224.dp
    val currentWidth = collapsedWidth + (expandedWidth - collapsedWidth) * expandProgress
    val startInset = (14f * expandProgress).dp
    val labelAlpha = ((expandProgress - 0.14f) / 0.86f).coerceIn(0f, 1f)
    val cardShape = RoundedCornerShape((14f * expandProgress).dp)

    val moveFocusToContent: () -> Boolean = remember(sidebarFocusBridge, activeScreenKey, focusManager) {
        {
            val handledByBridge = if (
                sidebarFocusBridge != null &&
                (sidebarFocusBridge.ownerKey.isEmpty() || sidebarFocusBridge.ownerKey == activeScreenKey)
            ) {
                sidebarFocusBridge.requestPrimaryContentFocus?.invoke() == true
            } else {
                false
            }
            if (handledByBridge) {
                true
            } else {
                focusManager.moveFocus(FocusDirection.Right)
            }
        }
    }

    val closeSidebarToTarget: (String) -> Unit = { targetKey ->
        forceCollapsed = true
        pendingTargetKey = targetKey
        pendingCloseTick++
    }

    // After clicking a main menu item, smoothly collapse the floating sidebar and transfer focus
    // straight into the newly opened screen so the user can browse immediately and press Left to re-open.
    LaunchedEffect(pendingCloseTick) {
        if (pendingCloseTick == 0) return@LaunchedEffect
        val target = pendingTargetKey
        val expectsBridge = target == AppTab.LIVE.name ||
            target == AppTab.SERIES.name ||
            target == AppTab.MOVIES.name ||
            target == AppTab.FAVORITES.name

        var transferred = false
        if (expectsBridge) {
            // Allow the destination composable to mount and register its SidebarFocusBridge
            for (attempt in 0 until 18) {
                val bridge = sidebarFocusBridge
                if (bridge != null && bridge.ownerKey == target) {
                    if (bridge.requestPrimaryContentFocus?.invoke() == true) {
                        transferred = true
                        break
                    }
                }
                delay(18L)
            }
        }
        if (!transferred) {
            delay(36L)
            for (attempt in 0 until 8) {
                if (focusManager.moveFocus(FocusDirection.Right)) {
                    transferred = true
                    break
                }
                delay(20L)
            }
        }
        if (!transferred && sidebarHasFocus) {
            focusManager.clearFocus(force = true)
        }
        // Once focus has left the sidebar, clear forceCollapsed so pressing Left re-opens it immediately.
        if (!sidebarHasFocus) {
            forceCollapsed = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle GPU scrim behind the floating menu card when expanded; tapping outside closes the menu
        if (expandProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = expandProgress * 0.34f }
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        forceCollapsed = true
                        if (!moveFocusToContent()) {
                            focusManager.clearFocus(force = true)
                        }
                    },
            )
        }

        // Fixed slim dark slate lane on the far left for the collapsed icon strip
        Box(
            modifier = Modifier
                .width(collapsedWidth)
                .fillMaxHeight()
                .background(TiviMateSidebarBg),
        )

        // Vertically centered floating card (when expanded) / borderless icon strip (when collapsed)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = startInset, top = 16.dp, bottom = 16.dp)
                .width(currentWidth)
                .shadow(
                    elevation = if (expandProgress > 0.04f) (22f * expandProgress).dp else 0.dp,
                    shape = cardShape,
                    clip = false,
                )
                .clip(cardShape)
                .background(
                    if (expandProgress > 0.02f) {
                        TiviMateFloatingMenuBg.copy(alpha = expandProgress * 0.97f)
                    } else {
                        Color.Transparent
                    }
                )
                .onFocusChanged { state ->
                    val next = state.hasFocus || state.isFocused
                    val entered = !sidebarHasFocus && next
                    if (sidebarHasFocus != next) sidebarHasFocus = next
                    if (entered || !next) {
                        forceCollapsed = false
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            // Fixed 224.dp inner column so icons never wobble horizontally during expand/collapse
            Column(
                modifier = Modifier
                    .width(expandedWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = if (expandProgress > 0.05f) 14.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // Brand header appears inside the expanded floating card (like "tivimate Premium")
                if (expandProgress > 0.08f) {
                    val sidebarLogoPreview = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.ic_ekotv_tv_icon_1798833587632)
                    } else null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 14.dp, top = 2.dp, bottom = 14.dp)
                            .graphicsLayer { alpha = labelAlpha },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = R.drawable.ic_ekotv_tv_icon_1798833587632,
                            contentDescription = stringResource(R.string.cd_app_logo),
                            placeholder = sidebarLogoPreview,
                            error = sidebarLogoPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = "Eko",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp,
                            ),
                            color = TiviMateFocusAccent,
                            maxLines = 1,
                        )
                        Text(
                            text = "TV",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.3).sp,
                            ),
                            color = Color.White,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Pro",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = Color(0xFFB8C7D9),
                            maxLines = 1,
                        )
                    }
                }

                AppTab.entries.forEach { tab ->
                    val selected = !showProfile && !showPlaylists && currentTab == tab
                    TiviMateSidebarRow(
                        icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        label = stringResource(tab.labelRes),
                        selected = selected,
                        labelAlpha = labelAlpha,
                        isExpanded = expandProgress > 0.1f,
                        focusRequester = railFocusRequesters.getValue(tab),
                        canFocus = !isOverlayOpen,
                        onMoveRight = moveFocusToContent,
                        onClick = {
                            onSelectTab(tab)
                            closeSidebarToTarget(tab.name)
                        },
                        modifier = Modifier.testTag("rail_${tab.route}"),
                    )
                }

                TiviMateSidebarRow(
                    icon = if (showPlaylists) Icons.Rounded.PlaylistPlay else Icons.Outlined.PlaylistPlay,
                    label = stringResource(R.string.nav_playlists),
                    selected = showPlaylists,
                    labelAlpha = labelAlpha,
                    isExpanded = expandProgress > 0.1f,
                    focusRequester = playlistsFocusRequester,
                    canFocus = !isOverlayOpen,
                    onMoveRight = moveFocusToContent,
                    onClick = {
                        onOpenPlaylists()
                        closeSidebarToTarget("PLAYLISTS")
                    },
                    modifier = Modifier.testTag("rail_playlists"),
                )

                TiviMateSidebarRow(
                    icon = if (showProfile) Icons.Rounded.Settings else Icons.Outlined.Settings,
                    label = stringResource(R.string.profile_title),
                    selected = showProfile,
                    labelAlpha = labelAlpha,
                    isExpanded = expandProgress > 0.1f,
                    focusRequester = settingsFocusRequester,
                    canFocus = !isOverlayOpen,
                    onMoveRight = moveFocusToContent,
                    onClick = {
                        onOpenSettings()
                        closeSidebarToTarget("PROFILE")
                    },
                    modifier = Modifier.testTag("rail_settings"),
                )
            }
        }
    }
}

@Composable
private fun TiviMateSidebarRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    labelAlpha: Float,
    isExpanded: Boolean,
    focusRequester: FocusRequester,
    canFocus: Boolean,
    onMoveRight: () -> Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = if (isFocused) TiviMateHighlightBar else Color.Transparent
    val contentColor = when {
        isFocused -> TiviMateHighlightContent
        selected -> if (isExpanded) Color.White else TiviMateFocusAccent
        else -> Color(0xFFD6E0EC)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (isExpanded) 10.dp else 4.dp)
            .height(44.dp)
            .focusRequester(focusRequester)
            .focusProperties { this.canFocus = canFocus }
            .onFocusChanged { state ->
                val focusedNow = state.isFocused || state.hasFocus
                if (isFocused != focusedNow) isFocused = focusedNow
            }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                ) {
                    onMoveRight()
                } else {
                    false
                }
            }
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 15.sp,
                fontWeight = if (isFocused || selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
                .graphicsLayer { alpha = labelAlpha },
        )
    }
}

@Composable
private fun CompactPhoneNavigationRail(
    currentTab: AppTab,
    showProfile: Boolean,
    showPlaylists: Boolean,
    railFocusRequesters: Map<AppTab, FocusRequester>,
    isOverlayOpen: Boolean,
    onSelectTab: (AppTab) -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    Surface(
        color = TiviMateSidebarBg,
        tonalElevation = 0.dp,
        modifier = Modifier
            .width(56.dp)
            .fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            AppTab.entries.forEach { tab ->
                val selected = !showProfile && !showPlaylists && currentTab == tab
                val fgColor = if (selected) TiviMateFocusAccent else Color(0xFF8CA0B6)
                val tabRequester = railFocusRequesters[tab]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .then(if (tabRequester != null) Modifier.focusRequester(tabRequester) else Modifier)
                        .focusProperties { canFocus = !isOverlayOpen }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true),
                            onClick = { onSelectTab(tab) },
                        )
                        .testTag("rail_${tab.route}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(if (selected) 22.dp else 0.dp)
                            .background(TiviMateFocusAccent),
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = stringResource(tab.labelRes),
                            tint = fgColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f).heightIn(min = 8.dp))
            HorizontalDivider(color = TiviMateDivider, thickness = 1.dp)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onOpenPlaylists),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlaylistPlay,
                    contentDescription = stringResource(R.string.nav_playlists),
                    tint = if (showPlaylists) TiviMateFocusAccent else Color(0xFF8CA0B6),
                    modifier = Modifier.size(20.dp),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onOpenProfile),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.profile_title),
                    tint = if (showProfile) TiviMateFocusAccent else Color(0xFF8CA0B6),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
