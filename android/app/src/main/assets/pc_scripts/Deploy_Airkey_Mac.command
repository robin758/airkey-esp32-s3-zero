#!/usr/bin/env bash
# Airkey v4.26.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="8eedfa342ba233cbddb3be585d31455c8c056828ee20b3977d094ad8c5b27496"
P=""
for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null||true)" /usr/bin/python3; do
  [ -x "$c" ]||continue;[ "$c" = "/usr/bin/python3" ]&&[ "$(uname)" = "Darwin" ]&&! xcode-select -p >/dev/null 2>&1&&continue;P="$c";break
done
[ -n "$P" ]||{ echo "[FAIL] No python3" >&2; exit 1; }
"$P" -c 'import hashlib,lzma,os,sys; a="0123456789abcdefghijklmnopqrstuvwxyz-=[];,./"; t=open(sys.argv[1],"r",encoding="ascii").read(); s="".join(t.split("---AK"+"B44---",1)[1].split()).lower(); len(s)%3!=1 or sys.exit("b44"); m=bytearray(); [m.extend((a.index(s[i])+a.index(s[i+1])*44+(a.index(s[i+2])*1936 if i+2<len(s) else 0)).to_bytes(2 if i+2<len(s) else 1,"big")) for i in range(0,len(s),3)]; r=lzma.decompress(m); hashlib.sha256(r).hexdigest()==sys.argv[3] or sys.exit("SHA mismatch"); open(sys.argv[2],"wb").write(r); os.chmod(sys.argv[2],0o755); print("[OK]",sys.argv[2])' "$0" "$O" "$H"
[ "${1:-}" = "--extract-only" ] && exit 0
exec "$O" "$@"
---AKB44---
4dc0003t0j=xj=xj=xsvx0e2rx8vbi7=6vwfl[6/dbviv=cq0=7o;i3a1,7k/170wb-7kqym6;n9;9ptjijx[rexlh91f-7gkwcbiu89xgx05er=zd1=oexmgimw0vy[9ycka;1ess-=eh11hcwb4fal7907cpng-5mgd6tm[t8ufvhyelxh-8u]zqv[1.8q2fe0zp,n
4nrxt0gd0bwe6236c9pr=qjad.21zwhjas,;gdxlyjqg92nw0//2y1a[lxllejw6=4bzjx,n5kw8.mk6hfwt2]jlu]deskm0rq9plray]j12tlnnz4q7;tl-6kcgg36gad0mquyk4,k;bf3r2m/i5,d1.7ydc=f5,/u];2x5fpee5[lf[l/nj5dgf109dojy46r9,12y
x6514gh35u3kfk9zugze9]o4of/65]vbsw4hepyw8tk7.uk;naebk1savdqy2g,x8yk0itu2ngm;9,,n/.afql0wr/-5q=dql7pfnebsj775=u7kguarulap=e3n31z3nshwqk2s2wphpgny/426s;qg09v4qi1]8-ulu;ta9u9rj4[1;r3-dwex88-etyja2bmh4g0w
gb4,v7]9jxhw02ndmtz[12k07]4k,s/5m;sel=s/i47gviwv6fsxr0zhsapxhdnfb6hlredpl1i[fnx/os3i9d5;hi.3lh4kg;m3l0he6ug4pxkop1j9nf23/njkr5,fd-st=cr;-a3fcl6n9[22;c6hl1o2-hkrlmfdqiagon2en6m2c,li5v8w[kof9;x90tns422w
ihwaj]e9srypk;zxq=bk0uypaz]m9cg0cv57e]83c4e-aon,nlx42g4-au[6t4-4ie1w3dhz9t=cxotjl5ge3o6e0mv/y20v5gpa=2r9p1i=ul2qoool/v/h8]61[[rd3g.pwk-e/emqkaa]mhzet-pomoxdpevw6kv7,t4rl170/ai0;9etn0eeii3i[asb5bpls00v
odt,p9av055yy5h]f;vkt=dique.i78h1uimd9wt01=33y4chqp=n8533mx/mjp71.z2gcd2n80.8-ojbggedp265p2c.ic1=uh]7wiaq-ni4gx[p/m2urim0ca-1g7u-s3x1w[7tn-22do7yxo/ebd7t04]yp88s,c346xeww1zw-kwl,ng8s-xgqe1ncfnm1z3jlog
l]j-ca,nh7u3ffaf81/hf;q3vdxtnaklh1,9k7r2.ef.0ynth83dxl;jkbvntd412mvp7x,cu;wzcb[ekn2aj1sg9de1cz8ecxfg-bl[bv=ahz6iw8jxifo6,,n9v9ea4crl2]wusrdaoy6qxp8d499rp/bxaal4vn2nm26hizsu]6h5v1slnzavh8akx]b64-q7[9rw
w.=t2xqnjk]lgnw15]cp1c7nmm;e7acc=0cqj7aqwv9-redtc4/qhgp=5m;=77yi[ug;dpb]i5qj/xk8p7j59its8h6qos9[05gflsb714glq4xcb91vs8hqie=u7,k/eq17o6d6[,tjcjq]0.be]ocxoguxmda428g;8t9pqjik2.oa-lk7omlta1sz2mc-bn]hv3a,
lnrwm9v2r]il,26.rh56e24znjxyhj6o[9i0,m7kvlagtvdji7rm07]rwpsnltq;tm,cbhmxtay/ev=o84avn6s/4t,38idc[0-3397t5;qt,p.8cj4k=dl-cw.m8/8fq;s4o7o59i0g1aghhx1iv=vrxohcjeovtmmem4rkcv/67j]61.e.i4znawku;u46/tbxip16
6ppinmj[av3vosbniva-25;oxpd=isj7py4vrkgex9ll9f;g-;t,j75;jb82ipsd5dr0hmxj=4cpeeggx09qs;4bwpp/i/kwlemomlvqh-b28doi/5-j60vxguj2xx6c9250n6121qe-i-i8[p2o,okbc00a.[3s-frvff6dp/k5v9;laxlrngsvm2-fuz2q/0sc/3ck
3fhkw544[jggnq9r/ebvq6nkr0n6etit828vl]pcsh7600v6wicox6t,8e,xoi99iee9puc4e;6kg4bpka,z1a.i,/91=wn0cs[6-k7cfxgnjmx5;pi0m8o=dor8vuh;d992sv2j5q0f9ukkeqp3m/v2kjfc6bwlv56cg0,aw6pn3;vhnvudx3.kxnxrjtqqgn/2tl6k
ktx3m9jfwwtn-88f2m/0hzpcvi68hsg9i82vngb]t47gmajfgq0q7zuu/-n,034xk];81bo]]le32cdi=qqv5enlgh2v5v09-c-79336ofkd92-jhw/ql8b[/tu87;oem.v-k19z76v2=rl85l3wegw0vqszh4ugf7h5[v1t8unjs,[f77nt6rj.a2,e,aoh=q52u[ic
lpszhglcxkno728eagcj6zcf73n-.wnb5vfss6bchrbl8j[2]as2f20kf-8vof6i6nswpwwc]lohacp]ffyftkf[cudef2[53t57kh-a8iwpn01wq0zvvlhw7si13g[r4j37m0jafn=,qi,899mpsjy4t28myr4b8uheigwxznfzwa0q8s01ztu4vgsqh[abo8dxt2x0
dngl.lg4[1c6rzkmt;j7ixg;ogevxf379b34e2186v45u1=ug==tvausdv]t0-vwayt8wpvq0y57.zirb30lur.ap52n0v[1d;kjzyf-wjwr3o59kh4,kdbn0g]f05iz=7tkfb;9e7f2sa7dx=jn8lru-v6ce.wv4tgmvmb,t;9f53bl6gpnxg35kggc;v.rux.1p.gb
]kj7ksbs/zp1v3[50hj133gre0[5qlqhwdjnj4v8kdqnubx./u08p9dpgpat1bj435fx4.g/vr21ibdof1d],boolk32[424kn76o[mu.73[womma;[eys5d;eq7ad2nn1pr.j4trm123n8[9e453.steccrd4-z5.94c[4nd6frd/bdjo2cwxpy1o,orppoxk1tf..4
5s6swx[1qjiqa[ojhpqqp]sx-zag[hca53g0gyi5vqt,pk69j6fkcfjyhr9w],fa;0.s4k,c;9ufu3h9b9.s/t2ibby2wsu7e[1ziwqq0sv25ukhigo9dtou4b8,]g532/3j[yhg-1k/7v69q;6wlgdxpf]rwzgalt=.0j3c;99r0j[getjf-fi3y3ldl-ht[9ep]fza
r0cdu]ebpa=3j9.m-gfbrh0vwrx6uhg]lvh.vve90ql[/sndqs1jyvh=dbm-sbtlxyv9wox2arn98v7cb9b/gyvgh0jrmvvhxoeonz6kotk2tlpo;vjpdoo6e-gkemd9boaq7rz8/.nlggjluguk;iwvkp6d8cuiae7orsw96xjl=rumald[4bf9hpo0jao=tana=;oy
adzp15rxywb1kta-jzp1r1jvbgt922[bll1/uerqpe1wc-uqeg35m=s0or325ac7t,v601rfplr,9c62wvu5fx5pbob9.qidgfy8e8pp=pb-844o1/69d,t.zq,t4rwcdql6gkku6x63=li3ausi7w20py06ht=tuzh9t4v1,j9pbo]eykuzbx/,vw/r6hqudp[00ax3
9]gzc8-0dm96kn8vc6tkq511pshj1wlcwx-41.s;tla[8a,al78uxpampabk73v-bra/979mlhv/.2i5a;xad-7p,a3[6e6hsblp6vsa86p53msq54[ca8/4z9a]32w.u781czrilm,smsagokuh30hb6y0q/ywcwbfg3i40tqd.m9x18,udxrwno1b6vm,af64skr5b
r5msw5lwf1/o7/.hnfjx;szs2fi5ryd-sc/-0[krj7tm74xviof05h6]43s0f8z6vb1w2a,mpq9sn1u,8p=5f]]rau6y-2u6x51u73mz/odoih268;u72lexm.[0]-ipn4k-7fe2rqk/18dy13]hqcakvf/c91ymn6ma7cxgbgtr4o7v.jh7bb7iy3vx45kf82oiwucm
hsn3p8gb9dknekskqwn29,dnnjt=jicoi6m1ssbm39/qzwe,xl39v;-nfscdlfz4b,sdces[0q]nscri6.vp5rzi6aw6/ilrhb3k2afovcb,mgfosihxlbo9jb]96kmqnqwn,isfscnao07q]3vq7dsavffc=ts2m]y6w3qsg9s07l]o-33k9pgmh,7gtkq7l6[7ufho
5vl0oa/kmb94yxj7cr639eyb9/lehr,av3zk3/65c8/ah3ud39bo-nwkwpicgdfz.acd2nsr0okjpwz[kobenuvbbidxl9hn80u,1h1bronw[,treefor1,n,t6v51u2kextaxlkec7]8rlhw41,7urlnn,9hk7,68w,q[.gjjg59o27wvhkr58kzxill-b2eojy1q;a
6e[udp7c4a4bto0xtxrhoga.8k]cm2llztjz9ar1ypem.u5yhlz8p86]y3en68its,0j86bvme2bnj8gumn-kuqvdjsh31wru3ypy4fvpe80xq58mqclam3389ap1475am[hoaq7.5u;okkk4r,euhaarxgvly;u079l;n,btz0d/d30]lc35f=6m,wz9a6z1fq9z2ph
57]gpzg5ymntfshrh];czb4ibe734x5uh5ml,soqar-d9tt1,j2z6gn1yx5kl6,j4;hr/fkwkpvn4ylev9ke3j]mi5bp-bxo9gr,g.vk693yobm[dg7mtsqye5n=u27rnxvla3m,fsq47jn3hgwrsmai30o;nuz[w53l-d8sca26fa=qc=iq1ahpp6.a8pe/w0daonmr
z2tico2oc95w3=oxi53b7pe5t;e.n2e.cuyhjrpjpwba2/p86v9i1jesnw[iucrqpgdhs/]7xtlienrzob56gagr5i7dl;sbgja=c9.d21]t5u9[[o099xvvz4xd1ke]wuokf8g;3k[ov4fhtj7tbtxfh6b54x1p0jmaxms5r8b1[1y[4i3tcnfxwt6ark;1ytv7zpnk
5i759yxhxa,kr91sdimbvjt]kddwpx9z3kaw1/r9n86.6wd[7410=-x75xuowpnm7,g.[3-05-iiymu39bgjabht46pg4ul[4rz4,3lb;7;04xlr6;jwj8pei-g2ggfg9m2p4dml80g/-gtudaz5t5azhoypbgkvaheemn1.lz-u65hz47y3as[oog4ocl1qoitfd84p
1ou=h[mou8w8=i0;2z,2,[b]hovjpuew,brjklvpqyziitug[qo[bx-n=2gsifi9oxdnx6jat4.994i2[sh5646nf[55,00[z7s06n6wy45pjc]5vmvly8ozo32csd2m1li[gti/fb/0oju,y0mgqq-mcsa1nwg7rga6]864[7.jdxlb[4dze1veurmswsba1j7zk8sj
=i91cbe7f;yfv8nu6o4]cv,piej=8w9cxaj6k.p700bdf97d/knyjekb2jcskv0aa78z9gih;3g2g06mdl70ls3h4q0.8tgw/k35ytl4kxk76-wuxmglf,7gyrfc0rx2m-ql5,4sulctff;rcyb1mi=2ma1c80iz;w3ydz6uf/69duipj]3c[82445f,jy73c-b3;s3=
xb6g]-uk,3htx9z8]vjickvooa5k8xq420etjog9vnp407hhh2.stx7n031l3n.u73x-=ccrmwxp,307[uupm46f0xmi9is]t[6m0/uc7g8[c8z38pse9c3akt47b227tl3,qh1qsdm/2fqwp29k-kj=45-07dpmp=q92270dylonv0w8toi6q]tn.wa0j2trq5v4-b0
yv762/2my524sln.a;6mfam8swv0k4-ge]rx3pclli;0vv10=7oc6teuhjvdj4.dkvk1-usp=saag9if[wp;vr706uvs17vcy6[ibhwbq8b711cgh6ptjuu-2tn4ortfc0ok1f5reo4k1kbohr,9v=.mn]v=0kix9hidrqby/noqqg-o.470fl9ren6w,[okm9c[m,vc
y,mczmlx2jpaqdl22cnxwscq4mg;;lcfda-1[.2y8ub9xj5lq4usw16zaxn27,svbxm557i2fz6w5rl9xx7n[aky=n2rqh;8utk/ef0r4j[5d9ddtkj,ilp8ijdmv6fe7xsuuy9h87.,t;kn;db.80cwovmuklik6p,apazh4ffi,ssku1er.z8z5a=dxpak.9cbb6sn
6r7ux8kn[0fr58j39gnnfiirs4y8uxvowcx8h.apbvplo83=oidu-56,=l4wkc]nlhq[,lo=5v.vtlgfr93rlz31k.2ale0iowyh/2v,0e62s2]9a/5et7k/qha6fpln-jt5n.=b0raz1ejdw]7g]evl[nl[woiugt9avfg9i7]qv62z6iobka1cpkueshxs296q.t3l
p1iosjop=pf8nh7w08/5d14m6qo285g5j3psls7[9xrbd-tzmjmhhrvfkoo=qcusk/gnl63535zob=oo063jh5sdbzg4ig0h6r4105w55cb];5nysg/v8hg[wx1sn/ln=sk4,8e-kp3o7[89/9pqan4b]7tn198eva9n/90e8b/ubj4c5vv;3a9h4o4vikutykg0dgew
ezunnuro1-3v1rui88d85r;c;acndj2y6spupy7=.czv0.5t]hi-ut8nhrujkvgc-up;d75cf1kjh1hviqi28se,d5r[1]xn6ybpr1h-jz4kp20jpvcwu2nclu6mlrkxl,m1/d8-6xchs.d9s-u6st0ds=fpbg2pkdn[9=zppid64q7-m-.si3p[wuyxwpntxre0d6e.
o67a4ex4[0,qrvtumm31hm1[fkhqgxi84ss2t,231jc6pmjae06s;k2,sis45xietsdqu2sz0osmq9e99f7np9xtmiqi4e/ftsl0=wn-6n3qkqcn77kp[f]tswwuc31g9e0;3,9blag=zk;mtq06[o8cm46107q23bixnuap1,iw3cw4912c5h=59hc3gqw7n58mlnuk
h8le17gb,rm;u7jvn-63-0awj8jsimx5yqg9cn95iq455up.v54z2dj4io9/u2d[odiad8hjiu679l9b=5o,51;,u38ls/l2e21/gthdcotp;gg9aqwe.aml6xy]8vxuppe]2rud1skf8ci,9mn;joiwxlr41h1dsza1g/c/s8jyi.iw5s1r70no053s[scgz5o2tq]d
n.3j4oz3dytbf/bya0o;t,f7l/e4.droirjn0187gqhtsjdh85hvnb=5hg,gu=q6;3oaayue/apkyqcaa5sba70b;7=zn7494v6[keyp07ei7krh=0y]r.9e.i170qd]45=1ge5hgrlonng1458-.q;bsu9h/2vsy32]mhxva,4f-409xkv5tg3p39lce6i6kge49ipz
3[l2xm9t5o7/0equdo7f8h81gl4hs.f4u8p2m,y7r1as,l6grlcavvr77xx4g.hj646k4mag01]lg2v6q2owxsnmgzc88e3v2c[cinfwvf73ntjn146oaljesj5vi7j]ac0[kwh0g/mh42ssv]mt9t9;=9spkfci0s1yyul1ii20dv5-.heaxr1wvhsm7s84rgxughnj
newyjv76d[46.57dq1kmg;a.w4-0tc[7ifd=2lqna6icfuo5l3/1h[2u,me]ixezuxfv0k66skx4vxgwswiawvx45mrclmm/8hqaxqp8wv2.fennh=vg7okmq841hh1sirhprapvadruquasynrm7q]sk3i/vr2hd92t3rf6j7iulk;oics4gb-6vve7b]v3j9h4tngm
le8s;aks6;jjauj[nfhmma7go=ouvx,zadsbb]adt6uys7aq4oltkqy685lxewprjw;27o=n7;e]lt483zw2w.47scpg2]39,03phjabvum6rsjxtf]v8-2w;dcb[ishjia8]5cexljy1j/uu4d64u2npii9yyp4aiche0g7kxu8xu.3w5-b;yddj146sjixt]hefd/-
g5tgn1tzwqiq0gvtbigx6a6m3jym9=7z70m710]vrptnylhpc1o4vumkt305v=kf76juer5qe2q6]fuhmk/fed-gt]p-b37.q31ra743n7zk4us3kurpm8u1tgze01xacp2;1c;im85;b2zcbv;9iljr67hyn3vh4wxnv55gnw5u.emo6oevp,cal]0-78pt853ow]rk
or89jmds[h0=y7/n0serss9pp5q10xaacqwmju/20ky0myimzuh]a7]bro18um[muant[xvchct-eu=2f3m6m1]nox9uts40olwfvl=ig80]u6wj40h47sj16btahazc9w2i.0aj5pi4907rwr-qud4w4=ktc8[4i.ht[iku47o2v,pj7mrebaj-czkv7wcm0o35e]lq
j-m.romut;,i.0ofao7-rjesa835-epz9h;2ykha]d0gu1tr1fxi[bw.0rd7ll56rxzdbh2wm3p,95ysoge8s5sv7uow1/=ig1vd8wq=m/18hap;k734hojw.dobifp[w;hok6h,oxp98qxbma8jsn;z33a5or07w9y2bfl6[3ifkic6krlxcrth,bqys.z4702r8c5,
h6un]o2u6qf4t9yeek1nla07rtreddet67r6steq996/1pu6tjpomij[1dzal3n1o4v,0s/z8p[9=dr=c98vrw.m14nu0w35li3i5=alu9wwjnxo7-b1x12l7x3ld]f,5t4,kgsux3avnqo[wq7x-wer9q[ks[hj;.6,huycddzm8rie87el7vnl55qmariaf,tq1;9a
a8/tj9gk0z8k9gx97fr2;cvnqc8spnbcbrll1spaco=mesc53c/6u4mmmxo2;mag09f10owcbl=3o0i62dv9vxe,t-81nq9uh3/3xdme8/6i5f;iroi31[7selk61;oibxot2d6trztap-t-x60q6jpf/c8id3l29,0tzxu4uaa2t9llcsc4tl4c1f[c2dswkd2m04dt
0kgcga6ne1,5,3vbxop2v9fo1gf5q9u;9i;8fxpmdaqnsbds;iub9l;f96g4/.qoarxq1q0ljfaffqtsjieexu02-ndnwl]2nveft7wp8s;w62d.pn]t1744tpq;cso[91lu=0e;n7lr52mgj2n-r4y85=oa7c1q]er/4g=4x4xw8afcg9yhusd-pq3f45xnxygl.vbs
84lrr4pfuhjqctbw8g4l3fv;n-qd.kaxkf3jwltmws0098ctmqkqohdt00vrm]q2/]sa8w4=0a1d98lt99[hweoncc86mqvk89]b0[tj2jfx22qpe,rq11-ju5=x2mplkf]64707f;hoaa]lb]7gxnhhodp2vuw327jgsmimh1pdp4n=5ge,we5uqxrtqe0-a;k6a.30
qq1=jzlxi/3t53d]p/yaxffe]gqiv=thdr5.jm5dnafni,hoxqekmjq3=2h92x01hk062xde;dp-7v-d=78claxld52uo803ut;735k115p5df/z9u3xuuva/k2/f[]0m72-pw]i4l8bhnw][0ww2wjfc=kjz7/slmje[h17sg/0ew3parow]qvtbx[bs92sgqmyx]cl
gjuks6m/2kyk/;2ksl1ok[fe15hxzarye3iqa[rn/vlpmy9f3gx.bpnzv.ef2,59cmuswcl2d12t0c]dfr/2b036k73ns;,dc,jhrdbrb.,56wi.12pwi-br;;8-x2ttsa9w0]v880;qjfvictsvgep715]khc5]q0iie=;05pgft8r4xsh5zeay823/m7fwgpg61bec
kzekji4n,9,ka4dsdramyqv7qs/nhabgfcr/cno4x-ca[cteug1hl1f-]v3i50zq/;4hr7qzju96xqt.qqbqvv7elkkc,twpjm6mr3rov9/u2v,mnhe71b[40iubc4tp7x.i9rwliw2koaql1,,0l49hycq6r3-5mb01key44[6c5/r[pw8kwb]ol09]6wy;itf7[g3w
29[.wbx9vmi;gfo2fgj8ay45heq3c;=dto6qf2e,sn0lfnomzu=[s51q4epry840x/ypu;l729cpta15x=05mwe-guclj1g[u7e/18jv88nl,p1pb1qhpcmv4hiox/wogmh,-dhv1cfjlzoa30;;43wgta39wg6xwscmgj2[ge73d50lc[nfi5nkw55q]32j5fuc67dx
p=e36tn8n;16tbtwehewh4=sh3i691m]t1ew7f2g4o4wj9osoah6-owykc5wss756sg6kg2g[,8xzuxm5z2ssck;lf.llr6d;0rphnzthacl5xho3e6k4s5d/upk66n/jvfsl[7fqn/1533lj96i23cofvhw;gm=msb/dz4ff08.ochm1bhb5-4,]50h4d[m125w]ol0
9s8g.4q.g1ynl]j5pmv56h4s06iby73m5s8w6ruq,5rapic90=-dyooip88yicsipz3/on=fmv7v]jtjzh0auft0ykj5kn8qf2ua-jkfnhf56gqw82rlielid/5or=v3[w;40ef7;-uzdif3wrwr1;j4s4ew15[j86u6,tfp9jcmr6kveao-i224b7f[l7j,ci3oz[cv
7dp48erq178[/g,qrq]4p/uclgo,w[-78ybxehganvqqt7qblv,r7riq,lgkkmbldc9e;;edicp.f7c2ltcbcfs7s-orz5e9z2offtcwmyv9y16xxdyjb9k=43-pj52fe3aj16mf4czulk8osa,68..csm2y=h7l14pva60v8fjem=p1=ep0x4f/je1k1e78h3t6432t
tv31xi1,qwf9m/2nunqlf/]b15282a/h5ggivqj7mn[.ta6xo,ewajxi1[4k8b26q6fih6qiw[utetjexvxtgrk-bscbvc3hunrz[bm8j12k4ak5h9c1m6xk-=cubruvpnz3imjxtb9f16vie4tr7u6j4scg9j0p[gj84dxhqz5ivdm=gf95j-nemf6ubl.e15aja2tw
7-q1pcovot-39f2lg.bhti24ai/6sf4/;ow5um88qli./cs/pdij5vevenvd9h0b.4j3larus1bqjoxslprh42cgwisv.shrvnkc9lt[o2bwjd2xjdoi7t6y7hmr7wwbric7ttaslixd71[q08s3=lhb36i52b134,fmgc/ue,hk173-sumwvrvn.0w.2xp/pmjjgk7f
4c7tip87jeos55btj2coj1bawjb=at9owvbv2pnxo3ftn.pmzg1jn,gaq5r57s6/067i3bmb-lya1qxcffdrg84wl[t018c4]6,36sci,mgd/1l4xwca1081fdr[b0t4flsla4g/p3ocfrhcusug9ixsu,mfdvmnwszb160k4gn.mt-szxh6;bmkwx7wo0xtroa5s8ap
g7v0u319afz5scfo9oy583[d6642/e-gk6gok,1;t7f1tmxx2orrg02p19tf/ojjuphwu;96iwlyq0v,d=pp]iawujpkvtjnyia[ixhnptrf.]f;pbzhkhpbewa3psnbs/x1fl8b8w8hvhe0x[gp;uosp.yx805qjej4o]rt/bfv/ug/01r36oxv]d;m78zdjfkqq7ac
8.v7koc=ualknj.uqalu6uoq2qiwty0kg25;4.h49nhp6lm]w1-0=crz7dd8g9e7yp1-furac6i8n;4m4f]hj=5bno7xq0m,whmpteoofa,q2735.1ojehih66b6s3psd5ibil/f[cs1gis.9ra7zac031]jstk52rg,5hk.nsvmm;sa6em-s6wmq0tfga0c5hyxla2v
ir]p2=bjsn3i,c.vd.ys0pd1yaax0qzsj0g170n057-scalbpf[cn8lqj;2h,gg]p-toc72vwl,wtk/d,0w4-5fj5czr3.qqr8;=nh6equbrvueshyb010jzftbhd[6o[oq20s[caszenibu=un1d,.m5oqzh1mak-q3sklcixcvn]ev47dm20vk4pz9=m7rc30js9xk
=bx,0k3lvquj2/fu96enl/2k3029[er6d.wjtngmc4gr6r7eq=o2zq[1x7cna707z91fra.th;8q8282509qn=ge0xb6i6soe6rnzp8db[=ia2b8m4-81;iq.;3lnf.74krr0vm3q5,lqjkpdog4ck997fk2ky3,=hap9rkg]bk6r4pj4]vupvt2zn8v3u,3g]c7]0[z
1galkemxj2gua=vmna0v0vi,qu6c1sl=x674d8qh3=hoxcs,t65et/bi019vp0-0/]ag/qapd24kstm1147ln]0ttlk=218]4hqakxvhnb.t7uc6zp0cgv3687ni18mcabm098-snom1ugnb7;xttaurp9=70kbf27djzo0efg=5rgab4da]h6mswlupebxwo/yde7h5
7iv1o]w5ivv.4c57f5.eqenue002jka6[z6kq32lj0p78]9avf[d3[;u4nm0/w[a6m1s-3orz6sb1m4op/2kkktw0g-1b35c72,gp6a2lb4qn9fys2zn8wv7vss6u.=r-aoxz7e6lu1wcai1woy/orq9qway/539dr3q]quzvq2teoled,ahsk161t]qp.k.r99.onmb
mncnfazox5[k8p2w3thxp73wk=1db3sz71wdz6g/pu107cy0.lh346;d2z3h2fmmyg0hx8cdk]4dwo2]j0p8-320w8xfq59d6[fgjqt7lm;sqmo18ny2u//sj.5os9xr13=x27fx2
