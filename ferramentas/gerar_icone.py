# Arquivo: ferramentas/gerar_icone.py
# Gera os desenhos do ícone (app/src/main/res/drawable) e uma prévia em SVG.
# Uso: python3 ferramentas/gerar_icone.py pasta_de_saida   (depois copie os .xml para app/src/main/res/drawable)
# O logo_zamiopedia.xml usa escala 0.88 (ajustada à mão depois de gerar).
# Gera o ícone cartunesco da zamioculca: SVG (para conferir) e VectorDrawable (Android)
import math, sys
OUT = sys.argv[1]

def bez_q(p0, p1, p2, t):
    return tuple((1-t)**2*a + 2*(1-t)*t*b + t*t*c for a, b, c in zip(p0, p1, p2))
def bez_q_d(p0, p1, p2, t):
    return tuple(2*(1-t)*(b-a) + 2*t*(c-b) for a, b, c in zip(p0, p1, p2))

def f(v): return f"{v:.2f}".rstrip('0').rstrip('.')

def folha(base, ang, L, W):
    """Folíolo em forma de gota alongada, apontando no ângulo ang (graus) a partir de base."""
    ca, sa = math.cos(math.radians(ang)), math.sin(math.radians(ang))
    def tr(x, y): return (base[0] + x*ca - y*sa, base[1] + x*sa + y*ca)
    pts = [tr(0, 0), tr(L*0.25, -W), tr(L*0.8, -W*0.8), tr(L, 0), tr(L*0.8, W*0.8), tr(L*0.25, W), tr(0, 0)]
    d = f"M{f(pts[0][0])},{f(pts[0][1])} C{f(pts[1][0])},{f(pts[1][1])} {f(pts[2][0])},{f(pts[2][1])} {f(pts[3][0])},{f(pts[3][1])} " \
        f"C{f(pts[4][0])},{f(pts[4][1])} {f(pts[5][0])},{f(pts[5][1])} {f(pts[6][0])},{f(pts[6][1])}Z"
    # brilho: um traço curto mais claro perto da borda de cima
    b0, b1, b2 = tr(L*0.3, -W*0.35), tr(L*0.55, -W*0.55), tr(L*0.75, -W*0.35)
    brilho = f"M{f(b0[0])},{f(b0[1])} Q{f(b1[0])},{f(b1[1])} {f(b2[0])},{f(b2[1])}"
    return d, brilho

# Hastes: (início, controle, fim, número de pares de folíolos, tamanho da folha)
hastes = [
    ((52, 70), (51, 45), (48, 18), 3, 13.0),  # central alta
    ((56, 70), (64, 48), (78, 30), 3, 12.0),  # direita
    ((50, 71), (40, 54), (28, 38), 2, 12.0),  # esquerda
    ((58, 71), (74, 62), (90, 60), 2, 11.0),  # direita baixa, arqueada como na foto
]
ESCALA = 0.70  # encolhe tudo para caber no círculo seguro do ícone adaptativo

caule_d = []
folhas = []
for (p0, p1, p2, pares, L) in hastes:
    caule_d.append(f"M{p0[0]},{p0[1]} Q{p1[0]},{p1[1]} {p2[0]},{p2[1]}")
    for i in range(pares):
        t = 0.42 + 0.48 * i / max(1, pares - 1)
        pt = bez_q(p0, p1, p2, t)
        dx, dy = bez_q_d(p0, p1, p2, t)
        ang = math.degrees(math.atan2(dy, dx))
        esc = 1.0 - 0.18 * (i / max(1, pares - 1))
        for lado in (-1, 1):
            folhas.append(folha(pt, ang + lado * 42, L * esc, L * esc * 0.46))
    # folíolo da ponta
    dx, dy = bez_q_d(p0, p1, p2, 1.0)
    folhas.append(folha(p2, math.degrees(math.atan2(dy, dx)), L * 0.85, L * 0.85 * 0.46))

# Vaso preto com borda, como o da foto
vaso = "M36,70 L72,70 L67,88 Q66,91 62,91 L46,91 Q42,91 41,88 Z"
borda = "M33,66 Q33,64 35,64 L73,64 Q75,64 75,66 L75,70 Q75,72 73,72 L35,72 Q33,72 33,70 Z"
terra = "M36,65 L72,65 L72,67 L36,67 Z"
etiqueta = "M41,58 L44,58 L44,70 L41,70 Z"

FUNDO = "#E9C96B"      # amarelo da parede da foto, mais vivo
FUNDO2 = "#F3DB8F"
VERDE = "#2E6B2A"
VERDE_CLARO = "#7DBF5A"
CONTORNO = "#173B16"
CAULE = "#556B2F"
VASO = "#2B2B2B"
VASO_BORDA = "#3D3D3D"

def svg():
    o = ['<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="432" height="432">']
    o.append(f'<rect width="108" height="108" fill="{FUNDO}"/>')
    o.append(f'<circle cx="54" cy="54" r="40" fill="{FUNDO2}"/>')
    o.append(f'<g transform="translate(54 56) scale({ESCALA}) translate(-54 -54)">')
    for d in caule_d:
        o.append(f'<path d="{d}" fill="none" stroke="{CONTORNO}" stroke-width="3.2" stroke-linecap="round"/>')
        o.append(f'<path d="{d}" fill="none" stroke="{CAULE}" stroke-width="1.8" stroke-linecap="round"/>')
    for d, b in folhas:
        o.append(f'<path d="{d}" fill="{VERDE}" stroke="{CONTORNO}" stroke-width="0.9" stroke-linejoin="round"/>')
        o.append(f'<path d="{b}" fill="none" stroke="{VERDE_CLARO}" stroke-width="0.9" stroke-linecap="round"/>')
    o.append(f'<path d="{etiqueta}" fill="#F2E6C8" stroke="{CONTORNO}" stroke-width="0.5"/>')
    o.append(f'<path d="{vaso}" fill="{VASO}" stroke="#111" stroke-width="1"/>')
    o.append(f'<path d="{borda}" fill="{VASO_BORDA}" stroke="#111" stroke-width="1"/>')
    o.append('</g></svg>')
    return "\n".join(o)

def caminho(d, fill=None, stroke=None, sw=None, cap=None, join=None):
    a = [f'        <path android:pathData="{d}"']
    if fill: a.append(f'            android:fillColor="{fill}"')
    if stroke:
        a.append(f'            android:strokeColor="{stroke}"')
        a.append(f'            android:strokeWidth="{sw}"')
    if cap: a.append(f'            android:strokeLineCap="{cap}"')
    if join: a.append(f'            android:strokeLineJoin="{join}"')
    a[-1] += ' />'
    return "\n".join(a)

def frente_vd(cabecalho, cor_unica=None):
    """Desenho da planta e do vaso. cor_unica: versão de uma cor só (ícone temático do Android 13)."""
    c = lambda cor: cor_unica or cor
    o = ['<?xml version="1.0" encoding="utf-8"?>', cabecalho,
         '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
         '    android:width="108dp" android:height="108dp"',
         '    android:viewportWidth="108" android:viewportHeight="108">',
         f'    <group android:pivotX="54" android:pivotY="54" android:translateY="2" android:scaleX="{ESCALA}" android:scaleY="{ESCALA}">']
    for d in caule_d:
        o.append(caminho(d, stroke=c(CONTORNO), sw="3.2", cap="round"))
        if not cor_unica: o.append(caminho(d, stroke=CAULE, sw="1.8", cap="round"))
    for d, b in folhas:
        o.append(caminho(d, fill=c(VERDE), stroke=c(CONTORNO), sw="0.9", join="round"))
        if not cor_unica: o.append(caminho(b, stroke=VERDE_CLARO, sw="0.9", cap="round"))
    if not cor_unica: o.append(caminho(etiqueta, fill="#F2E6C8", stroke=CONTORNO, sw="0.5"))
    o.append(caminho(vaso, fill=c(VASO), stroke=c("#111111"), sw="1"))
    o.append(caminho(borda, fill=c(VASO_BORDA), stroke=c("#111111"), sw="1"))
    o += ['    </group>', '</vector>', '']
    return "\n".join(o)

open(f"{OUT}/previa.svg", "w").write(svg())
open(f"{OUT}/ic_launcher_foreground.xml", "w").write(frente_vd(
    "<!-- Arquivo: app/src/main/res/drawable/ic_launcher_foreground.xml\n"
    "     Zamioculca cartunesca do ícone, desenhada a partir da foto enviada pela usuária de teste.\n"
    "     Gerado por um script. Para mudar cores, troque os valores de fillColor e strokeColor. -->"))
open(f"{OUT}/ic_launcher_monocromatico.xml", "w").write(frente_vd(
    "<!-- Arquivo: app/src/main/res/drawable/ic_launcher_monocromatico.xml\n"
    "     Versão de uma cor só, usada pelo Android 13 ou mais novo quando a pessoa liga os ícones temáticos. -->",
    cor_unica="#000000"))
open(f"{OUT}/ic_launcher_background.xml", "w").write(f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Arquivo: app/src/main/res/drawable/ic_launcher_background.xml
     Fundo do ícone: amarelo da parede da foto, com um círculo mais claro atrás da planta. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z" android:fillColor="{FUNDO}" />
    <path android:pathData="M54,14a40,40 0,1 1,0 80a40,40 0,1 1,0 -80z" android:fillColor="{FUNDO2}" />
</vector>
''')
print(len(folhas), "folíolos")

# Logo para a tela Entrar: círculo claro com a planta, num único vetor (o Compose não lê ícones adaptativos)
logo = frente_vd(
    "<!-- Arquivo: app/src/main/res/drawable/logo_zamiopedia.xml\n"
    "     Logo da tela Entrar: a mesma zamioculca do ícone, sobre um círculo. Gerado por um script. -->")
logo = logo.replace('    <group android:pivotX', f'    <path android:pathData="M54,4a50,50 0,1 1,0 100a50,50 0,1 1,0 -100z" android:fillColor="{FUNDO2}" />\n    <group android:pivotX', 1)
open(f"{OUT}/logo_zamiopedia.xml", "w").write(logo)
