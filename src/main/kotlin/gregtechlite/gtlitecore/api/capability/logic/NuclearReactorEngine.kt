package gregtechlite.gtlitecore.api.capability.logic

import gregtechlite.gtlitecore.api.recipe.frontend.NuclearFuelStats
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow

object NuclearReactorEngine
{
    internal const val EPS = 1.0e-9

    fun step(data: NuclearReactorData,
             state: NuclearReactorState,
             initialFuel: NuclearReactorFuelCache?,
             candidateFuel: NuclearReactorFuelCache?,
             coolant: NuclearReactorCoolantCache?,
             canLoad: Boolean): NuclearReactorCycleResult
    {
        require(data.coreHeatCapacity > 0.0) { "Core heat capacity must be positive" }
        require(data.parallelLimit >= 1) { "Parallel limit must be at least 1" }
        require(data.safetyTemperature > data.baseTemperature) { "Safety temperature must be above the base temperature" }
        require(data.targetTemperature > data.baseTemperature) { "Target temperature must be above the base temperature" }
        require(data.targetTemperature < data.safetyTemperature) { "Target temperature must be below the safety temperature" }

        val tempBefore = data.baseTemperature + state.coreHeat / data.coreHeatCapacity
        if (state.meltdown || tempBefore >= data.meltTemperature)
        {
            val meltdownNow = !state.meltdown
            val resultState = if (meltdownNow) state.copy(meltdown = true) else state
            val source = if (state.batch != null) NuclearReactorBatchSource.CURRENT else NuclearReactorBatchSource.NONE
            return NuclearReactorCycleResult(resultState, source, 0, 0, 0, 0,
                                             NuclearReactorCycleContext(tempBefore, tempBefore, 1.0, 1.0, 0.0, 0.0, 0.0,
                                                                        0.0, 0.0, 0.0, 0.0, 0, 0.0, 0.0, 0.0, 0.0, 0.0,
                                                                        0.0, 0.0, 0.0, 0.0, 0.0, 0.0, false, false,
                                                                        tempBefore >= data.safetyTemperature,
                                                                        tempBefore >= data.safetyTemperature,
                                                                        0.0, 0.0, 0.0, false, false,
                                                                        state.batch?.rods ?: 0,
                                                                        0, 0, 0, 0, 0.0, meltdownNow))
        }

        val currentInputBatch = state.batch?.takeIf { it.rods > 0 && it.remainingEnergy > EPS }
        val hasCurrentInput = currentInputBatch != null
        val mayLoad = canLoad && coolant != null && coolant.availableAmouunt > 0

        val initialSupply = if (!hasCurrentInput && mayLoad)
            initialFuel?.takeIf { it.availableRods > 0 }
        else
            null
        val initialRods = if (initialSupply != null)
            minOf(data.parallelLimit, initialSupply.availableRods).coerceAtLeast(0)
        else
            0
        val initialLoaded = initialRods > 0
        val initialStats = initialSupply?.stats

        val candidateRods: Int
        val candidateStats: NuclearFuelStats?
        if (hasCurrentInput && mayLoad && candidateFuel != null)
        {
            candidateRods = minOf(data.parallelLimit, candidateFuel.availableRods).coerceAtLeast(0)
            candidateStats = candidateFuel.stats
        }
        else
        {
            candidateRods = 0
            candidateStats = null
        }

        val curRods = if (initialLoaded) initialRods else currentInputBatch?.rods ?: 0
        val curExists = curRods > 0
        val curEnergy = if (initialLoaded)
            initialRods * (initialStats?.totalEnergy ?: 0.0)
        else
            currentInputBatch?.remainingEnergy ?: 0.0
        val curBatchTotal = if (initialLoaded)
            curEnergy
        else
            currentInputBatch?.totalEnergy ?: 0.0
        val curInnate = if (initialLoaded)
            initialRods * (initialStats?.innateRelease ?: 0.0)
        else
            currentInputBatch?.innateRelease ?: 0.0
        val curExchange = if (initialLoaded)
            initialRods * (initialStats?.exchangeCapacity ?: 0.0)
        else
            currentInputBatch?.exchangeCapacity ?: 0.0
        val curLoss = if (initialLoaded)
            initialStats?.lossCoefficient ?: 1.0
        else
            currentInputBatch?.lossCoefficient ?: 1.0

        val candStats = candidateStats
        val candEnergy = if (candStats != null) candidateRods * candStats.totalEnergy else 0.0
        val candInnate = if (candStats != null) candidateRods * candStats.innateRelease else 0.0
        val candExchange = if (candStats != null) candidateRods * candStats.exchangeCapacity else 0.0
        val candLoss = candStats?.lossCoefficient ?: 1.0

        val deltaCore = (tempBefore - data.baseTemperature).coerceAtLeast(0.0)
        val lossMultiplier = curLoss.pow(deltaCore / 100.0)
        val candidateLossMultiplier = candLoss.pow(deltaCore / 100.0)

        val curMaxHeat = if (curExists) curEnergy / lossMultiplier else 0.0
        val candMaxHeat = if (candidateRods > 0) candEnergy / candidateLossMultiplier else 0.0
        val maxReleasable = curMaxHeat + candMaxHeat

        val passiveRaw = data.coreHeatCapacity * deltaCore * data.passiveCoolingCoefficient
        val passive = if (tempBefore > data.baseTemperature)
            minOf(passiveRaw.coerceAtLeast(0.0), state.coreHeat * 0.1)
        else
            0.0

        val modeForm = coolant?.let {
            if (data.outputMode == NuclearReactorOutputMode.OVERHEAT) it.coolant.overheat else it.coolant.supercritical
        }
        val coolantConductivity = coolant?.coolant?.conductivity ?: 0.0
        val criticalTemperature = if (modeForm != null)
            modeForm.temperature + modeForm.energyDensity / coolantConductivity
        else
            0.0
        val exchangeTempDifference: Double
        val exchangePotential: Double
        val exchangeVolume: Int
        val exchangeHeat: Double
        if (modeForm != null)
        {
            val rawDelta = tempBefore - modeForm.temperature
            exchangeTempDifference = if (rawDelta > 0.0)
                minOf(rawDelta, modeForm.energyDensity / coolantConductivity)
            else
                0.0
            exchangePotential = curExchange * exchangeTempDifference * coolantConductivity
            val volumeFloor = if (modeForm.energyDensity > 0.0)
                floor(exchangePotential / modeForm.energyDensity).coerceAtLeast(0.0)
            else
                0.0
            val volumeLimit = minOf(coolant.availableAmouunt.toDouble(), coolant.outputCapacity.toDouble())
                .coerceAtLeast(0.0)
            exchangeVolume = minOf(volumeFloor, volumeLimit).toInt()
            exchangeHeat = exchangeVolume * modeForm.energyDensity
        }
        else
        {
            exchangeTempDifference = 0.0
            exchangePotential = 0.0
            exchangeVolume = 0
            exchangeHeat = 0.0
        }

        val belowSafety = tempBefore < data.safetyTemperature
        val naturalExponent = (deltaCore * data.naturalExponent /
                               (data.targetTemperature - data.baseTemperature)).coerceAtMost(600.0)
        val natural = if (curInnate > 0.0)
            curInnate * exp(naturalExponent)
        else
            0.0
        val rawHyperbolic = if (curInnate > 0.0 && belowSafety)
            natural * ((data.safetyTemperature - data.targetTemperature) /
                       (data.safetyTemperature - tempBefore).coerceAtLeast(1.0e-9))
                .pow(data.hyperbolaPower)
        else
            0.0
        val hyperbolic = if (rawHyperbolic.isFinite()) rawHyperbolic else Double.MAX_VALUE
        val regulation = if (belowSafety) natural - hyperbolic else 0.0
        val emergencyBefore = !belowSafety

        val releaseBefore = if (emergencyBefore)
            minOf(maxReleasable, curInnate)
        else
            minOf(maxReleasable, maxOf(curInnate, regulation + passive + exchangeHeat))
        val consumption = minOf(state.coreHeat, passive + exchangeHeat)
        val netBefore = releaseBefore - consumption
        val targetHeat = (data.targetTemperature - data.baseTemperature) * data.coreHeatCapacity
        val targetGap = targetHeat - state.coreHeat

        val wantsClamp = !emergencyBefore &&
                         ((tempBefore < data.targetTemperature && netBefore > targetGap) ||
                          (tempBefore > data.targetTemperature && netBefore < targetGap))
        val release: Double
        val netHeat: Double
        val targetClamped: Boolean
        val targetLimited: Boolean
        if (wantsClamp)
        {
            val desiredRelease = targetGap + consumption
            val minRelease = minOf(maxReleasable, curInnate)
            val candidateRelease = minOf(maxReleasable, maxOf(minRelease, desiredRelease))
            val candidateNet = candidateRelease - consumption
            targetClamped = true
            targetLimited = abs(candidateNet - targetGap) > maxOf(1.0e-6, abs(targetGap) * 1.0e-9)
            release = candidateRelease
            netHeat = candidateNet
        }
        else
        {
            release = releaseBefore
            netHeat = netBefore
            targetClamped = false
            targetLimited = false
        }

        val depletionTol = maxOf(EPS, curMaxHeat * 1.0e-12)
        val replacementLoaded = hasCurrentInput && candidateRods > 0 && release >= curMaxHeat - depletionTol

        val burnCurrent = when
        {
            !curExists -> 0.0
            replacementLoaded -> curEnergy
            else -> minOf(curEnergy, release * lossMultiplier)
        }
        val candidateHeat = if (replacementLoaded) (release - curMaxHeat).coerceAtLeast(0.0) else 0.0
        val burnCandidate = if (replacementLoaded) minOf(candEnergy, candidateHeat * candidateLossMultiplier) else 0.0
        val fuelBurn = burnCurrent + burnCandidate

        val curDepleted = curExists && burnCurrent >= curEnergy - maxOf(EPS, curEnergy * 1.0e-12)
        val candLeftRaw = if (replacementLoaded) (candEnergy - burnCandidate).coerceAtLeast(0.0) else 0.0
        val candExhausted = replacementLoaded && candLeftRaw <= maxOf(1.0e-6, candEnergy * 1.0e-12)
        val afterHasBatch = if (replacementLoaded) !candExhausted else curExists && !curDepleted

        val fuelLeft = when
        {
            replacementLoaded -> if (candExhausted) 0.0 else candLeftRaw
            curExists && !curDepleted -> (curEnergy - burnCurrent).coerceAtLeast(0.0)
            else -> 0.0
        }
        val rodsAfter = if (!afterHasBatch) 0 else if (replacementLoaded) candidateRods else curRods
        val batchTotalAfter = when
        {
            !afterHasBatch -> 0.0
            replacementLoaded -> candEnergy
            initialLoaded -> curBatchTotal
            else -> currentInputBatch?.totalEnergy ?: 0.0
        }
        val batchInnateAfter = when
        {
            !afterHasBatch -> 0.0
            replacementLoaded -> candInnate
            initialLoaded -> curInnate
            else -> currentInputBatch?.innateRelease ?: 0.0
        }
        val batchExchangeAfter = when
        {
            !afterHasBatch -> 0.0
            replacementLoaded -> candExchange
            initialLoaded -> curExchange
            else -> currentInputBatch?.exchangeCapacity ?: 0.0
        }
        val batchLossAfter = when
        {
            !afterHasBatch -> 1.0
            replacementLoaded -> candLoss
            initialLoaded -> curLoss
            else -> currentInputBatch?.lossCoefficient ?: 1.0
        }

        val batchAfter = if (afterHasBatch)
            NuclearReactorBatch(
                rods = rodsAfter,
                totalEnergy = batchTotalAfter,
                remainingEnergy = fuelLeft,
                innateRelease = batchInnateAfter,
                exchangeCapacity = batchExchangeAfter,
                lossCoefficient = batchLossAfter
            )
        else
            null

        val batchSourceAfter = when
        {
            !afterHasBatch -> NuclearReactorBatchSource.NONE
            replacementLoaded -> NuclearReactorBatchSource.CANDIDATE
            initialLoaded -> NuclearReactorBatchSource.INITIAL
            else -> NuclearReactorBatchSource.CURRENT
        }

        val depletedRods = (if (curDepleted) curRods else 0) + (if (candExhausted) candidateRods else 0)
        val fuelRodsConsumed = initialRods + (if (replacementLoaded) candidateRods else 0)
        val newHeat = (state.coreHeat + netHeat).coerceAtLeast(0.0)
        val newTemp = data.baseTemperature + newHeat / data.coreHeatCapacity
        val meltdownNow = newTemp >= data.meltTemperature

        val newState = NuclearReactorState(newHeat, batchAfter, state.meltdown || meltdownNow)

        return NuclearReactorCycleResult(newState, batchSourceAfter, fuelRodsConsumed, depletedRods, exchangeVolume,
                                         exchangeVolume, NuclearReactorCycleContext(tempBefore, newTemp, lossMultiplier,
                                                                                    candidateLossMultiplier, curMaxHeat,
                                                                                    candMaxHeat, maxReleasable, passive,
                                                                                    modeForm?.temperature ?: 0.0,
                                                                                    exchangeTempDifference,
                                                                                    exchangePotential, exchangeVolume,
                                                                                    exchangeHeat, curInnate, natural,
                                                                                    hyperbolic, regulation,
                                                                                    releaseBefore, release, consumption,
                                                                                    netHeat, targetHeat, targetGap,
                                                                                    targetClamped, targetLimited,
                                                                                    emergencyBefore,
                                                                                    newTemp >= data.safetyTemperature,
                                                                                    fuelBurn, burnCurrent,
                                                                                    burnCandidate, initialLoaded,
                                                                                    replacementLoaded, curRods,
                                                                                    candidateRods, initialRods,
                                                                                    fuelRodsConsumed, depletedRods,
                                                                                    criticalTemperature, meltdownNow))
    }
}
