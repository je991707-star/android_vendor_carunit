# Car-unit build: DiPlay CarPlay screen with a trimmed app set.
PRODUCT_PACKAGES += \
    CarHome \
    DiPlaySetup \
    RemovePackages

PRODUCT_COPY_FILES += \
    device/samsung/gtelwifi/carunit/init.carunit.rc:$(TARGET_COPY_OUT_SYSTEM)/etc/init/init.carunit.rc

DEVICE_PACKAGE_OVERLAYS += device/samsung/gtelwifi/carunit/overlay

# Power HAL pins 4 cores and max CPU/GPU floors while the screen is on.
PRODUCT_PROPERTY_OVERRIDES += \
    ro.vendor.power.carunit=true

# PhoneWindowManager keeps the default display landscape regardless of app requests.
PRODUCT_PROPERTY_OVERRIDES += \
    ro.carunit.force_landscape=true

# Landscape boot animation (see bootanimation/); recursive so the out path resolves after config.
TARGET_BOOTANIMATION = $(TARGET_OUT_INTERMEDIATES)/CARUNIT_BOOTANIMATION/bootanimation.zip
