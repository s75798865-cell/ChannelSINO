package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory
import com.example.data.model.ServerSource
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

const val CARTOON_NETWORK_LOGO_URL =
    "https://upload.wikimedia.org/wikipedia/commons/thumb/8/80/Cartoon_Network_2010_logo.svg/960px-Cartoon_Network_2010_logo.svg.png"

const val CARTOON_NETWORK_GROUP_TITLE_AR = "مجموعة قنوات كرتون نتورك"
const val CARTOON_NETWORK_GROUP_TITLE_EN = "Cartoon Network Group"

fun isCartoonNetworkGroupChannel(channel: Channel): Boolean {
    if (channel.category != ChannelCategory.KIDS) return false
    return channel.id == "kids_cn_arabic" ||
        channel.id == "kids_cartoonito" ||
        channel.name.contains("Cartoon Network", ignoreCase = true) ||
        channel.name.contains("Cartoonito", ignoreCase = true)
}

private fun formatChannelCountAr(count: Int): String = when (count) {
    1 -> "قناة واحدة"
    2 -> "قناتان"
    in 3..10 -> "$count قنوات"
    else -> "$count قناة"
}

@Composable
fun CartoonNetworkFolderCard(
    channelCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused) BeinPurpleDark else BeinSurfaceCard
        ),
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.5.dp,
            color = if (isFocused) BeinAmberVip else BeinPurplePrimary
        ),
        modifier = modifier
            .onFocusChanged { isFocused = it.isFocused }
            .universalClickable(
                shape = RoundedCornerShape(16.dp),
                baseBorderColor = BeinPurplePrimary,
                baseBorderWidth = 1.5.dp,
                onClick = onClick
            )
            .testTag("cn_group_folder_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            BeinPurpleDark.copy(alpha = 0.85f),
                            BeinSurfaceCard
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top folder badge & channel count
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = BeinAmberVip.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, BeinAmberVip.copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = BeinAmberVip,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "ملف",
                                color = BeinAmberVip,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        color = BeinPurplePrimary.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = formatChannelCountAr(channelCount),
                            color = TextPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Cartoon Network logo on crisp white badge so the iconic B&W CN logo stands out
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(66.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, BeinBorder),
                        modifier = Modifier.size(width = 104.dp, height = 58.dp)
                    ) {
                        AsyncImage(
                            model = CARTOON_NETWORK_LOGO_URL,
                            contentDescription = CARTOON_NETWORK_GROUP_TITLE_AR,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    }
                }

                // Folder title
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = CARTOON_NETWORK_GROUP_TITLE_AR,
                        color = TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        lineHeight = 14.sp,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = CARTOON_NETWORK_GROUP_TITLE_EN,
                        color = TextSecondary,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Open folder footer pill
                Surface(
                    color = BeinPurplePrimary,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "فتح المجموعة",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CartoonNetworkFolderRowCard(
    channelCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused) BeinPurpleDark else BeinSurfaceCard
        ),
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.5.dp,
            color = if (isFocused) BeinAmberVip else BeinPurplePrimary
        ),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused }
            .universalClickable(
                shape = RoundedCornerShape(16.dp),
                baseBorderColor = BeinPurplePrimary,
                baseBorderWidth = 1.5.dp,
                onClick = onClick
            )
            .testTag("cn_group_folder_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BeinBorder),
                    modifier = Modifier.size(width = 64.dp, height = 42.dp)
                ) {
                    AsyncImage(
                        model = CARTOON_NETWORK_LOGO_URL,
                        contentDescription = CARTOON_NETWORK_GROUP_TITLE_AR,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = BeinAmberVip,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = CARTOON_NETWORK_GROUP_TITLE_AR,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "$CARTOON_NETWORK_GROUP_TITLE_EN • ${formatChannelCountAr(channelCount)}",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = BeinPurplePrimary,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "فتح",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun CartoonNetworkGroupDialog(
    channels: List<Channel>,
    selectedChannel: Channel?,
    selectedServer: ServerSource?,
    onSelectChannel: (Channel, ServerSource?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCopyLink: (Channel) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = BeinSurfaceCard,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, BeinPurplePrimary),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 24.dp)
                .testTag("cn_group_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BeinBorder),
                            modifier = Modifier.size(width = 62.dp, height = 40.dp)
                        ) {
                            AsyncImage(
                                model = CARTOON_NETWORK_LOGO_URL,
                                contentDescription = CARTOON_NETWORK_GROUP_TITLE_AR,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = CARTOON_NETWORK_GROUP_TITLE_AR,
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$CARTOON_NETWORK_GROUP_TITLE_EN • ${formatChannelCountAr(channels.size)}",
                                color = BeinAmberVip,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    FocusableIconButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        modifier = Modifier.testTag("cn_group_dialog_close")
                    ) { isActive ->
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق",
                            tint = if (isActive) BeinAmberVip else TextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(channels, key = { it.id }) { channel ->
                        val isPlaying = channel.id == selectedChannel?.id
                        val isCartoonNetworkLogo = channel.name.contains("Cartoon Network", ignoreCase = true)
                        Surface(
                            color = if (isPlaying) BeinPurpleDark else Color(0xFF141122),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isPlaying) 1.5.dp else 1.dp,
                                color = if (isPlaying) BeinEmeraldLive else BeinBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .universalClickable(
                                    shape = RoundedCornerShape(14.dp),
                                    baseBorderColor = if (isPlaying) BeinEmeraldLive else BeinBorder,
                                    baseBorderWidth = if (isPlaying) 1.5.dp else 1.dp,
                                    onClick = {
                                        onSelectChannel(channel, null)
                                        onDismiss()
                                    }
                                )
                                .testTag("cn_group_item_${channel.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isCartoonNetworkLogo) Color.White else BeinPurpleDark)
                                                .border(1.dp, BeinBorder, RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AsyncImage(
                                                model = channel.streamIcon,
                                                contentDescription = channel.name,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(4.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column {
                                            Text(
                                                text = channel.nameAr,
                                                color = TextPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${channel.name} • ${channel.resolutionBadge}",
                                                color = TextSecondary,
                                                fontSize = 10.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        FocusableIconButton(
                                            onClick = { onCopyLink(channel) },
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("cn_group_copy_${channel.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy Link",
                                                tint = BeinAmberVip,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        FocusableIconButton(
                                            onClick = { onToggleFavorite(channel.id) },
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("cn_group_fav_${channel.id}")
                                        ) { isActive ->
                                            Icon(
                                                imageVector = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                contentDescription = "Favorite",
                                                tint = if (channel.isFavorite) BeinCrimson else if (isActive) BeinAmberVip else TextMuted,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    items(channel.servers, key = { it.id }) { server ->
                                        val isServerActive = isPlaying && selectedServer?.id == server.id
                                        Surface(
                                            color = if (isServerActive) BeinPurplePrimary else BeinSurfaceCard,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isServerActive) Color.White.copy(alpha = 0.8f) else BeinBorder
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .universalClickable(
                                                    shape = RoundedCornerShape(10.dp),
                                                    baseBorderColor = if (isServerActive) Color.White.copy(alpha = 0.8f) else BeinBorder,
                                                    baseBorderWidth = 1.dp,
                                                    onClick = {
                                                        onSelectChannel(channel, server)
                                                        onDismiss()
                                                    }
                                                )
                                                .testTag("cn_group_server_${server.id}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isServerActive) Color.White else Color(server.status.colorHex)
                                                        )
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = server.name,
                                                    color = if (isServerActive) Color.White else TextPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    tint = if (isServerActive) Color.White else BeinEmeraldLive,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
