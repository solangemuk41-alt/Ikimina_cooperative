with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\res\values\strings.xml', 'r', encoding='utf-8') as f:
    en = f.read()

en = en.replace('</resources>', '    <string name="err_invalid_amount">Please enter a valid repayment amount</string>\n</resources>')

with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\res\values\strings.xml', 'w', encoding='utf-8') as f:
    f.write(en)

with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\res\values-rw\strings.xml', 'r', encoding='utf-8') as f:
    rw = f.read()

rw = rw.replace('</resources>', '    <string name="err_invalid_amount">"Nyamuneka shyiramo ingano y\'amafaranga yemewe"</string>\n</resources>')

with open(r'C:\Users\ICT-LAB2\AndroidStudioProjects\IKIMINA\app\src\main\res\values-rw\strings.xml', 'w', encoding='utf-8') as f:
    f.write(rw)

print("Added err_invalid_amount to both files")
