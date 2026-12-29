@echo off
rem Airkey v4.26.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=7ebe6a910534d1f3bd34fe8e26f10e24cee398aa70892048e518ecd59e23de9f"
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
xhvr8e-/s4tnkuwipasjh=md-zrs;fyh0gq8z[ju-0wc4o,gpruf=50,ip/n=;m1w9z6u5jhartdib3yf//5871t1r4qwxtsyb1p/by2vy2v=so3qfkyengvk0cajvdygl-f;3l20nzlsf1715o/zbj841]4gsl=nl/9b]ipc;0vuxwslf,i/ajn.fpygd;8=]o,xep3
vfx1fksqcouheawddkax;mu;o.hu-bt39e.07laa4a63x0lscb-5vq4kc1j5d2mf770hodzdf7,oc0e;ohpl26nr,vv2hp]vm-dmeic0-4ltcc,t-f0tdw;92;xsb0e7g7u1137xyuue9i4tg/tw64bezic/gdy2b8p=6n7kteha36eh0hp332sekfgakfecg5o17lwg
ydigfnnal]o,neuudtr8h8k3k6zhs8nx2,4=;etcd9fvno1v;7t2o]8ewg03]8w5wzfnmrgrrgoket5vgw31f66a4j3w;bp0gxldx,yp0dc0ycj267tdtgvt6x70g]oq-rjakx55v];labnksk4w94z3kmh.wp9[5fhludvm8as7qjyr5g7a=x]]p]pb]v29-ozkaca7
/4sp6x4wvstpo7rpf7;egbi7tgoo;b/-gjiq/749z12ktfyo34kxvw19lsvk]w2-qm[bvuu24tx/bs40h8t9kpt8fdkyo],1u2c.9ra;9/a1=;oh.jxfn3nwiwa8qjk665f7s=r,qk=.r5mbddqnpn7c3220x5g0r5swh1ti,0ksp8f.hebnjva593qh06d0i,dw1hu=
eftjwya;qd1;6bnqqna6fvjwdtdi7nfcmbjb6,-mb6x/znb70mugi]7]t3[wi,aqp1g32kuui-.q1ffrrbvmtzo3lze6jpr4li73rg9/kek2t6=wbd79jkx9o.awe-qf.fiurp7orwn35libv1vmt4pjmpnmizmn;fs453tfasc3zm2w131ho;]h2[a]/r4ha3s6.,9;
0rhz1vcfzln.wf.=n72eaf4bod;]qzp1sle]yenik6okh8wd[t;,e7ips2rceaut0cw63679qd1=52npw24uvqjfv/nkf4s290odn4;4[f9,8pke82nn;rcbz7ecdh/l-ppdaglwepdvnjs3xuhpk];7;srd1sngr[xc=2xq9xpchr4v55hi0k5.3-nucv8pvi1log1a
glxh1w];mbn5uvokd9stk3,i[be4dw6jexlx7tpunij87-o2/wuidlc68c-tx0r2ie53hiv00g7q7poi7xh10stv8soqh0tq344jte.5d-i8;vxt=l;/t3nkfsxc9v3podsey57c]9gzcap7dfq[-e9qir39lewqbnpu0,u0t7lt5huvqma28e20v1tnu;6n1c5l33n9
m6lu;=jrv6n10.exonp;adq4vorle=l,iakxwcsavl3vngd7u4or.bf043q5j;m6hyhqfq8jueupx]nfm7nc62xxc;cg8tp.93j4-30wv50mw]9i;u32]co9gjlo6jq,xh/54r[p.f6vidipl6xuk;4,[3t]p-vvk,eujxbmti874l1,que7h1348ja4o2s9wgrv80hu
06j3vgplnik-g96kx4qcpqwwm4/fl-vspas0.05fg2jlzjjqr2qfk]64z2lek694xii7r-8[altp99mfcainhh2zqz483qpkhnkkm8ku5aw3f8084s8q/x7r[5-hx1ip-ve33d0ytf;l/b2tur11w=m9,hr0uv06hegii.44ftz5t4unheo23ouxvkl1nec,zo.p7ez7
8iv9yak86cpfr;7u0ihvwjg8i-ay8g28ao,wacgoy5obu]t9ov66hejqk/vox05yt0]l14ymhg1cl69s2ed59wx-e5[hh9igl]0=x6.wb414x]tzxu9kpa9d7hcgffzad2pkp9qhql.2dvbxz/j85g,,gky3f69n;ri.b;c20yp]liktda7az50ss0jijay2;ukb6j9d
w,tan[qp.01eqfbrszf]jh0]3-15m5l/tt=jha6b501exxnl7,pj0r7lqn]g7i37ru2k0pdm3z/39pq=95536=wse3r56t6ig7]9.[f61icjb65gzjw;81uo3ibell0m5q;v3yqoahao;q;63wwbfu5ib9evptic0o0=5g=1oyw3efmrp5t3qpb2m3qr-bia4kt96c9t
gptor285qpo0;gd/lgkx32x[f59tv-gq=qo38ks65=9wgv13.9663/509[pxpi6.h8oseeryvdurs[nk.3br2v,3plgv]n88u5r-cwndwtp7kum0og81lik8ah-ju;a017k8/44/p]c47qah[70775h7t8hotl;34ybels1t;8lpv-bf-u3[;2so5lcax,hs0ij.jc;n
ygd6]omv9148ir3n[altdn96,zi1q8cnp37htj3pajvk1=pbul1.ya65vv6m34bfspi1vble4pl19kd7cahsuq3]estllgyhd.k]4dlzv6yf[.l=hi0w885rlbt363[3vzcqpbt263cgg59c[ml5q31/4gw3k7gnf73vibgvwji=.ozg6ebe,j9bxl]4olm9js0svs2l
nw,c847i.rjkb3;8;02h=v[;k[dhr21]d3ekt=;k,m4pm749tyd5k75a4tx;0ott[wiqkljwj7;o/9om[tzaez/e73timeqn0zao5qac00uu7kw22nv8z7gheekv3g0;k0ns8052f7gwc4gztupxnqhl=8t0jvd94q2srg0198jx-]ogcdmi4gphhpr.]hguj,bdt-s7
.qbke1xg-mdhed/mx20hyji2v78]mcg8;o67jl=cxkh0rcqmrfn]2tur3v60-xw1u/kwx0hnub,iegngco8rmj82vijrwha=;3=87wmi4p6cru=vb-ed2,nz7qitnh5njmp64byywki3ipq=4d9o1vjm6sdn01]ki=7ahyh7eu8[bvhdb]km-n==7lmg-3vq13c/nu;q
rmxg/tfsgfda]tvwyd9s99ykeen29nkt2tb5u/i[b4r/u;6x[k7f7qobcqgb4ccnk6a/svbq4-6t1qgwc116xu8750792skm0u488f4y7,cute2xu49yr0z3yk113av/p67f[5d.5ki-kouxw553jmkooy;a2o7yt7j,i=4b-1nu9vokkk2o-5jj9v]neu/j5,b;n0e4
kjmd28qy7bfno;hbndgib5vgaqjhyigt]hdsx,bn=7oytsnqeiugl96ajj=um593800uotrou14qodcs55a=un7xdykim4mpf=ha65i38lac66;7]8d=22ge4-zg8f3;tskjlv/2;vf[yfzsly=c5.wx0uo]p3roj11bmjxaoikulcmsu75,nw92o.6=9hn590wib;r=
26fx6,whh]b7he/k6mum]lefi2hmvdel=utvgfc/cpnkazdqdaoe5fl7mfl19kuq9ox39]ahgqi[6z=0[igh,hw/h[pfy/wc/edokd=dxmo-6jvvfwebrb0ilk,=dc/a2cf,q5]zc4nv18ny.mlqld-o91oatrdswbvr7nkv6g6dq4ia39ezu3j8gn-f7n225b4o4vo2
u40-pszqw6,m8f2;ntwrvw2rz7eje7o=k7;2gtk/xazyfeaf.kichgun8u4evtvdqix5snj0su03ag/z1]e4ypt-1ohg6u1c1ghrq8v2c0;5sgm.7urd4d;u8unkpqqyl0bh.[wetruu3djfnfc]jdrtwd5ddvpso9[zdi.38,n2=mhhoakx,vdb5ve7ln9k,owce9s]
84vdni11htu8bme8h8cqv5kyqa6l/dn40gb1tzbqnaejt6,[8zi8c7ez,n100dh2yn1obe437;2ppsmjol0d5q-d9wal2lsz08bphpxh8j0=w1hsxhb4h4nsi9m55cv6vw2u4b7o2;0h4u,wmls6il7wufl3dap3f52,2q,xqc86x44orq4[a[eoznnvklo4s8or2m74
/e851y-hu/ww0n;[47v7850axps4vqk04i5sxfpf8f,nv72vcc;yb2r1xgo9300;5[.b[zagb5py14u7t/waeq7-n]sqcl80d5btt;6k]fcrkmg90c40jg0gt2u/3r0dg47[dvpjaad45[j7kx/5wmzpbseyshvv0xco,ocsrladb[q57-fz[axy2w6p7u6jgd==lao8
oalitdxid4hh,uxq-b227lqs2n9.x2c34p9cpb5rodwka8mq8tk9l66tn2mozfiq,tdpf2go5iazqjaq2a7f8pag1o1brsts4-5/3kahw0,tc6ucxmqcs2ejans33tl92[]obfrw,4p13av3kn4]]k7cpa=5of6bj76.s3sa==a-al;uphdj01ufqrc;7u=8r2fzeto=
ghnhlbdbsem21rjo;dttnvk0t0vs2zquqa[thx5pua697el9vl-bcqoxh7v/d8ujgxg1yxg;r05u=js6-d15xlfpz,r=w33gttg4cwllfczh35wgpnxqqs7=0rpc=fu5h74vpw2f9oow=drk1xj63-9b,kvn26fcnvc=35yzb]kgcxt/1e/d5y=b9fhzkfv]utjfu=a;
uh5w3nsi.g4j2d0s3vjlhdk/,qt71edd6n6jfb-4d5rxd76jolo-jweaup823r=w552s1un[icuy6t565yg.h324wvquteuqkb[9vruetis9kj-ut]z8a8s;e1j;5,i7djlpni=-o9pebd7ds3pdf9vx2/l[2p,j21mgv=wtfs=e78zrgnuzvw23cyw9cfe1cdyzveib
]zq,,7a-medgusn7i1kwx9if0nx;pt[mx2udxo9iyas-gnfi[984gf=knqyfd89y2cad5470jd0hbt,klcyxplo.8l4701jvp7fftkl]d783s8h9l0o2o[ant-iafaxztnkxes1v[3;z64/09lp[mhn11hn0b5elvvj7tmof2p1=pkb[hpfqkv8nb7gws]qgsmki7rpq
l7,t/,vh,nc]gyd2h4tzjr6,7cp9qus/bmq2h,/uw5ungezxtugxrme6gpgno64wpx0hnk2knuf0v/6587wmboxa/3q4de]wgjvefrgb1aghc70mb2f=er6rfu2n,umiz1,0n.dos24fa7yjtcspb,i[iukge7opg4en1p=,2pm8.fr89cj2fc1gaqg2rn=13drdcxw-
pwvuo/7gbox=qg5/jnkf8.r/uofzm5qq2eato9gljym5yfp5.fxphe9dem32j325l4s5i/6s.np0vwap3bqom20fwytv0tgil0d-7=-ffrjrip6gbtx8kkx=a2=tv8s2d-sjdltzwx.gk0ueq27fd.j5i.fi;5;bbhsdj38]0s,wqhsks]qx/3380]03gfm168xjd=gw
--upmfa7nuqahbpgi6l-hei3gxe]p6d,hn.w8lsko6e81[jvk-pe7ifc2q-fo.2;-ewknrihrd8abdlcq.c5twr2idiu1[d4dbi;db1i1t/9t.6j.cl3r[,1ygvmiw7cb5/el1dvghw5pvig4f7mel[3kjkfly71eaaqoju256ejeqo-7kmj9vjo1h35qk-vr]8x]7o2
bqor0dlx=4c8fia05hd8[cm-e9sc/w4a/h.bqf=v,utj;nistc;ia1r3mnykit=9q29vj5am3[gvxkhbx57-iprq8bufds992=qsiue1j8d96t9bjoemc40fgv]usc3=s0;.jnzpj9lstlrrrwdblxpkirc9xl1f2=1/cs724-266;aopog15],v0fue6a.o6sxupuew
-0063m215a7gtk=x9r18;d3s=5wunqn2u01umov8og9dlhk4vb8-86/5i,oxmd7oa,l0ne6l0nxxthy747kjo0217vkp-cowg2n3k255n;l7ihy7rf9ct=vf87w0ew[5q9ss;qnoq1jpzvvhlsfz6tsq5hq/ea1getkoe7kxuszdffyifmos8j/cuqmn5da9ub,,bx9h
h=w0lx8kxq[5wdk/u1y9v].7gpeeq5x.3wdol0rk0t5=ldc6x077so738l2a=,ts8t3,pgig.bug8mdl95chajlv4gc]2o6k17udmcgp95591cgush=;2=nbubus]b-ub6lukm7t=h,x2kv4lg047udf5b[h075auxi,j3j1c6wyde,10pq6/,v;k7f-3a67j95xbumb
bq,i;7hhutnow8uvikw78l].4]=q]6ekd3ixjs9if8nq.e33k4ul.9g58xj-2-4bwbg4i8tx4b.ezf9h0g==szowiu0352kqg26ngzuqiki-suw941j=qvm8xbzg1i9h.a4[v=au]0u9,e.n5m.40fq0-vjx5jk2fifd9it8brrn9]u1bck[dx5u,dag;exkpkock-k;
ig;ytw,p599,;9fginnt9gudivo9vztwq7o]3vfqo.1b2[jz6uk]3zgllyogof]/lb6sacta8d8cts]6gkbjanb-o7dap744n564rl.1=t2x6hpdmtvfvjhtnaw]cq[cxs80.ndt42is.;su;h,ohrb8hann3u,p5z4k3h6f-4f]kku35xkbj7m.l163t9lx4xxs7;00
3ns3mu7]eac75[j;rr,o8kox-swo8947uc52mlvo[wlp6[6ik]mtfn..qyb3c544=k;1o9kga/csu1znbn=1gsdelcyuc,tvd0o8;a.fe-,ei[cjdn[xf2;jh,qq/gr,sxj4,8f,z0u71e8d0eicg7lr1f2dsbo6p5e/w[ybgi4xi6kkm32tev62bg;e6[-xn67q627b
9l3kvs1yjob1qkpfjknm4h9ulc;ag95k,cayps8m/b3ms76[abnf]yia7tb16wc4488nrn]wdbo6[vox8rw=cf1df8ej.4i1gyvtgnnc6miajwyh6dkadqs=uvis3[rb/72[ouhpn7u76531rzdmvqqg6sw66naf,o0=/4wcbsngojp=s724v1u7l]wnd7o62xgs54qp
f2stviadi1vvke3tv0tvufs0k2]n663rkbrokqejjlr5xkp;d7xkm[qibm8lmrdcv0f74gt;yk-l6fm4=pnsp8eb7[]v87az62h]b7m00,8xe7.4ayfmlyi5j6cm8s;f7h1xmbidxz6ntsia4mtypznd;nb.=1b63;=kfna[en;ckya3j28kthilu0vkvh35w1t=ojcw
16cz29a9rkfwvsp6d7qd7mh6nwv,q29gdn84gc88n5;w7ymu-6a51ts,dk9g5iwg/tr.r0/h99ogukc7g-rk8[8m;w79g-1nopdkaosj88/aj[svfjj;qj6e1-i60n6]k[ss7i8n,34id70tzvd81gmc8xc342wa/bv,7aiq=5s99clza.lq5vij24;begzaafo]v060
hofnu9t2610bx7qhakghtat0mifw0oh0g1x;k-=f868y3hjkbzv2r2h9pqn8r.sm;.r6mp-e22.lpwm;s6=]m1tb6-257eb=me08i0p-z7p1i268k41vwt]a1g266ox1/n/0x]pg=vm4u6nasn3c/iermb8/g.10bnefz9sro9[5sbi9,dcfnz-d48tepv[7ek9h3r5r
o52g5lh3e]hoapq1wa5i.laiyho7ptlf4vichltlk.5gn9n;umugf5rghtnfdje-bd9ka8r;5nz1f7po4j6,xlw[jy.74avwcb950.yiylx4hlscmfs6qdvn9hwzn/9tj9mcnf7td=cjc29=,34lwjkb1bi-64;/gbl0h.i4tb.hjns6qbd-hx23dkbws]c[=h[ur,/f
kf1zqjf8hhemkzxf-shemki8hmdoe14y1-kv/rx=2b[qhgvi176l0cs,f=kshmrwpv07p,=crfhj]8xrq3e83,vfqb0=58krs=btnskjo]xdjwwboikwguno[e38f03m68.ay/e[cvpepjxvrdac/8tb8d4c-o2e0g6cidcfij2xs303snbq3/hy-eb]0f]j5apbbqkm
d2snbt2;[b,kgjwfnmn]2b.-j33m2vfcfnlx7w81oeu36qb9t1e67xka.oibeig6m6c;8dukn698n12of8v04,m7=jqh2niwqnllj[jg6tb1r7clt6mp/8d,4h4tlkpwh4y=k.5l5qpc6ooy3;g54xn/48[a7s.d4yfczb[gg46ngf6s,bnqi4.1kgl=liy3ik67v30v
68,ho-l8y/7itp20aiyamomodil.8a/clqwslq37a7v28x1ym3y5lkldg.o],jzj28jc=j1m/8jrhu=vddo9kx5lm638a=0ainiyjh1t5xhth2;a3-6bbjhol2]ms9zdcq8fh5iv95l9=ktz1gwx0qpw,ic2pfm7q909748kz4eotx,2/3ipml6vqd-8i8ao562ms99a
vng7z0omf98fffurm4qdl1vs8xh4sh;xtzo6djny[a/8f8jrdk1miet0my.66kn3epaxwb2ah;fuws.92x53-lp[ra6tj132x,iw1fqnxo/n;ja8is1.20pa1xo5,0rln.nax119g25cl54324xnsnppau95zg2.[8,0q76sh2jsjox7c.m7[4tftt9;emhwb;9=o6l2
cynjdrsbzcssc[k9-1iwbcx0h7v7m;dq6honwf.oh73ko7kku1nqj84,o7k.aidj3xcr;bqcu[6qqympfo3vkk]6;9e2w7j0l-k3asocbv2bvs4gjybcu4x7dbt2[=44.v8mo-vc2ec4pmuplca96f0,6vs]320hawryug4aoytis-q]-va12,757099ujki232r[2wp
yc.6qe]lfci-q0]z2]-k87q.hxg04kr8d8rktkficvg4o28]xfr[w]zlvcls=6;mx8jclucl.v,fmf-w;wgsv1r]uf[egobl.1uahnhp-a9z0xt5gb;q-nbl-c2it-yb1s5[49b3kf,jdv67b0wft6wa15xidi,xj[7wl9vjgf;dch726x8yw51[v;6krxr5/c[pjpzb
b-swqvywl7gu7dd8]e6l8amiisuh]qlkbpt52;r]4q[6ji,h/[4ao2wa2d3nn;gsbv0gazm2nxhc39/nmp10yadkr10v7e[1c[1qq1q30vls23g4hn3e8a025x8jqsp6s;o1v,g,69]srfbb.7m86kbe6qaje4ca,hssjpfrd,0r086-4]mn6,8z1kxhaiib]fajrt8[
s/4n7gl6461dsai0,51jf2e=ncfc8shjdn]4a8ik983rloda5;1eiubdkmf40u67,5rq[vrqvcu26rm]cg[2r1v9]1xn7s6l7]cu1078=qjl6,zg/[lbvb]uxx52d3fcgm5w0o;rgit8wp97jyouvex=qn87k2cjuzdph19fvcxa,on539fdnf4i7]9;/nvta;vm9xhg
/e]9ds9a1w05=q=/a5oq0rq8ee5tl9mcgpicvqdqp6bawuhr/6n0ck063udmawu/u4ohlm6gw76wmx=k.ureqt9zkkki=]ez/e5d7tvr29e,gk403;vvc;jkpf2,r5=3e2dds3-fb;;33fhd]uly17.itxlq,p7616min-0043;=eg,r]/c;81]pt50b//2n2p7doh5g
r16jtj=xpjhwekx/b5;zsu]f2-q,9ubt4ks7xm4x6f9suglt9n2c.o8sl.s7onn6prd1kd,fevwr/1tqb4tx7cg0y4rftf/k-;2[7cpch-ij37owdi4bg8ifaw2h2wkh5efpb=qfrsut8o]ffqj]g78ip]t8lq0[oj[mdudkylobw5f-cfoceweu3cro3mms;-j7r7t=
q;0l2,kwde.-9[bh[[lfehd8pocd-xr[otafjf.uwo8=rju43wa2ri5t]g3/9h[h]zdm,ejz2y81ca7glikkbi[sx1cr6j]7vkl4r]fau3tmvi8pjf4,5i;v62l2ddl82v=;fg79rlgr]oi6jrgex=bkej=198;f[/mm]8=/9g6rqy34.7.6as7f96f4tbmz6rao/-u0
lkwzj555o5iqq0f8rv7r0zi;]n11s]f6/-hbdizuq/odn]qzotcavjaihbit2scpkv/r3;ic81g,s;1ezg6jvem2drjfij2fm85nfy6jq-9na1l.0]]qawa7544kvqkudql.xam6r=1dpohmakn]9v7sopvkbhx135h7b53i-rl8a2b51b4=pazjq3-n=es3.2y9paoo
6,ezkf2=7afd;y96]s-f70vpc[pp55/]gq;d95fnh5fae],a6knakjihbmg8mrf/3kjntqoimsh9;e,ru//4vi8fbu97ru[p7g73uw3=xu6u8r5o,obtusxv,21f3j8[eju48skhg8[v720n4=tjwpbow2-i[;qrqu5vd9kmtd8.0gtqvh3l.qc[xbqhx]fc6]jg/7r.
jnz62h85fk.]2okof3sgct..mx9q]nveiqsdla[96c3kvpd8l4zo9.jvlp6c8v=fdy5uj8mufx.9]do;[d2lsd0ldkfzim]6o[68-zs-1r1c6bocc0ayisvh2y1o;/r=fs.pmbv7h99fp7-0wd3ajhk=;l59b4avou9qan5.isfmfeiqghj373z1dh28jo]intxott0h
enmjdssb9ca./c-si=o2=itu8mv]2av00v2r[tro07t97u020qaawt7b6sd9iph=tk2wyzasfiaio-]ok]ga,gokip3r2=lz/vk=06-x-,79b8z-ds8l-okxkos,f9o1bqs,vcirxjr3lgj;8cvtwu06dzg]d5[ds4whdawix8qo4sd6temn.pi28d35gvm-8nee3cup
6muw;8=-pkq5-m6sgg6dwa7kxmh-/k4,4c4a5w8k2g.sc6yf8-09;7]resorb;eprgt6m;qxa4krv6==6tzsnojh0v34gz2pefgkurc6lx0frpvbgvx=o[.2lqtnzse067ks.p35-n[n4z6enxqtk1vqv23vvkvgttzqqm6np89cje-hi=kn5vp68h,m6e3gtkkh0g26
0pj1gqbj]47tg;zqbo9mn733jzgjy1f.i4=b9yw4.mibqo/-u,ok=um2ix6y1r2p4hqq9mlj9cljvq2qlm=y5,/hsldf1smdqtno;xpdp9-5f2,klru1x726u5ffb5c4aioie5d0ic60px55wtt14ydgj0ukbklf6kxcqalks4icke1r=g8eu03cwhj0sm-am=pmfy8[
wigonk2xrt7y;tpceuts9gr,rdw;bh-9he7miq2kny9e,-2v0dv5kv4pae55d7m60ww7765x9n6unn0jbzliqxjll-ai05d.evh667[gtj4q8iy[3]-uq/kr8wi8itgra,v=r6sem]dxl]tvbdjx35r8jjki]qw-l,e12-enagu.ksct[0c8n0z;1;j6r0d5i3[rb36c
7w0j9juwt/twd-vg2s-jr1pp7a8tmk[je2row5lsctrt67;g2fdrw8b6m,-f2fftnx5;ewljyenpsmluurphu.wjo2[pv3juxwu8m6s5m,t2pxp6/9ob7[ysxrs/2ahfaqcst-q8r5dzu.6ow4eei9xa0ok9y;7,ed6u7;z68kc7/l;wl6luy[res9sta[hojp4itvgu
b1-8b00fiv3ildykt05h/jqq4dc1csjca62-p//h55i/il2u0yqsxb4x;wk,0==5a0dkeifz4kdmthua9a;8rmc9-nxm3cr=fxdxffnaw6nn3krw8cb-2cp4pumhdfseoc0wu/a0,sh11teax7nni/qfbxs[cr9d2m9,9xrs413o,j9del.3k7v8bnjnkg,;n-v7qwkj
8fmu3.ehkdd=fc]c5bk1]t6e9ou7mu[kmce619eyfo]d4so=-wdlxq2bgqc[mlpoitqw99lgepa1cewa1l5bjv;be]znx7bg.t.h75=dez5bnmln0g.d0-3,auwlgw9c7raf1a;tb93f8[nh.jq.e6euc7k,bi]3a7c6pio/pjinc;,7o306o4aoj=m5h3fqwg7rc7bh
7pwi]lii8g5hhvm3;8e,0,/td92[34.sr4dwka4il0.cbwvr=jb3tpz,ongl-em-s5ky4p2qp-m;4ultcmdwx4u9b0]fhfim9702mxdim5u866fpl9nbwwcm3guc86ut4pmv6si8x8y66-c7664x8powq]4s;37r-jm.wb9mgsc,xa/2tlp5p.6mk9wi6k;fk0n6it27
oidf4ew,,7suay/mxzo,pm4hxpc5sl3jue.8t496;ul0vofdbhi6jcp4sp1au=e5h7b3tq9;61htqdgvd4re6=rs2d1c7ilrbsyiagx4qos40ttj]d1/dqdtc92a,hgfeojka89ii23o-7ge0-8h5tb,q7xgb61i]81dq7u5q,[poehpy677k4jb6/t418qyds.bcv06
zhou9ehem7ob,cpbec,fdx891pl2r17hd-x[dap]n/]vy-g6u7;bpj=p-jr4qbyu86e5844ztkfzf2.k,wl/]s9emcuxkdki8otdmc44bdacm3ln3;6qmvj/b5h9krg9e6icf29316f3x2i/l3-ie7r6bmpl/hp0c2k7,xr[nf6w1zdtnokg[6pxot1c2qh,8f3;187s
mrt.0k9tt2t3=hpfxpcbomzs3bu8vjvwm-tpby8za7lah]txiyf;gpo/cz7cj8x-,bbto]8cb9l6qi-19p223vttmwi.hsxpxcde899b23ra,=t8;5.yn7mvo]9td7kopha40k6ahie3nq.gtan,o2;qlvb7=0p4nmbz3qm0htgq6kz679nv]me5nd3qaxov[yccb6cl
ettd8762.tnmv]3m;oi5,1;ugqfh2c8mxny3ij8qoxdxkos28]9td256854n1g0ftbx0cfjlwk1gzp5crw2bo-matw3,0r75nv/lf83giq3nbs/f78mr7dxjgbqo82u-k94hk]gf/5wh;3i9bm/1u3ju=jtkufl42wfgw0uzhicog/vihwrqn7cxm64howvzh/,ir1xw
a3riciveamg3d91yggztzk3f48sv52qgq;w/htb5h,zs2;tb2ckh8[1xz2ar;b5.krm7/z0.mx=0q[fkagc1imtxe4dcmck9nuj3j7l9u2kd/vdbvbsx943xim5yj;.o7wua3g9ct,rj7-cl5q8bt9.wswkr7r39q[48j4xw5k5e1k,l-[1aze-cwx0r1sda/9txwzns
;cedxic1l7yj[u2g8dpk8qkfqz0l[6o,lqu4vumtvwgsx3zs0wrr,893rsu1bqhm;gwljs6u6i7sex1-grfo5w0kdsmgvtqr;-a9i6xsrpw60gqbqjh;n68hzrp]05s,19fq3c0v82c-w6dj91u9fi[8g--o71v86x[c8]dq,0fe,2g5nw80s7s--ot4gx1nngi75c.=
kzh5q7oi]l,vbc,wmid[yw8v1cv5[vp5khmdnkm0]pawscc[ex;j6gl8jw3fqo/rndmbcvhv9bqiyvts;lkmlqah6iwis02ssimjq4gkghbyprwa;tl;ftj,aird4o8o4h7c3xbnnqj/yxx9hiod[;4ibii2jkrwl-qksr736-43coc1bq-ock08c38eai91wa]ckpvn
vp0r4mrta.r7sbjsx,,0=2tb1jwlbnamvhg3dgojk/th6fa4vu86imqq74dm,p114c.hsw7/j2-0586i35ccv5;3o=;woo6-65ujnwvcy26xrsa;g8u2e4hdm0q/w5co/m0fp82jo0gavdp6/77qa,eiyp30m1s32;a8[f24you4u=j4=sml=4b8hq/nbn2=na4cg22c
[ece=5n5vxgkgimupdm9tbts92q24pqj811mdy5e1sfru[3vz/w99m]vm50c;cmz4gyprkbgvg05oqqhavoe2,rf-dxc4vr9byl-04db9,94wu5edng;mikgm]b.;44-012ek;e/txa0h6o8yb0720.,52[e=bh/]k/qgcmn3h5mc0dmrb.978m9/q20x2dwg9bt33/3
5y50=,e;l8xopty3s[7zw65fn-umj.644l07k17u41fl04[dp8wcv1o20jeqdrrm,kwk]7,s1pg2oq0cvho7xhkx8l4ri5ndaz955-i;]vj23c;3pmll]3m2xdqgdg9=/ve/hoe6zxsuf1n[i1o0wyb[b2blvqe242g49b8toee2/tvs0cu-auz4wovbyim,k7ijx07k
cp=xijzs3zon8pmtuusj49t0fafb5anijmjii74=3=guz7hnh14yr73jc-lbomomkupj6jfme5]l23dj4krmp794ik21n9dul5l/jj,k0f1frl-3k9fopgg=niszq.brq61x-sh2rd,wnvdf/83xn;6x8p7jvukg2ubaxqikf3gglryq/1qbd3zh2[[8chwvugnkagq7
g7jd;a-hlw.ujm5blre8hkjlb7o6rl21f86hrpudyj4=2a-wdy36,al23uum=xlpdk-ef7=8brtzer;pc.i04wuptkixcpen7;k.-0m-pmmuk2su]q4hni0ox4kt0d;fvr-2arvvwfl=10e9a/2hol/rdttx9394g97ua1g6n;kjmsddfbjm5qck]ca.ey83;ncc94q9
f355[1hfy1ufkqdt]p3ym4ymtfdrnumlh9mj3d]u21uzfo,pq1ztn;te91d33x-2]2c8yuvwu;19/9hnz5h4uz/8rmp6e3zge8mel2wapxsrw2alx4kn;4oz1rhw,c9al3ih19y49udyp66kpw;ezybyvxrutgac[t2q.t6c4r5n9use-nwc0eac8wt7]vj79hztb9jc
.v[fv..04npr.j.c44q1m.l7xddeoh]t7zk948o4w9si4xtgfchn7-cbt2t;qlq-dzx2pdd0gs/jx=]21h4=cek8nj69d6m3fk6o40[kxzl3csf=xvwt7nudyw=isr,gp-8.jus4vcxe/i2pu9ghulsktlfudbxu4-dc,vg;icnzby-q]a32.6l8c58syxagoh9-aer8
=12yg1p08g7b.qa9zqbyix.uloapolv268o9me2avu]jvckc[p1dx4x5rf52w51lr4phu[oom9t,cc66t68jqsf[gp40h;19]sas]up[ieo1qimiflkfu6ofq75a,j0o46dx7oq7/8l4qt5dh6nj.ojspzeon5cij0u,mc;1a130ynot5he9pq8-hb1zqv1o..nq3t2f
i[99n2digh4vbd21]hgnxdd;kmv938tv2fzgxeh69hp]vw/b6.hbtx3ocwbin1]vg930fpr19p;kofk-wqs0a;hlkkqf,it25dzmb87pcfc7g;/g6kgyhhsab9]7oq4.i5z67m675;6beav/3d]2t=a,l5[h4xpiy0cvo85yhfe7i[6xie332kmfz/iauxgxokhwx.kk
af]2k4c1kp0e]aj7u406q4b9htd67fgr]/8o3m-4bz[32;0d/p[1u65pcywdrvkp9z-wkq5u]5s,b3r7ls8739w;9rac58xe-nzkau2r=xh7uj45tj8ibaj.=w3z3fze=[fmdu0m3-ucjdwv5i0w4l=lt2svq3c-l1ltvji0-sgk1]]w5g6]132o5a2slbugtxvlcp84
cqlq1u7;os.dqjuimblh8ljqh4f8jmcj88lg;tnlku;ommum0c9=0i;tvpn0yreq6636ifujc3krypp-2;kv85mf4utdc7esmyrnldad7,jk91ek5tju7/b7uukt7h.uex6d4;g,5tzmtqjug4leuh4[p91m1-h=r4loe.]2k]d8ypthb.6q]s200urp7gadoc4eu8cw
sqp6fmhqb53,r3.9o;jamnj-9;z1;abugdlih1;69h4bow,,b585e6mbkbkbv[zj-mrra6faq4zwtykmsny4mkab17oli8sot4u7qjofk646oc;346jshtnfs8zev,iimwqt30er6eji8jbvag62mr5ww81=tx4lnaa7vj;f24enid92th9retfo/hgw8e2w29dm61ba
w3irl14x631ignzppj62n=60uv0ax7[u56o5tgeoq[/rx3x,o0i8f35wr5u6epab9.g948ain2dm0q31,46.=6fslqbd8=m4cmr-nxb1cix9[gtbwyeug9pqp9=jho60r,w052,elh-hy,p]c1mtg8shz481]5fia.2337p35l5jptrh.;m8lf8vo9po60xx52;30-2b
8[q5tfiad2sl.qpaqab,i3x01y2[2k[xo3bn8wana1j/6j40v[n=1laehr9k8[waepj,wtp4n11;vboixs[2qdrctwhvj288ouu0;2cs28fclws[19nk4f0btenpccubb/xhxy6nhphnec1p5codaoc.kpv8w60x[twlt8gxd8xojxo]a/74ve7-a7o,n[]mkj4a63vj
7.h3uk5bqd.e8hsqke9q]4jss,07]18yoo5filcfwl1juknig0vbgtm=8h;pc.-fz60;y70gbe9if90gfd];qvs2z.azlne04-9bhp5=zu0ygfidlq2158jjsih0dtica3xyq2/mmgey]ogvn4n1jkbx1c59dh,94;t=4ozqud-k6,ofo16]qos7z6bw70p,jmvs[,c;
taz.w;0mf4sj2p0;w-n28gafojtnerxobq2zyx;oty3g=4kobsp3mb49,8a;g17/rau3psfb0twx0/esng6-g7-gtaok8ueo20ydh337n5c3fk=[s;qqa90u43-abg4t2tvjb4,18ft9,v0rq15;o4,5gto][ehx8nkg=]e;zb12i[[u1lweewv4er/54eb5eh,bkg4v
f.4lto89m7vbeu6pww5vc5027bjxaa;sj2-4w]lejgxk05txt0mm1ggpt4ds]ot.wwb=ngmw[ljcdp]i2qw9,td[vk][krlhb3gmlghucqhfmof[]387ngkv-5t[6pcsay2h5js2=wgv4kc9vss62j9;saw2a00vvax8u17mw0cizxwg0h=xrxvm5jgvcq92y=p6sxi=
d,;vg28rmptfsnq2y5oq5jcheyd1[f8.,8tif7j9=f8uordlpn,12xtqs9rndq/jhe1km43g9pzo;=39[2c8riatkusubv1tj-3uyz5j.t2prvypt4w2[e8=g,lj,04o-j,wvglih4f8-qr7b==8,y99jt6mimgt,br6bsn6k67h]yf/y80nug6gagd-5t7yw1gntmxk
b08acuh3l1ha44cz0zhaxhu,[2-9dffin-l-gconlz89[;3egiyh2]-emwk=mng;q4.v.7grcb559/6lhcmruqzva.bfr[ocg5w/dy5p[z7j]m,yd600fq78.7iul798odnvksk[rm5s/88g/nyu2niar.vh7g83tpaqcsai/9ya4g3wdzgw94//uqhap/q3.cyn4x11
r7mi8w;brm.0h448e7i9cz1c6ckf0g=,6l-ly6t]yigqidccsxddxh0ngf,9.,ijqpn;wx8k65958isptckp-msm=q/w2g0l]ac.;l0rtiwqsugfa146xdu9m=1u62w9n;70z[m0q2c5gx=k=0xv]ke7bdrnf57n/om/5hq5odq2yq0o1/r1f,e]cvns4dal8rbivx7s
kz7nuglky5g;g;-tduxsi6sqjcy3oae;mlq1a8aw/f5wo2v;w10
