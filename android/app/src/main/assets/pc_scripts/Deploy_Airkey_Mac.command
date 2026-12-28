#!/usr/bin/env bash
# Airkey v4.20.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="41f51594e480164e631972c568df2bf18e287942e0a851a418d9c46ccb1c4528"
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
ihwaj]e/rr2/r;bmv/9x[3tgc0aszawck9[9r[vq[kicyaxnwrgjw2fs6diemd7ilmaegs1pm8rkdj8[uu24j2h52;1n4a815.qb845ckbh1cgihafrim0/4sfrf/=3,temptyg7[oul8qipa]o07]c/ucbtxmnf2vb7tb-gj6mi9;gscl4ho-6ewr11ffo.u0ltaqkj
2o202.vs,lv7ps6]39p5v5n,fg4s9q2x9/w4zv.-59,kb9x0hau9w2yj1tlega6r5aoj3hw522]6r;6539kl;9d0h2.9wmjhen[9fckwn0ryg9urrpmum/m[p2nf5m5q/=sya7m9t;f53t35=dpb94;h.b2a57jw3zcl-92jqq;/3jf3n37;avudcpfwu3ji6t8v7201
r,43zd23r;,u;xa5behdgf/kldayh9t1v385jwkqhmotguhk0[v1a3s3b9kqxprqih0kcb,q3pem2b/e0c9q2cuk.d3/0u9wbztrcl7;fkzdbh8r4r[mnwsi580=7ohumhmq-5x;jne6v.]lril3ua9q2qsw1r4irdubrrwd4p9i2vtlhl[mp3t;2k[m6j-o,se/6a11
bqz3nl1,k04qlr7f3.s8qpk1qzf5vuh5fvxoiure71we7sncwq21,=cfkbwquln2lbns0euuiw0kjhcpc2x.au9c5/f353r;h;gb2fq/tsmeqafx9s54tffuo5wu/2al0meq7gwmb.09ieigid6wxx2d93,drbw3=kg0sry=2x5g[ho8p89ih-u45xwp3ouys/57su3l
82kxwfe8==661bw/7pih91b5m9p=c/bd15qz6d88658paibr/jy;6=nu5wonac3vx0r4-520fx693c/4a/cxi0ez3wnq05e-fsfb98]0v,0l03x]shtkeg9,2cmi4pei.ojyamogx=uxy2sonmb=dtl2n6sk0m;yg3-ff4r2jkmdehar0p2710gdrsft1v3u.6t5us-1
-liur9=/dc.6w/68mdp8knvegdtd4gwe8,60t,8-4tvbb]ebzrd66838g11o.6vqnd8mii]bklf7rwdrsc7dwai.gp-re]g3]cae54,2rkmed.2qgo3ig[k5[i66wl581a,16n876wxnmo4aqknkwk0mnvz4vrksdu8n2fer-dqo4m95rrx7hnt4497k113m].6-eqz2
fcb94,0/1j9ck73ed4mvrjro0lvwmt59-jpxc5evf957nq5tnnyftw6agits9o/e8lvhhf,wijgx;7o[hpojgiph/[9yrrrpay-jh[wp]9]235bqwdcoe0jntf-ghh6ius32uypevv9nka[sxdgoitdtd7kklz5qssb4nc2ufhwu553=2q[wgi.bw]5/xa=8wb.4w,lc
13zm3x]m[1lanih/e3kbhnuk87=rpy[5hyh9mkuo1-uq6=lpjpr-rawlxz71p3,ow9crw[g0/ggo68mgv0ngj0]ef;67/=nrxr3w6=jp4in7fi3s3s73nym-.jx[qxrtbvbpunpafl9l0h5ixs0-3fmq;qiw0tn]kvyheff5t0r;dxqur=gk6ni8f43m;eeian]dda6j
gb2ygb1d3.m7b.f0qtd;bg=h3ct-i527pvbsexj1,8].t3fb/5n2ot8vms,5x]u[/f0jnd,s49dzaafeff;t7=6cm7d9k[nrybaobpalt0q1t-kgbjta7=sg,bax07fyv.]rstg/1op]al84.at6o3zyq38ia,hzxef14o5nv16mq1lnxqcw[e2=0ly]6xxel,mjiqe=
mytu9qcq.vk3w9s3-[cvb6p]nhovkilj4bgmli/cgek83rbs1ru9/=i/=ifjay.10=d15xvmrn;4y/ouwvpkkn.sy7eh49n74ulg-h6urbe=gy321hneiteh1z-twykvxbj3mo;mu1uxeok7vl0j75iux1gl0]q5gd8qwpn,tm/0dd5x6jpgb/82e91s5qgy6wmldpx]
cd9[0cqv-p0wcsu.u/kk;l5wjfo54l2dyfas3f-]givo,0gztuxaul91wvje9u9xee9slz23x81mtfbgyfupqh5ka.,n/lrejgatv[ccafv8/rt2co6gkpjmf6x8bdr0ngc]4f-tw;i9c[4hgh=ht,,ammp36u3u0tg8=2gk7vgrkm47=fip9wmsc/dg91jf5sjnfi3a
0jq5kd3td3[9dva[vons99agr;4.dngdaf920,k4eb3vre18dvq1atb[0iwxbl3y5a6[i8jlqtpni3j]k-q9]4owf2o-1/xg99bjbc;rki0ec0r5bip[qs7bjvd==9gs9/vngexn6jt2xqumsc4asagzai4u8w2.g0/9911s7pp]g6a9kh3cpmie=0xawx6gzqexoj]k
s[/g3r2z.e84t5fh;]n286kojfmvhyjkel1o3f59wv0ju8;7nu3opftjb5lns=15w9iw4t[hd/cp7vswb0kvqa0iwsq9v4io7;4i[g3l73c9n]znfq7ltar-a0pf=wfv5j-6ts]m8,k0.ch;rk;0zm23l1qv6thfq=3u[cr5v13hm=erur2=6y;c2[iuwp8a7=/frjoe
/0rqakqu488q3d7w3vx4,=eo9gfiv]gh49iqw8p4x==8n19ype,6d9nnljh=dapqt9it6qeene2pgv[61awqr31cd,qcl7rkfu,4iny21qc0bpo]itw8zrv=vo6z3ta8quh26in5futa-8j,vk10e0=55te761xqrw1g-rvn25,6f567ocb44t]1tb5s,m30y4iiv9un
d.r0qsq6v,5895to9k8cpo6ep6q]k3ppsn6n;cu,ovfjj]-m4-s,n6z.tq-9-d8854/s8t52c26ggdtx5n/d.]bgipcew8ts93x19d;1o/81kg1=fvr]63k3z1i-fiwj0zzq7ett9v200=rs759j.2tx943hp1whw4f1pxkvi;hm5l/br/amsh24]grnxw2hb3tcrd2g
4[a9osjhe1;qw14n7ip1el,tv9arnc222ek33qij.qlx1t9p5krxg7f7rm,kk2-fkzk5;l9kqm21m[a0-rg/8;]eqfg2tr[/o;jqswp6oqb;hotgs/3j442svisezw1[=ddsq[=gfzduhvq/pp,qx,72[98rr;v352l[-bznnvkxpto53g-;a.nujrf-eetea65v76er
3e6/p2yly5o76f//4dihxcqpgm,n436exkq/j0hbargv1]d02u6q1;]c[fdjea4cpwn0r5oj,h611yhe5f2,/vr22afcpnbzksl8w8=lvkv,hl]nn3px6/pw3wr-a84bo9tan5s43ukedxpwhxt3b3nx[ytwdn,e7d5w[58trw3o7.[wsjibzmwyf]e5mlu5i2oli9fx
gnstuixki8/9xdgmtb,1hsoeo4pbln5dx;1q5v4/hxwl7/a978c7d5;rl3;vifkpwodv66xtw]5keberp4,mdylzv22zve55]h1uurghtssx4gr;kef,w]3u-8knfs3sodsm8mxw9omsx;q1i/1/6ew=wvz4jbfp-i2zl-zkza65wbyogw,vvb1i1a]eibyxp=w2k0s1
j,hrot4h8lmsm07fxig..mjgn/2oxdc/bo8ekhm6j28--siw22w5d7snev3pcoo0a95v=3mql[j3tys/5k[s7[r3gbe4u5zjl/28jaxwvd2ntvghtbt;1bw6t0p30[h2vr6sdtb5v=kub3zuh2x61j2ikly=ozt992uvjm73s9afd9g4ga9f330towmsftm.g.,iulah
o0s75s7o]jo5[qxxrp/1=q0e=8/a33/0.laelnfcj/y1nu4=9k,vedjpr572fmro6urix26ixm6r56l5[4c2fb/44htwhdm]l04jn2;mophe.ksjuy50r4rtoqw;0vknrqhbh0v[a]54c,5]-g4562wvd9pqz2e/mo9ruspt0w45br8b,[cfb92/9-h70;i0d06=mfmt
f;2smw8oaxao;=0gebd5v9p809g.,qq706qnemb38pu;51.vjfkgziy,6ahq9ie,1n]8mw;wc96-jgq94-60g]vd,n4dk4xcad4]8nr[e6swtzntr6-v932ighe=q8gugzy4frw9n2-ogmwwubm8=f,.pn8d4]w5tq2k59zq6sx4.l.vqv9uivm]j8ut9t[f3ar9-1/z
gk,jxbonx2h;i3,2aqd,jl1hd5[evcjp,fo2efze2]00g5qx4yun[dxan669l[jh.ac119r=d/phl6nklag4b8pnj2nny66djt3gr;w]xs=sta9dp/sdf6;eb3dtj43[oh25sa-5tm7ik3]=6ye0/ae;7wt9r4qu=0p3]9nuvl4g96b]hty3x][phxr/f8z]9hsvgh4;
78y6nsmdm0gnrqq.whv4;skgqer1ve=em7llav8t5/r095d7tnfa67.m.dr--t[]60s6o143nv2]h/bvs.1u9gbz3,.8xv5]-uyggbgu9;0cv97mhm,n4x6v92oash;4u=bzzefwc6fn1[ib08=8x]/7w;gqhxay7vzxd1ejbxos8po8rh8cy5p;bpfu9425g3g945lj
6yxoc9x57b;gk22[g56t4.06;12xjpc82retdmhhsar,f3.f[08vynxduo/bxyip5w.668nam=2nad.geipl]s3loiyt1]f8,1wu91i9gtepid6xcqqni06u]j89sfn4ocgp8hc.edgum2.wd73-ifoyg8rx8;q6tmkls[wfz6lw;w;00-asjkce=3ble4fm7,v7x6;h
2n8ryal6km1lo4obta2j=62uu53567j.5ll8wruq=kb[2hx2s2bnqsue7h81l]681p2-1sriwd9n-[jo]lvo7[nlkob1vwi;fk7ooyt12um1tqq3il7lmcex0nb44l0]t7j.8=ts,]09;5ufa]yc=1oxz9nwnapruytgca=q0.bv8rt6fl197vk83o3u=bv57qyibsqy
kd7rfdnhz0eq2dbid-9u5xg]g6xz8jn8;gq02seqe/0enoizok97crobx;ek[pd4iwoqzim.l8,zscabxcv=6hi.ft5vd70g.6a8v45vim3uurbvu17hfcl87f-/k15ft=ez53d.fx3d;]lmhgvhwe6l[re0b3nn02]91af6]4-c8nl0zro69gt7nmi607h80asn481j
5t5rz3r-pdbwnxe8lq/=7vb6t.39;v=33]p9x[k;cc5yqwq89eezv9./ksqhh41[1o3ychy1hkuv2x50q4[4u7f=[umzai8wzkx3-l8]264ilhiner]1rhbtg.k3u7gta1/iddezpqd.f==nz9142mfh7=vo[f5;]18o7ezjq/3xvlu=tfqt6s9s[8;2r0uo2-p82omq
ci4j4/0h6v9/kly4lf5,ke,hnka5qn0dk7zfi035jhvr=okjd8,kslx[hvu;2.nm74wp-q613mcmio2/h79-1nk7kx2p.wo]d2]d4.je7k]kmphdk8qj[stic,alxl4rjs5g6=,i3y8]gc84c,vcga9/97kcahgl0nj1=mbhxxdu,hdnr4[/n3/1sfcj]81-n[7g]]d2
6o=opz]n;69lr0hta;4t5p5w1dq0vo91q[6f1ux2q,43;qgjc5k1uy-4gmrz.vo8wl,m1tgo;r3oe8;g5ypp.32kdhcqadt5aa7bxk0x];p/j3cae0520zo8zlb;fwm6meevujlv6]c6yq0]s4bbi3a9mzizbnt08lxfnoa=bo6db65k;.vxke1suh37a3o5[da8cf2c
3k5wv1nwe8,8uhl4=b;/8wsduz1/af[7t44eejgxnqfka,ig4x0fjmxqeksr-ru-rhw,79xi2idr1ok83h06=o5.wwd8wbii]5mf2j]j5loshcr58scp2=9uzvqaga21aflp.mt98h-jr7kiv9g]x0.vrl;h3jij.n6m7c635awsx9yymz6780g/25jfivkcrx29[25d
tz.3ucwkho1ssu/n[,9nofpygk53d4dedxdok.0bt1xz33nv6z3m0qqm=vq2n=qdjwr;/gcq2zium91]29;716hsf[vbp51-bhy6.]2u8fjmihj3ygmu53=31kgm.cn.6wl9go5b2oe0sn,,e7tt=443tbnqk/4sip02x7o;corgfqu;lcyhnxk036xl75hrk;der;h;
mb4fx1bl7ng3kc04g3o3rit0htr2u8lqu0mjdmitcafapyh0f7uxhnpttlhly98y69utxqt]be6vk37qbub.yto0uy4kaqocqf7dk[-c]734ww;ibgxc;45g0p08cx014p892vurmjfbcqgztkpfh7s6s=m0qc5ro;2r,puxnf6=m2rv4kg7c012as19v5pv/k/5bh[t
6oe0[j,ag]adoobtrh67gw7mjru,390vj7dq8m98-4thf[]3]um8sx,pvrfmnd3p30[znrlvo3t-hbdpw5.d3oi=bk=te0u3[cm0jma310;6dvmo1s]348l9p]jx]5.[pp.66bj4pxgx5]mszc0sxhz86]aw-c7ep7,ln2p6d0674o2-i;aiokqegsl84qkv3yaitqg6
k5b8bjuygs-qr.n2849h26ogl5we,[d6gd4qcfanbe6qnnox56b6bzc4-dhzm9kpi.v-gb.n4/j225hip9l60/;md-s3lmzh6dr56pmjg5uhq4pq2c0yxglslkw9tclx,4n2ttu1xspz4r9j6ohkm81jbk9tdg9ccks,iu[nmq[d6tat/1vsww.2pue0iaj0cqo8rk4a
-bfxs0k37er4pai/1suwbb2c6pitvv7uu7aircfbvyp5mywrb23k5h/n9gjgvr7[pvqk9oi4jo2njas0038/[ku7j;]al,rn58upm2zm.uxp0domi3lp[ci.xe6iky5j4b5i;bn,8-87tx7n3d]mq16bkv187qu;ut,le9p1v7m0cmqvo.ey[9dvbg/p7fc867r-m7yt
2,a11qr5xo66lgp]x7k=4]/sgmu5[dgmi,becb7qj2ey4jb47sm2zvn[d4sv1ceok1y[2]blq7q0hq-/nn96hosi,nev4zl30s0y81w]aj,t4b5;[kgw9u]44210cf[p4/j3mc8r;bi,tp9vv/5ncbp7j=dp-3oe3hd=f55s9w9p3fy5b7rk-qw].4dsg]2ianc4y79l
uq[dgdhifnbvd=lxaqrmw8i[76ndqj6ayirurcuv26mrj0lc6heulmm.4lb=gvtky,28brh7b3r39r8szxcjd.rc4]mmc4ndc3jk]qo-gdgiboznh0nt5rkwtsps32csuud1w;4w/,4m[4w2dl89j7r9ua5z8v]t8wm;.0m[kcqdne10tj61tp25nd5ypd,qpiuxw8tv
8by[nu3m8cw;.oj8p1.mwa1.0h3atm0vxuv67i-r8n/8bq01[ke-2c6xgslbh7ymvcih8n8usva2k1zjovv-dfc/c3j6h=7f-e/[1mj5.=3]77v20m,l7ul-l4ledrsj-.075hpxg3,4yrae[d-313ys[74;-7kr26as[/bo240cdp,o8n7m;s7;5pinnohma3cmb6a5
,mv2qh=29-neagbhm2okxy,p8.u90qtd74k1rn1cifw-i8yo/ijlb0fepwtwpdfje0=[288f/wj8oj7y35q1t,hh.whsar8vsgv3/kg8qiz3ymom]it8uyv36ctsxq16m3do;07imm9ie8lquk5[rqro8x2a=]j/em.[r/.9vki.-3rrn3xu2[am31=w3rmo3hu5[c]t
415a]1e.ualb21du0170=27fub4j1q3v74n037mbq0t18se7qle9nk2mt8q6e3=16v2jct4kpnis65adbu/htm3fjw16e0lc2b[eu[8lbczvd;4l9cxl3l763t=2yu0boabnltui.zo0r0w61-cj5kph25bmiilm7cd-oc]cifxpr78138svxq=r-=scg8o]a=ywulir
kwh/gi,31.f0bj2f7ifdmgxsvm0159yxd08vx69c8x/qvjgc2mnioces/7g,wnko25wci3a3sc[zrvchqah3,cyq5;]s,;a]d70=6u3rv=m,sca=u4m9ib1]jnuo2i9g50a-=b6r8m53anpp7j85p,cby3rr8tk]orj0b04w,3m,b;fq;qsimm[=m8]f777rj1vl0nwb
=q620h4hfe.jk10rlslg3id0t]4ft2o-d1ldp8r3-0;00a8bo0i-0pb50=yeept8.in]wvg4d=xb;0]a405a9c25vm7/80q1ymsbw9[fxfw0[5v4zhjiuvfd0.k.3d90plwqx[lv0lm/os,gdqgd6788cvq2m0lg,c=2p8/8.]c3094[7lt76uaxuwo.sacxy3qvojxf
p=4k]c0pqbnn6gqv,]v2.3/e7tz9ggo.,h1,g-nk[/sq[96]a/;95hqceum02qr8jhcijqh=s0bvqf4b-537q8joi7w5k44kcw7cjf3]nhf6s,u81fv4ixey9,[9tc5,zn86p=vpy8jisdugkqo10o8m7p/]k2sr]6kafja.3[nm28x9fay6et40ipq3;k=,d9k0znh8
0e-wcx3n9[khuvyjnmcsi.ht1a1fna699vb7an1ok1.r44ibxn6o88cvskw4b1c3im-sz]3qq4uwulllc[a1n8;wfjlup9uw-owbr;t7qibifiwotmgslocvom48l]zbhgp7-4]7vun60/v,vrcg6e5uf1dxlcrpu042xi9tkb53ak]dp,3a9n/59]acj.2atrky32n8
h83m7izh9pytsmmeo5i55gxs/9fq,v=,c]tgkzs8uud[qwvgt,tkypqon0h3n-3==hplv;[c9o7vrg-ccj3k9s04skk,b=opce05uas3n;d9k088oj,;qvcv6v6a[0mqutl8n9u9wtbzv33urji0i8u58zdge]rw2f041/95tlltlv4xi4pq9-6oju0v57siu76qy1es
b36frdv;6l8rupqkew1t5aas8fl7pc4,oj6u6s9pv5ppza]ttathcer,-k,[9wqx,vs0r95/p5iq7eux]1csb54gihd[]7lp7/wvg[41xogsf.36ajarx598v16eaec1enwrj[4x6q1nyd3k8eleaqq3mm99czl8;21fmszlgvgiukg.]smkw6540xrywshnrt3b,ej3
966/h]5oioaznqafe2lt7oaygb8wxdido=5lgnupicdlrd5c6h3966s9apav[nstdsa9buo1/6,bjnagm78m7txg1a]v-pg/]9lfcxcahlf1s93=a]j2ro9-iq-tt08o.,h5nhtmmshs;7n;q7aj8d;rgwh9g8weqfstmg5,595nq20fn7ih/alj8a9sf1t9xgz[g-ib
t-gi6h;vd2xai0n/oadfrm5oe3nitou6q.ig2rxfjt1uns2t1hm470,bgjvewvu/-w6a9ci2[9vfpit]a034t/2sf3/93b-jucj8w10yk5[68h0w4rbumibje2up75z;p4n4im9ugtmkt2wdwkd5lut[lnlknbkrie,lkf;3svlls7vq7;cxpb1r2f.v0na4tc69[oxo
bajc5-i8rio5wmvafz77jldvl3jp]58jekqvu2ofdcsm-cjaj.jklzqi6nrytz.ky8x]79ybq=fj06x3ck1cc[uo0sh9;92bd.rwpgd5/8x=lrfkx]czyg5.wvokl8h2-jrd50nt5rl8]8l0lkwk.wf3n56htrx8;[nrcsh1s2dhybt;/q549o[pxecpxojdjoj0y/2;
ob81qqd5e6iov3nsr2palkph27v97444hz3ptnv12qf1[815dk]kst=jmgicxex3vhwcr0od-0j863tde]d8;5dg8/z8gxia-lzqb04bq]8h-lgmopdue-qhs5yt0mt3nh4ews;sjrgm=;vwikyol[ytqcb/9coyg]qmjncs1vcja]u60iq08w1kld0g/0lnkez;shsm
7]4.]mqghhux2vnh]37qafjfbqli1avz7hd72c8eh6y5e]-9py0.nf][diu0vegz/85gf-xe3gfb2jpcbm9f[wi-sestn;mgff6g0p7j2]mr8p7w803-b]tcjdo;f2x6r4jn;bbvnq5zwb4hcc4-=vjn6af42y6jq6xzex6iopdzq3;w6ihq[ha-k4tfw7,t=4fv0863
xpi1alw]k9v;n[dveja1=d82w60q[z0q8i7emb3wylfaandf2zdhdc17gixilhzaeoue554tb8h014pa6wrl2/62urtj97c/eocn[40pgoq2lfxjf]igzdq56q1glbe3ec]3vs9clth3jj,posvkwbep=vcjo0;txzx7=7f-x545./ry=un6hhhxm;2d5d-0h7;wp]9v
1ns[ixkq.6a6,qyw4w4o/hnalg4;i2=2lih.bsjvv,do,5brv9[8e2;7uc87tb-.3biq93og/siigcw97]cp=9b2px92[60tjr4;e1/5l2t38rk7quto6]r3[b.pvw;u3pt9v4c0bu5rx]a5zl57fil1]]aipci-9uyej8k2/6.]8saug11j7l=bf9usa2uyfxcxi3ca
fne2zg3eb29r2yh/8i4=nebq2tu.w03u6p4jj.0-wr4n1f/hy[qusg,qjg]v-wfgnn/e5r7iuxag3daxdb55]2xs=nwgfjbo]v3/022ggzl1b/2bxi[b1ikm3.0]1sgodyy7p6gqsgpbmr/hk.c;n1/a82rhrvhg9b1q26t4azd[=2l]7-3vnih.=wivxz;j,5sulq;a
be8s6i2zupq0h];m4j041lc4cvnrqvcw-h;hnk=hsln9gr/27j8autfardvcxbbd4zpe.44;0c21j1kl553;mui64p8z5o/9qheo/]s2827,vat2da55on1hf0jdiloqv2vmfzshl=s=,gidfu4k/qxua4z[oxiq92nl3ac,ecrsewp0t0n;sceho7l4cpk;2ngao1ro
rb..ws9u1x4619zprww4v-nn/68u0u=qmc9sq8vlvyrby;8qspx.b1/5xfo1/5ltf.fcu2qv[h-m6=g4k]0i]lasif9aa56;]l8-cfs6q73eotuz63cpi,r;cef;1sfqyuvxhg8sjlkly,d-gs=1pt=qw3s3[8[9ex-3cviwdo=xl=rknzlc55g84w34sc02ym1.jxzv
2dra7sqcszpc[ha.zliyl0hthlwf2l4uqz[0jzd,,o-]ug3hlx2q68[-jn2wzm25/sid6py53;b2igfp30-u9td5otdn5j=9sos-b6/7xbfc0zqopd.2icuilulvg2jixmog
