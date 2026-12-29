#!/usr/bin/env bash
# Airkey v4.25.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="e3036e9f1c3b21a95f6c32c79e054fdcbb3ab5866cf1ed51866ccd973374fd56"
P=""
for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null||true)" /usr/bin/python3; do
  [ -x "$c" ]||continue;[ "$c" = "/usr/bin/python3" ]&&[ "$(uname)" = "Darwin" ]&&! xcode-select -p >/dev/null 2>&1&&continue;P="$c";break
done
[ -n "$P" ]||{ echo "[FAIL] No python3" >&2; exit 1; }
"$P" -c 'import hashlib,lzma,os,sys; a="0123456789abcdefghijklmnopqrstuvwxyz-=[];,./"; t=open(sys.argv[1],"r",encoding="ascii").read(); s="".join(t.split("---AK"+"B44---",1)[1].split()).lower(); len(s)%3!=1 or sys.exit("b44"); m=bytearray(); [m.extend((a.index(s[i])+a.index(s[i+1])*44+(a.index(s[i+2])*1936 if i+2<len(s) else 0)).to_bytes(2 if i+2<len(s) else 1,"big")) for i in range(0,len(s),3)]; r=lzma.decompress(m); hashlib.sha256(r).hexdigest()==sys.argv[3] or sys.exit("SHA mismatch"); open(sys.argv[2],"wb").write(r); os.chmod(sys.argv[2],0o755); print("[OK]",sys.argv[2])' "$0" "$O" "$H"
[ "${1:-}" = "--extract-only" ] && exit 0
exec "$O" "$@"
---AKB44---
4dc0003t0j=xj=xj=xsvx0e2rx8vbi7=6vwfl[6/dbviv=cq0=7o;i3a1,7k/170wb-7kqym6;n9;9ptjijx[rexlh91f-7gkwcbiu89xgx05er=zd1=oexmgimw0vy[9ycka;1ess-=eh11hcwb4fal7907cpng-5mgd6tm[t8ufvhyelxh-8u]zqv[1.8q2fe0zp,n
4nrxt0gd0bwe6236c9pr=qjad.21zwhjas,;gdxlyjqg92nw0//2y1a[lxllejw6=4bzjx,n5kw8.mk6hfwt2]jlu]deskm0rq9plray]j12tlnnz4q7;tl-6kcgg36gad0mquyk4,k;bf3r2m/i5,d1.7ydc=f5,/u];2x5fpee5[lf[l/nj5dgf109dojy46r9,12y
x6514gh35u3kfk9zugze9]o4of/65]vbsw4hepyw8tk7.uk;naebk1savdqy2g,x8yk0itu2ngm;9,,n/.afql0wr/-5q=dql7pfnebsj775=u7kguarulap=e3n31z3nshwqk2s2wphpgny/426s;qg09v4qi1]8-ulu;ta9u9rj4[1;r3-dwex88-etyja2bmh4g0w
gb4,v7]9jxhw02ndmtz[12k07]4k,s/5m;sel=s/i47gviwv6fsxr0zhsapxhdnfb6hlredpl1i[fnx/os3i9d5;hi.3lh4kg;m3l0he6ug4pxkop1j9nf23/njkr5,fd-st=cr;-a3fcl6n9[22;c6hl1o2-hkrlmfdqiagon2en6m2c,li5v8w[kof9;x90tns422w
ihwaj]e8srgxan/bnxh0ytaq03xxbg8=y9wttjw7d4og57uqu,oiyxrhettv59uwiex7]9u/77vj9v7c0nmel8jhhjc,4fpg6k;rh2l.9g]xvm2ds/tllmashqyktvoxqjcz23k0,v97bwvikrv4=wqo0ua3pm6pggp4aj=lr;bgops-7jf-6pkke]jzpkruo[-mk,px
087yqmu1tvqnqe5[1shn6nob;e129v[p2por7e9jmo5nrsrg5xghxfbad2s6sd0fldsq[opyn7n24bwdmd6;ynhdetvv0;c98a3]6]948rbxewj.dxoi3]5ez0;q73i2is4yug-o9gdg,kej-hvz53z97rtk30i/l/49vqk6g49g0=7ii-jdyanq7o0q8=wtxeqqq41t
ex97uawsquq7b.n3lblqkiq21]9v3hz.4pda3mw=o5.hxxjdvc75jga-bmortkw-5pkzv1vbwpg;c3z4ot2lx/ov[5;3n;u2sgh,1s.xcdxhi=1enp1qiyf4s2n1g8;/pv;p1gdpz4kcv3nf2poyxpi80b,ug7xmtfi.e.ksi,rff74-09r84olwnuy-mf46,zgmfv-7
w-xmm]1fgl43dwhpgq8inamks5;rf57xvp;3l.03=pp4.67171.gbnxlop5rrgub2i1lsknvbcoq4b15n59zwkoi[kpdoa6xeyc0,tdqhg;0wqi41hepe2qswvxq[e6mp4i3mdcs]9kcc2lxs=a6vnx09tpald[jtaq[z8mztmnjb[w=.ggo6,mt283/mfii7uq8-5ew
mcoekyptqm5k,d13gdwqbw0-fv6nwqpo7alsjnxkoakcgi7zwxsla8mu32wgmiudqmj8vanlif;9x7mjupi14hlmwyzv3rgvjx30j9wirpujf23rs-moxzhbyvo1r8i29r1lmlbbuiallfhc3add9gfj8bil.h.epjsq7/epn46tqzw4d-pdvmh1ncfdoywgwrk9fl=l
9mx846dp3s]92hxq0i69s7vc8w7cxh=4x34hxste7nv29657357k8x,f7u8osz6]aadk6l]vf-xmin3qtdhhr.htg6-f0n0h]lo=abh=qjkx0wvruxi4aorgm]93ak69uul49ha3=e8.cplxtwtlvfm0x6giljt-3nmek/ym3;cti3u1xbmaf/b5haiv7/n6/ongz0zc
15c6i2ul.j4cs;89ifcm-nelsxq9[ghslcszetzq6ufqkhok91vkj9o0hd2.3l-azpgig9lrp]1n5lfg=7]sx=bwoa8]fugnlc[f475fsu7p1tpja]l4sv76pqgwf]43vqi-8.vd/[cyxmqqec95x5j=/f]muc[nsc0rehrj657a6xafe8hh8-m16=gzvpytcxar856s
]ifit9[h296gb2wf2aqn4oopctakg8uuuaoa]ik1t-pgqluw5c6fu[fqc.lh7f5jqfuc-4e,i3yjc8nvqfwmokm8pyaq][t,iwddu55bf013duxv5a.h-biw80j3i[.f55mhs14]it9ht,nv/6wzh;ddjbi1ohu,k3ysz20rnx-re3[i-8h--uv6lrj9y;q46ht8fi6f
ztvje70385;bnkw7lr3.kf7q5ureji7s697pscd2/09911p5.8e9lp[;1c]n.]i965kl001f8bfnpqum3yme,qlvnnbhvtp2]2c9mvdyu5cd11gd67zdl6bmu[gehe5css2fyoa,gi0xgggnetu[51jf4=hs2/o4[6gr5muw77sh/jmp29]osf2e99o8b698m806snq4
3m1ccs0.gxqin560fsf2p64rigjc37ra=x[u3-3s6ekfqh,x25bcuonzu1[;7mgab3a[cs.i6,cqh=m0gbw-cgvl9rivg3kiqv.02.2g6uflv2whzv8..engke1n14p/[q[ctse1xoaizuifpzskifoxbtdgd;77,3o]1sdgs9;in]qk5dac619x9sgbftepvp-30x0d
[okm6]hpq3l/xizmolf2bv4lkvfe5azf=gq,9bb5m6ooj4bmfaadolg571g/hbar2p[5/zpsli4d9aho5[be7gm9n-5fv4c8uo2v69gu[]165gm0r1u7/]cu]jb]ht9r1qm37iwi67rktw1iibxtgdy1cr194ko1oyji.s00mfulnyxrr-nf2jd4prjxa9p4ef/=qdr5
=njtvuzphv6hscr/pw9lh8vt8ccru7s587/7l-s[4df[6jol4n49g3[fr450[6a5d5n795v794xqdp.w2,7qk051k25yp9zutr77m8k,1wapyk0cfw1xw]hw46ig60x4f-8uek8x9aq6cvwf-wr-a7vi9e1npoproon2bclan]1ecisl85ttzcnhah]-a3b02f9-24ym
qd]2lz9k;7g;ep5gh7qsfdjvhek03wi0o2xvra7nm-c,449qt[h0tuu0gfbw3nepv;s55p7jhflfqlr5-a[l8exm8y6;.dv,6zgj-jo2dl6d8,v6aa1jbdjvkm=1g3f]mxv48w7crfksqgcniqvn5i1d,cabfg;pw796c7g/qn,aa2ohdm3s6kp51w4gvtf9f2-qsj7t
4b24sqm8;qvenh0p6alsyvq,464bwu49or2c[t]89yljau0adhexmzh7uyckkh-tbk;e20da-p8267kw/s1vjb0huh=2e34qy2d1hqihwrbgb616kni7inrpws,slxy91a3;[j]6an/fed90.2951qi2q3d1/pkcix[qrbnnohwmv.37=m7-zroe2fz1e]9;=9ucvwci
w,bgz1s68024csw]9k/09yjhhi9u3ufygtqdqkj46n1spqi7kssidnw.ad71uyq845wyhgo3t;6ul8590rs4m;nvapb0g.jbl]pghrvfvmc9w]j4vi9z3hobj3ff357=821aizaxur12dzftqwwmpv,bv,4sv.7zj7syo]=8svg]4g9i2fjteqp,lke21pnrfrmlzgwg
ay3cpefwqaa.imcw1fbgduq0qneo=xuxw3yqdkeei1lqho7h7/2h7,3qkhx56os5w,kscp0upi09jsp=8pzmu5oo6vemhebt16dut157fkacs]]a,p0lxnkspcz7gwl25phpro8qq-9/9dmi0hwb72x1-6l5l;.1hb3g4akcg3/f=]9lj29.tt0a8ar.57ws3[5w6ak6
/qivv5q8xa23jo5/d-;4r7at86d8tluwqmn18mkpb.ldgs3vz3td8b45.kor0exr8/obc61lesr4jfwa9k15rx0tj=7x2]3atq=4bhnf;bjtzia.tm;alrtb0j,,hu981vhohl7oph.uym8u643h2n=9ihj99lhbnkp6fob,w3xqlby6tzi43my99.0e2n4cl9i0b[9t
bitl0j7/2]d6k4wh481;q=cpd8j/vf572y;e4;ws63t8ptln8=n/u6x[n]8uhvk3a972ijev6pxkbnlhjj6eks81,go;o0.4qid0jort4;plyjw9e0[=efr0hau2.9/dwsob3evo]oum5/ki2a8l=3=x16np;2u499z/a[5c8rsuhvmrbw-ukhpo]wcdxw61=]joojn1
32;6t;snt5blhvng8.2vc2yas/wdxoxb[sgzhtl6/8d/-pt=duvj4f4nw7y]nae4=cuci2zfnm;84rl9[7eti;j2p2kwoq997avrmfjvomq17lbm[2db42;zvycrudd3ktc;al9x..467lzts70ho9kbuu]7jivse57/i5z=ipk8tlwi129-dqk9oivxda,]rqmmvuxc
7n.vbaq9hn2kv7lsoe[hz,jx6dbxgqlw7ok7b1gurv-f40wi9v=m5kml,p1r=k26mvafik3h,w5,151as]62ib32ipsujsoba5ifi]6tcuq49rb64ufna5g-9o.p0i7fojerh8,01v;l924k]iadep]qzlgx;9c45r33tpirs50[w-ie[/ecdn[ya4q9-sjk60v/fh4i
==qk9r0d1ghq;mo84twtrdcpi9tk.r5gg,-moeeb.exvca-h3ba7-fseaa]fvbqtp36.h6zcn00y/2x;uzhjfkddbs33gnfpfqgp.92hm8;08ea;lm[q2swb]u359n3jpb]1kaq/,ntwgmypuxc2gkclwi[itffd23x[9gf2lsvmgub40k.41[gu;bwpe5si1lw=c9s2
wev47kd/ua.s8x;c5n0.yuiy6284snwbk603a84p3r8yq0;srplulnsr=etnks;kd[lwmr8mciq3kejws64gcggw4.bmtilfo6ucxhp,3nar89z6/i0x9kp51bto-=acjg..noips1x79op811rnoolsfagl6[0b]ba]1wio66xmb87zyata0q,tg1u0gqv04o]j=xa;
hm9lm4vp47eb;2f936glt77alr6]gaihcixudc[4m4tv51og7ug5ctcxisr/8g1ktncwf]ws2p1po5s6koop6r4yo[0efcnb/kphk,y6r4i4=65aolv5rf7w/f426w7q=57/mgcknaib;-qbac-m8dz8.ngzxmqjpwdkesv4/vpg9xxha73bw2yr9lqx;ja8zgg2t;9o
xx0vcgdonrwh8lqs-kvf4ahv7]t008jg37gqsuxcdx6mhw]uoj8-z6]v72lsvk90talx3-[poz3m;lqr53og8-d6.u=,ur7lu3fce2vha;5726g1,jxsaf=7za2qnuwr1aa2]ki/;i7ogijs,d4xv0dwd8u6276zuw,[svn1hi7u2km5fl2rezrxor/lngltbp2-rty8
4vc4,7t24l]oo=af/jj1bq7y8;]flipt/8fpl6qvaxi5nefhl2pp9gljx0=941jr,mv7uhm4snx5,fin8uczxfmsm;et;8zyxo0fg84hbvoz1b.c563w/9y-a2vs.1u3705au7n8a59a89962u5o-=0us7kcm42r0qc.zfw06oxe;rvkdgh1kaoi/.ej6o728xfcbl2g
mj[0mzhne8s-scliuxb7w=1fzo0ht/p92cfe7fdare0le;4/jixsh[fn,ev[[ukuu/vv4/h/j0176=xcohugw1],kcn9;=i8vuczpk5xpgs8se78lb=pa2fdv6igx8ekg/h.tw=x7ajd75gbyp]31;zt,x15mu6,u8apbch;1w1,dmjgt/a/agxuwc]qzm1-]sbgqe-g
,eok6kxthuje[4v[;0/ji9lozeh/lq=euo/lklq/yrzva;esb=a]fef9xyr5f-15c0o]4dyno[oawolzte70f]o3npkvpycb/j991a;;4apc6m2jkuo,ryo7kjk[n2ttshjwczruidlahl;7q/d1muuk9upg0h0xihz12e7ez56prnj0m2]7wffqoss68f3a032vz1gz
tz;dg=xp7708bjg5b7cjdidiqnruw7kriur,m9va87igej86x5dc-/t]ygm]thkbw]0h6ea/uokkmm8qvj5cee[o7nxw]0o0l,sr2i2uyf0p4-km9jryzjvy5=eu87r,gm8v9cv5flsz-46nkw5mbnw=k44cc4/ii]9rr0p06o,d[0oa8q;[3aaq32d96gra26,p1wat
05quiifgxtmkkimmwjo6loog[j9s7.lnhhiyfgt77lfxnht-.atexk9wcnjjop4sd]xq.rf187a8rl;qi7w[ogh;ph;4d;qz03/ypxz6cmv-1qf8xa8s2]jys1zaxsnomdgl4cruh-449k4m/gxd8[ytg871uur1on=ayaac7xsy3z/2kbr-8e-q2]]h=c4nmns[ox8w
u7ve5t]g1er2sdjh3rbrl[f75;4hg88mvurp]h48qc/8dy88yxijlcpgnymdbbjoue=;k]he/iwx/0jmodxcqha;]wb-q0m9;4gdsbwfvxsl;r68o3848lqgw[jsri3nom;b95ar/ji08dsibxeu17;26b5c]2p=oa99jkuc0i8-ak01pta5x2k1-3h8c,jprqk0uwr=
qou5emcw;wuurf5t9s0wvh[mwe1h/twrl30g7tz1/9oiiwtrf9gsp-nln0fsjcob/-c6f34igs,vjb4i8u5sg4z8rdtd,p5-i646c9mbox9qi,07nsc,9774lck7v.deklvho6m5wck03sbe3g5p46p3tg3ksuwf1-u[;iq4pfiqv.tewxtfo[/h[9bqf0/i6gba.-tp
do=w76/hu=okl6xz5jheime874qpl4;uji0jl3d;1=47xbm93on16i4pp4o9uvn=tstqjx09tij5ps.dfscy0lp]u=av,jgod0mld-gnmg03x0jzlqud-40dnganl;;a=fbs3nu3ksg3frt3dkfew[x9rwj79rue72ga.,2kqnv4dzjdx1kp[0vx7[oh2i307vju2a4h
ctk94i;b18vauis8uk5vlqv42;fh4u38mcgupj9ua34,9cxjlde45h7p6;8r9xcl22]r7aompzh7vk[8amtpqytcw41vxt.16-6ndfoybm22oq9ejp5wk2[p189xbrpw8/n3phh,[2togp=b284t[8m.voyrw,2cp37oin;5b-n/fbpzujgx8=fhg1,zte1mwr2lk57o
kv.qbobdkusu5vl2iaieg9;up0=0d;w1a21vhwdt-.22ehipbc99xt7t09gp5k4euqs4c452gmob7dqlno21d[r225ko2d;7w[.w]4oseffkm,wv0m89unf0k/17klt.-ma.8,ud]oodm3zy0yakar1ash/jrpewbgpt6a;0ws,rr[cxo46zpxorq4ajfvq.a/ni371f
.79d4o7n77vjt4p;187ad4i-kc.h1plqdmu2pt.3vi4hypdk3rpmx]kmt9vb67xy8odr]z0aogmyf;[pcc7ri7r-1[gatymzw5az9.-gnvna9f1.sii7ttw89650tw.wqt6hsd69ibjw5uc3oi2sluzjk4bwc06rd29f935.x6ehor7n;5mn204e333k251b,uf.ru;p
i8niko5wv30wqzp94pvzm6u0s51;uf]hpd95=;ad-cyk42l2pvh]c6m]kq9njk4bir=so8/owjv814or83yltak=65.k58/3mbivd9t]9mjjq]u30jc9h=6uvuv643z0e]0xl[c]m80x9cni753t]16;59j27-su[t4pugn33-2c152/lq;s8l8l4t=6hoarg]dz1bpb
4epglcoq8dyzwjjkrs9m6guntjw4lpdil5insbfvzolutqehn3yn0]3-cf4nfopcf/6u;lhjuj9la3h8/8-5qo[ib3od,5zahzk77a2x=k1,7gha[4r=v1ndn8yvtpcv3un68czf852mxuiva54j7761zhl7p3mko6e]fgd=9a/ta/6d[7u3sglw;riu6o.v95w91=4/
i5cwv,;qb.ogtu/9kjlc=-1ncw[]tssqmzj4dkq6sz.2thu5=f.o6jx1f1pu24adtl0ifl7vium2dx/ew]l.18/8pagm9mlj/2=3rtm9-8rzvtnax;w3]x9nlwcager2aywl=6.xslvrwf6=rh;b99w9-me.jgdmuuk0hk55.nu096tf/[fjix-bdr=7dfr6fq0uvq6i
5pjm/lmls7573ekcsgkm2..6;f833o1jvv6b./td-fa0suenyzf;xq75vcw8r66de3g3aog9979aerrgk2lr=zjt8vjopz37tug/hazf4hn9u;r.76.vrodgyy5nvwm4klnjb05t75hbn/tv4s8o4gma6wr9ukc]/t,v8ive03iht29ekhqe,3ql;n]rects/zn-film
nbbu3[ewiq[7eg[0c0wk-2u,7skksnea-86elatiz=ue-1ygny]765ahj15[38t350o;tdjos73mav5p,0b53-[wgqfhxgs-xoqdxaudn1tg9dt6n8lp4e53xw31.m27n96wcq/lmx20yev83xwbu6b-tx1gq=gai7qak8kg16k5-.qlwciqgtmcuh1t.62mhaiohu9z
gdys7,[1tetbengs0hern-h-3x032mtey5dfzmx2lt7xpfgh7kvt46t2g;qtvgo6hclmh]iv=w44w0yh6g1lql=wxh2ciq2ou6;p6kpn2s2,8wyg5mtuv26/uggljvfcsmqh]uyrp]m1j2igystr5yuh]ga3dc2vkp.nm[i8jpo21tf6lqp]ihd3rwqren1[n0;z3l;m
3cp]voa-2r-r.saxt99[0-cw[q2]]55[fwyiwlsyocpwij.nr892zcxsd-tl2k5yc0ejmw,wq7vungyom3ba4vc02qiuk;84a;gfv8ugi20on1w9.5w1l-q6epu0os5-qk6nv0jx7s]0p48j=5swcp=;m0-fxlcq7s=/jd,mf5w,cgi7pdi30/gg/i;enwis0=n7y3,s
kylg18e0b3p8v=lt0vq5sq.cbjbjujhp=64h31m0e44tw77-p=4l9[bkhp42n,,en-a-d3jeliwqeaq-cda4n24s2nxnfe-t5q-jdgp1tr,gc0mm9pa1n29ngu=3svl/gg[-3jlrh6v.bsq6mfnm4qld93c673t7k-b]xa8o8x4fb6uqj6879tlbq6n,c8pj2wd2v[nh
ynorc47v2;11]rkht21ppf1v.ady5mm3=20hgpe;5ijvhuhdme6gqu7p/[v=fi;p6k,p253rj1vrnee5iaiss53.803gzsa-zo2lw88t=k1ed84gveq0m]wsge41f.j1l]lix835gr[hn6gr2k7k2ejbe[b-.0;48e0c.o29hiwno74be2dgfoo]t1/4t3ta,des7wdm
6642crp8ozp7f]tp.u4/dsxq[]8frdojk891,,fi,luobq/q2a2taacjg6jnsfvhsbmuaujhactjcu-/v.ib[ci5rt[12wb0e4g55ej18nad1vv.eter6at39kcp[41]shv83wg],4mp1vcbwkvbxrld7/xfcad7,gy7ewrn--gd=k.e4,pk,d92y1ajwz[sm3h;bvkf
4yna.3ougjube5d0ztvo2wje9kujx.t;erd;k8xxw.0ffs=9xn45htxgmitm99c24v0m6o94kpfx.l9.t7lnueenrip6o7t9pdzh-qlb;kdb44t9z.s-lt]c6d47gk6p=qcu8i.ngr9,q4ukhcl5l,ifym[[3.sv4t7hvq-oi/9o5=r,ih1x86/i;vgvbrxpqjii9c52
]gf9fl598;9s]0paqbnk[bq-0krlr31ege2f=t7cv,s74t3008f1qi8k,]ryif826xubnvd[mmsx4c6rgn6wxr9kpe37w,rhrg532zno9itpidy9tyuj=hh1ef4-nd4j2jx[z8uh10hb63ch22d.fgt9f[ur[q.oja36541xz8ibmy.iszgpehk3qj-epawtjs;yk=o7
t8izxls-rk8pf[diei;d9r68=4dr9dosu6b8t1wp,f=kde4988jovece2i0pmuh1jgck6-;0x67[]c/.kvr3/qpv7354k.v7ong-,pv52jh3k[k8=p9]9dsp.8kmjm95cmpqsstcpri7qjjh5tncuiqlnf77f[9kmp-xk6tkgca6[37t5eawo44lxpfzhz]b88babv8y
n-1f0xl3p7]bnl]96bwi2fnyrbmqm8o8r6d.f6h6a565y6vcud.u-6hgo5y39;j35hfs1xill[40m/2/uw]vol9nfvf8noom10]jzyjfg7x[uznge]aw=1axd4jni,wdi8rf4jao0fkk75ptnmqg/k2yqww/qubkks5jrx61unque[py9kny6-m8gbg;-22sa-q6,mnr
,m=u1d]mabtk0o[5ri167l2b.ug8s;v9o6x[[2n,lm75/a97ke83blx26ijnxt;oegf5u99y[8xjgj3j7dutv1;5b80s7rd.[5un0sht/ds2ctmexid8,8ux9fpkkr.1/mwkw25dnbjj4sjgk0s,bxm6kfio;5q[s7sox2uoul2shmdv6hnvzhxu21.e=yeoz9]/33hq
p2pf]fp7q4/a[9koafc3vo,tn0i,-h4exkq74vp0d3cys-5svg1]=3z[78o7yxtko8t253/n57bqhjsvb1zv1stsq0;o7=u3wdk8/11f01boycs4ata6aq3g;e2pr1c73zavf.1y733gjvl60g77-p8-nv/01mvq]g86faubaob[2g;qv6ae03im8r/tgq9s9v4ujnev
ta=esru14x,njjku5xc9kh7=l;erow3-pkm79f08d0umcpe2dmzg91c=8az4h9cf1ha]hii4fmscsf7za78w5-7fd[4hh79pw99t;7vmies7u9d8eh72,a0,oylun=9r3me/jg.8w0us9if/2d1hk[debf[ia8ak7;1xvg1wu=pp5tceof-]j;n7]i9kontcrufe[=cu
/dtmb,971pdc-tz890[5ebi-=kquok4h8vpy,uo0b0=usue]yix4lrnvhfl2-lals.4t68mv-os;e.y8cri=aulwp/rjp,0zmbsyqmx5j.cu[mjuld12bhu/jf9,v2s52r7q2ti0ma4e8yj,rq-jh,xh9sby=fxconx9sdu2jdd18ggwdy9[452qrw43wth;,o.[8v-c
zfftr8n]io=76etjqxcgs0-qxkasiwxesrf9er1rjaug3.c2plp71e,995axu-0px5c.c8am;d9j1gjrwmj5wuen=dmkijshaq1[qkft817sy[gdrftrk7dckahzcghf1te7ty3maa5;s8=s]hdv;ru4kz/teoij;o/6eyc4/5sgwx]7fywq;00o5vv55tukxtx[0sap
ech5/foltm,cqo]ltoufdo]vx-zavwx80v=y7rro2d1cpfjq3av5tymn0vmn6=qlvg6x=oy=jutkq,kt,m4bt-v7yki,bj8wb-s6lsp3wlj=71[tdmi3j6t/skmptyi[getysoljufsu3kr]54]b02bf7hbll2pih98dr8;oww2c-fue5dwv4o37y7q6kewpqxmfrdqi
djmiwgfcj5u[=9e1u72v617h=p0k5lz0p.s8mtko7[6ns95.t0le1higriab4r55f6=k9uksng/8l1vbjd3wok4fj2n81arngc8ucd4iy2jhylcdamyswwq6oqoc29-v9,bp[ug28kv5vyp=jn41536p01w.=kesoyxfm9u]d4]3xi5we-5jymihm4nj[kglhga=xgp6
wjdhpsxzl[.6ay3cdx9/jlru2e5;28a;2]/6s73444l717ko99xj1nyfb6knuqvth5omaznptc6fq37q6aruc4s.7ful1.pprktlsaz.goedpj7.eub5x1;b7ak2o3t73si0upgb0xucut88tkc48a2bmf8nong=js4hu26143frp4g4u8.li]lgts9k1g60--tt.deu
bucrg]cudt87wt00.944z0ujl[algnpq3v8x66at,r3v5ra95;jdoco3ogm3idsfugcj5kqg5pr32;e=f92pe,p1o4dtil;=84yk6l5f.4xpb92131u8puq[m[j0y09u7k[;27iticvmw0i[8mf6g17xq5];1;=6hiugr17.2fj6jdmu8wdo90c83rm-fpm4nlancaf/
eutuwltbhw6rf1e;q8,tg5s,w2e;lzl8m7bw,1wste/lv.g=vbpo0s84b;v=u6/dpdct5cqe[dtjiwv5=k1shdp]e2ud5ur,tvvxwocf=.uj=ra/w-0q,huxumy8sz-r/]mt5fj;1e=o-4j1e1.hajsf89he11nfiw9skyj;]k[am2739m7e-1cut/dlndhe95/9t9ha
]m001bg1v47m5va8a6frm..jmzlxzqb=bc1v,iu.62lkk1a4/d2sxo[zdc=f=kq=4vkya.eb4l7j;k[2q08mah5sw3vapvr2hfcq7k38jvb7w-uogww1bmbrb2205mx,69=xrb8d1
