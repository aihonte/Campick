package com.example.campick.adapter

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.campick.databinding.ItemDetailImageBinding

// ─────────────────────────────────────────────
// 캠핑장 상세화면 ViewPager2용 이미지 슬라이드 어댑터
// ─────────────────────────────────────────────
class DetailImageAdapter(
    private val imageUrls: List<String>
) : RecyclerView.Adapter<DetailImageAdapter.ImageViewHolder>() {

    inner class ImageViewHolder(val binding: ItemDetailImageBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder {
        val binding = ItemDetailImageBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ImageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        // Glide로 이미지 로딩 (없으면 연두색 플레이스홀더)
        Glide.with(holder.binding.ivDetailImage.context)
            .load(imageUrls[position])
            .placeholder(ColorDrawable(Color.parseColor("#E8F5E9")))
            .error(ColorDrawable(Color.parseColor("#E8F5E9")))
            .centerCrop()
            .into(holder.binding.ivDetailImage)
    }

    override fun getItemCount(): Int = imageUrls.size
}
