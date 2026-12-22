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
| **Voice Calls & VoLTE** | Working | True **VoLTE** (`net.lte.volte_call_capable=true`, `call_mode: 6` / `CALL_MODE_LTE_V02`) via `org.codeaurora.ims` + `ims_rtp_daemon`, plus 2G/3G CSFB fallback |
| **SMS** | Working | Native LineageOS `Messaging` app |
| **Audio** | Working | Earpiece, loudspeaker, and microphone in media and live calls (`audio.primary.msm8909.so`) |
| **Wi-Fi** | Working | Qualcomm Prima (`pronto_wlan.ko`) auto-loaded on cold boot via WCNSS PIL, WPA2-PSK confirmed |
| **Bluetooth** | Working | Scanning & pairing works (BLE devices often show MAC addresses without advertised names) |
| **Camera** | Working | Live viewfinder & photo capture (`Camera2` + stock `libmmcamera_interface.so`) |
| **Battery & USB Charging** | Working | Accurate percentage & USB charging via stock `/system/bin/vm_bms` (no 0% drop or shutdown on USB plug-in) |
| **Slider Flap (Banana Cover)** | Working | Instant **Wake on Open** / **Sleep on Close** via Hall sensors (`event1` & `event2`) in `nokia_mouse` |
| **Virtual Mouse Cursor** | Working | Native `/dev/uinput` mouse daemon (`nokia_mouse`, ~700 KB RAM) works everywhere including Status Bar & non-D-pad UI |
| **Hardware Keypad Dialing** | Working | Both patched stock **Phone (`Dialer.apk`)** and our lightweight **8110 Dialer (`NokiaDialer.apk`)** |
| **T9 Typing** | Working | [Traditional T9 (TT9) v60.0](https://github.com/sspanak/tt9/releases/tag/v60.0) preinstalled & set as default IME |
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
  - **Slide Open:** Immediately emits `KEY_WAKEUP`
  - **Slide Closed:** Exits Mouse Mode (if active) and emits `KEY_SLEEP`

### 2. Custom Built-In Apps
- **8110 Launcher (`NokiaLauncher/`):** 15 KB customizable D-pad & keypad launcher with dynamic 1/2-SIM + VoLTE status, 6 color themes, adjustable clock/text sizes, and custom D-pad app shortcuts — also available standalone at [t-shock/8110-4g-android-launcher](https://github.com/t-shock/8110-4g-android-launcher).
- **8110 Controls (`NokiaGuide/`):** 6 KB reference app with a Banana-Yellow keypad icon listing all mouse, status bar, slider, keypad, and TT9 shortcuts.
- **8110 Dialer (`NokiaDialer/`):** 7.6 KB ultra-fast direct-keypad dialer with a Call-Green icon (`0–9`/`*`/`#` type directly, hold `0` = `+`, `CALL`/`OK` dials via native VoLTE/Dual SIM `InCallUI`, `End`/`Back` deletes, `Up` = Recents, `Down` = Contacts).
- **Patched Stock Phone (`Dialer.apk`):** Pressing any physical `0–9`, `*`, `#`, or `CALL` key opens the dialpad and types digits directly without using the mouse.

### 3. Hardware Keypad Mapping (`keylayout/matrix_keypad.kl`)
- **Soft Left (`139`):** `HOME`
- **Soft Right (`158`):** `BACK`
- **Center (`352`):** `DPAD_CENTER`
- **Green Call (`231`):** `CALL`
- **Power / End (`116`):** `DEL` (`WAKE`)
- **`0–9`, `*` (`522`), `#` (`523`):** Standard numeric/star/pound keycodes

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
- Set `ro.sf.lcd_density=140` for crisp readability on 240×320.

### 3. Memory, Allocator & 512 MB Low-RAM Optimizations
- Removed `MALLOC_IMPL := dlmalloc` and switched `libc.so` to **`jemalloc`** (fixes heap-corruption crashes in `SoundPoolThread` and `WifiService`).
- Enabled `ro.config.low_ram=true` and inherited `phone-hdpi-512-dalvik-heap.mk` (`5m / 48m / 128m / 0.75 / 512k / 2m`).
- Disabled **KSM** at runtime (`echo 0 > /sys/kernel/mm/ksm/run`) so `ksmd` doesn't waste dual-core Cortex-A7 CPU alongside the active 256 MB ZRAM swap.
- Tuned `swappiness=90`, `page-cluster=0`, LMK `minfree=3072,4608,6144,9216,12288,16384`.
- Capped HWUI caches (`ro.hwui.texture_cache_size=16`, `layer_cache_size=8`, `r_buffer_cache_size=4`, `path_cache_size=4`, `gradient_cache_size=0.5`, `drop_shadow_cache_size=2`), `ro.sys.fw.bg_apps_limit=4`, and ART `dex2oat` (`space`, 1 thread / 2 boot threads).
- Disabled verbose QCRIL/IMS debug logging (`persist.radio.adb_log_on=0`, `persist.ims.enableADBLogs=0`, `persist.ims.enableDebugLogs=0`) and stopped spamming `tftp_server`.
- Disabled animations (`0.0`), swipe lockscreen (`lockscreen.disabled=1`), and unused LineageOS/AOSP bloat apps (`AudioFX`, `PicoTts`, `BluetoothMidiService`, `Development`, `HTMLViewer`, `PacProcessor`, `WallpaperPicker`, `WallpaperCropper`, `ManagedProvisioning`, `OneTimeInitializer`, `CallLogBackup`, `SharedStorageBackup`, `BackupRestoreConfirmation`, `BasicDreams`, `CMUpdater`, `CMBugReport`, `CMStats`, `LockClock`, `PrintSpooler`, `LiveWallpapers*`, etc.).

### 4. Cellular, Dual SIM, 4G LTE & VoLTE
- Added missing stock blobs: `pm-service`, `librmnetctl.so`, `/system/etc/data/{dsi_config.xml,netmgr_config.xml,qmi_config.xml}`, and stock `rild` (fixes `qmuxd` `smd_pkt_open` timeout and `netmgrd` startup).
- Built native LineageOS `libxml2.so` (`PRODUCT_PACKAGES += libxml2`, fixing ICU 56 symbol mismatch in `libril-qc-qmi-1.so`).
- Patched `hardware/ril` (`patches/hardware_ril.patch`) so LineageOS `libril.so` accepts **RIL v12** while keeping Android's `radio` peer-credential check (stock KaiOS `libril.so` rejected `radio` because KaiOS `b2g` runs as `root`).
- Patched `packages/services/Telephony` (`patches/packages_services_Telephony.patch`) with `LOCAL_PROGUARD_ENABLED := disabled` (fixes `ClassNotFoundException: com.android.phone.PhoneApp`).
- Enabled Dual SIM DSDS: `persist.radio.multisim.config=dsds`, `rild.libargs=-d /dev/smd0` (critical — without `/dev/smd0`, `getopt` swallowed `-c 2` and both `rild` instances collided on `RIL[0]`), and `start ril-daemon2` in `init.qcom.post_boot.sh`.
- Enabled **VoLTE**: added platform-signed 32-bit ARM Marshmallow `org.codeaurora.ims` (`ims.apk`) + `libimscamera_jni.so` + `libimsmedia_jni.so` (from `cm-13.0` `athene`), `start ims_rtp_daemon`, `persist.ims.disabled=0`, `persist.dbg.ims_volte_enable=1`, `persist.dbg.volte_avail_ovr=1`, `persist.radio.VOLTE_ENABLE=1`, `persist.radio.apm_sim_not_pwdn=1`.

### 5. Wi-Fi, Camera, Audio, Charging & Dialer
- **Charging:** Added stock `/system/bin/vm_bms` (fixes 0% battery & USB plug-in shutdown).
- **Wi-Fi:** Added stock `pronto_wlan.ko`, cleaned KaiOS carrier EAP blocks out of `wpa_supplicant.conf` & `wpa_supplicant_overlay.conf`, and triggered `/dev/wcnss_wlan` + `insmod pronto_wlan.ko` in `init.qcom.post_boot.sh`.
- **Camera:** Added stock `libmmcamera_interface.so`, `libmmjpeg_interface.so`, `libqomx_core.so`.
- **Audio:** Added stock `libaudioroute.so` and disabled crashing `libExtendedExtractor.so`.
- **Stock Dialer:** Added hardware keypad dialing (`patches/packages_apps_Dialer.patch`) and removed AOSP's self-referencing `ic_message_24dp.xml` that crashed `Dialer` on `ldpi` screens (`patches/packages_apps_ContactsCommon.patch`).

---

## Source Patches (`patches/`)
Apply all 9 patches from the root of a LineageOS 13.0 (`cm-13.0`) tree:
```bash
git -C bootable/recovery apply device/nokia/argon/patches/bootable_recovery.patch
git -C build apply device/nokia/argon/patches/build.patch
git -C frameworks/base apply device/nokia/argon/patches/frameworks_base.patch
git -C frameworks/native apply device/nokia/argon/patches/frameworks_native.patch
git -C hardware/qcom/display-caf/msm8916 apply device/nokia/argon/patches/hardware_qcom_display-caf_msm8916.patch
git -C hardware/ril apply device/nokia/argon/patches/hardware_ril.patch
git -C packages/services/Telephony apply device/nokia/argon/patches/packages_services_Telephony.patch
git -C packages/apps/Dialer apply device/nokia/argon/patches/packages_apps_Dialer.patch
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

## Building
1. Place this repository at `device/nokia/argon/`.
2. Extract proprietary blobs from stock `TA-1048` v17.00.17.01 `system.img` into `vendor/nokia/argon/` using `extract_ta1048_blobs.py` and the updated `argon-vendor-blobs.mk` (plus platform-signed 32-bit ARM Marshmallow `ims.apk`, `libimscamera_jni.so`, and `libimsmedia_jni.so`).
3. Install ARM kernel UAPI headers from `kaios-dev/Nokia_8110_4G_OSS` into `out/target/product/argon/obj/KERNEL_OBJ/usr`.
4. Build in an Ubuntu 18.04 (`linux/amd64`) container with OpenJDK 8 (`JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64`), Python 2.7, and `gcc 7.5` (works on Apple Silicon macOS via Lima + Rosetta 2 + `qemu-i386-static` on an `ext4` virtual disk):
```bash
export ANDROID_COMPILE_WITH_JACK=false
export EXPERIMENTAL_USE_JAVA8=true
source build/envsetup.sh
lunch cm_argon-userdebug
make -j4 bootimage recoveryimage systemimage
```

## Flashing (Qualcomm EDL)
Convert sparse `system.img` to raw (`simg2img system.img system_raw.img`) and flash with [`andybalholm/edl`](https://github.com/andybalholm/edl) + the Nokia 8110 4G Firehose loader (`8110.mbn`):
```bash
edl --loader 8110.mbn w boot boot.img
edl --loader 8110.mbn w recovery recovery.img
edl --loader 8110.mbn w system system_raw.img
edl --loader 8110.mbn reset
```
