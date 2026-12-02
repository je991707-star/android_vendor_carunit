#!/usr/bin/env bash
# Sourced by build/envsetup.sh (vendor/*/vendorsetup.sh, after device/*).

CARUNIT_PATH="${BASH_SOURCE[0]%/*}"

if [ -x "$CARUNIT_PATH/apply-patches.sh" ]; then
    "$CARUNIT_PATH/apply-patches.sh"
fi
