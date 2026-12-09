package gregtechlite.gtlitecore.common.metatileentity.multiblock

import gregtech.api.GTValues.IV
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.client.renderer.ICubeRenderer
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.borosilicateGlasses
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.motorCasings
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.pumpCasings
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.SONICATION_RECIPES
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.adapter.GTBoilerCasing
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockSonicator(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(SONICATION_RECIPES), IV, setOf(UpgradeMode.MOTOR_CASING, UpgradeMode.PUMP_CASING, UpgradeMode.BOROSILICATE_GLASS))
{
    init
    {
        recipeMapWorkable = LargeMachineRecipeLogic(this, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT_AFTER,
            eutMultiplier = 0.8,
            parallelBase  = 4,
            parallelTiers = setOf(UpgradeMode.VOLTAGE_TIER),
            durationBonus = 2.5,
            durationTiers = setOf(UpgradeMode.MOTOR_CASING, UpgradeMode.PUMP_CASING)))
    }

    companion object
    {
        private val casingState = MetalCasing.COBALT_BRASS.state
        private val pipeCasingState = GTBoilerCasing.TITANIUM_PIPE.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockSonicator(metaTileEntityId)

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("CCCCC", "CCCCC", "CCCCC", "     ")
        .aisle("CCCCC", "C###C", "CGGGC", "     ")
        .aisle("CCCCC", "C#M#C", "CGQGC", "  P  ")
        .aisle("CCCCC", "C###C", "CGGGC", "  P  ")
        .aisle("CCCCC", "CCCCC", "CCCCC", "  P  ")
        .aisle(" CCC ", " CPC ", " CQC ", "  P  ")
        .aisle(" CCC ", " CSC ", " CCC ", "     ")
        .where('S', selfPredicate())
        .where('C', states(casingState)
            .setMinGlobalLimited(46)
            .or(autoAbilities()))
        .where('P', states(pipeCasingState))
        .where('M', motorCasings(starterTier))
        .where('Q', pumpCasings(starterTier))
        .where('G', borosilicateGlasses(starterTier))
        .where('#', air())
        .where(' ', any())
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = GTLiteOverlays.COBALT_BRASS_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer =  GTLiteOverlays.SONICATOR_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, world: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addDescriptionLine("gtlitecore.machine.sonicator.tooltip.1")
            addOverclockInfo(OverclockMode.PERFECT_AFTER)
            addParallelInfo(4, UpgradeMode.VOLTAGE_TIER)
            addDurationInfo(250, UpgradeMode.MOTOR_CASING, UpgradeMode.PUMP_CASING)
            addEnergyInfo(20)
        }
    }

    override fun canBeDistinct() = true
}