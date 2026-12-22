package com.memorypalace.check.checks

import android.util.Log
import androidx.compose.runtime.mutableStateMapOf

enum class Outcome { PASS, FAIL, WAITING }

data class CheckResult(val outcome: Outcome, val detail: String)

/** Results shown in the hub and written to logcat under the tag MPCHECK. */
object CheckLog {
    val results = mutableStateMapOf<String, CheckResult>()

    fun report(name: String, outcome: Outcome, detail: String) {
        results[name] = CheckResult(outcome, detail)
        Log.i("MPCHECK", "$name $outcome $detail")
    }

    fun pass(name: String, detail: String) = report(name, Outcome.PASS, detail)

    fun fail(name: String, detail: String) = report(name, Outcome.FAIL, detail)

    fun waiting(name: String, detail: String) = report(name, Outcome.WAITING, detail)
}
