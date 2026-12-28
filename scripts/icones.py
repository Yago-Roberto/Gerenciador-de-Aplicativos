#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Gera ui/common/OneUi.kt a partir dos vetores do projeto OneUI Icons (desenhos da Samsung).

Uso: python3 scripts/icones.py <pasta res/drawable do oneui-icons>
Os vetores vêm do projeto OneUI Icons (MIT), mas os desenhos são da Samsung: veja THIRD_PARTY_NOTICES.md
antes de publicar o app. Os itens marcados com "+" são desenhados aqui, no mesmo traço.
"""
import pathlib, sys, xml.etree.ElementTree as ET

A = "{http://schemas.android.com/apk/res/android}"
MAPA = {
    "Search": "search", "More": "more", "Plus": "add", "Back": "back", "Close": "close", "Check": "selected",
    "Share": "share_outline", "Trash": "delete_outline", "Info": "info_outline", "ChevronRight": "keyboard_arrow_right",
    "ChevronDown": "keyboard_arrow_down", "Ordenar": "list_sort", "Grade": "list_grid", "Lista": "drawer",
    "Abrir": "open", "Extrair": "download", "Escudo": "security_outline", "Camadas": "widget_outline",
    "Chave": "page_lock_outline", "Codigo": "bracket", "Grafico": "digital_wellbeing", "Estatisticas": "analyze_storage",
    "Instalar": "download_circle_outline", "Ferramentas": "tool_outline", "Arquivo": "document_outline", "Copiar": "copy_outline",
    "Salvar": "save_outline", "Ajustes": "settings_outline", "Pessoa": "contact_outline", "Celular": "device_outline",
    "Pontos": "apps_outline", "Relogio": "recent_outline", "Pasta": "folder_outline",
}
# Pular faixa: o conjunto não traz, então vão desenhados no mesmo formato do play (triângulo cheio e barra)
PROPRIOS = {
    "anterior": [("M17.2,5.4C17.2,4.5 16.2,4 15.5,4.5L7.9,10.6C7.1,11.3 7.1,12.7 7.9,13.4L15.5,19.5C16.2,20 17.2,19.5 17.2,18.6Z", 0.0, True),
                 ("M5.2,4.9V19.1", 1.6, False)],
    "proxima": [("M6.8,5.4C6.8,4.5 7.8,4 8.5,4.5L16.1,10.6C16.9,11.3 16.9,12.7 16.1,13.4L8.5,19.5C7.8,20 6.8,19.5 6.8,18.6Z", 0.0, True),
                ("M18.8,4.9V19.1", 1.6, False)],
}
VAZIO = {"#00000000", "@android:color/transparent", None}

def tracos(pasta, nome):
    if nome[0] == "+":
        return 24.0, [(d, l, l > 0, l > 0, False) for d, l, _ in PROPRIOS[nome[1:]]]
    raiz = ET.parse(pasta / f"ic_oui_{nome}.xml").getroot()
    lado = float(raiz.get(A + "viewportWidth"))
    assert lado == float(raiz.get(A + "viewportHeight")), nome
    saida = []
    for e in raiz.iter():
        if not e.tag.endswith("path"):
            assert e.tag.endswith("vector"), (nome, e.tag)
            continue
        d = e.get(A + "pathData")
        cheio, linha = e.get(A + "fillColor"), e.get(A + "strokeColor")
        par = e.get(A + "fillType") == "evenOdd"
        if cheio not in VAZIO: saida.append((d, 0.0, False, False, par))
        if linha not in VAZIO:
            saida.append((d, float(e.get(A + "strokeWidth", "1")), e.get(A + "strokeLineCap") != "butt",
                          e.get(A + "strokeLineJoin") != "miter", False))
    assert saida, nome
    return lado, saida

def gerar(pasta):
    b = lambda v: "true" if v else "false"
    r, lados = [], []
    for g, n in MAPA.items():
        lado, ts = tracos(pasta, n)
        if lado != 24: lados.append(f"        G.{g} -> {lado:g}f")
        r.append(f"        G.{g} -> listOf(")
        r += [f'            Traco("{d}", {l:g}f, {b(c)}, {b(j)}, {b(e)}),' for d, l, c, j, e in ts]
        r.append("        )")
    lados.append("        else -> 24f")
    nomes = ", ".join(MAPA)
    return f'''// Desenhos dos ícones: One UI, Samsung Electronics. Sem licença aberta, veja THIRD_PARTY_NOTICES.md.
package com.apps.is2gothic.ui.common

// Gerado por scripts/icones.py: não edite à mão.

/** Ícones do app. */
enum class G {{ {nomes} }}

/** Um traço do ícone, na grade de 24. Espessura zero quer dizer forma preenchida. */
internal class Traco(val d: String, val espessura: Float, val pontaRedonda: Boolean, val cantoRedondo: Boolean, val parImpar: Boolean)

internal object OneUi {{
    /** Lado da grade do desenho original. */
    fun lado(g: G): Float = when (g) {{
{chr(10).join(lados)}
    }}

    fun linear(g: G): List<Traco> = when (g) {{
{chr(10).join(r)}
    }}
}}
'''

if __name__ == "__main__":
    pasta = pathlib.Path(sys.argv[1])
    destino = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/java/com/apps/is2gothic/ui/common/OneUi.kt"
    destino.parent.mkdir(parents=True, exist_ok=True)
    destino.write_text(gerar(pasta))
    if len(sys.argv) > 2:  # folha de conferência
        import cairosvg
        o = ['<svg xmlns="http://www.w3.org/2000/svg" width="960" height="560" style="background:#fff">']
        for i, (g, n) in enumerate(MAPA.items()):
            x, y = (i % 10) * 96 + 24, (i // 10) * 110 + 20
            lado, ts = tracos(pasta, n)
            o.append(f'<g transform="translate({x},{y}) scale({48/lado})">')
            for d, l, c, j, e in ts:
                if l == 0: o.append(f'<path d="{d}" fill="#111" fill-rule="{"evenodd" if e else "nonzero"}"/>')
                else: o.append(f'<path d="{d}" fill="none" stroke="#111" stroke-width="{l}" stroke-linecap="{"round" if c else "butt"}" stroke-linejoin="{"round" if j else "miter"}"/>')
            o.append(f'</g><text x="{x}" y="{y+66}" font-size="11">{g}</text>')
        o.append("</svg>")
        cairosvg.svg2png(bytestring="".join(o).encode(), write_to=sys.argv[2])
