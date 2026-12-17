package gregtechlite.gtlitecore.api.recipe

import gregtech.api.GTValues.RNG
import gregtech.api.recipes.Recipe
import gregtech.api.recipes.chance.boost.ChanceBoostFunction
import gregtech.api.recipes.chance.output.ChancedOutputList
import gregtech.api.recipes.chance.output.ChancedOutputLogic
import gregtech.api.recipes.chance.output.impl.ChancedFluidOutput
import gregtech.api.recipes.chance.output.impl.ChancedItemOutput
import gregtech.api.recipes.ingredients.GTRecipeInput
import net.minecraft.item.ItemStack
import net.minecraftforge.fluids.Fluid
import net.minecraftforge.fluids.FluidStack
import org.apache.commons.lang3.tuple.Pair
import kotlin.math.min
import kotlin.math.pow

// Any per-key amount at or above this value is treated as already overflowing an int.
private const val COUNT_CAP: Long = Int.MAX_VALUE.toLong() + 1

private fun countedAdd(current: Long, addition: Long): Long
    = if (addition >= COUNT_CAP - current) COUNT_CAP else current + addition

/**
 * Helpers behind the chanced output mixins.
 *
 * They turn `N` parallel operations into per-entry trial counts and
 * draw the produced amounts from the matching distribution, so a multiplied
 * recipe never materializes one entry per operation.
 *
 * `OR` draws the successes of every entry from `Binomial(N, p)`.
 * `AND` and `XOR` are evaluated analytically in their `N`-fold form instead of
 * rolling the expanded entries, which keeps their meaning (`AND`: everything or
 * nothing; `XOR`: the first entry that succeeds wins) at `O(entries)` cost.
 *
 * @author RainyYC
 */
object ChancedOutputBatches
{
    /**
     * Largest faithful expansion of a counted source that cannot be batched,
     * so one multiplication can never materialize more than a few hundred
     * kilobytes of entries.
     *
     * Real recipes carry a handful of chanced outputs, so ordinary play never
     * reaches it; it only refuses the combination of a huge parallel count and
     * a pipeline that cannot be expressed as trial counts.
     */
    const val EXPANSION_BUDGET = 4096

    /**
     * Representational limit of the sampler (its trial parameter is an int),
     * not a tunable policy value.
     */
    private const val MAX_TRIALS = Int.MAX_VALUE

    @JvmStatic
    fun trialsOf(entry: ChancedItemOutput): Int
        = if (entry is CountedChancedItemOutput) entry.trials else 1

    @JvmStatic
    fun trialsOf(entry: ChancedFluidOutput): Int
        = if (entry is CountedChancedFluidOutput) entry.trials else 1

    /**
     * Whether this list already carries trial counts, i.e. it was produced
     * by a parallel multiplication.
     */
    @JvmStatic
    fun isCounted(list: ChancedOutputList<ItemStack, ChancedItemOutput>): Boolean
    {
        for (entry in list.chancedEntries)
            if (trialsOf(entry) > 1)
                return true
        return false
    }

    @JvmStatic
    fun isCountedFluids(list: ChancedOutputList<FluidStack, ChancedFluidOutput>): Boolean
    {
        for (entry in list.chancedEntries)
            if (trialsOf(entry) > 1)
                return true
        return false
    }

    /**
     * Number of operations that can be appended before any amount or
     * trial product stops being representable, so the caller can reduce
     * the parallel count instead of overflowing.
     *
     * One operation is admitted whenever it still fits; only a recipe
     * that cannot even run once without wrapping is refused.
     */
    @JvmStatic
    @JvmOverloads
    fun safeOperations(recipe: Recipe,
                       requested: Int,
                       boostFunction: ChanceBoostFunction? = null,
                       existingItems: List<ItemStack> = emptyList(),
                       existingFluids: List<FluidStack> = emptyList(),
                       existingLogicalTrials: Int = 0): Int
    {
        if (requested <= 0)
            return 0

        // GT multiplies each consumable input on its own, so the exact
        // bound is per input, not an all-input sum.
        var maxConsumedInput = 0L
        for (input in recipe.inputs)
        {
            if (!input.isNonConsumable)
                maxConsumedInput = maxOf(maxConsumedInput, input.amount.toLong())
        }
        for (input in recipe.fluidInputs)
        {
            if (!input.isNonConsumable)
                maxConsumedInput = maxOf(maxConsumedInput, input.amount.toLong())
        }
        val itemOutputLogic = recipe.chancedOutputs.chancedOutputLogic
        val fluidOutputLogic = recipe.chancedFluidOutputs.chancedOutputLogic

        // fast path: prove in divisions that the whole request fits,
        // and allocate nothing while doing it
        var existingTotal = 0L
        for (stack in existingItems)
            existingTotal += stack.count
        for (stack in existingFluids)
            existingTotal += stack.amount
        if (existingTotal > Int.MAX_VALUE.toLong() + 1)
            existingTotal = Int.MAX_VALUE.toLong() + 1
        val freeOutput = Int.MAX_VALUE.toLong() - existingTotal

        var perOperationOutput = 0L
        for (stack in recipe.outputs)
            perOperationOutput += stack.count
        for (stack in recipe.fluidOutputs)
            perOperationOutput += stack.amount
        for (entry in recipe.chancedOutputs.chancedEntries)
        {
            perOperationOutput += entry.ingredient.count.toLong() * outputTrials(itemOutputLogic, trialsOf(entry))
            if (perOperationOutput > Int.MAX_VALUE.toLong() + 1)
            {
                perOperationOutput = Int.MAX_VALUE.toLong() + 1
                break
            }
        }
        for (entry in recipe.chancedFluidOutputs.chancedEntries)
        {
            perOperationOutput += entry.ingredient.amount.toLong() * outputTrials(fluidOutputLogic, trialsOf(entry))
            if (perOperationOutput > Int.MAX_VALUE.toLong() + 1)
            {
                perOperationOutput = Int.MAX_VALUE.toLong() + 1
                break
            }
        }
        var fastPathMaxTrials = 0
        for (entry in recipe.chancedOutputs.chancedEntries)
        {
            fastPathMaxTrials = maxOf(fastPathMaxTrials, trialsOf(entry))
        }
        for (entry in recipe.chancedFluidOutputs.chancedEntries)
        {
            fastPathMaxTrials = maxOf(fastPathMaxTrials, trialsOf(entry))
        }

        if (withinInt(requested, perOperationOutput, freeOutput)
                && withinInt(requested, maxConsumedInput, Int.MAX_VALUE.toLong())
                && (fastPathMaxTrials == 0 || requested <= MAX_TRIALS / fastPathMaxTrials)
                && isBatchable(recipe) && (boostFunction == null || isKnownBoost(boostFunction)))
        {
            return requested
        }

        // logical entries: a counted entry costs as many
        // expanded positions as it has trials
        var logicalEntries = 0L
        for (entry in recipe.chancedOutputs.chancedEntries) logicalEntries += trialsOf(entry)
        for (entry in recipe.chancedFluidOutputs.chancedEntries) logicalEntries += trialsOf(entry)

        var safe = requested
        // the fallback expands entries only when the pipeline
        // is not auditable end to end, so a custom boost or
        // chance logic has to be treated as unsupported here,
        // before the inputs are consumed.
        val supported = isBatchable(recipe) && (boostFunction == null || isKnownBoost(boostFunction))
        if (logicalEntries > 0 && !supported)
        {
            // the destination already holds entries that the
            // fallback would have to expand too.
            val remaining = EXPANSION_BUDGET - existingLogicalTrials
            safe = if (remaining <= 0) 0 else min(safe, (remaining / logicalEntries).toInt())
        }

        var maxTrials = 0
        for (entry in recipe.chancedOutputs.chancedEntries)
            maxTrials = maxOf(maxTrials, trialsOf(entry))
        for (entry in recipe.chancedFluidOutputs.chancedEntries)
            maxTrials = maxOf(maxTrials, trialsOf(entry))
        if (maxTrials > 0)
        {
            safe = min(safe, MAX_TRIALS / maxTrials)
        }

        // A count wrapping into a negative amount loses items,
        // so it is the one thing that must not happen.
        // One operation is allowed whenever it still fits; only
        // a recipe that cannot even run once without wrapping is
        // refused, and then nothing is produced or consumed.
        var oneOperationFits = true

        // exact per-key accounting, so unrelated keys do not
        // restrict each other; inputs are multiplied one by one,
        // so the largest consumable input decides the input bound.
        if (maxConsumedInput > 0)
        {
            safe = min(safe, (Int.MAX_VALUE / maxConsumedInput).toInt())
        }

        // quantities already merged into the builder count towards the
        // same int bound, per key.
        val existingItemCounts = ItemKeyCounts()
        val existingFluidCounts = FluidKeyCounts()
        for (stack in existingItems)
            existingItemCounts.add(stack, stack.count.toLong())
        for (stack in existingFluids)
            existingFluidCounts.add(stack.fluid, stack.amount.toLong())

        val perOperationItems = ItemKeyCounts()
        val perOperationFluids = FluidKeyCounts()
        for (stack in recipe.outputs)
            perOperationItems.add(stack, stack.count.toLong())
        for (stack in recipe.fluidOutputs)
            perOperationFluids.add(stack.fluid, stack.amount.toLong())
        for (entry in recipe.chancedOutputs.chancedEntries)
        {
            perOperationItems.add(entry.ingredient,
                    entry.ingredient.count.toLong() * outputTrials(itemOutputLogic, trialsOf(entry)))
        }
        for (entry in recipe.chancedFluidOutputs.chancedEntries)
        {
            perOperationFluids.add(entry.ingredient.fluid,
                    entry.ingredient.amount.toLong() * outputTrials(fluidOutputLogic, trialsOf(entry)))
        }

        for ((key, perOperation) in perOperationItems.entries())
        {
            if (perOperation <= 0) continue
            val remaining = Int.MAX_VALUE - existingItemCounts.amountOf(key)
            if (remaining <= 0)
            {
                safe = 0
                oneOperationFits = false
                continue
            }
            safe = min(safe, (remaining / perOperation).toInt())
            if (perOperation > remaining)
                oneOperationFits = false
        }
        for ((key, perOperation) in perOperationFluids.entries())
        {
            if (perOperation <= 0) continue
            val remaining = Int.MAX_VALUE - existingFluidCounts.amountOf(key)
            if (remaining <= 0)
            {
                safe = 0
                oneOperationFits = false
                continue
            }
            safe = min(safe, (remaining / perOperation).toInt())
            if (perOperation > remaining)
                oneOperationFits = false
        }

        // priority: never wrap a produced amount, then never idle
        // the machine. A count of one is admitted whenever it fits,
        // even if a budget (not an amount) is exhausted; a refusal
        // only happens when one operation would already wrap a key,
        // where running would silently lose items
        return when
        {
            safe >= 1        -> safe
            oneOperationFits -> 1
            else             -> 0
        }
    }

    private fun isKnownLogic(logic: ChancedOutputLogic): Boolean
        = logic === ChancedOutputLogic.OR || logic === ChancedOutputLogic.AND
            || logic === ChancedOutputLogic.XOR || logic === ChancedOutputLogic.NONE

    /**
     * Trials that can contribute to the produced amount in the
     * worst-case output estimates.
     */
    private fun outputTrials(logic: ChancedOutputLogic, trials: Int): Int = when (logic)
    {
        ChancedOutputLogic.NONE -> 0
        ChancedOutputLogic.XOR  -> 1
        else                    -> trials
    }

    /**
     * Whether the worst-case output views should scale a counted entry
     * by its trials for this chance logic.
     *
     * `XOR` can only produce one entry and `NONE` never matches, so
     * scaling by trials would overstate them.
     */
    @JvmStatic
    fun scalesWorstCaseOutput(logic: ChancedOutputLogic): Boolean
        = logic !== ChancedOutputLogic.NONE && logic !== ChancedOutputLogic.XOR

    private fun isKnownItemEntry(entry: ChancedItemOutput): Boolean
        = entry.javaClass == ChancedItemOutput::class.java || entry is CountedChancedItemOutput

    private fun isKnownItemEntries(entries: List<ChancedItemOutput>): Boolean
    {
        for (entry in entries)
            if (!isKnownItemEntry(entry))
                return false
        return true
    }

    private fun isKnownFluidEntry(entry: ChancedFluidOutput): Boolean
        = entry.javaClass == ChancedFluidOutput::class.java || entry is CountedChancedFluidOutput

    private fun isKnownFluidEntries(entries: List<ChancedFluidOutput>): Boolean
    {
        for (entry in entries)
            if (!isKnownFluidEntry(entry))
                return false
        return true
    }

    /**
     * Runs GT's own roll on a bounded expansion of the trial counts,
     * used for unsupported pipelines.
     */
    private fun rollExpandedItems(list: ChancedOutputList<ItemStack, ChancedItemOutput>,
                                  boostFunction: ChanceBoostFunction,
                                  baseTier: Int,
                                  machineTier: Int): List<ChancedItemOutput>?
    {
        var total = 0L
        for (entry in list.chancedEntries) total += trialsOf(entry)
        if (total > EXPANSION_BUDGET)
        {
            // normal admission keeps unsupported pipelines inside the
            // budget; a custom logic cannot be evaluated exactly without
            // expanding it, so fail closed for externally constructed
            // lists that exceed it
            if (!isKnownLogic(list.chancedOutputLogic))
                return null
            return when (list.chancedOutputLogic)
            {
                ChancedOutputLogic.NONE -> null
                else -> rollStreamedItems(list.chancedEntries, boostFunction, baseTier, machineTier,
                        list.chancedOutputLogic)
            }
        }

        val expanded = arrayListOf<ChancedItemOutput>()
        for (entry in list.chancedEntries)
        {
            if (isKnownItemEntry(entry))
            {
                val trials = trialsOf(entry)
                for (i in 0 until trials)
                {
                    expanded.add(ChancedItemOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost))
                }
            }
            else
            {
                // an unfamiliar entry carries no trial count of its own,
                // so GT rolls it as one logical trial with its own type
                // and behaviour intact
                expanded.add(entry.copy())
            }
        }
        if (expanded.isEmpty())
            return null
        return list.chancedOutputLogic.roll(expanded, boostFunction, baseTier, machineTier)
    }

    private fun rollExpandedFluids(list: ChancedOutputList<FluidStack, ChancedFluidOutput>,
                                   boostFunction: ChanceBoostFunction,
                                   baseTier: Int,
                                   machineTier: Int): List<ChancedFluidOutput>?
    {
        var total = 0L
        for (entry in list.chancedEntries) total += trialsOf(entry)
        if (total > EXPANSION_BUDGET)
        {
            if (!isKnownLogic(list.chancedOutputLogic))
                return null
            return when (list.chancedOutputLogic)
            {
                ChancedOutputLogic.NONE -> null
                else -> rollStreamedFluids(list.chancedEntries, boostFunction, baseTier, machineTier,
                        list.chancedOutputLogic)
            }
        }

        val expanded = arrayListOf<ChancedFluidOutput>()
        for (entry in list.chancedEntries)
        {
            if (isKnownFluidEntry(entry))
            {
                val trials = trialsOf(entry)
                for (i in 0 until trials)
                {
                    expanded.add(ChancedFluidOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost))
                }
            }
            else
            {
                expanded.add(entry.copy())
            }
        }
        if (expanded.isEmpty())
            return null
        return aggregateFluidOutputs(list.chancedOutputLogic.roll(expanded, boostFunction, baseTier, machineTier))
    }

    /**
     * Rolls an over-budget channel exactly like GT would: every
     * logical trial is evaluated in order with the real boost function,
     * so a stateful function keeps its sequence, AND stops at the first
     * failure and XOR stops at the first success.
     *
     * No earned output is lost and nothing is over-paid.
     */
    private fun rollStreamedItems(entries: List<ChancedItemOutput>,
                                  boostFunction: ChanceBoostFunction,
                                  baseTier: Int,
                                  machineTier: Int,
                                  logic: ChancedOutputLogic): List<ChancedItemOutput>?
    {
        if (logic === ChancedOutputLogic.AND)
        {
            for (entry in entries)
            {
                for (i in 0 until trialsOf(entry))
                {
                    val effective = ChancedOutputLogic.getChance(entry, boostFunction, baseTier, machineTier)
                    if (!ChancedOutputSampler.singleSuccess(effective))
                        return null
                }
            }
            return entries.map {
                ChancedItemOutput(scale(it.ingredient, trialsOf(it)), it.chance, it.chanceBoost)
            }
        }
        if (logic === ChancedOutputLogic.XOR)
        {
            for (entry in entries)
            {
                for (i in 0 until trialsOf(entry))
                {
                    val effective = ChancedOutputLogic.getChance(entry, boostFunction, baseTier, machineTier)
                    if (ChancedOutputSampler.singleSuccess(effective))
                    {
                        return listOf(ChancedItemOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost))
                    }
                }
            }
            return null
        }

        val outputs = ArrayList<ChancedItemOutput>(entries.size)
        for (entry in entries)
        {
            val trials = trialsOf(entry)
            if (trials <= 0) continue
            var hits = 0
            for (i in 0 until trials)
            {
                val effective = ChancedOutputLogic.getChance(entry, boostFunction, baseTier, machineTier)
                if (ChancedOutputSampler.singleSuccess(effective))
                    hits++
            }
            if (hits <= 0) continue
            outputs.add(ChancedItemOutput(scale(entry.ingredient, hits), entry.chance, entry.chanceBoost))
        }
        return outputs.ifEmpty { null }
    }

    private fun rollStreamedFluids(entries: List<ChancedFluidOutput>,
                                   boostFunction: ChanceBoostFunction,
                                   baseTier: Int,
                                   machineTier: Int,
                                   logic: ChancedOutputLogic): List<ChancedFluidOutput>?
    {
        if (logic === ChancedOutputLogic.AND)
        {
            for (entry in entries)
            {
                for (i in 0 until trialsOf(entry))
                {
                    val effective = ChancedOutputLogic.getChance(entry, boostFunction, baseTier, machineTier)
                    if (!ChancedOutputSampler.singleSuccess(effective))
                        return null
                }
            }
            val produced = entries.map {
                ChancedFluidOutput(it.ingredient.copy().also { stack ->
                    stack.amount = saturatedAmount(stack.amount, trialsOf(it))
                }, it.chance, it.chanceBoost)
            }
            return aggregateFluidOutputs(produced)
        }
        if (logic === ChancedOutputLogic.XOR)
        {
            for (entry in entries)
            {
                for (i in 0 until trialsOf(entry))
                {
                    val effective = ChancedOutputLogic.getChance(entry, boostFunction, baseTier, machineTier)
                    if (ChancedOutputSampler.singleSuccess(effective))
                    {
                        return listOf(ChancedFluidOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost))
                    }
                }
            }
            return null
        }

        val produced = ArrayList<ChancedFluidOutput>(entries.size)
        for (entry in entries)
        {
            val trials = trialsOf(entry)
            if (trials <= 0) continue
            var hits = 0
            for (i in 0 until trials)
            {
                val effective = ChancedOutputLogic.getChance(entry, boostFunction, baseTier, machineTier)
                if (ChancedOutputSampler.singleSuccess(effective))
                    hits++
            }
            if (hits <= 0) continue
            val amount = saturatedAmount(entry.ingredient.amount, hits)
            produced.add(ChancedFluidOutput(entry.ingredient.copy().also { it.amount = amount },
                    entry.chance, entry.chanceBoost))
        }
        return aggregateFluidOutputs(produced)
    }

    /**
     * Long per-key accumulator for item stacks, keyed like GT's item
     * map (item, metadata, tags).
     */
    private class ItemKeyCounts
    {
        private val keys = arrayListOf<ItemStack>()
        private val amounts = arrayListOf<Long>()

        fun entries(): List<Pair<ItemStack, Long>>
            = keys.indices.map { Pair.of(keys[it], amounts[it]) }

        fun amountOf(stack: ItemStack): Long
        {
            for (index in keys.indices)
            {
                val key = keys[index]
                if (key.item === stack.item && key.itemDamage == stack.itemDamage
                        && java.util.Objects.equals(key.tagCompound, stack.tagCompound))
                    return amounts[index]
            }
            return 0L
        }

        fun add(stack: ItemStack, amount: Long)
        {
            for (index in keys.indices)
            {
                val key = keys[index]
                // GT's ItemStackHashStrategy.comparingAllButCount: item, damage and the raw tag only
                if (key.item === stack.item && key.itemDamage == stack.itemDamage
                        && java.util.Objects.equals(key.tagCompound, stack.tagCompound))
                {
                    amounts[index] = countedAdd(amounts[index], amount)
                    return
                }
            }
            keys.add(stack.copy().also { it.count = 1 })
            amounts.add(countedAdd(0L, amount))
        }
    }

    /**
     * Long per-key accumulator for fluids, keyed by the fluid
     * identity like GT's merge does.
     */
    private class FluidKeyCounts
    {
        private val keys = arrayListOf<Fluid>()
        private val amounts = arrayListOf<Long>()

        fun entries(): List<Pair<Fluid, Long>>
            = keys.indices.map { Pair.of(keys[it], amounts[it]) }

        fun amountOf(fluid: Fluid): Long
        {
            for (index in keys.indices)
            {
                if (keys[index] === fluid)
                    return amounts[index]
            }
            return 0L
        }

        fun add(fluid: Fluid, amount: Long)
        {
            for (index in keys.indices)
            {
                if (keys[index] === fluid)
                {
                    amounts[index] = countedAdd(amounts[index], amount)
                    return
                }
            }
            keys.add(fluid)
            amounts.add(countedAdd(0L, amount))
        }
    }

    /**
     * `requested * perOperation <= free` without multiplying,
     * so a huge request cannot wrap.
     */
    private fun withinInt(requested: Int, perOperation: Long, free: Long): Boolean
    {
        if (perOperation <= 0)
            return true
        if (free < 0)
            return false
        return requested.toLong() <= free / perOperation
    }

    /**
     * Logical trials already carried by a chanced list, used to
     * share the expansion budget with the destination.
     */
    @JvmStatic
    fun logicalTrials(entries: List<ChancedItemOutput>): Int
    {
        var total = 0L
        for (entry in entries)
            total += trialsOf(entry)
        return total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    @JvmStatic
    fun logicalFluidTrials(entries: List<ChancedFluidOutput>): Int
    {
        var total = 0L
        for (entry in entries)
            total += trialsOf(entry)
        return total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    /**
     * Scales a counted entry by [operations] when its type is
     * auditable, null otherwise.
     */
    @JvmStatic
    fun scaledItemEntry(entry: ChancedItemOutput, operations: Int): ChancedItemOutput?
    {
        if (entry.javaClass != ChancedItemOutput::class.java && entry !is CountedChancedItemOutput)
            return null
        return CountedChancedItemOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost,
                saturatedCount(trialsOf(entry), operations))
    }

    @JvmStatic
    fun scaledFluidEntry(entry: ChancedFluidOutput, operations: Int): ChancedFluidOutput?
    {
        if (entry.javaClass != ChancedFluidOutput::class.java && entry !is CountedChancedFluidOutput)
            return null
        return CountedChancedFluidOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost,
                saturatedCount(trialsOf(entry), operations))
    }

    /**
     * Whether GT's expansion of this recipe can be replaced by
     * trial counts, i.e. the chance logics and every entry are
     * auditable. Unknown logics must stay on GT's expansion so
     * their semantics are not changed.
     */
    @JvmStatic
    fun isBatchable(recipe: Recipe): Boolean
    {
        if (!isKnownLogic(recipe.chancedOutputs.chancedOutputLogic)
                || !isKnownLogic(recipe.chancedFluidOutputs.chancedOutputLogic))
            return false
        for (entry in recipe.chancedOutputs.chancedEntries)
        {
            if (entry.javaClass != ChancedItemOutput::class.java && entry !is CountedChancedItemOutput)
                return false
        }
        for (entry in recipe.chancedFluidOutputs.chancedEntries)
        {
            if (entry.javaClass != ChancedFluidOutput::class.java && entry !is CountedChancedFluidOutput)
                return false
        }
        return true
    }

    /**
     * Entries of [recipe], with their trial counts multiplied by [operations].
     */
    @JvmStatic
    fun itemEntries(recipe: Recipe, operations: Int): List<ChancedItemOutput>
        = recipe.chancedOutputs.chancedEntries.map { entry ->
            CountedChancedItemOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost,
                                     saturatedCount(trialsOf(entry), operations))
        }

    @JvmStatic
    fun fluidEntries(recipe: Recipe, operations: Int): List<ChancedFluidOutput>
        = recipe.chancedFluidOutputs.chancedEntries.map { entry ->
            CountedChancedFluidOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost,
                                      saturatedCount(trialsOf(entry), operations))
        }

    /**
     * Rolls a counted item list once, honouring its chance
     * logic in the `N`-fold form, and returns plain entries
     * whose ingredient carries the produced amount so GT keeps
     * merging and inserting them itself.
     */
    @JvmStatic
    fun rollCountedItems(list: ChancedOutputList<ItemStack, ChancedItemOutput>,
                         boostFunction: ChanceBoostFunction,
                         baseTier: Int,
                         machineTier: Int): List<ChancedItemOutput>?
    {
        val logic = list.chancedOutputLogic
        if (!isKnownLogic(logic) || !isKnownBoost(boostFunction) || !isKnownItemEntries(list.chancedEntries))
        {
            // an unsupported pipeline keeps GT's own execution, on a bounded expansion of the trial counts.
            return rollExpandedItems(list, boostFunction, baseTier, machineTier)
        }
        val entries = list.chancedEntries
        return when (logic)
        {
            ChancedOutputLogic.NONE -> null
            ChancedOutputLogic.AND  -> rollAndItems(entries, boostFunction, baseTier, machineTier)
            ChancedOutputLogic.XOR  -> rollXorItems(entries, boostFunction, baseTier, machineTier)
            else                    -> rollOrItems(entries, boostFunction, baseTier, machineTier)
        }
    }

    /**
     * Fluid counterpart of [rollCountedItems].
     */
    @JvmStatic
    fun rollCountedFluids(list: ChancedOutputList<FluidStack, ChancedFluidOutput>,
                          boostFunction: ChanceBoostFunction,
                          baseTier: Int,
                          machineTier: Int): List<ChancedFluidOutput>?
    {
        val logic = list.chancedOutputLogic
        if (!isKnownLogic(logic) || !isKnownBoost(boostFunction) || !isKnownFluidEntries(list.chancedEntries))
        {
            return rollExpandedFluids(list, boostFunction, baseTier, machineTier)
        }
        val entries = list.chancedEntries
        return when (logic)
        {
            ChancedOutputLogic.NONE -> null
            ChancedOutputLogic.AND  -> rollAndFluids(entries, boostFunction, baseTier, machineTier)
            ChancedOutputLogic.XOR  -> rollXorFluids(entries, boostFunction, baseTier, machineTier)
            else                    -> rollOrFluids(entries, boostFunction, baseTier, machineTier)
        }
    }

    /**
     * Copy of [ingredient] with its count multiplied by [trials], saturated.
     */
    @JvmStatic
    fun scale(ingredient: ItemStack, trials: Int): ItemStack
        = ingredient.copy().also { it.count = saturatedCount(it.count, trials) }

    /**
     * Copy of [stack] with its amount multiplied by [trials], saturated.
     */
    @JvmStatic
    fun scaleFluid(stack: FluidStack, trials: Int): FluidStack
        = stack.copy().also { it.amount = saturatedAmount(it.amount, trials) }

    /**
     * Saturated `count * operations` for item counts and fluid amounts.
     */
    @JvmStatic
    fun saturated(count: Int, operations: Int): Int = saturatedCount(count, operations)

    /**
     * Weighted prefix trim: a counted entry occupies `trials` positions,
     * so trimming keeps only the trials that still fit instead of dropping
     * the whole entry.
     */
    @JvmStatic
    fun weightedItemTrim(recipe: Recipe, limit: Int): Pair<List<ItemStack>, List<ChancedItemOutput>>
    {
        if (limit == -1)
            return Pair.of(recipe.outputs.map { it.copy() },
                           recipe.chancedOutputs.chancedEntries.map { it.copy() })

        val outputs = arrayListOf<ItemStack>()
        val chanced = arrayListOf<ChancedItemOutput>()
        var remaining = limit
        for (stack in recipe.outputs)
        {
            if (remaining <= 0) break
            outputs.add(stack.copy())
            remaining--
        }
        for (entry in recipe.chancedOutputs.chancedEntries)
        {
            if (remaining <= 0) break
            val trials = trialsOf(entry)
            if (trials <= remaining)
            {
                chanced.add(entry.copy())
                remaining -= trials
            }
            else
            {
                chanced.add(CountedChancedItemOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost,
                        remaining))
                remaining = 0
            }
        }
        return Pair.of(outputs, chanced)
    }

    /**
     * Fluid counterpart of [weightedItemTrim].
     */
    @JvmStatic
    fun weightedFluidTrim(recipe: Recipe, limit: Int): Pair<List<FluidStack>, List<ChancedFluidOutput>>
    {
        if (limit == -1)
            return Pair.of(recipe.fluidOutputs.map { it.copy() },
                           recipe.chancedFluidOutputs.chancedEntries.map { it.copy() })

        val outputs = arrayListOf<FluidStack>()
        val chanced = arrayListOf<ChancedFluidOutput>()
        var remaining = limit
        for (stack in recipe.fluidOutputs)
        {
            if (remaining <= 0) break
            outputs.add(stack.copy())
            remaining--
        }
        for (entry in recipe.chancedFluidOutputs.chancedEntries)
        {
            if (remaining <= 0) break
            val trials = trialsOf(entry)
            if (trials <= remaining)
            {
                chanced.add(entry.copy())
                remaining -= trials
            }
            else
            {
                chanced.add(CountedChancedFluidOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost,
                        remaining))
                remaining = 0
            }
        }
        return Pair.of(outputs, chanced)
    }

    /**
     * Whether every multiplied input and output amount still fits into an `int`.
     */
    @JvmStatic
    fun productsFit(recipe: Recipe, operations: Int): Boolean
    {
        for (input in recipe.inputs)
        {
            if (input.isNonConsumable) continue
            if (input.amount.toLong() * operations > Int.MAX_VALUE)
                return false
        }
        for (input in recipe.fluidInputs)
        {
            if (input.isNonConsumable) continue
            if (input.amount.toLong() * operations > Int.MAX_VALUE)
                return false
        }
        for (stack in recipe.outputs)
        {
            if (stack.count.toLong() * operations > Int.MAX_VALUE)
                return false
        }
        for (stack in recipe.fluidOutputs)
        {
            if (stack.amount.toLong() * operations > Int.MAX_VALUE)
                return false
        }
        for (entry in recipe.chancedOutputs.chancedEntries)
        {
            if (!multipliedAmountFits(entry.ingredient.count, trialsOf(entry), operations))
                return false
        }
        for (entry in recipe.chancedFluidOutputs.chancedEntries)
        {
            if (!multipliedAmountFits(entry.ingredient.amount, trialsOf(entry), operations))
                return false
        }
        return true
    }

    /**
     * Whether `count * trials * operations` still fits into an int,
     * without overflowing a long along the way.
     */
    private fun multipliedAmountFits(count: Int, trials: Int, operations: Int): Boolean
    {
        if (count <= 0 || trials <= 0 || operations <= 0)
            return true
        val perOperation = count.toLong() * trials.toLong()
        return operations.toLong() <= Int.MAX_VALUE.toLong() / perOperation
    }

    /**
     * Appends [recipe] to the given collections like GT does for
     * multiplication, but keeps every amount within an `int` instead
     * of overflowing into a negative number.
     */
    @JvmStatic
    fun appendSaturated(newRecipeInputs: MutableList<GTRecipeInput>,
                        newFluidInputs: MutableList<GTRecipeInput>,
                        outputItems: MutableList<ItemStack>,
                        outputFluids: MutableList<FluidStack>,
                        recipe: Recipe,
                        operations: Int)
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

    private fun rollOrItems(entries: List<ChancedItemOutput>,
                            boostFunction: ChanceBoostFunction,
                            baseTier: Int,
                            machineTier: Int): List<ChancedItemOutput>?
    {
        val outputs = ArrayList<ChancedItemOutput>(entries.size)
        for (entry in entries)
        {
            val trials = trialsOf(entry)
            if (trials <= 0) continue
            val successes = successes(boostFunction, entry, baseTier, machineTier, trials)
            if (successes <= 0) continue
            outputs.add(ChancedItemOutput(scale(entry.ingredient, successes), entry.chance, entry.chanceBoost))
        }
        return outputs.ifEmpty { null }
    }

    /**
     * Merges fluid entries of the same fluid as GT's result merge,
     * but saturates the sum instead of allowing an int overflow.
     *
     * Used after every roll path that can return more than one entry of one fluid.
     */
    private fun aggregateFluidOutputs(entries: List<ChancedFluidOutput>?): List<ChancedFluidOutput>?
    {
        if (entries == null)
            return null
        val aggregated = ArrayList<FluidStack>(entries.size)
        for (entry in entries)
        {
            val stack = entry.ingredient
            val existing = aggregated.firstOrNull { it.fluid === stack.fluid }
            if (existing == null)
                aggregated.add(stack.copy())
            else
                existing.amount = (existing.amount.toLong() + stack.amount.toLong())
                    .coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        }
        val outputs = ArrayList<ChancedFluidOutput>(aggregated.size)
        for (stack in aggregated)
            outputs.add(ChancedFluidOutput(stack, 0, 0))
        return outputs.ifEmpty { null }
    }

    private fun rollOrFluids(entries: List<ChancedFluidOutput>,
                             boostFunction: ChanceBoostFunction,
                             baseTier: Int,
                             machineTier: Int): List<ChancedFluidOutput>?
    {
        val produced = ArrayList<ChancedFluidOutput>(entries.size)
        for (entry in entries)
        {
            val trials = trialsOf(entry)
            if (trials <= 0) continue
            val successes = successes(boostFunction, entry, baseTier, machineTier, trials)
            if (successes <= 0) continue

            val amount = saturatedAmount(entry.ingredient.amount, successes)
            produced.add(ChancedFluidOutput(entry.ingredient.copy().also { it.amount = amount },
                    entry.chance, entry.chanceBoost))
        }
        return aggregateFluidOutputs(produced)
    }

    /**
     * `AND` in its `N`-fold form: every entry has to pass every trial,
     * then each entry is produced `trials` times.
     */
    private fun rollAndItems(entries: List<ChancedItemOutput>,
                             boostFunction: ChanceBoostFunction,
                             baseTier: Int,
                             machineTier: Int): List<ChancedItemOutput>?
    {
        var probability = 1.0
        for (entry in entries)
        {
            val p = probabilityOf(boostFunction, entry, baseTier, machineTier)
            probability *= p.pow(trialsOf(entry).toDouble())
            if (probability <= 0.0)
                return null
        }
        if (RNG.nextDouble() >= probability)
            return null
        // the joint success passes every expanded trial, so GT produces
        // the whole expanded group
        return entries.map {
            ChancedItemOutput(scale(it.ingredient, trialsOf(it)), it.chance, it.chanceBoost)
        }
    }

    private fun rollAndFluids(entries: List<ChancedFluidOutput>,
                              boostFunction: ChanceBoostFunction,
                              baseTier: Int,
                              machineTier: Int): List<ChancedFluidOutput>?
    {
        var probability = 1.0
        for (entry in entries)
        {
            val p = probabilityOf(boostFunction, entry, baseTier, machineTier)
            probability *= p.pow(trialsOf(entry).toDouble())
            if (probability <= 0.0)
                return null
        }
        if (RNG.nextDouble() >= probability)
            return null
        val produced = entries.map {
            ChancedFluidOutput(it.ingredient.copy().also { stack ->
                stack.amount = saturatedAmount(stack.amount, trialsOf(it))
            }, it.chance, it.chanceBoost)
        }
        return aggregateFluidOutputs(produced)
    }

    /**
     * `XOR` in its `N`-fold form: the first entry whose `N`
     * trials contain a success wins.
     */
    private fun rollXorItems(entries: List<ChancedItemOutput>,
                             boostFunction: ChanceBoostFunction,
                             baseTier: Int,
                             machineTier: Int): List<ChancedItemOutput>?
    {
        val winner = pickXor(entries.map { trialsOf(it) }, entries.map {
            probabilityOf(boostFunction, it, baseTier, machineTier)
        }) ?: return null
        val entry = entries[winner]
        return listOf(ChancedItemOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost))
    }

    private fun rollXorFluids(entries: List<ChancedFluidOutput>,
                              boostFunction: ChanceBoostFunction,
                              baseTier: Int,
                              machineTier: Int): List<ChancedFluidOutput>?
    {
        val winner = pickXor(entries.map { trialsOf(it) }, entries.map {
            probabilityOf(boostFunction, it, baseTier, machineTier)
        }) ?: return null
        val entry = entries[winner]
        return listOf(ChancedFluidOutput(entry.ingredient.copy(), entry.chance, entry.chanceBoost))
    }

    private fun pickXor(trials: List<Int>, probabilities: List<Double>): Int?
    {
        var survival = 1.0
        val weights = DoubleArray(trials.size)
        for (index in trials.indices)
        {
            val failAll = (1.0 - probabilities[index]).pow(trials[index].toDouble())
            weights[index] = survival * (1.0 - failAll)
            survival *= failAll
        }
        // the residual [sum, 1) is the "no entry wins" outcome and must stay reachable
        var roll = RNG.nextDouble()
        for (index in weights.indices)
        {
            if (roll < weights[index])
                return index
            roll -= weights[index]
        }
        return null
    }

    private fun successes(boostFunction: ChanceBoostFunction,
                          entry: ChancedItemOutput,
                          baseTier: Int,
                          machineTier: Int,
                          trials: Int): Int
    {
        val effective = ChancedOutputLogic.getChance(entry, boostFunction, baseTier, machineTier)
        return if (trials == 1)
            (if (ChancedOutputSampler.singleSuccess(effective)) 1 else 0)
        else
            ChancedOutputSampler.binomialSuccesses(trials, effective)
    }

    private fun successes(boostFunction: ChanceBoostFunction,
                          entry: ChancedFluidOutput,
                          baseTier: Int,
                          machineTier: Int,
                          trials: Int): Int
    {
        val effective = ChancedOutputLogic.getChance(entry, boostFunction, baseTier, machineTier)
        return if (trials == 1)
            (if (ChancedOutputSampler.singleSuccess(effective)) 1 else 0)
        else
            ChancedOutputSampler.binomialSuccesses(trials, effective)
    }

    private fun probabilityOf(boostFunction: ChanceBoostFunction,
                              entry: ChancedItemOutput,
                              baseTier: Int,
                              machineTier: Int): Double
    {
        return effectiveProbability(ChancedOutputLogic.getChance(entry, boostFunction, baseTier, machineTier))
    }

    private fun probabilityOf(boostFunction: ChanceBoostFunction,
                              entry: ChancedFluidOutput,
                              baseTier: Int,
                              machineTier: Int): Double =
            effectiveProbability(ChancedOutputLogic.getChance(entry, boostFunction, baseTier, machineTier))

    private fun effectiveProbability(chance: Int): Double = when
    {
        chance <= 0    -> 0.0
        chance >= 9999 -> 1.0
        else           -> (chance + 1).toDouble() / 10_000.0
    }

    private fun isKnownBoost(boostFunction: ChanceBoostFunction): Boolean
        = boostFunction === ChanceBoostFunction.NONE || boostFunction === ChanceBoostFunction.OVERCLOCK

    private fun saturatedCount(count: Int, multiplier: Int): Int
    {
        val total = count.toLong() * multiplier.toLong()
        return total.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    }

    private fun saturatedAmount(amount: Int, multiplier: Int): Int = saturatedCount(amount, multiplier)
}