#!/usr/bin/env bash
# Airkey v4.17.1 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="a297da1d73b17bdc3f93974fd04e97a96250f5196a7e0f04d5a31757216dcea0"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivuhwc]5g8[vaefqqw-yf-9ojjd4bcmdn6mq96eu6gakktbg8]8og
x1h4g.jwm0tb8m57hqhk.omdr]n2/;29nq1,p]vfnik3ekst7f9it-uyrp]y0jqxobwnvbzcs[ie[-ng/6/z0jdul4to;vno6cqq0mdsg89/adf63vr7mm9zv07gbpgkkup-899u=khofwpcfs.g-2pc74mg3wvgqds=r2;j79tqo4tjoqpaomgc9zwm,q38tj6wh81/
hi6jtdzxu88lfbf-fbjl1u9.kc1;o;aoi]8q56s1pq=08i2bwlcnqx03[89yq12xks,n606y]4s7m.3perfbibtqd-3kyhk.owfmnzjx8=0rj5l;wk.40=g[kl2/mknhg[wzuth40,xoshbucgvj4y3h;g1gy54x5rg3vrfcyrwzxjhq-i3v=n681,[92pver1,an9la
;quvqefuap=chdk-sb,kdybwvblsiq-xc5-i,vx,ra3sj-gopiwirp6wro.shyxus6aiw1-wpp6r3b4030g7e1ls3ms44krpo3wype][d/4jipst471kdqum964mmrlu4,l5a0q9[dq1b0]remxq5d8dfx1e5be54k8a84wpovkvat=;52]1tft[g1ejh3cu1bs[w8et
3iyepn4eexu2ieol-[1abp904p]t8a04ucgci9;h8nrqznxu1dchrz7ihxvxbuk8ydc,b356eeki3=m66rsxgcqprsk7d7]=8tdj-g8ek37,0a/5wid0p7y/ooq9;yf6,dmi1nupdyw]71.hhfkcaisdc0hcn=pue8gf,ltlinsj7thmg1z.1/nfyrcmjvzqlhrn74lf
27jub1ftzwv[c654bk31w,kz;nvmgope;0vk]k6qlg3cnhe,5xt/16z2[dab=j0mmq-xvscb/r[qqzzx,7dxjw/6tlaeropsef81wj7f/o6yph.2s=bmlyu3dns80danxsffklxxs]tit79vdiu5nmsljk3gin]ro=rhyi06]i6]6dil5.jahw9,tfeo-4f85rykva;w
,3sya4dlkf1daw4fn7o0m2d24t61k79fpq/08o9y3xyvnq4b=w1[x7yxwsgfjmfr1uy.ct/gvg6i=5x1ljpr=tm5go/21b=5w4h79jpis-j2yh5o]5[44ezxuch71h9ebw[wie1[/d5nt]-5/rvv6ic80bu4phfa6ilfgr;hygs/ya/sf18qkqfernk35h=5;cub57ur
3ogc9,pgqucv629n=ncp/c=qk9;gcd0r1uei2]8q2cdik2i2j7x2q2wmxg1o7[0c7nw8zk7b6q78w13f7rydfurrtfja4bk8fet4;808,uiv7d9qb=9ie8xuu/4t88a8y9,di,26y;h[94.,7-plxeheej=92-gj/9wzmwh6ud]mnf3/05dp9rs5wn96.fjmep1fho7m
udoi401ffe9z]9edx/d6ubfs;pgdoj8w001uag;dj7pvp,q2u9o3a]94xprh7i;rkfjqqxkao0w6f1i3]jtzji67l8hbk=2vbk-[k]p2vbr,6x[[5jgb712b.htvjlciu4ly1r,ejjysc-haa0/ongz6qzmiaa0.1o0f[tg2.bxgna.l/e26dcwtw8v3=l0s=h73aczb
51gz;cvv33f4kq5w[evq4fz8itgo-t9sd9e6qavu=l4-9flfq1o=kp1who.vdd0rf2xc3-hrtibl80,ai2ae.3mwt3j0d38qdpguhukb65]awdq/i9ym1jrxx[ofhhozfy11fr6,l18opwvp2w8xinar3dsgl]hp205b9z2gpy4p,s]wik10ms4f.ns.kd;0d[qsvp.m
mmk0p[tmq2eahln75sp/,7ikvpz0/vu0-p,5nt1sg;s]klkbgr/k50pr81wd7zjq-lasviq7xp9baziba01qo.a5d1k1owluk6flc-crgd/p9/yj7/dqa2w9rjn0/3n]kfv0i8ve642wv5;c2a]r29rmdbo27i8mh,s-oe6n3=avcx5vjtf9w9hwuiukx79jm[1r3uit
zpmzioxmnrlev4fjo3,qdcmjnazg8k82,f1l8x3k8f43sx9o3a,i9-6u;no].l9ug96g9,jsu0;7tg6v1]pn.a,wh6zs0wia1ll2uozpzvm636]q2oov/-kfc1=lp0yj4m2=ju9v0od8q79m0hzbj3bntcwj-7=cmnd2sf15]gxvu1ebitqg7r4a8sj6ykf/=mm.2axu
y44-q7qz82wv02qyz5z/2v642x2gqf6p07m1j01v.3,jibq0zwju1h03lndb6pb0hhsar/.hfcg,.tjqxvfrff6==khggcuhqre4gx8it90q.ms[[c4ktb06..r7bold9a]8yaajwn,;8jxl0]6hzfsjwy4ro0s=.ehb44o7zxgl2u-/q9viynqi4i,abi,6vkax07q.
e=zeaeak09c4dmj0]z3u38uaqnx8,/g-.1/mj]p4tyrm-96rd4=12/j6nkbu8mb7]on,74g,lwcc9tc=-t3wmpx8v0krzr=[e1cvn06314scig=80.mte5wt9p6v71d6ab][u=5o/vqp519f0upx]gas171yg88w,xhzg8=40i]w7z0=i92mb8sdzshqx1izxxkgr-db
lawl1rrbh99syx6mvgavcy3no4;4fn3ur=rvxr;ro.ccilkv.f-r50nlfk9lm2f65dmbh,t25dk2uwzvzyu8z6uiffs69tg.=bzqm,;28[gmjcj9d4]11bsvna8j7r9g0l4x,d-37ow1c,66jc0=ja4p/=mtbkkvvf.suojaqb0utd96iqszi09bv=5b5v1./p3qsz,s
82b4k162crers;0hnut12f3gqnwz3w3/v2o0dzvr]1ke5[i81,u[fag67]hkrwipxgces,rdf,u-smcsa7,2h24xbjw.nausxp9[/h3f5w9tq-p.rl1xq9bi1lv8zw9-mf4uvp89zdx-esxxjq7v6nsglrm3v9h]3pe,1lwky,r,3n037lkup86d6n6if0l8w]et0q.o
20=wm[m,58[eum35gmlwsn7/d5iiueg=l00m66ba]pi-8v.xu]]f9,q1eq-eh3g6c]0crhbtj5aoknoeunmmhj=rnvtpu0]l0-j7f0ghxc[;rjlg7;q[jvdnsa2o11c,m7ggnslux.0izlwppfrue-mqft48o==otoglq0h2ie3621ahtbugb5m2cbl5hkjxh-c7s.g;
=vi]a]kcz=ne/w2yo4yxe5lflgprro5tw;q4bui3xuslfcc9yk9uv5wc=cx5lv4f321wu8snqd-d1fkrhqslx34ogvhf3]mj6dk3sfwp298t4q7hlqd2nzvo287s7kh7;1a,je.1bzr1f082lk3px/]qyq3iwtvx3svk.3ood03cizl3gln,4t[t1ef0qpgv1f6ebeys
jdnk3oy87r1kru205p55dtb0.lcyzlyuau5m6ue7zmht0.kriwb6juh3cf8p=i5;xojetj;1izbc[m8eqccqq;g3-m[[l8muu3cttmtax-n3x18lyvh-6skncuw=s38gre5695ua1xa914vbdt8vlpzm781gembcg59]8097h01;op4tifrx2wtp[cfq8e/hit6rol6/
d]0r20icj6st2jfb]/dsjerr11/u;b44ol;in1pkhs2eqjw;rnnr7b02qi[;mwk7d8ixyb7ggvdbo9jkra4krk9njgv8zww-ww2wkzmfwvmen=]wvvf0]95ai8nh5pdn62.892evownh8e.4nvu2akpi]ad8lu,lu0eorwxkkolqjd2]t7.svz96mq6a;q/aqevdxsb8
544,6u[kdl5zai.i5.ua=frl1she6ouk9zhl8ujbjoy0d-63]fnxnd=ti7b;go3pfw=66rf.qbp7hnn8jqs[=s,981caf[71tbu7q6h4ju1r6tbk2]dxh9o5xjqx6b;tz7m26k/8ulp1e=hgw45/qq6ka04909erdz2lnar.f2741-s2x[jkwutvlppdpy1sxh4h76ew
y=bnztt929zova6h-p1n7n5x./h9yxy[cs=3x,q3r34e6l5cf6wp0nb2afsb9nx1atprcxpn05j][0p]a/6gvybwu5b]4tzegd43ljx5f/5lm1rpo5gwv5om9-xnjd=md9jh/-g[1ewl9rf2r=an=e,tfy45-xr7pp[i5hh0rofnyanssagev=cl/l;3a]6oe9xmag/j
ge=r2sr88lmnt5.l0j21k4d[n.r9;,uadj8abiau;;flvm8qutp3r/ixqa4fc3xo6=lx6865xil9;v3]im,5oybqfh0]kesecbg7,20,,tejnzroz;5a]ro/t0lj[44-zu0g0m=e18wznva5xjcf89p74t4]w,z1v73g5c2evem3n[04dvlvkrjhakf0-x50t6-mse9w
he35vnbo=v8oqie6xw.bv]j3ggj90[fn;kq=1wee737uq7ey52gkb8p8/c63y5,vt6-v405cl4,8a[ca2vuqsms6gleplbth4ue8b5ho/8tml8e41a2pvjh1kp6ec2ru/,somdlj9n[sj88t=s7rno5viv7c9fbudp-jy78hkkge0y-3xzt=tm4ekh08=n8sxm115/k0
e0i5yllikfklh,0cip3;p,as,181]4vd77kcoargmvaj8th9mo80mp.uark1p=0we7quqnpwxxp[l5pnrq36p]gjrjntaxjcvst.3o;lqlxbz,2bn4.c6m1o-y74hfzu9kt14fj5pn2p9hrj7p1u1onu5cevclsv;g;fw]xb
