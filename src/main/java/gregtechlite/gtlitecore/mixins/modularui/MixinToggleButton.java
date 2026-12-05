package gregtechlite.gtlitecore.mixins.modularui;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.widgets.ToggleButton;
import gregtechlite.gtlitecore.mixins.hooks.Compat;
import org.jetbrains.annotations.ApiStatus.ScheduledForRemoval;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@ScheduledForRemoval(inVersion = "Change gregtech to our forked version and update modular ui to latest version")
@Deprecated
@Compat(modId = { "modularui:3.1.6", "gregtech" })
@Mixin(value = ToggleButton.class, remap = false)
public abstract class MixinToggleButton
{
    @Shadow
    public abstract ToggleButton backgroundOverlay(IDrawable... selectedBackground);

    @Shadow
    public abstract ToggleButton hoverBackgroundOverlay(IDrawable... selectedHoverBackground);

    /**
     * The state backgrounds of {@link ToggleButton} is renamed to {@code backgroundOverlay}
     * and dropped single param versions, so we readded it to make compatible with GTCEu.
     *
     * @author Magic_Sweepy
     */
    @Unique
    public ToggleButton background(IDrawable... selectedBackground)
    {
        return backgroundOverlay(selectedBackground);
    }

    /**
     * The state backgrounds of {@link ToggleButton} is renamed to {@code hoverBackgroundOverlay}
     * and dropped single param versions, so we readded it to make compatible with GTCEu.
     *
     * @author Magic_Sweepy
     */
    @Unique
    public ToggleButton hoverBackground(IDrawable... selectedHoverBackground)
    {
        return hoverBackgroundOverlay(selectedHoverBackground);
    }
}
