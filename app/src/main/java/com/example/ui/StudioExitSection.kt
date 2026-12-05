package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.RoutineRevertPlanner
import com.example.model.ActionBlock
import com.example.model.ActionGroup
import com.example.model.ActionType

@Composable
internal fun ExitActionsZoneCard(
  entryActions: List<ActionBlock>,
  exitActions: List<ActionBlock>,
  revertOnExit: Boolean,
  runningActionId: String?,
  isExpanded: Boolean,
  onToggleExpanded: () -> Unit,
  activeDrag: DragPayload?,
  isHoveringExitZone: Boolean,
  onExitZonePositioned: (Rect) -> Unit,
  onExitItemPositioned: (Int, Rect) -> Unit,
  onOpenAddExitAction: () -> Unit,
  onEditExitAction: (ActionBlock) -> Unit,
  onRemoveExitAction: (String) -> Unit,
  onMoveExitAction: (Int, Int) -> Unit,
) {
  val context = LocalContext.current
  val exitAccent = MaterialTheme.colorScheme.tertiary
  val reversibleCount = remember(entryActions) { RoutineRevertPlanner.countReversibleActions(entryActions) }

  val zoneBg by
    animateColorAsState(
      targetValue =
        when {
          isHoveringExitZone -> exitAccent.copy(alpha = 0.14f)
          activeDrag is DragPayload.PaletteAction -> exitAccent.copy(alpha = 0.06f)
          else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        },
      label = "exitZoneBg",
    )
  val borderColor =
    if (isHoveringExitZone || activeDrag is DragPayload.PaletteAction) {
      exitAccent
    } else {
      MaterialTheme.colorScheme.outlineVariant
    }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .onGloballyPositioned { onExitZonePositioned(it.boundsInRoot()) }
        .clip(RoundedCornerShape(22.dp))
        .background(zoneBg)
        .drawBehind {
          if (activeDrag is DragPayload.PaletteAction) {
            drawRoundRect(
              color = borderColor,
              style =
                Stroke(
                  width = 5f,
                  pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f),
                ),
            )
          }
        }
        .border(
          width = if (activeDrag is DragPayload.PaletteAction) 0.dp else 1.dp,
          color = borderColor,
          shape = RoundedCornerShape(22.dp),
        )
        .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Collapsible Header
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .clickable(onClick = onToggleExpanded)
          .padding(vertical = 2.dp)
          .testTag("exit_zone_header"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(color = exitAccent, contentColor = Color.White, shape = RoundedCornerShape(10.dp)) {
        Text(
          text = stringResource(R.string.badge_on_exit),
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false,
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text =
            if (isHoveringExitZone) stringResource(R.string.drop_here_hint)
            else stringResource(R.string.zone_exit_title),
          style = MaterialTheme.typography.titleSmall,
          color = if (isHoveringExitZone) exitAccent else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val summaryLine =
          when {
            revertOnExit && exitActions.isNotEmpty() -> {
              val revText =
                pluralStringResource(
                  R.plurals.plural_reversible_actions,
                  reversibleCount,
                  reversibleCount,
                )
              val customText =
                pluralStringResource(
                  R.plurals.plural_custom_exit_actions,
                  exitActions.size,
                  exitActions.size,
                )
              stringResource(R.string.format_dot_pair, revText, customText)
            }
            revertOnExit ->
              pluralStringResource(
                R.plurals.plural_reversible_actions,
                reversibleCount,
                reversibleCount,
              )
            exitActions.isNotEmpty() ->
              pluralStringResource(
                R.plurals.plural_custom_exit_actions,
                exitActions.size,
                exitActions.size,
              )
            else -> stringResource(R.string.zone_exit_summary_none)
          }
        Text(
          text = summaryLine,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        imageVector =
          if (isExpanded || isHoveringExitZone) Icons.Rounded.ExpandLess
          else Icons.Rounded.ExpandMore,
        contentDescription = stringResource(R.string.cd_toggle_exit_zone),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(22.dp),
      )
    }

    AnimatedVisibility(visible = isExpanded || isHoveringExitZone) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (revertOnExit) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = exitAccent.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, exitAccent.copy(alpha = 0.25f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Restore,
                contentDescription = null,
                tint = exitAccent,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text =
                  if (reversibleCount > 0) {
                    pluralStringResource(
                      R.plurals.plural_exit_auto_revert_banner,
                      reversibleCount,
                      reversibleCount,
                    )
                  } else {
                    stringResource(R.string.exit_auto_revert_no_reversible)
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (exitActions.isEmpty()) {
          if (!revertOnExit) {
            EmptyDropSlotHint(
              text =
                stringResource(
                  if (activeDrag is DragPayload.PaletteAction) R.string.empty_exit_drop
                  else R.string.empty_exit_idle
                ),
              accent = exitAccent,
            )
          }
        } else {
          val nextLabel = stringResource(R.string.connector_then)
          exitActions.forEachIndexed { index, action ->
            ReorderableBlockCard(
              index = index,
              totalCount = exitActions.size,
              title =
                stringResource(
                  R.string.numbered_step_title,
                  index + 1,
                  stringResource(action.type.titleRes),
                ),
              subtitle = action.summary(context),
              icon = action.type.icon(),
              accent = action.type.accentColor(),
              isRunning = runningActionId == action.id,
              connectorLabel = if (index < exitActions.lastIndex) nextLabel else null,
              onPositioned = { onExitItemPositioned(index, it) },
              onClick = { onEditExitAction(action) },
              onDelete = { onRemoveExitAction(action.id) },
              onMove = { from, to -> onMoveExitAction(from, to) },
            )
          }
        }

        OutlinedButton(
          onClick = onOpenAddExitAction,
          modifier = Modifier.fillMaxWidth().testTag("add_exit_action_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, exitAccent.copy(alpha = 0.5f)),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = exitAccent,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.btn_add_exit_action),
            color = exitAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExitActionPickerSheet(
  onDismiss: () -> Unit,
  onSelectAction: (ActionType) -> Unit,
) {
  val context = LocalContext.current
  val configuration = LocalConfiguration.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var searchQuery by remember { mutableStateOf("") }
  var selectedGroup by remember { mutableStateOf(ActionGroup.ALL) }

  val normalizedQuery = searchQuery.trim().lowercase()
  val filteredActions =
    remember(normalizedQuery, selectedGroup, configuration) {
      ActionType.entries.filter { type ->
        val groupMatch = selectedGroup == ActionGroup.ALL || type.group == selectedGroup
        val queryMatch =
          normalizedQuery.isEmpty() ||
            context.getString(type.titleRes).lowercase().contains(normalizedQuery) ||
            context.getString(type.descriptionRes).lowercase().contains(normalizedQuery)
        groupMatch && queryMatch
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.exit_picker_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = stringResource(R.string.exit_picker_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        modifier = Modifier.fillMaxWidth().testTag("exit_action_search_input"),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        placeholder = { Text(stringResource(R.string.palette_search_placeholder)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
            }
          }
        },
      )

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
      ) {
        items(ActionGroup.entries, key = { it.name }) { group ->
          FilterChip(
            selected = selectedGroup == group,
            onClick = { selectedGroup = group },
            label = { Text(stringResource(group.labelRes), maxLines = 1) },
          )
        }
      }

      LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(filteredActions, key = { it.name }) { type ->
          val accent = type.accentColor()
          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onSelectAction(type) }
                .testTag("exit_pick_${type.name.lowercase()}"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = type.icon(),
                  contentDescription = null,
                  tint = accent,
                  modifier = Modifier.size(18.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(type.titleRes),
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = stringResource(type.categoryRes),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      Spacer(Modifier.height(4.dp))
    }
  }
}
