package com.example.echoesmanor.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.ClockAnchor
import com.example.echoesmanor.core.model.EconomyConfig
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.core.model.ApplianceState

interface SystemClockSource {
  fun elapsedRealtimeMs(): Long
  fun currentWallUtcMs(): Long
  fun bootCount(): Long
}

class AndroidSystemClockSource(private val context: Context) : SystemClockSource {
  override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()

  override fun currentWallUtcMs(): Long = System.currentTimeMillis()

  override fun bootCount(): Long = runCatching {
    Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0).toLong()
  }.getOrDefault(0L)
}

data class TimeReconciliationResult(
  val nowElapsedMs: Long,
  val nowBootCount: Long,
  val nowWallUtcMs: Long,
  val deltaMs: Long,
  val wasReboot: Boolean,
  val wasAnomalousRegression: Boolean,
  val updatedAnchor: ClockAnchor,
)

class MonotonicTimeProvider(private val clockSource: SystemClockSource) {
  fun nowElapsedMs(): Long = clockSource.elapsedRealtimeMs()

  fun nowWallUtcMs(): Long = clockSource.currentWallUtcMs()

  fun nowBootCount(): Long = clockSource.bootCount()

  fun createAnchor(verifiedServerUtcMs: Long = 0L): ClockAnchor = ClockAnchor(
    lastBootCount = nowBootCount(),
    lastMonotonicMs = nowElapsedMs(),
    lastWallUtcMs = nowWallUtcMs(),
    lastVerifiedServerUtcMs = verifiedServerUtcMs,
  )

  fun reconcile(previousAnchor: ClockAnchor): TimeReconciliationResult {
    val nowElapsed = nowElapsedMs()
    val nowBoot = nowBootCount()
    val nowWall = nowWallUtcMs()

    val sameBoot = nowBoot == previousAnchor.lastBootCount
    val wasReboot = !sameBoot
    val wasRegression = sameBoot && nowElapsed < previousAnchor.lastMonotonicMs

    val deltaMs = when {
      sameBoot && !wasRegression -> nowElapsed - previousAnchor.lastMonotonicMs
      wasReboot -> (nowWall - previousAnchor.lastWallUtcMs).coerceIn(0L, MAX_REBOOT_OFFLINE_MS)
      else -> 0L // Same-boot monotonic anomaly grants zero offline skip
    }

    val updated = ClockAnchor(
      lastBootCount = nowBoot,
      lastMonotonicMs = nowElapsed,
      lastWallUtcMs = nowWall,
      lastVerifiedServerUtcMs = previousAnchor.lastVerifiedServerUtcMs,
    )
    return TimeReconciliationResult(
      nowElapsedMs = nowElapsed,
      nowBootCount = nowBoot,
      nowWallUtcMs = nowWall,
      deltaMs = deltaMs,
      wasReboot = wasReboot,
      wasAnomalousRegression = wasRegression,
      updatedAnchor = updated,
    )
  }

  fun advanceStateTimers(
    state: ManorGameState,
    reconciliation: TimeReconciliationResult,
    economyConfig: EconomyConfig,
  ): ManorGameState {
    val deltaMs = reconciliation.deltaMs
    val nowElapsed = reconciliation.nowElapsedMs
    val reAnchorOnly = reconciliation.wasReboot || reconciliation.wasAnomalousRegression

    // 1. Energy regeneration
    val regenIntervalMs = economyConfig.regenIntervalSec * 1_000L
    var energy = state.economy.energy
    val maxEnergy = state.economy.maxEnergy
    var regenRemainingMs = if (energy >= maxEnergy) {
      0L
    } else if (reAnchorOnly) {
      state.economy.energyRegenRemainingMs
    } else if (state.economy.energyRegenEndsElapsedMs > 0L) {
      (state.economy.energyRegenEndsElapsedMs - (nowElapsed - deltaMs)).coerceAtLeast(0L)
    } else {
      state.economy.energyRegenRemainingMs.takeIf { it > 0L } ?: regenIntervalMs
    }

    if (energy < maxEnergy && deltaMs > 0L) {
      var remainingBudget = deltaMs
      if (regenRemainingMs in 1L..remainingBudget) {
        remainingBudget -= regenRemainingMs
        energy += 1
        regenRemainingMs = if (energy < maxEnergy) regenIntervalMs else 0L
      } else if (regenRemainingMs > remainingBudget) {
        regenRemainingMs -= remainingBudget
        remainingBudget = 0L
      }
      if (energy < maxEnergy && remainingBudget >= regenIntervalMs) {
        val ticks = (remainingBudget / regenIntervalMs).toInt()
        val gained = ticks.coerceAtMost(maxEnergy - energy)
        energy += gained
        val leftover = remainingBudget - (gained.toLong() * regenIntervalMs)
        regenRemainingMs = if (energy < maxEnergy) {
          (regenIntervalMs - leftover).coerceAtLeast(1L)
        } else {
          0L
        }
      } else if (energy < maxEnergy && remainingBudget > 0L && regenRemainingMs == 0L) {
        regenRemainingMs = (regenIntervalMs - remainingBudget).coerceAtLeast(1L)
      }
    }
    val regenEndsElapsed = if (energy < maxEnergy && regenRemainingMs > 0L) {
      nowElapsed + regenRemainingMs
    } else {
      0L
    }

    // 2. Board tile timers (bubbles, generator cooldowns, appliances)
    val updatedBoard = state.board.map { tile ->
      advanceTileTimers(tile, deltaMs, nowElapsed, reAnchorOnly)
    }

    // 3. Pantry stashed appliances continue cooking monotonically
    val updatedPantryEntries = state.pantry.entries.map { entry ->
      val app = entry.applianceState
      if (app != null && app.status == ApplianceState.COOKING) {
        val prevRem = if (reAnchorOnly) {
          app.cookRemainingMs
        } else if (app.cookEndsElapsedMs > 0L) {
          (app.cookEndsElapsedMs - (nowElapsed - deltaMs)).coerceAtLeast(0L)
        } else {
          app.cookRemainingMs
        }
        val newRem = (prevRem - deltaMs).coerceAtLeast(0L)
        if (newRem == 0L) {
          entry.copy(
            applianceState = app.copy(
              status = ApplianceState.READY,
              cookRemainingMs = 0L,
              cookEndsElapsedMs = 0L,
            ),
          )
        } else {
          entry.copy(
            applianceState = app.copy(
              cookRemainingMs = newRem,
              cookEndsElapsedMs = nowElapsed + newRem,
            ),
          )
        }
      } else {
        entry
      }
    }

    // 4. Rush orders & Banquet Streak
    val updatedOrders = state.activeOrders.map { order ->
      if (order.expiresElapsedMs > 0L || order.remainingMs > 0L) {
        val prevRem = if (reAnchorOnly) {
          order.remainingMs
        } else if (order.expiresElapsedMs > 0L) {
          (order.expiresElapsedMs - (nowElapsed - deltaMs)).coerceAtLeast(0L)
        } else {
          order.remainingMs
        }
        val newRem = (prevRem - deltaMs).coerceAtLeast(0L)
        order.copy(
          remainingMs = newRem,
          expiresElapsedMs = if (newRem > 0L) nowElapsed + newRem else 0L,
        )
      } else {
        order
      }
    }

    return state.copy(
      board = updatedBoard,
      pantry = state.pantry.copy(entries = updatedPantryEntries),
      economy = state.economy.copy(
        energy = energy,
        energyRegenRemainingMs = regenRemainingMs,
        energyRegenEndsElapsedMs = regenEndsElapsed,
      ),
      activeOrders = updatedOrders,
    )
  }

  private fun advanceTileTimers(
    tile: BoardTileState,
    deltaMs: Long,
    nowElapsed: Long,
    reAnchorOnly: Boolean,
  ): BoardTileState {
    var updated = tile

    // Bubble countdown: auto-pops to coin_1 when expired
    if (updated.isBubble) {
      val prevRem = if (reAnchorOnly) {
        updated.bubbleRemainingMs
      } else if (updated.bubbleExpiresElapsedMs > 0L) {
        (updated.bubbleExpiresElapsedMs - (nowElapsed - deltaMs)).coerceAtLeast(0L)
      } else {
        updated.bubbleRemainingMs
      }
      val newRem = (prevRem - deltaMs).coerceAtLeast(0L)
      updated = if (newRem == 0L) {
        updated.copy(
          itemId = "coin_1",
          bubbleGemCost = 0,
          bubbleExpiresElapsedMs = 0L,
          bubbleRemainingMs = 0L,
        )
      } else {
        updated.copy(
          bubbleRemainingMs = newRem,
          bubbleExpiresElapsedMs = nowElapsed + newRem,
        )
      }
    }

    // Generator cooldown re-anchoring
    if (updated.genCooldownRemainingMs > 0L || updated.genCooldownEndsElapsedMs > 0L) {
      val prevRem = if (reAnchorOnly) {
        updated.genCooldownRemainingMs
      } else if (updated.genCooldownEndsElapsedMs > 0L) {
        (updated.genCooldownEndsElapsedMs - (nowElapsed - deltaMs)).coerceAtLeast(0L)
      } else {
        updated.genCooldownRemainingMs
      }
      val newRem = (prevRem - deltaMs).coerceAtLeast(0L)
      updated = updated.copy(
        genCooldownRemainingMs = newRem,
        genCooldownEndsElapsedMs = if (newRem > 0L) nowElapsed + newRem else 0L,
      )
    }

    // Appliance cooking timer
    val app = updated.appliance
    if (app != null && app.status == ApplianceState.COOKING) {
      val prevRem = if (reAnchorOnly) {
        app.cookRemainingMs
      } else if (app.cookEndsElapsedMs > 0L) {
        (app.cookEndsElapsedMs - (nowElapsed - deltaMs)).coerceAtLeast(0L)
      } else {
        app.cookRemainingMs
      }
      val newRem = (prevRem - deltaMs).coerceAtLeast(0L)
      updated = updated.copy(
        appliance = if (newRem == 0L) {
          app.copy(
            status = ApplianceState.READY,
            cookRemainingMs = 0L,
            cookEndsElapsedMs = 0L,
          )
        } else {
          app.copy(
            cookRemainingMs = newRem,
            cookEndsElapsedMs = nowElapsed + newRem,
          )
        },
      )
    }

    return updated
  }

  companion object {
    const val MAX_REBOOT_OFFLINE_MS: Long = 86_400_000L // 24 hours
  }
}
