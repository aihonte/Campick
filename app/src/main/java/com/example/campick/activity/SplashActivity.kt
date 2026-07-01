package com.example.campick.activity

import android.app.ActivityOptions
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.example.campick.R
import com.example.campick.databinding.ActivitySplashBinding

class SplashActivity : AppCompatActivity() {

    // ViewBinding: activity_splash.xml → ActivitySplashBinding
    private lateinit var binding: ActivitySplashBinding

    // Handler를 멤버 변수로 보관해 onDestroy에서 반드시 정리
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupStatusBar()
        setupBackPress()
        startLogoAnimation()
        scheduleNavigation()
    }

    // 상태바를 딥그린 배경에 맞게 흰색 아이콘으로 설정
    private fun setupStatusBar() {
        window.statusBarColor = getColor(R.color.colorPrimary)
        // isAppearanceLightStatusBars = false → 상태바 아이콘이 흰색(라이트)으로 표시
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = false
    }

    // 스플래시 화면에서 뒤로가기 버튼 완전 비활성화
    private fun setupBackPress() {
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // 의도적으로 아무 동작도 하지 않음
                }
            }
        )
    }

    // 딥그린 레이어 페이드인으로 배경·로고 색상 전환 (800ms)
    private fun startLogoAnimation() {
        binding.layoutDark.animate()
            .alpha(1f)
            .setDuration(800L)
            .start()
    }

    // 1500ms 후 MainActivity로 전환 예약
    private fun scheduleNavigation() {
        handler.postDelayed({ navigateToMain() }, 1500L)
    }

    // MainActivity로 페이드 트랜지션과 함께 이동
    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java)
        // 커스텀 전환 애니메이션 (다음화면 fade_in, 현재화면 fade_out)
        val options = ActivityOptions.makeCustomAnimation(
            this,
            R.anim.fade_in,
            R.anim.fade_out
        )
        startActivity(intent, options.toBundle())
        finish() // 스플래시는 백스택에서 제거
    }

    override fun onDestroy() {
        super.onDestroy()
        // 액티비티 소멸 시 미실행 Handler 콜백 제거 → 메모리 누수 방지
        handler.removeCallbacksAndMessages(null)
    }
}
