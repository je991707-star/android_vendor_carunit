LOCAL_PATH := $(call my-dir)

# Car-unit home screen. Replacing every stock launcher leaves it as the only HOME activity,
# so it is the default without a chooser; recents falls back to SystemUI's own overview.
# Platform-signed priv-app: the car settings page switches the hotspot (startTethering,
# TETHER_PRIVILEGED) and reads its SSID (getWifiApConfiguration, OVERRIDE_WIFI_CONFIG).
include $(CLEAR_VARS)
LOCAL_PACKAGE_NAME := CarHome
LOCAL_SRC_FILES := $(call all-java-files-under, src)
LOCAL_RESOURCE_DIR := $(LOCAL_PATH)/res
LOCAL_PRIVATE_PLATFORM_APIS := true
LOCAL_CERTIFICATE := platform
LOCAL_PRIVILEGED_MODULE := true
LOCAL_PROGUARD_ENABLED := disabled
LOCAL_REQUIRED_MODULES := privapp-permissions-carhome.xml
LOCAL_OVERRIDES_PACKAGES := \
    Home Launcher2 Launcher3 Launcher3Go Launcher3QuickStep Launcher3QuickStepGo \
    Trebuchet TrebuchetGo TrebuchetQuickStep TrebuchetQuickStepGo
include $(BUILD_PACKAGE)

include $(CLEAR_VARS)
LOCAL_MODULE := privapp-permissions-carhome.xml
LOCAL_MODULE_CLASS := ETC
LOCAL_MODULE_PATH := $(TARGET_OUT_ETC)/permissions
LOCAL_SRC_FILES := $(LOCAL_MODULE)
include $(BUILD_PREBUILT)
