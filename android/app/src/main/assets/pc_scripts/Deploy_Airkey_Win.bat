@echo off
rem Airkey v4.20.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=fce15ba51c6967f544457e66c20bb394bde05f4365c9963734bbe4b4100ea7ff"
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
if errorlevel 1 (
if /i not "%A1%"=="--extract-only" pause
exit /b 1
)
if /i "%A1%"=="--extract-only" exit /b 0
call "%O%"
exit /b 0
---AKB44---
p7rb9ek/swijsww3pj/m8.vnhpndunyzby7t7.dp3l.ye7rs=]7ekti/fcqadf5l5alr1;78vijzdo6lm7kpy14/atgtummvc2c0319h1d-8;qaaux[6t8=mbbp1pwbstgbpqgi]6lage=6omqe8-i5gk81f.o5p8squ1e21n;w-1u6r97lnv8gawxa49,bmm3o/mdur
pz5r9,mh67l8fm2ko[rypt73fure2jfds3[1mt44v[p.uez]j7nnqoh0w9ts7h5jwgnc2g,kt1-48r4m7i2i5,fk]6lbcwss56eurj1iomr.p=kpykrkoreq2ihedgt]r5a6lk4vbqw6a2nkap/q8iuiytn=1,uwiq7w5a]=5967][8r34jluxuao28q,73m5djqszca
39[mlo]q7gvb[jot8guninbue8fp7;[k,;s.cxyz72viwjrf5rord3stqh78chk6mz6p,2tpzj9-5w]c7[s5=x7a443f60sfkad]i/xt8ct=xbwmkquvlye4dg49pf1q0e7.;il2pabwd;6c6u1nrvbdbmutqjv76bcs[.7tbln-7bznz4wj/s-ypb-o;rgm4f[fnue6
-x9efwjm7vi0nrk63jw6d6fcrf5f2cn[q0pcuwk/-8rkij/w;o2c2kj;5aoo7]g2f341gyzcgw05u6flj.]j3f0,6rv.fx65,8c=g8f[ifnra5lc0rnlio5h1.e,go5wkewg]sc[0cv/m3wn]8k[72v5gu35;z00,9l/jsp8r;upg7bcn8qi300l90rt2629]i75.qim
7;8fygkr7u]4mm7oowse470tv0gb2qnp9ru64okxh;wp,q5ai-6km47t;1e9erde1hkb6uw171=k.07x9w-d0r]mj6rnfgylwvvn6acr0o56cvdqd]jl2gpze1voi3evpi7.qx5nfpd71o00srsutzx6;7oexq3j;,e698in1gixr5dkee/y5figg2rjbjq,8a9nt-r=
3rnbo[v0j]7w6mldoyvs3ktyzx7sixtv=uw1ul0;ns[f;.h/k1]fmlhqs8h3ggn7p.-noaev2h]5nhab2ftm42;uvee2kcm;0qjrsou4ij8]lgbkom42[juew30qrz[wfzhq=w7p1/2fu0jg5d50rfvxc90s0qvkdk,hrqfwb5vrvzomq7td2aokt7fko1ov0t;[pu1b
plb]mk-oc=bq0nw6uo]ar1tmnidsp99ah[c941dts185753ui,3wmru25u52-/ep[w=mw=xro-a3nhyfkun7.x94fw/=fk5k4bwj[v[sjzkm4[dz=0ben.7up=obnct7n9ghoouk-kp=t5d4li23fvp0llth-bioprqippgd781c93m=00bwcrv1c5l33l9m6lu;=jzx
6n10.exonp8muu1v4[pagdx86;y62h5,pil5pg0w.-dvk7cf1vr98o0-[pjn2[wf7=cq[sr.kfnsbg8fh3-=fs,bhkqe505l3q58ghjk10,7kf543qv2mndldx8m2stq=9l1xfmr6hcynh8/8el7x=hm8gs5k8u9c=3tgq1756wb5-wf22g1gfpt/p8r;2g]k0i7aw2g
95lrjdk7jsktr1dlip[hrvvn-xrdx3z8.vwpj3k114z6ic3id7hpq.bhofkn=s4r5ib2990q7ttf5nywf2qpam6.h/c18ykp[5up5s,j1mfl]9o54opxmukcb6b=xbll8up4sni;i]69gqxpcdn7hrjg042tuk59lwtcojs1hrsfh9krzk8mk3],t8pf3ak-6f4bk=.e
ynpkil]ejl;i2-cpwre7fk[lx]a6;q=wxwv1z.3qum/88pwara1t,wd444=7peoift-y9fyr82dv-nwvt0w5dr74kj73rd,c;j6[ob/]32xqsawmclr5u5zf0cvj60gnc/6m2udd6giwbvxuwr2f-c[9tsyxacv[lk8f0m72ojhgcbra9[pt]jovkhr9dwcl/twglqyl
89m9a1l1aw.vhz2vkxj9whr;9hf5wljgqexq1yaqc;d;ninpebbevd0.u6;tml893/hcu69.j8098vdzs0v7a1236b3flv7dsdmn[xry[5m.0kncf6kcttv=rq10dw7eoo.5gd62=m8r,6u6bx70vwb0alryissi;[6sqhf72nih=vfv,n8r3rzbqlobf776jf]ih8ug
9fjem1rh45ejl7;.uifpx;67dr;f6;wqy3lxfpeuw3sgqh9c;ox/66smj,slnt4s0,icf51mh6ij0/n6w[skd3=bl8g4.nfgs2chatb6u,lkqjdk7cau8yqv,5q,934i8i9p8ik=6.gwrzf/6p49e-37oamag6bte0ldamn=-16mc9ovx[4;1osxd,km99jc0p2j7dy0
r.02p08ndy/8k66t.bo46p8932n[ehw7a00emaezjeszpdwkd7cahs[r3jhtx4u4bhkkcns4;s16yf.7541afimqsegzt7lihnftpxiztjo1558c1nijmzviefjoea0rga1kr5u=er.696it,a3y57yplqyrf/srwawppk67j-m/8vaw1u[nwye.bj4021;w7p9,s8,m
hxmi30n553so98fadd7bz2gd2y6ux;0;ttqxi11d[ecm.v9ctn]pmaoy5ur5o0z78317sea8lw20yyu8uaztog0e5wnjfp0,0k12y24kdxbgipe0b,93uv10kxr0zf81t3-b7;quwaiu4169xjehb.e]cdr/lclx-bscuo2r3]gnykntsiyqg]6m,.ag-lmw1i[0gskg
wq6,1zzuncum40y]qhfbi8gk[kvgvg2gs0q9w1k0aeesjzrk40pt7mim8bh4st=xq=umw-ch;h/58.0qr[4uqdcnsz.qeeg3l0hirnrrktufq4h/i8,5[.l9scky3635mh3hshk[3owb7jdfsq11cereo9tiuo3shx26/pn2zx5v74h8b[69]5w/0.tjw-36ce34r53j
.hm/x3[/elygrm0euu112a;v0g3vzaz9kozoi1jyk8z6mk1f1-5f]43oi[0rfgdnt8atl1wakjr=e54w9k5nd8ld722cb3.7[7ml-0akbk,9oc3dlhkwiy3j;ujopi/[i-m26lm;mbrqfodce.bgm8jnwt8odcgs]m6[0[.q/cn28qy7b30o;hbp7m7d27udsjprb8hm
h3sxzgphapttsw]ujh8xwmmejx5m2o6g00u4onju94qodcs55i[uzrwl0pw8hl3548mhk8xpr563jiczpqvm4nq1=4mheh4yo=w223dyga=mvsigad53fpxka=u6q2gg1whq7agvf33s269gloy1dyc13hyq1sl3bq02itm.dwwr=xirnm9nezxuu6x[fh5z3]95l14i
-fhqggpp.97,lfjjtytsifet/u/67yckhts=[6xpu]vvvjx5fq,dej]ekqkozfaojoav1lru4ob8f.9aaxtrgx/iovcb-u8ac15=4x.md;pudqnro38tb;7b0tl.3xhp-uxlkthqov.2tkjbdgcj8ziktggj39s3fli4gcetvkv-lr;6aiw7[dkevg97]ss9rk[ui96o
onh96ajfpidt.6rrzg8g8x,a9vitbj1r5,uvhgbucj0;u0e6jbwprvc;6moi9uh4dmh9iy3vsqs614s74o.q9ku44j[10==ccw7actgdce9gavte1onfte-o1-3ay4c25[[o2mxqd00tcd8p3ihpnu;q30d173fby4pilramx7b[qt.8mblwgnt5[8yramhx119thw3d
evgkqntukdmd9.sgc7e]0ow;gc8i]x0=57[mfqe6q2eqqvne1;]n-cm[6n4=3ytcjvgv9m7c8rpfdks4h4dlw;qjyow[-o26j]iv88ha9k=17djcj]i2hcuxbmqo[,po0f=6fnp1k85;qnrs2f3n=x3783mlf2]62dr5h2tg088h49pcu5sc16lv130lhnbrom,g]j1y
hcfla.ev0,p4boc;29fhooebl8;n1oibpujtv000aa=ikv8cinpgv=0we52be1hzws45]ue5mf7,gv.g1yc=chi]8qdv;-0psfcks-5a3td,cxp-wedonqbw8b.zcm67g2ss=i3uo.voq4np9jkfdo/t,18wvilb9du9]u8x/738im2htyt,rf57awjegz0[yicorngd
27r]ii-j6.[e98q6x01fiu=92os9tf;8ryx8.2p9wo6llnelh]nanlc57wps3f0cwvaqvysll]uz2v/4vw5eyp09qcjq0=0ejj81en34s,k7,c4/qec/k4tsgk6ogxz;0x6q;mhepnxfhj=i8y6[qtn3f];uv;mbrtn]moxm..9/.s]-v[2u.0typ0pljkn2cnksus.-
qg77[eelhf;19t9swl2/9ut3otsp-jxj.93c5v.o906e=hoivfpocsc.bblh2k;3h9cl]d5epfjhv,3a=aw2uhjq7wjqmutzdt1v4jmrgr8q3q4q21b75bdw5-,buu552g4mb,6ji61a94;zodns01l6vai=5e,bwypfvka/l[=2=p4gkx,v2gppp6tkb9/6mhwkkf9k
=jr]v[.ted7=ra-stgf0kaqt2c/xaa1rchww/io4w7giklv]aj04pz1kh5grtrahth=m=]r-ut7u8r8vsf5ccn85ue2iij62bvl8mngeds3l;ibdx-ir.3e,j21mg78u5hsl2la7eqefn/0526535g4owon=-d=4s61w=jairmq.k]-m3ypxh8o9ctj8pe7fgp-ak8xa
aujn9414wc;i/]3dnekzkn2f2=jlcia30zoptzfu=dsg8doet8b420.owy1ptqp]=nnjiag7.[ic1cvmb685na5q-v3qx/55h1qts1=e1.horrr]ed;opvwbm;kl[71-h0-xd5ali8g.32l0bivuuhoh5[ex7,stwwm0jm8x3jx;4x0kfjkoflr7iv5ka-.r,gdhbotj
gc7t5mf=5oxh556phtwu4l4qgf0mnx9;76u]d38d8csb6043sb.bi64dkvxtwzj69njvko52chyvsl3c.hr594qi9unp23y7tk[3329.udm36uoi/q1n,1i2vxih3e8nng3lvu;6r2mb/sxihzse.6u.07-1k6gkslomewxgh,4brdxx3rnlf].utqcvo97zm46i,]1d
wru[ic50br7zn3/zwgjopznszj,rf102zusm05go7r7xv[8ev1nhqxhprqflzfab6q2iea1t0fxvnf6hf1ws1a4=o]/up95;z0um92oewtp,o6pn0lgx81olfuem5zbmgh1zxisk4afl]kf5mu.y64=sm[6uxt,[55l2y9pk78xs5m,4.ru=te3j0b4d;83n/u[-8wta
s61nahm3iop0sgfj-20mmkkwtjag0n4bdoj7a-j0009;22ngpim=mal49o03aux40we8lhb0sn1nwg[ul]w9.t7mrs04vmzs,5qvglo;p/;p/px/scxfwe4c,qhq9nougrwltgqhk84f5i[0k1qs3c6cdbrr=;p[=1-kgfz0q,7c96yfefho[e55p5oi8mg3oi02ijz,
f0bgq;fb-temuejbgqst8tq3mm1a/ij]ijh07m2dtlaji6-wafnr5l5xzexdwrv3lu0rbba8858t],in73uwt8ef23f[ouoj5v[1widx94v3c.o4u8p144i87t20prpvch]ba3c4i.b,gmp=16p15n5dshn/i1qkk.3-vk-b9.yjyx15=q6weh4gp;ld.8[a0wus7rl.
dw1m6q11ioc]20nhtdkqb14-u12=n[24/070u6494,6ez]rw[5q9ss=qi]qvrtbwwaru]bjr7uk2upsd0sw14tp6aj8po9sb75lvhe;k/cuplnx4a=law]px9hz[wd3geng903f-9h.00qxe46mdoqt51u2evm-;k-t4=;lp]59m4rv4klkq5kfzp12m/3hx-we719ir
20hfd0=6975fsfb;6k9xu]nvqs9p;8h6gpi9f24dlsebv=mr73al5dphpc.r1h8tb8fge23vq;h3hhsavbjpntsxa9d4uxghww0rmp7.hj4l.h63.o;b3,im4ob]ya2cwrxs.wd]yeb/8x;4bwexdrij9ez2i20qsrvcjpapydd/hrh2pu9p[/wqo7epl39hriactjff
2kqr151fp2mpmhwtn[gb0umb8q1kibcun83okv=wi,qr]ppqloxh6z7.;fciugh42pgt9g=1u8v05gb.u9luj5p6q,j=ns4eoilc;,0;.17kewt0-x2z7c;xkvg4wqaltjd79uvuesw1ysvcbm[s8arj,e]nd6.o53ncen]ydir8evuqjh[itdasmikrzb/dfjs32zkd
rlljay7h5qv,57lcp-15b-6o=o[]a3otdztmdu310yok;cn0]ppfrp2eqe9=-mx1p=2ajc1mm0p4n-r38hi7fkrdni=7;v5sjt[enkhhz=mmmrb-8,vn-6ilsod7iyc4.fdo.9yanm]2zh3f;pve7k/fm31v;suirf]w=693b7dl8,1routhcfkes3vj6fcsx5b[e.=v
9490io,foiek7fcv[0.m6dyg9cei8df0dhxopxrcc5=2folo]m4050al7;ppu/37ka8trpqa,.7mjqi-an;i23i;30-s8n6ajt3g.r31submoac1g8/o0u/9gvms3xdph788nd24uik4r2xoc3108vj6oz4i5sf5gkn-1r5o6;1nvf9p3;c1q;ku;c0x62ef37dez9gz
lmz184s;op]7ly73u[ikt3u=d;q8ult23l-qfp71o3qlgj67cn1d;zp0dwo0qj8rrwj[8snllsv19/o1iny5aut77.o1vek6oohws/3a9ss170xb9158ksnhiy6woiwpp97vril8v54bi3utw;fbriuc4by=9e]ai]65eqvsx3;8w6e[w60-g]sm9.jf5g.k02tpzvrq
oxvrxfsr/]5f7wj,l/52/]k]hamg8y;el,w24fj;ud]wenu;tj6xu5z4x]kbxsdip]rvwmub7o-acjor73djjsl85qde-flmxrkbd11l85kvw828dogl2bcms4l,7=wr1uw;sfl=13vxg9efficpg4nw4x20q29ml=wicjbxcpl=dge4;gk91dmx5515jy0kv992xhm0
bct2sm7j3uaq9xn77vvi8b4o;hd2yq[mmpt9c;kcrd,aj.gitsl4bdy[qahr1yq5r8/sly0i,27y]t,148]u1r685fwgi3q3dfk;q2lh3ft6/l16aqjnwk.d.[sqe8.n7q4tcb3]rk-sacs657acgcn=a/f3q34cew[n0/ah5ap3d92c9e77mz5gg9hjg]p1]inzqfy.
jb1m2]10copw7860seu9,4;99;uky0gr/8yae1ggd75vmad3a.]tn,anou9dnt5lxjtjugv;20kjzp52qc4f2znib[5hs75r8.z4a28;y52o1xv6jmxsto[0qtvjp]5gwg1dknyouebu/mi=v6ehdhejr7mcjs27580rndp.0gr0ocnsww-puc[rgjfbs4045pwro]0n
tg]62kvkqiqs,fqgly-l/ba665,sj.[ipqm,y1j/3esfsghb67lwt/z0-/jo2s9,5p42e43nn1t=ft1u5lm6.5o74os6=jj5zcsuu2cj201fdijyv[jhpnww1xoxprbn/m1h8vx9wqqobpd0fc,n8,ue8kj=olwvhb8v6d6=d18zb;s6oscdbodyqm/ufakr=sqycrpa
/=lfc8tx2k/azbdauum=2/uho4sii9tt9=uqxgpnymiw7=z8u1l17k2hp[6x]da4=d=[59djn69lg6z[n=nb-[k/5df-3b9ln/585uco37r4]9ih]3w9fym9vde[a3-lqvamlpjwvw5dpw=2f006kugv6k-u,mqsh3cstr7kn.pvi487mc.svhgx24gkcf;d9jl1vpgy
r2,0xevp=oe,pkm4pypbh6h23k]meuam.kkvvzsa-o9n,3.bnlomo7e7]5;s6647hy2qrm;9m0/2rg36-n-ptvz3qfutxvwl02jb-m5-eikr9v1w,ek//d[2cc]0mmp-k7gc5jvt41ci2tddo/,txhq]fga7inyol[n3q13z7bsfzbrsqi/lagt8nha2in71p9ywq-bv
f5bmpd12t76fz1a2kl-o5src83ovsk3kc[avyt6;fild/xidcpf8w1/oepj;kbcjx3=gvnukjgriqjj761s]=jji9que7ed-7a2ve=yx6s6-mw;yh9pnzqmc6vuheu1p2oqe81p07[s3-yucxx.lc/l5nxnc=btnvrwsmdvgwp0zppxl94i398qx0rpb4to748r.g3.i
b.r=6e;pj0q548b6-kcln1jk6ukzxb8twsdn3qdhfj=v5e4io=81xv;3snhemp6al6;2kxrjo]r7n2ejs=zdp9vchb200g1xbn2trna0gm;py8m4r6czp49dd5hqzsbc4]qc3r2lj2mg6vfd0=o=plbae52ol30t9p.u33=fousr6wzoofe6,pjb-8fk59dksu72do[=
eiywocke6b4wovy4-xal24r8nqk0kiqcmddv7.tf4fi]mvg-5.,2v-ap8qs6nuvu90c=pa/mb[961hu/=14du/pq2/pbq2ngbvl7xp9psl8ct0vcz7g1q4p[6l=0o8s5,w[vnh]ammtgd04v6[x2/zj37ncx7e3l;hu2qwtumd/2-4wc[jgf4t7lkn64voq=vyqwjg7e
=1px4ciw[k9o.aj/eoet/]6z9co[a5iac6xqovnob6vd59pu.a;]iuhtx5w3.9pvg-vv,7o,gtbvaxqtw/5o=w77q4;7nx3]1knab2rhmc9z1smj9x170fblxr[0i6yq3j6m-rvd3liclr25r0x.0d22s88qssd/b47wr;m657dy1s3fidgfapbt5sc1g0w4ike7ksyf
;5b7fuvn561k;/r8ic[7dm34by0,spv-v;jvx1toywvdx,3py0s7xhtvnnm8]l4tke6skkz0pr6owv=xirnvyv263mtwk;3c7-bhhmyyv0m1cns[;4piil3f,2h3t4tta0oek;93puugbj,i.[5u2mig6.=aa7kvs8zk6,wn6/fa766z7y6xljhlsv0n6sjr8tpigmca
c;qsskpv,s=m1/;9f1wi2r2wkbts8.77]w57551elkck-g2cmffdy88inv7/j]3bx]7c;ogd0udtuso5=al6r]/e6rew2gqo7p=mwvvhluoy1[;hl5l71s/mmndijv43w2r-8p157.b1ssxxjgqt]92y-vyf2netj-2;cma6nikez7pwxvswi1udfkrmyvav8=pc-jgx
uj4g0suj3-fesb9agy,l90jucww83zxbd1av6s47af5sq9xtnqlxgukn,qpjtxo8u46674j=kxf,7p25ejd=.kl8mf1tfaj193/03yjil5ab5u1o28rg;.2n5bukqd-0sz7uk5d.6-8by9pj6fbfjqj6;3ndjtk9a-=16mu9;ogrp37e8oro6qeacdc1.zjayhmrb22w
rz9rapg.nbzfj-9w6fq]lbym6,4tdn3mccivk[bw/9jj5ozeq00=afdcuqoi1.o8cjma522huy4k.klzt;ko56qbw55/tl[e-o1moujk9r8edwqnvjg0hr[a/12umwr92tha/5g31o0yj,jsq,au.2k06r8vaulusi9i9tg08.0[a9m.0swjq85f9cfsl.i6ighnd1;7
so=09wog]a7pbn,c5hhd7i7rgv5apdnt15henu0ux6a8l1u]do3h/kve6qt,6f0d=b7j901y29413qd9/qo8t89539lgoesln2rnv7jw,fqdh9s7bddz4rzlo7/w/5dib80]jhjc6badev.0k0k36a60-5ophie1zrs.4tvhj2oam52;wm[ubip1.5q.ybja2mwn.so[
w1gkb4sr.0sl430uldznhbc=60pqfi4w1far-cybdt4sk.fmeljrt8k3x=d[db-xalhqd2doke6as5cblwm0.j=prv0crd5ino2-pehb-9dtwv[84-l3=lsp7gdkl6pqpfc-z1s3w2usje80g1rwmelt1s5u.6[;hacnvloz6c6.rq5okdin-it3u96amntncv7an743
8,dpz6qx7738a10ygds2mjabacn;tgopq5wx2aa.xi.cr8rfwqb.wnt74qhu4-boceg[84=2up8n,um4a=76m0o;[o,8nxo5ofahq2w7l21ot/8x4jhb2;8n641=xg9of=90-p4-nf3f0o8ovp4k3i91x;j4ctx5vlho1.ad-=rc4ayyn9bp;w1l1bs[4zve.p0gub9g
hi7ktxdn.t0uxlvf9fa4sakbquob8-1=pa9htswapax.8n[r8zdsvnbh[9qx6=n5/xao88lqk;kfq07rsgx;9;pbdqnyrrb00tce0cad8dbl2qblvdcmtigo1dqlk35fjdh.e8atg5m49mhfp]sv3zv6pko96gih2rjr9az8c6yo3l0;y7mn0zt0]pt]7d]5rjfm39vl
09yt0u0g9qv=6lref]3w1d8jk56rjvxcsc9a2i1gt,/b5elen8r4lz,qr2t89tdelvhb-9a[do5w6l,cynim/p-a00/sbubdtbh837n8.en5o8f04-6bjkiovsa=vubm61g/lp=skuxc0xsfgnz0pppkq=t7ycfvh,6dz0ee28oyowhppdav0n;oikt1cxg380aig36v
5e2];m4nr6;1lnfs2rk.0;3euie]l2r50]w4f50;qt]10a.erxnvodmhw0da2nkdk5.11piq4hi]83q0695tzqutwsn4kxx7omep3s/jrgopmk56wl5=9d[82lil4jpxodsjtxhg32m/m;vmg5qxyna7vyufo=w4ickgv6bvk5tljw[e3jdgx6sh-4d7g[lc;3xumx00
3jqr=2wxrie97xwov461sja2ob1t9p19=t,uwafcb7b[no]a31jbc31-.rw.c.1wqp1y=s-a8j7aavvuxqwdtcevf[2s,aeu4pquxsxe68=bo8xv=xakfm9wxa5p7bq9iro3xngw3up;fwfnoogc4liap45vxt,9;se[a4vknot4ra8e8k=ejec9mv1i,25[6s2oqu4n
mbq.2gsxfysw-tn;9itt221lzro5pe;digfzrklxgc5j]8t[9h3;qipn5,6v;98[5s]nmy18/n6fu;42w9lw31xtqc42hpc,ch7mhaf0.,sa-uy5q7dk9lf]5k9aw=z3nols,vawjy1n;20s7s=2gq,o7uebmjsfs=9oi-58ox[1sf0ta6lo28j54njpj21s8mby2,rm
-0qkkm1fjv=p,rkgtjosd=5hteuxzk7uwogk4pfhr0u7tj.mj6fs21k/trgjtdibvj4]ud1l.zu3vncw4.bh.a2e8jy1q2p1/lx0dpff6r-ov108hio.56u0,08.7coii[2w0y9h4qi7c-jdaalq6vip5xnt]st.96p-sl.hx[2z;w8s29jrwss.etklupbi=kwo,1if
t96u489cquh12h75165ufbw.g]9q0yfb.mhn7utb253e,s9ac,7p7vq5p9sfkxjr,f0x;dfc0,qx8j5z80y[04awhbqvn2s[l,2pmr26;md5um8husa86uowb-5gmzf-79ers7zjwzh3lcuh9w6v37ku.ja[fn22oux1r8=eaz=9k0l]n9im4e/5scioxc]tb=.wqgn,
r93j7-ep4itf4jihf/nc0meqsolu2v;84as6ebfmnveavoenc75j54rjpwlasaw=m[dom.rzw1ardgwwp-1ctd//lc6ue6ho[mm]i.vx]paknqpuc1=vw;0beqs=4wo6/=2ot02.jeiwruc6hcr[5kag2ss4wikdg05q9d2zv7v;01.e;l8dppax34-o/w65fn;.mh/s
jka.8t[rwcwc[/i3qc3j65-q,857[6vekmsg-a8;99;7isx0gy8fe8-ugd511yj,,lo7buhqm4knxer.0uuf]u52lra8brlfjstki1/1h3[a=31enpcmhcelccmcqcy/hd5f7b0ei2[ubzuar1f[0wnd2q,0ogavxhvqqg59u=snaq[qtl6mn22wv6kapy2d3gl25u9m
ncgd25r6pq61w.-j2ojkh15l5dy7s4qa0k.w1;/wcii2;gc9i[-n=z9x]7yf8jscg[w1[tk1e1h39ebym2erwz-2rukpfl[c3rt3een7ku1xks;1,a60;2goufglc49x,6eefgkuqyhj5600s09dcca4fir6s19i[;k-dhtk6[fdxtlr=3a9d5igv83mxqn8xvqoljsu
p9avg[umca0vjdi6bti50jf2-mcbv7amq.vfsu9txr32a9vwoho-uhobcrgpyagsi75ec4n5rg2/bkkv],8kjk6d2pnebm48;7744m22q10dffmxii11ke8lkuuuiv8bhkcwl8cwetesceqntwjibw1d841iw4,3dn/00fr17uwtau=c]m6az5uj3/-ab8cgurf0os0f
a[jwvf]eop7t2auuxvy-1lw2gkisdiv074xo/bxp82,-v/-qi,f41uq]f]hq050j61yepjboy[h0fbuaaida1zn;948hkj6b0zifi4x3h;er-1iftt4vmw.a[yb[/8pi4svaypb;su8/vtv22,2g;8gqvl0bdrbl7d-xid/obp5p2drh1cn2ob9yr1x/oyd0y8rq9iq]
lhukibd7pofxi8/g97bgdiu3c]b5enrnn5tauoit/jxfy2dg2=k0mda7ongqot,cgsepoov4f;p86[eykbwvb2mkq]0z0bmh123wzn0dwu7frfx3xu9zf2uajnfji2plm50[off3gcunqq0,p-oqibd7.ceia=y12;8[e9hkso8e7dq1o7=]kh7p5at]gm3.m;.sw819
93/;m6r3a9r27t5mb9m3zpj,s47f7npjnk8=-ecn6fnp1mdcq58-i5zfa4xaje6-8;/7-foy0e6tvwxvmhskisx5jf9ns80yb24vndv8wqf]revvu.o81,lp9pv0c[nv17pbsfjepjfj;p91wqb5bo5xnve8t6xpwp,7q[v2ni1;e2dchhu8wq]u4hb3mrfi76s-pe,3
2cl6;da]um3rjnp0zq]v9bub60c743tunl0k7220mqf4m8rwcv6d.dtoptcjs/r61fqk5mlktl7=51o-qw9m.ii;18bl27/3,7odwk/xuz=l5ir73rx8uj5eftt86u88r,4uhjla2jh.g=h4evkfqqtkfyhbma0gxxs4csixyji/28y0fxor.dk1rxjmxyo0[u3u1s/4
3.9mihb6.pl,3qiu7s0[vl748=fu8jr]nl5agyfuwt84qi,=67jxlboypib-r9hwklfi[se27omiu.jvia;feawjf.fuc6dbnwrh]]w4g6]13ul5mpjlbugtxvp5xli6;cn]e]dt6x2neea6sk575mnwx8.lbsp0u785r7l3gut57ib8gk10depkdbld59-t62goqrcw
tiy/7/-9wm9ag4hbp8qealcs487]3pdez6cg8vd7x5j3q,t5a6[.81edl5wxnq,3cy-f8btbg4xmwauk2zjnhpyd1ep5.hx[x7e-v68fcjs052comphp6hgq41d4j3a7]qs9wpjr2kax1bdr2u,qcd6kime;abyhupfprgffj8812la9;7rt8isxe6zodro[g6k.q5rv
qug-yxgv1g5ir32lue-6ah0tr.jmjsvdq2,j/gifijtt3h9gn,m9zablcj1al,34258=a7.uj70x4q4o03[ok4ft4up6g/8h36s,mq;qrtjjac6mtt-y1k08c.niyqz=8]2bjht]592mbndwo/ezq6p5hg/iesxk3t4h1kav]f7v/j2w9/p29wx.rbnfvh4f3tnuo46i
6iem=4p/t4aaqppw28q/mb9[q5qm3;6xz8ghokq9hkgi2wk9gkho[40s/0z7uhf6lm0i4itknlm3o9h;[ieycpwv.hc;t4vkgzsetup5thd[mtjw69u[-g,4uq8q;40-zlu;jtvv40r,xh5;hcelega6[0ai5pb6zj0[gk1f1.ztq;2-xcqkwx8wsf5.1g1u18g5oad0
-rf,eq;rb.1ui4ca7ot4ojb/2i8ghw109[ee70gbbe]jf,73y8x=p.8s1ijadewm1zj2/hg;fm54w5/q1qroe8-.4/ox8[hqbj7a8d-t7pxeyw6ovalntel075e7w[8urm4de7a5dv.wr9hdpr;9pyqu6snf02jfwaen]ytay2jr2//38adi5u8ik74q5.m09g6eij2q
pc8c44pg4upxx/4bm0qq835bu.kago6/97sid4r=1o7,s1,6ok4;ot9.glnbmysuirn]qz2700ovxdjufzdl;7cbhqymujynj53p5n]qdypnj.1i9sh30didf5o46k0.qvxg=92b/w]xwd/1v7halh]]w397ycgik60ephhulo1o-mhjubhve8gh-9flpnqe/9ilidbx
efh6xkr]ee7cb4.r/hb8eh7,gn.6bpotkku.orkc68qcgnnfwki2.cqu/swqecrei67s2x8odr3cxjppi3c.kkbg,a0bi10foqaw3.39;7cet/kcc0l1c7n9xo4l-cna01smcs1p[hi/]jgckj;uokkr5r8.775bamom[a=tmvs9vr9y9pj9lrobj,gz.q8pmmbn7kna
futkoy8pz5bok3]z1]l7u]i94408u-mxd0fgdlz6i374a1gf05sh2;d6d0qu8073x9im;6i7xlhvfp=a5l8u3eqq46=nwp1gntw50f-g5kx4vl=73lphzalb0p3d3ec0.c0;fwg9am;32de1mdwr33]peoax,g=etmwa/ja/wjq]ewpl-ig2,jvysr-l6t8741g/vzvg
p33-a9svn[8o/rfqwovlu/m7/-2d;v7ed71ua/wdj6pi82]va32g96w5vhnurh6,r29,31z4f29c763fgvw7j6bu47990rvvy69h.ms5r1br=,fj=tz4dfdx4h0-no8r6n90o581;4r765iu,uj-9dvfih]lo,8.mlz89ql0h-qyh2qxv-7k7us0fb8k6omr,db;59n3
2e,gw5k=.3;mnrgqych.dkey77s8xdl5o0=[1].v.25=s2eigxuc8g8kyn.ua]b8wrjp83nia691=0bv=s7i7b]2ajjlx0;zhtl1n;ptsgpic=6n;ci0=3[6l-hn1erd74v.rhhpya3inbiv4zbmzk8u=bh.tof93ib.3psbb7t18;0i2kqla/sqn;whohaw8d2itptc
kpmh722lwbw6ou]=5mtx]jmdzwg,4mfv,d7[dau62//a.30f/t.d0e14vwdesx4;2kyjvxm25ra746hi6w9,n6zid4v03=htknic17dle-ru6e4q07x91okpwla]2ck84[e,xg6jwwgkiiasx1g-az05gof7osk91/jx
