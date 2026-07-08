package com.colinho.tangible.ui

import java.text.DecimalFormat

private val moneyFmt = DecimalFormat("#,##0")

fun money(amount: Double): String = "$" + moneyFmt.format(amount)

fun parseMoney(text: String): Double =
    text.replace(",", "").replace("$", "").trim().toDoubleOrNull() ?: 0.0
