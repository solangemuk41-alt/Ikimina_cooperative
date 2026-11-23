package com.example.ikimina.ui.president;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ikimina.data.api.ApiClient;
import com.example.ikimina.data.model.ApiResponse;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityPresidentLoanPortfolioBinding;
import com.example.ikimina.databinding.ItemLoanPortfolioBinding;
import com.example.ikimina.ui.common.LoanDetailActivity;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PresidentLoanPortfolioActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityPresidentLoanPortfolioBinding binding;
    private LoanAdapter adapter;
    private final List<JsonObject> fullList = new ArrayList<>();
    private final List<JsonObject> filteredList = new ArrayList<>();
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPresidentLoanPortfolioBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarPortfolio.setNavigationOnClickListener(v -> finish());

        adapter = new LoanAdapter();
        binding.rvPortfolioLoans.setLayoutManager(new LinearLayoutManager(this));
        binding.rvPortfolioLoans.setAdapter(adapter);

        binding.etSearchLoans.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        loadPortfolio();
    }

    private void loadPortfolio() {
        binding.pbPortfolioLoading.setVisibility(View.VISIBLE);
        long coopId = SecureSessionManager.getInstance(this).getCooperativeId() != null
                ? SecureSessionManager.getInstance(this).getCooperativeId() : 1L;

        ApiClient.getService().getPresidentLoanPortfolio(coopId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                binding.pbPortfolioLoading.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    if (data != null) {
                        if (data.has("summary")) {
                            JsonObject summary = data.getAsJsonObject("summary");
                            double volume = summary.has("total_volume_rwf") ? summary.get("total_volume_rwf").getAsDouble() : 0.0;
                            double out = summary.has("total_outstanding_rwf") ? summary.get("total_outstanding_rwf").getAsDouble() : 0.0;

                            binding.tvTotalVolume.setText(currencyFormat.format(volume) + " RWF");
                            binding.tvTotalOutstanding.setText(currencyFormat.format(out) + " RWF");
                        }

                        fullList.clear();
                        if (data.has("loans") && data.get("loans").isJsonArray()) {
                            JsonArray arr = data.getAsJsonArray("loans");
                            for (JsonElement el : arr) {
                                if (el.isJsonObject()) fullList.add(el.getAsJsonObject());
                            }
                        }
                        filter(binding.etSearchLoans.getText().toString());
                    }
                } else {
                    Toast.makeText(PresidentLoanPortfolioActivity.this, "Failed to load loan portfolio", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                binding.pbPortfolioLoading.setVisibility(View.GONE);
                Toast.makeText(PresidentLoanPortfolioActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void filter(String query) {
        filteredList.clear();
        String q = query.toLowerCase().trim();
        if (q.isEmpty()) {
            filteredList.addAll(fullList);
        } else {
            for (JsonObject obj : fullList) {
                String ref = obj.has("loan_reference") ? obj.get("loan_reference").getAsString().toLowerCase() : "";
                String borrower = obj.has("member_name") ? obj.get("member_name").getAsString().toLowerCase() : "";
                String purpose = obj.has("purpose") ? obj.get("purpose").getAsString().toLowerCase() : "";
                if (ref.contains(q) || borrower.contains(q) || purpose.contains(q)) {
                    filteredList.add(obj);
                }
            }
        }
        adapter.notifyDataSetChanged();
        binding.tvEmptyPortfolio.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    class LoanAdapter extends RecyclerView.Adapter<LoanAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemLoanPortfolioBinding itemBinding = ItemLoanPortfolioBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            JsonObject obj = filteredList.get(position);
            String ref = obj.has("loan_reference") ? obj.get("loan_reference").getAsString() : "LOAN";
            String borrower = obj.has("member_name") ? obj.get("member_name").getAsString() : "Member";
            String memNo = obj.has("member_number") ? obj.get("member_number").getAsString() : "";
            String purpose = obj.has("purpose") ? obj.get("purpose").getAsString() : "General Loan";
            double principal = obj.has("principal_amount") ? obj.get("principal_amount").getAsDouble() : 0.0;
            double outstanding = obj.has("outstanding_balance") ? obj.get("outstanding_balance").getAsDouble() : 0.0;
            String status = obj.has("status") ? obj.get("status").getAsString() : "ACTIVE";
            String dueDate = obj.has("next_due_date") && !obj.get("next_due_date").isJsonNull()
                    ? obj.get("next_due_date").getAsString() : "N/A";

            holder.binding.tvLoanRef.setText(ref);
            holder.binding.tvBorrowerName.setText("Borrower: " + borrower + (!memNo.isEmpty() ? " (" + memNo + ")" : ""));
            holder.binding.tvLoanPurpose.setText("Purpose: " + purpose);
            holder.binding.tvPrincipalAmount.setText(currencyFormat.format(principal) + " RWF");
            holder.binding.tvOutstandingAmount.setText(currencyFormat.format(outstanding) + " RWF");
            holder.binding.tvNextDueDate.setText(dueDate);

            holder.binding.tvLoanStatusBadge.setText(status);
            if ("COMPLETED".equalsIgnoreCase(status)) {
                holder.binding.tvLoanStatusBadge.setTextColor(Color.parseColor("#1B5E20"));
            } else if ("UNDER_REVIEW".equalsIgnoreCase(status) || "SUBMITTED".equalsIgnoreCase(status)) {
                holder.binding.tvLoanStatusBadge.setTextColor(Color.parseColor("#E8C44F"));
            } else {
                holder.binding.tvLoanStatusBadge.setTextColor(Color.parseColor("#2E7D32"));
            }

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(PresidentLoanPortfolioActivity.this, LoanDetailActivity.class);
                intent.putExtra("loan_reference", ref);
                intent.putExtra("borrower_name", borrower);
                intent.putExtra("principal", principal);
                intent.putExtra("outstanding", outstanding);
                intent.putExtra("status", status);
                intent.putExtra("purpose", purpose);
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return filteredList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final ItemLoanPortfolioBinding binding;
            public ViewHolder(ItemLoanPortfolioBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
