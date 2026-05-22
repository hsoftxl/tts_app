#!/usr/bin/env python3
"""Generate placeholder launcher icons for all densities."""
import struct
import zlib
import os

DENSITIES = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}

COLOR_BG = (79, 70, 229)    # indigo
COLOR_FG = (255, 255, 255)  # white


def create_png(width, height, color_bg, color_fg):
    def chunk(chunk_type, data):
        c = chunk_type + data
        crc = struct.pack(">I", zlib.crc32(c) & 0xFFFFFFFF)
        return struct.pack(">I", len(data)) + c + crc

    def draw_rounded_rect(raw, w, h, radius, color):
        for y in range(h):
            raw += b"\x00"  # filter none
            for x in range(w):
                cx = x - w // 2
                cy = y - h // 2
                r = w // 2 - 2
                if cx * cx + cy * cy <= r * r:
                    raw += bytes(color)
                else:
                    raw += bytes(color_bg)

    header = b"\x89PNG\r\n\x1a\n"
    ihdr = chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0))

    raw = b""
    for y in range(height):
        raw += b"\x00"
        for x in range(width):
            cx = x - width // 2
            cy = y - height // 2
            r = width // 2 - 4
            if cx * cx + cy * cy <= r * r:
                raw += bytes(color_fg)
            else:
                raw += bytes(color_bg)

    idat = chunk(b"IDAT", zlib.compress(raw))
    iend = chunk(b"IEND", b"")
    return header + ihdr + idat + iend


def main():
    res_dir = os.path.join(
        os.path.dirname(__file__),
        "android_native/app/src/main/res"
    )

    for density, size in DENSITIES.items():
        dir_path = os.path.join(res_dir, density)
        os.makedirs(dir_path, exist_ok=True)

        # ic_launcher.png (filled circle on colored bg)
        png_data = create_png(size, size, COLOR_BG, COLOR_FG)
        filepath = os.path.join(dir_path, "ic_launcher.png")
        with open(filepath, "wb") as f:
            f.write(png_data)
        print(f"Created {filepath} ({size}x{size})")

        # ic_launcher_round.png (same for simplicity)
        round_path = os.path.join(dir_path, "ic_launcher_round.png")
        with open(round_path, "wb") as f:
            f.write(png_data)
        print(f"Created {round_path} ({size}x{size})")

    print("\nDone. Replace these placeholders with real app icons before release.")


if __name__ == "__main__":
    main()
