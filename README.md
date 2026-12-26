# LineageOS 14.1 Lite (Android 7.1.2) for Nokia 8110 4G (`argon` / `TA-1048`)

A lightweight, hardened **Android 7.1.2 (LineageOS 14.1 / `cm-14.1-lite`, `NJH47F`)** port for the **Nokia 8110 4G (`TA-1048`, Dual SIM, codename `argon`)**, replacing its stock KaiOS 2.5 firmware while keeping the stock Linux 3.10 kernel, Qualcomm Snapdragon 205 (`MSM8905` / `MSM8909`) modem/radio firmware, Dual SIM + 4G LTE + VoLTE, and unlocking API 24/25 apps including **Traditional T9 (`TT9 v65.0`)** and **Chromium WebView 119**.

> **Branches:**
> - **`cm-14.1-lite` (this branch):** LineageOS 14.1 Lite (Android 7.1.2, 508 MB `system.img`) — Release [`v2.1-lineage14.1-lite`](https://github.com/t-shock/android_device_nokia_argon/releases/tag/v2.1-lineage14.1-lite)
> - **`cm-14.1`:** LineageOS 14.1 (Android 7.1.2, 542 MB `system.img`) — Release [`v2.0-lineage14.1`](https://github.com/t-shock/android_device_nokia_argon/releases/tag/v2.0-lineage14.1)
> - **`cm-13.0`:** LineageOS 13.0 (Android 6.0.1 / `cm-13.0`) — Release [`v1.0-lineage13`](https://github.com/t-shock/android_device_nokia_argon/releases/tag/v1.0-lineage13)

---

## Hardware Specifications (`TA-1048`)
- **SoC:** Qualcomm Snapdragon 205 (`MSM8905` / `MSM8909` family) — Dual-Core ARMv7 Cortex-A7 @ 1.094 GHz, Adreno 304 GPU
- **RAM:** 512 MB LPDDR3 (~400 MB usable by Linux after modem/GPU/ION carveouts) + 256 MB ZRAM
- **Storage:** 4 GB eMMC (`boot` 26,165,248 B, `recovery` 26,214,400 B, `system` 838,860,800 B / 800 MB, `cache` 200 MB, `userdata` ~2.3 GB)
- **Display:** 2.4" 240×320 SPI LCD (`mdss_spi_panel`, `qcom,mdss_spi_gc9305_qvga_cmd`, `MDPVersion=305`, strictly **16-bit `RGB_565`**, no touchscreen)
- **Input:** Hardware keypad split across 3 evdev nodes (`event0` `matrix_keypad`, `event3` `qpnp_pon`, `event4` `gpio-keys`) + 2 Hall sensors for the banana slider cover (`event1` `hall_sensor0` = closed, `event2` `hall_sensor1` = open)
- **Stock Base Firmware:** `TA-1048` v17.00.17.01 (KaiOS 2.5 / Linux 3.10 kernel)

---

## Status: What Works & What Doesn't

### Working
| Subsystem | Status | Notes |
|---|---|---|
| **Display & GPU** | Working | Native 16-bit `RGB_565` at 240×320, 140 DPI (`ro.sf.lcd_density=140`), Adreno 304 GPU composition (`HWComposer_hwc1` + `RenderEngine` + `msm8916` CAF HAL) |
| **Dual SIM (DSDS)** | Working | Both SIM slots supported (`rild.libargs=-d /dev/smd0`, `start ril-daemon2`) |
| **4G LTE Mobile Data** | Working | Live IPv4/DNS on `rmnet_data0` via `netmgrd` + `qmuxd` + `pm-service` |
| **Voice Calls & VoLTE** | Working | `cm-14.1` 32-bit ARM `org.codeaurora.ims` (`ims.apk` platform-signed + JNI libs) + `imsqmidaemon` / `imsdatadaemon` / `ims_rtp_daemon` + `config_device_volte_available=true` + 68 merged `apns-conf.xml` IMS entries + universal post-boot `ims` APN auto-seeder |
| **SMS** | Working | Native LineageOS `Messaging` app |
| **Audio & Global Volume HUD** | Working | Earpiece, loudspeaker, and microphone, plus **Hold Green `CALL` (~0.4s)** on-screen Volume Popup HUD (`AudioFX` excluded to avoid `mediaserver` crash) |
| **Wi-Fi** | Working | Qualcomm Prima (`pronto_wlan.ko`) auto-loaded on cold boot via WCNSS PIL |
| **Bluetooth** | Working | Scanning & pairing works (BLE devices may show MAC addresses without advertised names) |
| **Camera** | Working | Live viewfinder & photo capture (`Camera2` + stock `libmmcamera_interface.so`) |
| **Battery, USB & Offline Charging** | Working | Accurate percentage & USB charging via `/system/bin/vm_bms` + 16-bit `RGB_565` offline battery-charging animation & recovery `minui` rendering |
| **Slider Flap (Banana Cover)** | Working | **Slide Open:** instant wake & **answer incoming call**; **Slide Closed:** **end/reject call** & sleep screen (`event1` & `event2` Hall sensors) |
| **Virtual Mouse Cursor** | Working | Native `/dev/uinput` mouse daemon (`nokia_mouse`, ~700 KB RSS) works everywhere including Status Bar & non-D-pad UI |
| **Hardware Keypad & Wake** | Working | **Any key wakes the screen** when the slider is open; **Red End key** hangs up / rejects calls (and acts as Backspace when typing); direct keypad dialing in stock **Phone (`Dialer.apk`)** and **8110 Dialer (`NokiaDialer.apk`)** |
| **T9 Typing** | Working | **[Traditional T9 (TT9) v65.0](https://github.com/sspanak/tt9/releases/tag/v65.0)** (latest API 24+ release) baked into `/system/app/TraditionalT9/` & auto-set as default IME on first boot |
| **Browser & WebView** | Working | LineageOS **`Jelly`** browser + prebuilt **Chromium WebView 119.0.6045.134** |
| **Clock / Alarms** | Working | **`DeskClock`** intentionally kept |
| **Developer Options & USB** | Working | `android.hardware.usb.accessory.xml` enables `UsbService` (no crash in Settings → Developer Options) |
| **ADB Root** | Working | Unsecured root ADB (`ro.adb.secure=0`, `ro.secure=0`) baked into `boot.img` |

### Not Working / Intentionally Disabled / Limitations
| Subsystem | Status | Explanation |
|---|---|---|
| **VoWiFi (Wi-Fi Calling)** | Disabled | Stock `TA-1048` modem firmware/MBN lacks carrier VoWiFi ePDG profiles (`config_device_wfc_ims_available=false`). |
| **GPS / FLP & Sensors HAL** | Disabled | Stock KaiOS `gps.default.so`, `flp.default.so`, and `sensors.msm8909.so` crash `system_server` (Hall slider sensors work directly via evdev). |
| **SELinux** | Permissive | Kernel boots with `androidboot.selinux=permissive` and `POLICYVERS := 29` (10 `allowxperm`/`neverallowxperm` rules stripped in `patches/system_sepolicy.patch` because stock Linux 3.10 lacks SELinux xperms). |
| **Fastboot** | Unavailable | Stock `aboot` has no fastboot mode. All full flashing uses **Qualcomm EDL** (`8110.mbn`). |
| **`tftp_server`** | Disabled | Marked `disabled` in `init.qcom.rc` to stop `Read-only file system` logd spam during boot. |
| **GApps / Play Services** | Not Supported | 512 MB RAM cannot run Google Play Services without severe OOM thrashing. |

---

## Controls & Built-In Utilities

### 1. Native Virtual Mouse & Slider Daemon (`nokia_mouse/`)
- **Hold `*` (~0.5s) and release:** Turn **Mouse Cursor Mode ON**
- **In Mouse Mode:** **D-Pad** moves cursor, **OK** clicks/drags, **`2`/`8`** scrolls, **`1`** Notifications, **`3`** Quick Settings, **`0`** collapses Status Bar, **`*` / `BACK` / `HOME`** exits
- **Anytime:** **Hold `#` (~0.5s)** drops down the Status Bar
- **Slider Flap:** **Open** wakes screen & answers incoming call; **Close** hangs up/rejects call & sleeps screen

### 2. Global Software Volume Popup HUD (`PhoneWindowManager`)
- **Hold Green `CALL` (~0.4s) anywhere:** Opens the on-screen Volume HUD (auto-selects **Call** in a call, **Media** when playing audio, or **Ring** when idle)
- **D-Pad Up / Down (or `2` / `8`):** Raise / lower volume (`Ring` transitions smoothly `Ring ↔ Vibrate ↔ Silent`)
- **D-Pad Left / Right (or `4` / `6`):** Switch between **Ring**, **Media**, **Call**, and **Alarm**
- **`#`:** Quick-cycle **Ring → Vibrate → Silent**
- **`OK`, `Back`, `Call`, or wait 3.5s:** Close

### 3. Pre-Baked Companion Launcher
[**8110 Launcher v1.2**](https://github.com/t-shock/8110-4g-android-launcher) (~19 KB customizable D-pad launcher with Dual SIM / VoLTE status & 6 color themes) is **pre-baked** into `/system/app/NokiaLauncher/` in `cm-14.1-lite`, replacing `Trebuchet`.

---

## What's New in `cm-14.1-lite` (`v2.1-lineage14.1-lite`)
- **36 MB smaller `/system` (542 MB → 508 MB sparse, 492 MB used / 281 MB free):**
  - Removed **`Trebuchet`**, **`LatinIME`**, and **`Terminal`** via `LOCAL_OVERRIDES_PACKAGES`.
  - Trimmed unused ringtones/notifications/alarms `.ogg` files (**16 MB → 444 KB**, keeping `Orion.ogg`, `Ring_Synth_04.ogg`, `Argon.ogg`, `Beryllium.ogg`, and `Helium.ogg`).
- **Pre-baked 8110 Launcher v1.2:** Added `NokiaLauncher/` as the default home screen and swapped `com.cyanogenmod.trebuchet` → `com.nokia.launcher` in the first-boot `speed` compile list.
- **Updated Root CA Bundle:** Replaced `/system/etc/security/cacerts/` with **113 fresh pure-PEM Mozilla root CA certs** (`configs/cacerts/`, `456K`) for modern HTTPS compatibility.
- **Tighter RAM / ZRAM / LMK Tuning:** `ro.sys.fw.bg_apps_limit=2`, `vm.swappiness=100`, `vm.page-cluster=0`, and LMK `minfree=4096,6144,8192,12288,16384,20480` (255 MB ZRAM active).
- **Stock Dialer Hardware Keypad Fix:** Ported `nokia8110_hw_keypad` to `patches/packages_apps_Dialer.patch` with a finite **150 ms DTMF tone** (`TONE_LENGTH_MS`) so `0–9`, `*`, `#`, `DEL`, and `CALL`/`OK` work directly on the physical keypad without sticking beeps.
- **Kept `ro.adb.secure=0` (`ro.secure=0`)** for convenient root ADB access.

---

## Key Changes from `cm-13.0` → `cm-14.1`
- **SELinux compatibility with Linux 3.10:** Set `POLICYVERS := 29` in `BoardConfig.mk` and stripped 10 `allowxperm`/`neverallowxperm` rules (`patches/system_sepolicy.patch`) — fixes immediate early-boot `security_failure()` reboot.
- **LineageOS 14.1 Display Stack:** Ported 16-bit `RGB_565` SPI LCD fixes to `HWComposer_hwc1.cpp`, `RenderEngine.cpp`, `SurfaceFlinger.cpp` (`patches/frameworks_native.patch`), `hwc_utils.cpp` (`patches/hardware_qcom_display-caf_msm8916.patch`), and `bootable/recovery` (`patches/bootable_recovery.patch`).
- **Developer Options Crash Fix:** Added `android.hardware.usb.accessory.xml` to `device.mk` so `SystemServer` registers `UsbService` instead of crashing `DevelopmentSettings` with `NullPointerException`.
- **`tftp_server` Early-Boot Fix:** Added `disabled` to `service tftp_server` in `rootdir/etc/init.qcom.rc`.
- **Upgraded VoLTE & T9:** `cm-14.1` 32-bit ARM `ims.apk` (`ims/Android.mk` `BUILD_PREBUILT`, platform-signed) + `libimscamera_jni.so` + `libimsmedia_jni.so`, `config_device_volte_available=true` overlay, and **`Traditional T9 v65.0`**.
- **512 MB Low-RAM Optimization:** Removed 40+ unused LineageOS/AOSP bloat apps (`AudioFX`, `Email`, `Exchange2`, `Calendar`, `CalendarProvider`, `Updater`, `Weather*`, `EasterEgg`, `PrintRecommendationService`, `BookmarkProvider`, `EmergencyInfo`, `StorageManager`, `CtsShim*`, `WallpaperBackup`, `MtpDocumentsProvider`, etc.) via `LOCAL_OVERRIDES_PACKAGES` in `NokiaGuide/Android.mk` while **keeping `DeskClock` and `Jelly`**. First-boot script (`configs/init.qcom.post_boot.sh`) sets `0.0` animations, `dtmf_tone=0`, locks `TT9 v65.0`, AOT-compiles the 6 core UI apps with `speed`, and auto-seeds `ims` APNs.
- **Unsecured Root ADB:** Baked `ro.adb.secure=0` and `ro.secure=0` via `patches/build.patch` and `patches/vendor_cm.patch`.

---

## Source Patches (`patches/`)
Apply all 8 patches from the root of a LineageOS 14.1 (`cm-14.1`) tree:
```bash
git -C bootable/recovery apply device/nokia/argon/patches/bootable_recovery.patch
git -C build apply device/nokia/argon/patches/build.patch
git -C frameworks/base apply device/nokia/argon/patches/frameworks_base.patch
git -C frameworks/native apply device/nokia/argon/patches/frameworks_native.patch
git -C hardware/qcom/display-caf/msm8916 apply device/nokia/argon/patches/hardware_qcom_display-caf_msm8916.patch
git -C packages/apps/Dialer apply device/nokia/argon/patches/packages_apps_Dialer.patch
git -C system/sepolicy apply device/nokia/argon/patches/system_sepolicy.patch
git -C vendor/cm apply device/nokia/argon/patches/vendor_cm.patch
```

---

## Building from Source

### 1. Sync LineageOS 14.1 (`cm-14.1`) & Clone This Branch
```bash
mkdir -p los14 && cd los14
repo init -u https://github.com/LineageOS/android.git -b cm-14.1 --depth=1 --no-clone-bundle
repo sync -c -j4 --no-tags --no-clone-bundle

git clone -b cm-14.1 https://github.com/t-shock/android_device_nokia_argon.git device/nokia/argon
```
*(If `external/chromium-webview/prebuilt/arm/webview.apk` needs Git LFS, install `git-lfs` and run `git lfs pull` inside that folder.)*

### 2. Apply the 8 Source Patches
Run the 8 `git apply` commands from the **Source Patches** section above.

### 3. Proprietary Blobs & Kernel UAPI Headers
1. Extract `TA-1048` v17.00.17.01 blobs into `vendor/nokia/argon/` using `extract_ta1048_blobs.py` and `argon-vendor-blobs.mk`.
2. Download `cm-14.1` 32-bit ARM `ims.apk` (place at `device/nokia/argon/ims/ims.apk` for `BUILD_PREBUILT`), `libimscamera_jni.so`, and `libimsmedia_jni.so` from [TheMuppets/proprietary_vendor_motorola](https://github.com/TheMuppets/proprietary_vendor_motorola) (`cm-14.1`, `msm8916-common`).
3. Install ARM kernel UAPI headers from `kaios-dev/Nokia_8110_4G_OSS` (`17.00.17.01`):
   ```bash
   git clone --depth=1 -b 17.00.17.01 https://github.com/kaios-dev/Nokia_8110_4G_OSS.git ../nokia-kernel-oss
   make -C ../nokia-kernel-oss/kernel ARCH=arm headers_install \
     INSTALL_HDR_PATH="$PWD/out/target/product/argon/obj/KERNEL_OBJ/usr"
   ```

### 4. Compile `boot.img`, `recovery.img`, and `system.img`
On Ubuntu 18.04 (`linux/amd64`) with OpenJDK 8 (remove `TLSv1, TLSv1.1` from `/etc/java-8-openjdk/security/java.security` so the Jack server connects cleanly):
```bash
export USER=builder
export JACK_SERVER_VM_ARGUMENTS="-Dfile.encoding=UTF-8 -XX:+TieredCompilation -Xmx4g"
export ANDROID_JACK_VM_ARGS="$JACK_SERVER_VM_ARGUMENTS"
source build/envsetup.sh
lunch lineage_argon-userdebug
make -j4 bootimage recoveryimage systemimage
```

---

## Flashing Prebuilt Releases (Qualcomm EDL)

> **Warning:** Always back up your stock `boot`, `recovery`, `system`, and `userdata` partitions first!

1. **Convert sparse `system.img` to raw:**
   ```bash
   simg2img system.img system_raw.img
   ```
2. **Enter Qualcomm EDL (9008) mode** (hold `*` + `#` or `Up` + `Down` while plugging in USB, or `adb reboot edl`).
3. **Flash with [`bkerler/edl`](https://github.com/bkerler/edl) / [`andybalholm/edl`](https://github.com/andybalholm/edl) + `8110.mbn`:**
   ```bash
   python3 edl.py -loader 8110.mbn -w boot boot.img
   python3 edl.py -loader 8110.mbn -w recovery recovery.img
   python3 edl.py -loader 8110.mbn -w system system_raw.img
   python3 edl.py -loader 8110.mbn -reset
   ```
   > **Important:** Do **not** run raw sector erase (`-e userdata` / `-e cache`), which removes the `ext4` superblock. To factory-reset cleanly (especially when upgrading from KaiOS or Android 6.0.1), use **Settings → Backup & reset**, Recovery, or via root ADB:
   > `adb root && adb shell 'stop; find /data /cache -mindepth 1 -maxdepth 1 ! -name lost+found -exec rm -rf {} +; sync; reboot'`

---

## Credits & Acknowledgements
- **[LineageOS (`cm-14.1`)](https://github.com/LineageOS/android)** — Android 7.1.2 base OS, CAF display HAL (`msm8916`), `Jelly`, `Dialer`, `bootable/recovery`, and prebuilt Chromium WebView 119.
- **[hmtheboy154/android_device_nokia_Argon](https://github.com/hmtheboy154/android_device_nokia_Argon)** — Initial Nokia 8110 4G (`Argon`) device tree & recovery reference.
- **[kaios-dev/Nokia_8110_4G_OSS](https://github.com/kaios-dev/Nokia_8110_4G_OSS)** (`17.00.17.01`, HMD Global / Nokia OSS) — Linux 3.10 kernel sources and ARM UAPI headers.
- **[TheMuppets/proprietary_vendor_motorola](https://github.com/TheMuppets/proprietary_vendor_motorola)** (`cm-14.1`, `msm8916-common`) — 32-bit ARM `org.codeaurora.ims` (`ims.apk`), `libimscamera_jni.so`, and `libimsmedia_jni.so`.
- **[sspanak/tt9](https://github.com/sspanak/tt9)** — **Traditional T9 (`TT9 v65.0`)** hardware keypad IME.
- **[andybalholm/edl](https://github.com/andybalholm/edl)** / **[bkerler/edl](https://github.com/bkerler/edl)** & **[BananaHackers](https://bananahackers.net/)** — Qualcomm EDL flashing tools and Nokia 8110 4G Firehose / hardware docs.
- **Antigravity (Google DeepMind)** — Bring-up, debugging, source patches, and custom utilities (`nokia_mouse`, `NokiaGuide`, `NokiaDialer`, `8110 Launcher`).
