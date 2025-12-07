package com.example.moneytracker;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import androidx.core.app.NotificationCompat;

import com.example.moneytracker.models.Transaction;
import com.example.moneytracker.utils.ConfigManager;
import com.example.moneytracker.utils.DateUtils;

import java.text.DecimalFormat;
import java.util.Map;

public class BudgetReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "budget_alert_channel";
    private static final int NOTIFICATION_ID = 101;

    @Override
    public void onReceive(Context context, Intent intent) {
        checkBudget(context);
    }

    private void checkBudget(Context context) {
        ConfigManager configManager = new ConfigManager(context);
        DBManager dbManager = new DBManager(context);
        DecimalFormat df = new DecimalFormat("#,##0.00");

        if (!configManager.isConfigured()) {
            return;
        }

        double monthlyBudget = configManager.getConfig().getMonthlyBudget();
        String currencySymbol = configManager.getBaseCurrency();

        if (monthlyBudget <= 0) {
            return;
        }

        int startDay = configManager.getConfig().getStartDayOfMonth();
        String[] period = DateUtils.getCurrentBudgetPeriod(startDay);
        String startDate = period[0];
        String endDate = period[1];

        Map<String, Double> summary = dbManager.getMonthlySummary(startDate, endDate);
        double totalExpense = summary.get(Transaction.TYPE_EXPENSE);

        double remainingBudget = monthlyBudget - totalExpense;
        double expensePercentage = (totalExpense / monthlyBudget) * 100;

        String title;
        String message;

        if (expensePercentage >= 100) {
            double exceededBy = Math.abs(remainingBudget);
            title = "¡Presupuesto Superado!";
            message = String.format("Has gastado un %.2f%% de tu presupuesto. ¡Lo has excedido en %s%s!",
                    expensePercentage, currencySymbol, df.format(exceededBy));
            showNotification(context, title, message);

        } else if (expensePercentage >= 80) {
            title = "Advertencia de Presupuesto";
            message = String.format("Has gastado %.2f%% de tu presupuesto. Te quedan %s%s.",
                    expensePercentage, currencySymbol, df.format(remainingBudget));
            showNotification(context, title, message);
        }
    }

    private void showNotification(Context context, String title, String message) {
        createNotificationChannel(context);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        NotificationManager notificationManager = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (notificationManager != null) {
            notificationManager.notify(NOTIFICATION_ID, builder.build());
        }
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Alertas de Presupuesto";
            String description = "Notificaciones para alertar cuando se alcanza el límite de gasto mensual.";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }
}