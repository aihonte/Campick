# 🏕️ Campick

> 한국관광공사 고캠핑 API를 활용한 전국 캠핑장 정보 검색 안드로이드 앱 (2학년 2학기 개인 프로젝트 | 2025.12)

---

## 📖 프로젝트 소개

**Camp(캠핑) + Pick(고르다)** = Campick

로그인 없이 누구나 바로 사용할 수 있는 캠핑장 정보 검색 앱입니다.
지역/유형/시설 필터로 원하는 캠핑장을 찾고, 즐겨찾기로 저장해서 관리할 수 있습니다.

---

## ✨ 주요 기능

| 기능 | 설명 |
|------|------|
| 캠핑장 목록 | 전국 캠핑장 카드 목록, 무한 스크롤로 20개씩 페이징 로드 |
| 지역 필터 | 강원/경기/충청/전라/경상/제주 지역별 필터링 |
| 유형 필터 | 일반야영장/오토캠핑/글램핑/카라반 유형별 필터링 |
| 키워드 검색 | 캠핑장 이름 기반 검색 및 시설 필터, 이름순/역순 정렬 |
| 시설 필터 | 반려동물/샤워실/수영장/전기/와이파이 다중 선택 필터 |
| 상세 정보 | 사진 슬라이드(ViewPager2), 상세 정보, 즐겨찾기 추가/해제 |
| 즐겨찾기 | SQLite 로컬 저장, 편집 모드로 삭제 관리 |

---

## 🛠️ 기술 스택

- **언어**: Kotlin
- **IDE**: Android Studio
- **최소 SDK**: API 24 (Android 7.0)
- **빌드**: Kotlin DSL (build.gradle.kts)

| 라이브러리 | 사용 이유 |
|------------|----------|
| Retrofit2 + Gson | 고캠핑 API 통신 및 JSON 파싱 |
| Glide | 캠핑장 이미지 로딩 및 캐싱 |
| SQLite | 즐겨찾기 로컬 저장 |
| ViewBinding | 뷰 참조 (findViewById 없이 안전하게 사용) |
| RecyclerView | 캠핑장 목록 카드 표시 |
| ViewPager2 | 상세화면 사진 슬라이드 |

---

## 📁 패키지 구조

```
com.example.campick
├── activity    # 5개 화면 Activity
├── adapter     # RecyclerView, ViewPager2 어댑터
├── api         # Retrofit 인터페이스, API 응답 데이터 클래스
├── db          # SQLite DB 헬퍼 (즐겨찾기 CRUD)
└── model       # 앱 내부 데이터 모델
```

---

## 🖥️ 화면 구성

| 화면 | 설명 |
|------|------|
| SplashActivity | 로고 표시 후 1.5초 뒤 홈으로 이동 |
| MainActivity | 지역/유형 필터 칩, 캠핑장 카드 목록, 무한 스크롤 |
| SearchResultsActivity | 키워드 검색, 시설 필터, 이름순/역순 정렬 |
| CampDetailActivity | 사진 슬라이드, 상세 정보, 즐겨찾기 추가/해제 |
| FavoritesActivity | 즐겨찾기 목록 조회, 편집 모드로 삭제 |

---

## 🔧 개발 중 문제 해결

**1. API induty 필드 분류 문제**
글램핑/카라반이 API에서 '일반야영장'으로 분류되어 필터 결과가 안 나오는 문제 → category 필드뿐만 아니라 캠핑장 이름에 키워드가 포함되는 경우도 함께 표시하도록 처리

**2. contentId 단건 조회 불가 문제**
상세화면에서 contentId로 API 재호출 시 항상 null 반환 → 카드 클릭 시 CampingItem 전체를 Serializable로 Intent에 담아 전달하는 방식으로 변경, API 호출도 줄고 속도도 향상

**3. 하단 네비게이션 아이콘 위치 문제**
BottomNavigationView 사용 시 기기마다 아이콘 위치가 달라지는 문제 → LinearLayout으로 커스텀 네비게이션 바 직접 구현

---

## 💡 개선 예정

- 별점 기능 (사용자가 직접 입력 후 로컬 DB 저장)
- 위치 기반 검색 (GPS 연동, 현재 위치 주변 캠핑장)
- 오프라인 캐싱 (최근 본 캠핑장 로컬 저장)

---

> 공공데이터 API 연동, null 처리/예외 처리, 안드로이드 핵심 기술(Retrofit2, SQLite, RecyclerView 무한스크롤, ViewPager2)을 직접 구현해본 개인 프로젝트입니다.
>
> ## 🎥 시연 영상

[![시연 영상](https://img.shields.io/badge/YouTube-시연영상-red)](https://youtube.com/shorts/OvAcHVm--9E?feature=share)
