import numpy as np, cv2, math, os, sys, time
from PIL import Image

FPS = 60; W, H = 810, 1440
T0 = 7.0                 # detik: awal fase zoom (sambung dari video lama)
T_ZOOM = (7.0, 8.50)     # kamera masuk tembus huruf R
T_END = 8.80
NF_START = int(round(T0 * FPS)); NF = int(round(T_END * FPS))
K = 3
SRC = sys.argv[3] if len(sys.argv) > 3 else 'ic_launcher_foreground.png'

fg = np.array(Image.open(SRC).convert('RGBA')).astype(np.float32)
a = fg[..., 3:] / 255.0
logo = fg[..., :3] * a                      # RGB di atas hitam
logoK = cv2.resize(logo, (1024 * K, 1024 * K), interpolation=cv2.INTER_CUBIC)
logoK = np.clip(logoK, 0, 255)
CH = [np.ascontiguousarray(logoK[..., c]) for c in range(3)]

Z0 = 0.745                    # skala logo di frame 7.0 (hasil ukur)
F0 = (510.2, 511.8)           # titik tengah layar di frame 7.0 (koordinat logo)
HOLE = (448.0, 450.0)         # tengah lubang huruf R
ZEND = 38.0

def ease(x): x = min(max(x, 0), 1); return x * x * (3 - 2 * x)
def esine(x): x = min(max(x, 0), 1); return 0.5 - 0.5 * math.cos(math.pi * x)
def eio(p, x):
    x = min(max(x, 0), 1)
    return x ** p / (x ** p + (1 - x) ** p)
def seg(t, a_, b_): return min(max((t - a_) / (b_ - a_), 0), 1)

def cam(u):
    e = eio(2.6, u)                                # pelan di awal, ngebut di tengah
    z = math.exp(math.log(Z0) + (math.log(ZEND) - math.log(Z0)) * e)
    k = ease(seg(u, 0.0, 0.8))
    fx = F0[0] + (HOLE[0] - F0[0]) * k
    fy = F0[1] + (HOLE[1] - F0[1]) * k
    return z, fx, fy

def warp_ch(ci, z, fx, fy, sm=1.0):
    zz = z * sm / K
    M = np.float32([[zz, 0, W / 2 - z * sm * fx], [0, zz, H / 2 - z * sm * fy]])
    return cv2.warpAffine(CH[ci], M, (W, H), flags=cv2.INTER_LINEAR,
                          borderMode=cv2.BORDER_CONSTANT, borderValue=0)

# ---------- berkas cahaya: parameter dibuat sekali ----------
rng = np.random.RandomState(7)
NB = 190
PAL = [(255, 30, 55), (255, 30, 55), (255, 70, 90), (255, 120, 40), (70, 140, 255), (70, 140, 255),
       (40, 215, 255), (200, 60, 220), (255, 255, 255), (255, 60, 160)]
B = []
for i in range(NB):
    B.append(dict(
        off=rng.randn() * 0.5,                      # sebaran horizontal (relatif)
        sg=rng.choice([1.2, 1.8, 2.6, 4, 7, 12], p=[.18, .22, .22, .18, .13, .07]),
        ts=0.34 + rng.uniform(0, 0.30),
        hh=rng.uniform(0.25, 0.95),
        inten=rng.uniform(0.35, 1.0),
        cA=np.array(PAL[rng.randint(len(PAL))], np.float32),
        cB=np.array(PAL[rng.randint(len(PAL))], np.float32),
        ph=rng.uniform(0, 6.28), sp=rng.uniform(2.0, 6.0), drift=rng.uniform(-0.04, 0.04)))
YY = np.arange(H, dtype=np.float32)
GRAD = (YY / H)[:, None]

def beams(u):
    lay = np.zeros((H, W, 3), np.float32)
    spread = 0.10 + 0.55 * esine(seg(u, 0.35, 0.95))
    fade = 1 - esine(seg(u, 0.80, 1.0))
    for b in B:
        life = esine(seg(u, b['ts'], b['ts'] + 0.22)) * fade
        if life <= 0: continue
        xc = W / 2 + b['off'] * W * spread + b['drift'] * W * (u - 0.5) * 2
        sg = b['sg'] * W / 1280.0 * 1.3
        x0 = max(0, int(xc - 4 * sg)); x1 = min(W, int(xc + 4 * sg) + 1)
        if x1 <= x0: continue
        grow = esine(seg(u, b['ts'], b['ts'] + 0.40))
        hh = b['hh'] * H * (0.25 + 0.75 * grow)
        shimmer = 0.78 + 0.22 * math.sin(u * 40 * b['sp'] / 6 + b['ph'])
        cx = np.exp(-((np.arange(x0, x1) - xc) ** 2) / (2 * sg * sg)).astype(np.float32)
        cy = np.exp(-((YY - H / 2) ** 2) / (2 * (hh / 1.5) ** 2)).astype(np.float32)
        col = b['cA'][None, :] * (1 - GRAD) + b['cB'][None, :] * GRAD
        lay[:, x0:x1] += (cy[:, None] * col)[:, None, :] * cx[None, :, None] * (b['inten'] * life * shimmer)
    lay = cv2.GaussianBlur(lay, (0, 0), sigmaX=1.0, sigmaY=12)
    # kilau lensa melebar
    fl = esine(seg(u, 0.50, 0.74)) * (1 - esine(seg(u, 0.80, 0.97)))
    if fl > 0:
        xs = np.arange(W, dtype=np.float32)
        ell = np.exp(-((xs[None, :] - W / 2) ** 2) / (2 * (W * 0.46) ** 2)
                     - ((YY[:, None] - H / 2) ** 2) / (2 * (3.0 + 9 * fl) ** 2))
        lay += ell[..., None] * np.array([170, 205, 255], np.float32)[None, None, :] * fl * 1.25
    # kabut warna lembut di belakang (merah ke biru)
    wash = esine(seg(u, 0.45, 0.72)) * fade * 0.20
    if wash > 0:
        xs = np.arange(W, dtype=np.float32)
        g = np.exp(-((xs[None, :] - W / 2) ** 2) / (2 * (W * 0.55) ** 2) - ((YY[:, None] - H / 2) ** 2) / (2 * (H * 0.30) ** 2))
        c = np.array([255, 40, 70], np.float32)[None, None, :] * (1 - GRAD[..., None]) + np.array([60, 120, 255], np.float32)[None, None, :] * GRAD[..., None]
        lay += g[..., None] * c * wash
    return lay * 1.2

def frame(i):
    t = i / FPS
    dur = T_ZOOM[1] - T_ZOOM[0]
    u = min(max((t - T_ZOOM[0]) / dur, 0), 1)
    # blur gerak: jendela rana melebar saat kamera ngebut
    z_now = cam(u)[0]; z_prev = cam(max(0, u - 0.02))[0]
    spd = abs(math.log(z_now) - math.log(z_prev))
    shutter = min(0.06, 0.010 + spd * 1.0)
    d = min(0.012, spd * 0.5)
    n = 16
    acc = np.zeros((H, W, 3), np.float32)
    for k in range(n):
        uu = max(0.0, u - shutter * k / (n - 1))
        zz, fx, fy = cam(uu)
        for ci, sm in enumerate((1 + d, 1.0, 1 - d)):
            acc[..., ci] += warp_ch(ci, zz, fx, fy, sm) / n
    # blur vertikal makin kuat -> merah melar jadi garis tegak
    vb = 0.0
    if vb > 0:
        ks = int(8 + 120 * vb) | 1
        acc = cv2.blur(acc, (1, ks)) * (1.0 + 0.9 * vb) * vb + acc * (1 - vb)
    # denyut cahaya dari frame lama, hilang cepat
    pulse = 0.5 + 0.5 * math.sin((t - 6.30) * 4.2)
    g16 = cv2.GaussianBlur(acc, (0, 0), 16)
    out = acc + g16 * (0.22 + 0.22 * pulse) * (1 - ease(seg(u, 0.0, 0.25)))
    # bloom + beams
    pre = 1.0
    out = out * pre
    bl = cv2.GaussianBlur(out, (0, 0), 22)
    out = out + bl * 0.20 * (1 - ease(seg(u, 0.3, 0.8)))
    # ke hitam halus (nyambung ke home)
    out = out * (1 - esine(seg(t, T_ZOOM[1] - 0.20, T_END - 0.05)))
    return np.clip(out, 0, 255).astype(np.uint8)

if __name__ == '__main__':
    od = sys.argv[4] if len(sys.argv) > 4 else 'f'
    os.makedirs(od, exist_ok=True)
    a_, b_ = int(sys.argv[1]), int(sys.argv[2])
    t0 = time.time()
    for i in range(max(a_, NF_START), min(b_, NF)):
        cv2.imwrite(f'{od}/o{i:04d}.png', cv2.cvtColor(frame(i), cv2.COLOR_RGB2BGR), [cv2.IMWRITE_PNG_COMPRESSION, 1])
    print('NF', NF, 'sec', round(time.time() - t0, 1))
