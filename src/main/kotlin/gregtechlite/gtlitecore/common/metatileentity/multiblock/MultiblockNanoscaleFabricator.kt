package gregtechlite.gtlitecore.common.metatileentity.multiblock

import gregtech.api.GTValues.EV
import gregtech.api.GTValues.ULV
import gregtech.api.block.VariantBlock
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.metatileentity.multiblock.ui.MultiblockUIBuilder
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.api.pattern.PatternMatchContext
import gregtech.api.pattern.TraceabilityPredicate
import gregtech.api.recipes.Recipe
import gregtech.api.util.BlockInfo
import gregtech.api.util.GTUtility.getTierByVoltage
import gregtech.api.util.KeyUtil
import gregtech.client.renderer.ICubeRenderer
import gregtech.common.metatileentities.MetaTileEntities
import gregtech.common.metatileentities.multi.multiblockpart.MetaTileEntityItemBus
import gregtech.core.sound.GTSoundEvents
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.emitterCasings
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.robotArmCasings
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.MOLECULAR_BEAM_RECIPES
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeProperties
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.GTLiteBlocks
import gregtechlite.gtlitecore.common.block.adapter.GTGlassCasing
import gregtechlite.gtlitecore.common.block.variant.Crucible
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import gregtechlite.gtlitecore.common.block.variant.MultiblockCasing
import gregtechlite.gtlitecore.common.metatileentity.GTLiteMetaTileEntities
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.util.SoundEvent
import net.minecraft.util.text.TextFormatting
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockNanoscaleFabricator(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(MOLECULAR_BEAM_RECIPES), EV, setOf(UpgradeMode.EMITTER_CASING, UpgradeMode.ROBOT_ARM_CASING))
{
    private var temperature = 0

    init
    {
        recipeMapWorkable = NanoscaleFabricatorRecipeLogic(this)
    }

    companion object
    {
        private val casingState = MetalCasing.TITANIUM_TUNGSTEN_CARBIDE.state
        private val secondCasingState = MetalCasing.HSLA_STEEL.state
        private val thirdCasingState = MultiblockCasing.SUBSTRATE_CASING.state
        private val glassState = GTGlassCasing.LAMINATED_GLASS.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockNanoscaleFabricator(metaTileEntityId)

    override fun formStructure(context: PatternMatchContext)
    {
        super.formStructure(context)
        // Initialized crucible temperature and amount info.
        val crucibleAmount = context.getInt("CrucibleAmount")
        temperature = if (crucibleAmount != 0) context.getInt("Temperature") / crucibleAmount else 0
    }

    override fun invalidateStructure()
    {
        super.invalidateStructure()
        temperature = 0
    }

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("   TTT   ", "   TIT   ", "   TCT   ", "         ")
        .aisle("  XXXXX  ", "  XXRXX  ", "  XXXXX  ", "  XXXXX  ")
        .aisle(" XXXXXXX ", " X#####X ", " X#####X ", " XXGGGXX ")
        .aisle("TXXTTTXXT", "TX##Z##XT", "TX#####XT", " XGGGGGX ")
        .aisle("TXXTITXXT", "IR#ZAZ#RI", "CX#####XC", " XGGGGGX ")
        .aisle("TXXTTTXXT", "TX##Z##XT", "TX#####XT", " XGGGGGX ")
        .aisle(" XXXXXXX ", " X#####X ", " X#####X ", " XXGGGXX ")
        .aisle("  XXXXX  ", "  XXRXX  ", "  XXXXX  ", "  XXSXX  ")
        .aisle("   TTT   ", "   TIT   ", "   TCT   ", "         ")
        .where('S', selfPredicate())
        .where('X', states(casingState)
            .setMinGlobalLimited(84)
            .or(autoAbilities(true, true, false, true, true, false, false)))
        .where('T', states(secondCasingState)
            .setMinGlobalLimited(36))
        .where('G', states(glassState))
        .where('I', metaTileEntities(MetaTileEntities.ITEM_IMPORT_BUS[ULV])
            .or(metaTileEntities(GTLiteMetaTileEntities.QUANTUM_ITEM_IMPORT_BUS[ULV]))
            .or(states(secondCasingState)))
        .where('C', states(secondCasingState)
            .or(cruciblePredicate()))
        .where('A', states(thirdCasingState))
        .where('Z', emitterCasings(starterTier))
        .where('R', robotArmCasings(starterTier))
        .where('#', air())
        .where(' ', any())
        .build()

    // @formatter:on

    private fun cruciblePredicate() = TraceabilityPredicate({
        val state = it.blockState
        val block = state.block
        if (block is VariantBlock<*>)
        {
            val storedTemperature = it.matchContext.getOrPut("Temperature", 0)
            it.matchContext["Temperature"] = GTLiteBlocks.CRUCIBLE.getState(state).temperature + storedTemperature
            val storedCrucibleAmount = it.matchContext.getOrPut("CrucibleAmount", 0)
            it.matchContext["CrucibleAmount"] = 1 + storedCrucibleAmount
            return@TraceabilityPredicate true
        }
        return@TraceabilityPredicate false
    }) { Crucible.entries
        .sortedBy { it.temperature }
        .map { BlockInfo(GTLiteBlocks.CRUCIBLE.getState(it), null) }
        .toTypedArray()
    }

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer
    {
        if (sourcePart is MetaTileEntityItemBus && sourcePart.exportItems.getSlots() == 0)
            return GTLiteOverlays.HSLA_STEEL_CASING
        return GTLiteOverlays.TITANIUM_TUNGSTEN_CARBIDE_CASING
    }

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = GTLiteOverlays.NANOSCALE_FABRICATOR_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, world: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addDescriptionLine("gtlitecore.machine.nanoscale_fabricator.tooltip.1",
                               "gtlitecore.machine.nanoscale_fabricator.tooltip.2",
                               "gtlitecore.machine.nanoscale_fabricator.tooltip.3")
            addOverclockInfo(OverclockMode.PERFECT)
            addParallelInfo(4, UpgradeMode.ROBOT_ARM_CASING)
            addDurationInfo(325, UpgradeMode.EMITTER_CASING)
            addEnergyInfo(20)
        }
    }

    override fun configureDisplayText(builder: MultiblockUIBuilder)
    {
        builder.setWorkingStatus(recipeMapWorkable.isWorkingEnabled, recipeMapWorkable.isActive)
            .addEnergyUsageLine(energyContainer)
            .addEnergyTierLine(getTierByVoltage(recipeMapWorkable.maxVoltage).toInt())
            .addCustom { keyManager, syncer ->
                if (isStructureFormed)
                {
                    val temperatureKey = KeyUtil.number(TextFormatting.RED,
                        syncer.syncInt(temperature).toLong(), "K")
                    keyManager.add(KeyUtil.lang(TextFormatting.GRAY,
                        "gtlitecore.machine.nanoscale_fabricator.average_temperature", temperatureKey))

                    val lowerTemperatureKey = KeyUtil.number(TextFormatting.RED,
                        syncer.syncInt(temperature).toLong() - 250L, "K")

                    val upperTemperatureKey = KeyUtil.number(TextFormatting.RED,
                        syncer.syncInt(temperature).toLong() + 250L, "K")

                    keyManager.add(KeyUtil.lang(TextFormatting.GRAY,
                        "gtlitecore.machine.nanoscale_fabricator.temperature_range",
                        lowerTemperatureKey, upperTemperatureKey))
                }
            }
            .addParallelsLine(recipeMapWorkable.parallelLimit)
            .addWorkingStatusLine()
            .addProgressLine(recipeMapWorkable.progress, recipeMapWorkable.maxProgress)
            .addRecipeOutputLine(recipeMapWorkable)
    }

    override fun canBeDistinct() = false

    override fun getBreakdownSound(): SoundEvent = GTSoundEvents.BREAKDOWN_ELECTRICAL

    private inner class NanoscaleFabricatorRecipeLogic(mte: LargeMachineMultiblockController)
        : LargeMachineRecipeLogic(mte, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT,
            eutMultiplier = 0.8,
            parallelBase  = 4,
            parallelTiers = setOf(UpgradeMode.ROBOT_ARM_CASING),
            durationBonus = 3.25,
            durationTiers = setOf(UpgradeMode.EMITTER_CASING)))
    {
        override fun checkRecipe(recipe: Recipe): Boolean
        {
            val delta = temperature - recipe.getProperty(GTLiteRecipeProperties.NO_COIL_TEMPERATURE, 0)!!
            return (delta in -249..249)
        }
    }
}