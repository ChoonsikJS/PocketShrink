# 🏛️ [ADR-001] 인폴더 ZIP 압축 엔진 및 Scoped Storage 처리 방식 결정

- **상태(Status)**: 승인됨 (Accepted)
- **일자(Date)**: 2026-09-29
- **결정자(Deciders)**: `scrum_secretary`, `android_core_dev`, `ui_ux_designer`, 사용자(PO)
- **기술 도메인**: 파일 압축(Compression), Android Scoped Storage, Background Worker

---

## 1. 배경 및 문제 상황 (Context)
- 본 앱의 핵심 킬러 기능은 **"삭제하기 아깝지만 용량을 차지하는 사진들을 해당 폴더 내에 `.zip` 파일로 묶어 보관함으로써 저장 공간을 획기적으로 절약하는 것"**이다.
- 안드로이드 환경에서 이를 구현하기 위해 고려해야 할 세 가지 핵심 과제가 존재한다:
  1. **Scoped Storage 제약**: Android 10+ (API 29+) 이후 외부 저장소 임의 접근이 제한되며, MediaStore를 통한 미디어 조작 또는 SAF(Storage Access Framework)를 준수해야 함.
  2. **압축 라이브러리 선정**: 안드로이드 표준 `java.util.zip` vs 서드파티 라이브러리(`Zip4j` 등) 간의 성능, 암호화, 메타데이터 보존성 비교.
  3. **데이터 안전성(Data Integrity)**: 압축 도중 앱 강제 종료나 배터리 방전 시 원본 사진 유실 방지.

---

## 2. 고려된 대안 (Considered Options)

### 대안 A: `java.util.zip` 기본 JDK 패키지 사용
- **장점**: 외부 의존성 없음, 가벼운 바이너리 크기.
- **단점**: ZIP64 대용량 아카이브 지원 제한적, 암호화 부재, 한글 파일명 인코딩 문제(UTF-8 호환성 이슈) 처리 시 추가 코드 필요.

### 대안 B: `Zip4j` 라이브러리 채택 (선택됨)
- **장점**:
  - 압축률(Compression Level: Store, Fast, Normal, Maximum) 세분화 제어 가능.
  - ZIP64 자동 지원으로 대용량(4GB 이상) 사진 아카이빙 가능.
  - UTF-8 인코딩 기본 지원으로 한글 파일명 깨짐 방지.
  - 향후 비공개 사진 보호를 위한 AES-256 암호화 압축 확장 용이.
  - 아카이브 내부 파일의 스트림 기반 부분 읽기(Partial Read)가 수월하여 무압축 썸네일 브라우징 구현에 유리.
- **단점**: 앱 바이너리에 소량(약 200KB)의 라이브러리 추가.

---

## 3. 결정 사항 (Decision)

1. **압축 엔진 라이브러리**:
   - `Zip4j` (최신 안정 버전)을 핵심 압축 엔진으로 채택한다.
2. **저장 경로 및 Scoped Storage 정책**:
   - 사진이 위치한 동일 앨범 디렉토리 내에 `[FolderName]_archive_YYYYMMDD_HHmmss.zip` 형식으로 생성한다.
   - Android 13+(API 33+)의 세분화된 권한(`READ_MEDIA_IMAGES`)을 요청하며, 수정/삭제 권한 처리는 `MediaStore.createTrashRequest` 또는 `createDeleteRequest` 시스템 다이얼로그를 통해 OS 표준 안전 절차를 따른다.
3. **트랜잭션 안전성 보장 (Atomic Operation)**:
   - 압축 프로세스는 다음 4단계 상태 머신으로 작동한다:
     ```
     [임시 파일 생성 (*.tmp.zip)] -> [압축 스트리밍 완료] -> [CRC32 무결성 검증] -> [정식 파일명 변경 (*.zip)] -> [원본 삭제 요청]
     ```
   - 무결성 검증이 실패하거나 중간 취소 시 `*.tmp.zip`을 즉시 삭제하고 원본은 100% 보존한다.
4. **백그라운드 처리**:
   - 장시간 소요될 수 있는 다중 사진 압축은 `WorkManager` + `ForegroundInfo` (진행률 알림)로 감싸서 앱이 백그라운드로 넘어가도 안전하게 완료되도록 한다.

---

## 4. 결과 및 영향 (Consequences)
- **긍정적 영향**:
  - 사진 손실 위험 제로(Zero-Risk) 달성.
  - 빠른 압축 속도와 높은 호환성 보장.
  - ZIP 내부 개별 사진 미리보기 및 선택 복원이 쉬워짐.
- **유의 사항**:
  - 사용자에게 원본 삭제 시 시스템 OS 권한 팝업이 노출되므로, "압축이 안전하게 완료되었으니 안심하고 삭제를 허용해 주세요"라는 인앱 가이드 다이얼로그 선행 필수 (`ui_ux_designer` 디자인 협조).
