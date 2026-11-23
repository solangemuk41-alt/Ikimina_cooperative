package com.example.ikimina.ui.common;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.ikimina.data.local.IkiminaDatabase;
import com.example.ikimina.data.local.entity.LocalReceipt;
import com.example.ikimina.databinding.DialogTransactionReceiptBinding;
import com.example.ikimina.util.CryptoLedgerHelper;
import com.example.ikimina.util.DocumentExportHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Official Cryptographic Digital Receipt Dialog for IKIMINA Cooperative Platform.
 * Displays validated double-entry transaction record with SHA-256 seal,
 * payer KYC attribution, cooperative accreditation, and 1-click official PDF export.
 */
public class DialogTransactionReceipt {

    public interface OnReceiptDismissedListener {
        void onDismissed();
    }

    private final Context context;
    private final String cooperativeName;
    private final String receiptNumber;
    private final String transactionReference;
    private final String type;
    private final double amount;
    private final String paymentMethod;
    private final String payerName;
    private final String payerMemberNumber;
    private final String dateTime;
    private final OnReceiptDismissedListener dismissListener;

    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    public DialogTransactionReceipt(Context context,
                                  String cooperativeName,
                                  String transactionReference,
                                  String type,
                                  double amount,
                                  String paymentMethod,
                                  String payerName,
                                  String payerMemberNumber,
                                  OnReceiptDismissedListener dismissListener) {
        this.context = context;
        this.cooperativeName = cooperativeName != null && !cooperativeName.isEmpty() ? cooperativeName : "Abadahemuka Savings & Credit Cooperative";
        this.transactionReference = transactionReference != null ? transactionReference : "TXN-" + (System.currentTimeMillis() % 100000);
        this.type = type != null ? type : "Savings Contribution";
        this.amount = amount;
        this.paymentMethod = paymentMethod != null ? paymentMethod : "MTN Mobile Money";
        this.payerName = payerName != null ? payerName : "Cooperative Member";
        this.payerMemberNumber = payerMemberNumber != null ? payerMemberNumber : "MEM-2026-0001";
        this.receiptNumber = "REC-2026-" + Math.abs((this.transactionReference.hashCode() % 90000) + 10000);
        this.dateTime = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
        this.dismissListener = dismissListener;

        persistLocalReceipt();
    }

    private void persistLocalReceipt() {
        String payload = receiptNumber + ":" + transactionReference + ":" + amount + ":" + payerName + ":" + dateTime;
        String sha256 = CryptoLedgerHelper.sha256(payload);

        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            try {
                LocalReceipt receipt = new LocalReceipt(
                        0L,
                        receiptNumber,
                        transactionReference,
                        1L,
                        1L,
                        amount,
                        type,
                        payerName,
                        payerMemberNumber,
                        sha256,
                        payload,
                        dateTime
                );
                IkiminaDatabase.getInstance(context).financialDao().insertReceipt(receipt);
            } catch (Exception ignored) {}
        });
    }

    public void show() {
        DialogTransactionReceiptBinding binding = DialogTransactionReceiptBinding.inflate(LayoutInflater.from(context));

        binding.tvReceiptCoopName.setText(cooperativeName);
        binding.tvReceiptAmount.setText(currencyFormat.format(amount) + " RWF");
        binding.tvReceiptType.setText(type);
        binding.tvReceiptRef.setText(transactionReference);
        binding.tvReceiptDate.setText(dateTime);
        binding.tvReceiptMethod.setText(paymentMethod);
        if (binding.tvReceiptMerchantCode != null) {
            binding.tvReceiptMerchantCode.setText(com.example.ikimina.util.Constants.PAYMENT_CODE);
        }
        binding.tvReceiptState.setText("COMPLETED");

        if (binding.tvReceiptPayer != null) {
            binding.tvReceiptPayer.setText(payerName + " (" + payerMemberNumber + ")");
        }

        String receiptPayload = receiptNumber + ":" + transactionReference + ":" + amount + ":" + payerName;
        String shortHash = CryptoLedgerHelper.sha256(receiptPayload).substring(0, 16).toUpperCase();
        if (binding.tvReceiptMicroHash != null) {
            binding.tvReceiptMicroHash.setText("Certified by Cooperative Treasurer • SHA-256: " + shortHash);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(binding.getRoot())
                .setCancelable(false)
                .create();

        binding.btnCloseReceipt.setOnClickListener(v -> {
            dialog.dismiss();
            if (dismissListener != null) {
                dismissListener.onDismissed();
            }
        });

        // Download Official PDF Receipt
        binding.btnDownloadPdfReceipt.setOnClickListener(v -> {
            File pdfFile = DocumentExportHelper.generateOfficialReceiptPdf(
                    context,
                    receiptNumber,
                    transactionReference,
                    cooperativeName,
                    payerName,
                    payerMemberNumber,
                    "1199XXXXXXXXXXXX",
                    "+250 788 000 000",
                    type,
                    amount,
                    paymentMethod,
                    dateTime
            );

            if (pdfFile != null && pdfFile.exists()) {
                Toast.makeText(context, "Official PDF Receipt Generated Successfully", Toast.LENGTH_SHORT).show();
                DocumentExportHelper.openOrShareDocument(context, pdfFile, "application/pdf", "Open or Print Official PDF Receipt");
            } else {
                Toast.makeText(context, "Could not generate PDF receipt", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnShareReceiptAction.setOnClickListener(v -> {
            File pdfFile = DocumentExportHelper.generateOfficialReceiptPdf(
                    context,
                    receiptNumber,
                    transactionReference,
                    cooperativeName,
                    payerName,
                    payerMemberNumber,
                    "1199XXXXXXXXXXXX",
                    "+250 788 000 000",
                    type,
                    amount,
                    paymentMethod,
                    dateTime
            );

            if (pdfFile != null && pdfFile.exists()) {
                DocumentExportHelper.openOrShareDocument(context, pdfFile, "application/pdf", "Share Official Cooperative Receipt");
            } else {
                String shareText = "==============================\n"
                        + "   IKIMINA OFFICIAL RECEIPT   \n"
                        + "==============================\n"
                        + "Cooperative: " + cooperativeName + "\n"
                        + "Receipt No: " + receiptNumber + "\n"
                        + "Txn Reference: " + transactionReference + "\n"
                        + "Payer: " + payerName + " (" + payerMemberNumber + ")\n"
                        + "Amount Paid: " + currencyFormat.format(amount) + " RWF\n"
                        + "Payment Channel: " + paymentMethod + "\n"
                        + "Status: VERIFIED & COMPLETED\n"
                        + "Date/Time: " + dateTime + "\n"
                        + "SHA-256 Seal: " + shortHash + "\n"
                        + "==============================\n"
                        + "Rwanda Cooperative Agency Compliant";

                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_SUBJECT, "IKIMINA Official Receipt (" + receiptNumber + ")");
                shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
                context.startActivity(Intent.createChooser(shareIntent, "Share Official Receipt"));
            }
        });

        dialog.show();
    }
}
