package gregtechlite.gtlitecore.common.metatileentity.multiblock.advanced

import gregtech.api.GTValues.EV
import gregtech.api.GTValues.MV
import gregtech.api.GTValues.ULV
import gregtech.api.capability.IHeatingCoil
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.metatileentity.multiblock.MultiblockAbility.MUFFLER_HATCH
import gregtech.api.metatileentity.multiblock.ui.MultiblockUIBuilder
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.api.pattern.PatternMatchContext
import gregtech.api.recipes.Recipe
import gregtech.api.recipes.RecipeMaps.BLAST_RECIPES
import gregtech.api.recipes.properties.impl.TemperatureProperty
import gregtech.api.util.GTUtility.getTierByVoltage
import gregtech.api.util.KeyUtil
import gregtech.api.util.TextComponentUtil.translationWithColor
import gregtech.api.util.TextFormattingUtil.formatNumbers
import gregtech.client.renderer.ICubeRenderer
import gregtech.client.renderer.texture.Textures
import gregtech.common.blocks.BlockWireCoil
import gregtech.core.sound.GTSoundEvents
import gregtechlite.gtlitecore.api.GTLiteAPI.COIL_TIER
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineHeatingCoilRecipeLogic
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.coils
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.getAttributeOrDefault
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.motorCasings
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.BlazingPyrotheum
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import kotlin.math.max
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.util.SoundEvent
import net.minecraft.util.text.ITextComponent
import net.minecraft.util.text.TextFormatting
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockVolcanus(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(BLAST_RECIPES), EV, setOf(UpgradeMode.MOTOR_CASING, UpgradeMode.WIRE_COIL)), IHeatingCoil
{
    private var temperature = 0

    init
    {
        recipeMapWorkable = VolcanusRecipeLogic(this)
    }

    companion object
    {
        private val casingState = MetalCasing.HASTELLOY_C276.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockVolcanus(metaTileEntityId)

    override fun formStructure(context: PatternMatchContext)
    {
        super.formStructure(context)
        temperature = context.getAttributeOrDefault(COIL_TIER, BlockWireCoil.CoilType.CUPRONICKEL).coilTemperature
        temperature += 100 * max(0, getTierByVoltage(getEnergyContainer().inputVoltage) - MV)
    }

    override fun invalidateStructure()
    {
        super.invalidateStructure()
        temperature = 0
    }

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("DDD", "CCC", "CCC", "DDD")
        .aisle("DDD", "CMC", "CMC", "DOD")
        .aisle("DSD", "CCC", "CCC", "DDD")
        .where('S', selfPredicate())
        .where('D', states(casingState)
            .setMinGlobalLimited(9)
            .or(autoAbilities(true, true, true, true, true, true, false)))
        .where('O', abilities(MUFFLER_HATCH))
        .where('M', motorCasings(starterTier))
        .where('C', coils(ULV))
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = GTLiteOverlays.HASTELLOY_C276_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = Textures.BLAST_FURNACE_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, world: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addDescriptionLine("gtlitecore.machine.volcanus.tooltip.1",
                               "gtlitecore.machine.volcanus.tooltip.2",
                               "gregtech.machine.electric_blast_furnace.tooltip.1",
                               "gregtech.machine.electric_blast_furnace.tooltip.2",
                               "gregtech.machine.electric_blast_furnace.tooltip.3")
            addOverclockInfo(OverclockMode.PERFECT_AFTER)
            addParallelInfo(16, UpgradeMode.MOTOR_CASING)
            addDurationInfo(250, UpgradeMode.WIRE_COIL)
            addEnergyInfo(30)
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
                        syncer.syncInt(currentTemperature).toLong(), "K")
                    keyManager.add(KeyUtil.lang(TextFormatting.GRAY,
                        "gregtech.multiblock.blast_furnace.max_temperature", temperatureKey))

                    if (getInputFluidInventory() != null)
                    {
                        val promoterAmount = syncer.syncLong(::getPryotheumAmount)
                        val amountKey = KeyUtil.number(TextFormatting.GREEN,
                            promoterAmount, "L")
                        keyManager.add(KeyUtil.lang(TextFormatting.GRAY,
                            "gtlitecore.machine.volcanus.pyrotheum_amount", amountKey))
                    }
                }
            }
            .addParallelsLine(recipeMapWorkable.parallelLimit)
            .addWorkingStatusLine()
            .addProgressLine(recipeMapWorkable.progress, recipeMapWorkable.maxProgress)
            .addRecipeOutputLine(recipeMapWorkable)
    }

    override fun configureWarningText(builder: MultiblockUIBuilder)
    {
        super.configureWarningText(builder)
        builder.addCustom { keyManager, syncer ->
            val promoterAmount = syncer.syncLong(::getPryotheumAmount)
            if (promoterAmount == 0L)
            {
                val warnKey = KeyUtil.lang(TextFormatting.YELLOW, "gtlitecore.machine.volcanus.pyrotheum_warning")
                keyManager.add(warnKey)
            }
        }
    }

    override fun getDataInfo(): List<ITextComponent>
    {
        val textList = super.getDataInfo()
        val temperatureInfo = translationWithColor(TextFormatting.RED, formatNumbers(temperature) + " K")
        textList.add(translationWithColor(TextFormatting.GRAY,
                                          "gregtech.multiblock.blast_furnace.max_temperature", temperatureInfo))
        return textList
    }

    override fun canBeDistinct() = true

    override fun hasMufflerMechanics() = true

    override fun getBreakdownSound(): SoundEvent = GTSoundEvents.BREAKDOWN_ELECTRICAL

    override fun getCurrentTemperature() = temperature

    override fun checkRecipe(recipe: Recipe, consumeIfSuccess: Boolean): Boolean
        = temperature >= recipe.getProperty(TemperatureProperty.getInstance(), 0)!!

    private fun getPryotheumAmount() : Long
    {
        val inputTank = getInputFluidInventory()
        if (inputTank != null)
        {
            var fluidAmount = 0L
            inputTank.forEach { tank ->
                if (tank != null)
                {
                    val drainedStack = tank.drain(BlazingPyrotheum.getFluid(Int.MAX_VALUE), false)
                    if (drainedStack != null && drainedStack.amount > 0)
                    {
                        fluidAmount += drainedStack.amount
                    }
                }
            }
            return fluidAmount
        }
        return 0
    }

    private inner class VolcanusRecipeLogic(private val mte: LargeMachineMultiblockController)
        : LargeMachineHeatingCoilRecipeLogic(mte, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT_AFTER,
            eutMultiplier = 0.7,
            parallelBase  = 16,
            parallelTiers = setOf(UpgradeMode.WIRE_COIL),
            durationBonus = 2.5,
            durationTiers = setOf(UpgradeMode.MOTOR_CASING)))
    {
        override fun updateRecipeProgress()
        {
            if (canRecipeProgress && drawEnergy(recipeEUt, true))
            {
                val inputTank = (mte as MultiblockVolcanus).getInputFluidInventory()
                val pyrotheumStack = BlazingPyrotheum.getFluid(2)
                if (pyrotheumStack.isFluidStackIdentical(inputTank.drain(pyrotheumStack, false)))
                {
                    inputTank.drain(pyrotheumStack, true)
                    if (++progressTime > maxProgressTime)
                        completeRecipe()
                } else
                {
                    return
                }
                drawEnergy(recipeEUt, false)
            }
        }
    }
}