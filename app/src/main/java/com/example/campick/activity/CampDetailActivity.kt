package com.example.campick.activity

import android.app.Dialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.example.campick.R
import com.example.campick.adapter.DetailImageAdapter
import com.example.campick.adapter.GridImageAdapter
import com.example.campick.api.RetrofitClient
import com.example.campick.databinding.ActivityCampDetailBinding
import com.example.campick.databinding.DialogFullscreenImageBinding
import com.example.campick.db.FavoriteDbHelper
import com.example.campick.model.CampingItem
import com.google.android.material.chip.Chip

class CampDetailActivity : AppCompatActivity() {

    // ViewBinding: activity_camp_detail.xml → ActivityCampDetailBinding
    private lateinit var binding: ActivityCampDetailBinding
    private lateinit var dbHelper: FavoriteDbHelper

    // 현재 캠핑장 데이터 (API 로드 전에는 최소 정보로 초기화)
    // 백그라운드 스레드에서 쓰고 UI 스레드에서 읽으므로 @Volatile 필수
    @Volatile private var currentCamp: CampingItem? = null
    // 캠핑장 데이터 로딩 완료 여부 플래그 (백그라운드에서 설정)
    @Volatile private var isCampDataLoaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCampDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // DB 헬퍼 초기화
        dbHelper = FavoriteDbHelper(this)

        // 상태바 투명 처리 (사진과 자연스럽게 연결)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.TRANSPARENT

        setupInsets()

        // Intent에서 contentId와 name 추출
        val contentId = intent.getStringExtra("contentId") ?: ""
        val name = intent.getStringExtra("name") ?: ""

        // 이름 임시 표시 (API 로딩 전)
        if (name.isNotEmpty()) binding.tvName.text = name

        // ─────────────────────────────────────────
        // API 로딩 전, DB에서 즐겨찾기 초기 상태를 확인해
        // currentCamp를 미리 초기화한다.
        // 이로써 API 응답 전에 버튼을 눌러도 동작한다.
        // ─────────────────────────────────────────
        val initialFavorite = dbHelper.isFavorite(contentId)
        currentCamp = CampingItem(
            contentId = contentId,
            name = name,
            category = "",
            address = "",
            tel = "",
            reservationUrl = "",
            thumbnailUrl = "",
            doNm = "",
            sigunguNm = "",
            hasPet = false,
            hasShower = false,
            hasPool = false,
            hasElec = false,
            hasWifi = false,
            isFavorite = initialFavorite
        )
        // 초기 즐겨찾기 상태 UI 반영
        updateFavoriteUI(initialFavorite)

        // 뒤로가기 버튼
        binding.btnBack.setOnClickListener { finish() }

        // 하단 즐겨찾기 버튼 클릭 → 즐겨찾기 토글
        binding.btnFavoriteAction.setOnClickListener { toggleFavorite() }

        // ─────────────────────────────────────────
        // Intent로 전달된 CampingItem 전체 데이터 수신
        // 있는 경우 API 대기 없이 즉시 currentCamp 세팅하고 버튼을 활성화한다.
        // ─────────────────────────────────────────
        @Suppress("DEPRECATION")
        val campingItem = intent.getSerializableExtra("campingItem") as? CampingItem
        if (campingItem != null) {
            // DB 기준 즐겨찾기 상태를 유지하면서 전체 데이터 세팅
            currentCamp = campingItem.copy(isFavorite = initialFavorite)
            isCampDataLoaded = true
            bindCampData(currentCamp!!)
        }

        // 이미지 로딩 (상세 정보는 Intent로 수신했으므로 이미지만 로딩)
        if (contentId.isNotEmpty()) {
            loadCampData(contentId)
        }
    }

    // 시스템 인세트 처리: 툴바 오버레이 상단 패딩 + 하단 버튼 영역 네비바 패딩
    private fun setupInsets() {
        // 툴바 오버레이: 상태바 높이만큼 상단 패딩 추가
        ViewCompat.setOnApplyWindowInsetsListener(binding.toolbarOverlay) { view, insets ->
            val statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            view.setPadding(
                view.paddingLeft,
                statusBarHeight,
                view.paddingRight,
                view.paddingBottom
            )
            insets
        }
        // 하단 버튼 영역: 네비게이션 바 높이만큼 하단 패딩 추가
        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomActionArea) { view, insets ->
            val navBarHeight = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
            view.setPadding(0, 0, 0, navBarHeight)
            insets
        }
    }

    // ─────────────────────────────────────────────────────────
    // 캠핑장 이미지 로딩 (단일 백그라운드 스레드)
    //
    // 상세 정보(category, doNm 등)는 Intent로 전달받아 이미 세팅되어 있으므로
    // getImageList만 호출해 이미지 관련 UI를 처리한다.
    //
    // 1단계: 이미지 API → imageUrls 확보
    // 2단계: thumbnailUrl 보완 (firstImageUrl 없을 때 imageList 첫 번째로 대체)
    // 3단계: 이미지 UI 업데이트
    //
    // currentCamp를 백그라운드에서 갱신하므로 @Volatile 선언이 반드시 필요하다.
    // ─────────────────────────────────────────────────────────
    private fun loadCampData(contentId: String) {
        Thread {
            try {
                // ── 1단계: 이미지 목록 로딩 ──
                val imageResponse = RetrofitClient.api.getImageList(
                    serviceKey = RetrofitClient.API_KEY,
                    contentId = contentId
                ).execute()

                val imageUrls = imageResponse.body()
                    ?.response?.body?.items?.item
                    ?.map { it.imageUrl }
                    ?.take(10)
                    ?: emptyList()

                // ── 2단계: thumbnailUrl 보완 ──
                // basedList의 firstImageUrl이 비어있을 경우 imageList 첫 번째로 대체
                if (imageUrls.isNotEmpty() && currentCamp?.thumbnailUrl.isNullOrEmpty()) {
                    currentCamp = currentCamp?.copy(thumbnailUrl = imageUrls.first())
                    Log.d("CampDetail", "thumbnailUrl 보완: '${imageUrls.first()}'")
                }

                Log.d(
                    "CampDetail",
                    "최종 데이터 - category: '${currentCamp?.category}'" +
                    ", doNm: '${currentCamp?.doNm}'" +
                    ", thumbnailUrl: '${currentCamp?.thumbnailUrl}'"
                )

                // ── 3단계: 이미지 UI 업데이트 ──
                runOnUiThread {
                    setupViewPager(imageUrls)
                    setupPhotoGrid(imageUrls)
                }

            } catch (e: Exception) {
                Log.e("CampDetail", "데이터 로딩 실패: ${e.message}")
                runOnUiThread {
                    Toast.makeText(
                        this,
                        getString(R.string.error_load_fail),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }.start()
    }

    // 캠핑장 정보를 뷰에 바인딩
    private fun bindCampData(camp: CampingItem) {
        binding.tvCategory.text = camp.category
        binding.tvName.text = camp.name

        // 주소
        binding.tvAddress.text = camp.address.ifEmpty {
            listOf(camp.doNm, camp.sigunguNm)
                .filter { it.isNotEmpty() }.joinToString(" ")
        }

        // 전화번호 (없으면 행 숨김)
        if (camp.tel.isNotEmpty()) {
            binding.telRow.visibility = View.VISIBLE
            binding.tvTel.text = camp.tel
            binding.tvTel.setOnClickListener {
                // 전화 앱 연결 (CALL_PHONE 권한 불필요)
                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${camp.tel}")))
            }
        } else {
            binding.telRow.visibility = View.GONE
        }

        // 한 줄 소개 (있을 때만 표시)
        if (camp.lineIntro.isNotEmpty()) {
            binding.tvLineIntro.visibility = View.VISIBLE
            binding.tvLineIntro.text = camp.lineIntro
        }

        // 운영기간 (있을 때만 표시)
        if (camp.operDeCl.isNotEmpty()) {
            binding.operRow.visibility = View.VISIBLE
            binding.tvOperDe.text = camp.operDeCl
        }

        // 시설 정보 태그
        bindFacilities(camp)

        // 주변 환경 태그 (있을 때만 카드 표시)
        if (camp.themaEnvrnCl.isNotEmpty()) {
            binding.cardThema.visibility = View.VISIBLE
            val themas = camp.themaEnvrnCl.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            themas.forEach { label ->
                val chip = Chip(this).apply {
                    text = label
                    isCheckable = false
                    isClickable = false
                    chipBackgroundColor = ContextCompat.getColorStateList(
                        this@CampDetailActivity, R.color.colorChipBackground
                    )
                    setTextColor(
                        ContextCompat.getColor(this@CampDetailActivity, R.color.colorChipText)
                    )
                    textSize = 12f
                }
                binding.themaChipGroup.addView(chip)
            }
        }

        // 홈페이지 링크 (있을 때만 표시)
        if (camp.homepage.isNotEmpty()) {
            binding.homepageRow.visibility = View.VISIBLE
            binding.tvHomepage.setOnClickListener {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(camp.homepage)))
            }
        }

        // API 데이터 수신 후 즐겨찾기 UI 재동기화
        updateFavoriteUI(camp.isFavorite)
    }

    // 시설 태그를 ChipGroup에 동적으로 추가
    private fun bindFacilities(camp: CampingItem) {
        val facilities = buildList {
            if (camp.hasPet) add(getString(R.string.filter_pet))
            if (camp.hasShower) add(getString(R.string.filter_shower))
            if (camp.hasPool) add(getString(R.string.filter_pool))
            if (camp.hasElec) add(getString(R.string.filter_electric))
            if (camp.hasWifi) add(getString(R.string.filter_wifi))
        }

        if (facilities.isEmpty()) {
            binding.tvNoFacility.visibility = View.VISIBLE
            binding.facilityChipGroup.visibility = View.GONE
            return
        }

        binding.tvNoFacility.visibility = View.GONE
        binding.facilityChipGroup.visibility = View.VISIBLE
        binding.facilityChipGroup.removeAllViews()

        facilities.forEach { label ->
            val chip = Chip(this).apply {
                text = label
                isCheckable = false
                isClickable = false
                chipBackgroundColor = ContextCompat.getColorStateList(
                    this@CampDetailActivity, R.color.colorChipBackground
                )
                setTextColor(
                    ContextCompat.getColor(this@CampDetailActivity, R.color.colorChipText)
                )
                textSize = 12f
            }
            binding.facilityChipGroup.addView(chip)
        }
    }

    // ─────────────────────────────────────────
    // ViewPager2 이미지 슬라이드 세팅
    // ─────────────────────────────────────────
    private fun setupViewPager(imageUrls: List<String>) {
        if (imageUrls.isEmpty()) return

        binding.vpImages.adapter = DetailImageAdapter(imageUrls)
        createIndicators(imageUrls.size)

        binding.vpImages.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateIndicators(position)
            }
        })
    }

    // 인디케이터 점 동적 생성
    private fun createIndicators(count: Int) {
        binding.indicatorLayout.removeAllViews()
        if (count <= 1) {
            binding.indicatorLayout.visibility = View.GONE
            return
        }
        binding.indicatorLayout.visibility = View.VISIBLE

        val dotSize = (8 * resources.displayMetrics.density).toInt()
        val dotMargin = (4 * resources.displayMetrics.density).toInt()

        for (i in 0 until count) {
            val dot = View(this).apply {
                setBackgroundResource(
                    if (i == 0) R.drawable.dot_active else R.drawable.dot_inactive
                )
                layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
                    setMargins(dotMargin, 0, dotMargin, 0)
                }
            }
            binding.indicatorLayout.addView(dot)
        }
    }

    // 현재 페이지에 맞게 인디케이터 활성화
    private fun updateIndicators(position: Int) {
        for (i in 0 until binding.indicatorLayout.childCount) {
            binding.indicatorLayout.getChildAt(i)?.setBackgroundResource(
                if (i == position) R.drawable.dot_active else R.drawable.dot_inactive
            )
        }
    }

    // 사진 그리드 세팅 (2열 RecyclerView)
    private fun setupPhotoGrid(imageUrls: List<String>) {
        if (imageUrls.isEmpty()) return

        binding.cardPhotos.visibility = View.VISIBLE
        binding.rvPhotos.apply {
            adapter = GridImageAdapter(imageUrls) { url -> showFullscreenImage(url) }
            layoutManager = GridLayoutManager(this@CampDetailActivity, 2)
            isNestedScrollingEnabled = false
        }
    }

    // 전체화면 이미지 다이얼로그
    private fun showFullscreenImage(imageUrl: String) {
        val dialog = Dialog(this, R.style.Theme_Campick_FullscreenDialog)
        val dialogBinding = DialogFullscreenImageBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)

        Glide.with(this).load(imageUrl).placeholder(android.R.color.black)
            .into(dialogBinding.ivFullscreen)

        dialogBinding.btnCloseDialog.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    // ─────────────────────────────────────────
    // 즐겨찾기 토글 (하단 버튼 처리)
    // currentCamp가 null이거나 API 로딩 미완료 시 early return
    // ─────────────────────────────────────────
    private fun toggleFavorite() {
        val camp = currentCamp ?: return

        // isCampDataLoaded 플래그만으로 데이터 준비 여부 판단
        // category/address는 API 데이터 자체가 비어있는 경우가 많으므로 검증에서 제외
      //  if (!camp.isFavorite && !isCampDataLoaded) {
       //     Toast.makeText(this, "잠시 후 다시 시도해주세요", Toast.LENGTH_SHORT).show()
        //    return
        //}

        val isFav = camp.isFavorite
        Log.d(
            "CampDetail",
            "즐겨찾기 저장 - category: '${camp.category}'" +
            ", doNm: '${camp.doNm}'" +
            ", thumbnailUrl: '${camp.thumbnailUrl}'"
        )

        val success = if (isFav) {
            dbHelper.removeFavorite(camp.contentId)
        } else {
            dbHelper.addFavorite(camp)
        }

        if (success) {
            // 즐겨찾기 상태 반전 후 UI 갱신
            currentCamp = camp.copy(isFavorite = !isFav)
            updateFavoriteUI(!isFav)

            val message = if (isFav) "즐겨찾기에서 삭제되었습니다"
            else "즐겨찾기에 추가되었습니다"
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    // ─────────────────────────────────────────
    // 즐겨찾기 여부에 따라 하단 버튼 UI 갱신
    // - 활성: 회색 배경 + "즐겨찾기 해제"
    // - 비활성: 딥그린 배경 + "즐겨찾기에 추가"
    // ─────────────────────────────────────────
    private fun updateFavoriteUI(isFavorite: Boolean) {
        if (isFavorite) {
            // 즐겨찾기 활성 상태
            binding.btnFavoriteAction.text = getString(R.string.btn_remove_favorite)
            binding.btnFavoriteAction.backgroundTintList =
                ColorStateList.valueOf(Color.parseColor("#757575"))
        } else {
            // 즐겨찾기 비활성 상태
            binding.btnFavoriteAction.text = getString(R.string.btn_add_favorite)
            binding.btnFavoriteAction.backgroundTintList =
                ColorStateList.valueOf(Color.parseColor("#1B5E20"))
        }
    }
}
