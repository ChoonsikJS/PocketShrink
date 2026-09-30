# 🏛️ PocketShrink Clean Architecture & Core Design Guide

- **버전**: 1.0.0
- **작성자**: `android_core_dev` (안드로이드 코어/아키텍처 시니어 개발자)
- **대상 독자**: `android_ui_dev`, `ui_ux_designer`, `scrum_secretary`, 전체 엔지니어링 팀
- **최종 갱신일**: 2026-09-29

---

## 1. 아키텍처 개요 및 설계 철학

PocketShrink(SideSnap)는 **수만 장의 고화소 미디어 스캔, 60fps 틴더식 스와이프 제스처, 그리고 인폴더 무손실 ZIP 압축/복원**을 수행하는 고성능 오프라인 우선(Offline-First) 앱입니다.
복잡한 미디어 I/O, 백그라운드 압축 트랜잭션, 반응형 UI를 결합하기 위해 **Google 권장 Modern Android Architecture 가이드**와 **Clean Architecture 원칙**을 엄격히 준수합니다.

### 🌟 4대 핵심 아키텍처 원칙
1. **단방향 데이터 흐름 (Unidirectional Data Flow, UDF)**: UI는 이벤트를 발행하고 StateFlow를 통해 불변 `UiState`만을 관찰합니다.
2. **엄격한 관심사 분리 (Separation of Concerns)**: UI Layer는 안드로이드 뷰 렌더링에만 집중하고, 순수 비즈니스 로직은 Domain Layer의 UseCase로 캡슐화합니다.
3. **오프라인 우선 및 캐시 동기화 (Offline-First Single Source of Truth)**: 기기 로컬 데이터베이스(Room)와 MediaStore를 Repository가 통합 관리하여 UI에 일관된 상태를 제공합니다.
4. **결함 격리 및 안전한 예외 전파**: 모든 비동기 코루틴 작업은 sealed interface 형태의 `AppResult<T>`로 래핑되어 UI 크래시를 원천 방지합니다.

---

## 2. 계층별 구조 (Layer Architecture)

```mermaid
flowchart TD
    subgraph UI_Layer["Presentation Layer (Jetpack Compose + MVI)"]
        UI["Compose Screens<br>(SwipeCards, FolderView, ArchiveView)"]
        VM["MVI ViewModel<br>(UiState, UiEvent, UiSideEffect)"]
        UI -->|Event / Intent| VM
        VM -->|StateFlow / SharedFlow| UI
    end

    subgraph Domain_Layer["Domain Layer (Pure Kotlin)"]
        UC["UseCases<br>(ScanPhotosUseCase, CompressFolderUseCase, etc.)"]
        RepoIntf["Repository Interfaces<br>(PhotoRepository, ArchiveRepository)"]
        DM["Domain Models<br>(Photo, Folder, ArchiveInfo)"]
        VM -->|Execute| UC
        UC -->|Depends on| RepoIntf
        UC -->|Returns| DM
    end

    subgraph Data_Layer["Data Layer (Android & Core Engines)"]
        RepoImpl["Repository Implementations"]
        subgraph DataSources["Data Sources"]
            MS["MediaStoreDataSource<br>(Scoped Storage Scanner)"]
            RM["Room Local DB<br>(Entities & DAOs)"]
            ZE["ZipArchiveEngine<br>(Zip4j Core Engine)"]
            WM["WorkManager<br>(Background Compression)"]
        end
        RepoIntf -.->|Implemented by| RepoImpl
        RepoImpl --> MS
        RepoImpl --> RM
        RepoImpl --> ZE
        RepoImpl --> WM
    end
```

### 2.1 Presentation Layer (UI 계층)
- **프레임워크**: Jetpack Compose (Material 3), Compose Navigation, Lifecycle ViewModel.
- **상태 관리 패턴**: **MVI (Model-View-Intent)**
  - `UiState`: 화면의 모든 렌더링 상태를 표현하는 단일 불변 데이터 클래스.
  - `UiEvent` (또는 `UiIntent`): 사용자의 상호작용(탭, 스와이프, 드래그 등)을 명시하는 Sealed Interface.
  - `UiSideEffect`: 단발성 이벤트(내비게이션 이동, 토스트/스낵바 출력, 시스템 다이얼로그 호출)를 방출하는 SharedFlow.
- **원칙**:
  - ViewModel은 Android Framework 패키지(`android.content.Context` 등)를 직접 참조하지 않습니다. (필요 시 `Application` Context 또는 주입된 매니저 활용)
  - `viewModelScope`에서 Dispatchers.Main.immediate를 기본으로 하되, 무거운 연산은 UseCase 및 Repository 내부로 위임합니다.

### 2.2 Domain Layer (도메인 계층)
- **의존성 규칙**: **순수 Kotlin 모듈**. 안드로이드 SDK 라이브러리(`android.*`)에 대한 의존성이 전혀 없습니다.
- **구성 요소**:
  - **Domain Model**: 비즈니스 실체(`Photo`, `Folder`, `ArchiveEntry`, `StorageSummary`).
  - **UseCase**: 단일 책임 원칙(SRP)을 따르는 실행 단위(`ScanMediaUseCase`, `CompressPhotosUseCase`, `RestoreArchiveEntryUseCase`).
  - **Repository Interfaces**: 데이터 소스 추상화 계약(`PhotoRepository`, `ArchiveRepository`, `StorageRepository`).

### 2.3 Data Layer (데이터 계층)
- **구성 요소**:
  - **Repository Implementations**: `PhotoRepositoryImpl`, `ArchiveRepositoryImpl`. 도메인 모델과 데이터 엔티티 간 매핑 담당.
  - **Data Sources**:
    - `MediaStoreDataSource`: Scoped Storage API 및 ContentResolver 기반 사진 메타데이터 쿼리/트래시 처리.
    - `PocketShrinkDatabase`: Room DB 인덱스 캐시 및 아카이브 이력 저장소.
    - `ZipArchiveEngine`: Zip4j 라이브러리 기반 인폴더 압축/해제 및 스트리밍 썸네일 디코더.
    - `WorkManagerScheduler`: 대용량 배치 압축 백그라운드 워커 스케줄링.

---

## 3. 패키지 구조 (Package Structure)

멀티모듈 확장성을 고려한 표준 패키지 레이아웃 (`com.side.pocketshrink`):

```text
com.side.pocketshrink
├── app/                        # Application 클래스, Hilt App Component
│   ├── PocketShrinkApp.kt
│   └── di/
│       ├── DatabaseModule.kt
│       ├── EngineModule.kt
│       └── RepositoryModule.kt
├── core/
│   ├── common/                 # 범용 유틸리티, Dispatchers DI, Result 래퍼
│   │   ├── result/AppResult.kt
│   │   ├── dispatchers/CoroutineDispatchers.kt
│   │   └── extension/
│   ├── database/               # Room Database 모듈
│   │   ├── PocketShrinkDatabase.kt
│   │   ├── entity/             # PhotoEntity, FolderEntity, ArchiveEntity
│   │   ├── dao/                # PhotoDao, FolderDao, ArchiveDao
│   │   └── converter/
│   ├── mediastore/             # Scoped Storage & ContentResolver 래퍼
│   │   ├── scanner/MediaStoreScanner.kt
│   │   ├── pagingsource/MediaStorePagingSource.kt
│   │   └── trash/MediaTrashManager.kt
│   └── compression/            # 🌟 Zip4j 킬러 압축 엔진
│       ├── engine/ZipArchiveEngine.kt
│       ├── engine/ZipArchiveEngineImpl.kt
│       ├── model/ZipCompressionConfig.kt
│       ├── model/ZipProgress.kt
│       ├── preview/ZipEntryFetcher.kt
│       └── worker/ZipCompressionWorker.kt
├── domain/                     # 도메인 계층 (Pure Kotlin)
│   ├── model/                  # Photo, Folder, ArchiveInfo, CompressionLevel
│   ├── repository/             # PhotoRepository, ArchiveRepository
│   └── usecase/
│       ├── photo/ScanPhotosUseCase.kt
│       ├── photo/DeletePhotosUseCase.kt
│       ├── archive/CompressPhotosUseCase.kt
│       └── archive/RestoreArchiveEntryUseCase.kt
└── presentation/               # Jetpack Compose UI 계층
    ├── common/                 # 공통 컴포저블 (Button, Loading, ErrorView)
    ├── navigation/             # Navigation Graph, Screen Destinations
    ├── swipe/                  # 틴더식 스와이프 정리 화면
    │   ├── SwipeScreen.kt
    │   ├── SwipeViewModel.kt
    │   └── SwipeContract.kt    # UiState, UiEvent, UiSideEffect
    ├── folder/                 # 스마트 폴더링 화면
    │   ├── FolderScreen.kt
    │   ├── FolderViewModel.kt
    │   └── FolderContract.kt
    ├── archive/                # 킬러 기능: 아카이브 뷰어 & 인폴더 압축 모달
    │   ├── ArchiveViewerScreen.kt
    │   ├── ArchiveViewModel.kt
    │   └── ArchiveContract.kt
    └── dashboard/              # 용량 절감 통계 대시보드
        ├── DashboardScreen.kt
        ├── DashboardViewModel.kt
        └── DashboardContract.kt
```

---

## 4. MVI 프레임워크 표준 계약 (Base Contract)

모든 프리젠테이션 컴포넌트는 다음 표준 계약을 구현하여 일관된 UDF(단방향 데이터 흐름)를 유지합니다.

### 4.1 Base MVI 인터페이스
```kotlin
package com.side.pocketshrink.presentation.common

/**
 * 화면의 불변 상태를 나타내는 마커 인터페이스
 */
interface UiState

/**
 * 사용자 상호작용(Intent)을 나타내는 마커 인터페이스
 */
interface UiEvent

/**
 * 일회성 부수효과(Navigation, Toast, System Dialog 등)를 나타내는 마커 인터페이스
 */
interface UiSideEffect
```

### 4.2 BaseViewModel 추상 클래스
```kotlin
package com.side.pocketshrink.presentation.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

abstract class BaseViewModel<S : UiState, E : UiEvent, SE : UiSideEffect>(
    initialState: S
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState)
    val uiState: StateFlow<S> = _uiState.asStateFlow()

    private val _sideEffect = Channel<SE>(Channel.BUFFERED)
    val sideEffect = _sideEffect.receiveAsFlow()

    /**
     * UI 이벤트를 수신하여 처리하는 단일 진입점
     */
    abstract fun onEvent(event: E)

    /**
     * 상태를 원자적으로 갱신
     */
    protected fun setState(reducer: S.() -> S) {
        _uiState.update(reducer)
    }

    /**
     * 단발성 SideEffect 방출
     */
    protected fun emitSideEffect(effect: SE) {
        viewModelScope.launch {
            _sideEffect.send(effect)
        }
    }
}
```

---

## 5. 공통 예외 처리 체계 (`AppResult<T>`)

데이터 계층과 도메인 계층 간 통신 시 `try-catch` 남용을 방지하고 실패 상태를 명시적으로 핸들링하기 위해 함수형 `AppResult<T>`를 채택합니다.

```kotlin
package com.side.pocketshrink.core.common.result

sealed interface AppResult<out T> {
    data class Success<out T>(val data: T) : AppResult<T>
    data class Error(val exception: AppException) : AppResult<Nothing>
    data object Loading : AppResult<Nothing>

    val isSuccess: Boolean get() = this is Success
    val isError: Boolean get() = this is Error

    fun getOrNull(): T? = when (this) {
        is Success -> data
        else -> null
    }
}

sealed class AppException(
    override val message: String,
    override val cause: Throwable? = null
) : Exception(message, cause) {
    data class StoragePermissionDenied(val missingPermissions: List<String>) : AppException("Storage permissions denied")
    data class InsufficientStorageSpace(val requiredBytes: Long, val availableBytes: Long) : AppException("Not enough disk space")
    data class ZipIntegrityFailed(val archiveName: String, val expectedCrc: Long, val actualCrc: Long) : AppException("CRC32 mismatch")
    data class MediaStoreTrashFailed(val urisCount: Int) : AppException("Trash request rejected by user")
    data class FileNotFound(val path: String) : AppException("File not found: $path")
    data class GeneralException(override val cause: Throwable) : AppException(cause.localizedMessage ?: "Unknown error", cause)
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Error -> AppResult.Error(exception)
    is AppResult.Loading -> AppResult.Loading
}
```

---

## 6. 비즈니스 유스케이스 표준 패턴

도메인 계층의 UseCase는 `invoke` 연산자 오버로딩을 통해 직관적으로 호출할 수 있도록 설계합니다.

```kotlin
package com.side.pocketshrink.domain.usecase.archive

import com.side.pocketshrink.core.common.result.AppResult
import com.side.pocketshrink.domain.model.ArchiveInfo
import com.side.pocketshrink.domain.model.Photo
import com.side.pocketshrink.domain.repository.ArchiveRepository
import javax.inject.Inject

class CompressPhotosUseCase @Inject constructor(
    private val archiveRepository: ArchiveRepository
) {
    suspend operator fun invoke(
        targetFolderBucketId: String,
        photos: List<Photo>,
        compressionLevel: Int,
        deleteOriginalsAfterArchive: Boolean
    ): AppResult<ArchiveInfo> {
        if (photos.isEmpty()) {
            return AppResult.Error(AppException.FileNotFound("선택된 사진이 없습니다."))
        }
        return archiveRepository.compressPhotos(
            bucketId = targetFolderBucketId,
            photos = photos,
            compressionLevel = compressionLevel,
            deleteOriginals = deleteOriginalsAfterArchive
        )
    }
}
```

---

## 7. `android_ui_dev` 협업 가이드라인

1. **상태 불변성 보장**: UI 컴포저블은 오직 `StateFlow<UiState>`를 `collectAsStateWithLifecycle()`을 통해 수집하여 화면을 그립니다.
2. **이벤트 전달**: 모든 버튼 클릭, 제스처는 `viewModel.onEvent(UiEvent.XXX)`로 전달합니다. UI 내부에서 임의로 비즈니스 상태를 수정하지 않습니다.
3. **비동기 사이드 이펙트 수집**: `LaunchedEffect(Unit)` 내에서 `viewModel.sideEffect.collect { effect -> ... }` 형태로 구독하여 토스트, 내비게이션, 시스템 다이얼로그(Trash IntentSender)를 띄웁니다.
4. **미리보기(Preview) 지원**: 모든 UI State는 mock 데이터를 쉽게 넣을 수 있는 `@PreviewParameterProvider` 인터페이스와 함께 작성해야 합니다.
