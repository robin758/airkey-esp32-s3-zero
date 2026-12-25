#!/usr/bin/env bash
# Airkey v4.18.1 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="914397396216f4fd3ff0270d21fd8308838074f8b586221c6e59f352e55a86e6"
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
ihwaj]eqlr43jn5rhltrd7do1/j31o2en1,k77npu8b398o7vcqu.qc,nc6[hopw5js/-djvf;x46oa=x5;v4owr/fgjfe]r29=p.evtr6t9hl]vt6bn,0pwlg7sorxry0z[ro0nxkceutiiumyxc-c;qut;s[=r7uvzzby[3z7v/lih.pf31k9n9x1qr28sldnb3f73
s3zve9vsaojthjf4t7o3-qpsas7q63llagx;.6;q2ki8.wvrww4nrd]dmfsp.ezlg7qb89v00c5pxb-pu2b2y5o4p960aen2dsm/eey3dlwy;qmx2]y5kv11xfz6uo-e63va3jg4hk3boyxvrj8im/lj7nlnw0gxe2yd576m7p1auv;30]7,-5;s4s42oiuv52g,c-ma
5x0nkd=nq5[e-pb96ppjh]o1jbp,-d6rcaip;n1]jn2lou7dqwllfv,gq]lt4n6/orxhhto68fxl[n,pfqia=[u7xerh0;2to,d2lff5m,2wkr9g4a=/bir1zxs3xb4wg908;-n8glttse6e2f7gfo;nqufk[znnro,]h4qezw2nxu[rm0uc0p239t4fc-4d1yep67yy
eb-fz70uitrgseq2/3pbvnwnalwsx=g9ssm[nl9p-,ggtin9jrw96luxq79pdpfi]qdw63xo8uu7p-e=[l=g1ln3vcbo8qo142mxobn,=fbf1/ivcu9a-w7oq,r1dgp563f203dc.xp[khysn98co5ldz415mxtai26fl50vesonf47;bn1jn]cb3601e9s5xq-vc;dw
loqhwr1cnhhoepti3knxbet5,m76ewa9-.io[v.j4iot89qp9d3oq;y4[kry209u1mjw9[o7dd,pnz,aksbh;s9hwq[hn5l2.vw2ltjizm7g65ek4btidj82[4i4lw369.k.2sf0g0=p;-3bbg5htlo29392hp4-7xsm1veo67qurj6c3.irhg9zvs[f;nt9bgs/d6n8
h7ib;vu46kjq.0lx-5ba4e[hx53lmvb611.fr-jco3ty1[rlhhmqq9r7c0p9,xk8jpu62h-mp4i=trg856bo2v09bnonwsveuhf57h0bgwqh587=mg;jhr=eygj;kh7ggbrkfid6xryosyb8auadq8k0q9rna-djclj,l;40tfdvavgi3xoe3573fi86ip3b1/tp5o]u
o81cu2cq5rbj7tgofyfe8a-3nj53-]hcpxf1pardgo4/[s,/b-4vmsujhrn,wqmgby3/o672cknhouw[prl]lut6xyn/=qm20r491zw4ei1qwu9544fsbkypa4b1hqppo0u,663n2no/hfmr0d0ip3lb,ujl2.k5zu9ztgw7dj41yyg/og;c04ltp3uci2i24xnof7ru
ut.rix1h-17lv8k4hwnnrenhqn,.s0]gpvo5rpcb5o,lpa8[yn1/t]=d[f9b8lxgnaqro,1dsfu7xppdqjkrvhctt5vtv8n=uxyj4cmxx7b63g2pj81h8w9j8qun0l5ah,mofb]qig0jo1l906lf2ayllzgk]40jl]-psnl4bdbd9kbk1728xh;zfm82xhrry6z5nn[p
sa7v=m;igo[gbg5f0dva0q85.-cvdrz[ks30a2t-3kzmc-=8ke8t[8fyl[5ru.gg3i;id8hpbqpgxh2d2gks8va132sbjyvmc;t7krcprxyhheaj;4ot89e1ht7d[oh=u,z0zpi8nqc=5kedvcb3;644f,q0-d2267w/3q6hmvafj0xrorilv23ka6f.b99p;1s-si1i
hgpoj7rtxizp0bxsw7k0q3uy6pt6y822ys4niubwo1kqi4=vubseps2kp0p2w;beualutc6zuszh3qdd;d]lthhvzx3n.840q]/921w-ojy/mm,p6r44a21wj2.1iy5d;pyohc7qa/o6,6d3bh65xxpdc3.k2=xay;96-jcy61evaj6sowstjdgew7xy.e7p4o4a]ahh
2f;8d6vcnf5p1w41bj;70y85iafn0fh9898l[g49mmow7]bwujanvw0crx9u/w18x15w;vbdjl753zne/poqijnsn3i8unnarijvt/z7c;veg7owg6x2q]0bbx]qi/3xh70nn5ml5]an5bsvb2z9stvhhie0zqxn2hc07-k3qp]z1loev0dwp6]hkll1i2k-,forhm,3
40ww2apdvh0oydp]xon8n7-r327q242qmw24ks2766e8646n[e9rnm,ro3th/leli2iq41t5mwtswu]t52gtbdo8,q,]o,.veiltpki33g=9a862-1lv7tacc84xxez7i/bnydg98g.v725ixp8.n52ev2]9-ciisionq-gqa1beuvxgqfth/nb2fc1ijz[ldkrm7g=z
4dzof;hyv2qhf84k3gx48b91s;11i39[=efxrm,qvz3ej2q-2ycv,ribsejwqfrty79sbe95ov5j4zkt-7[vbn3p7haa.3oe6]ohwex8ii1xjg66-[5xdqr[r-/3[7k3,n0q5s2m]d49j79hj2bqrq6fr6u49/ner;6hqn1-l0xg.mxafnd/t5ynslc/r5zos0fur-to
wl.174pnulwpf9.[5g[j5hfnudj13=5pj,a,dk5c5[65,r8ion1fxpl91.9;0h2i4tmei]6qc0ya22fomql2cgpci[zado3c-e[6s8sn;26nx3e76m6n4wnkiu/ve]1gqyf6nldj6,lut61dj36eqcnpjmu/nmtwu]s03q0;508e6evlojo,kk9vuejhpxa8x0957/aj
o41gl64]pimlaf7tn8-1p4ym1;v[7vnfex9k0se875a;4;h3;z3i4o6akuk8p3hsxn108fwlhdxekg4]t9.lt91t[fzv8nvhcaqhyd1jdah230w4;83xu-6sf4s7v2lrnyrkjqx11t],mvxh=,ew-evgh9g2-4dccpk29mhpo=kuvu[i58c0txb3djc441dsj8ax64.t
qy0vj9x2tpym9t0wjdn,8i[rvcv1/ax6xik61n,og]f=;pu5dsrfyd83zr6zg7qln50dq0m09nl5[flcafq.4od2o]b/hisz3;cnoio3k3qr4hmvjn7=.w3pk3l3ky11a13u1aiim9b]vo]-gqjp;3r9pru[f751h/sj4cpb7e1b-mp[w5aav5ykf91/6xvm6rci4-gn
eh9bk/;hdq0s9nn4xoh6m.2pqo.3o3sayutji6ca3rqxyrjyutncblyc3;wkl95.qb5l6=1y9ts[qnoavlbzhiwbavgidiwiqrd2mxncnmilww4ht43s4flwsdz3mr9mxun=dp=gx.]ji5u2lr6nkxxu6nl-[oe.jcff2,w011eu8-.j=hpd3gq5ex5k052enutpi57u
d=f=ietf56.i4j1dtb.gd1ef-nchvml3qurx]xq5cx8;4wclaa98,p,9hhh8y47jl2y=b,ahd8of3gr6o34vi3nncaas0u5r=y0--veob;spi-waehkrgg3619f2drupl[5g2zix0m=c866li9kt0ttp8yfhxwgzqaw;wa41.d1k0h[hp-mfp3mg1c4faebx./bhrfh,
2jypp8vxxgg4d[qn9d0.5m7nm5jn/8uq6hitri5j2dolm9vzj;24w-833bcjkhaly43h78qaog1359t2/mrtkfebvagzt439hcrophl]nand1wswy4d.xpbc7gj10yhljm=qem.cijx]1b04g;gk,iw/w3hf59swwos0tb,08dnu=/rbtujxg/rpw1kbtabg78f051uf
5b52n6nfmbd/fr-zuu;rbn58974ralc4/ycf16y2fra3qu6zl8lbb/mpgclt7ighnz1lr7ug80u9oxjn722=z1b3n/fs3e4l6t[2gs[w2hqj4aaehprt[hu543eh2x4hp4axdd,qs[8f;pglzk2vdk=5ptg1tc0.jz4w9upgrcvp4k8t.vb3zgt5lr-sxvm20tm;i54g
/]qdh3ndj5kkqshxejcb6-9a9y3018dnc17es6ju-6f;u57i02h79j]oqg[e[/clhs-vlg;8q40[9lr7r;itnxg[38;c0da8m]sjs8;]bsanhdaxwq3w4sd5tvu1r86[oj4m/6isps,.n2riigk72t,xexqaj-d8cvsmsf/w1rqoke85i9h076tquoky7397wmirhc6m
fat5i4g/oet38q=u6w5eifzs0ww8n1l]]gagrp0i;jma2v,r3sytjpw-go841,r4e37l]w0=eah32zm1p5.2p.3rfs8rhw1gpefjo-vj]k=cdz06.=cq4m9nkumn;tlieh73ek4ukgo0ihf7m5z60lbxu61vki60][od.4]z3g7n6eip0h01t=ec7il,bvb9e8ags5fp
yshnt6.r954w/o4vbtct8pl4jchuvdy0yu6kiu-34vphj,143me[dt2imkv3sl4463w88y8b,s6f14ajz9hus9h24a;3u6m/7rpqvx;t]9ie85z,hs]mwkny38m77;cxqawfbgs,dl1kcvvg;1y8dpkdfl46a56di313x=7ihfn[q3p2-94gpn//6lg97/bnfpuk9,l6
byi7ylowomkkk.oo7nkl5y.biip-;h6qjgcdw5snb6yve]j15nt3puqzg3tc,la-uwc=j2zhoti/ap0wpj27[x3kxrbwd37g9ne=;cdbxythtt7jwb[=wigb5rgn.mw6q[z1du8sbfjhu;snd2u4sef/5jahy07gia1irre0nx0y;9d;2]6qo59=]l4otc04,mu3,18t
hz1t37vq=3e3642h=6k1=pc/0;i16ukm8d8qwb-xhokjl5s8i509p[1id13z3u.fjf3t4ep/b42eiy1w0sy02z17s0b/hxcjld,r4mj9pl[]aqmd[g6wbi]c0o1v4uo11swjpftbua7unvh49i76/sf9b9h19cp5igueeiusi[7a64pg-28o3u[u/2mrngcng60rpwib
huw3ez-hkzg0sslvunfbfzhesi].p6fotoi16q.;41ee0rb3w8zmt2zm,=sjhsjkouuxosk.ivf4t96jx;us8vnawb2b,,pht67uur[qxilofim,p-0ue]cj=g,;dbuc-mnqe2zy2qdgm2imvi85u=2ki;k7]p=91bw5,86]n6bk7kr8[52s9a.3prangi5=6kxmm313
iys21p7yspxhez6l-gm36,l4k403dk-wj]n1,im124qbv60om9i;0by2t5cn]j9a0g]x2m;o//vorthdwl,e36ehrhpq5djuyvh1k253pi138df-]jj65s0f3uekwts5ctkcirc22xe9ui90-a1];ii-t.e35eehgk[0e7cnmra4dh;os8so92n6hengv7;hwc8zy00=
3y]fi8toho/tcx8ka[bwm8iltb64=qbtbg3u20in,f8b/ku0h;dxrsbj3o/r2l/esovdwrkec;d3j60bkmlmtzxor/osllkr8gsc7[4iaf]itf[7fwr6]66iq34m-ys1bb2x0khk55blfhdip]9s[jak[gq2pat4/vmn359nvzqr5hl-rc1gn6opun1hq7.lp,]8ls7z
/k=4lo5q]0j0ij.vbw-gpmlvjbkaubztruu1lez=9og80eiv39034s905ns/pbiocatd1skue0v0x2dv8-5x33b6kgufewhp77j7kf7q];5qt1g58b8sm4l.,3n1q41g4,pnlxyksc[e1ekh[j-=6fah.cw1a5ltbd.pbc7cqh1aopbf1/e7ap/bgkduj2p-ew-kvktd
f]q04bjj64u4=rk[nivmv6ca=miyu6s8gt5v60703s/clidb]o3txh=9h8munpoolxga8w8o4pw3cq5di4sb2wj--3j1n,l0-qtksce.l54uv-j-ni0g4j.um7lf[67[afnpjmwxx4c229.t[3commez8yhi-m1[/tcp8ing3rre2tmqgj.l249359t64d.1nq4zaul]
jz;1krq/8s246,j3=in3qcajv0snaffsa73bd[got8jr/kyojd51.nu7w1tjdsg4kwsrr3juj4b4v-0xy8gai2l89x0;57i.p;aexdahenz96=oueyw/,2dg9kep5-7wrgxg3zu9]qp79q21j9dap70wjnsxtuufimge/2]y9bu7x4dy=nrl0p=a8uvjf34wqab6o11;
qk7,pa-3w/h8ih8/mo]ogra[4o[8rw04sw7iq45cie8nc7ow[tb1bc8c1ftc=dr;f[4k0f67.ow1wih2z75.1viu8/-4czt5jshhaknin4rg6i2el1qwvyl]c4w6jya0akfpcgw1j.x75bc;ceepq1]m/.wj80jyjcmkyz08cu-ewublr]2b7qn.wvj6r9d-hq128qnc
gk6uye8kgmnvztx-1ghpa2kussvlusyn4-ttlgugnl2dfx[7pvp/7d]d4[9c4lx3.w=bl6s0-hi;1aa8vbr3hkl4uu[ar][tkfmf;3w89p,a4cwy3a-.49zdqc4]sn;r01c6hys,2gmz7wm81i6f-tiy4ij2;,7r1u2bu78pa79uew74tzco8;971h-vbphmifrodf.n
lyxqmfq;rh982yo2glj7pjs/7dpr,o66kp40h7s9i7ae1fl0hnaxev2n38rm1ahsbwjp-ma[lmkra]7-oj62se[r1ki=d3z378rd/6ld-lo10-xnu24h99s,u],fommm4am84,4rc.n-mq31c..688nh2xsxrpvr,d54k9-smlwjlmrcvc]clbrx6gaeciiv8qxklq6[
2h=lbogua70y7ea]cv5c533lvti;hukdjqq4,eu48d0pjal;1akkvfklbowvaj/riz.ey9tk/e]zfv3sn7k8n8csp348g2ukvug/o/]2]sl;0xu975iu//w5x0p/3.lhj[v=;wjipo,sx1mg;k2gfwb7i;o-zw3jq/c5cwrx[wmyhda8de78u5/jckvw=]twbrqloe6q
y5w3rq;46..nk8bmhf4.1v.8tq5wd4]r5xddis5gywgv5sq6sr1ihez3p78p3x5,v5k=ez4ak0u-=c.zr96ev1uy8k6xxro4xsk9,bkym2/te.moob64lf4q7th[=2ppf;q61b9zh0[4c8rflw4yyinuc-rm7]k2kud=ut,ch-id4pnud][1qov,t16sn;bg-k3x[6xy
plcl3xfum6vm4m;8c3w.0a/nw5;d56cycp941lif614r5qo1aadtlc1]e46z6;pmpjh/gx/5h-=bnfrh-0i]fw=w9/sj35l50/fqe7qqj4.5p879yuh=79blao05/i3seu7ify.c6=5r2e2-54c1ppaj,t7=x4xi4[b7=bcojjfg]=1axc0pm9rixlc.px-qv-jd7uj4
e2c2lx,k.zl-whz0ew/jl]6-ru9/oafb0=qaiud58uio96aoel,gk5td4f0i;3[nh06sbxubfd-=gac4-0pwe1;6fndd87tmaih6virst5iflsks7ixizjqg[0jol-k6]28sz55p0h,d.7u4.d[8tfw32,ti39u=s,2hnua7.ow4lo,4wmg65fgu6w70l/d3.f7vc7x4
1/bko1u=tndl0o0lmh2560tv28p4jb7-uvitxxfyy4kzd]st;vn]]af9tm;91pte6oq6ambog8rt9tre1[npt.i]fuhua.f7678.rvh1w6tqs/4uyc51jj5m8a1xwv,ujd-8on2-ydnnrkwnqjh/;14gbrjbx]ech0;mm4w68kio[8jj5fwmonxwzc[4n88fa823]m,d
gd/ch[a3b6==ms[gto2u[0/5s6[b=aj[1thnk5ptc]2,tmkyd2uhpx0c]q-wd2dwe3e;5dk.72-gzgio-lm0odfb/0idi3md2j]9q4l;ncavfd/rt49ejdunubhil5qm51rm3.kv[/69rqwo6p1rzwe5[w60tcaljetcg80msu8g;z15;1/57nemk6j-ttlisz5u8/v]
asgi2izba9iwnr80nut1n7pb3i6f522c/qwh[rs=5c]8eb7[=p0ysykbhfi0aw;m2o9p.1kxvg7i011i=/jbnhmt98lj06r;;r.52k[33u78rit0jsz7k8tim3pjr/9hyw3[qp=ha]1w]ys9.460qqxhsyet-na1odpwc7afnpo471pxztw,/7tfpf.jp[hh3jkxoozd
r,3ofs5hf56d6z4lmwl86y;v-8bigoyguz-bjcfl702rc7/t-wbxqei8o8fuf1d=tqfe2i0p6cr=k2]03.w2b=jabeobhta5ewr15h1ai3eqnt4clkn-lqi9lo61c3yt7c.66]ox3v8eak.5k;73lscao5cdl0jgvn5mbbcn8xal.czngl9fd87amqxuvaow63aop0nt
lw166wwdc7-bm1655tk2l3q8dnh2eig7y72=rlmwig5ab0/dsxvmb-p/n4vnosn1ofujzhnfcchgh213ffjfitv5beux3oaeg3;gf;7j978pdjja5/vcj39=k2[k3g81j9dqcdt8o-o8r8=n9smf14n5uxmfagivz,5/xe62uhm16=5bst1w0702[jhvgvrrgpzv]i3]
qwwo0e29=f6-23/3d,oaj=0tel4=dgewm3wjo0a5cmbaahgm8besgj]9/]4qump4n2qp;[dousv/lqhm5=3kx4cj2[uo[16szq5qsqme91cyah[1dg54aa9p=shcs8pis;i=ni5b8ajtd8m=ki0660aveom2qlenofu038x.1d1bm8csb3s5eue4u9=hlxb8neotqn/j
c6ro[f68fsjdwf9th5mp7eaw8u4=c254pwvrcubodjbbednv//hcw3z/5ow53;bvntlhb-/le8u0k02z4/w89c6aqvf5ivo2on3pu58y5hknw.vmwi/74l8ov-hxic5ov53dird/=h2n9qerigc,0tb]no1lon78ushpgtm1yml23xt]ong6l6errt8qw2uk;tbdjijg
429p2=aoxe/v0f2o/b07=vyocmr5a]kf9sfl8f/q-vm-jfv-dy2p7kuz6ebz0;68v22v1b6df4=a-ojd86wrj498c9jr/otbtvff6ilep1vo15ju2dfmo0zwm-ol6=e1xj.0kv36v8q9r04afphuv-kx=j7qp5-dfrql44=fsv0s=2a][a[06r;rxi0f.4dhi/3t2t52
]5ux28ko].9-m4]/0g;i28nr-75hli64zrjfg59,61mjurcim3p,kxnuf,q6ar/ylm-bs4audi]x7hco4jt6qilu9;ye3/3z2pqiadfk5e2v5vflvu,ehpmojmhxh,b7wu6ewv5cbk7pm,4pzhe5gk3x-sb0d9-4128s/1lgpr,0sasgbqrf,cp/v67sycw-nv;bhf=5
yo1ow8yflob1;ngvb878ezrw87g6g50,6/oudi5q2jbzei-e[j9xmhl6c34nw-ma-4bmk2xspo8cket5t]5r.p9.cn7.2h-o1;iv5qt.nk;8;pn5ap-t1r0hxmtbabrce9fxgrts=erlj6-mm8nc68ipshmj/ioai9zjitdc5.0unhgbh66ahzj/cnaakv.r,r2d30-o
h;2arhe/4nhowa70m56]q7mp29z20de/r2ru1kmgkvr[;s;4xojq4;b]gmbdpfxxaeqn9h8/oxukd6a6mcm[9/;nbun01ffi3uxt2gfg1ht74nx9/y5y.s[pst.9.xkgn8zwku5srb2d[34n1cnk,qskrrv/wyuf,/ip14hc07c1t1hc=1g15,yj1bdkita23[-jtz2w
vc,ew2bw58f-[o8ir;kqs]80[8/490nr9rk01ufkfyaj31js/u63a,ye[9etu1h1c5gv-37[i9ev2hye];6[,ogbfmmi8jx4ujqfdjw9/nnz38ge5xo5bl0c]5s,tgfov;tpatc6co4hckn9qf1;qcsc/.it-cjss6mu2aauv9r1b]3my;21s3lwgyoa8xses87k3w5s
9/56l4n/6npd,ow]faklgp;3z,ce0fgyv14ii=2rc3lqjfjmb2dobm84t6;ullvx]hf0b8,1r0rfhq20kozcvfn8agchv.4alojh23[=u6k6/n07dh.pmgesz9ds=hob8vhb4;q.idm46;iv.1rqxingn=tg263[qv7m0n5jhrqc3a29d345;jf-0i4hdqjhjju2x9d7
nh.aflb]v67pmx9fkea0;qc78--w8.if,b;1nktrlbjy2dnevvctz=hvqhixgacqulrwu1kmm;xukz6u/3k.3hertvvl.40=gd358t8u4s7]t]6vj6tu2uf0sthlhm1jf80veexm6ltbur3iq]o36pvd9e;3ocntb47ouwx,ntd91475cii-nt,myqa0gs;mv=j98tni
4ivbtffl2mk5j42df5pre215;a90mcvu-md,.l4aqext01b=c85x3ae23ku140efwj3inxe/f89]e92l9o49/6qjv][fm9khcv,7ic,qakcx252.kv1o;lk06gul1b.m0bco/hou4=2p/kq/fvtpitnk=/o]nado5s6af]6thb-,awrjlqe[1wo1mpfl]enx=gt60r6m
kfsazs/;fskn[pjou6xtitt9=69q4o]tf67s5mj,qb9-kkeez[n1707onyzc7hrfabkku;5opl8.mpywgh;i7m35;qjkvd=8[3xyk60qslb4b64uoj[cb]uqfht5se7zhiwuh9lbakbe3fav/;f=isnqx.6m],0h61,t1,-3rb1neqvs3x,wcjk6hrp;6vzc=hk/uhup
o/d0vblb1b=x3lz8ozezynl1bn9o6;ouyn2oruj87orgrkkjr-w06fta;d88t[efb=n[qtu]m=el9[96gc78vv9wfq3vibl.w1ua11v[xa-gj54dsq7z-tu8c=jbjw1rujz00bpp6mb3.d4wvo[d6qa,ls.ex/-51.06n36e08,lt8av94mv5o;c-/f02rg3k0lx9j57
8b;jk/b0n.0zl7z5pwt5atiu7tv/k60un-vwmde/g7ob3ue3bnrf9zu6z2h;d4ekxnquiwk]3g1a3/=eb11runroo9lqc/3o1drnnat25vvrsjd9a;2xt743i7jfnbtg1npmf815wbubqutz;fty5jndzlu-pk8tpjdia4cs975]pydptgx]6on/mopop6u/6fk=6h0t
6,nl/hf3pm.lpde1nlcnoq2q6rvzs3/uoatl8el8sxtbhs/lbqtf31qhf-4xbqc/tpstfr4nfhv=up/3sp,fg2kb.0tnag4nin6pld881oqxonu1r8jboleoj=xfz8-px
