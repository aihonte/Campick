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
import com.example.campick.api.RetrofitClient
import com.example.campick.databinding.ActivityMainBinding
import com.example.campick.db.FavoriteDbHelper
import com.example.campick.model.CampingItem
import com.example.campick.model.toModel
import com.google.android.material.chip.Chip

class MainActivity : AppCompatActivity() {

    // ViewBinding: activity_main.xml → ActivityMainBinding
    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: CampingCardAdapter
    private lateinit var dbHelper: FavoriteDbHelper

    // 지역 필터 기준 API 응답 원본 목록
    private var originalList = listOf<CampingItem>()
    // 현재 선택된 지역 (기본: 전체)
    private var selectedRegion = "전체"
    // 현재 선택된 카테고리 (기본: 전체)
    private var selectedCategory = "전체"

    // 페이징 관련 변수
    private var currentPage = 1
    private val pageSize = 20
    private var isLoading = false
    private var hasMoreData = true
    private var totalCount = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // edge-to-edge 비활성화 → 시스템이 알아서 BottomNav 위치 처리
        WindowCompat.setDecorFitsSystemWindows(window, true)

        dbHelper = FavoriteDbHelper(this)

        setupStatusBar()
        setupRecyclerView()
        setupChips()
        setupBottomNavigation()
        setupSearch()
        loadCampingData()
    }

    // FavoritesActivity에서 돌아올 때 즐겨찾기 상태 갱신
    override fun onResume() {
        super.onResume()
        if (originalList.isNotEmpty()) {
            refreshFavoriteStatus()
        }
    }

    // 흰색 헤더 배경 → 상태바 아이콘 어두운 색으로 설정
    private fun setupStatusBar() {
        // API 35에서 statusBarColor가 deprecated됨
        // edge-to-edge 전환 전까지 suppress로 경고 억제
        @Suppress("DEPRECATION")
        window.statusBarColor = getColor(R.color.colorSurface)
        // isAppearanceLightStatusBars=true → 어두운 아이콘 (흰색 배경에서 가시성 확보)
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = true
    }

    // RecyclerView + 어댑터 초기화
    private fun setupRecyclerView() {
        adapter = CampingCardAdapter(
            onItemClick = { item ->
                // 캠핑장 카드 클릭 → 상세 화면 이동
                // campingItem 전체를 전달해 상세화면에서 API 재호출 없이 즉시 데이터 사용
                val intent = Intent(this, CampDetailActivity::class.java).apply {
                    putExtra("contentId", item.contentId)
                    putExtra("name", item.name)
                    putExtra("campingItem", item)
                }
                startActivity(intent)
            },
            onFavoriteClick = { item ->
                toggleFavorite(item)
            }
        )
        binding.recyclerView.apply {
            adapter = this@MainActivity.adapter
            layoutManager = LinearLayoutManager(this@MainActivity)
            isNestedScrollingEnabled = false // NestedScrollView와 충돌 방지
        }

        // NestedScrollView 스크롤 감지 (RecyclerView는 isNestedScrollingEnabled=false라 직접 감지 불가)
        // 페이징 트리거 + FAB 표시/숨김 처리
        binding.nestedScrollView.setOnScrollChangeListener { v, _, scrollY, _, _ ->
            val view = v as androidx.core.widget.NestedScrollView

            // 스크롤이 하단 100px 이내에 도달하면 다음 페이지 로드
            if (!isLoading && hasMoreData &&
                scrollY >= view.getChildAt(0).measuredHeight - view.measuredHeight - 100
            ) {
                loadMoreCampingData()
            }

            // 300px 이상 스크롤 시 FAB 표시 (페이드인), 그 이하에서는 숨김 (페이드아웃)
            if (scrollY > 300) {
                if (binding.fabScrollTop.visibility != View.VISIBLE) {
                    binding.fabScrollTop.visibility = View.VISIBLE
                    binding.fabScrollTop.animate().alpha(1f).setDuration(200).start()
                }
            } else {
                binding.fabScrollTop.animate().alpha(0f).setDuration(200)
                    .withEndAction { binding.fabScrollTop.visibility = View.GONE }
                    .start()
            }
        }

        // FAB 클릭 시 맨 위로 부드럽게 스크롤
        binding.fabScrollTop.setOnClickListener {
            binding.nestedScrollView.smoothScrollTo(0, 0)
        }
    }

    // 지역 / 카테고리 칩 선택 리스너 설정
    private fun setupChips() {
        // 지역 칩: 변경 시 API 재호출 (전체 → basedList, 특정 지역 → searchList)
        binding.regionChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedIds.first())
            selectedRegion = chip.text.toString()
            // 지역 변경 시 페이지 초기화 후 재로드
            currentPage = 1
            hasMoreData = true
            originalList = emptyList()
            loadCampingData()
        }

        // 카테고리 칩: API 호출 없이 현재 목록에서 필터링
        binding.categoryChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedIds.first())
            selectedCategory = chip.text.toString()
            applyFilters()
        }
    }

    // 하단 네비게이션 탭 전환 처리
    private fun setupBottomNavigation() {
        // 홈 탭 기본 선택 상태로 초기화
        binding.ivNavHome.imageTintList =
            android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#1B5E20"))
        binding.tvNavHome.setTextColor(
            android.graphics.Color.parseColor("#1B5E20"))
        binding.ivNavFavorites.imageTintList =
            android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#BDBDBD"))
        binding.tvNavFavorites.setTextColor(
            android.graphics.Color.parseColor("#BDBDBD"))

        // 홈 탭 클릭 (현재 화면이므로 선택 상태만 변경)
        binding.btnNavHome.setOnClickListener {
            binding.ivNavHome.imageTintList =
                android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.parseColor("#1B5E20"))
            binding.tvNavHome.setTextColor(
                android.graphics.Color.parseColor("#1B5E20"))
            binding.ivNavFavorites.imageTintList =
                android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.parseColor("#BDBDBD"))
            binding.tvNavFavorites.setTextColor(
                android.graphics.Color.parseColor("#BDBDBD"))
        }

        // 즐겨찾기 탭 클릭 → FavoritesActivity 이동
        binding.btnNavFavorites.setOnClickListener {
            startActivity(Intent(this, FavoritesActivity::class.java))
        }
    }

    // 검색창 클릭 → SearchResultsActivity 이동 (현재 지역 선택값 함께 전달)
    private fun setupSearch() {
        binding.cardSearch.setOnClickListener {
            // 검색창은 항상 빈 상태로 시작
            // 지역 필터는 홈 화면에서만 적용, 검색은 독립적으로 동작
            val intent = Intent(this, SearchResultsActivity::class.java).apply {
                putExtra("keyword", "")
                putExtra("region", "전체")
            }
            startActivity(intent)
        }
    }

    // ─────────────────────────────────────────
    // 캠핑장 목록 API 로딩 - 1페이지 초기 로드
    // 백그라운드 스레드에서 실행, 결과는 runOnUiThread로 반영
    // ─────────────────────────────────────────
    private fun loadCampingData() {
        // 페이지 변수 초기화
        currentPage = 1
        hasMoreData = true
        originalList = emptyList()

        binding.progressBar.visibility = View.VISIBLE

        Thread {
            try {
                // 지역 필터는 클라이언트에서 처리하므로 항상 basedList 호출
                val call = RetrofitClient.api.getBasedList(
                    serviceKey = RetrofitClient.API_KEY,
                    numOfRows = pageSize,
                    pageNo = 1
                )

                val response = call.execute()
                // 전체 데이터 수 저장 (hasMoreData 판단 기준)
                totalCount = response.body()?.response?.body?.totalCount ?: 0

                val rawItems = response.body()
                    ?.response?.body?.items?.item
                    ?.map { it.toModel() }
                    ?: emptyList()

                // DB 즐겨찾기 상태를 목록에 반영
                val favoriteIds = dbHelper.getAllFavorites()
                    .map { it.contentId }.toSet()
                originalList = rawItems.map { item ->
                    item.copy(isFavorite = item.contentId in favoriteIds)
                }

                // 로드된 수가 전체보다 적으면 다음 페이지 존재
                hasMoreData = originalList.size < totalCount

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    applyFilters()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(
                        this,
                        getString(R.string.error_load_fail),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }.start()
    }

    // ─────────────────────────────────────────
    // 다음 페이지 추가 로드 (기존 목록에 append)
    // ─────────────────────────────────────────
    private fun loadMoreCampingData() {
        if (isLoading || !hasMoreData) return
        isLoading = true

        // 하단 로딩 인디케이터 표시
        runOnUiThread { binding.progressBarBottom.visibility = View.VISIBLE }

        Thread {
            try {
                val nextPage = currentPage + 1
                val response = RetrofitClient.api.getBasedList(
                    serviceKey = RetrofitClient.API_KEY,
                    numOfRows = pageSize,
                    pageNo = nextPage
                ).execute()

                val newItems = response.body()
                    ?.response?.body?.items?.item
                    ?.map { it.toModel() }
                    ?: emptyList()

                if (newItems.isEmpty()) {
                    hasMoreData = false
                } else {
                    currentPage = nextPage
                    val favoriteIds = dbHelper.getAllFavorites()
                        .map { it.contentId }.toSet()
                    val newItemsWithFav = newItems.map { item ->
                        item.copy(isFavorite = item.contentId in favoriteIds)
                    }
                    // 기존 목록에 추가(append)
                    originalList = originalList + newItemsWithFav
                    hasMoreData = originalList.size < totalCount
                }

                runOnUiThread {
                    binding.progressBarBottom.visibility = View.GONE
                    isLoading = false
                    applyFilters()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBarBottom.visibility = View.GONE
                    isLoading = false
                }
            }
        }.start()
    }

    // 선택된 지역·카테고리로 originalList를 필터링 후 어댑터 갱신
    private fun applyFilters() {
        var filtered = originalList

        // 지역 필터 적용 (doNm 기준)
        // 지역 칩 텍스트와 API doNm 매핑
        if (selectedRegion != "전체") {
            val regionMap = mapOf(
                "강원" to "강원",
                "경기" to "경기",
                "충청" to listOf("충청북도", "충청남도", "충북", "충남"),
                "전라" to listOf("전라북도", "전라남도", "전북", "전남"),
                "경상" to listOf("경상북도", "경상남도", "경북", "경남"),
                "제주" to "제주"
            )
            val regionKeywords = when (val mapped = regionMap[selectedRegion]) {
                is String -> listOf(mapped)
                is List<*> -> mapped.map { it.toString() }
                else -> listOf(selectedRegion)
            }
            filtered = filtered.filter { item ->
                regionKeywords.any { keyword ->
                    item.doNm.contains(keyword)
                }
            }
        }

        // 카테고리 필터 적용
        // 칩 텍스트 → API induty 실제값 매핑
        if (selectedCategory != "전체") {
            val categoryKeywords = when (selectedCategory) {
                "일반야영장" -> listOf("일반야영장")
                "오토캠핑"   -> listOf("자동차야영장", "오토캠핑장", "오토캠핑")
                "글램핑"     -> listOf("글램핑")
                "카라반"     -> listOf("카라반")
                else         -> listOf(selectedCategory)
            }
            filtered = filtered.filter { item ->
                categoryKeywords.any { keyword ->
                    // 글램핑/카라반은 API 데이터 분류 한계로 인해
                    // category 필드뿐 아니라 name 필드도 함께 확인
                    item.category.contains(keyword) || item.name.contains(keyword)
                }
            }
        }

        adapter.updateList(filtered)

        // 결과 없을 때 빈 화면 표시
        if (filtered.isEmpty()) {
            binding.recyclerView.visibility = View.GONE
            binding.emptyView.visibility = View.VISIBLE
        } else {
            binding.recyclerView.visibility = View.VISIBLE
            binding.emptyView.visibility = View.GONE
        }
    }

    // 즐겨찾기 추가/제거 토글
    private fun toggleFavorite(item: CampingItem) {
        val success = if (item.isFavorite) {
            dbHelper.removeFavorite(item.contentId)
        } else {
            dbHelper.addFavorite(item)
        }
        if (success) {
            // originalList에서 해당 항목의 isFavorite만 반전
            originalList = originalList.map { camp ->
                if (camp.contentId == item.contentId) camp.copy(isFavorite = !item.isFavorite)
                else camp
            }
            applyFilters()
        }
    }

    // FavoritesActivity 복귀 시 DB 기준으로 즐겨찾기 상태 재동기화
    private fun refreshFavoriteStatus() {
        val favoriteIds = dbHelper.getAllFavorites()
            .map { it.contentId }.toSet()
        originalList = originalList.map { item ->
            item.copy(isFavorite = item.contentId in favoriteIds)
        }
        applyFilters()
    }
}
