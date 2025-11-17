package com.example.smartagronutriapp

import android.os.Bundle
import android.view.MenuItem
import android.content.Intent
import com.google.firebase.auth.FirebaseAuth
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationView

class HomeActivity : AppCompatActivity() {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navView: NavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // Inicializar vistas
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        drawerLayout = findViewById(R.id.drawer_layout)
        navView = findViewById(R.id.nav_view)
        val toolbar = findViewById<Toolbar>(R.id.toolbar)

        // Configurar Toolbar
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setHomeAsUpIndicator(R.drawable.ic_menu)
        supportActionBar?.title = "Sistem de Seguridad" // <-- Añade esta línea

        // Mostrar el fragmento de Control al inicio
        replaceFragment(ControlFragment())

        // Manejar clics en el BottomNavigationView
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_control -> replaceFragment(ControlFragment())
                R.id.nav_estadistica -> replaceFragment(EstadisticaFragment())
                R.id.nav_configuracion -> replaceFragment(ConfiguracionFragment())
                R.id.nav_asistente -> replaceFragment(AsistenteFragment())
                //R.id.nav_reconocimiento -> replaceFragment(ReconocimientoFragment())
            }
            true
        }

        // Manejar clics en el NavigationView
        navView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_firebase_mock -> replaceFragment(FirebaseMockFragment())
                R.id.nav_alertas_locales -> replaceFragment(AlertasLocalesFragment())
                R.id.nav_settings -> replaceFragment(ConfiguracionFragment())
                R.id.nav_logout -> {
                    FirebaseAuth.getInstance().signOut()
                    val intent = Intent(this, InicioActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
            }
            // Cerrar el drawer después de seleccionar un ítem
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    // Manejar el botón de retroceso (hamburguesa)
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            drawerLayout.openDrawer(GravityCompat.START)
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}