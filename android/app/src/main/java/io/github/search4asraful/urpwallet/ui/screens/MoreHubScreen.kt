package io.github.search4asraful.urpwallet.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.search4asraful.urpwallet.data.model.TagStatus
import io.github.search4asraful.urpwallet.ui.WalletUiState
import io.github.search4asraful.urpwallet.ui.components.UrpAmountText
import io.github.search4asraful.urpwallet.ui.components.UrpBentoCard
import io.github.search4asraful.urpwallet.ui.components.UrpSectionHeader
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.UrpTextStyles

enum class MoreDestination(val title: String) {
    ACCOUNTS("Accounts"),
    REPORTS("Reports & Analytics"),
    SHOPPING("Shopping List"),
    CATEGORIES("Categories"),
    TAGS("Tags"),
    SETTINGS("Settings")
}

private data class MoreTileData(
    val destination: MoreDestination,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val tintBg: Color
)

@Composable
fun MoreHubScreen(
    state: WalletUiState,
    onNavigate: (MoreDestination) -> Unit
) {
    val colors = LocalUrpColors.current
    val uriHandler = LocalUriHandler.current

    val activeAccountsCount = state.accounts.count { !it.isArchived }
    val pendingShoppingCount = state.shoppingItems.count { !it.isChecked }
    val activeTagsCount = state.tags.count { it.status == TagStatus.ACTIVE }

    val moneyTiles = listOf(
        MoreTileData(
            destination = MoreDestination.ACCOUNTS,
            title = "Accounts",
            subtitle = "$activeAccountsCount active",
            icon = Icons.Default.AccountBalanceWallet,
            tint = colors.info,
            tintBg = colors.infoSubtle
        ),
        MoreTileData(
            destination = MoreDestination.REPORTS,
            title = "Reports",
            subtitle = "Analytics & trends",
            icon = Icons.Default.BarChart,
            tint = colors.purple,
            tintBg = colors.purple.copy(alpha = 0.14f)
        )
    )

    val organizeTiles = listOf(
        MoreTileData(
            destination = MoreDestination.SHOPPING,
            title = "Shopping List",
            subtitle = "$pendingShoppingCount to buy",
            icon = Icons.Default.ShoppingCart,
            tint = colors.warning,
            tintBg = colors.warningSubtle
        ),
        MoreTileData(
            destination = MoreDestination.CATEGORIES,
            title = "Categories",
            subtitle = "${state.categories.size} total",
            icon = Icons.Default.Category,
            tint = colors.danger,
            tintBg = colors.dangerSubtle
        ),
        MoreTileData(
            destination = MoreDestination.TAGS,
            title = "Tags",
            subtitle = "$activeTagsCount active",
            icon = Icons.AutoMirrored.Filled.Label,
            tint = colors.primary,
            tintBg = colors.primarySubtle
        ),
        MoreTileData(
            destination = MoreDestination.SETTINGS,
            title = "Settings",
            subtitle = "Themes, PIN & sync",
            icon = Icons.Default.Settings,
            tint = colors.textSecondary,
            tintBg = colors.cardSurfaceSubtle
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            UrpBentoCard(
                cornerRadius = 24.dp,
                subtleGradient = true,
                onClick = { onNavigate(MoreDestination.ACCOUNTS) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Total Net Worth",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted
                        )
                        UrpAmountText(
                            amount = state.netWorth,
                            currency = state.baseCurrency,
                            style = UrpTextStyles.amountLarge,
                            color = colors.textPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.invertedSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.ArrowOutward,
                            contentDescription = "Open Accounts",
                            tint = colors.onInvertedSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item {
            UrpSectionHeader(title = "Money & Insights")
        }

        item {
            MoreBentoGrid(tiles = moneyTiles, onNavigate = onNavigate)
        }

        item {
            UrpSectionHeader(title = "Organize & App")
        }

        item {
            MoreBentoGrid(tiles = organizeTiles, onNavigate = onNavigate)
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "UrpWallet • Local-first Finance Tracker",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
                Text(
                    text = "Created by Asraful • github.com/search4asraful",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable {
                        runCatching { uriHandler.openUri("https://github.com/search4asraful") }
                    }
                )
            }
        }
    }
}

@Composable
private fun MoreBentoGrid(
    tiles: List<MoreTileData>,
    onNavigate: (MoreDestination) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(2).forEach { rowTiles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowTiles.forEach { tile ->
                    MoreBentoTile(
                        tile = tile,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(tile.destination) }
                    )
                }
                if (rowTiles.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MoreBentoTile(
    tile: MoreTileData,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalUrpColors.current
    UrpBentoCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tile.tintBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = null,
                    tint = tile.tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(colors.cardSurfaceSubtle)
                    .border(1.dp, colors.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.ArrowOutward,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = tile.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = tile.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
