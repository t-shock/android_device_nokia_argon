LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := $(call all-java-files-under, src)
LOCAL_PACKAGE_NAME := NokiaGuide
LOCAL_CERTIFICATE := testkey
LOCAL_PROGUARD_ENABLED := disabled

# Exclude unused 512 MB RAM bloatware & AudioFX (triggers mediaserver createEffect_l crash)
# Note: DeskClock and Jelly browser are intentionally kept.
LOCAL_OVERRIDES_PACKAGES := \
    AudioFX \
    BackupRestoreConfirmation \
    BasicDreams \
    BluetoothMidiService \
    BookmarkProvider \
    CMBugReport \
    CMStats \
    CMUpdater \
    Calendar \
    CalendarProvider \
    CallLogBackup \
    CtsShimPrebuilt \
    CtsShimPrivPrebuilt \
    Development \
    EasterEgg \
    Email \
    EmergencyInfo \
    Exchange2 \
    Galaxy4 \
    HTMLViewer \
    HoloSpiralWallpaper \
    LatinIME \
    LiveWallpapers \
    LiveWallpapersPicker \
    LockClock \
    ManagedProvisioning \
    MtpDocumentsProvider \
    NoiseField \
    OneTimeInitializer \
    PacProcessor \
    PhaseBeam \
    PhotoTable \
    PicoTts \
    PrintRecommendationService \
    PrintSpooler \
    SharedStorageBackup \
    StorageManager \
    Terminal \
    Trebuchet \
    Updater \
    WallpaperBackup \
    WallpaperCropper \
    WallpaperPicker \
    WeatherManagerService \
    WeatherProvider

include $(BUILD_PACKAGE)
