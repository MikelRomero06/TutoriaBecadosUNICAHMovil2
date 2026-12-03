# Magnus Academy (app Android)

App Android de tutorías de becados UNICAH. Consume la API de Laravel del proyecto
`Tutorias_MB2`. Los perfiles son estudiante, tutor aprobado, validador y administrador.

## Requisitos

- Android Studio con su JDK `jbr-25` (el que trae el propio Studio; no usar otro JDK 25).
- minSdk 24, targetSdk 37.
- AGP 9.5.3.

## Conectar con la API

`ApiConfig` usa `BuildConfig.API_BASE_URL`. En debug la app elige el host:

- En emulador usa `http://10.0.2.2:8000/api/v1/`.
- En un teléfono por USB usa `127.0.0.1`, así que hay que correr
  `adb reverse tcp:8000 tcp:8000`. Se pierde al desconectar el cable.

La web tiene que estar corriendo (`composer run dev` en `Tutorias_MB`).

## Notificaciones push

Firebase solo se activa si existe `app/google-services.json` (ver
`app/build.gradle.kts`). Sin ese archivo la app compila igual, pero sin push.
El archivo se baja de la consola de Firebase del proyecto, con el paquete
`com.example.tutoriamovil2`. El backend necesita el endpoint
`POST /api/v1/dispositivos`.

## Compilar

Abrir la carpeta en Android Studio, sincronizar Gradle y darle a Run.

## APK para el servidor de la universidad

Compilá con la IP del servidor Laravel y la ruta `/api/v1/`:

```bash
./gradlew assembleServidor -PservidorUrl=http://IP/api/v1/
```

El APK queda en `app/build/outputs/apk/servidor/app-servidor.apk`.
Si omitís `servidorUrl`, usa `http://192.168.1.100/api/v1/`.
La variante `servidor` tiene el sufijo `.servidor` y usa la firma debug.
Se puede instalar junto a debug. Permite HTTP para la red local.
La URL también se usa para resolver las fotos.
La versión es `1.0.0-rc1`.

Para verificar debug:

```bash
./gradlew assembleDebug testDebugUnitTest
```

Las notificaciones push solo se registran para estudiantes y tutores.
Para activar Firebase en `servidor`, agregá al archivo de Firebase un cliente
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
