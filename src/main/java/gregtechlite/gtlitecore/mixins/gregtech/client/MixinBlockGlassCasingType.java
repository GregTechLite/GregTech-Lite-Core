package gregtechlite.gtlitecore.mixins.gregtech.client;

import gregtech.api.GTValues;
import gregtech.common.blocks.BlockGlassCasing;
import gregtechlite.gtlitecore.api.block.attribute.StateTier;
import net.minecraft.util.IStringSerializable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BlockGlassCasing.CasingType.class)
public abstract class MixinBlockGlassCasingType implements IStringSerializable, StateTier
{
    @SuppressWarnings("AddedMixinMembersNamePattern")
    @Unique
    @Override
    public int getTier()
    {
        return switch (getName())
        {
            case ("fusion_glass")    -> GTValues.ZPM;
            case ("laminated_glass") -> GTValues.IV;
            case ("cleanroom_glass") -> GTValues.MV;
            default                  -> GTValues.HV;
        };
    }

    @Shadow
    public abstract String getName();
}
