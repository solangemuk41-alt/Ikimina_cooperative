with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\res\values\strings.xml', 'r', encoding='utf-8') as f:
    c = f.read()

c = c.replace('<string name="lbl_loan_summary_meta_format">Principal: %1$s RWF ? Repaid: %2$s RWF ? 9%% Fixed Rate</string>', '<string name="lbl_loan_summary_meta_format">Principal: %1$s RWF - Repaid: %2$s RWF - 9%% Fixed Rate</string>')
c = c.replace('Eligible statutory credit ceiling (3.0x savings ? 9.0% prorated)', 'Eligible statutory credit ceiling (3.0x savings - 9.0% prorated)')

with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\res\values\strings.xml', 'w', encoding='utf-8') as f:
    f.write(c)

print("Cleaned values/strings.xml")
