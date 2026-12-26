package com.noctuasilens.notas.ui.lock

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.noctuasilens.core.design.NoctuaBadge
import com.noctuasilens.core.design.NoctuaPrimaryButton
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.notas.R

@Composable
fun VaultLockScreen(
    onRequestUnlock: () -> Unit,
    statusMessage: String? = null
) {
    val colors = NoctuaThemeTokens.colors

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = colors.textPrimary
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Surface(
                        modifier = Modifier.size(104.dp),
                        shape = RoundedCornerShape(26.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "Pluma",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        )
                    }

                    Surface(
                        modifier = Modifier.size(34.dp),
                        shape = NoctuaThemeTokens.shapes.control,
                        color = colors.primary,
                        border = BorderStroke(2.dp, colors.background)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                NoctuaBadge(text = "AES-256-GCM · Offline")

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Bóveda bloqueada",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Tus notas, checklists, fotos y audios permanecen cifrados en el dispositivo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )

                if (!statusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.warning,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                NoctuaPrimaryButton(
                    text = "Desbloquear con biometría / PIN",
                    onClick = onRequestUnlock,
                    hapticOnClick = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
