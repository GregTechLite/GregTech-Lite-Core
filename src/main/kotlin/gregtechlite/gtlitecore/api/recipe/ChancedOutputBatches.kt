package gregtechlite.gtlitecore.api.recipe

import gregtech.api.recipes.Recipe
import gregtech.api.recipes.chance.boost.ChanceBoostFunction
import gregtech.api.recipes.chance.output.ChancedOutputList
import gregtech.api.recipes.chance.output.ChancedOutputLogic
import gregtech.api.recipes.chance.output.impl.ChancedFluidOutput
import gregtech.api.recipes.chance.output.impl.ChancedItemOutput
import gregtech.api.recipes.ingredients.GTRecipeInput
import net.minecraft.item.ItemStack
import net.minecraftforge.fluids.FluidStack

/**
 * Helpers behind the chanced output mixins: they turn `N` parallel operations into per-entry trial counts and
 * draw the produced amounts from the matching binomial distribution.
 *
 * The rule that makes this exact is that GT treats a multiplied recipe as the same recipe run `N` times: every
 * chanced entry is rolled independently `N` times, so the number of successes of an entry is
 * `Binomial(N, p)` and its produced amount is `successes * unit amount`.
 *
 * @author RainyYC
 */
object ChancedOutputBatches
{
    @JvmStatic
    fun trialsOf(entry: ChancedItemOutput): Int =
            if (entry is CountedChancedItemOutput) entry.trials else 1

    @JvmStatic
    fun trialsOf(entry: ChancedFluidOutput): Int =
            if (entry is CountedChancedFluidOutput) entry.trials else 1

    /** Whether this list already carries trial counts, i.e. it was produced by a parallel multiplication. */
    @JvmStatic
    fun isCounted(list: ChancedOutputList<ItemStack, ChancedItemOutput>): Boolean
    {
        if (list.chancedOutputLogic !== ChancedOutputLogic.OR) return false
        for (entry in list.chancedEntries) if (trialsOf(entry) > 1) return true
        return false
    }

    @JvmStatic
    fun isCountedFluids(list: ChancedOutputList<FluidStack, ChancedFluidOutput>): Boolean
    {
        if (list.chancedOutputLogic !== ChancedOutputLogic.OR) return false
        for (entry in list.chancedEntries) if (trialsOf(entry) > 1) return true
        return false
    }

    /** Entries of [recipe], with their trial counts multiplied by [operations]. */
    @JvmStatic
    fun itemEntries(recipe: Recipe, operations: Int): List<ChancedItemOutput> =
            recipe.chancedOutputs.chancedEntries.map { entry ->
                CountedChancedItemOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost,
                        ChancedOutputSampler.saturatedCount(trialsOf(entry), operations))
            }

    @JvmStatic
    fun fluidEntries(recipe: Recipe, operations: Int): List<ChancedFluidOutput> =
            recipe.chancedFluidOutputs.chancedEntries.map { entry ->
                CountedChancedFluidOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost,
                        ChancedOutputSampler.saturatedCount(trialsOf(entry), operations))
            }

    /**
     * Rolls every counted item entry once, replacing the per-operation expansion. Returns plain entries whose
     * ingredient carries the produced amount, so GT keeps merging and inserting them itself.
     */
    @JvmStatic
    fun rollCountedItems(list: ChancedOutputList<ItemStack, ChancedItemOutput>, boostFunction: ChanceBoostFunction,
                         baseTier: Int, machineTier: Int): List<ChancedItemOutput>?
    {
        val entries = list.chancedEntries
        val outputs = ArrayList<ChancedItemOutput>(entries.size)
        for (entry in entries)
        {
            val trials = trialsOf(entry)
            if (trials <= 0) continue
            val chance = ChancedOutputLogic.getChance(entry, boostFunction, baseTier, machineTier)
            val successes = if (trials == 1)
            {
                if (ChancedOutputSampler.singleSuccess(chance)) 1 else 0
            }
            else
            {
                ChancedOutputSampler.binomialSuccesses(trials, chance)
            }
            if (successes <= 0) continue

            val stack = entry.ingredient.copy()
            stack.count = ChancedOutputSampler.saturatedCount(stack.count, successes)
            outputs.add(ChancedItemOutput(stack, entry.chance, entry.chanceBoost))
        }
        return outputs.ifEmpty { null }
    }

    /**
     * Fluid counterpart of [rollCountedItems]. Amounts are aggregated per fluid identity first, because GT's
     * merge adds `int` amounts and would overflow on two saturated entries of the same fluid.
     */
    @JvmStatic
    fun rollCountedFluids(list: ChancedOutputList<FluidStack, ChancedFluidOutput>,
                          boostFunction: ChanceBoostFunction, baseTier: Int, machineTier: Int):
            List<ChancedFluidOutput>?
    {
        val entries = list.chancedEntries
        val outputs = ArrayList<ChancedFluidOutput>(entries.size)
        val aggregated = ArrayList<FluidStack>(entries.size)
        for (entry in entries)
        {
            val trials = trialsOf(entry)
            if (trials <= 0) continue
            val chance = ChancedOutputLogic.getChance(entry, boostFunction, baseTier, machineTier)
            val successes = if (trials == 1)
            {
                if (ChancedOutputSampler.singleSuccess(chance)) 1 else 0
            }
            else
            {
                ChancedOutputSampler.binomialSuccesses(trials, chance)
            }
            if (successes <= 0) continue

            val amount = ChancedOutputSampler.saturatedAmount(entry.ingredient.amount, successes)
            val existing = aggregated.firstOrNull { it.fluid === entry.ingredient.fluid }
            if (existing == null)
            {
                aggregated.add(entry.ingredient.copy().also { it.amount = amount })
            }
            else
            {
                existing.amount = (existing.amount.toLong() + amount.toLong())
                        .coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
            }
        }
        for (stack in aggregated) outputs.add(ChancedFluidOutput(stack, 0, 0))
        return outputs.ifEmpty { null }
    }

    /** Worst case amount of a counted item entry, used by the maximum output views. */
    @JvmStatic
    fun maxItemOutput(entry: ChancedItemOutput): ItemStack =
            entry.ingredient.copy().also {
                it.count = ChancedOutputSampler.saturatedCount(it.count, trialsOf(entry))
            }

    @JvmStatic
    fun maxFluidOutput(entry: ChancedFluidOutput): FluidStack =
            entry.ingredient.copy().also {
                it.amount = ChancedOutputSampler.saturatedAmount(it.amount, trialsOf(entry))
            }

    /** Whether every amount `recipe` produces, multiplied by [operations], is still representable. */
    @JvmStatic
    fun productsFit(recipe: Recipe, operations: Int): Boolean
    {
        val limit = Int.MAX_VALUE.toLong() / operations
        for (input in recipe.inputs) if (!input.isNonConsumable && input.amount.toLong() > limit) return false
        for (input in recipe.fluidInputs) if (!input.isNonConsumable && input.amount.toLong() > limit) return false
        for (stack in recipe.outputs) if (stack.count.toLong() > limit) return false
        for (stack in recipe.fluidOutputs) if (stack.amount.toLong() > limit) return false
        return true
    }

    /** Saturated `count * operations` for item counts and fluid amounts. */
    @JvmStatic
    fun saturated(count: Int, operations: Int): Int = ChancedOutputSampler.saturatedCount(count, operations)

    /**
     * Appends [recipe] to the given collections like GT does for a multiplication, but keeps every amount
     * within an `int` instead of overflowing into a negative number.
     */
    @JvmStatic
    fun appendSaturated(newRecipeInputs: MutableList<GTRecipeInput>, newFluidInputs: MutableList<GTRecipeInput>,
                        outputItems: MutableList<ItemStack>, outputFluids: MutableList<FluidStack>,
                        recipe: Recipe, operations: Int)
    {
        for (input in recipe.inputs)
        {
            newRecipeInputs.add(if (input.isNonConsumable) input
            else input.copyWithAmount(saturated(input.amount, operations)))
        }
        for (input in recipe.fluidInputs)
        {
            newFluidInputs.add(if (input.isNonConsumable) input
            else input.copyWithAmount(saturated(input.amount, operations)))
        }
        for (stack in recipe.outputs)
        {
            outputItems.add(stack.copy().also { it.count = saturated(it.count, operations) })
        }
        for (stack in recipe.fluidOutputs)
        {
            outputFluids.add(stack.copy().also { it.amount = saturated(it.amount, operations) })
        }
    }
}
