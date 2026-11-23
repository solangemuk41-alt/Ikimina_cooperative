import xml.etree.ElementTree as ET

en_path = r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\res\values\strings.xml'
rw_path = r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\res\values-rw\strings.xml'

new_en = """
    <!-- Dynamic Repay Loan Strings -->
    <string name="lbl_no_active_loan_msg">You do not currently have any active loan requiring repayment.</string>
    <string name="lbl_pay_full_balance">Pay Full Balance</string>
    <string name="lbl_pay_installment">Pay Installment</string>
    <string name="lbl_active_loan_ref_format">Active Loan (%1$s)</string>
    <string name="lbl_loan_balance_format">Outstanding Balance: %1$s RWF</string>
    <string name="lbl_loan_summary_meta_format">Principal: %1$s RWF • Repaid: %2$s RWF • 9%% Fixed Rate</string>
    <string name="err_amount_exceeds_balance">Amount cannot exceed outstanding balance of %1$s RWF</string>
"""

new_rw = """
    <!-- Dynamic Repay Loan Strings -->
    <string name="lbl_no_active_loan_msg">Nta nguzanyo ifunguye ufite yo kwishyura muri aka kanya.</string>
    <string name="lbl_pay_full_balance">Ishyura Yose</string>
    <string name="lbl_pay_installment">Ishyura Igice cy\'Ukwezi</string>
    <string name="lbl_active_loan_ref_format">Inguzanyo Gikora (%1$s)</string>
    <string name="lbl_loan_balance_format">Amafaranga Asigaye: %1$s Frw</string>
    <string name="lbl_loan_summary_meta_format">Igishoro: %1$s Frw • Yishyuwe: %2$s Frw • Inyungu ya 9%%</string>
    <string name="err_amount_exceeds_balance">Ingano y\'amafaranga ntishobora kurenga asigaye angana na %1$s Frw</string>
"""

def append_strings(filepath, additions):
    with open(filepath, 'r', encoding='utf-8') as f:
        content = f.read()
    if 'lbl_no_active_loan_msg' not in content:
        idx = content.rfind('</resources>')
        if idx != -1:
            content = content[:idx] + additions + '\n</resources>\n'
            with open(filepath, 'w', encoding='utf-8') as f:
                f.write(content)
            print(f"Updated {filepath}")

append_strings(en_path, new_en)
append_strings(rw_path, new_rw)
