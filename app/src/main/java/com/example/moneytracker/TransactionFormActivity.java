package com.example.moneytracker;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat; // Necesario para getColor en versiones anteriores

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;
import android.widget.TextView;
import android.text.TextWatcher;
import android.text.Editable;
import android.util.Log;

// NUEVAS IMPORTACIONES PARA NOTIFICACIÓN
import android.app.NotificationManager;
import android.app.NotificationChannel;
import android.os.Build;
import android.graphics.Color;
import android.content.Context;
// ----------------------------------------

import com.example.moneytracker.utils.ConfigManager;
import com.example.moneytracker.utils.DateUtils;
import com.example.moneytracker.models.Category;
import com.example.moneytracker.models.Transaction;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;


public class TransactionFormActivity extends AppCompatActivity {

    private EditText etAmount, etDescription, etDate;
    private RadioGroup rgTransactionType;
    private Spinner spinnerCategory, spinnerPaymentMethod;
    private Button btnSaveTransaction;

    private TextView tvBaseCurrencySymbol;
    private Spinner spinnerForeignCurrency;
    private Button btnConvert;
    private TextView tvConvertedAmount;

    private ConfigManager configManager;
    private Map<String, Double> exchangeRates;
    private final DecimalFormat df = new DecimalFormat("#,##0.00");

    private DBManager dbManager;
    private List<Category> currentCategories;
    private String currentTransactionType = Transaction.TYPE_EXPENSE;

    private String baseCurrency;

    // CONSTANTES DE NOTIFICACIÓN
    private static final String CHANNEL_ID = "budget_alerts_channel";
    private static final int NOTIFICATION_ID = 101;
    private static final double BUDGET_THRESHOLD = 0.8; // 80%
    // ----------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_form);

        dbManager = new DBManager(this);
        configManager = new ConfigManager(this);

        // 1. Enlazar vistas
        etAmount = findViewById(R.id.etAmount);
        etDescription = findViewById(R.id.etDescription);
        etDate = findViewById(R.id.etDate);
        rgTransactionType = findViewById(R.id.rgTransactionType);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        spinnerPaymentMethod = findViewById(R.id.spinnerPaymentMethod);
        btnSaveTransaction = findViewById(R.id.btnSaveTransaction);

        tvBaseCurrencySymbol = findViewById(R.id.tvBaseCurrencySymbol);
        spinnerForeignCurrency = findViewById(R.id.spinnerForeignCurrency);
        btnConvert = findViewById(R.id.btnConvert);
        tvConvertedAmount = findViewById(R.id.tvConvertedAmount);

        // Configuración de la Moneda Base y Tasas
        baseCurrency = configManager.getBaseCurrency();
        exchangeRates = configManager.loadExchangeRates();
        tvBaseCurrencySymbol.setText(baseCurrency);

        // 2. Configurar Spinners
        setupPaymentMethodSpinner();
        loadCategories(currentTransactionType);
        setupForeignCurrencySpinner();

        // 3. Configurar Listeners
        rgTransactionType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbExpense) {
                currentTransactionType = Transaction.TYPE_EXPENSE;
            } else if (checkedId == R.id.rbIncome) {
                currentTransactionType = Transaction.TYPE_INCOME;
            }
            loadCategories(currentTransactionType);
        });

        etDate.setOnClickListener(v -> showDatePickerDialog());
        setCurrentDate();

        // Listener para guardar transacción
        btnSaveTransaction.setOnClickListener(v -> saveTransaction());

        // Listener para el botón de conversión LOCAL
        btnConvert.setOnClickListener(v -> convertCurrencyLocal());

        // Listener para limpiar el resultado de la conversión si se edita el monto
        etAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tvConvertedAmount.setVisibility(View.GONE);
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        // CREAR CANAL DE NOTIFICACIÓN
        createNotificationChannel();
    }

    // ========================================================================
    // LÓGICA DE UTILIDADES Y SPINNERS
    // ========================================================================

    private void setupPaymentMethodSpinner() {
        List<String> methods = Arrays.asList("Efectivo", "Tarjeta de Crédito", "Tarjeta de Débito", "Transferencia");
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, methods);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPaymentMethod.setAdapter(adapter);
    }

    private void setCurrentDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        etDate.setText(sdf.format(new Date()));
    }

    private void loadCategories(String type) {
        currentCategories = dbManager.getCategoriesByType(type);

        ArrayAdapter<Category> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, currentCategories);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
    }

    private void showDatePickerDialog() {
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    String displayDate = selectedDay + "/" + (selectedMonth + 1) + "/" + selectedYear;
                    etDate.setText(displayDate);
                }, year, month, day);
        datePickerDialog.show();
    }

    // ========================================================================
    // LÓGICA DE CONVERSIÓN LOCAL
    // ========================================================================

    private void setupForeignCurrencySpinner() {
        if (exchangeRates.isEmpty()) {
            Toast.makeText(this, "⚠️ Tasas de cambio no disponibles. Actualice en Configuración.", Toast.LENGTH_LONG).show();
            btnConvert.setEnabled(false);
            return;
        }

        List<String> availableCurrencies = new ArrayList<>(exchangeRates.keySet());
        availableCurrencies.remove(baseCurrency);
        Collections.sort(availableCurrencies);

        availableCurrencies.add(0, "Seleccionar Moneda");

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, availableCurrencies);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerForeignCurrency.setAdapter(adapter);
    }

    private void convertCurrencyLocal() {
        String amountStr = etAmount.getText().toString().trim();
        String selectedForeignCurrency = spinnerForeignCurrency.getSelectedItem().toString();

        if (TextUtils.isEmpty(amountStr) || selectedForeignCurrency.equals("Seleccionar Moneda")) {
            Toast.makeText(this, "Ingrese el monto y seleccione la moneda a convertir.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (exchangeRates.isEmpty()) {
            Toast.makeText(this, "Tasas de cambio no cargadas. Actualice en Configuración.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double amount = Double.parseDouble(amountStr);

            Double foreignRate = exchangeRates.get(selectedForeignCurrency);

            if (foreignRate == null || foreignRate == 0) {
                Toast.makeText(this, "Tasa para " + selectedForeignCurrency + " no disponible.", Toast.LENGTH_SHORT).show();
                return;
            }

            // Conversión: Monto en moneda extranjera / Tasa de moneda extranjera
            double convertedAmount = amount / foreignRate;

            String result = String.format(
                    "Equivalente en %s: %s %s",
                    baseCurrency,
                    baseCurrency,
                    df.format(convertedAmount)
            );

            tvConvertedAmount.setText(result);
            tvConvertedAmount.setVisibility(View.VISIBLE);

            Toast.makeText(this, "Monto convertido exitosamente. Se guardará en " + baseCurrency, Toast.LENGTH_SHORT).show();

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Monto inválido.", Toast.LENGTH_SHORT).show();
        }
    }

    // ========================================================================
    // LÓGICA DE NOTIFICACIÓN DE PRESUPUESTO
    // ========================================================================

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Alertas de Presupuesto";
            String description = "Notificaciones para alertar sobre el uso del presupuesto.";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);
            channel.enableLights(true);
            channel.setLightColor(Color.RED);
            channel.enableVibration(true);

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private void sendBudgetAlertNotification(String title, String message) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_warning)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setColor(Color.RED)
                .setAutoCancel(true);

        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.notify(NOTIFICATION_ID, builder.build());
        }
    }

    /**
     * Verifica el estado del presupuesto y envía una notificación si se supera el umbral.
     */
    private void checkBudgetAndNotify() {
        double budgetAmount = configManager.getConfig().getMonthlyBudget();

        if (budgetAmount <= 0) return;

        int startDay = configManager.getConfig().getStartDayOfMonth();
        String[] period = DateUtils.getCurrentBudgetPeriod(startDay);

        Map<String, Double> summary = dbManager.getMonthlySummary(period[0], period[1]);
        double currentExpenses = summary.getOrDefault(Transaction.TYPE_EXPENSE, 0.0);

        double threshold = budgetAmount * BUDGET_THRESHOLD;

        // 1. Verificación: Gasto supera el presupuesto TOTAL
        if (currentExpenses > budgetAmount) {
            double excess = currentExpenses - budgetAmount;
            String title = "⚠️ ¡PRESUPUESTO EXCEDIDO! ⚠️";
            String message = String.format(
                    "Has gastado %s%s, excediendo tu presupuesto de %s%s por %s%s.",
                    baseCurrency, df.format(currentExpenses),
                    baseCurrency, df.format(budgetAmount),
                    baseCurrency, df.format(excess)
            );
            sendBudgetAlertNotification(title, message);

            // 2. Verificación: Gasto supera el umbral (80%)
        } else if (currentExpenses > threshold) {
            double remaining = budgetAmount - currentExpenses;
            String title = "🔔 Alerta de Presupuesto (80%)";
            String message = String.format(
                    "Estás al %.0f%% de tu presupuesto. Has gastado %s%s. Te restan %s%s.",
                    BUDGET_THRESHOLD * 100,
                    baseCurrency, df.format(currentExpenses),
                    baseCurrency, df.format(remaining)
            );
            sendBudgetAlertNotification(title, message);
        }
    }

    // ========================================================================
    // LÓGICA DE GUARDADO DE TRANSACCIÓN
    // ========================================================================

    private void saveTransaction() {
        String amountStr = etAmount.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String dateDisplay = etDate.getText().toString().trim();
        String paymentMethod = spinnerPaymentMethod.getSelectedItem().toString();

        // 1. Validaciones
        if (TextUtils.isEmpty(amountStr) || TextUtils.isEmpty(dateDisplay)) {
            Toast.makeText(this, "Monto y Fecha son obligatorios.", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                Toast.makeText(this, "El monto debe ser positivo.", Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Monto inválido.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (currentCategories.isEmpty()) {
            Toast.makeText(this, "No hay categorías disponibles. Verifica la BD.", Toast.LENGTH_LONG).show();
            return;
        }

        Category selectedCategory = (Category) spinnerCategory.getSelectedItem();

        // 2. DETERMINAR MONTO FINAL A GUARDAR
        double amountToSave;

        if (tvConvertedAmount != null && tvConvertedAmount.getVisibility() == View.VISIBLE) {
            String convertedText = tvConvertedAmount.getText().toString();
            try {
                // Extraer el monto numérico del texto convertido
                String numericPart = convertedText.substring(convertedText.lastIndexOf(":") + 1).trim();
                numericPart = numericPart.replace(baseCurrency, "")
                        .replace(",", "")
                        .trim();
                amountToSave = Double.parseDouble(numericPart);

            } catch (Exception e) {
                Log.e("TransactionForm", "Error al parsear monto convertido. Usando monto original. Error: " + e.getMessage());
                amountToSave = amount;
            }
        } else {
            amountToSave = amount;
        }

        // 3. Preparación de la Transacción
        String dateDB;
        try {
            SimpleDateFormat sdfDisplay = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            SimpleDateFormat sdfDB = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date parsedDate = sdfDisplay.parse(dateDisplay);
            dateDB = sdfDB.format(parsedDate);
        } catch (Exception e) {
            Toast.makeText(this, "Error al procesar la fecha.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Crear objeto Transaction
        Transaction transaction = new Transaction();
        transaction.setType(currentTransactionType);
        transaction.setAmount(amountToSave);
        transaction.setCategory(selectedCategory.getName());
        transaction.setDescription(description);
        transaction.setDate(dateDB);
        transaction.setPaymentMethod(paymentMethod);
        transaction.setCreatedAt(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));

        // 4. Inserción en la BD
        long id = dbManager.insertTransaction(transaction);

        if (id > 0) {
            Toast.makeText(this, "Transacción guardada correctamente (ID: " + id + ").", Toast.LENGTH_SHORT).show();

            // 5. VERIFICAR PRESUPUESTO DESPUÉS DE GUARDAR UN GASTO
            if (currentTransactionType.equals(Transaction.TYPE_EXPENSE)) {
                checkBudgetAndNotify();
            }

            finish();
        } else {
            Toast.makeText(this, "Error al guardar la transacción.", Toast.LENGTH_LONG).show();
        }
    }
}