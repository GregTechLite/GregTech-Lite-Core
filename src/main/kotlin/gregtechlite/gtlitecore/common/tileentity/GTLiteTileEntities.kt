package gregtechlite.gtlitecore.common.tileentity

import gregtechlite.gtlitecore.GTLiteMod
import net.minecraftforge.fml.common.registry.GameRegistry

object GTLiteTileEntities
{
    fun init()
    {
        GameRegistry.registerTileEntity(TileEntityBlockcrate::class.java, GTLiteMod.id("bottlecrate"))
    }
}