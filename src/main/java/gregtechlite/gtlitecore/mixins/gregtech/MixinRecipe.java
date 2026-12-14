package gregtechlite.gtlitecore.mixins.gregtech;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gregtech.api.recipes.Recipe;
import gregtech.api.recipes.chance.boost.ChanceBoostFunction;
import gregtech.api.recipes.chance.output.ChancedOutputList;
import gregtech.api.recipes.chance.output.impl.ChancedFluidOutput;
import gregtech.api.recipes.chance.output.impl.ChancedItemOutput;
import gregtechlite.gtlitecore.api.recipe.ChancedOutputBatches;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.apache.commons.lang3.tuple.Pair;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Rolls counted chanced entries once instead of rolling one entry per parallel operation, and reports their full
 * possible amount to output capacity checks.
 *
 * @author RainyYC
 */
@Mixin(value = Recipe.class, remap = false)
public abstract class MixinRecipe
{
    /**
     * Draws the amount of produced items from the binomial distribution of the entry's trial count. Plain
     * entries keep GT's roll untouched, and GT still does the merging and the deterministic outputs.
     *
     * @author RainyYC
     */
    @WrapOperation(method = "getResultItemOutputs(IILgregtech/api/recipes/RecipeMap;)Ljava/util/List;",
            at = @At(value = "INVOKE",
                    target = "Lgregtech/api/recipes/chance/output/ChancedOutputList;roll(Lgregtech/api/recipes/chance/boost/ChanceBoostFunction;II)Ljava/util/List;"),
            require = 1,
            allow = 1)
    private List<ChancedItemOutput> gtlitecore$rollItems(ChancedOutputList<ItemStack, ChancedItemOutput> entries,
                                                     ChanceBoostFunction boostFunction, int baseTier, int machineTier,
                                                     Operation<List<ChancedItemOutput>> original)
    {
        if (!ChancedOutputBatches.isCounted(entries))
        {
            return original.call(entries, boostFunction, baseTier, machineTier);
        }
        return ChancedOutputBatches.rollCountedItems(entries, boostFunction, baseTier, machineTier);
    }

    /**
     * Fluid counterpart of {@link #gtlitecore$rollItems}.
     *
     * @author RainyYC
     */
    @WrapOperation(method = "getResultFluidOutputs(IILgregtech/api/recipes/RecipeMap;)Ljava/util/List;",
            at = @At(value = "INVOKE",
                    target = "Lgregtech/api/recipes/chance/output/ChancedOutputList;roll(Lgregtech/api/recipes/chance/boost/ChanceBoostFunction;II)Ljava/util/List;"),
            require = 1,
            allow = 1)
    private List<ChancedFluidOutput> gtlitecore$rollFluids(ChancedOutputList<FluidStack, ChancedFluidOutput> entries,
                                                       ChanceBoostFunction boostFunction, int baseTier, int machineTier,
                                                       Operation<List<ChancedFluidOutput>> original)
    {
        if (!ChancedOutputBatches.isCountedFluids(entries))
        {
            return original.call(entries, boostFunction, baseTier, machineTier);
        }
        return ChancedOutputBatches.rollCountedFluids(entries, boostFunction, baseTier, machineTier);
    }

    /**
     * Reports the full possible amount of a counted item entry to output capacity checks.
     *
     * @author RainyYC
     */
    @WrapOperation(method = "getAllItemOutputs()Ljava/util/List;",
            at = @At(value = "INVOKE",
                    target = "Lgregtech/api/recipes/chance/output/impl/ChancedItemOutput;getIngredient()Ljava/lang/Object;"),
            require = 1,
            allow = 1)
    private Object gtlitecore$maxItemOutput(ChancedItemOutput entry, Operation<Object> original)
    {
        Object value = original.call(entry);
        if (ChancedOutputBatches.trialsOf(entry) > 1 && value instanceof ItemStack
                && ChancedOutputBatches.scalesWorstCaseOutput(
                        ((Recipe) (Object) this).getChancedOutputs().getChancedOutputLogic()))
        {
            return ChancedOutputBatches.scale((ItemStack) value, ChancedOutputBatches.trialsOf(entry));
        }
        return value;
    }

    /**
     * Fluid counterpart of {@link #gtlitecore$maxItemOutput}.
     *
     * @author RainyYC
     */
    @WrapOperation(method = "getAllFluidOutputs()Ljava/util/List;",
            at = @At(value = "INVOKE",
                    target = "Lgregtech/api/recipes/chance/output/impl/ChancedFluidOutput;getIngredient()Ljava/lang/Object;"),
            require = 1,
            allow = 1)
    private Object gtlitecore$maxFluidOutput(ChancedFluidOutput entry, Operation<Object> original)
    {
        Object value = original.call(entry);
        if (ChancedOutputBatches.trialsOf(entry) > 1 && value instanceof FluidStack
                && ChancedOutputBatches.scalesWorstCaseOutput(
                        ((Recipe) (Object) this).getChancedFluidOutputs().getChancedOutputLogic()))
        {
            return ChancedOutputBatches.scaleFluid((FluidStack) value, ChancedOutputBatches.trialsOf(entry));
        }
        return value;
    }

    /**
     * Keeps a counted entry on the trim path: the entry occupies as many positions as it has trials, so a trim
     * keeps a prefix of its trials instead of dropping the whole entry.
     *
     * @author RainyYC
     */
    @WrapOperation(method = "trimRecipeOutputs",
            at = @At(value = "INVOKE",
                    target = "Lgregtech/api/recipes/Recipe;getItemAndChanceOutputs(I)Lorg/apache/commons/lang3/tuple/Pair;"),
            require = 1,
            allow = 1)
    private static Pair<List<ItemStack>, List<ChancedItemOutput>> gtlitecore$trimItems(Recipe recipe, int limit,
                                                                                  Operation<Pair<List<ItemStack>, List<ChancedItemOutput>>> original)
    {
        if (!ChancedOutputBatches.isCounted(recipe.getChancedOutputs())) return original.call(recipe, limit);
        return ChancedOutputBatches.weightedItemTrim(recipe, limit);
    }

    /**
     * Fluid counterpart of {@link #gtlitecore$trimItems}.
     *
     * @author RainyYC
     */
    @WrapOperation(method = "trimRecipeOutputs",
            at = @At(value = "INVOKE",
                    target = "Lgregtech/api/recipes/Recipe;getFluidAndChanceOutputs(I)Lorg/apache/commons/lang3/tuple/Pair;"),
            require = 1,
            allow = 1)
    private static Pair<List<FluidStack>, List<ChancedFluidOutput>> gtlitecore$trimFluids(Recipe recipe, int limit,
                                                                                     Operation<Pair<List<FluidStack>, List<ChancedFluidOutput>>> original)
    {
        if (!ChancedOutputBatches.isCountedFluids(recipe.getChancedFluidOutputs())) return original.call(recipe, limit);
        return ChancedOutputBatches.weightedFluidTrim(recipe, limit);
    }
}
