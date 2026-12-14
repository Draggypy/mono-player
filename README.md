# mono.

Reproductor de música local **superminimalista, monocromático y cinemático** para Android.

Sin pestañas innecesarias, sin anuncios, sin telemetría y sin mezclar notas de voz de WhatsApp ni audios del sistema: elegís únicamente la carpeta donde guardás tu música y reproducís al instante.

## Características

- **Estética monocromática AMOLED (`#000000`)** sin bordes ruidosos, con jerarquía por tono y tipografía limpia.
- **Animación retro funcional (60 fps):** deck de carretes magnéticos (reel-to-reel) + barras dot-matrix que giran mientras reproducís, muestran el avance real de la cinta y frenan suavemente al pausar.
- **Solo tu carpeta de música (SAF):** usa el selector nativo de carpetas de Android (`OpenDocumentTree`). Nunca escanea WhatsApp ni grabaciones sueltas del teléfono.
- **Compatibilidad universal (AndroidX Media3 / ExoPlayer):** reproduce **MP3, MP4 (audio de video), M4A, AAC, FLAC, OGG, OPUS, WAV, WEBM, MKV, 3GP, AMR, WMA, AIFF y MIDI**.
- **Reproducción en segundo plano:** controles en pantalla de bloqueo y notificación, pausa automática al desconectar auriculares y soporte continuo con pantalla apagada.
- **Búsqueda instantánea** insensible a acentos y mayúsculas.

## Instalación

1. Descargá el APK firmado desde la sección **[Releases](../../releases/latest)**.
2. Instalalo en tu teléfono Android (Android 8.0+).
3. Tocá **«Elegir carpeta de música»**, seleccioná tu carpeta y listo.

## Compilar desde código fuente

```bash
./gradlew testDebugUnitTest assembleRelease
```

Requiere JDK 17 y Android SDK 34.
