import sys
import os
try:
    from PIL import Image
except ImportError:
    print("Pillow not installed")
    sys.exit(1)

image_path = "/home/meo/.gemini/antigravity/brain/7d93a530-9dcc-4747-8263-1946d273be54/media__1772140275407.jpg"
res_dir = "app/src/main/res"

sizes = {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192
}

try:
    img = Image.open(image_path).convert("RGBA")
    for r_name, size in sizes.items():
        out_dir = os.path.join(res_dir, f"mipmap-{r_name}")
        os.makedirs(out_dir, exist_ok=True)
        resized = img.resize((size, size), Image.Resampling.LANCZOS)
        
        # Default icon
        out_path = os.path.join(out_dir, "ic_launcher.png")
        resized.save(out_path, "PNG")
        
        # Round icon 
        out_path_round = os.path.join(out_dir, "ic_launcher_round.png")
        resized.save(out_path_round, "PNG")
    print("Success")
except Exception as e:
    print(f"Error: {e}")
    sys.exit(1)
