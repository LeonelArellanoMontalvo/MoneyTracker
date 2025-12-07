package com.example.moneytracker;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.text.TextUtils;
import android.util.Log;

import com.example.moneytracker.models.Category;
import com.example.moneytracker.models.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Locale;

public class DBManager {

    private final AdminSQLiteOpenHelper dbHelper;

    public DBManager(Context context) {
        dbHelper = new AdminSQLiteOpenHelper(context);
    }

    /**
     * Inserta una nueva transacción (Ingreso o Gasto) en la base de datos.
     */
    public long insertTransaction(Transaction transaction) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(AdminSQLiteOpenHelper.COL_TRANS_TYPE, transaction.getType());
        values.put(AdminSQLiteOpenHelper.COL_TRANS_AMOUNT, transaction.getAmount());
        values.put(AdminSQLiteOpenHelper.COL_TRANS_CATEGORY, transaction.getCategory());
        values.put(AdminSQLiteOpenHelper.COL_TRANS_DESCRIPTION, transaction.getDescription());
        values.put(AdminSQLiteOpenHelper.COL_TRANS_DATE, transaction.getDate());
        values.put(AdminSQLiteOpenHelper.COL_TRANS_PAYMENT_METHOD, transaction.getPaymentMethod());
        values.put(AdminSQLiteOpenHelper.COL_TRANS_CREATED_AT, transaction.getCreatedAt());

        long newRowId = db.insert(AdminSQLiteOpenHelper.TABLE_TRANSACTIONS, null, values);
        db.close();

        if (newRowId == -1) {
            Log.e("DBManager", "Error al insertar transacción.");
        }
        return newRowId;
    }

    /**
     * Obtiene una lista de categorías filtrada por tipo (INCOME o EXPENSE).
     */
    public List<Category> getCategoriesByType(String type) {
        List<Category> categoryList = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String selection = AdminSQLiteOpenHelper.COL_CAT_TYPE + " = ?";
        String[] selectionArgs = { type };

        Cursor cursor = db.query(
                AdminSQLiteOpenHelper.TABLE_CATEGORIES,
                new String[]{AdminSQLiteOpenHelper.COL_CAT_ID, AdminSQLiteOpenHelper.COL_CAT_NAME, AdminSQLiteOpenHelper.COL_CAT_TYPE, AdminSQLiteOpenHelper.COL_CAT_COLOR},
                selection,
                selectionArgs,
                null, null, null
        );

        if (cursor.moveToFirst()) {
            do {
                Category cat = new Category();
                cat.setId(cursor.getInt(0));
                cat.setName(cursor.getString(1));
                cat.setType(cursor.getString(2));
                categoryList.add(cat);
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return categoryList;
    }

    public List<String> getCategoryNamesByType(String type) {
        List<String> categoryNames = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String selection = null;
        String[] selectionArgs = null;

        if (type != null) {
            selection = AdminSQLiteOpenHelper.COL_CAT_TYPE + " = ?";
            selectionArgs = new String[]{type};
        }

        Cursor cursor = db.query(
                AdminSQLiteOpenHelper.TABLE_CATEGORIES,
                new String[]{AdminSQLiteOpenHelper.COL_CAT_NAME},
                selection,
                selectionArgs,
                null, null, null
        );

        if (cursor.moveToFirst()) {
            do {
                categoryNames.add(cursor.getString(0));
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return categoryNames;
    }


    /**
     * Obtiene todas las transacciones de la base de datos, ordenadas por fecha descendente.
     */
    public List<Transaction> getAllTransactions() {
        return getFilteredTransactions(null, null, null, null); // Llama al nuevo método sin filtros
    }


    public List<Transaction> getFilteredTransactions(String type, String category, String startDate, String endDate) {
        List<Transaction> transactionList = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        StringBuilder queryBuilder = new StringBuilder();
        queryBuilder.append("SELECT * FROM ").append(AdminSQLiteOpenHelper.TABLE_TRANSACTIONS);

        List<String> selectionArgsList = new ArrayList<>();
        List<String> whereClauses = new ArrayList<>();

        if (type != null) {
            whereClauses.add(AdminSQLiteOpenHelper.COL_TRANS_TYPE + " = ?");
            selectionArgsList.add(type);
        }

        if (category != null) {
            whereClauses.add(AdminSQLiteOpenHelper.COL_TRANS_CATEGORY + " = ?");
            selectionArgsList.add(category);
        }

        if (startDate != null && endDate != null) {
            whereClauses.add(AdminSQLiteOpenHelper.COL_TRANS_DATE + " BETWEEN ? AND ?");
            selectionArgsList.add(startDate);
            selectionArgsList.add(endDate);
        }

        if (!whereClauses.isEmpty()) {
            queryBuilder.append(" WHERE ");
            queryBuilder.append(TextUtils.join(" AND ", whereClauses));
        }

        queryBuilder.append(" ORDER BY ").append(AdminSQLiteOpenHelper.COL_TRANS_DATE).append(" DESC, ")
                .append(AdminSQLiteOpenHelper.COL_TRANS_ID).append(" DESC");

        String finalQuery = queryBuilder.toString();
        String[] selectionArgs = selectionArgsList.toArray(new String[0]);

        Cursor cursor = db.rawQuery(finalQuery, selectionArgs);

        if (cursor.moveToFirst()) {
            do {
                Transaction t = new Transaction();

                t.setId(cursor.getInt(cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_ID)));
                t.setType(cursor.getString(cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_TYPE)));
                t.setAmount(cursor.getDouble(cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_AMOUNT)));
                t.setCategory(cursor.getString(cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_CATEGORY)));
                t.setDescription(cursor.getString(cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_DESCRIPTION)));
                t.setDate(cursor.getString(cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_DATE)));
                t.setPaymentMethod(cursor.getString(cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_PAYMENT_METHOD)));
                t.setCreatedAt(cursor.getString(cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_CREATED_AT)));

                transactionList.add(t);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return transactionList;
    }


    /**
     * Obtiene el resumen de ingresos y egresos para un período dado.
     */
    public Map<String, Double> getMonthlySummary(String startDate, String endDate) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Map<String, Double> summary = new HashMap<>();

        summary.put(Transaction.TYPE_INCOME, 0.0);
        summary.put(Transaction.TYPE_EXPENSE, 0.0);

        String query = "SELECT " + AdminSQLiteOpenHelper.COL_TRANS_TYPE + ", SUM(" + AdminSQLiteOpenHelper.COL_TRANS_AMOUNT + ") " +
                "FROM " + AdminSQLiteOpenHelper.TABLE_TRANSACTIONS +
                " WHERE " + AdminSQLiteOpenHelper.COL_TRANS_DATE + " BETWEEN ? AND ? " +
                " GROUP BY " + AdminSQLiteOpenHelper.COL_TRANS_TYPE;

        Cursor cursor = db.rawQuery(query, new String[]{startDate, endDate});

        if (cursor.moveToFirst()) {
            do {
                String type = cursor.getString(0);
                double sum = cursor.getDouble(1);
                summary.put(type, sum);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return summary;
    }

    /**
     * Obtiene una transacción específica por su ID.
     */
    public Transaction getTransactionById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Transaction transaction = null;

        String query = "SELECT * FROM " + AdminSQLiteOpenHelper.TABLE_TRANSACTIONS +
                " WHERE " + AdminSQLiteOpenHelper.COL_TRANS_ID + " = ?";

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(id)});

        if (cursor.moveToFirst()) {
            int idIndex = cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_ID);
            int typeIndex = cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_TYPE);
            int amountIndex = cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_AMOUNT);
            int categoryIndex = cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_CATEGORY);
            int descriptionIndex = cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_DESCRIPTION);
            int dateIndex = cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_DATE);
            int methodIndex = cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_PAYMENT_METHOD);
            int createdAtIndex = cursor.getColumnIndexOrThrow(AdminSQLiteOpenHelper.COL_TRANS_CREATED_AT);

            transaction = new Transaction();
            transaction.setId((int) cursor.getLong(idIndex));
            transaction.setType(cursor.getString(typeIndex));
            transaction.setAmount(cursor.getDouble(amountIndex));
            transaction.setCategory(cursor.getString(categoryIndex));
            transaction.setDescription(cursor.getString(descriptionIndex));
            transaction.setDate(cursor.getString(dateIndex));
            transaction.setPaymentMethod(cursor.getString(methodIndex));
            transaction.setCreatedAt(cursor.getString(createdAtIndex));
        }

        cursor.close();
        db.close();
        return transaction;
    }

    /**
     * Actualiza una transacción existente.
     */
    public long updateTransaction(Transaction transaction) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(AdminSQLiteOpenHelper.COL_TRANS_TYPE, transaction.getType());
        values.put(AdminSQLiteOpenHelper.COL_TRANS_AMOUNT, transaction.getAmount());
        values.put(AdminSQLiteOpenHelper.COL_TRANS_CATEGORY, transaction.getCategory());
        values.put(AdminSQLiteOpenHelper.COL_TRANS_DESCRIPTION, transaction.getDescription());
        values.put(AdminSQLiteOpenHelper.COL_TRANS_DATE, transaction.getDate());
        values.put(AdminSQLiteOpenHelper.COL_TRANS_PAYMENT_METHOD, transaction.getPaymentMethod());

        long rowsAffected = db.update(AdminSQLiteOpenHelper.TABLE_TRANSACTIONS,
                values,
                AdminSQLiteOpenHelper.COL_TRANS_ID + " = ?",
                new String[]{String.valueOf(transaction.getId())});
        db.close();
        return rowsAffected;
    }

    /**
     * Elimina una transacción por su ID.
     */
    public long deleteTransaction(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        long rowsDeleted = db.delete(AdminSQLiteOpenHelper.TABLE_TRANSACTIONS,
                AdminSQLiteOpenHelper.COL_TRANS_ID + " = ?",
                new String[]{String.valueOf(id)});
        db.close();
        return rowsDeleted;
    }

    /**
     * Obtiene el total de gastos agrupados por categoría para el período actual.
     */
    public Map<String, Double> getCategoryExpenseSummary(String startDate, String endDate) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Map<String, Double> summary = new HashMap<>();

        String query = "SELECT " + AdminSQLiteOpenHelper.COL_TRANS_CATEGORY +
                ", SUM(" + AdminSQLiteOpenHelper.COL_TRANS_AMOUNT + ") " +
                "FROM " + AdminSQLiteOpenHelper.TABLE_TRANSACTIONS +
                " WHERE " + AdminSQLiteOpenHelper.COL_TRANS_TYPE + " = ? " +
                " AND " + AdminSQLiteOpenHelper.COL_TRANS_DATE + " BETWEEN ? AND ? " +
                " GROUP BY " + AdminSQLiteOpenHelper.COL_TRANS_CATEGORY;

        String[] selectionArgs = new String[]{
                Transaction.TYPE_EXPENSE,
                startDate,
                endDate
        };

        Cursor cursor = db.rawQuery(query, selectionArgs);

        if (cursor.moveToFirst()) {
            do {
                String category = cursor.getString(0);
                double sum = cursor.getDouble(1);
                summary.put(category, sum);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return summary;
    }

    public Map<String, Double> getDailyBalanceHistory(String startDate, String endDate) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Map<String, Double> history = new HashMap<>();

        // Consulta para obtener la fecha y el monto de cada transacción en el período
        String query = "SELECT " + AdminSQLiteOpenHelper.COL_TRANS_DATE + ", " +
                "SUM(CASE WHEN " + AdminSQLiteOpenHelper.COL_TRANS_TYPE + " = '" + Transaction.TYPE_INCOME + "' THEN " + AdminSQLiteOpenHelper.COL_TRANS_AMOUNT + " ELSE -" + AdminSQLiteOpenHelper.COL_TRANS_AMOUNT + " END) as daily_balance_change " +
                "FROM " + AdminSQLiteOpenHelper.TABLE_TRANSACTIONS +
                " WHERE " + AdminSQLiteOpenHelper.COL_TRANS_DATE + " BETWEEN ? AND ? " +
                " GROUP BY " + AdminSQLiteOpenHelper.COL_TRANS_DATE +
                " ORDER BY " + AdminSQLiteOpenHelper.COL_TRANS_DATE + " ASC";

        Cursor cursor = db.rawQuery(query, new String[]{startDate, endDate});

        double cumulativeBalance = 0.0;

        if (cursor.moveToFirst()) {
            do {
                String date = cursor.getString(0);
                double dailyChange = cursor.getDouble(1);

                cumulativeBalance += dailyChange;
                history.put(date, cumulativeBalance);

            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return history;
    }
}