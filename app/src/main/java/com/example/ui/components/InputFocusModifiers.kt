package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.view.KeyEvent as AndroidKeyEvent
import com.example.ui.theme.BeinAmberVip
import com.example.ui.theme.BeinPurpleDark
import com.example.ui.theme.BeinPurplePrimary

/**
 * Checks whether a hardware key event represents an OK / Select / Activate press
 * from a TV remote, Bluetooth remote, keyboard, or gamepad controller.
 */
fun isActivateKeyCode(nativeKeyCode: Int): Boolean = when (nativeKeyCode) {
    AndroidKeyEvent.KEYCODE_DPAD_CENTER,
    AndroidKeyEvent.KEYCODE_ENTER,
    AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
    AndroidKeyEvent.KEYCODE_SPACE,
    AndroidKeyEvent.KEYCODE_BUTTON_A,
    AndroidKeyEvent.KEYCODE_BUTTON_SELECT -> true
    else -> false
}

/**
 * Drop-in universal icon button supporting Touch, Mouse hover/click (with hand cursor),
 * TV Remote D-Pad focus + OK, and Gamepad Controller focus + Button A.
 * Always reserves at least 48.dp x 48.dp touch target and shows a glowing focus/hover ring.
 */
@Composable
fun FocusableIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    minSize: Dp = 48.dp,
    focusedBorderColor: Color = BeinAmberVip,
    hoverContainerColor: Color = BeinPurplePrimary.copy(alpha = 0.30f),
    focusedContainerColor: Color = BeinPurpleDark.copy(alpha = 0.90f),
    content: @Composable (isActive: Boolean) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isActive = enabled && (isFocused || isHovered)

    val containerColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.Transparent
            isFocused -> focusedContainerColor
            isHovered -> hoverContainerColor
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 120),
        label = "focus_btn_bg"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.Transparent
            isFocused -> focusedBorderColor
            isHovered -> focusedBorderColor.copy(alpha = 0.7f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 120),
        label = "focus_btn_border"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = minSize, minHeight = minSize)
            .clip(shape)
            .background(containerColor, shape)
            .border(
                width = if (isFocused) 2.dp else if (isHovered) 1.5.dp else 0.dp,
                color = borderColor,
                shape = shape
            )
            .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .onKeyEvent { keyEvent ->
                if (!enabled) return@onKeyEvent false
                if (isActivateKeyCode(keyEvent.key.nativeKeyCode)) {
                    if (keyEvent.type == KeyEventType.KeyUp) {
                        onClick()
                    }
                    true
                } else {
                    false
                }
            }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
    ) {
        content(isActive)
    }
}

/**
 * Adds universal Mouse hover (hand cursor + highlight), TV Remote / Gamepad D-Pad focus ring,
 * and explicit hardware OK/Enter/A activation to any clickable Compose surface or card.
 */
@Composable
fun Modifier.universalClickable(
    shape: Shape,
    enabled: Boolean = true,
    focusedBorderColor: Color = BeinAmberVip,
    baseBorderColor: Color = Color.Transparent,
    baseBorderWidth: Dp = 0.dp,
    focusedBorderWidth: Dp = 2.dp,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    onClick: () -> Unit
): Modifier {
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val borderColor = when {
        !enabled -> baseBorderColor
        isFocused -> focusedBorderColor
        isHovered -> focusedBorderColor.copy(alpha = 0.75f)
        else -> baseBorderColor
    }
    val borderWidth = when {
        isFocused -> focusedBorderWidth
        isHovered -> (focusedBorderWidth - 0.5.dp).coerceAtLeast(1.5.dp)
        else -> baseBorderWidth
    }

    return this
        .clip(shape)
        .then(
            if (borderWidth > 0.dp && borderColor != Color.Transparent) {
                Modifier.border(borderWidth, borderColor, shape)
            } else {
                Modifier
            }
        )
        .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
        .hoverable(interactionSource = interactionSource, enabled = enabled)
        .onKeyEvent { keyEvent ->
            if (!enabled) return@onKeyEvent false
            if (isActivateKeyCode(keyEvent.key.nativeKeyCode)) {
                if (keyEvent.type == KeyEventType.KeyUp) {
                    onClick()
                }
                true
            } else {
                false
            }
        }
        .clickable(
            enabled = enabled,
            role = Role.Button,
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onClick
        )
}
