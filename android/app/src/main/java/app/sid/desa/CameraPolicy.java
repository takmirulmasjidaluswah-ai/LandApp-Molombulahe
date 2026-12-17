package app.sid.desa;

/** Aturan pemilihan kamera untuk tombol unggah foto di halaman web (tanpa dependensi Android agar mudah diuji). */
final class CameraPolicy {
    private CameraPolicy() {
    }

    /** Benar jika isian berkas menerima gambar (image/*, image/jpeg, .jpg, .png, ...). */
    static boolean wantsImage(String[] accept) {
        if (accept == null) return false;
        for (String group : accept) {
            if (group == null) continue;
            for (String t : group.split(",")) {
                t = t.trim().toLowerCase();
                if (t.startsWith("image/") || t.equals(".jpg") || t.equals(".jpeg") || t.equals(".png")
                        || t.equals(".webp") || t.equals(".heic")) return true;
            }
        }
        return false;
    }

    /**
     * Kamera depan dipakai untuk selfie: bila halaman meminta langsung kamera (atribut capture),
     * atau bila alamat halaman memuat salah satu potongan di daftar "kamera_depan_url" (dipisah koma).
     */
    static boolean preferFront(boolean captureEnabled, String pageUrl, String fragmentsCsv) {
        if (captureEnabled) return true;
        if (pageUrl == null || fragmentsCsv == null) return false;
        for (String f : fragmentsCsv.split(",")) {
            f = f.trim();
            if (f.length() > 0 && pageUrl.contains(f)) return true;
        }
        return false;
    }

    /** Nama berkas aman (tanpa garis miring atau titik ganda) untuk penyedia berkas kamera. */
    static boolean safeName(String n) {
        return n != null && n.length() > 0 && n.length() < 80 && n.matches("[A-Za-z0-9_.-]+") && !n.contains("..");
    }
}
