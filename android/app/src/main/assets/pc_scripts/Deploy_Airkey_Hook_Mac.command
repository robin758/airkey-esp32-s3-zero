#!/usr/bin/env bash
# Airkey v4.15.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="f262dec8b78599fd985a0e089674a7ccd33cfc9d815ccb9026ef7ab239fa7f10"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivuvrcmo21d7q[jip1d7j82s5ihm7htzfh72sdi34xrlhdo5/zs[5
6akm/pbb=atf5;v04]u5;t48gp1fh,p8z7].ec]bq.26ehp,msog.jnqt3-=c877u89svg=uifyo.hgnc0tpc9t7trpk0kbahqaqalvznkmowuewo/9-drgxg[0ts[n833y25d83kp0d75o1ng-59dh,mdrclo]khvuui8;zio1ojr9-plao4l98o;85jg76rh/4a-vy
05ifm-09zks8onhc9bee1pk657-f5g,3w7mo2xttc/off0nc8iks6mwiu5a3mlh.2xrpxhjc897clr,vg4ia3fl/q5/7288d3uxtrj/m9so1=j9gl].d82h32b7=hufoj3cob789ga7x.d2q88n,jg=qr]u/b9]-p2ooq]r6-l2fktr0]ip[jo2[3et7gg91/5/luirh
=0nujf21rn-82au06biwdo-um47g.kwn6]w6d3j]ixi.04mny5rtz33cxsum4[c7oki1d[p2tzs-fam3s9o93[w1k4[tqhxmt/b15l]/9iy8m;l.ggqx7bp4q;03uc63uuds4r4ls7x;25.fxxc0k4ysmme1cnh7p4;oe11m]p2gn7zkrxa5io9/t5-uxxneiwddmf5g
wmncrnn-a7c86a=kxiakc11v3fp34jsa9lwkxnk2idp539myuaa53zp4xrgwwrhj=22as4w.8a929g2o6ti7ahy39wrnt0nc5mmu6wnazv[zw]ww[kk6sri/l1w45fecnkwphx-k]2q;hea[wte5ir409smcrksnb;gf,c44nixdt-b2.5wxnjng72ig/o;t58;qxgmf
lbc-j=yki6jm30s]7cp0x.2;zl/w7s3sy9oe=s6kn4q8jpdr5ldsti/4q64e-5[h4sogju4a[wx2dqf179ehtk6diz5k0wbqoe5z75s7wxk;8e8=x28m,v9=u2/72h=cpei/=ge=h1=p4;q0]hng2v902arq-gbjaz0av,7g4mj8ldudx[r8n9dswsnk0mi5ovo13hxn
lm21wfo04ff7--3;li5gq[4u01j1b2=k63ve6v19cinfuhj7y0t[;1h8p,.d7zp1fsv/wzcl][rnt7,=vs;0inpqg4g=2kle2pig;amm7f[0x7k2-k8z8j7v6yhq91rcdd[3fjc3=4nzn[.2l=f7mn]kp2vrea5[si3bkns2lcrf=1tqfg-bui38fv2lq-u66xmld7n/
ld1ashbusr7gw0tg[[knm0,sjuh3uk7vsdftg-hbgfp;ji=epknnhwv[uwxsryzp--nw/iq3drapnu12md/a3g0vgmq.-20j6w4idnq13jho88xi-3h19ihbdo3l3auoutbxnkyttu1=7dw7b-.9w=iale]5s6o1;bjesx3wtl,nnja42g];57]s2z8-g3y,cp464b4b
j72qslw1sb60rgn2lr7afbhr9qoin9oaxjkd3qdkxoi9luqdvgph1x0fpy9rx5kl3g3f42ep5u6=03;c62n9wewsa/shbdb;vj;/eeyb489ehdofuh5u7[cicaxort6bd6f;ysfvi7w0n160m259c/,j.;7p5t[28pkkxqga4oupfgxef73xjvch4/jw-i3,mb2w25f0
mw9xzqg83=aolmcnj3ryfv;ses7xcjxhsvhv6tggcp3fpz1gl62.jk;qpjqi9=96z6w.jgfkppj0ve8r4;du7j5./qry3lk6nhdofvy0kt2oyex;h15=pd]6f3he3v8]d571ja2567m,hwi3fkwis0r1mjfn[yta;r[udaflb8kl6px]w,1a0jv08udza611/4i8qv12
w;n5eccut4htf.g76kklz4gq67.bcxv.6q=ft,9d3=t]xhtmxb[7/tktbcj=4=815;h=xx3bteww8,evku.iqw=bjzhrcd1,sh/qp/6t,gym8/dchsb-xec=4cppszn4qsi7lm79-bg1/4lv12mwpam=cqf6h8-f9/ifujs/f9sh7egl/vgsujdnw3newq;recnx26md
cm9.ccab[cx08oq804;8ygaz6k6etkgmzgczxf],hfgbuvka2v76bbnc82av30x603x6de6h/6doqfyx860crr8/m92t]/2b2tttp5o1[23;ihy.gnxoe7ko-su6kd9vhwlk9rb6gr23]pshj7hek8[fdqg8=83k49=0now=59]l2rfr[;2wpfqll7[uvk4s97=njjga
b]do90t2u4dkm=n[g5,ypn]lcjxnrd8uq4le;i7ppw;otu7rd9emk223r2en./1y.91e0wnh;g1/131lis9320x=]42wj6ys93d=iiy6seo1yin;m5h0iyl4z-b6jo8oeuetkc9.8nvt473g7]9/-e509[cw9v80.u7jk;7curfhmec]fgtr33w91d3fl-xeb1batv,0
b8hr[vn892.igt,n4trjvrl9xn.e3pp.18.n4t40me22996odv3n0y5p9v6]4k2t71ou6iumkjb3woe.q60ifklkwfb[;6f;0lh8s3wablubir9webw7srewp77pwvtg72[7c4t5yn2mzf4jekyu;1vjyswevjdr,g5t4afic9unnjeelvy,v4/gk9vl;qantw[2psnb
92ni8mqxn7n4k5ytdawhw4azxj=jmr=mq]0kmfvcu6[n,g2-0fvf2dunjr2qth8=qq03u67dm9veh0pxj97,vw6iqzf6z[bdn5ej83hl11ijpey3i8gxwt68=topu7vu7d6ik3.3jva1tdl,ht1ip=rs,=s1yobrf4kruo1d;gi-l3u91o0jjd.b2nofxvuroi,76.bb
v3l]bhv93o-g-6h1=shiuwccvb0dx6x8e]y94vmwna4sc2-9,-avqf.e9xv1.751wcjljv8ryt8jeqhmop=aw]o[s87r6fwtgo93oaxcb]8nncgndt/97ccfq[qr5kp01gqvw21464msfs.tm51509ln8ibilkbb3svs309gzzv,jq=41pe1b[e4ccw7up1g[rcwyff8
0xpn=191ki8awj68/]3mehjrnl.5luxzdd]l7int5au1mn3d1-5xdw6dzjg;80h14ve951kxon0thb4npwlw0d]h5wada10la0i4mxxp1d0g4wz5x7t=8uizez80r2h.z8mxq57hpjklxb1,8slr4[9;m7[wrt16ousws42s7q473mnzco]v4=zgm;t,3t-p7[[vi]tp
vpycn5emq,aqe8v56d-ccnv]01fqlqmo/64ny26.h,2tqyd[phs[pvy0.oaiw6m2hl1p2en/f8l49elq2oanknamj6=wrlxvajd64lpmm.f82rjjfcvqncffvmkwkmbm003upe,2f,m52nn.zt5.eilwkpebms-yqa2qgrv]equ33-cxbc6rst7n4iovx12=27qy0.m9
k3jn0jzeadpkc338i62x8k1k536x22nac1[5064]]hm-o=3wjzgzocea7vu5lr7e59gzgdvkh0ugsw,plvn50end568yv[m3a3n[f9/f14dqym5vceuuec-63/btiex,czmgfss=.d5=pc]sxw3iw1[ricsv8o3],o,20[nkf1mur87fusp49d9bp5hqo;]icu0i8x1r
txml0;d]0e9bpdvc7r3n-0g7jnc63mkvrtmq4imso-l=/fkto;[30]3eti4out3p4s6=w9.9kvahxj5/.2y;1eg7=-eekw[;0;62-;h1pfe,sp-cnznfs2u2f;du-srb7azhiqq16560uxpau1gcyo4r3dljk8cr,7i/krb]rw/jwt7goagi6js6pvexs3ip9zw1wsqq
egb-cs93e4s[772vqgsdncdus08yg=7hduiy4m;wqr4s]tw9fabyigvabg2g;w3;b;33vjr3w6;/dc5wfk5ga3vzsvzp]sqm;l6]f3e6zs3f5f0p2;p1v95usb=j4fzt0[5vhv.vb=f4[ekfkjzitw-slrva-xgw4yb5xso31gntbvo4sc5ukhof2hi1smj[kln2mvee
]m81086h2lsl-x1fkndxqa/hzujtk5;/s3xmr8g1wlk;76;a=1t[acjfj3sfzgruvq5/in,85ubfrr0y7oua0lqt99b21.pwdogd8xmkxtqn],shwd0ge/oeducmjx6iul21,9mio3jmf4zs;=1j-4thte9k90j.-7;2j.;2m2v=7fnsi9uowrfixs]xpzx2x6d]gao]
44ta,;ehe7]wo3]s5s1h/dtchcu4vbn=5at4jav3oqdfox/zmd[osztzx8tqxasupidhhti6myylorttdgat103aa0fubw;l58[evfqd]c5sko61iaevc2tdjd6047pi3m;6i8bxj-hwpua7lhbo,371l24fe/ux7xbe69yp26-8s]bj5l]p8r.0s[njjt3rlf82c1on
mjy;urt38100]jq.75eklzp/80axx85lw00oci28doalgqghrs1;fn9k]ser=md[dlvt-rb1-11-psgez,vb4wt4k7wb-[4[3osfj9.a11rvz1[-la8bcfu56l.-fs3k;4tqp9zkc4h6rxf/,hh/tt=1d3ni36[1r]98dzt3ccylhpk3jt7s.9zwann9w;gf=d8jx3uq
-2eb,ffgi8ll;]8coj40gc2e=wr-r1]sh-pk9wsd-w]2uepxk.1vsbin2t=tdeqncszrjkgf2vn0yf,-tr6gierwr7aqrzw3tm9bo7=82d=j-aq=ad=vpx[7m4iv4rjd9c7s
