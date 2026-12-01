# Magnus Academy (app Android)

App Android de tutorías de becados UNICAH. Consume la API de Laravel del proyecto
`Tutorias_MB2`. Hay tres perfiles: estudiante, tutor y administrador.

## Requisitos

- Android Studio con su JDK `jbr-25` (el que trae el propio Studio; no usar otro JDK 25).
- minSdk 24, targetSdk 37.
- AGP 9.5.3.

## Conectar con la API

La dirección está en `red/ApiConfig.kt` (`BASE_URL`). La app elige el host sola:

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

## Ramas

`integracion` junta los aportes. Cada quien trabaja en su `rama-<nombre>`.

## Estructura

Todo está en `app/src/main/java/com/example/tutoriamovil2/`:

- `Administrador/`: pantallas del administrador (inicio, aprobaciones, postulaciones).
- `Estudiante/`: pantallas del estudiante (explorar, reservar, mis tutorías, perfil, avisos).
- `Tutor/`: agenda, horarios y perfil del tutor.
- `Login/`: inicio de sesión y registro.
- `red/`: Retrofit, interceptores, sesión y DTOs.
- `data/`: repositorios que llaman a la API.
- `push/`: servicio y registro de notificaciones push.
- `base/`: clases base y animaciones compartidas.
