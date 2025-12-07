package com.example.moneytracker.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Date;

public class DateUtils {


    public static String[] getCurrentBudgetPeriod(int startDayOfMonth) {
        Calendar calendar = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        int currentDay = calendar.get(Calendar.DAY_OF_MONTH);

        Calendar startDate = (Calendar) calendar.clone();

        if (currentDay >= startDayOfMonth) {
            startDate.set(Calendar.DAY_OF_MONTH, startDayOfMonth);
        } else {
            startDate.add(Calendar.MONTH, -1);
            startDate.set(Calendar.DAY_OF_MONTH, startDayOfMonth);
        }

        Calendar endDate = (Calendar) startDate.clone();
        endDate.add(Calendar.MONTH, 1);
        endDate.add(Calendar.DAY_OF_MONTH, -1);

        return new String[]{
                sdf.format(startDate.getTime()),
                sdf.format(endDate.getTime())
        };
    }

    /**
     * Convierte una fecha en formato YYYY-MM-DD a un formato más corto (DD/MM).
     * @param dateString Fecha en formato YYYY-MM-DD.
     * @return Fecha en formato DD/MM.
     */
    public static String formatDateToDayMonth(String dateString) {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("dd/MM", Locale.getDefault());
            Date date = inputFormat.parse(dateString);
            return outputFormat.format(date);
        } catch (Exception e) {
            e.printStackTrace();
            return dateString;
        }
    }

    public static String[] getPreviousBudgetPeriod(int startDayOfMonth) {
        Calendar calendar = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        Calendar endCalendar = (Calendar) calendar.clone();

        if (endCalendar.get(Calendar.DAY_OF_MONTH) < startDayOfMonth) {
            endCalendar.add(Calendar.MONTH, -1);
        }
        endCalendar.set(Calendar.DAY_OF_MONTH, startDayOfMonth);

        endCalendar.add(Calendar.DAY_OF_MONTH, -1);
        String endDate = sdf.format(endCalendar.getTime());

        Calendar startCalendar = (Calendar) endCalendar.clone();
        startCalendar.add(Calendar.MONTH, -1);
        startCalendar.set(Calendar.DAY_OF_MONTH, startDayOfMonth);
        String startDate = sdf.format(startCalendar.getTime());

        return new String[]{startDate, endDate};
    }
    /**
     * Calcula el rango de fechas (startDate, endDate) para un periodo de 3 meses.
     * @param startDayOfMonth El día del mes en que comienza el presupuesto.
     * @return String array con [YYYY-MM-DD de inicio (hace 3 periodos), YYYY-MM-DD de fin (actual)].
     */
    public static String[] getLastThreeBudgetPeriods(int startDayOfMonth) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Calendar endCalendar = Calendar.getInstance();
        Calendar startCalendar = Calendar.getInstance();

        if (endCalendar.get(Calendar.DAY_OF_MONTH) >= startDayOfMonth) {
            endCalendar.add(Calendar.MONTH, 1);
        }
        endCalendar.set(Calendar.DAY_OF_MONTH, startDayOfMonth);
        endCalendar.add(Calendar.DAY_OF_MONTH, -1);
        String endDate = sdf.format(endCalendar.getTime());

        startCalendar.setTime(endCalendar.getTime());
        startCalendar.add(Calendar.MONTH, -3);
        startCalendar.set(Calendar.DAY_OF_MONTH, startDayOfMonth);
        String startDate = sdf.format(startCalendar.getTime());

        return new String[]{startDate, endDate};
    }

}