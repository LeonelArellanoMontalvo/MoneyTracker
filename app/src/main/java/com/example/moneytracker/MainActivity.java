package com.example.moneytracker;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.appcompat.app.AlertDialog;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.Manifest;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.Build;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.annotation.NonNull;

import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.ProgressBar;
import android.widget.Toast;
import android.graphics.Color;
import android.view.View;

import com.example.moneytracker.adapters.TransactionAdapter;
import com.example.moneytracker.models.Transaction;
import com.example.moneytracker.utils.ConfigManager;
import com.example.moneytracker.utils.DateUtils;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;


public class MainActivity extends AppCompatActivity implements TransactionAdapter.OnItemClickListener {

    private static final int PERMISSION_REQUEST_CODE = 10;

    private ConfigManager configManager;
    private DBManager dbManager;
    private RecyclerView rvTransactions;
    private TransactionAdapter transactionAdapter;
    private FloatingActionButton fabAddTransaction;
    private FloatingActionButton fabViewStats;

    private TextView tvCurrentBalance, tvTotalIncome, tvTotalExpense, tvBudgetProgressLabel;
    private ProgressBar pbBudgetProgress;

    private Spinner spinnerFilterType, spinnerFilterCategory, spinnerFilterPeriod;
    private String currentFilterType = "Todos";
    private String currentFilterCategory = "Todas";
    private String currentFilterPeriod = "Actual";
    // ------------------------------------

    private String currencySymbol = "$";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        configManager = new ConfigManager(this);

        if (!configManager.isConfigured()) {
            Intent intent = new Intent(MainActivity.this, ConfigActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        dbManager = new DBManager(this);

        currencySymbol = configManager.getBaseCurrency();

        scheduleBudgetCheck();

        requestNotificationPermission();

        // Enlaces de vistas
        tvCurrentBalance = findViewById(R.id.tvCurrentBalance);
        tvTotalIncome = findViewById(R.id.tvTotalIncome);
        tvTotalExpense = findViewById(R.id.tvTotalExpense);
        tvBudgetProgressLabel = findViewById(R.id.tvBudgetProgressLabel);
        pbBudgetProgress = findViewById(R.id.pbBudgetProgress);

        rvTransactions = findViewById(R.id.rvTransactions);
        fabAddTransaction = findViewById(R.id.fabAddTransaction);
        fabViewStats = findViewById(R.id.fabViewStats);

        spinnerFilterType = findViewById(R.id.spinnerFilterType);
        spinnerFilterCategory = findViewById(R.id.spinnerFilterCategory);
        spinnerFilterPeriod = findViewById(R.id.spinnerFilterPeriod);
        // ---------------------------------


        transactionAdapter = new TransactionAdapter(this, new ArrayList<>(), currencySymbol, this);
        rvTransactions.setAdapter(transactionAdapter);

        setupFilterSpinners();
        // ------------------------------------------------

        fabAddTransaction.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, TransactionFormActivity.class);
            startActivity(intent);
        });

        fabViewStats.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, StatsActivity.class);
            startActivity(intent);
        });
    }

    private void setupFilterSpinners() {
        // --- 1. Filtro por Tipo (Gasto/Ingreso/Todos) ---
        List<String> types = Arrays.asList("Todos", Transaction.TYPE_EXPENSE, Transaction.TYPE_INCOME);
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, types);
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilterType.setAdapter(typeAdapter);
        spinnerFilterType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentFilterType = (String) parent.getItemAtPosition(position);
                // Al cambiar el tipo, recargamos categorías y transacciones
                loadFilterCategories(currentFilterType);
                loadFilteredTransactions();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // --- 2. Filtro por Categoría ---
        spinnerFilterCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentFilterCategory = (String) parent.getItemAtPosition(position);
                loadFilteredTransactions();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // --- 3. Filtro por Periodo (Actual/Anterior/Todos) ---
        List<String> periods = Arrays.asList("Actual", "Mes Anterior", "Todos");
        ArrayAdapter<String> periodAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, periods);
        periodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilterPeriod.setAdapter(periodAdapter);
        spinnerFilterPeriod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentFilterPeriod = (String) parent.getItemAtPosition(position);
                loadFilteredTransactions();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // Carga inicial de categorías
        loadFilterCategories(currentFilterType);
    }

    private void loadFilterCategories(String transactionType) {
        String typeForDb = transactionType.equals("Todos") ? null : transactionType;
        List<String> categoryNames = dbManager.getCategoryNamesByType(typeForDb);

        // Añadir la opción "Todas" al inicio
        categoryNames.add(0, "Todas");

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categoryNames);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilterCategory.setAdapter(categoryAdapter);

        // Resetear la selección de categoría para que apunte a "Todas"
        currentFilterCategory = "Todas";
        spinnerFilterCategory.setSelection(0);
    }
    // -----------------------------------------------------------------

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        PERMISSION_REQUEST_CODE);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            } else {
                Toast.makeText(this, "Las alertas de presupuesto pueden no mostrarse sin permiso.", Toast.LENGTH_LONG).show();
            }
        }
    }


    @Override
    protected void onResume() {
        super.onResume();
        loadMonthlySummary();
        loadFilteredTransactions();
    }

    private void scheduleBudgetCheck() {
        Intent intent = new Intent(this, BudgetReceiver.class);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE);

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        long repeatInterval = AlarmManager.INTERVAL_HALF_DAY;

        if (alarmManager != null) {
            alarmManager.setInexactRepeating(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + 60000,
                    repeatInterval,
                    pendingIntent
            );
        }
    }

    private void loadMonthlySummary() {
        DecimalFormat df = new DecimalFormat("#,##0.00");

        double monthlyBudget = configManager.getConfig().getMonthlyBudget();
        int startDay = configManager.getConfig().getStartDayOfMonth();

        String[] period = DateUtils.getCurrentBudgetPeriod(startDay);
        String startDate = period[0];
        String endDate = period[1];

        Map<String, Double> summary = dbManager.getMonthlySummary(startDate, endDate);
        double totalIncome = summary.get(Transaction.TYPE_INCOME);
        double totalExpense = summary.get(Transaction.TYPE_EXPENSE);
        double balance = totalIncome - totalExpense;

        tvCurrentBalance.setText(String.format("%s%s", currencySymbol, df.format(balance)));
        tvCurrentBalance.setTextColor((balance < 0) ? Color.RED : Color.BLACK);

        tvTotalIncome.setText(String.format("+%s%s", currencySymbol, df.format(totalIncome)));
        tvTotalExpense.setText(String.format("-%s%s", currencySymbol, df.format(totalExpense)));

        double remainingBudget = monthlyBudget - totalExpense;
        double progressPercent = (monthlyBudget > 0) ? (totalExpense / monthlyBudget) * 100 : 0;
        int progressBarValue = (int) Math.min(progressPercent, 100);

        long daysRemaining = calculateDaysRemaining(endDate);

        String budgetLabel = String.format(Locale.getDefault(),
                "Presupuesto: %s%s de %s%s (Restan %d días)",
                currencySymbol, df.format(remainingBudget),
                currencySymbol, df.format(monthlyBudget),
                daysRemaining);

        tvBudgetProgressLabel.setText(budgetLabel);
        pbBudgetProgress.setProgress(progressBarValue);

        if (progressPercent >= 100) {
            tvBudgetProgressLabel.setTextColor(Color.RED);
            pbBudgetProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.RED));
        } else if (progressPercent >= 80) {
            tvBudgetProgressLabel.setTextColor(Color.parseColor("#FF9800"));
            pbBudgetProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FF9800")));
        } else {
            tvBudgetProgressLabel.setTextColor(Color.BLACK);
            pbBudgetProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#00BCD4")));
        }
    }

    private long calculateDaysRemaining(String endDate) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date end = sdf.parse(endDate);
            Date now = new Date();
            long diff = end.getTime() - now.getTime();
            return (diff / (1000 * 60 * 60 * 24)) + 1;
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    private void loadFilteredTransactions() {
        // 1. Determinar el rango de fechas (startDate, endDate) basado en el filtro de periodo
        String startDate = null;
        String endDate = null;

        int startDay = configManager.getConfig().getStartDayOfMonth();

        if (currentFilterPeriod.equals("Actual")) {
            String[] period = DateUtils.getCurrentBudgetPeriod(startDay);
            startDate = period[0];
            endDate = period[1];
        } else if (currentFilterPeriod.equals("Mes Anterior")) {
            String[] period = DateUtils.getPreviousBudgetPeriod(startDay);
            startDate = period[0];
            endDate = period[1];
        }
        // Si es "Todos", startDate y endDate permanecen null.

        // 2. Determinar el tipo y categoría a filtrar
        String typeFilter = currentFilterType.equals("Todos") ? null : currentFilterType;
        String categoryFilter = currentFilterCategory.equals("Todas") ? null : currentFilterCategory;

        // 3. Llamar a la DB con todos los parámetros
        List<Transaction> transactions = dbManager.getFilteredTransactions(
                typeFilter,
                categoryFilter,
                startDate,
                endDate
        );

        // 4. Actualizar la lista
        transactionAdapter.updateList(transactions);

        // Opcional: Mostrar un mensaje si la lista está vacía después de aplicar filtros
        if (transactions.isEmpty()) {
            Toast.makeText(this, "No hay transacciones para los filtros seleccionados.", Toast.LENGTH_SHORT).show();
        }
    }
    // -------------------------------------------------------------

    @Override
    public void onItemClick(Transaction transaction) {
        showEditDeleteDialog(transaction);
    }

    private void showEditDeleteDialog(final Transaction transaction) {
        final CharSequence[] options = {"Editar", "Eliminar"};

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Acciones para la Transacción del " + transaction.getDate());
        builder.setItems(options, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int item) {
                if (options[item].equals("Editar")) {
                    launchEditTransaction(transaction.getId());
                } else if (options[item].equals("Eliminar")) {
                    confirmDeleteTransaction(transaction.getId());
                }
            }
        });
        builder.show();
    }

    private void launchEditTransaction(long transactionId) {
        Intent intent = new Intent(MainActivity.this, TransactionFormActivity.class);
        intent.putExtra("TRANSACTION_ID", transactionId);
        startActivity(intent);
    }

    private void confirmDeleteTransaction(long transactionId) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar Transacción")
                .setMessage("¿Estás seguro de que deseas eliminar esta transacción?")
                .setPositiveButton("Eliminar", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        if (dbManager.deleteTransaction(transactionId) > 0) {
                            Toast.makeText(MainActivity.this, "Transacción eliminada.", Toast.LENGTH_SHORT).show();
                            loadMonthlySummary();
                            loadFilteredTransactions(); // 🚨 Actualizar con filtros
                        } else {
                            Toast.makeText(MainActivity.this, "Error al eliminar.", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}