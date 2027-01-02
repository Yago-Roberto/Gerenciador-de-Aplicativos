#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
# Copyright (C) 2026 Yago Roberto Reis Costa
"""Gera os ícones da interface: desenho próprio, no estilo de linhas finas e cantos redondos da One UI.

Cada ícone é descrito por traços numa grade de 24x24, todos com a mesma espessura e pontas redondas
(o mesmo traço dos ícones da Calculadora Financeira, do Música e do Documentos).
Saídas:
  app/src/main/java/<pacote>/ui/common/Desenhos.kt   ícones do app (Compose)
  --previa ARQUIVO.png                               folha com todos eles (precisa do cairosvg)

Uso: python3 scripts/icones.py [--previa ARQUIVO.png]
"""
import argparse
import math
import pathlib

TRACO = 1.6  # espessura das linhas, na grade de 24


def _n(v):
    return f"{v:.3f}".rstrip("0").rstrip(".")


# Tipos de parte: "t" linha, "c" forma cheia
def circulo(cx, cy, r):
    return f"M{_n(cx - r)},{_n(cy)} A{_n(r)},{_n(r)} 0 1 0 {_n(cx + r)},{_n(cy)} A{_n(r)},{_n(r)} 0 1 0 {_n(cx - r)},{_n(cy)} Z"


def ret(x, y, w, h, r):
    return (f"M{_n(x + r)},{_n(y)} H{_n(x + w - r)} A{_n(r)},{_n(r)} 0 0 1 {_n(x + w)},{_n(y + r)} V{_n(y + h - r)} "
            f"A{_n(r)},{_n(r)} 0 0 1 {_n(x + w - r)},{_n(y + h)} H{_n(x + r)} A{_n(r)},{_n(r)} 0 0 1 {_n(x)},{_n(y + h - r)} "
            f"V{_n(y + r)} A{_n(r)},{_n(r)} 0 0 1 {_n(x + r)},{_n(y)} Z")


def linhas(x0, x1, ys):
    return [(f"M{_n(x0)},{_n(y)} H{_n(x1)}", "t") for y in ys]


def engrenagem():
    # oito dentes largos e baixos; o contorno com cantos redondos amacia as quinas
    dentes, r_fora, r_dentro = 8, 8.4, 6.5
    passo = 2 * math.pi / dentes
    pontos = []
    for i in range(dentes):
        a = i * passo - math.pi / 2
        for da, r in ((-0.46, r_dentro), (-0.26, r_fora), (0.26, r_fora), (0.46, r_dentro)):
            pontos.append((12 + r * math.cos(a + da * passo), 12 + r * math.sin(a + da * passo)))
    return [("M" + " L".join(f"{_n(x)},{_n(y)}" for x, y in pontos) + " Z", "t"), (circulo(12, 12, 2.9), "t")]


def chip():
    pernas = [f"M{a},3.75 V6" for a in (9.5, 14.5)] + [f"M{a},18 V20.25" for a in (9.5, 14.5)]
    pernas += [f"M3.75,{a} H6" for a in (9.5, 14.5)] + [f"M18,{a} H20.25" for a in (9.5, 14.5)]
    return [(ret(6, 6, 12, 12, 2.5), "t"), (ret(9.75, 9.75, 4.5, 4.5, 1), "t")] + [(p, "t") for p in pernas]


BANDEJA = "M5,13.25 V17 A2.5,2.5 0 0 0 7.5,19.5 H16.5 A2.5,2.5 0 0 0 19,17 V13.25"
DESCE = [(BANDEJA, "t"), ("M12,4.5 V14.9", "t"), ("M8,10.9 L12,14.9 L16,10.9", "t")]
PAGINA = [("M7.5,3.75 H14.25 L18.75,8.25 V18 A2.25,2.25 0 0 1 16.5,20.25 H7.5 A2.25,2.25 0 0 1 5.25,18 V6 A2.25,2.25 0 0 1 7.5,3.75 Z", "t"),
          ("M14.25,3.75 V7 A1.25,1.25 0 0 0 15.5,8.25 H18.75", "t")]
CAIXA = [("M4.5,9 L6.75,5.25 H17.25 L19.5,9 V16.75 A2.25,2.25 0 0 1 17.25,19 H6.75 A2.25,2.25 0 0 1 4.5,16.75 Z", "t"),
         ("M4.75,9 H19.25", "t")]

ICONES = {
    # Navegação e ações gerais
    "Search": [(circulo(10.75, 10.75, 6), "t"), ("M15.25,15.25 L19.5,19.5", "t")],
    "More": [(circulo(12, 6, 1.35), "c"), (circulo(12, 12, 1.35), "c"), (circulo(12, 18, 1.35), "c")],
    "Back": [("M19,12 H5.5", "t"), ("M11,6.25 L5.25,12 L11,17.75", "t")],
    "Seta": [("M5,12 H18.5", "t"), ("M13,6.25 L18.75,12 L13,17.75", "t")],
    "Close": [("M6.5,6.5 L17.5,17.5", "t"), ("M17.5,6.5 L6.5,17.5", "t")],
    "Check": [("M5.25,12.5 L9.75,17 L18.75,7.5", "t")],
    "Share": [(BANDEJA, "t"), ("M12,15 V4.5", "t"), ("M8,8.5 L12,4.5 L16,8.5", "t")],
    "Trash": [("M4.5,7 H19.5", "t"), ("M9.5,7 V5.5 A1.25,1.25 0 0 1 10.75,4.25 H13.25 A1.25,1.25 0 0 1 14.5,5.5 V7", "t"),
              ("M6.5,7 L7.3,17.6 A2.25,2.25 0 0 0 9.55,19.75 H14.45 A2.25,2.25 0 0 0 16.7,17.6 L17.5,7", "t"),
              ("M10.25,10.75 V16", "t"), ("M13.75,10.75 V16", "t")],
    "Info": [(circulo(12, 12, 8.5), "t"), ("M12,11 V16.5", "t"), (circulo(12, 7.85, 1.05), "c")],
    "Alerta": [("M10.4,5.1 L3.9,16.9 A1.8,1.8 0 0 0 5.5,19.6 H18.5 A1.8,1.8 0 0 0 20.1,16.9 L13.6,5.1 A1.8,1.8 0 0 0 10.4,5.1 Z", "t"),
               ("M12,9.75 V13.5", "t"), (circulo(12, 16.4, 1), "c")],
    "ChevronRight": [("M9.5,6.5 L15,12 L9.5,17.5", "t")],
    "ChevronDown": [("M6.5,9.5 L12,15 L17.5,9.5", "t")],
    "Ordenar": linhas(4.75, 19.25, (7,)) + linhas(4.75, 14.75, (12,)) + linhas(4.75, 10.25, (17,)),
    "Copiar": [(ret(8.5, 8.5, 11, 11, 2.5), "t"),
               ("M15.5,5.5 A1,1 0 0 0 14.5,4.5 H7 A2.5,2.5 0 0 0 4.5,7 V14.5 A1,1 0 0 0 5.5,15.5", "t")],
    "Salvar": DESCE,
    # Barra de baixo e opções da lista
    "Pontos": [(circulo(x, y, 1.55), "c") for y in (5.75, 12, 18.25) for x in (5.75, 12, 18.25)],
    "Ferramentas": [(ret(4.5, 4.5, 6.25, 6.25, 1.75), "t"), (circulo(16.375, 7.625, 3.4), "t"),
                    (ret(4.5, 13.25, 6.25, 6.25, 1.75), "t"), (ret(13.25, 13.25, 6.25, 6.25, 1.75), "t")],
    # Maleta da aba Ferramentas: corpo, alça, as duas linhas da tampa e o fecho no meio
    "Maleta": [("M5.75,8.25 H18.25 A2,2 0 0 1 20.25,10.25 V17 A2.25,2.25 0 0 1 18,19.25 H6 A2.25,2.25 0 0 1 3.75,17 V10.25 A2,2 0 0 1 5.75,8.25 Z", "t"),
               ("M8.75,8.25 V6.5 A1.75,1.75 0 0 1 10.5,4.75 H13.5 A1.75,1.75 0 0 1 15.25,6.5 V8.25", "t"),
               ("M3.75,13.1 H9.75", "t"), ("M14.25,13.1 H20.25", "t"), ("M9.75,11.6 H14.25 V14.6 H9.75 Z", "t")],
    "Ajustes": engrenagem(),
    "Lista": [(circulo(5.6, y, 1.15), "c") for y in (7, 12, 17)] + linhas(9.25, 19, (7, 12, 17)),
    "Grade": [(ret(x, y, 6.25, 6.25, 1.75), "t") for y in (4.5, 13.25) for x in (4.5, 13.25)],
    "Relogio": [(circulo(12, 12, 8.25), "t"), ("M12,7.75 V12 L14.9,13.75", "t")],
    "Arquivo": PAGINA + linhas(8.5, 15.5, (12.25,)) + linhas(8.5, 13.25, (15.75,)),
    # Ações e partes de um app
    "Abrir": [("M10.25,5.25 H7.5 A2.25,2.25 0 0 0 5.25,7.5 V16.5 A2.25,2.25 0 0 0 7.5,18.75 H16.5 A2.25,2.25 0 0 0 18.75,16.5 V13.75", "t"),
              ("M14,4.75 H19.25 V10", "t"), ("M19,5 L11.75,12.25", "t")],
    "Extrair": DESCE,
    "Instalar": CAIXA + [("M12,11.5 V16", "t"), ("M9.75,14 L12,16.25 L14.25,14", "t")],
    "Escudo": [("M12,3.75 L18.75,6.25 V11.5 C18.75,15.75 16,18.75 12,20.25 C8,18.75 5.25,15.75 5.25,11.5 V6.25 Z", "t"),
               ("M9,12 L11.25,14.25 L15.25,10", "t")],
    "Camadas": [("M12,4.25 L19.75,8.5 L12,12.75 L4.25,8.5 Z", "t"), ("M4.75,12.4 L12,16.4 L19.25,12.4", "t"),
                ("M4.75,16.1 L12,20.1 L19.25,16.1", "t")],
    "Chave": [(circulo(8.25, 15.75, 3.75), "t"), ("M11,13 L19.25,4.75", "t"), ("M15.5,8.5 L18.25,11.25", "t")],
    "Codigo": [("M8,7.25 L3.75,12 L8,16.75", "t"), ("M16,7.25 L20.25,12 L16,16.75", "t"), ("M13.5,5.5 L10.5,18.5", "t")],
    # Ferramentas
    "Memoria": chip(),
    "Barras": [("M5.5,18.75 V12.5", "t"), ("M12,18.75 V5.25", "t"), ("M18.5,18.75 V9", "t")],
    # Grupos de permissões
    "Local": [("M12,20 C8,15.75 6,12.75 6,9.75 A6,6 0 0 1 18,9.75 C18,12.75 16,15.75 12,20 Z", "t"), (circulo(12, 9.75, 2.1), "t")],
    "Camera": [("M3.25,9.25 A3,3 0 0 1 6.25,6.25 H8.25 L9.4,4.6 A1,1 0 0 1 10.2,4.25 H13.8 A1,1 0 0 1 14.6,4.6 L15.75,6.25 "
                "H17.75 A3,3 0 0 1 20.75,9.25 V16.25 A3,3 0 0 1 17.75,19.25 H6.25 A3,3 0 0 1 3.25,16.25 Z", "t"),
               (circulo(12, 12.75, 3.4), "t"), (circulo(17.2, 9.35, 0.95), "c")],
    "Microfone": [(ret(9, 3.75, 6, 10.5, 3), "t"), ("M5.75,11.75 A6.25,6.25 0 0 0 18.25,11.75", "t"), ("M12,18 V20.25", "t")],
    "Pessoa": [(circulo(12, 8.25, 3.6), "t"), ("M5.25,19.5 C5.75,16.1 8.5,14 12,14 C15.5,14 18.25,16.1 18.75,19.5", "t")],
    "Foto": [(ret(3.75, 4.75, 16.5, 14.5, 2.75), "t"), (circulo(9, 9.75, 1.6), "t"),
             ("M4.25,17.25 L9,13 L12.25,15.75 L15.25,12.75 L19.75,17", "t")],
    "Nota": [(circulo(8.75, 16.5, 2.75), "t"), ("M11.5,16.5 V4.75", "t"), ("M11.5,4.75 C14.5,5.1 17.25,6.6 17.25,9.5", "t")],
    "Agenda": [(ret(4.5, 5.5, 15, 14, 2.25), "t"), ("M4.75,10 H19.25", "t"), ("M8.5,3.75 V7", "t"), ("M15.5,3.75 V7", "t")],
    "Telefone": [("M7.5,4.5 H9.25 L11,8.75 L8.9,10.35 A11,11 0 0 0 13.65,15.1 L15.25,13 L19.5,14.75 V16.5 A3,3 0 0 1 16.5,19.5 "
                  "C10,19.25 4.75,14 4.5,7.5 A3,3 0 0 1 7.5,4.5 Z", "t")],
    "Mensagem": [("M6.25,4.75 H17.75 A2.5,2.5 0 0 1 20.25,7.25 V14.25 A2.5,2.5 0 0 1 17.75,16.75 H11.75 L7.5,20 V16.75 H6.25 "
                  "A2.5,2.5 0 0 1 3.75,14.25 V7.25 A2.5,2.5 0 0 1 6.25,4.75 Z", "t"), ("M7.75,9 H16.25", "t"), ("M7.75,12.25 H13", "t")],
    "Sino": [("M6.5,16.25 C7.5,14.75 7.25,13 7.25,10.25 A4.75,4.75 0 0 1 16.75,10.25 C16.75,13 16.5,14.75 17.5,16.25 Z", "t"),
             ("M10,19 A2.2,2.2 0 0 0 14,19", "t"), ("M12,3.75 V5.5", "t")],
    "Ondas": [(circulo(12, 12, 1.6), "c"), ("M8.6,8.6 A4.8,4.8 0 0 0 8.6,15.4", "t"), ("M15.4,8.6 A4.8,4.8 0 0 1 15.4,15.4", "t"),
              ("M5.8,5.8 A8.8,8.8 0 0 0 5.8,18.2", "t"), ("M18.2,5.8 A8.8,8.8 0 0 1 18.2,18.2", "t")],
    "Coracao": [("M12,19.25 C9.1,17.25 4.5,13.9 4.5,9.75 C4.5,7.25 6.35,5.35 8.65,5.35 C10.1,5.35 11.3,6.1 12,7.3 C12.7,6.1 13.9,5.35 15.35,5.35 C17.65,5.35 19.5,7.25 19.5,9.75 C19.5,13.9 14.9,17.25 12,19.25 Z", "t")],
    "Raio": [("M13.25,3.75 L6.5,13.25 H11.5 L10.75,20.25 L17.5,10.75 H12.5 Z", "t")],
    "Pasta": [("M3.75,7.5 A2.25,2.25 0 0 1 6,5.25 H9.1 L11.35,7.5 H18 A2.25,2.25 0 0 1 20.25,9.75 V16.5 A2.25,2.25 0 0 1 18,18.75 "
               "H6 A2.25,2.25 0 0 1 3.75,16.5 Z", "t")],
    "Acessibilidade": [(circulo(12, 12, 8.5), "t"), (circulo(12, 7.6, 1.15), "c"), ("M7.75,10.5 L12,11.4 L16.25,10.5", "t"),
                       ("M12,11.4 V13.75 L10,17.25", "t"), ("M12,13.75 L14,17.25", "t")],
}

CABECALHO_KT = """// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Yago Roberto Reis Costa
// Desenho próprio. Gerado por scripts/icones.py: não edite à mão.
package {pacote}.ui.common

/** Ícones do app. */
enum class G {{
    {nomes}
}}

/** Um traço do ícone, na grade de 24. Espessura zero quer dizer forma preenchida. */
internal class Traco(val d: String, val espessura: Float)

internal object Desenhos {{
    /** Lado da grade dos desenhos. */
    const val LADO = 24f

    fun tracos(g: G): List<Traco> = when (g) {{
{corpo}
    }}
}}
"""


def kotlin(pacote):
    corpo = []
    for nome, partes in ICONES.items():
        corpo.append(f"        G.{nome} -> listOf(")
        corpo += [f'            Traco("{d}", {0 if tipo == "c" else TRACO:g}f),' for d, tipo in partes]
        corpo.append("        )")
    nomes, linha = [], []
    for n in ICONES:
        if linha and len(", ".join(linha + [n])) > 110:
            nomes.append(", ".join(linha))
            linha = []
        linha.append(n)
    nomes.append(", ".join(linha))
    return CABECALHO_KT.format(pacote=pacote, nomes=",\n    ".join(nomes), corpo="\n".join(corpo))


def previa():
    col, cel = 9, 120
    alto = math.ceil(len(ICONES) / col) * cel + 40
    g = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{col * cel + 40}" height="{alto}"><rect width="100%" height="100%" fill="#F2F2F2"/>']
    for i, (nome, partes) in enumerate(ICONES.items()):
        x, y = 20 + (i % col) * cel, 20 + (i // col) * cel
        g.append(f'<g transform="translate({x + 24},{y + 10}) scale(3)">')
        for d, tipo in partes:
            g.append(f'<path d="{d}" fill="#111"/>' if tipo == "c" else
                     f'<path d="{d}" fill="none" stroke="#111" stroke-width="{TRACO}" stroke-linecap="round" stroke-linejoin="round"/>')
        g.append(f'</g><text x="{x + cel / 2}" y="{y + 104}" font-family="DejaVu Sans" font-size="12" text-anchor="middle" fill="#666">{nome}</text>')
    return "".join(g) + "</svg>"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--previa", type=pathlib.Path)
    args = ap.parse_args()
    raiz = pathlib.Path(__file__).resolve().parents[1]
    gradle = (raiz / "app/build.gradle.kts").read_text(encoding="utf-8")
    pacote = gradle.split('namespace = "', 1)[1].split('"', 1)[0]
    (raiz / "app/src/main/java" / pacote.replace(".", "/") / "ui/common/Desenhos.kt").write_text(kotlin(pacote), encoding="utf-8")
    if args.previa:
        import cairosvg
        cairosvg.svg2png(bytestring=previa().encode(), write_to=str(args.previa), scale=1.4)


if __name__ == "__main__":
    main()
