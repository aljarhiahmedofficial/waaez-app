import json,urllib.request,urllib.parse,time,os,re
UA={'User-Agent':'WaezAppBuild/1.0 (offline Islamic app; contact: dev@example.org)'}
outf='stories_wiki.json'
out=json.load(open(outf,encoding='utf-8'))
have={x['n'] for x in out}
famous=['أبو بكر الصديق','عثمان بن عفان','أبو هريرة','بلال بن رباح','سلمان الفارسي','مصعب بن عمير','سعد بن أبي وقاص','أبو عبيدة بن الجراح','حمزة بن عبد المطلب','زيد بن حارثة','أنس بن مالك','جابر بن عبد الله','أبو ذر الغفاري','عمار بن ياسر','عبد الله بن مسعود','معاذ بن جبل','أبو الدرداء','عبد الله بن عمر','أبو سعيد الخدري','أبو موسى الأشعري','أم سلمة','خديجة بنت خويلد','صفية بنت حيي','سمية بنت خياط','حفصة بنت عمر','أبي بن كعب','سعد بن معاذ','الزبير بن العوام','طلحة بن عبيد الله','أم عمارة نسيبة بنت كعب']
def api(params):
    url='https://ar.wikipedia.org/w/api.php?'+urllib.parse.urlencode(params)
    return json.load(urllib.request.urlopen(urllib.request.Request(url,headers=UA),timeout=60))
for t in famous:
    if t in have: continue
    try:
        d=api({'action':'query','format':'json','prop':'extracts','explaintext':'1','exchars':'6500','redirects':'1','titles':t})
        p=list(d['query']['pages'].values())[0]
        txt=(p.get('extract') or '').strip()
        if len(txt)>=1200:
            txt=re.sub(r'\n{3,}','\n\n',txt)
            out.append({'n':p['title'],'t':txt,'s':'ويكيبيديا العربية','u':'https://ar.wikipedia.org/wiki/'+urllib.parse.quote(p['title'].replace(' ','_'))})
            json.dump(out,open(outf,'w',encoding='utf-8'),ensure_ascii=False)
            print('ok',p['title'],len(txt))
        else:
            print('short',t,len(txt))
    except Exception as e:
        print('ERR',t,e); time.sleep(20)
    time.sleep(3.5)
print('TOTAL',len(out))
