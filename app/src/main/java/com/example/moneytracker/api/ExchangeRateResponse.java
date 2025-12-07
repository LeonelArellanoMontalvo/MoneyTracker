package com.example.moneytracker.api;

import com.google.gson.annotations.SerializedName;
import java.util.Map;


public class ExchangeRateResponse {

    @SerializedName("result")
    private String result;

    @SerializedName("base")
    private String base;

    @SerializedName("rates")
    private Map<String, Double> rates;


    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getBase() {
        return base;
    }

    public void setBase(String base) {
        this.base = base;
    }

    public Map<String, Double> getRates() {
        return rates;
    }

    public void setRates(Map<String, Double> rates) {
        this.rates = rates;
    }

    public double getRateFor(String targetCurrency) {
        if (rates != null && rates.containsKey(targetCurrency)) {
            return rates.get(targetCurrency);
        }
        return 0.0;
    }
}