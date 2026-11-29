package gregtechlite.gtlitecore.mixins.gregtech;

import appeng.api.networking.crafting.ICraftingPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.crafting.ICraftingProviderHelper;
import appeng.helpers.ICustomNameObject;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.MetaTileEntityHolder;
import gregtechlite.gtlitecore.api.metatileentity.sync.MetaTileEntitySyncer;
import gregtechlite.gtlitecore.api.metatileentity.sync.SyncedMetaTileEntity;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.network.PacketBuffer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MetaTileEntityHolder.class, remap = false)
public abstract class MixinMetaTileEntityHolder implements ICraftingProvider, ICustomNameObject
{
    @Shadow
    MetaTileEntity metaTileEntity;

    @Shadow
    private @Nullable String customName;

    @Inject(method = "writeInitialSyncData",
            at = @At("RETURN"))
    private void gtlitecore$syncWriteInitialSyncData(PacketBuffer buf, CallbackInfo ci)
    {
        if (metaTileEntity instanceof SyncedMetaTileEntity syncedMTE)
        {
            syncedMTE.getSyncer().writeInitialSync(buf);
        }
    }

    @Inject(method = "receiveInitialSyncData",
            at = @At("RETURN"))
    private void gtlitecore$syncReceiveInitialSyncData(PacketBuffer buf, CallbackInfo ci)
    {
        if (metaTileEntity instanceof SyncedMetaTileEntity syncedMTE)
        {
            syncedMTE.getSyncer().receiveInitialSync(buf);
        }
    }

    @Inject(method = "receiveCustomData",
            at = @At("HEAD"),
            cancellable = true)
    private void gtlitecore$syncReceiveCustomData(int discriminator, PacketBuffer buffer, CallbackInfo ci)
    {
        if (metaTileEntity instanceof SyncedMetaTileEntity syncedMTE && discriminator == MetaTileEntitySyncer.SYNC_CODE)
        {
            syncedMTE.getSyncer().receiveCustomData(buffer);
            ci.cancel();
        }
    }

    @Unique
    @Override
    public void provideCrafting(ICraftingProviderHelper craftingTracker)
    {
        if (metaTileEntity instanceof ICraftingProvider craftingProvider)
        {
            craftingProvider.provideCrafting(craftingTracker);
        }
    }

    @Unique
    @Override
    public boolean pushPattern(ICraftingPatternDetails patternDetails, InventoryCrafting table)
    {
        return metaTileEntity instanceof ICraftingProvider craftingProvider
                && craftingProvider.pushPattern(patternDetails, table);
    }

    @Unique
    @Override
    public boolean isBusy()
    {
        return metaTileEntity instanceof ICraftingProvider craftingProvider && craftingProvider.isBusy();
    }

    @Unique
    @Override
    public String getCustomInventoryName()
    {
        return customName == null ? "" : customName;
    }

    @Unique
    @Override
    public boolean hasCustomInventoryName()
    {
        return customName != null && !customName.isEmpty();
    }

    @Shadow
    public abstract void setCustomName(String name);
}
