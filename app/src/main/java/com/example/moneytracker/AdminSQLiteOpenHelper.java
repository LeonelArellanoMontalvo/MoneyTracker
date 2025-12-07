package com.example.moneytracker;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.moneytracker.models.Category;
import com.example.moneytracker.models.Transaction;

public class AdminSQLiteOpenHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "MoneyTrackerDB";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_TRANSACTIONS = "transactions";
    public static final String TABLE_CATEGORIES = "categories";

    public static final String COL_TRANS_ID = "id";
    public static final String COL_TRANS_TYPE = "type";
    public static final String COL_TRANS_AMOUNT = "amount";
    public static final String COL_TRANS_CATEGORY = "category";
    public static final String COL_TRANS_DESCRIPTION = "description";
    public static final String COL_TRANS_DATE = "date"; // YYYY-MM-DD
    public static final String COL_TRANS_PAYMENT_METHOD = "payment_method";
    public static final String COL_TRANS_CREATED_AT = "created_at";

    public static final String COL_CAT_ID = "id";
    public static final String COL_CAT_NAME = "name";
    public static final String COL_CAT_TYPE = "type";
    public static final String COL_CAT_ICON = "icon";
    public static final String COL_CAT_COLOR = "color";


    private static final String CREATE_TABLE_TRANSACTIONS =
            "CREATE TABLE " + TABLE_TRANSACTIONS + " (" +
                    COL_TRANS_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_TRANS_TYPE + " TEXT NOT NULL, " +
                    COL_TRANS_AMOUNT + " REAL NOT NULL, " +
                    COL_TRANS_CATEGORY + " TEXT NOT NULL, " +
                    COL_TRANS_DESCRIPTION + " TEXT, " +
                    COL_TRANS_DATE + " TEXT NOT NULL, " +
                    COL_TRANS_PAYMENT_METHOD + " TEXT, " +
                    COL_TRANS_CREATED_AT + " TEXT" +
                    ")";

    private static final String CREATE_TABLE_CATEGORIES =
            "CREATE TABLE " + TABLE_CATEGORIES + " (" +
                    COL_CAT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_CAT_NAME + " TEXT NOT NULL UNIQUE, " +
                    COL_CAT_TYPE + " TEXT NOT NULL, " +
                    COL_CAT_ICON + " INTEGER, " +
                    COL_CAT_COLOR + " TEXT" +
                    ")";


    public AdminSQLiteOpenHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_CATEGORIES);
        db.execSQL(CREATE_TABLE_TRANSACTIONS);

        insertPredefinedCategories(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TRANSACTIONS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CATEGORIES);
        onCreate(db);
    }

    /**
     * Inserta las categorías iniciales requeridas por la lógica de negocio.
     * @param db La base de datos en la que se deben insertar las categorías.
     */
    private void insertPredefinedCategories(SQLiteDatabase db) {
        Category[] categories = new Category[] {
                // Gastos
                new Category(0, "Alimentación", Category.TYPE_EXPENSE, 0, "#FF6B6B"),
                new Category(0, "Transporte", Category.TYPE_EXPENSE, 0, "#4ECDC4"),
                new Category(0, "Educación", Category.TYPE_EXPENSE, 0, "#4F86F7"),
                new Category(0, "Entretenimiento", Category.TYPE_EXPENSE, 0, "#FFE66D"),
                new Category(0, "Salud", Category.TYPE_EXPENSE, 0, "#A23B72"),
                new Category(0, "Otros Gastos", Category.TYPE_EXPENSE, 0, "#C7C7C7"),

                // Ingresos
                new Category(0, "Salario", Category.TYPE_INCOME, 0, "#4ECDC4"),
                new Category(0, "Freelance", Category.TYPE_INCOME, 0, "#1A535C"),
                new Category(0, "Beca", Category.TYPE_INCOME, 0, "#6A057F"),
                new Category(0, "Otros Ingresos", Category.TYPE_INCOME, 0, "#84A98C")
        };

        for (Category cat : categories) {
            ContentValues values = new ContentValues();
            values.put(COL_CAT_NAME, cat.getName());
            values.put(COL_CAT_TYPE, cat.getType());
            values.put(COL_CAT_ICON, cat.getIconResId());
            values.put(COL_CAT_COLOR, cat.getColorHex());

            long result = db.insert(TABLE_CATEGORIES, null, values);
            if (result == -1) {
                Log.e("DB_INSERT", "Error al insertar categoría: " + cat.getName());
            }
        }
    }
}