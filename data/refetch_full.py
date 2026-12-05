import json,urllib.request,urllib.parse,time,re
UA={'User-Agent':'WaezAppBuild/1.0 (offline Islamic app; contact: dev@example.org)'}
outf='stories_wiki.json'
out=json.load(open(outf,encoding='utf-8'))
def api(t):
    url='https://ar.wikipedia.org/w/api.php?'+urllib.parse.urlencode({'action':'query','format':'json','prop':'extracts','explaintext':'1','redirects':'1','titles':t})
    d=json.load(urllib.request.urlopen(urllib.request.Request(url,headers=UA),timeout=60))
    p=list(d['query']['pages'].values())[0]
    return p.get('title') or t, (p.get('extract') or '')
n=0
for x in out:
    if x.get('full'): continue
    try:
        title,txt=api(x['n'])
        txt=txt.strip()
        if len(txt)>6000:
            cut=txt[:6000]
            k=max(cut.rfind('. '),cut.rfind('۔'),cut.rfind('\n'))
            txt=cut[:k+1] if k>3000 else cut
        x['t']=re.sub(r'\n{3,}','\n\n',txt)
        x['n']=title
        x['full']=1
        n+=1
        json.dump(out,open(outf,'w',encoding='utf-8'),ensure_ascii=False)
        print('ok',title,len(txt),flush=True)
    except Exception as e:
        print('ERR',x['n'],e,flush=True); time.sleep(10)
    time.sleep(1.0)
print('done',n,'total',len(out))
