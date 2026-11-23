with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\java\com\example\ikimina\ui\member\MemberDashboardFragment.java', 'rb') as f:
    c = f.read().decode('utf-8')

c = c.replace('\r\n', '\n')

old_fields = """    private double currentLoanBalance = 0.0;
    private double currentShareBalance = 0.0;"""

new_fields = """    private double currentLoanBalance = 0.0;
    private long activeLoanId = 0L;
    private String activeLoanRef = null;
    private double activeLoanMonthly = 0.0;
    private double activeLoanPrincipal = 0.0;
    private double activeLoanRepaid = 0.0;
    private double currentShareBalance = 0.0;"""

old_click = """        binding.btnMakeRepayment.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), RepayLoanActivity.class);
            startActivity(intent);
        });"""

new_click = """        binding.btnMakeRepayment.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), RepayLoanActivity.class);
            if (activeLoanId > 0 && currentLoanBalance > 0) {
                intent.putExtra("loan_id", activeLoanId);
                intent.putExtra("loan_reference", activeLoanRef);
                intent.putExtra("outstanding_balance", currentLoanBalance);
                intent.putExtra("monthly_installment", activeLoanMonthly);
                intent.putExtra("principal_amount", activeLoanPrincipal);
                intent.putExtra("amount_repaid", activeLoanRepaid);
            }
            startActivity(intent);
        });"""

old_parse = """                    if (data.has("active_loan") && !data.get("active_loan").isJsonNull()) {
                        JsonObject loan = data.getAsJsonObject("active_loan");
                        outBal = loan.has("outstanding_balance") ? loan.get("outstanding_balance").getAsDouble() : 0.0;
                        double origPrincipal = loan.has("principal_amount") ? loan.get("principal_amount").getAsDouble() : 0.0;
                        double monthly = loan.has("monthly_installment") ? loan.get("monthly_installment").getAsDouble() : 0.0;
                        String ref = loan.has("loan_reference") ? loan.get("loan_reference").getAsString() : "LOAN";
                        String loanStatus = loan.has("status") ? loan.get("status").getAsString() : "ACTIVE";"""

new_parse = """                    if (data.has("active_loan") && !data.get("active_loan").isJsonNull()) {
                        JsonObject loan = data.getAsJsonObject("active_loan");
                        activeLoanId = loan.has("id") ? loan.get("id").getAsLong() : 1L;
                        outBal = loan.has("outstanding_balance") ? loan.get("outstanding_balance").getAsDouble() : 0.0;
                        double origPrincipal = loan.has("principal_amount") ? loan.get("principal_amount").getAsDouble() : 0.0;
                        activeLoanPrincipal = origPrincipal;
                        double monthly = loan.has("monthly_installment") ? loan.get("monthly_installment").getAsDouble() : 0.0;
                        activeLoanMonthly = monthly;
                        activeLoanRepaid = loan.has("amount_repaid") ? loan.get("amount_repaid").getAsDouble() : 0.0;
                        String ref = loan.has("loan_reference") ? loan.get("loan_reference").getAsString() : "LOAN";
                        activeLoanRef = ref;
                        String loanStatus = loan.has("status") ? loan.get("status").getAsString() : "ACTIVE";"""

assert old_fields in c, "old_fields not found"
assert old_click in c, "old_click not found"
assert old_parse in c, "old_parse not found"

c = c.replace(old_fields, new_fields, 1)
c = c.replace(old_click, new_click, 1)
c = c.replace(old_parse, new_parse, 1)

with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\java\com\example\ikimina\ui\member\MemberDashboardFragment.java', 'wb') as f:
    f.write(c.encode('utf-8'))
print("MemberDashboardFragment patched successfully")
