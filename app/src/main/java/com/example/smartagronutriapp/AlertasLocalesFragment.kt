package com.example.smartagronutriapp

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.gson.Gson // <-- Agrega esta línea
import com.google.gson.reflect.TypeToken // <-- Agrega esta línea
import java.text.SimpleDateFormat
import java.util.*


class AlertasLocalesFragment : Fragment() {

    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var alertasContainer: LinearLayout
    private val gson = Gson()
    private val dateFormat = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_alertas_locales, container, false)

        // Inicializar SharedPreferences
        sharedPreferences = requireContext().getSharedPreferences("AlertasLocalesPrefs", Context.MODE_PRIVATE)

        // Referencia al contenedor de alertas
        alertasContainer = view.findViewById(R.id.alertasContainer) // Asegúrate de tener este ID en el XML

        // Cargar y mostrar alertas
        cargarYMostrarAlertas()

        return view
    }

    private fun cargarYMostrarAlertas() {
        // Limpiar el contenedor antes de agregar las nuevas alertas
        alertasContainer.removeAllViews()

        // Obtener la lista de alertas desde SharedPreferences
        val json = sharedPreferences.getString("lista_alertas", "[]")
        val alertasType = object : TypeToken<List<AlertaLocal>>() {}.type
        val alertas: List<AlertaLocal> = gson.fromJson(json, alertasType)

        // Iterar sobre la lista y crear vistas dinámicamente
        for (alerta in alertas.reversed()) { // Mostrar las más recientes primero
            val alertaView = crearVistaAlerta(alerta)
            alertasContainer.addView(alertaView)
        }

        if (alertas.isEmpty()) {
            val textView = TextView(requireContext()).apply {
                text = "No hay alertas locales registradas."
                setTextColor(ContextCompat.getColor(requireContext(), R.color.white)) // Asegúrate de tener este color
                setTextSize(14f)
            }
            alertasContainer.addView(textView)
        }
    }

    private fun crearVistaAlerta(alerta: AlertaLocal): View {
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundResource(R.drawable.card_background) // Reutiliza tu drawable de fondo de tarjeta
            setPadding(24, 24, 24, 24) // 12dp en píxeles, aprox. 16 * 1.5
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 16) // 8dp en píxeles, aprox. 16 * 1.5
            }
        }

        val iconTextView = TextView(requireContext()).apply {
            text = when (alerta.tipo) {
                "CRÍTICA" -> "🚨"
                "ADVERTENCIA" -> "⚠️"
                else -> "ℹ️"
            }
            setTextSize(18f)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                0.1f
            )
        }

        val contentLayout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                0.8f
            ).apply {
                setMargins(16, 0, 0, 0) // 8dp en píxeles
            }
        }

        val mensajeTextView = TextView(requireContext()).apply {
            text = alerta.mensaje
            setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            setTextSize(14f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val detallesLayout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 8, 0, 0) // 4dp en píxeles
            }
        }

        val sensorBadge = TextView(requireContext()).apply {
            text = "Sensor: sistema"
            setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            setTextSize(10f)
            setBackgroundResource(R.drawable.badge_gray) // Reutiliza tu drawable de badge
            setPadding(16, 8, 16, 8) // 4dp en píxeles
        }

        val tipoBadge = TextView(requireContext()).apply {
            text = alerta.tipo.lowercase()
            setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            setTextSize(10f)
            when (alerta.tipo) {
                "CRÍTICA" -> setBackgroundResource(R.drawable.badge_red) // Reutiliza tu drawable de badge
                "ADVERTENCIA" -> setBackgroundResource(R.drawable.badge_orange) // Reutiliza tu drawable de badge
                else -> setBackgroundResource(R.drawable.badge_green) // Reutiliza tu drawable de badge
            }
            setPadding(16, 8, 16, 8) // 4dp en píxeles
        }

        detallesLayout.addView(sensorBadge)
        detallesLayout.addView(tipoBadge)

        val horaTextView = TextView(requireContext()).apply {
            text = dateFormat.format(Date(alerta.timestamp))
            setTextColor(ContextCompat.getColor(requireContext(), R.color.a5d6a7)) // Reutiliza tu color de texto secundario
            setTextSize(10f)
            setBackgroundResource(R.drawable.badge_gray) // Reutiliza tu drawable de badge
            setPadding(16, 8, 16, 8) // 4dp en píxeles
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 8, 0, 0) // 4dp en píxeles
            }
        }

        contentLayout.addView(mensajeTextView)
        contentLayout.addView(detallesLayout)
        contentLayout.addView(horaTextView)

        val origenTextView = TextView(requireContext()).apply {
            text = "ALMACENAMIENTO LOCAL"
            setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            setTextSize(10f)
            setBackgroundResource(R.drawable.badge_purple) // Reutiliza tu drawable de badge
            setPadding(16, 8, 16, 8) // 4dp en píxeles
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        layout.addView(iconTextView)
        layout.addView(contentLayout)
        layout.addView(origenTextView)

        return layout
    }

    // Clase de datos para representar una alerta
    data class AlertaLocal(
        val mensaje: String,
        val tipo: String, // "CRÍTICA", "ADVERTENCIA", "INFO"
        val timestamp: Long // Tiempo en milisegundos
    )
}