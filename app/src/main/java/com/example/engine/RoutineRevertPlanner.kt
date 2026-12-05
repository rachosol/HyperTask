package com.example.engine

import com.example.model.ActionBlock
import com.example.model.ActionType
import com.example.model.AudioStreamTarget
import com.example.model.DndTargetMode
import com.example.model.RingerTargetMode
import com.example.model.RotationTargetMode
import com.example.model.Routine
import com.example.model.ToggleMode

/**
 * Lightweight pre-routine device snapshot captured right before a routine's entry actions run,
 * allowing HyperTask to restore prior system values when the routine exits.
 */
data class RoutineStateSnapshot(
  val ringerMode: RingerTargetMode = RingerTargetMode.NORMAL,
  val streamVolumesPercent: Map<AudioStreamTarget, Int> = emptyMap(),
  val brightnessAuto: Boolean = true,
  val brightnessPercent: Int = 50,
  val screenTimeoutSeconds: Int = 60,
  val rotationMode: RotationTargetMode = RotationTargetMode.AUTO,
  val dndMode: DndTargetMode = DndTargetMode.OFF,
)

object RoutineRevertPlanner {

  private data class RevertKey(
    val type: ActionType,
    val stream: AudioStreamTarget? = null,
  )

  private fun keyFor(action: ActionBlock): RevertKey =
    if (action.type == ActionType.MEDIA_VOLUME) {
      RevertKey(action.type, action.audioStream)
    } else {
      RevertKey(action.type, null)
    }

  fun isAutoReversible(type: ActionType): Boolean =
    when (type) {
      ActionType.TOGGLE_HOTSPOT,
      ActionType.TOGGLE_WIFI,
      ActionType.TOGGLE_BLUETOOTH,
      ActionType.TOGGLE_AIRPLANE_MODE,
      ActionType.TOGGLE_MOBILE_DATA,
      ActionType.TOGGLE_GPS,
      ActionType.DARK_MODE,
      ActionType.READING_MODE,
      ActionType.FLASHLIGHT,
      ActionType.DND_MODE,
      ActionType.RINGER_MODE,
      ActionType.MEDIA_VOLUME,
      ActionType.SET_BRIGHTNESS,
      ActionType.SCREEN_TIMEOUT,
      ActionType.ROTATION_LOCK -> true
      else -> false
    }

  fun countReversibleActions(actions: List<ActionBlock>): Int =
    actions.filter { isAutoReversible(it.type) }.map { keyFor(it) }.distinct().size

  fun invertToggle(mode: ToggleMode): ToggleMode =
    when (mode) {
      ToggleMode.ON -> ToggleMode.OFF
      ToggleMode.OFF -> ToggleMode.ON
      ToggleMode.TOGGLE -> ToggleMode.TOGGLE
    }

  fun buildAutoRevertActions(
    actions: List<ActionBlock>,
    snapshot: RoutineStateSnapshot?,
    excludedCustomExitActions: List<ActionBlock> = emptyList(),
  ): List<ActionBlock> {
    val overriddenKeys =
      excludedCustomExitActions
        .filter { isAutoReversible(it.type) }
        .map { keyFor(it) }
        .toSet()

    val seenKeys = mutableSetOf<RevertKey>()
    val reverted = mutableListOf<ActionBlock>()

    for (action in actions.asReversed()) {
      if (!isAutoReversible(action.type)) continue
      val key = keyFor(action)
      if (key in overriddenKeys || !seenKeys.add(key)) continue

      val inverse =
        when (action.type) {
          ActionType.TOGGLE_HOTSPOT,
          ActionType.TOGGLE_WIFI,
          ActionType.TOGGLE_BLUETOOTH,
          ActionType.TOGGLE_AIRPLANE_MODE,
          ActionType.TOGGLE_MOBILE_DATA,
          ActionType.TOGGLE_GPS,
          ActionType.DARK_MODE,
          ActionType.READING_MODE ->
            action.copy(
              id = "revert_${action.id}",
              toggleMode = invertToggle(action.toggleMode),
            )
          ActionType.FLASHLIGHT -> {
            val inverted = invertToggle(action.effectiveFlashlightMode())
            action.copy(
              id = "revert_${action.id}",
              flashlightOn = inverted == ToggleMode.ON,
              flashlightMode = inverted,
            )
          }
          ActionType.DND_MODE -> {
            val targetDnd =
              snapshot?.dndMode
                ?: if (action.dndMode == DndTargetMode.OFF) {
                  DndTargetMode.PRIORITY
                } else {
                  DndTargetMode.OFF
                }
            action.copy(
              id = "revert_${action.id}",
              dndMode = targetDnd,
            )
          }
          ActionType.RINGER_MODE ->
            action.copy(
              id = "revert_${action.id}",
              ringerMode = snapshot?.ringerMode ?: RingerTargetMode.NORMAL,
            )
          ActionType.MEDIA_VOLUME ->
            action.copy(
              id = "revert_${action.id}",
              volumePercent = snapshot?.streamVolumesPercent?.get(action.audioStream) ?: 50,
            )
          ActionType.SET_BRIGHTNESS ->
            action.copy(
              id = "revert_${action.id}",
              brightnessAuto = snapshot?.brightnessAuto ?: true,
              brightnessPercent = snapshot?.brightnessPercent ?: 50,
            )
          ActionType.SCREEN_TIMEOUT ->
            action.copy(
              id = "revert_${action.id}",
              screenTimeoutSeconds = snapshot?.screenTimeoutSeconds ?: 60,
            )
          ActionType.ROTATION_LOCK ->
            action.copy(
              id = "revert_${action.id}",
              rotationMode = snapshot?.rotationMode ?: RotationTargetMode.AUTO,
            )
          else -> null
        }

      if (inverse != null) {
        reverted.add(inverse)
      }
    }

    return reverted
  }

  fun buildExitActionList(
    routine: Routine,
    snapshot: RoutineStateSnapshot?,
  ): List<ActionBlock> {
    val autoReverts =
      if (routine.revertOnExit) {
        buildAutoRevertActions(
          actions = routine.actions,
          snapshot = snapshot,
          excludedCustomExitActions = routine.exitActions,
        )
      } else {
        emptyList()
      }
    return autoReverts + routine.exitActions
  }
}
