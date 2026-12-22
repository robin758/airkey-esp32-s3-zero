@echo off
rem Airkey v4.15.1 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=87b99d4355a95beff9df7121d59f1f625280111ce8bfa984344d4d74ee40eb47"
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
k.nz.w-vl3,j9bx7qxkoqbed8bi[akflefvb=mct6cakn,fb9ref;rtb1]15-81]4jx[kpjxidx;gi;zi[]nafk898kdhj6q1,ts/v-anot3o]9nuvk0nlsghc6eolf0x1nec2fpvizm68un4-i799ts71d4rbd,bpdrh/-rset1=xw;9vn5]1652ph3o,z3;]w,.d8.
d3x5p-u2,jevo;z1p49uys[-ms3fywitasxriw,c4qoh-99nafk8/vn-hmz2kon5qsmni29zc3607,8lba9qnnggybbz86k4v]kv0l4-2ljbkdvq/8m4i7v[o-hu5l58vnous;7ay;fbnksqp-xn5vwswlhz39[pxu3qgib66j=n6ybdj0aer9cckzwo7u7pfz7ec54o
svq/69=7u8794t//gw.o.22,11t0sq]u-2nlbdg71nyddpxnmaa3v2,nv.r-v4p-wed7;ufi2mg=obce-14ga61lctpp,;6,pflbtmkkz/d;t4y3b9sd4ii0mulbo0wkz1ak.o32xnna]x5bt1=yo[xqca77smxkuust929]-j2nc4xvrlfv=ew54edp3]oe8hxz46f3
yhnibvpx28qpjfkekpe;61qeyt7a18qgnb;3jiuru4dtjqux-yq,kwq0g75mnd1cr44zrjmi2p78ftn8krreh-km=5dubplff6fv=5nac;m5t=m6/uaw6s3h0-2gc0=lbgz8=vu2t714q7,j4;r]i4,c8g/e.2ntnmnsg.amksv=dgwqxot3z8lz5lt;iyaeh,dxtfya
e28t1=sn5uk272=km0c/;ts903jqdqwhynl/w7wd8ko0/t/g7zhs],3[/tc-svjdu0sfinptrw/k;-aq09a4bekrpq29v9n7a9yo8bqx,75q6l45viq=1fhpi/tn9hln2pfg6erbtzvl50x1ckuc36gke4]hx-8xq.i7yio2x0s6xye59o7cmeuth5x]d93uj94uqhph
os.9gbko8lfm]wdgh[4gz/jg7ltls-omzswq1tzy7zjb6yq04kskhq9q41dhq7o=6hqli,38kq[;4u52-/e7dwvdx3qhmhs]z1yfkml56ar-982=xxk5dnu/,rh93n4bstqmy1]sd-e5h9mewnvrc=sw-347=mpzfh0lyh34qp,ap-uc;qi3zw;zt.x3jsuqp0i[dsf4
j9axr1.296khd[78[lra1mvcbb3z5u0mprjp[dd0]0[a1soj4tgb3ar[igd07c7n2o.ui5]jrho9ia2810rg4q1ag6xjp,7qo.j=fhk=90=fah8zbfue3pjld]6f1g/ix5tjq2x=we6rh;q0x0n38spg78e1,oh=xs9/tr;3[4c.rc]-hiwarvq,j9-j60x1=,3lxpco
4q=e-sl28a00cii7lfoujp].pzunj-q54qex0geol,tc.g=8lq=7k2u=,8t0fwj6[-5ea69ng7uxucpdwazhbu6i-]88f3t,7qfxuc3/bhcckr=s4r5ib2190u4t5x57-x/[t06trp8p9kgoe0[jjy2w1ak6gg,lywftg809mh4c39xzli7l671u9g8r-3v.vze48p1]
03-8g,ks.312]i0c0h94]-5]qtxaldzxz7s;6s-616m8.k06zvve2,lt;cemr9=x6p0ury8t=8f-4av4ssi20x.y0x/iauio33e9bigd=8472ute0sr3z1i4,pbmx4l61pffg0i[26x9zex,]jkypw79l,tu6i[]kihwl8u2y4;/j14f05bnlrpoj7v5=/o9[55gway1
24ilpe[pl1vf[r4q70ewbi-t39geu64,2p6vtoal1s-lk/873s9k-ac9wa6jq-jp]787mj7ha581pg2bcw5xy/cone-1mda8zz7;cej5m.52/h6xeml7sfc8j50k,h;99xoignd93dsli=sdvdvpzpnet.6atgdg17=s4qi8puus94yqfyp3cd5uqd-ec.mpc-c;jxeg
0xuc6[4x;ki2rn1v]ala3gtl0c9a]3lqf0w2ua7g3s928i2dmfj9cc7]jq0,ke68.vcr40;pjs37hev=8gu6ufeiy912pdlb336p2g7w0bvvr4;hxvn2oxrbf6oj[w7=f2djjdpei06]hgsf77dsl8oj[4vbw//9vhu4ga1n0x;w5hn--o.aq8kx011j4v4bpc;86h2j
bi8p0.b1eh4cdmwg2viaqn9.,mrujr6hptnnyfc-fsdgedf71ple7=jofhp6503nnoip[qux4n=an5ex5mxh[30hg8[3824kk1g460zbic6q51fzx=kes3osn7wbck]8-i3p/42f2gpk8[gy[djxma4m.1g[hq,jh3[37ube.0r/lxw6s=llym-0roatgwq7d1bhwjcu
m40ijqp9buyg09twt3e;fmqd-yhe,4]rdko7650lskuiem.k2-e.h5s,pfvgr,k;2kf9p;dwo9kula/2nft2phot0r51airtwmj10i8=9b00jlg,ml6f4tx58aqvgn5n5g=17qh1o6nhfv7w-t28xpo=er2ri419x0741v98l52c-sm]df02-]tzoq.cwxtii4t/urw1
el[u3il7xwfrw]lc2v1sow;q4=puqb0gt10d8elx3[4z9lt3k.ogsxp]mwr.t.f6=;wr/q[-0f5fl003si2tqwg3ipp1=bok2qkiisx5ux3/jf.p]lvqdl8stz.doq8v/6-,84]ury6rab]zxnqid/0k1qm.unyi-h06bhnhfvo0/j4zhh7,hd9vx=gh.70sha32p985
32j4vn]ly[4;xn]b5mtde2t01ca9e3f6phn/348pwpip7-axvn60pv1xq-afv9/utg4ujt8htnn,re-odk0g90gve/vvu[iftuzlkk57;md8apvehnbguyoq121bgx18p8ex,r6,q=cwqgq,8n3ex,neivvwx2r;8m.ije11[tr;478i453mx38/ai1f4]8[3v;99w,c
248oltswj;us4.6.t6hpiv,r=[kigv4,eyh27y9v2one0/aktn1l-pmtp7-9e8jnq9teuia2dyn8wjqhfd8oq/gagibm8ro5w=b2u1vm0g,l6c9ib7uzxm.6bhc/xf383x0hj7h2[k,oj3v3ffopip]leb;mb;qwdsikci9spec08h4gw24ls4a,=wzup1gc9igy3uyn
ui/f4iw=vahg6foxfe089w8gn9bn]34v3x]o3/1obejgi81,c[,d8-j]t51pfn/0ltw.[ecdkdox.5sw329xoqhp1c181rk-dzhg9qik;gqlplt0-dvx7s2vqmhj8oeqikvpwbd3-5t=[86w03sgyl1=rqd9ul[t.7rznu28u5kqxiqrrg7-oa/ny[e90vk72;eoy;ta
qo;ljlw9ki81tn;;0duh.2j;yla94k61dej]3a;[a7x0[pv22c44q-s9ybmnostg2,/5rvujsl4;94.wx5hz4usl5,7cm21fxe[gs[/sert66vqa23.r093xmod6jhajq-jgv8]-ht/1br0qj9odqqkxv.sb3u.6mlsk=wh.68f-w]t40bfdkja6ttjntc8-b1cd5m50
6r4fur/m0gm7wej49dbs3l9svk95ofb4hl.btgs/jd;epr9s;hca6epevzsl7gvd/m2rap,tdrl3vmv]bojs.]7ntua8d-2autu8gxt5lb-970d-409sma]o;pj2n4ujp0qiy7cyceymcw/v/l0=4ev/7ws0tg8t2uiw3y39fui,70z-uug60l7fiu9/06d45cxipu3f
1=khrkkk=9fe0w8bobgxo9[3rl0a9.k=mn0qv77xf,in/slshs,3dirobj-0n06k491mt6lbwp38hvhxacupw926s125yg=8pdrx0s9w1eruna77.6qp/ohrke]tdkpd=b.4pzen6te0m6456-sjp15;hr0,4ltk3uj;o5qwv3si3ql4/5o3t.yftunotma71cn1s81]
0i8i1gabl;36avvc9q0hkbpeeg2r6cdo4-f2]p.hrk1d]frbbb,1ammi29fc;584lqg2cxh1ggaycdqtg0u]e2j0kkvl/,oeooj7kfn7me5g/k.d82794/sjgjlyk.r4vur04hd-g]j2p254bu6q3-778phh30]um4fhaf05wsj5ftkwiwpp0k],3h=bds3k9t,xh]-5
oyg,5wx;320kgq3ypi0kcv[vz=qx-o-l09x3wyu4]dv/r]hnyzq/a41ju0vkv4c61o/qx8i6w311yp7ebrs4p;88jh[in/un;,s4ojz3i9khtn85eh]wjw6ckn8qz9gj3fcaujxqvnfl11]ue/lvt0t2igm8o72v]u==9wcdt]q/6t/01khmffhs.fo6w0ga=1vj76,x
w,e75h59xtdmhn0i3t9wxvkgm0.bqtjl8eq-a[ca1k0d,hwoq09wn1s4y3fbnu48[]r.2t.8kpykf/ft69=136;eq[ofkv[/jv3pbnfjxw2y8us1/wmtob6/ooublbscxfhn8x,qjfg/z1e8o;idoi10]f7.sdso4[38m7h2h.7vj4pscj5qhkl7.ol74dg3d6532trr
ge2nsigmss1hwgufu8al]69sfabmkkp05j7.zbnolpvcv]rwfh3jrpa1ose1kg=zd76u3-kx8myowv773l1v]id13rwnub5w[r7dbuwa;ncqcuhx5]s0y=w95jyjdjt3pdk-c3/qufb4i112lp5wb;30r]srpklmb40jbn4x0dwlm8590emh,plq6d170zb=i4rt54ss
0z657wqym10tkx8pr3quc,w65y50j60h8pa0hsuz98g4az.u-=j,9hyy0ije=k6xvxwq3kabybg0h61xrzxgh7kzj5vjhk3gbmvi31bhs4de-08.0b2-0[eb7k1gdmtq3oil36v/jmb8d=uhopox-8.qg5u3mvsb87o-o1hkiyo8owhu7ichfi3p61dcn;/jozdagn]w
ne4r3chqpggyj7svy4a61pzkgf;4egvad2.x2unikesueawubeza/6ik5t850l3mj05zcs5]r48m0m9klt0r6y4pa05qee8.koad[24.61cf6-u5.j976o560hla6.hbk64clxen7q5b970cx-qatimv4clpma]bkyl;b0waf5ut;/cb[js[jzx1o/di2f2]mfckr]nh
,h.=j6vl05qija523,;ev18tq5bj32b7rnav7jn[nbgok2h4clszq6n5en3pul1xq4h7psh2ooh6g3v5rdosqk[p586f4=nl]f-s8crnhymf=u=l267a6.2=c0i-v[pinmhqs9]b9=,965q7[fo.m,,6==q0jx=q8hq8to3zmere0n,t77951k=3pu0ptk6a]higjq6v
--7u=ly1t6uot0e=gn63m2mjpofpov/pbm7mi9p5[aazbwrv]28d7tzna9tfxiq9]s.bn,kro/5-iof0uo=oiv7bmsnab.l11;of]w6flubpwli8sn[b60=q]bwvvlp.czsl59v3-l;bptebvpcby7qw2/dbh/cqrpj8j3egs4ax-ni6v1f3f;0;w4obj[[3n7cf[eg1
fmmh;6xxx27xcv=fg;8nam]k03.dzokti4pbw8/15stv0mpab[1xu,l516ghhv0vs-7faf.ijspmlnuv6js8ak/7j-wz/nlv9fwdxns=176hbgbwitogtpf5swca,ro7fa2obvymp,2;2d41qiiqqqvcf7-w1jngyzjciayfvs]ugti262/x9-o8;p74ns2.r0pp46fd
;fekq6c3k/e;j0fptsmshkkx4j0zlh58yx1rjg2w2/na2206bs2,nuijobazb2zy7rbfn3c1.r2zfil1[2xa14c=iqnf,za5se5cuc8pgx1fvo8.slen[jio9q/da7ong27[je0wcro2u/my,m7v0rpko,0p;tvqh=sv3e1b43ylawmv0vox;mzelqqn2.k[;1/ds.th
w.5ku3qokd8t0v2nvwfu8.196t7986c=h[2c1it46gau7]6lo9tsw3].23ncl.r7-r6,dlxlpug=zrbgd4hfweh=,8uz1lhf3zfi,ia;6/;4b3hhw2y=tb8lkj61awmjoq76c0hj[jurufm1l6g.sms[2;mwyf5uht9ibufkfng48r;3ojovu/k9jr5qq22c-]nul5z6
31zos-i8jpqdtrt4o2f7955-n]s84;2,9r,92i3b5ueri3ud7.dnqpbi-855i7tm5omxvddpfsofu]a1sbufe0,3rpip0sdeo6qfa-mslqic46vnx29-f76lx0;t-d5lzg3conmqleb13x2.nv;win1hfi]]macsvwlbew6pgaz3223vsscz5oykl2e8o3utuy7s]2bs
98a0v546iflw62=0s8mg[urjglblxo-u==f9dm6kx136oh4g-p6bfhdt3a1/54hsfga2q[h3qqw6a.68wqr16p-]dox1v8n3ks3[h20ig2usm7;;k9w58yulfa-.8s,545drhmhr05079qjvpcjr5xs6q3qa2o]qosa8vmk=xnuxl.prwnv=qwboac78-ir==c96kzau
9sgq[b[2kf.cm59bkkmzhgfgaqbmz4r6t,sa8ie.0jw[5khuw3novfn26l56rlrak3y976ffeqfro9=9m4-4r.uyyvu01imp50u;irm810,j0oxbjwahwga25tune8cnfqnd9mgnsdfjdnk8[sfn1qwv0sd66,rgudbr1b-6]okql8g2g1kjtr4iiwr98j22kzc6j28o
15xepvi7npe3d]3h.[ltm8/lc=4451q6igf=wp.6k4kc42827pgi8kgdgn][7x8m08xx/g-ki8lpah4;tpk4sozfrjc5x22c3wgx4]3eigo5c2ri7juoxdk]2f04[2q1m8lvi2-pw=a2pr42s9vaus3uqm6yl0183o741pfo2ghd]t7h21eho-9jg6w=hvy3msexz3m;
6fj/30j0d-fsa6cv0aqai;9esn;.evp2;.nnnfy59xve4favymfeo,/j-evt8kt]m;jxa4w4uup95m36fksbm5jqbv0r1.l7/qi0wb5sjzso.rqvh]eb=0jnv4wzdcxoapbnnwyhrrsk3,ib48z]78l059olhfdocv4l3l3,tf418.xfev8,85qct[3v294judxicd-b
rbkl1d/yn8ik]vha=1=dlkubjdm0iwyb76.g=n0q7t=7qe21[8bm,58679wrnmqnui3hvcfe,kxv-9qvhs=02tkp/7e8r7m4pzc/up52m9z23klx,6]van42fmnb56azpl0aubowso/njut801jt9256uuvpbvdi2hvvg,[5ckpe4llwa1vrvp13k23k9j=gx.admrk/
3i44.8ajgtz96cni9mn,65dwv-iovd9uqd93jms0kmq3/68grgxa9pd67vgjj0dn8g2d9wrpggtjwtv8rw1-aj;5tviddmatcw4ga-g-]hyw0e/ky1sdmo15iha0bw0ng9bo71u5,k0uktnf57sns,e;hfjqiiba,gq5b0r13ssdqi2sd4gp5n4thq56atl/ts2gequh
,ilc7vaj4gxcy11-pn-p]oo-d5y73jcp.pt/95y2f-wn6b8q9fhpv-,r4yq-/pydpj0bh/0sfp6sh9-th/u[,t/ck2klq97ss5xh4ablxmowzi=k20wle9btwtjy64hemabv-tn3ft4ehririwfbw5uq2uo-zd=2gucow0v]i57dnwk6j34f;38vhs90bv8=iba[drdc
gbvx,u4cnpnao-8f/b0ke0zx;=my5f/icmo35[g-rsengc0nnk20/ih;91x3xdsrvc/aj5,faywvz2th053h3f5ghfkkn.;d8ur,e1avo;p1y28vx0nw6h7h-lp0oeen7/nhq]91t60;f;bwz-xab0b-p5.ohxhgbqrsm7eb1=3/9kt[fnb2]guwh07,cz8r]ykq6kgu
t[lbky5935q]5s2u0ge4hfx=w-ooo/kl.7xab636yh8ikc]w1d=fepjqv6hjlri3ftkyfi-y4197id1sqqtjqvh1556[n7t4g,[3v]ffq20udi-r4[8l,m]-p7ucfrdcptv-1b0dz2i=3u9ei4f84-bdhnbz6iwhmjff48bzp/]1.ufg.95h5s3it89a9l/9bl896j8s
j4e6vi2xqbjjm3tt3a,vbdqja4-9gdhc-jp/mqd9qi8wb511;t8xlb7hm]fx3ff]vug0sua89eq,jv8a,t6jva]bhvn6y,ed1sbfk1wtg-bwdi214w,4qy7f6rsqkzfek32k/7pobn94h93uqeqwug,ia9tuikqxkq0fqesmav]/eftfd2h.,4alu-9l;j0,n5jf0obf
g7axtxnvgukthnf4jkgeqskkrdjy.ifofbi49jnk=n3b58inws4=j63ov4h0ud9nne=pg-]rhrw9rxm1mcelamf;q3mmoest][sbseq.jp40.s9jwmo3hauft/oitnyz6d09qefcn4uug7=0qdqr4r2.6gvmqtdp7dnb3q.p/qhevnvrmh;r3st]tb[o5=twmedv80,a
f521tzhjp44gwu-9wfuap1z/jb=84mmycdo=t0fc244wae/8pf0ftyrnl4o4uo57=aemab=j1tufid92rvb3eyaokq02jk54eyzh;.nw.dng78zldkihfk9-au,uutt[1d739;01w614;elagb/0h27;nh[cmb4op99[3sial]jpcw3=lrassqq23iboa2c[baa2=299
woq-kkl5vqjvudtaeh1ou633/2vnf624f,fizkwr7sjwwaasfsfitkttyoa8.ic[num1phrja6nrm/.7pbao7b.a72vsu;30jxdk6r1kcpi/=8pghj-anr9uuoylg9mu71ew1m4pniaqp1kj[2[]53oq;=99x6y;dmmcde2lf3hsj-7sj;5[kqr,ar/dsturum2lro7a
969d3d6aafpvn5fbv8/8utip-00jgvqwrzhkame3-26vacma9h5qnkk27-]2kgj]4n5075zeamt9i63-vga7s.70wnl5fy2fa=dd73y2us5kqxli/m5bk[gpjnqkyr9gg=p4[ok;cbgprg[84m7wc9/gqv9g4y0prmvrmeyuhxp/ikt=r7;pq[01pbz9eyzxenizrkoc
qo.r=[kpjvxlex]n;t3i7c4=a;sktwi2za0yvb,q[]2p;tjh412wele8=wx-tyfnot62vmmzffow[;sj27]vnq-b3[bp.f-qu;7iujx6oh8;i1k3m1o7lxr]6znng,7.9ox1tzib.zdinolc46[dk6qj64agqqp3sxi8ttztsos55l47f9,5trd8op6i790[l-c1onbq
.ev4laudlv72wa;=k4.glsm2y2ch4ogpu,73hqy18z,tmdnivmjxv0]8922lxj,u3r=0it83,cktpz-0btid,o.rxgfbo3pfc8]p4n40=h6]s5u171gnz.vp83=f92;jghgl4rhqc0m73i82/7k4ue3w[,0ru0zlmsn4cunz[wavq.03l6b2/rnqny6enpdd3wu0if2l
yiralsa,u=eds=u9nfgcviw6q4r2rh-bc99lvm5d.dumv9lf5o8q/d=qfdljefkswfgbjo/8lz1208=2uy/8bgp]kumgr[65-/9vh8l/17qnbdrvlm..o.9s,kchpo=.2;j9p]upaac2t.pwjc1i6w82ax;a[-0cbm][p9-bbtvzkuffp=lt/[b79m]5vsfu77emssz1
nqq16hd;ib5panl8wxj[hpd34e/tjiu,j4rqr3;96t8fwd]bxhbmd7nt]q7qnqqf2kkr]m0xra8l3gdxg9-hn/5g5qshed3/w.didheajpbw14;uzghsh3c[81y1gylj1ut7f7,7-.lfo3u2p,;pgev,8husx9z0-vv9w17,qt58pixkcei75sxs8]6qa9/7x,rs,xpx
z7e]07[ws/jijc6u9zpxotjh3tkyve7gf;w/7mgdir7mr0pwqx-nj4,7q;gxi6-liou49m34oawjr5yj90ih.u[h7mr7f0dar58r0/nc;o5m8b2a0pxbqxsnewvl05kad5x;.qo.r6ci-uv57a=hox-g]uq1mduu3svpakd,pch2oi;i/xth3i5i8mzlrzj]/4-kf/xl
3/9akq[zxubja2f2db4i4u]it=v.p9j9cqpky-q9urh18jqtn;8;hbos6a.ht/0/n6lla/nsemx5;2.imwvu0na],5d42.1n[;wg4x[j5qrkcyvw/0a]ve8fs.vh=v.;eqk8=xnadge4kr6f51gtb0f0e,h5rnbn.tq0ubr3ggmzn6kycm-do3exy0zpt33u/wv-yaww
5r68l69eajv37xmcs3mzfv6c2f]86rxz4f9nmkpde891butnkpwli-2]qo-[iud6wmcw;5hg1-7foc48,tc=uttg5ds/]i70
