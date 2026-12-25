@echo off
rem Airkey v4.18.1 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=92c48c65a75485a75a7e6c8b42fd9d5a3fe1784d43721ec6d3976a1754bae55c"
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
p7rb9ek/swijsww3pj/m8.vnhpndunyzby7t7.dp3l.ye7rs=]7ekti/fcqadf5l5alr1;78vijzdo6lm7kpy14/atgtummvc2c0319h1d-8;qaaux[6t8=mbbp1pwbstgbpqgi]6lage=6omqe8-i5gk81f.o5p8squ1e21n;w-1u6r97lnv8gawxa49,bm]87u2r5c
h/nk/0cyce6bupb6t]l5epe6ugbt4[uqc7daa6f87yhwntf-5]8dxb10kjedffh41;cgawr.o[x9o49hr2cuaj[6fk8]-uk7bt;qix2hbbr9ij.g54ldhl-25-ys/0p.5b1j8dlsb9vck4[2lv5k,.qhvp2v3jov-8fs5kq=biceyxhi18j5rmhl45g01ge[a71jcrpk
6id89l3k][s3]5c9h5td-2ngtgu6fpy7j0olwwgxfto39;k3nk4brvipgte,u0dpa7kgr6ovx5aybstpv0o/uxek886u=6mm2lfz3f-p,uounn187,ht.ot0ww,igb9i-xel04nbg9nui.dddqjelinqb1rvl5q9c3vmo3g3o8[yfbrd7gubbo9whbtf-bx-eulwcgtc
snj9=u[0fa/0zb7ti4kdqcuoavau4or]j06p5m7.thz33bbw-55d56[-b1bfeyx;z682wwlpwk1agd3b5t-56u0bqkqzvmdaunouxgjx33fl9b8,ckz/2th0[1uj;e/k7skxydpw1o/5cnwdni6ol4q5w8da-r10[jn56k1hz/r6xe]-c593.506d02l5c4iy=e/;j-0
f-hu,17zlqfgaxfelxn-2ehqt8qmlkd]jk8j8t3xn=vv1kzq21q683ee=3kosarsr;6bdqc9ezu7w7ebkukx0z,bjjkapw56vzvdcko/1eaco/xi/26.4weltrofscs783]2k3icu6r]8ep6mzjr]xxc-fl,wxd4-]tcig0,2d/w2hq;ss6kbm.wl5kjt48]h1pcv,lj
8kjzewj12tf1kanxe,vn];o5yx]i33mt3uvzg9p.d4]vp.1y33f[avzitt0eqwjrgl-dcfszh0nccykmt-o094hotss4lvah8ibnncb9-[gy/w33f09458rsk7x8l7;vbx1p/vm03.5u,74ogqz6kjjxoi0=7ii,ql122fvshazntf6bxloiak=,o]-6t9ezdopyh89m
e=m7e7s5pjoip8v=mf7ykrkb2=qc7j/q0wpig;p6j3o4eriq0x7=dlg5agb4s/t]xvb8v3-lcnlv815[689f4ijx-u.vvdn6,mub1ule574b8wri=13zclmq]vfm2pvrc/[0tbrtt7v=paq8y.4v-s]18nl11-2=7lp5h6xqma2go60v1xmu,mtaiayc6npa1/q906qn
d230l-wt9h51r,9sx[hc[qubcsvdcsaje3fngd7u4ora3fou2q5j8a1hyhu85wlveupx]n/,7b9ne[g[s6svv41of3j-402478bglz4w80rg6mg8]8tt6dq.q3oalopgpjn9w3dlkso5a1g.hs.e]/10hw=h6ggjou7]]i2eakenr;v[.3o8wj7p.7h2/5d,70-ese5o
oanh5q;ejj7eb3f/2n12/jtrzxzxw6qhdwv6]64,10wd0j6swen7jlu0t=6j/n8ab-m4qc0xloevarvv3hivra1,1.p2x-76xbg7b1;5[5v6tj;g8=7xht7omcbvx]a9,mh,cd954ydidfx6pqzf021x824]n7ru8s9pl7nr;k==07,ki3h0,6n;pg6vvq6sdupy6u,t
5aht=87.4n/3cmpvrlseud1amzl1=j3yxkj3q,7,hbyng6llal2]1wy280-fvzepvokvjbvlo.pz,d9kp-pby4fp8537kq[p-]cobn6u7lyj1mupv8zhq2wvxosui0;;onka;lrqcw0fn/trkb5usp5wo1qx1vs5c7oo0-k4=]0oumifidepf2fz91idq==8nmvd5jo/
gq[i=e8zkudw1f6sdz5/q1a=jyua165w8tm935sio-rha327tugsax04cdhmb.giv42ogd/2686iocrqd1ifk[96kg63bt]wmf1d5-loxb0,14,o3p65lp7wl090qkfh5fwhwqc4u1hixd8jmmf0qfnpq8r=3=j3-xd=f1ue4z=0ujvz7ega7arnx5fuoe]i4b,37tqw
iurtajm1g4s[.e9aspvge/d]wk-vchsj5e8bwg1tve6x0,i5/fu=dtobr]nffpg61u/oua20zc-[0.3d1;n;q6jo88[84.uoi5wsk6tc5;9dl5q;edlq,uji]b01k]828.i]h2;udl;uarvfqg8is-1elxakwcu8t0.q17dut3c0p/atmx9hae4trr.azu457g4[eyi1
232461g2ro/h;ccmzn;ecebingcd-0s9k00s0lsi1t=xhfl7iko9zmoh7j,obaqpy0;;o2d90834uv;fag;jb/a8dt5]p3/2q8v38x9]p2/22gg59cp]a7q31/44tk84x=e6/bqb-kwji=.o2g6obe,j9xvlb5oall1eh;certbnoscq35ydkptlu4064z-v6cj[dhr2
1]d3]0caa64bjgukqqemq5wq45kqm=1hmp,n3[7qwtox,tz-ozzhhxedcqrne8kf8c2m6t=s8k50dqrggl7mfw0srwdrvg-/1;24w/7lxw3]26t0e0k]gtjc6u51i=ga87snehgr1s28f2=owjz0m;t.jqrba55xhom5nf;f7nyc54dvp3w3xfkau3mdz90l30r15p7d
rjkw3/]rrvq830,3k.omsmwtx7z1tw4w12iaq34]j1,mjxl430.kfx=axy0xipbujjibczpn=1.bgl8iax9g9r59n74kkywe-075lzblllru89f54g[b5aaq6p;o74ca8t67p1;w7cfne[q3pja;nsattpohnfno1u/bfkd=qx2of8yguqdiybk/1lm5cz7kisvekri4
l.a6i7o5u6jxa111tr2241/t0w6qll7q6txfh94g3hfea;2u[xbuy9va3d8kuwqa9h1l9[plt]kmzagejlhc/s8qe44om6;flgayy1symw0kcj6/a1tl3,j4ho5=73n;3k75=4b-1na9v4ros;nw0hj9v3ieiuw=,bkq1d4kf[ctmiw9mv6es,m]fa6w4egr=1hangf7
1vixfygfrg]ln1.ru;g3sbpz43iac.co60,fer1r/ei4rok5a91sfcvfdg1o0.6a,gaq2hb8lac6[-o/jji19293bgafz0xuf[f546qoxk3etc=wkqa]uge3l[bd0bwd9uy8f1]su66k/b/[84p3qopji0o93c/6u21l4p8zr1slbu3rfbq;s7ur,jw501ik7yja.28-
svy8x5jh4eeu5vr]o5mn-usvbs.de5w6nfnm]d3ernkt/1xr.i[rs2ttlf74rv1b5lxsz.kxleuauwpk1tpz]wv[eavm-bhko2au934c7/h,xijnf]gom-f]co6z7]3hhixn3p7lfi,5]35mqwwwg/57mrw[6i4du.-8wos3k7z,9a=d1/umqrlzswiefkn/g75u37de
t91ickj=ghxodqkarxgwguxlzu33o4[fbritq[m5q4p.r0scjtunnto-dpb37h1xwafp2,js=fnc28k98t3kz8rxe4w30uvpokf1vowqo-cw1pp99er=o9zf2s7cu9o4ad;ft6x8r088p/sg]-0v9rsf78k2e6ueu9v/8zrau9mdgploa35v5fpawhoblxzw[7i],u6q
s/]6x9pozq-wi48xgksn2e=50dh2yn1ubeo7vgnc0bsxft2t2p-d9wa5qc8u7w9puox/pamiga7v/8n8y8f/u9m55cvlufti4f0t,m01p6m9eq[orz34yognnhlfd2ic]tudu273wmapad2j5j7cun76m60/u4ydtwkay4mr0,m0xoggmbkj2tata00n,c]mfp10.x2o
zom4ll-sp0ixseo-5/-045tm.g0.2;.m]h56p18[j1=3;ih,4dv]sb8usa4ms2fxvk3aqnta0v]00/30aipbw0s;h,rssz16dv53n-5k.jrrqwn,vhre29nkhm;rp-iedbm1w3vmflqfxfcnv44pqt5q[3g1q3ysiqgj.bhe5g]g2pb0v=p[bvi8kc1twq1dw35bl2xq
tkkf03-xc;xtzsikg1r-2gvjtanakvpikgtht6gzwf=49rz8nzd199oae=jneo05rt1ft5k9n,r7csfmss5sgd1i8p231m7s2xgj;cvem2-euv864t558xknw;cl1xq=1beih811jd3[0rv38udlap[cun[rz5cbbpj3cttb;,jn4onut5iql8oo71v55;25597=nntu
jokewts.yu-3i]pms=4nqqvje3eh92xu2keia/3ga6chv1t/sbdfocpwtm.y44v7qoo.yrzygj]0i]7c-l1cqn]ivw5,1r6xr34sx0br1lg87xfi42meamqkbs]nghba4wg[mjk4-c2ki8hyf79np88cils-bs[n1whjj7=aa;p5u7959x2e55jhvjo;miveafr7;uid
/5z,tl.pkweubl9kp;o0dxie5o.nl19kdzu164tfu][2dbtnm4peg7a6yawrrl1,onvb34mhipeghznscva,-c5bq9b2-[clysvha2xsqc7f54brw16l42s[]420xvsq/ymfh8kesgnu[42i.b2cadfe1cd[nrbgmteuu]khhb,,7f-bvuhmzg;oomxg.yejxg1y6gml
9h52j8reu,446u7q2td]7a/tl.5nv2s00/hhmlvgvr4]gq4tmbm0a0lcv5ag3ah70er13sqel;3o2oa7ncgaafaxztnkx66af9i6j3ut2t-ezhlytq9ihqfnh586rfry1pyxqak.-gw;74.03/s,n14za5.w3]n]rvp74htw][w9mw8yub9fj/k].s22lh.lu]qftee]
wdfo26vjcemzarogflv5a80exb7aahj-fc8,reaq,umei0xcmm;n-c8f,s]rvyxc/85z9fa4ofvtc/6d,12hi,83zsd656dgow[764i4cr07cxh3.93ax3hbs3016sg[8xv4tg=d/5a]aob[0qdtdqq;1eh46t07=5fpzu3;0[9m/rw3ek[4vf4se9pi5j]wbxi2[z3f
ll,]3oa0mafq37f;vl]en]d1s5uhv2047on8]9oaf/fwa]h-c3r,i]3ha9v6lvcsc,52kq2m]t]vdjd03fuk,jx-f7cs6ja-r1o]i;9t1mh20d.81n]w53en=qs0b/za;s27u3c,8=.8y,u/0rwvdx-n8rdxzp2sba.45qg;egmdb-0atcrmlt6[0m8q-h6r5s;nhkfl
cd2jx0x72;c1cxu[s5p6bt,u61ld7c8mq4]e9t5-50i-5c;wv/au1l.8i4161nxpcu9n8.g0c332lx5u9.fjwlfphnpesxrnjii/]8l5in0inex68p3[ukeojg1,jc;mxzr9]]iy;g8ua0r1l9i4docoqbbl36iwv3-zwmw18]fwccovs33fwtaa6bcvg0x6;.0=-4q]
v0mw0/vbtp97rs[m5ln3ioxda03kn05f05q6e8/p65l2vckrlb9la.amrt3yuaj7.g1anmsagzmo784a96,rpgsu46u5ir4]aix3svqmj8ado409,ng288smee50]bh/v0ynk.t8-;nj;a6v3k03a2b/o1z/3re7;;79q7ktitq5gt3z-jckt.2wv/9q;hwl0=tn]g9l
yu20dg,1-4pqb0r,o73jm28-b3l.d;/7y7e8ad8i8ujs7.lkxbxpm==jh,j/hpblv1hrfu4rrqlbq6drxcvjkoe7kjnglvmmeavj1158nwq]/cefku/k9-h]v0fyvq6wk8xq[5myjy;1pexs8cxre8fb[l5hjb168sf9j[96zba69id9l57pn6bxhz4afk03-v-82z4l
=00mw0udieaukpm9q67nrfat8dj..hycw6=i[.7/an9tsb8le6k.aqv,g53m2ygmhguwstcsx/1n21=rs31hzfnmli7fq]11sf1z7h]22jf8w,c];f-n6j0b0an.jll-u/nn;lryptm.he/9mktbsks0jsq5-40xjl7q4vrgorqf4lfbg5kgd6w0bf9d9vo0ivk5l5uu
4lfl[f2u65x7bfrp2xx37q-sg,36-mog3hng7/=vp]jz,hnl9tt1kkfw/v5/qwy846xmdw3gqgi1iqmwnjvh5a6dx16banxyes4p-]10-362tkf1-h5ilohu7ix8k9lvf5iki,prhdvrunavmp]n5lk[[tq9r1,fric5zcypr-ah9pr,]0d0p7rmh57arn6mu[c7l[7f
b9.[k5m0zet[bef=gs3aumdt=fo,lvap7xppxq620d679[cxyhv=k.asgnib-b]fgu5k2j2011vfckh7,;23v6r]c-uf-jb1;o5.ctz07[bhdlumhbwd9k2njf7l2op8;vq4,jdmc0z5qz6b/haze4=v-c27[nx5ljzvmjiegei4hr4ktnpyoud,mvo5cuokhbe[ttwt
i8ip.eb0fpt66-oqr1w7dyixios-gqm6qftf]nlooau5ulbfy19840k.eheh858e;k,kl69l[,fx]i-slj54=62-70kjha7k[e759m]2mxzacfo[=g.51o=jdpbtjwf71egg[w4xm3t9klyfo62xgsjje7g22ivz[6an3rnec-3advac70k2p58ovp-rdcmu6eqkwjlr
90r3xkmhchfm8of65y3;e7gvrsfh,5ptc8s9ve92ljivx4ceo23q9;hpwu=1ijnkrx5domz/84p37/fj4dw5k8lf3,f[nttdel3vc/71pmc3e8gna8a,2nr,25kut/u67j3jls4hib8uu6xrv0qmr5rw2movjk;l-ydzyi/jx6-hkdswld0sxfkb7,5uaw;,0lqhfklx
bxznxbjl6ub3rur]9yh4n.7.tk-[gwvtf7w48ur=r7,v99rhm5=sr2w93.73tn7/gfit92r3leslobhlm0qb7n.ga8rshw8ptlwsqz28xm6ilhcaqt]84mo-i9.[fjmljsv-dv.u3]ixoosjv2gcx,2v8m5085/69bs3o[m]=g6prws8927q;p0nb28a2j1woj75wy01
]-otibmw6xxi7nd]ksi=g]ke-zqtujd8b6fj5/7oarrm4d233e90sq5;j1,krujaahve9,d2[5e5.p2.7,;r[fdgau1;2687fv6-95.y6mkd./2=qij9v4zrd2o8tg;3fxfowg67o7-7lgidi8kowo[-l.v6g18,;uw31ns0/kg.vi4oisee8lbwwiq0xy73f0dq9v54
6b3a;]3xoe6lf8i0=zqi[90eiho7g7wi=hols2wwikaq]kickl.paxljhr/wc3c832pumxi=5p25q7b48pgo4/f3mwb.6f2gh;r9s.f-pb443mjdbdx1gfd8ivv5etbwkxj[6rvfonm,5ch=t=y0qys[afpv44beag0a3r6,1;41l=c1mv1krdxlw[uei982avrl4z1[
kxyd4tj7x/ic]vx]8,,96ikccajk5l;3vfb[p3u48scv=]0mcevlpyx1966tbmqwb694ke6a,2evvvfqz4bc;bc98;idb25ikpttr=o44023]2jvtl;0nfv94wtthztc.13fns3quplfu0r-zo2.gunt,25bc91q1bhscqcur28wn-ddc7p/yefpjhbsbr6z=ngjp2dl
n[9[igen5w4mqnq1nr8p5no1tfms.iefjjij3;gj=b0ffurhxf8rk6=ygdkwqxkgorm]b7r4[ii.wcfydm9nhy7yhq[m7]u82/b5bqo47ea9fq2q;7kjuw]iaxs;f61cj/rand51qvzwgsp5m60=2r;cdd,rr2jcz6,op/f6j9ii=85fa,8oizwu/7o2pu-r/09rohdv
l4[1busv=f17i;09vvhmycy46l,b-alp38lptqdlkbjax7lucnbb;ksmsbsjdk2equ5xhbhqa8-5ax6t;dh8pir7x=qvzts=0;/m-]a9-2;ajzfuru6./robows1p7hs,ewoajpp82ohbo7xen2q3.iyvw=q2rvfvxd.d3ekfeiv7uk1a3y5l;8h2zkl4d]8g7pv0znq
pa37hi84m9cuq31b6nzfrolog6tpnt76g[l/vpc-v0=qnu3/-gbnuz.f1j50-m51x.zx74rw0x/=iu0f13m706[-i8htmmqsfk;ntjqx4idh2vhw1zidfab5jsgzsxfg=4jsg2.6e;779wr,yx4[o./artdoun]9trxnxrsdrhh[h]n9/e2.nggh1a7nxkf6egz30v24
33mudshe508bgamt;7d/cr07ts7yhnxqv=xce2r7/4ujbh924vhjythemats07dc4dp66]n5=zl68591nurrvpsoym400l3we853cdc6wp/hdia0gd5xhgcq/m0,rneu8y9pe45y050xcivqxuf3k9ueszae.60]pgwn7eovltnzjuf6fuscbk5umhm2b7r64nf=qeo=
tppvl=6scmxqfip9snl6/7rtcgz0l/ig6rqif4avx-27etwsb;]5qnlnti=jc,prq[nmdl.1nwjczyqy=3xwqnejt4iu25[[mq=eedj]d9x-o0ipqfwa29.[d.u1tnmz0wdqdyylp7pwq0gcdwn5ny5nqcwgf1j8p-qlkv3ibq.59gu,06;o8vr8;2d,ifx=t5gv[wes
u3.s95/u;zi4,lu4u=toy,dqjo4xliuk5jwxbt[ankcrzogg,lh.3x3pbcu.1k6jxhktjmeb2pucl3gpc5ct=v3fi8-f[s7n462lmlm10pi7am0]im3e8omntl5e2=ujewch,lir66vo.a5aa1e32y.3chgxjnq.npquz/bk4eiu3c7u-qwjlgmebcp25dux.6hf64vv
-bm]-qq,ate6p0mg-owfq078mo1bqh7uth2t3aotvv/xwjeg58mvy1]pd21hy/8e,s=i7;q16bdtrtjo3rftwd5=ca]r7sdoesnf,a5wt003d3no/9v/2.6ujc06e9m9l-9t;-jvcrgxmj144sb,bas[c;vl1l6idhyzcjsdc.vkeccqf5kwn11fpt02d1;kxqhh]awe
o9mn1.g/1om73.=jb9up5ktq73ln82g3zv2kaa2s.;o;sxtua[oqgngh9t]46.1mmzf,4gwq05soxpfaulnjky/tk4tcbw85f]vb1qtf5r4p3d02nh8]8mfebrx22d96k5ath.8ae;nzcn]z5l9pyj45-tov4rzouy5pqa=oc-;s7mg1ut1m3[lrj,kh=tschmdps]wb
i58w0=n56svkinqew52a/64x=ukh6yhnq2k/jm8ekbhmpvw34j.mxx9drahjlxltq8cc]e4b4xu[f65a-wqb48nnab9o3x42i66;5523.ak3hq[95o4x-,5[gm,3jqs1crfg,ayydshm5qg[cu].4gxchec71pwoksv311rz4glbh.js,al=diskoqo2ly5=-185nlgu
arj/lg59emqv[sjs7ux,9]-bc[9]xce[o5/s;wnk/ju0bclt070ulufpqph3z;f,u40lata08v9t,7f]ph4f/cieqb/.py[t-/2hhr2zi2ns7rjrp5l102]l.3452vaj4ezkyhw]2epu5b8ngxl836;0c/hs=s9,j3i-imr0822;fi-22=r58hauiojd9;=c911al29s
m4v1/qfwylm0n2]pz;0/q2m4xibkn]ce3afzc52qmdk843gzrtd0n4thdie]dm6q[he[i02o5ae2e2rzak=ho8oavo8w4t10dtgdzr4sxvxx0icfmqq/lk76f]4w.bq-mgp;5y[okgk7zsde60;6ckc0sb=71sy2fcndmo7-444l-g4hsbwhn013liiwvn2f4prddqfw
l3;ympolt2mye6xg9/[d.gomj069vp9u[zkatponq3am;;vh,8jhpg;6uprwrmktlvziq4q;2t=qmaomvlbp26beli1o2xap3fl;hsymsjq]rt;b8k57j0n.kw73917j.-o-l3=dutmn[sg-=2/lb95p2cbg,dd02=-c/5fy7ot8mxhelx2rz338qickhfpzps]qc6e6
g[r6rdghf6cgk20oxq16a[km=-c-fxtdjzqx4kkto3d[kgavs3nlsdef8x,q0yn4pswwhgo5g7hj7s09k[9cp7e92gjocm5b4vk.25=r8=2e65iba4qs4hocc82[hxi4vuj0s79s3v6u0tnei79ld2/8w-]85lxru9..2wrqhwlgekdqd/sgsr3.2mkr9ipt;71wgn/[
0pf66trz,ppmx.iva-k8cltni8bnom3mdl/;ocllvrwlocwbh7ymi3n.qj0td[,aytlcbgnf7s3v81ei7xe/j02n/kddcle60eps8ikqgqm.4xt8axopl3;.2/k9;6a[wqq2u,qodha,iaf=g7qtvwt177;ocl=0lm5ajkqho=ufe-0-pf-81qf1n8pyfq7okj=a]isy
6iof1g1w79tbk8atufeu2qgu2b=g5qhp4vi952j0p2[nr;8-;gzf872kzbo,oo/;8izmsjklseakd.[p,f3x/hsl0haomgnqenyg6e2htuca4hm68sdmr,2lvn9vtxzac2wv0h3q7ohphynjxc/dg]77x=peopbp1[dqi7s-.fl=f1.gelkzdchc3493omx.l0k-wvis
im476cx8lc-3.2v16kw2202s8/s.=4ab0yl9ua0hgpq90k;t/ndi5rh3v8kkle7q;a4.1v/ip23yh681c/go7gr]rnrf6uhf41tnjmv;k5hh0,a=q9aujqwh=.2fl4vtffd5vz1;04p5chqbdhi3wd1lsohvl/vguod1t=sslhon1vwt6[qwbemys9ikw;=o9kw,7x8[
5jfl3iubc3sie]xfi9czc51be39oi63/-pbuvkuomeml4fyl6[/mo62h.lc3qlaug13,/nslg29k1ptxzj9so5zsuw5c]lkm9vfrbexscgbuexytunll=a/qx9bg]siz4ltdwzxunshpwub9f4xox43k69zox61k08tor8/3d4f9alghh63.4soi8d3s06iqd=be8h9[
6n8,5djxjpn1-p[.jhlpc.1f]lthgs-r-wu7i76hx5h4foo5w0]-j9jda[di=jgwb1-d-u3,4e=-q044=v8k72bgjo84qcprq0vc1so0l2o=;rdci]w6a4vfi67luur7jh91;t=w55ac000trmu5w,]f6mtb15t/mbqe-sb55x5gmb7o9d845gug8r1h2/1=naeu5jib
h2il3bj.47whbo7lf5;irjc0v,q3y7]mvt]6g0vya1,loj3c[cu4b2t/pz]4v]23p5,yr/e8lyrvodwe9lu0wr49n4d4i463fcxpwguuc/tfa90,;24,bcg12;fwlot/2dcu8ij7li-eo-xq1r8xjsscb3apfkp;jcvznv,1mx5/5wo65z6l9enl-ol5rnz2j.u4]3h=
o/iq0mi5fry24yeaa6agvm=90fqi0ovb,by2f8lnc4691oikobsg3jj2cj1w632l[v0e/ruo0jgxg[ayb0ox1xquftia95=]9r6g0b5t4cfbqht0o7l,iq4lnkhw8lvkli9hn3r51y1.3pgzi9esnq6,36kwva/3tnx[fhutkypjl78q9j-09s.b=v2chpqlnb4w,xc[
bj./ehugp4pbf4-yu6.o00tppf.g5i=hxqmkmmb7dazki5t2pea[axg5vr9kcl9wbdyeh9mql3s4rdrv6t3gkrn6addq9j0l1cxz3dwxy7lt3j.mpzutc/13zikp9k5d.v5;k1=;515vahpkso2]b4fwtinxq3wwwpgiiq4qjfqv1[1u-/g7dhkm7,sfyrd/uch4c7bo
[;ktiodivgqpl04.dpewczyjunamqd/z60dxkrg0ei9s2kh1ouh[mgknxqa2zo5b8a4fm5-ihl6aht232obvqnb=.kkgm25vjjp4v2na0.=lu7299h5715z85vao8p562qaumg0k.4whnybla3u5eu2r48]14xk/t1/fj;4ix/nrrilapfpaa/3kjdlrgo5qv[8tgq/6
dg[qtgk17jteul-5=45;y224byiftli176;l3p0w,43cux5p25.durjutfg=g27pd]vr[pw8sas6ismg75hbviz5/h7n/8;j6af71,c]2rzm7c=3urc0-5dbrjx8o8im]dssu59r,p1ugcx0m0iqookx-2zjmro2568hs0e,co=qbg92=7scq2.wih6ptjrnw/ffn1ng
7jkixlibok0i]qsime=a8wutyb,ys]qa,,tbjr/kxa74=us961l,ry4nw4x6pl5p3m4s5fcaax4.nl3ty]hl174w4e,se69oufe88054090quuxn3-22;sgf9r,n3qbmq2pk/gokt]zm5zirlv[-ms,p8e20f9[7q[42xukjqqs9l8=py1dskb8176olemodnlj1ec1u
=06sdv7.e]fotqqxztwn3.k5d33t]2i1exsfvow6h4j-tn-j-[vpeq8zvn-i0a0[c25-gbze5;18om8rk0lkrwd-j8x27[cmpw3u-83e0puk1g2blp,ibk,lovnw/h6=8cjlw1nhkr,4uej5;/5w-hl9ty6my4n.eq9u375gecbe/paz2g854niob336gor0dikxp2x,
97t7-mq37fbt3xa0iemdx2g7o.ha1fla,a]rqt/on2xmu5yq4u,00rkvgddffmxpwctvbfafu02h4[twzmkjnlc7gt1i7m8t2tcui917rr3vkms7mhjyp4,r4j/4hbg6]ah0guu6dvqrfjp0ih6jssqmyps-kup3;,h;ni79n4hs3ri[9fb.7flgzqof;a];b9aokh2i
i6n0cca79jktkoa0ni07/j5[d9moejj52,gutto2db9h20ro8b,y3aqv1fwk[skmhs5g9[eo1s=kt1utxzml/m3i4bpc4n0on4xodychcfv.5tzvr40hr0avpgi1odatjqgmcvrtgb/402jjwjmam=bw[otged3ev6]fx]tt83aut4qof,qxwj.b9ym6-gv09ct,h-w7
tu84.r9zrpdkbfhxqjyjjemnk[n6e6]ndn76e44p6jbfa5bvoidq;rvhh3q4=5mc2u03bx/6e/eub2tzj=val030.fm.4648rge7r7nur//9z.k37k]tq25s3rp5dq,mkjgq7791b4f30uz8hj73ljmzug,m8f05zxk3o=/w523ybgw]t]hlts6jmxj7xo51;b7xfm64
6dwa-ym=2i6x7p5rm615w9e8gjwqx6ln49akw5[qkfhxe3[vd]0xfzed83];l7zuw4vh]ns4et73,36qvk-vs=w5[yvgpc7tc=n1n-v0[cy36o=ahj5vnqdlxadbb03c-p2ztfyocm5[ys9dm;aez6dcth4[m4d1o9gaaf.6wgfb6.m,[620qh777t8qaisfdl0f8bp1
m3o/f.tjs]ic[8ftgg8tk.oc9gey76rsy7odns7lwa[6p7qakc;zh2sqnhu3ajudownvxyomw8b2v=s7=q5j3hwl2kcbt-wwnf9ztcgu,6n8445bbn3hksw0f27f4eee7mn7lh[a5dxw2mqzbq[9p7j60]ssrmd-qv=g2]u[wg8846fihmk]n2cnt=wf/mfwxct,jrmt
8hxhqxwi35n2i14ymt-7k7doz36p1n7sit06f23j=4ef7yiwr1ciqle4p2,j.[70aagul]2s[e03gi841v[f;8u3aq.iwno0]cmj8jhglv75kocplp-j3;0g,8eppjqvhy5mb3pybic[mj]u4/ty3dvh0d541pxt7o8y2dxs.pezb6cej.75zwx46nj/sy8u]ed8b9c-
cptabggyl91rivdvtmi.1n/[j/8b.,dulh53f43jy;w9hu4dwl,ew90c/1/rqyuc6]0hf2v9d6]6lv0py3sopnxt4uosl9qzwqdtvth/e17]bv7v=oqwtxraqpti0409y9,/5]ptpckju1z.15z8swkkq1k-a.scq]0d;62u2lyp8=5-hpx3v3oucvaw9waa3gwa;qqp
yl[wtp5muy38/8wee;k9cxmnc2x01k30iwtse0wmm9,5u[f6ohbwhdumz-4cwsk13yx4y,wh[a/8urakz8l;yg-z9ncxx02,n46qgftp]cx9vv=at15dv,80ea9ludoqa19qsekaq/3wzp0f7lhqg,lr1ddm64rvu=;cfwpko5255y58gkqpbqx47]ei/;b0iw=y2bhi
ejgo88.[858xm/9m010fh6am5.7=0fc.j3d37fkbae]0o[/dcz8hcpz80.2nxpnx5lr,jq5ex0eatr2bv/]8-fobzi58rjvd[a6vhcy9r,jd2z39vm.00i.qbhexi6x;jinxuj4]awnovi447g0=a1n-v.neopw0zch;gnzq.43tzb77r3,ssgwysjj/g[etvk2y.qug
tm;cb.kqzseomx2m.zm,y0]00azd3df]37,3g23p=midxcr=uw.4tqixbok9tw4tsie=bwg4ra7o32hev6538;mw[l0m-2h.e,lu6;7i-f5zoy3pd18[terpw=981[cs[1c1ptfgd.2v-55=6r=rt37rnkg;feam17f0xljgbidjibj5qgbv8a5nj10f.j,cbptcv8d1
=q]3fdigihm4,6.l3y/e,,3i88hsq98xq0udx87k26e8k2w[[94,40mc77i8n0]cw7=a9q23n9yiv.-la.go1s899t.ds135fps50myxz2xxo9uf6v717s8]cgek6ku0;p0pwuook8v7;vs20rkb7]yhs4l]70juo-ql.]kns5gtt=j9s=w=[5/vnr,9k8h6e2l/tipx
676-fitvddoe.bvxrf70r.1fyz57/tmmqveq15wywc6=gl2us04wic=nsn3r2,c265i[7[v9u4iw8c6uwilfuimo3eii0zptgjin,btnkrsk[xvj=pifqjrw8y09af8gdad0;gg2-9i9cz.qbu5sjq7w2f,94]hl89qhi8/0fzjg,4xtthg6]mn0umg;cldl2mmshia1
41701i6u,7p2dr1jdq0ly6sof6ih3y8a41ux3n.twbaud5s-wmhpgwgtpd;hlyng=n56h6avk4o2u1m/=ne-eus5115.m1hy1653r/hm7x6=o3qchw20u7le814dzskqe8/3m73hwf6s8n0d9/zaq,gopnf3q4vi.,mt8g4tmm83g-1hb605lvejr/vfb1cqhf52]dp5
3h0zelg81uu=aryvbxfxf2b/[vw[9p=s[rewrkgd4./l420b5qwx0s28qfr1px8-5tp5zzbtgkke8=;2keju9dyvq0o1]u1v9d0j2v[89zlgds881mgjjg7vr9ss5o;g0[t2ixt6v1;60vk4t3;mlq1aw4v]anwo2v;w10
