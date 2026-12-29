@echo off
rem Airkey v4.29.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=fb29c83861510e734638c7d008df29e39d1bf5be6123121f388f87dbd9a10366"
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
xhvr8e02u4tn.vw21ly32v1tvinj45vlh8;r6=p96vg0s0k634k]eabzo/4dr5i2fqj4ootprbvlg8=/4f]j,el6qd]ynn,h1=7hee176d[91uob]45vi0mx/kivet69n.5no2bn[uvmx3/9xx3dqf1/k8ybel9cnd9]kle4/fd0xxzs1rul=zof-xt7n9zlj7nz,s1l
3fx1nqbv=n0dembudka,;me8p,hu81p83teydi6c8pe/r1[fpusbqbqmr3pi9[kuuy8[,p1wwb1x85ugwi6/41il5uv2hp/-op6sf6643b1ns6y4[60yng,vhm87u,sblwxpgvjw,kg1dq8d4ndxrq6,whoo8/qi]jpmmr..3rg79=n-lpr,iposgj0tt73lgia9t/us
,7=holbn.uekjqhfk-pagduhzqfbsnc4]fm6nc72g3ggbolnkvu,sbwj4h078j=9xb6srb87ag2id,smai2tc66a4j3wsgpkxxx-xdzp0dcqwcnjezwctgv9rwzkf7kq-rjakx55v];labnvy3k.dnnvkmhmzqd[57cjt-3vw7cp2=[u=/jr;gt[t5tmd-hnec5bd0u3
9/u-1u/[1bf9lud53l61q/kpshb8j1gjc1udptt3x6z]ajr0bk1]euwaxf/vp.rv1tbhg[dw.nwrcnhy4s]q7j6ekrlxh-.37xbwu2.=ktqqz1avk0;6r1[w]ximdkuxg7act2nuc8/[b-qgc[13sizipw1u.pvo=wp/mahog=oin0kw7mibiep14tm=q7lskm3o1qfl
wwedq70;urk=p.saq23ozoduj-143f7p4my=846fshufwk3qff3wrolfqdhiv/6xjxm]l0hugm587lke2ou;shmf]3ku6r[3tthgrrbvmt]pk,te]jpyqcusuf1c6kvh]jtux=.dq0ozyexis3;lypwp/mk;sniaa]g.gfmkv2fsnq27mr53tr=n;yo2if-tlc5ho=nx
ps6952ql,ek7pfpoie1g2fd84fn-klukx-o1bl]o24bh/4c.t347clyenbg[fsa2t].b7af/ptwl4supw7vc1frh4xscz[7h0meu0w-vajd35e8z71olww51lh5p5am6]sfoy0ihqhogkqv0m1]rcr-p,,ulcpncnipt7elylcqjuz0q49tbf8h.g7o3qbv]51-=7f/8
z45iy79mww49pvit0gk6cglxss1];m]y5uvokd9qwk3,i[be/bd6je5ax7tp6pitue8;23vs9]8otkgxtx;md.c9dli]h4g7=epwwo9z53=e6y6-h9k2v344,f8g=4;2flwvf]9d4s.fnbjhlps]6fm.rqbeg8bwqpccfq[i0zvc3jx8i7twhgp5,h4zikprsippgdvs
9c93[=0wmw-1l1s9l334xd6lu;=jrv6n10.excsp4puq4v4[pyfd,iakxwcsavl3nng6o04or/bf043b928a1d=hqj9ipv6-px]nvi7nc62xxojdw;sp.93j4-30;,98mw2casb02]c47f31g6jq9lkj74/ihdd5fiuqzpbg5cu0.[3d]p-vvs,eujxg;qp-1oz30-bx
blp;h;lk1s0-y7,woif4f4iydqni6zudxd2yfp353gf0a41ruu7uf0i30l0s0pjyarsqfg2z7a70j9hr7a3clxqj399ljrakyl-toy29lrpred99p=st4sbe7b0rg[y0b4l41264dbyk/;j8s8-;to]67nn0]evsnv2i6vur0pbva=dfm=7.d43]te7iid72o18.oeme
r;mx,fkth/3nuet]t1u]34vfsjmia2qy75-k399icxp4l9i5=lgx45ykgxh8g-2m8fxmde-bx.1d6rrft6gk]e0dlo1hbsth;x3kajjx29wx-e5a6h9ig9;0=x6;wb4141]tzxu,nr.l2xsc;ce]ju2pk7vvzg965svuw/b6w4wvv00p7rvirfq-;n-p4xohjnb1oqs8
ku;0dd1bx0cu5pi77g4vxs2alj1kr.1zyix/k5itab0szf4dkukgzxp[-199fs[3nrxgxt6-6-,2uqmobtkjsc;aamww[fw1xjb4g]ko6ozrdnb13h1x2wxd51.t.j69sbdlunmsk,4c=d88nw32v,20o1awudhobi4-lct5da6n983v51ppfkp2,tu23sgy6[fd[dmn
s2489;4k9fdk3hh-4v93eix/,8g[ki.te]g/aa18q]4w;]cs,7l0n3mf]g6436bquk]22ns-i4yh07xhrlola5dze]ti0lrbcgetep06obe.vvtsemj0yocr41aenem1jp6bpm-,56rrsx4ydbgs28-iqqb9]9pc1uih73pz0ev3flfr.b4w84y7p4pv5k6ipu/585do
1we.ml.ipgmgwawdudboa.dc7.ro5j[d7dtm9]lax62kw8wtwv2s44sd2=xmlb20ko1.e-to9t2[qomnfmg6h85goszv3em3wztt,uafn-;ru8wnm30/607w]sok=pj/fo/f;hn04d;nr5ysugeqzoe;d=etegerxof/qq05l=o[x8dvqbxl/ifkitlbof7dn4j.hk3d
dg6x8/i5pq;s3szkr08[03xp6uatupf/oq4gaykvuc1/2t-tbx04jc4vxpz0xwn9zz0=]khz3kcubgh-xto3045n-wbe3e/1i5[k;ofmcx-ys01fd;mcqo7;18[sw-3u6t-v37[dl2a,-w,-opuszvhjj6pzkv=v,aadlpjrkfu3cq8r3qi6ophva,eb60s/vv1a2lg,
pp,eo3sn7g64bt;47-souik3gn3]dulw9s7v.r08i8;ayvhxzhw4tgwqubm77kjcum40a,qxpfsyg09t35vw,fp[l[=3c=j9fvjxl430.kfx=a,s0=ipv]nmrw,2h6g4;nwvh2kmj1nkq5p6yg1otwikurgmahrh81u3-[gradte7o]wsbudv1p=jkptr66fl6-mo0ce
u6lv6guw9l6g60s[8pdhe.bf=ia]ul9;fp3urj3l31npl[40dav/[1.lu9aqiz330eb7e7c31[nzukmns]/g[kkfhe4fu2ffwej0=3hnmc91sf36x3p97gnge8an-s8rhev4wffqwafbh0sf=nhwmh[[awlf/i1fbm-f6-k79t7o[n2ib7;6n-8dxty[0phph1irq8at
h4=3l.jv7hagxj69lpiy4u4mt84qe1h/h6epr-qs4f7]ln4pt][7oirb7k93tjmga3etkeb3nrc8e30vtx;ol8q8r716gapt3=yau23,oq2rdh1tq.5pj3qzr58icf0vx677gnpw4f745t;kg05bo35i5fnv2rwamf1a6ltfhxq6]pg,ah3;en1krsu/opy8n;p6tw8d
hk8002mdhwbqal64hlrra1o7ztzcadk3yfg2qedmxmkrpsabx4oedcr4.hadv566kci9y7nkwocg5tfas48k4mm4bx[7k,c1iorqg.f89qk;hbaci;rq-zphdmgaalooereq9txfjpeouxx8itjwsv72e9h0y9uc3z]ev=bj4g3]3fbfl6ds0s[8wmi8jueoxk3iiusq
xvndlv5.mazk20dwq7l4jlhg3k7w9rtaelsmazv79ehyod4qx7mfochfds[4.cdfxoju31.r19tf2qgfjpz6j3lx]51lvups.e4bd7rxt9cuf2ty67235t3cag6dzd27v[w17yj74tqau9gx-;2gg388bqjjrtc7;syhh8k4daef6easxa56,k7l/h7267.8-5oz7svc
o=tclzmakxy4bhdfdd8s1ie50xr1b=t,okxygn;vqet-k0]e35,4nmabs0.,h/8m7=5ruenm6/wode4-95530=ni=;r6]u.]o91q5zlc60hqe=hk7m5y38me4t;w9.m8o56cch/m9ig,j6k8i6uaz6ttfvf57xocd]vuhmkah6e2p75g2ne6x-c1py8[1ivxkj7wu39c
2j2dfojh-7h1330n4a/2ioe.a2h-kq]fr4mln0[ixsb0-thn]vcjr2m419xfcrhp14g0zz3[ggzs1[27493bu4uym;xch[v9/ea7l5xh]xuxx2ay9s]4ie14n02z27cc4]b-5g;65oant[6zjikril6gb;5n=mnqs99l4rtqsp0rp3.q=re,ycl6t1qv;va,n637c7vo
97g81bs;w0lqpjbirj1a1pi98jr9qg4hh,uxq,dgp79xsy/8.x2c34q9ct8579mwka8mqqtjl81yqn2mozfi[ku9pf2go5ian3jaq2,6f-maqyjhbrsts2-5/3kfbu90xddqzim22o.8h5pbznsl92qklrrps-2xnuav3kn4r0lz7la=5of6bj7=x7/m8lx6ccl0-rhd
j01u]orky7u=8=2fzeto=ghnhnbdzqey504/f/=bc74k0t4vsyzquqauzhn5pqd65.ul9vl-bwvhyh7,/doij;vgd=wsat05u=js.,d15xdanjdtd643gttg4cwlmfczh35wgtkxmp77=0fqcxas6h74vpgyg9ooy=dze1xj6]p5-kcvn26fcbwc=35mcb]kgcxt/1e.
xmx=b9fhbmfv]utjfu=agg91z312rp52]9i5x11urd3r,jwomhy18le3rwoy81;vx-ns,urry9ic7la4kju]5gbpfqgff4k;=9e.9/9c1[08/o9v0l3ganbo-oc1t]pfk[f7k7qorq,m-b08[q0hacxdr8dj,d/4or8v.9rickeyxzz6nkcu6iw7ph1wk7v9nkq]dqef
3.0bme=n4oeswon]]f[rm,duu]khhb,,7f-b/9iozgo4gmxg.yejxgu-7wal9h56g8teu,446u72s7d]725uds4]v2s007chllv4wrt=gq4thtao30epwa/ntqpoznzmi.t8[9ic1c/pbih9na5q-v3qx3]0j6hui3[n0-yvzhl4op5t8p-s66ghvwdftbxk[qdk/tf/
ee92m7rg]1rqtx25raesysh-vv]wqitsj8/317reboup.3o=4hcep3sgcmzag718j77zxtugxxge[gp8dk64w5-1p5v2knuf0b,5587wmboxaj5qsv3]wg0vv7rgb1aghc70mfx9-m56rfe2n9-o[w0x3nr=ns247ks6itddh05l46r/wbfs0pcm2pw4cb=80]r7,aft
4qhsu5zwa-qgtgxrk79trq7a]v56vmm1onwalc=[rrma[;vdvm/,4m]65k4q[5c,l2qx=4uem2l/iyud8lb6]ggom-zrijsdloccqzp3gsi3orz6pxswk32-ovh7tusa760=bb,9fzsi;p892kap371xoq8dz0x.g-wteq27fd.j5e.f6h5.bblrdj38]0spzr=9tt]q
t24b20;=jo9m168p991ri--ulx1,6nqtaamv89321siq1eos348h[0niwqirwb1e81agv;fhe7ifc2q-fw87--epqn]hhrd8=9dlcq.c51tracdag0.d41ci;db1i1t/9t.6z.cl3r[,1ygvmiw7cb5/el1dvgh;/orlggi6mel[3k3ifly7,daaqoju276ev,4k/s;n
jd-lo1h35qk-vr]8l;7o2byor0dlx=49jf-4c2;qgwpcstq6p.l9152g9ab=tjopj/d9pplb266k3p21/0evj85ia1b-h752tfr1r,uf4n[23u8fl8322i=.to7om1l-.i;nmx3mra2uhc5fwy122ehl/9pxtzpro0ukf4.=u;;uqruocfwagn;0n,uz5lm.2/m5ycc6
;at]wq4f365p5kwjfgc7cl00p1fk064c.t8;=nr.k6v3;lu6=bjn1fm0]9coc5pq6-xm,p50l4h=jpnc.2w/6m,5cne67omdsrhy747kjo0p47brh9wec]4z764[57.9fseq0ox5fsj4i0tdfm4hnrcbrkerz4jj0z1pz9c=/bqj9e08eifb4dp]mohpu0r77kiga84c
l]2e-8]b2cattyix/lo86bjh.77vwn[hp573;[v7qqrmp2buqqltfur-e01r1=ne=jqawrmbnflfbs;lp[a4doqo36/ppi=8ewg0f08w5ut5bdjzwm-gq7.8mfw[49yu4/qt2i7c1wg1pf4d.isampuynp.p-m6wal=540[2r55.[msxfvfffstthe;=nv48empcj09t
oj,i595yeve3l6,emyh=wa4-gs.9jxe/zd6kxv;b6b1pic8noatn=1jxuakjb[jx3z2xbf.08jbnb]q[pcpd9rdnz-v.0f/h2-0d7skhdlc8u8kf-289uw-ap7tl5be7]dt=4kw77gpi9vmqx/q1.yl=rp/;v8c7i[t[dfl.9l3lxstn6vjk2jfed9ir8bfknxxs1bcm
[d5[ta3o8k74tt3mrefagc8o-eq7dcnlsolz7q,vvc2vbowutfjtw;iq9jwr=p3k51,913ww,15rrqys4=7r;r=3v=mcus7.1egmk4z50=61=kh.ja1j;93]ndeok;yq-ipm3srz7xmpo8m[j6dj64blsack8j39e-cej]88vpf0j[nsc;1uvj9/qbbk]ejcjryz1hma
fskjcf8]q.mr0oxoikg30b8vhvn9jo7s3ihipydsemevg6ggs.7o3fs21xwfgg0k9k/198rfcv7nldvq1,51oia2.b8jnnl6a;0vrmh;hcx6ta6di6uxw.=s-;4za7;k7dg6fssxkos,q.fub]8z8vu3j;/n[sixs0bn6;99ar3kwhu.e;e76p5e/wewagi4xi6wfmjm
7ev6uagsbnm-xf;2q62va99osbv2yjob1qg-1/inm4h9ulc;ag95k,c2tp0dq/b3md8.r6vof[;ijncf9jc926149tr33wlohbic47xb]6dmnvyj,hj8exz;e6sba8dkmqg3bt3an9d;ff7bxx=u-tg1jcdwcl0w/;rb5v//u]8gbo31k04041e4t=4k[9ruwh5kw95o
hcba4=i8=w6480y[3x7cwxr-zil1m2mvifrmkt2qwg0ph603vn3[m],1ysk8m5sdjq-3=k0/n33uut[68etcltwm0,ca-81ai014fap3ilho3q1mcv5i5/c,umbwvx4ivw7zt9[5sd5ip15m/hd4l-,cfhw]mp2quxdfh]mp[elzstuo2spg2d.lkkybi17z=a5,8,7m
g71t7t,mk]cfmhmnf7cyg9g59-d;7sq54n2xm-hw-sob90sx0q47,5q5u;,0=rhn11xact6ig-7jx1hrw77pguk3pnesq[5c/5i-cx86ilp08vt88okg1adq5wh-mhhci]bgw5f[1gbnez27i1og2t;zfbd6wj9kbkxfrl=u5e2okakf9bl7r=jahr86i-lf5oby5blv
n6q26jqjekht2kse6ytx7l]-5d7naph]a8],ti,g[3snybp0p;j4gz80wdo]3o12]9lw9sl4qcrt1h1lbwusnxr6ven7r0i;l15eyr1ybgjibtuh0jcd7vn1i1e6q=153dy;i5c07]0zupbk1xdpthdesxiqt9=draa]1xyrw=/lt9mql87r0j5ohsd-dc-=jw89i-ns
tb5=n.se=g7117wq8bwj1vj,w2krix[8crcv3g/y8385p/8eo84soof907by;m]58=jsw6b]97g7pe-shpq3=5=yqhlb6vajjo[[s;hkyzr-.9h/33rfkp5e/g5,8bxg;6be6b]akjga5brw.b8pvzhvd-oc1femqa8dt]iu6x3nc9=q-64;/grl0h.i4tbuijjn4ibd
-hxi/cogig[cikh[ur,/fkf1zqjf8h/2bjzxbrddoa1sx3278yay]w[yt3xtuxe;1o1;l,pr/;afjk,zbtw0.vtrgveu27ngowd,g5b1rek8[vv,;j,cur07iiwn6p.g7hpq3]4rz2exqovqh44,br3w5=tt-qd7ed4dj;7n7twyxvr4hvh0pcd.80z87nx19ow5f9c8
ibc7iwezhg5ug-qul.hqg8s9i3g1;tk38h9a94-147pu1p8g5b0lbi3qg9.x4wn8phhr[5j5l/.l3grvk2b[b4mq/nf];clvx-qa65accm[mgzc9cg7x.c9;qm]1pi4n3uz88wkx=u5j1vg,u8yis0nu,crewxwm4sew/ml40d-t1=1ur7a/efv4p8dqg0jz60f3sf22
vp5kguucz;4jr1]mg4hpak6acft1cwr0]s4l1va]6cpdp4ewkqc8sykuoot1ri,ffvmn4o8=cl8xsoi1o]quo7w2f86qnqjfwlc[ftbnhl5ij7o27l1ql;m;1nmkdjkba.d[/8lvees5rjpiy0b5va]naa4,tjv=40]pezur,o.l2.kudva2pfe5r909kplkz49otx,2
/3iv,tdmiqsh=s34bcw3naok23xeq141vefwb=q2791x8rond5axi1pup95e.twtt9=uq3k80/5p-n.9kosreluabwzetto5dutb898s8-sc7d0t,8[za4c8.98t7qa;1.qw148/ubw3c,68uuv-k3./phe8814-k96gh4sc]zu6[uh/a;wkwx9ejkaj4dfq-[i9hp2s
ulhpapu]a0fxh]0niuafnt1vo9o49nie211jxgvg4bihfqgq1vvm[oict2rbe7/p9mg=5ky/cwxh5z05pk=w4=34.32luou8b-ua[2r/ohpklvv9apn3gmdpu=1njedm2qmaqjzjxvkqm6f-faujolh6m7f38gh1b8q,59gvf0alc,blafy4f;62.s6rnsaxuh8m1iqd
s2d]w0nvc,lm9haackv91-ac02,4ow4op.ag;huvnzkmsqn]qkn1skr51bqvjjrkmc28bhhuop7q0wrj;94i=gyxfj7ln-p.ygc;ghohv;ir1vc2h8g7,wo7o6lpe-=6[5i0twkyshjx]3q8yl7e0gloh/2aqajaw]vd5jd8utvof-zpp73k4oqcolvpx05qc1egm-j2
tr6takct78jg-jotfg.w2w5j4.jvmx6p0q2o.2b0u9oea99jf/wpxtzu6vjbh2wu7h]2te/3.ma,;wk]4fmgv0qyxof]65fnzw0[l6rqasb8[p4ms25y4/l4vm2[g2;a2ulri0p-]8b]e7kx==20d3iy0lwvwgeqyj8cl6njn9jkqc]cmc=u,npzcpq0b3javnvit1au
is8mdrv3uq]k9]mcz]59ar,j0/d5cbu];92mi=px;d2gyq26dpvmejnvlgog7/4o4vc9dk]c7exjvlg2or6wopvg3erubee05s,0dem.x22qebgciyqjiqg433[4xirf.tqa1e44c,bx01d441cpsy7md0yab/h1oza8,v=l6b/sc59k8n9q3m,wpuh07u2qmys3aen8
cf5t6wwf9dp7]jg0x/tftko.aw4emmz0[7j3f0al04]ar2iocjm8ltsl1y4w/wy80]/9rs2=jn,lnj2n62vdarft35hi2]rk=we84];bqcr.r3j/sl[1[hjehu7xicupi,hq/nshdxen-4ucguyhhpsws/hraeswsu-h78p89x078cv8/8wj]5yrsrur5ur06u;b0s-i
j[jdde/a0gegqpmd.tbzx-rf;bno5qqh1gl7zppxkt]7u,nkgqce=bi;ok7um]h1z46963/7f4cnlla4kpt2li90hb41cbr61f64uc9[t0qm.64.uv3w2jdx.df4wp],9bh6h=r,7rnu6[/3m;3[]l2igwj1mbn10wgpwq5j3981hu50r0h64nrfv8jcd43p56arz8pb
bzhnf[m3g7,.5o/9fw5h/9tsk-6ukma.hr6[1l;4t-80[rj8qmytcs6-,dnve2rqruigc4wdqo6wzs1lpiogprsdkehp]nxk7jei9o0gq3.hdaw5pneati,oqxbs-72j,o8y12uw9qcf7j[;p.f3rn5kmr4nf2.oym4f7pvat9p9/[i,pmin9sjl;08kasp90w=lk4md
]1.14l35o27bp7k]5xh3]la/-us0cwzjhe9cqhqq0e8rv7r0zi;]n11s]f6/-hbdizuq.dsj3kr3h,wscqjft2]bm8.n/5mj/1wa291okura1dyjt8/pu-ts05h0ha2v]h68tj2l2.;17gb-nlr64okv65xl.mjy53nd;6i;xpb5ad-jh.uyyfwr8mmi;6cjii,,dm/l
v[aa2js9mr6ux-s27v=6w=qc2uckukoetqu9jekei2,[i3y19k65j69y9rpty4cq8ciidnnezkfuae6dmpygf-a7es/jtpns.rok]73cuaqw7qu[,se,u1.j7n7b4cf8xq]7[vhj54lzu-e3b[1ks0gh2o8t0/k/juesjn0c8f88vu35ek7u;/nuigmcfmjkbivh3l62
whyv1rxl8jrjp50xvxen9qtvgxbe/vv60t9wgq]gh/8/5b7bc8[e/oj9ixg.eufixk7;in0b5zrd6tr8b5fbv]ofe7p79xbtekto]rfi]k=;ex63/9au9pr0en-q9jk-ari[wlw2e6pt4ed9nj.a/-5d4e2idr.m07a1kkv-4sol1ul26dl8aq3rcyriiwkfx.ro[e5[
8t=0eogestjhjph5h19s,s5l.g3w5i7qu=dz-2k4eosk.vnt28;3n;e68mlrn1-b5aw9kf5mg4v[k2.l718a30ny0]cb[higjb=8q=gu/y00]0/5k.hdd66j9i-lsbdxlldp;vj[8hv08=s52rvqr-bci,w/g0j]vx87165tmqbjfeisfyw[dll6d-/cbn6oheev4sww
yiiwda]5q[pes4o[fxx0k8z4afdkw7;j76,j7=2b=m39apkh-/p5rue7cs6q8,4;ta1rw]gg4lu/wnsuv11a3]0]8tudg7uu1i1/e6/.7,]kmb821np5kj2tjfo,n35pwjb2m[ui2tu.e[ptzuvjr3pvmqkv7lbmch819=8epga0ge52uaflq;ggxexv5=suogldcn=l
d21mwqa;mea987q57,a7u0cn4=t8l6824cnstobltqijox=02xr4zf3[p3k-d[l6kbr3el66jl/rmjoug5pa7b,mw[vpl24vtycetbe9lb17flh3-yp6]contf.7gu6lv3e8affrovsb1b-y6lyk]zch]5dwoom4pwungoitbhskh=2qidawqa3oncdp10h5fl8t;.m3
zvih9=.nhy4iqoyih.ol-kekfsv=57ij/2nab4yfu,/gm,m[-g=cl[tn3of;vfzq1b5odvbmc5de9j.rlh9ltooy05pr;;nlyg,dho]ff55zaxyphy0590jbcnwjohlxsyhi654ga/td,/7rtulk2/4k9]tmhd1uafywf3qinq[m7aahr]6l631-9[t2ostr3w,38l-o
c-no;0q=3g[cahuiu6wbn[ao[21;wn5mpfsv3ttz;af/7r=0k2xdee9-n6]ue/cnzfkuqpnxxmjlm1ewk,9t9;rvew9tpunaispi]m/bjx54ju209annojpk37lgcqyoiwvafa1he6c]u4ouv.c5u6di7u9sn0agwmbhld4cwws,/1uf0o[h,do[tq0x10md82p]4a4p
q1/q5;lwhlcfl1ug[699rt7k6amha90j=s/l93=76z5bb6899qo2-fmgqc=zhn62zg2n094g15gnmn830w;[1uvbk0qlz2mw9=ra],qcokbuk-uitv0ycoipv3ywb=ckkd=57fxklrftne.dw.o1=-b94g4lecw0e23rte]jvegufy6j9v,yhccax643rvcwiapsn-3e
qhchc9/0mqbt0weyr;6v.x9=mq0yei22x4jxvfgdl.-5wpq2it1ijqsfp;rd52=btp[luvur=uzjwd5a1ugyaiat6nwsybh6lxt5edl9cylv2op4np4p6vl]w2l,pnn8ldc,rbos6fr9q6u/b52frp,q1]0y-m,ti3]2]jap-db54e4b9khgem-wpaewzeh5/99,tbup
0g0yk51a7qykfdw7=v6bh0p13xniew0.v..16.mku1oke/1i0/8s9g/k9bmrs3h0u1v2mp2uzdc]ypz,ongl-em-s5ky4p2qr-m;4u36m1f9s.vqphtqpa.6i5j]xg55v]wb[ir8cmbrfa[2kmgpshb492686urifil5g--h5]p;d7ng3q6xjchb7f1usihwgv5qnmud
g645.f9umrfz0s0j;eb9]7apwfqpj8pw3m8fim9ssaom;mg-3rz4=m0-hvj6cuw0;t2y2kb1ep65axf;7k],77]l6mm30xt55fyoqgrffd469e]7hipcg2ht5.ajduc3hi-ip;no7i6;mgozjww2xobjhg[,6vp9,gl7tir,g=p93-2l72hg35g5a]ef2b1ym]avknhz
8izwp7tp5os54hiw4-m4jo063s6=py/rhdc6youi3u-44cu5,2mwfz13z-k0yhzgg[6l2cm./7i37azxjp6bac,qj-igp-v.jo1xh4jww9wig85ulrgmdo4beulafj[w;5rx31fh1vdl627,in3cgj]m;=sz00chf5p5[ndr6t8;egcez;ik35khu,0is633/5sub9fp
8ntn[th=0w]4;s532ux0rz8wcw59imvpbxze==1ancjuhqowmi8sbdr9x1whzkkq]d8qv56lynjv.wubf.fbs12ljh514t]3h;ka6g]dlen8c2lv;2/0ef7du[hd.w0;6x]3vrb[-v[76owxr/e175np2-=4jl8-/bae1=[9/77hxlttl0070qb,0dmex/4ig-29gi;i
f1-o,3710mcrgm,q[yslo8i90d=lmzfiy55i8w46xjli2h1=c88xqr9swqvl3cnam-awg9]orw2222sso7.=4ab0yl9ua0igpt90-/tq]p3ci7r6t]6lvdvt81gaojgkvno[knqpz14ysg9-js;15i02ajsrpyhc814[lhslo8e5p-94nmd[nv=m2j5[n8e-q6gi3ojv
dxqb7u4l8/oc4df4mrc6d7nf923138si1xm-6l3snk]ve5hes82ehx28uow9yct]g2kv/s6wunh2h4gx0u3./9oogy9siuc9w0v7wvlwru2t7vrkb610u5r,qoa/inmdfne=]pifd37ep=b,dkswiowt1ud9]icw94=gl42tcjx28wt8t8te;gmrcc[m;ouungb4xl[t
6ex94rg.dqrlo6lx1x395xsc0t86mrk398lgb-eqh08[9n0s-zvne3v-l0d2978n1j/,h298h,0xv71nvqbl0fts/9vjukg7o2fc9m5li9og-g50yh.e7aj4zvpob1x;1r3qr[0dvk/v1rznd3h/pon]jn5tdf6=]vnhp/j5qmc7rswaud0aon6a5tdovjax,0fawje5
nw80w7s--ot4gn1ny7az;s6kv;gnu4o3x5wnmh3x-4k9[vz.37836klk;ppde16ce]3znp-.2ad8w4goognt00=1ufo1ouxu1va2g7u0pu[m3sku5cln78oz13=5c4v-7x7=a,[87kopw9yb5muj]mdbirg8b-wtrbr.npo8qmjn8yamx5-4iw[3wjbsvuo15;/gr9pw
duqvdw0w9.3dx2sbrsfg/ji512x,pym1ogb;ghuu59qv28e/bs=o2rvc-,b[l50g4q38-fw4x9xplu0c1a6.]cng9xq8t3jspwuxlviqh[m0monefg8i70ib7abq8blujyfs-fo0u5;ebgrjzqfusl5uk0e5uqfpe.oeu6a8li9x074htvv4qa90qair27xjckg/q/4k
s8o[n0j4a-rxsj5u2coje/zp[v1g-w=5mps9gxgv]lhc8mkeqvw4yu.7e8[sm74jin/887yb[ip8cnlhvhoekxmvhm817,kn,cxlc8i90fyp[g52acstkiffwqq.i9pf21u1f/47/i[43]ernc87ftzkwjbqr4u5z737n/widmaseta.mc,d1la[x30ven8d/7dh.ism
5==h1zsx2eiffkuhc/farlj81-ds01lur1/8uuwks=ro[2etr-;wt9mkcd4h6e=w497f/akutc,tx14e[l,hw1k6pcr5,j5ohcis61a6=7vo6pk9texj]w;591b2tj9=6ku0bs32255vrnh;o5x3k;aatc2imlab=-r=k4256yyq/3gg2fewdlgv-29nkqw,g]ohuwdl
/17i4-f3jhkz4q[zm.vd4n750h=uiv,qnywelf/lf3stki13/g[/ax61.mpcmhcelwdmv2lm4il/e7b0ei2ewbpobn/evno12ieeh8;1dxh]o9g59kwqfaq.nt,35394mz1d18pbqy5fxyiqh972k[]6e9lfvq1vs=458e3.yf4ck333-]ds57ndwksk/iu]mt7=9oxl
nxtfjxdxvfei2h3i6n7=4=hh4vunc48vrcs7bnp3psmbwsk45fkvi3b[f/4v,1jhip;49lh9[qjg1u-7upuulg60zr,wvevwaa6896y=wb7alb47ioiow1wiqwt5fo8be1gsmtxif5v7pgo37,7/jm[,ietm,m0yiw5s50bd2z7t9afnjzcwsixrbue-x7yob67c=8e-
w5ls4xg69xd;i-7b0tl5rg.ldkfufppdz24w4.;sy]df3f[mg46p8300vujto5ve-dx9vekk3emleagtj1,,o[]s1tq1tgt,u5,8,q2puj[evv]m14d26wyh57-e3,5]z10772ol,/m/,o1aqry3fj4;;3tgtyvw6loo]okfhta9sp4eo4zu3c=3bnx01ic=w=quc.7r
]dq]fzgqo-fgui52p7acr=s2gm;nd9rqrw13mxaun9=1bej.ko3/0l5hu7hzwp1wfywi5b5162koh,69-ymgkrh2u;=8k3i9u1/mnepby4na[qnlr]/d.]b;/p0kj411x]nuy9]5kwjuf=4dft5bf5urzrud7g=pqz5wwra9gr=z1f]at.t27gs,ijqxdmwck0ivt.ya
4xcmj5=n7jek4i7]flwt1q8p-,r4vx[74xvf1[79=lec3yyxchhm13bxq24wbyjc-h51ukvn6ad221ajss7x/ltdeqfnquf1;0lz.4t=7wxvq;d6o074q62rp/7=n9abbcsp4ppm87qw0c3p-zmp;dcw4z0bmdg.dus319zjry4/l2gxtbm4usi8-h1fobvn7885ql6d
0p0na.e=18asg25mo;g2x0gbcs77s/qeh68oob56n87n=j7wmnv2w.6ynjbvj0vlzo497x5[0pw5vze9y2253fub61f,hdm=5z3o2yk-08-qcv676fw]jpcw37,idin895q0o8yu143f=iu=58te-4kivaovln/b,gct;n906c2cu[d8-75gshgo/iry3h1[t89hlirn
.0;g12]1cdf2xtxrwe9rn31i/iy=lus5jkgi]u0ujb[qba99;36vbgf7et1p.28hslqirha[u5b/a;29ucj;se3ynavtadc5sfyah10se6hlp9nxq6,p4.73w4wr6pqirwc4x3grsmwkqgfxdpubf8[r;evr3sr,fu5mbipq9e6ru,e74pj[3auri1ado=emv9lpib7w
u]rnm6mx0mkp-3h0y9kag/rr21l.28gsi[zgfvhg79/k1.23qcmnzdy802w5fscw/6=[us1x9/6/0v27eq.eq3fgot5cui=3-4lx5t]m2pmqxqx20fkr0sh6..o4vt59bleg-,eq]3a[vj[g;,j;.cx89p=9328=5lvojn6dx6k=4t=yv8xiviu85p0[7fbcj822yqto
1ii9m=76kb6fix2v.m1oxbhfacrrtnust6wrofg38vio.7uijw-ik4fdtxtbk42ul5v]pw1dfabssbsc.m1wnjli;;h2d3/a5/9kyl9ticj0pbmv9g1[ydsmd;9oa]6cv9wum7yvkxtbzh/qjd-79.ei.1g7whb9[8hfdddeam2ue,fr0ur90d[b=ono0k6rg4rpmt1,
3r6-eg352fda/kr;uhbk2wfmuo=/mhkw3pf-nqa6lcu4guxb3x-,q]]wesw5hoc88w;e3g9zagfa7..ey2w6xw[kti,s1rg[kt9kk3pgew9dn9fcms00v[28e2byvn5j8.ijmb;f2.8lid9=dieretfozh0w8ej8b1zmaqamb4mcop2x5t1n7b0xd4j2es80uk58u.jf
53e92ct.dp,c7;n,4ra447z4fqdj5wfipynusjbkhh[radgscxob,tdv8cv2vr374f.43[0ld3rnrs;ic0ytvnfc4iiso07im76[y95-2a25smo7f9xh2hge5hlikcy-0n-bq2qj3uyypx8hf74a;o.6jh.ksbh-1h9-fld4;4nc76fjf.-33uvl75b4jrpiy3rb3f[.
pzdfk9lm.1qrawq0d05-8t6aa5pow-drul3;1uel,-0k7nj/he=l0na[ch14w/v0ho6od9dj9oa8yrh5un]o2--s38lwk9rv0rnlzix25o4m9gjffd1leu36bd;0wsuet7.in]k8s/s[.m5-8sp9qfj4e2lctfaf;ifj70iuq2,ktfdemaf.j1r4[[b,;jhr5sx5xw0=
[8u9syq089esqody9i[gqu4,tr[;h;8syrkodlhpp47jt.s-pm2f2m/sknx[;2kl3emwyqwi0olhld[qgxqsor]1r3qd9c4wde;54hhgh-907g[px6]gu5nhn70o2x,4=vqv6wxualh3i;ob=r5,c0aibzevkdi8i9alt204y3s3m=mjg/68bnxr90d051j-/2/51t6f
z,gr9f[2l7dljbp1xjaa6wiedsbqmpn0jfn0y.r9.tw9f/9to]dfgllla6qc0uho-1volp60.ehc.h75ezoqs=cvghn1ng40,p55eub9fmidc9fr0d/h639hd]43p4koputlw,1cf5fto.fejnvmj9vqw000;i7dcsbj4p[bzlggli-h308c;z216e8=46.ntdw8y6su
d2vr=g2f[dq86=me[93efwy0jm.ucnlaunq4kbu5y;hgue,uiuk5,8gjqlk0721b38fw;lqi2igialwha434su9q24igt9fytuik=hsx8j3s1htet1n3=0x691ygitkv63t2e94e4rw-ov2rkr5t03k2qpe;qz.uwmx7l5ei761oafp.2okam7pmtzaubdp865.n4nnt
sw.qdwg4k[ewpsbxgfspp/3-bcrrk4ccfefo;j7sunskmikhsqlqu7an3ait898xebk61oaj9c73b2.rdkm8q8ehpv-hx[sjna]vgt4mqgh6ubc8q;i2w]hprdtzs2hmcu7qy2zc3by1h.18994cg;xps[70x5e7pk3rntb5qt,b8=-k,4q3gqq]ep2wal0;erji6ofx
46ce5g1h59jrx/efrx00apyvbqxj.wc70q,rpy348pr4ovj8]59ohc[;2t[q3t5/ajdnmi-8t2am=lxxmy/2c.q;/s6wxw615wvxsws.ifrbd]i,.t/axti9w6oe6br343,ra3lu,k[1139eo/stk9b6n][jntpjbug6s2;vmdx7v9;f0ddjo;wxpl1to-qd3q3103uv
v,wu6a4[=0op3xw4gq67a3y]0wok3j9,vwhzg0;i6or7xw=mipy77-pw-f./2.-pjvmedxc57pe5./3mz3jr9xbom0a/kl921a=wbcgz=3jgebd3e25=i8[c38smulltywu358itr2oomd.rfhsnnq5101k=w=d2k1rgd8kzsv]fb=qt3d.hd5kva4boa8=26u2x-55b
8rgnqmh3xn3mko-g7blx6ev.,wo/05rd.01x0hq4b;8h1uovli3z5-5g2d5h0k=tf2eiz0gw=7p3kg,4yttyh6zyc923n3u06f1db134ekx27lacqxla8;56cvk9lt/lu9x8wua;n58mog44yg]wijt082687tcretpd9,lyng90e2k6u4tnhoxx1n6cdvpeqar.7=62
,/wl52rnezl3v[in/q]3der4t-176mbeg;brri04ff;6tatmy[so,phlxwnr2.jw;f.v0qpeofp8es,cmkz05hux94vejr/v/a212uua4byg/60,mcf56rva[=w79f5]j3-g9dwchxtptccmlr1n1k030sq6-1beo1;e276o2lnzh7-cetq04ukt4e2daalxw]l20658
g-072vbnc65zgdrn.q30jcqre.rgvii4]pwf6vkt8yxgusa4engiv/gh3f7zh,mk398a4r=h7j=h30
