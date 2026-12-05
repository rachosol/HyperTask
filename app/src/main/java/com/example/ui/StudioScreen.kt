package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.ActionBlock
import com.example.model.ActionType
import com.example.model.LogicOperator
import com.example.model.RoutineAccent
import com.example.model.TriggerBlock
import com.example.model.TriggerType
import kotlin.math.roundToInt

@Composable
fun StudioScreen(
  uiState: MainUiState,
  onUpdateMetadata: (name: String?, accent: RoutineAccent?, logic: LogicOperator?, revertOnExit: Boolean?) -> Unit,
  onAddTrigger: (TriggerType, Int?) -> TriggerBlock,
  onUpdateTrigger: (TriggerBlock) -> Unit,
  onRemoveTrigger: (String) -> Unit,
  onMoveTrigger: (Int, Int) -> Unit,
  onAddAction: (ActionType, Int?) -> ActionBlock,
  onUpdateAction: (ActionBlock) -> Unit,
  onRemoveAction: (String) -> Unit,
  onMoveAction: (Int, Int) -> Unit,
  onAddExitAction: (ActionType, Int?) -> ActionBlock,
  onUpdateExitAction: (ActionBlock) -> Unit,
  onRemoveExitAction: (String) -> Unit,
  onMoveExitAction: (Int, Int) -> Unit,
  onSaveRoutine: () -> Unit,
  onTestRoutine: () -> Unit,
  onTestExitRoutine: () -> Unit,
  onCaptureLocation: (String) -> Unit,
  onRefreshTelemetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val draft = uiState.draftRoutine
  val haptics = LocalHapticFeedback.current

  var editingTrigger by remember { mutableStateOf<TriggerBlock?>(null) }
  var editingAction by remember { mutableStateOf<ActionBlock?>(null) }
  var editingExitAction by remember { mutableStateOf<ActionBlock?>(null) }
  var showExitActionPicker by remember { mutableStateOf(false) }
  var isExitZoneExpanded by remember { mutableStateOf(draft.exitActions.isNotEmpty()) }
  var selectedCategory by remember { mutableStateOf(PaletteCategory.CONDITIONS) }
  var isPaletteExpanded by remember { mutableStateOf(false) }

  LaunchedEffect(draft.id) {
    isExitZoneExpanded = draft.exitActions.isNotEmpty()
  }

  var rootOrigin by remember { mutableStateOf(Offset.Zero) }
  var activeDrag by remember { mutableStateOf<DragPayload?>(null) }
  var dragRootPosition by remember { mutableStateOf(Offset.Zero) }
  var triggerZoneBounds by remember { mutableStateOf<Rect?>(null) }
  var actionZoneBounds by remember { mutableStateOf<Rect?>(null) }
  var exitZoneBounds by remember { mutableStateOf<Rect?>(null) }
  val triggerItemBounds = remember { mutableStateMapOf<Int, Rect>() }
  val actionItemBounds = remember { mutableStateMapOf<Int, Rect>() }
  val exitItemBounds = remember { mutableStateMapOf<Int, Rect>() }

  val isHoveringTriggerZone =
    activeDrag is DragPayload.PaletteTrigger &&
      (triggerZoneBounds?.contains(dragRootPosition) == true)
  val isHoveringExitZone =
    activeDrag is DragPayload.PaletteAction &&
      (exitZoneBounds?.contains(dragRootPosition) == true)
  val isHoveringActionZone =
    activeDrag is DragPayload.PaletteAction &&
      !isHoveringExitZone &&
      (actionZoneBounds?.contains(dragRootPosition) == true)

  val handlePaletteDragEnd: () -> Unit = {
    when (val payload = activeDrag) {
      is DragPayload.PaletteTrigger -> {
        val droppedInside =
          triggerZoneBounds?.contains(dragRootPosition) == true ||
            dragRootPosition.y < (triggerZoneBounds?.bottom ?: Float.MAX_VALUE)
        if (droppedInside) {
          val targetIdx =
            triggerItemBounds.entries
              .sortedBy { it.key }
              .firstOrNull { dragRootPosition.y < it.value.center.y }
              ?.key ?: draft.triggers.size
          val created = onAddTrigger(payload.type, targetIdx)
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          editingTrigger = created
        }
      }
      is DragPayload.PaletteAction -> {
        if (exitZoneBounds?.contains(dragRootPosition) == true) {
          val targetIdx =
            exitItemBounds.entries
              .sortedBy { it.key }
              .firstOrNull { dragRootPosition.y < it.value.center.y }
              ?.key ?: draft.exitActions.size
          val created = onAddExitAction(payload.type, targetIdx)
          isExitZoneExpanded = true
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          editingExitAction = created
        } else {
          val droppedInside =
            actionZoneBounds?.contains(dragRootPosition) == true ||
              dragRootPosition.y < (actionZoneBounds?.bottom ?: Float.MAX_VALUE)
          if (droppedInside) {
            val targetIdx =
              actionItemBounds.entries
                .sortedBy { it.key }
                .firstOrNull { dragRootPosition.y < it.value.center.y }
                ?.key ?: draft.actions.size
            val created = onAddAction(payload.type, targetIdx)
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            editingAction = created
          }
        }
      }
      null -> Unit
    }
    activeDrag = null
  }

  Box(
    modifier =
      modifier.fillMaxSize().onGloballyPositioned { coords ->
        rootOrigin = coords.boundsInRoot().topLeft
      }
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWide = maxWidth >= 720.dp
      val compactSheetHeight = (maxHeight * 0.42f).coerceIn(250.dp, 310.dp)
      val expandedSheetHeight = (maxHeight * 0.74f).coerceAtLeast(360.dp)
      val animatedPaletteHeight by
        animateDpAsState(
          targetValue = if (isPaletteExpanded) expandedSheetHeight else compactSheetHeight,
          animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
          label = "paletteHeight",
        )

      if (isWide) {
        Row(modifier = Modifier.fillMaxSize()) {
          FlowCanvasPane(
            modifier = Modifier.weight(0.58f).fillMaxHeight(),
            uiState = uiState,
            activeDrag = activeDrag,
            isHoveringTriggerZone = isHoveringTriggerZone,
            isHoveringActionZone = isHoveringActionZone,
            isHoveringExitZone = isHoveringExitZone,
            isExitZoneExpanded = isExitZoneExpanded,
            onToggleExitZoneExpanded = { isExitZoneExpanded = !isExitZoneExpanded },
            onTriggerZonePositioned = { triggerZoneBounds = it },
            onActionZonePositioned = { actionZoneBounds = it },
            onExitZonePositioned = { exitZoneBounds = it },
            onTriggerItemPositioned = { idx, rect -> triggerItemBounds[idx] = rect },
            onActionItemPositioned = { idx, rect -> actionItemBounds[idx] = rect },
            onExitItemPositioned = { idx, rect -> exitItemBounds[idx] = rect },
            onUpdateMetadata = onUpdateMetadata,
            onEditTrigger = { editingTrigger = it },
            onRemoveTrigger = onRemoveTrigger,
            onMoveTrigger = onMoveTrigger,
            onEditAction = { editingAction = it },
            onRemoveAction = onRemoveAction,
            onMoveAction = onMoveAction,
            onOpenAddExitAction = { showExitActionPicker = true },
            onEditExitAction = { editingExitAction = it },
            onRemoveExitAction = onRemoveExitAction,
            onMoveExitAction = onMoveExitAction,
            onSaveRoutine = onSaveRoutine,
            onTestRoutine = onTestRoutine,
            onTestExitRoutine = onTestExitRoutine,
          )
          Surface(
            modifier = Modifier.weight(0.42f).fillMaxHeight(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            BlockPalettePanel(
              selectedCategory = selectedCategory,
              onSelectCategory = { selectedCategory = it },
              isExpandableSheet = false,
              isExpanded = true,
              onToggleExpanded = {},
              onQuickAddTrigger = {
                val created = onAddTrigger(it, null)
                editingTrigger = created
              },
              onQuickAddAction = {
                val created = onAddAction(it, null)
                editingAction = created
              },
              onDragStart = { payload, startRootPos ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                activeDrag = payload
                dragRootPosition = startRootPos
              },
              onDragDelta = { delta -> dragRootPosition += delta },
              onDragEnd = handlePaletteDragEnd,
              onDragCancel = { activeDrag = null },
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      } else {
        Column(modifier = Modifier.fillMaxSize()) {
          FlowCanvasPane(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            uiState = uiState,
            activeDrag = activeDrag,
            isHoveringTriggerZone = isHoveringTriggerZone,
            isHoveringActionZone = isHoveringActionZone,
            isHoveringExitZone = isHoveringExitZone,
            isExitZoneExpanded = isExitZoneExpanded,
            onToggleExitZoneExpanded = { isExitZoneExpanded = !isExitZoneExpanded },
            onTriggerZonePositioned = { triggerZoneBounds = it },
            onActionZonePositioned = { actionZoneBounds = it },
            onExitZonePositioned = { exitZoneBounds = it },
            onTriggerItemPositioned = { idx, rect -> triggerItemBounds[idx] = rect },
            onActionItemPositioned = { idx, rect -> actionItemBounds[idx] = rect },
            onExitItemPositioned = { idx, rect -> exitItemBounds[idx] = rect },
            onUpdateMetadata = onUpdateMetadata,
            onEditTrigger = { editingTrigger = it },
            onRemoveTrigger = onRemoveTrigger,
            onMoveTrigger = onMoveTrigger,
            onEditAction = { editingAction = it },
            onRemoveAction = onRemoveAction,
            onMoveAction = onMoveAction,
            onOpenAddExitAction = { showExitActionPicker = true },
            onEditExitAction = { editingExitAction = it },
            onRemoveExitAction = onRemoveExitAction,
            onMoveExitAction = onMoveExitAction,
            onSaveRoutine = onSaveRoutine,
            onTestRoutine = onTestRoutine,
            onTestExitRoutine = onTestExitRoutine,
          )
          Surface(
            modifier = Modifier.fillMaxWidth().height(animatedPaletteHeight),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 10.dp,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            BlockPalettePanel(
              selectedCategory = selectedCategory,
              onSelectCategory = { selectedCategory = it },
              isExpandableSheet = true,
              isExpanded = isPaletteExpanded,
              onToggleExpanded = { isPaletteExpanded = it },
              onQuickAddTrigger = {
                val created = onAddTrigger(it, null)
                isPaletteExpanded = false
                editingTrigger = created
              },
              onQuickAddAction = {
                val created = onAddAction(it, null)
                isPaletteExpanded = false
                editingAction = created
              },
              onDragStart = { payload, startRootPos ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                // Collapse expanded sheet automatically so the canvas drop zones appear underneath
                isPaletteExpanded = false
                activeDrag = payload
                dragRootPosition = startRootPos
              },
              onDragDelta = { delta -> dragRootPosition += delta },
              onDragEnd = handlePaletteDragEnd,
              onDragCancel = { activeDrag = null },
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      }
    }

    // Floating drag shadow pill
    activeDrag?.let { payload ->
      val localOffset = dragRootPosition - rootOrigin
      Surface(
        modifier =
          Modifier.zIndex(50f)
            .offset {
              IntOffset(
                x = (localOffset.x - 160f).roundToInt(),
                y = (localOffset.y - 72f).roundToInt(),
              )
            }
            .shadow(16.dp, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = payload.accent,
        contentColor = Color.White,
        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.7f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(payload.icon, contentDescription = null, modifier = Modifier.size(20.dp))
          Text(
            payload.label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }

  editingTrigger?.let { trig ->
    TriggerConfigBottomSheet(
      trigger = trig,
      telemetry = uiState.telemetry,
      installedApps = uiState.installedApps,
      isCapturingLocation = uiState.isCapturingLocation,
      onCaptureLocation = onCaptureLocation,
      onRefreshTelemetry = onRefreshTelemetry,
      onDismiss = { editingTrigger = null },
      onSave = { updated ->
        onUpdateTrigger(updated)
        editingTrigger = null
      },
    )
  }

  editingAction?.let { act ->
    ActionConfigBottomSheet(
      action = act,
      telemetry = uiState.telemetry,
      isAdbModeActive = uiState.adbStatus.isAdbModeActive,
      installedApps = uiState.installedApps,
      availableRoutines = uiState.routines.filter { it.id != draft.id },
      onRefreshTelemetry = onRefreshTelemetry,
      onDismiss = { editingAction = null },
      onSave = { updated ->
        onUpdateAction(updated)
        editingAction = null
      },
    )
  }

  editingExitAction?.let { act ->
    ActionConfigBottomSheet(
      action = act,
      telemetry = uiState.telemetry,
      isAdbModeActive = uiState.adbStatus.isAdbModeActive,
      installedApps = uiState.installedApps,
      availableRoutines = uiState.routines.filter { it.id != draft.id },
      onRefreshTelemetry = onRefreshTelemetry,
      onDismiss = { editingExitAction = null },
      onSave = { updated ->
        onUpdateExitAction(updated)
        editingExitAction = null
      },
    )
  }

  if (showExitActionPicker) {
    ExitActionPickerSheet(
      onDismiss = { showExitActionPicker = false },
      onSelectAction = { type ->
        val created = onAddExitAction(type, null)
        isExitZoneExpanded = true
        showExitActionPicker = false
        editingExitAction = created
      },
    )
  }
}

@Composable
private fun FlowCanvasPane(
  uiState: MainUiState,
  activeDrag: DragPayload?,
  isHoveringTriggerZone: Boolean,
  isHoveringActionZone: Boolean,
  isHoveringExitZone: Boolean,
  isExitZoneExpanded: Boolean,
  onToggleExitZoneExpanded: () -> Unit,
  onTriggerZonePositioned: (Rect) -> Unit,
  onActionZonePositioned: (Rect) -> Unit,
  onExitZonePositioned: (Rect) -> Unit,
  onTriggerItemPositioned: (Int, Rect) -> Unit,
  onActionItemPositioned: (Int, Rect) -> Unit,
  onExitItemPositioned: (Int, Rect) -> Unit,
  onUpdateMetadata: (String?, RoutineAccent?, LogicOperator?, Boolean?) -> Unit,
  onEditTrigger: (TriggerBlock) -> Unit,
  onRemoveTrigger: (String) -> Unit,
  onMoveTrigger: (Int, Int) -> Unit,
  onEditAction: (ActionBlock) -> Unit,
  onRemoveAction: (String) -> Unit,
  onMoveAction: (Int, Int) -> Unit,
  onOpenAddExitAction: () -> Unit,
  onEditExitAction: (ActionBlock) -> Unit,
  onRemoveExitAction: (String) -> Unit,
  onMoveExitAction: (Int, Int) -> Unit,
  onSaveRoutine: () -> Unit,
  onTestRoutine: () -> Unit,
  onTestExitRoutine: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val draft = uiState.draftRoutine
  val accentColor = draft.accent.resolveColor()
  var showTestMenu by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "studio_header") {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Top Header Row: Title on left with weight(1f) + horizontal Test & Save buttons below
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(R.string.studio_title),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Surface(
              shape = RoundedCornerShape(50),
              color = accentColor.copy(alpha = 0.12f),
              border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
            ) {
              Text(
                text =
                  stringResource(
                    R.string.studio_counts_badge,
                    draft.triggers.size,
                    draft.actions.size,
                  ),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
                maxLines = 1,
                softWrap = false,
              )
            }
          }

          // Dedicated horizontal action bar: never squeezes or breaks button text vertically
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box {
              FilledTonalButton(
                onClick = { showTestMenu = true },
                enabled = !uiState.isTestingDraft,
                modifier = Modifier.wrapContentWidth().testTag("test_routine_button"),
                contentPadding = PaddingValues(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                shape = RoundedCornerShape(14.dp),
              ) {
                Icon(
                  Icons.Rounded.PlayArrow,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text =
                    stringResource(
                      if (uiState.isTestingDraft) R.string.btn_testing else R.string.btn_test
                    ),
                  maxLines = 1,
                  softWrap = false,
                )
                Icon(
                  Icons.Rounded.ArrowDropDown,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              }
              DropdownMenu(
                expanded = showTestMenu,
                onDismissRequest = { showTestMenu = false },
              ) {
                DropdownMenuItem(
                  text = { Text(stringResource(R.string.menu_test_entry)) },
                  leadingIcon = {
                    Icon(
                      Icons.Rounded.PlayArrow,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  },
                  onClick = {
                    showTestMenu = false
                    onTestRoutine()
                  },
                  modifier = Modifier.testTag("test_entry_menu_item"),
                )
                DropdownMenuItem(
                  text = { Text(stringResource(R.string.menu_test_exit)) },
                  leadingIcon = {
                    Icon(
                      Icons.Rounded.Restore,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.tertiary,
                    )
                  },
                  onClick = {
                    showTestMenu = false
                    onTestExitRoutine()
                  },
                  modifier = Modifier.testTag("test_exit_menu_item"),
                )
              }
            }
            Button(
              onClick = onSaveRoutine,
              modifier = Modifier.wrapContentWidth().testTag("save_routine_button"),
              colors = ButtonDefaults.buttonColors(containerColor = accentColor),
              contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.btn_save),
                maxLines = 1,
                softWrap = false,
              )
            }
          }

          // Routine name input
          OutlinedTextField(
            value = draft.name,
            onValueChange = { onUpdateMetadata(it, null, null, null) },
            label = { Text(stringResource(R.string.label_routine_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("routine_name_input"),
            shape = RoundedCornerShape(14.dp),
          )

          // Clean Tag Color Selector Row (no crowded chip next to it)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.label_tag_color),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              RoutineAccent.entries.forEach { acc ->
                val color = acc.resolveColor()
                val isSelected = draft.accent == acc
                Box(
                  modifier =
                    Modifier.size(30.dp)
                      .clip(CircleShape)
                      .background(color)
                      .border(
                        width = if (isSelected) 2.5.dp else 0.dp,
                        color =
                          if (isSelected) MaterialTheme.colorScheme.onSurface
                          else Color.Transparent,
                        shape = CircleShape,
                      )
                      .clickable { onUpdateMetadata(null, acc, null, null) },
                  contentAlignment = Alignment.Center,
                ) {
                  if (isSelected) {
                    Icon(
                      Icons.Rounded.Check,
                      contentDescription = stringResource(R.string.cd_selected),
                      tint = Color.White,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
          }

          // Clean AND / OR Logic Segmented Control Row
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = stringResource(R.string.label_condition_logic),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              LogicOperator.entries.forEachIndexed { idx, op ->
                SegmentedButton(
                  selected = draft.logicOperator == op,
                  onClick = { onUpdateMetadata(null, null, op, null) },
                  shape = SegmentedButtonDefaults.itemShape(idx, LogicOperator.entries.size),
                ) {
                  Text(
                    text = stringResource(op.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

          // Revert actions automatically when condition stops matching
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onUpdateMetadata(null, null, null, !draft.revertOnExit) }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = stringResource(R.string.label_revert_on_exit),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.desc_revert_on_exit),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = draft.revertOnExit,
              onCheckedChange = { onUpdateMetadata(null, null, null, it) },
              modifier = Modifier.testTag("revert_on_exit_switch"),
            )
          }
        }
      }
    }

    item(key = "zone_triggers") {
      val zoneBg by
        animateColorAsState(
          targetValue =
            when {
              isHoveringTriggerZone -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
              activeDrag is DragPayload.PaletteTrigger ->
                MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
              else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            },
          label = "triggerZoneBg",
        )
      val borderColor =
        if (isHoveringTriggerZone || activeDrag is DragPayload.PaletteTrigger) {
          MaterialTheme.colorScheme.primary
        } else {
          MaterialTheme.colorScheme.outlineVariant
        }

      Column(
        modifier =
          Modifier.fillMaxWidth()
            .onGloballyPositioned { onTriggerZonePositioned(it.boundsInRoot()) }
            .clip(RoundedCornerShape(22.dp))
            .background(zoneBg)
            .drawBehind {
              if (activeDrag is DragPayload.PaletteTrigger) {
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
              width = if (activeDrag is DragPayload.PaletteTrigger) 0.dp else 1.dp,
              color = borderColor,
              shape = RoundedCornerShape(22.dp),
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ZoneSectionHeader(
          badge = stringResource(R.string.badge_if),
          title =
            stringResource(
              R.string.zone_if_title,
              stringResource(draft.logicOperator.labelRes),
            ),
          badgeColor = MaterialTheme.colorScheme.primary,
          highlightDrop = isHoveringTriggerZone,
        )

        if (draft.triggers.isEmpty()) {
          EmptyDropSlotHint(
            text =
              stringResource(
                if (activeDrag is DragPayload.PaletteTrigger) R.string.empty_if_drop
                else R.string.empty_if_idle
              ),
            accent = MaterialTheme.colorScheme.primary,
          )
        } else {
          val badgeLabel = stringResource(draft.logicOperator.badgeRes)
          draft.triggers.forEachIndexed { index, trigger ->
            ReorderableBlockCard(
              index = index,
              totalCount = draft.triggers.size,
              title = stringResource(trigger.type.titleRes),
              subtitle = trigger.summary(context),
              icon = trigger.type.icon(),
              accent = trigger.type.accentColor(),
              isRunning = false,
              connectorLabel = if (index < draft.triggers.lastIndex) badgeLabel else null,
              onPositioned = { onTriggerItemPositioned(index, it) },
              onClick = { onEditTrigger(trigger) },
              onDelete = { onRemoveTrigger(trigger.id) },
              onMove = { from, to -> onMoveTrigger(from, to) },
            )
          }
        }
      }
    }

    item(key = "flow_bridge") {
      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
          shape = RoundedCornerShape(50),
          color = accentColor.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        ) {
          Text(
            stringResource(R.string.flow_bridge_label),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
          )
        }
      }
    }

    item(key = "zone_actions") {
      val zoneBg by
        animateColorAsState(
          targetValue =
            when {
              isHoveringActionZone -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
              activeDrag is DragPayload.PaletteAction ->
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.06f)
              else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            },
          label = "actionZoneBg",
        )
      val borderColor =
        if (isHoveringActionZone || activeDrag is DragPayload.PaletteAction) {
          MaterialTheme.colorScheme.secondary
        } else {
          MaterialTheme.colorScheme.outlineVariant
        }

      Column(
        modifier =
          Modifier.fillMaxWidth()
            .onGloballyPositioned { onActionZonePositioned(it.boundsInRoot()) }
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
        ZoneSectionHeader(
          badge = stringResource(R.string.badge_then),
          title = stringResource(R.string.zone_then_title, draft.actions.size),
          badgeColor = MaterialTheme.colorScheme.secondary,
          highlightDrop = isHoveringActionZone,
        )

        if (draft.actions.isEmpty()) {
          EmptyDropSlotHint(
            text =
              stringResource(
                if (activeDrag is DragPayload.PaletteAction) R.string.empty_then_drop
                else R.string.empty_then_idle
              ),
            accent = MaterialTheme.colorScheme.secondary,
          )
        } else {
          val nextLabel = stringResource(R.string.connector_then)
          draft.actions.forEachIndexed { index, action ->
            ReorderableBlockCard(
              index = index,
              totalCount = draft.actions.size,
              title =
                stringResource(
                  R.string.numbered_step_title,
                  index + 1,
                  stringResource(action.type.titleRes),
                ),
              subtitle = action.summary(context),
              icon = action.type.icon(),
              accent = action.type.accentColor(),
              isRunning = uiState.runningActionId == action.id,
              connectorLabel = if (index < draft.actions.lastIndex) nextLabel else null,
              onPositioned = { onActionItemPositioned(index, it) },
              onClick = { onEditAction(action) },
              onDelete = { onRemoveAction(action.id) },
              onMove = { from, to -> onMoveAction(from, to) },
            )
          }
        }
      }
    }

    item(key = "flow_exit_bridge") {
      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
        ) {
          Text(
            stringResource(R.string.flow_exit_bridge_label),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.tertiary,
          )
        }
      }
    }

    item(key = "zone_exit") {
      ExitActionsZoneCard(
        entryActions = draft.actions,
        exitActions = draft.exitActions,
        revertOnExit = draft.revertOnExit,
        runningActionId = uiState.runningActionId,
        isExpanded = isExitZoneExpanded,
        onToggleExpanded = onToggleExitZoneExpanded,
        activeDrag = activeDrag,
        isHoveringExitZone = isHoveringExitZone,
        onExitZonePositioned = onExitZonePositioned,
        onExitItemPositioned = onExitItemPositioned,
        onOpenAddExitAction = onOpenAddExitAction,
        onEditExitAction = onEditExitAction,
        onRemoveExitAction = onRemoveExitAction,
        onMoveExitAction = onMoveExitAction,
      )
    }

    item(key = "bottom_pad") { Spacer(Modifier.height(12.dp)) }
  }
}

@Composable
private fun ZoneSectionHeader(
  badge: String,
  title: String,
  badgeColor: Color,
  highlightDrop: Boolean,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(color = badgeColor, contentColor = Color.White, shape = RoundedCornerShape(10.dp)) {
      Text(
        badge,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
      )
    }
    Text(
      text = if (highlightDrop) stringResource(R.string.drop_here_hint) else title,
      style = MaterialTheme.typography.titleSmall,
      color = if (highlightDrop) badgeColor else MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
internal fun EmptyDropSlotHint(text: String, accent: Color) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = accent.copy(alpha = 0.06f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        Icons.Rounded.TouchApp,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
internal fun ReorderableBlockCard(
  index: Int,
  totalCount: Int,
  title: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  isRunning: Boolean,
  connectorLabel: String?,
  onPositioned: (Rect) -> Unit,
  onClick: () -> Unit,
  onDelete: () -> Unit,
  onMove: (Int, Int) -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  var dragOffsetY by remember { mutableFloatStateOf(0f) }
  var isDragging by remember { mutableStateOf(false) }

  val elevation by
    animateDpAsState(
      targetValue = if (isDragging) 12.dp else 1.dp,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "blockElev",
    )

  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .onGloballyPositioned { onPositioned(it.boundsInRoot()) }
          .offset { IntOffset(0, dragOffsetY.roundToInt()) }
          .zIndex(if (isDragging) 10f else 0f)
          .pointerInput(index, totalCount) {
            detectDragGesturesAfterLongPress(
              onDragStart = {
                isDragging = true
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              },
              onDrag = { change, dragAmount ->
                change.consume()
                dragOffsetY += dragAmount.y
                val threshold = 110f
                if (dragOffsetY > threshold && index < totalCount - 1) {
                  onMove(index, index + 1)
                  dragOffsetY -= threshold
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else if (dragOffsetY < -threshold && index > 0) {
                  onMove(index, index - 1)
                  dragOffsetY += threshold
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
              },
              onDragEnd = {
                isDragging = false
                dragOffsetY = 0f
              },
              onDragCancel = {
                isDragging = false
                dragOffsetY = 0f
              },
            )
          }
          .clickable(onClick = onClick),
      shape = RoundedCornerShape(18.dp),
      color =
        if (isRunning) accent.copy(alpha = 0.16f)
        else MaterialTheme.colorScheme.surface,
      shadowElevation = elevation,
      border =
        BorderStroke(
          width = if (isRunning || isDragging) 2.dp else 1.dp,
          color = if (isRunning || isDragging) accent else accent.copy(alpha = 0.3f),
        ),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          Icons.Rounded.DragIndicator,
          contentDescription = stringResource(R.string.cd_reorder_block),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
        Surface(
          color = accent.copy(alpha = 0.14f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.size(40.dp),
        ) {
          Icon(
            icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.padding(8.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
          Icon(
            Icons.Rounded.Tune,
            contentDescription = stringResource(R.string.cd_configure_block),
            tint = accent,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
          Icon(
            Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_remove_block),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }

    if (connectorLabel != null) {
      Box(
        modifier = Modifier.padding(vertical = 2.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier =
            Modifier.width(2.dp)
              .height(14.dp)
              .background(
                Brush.verticalGradient(listOf(accent.copy(alpha = 0.5f), accent.copy(alpha = 0.2f)))
              )
        )
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            connectorLabel,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
            style = MaterialTheme.typography.labelSmall,
          )
        }
      }
    }
  }
}
