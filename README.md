# WaveTracer

WaveTracer is an Android root app for controlled Wi-Fi lab auditing on NetHunter-style devices. It manages local capture state, parses PMKID/handshake exports, scans nearby WPS-capable networks with `iw`, and includes an Android arm64 Reaver build with Pixie Dust support for single-target, explicitly authorized testing.

Use this only on networks you own or have permission to assess.

## Features

- NetHunter chroot capture launcher for `hcxdumptool`.
- Persistent hash hub at `/wavetracer/hashes.potfile`.
- Capture exports organized by ESSID plus an `ALL` export bundle.
- Local WPS scanning through Android root with `iw dev <iface> scan`.
- Official IEEE OUI CSV bundled for vendor lookup.
- Integrated arm64 Reaver `v1.6.6-android-pixie` binary.
- Manual Pixie Dust test from a selected WPS network.
- No bulk Pixie/all-network attack automation.

## Android App

- Package: `com.wavetracer.app`
- App label: `WaveTracer`
- Current APK version: `1.21`
- Default capture interface: `wlan2`
- Default WPS interface: `wlan0`

## Build

Requirements on the Windows build host:

- Android SDK platform 35
- Android build-tools 35.0.0
- Java/JDK with `javac`
- `adb` available on `PATH`

Build and install to a selected ADB device:

```powershell
$env:ADB_SERIAL = "192.168.1.138:40345"
.\build-install.ps1
```

The signed debug APK is written to:

```text
build/WaveTracer.apk
```

## Reaver Asset

The app bundles `assets/reaver`, an Android arm64 build of `reaver-wps-fork-t6x` compiled with Pixie Dust support. The helper script is in:

```text
tools/build-reaver-pixie.ps1
```

On the tested S10, the binary uses Android system `libpcap.so` and is launched with:

```text
LD_LIBRARY_PATH=/system/lib64:/vendor/lib64:/system_ext/lib64
```

## Runtime Paths

Inside the Kali chroot:

```text
/wavetracer/tmp
/wavetracer/captures
/wavetracer/hashes.potfile
```

Inside Android app external files:

```text
Android/data/com.wavetracer.app/files/wavetracer
```

## Validation

Validated on a rooted Samsung S10 over ADB TCP:

- APK package/version: `com.wavetracer.app` `1.21`
- WPS scan: 25 total networks parsed, 13 WPS-visible after filter
- Non-WPS networks render with no `WPS NA` tag
- Reaver integrated check reports `Reaver v1.6.6-android-pixie`
- Manual Pixie action launches Reaver with `-K -N -S -v` and streams console output

## Legal

WaveTracer is for owned or explicitly authorized environments only. Running Wi-Fi capture or WPS testing against third-party networks without permission can be illegal and disruptive.

## Acknowledgments

WaveTracer is glad to collaborate with **[BizBot](http://bizbot.zvo.cn)**.

[**This project uses an AI-based automated promotion system**](http://bizbot.zvo.cn) to support outreach and project visibility.
