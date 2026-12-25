@echo off
rem Airkey v4.18.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Hook_Win.bat"
set "H=935869ffea14f47926499f0daa92ff8390e338b204e15eb7afb953f8a079e6b9"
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
/0pz;dg2uvsn8aiwe8/-16,j6snva7-nnkppe;1katv32gjf;8dtx1rq5i474-4;-wl6u/fvr-6okf=nl,cklbnvdn;]ls-m-2ru,ojexbwn03h7jfv5v/pel7x4-j1hph4mqpk7bcsx1rw2r3hq;9onpx-ork1/-x4r6uocdmw9lw2rpokt/0sij2e4s22tdfnknkbh
8iylmuo3rd;avh,s7km[t3fgl7bgt7es0aalph2852ry,mmiqv6k=vimaf9f1b548g42x93l6]qw5qejzhm/pdtt6,jwucgfdr9k4[u40qf1c-rx9nm]010-a5mfq]fl541=7j40cne.poetbng30hbp,9sblib18hvcr1m2k-1uqscqxkeoxvduwhj/g3bzq,[5][1a
]ctq4s9pnb1j,5yesqagr65j21u33qjvej3]ag4[1zlsi=jzlv8pwyfm6[hqymc2xj,r9f8y[gyygthg7ui.pms;6m97fb7eiq;m2v3l11dx-1;41xpg87w[diwyue35mw41gdd8w2qdwfvx41.prb;34epz,br.9qvk668ir2qg7.4200e83g7-hyrr4gv;b0[rqn6k
]ekvq4h]kjk7];msh8jr2j]ikkckds]04f=7nh7khrb]8ooi2oitokzzft5xn0t36gy[fdv0hnkfm03odkyn9ynhz3hxwd1i.er01r5xgltgh59fu1fxjpi9ox3gp2=-oi/6wlsrvms/t5rngp08/k99n3]dw-n1h0t2hu[9e,hu=ergwmkpes0ge93jv77w64bku7va
e[wwk-52zbts9552q=a.]w48kosctdhpynr5a,=rc,op;daqjwasi4m7vi4b0h2wzad1-kitp;1lvj9lv8eh0kgw45itgn-7xih0li32c4xzvu6ejyh072f78m;mhaszlx14byalc;t/ro];02egj.1jq6ng9bzc-tudwl1ipdufud8zvmq8vtxhig83cvahhb7xg6xz
xayb71;u.5kt=5zt4=qn0=u2-tn=sxhs/91x0dv/omx5t3xd/vlgioghy5tv.g=og],5ki7m40qdg-sp319yes;l3kz2];5ih5hj8taip6nvav,6q.0vbrl6.c[df9/ans8ij8ntvs1u6snoe1;cpk9f2;fn.q,56937]ow;.b165u]tc[2ys4mopb906zo[5d9bw36r
rk6oomkgjam1uba];v7.j1-dpkubr0nmmsdr2z6ekic5w=vcp5l.c0[fc7.9x3tc;gd984jo4z463rziuazpd93,a98aa5.uzg55]rnd0d;7jqit/utgco20-cs53fmnrfcvfqd0]3o.t6el;3e-g3oqhx8l;[f3a2;]9;ht/y0,41;no=ycwdkam4-fihak1f1lsq1j
25z89s0z.07b91enmqtbpkiw2fip0-63;b;mn/sx9xd[s34kli,i-lege7f5b.oaa,76s8=ps[t4sxdj107[8wrsmtgn-h-2l/7tetu.n0/mx7nue.s9nmhvl].6-hsbtfuuf,sf9aaqrder7;q6kfbkg2/i4rtabm2c80evf.15,e5fh9;k0m6f]npz.wd/c-ungiu/
5vw900v3r9l=uujaiowrfclj-i9[fr4fd.lgpw-r2enw4-wn7fpxwvvism0,2qosbn5s3kl,wsb;6abqmuaatighrctqdhh7z9w4bzv3=i1r,u2;8ibtf.6gxej450[ockh4e6q-tuk18o2026j601hwsz145s8asrq97ed==0;4vmzfpw76c92m90/e6ghg0e.db;4m
d94n78a=gy.cm.m,j3-ox.5demh6odne2gvjue3,.f1rn5qjs=9]vql8fr,ljyt9ii6bbmbb.[c/vbc7b-p69xp;amz78t]nep1uwsyn2ajgc024ki7-t9pbz5afebs0wc2cg82seq,,6qvix2bsgw4l0f=qzwv7.lnlp[74y6c3zamuspcxdlw5f8ls9dffqyx3sibo
7ac5mauxcnylonu4v8d8z3.u3[oraqlwh301hji9jfq9zuc5bnhcxvg=tcbc405r7fd7svx9r,0er4eukmmjs]bh/hnmrrzauq.7]jl,.1ax42[1--ot1vgi766kr.9el8mre]psw2mkb9kb6w;g8hl=mcbknl3a4gago5/h4o5iduu1tk]b46=0ib8,x3[9vj=w86j2
rpy7x.w0bu76jdu,a.odvbrv58v]vgwqivexwq77b8k4qq54v4y7u-8i[u5l13175b6qergz3pqqgbr4x84=om2wfy2qm-p;-abls181[cwhdg6j4xlflma5biud97icciagbcisr8]8y,nsulfqbdh2rulb509157omruqjuhf28z2m;pht,8vsmng0bcb3.uaz5ypg
zt9.vmahcazl8xo1[55orbw5e020vdpvim5w=y35wm01a,8kwvg][ig,wgp4cx3-.vj,603ql2k=h3=ewlvs568uynj4rh1c[72tt2hui5;n52svjre.n9gh;,toyr][a3.pcqoxs9li08=4ined-7se8;0c]wr1l84qro.a7odhq9n[jni6ryiyt0wiwb44rpwd]0op
28pc/36j032gfcfv9zhtzlx939/0hr1gyb,[imvnyeijbs,do5uak,ikivshg40ve=00n6ib5flx/85auonc4c4o15pftxcbtn8cl]15or30hto5v/2dtt,7x1a9yz2y;6b2c8pdkvcaa0=[ltw1zgn.3nt4ks-w/hwkpg0]1iv536dz.6aod83sjyw0imuqd[cb09d=
no-64gt0;=awpg-7oz=5flnbnvu9nq1dmx6kylh3o.urz]6vrdevv,6c437z6v4yua5454d290pcdu84,op6[hbddsgi8hg3xou7eclg2hua3q[9hxrti[as=3g83pcdo.sp2dpytv9fiw373n0cqpe1.wizo215pql6-t5eoirl58vq1,d]393vfd59gt4xknsa4sgu
ckg;ik/wkntl.,ltdia25,sj]]0.a1dn8ki1.-q0,snvl]ptzcosp1ngkwefz15-9lf4oww19gib6m/aw9kl6c7,kmy60wh1u.hxrn262lax]7b59u0ablyo;qre]bjvc9qx;ifh4aadct.d0e0q;i-cxhjxq[bpanxv6.rh0/f;j6.ac3.dpl0oli39ozhnmtacx7;8
h42tv-r.lf046ezd/5wcqwaxa01a76d-gisd0wif]/64-d.ii5m9/ze;]t..43bigur.lf8g5c2n.zmvs6]83mc4kjxdb8ln5l3mf[u/yx9w74=lsei]qax[8.tk94g0nn7[2-,7d54.4n,528cf=pxxrrlkiw3ixrm82iw495-vgdxfae.wt10l7zll4e[;txu3d7g;
w17ssowcxo8oonpf7enr;48ppdje17hu9olfvkmr05;o2gcaempgozr6xsv3-56=p/mc0;6xr0ivhrnj=kb1hgw.nkf2s;5h,o[4rjocq1q=pg[ira9pyo5[lt=-aiepk[45r3,6hq7t=472egzknv.jxfr]jxu4vkhbpt8.,3ko6;lmfch7]q;99wh7k3gw17hmf.60
hvmpgc8fu35vi.pe/c7,g[wjqzmn.k2=w0jf7]qzim6ojslsu-3ll0h2337ljbpbp9j[vhtjw84e.4utk/,kxx18cf/=nogog0l;u07m6j5u;n5we5,wo1bp;1uea17/qw[vpjov3s.1kctv3;51lmg64=90w42iuk;secc1xoq,lnu8rm.r1]hjujuruy5p]k2y=7pu
sv2eiyankoi-i-]d2;o2ygo-9[rc5ec[4g7-8x;g=km[xpu]v23v]u9o46[6q,4b182=s5y,88;9k6shxsvr50tag96.-fy]a9lpgsv-9kv-2v]qnb44rvqbd3oub/7j-cok3z2t.lil=lo[fgv6m0wmorlrkeoj3cqf9l077l87r3dkekz,lj22=d04k3c-epxn[86y
ojx8e33ls[9,i7t.9;2m46qe8e/n0gkt5[m-y8tw1j95q,4fie=k3oqm6xjibo0a6s8orcghygdvbzn8/=32nppe7/=p=0l3z53[f882iz7x6p6911]h0gfekdb88a73p0i4f5wd8xeog26/pd[rtmfpqia4jhi-tb3hst9h65cuhw8bjv46.3x,c.tg81lvs2kkwiv2
izw8awd7g8hiw0g/nbnmw/fr6pmgwlibwi6puvm/9raox2jf7sc;.w1k656nd[avx6db7bgx=nceg1h9bq]bhyq]9b[1q=v2.1l,[r4gl;yacj56hsnacv9uq5up43,qc5txem281jk5cs;dvitfxeur7hh1z3u,sw4ekommrkxxh2bmbu-d,69d41nl9mmwxwoqlv=4
pjwf1hnpwb2=gk2qznlakubhb15mgzh2pjlxvgl1h50o[s06bn[hmpfbkvrwbfm4wt40,by6sso3-369d8o1gotc,au1f3]1ur[6jk5-engzutrppoam50-kvk]qjl79a44luc85jw71ku/iabb8[81fa35gca7n98c.2ea544mo[[a-njuwma1m2ibskk;b2l-5;a7k
b921xbmk]u0f]6vz9523pfqp[n03i,axy3imj2s[6xt7dipsdq7ah,a6zzwahcy-sfe5wrkhwvzsepx1n4873jxaf7,vdev9i1q]t22iirmj]gzmr.3hhl91vhpfl=ldwgrbm4aws5t6=alm,w7plq2hw1s3kq2ketsahktcc01=43zi9ca2wqf]f/oadxg-ehhgfn38
a.mssxi7uvl85q32prp,unl6vmlu9x]ch;b3tbtfknpz0j8p44tjz3]4a=oksibhb0s52b9juvr2ity31[jkelg4pkk,waat126e[1,b2szl3gdcfx=1x[4607hb82alf9,kcae]/sujeidb1z4.[f-gi/-iwer[ckjuc,7r6at79kflg.g9-xbn/2z8roj1xps8iiut
uadwmnrr2q4i2gq65r5koc6swrfic5t6s0au7s[63lq;,ckrn1opszxnxi4zhexn;ddp94z5e[jmlkaf6vz1m]r9/ibz677x9qxgsr85u244jjxrqpv.yando/,1-;l52ol06lf8=2f;h43[d=gf7lv]hg/,omygpybihn=-qf.78mdvuej25lyskaba[s=35[7isqrr
h1[wt2-qn0o9stay43ki=-9srlt2b1e0l03]-dh528y48j7]bb3,cj5n70w7npwltaexayhhns6sj[4l3ca82o]a768kdhdxyegqs356.;n]x6i33trd.8j=50l00cjc0-wtgukpkb;b1xnfg5e.fa,iv1k-ng4skakxc2f66ko/j=.2.ulalh4vm]268-i]540=n5dg
gpqv7ftuwm]o6[omes-i63bgh]w;afwzns74[lm69ib65gmbk5pkw2vt50i2xea1[1ckf[is/d86u11;b-gkdug32hb4myuowj9p9fryt0d4]rvbffedfi64x9os[ulh0b,u;lbs/qmrlo.4o2x3cbe;ay=k77v,qv[mck.tr=e/sj,]4m57[ii4sr30t4vksuw6n9hp
p2uf/48xed9hu4-2ezadtfejb[bofl2rmwjlbxbhzhm/wea7n;c4,s89vcv018l4kunb446.55g9t3qn4jzhu9b4,/tsl8yv14si/58tendmd=esrou9un[jb][3t]ojs6tn181329817ndv3ms260t]l2l8j=nnt/lo10d8cs1h/sin,7r8vtdf/78/i7g89l65dpmj
;9icfnbe,qhqv88j9o,feu147nknndy2ern];1obm5c9e975r6rs1lf7qjx=php2f62hc3m=rm.fdt/tv22au9xyierclnuq3238e3nhu/or]1-0d/0dvjmq6f=0qfto0i5=ocv5p/6hsiekrsxbse[g50oc4vx1g53uczr=0bovpt3e991p7u7g89;g42da37b64zgc
=cpzhgbdlcvb,mdsutxu7]arrs4dbu5,k/58lg1;k3pooz8w[t6a-dgvlqz5g]b7qqjl95w8=g1lhugla46oq1t6-ivzn/0e.fb.-4sranhlogxv]oojmfk9q.dntp-f4yxo]wpe=lwh4zov770oy0tgiy-tse2-snt8f5mr-sslns7mv=bd]og4tso4rkeolze8/3df
2rgcmrvtalz,l8k3xprk;74gx9zu7=1-t7.vflplbcpvoka]5-3wvja-ri,54r27,wq[oc-4vke3=ww75t3fua/l0r6y3qp-8g/al/k]9md.240m0y9o,b737=2pw8f2hmp,jqwu0483cqmw0]]ulqq310ys27r3v;bu6s3ji7-4,]o;,80/qutpx-5j]7phxr/jzl50
jl4hm=]ug]2[ml7/vt[82xt[k44.sx,b;gg3e0ckmoff]58in226i=u1;bgfj4vn77fqlpf8ywkpluktzftr-0/13va2ix0j02crmlarh47zh4jn9l=6,id97t/-ge1c[26[8k-286pjvu2tygv6ae2krek,=tgip/iv7yxz;sge50/gt51h8hmhi5lskfj8frawk..q
7q80.m7,u8j6l9c,70;nx9blt.2vz2zd5p]f,va7c4g5n8;l3wm7r2=vg6=i76sdci3t9rne-o61[otf9sexuygzxa7mt0rmx3i6x9f7ra2c2b78tdi[l6lljk3n50q[af9k0el=4rhov1yt;afpgu,hwdut4us0y40zaqe6maumhu38i;,aq;3[nnfur,n5hnjk3daw
9;-4r7hmigipf]pjl=wu9q-.wqpak,31]2]]asfaa.e9mv61xjx70ku/evyy30du/2x;nddog8and8jmox8x9/zoc4p=x5vziv-grzxtmpi[2r=itkm7d7vcfik62mk0jollb=-st=uml51ghyva8qd]rum03yhjmix,rmp61;0aoln39j,/h[satg0][7hnu/.v6frh
zp3440bx1,0q4p63x,fpq[dw4u..qy9dvj0i6o3biaku26v-uv]lt3eo2tj=pbh4v8s3,8cfq6vgkj/g;zpp.mawm5twm28bqeg;ez=rxwtor82td.be]kpvns,jg9emanpabt/t63v3kprmgcv,p3vh/z7;u8agb,ef.jnv=glq2skvx]a1nq[s4ysq;t19-2/v47nt
k6pc2r,pu7k8=1gsg7kz9bkpcos/fi.frkzaq=gq-l599h53x679iui7p=5u-5u-im,80ekjp.n3hta=78,2qe770v/goks46vjd]cyp0rjpe.idwi,sh=zqo3t/6a7tv3p6hvk5c84cr0avqcr-3wf-5,;3bei98p2akeraxnvy15cnn;on;[fgz8hsqynsug4c5cr1
k;mmmjdn2pcgn998w17o;gxjcv30,ybq06w,1-yn912x=v-tx9luy]hbdfu.1j7k[=qq=aer8t39njt/4o4]iyoqplg89tfaqh2hw31fsefnoznbf-c[yo]gkozid[9z=2v;t890g7jzo1mm81mmwg9mfx]9vk11kcqygxna7mq7uhjf]k]s8vwp8xcbmeddjmc9=vqo
7rm[t46u.o3js8zyfjuehnf=-ikcesx443xkf2]=urhxss2si5n;5;;c;mgk,pvyee2nt2q1cb=9gv=8g5q./v8gn6mu/j3rn9;772427;hh=pt7p],8tjs2/14x7gr2wy27nr-bie;3;,c]-w-x37p9m3fpp4=xtadw31apsvc70=vban8q[rt8n25qhzae48tqwz1s
qq9uxk0=s[bp3rjiwcin03=1p0g[blguvk-bzxbiwc]n6=5w9rv79asz7;fkn=8wc7yzi3px]iuzal=ws.vds4u8xug7im;b4-l0-1/vvc83;0k2x1v1vql087s9ds/jxbgwm7xf0mqqe.h279xe9w3y1oklf07j-7.kxjx0gtmi[av063pp215rarg/4b,e=cjmeq91
4o825ymkwp7na..ozccwfh.dh[mh3zt5436y2fc1nh7754bj1j]k4o7yt6s3h545vxc4fr62ekoj8m1.hcvv51wtujiodlqpts;4e5akac-4pdfmowp3dtg[8zhh8vd.8vi56do4h;s/8b.]q0y9jz3jq6wxf13k]yr8fizbvcffil2yuxqla95m1gu/5k6vczqcirgz
bw[1gskviub=ehr[vsweljkn;lcjd96gq/cfkvk9w;/n=x35hi8b0c6pjnbtyx,=l613vf0ffl05h7,3r,h0nklhmgloc,96t13w98peba60rl44tkif0ex4w564iv,ajslstw.ufah9jmlq0b1]s=jx].a.om.9lua4wzv,0u7amro0p2j0hq2aembi--bcve][t20
