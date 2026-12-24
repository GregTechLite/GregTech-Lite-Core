package gregtechlite.gtlitecore.api.metatileentity.multiblock

import gregtech.api.GTValues.LV
import gregtech.api.GTValues.MAX
import gregtech.api.block.IHeatingCoilBlockStats
import gregtech.api.metatileentity.multiblock.MultiMapMultiblockController
import gregtech.api.metatileentity.multiblock.ui.MultiblockUIBuilder
import gregtech.api.metatileentity.multiblock.ui.MultiblockUIFactory
import gregtech.api.pattern.PatternMatchContext
import gregtech.api.recipes.RecipeMap
import gregtech.api.util.GTUtility.getTierByVoltage
import gregtech.api.util.KeyUtil
import gregtechlite.gtlitecore.api.GTLiteAPI
import gregtechlite.gtlitecore.api.block.attribute.BlockAttributeRegistry
import gregtechlite.gtlitecore.api.block.attribute.StateTier
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiencyProvider
import gregtechlite.gtlitecore.api.collection.obj2IntHashMapOf
import gregtechlite.gtlitecore.api.gui.widget.LargeMachineExpandableWidget
import gregtechlite.gtlitecore.api.metatileentity.sync.MetaTileEntitySyncer
import gregtechlite.gtlitecore.api.metatileentity.sync.SyncedMetaTileEntity
import net.minecraft.util.ResourceLocation
import net.minecraft.util.text.TextFormatting
import org.jetbrains.annotations.Range
import kotlin.math.max
import kotlin.math.min

/**
 * @param starterTier      The minimum tier of all tiered blocks in the machine, must be in [[LV], [MAX]].
 * @param tieredComponents The structure components whose tiers are read and validated after forming.
 */
abstract class LargeMachineMultiblockController(
    id: ResourceLocation,
    recipeMaps: Array<RecipeMap<*>>,
    val starterTier: @Range(from = LV.toLong(), to = MAX.toLong()) Int = LV,
    val tieredComponents: Set<UpgradeMode> = emptySet()) : MultiMapMultiblockController(id, recipeMaps), SyncedMetaTileEntity
{
    companion object
    {
        const val AUTO_PARALLEL_LIMIT = 0
    }

    override val syncer: MetaTileEntitySyncer = MetaTileEntitySyncer(this)

    private val componentTiers = obj2IntHashMapOf<UpgradeMode>()

    private val nonStarterTierComponents = setOf(
        UpgradeMode.CLEANROOM_CASING,
        UpgradeMode.WIRE_COIL,
        UpgradeMode.WIRE_COIL_TEMPERATURE
    )

    var tier: Int = 0
        protected set

    val tierLevel: Int
        get() = max(0, tier - starterTier)

    val voltageTier: Int
        get() = getTierByVoltage(recipeMapWorkable.maxVoltage).toInt()

    val voltageTierLevel: Int
        get() = max(0, voltageTier - starterTier)

    var isSubTickOverclockingEnabled: Boolean by syncer.syncedBoolean(true)

    private var configuredParallelLimit: Int by syncer.syncedInt(AUTO_PARALLEL_LIMIT)

    val structuralParallelLimit: Int
        get() = (recipeMapWorkable as? LargeMachineEfficiencyProvider)?.structuralParallelLimit() ?: 1

    val effectiveParallelLimit: Int
        get() = limitParallel(structuralParallelLimit)

    init
    {
        require(starterTier in LV..MAX) { "The starter tier must within LV (1) and MAX (14)." }
    }

    override fun formStructure(context: PatternMatchContext)
    {
        super.formStructure(context)
        refreshComponentTiers(context)

        if (componentTiers.any { (component, componentTier) ->
                component !in nonStarterTierComponents && componentTier < starterTier })
            invalidateStructure()
    }

    fun refreshComponentTiers(context: PatternMatchContext)
    {
        componentTiers.clear()
        var lowestTier = Int.MAX_VALUE
        for (component in tieredComponents)
        {
            val componentTier = componentTier(context, component)
            componentTiers[component] = componentTier
            if (component !in nonStarterTierComponents && componentTier < lowestTier)
                lowestTier = componentTier
        }
        tier = if (lowestTier == Int.MAX_VALUE) 0 else lowestTier
    }

    override fun invalidateStructure()
    {
        super.invalidateStructure()
        componentTiers.clear()
        tier = 0
    }

    fun componentTier(component: UpgradeMode): Int
    {
        if (component == UpgradeMode.VOLTAGE_TIER)
            return voltageTier
        return componentTiers[component] ?: 0
    }

    fun componentTierLevel(component: UpgradeMode): Int
        = max(0, componentTier(component) - starterTier)

    fun limitParallel(limit: Int): Int
        = if (configuredParallelLimit <= AUTO_PARALLEL_LIMIT) limit else min(limit, configuredParallelLimit)

    fun setMaxParallelLimit(limit: Int)
    {
        if (!isStructureFormed)
            return
        configuredParallelLimit = if (limit >= structuralParallelLimit) AUTO_PARALLEL_LIMIT
                                  else limit.coerceAtLeast(1)
    }

    override fun configureDisplayText(builder: MultiblockUIBuilder)
    {
        val provider = recipeMapWorkable as? LargeMachineEfficiencyProvider ?: return
        builder.setWorkingStatus(recipeMapWorkable.isWorkingEnabled, recipeMapWorkable.isActive)
            .addCustom { keyManager, syncer ->
                val mapIndex = syncer.syncInt(recipeMapIndex)
                if (!isStructureFormed)
                    return@addCustom
                val map = availableRecipeMaps.getOrNull(mapIndex) ?: return@addCustom
                val mapName = KeyUtil.lang(TextFormatting.YELLOW, map.translationKey)
                keyManager.add(KeyUtil.lang(TextFormatting.GRAY, "gregtech.multiblock.machine_mode", mapName))
            }
            .addEnergyUsageLine(energyContainer)
            .addEnergyTierLine(voltageTier)
            .addParallelsLine(recipeMapWorkable.parallelLimit)
            .addCustom { keyManager, syncer ->
                if (!isStructureFormed)
                    return@addCustom

                val duration = syncer.syncInt(provider::durationReductionPercent)
                if (duration > 0)
                {
                    val durationKey = KeyUtil.number(TextFormatting.GREEN, duration.toLong(), "%")
                    keyManager.add(KeyUtil.lang(TextFormatting.GRAY, "gtlitecore.tooltip.machine.efficiency.duration", durationKey))
                }

                val energy = syncer.syncInt(provider::energyReductionPercent)
                if (energy > 0)
                {
                    val energyKey = KeyUtil.number(TextFormatting.GOLD, energy.toLong(), "%")
                    keyManager.add(KeyUtil.lang(TextFormatting.GRAY, "gtlitecore.tooltip.machine.efficiency.energy", energyKey))
                }
            }
            .addWorkingStatusLine()
            .addProgressLine(recipeMapWorkable.progress, recipeMapWorkable.maxProgress)
            .addRecipeOutputLine(recipeMapWorkable)
    }

    override fun createUIFactory(): MultiblockUIFactory = super.createUIFactory()
        .addScreenChildren { parent, syncManager ->
            parent.child(LargeMachineExpandableWidget(this).create(syncManager))
        }

    private fun componentTier(context: PatternMatchContext, component: UpgradeMode): Int
    {
        if (component == UpgradeMode.VOLTAGE_TIER)
            return voltageTier

        val registry = registryOf(component) ?: return 0

        val value: Any? = context.get(registry.name)
        if (value == null)
            return if (component == UpgradeMode.WIRE_COIL) 1 else 0

        return when (value)
        {
            is Int                    -> value
            is StateTier              -> value.tier
            is IHeatingCoilBlockStats -> value.tier
            else                      -> 0
        }
    }

    private fun registryOf(component: UpgradeMode): BlockAttributeRegistry<*>? = when (component)
    {
        UpgradeMode.WIRE_COIL,
        UpgradeMode.WIRE_COIL_TEMPERATURE -> GTLiteAPI.COIL_TIER
        UpgradeMode.MOTOR_CASING          -> GTLiteAPI.MOTOR_CASING_TIER
        UpgradeMode.PISTON_CASING         -> GTLiteAPI.PISTON_CASING_TIER
        UpgradeMode.PUMP_CASING           -> GTLiteAPI.PUMP_CASING_TIER
        UpgradeMode.CONVEYOR_CASING       -> GTLiteAPI.CONVEYOR_CASING_TIER
        UpgradeMode.ROBOT_ARM_CASING      -> GTLiteAPI.ROBOT_ARM_CASING_TIER
        UpgradeMode.EMITTER_CASING        -> GTLiteAPI.EMITTER_CASING_TIER
        UpgradeMode.SENSOR_CASING         -> GTLiteAPI.SENSOR_CASING_TIER
        UpgradeMode.FIELD_GEN_CASING      -> GTLiteAPI.FIELD_GEN_CASING_TIER
        UpgradeMode.PROCESSOR_CASING      -> GTLiteAPI.PROCESSOR_CASING_TIER
        UpgradeMode.BOROSILICATE_GLASS    -> GTLiteAPI.BOROSILICATE_GLASS_TIER
        UpgradeMode.CLEANROOM_CASING      -> GTLiteAPI.CLEANROOM_CASING_TIER
        UpgradeMode.FUSION_CASING         -> GTLiteAPI.FUSION_CASING_TIER
        UpgradeMode.FUSION_COIL           -> GTLiteAPI.FUSION_COIL_TIER
        UpgradeMode.FUSION_CRYOSTAT       -> GTLiteAPI.CRYOSTAT_TIER
        UpgradeMode.FUSION_DIVERTOR       -> GTLiteAPI.DIVERTOR_TIER
        UpgradeMode.FUSION_VACUUM         -> GTLiteAPI.VACUUM_TIER
        UpgradeMode.MANIPULATOR           -> GTLiteAPI.MANIPULATOR_TIER
        else                              -> null
    }
}
