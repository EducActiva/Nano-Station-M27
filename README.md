# Nano-Station CFW (SJGAM M27)
Frontend ultraligero (~31 KB) y sistema personalizado para SJGAM M27 (Android 4.4.2 / RK3188).
## Caracteristicas Principales
- Compatible directamente con tarjetas SD y estructuras de ROMs de **ES-DE, ArkOS, ROCKNIX y AmberELEC / EmuELEC** (incluyendo gamelist.xml y caratulas).
- Autodeteccion de tarjeta SD (/mnt/external_sd/roms o raiz) y orden alfabetico A-Z.
- Salto alfabetico rapido con Izquierda / Derecha o gatillos L2 / R2.
- Favoritos persistentes con [R1] (hasta 15 juegos).
- **Fondos personalizados por sistema:** Si colocas una imagen llamada **fondo.png** o **fondo.jpg** dentro de la carpeta de imagenes de cualquier consola (o en favoritos/), se mostrara automaticamente como fondo de pantalla en el menu principal.
- Buscador rapido con teclado virtual navegable mediante [L1].
- Control hardware en AJUSTES M27: 5 niveles de brillo, Suspension Rapida, Modo Noche, LEDs de joysticks por GPIO y USB Host OTG.
- Cambio de idioma instantaneo Espanol / Ingles pulsando [START] en la pantalla de sistemas.

## Emuladores Incluidos en la Imagen CFW
- **RetroArch:** Preconfigurado con cores en SD. Menu interno: **SELECT + START**.
- **PPSSPP (PSP):** Version optimizada para RK3188. Menu interno: **R2** (al ser version beta, configurar controles previamente desde el menu ANDROID / APPS).
- **DraStic (Nintendo DS):** Configurado y listo para jugar. Menu interno: **Volumen +**.

## Instalacion del CFW Completo (.img) y Paquete SD
1. Descarga **Backup_eMMC_M27.zip** y el paquete de RetroArch SD desde la seccion **Releases**.
2. Descomprime **Backup_eMMC_M27.zip** en tu PC y copia las carpetas de RetroArch a la raiz de tu microSD.
3. Descarga **tools/NanoStation_Manager.exe** y **tools/NanoStation_Manager.ps1** en C:\adb\.
4. Con la consola apagada, conectala al PC en **Modo Recovery** (manteniendo **Vol- + Power** al enchufar el cable USB-C).
5. Abre **NanoStation_Manager.exe**, pulsa **1. Comprobar Conexion M27** y luego **3. Restaurar Backup desde PC** eligiendo la carpeta descomprimida.
6. Al finalizar, desconecta el USB, manten **Power** 10 segundos para apagar y enciende la consola.

## Creditos
- **Idea original, diseno, ingenieria inversa de hardware y pruebas:** Fran Reyes Aguilera (@EducActiva)
- **Arquitectura de software, desarrollo de codigo y asistencia tecnica:** Gemini (IA de Google)
