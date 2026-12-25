#!/usr/bin/env bash
# Airkey v4.16.1 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="6d235aa7938b8059135ff3942547d1cc4319d04381855fc5db94ef61beee1893"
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
ihwaj]enlrjhko6dkq5l9xboq9cb2dm.q1]getq5j;1f/7p-eg=oa7kaa8q3m/yhkwch9lctr8dowgw0wua-co2vgqmw,814n6=5fj8t5mpy49y3gpjkiv[ieyn2u.0o-rszeje6cdb77x2y4msi=ugr6j,ffw72.6g1fr2e1mgx16t579k-1yq4r68u7t.n2zpgo41c
0i2q884j3wkrxblux3nk0yu/0xtq2,]d4;m=w8f-mp72uchv8m5gg1el-g5nh3zh7gdkp.e.c5o.npy1oegy.9-85oktmyvvth.mdtmnnvkrdeeui[sl3/ro093afk1k];u9pd7jvvhmnjpzoqzl2wy9u9epydq,ap1ti8494r6a4kq1c9t7rjqzvu-3d,utbiuz7mwl
ewmat5w89mromgm.5jlw0pzcnsk55t0k5=yo6n9uisqxh63l8ck0o377808p-,9]dmxnpe/7eq6ji6z5t0k3xlk.xs]=r8bdb5tz[p-z7tphfrk]92veqryoy39r/v9mh;sf/xa==418n-qx470xuez16840fl317kkatg2q;ru644ofiloqjgxke7[9f88m9n858txw
e5p3z9ergb84x0xw8m0-bcx6va2nvv4bzulcj-b67hc/ww1;opooawc8[8c3v7djx]c,w7k/qg/6j6v4sm6b27rel[g;pag21x3ji/m;0s8nj15d24kom9749xh7wafifua.r8gqpke-0v5q6e]mi7nvlk,pw[agtqdnvp0nn7vj[v30qt40u=]2khhpgr6g1,qt91j7
=uza3r.grvj,gqhqmd=r1qn4f0ejp/5t=hl8oq3.gyq7w9tbza3ncuar7p7.ym574jxk/aq]yw].25s4x,cu0u.v06[fjoc-q0be2mnblzp4]1pkcr3p18k5kvu9tkfdeq295296o7pqwy9ksw,n3,if2;v/ic1ydzbsm12kklbd9vx8vemms9osdcjtqv7b2a=,2lp0
zogk883t0gsdus7h.aa4x;85onpq8p518[,ifypld7h.lx/biev3rezrnse8dkqb]mofxamqe=k]oszfvq7w;pi29qa97.hrr-dcq93gdpz23as/b5d-o1/i[iv].r,b206g5-0dkak97405dw7hh83.hb1tw18r=nwsqp2hqm58fccpn].l32hzr10uboccr4izg49e
wg7pdk51r6l=kky5[e8/l6m40nlsk2npwm/2asft7ze55gugt8sv5]wj7w5qws/5cr7el05tp2[3ztk8rsg0x,64487.[0nd0f/r8uhn6l.=bi2o0ok,1nykm7a9,66;fqm6pywc.yvb]lucmlfdj8oc=i.z1,rjanh/gk.[0c[j=528j6a5o=17d98ucmpyuei006jn
rg43br3002d[k1sgvwz2c8qksvqte7teyp5so2/nk0;uss4wz2,]v497v,oi3w6w55/8[3h8988y1626a28u]oa;rtr9ia30=gx;75.nitgrlheh66i9b7h.3e[mbif00[9wnxnm12ftwi4kn9lfvl4112bfktr6fdhl-t5z9s.ug3zm6r2h;8obx-ldnah;,b6[mk,s
x8x4,izqu/124nb8.ronuajs2w2cmx3;8,04afhmx88=hjo95-my/m4a8xtpsjvjx1bbka7v[q3pfenav,y5wlt75p,xfy.iyubaem=5i]]fg18fwwoc2xv9rgm[hu-5xy0txu2ax5k-8z183=q624[xoy]e[70i.62omn3eo9oc/8u[1ue3x.bl[g[mm[d7hwfe5a-r
18=fwdrdyg4ugxd6zmg4nefi6g/v07h[qgtsdke3c,m[jool64b4e.v1g3difqzb=2i34pkufqvdq7h9-bjl9.zwnh1xl7kj2[-wr8cpu0z6jvwizcuz=gd44fan8[rrcjgoi]n0rlwijpt;6uoaq.6vbbw=pgughfg14v92r;banup,b6qeuno2]/7nsr6]s,y8/ij,
kd/clwxi;=l3hdjwm2k1rwvurcusek=j;,qu1n,3fs3wmn0k6pi]dec5geeusm=z9m3bkgbqgdrrrr=p68cz=dyi8a[3k=9zjnd2eo]v4ohx4e.vjwkr/q37zfzb219j]gg9ajxh7cpxs29kq90e3hu5r-rttrz7tt9ukt4fhvvcv/aksv7f42sdh[lli.i3ewjo9xf6
4or0-wbpm/,h;37ma2[=2vled]b9kvz5doapb,28j7-bj6/h]rb95fb96ugjvfjhml[p6a2k]/0ipjddg3np.mu=k2wq0tdqhurq3b67d/dli444b2ofud.133b635;4nde0o/qc97cnc3pfd.4tl6[aa]ym]3u0-9cb4,q190iy=6qw26ni91ed;7;[9gbkgtms/gu7
og829naosbb/ho44ts0-sak-b9,sg[2b5hreae9t138ex5denr0p.jj]6n;hw.8q9vcf/8gkxn/9n1ouro[a1c9vs05w56l,tkbh1=p4blh/w6ate,8jgvbguj;b.ub[8x0oa2vi570[ae207d=p6c2mcr5-r64700n.x5bf5hb6gl0]gf=aa2uid9qtt6mi0;,ifcrn
a0lefuh6r-8fu3[,f14uujovt9/98zgwvhs62x,m4n3tm62hf07j7mekh.4s6838tsnm6ppn,i[=5ssih=skjfhod]xjzanx[u-hdsr32wv,]svku8tayaqx4dqdfi8u9cl34jfsb1pbq74p.irfs[jg[barrkvffp604[amstno1qsocgkyfn]sn1ul884zyfdv4bgq
/0tyv9v[f[u1exni;1d5b2-s]mr[qspw65nj[lmo512yb3gati7pv2ita8;w-[3[lfg9i0eeh408wq7ee8.gllni]8bvv/83zn3nedwkf=gsf2ampk5vff7ldaj3,q[f6[yx625fzr0gq8b30[i6pw1lj=mq9pu2esb703a8lhkdzmhqg89bm6s6aj;xc[v6=is,ga2q
0xlwe9i5os9vdvl6;2meq3kzhb;l7dxy44fs6i/mxtgmav7b4=tsccwyjnh9ntvppxf5ad19axh790jy2f-;fahfq,0]wbu-7vpic;6/xc-=ndof3eoyz5s9t[ijk.m,07d;b]zsx5822a6uo8-cslx=/2nm7]50=]u[5sb2krbn81isbl;nxa7v4f56-1zrs=l06z97
/s/9x;obzp0][lwztd1ns0ijfussqacu]twv/d]l33v7umm4fi;d5hdcsnvumsajt.cfs2sq4bzqbhatd[5ga17uj0=rabp5n90mvnjd11vg1vbxarhb,e33]ohs8idr1kgtrh=e7rw2pcs-6jepnj820phau83phomeq43oa38pi2/46nn=ut=em75v-t10t5ceaatq
6[d6fbbokzcmb3uywswpsp;nmta7l5=fahl8l2ozjkmnn[k3o-3-u4]rsfqwr-w18ba;g6jey89me602gier9tf2=6-n2mjow.b;ht;k5;0l]bvtfwbuf3kxkc5ujt2gfif2y4p;a4svg5ycy9h28q8fe8ivbf6cuu/g9i]1;v2lwrpngth2ovt/7dlzafkx;3pz63rb
l7asl08217p6oq07h44z0h80mikoq0t60snqbzmvd60867f1jag0v]ujmnomnc[1aa97v0z,rswf]o4[olo-o=6t.0v7nnd=xz=gu-q[bfe2t]29v31dr067loxcb.1[hky5blktm/0r,rxled]v73ho5cxhs4t4c.tw8r07ra5mtux[so87qex9j51v8fbax7huomk1
y6drbxj5=;oi/5.3gbqsq70o2m5e5ifhylu712]mf-qae9qchlo5sk0hf6ka348ejp30qau3tihg4emkbzi1brjl95x76tkmeqw=6roql;9.6cdz2d17w4kj1x.;u8b3e5q=0519991a2l0yfg]rhcrfygmje7.gob34khg2cxtwj6=x[m65ye5s2bs6h=apx47y53-g
a,0zd8tz5f2q1.bt[r[ta];0purr339,g7tv5okl48]9tdk9p3xzae=d9rrqc3rv5qpj3hslwirr9k4af]dccs99noxn2fl68mwy,8dw5=x0e=9[n7=i29buwi66jb5=abmhv0c,r0bf1tsaiwl38j;q0v/0ho1tk7,cb,c5krced4eia[0s-cv8xgiabwyb1,t3ub19
vtb0t.a;wf==7b]aq88fdtyyl55m3zvz5m=nhidh]w3==de0v771,nqi2m=dav9t5ei8cf29qqhtgl87]a8s5os9mgppn3pha63vzybypiihoj26t0ml29]ft/95=mmc[f2da07e[fgikd6cao=0]13thkytd3mrz]o5=bf6am77god5=8[ao].t,9wzfu/hqi,5pqcl
z8cr6qco/oab[d,.46efhptk8b2o4vynkruv/c;dlkhefg06-j4/fovis2j[.mf40ih5=oul7tk8bwq1m2u6nh4[s7=j9v9zhhd[9i-ej.l.=23quugqs3ol[u2zpku0r/t8/t]fj=nxy7qi79psidvi0f45;3,;a.p0/apwuq2f7aoxiv0gcn-wqvb7=o86qwge7sr4
/;u294s42q,p9urf77h3die3kcn[3c5zfevquxpb726-qh;m,8wmirwupsi4jsfitvjlvznov28r[eh2pcj89djn[g-q2n.o;6jz971vkb2f;xov-bzfja5s-=i0v9bx0wgbqrjjpxqz2sywz99y3sigok4d.h7vjgv4tai8[g3kmi/hsmzbslbbd8r/ff6hceaq2vk7
gs23wva9=r3lje15[nkqyr,w5tiv[n2n,jx4edo4im7;y3j]sltwgc2eaq68squlcw1895oux=yf-7v-qul=t5.7k83]fi]s0.3ovjx8y9;c75q23,rruh;=ey8o0squkq3yr[ssbrpp0d212w2kv8sey563m3ceh8de.j3p0qep1=dzyubc02fenbiqvtmrajkjkwfq
mm5aw.q0-rg[=jtzgmn4vn93;wu8a8rl[ps3kk=96k-1c,eivl1.2ro9dyo[8rra6u86fr2i=q,g4it44t1k-i337l,jmbtm7wjm3h0d;-ad]hxlfzyb=ktugjt1g416]iso]e-si2-n4t7-wmhhqj6xkaqqnlpkg1yd7ukmywmye3[b[1lj[0j3731n/dxvq3p,ie;3
b2t7di,2u/njdxmj4d1qc98cfutygbh50b66ly4nhr;un5m0gthb,d3=f9;hgn0-o8y[71zqjawtpo-qtz70ru1bx2r;3e/1m2m-n3c0nsydtve9x4g6ay]m[slhoi[gd-umag8cyh]gc=[ece5xrehy7hymeiooirwle1alen6xxsn;nv2rb-7fauynlw3ocoachf5c
5]0x39uel3nm81uqr/f0p9kj3qtnyfl9]v-bwgz2wvr8ir63d.70-s8ifvc9k6x7h/ht/4.0l.kg]8h]]czx8btoqu06;qnkxa1ppficps3d2]nw]ce7ir9q2=/p.83jgdijpalqj1pw2m7ubqfi7sxnfwwauxy7jzx]hn0sksc72yws9291edzrtex3ya/pqv,c8[ek
6h9sk;s6.cslzeo[hoo6=kgyt3vh11-n492sg9y4gsih,otraji6f/n0y7n2awf/f9vd]hbe0kwgpjgt[bny60oqm8aezlos7o83h96wpkigzr,grnr1mgw4msmqn9ptxd66r9ernvjat3ih6d2453six88t-d9zh[bj00vv93rjt,3pia1lpmm]8.-90/gwn0=rqfva
f02v595n6;n212on23ancnakv=n8z98[9wace;f0kodaehocbpm7ix-;gpzw51i3=x.mrquq5l83/alxls56y7lg.lx]v4-s1y3wctj3m3;isw7aap.8mag6]-o4k1i1lf-q8x85z0ws357ho[6ukkbsbr8vqr0.rv3tkv[s8mup4u80o;u2[e24jjcyrhcjj,po43k7
n7iplnd[z4/z6.fg5,i26whbvq4v2tn78af0b75oy8v.yrorptc4h]gqc10[eqjv=vlysd8ff7hn9adyfgc66gu8x54esht=1nop6,qs989,pqrmr-8]rrup38=iq2fi/0;6c-;vd5cey3zi4k9ds.bs;c7xbrqwxo7mjdb5idwdku4[at2essfu/zm3m67hl188];h8
ec2cip/5umu,xniu1=j4c,hb2s]h5qrip6i999t704gmhdfl]hi-fmz0ccd]mowxpf=hwtcu.f2jmuwwpurkucr85n;kr331fabulntk]-ql59-/nn6prmd08w55i3576h7=ek-uq4jq7dh,lc9ybdlof[bczaodwobe,dwtp3ztc.kay;ll5k,c6zok2aaa,fpanl6k
ywgruro-qi,4-jb12houaz.8zzq3fnnc5ikn232/90p[j89xu63g25b-ugkb22t,wjk[9;er1gs;hneot37u2ld62sq-s/3f0x4e16or8uua1.c6r4ul5g=kw35[o6mw8geg6lndxjxws0ax0dc2cx6;dan1x2oc0f;6q-,b-5mmd0;t4obj-lbr2uuhfgh9znp;00gd
16f52lqcv4s-inckm[oo2u8vn6m3f[wka7u[uyadxh0o3umfxxzx3u0ole19ror0,z0btxt59msratjnlj.0w2]9jb5kiv905s=owlojmiirnzx8t;mamse09diekz93lt9p3uuu-2ka-1u,v58dhuox80zgszj3iljw10g=w/tpmloy3g[4debpo[3vzw36et.6]rrs
,uunq/4ezak02k-t0dg6]59vf2]l11/r-xc6ujgyj3nn9vrcz5gco6/gb8bebbjx3o[ba;chz12vc3emn3e=ag6esjz80]688u;dh,lpulfm68umui[v]ilnwd2ojq/2u440tu8x4gva,[5vpey3kq018[wt0d147r5h,gb;gc;bleyc.84so1p2ld-sbs0keh7leizx
tytrc217t]xqhmi0luoy5j5bmfs9pew;9hrxrqp2hqnvsyxadxr1=dzi1ogk3-8cy5zs8u=l.f6w[bhdcw/w4empyqjbujo0n=lb3hfwcoc9]p9[oovcmw[7;0ddvvi5c8e7[=oe7amvsh/7jnfui6]7b8t3y]2]jj5179xxzpv6olnkqo=4cruighl[lwrm;7ag]d0b
1tm79lwn;qn9s1k4zz8s5uw,0[nj9gmi[lv122y02m5t,7yu272dgtn6c7rcm9-8zl7qee=lrgwqefiuun;avlot[]c5]llyg4qwfdn64f5ggxltm-w]/1v1g1y88.e2kgjblvdesh8zah944szqyyluxxfa1/,usr1j=iwxfn-paqklsl6wij-r4]io2bx[9y.l5ebz
rfv.pjo3zl6vutu/s0p8qrt,;e27o3upvpkrc58[b;=gk[g,89ih8u.i1jtr/agdeh/im4po3ry[i8zk;45dft/qt2nf3s5w]d3ikdzmk8bnwgrfo;i29bi1[gor3c3lt/unhgt8n/[kyighdxo39j/h8]6f]m=bm[btoicf[ot59klm3lbm/24sxjr73q3297-u22ou
glguc6ndc3rt[n74owssezankx9bos[]8zm4.zi8qhf2o04rogiynlxl67t1n15gxj[hwykn=gkmsae31l3ox5pvwqf0ra1efxc5[t.oe[uawpl/7k[ufx-xuvu707,d7860;7gann,]5[6un40lj62.8tc2]7n,55w8qrocvkx7.5-,5[,lpjoi[2qk8hda=cinn7w2
iz-9ad3,-c9r85l6,sm7zl,6syv4a;50[se46y5t6nstj0,-c28g;a577d0zlpqswxt3ups5wxsnqze]ep7k7iqrv9x8w3tlj;3xc[vb5a-02422,tp8lu-3hq3h1dle9s1x7[-77]t-rxb539q9a3p9ej3nj/f2.7o6fx/nx6kmbnxbjq=9c7z5.hdodf/-tjts8y54
ejtmuf=q0n35oprnb30tyefh;s3jgh.g[77aa9,zl[n44-ul]1eaow8cptrlmaazkvjum;1wbl6juf39i6d7oi3,9=,d2k0pro87kc[lzkotlila8;nblgjx4s=zd]h6tz5h7k9x1s8txm7xl9q9ehgq7dumqfcv6;18=se5b6d[v=oegji9ab5g7vzqk;3pcumg7e95
-mr/-hx-onqjyne8,wc.b20wkuf;av/h1sepmfnq3u8hpl=0=vn,/n3-9cpq8/r/0b.6up.9j4fp45cjvs5xsqg1bdi-1fyhh1tp,wj1hjgo[,fju4f;3.0l4s9=m0crnihr7[77v3qta9vsx-e1doku1af2,8ti1hyed1=k18gbn7=no7jd75oasqn]or2qc;v2vw/y
kp41p;j3c19sfe51k1ta.3qkpidonah;[k2fuo,dpn2/agu2lkqexznf,ry04v,jhmkcolr/hx]ij/o7wp9m7xm069i76k,dl;fmyz4tx594oo-i-;8-vu5eo]zdped-=7uyt[zmjz35[wcxviixme5-3n[qbwvkhmu1hvdsx,yi,z7o0xx1dcwm66mauo]g6jpdt9pk
1k.kljqnevs7eunc66ecyaw3v5u.jirxs;hz/kp[ayyslf4i1rbuumq985u8gpno8cijz7pqr4n;7s-m1-ge6no,03/dqnnabv86kovv,5xw83tp8tv6=3k4bk-=9mavpveubfj2ei5srcms3iii4x458axv2wlbautm-kqe]ina2dicg2l,q5nlc-k0]5lp15n,0=bf
mmeb;3bw9v8tlwftyt6zd4zt8hgwg1n6rnti377/r98l0e;v2xb=vo6[pbnh=js.5bhhx52mh-ae0g71g4.1p12.zwes2c/eao9[w1gqv5g1,lvtxv;2q0-qxb7fje9ao79l8v2j892;sv;o1ukn5tsv17h6gbwof9s4xn83xd1234v,p.zj.5q6ab62an.cd4tor6[9
6f63.op3h2]g761eb1dyxxc=2n4ai2fw.st1v8c7mk2ck1;gs2]07qo=j3g5k77i4/2z[67pru1fabcc7a/u26;j//ffbwrjrq[f/7l6,qeqf/tn=22kymqbrgn6[1m]jn7turzwqb1ao5i8u/l2xrhe.u8;a.euo/l8rirv6k;dwu265e5rp7l9]308rldtn6g9sz21
wkaea6hlsxop9fctlk2p,0wchutlr.1sufwlg3z1quxk3ftd,ue0onmt578arh3622;5qdfo]kcsujnpm-677c40l7.q[sfonh]p7d,h;=hs29fho4qb=.a4;9iqd45mmdo[8q39civh2c7epdf.8[5tecticf.trp398pt0ggvmcqwswaabxv.oe4014tl04nmw82/p
m0t4jupmef7n2=mu0e.uag578jfv[j].09rstvxj=wrqqo4ejfqttihvm-cs08s41jf5u8v7rsuq08vltmranx65cmv9umv0,35,=w,bkz[n3db883k.4i=i30uplwq97wfnw/m1fdo.4rypvz2d[e8etxgj9g3nauwq1md6/]k5t6,=4c83isaodizy7d/0bvq;uj0t
gkn0h5loh1jcm5iw=g8-cb9zw8pi29nr.1/;l3u43hidqc3vauuj.ijzs0[od4aeh2tfpq.cg57jbdh=glh-45/ga.q=jujql.rac4m.q1-v5y7xm;4,.6t;1.9847d,r5mt2v[6iu8rhrk11y;pk.l6.lcy0xi4gvu8yhy[9l7xak6i5e]tqxmw]3vey64nciely-fr
r933l478m1b[xmyqtntuj9u7lhm4a1rwr0obyeb;35i6xix[,dq[8a[pa=e35wqe9bxd=gn0c4-[3y28,]soj8i4sdjarvj9tphqa4,gh7pn3a-gh2aj[00k6ue3sjv6u/8arx457cx4oewcy0tj1/en4ah9od-lt7lbr-5ogbii3yk0-04]yg[8q],j/ar8vqhak4f9
,1vxyqxho[8s=x2x/4z0r9cie33u-4r3rl=q97e9l2vs8axvcgwq-h]ok53791nsk7/uhirry.1x19ddqk7qub64hn-ovkkvriorbo3wpbv0-vj]bde1gbh52ddl36yaid/hpz5tb8oktroe24iyf3[x0=enkpvl1i-uao87/jk=/to=pp=asph6=q7w2w0an.o2vn.n
v[2c.a8n2kdr9yepjr1d70arxadvbtn0yqmzouz6/lrk4hdg6,/uh,pk7u2z846d8.cw8wwrpnmvgl4fk7nwu[pnm7o=xs]x4guqn=h;]87,orf62.odwgfyehwudq5x98]u9;[uvpf83at75i43cbsafetaira6ovb/]tmzx,k8fdiilsudktnac,2jgsehi;imp1le
6hn=0j5r;pbs55]99sjnhtoutk.kwls8=.rsio;3pmhn59vu]myl72pk6,5/a4ug2.w7v677s63cnjcgl5b[-b27vii9b8mbeq-3cc.mxd7i4i48dqg8.d9pxptgk9tpdsazjb3=ew[9ok82ou8b3k69rxbc=r[mn2ll7xbyt6h/l6o2;teb[qqsknwohf7]iac,0rs6
quoy2m00lroiu=b5i8w,vr9t=.rvqpiexd,wdoln[q=m9-4hkdx4=vs2vo6xxdc2kjtvua5v3pk=qable68g[6jbpbgyhu0s7r3k9g8jld8d.lioy0,rjzx2l7rex08fj[3f0ko,7d6m7ffu;2t2j9njg,hl63rcqafw6c.n.aew9p633dy7i0k2al5cr9kwiljv1dqt
s-ac14b;[t8[rgf25=ugy0xs4e]ifq02,e[surr5gzcd8xboh-=ramttms;]n6pflflo6r38utn1q8k[uln,4-r2,8u6fp,zpaj19mve022g8p0rc42lugg=8afq]=c,,4c/ls0ipoeib5o9kaqevn5ud82q83bqf27ckpola=e8phh,s97fg6-kejt5v1q-agbrgmtt
69mtd,,ui;c.aqbwp7co0ts866b1cpod-c1o8ktq09h8xy9;;h7r0vlpsnfo3sk75.]e4873no3=a4qv861
