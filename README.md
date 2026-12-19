# Noctua Notas (`com.noctuasilens.notas`)

Bóveda de notas multimedia **100% local, cifrada con AES-256-GCM y sin permiso de Internet**, construida sobre [`noctua-core`](https://github.com/RacostaM4/noctua-core) como parte del ecosistema **Noctua Security**.

## Características principales (V1)
- **Recorrido guiado inicial interactivo (con botón *Omitir*):** explica cómo funciona la privacidad local y permite configurar tema visual y seguridad paso a paso al primer inicio.
- **Categorías creadas por el usuario:** crea, renombra, elige color y filtra tus notas por categorías personalizadas.
- **Editor amplio y personalizable:** formato enriquecido (negrita, cursiva, encabezados), estilos tipográficos (*Moderna*, *Editorial*, *Código*), 3 tamaños de letra, 6 colores de acento WCAG AA y listas de tareas (*checklists*) interactivas.
- **Imágenes cifradas sin EXIF:** adjunta fotos mediante el selector nativo del sistema (*Photo Picker*, sin pedir permisos invasivos de almacenamiento), elimina metadatos EXIF y las cifra con AES-256-GCM en la bóveda privada.
- **Notas de voz cifradas en RAM:** graba audio bajo demanda (`RECORD_AUDIO`), cifra inmediatamente el archivo con AES-256-GCM destruyendo el temporal y reproduce directamente desde memoria RAM (`MediaDataSource`).
- **Seguridad blindada (`noctua-core`):** 0 permiso `INTERNET`, `android:allowBackup="false"`, bloqueo biométrico/PIN, auto-bloqueo por inactividad, `FLAG_SECURE` anti-capturas y respaldos portables cifrados con contraseña (PBKDF2 310,000 iteraciones).

## Compilación local
Requiere `../noctua-core` junto a este repositorio (`includeBuild("../noctua-core")`).
```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug --no-daemon
```
