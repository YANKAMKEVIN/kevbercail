#!/usr/bin/env python3
"""Icône, écran de démarrage et visuels de Enclos du berger, dessinés en SVG puis rendus par Chromium.

    python3 outils/icone.py     # régénère les icônes Android et iOS (déterministe)

L'icône est le visage de Wouri, le chien de berger (le même dessin que dans le jeu, voir
ui/components/Mascot.kt et MascotHead.kt), en très gros plan devant une clôture de pré : pas de texte,
lisible à 48 px. La variante de saison (fin d'année) le coiffe d'un bonnet aux bandes vertes, or et
rouges, avec une étoile.
"""
import json
import pathlib
import subprocess
import sys
import tempfile

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "androidApp/src/main/res"
IOS = ROOT / "iosApp/iosApp/Assets.xcassets"
VITRINE = ROOT / "vitrine"

FUR = "#B0703A"
FUR_DARK = "#3B2A20"
WOOL = "#FFFDF6"
SUN = "#FFC23A"
SUN_DEEP = "#D7900D"
RED = "#C0392B"
GREEN = "#2F7D4F"
POST = "#5C3820"
RAIL_LIGHT = "#C48C55"
GRASS = "#B5D486"
GRASS_DEEP = "#8DB85E"
GRASS_LINE = "#D3E8B0"
CREAM = "#F7EFD9"


def bonnet() -> str:
    """Bonnet de fin d'année : rouge, bandes vertes et or, bord blanc et une étoile au sommet."""
    dome = "M27 21C27 -1 73 -1 73 21Z"
    return (
        f'<defs><clipPath id="b"><path d="{dome}"/></clipPath></defs>'
        f'<path d="{dome}" fill="{RED}"/>'
        f'<g clip-path="url(#b)"><rect x="20" y="8" width="60" height="3.6" fill="{GREEN}"/>'
        f'<rect x="20" y="13.5" width="60" height="3.6" fill="{SUN}"/></g>'
        f'<rect x="24" y="17" width="52" height="6.5" rx="3.25" fill="{WOOL}"/>'
        '<path d="M50 -4l2 4.1 4.5.6-3.3 3.1.9 4.4-4.1-2.2-4.1 2.2.9-4.4-3.3-3.1 4.5-.6z" fill="#FFF3C4"/>'
    )


def oreilles() -> str:
    return (
        f'<ellipse cx="25" cy="27" rx="7" ry="13" fill="{FUR_DARK}" transform="rotate(18 28 18)"/>'
        f'<ellipse cx="75" cy="27" rx="7" ry="13" fill="{FUR_DARK}" transform="rotate(-18 72 18)"/>'
    )


def tete(saison: bool = False) -> str:
    """La tête de Wouri, repère de 100 x 100 (mêmes cotes que MascotHead.kt, humeur joyeuse)."""
    eyes = "".join(
        f'<circle cx="{x}" cy="29" r="5.6" fill="#fff"/><circle cx="{x}" cy="29.5" r="3.4" fill="{FUR_DARK}"/>'
        f'<circle cx="{x - 1.2}" cy="28.2" r="1.2" fill="#fff"/>'
        for x in (39, 61)
    )
    return (
        oreilles()
        + f'<ellipse cx="50" cy="35" rx="26" ry="23" fill="{FUR_DARK}"/><ellipse cx="50" cy="35" rx="24.5" ry="21.5" fill="{FUR}"/>'
        f'<path d="M47 14H53L58 40H42Z" fill="{WOOL}"/>'
        f'<ellipse cx="50" cy="45.5" rx="14" ry="9.5" fill="{WOOL}"/>'
        f'<ellipse cx="50" cy="40.75" rx="5.5" ry="3.75" fill="{FUR_DARK}"/><circle cx="47.5" cy="38.6" r="1.3" fill="#fff" opacity=".6"/>'
        f'<path d="M42 45Q46 49 50 45Q54 49 58 45" stroke="{FUR_DARK}" stroke-width="1.8" fill="none" stroke-linecap="round"/>'
        f'<ellipse cx="50" cy="50" rx="2.5" ry="3" fill="{RED}" opacity=".75"/>'
        + (bonnet() if saison else "")
        + eyes
        + f'<circle cx="33" cy="41" r="3.5" fill="{RED}" opacity=".22"/><circle cx="67" cy="41" r="3.5" fill="{RED}" opacity=".22"/>'
    )


def foulard() -> str:
    dots = "".join(f'<circle cx="{36 + i * 7}" cy="55.5" r=".9" fill="{GREEN}"/>' for i in range(5))
    return (
        f'<rect x="30" y="52" width="40" height="8" rx="4" fill="{SUN_DEEP}"/>'
        f'<rect x="31" y="52.5" width="38" height="6" rx="3" fill="{SUN}"/>'
        f'<path d="M44 57H56L50 68Z" fill="{SUN_DEEP}"/>' + dots
    )


def wouri(saison: bool = False) -> str:
    """Wouri en entier, assis : queue en panache, corps, poitrail blanc, foulard, tête, pattes."""
    return (
        '<ellipse cx="50" cy="94" rx="34" ry="4" fill="#301808" opacity=".2"/>'
        f'<g transform="rotate(-35 72 80)"><ellipse cx="75" cy="75" rx="7" ry="13" fill="{FUR_DARK}"/>'
        f'<ellipse cx="75" cy="74.5" rx="5.5" ry="11.5" fill="{FUR}"/><circle cx="75" cy="66" r="4" fill="{WOOL}"/></g>'
        f'<ellipse cx="50" cy="71" rx="27" ry="23" fill="{FUR_DARK}"/><ellipse cx="50" cy="70.5" rx="25" ry="21" fill="{FUR}"/>'
        f'<ellipse cx="50" cy="71" rx="14" ry="17" fill="{WOOL}"/>'
        f'<ellipse cx="34" cy="88.5" rx="10" ry="4.5" fill="{FUR_DARK}"/><ellipse cx="66" cy="88.5" rx="10" ry="4.5" fill="{FUR_DARK}"/>'
        f'<ellipse cx="33.5" cy="88.25" rx="7.5" ry="3.25" fill="{WOOL}"/><ellipse cx="66.5" cy="88.25" rx="7.5" ry="3.25" fill="{WOOL}"/>'
        + foulard()
        + tete(saison)
        + f'<path d="M42 72V86M58 72V86" stroke="{FUR}" stroke-width="8" stroke-linecap="round"/>'
        f'<circle cx="42" cy="88" r="5" fill="{WOOL}"/><circle cx="58" cy="88" r="5" fill="{WOOL}"/>'
    )


def fond(shape: str) -> str:
    """Fond de pré en dégradé, plus clair derrière Wouri."""
    return (
        '<defs><radialGradient id="g" cx="50%" cy="42%" r="70%">'
        f'<stop offset="0" stop-color="{GRASS_LINE}"/><stop offset=".55" stop-color="{GRASS}"/>'
        f'<stop offset="1" stop-color="{GRASS_DEEP}"/></radialGradient></defs>'
        + shape
    )


def cloture() -> str:
    """Deux perches de bois entre deux piquets, au bas de l'icône : l'enclos."""
    rails = "".join(
        f'<rect x="-2" y="{y}" width="104" height="4.2" rx="2.1" fill="{POST}"/>'
        f'<rect x="-2" y="{y + 1.1}" width="104" height="1.6" rx=".8" fill="{RAIL_LIGHT}"/>'
        for y in (76, 86)
    )
    posts = "".join(f'<rect x="{x}" y="70" width="7" height="32" rx="2.5" fill="{POST}"/>' for x in (9, 84))
    return rails + posts


def svg(inner: str) -> str:
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{inner}</svg>'


def pose(scale: float, saison: bool = False, dy: float = 0.0) -> str:
    """Wouri en entier, centré, à l'échelle [scale] du canevas."""
    off = 50 * (1 - scale)
    return f'<g transform="translate({off} {off + dy}) scale({scale})">{wouri(saison)}</g>'


def visage(scale: float, saison: bool = False) -> str:
    """Gros plan sur la tête de Wouri (centre de la tête au centre du canevas)."""
    return f'<g transform="translate({50 - 50 * scale} {52 - 33 * scale}) scale({scale})">{tete(saison)}</g>'


def icone(saison: bool = False) -> str:
    coins = '<defs><clipPath id="r"><rect width="100" height="100" rx="22"/></clipPath></defs>'
    return svg(fond('<rect width="100" height="100" rx="22" fill="url(#g)"/>') + coins + f'<g clip-path="url(#r)">{cloture()}</g>' + visage(1.38, saison))


def premier_plan() -> str:
    """Icône adaptative : la tête de Wouri dans la zone sûre (66 % du canevas), fond fourni par le système."""
    return svg(visage(0.95))


def arriere_plan() -> str:
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>'))


def demarrage() -> str:
    """Écran de démarrage du système : Wouri seul, dans le disque central du canevas."""
    return svg(pose(0.5, dy=0.8))


def plein() -> str:
    """Icône iOS : carré plein (le système arrondit les coins)."""
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>') + cloture() + visage(1.3))


def rendre(jobs: list[tuple[str, int, pathlib.Path]]) -> None:
    with tempfile.TemporaryDirectory() as tmp:
        plan = []
        for i, (markup, size, out) in enumerate(jobs):
            plan.append({"svg": markup, "taille": size, "sortie": f"{tmp}/{i}.png"})
        spec = pathlib.Path(tmp) / "travaux.json"
        spec.write_text(json.dumps(plan))
        subprocess.run(["node", str(ROOT / "outils/rendre.js"), str(spec)], check=True)
        for i, (_, _, out) in enumerate(jobs):
            out.parent.mkdir(parents=True, exist_ok=True)
            image = Image.open(f"{tmp}/{i}.png").convert("RGBA")
            if out.suffix == ".webp":
                image.save(out, "WEBP", quality=92, method=6)
            elif out.name.startswith("AppIcon"):
                flat = Image.new("RGB", image.size, GRASS_DEEP)
                flat.paste(image, mask=image.split()[3])
                flat.save(out, "PNG", optimize=True)
            else:
                image.save(out, "PNG", optimize=True)


DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

if __name__ == "__main__":
    jobs = []
    for name, k in DENSITIES.items():
        jobs.append((premier_plan(), round(108 * k), RES / f"mipmap-{name}/ic_launcher_foreground.webp"))
        jobs.append((demarrage(), round(288 * k), RES / f"drawable-{name}/splash_icon.webp"))
    jobs.append((plein(), 1024, IOS / "AppIcon.appiconset/AppIcon-512@2x.png"))
    for i, size in enumerate((200, 400, 600), start=1):
        jobs.append((svg(pose(0.9)), size, IOS / f"Splash.imageset/splash-{i}x.png"))
    jobs.append((icone(), 512, VITRINE / "icone-512.png"))
    jobs.append((icone(), 48, VITRINE / "icone-48.png"))
    jobs.append((icone(saison=True), 512, VITRINE / "icone-saison-512.png"))
    jobs.append((icone(saison=True), 48, VITRINE / "icone-saison-48.png"))
    rendre(jobs)
    print(f"{len(jobs)} images écrites")
