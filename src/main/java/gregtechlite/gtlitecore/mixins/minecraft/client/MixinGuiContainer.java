package gregtechlite.gtlitecore.mixins.minecraft.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gregtechlite.gtlitecore.mixins.hooks.DarkModeTextPatch;
import net.minecraft.client.gui.inventory.GuiContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiContainer.class)
public abstract class MixinGuiContainer
{
    /**
     * @reason Only container foreground text should be corrected, so the context is enabled around this call.
     */
    @SuppressWarnings("all")
    @WrapOperation(method = "drawScreen",
                   at = @At(value = "INVOKE",
                            target = "Lnet/minecraft/client/gui/inventory/GuiContainer;drawGuiContainerForegroundLayer(II)V"))
    private void gtlitecore$wrapForegroundLayer(GuiContainer instance, int mouseX, int mouseY, Operation<Void> original)
    {
        DarkModeTextPatch.beginContainerForeground();
        try
        {
            original.call(instance, mouseX, mouseY);
        }
        finally
        {
            DarkModeTextPatch.endContainerForeground();
        }
    }
}
