#!/usr/bin/env python3
"""Gera os recursos do app: figuras, fonte, ícone e efeitos sonoros.

Uso:
    npm pack @lobehub/fluent-emoji-3d @fontsource/atkinson-hyperlegible-next
    (extraia cada pacote numa pasta)
    pip install pillow fonttools brotli
    python3 tools/gerar_recursos.py <pasta fluent-emoji-3d/package> <pasta atkinson/package>

As figuras das palavras vêm do emoji escrito em cada linha de Vocabulario.kt.
"""
import math, re, struct, sys, wave
from pathlib import Path
from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent
MAIN = RAIZ / "app/src/main"
UI = {
    "familia": "👨‍👩‍👧", "coracao": "❤️", "conversa": "💬", "estrela": "⭐", "fazenda": "🏡", "caminho": "🗺️",
    "ajustes": "⚙️", "premio": "🧀", "voltar": "⬅️", "ouvir": "🔊", "ajuda": "💡", "microfone": "🎤",
    "sim": "👍", "nao": "👎", "descansar": "🛋️", "apagar": "🧽", "comer": "🍽️", "banheiro": "🚽",
    "ajudar": "🤝", "oi": "👋", "devagar": "🐢",
    "manha": "🌄", "calendario": "📅", "dinheiro": "💵", "medica": "👩‍⚕️", "prato": "🍲", "busca": "🔎", "jogos": "🧩",
}
# Gente e coisas das frases de Verbos.kt que não são palavras do vocabulário.
CENAS = {
    "avo_ela": "👵", "avo_ele": "👴", "fazendeira": "👩‍🌾", "fazendeiro": "👨‍🌾", "professora": "👩‍🏫",
    "calca": "👖", "carta": "✉️", "jornal": "📰", "lenha": "🪵", "suco": "🧃",
}


def arquivo(pasta: Path, emoji: str) -> Path:
    codigos = [f"{ord(c):04x}" for c in emoji]
    for nome in ("-".join(codigos), "-".join(c for c in codigos if c != "fe0f")):
        if (pasta / f"{nome}.webp").exists():
            return pasta / f"{nome}.webp"
    raise SystemExit(f"Não há figura para {emoji} ({codigos})")


def figuras(pacote: Path):
    destino = MAIN / "assets/figuras"
    destino.mkdir(parents=True, exist_ok=True)
    for velho in destino.glob("*.webp"):
        velho.unlink()
    kt = (MAIN / "java/br/com/appmafalda/conteudo/Vocabulario.kt").read_text()
    palavras = re.findall(r'^\s+p\("(\w+)", "[^"]+", "([^"]+)"', kt, re.M)
    for nome, emoji in palavras + [(f"ui_{k}", v) for k, v in UI.items()] + list(CENAS.items()):
        (destino / f"{nome}.webp").write_bytes(arquivo(pacote / "assets", emoji).read_bytes())
    print(len(palavras), "palavras,", len(UI) + len(CENAS), "ícones e figuras")

    # Ícone do app: o gato, dentro da área segura do ícone adaptável.
    gato = Image.open(arquivo(pacote / "assets", "🐈")).convert("RGBA").resize((236, 236), Image.LANCZOS)
    tela = Image.new("RGBA", (432, 432))
    tela.paste(gato, (98, 98), gato)
    tela.save(MAIN / "res/drawable-nodpi/icone_frente.png", optimize=True)


def sem_corte_no_zero(f):
    """O zero desta fonte vem riscado, o que confunde quem está reaprendendo. Usa o desenho do "O", mais estreito.

    A licença OFL exige que uma versão modificada tenha outro nome.
    """
    from fontTools.pens.transformPen import TransformPen
    from fontTools.pens.ttGlyphPen import TTGlyphPen
    glifos, metricas = f["glyf"], f["hmtx"]
    o, zero = glifos["O"], glifos["zero"]
    escala = (zero.xMax - zero.xMin) / (o.xMax - o.xMin)
    caneta = TTGlyphPen(f.getGlyphSet())
    f.getGlyphSet()["O"].draw(TransformPen(caneta, (escala, 0, 0, 1, zero.xMin - o.xMin * escala, 0)))
    glifos["zero"] = caneta.glyph()
    metricas["zero"] = (metricas["zero"][0], zero.xMin)
    for registro in f["name"].names:
        if registro.nameID in (1, 3, 4, 6, 16):
            registro.string = registro.toUnicode().replace("Atkinson", "Mafalda")


def fonte(pacote: Path):
    from fontTools.ttLib import TTFont
    for peso, nome in ((400, "regular"), (700, "bold"), (800, "extrabold")):
        f = TTFont(pacote / f"files/atkinson-hyperlegible-next-latin-{peso}-normal.woff2")
        f.flavor = None
        sem_corte_no_zero(f)
        f.save(MAIN / f"res/font/atkinson_{nome}.ttf")


def sino(notas, nome):
    """Som de marimba suave: seno com um harmônico e queda exponencial."""
    taxa = 44100
    total = max(t for t, _ in notas) + 1.0
    amostras = [0.0] * int(taxa * total)
    for inicio, hz in notas:
        for i in range(int(taxa * 0.95)):
            t = i / taxa
            ataque = min(1, t / 0.006)
            v = ataque * (math.sin(2 * math.pi * hz * t) * math.exp(-5 * t) + 0.25 * math.sin(2 * math.pi * hz * 4 * t) * math.exp(-16 * t))
            amostras[int(inicio * taxa) + i] += v
    pico = max(map(abs, amostras))
    with wave.open(str(MAIN / f"res/raw/{nome}.wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(taxa)
        w.writeframes(b"".join(struct.pack("<h", int(a / pico * 0.7 * 32767)) for a in amostras))


if __name__ == "__main__":
    figuras(Path(sys.argv[1]))
    fonte(Path(sys.argv[2]))
    sino([(0, 523.25), (0.12, 783.99)], "acerto")
    sino([(0, 523.25), (0.16, 659.25), (0.32, 783.99), (0.48, 1046.5)], "concluiu")
