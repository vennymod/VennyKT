# VennyKT

**VennyKT** is a modern Material 3 Expressive Android kernel tweaking and hardware monitoring app.

It builds on the long lineage of open-source Android kernel managers:
- **hKtweaks (upstream fork)** by [ExtremeXT](https://github.com/ExtremeXT/hKtweaks)
- **hKtweaks (original)** by [corsicanu](https://github.com/corsicanu/hKtweaks)
- **MTweaks** by [MoroGoku](https://github.com/morogoku/MTweaks-KernelAdiutorMOD)
- **Kernel Adiutor** by [Willi Ye](https://github.com/Grarak/KernelAdiutor)

## Features

- **Material 3 Expressive UI & Theming** — Light, Dark, and AMOLED black modes, Material You Dynamic Color alongside curated palettes (Indigo, Teal, Violet, Rose, Emerald), elastic page transitions, and switchable Top tabs or Navigation drawer layouts.
- **Hardware Monitoring** — Live CPU frequency and state usage, memory & SWAP status, battery stats, device/kernel info, and input diagnostics.
- **Kernel Tuning** — CPU frequencies, governors, hotplug, and voltages; GPU control (Exynos Mali & Adreno); bus voltages (MIF/INT/DISP/CAM); I/O schedulers, Virtual Memory/ZSwap, LMK, thermal, wakelocks (including Boeffla), KSM, entropy, screen, LED, sound, wake gestures, and Spectrum profiles.
- **Fast Root Architecture** — Powered by `libsu` (`Shell` + `RootService` `FileSystemManager`) for direct root Binder file I/O, dynamic sysfs detection, and cached startup loading.
- **Power Tools** — Apply on Boot with automatic UI refresh, Profiles (with M3E home-screen widget and Quick Settings tile), Custom Controls, `build.prop` editor, `init.d` manager, kernel backup, and Recovery actions (TWRP default).
- **Modern & Hardened** — Built for Android 10–15 (API 29–35), salted PBKDF2-HMAC-SHA256 app lock with biometric unlock, shell argument quoting, and isolated temp root scripts.

## Credits

### Original Authors
* ExtremeXT — upstream fork of [hKtweaks](https://github.com/ExtremeXT/hKtweaks)
* corsicanu — original author of [hKtweaks](https://github.com/corsicanu/hKtweaks)
* MoroGoku — author of [MTweaks](https://github.com/morogoku/MTweaks-KernelAdiutorMOD)
* Willi Ye — author of [Kernel Adiutor](https://github.com/Grarak/KernelAdiutor)

### Libraries Used
* Google: [AndroidX](https://developer.android.com/jetpack/androidx) (Core, AppCompat, DynamicAnimation, Preference, ViewPager2)
* Google: [Material Components for Android](https://github.com/material-components/material-components-android) (`1.14.0` Material 3 Expressive)
* topjohnwu: [libsu](https://github.com/topjohnwu/libsu) (`core`, `service`, `nio`)
* Javier Santos: [AppUpdater](https://github.com/javiersantos/AppUpdater)

### Code Contributions
* **Andrei F.** — [RootUtils](https://github.com/Grarak/KernelAdiutor/blob/master/app/src/main/java/com/grarak/kerneladiutor/utils/root/RootUtils.java)
* **apbaxel** — sysfs interface paths from [UKM-Project](https://github.com/apbaxel/UKM)
* **Brandon Valosek** — [CpuSpyApp](https://github.com/Grarak/KernelAdiutor/blob/master/app/src/main/java/com/bvalosek/cpuspy/CpuSpyApp.java), [CpuStateMonitor](https://github.com/Grarak/KernelAdiutor/blob/master/app/src/main/java/com/bvalosek/cpuspy/CpuStateMonitor.java), and [OverallFragment](https://github.com/Grarak/KernelAdiutor/blob/master/app/src/main/java/com/grarak/kerneladiutor/fragments/statistics/OverallFragment.java)

## License

    Copyright (C) 2015-2016 Willi Ye <williye97@gmail.com>
    Copyright (C) 2017 morogoku <morogoku@hotmail.com>
    Copyright (C) 2019-2020 corsicanu <corsicanu22@gmail.com>
    Copyright (C) 2024 ExtremeXT <75576145+ExtremeXT@users.noreply.github.com>
    Copyright (C) 2027 lavenly <135024283+lavenly@users.noreply.github.com>

    VennyKT is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    VennyKT is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with VennyKT.  If not, see <http://www.gnu.org/licenses/>.
