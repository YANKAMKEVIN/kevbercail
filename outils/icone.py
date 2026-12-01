#!/usr/bin/env python3
"""Icône, écran de démarrage et visuels de Enclos du berger, dessinés en SVG puis rendus par Chromium.

    python3 outils/icone.py     # régénère les icônes Android et iOS (déterministe)

L'icône est le visage de Kossi, le castor bâtisseur (le même dessin que dans le jeu, voir
ui/components/Mascot.kt), en très gros plan sur l'eau : pas de texte, lisible à 48 px. La variante de
saison (fin d'année) lui tresse un casque aux bandes vertes, or et rouges, avec une étoile.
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

INK = "#4A2B1A"
FUR = "#8A5A36"
FUR_LIGHT = "#D9AE80"
WOOD_DARK = "#63361A"
WOOD_LIGHT = "#CB8D55"
SUN = "#FFC53D"
SUN_DEEP = "#D98A0B"
WATER = "#9ED6DC"
WATER_DEEP = "#3E95A6"
CREAM = "#F6ECD6"


def casque(saison: bool) -> str:
    """Le casque de chantier jaune ; en saison, tressé de bandes vertes, or et rouges avec une étoile."""
    base = (
        f'<path d="M25 27C26 6 74 6 75 27Z" fill="{SUN}"/>'
        f'<rect x="20" y="25" width="60" height="5.5" rx="2.75" fill="{SUN_DEEP}"/>'
        f'<rect x="46" y="9" width="8" height="17" rx="3" fill="{SUN_DEEP}"/>'
    )
    if not saison:
        return base
    return (
        '<defs><clipPath id="c"><path d="M25 27C26 6 74 6 75 27Z"/></clipPath></defs>'
        f'<path d="M25 27C26 6 74 6 75 27Z" fill="{SUN}"/>'
        '<g clip-path="url(#c)">'
        '<rect x="20" y="12" width="60" height="4" fill="#2E7A50"/><rect x="20" y="19" width="60" height="4" fill="#B93228"/>'
        '</g>'
        f'<rect x="20" y="25" width="60" height="5.5" rx="2.75" fill="#2E7A50"/>'
        '<path d="M50 3l1.8 3.7 4 .5-3 2.8.8 4-3.6-2-3.6 2 .8-4-3-2.8 4-.5z" fill="#FFF3C4"/>'
    )


def tete(saison: bool = False) -> str:
    """La tête de Kossi, repère de 100 x 100 (mêmes cotes que Mascot.kt, humeur joyeuse)."""
    eyes = "".join(
        f'<circle cx="{x}" cy="34" r="6" fill="#fff"/><circle cx="{x}" cy="34.5" r="3.4" fill="{INK}"/>'
        f'<circle cx="{x - 1.2}" cy="33.2" r="1.2" fill="#fff"/>'
        for x in (39, 61)
    )
    return (
        f'<circle cx="29" cy="20" r="7" fill="{WOOD_DARK}"/><circle cx="71" cy="20" r="7" fill="{WOOD_DARK}"/>'
        f'<circle cx="50" cy="38" r="27" fill="{WOOD_DARK}"/><circle cx="50" cy="38" r="25.5" fill="{FUR}"/>'
        + casque(saison)
        + f'<ellipse cx="50" cy="50.5" rx="14" ry="9.5" fill="{FUR_LIGHT}"/>'
        '<rect x="44.6" y="52" width="5" height="8" rx="1.2" fill="#fff"/><rect x="50.4" y="52" width="5" height="8" rx="1.2" fill="#fff"/>'
        f'<ellipse cx="50" cy="45.75" rx="6" ry="3.75" fill="{INK}"/><circle cx="47.5" cy="43.8" r="1.4" fill="#fff" opacity=".6"/>'
        f'<path d="M40 49Q50 55 60 49" stroke="{INK}" stroke-width="2" fill="none" stroke-linecap="round"/>'
        + eyes
        + '<circle cx="32" cy="46" r="4" fill="#F08A4B" opacity=".35"/><circle cx="68" cy="46" r="4" fill="#F08A4B" opacity=".35"/>'
    )


def kossi(saison: bool = False) -> str:
    """Kossi en entier : queue en pagaie, corps, ventre, pieds, puis la tête."""
    return (
        '<ellipse cx="50" cy="94" rx="32" ry="4" fill="#301808" opacity=".2"/>'
        f'<g transform="rotate(-18 70 80)"><rect x="64" y="70" width="30" height="18" rx="9" fill="{WOOD_DARK}"/></g>'
        f'<ellipse cx="50" cy="70" rx="28" ry="24" fill="{WOOD_DARK}"/><ellipse cx="50" cy="69.5" rx="26" ry="22" fill="{FUR}"/>'
        f'<circle cx="50" cy="74" r="16" fill="{FUR_LIGHT}"/>'
        f'<ellipse cx="36" cy="90" rx="8" ry="4" fill="{WOOD_DARK}"/><ellipse cx="64" cy="90" rx="8" ry="4" fill="{WOOD_DARK}"/>'
        f'<circle cx="42" cy="66" r="5.5" fill="{WOOD_DARK}"/><circle cx="58" cy="66" r="5.5" fill="{WOOD_DARK}"/>'
        + tete(saison)
    )


def fond(shape: str) -> str:
    """Fond d'eau en dégradé, plus clair derrière Kossi, avec deux rides."""
    return (
        '<defs><radialGradient id="g" cx="50%" cy="42%" r="70%">'
        f'<stop offset="0" stop-color="{WATER}"/><stop offset="1" stop-color="{WATER_DEEP}"/></radialGradient></defs>'
        + shape
    )


def rides() -> str:
    return (
        '<path d="M8 84q6-4 12 0M78 16q6-4 12 0M80 88q5-3 10 0" stroke="#CDEDEF" stroke-width="2.4" fill="none" stroke-linecap="round"/>'
    )


def svg(inner: str) -> str:
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{inner}</svg>'


def pose(scale: float, saison: bool = False, dy: float = 0.0) -> str:
    """Kossi en entier, centré, à l'échelle [scale] du canevas."""
    off = 50 * (1 - scale)
    return f'<g transform="translate({off} {off + dy}) scale({scale})">{kossi(saison)}</g>'


def visage(scale: float, saison: bool = False) -> str:
    """Gros plan sur la tête de Kossi (centre de la tête au centre du canevas)."""
    return f'<g transform="translate({50 - 50 * scale} {50 - 36 * scale}) scale({scale})">{tete(saison)}</g>'


def icone(saison: bool = False) -> str:
    return svg(fond('<rect width="100" height="100" rx="22" fill="url(#g)"/>') + rides() + visage(1.42, saison))


def premier_plan() -> str:
    """Icône adaptative : la tête de Kossi dans la zone sûre (66 % du canevas), fond fourni par le système."""
    return svg(visage(0.95))


def arriere_plan() -> str:
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>'))


def demarrage() -> str:
    """Écran de démarrage du système : Kossi seul, dans le disque central du canevas."""
    return svg(pose(0.5, dy=0.8))


def plein() -> str:
    """Icône iOS : carré plein (le système arrondit les coins)."""
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>') + rides() + visage(1.3))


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
                flat = Image.new("RGB", image.size, WATER_DEEP)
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
