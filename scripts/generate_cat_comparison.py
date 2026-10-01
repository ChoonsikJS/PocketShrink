import os
import numpy as np
from PIL import Image

src_path = r"C:\Users\KONG\.gemini\antigravity\brain\09782881-b8d2-4b95-bafa-e8611abb662d\cat_high_res_1790863005302.jpg"
desktop_dir = r"C:\Users\KONG\Desktop"
artifact_dir = r"C:\Users\KONG\.gemini\antigravity\brain\09782881-b8d2-4b95-bafa-e8611abb662d"

# \uace0\uc591\uc774 = 고양이
# \uc6d0\ubcf8 = 원본
# \uc2a4\ub9c8\ud2b8\uacbd\ub7c9\ud654_\uc555\ucd95 = 스마트경량화_압축
orig_desktop = os.path.join(desktop_dir, "\uace0\uc591\uc774_1440p_\uc6d0\ubcf8.jpg")
comp_desktop = os.path.join(desktop_dir, "\uace0\uc591\uc774_1440p_\uc2a4\ub9c8\ud2b8\uacbd\ub7c9\ud654_\uc555\ucd95.jpg")

orig_artifact = os.path.join(artifact_dir, "cat_1440p_original.jpg")
comp_artifact = os.path.join(artifact_dir, "cat_1440p_smart_compressed.jpg")
crop_artifact = os.path.join(artifact_dir, "cat_1440p_zoom_comparison.png")

# 1. 고해상도 1440p (2560x1440) 고양이 원본 생성 (최고 품질 Q98, 4:4:4 subsampling)
img = Image.open(src_path)
img_1440p = img.resize((2560, 1440), Image.Resampling.LANCZOS)
img_1440p.save(orig_desktop, format="JPEG", quality=98, subsampling=0)
img_1440p.save(orig_artifact, format="JPEG", quality=98, subsampling=0)

# 2. 안드로이드 Bitmap.compress(JPEG, 80) 스마트 경량화 시뮬레이션
# (안드로이드 Skia/libjpeg-turbo 표준 Q80, 4:2:0 subsampling)
img_orig_loaded = Image.open(orig_desktop)
img_orig_loaded.save(comp_desktop, format="JPEG", quality=80)
img_orig_loaded.save(comp_artifact, format="JPEG", quality=80)

# 파일 크기 계산
size_orig = os.path.getsize(orig_desktop)
size_comp = os.path.getsize(comp_desktop)
saving_bytes = size_orig - size_comp
saving_percent = (saving_bytes / size_orig) * 100

# 3. PSNR (Peak Signal-to-Noise Ratio) 측정
arr_orig = np.array(Image.open(orig_desktop)).astype(np.float64)
arr_comp = np.array(Image.open(comp_desktop)).astype(np.float64)

mse = np.mean((arr_orig - arr_comp) ** 2)
if mse == 0:
    psnr = float('inf')
else:
    psnr = 20 * np.log10(255.0) - 10 * np.log10(mse)

# 4. 고양이 눈/수염 부분 400% 확대 크롭 비교 이미지 생성
# 2560x1440 기준 고양이 오른쪽 눈 영역 크롭 (x: 1000~1500, y: 350~850)
crop_box = (1050, 380, 1550, 880)
crop_orig = Image.open(orig_desktop).crop(crop_box)
crop_comp = Image.open(comp_desktop).crop(crop_box)

zoom_orig = crop_orig.resize((960, 960), Image.Resampling.NEAREST)
zoom_comp = crop_comp.resize((960, 960), Image.Resampling.NEAREST)

# 좌우 나란히 배치: (1960 x 1020)
combined = Image.new("RGB", (1960, 1020), (25, 25, 25))
combined.paste(zoom_orig, (15, 30))
combined.paste(zoom_comp, (985, 30))

combined.save(crop_artifact, format="PNG")

print("=== SUCCESS ===")
print("Original size:", size_orig, "bytes")
print("Compressed size:", size_comp, "bytes")
print("Saved:", saving_bytes, "bytes", f"({saving_percent:.1f}%)")
print("MSE:", round(mse, 3))
print("PSNR:", round(psnr, 2), "dB")
