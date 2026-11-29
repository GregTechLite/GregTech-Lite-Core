package gregtechlite.gtlitecore.mixins.gregtech;

import gregtech.api.capability.IMultipleTankHandler;
import gregtech.api.capability.INotifiableHandler;
import gregtech.api.capability.impl.FluidTankList;
import gregtech.api.metatileentity.multiblock.AbilityInstances;
import gregtech.api.metatileentity.multiblock.IMultiblockAbilityPart;
import gregtech.api.metatileentity.multiblock.MultiblockAbility;
import gregtech.api.metatileentity.multiblock.MultiblockControllerBase;
import gregtech.common.metatileentities.multi.multiblockpart.MetaTileEntityMultiblockNotifiablePart;
import gregtech.common.metatileentities.multi.multiblockpart.MetaTileEntityMultiblockPart;
import gregtechlite.gtlitecore.api.capability.MultipleNotifiableHandler;
import gregtechlite.gtlitecore.mixins.hooks.Implemented;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.IFluidTank;
import org.jetbrains.annotations.ApiStatus.ScheduledForRemoval;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.ArrayList;
import java.util.List;

@ScheduledForRemoval(inVersion = "Change gregtech to our forked version")
@Deprecated
@Implemented(at = "https://github.com/GregTechCEu/GregTech/pull/2769")
@Mixin(value = MetaTileEntityMultiblockNotifiablePart.class, remap = false)
public abstract class MixinMetaTileEntityMultiblockNotifiablePart extends MetaTileEntityMultiblockPart
{
    @Shadow
    protected @Final boolean isExportHatch;

    public MixinMetaTileEntityMultiblockNotifiablePart(ResourceLocation metaTileEntityId, int tier)
    {
        super(metaTileEntityId, tier);
    }

    /**
     * @author Magic_Sweepy
     * @reason Let {@link #addToMultiBlock} method read {@link #gtlitecore$getPartHandlers} to process dual handlers.
     */
    @Overwrite
    @Override
    public void addToMultiBlock(MultiblockControllerBase controllerBase)
    {
        super.addToMultiBlock(controllerBase);
        var handlerList = gtlitecore$getPartHandlers();
        for (INotifiableHandler handler : handlerList)
        {
            handler.addNotifiableMetaTileEntity(controllerBase);
            handler.addToNotifiedList(this, handler, isExportHatch);
        }
    }

    /**
     * @author Magic_Sweepy
     * @reason Let {@link #removeFromMultiBlock} method read {@link #gtlitecore$getPartHandlers} to process dual handlers.
     */
    @Overwrite
    @Override
    public void removeFromMultiBlock(MultiblockControllerBase controllerBase)
    {
        super.removeFromMultiBlock(controllerBase);
        var handlerList = gtlitecore$getPartHandlers();
        for (INotifiableHandler handler : handlerList)
        {
            handler.removeNotifiableMetaTileEntity(controllerBase);
        }
    }

    @Unique
    private List<INotifiableHandler> gtlitecore$getPartHandlers()
    {
        var notifiableHandlers = new ArrayList<INotifiableHandler>();
        if (this instanceof IMultiblockAbilityPart<?> abilityPart)
        {
            var abilities = abilityPart.getAbilities();
            for (MultiblockAbility<?> ability : abilities)
            {
                var instances = new AbilityInstances(ability);
                abilityPart.registerAbilities(instances);
                for (Object handler : instances)
                {
                    switch (handler)
                    {
                        case MultipleNotifiableHandler notifiableHandler ->
                                notifiableHandlers.addAll(notifiableHandler.getBackingNotifiers());
                        case IMultipleTankHandler      tankHandler       ->
                        {
                            for (IFluidTank tank : tankHandler.getFluidTanks())
                            {
                                var notifiableTank = gtlitecore$unwrapTank(tank);
                                if (notifiableTank != null)
                                    notifiableHandlers.add(notifiableTank);
                            }
                        }
                        case null                                        -> {}
                        default                                          ->
                        {
                            var notifiableHandler = gtlitecore$unwrapTank(handler);
                            if (notifiableHandler != null)
                                notifiableHandlers.add(notifiableHandler);
                        }
                    }
                }
            }
        }
        else
        {
            for (INotifiableHandler notifier : getItemHandlers())
            {
                if (notifier.size() > 0)
                {
                    notifiableHandlers.add(notifier);
                }
            }

            if (this.fluidInventory.getTankProperties().length > 0)
            {
                var fluidTankList = getFluidHandlers();
                if (fluidTankList != null)
                {
                    for (IFluidTank fluidTank : fluidTankList)
                    {
                        var notifiableTank = gtlitecore$unwrapTank(fluidTank);
                        if (notifiableTank != null)
                        {
                            notifiableHandlers.add(notifiableTank);
                        }
                    }
                }
            }
        }

        return notifiableHandlers;
    }

    /**
     * Resolve the underlying notifiable handler from a tank entry, unwrapping
     * {@link IMultipleTankHandler.ITankEntry} wrappers (such as the ones registered by
     * {@code MetaTileEntityMultiFluidHatch}) back to their delegate tank.
     */
    @Unique
    private static @Nullable INotifiableHandler gtlitecore$unwrapTank(Object handler)
    {
        if (handler instanceof IMultipleTankHandler.ITankEntry tankEntry)
        {
            handler = tankEntry.getDelegate();
        }
        return handler instanceof INotifiableHandler notifiableHandler ? notifiableHandler : null;
    }

    @Shadow
    protected abstract List<INotifiableHandler> getItemHandlers();

    @Shadow
    protected abstract @Nullable FluidTankList getFluidHandlers();
}
