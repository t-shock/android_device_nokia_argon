LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := $(call all-java-files-under, src)
LOCAL_PACKAGE_NAME := NokiaGuide
LOCAL_CERTIFICATE := testkey
LOCAL_PROGUARD_ENABLED := disabled

# Exclude unused 512 MB RAM bloatware & AudioFX (which triggers mediaserver createEffect_l crash)
LOCAL_OVERRIDES_PACKAGES := \
    AudioFX \
    BackupRestoreConfirmation \
    BasicDreams \
    BluetoothMidiService \
    CMBugReport \
    CMStats \
    CMUpdater \
    CallLogBackup \
    Development \
    Galaxy4 \
    HTMLViewer \
    HoloSpiralWallpaper \
    LiveWallpapers \
    LiveWallpapersPicker \
    LockClock \
    ManagedProvisioning \
    NoiseField \
    OneTimeInitializer \
    PacProcessor \
    PhaseBeam \
    PhotoTable \
    PicoTts \
    PrintSpooler \
    SharedStorageBackup \
    WallpaperCropper \
    WallpaperPicker

include $(BUILD_PACKAGE)
