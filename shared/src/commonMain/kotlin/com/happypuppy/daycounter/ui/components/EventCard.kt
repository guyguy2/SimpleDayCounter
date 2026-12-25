package com.happypuppy.daycounter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happypuppy.daycounter.data.database.DEFAULT_CATEGORY_ID
import com.happypuppy.daycounter.data.database.FINANCE_CATEGORY_ID
import com.happypuppy.daycounter.data.database.HEALTH_CATEGORY_ID
import com.happypuppy.daycounter.data.database.WORK_CATEGORY_ID
import com.happypuppy.daycounter.data.preferences.formatDate
import com.happypuppy.daycounter.platform.isInitialPress
import com.happypuppy.daycounter.resources.Res
import com.happypuppy.daycounter.resources.common_delete
import com.happypuppy.daycounter.resources.event_card_days_left
import com.happypuppy.daycounter.resources.event_card_days_past
import com.happypuppy.daycounter.resources.event_card_edit
import com.happypuppy.daycounter.resources.event_card_repeats_yearly
import com.happypuppy.daycounter.resources.event_card_today
import com.happypuppy.daycounter.resources.event_card_years
import com.happypuppy.daycounter.ui.layout.LARGE_FONT_LAYOUT_SCALE
import com.happypuppy.daycounter.ui.screens.EventUi
import com.happypuppy.daycounter.ui.theme.CategoryColors
import com.happypuppy.daycounter.ui.theme.LocalDateFormat
import com.happypuppy.daycounter.ui.theme.LocalEventCardColors
import com.happypuppy.daycounter.ui.theme.LocalIsDarkTheme
import com.happypuppy.daycounter.ui.theme.tabular
import com.happypuppy.daycounter.util.DayLabel
import com.happypuppy.daycounter.util.isColorBright
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

const val EVENT_CARD_REPEAT_ICON_TAG = "event_card_repeat_icon"
const val EVENT_CARD_STACKED_TAG = "event_card_stacked"

@Composable
fun EventCard(
    event: EventUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null
) {
    val daysLeft = event.daysLeft

    val isDarkTheme = LocalIsDarkTheme.current
    val dateFormat = LocalDateFormat.current

    val stateColors = LocalEventCardColors.current.forDaysLeft(daysLeft)
    val backgroundColor = stateColors.container
    val primaryTextColor = stateColors.content
    val secondaryTextColor = stateColors.contentVariant

    val categoryColor = CategoryColors.getCategoryColor(
        categoryId = event.categoryId,
        categoryName = event.categoryName,
        isDarkTheme = isDarkTheme
    )

    val categoryIcon = when (event.categoryId) {
        DEFAULT_CATEGORY_ID -> Icons.Default.Person
        WORK_CATEGORY_ID -> Icons.Default.Work
        HEALTH_CATEGORY_ID -> Icons.Default.HealthAndSafety
        FINANCE_CATEGORY_ID -> Icons.Default.Payments
        else -> Icons.Default.Event
    }

    val deleteLabel = stringResource(Res.string.common_delete)
    val editLabel = stringResource(Res.string.event_card_edit)
    val accessibilityActions = buildList {
        if (onDelete != null) add(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val formattedDate = remember(event.targetDate, dateFormat) {
        formatDate(event.targetDate, dateFormat)
    }
    val yearsText = if (event.years > 0) {
        pluralStringResource(Res.plurals.event_card_years, event.years, event.years)
    } else {
        null
    }
    val categoryDisplay = if (event.categoryName.isNotBlank()) {
        categoryDisplayName(event.categoryId, event.categoryName)
    } else {
        ""
    }
    val dayCountText = kotlin.math.abs(daysLeft).toString()
    val dayLabelText = when (val label = event.dayLabel) {
        DayLabel.Today -> stringResource(Res.string.event_card_today)
        is DayLabel.Left -> pluralStringResource(Res.plurals.event_card_days_left, label.days)
        is DayLabel.Past -> pluralStringResource(Res.plurals.event_card_days_past, label.days)
    }
    val repeatsYearlyLabel = stringResource(Res.string.event_card_repeats_yearly)
    val cardContentDescription = if (event.repeatsYearly) {
        listOfNotNull(
            event.name,
            formattedDate,
            yearsText,
            repeatsYearlyLabel,
            categoryDisplay.takeIf { it.isNotBlank() },
            dayCountText,
            dayLabelText
        ).joinToString(", ")
    } else {
        null
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .onKeyEvent { keyEvent ->
                if (onDelete != null &&
                    keyEvent.type == KeyEventType.KeyDown &&
                    keyEvent.isInitialPress() &&
                    (keyEvent.key == Key.Delete ||
                        keyEvent.key == Key.Backspace ||
                        keyEvent.key == Key.NumPadDelete)
                ) {
                    onDelete()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClickLabel = editLabel,
                onClick = onClick
            )
            .semantics {
                customActions = accessibilityActions
                if (cardContentDescription != null) {
                    contentDescription = cardContentDescription
                }
            },
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor,
            contentColor = primaryTextColor
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        ),
        border = if (isFocused) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
    ) {
        val useStackedLayout = LocalDensity.current.fontScale >= LARGE_FONT_LAYOUT_SCALE
        if (useStackedLayout) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .testTag(EVENT_CARD_STACKED_TAG),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    EventCategoryVisual(
                        emoji = event.emoji,
                        categoryIcon = categoryIcon,
                        categoryColor = categoryColor,
                        capEmojiSize = true
                    )

                    EventDayBadgeColumn(
                        dayCountText = dayCountText,
                        dayLabelText = dayLabelText,
                        categoryColor = categoryColor,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }

                EventDetailsColumn(
                    eventName = event.name,
                    formattedDate = formattedDate,
                    repeatsYearly = event.repeatsYearly,
                    yearsText = yearsText,
                    categoryDisplay = categoryDisplay,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    compactSpacing = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                EventCategoryVisual(
                    emoji = event.emoji,
                    categoryIcon = categoryIcon,
                    categoryColor = categoryColor,
                    capEmojiSize = false
                )

                EventDetailsColumn(
                    eventName = event.name,
                    formattedDate = formattedDate,
                    repeatsYearly = event.repeatsYearly,
                    yearsText = yearsText,
                    categoryDisplay = categoryDisplay,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    compactSpacing = false,
                    modifier = Modifier.weight(1f)
                )

                EventDayBadgeColumn(
                    dayCountText = dayCountText,
                    dayLabelText = dayLabelText,
                    categoryColor = categoryColor
                )
            }
        }
    }
}

@Composable
private fun EventCategoryVisual(
    emoji: String,
    categoryIcon: ImageVector,
    categoryColor: Color,
    capEmojiSize: Boolean
) {
    if (emoji.isNotBlank()) {
        val emojiFontSize = if (capEmojiSize) {
            with(LocalDensity.current) { 40.dp.toSp() }
        } else {
            40.sp
        }
        Text(
            text = emoji,
            fontSize = emojiFontSize,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(end = 4.dp)
        )
    } else {
        Icon(
            imageVector = categoryIcon,
            contentDescription = null,
            tint = categoryColor,
            modifier = Modifier.size(40.dp)
        )
    }
}

@Composable
private fun EventDetailsColumn(
    eventName: String,
    formattedDate: String,
    repeatsYearly: Boolean,
    yearsText: String?,
    categoryDisplay: String,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    compactSpacing: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compactSpacing) 6.dp else 8.dp)
    ) {
        Text(
            text = eventName,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = primaryTextColor
        )

        if (!compactSpacing) {
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = formattedDate,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryTextColor
            )
            if (repeatsYearly) {
                Icon(
                    imageVector = Icons.Default.Repeat,
                    contentDescription = null,
                    tint = secondaryTextColor,
                    modifier = Modifier
                        .size(16.dp)
                        .testTag(EVENT_CARD_REPEAT_ICON_TAG)
                )
            }
        }

        if (yearsText != null) {
            Text(
                text = yearsText,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryTextColor
            )
        }

        if (categoryDisplay.isNotBlank()) {
            Text(
                text = categoryDisplay,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryTextColor
            )
        }
    }
}

@Composable
private fun EventDayBadgeColumn(
    dayCountText: String,
    dayLabelText: String,
    categoryColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 80.dp, minHeight = 80.dp)
                .clip(CircleShape)
                .background(categoryColor)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val textColor = if (isColorBright(categoryColor)) Color.Black else Color.White

            Text(
                text = dayCountText,
                color = textColor,
                style = MaterialTheme.typography.headlineMedium.tabular(),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = dayLabelText,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center
        )
    }
}
