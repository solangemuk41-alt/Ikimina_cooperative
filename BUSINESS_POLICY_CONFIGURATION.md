# IKIMINA BUSINESS POLICY & FINANCIAL RULES
## Regulatory Bylaws & Algorithmic Models (RCA & BNR Compliant)

---

### 1. Contribution Policy (Section 7)

- **Mandatory Minimum:** Every monthly savings contribution must equal or exceed **10,000 RWF**.
- **Enforcement:**
  - Client-side: Android form rejects any input `< 10,000` with input error indicator.
  - Server-side: PHP REST API returns HTTP 400 (`{"success": false, "message": "Minimum contribution requirement is 10,000 RWF"}`).
- **Share Capital Relationship:** For every 10,000 RWF contributed, members may allocate funds toward equity share capital (1 share = 10,000 RWF) to increase annual dividend eligibility.

---

### 2. Loan Amortization & Interest Policy (Section 8)

- **Interest Formulation:** Fixed **9.00% annual simple interest**, prorated based on loan duration.
- **Mathematical Formula:**
  $$\text{Interest Amount} = \text{Principal} \times 0.09 \times \left(\frac{\text{Term in Months}}{12}\right)$$
  $$\text{Total Payable} = \text{Principal} + \text{Interest Amount}$$
  $$\text{Monthly Installment} = \frac{\text{Total Payable}}{\text{Term in Months}}$$

#### Reference Amortization Table (Sample 300,000 RWF Loan)

| Term | Interest Calculation | Interest Amount | Total Payable | Monthly Installment |
|---|---|---|---|---|
| **3 Months** | $300,000 \times 0.09 \times (3/12)$ | 6,750 RWF | 306,750 RWF | 102,250 RWF |
| **6 Months** | $300,000 \times 0.09 \times (6/12)$ | 13,500 RWF | 313,500 RWF | 52,250 RWF |
| **9 Months** | $300,000 \times 0.09 \times (9/12)$ | 20,250 RWF | 320,250 RWF | 35,583.33 RWF |
| **12 Months**| $300,000 \times 0.09 \times (12/12)$| 27,000 RWF | 327,000 RWF | 27,250 RWF |

---

### 3. Borrowing Limit & Collateral Policy (Section 8)

- **Maximum Borrowing Ratio:** A member cannot borrow more than **100% of their confirmed contribution money** (Loan $\le$ Confirmed Contributions).
- **Formula:**
  $$\text{Maximum Eligible Principal} = \text{Total Confirmed Contribution} \times 1.0$$
- **Example:**
  - Confirmed Contribution = 60,000 RWF $\implies$ Maximum Loan = 60,000 RWF (Loan cannot exceed total contribution; any request exceeding confirmed contribution is strictly rejected).
- **Enforcement:** Verified real-time in Android `ApplyLoanActivity.java` and strictly enforced in PHP REST API `/api/member/loans`.

---

### 4. Withdrawal Protocol: "Approval is Not Payment" (Section 9)

- **Two-Stage Separation:**
  1. **Stage 1 (Submission):** Member submits withdrawal request with phone number and reason. Status becomes `UNDER_REVIEW`. No funds are deducted yet.
  2. **Stage 2 (Executive Approval & Disbursement):** Cooperative President reviews request. Upon approval, savings account is deducted in MySQL, transaction type `WITHDRAWAL` is recorded, and status transitions to `AWAITING_PAYMENT` / `COMPLETED`.
- **Ceiling:** Member cannot withdraw more than their confirmed liquid balance.

---

### 5. Annual Surplus Distribution (Section 10)

At the end of each fiscal year, cooperative net surplus is allocated as follows:
- **70.0% — Member Dividends:** Distributed proportionally to members based on share capital and contribution consistency.
- **30.0% — Statutory & Reserve Funds:**
  - 10.0% Statutory Reserve Fund (guaranteed liquidity risk buffer).
  - 10.0% Education and Member Training Fund.
  - 10.0% General Cooperative Development Reserve.

---

### 6. Official Digital Receipts & Cryptographic Badging (Section 15)

Every completed financial transaction receives an authentic digital receipt containing:
- Cooperative Header, Registration Number, and Taxpayer Identification.
- Unique Transaction Reference (`TXN-YYYY-XXXXX`).
- Timestamp of settlement.
- Payer identity and member identification number.
- Payment channel (`MTN Mobile Money`, `Airtel Money`, `Bank Transfer`).
- **Cryptographic Authentication Badge:** SHA-256 digital verification hash securing receipt integrity against alteration.

---

### 7. Official 17-Color Palette Specification (Section 2.1)

```xml
<!-- Deep Dark Greens -->
<color name="main_dark_green">#082F25</color>
<color name="secondary_dark_green">#0B3D30</color>
<color name="primary_green">#126B4F</color>

<!-- Card Emeralds -->
<color name="card_dark_emerald">#104538</color>
<color name="card_secondary_green">#155344</color>

<!-- Warm Metallic Golds -->
<color name="primary_gold">#E8C44F</color>
<color name="light_gold">#F4D978</color>

<!-- Backgrounds & Surfaces -->
<color name="main_background">#F5F7F6</color>
<color name="white_surface">#FFFFFF</color>

<!-- Typography -->
<color name="main_text_charcoal">#17231F</color>
<color name="secondary_text_gray">#65736D</color>
<color name="text_on_dark_white">#FFFFFF</color>
<color name="secondary_text_on_dark">#B8CDC4</color>

<!-- Status & Financial Semantic Indicators -->
<color name="status_success">#1B8E55</color>
<color name="status_warning">#D99122</color>
<color name="status_error">#C83D43</color>
<color name="status_info">#2876B8</color>

<!-- Divider -->
<color name="divider_soft_gray">#DCE5E0</color>
```
