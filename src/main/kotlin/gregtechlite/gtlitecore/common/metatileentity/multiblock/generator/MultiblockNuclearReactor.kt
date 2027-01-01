package gregtechlite.gtlitecore.common.metatileentity.multiblock.generator

import com.cleanroommc.modularui.api.drawable.IKey
import com.cleanroommc.modularui.screen.ModularPanel
import com.cleanroommc.modularui.utils.BooleanConsumer
import com.cleanroommc.modularui.value.sync.BooleanSyncValue
import com.cleanroommc.modularui.value.sync.IntSyncValue
import com.cleanroommc.modularui.widgets.ButtonWidget
import com.cleanroommc.modularui.widgets.ToggleButton
import com.cleanroommc.modularui.widgets.layout.Flow
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget
import gregtech.api.capability.GregtechTileCapabilities.CAPABILITY_CONTROLLABLE
import gregtech.api.capability.IControllable
import gregtech.api.capability.IMultipleTankHandler
import gregtech.api.capability.impl.FluidTankList
import gregtech.api.capability.impl.ItemHandlerList
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.metatileentity.multiblock.MultiblockAbility.EXPORT_FLUIDS
import gregtech.api.metatileentity.multiblock.MultiblockAbility.EXPORT_ITEMS
import gregtech.api.metatileentity.multiblock.MultiblockAbility.IMPORT_FLUIDS
import gregtech.api.metatileentity.multiblock.MultiblockAbility.IMPORT_ITEMS
import gregtech.api.metatileentity.multiblock.MultiblockAbility.MUFFLER_HATCH
import gregtech.api.metatileentity.multiblock.MultiblockWithDisplayBase
import gregtech.api.metatileentity.multiblock.ui.MultiblockUIBuilder
import gregtech.api.metatileentity.multiblock.ui.MultiblockUIFactory
import gregtech.api.mui.GTGuiTextures
import gregtech.api.mui.GTGuis
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.api.pattern.PatternMatchContext
import gregtech.api.util.KeyUtil
import gregtech.client.renderer.ICubeRenderer
import gregtechlite.gtlitecore.api.LOGGER
import gregtechlite.gtlitecore.api.capability.logic.NuclearReactorBatch
import gregtechlite.gtlitecore.api.capability.logic.NuclearReactorBatchSource
import gregtechlite.gtlitecore.api.capability.logic.NuclearReactorConstants
import gregtechlite.gtlitecore.api.capability.logic.NuclearReactorCoolantCache
import gregtechlite.gtlitecore.api.capability.logic.NuclearReactorData
import gregtechlite.gtlitecore.api.capability.logic.NuclearReactorEngine
import gregtechlite.gtlitecore.api.capability.logic.NuclearReactorFuelCache
import gregtechlite.gtlitecore.api.capability.logic.NuclearReactorOutputMode
import gregtechlite.gtlitecore.api.capability.logic.NuclearReactorState
import gregtechlite.gtlitecore.api.gui.GTLiteMuiTextures
import gregtechlite.gtlitecore.api.metatileentity.sync.MetaTileEntitySyncer
import gregtechlite.gtlitecore.api.metatileentity.sync.SyncedMetaTileEntity
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.nuclearReactorCores
import gregtechlite.gtlitecore.api.recipe.frontend.NuclearCoolant
import gregtechlite.gtlitecore.api.recipe.frontend.NuclearCoolantRecipeFrontend
import gregtechlite.gtlitecore.api.recipe.frontend.NuclearFuel
import gregtechlite.gtlitecore.api.recipe.frontend.NuclearFuelRecipeFrontend
import gregtechlite.gtlitecore.api.s
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.variant.ActiveUniqueCasing
import gregtechlite.gtlitecore.common.block.variant.GlassCasing
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import gregtechlite.gtlitecore.core.GTLiteConfigHolder
import net.minecraft.client.resources.I18n
import net.minecraft.item.ItemStack
import net.minecraft.nbt.NBTTagCompound
import net.minecraft.nbt.NBTTagList
import net.minecraft.util.EnumFacing
import net.minecraft.util.EnumParticleTypes
import net.minecraft.util.ResourceLocation
import net.minecraft.util.text.TextFormatting
import net.minecraft.world.World
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.util.Constants
import net.minecraftforge.fluids.FluidStack
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly
import net.minecraftforge.items.IItemHandlerModifiable
import net.minecraftforge.items.ItemHandlerHelper
import java.util.function.BooleanSupplier
import java.util.function.IntConsumer
import java.util.function.IntSupplier

class MultiblockNuclearReactor(id: ResourceLocation) : MultiblockWithDisplayBase(id), IControllable, SyncedMetaTileEntity
{
    override val syncer: MetaTileEntitySyncer = MetaTileEntitySyncer(this)

    private var _workingEnabled by syncer.syncedBoolean(true)
    private var targetTemperature by syncer.syncedInt(NuclearReactorConstants.DEFAULT_TARGET_TEMPERATURE)
    private var parallelLimit by syncer.syncedInt(1)
    private var supercriticalMode by syncer.syncedBoolean(false)

    private var coreHeat by syncer.syncedDouble(0.0)
    private var batchRods by syncer.syncedInt(0)
    private var batchTotalEnergy by syncer.syncedDouble(0.0)
    private var batchRemainingEnergy by syncer.syncedDouble(0.0)
    private var batchInnate by syncer.syncedDouble(0.0)
    private var batchExchange by syncer.syncedDouble(0.0)
    private var batchLoss by syncer.syncedDouble(1.0)
    private var batchFuelId by syncer.syncedString("")
    private var meltdown by syncer.syncedBoolean(false)

    private var totalOverheatOutput by syncer.syncedLong(0L)
    private var totalSupercriticalOutput by syncer.syncedLong(0L)

    private var lastRelease by syncer.syncedDouble(0.0)
    private var lastReleaseBeforeRetune by syncer.syncedDouble(0.0)
    private var lastMaxReleasable by syncer.syncedDouble(0.0)
    private var lastExchangeHeat by syncer.syncedDouble(0.0)
    private var lastExchangeVolume by syncer.syncedInt(0)
    private var lastPassiveCooling by syncer.syncedDouble(0.0)
    private var lastFuelBurn by syncer.syncedDouble(0.0)
    private var lastNetHeat by syncer.syncedDouble(0.0)

    private var pendingDepletedTag by syncer.syncedNBT()

    private var inputInventory: IItemHandlerModifiable? = ItemHandlerList(emptyList())
    private var outputInventory: IItemHandlerModifiable? = ItemHandlerList(emptyList())
    private var inputFluidInventory: IMultipleTankHandler? = FluidTankList(true)
    private var outputFluidInventory: IMultipleTankHandler? = FluidTankList(true)

    private var cycleTicks = 0

    // region TOP Accessor

    val reactorTemperature: Double
        get() = currentTemperature()

    val reactorTargetTemperature: Int
        get() = targetTemperature

    val reactorCoreHeat: Double
        get() = coreHeat

    val reactorBatchRods: Int
        get() = batchRods

    val reactorBatchRemainingEnergy: Double
        get() = batchRemainingEnergy

    val reactorBatchTotalEnergy: Double
        get() = batchTotalEnergy

    val reactorSupercritical: Boolean
        get() = supercriticalMode

    val reactorParallelLimit: Int
        get() = parallelLimit

    val reactorMeltdown: Boolean
        get() = meltdown

    // endregion

    companion object
    {
        private val casingState = MetalCasing.INCONEL_718.state
        private val secondCasingState = ActiveUniqueCasing.TEMPERATURE_CONTROLLER.state
        private val glassState = GlassCasing.LEAD_SILICON.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity
        = MultiblockNuclearReactor(metaTileEntityId)

    override fun formStructure(context: PatternMatchContext)
    {
        super.formStructure(context)
        inputInventory = ItemHandlerList(getAbilities(IMPORT_ITEMS))
        outputInventory = ItemHandlerList(getAbilities(EXPORT_ITEMS))
        inputFluidInventory = FluidTankList(true, getAbilities(IMPORT_FLUIDS))
        outputFluidInventory = FluidTankList(true, getAbilities(EXPORT_FLUIDS))
    }

    override fun invalidateStructure()
    {
        super.invalidateStructure()
        cycleTicks = 0
        inputInventory = ItemHandlerList(emptyList())
        outputInventory = ItemHandlerList(emptyList())
        inputFluidInventory = FluidTankList(true)
        outputFluidInventory = FluidTankList(true)
        if (meltdown)
        {
            meltdown = false
            coreHeat = 0.0
            clearBatch()
        }
    }

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("CCC", "DDD", "CGC", "CGC", "CGC", "CGC", "CGC", "CGC", "CCC")
        .aisle("CCC", "DDD", "GXG", "GXG", "GXG", "GXG", "GXG", "GXG", "COC")
        .aisle("CSC", "DDD", "CGC", "CGC", "CGC", "CGC", "CGC", "CGC", "CCC")
        .where('S', selfPredicate())
        .where('C', states(casingState)
            .setMinGlobalLimited(30)
            .or(autoAbilities(true, false))
            .or(abilities(IMPORT_ITEMS)
                    .setPreviewCount(1))
            .or(abilities(EXPORT_ITEMS)
                    .setPreviewCount(1))
            .or(abilities(IMPORT_FLUIDS)
                    .setPreviewCount(1))
            .or(abilities(EXPORT_FLUIDS)
                    .setPreviewCount(1)))
        .where('D', states(secondCasingState))
        .where('G', states(glassState))
        .where('O', abilities(MUFFLER_HATCH))
        .where('X', nuclearReactorCores())
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = GTLiteOverlays.INCONEL_718_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = GTLiteOverlays.NUCLEAR_REACTOR_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, world: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        super.addInformation(stack, world, tooltip, advanced)
        tooltip.add(I18n.format("gtlitecore.machine.nuclear_reactor.tooltip.1"))
        tooltip.add(I18n.format("gtlitecore.machine.nuclear_reactor.tooltip.2"))
        tooltip.add(I18n.format("gtlitecore.machine.nuclear_reactor.tooltip.3"))
        tooltip.add(I18n.format("gtlitecore.machine.nuclear_reactor.tooltip.4"))
        tooltip.add(I18n.format("gtlitecore.machine.nuclear_reactor.tooltip.5"))
    }

    override fun hasMufflerMechanics() = true

    override fun getMufflerParticle(): EnumParticleTypes = EnumParticleTypes.CLOUD

    override fun updateFormedValid()
    {
        if (cycleTicks == 0)
            runCycle()
        cycleTicks = (cycleTicks + 1) % 1.s
    }

    override fun isWorkingEnabled(): Boolean = _workingEnabled

    override fun setWorkingEnabled(workingEnabled: Boolean)
    {
        _workingEnabled = workingEnabled
    }

    override fun isActive(): Boolean = super.isActive() && batchRods > 0 && !meltdown

    override fun <T> getCapability(capability: Capability<T>, side: EnumFacing?): T?
    {
        if (capability === CAPABILITY_CONTROLLABLE)
            return CAPABILITY_CONTROLLABLE.cast(this)
        return super.getCapability(capability, side)
    }

    override fun configureDisplayText(builder: MultiblockUIBuilder)
    {
        builder.setWorkingStatus(_workingEnabled, isActive())
            .addCustom { keyManager, syncer ->
                if (!isStructureFormed) return@addCustom

                val temperature = syncer.syncDouble { currentTemperature() }
                val target = syncer.syncInt { targetTemperature }
                val heat = syncer.syncDouble { coreHeat }
                val rods = syncer.syncInt { batchRods }
                val remaining = syncer.syncDouble { batchRemainingEnergy }
                val total = syncer.syncDouble { batchTotalEnergy }
                val parallel = syncer.syncInt { parallelLimit }
                val supercritical = syncer.syncBoolean { supercriticalMode }
                val release = syncer.syncDouble { lastRelease }
                val exchange = syncer.syncDouble { lastExchangeHeat }
                val fuelBurn = syncer.syncDouble { lastFuelBurn }
                val overheatOutput = syncer.syncLong { totalOverheatOutput }
                val supercriticalOutput = syncer.syncLong { totalSupercriticalOutput }

                keyManager.add(KeyUtil.lang(TextFormatting.GRAY,
                                            "gtlitecore.machine.nuclear_reactor.temperature",
                                            KeyUtil.number(TextFormatting.RED, temperature.toLong(), "K"),
                                            KeyUtil.number(TextFormatting.YELLOW, target.toLong(), "K")))

                keyManager.add(KeyUtil.lang(TextFormatting.GRAY,
                                            "gtlitecore.machine.nuclear_reactor.heat",
                                            KeyUtil.number(TextFormatting.GOLD, heat.toLong(), "EU")))

                val progress = if (total > 0.0) ((1.0 - remaining / total) * 100.0).toInt() else 0
                keyManager.add(KeyUtil.lang(TextFormatting.GRAY,
                                            "gtlitecore.machine.nuclear_reactor.batch",
                                            KeyUtil.number(TextFormatting.BLUE, rods.toLong()),
                                            KeyUtil.number(TextFormatting.GREEN, progress.toLong(), "%")))

                keyManager.add(KeyUtil.lang(TextFormatting.GRAY,
                                            "gtlitecore.machine.nuclear_reactor.remaining",
                                            KeyUtil.number(TextFormatting.GOLD, remaining.toLong(), "EU"),
                                            KeyUtil.number(TextFormatting.DARK_GRAY, total.toLong(), "EU")))

                if (supercritical)
                {
                    keyManager.add(KeyUtil.lang(TextFormatting.GRAY,
                                                "gtlitecore.machine.nuclear_reactor.supercritical",
                                                KeyUtil.number(TextFormatting.AQUA, parallel.toLong())))
                }
                else
                {
                    keyManager.add(KeyUtil.lang(TextFormatting.GRAY,
                                                "gtlitecore.machine.nuclear_reactor.overheat",
                                                KeyUtil.number(TextFormatting.AQUA, parallel.toLong())))
                }

                keyManager.add(KeyUtil.lang(TextFormatting.GRAY,
                                            "gtlitecore.machine.nuclear_reactor.release",
                                            KeyUtil.number(TextFormatting.GOLD, release.toLong(), "EU/s"),
                                            KeyUtil.number(TextFormatting.YELLOW, exchange.toLong(), "EU"),
                                            KeyUtil.number(TextFormatting.RED, fuelBurn.toLong(), "EU")))

                keyManager.add(KeyUtil.lang(TextFormatting.GRAY,
                                            "gtlitecore.machine.nuclear_reactor.output",
                                            KeyUtil.number(TextFormatting.YELLOW, overheatOutput),
                                            KeyUtil.number(TextFormatting.AQUA, supercriticalOutput)))
            }
            .addWorkingStatusLine()
    }

    override fun configureWarningText(builder: MultiblockUIBuilder)
    {
        super.configureWarningText(builder)
        builder.addCustom { keyManager, uiSyncer ->
            if (!isStructureFormed) return@addCustom
            val melted = uiSyncer.syncBoolean { meltdown }
            val temperature = uiSyncer.syncDouble { currentTemperature() }
            if (melted)
            {
                keyManager.add(KeyUtil.lang(TextFormatting.DARK_RED,
                                            "gtlitecore.machine.nuclear_reactor.warning.meltdown"))
            }
            if (temperature >= NuclearReactorConstants.SAFETY_TEMPERATURE)
            {
                keyManager.add(KeyUtil.lang(TextFormatting.RED,
                                            "gtlitecore.machine.nuclear_reactor.warning.safety"))
            }
        }
    }

    override fun shouldShowVoidingModeButton() = false

    @Suppress("UnstableApiUsage")
    override fun createUIFactory(): MultiblockUIFactory = super.createUIFactory()
        .createFlexButton { _, guiSyncManager ->
            val settingsPanel = guiSyncManager.syncedPanel("nuclear_reactor_settings", true) { _, _ ->
                createSettingsPanel()
            }
            return@createFlexButton ButtonWidget()
                .size(18)
                .overlay(GTGuiTextures.FILTER_SETTINGS_OVERLAY)
                .onMousePressed {
                    if (settingsPanel.isPanelOpen)
                        settingsPanel.closePanel()
                    else
                        settingsPanel.openPanel()
                    return@onMousePressed true
                }
                .tooltipAutoUpdate(true)
                .tooltipBuilder { it.addLine(IKey.lang("gtlitecore.tooltip.gui.nuclear_reactor.settings")) }
        }


    private fun createSettingsPanel(): ModularPanel
    {
        val targetUpperBound = (NuclearReactorConstants.SAFETY_TEMPERATURE - 1.0).toInt()
        val targetSync = IntSyncValue(IntSupplier { targetTemperature }, IntConsumer { setTargetTemperatureValue(it) })
        val parallelSync = IntSyncValue(IntSupplier { parallelLimit }, IntConsumer { setParallelLimitValue(it) })
        val modeSync = BooleanSyncValue(BooleanSupplier { supercriticalMode }, BooleanConsumer { supercriticalMode = it })
        return GTGuis.createPopupPanel("nuclear_reactor_settings", 128, 82)
            .child(Flow.column()
                .margin(4)
                .widthRel(1f)
                .coverChildrenHeight()
                .childPadding(2)
                .child(IKey.lang("gtlitecore.machine.nuclear_reactor.settings.title").asWidget()
                    .marginBottom(2))
                .child(Flow.row()
                    .coverChildrenHeight()
                    .child(IKey.lang("gtlitecore.machine.nuclear_reactor.settings.target").asWidget()
                        .width(44))
                    .child(TextFieldWidget()
                        .setNumbers(299, targetUpperBound)
                        .setMaxLength(4)
                        .size(56, 16)
                        .value(targetSync)
                        .addTooltipLine(IKey.lang("gtlitecore.machine.nuclear_reactor.settings.target.tooltip",
                                                  299, targetUpperBound))))
                .child(Flow.row()
                    .coverChildrenHeight()
                    .child(IKey.lang("gtlitecore.machine.nuclear_reactor.settings.parallel").asWidget()
                        .width(44))
                    .child(TextFieldWidget()
                        .setNumbers(1, NuclearReactorConstants.MAX_PARALLEL)
                        .setMaxLength(2)
                        .size(56, 16)
                        .value(parallelSync)
                        .addTooltipLine(IKey.lang("gtlitecore.machine.nuclear_reactor.settings.parallel.tooltip",
                                                  1, NuclearReactorConstants.MAX_PARALLEL))))
                .child(Flow.row()
                    .coverChildrenHeight()
                    .child(IKey.lang("gtlitecore.machine.nuclear_reactor.settings.mode").asWidget()
                        .width(44))
                    .child(ToggleButton()
                        .size(18)
                        .disableHoverBackground()
                        .overlay(false, GTLiteMuiTextures.BUTTON_HIGH_SPEED_MODE[0])
                        .overlay(true, GTLiteMuiTextures.BUTTON_HIGH_SPEED_MODE[1])
                        .addTooltip(false, IKey.lang("gtlitecore.tooltip.gui.nuclear_reactor.overheat_mode"))
                        .addTooltip(true, IKey.lang("gtlitecore.tooltip.gui.nuclear_reactor.supercritical_mode"))
                        .value(modeSync))))
    }

    private fun setTargetTemperatureValue(value: Int)
    {
        val targetUpperBound = (NuclearReactorConstants.SAFETY_TEMPERATURE - 1.0).toInt()
        if (value in 299..targetUpperBound)
            targetTemperature = value
    }

    private fun setParallelLimitValue(value: Int)
    {
        if (value in 1.. NuclearReactorConstants.MAX_PARALLEL)
            parallelLimit = value
    }

    private fun currentTemperature(): Double
        = NuclearReactorConstants.BASE_TEMPERATURE + coreHeat / NuclearReactorConstants.HEAT_CAPACITY

    private fun sanitizeSettings()
    {
        val targetUpperBound = (NuclearReactorConstants.SAFETY_TEMPERATURE - 1.0).toInt()
        if (targetTemperature !in 299..targetUpperBound)
            targetTemperature = NuclearReactorConstants.DEFAULT_TARGET_TEMPERATURE.coerceIn(299, targetUpperBound)
        if (parallelLimit !in 1.. NuclearReactorConstants.MAX_PARALLEL)
            parallelLimit = parallelLimit.coerceIn(1, NuclearReactorConstants.MAX_PARALLEL)
    }

    private fun currentState(): NuclearReactorState
    {
        val batch = if (batchRods > 0 && batchRemainingEnergy > NuclearReactorEngine.EPS)
            NuclearReactorBatch(batchRods, batchTotalEnergy, batchRemainingEnergy, batchInnate, batchExchange, batchLoss)
        else
            null
        return NuclearReactorState(coreHeat, batch, meltdown)
    }

    private fun reactorData(): NuclearReactorData
        = NuclearReactorData(targetTemperature.toDouble(),
                             NuclearReactorConstants.SAFETY_TEMPERATURE,
                             NuclearReactorConstants.MELT_TEMPERATURE,
                             NuclearReactorConstants.HEAT_CAPACITY,
                             if (supercriticalMode) NuclearReactorOutputMode.SUPERCRITICAL else NuclearReactorOutputMode.OVERHEAT,
                             NuclearReactorConstants.PASSIVE_COOLING_COEFFICIENT,
                             NuclearReactorConstants.NATURAL_EXPONENT,
                             NuclearReactorConstants.HYPERBOLA_POWER,
                             parallelLimit)


    private fun countInputFuels(): Map<String, Int>
    {
        val inventory = getInputInventory() ?: return emptyMap()
        val counts = linkedMapOf<String, Int>()
        for (slot in 0 until inventory.slots)
        {
            val stack = inventory.getStackInSlot(slot)
            if (stack.isEmpty)
                continue
            val id = NuclearFuelRecipeFrontend.idOf(stack) ?: continue
            if (NuclearFuelRecipeFrontend.getById(id) == null)
                continue
            counts[id] = (counts[id] ?: 0) + stack.count
        }
        return counts
    }

    private fun selectFuel(counts: Map<String, Int>): Pair<NuclearFuel, Int>?
    {
        var selected: NuclearFuel? = null
        var selectedCount = 0
        for (fuel in NuclearFuelRecipeFrontend.values)
        {
            val count = counts[fuel.id] ?: 0
            if (count > selectedCount)
            {
                selected = fuel
                selectedCount = count
            }
        }
        return if (selected != null) selected to selectedCount else null
    }

    private fun selectCoolant(): Pair<NuclearCoolant, Int>?
    {
        val tanks = getInputFluidInventory()?.fluidTanks ?: return null
        var selected: NuclearCoolant? = null
        var selectedAmount = 0
        for (coolant in NuclearCoolantRecipeFrontend.values)
        {
            var amount = 0
            for (tank in tanks)
            {
                val stack = tank.fluid ?: continue
                if (stack.fluid == coolant.coolant)
                    amount += stack.amount
            }
            if (amount > selectedAmount)
            {
                selected = coolant
                selectedAmount = amount
            }
        }
        return if (selected != null) selected to selectedAmount else null
    }

    private fun outputCapacity(spec: NuclearCoolant): Int
    {
        val tanks = getOutputFluidInventory()?.fluidTanks ?: return 0
        val form = if (supercriticalMode) spec.supercritical else spec.overheat
        var capacity = 0L
        for (tank in tanks)
        {
            val stack = tank.fluid
            val free = if (stack == null)
                tank.capacity
            else if (stack.fluid == form.fluid)
                tank.capacity - stack.amount
            else
                0
            if (free > 0)
                capacity += free
        }
        return capacity.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    private fun consumeFuel(id: String, amount: Int): Boolean
    {
        if (amount <= 0)
            return true
        val inventory = getInputInventory() ?: return false
        var remaining = amount
        for (slot in 0 until inventory.slots)
        {
            val stack = inventory.getStackInSlot(slot)
            if (stack.isEmpty)
                continue
            if (NuclearFuelRecipeFrontend.idOf(stack) != id)
                continue
            val extracted = inventory.extractItem(slot, remaining, false)
            remaining -= extracted.count
            if (remaining <= 0)
                return true
        }
        return remaining <= 0
    }

    private fun drainCoolant(fluid: net.minecraftforge.fluids.Fluid, amount: Int): Int
    {
        if (amount <= 0)
            return 0
        val tanks = getInputFluidInventory() ?: return 0
        val drained = tanks.drain(FluidStack(fluid, amount), false) ?: return 0
        return drained.amount
    }

    private fun fillCoolant(fluid: net.minecraftforge.fluids.Fluid, amount: Int): Int
    {
        if (amount <= 0)
            return 0
        val tanks = getOutputFluidInventory() ?: return 0
        return tanks.fill(FluidStack(fluid, amount), false)
    }

    private fun readPendingDepleted(): MutableList<ItemStack>
    {
        val list = ArrayList<ItemStack>()
        val tagList = pendingDepletedTag.getTagList("items", Constants.NBT.TAG_COMPOUND)
        for (i in 0 until tagList.tagCount())
        {
            val stack = ItemStack(tagList.getCompoundTagAt(i))
            if (!stack.isEmpty)
                list.add(stack)
        }
        return list
    }

    private fun writePendingDepleted(items: List<ItemStack>)
    {
        val root = NBTTagCompound()
        val tagList = NBTTagList()
        for (stack in items)
        {
            if (!stack.isEmpty)
                tagList.appendTag(stack.writeToNBT(NBTTagCompound()))
        }
        root.setTag("items", tagList)
        pendingDepletedTag = root
    }

    private fun flushPendingDepleted()
    {
        val pending = readPendingDepleted()
        if (pending.isEmpty())
            return
        val output = getOutputInventory() ?: return
        val remaining = arrayListOf<ItemStack>()
        for (stack in pending)
        {
            var current = stack
            while (!current.isEmpty)
            {
                val left = ItemHandlerHelper.insertItemStacked(output, current, false)
                if (left.count == current.count)
                {
                    remaining.add(left)
                    break
                }
                current = left
            }
        }
        writePendingDepleted(remaining)
    }

    private fun addDepleted(fuel: NuclearFuel, rods: Int)
    {
        if (rods <= 0)
            return
        val pending = readPendingDepleted()
        var left = rods
        val maxStack = fuel.depleted.maxStackSize.coerceAtLeast(1)
        while (left > 0)
        {
            val amount = left.coerceAtMost(maxStack)
            val stack = fuel.depleted.copy()
            stack.count = amount
            pending.add(stack)
            left -= amount
        }
        writePendingDepleted(pending)
        flushPendingDepleted()
    }

    private fun triggerMeltdown()
    {
        val effects = GTLiteConfigHolder.machine.nuclearReactor
        when (effects.meltdownBehavior)
        {
            1 ->
            {
                val level = world ?: return
                for (corePos in variantActiveBlocks)
                    level.setBlockToAir(corePos)
            }
            2 ->
            {
                val level = world ?: return
                val center = variantActiveBlocks.firstOrNull() ?: pos
                level.createExplosion(null,
                                      center.x + 0.5,
                                      center.y + 0.5,
                                      center.z + 0.5,
                                      effects.meltdownExplosionPower.toFloat(),
                                      true)
            }
        }
    }

    private fun clearBatch()
    {
        batchRods = 0
        batchTotalEnergy = 0.0
        batchRemainingEnergy = 0.0
        batchInnate = 0.0
        batchExchange = 0.0
        batchLoss = 1.0
        batchFuelId = ""
    }

    private fun runCycle()
    {
        if (meltdown)
            return
        sanitizeSettings()
        val mode = if (supercriticalMode) NuclearReactorOutputMode.SUPERCRITICAL else NuclearReactorOutputMode.OVERHEAT
        val state = currentState()
        val maintenanceLocked = hasMaintenanceMechanics() && numMaintenanceProblems > 5
        val mayLoad = _workingEnabled && !maintenanceLocked
        val coolantSelection = selectCoolant()
        val coolantSupply = coolantSelection?.let {
            NuclearReactorCoolantCache(it.first, it.second, outputCapacity(it.first))
        }

        val fuelCounts = countInputFuels()
        val currentBatchSpec = if (state.batch != null) NuclearFuelRecipeFrontend.getById(batchFuelId) else null
        val initialSpec: NuclearFuel?
        val initialSupply: NuclearReactorFuelCache?
        val candidateSupply: NuclearReactorFuelCache?
        if (state.batch != null)
        {
            val spec = currentBatchSpec
            val count = if (spec != null) fuelCounts[spec.id] ?: 0 else 0
            candidateSupply = if (spec != null) NuclearReactorFuelCache(spec.stats, count) else null
            initialSpec = null
            initialSupply = null
        }
        else
        {
            val selected = selectFuel(fuelCounts)
            initialSpec = selected?.first
            initialSupply = selected?.let { NuclearReactorFuelCache(it.first.stats, it.second) }
            candidateSupply = null
        }

        val result = NuclearReactorEngine.step(reactorData(),
                                               state = state,
                                               initialFuel = initialSupply,
                                               candidateFuel = candidateSupply,
                                               coolant = coolantSupply,
                                               canLoad = mayLoad
        )
        val details = result.cycleContext
        val depletedSpec = if (details.initialLoaded) initialSpec else currentBatchSpec

        if (details.initialLoaded && initialSpec != null)
            consumeFuel(initialSpec.id, details.initialRods)
        if (details.replacementLoaded && currentBatchSpec != null)
            consumeFuel(currentBatchSpec.id, details.candidateRods)

        if (details.depletedRods > 0 && depletedSpec != null)
            addDepleted(depletedSpec, details.depletedRods)
        flushPendingDepleted()

        if (details.exchangeVolume > 0 && coolantSelection != null)
        {
            drainCoolant(coolantSelection.first.coolant, details.exchangeVolume)
            val form = if (mode == NuclearReactorOutputMode.SUPERCRITICAL)
                coolantSelection.first.supercritical
            else
                coolantSelection.first.overheat
            val filled = fillCoolant(form.fluid, details.exchangeVolume)
            if (filled != details.exchangeVolume)
            {
                LOGGER.warn("Nuclear reactor at {} could only output {} of {} mB hot coolant.",
                            pos, filled, details.exchangeVolume)
            }
            if (mode == NuclearReactorOutputMode.SUPERCRITICAL)
                totalSupercriticalOutput += filled.toLong()
            else
                totalOverheatOutput += filled.toLong()
        }

        coreHeat = result.state.coreHeat
        val after = result.state.batch
        if (after != null)
        {
            batchRods = after.rods
            batchTotalEnergy = after.totalEnergy
            batchRemainingEnergy = after.remainingEnergy
            batchInnate = after.innateRelease
            batchExchange = after.exchangeCapacity
            batchLoss = after.lossCoefficient
            batchFuelId = when (result.batchSourceAfter)
            {
                NuclearReactorBatchSource.INITIAL -> initialSpec?.id ?: ""
                NuclearReactorBatchSource.CANDIDATE, NuclearReactorBatchSource.CURRENT -> batchFuelId
                NuclearReactorBatchSource.NONE -> ""
            }
        }
        else
        {
            clearBatch()
        }

        lastRelease = details.release
        lastReleaseBeforeRetune = details.releaseBeforeRetune
        lastMaxReleasable = details.maxReleasableHeat
        lastExchangeHeat = details.exchangeHeat
        lastExchangeVolume = details.exchangeVolume
        lastPassiveCooling = details.passiveCooling
        lastFuelBurn = details.fuelBurn
        lastNetHeat = details.netHeat

        val meltedDownNow = details.meltdownNow
        if (meltedDownNow)
            meltdown = true
        if (meltedDownNow)
            triggerMeltdown()
    }

    private fun getInputInventory() = inputInventory

    private fun getOutputInventory() = outputInventory

    private fun getInputFluidInventory() = inputFluidInventory

    private fun getOutputFluidInventory() = outputFluidInventory
}
