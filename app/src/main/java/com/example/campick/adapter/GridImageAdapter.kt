package com.example.campick.adapter

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.campick.databinding.ItemGridImageBinding

// ─────────────────────────────────────────────
// 캠핑장 상세화면 사진 그리드용 RecyclerView 어댑터
// 최대 10장, 클릭 시 전체화면 팝업 콜백 호출
// ─────────────────────────────────────────────
class GridImageAdapter(
    imageUrls: List<String>,
    // 이미지 클릭 콜백: URL 전달 → 전체화면 팝업
    private val onImageClick: (String) -> Unit
) : RecyclerView.Adapter<GridImageAdapter.GridViewHolder>() {

    // 최대 10장으로 제한
    private val urls = imageUrls.take(10)

    inner class GridViewHolder(val binding: ItemGridImageBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GridViewHolder {
        val binding = ItemGridImageBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return GridViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GridViewHolder, position: Int) {
        val url = urls[position]

        // Glide로 이미지 로딩 (없으면 연두색 배경)
        Glide.with(holder.binding.ivGridImage.context)
            .load(url)
            .placeholder(ColorDrawable(Color.parseColor("#E8F5E9")))
            .error(ColorDrawable(Color.parseColor("#E8F5E9")))
            .centerCrop()
            .into(holder.binding.ivGridImage)

        // 클릭 시 전체화면 팝업
        holder.binding.root.setOnClickListener {
            onImageClick(url)
        }
    }

    override fun getItemCount(): Int = urls.size
}
