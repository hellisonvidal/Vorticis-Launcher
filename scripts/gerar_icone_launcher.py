#!/usr/bin/env python3
"""
Gera os ícones oficiais do Vorticis Launcher (Android Adaptive Icon + Mipmaps + 512x512)
a partir do símbolo oficial do repositório hellisonvidal/Vorticis (logo-vorticis.jpg),
aplicando a paleta Azul (#1D4ED8) e Laranja (#F97316).
"""
import colorsys
from pathlib import Path
import numpy as np
from PIL import Image, ImageChops, ImageDraw

SIMBOLO_BOX = (100, 355, 409, 669)
VERDE_LOGO = "#1B7F5A"
MARINHO_LOGO = "#14305A"

LARANJA_DESTAQUE = "#F97316"
AZUL_ROYAL = "#1D4ED8"


def hex_rgb(cor: str) -> tuple[float, float, float]:
    return tuple(int(cor[i:i + 2], 16) / 255.0 for i in (1, 3, 5))  # type: ignore[return-value]


def extrair_simbolo(logo_path: Path, margem: float = 0.04) -> Image.Image:
    rgb = Image.open(logo_path).convert("RGB").crop(SIMBOLO_BOX)
    escuro = ImageChops.invert(rgb.convert("L"))
    alfa = escuro.point(lambda v: 0 if v < 16 else min(255, round((v - 16) * 255 / 115)))
    img = rgb.convert("RGBA")
    img.putalpha(alfa)
    lado = round(max(img.size) * (1 + 2 * margem))
    quadro = Image.new("RGBA", (lado, lado), (0, 0, 0, 0))
    quadro.paste(img, ((lado - img.width) // 2, (lado - img.height) // 2), img)
    return quadro


def recolorir_azul_laranja(base: Image.Image) -> Image.Image:
    """
    Transição suave sem artefatos JPEG:
    - Espiral interna (matiz verde original < 188°) -> Laranja Vibrante (#F97316)
    - Moldura entrelaçada externa (matiz marinho original >= 188°) -> Azul Royal (#1D4ED8)
    """
    a = np.asarray(base).astype(np.float32) / 255.0
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    alfa = a[..., 3]
    maximo, minimo = a[..., :3].max(axis=-1), a[..., :3].min(axis=-1)
    delta = maximo - minimo

    h = np.zeros_like(maximo)
    com_cor = delta > 1e-6
    mr = (maximo == r) & com_cor
    mg = (maximo == g) & com_cor & ~mr
    mb = com_cor & ~mr & ~mg
    h[mr] = ((g - b)[mr] / delta[mr]) % 6
    h[mg] = (b - r)[mg] / delta[mg] + 2
    h[mb] = (r - g)[mb] / delta[mb] + 4
    h *= 60.0

    # Peso suave entre a região verde (espiral interna) e a região azul-marinho (moldura externa)
    peso_laranja = np.clip((190.0 - h) / 16.0, 0.0, 1.0)
    # Pixels quase neutros (baixa saturação de compressão JPG) puxam para o azul da moldura se escuros
    sat = np.where(maximo > 0, delta / np.maximum(maximo, 1e-6), 0)
    peso_laranja = peso_laranja * np.clip(sat / 0.18, 0.0, 1.0)

    ref_v = colorsys.rgb_to_hsv(*hex_rgb(VERDE_LOGO))[2]
    fator_l = np.clip(maximo / ref_v, 0.72, 1.15)
    lh, ls, lv = colorsys.rgb_to_hsv(*hex_rgb(LARANJA_DESTAQUE))
    alvo_l = np.array(colorsys.hsv_to_rgb(lh, ls, 1.0), dtype=np.float32)
    cor_laranja = alvo_l[None, None, :] * np.clip(fator_l * lv * 1.04, 0.0, 1.0)[..., None]

    ref_m = colorsys.rgb_to_hsv(*hex_rgb(MARINHO_LOGO))[2]
    fator_a = np.clip(maximo / ref_m, 0.68, 1.22)
    ah, asat, av = colorsys.rgb_to_hsv(*hex_rgb(AZUL_ROYAL))
    alvo_a = np.array(colorsys.hsv_to_rgb(ah, asat, 1.0), dtype=np.float32)
    cor_azul = alvo_a[None, None, :] * np.clip(fator_a * av, 0.0, 1.0)[..., None]

    rgb_out = cor_azul * (1.0 - peso_laranja[..., None]) + cor_laranja * peso_laranja[..., None]
    out = np.concatenate([np.clip(rgb_out, 0.0, 1.0), alfa[..., None]], axis=-1)
    return Image.fromarray((out * 255.0).round().astype(np.uint8), "RGBA")


def criar_emblema_completo(espiral_colorida: Image.Image, tamanho: int = 1024) -> Image.Image:
    ss = 2
    L = tamanho * ss
    tela = Image.new("RGBA", (L, L), (0, 0, 0, 0))
    d = ImageDraw.Draw(tela)

    c = L // 2
    raio = round(L * 0.455)
    espessura = round(L * 0.088)

    cores_arcos = [
        AZUL_ROYAL,
        LARANJA_DESTAQUE,
        AZUL_ROYAL,
        LARANJA_DESTAQUE,
        AZUL_ROYAL,
        LARANJA_DESTAQUE,
    ]
    for i, cor in enumerate(cores_arcos):
        ini = -90 + i * 60 + 5
        d.arc(
            (c - raio, c - raio, c + raio, c + raio),
            start=ini,
            end=ini + 50,
            fill=cor,
            width=espessura,
        )

    tela = tela.resize((tamanho, tamanho), Image.LANCZOS)
    tam_espiral = round(tamanho * 0.68)
    esp_redim = espiral_colorida.resize((tam_espiral, tam_espiral), Image.LANCZOS)
    offset = (tamanho - tam_espiral) // 2
    tela.alpha_composite(esp_redim, (offset, offset))
    return tela


def criar_silhueta_monocromatica(emblema: Image.Image) -> Image.Image:
    arr = np.asarray(emblema).copy()
    arr[..., 0] = 255
    arr[..., 1] = 255
    arr[..., 2] = 255
    return Image.fromarray(arr, "RGBA")


def criar_adaptive_layer(conteudo: Image.Image, canvas_px: int, escala_zona_segura: float = 0.63) -> Image.Image:
    camada = Image.new("RGBA", (canvas_px, canvas_px), (0, 0, 0, 0))
    alvo_px = round(canvas_px * escala_zona_segura)
    redim = conteudo.resize((alvo_px, alvo_px), Image.LANCZOS)
    pos = (canvas_px - alvo_px) // 2
    camada.alpha_composite(redim, (pos, pos))
    return camada


def criar_icone_squircle_completo(emblema: Image.Image, lado: int) -> Image.Image:
    ss = 2
    L = lado * ss
    y = np.linspace(0, 1, L, dtype=np.float32)[:, None]
    x = np.linspace(0, 1, L, dtype=np.float32)[None, :]
    top_col = np.array([255, 255, 255], dtype=np.float32)
    bot_col = np.array([241, 245, 249], dtype=np.float32)
    bg_rgb = top_col * (1 - y[..., None]) + bot_col * y[..., None]

    glow_blue = np.exp(-((x - 0.15) ** 2 + (y - 0.15) ** 2) / 0.20)[..., None]
    glow_orange = np.exp(-((x - 0.85) ** 2 + (y - 0.85) ** 2) / 0.20)[..., None]
    bg_rgb = bg_rgb * (1 - 0.07 * glow_blue) + np.array([29, 78, 216]) * (0.07 * glow_blue)
    bg_rgb = bg_rgb * (1 - 0.07 * glow_orange) + np.array([249, 115, 22]) * (0.07 * glow_orange)

    nx = (x - 0.5) / 0.47
    ny = (y - 0.5) / 0.47
    dist = np.abs(nx) ** 4.2 + np.abs(ny) ** 4.2
    alfa = np.clip((1.03 - dist) / 0.06, 0.0, 1.0) * 255.0

    bg_rgba = np.concatenate([np.clip(bg_rgb, 0, 255), alfa[..., None]], axis=-1).astype(np.uint8)
    card = Image.fromarray(bg_rgba, "RGBA").resize((lado, lado), Image.LANCZOS)

    tam_emb = round(lado * 0.80)
    emb = emblema.resize((tam_emb, tam_emb), Image.LANCZOS)
    pos = (lado - tam_emb) // 2
    card.alpha_composite(emb, (pos, pos))
    return card


def criar_icone_redondo(emblema: Image.Image, lado: int) -> Image.Image:
    ss = 2
    L = lado * ss
    img = Image.new("RGBA", (L, L), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    margem = round(L * 0.03)
    d.ellipse((margem, margem, L - margem, L - margem), fill=(250, 252, 255, 255))
    img = img.resize((lado, lado), Image.LANCZOS)
    tam_emb = round(lado * 0.80)
    emb = emblema.resize((tam_emb, tam_emb), Image.LANCZOS)
    pos = (lado - tam_emb) // 2
    img.alpha_composite(emb, (pos, pos))
    return img


def main() -> None:
    repo_root = Path("/home/antigravity/hellisonvidal/Vorticis-Launcher")
    scratch_logo = Path(
        "/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/"
        "ee56e662-47ae-43ac-9d87-72dd3eb3576d/scratch/logo-vorticis.jpg"
    )

    simbolo_base = extrair_simbolo(scratch_logo)
    espiral_azul_laranja = recolorir_azul_laranja(simbolo_base)
    emblema_1024 = criar_emblema_completo(espiral_azul_laranja, 1024)
    emblema_mono = criar_silhueta_monocromatica(emblema_1024)

    docs_dir = repo_root / "docs"
    docs_dir.mkdir(parents=True, exist_ok=True)
    icone_512 = criar_icone_squircle_completo(emblema_1024, 512)
    icone_512.save(docs_dir / "vorticis-launcher-icon-512.png", optimize=True)

    densidades = [
        ("mdpi", 48, 108),
        ("hdpi", 72, 162),
        ("xhdpi", 96, 216),
        ("xxhdpi", 144, 324),
        ("xxxhdpi", 192, 432),
    ]

    res_dir = repo_root / "app" / "src" / "main" / "res"
    for dens, legacy_px, adaptive_px in densidades:
        mipmap_dir = res_dir / f"mipmap-{dens}"
        mipmap_dir.mkdir(parents=True, exist_ok=True)

        criar_icone_squircle_completo(emblema_1024, legacy_px).save(
            mipmap_dir / "ic_launcher.png", optimize=True
        )
        criar_icone_redondo(emblema_1024, legacy_px).save(
            mipmap_dir / "ic_launcher_round.png", optimize=True
        )
        criar_adaptive_layer(emblema_1024, adaptive_px, escala_zona_segura=0.63).save(
            mipmap_dir / "ic_launcher_foreground.png", optimize=True
        )
        criar_adaptive_layer(emblema_mono, adaptive_px, escala_zona_segura=0.63).save(
            mipmap_dir / "ic_launcher_monochrome.png", optimize=True
        )

    print("Ícones polidos gerados com sucesso!")


if __name__ == "__main__":
    main()
