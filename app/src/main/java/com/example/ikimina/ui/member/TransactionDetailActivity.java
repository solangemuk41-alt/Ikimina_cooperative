package com.example.ikimina.ui.member;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.databinding.ActivityTransactionDetailBinding;

import java.text.NumberFormat;
import java.util.Locale;

public class TransactionDetailActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityTransactionDetailBinding binding;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTransactionDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        String reference = getIntent().getStringExtra("reference");
        double amount = getIntent().getDoubleExtra("amount", 0.0);
        String type = getIntent().getStringExtra("type");
        String date = getIntent().getStringExtra("date");
        String method = getIntent().getStringExtra("method");
        String status = getIntent().getStringExtra("status");
        String description = getIntent().getStringExtra("description");
        String coop = getIntent().getStringExtra("cooperative");

        if (reference != null) binding.tvTxnReference.setText(reference);
        if (amount > 0) binding.tvTxnAmount.setText(currencyFormat.format(amount) + " RWF");
        if (type != null) binding.tvTxnType.setText(description != null && !description.isEmpty() ? description : type);
        if (date != null) binding.tvTxnDateTime.setText(date);
        if (method != null) binding.tvTxnMethod.setText(method);
        if (status != null) binding.tvTxnStatus.setText(status);
        if (coop != null) binding.tvTxnCooperative.setText(coop);

        binding.btnDownloadReceipt.setOnClickListener(v -> {
            Intent intent = new Intent(this, com.example.ikimina.ui.common.ReceiptDetailActivity.class);
            intent.putExtra("transaction_reference", reference);
            intent.putExtra("amount", amount);
            intent.putExtra("type", type);
            intent.putExtra("date", date);
            intent.putExtra("payer_name", com.example.ikimina.data.session.SecureSessionManager.getInstance(this).getUserName());
            startActivity(intent);
        });

        binding.btnShareReceipt.setOnClickListener(v -> {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "IKIMINA Official Transaction Receipt");
            shareIntent.putExtra(Intent.EXTRA_TEXT, "IKIMINA Cooperative Official Receipt\nRef: " + reference + "\nAmount: " + currencyFormat.format(amount) + " RWF\nType: " + type + "\nDate: " + date + "\nStatus: " + status);
            startActivity(Intent.createChooser(shareIntent, "Share Receipt"));
        });
    }
}
