import re,json,glob
BOOKS_AR={'The Book of Miscellany':'كتاب المقدمات','The Book of Good Manners':'كتاب الأدب',
'The Book About the Etiquette of Eating':'كتاب أدب الطعام','The Book of Dress':'كتاب اللباس',
'The Book of the Etiquette of Sleeping, Lying and Sitting etc':'كتاب آداب النوم والاضطجاع والسمر',
'The Book of Greetings':'كتاب السلام','The Book of Visiting the Sick':'كتاب عيادة المريض وتشييع الميت والصلاة عليه وحضور دفنه',
'The Book of Etiquette of Traveling':'كتاب آداب السفر','The Book of Virtues':'كتاب الفضائل',
"The Book of I'tikaf":'كتاب الاعتكاف','The Book of Hajj':'كتاب الحج','The Book of Jihad':'كتاب الجهاد',
'The Book of Knowledge':'كتاب العلم','The Book of Praise and Gratitude to Allah':'كتاب حمد الله تعالى وشكره',
"The Book of Supplicating Allah to Exalt the Mention of Allah's Messenger":'كتاب الصلاة على رسول الله صلى الله عليه وسلم',
'The Book of the Remembrance of Allah':'كتاب الأذكار','The Book of Du\'a (Supplications)':'كتاب الدعوات',
'The Book of the Prohibited actions':'كتاب الأمور المنهي عنها','The Book of Miscellaneous ahadith of Significant Values':'كتاب المنثورات والملح',
'The Book of Forgiveness':'كتاب الاستغفار'}
chapters=[]  # {book,title,nums}
cur=None; book=None
for f in sorted(glob.glob('pages/*.md')):
    txt=open(f,encoding='utf-8').read()
    for ln in txt.split('\n'):
        s=ln.strip()
        if s.startswith('Title:'):
            t=s[6:].strip()
            for en,ar in BOOKS_AR.items():
                if t.startswith(en): book=ar
            continue
        m=re.match(r'^-?\s*باب\s+(.+)$',s)
        if m:
            cur={'book':book,'title':'باب '+m.group(1).strip(),'nums':[]}
            chapters.append(cur); continue
        m2=re.match(r'^Riyad as-Salihin (\d+)$',s)
        if m2 and cur is not None:
            n=int(m2.group(1))
            if n not in cur['nums']: cur['nums'].append(n)
print('chapters',len(chapters))
allnums=[n for c in chapters for n in c['nums']]
print('hadith refs',len(allnums),'unique',len(set(allnums)),'min',min(allnums),'max',max(allnums))
missing=[n for n in range(1,1897) if n not in set(allnums)]
print('missing',len(missing),missing[:20])
empty=[c for c in chapters if not c['nums']]
print('chapters with 0 hadiths',len(empty),[c['title'][:40] for c in empty][:5])
print('books',len({c['book'] for c in chapters}), sorted({c['book'] for c in chapters})[:3])
json.dump(chapters,open('chapters.json','w'),ensure_ascii=False,indent=0)
