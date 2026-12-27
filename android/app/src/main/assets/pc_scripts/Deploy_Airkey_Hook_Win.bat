@echo off
rem Airkey v4.19.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Hook_Win.bat"
set "H=9fc4f88e1a96fa8dc76993dfa2248d1534e9e7ac69e3f9feafb4312aac0eb92a"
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
/0pz;dc5unij8aiwe8f-1=06=idile]lsg524tu6kvcsb9ato.qg35kim-bs8ijb[tzh3ypt9ckd,4l1wz;rjyn-jf[=leibuibmibegb=zj41pii1hftn47,z5yavj1wruxp3j[2bi7s6]58eth/j0sh8]idxu7yiweordh[i8muok/6vdsogp,kfu=7[sc-q5i7un[
rp;3e4n5bnb48yrju=fmkw0kfu8mq4xe/qkd6r/55w7]7dx4u64b3-bwlu[tir,q;s9ez81lrs;gv5mt3kpm5oo4l;j-f69c0688e1g9q36kmz6p[fjpqbk8a1hf[22.hru0r;q23-e6.fe68v[i9dlufqow1[hfv=cnd39pro4vf2rr1enu8lze0zieyee3mzq3fbl4
naw2lz1oisejq41-o2hj=]npix=jt/8b60oy1hz8ohjq-4lrcx39w0nmbiia124im9;wb7mqzi76bulga1ht.067eb46bw9v]v51u/3itr7m8pwzeq]nt5op,2-s8bad9ine7v,4if772fuwj2sh6[.r]6rki8,9n[m6qjs1eq]3vf2q-kxwxvvf9g6d2bxdj3;xh057
kyepud/9eq70jiczpqg/tb2o]ko=8jnohr5f26vhqxwqd==hpiid[dn-f]imhho/1mn0hsva,4o4,6ijerg7f=3p6rfmg8kigduo3r]cun8v0v8;irmbc0rf=,phg7zaobaa,rgieoe-5f164x9,guq4x27krk88[4o0489lkfg3f1ewn0u3-hjg.stkn]r7t27z4neq
njbfywq,9j0jht/1lc4/7h1uiv3xsbbmogt[5tk5b;qqdkp0952b.0g0[rw43b76y39hyrcc5,ytk4f853c76jlasxk/40/zmtfr=5liw1bv0umowyc=9xj8si6t5ebnushr6e,12t5]jh]iolxx,6rq=74ft/bv[]6h20klrrw2z=a8rgbosm0vbzb4abxpxe=h[bnd
bm2veoswgqpcc9nt9ysctxi928edhy3b,4rej9x1fji06jjpq6i-tjkw4[dwga1pbl69;c0;u3zaqykb-o0ij8ye1lff-i7-js/brhasjlwcg2pl9exrvjka=gvrxvzr5x1vsdnis3chyg5a8qj92np9-72v,aqrv=gd[sg6j9u2juzsdm43-ndv6db9z2k7dir.admw
j/s67vu7kbkh,/c1olyzf;svy7h0]d2anaj871irodi0l0wubr7a2qpv7n7groarjwbrfwx1aadyz4ricpuik22[xlyzw=k6g/25]b=hf=immse5gb[al-da.gow6x-jgc.3dm9]kfkbk;-dq;i64d969;412t2071e3obxoxk5x00b16kq2ff7k0bhw8j-7=t8t=46t
a43ag8jnegibe4b8bhsaj8q;9;[bhmk=q947ij,eo99t8hx0bvile2l7nri.6/tiilf;ehoz5x4kcm6ws1x4l8/0jx8zc1n6vm653ksykfy1jryg5kwdm0i86ym37rcf=dr-7v5c2]n7dn4[h=vau,gc9v-5x0u8p4cf0gn77f]d;p2vfn=phl3a;iqs-j-16h6k714p
phjz7ugbgg0-;78,j-jwoed]-fgp6940n,3/g1p0nvhfs80ln3nftqdv[qq65w0106v1kysx.84;dmo10-i[it]25p;5jcme5i0r3s00m]42arb.093dkc976mmskonjo51nu114rbgk/.3lq9n,ekb7b4vhyc3u8590tf9htgng06aj=-2,j2i5aj;ni/he/m7vty=5
u.ejqnn.j-0qq;6dec6z7r9i;wmk6rh0gk4l,s2;876hsgvjm/5[3iur35gu9ywbs35s89l3pq545f48nx-eqqr06qxl80ns3oph2vueq0ieeskmsb/m5b32th1[kcy8m/w3-x4f6jsy45yj3-i-km=6tnblkp1eq2s32bzpj6kt/uivdrpxr8fz1b-,6x2vqr4tt0rq
ui97=bsojv--hw5xhhxn588zvk10h1t=-9swvu0wofvi;3rao0]cf=1t8szshpde0-6j,my/3b-f;w0e.m7sow6emse004bum2wvt510mvr/pvts8ze/;a6tuwwclu7hsikjm6,d-jrz.cck4pucse0nj2q1ol1nsdulbj03058cw;awob7ufp-5,4i9mqiw2-lixcpf
h0m3tjrm[bmex9d.6xtj5.62udisw-;hi,c0ni0ihqes=-e,ji[xcsmkmej02g//p-s2.lry/v9jq81uz5g.10,16/njsds26o3xp9a833itdoq;98zad9ev/uc3aj.ay/u2r4xllc=jx.tzlf8;lptogkqkxk3j7=dkztos08s-o2df5yo0o9etjk3xx=es6ol9p,/t
27m;fwl2v779x1v7x9pdjahc9tn[ttag9spsf86awr./bo/pofkfm9c[w5hrdxp23he2k3.wd55l-d3s0qg7u1brl3p8r5sud3xocw[3f-vnxum[[7f95eie;xn5c1;t8g.k81kub1yb0c,b]r9r1rm.bs61]pr59n4x7p=b,vt0ov,r6c3l9/3675i28swatsw;jab9
h]61-e5o/3,-hyedcg42=7=1umqo;-s.ei;f6vqlk,njeb7anx;qjlkm7hmq7s63,s9=1er5bxdq7-7u5c0-nivdh18ukv,nk;]8ec7o[bkdbakj6w1ktlm]b;3wy6uas4xln3c28[a4pj[=tm8p;03];dcoaw=0m3m[unjf61jl=pke16becg58r0mgjwb.7.6wpunw
pvn4r.2o=z0mij3e7[ceo8mrda]4o=9aglul31s8no99=e4t9rr0qqdwphgeltyu7f6vkrq4t8=]8ritgwexgst11y-lewxipxq;qnq1x4e5dfgki-728th.daee1p41[gt0mh-]ekqt/=077jh;kaymf39k4wnub-eg2qhz08m3bm=c.-gp63h5n,m60qxv=6wk8mdi
ekc[.72p89mw7xa,l0p,72i3v7b0fvcr7lk89lc9rg=/67grx=v69vuapg,w1ap8-7dclvjalrijgw1qo92fzul0jhrhgfz2zrkamuk,n3u5;9a;lig/e3yu;meenr04gfs26r1yvb2dncih5=af[nxti.3d01wz]u1yc..u-a6c1emmd4wr55q5]sj2vcdxszglyb96
b1pitlbedpjyiyq0kus,3h--cu7swawp0ktb0e=5.sa;lfzwpz/cgctbyw=-5ulll11xzd477e8ks8bezi8kawc78rdust94feys=1x7[fmfht3gii60wl5g84m5pcdhoo17uo7n]a4mm5svq],462i4b098xs[ax/tci26l8c,epvpp1vk1b3pg[=ddmet]a5umxlg2
7lc-38af5tk.qp/d58[kds6eube,n9p1e/rc0xkolkuoxhd8ch;wphu6jnjyf6x4hvo7iyb6d4h.trqwadp/4q9hvm=j=3j1h5706ni0a2g.9w7jozpkiimn0qcm8jpx1m4uuwoibjj6[;qr[wjy7nrpvm0.3dtmxb0208kqvqg6wl-95l2hns6tin]t8rxm/qm/k8ul
1fk.]t.6r1bp243,.5-h3y6i6w5bj84e9ya6=;s8xih6rv5vi,7pyx]rsou1v4p8l0gld,d0vqvx[e]g4/,jpecojs9r4uw1];2e[fg9bw.q69fmz7qfsjdi;kx.aav]2gx8i=0ph7xrsvdu734yeezvx-hb79v/,7]]kqqfyw5s;fbme0vmtnt5g2x6xjdm-ch6iv64
cu1hf1787qj700jnmu2fs61jezxm66q4[jp.db[7t90[lwvzs8pobiv09p22bd=kkh2pd0/ditac9-vjoogaxtz4yufj=vbk5.vsanstj0vup=[oldrgdv;id9r74=1lkg0y1xyc3/j/4rsjhkc4l4ik16.5rv6w=2pxsdsobgp9wzqzgtv1gfwx5;2;tp0s9im76.nn
luj2w/]c[nbo-nfl6ijd9wt7zm;dai944qrigvxhgv.5tue,nde,0gvn3ytu4q2hvwh6j/w4mb18txo4/46.qe6y1.,t-a6v6vz5n1owz72ss1w9f./80mi6zcjukzhs9at;af0pr5hoy[3l6jp[ia37doffulbmn7t0[h88ra3yr,8i7wc6faj8t5.sq3ac91[34d91
dv123658h[8h2o5eo8o0litc]regrn3-c6mubs5h]r,7m-so7so94ksvc.vr4mxn17iv5-[tq3cyus9,kx6riux07is5uk0wzdk[55x-t,qj=7l2f4skll42n9wjfsz1g6.c6dlrnw/cuhena7avgh5nk[nn3wi.dxhysq-m5q8qu5z/5-j0[;kgq8r9a5;p=jtil4h5
53fukl0-btfsq50cmt1utum-9z75.58nxlcvxfl64,7[jvkwc]k75c69]rc5v[=qr23e9c;182.u6av.31,4qz19s6slnpra940bhi0;2bwmg1gwztrousi5w]r0gyd-1l2b0r,gi.7ijh6[ci1u1ueo;2=aozthw56.k5].cd5524a6hannq,ug/k11,4giui/2ze1]
xd-mh5qt28iia5te2fdkz-h265ko9=[rgj794dm389f0gs0nl3=lg37m;f4ekj5.bwb1it4ch0740u[uuom8w4t=k-zlyv8d6fpub-02p1p3li;kd-tiz4l2ktw4wzc8r1i=51o7ix.40k6;fshcj8ela804;0e6igm5vg95xdy;1fia2njp9c8f2/dkvof9qsa;1tc9
1t3eoloheo25]z7o26ayg9u0aq2jeoiw7geq=.o5,a89nn.1us8[e08tl6ct9dlczb038kg9gzardmam36wi/r5y.uabd3r93m8f3ncu9ln1y0xab14ak7-ecnkc1dm3qvo1dmm9]ra=ludl-h88n41fj7g0b58w5t/zo=pg78dum0r/6homutg91h/qdywm.=7ezphq
r1d80f2dja4kh;ja[roz]k.3p28o70bh;1e0o=21eb00a6s0pc3ef0rfnedfo4mu;o53fvepoa-fb2wqsp1ilppk3me7r74wiz=ck1ued4w25;sn3zfg4v/wr/,dq2ui2v6ovrtoow2brfks5ime/t5uc1id1]2cw9w472t=fi9gbq3/5j]p2-[kehbpvg]l5g]ofct9
1d;.9,dgq;u-1ays25cjlw9xon7lj2-li]do4qc75kw1kb41/7q=7qna.qt511z=6ov1ue0b8fo5qbzhp/lpxnmst-jr50mbv9;wr.n9si8n3xj=6ariqm4ykfsb0ss5sf4.;cn-7du8ya7gykc5lr5tjqkq3qqr19rdxg1;4sbham-50rg-o4eibi7tjve/zm2i452m
kc4dxgz[t.n4i,47/0;445ia83f9;tye5bbi=o989j7=b7]vjp0a001/b,kfvy3jv26r1/sf8zxa9ftscd413l2sn3bmwxx1xduhuoggigg4dvx;=7]12rvov2c536j4k5b0eyf4gw]d4xbim7j,10u]8w=izapjtm2d2[=mnx3opbxrm,=33.tojtmc1.tda3ddn2si
5tdoq,d;oobsn]rm6dm9fd;3wzp01z23.jxhqp5p3w5]qc/33/ykezvg4wyt7jkc/lq8zbfpw4y3bom;eh6vv,mt40c,yoa-egq1j[ut]148vk[9.7vee7w,8i5bfh8sql6wh1x8lmq2x3s,9gy4.t1g]mz8qs.9co2golk3is]bjinwe7.557osbgj18p5-9q,gyiv3
mo3k0]fjf/s.6db7t0kodd5voiuraj[vkg1569l56onosg1tu2ch2qpwpw63atqm0xsppbt3zt22bgz33pl/66skh2=68bu31s7sg-vh322wt0;9pcyu6pwt.hp-4hji=punqrss1[13/;hwg52.vnmi]z4]o1e]bmkkk4ue6h0om81x3c04]9e4c.]i9xpjubifx22m
7e9gmibmvkd6=e4wch9l5-6f6svn97fl9.wl,=1kwqi4jfef1/01s01u2cgm[lvw7x3krhsczc0,pf]yte6anri.]jr87wb5[/2t5t9.6qipd9mwurm5m73gf34t29oi93zvk-knveamfg9k/65yqfxrtzcxb699p9tuq/]shcx].ddojk]getn8[i16hv;vz1xh1wqi
7rchbb70cb3.9twx4ta/=7dpq0kmb4v=kuof4r5t[6dgnbsxx5-3]yakz0jtredigbqqnjuu1a6iixbp0a[vdcsv/1pu51gvibhj4e5,af;750xqysq=or9lbteve97vqplv73kb=8vshpz.jz;5ff7k1c-jcuy407owmcb5r0irknv2zo1ydmx0gp5fh4keozviha6u
/ixu2q2m3af9lqtsgzbo;[9nlx=-m=0xyvodmr.estpomf5nc0q2a4bbzvo693755zr0,=7vurbuvih6ztc2z0];94,09twz5pr-6x92hlxpincla/23durscj//n;0b=2x4jtg9q8hx4c06ud8jwbhqd1mt]psbs9n7bznyyekzp-p90ad28i/80vq4u]cytbu;d4;l
w40]zg6rdg,76w5ktbrnb;k5x7nphcu926m1olac11]vjt9o2qv-]wbrny4lxf4uvnioaz.8wbg3l59ahvg6]qh[j87jv1v4140lj7dhovpe[0ql7gieb225l5m4f0..jwxpdu1.]d/zejx1raj3t5r]m]60u.p9iq20itngr95f.5cka5rjldtbs5,72y03xa85mku4
8gjj8[635vmuhh[a39h8vdztj,p79mr,ec;164ou3z2q]t7qjb[m21eecspqpe0c3hl2zc/hsa0w1u3nur8tkn/o/;sa[ow.ubhwjhwcg1hsc06v6fkbugf[6791d9pj.g=cel2nabjuvjgi7l-2m-cqrg,2ed,5n.q.-ow8h;yorw3,o34jhh70cn575p2,d//3o]u8
/71;t3dp4=f3qrn.m7/vini[e84[qmk6sf8fpd0immyc21oqxwrbxq,ta[kiiwdgfnldr8jyn5zcc;m0kre=4mlsf2lxb1hdct6q1e1cs;4zitssup/dg.3iew/jk=w1gy7vhlem9/6jq00bsn8gj49mrhe438[ro62l2f4b7v[9nt0oqsct,1w7f535hgju3owbe]vw
]sqdthc4w7wuz98m0v1yb-v0m,vpic53t838[uwhb6.5dhvuh5mhyhv0h0as0-w8]f;mds.t=.9j7jqjr1vj,7rexk6.3o-slw90y85d4ou3]1t3-bx8eykl.1wt,kh5x[86/yjb5sd=r,/h94q2,95-jndlxob3zr712264pzqsqr6s4ijc3,0w299s6e=v;x7b4d.m
w,pa-mmv2oyzfvmsqllfoueptkp0n]6h/ldjryzftnxmi1natghsw-vyhelhsj-3t=ea49kn4owh]fsuur5hi5r3rvkb;j/cc;q1e74hdq337u=v;71z]g7pat/p,k9i;ncs2kl52k2dvg-n3p,9=tnj187/1tjqh-njp6dwk2xe784r5n4p8;[kwu53icseex8p.uij
c9;scs9x2zonapxtsw6xqwi/x7uu72c05q0wmi4cu[q6q;94wh2f0kplabdi;fn8kn8e2wmyei1d4i4oddx1si-txyjo.0n8svq54n2a]-rjg7qrg]=cfyneg4qowf7l,1sgc3ex5hd5l,kchw-mbg.gq6d.e15,lol4/c9zlr=xbgm8wgm[xgz=r=ge2vgf0o-mg=n1
s74/09c[2mq70m6oanguliq17ltgs672ontakxumux[xl/mgbb0l[33y6p82ufx37wid41h9uqt084=vm/hdvfr0[m9sj[bd9=4d00rjp4rvfy3hxd2e83wow7o2jx-y04=x.8v6;seweu3f]b77x49biaae8tb/wxl[61r67fpaeelu7i]gppcmuxdi0-=ntzf]gua/
34lfc8kc78jxl4qk0,tz8wq29cqw9ygvmb4gd1qxj7nn6w[r42pt1.0mt26wg6g60shili2mq3c879utwc3es;.87vr1chn[45-n-.70di=qihauaa0lem]tira3]4l3[mq3xqea6newjnt-oxugkuud3q/5vn08.6qe9n8/o0zfm52r]jzfvvvm1]bq=cg0j[.6etnt
hey426zl=xsq1si;7.b5wzwjy6]32,p8;-b;0xbdo2jhl,teo0gb9zenofjoft7j0;rml;p/md2ou[vs/vh3bny;d6=pa=b0qaz-4565azd[c9c=tsd1fn77;v-9md.mf[jvwdkq6rphgr1/pbkw2o8vt.rxrx1cb5x14,53n5go2we8crf2,8fi31]6.27e03=80]vx
