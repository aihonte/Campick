package com.example.campick.model

import com.example.campick.api.CampingApiItem
import java.io.Serializable

// ─────────────────────────────────────────────
// 앱 내부 캠핑장 데이터 모델
// API 응답(CampingApiItem)을 앱에서 사용하기 쉽게 변환한 형태
// Serializable: Intent를 통해 Activity 간 전체 데이터 전달을 위해 구현
// ─────────────────────────────────────────────
data class CampingItem(
    // 캠핑장 고유 ID (API contentId)
    val contentId: String,
    // 캠핑장 이름
    val name: String,
    // 캠핑장 유형 (일반야영장 / 오토캠핑장 / 글램핑 / 카라반 / 기타)
    val category: String,
    // 도로명 주소
    val address: String,
    // 대표 전화번호
    val tel: String,
    // 예약 사이트 URL
    val reservationUrl: String,
    // 대표 이미지 URL (목록 썸네일용)
    val thumbnailUrl: String,
    // 추가 이미지 URL 목록 (상세화면용, imageList API 호출 후 채워짐)
    val imageUrls: List<String> = emptyList(),
    // 소재 도 이름
    val doNm: String,
    // 소재 시군구 이름
    val sigunguNm: String,
    // 반려동물 동반 가능 여부
    val hasPet: Boolean,
    // 샤워실 보유 여부
    val hasShower: Boolean,
    // 수영장 보유 여부
    val hasPool: Boolean,
    // 전기 시설 여부
    val hasElec: Boolean,
    // 와이파이(무선인터넷) 여부
    val hasWifi: Boolean,
    // 즐겨찾기 여부 (DB 조회 또는 UI 토글로 변경)
    val isFavorite: Boolean = false,
    // 한 줄 소개 (상세화면 표시용, DB 미저장)
    val lineIntro: String = "",
    // 운영기간 (상세화면 표시용, DB 미저장)
    val operDeCl: String = "",
    // 홈페이지 URL (상세화면 표시용, DB 미저장)
    val homepage: String = "",
    // 주변 환경 태그 (상세화면 표시용, DB 미저장)
    val themaEnvrnCl: String = ""
) : Serializable

// ─────────────────────────────────────────────
// API 응답 → 내부 모델 변환 확장함수
// ─────────────────────────────────────────────
fun CampingApiItem.toModel(): CampingItem = CampingItem(
    contentId = contentId,
    name = facltNm,
    // induty: 캠핑장 유형 (일반야영장/자동차야영장/글램핑/카라반)
    // facltDivNm: 운영주체 (민간/국립/공립) - 유형과 다름
    category = induty ?: facltDivNm ?: "기타",
    address = addr1 ?: "",
    tel = tel ?: "",
    reservationUrl = resveUrl ?: "",
    thumbnailUrl = firstImageUrl ?: "",
    imageUrls = emptyList(),
    doNm = doNm ?: "",
    sigunguNm = sigunguNm ?: "",
    // "가능"이라는 단어가 포함된 경우만 허용으로 판단
    hasPet = animalCmgCl?.contains("가능") == true,
    // null이 아니고 "0"이 아닌 경우 보유로 판단
    hasShower = swrmCo != null && swrmCo != "0",
    hasPool = wtrplCo != null && wtrplCo != "0",
    // 부대시설 문자열에 "전기" 포함 여부
    hasElec = sbrsCl?.contains("전기") == true,
    // 부대시설 문자열에 "무선인터넷" 포함 여부
    hasWifi = sbrsCl?.contains("무선인터넷") == true,
    isFavorite = false,
    lineIntro = lineIntro ?: "",
    operDeCl = operDeCl ?: "",
    homepage = homepage ?: "",
    themaEnvrnCl = themaEnvrnCl ?: ""
)
