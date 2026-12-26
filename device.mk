LOCAL_PATH := device/nokia/argon

# Inherit proprietary vendor blobs extracted from TA-1048 v17.00.17.01
$(call inherit-product-if-exists, vendor/nokia/argon/argon-vendor.mk)

# Low-RAM 512MB Dalvik/ART config
$(call inherit-product, frameworks/native/build/phone-hdpi-512-dalvik-heap.mk)

# Overlays (240x320 non-touch keypad UI)
DEVICE_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay

# Screen density (ldpi for 240x320)
PRODUCT_AAPT_CONFIG := normal ldpi mdpi
PRODUCT_AAPT_PREF_CONFIG := ldpi

# Rootdir (stock TA-1048 Qualcomm init scripts & fstab)
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/rootdir/etc/fstab.qcom:root/fstab.qcom \
    $(LOCAL_PATH)/rootdir/etc/ueventd.qcom.rc:root/ueventd.qcom.rc \
    $(LOCAL_PATH)/rootdir/etc/init.qcom.rc:root/init.qcom.rc \
    $(LOCAL_PATH)/rootdir/etc/init.emmc.true.rc:root/init.emmc.true.rc \
    $(LOCAL_PATH)/rootdir/etc/init.qcom.factory.rc:root/init.qcom.factory.rc \
    $(LOCAL_PATH)/rootdir/etc/init.target.rc:root/init.target.rc \
    $(LOCAL_PATH)/rootdir/etc/init.qcom.usb.rc:root/init.qcom.usb.rc \
    $(LOCAL_PATH)/rootdir/etc/init.qcom.sh:root/init.qcom.sh \
    $(LOCAL_PATH)/rootdir/etc/init.qcom.early_boot.sh:root/init.qcom.early_boot.sh \
    $(LOCAL_PATH)/rootdir/etc/init.qcom.class_core.sh:root/init.qcom.class_core.sh \
    $(LOCAL_PATH)/rootdir/etc/init.class_main.sh:root/init.class_main.sh \
    $(LOCAL_PATH)/rootdir/etc/init.mdm.sh:root/init.mdm.sh \
    $(LOCAL_PATH)/rootdir/etc/init.qcom.usb.sh:root/init.qcom.usb.sh \
    $(LOCAL_PATH)/rootdir/etc/init.qcom.bms.sh:root/init.qcom.bms.sh \
    $(LOCAL_PATH)/rootdir/etc/init.qcom.syspart_fixup.sh:root/init.qcom.syspart_fixup.sh \
    $(LOCAL_PATH)/configs/egl.cfg:system/lib/egl/egl.cfg \
    $(LOCAL_PATH)/keylayout/matrix_keypad.kl:system/usr/keylayout/matrix_keypad.kl \
    $(LOCAL_PATH)/keylayout/gpio-keys.kl:system/usr/keylayout/gpio-keys.kl \
    $(LOCAL_PATH)/keylayout/qpnp_pon.kl:system/usr/keylayout/qpnp_pon.kl

# Permissions
PRODUCT_COPY_FILES += \
    frameworks/native/data/etc/android.hardware.telephony.gsm.xml:system/etc/permissions/android.hardware.telephony.gsm.xml \
    frameworks/native/data/etc/android.hardware.wifi.xml:system/etc/permissions/android.hardware.wifi.xml \
    frameworks/native/data/etc/android.hardware.wifi.direct.xml:system/etc/permissions/android.hardware.wifi.direct.xml \
    frameworks/native/data/etc/android.hardware.bluetooth.xml:system/etc/permissions/android.hardware.bluetooth.xml \
    frameworks/native/data/etc/android.hardware.bluetooth_le.xml:system/etc/permissions/android.hardware.bluetooth_le.xml \
    frameworks/native/data/etc/android.hardware.location.gps.xml:system/etc/permissions/android.hardware.location.gps.xml \
    frameworks/native/data/etc/android.hardware.camera.flash-autofocus.xml:system/etc/permissions/android.hardware.camera.flash-autofocus.xml \
    frameworks/native/data/etc/android.hardware.usb.accessory.xml:system/etc/permissions/android.hardware.usb.accessory.xml \
    frameworks/native/data/etc/android.hardware.audio.low_latency.xml:system/etc/permissions/android.hardware.audio.low_latency.xml

# Audio & Media packages
PRODUCT_PACKAGES += \
    libtinyalsa \
    libtinycompress \
    libtinyxml \
    tinymix \
    wpa_supplicant \
    hostapd \
    libnetcmdiface \
    rild

# System properties
PRODUCT_PROPERTY_OVERRIDES += \
    ro.config.low_ram=true \
    qemu.hw.mainkeys=1 \
    persist.sys.usb.config=adb \
    ro.adb.secure=0 \
    ro.secure=0 \
    ro.debuggable=1 \
    rild.libpath=/system/vendor/lib/libril-qc-qmi-1.so \
    ro.telephony.default_network=9 \
    debug.sf.hw=1 \
    debug.egl.hw=1 \
    debug.composition.type=gpu \
    ro.opengles.version=196608 \
    persist.data.netmgrd.qos.enable=true \
    ro.use_data_netmgrd=true \
    persist.timed.enable=true \
    persist.fuse_sdcard=true \
    keyguard.no_require_sim=true \
    ro.com.android.dataroaming=false

# Verified bringup additions (Display HALs, libxml2, Mouse cursor, Controls guide, Wi-Fi/post-boot)
PRODUCT_PACKAGES += \
    libxml2 \
    nokia_mouse \
    NokiaGuide \
    NokiaDialer \
    NokiaLauncher \
    TraditionalT9 \
    ims \
    hwcomposer.msm8909 \
    gralloc.msm8909 \
    copybit.msm8909 \
    libqdutils \
    libqdMetaData \
    liboverlay \
    libmemalloc \
    libqservice

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/configs/wpa_supplicant.conf:system/etc/wifi/wpa_supplicant.conf \
    $(LOCAL_PATH)/configs/wpa_supplicant_overlay.conf:system/etc/wifi/wpa_supplicant_overlay.conf \
    $(LOCAL_PATH)/configs/init.qcom.post_boot.sh:system/etc/init.qcom.post_boot.sh \
    $(call find-copy-subdir-files,*,$(LOCAL_PATH)/configs/cacerts,system/etc/security/cacerts)

# Dual SIM (DSDS), Concurrent Data, and VoLTE (IMS) properties
PRODUCT_PROPERTY_OVERRIDES += \
    persist.radio.multisim.config=dsds \
    persist.data.mode=concurrent \
    persist.ims.disabled=0 \
    persist.dbg.ims_volte_enable=1 \
    persist.dbg.volte_avail_ovr=1 \
    persist.radio.VOLTE_ENABLE=1 \
    persist.radio.apm_sim_not_pwdn=1 \
    persist.radio.apm_mdm_not_pwdn=1

# Low-RAM 512MB Optimizations (HWUI, dex2oat, bg_apps_limit)
PRODUCT_PROPERTY_OVERRIDES += \
    dalvik.vm.dex2oat-filter=interpret-only \
    dalvik.vm.image-dex2oat-filter=speed \
    dalvik.vm.dex2oat-threads=1 \
    dalvik.vm.boot-dex2oat-threads=2 \
    ro.sys.fw.bg_apps_limit=2 \
    ro.hwui.texture_cache_size=16 \
    ro.hwui.layer_cache_size=8 \
    ro.hwui.r_buffer_cache_size=4 \
    ro.hwui.path_cache_size=4 \
    ro.hwui.gradient_cache_size=0.5 \
    ro.hwui.drop_shadow_cache_size=2 \
    ro.hwui.text_small_cache_width=1024 \
    ro.hwui.text_small_cache_height=512 \
    ro.hwui.text_large_cache_width=2048 \
    ro.hwui.text_large_cache_height=1024 \
    persist.sys.strictmode.disable=true \
    profiler.force_disable_err_rpt=1 \
    profiler.force_disable_ulog=1

# Disable verbose QCRIL/IMS debug logging
PRODUCT_PROPERTY_OVERRIDES += \
    persist.radio.adb_log_on=0 \
    persist.ims.enableADBLogs=0 \
    persist.ims.enableDebugLogs=0

# Root ADB in boot.img /default.prop
PRODUCT_DEFAULT_PROPERTY_OVERRIDES += \
    ro.adb.secure=0 \
    ro.secure=0 \
    persist.sys.usb.config=adb
