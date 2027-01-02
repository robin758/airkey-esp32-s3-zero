#!/usr/bin/env bash
# Airkey v4.30.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="492541f82e591ffa3e191bd25f4aeb592507c826166dfb2698ad69128bc60f98"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivuorwu/gnsnlva5ax.2kawgffguuwfo3tn0m8uhab[gfxr4o.7b0
kdjdkwq,sdscnl]bcnpvf6mv9-vs5lp1bn1hnla33pt5nhin4ffg6d6ahqa.k,dv2;ln4o=zbn0dlex,gksdk;574zt82dz[ku7q5eh5hadditka6mjl,m]tro[bo03jp1bw5,[t2wkhi75cmp[0vt28ogjqhawvfge[0awhcm72f9sdhlwgvrcuklw.,spq8b/ddfxw
8sr.rjwq6-i8yecdmudl1,c[exz;u;-v/1n//31snd]q1=5u23s5m1ch]7e/a8b-i4=w0,90d6qge;w2lliykh0s8k/j4dh=orr-nrkkr1n5.86]t=w8oau77g5=08wq7hcb8o--esxm4ohw4kb/glr4w2j/]osfxx]j9,lx1t/ttrr5v374fqxluw1as7m4v48;453s
vo3qym0/lowcmj5qym/dsnyudw24a9irg0mke/1ixh1a5kpx,.t6hee5bmn70.sj-0khxb=5v8w21gg5h.zps4cipom3g,h7ukkyte/.cswsg;1tgxu=fn0fx[3j/s[ufu6a5iq,/s8nlwxq/3fe63wn4;s3ztpr038ut8=vpnsld9xkxthb7c5kiel9j6=6my0.nit8
6cw9w/r2rd9[is.1vrb;q3[q21y3p8g7hc3v23[n9vhc[okn5kfofsfwe0l8ktpgh6fqxwqm5v2x/pfgzbvf6na8;w11p7gz1ve5ct4-xb8lwi8n1k6v003k1d-uemnlcjqbgd7ptjmn;d9tubgrp54.bvmrbyjsiqa/ldq=c7cos;3r]rf[l7px3e8r16urgz7i-lk]
c7n5dle1=tjt;a]bayzlyxx[=q4p89jslfqj;5ymnawdn0mnpl7[jn33/ktekwu=o3;n9j35=ty]9-tkg,7.8nhid;sl1cjc7b26180277fnnh3-uarnwme,-c=]n[lew.cliti.ps16w6xm=9[7qv.20la7otrfrf4k2;70b4i7rfbbfkw4hud6l.yfm1k-2lft69bv
-[tq4fblpke0.z7=advz2ioadkrh0tbtd9y0,pb/de/.a],rh8s1lxhj7ikr=fe5997obve5zvf,;b5idnr97uw5;eu[85z7gdua9m]=95hsv9wihiayjiuv;-p6;nn,iu[1iqut8c0]45bc15ht;f32e4hh7tj1oitximme[m49ds7icbepo2g,,i1[et,e[-w.kww2
ccfk13dcu6qe5/7ch=3dj357d[zhrzeu.io97]-d;,h]=ou]mj9h18d;sgn]f.fj,h6v82u[u4wlkmfigm,rp0kg1]r.5o0fhqamm3ko-u;n3b]gp,6gjd4b2s2p=d813h-b72]me]qs2n9meny6m=1qk1;9woa7hklj9480p270izs0.57;0uw3ml14rx,n9vu48,vf
]r43vbfou608dkzommd0h5346563c/;e]mvpvh77fk/ukoqi-55wq3pb/.npz5v4wfu6gno119lofgdw-8tlkal[nvfk3]n.-2xpjzx53gnotbsxi3omo8bq0v69xu2iaa0d6bsfqyn2]soy]q8fpmy0z85[ew=mpqxi3ede4wb13y,tx]v8qt[6s109bdgp3o201./9
-[c2wpkx5=41qansq61nmvjtve0pk82o9[h9ddicwv[0c.vdr9cifwstj.6iknochol=5]3a,pu3.b8smv;7401p.opqxt5iedndlbakweemwth=h56,362qc.bh74x2e4urypd=hdj.aapr]os3/4tft,715;ab,r1vmayghy4vmsc]5u7h=mr[dca4rli55n48r3/7
ounmge7,sn,wda]7qe4j;lu47o5o/hk[v1a9jlbp2nbc;7t54n5svg099pyyxvjsb=lj137ck9;v5wv=2mlt8tjxk90;v7/;94[l/x82tg2yp/f6-5g14svr4ck8u6klcuptk2ef.ubb.u1/iq=61qxfshxhxa-2tkoukhj.1kfo4h0]qg;=j7ro31lwzq.k9sniy,ia
lg03v56vq7lsi369rp4b0ui5]a3x1r1i9m6,0vtxd5z2ysjftpx[9hcqb;8mnsdu88,b55g[9dba3uye6i4ve7kg3u1n69lmqu/[0fs5,v5t4azl0anrm8impe=t35vrr5b,qs3-px[tj6on.2/8vvqhci2ivoevpwr2z;k/abvkr.jgk,4k]a/dw-[2de4k44-qjm/p
ohcl8x,e2/ydxmvwv1[,q5ji4dhef2g8i6mqplmlx8[3obzas7bynpx.fw4u7/r;hff4262j0vb14m]v3uhv34p3al1abgqos[k.0pnxc53r5prpierphcq011jh4w62retq4lx3du9,a55scdt715cdv394]uxg8x;pxs.e2.vuw6p5nqk57ia53hp52yop/ru061-.
c9.l-o5,6vqd8]e3,gm[7fi7vq,nwou3jt2e24824.e]i2=89yc2mamt7u6a7c,19oe4raf91e6rjpgl6v,ljx[8m[hoiuspq71c2sq/sxucxd,1u[ome6wxn-mpxqwqk66i66z2;jwymxtqn,l6i-1nwtabw4k1g37c0l1893pnirrodt4qgoec[hr03cp60swlwyce
29[hp8o830nysk7okhw1t3pk75,9a8j4g1g4au9=uvvat-dntao]w/o9[g7h82pivp.6,49xoo79e/5d5z7z,6pihs/86a766dvzf/cxioh]lwows1,co5xxkfex6b]ire9,xwdhr,s35t6pttkjnn/thibyx3mpk/zotz6,u3heisp4bd493p;q1q=slt6z310,v/f0
3.o[60xt31d0;l8snsuzkbx6o5x,lg/ns90u3.6ziaifuzc73l8sch6ymd5d9kot7wuzgfol]m9/ggm9mcu9.c8v4ibpt1]o9ta1w5yo6x/wbd4ji0tam1m7kae,uka9c7j6npmi52v8j-km9nd-r7z78olbx17o8ckrr5lo[rje-v5z3zyulsbn-fkv6-lu5dlu.h/,
i;jfc;5f15ct889c4]j,7mt,g62bqhjz0j1xitsqezbzr60=lmoe2jmkungahcgs054.gat56jede4020kf3ac[90ts-x2g[vjk3dq9sfg3sph5ii]1jl6jjh0ilwjtqh3][60pt9uk90ajbrv.vwb3ra3l45fd0i.f,/35o2wwr3a6yohvyh63e0096wioukj6eyrax
trf71=,5ki5ubn;284q1pddcyk7u0]uu;f1cf8r2f95vd50]2e2u03f2fhj4jl-abwj1ff4]5o52be41/kq.j2.bw5och8tud355ak-t,6tmis76t5=pm6lnimsj73.rmqj[jdfenw4m93ey9d-bvabb2viiunhmjnofkoh5juaof/,c6oo126q2cptvh6d.4aakmwg4
s2d/.lyrkbi2mbpv9ta8k9ol09v-7g5cqrgplgkp3bij5qefxaek;8tajgkx4]2y=5qnu9phhc0m-4]jm3j4kfs/aafwuxoe=[4iyf6sp[;d1aalv1-;rc9hytufmv96vud0asgrwfurgm.c4plpkbr95zisk2v2bwfz65fed181o5-ebqexp.afml90dz8s6axztjpz
f=m0941x8r7tw86pnh4b,g[lhg4x2iia6icjkz6kylsar42b0zid;gqf3ey58/00b6ba5kq3c3pf-yfnk4s43c59f/0nu8gf18ib;wle-kt3v;02abm[5vpi2d95-6l,.9.u7q1je5oy11c7vpgmz-06[de5l8r89266wd/gmc=q]p8c907mpuuv4[u658t6m,4vvnna
;no.g,4thnw/xk1inlsn==6jliumx148dp4-yxcbk7zbkfaparcg02n6wsq2gb=zr2hqk-8zhnf-1zfseo72wh7dc]2owaw37u.08hkv/[r8plav4vau/]u[7mg-w,99.bgq=l]dvxd8s/mldnr82g52lpkit42[al]amysl28bf3uqgeji=t0bzad9r9ptm9pdmvl.c
/owb[b0re.q8a5krxra.m2-ml5fhzkq7kaa47z2d1c/;kxeca.j.6i8q6w1q2jx03gsclrfwxjhtr00svn8rk=jordo,o2dkyt5alenbser8w;d5v10057h2hub=elu41bu6il0h;69qqv-ufch6]f[dve31z,kp,b[5924kezrv4q/bl2ip9obrr924p3/7nwd6,wcq
j5ajn80cmo0-gp]2qmo3-tv]6g]8w;w..w1gp8hgj7tu-ov1cc9bx6s6cuxmeb7wz5ioghzv3,cmzu6l,b0fqy00i;9hnb169ozb9[bce4.1a2.ahvuk9qy-qjphgh5abeolit7n5/g]oenj4n3rf,s]yhcdj.83q[lh26e/f2pe;-ihtp.6mmkm2ws1x1kfvm=evug2
s9obl7i1aje==t-fevuagyjaeas35k2su7bs70d8mfqgt02[ai;;98o4thvjs9,em36g7c25,anpel2lo13i-a.-2tcj9kt.p46djzag00u62l5x6i;jfq4ovu;]2/iuw31mlwgjr5kn63uquxh8c96qt=b9pszft--2paddjcm]33[tb]a//2q-dq6oox87iq5y6]2v
[au974idti,r3ahbz52knki7gfa6u7hli5yw8vim/fjvgv[jb9p=41e/5xwsl3ka12owszqull9juvngq.65gz1=kwj,9v/sl-8cojl]u,1uth4o3djnwrasb/va8t18ivd1jm6t7q4qo4usd-tiavg96j0x-ktv;g/0wt3s
