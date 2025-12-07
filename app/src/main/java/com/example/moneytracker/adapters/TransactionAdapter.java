package com.example.moneytracker.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.moneytracker.R;
import com.example.moneytracker.models.Transaction;

import java.text.DecimalFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {


    public interface OnItemClickListener {
        void onItemClick(Transaction transaction);
    }
    private final List<Transaction> transactionList;
    private final Context context;
    private final String currencySymbol;

    private OnItemClickListener listener;

    public TransactionAdapter(Context context, List<Transaction> transactionList, String currencySymbol, OnItemClickListener listener) {
        this.context = context;
        this.transactionList = transactionList;
        this.currencySymbol = currencySymbol;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Transaction transaction = transactionList.get(position);

        DecimalFormat df = new DecimalFormat("#,##0.00");
        String formattedAmount = df.format(transaction.getAmount());

        boolean isExpense = transaction.getType().equals(Transaction.TYPE_EXPENSE);
        int color = isExpense ? Color.parseColor("#C62828") : Color.parseColor("#2E7D32");
        String sign = isExpense ? "- " : "+ ";

        holder.tvAmount.setText(String.format("%s%s%s", sign, currencySymbol, formattedAmount));
        holder.tvAmount.setTextColor(color);

        // 2. Mapeo de Categoría/Descripción
        holder.tvCategoryName.setText(transaction.getCategory());

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onItemClick(transaction);
                }
            }
        });


        String formattedDate = formatDate(transaction.getDate());

        String description = transaction.getDescription();
        if (description == null || description.isEmpty()) {
            description = transaction.getPaymentMethod();
        }
        holder.tvDescriptionAndDate.setText(String.format("%s - %s", description, formattedDate));


        int backgroundCircleColor = isExpense ? Color.parseColor("#FFCDD2") : Color.parseColor("#C8E6C9");
        holder.ivCategoryIcon.setBackgroundColor(backgroundCircleColor);
        holder.ivCategoryIcon.setImageResource(isExpense ? R.drawable.ic_expense_default : R.drawable.ic_income_default);
    }


    private String formatDate(String dateDB) {
        try {
            SimpleDateFormat sdfDB = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat sdfDisplay = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            Date date = sdfDB.parse(dateDB);
            return sdfDisplay.format(date);
        } catch (ParseException e) {
            return dateDB;
        }
    }


    @Override
    public int getItemCount() {
        return transactionList.size();
    }

    public void updateList(List<Transaction> newList) {
        transactionList.clear();
        transactionList.addAll(newList);
        notifyDataSetChanged();
    }


    // ViewHolder interno
    public static class ViewHolder extends RecyclerView.ViewHolder {
        public final TextView tvCategoryName;
        public final TextView tvDescriptionAndDate;
        public final TextView tvAmount;
        public final ImageView ivCategoryIcon;

        public ViewHolder(View view) {
            super(view);
            tvCategoryName = view.findViewById(R.id.tvCategoryName);
            tvDescriptionAndDate = view.findViewById(R.id.tvDescriptionAndDate);
            tvAmount = view.findViewById(R.id.tvAmount);
            ivCategoryIcon = view.findViewById(R.id.ivCategoryIcon);
        }
    }
}