package com.example.myapplication_3.ui.news

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.myapplication_3.databinding.ActivityNewsDetailBinding

class NewsDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNewsDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNewsDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val title = intent.getStringExtra("NEWS_TITLE")
        val description = intent.getStringExtra("NEWS_DESCRIPTION")
        val imageUrl = intent.getStringExtra("NEWS_IMAGE_URL")

        supportActionBar?.title = title
        binding.tvDetailTitle.text = title
        binding.tvDetailDescription.text = description

        Glide.with(this)
            .load(imageUrl)
            .into(binding.ivDetailImage)
    }
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}