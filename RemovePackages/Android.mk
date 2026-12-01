LOCAL_PATH := $(call my-dir)

# Drops apps a CarPlay screen never uses. Kept on purpose: LineageSetupWizard (provisioning),
# PrintSpooler and the telephony helpers (MmsService, WAPPushManager, SimAppDialog), which the
# framework binds to directly, and ContactsProvider: Bluetooth PBAP and LatinIME register content
# observers on com.android.contacts, which throw SecurityException once the provider is gone
# (Bluetooth crash-loops). SecureElement (persistent) and ManagedProvisioning were resident for
# nothing on a Wi-Fi-only car unit; BlockedNumberProvider only serves telephony.
include $(CLEAR_VARS)
LOCAL_MODULE := RemovePackages
LOCAL_MODULE_CLASS := APPS
LOCAL_MODULE_TAGS := optional
LOCAL_OVERRIDES_PACKAGES := \
    AudioFX Backgrounds BackupRestoreConfirmation BasicDreams BlockedNumberProvider BookmarkProvider \
    BuiltInPrintService Calendar CalendarProvider CompanionDeviceManager Contacts \
    CtsShimPrebuilt CtsShimPrivPrebuilt DeskClock Development \
    DisplayCutoutEmulationCornerOverlay DisplayCutoutEmulationDoubleOverlay \
    DisplayCutoutEmulationTallOverlay DownloadProviderUi EasterEgg Eleven Email \
    ExactCalculator Exchange2 Gallery2 HTMLViewer Jelly LiveWallpapersPicker LockClock \
    ManagedProvisioning OneTimeInitializer PhotoTable PrintRecommendationService Profiles \
    SecureElement SharedStorageBackup \
    Snap StatementService StorageManager Traceur Updater WallpaperBackup WallpaperCropper \
    WeatherProvider
LOCAL_UNINSTALLABLE_MODULE := true
LOCAL_CERTIFICATE := PRESIGNED
LOCAL_SRC_FILES := /dev/null
include $(BUILD_PREBUILT)
