<div align="center">

# mono.

**Reproductor de música local superminimalista, monocromático y cinemático para Android.**  
*100 % gratuito · sin anuncios · sin telemetría · sin mezclar audios de WhatsApp.*

![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-000000?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-161616?style=flat-square&logo=kotlin&logoColor=white)
![Media3](https://img.shields.io/badge/Audio-Media3%20ExoPlayer-161616?style=flat-square)
![License](https://img.shields.io/badge/Precio-Gratis-FFFFFF?style=flat-square&labelColor=161616)

</div>

---

## Capturas de pantalla

<div align="center">
  <table>
    <tr>
      <td align="center"><b>Reproductor + Cassette Retro Pixel-Art</b></td>
      <td align="center"><b>Descargas (Pistas y Playlists)</b></td>
    </tr>
    <tr>
      <td><img src="docs/screenshots/01-player-cassette.png" width="270" alt="Mono Reproductor Cassette Retro"/></td>
      <td><img src="docs/screenshots/02-download-playlists.png" width="270" alt="Mono Descarga de Pistas y Playlists"/></td>
    </tr>
  </table>
</div>

---

## ¿Por qué existe `mono.`?

La mayoría de los reproductores de música llenan la pantalla de menús, anuncios y mezclan tu biblioteca con notas de voz de WhatsApp o grabaciones del teléfono. **`mono.`** hace exactamente lo opuesto: entrás, buscás tu canción y escuchás.

### Qué incluye

- **Estética monocromática AMOLED (`#000000`):** negro puro con elevación por tonos, cero bordes ruidosos y controles mínimos.
- **Cassette Retro Pixel-Art animado a 60 fps:** inspirado en los cassettes clásicos de los 80 (carcasa con tornillos, trapecio inferior, carretes dentados que giran solo al reproducir y avance real de la cinta) con acento de color retro (**rojo, amarillo, verde y azul**) exclusivamente en el cassette; todo el resto de la app permanece 100 % monocromático.
- **Solo tu carpeta de música (SAF):** elegís con el selector nativo de Android exactamente qué carpeta(s) cargar. Nunca toca audios de WhatsApp ni archivos sueltos del sistema.
- **Descarga integrada por enlace (`yt-dlp`):** desde el botón superior de reproductor podés pegar un enlace de **canción individual o playlist completa**, elegir **Audio** o **Video MP4**, y guardar directo en tu carpeta de música (con actualización del motor en un toque).
- **Compatibilidad universal (AndroidX Media3 / ExoPlayer):** reproduce **MP3, MP4 (pista de audio), M4A, AAC, FLAC, OGG, OPUS, WAV, WEBM, MKV, 3GP, AMR, WMA, AIFF y MIDI**.
- **Segundo plano real:** controles en pantalla de bloqueo y notificación, pausa automática al desconectar auriculares y reproducción continua con pantalla apagada.

---

## Descarga e instalación (Gratis)

1. Entrá a la sección **[Releases](../../releases)** y descargá el archivo **`.apk`** más reciente.
2. Instalalo en tu teléfono Android (`Android 8.0` o superior).
3. Tocá **«Elegir carpeta de música»**, seleccioná tu carpeta y empezá a escuchar.

---

## Compilar desde código fuente

```bash
./gradlew testDebugUnitTest assembleRelease
```

Requiere **JDK 17** y **Android SDK 34**.
