"""risale.online kitap sayfalarından (kitap.txt + kit/<kitap>.html) assets/kitaplar.json üretir: python3 katalog.py <çıktı>"""
import json,re
import sys; sys.path.insert(0,'.'); sys.setrecursionlimit(9999)
from coz import coz
import glob
K=[]
for b in open('kitap.txt').read().split():
    v=coz(open(f'kit/{b}.html').read())['loaderData']['tr:oku-iframe-eser']['veri']; e=v['eser']; f=v.get('fihrist') or []
    f=sorted(f,key=lambda x:(x['sayfa'],x['id'])); K.append((e['sira'],e,f))
K.sort(key=lambda x:x[0])
def tem(x): return re.sub(r'\s+',' ',x or '').strip().strip('"“”').strip()
out=[]
for s,e,f in K:
    B=[]; ilk=f[0]['sayfa'] if f else 9
    if ilk>1: B.append({'s':'','a':'Baş kısım' if f else 'İlk 8 sayfa','m':'','n':1,'son':ilk-1})
    for x in f:
        a,m=tem(x['latince_baslik']),tem(x['latince_metin'])
        if a in ('-',''): a,m=m,''
        B.append({'s':x['slug'],'a':a or x['slug'],'m':m if m!=a and m!='-' else '','n':x['sayfa']})
    out.append({'s':e['slug'],'a':e['latince'],'o':e['osmanlica'],'t':e['tur'],'n':e['sayfa_sayisi'],'b':B})
json.dump(out,open(sys.argv[1],'w'),ensure_ascii=False,separators=(',',':'))
