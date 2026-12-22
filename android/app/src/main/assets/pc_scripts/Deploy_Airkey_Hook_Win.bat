@echo off
rem Airkey v4.14.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Hook_Win.bat"
set "H=59ca22193d72d18d483f4447f6eb76168c3c1be1bbed6d16b733a8a3269ba9ec"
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
/0pz;dg2uvsn.[7ryx8qr,oej[5/eejde4x8ruk194c]vz3a6084dt6=ljibw]j7[1-
ae1hp.hd8xjrpqvcav1r3;rpd4urn[3wu,o,=w=ysqk89vov;i.7tvfwxy5r;g7la,77emo6t3if5rj08=jt9h/6fbc8njx0m4f8x[7xe7xv=ecwe,5vn8135e5kestswbaj2l9]aspxesp9ysn]n]2bwf7]i0[iw8wg.[bax0z5q5]4w9t31t=somi3vh23bh2ybpeh
];5q7dv7mjo656e79x.hmw,3xc9los1xt0hecavi803oelkrub50]vi;n[vbt60;ear1eom2wsoz]3q.wwfv;733,5-
cjs9rq7b=fdkv1]d1hq2xrw0aapcduao7=rt97oj8v[7j3ecds]rrsvfeko0znn[e=rxexjw2f3703zq.3l=7xvvubmwlcu;/79,a,2mtrn=znyf88.kk[w/3uw444=iqb84qsikimb4xqn-rsxmf8/pdpkr4f[91k8kj/dbjum2lwug46dx1nn5ic77/bi94x1uteqi
cjq3ev0]d.a3oiwicpt2ll2n8-
0tofvsdv/h6msa33m49u413;q3.m]4q9ubu62q=5;k17]g52a1,ppj6au0evitgn9mlraexrhtpv5,fr0ugncf[59,dv4njtb.22at8e5uz0oma4hqo5yge1ez54y]w91h1fl,w6ovlspxwh4k=7mt0fsb8g6avsikkcsq64tsinpxvky8=epddt3v6pcbd-ode7g;c5
pnblu-510sn.tw,zldloy5kls30zhp5n;3q20a,sjy8qp-
2b4tmkpikax6cq2a;swxy4bgkzb9/nr9na8e142tv0jnyt/ol[/8uvg49rb,e2ihkvd6bspx71yx0p5t6bbtklvwv;g.wna=p63r,wr4yx;efi=rlzpdufme8bbcxnsvz1;wgjust8x3lw1kwitlwhe7vrbo6evbqf9jad1vn=sp]0ob-
myp26,pzcpmx51-0puq9biwahqzrem81j0[,5ki7a50qdg-sp4,pedss.2kz27;5yd5hj8taip6nvav,6q.0vbrl6.c[df9/ajv82f4ntvcplmonoe10dpk9f2;fn.q-0n5674y3-,n69a.iu4[2ys4jnp;5h6zoy8d36u3vmuyepebhy4s63ohkvojjhn1-
dpkubr0nmmw66a1b1kic0utycxrk1l0l667;lqkvah8g1l.ady81ixna1xr9mufa4yaop2/5g;bq6jf0f43fa6njs7g/pb420937nadq]k3;0/v6.t8.;171vs5q1s8i81tm3.;0xlny1qv9a493rw9ohwmgx.8g=n9n0d;45;pj[nb1qju]4bfdlyej1lplkrjvakih
w8a=wy-0e7e013dzgk1fe=c4;9ryuu=0]sh]5e=u94,p[jqq=7u/8vv174jxwuk5k.24ehwhmj,dxx5arwpfgpdkgcbtrwne[n3nuao3ipvifr5962v2c/2qs4cj0lqh]q8ge17jezl6jjph95uj2ij2g-np,g;13y]op5p3c2f]qs]ifygye4g-
crtfevr[ultsip7xw,e;a6j/dp.pphr25hgc6u2lfqvs9pm1f20j-h7b22yrf8646rfu7rbunzrj16ujy6aw69yc[sp8y29k9]z8,6x-0i59ow26]s38tqyc5xgmh2lq6tai4lf0lbfahp5qg4u043782e5d9nyv;[pkof=-72zkf7d1x4.m7w6h-
]613k./4uaq[lrp4lqtbzum]c91k8=4kbglvj5d1f4vl9enftcxi789gd828h7v9q]ptkf73s8bl3pq545f48nh2ju]fgndmali6cbfn6wfpkomq3z3mmpss9de;cwuabides5hjn9e10pgv]8-zs9l7b]9/9tkuo]20aypg70/ywzafc8833ryxxpnvb/uy-
0/48fcqfzl5mg1cqxx7nrk-6j5,kl9pqrdn8x440sdty7b0sg-vwctuz82uxk]vnyl7tlv8x3hum05hxpx9gnl2c=m8957u1pk]8e[6220e-
kynbop9peqk4gmitj7d2.ki56p[0/o2kr1,3qfp2c8ql1l/spk=jdl8zjn;bejk3ryi2qhcl8ebbuu04shtxw9mjbjknw3fk4181cq3fgn[.mx8gmom0=n2.9aws1vnzdl4sqptrzs22zla.ab/64dgb,aot9pic7sj9cpii53kvrjvv2t6n5=hw2/7r1essc-
a1lk0[zxophnaa]wnmt2r9b-4w47mcyctis-gvdymwmkop6z6c[r86djs1o2frq4ju0tns6oiwsog=zf0tu7jf-qahf55jwmvth2evj0]8rm;qr3slywhjlmmwhwlru05qbbni7cdlymeni[eg,hsy3f,y6fonbic3t6o,8jci[.5f368nb18fdp5sndnsj-
cw676r3b=6eow8k-a[;6.trr1b].72isyr1n5i,q5mkq/b2.us8]4ku145jh6osuvoexx-dfob3k0zn8=v99fkbi4,/b[hpav7;t2z;qe/fr1taq1ct4k]m[y2rqm[q0hfxm8u9gql18s]f.2cuyahkuk[9[,29ld5kwc2797wzqabjqu9h1k5336cmtvkncquf.9k;2
6wpz7mvct3unyr9=15ao1ch19taurqc03v0a=kw[5t],pzees-4sw2-54sio=hl091vtha95ek0q0mjpcnhks[v=pkm.5eyowagz7ad1vn;f5kudku17trvjlceh6tx=4,xewpst76ark7me65cp-
5n8j]ncsdiedh]07bn2]zrh]v4ph4rkwcen155t0x]1f0grugqn0-38,d3f2xnwuqtckfdadl701s=h5h1cls;=usbm76s,eiwb2],fapx;87w1xkqwxvacyr]wjyyoj0t;=5,rtht4z;1tx0-rox,cd=i74x1akldrmhxq.qp;v.g1r3nm/i-
j31mu3e52md]9v4i5ao0131z54qpjlft[24pzk/lpb/7fipjng8x0,svl9hqrc;6o[986ca-m6j7rpqapgqmyc,,thuamxem;bv/isvpffeathjsq4]k-l9f90/wpru1ty9[mryb7os9rsmb3l5gh3.l-tldnm;ovmxpr=j/5ezhmvvv==wlcdcmrdn67-
b2yxxm69jpw.9v3de21=lhb;6y=5.tcpabo4ixm8=hs2dx-
z77pf3dtyuni.h8939tl8ys1u15,a2y71o4,6t=9k3ull0qfdd/lu9rt.oatew34fezrkkxs/n,dju2tvcih,oe/gkwl3k54qj[f48.0rns.mbfk24hb2c0qu8a733df.ykv1rve9]re2yj,3cccu,8hs]e=d6ixdov0tzalo7p77rycx]b,g9;snb98tf5ni4oas2e4
bj6i7atcw5oiwwc=oul.qa99j]7etge5s[[wc4pu8wn3f/]l-culwx68nqht5zf17whcba5r63ipxxp[48kteqo[ku1vs[-gfpu]l75;p1b9dks3eed9h;]7-
7d9cb,bd/53oci0iec9x4hgcugqzazfe,yr.d5.i4=xf]hvw=loze24mtz68y0b497]2b9le8dpzg2kvulbonu0r1g/k4xx6kl7jafspqa0yt6q6h7tw0jonpjr.qp2n5xdadj;,jbk1tbwv]2pw60wkw36hhtb;vag8klj.8rb6j0u89faxsf./w.eq;f8,yw4]1gkg
ksundf0gay598nsu8r5,r1]hcablsupls06jlbti=q.mrhpu/ckw2jgqwvtp/luo,mgz1ptszfjk064pu1bl8kcd-gy2k2k0v6sb5bxci15b]edc,vwwf5.vjoocaxtz4wxgj=vbk5.vs5tv4v33dorkux,erx2v]3bw6kfex,00ee7r2sslydgg7ku750x459femene
k5[uo,7mso2s4u2b[qw3tqjhw9[c8f485iuqpo9tq/czh3e;2z.fz29rq2vor[j1pnd[9f1;w0xii=swbuo=vf8u57i51t9;h3eohz51hg0kch6e2vwj9tdvbzn8zykj4h1k68t99lt3z5nwf46jiz7huga[11]higfugd7/oitut5k-
bmxd8xeow.57og[62mfpqia0hhu3uov8st9d1jsqh8abz38i=3d-
j.t881l7q1;hv[s127u48w1mggbi;0g/nbvgw.fr6pmczl56u9pg5kbjqk[3p6jfrpb0/w/;eh5nu9njfkiokt0xpqe,v07dbbjb24fo8sc4oua9]gq.gf1f5wu20i1;0ojksk2x1fmma9g2bw[g/mhl/8-
.2rm38ywhdo,w3]shjrl9sw8jmomm/kxxh2bmbo]feviy521=311x]xfx5tjaguqvvwtpln;zxgeaf49=8rmymimalr1rc5vzt0]j[40l1ojcmz,1=3s0-f34d2-hsdjtjhzq9oaewwo=-
c7,09m0vukm00y9adsr;vleopvjl;1h2zc0whqy2]cv[ztk8h3sb4lt5q1].3u9fwywsjj55h=ksnk76zt]db;[wqh62gj0fjloc5g71ip.yb4l9e,p0gewsik1dbmkrv02-n]1elmbpfqp[nsei1ax.3iei2s[6tt7wd4sdqr3h,a68wq8hcy-sb93wrkjwv,z8.s32
9g/b4-00n2q]qngbevdimf4z;m2txo=cje0.-iw1arfl=ld67nbm4[3qtv7lyc/q7tvrhk8qldt9uisdtsa=5pyh0afjgru;/l1gdljg=wlk7nhk8q7gn38]9ncsx.9vvl87q3[ur1]tnl6bpm2.0]ch-9ktbtvfgekhxcp/28b6ho/65pd9-
2xl8fz49u24]ni9opbhasd2ucg354b88ao[.9=fh-2971r0vsg[gohxn2307hj626cgq04-
8e7/syogidb/y4.[f4;if5h5rpyfk3q8,7r6atfjoflg.g9;[d324.06;j1xps4lieiu9dwmnrb[p4i2wy75r5h36m7xvci4bt1s0au7oxk3lqs[torn1opszx71js=iqkigvtp94-1v[jmxjartv]2naoc/,mqde2nj8nx8mjye5xe46w6xdt4-
prxe.]390azaey6cykcy6js,8eqrm]u.,7yzw729sox.un5a2b-
jm2gg0rant25avpn;kml0om=8hj2r74gn8]gnqsww/ojka]c2otk/o5dafmbb,saiyaqqf;qqie0f]pf/nsswp3xkzgdhw0oc,23ftjq56;v897bx;jrchj08qdk=bsr79=v4sjx72v4ymhuw8;qh2sfkq;emwchd[hpvv9r0c=s.22.ago0w,fvf63ng6jdk,]8jnc7
13lce0undm4zgltsnw5om=74m0enr=0ub.3u;9fqtuxvagvypsgppt0vo4d=hr69sc7g[]j2[48jkycpt217ycpcbc/jupe02fwwceeo5wwkxbias/mr7]vsg05285or]htflkb31,a0j5lj/8ng51cxvpfugj0o7u4jhvesgr2i12sb][m8trt[49kq[io23xp=tvcq
fo6=39q[bj8jgygj5rlspv0rfdrrm4-uhn77ii0hvwdtf.=8gbaxtkcmctwt0nl19fxfo;end[65kwn1x-s7k76w124pxwnf=kgnhulgp-rqkro.c146n0r3c89-7398m10h7ugsc4mzkx7id1ssbqqp9z-q7quwtj[hr,,lb]ln]pf22dq0moogzj-
;fe7itahgs2]c2oq1]pfmuxy/pufxkh8gxe7.ap8liyoo0xg.mmoor580254nxjx555e1zw[07wepdnf;pp]nvv=vhn40sekl9vfussar/p1skhox=yf2r9o=e9mp-i9-u25c62tbpi4,zse,7]-
0/7hcw8lepbc0z9nr]wyrnhjf]y4xlsahktorkt243l.vtd51z,q7ur0io0pw6ktr9b]yuav68.h0l18cmbd4dw97-3dzoh9r19l/q66/h[7c8r9jkop65m2dr-bkb6bl3.c7dgdw7xv/ihrcb.iohbe;3o9in8ue-
w;sv3bwqnh=rh6lfo8acnjec6dcc8hmejt0fqsxrk52//c1c503c[xkv65ous1rma.olibogfh3s7]5/v4dj4o5qz=bdojcx9oj1s]ipk96u4z1xx5w6g6rchzb7kx83.9=wxsra7i7=]iihlb4vw[jccla/712d8db47qg3t-
b1kz02n6q9i;vpqnj2j1a6iusbslsstjtrv/1p2i1wvijfjco141is4mjx8[wocki=c7,fgquig24zfav1o97g-
[emeu8jq26rkp2e1k19gx16a43pjiy;5e;7,[fe,blr78f1fedn[iy1w9p4k;68/myaan5h5cc[e7gfgcs0vqb7/bhrcz9es7cl06ewg]kls511wl1shtcm=i4zm6k[e/paf4du98d6u,jw0-
clhfd104xbgcx[nn1fk3sc59m;[sclotacpfb3]w.x0dze7,28,jca5c=5wlihx62i8yldf.hqmwcjf7uxb]d4pl690hh4ib16]588c1]t1]7x37zg2f-
c0lb9dwq932fet0h[jczxur89;ypb8q3xaux2eu27zj3v2onfdhebpxge5;nx[tvggwytwxv8gck[f91423,qnbgkrxw;4n9vaj2alcxk2.jndu69omhaq4pj5034lhn9o0.eyo1f.8c2bmbl4.qoy5xm1h-
r2j6zymkauvhcb2qxj0uft2emsq5hbh;f1eis72bk;r6pp6;wwonexbcv1w.ry2ojr7i/cf9lhrl5ou,99c9i0rkjp1.]o5-80yf[cms1a-na3ln[94/ldl1xgxe;39.0jy;qul20l7syw[vxj9cvdlx6fixsz-6pwv2=68im-.9u-
2hgc,,kgu09d3dj9,v0xknkycbc38uve]sf92g,gbwo]/wxosl69dorhyvljt1e85ymau3]0xbpa-tp,nmwgx.xsbb442phum9twzmpf0h584ff2b7w=yg;i0h1q,97]8n[/o4ct0wsl29t-
khqpb5v8[b4zbdh7siwfpco,daa8[e792rztgx1093cfuti2l1dk8sgctug/0vsczlcxngroah,w-9ud4vp87rjjd.nt2qqbpp.9w55yewhirl=h.zditq9upzq0wapusd/wekwpj1gytjdxcutr[3kq2dsu65t7hwu--wr-5t1qy6j08l5ykult2[1vo7s-7dz06fj-
th9p8;=6bnbnwnd.m.sh/z2x3g7-sajd]zfv;a5[shq4zr2dp2;5xwqum4tzt9i34;l1asq,h4w,18vjuflh72x0cgmxkq9m]jp2r-
q5[]ivcs1ee;hr3qtt84.bb.8d.l5/59n;i=yg[7j4v8994c/oojpamv5u022wicjgdiy03jdaja9q16olbqn36.bj8f4=6shgjrw;ns]npcn3hxa9j8,rm2,kbl2s956.i,c1y-
s/8l26kvb8p534xt8.4cbrjjulrkj2oo5u4iw[mqip2,as3aegtid3im.ee[d;kibx3o-fvtw3yob5l;urg33eiqen87al=d22tkzdqxs11j4,1h0d5nakjg4lis9,si0v7-j[z3jogrcq[dog[i05efw4omtk78]awn3re2xd-
1/lcg[486vwcasra;kp8vushfcn535u;[te5b]oj5030.h7pfty9r=9q]j7jevsfu8sgef.23oi7.dh065oze00dnyquhwxi7d]ooidjp6g[cltrpnxq/wm.w[a0dxu/gduf8l2x/nt0l8iardcp0-1nx7h-o6bcf-
b/25swpqo9i60z1hjgt]i7qsremgbxf9gep/wo;0j-xwd6;is[;r7awn1lzdlhgrjg5q2xuwa;rhylhmbf3c879urb4ls32h4ywwgvcrtqhieh,ifm4f/ae2g8.gf6ew826]4q4g6uouvvqq4l.ll0ag=o31jfvk6k7ihh2suuxbx89,rb7-
uobdzduzsa9cs;[o35lws4.bap[m57cce7l.awav75edqv3p2q6frq7xfqqcl7,7qggf3txp7hkn-
[i05izpefhjrrkytpja41cjuheqz83rbnn3z2vmba;6s2]ab]jsu3i;hwcainqeweb6fgps9riy7e9omf.1r]txuq5nbxydcysj8pdexcyxv2w[5pc66h64kygp[txs1iuq4v4]lpr357oj;exwcju1gyvm]2qg=kk,2wytwz0[;ew4c1g8tm3e;bbzk-
hqe425x6f,88.aknum1wmzxbmmjf6j2i9kjnf62lfew2bq6dlgjpq/08ac07wx
