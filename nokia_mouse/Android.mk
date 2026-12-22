LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE := nokia_mouse
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := nokia_mouse.c
LOCAL_CFLAGS := -std=gnu99 -O2 -Wall -Wextra
include $(BUILD_EXECUTABLE)
