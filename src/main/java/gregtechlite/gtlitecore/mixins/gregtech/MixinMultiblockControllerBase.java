package gregtechlite.gtlitecore.mixins.gregtech;

import com.llamalad7.mixinextras.sugar.Local;
import gregtech.api.metatileentity.multiblock.MultiblockControllerBase;
import gregtech.api.pattern.BlockPattern;
import gregtech.api.pattern.MultiblockShapeInfo;
import gregtech.api.pattern.PatternMatchContext;
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController;
import gregtechlite.gtlitecore.api.pattern.BlockPatterns;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = MultiblockControllerBase.class, remap = false)
public abstract class MixinMultiblockControllerBase
{
    @Shadow
    public @Nullable BlockPattern structurePattern;

    @Inject(method = "checkStructurePattern",
            at = @At("TAIL"))
    private void gtlitecore$refreshComponentTiers(CallbackInfo ci, @Local @Nullable PatternMatchContext context)
    {
        if (context != null && ((Object) (this)) instanceof LargeMachineMultiblockController controller)
            controller.refreshComponentTiers(context);
    }

    @Inject(method = "getMatchingShapes()Ljava/util/List;",
            at = @At(value = "INVOKE",
                     target = "Lgregtech/api/metatileentity/multiblock/MultiblockControllerBase;repetitionDFS(Ljava/util/List;[[ILjava/util/Stack;)Ljava/util/List;"),
            cancellable = true)
    private void injectMatchingShapes(CallbackInfoReturnable<List<MultiblockShapeInfo>> cir)
    {
        // noinspection ConstantConditions
        cir.setReturnValue(BlockPatterns.INSTANCE.getMatchingShapes(structurePattern));
    }
}
