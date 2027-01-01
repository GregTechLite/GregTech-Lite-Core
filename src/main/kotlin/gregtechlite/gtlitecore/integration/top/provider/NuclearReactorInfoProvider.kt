package gregtechlite.gtlitecore.integration.top.provider

import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.util.TextComponentUtil.translationWithColor
import gregtechlite.gtlitecore.api.MOD_ID
import gregtechlite.gtlitecore.api.capability.logic.NuclearReactorConstants
import gregtechlite.gtlitecore.common.metatileentity.multiblock.generator.MultiblockNuclearReactor
import mcjty.theoneprobe.api.IProbeHitData
import mcjty.theoneprobe.api.IProbeInfo
import mcjty.theoneprobe.api.IProbeInfoProvider
import mcjty.theoneprobe.api.ProbeMode
import net.minecraft.block.state.IBlockState
import net.minecraft.entity.player.EntityPlayer
import net.minecraft.util.text.TextFormatting
import net.minecraft.world.World

class NuclearReactorInfoProvider : IProbeInfoProvider
{
    override fun addProbeInfo(mode: ProbeMode,
                              info: IProbeInfo,
                              player: EntityPlayer,
                              worldIn: World,
                              state: IBlockState,
                              data: IProbeHitData)
    {
        if (!state.block.hasTileEntity(state))
            return
        val tile = worldIn.getTileEntity(data.pos) ?: return
        if (tile !is IGregTechTileEntity)
            return
        val mte = tile.metaTileEntity ?: return
        if (mte !is MultiblockNuclearReactor)
            return
        if (!mte.isStructureFormed)
        {
            info.text("{*gregtech.multiblock.invalid_structure*}")
            return
        }

        val temperature = mte.reactorTemperature
        val target = mte.reactorTargetTemperature
        info.text(translationWithColor(
            TextFormatting.GRAY,
            "gtlitecore.top.nuclear_reactor.temperature",
            temperature.toLong(),
            target
        ).formattedText)
        info.text(translationWithColor(
            TextFormatting.GRAY,
            "gtlitecore.top.nuclear_reactor.heat",
            mte.reactorCoreHeat.toLong()
        ).formattedText)
        if (mte.reactorSupercritical)
        {
            info.text(translationWithColor(
                TextFormatting.AQUA,
                "gtlitecore.top.nuclear_reactor.mode.supercritical",
                mte.reactorParallelLimit
            ).formattedText)
        }
        else
        {
            info.text(translationWithColor(
                TextFormatting.GRAY,
                "gtlitecore.top.nuclear_reactor.mode.overheat",
                mte.reactorParallelLimit
            ).formattedText)
        }

        val total = mte.reactorBatchTotalEnergy
        val remaining = mte.reactorBatchRemainingEnergy
        val progress = if (total > 0.0)
            ((1.0 - remaining / total) * 100.0).toInt().coerceIn(0, 100)
        else
            0
        info.text(translationWithColor(
            TextFormatting.GRAY,
            "gtlitecore.top.nuclear_reactor.batch",
            mte.reactorBatchRods,
            progress
        ).formattedText)
        info.progress(progress, 100, info.defaultProgressStyle()
            .suffix(" / 100%")
            .filledColor(0xFF4CBB17.toInt())
            .alternateFilledColor(0xFF4CBB17.toInt())
            .borderColor(0xFF555555.toInt()))

        if (mte.reactorMeltdown)
        {
            info.text(TextFormatting.DARK_RED.toString() +
                      "{*gtlitecore.machine.nuclear_reactor.warning.meltdown*}")
        }
        if (temperature >= NuclearReactorConstants.SAFETY_TEMPERATURE)
        {
            info.text(TextFormatting.RED.toString() +
                      "{*gtlitecore.machine.nuclear_reactor.warning.safety*}")
        }
    }

    override fun getID(): String = "${MOD_ID}:nuclear_reactor_provider"
}
