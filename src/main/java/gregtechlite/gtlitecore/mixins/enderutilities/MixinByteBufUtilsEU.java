package gregtechlite.gtlitecore.mixins.enderutilities;

import fi.dy.masa.enderutilities.network.message.ByteBufUtilsEU;
import gregtech.api.items.toolitem.ItemGTToolbelt;
import io.netty.buffer.ByteBuf;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ByteBufUtilsEU.class)
public abstract class MixinByteBufUtilsEU
{
    @Unique
    private static final String gtlitecore$SHARE_TAG_KEY = "NBT";

    @Unique
    private static final String gtlitecore$SHARE_TAG_CAP_KEY = "Cap";

    @SuppressWarnings("unchecked")
    @Inject(method = "readItemStackFromBuffer",
            at = @At("RETURN"),
            remap = false)
    private static void gtlitecore$applyShareTag(ByteBuf buf, CallbackInfoReturnable<ItemStack> cir)
    {
        ItemStack stack = cir.getReturnValue();
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemGTToolbelt))
            return;

        NBTTagCompound shareTag = stack.getTagCompound();
        if (shareTag == null || !shareTag.hasKey(gtlitecore$SHARE_TAG_KEY, Constants.NBT.TAG_COMPOUND))
            return;

        stack.getItem().readNBTShareTag(stack, shareTag);

        if (shareTag.hasKey(gtlitecore$SHARE_TAG_CAP_KEY, Constants.NBT.TAG_COMPOUND))
        {
            IItemHandler handler = stack.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
            if (handler instanceof INBTSerializable<?> nbtHandler)
            {
                ((INBTSerializable<NBTTagCompound>) nbtHandler).deserializeNBT(
                        shareTag.getCompoundTag(gtlitecore$SHARE_TAG_CAP_KEY));
            }
        }
    }
}
