"""ihlas_metin.txt -> nesih.html (okuma uygulamasından kopyalanan metin).
Üçüncü argüman "rika" ise Aref Ruqaa ile dizer; âyet ve hadisler nesih kalır."""
import re, sys
t = open(sys.argv[1]).read()
t = t.replace('هٔ\u200cِ', 'ۀِ').replace('هٔ\u200c', 'ۀ').replace('٭', '۞')
t = re.sub('\u200cـ(?=[﴿(])|\u200cـ(?=[﴾)])', '', t)          # uygulamanın dizgi artıkları
t = t.replace('ترجيح ايتمك"', 'ترجيح ايتمك»')                  # kaynakta açılışı olmayan tırnak
t = re.sub(r'"([^"]*)"', r'«\1»', t).replace('بيلير.گويا', 'بيلير. گويا')
t = re.sub(r'﴿[^﴾]*﴾', lambda m: m[0].replace('وَ ', 'وَ'), t)    # âyetlerde vav bitişik
t = re.sub('\u200c(?=\\s|$)', '', t, flags=re.M)
# Hâşiyeler: yerine işaret konur, metni paragrafın altına iner
notlar = []
def al(m): notlar.append(m[1].strip()); return ' (حاشيه)\n@%d\n' % (len(notlar) - 1)
t = re.sub(r'\s*﴿(\(حاشيه\):[^﴾]*)﴾', al, t)
t = re.sub(r'(\(حاشيه\))\n@1\n\s*(،[^\n]*)', r'\1\2\n@1', t)
P = [x.strip() for s in t.split('\n') for x in re.split(' {4,}', s) if x.strip()]
out = []
for i, x in enumerate(P):
    if x[0] == '@': c, x = 'hasiye', notlar[int(x[1:])]
    elif i == 0: c = 'baslik'
    elif x[0] == '﴿' or i in (1, 3): c = 'orta'
    elif len(x) < 40 and x.endswith(':') : c = 'ara'
    else: c = ''
    for y in (re.findall(r'[^۞]+۞(?:﴾)?', x) if c == 'orta' and x.count('۞') > 2 else [x]): out.append((c, y.strip()))
# Her kelime bölünmez kutu: iki yana yaslama harf bağlantılarını koparamaz
kutu = lambda x: ' '.join(f'<i>{w}</i>' for w in x.split(' ') if w)
RIKA = '''@font-face{font-family:R;src:url(ArefRuqaa-Regular.ttf)} body{font:62px/2.05 R,A} b,.ayet{font-family:A;font-weight:400} .ayet:not(.orta){font-family:R,A}'''
rika = sys.argv[3:] == ['rika']
if rika: out = [(c + ' ayet' if '﴿' in x or '۞' in x else c, re.sub('﴿[^﴾]*﴾', lambda m: '<b>' + m[0].replace(' ', '\u00a0') + '</b>', x) if c != 'orta' else x) for c, x in out]
body = '\n'.join(f'<p class="{c}">{kutu(x)}</p>' for c, x in out)
open(sys.argv[2], 'w').write(f'''<!doctype html><html dir="rtl" lang="ota"><meta charset="utf-8"><style>
@font-face{{font-family:A;src:url(Amiri-Regular.ttf)}}
html{{overflow:visible}}
body{{margin:0 70px;font:62px/2.05 A;color:#000}} p{{margin:0 0 .18em;text-align:justify;orphans:2;widows:2}}
.baslik{{font-size:104px;line-height:1.7;text-align:center}} .orta{{text-align:center}}
.ara{{font-size:74px;break-after:avoid;margin-top:.2em}} .hasiye{{font-size:54px;border-top:3px solid #000;padding-top:.1em}}
{RIKA if rika else ''}
i{{font-style:normal;display:inline-block}}
</style>{body}</html>''')
for c, x in out: print(c or '-', len(x), x[:40], '…', x[-25:])
