package com.itl.kglab.noteEncryptorManager.ui.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itl.kglab.noteEncryptorManager.R
import com.itl.kglab.noteEncryptorManager.ui.theme.MonospaceContentStyle

/**
 * 通用內容顯示卡片，支援一般文字或等寬密文樣式、長按複製與明確一鍵複製按鈕。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContentTextCard(
    modifier: Modifier = Modifier,
    contentText: String = "",
    label: String = "",
    placeholderText: String = "",
    supportingText: String = "",
    isScrollable: Boolean = false,
    isMonospace: Boolean = false,
    onCopyClicked: (() -> Unit)? = null,
    onContentLongClicked: (() -> Unit)? = null
) {
    val cardShape = RoundedCornerShape(12.dp)
    val containerColor = if (isMonospace) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        Color.Transparent
    }
    val hasContent = contentText.isNotBlank()

    Column(
        modifier = modifier
    ) {
        if (label.isNotEmpty() || onCopyClicked != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (label.isNotEmpty()) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Box(modifier = Modifier.weight(1f))
                }

                if (onCopyClicked != null) {
                    IconButton(
                        onClick = onCopyClicked,
                        enabled = hasContent,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.icon_copy_24),
                            contentDescription = stringResource(id = R.string.common_copy_content_description),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        var boxModifier: Modifier = Modifier.fillMaxWidth()
        if (isScrollable) {
            boxModifier = boxModifier.weight(1f)
        }
        boxModifier = boxModifier
            .clip(cardShape)
            .background(containerColor)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = cardShape
            )
        if (onContentLongClicked != null) {
            boxModifier = boxModifier.combinedClickable(
                onClick = {},
                onLongClick = onContentLongClicked
            )
        }
        if (isScrollable) {
            boxModifier = boxModifier.verticalScroll(rememberScrollState())
        }

        Box(
            modifier = boxModifier.padding(16.dp)
        ) {
            val displayText = if (hasContent) contentText else placeholderText
            val textColor = if (hasContent) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            }
            val textStyle = if (isMonospace && hasContent) {
                MonospaceContentStyle
            } else {
                LocalTextStyle.current
            }

            Text(
                modifier = Modifier.fillMaxWidth(),
                text = displayText,
                style = textStyle,
                color = textColor
            )
        }

        if (supportingText.isNotEmpty()) {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                textAlign = TextAlign.End,
                text = supportingText,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewContentTextCard() {
    ContentTextCard(
        modifier = Modifier,
        contentText = "Content Text",
        supportingText = "Test supporting",
        onContentLongClicked = {}
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewContentTextCardMonospaceCopy() {
    ContentTextCard(
        modifier = Modifier.padding(16.dp),
        label = "取樣結果",
        contentText = "A9fK2mP0xZ",
        supportingText = "長按或點擊右上角複製",
        isMonospace = true,
        onCopyClicked = {},
        onContentLongClicked = {}
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewContentTextCardWithEmptyTitle() {
    ContentTextCard(
        modifier = Modifier,
        contentText = "Content Text",
        supportingText = "",
        onContentLongClicked = {}
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewContentTextCardWithLongContent() {
    ContentTextCard(
        modifier = Modifier,
        contentText = "Content Text, It will be a loooooooooooooooooooooon Meeeeeeeeeeeeeeesssssssssaaaaaaaggggggggeeeeee.",
        supportingText = "Test supporting is a looooooooooooooooong laaaaaaaaaaaaaaaabbbbbbbbbbeeeeeeeeelllllll",
        onContentLongClicked = {}
    )
}
