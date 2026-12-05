import json,urllib.request,urllib.parse,time,os,re,sys
UA={'User-Agent':'WaezAppBuild/1.0 (offline Islamic app; contact: dev@example.org) python-urllib'}
def api(params,base='https://ar.wikipedia.org/w/api.php'):
    url=base+'?'+urllib.parse.urlencode(params)
    return json.load(urllib.request.urlopen(urllib.request.Request(url,headers=UA),timeout=60))
outf='stories_wiki.json'
out=json.load(open(outf,encoding='utf-8')) if os.path.exists(outf) else []
have={x['n'] for x in out}
titles=json.load(open('story_titles.json',encoding='utf-8'))
deadline=time.time()+float(sys.argv[1] if len(sys.argv)>1 else 90)
for t in titles:
    if t in have: continue
    if time.time()>deadline: break
    try:
        d=api({'action':'query','format':'json','prop':'extracts','explaintext':'1','exchars':'6500','redirects':'1','titles':t})
        pages=d['query']['pages']
        p=list(pages.values())[0]
        txt=(p.get('extract') or '').strip()
        if len(txt)>=1200 and p.get('title'):
            txt=re.sub(r'\n{3,}','\n\n',txt)
            out.append({'n':p['title'],'t':txt,'s':'ويكيبيديا العربية','u':'https://ar.wikipedia.org/wiki/'+urllib.parse.quote(p['title'].replace(' ','_'))})
            json.dump(out,open(outf,'w',encoding='utf-8'),ensure_ascii=False)
            print('ok',p['title'],len(txt))
        else:
            print('short',t,len(txt))
    except Exception as e:
        print('ERR',t,e)
        time.sleep(15)
    time.sleep(1.1)
print('TOTAL',len(out))
