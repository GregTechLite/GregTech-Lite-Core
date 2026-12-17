package gregtechlite.gtlitecore.common.metatileentity.multiblock

import gregtech.api.GTValues.LuV
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.client.renderer.ICubeRenderer
import gregtech.client.utils.TooltipHelper
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.emitterCasings
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.pumpCasings
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.sensorCasings
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.CRYSTALLIZATION_RECIPES
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.LASER_CVD_RECIPES
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.MOLECULAR_BEAM_RECIPES
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.SONICATION_RECIPES
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.HastelloyX
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.variant.GlassCasing
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import gregtechlite.gtlitecore.common.block.variant.MultiblockCasing
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockLaserInducedCVDUnit(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(LASER_CVD_RECIPES, CRYSTALLIZATION_RECIPES, MOLECULAR_BEAM_RECIPES, SONICATION_RECIPES), LuV, setOf(UpgradeMode.EMITTER_CASING, UpgradeMode.PUMP_CASING, UpgradeMode.SENSOR_CASING))
{
    init
    {
        recipeMapWorkable = LargeMachineRecipeLogic(this, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT_AFTER,
            eutMultiplier = 0.65,
            parallelBase  = 8,
            parallelTiers = setOf(UpgradeMode.PUMP_CASING),
            durationBonus = 4.0,
            durationTiers = setOf(UpgradeMode.EMITTER_CASING, UpgradeMode.SENSOR_CASING)))
    }

    companion object
    {
        private val casingState = MetalCasing.HASTELLOY_X.state
        private val secondCasingState = MultiblockCasing.SUBSTRATE_CASING.state
        private val glassState = GlassCasing.ZBLAN.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockLaserInducedCVDUnit(metaTileEntityId)

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("   CCCCC", "   CGGGC", "   CGGGC", "   CGGGC", "    CCC ")
        .aisle("CCCCCCCC", "CCCFDDDF", "CCCF###F", "CCCF###F", "    FFF ")
        .aisle("CCCCCCCC", "CPCFDDDF", "CPRG###T", "CCCF###F", "    FFF ")
        .aisle("CCCCCCCC", "CCCFDDDF", "CSCF###F", "CCCF###F", "    FFF ")
        .aisle("   CCCCC", "   CGGGC", "   CGGGC", "   CGGGC", "    CCC ")
        .where('S', selfPredicate())
        .where('C', states(casingState)
            .setMinGlobalLimited(60)
            .or(autoAbilities()))
        .where('D', states(secondCasingState))
        .where('G', states(glassState))
        .where('F', frames(HastelloyX))
        .where('R', emitterCasings(starterTier))
        .where('P', pumpCasings(starterTier))
        .where('T', sensorCasings(starterTier))
        .where('#', air())
        .where(' ', any())
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = GTLiteOverlays.HASTELLOY_X_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = GTLiteOverlays.CVD_UNIT_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, world: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addDescriptionLine("gtlitecore.machine.laser_induced_cvd_unit.tooltip.1",
                               "gtlitecore.machine.laser_induced_cvd_unit.tooltip.2")
            addOverclockInfo(OverclockMode.PERFECT_AFTER)
            addParallelInfo(8, UpgradeMode.PUMP_CASING)
            addDurationInfo(400, UpgradeMode.EMITTER_CASING, UpgradeMode.SENSOR_CASING)
            addEnergyInfo(35)
            addDescriptionLine(if (TooltipHelper.isCtrlDown())
            {
                "gtlitecore.machine.laser_induced_cvd_unit.tooltip.3"
            } else
            {
                "gregtech.tooltip.hold_ctrl"
            })
        }
    }

    override fun canBeDistinct() = true
}