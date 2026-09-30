# 🎨 PocketShrink Design System: Theme Tokens & Foundations

본 문서는 **PocketShrink (SideSnap)** 안드로이드 앱의 시각적 디자인 토큰, 색상 시스템, 타이포그래피, 쉐이프, 모션 및 햅틱 인터랙션을 정의한 디자인 명세서입니다.  
Material Design 3 (Material You) 표준을 준수하며, Jetpack Compose 구현을 위한 명확한 수치와 코드를 제공합니다.

---

## 1. 디자인 철학 및 비주얼 아이덴티티

- **핵심 슬로건**: *"버리지 말고 줄이세요! 1초 정리 & 폴더 압축 아카이빙"*
- **디자인 키워드**:
  1. **Electric & Crisp (선명하고 경쾌함)**: 귀찮은 사진 정리를 게임처럼 즐길 수 있는 직관적이고 반응성 높은 비주얼 피드백.
  2. **Trust & Security (신뢰와 무손실)**: 소중한 사진을 압축하고 보관함에 있어 데이터 유실 우려를 불식시키는 안정감 있는 테크-바이올렛 & 민트 톤.
  3. **Deep Focus (깊은 몰입감)**: 미디어 감상에 최적화된 모던 딥 다크(Deep Dark) 팔레트와 가독성 높은 클린 라이트(Clean Light) 팔레트.

---

## 2. 색상 시스템 (Color Palette)

### 2.1 브랜드 키 컬러 (Key Brand Colors)

| 역할 | 색상명 | Hex | Color Code | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| **Primary** | Electric Violet | `#6366F1` | `Color(0xFF6366F1)` | 메인 브랜드 컬러, 스와이프 핵심 액션 및 주요 CTA |
| **Secondary** | Clean Mint | `#10B981` | `Color(0xFF10B981)` | 보관(Keep) 제스처, 용량 절감 성공 지표 |
| **Tertiary** | Cyber Amber | `#F59E0B` | `Color(0xFFF59E0B)` | 주의/경고, 아카이브 강조 및 알림 배지 |
| **Action Delete**| Vivid Coral | `#EF4444` | `Color(0xFFEF4444)` | 스와이프 삭제(Trash) 제스처, 파괴적 액션 |
| **Action Move**  | Ocean Blue  | `#0284C7` | `Color(0xFF0284C7)` | 스와이프 폴더 이동(Move) 제스처 |
| **Archive Zip**  | Deep Amethyst| `#8B5CF6` | `Color(0xFF8B5CF6)` | 🌟 킬러 기능: ZIP 아카이브 전용 테마 컬러 |

---

### 2.2 Material Design 3 시맨틱 컬러 토큰

#### [Dark Theme] - 모던 딥 다크 (기본 권장 테마)
사진 및 썸네일의 대비를 극대화하고 OLED 배터리를 절감하는 딥 다크 팔레트입니다.

| 토큰명 (M3 Role) | Hex | Jetpack Compose Color | 용도 및 설명 |
| :--- | :--- | :--- | :--- |
| `primary` | `#818CF8` | `Color(0xFF818CF8)` | 다크 모드 강조 메인 버튼, 포커스 링 |
| `onPrimary` | `#0F172A` | `Color(0xFF0F172A)` | Primary 위의 텍스트/아이콘 |
| `primaryContainer` | `#312E81` | `Color(0xFF312E81)` | 강조 컨테이너, 활성 칩 배경 |
| `onPrimaryContainer` | `#E0E7FF` | `Color(0xFFE0E7FF)` | 강조 컨테이너 내 텍스트/아이콘 |
| `secondary` | `#34D399` | `Color(0xFF34D399)` | 보관 뱃지, 보조 액션 토글 |
| `onSecondary` | `#064E3B` | `Color(0xFF064E3B)` | Secondary 위의 텍스트/아이콘 |
| `secondaryContainer` | `#065F46` | `Color(0xFF065F46)` | 보관 완료 칩, 절감량 카드 배경 |
| `onSecondaryContainer` | `#A7F3D0` | `Color(0xFFA7F3D0)` | 보관 컨테이너 내 텍스트 |
| `tertiary` | `#FBBF24` | `Color(0xFFFBBF24)` | 아카이브 상태, 중요도 인디케이터 |
| `onTertiary` | `#451A03` | `Color(0xFF451A03)` | Tertiary 위의 텍스트 |
| `error` | `#F87171` | `Color(0xFFF87171)` | 삭제 스와이프 오버레이, 오류 안내 |
| `onError` | `#450A0A` | `Color(0xFF450A0A)` | Error 위의 텍스트 |
| `errorContainer` | `#7F1D1D` | `Color(0xFF7F1D1D)` | 삭제 대기 칩 배경 |
| `onErrorContainer` | `#FECACA` | `Color(0xFFFECACA)` | 삭제 컨테이너 내 텍스트 |
| `background` | `#090D16` | `Color(0xFF090D16)` | 최하단 배경 (OLED Deep Slate) |
| `onBackground` | `#F1F5F9` | `Color(0xFFF1F5F9)` | 최하단 배경 위 기본 본문 텍스트 |
| `surface` | `#0F172A` | `Color(0xFF0F172A)` | 상단 바, 바텀 네비게이션, 기본 서피스 |
| `onSurface` | `#F8FAFC` | `Color(0xFFF8FAFC)` | 서피스 위 주요 헤드라인/본문 |
| `surfaceVariant` | `#1E293B` | `Color(0xFF1E293B)` | 카드 배경, 비활성 칩, 리스트 디바이더 |
| `onSurfaceVariant` | `#94A3B8` | `Color(0xFF94A3B8)` | 보조 텍스트, 비활성 아이콘, 캡션 |
| `surfaceContainerHigh` | `#1E293B` | `Color(0xFF1E293B)` | 스와이프 카드 스택 기본 서피스 |
| `surfaceContainerHighest`| `#334155`| `Color(0xFF334155)` | 모달 시트, 다이얼로그 배경 |
| `outline` | `#475569` | `Color(0xFF475569)` | 카드 테두리, 디바이더 라인 |
| `outlineVariant` | `#1E293B` | `Color(0xFF1E293B)` | 미세 구분선 |

#### [Light Theme] - 클린 라이트
야외 시인성이 뛰어난 깔끔하고 정돈된 라이트 팔레트입니다.

| 토큰명 (M3 Role) | Hex | Jetpack Compose Color | 용도 및 설명 |
| :--- | :--- | :--- | :--- |
| `primary` | `#4F46E5` | `Color(0xFF4F46E5)` | 메인 액션 버튼, 활성 탭 인디케이터 |
| `onPrimary` | `#FFFFFF` | `Color(0xFFFFFFFF)` | Primary 위의 텍스트/아이콘 |
| `primaryContainer` | `#EEF2FF` | `Color(0xFFEEF2FF)` | 강조 컨테이너, 선택된 칩 배경 |
| `onPrimaryContainer` | `#312E81` | `Color(0xFF312E81)` | 강조 컨테이너 내 텍스트/아이콘 |
| `secondary` | `#059669` | `Color(0xFF059669)` | 보관 뱃지, 보조 액션 토글 |
| `onSecondary` | `#FFFFFF` | `Color(0xFFFFFFFF)` | Secondary 위의 텍스트/아이콘 |
| `secondaryContainer` | `#D1FAE5` | `Color(0xFFD1FAE5)` | 보관 완료 칩, 절감량 카드 배경 |
| `onSecondaryContainer` | `#065F46` | `Color(0xFF065F46)` | 보관 컨테이너 내 텍스트 |
| `tertiary` | `#D97706` | `Color(0xFFD97706)` | 아카이브 상태, 중요도 인디케이터 |
| `onTertiary` | `#FFFFFF` | `Color(0xFFFFFFFF)` | Tertiary 위의 텍스트 |
| `error` | `#DC2626` | `Color(0xFFDC2626)` | 삭제 스와이프 오버레이, 오류 안내 |
| `onError` | `#FFFFFF` | `Color(0xFFFFFFFF)` | Error 위의 텍스트 |
| `errorContainer` | `#FEE2E2` | `Color(0xFFFEE2E2)` | 삭제 대기 칩 배경 |
| `onErrorContainer` | `#991B1B` | `Color(0xFF991B1B)` | 삭제 컨테이너 내 텍스트 |
| `background` | `#F8FAFC` | `Color(0xFFF8FAFC)` | 최하단 배경 (Clean Off-White) |
| `onBackground` | `#0F172A` | `Color(0xFF0F172A)` | 최하단 배경 위 기본 텍스트 |
| `surface` | `#FFFFFF` | `Color(0xFFFFFFFF)` | 상단 바, 바텀 네비게이션, 기본 서피스 |
| `onSurface` | `#0F172A` | `Color(0xFF0F172A)` | 서피스 위 주요 헤드라인/본문 |
| `surfaceVariant` | `#F1F5F9` | `Color(0xFFF1F5F9)` | 카드 배경, 비활성 칩, 리스트 디바이더 |
| `onSurfaceVariant` | `#64748B` | `Color(0xFF64748B)` | 보조 텍스트, 비활성 아이콘, 캡션 |
| `surfaceContainerHigh` | `#FFFFFF` | `Color(0xFFFFFFFF)` | 스와이프 카드 스택 기본 서피스 |
| `surfaceContainerHighest`| `#F8FAFC`| `Color(0xFFF8FAFC)` | 모달 시트, 다이얼로그 배경 |
| `outline` | `#CBD5E1` | `Color(0xFFCBD5E1)` | 카드 테두리, 디바이더 라인 |
| `outlineVariant` | `#E2E8F0` | `Color(0xFFE2E8F0)` | 미세 구분선 |

---

### 2.3 제스처 피드백 및 기능 전용 확장 컬러 (Custom Action Colors)

```kotlin
// Android UI Dev 참조용 확장 시맨틱 컬러
object PocketColors {
    // 스와이프 제스처 오버레이
    val KeepOverlay = Color(0xFF10B981)         // 우측 스와이프 (보관)
    val KeepOverlayContainer = Color(0x3310B981)
    val DeleteOverlay = Color(0xFFEF4444)       // 좌측 스와이프 (삭제)
    val DeleteOverlayContainer = Color(0x33EF4444)
    val FolderOverlay = Color(0xFF0284C7)       // 상단 스와이프 (폴더이동)
    val FolderOverlayContainer = Color(0x330284C7)

    // ZIP 아카이브 전용 컬러
    val ZipBadge = Color(0xFF8B5CF6)            // ZIP 전용 뱃지 퍼플
    val ZipGradientStart = Color(0xFF7C3AED)
    val ZipGradientEnd = Color(0xFFC084FC)

    // 저장공간 게이지 차트 컬러
    val StorageUsed = Color(0xFF64748B)          // 기사용 공간
    val StorageSaved = Color(0xFF10B981)         // 절감 확보 공간
    val StoragePhotos = Color(0xFF6366F1)        // 현재 사진 점유 공간
    val StorageZip = Color(0xFF8B5CF6)           // 압축 아카이브 보관 공간
}
```

---

## 3. 타이포그래피 스케일 (Typography System)

- **기본 글꼴(Font Family)**: `Pretendard` (대체: `Google Sans`, `Roboto`)
- **원칙**: 모바일 한 손 조작 환경에서 거리감과 시인성을 확보하도록 글자 크기와 자간(Letter Spacing)을 최적화.

| 스타일명 (M3 Role) | Font Weight | Size (sp) | Line Height (sp) | Letter Spacing (sp) | 주요 사용처 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `displayLarge` | Bold (700) | 57 | 64 | -0.25 | 온보딩 핵심 슬로건 |
| `displayMedium`| Bold (700) | 45 | 52 | 0.0 | 절감 용량 대형 카운터 ("1.4 GB") |
| `displaySmall` | SemiBold (600) | 36 | 44 | 0.0 | 통계 대시보드 메인 지표 |
| `headlineLarge`| Bold (700) | 32 | 40 | 0.0 | 섹션 메인 타이틀 |
| `headlineMedium`| SemiBold (600)| 28 | 36 | 0.0 | 바텀시트 헤더, 폴더 뷰 타이틀 |
| `headlineSmall`| SemiBold (600)| 24 | 32 | 0.0 | 다이얼로그 타이틀, 스와이프 카운터 |
| `titleLarge` | SemiBold (600)| 22 | 28 | 0.0 | TopAppBar 타이틀, 카드 헤더 |
| `titleMedium` | Medium (500) | 16 | 24 | +0.15 | 폴더명, 앨범 카드 타이틀 |
| `titleSmall` | Medium (500) | 14 | 20 | +0.1 | 스와이프 제스처 힌트 텍스트 |
| `bodyLarge` | Regular (400)| 16 | 24 | +0.5 | 일반 설명문, 안내 본문 |
| `bodyMedium` | Regular (400)| 14 | 20 | +0.25 | 상세 메타데이터 (용량, 날짜) |
| `bodySmall` | Regular (400)| 12 | 16 | +0.4 | 비활성 안내, EXIF 상세 정보 |
| `labelLarge` | SemiBold (600)| 14 | 20 | +0.1 | 주요 버튼 레이블 ("압축 실행") |
| `labelMedium` | Medium (500) | 12 | 16 | +0.5 | 칩(Chip), ZIP 뱃지 텍스트 |
| `labelSmall` | Medium (500) | 11 | 16 | +0.5 | Undo 토스트 서브 텍스트 |

---

## 4. 쉐이프 시스템 (Shape Tokens)

PocketShrink는 부드러운 라운딩을 통해 현대적이고 친근한 인상을 주며, 손가락 터치감이 우수한 Corner Radius를 채택합니다.

```
+--------------------------------------------------------------+
| Shape Scale Tokens                                           |
|                                                              |
|  Extra Small (4dp)   : 미니 뱃지, 상태 점                    |
|  Small (8dp)         : 썸네일 모서리, 서브 메뉴 팝업          |
|  Medium (12dp)       : 필터 칩, 텍스트 인풋 필드, 소형 카드  |
|  Large (16dp)        : 폴더 카드, 기본 그리드 아이템          |
|  Extra Large (20dp)  : 🌟 스와이프 메인 미디어 카드         |
|  Super Large (24dp)  : 🌟 바텀시트 상단 코너, 대형 다이얼로그|
|  Pill Shape (Circle) : 🌟 1-Tap Undo 플로팅 바, 플로팅 FAB   |
+--------------------------------------------------------------+
```

### 4.1 컴포넌트별 쉐이프 적용표

| 컴포넌트명 | 적용 Shape | Corner Radius | 비고 |
| :--- | :--- | :--- | :--- |
| **Swipe Main Card** | `SwipeCardShape` | `20.dp` | 스와이프 시 모서리가 매끄럽게 회전 |
| **Modal Bottom Sheet**| `BottomSheetShape`| `topStart = 24.dp, topEnd = 24.dp` | 인폴더 압축 및 폴더 지정 시트 |
| **Archive Card** | `ArchiveCardShape`| `18.dp` | 폴더 그리드 내 ZIP 아카이브 카드 |
| **Folder Card** | `FolderCardShape` | `16.dp` | 일반 폴더 브라우저 카드 |
| **Action Button** | `ActionButtonShape`| `14.dp` | 하단 주 조작 버튼 (압축, 삭제확정) |
| **Category Tag Chip** | `TagChipShape` | `10.dp` | 상단 빠른 카테고리 필터 칩 |
| **Undo Floating Pill**| `CircleShape` | `999.dp` (Full Round) | 화면 하단 플로팅 복원 바 |

---

## 5. 고도(Elevation) 및 쉐도우 시스템

| Elevation 레벨 | 수치 (dp) | 사용처 | 다크 모드 표면 처리 |
| :--- | :--- | :--- | :--- |
| **Level 0** | `0.dp` | 기본 배경 화면, 리스트 로우 | `surface` 기본 색상 |
| **Level 1** | `1.dp` | 상단 TopAppBar, 폴더 카드 (Flat) | `surfaceContainerLow` 오버레이 |
| **Level 2** | `3.dp` | 카테고리 칩, 드래그 준비 카드 | `surfaceContainer` 오버레이 |
| **Level 3** | `6.dp` | 🌟 **스와이프 덱 카드**, 일반 다이얼로그 | `surfaceContainerHigh` + Ambient Shadow |
| **Level 4** | `8.dp` | 드래그 중인 플로팅 썸네일 스택 | `surfaceContainerHighest` + 0.35 Drop Shadow |
| **Level 5** | `12.dp`| 🌟 **1-Tap Undo 바**, 모달 바텀시트 | 강한 스팟 쉐도우로 최상위 계층 강조 |

---

## 6. 햅틱 피드백(Haptic) & 모션(Motion) 가이드

사용자에게 실시간 촉각 피드백을 제공하여 사진 정리의 속도감과 조작 신뢰성을 부여합니다.

### 6.1 햅틱 피드백 명세 (`LocalHapticFeedback`)

| 인터랙션 이벤트 | 햅틱 타입 (Android Haptic) | 진동 강도 / 패턴 | 목적 |
| :--- | :--- | :--- | :--- |
| **카드 드래그 시작** | `HapticFeedbackType.TextHandleMove` | 극미세 틱 (5ms) | 제스처 인식 시작 알림 |
| **임계치(Threshold) 도달** | `HapticFeedbackType.SegmentTick` | 뚜렷한 틱 (12ms) | "손을 떼면 액션 확정" 인지 유도 |
| **우측 보관 확정** | `HapticFeedbackType.GestureEnd` | 부드러운 1회 펄스 | 경쾌한 보관 완료 피드백 |
| **좌측 삭제 확정** | `HapticFeedbackType.Confirm` | 묵직한 1회 임팩트 | 파괴적 액션 경고 |
| **상단 폴더이동 확정** | `HapticFeedbackType.GestureEnd` | 상승하는 느낌의 펄스 | 상단 바텀시트 열림 알림 |
| **Undo 원터치 복원** | `HapticFeedbackType.ToggleOn` | 부드러운 이중 틱 | 복원 성공 안도감 제공 |
| **🌟 ZIP 압축 완료** | `HapticFeedbackType.Success` | 따당! (2회 연속 경쾌한 진동) | 대규모 용량 절감 성공 축하 |

---

### 6.2 모션 및 애니메이션 타이밍 명세 (Compose Motion Specs)

#### 1. 스와이프 카드 스냅 복귀 (Snap Back to Center)
- **용도**: 임계치 미달 시 원래 위치로 부드럽게 튕기며 복귀
- **스펙**:
  ```kotlin
  val SnapBackSpring = spring<Offset>(
      dampingRatio = Spring.DampingRatioMediumBouncy, // 0.75f 적당한 탄성
      stiffness = Spring.StiffnessMediumLow          // 자연스러운 복귀 속도
  )
  ```

#### 2. 카드 화면 밖 플링 아웃 (Fling Out Animation)
- **용도**: 좌/우/상단으로 시원하게 날아가며 덱에서 이탈
- **스펙**:
  ```kotlin
  val FlingOutSpec = tween<Offset>(
      durationMillis = 260,
      easing = FastOutSlowInEasing
  )
  ```

#### 3. 모달 바텀시트 진입 및 퇴장 (Modal Sheet Transition)
- **용도**: 인폴더 압축 시트, 퀵 폴더 지정 시트
- **스펙**:
  ```kotlin
  val SheetEnterSpec = tween<IntOffset>(
      durationMillis = 320,
      easing = CubicBezierEasing(0.1f, 0.9f, 0.2f, 1.0f) // 텐션 있는 감속
  )
  ```

#### 4. 용량 절감 카운터 롤링 애니메이션 (Rolling Number)
- **용도**: 압축 후 "0 MB -> 850 MB" 숫자가 빠르게 올라가는 연출
- **스펙**:
  ```kotlin
  val CounterRollingSpec = tween<Float>(
      durationMillis = 1200,
      easing = FastOutSlowInEasing
  )
  ```

---

## 7. 접근성 및 터치 타깃 가이드라인 (Accessibility & Touch Target)

1. **최소 터치 타깃(Minimum Touch Target)**:
   - 모든 제어 버튼(Undo 버튼, 플로팅 액션, 폴더 칩)은 최소 `48.dp x 48.dp` 이상의 터치 감지 영역을 보장합니다.
2. **명도 대비(Contrast Ratio)**:
   - WCAG 2.1 AA 기준 준수: 텍스트 및 핵심 아이콘은 배경 서피스와 최소 4.5:1 이상의 대비를 유지합니다.
   - 다크 모드 본문 텍스트(`onSurface`: `#F8FAFC`)와 배경(`surface`: `#0F172A`)의 대비비는 **15.8:1**로 시인성이 극대화되어 있습니다.
3. **TalkBack 스크린 리더 지원(Content Descriptions)**:
   - 카드 스택: *"180장 중 42번째 사진, 2026년 9월 28일 촬영, 파일 크기 8.4MB. 왼쪽으로 스와이프하면 삭제, 오른쪽은 보관, 위쪽은 폴더 이동"*
   - 압축 카드: *"제주도 여행 압축 아카이브, 사진 128장 포함, 크기 384MB, 원본 대비 69퍼센트 절감됨"*
   - Undo 버튼: *"직전 사진 삭제 취소 버튼"*

---

## 8. Jetpack Compose 구현 코드 가이드 (`Theme.kt`)

`android_ui_dev`가 프로젝트에 바로 적용할 수 있는 테마 스니펫입니다.

```kotlin
package com.gbb.iamside.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 1. Color Palette Definitions
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF064E3B),
    secondaryContainer = Color(0xFF065F46),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA),
    background = Color(0xFF090D16),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF475569)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEEF2FF),
    onPrimaryContainer = Color(0xFF312E81),
    secondary = Color(0xFF059669),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFFFFFFFF),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFCBD5E1)
)

// 2. Custom App Theme Provider
@Composable
fun PocketShrinkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PocketTypography,
        shapes = PocketShapes,
        content = content
    )
}
```
