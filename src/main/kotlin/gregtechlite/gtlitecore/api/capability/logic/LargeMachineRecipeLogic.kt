package gregtechlite.gtlitecore.api.capability.logic

import gregtech.api.GTValues.UV
import gregtech.api.GTValues.V
import gregtech.api.capability.IHeatingCoil
import gregtech.api.capability.impl.HeatingCoilRecipeLogic
import gregtech.api.capability.impl.MultiblockRecipeLogic
import gregtech.api.recipes.logic.OCParams
import gregtech.api.recipes.logic.OCResult
import gregtech.api.recipes.logic.OverclockingLogic.PERFECT_DURATION_FACTOR
import gregtech.api.recipes.logic.OverclockingLogic.STD_DURATION_FACTOR
import gregtech.api.recipes.logic.OverclockingLogic.heatingCoilNonSubTickOC
import gregtech.api.recipes.logic.OverclockingLogic.standardOC
import gregtech.api.recipes.properties.RecipePropertyStorage
import gregtech.api.recipes.properties.impl.TemperatureProperty
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * @param overclockMode The overclocking mode of the machine.
 * @param eutMultiplier The eut multiplier applied after overclocking, e.g. `0.75` for a 25% discount.
 * @param parallelBase  The parallel count granted per tier level above `starterTier`.
 * @param parallelTiers The tier which will grant [parallelBase], several component tiers will use minimum one.
 * @param durationBonus The additional duration reduction per tier level, e.g. `3.75` for +375% per tier.
 * @param durationTiers The tier which will grant [durationBonus], several component tiers will use minimum one.
 */
data class LargeMachineEfficiency(val overclockMode: OverclockMode = OverclockMode.STANDARD,
                                  val eutMultiplier: Double = 1.0,
                                  val parallelBase: Int = 1,
                                  val parallelTiers: Set<UpgradeMode> = emptySet(),
                                  val durationBonus: Double = 0.0,
                                  val durationTiers: Set<UpgradeMode> = emptySet())

interface LargeMachineEfficiencyProvider
{
    val machine: LargeMachineMultiblockController
    val efficiency: LargeMachineEfficiency

    fun structuralParallelLimit(): Int
        = efficiency.parallelBase * (tierLevel(efficiency.parallelTiers) + 1)

    fun tierLevel(tiers: Set<UpgradeMode>): Int
    {
        if (tiers.isEmpty())
            return 0
        return tiers.minOf { tier ->
            if (tier == UpgradeMode.VOLTAGE_TIER) machine.voltageTierLevel
            else machine.componentTierLevel(tier)
        }
    }

    fun durationReductionPercent(): Int
    {
        val level = tierLevel(efficiency.durationTiers)
        if (level <= 0 || efficiency.durationBonus <= 0.0)
            return 0
        val divisor = 1.0 + efficiency.durationBonus * level
        return ((1.0 - 1.0 / divisor) * 100.0).roundToInt().coerceIn(0, 100)
    }

    fun energyReductionPercent(): Int
    {
        if (efficiency.eutMultiplier >= 1.0)
            return 0
        return ((1.0 - efficiency.eutMultiplier) * 100.0).roundToInt().coerceIn(0, 100)
    }
}

open class LargeMachineRecipeLogic(override val machine: LargeMachineMultiblockController,
                                   override val efficiency: LargeMachineEfficiency = LargeMachineEfficiency())
    : MultiblockRecipeLogic(machine), LargeMachineEfficiencyProvider
{
    companion object
    {
        fun overclockingDurationFactor(mode: OverclockMode, maxVoltage: Long): Double = when (mode)
        {
            OverclockMode.STANDARD       -> STD_DURATION_FACTOR
            OverclockMode.PERFECT        -> PERFECT_DURATION_FACTOR
            OverclockMode.PERFECT_AFTER  -> if (maxVoltage >= V[UV]) PERFECT_DURATION_FACTOR else STD_DURATION_FACTOR
            OverclockMode.PERFECT_DOUBLE -> PERFECT_DURATION_FACTOR / 2
        }
    }

    override fun getOverclockingDurationFactor(): Double
        = overclockingDurationFactor(efficiency.overclockMode, maxVoltage)

    override fun runOverclockingLogic(ocParams: OCParams,
                                      ocResult: OCResult,
                                      propertyStorage: RecipePropertyStorage,
                                      maxVoltage: Long)
    {
        if (machine.isSubTickOverclockingEnabled)
        {
            super.runOverclockingLogic(ocParams, ocResult, propertyStorage, maxVoltage)
            return
        }
        standardOC(ocParams, ocResult, maxVoltage, getOverclockingDurationFactor(), getOverclockingVoltageFactor())
    }

    override fun modifyOverclockPost(ocResult: OCResult, storage: RecipePropertyStorage)
    {
        super.modifyOverclockPost(ocResult, storage)
        if (efficiency.eutMultiplier != 1.0)
            ocResult.setEut(max(1, (ocResult.eut() * efficiency.eutMultiplier).toLong()))

        val level = tierLevel(efficiency.durationTiers)
        if (level > 0 && efficiency.durationBonus > 0.0)
            ocResult.setDuration(max(1, (ocResult.duration() / (1.0 + efficiency.durationBonus * level)).toInt()))
    }

    override fun getParallelLimit(): Int
    {
        if (!machine.isStructureFormed)
            return 1
        return machine.limitParallel(structuralParallelLimit())
    }
}

open class LargeMachineHeatingCoilRecipeLogic(override val machine: LargeMachineMultiblockController,
                                              override val efficiency: LargeMachineEfficiency)
    : HeatingCoilRecipeLogic(machine), LargeMachineEfficiencyProvider
{
    override fun getOverclockingDurationFactor(): Double
        = LargeMachineRecipeLogic.overclockingDurationFactor(efficiency.overclockMode, maxVoltage)

    override fun runOverclockingLogic(ocParams: OCParams,
                                      ocResult: OCResult,
                                      propertyStorage: RecipePropertyStorage,
                                      maxVoltage: Long)
    {
        if (machine.isSubTickOverclockingEnabled)
        {
            super.runOverclockingLogic(ocParams, ocResult, propertyStorage, maxVoltage)
            return
        }
        heatingCoilNonSubTickOC(ocParams, ocResult, maxVoltage, (machine as IHeatingCoil).currentTemperature,
            propertyStorage.get(TemperatureProperty.getInstance(), 0) ?: 0)
    }

    override fun modifyOverclockPost(ocResult: OCResult, storage: RecipePropertyStorage)
    {
        super.modifyOverclockPost(ocResult, storage)

        if (efficiency.eutMultiplier != 1.0)
            ocResult.setEut(max(1, (ocResult.eut() * efficiency.eutMultiplier).toLong()))

        val level = tierLevel(efficiency.durationTiers)
        if (level > 0 && efficiency.durationBonus > 0.0)
            ocResult.setDuration(max(1, (ocResult.duration() / (1.0 + efficiency.durationBonus * level)).toInt()))
    }

    override fun getParallelLimit(): Int
    {
        if (!machine.isStructureFormed)
            return 1
        return machine.limitParallel(structuralParallelLimit())
    }
}
