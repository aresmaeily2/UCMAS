#!/usr/bin/env python3
"""Generate docs/education/SME-REVIEW-PACK.md from the shipped curriculum JSON and HanaHintLadder.kt,
so the pack the SME reviews is exactly what the app shows. Run from the repo root."""
import json, re
d = json.load(open('app/src/main/assets/curriculum/mvp_curriculum_v1.json', encoding='utf-8'))
src = open('core-domain/src/main/kotlin/ir/abacus/kids/domain/hint/HanaHintLadder.kt', encoding='utf-8').read()
FA = str.maketrans('0123456789', '۰۱۲۳۴۵۶۷۸۹')
NAMES = {0: 'یکان', 1: 'دهگان', 2: 'صدگان'}
def beads(b):
    return '، '.join(f"{NAMES.get(x['rod'], x['rod'])}: {'بالایی ۵ + ' if x['heaven'] else ''}{str(x['earth']).translate(FA)} پایینی" for x in b) or '—'
def block(name):
    i = src.index(f'private fun {name}'); return src[i:src.index('\n    }\n', i)]
o = ['# بستهٔ بازبینی متخصص آموزشی (SME REVIEW PACK) — ۲۰۲۶-۱۲-۱۴\n',
     '**این سند تأییدیه نیست.** هیچ تأیید SME از روی سبز بودن آزمون‌ها صادر نشده و نمی‌شود. وضعیت فعلی محتوا در خود فایل: `' + d['authorApproval']['status'] + '`. فرم امضا در انتهای سند باید توسط فرد واجد صلاحیت (مربی رسمی چرتکه/محاسبات ذهنی یا متخصص آموزش ریاضی دبستان) پر شود.\n',
     'منبع: `app/src/main/assets/curriculum/mvp_curriculum_v1.json` (curriculumVersion ' + str(d['curriculumVersion']) + ') و `core-domain/.../hint/HanaHintLadder.kt`. این سند با `tools/content/gen_sme_pack.py` از همان فایل‌ها تولید می‌شود تا با محتوای واقعی اپ یکی باشد.\n',
     '## ۱. اصطلاحات و نام مهره‌ها (برای تأیید)\n| اصطلاح در اپ | معنا | نظر SME |\n|---|---|---|\n| مهرهٔ بالایی (بهشتی) | ارزش ۵ در هر ستون | |\n| مهرهٔ پایینی (زمینی) | ارزش ۱، چهار عدد در هر ستون | |\n| خط وسط (میله) | مهرهٔ چسبیده به آن «فعال» است | |\n| ستون یکان / دهگان / صدگان | از راست به چپ | |\n| دوست کوچک ۵ | جفت‌هایی که جمعشان ۵ است (۱+۴، ۲+۳) | |\n| دوست بزرگ ۱۰ | جفت‌هایی که جمعشان ۱۰ است | |\n| انتقال به دهگان | +۱ در دهگان، کم کردن دوست بزرگ از یکان | |\n| قرض از دهگان | −۱ در دهگان، افزودن دوست بزرگ به یکان | |\n',
     '## ۲. آزمون تشخیصی\n| شناسه | مهارت | متن پرسش | پاسخ درست | چیدمان مهره |\n|---|---|---|---|---|']
for x in d['diagnosticItems']:
    o.append(f"| {x['itemId']} | {x['skillId']} | {x['promptFa']} | {str(x['expectedNumber']).translate(FA)} | {beads(x.get('expectedBeads', []))} |")
for l in d['lessons']:
    o.append(f"\n## درس {l['skillId']} — {l['objectiveFa']}\n")
    we = l.get('workedExample')
    if we:
        o.append(f"**{we['titleFa']}** (شروع {str(we['startNumber']).translate(FA)}، پایان {str(we['finalNumber']).translate(FA)}؛ چیدمان پایانی: {beads(we.get('finalBeads', []))})\n")
        o += [f"{str(i).translate(FA)}. {s}" for i, s in enumerate(we['stepsFa'], 1)] + ['']
    o.append('| شناسه | نوع | راهنمایی‌شده | متن پرسش | پاسخ درست | چیدمان مهره | نظر SME |\n|---|---|---|---|---|---|---|')
    for x in l['exercises']:
        o.append(f"| {x['itemId']} | {x['promptType']} | {'بله' if x.get('guided') else 'خیر'} | {x['promptFa']} | {str(x['expectedNumber']).translate(FA)} | {beads(x.get('expectedBeads', []))} | |")
    if l.get('cpa'):
        o.append('\n**سه گام (لمس ← تصویر ← نماد، G23)**\n')
        o.append('| مفهوم | لمس (روی چرتکه) | تصویر (مدل و پرسش) | پاسخ تصویر | نماد | پاسخ نماد | نظر SME |\n|---|---|---|---|---|---|---|')
        for c in l['cpa']:
            p, x = c['pictorial'], c['abstract']
            sym = '+' if x['op'] == '+' else '−'
            o.append(f"| {c['titleFa']} | {c['concrete']['promptFa']} | {p['model']}: {p['questionFa']} | {str(p['answer']).translate(FA)} | {str(x['left']).translate(FA)} {sym} {str(x['right']).translate(FA)} = ؟ | {str(x['answer']).translate(FA)} | |")
o.append('\n## ۳. راهنمایی‌های هانا (پله ۱ و ۲؛ متن قالب‌ها)\nپله ۳ مثال هم‌ریخت با گام‌های موتور چرتکه است و پله ۴ یک تمرین مشابه با عددهای دیگر. در پله ۱ و ۲ اگر متن به‌طور اتفاقی عدد جواب را داشته باشد، این جمله جایگزین می‌شود: «' + re.search(r'NUMBER_FREE_HINT =\s*"([^"]+)"', src).group(1) + '»\n')
for name, title in [('shortText', 'پله ۱ (کوتاه)'), ('detailedText', 'پله ۲ (دقیق‌تر)')]:
    o.append(f'### {title}\n| دسته | متن | نظر SME |\n|---|---|---|')
    for m in re.finditer(r'HintCategory\.(\w+) -> (?:if \(.*?\) )?"([^"]+)"', block(name)):
        o.append(f"| {m.group(1)} | {m.group(2).replace('|', '/')} | |")
    o.append('')
o.append('عبارت‌هایی مانند `${fa(10 - ones)}` هنگام اجرا با عدد واقعی همان سؤال پر می‌شوند.\n')
o.append('## ۴. فرم امضا\n| مورد | مقدار |\n|---|---|\n| نام و سمت بازبین | |\n| صلاحیت (مدرک/سابقه) | |\n| تاریخ بازبینی | |\n| SHA مخزن بازبینی‌شده | |\n| نتیجه برای هر درس (تأیید / تأیید با اصلاح / رد) | |\n| فهرست اصلاحات لازم | |\n| امضا | |\n\nتا پر شدن این فرم، G17 و G48 در GAP-MATRIX در وضعیت BLOCKED می‌مانند.')
open('docs/education/SME-REVIEW-PACK.md', 'w', encoding='utf-8').write('\n'.join(o) + '\n')
print('SME-REVIEW-PACK.md written')
