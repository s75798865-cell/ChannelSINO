package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.data.model.ServerSource
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import com.example.data.model.XtreamAccount
import com.example.ui.components.FocusableIconButton
import com.example.ui.components.universalClickable
import com.example.ui.theme.BeinAmberVip
import com.example.ui.theme.BeinBorder
import com.example.ui.theme.BeinCrimson
import com.example.ui.theme.BeinEmeraldLive
import com.example.ui.theme.BeinPurpleDark
import com.example.ui.theme.BeinPurplePrimary
import com.example.ui.theme.BeinSurfaceCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class ChannelLayoutMode(val label: String, val icon: ImageVector) {
    SECTIONS("Sections", Icons.Default.Dashboard),
    LIST("List", Icons.Default.ViewList),
    GRID("Grid", Icons.Default.GridView)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelsScreen(
    channels: List<Channel>,
    selectedChannel: Channel?,
    selectedServer: ServerSource?,
    selectedCategory: ChannelCategory,
    searchQuery: String,
    account: XtreamAccount,
    isRefreshing: Boolean,
    onRefreshXtream: () -> Unit,
    onCategorySelected: (ChannelCategory) -> Unit,
    onSearchChanged: (String) -> Unit,
    onSelectChannel: (Channel, ServerSource?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var layoutMode by remember { mutableStateOf(ChannelLayoutMode.SECTIONS) }

    var copyDialogChannel by remember { mutableStateOf<Channel?>(null) }
    var showCnGroupDialog by remember { mutableStateOf(false) }

    val cnGroupChannels = remember(channels) {
        channels.filter { isCartoonNetworkGroupChannel(it) }
    }

    val copyChannelLink: (Channel) -> Unit = { ch ->
        copyDialogChannel = ch
    }

    val categoryCounts = remember(channels) {
        channels.groupBy { it.category }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("channels_screen")
    ) {
        val isCompactPane = maxWidth < 480.dp
        val hPadding = if (isCompactPane) 12.dp else 16.dp

        Column(modifier = Modifier.fillMaxSize()) {
        // Xtream Server Active Banner (ZOHIR HAMAZO - XTREAM APPLICATION)
        Surface(
            color = BeinSurfaceCard,
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BeinBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hPadding, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(BeinAmberVip, BeinPurpleDark)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("👑", fontSize = 16.sp)
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "HIGH-SPEED LIVE NETWORK",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "VIP • 4K/FHD",
                                color = BeinEmeraldLive,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "All Live Servers Active • ${channels.size} Channels Online • Low Latency CDN",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                FocusableIconButton(
                    onClick = onRefreshXtream,
                    enabled = !isRefreshing,
                    modifier = Modifier.testTag("refresh_channels_btn")
                ) { isActive ->
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            color = if (isActive) BeinAmberVip else BeinPurplePrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Channels",
                            tint = if (isActive) BeinAmberVip else BeinPurplePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Active Channel Quick Copy M3U Bar (in front of all channels)
        if (selectedChannel != null) {
            Surface(
                color = BeinPurpleDark,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BeinAmberVip.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPadding, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayCircle,
                            contentDescription = null,
                            tint = BeinEmeraldLive,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "ACTIVE: ${selectedChannel.name}",
                                color = TextPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Working M3U • Stream #${selectedChannel.streamId}",
                                color = BeinAmberVip,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        color = BeinPurplePrimary,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .universalClickable(
                                shape = RoundedCornerShape(8.dp),
                                focusedBorderColor = BeinAmberVip,
                                baseBorderColor = BeinAmberVip.copy(alpha = 0.35f),
                                baseBorderWidth = 1.dp,
                                onClick = { copyChannelLink(selectedChannel) }
                            )
                            .testTag("copy_link_active_channel")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Link",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "copy link",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // Search field and Layout Switcher Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hPadding, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChanged,
                placeholder = {
                    Text(
                        "Search ${channels.size} live channels...",
                        fontSize = 12.5.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = BeinPurplePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = BeinSurfaceCard,
                    unfocusedContainerColor = BeinSurfaceCard,
                    focusedBorderColor = BeinPurplePrimary,
                    unfocusedBorderColor = BeinBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("channel_search_input")
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Layout Mode Switcher Pills
            Surface(
                color = BeinSurfaceCard,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BeinBorder)
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChannelLayoutMode.values().forEach { mode ->
                        val isModeSelected = layoutMode == mode
                        var isModeFocused by remember { mutableStateOf(false) }
                        val modeInteraction = remember { MutableInteractionSource() }
                        val isModeHovered by modeInteraction.collectIsHoveredAsState()
                        val modeActive = isModeFocused || isModeHovered
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .background(
                                    if (isModeSelected) BeinPurplePrimary else if (modeActive) BeinPurpleDark else Color.Transparent,
                                    RoundedCornerShape(9.dp)
                                )
                                .universalClickable(
                                    shape = RoundedCornerShape(9.dp),
                                    interactionSource = modeInteraction,
                                    onClick = { layoutMode = mode }
                                )
                                .onFocusChanged { isModeFocused = it.isFocused }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("layout_mode_${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = mode.icon,
                                contentDescription = mode.label,
                                tint = if (isModeSelected || modeActive) Color.White else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Category filter chips with channel count badges
        LazyRow(
            contentPadding = PaddingValues(horizontal = hPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            items(ChannelCategory.values()) { category ->
                val isSelected = category == selectedCategory
                val count = if (category == ChannelCategory.ALL) channels.size else (categoryCounts[category]?.size ?: 0)
                var isChipFocused by remember { mutableStateOf(false) }
                val chipInteraction = remember { MutableInteractionSource() }
                val isChipHovered by chipInteraction.collectIsHoveredAsState()
                val chipActive = isChipFocused || isChipHovered
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelected(category) },
                    interactionSource = chipInteraction,
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(category.iconEmoji, fontSize = 12.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (category == ChannelCategory.ALL) {
                                    "${category.label} ($count)"
                                } else {
                                    "${category.label} ($count) • ${category.labelAr}"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BeinPurplePrimary,
                        selectedLabelColor = Color.White,
                        containerColor = if (chipActive) BeinPurpleDark else BeinSurfaceCard,
                        labelColor = if (chipActive) Color.White else TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = if (chipActive) BeinAmberVip else if (isSelected) BeinPurplePrimary else BeinBorder,
                        selectedBorderColor = if (chipActive) BeinAmberVip else BeinPurplePrimary,
                        borderWidth = if (chipActive) 2.dp else 1.dp,
                        selectedBorderWidth = if (chipActive) 2.dp else 1.dp
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .pointerHoverIcon(PointerIcon.Hand)
                        .onFocusChanged { isChipFocused = it.isFocused }
                        .hoverable(chipInteraction)
                        .testTag("category_chip_${category.name}")
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Channels Display based on layout mode
        if (channels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No channels match your search or category",
                        color = TextSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else {
            when (layoutMode) {
                ChannelLayoutMode.SECTIONS -> {
                    if (selectedCategory == ChannelCategory.ALL && searchQuery.isBlank()) {
                        // Smart Sections Dashboard: curated carousels per category
                        SectionsDashboardView(
                            channels = channels,
                            selectedChannel = selectedChannel,
                            onSelectChannel = onSelectChannel,
                            onToggleFavorite = onToggleFavorite,
                            onCopyLink = copyChannelLink,
                            onSeeAllCategory = onCategorySelected,
                            onOpenCnGroup = { showCnGroupDialog = true }
                        )
                    } else {
                        // When a category or search filter is active, present with grid cards
                        ChannelsGridView(
                            channels = channels,
                            selectedChannel = selectedChannel,
                            onSelectChannel = onSelectChannel,
                            onToggleFavorite = onToggleFavorite,
                            onCopyLink = copyChannelLink,
                            groupCartoonNetworkFolder = selectedCategory == ChannelCategory.KIDS && searchQuery.isBlank(),
                            onOpenCnGroup = { showCnGroupDialog = true }
                        )
                    }
                }
                ChannelLayoutMode.GRID -> {
                    ChannelsGridView(
                        channels = channels,
                        selectedChannel = selectedChannel,
                        onSelectChannel = onSelectChannel,
                        onToggleFavorite = onToggleFavorite,
                        onCopyLink = copyChannelLink,
                        groupCartoonNetworkFolder = selectedCategory == ChannelCategory.KIDS && searchQuery.isBlank(),
                        onOpenCnGroup = { showCnGroupDialog = true }
                    )
                }
                ChannelLayoutMode.LIST -> {
                    ChannelsListView(
                        channels = channels,
                        selectedChannel = selectedChannel,
                        selectedServer = selectedServer,
                        onSelectChannel = onSelectChannel,
                        onToggleFavorite = onToggleFavorite,
                        onCopyLink = copyChannelLink,
                        groupCartoonNetworkFolder = selectedCategory == ChannelCategory.KIDS && searchQuery.isBlank(),
                        onOpenCnGroup = { showCnGroupDialog = true }
                    )
                }
            }
        }
        }

        if (showCnGroupDialog && cnGroupChannels.isNotEmpty()) {
            CartoonNetworkGroupDialog(
                channels = cnGroupChannels,
                selectedChannel = selectedChannel,
                selectedServer = selectedServer,
                onSelectChannel = onSelectChannel,
                onToggleFavorite = onToggleFavorite,
                onCopyLink = copyChannelLink,
                onDismiss = { showCnGroupDialog = false }
            )
        }

        copyDialogChannel?.let { ch ->
            CopyChannelLinkDialog(
                channel = ch,
                onDismiss = { copyDialogChannel = null }
            )
        }
    }
}

/**
 * Sections Dashboard view: Displays grouped carousels by category with "See All" action.
 */
@Composable
fun SectionsDashboardView(
    channels: List<Channel>,
    selectedChannel: Channel?,
    onSelectChannel: (Channel, ServerSource?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCopyLink: (Channel) -> Unit,
    onSeeAllCategory: (ChannelCategory) -> Unit,
    onOpenCnGroup: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sectionCategories = listOf(
        ChannelCategory.BEIN_FHD,
        ChannelCategory.BEIN_FR_EN,
        ChannelCategory.BEIN_ENT,
        ChannelCategory.OSN,
        ChannelCategory.ARABIC_SPORTS,
        ChannelCategory.THMANYAH,
        ChannelCategory.KIDS,
        ChannelCategory.MBC,
        ChannelCategory.ROTANA,
        ChannelCategory.TUNISIA,
        ChannelCategory.ALGERIA,
        ChannelCategory.MOROCCO,
        ChannelCategory.LIBYA,
        ChannelCategory.MAURITANIA,
        ChannelCategory.EGYPT,
        ChannelCategory.SUDAN,
        ChannelCategory.SAUDI,
        ChannelCategory.UAE,
        ChannelCategory.QATAR,
        ChannelCategory.KUWAIT,
        ChannelCategory.BAHRAIN,
        ChannelCategory.OMAN,
        ChannelCategory.YEMEN,
        ChannelCategory.IRAQ,
        ChannelCategory.JORDAN,
        ChannelCategory.PALESTINE,
        ChannelCategory.SYRIA,
        ChannelCategory.LEBANON,
        ChannelCategory.SOMALIA
    )

    val groupedChannels = remember(channels) {
        channels.groupBy { it.category }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        sectionCategories.forEach { category ->
            val sectionList = groupedChannels[category].orEmpty()
            if (sectionList.isNotEmpty()) {
                item(key = "section_${category.name}") {
                    SectionBlock(
                        category = category,
                        channels = sectionList,
                        selectedChannel = selectedChannel,
                        onSelectChannel = onSelectChannel,
                        onToggleFavorite = onToggleFavorite,
                        onCopyLink = onCopyLink,
                        onSeeAll = { onSeeAllCategory(category) },
                        onOpenCnGroup = onOpenCnGroup
                    )
                }
            }
        }
    }
}

@Composable
fun SectionBlock(
    category: ChannelCategory,
    channels: List<Channel>,
    selectedChannel: Channel?,
    onSelectChannel: (Channel, ServerSource?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCopyLink: (Channel) -> Unit,
    onSeeAll: () -> Unit,
    onOpenCnGroup: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Section Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(category.iconEmoji, fontSize = 16.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = category.label,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = BeinPurpleDark,
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BeinBorder)
                        ) {
                            Text(
                                text = "${channels.size}",
                                color = BeinAmberVip,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = category.labelAr,
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            TextButton(
                onClick = onSeeAll,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .pointerHoverIcon(PointerIcon.Hand)
                    .testTag("see_all_${category.name}")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "See All",
                        color = BeinPurplePrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "See All",
                        tint = BeinPurplePrimary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Horizontal Row of Channel Cards
        val cnGroup = if (category == ChannelCategory.KIDS) {
            channels.filter { isCartoonNetworkGroupChannel(it) }
        } else {
            emptyList()
        }
        val displayedChannels = if (cnGroup.isNotEmpty()) {
            channels.filterNot { isCartoonNetworkGroupChannel(it) }
        } else {
            channels
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (cnGroup.isNotEmpty()) {
                item(key = "cn_group_folder") {
                    CartoonNetworkFolderCard(
                        channelCount = cnGroup.size,
                        onClick = onOpenCnGroup,
                        modifier = Modifier
                            .width(156.dp)
                            .height(234.dp)
                    )
                }
            }
            items(displayedChannels, key = { it.id }) { channel ->
                val isPlaying = channel.id == selectedChannel?.id
                SectionChannelCard(
                    channel = channel,
                    isPlaying = isPlaying,
                    onChannelClick = { onSelectChannel(channel, null) },
                    onToggleFavorite = { onToggleFavorite(channel.id) },
                    onCopyLink = { onCopyLink(channel) }
                )
            }
        }
    }
}

@Composable
fun SectionChannelCard(
    channel: Channel,
    isPlaying: Boolean,
    onChannelClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopyLink: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused || isPlaying) BeinPurpleDark else BeinSurfaceCard
        ),
        modifier = modifier
            .width(156.dp)
            .height(234.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .universalClickable(
                shape = RoundedCornerShape(16.dp),
                focusedBorderColor = BeinAmberVip,
                baseBorderColor = if (isPlaying) BeinPurplePrimary else BeinBorder,
                baseBorderWidth = if (isPlaying) 1.5.dp else 1.dp,
                onClick = onChannelClick
            )
            .testTag("section_card_${channel.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top badges (Resolution & Live & Favorite)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = if (channel.resolutionBadge.contains("4K", ignoreCase = true)) BeinAmberVip.copy(alpha = 0.2f) else BeinBorder,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = channel.resolutionBadge,
                        color = if (channel.resolutionBadge.contains("4K", ignoreCase = true)) BeinAmberVip else TextSecondary,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (channel.isLiveNow) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(BeinCrimson)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    FocusableIconButton(
                        onClick = onToggleFavorite,
                        minSize = 48.dp,
                        modifier = Modifier.testTag("favorite_btn_section_${channel.id}")
                    ) { isFavActive ->
                        Icon(
                            imageVector = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (channel.isFavorite) BeinCrimson else if (isFavActive) BeinAmberVip else TextMuted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Channel Icon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                contentAlignment = Alignment.Center
            ) {
                if (channel.streamIcon.isNotBlank()) {
                    AsyncImage(
                        model = channel.streamIcon,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(52.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(BeinPurplePrimary, BeinPurpleDark)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = channel.number.toString(),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Channel Names
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = channel.name,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = channel.nameAr,
                    color = TextSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom Server count and Playing state
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = BeinPurpleDark,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "⚡ ${channel.servers.size} Srv",
                        color = BeinEmeraldLive,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }

                if (isPlaying) {
                    Surface(
                        color = BeinEmeraldLive.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "PLAYING",
                            color = BeinEmeraldLive,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = BeinPurplePrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Dedicated "copy link" button in front of channel
            Surface(
                color = BeinPurpleDark,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .universalClickable(
                        shape = RoundedCornerShape(8.dp),
                        focusedBorderColor = BeinAmberVip,
                        baseBorderColor = BeinAmberVip.copy(alpha = 0.6f),
                        baseBorderWidth = 1.dp,
                        onClick = onCopyLink
                    )
                    .testTag("copy_link_${channel.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Link",
                        tint = BeinAmberVip,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "copy link",
                        color = BeinAmberVip,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Grid View: 2-column responsive IPTV cards.
 */
@Composable
fun ChannelsGridView(
    channels: List<Channel>,
    selectedChannel: Channel?,
    onSelectChannel: (Channel, ServerSource?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCopyLink: (Channel) -> Unit,
    groupCartoonNetworkFolder: Boolean = false,
    onOpenCnGroup: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cnGroup = remember(channels, groupCartoonNetworkFolder) {
        if (groupCartoonNetworkFolder) channels.filter { isCartoonNetworkGroupChannel(it) } else emptyList()
    }
    val displayedChannels = remember(channels, cnGroup) {
        if (cnGroup.isNotEmpty()) channels.filterNot { isCartoonNetworkGroupChannel(it) } else channels
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columnsCount = when {
            maxWidth < 300.dp -> 1
            maxWidth > 580.dp -> 3
            else -> 2
        }
        val hPadding = if (maxWidth < 480.dp) 12.dp else 16.dp
        LazyVerticalGrid(
            columns = GridCells.Fixed(columnsCount),
            contentPadding = PaddingValues(start = hPadding, end = hPadding, top = 8.dp, bottom = 80.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (cnGroup.isNotEmpty()) {
                item(key = "cn_group_folder_grid") {
                    CartoonNetworkFolderCard(
                        channelCount = cnGroup.size,
                        onClick = onOpenCnGroup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(236.dp)
                    )
                }
            }
            items(displayedChannels, key = { it.id }) { channel ->
                val isPlaying = channel.id == selectedChannel?.id
                ChannelGridCard(
                    channel = channel,
                    isPlaying = isPlaying,
                    onChannelClick = { onSelectChannel(channel, null) },
                    onToggleFavorite = { onToggleFavorite(channel.id) },
                    onCopyLink = { onCopyLink(channel) }
                )
            }
        }
    }
}

@Composable
fun ChannelGridCard(
    channel: Channel,
    isPlaying: Boolean,
    onChannelClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopyLink: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused || isPlaying) BeinPurpleDark else BeinSurfaceCard
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(236.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .universalClickable(
                shape = RoundedCornerShape(16.dp),
                focusedBorderColor = BeinAmberVip,
                baseBorderColor = if (isPlaying) BeinPurplePrimary else BeinBorder,
                baseBorderWidth = if (isPlaying) 1.5.dp else 1.dp,
                onClick = onChannelClick
            )
            .testTag("channel_grid_card_${channel.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = if (channel.resolutionBadge.contains("4K", ignoreCase = true)) BeinAmberVip.copy(alpha = 0.2f) else BeinBorder,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = channel.resolutionBadge,
                        color = if (channel.resolutionBadge.contains("4K", ignoreCase = true)) BeinAmberVip else TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (channel.isLiveNow) {
                        Surface(
                            color = BeinCrimson.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "LIVE",
                                color = BeinCrimson,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    FocusableIconButton(
                        onClick = onToggleFavorite,
                        minSize = 48.dp,
                        modifier = Modifier.testTag("favorite_btn_grid_${channel.id}")
                    ) { isFavActive ->
                        Icon(
                            imageVector = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (channel.isFavorite) BeinCrimson else if (isFavActive) BeinAmberVip else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Channel Logo / Center Artwork
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                contentAlignment = Alignment.Center
            ) {
                if (channel.streamIcon.isNotBlank()) {
                    AsyncImage(
                        model = channel.streamIcon,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(56.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(BeinPurplePrimary, BeinPurpleDark)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = channel.number.toString(),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Channel titles
            Column {
                Text(
                    text = channel.name,
                    color = TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = channel.nameAr,
                    color = TextSecondary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Footer info
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ID #${channel.streamId}",
                    color = TextMuted,
                    fontSize = 9.sp
                )

                Surface(
                    color = if (isPlaying) BeinEmeraldLive.copy(alpha = 0.2f) else BeinPurpleDark,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isPlaying) "PLAYING" else "⚡ ${channel.servers.size} Srv",
                        color = if (isPlaying) BeinEmeraldLive else BeinEmeraldLive,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Dedicated "copy link" button in front of channel
            Surface(
                color = BeinPurpleDark,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .universalClickable(
                        shape = RoundedCornerShape(8.dp),
                        focusedBorderColor = BeinAmberVip,
                        baseBorderColor = BeinAmberVip.copy(alpha = 0.6f),
                        baseBorderWidth = 1.dp,
                        onClick = onCopyLink
                    )
                    .testTag("copy_link_${channel.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Link",
                        tint = BeinAmberVip,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "copy link",
                        color = BeinAmberVip,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * List View: Traditional detailed broadcast list with inline server chips.
 */
@Composable
fun ChannelsListView(
    channels: List<Channel>,
    selectedChannel: Channel?,
    selectedServer: ServerSource?,
    onSelectChannel: (Channel, ServerSource?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCopyLink: (Channel) -> Unit,
    groupCartoonNetworkFolder: Boolean = false,
    onOpenCnGroup: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cnGroup = remember(channels, groupCartoonNetworkFolder) {
        if (groupCartoonNetworkFolder) channels.filter { isCartoonNetworkGroupChannel(it) } else emptyList()
    }
    val displayedChannels = remember(channels, cnGroup) {
        if (cnGroup.isNotEmpty()) channels.filterNot { isCartoonNetworkGroupChannel(it) } else channels
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize()
    ) {
        if (cnGroup.isNotEmpty()) {
            item(key = "cn_group_folder_list") {
                CartoonNetworkFolderRowCard(
                    channelCount = cnGroup.size,
                    onClick = onOpenCnGroup
                )
            }
        }
        items(displayedChannels, key = { it.id }) { channel ->
            val isPlayingThis = channel.id == selectedChannel?.id
            ChannelListItem(
                channel = channel,
                isPlaying = isPlayingThis,
                activeServer = if (isPlayingThis) selectedServer else null,
                onChannelClick = { onSelectChannel(channel, null) },
                onServerSelect = { server -> onSelectChannel(channel, server) },
                onToggleFavorite = { onToggleFavorite(channel.id) },
                onCopyLink = { onCopyLink(channel) }
            )
        }
    }
}

@Composable
fun ChannelListItem(
    channel: Channel,
    isPlaying: Boolean,
    activeServer: ServerSource?,
    onChannelClick: () -> Unit,
    onServerSelect: (ServerSource) -> Unit,
    onToggleFavorite: () -> Unit,
    onCopyLink: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused || isPlaying) BeinPurpleDark else BeinSurfaceCard
        ),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused }
            .universalClickable(
                shape = RoundedCornerShape(16.dp),
                focusedBorderColor = BeinAmberVip,
                baseBorderColor = if (isPlaying) BeinPurplePrimary else BeinBorder,
                baseBorderWidth = if (isPlaying) 1.5.dp else 1.dp,
                focusedBorderWidth = 2.5.dp,
                onClick = onChannelClick
            )
            .testTag("channel_card_${channel.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Channel Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Logo or channel number badge
                    if (channel.streamIcon.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(BeinPurpleDark)
                                .border(1.dp, BeinBorder, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = channel.streamIcon,
                                contentDescription = channel.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(34.dp)
                                    .padding(2.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(BeinPurplePrimary, BeinPurpleDark)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = channel.number.toString(),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = channel.name,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = if (channel.resolutionBadge.contains("4K", ignoreCase = true)) BeinAmberVip.copy(alpha = 0.2f) else BeinBorder,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = channel.resolutionBadge,
                                    color = if (channel.resolutionBadge.contains("4K", ignoreCase = true)) BeinAmberVip else TextSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = channel.nameAr,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (channel.isLiveNow) {
                        Surface(
                            color = BeinCrimson.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BeinCrimson.copy(alpha = 0.4f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(BeinCrimson)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "LIVE",
                                    color = BeinCrimson,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Dedicated "copy link" button in front of channel
                    Surface(
                        color = BeinPurpleDark,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .universalClickable(
                                shape = RoundedCornerShape(8.dp),
                                focusedBorderColor = BeinAmberVip,
                                baseBorderColor = BeinAmberVip.copy(alpha = 0.6f),
                                baseBorderWidth = 1.dp,
                                onClick = onCopyLink
                            )
                            .testTag("copy_link_${channel.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Link",
                                tint = BeinAmberVip,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "copy link",
                                color = BeinAmberVip,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    FocusableIconButton(
                        onClick = onToggleFavorite,
                        minSize = 48.dp,
                        modifier = Modifier.testTag("favorite_btn_${channel.id}")
                    ) { isFavActive ->
                        Icon(
                            imageVector = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (channel.isFavorite) BeinCrimson else if (isFavActive) BeinAmberVip else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Current Show details
            Surface(
                color = BeinPurpleDark.copy(alpha = 0.6f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = null,
                        tint = BeinEmeraldLive,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Broadcast Stream #${channel.streamId} • ${channel.categoryName}",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Server Selector Row for this channel
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "SERVERS (${channel.servers.size})",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(start = 8.dp)
                ) {
                    items(channel.servers, key = { it.id }) { server ->
                        val isServerActive = isPlaying && activeServer?.id == server.id
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .background(
                                    if (isServerActive) BeinPurplePrimary else BeinSurfaceCard,
                                    RoundedCornerShape(12.dp)
                                )
                                .universalClickable(
                                    shape = RoundedCornerShape(12.dp),
                                    focusedBorderColor = BeinAmberVip,
                                    baseBorderColor = if (isServerActive) Color.White.copy(alpha = 0.8f) else BeinBorder,
                                    baseBorderWidth = 1.dp,
                                    onClick = { onServerSelect(server) }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("channel_card_server_${server.id}")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isServerActive) Color.White else Color(server.status.colorHex)
                                        )
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = server.name.substringBefore("(").trim(),
                                    color = if (isServerActive) Color.White else TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (isServerActive) FontWeight.Bold else FontWeight.Normal
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${server.latencyMs}ms",
                                    color = if (isServerActive) Color.White.copy(alpha = 0.8f) else BeinEmeraldLive,
                                    fontSize = 8.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
