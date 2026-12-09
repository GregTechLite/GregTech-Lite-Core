package gregtechlite.gtlitecore.common.metatileentity.multiblock.advanced

import gregtech.api.GTValues.EV
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.metatileentity.multiblock.MultiblockAbility.MUFFLER_HATCH
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.client.renderer.ICubeRenderer
import gregtech.common.blocks.BlockFireboxCasing
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.motorCasings
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.BURNER_REACTOR_RECIPES
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.ROASTER_RECIPES
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.IncoloyMA813
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.adapter.GTBoilerCasing
import gregtechlite.gtlitecore.common.block.adapter.GTFireboxCasing
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.world.World
import net.minecraftforge.common.property.IExtendedBlockState
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockBurnerReactor(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(BURNER_REACTOR_RECIPES, ROASTER_RECIPES), EV, setOf(UpgradeMode.MOTOR_CASING))
{
    init
    {
        recipeMapWorkable = LargeMachineRecipeLogic(this, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT_AFTER,
            eutMultiplier = 0.75,
            parallelBase  = 16,
            parallelTiers = setOf(UpgradeMode.MOTOR_CASING),
            durationBonus = 3.5,
            durationTiers = setOf(UpgradeMode.VOLTAGE_TIER)))
    }

    companion object
    {
        private val casingState = MetalCasing.INCOLOY_MA813.state
        private val pipeCasingState = GTBoilerCasing.TITANIUM_PIPE.state
        private val fireboxCasingState = GTFireboxCasing.TITANIUM_FIREBOX.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockBurnerReactor(metaTileEntityId)

    override fun onRemoval()
    {
        super.onRemoval()
        if (!world.isRemote && isStructureFormed)
            disableFireboxAsActive()
    }

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("     ", "     ", " P P ", " P P ", " P P ")
        .aisle("F   F", "FBBBF", "XPXPX", "XXXXX", " P P ")
        .aisle("     ", "XBBBX", "XPNPX", "XPMPX", " P P ")
        .aisle("F   F", "FBBBF", "XXSXX", "XXXXX", "     ")
        .where('S', selfPredicate())
        .where('X', states(casingState)
            .setMinGlobalLimited(14)
            .or(autoAbilities(true, true, true, true, true, true, false)))
        .where('P', states(pipeCasingState))
        .where('B', states(fireboxCasingState))
        .where('F', frames(IncoloyMA813))
        .where('M', abilities(MUFFLER_HATCH))
        .where('N', motorCasings(starterTier))
        .where(' ', any())
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = GTLiteOverlays.INCOLOY_MA813_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = GTLiteOverlays.LARGE_BURNER_REACTOR_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, player: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addOverclockInfo(OverclockMode.PERFECT_AFTER)
            addParallelInfo(16, UpgradeMode.MOTOR_CASING)
            addDurationInfo(350, UpgradeMode.VOLTAGE_TIER)
            addEnergyInfo(25)
        }
    }

    override fun canBeDistinct() = true

    private fun disableFireboxAsActive()
    {
        val centerPos = pos.offset(frontFacing.opposite).down()
        for (x in -1..1)
        {
            for (z in -1..1)
            {
                val blockPos = centerPos.add(x, 0, z)
                var blockState = world.getBlockState(blockPos)
                if (blockState.block is BlockFireboxCasing)
                {
                    blockState = (blockState as IExtendedBlockState).withProperty(BlockFireboxCasing.ACTIVE, false)
                    world.setBlockState(blockPos, blockState)
                }
            }
        }
    }
}