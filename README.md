# 📱 PocketShrink (포켓슈링크)

> **"스마트폰 사진첩이 터질 것 같나요? 안 쓰는 사진은 쓱 밀어 버리고, 소중한 사진은 진공팩처럼 쏙 줄여 보관하는 똑똑한 다이어트 앱!"** 🧸✨

---

## 🧸 5살도 이해하는 포켓슈링크 (ELI5: Explain Like I'm 5)

방에 장난감이 너무 많아서 발 디딜 틈이 없던 적 있나요?  
우리 핸드폰 사진첩도 똑같아요! 스크린샷, 영수증, 흔들린 사진들 때문에 폰 용량이 꽉 차서 숨이 막혀요.

**포켓슈링크는 스마트폰 사진첩을 정리해 주는 마법 청소 로봇이에요:**

1. 👈 **왼쪽으로 쓱! (버리기)**: 마음에 안 드는 사진은 왼쪽으로 휙 날리면 쓰레기통으로 가요.
2. 👉 **오른쪽으로 쓱! (남기기)**: 예쁜 사진은 오른쪽으로 휙 넘겨서 소중히 간직해요.
3. 👆 **위로 쓱! (폴더 넣기)**: 여행 사진이나 친구 사진은 위로 쏙 올려서 전용 상자에 담아요.
4. 📦 **진공 압축팩 마법 (인폴더 압축)**: 겨울 옷을 진공팩에 넣으면 부피가 1/5로 쏙 줄어들죠? 사진들도 지우지 않고 압축팩(ZIP)에 넣어두면 화질 그대로 용량만 70% 줄여줘요! 풀지 않고도 언제든 바로 열어볼 수 있답니다.

---

## 🪄 핵심 기능 3가지

* **🗂️ 1. 한눈에 들어오는 3열 정리함**
  * 내 폰의 모든 앨범과 압축팩들을 3열 그리드로 깔끔하게 구경해요.
* **⚡ 2. 틴더처럼 1초 만에 끝내는 전체 정리**
  * 카드를 슥슥 넘기며 1분에 100장씩 사진을 쾌속 정리해요. 실수해도 5초 안에 되돌리기(Undo) 버튼이 지켜줍니다.
* **📸 3. 스크린샷만 쏙 골라내는 전용 정리함**
  * 한 번 보고 잊어버린 캡처 사진들만 AI가 모아서 한 번에 정리해 줘요.

> 📓 **스프린트별 상세 개발 노트 (DevNote)**: [`DEVNOTE.md`](DEVNOTE.md)에서 모든 버전의 신규 기능 및 버그 수정 내역을 확인하실 수 있습니다.

---

## ⚙️ 기술 스택 (Under the Hood)

어른들을 위한 기술 스펙 요약:

* **Language**: Kotlin 2.0+
* **UI**: 100% Jetpack Compose (Material Design 3 / Dynamic Theming)
* **Architecture**: Clean Architecture + MVI (Model-View-Intent)
* **Storage & DB**: Room Local Database, Android MediaStore Scoped Storage API (`MANAGE_EXTERNAL_STORAGE`)
* **Compression Engine**: Zip4j 원자적 인폴더(In-Folder) 무손실 압축 & 온디바이스 실시간 비트맵 스트리밍 뷰어
* **DI & Async**: Dagger Hilt, Coroutines & StateFlow

---

## 👥 팀 구성 (Antigravity Multi-Agent Team)

* 👑 **사장님 (Product Owner / Client)**: 최종 의사결정 및 방향성 지휘
* 📝 **`scrum_secretary` (스크럼 서기)**: 실시간 회의록 작성(`docs/meetings/`), 요구사항 분석 및 백로그 관리
* 🎨 **`ui_ux_designer` (UI/UX 디자이너)**: Material You 3 디자인 토큰 및 인터랙션 설계
* ⚙️ **`android_core_dev` (코어 개발자)**: 클린 아키텍처, Room DB, ZipEngine, MediaStore 및 스토리지 물리 제어
* 📱 **`android_ui_dev` (UI 개발자)**: Jetpack Compose 화면, 60fps 스와이프 제스처 및 네비게이션 구현
* 🔍 **`code-reviewer` (품질 검증관)**: 계획 일치도 감사, SOLID 원칙 및 테스트 무결성 점검

---

## 🚀 빠른 시작 (Getting Started)

```bash
# 1. 저장소 클론
git clone https://github.com/ChoonsikJS/PocketShrink.git

# 2. 프로젝트 디렉토리 이동
cd PocketShrink

# 3. 안드로이드 스튜디오에서 프로젝트 열기 (Gradle Sync 후 Run)
./gradlew assembleDebug
```
