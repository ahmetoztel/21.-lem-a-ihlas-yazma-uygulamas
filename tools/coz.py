import re,json,sys
def coz(s):
    ps=re.findall(r'streamController\.enqueue\((".*?(?<!\\)(?:\\\\)*")\)',s,re.S)
    t=''.join(json.loads(p) for p in ps); a=json.JSONDecoder().raw_decode(t)[0]; memo={}
    def v(i):
        if not isinstance(i,int) or i<0: return None
        if i in memo: return memo[i]
        x=a[i]
        if isinstance(x,dict):
            r=memo[i]={}
            for k,w in x.items(): r[v(int(k[1:]))]=v(w)
            return r
        if isinstance(x,list):
            if x and isinstance(x[0],str): return x
            r=memo[i]=[]; r.extend(v(w) for w in x); return r
        return x
    return v(0)
if __name__=='__main__':
    sys.setrecursionlimit(9999)
    def gez(o,p,seen,d=0):
        if id(o) in seen or d>14: return
        if isinstance(o,dict):
            seen.add(id(o))
            if 'slug' in o: print(p,{k:(x if not isinstance(x,(dict,list)) else type(x).__name__+str(len(x))) for k,x in o.items()}); 
            for k,x in o.items(): gez(x,p+'/'+str(k),seen,d+1)
        elif isinstance(o,list):
            seen.add(id(o))
            for x in o[:2]: gez(x,p+'[]',seen,d+1)
    gez(coz(open(sys.argv[1]).read()),'',set())
