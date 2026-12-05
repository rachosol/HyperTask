package com.example.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActionGroup
import com.example.model.ActionType
import com.example.model.TriggerGroup
import com.example.model.TriggerType

internal sealed interface DragPayload {
  val label: String
  val icon: ImageVector
  val accent: Color

  data class PaletteTrigger(
    val type: TriggerType,
    override val label: String,
    override val icon: ImageVector,
    override val accent: Color,
  ) : DragPayload

  data class PaletteAction(
    val type: ActionType,
    override val label: String,
    override val icon: ImageVector,
    override val accent: Color,
  ) : DragPayload
}

internal enum class PaletteCategory(@StringRes val labelRes: Int) {
  CONDITIONS(R.string.palette_conditions),
  ACTIONS(R.string.palette_actions),
}

@Composable
internal fun BlockPalettePanel(
  selectedCategory: PaletteCategory,
  onSelectCategory: (PaletteCategory) -> Unit,
  isExpandableSheet: Boolean,
  isExpanded: Boolean,
  onToggleExpanded: (Boolean) -> Unit,
  onQuickAddTrigger: (TriggerType) -> Unit,
  onQuickAddAction: (ActionType) -> Unit,
  onDragStart: (DragPayload, Offset) -> Unit,
  onDragDelta: (Offset) -> Unit,
  onDragEnd: () -> Unit,
  onDragCancel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val configuration = LocalConfiguration.current
  var searchQuery by remember { mutableStateOf("") }
  var selectedTriggerGroup by remember { mutableStateOf(TriggerGroup.ALL) }
  var selectedActionGroup by remember { mutableStateOf(ActionGroup.ALL) }

  val filteredTriggers =
    remember(searchQuery, selectedTriggerGroup, configuration) {
      val q = searchQuery.trim()
      TriggerType.entries.filter { type ->
        val groupOk = selectedTriggerGroup == TriggerGroup.ALL || type.group == selectedTriggerGroup
        if (!groupOk) return@filter false
        if (q.isEmpty()) return@filter true
        context.getString(type.titleRes).contains(q, ignoreCase = true) ||
          context.getString(type.categoryRes).contains(q, ignoreCase = true) ||
          context.getString(type.descriptionRes).contains(q, ignoreCase = true)
      }
    }

  val filteredActions =
    remember(searchQuery, selectedActionGroup, configuration) {
      val q = searchQuery.trim()
      ActionType.entries.filter { type ->
        val groupOk = selectedActionGroup == ActionGroup.ALL || type.group == selectedActionGroup
        if (!groupOk) return@filter false
        if (q.isEmpty()) return@filter true
        context.getString(type.titleRes).contains(q, ignoreCase = true) ||
          context.getString(type.categoryRes).contains(q, ignoreCase = true) ||
          context.getString(type.descriptionRes).contains(q, ignoreCase = true)
      }
    }

  Column(
    modifier = modifier.padding(horizontal = 14.dp).padding(top = 8.dp, bottom = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Drag handle & header bar (swipe up/down or tap to expand/collapse on mobile)
    Column(
      modifier =
        Modifier.fillMaxWidth().then(
          if (isExpandableSheet) {
            Modifier.pointerInput(isExpanded) {
              var totalDrag = 0f
              detectVerticalDragGestures(
                onDragStart = { totalDrag = 0f },
                onVerticalDrag = { _, dragAmount -> totalDrag += dragAmount },
                onDragEnd = {
                  if (totalDrag < -36f && !isExpanded) onToggleExpanded(true)
                  else if (totalDrag > 36f && isExpanded) onToggleExpanded(false)
                },
              )
            }
          } else Modifier
        ),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (isExpandableSheet) {
        Box(
          modifier =
            Modifier.padding(bottom = 6.dp)
              .width(40.dp)
              .height(4.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.outlineVariant)
              .clickable { onToggleExpanded(!isExpanded) }
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.palette_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = stringResource(R.string.palette_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (isExpandableSheet) {
          TextButton(
            onClick = { onToggleExpanded(!isExpanded) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            modifier = Modifier.testTag("toggle_palette_expand_button"),
          ) {
            Text(
              text =
                stringResource(
                  if (isExpanded) R.string.btn_collapse_palette else R.string.btn_expand_palette
                ),
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              softWrap = false,
            )
            Spacer(Modifier.width(2.dp))
            Icon(
              imageVector =
                if (isExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    // Conditions (IF) / Actions (THEN) Switcher
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
      PaletteCategory.entries.forEachIndexed { idx, cat ->
        val count =
          if (cat == PaletteCategory.CONDITIONS) TriggerType.entries.size
          else ActionType.entries.size
        SegmentedButton(
          selected = selectedCategory == cat,
          onClick = { onSelectCategory(cat) },
          shape = SegmentedButtonDefaults.itemShape(idx, PaletteCategory.entries.size),
        ) {
          Text(
            text = stringResource(R.string.label_with_count, stringResource(cat.labelRes), count),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // Compact search bar + Category filter chips
    PaletteSearchField(
      query = searchQuery,
      onQueryChange = { searchQuery = it },
      placeholder = stringResource(R.string.palette_search_placeholder),
    )

    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      contentPadding = PaddingValues(end = 4.dp),
    ) {
      if (selectedCategory == PaletteCategory.CONDITIONS) {
        items(TriggerGroup.entries, key = { it.name }) { grp ->
          FilterChip(
            selected = selectedTriggerGroup == grp,
            onClick = { selectedTriggerGroup = grp },
            label = {
              Text(
                stringResource(grp.labelRes),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
              )
            },
            modifier = Modifier.height(30.dp),
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              ),
          )
        }
      } else {
        items(ActionGroup.entries, key = { it.name }) { grp ->
          FilterChip(
            selected = selectedActionGroup == grp,
            onClick = { selectedActionGroup = grp },
            label = {
              Text(
                stringResource(grp.labelRes),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
              )
            },
            modifier = Modifier.height(30.dp),
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
              ),
          )
        }
      }
    }

    // 2-Column Compact Grid (shows 4-6 cards simultaneously in compact mode, 10+ when expanded)
    val isEmptyResults =
      if (selectedCategory == PaletteCategory.CONDITIONS) filteredTriggers.isEmpty()
      else filteredActions.isEmpty()

    if (isEmptyResults) {
      Box(
        modifier = Modifier.fillMaxWidth().weight(1f),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = stringResource(R.string.palette_no_results),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxWidth().weight(1f),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 6.dp),
      ) {
        if (selectedCategory == PaletteCategory.CONDITIONS) {
          items(filteredTriggers, key = { it.name }) { type ->
            val accent = type.accentColor()
            val label = stringResource(type.titleRes)
            CompactDraggablePaletteCard(
              title = label,
              subtitle = stringResource(type.categoryRes),
              icon = type.icon(),
              accent = accent,
              payload = DragPayload.PaletteTrigger(type, label, type.icon(), accent),
              onQuickAdd = { onQuickAddTrigger(type) },
              onDragStart = onDragStart,
              onDragDelta = onDragDelta,
              onDragEnd = onDragEnd,
              onDragCancel = onDragCancel,
            )
          }
        } else {
          items(filteredActions, key = { it.name }) { type ->
            val accent = type.accentColor()
            val label = stringResource(type.titleRes)
            CompactDraggablePaletteCard(
              title = label,
              subtitle = stringResource(type.categoryRes),
              icon = type.icon(),
              accent = accent,
              payload = DragPayload.PaletteAction(type, label, type.icon(), accent),
              onQuickAdd = { onQuickAddAction(type) },
              onDragStart = onDragStart,
              onDragDelta = onDragDelta,
              onDragEnd = onDragEnd,
              onDragCancel = onDragCancel,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PaletteSearchField(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholder: String,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    modifier = Modifier.fillMaxWidth().height(38.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        Icons.Rounded.Search,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(17.dp),
      )
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
        if (query.isEmpty()) {
          Text(
            text = placeholder,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        BasicTextField(
          value = query,
          onValueChange = onQueryChange,
          singleLine = true,
          textStyle =
            MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
          cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
          modifier = Modifier.fillMaxWidth().testTag("palette_search_input"),
        )
      }
      if (query.isNotEmpty()) {
        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(28.dp)) {
          Icon(
            Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_clear_search),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun CompactDraggablePaletteCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  payload: DragPayload,
  onQuickAdd: () -> Unit,
  onDragStart: (DragPayload, Offset) -> Unit,
  onDragDelta: (Offset) -> Unit,
  onDragEnd: () -> Unit,
  onDragCancel: () -> Unit,
) {
  var itemRootTopLeft by remember { mutableStateOf(Offset.Zero) }
  var isBeingDragged by remember { mutableStateOf(false) }

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .alpha(if (isBeingDragged) 0.35f else 1f)
        .onGloballyPositioned { itemRootTopLeft = it.boundsInRoot().topLeft }
        .pointerInput(payload) {
          detectDragGesturesAfterLongPress(
            onDragStart = { localOffset ->
              isBeingDragged = true
              onDragStart(payload, itemRootTopLeft + localOffset)
            },
            onDrag = { change, dragAmount ->
              change.consume()
              onDragDelta(dragAmount)
            },
            onDragEnd = {
              isBeingDragged = false
              onDragEnd()
            },
            onDragCancel = {
              isBeingDragged = false
              onDragCancel()
            },
          )
        }
        .clickable(onClick = onQuickAdd),
    shape = RoundedCornerShape(14.dp),
    color = accent.copy(alpha = 0.09f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        color = accent,
        contentColor = Color.White,
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier.size(30.dp),
      ) {
        Icon(icon, contentDescription = null, modifier = Modifier.padding(6.dp))
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        Icons.Rounded.Add,
        contentDescription = stringResource(R.string.cd_add_block, title),
        tint = accent,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}
