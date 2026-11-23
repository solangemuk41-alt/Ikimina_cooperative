package com.example.ikimina.ui.president;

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
import com.example.ikimina.databinding.FragmentPresidentTransactionsBinding;
import com.example.ikimina.ui.adapter.TransactionAdapter;
import com.example.ikimina.ui.member.TransactionDetailActivity;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class PresidentTransactionsFragment extends Fragment {

    private FragmentPresidentTransactionsBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private TransactionAdapter transactionAdapter;
    private List<LocalTransaction> allTransactions = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPresidentTransactionsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = IkiminaRepository.getInstance(requireContext());
        sessionManager = SecureSessionManager.getInstance(requireContext());

        setupRecyclerView();
        setupFilters();

        binding.btnRefreshTxns.setOnClickListener(v -> {
            loadTransactions();
            Toast.makeText(requireContext(), "Refreshing transactions...", Toast.LENGTH_SHORT).show();
        });

        binding.swipeRefreshPresidentTxns.setOnRefreshListener(() -> {
            loadTransactions();
            Toast.makeText(requireContext(), "Refreshing transactions...", Toast.LENGTH_SHORT).show();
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

        binding.rvPresidentTransactionsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPresidentTransactionsList.setAdapter(transactionAdapter);
    }

    private void setupFilters() {
        binding.chipGroupPresidentTxns.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipPresContributions) {
                filterByType("CONTRIBUTION");
            } else if (checkedId == R.id.chipPresWithdrawals) {
                filterByType("WITHDRAWAL");
            } else if (checkedId == R.id.chipPresRepayments) {
                filterByType("LOAN_REPAYMENT");
            } else if (checkedId == R.id.chipPresDisbursements) {
                filterByType("LOAN_DISBURSEMENT");
            } else {
                transactionAdapter.setItems(allTransactions);
            }
        });
    }

    private void filterByType(String type) {
        List<LocalTransaction> filtered = new ArrayList<>();
        for (LocalTransaction t : allTransactions) {
            if (type.equalsIgnoreCase(t.getType())) {
                filtered.add(t);
            }
        }
        transactionAdapter.setItems(filtered);
    }

    public void loadTransactions() {
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;

        binding.pbTxnsLoading.setVisibility(View.VISIBLE);

        repository.loadCooperativeTransactions(coopId, new IkiminaRepository.RepositoryCallback<JsonArray>() {
            @Override
            public void onSuccess(JsonArray data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbTxnsLoading.setVisibility(View.GONE);
                    allTransactions.clear();
                    for (JsonElement el : data) {
                        JsonObject t = el.getAsJsonObject();
                        String memName = t.has("member_name") ? t.get("member_name").getAsString() : "";
                        String desc = t.has("description") ? t.get("description").getAsString() : "";
                        String fullDesc = !memName.isEmpty() ? memName + " • " + desc : desc;

                        allTransactions.add(new LocalTransaction(
                                t.get("id").getAsLong(),
                                t.get("transaction_reference").getAsString(),
                                coopId,
                                0L,
                                t.get("type").getAsString(),
                                t.get("amount").getAsDouble(),
                                t.has("payment_method") ? t.get("payment_method").getAsString() : "Mobile Money",
                                t.has("status") ? t.get("status").getAsString() : "COMPLETED",
                                fullDesc,
                                t.has("created_at") ? t.get("created_at").getAsString() : "Recent"
                        ));
                    }
                    transactionAdapter.setItems(allTransactions);
                    binding.layoutEmptyPresidentTxns.setVisibility(allTransactions.isEmpty() ? View.VISIBLE : View.GONE);
                    binding.swipeRefreshPresidentTxns.setRefreshing(false);
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbTxnsLoading.setVisibility(View.GONE);
                    binding.swipeRefreshPresidentTxns.setRefreshing(false);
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
