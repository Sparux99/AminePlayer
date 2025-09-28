package com.amine.application

import android.app.Activity // <--- أضف هذا
import android.content.Intent
// import android.content.Context // لم نعد بحاجة إليه هنا لـ SharedPreferences
import android.content.res.Configuration // سيبقى هذا إذا كنت تريد الاحتفاظ بمنطق الوضع الداكن القديم كاحتياط
import android.os.Bundle
import android.view.MenuItem
import androidx.activity.result.contract.ActivityResultContracts // <--- أضف هذا
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.GravityCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.NavigationUI
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.preference.PreferenceManager // <--- أضف هذا
import com.amine.application.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var toggle: ActionBarDrawerToggle

    // ---  Launcher لاستقبال النتيجة من SettingsHostActivity ---
    private val settingsLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            // إعداد متعلق بالثيم تغير، أعد إنشاء MainActivity
            recreate()
        }
    }
    // ----------------------------------------------------


    override fun onCreate(savedInstanceState: Bundle?) {
        // ---  تطبيق الثيم والوضع من SharedPreferences ---
        val prefs = PreferenceManager.getDefaultSharedPreferences(this) // <--- استخدم هذا



        // 2. تطبيق وضع العرض (فاتح/داكن/نظام)
        val displayMode = prefs.getString("app_display_mode", "system") ?: "system"
        val mode = when (displayMode) {
            "light" -> AppCompatDelegate.MODE_NIGHT_NO
            "dark" -> AppCompatDelegate.MODE_NIGHT_YES
            "system" -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(mode)
        // ----------------------------------------------------

        installSplashScreen() // إذا كنت تستخدمها
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        appBarConfiguration = AppBarConfiguration(
            setOf(R.id.videoListFragment),
            binding.drawerLayout
        )

        setupActionBarWithNavController(navController, appBarConfiguration)



        toggle = ActionBarDrawerToggle(
            this,
            binding.drawerLayout,
            binding.toolbar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )
        binding.drawerLayout.addDrawerListener(toggle)
    }

    // لم نعد بحاجة لـ onResume لإعادة الإنشاء إذا استخدمنا ActivityResultLauncher
    // override fun onResume() {
    //     super.onResume()
    // }

    override fun onSupportNavigateUp(): Boolean {
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        toggle.syncState()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (toggle.onOptionsItemSelected(item)) {
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    // private fun toggleNightMode() { // <--- أزل هذه الدالة أو علّقها
    // ...
    // }
}
