package com.example.moneytracker.utils;

import android.content.Context;
import android.content.SharedPreferences;


import com.example.moneytracker.models.UserConfig;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

public class ConfigManager {
    private static final String KEY_EXCHANGE_RATES = "exchange_rates_json";
    private static final String PREF_NAME = "MoneyTrackerPrefs";

    // Claves de configuración
    private static final String KEY_IS_CONFIGURED = "is_configured";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_MONTHLY_BUDGET = "monthly_budget";
    private static final String KEY_BASE_CURRENCY = "base_currency";
    private static final String KEY_START_DAY_OF_MONTH = "start_day_of_month";

    public static final String KEY_LAST_RATE_UPDATE = "last_rate_update";

    private final SharedPreferences prefs;

    public ConfigManager(Context context) {
        // Inicializar SharedPreferences
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }


    /**
     * Verifica si la aplicación ya fue configurada inicialmente.
     */
    public boolean isConfigured() {
        // Por defecto será false
        return prefs.getBoolean(KEY_IS_CONFIGURED, false);
    }

    /**
     * Guarda la configuración inicial del usuario.
     */
    public void saveConfig(UserConfig config) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_USER_NAME, config.getName());
        // SharedPreferences no tiene putDouble, usamos putFloat (suficiente precisión)
        editor.putFloat(KEY_MONTHLY_BUDGET, (float) config.getMonthlyBudget());
        editor.putString(KEY_BASE_CURRENCY, config.getBaseCurrency());
        editor.putInt(KEY_START_DAY_OF_MONTH, config.getStartDayOfMonth());

        // Marcar como configurado
        editor.putBoolean(KEY_IS_CONFIGURED, true);
        editor.apply();
    }

    /**
     * Obtiene la configuración guardada del usuario.
     */
    public UserConfig getConfig() {
        String name = prefs.getString(KEY_USER_NAME, "Usuario");
        float budget = prefs.getFloat(KEY_MONTHLY_BUDGET, 0f);
        String currency = prefs.getString(KEY_BASE_CURRENCY, "USD");
        int startDay = prefs.getInt(KEY_START_DAY_OF_MONTH, 1); // Por defecto, día 1

        return new UserConfig(name, budget, currency, startDay);
    }

    /**
     * Obtiene solo la moneda base (ej: USD, EUR).
     */
    public String getBaseCurrency() {
        return prefs.getString(KEY_BASE_CURRENCY, "USD");
    }

    /**
     * Resetea la bandera de configuración y datos relacionados.
     */
    public void resetConfiguredFlag() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_IS_CONFIGURED, false);
        // Opcional: limpiar todos los datos al resetear la configuración
        // editor.clear();
        editor.apply();
    }

    /**
     * Guarda la marca de tiempo de la última actualización de tasas de cambio (en milisegundos).
     */
    public void setLastRateUpdateTime(long timestamp) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putLong(KEY_LAST_RATE_UPDATE, timestamp);
        editor.apply();
    }

    /**
     * Obtiene la marca de tiempo de la última actualización.
     * @return El timestamp en milisegundos, o 0 si nunca se ha actualizado.
     */
    public long getLastRateUpdateTime() {
        return prefs.getLong(KEY_LAST_RATE_UPDATE, 0L);
    }
    public void saveExchangeRates(Map<String, Double> rates) {
        Gson gson = new Gson();
        String json = gson.toJson(rates);

        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_EXCHANGE_RATES, json);
        editor.apply();
    }

    public Map<String, Double> loadExchangeRates() {
        String json = prefs.getString(KEY_EXCHANGE_RATES, null);
        if (json == null) {
            return new HashMap<>();
        }

        Gson gson = new Gson();
        Type type = new TypeToken<Map<String, Double>>(){}.getType();

        return gson.fromJson(json, type);
    }

}