package com.example.campick.api

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import java.lang.reflect.Type

// ─────────────────────────────────────────────
// 고캠핑 API 전체 응답 최상위 래퍼
// ─────────────────────────────────────────────
data class CampingApiResponse(
    @SerializedName("response") val response: ApiResponseWrapper
)

data class ApiResponseWrapper(
    @SerializedName("header") val header: ApiHeader,
    @SerializedName("body") val body: ApiBody
)

// API 결과 코드 및 메시지 ("0000" = 정상)
data class ApiHeader(
    @SerializedName("resultCode") val resultCode: String,
    @SerializedName("resultMsg") val resultMsg: String
)

data class ApiBody(
    @SerializedName("items") val items: ApiItems?,
    @SerializedName("numOfRows") val numOfRows: Int,
    @SerializedName("pageNo") val pageNo: Int,
    @SerializedName("totalCount") val totalCount: Int
)

// item이 단건일 때 객체로 오는 경우를 대비해 List로 처리
data class ApiItems(
    @SerializedName("item") val item: List<CampingApiItem>?
)

// ─────────────────────────────────────────────
// 고캠핑 API 응답의 item 필드 혼용 파싱 어댑터
// 결과가 1건일 때 API가 배열([]) 대신 객체({})로 반환하는 경우가 있어
// 두 형식 모두 List<CampingApiItem>으로 안전하게 변환한다.
// ─────────────────────────────────────────────
class CampingItemListAdapter : JsonDeserializer<List<CampingApiItem>?> {
    override fun deserialize(
        json: JsonElement,
        typeOfT: Type,
        context: JsonDeserializationContext
    ): List<CampingApiItem>? = when {
        // 정상적인 배열 형식: 그대로 역직렬화
        json.isJsonArray  -> context.deserialize(
            json,
            object : TypeToken<List<CampingApiItem>>() {}.type
        )
        // 단건 객체 형식: 리스트로 감싸서 반환
        json.isJsonObject -> listOf(context.deserialize(json, CampingApiItem::class.java))
        // null 또는 예상 외 형식
        else              -> null
    }
}

// ─────────────────────────────────────────────
// 캠핑장 단건 정보 (앱에서 실제 사용하는 필드만 포함)
// ─────────────────────────────────────────────
data class CampingApiItem(
    // 캠핑장 고유 ID
    @SerializedName("contentId") val contentId: String,
    // 캠핑장 이름
    @SerializedName("facltNm") val facltNm: String,
    // 유형: 일반야영장 / 오토캠핑장 / 글램핑 / 카라반
    @SerializedName("facltDivNm") val facltDivNm: String?,
    // 소재 도 이름 (예: 강원도)
    @SerializedName("doNm") val doNm: String?,
    // 소재 시군구 이름 (예: 춘천시)
    @SerializedName("sigunguNm") val sigunguNm: String?,
    // 도로명 주소
    @SerializedName("addr1") val addr1: String?,
    // 대표 전화번호
    @SerializedName("tel") val tel: String?,
    // 예약 사이트 URL
    @SerializedName("resveUrl") val resveUrl: String?,
    // 대표 이미지 URL
    @SerializedName("firstImageUrl") val firstImageUrl: String?,
    // 반려동물 가능 여부 ("가능" 포함 시 허용)
    @SerializedName("animalCmgCl") val animalCmgCl: String?,
    // 샤워실 수 (0이 아닌 경우 보유)
    @SerializedName("swrmCo") val swrmCo: String?,
    // 수영장 수 (0이 아닌 경우 보유)
    @SerializedName("wtrplCo") val wtrplCo: String?,
    // 부대시설 목록 ("전기", "무선인터넷" 포함 여부로 판단)
    @SerializedName("sbrsCl") val sbrsCl: String?,
    // 캠핑장 유형 (일반야영장, 자동차야영장, 글램핑, 카라반 등)
    @SerializedName("induty") val induty: String?,
    // 한 줄 소개
    @SerializedName("lineIntro") val lineIntro: String?,
    // 운영기간
    @SerializedName("operDeCl") val operDeCl: String?,
    // 홈페이지 URL
    @SerializedName("homepage") val homepage: String?,
    // 주변 환경 (산/숲/계곡 등)
    @SerializedName("themaEnvrnCl") val themaEnvrnCl: String?
)
