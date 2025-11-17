package com.example.smartagronutriapp

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.firebase.database.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.*

class EstadisticaFragment : Fragment() {

    // Nuevos elementos de UI
    private lateinit var btnGenerarReporte: Button
    private lateinit var btnVerHistorico: Button
    private lateinit var btnExportarDatos: Button
    private lateinit var tvTotalAlertas: TextView
    private lateinit var tvAlertasHoy: TextView
    private lateinit var tvTiempoActivo: TextView
    private lateinit var tvUltimaAlerta: TextView

    // Firebase
    private lateinit var dbRefAlertasFirebase: DatabaseReference

    // SharedPreferences para alertas locales
    private lateinit var sharedPreferences: android.content.SharedPreferences

    // Gson para manejar listas en SharedPreferences
    private val gson = Gson()
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) // Para comparar fechas
    private val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy, hh:mm:ss a", Locale.getDefault()) // Para mostrar fecha y hora

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_estadistica, container, false)

        // Inicializar vistas
        btnGenerarReporte = view.findViewById(R.id.btnGenerarReporte)
        btnVerHistorico = view.findViewById(R.id.btnVerHistorico)
        btnExportarDatos = view.findViewById(R.id.btnExportarDatos)
        tvTotalAlertas = view.findViewById(R.id.tvTotalAlertas)
        tvAlertasHoy = view.findViewById(R.id.tvAlertasHoy)
        tvTiempoActivo = view.findViewById(R.id.tvTiempoActivo)
        tvUltimaAlerta = view.findViewById(R.id.tvUltimaAlerta)

        // Inicializar SharedPreferences y Firebase
        sharedPreferences = requireContext().getSharedPreferences("AlertasLocalesPrefs", android.content.Context.MODE_PRIVATE)
        dbRefAlertasFirebase = FirebaseDatabase.getInstance().getReference("alertas")

        // Cargar estadísticas iniciales
        cargarEstadisticas()

        // Lógica de botones
        btnGenerarReporte.setOnClickListener {
            generarReporte()
        }

        btnVerHistorico.setOnClickListener {
            // Navegar al AlertasLocalesFragment
            val fragmentManager = parentFragmentManager
            val fragmentTransaction = fragmentManager.beginTransaction()
            fragmentTransaction.replace(R.id.fragmentContainer, AlertasLocalesFragment()) // Asegúrate del ID del contenedor
            fragmentTransaction.addToBackStack(null)
            fragmentTransaction.commit()
        }

        btnExportarDatos.setOnClickListener {
            // Simular exportación
            Toast.makeText(requireContext(), "Exportando datos...", Toast.LENGTH_SHORT).show()
            // Aquí iría la lógica real de exportación (a un archivo, etc.)
        }

        return view
    }

    private fun cargarEstadisticas() {
        // Para simplificar, cargamos ambas fuentes y luego calculamos
        // Podrías hacer esto en hilos separados si es necesario
        cargarEstadisticasLocales()
        cargarEstadisticasFirebase()
    }

    private fun cargarEstadisticasLocales() {
        val json = sharedPreferences.getString("lista_alertas", "[]")
        val alertasType = object : TypeToken<List<AlertasLocalesFragment.AlertaLocal>>() {}.type
        val alertasLocales: List<AlertasLocalesFragment.AlertaLocal> = gson.fromJson(json, alertasType)

        val hoy = Date()
        val hoyStr = dateFormat.format(hoy)

        var totalLocales = 0
        var hoyLocales = 0
        var ultimaAlertaLocal: AlertasLocalesFragment.AlertaLocal? = null

        for (alerta in alertasLocales) {
            totalLocales++
            if (dateFormat.format(Date(alerta.timestamp)) == hoyStr) {
                hoyLocales++
            }
            if (ultimaAlertaLocal == null || alerta.timestamp > ultimaAlertaLocal.timestamp) {
                ultimaAlertaLocal = alerta
            }
        }

        // Actualizar UI con datos locales (temporalmente, hasta que se combinen con Firebase)
        tvTotalAlertas.text = totalLocales.toString()
        tvAlertasHoy.text = hoyLocales.toString()
        if (ultimaAlertaLocal != null) {
            tvUltimaAlerta.text = "Hace ${calcularTiempoHace(Date(ultimaAlertaLocal.timestamp))}"
        }
    }

    private fun cargarEstadisticasFirebase() {
        // Usamos limitToLast para no traer millones de registros
        dbRefAlertasFirebase.limitToLast(100).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val hoy = Date()
                val hoyStr = dateFormat.format(hoy)

                var totalFirebase = 0
                var hoyFirebase = 0
                var ultimaAlertaFirebaseTimestamp: Long = -1
                var ultimaAlertaFirebaseMensaje = ""

                for (childSnapshot in snapshot.children) {
                    totalFirebase++

                    val timestampStr = childSnapshot.child("timestamp").getValue(String::class.java)
                    if (timestampStr != null) {
                        try {
                            // Asumiendo formato ISO 8601 de Firebase
                            val timestampDate = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault()).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }.parse(timestampStr)

                            if (timestampDate != null) {
                                if (dateFormat.format(timestampDate) == hoyStr) {
                                    hoyFirebase++
                                }
                                if (timestampDate.time > ultimaAlertaFirebaseTimestamp) {
                                    ultimaAlertaFirebaseTimestamp = timestampDate.time
                                    ultimaAlertaFirebaseMensaje = childSnapshot.child("mensaje").getValue(String::class.java) ?: "Alerta sin mensaje"
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("Estadistica", "Error parseando timestamp de Firebase: $timestampStr", e)
                        }
                    }
                }

                // Combinar con locales y actualizar UI
                val totalLocales = tvTotalAlertas.text.toString().toIntOrNull() ?: 0
                val hoyLocales = tvAlertasHoy.text.toString().toIntOrNull() ?: 0

                val totalFinal = totalLocales + totalFirebase
                val hoyFinal = hoyLocales + hoyFirebase

                tvTotalAlertas.text = totalFinal.toString()
                tvAlertasHoy.text = hoyFinal.toString()

                // Comparar última alerta local vs Firebase y mostrar la más reciente
                val ultimaAlertaLocalTimestamp = sharedPreferences.getLong("ultimo_timestamp_local", 0)
                if (ultimaAlertaFirebaseTimestamp > ultimaAlertaLocalTimestamp) {
                    tvUltimaAlerta.text = "Hace ${calcularTiempoHace(Date(ultimaAlertaFirebaseTimestamp))}"
                }
                // Si la local es más reciente, el valor ya está puesto por cargarEstadisticasLocales
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("Estadistica", "Error al leer alertas de Firebase: ${error.message}")
                // Mostrar error o valores anteriores
            }
        })
    }

    private fun generarReporte() {
        val total = tvTotalAlertas.text.toString()
        val hoy = tvAlertasHoy.text.toString()
        val tiempoActivo = tvTiempoActivo.text.toString()
        val ultima = tvUltimaAlerta.text.toString()

        val reporte = "📊 REPORTE DE ESTADÍSTICAS\n\n" +
                "Total de Alertas: $total\n" +
                "Alertas Hoy: $hoy\n" +
                "Tiempo Activo: $tiempoActivo\n" +
                "Última Alerta: $ultima\n\n" +
                "Generado el: ${dateTimeFormat.format(Date())}"

        // Mostrar reporte en un Toast (puedes usar un Dialog o exportar a archivo)
        Toast.makeText(requireContext(), reporte, Toast.LENGTH_LONG).show()
    }

    private fun calcularTiempoHace(fecha: Date): String {
        val ahora = Date()
        val diferencia = ahora.time - fecha.time
        val segundos = diferencia / 1000
        val minutos = segundos / 60
        val horas = minutos / 60
        val dias = horas / 24

        return when {
            dias > 0 -> "${dias}d"
            horas > 0 -> "${horas}h"
            minutos > 0 -> "${minutos}m"
            else -> "${segundos}s"
        }
    }
}