package com.example.campick.activity

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campick.R
import com.example.campick.adapter.CampingCardAdapter
import com.example.campick.databinding.ActivityFavoritesBinding
import com.example.campick.db.FavoriteDbHelper
import com.example.campick.model.CampingItem

class FavoritesActivity : AppCompatActivity() {

    // ViewBinding: activity_favorites.xml → ActivityFavoritesBinding
    private lateinit var binding: ActivityFavoritesBinding
    private lateinit var adapter: CampingCardAdapter
    private lateinit var dbHelper: FavoriteDbHelper

    // 현재 편집 모드 여부
    private var isEditMode = false

    // 현재 표시 중인 즐겨찾기 목록 (삭제 연산용 복사본 유지)
    private var currentList = mutableListOf<CampingItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFavoritesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = FavoriteDbHelper(this)

        // 상태바: 흰색 배경 + 어두운 아이콘
        @Suppress("DEPRECATION")
        window.statusBarColor = getColor(R.color.colorSurface)
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = true

        setupRecyclerView()
        setupEditButton()
        setupBottomNavigation()
        setupEmptyViewButton()
        loadFavorites()
    }

    // CampDetailActivity에서 즐겨찾기 변경 후 복귀 시 목록 갱신
    override fun onResume() {
        super.onResume()
        loadFavorites()
    }

    // RecyclerView + 어댑터 초기화
    private fun setupRecyclerView() {
        adapter = CampingCardAdapter(
            onItemClick = { item ->
                // 카드 클릭 → 상세 화면 이동
                val intent = Intent(this, CampDetailActivity::class.java).apply {
                    putExtra("contentId", item.contentId)
                    putExtra("name", item.name)
                    // 즐겨찾기 상세화면에서 카테고리/지역/시설 정보가 정상 표시되도록
                    // CampingItem 전체 데이터 전달
                    putExtra("campingItem", item)
                }
                startActivity(intent)
            },
            onFavoriteClick = { item ->
                // 하트/X 버튼 클릭 → 즐겨찾기 해제
                removeFavorite(item)
            }
        )
        binding.recyclerView.apply {
            adapter = this@FavoritesActivity.adapter
            layoutManager = LinearLayoutManager(this@FavoritesActivity)
            isNestedScrollingEnabled = false
        }
    }

    // 편집/완료 버튼 토글
    private fun setupEditButton() {
        binding.btnEdit.setOnClickListener {
            isEditMode = !isEditMode
            // 버튼 텍스트 전환: 편집 ↔ 완료
            binding.btnEdit.text = if (isEditMode) "완료" else "편집"
            // 어댑터에 편집 모드 전달 (X 아이콘 ↔ 하트 아이콘)
            adapter.setEditMode(isEditMode)
        }
    }

    // 하단 네비게이션 탭 처리
    private fun setupBottomNavigation() {
        // 즐겨찾기 탭 기본 선택 상태로 초기화
        binding.ivNavHome.imageTintList =
            android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#BDBDBD"))
        binding.tvNavHome.setTextColor(
            android.graphics.Color.parseColor("#BDBDBD"))
        binding.ivNavFavorites.imageTintList =
            android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#1B5E20"))
        binding.tvNavFavorites.setTextColor(
            android.graphics.Color.parseColor("#1B5E20"))

        // 홈 탭 클릭 → MainActivity로 복귀
        binding.btnNavHome.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            finish()
        }

        // 즐겨찾기 탭 클릭 (현재 화면이므로 무시)
        binding.btnNavFavorites.setOnClickListener { }
    }

    // 빈 화면의 "홈으로 가기" 버튼
    private fun setupEmptyViewButton() {
        binding.btnGoHome.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            finish()
        }
    }

    // DB에서 즐겨찾기 목록 로드 후 UI 반영
    private fun loadFavorites() {
        val items = dbHelper.getAllFavorites()
        currentList = items.toMutableList()
        adapter.updateList(currentList)
        updateEmptyView()
    }

    // ─────────────────────────────────────────
    // 즐겨찾기 해제: DB에서 삭제 → 목록 갱신
    // ─────────────────────────────────────────
    private fun removeFavorite(item: CampingItem) {
        val success = dbHelper.removeFavorite(item.contentId)
        if (success) {
            // 목록에서 즉시 제거
            currentList.removeAll { it.contentId == item.contentId }
            adapter.updateList(currentList)
            updateEmptyView()

            Toast.makeText(this, "즐겨찾기에서 삭제되었습니다", Toast.LENGTH_SHORT).show()

            // 목록이 비면 편집 모드 자동 종료
            if (currentList.isEmpty() && isEditMode) {
                isEditMode = false
                binding.btnEdit.text = "편집"
                adapter.setEditMode(false)
            }
        }
    }

    // 목록 빈 여부에 따라 RecyclerView / 빈 화면 전환
    private fun updateEmptyView() {
        val isEmpty = currentList.isEmpty()
        binding.recyclerView.visibility = if (isEmpty) View.GONE else View.VISIBLE
        binding.emptyView.visibility = if (isEmpty) View.VISIBLE else View.GONE
        // 목록 없으면 편집 버튼 숨김
        binding.btnEdit.visibility = if (isEmpty) View.INVISIBLE else View.VISIBLE
    }
}
