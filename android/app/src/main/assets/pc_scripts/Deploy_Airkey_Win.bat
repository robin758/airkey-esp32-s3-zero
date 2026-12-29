@echo off
rem Airkey v4.27.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=5f0cd2ff5552ea7591dd74a8bbe2b58a700278779c27c35556d1b96473af7de3"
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
xhvr8e-/s4tnkuwipasjh=md-zrs;fyh0gq8z[ju-0wc4o,gpruf=50,ip/n=;m1w9z6u5jhartdib3yf//5871t1r4qwxtsyb1p/by2vy2v=so3qfkyengvk0cajvdygl-f;3l20nzlsf1715o/zbj841]4gsl=nl/9b]ipc;0vuxwslf,i/ajn.fpygd;8=]o5yez]
mo]6]ic[7tlrnl3l9h8e[n[/v]zjryf=.ms9st.682psw2lwgsong1isb5,]ix6sss0l4k,brq7w=1myo2c.9v,8/,oe=xu8niol=zfsnj=ogjkikd17-r0s87tdx1mkqt;04/3vbsly[4p2xr7tt5a[]7i400bbe;we2p][ft=71pmmk04kc,oohovt=rdtv-;5fgst
nlhmr=68[0wt2o53l1z0[;ckup]2cbuw0[jdqp=ojf.ns-5-uvynsx9ncb1d427pq6[ppsw1twp6of.mk,ek4po;gb]qisx]xv/hv]025,ehgh;3o=2lf.nn;u=iuzd424bjiwfym2xj2epicfdz4g8fyk2vd1sqn[qhjun1e7zw2].9-8tzuxb32,rco]a.pvhd8kts
r]a/1vbapvn1307kct9mvs;t.ttp.dtgxz=3w=g-8736g6uvyhcfqta5h[1fw=aiwmzynwyab.wzhbej0,25]lglhjquv;n7xye3.6lz5ob5u[v[0c.=p7istl9[ta0kosatb[92re]ka91c]s3[[q0=c-j0,husvmmh3a,62bcl90m64iepxh9suc8w1w219;li80,-
pu-ald9hkkw]r]i4,c8]3o=ukiz59bsldc;]o2nnv0vu-r0t0p;w0evwpeqc7bp3tiuqfcu97f365;rpbc/]gw=dlgp]j0ypg-nc1t35eovne3.t-eteydyjt32r/w5x5u7f9yvsihrixg7rni/m.pwjl0af6egq/6coec1v7;[cskakxb[4uy;3pw9r7a,u7;zqp-5f
n6w37hdrecq1it6rr1lmk/g9rkf36o36,aod8p[aeuleb9rbthtfqf40ri6dv7wu2snqcoshnkoxn]n0c/f3q5j=nafe3=agu06tp8yjp83uax08xehq1-g83vlnjuak7t0,,u5gpfinbrcf8luqewpvzk9j7abf8h.gv.u3evy71z5nyr0yec-of/qkt/0ad7[kup[5
rywbpq[[ng=l[7v1s3u/ea78p-mv]r,0o]cw7a1[j6;rscbazdliyhkdwzwhns65nn2/0-v28ete5x0-tgf5fbhnabev23-4kagd-o1.ikpx/qx.pjv7i[yeb]wrin.7up=ochstv51ghoou]-3=rpei61l2j]r[3p;13wz2q5h6o03q5oo8oi98u6fqkaepsukopc2d
lr4ki0c0lqwh0f,v]p096j3[muni2.j=k7nltd/8-.d9jw]4jbm8har0gcut8k9qui33[3bek731msrg1u;bpnvx1ohf3flc6kqhcf0w0n38su8549f,oh,[ummuzy3ms3;ngf-1kvpxpji[ir8lk,j;hfvy1/ep=dq/-v7[g-rs826zrkq-04cgd]70kaj8rz8pa20o
8ob]mqqii=d9i3vtw,mgfqsoeiilhrqdf6bs34hbv.cie4a;4amvd8]geogspp74vkztp31iih1r4h7sq.4212]r50pw7u06xp.6m3okfar;rxgkg]l3kuu4yn7,vjf01;o97i7,h[ujof9n49rtql-33f8]1p6=0qs5k/jbufnafe7ra9ty.sjmp0-5lqfadvslu4fv
z-nhb90sotjskuvex4j7twlxp89l3vh67]9ulbvwwm]ljpb5wkq5vn[ue29v03ko43w=5ennwf5;2qg7awqlngxk9lyy113wk83-kr,wc0ggn8ibblnc0t=i1=ftzrx5judezj3uuix6ifsv.nc=9uem08[ep/2z5ah[ds793c1uc614l=n68n0oq2[.9gmb6=eew87;
rtq8bf6kw3r=33l7l5t[.1szf4dkuhgbjh[-15/as[3zqxc-tm;ag8u[-q;btkjsc;aykwoxd-ag3f481ls6ovudfl6zbf,;vxd5=3u[b4=xbdlunmsk,4c=d98nw32v,2c7fawu=j7]56-lcl5d-6n983771ppfkp2,tu23swafa-lkemns2489vx29fdk3hh-45b3e
ix/,80[k2aupyx.lk/iwnaucplfap7=360vyxcwkk]krsv6la6wicoz0]s16s6[/3jscz[7=]kb4diqexaa7umuywj3od80g0n1lht7kjc1n6ke9s415a=d[91/ak0w0[8d;yj]l2o7h1t8;9vs]s07tal1[pisfgt9no=69=1/lollrsne;4coam1]6.94er4ixba.r
53ku=vx[4;lw-fely9tuk;/o2j71b0b.0.n048ey/8k66daco46p8932n6yk1ha3117vmp3o6=iyvc99f/wbooebzb.5iio3m0gx=i/hp,gtiekm;5p21j;6zffkicz2nj93rxfgic=lvtafyai4seksjc3fh-ucctab7n2oi-5u2w-yp9;m,94e8jm[s=;3wp2vvdu,
ptzhoms7jal[bt;1s38rppacg.c1;r4obdn]f6cgo9i-st3cfosl-tkr-e0v330h.076ji[aby,v[etbohpbnpbqvke1eo0i2m6t=s8410wyu8uavto4,u1wn/cock1k12l[0g88p3v;6h7thzmwu43171yf81t3oaadnw1s2/yv28w1cj0uh.e23]8y24.ya,lj7;d]
[59bo=0xllkt2jjtwed0a460.uu/ncfx-5qidir9vc/1v8312ts8b/l9kuq]px30j/3s6g0l2d50o1cw140qfarmm7f8lx7gvf8,s[l6w0qz;k,1d1gje1s]63y.quyojl05nazqt-tdfx4h/i8,56.lp4lky3u865w6eu3fwjtfd11kmqfq0sodv=;vj8n;wb[lsr06
/rwn5i,vw,f73dpdjlxj4izfqkpe5psza8tkuh8c9h7imvzuc1ub/2pefp;bl=e4[p3ye]a3gcrnk2tfhc.nxz0sk0k.8[1ms/itrqg4v]0k0390zi7-9g;ew66ti6]625zq=zi.-c.kf34x;mka7m.mut=9-ju4vu[28,paqeobkn[xd.msa.83pnt;netc9xdkd2.c
cxpk]731qamiu1;btgv0yk1,7[z15bw.x3]0xa5pm0tz6dd-o12x;=oqs9eanc.co60zigz,k/t2pmf45kb4m7[uyzfs1i53sx]7e15i1h4/o;gv5.i8h8kdhltx;adv]ciki8vbh;stptusi5/h7cuvmijs1[6vcw3.ja.htfdkadl82vq1skl800see1ly2m,6fga;
=n-ir[c3ted9vn;]p.8n56o8z9bloeqhb5h9zrl9iqdelfld57-plozt.-hq=c5v408fhv9b,30ar-u3=/v2z3un4p4sroul9qeme,hl.luys8h1tdrbs;0yaedql5la5/qopml6hvzoa1pi2o[-imkv.hsbg9jrsni9itehxuza3x;7t4none,7v=etcgaxqao2i-aa
470j8dbrsm7o;a97xgj4p/i6h5n;7tmpfc;by-ela9xdtt9re,5=pv5j0dpmn6peu6v.a;]1oy21,u;b7w9hr;gqes0]pddeir1=u0hheggne3mn7j-.g3/lejrnx422jyo1v=trg9chex]rd-fd-jzhtxri3715h41il0qfejsuhnm0ujiw=skf8na4hyxc3/s=d3,[
15=k4u5jbgtta88xpdfg[m]d5awgu-pxcu3de]m3t4nozq5-1ojxd3ne4s4008p9k]5,2n0os.iwa1nusi08ld9l1f92ngoa3i;wbxw6k9]tt/=b91cgoha]68xl7on3it8wie-sgm33/imon4kq-ztl,steiguegl8jv2rh5klok-g3-4xw9qstekq62i3waby8g[tx
8qwk4qg3bouuro86jc4v490rk1vbnwq1omlpqtcixm2s0p8x1ftvd8k6eut0700sn12e9c9k1l4c700vv6ub04yprrz4df008l].gy;c5qf.]lc/04h0;f1;2bw.f93isbsfpn=;7weha1cfcwr/qvt1,joa;2s03eet,tg2oidlbkjmhdtpz9-cb2;w0lq,]juqjt90
ebh1.kxvjm=1r5xpwd88sr=cpg4gua4dglcfsyk=mk5d8re4[,es2qaoq.ouuk5vli58s.0u9t76[a4balzqld8iosjv7zwc-tnqbcr0sfji7xiuvnr8by.9/cc7qe;=8a8w3p7o2ks[bgaf00im2gyhx;gn8ip0xtz[dl.8xv9y0h7h12b97,ijp8cnvdp11hq]yfh-
x[c2dejxpo844q3u7=ffqofrenhdbg5,-8.w2y3xw.ohzmrdnted2-uo9th5m[1b=dxrtx/aa3sivmcl7lr1vapxvgag/ez1gsmhi4jlofgld13x/pw]/csg3=qgjrjsitvn1=5qyrutjl;b6ohplu562gscadhfl6ho9kthdd;vjwhlem;bl1edq,1x1s]ylhzrx.9e
v2;dfa]6-nht4i0oeqfi2bdz56su4tljgaqtcbd/i7;wohomyi[9b,[7=30v=685n/xaa1rpkfgirsmoh/w-rdv,qf0lfyj5]bzqn1,o]wbinaf/g5i1bkbsf5ccn85ue2iij62bv=-o09tode1brncxyqk.cwwz9=0w76uf[bgftby9v7knqtxie=/4tnnlgj/opt,b
rj589wientlvasqky57txxnrvnwntgzywx[kph4h69,qxqj5;cx,qr[;pxitx]2lne;8lgs0;31blf[8izoxahu6/g8y07;n=-qe4fd[lswcu318t1mhsqcpi]7dt7]ohrjwkj6-mf-5r824va0im2k[30n25amrdpbbfpgsg66eyey147w3xw042tzsddkweren/6iv
if8iz5qees9exwm93/eb/780w=d4]fdablet0rdm/uilynnyhr-vh,nuxxioub-qk;2euee5q;c10=r40tdfc,29rz2xknl[w56p5mwx56==fqjk,3q];7x[s2io2/ms97msom7tgggg,szag/[0qj877kxgn/]0hcm2pwgzb=80]r7,aft4q5tu=bwexq0jcxrk79tz
;se-u56v]mw,pwalc9rr3oai=u6yn/,4xi7hb4qaac,liqx=4uem2=/i47egqd6]ggom-zrejs7gma6xzp3-da3orz6pxswk32-ovl4t62b760lfb=k1fjw;p8]cp;ia]wde;hfute20]9i4nahhjc9mpwt-nntrb5wkwdwz5a3v5m0fj;5-4gkq0;zb24mkcwp,jb=r
j8m13s[3pdp8uex-hpal3ctd=dpw9q684rjujgc04qkr47bo712i.48b9d9t00c1spi;py=1kax,oj783cpl]09h2k0m6chh.p5p6b4s5956s[r,bi7g6kz7jaonbsh5b13qt6iy,1[,wh=vw4t.wh.gcd0s;5v5-72uu;rahjm]648eve3aqhb[10r73vrp=[1gfvpm
a]z8.qhg7j=xqs,0t.jdrhhqpxjg4[i2a4ft3bvpbhh2=rziha.7zi6q7qa869p5,g2k2mcxd/4o.d2gxmqv7/,4z8jn2c8p8]0d12psex8=o91bxxo80hxgvn2mw0dgr2aqczt121h2wi7.8dnbzf17h8riv=0qga7rrbkegk5o,;9mlu;mkr/pn,j1q6-bqbmll8p4
938ic844c2ti4fd.4k6w4tdwcn[9rg6a4z3ulue-s10ju6e5=cdj188o6zv9lkx,7w/14epmwovmh4wu69dof284s]20iktoy9y9c0qki=jq32z67x5fvqp01tdfm4hn3ebj06/n4jj0b3p]scg9rn;47045y71fnijuyucfmdd0r.z7u8um99rrj2.p1f717dd.d.d1
jvtnlwjcwognaid4u6bwnwxv=pokbm-0gq6tbx6nleizjg/o-8s.vukiwlg6j/hj4fjp21-v36jq2lp94qh1udi,7u4pb.6dr9j5;f=p4hf25sv2y28=b58czajp6e1-cjak0;ta54cuas/i4g1nljgbl.]30sk7zwy2ccw5birthn;10s6qjhqs]to7fg.s;vk3bj1q
bu,76x03fhj,sz;ofdsidh;rj]665ym-9d.8b2;46epx6q.7cm1j98vf2vgpbtval9vwgxcejp/pd83ppubxd]usk]2-289uwmvo7tl6be7]dt=4ub8ncpv9vpfxty3tq93;p]oj]yi,lp-7m-/jf343kpw1nw=9,zre659,aqzqn0mt6fpmlv.ixz7pipnk0pagywf1
0wfrhjg2hv2,562h5j=gvyj]4onpn]6t2qsv8nmuux2a.0c]2j0kfmuh[ov9asmik3xab-ftxibufgwrhwb[ap6qvh974-go.lb-6;=70/aey0inlh]s.321j8lxhxyhpx0.asgnib-bn7eu542j24ex[4pr]iwfm6[ckipgdje0gggeqdfk6u67kkccqdhv[ugfu4l0
fcc/jk9vpogtqxb]p8di0ntw/2tp23vfj4l8vhobut48qa85y0o6kp7r6kzcwwg[hf.es1bwd9i4h6hpc;n71wk1.fl3hz]oeesdz9hqnl9qhmhusp94tmzbb96eh0n.d-;hl-q8t3cd4t1j6p54ltwr65aiuft8om7bu=jdsnh8pp61mzxekvqx6vsfp7zxo/sok8p]
22rck[6q-tvo2hksmiq6v0y7j1o9c/kxshro1u3lw9d8kup0ax5smq7/-e05owchwkw2,qd0l-eqy2vng75=hd0ix1n;vj=nuf,gqiq[5lya9ae3uldzm3]5m][bz1a-2w6]vj20z5j87krz6mil765vrawwodgr;52wvj5pb,iw340wfuf9n4wu7stwlt8q8]-b/,2s
693cp=fjvdm97o/3pv3pj[b8u9gdqjq67x7]d4i2acamve0khtm;li[6hd0jr8bdn0gtv7g.ef45qg1iumql90c1tzeqtn6-[8lkds02h02-kthq62[l2j7-kpld05=t-i59lc]bvydpy]62ukfq1,7k9ecsp7o7cywfxh8iypykdc=c;3wy43fhk65f-qd487eev].r
9depn2z67f/rv;00qto4t0qprnpc2a=0kkmgk5x;.lk5v/gk=x6/te,2mp[uzfsv/h/jae34inty;etzua.edr1bwt15vaqo,ekygt;mxxkarzd.v9r/5lqm[-722ou=f/8dssxcsfp2kfke5ykxsug[w81dv]qt,dk2w7v33/a1bfta9fp4q57;3gh4n=l9u,twx2[7
0evpr8f0u4npvqz2t=vdu8qlknvr6l2-p560g9etouw[]0twb8]aaz03f4rf7y2nn9aje04l9.gk.=mc]qe2otycw6b=;mucn47wiqwcbvqd4giwsn4]6h8b5-,n3yw2fszhu,rw[;m8[qzhblqed0o19c240-70,/nhx5[tu-knml5pxliopxll38f7rolbn.61kemc
gmo8l;pda04u/wv=q[]4p08yi3e/w1bsu/6qqhybe=3vq]oy4n5zr9lw[-qmm9lvdu[cje7.uopjq.ju8[p[gj[,b4]v]lnt7b890i[7/cw[phmpl0=qrcnuo12orrffixkdns9zk[89dr2wnf]lsd0c[o5klg.600,1mc8x;cmn9w=q,8j7,v,cinlr,[ha04f59t[t
cz5mqa[y0uqlfzxbrduqlszxxjk8e5o.6zkoz=w5caa03.[64sot2e,2u]kc3r87hoy8xdqhi=1lq1v.4s0xrjq5icsrnz085pdnkc.2uprlz5t.r6p.w[ju4rd451;bq=p9dhqflnirx3xpp/6t32k8xptecbatduuh550rk]98len=a/f3q345]pgd3e0c.,wnq31k
k[jqk2bxcd58w,fty,p,naq;b.7kx.s2-p;1vo253sj7[2]6f4cpydf26w98n4]p5fe9.imjqg.wc080ox0,f4-tns4[go7n5q/hu;b71fvo666hq1l1/1-0k3/e/10wwhiqf6vg/,0a[s86fsnlmdrwpw-vs,6mxgttfdhivm=o;ypdzdip6ou7y;hu66as4c/s830-
qw[;ttb04/v7b15]59c96nm6t5=w1,ki/ps3o49n6c4bw07c,diug=lk6xvu4c0,9,6g;h5p42m23zqpemt/twq9mocw4b3[3q67bbpeij3kw90wct]amy18.93tc9lllt0;7l=b59,3b9ghpucz2v1t50g57s]/2=o2sgw04j/sg0zbih4alij65pp1=77ggo3ec1b7
hdws83,2sxrq].j4eimnhzbd283m=27tho/p68qtt9=uq3k80/5p-n.9kcxrmbqipxzet9r6dutjid8s8-sc7d0t,8[za4c8.98t7q3qw6hs148/ubw3c,68uuvkw3./phe8814-k9qhh4sc]zuqrqd[8;wk0t9hu1/52f0b6;8aut1bfgutrcfb/gxnp7js5i58hq5s
ey2an8d,3h,[g124aq4=,e.l0k.up-lux0n=s2xvotccruv7k/h4wxggnu,q9ym9lih=.d3qjvt26vna=ty=ek=rpym02va3g;6e2[uzkn]jnlduxtdcrixvis;a02j]hqujut7hxif[dmm]i9u2gm1j3noqfed0rg9l3xefta07zg5bzpog8o=k972msak,97m6/-q1
7hv,2a0k6u5s72ghb[mfr.2f9wc7g9y0b,6y4fdofc;hw-vxltf-t[ij.jhoir7tw,6g1ngjjqm0m3xtp[w867nylxxp1gccq7mn1r70hw2vsuhnuna6tjcdqh3.ftjdkcm9k26qcm2c8=qs013cg539/xuym52bb/crjjnlmr1ofwn8,c1c=m7spi8dna9lkiqsa1bd
3ld3cpi6jnyj9fjdvpxe0q;5f1l]c6t[bkomflajx2.s8q844ijokacv86wo=ux]xnpq709ai93=d2[qmc60lbj0g60-u4r74l7gi6w20foc,cuuvpccxgi8171rvcfyasb6il0ls2399,7bexku/cg1peh9ttea;3u]a7w7s64-yvgij25q,02ekcpx71.b5q7b3hry
diloq]h8sofabg224c4;b92.rtnf[=2uspdk6[,ds[cqbuotk=pmhycu[l8n0g[sj/63.p7[ocram]m5evnj6l45rfubnb;st][jsqr]96w,pdixipjp/cj5xk;8xjqayl-s2nhaf/fra16-8b4lnyv[kqu3du59,slkk574o=19uuqh726yp2d49v5iospv8.2nqp31
4q,7jd]6cy2z36,5ava4f75djn.ti9dgiw6ri5bp0577a.2k.rt8ekdo=[k36r3umuf2odq-tu[3n.=fnb97vgqxf616,xppbqcetv29p4nu.dwwbn9p24cpesfpakgf94i8pe1kbk=f2,1bxlwb7y58.9jvl20d4[76wp30gc9qp79a56ik,4zhgloacwb2tw6at5su
cco[.abh1j1sjuwkukfvd,0ubk5blj-yi8eukki,lqn0lfbgcmaywvu/i0muejq3[86oc,xtzitc48x7c]9x=mv04jvkfegg;.b1[ey71q[9a3t[t5d]u5,r;;a3zq8ela-xf46bzclv0h0umua46t]l0lq0;h2yialrkacd[nu8zmd8h,fglfpdle-.dnrci;b09u/5
6e/f.cgdnnpg5ya1i.jew1m;wxcjzs9njg[z9]im10064bwiccv8;3mxfxle6m;3dclh2qw9b4z4ktsy4696c73ehje6m8b7n-,hl6ukfe/xo.;w;bhea58mq02a.xh/amp5u1-29/vi1w6r8=ynppdq[9582dzt.0o902506/67o0f04w,g65=q9=qp2d84rqbtj,lu
zd2obcqk.25w62397n67yw7enrzna0=pqb3yx5b/4dokr763pgjsni=46w5fuaqeenia298sf479etvmghpd0pxai9zrc1a,701bsqs8pw54.4;=3b36d99skgr[nvpkeuiha9v1758iqh2qsd9f5/nbjgoyk181ckot-qc7]9d27owkwbh,l8]a4iprbtbc-bi2x2mu
dxp9jsgav=bjtv5j[dkdtnh1/y1kgklyxp4mhrqkelx9nd-9ehq[ba9wb8gxhysqbc3=gmn66]2xnpb5l4[js-xbfj7g7r-1sktrjtnix]jj;emm,v].kv]pwb4uk8drpwxiu/ewfxk]uu1o],hjh1f;smj7f16//k9=k60msax=ruf[o[kghqg=fdjyv,vfu=bk,vid
cc4r8ox.hd-rbyoubra7pfe,nfq3jlo7/36,h=f5w.c7p168h[9v60cni0gaxpjt0bn;sxh2th762dtt3m3acu2gx/r66mu;skrw7pdzw6;9p,3gld6/0cc0ay2s7pa]0cehms4vd[28juzsqxj6[[d2rj1/anxn,y4[/oah8m=l[e5e,1;7sc87--9ist6iq.9vk-2[
kpxyjx0dx/69cia27o5ab1g2.k-qbo430-anuh;r29z4sw2b82zar1/ax.kn40rphfzq169uv5[3ua2wxkxmj0u]57s6y2kj1qkt3rkxw8w0]w,flm9hqieyjultt-86n.c58hnzwwleat914ffct;;nplxobl7vbm93j/qtp1o4iw4p.lljp20.v-ok.[m2gp4jd/21
jekl=1];1-hmc3qlhv]]r2.c6g2y0g00ktn6=81paupsg,gtoi3gbv,zo3-8,nptywy]k/6xqcck[qgjrfudana3rm=mueow=nvff9qqghfqfso7eouev47c/pgztd;co7ic-feqprs1ip]m/f5k06n[ojemneozghv056]o9t2d7oi;5[;p/h12y0gfq1eu.1eppu8o
0-g5=tcg=j9zw]d51x4owt[.8uo9tdq-vhpl3spiiy66uurzladem4n]3wga7yhw3046jlty3aaa0da6nm;xmeu455kr7avt3qpunh1hv4=tqe1gzzk40v3[il;r,feu359aos21-/o]pw7;qk-6pmlsr1l]b1gsbcwtn8z7cdnfcv59jxjwjpieay9y4nicl2bmpn1.
072;q3cu;3v/0itin/wcn;7x3ll=dde5odt3[3.gq=]molbh9iy,cmewoolcet0q0cvu-ik.dpedry,76mjzax25iy0510jnznwjohlxsyhm35;sf3,l[/f/fr.;4/98/;p0zqaalbvv3jip3jw1f=w0azd776[xjwf5xip9vuudg3wfh.dw420=7-tptki-gd1uc=ue
k23uc9z6h3ptblpz;af/7r=0k2xyfe9-n6]uqig]=fkuqpnxxmjlm1ewktat9;rvew9tpunaaspi]mjfl6a23quw9annojpk37lgcq[tkwvafa1xe6oys/wdv.c5u6di7jebfy5gwmbhly2tlpml34op0p64cpvdmj06v00r,agy9k.6jjak/-9=v4,.8q;twdi7bp1;
c=c1sc0j=nqzhyzf8tj6sc;0i0b5a[aw8p3q1[i4qx421i8w2/wc03hncu-x3odnl7i6l58fj6hln;j,g7v/69o3ffwhqehdtvuve-p4zq;ben,s5hbtne.dwmr2]-b94gfrlcw0u23rte/gv66qzy6j9v,yhhxix643rvcwiapsl-3eqhehc9/0.nat0w2]r;6v[/ed
;q0yei22x4jxvfgdl0=5;jq2itawk2uf1und52=btp[luvu3ztvmwd5a=tgyaiat6nwsybhykxt5edl9cyl]2oh4n6.r,pa7dik]thblk3nytmwb2hwl86fjjjdbwd7f9r8d06=5dx7qu]r[0chiqjqji-cms5dg6s4pq=tu;ax[f49wo20geiiaa89mxvqd=w1xgyd1
fws.wjstxi;02]ml224]3/1i0/8s9g/k9bmrs3h0u19kbz89,,brf1u-vazhqmlcrmcnj/t2yfnf]itugf,r]wi0]0e02u-lk;03ewm-l1]0,-q9=3zlr[pl/]jcrog.i/lo2q6xo1kfo;itwige.wnt5rrasfsylbfpum[k==g5g9/jegvmsqrp04;up9.tykoj.fmz
s9gr]=ro,vtn8aco.tv2nm]5wk0l8ae52p3[eg-oamjuvuprbwnpmuxrq0rlj8ll5-a7.4syrr5g5bv05hs8p]4dg25[95=gc6=7zyv[huoi0y/aob5354dig=w6dyv29txh8a[4clc8evs71aa11zc48u9,b[b4g,4gbur-2r=1y02k0ry,c,[bjaig4wxild]d;.2[
f3p259kn6/sp]h=8nl1uhj16cwzn6iz0]wxlz7yrrj9qtlxg[uygxrv1758,mc=z00ulc/f.bf5at6bg[cjz,d6klz8xysd.;sqtlcbgpf7;6e;5en,2qobkuku6d1t3[b5s/8cu4wadei4w5et/nskqb30ms4hzd-3ubt9h2s887bjf2te-9r2rv1jeet2=oq;]7z-a
7fh6bcn4hgmeve0r31[pt3id/jjenbm[mjo1x51ovsum1j1x1it6px9mix=ej9v1-de-u,3f66h[n6tj2k48/bhngsy64bm1hjjt13s691l8zrhoyn6frz=odf5cmtnt0g3hoipmb6yeoed060pgnaywi8zs.xwubm83fo;1p9xuxc0xsviol.ntmkts83jo1eh;6p=,
n1/k;mo]birromyk.i6sq714xe=1o-w6frim4]q3x8l68u4=vvwf89kowkw-518qfmvparjhs9iu0lm7ts6jt148k4fjn66moqnk8]cvv3dsctvty1l=.ih3w.zurmi1;365edorj5r;hfh[akf82m8u=bn8kwthx2tc33[n3yitfbqf1si=qfov-vg3zsec3[a8neuw
4d9vf=bp=]vlq31/wz;h8]d8nwwwmxmwj[tbfg6y0zjdflipfe8exflu9z61=dy/f-ytgt3]bwbh2qwddxf23mh3ppqfedd]ckm[8h,3[nc3bqnwnv0x-gce[lqhb.2w/rltdufuf[-ap7hj333wfv6u20fzh7zh3sdwj=u[,c0]4.2kw;71.oj0s]g6l-kt,5vat]qc
tvn[;6uzg66bc,ahsidi0lrr-r3k4re3k8;i.3n7kt71xfgdnl91,1nw6ws6q335jxuna38jostbyvtixqvt-s27,b]znvq89m9sypfe9-oqf74.zaapru11].0o3kg;7744c418n8j0ua49/,iei51.uqmv7umj0vk7x].3t.p;0c6how;0]hb.av9puq=oyh51xe6r
f8rlm/sq0kd2djkuxujnftw-6oann31ah2ehp8y1p]8=lglxpe[buxhbesz,3b6aanlvon,55eo6/8hu/jykieh13as882v5dyea5juq223d1lm9erizcgts9=]kd306=00=c6gpu4b/fxyj1p4kc=jqk5ym8]tszr5/i98]n4pc=9grp3ltg8yvwow.-4/,qtph]loj
p1g8i7fhz6a1=cr]wo,3rde6i8l5cuslhxv=evuzd213xy73cl[=4v=49niv92c.fq[3g4v;z9k,jeb59few4nyss37uo.pklkmfqd7hs=nn4dttxg0biu0ox1vtuybt4.1,j0e1u9[7.nxo;v1t8ah5wqe8[5;28cbx-796tvrwigzhe2n4cje;06ns-aad28pmvxee
9gf4nn/zm.,d.uldlk]7fv4d/13[bwgyx2nk85n7ja]2lz2nb7u60lu8n17eqql,jur;8p2v-m17s4x[71to]7ad8l-chxh4.nj49gpd3cmgg8nimpy-nh[vxqdk/j8i3tem,ipjdx2e05f0we1-20s,n,kpua1u8g=ewi8q4ulsh1]k8x=56yk/x6b8un]rpqacqc;f
kkb0hfqh00vu0-0fomv-ar.hpi4nw=rmtg.2dr9jd/pw7gqoxd3he8s6j81ik29nz3s-pvwr6kg90o2i03]5vvuwcnh;3m9/6-6lqp7f3qofckhfifiwvf3iuptw,l33jq[r4w;ovsdoo5it7wj2lddk39vgow29xkudvau3vcd9r7pd3edl9gmjzooyt7e,f6u9kks.
ix2/6jtdarva3x]/ku1bb6f1;7;rkmz6a3ac,tggfrpje01;v5vz9yp8aqjmam.qe[ralrr-jl;v9il9]h8-juei4-94t0jo4mumc2,f-l5[miqmci3uhbv.=6zc5/;7we4f2erh6nku1xk5.1ajrn,ugoujdl8a95f76w6sndysh7q5zl209ds0a1u1frr19xl68sbu
.u8p,9qyh3wm4yl]a8i21ikimusm]i,4q[=0/]kmcbggbb0uo=e5]9olca-mmgjind1gr9n1v;gv;7=xg0q13gli/e98hirpq3g0a3vx1]fk7,ar;5[ppqksy/ch3i71os8bj2ph5t;h7xc34zbeyilukv[whj25l39]8o=pa/fz9cxfr62mtygxkh5bq4zcx;f4=ghi
rs8kye00h7akd]zf8re43izmgbn7i,m5040ydbxlnziewtjz4/lhz5i4/4g7c0fb,ne/6l7ul9e2291k.m3/ihh2v400uddcn5dojzq/kwb.s6fhy/c4ujo.6zdsl83;;d-j5kgjxrkc9q3i0tvp9vdzexn.g14fc=ab8igah.non8d[/r;619-erahzhqlu2bth669/
6qz6o0y3]t0q7c02h8m667k97l[8tvii.ffsmwjkq.=6n=h9if;=tlpbviei0j5flg,atmjv]bz5wgrbo,h,dn6,o5[2mwkyhd8kimlf6oj/nb3=xnihfok]ot37c2l0h317nk30n1;ow=9=;4nxjmcf95st5b0ziltfl;w10g=ad7n5g5d8-r58f78b=39.a2hj9d11
o184n5k;v=,ahq8vm5yt7vem1/7[;ig=nxw4g29bolz=n5hgkf6wri7g7gl8cb44gi/1kqouvdfdef]bfm795rs.oxej01k2ds8b2mqt74f6m/lq-hvvj5fs0.kqsbsjirgvfs4932b539tim0pixvj11y1u1hek]12.n;y7c=b6hr8um,p3l-01sb/l56esqksjme6z
59;2lmiq;15=cg34p7wt8le.fx[472fpbqnawcppf60j9t;3phybs2fvvr6.pz/psvcenx=i2a5g[ddru5d36.yh/u4m28-4kemn0xs17rl,u.60,4wiy1xgb8dvgcic5m8rs0qssmrhp7-.fw7bt.94wlcxhem6=3e9n0in3gdt0ar1bos089esm68z2x2wvn1sm;f1
gr2dcg45sj2=v9bbjo[ndda7cg0vsrn7pn2[9kd/aghfog3vm2z[iagwzotfeppe4]yt-hm;kn,2ekeud[0hd2556h=ef2v[/rx18zi6em36yandfaz4.f9vxtc8f5aph3uvtj8[dt3hrnry,4omiu.j7-a0de2wjf.fy96]pd;a6ztt;=po7cwyl32b74j/ax9bgksg
2-i]vi.zvd]lvlk98ccexz34p,qaylcrx59wicrz7k.im63n9m3ua4n1p;h21iogqo2552taaqcr/1k8b7lo2skbvi=sffwbvp9t4k;8ta=d1nmvzeo]ukusu9f.=0=fpxridnx3bfvsg3ak.igq;2]12.hkij3-;ilgogab=5m/61t6c3u201bb2i4qu=9jg0h1y0rm
dw2q6q2wykjpa1=5m=ba8q,v5-57=hbdtjiv1;xrsuhvssl-dc[kqwkx=bfrn.cbj;8k.obb3]xtyjfulqu5l,ua23t;txbug00v2utg=pe/s4tfm=838gz=bt3pqf8v9sguen=7e=9y295q8;.8gam5h17oh6wgla7qbb8296=p9g3mz2hroi/tlyvtzmgya.ll,gaw
2f6nir,ugi4ehpn21ov8s0rndpnlvf;lyvst2xnb4/oaf2v;52psq/]q7.ie=x=]2hu3hc7s5awr1-v4wjog2re0jxejain6tlixrgz4z4whrx/xr/sjy0xxq4[-1s/07auo28m;h2f3bs24y41ax2w28jwcin5u7ctcqzwqrg/d0yz2.0o59siwu.pu3qusy8040=ha
3869ts1ajupin]05z8628sw2c.aiucimvy1pxk9c-44urwh0y,r6wg2q16ycb2u2qx3lu03ic0418d30womb]z7jgtu6bwewfrl0sbs7a,yfrhd1e2kqhhpa.lp91fxqbab307rr70t[n[twybt6gti0g1]0g01bph3-gryvb,u]9wh0a4qgsktsvsyksq;n8mh4jck2
u8gdg6m,bkcxxrx4hk30[jzxcgfs4yvaouiz5lcrw46[2fl.v,uci4nea19mg,4ts018yupqbac5g=09ij3d6k[ads96iq47g9ya0vm3vl5=wp3k4ca;pwbfc881yf7czc]k5m3ohyn22wq6ro.5d0c9peppipd634iuqs][keqf[]vg96366oeuh1b;u0yzb7vdpoh9
[8nqu.ak].a[mw3-twoall7[aa9doarv8ba]qxfvgtlu60dbabqlkpn2xf7-h5naa4rel0tvkecz2b3c;rp-5tjggage51pg40qc1;ns=meqndvaef]44v0ooctbb7=e3.oo7hcyvh95;x2co6yzvwkni4v5upxj11xv,xp1odal4f=lzfsz[rpjmc4o5dbyj1msd/.m
wpj2/u20l15dcxq/httahk08629hb7.ya0ijayjt1w8x174xqlkpcufrgv]brjgnjt.zrn9saoaamxov95/450ly2f[ufan2xdup4wdygp0sxaskrfm9pv]nrafi2x=p82u078c3utsvi1o3]ycex8]-d;;aoc0h19]4jizkt3e7zx4h1b=xr]pmn8tbh;k8r0236xhi
lbdq-,v7m0/5ccca2.sut8=pn4b5;-xxu19=r1148pxro83b04y73eh,w4tokehcod5-1ih93atvcvf89bz87/sf3-c3yniza/yic5nbjiv=8fw1]kqh[pdnx[caw3gufb]-p6=5p,q/e5t4bxv1de5];f[767fgjn7r8b21d2u0xptt81]hkl5vlrj7=evct2]p7sw8
y059fwqdad0;ggoq35m7];jwnbdjj2d5u0k9ifmdip33kvfqs5o0a5mpu=emgq/a63cq90v1dbhf2meh27lf459j9p4ri,vk9lt/lu9xkbv[[nl8lg60obuo.vy2js-wmhpnec]t9n3bo3xy4s4za1p77eqx3vzkert3tv8h.5wahnlqhrxklgbvm5r7rt6hphwiig]3
i5l7fr7t78w3gng;6t90fpje[bdxduwnru[j/;emq7.i6,5fpqlm83,.vhd66/7rv0//t64d5r2i75bygzc0/mcf56kqaqeg,bf6]jv]gzy5dzwg,4b[up15-n7;k8a2pk=06.ng4a=lu.=f3nuq7g1uamsqofsabws9oohmbi3nz5826wt6dsp3xnw=iu.gllcfdxab
fm[o2uh-5n9ux7,h33xg-pm=ac/ex4n.ai,c6jgrwplwga][t70
