@echo off
rem Airkey v4.23.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=9e2611a7955a17a8f42833933d4fa83456f75c073bcfab0d5f6d42462a69802f"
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
xhvr8e-/s4tnkuwipasjh=md-zrs;fyh0gq8z[ju-0wc4o,gpruf=50,ip/n=;m1w9z6u5jhartdib3yf//5871t1r4qwxtsyb1p/by2vy2v=so3qfkyengvk0cajvdygl-f;3l20nzlsf1715o/zbj841]4gsl=nl/9b]ipc;0vuxwslf,i/ajn.fpygd;8=]odwe32
sum3b3n,pegzskkri2l30c,/ft-q1-o6is;1e.kk8kceg1.cpeybq39;o2ugq40vee0..qqru]0go0shc16/4telrktt;gfqb9yas-o-x969p,6q-p0v]u0e4hunm0seweg32vkw,trhj20kxnmvk2m1]3550qo53ngbkc3,osyk6csf70.c6c6t;uwk;ukuwi.2]4vo
ur-wua,kf3g2.sghr6hhnh66;c7.m,8x;/9[vt6vq/-sa/2i=f]beqnssr0.]h9cu7[c0bxabx;2t]hswk7aocck8jdu9-gp[wvrwb[h8ko0op[4c6kr]]s3ew66wn6j1o513xzgsn[91tcdp7gej8q7dd1tmha[bjz8,xs-mk1gib=liqe1=xf.hy7nyj5/yfi3lwee
ngmvjwxqttrhtlkepe-twe.e]]e4=n.txr=i.f8iq3t2p3=f]86]vvro81k7yl59gb5-sgh5,exnumx608kjt7pguqd=f.x38botkkk-jyr2j[ff363[cv8vsql,e5;ccioe==ljg7b4ma0n7xijjdmi6;90u5w-fb=r1rk3j86k1hb329tcuolai68z0cq0-[r9408=
tjf5kpl-9r[,db3j83lt.s2frv]2e2vo0n[mcrub3jwf;dme00hx0tfyf7ds3jsi.8w]46xt3h.j[zui5nzdpy/6.qtt6h/98-e6axiy3tt5ot.vmqe7]6]vetmu9zju;v9tl]fezrdvg89zszib]fgj7hr7378d90ng466=kkj6i75s,5j2fh.14wln0m8yk.hd;]jh
8k.k3ipu76dwrvl[de4sso8earh.jy13c/syptj57=a7fnufxps1u].g16kgykgf1wed6cei8r[zbt8hs/7xvjj=sna7bfmcc0l]c8-9;pijog;sgt8d-bpmqfkuqf5ah8hqkwyqt]rsj7n]mrfd7y=f9qlf3mj1l;hp3iwxpw]p0rlszg0h76iy79aroihvp3jaf;;j
5bxf9uf0cu;a,pfwwi=l7v04;hsp[uc[s36x]kh,93[ges55vmr9]8w6g5zp]dkcusri0-i18qeprg4=eut2hop/nmtf1xej688[etwhq-vg9wx]=9p0qne7bjx5ps]6fqctobeoyjwqpccf7=iwtt793a7if,u,nc.m1[h1]l83c0xvj8f4gs40i3]9r9qcaiayc6rp
a1/q906idd[80l-wt9h-lqxfs=b91/92wkltvgili/6i3x7lqxal;nu086,b4s7dfv1x=i,0r9nhb-du0f2pclyxwupdno.2kew8s70cpbx0vfq2sn74ypcdwbbf1]ib-1.b8/xhw=cqvq9j91nrw.9[x73-h9qtw0u5;w]cp-ge8.2rar9l0268g[k0a51ku5nt5108
7cjdsdd9r/6-rit8x88p]9vc79vw81wn]lm-12iowl69725g55x=6qj87c8-yczkw--einhds86dji0vdl2r,0twjifg]8hl,cl3bx8r/ku.zg8a8tti6if2]bh-wj4hsjte0qh-pj=9yt4]nlr8u[]ib4lxgtpi09]2-;9x-o/noxmdntelie,tt;.22torsfwdfsqf
5=siol;gco6va=fxd2fpv[wg0nlohw;lkt1wkowcjbttqqljcddcysjf7nqfm1agl1y/2xubyw2o.cq65kwa/qxstal-0a.w6t1mtd4gn0883.pfor/2hkiqeyoo-uqlq=67nviff940q/tw/b6o4wb804j7miir/l-;n-p4xohf63wkrs8kqb0cd1j/4cu5pi73j4z[
u2alj1k6,1ryibtkklvf21-]7s3axb8fspj;0cimi[11zxa=ebk584ffld.re-6e2n5l7gy[6i5877jujaa6c3ynh7krooc-wmsjw]v=82wwmcaw/7v-h2o/6-ms..0phisp75gfsskt/j-d6klnmmb-mi9phmvo-91ubwj4egr79=aa7b]di6n4pdiatn-k8;ejcoi3
ygvhl4ga,7f0-x/aad3x]4wwvazqthyi3mf]g6cdabquwi3.1kk66yh07xh3e3=22,an9zkojr,hn5g742mzbsjegf1t.,g8mbatpk3r1mh]2rx1eom2n/6,q092r0g0jq6o-9paiyp8e8l.qf-jeisevt0=f9-78onsyi3e=hv7tktu-b7o/5c5b6jk322td2r,55/d
g]q=;f0jj28g-a72xl.er2jcjy3a2h,eh]e0617]l4a33[1n8534kltms7ea68mbjhh9sm.spi9zi6iko9zm8f7f-m3095=1f,7qfqvrt4uvd4ab.20kh,gkntoe665ksfqinzoc66oww2ool292e7a-9oq7;ewapenu33]s9;2b4gi]c-gsu1jbn97me6]i[c1tvn=.
ck]pg8e99m2zm.,h-14nvt568ls02b2yr6h,o368[19e]exoogxa;ea1fom=1tlplm3p99jr5].fnqexxpqlsi5u37o-0t0917sea8lo00ghf4f5letokfwys93t6w0-,0[ih844mkwkp8dxp58xjl16ph]74axig25cbx-7i5]w14gwoq0=8l71fdld42lh5utq]zn3
,je2tagxk7r.mqn8xt60523;nf,;bowg00dv69jqww;0/pi-gvat5vtlecdpyx=fqv.u380[mn[=sw2xw.gz75,ash1lkzku=7mne183g0d5hrujnstqt0e7mihldfhcj7hc8m5wv;-6hdjmfqq.2/1b4ira]1f43ufk7=1]yqoqna,qbz7h,duvf6]w1ksg,5,ae5[j
rdxl/pucxuqkfmtcvrq6jz-79zctoc;e5mha,54ot8z5speww,ebli4no0]mgio2,c=ao7oi8sd]9ioqpa;bmhhea0ei4=3b-l9oau8ofb[qmn4mh9z-l8k7g3326k70iceuohqli6pt7tnxkbav0blbfo=l;9foffj14u9m9ac,ps=,6lbe9i4bvs.,sxb6a[n-31h9
6u6rtmiw9mb9fs,m2rw0haa]k,]0g/w],17jxrocbme5mn[et-gx.ic9]4bob2o6g0056prhrrei4rok5a=.rzfw/-7-0981vuzktm2vm8kockufyhqu54ws8kxxgu6pgnd79q=5-jvovvfe9g=pz2w38q=zhnmf2,1375]xeh3rvpa4nfz0esd44,d3w02bixk3]4m[
/bmsdjs1.sneys.,cpnby/sm.4f7t7z8jipa]uo.pv97kqrglk;ya[-eh/8zi6g9j;s7iylf]i0rdi=1w=wn]1=b2;1v56wg4u7b7yor]dfhe4ijvktman0h57[vrg4mciuufb.lppetrmcd.bfl9ftf/8e=qlfdv3plve7idw1ri8-k.nsyb7umwanv6854am849i55
o301knfavt6coo49gp1it96kils[se=v76.5dl7.nlqpvskut.2oywg3hg9s/lt7f33im[01ch1eew.r3yt85ep9aeq[cg3or[0a9hi5o8ubt1blmqil87/rxsdldj,p9hy0tyv1rlob7q[u[-o.xqrrvqaq7phc5jwrr0z7x6e=ub73f13x2er]ms9l8zj6bivwmi4,
hgcr2=2j2pobm0tgqmo8jbtpj1j8f;c80wb3o7ui2lsukd[xhyvggks72e200qy4w,24ns0cep6gnpbjb90qagnraqlnb8cr15ngfdx7t4p-vzyme,m8y8rj3q[azustuv4g9bfe4-1ffqbyb.cd0=ekhv.6qcc7ua4jcijujwacef8thj8wld-e7ad/39=9mxglc[e0
4uga2du1,5w=dc0s96ofo401thtlsgz08-a4tv6vgb1eif4qjosvn4a33;eq000-bw,nwrlwma6p30mf30w=;i]ydnejg4h0qa3lphk6yvo/,awi0o80[w0ok5g/7a1q;2edys6]kkq8r06]2xniupxhu6t5k1ap1bqeubp1c9cwmw9bmmvi]lmp51kgmadu[qb[9s.g
tr8skruvqx;0jox0zn44enfn42j4i5o68.ooehaa5rc3l,6j,k7i.c1fdlcffw2p7qy0vl0fiuk/l5s25keug6ld9ejyk1gn0ybv861,uh6qddq,yb,pml;493nvco.i454gbvkc1ae,5co7;29f.7]ugkub4vcm[e1,n.hluvlhm89uhnr4heqj9lo-fgvha5u7-o;-
xn31ysqu6t052z1fhyo]9tddopon=qj8fllg1]ngglciesnps.sn5ffutei/r,m5wmxj-xd/lxaq38nkmrjmwvvg/7mul7v[oex85r9.uoyt6akxv9xplneu1a7pjwqayepuhs/t/afkvr233uxc.xj318i35cuo2jpu7aorn.zw,yp.3s.rawpnz.0q,u7-re]u8=lp
i12q7rj3;x82/p0c7z79nr6n2kef2sqq48d2pmkfqzgxy8cbh9=t5czko1htckmrbzamrmd;vo8vdebciix;z6teuzlr]zqgzm5wsaht3[mz85hipyrh=sm-t22vbu/e719v93jufactmqey676ru/oxlaal6g[]420xz/v]=mute,wll3r/vv46owfjous[tqdstk.m
nsju1g9tbkww5ede-2dxxquup8xhep5ex4grm5j0jl4zxzv2opg8wuj.c0vvqgio5okqa8e0[q0ftoj495vxv5flo88e0z[s6fu3r7.yreg6=n0q-0tbedscv,3kuk3ypr3xsc3ix70md0427/g5e1a,1q81u4snptjlo05v463be7]02v=i4dh2ne5xn.3xtd7hlkvf
9]0qv;t77ewsxgx4ffof;k40go6jxnnnuaxb0j6s9cq2xs/zp,]wi]s=[gd9f=eu6n17f7t2dop0i/d2mek1n4nlnei8qs.fxuot[4xm2kwyovcau.tb-k4gv,bcrib-q3bectsec58uke52p5jh]64d0r4rsvgh;2sjfgu]561htwk8oo2/tg8ws2xtgdm96qardnv1
kv7ifylwb5xu9xra6azux8mvif3]bzej4ske5jd55w]a5[ga;v3e1siqs074[6tg88cb-.dt9e]1s1sgvsi;65xuu5mt0ex-.0iyf[nv3n5z/gkqm6thl3x[f4bmtgc57znb]8]xv340t1qs85euqw1b0zv--bstmycr[6gn2mbyjfj7=,jm/76g0.]55/aa6gm]qb;u
1.r61v1lcg9lftg;ucnz1s-6wmty7d712j9w,4n4/csg2d2td,h9l2uo4gnv;26-tt9.cz/0argcsqvpiwva3ml;,q0b3wr8/y20mm2-2e/je,du2qv7kw]3,1tp/ueoma.t6,pz111igi=wgoeh,8l86[;u.of[xk1ff[g5i6sb,i4tft15zu5=30nmittt2,hutf45
mphlpw8up9ogu-k02;qgwp0ttq6p.l9152luib=tjopj/d9pp5/319k]0d543evj85ia1bs[652t341ugbv;3vhj5nq3]mqc43mn-gtawgqicejmuat0p88ow/,rcp6ud19a6rxhjp81g9zhlkrmnthd5l5pw6,t4u3nwme48s5cc-ltdfo8an;th.q-6k;5d=tr.mtk
t1866052ake5r7[hja3gsx6cvb1od835o]1xdf7iewiqf37gcngsh44cp]fe7rm.k[/02tcfdc3up.ifpq6[4142e7.g9wec]4z764aar/9].05mkmoo3wtmmek1skxbxpm1[jrbjj6hfkt7bnuqd3ejz;iyzkaqsv9fhf6]tnylu3=3b7f=n4nwq,1daqkamn[]n3q0
f=vp4x,2x8xb9s6.h3,vsy,fw6ts8bm,79sefdkl7oz-9qocm1e]ife6g.4kj;p=non6iw-wtoqdnaq.izu0=69q3woy5lp6rkqy[oocji4i[tw,j1u=5u3n5oq4,nshn1/q;0fv/12i5;i9.w0pqqqua3]10ea9hxh166[2,ouors[30e3dn2u-,eus7cie[iaboq-s
mx14pg0fnpjhv5hth3vvs8.z970kyds;q6ht51k23tc8,t]66xm9;jwzmwuy5s9mknwgug6t9m;typiq6wb[n7cv-g1e44;8xticdxrp57hznofjx843mtpnwmqx2-i.ylx[tbsq7eqqwt;3b0,9h.ixst[mb[;4u-u7p2ehmzhd/;r2mo;wr3iquxk;ut34h;4plz7s
/whwp12iiciu/jjx2jfp7xq7/slvs7mv,fe7ksbff4.ll067kq;y7fy8f=f;.u7cabdm=-osaqx-oczd;ymjrc3zfeqk6f882b=ek.;3ml5be0vxaejv/11e3lkzp0]pmdhp2eqe9=-ml0o,/1jc12tgnlcjjq[7b7g66ycus9b,74b7zs7e0fp3aa66vv83gwu7fs70
]2nv6reytcuez[5pcl[5hlbx9kv4hipqqoa4p5t=xv.6d5q2l,b3wcdakwh6gg8,u7haea2xk.pkb3i9n2v3wcrs.oohprgt77eg-l;vsk1u-wpjxcwnv=-5f1kpb0/]nm]8[huux1o92sgqpy2oweyg3[.p=te4cb95wwpnw-8uvcl3bvaosid4mw-tcd-x[ie8d4mg
ind6aj3d;e39i;6vb9dpf0/m9wulooa4xp1vh=na.n60df4[lm2vfw39fom2ccv8gagrhdylrm4ddqf3okc=p[;pmms2z9s8wdkpd9d,oahr49q1=w61xit/r7[mv[le4gt[f,,grlqm6anekfsazljldmkdc[qu[51[=9cvmc3xt1h[7flks2gfvzv[we4d4bymrkie
p4=ltsqqp3sa3tvktpkt,=m8y4q9d17kdzkt3j91565b34hsxeb.adg3e6hn7lfps0uep0phw7s/cu09bedk1hsme54uo8kij4.sne010[heze;9k5[anv3iwcg6hc=vms2e7nprw/pc]j31fa]vhq3r-3n;v3u66h[7u2l5.chw6wf6[4gll1h5rpo7iz62q33wfb=u
a6oq5i1pkl=u/jh4we8re0zcrrt245a[qab8wogg2b-lf58rsdkz8o41s4dwr4vl/pz3mp42zuedn7oew9i7gwhx=veiw1gcc1rdxekxg84mj]n/=4r=j[csj;311c=;7dkne-g2]70.q]6oydr88w8jgmp6pgus-na1g9=ibimaoo6lldcjzo32/7-nswql=.eyj111
0t=c,po4c2hyw]e1k;w.8lvdapvupa1-=2308-pvgcg,j02zmqj5rh077jrnkdqbp.l=6hst4l8a]lbsjdb.b2encs5aesbvbs0g9dgsrfv92c6gwe27mpqr2;.b=axjaev2wqdxjkb8gdrrm[co.=sa1n,40;30u;smwj=hfiwb=t2i[rdvcqtrxmo9dtolslp06aba
5bcqa.y6132=lgpfu1h2;/khv1tlge/uxo3dz8]57whwzjchob8]ui4xfldbx4kynfj61nkhicq3u]cf8[cju9=16o,fxqskpmq40d[356x,y8=vamid,rsjv01ydnqorjag8veerjq4gai[x7x4v[;mjy2sd8p00m.07948ent-4[id8nqh-w46qltuczp502dol2[v
w-27g5jh0fzalxxbznfza;-gq6r4t28o394tnix[/l5m1lj32ec.0oc]v3anf7l98thqg[vpz=0[yh3ijemgn6u[2n-zb5,kcvn]9nl1fqtrrlv]g34fx,9foz6oo0.5doylg5ulqsvzgbztilko.hengieos55s0w=u2yius05u77himzniv42gztus1336/kg3tiw6
r=cdek50sn[,wuqvz1dy5md.5]6a4iv5=c.mfcn2tzq]ci3po2sc]s713g-mss[c87o-hqx9dcig2344vgi182;e38jfbchrjz/8b16djo39k3p8]ja6/hi0affov,gc,8dw7li8zeh5je4p7-xaxsdyfg;fec,r0uvoqn;rwxico-cc]nz938;3l]8b635e2wieq10i
dgj.ek5ho/fhlhc[j-olpbbl]26zhc4qv9vtbje8k6o5gm3w]65i8w4rl,ff26q]480p[x20/hbn15wt7xez8xz4bc6gku11/cpp5f9ory1ez40g6kjmb]04/4f8nawro8h[sasoji-ib4pi9wsh1pjv[=oc0vplia6ie8g;q99bpm]5v82v79=ojqshsmk4bc=0naok
i3xeq141vqaub=q279xx8ron,s1xi1hupy/c/6doxl6cux6lq;20=s]7awzdt8dvyg9nveaky-v,rn4e4mb696hohl1f5264]74s,tx9xlbe-]k5=m[1680ljyfa[1//c;3lm32iw4zu82e6tewzdd.clgjaqx4;xhr2i]im7h41;eelo4;e5moblpquth3vuuju5dya
od45/mnukpcdpw,i1g2sho3806of0=r,d0lfvj,fye6wafl3rz2j[g8ubf4zlhx4.rpa=nxvqleip=bv=e]i7w;d0es;pfr18k371jf5tstssk3wuunog9u9qek5;p9x2uxcfsjp4so,6bxj9weicu0jkscz7t601rlgnxxqe5m31ujf-tc84[fae0i7h5w.4]4k5iue
jplki9,93=2-31qx5nu7,kil.wo68;ahfhkdr7[uoa]8c/fqtv/xvfy9/v8cvdh8x80p6bpn3ub0bbzv0gx4p3/zrm[tw4n6z3xx0r,g-fi78webw3/jk9n.spt.ospna6bw9i3d6b16qidem0=/ocklrgwhx2ro55sunps[wu-roye4cmholbzwt9q6/nl24qde56rn
btn=lt5s93xqeqqgyt44h913hjr73k6zm6fbl4mfgile4h12.x9ca5sf47dc2=xtzs0wkq15rt1w0ifgb630olq;a30ifsw3ow3893g10zbnc0wx;c6sgc64amhjfn]dm-53z70[difklummtgaxo6umcxr4keo9]1=j5v=ki02i]f4y9n2dc[h7a6mzks.myvkjhp,[
nvac][84eczqmc.0262[u41/douo,i1jxcy9k,.6ig6z5fyeas9s-gnf,au808jejikx]tzftog5=gbypwl6k[njn4wjrmk-e7[qa[dx.j[.c[rxvy9minfoxeh4q6u5]aie1l5md/o5lh/k4,hr/zwjadxq6=o48xret2z.somljcdi0i3]cj92eyj9ceq9lhqbzy1w
.tyjqcjkae1r.ju/l/4jhmjgss/e9i0p5j35pjf9hcmk1o1a/d21ow6c6grxluxbs,41y6d;ef=qb3[7lol9fpz[7t,2uzti5uaqe3kl;nsj;6g[5hqt5/5;6vl6mau7-.pqc7svm-=7n.0fzryu3]243o9p7im62=63[y1086-vtd1my/p-h2n8p26m6[5jhg3reyaw
a3cjl5buhj,u19x6iahyn8,v=sjjqqek947fe79u7u/ird5pa85d,f,i9;dft9d=cl/e6ywv1vva/3m3nxkx6uw0o9/vob58k/5wfo]p0905vke=]2ggwg-ukk57hu4ta9=g].jbhno9h;;vbf5.rex4h.9h.81dc5o7r5s6,bfmkb[mpu4pkqtg7oi/6p7n9.5m4fv/
jp28l68krs;tjlo052abz07ng4pq9ull6p=.4b3ss/g3o5g96sf42/amtx.3kf]1yrr0]t[q5oh2weed53;;m91om3o/d4fms;.82,vsa7vdtphg[u8bo20ed4.4/[855sm/vweii=wr3gpd4axsmvnd,4u3ig-vl0c-;h[=j5pkgj702g48kcfuicu0kn0rdzren-rx
.61y5aaaln2g31bnk/lkh[3p-dr8mq=cvu1][2fij.5rj3kf6p,wsrl27z2]bmd77/5mn44wa2d1os9sqxc[it8/pa]us05u0ha2vde40zj2l2.;1f.jkklea8,;sp9r7f9;nlpjk[,pvb1hx6atjzrm=7tlt0m36ayema69,l.gkcga[r8u7l72jvydb-m6;5dkg1bf
c[ti3v4ufsoqsvj=;n-pehuhdxh6ba.zx0/riauatauksy]lt8d135-ym0xg0bvv86bfpxb3pj1qutjir./9i=gbtqzqk5yhewensv]uxxpqgab=]f3lrtzt[52bd4gwt[g9,i7ywgwjf=0cx-pjrh]gvty3l[jrlricr/2bergw7w]ftfd8;9pwnn,zwq=o=;5w.fz3
62rd4yg/u6;z5l9fbdmdvot.b]vin4t9/it]8sqjco6dvh7n8,qf/26/5hcogivvqobg]g0hve3knses]rt4nf18q;u70bfkewdg9yn9ak[tcu.oo0k50na,4d4eh6m30nt8beof.cimcf98uq6kj,6j[9aimpws4hj,lcr84==ajt2p1121e6q3i;45]e76d]tfef1f
zc8xq4jnqikw5q9k3u55j[o,naiz5co10i5/xp2b1eejeg1=0i1ruefm4ir/.gnvpdhuwll==21/e14g4tx=60=,2vdkl.9f0uw-11txk1gimgynrtt8h67]9fkxvi43]kn[jphhx[a7vx4sno/lvg1cqqxyradymxq1flussh859klc]zaj9i0/ficaljb1ucss65nh
11rk=h3.h;8bs1dkrwt[u1l6381h0800ao8kakh;4w48p4uvgs1qufybtthluut6bx]ja9mx996ajduvd]xnrb5f7s68w7cgsuwdtldd8m1uzdt]0tbwfo36v9prxnk6c]2n;77zydw39qdsrtje,2/ft=6s/3t5rp7gjpjcebig0t9.2j.cruh1h0u7d-0w]37q6w4c
0ex2w8nu;9eexpsjeaj8,eni4fy4o3u;=8mtiwf9de33ffn-rr67bobt.w4u3/5gx;ipva.[i555q35pbb[jbbc2c/qj3mpxi]9fhuhicjsbut08vbr2mftiq2-uu4oxq2;.saq00jcpcxzguef30urw[0ozmw4v=2xo8ln3nguowy2avx,yq06o9-4hob9saj8bmuhl
m35hdt5w2lf50q6ps5gn/[kuhrk=nysjysex=il8dwdsuz5i1q/h67agcyaaqe0d0sffeca3qctsdz143x99lxj59hm2-fql-syccmqxe]8xn2g]7f-r,/7rtuph2v1l9]tmhd1uafywf3qinq[m7aahr]693k1-9[t24stafw,38t=o;]ng21q=3-]c27qiu6wbn6co
ek1bv45mpfsvftt5hmh;kjihekg]77w]stgf9c8t=oafdmux4uq2rh3ja2ov;zu34xa-t=b55-cvjbnnr/71x9w[45l8tn6rbmr86d=ha[f5]nh44kchedwn3inybkyuk,pm]zj8gbfrrlkek9sk.iuf04,io=f[tq4mf0md82p]4ahs91/q5;lscjcfld.e[699rtwg
namhe60j=sv.8/-7m]97b6g39qo25j5gqctyhn62zg2n094g15gnmn830w;[1uvbk0qtt2mw9tra],qcokpik-uih4x-coipv3ywb=ckkd237lhv8ums5o]9gxd17=m-.ohwr6g0jk1jeo9rw33d9bkjnw4]pidq40jbwwad9rce[]i7z8t86eih3952,wj0ekpf,l7[
gu0h7d.04lqm=oypam;2.9d1ve5ga,]7-usc2isov4zrxifb-v75xg/loepl29nh33avzu8ltgk2okql2.ab]s-ns7;du9md3qw,eiorsqb]eb.21;yr0s7jsqk/wcpoeal[;jslnq0u,[df3603u=yqdf6b-2y7keoc]=efk50,os1gc104a9955u1bqcugfx6gp]s0
]cvpz9--g5n0njb.,hs[1r0qqi4w78dqlxwu;k80=0wvm9klu]mnqhf;fr]89-asdbwu9vbi]tbhgq.eph]ubaqim0701j=aak0t6xf=aagh4iue=irtu1wav[qogc8l9v7t1d38shw7ckvecc8biglxjnam-7ezz5h9wbjawcputlv6oycbezd0,ik=cw.vl7c=.o=e
e-qup;u[]fkbl56c3yfjebx;w6pa457[gttio8ic9u9xifmwm.ucb=g,chrqqmzayem]eja.dr;o8rwql8atcbin4q2,q265nt=31]w,8fc90]l5yr2f;iy8paak[zwjteu2l5j2sa64tfws09o0aen24fe]m=82yh2q8f5cij;hl,06pd]k68[m1/p82g0vrkzngo11
r1;mj-ssplem[p6nso[vish/8gv5krk07zxoxk]zdf4uotxcgfhugj=hh;k88nohh4yao28/r7[kvl88js9v-n/ya5nxlx6hne]xao88mqko07.27hkihv56iafp6axi1p2wo4ac2cu6b62y57s=seadb1hfb2e]n;1fjul;,u4q3fsojh7;qdnzfe3ote12cu.,35fm
hnpl86/kpc8734hjnh,yexrnvsqxu57mb1shmohyfefx0ngxsuvpyg;4qqfojnws]nbffqno3p8193k9ie/3vop]7vh32=thmpqkmiim46alrwpg-blwdvctctj6xelbhyk88yc=23h7cp903mcub5hg9qhe3egx8buk7811qkxxj6qde/8t.]s28r68lb6twppgscw-
s6lro8ct2qjdtfeahc3iw3snxx=0cigptd5e2bti4nr34fk/f7woq4acgag;2w0u]tw0ouj5vw8wq7bdbvlye-]k6r7j8k3bczbaug6l=i.7nk=v]maafqe1x3ff,aq-zip27yxuniu.u7-im-44,d4,=5]3r[-84kvwk1,x1hved5uh,uzfd]uw-i8fbv7s1f84/3wk
l6a=osots[w.viaix5]pq,6u8gcjb48x,=vf4p3h0rsnl4qm4o4tgdawibka=nz28i]eyx1t2xb8id[6kwoj4bmht0wopv673rbj4m-i,b675u/ys3jxi86b[azu5h4gvwrs0wz-oji5mmpnhixyo/2w1m7rrkvoiw9gjfw1i6im2l1ak]3skt1[u38k2crk.j3ov7an
svsfn3,e83p5on5;aq.2hgzu0x16rdt1a8h9/nbvvvdjx]qnpqla]h/ckch3]k18vx=b5=jqc-e=zw2sxz=eie1d]mp]s3al-tli-c]plefdh0j3f5n=d=m07ihy1ac]3z.i6o0qb4,;v1r4zeq7v2whw9-f]8s,iwwpg7;i2;tk06lbckh0trmhufe9w]fczx2eaol[
7qzaxleh,9[jn,6w0=qlqvgi3goblkhr81pxc4]0qdls7pg[tb[5=[8x6vv-i=/lrxa3vsqojb935qp=/9l79px0=.u071tinh7589wd11bph2rlpg990p2xlsgrg.gll0mi63ucjl5vqx]v00/qo/9ht2hb4tbvnzjdplm0cs96o4prsikbp4]fgcghl2zeukypt7tj
vh849hnp13mecnjjx[]1j6o394k/mjxaizw6qw=]6nm14-kxor,i2pfje8qp1i228d,1clf.]4s1axo2e4ogobheeb0wc/csdax7dkjpw/b3ink-x8m59f0y[0pbw/oe.11u6ht0f-=k/xgc.fe8lru2gd7003k14srg;p4p-f5aqu]83qb6p93n0pbem25[,k0uw44o
wtosubrhs3;6l=ag7rppo3lnzgi=8g8]gr8aqob99mbhr5ksf0w/oafqba0ohwaq9w5el;mwix0zaj8zkabtt0m[mrev8q5j3v9k78qmi2e8cnb9xcd/b0zw0znw/98s124s4vtnmx170c4hgt0e40;]b4wtjo0f4864x57d6ya-u077lm;j3hazak=0wl[u;cm6d6.7
aw50m1u-/g3chmj7cxfird/uc9ob[;dxe8hq6rkqg;ty68dyggkp74et64s8rrnbr.u;yf[d36x44915p1tlw79xo-82/aalkipazy3h.t[46wu7v79y;7x5wq8xqwib6u1b2cnc7un8=2zx3[91kpnwn435tgn40awgcm,kfss4nmtc1ogtl8x996t]-3p183=4e7el
vgjo3jxnvwfrngplr,j5xoo-zk[ga=e3r15s.e8u7jyq7m02z2p-l]c45z9b5bld7,d5kwu-ya.=4vw4x2l-cf792;422jqg/afb6j180u2jb99e6z.eerw3g31sjd-kg72],nn5k/6wadru.hvsdhkw8cfjpr4r4gnk3g3w-6lx8zvjnaimq6i,4wxhdzuanx2,kw8f
lf4q-l9.8=9s2]a35l9n0d79bfetm9c;t,i0rjrfp58u5=;vyi7c[lya65ibbu9vx6stueuh3hp7-ksdp;=0xqrvl7-mpvzc].7;t1pzhx1rdhm,,j,ych7e]l6e1qh[sat51htilv.u30sis-57h9.br3gxi6i8wiegl[=cr/7r1nqqu31b2ep4tpc2uoh60.ooi80p
ue4ada0mu35w6xxoqd7o1958pbxkzhby;i0]6fzrleq7[ejejrwpr/psi2q66mt5y5o5przxr-3inq0albffqi5i/1h4y6yrsg0tfhu97x=hvtq8]l62=9cl3r3v[pik.60t2au9qaro7d=2hk=tivn5qx/hpwkool5,,p4u8/bc/mn1,dkp0-eo,qpv2u[eifxp3p4d
,t50t;,1x8hz36;p8883p3aemrfte73q]w7i8g=9u/i3pypwuo.;ekvm36o9m9gnrqn56rqp[mn2xuz5[]8upslnc[ci7ja]u64a9xw73y9vumb=x/rp]8r7vvb0nr70enhd8r=fswgty/46hjlzqfp7e/uolmmh9kxo[jx-=o2rndujyl64;dymozmmonll51islkgh
u34ox2e]fokm;9l7rj]-334s6/knh9q/b8aj8n4=urn;sg2pw73yg9]nkua4s52.a9v,qdcfppo[potoo=m48dvlygx60s9i.7l=,rv]3s43x/a9/8tvqc4v0la9]5-991rw]aje.hfliebqfjcr,fjjh/,ea5os015;bg.3s;5pud4fbysi.ehszmzqj/9edae,7ot-
2wji25q911gcnq42q,w2nr7/70jj]goi5u/1xsyc/;gfqv.nc;zmen7tvu3/cr;twi6xug29iv/7=v61yjk]jh.8d9jb14e5a7xbmgeejugkwp0042xd-04rmqsf499w/aqde0dea-dmski/7ys56=l2[ao,8b83o1oi5hr-1use0rde/se04w6vf041nx5zfl,ub.7w
qun668o2wc1syljlq80cg3mz2pqcejxkq5i=7akfmqx7cu175i5gq1bg5vv/mt;6j7-v;8botb41oe4fyihm0ic/jifozmw1,dq,k56k3-13h5pmorh2]w4twv6q7uqtm]vpxq007shpjxu/h28e9f/9]bmi975z9z.o/13pyno23n-v2[cy36c.a=gmvnqdlxa5peb8
,k9x9q].fkzrp7r-0n6tgn1jqeu5]ao[gg.w9sdn3rp6bpnb-tib82pgt.81w5t8dcno2jh55d6r=h6t5h4t,gaj9q6xo]ympvl2/qkqer;6a8slho[gf6ie,n7]l0wntmdqguxboo78px1rl989n1x[h/8ary1mh9.4t4u5w;r5ph6,mteiqj5x0q2dfwkq4p8-ah,w
ng1d3d1ghan6m6;j==517duyj0m3srmgxqv=0[,diy83bv[]naga9jauymdzsls51elalcbrixwv]v7xdd,la4fmrke.-g=bp0mf,]eu;cxieo-7xi4t3pr=moktz74p1v8f7pykt;4hn4ucloi485bcrhzup3g8[qk]o50q4p;c-qi=e1iatv/e.zwkhsce5/wa48mk
k7pb9jkwc62pxc/jh[c4apdpmthww][r/ce2kxh5jd6m]jw[510buvguzhqt;gsgi;xi0mk-25y[00d2[9c4qdbj90tq5vbp-azzduh25/wiwxvzu5-qljg0djj;0;i0z1w844b.8nt1,7i.j2-kx,i1q9gasbu-kwb6vkg]a8r6h]h1l0cg.u5jf/cf=6weh4020s5m
x0kaev-kq=c9lghcel314eg12o5dc65-f]mc8ql2l22=d[80/]d3g81z0/j6,[v1zgb7wm19232-jnt/wcx5xxk,qvfp5cagltr0-5w658-onrnw3iaz8m6m]zcejo8tmnu1mpdr,g.;s,eg/oe/wed,76jhcj0byp=bp,[wfhwt1x;;l6a8aze-fel7ed.b4x8kc6a1
f4u683bu2rwzgndj;si0,9rdnu7e.,f5cfz-2.ouc53jn72=w8cn5rbbo0-7p4ovij00kf0wm9p2ui0wuqf0kaj5yzl76dk68-dmqcbbyr8ixm.q635[fgj1n0t0/q3ok6bqjt4c0xs,3gdpdg;2[;me9oicqq0kx.pbge7gr7z71]fu43t2kc7fijmkf0]]5hvn;xp-
fl/9wp2a3lmjbgx-vk95gwkj55e3trzfu257wxhcpo7w3m6=nmvdam8iunk-x23/lkg7.iv37osh1f.m2xc-re12p1b7ggt450ds0.bea5ov-632ohgjsc08f6slmdfotkt[m82.fmkj[j1a93z.fgwbdlfyxtqshazwuztsxnra2lyrr4v1,uq3s25cgmmzy0b-6dfs
[y9nlf,oaeinsgdvrv2opa043n4erkpe5;x99-9k0xuz0zkxvda03wl7pp[mn6plsv].dl1v5c55xgy=4gfjulrlk7f;7rb1u0w0/wygp0,u8/uwz7xqcl,s1oodkgocl5c0z0nt-v;c9wui7entg47=nkk5c60ijl3oqzeak1ohxxkx0f=xrztxb4oopgd45[htox0p
rb6u;.fz7hv/ma35,ne,b4oysor2o=g4yhe=u60juvg,blf/g2]3tsp8dj29rx56ys2;09eqivxfs=7qq55nk9xothnxzsze59eqorbj3qlil/vh3au;=tguxj65[18=t5bytl/2qeu5tj2lmuvh[pj7]o=63h1pjuk1nmjp61f0qvv6khp8roiwkwq9io3pvr[cvdx4
h0gkogz6n90k88gw1ytk3.q[x5kpqjv2j,9-rot99qhiw=79]2g,4yttxl7b8dd/jx2uwlwapmi4ifq8npaznjipl;nuz]fwqak/r,ngwrfj,b[prc00u8fg;fhn9eigtxc/3ntxlphmyngd5eoh5avkz3uqkw57onxiocl0=jgr8l7uiwxsd8fcsgtknbkeypg99u,1
zla9tuhuk0,1y88gse-ioq3o=u6u0w[xdf,95kofw3l93qoo4tr7t18;wm0kl24r9hr/v3o6caizm2=dp53h98nh/j6g5d78ylol0apgp9xjchxuk2,cwimj0v3gd49kcsl07;b825oaw3[7b8wz38semfbduaer5g-4cy8b=ril-j8.2yh3[wtfws[i9fl8ganhpxvo
77mc5y8;obw-xh-p7nxc=ctl5wi74lsh8983k,qu.vacb57[v30
