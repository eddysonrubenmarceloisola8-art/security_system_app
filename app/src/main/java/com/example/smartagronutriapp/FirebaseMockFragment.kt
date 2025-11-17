package com.example.smartagronutriapp

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.firebase.database.*

class FirebaseMockFragment : Fragment() {

    private lateinit var dbRefAlertasBase: DatabaseReference
    private lateinit var dbRefEstadosBase: DatabaseReference
    private lateinit var alertasContainer: LinearLayout
    private lateinit var tvTotalAlertasFirebase: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_firebase_mock, container, false)

        // Inicializar vistas
        alertasContainer = view.findViewById(R.id.alertasFirebaseContainer)
        tvTotalAlertasFirebase = view.findViewById(R.id.tvTotalAlertasFirebase)

        // Inicializar referencias base a Firebase
        dbRefAlertasBase = FirebaseDatabase.getInstance().getReference("alertas")
        dbRefEstadosBase = FirebaseDatabase.getInstance().getReference("estados")

        // Cargar datos iniciales
        cargarTodasEntradas()

        return view
    }

    private fun cargarTodasEntradas() {
        // Limpiar la lista y el contenedor
        alertasContainer.removeAllViews()

        // Cargar alertas
        dbRefAlertasBase.limitToLast(10).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (childSnapshot in snapshot.children) {
                    val entrada = childSnapshot.value.toString() // Convertir a String para mostrarlo tal cual
                    val vista = crearVistaEntradaFirebase(entrada)
                    alertasContainer.addView(vista)
                }
                actualizarContador()
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("FirebaseMock", "Error al leer alertas: ${error.message}")
            }
        })

        // Cargar estados
        dbRefEstadosBase.limitToLast(10).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (childSnapshot in snapshot.children) {
                    val entrada = childSnapshot.value.toString() // Convertir a String para mostrarlo tal cual
                    val vista = crearVistaEntradaFirebase(entrada)
                    alertasContainer.addView(vista)
                }
                actualizarContador()
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("FirebaseMock", "Error al leer estados: ${error.message}")
            }
        })
    }

    private fun actualizarContador() {
        val total = alertasContainer.childCount
        tvTotalAlertasFirebase.text = "ALERTAS Y ESTADOS EN FIREBASE ($total)"
    }

    private fun crearVistaEntradaFirebase(texto: String): View {
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.card_background) // Reutiliza tu drawable de fondo de tarjeta
            setPadding(12, 12, 12, 12)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 8) // Margen inferior entre entradas
            }
        }

        val textView = TextView(requireContext()).apply {
            text = texto
            setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            setTextSize(12f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        layout.addView(textView)

        return layout
    }
}