package com.example.campick.activity

import android.content.Context
import android.util.Log
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campick.R
import com.example.campick.adapter.CampingCardAdapter
import com.example.campick.api.RetrofitClient
import com.example.campick.databinding.ActivitySearchResultsBinding
import com.example.campick.db.FavoriteDbHelper
import com.example.campick.model.CampingItem
import com.example.campick.model.toModel
import com.google.android.material.chip.Chip

class SearchResultsActivity : AppCompatActivity() {

    // ViewBinding: activity_search_results.xml → ActivitySearchResultsBinding
    private lateinit var binding: ActivitySearchResultsBinding
    private lateinit var adapter: CampingCardAdapter
    private lateinit var dbHelper: FavoriteDbHelper

    // API 응답 원본 목록 (필터/정렬 기준)
    private var originalList = listOf<CampingItem>()
    // 현재 활성 검색어
    private var currentKeyword = ""
    // 현재 활성 지역
    private var currentRegion = "전체"
    // 선택된 시설 필터 (다중 선택)
    private val selectedFilters = mutableSetOf<String>()
    // 현재 정렬 기준
    private var selectedSort = "이름순"

    // 페이징 관련 변수
    private var currentPage = 1
    private val pageSize = 20
    private var isLoading = false
    private var hasMoreData = true
    private var totalCount = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchResultsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = FavoriteDbHelper(this)

        // Intent로 전달받은 검색어 및 지역 추출
        currentKeyword = intent.getStringExtra("keyword") ?: ""
        currentRegion = intent.getStringExtra("region") ?: "전체"

        setupStatusBar()
        setupRecyclerView()
        setupSearchInput()
        setupFilters()
        setupSort()
        initSearchDisplay()
        loadSearchData(currentKeyword, currentRegion)
    }

    // 즐겨찾기 상태 갱신 (CampDetailActivity에서 복귀 시)
    override fun onResume() {
        super.onResume()
        if (originalList.isNotEmpty()) refreshFavoriteStatus()
    }

    // 흰색 배경 → 어두운 상태바 아이콘
    private fun setupStatusBar() {
        window.statusBarColor = getColor(R.color.colorSurface)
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
            onFavoriteClick = { item -> toggleFavorite(item) }
        )
        binding.recyclerView.apply {
            adapter = this@SearchResultsActivity.adapter
            layoutManager = LinearLayoutManager(this@SearchResultsActivity)
            isNestedScrollingEnabled = false
        }

        // NestedScrollView 스크롤 감지 (RecyclerView는 isNestedScrollingEnabled=false라 직접 감지 불가)
        // 페이징 트리거 + FAB 표시/숨김 처리
        binding.nestedScrollView.setOnScrollChangeListener { v, _, scrollY, _, _ ->
            val view = v as androidx.core.widget.NestedScrollView

            // 스크롤이 하단 100px 이내에 도달하면 다음 페이지 로드
            if (!isLoading && hasMoreData &&
                scrollY >= view.getChildAt(0).measuredHeight - view.measuredHeight - 100
            ) {
                loadMoreData()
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

    // 검색창 초기값 설정 및 버튼 리스너
    private fun setupSearchInput() {
        // 뒤로가기 버튼
        binding.btnBack.setOnClickListener { finish() }

        // 툴바 재검색 아이콘 → 검색창에 포커스
        binding.btnSearchIcon.setOnClickListener {
            binding.etSearch.requestFocus()
            showKeyboard()
        }

        // 입력 변화 감지: X 버튼 표시/숨김
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                binding.btnClear.visibility =
                    if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // IME 검색 액션 (키보드 검색 버튼)
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                true
            } else false
        }

        // X 버튼 → 입력 초기화
        binding.btnClear.setOnClickListener {
            binding.etSearch.setText("")
            binding.etSearch.requestFocus()
        }
    }

    // 검색어 + 제목 초기 표시 설정
    private fun initSearchDisplay() {
        when {
            currentKeyword.isNotEmpty() -> {
                binding.etSearch.setText(currentKeyword)
                binding.tvSearchTitle.text = currentKeyword
            }
            currentRegion != "전체" -> {
                binding.tvSearchTitle.text = "${currentRegion} 캠핑장"
            }
            else -> {
                binding.tvSearchTitle.text = "캠핑장 검색"
            }
        }
        // 커서를 텍스트 끝에 위치
        binding.etSearch.setSelection(binding.etSearch.text.length)
    }

    // 시설 필터 칩 리스너 (다중 선택)
    private fun setupFilters() {
        binding.filterChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            selectedFilters.clear()
            checkedIds.forEach { id ->
                val chip = group.findViewById<Chip>(id)
                selectedFilters.add(chip.text.toString())
            }
            applyFiltersAndSort()
        }
    }

    // 정렬 칩 리스너 (단일 선택)
    private fun setupSort() {
        binding.sortChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedIds.first())
            selectedSort = chip.text.toString()
            applyFiltersAndSort()
        }
    }

    // 검색창 입력 실행
    private fun performSearch() {
        val keyword = binding.etSearch.text.toString().trim()
        if (keyword.isNotEmpty()) {
            currentKeyword = keyword
            currentRegion = "전체" // 새 검색어가 있으면 지역 필터 초기화
            // 새 검색 시 페이지 초기화
            currentPage = 1
            hasMoreData = true
            binding.tvSearchTitle.text = keyword
            hideKeyboard()
            loadSearchData(currentKeyword, currentRegion)
        }
    }

    // ─────────────────────────────────────────
    // 검색 API 로딩 (백그라운드 스레드) - 1페이지 초기 로드
    // keyword > region > basedList 우선순위로 분기
    // ─────────────────────────────────────────
    private fun loadSearchData(keyword: String, region: String) {
        // 페이지 변수 초기화
        currentPage = 1
        hasMoreData = true
        originalList = emptyList()

        // 로딩 시작: 결과 영역 숨기고 인디케이터 표시
        binding.progressBar.visibility = View.VISIBLE
        binding.recyclerView.visibility = View.GONE
        binding.tvResultCount.visibility = View.GONE
        binding.emptyView.visibility = View.GONE

        Thread {
            try {
                val call = when {
                    keyword.isNotEmpty() ->
                        RetrofitClient.api.searchCamping(
                            serviceKey = RetrofitClient.API_KEY,
                            numOfRows = pageSize,
                            pageNo = 1,
                            keyword = keyword
                        )
                    region != "전체" ->
                        RetrofitClient.api.searchCamping(
                            serviceKey = RetrofitClient.API_KEY,
                            numOfRows = pageSize,
                            pageNo = 1,
                            keyword = region
                        )
                    else ->
                        RetrofitClient.api.getBasedList(
                            serviceKey = RetrofitClient.API_KEY,
                            numOfRows = pageSize,
                            pageNo = 1
                        )
                }

                val response = call.execute()
                // 전체 데이터 수 저장 (hasMoreData 판단 기준)
                totalCount = response.body()?.response?.body?.totalCount ?: 0

                val rawItems = response.body()
                    ?.response?.body?.items?.item
                    ?.map { it.toModel() }
                    ?: emptyList()

                // DB에서 즐겨찾기 상태 반영
                val favoriteIds = dbHelper.getAllFavorites()
                    .map { it.contentId }.toSet()
                originalList = rawItems.map { item ->
                    item.copy(isFavorite = item.contentId in favoriteIds)
                }

                // 로드된 수가 전체보다 적으면 다음 페이지 존재
                hasMoreData = originalList.size < totalCount

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    applyFiltersAndSort()
                }
            } catch (e: Exception) {
                Log.e("SearchResults", "API 호출 실패: ${e.message}")
                // 검색 결과 없음으로 처리 (에러 토스트 대신 빈 화면 표시)
                originalList = emptyList()
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    applyFiltersAndSort()
                }
            }
        }.start()
    }

    // ─────────────────────────────────────────
    // 다음 페이지 추가 로드 (기존 목록에 append)
    // ─────────────────────────────────────────
    private fun loadMoreData() {
        if (isLoading || !hasMoreData) return
        isLoading = true

        // 하단 로딩 인디케이터 표시
        runOnUiThread { binding.progressBarBottom.visibility = View.VISIBLE }

        Thread {
            try {
                val nextPage = currentPage + 1
                val call = when {
                    currentKeyword.isNotEmpty() ->
                        RetrofitClient.api.searchCamping(
                            serviceKey = RetrofitClient.API_KEY,
                            numOfRows = pageSize,
                            pageNo = nextPage,
                            keyword = currentKeyword
                        )
                    else ->
                        RetrofitClient.api.getBasedList(
                            serviceKey = RetrofitClient.API_KEY,
                            numOfRows = pageSize,
                            pageNo = nextPage
                        )
                }

                val response = call.execute()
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
                    applyFiltersAndSort()
                }
            } catch (e: Exception) {
                Log.e("SearchResults", "추가 로드 실패: ${e.message}")
                runOnUiThread {
                    binding.progressBarBottom.visibility = View.GONE
                    isLoading = false
                }
            }
        }.start()
    }

    // ─────────────────────────────────────────
    // 시설 필터 + 정렬 적용 후 어댑터 갱신
    // 시설 필터는 AND 조건 (선택한 항목 모두 보유한 캠핑장만 표시)
    // ─────────────────────────────────────────
    private fun applyFiltersAndSort() {
        var result = originalList

        // 시설 필터 적용 (선택된 것이 없으면 전체)
        if (selectedFilters.contains(getString(R.string.filter_pet)))
            result = result.filter { it.hasPet }
        if (selectedFilters.contains(getString(R.string.filter_shower)))
            result = result.filter { it.hasShower }
        if (selectedFilters.contains(getString(R.string.filter_pool)))
            result = result.filter { it.hasPool }
        if (selectedFilters.contains(getString(R.string.filter_electric)))
            result = result.filter { it.hasElec }
        if (selectedFilters.contains(getString(R.string.filter_wifi)))
            result = result.filter { it.hasWifi }

        // 정렬 적용
        result = when (selectedSort) {
            // 이름 오름차순 (가→하)
            getString(R.string.sort_name) -> result.sortedBy { it.name }
            // 이름 내림차순 (하→가)
            getString(R.string.sort_rating) -> result.sortedByDescending { it.name }
            else -> result
        }

        adapter.updateList(result)

        // 결과 수 업데이트
        binding.tvResultCount.text = "검색 결과 ${result.size}개"
        binding.tvResultCount.visibility = View.VISIBLE

        // 빈 화면 / 목록 표시 전환
        if (result.isEmpty()) {
            binding.recyclerView.visibility = View.GONE
            binding.emptyView.visibility = View.VISIBLE
        } else {
            binding.recyclerView.visibility = View.VISIBLE
            binding.emptyView.visibility = View.GONE
        }
    }

    // 즐겨찾기 토글
    private fun toggleFavorite(item: CampingItem) {
        val success = if (item.isFavorite) {
            dbHelper.removeFavorite(item.contentId)
        } else {
            dbHelper.addFavorite(item)
        }
        if (success) {
            originalList = originalList.map { camp ->
                if (camp.contentId == item.contentId) camp.copy(isFavorite = !item.isFavorite)
                else camp
            }
            applyFiltersAndSort()
        }
    }

    // 즐겨찾기 상태 DB 기준 재동기화
    private fun refreshFavoriteStatus() {
        val favoriteIds = dbHelper.getAllFavorites()
            .map { it.contentId }.toSet()
        originalList = originalList.map { item ->
            item.copy(isFavorite = item.contentId in favoriteIds)
        }
        applyFiltersAndSort()
    }

    // 소프트 키보드 표시
    private fun showKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(binding.etSearch, InputMethodManager.SHOW_IMPLICIT)
    }

    // 소프트 키보드 숨김
    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.etSearch.windowToken, 0)
    }
}
