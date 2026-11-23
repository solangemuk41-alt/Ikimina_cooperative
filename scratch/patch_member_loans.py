with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\java\com\example\ikimina\ui\member\MemberLoansFragment.java', 'rb') as f:
    c = f.read().decode('utf-8')

c = c.replace('\r\n', '\n')

old1 = """    private SecureSessionManager sessionManager;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);"""

new1 = """    private SecureSessionManager sessionManager;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    private long currentActiveLoanId = 0L;
    private String currentActiveLoanRef = null;
    private double currentActiveOutstanding = 0.0;
    private double currentActiveMonthly = 0.0;
    private double currentActivePrincipal = 0.0;
    private double currentActiveRepaid = 0.0;"""

old2 = """        binding.btnRepayNow.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), RepayLoanActivity.class);
            startActivity(intent);
        });"""

new2 = """        binding.btnRepayNow.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), RepayLoanActivity.class);
            if (currentActiveLoanId > 0 && currentActiveOutstanding > 0) {
                intent.putExtra("loan_id", currentActiveLoanId);
                intent.putExtra("loan_reference", currentActiveLoanRef);
                intent.putExtra("outstanding_balance", currentActiveOutstanding);
                intent.putExtra("monthly_installment", currentActiveMonthly);
                intent.putExtra("principal_amount", currentActivePrincipal);
                intent.putExtra("amount_repaid", currentActiveRepaid);
            }
            startActivity(intent);
        });"""

old3 = """                        if (arr.size() > 0) {
                            JsonObject loan = arr.get(0).getAsJsonObject();
                            String ref = loan.has("loan_reference") ? loan.get("loan_reference").getAsString() : "LOAN-2024-001";
                            double out = loan.has("outstanding_balance") ? loan.get("outstanding_balance").getAsDouble() : 0.0;
                            double principal = loan.has("principal_amount") ? loan.get("principal_amount").getAsDouble() : 0.0;
                            double monthly = loan.has("monthly_installment") ? loan.get("monthly_installment").getAsDouble() : 0.0;
                            int term = loan.has("term_months") ? loan.get("term_months").getAsInt() : 6;
                            String status = loan.has("status") ? loan.get("status").getAsString() : "ACTIVE";"""

new3 = """                        if (arr.size() > 0) {
                            JsonObject loan = arr.get(0).getAsJsonObject();
                            currentActiveLoanId = loan.has("id") ? loan.get("id").getAsLong() : 1L;
                            String ref = loan.has("loan_reference") ? loan.get("loan_reference").getAsString() : "LOAN-2024-001";
                            currentActiveLoanRef = ref;
                            double out = loan.has("outstanding_balance") ? loan.get("outstanding_balance").getAsDouble() : 0.0;
                            currentActiveOutstanding = out;
                            double principal = loan.has("principal_amount") ? loan.get("principal_amount").getAsDouble() : 0.0;
                            currentActivePrincipal = principal;
                            double monthly = loan.has("monthly_installment") ? loan.get("monthly_installment").getAsDouble() : 0.0;
                            currentActiveMonthly = monthly;
                            currentActiveRepaid = loan.has("amount_repaid") ? loan.get("amount_repaid").getAsDouble() : 0.0;
                            int term = loan.has("term_months") ? loan.get("term_months").getAsInt() : 6;
                            String status = loan.has("status") ? loan.get("status").getAsString() : "ACTIVE";"""

assert old1 in c, "old1 not found"
assert old2 in c, "old2 not found"
assert old3 in c, "old3 not found"

c = c.replace(old1, new1, 1)
c = c.replace(old2, new2, 1)
c = c.replace(old3, new3, 1)

with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\java\com\example\ikimina\ui\member\MemberLoansFragment.java', 'wb') as f:
    f.write(c.encode('utf-8'))
print("MemberLoansFragment updated successfully")
