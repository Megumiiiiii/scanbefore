# ScanBefore — bingkai pemindai + perisai

Empat siku membingkai perisai berlubang seperti lensa. Ini menggambarkan pemeriksaan risiko sebelum membeli, bukan janji bahwa token aman. Ujung bulat dan bobot tebal mengikuti kartu 18 dp dan tipografi semibold UI. Garis horizontal prototipe terbaca sebagai minus, jadi diganti dengan lubang bundar.

Master opak: dasar #07080A, persegi membulat #101821, siku #F4F6F8, perisai #35E08A. Nilai mengikuti brief, bukan salinan persis tema Kotlin. Amber #F5B942 dan abu #9FACBA disisihkan untuk status dan teks sekunder. Foreground transparan dipasangkan dengan latar gelap; mono putih transparan untuk tint.

Kanvas 1024 × 1024, pusat (512,512). Pertahankan seluruh glyph termasuk ujung garis dalam radius 338 px (diameter 66%). Siku terluar mencapai sekitar 330 px termasuk antialiasing. Hanya latar boleh melampaui zona ini.

## Render dari branding/ (Python dengan CairoSVG dan Pillow)

```sh
python - <<'PY'
import cairosvg
from PIL import Image
for n in (512,48):
    f=f'/tmp/scanbefore-{n}.png'
    cairosvg.svg2png(url='scanbefore-icon.svg',output_width=n,output_height=n,write_to=f)
Image.open(f).convert('L').save('/tmp/scanbefore-gray.png')
PY
```

## Pemeriksaan visual PNG

Pada 512 px, lensa terbaca sebagai lubang di perisai. Pada 48 px, empat siku dan perisai tetap terpisah dan utuh; lensa kecil bisa terlihat seperti titik. Pada 48 px grayscale, siku terang dan perisai abu-abu kontras dengan latar gelap tanpa mengandalkan warna hijau. Uji ini memakai render PNG, bukan launcher perangkat.