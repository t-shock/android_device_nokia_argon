# Inherit core Android + telephony base (init, adbd, zygote, surfaceflinger, SystemUI, Settings, Dialer)
$(call inherit-product, $(SRC_TARGET_DIR)/product/full_base_telephony.mk)

# Override 2016 vendor/cm apns-conf.xml with updated VoLTE IMS APNs (must precede common_mini_phone.mk)
PRODUCT_COPY_FILES += \
    device/nokia/argon/configs/apns-conf.xml:system/etc/apns-conf.xml

# Inherit common CM phone configuration (low-RAM friendly)
$(call inherit-product, vendor/cm/config/common_mini_phone.mk)

# Inherit device configuration
$(call inherit-product, device/nokia/argon/device.mk)

PRODUCT_DEVICE := argon
PRODUCT_NAME := lineage_argon
PRODUCT_BRAND := Nokia
PRODUCT_MODEL := Nokia 8110 4G
PRODUCT_MANUFACTURER := Nokia

PRODUCT_GMS_CLIENTID_BASE := android-hmd
