# -*- coding: utf-8 -*-
"""HetunCommands 图标生成器（纯标准库，32x32 像素网格 x4 = 128x128）。

只在 .workbuddy/icon-work/ 下产出预览图，不碰项目里任何文件。
"""

import math
import os
import struct
import zlib

OUT = os.path.dirname(os.path.abspath(__file__))
N = 32  # 逻辑网格边长
SCALE = 4  # 放大倍数 -> 128

# ---------------------------------------------------------------- 调色板
PLATE = (27, 34, 51, 255)        # 底板深蓝灰
PLATE_EDGE = (46, 58, 84, 255)   # 底板描边
OUTLINE = (42, 31, 20, 255)      # 河豚描边（暖黑）
BODY = (233, 196, 106, 255)      # 身体主色（沙黄）
BODY_LIGHT = (249, 229, 172, 255)  # 肚皮高光
SPIKE = (214, 168, 78, 255)      # 刺
EYE = (31, 22, 13, 255)
WHITE = (255, 255, 255, 255)
CHEEK = (232, 138, 120, 255)
BAR_BG = (11, 16, 26, 255)       # 输入条底色
BAR_EDGE = (58, 72, 100, 255)
GREEN = (110, 231, 135, 255)     # 指令文字
GREEN_DIM = (63, 143, 85, 255)
PURPLE = (183, 140, 255, 255)

canvas = [[(0, 0, 0, 0) for _ in range(N)] for _ in range(N)]


def px(x, y, c):
    x, y = int(x), int(y)
    if 0 <= x < N and 0 <= y < N:
        canvas[y][x] = c


def rect(x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px(x, y, c)


def circle(cx, cy, r, c, clip=None):
    for y in range(N):
        for x in range(N):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            if dx * dx + dy * dy <= r * r:
                if clip is None or clip(x + 0.5, y + 0.5):
                    px(x, y, c)


def rounded_rect(x0, y0, x1, y1, r, fill, edge):
    inner = lambda x, y: (x0 + r <= x <= x1 - r) or (y0 + r <= y <= y1 - r) or (
        (x - (x0 + r if x < x0 + r else x1 - r)) ** 2
        + (y - (y0 + r if y < y0 + r else y1 - r)) ** 2
    ) <= r * r
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if inner(x + 0.5, y + 0.5):
                px(x, y, fill)
    # 描边：只画在外轮廓上
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if canvas[y][x] == fill and (
                not inner(x + 1.5, y + 0.5)
                or not inner(x - 0.5, y + 0.5)
                or not inner(x + 0.5, y + 1.5)
                or not inner(x + 0.5, y - 0.5)
            ):
                px(x, y, edge)


# ---------------------------------------------------------------- 底板
rounded_rect(1, 1, 30, 30, 3, PLATE, PLATE_EDGE)

# ---------------------------------------------------------------- 河豚
CX, CY = 13.5, 11.5
R_OUT, R_BODY = 7.4, 6.4

# 刺：只在上半圈与左右两侧，从描边里长出来（连着的，不是浮点）
for a_deg in (196, 220, 244, 268, 292, 316, 340, 4):
    a = math.radians(a_deg)
    for t in (7.0, 7.6, 8.2):
        px(CX + math.cos(a) * t, CY + math.sin(a) * t, SPIKE)
    px(CX + math.cos(a) * 8.2, CY + math.sin(a) * 8.2, OUTLINE)

circle(CX, CY, R_OUT, OUTLINE)
circle(CX, CY, R_BODY, BODY)
circle(CX, CY + 2.0, 4.0, BODY_LIGHT, clip=lambda x, y: (x - CX) ** 2 + (y - CY) ** 2 <= R_BODY ** 2)

# 眼睛（2x2 黑 + 1 白高光）
for ex in (10, 15):
    rect(ex, 10, ex + 1, 11, EYE)
    px(ex, 10, WHITE)

# 腮红
rect(8, 14, 9, 14, CHEEK)
rect(17, 14, 18, 14, CHEEK)

# 尾鳍：画在身体之后并压进轮廓，避免与身体之间留下一条缝
TAIL = {
    8: (5, 7),
    9: (4, 7),
    10: (3, 7),
    11: (2, 7),
    12: (2, 7),
    13: (3, 7),
    14: (4, 7),
    15: (5, 7),
}
for y, (x0, x1) in TAIL.items():
    for x in range(x0, x1 + 1):
        px(x, y, SPIKE)
    px(x0, y, OUTLINE)
for y in (8, 15):
    for x in range(TAIL[y][0], TAIL[y][1] + 1):
        px(x, y, OUTLINE)

# 嘴（小 o）
rect(12, 15, 13, 15, OUTLINE)

# ---------------------------------------------------------------- 输入条
rect(3, 23, 28, 29, BAR_BG)
for x in range(3, 29):
    px(x, 23, BAR_EDGE)
    px(x, 29, BAR_EDGE)
for y in range(23, 30):
    px(3, y, BAR_EDGE)
    px(28, y, BAR_EDGE)

# “/” 符号：一条干净的四像素斜线
px(7, 24, GREEN)
px(6, 25, GREEN)
px(5, 26, GREEN)
px(4, 27, GREEN)

# 输入条里的文字：/back（3x5 点阵；x 为 a/c 的 x-height，y 为 b/k 的上伸部）
GLYPH = {
    "b": (24, ["X..", "X..", "XX.", "X.X", "XX."]),
    "a": (26, ["XX.", "X.X", "XXX"]),
    "c": (26, ["XX.", "X..", "XX."]),
    "k": (24, ["X..", "X..", "X.X", "XX.", "X.X"]),
}

cursor_x = 9
for ch in "back":
    y_top, rows = GLYPH[ch]
    for dy, row in enumerate(rows):
        for dx, bit in enumerate(row):
            if bit == "X":
                px(cursor_x + dx, y_top + dy, GREEN)
    cursor_x += 4

# 光标
rect(cursor_x, 25, cursor_x + 1, 27, WHITE)

# ---------------------------------------------------------------- 末影粒子（右上角的传送闪光）
px(25, 5, (226, 205, 255, 255))
px(25, 4, PURPLE)
px(25, 6, PURPLE)
px(24, 5, PURPLE)
px(26, 5, PURPLE)
px(28, 9, PURPLE)
px(27, 12, (226, 205, 255, 255))


# ---------------------------------------------------------------- 输出
def rgba_bytes(img):
    return b"".join(bytes(v) for row in img for v in row)


def write_png(path, img):
    h = len(img)
    w = len(img[0])
    raw = b""
    for row in img:
        raw += b"\x00" + b"".join(bytes(v) for v in row)

    def chunk(tag, data):
        return (
            struct.pack(">I", len(data))
            + tag
            + data
            + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
        )

    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9))
    png += chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)


def upscale(img, factor):
    out = []
    for row in img:
        big = [v for v in row for _ in range(factor)]
        for _ in range(factor):
            out.append(big)
    return out


def scaled(img, size):
    """最近邻缩放到 size（用于预览 32/64 渲染）。"""
    n = len(img)
    out = []
    for y in range(size):
        sy = y * n // size
        row = []
        for x in range(size):
            sx = x * n // size
            row.append(img[sy][sx])
        out.append(row)
    return out


def blit(dst, src, ox, oy):
    for y, row in enumerate(src):
        for x, v in enumerate(row):
            if v[3] == 0:
                continue
            if 0 <= oy + y < len(dst) and 0 <= ox + x < len(dst[0]):
                dst[oy + y][ox + x] = v


icon128 = upscale(canvas, SCALE)
write_png(os.path.join(OUT, "icon-128.png"), icon128)
write_png(os.path.join(OUT, "zoom-512.png"), upscale(canvas, 16))

# 预览板：深色 + 浅色两行，各放 32 / 64 / 128
W, H = 520, 300
PREVIEW = (26, 28, 32, 255)
LIGHTBG = (226, 228, 232, 255)
board = [[PREVIEW for _ in range(W)] for _ in range(H)]
for y in range(H // 2, H):
    for x in range(W):
        board[y][x] = LIGHTBG

blit(board, scaled(canvas, 32), 30, 34)
blit(board, scaled(canvas, 64), 110, 18)
blit(board, icon128, 210, 6)

blit(board, scaled(canvas, 32), 30, 184)
blit(board, scaled(canvas, 64), 110, 168)
blit(board, icon128, 210, 156)

write_png(os.path.join(OUT, "preview.png"), board)
print("ok", os.path.join(OUT, "icon-128.png"))
