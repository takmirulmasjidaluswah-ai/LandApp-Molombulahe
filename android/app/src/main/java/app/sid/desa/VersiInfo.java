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

    /** Hasil: {id, judul, isi, tautan}, atau null bila tidak ada versi yang valid. */
    static String[] build(String server, String apkManual, String apkGithub, String repo) {
        String s = normVer(server);
        String a = normVer(apkManual);
        if (a.length() == 0) a = normVer(apkGithub);
        if (s.length() == 0 && a.length() == 0) return null;
        StringBuilder b = new StringBuilder();
        if (s.length() > 0) b.append("Server ").append(s);
        if (a.length() > 0) {
            if (b.length() > 0) b.append(" \u2022 ");
            b.append("APK ").append(a);
        }
        String link = validRepo(repo) ? "https://github.com/" + repo + "/releases/latest" : "";
        return new String[]{"ver-" + s + "-" + a, "Versi", b.toString(), link};
    }
}
