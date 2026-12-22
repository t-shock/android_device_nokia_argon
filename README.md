# LineageOS 13.0 (Android 6.0.1) for Nokia 8110 4G (`argon` / `TA-1048`)

A complete, working **Android 6.0.1 (LineageOS 13.0 / `cm-13.0`)** port for the **Nokia 8110 4G (`TA-1048`, Dual SIM, codename `argon`)**, replacing its stock KaiOS 2.5 firmware while keeping the stock Linux 3.10 kernel, Qualcomm Snapdragon 205 (`MSM8905` / `MSM8909`) modem/radio firmware, and full telephony (Dual SIM + 4G LTE + VoLTE).

---

## Hardware Specifications (`TA-1048`)
- **SoC:** Qualcomm Snapdragon 205 (`MSM8905` / `MSM8909` family) — Dual-Core ARMv7 Cortex-A7 @ 1.094 GHz, Adreno 304 GPU
- **RAM:** 512 MB LPDDR3 (~400 MB usable by Linux after modem/GPU/ION carveouts) + 256 MB ZRAM
- **Storage:** 4 GB eMMC (`boot` 26,165,248 B, `recovery` 26,214,400 B, `system` 838,860,800 B / 800 MB, `cache` 200 MB, `userdata` ~2.3 GB)
- **Display:** 2.4" 240×320 SPI LCD (`mdss_spi_panel`, `qcom,mdss_spi_gc9305_qvga_cmd`, `MDPVersion=305`, strictly **16-bit `RGB_565`**, no touchscreen)
- **Input:** Hardware keypad split across 3 evdev nodes (`event0` `matrix_keypad`, `event3` `qpnp_pon`, `event4` `gpio-keys`) + 2 Hall sensors for the banana slider cover (`event1` `hall_sensor0` = closed, `event2` `hall_sensor1` = open)
- **Stock Base Firmware:** `TA-1048` v17.00.17.01 (KaiOS 2.5 / Android 6.0.1 CAF Gonk base)

---

## Status: What Works & What Doesn't

### Working
| Subsystem | Status | Notes |
|---|---|---|
| **Display & GPU** | Working | Native 16-bit `RGB_565` at 240×320, 140 DPI (`ro.sf.lcd_density=140`), zero `mdp3` errors, Adreno 304 GPU composition |
| **Dual SIM (DSDS)** | Working | Both SIM slots active (`SIM 1` 4G LTE + `SIM 2` 2G GSM standby, hardware DSDS behavior) |
| **4G LTE Mobile Data** | Working | Live IPv4/DNS on `rmnet_data0` via `netmgrd` + `qmuxd` + `pm-service` (~38 ms ping) |
| **Voice Calls & VoLTE** | Working | True **VoLTE** (`net.lte.volte_call_capable=true`, `call_mode: 6` / `CALL_MODE_LTE_V02`) out-of-the-box via `org.codeaurora.ims` + `ims_rtp_daemon` + merged `apns-conf.xml` + universal post-boot `ims` APN auto-seeder, plus instant (<20 ms) frame-1 caller-ID & 2G/3G CSFB fallback |
| **SMS** | Working | Native LineageOS `Messaging` app |
| **Audio & Software Volume** | Working | Earpiece, loudspeaker, and microphone in media and live calls (`audio.primary.msm8909.so`), plus global **Hold Green `CALL` (~0.4s)** on-screen Volume Popup HUD (`AudioFX` excluded to prevent `mediaserver` crash) |
| **Wi-Fi** | Working | Qualcomm Prima (`pronto_wlan.ko`) auto-loaded on cold boot via WCNSS PIL, WPA2-PSK confirmed |
| **Bluetooth** | Working | Scanning & pairing works (BLE devices often show MAC addresses without advertised names) |
| **Camera** | Working | Live viewfinder & photo capture (`Camera2` + stock `libmmcamera_interface.so`) |
| **Battery, USB & Offline Charging** | Working | Accurate percentage & USB charging via stock `/system/bin/vm_bms` + 16-bit `RGB_565` offline battery-charging animation & recovery `minui` rendering |
| **Slider Flap (Banana Cover)** | Working | **Slide Open:** instant screen wake & **answer incoming call**; **Slide Closed:** **end/reject call** & sleep screen (`event1` & `event2` Hall sensors) |
| **Virtual Mouse Cursor** | Working | Native `/dev/uinput` mouse daemon (`nokia_mouse`, ~700 KB RAM) works everywhere including Status Bar & non-D-pad UI |
| **Hardware Keypad & Wake** | Working | **Any key wakes the screen** when the slider is open; **Red End key** hangs up / rejects calls (and acts as Backspace when typing); direct keypad dialing in both stock **Phone (`Dialer.apk`)** and **8110 Dialer (`NokiaDialer.apk`)** |
| **T9 Typing** | Working | [Traditional T9 (TT9) v60.0](https://github.com/sspanak/tt9/releases/tag/v60.0) pre-baked in `/system/app/TraditionalT9/` & auto-selected as default IME on first boot |
| **ADB Root** | Working | Unsecured root ADB (`ro.adb.secure=0`, `ro.secure=0`) |

### Not Working / Intentionally Disabled / Limitations
| Subsystem | Status | Explanation |
|---|---|---|
| **VoWiFi (Wi-Fi Calling)** | Removed | Stock `TA-1048` modem firmware/MBN only includes carrier VoLTE profiles, not VoWiFi ePDG profiles. All VoWiFi/IWLAN/CNE pieces (`CNEService.apk`, `/system/etc/cne`, `persist.data.iwlan.enable`) were cleanly removed so it never polls or wastes RAM. |
| **GPS / FLP** | Disabled | Stock KaiOS `gps.default.so` and `flp.default.so` crash `system_server` on Android 6.0.1. |
| **Hardware Sensors HAL** | Disabled | Stock KaiOS `sensors.msm8909.so` crashes `system_server` (Hall slider sensors work directly via evdev). |
| **QCOM Keystore / Gatekeeper / Power HAL** | Disabled | Stock KaiOS `keystore.qcom.so`, `keystore.msm8909.so`, `gatekeeper.msm8909.so`, `power.qcom.so`, and `libExtendedExtractor.so` are incompatible with LineageOS 13.0 and were excluded. |
| **SELinux** | Permissive | Kernel boots with `androidboot.selinux=permissive`. |
| **Fastboot** | Unavailable | Stock `aboot` has no fastboot mode (`adb reboot bootloader` reboots to OS). All full flashing uses **Qualcomm EDL** (`8110.mbn`). |
| **Dialpad DTMF Tones** | Disabled | `settings put system dtmf_tone 0` prevents stuck DTMF tones on physical keypresses in stock `Dialer`. |
| **GApps / Play Services** | Not Supported | 512 MB RAM cannot run Google Play Services without severe OOM thrashing. |

---

## Controls & Built-In Utilities

### 1. Native Virtual Mouse & Slider Daemon (`nokia_mouse/`)
A tiny (~700 KB RSS) C daemon (`/system/bin/nokia_mouse`) auto-started at boot that creates a native Linux `/dev/uinput` mouse (`nokia8110-mouse`) and monitors the two Hall sensors:
- **Hold `*` (~0.5s) and release:** Turn **Mouse Cursor Mode ON** *(activates on release so Android always receives `*` key-up before `EVIOCGRAB`, preventing stuck `*` auto-repeat)*
- **While in Mouse Mode** (grabs `event0`, `event3`, and `event4` so D-pad doesn't fight the cursor):
  - **D-Pad (Up / Down / Left / Right):** Move cursor smoothly with hold acceleration
  - **Center (OK):** Left-click (hold + D-pad to drag)
  - **`2` / `8`:** Scroll Up / Scroll Down (`REL_WHEEL`)
  - **`1`:** Expand **Notifications / Status Bar** (`service call statusbar 1`)
  - **`3`:** Expand **Quick Settings** (`service call statusbar 3`)
  - **`0`:** Collapse Status Bar (`service call statusbar 2`)
  - **`*`, `BACK`, or `HOME`:** Exit Mouse Mode immediately
- **Anytime (even without Mouse Mode):**
  - **Hold `#` (~0.5s):** Drop down the **Status Bar** directly
- **Slider Flap (`hall_sensor0` = `event1`, `hall_sensor1` = `event2`):**
  - **Slide Open:** Immediately emits `KEY_WAKEUP` — wakes the screen and **automatically answers an incoming call**
  - **Slide Closed:** Exits Mouse Mode (if active) and emits `KEY_SLEEP` — **automatically hangs up / rejects any active or ringing call** and puts the screen to sleep

### 2. Global Software Volume Popup HUD (`PhoneWindowManager`)
Because the Nokia 8110 4G has no physical volume rocker, a KaiOS-style software volume controller is built directly into the Android framework (`services.jar`) and works inside any app, call, or screen:
- **Hold Green `CALL` (~0.4s) anywhere:** Opens the on-screen **Volume Popup HUD** (automatically selects **Call** during a voice call, **Media** when music/video plays, or **Ring** when idle)
- **D-Pad Up / Down (or `2` / `8`):** Raise / lower volume (stepping **Ring** below `1` transitions `Ring → Vibrate → Silent` and back up)
- **D-Pad Left / Right (or `4` / `6`):** Switch between **Ring**, **Media**, **Call**, and **Alarm** streams
- **`#`:** Instant cycle **Ring → Vibrate → Silent**
- **`OK`, `Back`, `Call`, or wait 3.5s:** Dismiss the popup cleanly

### 3. Custom Built-In & Companion Apps
- **8110 Controls (`NokiaGuide/`):** 6 KB built-in reference app with a Banana-Yellow keypad icon listing all volume, call/slider, mouse, status bar, keypad, and TT9 shortcuts.
- **8110 Dialer (`NokiaDialer/`):** 7.6 KB ultra-fast direct-keypad dialer with a Call-Green icon (`0–9`/`*`/`#` type directly, hold `0` = `+`, `CALL`/`OK` dials via native VoLTE/Dual SIM `InCallUI`, `End`/`Back` deletes, `Up` = Recents, `Down` = Contacts).
- **Patched Stock Phone (`Dialer.apk` & `InCallUI`):** Kept persistent in RAM (`android:persistent="true"`), supports direct physical keypad dialing, renders incoming caller ID on **frame 1 (<20 ms)** via `TelephonyRegistry` + `ActivityRecord.windowsDrawnLocked()` handoff (zero Launcher flash), and never shrinks incoming calls into touch-only heads-up banners.
- **Traditional T9 (`TraditionalT9/`):** Pre-baked [TT9 v60.0](https://github.com/sspanak/tt9/releases/tag/v60.0) APK, automatically enabled and selected as default IME on first boot.
- **8110 Launcher *(Optional Standalone Companion)*:** 15 KB customizable D-pad & keypad launcher with dynamic 1/2-SIM + VoLTE status, 6 color themes, adjustable clock/text sizes, and custom D-pad app shortcuts — available at [t-shock/8110-4g-android-launcher](https://github.com/t-shock/8110-4g-android-launcher).

### 4. Hardware Keypad Mapping (`keylayout/{matrix_keypad,gpio-keys,qpnp_pon}.kl`)
- **Wake on Any Key:** All keypad digits, `*`, `#`, D-pad directions, `BACK`, `HOME`, `CALL`, and `DEL`/`POWER` carry `WAKE` so pressing any key while the slider is open wakes the screen
- **Soft Left (`139`):** `HOME` (`WAKE`)
- **Soft Right (`158`):** `BACK` (`WAKE`)
- **Center (`352`):** `DPAD_CENTER` (`WAKE`)
- **Green Call (`231`):** `CALL` (`WAKE` — short press answers/dials; 0.4s hold opens Volume HUD)
- **Red End (`116`):** `DEL` (`WAKE` — **terminates / rejects active or ringing calls** via `PhoneWindowManager`, and acts as Backspace when typing)
- **`0–9`, `*` (`522`), `#` (`523`):** Standard numeric/star/pound keycodes (`WAKE`)

---

## Complete Changelog of Every Fix & Optimization

### 1. Boot, Partitions & `/firmware` + `/persist`
- Extracted stock `TA-1048` v17.00.17.01 prebuilt kernel (`zImage` + appended DTB) and exact GPT partition sizes (`BoardConfig.mk`).
- Inherited `full_base_telephony.mk` + `common_mini_phone.mk` (`cm.mk`) and included `init.emmc.true.rc` + `init.qcom.factory.rc`.
- Patched `rootdir/etc/init.emmc.true.rc` to create `/firmware` and `/persist` mountpoints and removed invalid `context=u:object_r:firmware_file:s0,` (which caused `SELinux: errno=-22` mount failure and prevented modem/WCNSS firmware loading).
- Added early-boot CPU boost (`on early-init: scaling_governor performance`, restored to `interactive` in `init.qcom.post_boot.sh`).

### 2. Display & GPU (`RGB_565` SPI LCD)
- Replaced stock KaiOS display HALs with LineageOS-compiled `hwcomposer.msm8909.so`, `gralloc.msm8909.so`, `copybit.msm8909.so`, `libqdutils.so`, `libqdMetaData.so`, `liboverlay.so`, `libmemalloc.so`, `libqservice.so` (fixes `SurfaceFlinger` `SIGSEGV` in `HWComposer::getWidth`).
- Patched `frameworks/native` (`patches/frameworks_native.patch`) so `SurfaceFlinger`, `HWComposer`, and `RenderEngine` output **16-bit `RGB_565`** instead of `RGBA_8888`.
- Patched `hardware/qcom/display-caf/msm8916` (`patches/hardware_qcom_display-caf_msm8916.patch`) to enable `GET_FRAMEBUFFER_FORMAT_FROM_HWC` (`MDP_RGB_565`, fixing yellow-green vertical stripes and `OVERLAY_PLAY failed (-22)`).
- Patched `bootable/recovery` (`patches/bootable_recovery.patch`) with a 32-bit `RGBX_8888` → 16-bit `RGB_565` shadow framebuffer, `FBIOPAN_DISPLAY`, and SPI LCD backlight control so **offline battery charging (`healthd`)** and **LineageOS Recovery (`minui`)** render properly.
- Set `ro.sf.lcd_density=140` in `system.prop` for crisp readability on 240×320.

### 3. Memory, Allocator & 512 MB Low-RAM Optimizations
- Removed `MALLOC_IMPL := dlmalloc` and switched `libc.so` to **`jemalloc`** (fixes heap-corruption crashes in `SoundPoolThread` and `WifiService`).
- Enabled `ro.config.low_ram=true` and inherited `phone-hdpi-512-dalvik-heap.mk` (`5m / 48m / 128m / 0.75 / 512k / 2m`).
- Disabled **KSM** at runtime (`echo 0 > /sys/kernel/mm/ksm/run`) so `ksmd` doesn't waste dual-core Cortex-A7 CPU alongside the active 256 MB ZRAM swap.
- Tuned `swappiness=90`, `page-cluster=0`, LMK `minfree=3072,4608,6144,9216,12288,16384`.
- Capped HWUI caches (`ro.hwui.texture_cache_size=16`, `layer_cache_size=8`, `r_buffer_cache_size=4`, `path_cache_size=4`, `gradient_cache_size=0.5`, `drop_shadow_cache_size=2`), `ro.sys.fw.bg_apps_limit=4`, and ART `dex2oat` (`space`, 1 thread / 2 boot threads).
- Disabled verbose QCRIL/IMS debug logging (`persist.radio.adb_log_on=0`, `persist.ims.enableADBLogs=0`, `persist.ims.enableDebugLogs=0`) and stopped spamming `tftp_server`.
- Disabled animations (`0.0`), swipe lockscreen (`lockscreen.disabled=1`, `ro.lockscreen.disable.default=true`), and 26 unused LineageOS/AOSP bloat packages at build time via `LOCAL_OVERRIDES_PACKAGES` (`AudioFX` — which also triggered a `mediaserver` `createEffect_l` crash on missing Qualcomm offload effect libraries — `PicoTts`, `BluetoothMidiService`, `Development`, `HTMLViewer`, `PacProcessor`, `WallpaperPicker`, `WallpaperCropper`, `ManagedProvisioning`, `OneTimeInitializer`, `CallLogBackup`, `SharedStorageBackup`, `BackupRestoreConfirmation`, `BasicDreams`, `CMUpdater`, `CMBugReport`, `CMStats`, `LockClock`, `PrintSpooler`, `LiveWallpapers*`, etc.).

### 4. Cellular, Dual SIM, 4G LTE & VoLTE
- Added missing stock blobs: `pm-service`, `librmnetctl.so`, `/system/etc/data/{dsi_config.xml,netmgr_config.xml,qmi_config.xml}`, and stock `rild` (fixes `qmuxd` `smd_pkt_open` timeout and `netmgrd` startup).
- Built native LineageOS `libxml2.so` (`PRODUCT_PACKAGES += libxml2`, fixing ICU 56 symbol mismatch in `libril-qc-qmi-1.so`).
- Patched `hardware/ril` (`patches/hardware_ril.patch`) so LineageOS `libril.so` accepts **RIL v12** while keeping Android's `radio` peer-credential check (stock KaiOS `libril.so` rejected `radio` because KaiOS `b2g` runs as `root`).
- Patched `packages/services/Telephony` (`patches/packages_services_Telephony.patch`) with `LOCAL_PROGUARD_ENABLED := disabled` (fixes `ClassNotFoundException: com.android.phone.PhoneApp`).
- Enabled Dual SIM DSDS: `persist.radio.multisim.config=dsds`, `rild.libargs=-d /dev/smd0` (critical — without `/dev/smd0`, `getopt` swallowed `-c 2` and both `rild` instances collided on `RIL[0]`), and `start ril-daemon2` in `init.qcom.post_boot.sh`.
- Enabled **VoLTE out-of-the-box**: added platform-signed 32-bit ARM Marshmallow `org.codeaurora.ims` (`ims.apk`) + `libimscamera_jni.so` + `libimsmedia_jni.so` (from `cm-13.0` `athene`), `start ims_rtp_daemon`, `persist.ims.disabled=0`, `persist.dbg.ims_volte_enable=1`, `persist.dbg.volte_avail_ovr=1`, `persist.radio.VOLTE_ENABLE=1`, `persist.radio.apm_sim_not_pwdn=1`, merged **68 modern VoLTE `ims` APNs** into `configs/apns-conf.xml`, and added a universal post-boot `ims` APN auto-seeder in `configs/init.qcom.post_boot.sh` for any SIM card worldwide.

### 5. Wi-Fi, Camera, Audio, Volume, Charging & Call UX
- **Charging:** Added stock `/system/bin/vm_bms` (fixes 0% battery & USB plug-in shutdown).
- **Wi-Fi:** Added stock `pronto_wlan.ko`, cleaned KaiOS carrier EAP blocks out of `wpa_supplicant.conf` & `wpa_supplicant_overlay.conf`, and triggered `/dev/wcnss_wlan` + `insmod pronto_wlan.ko` in `init.qcom.post_boot.sh`.
- **Camera:** Added stock `libmmcamera_interface.so`, `libmmjpeg_interface.so`, `libqomx_core.so`.
- **Audio & Global Volume HUD:** Added stock `libaudioroute.so`, disabled crashing `libExtendedExtractor.so` & `AudioFX`, and built a global **Hold Green `CALL` (~0.4s)** Volume Popup HUD into `PhoneWindowManager` (`patches/frameworks_base.patch`).
- **Call UX, Slider & Dialer:** Added instant (<20 ms) frame-1 incoming-call caller-ID splash in `TelephonyRegistry` with `ActivityRecord.windowsDrawnLocked()` handoff, slider-open call answer & slider-close call hangup, red End-key (`116`) call hangup/reject, full-screen incoming calls/alarms in `SystemUI` (`patches/frameworks_base.patch`), persistent `Dialer` + hardware keypad dialing (`patches/packages_apps_Dialer.patch`), synchronous frame-1 caller number & single-launch fix in `InCallUI` (`patches/packages_apps_InCallUI.patch`), automatic first-boot `dtmf_tone = 0` + `TraditionalT9` default IME setup, and removed AOSP's self-referencing `ic_message_24dp.xml` crash on `ldpi` screens (`patches/packages_apps_ContactsCommon.patch`).

---

## Source Patches (`patches/`)
Apply all 10 patches from the root of a LineageOS 13.0 (`cm-13.0`) tree:
```bash
git -C bootable/recovery apply device/nokia/argon/patches/bootable_recovery.patch
git -C build apply device/nokia/argon/patches/build.patch
git -C frameworks/base apply device/nokia/argon/patches/frameworks_base.patch
git -C frameworks/native apply device/nokia/argon/patches/frameworks_native.patch
git -C hardware/qcom/display-caf/msm8916 apply device/nokia/argon/patches/hardware_qcom_display-caf_msm8916.patch
git -C hardware/ril apply device/nokia/argon/patches/hardware_ril.patch
git -C packages/services/Telephony apply device/nokia/argon/patches/packages_services_Telephony.patch
git -C packages/apps/Dialer apply device/nokia/argon/patches/packages_apps_Dialer.patch
git -C packages/apps/InCallUI apply device/nokia/argon/patches/packages_apps_InCallUI.patch
git -C packages/apps/ContactsCommon apply device/nokia/argon/patches/packages_apps_ContactsCommon.patch
```

## Credits & Acknowledgements
This port would not have been possible without the following projects and communities:
- **[LineageOS (`cm-13.0`)](https://github.com/LineageOS/android)** — Android 6.0.1 / LineageOS 13.0 base OS, CAF display HAL (`hardware/qcom/display-caf/msm8916`), `libril`, `Dialer`, `ContactsCommon`, `Telephony`, and `bootable/recovery`.
- **[hmtheboy154/android_device_nokia_Argon](https://github.com/hmtheboy154/android_device_nokia_Argon)** — Initial Nokia 8110 4G (`Argon`) device tree & recovery reference used as a starting point.
- **[kaios-dev/Nokia_8110_4G_OSS](https://github.com/kaios-dev/Nokia_8110_4G_OSS)** (`17.00.17.01`, HMD Global / Nokia OSS) — Linux 3.10 kernel sources and ARM UAPI headers (`KERNEL_OBJ/usr`).
- **[TheMuppets/proprietary_vendor_motorola](https://github.com/TheMuppets/proprietary_vendor_motorola)** (`cm-13.0`, `athene`) — 32-bit ARM Marshmallow `org.codeaurora.ims` (`ims.apk`), `libimscamera_jni.so`, and `libimsmedia_jni.so` used for VoLTE.
- **[sspanak/tt9](https://github.com/sspanak/tt9)** — **Traditional T9 (`TT9 v60.0`)** hardware keypad IME for Android 6.0.
- **[andybalholm/edl](https://github.com/andybalholm/edl)** & **[BananaHackers](https://bananahackers.net/)** — Qualcomm EDL flashing tool and Nokia 8110 4G (`TA-1048`) Firehose / hardware documentation.
- **Antigravity (Google DeepMind)** — Collaboration on the bring-up, debugging, source patches, and custom utilities (`nokia_mouse`, `NokiaGuide`, `NokiaDialer`, `NokiaLauncher`).

## Building from Source

### 1. Host Environment Requirements
- **OS:** Ubuntu 18.04 (`x86_64`) — natively or inside a `linux/amd64` Docker container (tested on Apple Silicon macOS via Lima + Rosetta 2 + `qemu-i386-static` on a case-sensitive `ext4` virtual disk).
- **Toolchain:** OpenJDK 8 (`JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64`), Python 2.7, `gcc 7.5`, `git`, `repo`, `bc`, `bison`, `flex`, `gperf`, `libxml2-utils`, `zlib1g-dev`, `lzop`, `android-tools-fsutils` (`simg2img`).
- **Disk & RAM:** ~100 GB free on a **case-sensitive** filesystem (`ext4`), 12+ GB RAM (or 8 GB RAM + swap).

### 2. Sync LineageOS 13.0 (`cm-13.0`) & Clone This Device Tree
```bash
mkdir -p los13 && cd los13
repo init -u https://github.com/LineageOS/android.git -b cm-13.0 --depth=1
repo sync -c -j4 --no-tags --no-clone-bundle

git clone https://github.com/t-shock/android_device_nokia_argon.git device/nokia/argon
```

### 3. Apply the 10 Source Patches
From the root of the `los13` tree:
```bash
git -C bootable/recovery apply device/nokia/argon/patches/bootable_recovery.patch
git -C build apply device/nokia/argon/patches/build.patch
git -C frameworks/base apply device/nokia/argon/patches/frameworks_base.patch
git -C frameworks/native apply device/nokia/argon/patches/frameworks_native.patch
git -C hardware/qcom/display-caf/msm8916 apply device/nokia/argon/patches/hardware_qcom_display-caf_msm8916.patch
git -C hardware/ril apply device/nokia/argon/patches/hardware_ril.patch
git -C packages/services/Telephony apply device/nokia/argon/patches/packages_services_Telephony.patch
git -C packages/apps/Dialer apply device/nokia/argon/patches/packages_apps_Dialer.patch
git -C packages/apps/InCallUI apply device/nokia/argon/patches/packages_apps_InCallUI.patch
git -C packages/apps/ContactsCommon apply device/nokia/argon/patches/packages_apps_ContactsCommon.patch
```

### 4. Extract Proprietary Blobs (`vendor/nokia/argon`)
1. Obtain a stock `TA-1048` v17.00.17.01 firmware dump (`system.img`), mount it read-only, and extract the required Qualcomm/Nokia blobs into `vendor/nokia/argon/` using `device/nokia/argon/extract_ta1048_blobs.py` and `device/nokia/argon/argon-vendor-blobs.mk`.
2. For **VoLTE**, place 32-bit ARM Marshmallow `ims.apk`, `libimscamera_jni.so`, and `libimsmedia_jni.so` (from [TheMuppets/proprietary_vendor_motorola](https://github.com/TheMuppets/proprietary_vendor_motorola) `cm-13.0` `athene`) into `vendor/nokia/argon/proprietary/` as referenced in `argon-vendor-blobs.mk`.
*(Note: [Traditional T9 (`TT9 v60.0`)](https://github.com/sspanak/tt9/releases/tag/v60.0) is already included in `TraditionalT9/` and auto-enabled on first boot.)*

### 5. Install Kernel UAPI Headers
Clone `kaios-dev/Nokia_8110_4G_OSS` (`17.00.17.01`) and install the ARM UAPI headers into the build output tree:
```bash
git clone --depth=1 -b 17.00.17.01 https://github.com/kaios-dev/Nokia_8110_4G_OSS.git ../nokia-kernel-oss
make -C ../nokia-kernel-oss/kernel ARCH=arm headers_install \
  INSTALL_HDR_PATH="$PWD/out/target/product/argon/obj/KERNEL_OBJ/usr"
```

### 6. Compile `boot.img`, `recovery.img`, and `system.img`
```bash
export ANDROID_COMPILE_WITH_JACK=false
export EXPERIMENTAL_USE_JAVA8=true
export JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"

source build/envsetup.sh
lunch cm_argon-userdebug
make -j$(nproc) bootimage recoveryimage systemimage
```
Outputs will be written to `out/target/product/argon/{boot.img,recovery.img,system.img}`.

---

## Flashing Prebuilt Releases (Qualcomm EDL)

> **Warning:** Flashing replaces KaiOS with Android 6.0.1. Always back up your stock `boot`, `recovery`, `system`, and `userdata` partitions first!

### Prerequisites
- Prebuilt `boot.img`, `recovery.img`, and `system.img` from the [GitHub Releases](https://github.com/t-shock/android_device_nokia_argon/releases) page (or your own build).
- [`andybalholm/edl`](https://github.com/andybalholm/edl) (or `bkerler/edl`) and the Nokia 8110 4G Firehose loader (`8110.mbn`).
- `simg2img` (from `android-tools-fsutils` / `android-platform-tools`) to convert sparse `system.img` to raw `system_raw.img`.

### Steps
1. **Convert sparse `system.img` to raw:**
   ```bash
   simg2img system.img system_raw.img
   ```
2. **Enter Qualcomm EDL (9008) Mode:**
   - Power off the phone (or remove and reinsert the battery).
   - Hold **`*` + `#`** (or **Up + Down** depending on variant) while plugging in the USB cable until the device enumerates as Qualcomm HS-USB QDLoader `9008` (or run `adb reboot edl` if ADB is enabled).
3. **Back up your stock partitions (recommended):**
   ```bash
   python3 edl.py -loader 8110.mbn -r boot stock_boot.img
   python3 edl.py -loader 8110.mbn -r recovery stock_recovery.img
   python3 edl.py -loader 8110.mbn -r system stock_system_raw.img
   ```
4. **Flash LineageOS 13.0:**
   ```bash
   python3 edl.py -loader 8110.mbn -w boot boot.img
   python3 edl.py -loader 8110.mbn -w recovery recovery.img
   python3 edl.py -loader 8110.mbn -w system system_raw.img
   ```
   > **Important:** Do **not** run raw sector erase (`-e userdata` / `-e cache`) via EDL, as erasing raw sectors removes the `ext4` filesystem superblock. To factory-reset / wipe user data when coming from KaiOS (or anytime later), either use **Settings → Backup & reset → Factory data reset**, boot into Recovery, or run via root ADB before rebooting:
   > ```bash
   > adb root && adb shell 'stop; find /data /cache -mindepth 1 -maxdepth 1 ! -name lost+found -exec rm -rf {} +; sync; reboot'
   > ```
5. **Reboot:**
   ```bash
   python3 edl.py -loader 8110.mbn -reset
   ```
   *(First boot takes ~2–4 minutes while ART optimizes system apps, automatically disables stuck DTMF tones & animations, enables Traditional T9, and auto-seeds your SIM's VoLTE `ims` APN.)*

### Optional Companion Launcher (via ADB)
```bash
# Install 8110 Launcher (custom 15 KB D-pad launcher with Dual SIM / VoLTE status & themes)
# Download APK from https://github.com/t-shock/8110-4g-android-launcher/releases
adb install -r 8110-Launcher-v1.2.apk
```
