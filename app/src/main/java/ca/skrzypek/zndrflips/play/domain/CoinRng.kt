package ca.skrzypek.zndrflips.play.domain

import java.security.SecureRandom

/**
 * Cryptographic randomness abstraction for coin flips so all flip,
 * Krark's Thumb, chain, and batch rules are deterministically unit-testable.
 */
interface CoinRng {
    fun nextCoinSide(): CoinSide
}

class SecureCoinRng(
    private val secureRandom: SecureRandom = SecureRandom(),
) : CoinRng {
    override fun nextCoinSide(): CoinSide =
        if (secureRandom.nextBoolean()) CoinSide.HEADS else CoinSide.TAILS
}
