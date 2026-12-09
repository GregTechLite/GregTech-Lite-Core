package gregtechlite.gtlitecore.common.metatileentity.multiblock.advanced

import codechicken.lib.render.CCRenderState
import codechicken.lib.vec.Matrix4
import gregtech.api.GTValues.HV
import gregtech.api.metatileentity.IFastRenderMetaTileEntity
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.api.recipes.RecipeMaps.CHEMICAL_BATH_RECIPES
import gregtech.api.recipes.RecipeMaps.CRACKING_RECIPES
import gregtech.api.recipes.RecipeMaps.ORE_WASHER_RECIPES
import gregtech.api.util.RelativeDirection
import gregtech.client.renderer.ICubeRenderer
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.pumpCasings
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.CATALYTIC_REFORMER_RECIPES
import gregtechlite.gtlitecore.client.renderer.handler.world.OreWasherWaterRenderer
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.adapter.GTBoilerCasing
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.util.math.AxisAlignedBB
import net.minecraft.util.math.BlockPos
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockOreWasher(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(ORE_WASHER_RECIPES, CHEMICAL_BATH_RECIPES, CRACKING_RECIPES, CATALYTIC_REFORMER_RECIPES), HV, setOf(UpgradeMode.PUMP_CASING)), IFastRenderMetaTileEntity
{
    init
    {
        recipeMapWorkable = LargeMachineRecipeLogic(this, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT_AFTER,
            eutMultiplier = 0.8,
            parallelBase  = 16,
            parallelTiers = setOf(UpgradeMode.PUMP_CASING),
            durationBonus = 3.0,
            durationTiers = setOf(UpgradeMode.VOLTAGE_TIER)))
    }

    companion object
    {
        private val casingState = MetalCasing.GRISIUM.state
        private val pipeCasingState = GTBoilerCasing.TITANIUM_PIPE.state

        private val waterPoses = buildList {
            for (aisle in 1..5)
            {
                add(BlockPos(0, 0, aisle - 6))
                for (char in 1..3)
                    add(BlockPos(char - 2, 1, aisle - 6))
            }
        }
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockOreWasher(metaTileEntityId)

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("CCCCC", "CCCCC", "CCCCC")
        .aisle("CCCCC", "CQ QC", "C   C")
        .aisle("CCCCC", "CQ QC", "C   C")
        .aisle("CCCCC", "CQ QC", "C   C")
        .aisle("CCCCC", "CQ QC", "C   C")
        .aisle("CCCCC", "CQ QC", "C   C")
        .aisle("CCPCC", "CCSCC", "CCCCC")
        .where('S', selfPredicate())
        .where('C', states(casingState)
            .setMinGlobalLimited(9)
            .or(autoAbilities(true, true, true, true, true, true, false)))
        .where('Q', states(pipeCasingState))
        .where('P', pumpCasings(starterTier))
        .where(' ', any())
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun renderMetaTileEntityFast(renderState: CCRenderState, translation: Matrix4, partialTicks: Float)
    {
        if (isStructureFormed)
            OreWasherWaterRenderer.render(renderState, translation, world, pos, waterOffsets())
    }

    override fun getRenderBoundingBox(): AxisAlignedBB
    {
        var box = AxisAlignedBB(pos)
        for (offset in waterOffsets())
            box = box.union(AxisAlignedBB(pos.add(offset)))
        return box
    }

    private fun waterOffsets(): List<BlockPos>
        = waterPoses.map {
            RelativeDirection.setActualRelativeOffset(it.x, it.y, it.z, frontFacing.opposite, upwardsFacing, isFlipped,
                arrayOf(RelativeDirection.RIGHT, RelativeDirection.UP, RelativeDirection.BACK))
        }

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = GTLiteOverlays.GRISIUM_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = GTLiteOverlays.LARGE_ORE_WASHER_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, player: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addOverclockInfo(OverclockMode.PERFECT_AFTER)
            addParallelInfo(16, UpgradeMode.PUMP_CASING)
            addDurationInfo(300, UpgradeMode.VOLTAGE_TIER)
            addEnergyInfo(20)
        }
    }

    override fun canBeDistinct() = true
}