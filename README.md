# Nano-Station CFW (SJGAM M27). Versión beta, ¡usar bajo tu responsabilidad!
Modificación Android Kit Kat y Frontend ultraligero (~31 KB), sistema personalizado para SJGAM M27 (Android 4.4.2 / RK3188).
## Caracteristicas Principales del FrontEnd Nano-Station.
- Compatible directamente con tarjetas SD y estructuras de ROMs de **ES-DE, ArkOS, ROCKNIX y AmberELEC / EmuELEC** (incluyendo gamelist.xml y caratulas).
- Autodeteccion de tarjeta SD (/mnt/external_sd/roms o raiz) y orden alfabetico A-Z.
- Salto alfabetico rapido con Izquierda / Derecha o gatillos L2 / R2.
- Favoritos persistentes con [R1] (hasta 15 juegos).
- **Fondos personalizados por sistema:** Si colocas una imagen llamada **fondo.png** o **fondo.jpg** dentro de la carpeta de imagenes de cualquier consola (o en favoritos/), se mostrara automaticamente como fondo de pantalla en el menu principal.
- Buscador rapido con teclado virtual navegable mediante [L1].
- Control hardware en AJUSTES M27: 5 niveles de brillo, Suspension Rapida, Modo Noche, LEDs de joysticks por GPIO y USB Host OTG.
- Cambio de idioma instantaneo Espanol / Ingles pulsando [START] en la pantalla de sistemas.

## Emuladores Incluidos en la Imagen CFW
- **Muphen:** Preconfigurado y optimizado.
- **RetroArch:** Preconfigurado con cores en SD. Menu interno: **SELECT + START**.
- **PPSSPP (PSP):** Version optimizada para RK3188. Menu interno: **R2** (al ser version beta, configurar controles previamente desde el menu ANDROID / APPS).
- **DraStic (Nintendo DS):** Configurado y listo para jugar. Menu interno: **Volumen +**.

## Instalacion del CFW Completo (.img) y Paquete SD

> **¡MUY IMPORTANTE!, ESTA IMAGEN SUSTITUYE AL SISTEMA DEL CHIP. ¡HAZ COPIA DE SEGURIDAD ANTES! USALO BAJO TU PROPIA RESPONSABILIDAD Y SÓLO SI SABES QUÉ ESTÁS HACIENDO**

### Metodo 1: Instalacion con NanoStation Manager
1. Descarga **Backup_eMMC_M27.zip** y el paquete de **RetroArch SD** desde la seccion **Releases**.
2. Descomprime **Backup_eMMC_M27.zip** en una carpeta de tu PC (y opcionalmente en la raiz de tu microSD) y descomprime el contenido de **RetroArch_SD_Pack.zip** a la raiz de la microSD.
3. Descarga **tools/NanoStation_Manager.exe** y **tools/NanoStation_Manager.ps1** en `C:\adb\`.
4. Con la consola apagada, conectala al PC en **Modo Recovery** (manteniendo **Vol- + Power** al enchufar el cable USB-C).
5. Abre **NanoStation_Manager.exe**, pulsa **1. Comprobar Conexion M27** y luego **2. Hacer Backup Completo al PC** para guardar tu sistema original.
6. Pulsa **3. Restaurar Backup desde PC** eligiendo la carpeta descomprimida de Nano-Station.
7. Al finalizar, desconecta el USB, manten **Power** 10 segundos para apagar y enciende la consola.

---

### Metodo 2: Backup e Instalacion Manual mediante ADB (Modo Recovery)
1. Descomprime **Backup_eMMC_M27.zip** dentro de tu microSD de modo que quede la carpeta `/Backup_eMMC_M27/` con `userdata.img` y `system.img` dentro, y copia los archivos de **RetroArch_SD_Pack.zip** a la raiz de la tarjeta.
2. Apaga la consola y conectala al PC en **Modo Recovery** (**Vol- + Power** + cable USB-C).
3. Abre una ventana de comandos (`CMD`) en tu carpeta `C:\adb\` y haz primero una copia de seguridad de tu sistema original en la microSD:
   ```cmd
   adb shell busybox mkdir -p /mnt/external_sd/Backup_Original_M27
   adb shell busybox dd if=/dev/block/platform/emmc/by-name/userdata of=/mnt/external_sd/Backup_Original_M27/userdata.img
   adb shell busybox dd if=/dev/block/platform/emmc/by-name/system of=/mnt/external_sd/Backup_Original_M27/system.img
   ```
4. Una vez terminado el backup, flashea las imagenes del CFW desde la microSD a la memoria interna (eMMC):
   ```cmd
   adb shell busybox dd if=/mnt/external_sd/Backup_eMMC_M27/userdata.img of=/dev/block/platform/emmc/by-name/userdata
   adb shell busybox dd if=/mnt/external_sd/Backup_eMMC_M27/system.img of=/dev/block/platform/emmc/by-name/system
   ```
5. Desconecta el cable USB-C, manten pulsado **Power** durante 10 segundos para apagar por completo y enciende la consola.

---

### Metodo 3: Backup e Instalacion con Rockchip AndroidTool v2.84 (Modo Loader)
1. Instala los drivers ejecutando **Rockchip_DriverAssistant_v5.12** (`DriverInstall.exe` -> *Install Driver*) y reinicia el PC si te lo pide.
2. Con la consola apagada, conectala al PC manteniendo **Vol+** (o **Vol-** segun revision de placa) al enchufar el USB-C hasta que **AndroidTool v2.84** muestre abajo **"Found One LOADER Device"**.
3. **Para hacer Backup previo:** Ve a la pestana **Advanced Function**, selecciona **ExportImage**, indica el sector de inicio (*Start*) y tamano (*Count*) de las particiones `system` y `userdata` segun la tabla de particiones de tu placa y pulsa **ExportImage**.
4. **Para flashear el CFW:** En la pestana **Download Image**, carga el archivo `parameter` de la M27, marca unicamente las casillas **system** y **userdata** apuntando a los archivos `system.img` y `userdata.img` descomprimidos (asegurate de **NO** marcar `loader` ni `boot` si no los vas a sustituir) y pulsa **Run**.
5. Cuando el registro indique **Download Image OK**, desconecta el USB y enciende la consola.
6. Descomprime **RetroArch_SD_Pack.zip** en la raíz de tu SD.


## Creditos
- **Idea original, diseno, ingenieria inversa de hardware y pruebas:** Fran Reyes Aguilera (@EducActiva)
- **NesterGPd, más de 20 años programando desde NESTERGPd32 para la GP32**
- **Asistente de arquitectura de software y asistencia técnica:** Gemini (IA de Google)

<img width="1600" height="720" alt="WhatsApp Image 2026-12-22 at 14 39 19" src="https://github.com/user-attachments/assets/50732d8d-fdfb-464c-9c45-08f0dd0e741d" />
<img width="1600" height="720" alt="WhatsApp Image 2026-12-22 at 14 39 18" src="https://github.com/user-attachments/assets/f8653b8e-e1c8-49e8-b2a1-4a93df856514" />
<img width="1600" height="720" alt="WhatsApp Image 2026-12-22 at 14 39 18 (4)" src="https://github.com/user-attachments/assets/f619a147-4e04-4fbc-b425-0297d0290870" />
<img width="1600" height="720" alt="WhatsApp Image 2026-12-22 at 14 39 18 (3)" src="https://github.com/user-attachments/assets/b4d24095-6769-463c-98d9-036794fec925" />
<img width="1600" height="720" alt="WhatsApp Image 2026-12-22 at 14 39 18 (2)" src="https://github.com/user-attachments/assets/c261e303-aa40-41e2-8494-895865b3f99f" />
<img width="1600" height="720" alt="WhatsApp Image 2026-12-22 at 14 39 18 (1)" src="https://github.com/user-attachments/assets/7be6813b-4408-4523-9469-f3c4457e306f" />
