# VaultCOP

Bóveda financiera personal 100% offline para Android, enfocada en el control claro del peso colombiano (COP). Sin sincronización en la nube, sin anuncios y sin funciones sociales.

## Características principales

- **Privacidad y seguridad local:** bloqueo con `BiometricPrompt`, bloqueo automático al pasar a segundo plano, `FLAG_SECURE` en multitarea y PIN de 4 dígitos hasheado con SHA-256.
- **Formato COP configurable:** cifras tabulares (`tnum`), separador de miles configurable (`DOT` por defecto `1.250.000` o `COMMA`), ocultamiento rápido de saldos y escala reducida para montos menores a `$ 1.000`.
- **Cuentas y operaciones atómicas:** cuentas iniciales (`Efectivo`, `Nequi`, `Daviplata`, `Bancolombia`, `Tarjeta`), cuentas personalizadas, transferencias internas, edición/eliminación con opción **Deshacer** y regla opcional del **4x1000**.
- **Préstamos y abonos:** seguimiento de *Me deben* y *Debo*, abonos parciales, comprobantes para WhatsApp y recordatorios offline con `WorkManager`.
- **Planeación y gráficas:** presupuestos mensuales con alertas al `80%` y `100%`, metas de ahorro, gastos fijos recurrentes y gráficas en `Canvas` (`VaultCharts.kt`).
- **Gestor de temas y logo dinámico:** temas ejecutivos (`VaultCOP Banca Glass`), editor de paletas con restauración a valores de fábrica y `VaultLogo.kt` con tintado dinámico vinculado al color de acento.
- **Respaldo local:** exportación e importación validada en **JSON** y reportes en **CSV** (`;`).

## Stack técnico

- **Lenguaje y UI:** Kotlin, Jetpack Compose, Material 3, MVVM
- **Persistencia local:** Room (con migraciones), DataStore
- **Tareas en segundo plano:** WorkManager
- **Seguridad:** AndroidX Biometric (`FragmentActivity`)

## Descarga e instalación

1. Ve a la sección **Releases** de este repositorio.
2. Descarga el archivo `app-release.apk` de la última versión.
3. En tu teléfono Android, permite instalar desde el navegador o gestor de archivos si el sistema lo solicita e instala la aplicación.

## Compilación local

```bash
./gradlew assembleDebug
