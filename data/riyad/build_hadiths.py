import re,json,glob,os
chapters=json.load(open('chapters.json',encoding='utf-8'))
items=[]
for f in sorted(glob.glob('sunnah/*.json')):
    items+=json.load(open(f,encoding='utf-8-sig'))
def num(it):
    m=re.search(r'Riyad as-Salihin\s+(\d+)',it.get('reference','') or '')
    return int(m.group(1)) if m else None
H={}
for it in items:
    n=num(it)
    if n and it.get('arabic','').strip(): H[n]=it
print('hadith records',len(H))
TAKHR=re.compile(r'\(\(([^()]{2,140})\)\)')
def grade(t):
    ms=TAKHR.findall(t)
    if ms: return ms[-1].strip()
    m=re.search(r'(رواه\s[^.]{2,90})',t)
    return m.group(1).strip() if m else ''
NARR=[re.compile(r'^و?عن\s+(.{3,90}?)\s+رضي\s+الله'),
      re.compile(r'^و?عن\s+(.{3,70}?)\s+(?:قال|قالت|أن|أنه|أنها|:)\s')]
def narrator(t):
    s=t.strip()
    for r in NARR:
        m=r.search(s)
        if m: return m.group(1).strip()
    return ''
books=[];seen={}
tot=0;withg=0;witha=0
for c in chapters:
    if c['book'] not in seen:
        seen[c['book']]={'t':c['book'],'chapters':[]}; books.append(seen[c['book']])
    ch={'t':c['title'],'items':[]}
    for n in c['nums']:
        it=H.get(n)
        if not it: continue
        t=it['arabic'].strip()
        g=grade(t); a=narrator(t)
        if g: withg+=1
        if a: witha+=1
        ref='رياض الصالحين %d'%n
        ch['items'].append({'n':n,'t':t,'g':g,'a':a,'r':ref})
        tot+=1
    if ch['items']: seen[c['book']]['chapters'].append(ch)
books=[b for b in books if b['chapters']]
print('books',len(books),'chapters',sum(len(b['chapters']) for b in books),'hadiths',tot)
print('with grade',withg,'with narrator',witha)
os.makedirs('/home/sandbox/waed/assets',exist_ok=True)
json.dump({'books':books},open('/home/sandbox/waed/assets/hadiths.json','w',encoding='utf-8'),ensure_ascii=False)
print('bytes',os.path.getsize('/home/sandbox/waed/assets/hadiths.json'))
b=books[0]; print('sample book',b['t'],'chapters',len(b['chapters']))
print('sample chapter',b['chapters'][0]['t'],len(b['chapters'][0]['items']))
print(json.dumps(b['chapters'][0]['items'][0],ensure_ascii=False)[:400])
