package app.sid.desa;

/** Menyusun teks "Server vX • APK vY" untuk notifikasi versi (tanpa penjelasan, hanya kode versi). */
final class VersiInfo {
    private VersiInfo() {
    }

    /** Menerima "1.0.7" atau "v1.0.7"; selain itu (mis. "true") dianggap tidak valid dan menghasilkan "". */
    static String normVer(String s) {
        if (s == null) return "";
        s = s.trim();
        if (!s.matches("v?\\d+(\\.\\d+)*")) return "";
        return s.startsWith("v") ? s : "v" + s;
    }

    static boolean validRepo(String r) {
        return r != null && r.matches("[\\w.-]+/[\\w.-]+");
    }

    /** Membandingkan nomor versi: positif bila a lebih baru dari b. */
    static int cmp(String a, String b) {
        String[] x = normVer(a).replace("v", "").split("\\.");
        String[] y = normVer(b).replace("v", "").split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int xi = i < x.length && x[i].length() > 0 ? Integer.parseInt(x[i]) : 0;
            int yi = i < y.length && y[i].length() > 0 ? Integer.parseInt(y[i]) : 0;
            if (xi != yi) return xi > yi ? 1 : -1;
        }
        return 0;
    }

    /** Kalimat peringatan update (dipakai juga di teks berjalan web). */
    static String updateText(String installed, String latest) {
        return "Segera Update Aplikasinya, versi terinstall saat ini " + normVer(installed) + ", versi terbaru " + normVer(latest);
    }

    /**
     * Hasil: {id, judul, isi, tautan}, atau null bila tidak ada versi yang valid.
     * Bila APK terpasang lebih lama dari rilis terbaru: pesan update; selain itu: "Server vX . APK vY".
     */
    static String[] build(String server, String apkManual, String apkGithub, String repo, String installed, String directUrl) {
        String s = normVer(server);
        String a = normVer(apkManual);
        if (a.length() == 0) a = normVer(apkGithub);
        String inst = normVer(installed);
        String release = validRepo(repo) ? "https://github.com/" + repo + "/releases/latest" : "";
        if (a.length() > 0 && inst.length() > 0 && cmp(a, inst) > 0) {
            String link = directUrl != null && directUrl.startsWith("https://") ? directUrl : release;
            return new String[]{"upd-" + inst + "-" + a, "Update Aplikasi", updateText(inst, a), link};
        }
        if (s.length() == 0 && a.length() == 0) return null;
        StringBuilder b = new StringBuilder();
        if (s.length() > 0) b.append("Server ").append(s);
        if (a.length() > 0) {
            if (b.length() > 0) b.append(" \u2022 ");
            b.append("APK ").append(a);
        }
        return new String[]{"ver-" + s + "-" + a, "Versi", b.toString(), release};
    }
}
