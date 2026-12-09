package gregtechlite.gtlitecore.api.metatileentity.multiblock

enum class OverclockMode
{
    STANDARD,
    PERFECT,
    PERFECT_AFTER,
    PERFECT_DOUBLE
}

private val OverclockMode.hasPerfectOC: Boolean
    get() = this == OverclockMode.PERFECT || this == OverclockMode.PERFECT_DOUBLE