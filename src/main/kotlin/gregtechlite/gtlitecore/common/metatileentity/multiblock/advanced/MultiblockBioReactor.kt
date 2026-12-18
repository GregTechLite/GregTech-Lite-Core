package gregtechlite.gtlitecore.common.metatileentity.multiblock.advanced

import gregtech.api.GTValues.EV
import gregtech.api.GTValues.ULV
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.CleanroomType
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.api.recipes.Recipe
import gregtech.api.recipes.properties.impl.CleanroomProperty
import gregtech.client.renderer.ICubeRenderer
import gregtech.client.renderer.texture.Textures
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.cleanroomCasings
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.sensorCasings
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.BIO_REACTOR_RECIPES
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.GREENHOUSE_RECIPES
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.adapter.GTMultiblockCasing
import gregtechlite.gtlitecore.common.block.variant.GlassCasing
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockBioReactor(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(BIO_REACTOR_RECIPES, GREENHOUSE_RECIPES), EV, setOf(UpgradeMode.SENSOR_CASING, UpgradeMode.CLEANROOM_CASING))
{
    init
    {
        recipeMapWorkable = LargeMachineRecipeLogic(this, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT_AFTER,
            eutMultiplier = 0.65,
            parallelBase  = 16,
            parallelTiers = setOf(UpgradeMode.VOLTAGE_TIER),
            durationBonus = 3.75,
            durationTiers = setOf(UpgradeMode.SENSOR_CASING)))
    }

    companion object
    {
        private val casingState = MetalCasing.RED_STEEL.state
        private val secondCasingState = GTMultiblockCasing.GRATE_CASING.state
        private val glassState = GlassCasing.GREENHOUSE.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockBioReactor(metaTileEntityId)

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("CCCCC", "CCCCC", "CCCCC", "     ")
        .aisle("CCCCC", "D###D", "D###D", "CCCCC")
        .aisle("CCCCC", "DT#TD", "D###D", "CFFFC")
        .aisle("CCCCC", "D###D", "D###D", "CCCCC")
        .aisle("CCSCC", "CGGGC", "CGGGC", "     ")
        .where('S', selfPredicate())
        .where('C', states(casingState)
            .setMinGlobalLimited(10)
            .or(autoAbilities(true, true, true, true, true, true, false)))
        .where('D', states(secondCasingState))
        .where('G', states(glassState))
        .where('T', sensorCasings(starterTier))
        .where('F', cleanroomCasings(ULV))
        .where('#', air())
        .where(' ', any())
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = GTLiteOverlays.RED_STEEL_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = Textures.PROCESSING_ARRAY_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, player: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addDescriptionLine("gtlitecore.machine.large_bio_reactor.tooltip.1")
            addOverclockInfo("gtlitecore.machine.large_bio_reactor.tooltip.2")
            addParallelInfo(16, UpgradeMode.VOLTAGE_TIER)
            addDurationInfo(375, UpgradeMode.SENSOR_CASING)
            addEnergyInfo(35)
        }
    }

    override fun canBeDistinct() = true

    override fun checkRecipe(recipe: Recipe, consumeIfSuccess: Boolean): Boolean
    {
        if (recipeMap === BIO_REACTOR_RECIPES)
        {
            return if (super.checkRecipe(recipe, consumeIfSuccess)
                && (recipe.getProperty(CleanroomProperty.getInstance(), CleanroomType.CLEANROOM)
                        !== CleanroomType.STERILE_CLEANROOM))
                true
            else if (super.checkRecipe(recipe, consumeIfSuccess)
                && (recipe.getProperty(CleanroomProperty.getInstance(), CleanroomType.CLEANROOM)
                        === CleanroomType.STERILE_CLEANROOM) &&
                    componentTier(UpgradeMode.CLEANROOM_CASING) >= 2)
                true
            else
                false
        }
        else
        {
            return super.checkRecipe(recipe, consumeIfSuccess)
        }
    }
}
