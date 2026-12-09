package gregtechlite.gtlitecore.common.metatileentity.multiblock.advanced

import gregtech.api.GTValues.EV
import gregtech.api.capability.IMufflerHatch
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.metatileentity.multiblock.MultiblockAbility
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.client.renderer.ICubeRenderer
import gregtech.client.renderer.texture.Textures
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.pumpCasings
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.BATH_CONDENSER_RECIPES
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.CRYOGENIC_REACTOR_RECIPES
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.HSLASteel
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.adapter.GTBoilerCasing
import gregtechlite.gtlitecore.common.block.adapter.GTMetalCasing
import gregtechlite.gtlitecore.common.block.adapter.GTMultiblockCasing
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockCryogenicReactor(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(CRYOGENIC_REACTOR_RECIPES, BATH_CONDENSER_RECIPES), EV, setOf(UpgradeMode.PUMP_CASING))
{
    init
    {
        recipeMapWorkable = LargeMachineRecipeLogic(this, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT_AFTER,
            eutMultiplier = 0.75,
            parallelBase  = 16,
            parallelTiers = setOf(UpgradeMode.PUMP_CASING),
            durationBonus = 3.5,
            durationTiers = setOf(UpgradeMode.VOLTAGE_TIER)))
    }

    companion object
    {
        private val casingState = MetalCasing.MONEL_500.state
        private val secondCasingState = GTMetalCasing.STEEL_SOLID.state
        private val thirdCasingState = GTMultiblockCasing.GRATE_CASING.state
        private val pipeCasingState = GTBoilerCasing.STEEL_PIPE.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockCryogenicReactor(metaTileEntityId)

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("   FF", "   DU", "   UU", "   DU", "   DD")
        .aisle("F  FF", "CCCDD", "CCQQU", "CCCDD", "   DD")
        .aisle("     ", "CCCC ", "CPQQ ", "CCCC ", "     ")
        .aisle("F  F ", "CCCC ", "CSCC ", "CCCC ", "     ")
        .where('S', selfPredicate())
        .where('C', states(casingState)
            .setMinGlobalLimited(6)
            .or(autoAbilities(true, true, true, true, true, true, false)))
        .where('D', states(secondCasingState)
            .or(abilities(MultiblockAbility.MUFFLER_HATCH)
                .setExactLimit(1)))
        .where('U', states(thirdCasingState))
        .where('Q', states(pipeCasingState))
        .where('F', frames(HSLASteel))
        .where('P', pumpCasings(starterTier))
        .where(' ', any())
        .build()

    // @formatter:on

    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer
        = if (sourcePart is IMufflerHatch) Textures.SOLID_STEEL_CASING // Muffler at Cooling Tower part (Steel Casing).
          else GTLiteOverlays.MONEL_500_CASING // Other part at Main part (Monel-500 Casing).

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = GTLiteOverlays.LARGE_CRYOGENIC_REACTOR_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, player: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addOverclockInfo(OverclockMode.PERFECT_AFTER)
            addParallelInfo(16, UpgradeMode.PUMP_CASING)
            addDurationInfo(350, UpgradeMode.VOLTAGE_TIER)
            addEnergyInfo(25)
        }
    }

    override fun canBeDistinct() = true
}