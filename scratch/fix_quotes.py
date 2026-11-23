with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\res\values-rw\strings.xml', 'r', encoding='utf-8') as f:
    c = f.read()

# Replace with clean double-quoted strings
c = c.replace('<string name="lbl_pay_installment">Ishyura Igice cy&apos;Ukwezi</string>', '<string name="lbl_pay_installment">"Ishyura Igice cy\'Ukwezi"</string>')
c = c.replace('<string name="err_amount_exceeds_balance">Ingano y&apos;amafaranga ntishobora kurenga asigaye angana na %1$s Frw</string>', '<string name="err_amount_exceeds_balance">"Ingano y\'amafaranga ntishobora kurenga asigaye angana na %1$s Frw"</string>')

with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\res\values-rw\strings.xml', 'w', encoding='utf-8') as f:
    f.write(c)

print("Double quotes applied in values-rw/strings.xml")
