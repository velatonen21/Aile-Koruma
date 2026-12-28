package com.ailekoruma.child.lock

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.ailekoruma.child.R

/** Gunluk ekran suresi limiti dolan tek bir uygulamayi engeller (tum cihazi degil). */
class AppBlockOverlayActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkg = intent.getStringExtra(EXTRA_PACKAGE) ?: ""
        setContentView(R.layout.activity_app_block_overlay)
        findViewById<TextView>(R.id.blockedAppText).text =
            "Bugunluk ekran suresi doldu.\n$pkg"

        // Kullaniciyi ana ekrana yonlendir
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(homeIntent)
    }

    companion object {
        const val EXTRA_PACKAGE = "extra_package"
    }
}
