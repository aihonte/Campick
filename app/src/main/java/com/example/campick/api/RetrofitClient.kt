package com.example.campick.api

import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.reflect.TypeToken
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.lang.reflect.Type
import java.util.concurrent.TimeUnit

// ─────────────────────────────────────────────
// Retrofit 싱글톤 클라이언트
// object로 선언해 앱 전역에서 동일 인스턴스를 공유한다.
// ─────────────────────────────────────────────
object RetrofitClient {

    // 고캠핑 API 베이스 URL (슬래시로 끝나야 한다)
    private const val BASE_URL = "https://apis.data.go.kr/B551011/GoCamping/"

    // 공공데이터포털 인증키 (Decoding된 원문 키 사용)
    const val API_KEY = "5c45b545f5b1620d205ce67de7f7d8c949539732cc58d713c931219af102fe31"

    // 타임아웃 설정값 (초)
    private const val TIMEOUT_SECONDS = 30L

    // OkHttpClient: 연결·읽기·쓰기 타임아웃 30초로 설정
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    // ─────────────────────────────────────────
    // 고캠핑 API 응답의 두 가지 특이사항을 처리하는 Gson 설정
    //
    // [문제 1] item 필드가 단건 객체({})로 오는 경우
    //   → CampingItemListAdapter가 배열/객체 두 형식 모두 파싱
    //
    // [문제 2] contentId 등 숫자 JSON 필드를 String 모델에 매핑할 때
    //   → 커스텀 String 어댑터가 JsonPrimitive.asString으로 안전하게 변환
    // ─────────────────────────────────────────
    private val gson = GsonBuilder()
        // item 배열/단건 객체 혼용 처리 (CampingItemListAdapter)
        .registerTypeAdapter(
            object : TypeToken<List<CampingApiItem>?>() {}.type,
            CampingItemListAdapter()
        )
        // API가 contentId 등을 숫자로 반환할 때 String으로 안전하게 변환
        .registerTypeAdapter(String::class.java, object : JsonDeserializer<String?> {
            override fun deserialize(
                json: JsonElement,
                typeOfT: Type,
                context: JsonDeserializationContext
            ): String? = if (json.isJsonPrimitive) json.asJsonPrimitive.asString else null
        })
        .create()

    // Retrofit 인스턴스 (지연 초기화)
    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            // JSON 파싱: 커스텀 Gson 컨버터 사용
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    // GoCampingApi 인터페이스 구현체
    val api: GoCampingApi by lazy {
        retrofit.create(GoCampingApi::class.java)
    }
}
