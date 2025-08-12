package com.example.bastajava;

import android.graphics.Color;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.TextView;
import android.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import android.media.AudioAttributes;
import android.media.SoundPool;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;


public class MainActivity extends AppCompatActivity {

    private GridLayout gridLetras;
    private CountDownTimer timer;
    private TextView preguntaText;
    private final String[] preguntas = {
            "Nombre de una ciudad", "Nombre de un animal", "Nombre de una fruta"
    };
    private Button btnCronometro;
    private Button btnSiguiente;
    private boolean tiempoCorriendo = false;
    private boolean tiempoAgotado = false;
    private List<String> listaPreguntas = new ArrayList<>();
    private final List<String> preguntasUsadas = new ArrayList<>();
    private SoundPool soundPool;
    private int tickSoundId;
    private boolean soundLoaded = false;




    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        gridLetras = findViewById(R.id.gridLetras);
        preguntaText = findViewById(R.id.preguntaText);
        btnCronometro = findViewById(R.id.btnCronometro); // Mueve esta línea aquí arriba
        btnSiguiente = findViewById(R.id.btnSiguiente);

        setupSoundPool();

        btnCronometro.setOnClickListener(v -> {
            if (tiempoAgotado) return;

            if (tiempoCorriendo) {
                detenerTimer();
            } else {
                startTimer();
            }

            tiempoCorriendo = !tiempoCorriendo;
            actualizarBotonCronometro();
        });

        btnSiguiente.setOnClickListener(v -> {
            detenerTimer();
            tiempoAgotado = false;
            actualizarBotonCronometro();

            String siguiente = obtenerPreguntaSinRepetir();
            if (siguiente != null) {
                preguntaText.setText(siguiente);
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("¡Siguiente pregunta!")
                        .setMessage(siguiente)
                        .setPositiveButton("OK", null)
                        .show();
            } else {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("¡Fin del juego!")
                        .setMessage("Ya no quedan preguntas disponibles.")
                        .setPositiveButton("OK", null)
                        .show();
                        btnSiguiente.setEnabled(false);
            }
            for (int i = 0; i < gridLetras.getChildCount(); i++) {
                // Obtenemos cada vista hija del GridLayout
                android.view.View childView = gridLetras.getChildAt(i);
                // Verificamos si la vista es un Botón (para evitar ClassCastException si hubiera otras vistas)
                if (childView instanceof Button) {
                    Button letraButton = (Button) childView;
                    letraButton.setEnabled(true); // Habilita el botón
                    letraButton.setBackgroundColor(Color.parseColor("#FF5457")); // Colorea en blanco
                }
            }
        });

        // preguntaText.setText(preguntas[0]); // Esta línea también parece redundante ahora que tienes mostrarPreguntaInicial()

        cargarPreguntasDesdeArchivo();
        mostrarPreguntaInicial(); // Esto ya muestra una pregunta y una alerta
        crearBotones();
        actualizarBotonCronometro(); // establece el estado inicial del botón
    }

    private void crearBotones() {
        char[] letras = "ABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();

        // Calculamos el número de columnas, debe coincidir con el XML (ej. 6)
        int columnas = 6;

        for (int i = 0; i < letras.length; i++) {
            Button btn = new Button(this);
            btn.setText(String.valueOf(letras[i]));

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0; // fuerza distribución por peso
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f); // 1f para ocupar equitativamente
            params.setMargins(4, 4, 4, 4);
            btn.setLayoutParams(params);
            btn.setBackgroundColor(Color.parseColor("#FF5457")); // Colorea en blanco

            btn.setTextSize(40); // ¡Letra más grande!


            btn.setOnClickListener(v -> {
                btn.setEnabled(false); // Bloquea la letra
                btn.setBackgroundColor(Color.parseColor("#750002")); // gris
                startTimer(); // Reinicia el tiempo
                tiempoCorriendo = true;
                actualizarBotonCronometro();
            });

            gridLetras.addView(btn);
        }
    }

    private void startTimer() {
        if (timer != null) timer.cancel();
        timer = new CountDownTimer(10000, 1000) {
            public void onTick(long millisUntilFinished) {}

            public void onFinish() {
                tiempoAgotado = true;
                tiempoCorriendo = false;
                actualizarBotonCronometro();

                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("¡Tiempo terminado!")
                        .setMessage("Nadie respondió a tiempo.")
                        .setPositiveButton("OK", null)
                        .show();
            }
        }.start();
    }

    private void detenerTimer() {
        if (timer != null) timer.cancel();
    }
    private void actualizarBotonCronometro() {
        if (tiempoAgotado) {
            btnCronometro.setText("Sin tiempo");
            btnCronometro.setBackgroundColor(Color.parseColor("#F44336")); // rojo
        } else if (tiempoCorriendo) {
            btnCronometro.setText("Parar");
            btnCronometro.setBackgroundColor(Color.parseColor("#4CAF50")); // verde
        } else {
            btnCronometro.setText("Iniciar");
            btnCronometro.setBackgroundColor(Color.parseColor("#9C27B0")); // morado
        }
    }

    private void cargarPreguntasDesdeArchivo() {
        try {
            InputStream inputStream = getResources().openRawResource(R.raw.preguntas);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            String linea;
            while ((linea = reader.readLine()) != null) {
                listaPreguntas.add(linea);
            }
            reader.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void mostrarPreguntaInicial() {
        String pregunta = obtenerPreguntaSinRepetir();
        preguntaText.setText(pregunta);

        new AlertDialog.Builder(MainActivity.this)
                .setTitle("¡Comienza el juego!")
                .setMessage(pregunta)
                .setCancelable(false)
                .setPositiveButton("OK", null)
                .show();
    }

    private String obtenerPreguntaSinRepetir() {
        List<String> restantes = new ArrayList<>();
        for (String p : listaPreguntas) {
            if (!preguntasUsadas.contains(p)) {
                restantes.add(p);
            }
        }

        if (!restantes.isEmpty()) {
            String seleccionada = restantes.get(new Random().nextInt(restantes.size()));
            preguntasUsadas.add(seleccionada);
            return seleccionada;
        } else {
            return null; // Ya no hay preguntas
        }
    }

    private void setupSoundPool() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            soundPool = new SoundPool.Builder()
                    .setMaxStreams(1) // Solo necesitamos un sonido a la vez
                    .setAudioAttributes(audioAttributes)
                    .build();
        } else {
            // Para versiones anteriores a Lollipop
            soundPool = new SoundPool(1, AudioManager.STREAM_MUSIC, 0);
        }

        // Cargar el sonido (reemplaza 'tick_tock' con el nombre EXACTO de tu archivo en res/raw, sin extensión)
        // Ejemplo: si tu archivo es R.raw.mi_sonido_tick, usa R.raw.mi_sonido_tick
        tickSoundId = soundPool.load(this, R.raw.tictac, 1); // El '1' es la prioridad

        soundPool.setOnLoadCompleteListener(new SoundPool.OnLoadCompleteListener() {
            @Override
            public void onLoadComplete(SoundPool sp, int sampleId, int status) {
                if (status == 0) {
                    // El sonido se cargó correctamente
                    soundLoaded = true;
                } else {
                    // Error al cargar el sonido
                    soundLoaded = false;
                    // Opcional: Log.e("SoundPool", "Error cargando sonido, status: " + status);
                }
            }
        });
    }
}