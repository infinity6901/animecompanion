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
        setSupportActionBar(b.toolbar)
        if (savedInstanceState == null) show(HomeFragment())
        b.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> show(HomeFragment())
                R.id.nav_guess -> show(GuessFragment())
                R.id.nav_puzzle -> show(PuzzleFragment())
                R.id.nav_assets -> show(AssetsFragment())
                else -> false
            }
        }
    }

    private fun show(f: Fragment): Boolean {
        supportFragmentManager.beginTransaction().replace(R.id.content, f).commit()
        return true
    }
}
