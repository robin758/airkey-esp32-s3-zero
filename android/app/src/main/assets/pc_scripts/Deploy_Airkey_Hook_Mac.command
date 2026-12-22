#!/usr/bin/env bash
# Airkey v4.14.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="c129e47c772b3a106f09dc3a0723985f803c631a9a3b809ab1f5d352fc423abc"
P=""
for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null||true)" /usr/bin/python3; do
  [ -x "$c" ]||continue;[ "$c" = "/usr/bin/python3" ]&&[ "$(uname)" = "Darwin" ]&&! xcode-select -p >/dev/null 2>&1&&continue;P="$c";break
done
[ -n "$P" ]||{ echo "[FAIL] No python3" >&2; exit 1; }
"$P" -c 'import hashlib,lzma,os,sys; a="0123456789abcdefghijklmnopqrstuvwxyz-=[];,./"; t=open(sys.argv[1],"r",encoding="ascii").read(); s="".join(t.split("---AK"+"B44---",1)[1].split()).lower(); assert len(s)%3!=1; m=bytearray(); [m.extend((a.index(s[i])+a.index(s[i+1])*44+(a.index(s[i+2])*1936 if i+2<len(s) else 0)).to_bytes(2 if i+2<len(s) else 1,"big")) for i in range(0,len(s),3)]; r=lzma.decompress(m); assert hashlib.sha256(r).hexdigest()==sys.argv[3],"SHA mismatch"; open(sys.argv[2],"wb").write(r); os.chmod(sys.argv[2],0o755); print("[OK]",sys.argv[2])' "$0" "$O" "$H"
[ "${1:-}" = "--extract-only" ] && exit 0
exec "$O" "$@"
---AKB44---
4dc0003t0j=xj=xj=xsvx0e2rx8vbi7=6vwfl[6/dbviv=cq0=7o;i3a1,7k/170wb-7kqym6;n9;9ptjijx[rexlh91f-7gkwcbiu89xgx05er=zd1=oexmgimw0vy[9ycka;1ess-=eh11hcwb4fal7907cpng-5mgd6tm[t8ufvhyelxh-
8u]zqv[1.8q2fe0zp,n4nrxt0gd0bwe6236c9pr=qjad.21zwhjas,;gdxlyjqg92nw0//2y1a[lxllejw6=4bzjx,n5kw8.mk6hfwt2]jlu]deskm0rq9plray]j12tlnnz4q7;tl-
6kcgg36gad0mquyk4,k;bf3r2m/i5,d1.7ydc=f5,/u];2x5fpee5[lf[l/nj5dgf109dojy46r9,12yx6514gh35u3kfk9zugze9]o4of/65]vbsw4hepyw8tk7.uk;naebk1savdqy2g,x8yk0itu2ngm;9,,n/.afql0wr/-
5q=dql7pfnebsj775=u7kguarulap=e3n31z3nshwqk2s2wphpgny/426s;qg09v4qi1]8=ul12b[.0i7j8y3ec9.gju4a3017/3ujw2,ll4f8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-
e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivu33i1ghklre.th;7vfi9wrwg6eb4gklkywb55r=dfxeg=dsu1=pi4l4mm8du9ijjv,8bmaihwtajara-ntlqph33a4odmj,hbsu4be9]q6jd8-
ae2y29we6tom[clpo5l2f-928hy2tp/fh[0gmxqqxjstjq2i47-r4rcfmt4nd2gv79yrp6x6ddm04,rsehtd3ftxg,/2py4sxft0s88i[vmveu1dfrhh.-
sjxiqvokrgh47yzpfbaoel2lv31po4h99qe;vri7e,g;4x.7jgfq]rwc5k0h6/;vn[s2/vs.0569=5x][g]mr./iksitdp.unle4s0t9wfts5wps0gv;s8-nme;5r04k9mu9es2gwv4bl3typs/9d13=m3xqgpx167mf9hlyrx1ib,p7npr/t;vrg8iotn6x2kt45-
mvouyc2v8s-nr[eoo-od]by98n]o4w388f0edf06kqc[i8skk-z018p75d6t4cgsb3b.[3lbrs9e.;b0tn70evy7-
ys.;7]wvnw69[u6hj5om=.94qf0mxub66n3of9q2c8fk4pb,8csga=ha0[as.mvg8v3jxwapjggiqg1imqgba5vy2mca7pd71psd5tkppv23,oyb1l;2nam3wwky6663]hjg/nh[t[8f,r09yh1jo05n//pfas092[lo-
9vt=d,w1o647ilgi4tmsa5vj;3x[5[zg91lzm4=]gtslyvq8es/s9,yuzexr3wa=5/5pl129xpq619-p8fjecicp44xg-/vebbuei=i2uym,hvw6j3;a,]dl-r-.2fp10kvnzxt3w;4wjcg-
qrxhr1kj9=oxna1a6u;r2pd,n0;xj4ajw.7i46,.gsn4e/uzdbj0q741els[g75kix17gf7pwdm3fy2i-l6k5m1.i1uh959]zw2n248ji]fcq7ddw]s8sf73sc-
be==0abr0;b0jdtjs]tt4=vy9o5qf;0spn1esi6zn8qgao5n5wxbwljjqx66v6jllf=hxsu/6j9ib1funbx505e;2cgm,tkaxdiv1abf3njf629-x8.tl95yvtp-ary4e1af/jnrcuqk=/if=ucol=-
uutf.xxv3v[hp][t5ub3r3fjun.ox6558d/ni2vqd]0vncf6f8afkw9]6d.a6unidlm;]2]fkbbgq342xf9rm2ytfhn75mev79ss8zrrykvlo;;t]sgf;eifg8[hba3thxagu[srn3c945gp8gri;nhhx5gdw8re824[3jxmqr1dycw8-
b=;f]6c5zls.tb.nd/f[b786ps38p3m;x0]6fytqoa9=sxuykaq9znx5eb7p7w2xmmrxw5jwwvjqwkmd2c1-uy3u;bvj9fpsek2xuwn,4rz0w.rm8-d5pw6fdne4w5j-q7p/pks2=64nof62842at;p7[d6l75vg.m9vwk-
,96yb0qx0fe5g4ngr21q29c2u2xmtaqn9m3n]t.vmt3u/55yg37ys9g8dzig-
hjun5rsctutyc[f403n0o25lnhh26ut]]qwp630nkms=pr[bdhaml,0-ps=zrvir[igf.2n-7esthv66-ler9d61felj12bdoan2i=oaz6]r5rep,r68abkmp5f9;wijy23d1g,d9[gghm323/c7v3wsvuh;l3hacwfzbk2k57jmmg7]rs-thepid3bs/v711v]lkmul
jflsr890lm4sv9-fanln8y7qg6;nr-
5qyamvtjv8ocs20h3[14mv96zgqtr,y926224w2nlu9v1m1;0jly3;;bd[aoy1p9pv711;si7u0[58qb4=fg5f88cm4pda4u4jdzrd2iy[oq3h78x194j/pxnp]]1sr2juirvr,lm1wpfrvxydfoi824v0e/wt76ot/5v]sjt4h219-
46gb1h86nh19j,yhkg29[n;n5df159aqvdk5gju9y6wy]d/hb9lnae7c5hhekoisw]61dhp-6;7dm[o;8ksvkie1o;ku0hwo5mx9uokjpt,uu4rsfyjdbjwprw23z35z7p-[ryjfdo1l.1-
[8]o420f;sls[3x]n=1a3156mkkqnm5pu9b5jxmetxe72bi1.p6uekto;kq-0fsouwh7i-dk-n]=c3nb3gg2qezimyl4u/tvvbm-p;d22,fxocnfwq]g]ac,xdnwsob1,ws;jv-
tpx-v,70b[3bu54fubbd]r3iu3s]7=wrm4e5-m9oqpkd8ahz0reorm8owmk7irjtwyiqdgs/gq2x7phef5p]b02d0a4l1owgi66-n97qkg2]9gnl4z3ng0cnq6pz2wim6;7/8lx-
rucdncb4af86f/8tbmm7/o;=w.w2o]4rb2g1dytu.j6;cra3th2k.=wrxtqfu3]1l9llfrfttennj,m5-r,vmz,8p1m/9jn89[0v0;mmlq8se[rm,galbby96h2q;zj/u79/eg2wi;4q9i6j85tc66uydc7]1,md1w0l2kuti4r4=mh68smgmt2hp.vx-dr48n7s54i=
ml.33hp4/1vpab1vk=4hunqdiipywxa3k5q;vx;y1]ua711out=1xh348=48lruf0-bfb9p;;ub5e[u94vmfqea/u[986=w,vaj0t4q6nwgwe13fw=wke.rs5d9wuukqlmaj98jpe0-
fqlcssp.8hgj3x]itd2qudppbfuvg]j50p3s521eou7u3pbx9hlm;covwk3=xfx9a7axdiktkhq89r5n,jqwwvx5nhnvenqyigd3vv7;jo0uhxf4-pxy,tdmlbkgcdnfqslk6job-n0[yo,=2jtendwl7q6oh,u454r=ijhike3d0t1n5bhj4yuoievbkw.va.-
5jaly7h;l4b7347i3[64gscdwgxs9u76]rdbs59h9m26,l],kb5fhjfajio/ajeii78.lrz;afsrxtaa/j;y5a,q78rg/aqj43/fuarwzcbzwlr4[qj,8gh]q3nmeiowa86jbjb9jg6b4f293[ufq5f,;sl4l.3f0yj;81kwqqtw-
d2l/vo5v4art3grykppr,]342bwqw2gkpdjsis=r9a3ss1doiq86uuy4,lvc96b1swef5lh1kk4aqu17m]v-
3s.mglu14dgl/mjcp;=4nrfxvnm,vk=9=,be8q[.hw5oji2tt1kyi91qq3fwwm[z0ods;tqh]chi1ujrowu.7olrv;xifgn,fina7s,4ofv.b9u47pi8g87j6rpcwtghh]uxm9h58knec-
g4jh]ctb.bgs4i,12spuqo9goug0=jb1td/j2mbd]x8j]bxy3.bnklfouglfumzrunem,gkyb9;e9zuyte-b4o,tts5f01ftji,wqc79oo-8omgnxyq9c33]rdfxd;1acxrz7p0oa6gysme]opnk3g0-
]tyvcv5q7z8gpwoka1otd2ubyad2tiqkm;cxkl;dbjecs1v049]ic[b5ty0asu1v3b7n5;ty3w;luj09,8a;=qz]wf-
mu2ceudyp10dv8o6oqu7=v46s3;hqds]vw]z8d-4e-p37ek/nxwu0pvs6fq18wfpergbyc4hn[kauyh/1c87l3/jjoxn,bg4ika41xka2jv]d]s9r39geb90hlsq.gi11lb4lq-
jj7rypda51==1r=het63x3e8oqzka/i34jxg4]kcljo[xp2wj1,n8p6ryf==bsdgiq46,a5]mg;prt4ackuc3--7,j5hqblhdjhbsrmt5v9,53w63bu8o6c8e0[u9w8q6rhje[teeb90vt6vfx.4zioxdi03nk/ao6b1,iu9f2ra4p7r07wftjiw.g7thrwcmd;i-
ub.554[t;8jqx46f5pibkcbppo54xs,g,1g9.5[3prf01dmxo4eke415=v3[=329w[yaogwz5lg[6;rhshelbhk=wrkg2up/7j=r1//uq61zlg4fq9v5n/n-trn06zhmrchz;68br0sk-knaq6pkbfy9ix7oy3]-w3,3yen7-ckrsf4r[igsuh-
9mj;r=aff;vy5el/juvnq59sdownnd80.xw9th1ml/5j1h3blmy;bwfb5txar6w3fr63z.c5se3me8cbd,qyyk3w6]=9l6fvk21mr.ro4upxmqosl6knkmeiv42if/3x7ahbk9znk1/g.=bvzrbpk1fqij79w8q869.pw.q5[8b342lq5dv6b5g4it-caow4y5;8e67a
8.li1hd339wf29q0b2qevctfudr=yr,e41amgkx880[gj.duzs8;t1tdjockohsy2fhyrve4638sle/=s=-v0,q7=qy=dk64htut/lj0fyw4wrrm/bpdj]suy33dl8=hmi8loel3nq,ko5w0x89r5bm67dbj6rhdf6yget-q877=tt;ubp1x;9rgqt2tn-
kl-j0rox=fxkb9rf0poqvbdhqrmdakgabsh8/44yn.uov=6./dojh8i5iwf1tngbb]slb5q/yq7=g1.h.giqk265g=hm-ecvavb=k[c5;sd;48nhi452/4i-=0uglznuncv-/t0ctcj8116ujn/vr00lje2-.i33l.ketdwn2xamu0kt7s3yafblj0,p.-
qa]9wqvh,8/92fvw,r5987q7tns1t8ek24502[jtbdeqk1lie/vrzh201km84bigqmfryf]98j2f5rah.acfp3;7919u6d.8xbvvf2cc2d,oqn1wrvfsmejt72jw641
