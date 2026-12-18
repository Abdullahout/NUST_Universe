# NUST Universe — Local Web Admin Portal

Zero-dependency local admin portal + Android sync API that runs straight from your laptop (requires only Node.js 18+).

## Run on Your Laptop

```bash
cd admin-portal
node server.js
```

1. **Open the Admin Portal in your browser** (no password needed, restricted to localhost on your laptop):
   `http://localhost:8080/`
2. **Edit Cafes, Menus, Verified Ratings, Clubs, Announcements, and Marcas Spots** (including uploading local campus photos). Changes save immediately to `admin-portal/data.json`.
3. **Sync to your Android Phone**:
   - Connect your phone and laptop to the same Wi-Fi.
   - Copy the LAN URL printed in your terminal (for example `http://192.168.1.12:8080`, or `http://10.0.2.2:8080` on Android Emulator).
   - Open **NUST Universe** on Android → tap the top-right **Portal / Server** icon → enter your laptop URL → tap **Save & Sync**.
