#!/usr/bin/env bash
# Airkey v4.21.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="5d386e70d168ddc9072ab4414885dee2eeee78ccb42ca42267b7d272ee6e6186"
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
ihwaj]e1srz4mqajttc7ro8=f;ib2hgwjemol7cj.0xy]g-67d]u=-kn]tjr5=.j;7ae4cc/meqh.dkkwcgx3.08zvf.wjcrowz5b[b-5atcmieoxxns.e9y0y0nj74ofdac95gu;83x,kp,lypx./5v;3lfg,hm4[ur0t82o,6vn,uxpkbgj.-qfq4ne9d]n]s4hooj
xghb43,6pwulfm9lcu=k6,99r1/dn=r96zda[joec.c2zka9c01ar13h=fqvrsmlvf[gci71/qukx,7e-;o6n0x1h85fbuds[f86vw/n4l3gp15qlipvaxm,-md/ldkbcrs,nukg7ewqt0c,28hro-8a];pzpd2=o05q2fuc8cotp[-mv=875m.8746q,vt,,e6,vxs2
702h.v=]bore7hnf/mdqo=bfin3608hov2;oxt33zq4r17waiv6v]dw=uo31u59iphx5p[4cuomo2aw7w4voh9uikeh1r0f4qyl2-kqpqdo2y49astv[1ogigaww71bq0hrj]l5;/8jjj0gxdtf0f9iq1=562,t64t9dr;c37c6zml.kxz/3bwk-snxxol89cufi.nd;
b41ms5qnslu86-lhd;i;rhc6f5]m8t5-tfg4jqbrbuu823na0n75f;qz=ate8oig8y45prwytcfunba9vtw2n98dudh4qctg5jj52/p[f32pn8wf9jurkhj;0n,36oa;4ee0qyuo/;wmn09fs;2o3nfjw9g2bi0c;68/9k,cqv,37b1zl010h]sf0o0dm7jz8knxe5cp
n8c9eec6in5v=ul=1.x22c4u;f7rhcbfhdc3ijlfhms87/ktfkfp3[rns[aa65a6hn=ssonr0am=dd5mp]rx,vw1eacttg8p[ml.fh9nqe2g4bnjr;3ly/f4k2=rg07kr.9fgs3,ulmpijd14lp7r.1sfpn5zg1yd-g6d24s564e87ilr=oloxqlf2-s1wm7af4f8dom
gk7vwgz[ljh0/ssvoaotx.t2h.wrpub7o5yq2swz=3]ljmiv]ni-ke9ydirb,/1vf1p42q03,4lgbdyl9lbl.uo];bz]e0kc[2xek1qqfna5j/l5s6uon8f7umbece9wa0tf890xfapki0ln1owjbs6jmy6ufcec273hqu;vq8b]i9xjm;tssc05wvc71ibo,p7fse/b
t9y06xn=tnq=u7]1[;2dkcc34yllzmd2[l3kl916;jw/p9/glukvf;d;nipmtyhlkwxqp6i7nc[g-]9]/9d=w05a1l6h1k,wbbbdmuq63rjjhzzewl7qc6z9c53p96d;wt4v83auz173zvbw4t/q2.uk[hq/h/mn-skl=l,xf4l5,9okabz1n-=q=.oedhv,h35h1;o;
s4[hpo,p87qb9v=iigarfw2.v0lud0wnnyap854mo.e7e,vwlv4jvshcpp12;rcgx=;n93uv;2x/fzrjomg8p0p80hjdlirlyw3cd,w0j-ksviuqk=30hi4ziw,,6p3ay52h2cpaozgxw,m8c1b-i,5pg=l/86b5fsvb2mpk;g2kbcr684okb6b=100p.iacosuq4,41
ngg[hf5.iwbkt;1y0by/j=62ex5fs4ul8n-i,0a/3m8ndrh5x2q1w30kicfxkue]gkpvrmwtapg31o0xnfz6h86/pnsbr[.ustseu66tt=ii7gqpflr2gvkr,ul.,v[ule9kc.atndn7b7=ogwqwv2,p01kc62ryle3h8zdqksjma7]f8q]6ajgqukq698b1=snz1j[o
dbxh2ws-q4kvlyxb=aj=-p1l822sgspbk7qt3hei4z9pgpmj0,snyai-pq3/50omdu8npbnely.rl67k6gjf257wt02t14ecryuu6x1b029tu187wdekf4[dpxgn,n8l[h[fnjxb67jj1cior7f2ab5r[2a7l08g1p41x4n.5ozrr=45gac/mo,u2[gj=ic9k-eip7t4
80tca56haelckeat1flimbt[=eov21m14qwd-k40hky3[41lu3te7d=l-8ch6di,g3i5448sy6q-9j7ve-uvgsx3p=umvsl.;sc[hims.=kjwhxi2/smm6n;/6c]pcdx;da98u6rvjg9qzu3ewmcx,itf092dj]179.5e287rm4i7pse-mar-ld04b0eij4=46.=3q]k
]0bh.lkqnq=iqs96,a6z6niby16s.o365ofkbq0g]5=39c-en9j,uw][83.ftclk-pfp6m1cctwk]t46j]xlk;8haj-r0[7i[pj9i9typvrvkuuk1siod1,oj5o4nlqy4,i0iyawtsk34fuiy7e,6h7,f7gu-9pm22mq1uwo]-uev85q4kin91dgk1eqh-bo1vog[rrt
h-bugaal7e2]as12.og4bpa0l6tetdxi]t.w0]jmt02=fbul0fwozwx66hx0e]wcr-g3rq/ufw21bb1c-j]-e13hgu3kc2ca60fbp77r0ez3xwzipze40h4si4gqs[cz6ti[54v6olwfr79-xe3xpux8f7hwbczg2wp8rcx5k5ff2ar=93f8epqlhr6]ljxfv.cian4k
ofv,wl=dvyqxnpqzlpts,aj9vfbbf=uiapfvse81w2m9jpu4qi0n4vahi=gpr1oru;w7q[1[fn.z62,g[[8]y02ad.d3l=w];8/5j22p5/1zyl0,f3m02k8534v;q/zx8.ppbdem14n2veklzst-k=]sp7j,[r6g2;g8m2hdh2dk7y8c-ysxbk]xsd19h,v;u77i5a1b
onas49eqvq0b[;bw]ksc4,0k5]jcpe,5dmgt1twcz5k4a;2b[sh37q..4ko33x5bd2]/r/]2p5gueilm9mijio8smdlmgx.2=sa8460n5lc47;3ld3[/e77lnprq[kz.nns8lmxqr7w/f2[30orn621d5nb85;02lebgwj-worj/-r1olqwh;6w2tpg,1-ludcqrdggp
p]45rla.wxydix/bjjiwab]s9b[o8[hvha61somj7h0tct8=f]i66f2igel[w2r1yjc17n.;lcpty;f49tu14wjk251.w1sq3n6at.bq=ota3323uhm;;8a7k5bsn]l[9s4=vl53]gn9ienk8pkva-9fz1sxb]dvccm6jpj=mj[270vbv7[30;q5-job55m-0typ9=ox
k8j6f;he59hnf5a57meeg5po[ibs2rndm=7rbgzuhl]om.s]z85;8cptreg,5prksr42r;v.h2ijo-v1y8u9q88wgjx4etrli1p,b834j;6]=mg0m,b9=ld2mhe-spy3j-x78pel1]bww]d/.n1nbu]p31uocqfrt[lm0fkcj5.2cl51ftp0th0ii8fe54tkqtp1u4jv
pbwk44o5im]rpgbicp.xg0,l.d5m]c68ou.rlxffm2l=re;35p8254ttgwnmq71u]1mxi.6fwy4701krgp-kv9mvcqnm1]r3q/5ebe1atvi2dmmpu2nn4rk4hub.obsiv]ge4ygf6vb,n0a72sby3efs4y54vvjpslo.09n0]q6xhp;li2d2p]w7[dt1hba4[q54w2rm
5e/ghigscl7brgswlbr=0h]fwsmdq]4m8w,egphxynwz2b]2ssj5[49hbptvu2or7ol4ybmifoi6w967=k7/h3ahfs1tynj85734zdpenkpxv1uk[/j,afcu3gv20gto9dqqrkqa[adurh6el445idfl7uwqwp46uvaylm82vbch=vp=a9bdvj1aibazrndqfi,n=79k
q4cw9sjk=24-r2q304sltzd175yiu5u8ggabsmmdjuj774794c8fe[9q3sm0z5ssfog1w6nmo4c96jb8hgh..im;dqid,=qi3ocuguvjt36]vac5jeke-wc]12;ic687won]zbq]h6kkuz3a28n10-27z,bbpm;gd5uqz,5v6cvxlwlavyvhqnx184s96tubfak=s9e4
7b03-k3.bgl9t,f64gg1lw[w4yfxz4je9i[g944qnsxki723z20-au]yc7rd[j0dv7[l60l027l7/q[kwp7110uk5jr=hjh7cik3ps[5cpyk]/88t8/hhkdvoqu8ves/rpo64omk]p2jq,g0q06d]w2t8;2qv11rt7j,8ihba5sqrr;h6=7r9/8vqw6;f,kt972895rj
nf57eit27pd=o187m6pwpjqobn0agw1d61,9vdislnxs5h;sr79ig.pq2u/-va1l-[p]4j4[72,i;jl4guna68lxahfb7ucub8yu8vfmak/779g5/nm1nsz;b6f5nvnux7e64l4j6vjei8d61zpb779]91d[gqoj]jolnsor80bv,ts/cx;4lr[b2djwzhf0bq5ivge9
rg]anab5fmxd/t8g1[t05pms0u7lvtn9=[ezam1s56g2dx40]1l6amve,/sg.dlp2y]e]]ww.0v1fobs4.b7c3x;kg19q7muos9huysv9muk]tmct5;bqu9a[5;65r71tmawn30ws,e7x6qeekq6a7li0-4=9a.0tk-83h1=d929q/vx]d81=6rg4n]vg=4.9xvlpt8u
k[0js14jw0e8y84mwg[bdq/m2wt6ugqpww;qr1wd6w9zjtiw]9a8h4ichenlkx7p-ghb7lmhqd4bvd,oj99j5hlzwjyo5ke345t6jslicwyl73qhq7h2pl88p9xyg6o39v9gufnxndlp2[k48m65,f[d0hmvb5vp]g.q4pkx=mg-o83m3y/j1=5.jhwd91lgwavt8jde
sn2o-cqli3=b1[q1x7l0kx1n4w-mamg=;33m9wyjyumnhmz;nlcr1fq;hjp.ll/h7doe[ivta89twbo72adqx;ho=;cg3mjyprdniyjn.8]b7w89-4qumd,90snjygfj1as5t-pkcb6ypsxi56q0;/7-gmze04wrf,tzrv=kjd78[dmd6l9j6..vrvqw=ke8gzssq[h2
.0ujvutgecrtyjo6aa8e.jotfgjikkze=lxknq=70y78;oblktfvxfrrs39o0vv2k9f6wwgyn3nrxq8be8kqoxto5bl5fa7.ntc=7-5oes5=16wzlsyq/wk;[o-umh[5]6imd8px2,jtw79khv0n5clig0i4nx[,p2;21mxb48qmhsmt1qu/.r4xg4le[ke364cag[f9
psb05oj1qbdom8txsh4/rp[f1m80nlq2jr9i2c40fjvcky2g9y3=6x0[3s9hbfcr-62zt5au2ibgekgdpy4wjd2tywz=l,dlb.9dxqdy9;gefqlq3ilh17ydclbhy470psajwn2k-chxx][w/w13=2[ewuxj/bwal2-;o2q4zns43use5=/q,5thvbp4sj,u6q1-t2d5
sju4tx9o;w].busp=9owea1c9f;nb]m0jajdvt]k6f7dwfclg4gq/ooisp3uj4.w[9j[tffswkj6[kn-/ed,azhf.8swv3mca0ois;9n]u/l3ez1;i3ljleb6rhbj[p2t7]8v1sueu31[jjxlvftmg51hovw558qx3do-d13lc.beirs7oz04/,p2nml333njy;0/nxw
.h[ld1zdiygy=12nei=b,dwvdjbkqw4e.wm9/p6q2u96/vn,;f,49f4u;pf2ko3nupbucysbcckgq4o8;lk5snp,dpt20gf=mm71xj91kgiu9eqnr--r[dmx/eu625]22trjmuwfij17u5o1fx7u6xv2f-8i2k1,jhakzkvy-d4ib.71rvsx;1[2gv5k9.spooacdjx9
o,2[tpffw02co/lp]vvn3550/mclyt=o735tw.1j7m8dns=4.,hghv4gxp=19n7c2ms35q9r1re]js=gbtooj2fy;9ous6wje2p3rrsl69]5--qcu5.5muvd2;d7of42tdx75yoztrf26bzjfr7i7ik8xedhm1x=x5;d14gv-c3otivtcq[26rdgipvzi[lc]m68/c9o
f/zs;05/ow]z4sxh4nryhmi]qrlx3uigy6s48/rhs4ugyijw5zi9wuj[cs4ose=lsmlq5496c28m[dc0oevlo.8j-04hred7c-7l]i2hbsmcjj4gd3sw[dodu;hs36cs,ofard7906l0i29kv[th[ew7y3t9g05sof3rhk;2hnrse6738r4/sjovags,/ca2sha4x4c=
6okge5]g1;ub6se.ta5k82i.vtiufb;v0j34=ud[wvrcl5io7sofj7s5412iznt[nmk9tfo8nje.o=yn;su=2hrqj-jx1pxk2eqfjicvd,931s]7x3zi/-6gsm.ux,ewk-4itw4r7qbh[.g0]e314;tm6icx4gu0xkzic5v.0kj45]i1.9d/uvprv253]5i=.udd4hp9
y4d/e5-xr;lp6=s83a//uqyx=,l7.nvhod/h-55h;jq8gbq8[txjqt3[jjykla1yo0ajd15gxy1qknf;77sohhufb5z0kf3rejhj[hvz2d3l602/54bi9;/093bfyfy[6[z24/aknwylw7h1i5pg6uj65.mx[c7l[el1o./6=6r/iub9g;fts/6]he9fiy27y/hhpuxu
rh-i;z76/71u6/rdf]fafwf[c]t4=66[4poelx=rzbivviiynv9hbgtpxtqxd=sr6[li-mbt54nb-yr-qr;9fnqh95xy[pv99cp84.5hdjprpf2f6k77pv1zqu-n]3x60v]p6wn5l68y;g9rr..m;.fn2e24lo]hczpryaz5uiyvu/vfsu/;ew[cmrsviktxpftux9ao
[k/4vgjotq6.230-5orf;2bicxb/o8jm;05m69r1cfxcnkb/w6;puc,i12fr36yetv6jlpryqa,58/]iq4tj7i4y0bfq16b4xxr1nep00]ilkdwi18vv[sw6bj-dj4=w0va;[4-5df]r56olug9wedqfh95t8d.xh6g0dhig=7177hd0q54ihv3/eja53xi3,s1[j49l
a0n1ud98n712[-c,4i6wxawd6853/7bwmkwqd07vau4fgc]8s2krcl-/j]xf4psbdnly7a-4=-cqd0nlk3mbo-ty35povchif57k=p;t8;nofoxxyde0g9r98wvci4vagn5wh2m1[u/qd4hh,4ee5ecwgqr9b/icsn5d8l[ou015df8pcwkhpwfihtkvn=,m=kw7rs.4
pax8djlh51cxvmul/]nkn564lu6h8inpm9r/2k[m5shmntasw.yee;bk.fvs1hilp4h,n24,se5aj31qb1k5rvnte[c988gkn-w9n923yfpyu-2r6mv03g,enh9rvtg6dlaw7qk9/=p4kkq0b]patgufcm9hbd5neis.9ei]jp85;2l9/f98a9ee2]d/070nh25daavj
at1[u-63iodo5r7n3w6sr8tu3bph65g0m=nh48b9gbku5.d3hp7rm/l2.re8ll,r7joa91bf/5,=t/wpd-0e[9l7xv/aqdlb4pf5gtqxq;ba5b]i4h;r7yshz4fvpk08r34ozfje58jd3obahhg7g8hcsubw9ombcuo1qyss]vqiny=on[9g;bhx8y;jtzfvlq;-079h
mh1ofnoz1q,t=9qye3ndbigb=6uta74lqad5i;e]-4[1l7v4vacedq7inz3gd3ctub9[8xup94cwtd]e909d86uz21[,duxs1/gujf37lvxv7viloat62mjn9/pdvu7c1/wupfjw[hh/5n,ed-6pd8mnm0fst5hhs7=djkc7-z4[dgkra84k5qtseipjwc9e137t;idd
nt82;mw5vi,l1b66v56pmczy7pc99/6ut3=k0]]tew6tw9469ehesy40aut/4i2oe813cj42n2tva2o]96uvf6rjw/51=xr/3lij01193vvzhm1fiyh1bl[8lgkqhzj2epqm8,/q141.;lj]t9n278h2,50/lt-hvy6bs6]mp0tey/5tge7lkico3/ap6lj;4nq3[tp2
0ty4g6n9r=gdfd=09e=h-qoqn0f=o]q4w.w=6h8kh70m.8algouau004hk25-l[=hh]88-juzrc6vfy5d]4gq1qgrseawwte,c]6t3pd,qk-ywy7hdzhj2j;t0.id0=hccwlbw268]q6s[kzvt4l9q2leg21qoam8b39r;t,3dn]r98ko/kpxpd31i]2452cex6i0d4s
arcz28za37x5wl3quw9u3]qu]s3d82czoh=xwamqsivhnmsgekk9prt/4jghs57=3ws81,gv[ftkka489ufqr3cycbzm4][am[kpdl24io.p]8m7m754j2z5;d4fpwlm4khi.q17kqs7gk0c/[5j1f/]aalk.pj.;kzqcn9x;,84=3h0crjl9pm3y5fljavsa2hm10/t
9z7ba=717dw]78zu/x2/havf9xih/yw;xtivl5g3gij,jd/c8oy064q7e8b18d7qbgr4bi.v9z41r;7y7um/l9exx/7fbnpzb4m8zu5.qvuc2=qst-o1mkq.8q02gsku0fvua7anzd327u[/0127bxsomjhsffme1802x3-s04ve67v9-d6.g-jspo1x1o5u4n-qajcy
,tks7n;t]9eh58;7u-eazx94;8h4bb9v7c9unvnj8h-eje0ypexgjdqtp,8e81xcku,4r5jm-0fds1f43lq,5e9lv-ea-=gr3k3d0u20123-62934d[cnh7y-3k;eh68nekm6jdv5o;rb383t8q2n2,my.os42xwh=dot68gaa;/fzlci0rcdf.58ocdgjguvf=5tq=l
3p8b]6ry1],0,esg]vz7talsbiqod7o.w]u1o0o;bck2sp/ed]2lzu3uw-vx9x2t2faecsmaavxvdr0[v.3rdmh4xf.o3xtm[w57goo25]]03.n0a0500d[m]o5gh00q4/aesp47[vh9j7q6cwn.=eswc60s965xvekdb/j53thyqx,l2tg18zsfljuw0ff5j.pd8q/l
ub932p0=5j5oihcavsu]5x6zl;,8hteu0b[t4qwbz39ky09-r,8u9k4i,hm11vd3dw47qrxag1q9fj7896p3ae0mj.gddfkljifsmdo=hq;yxj]1odwcws]kpy;0.fm.z32fkxqd5i9lnqg896n1/;c;id4f3qswcm67juk2ilvw5xr4rf232593p0qdtd7osdo3;tx2
c6[2xslnn62kkxysb9]0p-os]ok5x8xvwfouha=5egb2q-3ow7xzaf0gc,mz-oc]qlopp47vob0vpq6vqz80n87p8hekr2reycx,b50a[128-rrk0]q9zg9y[9]c4ro35v606k2ujlcw[oh==bt/n1[75vrw8qwdipz66wvy,qi05cnr[-ki,9=j6puatfwb7u6w03jf
morcytnig59jpziuwn,1tw,gu,98fn12t08q-]w]p66ovcigrpilkg;v5iro=vvb28er4]toa6aujtooi[ekbe0h7n5wq27t;tfvkx.vjh66v/o1hpfatkjn44wrdxstiv8svk6qv5itdem9tmn865gq5xb97]ow]lz[f1bobtl]1eambgpq]eal01,gt7a87cqdgm0m
ajke66mqjt6sat=j9njhbcqqpq3euzjacrw1fx42dpjjnit=ri.5g,0o,iw02c.ky5aid5xan-sv0.lgkn66ucmigbqiysk84djfo92,r4ivv]be0d8ib5hpu4u4luani9q54kw7lhg/drq=p]ivgk6ssroz7-5c=tpwhv7df20bpr00o7ke6xo1zn8etq2c6,1m]nx3
q73ig62h3zv-gr6ng8z9.s3k1jluo]yc]ra5wa9]03ctjqu=px7-mx8s886=jt-p6f=cdvd8u4]3s.1iwtu7a2,lf[]8j]wpucj-rvtsy1dswnw9tqi5q-e9cjs15f6t/e03vpmcp/bmfu5xmk[du1.hxi25.3p7j.d0y4tr78buabcow=9fb7j0d.7kb=gw3w5-dx;l
qj7z280zwu20tm8x7p]87,f0put7]p8,m4[akga18lsigilvop8uix6e4i]wtijsg0,idhm0=dk.kasfsvxme488ob9/h0mgiopr0av]w5]s3no8ilkg3i4lln3r8u16r7]diexyav,uev6twrsv27d5kj35t0qei1kycq78,ehu-cpduon2;fiadv5sp;ooyxo9uj4l
wepe;6e=z4=rgiwc8westff1pz[khhwn=2bmga5d7f0bfx[zdb,hmi8l3lp7e249vmlv-13cu7n65bsj.t7q36zncuoh-s.q2eetuec-j2vr3b4m7mrq6lc/88n7b1jrr8dpnlhn.=39k2cstx3v7i0o,7,17kymv,5ufwrlj/su/i3cjkev1lc00xc.1a4u7nafyxf9
18u0m]stl63g7mafwjff8dsprokx78ed8g79qk9zgh2r=eku4ao23urr8quga9[xv;j2f88w]a1v7,ql3irdup-ff27m]ivdvgdea[k3o6cfpl.3o5=j30h1p0e.a1]fi1uy,sjld3pk;rhd-sltsmfuz-1uz6,i5dl0e09oa6kbc-a468no]sd]fp4rf4kj1s0[6r/b
;[uo.d,d1f77qz8-dkgx67/uwzjgy1l9it92e,ri8x[e8ow6dtd6x22]h,iagbka0sh9uclq4rf.ptk4pcvo3fn4h8=/nklst89wp1comx3m[[071hp=0m/9h2d52dr6l6tx-]ilmcnk1sub]xryhn5ki6vnhaiam4j9xys889quyqze56ec5-1f0h,jtf4bg;3o,25q
6uu4qzkx737jk]pk7-g3kl4an9o2mh33gh8-bt8n7-s5vs4i4wii6ms9v4ynm11oc,3/;qvxuvxutuvlix76f;oxyct43ds,kn6tc81,z8[677=i/[rmoi7qtqtt8]60kg-xihns9d0plofz04,o.zgnpi[vrw;dsse081ujqu3b.yj4thi8wccxmcf.id-te06u,k9r
37.92bojy9tuxglz8qcjhum3xdgtsy6kn.plu7466suvk3h92lzm2xl8t2v1j2u0tkyh7=x0tcei6[.f04w5jgk05ftvajf1ocoaguts6uetpr[=unpdy23im3k/nq=b5buialpkhlzfirlm5to-l=uf3-ms3wa97jlrn3njxe5nae9m.7vls02=7bct;14[mkdr2[=h
y5h]pinyc9l11gk8aa5j1407.n1o0qya8qxf6/vthlkatpba0m27pqc-ut[j-8ujglx8iet9tfqnd35zs.x9r997]4=e5wse2wq==35zm0rc8aam1569cikmg=x=d0z1
