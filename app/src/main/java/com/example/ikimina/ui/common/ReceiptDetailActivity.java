package com.example.ikimina.ui.common;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.data.local.IkiminaDatabase;
import com.example.ikimina.data.local.entity.LocalReceipt;
import com.example.ikimina.databinding.ActivityReceiptDetailBinding;

import java.text.NumberFormat;
import java.util.Locale;

public class ReceiptDetailActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityReceiptDetailBinding binding;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReceiptDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarReceipt.setNavigationOnClickListener(v -> finish());

        String txnRef = getIntent().getStringExtra("transaction_reference");
        String rcptNum = getIntent().getStringExtra("receipt_number");
        double amount = getIntent().getDoubleExtra("amount", 0.0);
        String payer = getIntent().getStringExtra("payer_name");
        String type = getIntent().getStringExtra("type");
        String date = getIntent().getStringExtra("date");
        String hash = getIntent().getStringExtra("hash");

        if (amount > 0) {
            binding.tvReceiptAmount.setText(currencyFormat.format(amount) + " RWF");
        }
        if (rcptNum != null) binding.tvReceiptNumber.setText(rcptNum);
        if (txnRef != null) binding.tvReceiptTxnRef.setText(txnRef);
        if (payer != null) binding.tvReceiptPayer.setText(payer);
        if (type != null) binding.tvReceiptType.setText(type);
        if (date != null) binding.tvReceiptDate.setText(date);
        if (hash != null) binding.tvReceiptHash.setText(hash);

        // If txnRef provided, query local SQLite receipt cache if available
        if (txnRef != null) {
            IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                LocalReceipt r = IkiminaDatabase.getInstance(this).financialDao().getReceiptByTxnRef(txnRef);
                if (r != null) {
                    runOnUiThread(() -> {
                        binding.tvReceiptNumber.setText(r.getReceiptNumber());
                        binding.tvReceiptAmount.setText(currencyFormat.format(r.getAmount()) + " RWF");
                        binding.tvReceiptPayer.setText(r.getPayerName() + (!r.getPayerMemberNumber().isEmpty() ? " (" + r.getPayerMemberNumber() + ")" : ""));
                        binding.tvReceiptType.setText(r.getType());
                        binding.tvReceiptHash.setText(r.getSha256Hash());
                        binding.tvReceiptDate.setText(r.getIssuedAt());
                    });
                }
            });
        }

        binding.btnShareReceipt.setOnClickListener(v -> {
            String shareBody = "IKIMINA COOPERATIVE OFFICIAL RECEIPT\n" +
                    "Receipt: " + binding.tvReceiptNumber.getText() + "\n" +
                    "Txn Ref: " + binding.tvReceiptTxnRef.getText() + "\n" +
                    "Amount: " + binding.tvReceiptAmount.getText() + "\n" +
                    "Payer: " + binding.tvReceiptPayer.getText() + "\n" +
                    "Date: " + binding.tvReceiptDate.getText() + "\n" +
                    "Hash: " + binding.tvReceiptHash.getText();

            Intent sendIntent = new Intent();
            sendIntent.setAction(Intent.ACTION_SEND);
            sendIntent.putExtra(Intent.EXTRA_TEXT, shareBody);
            sendIntent.setType("text/plain");
            startActivity(Intent.createChooser(sendIntent, "Share Receipt"));
        });
    }
}
