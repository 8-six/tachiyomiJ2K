"""Vertical offset of each frame of a recording against its last frame, from the row profile of the page."""
import subprocess, sys, tempfile, glob
import numpy as np
from PIL import Image

def main(video, folder):
    subprocess.run(["rm", "-rf", folder]); subprocess.run(["mkdir", "-p", folder])
    subprocess.run(["ffmpeg", "-v", "quiet", "-i", video, "-fps_mode", "passthrough", f"{folder}/%03d.png"])
    times = subprocess.run(["ffprobe", "-v", "error", "-select_streams", "v", "-show_entries", "frame=pts_time",
                            "-of", "csv=p=0", video], capture_output=True, text=True).stdout.split()
    frames = sorted(glob.glob(f"{folder}/*.png"))
    def profile(f):
        a = np.asarray(Image.open(f).convert("L"), dtype=float)
        return np.abs(np.diff(a, axis=1)).sum(axis=1)  # horizontal edges of text and shapes, per row
    ref = profile(frames[-1])
    for i, f in enumerate(frames):
        p = profile(f)
        best = (-2.0, 0)
        for o in range(-150, 151):
            a, b = p[200 + o:1150 + o], ref[200:1150]
            if a.std() > 0 and b.std() > 0:
                c = float(np.corrcoef(a, b)[0, 1])
                if c > best[0]:
                    best = (c, o)
        print(f"{i+1:3d} {float(times[i].strip(',')):6.2f}s offset {best[1]:+4d} px  match {best[0]:.2f}")

main(*sys.argv[1:3])
