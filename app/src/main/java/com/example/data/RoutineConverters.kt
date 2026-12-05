package com.example.data

import androidx.room.TypeConverter
import com.example.model.ActionBlock
import com.example.model.Routine
import com.example.model.TriggerBlock
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object RoutineJsonCodec {
  val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  private val triggerListType =
    Types.newParameterizedType(List::class.java, TriggerBlock::class.java)
  private val actionListType =
    Types.newParameterizedType(List::class.java, ActionBlock::class.java)
  private val routineListType =
    Types.newParameterizedType(List::class.java, Routine::class.java)

  private val triggersAdapter = moshi.adapter<List<TriggerBlock>>(triggerListType)
  private val actionsAdapter = moshi.adapter<List<ActionBlock>>(actionListType)
  private val routinesAdapter = moshi.adapter<List<Routine>>(routineListType).indent("  ")

  fun encodeTriggers(list: List<TriggerBlock>): String = triggersAdapter.toJson(list)

  fun decodeTriggers(json: String): List<TriggerBlock> =
    runCatching { triggersAdapter.fromJson(json) }.getOrNull() ?: emptyList()

  fun encodeActions(list: List<ActionBlock>): String = actionsAdapter.toJson(list)

  fun decodeActions(json: String): List<ActionBlock> =
    runCatching { actionsAdapter.fromJson(json) }.getOrNull() ?: emptyList()

  fun exportRoutines(routines: List<Routine>): String = routinesAdapter.toJson(routines)

  fun importRoutines(json: String): List<Routine> =
    runCatching { routinesAdapter.fromJson(json) }.getOrNull() ?: emptyList()
}

class RoutineConverters {
  @TypeConverter
  fun fromTriggerList(value: List<TriggerBlock>): String = RoutineJsonCodec.encodeTriggers(value)

  @TypeConverter
  fun toTriggerList(value: String): List<TriggerBlock> = RoutineJsonCodec.decodeTriggers(value)

  @TypeConverter
  fun fromActionList(value: List<ActionBlock>): String = RoutineJsonCodec.encodeActions(value)

  @TypeConverter
  fun toActionList(value: String): List<ActionBlock> = RoutineJsonCodec.decodeActions(value)
}
