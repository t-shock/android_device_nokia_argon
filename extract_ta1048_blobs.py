#!/usr/bin/env python3
import os
import re
import shutil
import subprocess
from pathlib import Path

SYS_ROOT = Path("/mnt/lima-android-build/stock-ta1048/system_mnt")
VENDOR_OUT = Path("/mnt/lima-android-build/staging/vendor/nokia/argon")
PROP_OUT = VENDOR_OUT / "proprietary"

# Standard AOSP/LineageOS 13.0 shared libraries built from source (do NOT overwrite with stock blobs)
AOSP_LIBS = {
    "libc.so", "libm.so", "libdl.so", "liblog.so", "libcutils.so", "libutils.so",
    "libbinder.so", "libhardware.so", "libhardware_legacy.so", "libui.so", "libgui.so",
    "libstdc++.so", "libc++.so", "libstlport.so", "libz.so", "libcrypto.so", "libssl.so",
    "libsqlite.so", "libmedia.so", "libmediandk.so", "libcamera_client.so",
    "libcamera_metadata.so", "libandroid.so", "libandroid_runtime.so", "libandroidfw.so",
    "libEGL.so", "libGLESv1_CM.so", "libGLESv2.so", "libGLESv3.so", "libETC1.so",
    "libexpat.so", "libsync.so", "libnetutils.so", "libselinux.so", "libtinyalsa.so",
    "libtinycompress.so", "libaudioutils.so", "libaudioroute.so", "libaudioresampler.so",
    "libeffects.so", "libpowermanager.so", "libpower.so", "libskia.so", "libicui18n.so",
    "libicuuc.so", "libjpeg.so", "libpng.so", "libvorbisidec.so", "libopus.so",
    "libsonivox.so", "libpixelflinger.so", "libsurfaceflinger.so", "libinput.so",
    "libinputflinger.so", "libbatteryservice.so", "libusbhost.so", "libnfc_ndef.so",
    "libprotobuf-cpp-lite.so", "libprotobuf-cpp-full.so", "libpcre.so", "libbase.so",
    "libbacktrace.so", "libunwind.so", "libnativehelper.so", "libart.so", "libxml2.so",
    "libstagefright.so", "libstagefright_foundation.so", "libstagefright_omx.so",
    "libstagefright_yuv.so", "libstagefright_amrnb_common.so", "libstagefright_avc_common.so",
    "libstagefright_enc_common.so", "libstagefright_http_support.so", "libstagefright_soft_aacdec.so",
    "libnbandroid.so", "libprocessgroup.so", "libmemtrack.so", "libcrypto_utils.so",
    "libkeystore_binder.so", "libsoftkeymasterdevice.so", "libkeymaster_messages.so",
    "libkeymaster1.so", "libgatekeeper.so", "libnetd_client.so", "libsysutils.so",
    "libnl.so", "libwpa_client.so", "libbt-vendor.so", "libril.so", "librilutils.so",
    "libreference-ril.so", "libsensorservice.so", "libnbaio.so", "libmediautils.so",
    "libaudioclient.so", "libcommon_time_client.so", "libdrmframework.so", "libicuuc.so",
    "libminikin.so", "libharfbuzz_ng.so", "libhwui.so", "libRScpp.so", "libRS.so",
    "libbcinfo.so", "libbcc.so", "libLLVM.so", "libblas.so", "libvulkan.so",
    "libnativewindow.so", "libvndksupport.so", "libhidlbase.so", "libhidltransport.so",
    "libext2_blkid.so", "libext2_com_err.so", "libext2_e2p.so", "libext2_profile.so",
    "libext2_quota.so", "libext2_uuid.so", "libext2fs.so", "libf2fs_sparseblock.so",
    "libsparse.so", "libsquashfs_utils.so", "libfec.so", "libverity.so", "libmincrypt.so",
    "libziparchive.so", "libmdnssd.so", "libpcap.so", "libcurl.so", "libprotobuf-c.so",
}

QCOM_BINS = [
    "adsprpcd", "btnvtool", "cnd", "hci_qcomm_init", "ims_rtp_daemon", "imsdatadaemon",
    "imsqmidaemon", "irsc_util", "loc_launcher", "lowi-server", "mm-qcamera-daemon",
    "netmgrd", "qcom-system-daemon", "qmuxd", "qseecomd", "rmt_storage",
    "subsystem_ramdump", "tftp_server", "time_daemon", "wcnss_service",
    "xtwifi-client", "xtwifi-inet-agent",
]

QCOM_HALS = [
    "audio.primary.msm8909.so", "camera.msm8909.so", "copybit.msm8909.so",
    "gps.default.so", "gralloc.msm8909.so", "hwcomposer.msm8909.so",
    "keystore.qcom.so", "lights.msm8909.so", "memtrack.msm8909.so",
    "power.qcom.so", "sensors.msm8909.so",
]

ETC_DIRS = ["etc/firmware", "etc/acdbdata", "etc/wifi", "etc/bluetooth"]
ETC_PATTERNS = [
    r"^init\.qcom\..*\.sh$",
    r"^init\.qti\..*\.sh$",
    r"^init\.crda\.sh$",
    r"^init\.ath3k\.bt\.sh$",
    r"^mixer_paths.*\.xml$",
    r"^audio_.*\.(xml|conf)$",
    r"^media_codecs.*\.xml$",
    r"^media_profiles.*\.xml$",
    r"^(gps|izat|sap|flp|xtwifi)\.conf$",
    r"^sec_config$",
    r"^thermal-engine.*\.conf$",
    r"^sound_trigger_mixer_paths\.xml$",
]

copied = set()

def copy_rel(rel_path: str):
    src = SYS_ROOT / rel_path
    if not src.is_file() or src.is_symlink():
        return
    if rel_path in copied:
        return
    dst = PROP_OUT / rel_path
    dst.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(src, dst)
    copied.add(rel_path)

def get_needed(elf_path: Path):
    try:
        out = subprocess.check_output(
            ["readelf", "-d", str(elf_path)],
            stderr=subprocess.DEVNULL,
            text=True,
        )
    except Exception:
        return []
    return re.findall(r"\(NEEDED\)\s+Shared library:\s+\[([^\]]+)\]", out)

def main():
    if VENDOR_OUT.exists():
        shutil.rmtree(VENDOR_OUT)
    PROP_OUT.mkdir(parents=True, exist_ok=True)

    # 1. /system/vendor (excluding KaiOS dictionaries and 112.wav)
    vendor_dir = SYS_ROOT / "vendor"
    for root, _, files in os.walk(vendor_dir):
        for fn in files:
            p = Path(root) / fn
            rel = p.relative_to(SYS_ROOT).as_posix()
            if rel.startswith("vendor/dict/") or rel == "vendor/112.wav":
                continue
            copy_rel(rel)

    # 2. /system/etc subdirs
    for d in ETC_DIRS:
        base = SYS_ROOT / d
        if not base.exists():
            continue
        for root, _, files in os.walk(base):
            for fn in files:
                p = Path(root) / fn
                copy_rel(p.relative_to(SYS_ROOT).as_posix())

    # 3. /system/etc individual configs
    etc_dir = SYS_ROOT / "etc"
    for p in etc_dir.iterdir():
        if p.is_file() and not p.is_symlink():
            if any(re.match(pat, p.name) for pat in ETC_PATTERNS):
                copy_rel(f"etc/{p.name}")

    # 4. /system/bin Qualcomm daemons
    for b in QCOM_BINS:
        copy_rel(f"bin/{b}")

    # 5. /system/lib/hw Qualcomm HALs
    for h in QCOM_HALS:
        copy_rel(f"lib/hw/{h}")

    # 6. Resolve transitive DT_NEEDED non-AOSP shared libraries from /system/lib and /system/vendor/lib
    queue = list(copied)
    seen_elf = set()
    while queue:
        rel = queue.pop()
        if rel in seen_elf:
            continue
        seen_elf.add(rel)
        p = PROP_OUT / rel
        if not (rel.startswith("bin/") or rel.startswith("vendor/bin/") or rel.endswith(".so")):
            continue
        for lib in get_needed(p):
            if lib in AOSP_LIBS:
                continue
            for prefix in ("lib/", "vendor/lib/"):
                cand = prefix + lib
                if (SYS_ROOT / cand).is_file() and cand not in copied:
                    copy_rel(cand)
                    queue.append(cand)
                    break

    # 7. Generate argon-vendor-blobs.mk and argon-vendor.mk
    rel_list = sorted(copied)
    blobs_mk = VENDOR_OUT / "argon-vendor-blobs.mk"
    with blobs_mk.open("w") as f:
        f.write("# Auto-generated proprietary blobs for Nokia 8110 4G (TA-1048 v17.00.17.01)\n")
        f.write("PRODUCT_COPY_FILES += \\\n")
        for i, rel in enumerate(rel_list):
            suffix = " \\" if i < len(rel_list) - 1 else ""
            f.write(f"    vendor/nokia/argon/proprietary/{rel}:system/{rel}{suffix}\n")

    vendor_mk = VENDOR_OUT / "argon-vendor.mk"
    vendor_mk.write_text(
        "# Copyright (C) Nokia 8110 4G (TA-1048) Android 6.0.1 bringup\n"
        "$(call inherit-product, vendor/nokia/argon/argon-vendor-blobs.mk)\n"
    )

    print(f"Extracted {len(rel_list)} proprietary files into {VENDOR_OUT}")

if __name__ == "__main__":
    main()
