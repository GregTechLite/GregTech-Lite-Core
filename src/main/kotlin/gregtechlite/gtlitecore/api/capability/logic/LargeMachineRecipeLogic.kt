package gregtechlite.gtlitecore.api.capability.logic

import gregtech.api.GTValues.UV
import gregtech.api.GTValues.V
import gregtech.api.capability.impl.HeatingCoilRecipeLogic
import gregtech.api.capability.impl.MultiblockRecipeLogic
import gregtech.api.recipes.logic.OCResult
import gregtech.api.recipes.logic.OverclockingLogic.PERFECT_DURATION_FACTOR
import gregtech.api.recipes.logic.OverclockingLogic.STD_DURATION_FACTOR
import gregtech.api.recipes.properties.RecipePropertyStorage
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import kotlin.math.max

/**
 * @param overclockMode The overclocking mode of the machine.
 * @param eutMultiplier The eut multiplier applied after overclocking, e.g. `0.75` for a 25% discount.
 * @param parallelBase  The additional parallel count granted per tick level above `starterTier`.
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

open class LargeMachineRecipeLogic(protected val machine: LargeMachineMultiblockController,
                                   protected val efficiency: LargeMachineEfficiency = LargeMachineEfficiency()) : MultiblockRecipeLogic(machine)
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
        return efficiency.parallelBase * (tierLevel(efficiency.parallelTiers) + 1)
    }

    protected fun tierLevel(tiers: Set<UpgradeMode>): Int
    {
        if (tiers.isEmpty())
            return 0
        return tiers.minOf { tier ->
            if (tier == UpgradeMode.VOLTAGE_TIER)
                return@minOf machine.voltageTierLevel
            else
                return@minOf machine.componentTierLevel(tier)
        }
    }
}

open class LargeMachineHeatingCoilRecipeLogic(protected val machine: LargeMachineMultiblockController,
                                              protected val efficiency: LargeMachineEfficiency) : HeatingCoilRecipeLogic(machine)
{

    override fun getOverclockingDurationFactor(): Double
        = LargeMachineRecipeLogic.overclockingDurationFactor(efficiency.overclockMode, maxVoltage)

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
        return efficiency.parallelBase * (tierLevel(efficiency.parallelTiers) + 1)
    }

    protected fun tierLevel(tiers: Set<UpgradeMode>): Int
    {
        if (tiers.isEmpty())
            return 0
        return tiers.minOf { tier ->
            if (tier == UpgradeMode.VOLTAGE_TIER)
                return@minOf machine.voltageTierLevel
            else
                return@minOf machine.componentTierLevel(tier)
        }
    }
}