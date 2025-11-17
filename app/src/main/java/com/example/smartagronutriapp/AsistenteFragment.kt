package com.example.smartagronutriapp

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit // Añade esta línea

class AsistenteFragment : Fragment() {

    private lateinit var etPregunta: EditText
    private lateinit var btnEnviar: Button
    private lateinit var chatContainer: LinearLayout
    private lateinit var scrollViewChat: ScrollView // Añade esta línea
    private lateinit var tvTypingIndicator: TextView

    // Crea el cliente con timeouts aumentados (por ejemplo, 60 segundos)
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_asistente, container, false)

        etPregunta = view.findViewById(R.id.etPregunta)
        btnEnviar = view.findViewById(R.id.btnEnviar)
        chatContainer = view.findViewById(R.id.chatContainer)
        scrollViewChat = view.findViewById(R.id.scrollViewChat) // Inicializa aquí
        tvTypingIndicator = view.findViewById(R.id.tvTypingIndicator)

        btnEnviar.setOnClickListener {
            val pregunta = etPregunta.text.toString().trim()
            if (pregunta.isNotEmpty()) {
                // Agregar mensaje del usuario al chat
                agregarMensajeAlChat("👤 USUARIO", pregunta, esUsuario = true)
                etPregunta.text.clear()

                // Mostrar indicador de "escribiendo"
                tvTypingIndicator.visibility = View.VISIBLE
                // Hacer scroll al final usando el ScrollView
                scrollViewChat.post { scrollViewChat.fullScroll(ScrollView.FOCUS_DOWN) }

                // Enviar pregunta a Ollama
                enviarPreguntaAOllama(pregunta)
            } else {
                Toast.makeText(requireContext(), "Por favor, escribe una pregunta.", Toast.LENGTH_SHORT).show()
            }
        }

        // Mostrar mensaje de bienvenida inicial
        if (chatContainer.childCount == 0) {
            agregarMensajeDeBienvenida()
        }

        return view
    }

    private fun agregarMensajeDeBienvenida() {
        val mensajeView = crearVistaMensaje("🤖 ASISTENTE", "¡Hola! Soy tu asistente de seguridad. Puedo ayudarte con información sobre tu sistema, sensores, configuraciones y alertas.")
        chatContainer.addView(mensajeView)
    }

    private fun agregarMensajeAlChat(nombre: String, texto: String, esUsuario: Boolean) {
        val mensajeView = crearVistaMensaje(nombre, texto, esUsuario)
        chatContainer.addView(mensajeView)
        // Hacer scroll al final después de agregar un mensaje
        scrollViewChat.post { scrollViewChat.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun crearVistaMensaje(nombre: String, texto: String, esUsuario: Boolean = false): View {
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 16) // Margen inferior entre mensajes
            }
        }

        val headerLayout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 8) // Margen inferior para el encabezado
            }
        }

        val iconoTextView = TextView(requireContext()).apply {
            text = if (esUsuario) "👤" else "🤖"
            setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            setTextSize(14f)
            layoutParams = LinearLayout.LayoutParams(
                40, // Aproximadamente 36dp
                40  // Aproximadamente 36dp
            ).apply {
                setMargins(0, 0, 10, 0) // Margen derecho del icono
            }
        }

        val nombreTextView = TextView(requireContext()).apply {
            text = nombre
            setTextColor(ContextCompat.getColor(requireContext(), R.color.a5d6a7)) // Verde secundario
            setTextSize(14f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        headerLayout.addView(iconoTextView)
        headerLayout.addView(nombreTextView)

        val mensajeTextView = TextView(requireContext()).apply {
            text = texto
            setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            setTextSize(15f)
            setLineSpacing(2f, 1.2f) // Espaciado entre líneas
            // Fondo y estilo según si es del usuario o del bot
            if (esUsuario) {
                setPadding(20, 15, 20, 15) // Aproximadamente 15dp, 20dp
                setBackgroundResource(R.drawable.card_background) // O un drawable específico para el usuario
            } else {
                setPadding(20, 15, 20, 15)
                setBackgroundResource(R.drawable.card_background) // O un drawable específico para el bot
            }
        }

        layout.addView(headerLayout)
        layout.addView(mensajeTextView)

        return layout
    }

    private fun enviarPreguntaAOllama(pregunta: String) {
        // URL de tu API de Ollama
        val url = "http://192.168.18.23:11434/api/generate" // Asegúrate que la IP sea correcta

        // Crea el cuerpo de la solicitud JSON
        val json = JSONObject().apply {
            put("model", "llama3")
            put("prompt", "Eres un asistente de seguridad. Responde en español. Pregunta: $pregunta")
            put("stream", false) // Importante para recibir la respuesta completa
        }.toString()

        val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e("OllamaAPI", "Error de red: ${e.message}", e)
                activity?.runOnUiThread {
                    tvTypingIndicator.visibility = View.GONE
                    agregarMensajeAlChat("🤖 ASISTENTE", "Lo siento, hubo un error de red al comunicarme con el asistente. Verifica tu conexión. (${e.message})", esUsuario = false)
                }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    if (response.isSuccessful) {
                        val responseBody = response.body?.string()
                        try {
                            val jsonObject = JSONObject(responseBody!!)
                            val respuestaBot = jsonObject.getString("response")

                            activity?.runOnUiThread {
                                tvTypingIndicator.visibility = View.GONE
                                agregarMensajeAlChat("🤖 ASISTENTE", respuestaBot, esUsuario = false)
                            }
                        } catch (e: Exception) {
                            Log.e("OllamaAPI", "Error al parsear JSON: ${e.message}", e)
                            activity?.runOnUiThread {
                                tvTypingIndicator.visibility = View.GONE
                                agregarMensajeAlChat("🤖 ASISTENTE", "Lo siento, hubo un error al procesar la respuesta del asistente. (${e.message})", esUsuario = false)
                            }
                        }
                    } else {
                        Log.e("OllamaAPI", "Error HTTP: ${response.code} - ${response.message}")
                        activity?.runOnUiThread {
                            tvTypingIndicator.visibility = View.GONE
                            agregarMensajeAlChat("🤖 ASISTENTE", "Lo siento, el asistente no pudo procesar tu pregunta. Código de error: ${response.code}", esUsuario = false)
                        }
                    }
                }
            }
        })
    }
}