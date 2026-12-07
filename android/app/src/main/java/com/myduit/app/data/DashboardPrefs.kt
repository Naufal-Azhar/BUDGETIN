package com.myduit.app.data

object DashboardWidget {
    const val HERO = "hero"
    const val WALLETS = "wallets"
    const val METRICS = "metrics"
    const val CHART = "chart"
    const val FORECAST = "forecast"
    const val BUDGET = "budget"
    const val CATEGORIES = "categories"
    const val GOALS = "goals"
    const val DEBTS = "debts"
    const val RECENT = "recent"

    val all = listOf(HERO, WALLETS, METRICS, CHART, FORECAST, BUDGET, CATEGORIES, GOALS, DEBTS, RECENT)
    val defaultOrder = all
}
