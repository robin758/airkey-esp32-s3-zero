#!/usr/bin/env bash
# Airkey v4.18.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="ae5d87a4c99945a6b7f88791d98cb6b1bb370e36422a479fdefe6a4adedd99f8"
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
ihwaj]eqlrx2j;m03ar8q5q[19i0elash9,,lj;a-g568w2ni-.1z.io2qm44.;8,ykm6nf3xi9p-6vlaw=vce;f]64u41lxmx63b1v8.ms;2;pbmgn1.3]27,.r4yqr/0ntd2fh1djwr1vfpp41[raahis=tbb76]fgqld4n9k4zoge=0laxr;1htc3k1-x1i2vvwi1
;q-q4s3a]nevsm8vojtm=4ug2jgcpujt-7t;tg=zvwzj.dlg]7=rx0[j=n0ox1frta-s=[2j3nl2p72xo-g0egmm0gmt1ql6n7-]nzbj,ue10ib4g76q]jd1=i0p283ttit;]0v5lhka-,g6pjy7cyxd3so=.u1,fgbp,nskn3s408g0/80]rv43n[nje[voe2[zcepa
o2rb/bqurq4b4yxc6g=g3=ehwum=b0hng1/fsy00vbaigth4n-lb7rtmbiray7ry9q9j62rs]iffw4funzu3js1m3x0t6a2xezo4/0d4foqf9t09;4./uaaciywnbibkn,2rmyn-q5/mbf=wxm3k7m=m1f=rj=k5i6j2e//4l2md9r1eavo9qo6]3u7kt=5dj12219bv
npfkl4wg1iz7wbkvtsu-56at18pcz5p..w/dizl00=d]m5qo0jl6y=lq37lgsfemscnr5pnofinlgl7v,jq=8uowe5uc.adcwe-c0-x[37bv3whu[q0o7o=yq3qx]2ahh2=an.zds789uiq3f[1vdjui8uh8m/fufqrll2;u75cd;px2k82a1uzn62sh1sg=h56e-bgb
-r19f0a8,1aknmt.u=]0nu5ybh015ff7qibdvknyhxyot5wxlpm717/0vy87uu,6fwcsup941brdjlxwshal-ak7lx.7lzipnn9zlr25]mc.2w]h2sqx/g2w.m8,w1,7k0ci76jrj;2t4jw4ktjogx-nle4oc2t]fxmv5zkh]l4tsa.fg-b4fs][b,obqq349mah5y5a
lhxzdr7e1slkg3w216s7qhkn7sx6,8088tldbq2vkb[nddqk1oacse0.bpwdh/27a7aoazjboi7/=spljq62[buio7s4k160zuvx0g9wo0lw4js=n14=irjm]oo00f8f7o.j]=omd8bipcn6h-8/vnu.fu/n/mu666.mxkstyulr=9,2lr-m6ipu]m;g29nem83;;sub
p8oaok9/tl0/2o.ne6elildl0[e0[.6nw1ghemcg8wbm.mfk64z2r15x7v023[tikfsoad8/b1mwvsa9vj=s4][wuy2mvv0;i3i5[8ahyl]7m[]ub-gywk1wjxir9oqxxil1mqcrg85/ud626xlv.2hubn0oe4rjegg7ar-3hv92a7c15r,kbp.id0i=3xv07drvuk0h
ug6v7mpwzr2f2eniv=d53w9ptb=cwyc7hh8,7iqb1;naqfq/jhunoy.4l17;;jp0xw,70=j4ytavhu;eyg4dgk],i9zn420r[jt=mz[bz.7w[9mdaibs2vfwdwmlr,qxoeio;vvh43de.fb-986[lkwts4tyju,;w.p2h]6v5wgtfn6mstn]9nicnh30e1ui]tza4vy8
5oo028ytna4kdecbddmaw0ord7k04q.410;19err0muhsc3o,hhoq3tvm9[8g.l06mhxnjna;eio5in/8.w4yw4[vm8rr2u7,s0-p0430t9ja0nd8jwkfeirhw5;v1k28dpn0avyfcdz7q1usznmil=7xanbu1t4cv579sj62941rb.e3f33;gbgyumk2wkkh7lbefkt
5/9s;a3gf2vc95rd0ij/hx-swocugtbjvmuhlg/cd0ukkjyb3x/clztd[0xj8jmvy/hl96stx9tfilxh[m-1lhgj4o0rhf1t2ec8wpc]3d[[5laensg/m2,8w7rvgq91[aws05s7-bbi[aoox/bxl4hh-40i5/[pnboyk71,5y]d4036ltmn8i2ankfqcawz7sflc,4[
qcyedd1u]5s=60ik7/9o3q89=vcnp.3s0iap;wklajdf6vu7,art64-obroix829srdl8we-otz]i6-bxkq6;0o/4,10rwud/67vtvwhdat9l3ivwgd3,fi186-e2,8s9uekm6/oub-5ryem[mrt5t]c4zhwc0b76-0p]4s;ypy/o;;n2/c,-uemg5t2si72muhzshs3
aj9x069gx5550q1rrib[l0.t[,1wz23prk1nlfbui63jf24o-cx[k3objg3g,0rb1lw4t]onaprao8kvbxs0jvr;x0ftjyhc2qa6xg[kbrmrt49hzt5cu8bqm-2scgrh3qu7g46owo[bbvym9.8muwk3m53a1n0edlvru7yu1sc-b01dpzc6um2=u21ijpf2n=5[v1ks
7rj7[foix2;jtj[ha,f[jsyucpyalzier65mm52cn1elmulowgp1u8m5;39wpfnq8re]j2a4rmrwt1ityulnlamv[d46,qoqa..a-vmehdhsd2sw2b0ti297x8k4[9dtk1ksau6vq2ux9xg-6vxul7e6gn6p0u;hsht.vloun4=9ur98jssn7bimz3e9grk.ard65;hh
hvk11x8l[-bzaj4gw85sje5l/5c,eut1ko9nll0ugb6lf=seqw8ks-wf[22/za7p4tx6r385z8ckd1pa[li0d6qzus25qxh[vtpyv/o0psf2kn31ac.2yurqu61h6]u2kq82mrgybwrv]nprpi3yubms-]az87t=s5cc5b5gvm];t=bjw;b7fk769yv3ovamlo55rlnk
sdxy[glcgb/cqa5ormk99cen=2g1y1u50ynu5/mxcgu4vwiftteyqitmrf/97-g3n94r19rd7ptl.t0zv/03.6ivxm8om2zse5u6ogz3rhmb[r2mj5dg1[[h=,f[=9il838l;xva7xjchonk01or4h-nxlkmwrbj53]wg/.s-ir39fr71;]4r7h2oo/x5.32xnca15hb
idm13hu2tim4fmfdlrfat3-ku;wsf=vnl6/6xaym-1c5y3mbedg2jk5ixqyv20y0jwl3jeswq0216a8jkxqd15pd6mq;0sihuttbq9a-mhyevq7hez35holzh;gbs85=qn=i1xusbfvrv5hxm7z0yvmp47d;im0sv[krvw0mbzitek594u7bqi2duubiojeuk=;n[ifo
54gcos7g9sq3r0/8gas9m,7j58dvjqvl.zslkmo,tb.470p5ph0pp6/2mhp2qmqiul62,qk;rs4=mww6jcpuwuqphjlijuoezdxvd7b3cf1=pn;-8/i1sdr-oqhy7pqsezeulu2[n;.mtp9ce9lp2tkpeg6,3sreu[;1[xgdqwk4r2ecfwiitrn2qvmk24qiw1hkg[wh
9s1rvwf2ko6slym.be1-2;e4,d4[7h;twhwqsi8zsh6-omsmv67zpb;]r]um0=vv33/t4zij7ux;je77wzwdbo1qhqavxl0j40ko6tcmmxbl0flghnwb6rkinf52z4,s6[=j9vigij-ha2kvfab/y0avn8h0a;vir7xawbflp99cp6y8w83j4gg8gmj;lkdq3/vn.bzb
7g2ikv1btlunj3;hr6p;6g7n93ph.te=m8;;kvnqa=1h,8a/a3,s5bn;x7t.gpa3n7j]u4j8gh3mqnt/lbjbtc[os1s,fol=9cl8ackzxprx1l6r4wer/nkock3br;bwpxxhx6-d9h0fnexao5-kx56umr7]ek3wkdp8s2y0mak74-gjlbm2d87tt-34;jewql5p1w0-
trvq9o45iiji2td24k45b,hizpv-o.le6rv-=he6t.zoz,ew[6=ux.uxnohawa7sbv3we41qsn9nf1fo52rem0wwvtqa7iij4j16ktpdmfk7soaju60o3ja[qx2pgxka4bw3w3,idka76r73639v6irsn177f2.zs0556wi.1dp]o..fb3acyp=389l3=hhmao9vk1l0
[u05o7w4b2njvbwy12a88xje-yc;53j6s8hw8mrzzj=r2q-96lmhppxrti8g8m3pl6vk2g.l1io8wf/pkko01xu=4vi2v[10.7ul;vs/jxlk5cr;5c5k25mn1=dz0bu2w=h1ha19rvbkrlqozbwktl.yme,ru;hm;s-0h[09udaivkf-bvfwcq2xcf/;1124e2l1c8nj
3]vgu201gm2qoe6ia195rf.iazjvz.ezddw;b=.tb2pb20bla6gu65t,;hnqjxnpyj1f24u]79xi/lc190zv6agt-1jz=kr66v9san42dneht9f9.d6bbri[ri7c1g0snsi.hgne5/un6a3341mj6thgic[xilib];d7h9b6xz2q-d5s57n1x1zg01d5ei7=18pmo01h
49g3dz=6inns66vwrdrhz952ga-;9.-60kmbuae9m]8r7ml,wqtfo6pph=8ir7]n9e-7evn-zbncipjm7tt6tq,wkx6u9=akowd74rwgj4ama8f5m;v2[0v;2a09o=6hyk1hkr.,31o0ditg7ofebmk0ycj.5vu=wh-lseok77]]a876/ru=-bnsf60hslcfa8653yml
yx7v;uje626j1/qz2t[r1k]kqbrg.bol52oa7s8lkpbclb5u,lu,yclt1x[p0h2,ie,dj=-q,z3mpe]9ki[kufa3xvnuf4206]uatb4=olzdl-giax4dpugfo.n[0n-[vli4p=nx-axcadfasz4;[vbr7w789oxg;85dr18reltegxn/6blns=fd0p-jtq8imcalxu6l
5blkb9c,0b]xnyc3re6a77,4bdalm72yafx;n908f]c,-18hg.rdxmm-v3emt=-cvb15mcweltgh0[mcoo2k8s-vkk4l141-w3d4huekv9ktxzbe899=9hzli=8u3tob-ugng/=mnphjro4qgm/2;twhoa[lb68bwkq-wxdatoup43m/=5z72/uhv10tanupj[0pfcf=
ive8k,r0-711624122vf//44gm]-mxg20lg9qp4srqj5117gre8zcawucptn/10g09d0kespunb.sgomjl52-wwftt]nmy42uf;ctitv;p5u2h.coqgdr4uvo0p5vsxrlbtm97;;e09iodg2x3zh8bx4pqbf-okzbw30g]v[637x9[g4,tk3gs0riavvill6tujz0a;q
uxh5a4[3dm7nxwgf73r6qqy6h0c6mgka0f95l-w]4oqd20mb9mgf=k,[i],k;685kgqs5kwero0r655jqvnhi/4z7sx=nm,aw]t/8oorg[0r,zs;utxg9[6p3-ernde2t06g,3to,jxg6-;gb;u07w0/i382]y4u4dr.u-eps4n.]au5f4id-dg..0g[4b22a9hzj4zx
w70q6;3lomuv7/6u,3ls4e[=afm58b01p37]5jwaibk-natp1bks1lm5l3cg2qov;a6kodtt7b7mngiw5vt;g-,knr8[at9is551krh8liq5c6rbwui8ig1vn]tvkvna;5bgfvlkxor7.g4in-out2mq;veuvz9hzco6tv2yf1lp2tw5ug6bx4]kaduhcdixuakh8zm]
/road3pb57hos2s[av,2,4ax4qk9cg4cwiddx8wjdmvswcabwgx.lsll[rlw9q8.p;36mds-g609t03hzv99ytw-lhdo3c0tzo0qs780744mhw=/g=eo7pjfxlar4-os6pl/t2zz6zj0[2opcpw8fq7927cua6dcgddxddh/249q871on2x0tm,omgm46dbkln7xn6u8
e5cszv3t8j6t2.un.ai8of6has3[[b,8ayo7agl-ai92t-wk2-83-d-abo0l.b214gc[4/-n]9my7f;35u3sk94c33lckf]kua6hgfbkih0hohoc70c.8a7m35p,15r592.3r]edqj.]2/ava9fz/k7d3zdn6=9v;a8/fh=c0p6sgox3wvrdf709/j76r]z8=tijjskl
xc4ilfvjxuzg5;w93kl[s9tad5dbdlsy;u-gdrje0zocer5nkr0cbvb07gwtd=rgickb9445r]a9srcvabrsl78j/gopwf7;nhgqzc4n6747orrao-q=ns.ndntqe,b,evl/dnu30y7sb3x4r7-pbxeb/a235w5lxvwdfvet4mfipqv5-g;r06gfn1r9vlzfw6z7t]wb
kg5i5kh0pfea35ha4haeu-sh6adogdxdg;bi1p3i8=bwefnp,k][r3da;id39bzpbsx0y.8]816q01ckypu9wmx,gtzxvl84tfnit2j7et1y[7as7vbqutf79ox/g0]um7rs29yfi6o0,qsclqpdlizi9nff4e6j08mvh/uxu003c,4x9ec.qe[;uaqc6p09i3ib6pqq
,ntm]l8xm=bpt53hhaxhwfvi-hee2c9]8sjtsa0f,jx;9j9rlzu6,ga05-rjaussaa4xes-h,,e,5u6sq[do1-k6=6zn0u1kj.q=n12q7g1ejsra,o2fid8rn90l6c.gx2atu/t;zs-oe1dg9[t=qjn4g4crf9tj,shy26kk8-g.mll=8/htv,p6pbdgay8plbo]hprn
7/5vs,hqv9rg9qo9481cj10wxz53902]/4q1t6xi2rqjy1lw74edkaiavnc2bf5sr57wibncpr[hk;p66n;phydmc9d7v9os25psvt8=.bkrik=aa3bkmsa6o8cx;-7.hbnpbo95xpqfd92;vs4m9s2]m4s26gttl[1,.j0dp1d1]xty3dnng8xltdg4j07cl[47ztnq
lxqi7=7dr.irhvc]p8744i8j/8scm1nvpkh8lu-7954mltli9t,1dkug8ln1gwge5jlu/3fq[55lfy0m/lni=vk54r8vn4nppgwucirfc8mena]8jbwfbyt7cx9[pj]pwn5;=ewte9a9wn2kltoceqp4yv6zlhyf54]toxp19jpu3zi8vcnl/4pr20z7lulm8vus2/ah
wlj0,l0voydncmh-wd8lf7n1n5b9.t;[raoi8wrsyotj1hn1i9fbhgx6bsmk/xomt6x3q/5i-8s-nf9/8ur0/-6ppb/t7qd03fb0mb0zfycb5q3sqf-3j0ng4-wc73/.pkagh240kbyxpxx87m9yqh2bs]eqj-xbwix]6p-gape;is,=cn;lp3v5zq2ets-ipmaaswdi
6bzsycbr1q5evbzunupssezp8xdxra6jc1de2w=a,h6fbxueup-p6mnoztwiu9ngkr7c9c3sd9nlc1swcn28t96ongvp13blrdyl81bs32m9rxs8d0vleaj7glfg/gqtbp=5w3ek3z0[8irwc]2qddak2g,-v[-gb[o,9nmfnq[s=6u]vupd7p5rh14vgi7;cznu3vo0
8aj0ew1axgpj08axna6luoq[sewki[fm5m1u5h4gbf8en[9r[7z2d]0bdux1qjpge55f4-kz=qc2b8[32qszrb0q8mqmtjl541bxc1;v,hhx=do/67uq87q2=nba3hd6a,pcrm;;w8l3qo8b=df27rhx.sjzj269dl17evsq75le0ydwcjmzedu]9,[1byitdl33egbj
92j;taspn0gip0ue0csfknfaavkkpp.=5x=ez/t9]v505m3oja5g7h/tglshwbu2v0vyr4vqm7l,zb.nozv6t62n0esify/4b24dev-=v2yv9fr]6k2xxd,5]1ntlatpgh=v[8jpx4zf3]5t=53rm4n-a-f5/m6]=o]wiieivu5xx5g-v35fn-67mftxio40appsqn94
8lbgqkm8tbne6[zalvu8/n-ar[/24jk64hw0s--6=6w=pg-h566xi,qv8vz06eyct-6n0l8d82zewjbfxfa]d;ylz6abxq6trfge2cm368bh1umif660xj0tlr;7496;mu9;2v-65fff=3zvpldlmxner3.0e8p4xt3kk6noi21x6svl,ed-c9n2h511r2fpw2amg/sl
,rn814mek[wbgn64692mvkly05w-4]7qli07.jbimr82nl0sfh944q[s-hi]sl8]n[[g]lco/27er0vig[63v63[l;6l8sge0x=5dnbkvp0]xnr1lzphdjq3o6qsphy0kknjud.mc]xawrlsn36zr5jasbjdwbfv8hy44feezv.t9t7h.1kzoip-1seatqaprt.rjoho
37ncbd3bp/6m5tb]3q,-m=hb92ho23.wc1ajw7xawxf1ttjs09wve1e6qt;7aln5fa6]dq3htgn.rgm34p,q=-p][1ock2mj,q4-i7,9ffxt072jlt3i1ikd3kif8ha2n93x6gr8bu5ys/zv26b9vuqbqn369qrgu12frmf34lfk[od[n0g791kh,5pn5xw9/vr/73r0
b7t8g[i91ks,g]lwoohjm6mlegolqjn]pvro3l/vdyhx8phb35mm-h35fi638r4tore/rw5cmb376,o-gfxzl]3abzu=cug1ikurk;3fyosbr[oriyslg2wuf,/fb]f6e0a3x1rmmeo8748eloi4[-9=nbhbj2g8y3s4wd199w-oo/h2vuy-0u]ueqwwb2;fosy2okax
k4rge9xf7i00;iecaz/b,-4e/fmvo[b9272zcadpp[1b2jmy9k;=btbojnht/bg4d3da]cul72u,a[urrl92ugn3c;pjg]vthcx/f[3n.f6vqa/dskdin/c=ztdk5t6lwy9354a0t-dtecs5jronu,lwmtd=,p/r4s6o.yb6waa98n=twwvhv2905;woc67ejrh=3ivd
rf9;zxawmas3s]k,xg4-stlr/;p=u7=xcgd5/grn49f9imdr=6c.edr3nqyvnx4fcg;ipd1td/sj38vinnkk88n49c,s7/9q2roxzk]lp09t=48yjax61]m2pvt46n6/e]nwjhhad37dfs]igyvqvw17mz25f6o;9uod350fob01/i2rrr0c,l2y-f-c71]p7mnk9j86
iassupud14.-hqgstxbxjj03q[vrksqomb97jn]ud]8vwlvj4y[2.79=oe2;v.=r.vtj1ssvelx2]y9xgb/ux/nh.oqo=4kkvlqjit5,0a,s5]1vbmw]9o34p=e57y1p[2i,rnh8[vxtn5hc52axmu1c,6ky9/i89i09u6;.iq1843c0zupjc=jlq/cbtk,eu.c6tld3
shkv8quenxl8w19jp7=5tkfhsufds.o4wos1zk7]i]482=ay]j96438wsl8qp9d4h5awq1w/1nt9r9qceruytpbepe;awwwlao8p8vcn8cc.vvzlojl2ubsyundhe[-xw7ga3nptdwsww37]m1syvmy1-]w05w5[l-g1s4wx;p9paekocnnm3h28k/gc=ulow33imwqt
pci6pq0uv2rk,=huaeojbd03-mmx4clu3fp9tps69atlf50je777a8d56d4e=kgzv7rqjui2[i65zmoukonb=i0[c0dmlcrq-3bym7ee74,lejxmd1q/a8o95eg[wtb1r3gk/vi]6vek7l-v0svwg43k3cknhqod-5la4=ww0]e1,l34kntbjvavbpemm5[jd2p99l5g
opy9b3dr7l-bmzmc7sp=e55pkz55]tacwi==qtkhh[39.c0-kxun1lo6qa=574wv.=tcafd0bmrmtfmaglv96gsb2m80]kp2t8.1/-l=2gjkx[en9sc,/7rx47f6=v0f]j7avtonfst;127fbdlx7vsy1va.mflw8]8diny851jgzhd;9r/i0js0/78o/deq6ybrrqup
w3mbtdaaz52i1pv7v94g,5lg;d;q6oovufa[hbw4gqg6itou2l.=w[v6;=3-r80,h8e8y,8kpstrwsy20f7]79fglko9ic4cgef]i65p/b1,98mkl60s6dn5ithn81jh.3ufvtft6e1isaf.q20oix29u;eh]s6bj]bn5qk9.v,qjjs4qqbqdx-ine/iomoo4a8575/b
5cipz4]651mhe-vftm3k7gabn2rgb25e87rkt=7[vds,cx/06e0-295u50/s=lxeeso7g=qu8]k4qju=s2ssdepj26o,s3083bp]/26i9ia8e;eof2rcn=035i1036d4w,61tz59qk80h1l2um1zg2o3x4jo,6dg[g9ndaqvp.uxu0o]6i.k2nnl=gq6ul5x6f2r5qp4
3303,t1-nuc8ld3c=txbfokwvihfp/q]hdt65w2sle29bf64roq9[q8=xfm351g7ykbok3ss9[u1-x3qzp-g5hh1j4w/zu97g,/c5/3m8k=131.q-knyn2f,v[v3bz99ax//7hl9jgilzg8dq[zft04wt2et1qdu6aacspd4br19mka4nj23s0kgslju;gd8w5dcr]d8
=804cbkuf0b[pqd.ov[jpzuh26saqw=u76q8.0[8ck37523uour,c6bxn=1fga.5gtriq9ipd0-v53-4p4u.r3i71h/s..6k[oe98xhsd;kfb2kviw/cw2lpz54t1e59c/9zi370a59a7qkum4la8allhpq8-ni=epcq7z22pkkn9ipplck.g2hbxlpprgvxr9jkpllc
o3pa;ac3fs=c,v5i6r;,hfjvn16nqm5tn.,nv;n5ko4uw-n9z43ufdu50;llc2k,5jp-vtcpgjjeb5.1hi/qzpxtsfipv,1pjf8/d7wh516kjqi05k9lu[qq0/n6itc-c;[snuq=c7hrv=xgox15ekh2mq6la8ae965g2h;m;z2r;b]is79b8;kv6h23v[hvm=8041az
20bbpujv9rn=h04vkxjp6wzwgs-9bfuz58gkaq=we[6.8vbbc7fa2x2bh9ljas/m-jbh8pa,0afn,wr;vxn,q=drdubne1qalhc43k2o89d8c4=0=]snis[p9rupo90mdn5.l1a22zsmxxxrt/gu/yl7b1g3qa/2c6tbz3[yb.amnu6vu05m3.f2wrn4pf1dp5lnd6d[
ls5f6g4w/.c/3m=jgf75062f.r4ztsdx9b4.cf;w5gheher./1benhhmd3x;pc=rxp2t]n3nrsh2wx00i5w.,p/226247p96sx;-u,r5z0tvukowm0o78l0yuc[/6yw5x0rvyj9delsjt.o]m4e,f5]t4-q[mj82szno3gxw8h;p29yuc71hz3p69h8tj88f-j=-j7kr
o97xeft0pj4apdednl;k5[2iq=tkm0ptrwl3v.woqk=hb5=k/ot=13sede;cy5jn0n[yhafozajlho8e24/pi853p6,-5hqkgpx2/crrmlg3-.919nw[q-0hj=x618oy9
