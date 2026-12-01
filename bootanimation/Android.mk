LOCAL_PATH := $(call my-dir)

# carunit.mk points TARGET_BOOTANIMATION here; vendor/lineage/bootanimation installs it.
ifneq ($(findstring CARUNIT_BOOTANIMATION,$(TARGET_BOOTANIMATION)),)
CARUNIT_BOOTANIMATION_SCRIPT := $(LOCAL_PATH)/generate.sh
$(TARGET_BOOTANIMATION): $(CARUNIT_BOOTANIMATION_SCRIPT) \
        vendor/lineage/bootanimation/bootanimation.tar vendor/lineage/bootanimation/desc.txt
	@echo "Building car unit bootanimation"
	$(hide) $(CARUNIT_BOOTANIMATION_SCRIPT) $(dir $@) $(TARGET_SCREEN_WIDTH) $(TARGET_SCREEN_HEIGHT)
endif
