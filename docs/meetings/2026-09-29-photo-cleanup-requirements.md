# 📝 [2026-09-29] 안드로이드 사진 정리/압축/폴더링 앱 요구사항 분석 회의록

- **일시**: 2026-09-29 15:30 (KST)
- **참석자**: 사용자(Product Owner), 서기(`scrum_secretary`), UI/UX 디자이너(`ui_ux_designer`), 코어/아키텍처 개발자(`android_core_dev`), UI/피처 개발자(`android_ui_dev`)
- **회의 안건**: 신규 사진 정리/압축/폴더링 앱 기획안 분석, 킬러 기능 정의 및 4인 에이전트 R&R 수립

---

## 1. 배경 및 문제 정의 (Problem Statement)

1. **기기 용량 부족의 일상화**:
   - 스마트폰 카메라 성능 향상(고화소, 4K/8K 동영상, 무손실 RAW 등)으로 인해 장당 사진 용량이 급증함.
   - 평균 사용자는 수천~수만 장의 사진을 보관하며, 지속적인 "저장공간 부족" 경고에 시달림.
2. **사진 정리의 심리적/물리적 장벽**:
   - 수많은 사진 중 불필요한 사진을 골라내는 작업은 많은 시간과 인지적 노력이 필요함.
   - "나중에 쓸지도 몰라", "버리기 아깝다"는 심리로 인해 삭제를 주저함.
3. **클라우드 스토리지의 한계**:
   - 유료 클라우드(Google One, iCloud 등) 구독 비용 부담.
   - 모든 사진을 클라우드에 올리지 않고 기기 로컬에서 가볍게 유지하길 원하는 사용자층 존재.

---

## 2. 앱 핵심 컨셉 & 가치 제안 (Value Proposition)

- **앱 가칭**: **SideSnap / PocketShrink (포켓슈링크)**
- **슬로건**: *"버리지 말고 줄이세요! 1초 정리 & 폴더 압축 아카이브"*
- **핵심 가치 3대 축**:
  1. ⚡ **Quick Clean (초고속 정리)**: 틴더식 스와이프 제스처로 1장당 0.5초 만에 [삭제/보관/폴더링] 결정.
  2. 📂 **Fluid Folder Organize (유려한 폴더링)**: 드래그 앤 드롭 및 퀵 태그를 통한 직관적 앨범 분류.
  3. 🗜️ **Killer Feature - In-Folder Zip Archive (인폴더 압축 아카이빙)**:
     - **삭제하긴 아깝고 남기긴 용량이 부담스러운 사진군**(예: 여행 연사, 강의 필기, 영수증, 행사 기록 등)을 선택하여 해당 폴더 내에서 고압축 `.zip` 아카이브로 변환.
     - 원본 용량을 최대 70~80% 절감하면서도, 앱 내부에서 바로 썸네일을 조회하거나 필요시 원터치로 복원(Unzip).

---

## 3. 타겟 페르소나 및 사용자 시나리오 (User Personas & Scenarios)

### 페르소나 1: 대학생/사회초년생 김민우 (25세, 128GB 스마트폰 유저)
> *"강의 자료, 여행 연사, 스크린샷이 15,000장 쌓여있어 용량이 98% 찼어요. 지우긴 불안하고 클라우드는 돈 아까워요."*
- **시나리오**:
  1. 앱 실행 시 대시보드에서 '스크린샷 모아보기'와 '유사/연사 사진' 추천 카드를 탭함.
  2. 틴더식 스와이프 인터페이스로 흔들린 사진 30장은 왼쪽(삭제)으로 휙휙 넘김.
  3. 지난 여행에서 찍은 200장의 풍경/연사 사진은 '제주도 여행' 폴더로 분류 후 **[폴더 내 압축 보관]** 버튼 클릭.
  4. 200장(약 1.2GB)이 `jeju_archive_2026.zip`(약 380MB)으로 압축되고 원본은 안전 삭제됨 -> **순식간에 820MB 확보 완료!**

### 페르소나 2: 육아맘 이수진 (34세, 256GB 스마트폰 유저)
> *"아이 사진을 매일 수십 장씩 찍는데, 완전히 똑같지는 않아서 다 버릴 수가 없어요. 폴더별로 묶어두고 나중에 보고 싶어요."*
- **시나리오**:
  1. '성장일기' 폴더 내 지난달 사진 500장을 선택.
  2. '압축 앨범 생성' 기능을 통해 한 번에 ZIP으로 패키징.
  3. 앱 내 전용 뷰어에서 ZIP 파일 속 사진들을 썸네일 그리드로 바로 스크롤하며 추억 감상.
  4. 인화하고 싶은 베스트 사진 2장만 탭하여 '원본 복원' 실행.

---

## 4. 기능적 요구사항 (Functional Requirements)

```mermaid
flowchart LR
    Scan["1. 미디어 스캔<br>(Scoped Storage)"] --> Swipe["2. 스와이프 정리<br>(삭제 / 보관 / 이동)"]
    Swipe --> Folder["3. 스마트 폴더링<br>(앨범 생성 & 드래그)"]
    Folder --> Zip["4. 킬러 기능: ZIP 압축<br>(인폴더 아카이빙)"]
    Zip --> Viewer["5. 아카이브 뷰어 & 복원<br>(무손실/원터치 Unzip)"]
    Viewer --> Stats["6. 절감 용량 대시보드<br>(통계 & 리포트)"]
```

### [FR-01] 미디어 스캔 및 지능형 분석 엔진
- **안드로이드 MediaStore API 연동**: 기기 내 사진/동영상을 비동기적으로 스캔하여 메타데이터 인덱싱.
- **분석 필터링**:
  - 스크린샷 / 캡처 이미지 감지
  - 유사 사진(연사 촬영, 동일 타임스탬프) 군집화
  - 대용량 미디어(10MB 이상 고화소 사진 및 비디오) 탐색
  - 오랫동안 열람하지 않은 사진 탐색

### [FR-02] 초고속 제스처 스와이프 정리 (Tinder-style Cleanup)
- **카드 스택 제스처**:
  - **좌측 스와이프 (Left Swipe)**: 삭제 대기(Trash Bin)로 이동.
  - **우측 스와이프 (Right Swipe)**: 보관 유지(Keep).
  - **상단 스와이프 (Up Swipe)**: 빠른 폴더 지정 팝업 호출.
  - **실수 방지 Undo**: 직전 스와이프 동작 1-Tap 즉시 취소 기능.
- **배치 삭제 확인**: 스와이프 완료 후 삭제 대상 목록을 일괄 검토하고 시스템 휴지통/영구삭제 수행.

### [FR-03] 스마트 폴더링 및 카테고리화
- **직관적인 앨범 브라우징**: 갤러리 앨범과 앱 내 가상/물리 폴더 동기화.
- **다중 선택 & 드래그 앤 드롭**: 여러 장을 선택하여 하단 폴더 바인더로 즉시 드래그 이동.
- **폴더 태그 지정**: 카테고리 태그(업무, 일상, 여행, 영수증, 취미) 기반 신속 필터링.

### [FR-04] 🌟 킬러 기능: '인폴더 압축 아카이브 (In-Folder ZIP Archive)'
- **폴더/선택 단위 압축**:
  - 사용자가 선택한 사진들을 해당 폴더 내에 `.zip` 아카이브 파일(예: `Folder_Archive_20260929.zip`)로 압축.
  - 압축 레벨 설정 지원 (Fast / Standard / Maximum Compression).
  - EXIF 메타데이터 보존 옵션 제공.
- **원본 안전 삭제 및 용량 회복**:
  - 압축 파일 무결성(Checksum/CRC32) 검증 성공 시 원본 사진을 안전하게 삭제(사용자 확인 필수).
  - 즉각적인 확보 용량 및 압축률 피드백 알림 (예: *"720MB 절감 완료! (압축률 68%)"*).
- **아카이브 뷰어 (Zip File Inspector)**:
  - 사용자가 전체 압축을 풀지 않아도, 앱 내부에서 ZIP 내부 파일 리스트 및 썸네일을 고속 로드.
- **원터치 부분/전체 복원 (Selective Unzip)**:
  - 아카이브 내부에서 특정 사진만 선택하여 원본 폴더로 복원하거나 전체 압축 해제.

### [FR-05] 용량 절감 대시보드 및 통계
- 기기 총 저장 공간, 사진 점유 공간, 확보한 누적 용량 시각화 게이지.
- 압축으로 절감된 바이트(Byte) 수치 실시간 계산 및 뱃지 시스템.

---

## 5. 비기능적 요구사항 (Non-Functional Requirements)

1. **성능 (Performance)**:
   - 20,000장 이상의 대용량 갤러리에서도 스와이프 및 스크롤 시 프레임 드랍 없는 60fps 유지.
   - Paging 3 라이브러리와 Coil 메모리/디스크 캐싱을 결합하여 메모리 누수 방지.
2. **배경 처리 및 안정성 (Background & Reliability)**:
   - 수백 장 단위 압축 시 UI 블로킹이 없도록 `WorkManager`와 `Foreground Service`를 활용.
   - 진행 상황을 Notification 알림(Progress bar)으로 실시간 전달.
   - 비정상 종료 시 원본 손실이 발생하지 않도록 트랜잭션 단위 안전 쓰기(Atomic Write) 보장.
3. **안드로이드 보안 및 권한 (Security & Storage)**:
   - Android 13 이상(API 33+)의 세분화된 미디어 권한(`READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`) 대응.
   - Android 10+ Scoped Storage 및 Storage Access Framework(SAF) 완전 준수.
4. **오프라인 우선 (Offline-First)**:
   - 외부 서버 통신 없이 100% 로컬 기기 내에서 처리하여 개인정보 및 사진 유출 우려 원천 차단.

---

## 6. 기술 아키텍처 및 라이브러리 선정 (Architecture)

- **UI Layer**: Jetpack Compose, Material 3, Navigation Compose, Compose Animation
- **Architecture**: Modern Android Clean Architecture (UI - Domain - Data) + MVI (State/Intent/SideEffect)
- **Image Loading**: Coil 3 (Compose 최적화, 비디오 프레임/GIF 지원)
- **Local DB**: Room Database (사진 인덱스 캐시, 폴더 메타데이터, 압축 아카이브 메타데이터)
- **Asynchronous**: Kotlin Coroutines + StateFlow / SharedFlow
- **Background Tasks**: AndroidX WorkManager (지연/대용량 압축 작업)
- **Compression Core**: `java.util.zip` / `Zip4j` (압축률 최적화 및 메타데이터 지원)
- **Dependency Injection**: Hilt

---

## 7. 팀 에이전트별 액션 아이템 (Action Items)

| 우선순위 | 담당 에이전트 | 핵심 수행 과제 | 산출물 위치 |
| :--- | :--- | :--- | :--- |
| **P0** | 🎨 `ui_ux_designer` | • 앱 컬러 팔레트 & 타이포그래피 토큰 정의<br>• 스와이프 제스처 카드 인터랙션 디자인 명세<br>• 인폴더 압축 UX 흐름 및 시각화 가이드라인 작성 | `docs/design/` |
| **P0** | ⚙️ `android_core_dev` | • Scoped Storage 미디어 스캐너 구현 계획 수립<br>• 로컬 압축 엔진(ZipManager) 및 안전성 검증 설계<br>• Room DB 엔티티/DAO 및 Clean Architecture 인터페이스 명세 | `docs/architecture/` |
| **P0** | 📱 `android_ui_dev` | • Jetpack Compose 테마 셋업 (Theme/Color/Type)<br>• 스와이프 카드 덱 Composable 및 애니메이션 프로토타입<br>• 압축 아카이브 뷰어 화면 컴포넌트 구조화 | `app/src/main/` |
| **P0** | 📝 `scrum_secretary` | • `docs/backlog.md` 스프린트 태스크 상세화 및 추적<br>• 아키텍처 결정 기록(ADR) 작성 및 에이전트 간 인터페이스 조율 | `docs/backlog.md`, `docs/adr/` |

---

## 8. 다음 회의 일정 및 목표
- **일정**: 스프린트 1 셋업 완료 후 (각 에이전트 설계안 완료 시점)
- **목표**: UI/UX 디자인 시스템 검토 및 Core/UI 간 ViewModel 계약(Contract) 확정
