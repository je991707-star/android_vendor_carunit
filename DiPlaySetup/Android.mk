LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_PACKAGE_NAME := DiPlaySetup
LOCAL_SRC_FILES := $(call all-java-files-under, src)
# Platform signature grants GRANT_RUNTIME_PERMISSIONS / MANAGE_APP_OPS_MODES without a privapp whitelist.
LOCAL_CERTIFICATE := platform
LOCAL_PRIVATE_PLATFORM_APIS := true
LOCAL_PROGUARD_ENABLED := disabled
include $(BUILD_PACKAGE)
