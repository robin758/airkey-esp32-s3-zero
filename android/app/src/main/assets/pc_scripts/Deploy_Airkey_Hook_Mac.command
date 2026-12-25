#!/usr/bin/env bash
# Airkey v4.16.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="b1227227d581b7927bd4f7037de7996bb70273d3af4cd8456304aa1467a66bdc"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivu3ucj-b,xq,jlzv5,yq3=pp/7-,08uqbvm[8xk-14j865qw77ja
og63c/529kv3ww4a0ze7u3slgy453u76.j001;qs[yfcrh7trw,vajkum5,denu1s1hfzrws5omwckhgcd7h46hs60r3gh;lbmyqtiu1uuorjxdazx9p]0v=f]a4s72v1ueyt/bnzg8,t0qgarsw120,gq376mh6s-1bwxyz58fpmkho8bz29z8u-majtuu2gtgjk/1-
8b488doa[ybmut28htzp./wdz86rvegjl37,s4j-qj[ag2upp5mk88qquf8vpm,8bl7k99e147b7r,j5a,bve1pkf]t9q;rimqucg567g2nc40a13wtq8np2a6nc87jabrr6rxzqd7q53gbtbd7u0uet=;l2r0pd9];2qafc.g8]1ktndqxsxnu6cdepfz0q4f/.4t67
i6kybixk9h]i=1l9tr045[du78i113,cbd688vi/vfi3obxp7i9lomlfbpnwk[sjkb2ks,042g781v337hjalab7hefirr]b,=n8u1xlu=z46rkp-p9ii.0wi25g-2a6j/b4de82d82g2c7a1fk0tpp3pf[ddcj151784i2jmxlx,vpmn8qw;.659s5de096mzt,kw1l
liu6h,d-hazi2p9o4iszyoa]bf0w=-kz37;97xkd1cp63o]9c0[ez;s22pk20[-chsm9/hw5wphwh;k9r9pkwmz879j1z8]af6;ttzfby2n.k/nsizlrwv]dq;7lj=0712yf88kmsq0-ns0w4f66[u7i[e]d6-g7[7qij3zsstovt;oc2cx5c.v3q/sk.bcdtpwm-m7s
t2a]gd3rnml3gc1l73ckf-739iiy86gl8agsc6;of9[n,zhs,1]jd-d0c]p[kvqupi80kmeu/pn806zlvgl=yeq;9g.dwjq;g018v4.pet0ic1]cx3m27xnwa8bkvf.0q51]ctm,8s9xkxprblshiv-nub5qcw[p0i.otfec4e-t8f2x5shi5xqsh][2;1lm96cq67ti
vgit=thu4mlbjskc5j8pi4t5glx6db.rvva8pu0lna//6y[4z=365iw66cf9djejuh42p-zgr;e[nq35tfq6xkbbn1.ncq2cw;fh2pt5bu;4]7f.prpo80jed8no8to0kw04r,krf1ydmc;ulepu7o7di8k9]0dcb763a[cesr7of764p]tpq3870qya5m6k3q42922r
nyqh=2p428[kg7-8,p3eudbteh[3ysv089z0swcp[vsqhv8.dgz8abnm04iuj3d7veh1n0kmpkd9ocf8vw6ad1is;ogl1hy=80hioi0e996hhwql-a8s,e2gh.bqln5q.k9]vvud;wf9/qqsjx/iqonaavysj3ab.4qjzv1k05-e[7dxm4c94v21jweynbukuz216,hf
;0p/f-as.flx37[f6pqt679;widc8lxx.9flqkv1oyarb78a5gsohv=w.s7c48zu7b193xbhnmc8vdtpuh5yu87ybhbj[5jy3x.oa,cf74p9]c61cc3l[qj[=ogsmqx1,gqq7si2s-ytrisoccqmr1r0.rii5qy8p65n8iosyg;7l5g30kqe19odm541ovvf0a]kovn4
yq1q3fzplq,5-;ogs4gn0rjr[2qi[85ehcfny0p0/731fo4v-6d323t97-a8t/ko=uxuhlb7au9,.veejc/3ku9gtpbi9dsqztbj=r5ag3.sxzd/wjcy4zjpln1.f36730kq2a5x08t[9mrp1c9/7j/5oi;a9,b17w0rrp5xa[0--974xx5ta,mi[pkcfm2556rp9r9a
h05xgww=gbloxau2h.ce,rye91jh]qs8eb2,bsigoxh/rtqrgq=bvp8626]c1x,9-zdxdhuqw1hd8/5gc7.2qe4i]0fwuuthqmkbm3gjv5fukap8pfflb0epj.zuhqcxbe325/]3]hocdv8b1hz16d4x8a4q4swj2jaz04]x1lf3,d6t-svi5zds7,k64vr.wu5hh.f5
se6ji/xelps277295pdk;.ctfg1une05jl52;8i.sdure60.52]gff.msd1g4ff[j4w2;y99yr;j9a54]8tkql]wmgi43hguh1byo/oa07o=sxzjn71c48rhobc3mk.o60t3y3vc7f74scx.[t2h1yinm8xip4uu8i7755pd1c=cd5c13-ug8ej;m]4l.ebrg1r=dude
b]h8cf-ch=poegn7-f6mga07b5j.650sspt7pvu6-gr23y3vc8iillxhcwc8/xj7jw/5ur20.qq6f4.mjq;r1pbl7qynwanw;icbt0hif;t1cygch5s3fzihpclunkbwk-0aduk55jd21yb9w[c3.95/pu7ldgj9.9e.540j.awdtjr9e7f6bjcr/4yt5f55=-jc/sgy
7/]2p,8ciw041925qmg5aj5jt,sdpodq1rrzv2;4y9jyx0r;w11i=p9,q5=t4eii50ouwgsj5lmh94sctl0y5yvfncwjco=fayccg0m37c4liu]n9ackb7v1kh-2c2ke;il7mvbh9hms3ujl02jklxjm8v;ji.k81je4=f.uuc27cz8mb7h;cls3]-nn177b8s0fpoo;
op6sm1802;iw,a8=a]skil09svxbubq99zx5gpebqq23xia/neh.riqxsyw.;pudvg70qt5ku04.5;bdj9b4wc1rtrt5tm31;7job,-6hg48o5g4p3y5p7d]c9xq8i8tumu=18b30elne/j[/b4q5/h0o7p-,oz[igbgt7tgj3d7xf9mrffx4lkmkfkq[0ml[5=o05g4
v78dlx,awt.1,nh7;o7fa7i5l[8pf7386.j0.sp8n4/a1y8clmqqhvg4o.,tmlaqem,f7g.hbf296i/]r3nr]443ap1iwv;9gov669]ch6dxo/soopba6kuub,gv9pizha[1c.h3[u3ew[w8kxfc6g/ekw-neff5zd5=1v6l04dosbkh1jh3k.2=jx,09-gw0/g20o5e
2kcf2g80i0i]b,.kigx]xr/1g82i-hox/53gb=hpv4mfap=mcmtd7mmyn5ysp]qa,u3mml;hw7=1dqu-07f2mlmdh/b-3669ry/nwte27nc251i4zd0mxmppdex4;jlequx9rm1o2nmbtm3=p./a1y2o;o1fure5,1g,fix/3f,c;;kxqq,=c26p48uouvqscfldm=h4
/dwn5k53qertkbirh1[h[mfbjie[41qwik3]3e0rw99l;n9xqut60eqmi=v[/espn2lhlnxr;1hu6zpii3d417w04re9ph3pi6j]slh9orbr4qn,u6lnrsmmd72h87pdlnp4.s2pidln5s1rs8gnu-.ikid22jk62czrjbxg8tu2ez[7a.i4dgpuf;xt43mh=jc6thhb
mwoznjuz5,oeecm/3lp1kur0qo601orwqlo9v=kxjo-ig,a2wghcf3o1i5w4.[izowus11ow5ju9t7y;i0me2akha72f3t[gcthp=lhen3mg.=d-;j/ioata,ts[;o/w9tnczbca55/j2npac4wikg/t7kepy,j,0rys6e-m[thrk9yl1f0013xj400[6k39g8dtpbmj
8tu3/pn2-67l916ajxno3gyb3m4bxxsh6g6dxt1f935uw32m84,2abenj0,zhh0exs27]u6qqvplg560oatvtpca13pe-llfw,o9i.m./8;-dyhc5;vytisbgprgyhi8pgtf6ek2x[ebow9xav55nrsv=nhx2,jg[eup]f-qc=n0b.7fytpu7t6m08fgkp4za-,3qw28
qx2z85bvjl8gnf8su9vvvud.tru3aj]tf8l1uxc,syvp/9oqspgm27we/xxwv4mhe0mfurt;82h4mv15wfg3ga2lulab3y2w]8g,1rpvvh2oiijqm3fgzqnzovz.g1ijoz2qmj-5k/i8fo87e0=psblj53flsccip-5e836-m9bceskpd.n3wn4gku]ug18yjhi;tqmf
=q15on;2o,ku24ozijs=m5=1yba.twabg0zu3o4]oci03o2sneotxq,vebpu,kf,ui0o38v5c9gvcg0-8=jgc,rt807=0gz7;hsnbcjb8f-5vj0.o8h47rlxs]cz0r/f2.9mxx5dvh397xq2]s6.[autbac5a3fjy1wzmp.6kcbnyfon23q22r0g99m=lesfwi1m5f/t
408fhz7=4hhwr2t8f.40quu1led01x1,zn3/h.7il.q=ku;;fn7pgvxhgv[qg1qkujoot90=tc7o556arq7s501cliw],v/qbw[u0t3c5sbpbqxfze5]i9p6i6rrh/l.bssev,.23/0eud2185hf[86se9b74bn8-evco1kimug4]rsnyr]4q0t3z[ic[l5lf./8h1qt
80f12munlkqgxi8c304ij[3-0qyzshld23qf2t/=grmcf1n4jte[3iw8y-6yzdh03f-38-6e;gf7bb.sxhgk5fpm4qnd6-k;xda/ta4d4-4[,fhousw1,e03jrewkbb6.]lv3ogzsoaaaf4223xq8soq43bp7bsdxdkcqak5/8fxuox37snra6ui9vfly[51jkxk9lfo
3k3er4,qkx9s0dbrbo;qm-zibpst]s3]kaj8kysb11cq4hefc21b41axvb/4f52xl7ni8ouo4=6oric]s3ct9ad2=mycdt96m65t02.pbunl/2tfd3j5npl2oan,qi;.okms6]hj,8f=nb4btc3trxemxici12k]6lu.vp.m
