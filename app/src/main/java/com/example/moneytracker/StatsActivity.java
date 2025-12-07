package com.example.moneytracker;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Log;

import lecho.lib.hellocharts.model.PieChartData;
import lecho.lib.hellocharts.model.SliceValue;
import lecho.lib.hellocharts.view.PieChartView;
import lecho.lib.hellocharts.util.ChartUtils;

import lecho.lib.hellocharts.view.LineChartView;
import lecho.lib.hellocharts.model.LineChartData;
import lecho.lib.hellocharts.model.Line;
import lecho.lib.hellocharts.model.PointValue;
import lecho.lib.hellocharts.model.Axis;
import lecho.lib.hellocharts.model.AxisValue;
import lecho.lib.hellocharts.model.Viewport;


import com.example.moneytracker.utils.ConfigManager;
import com.example.moneytracker.utils.DateUtils;
import com.example.moneytracker.models.Transaction;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Comparator;

public class StatsActivity extends AppCompatActivity {

    private PieChartView pieChartExpenses;
    private LineChartView lineChartBalance;

    private TextView tvStatsBalance, tvStatsIncome, tvStatsExpense;
    private TextView tvPieChartTitle, tvLineChartTitle;

    private Spinner spinnerStatsPeriod;

    private DBManager dbManager;
    private ConfigManager configManager;
    private String currencySymbol;
    private DecimalFormat df = new DecimalFormat("#,##0.00");
    private float scaledDensity;

    private String currentStartDate;
    private String currentEndDate;
    private String currentPeriodLabel = "Ciclo Actual";
    // ---------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);

        setTitle("Estadísticas y Reportes");

        dbManager = new DBManager(this);
        configManager = new ConfigManager(this);
        currencySymbol = configManager.getBaseCurrency();
        scaledDensity = getResources().getDisplayMetrics().scaledDensity;

        tvStatsBalance = findViewById(R.id.tvStatsBalance);
        tvStatsIncome = findViewById(R.id.tvStatsIncome);
        tvStatsExpense = findViewById(R.id.tvStatsExpense);

        spinnerStatsPeriod = findViewById(R.id.spinnerStatsPeriod);
        tvPieChartTitle = findViewById(R.id.tvPieChartTitle);
        tvLineChartTitle = findViewById(R.id.tvLineChartTitle);
        pieChartExpenses = findViewById(R.id.pieChartExpenses);
        lineChartBalance = findViewById(R.id.lineChartBalance);

        setupPeriodSpinner();
    }

    private void setupPeriodSpinner() {
        List<String> periods = Arrays.asList("Ciclo Actual", "Mes Anterior", "Últimos 3 Meses");
        ArrayAdapter<String> periodAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, periods);
        periodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatsPeriod.setAdapter(periodAdapter);

        spinnerStatsPeriod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedPeriod = (String) parent.getItemAtPosition(position);
                currentPeriodLabel = selectedPeriod;
                calculateDateRange(selectedPeriod);
                // 🚨 Cargar TODOS los datos con el nuevo rango de fechas
                loadAllChartsAndSummary();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Default al ciclo actual
                calculateDateRange("Ciclo Actual");
                loadAllChartsAndSummary();
            }
        });

        calculateDateRange("Ciclo Actual");
        loadAllChartsAndSummary();
    }

    private void calculateDateRange(String periodSelection) {
        int startDay = configManager.getConfig().getStartDayOfMonth();
        String[] period;

        switch (periodSelection) {
            case "Mes Anterior":
                period = DateUtils.getPreviousBudgetPeriod(startDay);
                break;
            case "Últimos 3 Meses":
                // Asume que ya implementaste getLastThreeBudgetPeriods en DateUtils
                // Si no existe, puedes usar un try/catch o un fallback
                try {
                    period = DateUtils.getLastThreeBudgetPeriods(startDay);
                } catch (NoSuchMethodError e) {
                    Toast.makeText(this, "Debe implementar getLastThreeBudgetPeriods en DateUtils.", Toast.LENGTH_LONG).show();
                    period = DateUtils.getCurrentBudgetPeriod(startDay);
                }
                break;
            case "Ciclo Actual":
            default:
                period = DateUtils.getCurrentBudgetPeriod(startDay);
                break;
        }

        currentStartDate = period[0];
        currentEndDate = period[1];
    }

    private void loadAllChartsAndSummary() {
        // Actualizar títulos
        tvPieChartTitle.setText(String.format("Distribución de Gastos (%s)", currentPeriodLabel));
        tvLineChartTitle.setText(String.format("Evolución del Saldo (%s)", currentPeriodLabel));

        // Recargar vistas
        loadSummaryCard();
        loadExpensePieChart(currentStartDate, currentEndDate);
        loadBalanceLineChart(currentStartDate, currentEndDate);
    }


    // ====================================================================
    // 1. LÓGICA DE TARJETA DE RESUMEN (Actualizado para usar fechas)
    // ====================================================================

    private void loadSummaryCard() {
        // Usamos currentStartDate y currentEndDate
        Map<String, Double> summary = dbManager.getMonthlySummary(currentStartDate, currentEndDate);
        double totalIncome = summary.getOrDefault(Transaction.TYPE_INCOME, 0.0);
        double totalExpense = summary.getOrDefault(Transaction.TYPE_EXPENSE, 0.0);
        double balance = totalIncome - totalExpense;

        // Actualizar la interfaz
        tvStatsIncome.setText(String.format("+%s%s", currencySymbol, df.format(totalIncome)));
        tvStatsIncome.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark));

        tvStatsExpense.setText(String.format("-%s%s", currencySymbol, df.format(totalExpense)));
        tvStatsExpense.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark));

        tvStatsBalance.setText(String.format("%s%s", currencySymbol, df.format(balance)));
        tvStatsBalance.setTextColor((balance < 0) ? ContextCompat.getColor(this, android.R.color.holo_red_dark) : Color.BLACK);
    }



    private void loadExpensePieChart(String startDate, String endDate) {

        // 1. Obtener los gastos por categoría de la BD
        Map<String, Double> expensesByCategory = dbManager.getCategoryExpenseSummary(startDate, endDate);

        // 2. Preparar las entradas (SliceValue)
        List<SliceValue> values = new ArrayList<>();
        double totalExpenses = 0;

        int[] helloColors = new int[]{
                ChartUtils.COLOR_VIOLET,
                ChartUtils.COLOR_BLUE,
                ChartUtils.COLOR_GREEN,
                ChartUtils.COLOR_ORANGE,
                ChartUtils.COLOR_RED,
                Color.parseColor("#4CAF50"),
                Color.parseColor("#FFC107"),
        };
        int colorIndex = 0;

        for (Map.Entry<String, Double> entry : expensesByCategory.entrySet()) {
            if (entry.getValue() > 0) {
                float value = entry.getValue().floatValue();
                totalExpenses += value;

                SliceValue sliceValue = new SliceValue(value, helloColors[colorIndex % helloColors.length]);
                // Mostrar solo el nombre en la etiqueta principal para no saturar
                // El total se muestra en el centro
                sliceValue.setLabel(entry.getKey());
                values.add(sliceValue);

                colorIndex++;
            }
        }

        if (values.isEmpty() || totalExpenses == 0) {
            values.add(new SliceValue(100, Color.LTGRAY).setLabel("Sin Gastos"));
            PieChartData dataNoData = new PieChartData(values);
            dataNoData.setHasCenterCircle(true);
            dataNoData.setCenterText1("Sin Gastos");
            dataNoData.setCenterText2("en este periodo");
            pieChartExpenses.setPieChartData(dataNoData);
            return;
        }

        // 4. Configurar el PieChartData
        PieChartData data = new PieChartData(values);

        // 5. Opciones de visualización
        data.setHasLabels(true);
        data.setHasLabelsOutside(false); // Etiquetas dentro del gráfico
        data.setHasLabelsOnlyForSelected(false);
        data.setHasCenterCircle(true);

        // 6. Configurar el texto central
        data.setCenterText1("Total Gastos:");
        data.setCenterText1FontSize(ChartUtils.sp2px(scaledDensity, 14));

        data.setCenterText2(currencySymbol + df.format(totalExpenses));
        data.setCenterText2FontSize(ChartUtils.sp2px(scaledDensity, 20));

        data.setCenterCircleColor(Color.WHITE);

        // 7. Asignar datos al PieChartView
        pieChartExpenses.setPieChartData(data);

        // 8. Aplicar animación
        pieChartExpenses.startDataAnimation();
    }

    // ====================================================================
    // 3. LÓGICA DE GRÁFICO DE LÍNEAS (EVOLUCIÓN DEL BALANCE) (Actualizado para usar fechas)
    // ====================================================================

    private void loadBalanceLineChart(String startDate, String endDate) {
        // 1. Obtener datos de la BD: Mapa de Fecha -> Saldo Acumulado
        Map<String, Double> balanceHistory = dbManager.getDailyBalanceHistory(startDate, endDate);

        if (balanceHistory.isEmpty()) {
            lineChartBalance.setLineChartData(new LineChartData());
            return;
        }

        // 2. Preparar datos del gráfico
        List<PointValue> values = new ArrayList<>();
        List<AxisValue> axisValues = new ArrayList<>();

        // Ordenar las fechas para asegurar el orden cronológico
        List<Map.Entry<String, Double>> sortedEntries = new ArrayList<>(balanceHistory.entrySet());
        sortedEntries.sort(Comparator.comparing(Map.Entry::getKey));

        float maxX = 0;
        double maxY = 0;
        double minY = 0;

        for (int i = 0; i < sortedEntries.size(); i++) {
            Map.Entry<String, Double> entry = sortedEntries.get(i);

            // Valor Y (Saldo acumulado)
            float yValue = entry.getValue().floatValue();

            // Valor X (Índice de día)
            values.add(new PointValue(i, yValue));

            // Etiqueta del eje X (Fecha o día)
            String label = DateUtils.formatDateToDayMonth(entry.getKey());
            axisValues.add(new AxisValue(i).setLabel(label));

            // Max/Min para Viewport
            if (yValue > maxY) maxY = yValue;
            if (yValue < minY) minY = yValue;
            maxX = i;
        }

        // 3. Configurar la Línea
        Line line = new Line(values)
                // Color para Balance: verde si el saldo final es positivo, rojo si es negativo
                .setColor(values.get(values.size()-1).getY() >= 0 ? ChartUtils.COLOR_GREEN : ChartUtils.COLOR_RED)
                .setCubic(true)
                .setFilled(true)
                .setStrokeWidth(2)
                .setHasPoints(true);

        List<Line> lines = new ArrayList<>();
        lines.add(line);

        LineChartData data = new LineChartData();
        data.setLines(lines);

        // 4. Configurar Ejes
        Axis axisX = new Axis(axisValues)
                .setHasLines(true)
                .setName("Fecha");
        Axis axisY = new Axis()
                .setHasLines(true)
                .setMaxLabelChars(4)
                .setName(String.format("Saldo (%s)", currencySymbol));

        data.setAxisXBottom(axisX);
        data.setAxisYLeft(axisY);

        // 5. Asignar datos y Viewport (Escala de la vista)
        lineChartBalance.setLineChartData(data);

        // Configurar Viewport para mejor visualización
        Viewport v = new Viewport(lineChartBalance.getMaximumViewport());
        v.top = (float) (maxY * 1.1);
        v.bottom = (float) (minY > 0 ? 0 : minY * 1.1);
        v.right = maxX;
        lineChartBalance.setMaximumViewport(v);
        lineChartBalance.setCurrentViewport(v);

        lineChartBalance.startDataAnimation();
    }
}