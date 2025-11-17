package com.example.smartagronutriapp

import android.Manifest
import java.text.SimpleDateFormat
import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.task.vision.classifier.Classifications
import org.tensorflow.lite.task.vision.classifier.ImageClassifier
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.* // <-- Asegúrate que esta esté también
import java.util.Locale // <-- Agrega esta línea

// Asegúrate de tener los colores en res/values/colors.xml
// <color name="red">#FF5722</color>
// <color name="green">#4CAF50</color>
// <color name="blue">#5DADE2</color>
// <color name="orange">#FF9800</color>

class ConfiguracionFragment : Fragment() {

    private lateinit var dbRef: DatabaseReference
    private lateinit var imagenPlanta: ImageView
    private var imageClassifier: ImageClassifier? = null
    private var imageBitmap: Bitmap? = null

    // Nuevos elementos de UI
    private lateinit var tvWelcome: TextView
    private lateinit var btnLogout: Button
    private lateinit var btnEstadoSensores: Button
    private lateinit var btnEstadoFirebase: Button
    private lateinit var tvEstadoAlarma: TextView
    private lateinit var btnDesactivar: Button
    private lateinit var btnReconocimientoFacial: Button
    private lateinit var tvVersion: TextView
    private lateinit var tvTipo: TextView
    private lateinit var tvModo: TextView
    private lateinit var tvUltimaActualizacion: TextView

    // SharedPreferences para compartir estado de la alarma
    private lateinit var sharedPreferences: SharedPreferences

    private lateinit var takePictureLauncher: ActivityResultLauncher<Intent>
    private lateinit var requestPermissionLauncher: ActivityResultLauncher<String>

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_configuracion, container, false)

        // Inicializar SharedPreferences
        sharedPreferences = requireContext().getSharedPreferences("AppSettings", android.content.Context.MODE_PRIVATE)

        // Inicializar vistas
        tvWelcome = view.findViewById(R.id.tvWelcome)
        btnLogout = view.findViewById(R.id.btnLogout)
        btnEstadoSensores = view.findViewById(R.id.btnEstadoSensores)
        btnEstadoFirebase = view.findViewById(R.id.btnEstadoFirebase)
        tvEstadoAlarma = view.findViewById(R.id.tvEstadoAlarma)
        btnDesactivar = view.findViewById(R.id.btnDesactivar)
        btnReconocimientoFacial = view.findViewById(R.id.btnReconocimientoFacial)
        tvVersion = view.findViewById(R.id.tvVersion)
        tvTipo = view.findViewById(R.id.tvTipo)
        tvModo = view.findViewById(R.id.tvModo)
        tvUltimaActualizacion = view.findViewById(R.id.tvUltimaActualizacion)

        mostrarDatosUsuario(tvWelcome)
        // inicializarModelo() // <-- COMENTA ESTA LÍNEA
        // inicializarLaunchers() // <-- Esta función también usa 'imageClassifier', tal vez también deba comentarse si no se va a usar la cámara aquí

        // Inicializar estados desde SharedPreferences o valores por defecto
        inicializarEstados()

        // Lógica de botones
        btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            val intent = Intent(requireContext(), InicioActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }

        btnEstadoSensores.setOnClickListener {
            // Simular cambio de estado (esto es solo visual, no afecta la lógica real de sensores)
            if (btnEstadoSensores.text == "DESCONECTADO") {
                btnEstadoSensores.text = "CONECTADO"
                btnEstadoSensores.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.green)
                Toast.makeText(requireContext(), "Simulación de sensores activada", Toast.LENGTH_SHORT).show()
            } else {
                btnEstadoSensores.text = "DESCONECTADO"
                btnEstadoSensores.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.red)
                Toast.makeText(requireContext(), "Simulación de sensores desactivada", Toast.LENGTH_SHORT).show()
            }
        }

        btnEstadoFirebase.setOnClickListener {
            // Simular cambio de estado (esto es solo visual, no afecta la conexión real a Firebase)
            if (btnEstadoFirebase.text == "DESCONECTADO") {
                btnEstadoFirebase.text = "CONECTADO"
                btnEstadoFirebase.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.green)
                Toast.makeText(requireContext(), "Simulación de conexión a Firebase activada", Toast.LENGTH_SHORT).show()
            } else {
                btnEstadoFirebase.text = "DESCONECTADO"
                btnEstadoFirebase.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.red)
                Toast.makeText(requireContext(), "Simulación de conexión a Firebase desactivada", Toast.LENGTH_SHORT).show()
            }
        }

        btnDesactivar.setOnClickListener {
            // Cambiar estado de alarma en SharedPreferences
            val estaActiva = sharedPreferences.getBoolean("alarma_activa", true)
            val nuevoEstado = !estaActiva
            sharedPreferences.edit().putBoolean("alarma_activa", nuevoEstado).apply()

            // Actualizar UI
            if (nuevoEstado) {
                tvEstadoAlarma.text = "SISTEMA ACTIVO"
                tvEstadoAlarma.setTextColor(ContextCompat.getColor(requireContext(), R.color.red))
                btnDesactivar.text = "DESACTIVAR"
                Toast.makeText(requireContext(), "Sistema de seguridad ACTIVADO", Toast.LENGTH_SHORT).show()
            } else {
                tvEstadoAlarma.text = "SISTEMA INACTIVO"
                tvEstadoAlarma.setTextColor(ContextCompat.getColor(requireContext(), R.color.green))
                btnDesactivar.text = "ACTIVAR"
                Toast.makeText(requireContext(), "Sistema de seguridad DESACTIVADO", Toast.LENGTH_SHORT).show()
            }
        }

        btnReconocimientoFacial.setOnClickListener {
            // Navegar al ReconocimientoFragment
            val fragmentManager = parentFragmentManager // Usar parentFragmentManager para navegar entre fragments en el HomeActivity
            val fragmentTransaction = fragmentManager.beginTransaction()
            fragmentTransaction.replace(R.id.fragmentContainer, ReconocimientoFragment()) // Asegúrate que el ID del contenedor sea correcto
            fragmentTransaction.addToBackStack(null) // Opcional: para poder volver con el botón de atrás
            fragmentTransaction.commit()
        }

        // Inicializar información del sistema
        tvVersion.text = "Demo v1.0"
        tvTipo.text = "Dashboard Mock"
        tvModo.text = "Simulación"
        tvUltimaActualizacion.text = getCurrentTime()

        return view
    }

    private fun inicializarEstados() {
        // Leer estado de alarma desde SharedPreferences
        val estaActiva = sharedPreferences.getBoolean("alarma_activa", true) // Valor por defecto: true (activa)

        // Actualizar UI según el estado
        if (estaActiva) {
            tvEstadoAlarma.text = "SISTEMA ACTIVO"
            tvEstadoAlarma.setTextColor(ContextCompat.getColor(requireContext(), R.color.red))
            btnDesactivar.text = "DESACTIVAR"
        } else {
            tvEstadoAlarma.text = "SISTEMA INACTIVO"
            tvEstadoAlarma.setTextColor(ContextCompat.getColor(requireContext(), R.color.green))
            btnDesactivar.text = "ACTIVAR"
        }
    }

    private fun mostrarDatosUsuario(tvWelcome: TextView) { // Cambiado el nombre del parámetro
        val user = FirebaseAuth.getInstance().currentUser
        val uid = user?.uid
        if (uid != null) {
            dbRef = FirebaseDatabase.getInstance().getReference("usuarios").child(uid)
            dbRef.addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val nombre = snapshot.child("nombre").value as? String ?: "Usuario"
                    val email = snapshot.child("email").value as? String ?: ""
                    tvWelcome.text = "Bienvenido, $nombre\n$email" // Ahora usa tvWelcome
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e("FirebaseError", "Error al obtener datos: ${error.message}")
                    tvWelcome.text = "Bienvenido, Usuario" // Y aquí también
                }
            })
        } else {
            tvWelcome.text = "Bienvenido, Usuario" // Y aquí
        }
    }

    // 🔧 Carga correcta del modelo TFLite desde assets
    private fun inicializarModelo() {
        try {
            val context = requireContext() // Obtiene el contexto aquí
            val modelName = "model.tflite"

            val file = File(context.filesDir, modelName)
            if (!file.exists()) {
                context.assets.open(modelName).use { input -> // Usa 'context' aquí
                    FileOutputStream(file).use { output -> // 'input' y 'output' son correctos aquí
                        input.copyTo(output)
                    }
                }
            }

            val options = ImageClassifier.ImageClassifierOptions.builder()
                .setMaxResults(3)
                .build()

            imageClassifier = ImageClassifier.createFromFileAndOptions(file, options)

            Toast.makeText(context, "✅ Modelo cargado correctamente", Toast.LENGTH_SHORT).show() // Usa 'context' aquí
            Log.i("TFLite", "Modelo cargado desde ${file.absolutePath}")

        } catch (e: IOException) {
            Log.e("TFLite", "Error al cargar modelo: ${e.message}", e)
            Toast.makeText(requireContext(), "❌ No se pudo cargar el modelo", Toast.LENGTH_SHORT).show() // Puedes usar requireContext() aquí también
        } catch (e: Exception) {
            Log.e("TFLite", "Error inesperado al inicializar modelo: ${e.message}", e)
            Toast.makeText(requireContext(), "⚠️ Error inesperado al inicializar modelo", Toast.LENGTH_SHORT).show() // Puedes usar requireContext() aquí también
        }
    }


    private fun inicializarLaunchers() {
        requestPermissionLauncher =
            registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
                if (isGranted) abrirCamara()
                else Toast.makeText(requireContext(), "Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
            }

        takePictureLauncher =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    // Corrección para getParcelable
                    val extras = result.data?.extras
                    val bitmap = if (extras != null) {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                            extras.getParcelable("data", Bitmap::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            extras.getParcelable("data") as? Bitmap
                        }
                    } else {
                        null
                    }

                    if (bitmap != null) {
                        imageBitmap = bitmap
                        imagenPlanta.setImageBitmap(bitmap) // Asegúrate que 'imagenPlanta' también esté correctamente definido y en el XML
                        detectarEnfermedad(bitmap)
                    } else {
                        Toast.makeText(requireContext(), "No se pudo obtener la imagen", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(requireContext(), "No se tomó ninguna foto", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun verificarPermisoYCapturar() {
        when {
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED -> abrirCamara()

            shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                Toast.makeText(requireContext(), "Se necesita permiso para usar la cámara", Toast.LENGTH_LONG).show()
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }

            else -> requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun abrirCamara() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (intent.resolveActivity(requireActivity().packageManager) != null) {
            takePictureLauncher.launch(intent)
        } else {
            Toast.makeText(requireContext(), "No se pudo abrir la cámara", Toast.LENGTH_SHORT).show()
        }
    }

    private fun detectarEnfermedad(bitmap: Bitmap) {
        val clasificador = imageClassifier ?: run {
            Toast.makeText(requireContext(), "Modelo no cargado", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val image = TensorImage.fromBitmap(bitmap)
            val resultados: List<Classifications> = clasificador.classify(image)

            if (resultados.isEmpty() || resultados[0].categories.isEmpty()) {
                Toast.makeText(requireContext(), "No se detectó ninguna enfermedad", Toast.LENGTH_SHORT).show()
                return
            }

            val mejorCategoria = resultados[0].categories.maxByOrNull { it.score }
            val nombre = mejorCategoria?.label ?: "Desconocido"
            val confianza = mejorCategoria?.score ?: 0f

            Toast.makeText(
                requireContext(),
                "🌿 Enfermedad detectada: $nombre\nConfianza: ${String.format("%.2f", confianza * 100)}%",
                Toast.LENGTH_LONG
            ).show()

        } catch (e: Exception) {
            Log.e("TFLite", "Error al analizar imagen: ${e.message}", e)
            Toast.makeText(requireContext(), "Error al analizar la imagen", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getCurrentTime(): String {
        val sdf = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
        return sdf.format(Date())
    }
}