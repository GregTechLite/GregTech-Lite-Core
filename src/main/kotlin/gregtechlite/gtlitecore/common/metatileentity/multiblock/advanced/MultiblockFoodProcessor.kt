package gregtechlite.gtlitecore.common.metatileentity.multiblock.advanced

import gregtech.api.GTValues.LV
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.metatileentity.multiblock.MultiblockAbility.MUFFLER_HATCH
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.client.renderer.ICubeRenderer
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.pumpCasings
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.robotArmCasings
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.FOOD_PROCESSOR_RECIPES
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.MULTICOOKER_RECIPES
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.adapter.GTCleanroomCasing
import gregtechlite.gtlitecore.common.block.adapter.GTGlassCasing
import gregtechlite.gtlitecore.common.block.adapter.GTMultiblockCasing
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockFoodProcessor(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(FOOD_PROCESSOR_RECIPES, MULTICOOKER_RECIPES), LV, setOf(UpgradeMode.ROBOT_ARM_CASING, UpgradeMode.PUMP_CASING))
{
    init
    {
        recipeMapWorkable = LargeMachineRecipeLogic(this, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT,
            eutMultiplier = 0.7,
            parallelBase  = 8,
            parallelTiers = setOf(UpgradeMode.ROBOT_ARM_CASING),
            durationBonus = 2.5,
            durationTiers = setOf(UpgradeMode.PUMP_CASING)))
    }

    companion object
    {
        private val casingState = MetalCasing.BISMUTH_BRONZE.state
        private val secondCasingState = GTMultiblockCasing.GRATE_CASING.state
        private val thirdCasingState = GTCleanroomCasing.PLASCRETE.state
        private val glassState = GTGlassCasing.CLEANROOM_GLASS.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockFoodProcessor(metaTileEntityId)

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle(" CCC ", " CDC ", " CCC ", "     ")
        .aisle("CEEEC", "C###C", "C#P#C", " CCC ")
        .aisle("CEEEC", "DR#RD", "C###C", " COC ")
        .aisle("CEEEC", "C###C", "C###C", " CCC ")
        .aisle(" CSC ", " CGC ", " CCC ", "     ")
        .where('S', selfPredicate())
        .where('C', states(casingState)
            .setMinGlobalLimited(16)
            .or(autoAbilities(true, true, true, true, true, true, false)))
        .where('D', states(secondCasingState))
        .where('E', states(thirdCasingState))
        .where('G', states(glassState))
        .where('R', robotArmCasings(starterTier))
        .where('P', pumpCasings(starterTier))
        .where('O', abilities(MUFFLER_HATCH))
        .where('#', air())
        .where(' ', any())
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = GTLiteOverlays.BISMUTH_BRONZE_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = GTLiteOverlays.MULTICOOKER_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, player: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addOverclockInfo(OverclockMode.PERFECT)
            addParallelInfo(8, UpgradeMode.ROBOT_ARM_CASING)
            addDurationInfo(250, UpgradeMode.PUMP_CASING)
            addEnergyInfo(30)
        }
    }

    override fun canBeDistinct() = true

    override fun hasMufflerMechanics() = true
}