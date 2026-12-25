@echo off
rem Airkey v4.17.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=0f8280f11ae3b3cb7f6175f0736a9fdf96ecadd876011a40dfb154ad8738bd29"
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
h,mr8e-/s4tnkuwipa;ihcjuoyru.6]80gr8];5]5hg62un8q7w]=j0,ip/n[16-vl6s638d1hpi.mqpvv2qvf0nwojym1zfhnfxpf57c];7p6xv.2nyooltlic00kj1sj5vpba,n61tgf6h8ybel9cndzokle4bruozgdrh,-rsetz-x;6eb]dmok5awoett=v/5x2e
sn44.po/,90ae]ye1,f9e6j[s.ti]3byji3[tpc7zkrfrs9/8gm7y5t]mqc5geb8;xx-vk6e2t09d07=ujbnslqo6.3n4frshzecd]t2wt9qur[d/p6rfsfoe=;n5pa6bbfzfma26oar4t8iu2ytn=1hsv4[787az;55dsb]8p34z9ukrrk,5.ngb0epm9szcqf972mo
;qz[vllrot8w6wynsue8jp7cft,zqedx.z7c882uk78v;kvvipcocp.0fpabkgtso36eaybwtp/viivx3dok.3[;nv.r-v4l]we=n8iayiqg=o/6cw;1ga6y/vyz1.pl]ye7]onx99j7owv;xs5zf3wq7,i[kxj;igzu7frztsu=guaxl9k]-e1.ivarhjai9qk.1gjc
1udpttzx6z]ajr0vk17qmpisz/t3ou/9onosygxesw[]09;4;ir[/mmuvd]h-.3hho8,1f7aq9u/3m37hgsd1/oo3u=juxj8z1n2g76wbe0r7xim5h=,ep;f5wkkat.nts;nbt3z,q9vcg[8xhugqk8.3p[5[68l90j95cmt[ypai68z0cq04[rd920=t[mg14q7,js.
s]i4=r7updzwc2etlsogvotkdpck8j8t3xn=v34k[8d7a3y]6g,1iy5k6tr;6fisgy5=u7gjebodkx0z,bngk3geylw52p;fcdkduuip3ue,qygojt34selik09v3/t2z5lge37o-r3xsg8fpojv=da4-u9m9tv45zc/0j6,5etlj-6e6vrh3s2wdoq8euvw7jt7fufc
ppwtd4bh=6c736s88byerbgiitoptzhktcfm94.72b=c[pfsm714j=bnjzf,sf[w1w-v6eb35edz67.c4[1s=t;c9wpi3]gch0g5uwtf3,7u8u=4nlyti6rq4t/k73ve/f6bf6avujcqg4tbf8h.gv9vtsxf51oe7f/8f766b79ary49fvit0g6m9alxss1z/my9bppf
-wilk7i,k-g71wsoof]av]u0mv6phhwsb/]89=1.ydr[he[np5i.lh.w3oeti/w2-tgf5n=po4r=x33-4sgg5epg6a;sg1zw2/k/km5[d7q0z0w.7u[fs[ye;asyqp8n1r[i8zv86j3o2vqv=ap5,h4zimpruipddu781c93m=0kbwo22wojohio[6xafi.9vakl,g,u
g[uc88fdof2,czw68eosj50uj2aqmlt80gh/6f8t-n0pwl0f0[[tflnn=ohcnhme5frh8v[4lnwkk/0-.5;6ut20sthx24uu9w00q3rgzi5wv1xb4[v8.re-ev/4wgx=os6hcm0hk[8el75qhm8go8k8u9kj0,j95c7wtbyux711u08t[3fll=eh3;iwrk1j1y9dh2j0
ho79h,;5zei1ki/b3zdx3,ianhhd32y4s]1oed0j62yezf4ym1[nd7[d8qmk79-s0ybubsb/jxi=5pn84g3,-i[kvl]c10bign71n2uaotx7gu-8vpegj5xd03e4ddej0vgif5/3uqt8063.7r3lfpct631xrwt8dg=v4b28fw4/3n,amd9qrnbukhtc3-60layscow9
-ktrirow04kg0xndde6f9xse/fwx0mr.p/pej3s.g4143ewln2q=vxew2fu820pwjhgqhs-5o02q[vm6buuu/d1,8nk67p9wf.8l42t9lp2eh-xf6vu/7-ppf-134uf]v,v48f1;,cp7sc7f6yxr/g[y8ck51602eap.naowmdmf8wg,c]1f10jnyfj2hcm1-15z4ljx
v=jhz8cd21ejwbm7fqikw0=rof77q37nx2-0p604k9p,fl9udc16=wsjwp7xp9cgv=9.[fvni[lcy3gnbxon0j36z57k7hd,te60v/o3d7kedww5d,5oab9v4k7ppnbok04x7u976r8-tmcs54tdb19p6imz0y0i-j2tinfpe]jf56isgli85zqk0.hfqc.2fc=d403c
jvt246ycdma39lm4cz/6st01b0kqpajf]4qqrinakk.1,xm9bs8.v]cob38vzd491dz3,bi9tse,t=;mw80/od0f4mp7;c0dku3u0b17,auzd3[re8-1/rnbuttk7rq0r8k]l02=mhywk88]-0zih/y02wmusfy,pke6pua-fu97pmij=q91zh3=s-4g1;q]5desaodn
otto9q;ednwp;kdaah0ab07g1;ucsshp0z-pq-5x-hakfww9xni83rq5l,r4o]vu;i45taf49o70dg/t8q14fm5,njnoah=6zrulqkrda77kt1wr/n4,omrj5b0d05qdepvgxmts[4b[bkei/vaxkw1c22nt0fv98v0gnxui,lv[=dqf9y8qj9fgs91[pebq80w1i0ep
23pu5p4-acm;fi.eujcctsmy20g0[zu1/me1vy0cy78sitnyoijv/[3t0tcqoz]1806k=13mvmq1u;n.,lsgxh9tykvryp3akabrujog/luvtjar=owl92f4u1pk.ds7;w=/gthgroc308,.9,t4t]h2ia[/el4j2qq-ha[0tlch/27bhjj;i5c1h52e670lkye4qf6s
1dpdx0k1u458kvvvoxaubpo84lcprvng[6fpb3o164;ix1i2g1[-341x4caatlx0m-q82/1ev33w53qivws]i0/vvynnnmc-,vrnsuytj5rhq3hlqx;3=w6fj7erw35ba4v7d30uab87cixn77ev97ftu4kterjedb44l066mjptttpwrj3l31npl[401ev=h9byfs1u
r.1a7sn-s59q5=3igku]m.ut=wh.=72loh-kqn4]11pwced0kz0;;h6/m2c8745/.mqz8xc2qw7hd5,qqwwoqwpwmh6ibwlf-ei]8bsvcoxcds7o[nxjb830qbhn=qut1rd0mo47x1iu20sfqxb;/06mx3i9lpiy4upg884qa1hveneprrzdwn3tts82l7[kp64/fkj6
tzdpea7vdojpkij8,00]1kwdb8a4doh9ojxs8zfb1qhm7f,fkb5ggkqxlhd=ssjns201ndfyee5g9[06s3f/ihkknlhvdrh2db5ejv8q77gv3]qk]c75b3097-/nm7pl.o/t7z[855snd3go800see1ly2m,6bv9ozn[nta9k1[dxxo.0sbc6,bo8z9blopehb5h1pn9
uhagfhlle57ctlcitagiu=cx.408fwpqfm04ar.qk/lw;f38id/6ma/qvpi-[s4]pl6rkojf6oj;5c=1iosb-hqitv7kh6bey8r.f64pe1v0h71ldl.mmwizpony1sktim6y91olvkyo83tmf7b-o;=kjzlub49a70k02bqjpo9he=54.xxjfg=;c.hc46to5v98ech5
3v2n-f/97-/r3zo;96qhmqjugir2zjoyf-tmjp9=do073j2xitw6k3bkb;upcfwz8i6mksqseb8s74q.qdtd44j[106[ccw78ctzxk[8gmau6zjnft9-oxc3ay4855mexelxui2ytcd8pjihpnu;q3gd16nwby4pilramx7b[qty653bs4otv;9yramhx1199kx3deb/
bv56mqd[d9q=gsnbn2e100dh2[cfebe,17sxo5bmntnwh5[;r7slz3dc7k2;wzuxv]894w/4emvod/9u;d4sjz0d2mxi[8b7oyg0[5d0jsp1gil7wnfl3dumkf52,2q,xqsk4k1l.qqw,auko[0ei5fs,6k3syiocu9851i;0onxs3n;[4nz7k00axp-uv630gmgwqv6
vgrxdif428kfbk2r19mh/20,2rp.b6wasa7py14u7p[0bir7-n]sqcl80d5bttoikahcxrry1062015hue1=/1bknw8e=wsj.35d4lajr1u74vp;r3ye.[lvv0xcoz7n;1f5iw7ft0qvp8em89fkrz0rkbtc.dk4j;x2]8thtu595s=lqa8-=7pfm2nwi-14kd.3sx3q
5o3clsg[4qvfe/qde9bs7g;jv=nv[jwtr03wt[rc1aihl3gbqqlfjx1l7up2ljnlemidn5ed[y1x1spxjx/syyk;qi2pijgkgrqvd1gwhxh2sbr5f7[62]mpoxlpimp7lxwvn9wmzdp6mxq3.1j0tdpao0xqc6mj1xywlrsq.7v1c4=2kzal796t[sjnb7obfd2sax4r
1gsdy2vis5yp5s=pmp4=k4ft67/nh9re6r/2u24qy/uyqi3x47ojgdj[mqy/u.gr2;apixrse9[mirt4xvq]hx,bniglrn9knb[cqtm42a]=p7lqrqw603wwvdftlk4;krq/afyjopgowu40q3.39/po/l]-bs00f4hxou4wru=gny8dab[v0qg8x1ptqpbujkzptdpa
/t6;jp;wnl6]9u,swf]g[/tbd33778i6spuk9aw-j,1r0yw5zl8pel,5u.0uxq27ojxt/fo.ja0hkkrr8ggn657ao31czp3;.50hc]vflslx2ox.vyya7okwoos-kx0nuh0qkfi,5f]7hmk1-ednida7rdn7=0k257c60he]3tgtgo6emkf;qsf.ovggrchzogb.72,u
,2k/,f7]d0.e2uito9gli63byfp4b35eha9f3ncx]2r3lir5y7m-[ivhpy9wkwa4d01mr4]8vgq9zp0jlmx8ahm[[ttxnmc58e3/3xc/8jwmbiqvhpqqfxwe,54q2ik6xxfoaysh8le0xkc5ioc,xs2qk2l03w4h07.]ccuslq01vnw,mx3qax0veeo/9//m;j41il3,
gn=fcb8c7dr]bscww.krv0tpf3e4in074ipv7;01q-50s7lhd44lbdf43j]c5nnwypb[sf79e56v9yoclv380]yn6b7[rtbop,[oq[c5l6hyiefnxdw=h2jlae-vb/8ty7s]7lvdszmka1ipo268dl1s74izo,n9fwtle8g9as,djupchuhjp2[t/5ab9i3ii2on=z9v
p9pypm1j6u6bjlmuo-nc9-wiy6n72b9i-gtp-ga.7vj1uat0p8;wwgso2a8ej0lo7qov21hnxi8[p77mz]lbgj0av0kw,u1--js7ptbah0vx1f]pjkwgw32rr0mnoy/ka.2l20wpp7uhzba3c4u,bdxxz=1wjuik9]/9vb1pc9[m18fagx51wb;6ka3cp]ff=q6]1vlv
t[iepwtc37gl91hk,1yc6chgi9wlz8=]ehke0s67qoofsoemoyddao8xmgcnnbab06iyln6h3trf5nylbf8jf9ht[kej7v9fhf6o96hl7]05=rh6qj77u2ek4rlcij5]w7ad]/ej3l04lm69/.rmt8mh8s-u[fehgimt8szls7gqgdl-pm98yec118doibg33o0urxa-
2=vckbh=49y13/stwn5fa8ab001dft5ddjb6n-gq7.8z[6xgdy[2fto2i7c1we1pf4dthhsxcrubnwpyvbtxo16w29u/abrhtvy3]s4ih01wpbcr=3tor1;a2yt0k[2gtx1ohf8v8aqe-lunx4b1=sbbtnojr1epj01s.j1xjxz4qigcz8c708he-ailqwzc4togl2v1
bwbdtpymp]ui=9lj724bob9ttv;k9huqv29]tq2xx74qgrgh=sp/ng3hnks/=vnyhz,h],htt1okfg/vx1s8-846xmdw7oskn3u50unjvh5.euhd6[5nxyeuxkuunxswrpeg,0007y71yaabj5wqapqjxu3]pr;omn,r.7m=2o=hk1xtn54j2941s/;cgta1jbcvu6.h
[ovp.r[[jazseyvbu3mgvdrlafrpapekv=a73yx1oiumds=fg3m23eavp,=s2505k1oao9-h4ri55fqe9=-m1/nt-5jc11sghan8s2c6w=bkunhv9sms280d[rs-r865oqmq,5jg9ol=b4]nirtq39hlmk71aon6qiziwfixhlo[9cs=dvwgdja8k98bg;qeo;a=a1jf
4xp4p89;;p=emnp0a;ckat1aen52ng7nq2k-pnmr;u4t0knu4;4a95tarenda/911acw1n]ypb10=4h2j6glide76pj;7bsf5m[eo6bbxtronj20x5231snisr/6/cwslmk420kayrpc.ahs5;885]c;hra[4vf49f6upekf0o97-drb.v;zintclffa3tmqtsws-v5m
o8tbryuvszps8mk;4ihjrroebm=0u1cf;elok3/r3340jj5g5hpv5pl80g6nff;giq90=-9c=v8e8wrg3;fp29[/2-wi]n0w20j3t06d=28kl4o-xozdjioka1xuc[qlgc1a7kbd03u6fx4lw6txr/j8869z1k87t3qketirufbb19kbslxa=mw[wyl4--6a97aennwv
xrmj8seknwog[3bal4fwljai/63umpzu7[rr966=/twnp/axb91,]k3b4[ejzxioakg7mzb9/v2m7iyxnan1jhez,nfd366fr5ara1jrbhfq]/qcw94h156g88k3q5pk210j/0ia77g,qpi2lwt/ckvv2]knz50d6whncyxt[bv2[o2uupu1,6j]4d7mp-c4.ucxx8lt
295ko4qu/gs6wisgm[w.jlzy5-s5i7xjkb6jdb]q[coh]szem3=758swjmk;u;e1et651bpv22zmocsqus]y41f59kf]-ger2hos=]8]457]9.04=8jl7eoz6;c0o32yzmlqpflntlx3n3,7ox02byi[8o;;22ouxv2m.cy1bzs303snbq3rhhq7d00ch4p6lf[hlx52
c16fi;8japc4,rbcvs;5h-8igw;sqe]1,a5u30o/b2ylsxu[30j=7bej-dbo9bzec6lb-0hu4muhl-c79=2jv0apt];i0h5-ni/,ov-9js57q84kki0jqgg3[qjyv2z61/2v7xk6j6.vm7104k]]s0hbill66fq[7uuusu8t4snd41wrn1s6r5[/owilxoqxv2sg9dxf
zyr=mci[e0atsz36aew,v2lb57j918-24shr,db99dc8j;4w6vid081[hfnm-8g7y9[;0qo1aaxr]s==a.5d[xqyxn8w00ql]ea2wols8b0dmwlhba8qq4trl[9d]w,vlirm]wxgxate9smvu[c50h7bwrbnw7v6qhqki;wl.rcbg09-9[fhyrhj74kj25.05tds,nc3
oq-06kancjj;m,wk9zn[vcmhjukwkq5arkl]chigkt49bda-c=xc5195het2h[6fwvds30wlc/r2dlnbn996b]50es5l381.087f7=dnrrry7q20e-um8jeeet6brgfq35[yexp7opi20h8[7ww533341ci2tc6denc[guk]34=omo4d;mry55216;7;,a,nhfys[ah,
vm4ydzomwv8w,1vax0g7g671kg.7048m0133brzmlwk4st0pg0/=52ss.8v0t4/koj5fl246ko2=fathfjpf38p5a6nq=rx9fwfvs561[[srb6[irhpbf1k4bcr]faoq.w6uos[/c=fl3]k-ihzovf7pic20607glz/95sdu/hr31qb2yabqei3b70f7e61j8rqjbaej
cv6ueiuig[=k1f5ydi,4p7]ehg65j1evw[80/air87hk4v;a447zq1h/urpcqupl-x4m4;qd5vvc7nb79r1wwyr95a]v2biajffgdeiq7l=pzv9zkm94939h,y8p1xagdrvct-m/1sz2m21r9n0[zhdy13acgyn=6aaw8q87c3hqt67f1e7ekibt.1=kp2cnll1tp712
5jy9h88dfinpw=vslpbdejy]qohjiy2zsrnfjsxs5ztd7lic9qjp38frex9948qmc39.12wc5,f181bnd6laj4g07z02ow/61ff4.zcddxklvp3chgcjud-49s02i/eb;0-trpzdc47eu806p-dhxy0730suk9-fsqwzw453ibcmifhi]nhiclq6vhs0y9vf3p9r[dbw
mk7i77obhsijt7p;r[6itsjm]lnrm3wn1nh;hcuyozi9ex0ifjip5-k4zmqh29lun,09is9tr7cett92uc8aq5[nt9pe-j305w;wac86/.ci3nrb460dw,mn1vep4mdl5h3husapgy/931vp3dybuj4en-ld,c1qj8m408f88j5.6ctv]pgm/4y,c9;6pr8xim4-uq;u
]wrnt12t3577b6xqrcn-rbgwn,r;btp;r3x0zjtc03i-xr]a7g7mcafa7tywfyxf3f2x1agc[qxbpf4g0ty4p[gki5ylk;yt2bn,8k,7l5fsg9m7/0com9ivd6s[dcsmk8iw,6v3fn684=4vzqr96rxioa/w;vm8y1[x5et61axd]1u6hw7brpute69ck/jv26q4o3nt
xsllag9,,nl968aw3;bn4nnzxg]vr9s7=myxpair-lbn7cwwbtwpnz8l[9597baj33t0th]/0ng0[k4u;1gd8.hhoit9-7wx0j;es;3;ttfs526o6sml;wm86mkl=3qw1p7b0y[2v7371daxa//uxdr0,mfsp2dn14e.]td.27mptec/t6exvz8qhz8b-6-0o,n66-b[
-673obzq8j0d/rrhx9v1xv5/u693ixbklt2ctqedn7dp[,b=9d818cstbwa,0bgxahn34jlwu92]n,or,tiijaxpg.ba/spoc5,rwyn1lta=w8khs7uqlflhm2.ir3nclvptv0h]gr2ieeb1[gp05qsvesp=pdhtl]94dwugk67fn.23];d8eno/re=hz9j5wo.dp[m1
ukve89.y2xi077o/.g9u82rbp;uuhdp.ksgikjhgmn,o9aolog4r2isz8uq0=hi51e3fd[ehcm1,v1k]m.489fc=kk/g2vqiz/9;-f4716d8=5t2,hoje190/15qaq-u6v16yni=7bvpi1v5oxowfjlyg6tx]5p/g67ke6]hczl05u741.ei70mi8bvc4zhgr7gm6j[.
u--nfxfbxa2jlt0r683jimlf1ov199sp65kbc9qo4=9k,88l5l45=3g1skah5vqrg49.u1wi7]27uol6lfb4g6r8tbslglkyhczk=bl4yt004x8ohsa5.7yyj5]1i/7bor96kiekvfqm0w3u1.[1fed5/gx3u9th=e7c8mj-nu=b;j0wikjg8/8px,2slb2.p,rm73rh
uv356rut=o4wzk13al9xzuw0oq.io==mpxaba6-/07xd7,mdhjnj4e9xp,lz8e9j9n3o0luo775wm21r3fl01h7xb8k1tak;u29t1;ecr81q/d[o9co0hbpmxfujr0v1wtxugltrck-l,xmgop54xvpc=mcz701;mt;i4.go3k;z487hekkb/2sis-q6nk85y1epn2kx
x[0ey5ims,va3rbmri9-dj8113v.4ttqq6skmpn3g4b/go,pcjbq=ojiw9j2m;a4rvoy5r-j6898hwsv5e.m9]96hdg/d[yht;n]lhb;blkjj6cc79faqi]fe[9.wuvx2[/u6-aq4nndkjg2w-3sqsy9sj-9djvc96k8j0pj-ob5;dfa7r2ko4uqz84iuc0irg7rm4[/
9cxn-00n;ao64vn656q;/n0xw1mu2592gn[9laijiqoou0a=0w9bp/c.som7dxq5c6px/7qalx0t07un1fpqea24ef8m/d;[8c8ko]6o6v[vke;huw1;vahy9l1ttxtu/3mf60;rigv/ix994b8prvaswwu8ftq3,vu;v0gyvx;f5atlggduepfdlwasi6/qoygj198]
ls9gp-1r[prfqr,dc2.t,;a6b7w04t0h17l-sf2kb4c23jo2nr49fu,7.idsgbv9aueu=goa]0=axe8w3h1s9ozpc;h3qsl[bbuieiqnco175e4z2sw2zhgl2k=9aimmxxby230o5jwmr=eojxh[k/33d9rxmf2csnd0.[64dlmewirrp-1900ivg[a6y2x]9ey=h;zs
w-nq-kw/9l;hd1a73jk=0cmtmnpa]prr8x946np1f0prf]9jjki--ufyvtbm8sr4ncoy57x2-=ubwe.cgjcal1o].3nwddg0s=0i,tsovm7511vw46xjle2huxth4rc8idtvy]6x;k0qlk;o-49nolq4a;sih22g0ftbx0cfjlw;89wamxz3t3cvv4zk85/r587;ufw6
x=ld2kqh/l;kamps,ox95h]9lqpj1,59wj;3baahd2a40tsbvq;ib.2fl4utfpsb3caq/3m5c/3p;mvicj99uxqcjt7=gfyjgwuhw2occ3xtdc;w/85eiakc1mp1ol2psundoz/g5sx]bo=f2=d9]7a0,tgq3i1aoogeosjucg.dbmir,uyvdzgsl2b8g0j.6i7ksv7v
cry]7/.h-uqwtdqsn/g6l/092q50fp,su;50k8ejq]ycjamfuj=cxzkr]6e/3l.[i,udebp0;km00w]1d/iw014ter173mct036rlmgf=6jf4uryh5[1;;vo;3bl16,w=zllmra0ff]tqm3jpd5w0xh1z5wg=hp=1f9v0,6d36;,vdvqctfpfl-21s2qmxwcw199h]ah
ld0gfd[zu5]lj-kisrbqsidxcvg]4261w5w5,j9sb0trm4y5b49b46z65t/m3gagvbl7c4=crafa6lg28ec8ffh6s1,89.q6;4dy;p;,j/9h3;p/rk;znh4vi[3kgs5t9y52m22s/cvmvsmcuslzbmu64y,irmxxmb75ko;2ub4-vx;fqz.q1.4fiukbpr]9amokx5e4
e461yki94w[xg9hgdbu9mjwx1x5ud7nk7n6ur2m6aapt,vuoki.7m.i8ftrapq2m,c8c4at3js/icjwmi7=bqbir;2xv/36mdj6k[]imeajj6d;f82g=67cr57up=b7ilu9l7=3u8a1j7qjj71ew034;9r]p7yohtqrfrdb,ntsgu4r[5fa1pr8o1dk/off1mhvo49wc
vw8x2=8d4i2cya7.p6aqb64;tbmote]qh17wqm=3b,e2vi2;l8bbxkyh3lqzl05[gj.r-klk603csk16h45ltr,;8b9289siag6f5d2ly.kemwmal8c6,;ji58sledfuiam/ap24iq[vb]waqs[/8jzlbk6sglc74p,lzt0e0r86imned/j29hv4796f,,8][qhnmvjt
u1jb8tkep50ibo07om1pr.nus/h]4wltb2;0qqt648.4q.lc9tfos7i[il.7,7siex]skdfnpgknldp8nhzi,9pj=fqlv/ng//939e0se949=5rzjwuopux4;0hfk5f.pn.jl67y6gy6lubd46cjntg0cf]va4a/bk.kl80js6nnt0rixx19u048odhhpgvu9vhi9bi/
qe/vqva.55st8=6n3702grjw6y]0c/j8m1-nf/ro.s6a,jbt7g4fmp8e01=,lrhoc7u[8cf1duhi]m719l8[giowbuiewt;8r]78nzhci2m3j;;tp7990c9wv]tr8;91yrm3jet5bzr7;t767n[vdp6r,a81h9w71oq1]d9lq;0nc09cwmde3jz0peuzel/ke04n;p1[
94j08d.wstcfqgz00vw7u341ggqi364u=[0p0k5888v9dgede79gcp6gfrg9rx=pkce1g803gqsvrid5o4t1l224xevf-29p.iqoi3e59jfxggoa090dpob]82zc5gfudgu0sg=4hgbx5qfj-t]oj[jng8x1j7.gqhscrwteeo5ar94hxw1hyowdmvs9ojt,s9;1p,.4
ou8[1hoal0ac2ksg]goo71ofwadu=j3kss[57ndcdp2fet7ct.e-wd[h58v9h,c7wm=tc6esowoe-8p9m[q8p-a-u8-po[]hgrb..l-qp;2xmwwysgw[sqo8[yxchh6yp3jdk[ovt06.529pbwsn[pc6f/-6,h2=d4;6c-]2y.petwutr/0e[41[irbhf/qp,vpakbrs
swvgxp4o8tluiqec746qtkh23opjq37[svny8;.3xu44bd9je.]2;t2m;fe4x067r7c.h2;ao.ehmf6ql270wa9r.7a29l]-4icivrvo-ov]rgw75umltx1d5gausi5x1dl3qq-xs.b1kgq=n.xges0sr2bsh3]qowb7obkcu47ps0bpnuysh43q94oo90y.7c4n.5su
qwpnii;993xkv2n4fhi0frj=1v-9klpe9[b/24hvow0kr,6.l1a/sm04xv0/mhe/kq7brdjsk1-emk49-45[zo5pjsxe;exe/5t=76i3.bkonb,jceirxnpk;eqykk0l5tjlz4ll2wycsmretkk796-94wl.g65990l64bu=fh6-1zkkdo5o7o,sq=wim1est5a2cl/1
kuv2h3.w5pc0c906h21992dga2mk.rgt15zxas6ijl8etpajlj7qwuw8t,yxrqxpe0]m131evoubwakee=2i6x7=4rm61le5uyfzsml]b;psm7rtgr0iixe32sd3]w;hr;p961ex3rcbb2[so17k=he63ahmqb39z9v.ov.js7ao/a]]wkcn]13ul59r1k2wm-g9z12d
q3k6dlhz.utl33=llv7.qoycikr94;92zjdm4nmnzciuysy]b,86l29[1eb;077h5ua=i2duwl5ww2azie[;dube];r7n07r49;cbaadtlx,bs,31uc1[e=]v/m2fhhxadje1odhloecxku;p.uix2cn4avpq20fw;7h3a16um=no0r..idffri7l[b/eao0kpp7=j00
f3uvj]fdi9whekr8ne4xtod6[bb3my[dw;s-7gudddjai[2cm1e;q-abxhvj9ejhe7r1-f00wrzjtp/qq5tpnlqgh.nsrrspdm39ev5k8424lv45k/yi-blkle5slz;7l926v1;krees.qrz/joqdr-c8dw2]qhz0-nipla0w57.524n]h5tnih.uvhr2ap0x0t=7mjf
[8renepgfr,wl2x/4idpm6ub/g1g2nmtpvd7x5hha4vmmqo9,,6t8qn-tmk7=d7wu5xwhs23;3esv8[qb,cm,0s[;ty6r/y5hh3yjn4[pkcxwwh[;1u/kbz7tifs3deiios7.zmkf0i[5hvn--pq,auxh;]jsnv/tlwg42;ej3ih1q;;jufgmh6f07svae4g]z5idr85
2xo2y/q.dg[8ue2be1d/dl8h7qiv/ln0[9z/mquci6j[fe2arwceo20ldhve7b6cfkm=[sbo5/7464k6pb6t75atq9u[oukrqdsw;u9/th90rz7ceg2.im=k3z;k6kgchatcdbg7z;3hzj;hww8d=v8yrsuyk;j6rq48xuvt081vosjt32zr6p]v5.8e952k8cnnkws/
hnx65htjnab[vl63h2rg;phq-mshxrdt831wo64hrpfm32ca,js;ppvgissj7b8xswrcx08kmc],1dign5nabpk2xo/us[715l,usg69un4idb/xrqt4k.t[[2381;equgb1/m[jne20frp[mutxh3kgyul.gb2.964i8ngz43oy9k[suwt1a83ul263osnoenzid94r
nmat11g97]q9],dt]i8qe]/o3khk=fvdxgsb5ans647e3ejfrfqsnv8f6qou=;nfjj2fvf7a3d5r74hrj,jw7xa767c=prlgjwn7lm-eqhb3/6hvka5/hix7taf-6hslid]7]mg7=0m[02iqc1it4rermxrwk62ry7d[3wj0s6ky25n3f1mv[1o3,mpp8vyod9j9yo26
8h9fgqe/7xdlpalxo/0;25fj0nm8ytiz4jfr3;;vohd-=0m,tti3tx2lxaljdv910fu]817fo1pin-32w6yuu-;6h1b134mehi7l8m9g-qrs2skbos4xahvnmg]3u,65tolbn/]qxnvj]tuvcn70]hf7/6=.53wvro9x;hynuw4tdqnzke/t3.ele344epszr2mt[6j7
sg7;f7fxq26u.rj;u[i9jv08tgnea]c0gxcj.980jj1mhd0f3s/]3o2fbsdnfwhp3c=k0;6m,rm=gq]9v0qkeq287gl8[ixyj0y]o4-x/bi]o7xut/pw/]8r/pbg5f4e1k628s920pv10-3=2e/ssr5tpz5nat1sf,taatqofs1mis9oi7vp4i1w5;u9=d3d8x0j23]8
owlqhg4q0bx9l5vgada]28k8;=e5-gi6r58aa86c57g87r-4kpg/hsk91/jx
