package com.duckduckgo.app.profile

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import com.duckduckgo.app.about.AboutDuckDuckGoActivity
import com.duckduckgo.app.browser.databinding.ActivityProfileBinding
import com.duckduckgo.app.settings.SettingsActivity
import com.duckduckgo.codegen.annotations.InjectWith
import com.duckduckgo.common.ui.DuckDuckGoActivity
import com.duckduckgo.common.ui.viewbinding.viewBinding
import com.duckduckgo.di.scopes.ActivityScope

@InjectWith(ActivityScope::class)
class ProfileActivity : DuckDuckGoActivity() {

    private val binding: ActivityProfileBinding by viewBinding()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupToolbar(binding.includeToolbar.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "CYBER PROFILE"

        setupClickListeners()
    }

    private fun setupClickListeners() {
        val instaUrl = "https://www.instagram.com/dark.shadow_4531?stkn=MTZua29kbXpoOGhnMA=="

        binding.profileSettingsCard.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        binding.profileAboutCard.setOnClickListener {
            startActivity(Intent(this, AboutDuckDuckGoActivity::class.java))
        }

        binding.profileCreatorCard.setOnClickListener {
            openUrl(instaUrl)
        }

        binding.profileInstagramCard.setOnClickListener {
            openUrl(instaUrl)
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            // Ignore if activity not found
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    companion object {
        fun intent(context: Context): Intent = Intent(context, ProfileActivity::class.java)
    }
}
