# Nano-Station (SJGAM M27 Custom Frontend)

Frontend ultraligero (~31 KB) disenado a medida para la consola portatil **SJGAM M27** (Android 4.4.2 / Rockchip RK3188), pensado para controlarse al 100% con los botones fisicos, consumir minima memoria RAM (~12-15 MB) y controlar el hardware nativo de la placa.

## Caracteristicas Principales
- **Arranque instantaneo y autodeteccion de microSD:** Detecta automaticamente /mnt/external_sd/roms o la raiz de la tarjeta.
- **Orden alfabetico (A-Z) y salto rapido:** Navegacion fluida con salto alfabetico mediante Izquierda / Derecha o gatillos L2 / R2.
- **Favoritos persistentes ([R1]):** Guarda hasta 15 juegos favoritos en m27_config.properties con su caratula y consola original, ademas de soporte para fondo propio (avoritos/fondo.png).
- **Buscador rapido con teclado en pantalla ([L1]):** Teclado virtual navegable con cruceta y [A] para filtrar en el sistema actual o en toda la coleccion.
- **Control Hardware M27 (AJUSTES M27):**
  - Brillo de pantalla en 5 niveles reales (20% a 100%).
  - **Suspension Rapida:** Apagado total de retroiluminacion y LEDs hasta pulsar cualquier boton.
  - **Modo Noche:** Brillo minimo tenue y LEDs apagados para jugar a oscuras.
  - Control de **LEDs de Joysticks** por GPIO (gpio169 / gpio264).
  - **USB Host OTG** con montaje automatico de pendrives en /mnt/usb_storage.
- **Bilingue ([START] en pantalla de sistemas):** Alterna al instante entre Espanol e Ingles.
- **Gestor de Backup y Restauracion (	ools/NanoStation_Manager.exe):** Herramienta visual para Windows para volcar y restaurar userdata.img, system.img y el APK via ADB Recovery.

## Controles Rapidos

| Boton | Pantalla de Sistemas | Lista de Juegos |
| :--- | :--- | :--- |
| **Cruceta Arriba / Abajo** | Navegar consolas | Navegar juegos |
| **Cruceta Izq / Der o L2 / R2** | - | Salto alfabetico (A -> B -> C...) |
| **Boton A / Start** | Entrar (Start cambia idioma en sistemas) | Iniciar juego |
| **Boton B** | - | Volver a sistemas |
| **Boton L1** | Buscador global | Buscador en sistema actual |
| **Boton R1** | - | Anadir / Quitar de Favoritos |
| **Boton Y / X** | Elegir Core de RetroArch por sistema | Elegir Core de RetroArch |
| **Boton Select** | Cambiar ruta de ROMs (/roms o raiz) | Cambiar ruta de ROMs |

## Creditos
- **Idea original, diseno, ingenieria inversa de hardware y pruebas:** Fran Reyes Aguilera (@eductactiva)
- **Arquitectura de software, desarrollo de codigo y asistencia tecnica:** Gemini (IA de Google)