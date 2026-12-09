package gregtechlite.gtlitecore.api.pattern

import gregtech.api.GTValues
import gregtech.api.block.IHeatingCoilBlockStats
import gregtech.api.block.VariantActiveBlock
import gregtech.api.capability.GregtechCapabilities
import gregtech.api.capability.IEnergyContainer
import gregtech.api.metatileentity.multiblock.MultiblockAbility
import gregtech.api.metatileentity.multiblock.MultiblockWithDisplayBase
import gregtech.api.pattern.PatternMatchContext
import gregtech.api.pattern.PatternStringError
import gregtech.api.pattern.TraceabilityPredicate
import gregtech.api.util.BlockInfo
import gregtech.api.util.GTUtility
import gregtechlite.gtlitecore.api.GTLiteAPI
import gregtechlite.gtlitecore.api.block.attribute.BlockAttributeRegistry
import gregtechlite.gtlitecore.api.block.attribute.StateTier
import gregtechlite.gtlitecore.common.block.variant.QuantumStorageUnit
import net.minecraft.block.state.IBlockState
import net.minecraft.util.math.BlockPos
import java.math.BigInteger
import java.util.*

object TraceabilityPredicates
{
    @JvmStatic
    val SNOW_LAYER = TraceabilityPredicate { GTUtility.isBlockSnow(it.blockState) }

    // region Tiered Block Stats

    @JvmStatic
    fun motorCasings(minTier: Int) = tierBlock(GTLiteAPI.MOTOR_CASING_TIER, minTier = minTier)

    @JvmStatic
    fun pistonCasings(minTier: Int) = tierBlock(GTLiteAPI.PISTON_CASING_TIER, minTier = minTier)

    @JvmStatic
    fun pumpCasings(minTier: Int) = tierBlock(GTLiteAPI.PUMP_CASING_TIER, minTier = minTier)

    @JvmStatic
    fun conveyorCasings(minTier: Int) = tierBlock(GTLiteAPI.CONVEYOR_CASING_TIER, minTier = minTier)

    @JvmStatic
    fun robotArmCasings(minTier: Int) = tierBlock(GTLiteAPI.ROBOT_ARM_CASING_TIER, minTier = minTier)

    @JvmStatic
    fun emitterCasings(minTier: Int) = tierBlock(GTLiteAPI.EMITTER_CASING_TIER, minTier = minTier)

    @JvmStatic
    fun sensorCasings(minTier: Int) = tierBlock(GTLiteAPI.SENSOR_CASING_TIER, minTier = minTier)

    @JvmStatic
    fun fieldGenCasings(minTier: Int) = tierBlock(GTLiteAPI.FIELD_GEN_CASING_TIER, minTier = minTier)

    @JvmStatic
    fun processorCasings(minTier: Int) = tierBlock(GTLiteAPI.PROCESSOR_CASING_TIER, minTier = minTier)

    @JvmStatic
    fun borosilicateGlasses(minTier: Int) = tierBlock(GTLiteAPI.BOROSILICATE_GLASS_TIER, minTier = minTier)

    @JvmStatic
    fun fusionCasings(minTier: Int) = tierBlock(GTLiteAPI.FUSION_CASING_TIER, minTier = minTier)

    @JvmStatic
    fun fusionCoils(minTier: Int) = tierBlock(GTLiteAPI.FUSION_COIL_TIER, minTier = minTier)

    @JvmStatic
    fun cryostats(minTier: Int) = tierBlock(GTLiteAPI.CRYOSTAT_TIER, minTier = minTier)

    @JvmStatic
    fun divertors(minTier: Int) = tierBlock(GTLiteAPI.DIVERTOR_TIER, minTier = minTier)

    @JvmStatic
    fun fusionVacuums(minTier: Int) = tierBlock(GTLiteAPI.VACUUM_TIER, minTier = minTier)

    @JvmStatic
    fun componentCasings() = tierBlock(GTLiteAPI.COMPONENT_CASING_TIER)

    @JvmStatic
    fun nuclearReactorCores() = tierBlock(GTLiteAPI.NUCLEAR_REACTOR_CORE_TIER)

    @JvmStatic
    fun manipulators() = tierBlock(GTLiteAPI.MANIPULATOR_TIER)

    @JvmStatic
    fun shieldingCores() = tierBlock(GTLiteAPI.SHIELDING_CORE_TIER)

    @JvmStatic
    fun accelerationTracks() = tierBlock(GTLiteAPI.ACCELERATION_TRACK_TIER)

    @JvmStatic
    fun eohSpacetimeFieldGens() = tierBlock(GTLiteAPI.EOH_SPACETIME_FIELD_GEN_TIER)

    @JvmStatic
    fun standardSpacetimeFieldGens() = tierBlock(GTLiteAPI.STANDARD_SPACETIME_FIELD_GEN_TIER)

    @JvmStatic
    fun eohTimeAccelerationFieldGens() = tierBlock(GTLiteAPI.EOH_TIME_ACCELERATION_FIELD_GEN_TIER)

    @JvmStatic
    fun standardTimeAccelerationFieldGens() = tierBlock(GTLiteAPI.STANDARD_TIME_ACCELERATION_FIELD_GEN_TIER)

    @JvmStatic
    fun eohStabilizationFieldGens() = tierBlock(GTLiteAPI.EOH_STABILIZATION_FIELD_GEN_TIER)

    @JvmStatic
    fun standardStabilizationFieldGens() = tierBlock(GTLiteAPI.STANDARD_STABILIZATION_FIELD_GEN_TIER)

    @JvmStatic
    fun cleanroomCasings(minTier: Int) = tierBlock(GTLiteAPI.CLEANROOM_CASING_TIER, minTier = minTier)

    @JvmStatic
    fun coils(minTier: Int) = tierBlock(GTLiteAPI.COIL_TIER, minTier = minTier)

    // endregion

    // region Block Attribute Getter

    @JvmStatic
    fun tierBlock(registry: BlockAttributeRegistry<*>,
                  candidateFilter: (IBlockState) -> Boolean = { true },
                  errorKey: String = "gregtech.multiblock.pattern.error.casing",
                  minTier: Int = 0,
                  tierGetter: (Any) -> Int = { value ->
                      when (value)
                      {
                          is Int                    -> value
                          is StateTier              -> value.tier
                          is IHeatingCoilBlockStats -> value.tier
                          else                      -> 0
                      }
                  }) = TraceabilityPredicate().apply {
        common.add(GTLitePredicate({ worldState ->
            val blockState = worldState.blockState
            val context = worldState.matchContext
            registry.getAttribute(blockState)?.let {
                if (tierGetter(it) < minTier)
                    return@GTLitePredicate false

                if (context.getOrPut(registry.name, it) == it)
                {
                    if (blockState.getBlock() is VariantActiveBlock<*>)
                        context.getOrCreate("VABlock") { LinkedList<BlockPos>() }.add(worldState.pos)
                    return@let true
                }
                else
                {
                    worldState.setError(PatternStringError(errorKey))
                    return@let false
                }
            } ?: false
        }, lazy {
            registry.ascendingBlocks
                    .filter(candidateFilter)
                    .filter { state ->
                        registry.getAttribute(state)?.let { tierGetter(it) >= minTier } ?: false
                    }
                    .map(::BlockInfo)
                    .toTypedArray()
        }::value, true, registry))
    }

    @JvmStatic
    fun <T> PatternMatchContext.getAttributeOrDefault(registry: BlockAttributeRegistry<T>, default: T): T
        = getOrDefault(registry.name, default)

    @JvmStatic
    fun <T : StateTier> PatternMatchContext.getTierOrDefault(registry: BlockAttributeRegistry<T>, default: Int): Int
        = getOrDefault<T>(registry.name, null)?.tier ?: default

    // endregion

    @JvmField
    val WIRELESS_ENERGY_STORAGE = MultiblockAbility("wireless_energy_storage", IEnergyContainer::class.java).also {
        MultiblockAbility.REGISTRY[it] = arrayListOf()
    }

    @JvmStatic
    fun energyOutputPredicate(voltageTier: Int): TraceabilityPredicate
    {
        val abilities = MultiblockAbility.REGISTRY[MultiblockAbility.OUTPUT_ENERGY]
        abilities!!.addAll(MultiblockAbility.REGISTRY[MultiblockAbility.SUBSTATION_OUTPUT_ENERGY]!!)
        return MultiblockWithDisplayBase.metaTileEntities(*abilities
                .filter { mte ->
                    val container = mte.getCapability(GregtechCapabilities.CAPABILITY_ENERGY_CONTAINER, null)
                    container != null && container.outputVoltage <= GTValues.V[voltageTier]
                }.toTypedArray())
            .addTooltip("gregtech.multiblock.pattern.error.limited.1", GTValues.VN[GTValues.LV])
            .addTooltip("gregtech.multiblock.pattern.error.limited.0", GTValues.VN[voltageTier])
    }


    @JvmStatic
    fun energyInputHatches(minTier: Int, min: Int = 1, max: Int = 3): TraceabilityPredicate
    {
        val abilities = MultiblockAbility.REGISTRY[MultiblockAbility.INPUT_ENERGY] ?: return TraceabilityPredicate()
        val minVoltage = GTValues.V[minTier.coerceIn(GTValues.ULV, GTValues.MAX)]
        return MultiblockWithDisplayBase.metaTileEntities(*abilities.filter { mte ->
            val container = mte.getCapability(GregtechCapabilities.CAPABILITY_ENERGY_CONTAINER, null)
            container != null && container.inputVoltage >= minVoltage
        }.toTypedArray())
            .setMinGlobalLimited(min)
            .setMaxGlobalLimited(max)
            .setPreviewCount(1)
    }

    @JvmStatic
    fun optionalStates(symbol: String, vararg allowedStates: IBlockState) = TraceabilityPredicate().apply {
        common.add(GTLitePredicate({ blockWorldState ->
            val state: IBlockState = blockWorldState.blockState
            if (state.block is VariantActiveBlock<*>)
            {
                blockWorldState.matchContext.getOrPut("VABlock", LinkedList<BlockPos>())
                    .add(blockWorldState.pos)
            }
            if (allowedStates.contains(state))
                return@GTLitePredicate blockWorldState.matchContext.getOrPut(symbol, true)
            return@GTLitePredicate blockWorldState.matchContext.get<String>(symbol) == null
        }, { allowedStates.map(::BlockInfo).toTypedArray() }, optionalGroup = symbol))
    }

    @JvmStatic
    fun quantumStorageUnits(): TraceabilityPredicate = TraceabilityPredicate().apply {
        common.add(GTLitePredicate({ worldState ->
            val tier = GTLiteAPI.QUANTUM_STORAGE_UNIT_TIER.getAttribute(worldState.blockState)
            val variant = tier?.let { QuantumStorageUnit.entries[(it - 1).coerceIn(0, QuantumStorageUnit.entries.size - 1)] }
            variant?.let {
                val counts = worldState.matchContext.getOrCreate(QuantumStorageUnitCounter.KEY) { QuantumStorageUnitCounter() }
                counts.totalCapacity = counts.totalCapacity.add(it.totalCapacity)
                counts.distinctSlots += it.distinctSlots
                true
            } ?: false
        }, { GTLiteAPI.QUANTUM_STORAGE_UNIT_TIER.ascendingBlocks.map { BlockInfo(it, null) }.toTypedArray() },
            registry = GTLiteAPI.QUANTUM_STORAGE_UNIT_TIER))
    }

    fun readBlockCount(context: PatternMatchContext): QuantumStorageUnitCounter
        = context.get(QuantumStorageUnitCounter.KEY) as? QuantumStorageUnitCounter ?: QuantumStorageUnitCounter()

    class QuantumStorageUnitCounter
    {
        var totalCapacity: BigInteger = BigInteger.ZERO
        var distinctSlots: Int = 0

        companion object
        {
            const val KEY = "QuantumStorageUnitCount"
        }
    }
}
