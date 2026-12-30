#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Yago Roberto Reis Costa
"""Gera o ícone do app: uma caixa fechada branca sobre fundo azul, com luz e sombra suaves. Desenho próprio.

Saídas, em app/src/main/res/drawable: ic_launcher_background.xml, ic_launcher_foreground.xml e, para os ícones
temáticos do Android, ic_launcher_monochrome.xml. Uso: python3 scripts/icone_app.py
"""
import pathlib

# Cantos da caixa na grade de 108x108: topo, direita, base e esquerda, e o canto da frente (C)
T,R,BR,Bo,BL,L,C=(54,29.5),(75,41.5),(75,66.5),(54,78.5),(33,66.5),(33,41.5),(54,53.5); r=3.4
def vai(a,b,k):
    d=((b[0]-a[0])**2+(b[1]-a[1])**2)**.5; return (a[0]+(b[0]-a[0])*k/d,a[1]+(b[1]-a[1])*k/d)
med=lambda a,b:((a[0]+b[0])/2,(a[1]+b[1])/2)
n=lambda p:f'{round(p[0],2):g},{round(p[1],2):g}'
def canto(a,v,b):  # canto arredondado de v, vindo de a para b: início, controle, fim, e as duas metades
    i,f=vai(v,a,r),vai(v,b,r); c1,c2=med(i,v),med(v,f); return i,v,f,c1,med(c1,c2),c2
cT,cR,cBR,cB,cBL,cL=canto(L,T,R),canto(T,R,BR),canto(R,BR,Bo),canto(BR,Bo,BL),canto(Bo,BL,L),canto(BL,L,T)
CX='M'+n(cT[0])+''.join((' L'+n(k[0]) if k is not cT else '')+f' Q{n(k[1])} {n(k[2])}' for k in (cT,cR,cBR,cB,cBL,cL))+' Z'
TOPO=f'M{n(cL[4])} Q{n(cL[5])} {n(cL[2])} L{n(cT[0])} Q{n(T)} {n(cT[2])} L{n(cR[0])} Q{n(cR[3])} {n(cR[4])} L{n(C)} Z'
ESQ=f'M{n(cL[4])} L{n(C)} L{n(cB[4])} Q{n(cB[5])} {n(cB[2])} L{n(cBL[0])} Q{n(BL)} {n(cBL[2])} L{n(cL[0])} Q{n(cL[3])} {n(cL[4])} Z'
DIR=f'M{n(cR[4])} Q{n(cR[5])} {n(cR[2])} L{n(cBR[0])} Q{n(BR)} {n(cBR[2])} L{n(cB[0])} Q{n(cB[3])} {n(cB[4])} L{n(C)} Z'
pt=lambda a,b,t:(a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t)
f1,f2=pt(T,R,.37),pt(T,R,.63); g1,g2=pt(L,C,.37),pt(L,C,.63); h=12.5
FT=f'M{n(f1)} L{n(f2)} L{n(g2)} L{n(g1)} Z'
p1,p2=(g1[0],g1[1]+h),(g2[0],g2[1]+h); v=med(p1,p2)
FF=f'M{n(g1)} L{n(g2)} L{n(p2)} L{n((v[0],v[1]-3.4))} L{n(p1)} Z'  # ponta da fita recortada em V
# elemento: (caminho, preenchimento, traço, largura); cor "#AARRGGBB" ou ("lin",x1,y1,x2,y2,paradas) ou ("rad",cx,cy,r,paradas)
Q='M0,0h108v108h-108z'
FUNDO=[(Q,('lin',18,18,90,90,[(0,'#FF4D9BFF'),(.55,'#FF3573EA'),(1,'#FF2A47CF')]),None,0),(Q,('rad',40,22,52,[(0,'#59FFFFFF'),(1,'#00FFFFFF')]),None,0)]
def sombra(cor,camadas=26,maior=25):  # sombra macia: contornos cada vez mais largos, quase transparentes
    a,b,c,d,e,f=[(54+(x-54)*.7,58.5+(y-54)*.7) for x,y in (T,R,BR,Bo,BL,L)]; p='M'+' L'.join(map(n,(a,b,c,d,e,f)))+' Z'
    return [(p,cor,cor,1+maior*i/(camadas-1)) for i in range(camadas)]
CAIXA=sombra('#060A1F6B')+[(CX,'#FFDCE7FC',None,0),
 (TOPO,('lin',54,29.5,54,53.5,[(0,'#FFFFFFFF'),(1,'#FFF1F6FF')]),None,0),
 (ESQ,('lin',33,42,54,78,[(0,'#FFF3F7FF'),(1,'#FFC6D8F9')]),None,0),
 (DIR,('lin',75,42,54,78,[(0,'#FFC3D6F9'),(1,'#FF8FB0EF')]),None,0),
 (FT,('lin',64,34,43,47,[(0,'#FF9CC0FA'),(1,'#FF6A9BF3')]),None,0),
 (FF,('lin',43,46,43,60,[(0,'#FF5A8DEE'),(1,'#FF3F72DF')]),None,0)]

# Uma cor só: as faces se separam pela transparência, e a fita fica vazada
MONO = [(TOPO + ' ' + FT, '#FF000000', None, 0), (ESQ + ' ' + FF, '#B3000000', None, 0), (DIR, '#73000000', None, 0)]


def tinta(c, atributo):
    """Atributo simples, para a cor, ou elemento de degradê."""
    if c is None:
        return '', ''
    if isinstance(c, str):
        return f' android:{atributo}="{c}"', ''
    if c[0] == 'lin':
        g = f'android:type="linear" android:startX="{c[1]}" android:startY="{c[2]}" android:endX="{c[3]}" android:endY="{c[4]}"'
    else:
        g = f'android:type="radial" android:centerX="{c[1]}" android:centerY="{c[2]}" android:gradientRadius="{c[3]}"'
    itens = ''.join(f'<item android:offset="{o}" android:color="{x}" />' for o, x in c[-1])
    return '', f'        <aapt:attr name="android:{atributo}"><gradient {g}>{itens}</gradient></aapt:attr>\n'


def vetor(partes):
    s = ['<?xml version="1.0" encoding="utf-8"?>\n<!-- Ícone do app: desenho próprio, gerado por scripts/icone_app.py -->\n'
         '<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt"\n'
         '    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n']
    for d, cheio, traco, largura in partes:
        a1, e1 = tinta(cheio, 'fillColor')
        a2, e2 = tinta(traco, 'strokeColor')
        linha = f' android:strokeWidth="{largura:g}" android:strokeLineJoin="round" android:strokeLineCap="round"' if traco else ''
        s.append(f'    <path android:fillType="evenOdd" android:pathData="{d}"{a1}{a2}{linha}' + (f'>\n{e1}{e2}    </path>\n' if e1 or e2 else ' />\n'))
    return ''.join(s) + '</vector>\n'


if __name__ == '__main__':
    pasta = pathlib.Path(__file__).resolve().parent.parent / 'app/src/main/res/drawable'
    for nome, partes in (('background', FUNDO), ('foreground', CAIXA), ('monochrome', MONO)):
        (pasta / f'ic_launcher_{nome}.xml').write_text(vetor(partes), encoding='utf-8')
