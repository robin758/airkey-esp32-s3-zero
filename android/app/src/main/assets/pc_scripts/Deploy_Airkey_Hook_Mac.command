#!/usr/bin/env bash
# Airkey v4.15.3 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="7e41ec22c64a356c2fcd2f2e8e060890c6805da8594d26d43f5c39fbdc2ec6c6"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivuvrch64in0my2svlh]9[hfj[w/1tas72u6[skm34wrl[cdu5ond
xy8k4dxa/aw;9f,fy0jjpa8s7zlh[7x[amjsve57biijwxrt7yrgvd2xitimmgl3hrlpybqrbtpvn=dnwwkx6x=hjukzwg8v8]g8pq28gd]ds66o.dk509/r7jkfn-mr/oo;9e,07geusjqo70utl;ky6bqadscgmf3o5gut1z=2[zb2z0z=s30k6jr;;tuegekgw2ql
1mv;loxcv5j0go0gk[uivne3,73h89gje,moz5d,a5.2j44howc65egjp;5t5hwx5[1ckj3o]sw0d3yxtqw]erne5zpw/o6.3cqambz7lu1ea6b/1]mq6lto[d]owc,l82dtah8.j2tv-9a/7e/v9.-r.s40n83twuv9[x3cqap3c5hbkc3n6b9hhid7hg8bl6y8fm[i
5njkvj4,phe6h74=.md8u6bml3l9otpnkw[djqp2.1v3xfwid-fo5x.ibjofpqp[fis=6425x,1]borddi.2w]c5dpk4j39dnlpq,bmp0]op4odoiskm0aeu=o17-epb6w5vdkin0i]mxqix16ev-1j9g7[4,1koq9nci2htyw2w56[xhlg08a0f;3nye198;udf300f
607a6/5o6io=u86b4bw7=0l/gzx1k/3]a5gqt2bayv6v.si1iwca4bveptoiah=mpb2959gv43zo6e19gxk8ablt8gv.rmv85.,gj/egtqc6sh/sb6ak/em,0]2s8vhp9cjppo3k0=o.ft-6bz;li6dnkok/9nnqyno;sdlcihjq8ap=u78l13b5onitm69/3-j1zffn
hvn,kk.ra7s=jo6k4lswviks[nj595yb;aq2icc;01uwd,f0kh2d6s25mtjc=q5m4xvr.io[0x,7ve9eci0jmulo50zhgu4bs8cikbs7elctrs1cq/1w;;rgpfpqok5xk42x6v-62dn8r5bf3unis0odz5cl6s=s8]]0cgowd0vc1qmqb184ou-/u3fb1ze83koudp1f
u924rgm=abzvah0[l7gjnmurd0c6[vhp90-nua7ffw.lp23s07d-cndx92tk;=pbm19c04[u/j5.n5jixijasihyvfr4bukeqjl;v7tw36cmz74cw9l]nlui7g6epm8ewikm]1u48i,yg7wiy,0fql25e[b4[5bn4auue;na1it;e6z[7304.3q.[7k-39sq1.1s[5cw
92-0wzxv51gqt8es2ch0ddw504/sy9ja;5t23szum]5pcv52nxnns7vmiki;ok1pv74i/0u0d34x;6x[d73eblenh6rt288uh41knbk;,n3-j8od-/qd4i[m4d240wtfp3b94/fa9k9a=j-js4t1co7q56n,lfwb0=70,fmvsd;w4caacwgmvs=6n=8bso-nsgyjubg]
ubun0[k05/oswcckcy0tln7-yma,goqr/-7j2ixvtf;31od5doh3sxe0-ieea7yor9[g7mqgtac1hkd5l/m;a2t68m=3ddezq61/7m]ws20q23l7e4;vixj1=co783x4kgk,up9im[ij2.umr833ind2qdfu9v93we64oyr4z8t;sxqwy8t.bg]av6yc.8h1kp-]jw1f
6i03ui9.22n2f9h0tfijlf]2,119s16pdgxgc5ct48[gr,7qj=4x=ejee3y9ujdn.ov9kkhmmc06bqwlb0lr2fc=]9qwf-awsf61tbpxt/p0[lg3537xsacaeuvm6vq20.h3szvecp75nb;f/43,1l0mecsuntje/5q64up78h9u[sop67=8]enat8/ckx9b,dfgjst6
lz,g26m-3c20iq4nsljp9g;qetzakzq9,0.js0zx4-do,a0ngg7ivbjkxh]sb-gk513w[5v.ahcd1w6.bogrmsuofhljwro,o.4djih-.jm[3h6fkabki4y5sj92k8g4j8hf0t4a24vpwn2b970h][5oz435ca9cy[bvtmv75ok3rk77=s[pl0hg5bu=.4ubqm97wk7;
bpcdut]9qqh;;17=b3u1=vrt7sjbq6]r9ob/zbo45yo0gy4mt6a,ggqn87ldei9kor3mbj5]/i2-17lqhrd2zss3fvo258ll0w]cjaeseens5ijuj]8fm[9h.9;mj3s44[lfw9vol6qsbj0y9a9/1sdu2=5[xhr.5dpxc=hp16,cb2]6dil9aku5kx1gym99,mtxj,.c
ku0qkdxe9v800cvaww4uam-nvdm]4hb98,jp56s6=8e/fc=ej]00ksve3uy5vwe86hoy9q73el1.-u2c0nw8;ikq[g.ut3x0nkl-t91oti=twanmdc8,l=b5.te].afjmux5v0kb.riw1vpj=t7n9hzhg-77;2ll8bjupimw;ixwh8l52no7ylekkov2mwce3tfxv1pn
n/rqo;deiqj/4at62v3ens-tk1crsqelzi5;tuh8qpsdh7wfxekriyl6l78b0g8us91u664978ax75qo3nee7/o14;l1b0lh07zu4lsl.ueh6y7uch4/bkphdsn6en9kek5;n1[e7=x9pxk0g]qhnkd;ot2;mk3x];n;lv7654n6gcn-la-rkol0b0ipjeijeq=sy67v
07ti7w70imssg9;-56;9,kl=anx65y.cefoj7k/ds0vt18jndtb]fx0to/r[vmp75ghv55f5krzxv0rv;hr;foyb5qf5tn8hsf/pnzrdhlpeodkeprz3059bqkfhw760z8pyyss9xdhv08d[mk1;qd=p..156x5]9f=ed8mwkxlwi4-n921jzmposp6do[0jes]ypj;b
qgqd]c]]4hpf25q3c1xbgjflh2esycl-t;7xs75.fl9]bg,d688;m2606,s5g9xmwff72ytjsf1tui5s5466mys/x0.t2jmhw9gom6v8iq046]uy08e3mwwv]umgqh4aus]px-esilz89oemem21c04zc=/n7w5j;0/;19;rbi199vc/r55a8[fjymwe40jfk92qj9=w
38upbgmakv-9raxaud4x8x91f8os3aa0dxmitj;3[=s3q6=amrr0l5po5im]py1t;27xkc166w=igh5lxdd8u36wnb9em3etc4;d2upnasuos1c0p2vrcp6jfbtbmkv[dbci5jvhz8e;f4xdi4i41xm1h2eu2wcjevk]h1xks7kp7;f-x2s-ap/e=xaf]5j6wbom9=pu
9rpoerm2dggak0g29vn5zvoojbokwapxktgf4wkyh,h4g=s0;g1x4e]3=y1lviwj64c6owmnp5ip0a2aw8t8699is8vko.0d283amzpkbich-hriif/5644]b5c,rm-5sgi1gj.9x=-aqknhet;zf58lyyf[damgbcouamttado95b27cgdu6d./5jto=ejcvb.-f=]i
kzfsf3iuvuh5]algv3p0i9ycf6b3v1go3209bya1z7=/hth4h1tsaq5qm=o11af;gsg-4[vx0x7n.n3wjco5,ipuv7t;l.ai;4meqfmmrnq3jamvyvy4q2h7=xx3djfewf/k250wf1qujp583ft9ohiyeh;2nxia/44hvbo11p7m0l804t,9/vxeaom5j23o0lbk5rpj
j4xwxsao0hz8t.el/i3ic330bg[liia5lqthmk-ebd1rv6cp6m.w]jcf-vdh8lsi/thsitwtkvpj7qiv]lmggcpu0sfqzdf01f9b0qnpvu0y0h-lm[1;/8=ng51f1amtnrvvpofdbmkirocyqjhk3en,/v3vu1dm66mh6w,qm98fqw5,btntvndtepqm]6b3q]mwniry
juwqv5[6u8ke]709xss8d;0c=xklahfh8yama2=g73;qu80qls=jpjmi8]sd6f4c8d5we5xdyvl.b308o;mpmjc]1ldl9ekdmq3jf9uthfttc2qisfvbjkf.oi=eu]=qivvyot0,9g;nk;1r2jqxia2lguu]2aq8f-fj3;78;b7uf-.4sp0=7e]o2]5n1]cclw479h3d
wz42g9bkcqzmn/gh.mqjg[m666a4cu6thboh2ec=.g]5il.dw8b,[bm;j8fbq-k.gnxp011v0-xcj54]w1gam.h70ppe074es[w575rdso5rmco,3m9mbjju,ti8r5jri6qmebfggli3gmx4,s69eqnxxk0k]ho,9bf9f-bepg79,uud5ptmaxixjoohuv;4;9auif2d
py70irczsb60mv.7z99r0njx6b78v121vic5awkeifx1,8gis4.3wnju,lf9ggc6t/goa6gcchhmfodhj2nrm.tp5frzx7z/msxaqcb]h3ol1gcj,n5rm63vu0yj0m7u8gb.t3lrymexzi.xx3jdda7p=450621xv=b1-3d6bx62m/c9vj4=q,epy8d6lv3a0.=u,9u3
nrn/mg.45;lstqw]8[tu5csi2mninbd2jmm/-fcovgiionc/nx=;45lm0,pqrrdgkrv7;]97s3ef99bm13m.c1znh,pe[5uu7vks9wvp3,38-2urxgtx7[ke0o[ma/bj;bql/3f40i6dvhh4me6,9kn5c.4j-x94kan5ervt2el0b[rk988x96xa2azweka-bw07anv1
1pxp84euq[etn7w08guek44axs3j2jrmutz3mwpvltx3s]-mlsu]2r984szj.[odm6m=i2wjonioq7hakm254wm/[qetqsaw9xvnwqr6x5l9.5f4bf6lue5j;-amqesli-mxe4s5qt/;aqteyl3o87b]ekffh-k]6li1w7-s
