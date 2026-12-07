package com.happypuppy.daycounter.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.happypuppy.daycounter.data.database.Category
import com.happypuppy.daycounter.resources.Res
import com.happypuppy.daycounter.resources.filter_chip_category
import com.happypuppy.daycounter.resources.filter_clear
import com.happypuppy.daycounter.resources.filter_future
import com.happypuppy.daycounter.resources.filter_past
import com.happypuppy.daycounter.resources.filter_today
import com.happypuppy.daycounter.ui.screens.FilterOption
import com.happypuppy.daycounter.ui.screens.FilterState
import org.jetbrains.compose.resources.stringResource

@Composable
fun FilterChip(
    filterState: FilterState,
    categories: List<Category>,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filterText = when (filterState.option) {
        FilterOption.ALL -> return // No chip for ALL filter
        FilterOption.FUTURE -> stringResource(Res.string.filter_future)
        FilterOption.TODAY -> stringResource(Res.string.filter_today)
        FilterOption.PAST -> stringResource(Res.string.filter_past)
        FilterOption.CATEGORY -> {
            val matched = categories.find { it.id == filterState.category }
            val display = if (matched != null) {
                categoryDisplayName(matched)
            } else {
                filterState.category.orEmpty()
            }
            stringResource(Res.string.filter_chip_category, display)
        }
    }

    Surface(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.FilterAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = filterText,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClear) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = stringResource(Res.string.filter_clear),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
