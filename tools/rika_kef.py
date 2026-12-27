"""Aref Ruqaa'da olmayan sağır kefi (ڭ) yazı tipinin kendi kef + üç noktasından üretir (yalnız dizgi için)."""
import sys
from fontTools.ttLib import TTFont
f = TTFont(sys.argv[1])
m = f['GSUB'].table.LookupList.Lookup[0].SubTable[0].mapping
m['uni06AC'] = [m['uni06AC'][0], m['uni062B'][1]]
for t in f['cmap'].tables:
    if t.isUnicode(): t.cmap[0x6AD] = 'uni06AC'
f.save(sys.argv[2])
