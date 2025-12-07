package com.example.moneytracker.models;



public class Category {
    private int id;
    private String name;
    private String type;
    private int iconResId;
    private String colorHex;


    public static final String TYPE_INCOME = "INCOME";
    public static final String TYPE_EXPENSE = "EXPENSE";

    public Category() {
    }

    public Category(int id, String name, String type, int iconResId, String colorHex) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.iconResId = iconResId;
        this.colorHex = colorHex;
    }


    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getIconResId() {
        return iconResId;
    }

    public void setIconResId(int iconResId) {
        this.iconResId = iconResId;
    }

    public String getColorHex() {
        return colorHex;
    }

    public void setColorHex(String colorHex) {
        this.colorHex = colorHex;
    }

    @Override
    public String toString() {
        return name;
    }
}