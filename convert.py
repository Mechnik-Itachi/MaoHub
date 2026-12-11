import re, glob, os
J='app/src/main/java/com/maohub/'
RES='app/src/main/res/'
def rd(p): return open(p,encoding='utf-8',newline='').read()
def wr(p,s): open(p,'w',encoding='utf-8',newline='').write(s)
def camel(s):
    a=s.split('_'); return a[0]+''.join(x[:1].upper()+x[1:] for x in a[1:])
def direct_ids(layout):
    sets=[]
    for f in glob.glob(RES+'layout*/%s.xml'%layout):
        x=re.sub(r'(?s)<!--.*?-->|<include\b.*?>','',rd(f))
        sets.append(set(re.findall(r'android:id="@\+?id/(\w+)"',x)))
    return set.intersection(*sets) if sets else set()
BV=re.compile(r'@BindView\(\s*R\.id\.(\w+)\s*\)\s*([\w.<>\[\] ]+?)\s+(\w+)\s*;')
OC=re.compile(r'[ \t]*@OnClick\(\s*\{?([^)}]*)\}?\s*\)[ \t]*\r?\n(?=[ \t]*(?:public |protected |private )?void\s+(\w+)\s*\(([^)]*)\))')
done,skip=[],[]
for p in sorted(glob.glob(J+'ui/**/*.java',recursive=True)):
    s=rd(p)
    if '@BindView' not in s or '/base/' in p.replace(os.sep,'/'): continue
    name=os.path.basename(p)[:-5]
    kind='adapter' if name.endswith('Adapter') else 'fragment' if name.endswith('Fragment') else 'activity' if name.endswith('Activity') else None
    lays=set(re.findall(r'R\.layout\.(\w+)',s))
    anns=set(re.findall(r'@(Bind\w+|On[A-Z]\w*)\(',s))
    fields=BV.findall(s); clicks=OC.findall(s)
    why=None
    if not kind: why='not activity/fragment/adapter'
    elif len(lays)!=1: why='several layouts'
    elif anns-{'BindView','OnClick'}: why='other annotations'
    elif len(fields)!=s.count('@BindView') or len(clicks)!=s.count('@OnClick('): why='unusual syntax'
    elif kind=='adapter' and (clicks or len(re.findall(r'super\(itemView\);',s))!=1): why='complex ViewHolder'
    if not why:
        lay=lays.pop()
        want={f[0] for f in fields}
        for ids,_,_ in clicks: want|=set(re.findall(r'R\.id\.(\w+)',ids))
        miss=want-direct_ids(lay)
        if miss: why='ids not in layout: '+','.join(sorted(miss))
    if why: skip.append(name+': '+why); continue
    cls=camel('_'+lay)+'Binding'
    nl='\r\n' if '\r\n' in s else '\n'
    s=OC.sub('',s)
    s=BV.sub(lambda m:m.group(2)+' '+m.group(3)+';',s)
    root={'activity':'((android.view.ViewGroup) findViewById(android.R.id.content)).getChildAt(0)',
          'fragment':'root','adapter':'itemView'}[kind]
    body=['%s binding = %s.bind(%s);'%(cls,cls,root)]
    body+=['%s = binding.%s;'%(f,camel(i)) for i,_,f in fields]
    byid={i:f for i,_,f in fields}
    for ids,m,params in clicks:
        for i in re.findall(r'R\.id\.(\w+)',ids):
            body.append('binding.%s.setOnClickListener(v -> %s(%s));'%(camel(i),m,'v' if params.strip() else ''))
    if kind=='adapter':
        s=re.sub(r'([ \t]*)super\(itemView\);',lambda m:m.group(0)+''.join(nl+m.group(1)+l for l in body),s)
    else:
        sig='onBindViews()' if kind=='activity' else 'onBindViews(android.view.View root)'
        sup='super.onBindViews();' if kind=='activity' else 'super.onBindViews(root);'
        meth=['@Override','protected void '+sig+' {','    '+sup]+['    '+l for l in body]+['}']
        i=s.rindex('}')
        s=s[:i]+nl+nl.join('    '+l for l in meth)+nl+s[i:]
    s=re.sub(r'import butterknife\.(BindView|OnClick);\r?\n','',s)
    s=re.sub(r'(?m)^(package [^\n]*\n)',lambda m:m.group(1)+nl+'import com.maohub.databinding.%s;'%cls+nl,s,count=1)
    wr(p,s); done.append(name)

def patch(p,old,new):
    s=rd(p)
    assert s.count(old)==1,(p,old)
    wr(p,s.replace(old,new))
a=J+'ui/activity/base/BaseActivity.java'
patch(a,'ButterKnife.bind(getActivity());','ButterKnife.bind(getActivity());\n            onBindViews();')
patch(a,'@LayoutRes protected abstract int getContentView();','@LayoutRes protected abstract int getContentView();\n\n    protected void onBindViews(){}')
f=J+'ui/fragment/base/BaseFragment.java'
patch(f,'unbinder = ButterKnife.bind(this, fragmentView);','unbinder = ButterKnife.bind(this, fragmentView);\n        onBindViews(fragmentView);')
patch(f,'protected abstract int getLayoutId();','protected abstract int getLayoutId();\n\n    protected void onBindViews(View root){}')
print('DONE',len(done),done); print('SKIPPED',*skip,sep='\n')
