package gregtechlite.gtlitecore.mixins.gregtech;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gregtech.api.recipes.Recipe;
import gregtech.api.recipes.RecipeBuilder;
import gregtech.api.recipes.chance.output.ChancedOutputLogic;
import gregtech.api.recipes.chance.output.impl.ChancedFluidOutput;
import gregtech.api.recipes.chance.output.impl.ChancedItemOutput;
import gregtech.api.recipes.ingredients.GTRecipeInput;
import gregtech.api.util.ValidationResult;
import gregtechlite.gtlitecore.api.recipe.ChancedOutputBatches;
import gregtechlite.gtlitecore.api.recipe.CountedChancedFluidOutput;
import gregtechlite.gtlitecore.api.recipe.CountedChancedItemOutput;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = RecipeBuilder.class, remap = false)
public abstract class MixinRecipeBuilder
{
    @Shadow
    protected long EUt;

    @Shadow
    protected ChancedOutputLogic chancedOutputLogic;

    @Shadow
    protected ChancedOutputLogic chancedFluidOutputLogic;

    /**
     * Minimum {@code EUt} request bound is not be implemented in CEu but only throw loggers. We added a minimum
     * bound of the {@code EUt} properties in {@link RecipeBuilder}.
     * <p>
     * If a recipe requested {@code EUt} value is <tt>0</tt>, then added it with <tt>1</tt> to resolve bound
     * problem of {@link RecipeBuilder}.
     *
     * @author Magic_Sweepy
     */
    @Inject(method = "build",
            at = @At("HEAD"))
    private void requestEUtRange(CallbackInfoReturnable<ValidationResult<Recipe>> cir)
    {
        if (EUt == 0) EUt += 1;
    }

    /**
     * Keeps one entry per chanced output instead of one entry per parallel operation. The amount of operations
     * is stored on the entry itself, see {@link CountedChancedItemOutput}, so the multiplied recipe no longer
     * grows with the parallel count.
     *
     * @author RainyYC
     */
    @WrapOperation(method = "append",
            at = @At(value = "INVOKE",
                    target = "Lgregtech/api/recipes/RecipeBuilder;chancedOutputsMultiply(Lgregtech/api/recipes/Recipe;I)V"),
            require = 1,
            allow = 1)
    private void gtlitecore$chancedTrials(RecipeBuilder<?> instance, Recipe recipe, int operations,
                                      Operation<Void> original)
    {
        if (!gtlitecore$eligible(recipe, operations))
        {
            original.call(instance, recipe, operations);
            return;
        }
        instance.chancedOutputs(ChancedOutputBatches.itemEntries(recipe, operations));
        instance.chancedFluidOutputs(ChancedOutputBatches.fluidEntries(recipe, operations));
    }

    /**
     * Saturates the multiplied amounts, so a huge parallel count cannot overflow them into negative counts.
     * Representable products keep the original behaviour.
     *
     * @author RainyYC
     */
    @WrapOperation(method = "append",
            at = @At(value = "INVOKE",
                    target = "Lgregtech/api/recipes/RecipeBuilder;multiplyInputsAndOutputs(Ljava/util/List;Ljava/util/List;Ljava/util/List;Ljava/util/List;Lgregtech/api/recipes/Recipe;I)V"),
            require = 1,
            allow = 1)
    private static void gtlitecore$saturatedAmounts(List<GTRecipeInput> newRecipeInputs,
                                                List<GTRecipeInput> newFluidInputs,
                                                List<ItemStack> outputItems,
                                                List<FluidStack> outputFluids,
                                                Recipe recipe,
                                                int operations,
                                                Operation<Void> original)
    {
        if (operations <= 1 || ChancedOutputBatches.productsFit(recipe, operations))
        {
            original.call(newRecipeInputs, newFluidInputs, outputItems, outputFluids, recipe, operations);
            return;
        }
        ChancedOutputBatches.appendSaturated(newRecipeInputs, newFluidInputs, outputItems, outputFluids,
                recipe, operations);
    }

    /**
     * Reports the full possible amount of a counted entry to output capacity checks.
     *
     * @author RainyYC
     */
    @WrapOperation(method = "getAllItemOutputs",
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
     * Only built-in OR batches are counted; anything else keeps GT's expansion, because {@code AND}/{@code XOR}
     * depend on the amount and order of the expanded entries.
     */
    private boolean gtlitecore$eligible(Recipe recipe, int operations)
    {
        if (operations <= 1) return false;
        if (chancedOutputLogic != ChancedOutputLogic.OR || chancedFluidOutputLogic != ChancedOutputLogic.OR)
        {
            return false;
        }
        if (recipe.getChancedOutputs().getChancedOutputLogic() != ChancedOutputLogic.OR
                || recipe.getChancedFluidOutputs().getChancedOutputLogic() != ChancedOutputLogic.OR)
        {
            return false;
        }
        for (ChancedItemOutput entry : recipe.getChancedOutputs().getChancedEntries())
        {
            if (!gtlitecore$known(entry)) return false;
        }
        for (ChancedFluidOutput entry : recipe.getChancedFluidOutputs().getChancedEntries())
        {
            if (!gtlitecore$known(entry)) return false;
        }
        return true;
    }

    /** Unknown entry subclasses may override the ingredient accessor, so they keep GT's expansion. */
    private static boolean gtlitecore$known(ChancedItemOutput entry)
    {
        return entry.getClass() == ChancedItemOutput.class || entry instanceof CountedChancedItemOutput;
    }

    private static boolean gtlitecore$known(ChancedFluidOutput entry)
    {
        return entry.getClass() == ChancedFluidOutput.class || entry instanceof CountedChancedFluidOutput;
    }
}
