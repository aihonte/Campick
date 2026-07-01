package com.example.campick.api

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query

// ─────────────────────────────────────────────
// 고캠핑 Open API Retrofit 인터페이스
// Base URL: https://apis.data.go.kr/B551011/GoCamping/
// ─────────────────────────────────────────────
interface GoCampingApi {

    /**
     * 1. 기본정보 목록 조회
     * - 전체 캠핑장 목록을 페이지 단위로 가져온다.
     */
    @GET("basedList")
    fun getBasedList(
        // 인증키 (공공데이터포털 키는 이미 인코딩되어 있으므로 encoded = true)
        @Query(value = "serviceKey", encoded = true) serviceKey: String,
        @Query("MobileOS") mobileOS: String = "AND",
        @Query("MobileApp") mobileApp: String = "Campick",
        @Query("_type") type: String = "json",
        // 한 페이지 결과 수
        @Query("numOfRows") numOfRows: Int = 10,
        // 페이지 번호
        @Query("pageNo") pageNo: Int = 1
    ): Call<CampingApiResponse>

    /**
     * 2. 키워드 검색
     * - 캠핑장 이름 또는 지역명으로 검색한다.
     */
    @GET("searchList")
    fun searchCamping(
        @Query(value = "serviceKey", encoded = true) serviceKey: String,
        @Query("MobileOS") mobileOS: String = "AND",
        @Query("MobileApp") mobileApp: String = "Campick",
        @Query("_type") type: String = "json",
        @Query("numOfRows") numOfRows: Int = 10,
        @Query("pageNo") pageNo: Int = 1,
        // 검색 키워드
        @Query("keyword") keyword: String
    ): Call<CampingApiResponse>

    /**
     * 5. contentId로 특정 캠핑장 단건 조회
     * - 상세화면 진입 시 contentId로 해당 캠핑장 정보를 새로 불러온다.
     * - numOfRows를 명시해 contentId 필터가 무시될 경우에도
     *   충분한 후보 범위를 확보하여 클라이언트 측 매칭 성공률을 높인다.
     */
    @GET("basedList")
    fun getDetailById(
        @Query(value = "serviceKey", encoded = true) serviceKey: String,
        @Query("MobileOS") mobileOS: String = "AND",
        @Query("MobileApp") mobileApp: String = "Campick",
        @Query("_type") type: String = "json",
        // 조회할 캠핑장 고유 ID
        @Query("contentId") contentId: String,
        // 단건 필터가 작동하지 않을 때를 대비해 넉넉한 범위 요청
        @Query("numOfRows") numOfRows: Int = 100
    ): Call<CampingApiResponse>

    /**
     * 3. 이미지 목록 조회
     * - contentId로 해당 캠핑장의 이미지 URL 목록을 가져온다.
     */
    @GET("imageList")
    fun getImageList(
        @Query(value = "serviceKey", encoded = true) serviceKey: String,
        @Query("MobileOS") mobileOS: String = "AND",
        @Query("MobileApp") mobileApp: String = "Campick",
        @Query("_type") type: String = "json",
        // 캠핑장 고유 ID
        @Query("contentId") contentId: String
    ): Call<ImageResponse>

    /**
     * 4. 위치 기반 주변 캠핑장 조회
     * - 현재 위치(WGS84 좌표)에서 반경 내 캠핑장을 가져온다.
     */
    @GET("locationBasedList")
    fun getLocationBasedList(
        @Query(value = "serviceKey", encoded = true) serviceKey: String,
        @Query("MobileOS") mobileOS: String = "AND",
        @Query("MobileApp") mobileApp: String = "Campick",
        @Query("_type") type: String = "json",
        @Query("numOfRows") numOfRows: Int = 10,
        @Query("pageNo") pageNo: Int = 1,
        // 경도 (longitude)
        @Query("mapX") mapX: String,
        // 위도 (latitude)
        @Query("mapY") mapY: String,
        // 검색 반경 (미터 단위, 기본 20km)
        @Query("radius") radius: String = "20000"
    ): Call<CampingApiResponse>
}
