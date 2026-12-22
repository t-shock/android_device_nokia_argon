LOCAL_PATH := $(call my-dir)

ifeq ($(TARGET_DEVICE),argon)
include $(call all-makefiles-under,$(LOCAL_PATH))
endif

ifeq ($(TARGET_DEVICE),argon)
WCNSS_DIR := $(TARGET_OUT_ETC)/firmware/wlan/prima
$(shell mkdir -p $(WCNSS_DIR))
$(shell ln -sf /persist/WCNSS_qcom_wlan_nv.bin $(WCNSS_DIR)/WCNSS_qcom_wlan_nv.bin)
$(shell ln -sf /persist/WCNSS_wlan_dictionary.dat $(WCNSS_DIR)/WCNSS_wlan_dictionary.dat)
$(shell ln -sf /system/etc/wifi/WCNSS_qcom_cfg.ini $(WCNSS_DIR)/WCNSS_qcom_cfg.ini)
$(shell mkdir -p $(TARGET_OUT)/lib/modules)
$(shell ln -sf /system/lib/modules/pronto/pronto_wlan.ko $(TARGET_OUT)/lib/modules/wlan.ko)
endif
