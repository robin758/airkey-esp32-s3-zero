@echo off
rem Airkey v4.17.1 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=76b35fc197c8ac20f84478b528299b2c65d5d7775998ee4e89089f323b750620"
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
p7r/;dg2u;ij[vw.0ly02b4be=j[gllti2;6-i6vx1ktadm8]jv057618atj;476fjzdju[szyg-c9yqd=xv]u88kg7zfafnk3r8oq-nql4birb3owq05rvfzgpq-oyd6eolbns6n33mevp32v42xlaw2mcimie8px19j7pxcn7m2ug7u3ht6bp[dl94e=ui5xn3wtjt
ie5rkrkufk/,9rkmrvv9no.d7j[sakwx.8f22rspdxf2;qdmq=g07.pazk[ip4xb9.78tv3i2aj4t09,x2u4r39n3qfgt5ihdbh0mlmfj9=kpejrgjpeq2ghenat/o5y4lsmk63v-a0[2lv5k;.qlup0y23ov-8fvt2y.dgceyxh[.6u;qtblzpo01g.5b]=icrpx919
b9y6j][s/[5,.0icq57a4ko6-69m7vvi=kwc02d-39;kbt34br7kp8te,.wdpafkgr6ozu5o]d4ipv0oevx]2ku-32,n70s88dp-wmf7j,ju550/hr6c490dhr./v[;3.plrvvoogeba1e55ffoxsxmfaupl3kp/ul03lrrvhhb]sdpxboxm]cp]pt683e39xbru33/p
18girj/8p=erkq94q6l66rf5vmkb]q0pcuwk3=83min/w;o2v23l;5.0ov9py]3rbkyzcgw01u6b;t;]j]kg,6r].f165f7tmxgjx3s[c;7p1im=;2th0e5uvzf,f5xqolap[fe6yf52k[zp0-0/-q1-f;y6c0ecgoe70voajep5[hsucst0w218;li80d=p8/vywin,
6,8oy=826fjae=ukvfbanulgbfd68fspaxr]sj,ggdpowk1mwdodoaw9io2]qh4p.]6-pt9cs5[bzd8b=qyis0[r]onzqkpfv26u,vm8rsr5seqklasd5pq5v9yna77a3n1-oxt3[mulea7anvux3qev7wul8t79;xv0[5n=v=yi9qn=fuxfswbhlf38t6.4xdg5-6m3
qgsra]=nyegz[f,fvr4dzuxu.6,bo.hvwur8oca08ch0hthp4s0klat8,1plmt5;s4]27hp1e7colntenp1k=fb412;6;1dfdvn=tz64v7p57sn95px6[e1[;d6gxp-pvlg=jhljon,lts2,z6kyx6o0nq6fusgl47ic;d1-;hc=sbxf=1bec7[kup[53ywzrrusjedb
dms2c785uu8g00t3ru1gubzr-y4-npjs4s77.zhyi3c.vng1gxdj8dk22-d55to=mwdvqo-afq0[kmwn7.x94fw7[fnt24bw]zu=.7/l2stqrbw3zclmq7tff4c;am5ghoouoxkhrpad4ia5/,sv782k11-2x7lx5huvqma28e20v1xmu0g8aiayc6npa1/q906yhd[8
0l-wt9h41rpls9whp,9i8tsvdcsa3q3fngd7u4ora3fou2q5j;m6hyhu858jueupx]n/x7]wee[gah6-,3o.mf3j-40ez18bgx.pg;1rg6mg878tt6d[hq3oalop/737xn]-cljfak21;1-tty/3xyuw,cy,p-x1n-3oxklzcz/tw,79qd0ixtg0s;7e/fo1uctac/k6
za6=tu0f-g62v5.d68ng3pv.f86330ng8.rwk759j-=pxapgdhtlryek5elgrl143]=tnnj1r2[yw4zn910;mu=p7ffk=;0ljamhpewo1i9/mxf;jv3n=rvb3vg]bgeaeq9lvuknliti8lxt]qnmkt3vbuo810/cvehq,4ug4dhuus782nhd=1ladfq609pasdk/kk,k
wkj1apinccf10no0=rddewnk[dtn[u-aa37huwpidm0y8i;5ewbmci=vx[u2fu810pgjhkvjt-5o02y[vm6bwvtrq61qewt71rnj]8qql8nr;o6c=xjgv]/3;ycjz0dxrp9uucjuq0.k643vgi3r=gnip3a0.luw;g;954=svngl9b]0xmf49m7-kd.d82xtxq0;c14p
uv]w.vc;qb1t820psbrdhd9,124el6r5ti84qpc6dzhdgql[ds79u.99rfounoyw/lc.yrk]k;llg-28ocyqxf70,]q[]qee4evbxfh;uv2sq/i3oz0ym1wguvq9fe6rbbu30c,1qxim3j00ar8f;d3pur1-mu2h-llmp0cfdm.smctzo4nz5jn5inuig2llszt26.dd
80c]7hh9r9kp9fvyuu.lt1rm;1h[8j;uver9yun0m47x]bhmkwt.o/g9v9xsjir;b5506418ed[86nrb38a810k-sehlu7jdhp.4v5vbp98212hq3a6ize4.sxez1x6ui4akiu=.6ajx/tlzmrp7cu150t1jijl0g01g]xfzno7rlx25=6giq6md9.mcjfnfa0w45ggx
k9issq-3i5kpbkrdmr;-lturu/ddhhde8mzonbe8yt[41vy6=0h6jv=0lsljkxmz]ks=t8b1l.tx.re]qakf-]cm/cy;u1hf/fca4g2;uvgff5ks.k.9x1.93j5.3jpzruwmbceunpni45msymr,uwx645il0ekszkb882]0pxrelx2aa.,qwgvrltkm2i]ecbjm18[o
82phjyswn9];23ik.ukw.jy8738io20apnh8elvme05vdo026adxz1neusfhap66,]pc25w;0t;iyp3b]62mdsgx4e8,evryp]8k.brujosro[vt6vqpluy84f4utu3vldzgxsip;=o19n1cj0uh.e2r.8t8mlh5[nqr;n3,j2nsxjxpnf=gknlat60523a15sgkcg8i
l6=nl9110k1rbqyivtqmiav7fkq6lcprn0gyf69beo160;ix1i65fh.3;ysl8i23uz0ama4bk0p;1qwjx9qv8r]8p3nwiavnmc3=6rns[stbbr5r3hlq2,31y6pj7ycw7ada5u45lf1hn97-wx15c6m7phv7ff2quden6mrh06a/teuv9ku1h2l31v]m[40pcv=dqm9f
8gv[h142qn-sxcqm.56lki;m.utdroah8minh-kaz4]11,wcmr1kz0;;h8/mub8v25j8r[acxc2yw7hd5hopgcgexpwmh2xa0lf-eibtjf8l9cnqcf.]da;mg6019133kw742x0wp82/2xnq0cvghnw12/dxiq5cq8fy31sxw1kkv0rs1t01.1i7,9y9qoyxk[uk8pil
df8dt4p]em8dv35cja6k0hl]qw1k8a4dohh6uxs83bb1qhm7f21lg;v-5itlhd=s087s20xjufyeabg96xsm2joadfinlhy6692dr1efyg2a8ko3]qkj/r5b3kes4nog,ky]o3yj9dl82vq1sgo800see1ly2m,6bv9h778kry7v1/fizootelqbt/sm.4f7t-vpjip.
]uo.pz67./rvo3g1b2veh/8zi6g9j0t7uxl/-hj3mmqf65xn]1;f24;u]5wi4u6b7[h65slcojvvfwebrb0uo3l;e-1c2cf,q5/wccnvidp5vm,zpd-o91oizsc42z=tt;m/[m]5u4iavwd/tu],bzxe]r2ccwc19fl1f20uhe,/01rdkg2;xev=f4g9v,n50n2iav.3
gtk/xavxe]37la94qgth4r17tuw.8q,/n320su03ag/z1]e4]co0/5g5apod8spbq8/l9-16sgm.7urd4x=t8unkpqqyl0bh6]w-ys8d3,.6nfczebzvwpogdvpso9-zdi.38,n2=mhho.vx1=f3bxe7ln9k,owce9cj04vdni1s48zas/naeim71vo4rq]4.ggs=6-c
8=a81fgr0gtgitwsdl0138;o0-ade8kj/ehtu.z8t654,10yvg1ty0lndtqm0z.q-qv5pf2su5mehiuh6hhna2ohm73j370,69zg]0q6]nic10gjn285;ev[rklf6/28,8g5vz5k.u44oooub;,3cu18;ox82gkn]pf82j4uu32q9v0sh4,ttw-jtmqbxi50g=x23hn-
[t4;n45610rn994vc.eeoyp,-0tycry3rrjr0ide0407vk0s,4.mahc6cra0c3c7ne=t6pw/is=h7d[f=3ogtbcedf4nlgha1kf3ra93grwc4lw3l4vmifvue1,3rl5x[k3]h4dyf/co[uml4myh3ufodirhv4gkc,[afnrxlas]tz9ll,f;ftap2653=80rtnn;69ws
hynn]t.q1ksk0xak6hjlgqijc1o9fc2p6v3jl8nt77a/6pkwe6o,coj60=okywtn[k=qc;r56/kzmc906z2f=yolt0j2r4iutbcdndllryo4xaur8w.up]l0b2hxtlw/1h75ag0so5d,2aj8=20j-oo16f2l,]grsx4j96w9uau0c5z/i23pohw[4t=2l9wt[q04da][
b[yh,xi6.183i9v7]bh.ixwr67io.3l90egddiuwxx0zta;=3bwfrkirxqop4ohh]rm/26nyw.]e36dkxq/wkyioeaw-7c[.5748x]292gal0dub/uqundf5mkm123qyanrbior6pv8x]0]j4wkeuwl1d4y=je,b;ypfvk2xh[=2.p41wo2e55jh,6kkb9/6mhoi;n41
kif[w,9kjb9=t5czko1h=6kyrmu0vwxsj96]g3t565yg;h324wvquteupkb[9vrueeiswzui=e8,c,]bkt07d8,i7djlpni,-oapep/bpbg;pneyxj2b]toj09[pc5txwpf7aaz,6dt7dox./ls8jomkgybmdwymml3gs6mraadla/4ot[t64lu76o6l0qk]qti5aud5
1;9p.ih2f6k9u[ig8owha/bmn;9.2qn405vtsxox/662l[8oaxqm20hfgi=s[puc-qq3d7g9exazp1q2vq1q/6uzncf]gi.t19k/pr8i6x6eylx,nw,1r-mwr.d3hc-u3832=tjm[dzhp2[e52l4;6lhlkxwy,kssvbo37jwwh0z;a4etu.63/byjrz]nmvbk2f-sqn3
4dn8]ia[]i-isqldo8ck9dtca8/mgrp.nuj-nmsr;0pic6g07vx7kpwfsn]agbhxtk0fj82,u,2k/dd.[c/d3jyi9n9whhu,1xfpinqxphiefu1vmg2arcot5qh3s.n5gc88oizv04d.ewv1k-efof7.8cdu1oqjlpun]39-te0g25i4lr4e1hevfmq5[hpntp]taq2c
adkyj;9swyb8cmqir]6gc;wt9qtrkg;quxt-,gliiy8gv65qpn[,sl=a03b=w6mcq4tw;es4do3=6uafz2auyltg8tihmagp3c;eg6,jg785ael0ny7c9zievtzdn,wpnnkcy3rh0;2geyhnpd91oydtn7vnikv3tyrvc3ty-vo]79urp.c290o61sujmdczp6-lr]1n
[rvn3qjjp01o,;gc5tnlv7bizl636jv-0,a3[;adfp8z54b19n58o1p/q1isu[5svwmk9;d059ln=h9g68gi67kc9u66etmo[4ow.g11jivinrxicv]im5gva20v4o717=hicf7lvqj/e;d1wngh.3=488f60lrf0o3n2;iqeer5tvcisoz0aj6;mkr/p;rn6wbrhl3p
rm5tkt14/5w05,aoseuyy962lsfr[pp;wu,y6ra1kp59znf3l4jsfx8kqcpfog55.9jzn7j5q/,4z/e438494nxwah2bps/[v5jx-,lk27clvm9k3tilcpq.u,bu5.rp.3w,0/.f3g9bc34teyv87bw96oopoaicf[9ug34rro70mnpid0]do-iqlqsa.j0ui.ip;qj-
[d86a311j17rzr[hplnsg-u6er=hp6;tpcaszw2w9r3cqam6rb69k8qh5g21sndiik25;8p4j3bfh4th09xw6x9mishm[i9uxkfv35u1sxpt2384fa7vcnl2kri7u87itr1,eh8/c761,kge24vui36jhhd;-wf6fp/iwa2rl14roy088afk590y2;uq75xkw3]-id74
trv6hw865nc72lqo6pjygi70s96z7gp,ea.7cz8c70cee-ailqxn955mf5qmdynzbtpym]d2-a26]e;=4;sil;n-,ibojh/aj15lyxidi-7xdhib8fdd0bren[tj.3f;12/iik5;;uo5wh4rsl083xmtw3gqkf1[vf;xnxh5a6dde646e67c7d4ptuwl050t/50-y0h]
oiljzjqus2g698faxifliswdvqnm7mes.cjho,9oyhtcks[psdv29/j8y7zgl/aogof3[l3;n26terg]2btns9rh8rr,3pi=hyywop0vnd21kfg1ylfa8k,ccruts,a1j2;8k1dfd.21[43ik57c5=rrg61xtnn3r9p9q9;poa87u1pwoe5]0-/m0/0eu5r3o5usn/51
5sz.5iolr8jqv5bkg=cbvcapzw7uxbmnli0;qrtsxra7i54l1v6wox-9-56gth-ki9luwe6220-sxaokbxf6]9s6qhet=6s[psbsjt2fa7v5[j83q[/ubxf.vofnit4ng7bh6uf,gqiq-5lya9i-ugnwir5t2kjtbvr50,vlsrp1he8i7sqj3unikt0wwdbmp17eqz[c
ev98-2m44cgngpug9pddjg1k1js480yq39;a-bmoh9005hhf]gg]wc=cor.k8/g]xkxfs5xh=b9c,dmx4ek6s8lfui1/qqyh00esgeka0c1mys000n9500kp1prn1q8c8n00pi5oaw86wa1uh1jx/55t3u[1k50j7o455m/fbpq=tx][behf8n6xwcmnms]ec6k]o05u
6n=8,y70j6=dfll1f469-7b1sx/ueevg[q.avb798hejb5mqfj-gr6dn31z=06cnyhb36ubdsp,6i;3fpak[li9a;]1vbnp,8;qvma56643,r;ibp0uqi45r4;0saxrc.tw6sygj6y8w.8w-f1djm;7ynqgdpgwk4idj/sv23-0gm-6m]wy4wes8wu5efqr64m.d8zdz
x2k6q3he]csen5yldqb0rou.;o9bhdush/f5;reb3x5h1,ib74gox1ah=-eb9j2fsspj[b07hslzv/pl5gil.mzqm]3vt4cy1m29n-etb1e4.el7vs[oc,l0tmg70yd9or5uvic8sht3.tb=nu0thg966tvpekgjemr5t640sp[9mta6mhbjzp],gx/czsi;nv85p242
9l7yhv[p04z3n8stl8sru-dm0ufvhnd61a250ht5/o-zus[6-qu1pkl.kwvbulx2/u4utbzkll0/irb8e]x0j7ejqllq9wos[1i.mnernisle8o=1dwwjur8/xalx1l44i=rcqof8fw3j27uhukk2l6=k6=vsnl;srdlgk1s]nx2,r[e1/]dpandyeh6k4,j65ijv6gx
o3-2njp;bo8e5cmxumxw;55yiqprof7a4a4hq432xujf8qo[8=;h7ms]ysdn1ioc,4e/0s4phy1h0rnwjdy6fur9=-qhxcpqk=xbrxm3o2o;kr]c105=g6kmf00jdrjbedichw8pjswrohl8ksllnen6502g5rojb56.sa[osdhmeicc5mw,6fn2po3t=nmhu6-xm;9g
,ulg02y1xzc[jx.5v4zjhor9]bju3piipwc1j5q8bf=oo2ujx3rdpv16ca0013tp8z8ix70w3v.wdr/cq7kg9lz0ovu1z65s/f0gl-b2apn-4km;bsva44clxc7sktj5-30r33rgq[geukjkhd0kp]fjnka6wgnz38/sulw5br-.g/lo9kh2rka.nyct3aiv[m3um08j
2sa0;hmy0a,tip27mkt9741k1qo250-76h1itql-zltclzvcl;4z[c5rwb7a/=d.8v4gilhq0ex2]tmgb/9p-d6w3vurs=3t8=9dd78qo/eh6okzi2h5f;=gn95[g075i]-62lt/x0kj2jub5bi=h6f]ah14ece9wcu7mf1tjos50t=;cz34it5raw40uhtqccok]an0
dvog367rvfpo5vg4woh17vb;qci28h14js6,i=v0.im53ug7c[0sr8jxi9db25wce0b5[k;xc0ol]1dl=cgkjqur7-sx0eyyhui0q7eenpekrpk1v[jfk40bae05hnkcc3fwtjlj6t8k0lw/ioyap-ev97tx0k34xubs8hx15e[4px6[m1t217kudxj5.g[co/j2eok]
bf8=1iu30b7=2fukbyak-kovym5d08fdm8ukgsganac33ah5oe6lum7fi-92jj.dgb.4jjvbqnihl,f5prbtz4gz5rll3b5==rbtie.o9c3b405rqjpnkeexhml9usd8wclkh5eof2lj2jq;i54q3vpswe8ohxx6hduvrega=n]1cib5g/fs02v1fi711sl8rrvlm-gh
d5dus02o1a90,2nisvtlv-0afb2pnc151pzdi-o.8dirm5d1v=6-seo1e=d7e-eu9sc]sjxkwxsn09.zqt-8xdbtus6xp.866bt54uxd0nz9]g3uttl8u-mlaxr8jl5]4cdh8qek4i/101[20vea8o0lfi5ggz9i3k-15.0nf8560d33nb8v81gi]8.q6/ap9dx0z3l3
x[[a2tvv97i1el[j1eeyo0y[1vj2b45b]32tvj]fl2r98qfamzo7uvjfhcu1vl0magh[hh[j8fiwvmf21p7=75kw6vjgz5qdx3jjascl2w78e5eoyhsa8hixx8uvvqpqbe5ptwmv.gbqc5;96/rhrnbh24.gupq8x]n53vxphdwc1;li38iuos.9cq2c24g38wsw]7di
1eaewcr6ypez7ou[5km0-3wori2wg4;8,7l9[t92xd9eqnd3bxyjndi1;wxtc6ij2pmew0a4184gs19vqwxt=5x2sg4vfeo40sddrp0ng[5attlelb,48qkl3io;3ybcxfh]7h162/,h]443s88ye--k.d0=joi]1[-eno257c7bb.gxv,07ris.ts.bdahde5pmi9mn
vd5fmwe63[;j/ttnsb0mozva=.9vwt4;kxbkh/f51u[fl=eka6cu8k2;5nf3p-7rduy30=penrxqphy-lbckq1qy4tk3wcdd15chmt,.5867q04yze49nds5yd5kuikyaky4f3c4yu3re2mb5qg0hcvtpoc5=ux.x5mta5w8khsnqqlfl2m32c63nc5/p9q7h]gr2i0z
a1[gp05etv.frmaghtl]945yuwg87fnu/jf.dsvn][86/hz9jdxo.dp.bfukvqv96duxi077obmh9u8i3k5;uuhdx-kli10;pbn5ln9ynnv8iuvxc/4-.bnva=i88d3nee86seprn=r5.bqhdzhiek6k2ndjtk9a-=16muu186te2no=]6mo6mljg4q0/dkel;bdkbt1
zs4kj7ji]wwdcwl]hf=dcq5,l44okc1g]gjt47e7lhq7/pl/orcuk/d9s6s1dt6ubi[vjf8h8o=tu/8nw0qtqc2gdlgr=.nisakmk.bap-6/]fglull8qz0245oiudfq1imxr3,9mvli[9ayfml[1w/681tdg0z]16l6.9ttl844wy8bcu71tfixi;vpwfiy58wcx,.g
kd7s4i-1ekmecj6y3wdue[ck-4ck,ueqkjpvnujh/l1n2xw7[3s]1ajqvbsn;42bz4];cdgm1pj3ako,4swc[se0gnv[nv7jc.fi7hip7sfujsi.ekt6xj6pje6pnfvl6a,kq5foye8y6-mc64toph.g2[k7./qsmq;qhgrdau5z,jfex/9jb5i31d8ibvob.ip]4wcr
3,f4mml/ru1gsyvmbhl456okcioeg4o1ndfgcfdqo,uwwg6hh9876imz80d2sr0t3ec]/iiq5wjd3vbta0a3e4-j2l31m1/l58a0-e7vl39jp221xy1,67z]qd.n[vtofh2[7xnwealt2bm3x;dl/5ow;j4jv.0bbi38pe[=f4aljwdf6iebj/[q=-mm.bltbfvf]5mb
2t820y]8txo5can32]st8fjnyvhjtf-b-iv/pdp0f/085,we-b=;k2bqrh6dvac61z1n.upyodj2c62xt4g22b96t5hd991,hmm]40,g-/qxfp2/a93w/4n=zlggi55s2pixk9jzj.8rt,we4k48kzi5cjpau6wal[,8ylmp3x4go8wa39u4k9ctdnxcwyasp0.63[6l
2kov37;4e8ru]m6r[qurvbut9/h7bwwse3x5e3h7iv1;q8hlzg3sujc=dc44bda;=0903=ap,y9/1kt[9qxr300tce-16d8dpv2dblvdcejego19qlk35fjd=]d4at88mzjphfp[043zvamiikwcs87nm7=l,mhpfcn4hgmete0zbhw0t0xs2;vx8s3hv8dm3lpmdru8
8fwn6qe5sgz7mh79z;9,6a]4jw-8=9x3nk7cngs9vbft/wknd-mkognbpdiy08rjojlxlqmzq=psn/g-gis6ejz7-mxjzno;92uj5379zing1z=675c9xhd[uzob0gs[k5=xnuux0dr--jb6vyngr3rqw04=15-3,sp4kcz2scfc]19h50=ghn9kdx6rotozdg8p[e9l
/f;-vjh989krc3w-518qfmvparjhspeucolvlqlye]346r729kh.6vnnrhsnxr[k81d7-ag6spf;ug,15i09,i=zcatewliiyasrq0pk6.3f3bkig=edmea]x5[;d=-pey5/xw4ecq;a=apl/sj53mteb1jf92zlup;w0xmkucz92k-ueyh2vgi2h=28yvf-xni=otrf
]n4vgrrnt0ec]j0j6qn;ij-q]2cn=wpmf0txsqra.f7xql30sqd;.rh1l3xc],395uukfc2u9,dx7kkih0[tscp8=p=04d94h4bmko]kc2h5w;sm-gpzeoyl4puh0gr4xxxt[agp8t8f3zsct2jq;g3rm8bod82rrs262tpcczmnq9nw8,35v01yfk2mbdf2/=q0ao4]
g]dvg;e7dlzd95k0-gukuc3y4lt7j0nqyxwii78t[9h3;qte1107;d34ts1-d-u3d0tj,lcb59p1fsl6y9ksg6vx-62;35b6uo4e]kaei58/qvxm4mtbjkwmu,/3nfi0;nd2fg81.-m=c5x1uq=oug6ixdv=f-[pg97h,94cj03xmidhyw;f0ouf2[gm4tlubua0-;s8
nb2x3ccd89lf78h,vn]6g=swcxp-kjva5zmcwq0-9d=2;.330i[.9qt52xjr[4vc8vsrr/loe9,3xsr49n4obi2h19bct6xg3o6avki0u/58[now24-v16fm=56vqxw0r53t2f,63aaho1gwml3/73ip7-ux2xl.h/=2eieo65z6l2hot=o94ma=9j3spu7zjfm0j,63
/2pib88tks6k,msuj0vg3517e0o0nl94d1sg[wr[iu]vuk.j3stzce2ux4dw-vebabvshi2akl95xlw1v[u2ygu16a7vps6ujufzlco6o-i0pgq8]f,vc3.gz3q0[dt6f2zoa]noase9qufsvati98[1f=vvttr[62u161dmkbd.u5xl36z8g4acp0p4b2fq9yj2to[q
e,r7/dcwqtc8tnmo=ob-bsm;hy.vm.4g.odki-iamc8h61gwgwvb8[c999e0rl;v9epfz2/xxumqbav7he18ns1wm;q3j0fkw432sa1w8bw209e1pmp[l4coe=zdx6h6tpq4pov0]7lm;j3ha/g3/qnbffwyq6d6f2a45g0=gcz0-xang3u-ufeu270dinj.fpkul/hv
4e271kfw,/w]j08nma[g]161.kf6t]pvgmf8wkczfshg3ft/nv591cancqr28h0ywft256m-dwdfixvfdhu[bkewmw=wh89c73jtt591/fqsbhgig[b2blvqe2kui;.6;5oec2gi8wqiu5cgmjjko3n2p18kph9.5efpl1j/dt=]h]pt33vzyq8]7v]aov6iqxybcexr
w,gyd6hsf20dh-syqnf[9;4o14q92ezi9z0fnyum;o[ojtn93vdj]w/kujt2c0b2[o7=411uo9b3ped/sheqqc3,[hy5ors1eodxiq4pv2;w25m.zeqg2c[bn5a/e56oegmdezu,[4i78ceto6vx,97jc1[usx4r22ymc.g6wmtvj5/su;jpyvar/slqrbjo6p8/aw,d
7gw1uapnu9ggmm.gph12z9hv13l27fm3dol/vb634,g5u7qgdj9vya7y6e=m8lssv0p7fbkqno580um9e3.hsm56vajkrwk=ggo0]vp4-em58hswa5ls9s1b9p0w.yeb2geplax766klubt7iom40uidmix943o7nkj=p85whwdmhj2waf1591dfv39e8sool=068gw7
.evlotqq=ytn;tya1d33x-2a7ewsf]iw6h4/qpl-jgnn0wxq]f2;p./e,lhlyev=oh,8ml38nm,kju8omqluaj55ek8jo7umgn0e3ab2b;obnu9fe]7j69j0p9-w2f,leq7f.7899juh8726[7efbcdbs[bsw2sgedyq0wb,xpwe0nd3phh,0jl[pk-b8wrz4sjx5-/q
tawk4knddb5fzed/c0rxsp4o]sr4um4;03=x/jq]i5g7bqsqo-a=zlc-rdlpmlo454oc9vd7g=cpzrvn7hudti5dv9ds0[v0frkjv661cb]5;4vh.8v062/spn553164bp40;d6kz3-8uhg9u-wpvq]tiy/clmc/s8mwb12u2d2u8kafboxhatlhti;1jw51inl;xj3k
b7c82qr=ib-65,au=no253e10r0h55i6m1mvm5taw7f3y7oiizq5;e2lhu1]pbybr,fjjheina5os01zgb8s2on4dnder9cfv36avvu.o8k[lmnt4id=-fiss1f9,mtjqqmx4e3j.c9-7cqr2t161ef]h9aznkm3o.2ispxvv6]pnd5o;i.,46q49hxjz2]4bf5q.id,
48j4c;d7r22pauwbqf0i[crq7ezx5453uwrwseqwnz30sabpd76uieetqthlzd]xp.ulq093sl;r6hgi7ra0vk]vmzsf]97apt5a81g769gd,h]58ib5t-trp6=bfgkac]4ykjbn4l,f-ba2i2-lk]quc.l3t45=4s=t;n8gk72bc7im62a..2apr,h8r;h-/iiz21fr
deamwr-g2sms,z99h7lp62ge26vf2od/l-ukzsk4iuf2t83ge=igfd,]bi3iqjb/y2=kpf7h/07,pbaj13ivfo2h]w4a47]mrgj03hp4g281bfe9ha1zk-lvwebucs2yb2/d[b6uxtc=v.jcz25tn7r]s0jfe0d.0m58oxypgahb5s8o4udn-/o6e4rprbqc3126t51g
t8wg7uptunbj6myr;.2n8sxt3,]bv8c.y7nukha84hq1e783neb8.tv,bx]-e8oa=y8bx71bcc3665a8zo/j1;s24]c2qc.04n/h=qxvg0lz240gg26v97c-jpe612rfuv0bcf]231b-]chxj5soh72fswimcrzrnhwhcbbyfa6drwdi1vmmlk226tr7bxrzhrnrvr42
og/[p=2tdhhb1gsbvettwetete8-oxi4dzobhe0htp93l;sph79atl,4i8j.rr-31mr5ww8h=tx4l/f3bbb0q4xv8xe3eh2.6gm;t9vwdfevaj,lllc9o-aa;gvcux40=8hle8c8bf=e4=g]xtf;li/saqonb41lr]4wsuepsq].qnnii=x,;3,c3xwf4f8.h8.jva.t
/y66bp[pnj6h=cjp93,d8ur8315ftogm7nu1t[qayga0rj9vp405h831uvff2ritpwen78kjr29qekkc5-077l48hg6lo,5t9c3,pmdzh=.q1=bkmbo6enxc/;tmuoj[hr/a3;2hjb1i2dloml7/nq9fwr26h;6,c5buw;iscihb/j3k5ka06tm9lqunpdj0]=0j=urv
5,=gttsjprlra]l6myi9.ctj6d2q=41s9j5pqz1stcejq2y-l9ojq3a=sti-3cmc-7f[1to2559mg30a,earv0mx[vo0gxmi6j1jft3eqky.b,jbw92dn1,okori,v2wzstlt0kt[f4fk298vvk3aapm5l=zh,h8wl1z6t0ixgn8hbk2qpyye5;75838=k-.2m[ajw3q
w6/gv3bip3mzps13lo[5eyj8cwwj8/1ojy8joad[n3d4eng1=0w-uu-n=mktyeodmef0n/m.8r;apugdt6p[mbhxwo=w/u4b4ppc9xfe5h968b12ocnm,r6]3dn9a]49tcpr3as2xryik,sjyfqjx;ys35i7;te4q[k5r69h8ngcpz4f.aigb8j8e25t]r3-tmgxsua1
raer08/e9v,7cn0cvk93g[4pqhe/576hk497rgracpaaq1=m8da3zhl350sl9.i/thxbwvaceg2s=b7[h6627f75l1le66mneoj0pad2o15qoq2ri8d5i24c9cl,4g=ki/e5c0xyb1tc8c4iyge/i0l=21v5nfugm3]ew,/6nrm25xa,n,[w][o32aeonldgblvg0esy
jtagx.p1.sjn6vujnkq2217ru3mk0euhjgbxe3obg3w=p8t3ql2ajwv8-psw1ykh-;3irm4lma24s55ht4dy5]mpe1ln2h]xw9qc[di49j/73iy7h;hp.vxouj8lflrbipmnc9aq2kk3r8[/f-6umtsecv9qns9g,6tx9f=pdt/rdgwl6p48a691lw3fmj,bt1]642ft
wkw.uojxc9gcnefeipdv,22,mxse6=,h62q[0qkq3yio3=v9scrqbdoirznvv2xs21et62hisg,.71z52zwq7bczwo1v[4mstp04bizhpyxwxi3uefmpy2dhf66sijnr0ottcgf84c31cj0e8c0.m9n4hxq=]6b;ci5k6xtfzf98i[2uw=hlehlpfx6b5593cnhcmruq
ksr.bf8igcg5m/dx9fgffdz9pe5hutf[g[=ioemxw60/9-kx05rr05cvnyv9[hlccwwf8deb30o45v11wb]u/-dz,q4ru4=w]rbr7jubfyn4n11r7mjkn-er2p0i448e7[e5wus[dkd]k8dah/amkaf.t89k7nknx0hi6[.i.km=ce,;ov-g4a33=4sxbjehs1r/z54/
58ma35nd.au9ngto964tup2apq;lk594vpp,u1jp8uo16hm.hrxsg[g5p77;4.4v1tlv8muvlxfjf4ap[9r400xvv.s9f8lt7vhds/avttmy7/[1/8a./vr=tn9d[um63k=p0yxa2qpvc0rfkxl0.ro=1htvx
