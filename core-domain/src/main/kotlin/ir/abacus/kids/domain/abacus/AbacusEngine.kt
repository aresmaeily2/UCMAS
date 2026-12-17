package ir.abacus.kids.domain.abacus

import kotlinx.serialization.Serializable
import kotlin.math.pow

/**
 * نمایش وضعیت یک ستون (میله) در چرتکه استاندارد ۱:۴ (سوروبان).
 *
 * @property heavenActive آیا مهره بهشتی (ارزش ۵) به سمت خط میانی حرکت کرده و فعال است؟
 * @property activeEarthCount تعداد مهره‌های زمینی فعال چسبیده به خط میانی (بین ۰ تا ۴).
 */
@Serializable
data class RodState(
    val heavenActive: Boolean = false,
    val activeEarthCount: Int = 0,
) {
    init {
        require(activeEarthCount in 0..4) {
            "تعداد مهره‌های زمینی فعال باید بین ۰ تا ۴ باشد، مقدار ورودی: $activeEarthCount"
        }
    }

    val digitValue: Int
        get() = (if (heavenActive) 5 else 0) + activeEarthCount

    companion object {
        fun fromDigit(digit: Int): RodState {
            require(digit in 0..9) { "رقم هر ستون باید بین ۰ تا ۹ باشد: $digit" }
            return RodState(
                heavenActive = digit >= 5,
                activeEarthCount = digit % 5,
            )
        }
    }
}

/**
 * وضعیت کامل چرتکه چندستونی.
 * اندیس ۰ نشان‌دهنده ستون یکان (سمت راست‌ترین ستون) و اندیس‌های بالاتر ارزش مکانی بالاتر هستند.
 */
@Serializable
data class AbacusState(
    val rods: List<RodState> = List(DEFAULT_ROD_COUNT) { RodState() },
) {
    init {
        require(rods.isNotEmpty() && rods.size <= MAX_ROD_COUNT) {
            "تعداد ستون‌های چرتکه باید بین ۱ تا $MAX_ROD_COUNT باشد."
        }
    }

    val rodCount: Int get() = rods.size

    fun toNumber(): Long {
        var total = 0L
        var multiplier = 1L
        for (rod in rods) {
            total += rod.digitValue * multiplier
            multiplier *= 10L
        }
        return total
    }

    fun maxRepresentableNumber(): Long {
        var max = 0L
        repeat(rodCount) {
            max = max * 10L + 9L
        }
        return max
    }

    companion object {
        const val DEFAULT_ROD_COUNT = 9
        const val MAX_ROD_COUNT = 9

        fun fromNumber(number: Long, rodCount: Int = DEFAULT_ROD_COUNT): AbacusState {
            require(number >= 0) { "عدد منفی روی چرتکه پایه قابل نمایش نیست: $number" }
            val maxNumber = (10.0.pow(rodCount).toLong()) - 1L
            require(number <= maxNumber) {
                "عدد $number بیش از ظرفیت $rodCount ستون چرتکه (حداکثر $maxNumber) است."
            }
            var remaining = number
            val rods = MutableList(rodCount) { RodState() }
            for (index in 0 until rodCount) {
                val digit = (remaining % 10L).toInt()
                rods[index] = RodState.fromDigit(digit)
                remaining /= 10L
            }
            return AbacusState(rods)
        }
    }
}

sealed interface BeadMoveResult {
    data class Success(
        val newState: AbacusState,
        val previousValue: Long,
        val newValue: Long,
        val delta: Long,
    ) : BeadMoveResult

    data class InvalidMove(
        val reasonCode: String,
        val userMessageFa: String,
    ) : BeadMoveResult
}

/**
 * گام آموزشی حرکت مهره‌ها برای نمایش مثال حل‌شده و راهنمای گام‌به‌گام به کودک.
 */
@Serializable
data class PedagogicalBeadStep(
    val rodIndex: Int,
    val targetRodState: RodState,
    val strategyType: StrategyType,
    val explanationFa: String,
)

@Serializable
enum class StrategyType {
    DIRECT, // حرکت مستقیم بدون مکمل
    COMPLEMENT_OF_FIVE, // مکمل ۵ (دوستان کوچک)
    COMPLEMENT_OF_TEN, // مکمل ۱۰ و انتقال به ستون بعد (دوستان بزرگ)
}

object AbacusEngine {

    /**
     * تغییر وضعیت مهره بهشتی در ستون مشخص.
     */
    fun toggleHeavenBead(state: AbacusState, rodIndex: Int, activate: Boolean): BeadMoveResult {
        if (rodIndex !in state.rods.indices) {
            return BeadMoveResult.InvalidMove(
                reasonCode = "ROD_OUT_OF_RANGE",
                userMessageFa = "ستون انتخاب‌شده معتبر نیست.",
            )
        }
        val currentRod = state.rods[rodIndex]
        if (currentRod.heavenActive == activate) {
            return BeadMoveResult.InvalidMove(
                reasonCode = "NOOP_HEAVEN_BEAD",
                userMessageFa = if (activate) "مهره بالایی (۵) از قبل فعال است." else "مهره بالایی (۵) از قبل در جای اول است.",
            )
        }
        val updatedRods = state.rods.toMutableList()
        updatedRods[rodIndex] = currentRod.copy(heavenActive = activate)
        val newState = state.copy(rods = updatedRods)
        val oldVal = state.toNumber()
        val newVal = newState.toNumber()
        return BeadMoveResult.Success(newState, oldVal, newVal, newVal - oldVal)
    }

    /**
     * تنظیم تعداد مهره‌های زمینی فعال با لمس مهره در ردیف مشخص.
     * در چرتکه واقعی، مهره‌های زمینی به صورت پیوسته به سمت خط میانی حرکت می‌کنند.
     */
    fun setEarthBeads(state: AbacusState, rodIndex: Int, newActiveCount: Int): BeadMoveResult {
        if (rodIndex !in state.rods.indices) {
            return BeadMoveResult.InvalidMove(
                reasonCode = "ROD_OUT_OF_RANGE",
                userMessageFa = "ستون انتخاب‌شده معتبر نیست.",
            )
        }
        if (newActiveCount !in 0..4) {
            return BeadMoveResult.InvalidMove(
                reasonCode = "EARTH_COUNT_OUT_OF_RANGE",
                userMessageFa = "تعداد مهره‌های پایینی باید بین ۰ تا ۴ باشد.",
            )
        }
        val currentRod = state.rods[rodIndex]
        if (currentRod.activeEarthCount == newActiveCount) {
            return BeadMoveResult.InvalidMove(
                reasonCode = "NOOP_EARTH_BEAD",
                userMessageFa = "مهره‌های پایینی همین الان در این وضعیت قرار دارند.",
            )
        }
        val updatedRods = state.rods.toMutableList()
        updatedRods[rodIndex] = currentRod.copy(activeEarthCount = newActiveCount)
        val newState = state.copy(rods = updatedRods)
        val oldVal = state.toNumber()
        val newVal = newState.toNumber()
        return BeadMoveResult.Success(newState, oldVal, newVal, newVal - oldVal)
    }

    fun reset(rodCount: Int = AbacusState.DEFAULT_ROD_COUNT): AbacusState =
        AbacusState(List(rodCount) { RodState() })

    /**
     * تولید گام‌های آموزشی دقیق برای جمع یا تفریق یک عدد روی وضعیت فعلی چرتکه.
     * تشخیص می‌دهد آیا حرکت مستقیم است، نیازمند مکمل ۵ است یا نیازمند انتقال مکانی (مکمل ۱۰).
     */
    fun explainOperationSteps(
        startState: AbacusState,
        operand: Long,
        isAddition: Boolean,
    ): List<PedagogicalBeadStep> {
        val startValue = startState.toNumber()
        val targetValue = if (isAddition) startValue + operand else startValue - operand
        require(targetValue in 0..startState.maxRepresentableNumber()) {
            "نتیجه عملیات خارج از محدوده چرتکه است."
        }

        val steps = mutableListOf<PedagogicalBeadStep>()
        var workingState = startState
        var remainingOperand = operand
        var rodIndex = 0

        while (remainingOperand > 0 && rodIndex < workingState.rodCount) {
            val digitDelta = (remainingOperand % 10L).toInt()
            remainingOperand /= 10L
            if (digitDelta == 0) {
                rodIndex++
                continue
            }

            val placeName = placeValueNameFa(rodIndex)
            val currentDigit = workingState.rods[rodIndex].digitValue
            val currentEarth = workingState.rods[rodIndex].activeEarthCount
            val currentHeaven = workingState.rods[rodIndex].heavenActive

            if (isAddition) {
                val sumDigit = currentDigit + digitDelta
                if (sumDigit <= 9) {
                    val targetRod = RodState.fromDigit(sumDigit)
                    val usesFiveComplement = !currentHeaven && targetRod.heavenActive && (digitDelta < 5)
                    val strategy = if (usesFiveComplement) StrategyType.COMPLEMENT_OF_FIVE else StrategyType.DIRECT
                    val complement = 5 - digitDelta
                    val explanation = if (usesFiveComplement) {
                        "در ستون $placeName، برای افزودن $digitDelta مهره پایینی کافی نیست؛ از دوست کوچک ۵ استفاده کن: مهره ۵ را پایین بیاور و $complement مهره پایینی را کم کن."
                    } else {
                        "در ستون $placeName، مقدار $digitDelta را مستقیماً با مهره‌ها اضافه کن."
                    }
                    workingState = updateSingleRod(workingState, rodIndex, targetRod)
                    steps.add(PedagogicalBeadStep(rodIndex, targetRod, strategy, explanation))
                } else {
                    // نیازمند انتقال به ستون بالاتر (مکمل ۱۰)
                    val newDigitInCurrentRod = sumDigit % 10
                    val targetRod = RodState.fromDigit(newDigitInCurrentRod)
                    val tenComplement = 10 - digitDelta
                    workingState = updateSingleRod(workingState, rodIndex, targetRod)
                    steps.add(
                        PedagogicalBeadStep(
                            rodIndex = rodIndex,
                            targetRodState = targetRod,
                            strategyType = StrategyType.COMPLEMENT_OF_TEN,
                            explanationFa = "در ستون $placeName، از دوست بزرگ ۱۰ استفاده کن: $tenComplement واحد از این ستون کم کن و ۱ واحد به ستون بعدی اضافه کن.",
                        ),
                    )
                    // افزودن ۱ واحد انتقالی به رقم بعدی
                    remainingOperand += 1L
                }
            } else {
                // تفریق
                val diffDigit = currentDigit - digitDelta
                if (diffDigit >= 0) {
                    val targetRod = RodState.fromDigit(diffDigit)
                    val usesFiveComplement =
                        currentHeaven && !targetRod.heavenActive && (digitDelta < 5) && (currentEarth < digitDelta)
                    val strategy = if (usesFiveComplement) StrategyType.COMPLEMENT_OF_FIVE else StrategyType.DIRECT
                    val complement = 5 - digitDelta
                    val explanation = if (usesFiveComplement) {
                        "در ستون $placeName، برای کم‌کردن $digitDelta، مهره ۵ را بالا ببر و $complement مهره پایینی اضافه کن."
                    } else {
                        "در ستون $placeName، مقدار $digitDelta را مستقیماً از مهره‌ها کم کن."
                    }
                    workingState = updateSingleRod(workingState, rodIndex, targetRod)
                    steps.add(PedagogicalBeadStep(rodIndex, targetRod, strategy, explanation))
                } else {
                    val newDigitInCurrentRod = diffDigit + 10
                    val targetRod = RodState.fromDigit(newDigitInCurrentRod)
                    val tenComplement = 10 - digitDelta
                    workingState = updateSingleRod(workingState, rodIndex, targetRod)
                    steps.add(
                        PedagogicalBeadStep(
                            rodIndex = rodIndex,
                            targetRodState = targetRod,
                            strategyType = StrategyType.COMPLEMENT_OF_TEN,
                            explanationFa = "در ستون $placeName، ۱ واحد از ستون بالاتر قرض بگیر و $tenComplement واحد به این ستون اضافه کن.",
                        ),
                    )
                    remainingOperand += 1L
                }
            }
            rodIndex++
        }
        return steps
    }

    private fun updateSingleRod(state: AbacusState, rodIndex: Int, rodState: RodState): AbacusState {
        val list = state.rods.toMutableList()
        list[rodIndex] = rodState
        return state.copy(rods = list)
    }

    fun placeValueNameFa(rodIndex: Int): String = when (rodIndex) {
        0 -> "یکان"
        1 -> "دهگان"
        2 -> "صدگان"
        3 -> "هزارگان"
        4 -> "ده‌هزارگان"
        5 -> "صدهزارگان"
        6 -> "میلیون"
        7 -> "ده‌میلیون"
        8 -> "صدمیلیون"
        else -> "ستون ${rodIndex + 1}"
    }
}
