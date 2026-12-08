package com.mirafuel.ledger.trips
enum class EngineState { RUNNING, IDLING, STOPPED_POSSIBLE_ECO, UNKNOWN }
fun engineState(rpm: Double?,speed: Double?): EngineState = when { rpm==null -> EngineState.UNKNOWN; rpm==0.0 -> EngineState.STOPPED_POSSIBLE_ECO; speed!=null && speed<1 -> EngineState.IDLING; else -> EngineState.RUNNING }
