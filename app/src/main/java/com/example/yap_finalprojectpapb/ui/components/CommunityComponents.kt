package com.example.yap_finalprojectpapb.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yap_finalprojectpapb.ui.theme.BlueLightActive
import com.example.yap_finalprojectpapb.ui.theme.BlueNormal
import com.example.yap_finalprojectpapb.ui.theme.Neutral500
import com.example.yap_finalprojectpapb.ui.theme.Neutral900
import com.example.yap_finalprojectpapb.ui.theme.NeutralWhite
import com.example.yap_finalprojectpapb.ui.theme.PlusJakartaSansFamily
import com.example.yap_finalprojectpapb.ui.theme.RedNormal

@Composable
fun AnimatedLikeButton(
    isLiked: Boolean,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    suffix: String = "",
    iconSize: Dp = 17.dp,
    fontSize: TextUnit = 12.5.sp
) {
    val haptics = LocalHapticFeedback.current
    val tintColor by animateColorAsState(
        targetValue = if (isLiked) RedNormal else Neutral500,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "likeColor"
    )
    val scale = remember { Animatable(1f) }
    var previousLiked by remember { mutableStateOf(isLiked) }

    LaunchedEffect(isLiked) {
        if (isLiked && !previousLiked) {
            scale.snapTo(0.84f)
            scale.animateTo(1.32f, tween(durationMillis = 105, easing = FastOutSlowInEasing))
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
        previousLiked = isLiked
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 3.dp, horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (isLiked) "Batal suka" else "Suka",
            tint = tintColor,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
        )
        Spacer(Modifier.width(5.dp))
        AnimatedContent(
            targetState = count,
            transitionSpec = {
                val up = targetState > initialState
                (slideInVertically(tween(190)) { height -> if (up) height / 2 else -height / 2 } +
                    fadeIn(tween(190)))
                    .togetherWith(
                        slideOutVertically(tween(150)) { height -> if (up) -height / 2 else height / 2 } +
                            fadeOut(tween(150))
                    )
            },
            label = "likeCounter"
        ) { targetCount ->
            Text(
                text = "$targetCount$suffix",
                fontFamily = PlusJakartaSansFamily,
                fontSize = fontSize,
                fontWeight = if (isLiked) FontWeight.Bold else FontWeight.SemiBold,
                color = tintColor
            )
        }
    }
}

@Composable
fun CommunityMultilineInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    containerColor: Color = NeutralWhite,
    textColor: Color = Neutral900,
    fontSize: TextUnit = 14.sp,
    lineHeight: TextUnit = 20.sp,
    minHeight: Dp = 48.dp,
    maxLines: Int = 6,
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 12.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) BlueNormal else BlueLightActive,
        animationSpec = tween(durationMillis = 180),
        label = "communityInputBorder"
    )

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        interactionSource = interactionSource,
        textStyle = TextStyle(
            fontFamily = PlusJakartaSansFamily,
            fontSize = fontSize,
            lineHeight = lineHeight,
            color = textColor
        ),
        cursorBrush = SolidColor(BlueNormal),
        keyboardOptions = keyboardOptions,
        singleLine = maxLines == 1,
        maxLines = maxLines,
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .background(color = containerColor, shape = RoundedCornerShape(16.dp))
                    .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(16.dp))
                    .padding(horizontal = horizontalPadding, vertical = verticalPadding),
                contentAlignment = if (maxLines == 1) Alignment.CenterStart else Alignment.TopStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = fontSize,
                        lineHeight = lineHeight,
                        color = Neutral500
                    )
                }
                innerTextField()
            }
        }
    )
}
