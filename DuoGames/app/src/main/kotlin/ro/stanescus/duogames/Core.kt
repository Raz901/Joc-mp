package ro.stanescus.duogames

import kotlin.random.Random

const val ONGOING = -2
const val DRAWN = -1
const val PASS = 9999

/** Generator pseudo-aleator copiabil (stare deterministă, necesar pentru undo și reluare). */
class Rng(seed: Long) {
    var s: Long = if (seed == 0L) 0x9E3779B97F4A7C15uL.toLong() else seed
    fun next(): Int {
        s = s xor (s shl 13); s = s xor (s ushr 7); s = s xor (s shl 17)
        return (s ushr 33).toInt()
    }
    fun nextInt(n: Int): Int = if (n <= 1) 0 else (next() % n)
    fun copy(): Rng = Rng(s)
    fun reseed(salt: Long) { s = s xor (salt * -0x61c8864680b583ebL); if (s == 0L) s = 88172645463325252L; next(); next() }
    fun <T> shuffle(a: MutableList<T>) { for (i in a.size - 1 downTo 1) { val j = nextInt(i + 1); val t = a[i]; a[i] = a[j]; a[j] = t } }
}

/**
 * Contract comun al jocurilor pe rând. Mutările sunt întregi codificați de fiecare motor.
 * Un jucător poate continua (aceeași valoare a lui [turn]) după o mutare parțială.
 */
abstract class TurnGame {
    abstract val id: String
    abstract fun copy(): TurnGame
    open fun snapshot(): TurnGame = copy()
    abstract val turn: Int
    abstract fun moves(): IntArray
    abstract fun play(m: Int)
    abstract val winner: Int
    open fun eval(p: Int): Int = 0
    open val stochastic: Boolean get() = false
    /** Scorul afișat la final pentru jocurile pe puncte: textul fiecărui jucător (null = joc fără puncte). */
    open fun scoreStrings(): Array<String>? = null
    open val hidden: Boolean get() = false
    open val preferMcts: Boolean get() = false
    open val evalScale: Double get() = 60.0
    open val playoutCap: Int get() = 80
    /** Pentru jocuri cu informații ascunse / aleatoare: o copie în care ce nu vede [p] e re-extras. */
    /** Mutări permise utilizatorului (poate fi mai larg decât candidații AI, ex. Gomoku). */
    open fun legal(): IntArray = moves()
    /** Mutări „zgomotoase” pentru căutarea de liniștire (null = nu se folosește). */
    open fun captures(): IntArray? = null
    open val usesQuiescence: Boolean get() = false
    /** O mutare aleatorie rapidă pentru simulări (null = se alege din moves()). */
    open fun randomMove(r: Random): Int? = null
    open fun determinize(p: Int, r: Rng): TurnGame = copy()
    /** AI specializat (poate returna null pentru a folosi AI-ul generic). */
    open fun aiMove(level: Int, r: Random): Int? = null
}
