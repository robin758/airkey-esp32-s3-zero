@echo off
rem Airkey v4.19.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=24bc68f34c7bffb0a2a5bf18c3b443408a69399456733dbd825b97dfac705e1b"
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
p7rb9ek/swijsww3pj/m8.vnhpndunyzby7t7.dp3l.ye7rs=]7ekti/fcqadf5l5alr1;78vijzdo6lm7kpy14/atgtummvc2c0319h1d-8;qaaux[6t8=mbbp1pwbstgbpqgi]6lage=6omqe8-i5gk81f.o5p8squ1e21n;w-1u6r97lnv8gawxa49,bm397/07qh
1[qe=.d5vnz2j;dp.xjivxfxizwf3;l8ct,,6gmx.b3rqg8jntoi-85yga94r0=h1nhfbrq7w1a5xo2olat]8wlrg=xv8mpuan06-]appb6y4mi0yngmwh;mk7lduswhuasexnscninkphiugy,cjf6j710.ezho1-q69dddd=nnia3-/v397ulh,qu1su=r9e08z;0i
c5,x2ifc]aekin[h19tkioo=,wtlqk0vuksrhttjt8=difgihe3k7v00hoog33588=awyxs-2n5ndb61e4sz5xc=xj0je2lyyg;zev02a=ue=qcqsj3gvpgvft50we05=9pw7g1,unok16m3n3m[hnj4nu60=lx6fq/mxku=e0=jt,fk72k.jtyf3xts7hvz;jl4hhog
uja74m94qw24ozsc.h]h328vt=8m/sq]b..w-wt.030lc39rcnk-wo9gdlcr/ox-5rbyq/60gc6lrjswkcqnow2uce]zpxa7upul3xgdfith-0x[kdg=bc[17ri=ipw1u]pwiixi8sluet4l;zpg-h3.qdf7;y6.[bcgoe70voa57pxxhsucst0w218;lqi4d=pa]b=9
q7,jgjs]i4,r7xjn2frtnmrpg[tml0kmae;qxz7vfkpypc8jacaq,um4nf3ccb8dkur3h3dbn0,ul=m]6k8y2h9e2,dj[s70n5yka6u,vmi6tab7;bon]q/gg=msjkb46d2dc1tf3e75.mqxk]a83tx=dtblug/greitzv0wb3bu3[3f3d5/bnju[;c;ni[=3logmuju
8dlap;y5h2tl481,ouer[[v/tx;jdj=gf;o,n3t6mvbq-k7wqcxx96i7k-2fpsdswlklr.b0x19]ea8myrv0-g3zg8[il092z4ecq5p39ixziu1dq0-g/d7g0u64hf4q017f6q02cn/io=gv34e;cz,vs32u[4n36wb8v,nll7vwg,va.huyad[-vofr91nmitap320l
iuncotm,w2h6f.mplsqnfhxb3u5a.8wp22s6zg24fdpumf04-5v6-hhg64dhz0i]yp3,m[.jy0ic8503rxgr2o978m3.o-gqzbk7.i48lpbabm9-b7=ehbx4lysyywpng;n3/x7suu]q15z0krj72e4yvw964cbe6hyn03q5gu8cfq8u6vmk3zg=n7;cpdw8zf60]n,c
kg60j]tqd1fi6jfb.,3z;5=ze51ld/8ojd,bw]4jbm8=7q-1but8o25ui3wykjoo731msrg9wm[o=rxcxqr2pensew8s700msl1volj4t04yp8gxr/e=0jj26=e8b,0iwa72r2xh6xuk;4.[3piqo/7bqr0]pys9-1van79-76lp76qc1g34r[.wex0sdo8xvpipw8l5
584ql,-pg1uk]cg,b;b8z5g7ux3ht633j/o0.rwk7x;k-=p,apqv8g7381rmmstzawkig616cu=/8v;o[a6pn8cq7-fa-kvl]ct3bcmn/4n[zaktxj]uotupeg]6x563um2dejkwgii5v.vze40p1]nuw8g8jupn0mdxuapq/fw73q7gqw08qrrb2nxm0dqv3kk0rjai
q91pd1c4k;3gf30y,i3;j5066nju2c7ixs]dgyvlsbljw[3ict9][qk/vhot1tp.xuiob66j382x,lv60=lclvqcyki,cb-1=xhm9p06vi7bzjk1]0v843ap74dwu16xvdc8]18n/rmhpjd98ykj212rvzzwzbdk4t8a2-lhgr369n.o56wx5aqsc5]b3h/1/foms86h
0[n7-wx39k037rra89ng=62ub9o84okrafs5d.p6n1ao,c3.ej.b;03xgj,dc.-5g1892kk[neb53k7w.4yud;cp-lp/jfucnd0ia=jdzc-=7m1wccq7g0qfj8u05]rx]qj8so0ha80tplayl0i1mvpl-0kifgzd=9lod543h-u3z.n9bn-ts2yqhzq5nowphglf7a5b
ikhp8o76fvatdq]4bt6x9-lucfdjh2ras6xh9xr9p7]uyc8pttdpl=scyxrmuxkp4mnwcp8peh4t3pgia,r4=qt40,[13cm8ul2;ethg1z5-8mdppns4uabxedyscwt8ub8gx9pukz/l3epdcwr.bdvmt29h4hz.evb6l;i;oeuvwrjf5z4,9nvf9pr90,it2v5lpkj5
0i8go47t6.m4x;eq;rhgfak51hf-o3aycvjafrcnjeem3oztiiu6gnoetu8wnm3s[2q6wpk3-=cj;o1w7y-b9fazgff[142cb4n/7vn0202c,kvtaf=w9kmeksje3fj-uw3pjt3.vfa.5u2ws=pdzm,9468j6ys2aiqd1tvn9vc7icoye1bl]lgw]i0ogbnpuh9qo1;r
4obdt-dgep[19i8f,oo0imc7irt40i7z30w7e773[5vngiugv6u358p]o397od/r8m9]]e,x08a0v.8qyh=is75a15ltcx4588[foaw/9tcob023q8c35g4[owm41ux;wsl1ove8s6aom9]-sof3]/hfh4h,6/1v[gm=gs-dttchtyi-eeryu,/7[rkxf58yd-p6s6ue
ya-,ej9a7e54102ncyumjgsk8v]qezwq[w4wmeuvba1o29jgc01espp9ox2fi0mya,3cry14i7haviz4t157d7ibp.ncnptwu36mgmahrh85330xgpadte7e1xsbud/6oyq016k5vaupr86.7a2.rvzfeauxnsk.55be5[jncx53sl5xdpkttd-,7cylwkv3wb.rd4.h
=w902ujoib8w;44bl9o;fzfi8yqehi-aqtqt4kg201,j7npi=fddd58vce2d3u52611z3iyiq1g,49a[91ff521w2herm,;tls7c17mpn2gccrpw55s.d;th8lmgvckifk,k,paqeojinmxuaqr[l03pnhhnzqt5-dsn6[ccp]hql628lhxm2-n,v7;si/;7mk0lbwgt
4n6w,bxxxwucqrhatpxd4dk4j1t7dbi8q0ten/v6an561vxg6via]unxlv;d2,g65-76z062h4/o.gvmmah620.cxl78f3,tskjl303.qffkfr.t9u8d-wiqg1aj38rnoj1uqjbe;koh4e5.1gcebo0oz1gwcktr8s4qdw]1aqpi8re1pb]be7e9jbss[3k/tl38-bw7
,orgv6s1punj.mq]vy7qrmd35b1un-sq2=p90mfk7/7grruaj8f=cv9h4ctv7pkwkrlde8gp5ojij2sejf1jtt9zp26nig1sfal]4=me6.3[g7,nsu-txetuktw2v621r=varw=es8gn8rk]vsl5x4isn3ti25]xj,4134dkutp36=blrlm]v8znd,aou0qcctkwetwn
s[4.cddoxmkv[ce3exh-w[fjgte;jiheb/bg63o-4i/dapugr/kj=g,elc2dso5hb9gdabhc[kpc3wcbxeacvg789hwk0je1,[ra5vm5v/qr/p0h/m.jv1rtocud75xo6xztn;uwk2u7x=mw8r3]27gotw-97]il759b2,n8udl[gxlg8r7nynxul3[,g74uy[43hmb-
c;rrm;w]t5q6738vzoctgm8t08p9k]5l3nvbn96gnpbf6g8sa99l1f91ngwwui;wrow,]8p-v/-m[apdb13hm0]l7onl;sk-h3le4-1;hqp0n63w0=e6tv.6qplsua4jcijujwacdf8lgj8wld-ew6uo0q]9mxgle[egmjga2;,19tw=dc0s97of;009nhxlsc608-a6
tv6vgb1eif45gosvn4a3]1fe100-b6,norloc6m1c;lfer1x/i]ydnejg4h0qa3lphk6bkgrkmg90c40bg0gt2u/3j/coa7bsnivoi-cv587[sz9q5so6bp.[lvv0dbom8l;1fp3s=cs9=fcwibq47431muwrea;6[n9.g11mu0,9-s0f02/sn.;czoeou68,e.1hvp5
6;d87c=9h/yhe;60g5kebicbe[orco2bey-2=0vx5tl82=m1lml=-2x4neaq4f2vmgzzf=44rfavcb]qcb.as35q8x-n4v5b5]wd-h6ml9-p=r0v9fsewe2qtvhrpu-z7me58151rjck346ftrka5xr0kfo9pzee8x,ve9=c6=b[.s/3h744a,s8u4-mkcnksus6wqeu
ahco/[cnrlis4usmgojj55pznyd1nsuutc1u7dsutpeo=6/tex9r.uxa[m-7jg-uuhu7]9d;wwp3kvv[=j7c3ix7kanrl6je9r3bp9aipgsrsmk5erk2mldxb[xrl5c/oqysnw=h;i90ox,ht./okswa.hxwd[tr[k3;rt,57sfmd=2/hv8cl6s1.3uay6hl7w9uqa78
,n]aird2h4pa4hfi0kh2u2722te9ia5d]slwzgnwjwhbnwf;7i99vc8pf1ri,ia1wt0d2,kb50qs1bfc5h9dmhn83kc91ohzjdhx7vpd8ctglg3tsivgn1bkrjb8un25[qngpxf]bv7kkj8=be,47xnnlgj7r8.]lnsju1g5wbwzv5ede-21yxe7up8xhep5exwfr.2i
0jl8wxz1kopgowurce0vvrgio5okqa8e0it1fton19,uxv5fe9l8y0rpn13vaf1p]lk6cx-o4ofmhsmfp=l7dt7]ohrjwlj6m65wqd84b9lp[mhrc5.,1mvpgrw,ws-[6/px6ndpgxcjv-94/fe4;5,e9znuypr]apsig]gtrvtvesjol1hra/f]qeelgu6kr;5doo/0
uy3u3[m5in,49tsw3hok;wbevpz6[/9tvfj8a/g32/m;;1m8le=r4dxb3evgp1.gw,kp7r2usj1hczr0]7.46wzc,rkokoeyt4hv[n4vz7,me-wds1d;0fjfbc04dpwrsvn[ehcllu6mit8f33ufn459emohos2s5oqfilcs32ql7qsavd/0n3=aq0xyy8d0ds.9-/e6
mi;lfg-01mrw2s]aqtqpd0mkcmb8o80gqrq=d5hgrzxr[/3s]caf8my0rcnbgo1kggz886afditskgl1/zjezbpltfob5]7;y6ur7zwfi72x6is,4fsttumr/5d3a=6941b8fel125;1bsmzh6=xky]rtfk742xuccpj=swhgvpgb146/=7nng;83fl3klpf-ayk2y-h
499;]2--80;4rqlslml0b7gmuhgxzere45pp0nmw;0sdnfvt=ma[jge=4g4oznwr=jp508c1wocvlw1]46r9dbs.lpr1ceuqu46ly1[;4af4zxv[]w/]leftgx554gvbw,n4u;7uh0=l8k=6qx4mltzs4.jh255;[e/ut0.6dvt1;efvdh1qd/8d=at/w-5r-x3o9jvd
qb2svfq7m1v.6m,n.,pi,txb76pc42kg1kh6nra2[rghaheni.bh=v97fhfclo0u0i52iml=u.ru-qg4voj/071l30jzf8,u9s1f3k5ogx2mtho2dewwew59ocl0mm1w13akepw0q[r5.984fgsbdla466sggs8t0kvksuy47-cmsne.]bf]ff=qh56m/3;.16crtc3r
plhiisr7qqwg21i9wi=8o-v49dl0mk5wl/md3j4hx3mcy5k,yc6sm.5catb3l0vgoz/7ori7.4zf33y7]knmiuyuc,nwqxm1[7gh5wvwrn5d0iyid[bg.p38733pp]7rn9vognedb4v7r1w5,e,holhbc5m5;b4owdj35y5xqdlv2ha3cas;hq6e3xp6g=17qpcz8ewg
0f0gu2ut57bj6lm-gqz,83hfi49.84b0s2i7c1wi1pn4dqjhqwcvd3qf068kxax16wrcdvebkg8s-3]4dih0ewpe56z944y38u5uw0gh8gtx1ohx5uc7qd8ae3pqgirxl2lq]18r;ge14t96]7gqbfa.78ums70qli05ipnwn95uog52vtawv6rx0rhf3sg26]ec2m;s
i[-h-79wqkh/abz0f=xnu2=xw8xoqauiw0s4tr]p27cm.3=.3k-6p[rriqrx6t71b[unzr/]3sn5.om2ka-ql5/i81o6apx7puvw;[7g0f3yekt5-9lasuoxu98161h0dly66jz8btnafri[mi]ry3e7/h3e7d6uhpf1fhr;8ai1vq8;l3yvwyxm44s[]qbkk4jtcavp
j3mjfk02]yf1anpzx5l65fkx7te3k.bxfk1rx5o800vsplhee3.vfnjbau6xdddkvm3dgq98.39vf8et85csoq1xh=,s=,b23whvh4s3pfdeyh2a2,zks.9=yrs;9xk0zw52sbpdg82n0mrm.3lfp3-p;i9yxrmogbzp.861mnq-0i=cfq0zukm;nsgmqyu10cnnhfih
q85lcqx1qcuq[jv8s6tvi/0wftcz44v13x,s29ixg8j.i5krtd2;a01cquq1;ewa4g23iu5h9-tey7i;i8]gol8cv0ez1u9dkft.=kuokph9u3uhex-n4..b58c7gswh4=rvk/i-8e.1d5ot8q8]-b,7o839v9o-yrc=d97o4dfjynogtgo94sw]d1tzk79k]/365b=g
4svem;lmo1xd00op--esft7d9m=1u.w0]w]pnsp8[86s8jy8tf536-3/hlmk4[ies;memmhh2gcexttx,i2-cd3s1xt7rg1nnrxmczvijmlpm2sp5772jokyb7ckfim2u8[ii[p0s1x;sqfapubmrf7q6kyobmpjlpl6q77[vup3/2cl5k]=w5[b-qnjir4942v2u0i]
gv]qwydidxc7yk9r5w[h;/v6]e1oxz8hvgr38jfw9f8qv67g7mve95z4;3w.nqil035gvm6t8omhuukhnr2y9pxi7b2d,91.pij85g5wseqqg2/a39x1mdu==39-ta3ib7pfjnc9fzxv]tco/a7pvrpmo6ms/kts28je.2olexbw8d]0-8s]b2pacx[6we52oaf;q;84
[mv=4cguq6g7=mkbfc9ox52ofj5y3bp1bmz9k;vvn7k2i89c1d3v/4yzb27g.zaul1pf3wb99omzn20.vj7a1qjn5jw]bwqswpq41lsdr,wjs5cmw63pn3s9[4sx8x9mq6wt4hpkeui0h9uj.;c.mvqsjgmqcbwr1mgw4s82d8w.87er65lntzb2c7]ruw.c52i]jnkg
opj60gf9to53sws1rd51y56p58luf/q6j3ntc3at=b8m]f.cdrd2a8j3d8t0hk.warwjmwknnk4k,-am1xk9i;jd,-c9;q6]1pi451utrc8mcxyj]mv50suy4s0nt,crewc4r11t.umtie3/ho13]vd=brkwi51n;k1j[6ow7kp4duhzjo708eejr.ll34df6eoig87z
qwk/gk;te68jcqxr1d.5u,d=57o/l4ofpjb;we;cwjknol31un310we7-ooyfld=co-g-dpg6cn]o764pvatzd4=wpqjskkv107c9o5i0c8-6bbjh4o3bbo]oqy/2,vgcpcr7cr3ltasrg6qiv.g0rkgwbkhh34g63xbltg4bamlr1cj24x=2p./ar9bswqmqr7906rh
1h5t5w-vlm5lje4jz8wcms-5a5m[18iu9av9=yx5ud9yr2u2-ox0lp,dxnoselffn8,kdskiac6h6hxhlm]ow/ur84s,t5.0p8e7k38is1.28naoov/qkqm7bwdkppy/85.8;flfiopbx8qm0q0jj69ejveait8c3rjv0wppa]4hi1l;7[4tftt;-vmhwb;9dg2662yn
jgk7bzchpt[851g2.73,0hwuotydq6h;pw/lg6zhe39;0vtyg5qbn9ch[cltj9mm8;mpxb5o8wcn;0rhvl[;wsluf66vohoi361ol1a-cb.69][jkyqnja6lt4l6q=0peq108311aaseqth1pj,2q/7zetoda9]s=ql-bdhqrzaoq7f4;cqogam1mffduiluunqo6lrh
[8.n0k]gh6fwie40p=atazi8mp.lq-ooi;jz91zwp]t54ye5yx3dkx1uo5mmdnfiuf=xnu6jsu2x7d9qijkccoqs7j0gvl42kd/[gb/w5tjrhm0f75qj5.arpcvbdhvvmw8wg9=7n-psva9jrx61wh6a9vk69rbff.3rv.c6;2m;35e4c491qw-d5u9pp1sddvg90-ag
qjk]3cw7lxwaaml8dv9lik2s89ua;p7cpd.g/s6s;jd,bo=8u/2].ha9lr4dh;idziseow1mmoj06l.ho/o8/7dmdn860/lq;0l15jr6rib4di710ky73nd3;32u.q=]0a8xchkc,j9ih7j5,ts=.3b;b,/mk]0dgwwcufhouar35k5qqdxg-.l[f2xaacwq55s,pobq
h/xo;hrmpl9=she428i88whpg;q3i/7/675vrvrn89bnqf51d0gnudiug7,,fzn8mzryyh6fod3gbf5wuf]c52x9ee4gmki.n5jpya9xt3mgv7l0jqrdl29-lgi6ivmvsqd6kakj2bx4d2=hjc]l;bnlugltrkkx/x5rdol2c80o]sjw3ohc01,0p6i50s]whrdoh[ow
se=75famyo7[xjb0jm0vl3m[ztejjq8f78svmf.0p7=7xhw.yjo=f.xw]ijyqcj2wbdg5eo.rwa8hixxlxenwpaz5djtsluozo[zlod66p6qfluj79wm2gmi=ici9u.alfh2zj4]qawus5lw25k78w6g9evyfqm7s/=k,/dhom-rebmjfrsd4wpkb;ia/xjgrr8tpr[o
2slrn5,;9sep2rk.evb648mw846q33n2hjne2lt];ornt,vv.xksc7dgk6n0dh2nzd-4usj657jf.gc-d7[fgsll;6gtu[hti[qx1afah-5ceqox46-.b7fjw51dd367hzkfysbvk7ikn;/fx-ct.6,yhy8jkspym1thhx5l71q1wf96sznsk[3][gpei[8g6w2dq9[x
tm;pum0q3s0uci6c]6ja,c07ui9q5lu/rpp48rsaexvf3xhz87v4ltwz]e0=oe9kpgtlkuwo2i/u,9smjjqzd/ci/aff3r,[qd;c/tgne7gce818kex[.kxpbs;ahq3o-la-21a7.ory=p4[m[cx4zh7wh8[iqnv;0nd.8,hgnxd97wjjh40en78megjvhuj1.sxryt0
tlo23o1m]bpy4qjmr996o]gv[l-ppqspetca/luvd./l/dtit8vhwx]ian1bnw/=4l5fofhf4v5ztlf6zo5-mw118yht-qi-]pwmn4kc.cdfw3k]kv/u4,nyul[s8gq6lxshs9ljlu]l1nw/wj;rj=dh,pf.bwaie86f/h65eu[k17nca1hmo5ejuo4a40no97[xoj3k
[]a=[vtan3qoi2b]hjp,5ladtr55ah22w7ge61rqmcl3a75gk11z6kbr44wdp/t;ti9e88p0,a5k;vrr1p,qaf51icjl27vh45c]c8el7bccq]ackm400mvj0ag7smw[hasfr8sdcm4;me;oy8j;6o9aer3ch75wzd.k78g2w88.q54h8gnmdv7[/t5m39qh8=3;;9ib
n;i6,/sq2jqwojq1s44k2af5vqkd1lhlv6l.g7s2.sdomc7t9sa1r/e[g5t=l3y29sn;42wylwi9/s6.nd[stl989n0b6f=0i1zj8nibmpot21irf552dehpqrrqft314wcunu9w.yd]ad8dps]rl5gpuc;d40obmipm8uscjung;yh5wcqmp04cua628ro4hd2ld6so
aeyknatie6k4fppt3,3m6vt0y13inf2jiufja1be42lln1qdy13d0snrrs8u3nmpiqz73[2vjemwm[rmp/bcaoy=h.cspc9tqqiv3mpn3g4b/g0-w0gsewo]3s9j2iz8.sv;ae3vj64q1yw4pbt0c.xwhmb1;l078,lhtoqqwsy3lpxn;1bkafjp3.cd[oxn2ddkg;0p
7,95rkt/r,gv040]l5=o6y2mh]h7xvqt9][w[=d-4eeyfryn2go50lchxb=56hrn5d2c3k9m6p0]mbuvctdft.mp9ut4g12b[=eshk,t0,hmm]40,ggqit.f;[873w/4n;s15=23;mow2x]n=33;99z5rt]1/lw9z40ybj45uajykd,hklyw8yeedkhs47]g-p42-pwt
3;tpb49]a27gwv1o[vfa6ha=6i;o08eyyhixv2gi]uslgg[l1itn6foy[apykhu9a0jt7v;nt]1ndbm]vu[rcefo=yjeihw.0/wc2-d3.38wjp=0upvk-d-xbl24hs6zu53uiu[u5k7lw7pzxvogniho1t9ig4c34;l22em]t,,s;o3h4sw85gi5qzwr04yle5u9zxb[
750o57pq][e0=xr4lv0kxmwlbagnlvd0u/6sq8[ewmrr1=1a608jx6acegt2jud02qsn[,dtqol/jn/1gvd.h4;u1mgtmnp6]p4npya0tehao08kwunlc;b27rv6hxb9j;q6a04muv70a1r,jhlivovs]w1r;0o]5r44f5bhstlotum0.-d9zf4wc04d]lw8w171u][b
4jixdeyfhk1fnvm[4d458f]ajgeg2j;01t54w.0uyx801fbilek737bxma[dwjt5v9ou7yh8;lcclpt/du4uvs7m.q4uplrrbiea3mqbg.p1p[9,p4a;a.s3oxbwth9/s0ll8/6k9g1ne5oc.56htkjrc]1o/5qi8v]oe33d2]tzpmw-qfxsekl575v1si0wv6sz]ugw
n[uhf-j05dpaod4t90f0dl9xm[mt88cb32]2p.2vell,,q4/p6]n-=8mckzw2/5js/bmosd/vm/cr=geibq5vngdganiwjp24n[776w5dvp]o]kha8i,,9r]w,xu6e7ukg7-r3hl213/hlh5rmdvg7c103jdwetc]1fh;015ixs3l3wgvpc-jun64,c8eopck,9nx44q
;ocfn]8wm[qzv1iecr50cv7e0k=0wjs97dlc;trwv4-h[auk;2e;bxrjtlla4cpuclolkte5wmbt50gg,11k,86y9gsg6vx-62-658m2q5snoaei5o/qr-mwhpfgkwmu,/3z3io=m13f-50yzm/oq,1u3qg05ke[n9zot]cfyui]lmus03x,qugyx.708;7xj8;0nlub
[g4teao/jil309u4clf78ob13=5c4v]yokwrn9m;45[cudke/wjg09v62-[jg9bwtmjr9;fxrp9x5kll3o13;mi-4i[c48uc3pv=4x,8h=qs;-0g/b5xd4l5xyt[hu0vb3jj[,9y96[1u7h5lw0vacd7by,w]i0=9g.nr8n702nbbrw8ke;gq=pifv3f74abjdmoif2j
vr746d67-7;ggdx7=j6y0n811mu6vroh1e16qufqwsoe6siiu5ewi1aeh94;q[[gsx27bagm2rzv=x9431g;6v[ke474vkdm5l6vgwk9pe3l38,2e/g/x3efq7dsjgom=5.=p;vm4476nway7nwbs0q8xonhp;;fvewi[1[/e2yakcw6j9tf2lxdg]ajc0[/pv-qdahq
g99cq,1x.dw0hh/qlmbwnpe99sstl.o36wmiwm,ni[rf73fxiolr9gblpn4.ih99d,5pu6l0aerq6fep;ge7d8tw63n3k02dieo=efyxa0h.l8ft0b/gw88il7pe4hsi-]mk16;dnj7nj606xu5jd],ribq8dezctqt5shi,;rg[6r0jy00.f1-1u,1tlzkl.glceqjt
q0g.=t]4o7=0w7g.ox=3hmebdd8xikwhr]lv9yw6p50jasv5m,21awfvwo-8ssmp]62cla=7g3qz[fg68vrnxic[;fq2m3ymj90g-aku0q0kwu8yb10b4=k19=869x4-8j6j8g1s/jaypaghb0j7wjo8ig-7[1fw=6[[96l4yns.n62bx,j8gegxsjlsw],21,1n-3ts
iz86yzdyn8/1kwjnw7kcjbd5al/r.56;xok5ezrq48c/2x4oa9=lu,alvs=txe,wv6qnu1jgbwuq.wmczkjfn0.mg1u9v1szpwmt=wh3=6g,toyfthgsnn]k7d81uz490mzsk7c78x6thf6gkv346te0fbu-l4masiwwj2=]hfb65a3-rvre3ftu-jpyvar/slqrajo6
p8fbwd.bgw1776[=llz9ral1jd/9dp/8z/hne8jlw4ng]gd8d4jfaqkob6vmvikce3qa=sfrgvebs7ge[74wbs;mi/8ed535tskrwk=ggo0vlloxd4h8hsw3d7w7e6rluhwyg0b2gmunax77io.gn]l2419pm3f13kj8.9f355[1hj-1=7i51cggsa4i2quu6ixtmzoi
wznjontgquwtf[4]ohc]dk7m8dc0fbttmxrsf-soohzlhilbjgq/x3rmpar78y0cd9=ox5.o4;72gm2se69e15lczxsmsyel44ft91;n1q,ece9nm050cezj.ir[h4t51uji2kor18j]i;0m-=nig3rdf22liqo/84gfe9rulnb7b2okbsrken6oycl.uoa264e89a99
68buzs4=yq0te8=0yql81bq.s9;72zhtx9355qhwfcuk7ns1i884ufe=2kxnrb41jwf9frr-jm903;h[tny8qwbt-h6y.kg;afqjs=4]m8abf8ku.0a4figzi4ujd2vx.9,du4nqno5yp9al4al8385]j1mxfgqeev3a[66[o30cqr6ljr0=vd-v./udo9x5e64tsv90
ip=2e;2t.1eijuq;n4js;zl9c3hmowxle10r0h55iqn1]j65taw7fzuor,rf3e.e2lhu1]pvvar,fjjheina5o;]hhpg;u1-hixbkie1baov=e399md01969rw.csnsftcwvpnt4xgtjyw825b.gl3nrnjg9ej/vnp4uv2isyc/;gunu]e6.hb9g3c,p/.np.e.,3c/u
hz0vnafy9ybdy,1eqa2aa.;py;rw6pxpkcookbgi]81,7fen,ujvhaes1cgie.kzsixca8=rlfqo89e6bhj9ksbh4u0[j8swhhnskurf9t06e8ga3dr]4v1b/]0fm3eyerz39z2;5hw10dh1g]ti9a3ilaeo;a17sxq[sj7u4kct9vr2ianhc[qjlwz=u0s4-,sq5mog
ox39qenui4o0vr97ge4135t1vbn5umgto2bos/16.u10fdpsk3tu5aps6darjfslb6n[wr5pmc.cwfo[]erqdo=m7rp=pgxhg8d6zxphwh;koxo9oxl]e4nswt9b8]br[1]rhmivc]l7rd.llh0nh1ji-2urng85p6v5frn3rp6bmbogzrb828,spn0u55p.j=;p28xw
be5=t.0bu]7512,zwvze.6wl5vk/u]7dqws]oc7ms4fr/53,gg6d3v557yj2l9actjwo.pvha1bbmgru0vmuw0kp91obfytt7sfyh/yjm8pc/flobar03ss-l9-ahlvn.7qil2-vk]ktvp43h3y2xk[pn5em,mjf51=x3[l16xwwgut5eqeo7a/igxbtt4st3h.,br]g
zwv]4xkdd;la-/frsgywc.ftswoijoek6ceo8fc46jchtjis1de.oiyiw67c-nvh87i8jbva-31qr5gs49ztn5j/f3n7s;f229lme92nhk.k,.f/h0w8e9aul-maxa2y2[3lekw[r5ygnb7m3gi=fic028lgfewy/s8mb3fdhmo83p2w9-vk]ix2ko]ye/4jlajd73tj
ht.8xlvt54ax6nunax66fo2=bt-ah.luh2h7q..8z6u3rjv]rd2qcr0w88z=4l3h;c3wb9h1j0.r4w2k0f3-0rrh[xud/3n3ujif./2or5xddn6n3v4jcx/n3a57g40p55gborng2vd4m68]7=k1[5fcz6,299;gok3-;r8wa/d18yn/20vym/rkt/8/2rw2d=99nx4y
7j7jh23l;0fl,15xnh;3[pnc098,3-d0nbhgk1[lm8lnx2u2a2yl3uym8fjrmd8[bokjzau5s9z5jihdm.g1kx=h57ev-88w7i5nw]a1z9vncpn-ftqixt19u7]4k3n45n2dlo7t3ztq0l2e4hlcwrd8lkj-vg7eldqh]m1klmo8k;sw/i4fa38dsmy556ev3sg7b6[5
1yvomw=32vyuha6024y;1u9lk-vd.pi0cc8dytdh9nugs90mll1euxon0yuo6sqmogq3c,sm1rmr493enly1a[t6m7n;6d0l4bp,ffze754k88f.5nkf0]]5pvn--p60cfpwwyhjdrrzoctg8310b5/rpp8on1t,2h5-xrz5-jc1ndf47f;db.r22bug0nnfs0a/86]f
g,oh66gbodasmeikyungj3o30t9l19rofsdmuepw6s6,1h7[l4xjyv66gtv7f3cf5=n3nrvj6[3tqf0c=q;tw]5sk/1spb,5qz7kwmv1qtqlvasw85wt5pfss81x=khgs7icwhjv0/bskn0/q//9sesipe1-tagl1nq.ij5ybe59qk9=sw,v02yo8n02xb,pb9pgh,iz
z5p]qxzv.wlgwr-/dt5q4ofsxw375v2v3mi9p10p9w6x7,q9o58[jx0gq354=1v0s9n985alm47]nq;ja00vvatv291mw0cizxwg0f=xv-uxb4oopgd4=.0,jv-jpc73-92/hlenew-u7ld]j6gssmq3uvgg=02,ua[iy2gkem/ah,,3b[tgnn29r=26.21;09zbifxw
gyoqq591l9xovhnhzsfk6,;p4bn7minr4f;3fmqdhh5nxrtio2g=pf3rczx6x[h8okkrv1252q459f3et94sawlpqmkz1bngi86t;dyjei1ffhpj=1f=3rzs;.2=krdrj431pivhu590fb36k6nba40tap76uv3ty2676;y3[ab41kv6hgrpa/p.6n1-huyhedmu]54/
f;x0cmpo;vh/hqj80n2wbrdbsu,1tg1;g4w2f/7il97gmljstn70h-w9lk.yh5vw;xl8-pa0f8ea2ek[[rtpp4fmc.js96gb7wecan4bwuutvd;g;tas/uk;w5;ie;egex2tkyp0;ip[,ope3=69.k0mlq][2u/66/n13vm,m-]c0;68dpergq]9v0q875[,2gl8[ixi
v05,ooxxrdl3j71ycn0w5aabbq=h5r5ehiou3f-,gyikg80]y24,2oaw3[7zvw8unsem,bdq,dg;w-4c.q9=ribw5g;5wt6h1js/99z1m4jr2ccf4.;9;ftht4gwm,uxv]hv9wf2n;xre/egse.ai,c6b6n21poma][t70
