LOCAL_PATH := $(call my-dir)

# Only for the SM-T560 (gtelwifi) car unit; other lunch targets in this tree skip these
# modules (CarHome overrides every launcher).
ifneq (,$(filter gtelwifi,$(TARGET_DEVICE)))
include $(call all-subdir-makefiles)
endif
