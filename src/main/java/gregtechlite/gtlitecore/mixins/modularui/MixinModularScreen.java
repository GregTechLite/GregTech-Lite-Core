package gregtechlite.gtlitecore.mixins.modularui;

import com.cleanroommc.modularui.screen.ModularScreen;
import gregtechlite.gtlitecore.mixins.hooks.DarkModeTextPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ModularScreen.class, remap = false)
public abstract class MixinModularScreen
{
    /**
     * @reason Lighten dark text drawn by Modular UI 2 widgets while the screen is rendered.
     * @author Magic_Sweepy
     */
    @Inject(method = "drawScreen", at = @At("HEAD"))
    private void gtlitecore$beginDarkUITextFix(CallbackInfo callbackInfo)
    {
        DarkModeTextPatch.beginModularScreen();
    }

    @Inject(method = "drawScreen", at = @At("RETURN"))
    private void gtlitecore$endDarkUITextFix(CallbackInfo callbackInfo)
    {
        DarkModeTextPatch.endModularScreen();
    }
}
