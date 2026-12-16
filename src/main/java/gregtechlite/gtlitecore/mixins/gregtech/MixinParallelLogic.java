package gregtechlite.gtlitecore.mixins.gregtech;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import gregtech.api.recipes.Recipe;
import gregtech.api.recipes.RecipeBuilder;
import gregtech.api.recipes.RecipeMap;
import gregtech.api.recipes.chance.output.impl.ChancedFluidOutput;
import gregtech.api.recipes.logic.ParallelLogic;
import gregtechlite.gtlitecore.api.recipe.ChancedOutputBatches;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/**
 * Reduces the parallel count before a recipe is multiplied, so neither the multiplied amounts nor the trial
 * products can overflow, and so an unsupported chanced pipeline cannot be expanded into a huge entry list.
 * The reduction happens before the inputs are consumed, which keeps a rejected multiplication free.
 *
 * @author RainyYC
 */
@Mixin(value = ParallelLogic.class, remap = false)
public abstract class MixinParallelLogic
{
    @WrapOperation(method = "doParallelRecipes",
            at = @At(value = "INVOKE",
                     target = "Lgregtech/api/recipes/RecipeBuilder;append(Lgregtech/api/recipes/Recipe;IZ)Lgregtech/api/recipes/RecipeBuilder;"),
            require = 2,
            allow = 2)
    private static RecipeBuilder<?> gtlitecore$admitParallel(RecipeBuilder<?> builder, Recipe recipe, int operations,
                                                             boolean multiplyDuration,
                                                             Operation<RecipeBuilder<?>> original,
                                                             @Local(argsOnly = true) RecipeMap<?> recipeMap)
    {
        int admitted = gtlitecore$admit(builder, recipe, operations, recipeMap);
        if (admitted <= 0)
            return builder;
        return original.call(builder, recipe, admitted, multiplyDuration);
    }

    /**
     * The incremental path multiplies a matching recipe outside {@code doParallelRecipes}; it gets the same
     * admission so a huge item bonus cannot overflow the multiplied amounts either.
     *
     * @author RainyYC
     */
    @WrapOperation(method = "appendItemRecipes",
            at = @At(value = "INVOKE",
                     target = "Lgregtech/api/recipes/RecipeBuilder;append(Lgregtech/api/recipes/Recipe;IZ)Lgregtech/api/recipes/RecipeBuilder;"),
            require = 1,
            allow = 1)
    private static RecipeBuilder<?> gtlitecore$admitIncremental(RecipeBuilder<?> builder, Recipe recipe,
                                                                int operations, boolean multiplyDuration,
                                                                Operation<RecipeBuilder<?>> original,
                                                                @Local(argsOnly = true) RecipeMap<?> recipeMap)
    {
        int admitted = gtlitecore$admit(builder, recipe, operations, recipeMap);
        if (admitted <= 0)
            return builder;
        return original.call(builder, recipe, admitted, multiplyDuration);
    }

    @Unique
    private static int gtlitecore$admit(RecipeBuilder<?> builder, Recipe recipe, int operations,
                                        RecipeMap<?> recipeMap)
    {
        return ChancedOutputBatches.safeOperations(recipe, operations, recipeMap.getChanceFunction(),
                builder.getAllItemOutputs(), gtlitecore$allFluidOutputs(builder),
                gtlitecore$logicalTrials(builder));
    }

    /**
     * Fluid outputs including the worst case of the chanced fluids already on the builder.
     */
    @Unique
    private static List<FluidStack> gtlitecore$allFluidOutputs(RecipeBuilder<?> builder)
    {
        List<FluidStack> fluids = new ArrayList<>(builder.getFluidOutputs());
        for (ChancedFluidOutput entry : builder.getChancedFluidOutputs())
        {
            fluids.add(ChancedOutputBatches.scaleFluid(entry.getIngredient(), ChancedOutputBatches.trialsOf(entry)));
        }
        return fluids;
    }

    /**
     * Logical trials already carried by the destination, so the expansion budget is shared.
     */
    @Unique
    private static int gtlitecore$logicalTrials(RecipeBuilder<?> builder)
    {
        long total = (long) ChancedOutputBatches.logicalTrials(builder.getChancedOutputs())
                + ChancedOutputBatches.logicalFluidTrials(builder.getChancedFluidOutputs());
        return (int) Math.min(total, ChancedOutputBatches.EXPANSION_BUDGET);
    }
}
