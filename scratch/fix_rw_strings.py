with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\res\values-rw\strings.xml', 'r', encoding='utf-8') as f:
    lines = f.readlines()

# find where <!-- Dynamic Repay Loan Strings --> starts
out_lines = []
for line in lines:
    if '<!-- Dynamic Repay Loan Strings -->' in line:
        break
    if '</resources>' in line:
        break
    out_lines.append(line)

new_block = """    <!-- Dynamic Repay Loan Strings -->
    <string name="lbl_no_active_loan_msg">Nta nguzanyo ifunguye ufite yo kwishyura muri aka kanya.</string>
    <string name="lbl_pay_full_balance">Ishyura Yose</string>
    <string name="lbl_pay_installment">Ishyura Igice cy&apos;Ukwezi</string>
    <string name="lbl_active_loan_ref_format">Inguzanyo Gikora (%1$s)</string>
    <string name="lbl_loan_balance_format">Amafaranga Asigaye: %1$s Frw</string>
    <string name="lbl_loan_summary_meta_format">Igishoro: %1$s Frw - Yishyuwe: %2$s Frw - Inyungu ya 9%%</string>
    <string name="err_amount_exceeds_balance">Ingano y&apos;amafaranga ntishobora kurenga asigaye angana na %1$s Frw</string>
</resources>
"""

with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\res\values-rw\strings.xml', 'w', encoding='utf-8') as f:
    f.writelines(out_lines)
    f.write(new_block)
print("Updated values-rw/strings.xml cleanly")
