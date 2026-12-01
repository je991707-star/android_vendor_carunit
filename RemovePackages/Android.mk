LOCAL_PATH := $(call my-dir)

# Drops apps a CarPlay screen never uses. Kept on purpose: LineageSetupWizard (provisioning),
# PrintSpooler and the telephony helpers (MmsService, WAPPushManager, SimAppDialog), which the
# framework binds to directly.
include $(CLEAR_VARS)
LOCAL_MODULE := RemovePackages
LOCAL_MODULE_CLASS := APPS
LOCAL_MODULE_TAGS := optional
LOCAL_OVERRIDES_PACKAGES := \
    AudioFX Backgrounds BackupRestoreConfirmation BasicDreams BookmarkProvider \
    BuiltInPrintService Calendar CalendarProvider CompanionDeviceManager Contacts \
    CtsShimPrebuilt CtsShimPrivPrebuilt DeskClock Development \
    DisplayCutoutEmulationCornerOverlay DisplayCutoutEmulationDoubleOverlay \
    DisplayCutoutEmulationTallOverlay DownloadProviderUi EasterEgg Eleven Email \
    ExactCalculator Exchange2 Gallery2 HTMLViewer Jelly LiveWallpapersPicker LockClock \
    OneTimeInitializer PhotoTable PrintRecommendationService Profiles SharedStorageBackup \
    Snap StatementService StorageManager Traceur Updater WallpaperBackup WallpaperCropper \
    WeatherProvider
LOCAL_UNINSTALLABLE_MODULE := true
LOCAL_CERTIFICATE := PRESIGNED
LOCAL_SRC_FILES := /dev/null
include $(BUILD_PREBUILT)
