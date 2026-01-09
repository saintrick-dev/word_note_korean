package com.englishwordbook.app.adapter

import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.englishwordbook.app.fragment.MemorizedWordsFragment
import com.englishwordbook.app.fragment.WordRecommendationFragment

class ViewPagerAdapter(activity: AppCompatActivity) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = 2

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> WordRecommendationFragment()
            1 -> MemorizedWordsFragment()
            else -> WordRecommendationFragment()
        }
    }
}

