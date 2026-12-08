# Magnus Academy (app Android)

App Android de tutorías de becados UNICAH. Consume la API de Laravel del proyecto
`Tutorias_MB2`. Los perfiles son estudiante, tutor aprobado, validador y administrador.

## Requisitos

- Android Studio con su JDK `jbr-25` (el que trae el propio Studio; no usar otro JDK 25).
- minSdk 24, targetSdk 37.
- AGP 9.5.3.

## Conectar con la API

Por defecto todas las variantes usan la API del servidor:
`https://magnusacademy.laperlatech.com/api/v1/`.

Para apuntar a una API local, use una de estas opciones:

- Agregar `api.url=http://127.0.0.1:8000/api/v1/` en `local.properties`.
- Compilar con `-PapiUrl=http://127.0.0.1:8000/api/v1/`.

El HTTP local solo funciona en debug. En debug, `ApiConfig` cambia `127.0.0.1` según el equipo:

- En emulador usa `10.0.2.2`.
- En un teléfono por USB conserva `127.0.0.1`, así que hay que ejecutar
  `adb reverse tcp:8000 tcp:8000`. Se pierde al desconectar el cable.

La API local tiene que estar corriendo (`composer run dev` en `Tutorias_MB`).

## Notificaciones push

Firebase solo se activa si existe `app/google-services.json` (ver
`app/build.gradle.kts`). Sin ese archivo la app compila igual, pero sin push.
El archivo se baja de la consola de Firebase del proyecto, con el paquete
`com.example.tutoriamovil2`. El backend necesita el endpoint
`POST /api/v1/dispositivos`.

## Compilar

Abra la carpeta en Android Studio, sincronice Gradle y ejecute Run.

## APK del servidor

```bash
./gradlew assembleServidor
```

El APK queda en `app/build/outputs/apk/servidor/app-servidor.apk`.
Ya no necesita `-PservidorUrl`: usa la URL oficial, o la de `-PapiUrl` o `api.url`.
La variante `servidor` tiene el sufijo `.servidor` y usa la firma debug.
Se puede instalar junto a debug. La URL también se usa para resolver las fotos.
La versión es `1.0.0`.

La variante `release` no tiene firma configurada. Para publicarla se necesita un keystore.

Para verificar debug:

```bash
./gradlew assembleDebug testDebugUnitTest
```

Las notificaciones push solo se registran para estudiantes y tutores.
Para activar Firebase en `servidor`, agregue al archivo de Firebase un cliente
con el paquete `com.example.tutoriamovil2.servidor`.

## Ramas

`integracion` junta los aportes. Cada quien trabaja en su `rama-<nombre>`.

## Estructura

Todo está en `app/src/main/java/com/example/tutoriamovil2/`:

- `Administrador/`: pantallas del administrador (inicio, aprobaciones, postulaciones).
- `Estudiante/`: pantallas del estudiante (explorar, reservar, mis tutorías, perfil, avisos).
- `Tutor/`: agenda, horarios, perfil y selección de materias del tutor.
- `Validador/`: actividad con Cuentas, Fotos y Perfil.
  Comparte las pantallas de revisión con `Administrador/`.
- `Login/`: inicio de sesión y registro.
- `red/`: Retrofit, interceptores, sesión y DTOs.
- `data/`: repositorios que llaman a la API.
- `push/`: servicio y registro de notificaciones push.
- `base/`: clases base y animaciones compartidas.
