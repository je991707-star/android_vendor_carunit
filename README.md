# android_vendor_carunit

把 Samsung Galaxy Tab E 9.6 Wi-Fi（SM-T560，代號 `gtelwifi`）改裝成無線 CarPlay 車機的 LineageOS 16.0（Android 9）附加層。

它不是獨立的 ROM：要放進 LineageOS 16.0 原始碼樹的 `vendor/carunit`，和裝置樹 [`device/samsung/gtelwifi`](https://github.com/gtel3g/android_device_samsung_gtelwifi) 一起編譯。完整的建置流程（原始碼同步、容器環境、裝置端修改）在 [je991707-star/aosp-go-sm-t560](https://github.com/je991707-star/aosp-go-sm-t560)。

## 內容

| 路徑 | 說明 |
|---|---|
| `carunit.mk` | 產品設定進入點：加入下列套件、overlay、`init.carunit.rc`、橫向開機動畫，以及 ART／heap／SurfaceFlinger 等系統屬性 |
| `CarHome/` | 車機主畫面（唯一的 HOME）與內建雙欄車機設定頁，platform 簽章的 priv-app |
| `DiPlaySetup/` | 確認 DiPlay（`com.shihab.diplay`）的官方簽章後授予權限，並加入省電白名單 |
| `RemovePackages/` | 以 `LOCAL_OVERRIDES_PACKAGES` 移除車機用不到的系統 App |
| `bootanimation/` | 由 Lineage 開機動畫產生橫向版本 |
| `overlay/` | framework、SystemUI、Settings、DocumentsUI 等的車機深色風格與行為覆寫 |
| `init.carunit.rc` | IRQ 分核、wlan0 RPS、網路與 I/O 調校 |
| `auto-patches/` | `envsetup.sh` 時自動套用到原始碼樹的修改（目前是 `frameworks/base` 的強制橫向） |
| `patches/` | 其他子倉庫的車機修改，以 `git format-patch` 匯出：`device/samsung/scx35-common`、`kernel/samsung/gtel3g`、`hardware/sprd`、`packages/apps/Settings` |

## 使用方式

1. 在 `.repo/local_manifests/` 加入：

   ```xml
   <project path="vendor/carunit" name="je991707-star/android_vendor_carunit" remote="github" revision="main" />
   ```

   然後 `repo sync vendor/carunit`。

2. 在各子倉庫套用 `patches/`（`patches/<子倉庫路徑>/` 對應原始碼樹中的同名路徑）：

   ```bash
   cd device/samsung/scx35-common && repo start carunit . && git am ../../../vendor/carunit/patches/device/samsung/scx35-common/*.patch
   ```

   `kernel/samsung/gtel3g`、`hardware/sprd`、`packages/apps/Settings` 依此類推。

3. `source build/envsetup.sh`（會自動套用 `auto-patches/`），`lunch lineage_gtelwifi-userdebug`，`make bacon`。

裝置樹的 `lineage_gtelwifi.mk` 以 `inherit-product-if-exists` 繼承 `vendor/carunit/carunit.mk`（這一行在 aosp-go-sm-t560 的 `patches/device/samsung/gtelwifi/` 裡）。沒有這個倉庫時，編出來的是一般平板版。
