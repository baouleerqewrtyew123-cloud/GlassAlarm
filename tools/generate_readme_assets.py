#!/usr/bin/env python3
"""Generates Crimson Glass README artwork for GlassAlarm (no external dependencies).

Run from the repository root:
    python3 tools/generate_readme_assets.py
"""
from __future__ import annotations

from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
ASSETS.mkdir(exist_ok=True)

ACCENT = "#ff8fa3"
ACCENT_DEEP = "#ff4d6d"
MUTED = "#bba9ad"
MONO = "ui-monospace, 'JetBrains Mono', 'SF Mono', Consolas, monospace"
SANS = "'Segoe UI', -apple-system, BlinkMacSystemFont, 'Helvetica Neue', Arial, sans-serif"


def pill(x: float, y: float, text: str, size: float = 18.0, h: float = 46.0) -> str:
    w = len(text) * size * 0.61 + 44
    return (
        f'<rect x="{x:.1f}" y="{y:.1f}" width="{w:.1f}" height="{h}" rx="{h/2:.1f}" '
        f'fill="{ACCENT}" fill-opacity=".15" stroke="{ACCENT}" stroke-opacity=".55" stroke-width="1.3"/>'
        f'<text x="{x + w/2:.1f}" y="{y + h*0.65:.1f}" text-anchor="middle" font-family="{SANS}" '
        f'font-size="{size}" font-weight="600" fill="#f5eef0">{text}</text>'
    )


def wave_bars(x: float, y: float, width: float, height: float, color: str) -> str:
    """Simple deterministic waveform bars."""
    import math
    bars = []
    count = 34
    step = width / count
    for i in range(count):
        v = (math.sin(i * 0.7) * 0.5 + 0.5) * (0.35 + 0.65 * math.sin(math.pi * i / (count - 1)))
        bh = max(2.0, height * v)
        bx = x + i * step
        by = y + (height - bh) / 2
        bars.append(
            f'<rect x="{bx:.1f}" y="{by:.1f}" width="{max(1.6, step*0.45):.1f}" height="{bh:.1f}" '
            f'rx="1.2" fill="{color}" opacity="{0.35 + 0.45*(i%5)/5:.2f}"/>'
        )
    return "".join(bars)


def hero(lang: str) -> str:
    ru = lang == "ru"
    eyebrow = "БУДИЛЬНИК ANDROID · МИССИИ · АНАЛИЗ СНА" if ru else "ANDROID ALARM CLOCK · MISSIONS · SLEEP ANALYSIS"
    sub1 = "Просыпайтесь по своим правилам." if ru else "Wake up on your terms."
    sub2 = "Миссии, свой ИИ-ключ, фон будильника на весь экран" if ru else "Missions, your own AI key, full-screen alarm background"
    sub3 = "Default + Liquid Glass · полностью локально · GPL-3.0" if ru else "Default + Liquid Glass · fully local · GPL-3.0"
    phone_title = "Поиск предметов дома" if ru else "Find items at home"
    phone_sub = "Зубная паста · Ключи · Кружка" if ru else "Toothpaste · Keys · Cup"
    phone_btn = "Выполнить 3 миссии" if ru else "Complete 3 missions"
    alarm_label = "Пора вставать" if ru else "Time to get up"
    sleep_title = "Анализ звуков сна" if ru else "Sleep sound analysis"
    sleep_sub = "Храп 2 · Голос/стон 1 · Громкий 4" if ru else "Snore 2 · Voice 1 · Loud 4"
    badges = (
        ["DEFAULT + LIQUID GLASS", "МИССИИ С ИИ", "GPL-3.0"]
        if ru
        else ["DEFAULT + LIQUID GLASS", "AI MISSIONS", "GPL-3.0"]
    )
    badge_svg = []
    bx = 62.0
    for b in badges:
        badge_svg.append(pill(bx, 468, b, 16.5, 42))
        bx += len(b) * 16.5 * 0.61 + 44 + 14
    badge_svg = "".join(badge_svg)

    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="1280" height="600" viewBox="0 0 1280 600" fill="none" role="img" aria-label="GlassAlarm — Android alarm clock with missions, sleep analysis and Liquid Glass style">
<defs>
<linearGradient id="hbg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#2a1a21"/><stop offset=".55" stop-color="#151013"/><stop offset="1" stop-color="#100c0e"/></linearGradient>
<linearGradient id="gglass" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".07"/><stop offset="1" stop-color="#fff" stop-opacity=".02"/></linearGradient>
<linearGradient id="gglassStroke" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".5"/><stop offset=".32" stop-color="#fff" stop-opacity=".09"/><stop offset="1" stop-color="#fff" stop-opacity=".2"/></linearGradient>
<linearGradient id="htitle" gradientUnits="userSpaceOnUse" x1="60" y1="120" x2="720" y2="225"><stop offset="0" stop-color="#fff"/><stop offset=".55" stop-color="#f3e6e9"/><stop offset="1" stop-color="#ff8fa3"/></linearGradient>
<linearGradient id="btn" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#ff4d6d"/><stop offset="1" stop-color="#ff8fa3"/></linearGradient>
<filter id="hblur" x="-80%" y="-80%" width="260%" height="260%"><feGaussianBlur stdDeviation="82"/></filter>
<filter id="hdrop" x="-25%" y="-25%" width="150%" height="165%"><feGaussianBlur in="SourceAlpha" stdDeviation="9" result="b"/><feOffset in="b" dx="0" dy="12" result="o"/><feFlood flood-color="#0a0607" flood-opacity=".58" result="c"/><feComposite in="c" in2="o" operator="in" result="s"/><feMerge><feMergeNode in="s"/><feMergeNode in="SourceGraphic"/></feMerge></filter>
<clipPath id="hround"><rect x="0" y="0" width="1280" height="600" rx="28"/></clipPath>
</defs>
<rect width="1280" height="600" rx="28" fill="url(#hbg)"/>
<circle cx="1120" cy="20" r="220" fill="#ff8fa3" opacity=".30" filter="url(#hblur)" clip-path="url(#hround)"><animate attributeName="opacity" values=".30;.44;.30" dur="7s" repeatCount="indefinite"/></circle>
<circle cx="980" cy="590" r="180" fill="#ffb3c1" opacity=".26" filter="url(#hblur)" clip-path="url(#hround)"><animate attributeName="opacity" values=".26;.40;.26" dur="9s" begin="1.2s" repeatCount="indefinite"/></circle>
<circle cx="60" cy="590" r="170" fill="#ffb3c1" opacity=".10" filter="url(#hblur)" clip-path="url(#hround)"/>
<rect x="16" y="16" width="1248" height="568" rx="22" fill="url(#gglass)" stroke="url(#gglassStroke)" stroke-width="1.4"/>
<rect x="56" y="17.5" width="480" height="1.4" rx=".7" fill="#fff" opacity=".32"/>
<text x="62" y="92" font-family="{MONO}" font-size="25" letter-spacing="2.4" fill="{ACCENT}">{eyebrow}</text>
<g filter="url(#hdrop)"><text x="58" y="208" font-family="{SANS}" font-size="122" font-weight="800" letter-spacing="-1.5" fill="url(#htitle)">GlassAlarm</text></g>
<rect x="62" y="234" width="104" height="5" rx="2.5" fill="{ACCENT}" opacity=".75"/>
<text x="62" y="294" font-family="{SANS}" font-size="36" font-weight="600" fill="#f5eef0">{sub1}</text>
<text x="62" y="344" font-family="{SANS}" font-size="28" fill="{MUTED}">{sub2}</text>
<text x="62" y="390" font-family="{SANS}" font-size="25" fill="{MUTED}">{sub3}</text>
{wave_bars(62, 414, 420, 28, ACCENT)}
{badge_svg}
<!-- floating sleep analysis card -->
<g filter="url(#hdrop)">
<rect x="630" y="410" width="284" height="150" rx="26" fill="#140c0f" fill-opacity=".78" stroke="url(#gglassStroke)" stroke-width="1.4"/>
<rect x="630" y="410" width="284" height="150" rx="26" fill="url(#gglass)"/>
</g>
<circle cx="664" cy="444" r="17" fill="{ACCENT}" fill-opacity=".16" stroke="{ACCENT}" stroke-opacity=".5" stroke-width="1.2"/>
<path d="M664 434 A10 10 0 1 1 654 444" stroke="{ACCENT}" stroke-width="2.2" stroke-linecap="round" fill="none"/>
<text x="690" y="444" font-family="{SANS}" font-size="18" font-weight="700" fill="#f5eef0">{sleep_title}</text>
<text x="650" y="474" font-family="{SANS}" font-size="14.5" fill="{MUTED}">{sleep_sub}</text>
{wave_bars(650, 488, 240, 32, ACCENT)}
<rect x="650" y="530" width="240" height="14" rx="7" fill="#fff" fill-opacity=".07"/>
<rect x="650" y="530" width="156" height="14" rx="7" fill="{ACCENT_DEEP}" fill-opacity=".8"/>

<!-- phone mockup -->
<g transform="rotate(-4 1082 312)" filter="url(#hdrop)">
<rect x="932" y="74" width="292" height="500" rx="44" fill="#140c0f" fill-opacity=".86" stroke="url(#gglassStroke)" stroke-width="1.7"/>
<rect x="932" y="74" width="292" height="500" rx="44" fill="url(#gglass)"/>
<rect x="948" y="90" width="260" height="468" rx="34" fill="#0b0709" fill-opacity=".72" stroke="#fff" stroke-opacity=".08"/>
<circle cx="1190" cy="112" r="72" fill="{ACCENT_DEEP}" opacity=".16" filter="url(#hblur)" clip-path="url(#hround)"/>
<rect x="972" y="112" width="72" height="26" rx="13" fill="{ACCENT}" fill-opacity=".18" stroke="{ACCENT}" stroke-opacity=".5"/>
<text x="985" y="130" font-family="{MONO}" font-size="11.5" font-weight="700" letter-spacing="1.2" fill="{ACCENT}">ALARM</text>
<text x="1168" y="130" text-anchor="end" font-family="{MONO}" font-size="12" fill="#fff" fill-opacity=".55">07:00</text>
<text x="972" y="204" font-family="{SANS}" font-size="62" font-weight="800" fill="#fff">07:00</text>
<text x="974" y="232" font-family="{SANS}" font-size="18" fill="{ACCENT}">{alarm_label}</text>
<rect x="972" y="254" width="216" height="120" rx="22" fill="{ACCENT}" fill-opacity=".10" stroke="{ACCENT}" stroke-opacity=".45" stroke-width="1.2"/>
<rect x="988" y="270" width="40" height="40" rx="13" fill="#ffc857" fill-opacity=".16" stroke="#ffc857" stroke-opacity=".45"/>
<path d="M1008 280 L1011.5 289 L1020.5 292.5 L1011.5 296 L1008 305 L1004.5 296 L995.5 292.5 L1004.5 289 Z" fill="#ffc857"/>
<text x="1040" y="290" font-family="{SANS}" font-size="17" font-weight="700" fill="#f5eef0">{phone_title}</text>
<text x="1040" y="311" font-family="{SANS}" font-size="12.5" fill="{MUTED}">{phone_sub}</text>
<rect x="988" y="328" width="58" height="24" rx="12" fill="#ffc857" fill-opacity=".16"/><text x="1017" y="344" text-anchor="middle" font-family="{MONO}" font-size="10.5" fill="#ffc857">BEST</text>
<rect x="1054" y="328" width="54" height="24" rx="12" fill="#fff" fill-opacity=".08"/><text x="1081" y="344" text-anchor="middle" font-family="{MONO}" font-size="10.5" fill="#fff" fill-opacity=".75">AI</text>
<rect x="1116" y="328" width="56" height="24" rx="12" fill="#fff" fill-opacity=".08"/><text x="1144" y="344" text-anchor="middle" font-family="{MONO}" font-size="10.5" fill="#fff" fill-opacity=".75">QR</text>
<rect x="972" y="392" width="216" height="64" rx="20" fill="#fff" fill-opacity=".055" stroke="url(#gglassStroke)"/>
<circle cx="1004" cy="424" r="17" fill="{ACCENT}" fill-opacity=".16" stroke="{ACCENT}" stroke-opacity=".5"/>
<path d="M997 424 L1002 429 L1012 418" stroke="{ACCENT}" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" fill="none"/>
<text x="1030" y="422" font-family="{SANS}" font-size="14.5" font-weight="600" fill="#f5eef0">Color tiles</text>
<text x="1030" y="441" font-family="{SANS}" font-size="11.5" fill="{MUTED}">3 × 3 tiles · done</text>
<rect x="972" y="466" width="216" height="44" rx="22" fill="url(#btn)"/>
<text x="1080" y="494" text-anchor="middle" font-family="{SANS}" font-size="15.5" font-weight="700" fill="#fff">{phone_btn}</text>
<rect x="1010" y="532" width="140" height="5" rx="2.5" fill="#fff" fill-opacity=".25"/>
</g>
</svg>'''


def divider() -> str:
    return '''<svg xmlns="http://www.w3.org/2000/svg" width="1280" height="28" fill="none" viewBox="0 0 1280 28"><defs><linearGradient id="a" x1="120" x2="596" y1="14" y2="14" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ff4d6d" stop-opacity="0"/><stop offset=".5" stop-color="#ff4d6d" stop-opacity=".75"/><stop offset="1" stop-color="#ff4d6d" stop-opacity="0"/></linearGradient><linearGradient id="b" x1="684" x2="1160" y1="14" y2="14" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ff8fa3" stop-opacity="0"/><stop offset=".5" stop-color="#ff8fa3" stop-opacity=".75"/><stop offset="1" stop-color="#ff8fa3" stop-opacity="0"/></linearGradient></defs><rect width="476" height="1.5" x="120" y="13.25" fill="url(#a)" rx=".75"/><rect width="476" height="1.5" x="684" y="13.25" fill="url(#b)" rx=".75"/><circle cx="640" cy="14" r="4" fill="#ff4d6d" fill-opacity=".85"/><circle cx="640" cy="14" r="12" stroke="#ff4d6d" stroke-opacity=".35"/></svg>'''


for lang in ("en", "ru"):
    (ASSETS / f"hero-{lang}.svg").write_text(hero(lang), encoding="utf-8")
(ASSETS / "divider.svg").write_text(divider(), encoding="utf-8")
print("Generated assets:", sorted(p.name for p in ASSETS.iterdir()))
