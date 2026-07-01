package com.example.campick.api

import com.google.gson.annotations.SerializedName

// ─────────────────────────────────────────────
// 이미지 조회 API 응답 래퍼
// ─────────────────────────────────────────────
data class ImageResponse(
    @SerializedName("response") val response: ImageResponseWrapper
)

data class ImageResponseWrapper(
    @SerializedName("body") val body: ImageBody
)

data class ImageBody(
    @SerializedName("items") val items: ImageItems?
)

data class ImageItems(
    @SerializedName("item") val item: List<ImageItem>?
)

// 캠핑장 이미지 단건 정보
data class ImageItem(
    // 캠핑장 고유 ID (basedList의 contentId와 매칭)
    @SerializedName("contentId") val contentId: String,
    // 이미지 URL
    @SerializedName("imageUrl") val imageUrl: String,
    // 이미지 등록 시각
    @SerializedName("createdtime") val createdtime: String
)
