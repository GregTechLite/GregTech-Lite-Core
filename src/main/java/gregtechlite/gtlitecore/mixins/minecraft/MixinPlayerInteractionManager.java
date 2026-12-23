package gregtechlite.gtlitecore.mixins.minecraft;

import gregtechlite.gtlitecore.common.item.ToolEventHandlers;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.PlayerInteractionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerInteractionManager.class)
public abstract class MixinPlayerInteractionManager
{
    @Shadow
    public EntityPlayerMP player;

    /**
     * Called when the client aborts digging, i.e. the player released the attack key or changed target.
     */
    @Inject(method = "cancelDestroyingBlock",
            at = @At("TAIL"))
    private void gtlitecore$cancelLaserMining(CallbackInfo ci)
    {
        ToolEventHandlers.INSTANCE.cancelLaserMining(player);
    }
}
