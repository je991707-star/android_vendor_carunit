LOCAL_PATH := $(call my-dir)

# Car-unit home screen. Replacing every stock launcher leaves it as the only HOME activity,
# so it is the default without a chooser; recents falls back to SystemUI's own overview.
include $(CLEAR_VARS)
LOCAL_PACKAGE_NAME := CarHome
LOCAL_SRC_FILES := $(call all-java-files-under, src)
LOCAL_RESOURCE_DIR := $(LOCAL_PATH)/res
LOCAL_SDK_VERSION := current
LOCAL_PROGUARD_ENABLED := disabled
LOCAL_OVERRIDES_PACKAGES := \
    Home Launcher2 Launcher3 Launcher3Go Launcher3QuickStep Launcher3QuickStepGo \
    Trebuchet TrebuchetGo TrebuchetQuickStep TrebuchetQuickStepGo
include $(BUILD_PACKAGE)
