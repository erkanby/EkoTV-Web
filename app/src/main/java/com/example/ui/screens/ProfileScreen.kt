package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChannelItem
import com.example.data.IptvRepository
import com.example.data.PlaybackSyncState
import com.example.data.Playlist
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.ui.components.FormatUtils
import com.example.ui.components.LocalUsingSideRail
import com.example.ui.components.TiviMateLiveClock
import com.example.ui.theme.TiviMateDivider
import com.example.ui.theme.TiviMateFocusAccent
import com.example.ui.theme.TiviMateFocusFill
import com.example.ui.theme.TiviMateHighlightBar
import com.example.ui.theme.TiviMateHighlightContent
import com.example.ui.theme.TiviMatePanelBg
import com.example.ui.theme.TiviMateRowBg

@Composable
fun ProfileScreen(
    displayName: String,
    email: String,
    photoUrl: String?,
    playlistsState: UiState<List<Playlist>>,
    channelsState: UiState<List<ChannelItem>>,
    totalCatalogCount: Int = 0,
    syncState: PlaybackSyncState?,
    preferences: UserPreferences,
    onUpdatePreferences: (autoResume: Boolean, seekStepSeconds: Long) -> Unit,
    onSignOut: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val usingSideRail = LocalUsingSideRail.current
    val playlistCount = (playlistsState as? UiState.Success)?.data?.size ?: 0
    val channels = (channelsState as? UiState.Success)?.data.orEmpty()
    val favoriteCount = channels.count { it.favorite }
    val displayChannelCount = maxOf(channels.size, totalCatalogCount)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // TiviMate flat settings top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("profile_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color(0xFFD6E2F0),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.profile_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (usingSideRail) {
                TiviMateLiveClock()
            }
        }
        HorizontalDivider(color = TiviMateDivider, thickness = 1.dp)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                item(key = "sec_account") {
                    SettingsSectionTitle("HESAP VE EŞİTLEME")
                }

                // Account summary strip (flat TiviMate panel)
                item(key = "account_card") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(TiviMatePanelBg),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(TiviMateFocusFill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = FormatUtils.initials(displayName.ifBlank { "EK" }),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TiviMateFocusAccent,
                                )
                                if (!photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = photoUrl,
                                        contentDescription = displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape),
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName.ifBlank { "EkoTV Kullanıcısı" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (email.isNotBlank()) {
                                    Text(
                                        text = email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF8EA1B7),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(TiviMateFocusAccent.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = TiviMateFocusAccent,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Senkron aktif",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF7EC4FF),
                                )
                            }
                        }

                        HorizontalDivider(color = TiviMateDivider, thickness = 0.75.dp)

                        // Inline stats strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                        ) {
                            StatCell(stringResource(R.string.stats_playlists), playlistCount.toString(), Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(34.dp)
                                    .align(Alignment.CenterVertically)
                                    .background(TiviMateDivider),
                            )
                            StatCell(stringResource(R.string.stats_channels), displayChannelCount.toString(), Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(34.dp)
                                    .align(Alignment.CenterVertically)
                                    .background(TiviMateDivider),
                            )
                            StatCell(stringResource(R.string.stats_favorites), favoriteCount.toString(), Modifier.weight(1f))
                        }

                        HorizontalDivider(color = TiviMateDivider, thickness = 0.75.dp)

                        // Active device info row
                        TiviMateInfoRow(
                            icon = Icons.Rounded.Devices,
                            title = stringResource(R.string.active_device),
                            value = IptvRepository.currentDeviceName(),
                        )

                        if (syncState != null) {
                            HorizontalDivider(color = TiviMateDivider, thickness = 0.75.dp)
                            TiviMateInfoRow(
                                icon = Icons.Rounded.Sync,
                                title = "Son bulut kaydı",
                                value = "${syncState.channelTitle} • ${syncState.deviceName} (${FormatUtils.formatRelativeTimeTr(syncState.updatedAt)})",
                            )
                        }
                    }
                }

                item(key = "sec_playback") {
                    Spacer(Modifier.height(14.dp))
                    SettingsSectionTitle("OYNATMA")
                }

                // Auto-resume toggle row (TiviMate flat focusable settings row)
                item(key = "pref_auto_resume") {
                    TiviMateToggleRow(
                        icon = Icons.Rounded.PlayCircleOutline,
                        title = stringResource(R.string.auto_resume_title),
                        subtitle = stringResource(R.string.auto_resume_desc),
                        checked = preferences.autoResume,
                        onToggle = { enabled ->
                            onUpdatePreferences(enabled, preferences.seekStepSeconds)
                        },
                        switchTag = "auto_resume_switch",
                    )
                }

                // Seek step selector rows
                item(key = "pref_seek_header") {
                    Spacer(Modifier.height(14.dp))
                    SettingsSectionTitle(stringResource(R.string.seek_step_title).uppercase())
                }

                item(key = "pref_seek_steps") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(TiviMatePanelBg)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(5L, 10L, 15L, 30L).forEach { step ->
                            val selected = preferences.seekStepSeconds == step
                            TiviMateOptionChip(
                                label = "$step sn",
                                selected = selected,
                                onClick = { onUpdatePreferences(preferences.autoResume, step) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                item(key = "sec_session") {
                    Spacer(Modifier.height(14.dp))
                    SettingsSectionTitle("OTURUM")
                }

                // Sign Out flat TiviMate row
                item(key = "sign_out") {
                    TiviMateActionSettingsRow(
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        title = stringResource(R.string.sign_out),
                        subtitle = "Bulut eşitleme hesabından güvenle çık",
                        destructive = true,
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button"),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
        ),
        color = TiviMateFocusAccent,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = Color.White,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF7D92A8),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TiviMateInfoRow(
    icon: ImageVector,
    title: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF8CA0B6),
            modifier = Modifier.size(19.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF8CA0B6),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE2ECF6),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TiviMateToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    switchTag: String,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = if (isFocused) TiviMateHighlightBar else TiviMatePanelBg
    val primaryInk = if (isFocused) TiviMateHighlightContent else Color(0xFFE8F0F8)
    val secondaryInk = if (isFocused) TiviMateHighlightContent.copy(alpha = 0.72f) else Color(0xFF8EA1B7)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
            }
            .clickable { onToggle(!checked) }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused) TiviMateHighlightContent else Color(0xFF8CA0B6),
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                ),
                color = primaryInk,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryInk,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = TiviMateFocusAccent,
                uncheckedThumbColor = Color(0xFFB5C7DC),
                uncheckedTrackColor = TiviMateRowBg,
                uncheckedBorderColor = TiviMateDivider,
            ),
            modifier = Modifier.testTag(switchTag),
        )
    }
}

@Composable
private fun TiviMateOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = when {
        isFocused -> TiviMateHighlightBar
        selected -> TiviMateFocusFill
        else -> TiviMateRowBg
    }
    val fgColor = when {
        isFocused -> TiviMateHighlightContent
        selected -> Color.White
        else -> Color(0xFFB5C7DC)
    }

    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = if (isFocused) TiviMateHighlightContent else TiviMateFocusAccent,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isFocused || selected) FontWeight.Bold else FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
            color = fgColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun TiviMateActionSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    destructive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val bgColor = when {
        isFocused && destructive -> Color(0xFFD94A5A)
        isFocused -> TiviMateHighlightBar
        destructive -> Color(0xFF1F161D)
        else -> TiviMatePanelBg
    }
    val borderColor = when {
        isFocused && destructive -> Color(0xFFFF9CA6)
        isFocused -> TiviMateHighlightBar
        destructive -> Color(0xFF4F252F)
        else -> TiviMateDivider
    }
    val iconBadgeBg = when {
        isFocused && destructive -> Color.White.copy(alpha = 0.18f)
        isFocused -> TiviMateHighlightContent.copy(alpha = 0.12f)
        destructive -> Color(0xFF331A22)
        else -> TiviMateRowBg
    }
    val primaryInk = when {
        isFocused && destructive -> Color.White
        isFocused -> TiviMateHighlightContent
        destructive -> Color(0xFFF68B95)
        else -> Color(0xFFE8F0F8)
    }
    val secondaryInk = when {
        isFocused && destructive -> Color.White.copy(alpha = 0.82f)
        isFocused -> TiviMateHighlightContent.copy(alpha = 0.72f)
        destructive -> Color(0xFFA98C95)
        else -> Color(0xFF8EA1B7)
    }

    Surface(
        onClick = onClick,
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                val next = state.isFocused || state.hasFocus
                if (isFocused != next) isFocused = next
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconBadgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = primaryInk,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = primaryInk,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = primaryInk.copy(alpha = 0.75f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
