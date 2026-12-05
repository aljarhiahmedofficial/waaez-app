import json,re,glob,unicodedata
DIA=re.compile(r'[\u0617-\u061A\u064B-\u0652\u0670\u06D6-\u06ED\u200c-\u200f]')
def norm(s):
    s=DIA.sub('',s)
    s=re.sub(r'[^\w\u0621-\u064A ]',' ',s)
    s=re.sub(r'\s+',' ',s).strip()
    return s
# 1) osamayy -> ordered stream of tokens
d=json.load(open('riyad-salihin-osamayy.json',encoding='utf-8'))
ents=[]
for b in d:
    c=b.get('content') or ''
    nums=[int(m.group(1)) for m in re.finditer(r'(?m)^\s*(\d+)\s*[-–]\s',c)]
    ents.append({'book':b['book'],'c':c,'first':min(nums) if nums else None})
ents.sort(key=lambda e:(e['first'] is None, e['first'] or 0))
tokens=[]  # ('bab',title) or ('hd',num,text)
for e in ents:
    lines=e['c'].split('\n')
    cur=None;buf=[]
    for ln in lines:
        mb=re.match(r'^\s*باب\s+(.{3,120})$',ln.strip())
        mh=re.match(r'^\s*(\d+)\s*[-–]\s*(.*)$',ln.strip())
        if mb:
            if cur: tokens.append(cur)
            cur=['bab',mb.group(1).strip()]; buf=[]
        elif mh:
            if cur: tokens.append(cur)
            cur=['hd',int(mh.group(1)),mh.group(2)]; buf=[mh.group(2)]
        else:
            if cur: cur.append(ln); 
            if cur and cur[0]=='hd': buf.append(ln)
    if cur: tokens.append(cur)
def tok_text(t):
    return ' '.join(x for x in t[2:] if isinstance(x,str))
stream=[]  # (type, payload)
for t in tokens:
    if t[0]=='bab': stream.append(('bab',t[1]))
    else: stream.append(('hd',t[1],tok_text(t)))
print('stream tokens',len(stream),'bab',sum(1 for s in stream if s[0]=='bab'),'hd',sum(1 for s in stream if s[0]=='hd'))
# 2) sunnah hadiths
items=[]
for f in sorted(glob.glob('sunnah/*.json')):
    items+=json.load(open(f,encoding='utf-8-sig'))
def num(it):
    m=re.search(r'Riyad as-Salihin (\d+)',it.get('reference',''))
    return int(m.group(1))
items=[it for it in items if num(it)]
items.sort(key=num)
print('sunnah hadiths',len(items))
# 3) greedy alignment
si=0; matched=0; miss=[]
h2bab={}
cur_bab='عام'
for it in items:
    n=num(it); target=norm(it['arabic'])[:70]
    found=False
    j=si
    while j<len(stream) and j<si+12:
        s=stream[j]
        if s[0]=='bab': cur_bab=s[1]
        else:
            if norm(s[2])[:70]==target[:70] or (len(target)>25 and target[:40] in norm(s[2])):
                matched+=1; si=j+1; found=True; h2bab[n]=cur_bab; break
        j+=1
    if not found:
        miss.append(n); h2bab[n]=cur_bab
print('matched',matched,'of',len(items),'=%.1f%%'%(100*matched/len(items)))
print('miss first',miss[:20],'total miss',len(miss))
babs=[]
for s in stream:
    if s[0]=='bab' and (not babs or babs[-1]!=s[1]): babs.append(s[1])
print('distinct consecutive bab titles',len(babs))
import collections
c=collections.Counter(h2bab.values())
print('hadiths per bab: max',c.most_common(3))
print('babs with 0 hadiths',sum(1 for b in babs if c.get(b,0)==0))
json.dump({'h2bab':h2bab,'babs':babs},open('/tmp/align.json','w'),ensure_ascii=False)
