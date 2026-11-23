package com.example.ikimina.ui.member;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ikimina.R;
import com.example.ikimina.data.local.entity.LocalTransaction;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.FragmentMemberHistoryBinding;
import com.example.ikimina.ui.adapter.TransactionAdapter;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MemberHistoryFragment extends Fragment {

    private FragmentMemberHistoryBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private TransactionAdapter transactionAdapter;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);
    private String currentFilter = "ALL";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMemberHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = IkiminaRepository.getInstance(requireContext());
        sessionManager = SecureSessionManager.getInstance(requireContext());

        setupRecyclerView();
        setupFilters();

        binding.btnRefreshHistory.setOnClickListener(v -> {
            loadTransactions();
            Toast.makeText(requireContext(), "Refreshing history...", Toast.LENGTH_SHORT).show();
        });

        binding.swipeRefreshMemberHistory.setOnRefreshListener(() -> {
            loadTransactions();
            Toast.makeText(requireContext(), "Refreshing history...", Toast.LENGTH_SHORT).show();
        });

        loadTransactions();
    }

    private void setupRecyclerView() {
        transactionAdapter = new TransactionAdapter(requireContext(), txn -> {
            Intent intent = new Intent(requireContext(), TransactionDetailActivity.class);
            intent.putExtra("reference", txn.getTransactionReference());
            intent.putExtra("amount", txn.getAmount());
            intent.putExtra("type", txn.getType());
            intent.putExtra("date", txn.getCreatedAt());
            intent.putExtra("method", txn.getPaymentMethod());
            intent.putExtra("status", txn.getStatus());
            intent.putExtra("description", txn.getDescription());
            intent.putExtra("cooperative", sessionManager.getCooperativeName());
            startActivity(intent);
        });

        binding.rvHistoryList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHistoryList.setAdapter(transactionAdapter);
    }

    private void setupFilters() {
        binding.chipGroupFilters.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipContributions) {
                currentFilter = "CONTRIBUTION";
            } else if (checkedId == R.id.chipWithdrawals) {
                currentFilter = "WITHDRAWAL";
            } else if (checkedId == R.id.chipRepayments) {
                currentFilter = "LOAN_REPAYMENT";
            } else if (checkedId == R.id.chipDisbursements) {
                currentFilter = "LOAN_DISBURSEMENT";
            } else {
                currentFilter = "ALL";
            }
            loadTransactions();
        });
    }

    public void loadTransactions() {
        long userId = sessionManager.getUserId();
        if (userId <= 0) return;

        binding.pbHistoryLoading.setVisibility(View.VISIBLE);

        repository.loadMemberTransactions(userId, currentFilter, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbHistoryLoading.setVisibility(View.GONE);

                    if (data.has("summary")) {
                        JsonObject sum = data.getAsJsonObject("summary");
                        double cont = sum.has("total_contributions") ? sum.get("total_contributions").getAsDouble() : 0.0;
                        double wth = sum.has("total_withdrawals") ? sum.get("total_withdrawals").getAsDouble() : 0.0;
                        double rep = sum.has("total_repayments") ? sum.get("total_repayments").getAsDouble() : 0.0;
                        double disb = sum.has("total_disbursements") ? sum.get("total_disbursements").getAsDouble() : 0.0;

                        binding.tvTotalContributions.setText(currencyFormat.format(cont) + " RWF");
                        binding.tvTotalWithdrawals.setText(currencyFormat.format(wth) + " RWF");
                        binding.tvTotalRepayments.setText(currencyFormat.format(rep) + " RWF");
                        binding.tvTotalDisbursements.setText(currencyFormat.format(disb) + " RWF");
                    }

                    if (data.has("transactions") && data.get("transactions").isJsonArray()) {
                        JsonArray arr = data.getAsJsonArray("transactions");
                        List<LocalTransaction> list = new ArrayList<>();
                        for (JsonElement el : arr) {
                            JsonObject t = el.getAsJsonObject();
                            list.add(new LocalTransaction(
                                    t.get("id").getAsLong(),
                                    t.get("transaction_reference").getAsString(),
                                    sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L,
                                    userId,
                                    t.get("type").getAsString(),
                                    t.get("amount").getAsDouble(),
                                    t.has("payment_method") ? t.get("payment_method").getAsString() : "MTN Mobile Money",
                                    t.has("status") ? t.get("status").getAsString() : "COMPLETED",
                                    t.has("description") ? t.get("description").getAsString() : "",
                                    t.has("created_at") ? t.get("created_at").getAsString() : "Just now"
                            ));
                        }
                        transactionAdapter.setItems(list);
                        binding.layoutEmptyHistory.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    binding.swipeRefreshMemberHistory.setRefreshing(false);
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbHistoryLoading.setVisibility(View.GONE);
                    binding.swipeRefreshMemberHistory.setRefreshing(false);
                    Toast.makeText(requireContext(), "Error: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTransactions();
    }
}
