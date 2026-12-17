#!/usr/bin/env python3
"""Menyiapkan build APK dari app-config/config.json:
 - menulis android/generated.properties, strings.xml, colors.xml
 - membuat ikon launcher dari logo.png (logo = 60% dari kanvas ikon)
 - menentukan nomor versi dan menuliskannya ke $GITHUB_ENV
Bisa juga dijalankan di komputer: python tools/prepare.py
"""
import json, os, re, sys, time, shutil, html
from xml.sax.saxutils import escape
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CFG = os.path.join(ROOT, "app-config", "config.json")
LOGO = os.path.join(ROOT, "app-config", "logo.png")
RES = os.path.join(ROOT, "android", "app", "src", "main", "res")
LOGO_RATIO = 0.50          # bawaan: lebar logo = 50% dari kanvas ikon (bisa diatur: icon_logo_persen)
MAX_RADIUS = 0.28          # titik terjauh logo harus di dalam lingkaran berdiameter 56% kanvas (zona aman ikon adaptif)
DENS = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}


def fail(msg):
    print("\n*** KESALAHAN KONFIGURASI ***\n" + msg + "\n", file=sys.stderr)
    sys.exit(1)


def color(v, name):
    v = str(v).strip()
    if not re.fullmatch(r"#[0-9a-fA-F]{6}", v):
        fail(f"'{name}' harus berformat #RRGGBB, contoh #3F8F12 (isi sekarang: {v})")
    return v.upper()


def main():
    try:
        cfg = json.load(open(CFG, encoding="utf-8"))
    except Exception as e:
        fail(f"app-config/config.json tidak dapat dibaca: {e}")

    exec_url = (os.environ.get("EXEC_URL_INPUT") or cfg.get("exec_url", "")).strip()
    if not re.fullmatch(r"https://script\.google\.com/(a/macros/[^/]+/)?macros/s/[\w-]+/exec", exec_url):
        fail("Isi 'exec_url' di app-config/config.json dengan link Web App Anda, "
             "bentuknya: https://script.google.com/macros/s/xxxxx/exec\n"
             f"(isi sekarang: {exec_url})")

    app_name = str(cfg.get("app_name", "SID Desa")).strip() or "SID Desa"
    pkg = str(cfg.get("package_id", "id.desa.sid")).strip()
    if not re.fullmatch(r"[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+", pkg):
        fail(f"'package_id' tidak valid: {pkg}. Contoh: id.desa.mutiara (huruf kecil, angka, titik)")
    theme = color(cfg.get("theme_color", "#3F8F12"), "theme_color")
    icon_bg = color(cfg.get("icon_background", theme), "icon_background")
    prefix = str(cfg.get("version_prefix", "1.0")).strip()
    if not re.fullmatch(r"\d+(\.\d+)*", prefix):
        fail(f"'version_prefix' harus angka bertitik, contoh 1.0 (isi sekarang: {prefix})")
    interval = max(15, int(cfg.get("notif_interval_minutes", 15)))
    try:
        logo_ratio = float(cfg.get("icon_logo_persen", LOGO_RATIO * 100)) / 100.0
    except (TypeError, ValueError):
        fail("'icon_logo_persen' harus berupa angka, contoh 50")
    if not 0.30 <= logo_ratio <= 0.70:
        fail(f"'icon_logo_persen' harus antara 30 dan 70 (isi sekarang: {logo_ratio * 100:g})")

    fc = cfg.get("kamera_depan_url", [])
    fc = [x.strip() for x in (fc.split(",") if isinstance(fc, str) else fc) if str(x).strip()]
    if any(re.search(r'["\\\s]', x) for x in fc):
        fail("'kamera_depan_url' berisi potongan alamat tanpa spasi/tanda kutip, mis. [\"AKfycbxyz\"]")
    front_cam = ",".join(fc)

    run = int(os.environ.get("GITHUB_RUN_NUMBER", "1") or 1)
    version_name = f"{prefix}.{run}"
    version_code = max(1, int(time.time() // 60) - 29_000_000)   # selalu naik, aman walau repo dibuat ulang
    repo = os.environ.get("GITHUB_REPOSITORY", cfg.get("github_repo", ""))

    # ---- generated.properties
    props = {
        "package_id": pkg, "exec_url": exec_url, "version_name": version_name,
        "version_code": version_code, "github_repo": repo, "theme_color": theme,
        "notif_interval": interval, "keystore_password": "sidkeystore", "front_camera_urls": front_cam,
    }
    with open(os.path.join(ROOT, "android", "generated.properties"), "w", encoding="utf-8") as f:
        for k, v in props.items():
            f.write(f"{k}={v}\n")

    # ---- strings & colors
    os.makedirs(os.path.join(RES, "values"), exist_ok=True)
    with open(os.path.join(RES, "values", "strings.xml"), "w", encoding="utf-8") as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n'
                f'    <string name="app_name">{escape(app_name).replace(chr(39), chr(92) + chr(39))}</string>\n</resources>\n')
    with open(os.path.join(RES, "values", "colors.xml"), "w", encoding="utf-8") as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n'
                f'    <color name="ic_launcher_background">{icon_bg}</color>\n'
                f'    <color name="theme_color">{theme}</color>\n</resources>\n')

    # ---- ikon
    if not os.path.exists(LOGO):
        fail("File app-config/logo.png tidak ditemukan.")
    logo = clean_logo(Image.open(LOGO).convert("RGBA"))
    bbox = logo.getchannel("A").getbbox()          # buang tepi transparan agar ukuran tepat 60%
    if bbox:
        logo = logo.crop(bbox)
    ratio = effective_ratio(logo, logo_ratio)
    if ratio < logo_ratio - 1e-6:
        print(f"Catatan: logo diperkecil otomatis dari {logo_ratio * 100:.0f}% menjadi {ratio * 100:.1f}% agar seluruh lambang masuk zona aman ikon.")
    make_icons(logo, icon_bg, ratio)
    pages_url = make_site(exec_url, app_name, theme, icon_bg, logo, repo, ratio)

    # ---- env untuk langkah workflow berikutnya
    envf = os.environ.get("GITHUB_ENV")
    if envf:
        with open(envf, "a") as f:
            f.write(f"VERSION_NAME={version_name}\nAPP_LABEL={app_name}\nPAGES_URL={pages_url}\n")
    print(f"OK  app='{app_name}' package={pkg} versi={version_name} (code {version_code}) repo={repo or '-'} logo={ratio * 100:.1f}%")


def make_site(exec_url, app_name, theme, icon_bg, logo, repo, ratio):
    """Halaman pembungkus untuk GitHub Pages: membuka /exec di dalam bingkai tanpa spanduk Google."""
    out = os.path.join(ROOT, "_site")
    shutil.rmtree(out, ignore_errors=True)
    os.makedirs(out)
    tpl = open(os.path.join(ROOT, "web", "index.html"), encoding="utf-8").read()
    page = (tpl.replace("{{EXEC_URL}}", exec_url).replace("{{THEME}}", theme)
               .replace("{{APP_NAME}}", html.escape(app_name, quote=True)))
    open(os.path.join(out, "index.html"), "w", encoding="utf-8").write(page)
    bg = tuple(int(icon_bg[i:i + 2], 16) for i in (1, 3, 5)) + (255,)
    for size in (192, 512):                      # ikon "tambahkan ke layar utama": logo 60%, aman untuk maskable
        paste_center(Image.new("RGBA", (size, size), bg), fit(logo, size * ratio)).save(os.path.join(out, f"icon-{size}.png"))
    icons = []
    for size in (192, 512):
        for purpose in ("any", "maskable"):
            icons.append({"src": f"icon-{size}.png", "sizes": f"{size}x{size}", "type": "image/png", "purpose": purpose})
    manifest = {"name": app_name, "short_name": app_name[:12], "start_url": ".", "scope": ".",
                "display": "standalone", "background_color": "#F4F6F4", "theme_color": theme, "icons": icons}
    json.dump(manifest, open(os.path.join(out, "manifest.webmanifest"), "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    if "/" in repo:
        owner, name = repo.split("/", 1)
        return f"https://{owner.lower()}.github.io/{name}/"
    return ""


def clean_logo(img):
    """Jika logo tidak transparan dan berlatar putih, hapus latar putih di tepi (bukan putih di dalam lambang)."""
    if img.getchannel("A").getextrema()[0] < 255:
        return img                                    # sudah transparan
    w, h = img.size
    if not all(sum(img.getpixel(p)[:3]) > 720 for p in [(0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)]):
        return img                                    # tepi bukan putih: biarkan
    rgb = img.convert("RGB")
    mark = (255, 0, 255)
    for seed in [(0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)]:
        ImageDraw.floodfill(rgb, seed, mark, thresh=40)
    out = img.copy()
    px, src = out.load(), rgb.load()
    for y in range(h):
        for x in range(w):
            if src[x, y] == mark:
                px[x, y] = (255, 255, 255, 0)
    return out


def effective_ratio(logo, ratio):
    """Perkecil otomatis bila ada bagian lambang (mis. sudut segi lima) yang melewati zona aman ikon."""
    k = 256 / max(logo.size)
    small = logo.resize((max(1, round(logo.width * k)), max(1, round(logo.height * k)))) if k < 1 else logo
    al = small.getchannel("A").load()
    w, h = small.size
    cx, cy = w / 2, h / 2
    far = 0.0
    for y in range(h):
        for x in range(w):
            if al[x, y] > 24:
                far = max(far, ((x + .5 - cx) ** 2 + (y + .5 - cy) ** 2) ** .5)
    units = far / max(w, h)                      # jarak terjauh sebagai pecahan sisi terpanjang
    return min(ratio, MAX_RADIUS / units) if units > 0 else ratio


def fit(img, box):
    """Skalakan logo agar sisi terpanjangnya = box piksel."""
    s = box / max(img.size)
    return img.resize((max(1, round(img.width * s)), max(1, round(img.height * s))), Image.LANCZOS)


def paste_center(canvas, img):
    canvas.alpha_composite(img, ((canvas.width - img.width) // 2, (canvas.height - img.height) // 2))
    return canvas


def make_icons(logo, bg_hex, ratio):
    bg = tuple(int(bg_hex[i:i + 2], 16) for i in (1, 3, 5)) + (255,)
    for name, d in DENS.items():
        folder = os.path.join(RES, f"mipmap-{name}")
        os.makedirs(folder, exist_ok=True)
        # lapisan depan ikon adaptif: kanvas 108dp, logo 60%
        S = round(108 * d)
        fg = paste_center(Image.new("RGBA", (S, S), (0, 0, 0, 0)), fit(logo, S * ratio))
        fg.save(os.path.join(folder, "ic_launcher_foreground.png"))
        # ikon lama (Android < 8): kotak membulat & lingkaran, logo 60%
        L = round(48 * d)
        sq = Image.new("RGBA", (L, L), (0, 0, 0, 0))
        ImageDraw.Draw(sq).rounded_rectangle([0, 0, L - 1, L - 1], radius=round(L * 0.2), fill=bg)
        paste_center(sq, fit(logo, L * ratio)).save(os.path.join(folder, "ic_launcher.png"))
        rd = Image.new("RGBA", (L, L), (0, 0, 0, 0))
        ImageDraw.Draw(rd).ellipse([0, 0, L - 1, L - 1], fill=bg)
        paste_center(rd, fit(logo, L * ratio)).save(os.path.join(folder, "ic_launcher_round.png"))
    # logo untuk ikon besar pada notifikasi
    nd = os.path.join(RES, "drawable-nodpi")
    os.makedirs(nd, exist_ok=True)
    big = fit(logo, 192)
    sq = Image.new("RGBA", (256, 256), bg)
    paste_center(sq, big).save(os.path.join(nd, "logo.png"))


if __name__ == "__main__":
    main()
