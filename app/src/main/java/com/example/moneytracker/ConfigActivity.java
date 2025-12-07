package com.example.moneytracker;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import android.util.Log;
import android.widget.TextView;

import com.example.moneytracker.models.UserConfig;
import com.example.moneytracker.utils.ConfigManager;

import com.example.moneytracker.api.RetrofitClient;
import com.example.moneytracker.api.ExchangeRateService;
import com.example.moneytracker.models.ExchangeRateResponse;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;


public class ConfigActivity extends AppCompatActivity {

    private EditText etUserName, etMonthlyBudget;
    private Spinner spinnerCurrency, spinnerStartDay;
    private Button btnSaveConfig;

    private Button btnUpdateRates;
    private TextView tvLastUpdate;
    // ---------------------------------

    private ConfigManager configManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_config);

        configManager = new ConfigManager(this);

        etUserName = findViewById(R.id.etUserName);
        etMonthlyBudget = findViewById(R.id.etMonthlyBudget);
        spinnerCurrency = findViewById(R.id.spinnerCurrency);
        spinnerStartDay = findViewById(R.id.spinnerStartDay);
        btnSaveConfig = findViewById(R.id.btnSaveConfig);

        btnUpdateRates = findViewById(R.id.btnUpdateRates);
        tvLastUpdate = findViewById(R.id.tvLastUpdate);
        // ---------------------------------

        setupCurrencySpinner();
        setupStartDaySpinner();


        loadExistingConfig();

        btnSaveConfig.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveInitialConfig();
            }
        });

        if (btnUpdateRates != null) {
            btnUpdateRates.setOnClickListener(v -> {
                String baseCurrency = configManager.getBaseCurrency();
                if (baseCurrency.isEmpty() || baseCurrency.equals("USD")) {
                    baseCurrency = spinnerCurrency.getSelectedItem().toString();
                }
                updateAndSaveExchangeRates(baseCurrency);
            });
        }

        updateLastUpdateDisplay();
        // ----------------------------------------------------
    }

    private void loadExistingConfig() {
        if (configManager.isConfigured()) {
            UserConfig config = configManager.getConfig();
            etUserName.setText(config.getName());
            etMonthlyBudget.setText(String.valueOf(config.getMonthlyBudget()));

            ArrayAdapter<String> currencyAdapter = (ArrayAdapter<String>) spinnerCurrency.getAdapter();
            if (currencyAdapter != null) {
                int position = currencyAdapter.getPosition(config.getBaseCurrency());
                spinnerCurrency.setSelection(position);
            }

            ArrayAdapter<Integer> dayAdapter = (ArrayAdapter<Integer>) spinnerStartDay.getAdapter();
            if (dayAdapter != null) {
                int position = dayAdapter.getPosition(config.getStartDayOfMonth());
                spinnerStartDay.setSelection(position);
            }
        }
    }

    private void setupCurrencySpinner() {
        // Monedas comunes
        List<String> currencies = Arrays.asList("USD", "EUR", "GBP", "JPY", "MXN", "COP", "CLP");
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, currencies);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCurrency.setAdapter(adapter);
    }

    private void setupStartDaySpinner() {
        // Días del 1 al 28 (para evitar problemas con meses cortos)
        List<Integer> days = IntStream.rangeClosed(1, 28)
                .boxed()
                .collect(Collectors.toList());
        ArrayAdapter<Integer> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, days);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStartDay.setAdapter(adapter);
        // Seleccionar el día 1 por defecto
        spinnerStartDay.setSelection(0);
    }

    private void saveInitialConfig() {
        String name = etUserName.getText().toString().trim();
        String budgetStr = etMonthlyBudget.getText().toString().trim();
        String currency = spinnerCurrency.getSelectedItem().toString();
        int startDay = (int) spinnerStartDay.getSelectedItem();

        // Validación
        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(budgetStr)) {
            Toast.makeText(this, "Completa todos los campos.", Toast.LENGTH_SHORT).show();
            return;
        }

        double budget;
        try {
            budget = Double.parseDouble(budgetStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Presupuesto debe ser un número válido.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Crear objeto de configuración
        UserConfig config = new UserConfig(name, budget, currency, startDay);

        // Guardar usando ConfigManager
        configManager.saveConfig(config);

        Toast.makeText(this, "Configuración guardada. ¡Bienvenido, " + name + "!", Toast.LENGTH_LONG).show();

        // updateAndSaveExchangeRates(currency);

        // Navegar al Dashboard después de guardar
        Intent intent = new Intent(ConfigActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    private void updateAndSaveExchangeRates(String baseCurrency) {
        // Puedes añadir aquí la lógica para mostrar un ProgressBar
        Toast.makeText(this, "Actualizando tasas, espere...", Toast.LENGTH_SHORT).show();

        ExchangeRateService service = RetrofitClient.getExchangeRateService();
        Call<ExchangeRateResponse> call = service.getRates(baseCurrency);

        call.enqueue(new Callback<ExchangeRateResponse>() {
            @Override
            public void onResponse(Call<ExchangeRateResponse> call, Response<ExchangeRateResponse> response) {
                // Ocultar ProgressBar

                if (response.isSuccessful() && response.body() != null) {
                    Map<String, Double> rates = response.body().getRates();

                    configManager.saveExchangeRates(rates);
                    configManager.setLastRateUpdateTime(System.currentTimeMillis());

                    Log.d("API", "Tasas actualizadas y guardadas con éxito.");
                    Toast.makeText(getApplicationContext(), "✅ Tasas de cambio actualizadas.", Toast.LENGTH_SHORT).show();

                    updateLastUpdateDisplay(); // Actualizar el texto en la pantalla

                } else {
                    Toast.makeText(getApplicationContext(), "Error al obtener tasas: Código " + response.code(), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ExchangeRateResponse> call, Throwable t) {
                // Ocultar ProgressBar
                Log.e("API", "Error de conexión: " + t.getMessage());
                Toast.makeText(getApplicationContext(), "Error de conexión. Verifique su internet.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void updateLastUpdateDisplay() {
        if (tvLastUpdate != null) {
            long lastUpdate = configManager.getLastRateUpdateTime();
            if (lastUpdate > 0) {
                // Formatear el timestamp a una cadena legible
                String formattedDate = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                        .format(new Date(lastUpdate));
                tvLastUpdate.setText("Última actualización: " + formattedDate);
                tvLastUpdate.setVisibility(View.VISIBLE);
            } else {
                tvLastUpdate.setText("Tasas nunca actualizadas.");
                tvLastUpdate.setVisibility(View.VISIBLE);
            }
        }
    }
}