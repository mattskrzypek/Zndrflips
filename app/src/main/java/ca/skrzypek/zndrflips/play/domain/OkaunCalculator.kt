package ca.skrzypek.zndrflips.play.domain

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Arbitrary-precision Okaun, Eye of Chaos power/toughness doubling engine.
 * Each coin flip won doubles Okaun's power and toughness: base * 2^wins.
 */
object OkaunCalculator {
    private val ONE_MILLION = BigInteger.valueOf(1_000_000L)
    private val ONE_BILLION = BigInteger.valueOf(1_000_000_000L)
    private val ONE_TRILLION = BigInteger.valueOf(1_000_000_000_000L)
    private val ONE_QUADRILLION = BigInteger.valueOf(1_000_000_000_000_000L)

    data class PowerToughness(
        val power: BigInteger,
        val toughness: BigInteger,
    )

    fun calculate(
        basePower: Int = 3,
        baseToughness: Int = 3,
        wins: Int,
        turnPowerBuff: Int = 0,
        turnToughnessBuff: Int = 0,
        buffBeforeDoubling: Boolean = false,
    ): PowerToughness {
        val safeWins = wins.coerceAtLeast(0)
        val multiplier = BigInteger.ONE.shiftLeft(safeWins)
        return if (buffBeforeDoubling) {
            val effectivePower = (basePower + turnPowerBuff).coerceAtLeast(0).toLong()
            val effectiveToughness = (baseToughness + turnToughnessBuff).coerceAtLeast(0).toLong()
            PowerToughness(
                power = BigInteger.valueOf(effectivePower).multiply(multiplier),
                toughness = BigInteger.valueOf(effectiveToughness).multiply(multiplier),
            )
        } else {
            val safeBasePower = basePower.coerceAtLeast(0).toLong()
            val safeBaseToughness = baseToughness.coerceAtLeast(0).toLong()
            val doubledPower = BigInteger.valueOf(safeBasePower).multiply(multiplier)
            val doubledToughness = BigInteger.valueOf(safeBaseToughness).multiply(multiplier)
            PowerToughness(
                power = doubledPower.add(BigInteger.valueOf(turnPowerBuff.toLong())).max(BigInteger.ZERO),
                toughness = doubledToughness.add(BigInteger.valueOf(turnToughnessBuff.toLong())).max(BigInteger.ZERO),
            )
        }
    }

    fun formatPair(pt: PowerToughness): String =
        "${formatStat(pt.power)} / ${formatStat(pt.toughness)}"

    fun formatPair(
        basePower: Int,
        baseToughness: Int,
        wins: Int,
        turnPowerBuff: Int = 0,
        turnToughnessBuff: Int = 0,
        buffBeforeDoubling: Boolean = false,
    ): String = formatPair(
        calculate(
            basePower = basePower,
            baseToughness = baseToughness,
            wins = wins,
            turnPowerBuff = turnPowerBuff,
            turnToughnessBuff = turnToughnessBuff,
            buffBeforeDoubling = buffBeforeDoubling,
        )
    )

    /**
     * Formats exact stats up to 999,999 with grouping commas (e.g., "12,288"),
     * compact suffixes up to trillions ("3.1M", "1.6B", "4.8T"), and overflow-safe
     * scientific notation ("3.38e15") for astronomical streaks.
     */
    fun formatStat(value: BigInteger): String {
        val nonNegative = value.max(BigInteger.ZERO)
        return when {
            nonNegative < ONE_MILLION -> formatWithCommas(nonNegative)
            nonNegative < ONE_BILLION -> formatCompact(nonNegative, ONE_MILLION, "M")
            nonNegative < ONE_TRILLION -> formatCompact(nonNegative, ONE_BILLION, "B")
            nonNegative < ONE_QUADRILLION -> formatCompact(nonNegative, ONE_TRILLION, "T")
            else -> formatScientific(nonNegative)
        }
    }

    private fun formatWithCommas(value: BigInteger): String {
        val formatter = DecimalFormat("#,###", DecimalFormatSymbols(Locale.US))
        return formatter.format(value)
    }

    private fun formatCompact(value: BigInteger, divisor: BigInteger, suffix: String): String {
        val scaled = BigDecimal(value).divide(BigDecimal(divisor), 1, RoundingMode.HALF_UP)
        if (scaled >= BigDecimal(1000)) {
            return when (suffix) {
                "M" -> "1B"
                "B" -> "1T"
                else -> formatScientific(value)
            }
        }
        val stripped = if (scaled.stripTrailingZeros().scale() <= 0) {
            scaled.toBigInteger().toString()
        } else {
            scaled.toPlainString()
        }
        return "$stripped$suffix"
    }

    private fun formatScientific(value: BigInteger): String {
        val digits = value.toString()
        var exponent = digits.length - 1
        val leading = digits.take(4).padEnd(4, '0')
        var mantissa = BigDecimal("${leading[0]}.${leading.substring(1)}")
            .setScale(2, RoundingMode.HALF_UP)
        if (mantissa >= BigDecimal.TEN) {
            mantissa = mantissa.divide(BigDecimal.TEN).setScale(2, RoundingMode.HALF_UP)
            exponent += 1
        }
        return "${mantissa.toPlainString()}e$exponent"
    }
}
