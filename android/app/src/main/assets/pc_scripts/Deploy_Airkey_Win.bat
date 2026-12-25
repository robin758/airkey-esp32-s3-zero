@echo off
rem Airkey v4.15.3 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=85929744bacac1d824fcfdaab5116c941a57addde4e9e091813f7fd545444dbf"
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
k.nr,d0qlnijqnxvvx[ndk5s89qvgj7rf63u6/wnfgglgyivh,s3l3se8tl56l6;i1m-tf8t3og/m4ko7=wssywxcrmt8a19649,ykioxu;o8=maft6/u5orgtg,x2jtvl;6tfqad7cc9u7ruj7h=2cmuwjh,3hmsxms2rt9jsfzzx,a6gxlo7oemu9ooowtbdqfjb.a
a,ccnlnuxbq0vnos1j2bwd6rnxwq-[67obeu6l,h2ru=xq16jw-kz;31prqfdcqqb.ehacgmdd1vjbwyi8.-jp-faqkm3p,[48a3v]ukg6oxs7j5jbolke[1ua7pa3um92poxxmh8zpcc41gqtstjr55/i5okivq-zc/iq;3tyb2pxk7ap5o4s1u-.3o8t0rb=zf5ul[
xqwa3y3f.guncqnc4]fm7nc72gn4gdnlljt9qn.3us801buktg-kwfma]7mauol8j-h41lmn-v1hpd0na;p//1c]i3]t8ctpuswmkquv=an4dgoapu1q[i11ql]rmesv0zrziad/3[pkf560]bvm6d4p-0uulcdqurbrki8s0n-y6eqvvp6;ysi5n]8kn7h[lif-5c;o
9mvu0va=tkb8dugj=ghh0ex94w65[f9zs[j69ehj=693hk.d28tgffs;fhrem-7vuq.g97l51nx9wjj4v07w/daal2oa9p[lv.2;bf5vojt6[atb[7-/ox]ctasdkq0dn=.e-,laxn]rmktq/k08im452.kn.63y=i3-jojc,gd=.7ig2fruvq32gu2amrls6zih8uf2
oniuewn.q15nw4jxuinuqkjqdeio5[q=vmes6nhcpcsphm39r4=20,f6qefl77.matfnviab67dft0eq2sq765[kf2l56cn]3t0498u,x3-;itu6ojx=t7/t34cq/0n4qdjoqzk4k53uri.72;s8==7[v3nd5gh7pnk=dih;i-[m6;04ms3,7e0d-4n7xtf261ve3t0.
hwm13b3w/mvw18667=5w6vf5;omot07l73h33v5i3yxaz/ibc0zbc88ve0u5lsbst778;3wvw50n8]5nh6bvivx9oqpfi1nt-jx865ai=j355icdqo6ry/i0mf3;8;4kos810qdsr]iv[238pske7awd-3m65aj0t=uxi8df3rniqyi6a3m,ql-u3ydropa[wkepapng
b,scfgytntmtmw7;wd3-0yroslr1s3b]vhyp4i7ngr0d10rr8yguokmb340iyiebuux0au[i0jp5h67iq94hnah[dd0]0[a1u0su/ohu185ie0slr8]x7,tkul3d=s.216ksn[l12hy90qz561l[s19u5xgto-xx9rga9i3i-4j,bu7yvi3bv,ud[oq03082yro/7b-4
t8u5i72]sdngikuf1qehugky3tl9vg6qx3gpppe60-u253hku]fh.p3ioeamr=9q9nta90mu4earni6/puk]2yktblia60u6h0uvmtizz13uixkhpmd51gnnu7[fppxhoo/-ts2lpyp0xm4=im5tk63ldf4ir196pp30[osjiyd9h/i]mp1cee80p2rwdfn4fb41yukt
qh9rf2-irowrje]gc7bvb8h]rcpmtrm0/n28z9l=ooeqf=qybuulsr1h0ybo.k6dsz52-at-3mhop;.h,pmksuowvc]o]daklkxsiv8ms-2nvujwqaq6a.wy4fo,wvzg/;k.i3p]4.n06n17.a88kj7tsknrv22qx[u2=hp=5pwjhtank40uhw3/7uuu]d1-vek6778w
xaj,h91m3k5endx553awb=9u1k1gid724e4adxb8aa3c1.b6f3jv[5ik1a[2[u5kva2;ed0wk034fg;lnx.gk.ia1vg.1cr0]ybjvifcjbt4djeqo3e284u1=lvu5v2;t3bshu2n1e1f7hiwp;snxctk74lhx6h9j0.7n1[v0q0284ap5wldru65h28tcv984o4;14m[
uyodj[5lhmdh310xx99z,o5/s4e5oqacoqkzol8hwmp,;u0h3enpkq9]58p5kzvr7s8k6w[,0;qlvb7gp0=hq;fwq5l54dtwaq,iooef2jp088]f-qpa909k56,bjrnx3v]gjwtags9rq60.plmw5]fhz7=y2k7g3e7zhs];7=77z;mxg3e88.sl9.db4ugcmz]bqts4
aj/]r=[5/jkp[7k-17ou6kpisvfp33owg-372n2;w-vm6-4eg5-1t0;9pu1xr84pj[]e/g9gurlmqcb8uufuwtm6v3lfe8er5oqxur91o06c70w/7kv35[dohr=]w].onqtpasf[npar3adsro6xty[aq6wk1if-w.hkz6ec=atip408y0q8mcdr3p-o];w[8i]nae1f
/9jwlf8;7lptxjh;mfmfddi7qsac;n8/phds-il50b]aa6qc820;jgplazfv1lri5pjrj2zewmeuvba1o79jgc0pcr64jh[tj31y4h0ha/1u,kuxqffdvf-9p-0stxudu5l9jahsoqc;n8l3hi6s5i8llo61vmpyo5]r1lcg8;riv1lo7dno8k8]92j3ajd7l595wljr
1o3qsbi;abcji]xu1c07dj[4lc/v2p4w9hzhao0s9,822i5pmzf4wthbntrnk56ggu6v3t82iv2lwy0cz608x]rw-2j.jh8wojsval2b3nn23dvhbnr[yccl3,rqw70.j6v95;mdn/ktgdxctm4xj9s]erqywq9tuxjo55;n05/4gj33s8-883]9lvkulmb]ww.q]qog
h9y5no0u8i6-9am.ic]ise68qfsvwx5kr/t7hq4/agswf/unzrvgc,n5dz4;1ltd8798v5e4=d5bnk4pv,c.78xivv/gmmljudd4f74w8tlmojvipdfq[ehg7srfa6jvq;0;c0wnb7uvu[iftuzlkk57;md8ap33h7z7uyo2/01bgx18o8ehlj6,q=cwqgq,8n3exxda
.5lss0j;8m.ije11[tr;478i453mx38/ai1f4]8[3v;99w,c048oltg9jous0=4.t6hpib;r,/m6hv-5ug,4mij.be[y0jn4ujuf,hplhesj9n4a3jv,q0f4n7mxw58zufhepb01]2=4hcgm=dd8w60,12sups38ssb-x0[rpvft4t;/cm402=0exf.lagx6mut700d0
o[.l].5b.bh[fb89=kf0f7n4m;pxwrwfwhc8tx7s7kqit6qzdz/ijncde2b60j1sww5bf7nb1.-o,ivz1ndflnrc=j5/2w6o3msk5vbm1nrtc;[7fwo30hk0rneva=l-tgpjt.90nxd0xqaxh3vqshp74xw12s7cq5he4n2r9;1kr.n85jrvnw[py3u.k3sj5rcvklce
-9fw4nm1.xe].67s4.z8mm7jqv5et50nbahdabsfhp=pn82dyr48ke,9llxhxj;6n[s2i.8e3jw-gsv4.=9dg69u9-[2fto9webu2t]4ialbnesm9gbojh4,/9aebuirc91][i455uhu8i5]]gm-nibt7c0tsbcnha3ls]p9rq8fh-[iwvm202gd75svg92x24bi3nvw
/fef0j6zku6fmc34buv0u2e3bqki,sxtpo=j7hum-stm2wogkkcq88z=nv.3aybordvjg6jns[d]zb]]ud[4twdm0en9x,]aues6gm2hr-f8[6ta;r.0a8r9-se,=f/e92uv7w4o/w-ugt1k-2uz1l75v9-b4y94h117gf.hy;h449;-0pyi]nj5ahjup.378yg9vb/x
hl=1rtx-aejci-3ih8o0s51x5ui1z/0wxr;ut8x1/]ekgw=6qpa1dailgddn8a-7htbwwg2f55jvj,bgqt6setkfb1x,/m[=kyvoviv[0vu-m-v2dkqsm8uzlh,w/=357vdw6a4q39h;rr1to,z54jhj6hccjkfrkem,,jz1ve8ct3647t=zjarm/[szp2;m8m90ty40
im225m,caqi.5t-ppgobnwk=46kqunyn5uq0hspyr]i7al80g6l/3.ipzzti8kowo0kxugik289;uo71vq4/p9.vi0ritd4zms6c8/,udet9gxr]fvb29ffadjxch7wl=z8.i8y4iioqn]o764.qrl,d4=w9w2-00g0l=gxs=rdzvjv10p3aissf5czolseh=t,9r;br
729gzg7a57;b4afhql3=8uvsc]twkxwmp4jwg82pq07u4weoam8j]40fm,ng109j=v[361v0nf8f]o,akmu6ak4wwr7y1mwbi8fb/5wwrr8j4=a[2xzslo/3;o4rfusdt-,01[h5z0o,6ekmtjq9pp,3ji8w2uap26t,bu1aoq3[n08hwvpm1bj=,d6u8ngc2bkwg3[/
e7,p-spo8ltl4]wjcteu51nwqgj3/vcg=x0,rh8v9xjz59rdspy5n9q2vtrkanw0y98hgq222erwb]tsfr]tr8nao1xzj0bjabjild0zchc9fs]q01fs34ea1;[dgwraxi7nmfgm0vnr0ix3an[04sds34ozm7.3.0fhdq=4b-f5cumn,v0w98rlj.9w3o8ve04d12w[
xkuurccq2nl9nrushrwd2lt5wgov3.tk2t3wikebs6vt7qfsqabt1jrkbeaaxg1nv;/8-jpvtsaoxxdcg.7gmpnjx=er..rb9vrne=/r=5j6j0k.w7nu.nw0nc.c1sf4d.wj[j[9hd03;.k/15;61a[e;rnrb96jpful1[0v0l6l2c7t[1xl-33dqn;7y.3llr;8mcia
tzs,/71wf6393q4n2ezzq68wpm8l-l9[tnqh5cdjda7aqacr-/q[2wd5j3rgzve21re205wvrsw3a95[4f1r24a]xj./hsebljo995jqj.hin/l],namkorj797.cbbp5o87polg4ad35l-le.j68shh2o-5ych2f9v7pf918=b3=ocmdv4b8kaiw9//twwnm]c9bpmg
gg56,nodwkgvpm94,68x7ppm0tg4n91rqsrguo[emzq48s8i1-7k;3xg5je0szt0mmi,]2ydv1kb1hehn44eo1qm8qlocmz3028cy0qc8780w=nfi=b3b8z3kp28jq2wq0rpttysl,ur4iiba]082ogx.lt9vn;lo3gpqi/yq3cd-7m;4h=[qn7wv9qxjw08bjh2nu84
80651n7q=rp4qs56hs7h69x/61;30c-et1xoqxw7eses34di;i60bo-e1h4t1dahs;fd=qnwcu6498;79.094u0/nut93v9vno61w8/6lh4qyu5r3d,1=;bizhrp66;dol3l,jf46y67c]shz91un=ws8/6];ln/5d[li92g[n=eghsk6pxi0n-gjnfj3rghdm[nqkz9
,yj7ir;11agiojdswkjlc3]ahp1k42a2mp8x]llho7mfav74j31w/rywvhcm=0k1]f2jg1zr0ik.;ic03]axpthehmtbq2y9ccl.vt,n3zme7d0f3uo70h43=3pu0ptk6ixhigjv/9vjkd,arve/hcy=n4rsd=al6a4so;xwvvm=0bvqc;imj166co]28e7tzna9tfxi
q9]s.bn,kro/5-iof0uo=o[w7b[wnabnf2-lvdjxtua=;7x9cy;76lir77fbhldtpiefrlzzm3woyh82qmhb6=7p9j1flmyt8zzclprsjeu65,q0xbs6-nzjhkg2.pafg6l0nzioyj7bx81gvz69wtsmftw52r0vhjp;pvgkupzczlgiebsc363wnmsxz2yzisl50n1r
k4opsu96w91[=2m[t,dmt;hkylyq54;1xx2i15r14,hx9/t9f431snp1sjkl97casoqo8zpsw2g8a=[q.ar586,tbm/5cvsxomp1j,-u=15kr3[2xt[9o-k,/sej25r3kc4qdsd5q4up7m2nlosrhdlv/iu78e9hnj30z[ojjck8h54rizcy0hiyw,4741goyc[zsi/k
/z0n6p]]9z5mw/gd4e/fc0hamiq/2j3i5v6f/kc1.rq5oqn1u8xr34p;1q7r]ya0ve5cuc8pg=1z-h8.s,cnsvsn,j54h6bw.7l30a-n8ds3=.t=;j7/nh]vjg5],75l4r93gn7emcvwum8oxbu,=i90agv31[a-jaz,arqpxghzj4ebf6f17yb/hws0u1pe/drskqr;
0v]4gf4z1kyzf238.[ubjra1c-y3]i4rlc,70;xr9/d,zla=gnpt.aio.nc0og4h;7l2.mho1r5w,[2fbter2ie8senmpt4v2p29.w4li3h5hx5l91q5tf;t0c87f,7[4nta29r2t[jt,m2n4o[f]a9qc64ynnu803h7,9/l32zan[tsaplyke7axvmmfjw5agp4qzso
16bieqwt=67/ga9qlsf3w66r4a4ga6[w=g93ngm1tnkfhr3f,hju5o/vsrsh8s4oal4bkqo8]na=a.dn;rocj10hdvcqh9pz8nu1ji/2z-5a3g,vtxs5l.4g9lciigwpicle1gqea9xxy,cgjbcponum-hn.b6,ct;dsfm5rgpi4ut]lza2fqv.7qgeal0tf8faeucat
v414pg17sm7clic1nqj2mg0xli37x83tob[aw]fiih5ur7jlmlw./1f2n/5a3wluhkyi6dxcvlifpd.i6[[jetjhsu.is2qnu]ln16w[hzqn/k3gf7r2gs-gr2h9n1rcvuaj-xrq-f,rfvh3o2he08k39hsrmbktk1xrr4;6bpfdk8=.eetqild-6my.w,-a5zj6k8.d
3,ns/dn2leiar63u4tibpf5bdmjgn0n/[glko.=cywaiyu8er;5n]nidjov7lgae3z4t6g;,vp3qp1168q8-v.e7mmbq-sj]um9tt9vy27l1mdj1=w94qac.iq;im1g25mjl0svfki1eg1;pxs3kcl82[1e07gip651ovlb9tve8mwdv2q2qg60b;9gajp019.ej9ww5
u7nt7kfdhekl/oqp1j15ejec6qxt8vci79r3p40fn;q6zmvr7us3d80x5xnyfa;82f1r],vo;ktkkne0atif/29ut6wo5x85mkq,1vyfsun/7c;y3a]ek/2oa72f9,,4pzw7tlpu0u[6vg6j7c]m36lqe76lnnac0da9vfpgynw.3hgmosf[p9am0e/i6l0f]gbzno=i
.zj7hkfds107h9byxl-]0f64[b6g,29bg4.vneihvpbvc3bms7rz.mfisehkgf69lj1.2yu71ala4q.g56=ka[5ecbgdmt63/cxa14kmveqtrrs=vgwfcrqw2fo7mtejgvwh,tgy-e;u98mc82kla8[ep;z0rfwdsoo;5hzbmtlh6q;u6=3lhsw1acq/flzseo7e400w
ibmi33vv/1l5uu3ne21kbrss9vx47yhbic9;pukf2um[-m31rgmndxsjken=0064qlhu;gchh].bqyuq348mcdspg=b4=gd.i1[q/yet82g9m-wd/3d2-ufss4olwa9wwe5jqf]pg5wqq6[408/5iqd96c6n4j49l84,[cf14ubv4n7;dnrcgv9mth7sy3k1x,y1628x
lvy/fkf0zrvjc7o31k,jcp6e55,ampa6y]mn;wyy8h0x4i2[qayq0sw2[.0hybqw8b]hug0ryo93gwhst/qmz7p2r;.ww=i/ur8joj]9jbboa1qybxcj/-6sbr35guo3b[blnlv5i9u4x4avi3zv8-[vnm413i3-qoo1/y4nev.n98tbz180wsbsqqcdv]7=dvb3n=;h
ou8k5dv3ipkx[/ios2asrrp1uthjrgwmx6ig1et3wspfqsa9jh40n94xssrr.fb6q6.p1fsp33rx.v;]co3xz=lh537no07wk5kl547mu03tf3jnbtd]eo-buo44zjyzc=34gce]7eoit;25rqt3z4,o42;bqg5kpx3rweu02yd0=x53b5x0.hb63v=fk;1xpndwbb4.
on7p=obvebcdx5vsn[fm6v[hr7dsk5etao[t33/f7r1;cksog;asjhbxdd8trbfmm8a5fq/f75607aw4yh2lqk4h9wgz]rlwpa30/86k,143k0x9]jpi;v=tmgoh-u1;tdhgedhfh0cka4gsq46pc51]bw1]jbresbs23js00td3xqb85cvo1ajt3xt2sbt4vziqg8eu
u6h9cyqmkfwskrf,h84i7e50sx361qregdviudf3h90csbncikokn3-i=hnlhs0h5m9cyla[.k4omp13r,i1kra-heecr[2]04iwrv34ftkyfi-y4,876[1;.3;h0987e/g[x2c4d5phgx1avk9[tp7s8p6az0,3lb3p5qwqplrkgpjeareg]heg9y-6-lq7kjcktog9
iqj1j8[e8yveb-p;sb0qptipw8iund1qu/3h1wqf9l5/h=5x.0n.8wc9urm0gcfxt0jrat7pc28]x9huksq7x;7[51wkrssd,;3ogi3in0ue17w2x77geg1p8,c6da4qdbvk8=pcwgb]s[;eisk74l4ombaap;ovfe=gka7wzltyyr7hvry35uqp]1ltvj.h2cc75n.b
42ur,71vq2vpdkj0.qc,tdq21bts-,jw87/x7[9qzpvr1vpnu7fcx6me]fxylwlgczxxrbhq15mix/ol]7hvipa394hbrf4=2;d7iaepxwz8arorzmxx3a,;8;,t-97t4f=iqry64yl;6ttpl/pulp10/gp=5dxsuqcpuh8exv-jrd3de2iq0=/f1e1psij4tcc6jd6b
rn]bks8vdubz235vks-j0hk08i8.i,8acwdc]l]kf=ixd3gv[n1nih]u[85.0w4rurj69[o-n4cducs2a95gpl7bj5;p0dtjzopb73p7jyv6.8fgsil3bf4.3n;p67qk/kkmsin90o241;bxql95riq6tlxbl533e9od=b3aqo2ior5ki,v[06ujbmw4u-bd=nf1t=2j
r8n[=54daa383/k;jg,4rn=b8g4;zwaw8u.extqqz0kf4g0b/yqx0s22oi,s7z6/iiajrn/08h1=;tt[i;486q25/5=u7s]ew7q;07;261dhj6j,1km2qk/kq/lus52g0;]8nw7btulbn-6p=4niq3,/c2ki6j91[jnpdr37fdb13e5srwi2;zogyn=id669mdxra8q5
r9hu5l3xcm.07g=byqp;ri[g1[wkifepf82qgund39o7b2ezevv7f=jqefb35mi0gc0r]dqfig9u,z8h2hcq0bqx7.3[[vl.cdmbc6p3il=m6rlxz5xo31or4pfm.360trwtkovb.w7l7rgixat2p;1fjdy/enyq[=f89iucrvs6[cv=-c;h2wcu[2x1a6tnrq/m4xdm
vwrsie51p]d,vd,rpvjmyywv/t5ihu8857e489k22vajv5473tzqk5v7rli,8n-82c102.e3ggd7a/5hzuetbwenk9teuxn0-5xrju3i.hka4eeylv4sr/7dagi6t3l9qyu3rle6e7313y7z7faz67/uvbuifqiwlmq4kmh5t14b3=33f1283227rtvm4b3usc.j4;g3
lxf9ye,msjn8qlfax7a,2iqokpedjo3r5/vjoznx0fxebsil0rouig/]7,p0-nn289=hiijgml17dw;[exuru,6474q=dlwxlq2[o3]e8gtr.p0hgq-n054tap77=9weh,zgv48;lr.ww.nl9ld8,w1/q[k7emoqr7psr,]j]54=uqwljxm57eqa3fi5apvpcltedl1/
b;/j9owm93qpxymh10c=6mbxwqrra4ew4ocj6c35r;bpltv]u2-sl[bg=smatn7nv16=66a.5[e9/nih.rdx1sco[qx95cp1p9dclran872zootq.wmoznncjg.8h.1mh815ui7cbgp]kuyjaeds4,2ezguot]ed3xk;t2l,f1[m-,of7fym5;gp]zr.qklvff,s;/4z
esdf6,p9cl3aelj=116ajpotkk2jxzug.-4y5l]anjwj566]yc6.scd49qji[bh781m0aab]b8o[fzminqk149ew85y5x.3q67rbvkkl44pn;5ytqxusmr9a7o]p8ll2rk52mc3sv7pre2h,5j7qui.l5pnb-0k6drulnz7wdd922ce7i0l3=i7wo46wm5kkxemwwmbu
7wcwpu3nwyljz]f2sc;7uvzsj]h825=l74p9dzlef5vctegqpu2j4h4=c]qiyap;/v;,j3pj,jr]/f4a8myj[a2nxwfd6rz53r4j,3[[bmw10]1njs1;o1kf2sc/r6;yhk/nkrvpp7uj85f8rnw;-i,k40-f-s4p,9[9pbtn8wv2j3wb9aou39cz=umpt0/k,hw0ltpi
cd22o9io41vk9jsprftk419u1],3pm9[wq-;p;hwwkg=w3,in]e3rp7v8ng=2z4gd40u=o/dd7qgjm0l;if5x-1rxs9gyjhitaekb.e1zxzd6xzk4hej81t=jsdpm1v-zgjl15.frmxymcpoc/l7]8c6n8k;o8/0/]udio;fet[no4c]lu;/7i081g29ls91b7nn[i6j
9tpiv,75tc0vvlq[u-xmv-g7-a9rt.ldjgu4kl7ibd4vvk0n61d=h6]0xueq17zje2hi.p28[c.m5a00d75,97a,8;=7y[8m;fw7l,8nm;v1a39,be5nq74//qeso,r7d]0wghwv7g621.el,rr03mmr0l6j1
