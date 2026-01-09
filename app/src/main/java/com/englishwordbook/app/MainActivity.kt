package com.englishwordbook.app

import android.app.AlertDialog
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.viewpager2.widget.ViewPager2
import com.englishwordbook.app.adapter.ViewPagerAdapter
import com.englishwordbook.app.databinding.ActivityMainBinding
import com.englishwordbook.app.fragment.MemorizedWordsFragment
import com.englishwordbook.app.viewmodel.WordViewModel
import com.englishwordbook.app.viewmodel.WordViewModelFactory
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.AdListener
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import android.widget.LinearLayout

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewPager: ViewPager2
    private lateinit var tabLayout: TabLayout
    private lateinit var viewModel: WordViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // WindowInsets 처리: 시스템 UI(상태바, 네비게이션 바) 영역을 피하도록 설정
        setupWindowInsets()

        // Toolbar를 액션바로 설정 (NoActionBar 테마 사용 중이므로 안전)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(true)

        // ViewModel 초기화 (Fragment와 동일한 인스턴스 공유)
        viewModel = ViewModelProvider(this, WordViewModelFactory(application))[WordViewModel::class.java]

        viewPager = binding.viewPager
        tabLayout = binding.tabs

        val adapter = ViewPagerAdapter(this)
        viewPager.adapter = adapter

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> getString(R.string.tab_recommend)
                1 -> getString(R.string.tab_memorized)
                else -> ""
            }
        }.attach()

        // ViewPager 페이지 변경 시 메뉴 업데이트
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                invalidateOptionsMenu() // 메뉴 갱신
            }
        })
        
        // AdMob 초기화 및 광고 로드
        MobileAds.initialize(this) {}
        loadAd()
    }
    
    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            
            // 하단 광고가 네비게이션 바에 가려지지 않도록 하단 마진 추가
            val bottomPadding = systemBars.bottom
            
            // 광고 배너에 네비게이션 바 높이만큼 하단 마진 추가
            val adViewParams = binding.adView.layoutParams as LinearLayout.LayoutParams
            adViewParams.bottomMargin = bottomPadding
            binding.adView.layoutParams = adViewParams
            
            insets
        }
    }
    
    private fun loadAd() {
        val adView: AdView = binding.adView
        // 광고는 항상 공간을 차지하도록 설정 (로드 실패 시에도)
        adView.visibility = android.view.View.VISIBLE
        
        val adRequest = AdRequest.Builder().build()
        adView.adListener = object : AdListener() {
            override fun onAdLoaded() {
                adView.visibility = android.view.View.VISIBLE
            }
            
            override fun onAdFailedToLoad(adError: LoadAdError) {
                // 광고 로드 실패 시에도 공간은 유지 (다른 콘텐츠와 겹치지 않도록)
                adView.visibility = android.view.View.INVISIBLE
            }
        }
        adView.loadAd(adRequest)
    }
    
    override fun onPause() {
        super.onPause()
        binding.adView.pause()
    }
    
    override fun onResume() {
        super.onResume()
        binding.adView.resume()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        binding.adView.destroy()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {
        // 현재 탭에 따라 메뉴 아이템 표시/숨김
        val refreshItem = menu?.findItem(R.id.menu_refresh)
        val refreshMemorizedItem = menu?.findItem(R.id.menu_refresh_memorized)
        val resetItem = menu?.findItem(R.id.menu_reset)

        when (viewPager.currentItem) {
            0 -> { // 추천 단어 탭
                refreshItem?.isVisible = true
                refreshMemorizedItem?.isVisible = false
                resetItem?.isVisible = false
            }
            1 -> { // 암기한 단어 탭
                refreshItem?.isVisible = false
                refreshMemorizedItem?.isVisible = false  // 새로고침 버튼 숨김
                resetItem?.isVisible = true
            }
        }

        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_refresh -> {
                // 추천 단어 갱신
                viewModel.loadRecommendedWords()
                true
            }
            R.id.menu_refresh_memorized -> {
                // 암기한 단어 제외하고 새로운 단어 가져오기
                viewModel.loadRecommendedWordsExcludingMemorized()
                // 추천 단어 탭으로 이동
                viewPager.currentItem = 0
                true
            }
            R.id.menu_reset -> {
                // 암기한 단어 초기화
                showResetDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showResetDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.reset))
            .setMessage(getString(R.string.reset_confirmation))
            .setPositiveButton(getString(R.string.yes)) { _, _ ->
                viewModel.deleteAllMemorizedWords()
            }
            .setNegativeButton(getString(R.string.no), null)
            .show()
    }
}