# 📖 PocketShrink 개발팀 용어 사전 (Team Glossary)

본 문서는 사장님과 AI 개발팀(`scrum_secretary`, `android_core_dev`, `android_ui_dev`, `ui_ux_designer`) 간의 원활한 소통을 위해, 코드베이스와 개발 회의에서 사용되는 핵심 기술 용어 및 화면/기능 명칭을 정리한 가이드입니다.

---

## 📱 1. 화면 및 탭 명칭 (Screens & Tabs)

| 화면 구분 | 앱 내 표시 명칭 | 개발팀 코드명 / 라우트 | 사장님 호출 추천 용어 | 주요 역할 및 설명 |
| :--- | :--- | :--- | :--- | :--- |
| **탭 1** | **정리함** | `FolderOrganizerScreen`<br>(`folder_organizer`) | **"정리함"**, **"폴더 탭"** | 모든 사진 폴더(앨범)와 압축 파일(ZIP)들을 그리드로 모아보는 홈 화면 (현재 3열 개편 대상) |
| **탭 2** | **전체 정리** | `SwipeCleanupScreen`<br>(`swipe_all`) | **"전체 정리"**, **"스와이프 덱"** | 기기의 모든 사진을 틴더처럼 1장씩 넘기며 삭제/보관/폴더이동하는 메인 스와이프 화면 |
| **탭 3** | **스크린샷 정리** | `SwipeCleanupScreen`<br>(`swipe_screenshots`) | **"스크린샷 정리"** | 기기의 스크린샷만 따로 필터링하여 스와이프로 고속 정리하는 화면 |
| **서브 화면** | **폴더 상세** | `FolderDetailScreen`<br>(`folder_detail`) | **"폴더 상세"**, **"앨범 뷰"** | 정리함에서 특정 폴더를 눌렀을 때 사진 목록을 그리드로 보고 다중선택/압축/삭제하는 화면 |
| **서브 화면** | **아카이브 뷰어** | `ZipViewerScreen`<br>(`zip_viewer`) | **"압축 뷰어"**, **"ZIP 뷰어"** | 압축된 `.zip` 파일을 풀지 않고 내부 사진들을 고속 열람하거나 원하는 사진만 골라 복원하는 화면 |

---

## ⚡ 2. 제스처 및 정리 기능 (Swipe & Interactions)

| 용어 | AI 개발팀 사용 개념 | 사장님 추천 표현 | 상세 설명 |
| :--- | :--- | :--- | :--- |
| **스와이프 좌/우** | `SwipeLeft` (Trash)<br>`SwipeRight` (Keep) | **"삭제 스와이프"**<br>**"보관 스와이프"** | • **왼쪽 스와이프 (빨강)**: 삭제 대기(Trash Pending)로 지정<br>• **오른쪽 스와이프 (초록)**: 유지/보관(Keep) 확정 |
| **스와이프 상단** | `SwipeUp` (Folder Move) | **"폴더 이동 스와이프"** | 카드를 위로 밀어올려 특정 폴더를 선택하고 바로 이동시키는 제스처 |
| **원탭 언두 (Undo)** | `UndoPillBar` | **"실행 취소 바"** | 방금 스와이프한 사진을 되돌릴 수 있는 하단 플로팅 캡슐 버튼 (5초 타이머) |
| **일괄 비우기** | `BatchTrashReview` | **"휴지통 비우기"**, **"영구 삭제"** | 스와이프로 모아둔 삭제 대상 사진들을 최종 확인 후 디스크에서 완전히 영구 삭제하는 기능 |

---

## 📦 3. 저장소 & 압축 핵심 개념 (Storage & Compression)

| 용어 | AI 개발팀 사용 개념 | 사장님 추천 표현 | 상세 설명 |
| :--- | :--- | :--- | :--- |
| **인폴더 (In-Folder) 압축** | In-Folder Zip Compression | **"인폴더 압축"** | 사진이 들어있는 그 폴더 안에 바로 `.zip` 압축파일을 생성하는 방식. (예: `pocketshrink/2023겨울/` 폴더 안에 `2023겨울_archive.zip` 생성) |
| **아카이브 (Archive)** | `ArchiveEntity` / `.zip` File | **"아카이브"**, **"압축파일"** | 사진들을 묶어 용량을 줄여 보관하는 `.zip` 압축 묶음 파일 |
| **물리적 이동 (Physical Move)** | `File.renameTo()` / File System Move | **"진짜 파일 이동"** | 단순 DB 숫자/목록만 바꾸는 게 아니라, 기기 실제 저장소(`SDCard`) 상에서 파일의 실제 디렉토리 위치를 옮기는 작업 |
| **논리적/가상 이동 (Virtual Move)** | Room DB Update only | **"겉값/가짜 이동"** | 실제 파일은 그대로 두고 앱 내부 데이터베이스(DB) 값만 변경하던 기존의 미완성 방식 |
| **실시간 감지 (ContentObserver)** | `ContentObserver` & Reactive Flow | **"실시간 자동 반영"** | 사용자가 새로고침 버튼을 누르지 않아도, 폰에 사진이 추가/삭제/이동되면 앱이 즉시 알아채고 화면을 갱신하는 기능 |
| **미디어스토어 동기화 (MediaScanner)** | `MediaScannerConnection.scanFile()` | **"갤러리 동기화"** | 파일이 이동/삭제되었을 때 안드로이드 기본 갤러리 앱과 '내 파일' 앱에 그 변경사항을 즉시 알려주는 시스템 통신 |
| **스트리밍 뷰어 (Streaming Viewer)** | On-the-fly Bitmap Decoding | **"무압축 미리보기"** | 몇 기가짜리 ZIP 파일이라도 압축을 풀지 않고, 파일 내부의 사진 바이트만 쏙 뽑아서 0.1초 만에 화면에 띄워주는 기술 |
| **선택 복원 (Selective Unzip)** | Selective Entry Extraction | **"골라서 압축풀기"** | ZIP 파일 전체를 다 풀지 않고, 내가 원하는 사진 1~2장만 갤러리로 꺼내오는 기능 |
| **공개 루트 경로 (Public Root)** | `/storage/emulated/0/pocketshrink/` | **"루트 pocketshrink"** | 사용자가 기본 '내 파일' 앱이나 PC 연결 시 바로 열어볼 수 있는 최상위 공개 폴더 경로 |

---

## 🗣️ 4. 사장님 전용 소통 치트키 (지시하실 때 꿀팁!)

개발자들에게 지시하실 때 아래 표현을 그대로 쓰시면 AI 개발자들이 0.1초 만에 의도를 파악합니다:

- **"정리함 3열로 줄여줘"** ➡️ `FolderOrganizerScreen`의 Grid Column을 3으로 변경하고 카드 비율 조정
- **"진짜 파일 이동되게 해줘"** ➡️ `PhotoRepository`에 `File.renameTo()` 물리 파일 이동 및 `MediaScannerConnection` 파이프라인 적용
- **"인폴더 압축으로 바꿔"** ➡️ 압축 파일 생성 경로를 `root/pocketshrink/{폴더명}/` 내부로 일원화
- **"새로고침 없이 실시간으로 읽어와"** ➡️ `MediaStore.Images`에 `ContentObserver` 붙여서 Flow로 자동 재스캔
- **"더미 데이터 다 치워"** ➡️ ViewModel에 남아있는 `sampleFolders()`, `sampleArchives()` 가짜 목데이터 완전 제거
