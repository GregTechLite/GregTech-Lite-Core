package gregtechlite.gtlitecore.common.metatileentity.multiblock.advanced

import gregtech.api.GTValues.EV
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.metatileentity.multiblock.ui.MultiblockUIBuilder
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.api.recipes.RecipeMaps.VACUUM_RECIPES
import gregtech.api.util.GTUtility.getTierByVoltage
import gregtech.api.util.KeyUtil
import gregtech.client.renderer.ICubeRenderer
import gregtech.client.renderer.texture.Textures
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.motorCasings
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.pumpCasings
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.GelidCryotheum
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.util.text.TextFormatting
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockCryogenicFreezer(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(VACUUM_RECIPES), EV, setOf(UpgradeMode.PUMP_CASING, UpgradeMode.MOTOR_CASING))
{
    init
    {
        recipeMapWorkable = CryogenicFreezerRecipeLogic(this)
    }

    companion object
    {
        private val casingState = MetalCasing.HASTELLOY_X.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockCryogenicFreezer(metaTileEntityId)

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("CCC", "CCC", "CCC")
        .aisle("CMC", "CPC", "CCC")
        .aisle("CCC", "CSC", "CCC")
        .where('S', selfPredicate())
        .where('C', states(casingState)
            .setMinGlobalLimited(4)
            .or(autoAbilities(true, true, true, true, true, true, false)))
        .where('P', pumpCasings(starterTier))
        .where('M', motorCasings(starterTier))
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = GTLiteOverlays.HASTELLOY_X_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = Textures.VACUUM_FREEZER_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, world: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addDescriptionLine("gtlitecore.machine.cryogenic_freezer.tooltip.1",
                               "gtlitecore.machine.cryogenic_freezer.tooltip.2")
            addOverclockInfo(OverclockMode.PERFECT_AFTER)
            addParallelInfo(16, UpgradeMode.MOTOR_CASING)
            addDurationInfo(300, UpgradeMode.PUMP_CASING)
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
                    if (getInputFluidInventory() != null)
                    {
                        val coolantAmount = syncer.syncLong(::getGelidCryotheumAmount)
                        val amountKey = KeyUtil.number(TextFormatting.GREEN, coolantAmount, "L")
                        keyManager.add(KeyUtil.lang(TextFormatting.GRAY,
                            "gtlitecore.machine.cryogenic_freezer.cryotheum_amount", amountKey))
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
            if (isStructureFormed)
            {
                val coolantAmount = syncer.syncLong(::getGelidCryotheumAmount)
                if (coolantAmount == 0L)
                {
                    val warnKey = KeyUtil.lang(TextFormatting.YELLOW, "gtlitecore.machine.cryogenic_freezer.cryotheum_warning")
                    keyManager.add(warnKey)
                }
            }
        }
    }

    override fun canBeDistinct() = true

    private fun getGelidCryotheumAmount() : Long
    {
        val fluidStack = getInputFluidInventory()
        if (fluidStack != null)
        {
            var fluidAmount = 0L

            fluidStack.forEach { tank ->
                if (tank != null)
                {
                    val drainedStack = tank.drain(GelidCryotheum.getFluid(Int.MAX_VALUE), false)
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

    private inner class CryogenicFreezerRecipeLogic(private val mte: LargeMachineMultiblockController)
        : LargeMachineRecipeLogic(mte, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT_AFTER,
            eutMultiplier = 0.8,
            parallelBase  = 16,
            parallelTiers = setOf(UpgradeMode.MOTOR_CASING),
            durationBonus = 3.0,
            durationTiers = setOf(UpgradeMode.PUMP_CASING)))
    {
        override fun updateRecipeProgress()
        {
            if (canRecipeProgress && drawEnergy(recipeEUt, true))
            {
                val inputTank = (mte as MultiblockCryogenicFreezer).getInputFluidInventory()
                val cryotheumStack = GelidCryotheum.getFluid(2)
                if (cryotheumStack.isFluidStackIdentical(inputTank.drain(cryotheumStack, false)))
                {
                    inputTank.drain(cryotheumStack, true)
                    if (++progressTime > maxProgressTime)
                        completeRecipe()
                }
                else
                {
                    return
                }
                drawEnergy(this.recipeEUt, false)
            }
        }
    }
}