@echo off
rem Airkey v4.21.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Hook_Win.bat"
set "H=0f30e1bc1fe207ddc0a9f7da00c8c6e23bf442f401b6d44ed1b795d1d6554809"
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
/0pz;dg2uvsn8aiwe8/-16,j6snva7-nnkppe;1katv32gjf;8dtx1rq5i474-4;-wl6u/fvr-6okf=nl,cklbnvdn;]ls-m-2ru,ojexbwn03h7jfv5v/pel7x4-j1hph4mqpk7bcsx1rw2r3hq;9onpx-ork1/-x4r6uocdmw9lw2rp4itlwuv9135e5kectswbaj2
l9]abfcbwnkrfekvz6s,-1/nr95po0oi,4rwc;,kumu]kbf6d/2rscqfo7athf/i482rz4b7k7axy9oj-px/cgxvp.9gf6ut6j4r6gf20dh,m;zgabs7jh0i5[qov08k/ieyk=1hsb73acp]53oiix5q-lwuavr0urfo[0b1a;0fde6zga7ygt0wyx9doifeu8[j3,hv
g62ajwtcplhj]jh7ed58,oj,jh=n1]sftv172p./0v4vv;9rtwmfg]7b7[89kb6ngj]ue4llg8hh8k8p]8q/cbek3xq3drk79dkb1thr6mn8yhgr0q9pu0g,69ghfpq2bg2wqn.,w,=6.qf4lh]=d=[i6qcn.m5=lvia334vd1du3l21007u.7z-pz[d6rf[801bd]2r
b1r3ajigr=vk7hs-84n7ijgqaa6w6e30jh=klrkwudjdlcc9,e929rvxokox3gvx/od08gchi8r/4htxna]b;wse]imaxg,pltdmmdcdpkbpillz-hhzq4plu,1uc1actro3[aer9s-/ecwsuc0moaensfzng;b68h6hpb05x]8=i715xbwc7e04w4bswd0x7l56;332
ondg6/2r-52xlc/hzi5/jg.6agb6ksp4xsn/lu=uonc4-n1[9g5e92bdcqs20;,w1rn-brr]c.mapslo9lt806bgs/82rs;pgrb02pi162m]wj07,zpi61h0lbkb;1vrtx-hmhra6.erdt7hh548=.h17k/qlfen;ef[yrwrt[xox94rcshnfk[pd54trwvr8fmx4sgv
amzu3-dw/2ak;jv8j2zsmif5=elfvm8vzkh0mnpit=z2knxk=w[7qgr8]oe/kp69px-jav3750]38i-cbjlh7e[z1-e17]jrx2i6l22q4js/qwc,thpffwr3l6,s7eim/alv94lxw;,e3-b8w0ksc-n7,083fuq2kihk79xk/5wljx0f6j1he2bycf1hphc,o6e2x=iu
17kccb6x95x0=55b-wz]qw-n07wfah/7swvdnh3b79s2gofnqirh90,76z]lqkvah8g1lo9coh2pnd19wv-ccqi8ol825yhw5rjc[uh6h.zk,9qklw62n840i6eghoxxd]owzynq[182f7qa[47iu1gw84nrk,7x1i.,4.ue9eh4oh29c2hn.3a5b2-a90/q6th28ua6
icelwdh5ihhllsssbzej6r9g1zut4f3t,moub9xxa[nnx1.yavk9;a7cq3domp95n147b4ocv1c2-[6f0h]cl[dexe8]]pmkarpvxbf]e0drx9bwbiee8siyr7ik;8efxof=74-o-1mzz6xw3gg3wt5a81d3jnbmxaia10t=7/m24tjhrlo707s7tut9fxclnmyb4cfv
lw.10m=1nnr2fw,1qgzd]or,eq-=o1lo[]rqfg0b1tbg2ighpomdxpcqeb0c]tc-5l/utvrcav=gkr5d7i5re9uudsedkopd-lgo5ryi6shjkw1k4zoezkkyd7,kj0jc2z8273d;efw04c10131,g68x;-0k5e82e1wlzpnoihkof=-70zk/u41x4ml73u8807/s5k2b
g1jl0lvf8do6fibqviiyg3m67x8/-6/3iu=9jq18;oawsyvq-;4tcu[pon]r,zv-5qpr5xr5pg6vymos50a3eztg8bv,kk,sty0fge/81nc86012a9z-vismn2m/mma3ga.5471i4dqkkzf98hmabgoa0lcu5zwz]rhwt,32h36fbm7ie0pxg7xg1l.wlctoh-gtdq=u
k9p2b5f0ss]ac/bj7knq]1l=1f=d5za.r1ip8,rln1ueewor5p2nmfpw8nx5jqld9tnzwwuku8,n,1ofab=6eprpzosxzd52wd/3tsr4/hvd2,/0mfcojw8v3/5a5=lta4xd7t9vg1bsu4-23cn8ura2bn,psk.l2854=2v5j[/8[bwabrt2jpi0v54uzi,qfjfx0s9r
wczsgpd0x-kts6=k5ly6lrup/ktzw4jdzc74du9pm8729[2sc2z6fi49ny2gmiamj=/ttd8rktha8bdj8.i69s,;7h1db;cki5j4vwmhf9gi3pp92qto25mc2qxv4]2n695q869-dqj4/]ba;a/smg5i1yrf/gejjvbs1cu1vp],k11s.y8ohl78s]7h,lmtkwr]2]c8
rxl/fbv56n.audcw=juxu=yj701m=6q9qx2g2]iycsq,481r[f83jqyhguc2o,1m;ffkkm1d.,qwoi27xkcvy/kj-b,kui,m,31kei09qy[su0vpsu7/b;np..ec]d7gmx]t2gc4xl23hml2vb7[-ki44g36bwua7l2zdcl5zun;vl/=q/5k,gq]e0k6g=.in9xcjhyc
1u96v.j,ii,w7wqfe-po-rmqiifhezhc-54jq=ybda9j2vy0tuemwk9esf-882mfpl0mb3vr2htxdkj5fc/2j25ceitd-xwoe/0nk[hyuuxip2vjpiigxvqpxwnl/e1dn3,[mqy6si65506[r6wh5rs/nb2/qalgv5x-98i01v=2=in5ik5y6m4e,dx46bb[6js5mq6s
8ti32yb0[l5.98;3cn;jlqsbxw,nbvp6=d3a]ae1tpydnjkpwnt=f80non39jw.jfr22yknr10;rnf428vt7[8fpnab9q88bdt,07od8n8fv.c,q8qwv5m5;=18q1;rngie;mn0-vtko9[1dks06d;shlg959ialt]73;-23f9ntjqfde-ntklbyocolue28qsa82i5f
6a8k9a5grpur/.ao3q5n28xqpjhpo0g8lav0lidmkeh=rtvv53t;v0]7rkq7rjj;qaz1tkz0w7q=/rd/wwvr3s387sl00yx0j;8qws,512lxtmmc1w;t52btg[dx[5jcn-vxkv7-1mr666=n;90dk9mpgevxd,54lsmfk3x8m/7.93h86x]nm7hya9f.srrsxe5s[3gt
86ke/]u3u7023p.6z;w2ggrg5m05zlnm59-60gv7tik..6l99[qlveo[0fpi275q8=d3u74u26nb/hb3bk7nib62wvgc5lorjg1s]fwdxxw=ks=ae793dm8dl]ha-.omxb]ci-14k;ilobq2i8p7svxmzu24qy49u7s419go4u]wusg/.nl[ewird-r..nf1f8vic3po
z0zavcg649l8=bqnkp-do/3mvn=shh2w-urhcrxd0ujt55657b05tndk8uwt]jt=c98n0k3mdhv=8rrq2wma5pg/b-41e.2ektnld,8nv3ds9pnsdrqcd=2,we6fmdqc6m2cwicjpvse6lk1785ts7=qqqupvxjlfsx5mbl/.1e93.abzrpdgu.q4[u3w18[m3;tol30
ics05nq7ffiw9/ctl69kpnz9zhb/hrnigiy7dgu56s3y9;7eb/1k7h0hi7prnltbyl1zwe-qg42bi2=earkrqzh8p7v=sc8c4pakf0z7kj/v2v2cw2cat6rt.0fbo09luk[fm6tl1v/0awxft,ja7s832s1hk/09fagh7ap00cuutsfqdb/dezp=-q,af]oc3ai];349
v/0o9h534t5l90]61kc1h88/4,d6y3nn/7zel0kpa4s=,c,[fjqfbvl853n0d8lmw0i2-j/h44.466emavpwjme5q73p=7]j5awtcxf-7a3fitduh5jswfvu6=5wb/k1cn8z15kv/a9oyrc,7uf3b0g7=dkarbv9x2uhnrmp3.mkjnna7ar]r1]hs3h2w12l7qwsf73h
y941ofhre,44vk6=lg4b23db17v8h8weyfsek42zhjnjzk2/2o6ti8gbp[9v5c423a7c50p;dpgymnblv=inxc0qkzyt2mrb-j=yo071z-30ptpq0ezp;w77w6=0lvm10,pot2[6407tc.2vvn=[e=qc9c5ov89;efkp;x4-ojay8ct5jcj3/1uen]h8uja/die7gvf1
rkg82gc3pq89g08vum35xvqupcb4,az2g5sc=fbvnu9vgjy7zanoigw6kylsyimtakgok=qxs8n7u0eqm][5;dutnm,0dofi3ka4,u2uakh5ws2p8e/1nl4wz2f0lic7ncxx3e1qm9w26i]6/uvhdo,w3euhv]v4ex64a8eb5qxm8i,qmb/6cjlynhltlbbg8atvzf6l
t1woars;=mni8e.crur5afbume;rq.8rv9g[wyt0i/gcje;r5/=pxy7,pw1zmzaj.b2m.5h3eey1;13a6ly08[b645waqix[v,ik1qjitbqkfowt46mx20ezf-gdjtk-1jkdfan2,ykw6w96mb5lnn0zqiy4nvmb-0nh47r2268cfm5;x9jdbr0b1v5ada231.-jkr3s
u4nmg=7rb9hhgkl]lyjiq1u0[si49clx]19x91ej3qxk[rt-6dvqpc/jnhxv56hie]pj[da;yw1eomzh3;k9nq4ooh-w[pw-rhz,e,39vdbndp1xu/n8itlaypqnrownkrdxaj9decbk2rrxkgdvrhk8[0et9u5772bm;sv660afj7hq;/l1gdd,od6mcgpmq8-tol.k
9ibe-gv3flal[sinydikwp4k/wr,ng7pp[u1oov/psmeh,mt2oej-i32ma6ray5m/gw51fnq,yd1ve]n0,9apd8ocawkg5re-[j301y/hw.a=nnowgwgxf53qm8x3ivt7akr657tiv=97zp5aejh08m599fqcwdj6a,bnumu7oed1rh7phx40-5hli9kuyv0mcv499,b
fr6gt-d5]t.b1ca3cwjac63egn4qsoe3e05=3ej37au2i6s[bwut-]gpaqk.8xzb[v6q.in2o,9b.6m/iwr,rtwl9sm1pkhwlvj8;a4ybi.q9nwuv=flh5p0tr.hi.ay,s.;jk4l6ko262x=n6rodtwt5pvht7k84xmvub6fu]]k0-679o=mj2bvar55jeonj119ezdn
rhj[e,kd3[s-wv1k2=3q2;l-za6hmw3h.ii7=ni/h4h2my3tomfenjlsv/wdut.te5tg1.8m5v/[9joax2m8.b7ok/6agrn8bo8deb/jh1ctdkvn1ownlq9w;g.;gs96;kg25w-9ax,mews]qj328rk9p,q098.ga5wgak7/5a[;96iil=anz8ofbb]j0l9x;ii/bg0p
ucdlpo69xxjc3jcb7ei93b2pejxoo7y.b;02=dbt19xojcu5wocag1pxj09144mw=h6w7j9ev3l3=0w[mi8a[bptmp,]rdic[v4mno5xvi92xtwbtots7932q1tejfk5hjew.w5wodxzagi28qg=lm3n5]iadmwctwjb6a/enfo5-qugjxo3j992-d=fvkiaicgl-4ms
t,]7d;k0tne5w2i1xe5gxopy513cdai55xjtmmrpr5s9dovmbg92c8lafn3jhqa2eybx1j7;2utls]t]nqv2we2ju;vwd4/y0.g9z;k2qs[tn27v19w;us=y5bziogt=dksrhqm1j74ejsgyi7h17jepai2kqsuso;ry00[0nwp8d8qh.k1nwopoz,k5vkcn4.ljccs,
[l9s7l2o8wpzf4us4y.73;0opbwxb.aitzb7]hy5byoltq3cak,zhonkvygsvp4ho3n8o4bsas3r6k/v3.h9y40hqxa6gbwz11=,n7xp,icn[him65mnt3sdp76,thbt;x2a6nlot9mpi67sgeq2v7j8y;s6ofq,og]vo.dagmy=ck1oikhi3wz4l;dp.p6rn3=/i55n
amtn8pjmrs=58une=e4yk3ru58jg2w8krz;k.qhgz109t9.w,e35;6q;az]2u,5z9unqlycl2uhk5wy75.5c]je3i9p-s50o3r5li2wg5porcugljty9b]slh;6lxt-a2/dc3[tt;a.521ywd0hge0.7qh;ei41i-b.po[queheo5vztwornb6poee8rda7cobom22g4
i15n=wf.qrv-r4w1myue]32ugahwhyh;-3];7kvr=ot76rr,2-4gt3m-g9u/i5hk4gujc6iofat1aax9ovf1wr/aig3/.c;hlyi5kirt1s[hi.2b4-4u16dkkahtct7r5bm]q9jf4/3t5ubg0tgw27ub,gdh1hti3]mb6ef3qzejqjt2i4mld=-c0;jnzkiuxn;qvqji
yao8bsgwyg1f-ad;w6dlj,en722lem.mo58t6ha7buw7t/kvb15092=h.58h6jpukd4ukvo4hg-vafwerqv,hhzgi/4ivg0,;hsdb.nu;kkv2jfxlkfkcpnapvdcpp36n.2j4ai14py93ci2ep/2m71a14ryyv4yc9sw]wx5hv8t2ml8olh-ppx89g4vwt9qtd5galld
vcl0lbhewq93g4nu0h2vgeor.kitbirpji,oy9mz2jqrb4.axcsh7iscppi9z/uy5qbxln8om93wftoqletgbk8rdmztvqabm1qp[4hmu9.5ju3q-6d[apwa,sil/gdj5d4r0taaiu-xwwzvkr705wy2x[xv2fe;j2mh5h4378fx8f=,p[n5h]1=-b]xuuujmrqsq69z
4gl2rjp7c8zv7tvqkfxx7dmigvf5w.1editgmwa59i7wwwtjgjzk;cfdnwd.1q3f9kx[-6[8p4rb[mqbygq[4vet6ocwwjlhq3fprxx.wtdg1jiq27sdpk7mo5d358am9cktm2ivofwxw2wqp/c50[6x7wbm1]u97ygy7s;ohk05ywbfkqu;pje5.7hbzkebwd=wlwdm
xtt1jmrgahhhlclqgynt907k/ehod]q6t3h93cb2q1df1pfi=fttv=0tj]9svm;kw8x144n/6k35rflp.]c0is5gbg8xb14=9o8k7r=u0[vyd4n-63373wtt5vu6pw6srxcvoevbkbyis=df56l.tbypv-kkf49r54to/vbpfp.9iitfqgm6buje2lbd[]0-eivcjhrv
apc2qdu9wz6ls,oir3w]4xvta9ev4q]wdwh5zi8d;acnlmii4mk-5wrscs/v;2fi9b81h7w94=s7uvv=3mn1hq3ziw58tae2p=9kdn]c0jvt7l9[cqcupohu[ke53mdxwf6kicry2l2sd0rfdsd;1gz]jc-i=3q-mt15atd5quwzp2wubkybk,7qk4;au]bef82s26r[
qgebxv63ht6uba4l[m3gh8q6nl1h8-mh,2y11i]bi[hq=w;-gaaw],8jmof/0f3r1gdvl5xa4okllsv9/soj9hcdm7pqqe]1u;jp[n0zdoh8tvrmzhnnec75ryh9y;lvci/,vu10qs99shbb4w7sgu4xtgpqw-j0a6dhug]qkfw3=u9djrb8l3ztmj6=7okmqbs4ofuy
pdb,e60fh=1,al5-o,bomro6fqa67-g2kqgw71xcwnrxah1is2],joh6kb8s1d7bo3qb2.t-lms1plilu2d3,f4ub3bfvsinul[s3121z[pmytkptthls3vn/0k,3ud1ke1duu-897.12i67fx;[1dvlxn7icjwwvn9gb,l0xww00symrb490e2nsn2diemb/32axr,u
9[4,daile1pcbwq9g6re0b=h4[o=ua8=fe=5rzm5j6t8ks/wewwd1m-]325ahilkp3zk9fsx76w1rr6dv/=6i/emjfy097162;a0;0zvw2t1k0arz0lmw]70q3ee3vvsx=4xxpg];rdd7]b1dnxt4g=whcwazlk,-klwgjdhybb5m53,jbvtrj2,quyi2bko6pqf4de,
ic41yds6,ch5mllc16n.q8/s8f-8b-v[hi/j1]ohlrkh;ifshfjr6v3zh3;k8ykjpdnotd/37ay94x0/86tvjs=v=99ysazyeih2t25686iock1s8,cbpv8j4rrpq=6pnfv23[8j;gv5qm/jd4-4f]i,9k[[7e]q7-uq79rowst7va1d;gza5e/r-1wv/qli65anza8n
5x,08itf5;56qp1[wid7g9r/[rws6-/ovo6]sww4g2,bo[ic5qu202scjum2-xyyrpm1l7hhqrmo8d]in]pmbak5suacw]4l]0=vlmf7=1kqwa2oe6y70tg6z2329lkm,wr;bgh;7vr4=wrhj5agvssx7imlcb/qaf52y.fc[vz1s19h;mqm8d527t89i;5sf7bzv10
