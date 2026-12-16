package gregtechlite.gtlitecore.mixins.minecraft.client;

import gregtechlite.gtlitecore.mixins.hooks.DarkModeTextPatch;
import net.minecraft.client.gui.FontRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(FontRenderer.class)
public abstract class MixinFontRenderer
{
    /**
     * @reason Lighten dark text rendered while drawing a container's foreground layer.
     * @author Magic_Sweepy
     */
    @SuppressWarnings("all")
    @ModifyVariable(method = "drawString(Ljava/lang/String;FFIZ)I",
                    at = @At("HEAD"),
                    argsOnly = true,
                    index = 4)
    private int gtlitecore$fixDarkUITextColor(int color)
    {
        return DarkModeTextPatch.fixColor(color);
    }
}
