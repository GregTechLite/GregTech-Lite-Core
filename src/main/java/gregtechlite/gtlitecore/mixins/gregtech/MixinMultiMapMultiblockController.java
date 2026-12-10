package gregtechlite.gtlitecore.mixins.gregtech;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.widgets.CycleButtonWidget;
import gregtech.api.metatileentity.multiblock.MultiMapMultiblockController;
import gregtech.api.metatileentity.multiblock.RecipeMapMultiblockController;
import gregtech.api.metatileentity.multiblock.ui.MultiblockUIFactory;
import gregtech.api.mui.GTGuiTextures;
import gregtech.api.recipes.RecipeMap;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.lang3.ArrayUtils;
import org.jetbrains.annotations.ApiStatus.ScheduledForRemoval;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@ScheduledForRemoval(inVersion = "Change gregtech to our forked version")
@Deprecated
@Mixin(value = MultiMapMultiblockController.class, remap = false)
public abstract class MixinMultiMapMultiblockController extends RecipeMapMultiblockController
{
    public MixinMultiMapMultiblockController(ResourceLocation metaTileEntityId, RecipeMap<?> recipeMap)
    {
        super(metaTileEntityId, recipeMap);
    }

    @SuppressWarnings("UnstableApiUsage")
    @Inject(method = "createUIFactory",
            at = @At("RETURN"))
    private void gtlitecore$fixRecipeMapFlexButton(CallbackInfoReturnable<MultiblockUIFactory> cir)
    {
        cir.getReturnValue().createFlexButton((guiData, syncManager) -> {
            RecipeMap<?>[] recipeMaps = getAvailableRecipeMaps();
            if (ArrayUtils.getLength(recipeMaps) <= 1)
                return null;

            IntSyncValue activeMapIndex = new IntSyncValue(this::getRecipeMapIndex, this::setRecipeMapIndex);

            return new CycleButtonWidget()
                    .overlay(GTGuiTextures.BUTTON_MULTI_MAP)
                    .background(GTGuiTextures.BUTTON)
                    .disableHoverBackground()
                    .value(activeMapIndex)
                    .length(recipeMaps.length)
                    .tooltipBuilder(tooltip -> {
                        RecipeMap<?> map = recipeMaps[activeMapIndex.getIntValue()];
                        tooltip.addLine(IKey.comp(IKey.lang("gregtech.multiblock.multiple_recipemaps.header"),
                                IKey.SPACE, IKey.lang(map.getTranslationKey())));
                    });
        });
    }

    @Shadow
    public abstract RecipeMap<?>[] getAvailableRecipeMaps();

    @Shadow
    public abstract int getRecipeMapIndex();

    @Shadow
    public abstract void setRecipeMapIndex(int index);
}