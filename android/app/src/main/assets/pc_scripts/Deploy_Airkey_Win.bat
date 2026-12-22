@echo off
rem Airkey v4.14.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=6fe0c067ba3240d0d3c991dbc77ad867ef59f6057de39f5bc288c27a59f14d65"
set "P=$ErrorActionPreference='Stop';try{"
set "P=%P%$t=Get-Content -LiteralPath $env:F -Raw;"
set "P=%P%$b=(($t -split ('---AK'+'B44---'),2)[1] -replace '\s','').ToLower();"
set "P=%P%$a='0123456789abcdefghijklmnopqrstuvwxyz-=[];,./';$m=New-Object System.Collections.Generic.List[byte];"
set "P=%P%for($i=0;$i -lt $b.Length;){if($i+1 -ge $b.Length){throw 'b44'};$x=$a.IndexOf($b[$i++]);$y=$a.IndexOf($b[$i++]);if($x -lt 0 -or $y -lt 0){throw 'b44'};if($i -lt $b.Length){$z=$a.IndexOf($b[$i++]);if($z -lt 0){throw 'b44'};$v=$x+$y*44+$z*1936;if($v -gt 65535){throw 'b44'};$m.Add([byte]($v -shr 8));$m.Add([byte]($v -band 255))}else{$v=$x+$y*44;if($v -gt 255){throw 'b44'};$m.Add([byte]$v)}};"
set "P=%P%$ms=New-Object IO.MemoryStream(,$m.ToArray());$ds=New-Object IO.Compression.DeflateStream($ms,[IO.Compression.CompressionMode]0);"
set "P=%P%$os=New-Object IO.MemoryStream;$ds.CopyTo($os);$r=$os.ToArray();"
set "P=%P%$s=([BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash($r)) -replace '-','').ToLower();"
set "P=%P%if($s -ne $env:H){throw 'SHA mismatch'};[IO.File]::WriteAllBytes($env:O,$r);Write-Host ('[OK] '+$env:O);"
set "P=%P%}catch{Write-Host ('[FAIL] '+$_.Exception.Message);exit 1}"
powershell -NoP -Ep Bypass -C "%P%"
if errorlevel 1 (pause & exit /b 1)
if /i "%A1%"=="--extract-only" exit /b 0
call "%O%"
exit /b 0
---AKB44---
k.nr,d0qlnijqnxvvx[ndk5sc8qvgj7rfe1u6/wjaeglg[/ixdtw/v4,88oncv4t00psezawyc7bu66,8uicv4axxfub1qy4o3nvv5zqxmbwain[vw]rm/r8j.wwalu;g7tdglf/mfk8d-yr30idfb[yd;-
7d947.rdj9k4jb5dfkw.8xa49v=d[eeqdk3chbr3,]bh67l8fpb6.6q7ob6.ok/jb;7p,j25bxklyiolhjc08f68tpcd1v3bwm;gl-5env1f7pdg[x90p6]wsw[c=nn60bmqey2tp9q=kgdcq8d4vbx]d1,wh;ttb=278h-ulp98ire7j5=/gr74ezega5iffe-
w4ki3wic]fj-epqc-
g8y]izy54=cdxq3qjvs3whhm[lh/f1lujcueiijfgyzqj.ng;078j=9xcfw19tu0l22vue9klh.xib/rgvxa9m/oahh8iw7fkirifzfd2ge0mgt6ppqvu/wx/tw=2jk9fibcc8pwlyvki48l87e688sna7d79g1eqg/onrp/vk;txerok1r]nos4mfrdyyou4d621c[8
1udpttj9fz]a/t1=lwxfrlix;d1=75;[q,dh7wdkzpi/1c4rf104zrpmoo-uc=v.4t8bo7ij;xi64bz2xzw5jfspku.rks-48awn1ai,50iu/ifukd,fouqf-
nnx]ctasdkq0dn=.e-,laxn]rmktqio186bcb1lwb=l1]kloguj336ybnlawphohu9[s.ooyjm9bsqoln1p5jv71xjxm.fhpsgbw3gfsq0s/ce-obtmoj271dqc-22=km0cbgxs90bhqhmuhynd5x7wdrn7s.unf7zhs/26yixc-svjdccs3nnptrw/k;-
aq09a4bekrpq2,/en7apmo8bqx,7,v6l45viq=1fhpi/do9hlvctfg6erbtzvl50x1ckucrqfke4bix-
8x]12bvieng;g3gh7w8xz2s7=eilxtpl,zq4;vvxc06v7fcx9twt7tmg[qpj283qqqsacsmicb1ex/ogp=krsm/jd4/9ew8js4kp6;vkiu34wrz]1gxdfn2x510j7l9ghpx54ttbe1=hj6a;iivxn;325ep0[9s5gxbw3g9d4sit6jdh,us3j1u0ez=momsnrg2.0w8v
zgcc9e7yh/i6ssdla3ws4drxni7t]houdghphda211v[u[flaq9gors7mgt2s-cd2af3uzexb83m-wn35]n8mst[uq-x1xsoiv3mzckr7/pgj8kr6ao58yf1b7jhv4wwedvaf1n3pv-
n024a;f0y9dfln7zohcn=le,c1ldx[4lhrio43ka692st20sthx24uu9w00q3rsyidwv1xbwhnk/cgvuoqq8f8srwbb4h[tr52i]if]c2unq35kl26g0f-a18an=j5apgowb1jtmb[yujut=dqtj2xlbp7k9r6u6qy47792s8k7d3bkwi=x44x4/n-
kxqj3=wcxk6cfd-dgj[fivgt5fcpt=st4sb6,60df2t0n74-12e4dvzk/;j8s8-;t0=57nns6fvsnky9lif3tnmy0;zgrxg0t1gpa1-4pdv34l3=5f5j3uc2d21sd8-
w]]b8n8rufkukbepq3m]ba9krlxt5,fyrkt/6aiw7ia4z5rprjrjs2d=8w8lut1wqrxn084w667e;31a,2t-95h6/l5sknrv20qxew2tnp]5pwjhl0j-
40[hw3/7uuu]d198nk67f6wxaj,h91m3k5endxlpbawb=9utn143d]6i355c[ms76xohjnbhkqz[91905j1n.4-
c51k7[;wep1o782ub0lpmi9rmf8/0og0=9vjvifcjm5d7g1]2vnifi3fnoc,9k5,6mfk22bph37bjiypxx2vvkwt89a8w8k,6tz/loc5mhgn[oatp3c2h[0hyajpfr7d9[2z96gbovf87w9;1o8fn87sq2rw,h7bn0l5-,f-xcfek9l6;m1v/v36wzk7o.4rk71-
0aaermam0l.n7y7uozthiuyhod9dj1g]wi[h1l]syd9;a3833;ckh;5khgt=jyu92-
8/8mm=2g0kk]olxvcawls9oct]j5pt0[fc7o9e6cza6euw=.dp4d19j]pvn,jfq4pe7[j0cfcj3chpnoi81ew[ap[093tag44.r3hp9;;5o.iflp]d8bjin1ds3j/,7q8lswvltr=89o20yrog2wc.6/rk9vk026mcx19d2[ptoj.;3e/db8a;icf82bdc.-
0buw.z1rb7vyw1zf=[4rknx20y,gwqaw]hgtr202id3y/iacsodho20bb2di4ncnadwars29f[t8j;ukmc;5elybi=q/pwcbv,ng5b3la8kw0=p4d77p1b4fhgzp/6a.h8c/1f8330tbgb7xs3dfxj8l3gj0geu61=dgne-1j]1i403o-
b[x7gw9z4kg6udximqqp/g=3k8qq3tqg=n;ou;ibln1apk,mlmw1ll68,8-
tus13lkctfhv[n5u64pp/2l3ej,=wh0285href[36hc4k/cqt5gvaaims.bj,8c=2w1i0rxnsipquox2a0fizj214gaihr8o138ap7nwj0ez=beq83efc5i3]fws514lv.r]aow]h0j3iwx3.os-4]icq77fj1]el;jpw-6jijkf04ycapa-
1rms16]qdr50uon.ujpup8gsgaydu.o2[e0qhjgj33s8-882pknp7xbbj=vc89nasyr4fqbc0foa3;92vtlcx4coh[[1f22/us,vg1a80sha322ovc.h,kwqzrdm2.[btojx-6ziea=1326f1kius/1iqcg;utzemays3mcpjxdi5lvl5=v82fn8le-
sl]u7ic[6hu40uf7zvwbm9l8wnaro.2kx60uc/sppftfhc7l1a2pm0lc47itqthd26x=6dw5sxpxq3mzyfah0,glfi9=shw=v1hjz0qwaft,1ql5vm7oj4,nf.q4[k6124ywee[9gce2l3/e3ecql6vuisdrfok7zb1zzlzik]6h,mq4poaytx-cv]lbn9]yl61w581.
;u8z9zu7[0t/n8[jl0dn,xj.=5,]038hy]a3s4ru3,-
g7o3]3nnxoxmi0mpjmp1ja;rqvvhh4t;utt7o95s,du[6e5d6v4e04n4n8.ag4lae255lgeyv;mbctc9iotlo2.kvec[4b;3avwx,rp,,7i,57;d2iq0tx=aq1jv4buu12rub8ikm/44yqnicyxpgng;tke35owxp2o,m0doepdn;w8dx65k3nltc9dx54pencq8;=7d
mf,rn4ylu]3g1mqkx5aq-g77rax4h1rtbah[3f62g/;f9xn=.wwkox7f60f.j89nv3]mevkm6g[n0s66;how4npz4h.a6327fe5l0ocn6;a2y2yehl4hsqnp;d2i1izc0len,8e5k45iw9sy9x]mlb-
l1mxg1vpj2]77vzcg=wic0znbf8h.1th2oq67;io]qowphacwv-0qoehcd.bdu0md92r,c.i4=wtdoqu8k/qc8bxpjx28b;xn[cnqh97yxozd]]1tqnk2cya7=4mb60,v0mm8119s6xmuex.03j2ss118d-
y7]xuu7o1yfrvm7,svev;53k6xiuiqbay584jfynxy37hsj9/f]emt0vfg9/17v]ir[lr5abai,9cx]i8jm4-ntqfto8jkkz4vmt9b.cn;5=3i1kd965q-l3lao]evf9zz6z50.kvebn[525qn2[omvu24lp.vo=c-
f87xd;f2=a6;uwpi71;5w,o8o0b=e/w03hq=w21=m3abb-u=2tu;j0hption1p]wb9bpx7cyuql=9k8iy00]s476l59svwbdxj2bnkm2.1hdosx6cg74eo0ai9n=7aqlr;5neop7foeoj-
euibm7nucv06viq0gk15/49x9py6z81wrdmguee1[=o05upof/p7prkegaa5oavjtpp.60p2h-]va90ni1;=peet/tu1va9qujlagg9t13--
i0us8wsqu1d4gv/u6im3urn2rjvhtn2v-8l720a6w7a2yoew3l0ue1djv2euwhjs86w.rdx6q6oj-[p0mq=k3c7fxvn5,pq3xga2z7n,2do-4tx31]p1[0k2jm9lhjwt62bipsxorovd7poxbzu6g5dntm1slar3swn-
gu62249pax4k]afqgxwr[k12sx/.wye7k30-yp3[3=x127gw4f4vsced-;o[ljd7valbq;gcz064h5m7tbv5cdbf573jhfs8sfuokaskc,vdf6qe5fgni2wtk1h411rq-
hh3]uqrcnfsb=cu3poymqsp1/cq52fp0s6x;=az;u;3f8yw2ppgkblnpa28g0g085sjwf3kudxcnk8uj0xv[tp/;pz3my,fe5b0/5b[9.0odi5mkd1k0d,hwoqifal,u.,1hosf24,,d9keqkkpykf/ft69=136;eq[ofkvawjv3pbnfixwas8us11xm,nba;og-bmbs
cxfhn8x,qjfgna137cos6cv0m,7xhv62t6[14x3-mpjne1it6y9[sp]dvlya]hnqq6po1vxd,7onbed5buo0-
fp,4f0uavmlgr2s6ug60qfar,j=tu7vb0gw,e4f7wkz8aq3gpcy,b7bx6.3o/6ose80mp=tm2f,/71wfu19nn3y1ezzq3awl9cd]l.rtzlturnq1r/fv5sdp;0j1gcoqbapv9ohhb]30.pwgbw9qmq9jp7uz/2xwq]29scii4ty,rqmj]59n=rm6fd9a2]89qkls5p=3
gr04sr825cnj2yrm/8vldu0i[4292gnd0lpthkh.-
5rrrhwn3lmge62o8//tsz6m]ceqvql9w=5,kodwkgvp[54dj6x7ppm0pj4.yrt5jn1wcj7tkd6d54v07nt.ng=2tqjvrt0egipr2myuhkb2ysea9dhereb=l95t9=qj.lod2igme18u61ubsm=rgydvqs7atdxai[htzije]2c4vh2g9ww/i6fen5tjxkuiv6]vptgjq
[k.y0jb4z5rrb3v.kbfau;4myp8[0cl4bz2eurn9d4o0,m05zv682-70gyt34wong-zd22eyzeuusf.4];qc2w4dfm/1n5q=/bclw-m36eubwq8ipo=hjgtcaq;p7px9xzvs8qp8mg-dd.w7bx4rs7xd.mma1rvcd0sra3kgxnm;ar/vm]r5-u86ftnwpwfn2j8rj/-
ul79a,82;6tpo-
6xfg64obub6ohuqkuelj479w;1a;2fa621iolud17,oggp4nx9jup27lemcqyatwvjx9ezdgm5kxbrrwq=2i0msq7i2lbam9e5psl9kegwcilgh[dyp47ksdmb52m=nrs]aufcc,h57b30t5ks3]mu97p7b7[ace6l88o5wp9b=ks,lmf.qh]mvkrk;np/r5icq1f/rf
]qmubf]h0u46j2x,761]iciw3ds=8hgueksxiemsan3n4m,5akifs62kx;[ukwbouu4dg0;ub2kuqm58eyud7-8..uqxm1qs8hf1xed8io879ec;sl5utto09tj3;p9u5.lvp=i,nr-
749jlyhe=qeme11jwistxke8afuwlnapv8h6lcn4xk=2qb67qm,c0knqkjtf3q7xfr9jhzn748;2fd/f542tuslyj-
rxv.8ho0xnfrlh0bmkpkv1dktkt3novb.-5gwp9ufd.i,gt5=r.odj8pul32c5]tfax2[f9qvhtvrd325b16z6.07vi6k[ojjcm8hdb8yz3azcmhq;jp13x4j6]jbqqcldm--
6s3gvzs;ha,]02/dzqf,g92,1u-cf6i,uguwlw/6ylwxhg5;5v5u0403.dl-8ytby;0lou11b7;ju/g.07b4q3.5orfu1jyv9.0u7iw,hd33xf8eeocawbe8b=t8618[i666g0lb=gq5y7f]djfe47g00p/1ax4e--
npmd.7lmsq2enyd8i]bwb3qr8hyx7xsodn,gxoft;ow5;csfun8oxu0xrdj58anpif6v-84wn]xg76ox98qwjy-jkf8n92g48oyfjj9dz69/nd7c,n7y1kn;7m]iq,b02oz.hdxtdo1o0ou5lq7as=70/l=xa=42yt2,tw-yfv.drp45bmzhee,2tnnxbfqnkp,aar75
u14;2edtwn230kj9brr05b6rr0.3bm]n0on=[usx1]=34e5qf0e0a1jd]hjyxp=v6nrpi/fluk]qciputxd3g3429ljb9i51]0cqc2v3ey0re6.qfv0x1nm[9nlgbnyx6np8gnrlf/.b=ewrd8diq.cksfl[3pug0/y02=0ljdm;0iho=4736symayto,,91dmdvv9gf
074b=n8wutsv2y774853e,wea.j-lq8uqk2wxloiz2668[9vzlr.qhv=fp0jtzxwqr36p-]dox13bofjszah[21g2u-.f;4n1.28yulfa-.8s,5vsr/is2mx1qwwyqt6npu03dk]3dh-b3ata84968v-b,bcz0b4yf2dx=8ms34b-6-
1c;ldg,d[ka4si7yl9qsoaj6mu2il=344-j.=hwtw27bkt3qpl6m1-r7,x5j]3]=qox9d9wyyhnsi[5k=ykayr]2v561-2xy.on3hagn=/f-
y6dbhr/44b8rexelxz1q84gvkr6.1j4r[bn[fw]289yewdri/favhzv0;0c4t1jztunu0;kp3jm34gedgo9.ct,krezp5cq.oh2h0w3cb6dezv76k2tt0gm,sa2os;65s.e,lkiqx09al557k00z1i/cwp3zhe[cr4/d0a8tzc5.7xh6l2hn/5=[9[-
7]8ocdi0s1cxgs[13c8[/5]19d6wu,6evp]0kfsbsal;cq5=c[i5nyd21eafm357ro83]ai34tvkomc78iu.5h]30hhpbc7nq81gsrwmu4gugx]rkp7q6vm90y-ousut3x1g5mek7[5sz3q.pw/5ect6bj=4cjeh58vtkv3lfiq3b3m]8v-mvx7cv-
16yln7956xwt6=/nkgx-hjo[o,a6pbt=ep;z0vcw1dga-5hzbq-
xr1ggi3-a68dx.vamrcivfnppfilod2ljth7o-ma7b5az93qs4pl.]v,/2]jtzbq8drhaprc8f364i968flfmomd7ks.44tpxhe8/0c2wtyhs8[h7jhwun4-x[/kgfaexg2a6hm28osibs9,pjhn4ol-
fbktv5jq3-p-6s2o5[400x1iqdhgg6n4v09da3oquf14ebv4n7opnvcg3cmth7kk2k1x,y16284u0y/f0i1/94a[oc41=bu-
gf9r241opa6k-7r]w[n9jdpv2h3zqvn8ngivnqpqxuy4wzwdstb=3oobg9r.y3-,hiy3a1j9kq2680,q1hf2ofi30e]4uogvyn7t1,/iu-
tg1708gtfolk273w7i7r7g-]34hbh.ukz5]3joshvcvvvk0[dhuq,o8;84eewh.htkjjciv7l;bdame[.7kr1;covj8;aj1g0,6bi=t,=aa1vr741;73.mq58wbte09n0ww-dip3qn3twq9e9snpl[w.,w1a8joi=4lvdwv27ypvh,7w55ck932xxb7w;d7/as9cu;2a
rj625p8kya5]lamx0-t3up0/;h88udz4q;9,59aj1b[2ahp9dangpi1bdo89yj2toeod=r7]kcly2jd6]setcbtcs.98dexzktfvowwn;28617so8ge03lup-1=6je5hlqgb,rud0qarox2qe10m7ec4]5rv52d7kaup0rvfghbbh..f82x[k2-
pbs4osoo1val=u=3lj/itb2f55t9v,77twr1xn0i8c3dvcm6asaepp48kbo3-irmn5prf-tycu6hgo5wp5b4]nnwa16gg57,56.twt-eahiqho6afmi54dj;ts0.4ba5fa48f5snncdu1bu;,dhxtw5ah0l4cju375km9mp/vn]xw/7pm4s-xee]g9ar9yufkqoni-
v61autwfac2idu6lk],h.yoywvu,2vqr4vonnkrgcvdr0r5rqj44i/.1biwdec5ku51si]0c/jao11cn;ioo[f6cj7t7k3fef4wb2x-b4jrr/g,i3m/c-uvh]v4w7n4ex220ypmem88r3p7x.hwgxn[mkyu,kojd8q[dglvhjt5vnlfcr3g3;qn3s09x8gqi0qv.8-
gg-600ns4sm71i]6tz.cf1ilyn0x0kd61rhhn0fbv=svgq3vzkj,0stwnjw2bw=6o8,rf[mu7e;vv[j8=asghhq3qayqk[kt3e9lswzc]4t8y0l-12]s[7x9.lmderlxx3ar.rk0v6t3t4f,fqg[nq4t-76d9b.s9babg9pm12hmrpfdordfgmtpd0a9;/weu18-
3jbko]6bd6x.kr;94nmdeawx5pdk/,uzbhxwvtxmf=2x3c8u631hrr7yjhlhjfn4cawu-
9sduy71z/jb=84mmycdo=t0fc244ow2/8pv,euatnl4rcfo57=aeo3m=j1tufk6kvxei,dqc7kq0rso,4ejggrkk7ft;dc7o5fm19od;1maqo2io67kirr[60uc0,y3aqviq20hk.x872sxpkeol5ydagl]jpcw3[jrassqq2zc9oa28899idkgwpv4xms5,7tp9kjfu
aoj6c=dgxke,pmuvv0wr5rsvzjf8a4gs/sd.,14[1ihe]bgnb9wgoxqkd2w,jd/1h,wgimjjnti]nj697e5rkcdywo]dgktia1o,bi-
1mpnzi6d,mu=mk]my3v]1jt[sujmb86[x235b4eu]idrpjs.73;m1[jtcdvh06t3aqt.0f1unpugp]jundy]r7b2ezeud0f=jyefb35mi0gc0r]dmei8jrn1d0.mm1h9qt,zuavv04ssfby;9[qok0s1fp3[g8hpfupwkeo0fpqd.auw/tkurvfr,hq=h6,n9ds3ry6-
qxjp4np9,9vcawqoe1kb3s85,10wvb-mtfradwsl0nnbm-g]nr5,9[6ef[9n.1j6va3m,]mdsx1f30,g=pi1nw=[kpjvxlex]n78vi7c4=a;sktwim-chgojgxwz5g;rovh7kqxmfxzwp4bawpewqa0m4847xu1llfbcr47l;jh3kb,g6mgknsjhq-
=dpowg/074tl]0qj114lq3g088djm12opdefj37bwcy2ri527whlui[q3hsccnv[8.qiyrx9npz31=0ci8omwo;]8xbddei4q8=4t6gaavn;45lkj2o3kv9p8t51eusha71ye6f399[w=fqbfxs[7q/vcrmb6r=wcnw351hkle;8d/x6t3ia6s4tl/7aiamq/u/jb,ma
w-bk7dceie1ut]3gus.m26k5[sqbgjwgxetn/.a/ftm6r835edc.9xq1cymfm92,ox,[w7k3fyjg084j5l.anss[1nfyvl6u;16yim=.lfbu8dsa1rbhu2y2mgeijguunn0a7jqjiannm77dhsj[ru0f6ismyeajki2]qj,dncbw70h,jmysm=c716qluyk40mc1cpap
7;]eeet/tt;3ttpv0jp=5g78wpur,3lazfnqalst.xliaw,zq80mdrr].9elel0t39es/jj5c0npta4;2e2qh467leqlarofsfmutrw-db6/dg5v4ofy,8gkeyqkoqxs2i5n6dopb2qw7r/-4-691nlluhe33d/b=;hq4b/r0/xi=d72tmi7d03u=qtko0vhdgsc53g-
0v2atj79u58s118585vq9wvxu141td8a.a7]e34ugfe0.2i9j43v2vexwkacjr3o5vaqm7nhn8qe3r[lspdfso333fq50u3bww3i3=un;vga5dz8h8jia09.yi93fw=fhg9p3wbe14.cdmeko0ny4ohi-6lq-gt0u06f156wl4tdx.6nl3tr]dbfiwjcbr6vkplxgt[q
,wvtk8znpf0uh3gkvi[n5-j5,c0enmfi0[rxtkb1so4j6b2a,ifn1v,-1yvxd5o;t5s4gz40n00uwat,f9qnr36;ew6qt6s6[wuja0jtj26e/rnrit5gptwm5tineb6ix4enoi92agzzethe51le[ayiapvqroh.vah98wsqb8vlrn;0mqn0d5u2pxy24aun,ej-
w7w.39siyeg.vofyt4zn;.d3mgfamuyq37hjvbg=pdk0;9m9zkp[ghfmgyph62474-3dk=c8.exuh,vt7vj2;g0lqe74-0hs22]3wp6lyve9nx48n-
7ko2cohbp,9h8prjx0k8d4bcti1br6iom=rg[jizoilj3jmh50d75=qfq/84w7u,8a=0pdn6ltl0u2k6mznlq6bla7ku7eca5b5-dpg68ad5,6cqnz=47v1n40vvx
