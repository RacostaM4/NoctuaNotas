package com.noctuasilens.notas.ui.splash

import androidx.compose.runtime.Composable
import com.noctuasilens.core.design.branding.NoctuaAppBrand
import com.noctuasilens.core.design.branding.NoctuaBrandSplash

@Composable
fun NotesSplashScreen(
    onTimeout: () -> Unit
) {
    NoctuaBrandSplash(
        brand = NoctuaAppBrand.PLUMA,
        onFinished = onTimeout
    )
}
