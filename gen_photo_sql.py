import base64
import os

import utils.transport
import utils.session
with open('C:/xampp/htdocs/ikimina_api/public/uploads/profiles/profile_8_1794914528.jpg', 'rb') as f:
    b64_8 = 'data:image/jpeg;base64,' + base64.b64encode(f.read()).decode('ascii')

with open('C:/xampp/htdocs/ikimina_api/public/uploads/profiles/profile_2_1794840295.jpg', 'rb') as f:
    b64_2 = 'data:image/jpeg;base64,' + base64.b64encode(f.read()).decode('ascii')

print("Valentin B64 length:", len(b64_8))
print("Solange B64 length:", len(b64_2))

with open('update_photos_in_db.sql', 'w', encoding='utf-8') as f:
    f.write("ALTER TABLE users MODIFY profile_photo LONGTEXT;\n")
    f.write("UPDATE users SET profile_photo = '" + b64_8 + "' WHERE id = 8;\n")
    f.write("UPDATE users SET profile_photo = '" + b64_2 + "' WHERE id = 2;\n")

print("Created update_photos_in_db.sql successfully! File size:", os.path.getsize('update_photos_in_db.sql'))
