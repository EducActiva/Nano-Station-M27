package com.m27.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.media.AudioManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.StatFs;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

public class MainActivity extends Activity {

    private static class SystemSpec {
        String title, type;
        String[] cores;
        SystemSpec(String title, String type, String... cores) {
            this.title = title; this.type = type; this.cores = cores;
        }
    }

    private static class ActiveSystem {
        String title, type;
        String[] cores;
        File dir;
        int cachedCount = -1;
        ActiveSystem(String title, File dir, String type, String[] cores) {
            this.title = title; this.dir = dir; this.type = type; this.cores = cores;
        }
    }

    private static class GameEntry {
        String displayName, xmlImagePath;
        File romFile;
        ActiveSystem originSys;
        GameEntry(String displayName, File romFile, String xmlImagePath, ActiveSystem originSys) {
            this.displayName = displayName; this.romFile = romFile; this.xmlImagePath = xmlImagePath; this.originSys = originSys;
        }
    }

    private final Map<String, SystemSpec> esdeMap = new HashMap<String, SystemSpec>();
    private final Set<String> ignoredFolders = new HashSet<String>(Arrays.asList(
        "bios", "themes", "es-de", "retroarch", "savestates", "saves", "screenshots",
        "videos", "downloaded_images", "backup_emmc_m27", "system volume information",
        "lost.dir", "android", "bezels", "downloads", "mplayer", "music", "moonlight", "windows", "ios", "favoritos"
    ));
    private final Set<String> genericRomExts = new HashSet<String>(Arrays.asList(
        "zip", "7z", "bin", "rom", "iso", "cue", "chd", "pbp", "gdi", "cdi", "cso",
        "md", "gen", "smd", "sms", "gg", "32x", "smc", "sfc", "nes", "fds", "gb", "gbc", "gba",
        "nds", "n64", "z64", "v64", "pce", "a26", "a52", "a78", "lnx", "j64", "col", "int", "vec",
        "ngp", "ngc", "ws", "wsc", "vb", "d64", "t64", "prg", "crt", "adf", "ipf", "mx1", "mx2", "dsk",
        "tap", "tzx", "z80", "sna", "trd", "scl", "exe", "com", "bat", "dosz", "conf", "scummvm",
        "mgw", "min", "p8", "png", "tic", "st", "stx", "msa", "dim", "hdf", "hdm", "fdi", "d88", "t88", "x1", "p"
    ));

    private List<ActiveSystem> activeSystems = new ArrayList<ActiveSystem>();
    private int currentSystemIndex = 0;
    private boolean inSystemView = true;
    private List<GameEntry> currentGames = new ArrayList<GameEntry>();
    private List<String> favoritePaths = new ArrayList<String>();
    private List<ResolveInfo> installedApps = new ArrayList<ResolveInfo>();
    private TextView txtSystemTitle, txtHelp, txtGameCount, txtBattery;
    private ListView listSystems, listGames;
    private LinearLayout gamesContainer, splashLayout;
    private ImageView imgSystemBg, imgPreview;
    private SharedPreferences prefs;
    private Properties configProps = new Properties();
    private final File sdConfigFile = new File("/mnt/external_sd/m27_config.properties");
    private final File intConfigFile = new File("/mnt/sdcard/m27_config.properties");
    private String basePath;
    private boolean ledsOn = true;
    private boolean langEs = true;
    private boolean usbHostMode = false;
    private int brightnessLevel = 3;
    private boolean screenOffMode = false;
    private boolean nightMode = false;
    private int sdWaitRetries = 0;

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            if (level >= 0 && scale > 0) {
                int pct = (level * 100) / scale;
                txtBattery.setText("BAT " + pct + "%");
                if (pct <= 20) txtBattery.setTextColor(Color.parseColor("#FF5252"));
                else if (pct <= 50) txtBattery.setTextColor(Color.parseColor("#FFD740"));
                else txtBattery.setTextColor(Color.parseColor("#00E676"));
            }
        }
    };
    private String tr(String es, String en) {
        return langEs ? es : en;
    }

    private void loadConfig() {
        File target = sdConfigFile.exists() ? sdConfigFile : (intConfigFile.exists() ? intConfigFile : null);
        if (target != null) {
            try { FileInputStream fis = new FileInputStream(target); configProps.load(fis); fis.close(); } catch (Exception ignored) {}
        }
        basePath = configProps.getProperty("base_path", prefs.getString("base_path", null));
        ledsOn = "1".equals(configProps.getProperty("leds_on", prefs.getString("leds_on", "1")));
        langEs = "1".equals(configProps.getProperty("lang_es", prefs.getString("lang_es", "1")));
        try { brightnessLevel = Integer.parseInt(configProps.getProperty("brightness", prefs.getString("brightness", "3"))); } catch (Exception e) { brightnessLevel = 3; }
        favoritePaths.clear();
        String favRaw = configProps.getProperty("favorites", prefs.getString("favorites", ""));
        if (favRaw != null && favRaw.length() > 0) {
            for (String s : favRaw.split("\\|")) if (s.trim().length() > 0) favoritePaths.add(s.trim());
        }
    }

    private void saveConfig() {
        if (basePath != null) { configProps.setProperty("base_path", basePath); prefs.edit().putString("base_path", basePath).apply(); }
        configProps.setProperty("leds_on", ledsOn ? "1" : "0");
        configProps.setProperty("lang_es", langEs ? "1" : "0");
        configProps.setProperty("brightness", String.valueOf(brightnessLevel));
        prefs.edit().putString("leds_on", ledsOn ? "1" : "0").putString("lang_es", langEs ? "1" : "0").putString("brightness", String.valueOf(brightnessLevel)).apply();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < favoritePaths.size(); i++) {
            if (i > 0) sb.append("|");
            sb.append(favoritePaths.get(i));
        }
        configProps.setProperty("favorites", sb.toString());
        prefs.edit().putString("favorites", sb.toString()).apply();
        try { FileOutputStream fos = new FileOutputStream(sdConfigFile); configProps.store(fos, "Nano-Station"); fos.close(); } catch (Exception ignored) {}
        try { FileOutputStream fos2 = new FileOutputStream(intConfigFile); configProps.store(fos2, "Nano-Station"); fos2.close(); } catch (Exception ignored) {}
    }
    private void initEsdeDictionary() {
        register(new SystemSpec("ARCADE / MAME", "retroarch", "mame2003_plus_libretro_android.so", "fbalpha_libretro_android.so", "mame2000_libretro_android.so"), "arcade", "mame", "mame-libretro", "mame2003", "mame2003plus", "daphne");
        register(new SystemSpec("ARCADE (FBALPHA)", "retroarch", "fbalpha_libretro_android.so", "fbneo_libretro_android.so"), "fba", "fbneo");
        register(new SystemSpec("CAPCOM CPS-1", "retroarch", "fbalpha2012_cps1_libretro_android.so", "fbalpha_libretro_android.so"), "cps1");
        register(new SystemSpec("CAPCOM CPS-2", "retroarch", "fbalpha2012_cps2_libretro_android.so", "fbalpha_libretro_android.so"), "cps2");
        register(new SystemSpec("CAPCOM CPS-3", "retroarch", "fbalpha2012_cps3_libretro_android.so", "fbalpha_libretro_android.so"), "cps3");
        register(new SystemSpec("NEO GEO", "retroarch", "fbalpha_libretro_android.so", "fbneo_libretro_android.so"), "neogeo");
        register(new SystemSpec("NEO GEO CD", "retroarch", "neocd_libretro_android.so", "fbalpha_libretro_android.so"), "neocd");
        register(new SystemSpec("SEGA MEGA DRIVE", "retroarch", "genesis_plus_gx_libretro_android.so", "picodrive_libretro_android.so"), "megadrive", "megadrive-japan");
        register(new SystemSpec("SEGA GENESIS", "retroarch", "genesis_plus_gx_libretro_android.so", "picodrive_libretro_android.so"), "genesis");
        register(new SystemSpec("MEGA DRIVE HACKS", "retroarch", "genesis_plus_gx_libretro_android.so", "picodrive_libretro_android.so"), "megadriveh", "genh");
        register(new SystemSpec("MASTER SYSTEM", "retroarch", "genesis_plus_gx_libretro_android.so", "picodrive_libretro_android.so"), "sms", "mastersystem", "sg-1000", "sg1000");
        register(new SystemSpec("GAME GEAR", "retroarch", "genesis_plus_gx_libretro_android.so"), "gamegear", "gg");
        register(new SystemSpec("GAME GEAR HACKS", "retroarch", "genesis_plus_gx_libretro_android.so"), "gamegearh");
        register(new SystemSpec("SEGA 32X", "retroarch", "picodrive_libretro_android.so", "genesis_plus_gx_libretro_android.so"), "sega32x");
        register(new SystemSpec("SEGA CD", "retroarch", "genesis_plus_gx_libretro_android.so", "picodrive_libretro_android.so"), "segacd");
        register(new SystemSpec("MEGA CD", "retroarch", "genesis_plus_gx_libretro_android.so", "picodrive_libretro_android.so"), "megacd", "mdcd");
        register(new SystemSpec("SUPER NINTENDO", "retroarch", "snes9x2010_libretro_android.so", "snes9x_libretro_android.so"), "snes", "satellaview", "sufami");
        register(new SystemSpec("SUPER FAMICOM", "retroarch", "snes9x2010_libretro_android.so", "snes9x_libretro_android.so"), "sfc");
        register(new SystemSpec("SNES HACKS", "retroarch", "snes9x2010_libretro_android.so", "snes9x_libretro_android.so"), "snesh", "snesmsu1");
        register(new SystemSpec("NES", "retroarch", "fceumm_libretro_android.so", "nestopia_libretro_android.so"), "nes", "famicom", "fds");
        register(new SystemSpec("NES HACKS", "retroarch", "fceumm_libretro_android.so", "nestopia_libretro_android.so"), "nesh");
        register(new SystemSpec("GAME BOY ADVANCE", "retroarch", "gpsp_libretro_android.so", "mgba_libretro_android.so"), "gba");
        register(new SystemSpec("GBA HACKS", "retroarch", "gpsp_libretro_android.so", "mgba_libretro_android.so"), "gbah");
        register(new SystemSpec("GAME BOY COLOR", "retroarch", "gambatte_libretro_android.so", "mgba_libretro_android.so"), "gbc");
        register(new SystemSpec("GBC HACKS", "retroarch", "gambatte_libretro_android.so", "mgba_libretro_android.so"), "gbch");
        register(new SystemSpec("GAME BOY", "retroarch", "gambatte_libretro_android.so", "mgba_libretro_android.so"), "gb", "sgb");
        register(new SystemSpec("GB HACKS", "retroarch", "gambatte_libretro_android.so", "mgba_libretro_android.so"), "gbh");
        register(new SystemSpec("GAME & WATCH", "retroarch", "gw_libretro_android.so"), "gameandwatch");
        register(new SystemSpec("POKEMON MINI", "retroarch", "pokemini_libretro_android.so"), "pokemini");
        register(new SystemSpec("PLAYSTATION 1", "retroarch", "pcsx_rearmed_libretro_android.so"), "psx", "ps1");
        register(new SystemSpec("PSP", "ppsspp"), "psp");
        register(new SystemSpec("PSP MINIS", "ppsspp"), "pspminis");
        register(new SystemSpec("DREAMCAST", "retroarch", "flycast_libretro_android.so"), "dreamcast");
        register(new SystemSpec("NAOMI / ATOMISWAVE", "retroarch", "flycast_libretro_android.so"), "naomi", "atomiswave");
        register(new SystemSpec("NINTENDO DS", "drastic"), "nds", "ndsiware");
        register(new SystemSpec("NINTENDO 64", "mupen"), "n64", "n64dd");
        register(new SystemSpec("PC ENGINE", "retroarch", "mednafen_pce_fast_libretro_android.so"), "pcengine", "tg16", "supergrafx", "sgfx");
        register(new SystemSpec("PC ENGINE CD", "retroarch", "mednafen_pce_fast_libretro_android.so"), "pcenginecd", "tg16cd", "pcfx");
        register(new SystemSpec("ATARI 2600", "retroarch", "stella_libretro_android.so", "stella2014_libretro_android.so"), "atari2600");
        register(new SystemSpec("ATARI 5200", "retroarch", "a5200_libretro_android.so", "atari800_libretro_android.so"), "atari5200", "atari800");
        register(new SystemSpec("ATARI 7800", "retroarch", "prosystem_libretro_android.so"), "atari7800");
        register(new SystemSpec("ATARI LYNX", "retroarch", "mednafen_lynx_libretro_android.so", "handy_libretro_android.so"), "atarilynx", "lynx");
        register(new SystemSpec("ATARI ST", "retroarch", "hatari_libretro_android.so"), "atarist");
        register(new SystemSpec("ATARI JAGUAR", "retroarch", "virtualjaguar_libretro_android.so"), "atarijaguar");
        register(new SystemSpec("COLECOVISION", "retroarch", "bluemsx_libretro_android.so", "gearcoleco_libretro_android.so"), "coleco", "colecovision");
        register(new SystemSpec("INTELLIVISION", "retroarch", "freeintv_libretro_android.so"), "intellivision");
        register(new SystemSpec("VECTREX", "retroarch", "vecx_libretro_android.so"), "vectrex");
        register(new SystemSpec("ODYSSEY 2", "retroarch", "o2em_libretro_android.so"), "odyssey", "videopac");
        register(new SystemSpec("NEO GEO POCKET", "retroarch", "mednafen_ngp_libretro_android.so"), "ngp", "ngpc");
        register(new SystemSpec("WONDERSWAN", "retroarch", "mednafen_wswan_libretro_android.so"), "wonderswan");
        register(new SystemSpec("WONDERSWAN COLOR", "retroarch", "mednafen_wswan_libretro_android.so"), "wonderswancolor");
        register(new SystemSpec("VIRTUAL BOY", "retroarch", "mednafen_vb_libretro_android.so"), "virtualboy");
        register(new SystemSpec("MS-DOS (DOSBOX)", "dosbox", "dosbox_pure_libretro_android.so", "dosbox_svn_libretro_android.so"), "dos", "pc", "dosbox");
        register(new SystemSpec("COMMODORE 64", "retroarch", "vice_x64_libretro_android.so"), "c64", "c128", "c16", "vic20", "pet");
        register(new SystemSpec("AMIGA", "retroarch", "puae_libretro_android.so", "uae4arm_libretro_android.so"), "amiga", "amigacd32");
        register(new SystemSpec("MSX", "retroarch", "fmsx_libretro_android.so", "bluemsx_libretro_android.so"), "msx", "msx1");
        register(new SystemSpec("MSX 2", "retroarch", "fmsx_libretro_android.so", "bluemsx_libretro_android.so"), "msx2");
        register(new SystemSpec("ZX SPECTRUM", "retroarch", "fuse_libretro_android.so"), "zxspectrum", "spectrum", "zx81");
        register(new SystemSpec("AMSTRAD CPC", "retroarch", "cap32_libretro_android.so"), "amstradcpc");
        register(new SystemSpec("PICO-8", "retroarch", "retro8_libretro_android.so"), "pico-8");
        register(new SystemSpec("TIC-80", "retroarch", "tic80_libretro_android.so"), "tic-80");
        register(new SystemSpec("SHARP X68000", "retroarch", "px68k_libretro_android.so"), "x68000");
        register(new SystemSpec("PC-98 / PC-88", "retroarch", "np2kai_libretro_android.so", "quasi88_libretro_android.so"), "pc98", "pc88");
        register(new SystemSpec("SCUMMVM", "retroarch", "scummvm_libretro_android.so"), "scummvm");
    }

    private void register(SystemSpec spec, String... keys) { for (String k : keys) esdeMap.put(k, spec); }
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        initEsdeDictionary();
        txtSystemTitle = (TextView) findViewById(R.id.txtSystemTitle);
        txtHelp = (TextView) findViewById(R.id.txtHelp);
        txtGameCount = (TextView) findViewById(R.id.txtGameCount);
        txtBattery = (TextView) findViewById(R.id.txtBattery);
        listSystems = (ListView) findViewById(R.id.listSystems);
        listGames = (ListView) findViewById(R.id.listGames);
        gamesContainer = (LinearLayout) findViewById(R.id.gamesContainer);
        splashLayout = (LinearLayout) findViewById(R.id.splashLayout);
        imgSystemBg = (ImageView) findViewById(R.id.imgSystemBg);
        imgPreview = (ImageView) findViewById(R.id.imgPreview);
        prefs = getSharedPreferences("M27Prefs", MODE_PRIVATE);
        loadConfig();
        applyJoystickLeds(ledsOn);
        applyCurrentBrightness();
        registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));

        listSystems.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                currentSystemIndex = pos;
                updateSystemHeaderInfo(activeSystems.get(pos));
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        listSystems.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int pos, long id) { currentSystemIndex = pos; enterSystem(activeSystems.get(pos)); }
        });
        listGames.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (isAndroidTab()) imgPreview.setImageDrawable(installedApps.get(pos).loadIcon(getPackageManager()));
                else if (isSettingsTab()) imgPreview.setImageResource(android.R.drawable.ic_menu_preferences);
                else if (pos < currentGames.size()) loadPreviewImage(currentGames.get(pos));
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        listGames.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                if (isAndroidTab()) launchApp(installedApps.get(pos));
                else if (isSettingsTab()) handleSettingsAction(pos);
                else if (pos < currentGames.size()) launchGame(currentGames.get(pos));
            }
        });
        new Handler().postDelayed(new Runnable() { @Override public void run() { hideSplashAndStart(); } }, 2000);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!screenOffMode && !nightMode) applyCurrentBrightness();
    }

    @Override
    protected void onDestroy() { super.onDestroy(); try { unregisterReceiver(batteryReceiver); } catch (Exception ignored) {} }
    private File detectMountedSdRoot() {
        String[] candidates = { "/mnt/external_sd", "/storage/external_sd", "/mnt/sdcard/external_sd" };
        for (String c : candidates) {
            File f = new File(c);
            if (f.exists() && f.isDirectory()) {
                File[] list = f.listFiles();
                if (list != null && list.length > 0) return f;
            }
        }
        return null;
    }

    private void hideSplashAndStart() {
        try {
            File sdRoot = detectMountedSdRoot();
            if (sdRoot == null && sdWaitRetries < 10) {
                sdWaitRetries++;
                new Handler().postDelayed(new Runnable() { @Override public void run() { hideSplashAndStart(); } }, 500);
                return;
            }
            if (splashLayout != null) splashLayout.setVisibility(View.GONE);
            loadConfig();
            applyCurrentBrightness();
            if (basePath != null && new File(basePath).exists() && new File(basePath).isDirectory()) {
                scanSystems();
            } else if (sdRoot != null) {
                File romsSub = new File(sdRoot, "roms");
                if (romsSub.exists() && romsSub.isDirectory()) basePath = romsSub.getAbsolutePath();
                else basePath = sdRoot.getAbsolutePath();
                saveConfig();
                scanSystems();
            } else {
                askBasePathDialog();
            }
        } catch (Exception e) {
            if (splashLayout != null) splashLayout.setVisibility(View.GONE);
            Toast.makeText(this, "Error arranque: " + e.getMessage(), Toast.LENGTH_LONG).show();
            askBasePathDialog();
        }
    }

    private void updateSystemHeaderInfo(ActiveSystem s) {
        updateSystemBackground(s);
        if (s.type.equals("favorites")) txtGameCount.setText(favoritePaths.size() + " FAVS");
        else if (s.dir == null) txtGameCount.setText("");
        else {
            if (s.cachedCount < 0) s.cachedCount = countValidRoms(s.dir, s.type.equals("dosbox"));
            txtGameCount.setText(s.cachedCount + (langEs ? " JUEGOS" : " GAMES"));
        }
    }

    private boolean isAndroidTab() { return !activeSystems.isEmpty() && activeSystems.get(currentSystemIndex).type.equals("android"); }
    private boolean isSettingsTab() { return !activeSystems.isEmpty() && activeSystems.get(currentSystemIndex).type.equals("settings"); }
    private boolean isFavoritesTab() { return !activeSystems.isEmpty() && activeSystems.get(currentSystemIndex).type.equals("favorites"); }

    private void loadM27Settings() {
        List<String> items = Arrays.asList(
            tr("1. Brillo Pantalla (5 Niveles: 20% a 100%)", "1. Screen Brightness (5 Levels: 20% to 100%)"),
            tr("2. Suspension Rapida (Apagar Pantalla + LEDs)", "2. Quick Suspend (Screen + LEDs Off)"),
            tr("3. Modo Noche (Brillo Suave + LEDs Off)", "3. Night Mode (Soft Brightness + LEDs Off)"),
            tr("4. LEDs de Joysticks (Encender / Apagar)", "4. Joystick LEDs (On / Off)"),
            tr("5. Volumen Multimedia (Subir +)", "5. Media Volume (Up +)"),
            tr("6. Volumen Multimedia (Bajar -)", "6. Media Volume (Down -)"),
            tr("7. Ver Espacio Libre (eMMC Interna y SD)", "7. Storage Space (Internal eMMC & SD)"),
            tr("8. USB Host OTG + Montar Pendrive", "8. USB Host OTG + Mount Drive"),
            tr("9. Cambiar Ruta de ROMs (/roms o Raiz)", "9. Change ROMs Path (/roms or Root)")
        );
        setListAdapter(listGames, items, 17);
        txtGameCount.setText("NANO-STATION");
        imgPreview.setImageResource(android.R.drawable.ic_menu_preferences);
    }

    private void handleSettingsAction(int pos) {
        if (pos == 0) cycleGlobalBrightness();
        else if (pos == 1) toggleScreenOff();
        else if (pos == 2) toggleNightMode();
        else if (pos == 3) { ledsOn = !ledsOn; applyJoystickLeds(ledsOn); saveConfig(); Toast.makeText(this, tr("LEDs Joysticks: ", "Joystick LEDs: ") + (ledsOn ? "ON" : "OFF"), Toast.LENGTH_SHORT).show(); }
        else if (pos == 4) adjustVolume(1);
        else if (pos == 5) adjustVolume(-1);
        else if (pos == 6) showStorageInfo();
        else if (pos == 7) toggleUsbAndMount();
        else if (pos == 8) askBasePathDialog();
    }
    private void applyJoystickLeds(boolean turnOn) {
        String val = turnOn ? "1" : "0";
        writeSysFile("/sys/class/gpio/gpio169/value", val);
        writeSysFile("/sys/class/gpio/gpio264/value", val);
    }

    private void writeSysFile(String path, String val) {
        try { FileOutputStream fos = new FileOutputStream(new File(path)); fos.write(val.getBytes()); fos.flush(); fos.close(); }
        catch (Exception e) { runRootOrShell("chmod 666 " + path + " && echo " + val + " > " + path); }
    }

    private void setHardwareBacklight(int hwVal) {
        File blDir = new File("/sys/class/backlight");
        if (blDir.exists() && blDir.isDirectory()) {
            File[] nodes = blDir.listFiles();
            if (nodes != null) for (File n : nodes) { File bFile = new File(n, "brightness"); if (bFile.exists()) writeSysFile(bFile.getAbsolutePath(), String.valueOf(hwVal)); }
        }
    }

    private void applyCurrentBrightness() {
        int[] hwVals = { 215, 170, 120, 70, 25 };
        float[] winVals = { 0.15f, 0.35f, 0.55f, 0.80f, 1.0f };
        if (brightnessLevel < 0 || brightnessLevel > 4) brightnessLevel = 3;
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = winVals[brightnessLevel]; getWindow().setAttributes(lp);
        setHardwareBacklight(hwVals[brightnessLevel]);
        try { Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, 0); Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, hwVals[brightnessLevel]); } catch (Exception ignored) {}
    }

    private void cycleGlobalBrightness() {
        screenOffMode = false; nightMode = false;
        brightnessLevel = (brightnessLevel + 1) % 5;
        String[] labels = { tr("20% (Minimo)", "20% (Min)"), tr("40% (Medio-Bajo)", "40% (Med-Low)"), tr("60% (Medio)", "60% (Medium)"), tr("80% (Medio-Alto)", "80% (Med-High)"), tr("100% (Maximo)", "100% (Max)") };
        applyCurrentBrightness();
        saveConfig();
        Toast.makeText(this, tr("Brillo: ", "Brightness: ") + labels[brightnessLevel], Toast.LENGTH_SHORT).show();
    }

    private void toggleScreenOff() {
        screenOffMode = !screenOffMode; nightMode = false;
        if (screenOffMode) {
            applyJoystickLeds(false); setHardwareBacklight(0);
            Toast.makeText(this, tr("Suspension rapida (Pulsa cualquier boton)", "Quick Suspend (Press any button)"), Toast.LENGTH_SHORT).show();
        } else {
            applyCurrentBrightness(); applyJoystickLeds(ledsOn);
            Toast.makeText(this, tr("Pantalla encendida", "Screen ON"), Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleNightMode() {
        nightMode = !nightMode; screenOffMode = false;
        if (nightMode) {
            applyJoystickLeds(false); setHardwareBacklight(230);
            WindowManager.LayoutParams lp = getWindow().getAttributes(); lp.screenBrightness = 0.10f; getWindow().setAttributes(lp);
            Toast.makeText(this, tr("Modo Noche ON (Pulsa boton para salir)", "Night Mode ON (Press button to exit)"), Toast.LENGTH_SHORT).show();
        } else {
            applyCurrentBrightness(); applyJoystickLeds(ledsOn);
            Toast.makeText(this, tr("Modo Noche OFF", "Night Mode OFF"), Toast.LENGTH_SHORT).show();
        }
    }

    private void adjustVolume(int dir) {
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (am != null) {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir > 0 ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
            Toast.makeText(this, tr("Volumen: ", "Volume: ") + am.getStreamVolume(AudioManager.STREAM_MUSIC) + " / " + am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), Toast.LENGTH_SHORT).show();
        }
    }

    private void showStorageInfo() {
        String intInfo = getSpaceText("/data");
        String sdInfo = new File("/mnt/external_sd").exists() ? getSpaceText("/mnt/external_sd") : tr("No detectada", "Not detected");
        new AlertDialog.Builder(this).setTitle(tr("Almacenamiento M27", "M27 Storage")).setMessage("eMMC:\n" + intInfo + "\n\nmicroSD:\n" + sdInfo).setPositiveButton("OK", null).show();
    }

    private String getSpaceText(String path) {
        try { StatFs stat = new StatFs(path); long bs = stat.getBlockSize(); return ((stat.getAvailableBlocks() * bs) / 1048576L) + " MB / " + ((stat.getBlockCount() * bs) / 1048576L) + " MB"; }
        catch (Exception e) { return "N/A"; }
    }

    private void runRootOrShell(String cmd) {
        try { Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd}); p.waitFor(); }
        catch (Exception e1) { try { Process p2 = Runtime.getRuntime().exec(new String[]{"sh", "-c", cmd}); p2.waitFor(); } catch (Exception ignored) {} }
    }

    private void toggleUsbAndMount() {
        usbHostMode = !usbHostMode;
        String modeVal = usbHostMode ? "1" : "2";
        String[] otgPaths = { "/sys/bus/platform/drivers/usb20_otg/force_usb_mode", "/sys/devices/platform/usb20_otg/force_usb_mode", "/sys/kernel/debug/usb20_otg/force_usb_mode" };
        for (String path : otgPaths) if (new File(path).exists()) writeSysFile(path, modeVal);
        if (usbHostMode) { runRootOrShell("mkdir -p /mnt/usb_storage && busybox mount /dev/block/sda1 /mnt/usb_storage"); Toast.makeText(this, "USB Host OTG ON (/mnt/usb_storage)", Toast.LENGTH_LONG).show(); }
        else { runRootOrShell("busybox umount /mnt/usb_storage && setprop sys.usb.config mtp,adb"); Toast.makeText(this, "USB PC Mode", Toast.LENGTH_SHORT).show(); }
    }
    private void toggleFavoriteCurrentGame() {
        if (inSystemView || isAndroidTab() || isSettingsTab() || currentGames.isEmpty()) return;
        int pos = listGames.getSelectedItemPosition();
        if (pos < 0 || pos >= currentGames.size()) return;
        GameEntry g = currentGames.get(pos);
        String path = g.romFile.getAbsolutePath();
        if (favoritePaths.contains(path)) {
            favoritePaths.remove(path);
            saveConfig();
            Toast.makeText(this, tr("Quitado de Favoritos: ", "Removed from Favorites: ") + g.displayName, Toast.LENGTH_SHORT).show();
            if (isFavoritesTab()) loadFavoritesList();
        } else {
            if (favoritePaths.size() >= 15) { Toast.makeText(this, tr("Maximo 15 favoritos", "Max 15 favorites"), Toast.LENGTH_SHORT).show(); return; }
            favoritePaths.add(path);
            saveConfig();
            Toast.makeText(this, tr("Anadido a Favoritos: ", "Added to Favorites: ") + g.displayName, Toast.LENGTH_SHORT).show();
        }
    }

    private void jumpAlphabetically(int dir) {
        if (inSystemView || isAndroidTab() || isSettingsTab() || currentGames.size() < 2) return;
        int curPos = listGames.getSelectedItemPosition();
        if (curPos < 0) curPos = 0;
        char curChar = Character.toUpperCase(currentGames.get(curPos).displayName.charAt(0));
        int targetPos = curPos;
        if (dir > 0) {
            for (int i = curPos + 1; i < currentGames.size(); i++) {
                if (Character.toUpperCase(currentGames.get(i).displayName.charAt(0)) != curChar) { targetPos = i; break; }
            }
            if (targetPos == curPos) targetPos = 0;
        } else {
            char prevChar = curChar;
            for (int i = curPos - 1; i >= 0; i--) {
                char c = Character.toUpperCase(currentGames.get(i).displayName.charAt(0));
                if (c != curChar) { prevChar = c; break; }
            }
            if (prevChar != curChar) {
                for (int i = 0; i < currentGames.size(); i++) {
                    if (Character.toUpperCase(currentGames.get(i).displayName.charAt(0)) == prevChar) { targetPos = i; break; }
                }
            } else targetPos = currentGames.size() - 1;
        }
        listGames.setSelection(targetPos);
        Toast.makeText(this, "[ " + Character.toUpperCase(currentGames.get(targetPos).displayName.charAt(0)) + " ]", Toast.LENGTH_SHORT).show();
    }

    private ActiveSystem findSystemForFile(File romFile) {
        File parent = romFile.getParentFile();
        if (parent != null) {
            for (ActiveSystem s : activeSystems) {
                if (s.dir != null && (s.dir.equals(parent) || (parent.getParentFile() != null && s.dir.equals(parent.getParentFile())))) return s;
            }
        }
        return null;
    }

    private void loadFavoritesList() {
        currentGames.clear();
        for (String p : favoritePaths) {
            File f = new File(p);
            if (f.exists()) {
                ActiveSystem origin = findSystemForFile(f);
                String title = stripExtension(f.getName());
                String img = null;
                if (origin != null) {
                    Map<String, String[]> xml = parseGamelistXml(origin.dir);
                    String[] meta = xml.get(f.getName().toLowerCase(Locale.US));
                    if (meta != null && meta[0] != null) title = meta[0];
                    if (meta != null) img = meta[1];
                }
                currentGames.add(new GameEntry(title, f, img, origin));
            }
        }
        List<String> names = new ArrayList<String>();
        for (GameEntry g : currentGames) {
            String tag = (g.originSys != null) ? " [" + g.originSys.title + "]" : "";
            names.add(g.displayName + tag);
        }
        setListAdapter(listGames, names, 16);
        txtGameCount.setText(currentGames.size() + " FAVS");
        if (!currentGames.isEmpty()) { listGames.setSelection(0); loadPreviewImage(currentGames.get(0)); }
        else imgPreview.setImageBitmap(null);
    }
    private void openSearchKeyboardDialog() {
        final boolean globalSearch = inSystemView || isAndroidTab() || isSettingsTab() || isFavoritesTab();
        final StringBuilder query = new StringBuilder();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setPadding(16, 16, 16, 16); root.setBackgroundColor(Color.parseColor("#181B20"));
        final TextView display = new TextView(this);
        display.setText("_"); display.setTextColor(Color.parseColor("#00E5FF")); display.setTextSize(22); display.setPadding(12, 8, 12, 12); display.setBackgroundColor(Color.parseColor("#0D0F12"));
        root.addView(display);
        final AlertDialog dialog = new AlertDialog.Builder(this).setTitle(globalSearch ? tr("Buscar en TODAS las consolas", "Search ALL systems") : tr("Buscar en ", "Search in ") + activeSystems.get(currentSystemIndex).title).setView(root).create();
        GridLayout grid = new GridLayout(this); grid.setColumnCount(10);
        String[] keys = { "A","B","C","D","E","F","G","H","I","J","K","L","M","N","O","P","Q","R","S","T","U","V","W","X","Y","Z","0","1","2","3","4","5","6","7","8","9","ESP","DEL","CLR","OK" };
        for (final String k : keys) {
            Button btn = new Button(this); btn.setText(k); btn.setTextSize(12); btn.setTextColor(Color.WHITE); btn.setPadding(2, 2, 2, 2);
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams(); gp.width = 62; gp.height = 48; btn.setLayoutParams(gp);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if ("ESP".equals(k)) query.append(" ");
                    else if ("DEL".equals(k)) { if (query.length() > 0) query.deleteCharAt(query.length() - 1); }
                    else if ("CLR".equals(k)) query.setLength(0);
                    else if ("OK".equals(k)) { dialog.dismiss(); executeSearch(query.toString(), globalSearch); return; }
                    else query.append(k);
                    display.setText(query.length() == 0 ? "_" : query.toString());
                }
            });
            grid.addView(btn);
        }
        root.addView(grid); dialog.show();
    }

    private void executeSearch(String rawQuery, boolean globalSearch) {
        String q = rawQuery.trim().toLowerCase(Locale.US);
        if (q.length() == 0) return;
        List<GameEntry> results = new ArrayList<GameEntry>();
        if (globalSearch) {
            for (ActiveSystem sys : activeSystems) { if (sys.dir != null && !sys.type.equals("favorites")) results.addAll(collectGamesForSystem(sys)); }
        } else {
            results.addAll(collectGamesForSystem(activeSystems.get(currentSystemIndex)));
        }
        currentGames.clear();
        for (GameEntry g : results) if (g.displayName.toLowerCase(Locale.US).contains(q) || g.romFile.getName().toLowerCase(Locale.US).contains(q)) currentGames.add(g);
        inSystemView = false; listSystems.setVisibility(View.GONE); gamesContainer.setVisibility(View.VISIBLE);
        txtSystemTitle.setText(tr("BUSQUEDA: ", "SEARCH: ") + rawQuery.toUpperCase(Locale.US));
        txtHelp.setText(tr("[A] Jugar | [R1] Fav | [B] Volver", "[A] Play | [R1] Fav | [B] Back"));
        List<String> names = new ArrayList<String>();
        for (GameEntry g : currentGames) { String tag = (g.originSys != null) ? " [" + g.originSys.title + "]" : ""; names.add(g.displayName + tag); }
        setListAdapter(listGames, names, 16);
        txtGameCount.setText(currentGames.size() + tr(" ENCONTRADOS", " FOUND"));
        if (!currentGames.isEmpty()) { listGames.setSelection(0); loadPreviewImage(currentGames.get(0)); } else imgPreview.setImageBitmap(null);
    }

    private void askBasePathDialog() {
        final String[] options = { tr("Dentro de /roms (/mnt/external_sd/roms)", "Inside /roms (/mnt/external_sd/roms)"), tr("En la raiz de la SD (/mnt/external_sd)", "In SD root (/mnt/external_sd)") };
        new AlertDialog.Builder(this).setTitle(tr("Donde estan tus carpetas de consolas?", "Where are your console folders?")).setCancelable(false)
            .setItems(options, new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { basePath = (w == 0) ? "/mnt/external_sd/roms" : "/mnt/external_sd"; saveConfig(); scanSystems(); }
            }).show();
    }

    private List<File> findAllAvailableCores() {
        List<File> list = new ArrayList<File>(); Set<String> seen = new HashSet<String>();
        File[] dirs = { new File("/data/data/com.retroarch/cores"), new File("/mnt/external_sd/RetroArch/cores"), new File("/mnt/external_sd/retroarch/cores"), new File("/mnt/external_sd/cores"), new File("/mnt/sdcard/RetroArch/cores") };
        for (File dir : dirs) {
            if (dir.exists() && dir.isDirectory()) {
                File[] files = dir.listFiles();
                if (files != null) for (File f : files) if (f.isFile() && f.getName().endsWith(".so") && !seen.contains(f.getName())) { seen.add(f.getName()); list.add(f); }
            }
        }
        Collections.sort(list, new Comparator<File>() { @Override public int compare(File a, File b) { return a.getName().compareToIgnoreCase(b.getName()); } });
        return list;
    }

    private void openCoreSelectorDialog() {
        if (activeSystems.isEmpty() || isAndroidTab() || isSettingsTab() || isFavoritesTab()) return;
        final ActiveSystem sys = activeSystems.get(currentSystemIndex);
        final String sysKey = "core_" + sys.dir.getName().toLowerCase(Locale.US);
        final List<File> cores = findAllAvailableCores();
        final List<String> labels = new ArrayList<String>();
        labels.add(tr("[ Automatico / Por defecto ]", "[ Automatic / Default ]"));
        for (File f : cores) labels.add(f.getName().replace("_libretro_android.so", "") + (f.getAbsolutePath().startsWith("/data") ? " (Interna)" : " (SD)"));
        String curr = configProps.getProperty(sysKey, prefs.getString(sysKey, "Automatico"));
        new AlertDialog.Builder(this).setTitle(tr("Nucleo para ", "Core for ") + sys.title + "\nActual: " + new File(curr).getName())
            .setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) {
                    if (w == 0) { configProps.remove(sysKey); prefs.edit().remove(sysKey).apply(); Toast.makeText(MainActivity.this, tr("Nucleo automatico", "Auto core"), Toast.LENGTH_SHORT).show(); }
                    else { String p = cores.get(w - 1).getAbsolutePath(); configProps.setProperty(sysKey, p); prefs.edit().putString(sysKey, p).apply(); Toast.makeText(MainActivity.this, "OK: " + cores.get(w - 1).getName(), Toast.LENGTH_SHORT).show(); }
                    saveConfig();
                }
            }).show();
    }

    private void scanSystems() {
        activeSystems.clear();
        File favDir = new File(basePath, "favoritos");
        activeSystems.add(new ActiveSystem(tr("FAVORITOS", "FAVORITES"), favDir, "favorites", new String[]{}));
        List<ActiveSystem> foundConsoles = new ArrayList<ActiveSystem>();
        File[] dirs = new File(basePath).listFiles();
        if (dirs != null) {
            for (File d : dirs) {
                if (!d.isDirectory() || d.getName().startsWith(".")) continue;
                String key = d.getName().toLowerCase(Locale.US);
                if (ignoredFolders.contains(key)) continue;
                SystemSpec spec = esdeMap.get(key);
                boolean isDos = (spec != null && spec.type.equals("dosbox"));
                if (!hasValidRoms(d, isDos)) continue;
                if (spec != null) foundConsoles.add(new ActiveSystem(spec.title, d, spec.type, spec.cores));
                else foundConsoles.add(new ActiveSystem(d.getName().toUpperCase(Locale.US), d, "unknown", new String[]{}));
            }
        }
        Collections.sort(foundConsoles, new Comparator<ActiveSystem>() {
            @Override public int compare(ActiveSystem a, ActiveSystem b) { return a.title.compareToIgnoreCase(b.title); }
        });
        activeSystems.addAll(foundConsoles);
        activeSystems.add(new ActiveSystem("ANDROID / APPS", null, "android", new String[]{}));
        activeSystems.add(new ActiveSystem(tr("AJUSTES M27", "M27 SETTINGS"), null, "settings", new String[]{}));
        showSystemsScreen();
    }
    private void showSystemsScreen() {
        inSystemView = true; gamesContainer.setVisibility(View.GONE); listSystems.setVisibility(View.VISIBLE);
        txtSystemTitle.setText(tr("SELECCIONA UN SISTEMA", "SELECT A SYSTEM"));
        txtHelp.setText(tr("[A] Entrar | [L1] Buscar | [Y] Core | [Start] Idioma | [Sel] Ruta", "[A] Enter | [L1] Search | [Y] Core | [Start] Lang | [Sel] Path"));
        List<String> sysNames = new ArrayList<String>();
        for (ActiveSystem s : activeSystems) sysNames.add(s.title);
        setListAdapter(listSystems, sysNames, 19);
        if (!activeSystems.isEmpty()) {
            if (currentSystemIndex >= activeSystems.size()) currentSystemIndex = 0;
            listSystems.setSelection(currentSystemIndex);
            updateSystemHeaderInfo(activeSystems.get(currentSystemIndex));
        }
    }

    private void updateSystemBackground(ActiveSystem sys) {
        if (sys.dir == null || !sys.dir.exists()) { imgSystemBg.setImageBitmap(null); return; }
        String sysDir = sys.dir.getAbsolutePath() + "/";
        String[] subDirs = {"", "images/", "IMAGES/", "image/", "img/", "media/images/", "media/screenshots/", "downloaded_images/"};
        File bgFile = null;
        for (String sub : subDirs) {
            File f1 = new File(sysDir + sub + "fondo.png"); if (f1.exists() && f1.isFile()) { bgFile = f1; break; }
            File f2 = new File(sysDir + sub + "fondo.jpg"); if (f2.exists() && f2.isFile()) { bgFile = f2; break; }
        }
        if (bgFile == null) {
            for (String sub : subDirs) {
                File folder = new File(sysDir + sub);
                if (folder.exists() && folder.isDirectory()) {
                    File[] imgs = folder.listFiles();
                    if (imgs != null) for (File f : imgs) { String n = f.getName().toLowerCase(Locale.US); if (f.isFile() && (n.endsWith(".png") || n.endsWith(".jpg"))) { bgFile = f; break; } }
                }
                if (bgFile != null) break;
            }
        }
        if (bgFile != null) { BitmapFactory.Options opts = new BitmapFactory.Options(); opts.inSampleSize = 2; imgSystemBg.setImageBitmap(BitmapFactory.decodeFile(bgFile.getAbsolutePath(), opts)); }
        else imgSystemBg.setImageBitmap(null);
    }

    private List<GameEntry> collectGamesForSystem(ActiveSystem sys) {
        List<GameEntry> list = new ArrayList<GameEntry>();
        Map<String, String[]> xmlMeta = parseGamelistXml(sys.dir);
        File[] files = sys.dir.listFiles();
        boolean isDos = sys.type.equals("dosbox");
        if (files != null) {
            for (File f : files) {
                if (f.isFile() && genericRomExts.contains(getExtension(f.getName()).toLowerCase(Locale.US))) {
                    String[] meta = xmlMeta.get(f.getName().toLowerCase(Locale.US));
                    list.add(new GameEntry((meta != null && meta[0] != null) ? meta[0] : stripExtension(f.getName()), f, (meta != null) ? meta[1] : null, sys));
                } else if (isDos && f.isDirectory() && !ignoredFolders.contains(f.getName().toLowerCase(Locale.US))) {
                    File exe = findDosExecutable(f);
                    if (exe != null) { String[] meta = xmlMeta.get(f.getName().toLowerCase(Locale.US)); list.add(new GameEntry((meta != null && meta[0] != null) ? meta[0] : f.getName(), exe, (meta != null) ? meta[1] : null, sys)); }
                }
            }
        }
        Collections.sort(list, new Comparator<GameEntry>() { @Override public int compare(GameEntry a, GameEntry b) { return a.displayName.compareToIgnoreCase(b.displayName); } });
        return list;
    }

    private void enterSystem(ActiveSystem sys) {
        inSystemView = false; listSystems.setVisibility(View.GONE); gamesContainer.setVisibility(View.VISIBLE);
        txtSystemTitle.setText(sys.title); txtHelp.setText(tr("[A] Abrir | [B] Sistemas", "[A] Open | [B] Systems"));
        if (sys.type.equals("android")) { loadAndroidApps(); return; }
        if (sys.type.equals("settings")) { loadM27Settings(); return; }
        if (sys.type.equals("favorites")) { txtHelp.setText(tr("[A] Jugar | [R1] Quitar | [B] Sistemas", "[A] Play | [R1] Remove | [B] Systems")); loadFavoritesList(); return; }
        txtHelp.setText(tr("[A] Jugar | [Izq/Der] Letra | [L1] Buscar | [R1] Fav", "[A] Play | [L/R] Letter | [L1] Search | [R1] Fav"));

        currentGames = collectGamesForSystem(sys);
        sys.cachedCount = currentGames.size();
        List<String> names = new ArrayList<String>();
        for (GameEntry g : currentGames) names.add(g.displayName);
        setListAdapter(listGames, names, 16); txtGameCount.setText(currentGames.size() + tr(" JUEGOS", " GAMES"));
        if (!currentGames.isEmpty()) { listGames.setSelection(0); loadPreviewImage(currentGames.get(0)); } else imgPreview.setImageBitmap(null);
    }

    private boolean hasValidRoms(File dir, boolean allowSubdirs) {
        File[] files = dir.listFiles(); if (files == null) return false;
        for (File f : files) {
            if (f.isFile() && genericRomExts.contains(getExtension(f.getName()).toLowerCase(Locale.US))) return true;
            if (allowSubdirs && f.isDirectory() && !ignoredFolders.contains(f.getName().toLowerCase(Locale.US)) && findDosExecutable(f) != null) return true;
        }
        return false;
    }

    private int countValidRoms(File dir, boolean allowSubdirs) {
        File[] files = dir.listFiles(); if (files == null) return 0;
        int c = 0;
        for (File f : files) {
            if (f.isFile() && genericRomExts.contains(getExtension(f.getName()).toLowerCase(Locale.US))) c++;
            else if (allowSubdirs && f.isDirectory() && !ignoredFolders.contains(f.getName().toLowerCase(Locale.US)) && findDosExecutable(f) != null) c++;
        }
        return c;
    }

    private File findDosExecutable(File folder) {
        File[] sub = folder.listFiles(); if (sub == null) return null; File fb = null;
        for (File f : sub) {
            if (f.isFile()) {
                String ext = getExtension(f.getName()).toLowerCase(Locale.US);
                if (ext.equals("conf") || ext.equals("bat")) return f;
                if (ext.equals("exe") || ext.equals("com")) fb = f;
            }
        }
        return fb;
    }

    private Map<String, String[]> parseGamelistXml(File sysDir) {
        Map<String, String[]> map = new HashMap<String, String[]>();
        File xmlFile = new File(sysDir, "gamelist.xml"); if (!xmlFile.exists()) return map;
        try {
            XmlPullParser parser = XmlPullParserFactory.newInstance().newPullParser();
            FileInputStream fis = new FileInputStream(xmlFile); parser.setInput(fis, "UTF-8");
            int ev = parser.getEventType(); String path = null, name = null, image = null;
            while (ev != XmlPullParser.END_DOCUMENT) {
                String tag = parser.getName();
                if (ev == XmlPullParser.START_TAG) {
                    if ("game".equals(tag)) { path = null; name = null; image = null; }
                    else if ("path".equals(tag)) path = parser.nextText();
                    else if ("name".equals(tag)) name = parser.nextText();
                    else if ("image".equals(tag)) image = parser.nextText();
                } else if (ev == XmlPullParser.END_TAG && "game".equals(tag) && path != null && name != null) {
                    map.put(new File(path).getName().toLowerCase(Locale.US), new String[]{name, image});
                }
                ev = parser.next();
            }
            fis.close();
        } catch (Exception ignored) {}
        return map;
    }
    private void loadAndroidApps() {
        final PackageManager pm = getPackageManager();
        Intent mi = new Intent(Intent.ACTION_MAIN, null); mi.addCategory(Intent.CATEGORY_LAUNCHER);
        installedApps.clear();
        for (ResolveInfo ri : pm.queryIntentActivities(mi, 0)) if (!ri.activityInfo.packageName.equals(getPackageName())) installedApps.add(ri);
        Collections.sort(installedApps, new Comparator<ResolveInfo>() { @Override public int compare(ResolveInfo a, ResolveInfo b) { return a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()); } });
        List<String> names = new ArrayList<String>();
        for (ResolveInfo ri : installedApps) names.add(ri.loadLabel(pm).toString());
        setListAdapter(listGames, names, 16); txtGameCount.setText(installedApps.size() + " APPS");
        if (!installedApps.isEmpty()) { listGames.setSelection(0); imgPreview.setImageDrawable(installedApps.get(0).loadIcon(pm)); } else imgPreview.setImageDrawable(null);
    }

    private void setListAdapter(ListView lv, List<String> items, final int ts) {
        lv.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, items) {
            @Override public View getView(int pos, View cv, ViewGroup p) { TextView tv = (TextView) super.getView(pos, cv, p); tv.setTextColor(Color.WHITE); tv.setTextSize(ts); return tv; }
        });
        lv.requestFocus();
    }

    private void launchApp(ResolveInfo ri) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN); i.addCategory(Intent.CATEGORY_LAUNCHER);
            i.setComponent(new ComponentName(ri.activityInfo.packageName, ri.activityInfo.name)); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i);
            new Handler().postDelayed(new Runnable() { @Override public void run() { applyCurrentBrightness(); } }, 1500);
        } catch (Exception e) { Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
    }

    private void loadPreviewImage(GameEntry game) {
        ActiveSystem sys = (game.originSys != null) ? game.originSys : activeSystems.get(currentSystemIndex);
        if (sys.dir == null) { imgPreview.setImageBitmap(null); return; }
        File found = null;
        if (game.xmlImagePath != null) {
            String rel = game.xmlImagePath.startsWith("./") ? game.xmlImagePath.substring(2) : game.xmlImagePath;
            File f = new File(sys.dir, rel); if (f.exists() && f.isFile()) found = f;
        }
        if (found == null) {
            String base = stripExtension(game.romFile.getName()), sysDir = sys.dir.getAbsolutePath() + "/";
            String[] subs = {"images/", "IMAGES/", "image/", "img/", "media/images/", "media/screenshots/", "downloaded_images/"};
            String[] sufs = {".png", ".jpg", "-image.png", "-image.jpg", "-thumb.png", "-thumb.jpg"};
            for (String s : subs) { for (String x : sufs) { File f = new File(sysDir + s + base + x); if (f.exists() && f.isFile()) { found = f; break; } } if (found != null) break; }
        }
        if (found != null) { BitmapFactory.Options o = new BitmapFactory.Options(); o.inSampleSize = 2; imgPreview.setImageBitmap(BitmapFactory.decodeFile(found.getAbsolutePath(), o)); }
        else imgPreview.setImageBitmap(null);
    }

    private void launchGame(GameEntry game) {
        ActiveSystem sys = (game.originSys != null) ? game.originSys : activeSystems.get(currentSystemIndex);
        if (sys.dir == null) return;
        String romPath = game.romFile.getAbsolutePath();
        String sysKey = "core_" + sys.dir.getName().toLowerCase(Locale.US);
        String customCore = configProps.getProperty(sysKey, prefs.getString(sysKey, null));
        try {
            Intent intent = new Intent();
            if (customCore != null || sys.type.equals("retroarch") || sys.type.equals("dosbox")) {
                String corePath = null;
                if (customCore != null && new File(customCore).exists()) corePath = customCore;
                else {
                    for (String c : sys.cores) {
                        File cf1 = new File("/data/data/com.retroarch/cores/" + c); if (cf1.exists()) { corePath = cf1.getAbsolutePath(); break; }
                        File cf2 = new File("/mnt/external_sd/RetroArch/cores/" + c); if (cf2.exists()) { corePath = cf2.getAbsolutePath(); break; }
                    }
                }
                if (corePath == null) { Toast.makeText(this, tr("Sin nucleo. Pulsa [Y] o [X] para elegir.", "No core. Press [Y] or [X] to choose."), Toast.LENGTH_LONG).show(); return; }
                intent.setComponent(new ComponentName("com.retroarch", "com.retroarch.browser.retroactivity.RetroActivityFuture"));
                intent.putExtra("ROM", romPath); intent.putExtra("LIBRETRO", corePath); intent.putExtra("CONFIGFILE", "/mnt/sdcard/Android/data/com.retroarch/files/retroarch.cfg");
            } else if (sys.type.equals("ppsspp")) {
                intent.setComponent(new ComponentName("org.ppsspp.ppssppgold", "org.ppsspp.ppsspp.PpssppActivity")); intent.setData(Uri.fromFile(game.romFile));
            } else if (sys.type.equals("drastic")) {
                intent.setComponent(new ComponentName("com.dsemu.drastic", "com.dsemu.drastic.DraSticActivity")); intent.setAction(Intent.ACTION_VIEW); intent.setData(Uri.fromFile(game.romFile)); intent.putExtra("com.dsemu.drastic.rom", romPath);
            } else if (sys.type.equals("mupen")) {
                intent.setComponent(new ComponentName("org.mupen64plusae.v3.fzurita", "paulscode.android.mupen64plusae.SplashActivity")); intent.setAction(Intent.ACTION_VIEW); intent.setData(Uri.fromFile(game.romFile));
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(intent);
            new Handler().postDelayed(new Runnable() { @Override public void run() { applyCurrentBrightness(); } }, 1800);
            new Handler().postDelayed(new Runnable() { @Override public void run() { applyCurrentBrightness(); } }, 3500);
        } catch (Exception e) { Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
    }
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (screenOffMode) { toggleScreenOff(); return true; }
        if (nightMode) { toggleNightMode(); return true; }
        if (splashLayout.getVisibility() == View.VISIBLE) {
            if (keyCode == KeyEvent.KEYCODE_BUTTON_A || keyCode == KeyEvent.KEYCODE_BUTTON_START || keyCode == KeyEvent.KEYCODE_ENTER) hideSplashAndStart();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BUTTON_SELECT || keyCode == KeyEvent.KEYCODE_MENU) { askBasePathDialog(); return true; }
        if (keyCode == KeyEvent.KEYCODE_BUTTON_Y || keyCode == KeyEvent.KEYCODE_BUTTON_X) { openCoreSelectorDialog(); return true; }
        if (keyCode == KeyEvent.KEYCODE_BUTTON_L1) { openSearchKeyboardDialog(); return true; }
        if (keyCode == KeyEvent.KEYCODE_BUTTON_R1) { toggleFavoriteCurrentGame(); return true; }
        if (inSystemView) {
            if (keyCode == KeyEvent.KEYCODE_BUTTON_START) {
                langEs = !langEs; saveConfig(); scanSystems();
                Toast.makeText(this, langEs ? "Idioma: Espanol" : "Language: English", Toast.LENGTH_SHORT).show();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_BUTTON_A) {
                int pos = listSystems.getSelectedItemPosition();
                if (pos >= 0 && pos < activeSystems.size()) { currentSystemIndex = pos; enterSystem(activeSystems.get(pos)); }
                return true;
            }
        } else {
            if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT || keyCode == KeyEvent.KEYCODE_BUTTON_R2) { jumpAlphabetically(1); return true; }
            if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_BUTTON_L2) { jumpAlphabetically(-1); return true; }
            if (keyCode == KeyEvent.KEYCODE_BUTTON_B || keyCode == KeyEvent.KEYCODE_BACK) { showSystemsScreen(); return true; }
            if (keyCode == KeyEvent.KEYCODE_BUTTON_START || keyCode == KeyEvent.KEYCODE_BUTTON_A) {
                int pos = listGames.getSelectedItemPosition();
                if (isAndroidTab()) { if (pos >= 0 && pos < installedApps.size()) launchApp(installedApps.get(pos)); }
                else if (isSettingsTab()) { if (pos >= 0) handleSettingsAction(pos); }
                else { if (pos >= 0 && pos < currentGames.size()) launchGame(currentGames.get(pos)); }
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    private String getExtension(String n) { int i = n.lastIndexOf('.'); return (i > 0) ? n.substring(i + 1) : ""; }
    private String stripExtension(String n) { int i = n.lastIndexOf('.'); return (i > 0) ? n.substring(0, i) : n; }
}