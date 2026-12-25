package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.FocusableIconButton
import com.example.ui.components.isActivateKeyCode
import com.example.ui.components.universalClickable
import com.example.ui.theme.BeinAmberVip
import com.example.ui.theme.BeinBackground
import com.example.ui.theme.BeinBorder
import com.example.ui.theme.BeinCrimson
import com.example.ui.theme.BeinEmeraldLive
import com.example.ui.theme.BeinPurpleDark
import com.example.ui.theme.BeinPurplePrimary
import com.example.ui.theme.BeinSurfaceCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LoginScreen(
    initialUsername: String = "",
    initialPassword: String = "",
    isArabic: Boolean = false,
    onToggleLanguage: (() -> Unit)? = null,
    onSignIn: (username: String, password: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onBackToOptions: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onBackToOptions != null) {
        BackHandler { onBackToOptions() }
    }
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    var password by remember(initialPassword) { mutableStateOf(initialPassword) }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val eyeButtonRequester = remember { FocusRequester() }
    val signInButtonRequester = remember { FocusRequester() }

    val handleSignIn = {
        if (username.isBlank() || password.isBlank()) {
            errorMessage = if (isArabic) {
                "يرجى إدخال اسم المستخدم وكلمة المرور"
            } else {
                "Please enter both username and password."
            }
        } else {
            isLoading = true
            errorMessage = null
            onSignIn(username.trim(), password.trim()) { success, message ->
                isLoading = false
                if (!success) {
                    errorMessage = message
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        BeinPurpleDark.copy(alpha = 0.95f),
                        BeinBackground,
                        Color(0xFF06040D)
                    )
                )
            )
            .safeDrawingPadding()
            .testTag("login_screen")
    ) {
        // Optional top-corner language toggle (works with remote, controller & mouse)
        if (onToggleLanguage != null) {
            val langShape = RoundedCornerShape(12.dp)
            Surface(
                color = BeinSurfaceCard.copy(alpha = 0.9f),
                shape = langShape,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .universalClickable(
                        shape = langShape,
                        baseBorderColor = BeinBorder,
                        baseBorderWidth = 1.dp,
                        onClick = onToggleLanguage
                    )
                    .testTag("login_lang_toggle")
            ) {
                Text(
                    text = if (isArabic) "EN" else "عربي",
                    color = BeinAmberVip,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // App Branding Header
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(BeinPurplePrimary, BeinPurpleDark)
                            )
                        )
                        .border(2.dp, BeinAmberVip, RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "ChannelSINO Logo",
                        modifier = Modifier
                            .size(66.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "ChannelSINO",
                    color = TextPrimary,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    color = BeinPurpleDark.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, BeinAmberVip.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = if (isArabic) "تسجيل الدخول عبر بيانات الإكستريم" else "XTREAM LIVE STREAMING ACCESS",
                        color = BeinAmberVip,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (isArabic) 0.sp else 1.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Login Input Card
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = BeinSurfaceCard.copy(alpha = 0.96f)),
                    border = BorderStroke(1.dp, BeinBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp)
                    ) {
                        // Username Field + Standalone Remote/Controller/Mouse Clear Button
                        Text(
                            text = if (isArabic) "اسم المستخدم" else "Username",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = username,
                                onValueChange = {
                                    username = it
                                    errorMessage = null
                                },
                                placeholder = {
                                    Text(
                                        if (isArabic) "أدخل اسم المستخدم" else "Enter username",
                                        color = TextMuted,
                                        fontSize = 14.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = BeinPurplePrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = BeinPurpleDark.copy(alpha = 0.55f),
                                    unfocusedContainerColor = BeinPurpleDark.copy(alpha = 0.30f),
                                    focusedBorderColor = BeinAmberVip,
                                    unfocusedBorderColor = BeinBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("username_input")
                            )

                            if (username.isNotEmpty()) {
                                FocusableIconButton(
                                    onClick = {
                                        username = ""
                                        errorMessage = null
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .background(BeinPurpleDark.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                        .border(1.dp, BeinBorder, RoundedCornerShape(12.dp))
                                        .testTag("btn_clear_username")
                                ) { isActive ->
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = if (isArabic) "مسح اسم المستخدم" else "Clear username",
                                        tint = if (isActive) BeinAmberVip else TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Password Field + Dedicated Remote/Controller/Mouse Eye Toggle Button
                        Text(
                            text = if (isArabic) "كلمة المرور" else "Password",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    errorMessage = null
                                },
                                placeholder = {
                                    Text(
                                        if (isArabic) "أدخل كلمة المرور" else "Enter password",
                                        color = TextMuted,
                                        fontSize = 14.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = BeinPurplePrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                visualTransformation = if (isPasswordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                        handleSignIn()
                                    }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = BeinPurpleDark.copy(alpha = 0.55f),
                                    unfocusedContainerColor = BeinPurpleDark.copy(alpha = 0.30f),
                                    focusedBorderColor = BeinAmberVip,
                                    unfocusedBorderColor = BeinBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("password_input")
                            )

                            // Separate focusable eye button so TV Remote D-Pad, Gamepad & Mouse always reach and toggle it
                            FocusableIconButton(
                                onClick = { isPasswordVisible = !isPasswordVisible },
                                shape = RoundedCornerShape(14.dp),
                                focusedBorderColor = BeinAmberVip,
                                hoverContainerColor = BeinPurplePrimary.copy(alpha = 0.35f),
                                focusedContainerColor = BeinPurplePrimary.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .focusRequester(eyeButtonRequester)
                                    .background(
                                        if (isPasswordVisible) BeinAmberVip.copy(alpha = 0.16f)
                                        else BeinPurpleDark.copy(alpha = 0.6f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (isPasswordVisible) BeinAmberVip.copy(alpha = 0.7f) else BeinBorder,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .testTag("btn_toggle_password_visibility")
                            ) { isActive ->
                                Icon(
                                    imageVector = if (isPasswordVisible) {
                                        Icons.Default.Visibility
                                    } else {
                                        Icons.Default.VisibilityOff
                                    },
                                    contentDescription = if (isPasswordVisible) {
                                        if (isArabic) "إخفاء كلمة المرور" else "Hide password"
                                    } else {
                                        if (isArabic) "إظهار كلمة المرور" else "Show password"
                                    },
                                    tint = if (isPasswordVisible || isActive) BeinAmberVip else TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Error Message
                        AnimatedVisibility(
                            visible = errorMessage != null,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Surface(
                                color = BeinCrimson.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BeinCrimson.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp)
                            ) {
                                Text(
                                    text = errorMessage ?: "",
                                    color = BeinCrimson,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // Permanent Remember Credentials Badge
                        Surface(
                            color = BeinEmeraldLive.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BeinEmeraldLive.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = BeinEmeraldLive,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isArabic) "حفظ تلقائي دائم" else "Saved permanently on this device",
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isArabic) {
                                            "سجّل الدخول ببيانات الإكستريم الأول أو الثاني وسيبقى التطبيق يتذكرها للأبد"
                                        } else {
                                            "Sign in with either Xtream 1 or Xtream 2 — remembered forever"
                                        },
                                        color = BeinEmeraldLive,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Sign In Button with glowing focus & hover ring for TV Remote / Gamepad / Mouse
                        val signInInteraction = remember { MutableInteractionSource() }
                        val isSignInFocused by signInInteraction.collectIsFocusedAsState()
                        val isSignInHovered by signInInteraction.collectIsHoveredAsState()
                        val signInHighlighted = isSignInFocused || isSignInHovered

                        Button(
                            onClick = handleSignIn,
                            enabled = !isLoading,
                            interactionSource = signInInteraction,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (signInHighlighted) Color(0xFF8B3DFF) else BeinPurplePrimary,
                                contentColor = Color.White
                            ),
                            border = if (signInHighlighted) {
                                BorderStroke(2.dp, BeinAmberVip)
                            } else {
                                BorderStroke(1.dp, BeinPurplePrimary.copy(alpha = 0.5f))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .focusRequester(signInButtonRequester)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .hoverable(signInInteraction)
                                .onKeyEvent { keyEvent ->
                                    if (!isLoading && isActivateKeyCode(keyEvent.key.nativeKeyCode)) {
                                        if (keyEvent.type == KeyEventType.KeyUp) {
                                            handleSignIn()
                                        }
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .testTag("sign_in_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isArabic) "جاري التحقق..." else "Authenticating...",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Login,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isArabic) "تسجيل الدخول" else "Sign In",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (onBackToOptions != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            TextButton(
                                onClick = onBackToOptions,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .testTag("btn_back_to_sign_in_options")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = BeinAmberVip,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isArabic) "رجوع" else "Back",
                                    color = BeinAmberVip,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
