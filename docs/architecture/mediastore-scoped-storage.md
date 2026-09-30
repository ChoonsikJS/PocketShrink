# 📱 [Storage Architecture] MediaStore & Scoped Storage Strategy

- **문서 버전**: 1.0.0
- **작성자**: `android_core_dev` (안드로이드 코어/아키텍처 시니어 개발자)
- **대상 OS**: Android 10 (API 29) ~ Android 14+ (API 34/35) 완벽 지원
- **최종 갱신일**: 2026-09-29

---

## 1. 개요 및 권한 매트릭스 (Permission Strategy)

Android의 저장소 접근 권한은 API 버전에 따라 세분화되었습니다.
PocketShrink는 Android 10+의 **Scoped Storage**를 100% 준수하며, 사용자 개인정보를 침해하지 않는 최소 권한 원칙을 적용합니다.

### 1.1 Android 버전별 권한 요구사항
| Android 버전 | API 레벨 | 필요 런타임 권한 | 권한 성격 및 대응 |
| :--- | :---: | :--- | :--- |
| **Android 14+** | **API 34+** | `READ_MEDIA_IMAGES`<br>`READ_MEDIA_VISUAL_USER_SELECTED` | 사용자가 "일부 사진만 허용"을 선택했을 때도 갤러리가 크래시 없이 정상 작동하도록 지원. |
| **Android 13** | **API 33** | `READ_MEDIA_IMAGES` | 세분화된 미디어 권한 대응 (READ_EXTERNAL_STORAGE 대체). |
| **Android 10 ~ 12** | **API 29~32** | `READ_EXTERNAL_STORAGE` | 레거시 권한. Scoped Storage 내 미디어 읽기. |

### 1.2 `AndroidManifest.xml` 선언 가이드
```xml
<!-- Android 13+ (API 33+) 세분화 권한 -->
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />

<!-- Android 14+ (API 34+) 일부 사진 선택 접근 대응 -->
<uses-permission android:name="android.permission.READ_MEDIA_VISUAL_USER_SELECTED" />

<!-- Android 12 이하 (API <= 32) 호환성 -->
<uses-permission
    android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32" />

<!-- 압축 작업 중 백그라운드 완료 보장 -->
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />
```

---

## 2. 60fps 대용량 사진 쿼리 최적화 기법

수만 장의 갤러리 환경에서 프레임 드랍 없이 60fps 스크롤을 유지하기 위해 다음 최적화 기법을 적용합니다:

1. **프로젝션(Projection) 최소화**:
   - `MediaStore.Images.Media.DATA` (절대경로)는 Android 10+에서 deprecated되었으므로 `_ID`, `DISPLAY_NAME`, `BUCKET_ID`, `BUCKET_DISPLAY_NAME`, `DATE_TAKEN`, `SIZE`, `WIDTH`, `HEIGHT`, `MIME_TYPE`만 엄격히 프로젝션합니다.
2. **ContentUris 인덱싱**:
   - `ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)`를 생성하여 Coil 등 이미지 로더에 안전한 Uri를 직접 전달합니다.
3. **Android 10+ `queryArgs` Bundle 페이징**:
   - `ContentResolver.query()`에 SQL 문장 대신 `ContentResolver.QUERY_ARG_SORT_COLUMNS`, `ContentResolver.QUERY_ARG_LIMIT`, `ContentResolver.QUERY_ARG_OFFSET`을 전달하여 데이터베이스 레벨에서 고속 페이징 처리합니다.

---

## 3. Paging 3 연계 `MediaStorePagingSource`

Jetpack Compose `LazyVerticalGrid`와 직결되는 고성능 비동기 페이징 소스 구현:

```kotlin
package com.side.pocketshrink.core.mediastore.pagingsource

import android.content.ContentResolver
import android.content.ContentUris
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.side.pocketshrink.domain.model.Photo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStorePagingSource(
    private val contentResolver: ContentResolver,
    private val bucketId: String? = null
) : PagingSource<Int, Photo>() {

    companion object {
        private const val STARTING_PAGE_INDEX = 0
        const val PAGE_SIZE = 50

        private val PROJECTION = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.MIME_TYPE
        )
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Photo> = withContext(Dispatchers.IO) {
        val page = params.key ?: STARTING_PAGE_INDEX
        val offset = page * params.loadSize

        try {
            val photos = queryMediaStore(offset = offset, limit = params.loadSize)
            val nextKey = if (photos.isEmpty() || photos.size < params.loadSize) null else page + 1
            val prevKey = if (page == STARTING_PAGE_INDEX) null else page - 1

            LoadResult.Page(
                data = photos,
                prevKey = prevKey,
                nextKey = nextKey
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    private fun queryMediaStore(offset: Int, limit: Int): List<Photo> {
        val photos = mutableListOf<Photo>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val cursor: Cursor? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val queryArgs = Bundle().apply {
                putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
                putInt(ContentResolver.QUERY_ARG_OFFSET, offset)
                putStringArray(
                    ContentResolver.QUERY_ARG_SORT_COLUMNS,
                    arrayOf(MediaStore.Images.Media.DATE_TAKEN, MediaStore.Images.Media._ID)
                )
                putInt(
                    ContentResolver.QUERY_ARG_SORT_DIRECTION,
                    ContentResolver.QUERY_SORT_DIRECTION_DESCENDING
                )
                bucketId?.let {
                    putString(ContentResolver.QUERY_ARG_SQL_SELECTION, "${MediaStore.Images.Media.BUCKET_ID} = ?")
                    putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, arrayOf(it))
                }
            }
            contentResolver.query(collection, PROJECTION, queryArgs, null)
        } else {
            val selection = bucketId?.let { "${MediaStore.Images.Media.BUCKET_ID} = ?" }
            val selectionArgs = bucketId?.let { arrayOf(it) }
            val sortOrder = "${MediaStore.Images.Media.DATE_TAKEN} DESC, ${MediaStore.Images.Media._ID} DESC LIMIT $limit OFFSET $offset"
            contentResolver.query(collection, PROJECTION, selection, selectionArgs, sortOrder)
        }

        cursor?.use {
            val idCol = it.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val bucketIdCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
            val bucketNameCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val dateTakenCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val sizeCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val widthCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val heightCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            val mimeCol = it.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)

            while (it.moveToNext()) {
                val id = it.getLong(idCol)
                val contentUri = ContentUris.withAppendedId(collection, id)
                val name = it.getString(nameCol) ?: ""
                val bId = it.getString(bucketIdCol) ?: ""
                val bName = it.getString(bucketNameCol) ?: ""
                val dateTaken = it.getLong(dateTakenCol)
                val size = it.getLong(sizeCol)
                val width = it.getInt(widthCol)
                val height = it.getInt(heightCol)
                val mime = it.getString(mimeCol) ?: "image/jpeg"

                val isScreenshot = name.contains("screenshot", ignoreCase = true) ||
                        bName.contains("screenshot", ignoreCase = true)

                photos.add(
                    Photo(
                        id = id,
                        uri = contentUri,
                        fileName = name,
                        bucketId = bId,
                        bucketName = bName,
                        sizeBytes = size,
                        width = width,
                        height = height,
                        mimeType = mime,
                        dateTakenEpochMs = dateTaken,
                        isScreenshot = isScreenshot
                    )
                )
            }
        }
        return photos
    }

    override fun getRefreshKey(state: PagingState<Int, Photo>): Int? {
        return state.anchorPosition?.let { anchor ->
            val page = state.closestPageToPosition(anchor)
            page?.prevKey?.plus(1) ?: page?.nextKey?.minus(1)
        }
    }
}
```

---

## 4. 안전 삭제 및 시스템 휴지통(Trash) 파이프라인

Scoped Storage 정책 상, 앱이 자신이 생성하지 않은 타 앱의 미디어(예: 기본 카메라로 촬영된 사진)를 삭제하려면 **반드시 사용자의 명시적 동의(시스템 다이얼로그)**를 얻어야 합니다.

PocketShrink는 Android 11+(API 30+)의 `MediaStore.createTrashRequest` 및 `MediaStore.createDeleteRequest` API를 전면 적용합니다.

```mermaid
sequenceDiagram
    participant UI as Jetpack Compose UI
    participant VM as SwipeViewModel / ArchiveViewModel
    participant Mgr as MediaTrashManager
    participant OS as Android System Dialog

    UI->>VM: 일괄 삭제 / 압축 후 원본 삭제 요청
    VM->>Mgr: createTrashIntentSender(targetUris)
    Mgr-->>VM: IntentSenderRequest 생성
    VM-->>UI: emitSideEffect(LaunchTrashConfirmation(intentSender))
    UI->>OS: activityResultLauncher.launch(intentSenderRequest)
    OS-->>UI: 사용자 확인 결과 (RESULT_OK / RESULT_CANCELED)
    UI->>VM: onEvent(OnTrashConfirmed(isSuccess))
    VM->>VM: Room DB 상태 갱신 (is_trash_pending=false, isDeleted=true)
```

### 4.1 `MediaTrashManager` 구현 명세
```kotlin
package com.side.pocketshrink.core.mediastore.trash

import android.app.Activity
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.result.IntentSenderRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaTrashManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val contentResolver: ContentResolver get() = context.contentResolver

    /**
     * 사진 목록을 30일 복구 가능한 시스템 휴지통으로 이동시키는 IntentSenderRequest 생성
     */
    fun createTrashRequest(uris: List<Uri>, isTrash: Boolean = true): IntentSenderRequest? {
        if (uris.isEmpty()) return null

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pendingIntent = MediaStore.createTrashRequest(contentResolver, uris, isTrash)
            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
        } else {
            // Android 10 이하: 직접 삭제 또는 ContentResolver.delete
            null
        }
    }

    /**
     * 영구 삭제 요청 IntentSenderRequest 생성
     */
    fun createPermanentDeleteRequest(uris: List<Uri>): IntentSenderRequest? {
        if (uris.isEmpty()) return null

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pendingIntent = MediaStore.createDeleteRequest(contentResolver, uris)
            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
        } else {
            null
        }
    }
}
```

---

## 5. UI Layer와의 연동 (Compose ActivityResultLauncher)

Compose 화면에서 `rememberLauncherForActivityResult`를 사용하여 시스템 다이얼로그 결과를 수신하는 표준 패턴:

```kotlin
@Composable
fun SwipeScreen(
    viewModel: SwipeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val trashLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onEvent(SwipeEvent.OnTrashConfirmed)
        } else {
            viewModel.onEvent(SwipeEvent.OnTrashCancelled)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is SwipeSideEffect.RequestSystemTrashDialog -> {
                    trashLauncher.launch(effect.intentSenderRequest)
                }
                is SwipeSideEffect.ShowToast -> {
                    // 토스트 출력
                }
            }
        }
    }

    // UI 레이아웃 렌더링 ...
}
```
