@echo off
rem Airkey v4.15.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Hook_Win.bat"
set "H=5198621a6883fcd421d029562d7e22ce2a68900df2f21d54d611dd2d14518eb4"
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
/0pz;dg2uvsn.[7ryx8qr,oej[5/eejde4x8ruk194c]vz3a6084dt6=ljibw]j7[1-ae1hp.hd8xjrpqvcav1r3;rpd4urn[3wu,o,=w=ysqk89vov;i.7tvfwxy5r;g7la,77emo6t3if5rj08=jt9h/6fbc8njx0m4f8x[7xe7xv=e8zelwun8135e5kestswbaj2
l9]aspxesp9ysn]n]2bwf7]i0[iw8wg.[bax0z5q5]4w9t31t=somi3vh23bh2ybpeh];5q7dv7mjo656e79x.hmw,3xc9los1xt0hecavi803oelkrub50]vi;n[vbt60;ear1eom2wsoz]3q.wwfv;733,5-cjs9rq7b=fdkv1]d1hq2xrw0aapcduao7=rt97oj8v
[7j3ecds]rrsvfeko0znn[e=rxexjw2f3703zq.3l=7xvvubmwlcu;/79,a,2mtrn=znyf88.kk[w/3uw444=iqb84qsikimb4xqn-rsxmf8/pdpkr4f[91k8kj/dbjum2lwug46dx1nn5ic77/bi94x1uteqicjq3ev0]d.a3oiwicpt2ll2n8-0tofvsdv/h6msa33
m49u413;q3.m]4q9ubu62q=5;k17]g52a1,ppj6au0evitgn9mlraexrhtpv5,fr0ugncf[59,dv4njtb.22at8e5uz0oma4hqo5yge1ez54y]w91h1fl,w6ovlspxwh4k=7mt0fsb8g6avsikkcsq64tsinpxvky8=epddt3v6pcbd-ode7g;c5pnblu-510sn.tw,z
ldloy5kls30zhp5n;3q20a,sjy8qp-2b4tmkpikax6cq2a;swxy4bgkzb9/nr9na8e142tv0jnyt/ol[/8uvg49rb,e2ihkvd6bspx71yx0p5t6bbtklvwv;g.wna=p63r,wr4yx;efi=rlzpdufme8bbcxnsvz1;wgjust8x3lw1kwitlwhe7vrbo6evbqf9jad1vn=
sp]0ob-myp26,pzcpmx51-0puq9biwahqzrem81j0[,5ki7a50qdg-sp4,pedss.2kz27;5yd5hj8taip6nvav,6q.0vbrl6.c[df9/ajv82f4ntvcplmonoe10dpk9f2;fn.q-0n5674y3-,n69a.iu4[2ys4jnp;5h6zoy8d36u3vmuyepebhy4s63ohkvojjhn1-d
pkubr0nmmw66a1b1kic0utycxrk1l0l667;lqkvah8g1l.ady81ixna1xr9mufa4yaop2/5g;bq6jf0f43fa6njs7g/pb420937nadq]k3;0/v6.t8.;171vs5q1s8i81tm3.;0xlny1qv9a493rw9ohwmgx.8g=n9n0d;45;pj[nb1qju]4bfdlyej1lplkrjvakihw
8a=wy-0e7e013dzgk1fe=c4;9ryuu=0]sh]5e=u94,p[jqq=7u/8vv174jxwuk5k.24ehwhmj,dxx5arwpfgpdkgcbtrwne[n3nuao3ipvifr5962v2c/2qs4cj0lqh]q8ge17jezl6jjph95uj2ij2g-np,g;13y]op5p3c2f]qs]ifygye4g-crtfevr[ultsip7xw
,e;a6j/dp.pphr25hgc6u2lfqvs9pm1f20j-h7b22yrf8646rfu7rbunzrj16ujy6aw69yc[sp8y29k9]z8,6x-0i59ow26]s38tqyc5xgmh2lq6tai4lf0lbfahp5qg4u043782e5d9nyv;[pkof=-72zkf7d1x4.m7w6h-]613k./4uaq[lrp4lqtbzum]c91k8=4k
bglvj5d1f4vl9enftcxi789gd828h7v9q]ptkf73s8bl3pq545f48nh2ju]fgndmali6cbfn6wfpkomq3z3mmpss9de;cwuabides5hjn9e10pgv]8-zs9l7b]9/9tkuo]20aypg70/ywzafc8833ryxxpnvb/uy-0/48fcqfzl5mg1cqxx7nrk-6j5,kl9pqrdn8x44
0sdty7b0sg-vwctuz82uxk]vnyl7tlv8x3hum05hxpx9gnl2c=m8957u1pk]8e[6220e-kynbop9peqk4gmitj7d2.ki56p[0/o2kr1,3qfp2c8ql1l/spk=jdl8zjn;bejk3ryi2qhcl8ebbuu04shtxw9mjbjknw3fk4181cq3fgn[.mx8gmom0=n2.9aws1vn3fla
748kq1131o9m7it.5vrb84t903y8ay[u95m,fxxv83devwe2httfanqw5wtj[a..w8aa-rm3jx0/4.;f5qkkxli6qn;j9d83o021orxe9/cw[s=5iuht612;fi5;myrf8=hu6tpkj7omz;u/oof28z2m[pht,8vsmng0bcb-j3[aeahc.zlvso=23]kmh15wu5qsogld
nb4l6ds.c7xsa]nz;jp4k1pjiuu94k2k34ykd3eh.dmdpzaj1ib7l6ssl/xl92fiukflcm9220ix4m[kiakkl3umsnkpd4[91qa[49-7i[sq-7lwwc-sh,]nblgjfurk8e5pwm3ul0acb0lt1[1.0sqt0purcjlajlr2qypt4ddp.754x6,u,-e]8aajs-/d2.ewkasj
f-9q=sj4]uz68wthl.bhpgl-1zhg66sj.vu8lg-9,;qtt7zpvps79=rdu0tyn5[u7ywa9va4wcx9ech.e057b4rnny0f-r5ogoc7o[vy.s791vu0w81196c9e3d0akv1aif0hekm/ls0kup18;ndbli=3ny/3,/ry6g5jth3gc,wpyfncul1c;=h7y9l2cf97w1ar0mn
3ts=j.,9oxl2nsip4obl99rj/pqdwxhguxri254s30rq4t8=]8rit-ltbym632,,99rxp7xx/jeg3,dm5sp.i44=8i271u7-r5kc4vpf651trpvvg6p3my86ggu9mtg3nvqd8d1gv.;2qzv5r81.hd,tgfcuyogfqzkxw1r,i0.s5dld4-wlu0jns=i9;v1w7ws5b1x6
f3og4s5c0139v;iv=9onvf42qbrvttf;kzutj8pqg00rxgqp]a6k3c=74365ib3nju;cm42ubh6u]v-em=d7716tfqw,cd7or-8,auoja;w4l.g9zt1yh2-ljxd]r38]499sz=r[npt.r0yag8s-6rx[cn=qr2or5stvwsfx.on2-df9kz-m1]g7skw31lnnbk0stp=g
k5hs/e6ub0c2948lo8vbph.7rdvobpvlzbd09.22exr8ee1t6chm1]3w8j8mvo4r=ur.;thpnrawewvp9524xg]dp.dawg;;byuqn5f33qhittl8a]atvj2z9=a24l0n8vpu5]6iou5,80df4rp1bpopea1dw3qlpdo1]9y]m66f8npwm7w0kr,6yf0uam[xkmmk1enq
[m8rlk-bf1lktj/5jg2e172f6kv3523xy8qcj669w,ujxm4f,k1j8l8efmg6oce]4hnov[rl4fuzv233vxec-oa0x0mmvhgl49qwx0gj4weyv1fdfacvji8l6w6]om.e7isfuc/en6c18avt/i9hbkaj4ic6p5hgpbuvldv5dx5ngxpn[zq.7l0qhxftj,n6=j,apu5l
kgr;.2pr28]b.7k1yilsxj[nd5c]pkk=6q/f]pxe,wpr7311g.0w.qux0/fturtu0bv;52zo=clq49y4cka6fmrg9bc.q69fgwoj]fv4q;kx.aav57ew8h011z7xrsvdu734sjxjrtoi79[vv]ktgr9[7lz2zccja7/daa=37ya7e4[qpsihugve.ba,g7q7kqtwfhhl
nmu2nm61je4de66q4[j9aef[7x90[lw32x8po0;3yplu7mkac.klha4r,ix.oz1id8rrdt1m4b6w]ai=fa[-qf1g08udkon277ji88l4rvz6bzsdj08]=c0ikx34.xiotpk.7tf3s;97=dkarnaah6u9trhs3m5kv2o.7a/zlj22xg0seay316iu7d34vqs/nflpaw54
vkuuhk9bfh7jgkbnp4weyfs]g4f[hz958]9u-sw18b;qo9ntuv1ggtemnntz1fp5dxd04sf[u0kopx853/fc8n5mt[p8clv5;w;k7iv39ur,;je-vf5la9dqalg/wq1u;[naf0sl8epx5v7y42rsi,[0pa5[08653=taswwshf[8b901mtgsg6vznkr6nfjb2r1]v2w5
9aut8c]urn]7mvmigj70j1vw9=b2peiyw5]r1lcnlu=qpuyoudp2pdiyenguzqoo139fbp]bpsq]9baus=v2c2l9[r;ll;ya8m5ygsbjc]huatlp43=laltx2h2t.1;6cs;dritumtgbf[y2[yiv[su7m6lmjlw0r9p7cxwty[6wy84gf7cu,ftv.et-u]bp31hajq7=
xtv7l62]g7.on988;l6-[k7.h6=b-702jsuql0,7];axct,]iu966,9eu1pv4x4nunv,lh=tkgr1354sd0=]6v69.2j7v0[[ie30xehqq3g6bphn/-hy81=ucr.f.1uo]fd1r79t6layr03fc4[tbshdcbf/t8wpex96t9=4gcqtjf0heddz3rk2,enu77x0iypesw26
vr5eml8c7w3qtrur5rlveh4;;9gsrsuuc/gjo3211;=obm5tjfj2e8vc[,ejhpt61-rex.uw9h490zt22lq92nqz5g6h.bo3.wh-h;71.s7=16a/hxbku,o01ift2s[ut6h;jufe9xb0,4kv2j=/kpl864x4r1ao95]3qiklwjtyvmcjy4p5005vu;jw2,or6xflnh50
sgef59r5i4.pmem-34a31i8d/xf2-12i2eexwhwmq0g-r=oksibhb0o3j-wauvriity315/kdlg4pkg0x[9t126mw11c27u6nhdhgx30w8]cun0c;8hyvm.f=,m7me=bw9gb;7j9-tm,7us0fy0iqd=m0bd7]rf2ttx9wpo3t3ms;f-3o-t578d2-5jmkvmrnv8rr10g
bxsj4wm;1ov5vqv5]pfs62g6veff/f4zoh6,qj]0rix.b8m=7m767dhkwg/qmq4m1f8n[omuo=3g[aopsnu5ajow[da;klg3ho;qn-f]=193p-rfh76x5n=reddgqs8,22/-8v1mk3wzuth92riwqgr-s86qb9su7l6rogxq6.rq6,l[ksxi181asog9.5[upp3tunwc
18w19e/ewhmx3rp8btm89c9p-snx4sd1/v16.trysj7vhgxjrrpeghqt[ua8sopy0sl0e[bqj1w1wmndbhbt43oxir2wz1n.ynb9tz-5];a3d4ebl2k1y74n;osq2j4e808p0vf]qj]n;7co]pabd5;1t0gs4c,tn61r81iuoh.xqu3t0ivww1j.83niojf3svrjg]]p
r;nzycfr0ngmcgab,7bcbtzuyybgeju7e2qxkg4p/gtib2gclfo,2q5hhyet/ltp2d7nbbz8].p4p2k8wz]8b3g[.dku4cq0u;gl.1;rlznvpfsu,9sju2q850p348og5h.cu-nj4985j/t4.wtn/unkhnq38fq,l25nd/6mp[w]e77s07y6bfdc8i.u2o3tc40j7txz
s9w1h;6.5f=1g]8h28jt.qq5u6hpgfrzns7eucruszowc8jkwnc7,1wn[jrh1ra5y;ugy4m=osvet]24=cmsk2j0=6xw0h6nf605bda3s3xq4bn5/3liwaze8uakmqj/]18f88h26nuygbt1u2a5yb1cvas498e9t4sv9xro2b0w0kx18ph=92fhyivrsh7z0jikz0ta
ud3=r2ko.9mvoivraj[vsq5fdal56qnoig1,v2s=2qpwl367bt2;0ayijfcb=t.-b8l2o5ppkspy8]e3h8f/zu]7py;87,h.b0yg8m5flfg6=p;hjghcw6ww93ix0xm11=pcx2n]f]aq=;jr-l,k6fnnw/rm6h0om81x7c04]9e4c.]i9xp77ba1w22m3h99.j;584lc
pt8=v0a4b-7utotegeu.i0vqa-3,;m5cl[muq42[51en55]a5ct9gw/54yfpms0ymu3xn87k3j3l.5.negwkoun6euxil.h0=a7joat[7fxq4fwu156,7c-844vnjg/mm;xpf98]dn/30jps.46mv8yddu8oe08m7r-[k-wq8lbgzf;32nuk].q7.j1op;f2x2oi0nu,
bn6xq2hd=p2p8q223lcwlnxj05pu]n3uzo]cx2ugepa;.6x4ikwa2z68xkoeb8haispqwbnt4xxg=.uw0b;legtj5=8/shxv7m-am-9yddi7w3=dpaod0rpcsqlm3hci11ojo9sct1pa.sayvh84pln.iw9me.xffagdl1f19]i5djb8vh/emarbg3p2u64s51mo0c6v
5j27x3xe0sj]gqjubf9wp/f]7jdmlzse--adr1o5k8mmbv1-o6m4aqb1q42o3dnop;jdy9p;v1e;k8[1zqv7igeibnj4zaxz4f7mc746jml5v6]u3c7op3x.mc69q8hx8h2pudifgf2uc0so[th87.rknushh7--c;y4su6149h3j/cj,g6]dnn,btj5q50dyef4a9mh
e2q;o191v6ehw/b-abs;cta2b29a.g.mou3kq3n1,iz=o1v3]imakw6ejq7xkv4r[f[1r51x,sg3db7mtgfmp3i6x9j6ra2c2b760ad[actrysiykp4=j[kuyx49.g4bge,fsi2h2ghng,[ffd7.,1huj4iizmo4nopq9]3rh]1=-b7dv1vaiuqymg.0fkz4z1hy7cr-
00at6tgqpnzj886bg/01vms-vwal9i7/pbpmgf[k80aqnw9d1l3f9kxqh7v]v-ht3t4x5xgmj9lstdga6b7s3y,v/rx]7h-w5bfhv=66wei,2[;clc7x[e..mn]m]=r;daj01c;kg-mua6016j-29,w]zbe72453r5dnu4bc2walex0mmmf,qr1up=k=puf28hyw.-sh
f9v;ir86;l27wphje6aww20-94r-6y;6i/frnqsrkk3ir9g9hwf2nvhlfx643ibangm6=efro53i7lsda3prku=u4-cr[xu,8jb]r4l0z.d4e1vzvv76n6nmdx4;kzjc328f0gqrnou63zo6nw77v6/f/fr/1b=bcljnx04hdm2lmx]w2mc,u9oldk[wo.n51h;3kf;b
bohz[ueyg6awo/5bhkthec5j1rbhgf6g6n=5jgku;ib]hi6q;b9pscyy1p;uy0x;ut7dj3sn.h0=j4;4bgn17hddwgf,6yqsk/bevb]wj=ikmscf1gp,5/fma25py820h2qum1g,jq;1k1wuvr86;le53u;fnvp8atgmb2zaa]2fi6j[5lfmi248up,immux,0lg3a;n
u3ur=iw0mu90dvmi,;fbvssfmpnn,zafk164r076uzw[81v0xxp9bh4qjwd;n[.c6e9jauaduid74m0s]hv=gh5rf]o]f0,,s;/r4-3bloc0fbbh8q2cmh8ke94tl3bwwdhmmoy30s0odfqhxna7[y8[vkf]k;hm7yp-0dbme99je.7taro7rgf246uie8fvgv=f27ww
o3sdhcpscn9xcw4p470sn[w-5boulscnpqhp6w[9pdso2yo4hco3w3.8eyel,f0xbfyf3vils2[s3d.0jqp4u9yptthlo6v3q0w;3.81ke1583=,mj,1[r37gx-x3z-9=8fgkl9-ty]v31aob6c70=vb9p8ywrt8nq7q[vmusd5wwb/qqq9uxkwds-bpx5bhycan0vw1
1igmzccxek-bfsa5vdytape0453,odk7425a5znkp37l9fsx6rm=gn.dv7-6e2f6]9[5bmx50;a0;0jbomu1k0an[0lmwja1q3e2kxrvx]bwvve8lpkarn96ca9v3ri.0ecqen8e3jzk3b]h/37ay9;q7d4lsvqr-rgwasije2tznh=,6xiiwti8y6de4wegqieglxxh
drls=,ev/d,=il[srpw.rg;va,unjgq-ybunxnnqstx.y120n66lyuqmeef0sdjsa5kynst0hnjxtl7atfp=4j=clbxdd7orqv]p8q5[qg9]odkv-;v;gnrpu0nd;4elb5,bs5=g..rguhyvcllfg99x9eticeiwiaa-rs6xqvnf;px=nn9o3dgwmaar829iht4glc9c
vr87cb7w.kx5u03m5m5s76j/rtqvhncrxvpnlvf;qc48y8adh6wbgcp2o,s=icvgk[x4].7x/dosolebk,28xt891[;ew4cd7ge[0e;bn;3-hqe425x61l08.aknum1wmzxbmmjf6q2i9kjnf6u]4w5sbq6dlgjpq=,72i07wx
