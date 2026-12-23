# Tsuki

Tsuki es un fork **no oficial** de [Moonlight para Android](https://github.com/moonlight-stream/moonlight-android),
orientado a jugar en Steam Big Picture desde un PC con Linux y [Sunshine](https://github.com/LizardByte/Sunshine).
No está afiliado a Moonlight, a Valve ni a Steam.

## Diferencias con Moonlight

* Inicio centrado en un PC, con acceso directo a Steam Big Picture.
* Menú durante el stream: mantén pulsado Select/Back en el mando (el tiempo se ajusta en Ajustes), o usa «atrás» en Android.
  Permite ver estadísticas, activar el modo ratón, ajustar el bitrate, pausar y detener.
* Avisos de conexión específicos: pérdida de paquetes, latencia alta, conexión inestable o sin vídeo.
* Bitrate automático opcional.
* Orientación del stream configurable.

El bitrate se fija al conectar, así que cambiarlo reconecta el stream. El juego sigue abierto en el PC.

## Compilar

1. Instala el SDK de Android (platform 37), el NDK indicado en `app/build.gradle` y JDK 17 o posterior.
2. `git submodule update --init --recursive`
3. Crea `local.properties` con `sdk.dir=/ruta/al/Android/Sdk`.
4. `./gradlew assembleNonRootDebug`

## Créditos y licencia

Moonlight es obra de [Cameron Gutman](https://github.com/cgutman), [Diego Waxemberg](https://github.com/dwaxemberg),
[Aaron Neyer](https://github.com/Aaronneyer), [Andrew Hennessy](https://github.com/yetanothername) y sus colaboradores.
Tsuki se distribuye con la misma licencia, GPL-3.0. Consulta [LICENSE.txt](LICENSE.txt).
