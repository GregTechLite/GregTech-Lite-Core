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
        if (ChancedOutputBatches.trialsOf(entry) > 1) return ChancedOutputBatches.maxItemOutput(entry);
        return original.call(entry);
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
        if (ChancedOutputBatches.trialsOf(entry) > 1) return ChancedOutputBatches.maxFluidOutput(entry);
        return original.call(entry);
    }
}
