#!/usr/bin/env python3
"""
生成 Airkey Android 像素小橘猫精灵图（128×256 PNG，4 列 × 8 行，每帧 32×32 px）。
零第三方依赖（仅用 Python 标准库 struct + zlib），可重复生成并通过 --check 校验一致性。

行映射（与 PetMood.row 一一对应）：
  Row 0: IDLE     端坐摇尾 + 眨眼
  Row 1: WALK     向右轻快漫步（向左由 UI scaleX=-1 镜像复用）
  Row 2: TYPING   Bongo Cat 双爪快敲迷你键帽 + 火花
  Row 3: THINKING AI 思考 + 头顶像素小灯泡
  Row 4: HAPPY    开心起跳 + 笑眼 + 飘小红心
  Row 5: SLEEP    蜷成橘猫团子呼吸 + 飘 zZ
  Row 6: ALERT    竖耳炸毛 + 惊叹号提醒
  Row 7: DRAGGED  拎起后颈垂爪轻晃
"""

from __future__ import annotations

import argparse
import struct
import sys
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT_PNG = ROOT / "android" / "app" / "src" / "main" / "assets" / "pets" / "orange_cat" / "sheet.png"

FRAME_W = 32
FRAME_H = 32
COLS = 4
ROWS = 8
SHEET_W = FRAME_W * COLS
SHEET_H = FRAME_H * ROWS

# 精选橘白条纹猫色板（深棕描边 + 高饱和暖橘 + 奶白腹爪，浅色/暮灰/深色/纯黑 OLED 均清晰锐利）
PALETTE: dict[str, tuple[int, int, int, int]] = {
    ".": (0, 0, 0, 0),            # 透明
    "O": (54, 31, 18, 255),       # 轮廓深焦糖棕（比纯黑柔和，浅底清晰）
    "A": (248, 152, 52, 255),     # 主橘毛
    "B": (255, 194, 102, 255),    # 亮橘高光
    "S": (219, 114, 28, 255),     # 暗橘阴影
    "T": (176, 74, 18, 255),      # 虎斑深橘条纹
    "W": (255, 246, 229, 255),    # 奶白嘴/胸/爪/尾尖
    "V": (235, 214, 186, 255),    # 奶白阴影
    "P": (245, 146, 168, 255),    # 粉嫩耳内/小鼻/腮红
    "H": (242, 76, 108, 255),     # 爱心/感叹号玫红
    "E": (34, 21, 16, 255),       # 瞳孔深色
    "G": (255, 255, 255, 255),    # 眼神高光纯白
    "Y": (245, 178, 24, 255),     # 灯泡/星星暖金（浅底/黑底皆清晰）
    "L": (255, 232, 128, 255),    # 灯泡柔光浅黄
    "C": (14, 165, 233, 255),     # Airkey 海洋青（Zzz / 键帽火花，浅底更醒目）
    "I": (125, 211, 252, 255),    # 浅青高光
    "K": (226, 232, 240, 255),    # 迷你键盘键帽白
    "M": (100, 116, 139, 255),    # 迷你键盘底座灰
    "D": (42, 28, 20, 52),        # 极淡脚底接地影
}


class Canvas32:
    """32×32 单帧像素画布辅助器"""

    def __init__(self) -> None:
        self.grid: list[list[str]] = [["."] * FRAME_W for _ in range(FRAME_H)]

    def px(self, x: int, y: int, c: str) -> None:
        if 0 <= x < FRAME_W and 0 <= y < FRAME_H:
            self.grid[y][x] = c

    def get(self, x: int, y: int) -> str:
        if 0 <= x < FRAME_W and 0 <= y < FRAME_H:
            return self.grid[y][x]
        return "."

    def rect(self, x: int, y: int, w: int, h: int, c: str) -> None:
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                self.px(xx, yy, c)

    def hline(self, x1: int, x2: int, y: int, c: str) -> None:
        lo, hi = (x1, x2) if x1 <= x2 else (x2, x1)
        for xx in range(lo, hi + 1):
            self.px(xx, y, c)

    def vline(self, x: int, y1: int, y2: int, c: str) -> None:
        lo, hi = (y1, y2) if y1 <= y2 else (y2, y1)
        for yy in range(lo, hi + 1):
            self.px(x, yy, c)

    def ellipse(self, cx: float, cy: float, rx: float, ry: float, c: str) -> None:
        for y in range(FRAME_H):
            for x in range(FRAME_W):
                dx = (x - cx) / rx
                dy = (y - cy) / ry
                if dx * dx + dy * dy <= 1.0:
                    self.px(x, y, c)

    def stamp(self, x0: int, y0: int, art: list[str]) -> None:
        for dy, row in enumerate(art):
            for dx, ch in enumerate(row):
                if ch != " " and ch != ".":
                    self.px(x0 + dx, y0 + dy, ch)

    def outline_body(self, skip_colors: set[str] | None = None) -> None:
        """为所有非透明角色像素自动添加 1px 4 邻域深焦糖轮廓，保持像素边清晰干净"""
        skip = skip_colors or set()
        to_outline: list[tuple[int, int]] = []
        for y in range(FRAME_H):
            for x in range(FRAME_W):
                if self.grid[y][x] != ".":
                    continue
                for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                    if 0 <= nx < FRAME_W and 0 <= ny < FRAME_H:
                        nc = self.grid[ny][nx]
                        if nc != "." and nc != "O" and nc not in skip:
                            to_outline.append((x, y))
                            break
        for x, y in to_outline:
            self.grid[y][x] = "O"


def draw_cat_head(
    cv: Canvas32,
    hx: int,
    hy: int,
    eye_mode: str = "open",
    ear_mode: str = "normal",
    mouth_mode: str = "smile",
    blush: bool = True,
) -> None:
    """绘制可爱圆润 Q 版橘猫头（基准约 15×12，左上角约为 hx, hy）"""
    # 头部轮廓填充（13×10 圆角椭圆）
    cv.rect(hx + 2, hy + 2, 11, 9, "A")
    cv.hline(hx + 3, hx + 11, hy + 1, "B")
    cv.hline(hx + 2, hx + 12, hy + 2, "B")
    cv.vline(hx + 1, hy + 4, hy + 9, "A")
    cv.vline(hx + 13, hy + 4, hy + 9, "A")
    cv.hline(hx + 3, hx + 11, hy + 11, "S")
    # 脸颊下部微亮
    cv.hline(hx + 2, hx + 12, hy + 10, "A")

    # 双耳
    if ear_mode == "normal":
        # 左耳
        cv.px(hx + 2, hy - 1, "A")
        cv.hline(hx + 2, hx + 4, hy, "A")
        cv.hline(hx + 2, hx + 5, hy + 1, "A")
        cv.px(hx + 3, hy, "P")
        cv.px(hx + 3, hy + 1, "P")
        # 右耳
        cv.px(hx + 12, hy - 1, "A")
        cv.hline(hx + 10, hx + 12, hy, "A")
        cv.hline(hx + 9, hx + 12, hy + 1, "A")
        cv.px(hx + 11, hy, "P")
        cv.px(hx + 11, hy + 1, "P")
    elif ear_mode == "perk":
        # 惊觉竖耳（高 1px）
        cv.px(hx + 2, hy - 2, "A")
        cv.hline(hx + 2, hx + 3, hy - 1, "A")
        cv.hline(hx + 2, hx + 4, hy, "A")
        cv.px(hx + 3, hy, "P")
        cv.px(hx + 3, hy + 1, "P")
        cv.px(hx + 12, hy - 2, "A")
        cv.hline(hx + 11, hx + 12, hy - 1, "A")
        cv.hline(hx + 10, hx + 12, hy, "A")
        cv.px(hx + 11, hy, "P")
        cv.px(hx + 11, hy + 1, "P")
    elif ear_mode == "airplane":
        # 被拎起微飞机耳（向外压平）
        cv.hline(hx + 0, hx + 3, hy + 1, "A")
        cv.hline(hx + 1, hx + 4, hy + 2, "A")
        cv.px(hx + 2, hy + 2, "P")
        cv.hline(hx + 11, hx + 14, hy + 1, "A")
        cv.hline(hx + 10, hx + 13, hy + 2, "A")
        cv.px(hx + 12, hy + 2, "P")

    # 额头虎斑 M 纹 + 两颊斑纹
    cv.vline(hx + 7, hy + 1, hy + 3, "T")
    cv.px(hx + 5, hy + 2, "T")
    cv.px(hx + 9, hy + 2, "T")
    cv.px(hx + 1, hy + 6, "T")
    cv.px(hx + 2, hy + 6, "T")
    cv.px(hx + 12, hy + 6, "T")
    cv.px(hx + 13, hy + 6, "T")

    # 奶白小嘴套
    cv.hline(hx + 5, hx + 9, hy + 8, "W")
    cv.hline(hx + 4, hx + 10, hy + 9, "W")
    cv.hline(hx + 5, hx + 9, hy + 10, "W")

    # 粉红小鼻子 + 甜美 :3 猫咪小嘴（用暖棕 T 柔化线条，避免像素过重）
    cv.px(hx + 7, hy + 8, "P")
    if mouth_mode == "smile":
        cv.px(hx + 7, hy + 9, "T")
        cv.px(hx + 6, hy + 10, "T")
        cv.px(hx + 8, hy + 10, "T")
    elif mouth_mode == "o":
        cv.px(hx + 7, hy + 9, "H")
        cv.px(hx + 7, hy + 10, "P")
    elif mouth_mode == "focused":
        cv.hline(hx + 6, hx + 8, hy + 9, "T")

    # 腮红
    if blush:
        cv.px(hx + 3, hy + 8, "P")
        cv.px(hx + 11, hy + 8, "P")

    # 眼睛
    if eye_mode == "open":
        # 2×2 亮晶晶大眼（左上白高光）
        cv.rect(hx + 4, hy + 5, 2, 2, "E")
        cv.px(hx + 4, hy + 5, "G")
        cv.rect(hx + 9, hy + 5, 2, 2, "E")
        cv.px(hx + 9, hy + 5, "G")
    elif eye_mode == "blink":
        cv.hline(hx + 4, hx + 5, hy + 6, "E")
        cv.hline(hx + 9, hx + 10, hy + 6, "E")
    elif eye_mode == "happy":
        # ^ ^ 弯弯笑眼
        cv.px(hx + 3, hy + 6, "E")
        cv.px(hx + 4, hy + 5, "E")
        cv.px(hx + 5, hy + 6, "E")
        cv.px(hx + 9, hy + 6, "E")
        cv.px(hx + 10, hy + 5, "E")
        cv.px(hx + 11, hy + 6, "E")
    elif eye_mode == "wide":
        # 惊讶圆眼（白眼仁 + 深瞳）
        cv.rect(hx + 3, hy + 5, 3, 2, "G")
        cv.px(hx + 4, hy + 5, "E")
        cv.px(hx + 4, hy + 6, "E")
        cv.rect(hx + 9, hy + 5, 3, 2, "G")
        cv.px(hx + 10, hy + 5, "E")
        cv.px(hx + 10, hy + 6, "E")
    elif eye_mode == "look_up":
        cv.rect(hx + 4, hy + 5, 2, 2, "E")
        cv.px(hx + 5, hy + 5, "G")
        cv.rect(hx + 9, hy + 5, 2, 2, "E")
        cv.px(hx + 10, hy + 5, "G")


def draw_tail(cv: Canvas32, pts: list[tuple[int, int]], tip_white: bool = True) -> None:
    """绘制粗 2px 带虎斑环和奶白尖的小尾巴"""
    for idx, (x, y) in enumerate(pts):
        if tip_white and idx >= len(pts) - 2:
            c = "W"
        elif idx % 3 == 1:
            c = "T"
        else:
            c = "A"
        cv.px(x, y, c)
        cv.px(x + 1, y, c)


def draw_heart(cv: Canvas32, x: int, y: int, big: bool = True) -> None:
    if big:
        cv.stamp(
            x,
            y,
            [
                ".H.H.",
                "HPHHH",
                "HHHHH",
                ".HHH.",
                "..H..",
            ],
        )
    else:
        cv.stamp(
            x,
            y,
            [
                "H.H",
                "HHH",
                ".H.",
            ],
        )


def draw_bulb(cv: Canvas32, x: int, y: int, bright: bool) -> None:
    if bright:
        cv.stamp(
            x,
            y,
            [
                "..Y..",
                "Y.T.Y",
                ".TYT.",
                "TYGYT",
                ".TYT.",
                "..M..",
            ],
        )
    else:
        cv.stamp(
            x,
            y,
            [
                ".....",
                "..T..",
                ".TYT.",
                ".TLY.",
                ".TTT.",
                "..M..",
            ],
        )


def draw_z_letter(cv: Canvas32, x: int, y: int, big: bool) -> None:
    if big:
        cv.stamp(
            x,
            y,
            [
                "CCCC",
                "..C.",
                ".C..",
                "CCCC",
            ],
        )
    else:
        cv.stamp(
            x,
            y,
            [
                "CCC",
                "..C",
                ".C.",
                "CCC",
            ],
        )


def draw_shadow(cv: Canvas32, x1: int, x2: int, y: int = 30) -> None:
    for x in range(x1, x2 + 1):
        if cv.get(x, y) == ".":
            cv.px(x, y, "D")


# ==================== Row 0: IDLE（端坐摇尾 + 眨眼） ====================
def build_idle(frame: int) -> Canvas32:
    cv = Canvas32()
    bob = -1 if frame in (1, 2) else 0
    # 尾巴摇动轨迹
    tail_variants = [
        [(9, 27), (7, 26), (6, 24), (5, 22), (6, 20), (7, 19)],
        [(9, 27), (7, 26), (5, 24), (4, 22), (4, 20), (5, 18)],
        [(9, 27), (7, 25), (5, 23), (4, 20), (5, 18), (6, 17)],
        [(9, 27), (7, 26), (6, 24), (5, 22), (5, 20), (6, 19)],
    ]
    draw_tail(cv, tail_variants[frame])

    # 圆润端坐身体
    cv.rect(10, 19 + bob, 11, 9 - bob, "A")
    cv.rect(9, 21 + bob, 13, 7 - bob, "A")
    cv.vline(9, 22, 27, "S")
    # 背部小虎斑
    cv.hline(10, 11, 22 + bob, "T")
    cv.hline(10, 11, 25, "T")
    # 奶白胸毛
    cv.rect(14, 20 + bob, 5, 6, "W")
    cv.hline(15, 18, 26, "V")
    # 两只小奶白前爪稳稳落地 y=28..29
    cv.rect(12, 27, 3, 3, "W")
    cv.rect(17, 27, 3, 3, "W")
    cv.px(13, 29, "V")
    cv.px(18, 29, "V")

    eye = "blink" if frame == 2 else "open"
    draw_cat_head(cv, hx=9, hy=8 + bob, eye_mode=eye)
    cv.outline_body()
    draw_shadow(cv, 9, 22, 30)
    return cv


# ==================== Row 1: WALK（向右轻快漫步） ====================
def build_walk(frame: int) -> Canvas32:
    cv = Canvas32()
    bob = -1 if frame in (1, 3) else 0
    # 竖起摇摆的尾巴
    tail_shift = [-1, 0, 1, 0][frame]
    draw_tail(
        cv,
        [
            (7, 21 + bob),
            (6, 19 + bob),
            (5 + tail_shift, 17 + bob),
            (5 + tail_shift, 15 + bob),
            (6 + tail_shift, 13 + bob),
        ],
    )

    # 横向小身体
    cv.rect(7, 19 + bob, 14, 7, "A")
    cv.hline(8, 19, 18 + bob, "B")
    cv.hline(8, 19, 25 + bob, "W")
    # 背部虎斑条
    cv.vline(10, 18 + bob, 20 + bob, "T")
    cv.vline(13, 18 + bob, 20 + bob, "T")
    cv.vline(16, 18 + bob, 20 + bob, "T")

    # 4 帧真实迈步腿部周期
    if frame == 0:
        # 后左退、前右迈
        cv.rect(7, 25, 2, 4, "S")
        cv.px(7, 29, "W")
        cv.rect(10, 26, 2, 4, "A")
        cv.hline(10, 11, 29, "W")
        cv.rect(16, 26, 2, 3, "S")
        cv.rect(19, 25, 2, 4, "A")
        cv.hline(19, 20, 29, "W")
    elif frame == 1:
        # 居中收腿腾空 1px
        cv.rect(9, 25, 2, 4, "A")
        cv.hline(9, 10, 28, "W")
        cv.rect(17, 25, 2, 4, "A")
        cv.hline(17, 18, 28, "W")
    elif frame == 2:
        # 反向迈步
        cv.rect(10, 25, 2, 4, "S")
        cv.px(10, 29, "W")
        cv.rect(7, 26, 2, 4, "A")
        cv.hline(7, 8, 29, "W")
        cv.rect(19, 26, 2, 3, "S")
        cv.rect(16, 25, 2, 4, "A")
        cv.hline(16, 17, 29, "W")
    else:
        cv.rect(8, 25, 2, 4, "A")
        cv.hline(8, 9, 28, "W")
        cv.rect(18, 25, 2, 4, "A")
        cv.hline(18, 19, 28, "W")

    draw_cat_head(cv, hx=13, hy=9 + bob, eye_mode="open")
    cv.outline_body()
    draw_shadow(cv, 7, 22, 30)
    return cv


# ==================== Row 2: TYPING（Bongo Cat 疾速打字） ====================
def build_typing(frame: int) -> Canvas32:
    cv = Canvas32()
    bob = 1 if frame in (1, 3) else 0

    # 兴奋翘尾
    tail_x = 5 if frame % 2 == 0 else 4
    draw_tail(cv, [(9, 24), (7, 22), (tail_x, 19), (tail_x + 1, 16)])

    # 身体
    cv.rect(9, 18 + bob, 13, 8, "A")
    cv.rect(13, 19 + bob, 5, 6, "W")
    cv.hline(10, 11, 21 + bob, "T")

    # 头部（专注打字）
    eye = "happy" if frame == 3 else "open"
    mouth = "focused" if frame in (0, 2) else "smile"
    draw_cat_head(cv, hx=8, hy=7 + bob, eye_mode=eye, mouth_mode=mouth)

    # 迷你键盘（底部前方）
    cv.rect(8, 26, 16, 4, "M")
    cv.hline(9, 22, 26, "K")
    cv.hline(9, 22, 27, "K")
    for kx in (11, 14, 17, 20):
        cv.px(kx, 26, "M")
    # 底部空格键用海洋青点缀（呼应 Airkey Logo）
    cv.hline(13, 18, 28, "C")

    # 左右爪交替狂敲！（加细暖棕边清晰区分奶白胸毛与双爪）
    def draw_bongo_paw(px0: int, py0: int, lifted: bool) -> None:
        if lifted:
            cv.rect(px0, py0, 3, 3, "W")
            cv.px(px0 + 1, py0 + 1, "P")  # 扬起时露出粉色小肉垫！
            cv.hline(px0, px0 + 2, py0 + 3, "S")
        else:
            cv.rect(px0, py0, 4, 2, "W")
            cv.hline(px0, px0 + 3, py0 - 1, "S")

    if frame == 0:
        draw_bongo_paw(8, 19, lifted=True)
        draw_bongo_paw(18, 25, lifted=False)
    elif frame == 1:
        draw_bongo_paw(9, 25, lifted=False)
        draw_bongo_paw(18, 25, lifted=False)
    elif frame == 2:
        draw_bongo_paw(9, 25, lifted=False)
        draw_bongo_paw(19, 19, lifted=True)
    else:
        draw_bongo_paw(8, 20, lifted=True)
        draw_bongo_paw(19, 20, lifted=True)

    cv.outline_body()

    # 独立按键青黄小火花（不加黑边更灵动）
    if frame == 0:
        cv.px(23, 22, "C")
        cv.px(25, 20, "I")
        cv.px(24, 24, "Y")
    elif frame == 1:
        cv.px(7, 23, "Y")
        cv.px(24, 23, "C")
    elif frame == 2:
        cv.px(6, 21, "C")
        cv.px(5, 19, "I")
        cv.px(7, 24, "Y")
    else:
        cv.px(15, 23, "C")
        cv.px(16, 22, "Y")
        cv.px(25, 22, "I")

    draw_shadow(cv, 7, 24, 30)
    return cv


# ==================== Row 3: THINKING（AI 润色思考 + 小灯泡） ====================
def build_thinking(frame: int) -> Canvas32:
    cv = Canvas32()
    draw_tail(cv, [(8, 27), (6, 26), (5, 24), (5, 22), (6, 20)])

    # 端坐身体
    cv.rect(9, 19, 11, 9, "A")
    cv.rect(8, 21, 13, 7, "A")
    cv.rect(13, 20, 5, 6, "W")
    cv.hline(9, 10, 23, "T")
    # 左爪着地、右爪托下巴思考（用暖棕边与白胸清晰分层）
    cv.rect(10, 27, 3, 3, "W")
    cv.rect(16, 27, 3, 3, "W")
    cv.vline(18, 20, 22, "S")
    cv.rect(19, 20, 3, 3, "W")
    cv.px(20, 21, "P")

    eye = "blink" if frame == 3 else "look_up"
    draw_cat_head(cv, hx=7, hy=8, eye_mode=eye, mouth_mode="o" if frame == 2 else "smile")
    cv.outline_body()

    # 右上角悬浮思考气泡 / 发光灯泡
    if frame == 0:
        cv.px(22, 11, "T")
        cv.rect(24, 7, 2, 2, "Y")
    elif frame == 1:
        draw_bulb(cv, 23, 2, bright=False)
    elif frame == 2:
        draw_bulb(cv, 23, 1, bright=True)
    else:
        draw_bulb(cv, 23, 2, bright=True)

    draw_shadow(cv, 8, 21, 30)
    return cv


# ==================== Row 4: HAPPY（开心起跳 + 小红心） ====================
def build_happy(frame: int) -> Canvas32:
    cv = Canvas32()
    lift = [0, -3, -4, -1][frame]

    # 尾巴欢快上扬
    draw_tail(
        cv,
        [
            (9, 25 + lift),
            (7, 23 + lift),
            (5, 20 + lift),
            (4, 17 + lift),
            (5, 15 + lift),
        ],
    )

    # 身体与欢呼小爪
    cv.rect(10, 19 + lift, 11, 8, "A")
    cv.rect(13, 20 + lift, 5, 6, "W")
    if frame in (1, 2):
        # 空中双爪张开
        cv.rect(8, 21 + lift, 2, 3, "W")
        cv.rect(21, 21 + lift, 2, 3, "W")
        cv.rect(11, 27 + lift, 3, 2, "W")
        cv.rect(17, 27 + lift, 3, 2, "W")
    else:
        cv.rect(11, 27 + lift, 3, 3, "W")
        cv.rect(17, 27 + lift, 3, 3, "W")

    draw_cat_head(cv, hx=9, hy=8 + lift, eye_mode="happy", blush=True)
    cv.outline_body()

    # 悬浮粉红爱心 + 金星
    if frame == 0:
        draw_heart(cv, 23, 7, big=False)
    elif frame == 1:
        draw_heart(cv, 23, 2, big=True)
        cv.px(6, 7, "Y")
    elif frame == 2:
        draw_heart(cv, 24, 1, big=True)
        cv.px(5, 5, "Y")
        cv.px(6, 6, "L")
        cv.px(28, 8, "Y")
    else:
        cv.px(25, 3, "H")
        cv.px(27, 5, "P")
        cv.px(6, 8, "Y")

    # 起跳越高影子越短
    if frame in (1, 2):
        draw_shadow(cv, 12, 19, 30)
    else:
        draw_shadow(cv, 9, 22, 30)
    return cv


# ==================== Row 5: SLEEP（蜷成橘猫团子呼吸 + zZ） ====================
def build_sleep(frame: int) -> Canvas32:
    cv = Canvas32()
    breath = -1 if frame in (1, 2) else 0

    # 蓬松橘猫团子身体
    cv.rect(6, 20 + breath, 17, 9 - breath, "A")
    cv.hline(8, 20, 19 + breath, "B")
    cv.hline(7, 21, 20 + breath, "B")
    cv.vline(5, 22 + breath, 27, "A")
    cv.hline(7, 23, 28, "S")
    # 背部三条可爱虎斑
    cv.vline(9, 19 + breath, 22 + breath, "T")
    cv.vline(12, 19 + breath, 22 + breath, "T")
    cv.vline(15, 20 + breath, 22 + breath, "T")

    # 蜷在身前的尾巴与奶白小肉爪
    cv.hline(7, 14, 27, "A")
    cv.hline(8, 12, 28, "T")
    cv.hline(13, 15, 28, "W")
    cv.rect(17, 27, 5, 2, "W")

    # 趴在爪子上的小猫头（右侧）
    hx, hy = 15, 18
    cv.rect(hx + 1, hy + 2, 10, 7, "A")
    cv.hline(hx + 2, hx + 9, hy + 1, "B")
    # 贴耳
    cv.hline(hx + 2, hx + 4, hy, "A")
    cv.px(hx + 3, hy + 1, "P")
    cv.hline(hx + 7, hx + 9, hy, "A")
    cv.px(hx + 8, hy + 1, "P")
    # 奶白嘴与甜美闭眼
    cv.hline(hx + 4, hx + 8, hy + 6, "W")
    cv.hline(hx + 3, hx + 9, hy + 7, "W")
    cv.px(hx + 6, hy + 6, "P")
    cv.hline(hx + 2, hx + 4, hy + 5, "E")
    cv.hline(hx + 7, hx + 9, hy + 5, "E")
    cv.px(hx + 2, hy + 6, "P")
    cv.px(hx + 9, hy + 6, "P")

    cv.outline_body()

    # 海洋青漂浮 z / Z
    if frame == 0:
        draw_z_letter(cv, 22, 12, big=False)
    elif frame == 1:
        draw_z_letter(cv, 24, 8, big=False)
    elif frame == 2:
        draw_z_letter(cv, 25, 4, big=True)
        cv.px(21, 13, "I")
    else:
        draw_z_letter(cv, 26, 2, big=False)

    draw_shadow(cv, 5, 25, 30)
    return cv


# ==================== Row 6: ALERT（竖耳炸毛 + 感叹号） ====================
def build_alert(frame: int) -> Canvas32:
    cv = Canvas32()
    hop = -1 if frame in (0, 2) else 0

    # 竖起炸毛尾巴
    tx = 5 if frame % 2 == 0 else 4
    cv.rect(tx, 14 + hop, 3, 10, "A")
    cv.hline(tx, tx + 2, 17 + hop, "T")
    cv.hline(tx, tx + 2, 20 + hop, "T")
    cv.hline(tx, tx + 2, 13 + hop, "W")
    cv.rect(tx + 2, 23 + hop, 3, 3, "A")

    # 紧绷坐姿身体
    cv.rect(10, 19 + hop, 11, 9, "A")
    cv.rect(13, 20 + hop, 5, 6, "W")
    cv.rect(11, 27 + hop, 3, 3, "W")
    cv.rect(17, 27 + hop, 3, 3, "W")

    draw_cat_head(cv, hx=9, hy=8 + hop, eye_mode="wide", ear_mode="perk", mouth_mode="o", blush=False)
    cv.outline_body()

    # 头顶醒目跳动感叹号 !
    ey = 0 if frame % 2 == 0 else 1
    excl_c = "H" if frame in (0, 2) else "Y"
    cv.rect(15, ey, 2, 4, excl_c)
    cv.rect(15, ey + 5, 2, 1, excl_c)

    draw_shadow(cv, 9, 22, 30)
    return cv


# ==================== Row 7: DRAGGED（拎起后颈垂爪晃荡） ====================
def build_dragged(frame: int) -> Canvas32:
    cv = Canvas32()
    sway = [-1, 0, 1, 0][frame]
    kick = -1 if frame == 3 else (1 if frame == 1 else 0)

    # 尾巴清晰弯向左侧摆动（不与后腿粘连）
    draw_tail(
        cv,
        [
            (10, 22),
            (8, 23),
            (6 + sway, 22),
            (5 + sway, 20),
            (6 + sway, 18),
        ],
    )

    # 拉长下垂的小身子
    cv.rect(12, 15, 9, 10, "A")
    cv.rect(14, 16, 5, 8, "W")
    cv.hline(12, 13, 18, "T")
    cv.hline(19, 20, 18, "T")
    cv.hline(12, 13, 21, "T")

    # 垂在两侧微晃的小前爪（带淡影分隔）
    cv.rect(9 + sway, 17, 3, 3, "W")
    cv.px(10 + sway, 18, "P")
    cv.rect(21 + sway, 17, 3, 3, "W")
    cv.px(22 + sway, 18, "P")

    # 悬空清晰分开的小后腿（左右交替踢腿）
    cv.rect(12 + sway, 25 + kick, 3, 4, "A")
    cv.hline(12 + sway, 14 + sway, 28 + kick, "W")
    cv.rect(18 + sway, 25 - kick, 3, 4, "A")
    cv.hline(18 + sway, 20 + sway, 28 - kick, "W")

    # 拎起时的无辜飞机耳大头
    eye = "blink" if frame == 2 else "wide"
    draw_cat_head(cv, hx=9, hy=4, eye_mode=eye, ear_mode="airplane", mouth_mode="o", blush=True)
    cv.outline_body()

    # 轻晃动感小波纹
    if frame == 0:
        cv.px(24, 26, "C")
        cv.px(25, 25, "I")
    elif frame == 2:
        cv.px(8, 27, "C")
        cv.px(7, 26, "I")
    return cv


def build_sheet_rgba() -> bytes:
    builders = [
        build_idle,
        build_walk,
        build_typing,
        build_thinking,
        build_happy,
        build_sleep,
        build_alert,
        build_dragged,
    ]
    assert len(builders) == ROWS
    buf = bytearray(SHEET_W * SHEET_H * 4)
    for row_idx, fn in enumerate(builders):
        for col_idx in range(COLS):
            cv = fn(col_idx)
            ox = col_idx * FRAME_W
            oy = row_idx * FRAME_H
            for y in range(FRAME_H):
                for x in range(FRAME_W):
                    r, g, b, a = PALETTE[cv.grid[y][x]]
                    pos = ((oy + y) * SHEET_W + (ox + x)) * 4
                    buf[pos : pos + 4] = bytes((r, g, b, a))
    return bytes(buf)


def encode_png(width: int, height: int, rgba: bytes) -> bytes:
    """纯标准库无损 RGBA PNG 编码器"""
    def chunk(tag: bytes, data: bytes) -> bytes:
        crc = zlib.crc32(tag + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", crc)

    raw_rows = bytearray()
    stride = width * 4
    for y in range(height):
        raw_rows.append(0)  # Filter type 0 (None)
        raw_rows.extend(rgba[y * stride : (y + 1) * stride])

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    idat = zlib.compress(bytes(raw_rows), level=9)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", idat) + chunk(b"IEND", b"")


def write_preview(path: Path, rgba: bytes, scale: int = 4) -> None:
    """生成浅色 + 纯黑 OLED 双背景放大拼接预览图，便于肉眼检视"""
    gap = 12
    pw = SHEET_W * scale * 2 + gap * 3
    ph = SHEET_H * scale + gap * 2
    out = bytearray(pw * ph * 4)

    def fill_bg(x0: int, y0: int, w: int, h: int, bg: tuple[int, int, int]) -> None:
        for yy in range(y0, y0 + h):
            for xx in range(x0, x0 + w):
                p = (yy * pw + xx) * 4
                out[p : p + 4] = bytes((bg[0], bg[1], bg[2], 255))

    # 背景底灰
    fill_bg(0, 0, pw, ph, (140, 150, 165))
    # 左：Airkey 海洋青浅色背景 (#F6F9FC)
    left_x, top_y = gap, gap
    fill_bg(left_x, top_y, SHEET_W * scale, SHEET_H * scale, (246, 249, 252))
    # 右：Airkey 纯黑 OLED 背景 (#000000)
    right_x = gap * 2 + SHEET_W * scale
    fill_bg(right_x, top_y, SHEET_W * scale, SHEET_H * scale, (0, 0, 0))

    for sy in range(SHEET_H):
        for sx in range(SHEET_W):
            sp = (sy * SHEET_W + sx) * 4
            sr, sg, sb, sa = rgba[sp], rgba[sp + 1], rgba[sp + 2], rgba[sp + 3]
            if sa == 0:
                continue
            alpha = sa / 255.0
            for base_x, bg in ((left_x, (246, 249, 252)), (right_x, (0, 0, 0))):
                rr = int(sr * alpha + bg[0] * (1.0 - alpha))
                gg = int(sg * alpha + bg[1] * (1.0 - alpha))
                bb = int(sb * alpha + bg[2] * (1.0 - alpha))
                for dy in range(scale):
                    for dx in range(scale):
                        dp = ((top_y + sy * scale + dy) * pw + (base_x + sx * scale + dx)) * 4
                        out[dp : dp + 4] = bytes((rr, gg, bb, 255))

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(encode_png(pw, ph, bytes(out)))


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate or verify Airkey pixel orange cat sprite sheet.")
    parser.add_argument("--check", action="store_true", help="Verify checked-in sheet.png matches generator output.")
    parser.add_argument("--preview", type=Path, default=None, help="Optional upscaled dual-theme preview PNG path.")
    args = parser.parse_args()

    rgba = build_sheet_rgba()
    png_bytes = encode_png(SHEET_W, SHEET_H, rgba)

    if args.preview is not None:
        write_preview(args.preview, rgba, scale=4)
        print(f"[PREVIEW] wrote {args.preview}")

    if args.check:
        if not OUT_PNG.exists():
            print(f"[FAIL] missing {OUT_PNG}", file=sys.stderr)
            return 1
        actual = OUT_PNG.read_bytes()
        if actual != png_bytes:
            print(f"[FAIL] {OUT_PNG} is out of sync with scripts/gen_pixel_pet_sprites.py", file=sys.stderr)
            return 1
        print(f"[OK] {OUT_PNG} matches ({len(png_bytes)} bytes)")
        return 0

    OUT_PNG.parent.mkdir(parents=True, exist_ok=True)
    OUT_PNG.write_bytes(png_bytes)
    print(f"[OK] wrote {OUT_PNG} ({len(png_bytes)} bytes, {SHEET_W}x{SHEET_H})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
