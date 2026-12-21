# DeliveryAppRiderKotlin
DeliveryAppRiderKotlin

Aplicación Android **CHASQUI Domiciliarios** migrada progresivamente desde Java/XML a **Kotlin, Jetpack Compose, Material 3 y MVVM**, conservando la equivalencia funcional del sistema original y la identidad visual **CHASQUI V1** (español de Colombia `es-CO`).

> **Nota de origen:** publicada en rama `develop` desde el punto de control local saneado `5dc7168b` (sin keystores `.jks`, sin APKs heredados, sin `google-services.json` ni configuraciones privadas).

## Arquitectura y migración

- **Stack objetivo:** Kotlin, Jetpack Compose, Material 3, ViewModels, Coroutines, `StateFlow`, flujo unidireccional de datos, repositorios desacoplados y almacenamiento seguro de sesión (`SecureTokenStore`).
- **Cobertura visual:** **100% (24 / 24)** pantallas y pestañas en Kotlin + Compose M3.
- **Equivalencia funcional:** **100% (26 / 26)** preservando los servicios críticos (`RiderLocationService.java`, `MyFirebaseMessagingService.java`), pedidos pendientes/entregados, aceptación/rechazo, cobro en efectivo, firma digital, caja diaria, handover de recaudos, ganancias, reportes, recargas y manejo de expiración de sesión (`401`).

## Requisitos técnicos

- **JDK:** 21 (verificado con Amazon Corretto `21.0.5`).
- **Gradle / AGP:** Gradle `9.1.0` · Android Gradle Plugin `9.0.1`.
- **Android SDK:** `compileSdk 36` · `targetSdk 36` · `minSdk 23` · Build Tools `36.0.0`.
- **Firebase / OneSignal (opcional en local):** el repositorio **no incluye** `app/google-services.json`, keystores `.jks` ni IDs reales. Para habilitar Firebase localmente, copiar `app/google-services.example.json` a `app/google-services.json` (ignorado por Git) y pasar `-PchasquiOneSignalAppId=<UUID>`.

## Separación de entornos (`ApiEnvironment`)

| Entorno | URL / Activación | Uso |
|---|---|---|
| `MOCK_LAB` *(por defecto)* | `http://127.0.0.1:18080/` (sin parámetros) | Pruebas aisladas sin backend real ni producción |
| `INTEGRATED_LAB` | `-PchasquiApiUrl=http://127.0.0.1:6284/` (con `adb reverse tcp:6284 tcp:6284`) | Laboratorio integrado NestJS Mobile API v1 + MariaDB `delivery_manual` |
| `PRODUCTION` | `-PchasquiApiUrl=https://<host-autorizado>/` | Exclusivo para despliegues autorizados con TLS estricto |

## Compilación y pruebas

```powershell
# Compilar y ejecutar pruebas unitarias (por defecto apunta a MOCK_LAB 18080)
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --max-workers=1

# Compilar APK debug para laboratorio integrado NestJS (6284)
adb reverse tcp:6284 tcp:6284
.\gradlew.bat assembleDebug "-PchasquiApiUrl=http://127.0.0.1:6284/" --no-daemon --max-workers=1
```

## Integración con NestJS Mobile API v1 (`/api/mobile/v1`)

- **Cobertura verificada en vivo:** **20 / 23 operaciones concretas de Domiciliario (87.0%)** sobre `delivery_manual` (total combinado Cliente + Domiciliario: **45 / 49 = 91.8%** sin duplicidades).
- **Operaciones de identidad cableadas y verificadas en backend:** `POST /rider/password`, `POST /rider/recovery/request`, `POST /rider/recovery/confirm` (cableadas en `NestJsRiderMobileService.kt`; verificadas por Codex en `smoke-mobile-identity.py`, omitidas sobre la cuenta principal de laboratorio para no rotar su contraseña).
- **Seguridad verificada:** aislamiento entre roles (`401/403`), rechazo de transiciones sobre pedidos no asignados (`400/403/404`), idempotencia en aceptación y entrega con cobro/firma (`replayed=true`), revocación `401` post-logout y redirección limpia a login ante sesión expirada.

## Reservas y dependencias externas pendientes

- **PQR móvil:** bloqueado en backend hasta validación de contrato.
- **Cartografía autoalojada:** requiere servicio local de tiles en puerto `6283` (`adb reverse tcp:6283 tcp:6283`) para calles rasterizadas en laboratorio aislado.
- **Push FCM externo (`image_url` / `icon_url`):** soporte retrocompatible preparado; envío externo deshabilitado en laboratorio.
