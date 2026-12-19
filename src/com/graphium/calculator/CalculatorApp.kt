package com.graphium.calculator

import android.app.Application
import com.google.android.material.color.DynamicColors

class CalculatorApp : Application() {
    override fun onCreate() {
        super.onCreate()
        DynamicColors.applyToActivitiesIfAvailable(this)
    }
}
