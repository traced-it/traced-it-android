package app.traced_it.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SingleChoiceSegmentedButtonRowScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.traced_it.ui.theme.AppTheme
import app.traced_it.ui.theme.Darkest
import app.traced_it.ui.theme.Red
import app.traced_it.ui.theme.Spacing
import app.traced_it.ui.theme.Yellow

@Composable
fun SingleChoiceSegmentedButtonRowScope.StyledSegmentedButton(
    index: Int,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    hasBackground: Boolean = true,
    hasBorder: Boolean = true,
    content: @Composable () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }

    SegmentedButton(
        selected,
        onClick = {
            focusRequester.requestFocus()
            onClick()
        },
        shape = SegmentedButtonDefaults.itemShape(
            index = if (hasBorder) index else 0,
            count = if (hasBorder) count else 1,
            baseShape = MaterialTheme.shapes.extraSmall,
        ),
        modifier = modifier
            .focusRequester(focusRequester)
            .focusable()
            .size(Spacing.inputHeight),
        enabled = enabled,
        colors = SegmentedButtonDefaults.colors(
            activeContainerColor = if (hasBackground) MaterialTheme.colorScheme.tertiaryContainer else Color.Transparent,
            activeContentColor = if (hasBackground) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            activeBorderColor = if (hasBorder) MaterialTheme.colorScheme.tertiaryContainer else Color.Transparent,
            inactiveContainerColor = if (hasBackground) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
            inactiveContentColor = if (hasBackground) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            inactiveBorderColor = if (hasBorder) MaterialTheme.colorScheme.outline else Color.Transparent,
            disabledActiveContainerColor = if (hasBackground) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
            disabledActiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledActiveBorderColor = if (hasBorder) MaterialTheme.colorScheme.onSurfaceVariant else Color.Transparent,
            disabledInactiveContainerColor = if (hasBackground) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
            disabledInactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledInactiveBorderColor = if (hasBorder) MaterialTheme.colorScheme.onSurfaceVariant else Color.Transparent,
        ),
        contentPadding = PaddingValues.Zero,
        icon = {},
        label = content,
    )
}

// Previews

@Preview(showBackground = true)
@Composable
private fun DefaultPreview() {
    AppTheme {
        SingleChoiceSegmentedButtonRow {
            StyledSegmentedButton(
                index = 0,
                count = 2,
                selected = false,
                onClick = {},
            ) {
                Text("S")
            }
            StyledSegmentedButton(
                index = 1,
                count = 2,
                selected = true,
                onClick = {},
            ) {
                Text("XL")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DisabledPreview() {
    AppTheme {
        SingleChoiceSegmentedButtonRow {
            StyledSegmentedButton(
                index = 0,
                count = 2,
                selected = false,
                onClick = {},
                enabled = false,
            ) {
                Text("S")
            }
            StyledSegmentedButton(
                index = 1,
                count = 2,
                selected = true,
                onClick = {},
                enabled = false,
            ) {
                Text("XL")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NoBackgroundPreview() {
    AppTheme {
        SingleChoiceSegmentedButtonRow {
            StyledSegmentedButton(
                index = 0,
                count = 2,
                selected = false,
                onClick = {},
                hasBackground = false,
                hasBorder = false,
            ) {
                Text("☆", Modifier.offset(y = (-3).dp), fontSize = 36.sp)
            }
            StyledSegmentedButton(
                index = 1,
                count = 2,
                selected = true,
                onClick = {},
                hasBackground = false,
                hasBorder = false,
            ) {
                Text("★", Modifier.offset(y = (-3).dp), fontSize = 36.sp)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NoBorderPreview() {
    AppTheme {
        SingleChoiceSegmentedButtonRow {
            StyledSegmentedButton(
                index = 0,
                count = 2,
                selected = false,
                onClick = {},
                hasBorder = false,
            ) {
                Box(
                    Modifier
                        .size(Spacing.inputHeight * 0.7f)
                        .background(Red, MaterialTheme.shapes.extraSmall),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Text(
                        "red",
                        color = Darkest,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            StyledSegmentedButton(
                index = 1,
                count = 2,
                selected = true,
                onClick = {},
                hasBorder = false,
            ) {
                Box(
                    Modifier
                        .size(Spacing.inputHeight * 0.7f)
                        .background(Yellow, MaterialTheme.shapes.extraSmall),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Text(
                        "yellow",
                        color = Darkest,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}
