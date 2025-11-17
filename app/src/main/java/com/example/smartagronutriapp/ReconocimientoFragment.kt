package com.example.smartagronutriapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.fragment.app.Fragment

class ReconocimientoFragment : Fragment() {

    private lateinit var btnActivarCamara: Button
    private lateinit var btnRegistrarRostro: Button
    private lateinit var btnDetenerCamara: Button

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_reconocimiento, container, false)

        btnActivarCamara = view.findViewById(R.id.btnActivarCamara)
        btnRegistrarRostro = view.findViewById(R.id.btnRegistrarRostro)
        btnDetenerCamara = view.findViewById(R.id.btnDetenerCamara)

        // Lógica simple por ahora: mostrar un Toast
        btnActivarCamara.setOnClickListener {
            Toast.makeText(requireContext(), "Cámara activada (simulación)", Toast.LENGTH_SHORT).show()
        }

        btnRegistrarRostro.setOnClickListener {
            Toast.makeText(requireContext(), "Registrando rostro... (simulación)", Toast.LENGTH_SHORT).show()
        }

        btnDetenerCamara.setOnClickListener {
            Toast.makeText(requireContext(), "Cámara detenida (simulación)", Toast.LENGTH_SHORT).show()
        }

        return view
    }
}