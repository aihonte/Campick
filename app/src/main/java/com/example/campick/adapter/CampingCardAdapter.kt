package com.example.campick.adapter

import android.content.res.Resources
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.campick.R
import com.example.campick.databinding.ItemCampingCardBinding
import com.example.campick.model.CampingItem

// ─────────────────────────────────────────────
// 캠핑장 목록 RecyclerView 어댑터
// ─────────────────────────────────────────────
class CampingCardAdapter(
    // 카드 클릭 → 상세화면 이동
    private val onItemClick: (CampingItem) -> Unit,
    // 하트 아이콘 클릭 → 즐겨찾기 토글
    private val onFavoriteClick: (CampingItem) -> Unit
) : RecyclerView.Adapter<CampingCardAdapter.ViewHolder>() {

    // 현재 표시 중인 캠핑장 목록
    private val items = mutableListOf<CampingItem>()

    // 편집 모드 여부 (즐겨찾기 화면에서 사용)
    private var isEditMode = false

    // 목록 전체 교체 후 UI 갱신
    fun updateList(newItems: List<CampingItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    // 편집 모드 전환: true → X 버튼 표시, false → 하트 아이콘 표시
    fun setEditMode(editMode: Boolean) {
        isEditMode = editMode
        notifyDataSetChanged()
    }

    inner class ViewHolder(val binding: ItemCampingCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        init {
            // 카드 전체 클릭 → 상세화면
            binding.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onItemClick(items[pos])
            }
            // 하트 아이콘 클릭 → 즐겨찾기 토글
            binding.ivFavorite.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onFavoriteClick(items[pos])
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCampingCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        with(holder.binding) {

            // 썸네일 이미지 로딩
            if (item.thumbnailUrl.isNotEmpty()) {
                placeholderView.visibility = View.GONE
                ivCampImage.visibility = View.VISIBLE
                Glide.with(root.context)
                    .load(item.thumbnailUrl)
                    .centerCrop()
                    .listener(object : com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable> {
                        override fun onLoadFailed(
                            e: com.bumptech.glide.load.engine.GlideException?,
                            model: Any?,
                            target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                            isFirstResource: Boolean
                        ): Boolean {
                            // 이미지 로딩 실패 시 플레이스홀더 표시
                            holder.binding.ivCampImage.visibility = View.GONE
                            holder.binding.placeholderView.visibility = View.VISIBLE
                            return true
                        }
                        override fun onResourceReady(
                            resource: android.graphics.drawable.Drawable,
                            model: Any,
                            target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                            dataSource: com.bumptech.glide.load.DataSource,
                            isFirstResource: Boolean
                        ): Boolean {
                            holder.binding.placeholderView.visibility = View.GONE
                            return false
                        }
                    })
                    .into(ivCampImage)
            } else {
                // 썸네일 URL 없으면 플레이스홀더 표시
                ivCampImage.visibility = View.GONE
                placeholderView.visibility = View.VISIBLE
            }

            // 카테고리 태그
            tvCategory.text = item.category

            // 캠핑장 이름
            tvName.text = item.name

            // 지역: 도 + 시군구 조합 (빈 값 제외)
            tvRegion.text = listOf(item.doNm, item.sigunguNm)
                .filter { it.isNotEmpty() }
                .joinToString(" ")

            // 시설 태그 동적 생성
            bindFacilityTags(facilityContainer, item)

            // 편집 모드: X 아이콘 / 일반 모드: 즐겨찾기 상태에 따라 하트 아이콘
            ivFavorite.setImageResource(
                when {
                    isEditMode -> R.drawable.ic_close
                    item.isFavorite -> R.drawable.ic_favorite
                    else -> R.drawable.ic_favorite_border
                }
            )
        }
    }

    override fun getItemCount(): Int = items.size

    // ─────────────────────────────────────────
    // 시설 태그 동적 생성
    // true인 시설만 TextView로 만들어 facilityContainer에 추가
    // ─────────────────────────────────────────
    private fun bindFacilityTags(container: LinearLayout, item: CampingItem) {
        container.removeAllViews() // 재사용 시 기존 태그 초기화

        // 보유 시설 목록 (true인 것만)
        val labels = buildList {
            if (item.hasPet) add("반려동물")
            if (item.hasShower) add("샤워실")
            if (item.hasPool) add("수영장")
            if (item.hasElec) add("전기")
            if (item.hasWifi) add("와이파이")
        }

        labels.forEach { label ->
            val tag = TextView(container.context).apply {
                text = label
                textSize = 9f
                setTextColor(Color.parseColor("#757575"))
                background = ContextCompat.getDrawable(context, R.drawable.bg_facility_tag)
                val hPad = dpToPx(6)
                val vPad = dpToPx(2)
                setPadding(hPad, vPad, hPad, vPad)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, dpToPx(4), 0) // 태그 사이 간격
                }
            }
            container.addView(tag)
        }
    }

    // dp → px 변환 (DisplayMetrics 기준)
    private fun dpToPx(dp: Int): Int =
        (dp * Resources.getSystem().displayMetrics.density).toInt()
}
