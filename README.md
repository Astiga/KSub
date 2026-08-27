# KSub

A generic, white-label-capable Subsonic client built with Kotlin Multiplatform and Compose
Multiplatform. KSub is the base: it ships neutral defaults and carries no brand identity. An overlay
repository depends on `fm.ksub:shared` and re-applies branding through a Koin-inserted
`BrandConfig`.

## Platforms

- Android
- iOS

## Build

The Android build needs an SDK location. `local.properties` is not tracked, so either set
`ANDROID_HOME` to your SDK path or write `sdk.dir` into `local.properties` yourself.

```
export ANDROID_HOME=/path/to/android-sdk
./gradlew :androidApp:assembleDebug
```

## Architecture

- `shared/` — KMP library: UI (Compose Multiplatform), domain, network, DI, theme.
- `androidApp/` — runnable Android app.
- `iosApp/` — runnable iOS app, links `shared.framework`.

### Customisation

An overlay repository should include KSub as a Gradle included build and depends on the
`fm.ksub:shared` coordinate, which Gradle substitutes for this project. It should supply its own
`BrandConfig` implementation and bind it in place of the default when it starts Koin.

## Technologies

- Kotlin Multiplatform
- Compose Multiplatform
- Koin (dependency injection)
- Decompose (navigation)
- Ktor (networking)
- Media3 (Android playback)

## Acknowledgements

KSub is a derivative of [MusicApp-KMP](https://github.com/SEAbdulbasit/MusicApp-KMP) by Abdul Basit.
KSub itself is MIT-licensed; see `LICENSE`. Third-party attribution, including the upstream MIT
notice, is in `NOTICE`.
