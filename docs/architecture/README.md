# ⚙️ Android Architecture & Technology Stack

본 문서는 `android_core_dev` 및 `android_ui_dev`가 공유하는 안드로이드 기술 스택 및 아키텍처 원칙입니다.

---

## 1. 아키텍처 개요 (Modern Android Architecture)

```
┌────────────────────────────────────────────────────────┐
│ UI Layer (android_ui_dev)                              │
│  - Jetpack Compose UI (Screens, Components)            │
│  - UI State & Events                                   │
│  - ViewModels                                          │
└───────────────────────────▲────────────────────────────┘
                            │
┌───────────────────────────┴────────────────────────────┐
│ Domain Layer (android_core_dev)                        │
│  - Use Cases / Interactors                             │
│  - Business Models                                     │
│  - Repository Interfaces                               │
└───────────────────────────▲────────────────────────────┘
                            │
┌───────────────────────────┴────────────────────────────┐
│ Data Layer (android_core_dev)                          │
│  - Repository Implementations                          │
│  - Local Data Source (Room DB, DataStore)              │
│  - Remote Data Source (Retrofit / Ktor Client)         │
└────────────────────────────────────────────────────────┘
```

---

## 2. 권장 기술 스택 (Tech Stack)

| 구분 | 추천 라이브러리 / 기술 |
| :--- | :--- |
| **언어 (Language)** | Kotlin (최신 안정 버전) |
| **UI 프레임워크** | Jetpack Compose + Material 3 |
| **비동기 / 리액티브** | Kotlin Coroutines + Flow (StateFlow, SharedFlow) |
| **의존성 주입 (DI)** | Dagger Hilt (또는 Koin) |
| **로컬 스토리지** | Room Database, Jetpack DataStore |
| **네트워크 통신** | Retrofit 2 + OkHttp 3 / Ktor |
| **직렬화** | Kotlinx Serialization |
| **내비게이션** | Navigation Compose (Type-Safe Navigation) |
| **빌드 도구** | Gradle Kotlin DSL + Version Catalogs (`libs.versions.toml`) |
