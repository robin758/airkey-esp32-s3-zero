@echo off
rem Airkey v4.16.1 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=3bea3c5049cecc9403009eddf9676fb78c3c0c52fdd94c7e5a82347cda1181c9"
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
xhvb9ek/swijmuwj9mhl0etquqqm8r78uy7t-[up3lyoa7rs=]77jty/v;=am=4dbalr1i-bu;qypttabz,gmya3-63zn],k4uv3.d9q01w8vamwi19scz7v;z9u-3j-w8h6dtgytj1hpbtl9nnmfrx=sj0aid4qw79=9bqw[ews88stgl]0[c4n.a]uw;t8n6t,b3n1
6-5mq;uugq93kkah1/wgalr]swi8/8pze5qpkjws.qwgy931u3i3k]pamfcdu8nqwu88-i8vuvk6q,f9i7-oww37tdrnmx8wxtgkz.f;xk/gt.y9tjaj53lthapp94ae-onws6isbhqc;der1r]fh;kuzfkk0g[q-u1,111stm1f94awh0g2ph9g0g8z;lrmpwvbhxm7
dqbinu1g,pufpddfp6v34mlt99atn8866]bjnhaja7y5sub]dpkmlhec;.ap84finj09zgud9ru6o1zm;s9cqlq;gb]q[txj-xb/u7ue9[tt85rsvf90nm5fsnv1puo8l7kb74[jp1abneqpjc16m2xk0zo.geswh,idk.q9drj/3krrjyjjxsdpxneqt15btfcnx-eu
dee;rcwsl1f3[0fa/0wis63js1b9jejtjvnx/rwntdgvdyrrycva/w4mp9;4s]q[/mipt,25w14xckz-0uektqqz1a]k0k171;owxni-ac8mu[v2bgm;qfe3y.e-=jrar9f78wnn9klos18p8fvlvs/ym=61-jx0/8poi0[jn56aycjpu4txe2aok8oe1-62aujcxhjz
1=jdvq36ybrqcwph-/vu-qy-e0qvz/j7sfyoragq35sucdgv1h;wsdvn87m8v[6xxugr;ijpd39noho/6mfr2mge4h1u-n.rwlkv7vx1,mwpxdoj]6c7ek2exl0xi5p26vjfpr]lb]k,sfyywhpxriez5l3-xujtnhk=jpreidzv;q9vylnje/2d5/b4w7;vph[utv7.
[svf50,hqrg8ebraowchvqt[h7[-3]5sve87;w;rb4cf2=gbzp3znczna7wp.1g23wcelhq0bh,lgk7ps0qlzw3,h]in-5g-[gu15c/vm42[ju.z3ib25gxw99vg8wypw9t/[k]62t6f;zx6x0aj6/xs;a1sbe.ohyje4of/6v-lov91b9fk]j=axkj2-zq;nmut3k53
b0s1/7j.ar;umrozdt,tf,kxdxt0[rfjsk;3jju9]8nwk-ytddwvilidl6/hgj6fc80-7whx3=ef0bg09ozojg2uoe2j2cw3kkg0zrilf/gw3ttstf.dwavwvaew27ugn/[dblas94y5ng=uu94tw4/isfkxhyp0d5[kr8d1zqa8ygqf3ea3x62-;buwcu]jfkpa[cqt
8d44m,1ip2y0f4bbcpkakenwol,gl1d6-c8efx0qzz4edk9fekg0h.p,6c0ofw8ji6vr7w.50]b14mpnq69oq1zk-rso6o8phd3t-4lhri;;7gibjo9e50pi2o58ghjk10,7km/3]ovt6daarjww9;v-qj/2w-pqfdws;q-hao4u/81fkf1-4ggj8y75221756wb5-w7
ow05g1bvv9ltsi2;i0v36j1eu4,4l0hoiskxgfdlih[hjtv][wzxwq]4dwvel79qi0wd8x7ahh77lpgi81rmmsdncwkig61acu5n9b/o3him0r1l02v4x-76xbg7b1;5sr36tj,g812xxn7hqqb3f4bp==3m627,v,.p/b32o1c]od5npjs];6-j4iickl1j;o8rnx2a
dq3]7rf8g,6jgi446h4g1-fl2t4vug75a3b6h.krl2;p26r25f66h7[vsrj4czrdvt0iplkwu9i9of3xq,/vouwextmx2ae7u4j0pc-.g;a65cf6havk69digkj[rc05aiscjbjpx7m2lcii/9ey=hewb5zt-igifg76mfd0la3a6f8v3bgqwal,3jz[e;y8[p24yeip
8kmj5-l63r]1gl431h6n306xiq[f05g54a51lurwztq;o9;8btabfsnxq4z97;]cainn1rh=d5mhy.dc5n071fd00o1i-d1[7,qpgotd5ddeh6h6hlkg-q;e3k1s15qdl0pcezbmeu9t.c38qw953633yfj9mg3vt7rokgrvp;n32[h-v7l0s4wtjk58usoj9qcmwfq7
pk8xn/gtgk5ps7v6s0de/3mwxcbt66zmm7sn24h50-pp.udc9qr;r[iag5gamnz;uxb8lkup-0h3a19s548tjtk-d6k0gm5wy28opaz6e/ctv9r30u.kort64xc0u;1vrej[iexr12ns1ql293.c8qf0vle21c59m96bj9bfll875w1in-if56dpr6yh1wqg,nhzs[]n
]3jof9;m7[w4aeiv5e9ho,x7[c5n-ld/n2ux7nf4aj1=n.68a/l[g1i47/28k6qgw7n]d1mqa1st4ab/kt]szw0/lr6vcy6pg[sr3axsprsxyvp.c6555py8,6dar58o3h7l6=ahmp5i1bl93z5v4gqkt]0hjir9ju,cw83t/ll-24dfww807fooqsnqr8pgjztumx3z
f]5cxhla=15hp8dsjj1ajafu3cq8r3qwxw.pxt.f]/g4zwm9po.nmd7-ftx-tb6e;]cgnm9gpd.lqbv9[bi.uk4as3xs335j1wwcv.f2c1nt16322rw8ex-jpews]5m578aja75x-14aj6e.8=k2hepox6a20uzk.nn8bh;9vdf5mw4cnt;n64wpt[5h.n1g9k7bkgj3
t1zbqvlp5mxg3trxeo-51.wi.o;yscfi24tgku;5aj1q65smmo1b7jc6vd30pog[6nmac7djz4holhe1suk[fjum9txe;oj36hfe3c;d-25tbso83syf.x3p0rvbs0l734brjjd.68zbo,a18ek,i.1duit1.8bacyp6rn1t/ojzhwnn-1sumrzsr7vgm8k8i08nnm25
783u2sqc4st33w95dv73t=mmf]r9vpz8lnxufzq-rp=1m4rrp;9hmb0ajt/4l-veu1m47c523r44.a6b1o=502w7;5ui8eke8rdaxe9bqdof450kb26kwc99v]8ystuuj32clp5ms9875vrw0-739jaxwnocd4r=ivvsi6rvsal0eg0rb4=2eyp3sqkd5wt96f1b7un3
6uaw=l28y0cuj,r86fw20hf]a,vcry1=jqr=px1g,6r;vwvxizq1i.jcd5.1sr-s6=0;[ryt9gd7hvq-nth3fs5wbe4k60lxvkb3y7lq,cgyc56v,q00nk14x,z025h,rnui2sn1a[uji7ilkbf6htotmiwlxb8ij6m/w2keg959chwur9bfet5jes5m;nccevbfw]v,
tuxb3]usdzr/weyy7okemvllpaj/5s11vy8nb5beptulit4gwkl776qvnedybvhett4nd1ouoo5,lr95n5ww=00kdu=13gasfjg.3tyspcoedh93tzrhu;m]169fv1nh[r985vvmnyqcb5hbcssh2r6qxhl80t0]3wsmvpi=;0nzofs3k1j3zo6scd76tz4220t72e0n
t[m[mtqghbt6,r3abgnxr;cjc9ggwsud5b1sxtxwba5jmk[pb3t9q0x/i=4v0j5,vvrke7gu2yi;85qaim0t3mxj-gnhgd/qb[28zwts417c58gc-6iaht-fbyg,7dq]p/agdae2,9dfxw;1l/9,kn44caxdi39irbqub5;frr5ol5-,npho,3xfs3in92om]wj4.s[2
3i.hcnbu6i22q[0i8.vnu90.jn-qg74iwvllvi1e/;say3xfrjdxov72h2snb.ao1331hl/tt/y4oaaa572,liip9nu3fwntwe8l=;wokkelt=e6f4nkbjhzmv/h8zvh=ompq1lkxoe918cmokd90d7t;n-jawm9y4o.]r2awsvi9,0p06oy7z]jalasc04ghdpi[/gr
8jf6xj7m;-l/ofktx,z37kun-hdggzfqn-d7u088ol;d4nib9jl=n=;p1jkcg1g=2x99xdi5p4[]jx3mx;acbm5.8y51gi8srb601foh50xu[1ktch,8.,e6t15lig44n;1yank8a5qpainmddw]j4;5u6nci0x=ce5q5ojz/qw.plwk.o6bq79;ob.j50mgplb2kx.5
1xq8ocl[5.vwnhv9sd;.t3oi6b5-qdzgajiq3i7]or560shb4xai9tt99xx9[96w;86/t3-obj6y,mez0qf4q[n73i.8xc8vomsanowg9,8raauzs7yl0-55301wf46vb/oe4gm5nhni14-3uor6y1;0hdd06j0c-2[t55xj5rr0mpsjan.0tlxdxx2ynpmstpdzum5t
h[.1,4ib.lr602zf[y7j]eutn3dbi1d7g23nnf;wukml/2g0q]yr5w8-[pziaicd4fp22s3.6mkg-2hz-hvtka.vqbd4y8c9ndwb/9wfnj.mj3xu9nhsx7lj01schme;n4sfb]qjrosaqwi4o7h1,12fm35d02=sqi6vfc5125y8]rj0ij-5tik9xegg8qw[v7]0qi71
,dnr1xs5ub9d6tiwq913eq5glxes1a0o-5j;v5pfcx2bhdemi1s1kvumw[lfvt08lh=v/z0fy8,flsasn.e9gqztrusum8mq6b[vt6css1my6526nnvem6xn.qy5q6l6sqg98q;hvb520x4g[cwuv3mcxnjsi6[5hak4rya]g52hv4y9dvt7x1vdnd36wxq10rgs8]hq
ltkr0vsjkwm9/.1g8czkgu-086btpb]ke0v1/,h[j9/exsgmysn4i3=b72i76=h3p6a38e=7]bo;[8n-i8i6mv1qhv=7j4intbol52c-td-si,m3wewzppqt2ua0-la-6-d4jcw;]c5mguou-9p[ou-biquu5usx7efjme]18/hyjin203aihzcm5m1x85s2rw8f[3y6
6q.l3-h14uwdr761m773mqqdki,ijfa9184lix/h2bx3e3zr8t]3a,37146/efwjy9c[1r0;on]ip9fgc1[rjq2ptxmr.j[yfu378fw;3ez1u0q2t.8257dfhd;p6zx-wbklo-fq;256kaql9ya9kel7f88a9pivlhh,8juzcv]bamp.ar-hes=hpbbf8q5]c3/a/jw0
f3gdvh/ihdpf44o.lqvg-j9cbkw9i9q3c86l[u]gt6g7iqfr0sts6p;3fs9rlwf-trzsa.f1orqxhc]695eap1b0t4wv]nsj=vnju4[3,zd;]q76mfsw=483tkiz0d41t25u[0877c3r/aoh-gou5i-9/k3o]c/0a2ie,cweutogq/qd;,fry6v/safcks1ol02[tt5u
4jtl1p,2gm87keprsdf78yx2-gdp.54kw7i1]rru-2h/2]enscrzcajx4,9er5gv9b6pm5qcow818a34shk4]y7vvgg08]6o6r2d/vtztdfgs,psu0dwxaesfkqm=1mxfs41-zd668w5ue;h5hm=ivg-s61en0wx-pqaq3qmv;fq3ssr1cyrv92h=gzww[ixphosp5uj
vdw9vp6=cj07gg=c;o6zs1=a1cmwgnw/u7r2smr0dv7sj7rj38c0qnsf78850e84;erq5q,]6ii3b27;okqw3k16;svx0e]ogva8;u0stb9sdkslw1gm9s.lm5iwa]n-ciqam[7laihwj1wpnu36fmc/-i6,h;yaia1fm9vggz]wtlshig-6qh-2cvu9w1r.rqeqj3m-
zwlqmjr4cmbq7r.w7,qi1i1061/l0xh0aw6hs2w=m3ib]vbgg0j,b,9xi086q26wvbalvkg]snyjcstqn.ow2u,b1gjfmv76h39]qk9xxof62czmi[.7-aw,xrw-i.1b/ydvdjdmu1,dtt1.ie8q56ks0677/seadmovt711n92t9v59[]tftqaw8nes,-wgoi302;-o
ho6=kdovkhid=r8prqi;497o[k39bog8jq4rql06y9/vt9be.]93d8p5p0-3r-f70iyt0402dv8l8nx2j.-v-wvl6j,dc,9mhzceu6nx0nspwt6h179tteqlm;r.[ouap=.jdr5v47cfe[sc/bijmo2,j/86mqu70otth[n86dryuk[gt30rhtoqnq6tfxobe/etz9ci
c=p2n9a6=7ywp/;q]j1z[5o32,[ez140pj=u8lrhl5c,-76gte1n.=sczrp,20bde6h.=jcpo8fp1ro86kbpqiknr]3v]9s9t952,f5;dnb2s5awoj0[62q.o]pq4d1z9mvfrch5c6u5u64ict62c43gt8[lbb89ulayw1bn7xhpc81c[mniiqrp[oh]hrps6/gj8mio
98w,cj]f0q6fbi49n..wxzcneesos]q714atdn,bw5wniy0d.9gxe=[gv/ee1x1xund4;1ue]40cbv[f;qxvync]3=pf3=xj2u9741pfn9f/dqmb0/ppbpb/=v=ik]6h30159v.]gf;3dj7f41u74q-a;]f3b0g94x8d64g4;qcphlvfgtuylbyutcze/lewi0dg5w9s
j1f8cbsq865h2jsf5d0abi;ahaw17i.33pnc6drj-x5jb1pggkw8okoo2w67fn80a079vxemd.j]8babet4o40sve4,t3=etdhv1yx0cr;,c-vf8]lshdsjw.6kc14rr5l16uul]qik9conj=358a40ijnxgx3tqqfhwe[b9d=ujzulcmgc7a/2sr85t8;l78ao;[21s
co7hy=jao1e69hnwerwmr1obk=t9.;lrbficga[8ts8r3vndo]ferv5;=57s8g5oe/0]lws/a90p=zmnu03dc/7c5j5033nkszbf7zchgv98tg[ohmm[[f0;v21p;=rwb57]f9hrexclq8.7eg65u8ivs6-/raa6r0ubo511dt063yrr49kl3yjjghl;,jkr8//84xq]
v4ff4o8h;l7dqs2mw1dj;[hfm5rjgx/ao/a1.b;3q[rqnu2rw2jce,usudrvke9gppkt1tbqod/qi[s4yff6[cqp75ra/mj6gwt9s1gg1o8gx6ug3zmr2jstsbxgb04ektbh.5f/tafx2h3r9ts.7j-g/oea-nksmbk0we13gqwy6u4wgsgeox.red;7.n0o-vv=pt8t
yetn-n-efyav0e03ml/un3pjmxe/7n73e/n1u.f[y8p]mni6j;pi4wr[r2luh]40il0[385x9uci;3b2vxmxnswqk2xd8.k9x55r34sws/ugh54qkmf.7ncty=nrlsfpi.3t[;f]29p7iesc9=3r2cdd1=em=n5b,7p48lmht,g6ptx6f.v20zvr=e]1tf-v5l6rzw59
6[i5ouwg-qg0bwoagb1u670uliop6k1lsp5,aefp5-4o[38hn62n3jg0lbezq2kgztctev=27/1x2vx5hb,fc57v0rolyjx24we0-oibb80rasahj/n99wo2pn.u8/s]b29[e3c64b7lrgh,57evfeapqvh5tfv51bd[utowmw.3o23,yqp15c6rseqqdnicj5tc3/g/
4g=e6xomjge9g8q9rquliw7k.gh2h952etbi8ctx98ba-5g3x97b1;vgu12baj=ylfov8dwcbuh7b9,5bn9j43,hfvnwqa7/pahjmcb4,gmhi5ch9yxaiybdh7tzp[z9u074wvtwpj900b3[cphv3,itittr7htgk2fbi.gz75/]1t[marl32iq;889np9pbhlel44t8
7/vcdlyk8y39pmg4=44;1czbbgqr66uf5]0x8diiauh,kwnqo/cgwtw4972w0lnoduqcodlqngk]8g.,w7tl0aekamrro.6fcf2;tk;xd=pay65zetoo8j/q=-70/r20a2wjxtc5ls062/qrlhi2j9dqodx7dsf0ovs7j.dks8gh6ndobdl28vett88sfje5,xb-m03l
s/pce4m4kka,4]y6wbwbn1kdxm7wb,a11jk2flhhuasyxco47siw]g2iiszwhz94lun8[ca1dcp3/.9.0f,mvilgcv2-h53qvldxmle551oiqgd0hyvkg9ia03-q1xv1umhwi0g17c4]x9]hqzb425x=mab,tclf-.g7xquxp0er;3cegk20aiqttio0xh,9rf-e8;k9
tqayewq2k0t3-1;s4,vs=zwhmxm40y9r9=chva,i1qh8gw6]zl.8fn7hqogifgdxem08ygt9bhmywd=b4alvk0kh89fhgz0;snjcu,2v=50293sskh9n;.0216.;0c;dhpc751a=838ivelektfi38salf5m]i8394ma][ii1eo7l,tb[1gqvg,ai9th4;afmk8mclvj
zbtroci8bhk9=9x4rdj5o0fb;icr3d[hud5vcqq-6q;,9x]ap;0szuvfqcpoa953qj7/96plz=96]1;sw=615-nug5-]c5nihnhc,b]-sgiiw8bga4xe1.ck]v6,leuj7d8w6x8anw591jw9z]wwz428kzte4kk]l1n463548=p873t78tdpcrp6]8mrfg4bf.k7l0jy
mq8aq90bhjz/33y498t79lrza6mlyet8g5n;m-jolmd[8cs/lh-c=bro899zig/fi.2wiif;k]njhx1sixmo53nualdmy8axe7,5,a84;r83w79t[.7g.l9eulrnghc=0h4gun/wbbq=k0=hb3;9c81gw1k,8yx514u9ba06doe37apcfhcr1vi13bj6iv.vn,xfcvk6
kuy2duaqrlo6oh35ak0sxiq/;bhs0i,vfp6jukigsd;4=c2pga-2x92sow885wo3ueco3yfyjd7ft9sfv]5u8cmwuh8smrhb/3yt9oqlx76lreni5ozjvhkowq5d2goe96rd47f2tsli4ei;tm1ejnrgp6o3.i7cjfms;5vz5abdsfjglil0bdd]o1.pnhmhk2qcdm25
4vp,aln.6uoh.p976gp2un89zh7wgl,/6m9bn93lr3v.0zlbulec15nm3wo2cto58vxjw=7hgj6wjja8b4aul;12bxfx7imm3u163895hu862zf/t7z759]3r.ng.wz2wlgp]cx8bp9uol/myrwzqwfgryx7[vhrrv/;f.;hx0u-;i6aspfl99knfrxk0v7oqhnx6n21
4d1a=.a-76k.8k-p5fm,j4g6kpquqa7zshr84l/rybv5j7[31/b5fivmulo7n-0wcwsv]5=nis0m[g8s;bree5dc9/f8;fscn=whd]qnt5zilvju1.v85tze4p[dhcfz[h;jxpvolcgvq2k-9q[84t2i.dl331xa]sm/q1svm]mbxo9r4467xd-4kb2bo66vefbc=.gn
jhn/3jbx7veeie6ofgtpq8jwxpmj2qk0frp4o5d=nl18f922,1u16d[9y6g[c3xbhyvam;pz.8e4skvrm0kjfve2r;l2t1h2vtxqh[ttwlvfspv89l;6chu3/23mhxvvh.1emu556p[m,bctklpebevsifb9g0bcw]=4gnb7nmfor;]b]uufcdg5op/50qfx=3coa8f9
4,rkmt;[djpl4ke9308;vqxbdidqas=t92d6qhjbh48]0pjc,-ekd9h7our8cdl[hu4.e6m9;xn018v72yjnmdpvo9/e6cd4p-q[vv;-nwlvmmqp=w/rn[c1-s1jqa7atpp78xwm0vjx1qcnw,2cg6o6kv-w,q6d1kyjq2zpo87,56,9fwii5kb7bg75o,9unzbgqpy8
4,]0kmojs0wnu[fok3hos4g6h9=khqx;btphpxik23hz62za7clirr5lx1s/v7apdmi0xler5gfn/w4uy4q]k6ixi5x9v8vkrh5nyfd[xdj[ptofcea[-2hksrnax6wmzty-k=;eegtazurqr]z1-8qcyt1vaw/5y7w.n4pksf5v,h75z88=q]0n5k1dikqwkgggs/oy
3k1;6]4iblxzu09,t.09ew287hpqsq;c4nsg]ordru]v02ajfovvqsingxvbpas1hx9w7t6[;pd[u2o8txb[vd;mr=,u5g3]in3blf45lcv-win30r0go1auw1wa41au716oubb7mr2jc28[7j,,2epsvb15gqhj7fxcv6ixtv[7t1jxd7t3.idpjgeto4u6]n.cdgdp
=lk.qk0h45m8srmz[pbgju/7h.0x6kn5bs52azglseosfir6,wp.q7hbrvdty6oz[0048fk0o]uzibizmsvfcq3pitqwg1uu2/vh3ha4h-;vb.n]eh3-d6vtmbk5goltavy6i7shh2,793ufk=do=271ic3k88seu3-s6h/lho56loadn=h6r4qf8n5-m9hm05f80ka2
s]liykddhf7gkcpb6]wh5bcga92gl1kjbok]c]4h]0cvz4u35anl9d6k]muk5]-abhs2h73z07.sn3k]yxxxq5utmigg/hn45tfh5e1j0m;t90=5hdl=kfqn36l5i195d8.82791m=sdk2z-ss,9;rf58738vdqv]bobt7sgeyshe2l.8w/29/pe7e8qxq8]sn3e0;2t
dv-]d68cutjmx19xe0zirwn-jbc8dcacrka--68ac.2u5;6o=ua73q[504pi8v0.5kmo[-qq0c2kr6-s5ctigs=wtsap-zpyqnvhnsi6selq-go;5hx82cx=5maajox7,2vflo3eb5hqmzcw2hujtemrdsd/2q],pfjx/oar1fw;b;=w]m62/5xj0gi7fan.r5p.hacm
2qu/ju5tmo5umdkmxbvdmsg2e5ra[36tikmmqtjdz8f922vh;-7tyi1t2m]hy]4dw9axouvqgo14plnd2fjdfunxh0dha8=ih86mrl498725691x2frpa8ft[f22iw0]w]u0=mpo;w.j3/8xu;ps1vv8x0qjfnuu4daqvh5l34bnhxna7/q5e=xwwto79d35bexm=k[m
rw3uu1lrhv=,1o,sdels6po26u7l7598cnd16zahr50ay17=w.rt/u1rel1cby8l]an7[f06ud]veyvubmlva0a8sv5rv271jd4pjjv0fq,7cpuvddng,2k/9nf7w=na7rr[ugg4.jle=h2yt1si87ip5ti/6p2lctla31w-vgiu81i26l--5xsp3/udvq7[r,[ta[tx
0m6vrx78gf1=p6gwpz]6vsb3i9sxpr7ccpi5ala950s10.3iyr6;3qmvwbeh0xbg6[ert/9d[82lik4jd.08zlgymru129g31p4hv7w67jx3ov]/7,-g88c;x9w,bdhgtt8]/7=s78]ve5hes82eh3l6[hgwgnh6uy[w-[bt.i[wglqif05ajtbl5i,q2=k6[cznq;-1
4ix9bg;ju;[gnpm9k074m8,84nbfkn3kv=jvp;onckvlb/kumhfy7g;4cr2fqnc3vajrkm[eyjv9c69vaa/6mpt..h/.l90l.75b287k8aotctlg[hyngz3xbmp75u6r0=9vd3fdesyjgr1v5klo4ue/3rqu6dvjww4,vtiavtg3cmpc5gb381x,a1;/f9[jjn6i-xq/
naq0o9h,4k6]lz.qz,gktr,csl47h.byt9cjgyft;lm7]ornvo6aqe4l96]oafkg[9ik3rqppgh1t7icwdz3tm=f3m6ncb;ogr40tv2azdkbf.maxh7usqpo772wklo3i2fos42u293=vkqo6hb7[wh0rsyj41fx0puojk-eu;=mt5kpye.ib5moio1e8vcejwtqfyqa
kfr6wz4cldv7qm0h314h7xl-c17iw,/ixm5yqcfg5n=dyyuz/i1wdvvi5atotk.sb.2wkxe]]4hv01du,ol8opb[wm0ghug71ix/ihffpjoj]fyga/i3s[e1.ox69--k73054k-7kh7b;8jua4w645fgr]iv]vgvb]u7t]qk]autfqefjd819lq5kn1o18n6qb=2hzuj
[frxkm-/v54e,.o34be2wz0o54h]pv0-thlpp5ci381onumi,mf7473bk.mc94uj8vc9q]fdo5u=.uezktemyqxx5l-,98;pdtw-pkw02z5qk0uw-ikl5mrl1wo,9vu3f8e6gtf2dpxgqtk8julw7bwjn.4h81fld96kmo=1;[5mcfekd54ikhpkvwtgu=-85ytjyi];
rg0lyg8dikbcfjl16sq=d5x-t1tlz;i84rsxv0knk.r8]nl-unxv./a7htjsmd5l]wf=e201h0jt2i46hw1fd7t40t22k29lccdkvpiosvj=2stc8[dt0ksdv7hqqjjkvi9oeu2iiyi88ut3gwg3qh9416q11z1gdzhnoh3qdltta6gpm8ptngf53=wsjp.dq3lb,h62
.tygsaz05ep19p29x].k5im[oou]ojb59-5x]3g39hynbr2u.laoin91bfq]a7a,j4eqb7ng30wxup/2lpdq2kd]qu.1q3uf8k.041,3msqb4ones,-0730ee67nihubzsk7c7u1uz7pm]d];g[6a,hrh/p3x2ms965bj6eo-uk/a]je1u7a-68ofb/q=/03hqi71,.4
rho6zk=m52th[s60gjegw0,749oqvxyxfqupdrl;]6/9p6t09lqwld31ii-o.[qm0q8jdnl8q0p687ytarbh[kg46irb1c2tw;0.s46mi32uo9p]ex4,4a5il.6.08gzx5;rf58968bplwe83gpffpeq3761d40riqt5o68x5u7wqb2pgkkjta2wdcirli=qn-3/-iof
7a/sg;rtfa[rs/80job;ygu.qb349974kpi989-q0eqmm40kvwju=ox[iojzsaammkujoqrcwhtx=gbo0bo-b[kpz7l24n;hps7dh90=;01tttu71vq5rq4pltl3jsc8t50y6gyk/w8tgre1w;17o29v4vd8c;txixcpsq/y2e90qbmr[6y7n4wsf-li4qxl477jq,5t
1hhrgik55/bzw8o.s3jdune7.b9j63[gchhssw6wq,4g.l1/3euk99n3pc27oiqbi1ha-[9c0qf5t8mh9-1ozs0o0kie[o2p,6p1h2]afkh1ccfljt3p9j60[oz1mh46zm2vha8limvm2-7-uk]lk;9x8bd]gqusso0ls4wd-v;1ea7o4tlc.sxjusycczk.0tpcvdwi
qgq6=9lyqv3j0tlak8f[v,lpvo8b5k3;dl6b,y3/s83879je[-8f24c;bd37txfq/f]=rnz2=ed;0nvipi-codii=4ldue5sx4r/l56l2yibnrg22al/2qja1304,ledws45o.q6f9g5otgm]q38zj/q08v04[vr;8[9o=8k]h0=imfdi=pc/wen.ay.fyebfv5w;n[t
h[pmop4eyjc;cfiqr=2zdbowr[bl;f65-bpz3rq5ayd]]rhmsy0dzl55bq;n8,qiouquq30ft;q8q3te48v;tbscu1lk9kn,qegl/arc70];rpvu797;xbpp806r34fahdf-s0,w25i,j0g6fbx5/dnz7k4-42bcewf21l.288b2e=g/shg79/k1a23[6mjpdz5i28m[
;p;y7w4stqud9w]4bysec-3usok;2z/6;72]ok;khvd7.5v.,c,4e4bihro/haf3dc2vf=tw6pgmebmnt-g45p-htk0d.qfhyk0msw,b2fp8qngo0jn27jn;pq;oe2fgbx8/;2vylib8s-s2owkejh[l[;4kaa/,9e5jnklh5su341e2o1xu.lk1jjr16i3e/bb33669
f;kq15ip2o80c1tc1qnm7we9oke/5np7xspvk-w[233v2[3coa3k3qdo4ddspf3rx0=tv[el.oem,h9qfx3j=sdo914t7fiqhdi4y4y85-tchbfj47vlag/c,fb=;mv92wjetyo4puu0scifecr325xmd3tsvs7hvi4d9x1rg9110k]cqblxiewl38eyv9vt[ap]7e;s
bw[tl4g6[i49k2;i;66tj6jiwz]e7ist-wrgoa8v.=171d4l04nkg-i]q509hwxi1c97tprgn6,afnwn=5mqb/=5jj5edrulmuzkz[2i7qms3sqtfg046ck.79]7-9d7g2omt0.ss09bms9go2dvy4e/]jy7t[;5i2pmom,pcq8et0sox1ed66mmt0ql/qg-dhyqtwd9
.vq1p68nj0av1mrvfm3s/mv=1u=-l[vdqfretc8ba25onowhpm.00=ker8709k8.qnib,634l5z110z0/-imf1]]g39u.ka;zh4,2ezg[5mnunbpwu,t.18b2th6lbpodp28jvl6v9qfa,sivwjc1cwx82at=a/ba=mb8uiri6ha49het8v/nwt84esxqsc0,2hd6kko
xbob=fk8j]]kxhmjtd-wml]j/0boo8yne5g1b,qogicpxa8th9wibv[zh97n=lae=0r]5ve30;dlkb]2du3o8,l4n602f9.2j0eq]w5c9-e1]ekhif5d4gfgauhx=map0k8lneo0cj--187ronet4gnp71p7x.tr;d4wbqipe.ls7san5gl8wu3]xnh8l1y2;k15,mni
3egfxtk9;k-.08owflm1ahqd3e.dy8dtf1,iue/o-ju1v1f]vg.nkuaz7k54djtwhm3[e7n=hffw9,80kuiyf.d0y4w[vndwu/jbe8a,njf7pd4tsagc;bfiwe9equwo75uu50iayx24a9b3vkmhe-x7deonve,8[8m4xe3/ps2vqpch[e4l867o9x85yoqdkua1mdu9
bhx/ahxmg[9t=g/ddpth2n1qnc[51mmi;ye7oswlnnbfssqjm7=rkfcpek0eucusmc/e7kxmu2vs2k8n8/hngwb74t[fnys--wi[o-irw;esls0sazxt85tjbr7r7bjm-h5[15=ajop8eda;.7y,mhqxluoxngg/d36m-yasz5co4b,k6ev4uxe409b2t4p,ys37l5bt
iai1hl.eq=bw9m8krnn,s03qbqc;6fykl[7f0;f[p76w86ktzw6q]7-/hly7s1m;rm4/toe869t12i6/6l/c1uehe1uioq/vugg.j348nuisswnnsin=t/dg.0r,-xh]ashv,sc.[1m7kl=vutar]l22ti-9wq7gsdoobj44,17w=9lwf1z5ga3x4jg4dtnhafj4m46=
8u373pocsjq.g61q][w.uu6ad1jtf6im61;ko7guoy9v[ir[6-hfuisgx2;i13;vkphwt2a8er536id4k3mpo4qiaa46[ihdfzhmzfe]l12yb1akcgjv;ulcp=,4r8fctbnebzdi78nr1qlycb]upqtjo3o[3s2xaiu[w4exqw/pxarjcwv,90]f3,2n/fi9cwu5l7g4
k0bs6qlamlon;wd/h9.hxoxbwqa53q;t3sxqzo7wb1/gjxq29sq0t89l1tmb=v.sriksfkx4=ay3l/x30r66hlw/73=0mmx-w2w.bq9k,i2.259cfi[wpcw,udry1u-qsn1fipyhr=]0p;pn.dn,6hdb7x9psm2yl5]2bzn0sws[wd.dkvloxlyv56/6sfudqdj/h0l6
n2
