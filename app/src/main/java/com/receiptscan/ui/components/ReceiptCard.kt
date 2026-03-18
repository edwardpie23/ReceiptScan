package com.receiptscan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.receiptscan.data.local.entities.Receipt
import com.receiptscan.domain.model.AgingColor
import com.receiptscan.domain.model.getAgingColor
import com.receiptscan.ui.theme.AgingGreen
import com.receiptscan.ui.theme.AgingGreenLight
import com.receiptscan.ui.theme.AgingOrange
import com.receiptscan.ui.theme.AgingOrangeLight
import com.receiptscan.ui.theme.AgingRed
import com.receiptscan.ui.theme.AgingRedLight
import com.receiptscan.ui.theme.AgingYellow
import com.receiptscan.ui.theme.AgingYellowLight
import com.receiptscan.util.FormatUtils

@Composable
fun ReceiptCard(
    receipt: Receipt,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val agingColor = receipt.getAgingColor()
    val (borderColor, bgColor) = when (agingColor) {
        AgingColor.GREEN -> Pair(AgingGreen, AgingGreenLight)
        AgingColor.YELLOW -> Pair(AgingYellow, AgingYellowLight)
        AgingColor.ORANGE -> Pair(AgingOrange, AgingOrangeLight)
        AgingColor.RED -> Pair(AgingRed, AgingRedLight)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(
                width = 2.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Aging indicator + icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Receipt,
                    contentDescription = null,
                    tint = borderColor,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = receipt.vendor.ifBlank { "Unknown Vendor" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = FormatUtils.formatCurrency(receipt.totalAmount, receipt.currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryChip(category = receipt.category)
                    Text(
                        text = FormatUtils.formatDate(receipt.date),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (receipt.tags.isNotBlank() || receipt.jobProject.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (receipt.jobProject.isNotBlank()) {
                            ProjectChip(project = receipt.jobProject)
                        }
                        if (receipt.tags.isNotBlank()) {
                            val firstTag = receipt.tags.split(",").first().trim()
                            TagChip(tag = firstTag)
                        }
                    }
                }
            }

            if (receipt.isMatched) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Matched",
                    tint = AgingGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun AgingIndicatorBar(receipt: Receipt) {
    val agingColor = receipt.getAgingColor()
    val color = when (agingColor) {
        AgingColor.GREEN -> AgingGreen
        AgingColor.YELLOW -> AgingYellow
        AgingColor.ORANGE -> AgingOrange
        AgingColor.RED -> AgingRed
    }
    val days = FormatUtils.getDaysAgo(receipt.createdAt)
    val label = when {
        days == 0L -> "Today"
        days == 1L -> "1 day ago"
        else -> "$days days ago"
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}
