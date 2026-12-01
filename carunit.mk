# Car-unit build: DiPlay CarPlay screen with a trimmed app set.
PRODUCT_PACKAGES += \
    CarHome \
    DiPlaySetup \
    RemovePackages

PRODUCT_COPY_FILES += \
    device/samsung/gtelwifi/carunit/init.carunit.rc:$(TARGET_COPY_OUT_SYSTEM)/etc/init/init.carunit.rc \
    device/samsung/gtelwifi/carunit/carunit_diplay_whitelist.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/sysconfig/carunit_diplay_whitelist.xml

DEVICE_PACKAGE_OVERLAYS += device/samsung/gtelwifi/carunit/overlay

# Power HAL pins 4 cores and max CPU/GPU floors while the screen is on.
PRODUCT_PROPERTY_OVERRIDES += \
    ro.vendor.power.carunit=true

# PhoneWindowManager keeps the default display landscape regardless of app requests.
PRODUCT_PROPERTY_OVERRIDES += \
    ro.carunit.force_landscape=true

# Landscape boot animation (see bootanimation/); recursive so the out path resolves after config.
TARGET_BOOTANIMATION = $(TARGET_OUT_INTERMEDIATES)/CARUNIT_BOOTANIMATION/bootanimation.zip

# DiPlay runs entirely in ART: compile installs fully ahead of time instead of
# speed-profile, and give its streaming buffers more heap before GC kicks in.
# Overrides scx35-common / tablet-7in-hdpi-1024-dalvik-heap.mk (first value wins).
PRODUCT_PROPERTY_OVERRIDES += \
    pm.dexopt.install=speed \
    pm.dexopt.bg-dexopt=speed \
    dalvik.vm.heapstartsize=16m \
    dalvik.vm.heapgrowthlimit=128m \
    dalvik.vm.heapminfree=2m \
    dalvik.vm.heapmaxfree=16m

# Latch decoder buffers whose fence has not signalled yet instead of dropping a vsync.
PRODUCT_PROPERTY_OVERRIDES += \
    debug.sf.latch_unsignaled=1
