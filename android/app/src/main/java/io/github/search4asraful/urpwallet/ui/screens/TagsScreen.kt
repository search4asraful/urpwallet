package io.github.search4asraful.urpwallet.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.search4asraful.urpwallet.data.model.CreateTagInput
import io.github.search4asraful.urpwallet.data.model.Tag
import io.github.search4asraful.urpwallet.data.model.TagStatus
import io.github.search4asraful.urpwallet.data.model.TransactionFilter
import io.github.search4asraful.urpwallet.data.model.UpdateTagInput
import io.github.search4asraful.urpwallet.ui.WalletUiState
import io.github.search4asraful.urpwallet.ui.components.ConfirmDeleteDialog
import io.github.search4asraful.urpwallet.ui.components.StatusPill
import io.github.search4asraful.urpwallet.ui.components.UrpBentoCard
import io.github.search4asraful.urpwallet.ui.components.UrpEmptyState
import io.github.search4asraful.urpwallet.ui.components.UrpFullScreenModal
import io.github.search4asraful.urpwallet.ui.components.UrpModalActionBar
import io.github.search4asraful.urpwallet.ui.components.UrpModalHeader
import io.github.search4asraful.urpwallet.ui.components.UrpSegmentedPill
import io.github.search4asraful.urpwallet.ui.components.UrpSegmentedSelector
import io.github.search4asraful.urpwallet.ui.components.parseHexColor
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.UrpTextStyles

private val TAG_COLORS = listOf(
    "#10B981", "#22C55E", "#3B82F6", "#6366F1",
    "#8B5CF6", "#EC4899", "#EF4444", "#F97316",
    "#F59E0B", "#14B8A6", "#06B6D4", "#64748B"
)

@Composable
fun TagsScreen(
    state: WalletUiState,
    onCreateTag: (CreateTagInput) -> Unit,
    onUpdateTag: (String, UpdateTagInput) -> Unit,
    onDeleteTag: (String) -> Unit,
    onDrillDownToLedger: (TransactionFilter) -> Unit = {}
) {
    val colors = LocalUrpColors.current
    var filterStatus by remember { mutableStateOf<TagStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Pair<Tag, Long>?>(null) }
    var deleting by remember { mutableStateOf<Tag?>(null) }

    val activeTotal = state.tagCounts.count { it.first.status == TagStatus.ACTIVE }
    val totalTaggedTxns = state.tagCounts.sumOf { it.second }
    val displayed = state.tagCounts.filter { (tag, _) ->
        val matchesStatus = filterStatus == null || tag.status == filterStatus
        val matchesSearch = searchQuery.isBlank() || tag.name.contains(searchQuery.trim(), ignoreCase = true)
        matchesStatus && matchesSearch
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            UrpBentoCard(
                cornerRadius = 24.dp,
                subtleGradient = true,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Transaction Tags", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                        Text(
                            "${state.tagCounts.size} Tags",
                            style = UrpTextStyles.amountHero,
                            color = colors.textPrimary
                        )
                        Text(
                            "$activeTotal active • $totalTaggedTxns tagged entries",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.invertedSurface)
                            .clickable { showAdd = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = colors.onInvertedSurface, modifier = Modifier.size(16.dp))
                            Text("New", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.onInvertedSurface)
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(colors.cardSurface)
                        .border(1.dp, colors.cardBorder, CircleShape)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text("Search tags...", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp).clickable { searchQuery = "" }
                        )
                    }
                }

                UrpSegmentedPill(
                    options = listOf<Pair<TagStatus?, String>>(
                        null to "All",
                        TagStatus.ACTIVE to "Active",
                        TagStatus.ARCHIVED to "Archived"
                    ),
                    selected = filterStatus,
                    onSelect = { filterStatus = it }
                )
            }
        }

        if (displayed.isEmpty()) {
            item {
                UrpEmptyState(
                    icon = Icons.AutoMirrored.Filled.Label,
                    title = "No tags found",
                    subtitle = "Create tags to label and group transactions across categories.",
                    ctaLabel = "New Tag",
                    onCtaClick = { showAdd = true }
                )
            }
        } else {
            items(displayed, key = { it.first.id }) { (tag, txCount) ->
                val tagColor = parseHexColor(tag.color, colors.primary)
                UrpBentoCard(
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onDrillDownToLedger(TransactionFilter(tagId = tag.id)) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tagColor.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "#${tag.name}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = tagColor
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "$txCount txns",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                if (tag.status == TagStatus.ARCHIVED) {
                                    StatusPill("Archived", colors.textMuted, colors.cardSurfaceSubtle)
                                }
                            }
                            tag.note?.takeIf { it.isNotBlank() }?.let { note ->
                                Text(
                                    note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.cardSurfaceSubtle)
                                .clickable { editing = tag to txCount },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit tag", tint = colors.textMuted, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAdd || editing != null) {
        val editPair = editing
        TagFormModal(
            existing = editPair?.first,
            txCount = editPair?.second ?: 0L,
            onDismiss = {
                showAdd = false
                editing = null
            },
            onSave = { name, color, note, status ->
                val cur = editPair?.first
                if (cur == null) {
                    onCreateTag(CreateTagInput(name = name, color = color, note = note, status = status))
                } else {
                    onUpdateTag(
                        cur.id,
                        UpdateTagInput(name = name, color = color, note = note, updateNote = true, status = status)
                    )
                }
                showAdd = false
                editing = null
            },
            onDelete = editPair?.first?.let { t ->
                {
                    deleting = t
                    editing = null
                }
            }
        )
    }

    deleting?.let { tag ->
        ConfirmDeleteDialog(
            title = "Delete Tag",
            message = "Delete tag \"${tag.name}\"? It will be removed from any tagged transactions.",
            onConfirm = {
                onDeleteTag(tag.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagFormModal(
    existing: Tag?,
    txCount: Long,
    onDismiss: () -> Unit,
    onSave: (name: String, color: String, note: String?, status: TagStatus) -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = LocalUrpColors.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var color by remember { mutableStateOf(existing?.color ?: TAG_COLORS.first()) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var status by remember { mutableStateOf(existing?.status ?: TagStatus.ACTIVE) }
    val selectedColor = parseHexColor(color, colors.primary)

    UrpFullScreenModal(onDismiss = onDismiss) {
        UrpModalHeader(
            title = if (existing == null) "New Tag" else "Edit Tag",
            subtitle = if (existing == null) "Create a tag for transactions" else "Used in $txCount transactions",
            icon = Icons.AutoMirrored.Filled.Label,
            iconTint = selectedColor,
            iconBg = selectedColor.copy(alpha = 0.16f),
            onDismiss = onDismiss
        )
        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tag Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Status", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            UrpSegmentedSelector(
                options = TagStatus.entries.map { it to it.displayName },
                selected = status,
                onSelect = { status = it },
                activeColor = colors.primary
            )

            Text("Color", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TAG_COLORS.forEach { hex ->
                    val swatch = parseHexColor(hex, colors.primary)
                    val isSelected = color.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .then(
                                if (isSelected) Modifier.border(2.5.dp, colors.textPrimary, CircleShape)
                                else Modifier
                            )
                            .clickable { color = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(8.dp))
        UrpModalActionBar(
            saveLabel = if (existing == null) "Create Tag" else "Update Tag",
            saveEnabled = name.isNotBlank(),
            onSave = {
                if (name.isNotBlank()) {
                    onSave(name.trim(), color, note.trim().takeIf { it.isNotEmpty() }, status)
                }
            },
            onDelete = onDelete
        )
    }
}
