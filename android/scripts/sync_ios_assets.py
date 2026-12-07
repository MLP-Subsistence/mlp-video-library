"""Copy shared iOS artwork and translations into Android without modifying originals."""
from pathlib import Path
import shutil

android = Path(__file__).resolve().parents[1]
source = android.parent / "ios" / "MarketplaceLiteracyApp"
assets = android / "app/src/main/assets"
drawables = android / "app/src/main/res/drawable-nodpi"
assets.mkdir(parents=True, exist_ok=True)
drawables.mkdir(parents=True, exist_ok=True)
shutil.copy2(source / "LibraryTranslations.json", assets / "LibraryTranslations.json")
for image_set in (source / "Assets.xcassets").glob("*.imageset"):
    files = [p for p in image_set.iterdir() if p.suffix.lower() in {".png", ".jpg", ".jpeg"}]
    if not files:
        continue
    if image_set.stem.startswith("Language"):
        name = "language_" + image_set.stem[8:].lower()
    elif image_set.stem.startswith("Format"):
        name = "format_" + image_set.stem[6:].lower()
    else:
        name = "brand_icon"
    shutil.copy2(files[0], drawables / (name + files[0].suffix.lower()))
print("Synced iOS translations and library images into Android.")
