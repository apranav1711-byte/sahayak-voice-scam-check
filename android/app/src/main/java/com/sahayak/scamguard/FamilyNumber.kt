package com.sahayak.scamguard

/** Local Indian mobile numbers or an explicit international prefix. */
fun familyNumber(input: String): String? {
    val number = input.trim().replace(Regex("[ ()\\-]"),"")
    return when {
        number.matches(Regex("[0-9]{10}")) -> "91$number"
        number.matches(Regex("91[0-9]{10}")) -> number
        number.matches(Regex("\\+[1-9][0-9]{7,14}")) -> number.drop(1)
        else -> null
    }
}
