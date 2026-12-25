package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.SwitchAccessShortcut
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.InputEventLog
import com.example.ui.theme.BeinAmberVip
import com.example.ui.theme.BeinBackground
import com.example.ui.theme.BeinBorder
import com.example.ui.theme.BeinEmeraldLive
import com.example.ui.theme.BeinPurpleDark
import com.example.ui.theme.BeinPurplePrimary
import com.example.ui.theme.BeinSurfaceCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import com.example.ui.components.FocusableIconButton
import com.example.ui.viewmodel.AppLanguage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TvControlsAuthorizationDialog(
    lastInputEvent: InputEventLog?,
    inputHistory: List<InputEventLog>,
    isTvMode: Boolean,
    appLanguage: AppLanguage = AppLanguage.ARABIC,
    onToggleLanguage: () -> Unit = {},
    onToggleTvMode: () -> Unit,
    onSimulateInput: (deviceType: String, deviceName: String, key: String, action: String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = BeinBackground,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, BeinPurplePrimary),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp)
                .testTag("tv_controls_dialog")
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // TV Leanback Banner Header
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, BeinAmberVip.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.tv_banner),
                            contentDescription = "ChannelSINO TV Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )

                        // Close button overlay (remote, controller & mouse friendly)
                        FocusableIconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                                .testTag("btn_close_controls_dialog")
                        ) { isActive ->
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = if (isActive) BeinAmberVip else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Subtitle Badge Overlay at bottom
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                    )
                                )
                                .padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = BeinEmeraldLive,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "HARDWARE & INPUT SUBSYSTEMS AUTHORIZED",
                                        color = BeinEmeraldLive,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                }

                                Text(
                                    text = "LEANBACK 4K",
                                    color = BeinAmberVip,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Title & TV Mode Switch
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Control & Hardware Authorization",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Native input drivers active for TV, Bluetooth Remote, Gamepad & Mouse",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // App Language Selector Card (Arabic / English)
                    Surface(
                        color = BeinSurfaceCard,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BeinBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(BeinAmberVip.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🌐", fontSize = 18.sp)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (appLanguage == AppLanguage.ARABIC) "لغة التطبيق (العربية)" else "App Language (English)",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (appLanguage == AppLanguage.ARABIC) "التغبيش أعلى اليسار في العربية والإنجليزية" else "Blur fixed at top-left in both languages",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            var isLangBtnFocused by remember { mutableStateOf(false) }
                            val langBtnInteraction = remember { MutableInteractionSource() }
                            val isLangBtnHovered by langBtnInteraction.collectIsHoveredAsState()
                            val langBtnActive = isLangBtnFocused || isLangBtnHovered
                            Button(
                                onClick = onToggleLanguage,
                                interactionSource = langBtnInteraction,
                                colors = ButtonDefaults.buttonColors(containerColor = BeinPurplePrimary),
                                border = if (langBtnActive) androidx.compose.foundation.BorderStroke(2.dp, BeinAmberVip) else null,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .onFocusChanged { isLangBtnFocused = it.isFocused }
                                    .hoverable(langBtnInteraction)
                                    .testTag("dialog_language_toggle_btn")
                            ) {
                                Text(
                                    text = if (appLanguage == AppLanguage.ARABIC) "English" else "العربية",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // TV High-Contrast Focus Mode Card
                    Surface(
                        color = BeinSurfaceCard,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BeinBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(BeinPurplePrimary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tv,
                                        contentDescription = null,
                                        tint = BeinPurplePrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Enhanced TV Focus Rings",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "High-visibility golden cursor halos for large TV screens",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Switch(
                                checked = isTvMode,
                                onCheckedChange = { onToggleTvMode() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = BeinPurplePrimary,
                                    uncheckedThumbColor = TextMuted,
                                    uncheckedTrackColor = BeinBorder
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Live Input Event Diagnostic Terminal
                item {
                    Text(
                        text = "LIVE INPUT DIAGNOSTIC MONITOR",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        color = Color.Black.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (lastInputEvent != null) BeinEmeraldLive else BeinBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(BeinEmeraldLive)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "ACTIVE LISTENER: ALL SOURCES ARMED",
                                        color = BeinEmeraldLive,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(
                                    text = "0ms POLLING LATENCY",
                                    color = TextMuted,
                                    fontSize = 9.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (lastInputEvent != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "DETECTED: ",
                                        color = BeinAmberVip,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "${lastInputEvent.deviceType} • ${lastInputEvent.keyName}",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Action: ${lastInputEvent.actionDescription} | Device: ${lastInputEvent.deviceName}",
                                    color = BeinEmeraldLive,
                                    fontSize = 11.sp
                                )
                            } else {
                                Text(
                                    text = "Press any key on TV Remote, Gamepad, or click/scroll Mouse to verify live capture.",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }

                            // Quick test simulation buttons
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onSimulateInput(
                                            "📱 BT Remote",
                                            "Bluetooth LE Remote",
                                            "KEY_CH_UP",
                                            "Next Channel"
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BeinPurplePrimary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .pointerHoverIcon(PointerIcon.Hand)
                                ) {
                                    Text("Test Remote", fontSize = 10.sp, maxLines = 1)
                                }

                                OutlinedButton(
                                    onClick = {
                                        onSimulateInput(
                                            "🎮 Gamepad",
                                            "Wireless Controller",
                                            "BUTTON_A",
                                            "Play / Pause"
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BeinAmberVip),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .pointerHoverIcon(PointerIcon.Hand)
                                ) {
                                    Text("Test Gamepad", fontSize = 10.sp, maxLines = 1)
                                }

                                OutlinedButton(
                                    onClick = {
                                        onSimulateInput(
                                            "🖱️ Mouse",
                                            "Air Mouse Pointer",
                                            "WHEEL_SCROLL",
                                            "Scroll Channel"
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BeinEmeraldLive),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .pointerHoverIcon(PointerIcon.Hand)
                                ) {
                                    Text("Test Mouse", fontSize = 10.sp, maxLines = 1)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                }

                // 4 Subsystem Authorization Cards
                item {
                    Text(
                        text = "4 AUTHORIZED INPUT SUBSYSTEMS",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 1. Android TV & Leanback
                item {
                    SubsystemCard(
                        icon = Icons.Default.Tv,
                        iconColor = BeinPurplePrimary,
                        title = "Android TV & Leanback",
                        subtitle = "Smart TVs • Android TV Boxes • Google TV • Nvidia Shield • Fire TV",
                        status = "AUTHORIZED & ACTIVE",
                        statusColor = BeinEmeraldLive,
                        controls = listOf(
                            "D-Pad 5-Way" to "Navigate channels, categories & menus",
                            "Center / OK / Enter" to "Play / Pause / Confirm selection",
                            "Back Button" to "Exit player / Return to channel guide",
                            "16:9 Leanback Banner" to "Dedicated TV home launcher banner"
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 2. Bluetooth Remote
                item {
                    SubsystemCard(
                        icon = Icons.Default.SettingsRemote,
                        iconColor = BeinAmberVip,
                        title = "Bluetooth Remote (BT Remote)",
                        subtitle = "Bluetooth LE • Voice Remotes • IR / RF Remotes • Air Remotes",
                        status = "AUTHORIZED & LISTENING",
                        statusColor = BeinEmeraldLive,
                        controls = listOf(
                            "Channel Up / Down" to "Instant live channel switching",
                            "Play / Pause / FF / Rewind" to "Dedicated media player hardware keys",
                            "Numeric Keys (0-9)" to "Direct number channel tuning",
                            "Color Keys (Red/Green/Yellow/Blue)" to "Red: Server | Green: Aspect | Yellow: Fav | Blue: Audio"
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 3. Controller / Gamepad
                item {
                    SubsystemCard(
                        icon = Icons.Default.Gamepad,
                        iconColor = Color(0xFF38BDF8),
                        title = "Controller / Gamepad",
                        subtitle = "Xbox • PlayStation • Switch Pro • Generic Bluetooth Gamepads",
                        status = "AUTHORIZED & CALIBRATED",
                        statusColor = BeinEmeraldLive,
                        controls = listOf(
                            "Button A / X (Cross)" to "Confirm selection / Toggle Play-Pause",
                            "Button B / O (Circle)" to "Back / Exit fullscreen video",
                            "Button X / Square" to "Cycle aspect ratio (16:9 / Zoom / Fill)",
                            "Button Y / Triangle" to "Toggle Favorite channel",
                            "L1 / R1 Bumpers" to "Previous / Next Channel",
                            "L2 / R2 Triggers" to "Rewind / Fast Forward 10s",
                            "Analog Stick / D-Pad" to "Fluid navigation with auto-debounce"
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 4. Mouse & Pointer Control
                item {
                    SubsystemCard(
                        icon = Icons.Default.Mouse,
                        iconColor = BeinEmeraldLive,
                        title = "Mouse & Pointer Control",
                        subtitle = "USB / BT Mouse • Air Mouse Gyro • Touchpad • Stylus",
                        status = "AUTHORIZED & TRACKING",
                        statusColor = BeinEmeraldLive,
                        controls = listOf(
                            "Left Click" to "Primary select & channel tune-in",
                            "Right Click" to "Back navigation",
                            "Double Click" to "Toggle Fullscreen video display",
                            "Scroll Wheel" to "Fast channel browsing & volume control",
                            "Gyro Pointer" to "Direct point-and-click air remote navigation"
                        )
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Bottom Action Button
                item {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = BeinPurplePrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .testTag("btn_done_controls")
                    ) {
                        Text(
                            text = "Done & Return to Live TV",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubsystemCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    status: String,
    statusColor: Color,
    controls: List<Pair<String, String>>,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BeinSurfaceCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, BeinBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row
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
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(iconColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = title,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = subtitle,
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }

                // Status Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusColor.copy(alpha = 0.15f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = status,
                        color = statusColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Divider(color = BeinBorder, thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // Control Mapping rows
            controls.forEach { (trigger, effect) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = trigger,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(0.42f)
                    )
                    Text(
                        text = effect,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(0.58f)
                    )
                }
            }
        }
    }
}
