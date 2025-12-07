package com.example.moneytracker.models;

public class UserConfig {
    private String name;
    private double monthlyBudget;
    private String baseCurrency;
    private int startDayOfMonth;

    public UserConfig() {
    }

    // Constructor completo
    public UserConfig(String name, double monthlyBudget, String baseCurrency, int startDayOfMonth) {
        this.name = name;
        this.monthlyBudget = monthlyBudget;
        this.baseCurrency = baseCurrency;
        this.startDayOfMonth = startDayOfMonth;
    }

    // --- Getters y Setters ---

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getMonthlyBudget() {
        return monthlyBudget;
    }

    public void setMonthlyBudget(double monthlyBudget) {
        this.monthlyBudget = monthlyBudget;
    }

    public String getBaseCurrency() {
        return baseCurrency;
    }

    public void setBaseCurrency(String baseCurrency) {
        this.baseCurrency = baseCurrency;
    }

    public int getStartDayOfMonth() {
        return startDayOfMonth;
    }

    public void setStartDayOfMonth(int startDayOfMonth) {
        this.startDayOfMonth = startDayOfMonth;
    }
}