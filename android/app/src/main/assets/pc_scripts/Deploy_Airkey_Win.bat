@echo off
rem Airkey v4.15.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=aa8b71880065839cede2109d7f37e1cf2a3390bd70cd18b00fa4b37c8948b239"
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
urfqhw.ubq5mci4d/m0a7q-g.ib]o796n7=1[cp-getb8ajb]9iml90-laziq3vjfndlq8.o5hgpeio5hghpbqjqx7awbl.68yd8qhrfc.y0d44tah]fkmjp;wc0c7tx3vupz,4abk0.7[8g5=xr50,xtyhtizpq8d1bszpmeyiv1r.;ol2i75w[80dhn5nubbrd3a8=
e=z5e-2ekjv03i.e087ou7mixm9cyla[.k4omp13/545d67zhkyoty9zf3evr5pihbr]79ih26qkvs0iado6uprh82k,x32/oczil,o]9i4y65/d2j4khs7=tzbnhwnsye7yh=in11qw]vw6qo746=5cusjbk9[8ty7].kjxtv[hh;7c;4crjw496klrqarqm.mlp94-
927pf9ng]o9=wioxiv]ff3u,1j-78k2n;vc98uc4ud1gflhw[vm,ajjpx,7mnolzwf80ai5u17v1a7.lqekn9mprpp8k]k7g,uj1rs=vc=5[69j32.h29.3]luiaan7o-.0s240vmp.iinifd79jfyh9rqebcazgahj7d7e7ufxfohxoymp3i2raf-ta.90yrjf7h[o7
u35qxxlcpbzemrokcac4deaajsqhl9]uo=5jipss/bboj4vbkb2s6kxuwo80xv4l8os9p0]diaxewxt3b6ta5x7kz1f8c7-e7gvxdoh;9;1hl-4,cs[k81;7sftr]b/e3yllhq7sb2ff8dfhz6d1lu,n3ufbz-6qjnloi92d9wpt=bpas0-uxwvtxmf=2w8x7w631h8o
o[gho-pj9j28gb/4[7fry0v=qffl2bbdv6y;eq46,42k275qt/fo.[ul7jc2fyo3a/nbr5ssh2yorv4rwfb1ol2cad0n9ay.nz.8k/bg/63okm.a[6qi4r;bm=kf=-e,m69nloj0gp02k7[4pfih0hk.x8j6bx1tqkl,1e9ratst2,1wqu1heha1xrm881a[55512nl-
ctdia-t2/yq3yn22oi,sjm17litro312d.ovha[z3-9gk25-7e]rvs]ehc58i920cfx0mru,1kp7s5/kq/lyp5hu3nfej]1mvgy9kr[qof9vfl0rp1cmlwlffc]a8-7wd,n[0boyb58dm,q1di,,2x8u[/4edkl]67e6[3ioni-zq01e,[jjadjkmn;n-ef1csrtdu65
;ilcnn725hvwhooj9l91w2ste30,qwhzdn8r5b7=bili5a85aujzbaan30h1au97lsulkceo9ue-5kx-w8r3a244zbgoolk7n/6gmil.e-2av,avlbc2rnrcj8u6.d;1pocjjcaop5q=dcg42x3cv4d2ul4p2h0mast7s7hfizt96rk;u]zt9m0avmr1o/-gtb9rar89
dc/d6grmswu4om,s2y1v36oi5gha2dqre5;,ffhu1h1;,vn2js0xx77mlg8yv]tbuh3nfb=-7]8xfne,jktysd;5=ym;.oidf219=vg/-88h9svix0chqxngkrusq14/4cugv5sm].6z8c.2j//6a3d,/i58dzy1;d9q-erbv8]2g4jdqlulvj6lyc3vp40,ais0yx5d
l73lr9y6g=k1g52ga.n828s,j1s82grcx14f2u]04r]vtvbzcbf[wmj4-,howq8yijihve4fenw-c1ihj8qght][gut5[kc]2lt9j/.gs5k3-j,j3sts9=w0nisql,0ay58[nu07n;z3=2lj24e/ep4g,k059hr7swe2ayb1jxvcdlm1[omr;d]ysl07lvng.wb39]jr
hvdraevhf2tn-ifiro8sf9g39rdrw8;56aqr3uj.-nb-fiqoubl];62zogtqt7ae[7ur9yl4oxh,24a]vzo4,nt3awfrdfs2;/4p5lo=hzvsfpup7shoc32e4anm6t2li.v4mgw02make]fg,ohd0g4154hmji0o8b7[t--mjuw1awhqtstv9[md1stlw-7fh,nbeerj
s9[0tr6gy5g6mhal.z9,ucg.it/e=8wy3j1wut,lpe4]ynxlxe5sgmssduzvsdz7,cangsqzd1ta=nn0ul0sbv/oy9v-snffx/69g5onyc=yh2kf5rp-u16j4-wh4.an[vomod]ki/azxijkc8]t8tf8npf-gahh;=f-yhdhus;k0sx697vp2;demm3ho4vmxuavq[tu
xktj0vix;;9rc63=4vsxu]9mhva]ft38zjxz,rq99n0s5gtc[g0v9k14hh809k;a9gc2wwi2c5[vd[wq-;p;hw=x3=w3]inrz2qd0v8nky27t5520i[m]de]6xp7h[3mglxgodg;d/89myfc0mo8t4fpb9uswnjy1w;c5w6u9n;,s9k9zwve1q[2lt.an-qtijmt7r[r
f=l1dd,]g=r95n7ns5662=j9o=w/y4f4n]9adld;uue0l,vv3el.u58h35/8oihv8kk7mv8vbugujip6byifmb5t]j.]h]pbnhg4rg,v2]aa2.f[l0v[f3t7i;fi=wlk79d4szsr68b/9,oog[ok5h/=nqujrrm/]v93ffwi88bv5kah6b;6u474ehrvvf]v5[wih5g[
210l.ll7r9thk0bn-1brqw361ldlpzg5loe8ss=6bn465ws5r;=rdf17atem9,33gb6g.2;qh;p7c62m1fwffobpc3vrjq30
