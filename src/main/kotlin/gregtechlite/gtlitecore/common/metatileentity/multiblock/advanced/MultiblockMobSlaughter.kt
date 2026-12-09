package gregtechlite.gtlitecore.common.metatileentity.multiblock.advanced

import gregtech.api.GTValues.MV
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.api.unification.material.Materials.Steel
import gregtech.client.renderer.ICubeRenderer
import gregtech.client.renderer.texture.Textures
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.conveyorCasings
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.MOB_COLLECTING_RECIPES
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.MOB_SLAUGHTERING_RECIPES
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.adapter.GTGlassCasing
import gregtechlite.gtlitecore.common.block.adapter.GTMetalCasing
import gregtechlite.gtlitecore.common.block.adapter.GTMultiblockCasing
import gregtechlite.gtlitecore.common.block.variant.ActiveUniqueCasing
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockMobSlaughter(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(MOB_COLLECTING_RECIPES, MOB_SLAUGHTERING_RECIPES), MV, setOf(UpgradeMode.CONVEYOR_CASING))
{
    init
    {
        recipeMapWorkable = LargeMachineRecipeLogic(this, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT_AFTER,
            eutMultiplier = 0.9,
            parallelBase  = 8,
            parallelTiers = setOf(UpgradeMode.CONVEYOR_CASING),
            durationBonus = 2.0,
            durationTiers = setOf(UpgradeMode.CONVEYOR_CASING)))
    }

    companion object
    {
        private val casingState = GTMetalCasing.STEEL_SOLID.state
        private val secondCasingState = GTMultiblockCasing.GRATE_CASING.state
        private val uniqueCasingState = ActiveUniqueCasing.CRUSHING_WHEEL.state

        private val glassState = GTGlassCasing.TEMPERED_GLASS.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockMobSlaughter(metaTileEntityId)

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("FCCCF", "FDCDF", "FGGGF", "FGGGF", "FDCDF")
        .aisle("CCCCC", "DWWWD", "G###G", "G###G", "DCCCD")
        .aisle("CCCCC", "OWWWO", "G###G", "G###G", "CCCCC")
        .aisle("CCCCC", "DWWWD", "G###G", "G###G", "DCCCD")
        .aisle("FCCCF", "FDSDF", "FGGGF", "FGGGF", "FDCDF")
        .where('S', selfPredicate())
        .where('C', states(casingState)
            .setMinGlobalLimited(9)
            .or(autoAbilities()))
        .where('D', states(secondCasingState))
        .where('W', states(uniqueCasingState))
        .where('G', states(glassState))
        .where('F', frames(Steel))
        .where('O', conveyorCasings(starterTier))
        .where('#', air())
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = Textures.SOLID_STEEL_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = GTLiteOverlays.LARGE_SLAUGHTER_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, player: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addOverclockInfo(OverclockMode.PERFECT_AFTER)
            addParallelInfo(8, UpgradeMode.CONVEYOR_CASING)
            addDurationInfo(200, UpgradeMode.CONVEYOR_CASING)
            addEnergyInfo(10)
        }
    }

    override fun canBeDistinct(): Boolean = true
}