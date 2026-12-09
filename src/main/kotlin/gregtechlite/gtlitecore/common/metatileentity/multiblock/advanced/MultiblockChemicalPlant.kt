package gregtechlite.gtlitecore.common.metatileentity.multiblock.advanced

import gregtech.api.GTValues.EV
import gregtech.api.GTValues.ULV
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.api.recipes.RecipeMaps.LARGE_CHEMICAL_RECIPES
import gregtech.client.renderer.ICubeRenderer
import gregtech.client.renderer.texture.Textures
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.coils
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.pumpCasings
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.CHEMICAL_PLANT_RECIPES
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.variant.BoilerCasing
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockChemicalPlant(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(LARGE_CHEMICAL_RECIPES, CHEMICAL_PLANT_RECIPES), EV, setOf(UpgradeMode.PUMP_CASING, UpgradeMode.WIRE_COIL))
{
    init
    {
        recipeMapWorkable = LargeMachineRecipeLogic(this, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT,
            eutMultiplier = 0.5,
            parallelBase  = 16,
            parallelTiers = setOf(UpgradeMode.PUMP_CASING),
            durationBonus = 4.0,
            durationTiers = setOf(UpgradeMode.WIRE_COIL)))
    }

    companion object
    {
        private val casingState = MetalCasing.POLYBENZIMIDAZOLE.state
        private val pipeCasingState = BoilerCasing.POLYBENZIMIDAZOLE.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockChemicalPlant(metaTileEntityId)

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("C   C", "CCCCC", "C   C", "CCCCC", "C   C")
        .aisle("CCCCC", "CHHHC", "CQQQC", "CHHHC", "CCCCC")
        .aisle("C   C", "CQQQC", "CPQPC", "CQQQC", "C   C")
        .aisle("CCCCC", "CHHHC", "CQQQC", "CHHHC", "CCCCC")
        .aisle("C   C", "SCCCC", "C   C", "CCCCC", "C   C")
        .where('S', selfPredicate())
        .where('C', states(casingState)
            .setMinGlobalLimited(20)
            .or(autoAbilities(true, true, true, true, true, true, false)))
        .where('Q', states(pipeCasingState))
        .where('H', coils(ULV))
        .where('P', pumpCasings(starterTier))
        .where(' ', any())
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = GTLiteOverlays.POLYBENZIMIDAZOLE_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = Textures.CHEMICAL_REACTOR_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, player: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addDescriptionLine("gtlitecore.machine.chemical_plant.tooltip.1")
            addOverclockInfo(OverclockMode.PERFECT)
            addParallelInfo(16, UpgradeMode.PUMP_CASING)
            addDurationInfo(400, UpgradeMode.WIRE_COIL)
            addEnergyInfo(50)
        }
    }

    override fun canBeDistinct() = true
}