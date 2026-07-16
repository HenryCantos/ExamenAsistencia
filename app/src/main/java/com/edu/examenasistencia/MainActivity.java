package com.edu.examenasistencia;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import com.edu.examenasistencia.databinding.ActivityMainBinding;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Inicializar View Binding
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Inicializar la base de datos de Cloud Firestore
        db = FirebaseFirestore.getInstance();

        // 1. Configurar botón para Grabar el porcentaje
        binding.btnGrabar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                procesarYGrabar();
            }
        });

        // 2. Configurar botón para Presentar Resultados desde la BD
        binding.btnPresentar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                presentarResultadosDesdeBD();
            }
        });
    }

    private void procesarYGrabar() {
        String curso = binding.etCurso.getText().toString().trim();
        String inglesStr = binding.etAsistenciasIngles.getText().toString().trim();
        String progStr = binding.etAsistenciasProg.getText().toString().trim();

        // Validar que los campos no estén vacíos
        if (curso.isEmpty() || inglesStr.isEmpty() || progStr.isEmpty()) {
            Toast.makeText(this, "Por favor, complete todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        int asistenciasIngles = Integer.parseInt(inglesStr);
        int asistenciasProg = Integer.parseInt(progStr);

        // Validaciones estrictas de los rangos de la imagen del examen
        if (asistenciasIngles > 4 || asistenciasIngles < 0) {
            Toast.makeText(this, "Las asistencias de Inglés deben ser entre 0 y 4 días", Toast.LENGTH_SHORT).show();
            return;
        }
        if (asistenciasProg > 5 || asistenciasProg < 0) {
            Toast.makeText(this, "Las asistencias de Programación deben ser entre 0 y 5 días", Toast.LENGTH_SHORT).show();
            return;
        }

        // Cálculos matemáticos de los porcentajes solicitados
        double porcentajeIngles = (asistenciasIngles / 4.0) * 100;
        double porcentajeProg = (asistenciasProg / 5.0) * 100;
        // Total acumulado a la semana considerando un total de 9 días de clase posibles
        double porcentajeSemanal = ((asistenciasIngles + asistenciasProg) / 9.0) * 100;

        // Mostrar los resultados calculados inmediatamente en la UI
        binding.tvPorcentajeIngles.setText(String.format("Porcentaje Inglés: %.2f%%", porcentajeIngles));
        binding.tvPorcentajeProg.setText(String.format("Porcentaje Programación: %.2f%%", porcentajeProg));
        binding.tvPorcentajeSemana.setText(String.format("Total porcentaje a la semana: %.2f%%", porcentajeSemanal));

        // Estructura de mapa para Firebase Firestore
        Map<String, Object> examenData = new HashMap<>();
        examenData.put("curso", curso);
        examenData.put("porcentaje_ingles", porcentajeIngles);
        examenData.put("porcentaje_programacion", porcentajeProg);
        examenData.put("porcentaje_semanal", porcentajeSemanal);
        examenData.put("timestamp", com.google.firebase.Timestamp.now());

        // Guardar el registro en la colección "ExamenAsistencias"
        db.collection("ExamenAsistencias")
                .add(examenData)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(MainActivity.this, "Porcentaje grabado en Firebase", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(MainActivity.this, "Error al guardar en la BD: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void presentarResultadosDesdeBD() {
        // Consultar el último registro insertado basándonos en la marca de tiempo (timestamp)
        db.collection("ExamenAsistencias")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        String curso = queryDocumentSnapshots.getDocuments().get(0).getString("curso");
                        double pctIngles = queryDocumentSnapshots.getDocuments().get(0).getDouble("porcentaje_ingles");
                        double pctProg = queryDocumentSnapshots.getDocuments().get(0).getDouble("porcentaje_programacion");
                        double pctSemana = queryDocumentSnapshots.getDocuments().get(0).getDouble("porcentaje_semanal");

                        // Actualizar la interfaz de usuario con los datos de Firebase
                        binding.etCurso.setText(curso);
                        binding.tvPorcentajeIngles.setText(String.format("Porcentaje Inglés: %.2f%%", pctIngles));
                        binding.tvPorcentajeProg.setText(String.format("Porcentaje Programación: %.2f%%", pctProg));
                        binding.tvPorcentajeSemana.setText(String.format("Total porcentaje a la semana: %.2f%%", pctSemana));

                        Toast.makeText(MainActivity.this, "Resultados cargados desde la nube", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(MainActivity.this, "No se encontraron registros en la BD", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(MainActivity.this, "Error al consultar: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}