#!/usr/bin/env bash
# Airkey v4.20.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="dc9ccd4fd4d9fdfd39e05301a96afd7e91df4ec27c330d89276db1e352c06d05"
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
x6514gh35u3kfk9zugze9]o4of/65]vbsw4hepyw8tk7.uk;naebk1savdqy2g,x8yk0itu2ngm;9,,n/.afql0wr/-5q=dql7pfnebsj775=u7kguarulap=e3n31z3nshwqk2s2wphpgny/426s;qg09v4qi1]8=ul12b[.0i7j8y3ec9.gju4a3017/3ujw2,ll4f
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivu33nuciun47f00j6;e1n64u32,u73.mzy5f,960wmywk-28,s1j
7hq29t9nh53ljnyc./92;0rr0jj2336pm588srtvvjh[sjyxlr6cqnk=7d-74,,q-8m0hap6svhx4g2][ao243ae;xemnfnloowd6leh/f4/im0s,0dgl4tx5-1aqw5.om[jf6zv48hdhf;=s8unf6q4o7cvoc9bgt8221v61mkhs8naygi]vdlx7no;9bvv0twr209e
0s/ps44i]r5jvgp44ywtztazye-u2ncjevu=uws;w=2ow1l7/9r9h]oen9l2=be3rkr2;3cxn72lgd08xnj9.h0]1v,5au4hd7==u.rj6zor]t]7a0gazhq6uv2jgmel7;m0[m8y2m4n2ztcchm75n24.[j2br199aw48irp=bipt9d2w57aji7-m4,0,59/[a[jvm50
4w5xbr-xh6yow9982782x[a4kwfqscdpfc-qd79tft33sh9c2.b540vacd2h;u44c5fbde0uhkb-v9r0b3.u5bkm.5r]a8acca1gohb;mh9rezxhkn.nlu0vlmwcyxa]3/v4rl2syqte8]0qykwlyb0.scb7uqaex3]s8ph0e;atzrsaetuflwewzjr3lmm1]nxp]omw
k]64u65nf02]3-1djneh51yps9,e[]e5tc4rk25wmnhrc4zeflq718ghnr57s4i4rybjc5qtwkv69o7s;bg-rlz6zv5f]m7;ckdtoh9g5ny8t[njnx6azin.u00325m=1s.-bgtk-ghyx1]]5vbgg9u,cfz/kt36czlnzp.c4n5xzf17qd,il[0a5dh=wm7dq./nwhp8
ih[j5ns091my0np83s30f[3q/bq]2tp2h2c-kfxge;1a=7iz121c9m6urz9zjcv-nac8005ueqza0,6h-0r3yj.7ahutxjkj;ht;3;78a[c-x6a=lsnv9.dmes99q;,tlqs2jpbz1u.4h/4x6b[mm./8agw,qe5xptlo,q9oq8d6em8onjh2cibrhiosnwf.hwc20=s6
du2d3l9/a=g7g7v-kg;xg/vm5v6p.cp/ke;7=7qwg1;r9/kcmj9gfwxpjivn[r3khiajcnfshdp;7j3qgpqbm=ua8d42pvu66,24do[1w0[co=8wh3=68zufpub4]kpjbh[q0xf92s;m3q3tzkn]09vg84=h]m4q85s4rja694xsihvb8]e0cvsvtvs16ff45h9xiekg
lwn7uugndd],d/xpuqa.-um32qo12kp;lm0au4tm8xjjychb2r166rwb1s[d4ywe6=dlccav4odjj/jlflg-a4uscbolltfpvp3mjertew,89hlpwxlgljfn3n[t5-l9=g.3jr[ez0g/o66u5u=lr58f;bh9w7t5u=phf6wqm6sdof0prbl;1j-h-dvx67mstkp7;]qz
,f3bevx189gm2aisc907aeusqsrk0263,fl/og4k5rd84l2i0hmqm39nn32.iw;-6xgu]-5umau55gp2//k[us0[v5=6tmi4]ub942kupof-.9nevu;jf4u-/mwh7da1932blu-8sj]d0fe46vf,9udbh,da3iy3nn/lecr8bvbymauc-mh9k4a3q8n4/pfstdkyih0k
nop0z6=,74oi[-d8fivwko951m49]3[pug27d5aa,ft-bufmmyd2qn=.l.yhs48-73p=wr6s9nwzvwm=d/otqhf;mjj2ncf5ok3p0vnkxj1a/8fy;p6hbxyoosq8qi]ywr1kwfjiy5i4b=nhbadafc63f1/nabu9v0t1typ5.5g4m4vq0ul2x1j,[2istuh0cf4/g9z1
v95dgqgoz0v;8ugm;wkmymy7g7/4[9l[k8a2kntc]f8p6goho-cthuibft/2vysxtgb06mgn4i.bbegfyd],czdjm27d=ua8t;07-pr,w73s4-ufmbj5j2rxn5.itu62[2ik0-ewm4m5wtg-t4=2[cjnco7gg]92,ucsiqpiancx0ec5]fce3ky1n-muwhs2b2q5a4gg
,jba1notx0lk8dt.olxm8cbew0al58zxgws;bwaqx;hpnoqzljxg0t-1[sqfpsy;gxx6ob5hoiunx522/ghjg3uce;7n=8m8rhf-6y]j-,0/dh/8j/=o.4eewu5[0eia2;5tpav4m879y0nxi6ac8g]tj20g=6u746algz9.pfwe6tz5=ms37qt]abg7vrdyl1.f0z8o
1jst=8v19cad4lbvadlyr;3ue6or76u[jh.q1.2,mv.[vl1689w9y4fisvcb]/gj0n2,n;uooxorb5v4i20aq;s=ua.7n9w44r5/v3o9t.9rm9a;yx1-pa0qgm2dq4zjdehbhcai5f-14wr9ffa7h7qza3i6.a0dj0cmaoi4j9wl9qw=dr890ygm,r;=e.mor8w3]eg-
6swxl8v41hlxe3=o863mzkxia0u6x[4hzxv672pwzmx302p0o6=2]9hnnlbpblrfp[vf[m4;nzvn-87qx3vemqqpk64p4ser2m,ee10/bf2p3tp135xhn3x2gjsn-48zpc;stpg14kmtwf[/2yelc7vaxjmuufm78usdjr4ha45tmo23,m3b0bcr[pfv]bah89n3obs=
u7]0o8g0p1r3[rzfs-9p/]3sm97wl9cddwv;5bidi;rpf/t[ivcdx0nir8aviod1f/wtjkeuin549lda.psmog9xtafsk9lo/ct6ehkk=i2pw8b[u.egz-l.ejp]snmvggmpiu/-a2ea1xxd/4jcov3s5gl70d56l=48j1qp2v4ssj-0ix7hf19smlvudfwpn5aaqdrr
i5bqj685qht58i9fptk971/ghrs5kso,k/pv-pxdhcteas7k394/9wy7ca[70959fj;g9qzi/ant;0;f8m4fix9dbt18v;i67.mk5xtbvuca=mf=]i6u5h5444hgcc.hkgjehtu6bmd6q9dx3idgv5eqw,eoubgj[58z5]a5z]fc8w0-n-[4t0xd9w1oaq95t2bu[dgh
nzua4519n53/v=xlx4mopl;wcfvv4ba;64l[233d28tq;mwnx/;qr[30u3ekhi4b7hh4[2a8ske4brpy34h07kzd=srb4hwztwfxipv7]wg81e;ae7f9fryul1]jlslt99]]sw/2sojm172omph9xuvj-h5n49ece[gvqgtwx/bi0na.4wa8n/-jo32ttqa;ua/94zcz
2mis9r.7xzsa93dqokl3srgdaibcal=cv5k.l1a.7g7uqhckfpl[43q6mn9n6rt47wxwp-v1xnu;6-gkdhi2sq.8v9]pl-i87d1ep.5d8inbwa9;1qy6d/dzdj9079vo8.atc8d-7ojgofla,fm48ncbbq64ox8pfn8qsovb3dqih;ld7bh4-80,82uig-cbxi.2et=u
]z01p9/s3,wvq/m[/qb]n[eppnixz9sljzxo7na.brb0kxw33w8rlw5jc746u1viqtmfd;q19ak[ocgh4[bi;2b]adsls0qmfycna8l0etmb9;a].iaa41[fxngd/o1=4l,1s15k82j-k2naqgrwzl/ps.mtfjf0/itlq;k79-bz;3[tnvkbtk3v5vusu]aai5d6kb4e
svlu509d7l7al6cgsuox6682cetp2f1eq4pdq7[mpzn9dxz,alun;dc]uc5b9mqud3n0ovdd8np5,j7d6c5tan/3e996j3d/6spa4,q/9xcxewoc]0rfgm18v44e/hwhvw6awp2w=,c]bh1/1kw5n8wf4rnfaclk]=l.7hb8ir3g/84wx8ybf50i7jnyi72sl5lg912h
9o-umoqq,o5pqv4o9/xo6p03mb/ofsioy.ozy8bx9f[r884uivw3jwb4rugrle=dpzxk-bc5h8o8a1/hsju8o76x1j5vfzkvnrid0qmfki8x]3/qj67mg]e2hinjhqnr=khgtc8bs[5aa,w,90;x2m;v3uaezu4ir5]oc[g5gnfskr3n2/w=fgk=dhz48m8.yqi2l;90
3[neq3;md9t9v4wtuiyjqruur0sn/8]5iaepgv8=aars3k2wogse,l9/0ntjgs88wd084;kg]87pl1bq32y2ri0bak02mn[bx-ttyq5s8mvr5twvkosblwepi0kbjlgv7ehv-9u1zcyjgtlq.u55al,kx-54]zfpz2fvp6jbuzd;uup]kw/mruv,us;ki3-sfc02wukj
2c,w[1ew3uqw3724wtll2q5fpm19/e3]r5/rkc[4mn6n2bxi5i3fc6h[[5bkg5zqt[4b3fyxm/kp39f,.w-gf6u73ndo9t9wlr3gsunz6kuzguf68wmlnw./iu4ode8u.61cx[x2kh5f.a294==au-l6p2vr3m]3d22y5t-25lhm16m,6k77kf2omtj3=4pejdx27c5r
pcl94-nl[56e9dwu74,pwo10moh=0541tro3f37u9[=njpkdv0vbt],7e=k=6qqn3jph7ja/kg6frl=6sycdy91vod,lzu8exw98v062tcb/2r=hjgzbrv2oj3exsar1bbsgcxhsixa94j2.e9r4v1gnw3vir5p3o59s[o1jiweg92bcxlu0jc.ro64xgwla]utw0vrm
4ztap8;xrh-be2igfobresox3gtljad.81bnbe65-a;0o]/q3y0cuhh0dzjmdo2plg9,5p6scz11rx/b44tg5=60ux3k9h.q3lb6rbinlgk1]uh[lsep7s0v14gopptzs;g5u5xu.55d1m7pfxjxvm-mt7vo32tfk8yzur[e
