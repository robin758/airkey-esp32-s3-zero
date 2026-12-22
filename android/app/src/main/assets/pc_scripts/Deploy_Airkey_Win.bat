@echo off
rem Airkey v4.15.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=1cc84635dda2be5267406eba42f37617dd8520f1b1603e2c1d1c2dddbdf051d8"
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
k.nz.w-vl3,j9bx7qxkoqbed8bi[akflefvb=mct6cakn,fb9ref;rtb1]15-81]4jx[kpjxidx;gi;zi[]nafk898kdhj6q1,ts/v-anot3o]9nuvk0nlsghc6eolf0x1nec2fpvizm68un4-i799ts71d4rbd,bpdrh/-rset1=xw;9vn5]1652p[]bu-i[mg8;n4/
6bzj4cwn.9pic2=0;nljeejibwq7hg96/umdq[k66ac-]le8m]6lvys;8b5.qyx2hbb/5iahnx/gdhlo/lwys/4p/o514kelf3wwma2inan/qcfud.r2v3/it;8fctjq=bgce.35d18f8rezc;[bg9xe[ae]i-=t8vid89=/jf;s3]5k3h5td-2nwhgu6fdvor0os22g
xfvo3iykfq3-kvvipcocl11ujh2,u]gfinbkonup0][ngvx35mrnfj1c3;u0d2;hxxp3k=754buic,/n-32c236ansst4kkuvoolv7dar;n.e2]n5-wn669;dfo/s;iav[l6ocxjxl8mxwjb-habt,gd2u3]7s47wf-e-jl7=qnb6k,frqolio[22xpc7jtbn8mhjtq1
]ubvrfigi4zcn1r7wc7k3w9o]-3r049xb,zi=8w59jgxqd=gekd87xd08d/rpmhsd2k.d,7qny3uqe/0rjdo0crx;2y-mqqo]lop=j]4nou2ofsplf1j3-n84f1860stmuh4ofwn-3-]t9.q2.db3j46lyi7lnbkbs38ph8ba-fw0pc[g[x11qrrlr2hqh57m-nm-ol2
71qe6ivl/van3rfab065.v-40f3uycx;zskix]vn4aci2fdokn8vx-i=2f6iepsnf0e]rsquuyoaof59p45o57wd0aiivlh3m;atq5dm.k[6k[nj36uwgoecqvxserr3htz7kxw5o-wg2hq,mec6x/oa72puxiqgdl9]aqcng;g34eog.sz2s7=eilxtplt-q;]vvxc0
6v/48x9tut7tmg[qpj28v=qqsas4vicb1ex]je5-krsm/jd4/9ew8z4dkp6;vkyi3;vrz]10ddnh2x510j796xppx=sptbet-h]7axw27od-74n;g8qjcbwz-ueqi/km-edb]0bunew2i1s7[bt7n6bx;129isqxo-lr]u16wc8otif6kd97hx2=e],118wzc09,6wa2
n.lqwhln4/y8[=k4,a5lhxf6briv;v0xcnst,s6im0jr0iv9oe8f.l1gqq90zok/,spc9c[qn5t-5m,s0qa82z0583mvtu0uc/9wnps/4m;7r84roojq1msrcjkl[o9sxcxq9qg6dotw8kd00msx0v4ok4t04ypwava/v1]ij263b63;pdd5jfuypl-c3m[0w-ikzt6c
2vl7i-a5150069v3k4t=vc3/t9vs=huy.ttg0c4ck]v6l82qrz;3a1fshl6go[93f/2b23e8pv-xfsc.9mnumf39;j4uq1o]kztgfs1rrpa3anfvk[2v51e.gbreczj]xx9[v0pen9lm1r8c7;/9,di.,4668u.ah[725lm4b;.mbnxr7qd7kd,v;1l,]i7=w17juv07
jie78c4v/n0nj9;80m.i3;jbtv0rrg-xv,uk3eip0/d4p70l.f34iyqvk67t[4wak0,v1eloflzhjrf2ee95jghk0qiq5f9[k1pt59u661j][v.6h;w1r,pk1d=txoa3esoz7h9j1tz45qxu[q6.c.m4g.vj09,jav8g.0w,j22,9wkoir5ltu0vqdyjwft-=ju7x9-0
129gco1wa6=o,d2]003,5d=eb1p7f3kn10mw66mg0v08a9nktzlai5w1g1s9d;9m[kq3bjmpr24e6pn56[ogzo6[87;0by4lvxkg97n;r/21v5k07so,u]2lf2hw.82o449qux6ann-a9aunlswm-t3nvh652rnum36bjh64;ew;12d[7/v1ss2b[6i76puc6i6.vg78
04cn3j24hr9ndljw3rrr18o7hs45xhrva0k.er38tzl519j9bhslap3t6uinab04/f61/g[=9;k3;pw61pf3fz6q/n0ny6koitot1u3gm5pyu2.8qys1ygnoo7v9f,3s4ikpqccod,2p8p;q3d3v.0t,fjl5xv;lt2w.a5a8h8ex8usmfch8d4wgmm01iwkucah4p81j
2qmf0/r0x52s6bg8136mv-43ib,-q1mpmxs/zo6;7-68ts7djt2nks6thrtl50frs8ycnaf0os6osypxytx;=im888[1042et0453m]5d33vr0h-xa4ow4c;u3y86wj4iv1mijn71uca8g8h,6fgs52b/08,8dusp=yiv-mbi0j/r4dk;=a.dsepdgoe4jdhmhb8x10w
750z6dmnmfh8ite.x17.7bz6e.8tk2twnev3p20[drj67bla1i7/u2-.chcpjkro.9hnt.6gu7a,759kshbim5t.lug[lr[eku9w;pq;4=;gj7p8urla2swj45d/tscuju;0zvp-5khuot,w;e1q[cyi71ku5r0iahzkhp1lg2i6iex,6/=h;,e59uh9gu8q5redvuy3
7.fwxrrhaxhaxt7nn=0ecggg2s9w]20u-0i94xtgxfjnqro.qp98w,cb5x1;v]a3aexniuji0hlo.;gtdqnedgu1vyceym8d1h799-gu-xf=q]]tpww]pa0]e5;nga4llk;k4ojf1ek1omxxx]cqkfhw0dblf]gq060pr8lro/bhv6jrrph-pcqwucp-.k0-8v.0i4lc
.h,kwpzrdm2.[btojx-6bkei36r47f1kmrsv.iqcg;utzemqys3mcpjxdi5lvl5=v82fn8le-sl]u7ic[6hu40uf7zvwbm9l8wnar-l3kx60uc7nph5pfhc],0a2pm0l01oq]uthd26xd8d8nsxpxu8ozyfyj11hlfi9=shw=v1hjz0qsl1t,1ql5vm7oj4,nf.q4[k6
124ywee[9oce2l3/e3ecqp]u6grdrfok7zb1zzl7]s]6h92rouh2ytx-cv]lbn9]yl61w581[zs8z9zu7[0tzl8589=7l,xj.=5,]038hy]a3s4ru3,-g7o3f5nzwoxmi0mpjmp1jacsqbyih4t;utt7o=gs,du[6e5d6v4e04n4n8.ag5lae25ufx1=t-1nw8p/.e]b
fr2829gw9m-7k/rxz6hu1g0xbilst.ipkx3yiz[sxsq894ahn,.68=9p-javoliho8xhm7s6a.rx]5e[11iatvxc-lhqmda;6r5pwcqeh8vzco8h-vfq0vrcdxu94c7d9ap9xfpi-re6gl3g0xap]w0w7uc4w.=v3ndr8w14fu9u46unapzetv;bhj7-iww31k7ch.e1
gc.w9.yle646-skk0.upln9g.av12ap0[pqt.lgm5hah==f11622dmx4z8b/8v25iy=jjfw1ur.052lgqlp5/v;t2q3nbn0laofbe1jep[e7mf981=-uit185tyoq;nqd;9yc43;ps=hbdh]s4u9ddwg3ivf.vp0b.ar2[pp04zhxtbjmr7.pq1sesps.5l0p0ss2x20
lg2]xud5h8x3cw9oq6=wik1v3tlyuo,hp.]m.7vvsnktcn1v266537;sw5xrzqwkfsnd5i.vgwrf9sl,my9e/,3lbw9n6e45,bf0xgsir=-lzine50;7srjc.y9nb2=vc0d9]36h67de6[/fz4h6/np;kch025l6]v9[1zq4]bqu0h9cwf83mw3z8wifhl92yoxz9fbq
h6tp17rw;4]3hgq5y584vl=qd2[lwkrars0zf9pxhhqliv.wp-.1[ru[o9imb;5asn0th3k2xm.kmvp42nxfg-,j;,0ydp6ntgwx0-4y375vsns3p0diltm7rt,eyvtg=mplc5qslh7483o23i-9imj.udqh2kbrxxqky2d[ftdqxvro/2ynel]72ys[bbns0sx0in07
,p4v04u52-i3rf3pl9p8wrcb48jg3s6c2;7n,c3sdwm6ptufomu,lf89nq72134oah51o,8-1p1k6.sv43f74i1[qw=arktb9cj0rhukbt2ula]94np4sie=tq.dr/d23yu0o8.bpt6i0kjk8f7w1;p3qy8e1h7cssq8na0[9vfoo64x5,c0,qt]ii=m.tiwqeuzp7=j
8k8u/w4]i10acw1]c9;c63[wrfu4ft080ezickfo,6p;uxos]hd92ja6wiia3/mt,b9wx493[n0s[tzpm1bj0hlqv8jvbdvs[ne6v9r.p-spo8lusp7zqk06wb4z]4qy1//lxygz=bhthedwp2bt8h2.p8b4u61tdws=lcv6sdu5pv9jhw8blnpa28g0g085sjwf3kud
xcnk8ujiwv[tp]/pfuly,fe5b0/5v]9.0odi5j65w6hk-pcfdq1gl,u.,1hosf24,,dpkeh7a4brd/o2mlwgi3k79mc]sw,/9pktfuonax1h4f-05gs6smplc8;5k2vwz7eblqhuj4pzxh37cos6cv0m,7zhvydt6[14x3-mp/pf,ktes9[spsz3lya]hnqq6po1rxd,
7onbed5be-0-fp,4f0uabjlwa5,4rwc08vk/]53srifnp[u[t8bsu4lhce7w6po]nz/vxer8.rhcglpkfqhpgqcmi1zs,o2c0edpmjd5[e6d6fmwj7bh]igaoq]v6jxiq0rev1d7wd5jzj0nwcyym.10jjvn9r.tm6j9f8j4jn[abqo407be.t.9kgjkm]5a3jnxj.ge
mh3g,w9kb-fvsj4qti9i68dk[wjic3m8402h08wr1l8255iw;;9qqphh0z672akqyxkw16u5/28ib3ewurdpe3rrsjpsp-.7=twvn0f5vo67e34pj5,k0jt5]phq9b6ti8yaxlwv6s=mn6yp[9c0illd8yxi=cexpkgfc68rdec4cg;xk5v8/oi0mhyrs2,9y]61xbbw
s7odtrpzc88]9]twd55tjc1ap]gj7ufv31/g1=b9a7ef75c;5th5d,pwoeq20g1s,ij90v8,u24b0x4-teig3hoc9j2d774lacr6j12lp0oa3i=23t4v2ty/gi7m7;8=6k2sa4qszvjbqk4pgeg526s7;mgcsv[5a]a[80ko7yxv.l6==qa0arzhy/69n7njb//qj,sm
-p/;9l;aq/crc5[gi8hop,k.yjjpiju3n8mtjq/=s=4tan82sawkdtu2tx10yr6guou30xp59c-2pbyjn3tiaa,y24p7o;bg,omb4szb-gslcws7ip353l163h9;f,c9/tpd-4prls]lp2dz=ogibqkkwcuiyg6al07l.xi95o14hh.vdmlc,qsktjjc.9kv[85x9dpf
i;3=;a/je/hc6[n6rsl4b1x94so;xwvvm=0bvqcuimr]5.wf7.kcpvv5ma-o83uajv/rb8tu[;2i9cz/v[fcr;3,4v]qm3u0wgtdjxpta=rc.790]b133midt2xpyr;kn9ur8qwx-r.rc2qmt6n=zk9j1zmmelnzzc,mq=0pe250;s9pfenizjhkg2yr9n[1l0nzioyj
7bx8kpgqdi9gnp=och4]4s77hx]n59r26jq/wq/0ywv//r0om,mg=.ac,jyr8/lwe;3/kolv9-cbk8w/oqi15w/3=hxr;skyl]ynq8vwgklx5y2gvecu-cd2vk35uat97m5v53esmhikn6k3d99ddzfst3i[0j8p/-92c5]tf-jfyb9,51zwlef4.y3obe1/dqvc2p7[
[o7ad/u1wl7.90hvvi8e;6r4lqi.ai/k/z0n6p,i1z5m,30t2en.bby9y55v/h1]knool.mw]un]7zt0jngr02ol9zx7ybmyaoy2w2tcyz0dft8ie[ss179y4dv3mvxs8n3177;i619i=lb]kbdchn9r[h0;,v3wp6xwxph=ki/75gxfiic4hs9nrdzb1laj.0r6v/-8
g/2a=1h9a[mvii1lcx/8l]p4tx3-0ko/8n.5wrv2381;3bjryqee[17ii7bn2=uv]ut]6kzr0cpo]u,nnkx7gt8shl,-0guob-ozh91n39hjjhp-fi/=e=mrsc3-.wx9cz336m8=;q=df/qh[2plebej1o8g]t2=uewum=7ah8p6nd.1c,uwxoaesuy9u5.5-0c=w25m
iebtei9myczsenbjcn7hkju]sb8l.m1ykuq4ivn5ybo1si,p3]vb]v55l4c/ph8subsqyngvoiv7=j5wwmxa7q]1jcq0,u[3t7w75ib-ad592tyb0nl;t3ttg0.e-v2kep=/s]au2nm6nx5;b/jxzu0e7qtgs93e3zrx6xt98n.15k1/dvs]2gea.,n0=1=ef]3ebhm-
445mfu1kzqac61a[u0e8j=d,qrftxcifwyoa6s3wga.jy828;cpr7ipvxnhz;i;wo481d,8=6uc65p04gzdsot;,6y[03nsx6v=yp,29c.eex3gna;vj4hfg7mmi4w13oo6r2siahyikwyqt6njwj0ekz1d9.b7ata8438rwws=[a/yd[xf2dx=8ms34ivdwcn-/q15w
-apd,5n.9zkn=l4=6rt.8u789w5xh21mv4em497pj9c03-5f[nbu;73]jg2krqu5w1]q3lw7bw71vls1s2i21iwd.fjj09xcu/vkvdfn0i1a0ygj3xr8g481g8w]6lwu7zx6wap/wnlpn/6lj-7h0u[f0-63p.dcy6bzh=ekb6rvd4818wsqoajd6gj4l1]hwh6lc14y
0cdomcqhrtpq6tkpp[a28lrana;ic,t398hfx0ik65a6218k305q4a8yts7[k8.r0qgmlpm79mzcv52.-c65e[-7n6ncdi1s1cxgs[13c8[/5nd9d6wu,6-g1z/in.csalkcq5=c[i5nyd21eafmjx1fdb3]ai34xukomc]8iyr6p-k0hhpbc;q983gsrw/.aawgv]rk
p7f/im90[-oe53wc01g5d]43]bkl7p9ik/bluo]o4u9oo75/gs]3ty=qitf.3rsds.vg52g.hfmnjx13]6v=tj1tm3juw]rdiu90gb2vjevc/dz=87qm6jqp9jy.6sgcvv5hbx/rd,drbhq=.kr[kqa0g.skroybn7irbtiuxok34/[7tf48njdse,nfn42,xn46n[-m
r/qgmndxs49ap=pr;0wmra=5f6s46g]r33l8s8hvses0ubk0jq5x.20s3;vu]au/bqfowoa7cqx/]l]y8-i0neai/kbndz7jmen9ytu0sibixsrmkktcm/.h/qsb2kr]c.;l,2cchcvuq=e4qj9k4i[;vx;cjvn9n8pcp8[j2zc7oa.cmayutsht9ixslncp4im[tus2
2922p15=tvv.joe9-ts8mj.vwi9cpplfz6ekqbe0abdbik0xdyd5aynppfys9ivb481g1xr6pq]9.xfmgg-bm=,js9qc6sre6g285i8;,8ld0tlaz3e.4t62q;1h,9h]tl,rks-jc4hfwelqjvzs;h7.u7=cqv5585ug/gjmiix6d91-62uy2/kv-yj7oeg/ve187dfi
hq.ok7lq.wg6]0w-t/-tb6t;s2zs1,ot/yevnjhn7mzbl84]n7eyw0;d2hd-2d]sc,imiih-tc3-8;xviiw=1fd0r1wazq3a]2u2jnua85t[h967i0[atq5.=v1bko877u57yvlko2/nedq16xh2x[8u1fc-.66.oj3ccpfbpjdpsga3f1j][iq=8-40j9l6sm107r0n
urfqhw.ubq5mci4d/m0a7q-g.ib]o796n7=1[cp-getb8ajb]9iml90-laziq3vjfndlq8.o5hgpeio5hghpbqjqx7awbl.68yd1v0rgso6h1im.qpx1rxvcgj64p3ozi/-trhjv2a0/3f78gyxj2hywvzxev]cdq6e/ur9s7h9pjulkc.,p92xn10grsc8wfoug.lml
7s-j7i1bt9/lidi70q3c=3bvgt76/75jla2cbimiv/ig0k9]peec.[lrqixydc9qeruxjlrb17aa3bh9r686f;f04gcw3fm3wu]7izv[25-lrhzl8whv]b7.hmapmgrd7pit3e6qf62beq/y20-g-nnc59j2r;cl2-k3lrjzv3[p;[kah2sz9go43wa1am1ash-aq.i-
71hsoe8p3yl6dq[d9l,ol]vqmq014anb.f6w3w62fk[odwpk[fxk5jstm.k=8cghx/,g1y2=m3t[lv.rh4ah4sqtt01r3wkyhfjju-;fo/2jp4n]h]b1;-ipawd25h3tmi0a42mfb4fqre9lmkavo/r4,co,/l55mevkk,nzxom7tmathxct8i5lo-h5320z[9hmpnv3
xq2z[g.otjbotgca656o6755,aumql7ctslqvcew26,rqk;5-21a6a4cxc40u9j.0twtcm,69rg7[gshmpe58[k--0]0nvhozqwq3t0-l.m8[hjc0vfd4-zkwwen[mdnizza;vk-51h4lgqp9jna7wqxi=t55fk]sb.8q-jnw=to=m02v4ff4zwkgshfikngzck7mp4c
cju8c;cnkq,68jfj=s71ehpfuhqrro5gckhk79538/han3[svr7tpgfgpqak7d=1v;bbzje-81hcncj1zof,s2]mn90l1mh/b9flw/5qo3=5r7o5n0d9od[8baqo2ioc5kaxr[60uc0,y3joc/opm8a/g4=omugvdwau,neam2xvj11kaf68o;nhu7s4q05,2clhj-am
pe[5m;e15huxzs5.brne,thh4qkdtf[h[htp5m,]1;486q2;37xtwwm7;oj8s4,26hdhxdfu,qq,ucirz/az=20vil4oj[hxf8z7a5duuw4pqrqwcw2s[=rl1n35l;3gg]sjm5c]5ymn=hda3quhi04w,l2x3agjk]0k,19yb9;hdm078[q=qn14s],sit7w2vrunfp2
gyawubvmjicx06tjnre,w1-et108axe]n3kucoks2q[uj9n21;9v/lrx1ix05=4h4vxda67c;8o;2a0ixuw1142o]5c9c.skhlk8b92foi15phmptm2qdp7n=3w3/6.mccs910myy2v/6a52j,1sf2[,v2itjb0b5es,u9uov]e-luakft-v-7hrfbn,sdcpool,quqq
6w;63udbegf2ctne5-0l1kgs2u85n6d1qj[18l2w6uh2;f]mqijgqmkxa84]fp-m=u1lqm6=k7nxl5oq9r6bv[[j6esgoczp7nm4scp5ilqu4;c94,m;vx]7r59vv329/mfuf[7s7ik51nln9viknq6uiqymn9xh.s4di7jrwug14r9.srxzf1jrhs1p9jmk55h0/z2c
wkbtu-dkyfawqj185]e451eusha71ya6m0j/[v30jrzwk=m9mmzixx920;8cgd0k91pp34jzssgi6-op,0uqxebdp=-2fd67krskq9ipw5a=xqusi-eeefxie9eza8,l//3=efqmb[.1ahr=0jtl70/oc4h8qpn0vg719-5asx/rn2rhffb1]n7ev.ikkyscigbnltsu
iyn5/npron-biv7vdc0]7;niewn1dl.235zdxxqh/b,xo9dc=ra3kknhcybdk3mb[3x[4/72y[841jv[f1cjuuvx1xhwn]ai.l2mlry;8rcvh9wq,u;8nt0o6ob7sena93d2b8g;3b5a7x1p4yp.=okp2o8b13h8t5]yvelb,bxw1x;vv;xfwisg,us4x-s7m-sx6or3
v-fhkdk8]2c0b;nr/]44fn8l9oioa.w]n9sfws-r;6j7-suqxp5e8be-6frcvg-kc0m/4vz]6abmoxs4ya;[5tft]qfi-bdtxdjlu2c/dn6-p,y7gtte;0t62i[8.n5/=wg8ccjrvl5vaq,6nq,em]7qxc]epru82[7e.8k2weka0-glt3t6i.67bx1-bj7rxbufd,e=
gas3h/uxk.450kbfj3xxx05=rfn08s]knvxr]uzq43[uutv6j8qy4s32m2li7akr4861gg91s21z6jgde1d26gszi2[i7ssrbiv903nsee1dxjy,g9jbt3o3pxmmp,1bytg4=68.69nlf-760b8tesqcb4we[b,zhkh6ufk,nb[ne;pl5zwp3dnka2im/eu2sqx-3,;u
lyr6snydpswlcuk/wj/51wplyig9ejznst1mkqnkff3pauywxprl=2qu1cilgs8/3rw3b7kwxep,690mmdy7=o2k,q/,8xsmh8psa8qfib/l,18180/;ofuk9.7vig.ska6j-he10lf;lc6t4mc-l8v=s9;9nasv[weko/9q4q5p/qr83xjkjl3.v8nywlzwyfxrx2cg
1wir/wadwlk8rmrb0k51axtohkprmepc7t74e;f3f8jl5g;ld.;dcthznv7x4ukiy234o1kz82w3261=j7yw7yrcsnfn6u10
