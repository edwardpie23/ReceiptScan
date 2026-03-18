package com.receiptscan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Label
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.receiptscan.ui.theme.CategoryEntertainment
import com.receiptscan.ui.theme.CategoryFoodDining
import com.receiptscan.ui.theme.CategoryMaterials
import com.receiptscan.ui.theme.CategoryMedical
import com.receiptscan.ui.theme.CategoryMeeting
import com.receiptscan.ui.theme.CategoryOffice
import com.receiptscan.ui.theme.CategoryOther
import com.receiptscan.ui.theme.CategoryTech
import com.receiptscan.ui.theme.CategoryTravel
import com.receiptscan.ui.theme.CategoryUtilities

fun getCategoryColor(category: String): Color {
    return when {
        category.contains("Food", ignoreCase = true) ||
                category.contains("Dining", ignoreCase = true) -> CategoryFoodDining
        category.contains("Office", ignoreCase = true) -> CategoryOffice
        category.contains("Meeting", ignoreCase = true) ||
                category.contains("Client", ignoreCase = true) -> CategoryMeeting
        category.contains("Travel", ignoreCase = true) ||
                category.contains("Fuel", ignoreCase = true) -> CategoryTravel
        category.contains("Job", ignoreCase = true) ||
                category.contains("Material", ignoreCase = true) -> CategoryMaterials
        category.contains("Utilit", ignoreCase = true) -> CategoryUtilities
        category.contains("Software", ignoreCase = true) ||
                category.contains("Tech", ignoreCase = true) -> CategoryTech
        category.contains("Medical", ignoreCase = true) -> CategoryMedical
        category.contains("Entertainment", ignoreCase = true) -> CategoryEntertainment
        else -> CategoryOther
    }
}

@Composable
fun CategoryChip(
    category: String,
    modifier: Modifier = Modifier
) {
    val color = getCategoryColor(category)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = category,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
fun TagChip(
    tag: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Label,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(10.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = tag,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun ProjectChip(
    project: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(10.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = project,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                maxLines = 1
            )
        }
    }
}
