#!/usr/bin/env python3
"""
下载 sherpa-onnx Kokoro / Matcha TTS 模型

支持：中文 + 英文（共 103 个说话人，中文 8 个）

使用方法：
    python scripts/download_sherpa_onnx_model.py [kokoro|list]

模型存放位置：models/sherpa-onnx/

Android 应用会在以下目录查找模型：
    1. {filesDir}/sherpa-onnx/kokoro-multi-lang-v1_1/
    2. {filesDir}/sherpa-onnx/matcha-zh-baker/
"""

import os
import sys
import tarfile
import shutil
from pathlib import Path

GITHUB_BASE = os.environ.get("GITHUB_BASE", "https://github.com")
GHPROXY = os.environ.get("GHPROXY", "")  # 留空则直连 GitHub

MODEL_CONFIGS = {
    "kokoro": {
        "name": "Kokoro 多语言 (int8 量化)",
        "tarball": f"{GHPROXY}https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-int8-multi-lang-v1_1.tar.bz2" if GHPROXY else f"https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-int8-multi-lang-v1_1.tar.bz2",
        "desc": "中文 + 英文，int8 量化，~65MB（推荐）",
        "model_type": "kokoro",
        "dir_name": "kokoro",
    },
    "matcha-zh": {
        "name": "Matcha 中文 (baker)",
        "tarball": f"{GHPROXY}https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/matcha-icefall-zh-baker.tar.bz2" if GHPROXY else f"https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/matcha-icefall-zh-baker.tar.bz2",
        "desc": "中文（女声），~72MB",
        "model_type": "matcha",
        "dir_name": "matcha-zh",
    },
}


def download_with_progress(url: str, dest: Path, chunk_size: int = 65536):
    import urllib.request

    dest.parent.mkdir(parents=True, exist_ok=True)

    print(f"  Downloading: {url.split('/')[-1]}")
    print(f"  To: {dest}")

    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    with urllib.request.urlopen(req, timeout=300) as response:
        total = int(response.headers.get("Content-Length", 0))

        downloaded = 0
        last_pct = 0
        with open(dest, "wb") as f:
            while True:
                chunk = response.read(chunk_size)
                if not chunk:
                    break
                f.write(chunk)
                downloaded += len(chunk)
                if total > 0:
                    pct = downloaded * 100 // total
                    if pct != last_pct:
                        print(f"\r  [{pct:3d}%] {downloaded / 1024 / 1024:.1f}MB / {total / 1024 / 1024:.1f}MB", end="", flush=True)
                        last_pct = pct

    print()
    print(f"  Downloaded: {dest.stat().st_size / 1024 / 1024:.1f}MB")
    return True


def extract_tarball(tar_path: Path, output_dir: Path):
    print(f"  Extracting to: {output_dir}")
    output_dir.mkdir(parents=True, exist_ok=True)

    import bz2
    with tarfile.open(tar_path, "r:bz2") as tar:
        members = tar.getmembers()
        top_name = Path(members[0].name).parts[0]
        print(f"  Top directory: {top_name}")
        tar.extractall(output_dir)

    extracted_dir = output_dir / top_name
    if extracted_dir.exists() and extracted_dir != output_dir:
        for item in extracted_dir.iterdir():
            dest_item = output_dir / item.name
            if dest_item.exists():
                if dest_item.is_dir():
                    shutil.rmtree(dest_item)
                else:
                    dest_item.unlink()
            shutil.move(str(item), str(dest_item))
        extracted_dir.rmdir()

    tar_path.unlink()


def download_model(model_key: str):
    if model_key not in MODEL_CONFIGS:
        print(f"错误: 未知模型 '{model_key}'")
        list_models()
        sys.exit(1)

    config = MODEL_CONFIGS[model_key]
    print("=" * 60)
    print(f"下载: {config['name']}")
    print(f"描述: {config['desc']}")
    print(f"URL: {config['tarball'][:80]}...")
    print("=" * 60)

    script_dir = Path(__file__).parent
    models_dir = script_dir / "sherpa-onnx"
    output_dir = models_dir / config["dir_name"]

    if output_dir.exists() and (output_dir / "model.onnx").exists():
        print(f"\n模型已存在: {output_dir}")
        print(f"跳过下载。如需重新下载，请删除该目录。")
        return True

    temp_dir = models_dir / "_temp"
    if temp_dir.exists():
        shutil.rmtree(temp_dir)
    temp_dir.mkdir(parents=True)

    tarball = temp_dir / config["tarball"].split("/")[-1]

    try:
        success = download_with_progress(config["tarball"], tarball)
        if not success:
            return False

        print("\n解压中...")
        extract_tarball(tarball, output_dir)

        onnx_file = output_dir / "model.onnx"
        if onnx_file.exists():
            size = onnx_file.stat().st_size / 1024 / 1024
            print(f"\n模型下载成功!")
            print(f"  位置: {output_dir}")
            print(f"  主模型: {onnx_file.name} ({size:.1f}MB)")
            print(f"\n下一步（复制到 Android 应用）：")
            print(f"  adb push {output_dir} /sdcard/Android/data/com.omnivoice.app/files/sherpa-onnx/")
        else:
            print(f"\n警告: 模型文件未找到: {output_dir}")
            for f in output_dir.iterdir():
                print(f"   {f.name}")
    finally:
        if temp_dir.exists():
            shutil.rmtree(temp_dir)
    return True


def list_models():
    print("\n可用的 sherpa-onnx TTS 模型：\n")
    for key, cfg in MODEL_CONFIGS.items():
        print(f"  python scripts/download_sherpa_onnx_model.py {key}")
        print(f"    → {cfg['name']}: {cfg['desc']}")
        print()
    print("推荐: kokoro（中文+英文，多说话人）")


def main():
    if len(sys.argv) < 2:
        list_models()
        return
    cmd = sys.argv[1].lower()
    if cmd == "list":
        list_models()
    elif cmd in MODEL_CONFIGS:
        download_model(cmd)
    else:
        print(f"未知命令: {cmd}")
        list_models()


if __name__ == "__main__":
    main()
