package gregtechlite.gtlitecore.api.recipe.frontend

import net.minecraft.item.ItemStack

// TODO: Change to collection delegating interface syntax usage?
object NuclearFuelRecipeFrontend
{
    private val innerFuels = linkedMapOf<NuclearFuelKey, NuclearFuel>()
    private val innerFuelsById = linkedMapOf<String, NuclearFuel>()

    val values: Collection<NuclearFuel>
        get() = innerFuels.values

    fun clear()
    {
        innerFuels.clear()
        innerFuelsById.clear()
    }

    fun register(fuel: NuclearFuel)
    {
        require(!fuel.fuel.isEmpty) { "Nuclear fuel item is empty: ${fuel.material} ${fuel.rodType}" }
        require(!fuel.depleted.isEmpty) { "Nuclear depleted fuel item is empty: ${fuel.material} ${fuel.rodType}" }
        val previousFuel = innerFuels.put(fuel.key, fuel)
        require(previousFuel == null) { "Duplicate nuclear fuel: ${fuel.material} ${fuel.rodType}" }
        val previousFuelById = innerFuelsById.put(fuel.id, fuel)
        require(previousFuelById == null) { "Duplicate nuclear fuel id: ${fuel.id}" }
    }

    operator fun get(stack: ItemStack): NuclearFuel?
        = if (stack.isEmpty) null else innerFuels[NuclearFuelKey(stack.item, stack.itemDamage)]

    fun keyOf(stack: ItemStack): NuclearFuelKey?
    {
        if (stack.isEmpty)
            return null
        val key = NuclearFuelKey(stack.item, stack.itemDamage)
        return if (innerFuels.containsKey(key)) key else null
    }

    fun idOf(stack: ItemStack): String?
        = if (stack.isEmpty) null else "${stack.item.registryName}@${stack.itemDamage}"

    fun getById(id: String): NuclearFuel? = innerFuelsById[id]

    fun isSameFuel(first: ItemStack, second: ItemStack): Boolean
    {
        val key = keyOf(first) ?: return false
        return key == keyOf(second)
    }
}
