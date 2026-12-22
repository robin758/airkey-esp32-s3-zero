#!/usr/bin/env bash
# Airkey v4.14.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="898ec51ac77c5dea3a732154b440ff10c037d1d80ba3100817e42909016dbac7"
P=""
for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null||true)" /usr/bin/python3; do
  [ -x "$c" ]||continue;[ "$c" = "/usr/bin/python3" ]&&! xcode-select -p >/dev/null 2>&1&&continue;P="$c";break
done
[ -n "$P" ]||{ echo "[FAIL] No python3" >&2; exit 1; }
"$P" -c 'import hashlib,lzma,os,sys; a="0123456789abcdefghijklmnopqrstuvwxyz-=[];,./"; t=open(sys.argv[1],"r",encoding="ascii").read(); s="".join(t.split("---AK"+"B44---",1)[1].split()).lower(); assert len(s)%3!=1; m=bytearray(); [m.extend((a.index(s[i])+a.index(s[i+1])*44+(a.index(s[i+2])*1936 if i+2<len(s) else 0)).to_bytes(2 if i+2<len(s) else 1,"big")) for i in range(0,len(s),3)]; r=lzma.decompress(m); assert hashlib.sha256(r).hexdigest()==sys.argv[3],"SHA mismatch"; open(sys.argv[2],"wb").write(r); os.chmod(sys.argv[2],0o755); print("[OK]",sys.argv[2])' "$0" "$O" "$H"
[ "${1:-}" = "--extract-only" ] && exit 0
exec "$O" "$@"
---AKB44---
4dc0003t0j=xj=xj=xsvx0e2rx8vbi7=6vwfl[6/dbviv=cq0=7o;i3a1,7k/170wb-7kqym6;n9;9ptjijx[rexlh91f-7gkwcbiu89xgx05er=zd1=oexmgimw0vy[9ycka;1ess-=eh11hcwb4fal7907cpng-5mgd6tm[t8ufvhyelxh-
8u]zqv[1.8q2fe0zp,n4nrxt0gd0bwe6236c9pr=qjad.21zwhjas,;gdxlyjqg92nw0k.20eb61k=cob=berum3a6aph8nkgv[h71u7/7h,cn-le2ys1-
2aff=0636i2to8=j/i71rwmh4vgjs;2y;wsmnfe07;5e4t5vgphi8hoi;8.qm9/aw8u22h6bx7pv5nu5jjnrwn=but4;0a;ym6]w=6mq.uubn0yk37d3t01c7.=9o5u=fg=6iylo748v7brlvzqrcld3xwsuu;jo=ub9pch5lfkhrhsoe7l.l.[o-
17ycfe4d3fmptrf=ex0p8e1dy3;htibuv]u[ij[.3mdw7l5.-3ic4tsn,c9fgwfbtk,3sp3.qd2q0=g1vna-4swpn8.9,leqy1c4eqrdiam9ne6k8-/sc]lxcpg7wta4=k1gfbnj6jk58]2]28t7iyvwjxk=mig5j8qd=tan4ewa1cwo-
y2wodivh,r6[ofu32=8om4ick0lo2=15pf3lfuj;edw8;gc-cwdmh2/nznfq;5e-e[zixwe83je0bpm5yoo6gsu-2sbd.]mu;fp,f-]n4vbc8vpl9=fua2u-
yfvu84p7cso=pj;bx8y5=dje8cu[2of55gh/eb4w7=kw35u8]fzaen]mnafq3k[]fapt40gbsvwki9zu55vha1=xm.2k;w6f=3-
4mg]5vv74=g3u7nz6d,8ui6==pskvrbgu9b7nqum3;zbr=nsz14p32es[/4tftjgpqvk]963;q6tp/xhy40rah0gd2s97ihr]j,2eq[dkjb9s1m3ay7ofv3[3lolroyaeia=z8;nbtuk9exsnpr632d6755s;1f8pu8fv;6;zu5as/,ek74bdk7aedp0upp5dxldepyi
ehl0fr-rf9/2yjgmibetf8akgc5v3wwl2f26ooi5;ton2y]liiv4rplmnivupmo5hb45rp3k9caxanv782hcb]hcrcm50;k48cr3xu8]v52i57lmu4zk5-xfwyobtaat5]whkom2896xsj3e9kh87f9dqg,l3fb;kh8q45ac4[q8[sb1a0q3h2b-
nu/qrlht/0v4,5acgt.7ga2kzgy.k-ujwg4p38l31bjsoewd6meom8,hdefi-gki017lbsnp-3rbvnq92plh;8v-ruuhowhkzkomqubx6l1o/5iuivzs]hb-b70goje9ue5ncozogzp994m[]wx8gya4;[sm-arh7yuuqbrx46vmlbcs7;5ubp3zm50cuqr1y3gq98yj
w[tp[c517w7957ncub7d0mext,9,gh[gt,;1fcaz6d7s812c7hdlbetxom=n0zfigljebokdnn3mn0rlqzlabe7[22t/g,6n/bt=1wmt3.3ig3i0hpd8urw9oecc[nw5xzrf5q1wak-7km2ldw4]t2-
fe90w.ee4k10ej672py6oiw.sfn7imzt[ss2q697fp.wp;6rcw9c9=ece2dtgk0.2b8615bm33lhl1aj2/ilt4c;raspy1rnb7u38nu1kcen2qw[9eit32cuke3/1=inaqe5v1ckaj.svxh=ievaa/dgw-s-]idims7gp;uq9v7rxor61xg2rjxp6av0rso5sa-ek=wp
1fqhm4.3czjxwim/uxx7q=bsgfo0rwv13d0madwl74.c3221u44qqnw34uebrfb1tc.i660pdlu2k1qiox3pbzb[;lvc9i-j8kk,/m,rb5be]wjc[hoywaiwezrxfot7ix4mw9f7b0ozsbekldo0qmvk99/98vor37,ekwp6byx-
h0sseiac.uo]57.knkoj/ajh,lf20e7494mh=kspqoa74bs4yog1l132gemwvt2gv439/=emf03]7ckdz,ekbn09bmyc]k5ffnqb4=iaz1j2[jdaovcwsekglq.3w-6qy/pxh4h=3]7m]dm10cq48-
d6;o0.xwm64i1ime06i5[;hvq4;85[ote/m7cd,mmp5kdve/tja3ch.51ajy14[ovq5qf0l2bngrtrklc5c1fbtgwahmf;eljd/gsyp6ixwv4p;g1dd5,l3,00yu63hf6p5c3ml901wpjkwmushpctbsms42/jjwtf33g38oks,z6;q4kr4/kmlvrxv3zkh.prfuo.c5
8mq9pij8f2ip5smxrwduq[pm1g0nv525tv5q/6hjapsbbz;654q./3ys2,ymbo50[c8zj7tlhs2q4oo56500l5btmx80v.4o0iwn4hi0f1ljl6em7mngq/1jn1se[ettxrxrynb=2e//l3bnv9rtham9m.es-
8v59fvg4mygm1si/9hvdm=ncchaho2,pp099/26adxp5l[t;eb;65qpqt328e5pva8.gyfr]xwwvaa]qp-8chxjnbn6liuvqg2y1o1cfoy7h5i8l8u13]es.fw1;goc8s7h4[b.t21;wf;4ct9.bxx[b2n5pu1x2k098,ga0dj=,ryo2wlj,x5h7czlou/39x5sjw-vl
]8j7584odzl1y;k,;duitjn7u/4pnm[nqnba820.;ik,vhmq3zoief/nn2wbl6oqsl.6vmmmc-g=oun9a/77kspp;9a2rwnb3xdxbdgq0d6cu[5a;f,6d2wps-
a640u6007vodr/=auw7;rqo[3tgtd6u/ocl7h9buz49h22fu0kzl7rj9dl10h508k39mgo[ug7h6not,918/gld06[p,1mofczzaj2rl71s74--4cxd/861.7xn1k0vs-j/w2zwpmzgssseyejs2x82t07].c/mn53mo3u,5taaoi9ctq5sz107mr-
fydsghbvhm[c1heurreh2qd8pl-btu4c,tdetm=s3vp39iv57bbtec27f0;hq=2lv,udu7l,rwtjr=kk98x.j7b71ocq5upte/94/9h49u3y43zk7s9=5wdqhzdh[wj7rsvles]69[gryi3hlbhn-m5m1od7me8a[ksg1ke-fn44i40a]nupx-
obmu9/381p9r3q4wm5u3jig]]85i8584okkl4gf6kzgf-nekq76rajk15[oxufnkly.q8irnrpklb2jc;=dgw6ctg8aks2qhginvd2x2h]1ktmhdnoudyhod7rmfrsbg6phrxm-lo[032blbta5je2vq]ke]xhku7b4obzjk/ws0bydv;[r.xa=,telq,.6v1c.n3w;c
-aj7tvahuhx4e6oll4j20g-e0x9qgr[61upwd.q]5wrrwa9gh=7fn6kmv7/pzf4axxzh90hq2-
8y.9zjkbzioruwilyt0a8xsnowedp0lp]bsjintowgegk31t4vbtn/km5ds518bi]mwzkxbn5tutlz2xily;01kpn27vo9pxv7ts1w90enj=2/iugibys3enah0jqdnh79..g1;n02p6]sj/6vqh7p8;g6kgri,nbiqgub]frbkxhcvvx7-
er=ie0]oqf40]cfh5wu5m17idlnnt4[qvwf7.h.5jt4oh8q83osr6vfdfg43n9=,i;fj2bwf;u;;vhzgjp2rtcb4q=.ky,sqfb[crxdv8-
lih6r0voy8m;sminsee1p6020[0e,]6o[twygpugp[we0f9/b8[3duo.bph8uphjlzschcy[qi]9tsl2pn1o7]zn]xkb3hgxsrtt7hdg[nfvlj6aj]4]njm/6vzxln5,x93wey-kjzpjbmus6psujjvjq08.qgsboegcxx.6v,-
tryj6.dyl76x07mkn29aecw728to;f1l96r=7a9l,1v7mgmu7efdlf9iowsvx00b4967mo2gbh[dksbv.u,3i5fn69hpdr1ltni5/hgv00qmsnpp2[bi21/433z51nd,pln8qg/dp=357kwdu/28bag8m4ow5hqj4dxecp;db/4ab6xmk0c3g4;s8f4os6pnu9l9x9j;
frc4iz=7a]bsi86wx9yr4conmq9jwt4cjhpndwy8gv]5u=haifb[opijb]82vx.4ocpd8aj2ft88w.zhxrxmi5x,7p0sswg[ci9yi2dnwoe;/a973=31-127ugcquv4h3g98q4l89yrfl]jrdhq.4ysewv79euty7as4]s82.k=z3fpvtym8-2t/d1rl6-
oeboggutn6p0isauh,w.fhq81m0ivsuij1.g7nzech8lnu;xvkps8aph]gy.ts-kkf0s.ntmvo.jz;6dlfustyjt5sud8fi0t,a26opgf0,ral045i4jzuw;aexez/m5zd5;5ux8w0idmb4t5q;2/=4d6u6cqoth=qmpjdrma-
t9[iro8bba10dd/seu5c.a7g=ri]apyprjf10g.y8olo]ll0]q3m3x4cqiwsu2eyq1-uqaww/s9vr19k,-rm0fd3u-
kl8lasj6[fmsuadw3dllofijkpdi0a4wnrd.h0kuhhus,9iq,d/7usp49=asamz9io8d,1jw3vr/pnqb.uq]nf.782rh/sovhdsncqypj;staf7vaz9avg39bgf4iu94m]b6cmilxrjwiuu]10c=1cnax00/tenfqk8q8=5y.f]dnkah69vbrb..v=vs[u5e/qza03ds
d6vtp57xxog9cp47[4-vsdk5vi5df9go4]u4u5l,ddbvvapujkiolwsxa;=tz13,as8-ib704go=7ac5m4,dej9b75u-mszj-fjh10[kliojd-
lk6x;snztjkxobhr16x,x8.n2g56bpx1,dyg3l[jsnc342qk00v3uaijk7-zkcooxcc=kxoxopkcd1i;j3-t32.i=ipyoa9]r4od7l95jtvyj0yb4[pg-f-;0t36q8j.=tpj6kt1guv5s6dn7]ov1tf4]tq-ngd4upl5fg[8fezvh[2;8f[v35-1x,r.8uhvrlewzfs-
,il,25]fcj5kr81m5ex2m4v3gshouwfwogs4=q2c9huo.gcqmgf=dyg4lzx,1qk[n4otd05=z95/acyq239p8gfjwe]9e-
w]tx1fm/9vcze2c1nut6i17nc3,tx/nywoj6hejpcp55ql;5369hw42;saf37[mpvlu;1xt[u0;p9[oqx9;wi5968m7tvowdj8q2;/q;d1nks;1uor1.j5admkh8]3t0xae[1h06ezpurhdcws.koom3vekj7v8uh8tme6vxbkrt=5m=,mznes1bqdtrtj8lf8mw-
58a=aj6lfa62fpo09p-uzlrhv0vhs.1u[[0q40dek[=3e[7]8e2ltonmtja8;kcuboag8vs]7qcgq802ogqdcvh5lz/o6u6]nh7z2tgc12btghsfvn]m5.whjxqyrxxcwnj910rnk7106gn6m2;i6e/0,8q-
yhiw18gpw7e18e7ma=k503dw.2,/vbulhhle6rg5u.a8v/v72o,o1xdan,unhvwuodfxj,t;tafvc[rddx22xcx/emtngcvf/bms54zpvc2-,8rnrk/emt0wum.pp[4siln,6v/6qc;0fka-w1f6k78qjdjfbdj=4-
igzce9=r.j2.]973p0/15c9w=4d0c=o2nv8nyfm9utwbeou7l882vdqcsgh=.fhbodwrwnm]jelw2w-k4i2zygf4xabubugc9up2b0mlp/r[;3pgs,ovtr8w8i]herqiff9swv-
[vuqs1asz2kvh50sk/qbpyeo]of1b85fss2iwhkw4s8ny0dmw933vc.f4sctzon8q5a3hzl9h46,54wi;irxo8tdohxs-
i4d=b6,6jilb2r2t15qumes0;tk,jj3l/0htw81cmuhvn5c4g8[k4h6tg[f2=mc6rdqr9.l6=032io6p4nld;oa/ax9u=wm2fbuw4xcja/n2nfsap5zghyq2[o2ih[;8a,codtfg6fa7175/otg2xsjrj,bukoia8h8myd6uljh25fo5qjfnfrvq2u/fg,gsaob2k8gn
c-23wstgmg46ibw8ihb3h19r;-ilt05gkljue;l/29d-tb6vt8cw9b98aw2s.ws87idxkc1lv5m;lfp,0a[jut6=i2]=g],j/c8ogfv4931h2luo-g1v6y7tpci28lwg85ex;8ekqi9/9g6ntbm]c4c=4phq-zfv;m82r6;iugfltv]dueowxfxy0cbhog]810miyd[j
krtcbm2t-lj8l5um611c79ins2k9a079wkv.0/9aztcx65q[kp212jgwpjhp5t;paweah1p7ve]08]r4sbbm89qpo8ni4glv1eo692o5l0jqj31v;;t-k9-[v-
gb4ip[4bx19qvrw/anpkq.nxb36dqov6wu14jl;q0[tk4]h.js3vaqx133dttxty5yled1h7=twou/hlb1hou0tmdjgdmdeme0p4guo9q]firxd[kojv,poixbncu4hia8rc0sjhjvhoo9e1swfyw[g9y,nzul3lxn0rpz4-alw7j1d6=[59-bc1xdnpg;f[ar-
1gsmfrheiop9xsb;w;5kbfc1en39x6jqa,8gca647x3heq546il189meoe0e2e=19.8rknl03td6t0dt.ws,sbz8s6mm.r46r77fwc/0pncc1kgabe5mb/p6xxhng7,g3hr91e280khe28m.lw7y59,3lncxi469uv9v4oxispcojk.o;hj8zj//fy3s0;6[w17vb2-
4jo4j[87wtdegsrxyjr[z9xjt/[5h32-g6,cw,2i/08scc]kj1;eixtopoz]ci8xy/1rmcjtbc,b-dm2u0s4gwn3.anu[m;xd,n2mebtfjknx3pqwo6wdgzed=11q43amchimwxbtx05fwald9h4-
]gt=j4td4=v==j4t9ty1s,5=kv=[292016nsvv4nak75;eov,c119lzb3b4xsml9x0qgahp66962dohm1-0fj8n6uftr.njupp1ccql42ul,360jkbxgx5jz]f=71;7fl54bcr0-q6iq7]8ue2e0li]l5xoi0v;]sprqn8pjchhmbs34;6r3pjzfb9-
w02eoa4i;axnmc830w4ja6/xcbq9=pgw18t85-df1;n-cc[nq[m3l2t0vd,vkdihfmqwiizwnxqw32rc55h;07f4.bez2n2/2hcfwewkd0gosf92d2mm]t=-
mz.kzx8u8od;flyq,z7gprb881;kj]v1=n3nc.5wm8qaudoem9w4kneqx7lgv=,d,m5w414n6r[5nq1n-8m9liwak4hn278e95=h,7oywfaqrx/k41k6i3weg1qahfik3mmmnmah3[sbajd3a,u4..n.9d47mx4cqta43d.s8sap9/8d07jzcpjqn1x-
r8,r5d.9l0trziawg[;utsq;uqrqcjdb787dq58=ig0geyb9p572xi6b7wcu01]y9u10wrh49lzfjbp77ld0w4h0x0t6ya6g232iew23cf70;epxc3u6l39-b1nx0ztpo4fo]q28xdfeflfc.hxg114pj[eh7i2si;xen5b2jv0nw5;2d1qg.qq-
t[ks/;f0hamwqb12x6d]l56i1lydqywy.eh.3sfh=8gnn6]f2i-
7weut,32schr69fe=7mgsc9dmmt1uioihe0,g3lj]paly7c]c87myaprlkeeo601tiqlno4wjbqs1gc3/jggd1uf]x6h/mor7lw5q08m2j8on[e39nlp3sc.6xur1ht2;n=nvoskbjt2j8o5ffhri]6w,uc37147x[jwmeuv1kqm02xi;793wqdbe8hyfntliv=ehgtg
ef,=ph-t;/u;-45[o-e6y-
e,=cdzm]9xeqe5s5se9z.jp0b2ke13x4.v;lha/l1411tm=we194]3nd8jgxd=.kvdnvlmui3bf7.su7gw658;yk1bsi4xgnrl]f8wn]6oss0j]pv4p709qa1q.n]55xpdze3tf07l19m99ocfjq5.8vdv2je=sj5jfy,h7ys;nuve996hvz5;/paypojx84rns752eo
ie,btcla1js;rxo;aciu4zmg.vhk1g75hy2zuqujmslqjsv949-fi=b1k2fe470h6jkxxv2r9urxl=pr2f7a8xx8s=mpgo6uzj35m7glx,3ql290kn4e]wje-
43iu0gj3ie[;k0stbuwv6u6wc3burnwo,4.;kjyax,p3adnbk8.t6ypo,uzrck1wvcb9nqmew/wuy]0v;48=v-;ggpj0lat3cgouvfanz9-
ohg1e.p5c,q24fv8qjcflej64l02u0ox04tejx4bl0fhj8v]b9zedutx,cn06w82c4wbdo40]i2i5=u1s6mx=8aju[qq2zhk-k5lq,995hm[[gyvbbeaj482z00fdlt6vr5c2kzvg[ybl.hx,ommw]9ug7ia08iwxmt3jmuimq68ectkvvb5zd[a8,]95=dotm-ssswk
d.ljpcd35cpjv0jh1py.d5gpsll6fvfzo7ffoq0td6,pb-2r8kugkmk/0kyrrx6]0cu[h97m=r0pc4c125oo,2xzdd4y1bag.mjeb0q2gd1bjojd00q9h;5ocjpriss94899f9m/-x;fcl[jt3imr2zoc]l8ge3lq6.1ee[wku7lr8h;k/d7,-
3kydgee,r8[2n27s;8guewojv4i8rqsych;mtnu7k=e/lktffoo6;6a1jhl=tpiw,kidobppxt[q1yx,as8]b.ioqy8lkmb,er=98,3,srlg7e]btpahkeb.8=[ri]hz69;,gr3c.zq38gj]0b9r8-g=ap-
0f3zdhg8/m6nlrfwx3q8iri]kaxxe48jez83arpw0/gonlg63s9tdxo0c6883wpo0f2s50bn,q.[m575nang[u49s[;jo[dkdxudnopgt56e,93vwn=d].2=.r2r3j124y2f,est7egi-bw,pl;v2q150qn2w46r1ah3s=lbm1kwq/9p[0wf3i63xc1el=6p27b7xsyx
/9fss4fd387k3b6u-qv6ssl3dixs/b6]f8l4=[a5e6a4vn0gvw34hivrsnkk5402xk8=hxss-97tv6tutp3kp-8biuh694ti7afyfg4fpswkmc4zxnlwdipi/dw[/gjl2]asp2d2]5k/ltua1z1=3jp.w8pskvl5qrbj91=7zcf1enj=x99js7j
