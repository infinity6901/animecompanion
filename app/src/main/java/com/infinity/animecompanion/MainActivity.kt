package com.infinity.animecompanion

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.infinity.animecompanion.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        if (savedInstanceState == null) show(HomeFragment())
        b.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> show(HomeFragment())
                R.id.nav_discover -> show(DiscoverFragment())
                R.id.nav_mylist -> show(MyListFragment())
                R.id.nav_games -> show(GamesFragment())
                R.id.nav_more -> show(MoreFragment())
                R.id.nav_profile -> show(ProfileFragment())
                else -> false
            }
        }
    }

    fun openTab(id: Int) { b.bottomNav.selectedItemId = id }

    fun openAnime(item: AnimeItem) {
        AnimeDetailFragment.newInstance(item).show(supportFragmentManager, "anime_detail")
    }

    fun openProfile() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.content, MoreFragment()) // placeholder until ProfileFragment exists
            .addToBackStack(null)
            .commit()
    }

    private fun show(f: Fragment): Boolean {
        supportFragmentManager.beginTransaction().replace(R.id.content, f).commit()
        return true
    }
}
