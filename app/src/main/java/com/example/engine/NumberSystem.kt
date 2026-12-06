package com.example.engine

/**
 * Represents the supported number system families and bases.
 */
enum class NumberSystemFamily(
    val displayName: String,
    val shortName: String,
    val description: String,
) {
    STANDARD(
        displayName = "Standard Positional",
        shortName = "STD",
        description = "Positional bases 2–36 using digits 0–9 and A–Z.",
    ),
    BIJECTIVE(
        displayName = "Bijective Numeration",
        shortName = "BIJ",
        description = "Bijective bases 2–36 with digits 1 through base and no zero digit.",
    ),
    BALANCED_TERNARY(
        displayName = "Balanced Ternary",
        shortName = "BT3",
        description = "Signed base-3 system with digits T (-1), 0 (0), and 1 (+1).",
    ),
    BASE_DEL(
        displayName = "Base DEL",
        shortName = "DEL",
        description = "Modular custom number-system mode ready for pluggable encoding rules.",
    ),
}

sealed interface NumberSystem {
    val family: NumberSystemFamily
    val label: String
    val shortLabel: String

    data class Standard(val base: Int) : NumberSystem {
        init {
            require(base in 2..36) { "Standard base must be between 2 and 36, got $base" }
        }

        override val family: NumberSystemFamily = NumberSystemFamily.STANDARD
        override val label: String = when (base) {
            2 -> "Binary (Base 2)"
            8 -> "Octal (Base 8)"
            10 -> "Decimal (Base 10)"
            16 -> "Hexadecimal (Base 16)"
            else -> "Base $base"
        }
        override val shortLabel: String = "B$base"
    }

    data class Bijective(val base: Int) : NumberSystem {
        init {
            require(base in 2..36) { "Bijective base must be between 2 and 36, got $base" }
        }

        override val family: NumberSystemFamily = NumberSystemFamily.BIJECTIVE
        override val label: String = "Bijective Base $base"
        override val shortLabel: String = "BIJ-$base"
    }

    data object BalancedTernary : NumberSystem {
        override val family: NumberSystemFamily = NumberSystemFamily.BALANCED_TERNARY
        override val label: String = "Balanced Ternary (Base 3)"
        override val shortLabel: String = "BAL-3"
    }

    data object BaseDel : NumberSystem {
        override val family: NumberSystemFamily = NumberSystemFamily.BASE_DEL
        override val label: String = "Base DEL (Modular)"
        override val shortLabel: String = "DEL"
    }

    companion object {
        val Binary = Standard(2)
        val Octal = Standard(8)
        val Decimal = Standard(10)
        val Hexadecimal = Standard(16)
        val Base36 = Standard(36)
    }
}
