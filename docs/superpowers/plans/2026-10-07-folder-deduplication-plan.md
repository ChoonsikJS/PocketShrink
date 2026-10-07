# 📋 [구현 계획서] 앨범/폴더 3중 중복 복제 이슈 근본 해결 (Sprint 3.7)

본 문서는 안드로이드 MediaStore 스토리지 경로 파편화 및 Sprint 3.6 실시간 카운트 도입에 의해 발생한 **폴더 3중 노출 버그**를 완벽하게 해결하기 위한 원격/로컬 공용 세부 엔지니어링 구현 가이드입니다.

---

## 🎯 목표
1. **스캐너 정규화**: 동일한 물리 폴더에 대해 서로 다른 `bucketId`가 부여된 사진들을 정규화된 경로 기준으로 단일 통합하여 1개의 `Folder`만 생성.
2. **DB 레거시 중복 자동 정리**: `syncMediaStore()` 시점에 `folders` 테이블의 중복 레거시 row를 대표 1건만 남기고 안전하게 삭제.
3. **UI 스트림 무중단 방어**: `getAllFolders()` Flow에서 동일 정규화 경로 기준 `distinctBy`를 적용하여 0ms 반응성 및 중복 출현 100% 차단.

---

## 📂 변경 대상 파일 목록

| 파일 경로 | 담당 역할 |
| :--- | :--- |
| `app/src/main/java/com/pocketshrink/app/data/mediastore/MediaStoreScanner.kt` | 정규화 키(`canonicalFolderKey`) 추출 및 단일 대표 Bucket ID 기반 폴더 그룹화 |
| `app/src/main/java/com/pocketshrink/app/data/repository/PhotoRepositoryImpl.kt` | DB 레거시 중복 폴더 정리 파이프라인 및 `getAllFolders()` Flow `distinctBy` 방어 |
| `app/src/main/java/com/pocketshrink/app/data/local/dao/FolderDao.kt` | 중복 Bucket ID 삭제를 위한 DAO 쿼리 보강 |
| `app/src/test/java/com/pocketshrink/app/data/mediastore/FolderDeduplicationTest.kt` | 다중 Bucket ID 폴더 병합 및 Flow 중복 제거 단위 테스트 |

---

## 🛠️ 세부 구현 단계 (Step-by-Step Implementation)

### Task 1: `MediaStoreScanner.kt` 정규화 키 함수 및 단일 그룹화 구현

```kotlin
// app/src/main/java/com/pocketshrink/app/data/mediastore/MediaStoreScanner.kt

/**
 * 사진의 파일 경로를 바탕으로 정규화된 상대 경로를 추출합니다.
 */
fun getCanonicalFolderKey(photo: Photo): String {
    val rawPath = photo.filePath.replace('\\', '/')
    val relPath = when {
        rawPath.contains("/storage/emulated/0/") -> rawPath.substringAfter("/storage/emulated/0/").substringBeforeLast('/', "")
        rawPath.contains("/sdcard/") -> rawPath.substringAfter("/sdcard/").substringBeforeLast('/', "")
        rawPath.contains("/storage/self/primary/") -> rawPath.substringAfter("/storage/self/primary/").substringBeforeLast('/', "")
        rawPath.isNotBlank() && rawPath.contains('/') -> rawPath.substringBeforeLast('/', "")
        else -> photo.bucketName
    }.trim('/').lowercase()

    return if (relPath.isNotBlank()) relPath else photo.bucketName.trim().lowercase()
}
```

- `scanFolders()` 내부 수정:
```kotlin
// 기존: val folderMap = photos.groupBy { it.bucketId }
// 변경:
val folderMap = photos.groupBy { getCanonicalFolderKey(it) }

val folders = folderMap.map { (_, bucketPhotos) ->
    // 최다 빈도 bucketId를 대표 ID로 선정
    val primaryBucketId = bucketPhotos.groupBy { it.bucketId }
        .maxByOrNull { it.value.size }?.key ?: bucketPhotos.first().bucketId
    val first = bucketPhotos.first()
    val cleanRelPath = extractCleanRelativePath(first.filePath, first.bucketName)
    val resolvedName = first.bucketName.ifBlank { cleanRelPath.substringAfterLast('/').ifBlank { "기본 저장소" } }

    Folder(
        bucketId = primaryBucketId,
        bucketName = resolvedName,
        relativePath = cleanRelPath,
        photoCount = bucketPhotos.size,
        totalSizeBytes = bucketPhotos.sumOf { it.sizeBytes },
        coverPhotoUri = first.uri.toString()
    )
}.sortedByDescending { it.photoCount }
```

---

### Task 2: `FolderDao.kt` 및 `PhotoRepositoryImpl.kt` 중복 삭제 및 Flow 방어

1. `FolderDao.kt`:
```kotlin
@Query("DELETE FROM folders WHERE bucket_id IN (:bucketIds)")
suspend fun deleteFoldersByIds(bucketIds: List<String>)
```

2. `PhotoRepositoryImpl.kt`:
- `getAllFolders()` Flow에 `distinctBy` 적용:
```kotlin
override fun getAllFolders(): Flow<List<Folder>> {
    return database.folderDao().getAllFoldersWithRealtimeCountFlow().map { list ->
        list.map { item ->
            val base = item.folder.toDomain()
            base.copy(
                photoCount = item.realtimePhotoCount,
                totalSizeBytes = if (item.realtimePhotoCount > 0) item.realtimeTotalSize else 0L,
                coverPhotoUri = item.latestPhotoUri ?: base.coverPhotoUri
            )
        }.distinctBy { "${it.name.lowercase().trim()}_${it.relativePath.lowercase().trim('/')}" }
    }
}
```
- `syncMediaStore()` 내 `scannedFolders` upsert 후 레거시 중복 `bucket_id` 자동 삭제:
```kotlin
val activeBucketIds = scannedFolders.map { it.bucketId }
if (activeBucketIds.isNotEmpty()) {
    database.folderDao().deleteFoldersNotIn(activeBucketIds)
}
```

---

### Task 3: 단위 테스트 및 검증 (`FolderDeduplicationTest.kt`)

1. 동일 폴더명("Camera")이지만 서로 다른 3개의 Bucket ID(`"123"`, `"456"`, `"789"`)를 가진 사진 리스트를 준비.
2. `mediaStoreScanner.scanFolders(photos)` 실행 시 반환된 폴더 목록의 크기가 **정확히 1개**인지 검증.
3. 합산된 `photoCount`와 `totalSizeBytes`가 누락 없이 보존되는지 검증.
4. `./gradlew testDebugUnitTest` 실행 후 통과 확인.

---

## 🏁 완료 기준 (Definition of Done)
1. 앨범/기타 폴더 화면 진입 시 카메라, 스크린샷 등이 단 1개의 카드로만 표시됨.
2. 사진 수 및 용량 집계가 정상적으로 0ms 실시간 반영됨.
3. 모든 기존/신규 단위 테스트 100% 통과 및 APK 정상 빌드.
