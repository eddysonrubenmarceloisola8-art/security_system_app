package com.example.smartagronutriapp

import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat // <-- Importación necesaria
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import java.net.URI
import java.text.SimpleDateFormat
import java.util.*

class ControlFragment : Fragment() {

    private lateinit var dbRef: DatabaseReference
    private lateinit var dbRefUsuarios: DatabaseReference
    private lateinit var dbRefAlertas: DatabaseReference
    // private lateinit var dbRefDatos: DatabaseReference // Ya no se usa WebSocket

    // Nuevos TextViews
    private lateinit var tvWelcome: TextView
    private lateinit var tvTotalAlertas: TextView
    private lateinit var tvAlertasCriticas: TextView
    private lateinit var tvAdvertencias: TextView
    private lateinit var tvAlertasInformativas: TextView
    private lateinit var tvDistancia: TextView
    private lateinit var tvVibracion: TextView
    private lateinit var tvAlarma: TextView
    private lateinit var tvUltimaActualizacion: TextView
    private lateinit var tvUltimaAlertaMensaje: TextView
    private lateinit var tvUltimaAlertaHora: TextView

    // WebSocket
    private var webSocketClient: WebSocketClient? = null

    // Contadores y estados para alarmas
    private var golpeCount = 0
    private var lastGolpeTime = 0L
    // private var isAlarmaActiva = true // Ya no usamos esta variable local

    // SharedPreferences para leer el estado de la alarma
    private lateinit var sharedPreferences: SharedPreferences

    // Formateador de fecha para Firebase
    private val firebaseDateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone("UTC") // O el timezone que uses
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_control, container, false)

        // Inicializar SharedPreferences
        sharedPreferences = requireContext().getSharedPreferences("AppSettings", android.content.Context.MODE_PRIVATE)

        // Inicializar vistas
        tvWelcome = view.findViewById(R.id.tvWelcome)
        tvTotalAlertas = view.findViewById(R.id.tvTotalAlertas)
        tvAlertasCriticas = view.findViewById(R.id.tvAlertasCriticas)
        tvAdvertencias = view.findViewById(R.id.tvAdvertencias)
        tvAlertasInformativas = view.findViewById(R.id.tvAlertasInformativas)
        tvDistancia = view.findViewById(R.id.tvDistancia)
        tvVibracion = view.findViewById(R.id.tvVibracion)
        tvAlarma = view.findViewById(R.id.tvAlarma)
        tvUltimaActualizacion = view.findViewById(R.id.tvUltimaActualizacion)
        tvUltimaAlertaMensaje = view.findViewById(R.id.tvUltimaAlertaMensaje)
        tvUltimaAlertaHora = view.findViewById(R.id.tvUltimaAlertaHora)

        val user = FirebaseAuth.getInstance().currentUser
        val uid = user?.uid

        if (uid != null) {
            // Mostrar nombre del usuario
            dbRefUsuarios = FirebaseDatabase.getInstance().getReference("usuarios").child(uid)
            dbRefUsuarios.addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val nombre = snapshot.child("nombre").getValue(String::class.java) ?: "Usuario"
                    tvWelcome.text = "Bienvenido, $nombre"
                }

                override fun onCancelled(error: DatabaseError) {
                    tvWelcome.text = "Bienvenido, Usuario"
                }
            })

            // Inicializar referencia a Firebase para alertas
            dbRefAlertas = FirebaseDatabase.getInstance().getReference("alertas")

        } else {
            // Si no hay usuario autenticado
            tvWelcome.text = "Bienvenido, Usuario"
            resetUI()
        }

        // Conectar al WebSocket
        conectarWebSocket()

        return view
    }

    private fun conectarWebSocket() {
        try {
            val uri = URI("ws://192.168.18.23:4000") // Ajusta la IP si es necesario
            webSocketClient = object : WebSocketClient(uri) {
                override fun onOpen(handshake: ServerHandshake?) {
                    Log.d("WebSocket", "Conexión abierta")
                    activity?.runOnUiThread {
                        Toast.makeText(context, "Conectado al sistema IoT", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onMessage(message: String?) {
                    activity?.runOnUiThread {
                        message?.let { msg ->
                            Log.d("WebSocket", "Mensaje recibido: $msg")
                            procesarDatosWebSocket(msg)
                        }
                    }
                }

                override fun onClose(code: Int, reason: String?, remote: Boolean) {
                    Log.d("WebSocket", "Conexión cerrada. Razón: $reason")
                    activity?.runOnUiThread {
                        Toast.makeText(context, "Conexión con IoT perdida", Toast.LENGTH_LONG).show()
                    }
                }

                override fun onError(ex: Exception?) {
                    Log.e("WebSocket", "Error: ${ex?.message}", ex)
                    activity?.runOnUiThread {
                        Toast.makeText(context, "Error de conexión IoT", Toast.LENGTH_LONG).show()
                    }
                }
            }
            webSocketClient?.connect()
        } catch (e: Exception) {
            Log.e("WebSocket", "Error al crear WebSocket: ${e.message}", e)
            Toast.makeText(context, "Error al iniciar WebSocket", Toast.LENGTH_LONG).show()
        }
    }

    private fun procesarDatosWebSocket(jsonString: String) {
        try {
            val jsonObject = JSONObject(jsonString)
            val distancia = jsonObject.optInt("distancia", -1) // -1 si no existe o es inválido
            val vibracion = jsonObject.optBoolean("vibracion", false)

            // Actualizar UI con datos reales
            tvDistancia.text = if (distancia == -1) "-- cm" else "$distancia cm"
            tvVibracion.text = if (vibracion) "Activa" else "Inactiva"
            tvUltimaActualizacion.text = getCurrentDateTime()

            // Leer estado de alarma desde SharedPreferences
            val isAlarmaActiva = sharedPreferences.getBoolean("alarma_activa", true) // Valor por defecto: true

            // --- LÓGICA DE ALARMAS (solo si está activa) ---
            if (isAlarmaActiva) {
                // 1. Alarma de Intrusión Detectado (Proximidad)
                if (distancia > 0 && distancia < 10) { // Umbral de proximidad
                    actualizarAlarma("INTRUSIÓN DETECTADA", "Distancia: $distancia cm", "CRÍTICA")
                    return // No procesar más alarmas para este evento
                }

                // 2. Alarma de 3 Golpes
                if (vibracion) {
                    val currentTime = System.currentTimeMillis()
                    if (currentTime - lastGolpeTime < 2000) { // 2 segundos para detectar 3 golpes
                        golpeCount++
                        if (golpeCount >= 3) {
                            actualizarAlarma("3 GOLPES DETECTADOS", "Sistema vibratorio activado", "CRÍTICA")
                            golpeCount = 0 // Reiniciar contador
                        }
                    } else {
                        golpeCount = 1 // Reiniciar o iniciar conteo
                    }
                    lastGolpeTime = currentTime
                }
            } else {
                // Si la alarma está inactiva, aseguramos que el estado visual sea "Inactiva"
                tvAlarma.text = "INACTIVA"
                tvAlarma.setTextColor(ContextCompat.getColor(requireContext(), R.color.green))
            }

            // Actualizar estado de alarma visual si no hay alarma activa y la alarma está activa globalmente
            if (tvAlarma.text != "INTRUSIÓN DETECTADA" && tvAlarma.text != "3 GOLPES DETECTADOS" && isAlarmaActiva) {
                tvAlarma.text = "ACTIVA"
                tvAlarma.setTextColor(ContextCompat.getColor(requireContext(), R.color.red))
            }

        } catch (e: Exception) {
            Log.e("WebSocket", "Error al procesar JSON: ${e.message}", e)
        }
    }

    private fun actualizarAlarma(mensaje: String, detalle: String, tipo: String) {
        // Actualizar texto y color de la alarma
        tvAlarma.text = mensaje
        tvAlarma.setTextColor(ContextCompat.getColor(requireContext(), R.color.red))

        // Actualizar última alerta
        tvUltimaAlertaMensaje.text = detalle
        tvUltimaAlertaHora.text = getCurrentDateTime()

        // Incrementar contador de alertas críticas (esto es una simulación, en la realidad se guardarían en Firebase)
        val actual = tvAlertasCriticas.text.toString().toIntOrNull() ?: 0
        tvAlertasCriticas.text = (actual + 1).toString()

        // Incrementar total
        val totalActual = tvTotalAlertas.text.toString().toIntOrNull() ?: 0
        tvTotalAlertas.text = (totalActual + 1).toString()

        Log.w("ALERTA", "$mensaje - $detalle")

        // --- GUARDAR ALERTA LOCALMENTE ---
        guardarAlertaLocal(detalle, tipo)

        // --- ENVIAR ALERTA A FIREBASE ---
        enviarAlertaAFirebase(detalle, tipo)
    }

    // NUEVA FUNCIÓN: Guardar alerta en SharedPreferences
    private fun guardarAlertaLocal(mensaje: String, tipo: String) {
        val prefs = requireContext().getSharedPreferences("AlertasLocalesPrefs", android.content.Context.MODE_PRIVATE) // <-- CORREGIDO
        val gson = com.google.gson.Gson()
        val alertasType = object : com.google.gson.reflect.TypeToken<List<AlertasLocalesFragment.AlertaLocal>>() {}.type

        // Obtener la lista actual de alertas
        val json = prefs.getString("lista_alertas", "[]")
        val alertas: MutableList<AlertasLocalesFragment.AlertaLocal> = gson.fromJson(json, alertasType)

        // Crear la nueva alerta
        val nuevaAlerta = AlertasLocalesFragment.AlertaLocal(mensaje, tipo, System.currentTimeMillis())

        // Agregarla a la lista
        alertas.add(nuevaAlerta)

        // Agregar esta línea:
        prefs.edit().putLong("ultimo_timestamp_local", nuevaAlerta.timestamp).apply() // <-- NUEVA LÍNEA
        // Guardar la lista actualizada
        val jsonActualizado = gson.toJson(alertas)
        prefs.edit().putString("lista_alertas", jsonActualizado).apply()

        Log.d("AlertasLocales", "Alerta guardada localmente: $mensaje")
    }

    // NUEVA FUNCIÓN: Enviar alerta a Firebase
    private fun enviarAlertaAFirebase(mensaje: String, tipo: String) {
        // Crear el objeto de alerta
        val alertaData = hashMapOf(
            "mensaje" to mensaje,
            "tipo" to tipo.uppercase(), // Aseguramos que sea mayúscula
            "timestamp" to firebaseDateFormat.format(Date()), // Usamos el formateador
            "sensor" to "sistema" // Campo adicional
            // Puedes agregar más campos como 'origen': 'AndroidApp', 'usuario': uid, etc.
        )

        // Agregar a la base de datos
        dbRefAlertas.push().setValue(alertaData)
            .addOnSuccessListener {
                Log.d("FirebaseAlertas", "Alerta enviada exitosamente a Firebase: $mensaje")
                // Opcional: Mostrar un Toast o mensaje de éxito
                // Toast.makeText(context, "Alerta registrada en Firebase", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Log.e("FirebaseAlertas", "Error al enviar alerta a Firebase: ${e.message}", e)
                // Opcional: Mostrar un Toast o mensaje de error
                // Toast.makeText(context, "Error al registrar alerta", Toast.LENGTH_SHORT).show()
            }
    }


    private fun resetUI() {
        // Reiniciar valores de UI si no hay conexión o usuario
        tvTotalAlertas.text = "0"
        tvAlertasCriticas.text = "0"
        tvAdvertencias.text = "0"
        tvAlertasInformativas.text = "0"
        tvDistancia.text = "-- cm"
        tvVibracion.text = "Desconocida"
        tvAlarma.text = "Desconocida"
        tvUltimaActualizacion.text = "--/--/---- --:-- --"
        tvUltimaAlertaMensaje.text = "No hay alertas"
        tvUltimaAlertaHora.text = ""
    }

    private fun getCurrentDateTime(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy, hh:mm:ss a", Locale.getDefault())
        return sdf.format(Date())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Cerrar la conexión WebSocket cuando el fragment se destruye
        webSocketClient?.close()
    }
}