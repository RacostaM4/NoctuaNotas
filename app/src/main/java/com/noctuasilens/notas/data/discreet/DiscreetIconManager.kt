package com.noctuasilens.notas.data.discreet

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

enum class DiscreetIconMode(
    val label: String,
    val aliasClassName: String
) {
    DEFAULT("Noctua Notas (Oficial)", "com.noctuasilens.notas.LauncherDefault"),
    CALCULATOR("Calculadora (Discreto)", "com.noctuasilens.notas.LauncherCalculator"),
    UTILITY("Utilidades (Discreto)", "com.noctuasilens.notas.LauncherUtility")
}

object DiscreetIconManager {

    fun getCurrentMode(context: Context): DiscreetIconMode {
        val pm = context.packageManager
        val pkg = context.packageName
        for (mode in DiscreetIconMode.entries) {
            val component = ComponentName(pkg, mode.aliasClassName)
            if (pm.getComponentEnabledSetting(component) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return mode
            }
        }
        return DiscreetIconMode.DEFAULT
    }

    fun applyMode(context: Context, mode: DiscreetIconMode) {
        val pm = context.packageManager
        val pkg = context.packageName
        // Habilita primero el alias nuevo para evitar quedar temporalmente sin lanzadores activos
        val targetComponent = ComponentName(pkg, mode.aliasClassName)
        pm.setComponentEnabledSetting(
            targetComponent,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        for (candidate in DiscreetIconMode.entries) {
            if (candidate == mode) continue
            val otherComponent = ComponentName(pkg, candidate.aliasClassName)
            pm.setComponentEnabledSetting(
                otherComponent,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
