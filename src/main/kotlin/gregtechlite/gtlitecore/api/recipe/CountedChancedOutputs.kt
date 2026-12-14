package gregtechlite.gtlitecore.api.recipe

import gregtech.api.recipes.chance.output.impl.ChancedFluidOutput
import gregtech.api.recipes.chance.output.impl.ChancedItemOutput
import net.minecraft.item.ItemStack
import net.minecraftforge.fluids.FluidStack

/**
 * A chanced entry that stands for `trials` independent rolls of the same chance instead of one roll.
 * <p>
 * GT multiplies chanced outputs by adding one entry per parallel operation. Keeping the amount of operations on
 * the entry instead makes the multiplied recipe independent of the parallel count: the amount of successes is
 * drawn once when the recipe result is computed, see [ChancedOutputBatches].
 *
 * @author RainyYC
 */
class CountedChancedItemOutput(unit: ItemStack, chance: Int, chanceBoost: Int, val trials: Int) :
        ChancedItemOutput(unit, chance, chanceBoost)
{
    init
    {
        require(trials > 0) { "Chanced output trials must be positive, got $trials" }
    }

    override fun copy(): ChancedItemOutput =
            CountedChancedItemOutput(ingredient.copy(), chance, chanceBoost, trials)
}

/** Fluid counterpart of [CountedChancedItemOutput]. */
class CountedChancedFluidOutput(unit: FluidStack, chance: Int, chanceBoost: Int, val trials: Int) :
        ChancedFluidOutput(unit, chance, chanceBoost)
{
    init
    {
        require(trials > 0) { "Chanced output trials must be positive, got $trials" }
    }

    override fun copy(): ChancedFluidOutput =
            CountedChancedFluidOutput(ingredient.copy(), chance, chanceBoost, trials)
}
