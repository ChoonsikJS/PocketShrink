# 📝 [회의록] 특정 폴더 3중 노출 이슈 원인 분석 및 개선 작업 절차

- **일시**: 2026-10-07 17:50 (KST)
- **참석자**: 사장님 (PO), `scrum_secretary` (서기), `android_core_dev` (코어/아키텍처), `code-reviewer`
- **주제**: Sprint 3.6 실시간 카운트 배포 후 특정 폴더(카메라, 스크린샷 등) 3개씩 복제 노출되는 현상 원인 규명 및 개선 작업 절차 수립

---

## 1. 🔍 이슈 현상 및 배경 (Issue Overview)

Sprint 3.6 APK 배포 및 테스트 도중, 앨범/폴더 목록(정리 허브 및 폴더 정리 화면)에서 특정 폴더들(주로 카메라, 스크린샷, 다운로드 등 시스템/장기 운영 폴더)이 **완전 동일한 사진 수(예: 320장)와 동일한 최신 커버 사진을 가진 3개의 카드로 나란히 복제 노출**되는 현상 보고됨.

---

## 2. 🔬 근본 원인 분석 (Root Cause Deep-Dive)

### A. 안드로이드 MediaStore의 3가지 스토리지 경로 해시 공존
- 안드로이드 OS는 사진의 파일 경로에 따라 `BUCKET_ID` 해시값을 생성(`java.io.File(path).getParent().toLowerCase().hashCode()`).
- 장기간 사용된 기기나 OS 버전 업데이트(Scoped Storage 적용 전후), 다양한 서드파티 카메라/캡처 앱의 저장 방식 차이로 인해 **동일한 물리 폴더(`DCIM/Camera`)임에도 다음 3가지 경로 형태가 MediaStore에 공존**:
  1. `/storage/emulated/0/DCIM/Camera` (안드로이드 10+ 표준 경로) ➔ Bucket ID `A`
  2. `/sdcard/DCIM/Camera` (심볼릭 링크 레거시 경로) ➔ Bucket ID `B`
  3. `/storage/self/primary/DCIM/Camera` (또는 트레일링 슬래시 `/` 포함 경로) ➔ Bucket ID `C`

### B. MediaStoreScanner의 Bucket ID 단순 그룹화
- `MediaStoreScanner.scanFolders()`에서 `photos.groupBy { it.bucketId }`로 단순 분리.
- 동일한 폴더명("Camera")과 물리 디렉토리임에도 3개의 서로 다른 `Folder` 엔티티(Bucket ID: A, B, C)가 생성되어 DB `folders` 테이블에 저장됨.

### C. Sprint 3.6 실시간 집계 쿼리로 인한 증상 수면화
- **Sprint 3.5 이전**: 메인 Bucket ID `A`만 사진 수가 표기되고, 나머지 레거시 `B`, `C`는 0장이거나 낡은 상태여서 목록 최하단에 흩어져 있어 눈에 띄지 않았음.
- **Sprint 3.6 이후**: 이번에 신설한 실시간 집계 쿼리(`FolderDao.getAllFoldersWithRealtimeCountFlow()`):
  ```sql
  LEFT JOIN photos p 
    ON (p.bucket_id = f.bucket_id OR (f.bucket_name != '' AND p.bucket_name = f.bucket_name))
  GROUP BY f.bucket_id
  ```
  `p.bucket_name = f.bucket_name` 매칭 조건에 의해, **3개의 복제 폴더(A, B, C) 모두가 "Camera" 전체 사진 수(예: 320장)와 동일한 최신 커버 사진을 일제히 부여받음**.
  사진 수가 많은 순서(`sortedByDescending { it.photoCount }`)로 정렬되면서 **320장을 가진 똑같은 "Camera" 폴더 3개가 메인 화면 최상단에 나란히 배치**됨.

---

## 3. 🛠️ 개선 작업 절차 (Action Plan & Engineering Specs)

사용자가 원격(Remote) 환경에서 작업을 이어갈 수 있도록 3단계 표준 개선 절차를 정의합니다:

### [절차 1] MediaStoreScanner 단일 폴더 정규화 (`app/.../data/mediastore/MediaStoreScanner.kt`)
1. 사진 객체의 정규화된 경로 추출 함수 구현:
   - `/storage/emulated/0/`, `/sdcard/`, `/storage/self/primary/` 등 가상 스토리지 접두사를 제거하여 `cleanRelPath` 도출.
   - 트레일링 슬래시 및 공백 제거, 소문자 정규화.
2. `photos.groupBy { it.bucketId }` ➔ `photos.groupBy { getCanonicalFolderKey(it) }`로 변경.
3. 동일 물리 폴더 내 사진들 중 가장 많은 사진을 가진 **대표 단일 `bucketId` 하나만 선정**하여 `Folder` 생성.
   - 결과: `scanFolders`가 물리 폴더당 무조건 1개의 `Folder`만 반환하도록 보장.

### [절차 2] DB 레거시 중복 폴더 자동 정리 (`app/.../data/repository/PhotoRepositoryImpl.kt`)
1. `syncMediaStore()` 시점에 `folders` 테이블 내 동일한 `(bucket_name, relative_path)`를 가진 중복 레거시 row 감지 로직 작성.
2. 최다 사진 보유 대표 Bucket ID를 제외한 나머지 중복 `bucket_id`를 `folderDao.deleteFolders(duplicateIds)`로 일괄 정리.
3. `scanPhysicalFolders()` 내에서도 `scannedFolders`에 동일 정규화 경로가 있을 시 무조건 merge/skip 처리.

### [절차 3] Room Flow 스트림 즉시 중복 필터링 (`app/.../data/repository/PhotoRepositoryImpl.kt` & `FolderDao.kt`)
1. `PhotoRepositoryImpl.getAllFolders()` Flow에서:
   - `list.distinctBy { "${it.name.lowercase().trim()}_${it.relativePath.lowercase().trim('/')}" }`
   - DB 백그라운드 정리가 완료되기 전 0ms 시점에서도 UI 상에는 단 1개의 폴더만 노출되도록 Flow 레벨 방어선 구축.
2. 단위 테스트 작성 (`PhotoFolderDeduplicationTest.kt`):
   - 다중 Bucket ID를 가진 사진들이 단일 폴더로 병합되는지 검증.
   - 중복 레코드에 대한 `getAllFolders()` Flow의 1건 보장 검증.

---

## 4. 🚀 후속 조치
- 모든 절차 및 구현 계획서를 `docs/`에 아카이빙하고 백로그(`docs/backlog.md`)에 Sprint 3.7로 등록.
- GitHub 원격 저장소(`origin/main`)에 원자적 커밋 및 푸시 수행.
