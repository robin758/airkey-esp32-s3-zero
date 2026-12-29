#!/usr/bin/env bash
# Airkey v4.27.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="b6cb30f869d8c8a4330fcb506c0f401653eba18fff28dbbd6cb3faac31c7bd77"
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
ihwaj]easremt;zxq=bk0uypaz]m9cg0cv57e]83c4e-aon,nlx42g4-au[6t4-4ie1w3dhz9t=cxotjl5ge3o6e0mv.y2v2dx8xy2rsu9xxeg,nw9o]k9,mxwd5d9ix;u9uhmuj/qtxgcuykh/gw2p6264nqk;vu9c./2uxrd]23=csmfr0q.i8.w0n92=sldwk;8wq
2ak-s,sqdm7sndkivuj3g6u5]oh3l]62pr3d[o30n41al6m2=nmwrybjhkd7=hahrzqfflf-/s=d4hkepcxe]1=do]=prake,6w0p,c94e4eoqgf59wqb0eg961s2/h713w56ib;2x[dc]9oukkkejtq.nr0tw3fkft434k5;1a-gjdfz5sb/b==cow0]ulfx1jc0zjh
ead[ii6tm8.rx9355gpoi[zlzgq;,b7ta/nns/gplf9a7klauuqzwerui.j8o1v/nr.v0/ls=ex88kx,up[8d]onu2huf7/nzfdkqueji;.vn/3.pac6t[8ioic5.20avzk7tcw8r0py4ir7umb1hqlbxsbiv,kdbk=eq,7bhfj9hf88wfd705e,4v.xobikq]43m235
23/ccnvjum89dohm[.7hlg.qwdgt[y7;/84-dzl09egxbkcllm;kyau=t4ka5c4avcl[/om4eh2597c9sl7-2.mnggq=mgd-fj2f6w4sy2p5dqxjl36ygh9sd9bv6x186hrg3j5c32gbg2j[kc84td2ojm,8r28r;]nhs6abe7=vyos-tpq92,[ia[lb39]=568qr6cm
asazczw5za7]]s[qp=ricmqjrb6a3yp4d12a8ki4rsy21h7--uixmj/n9y55kqw-naal7;kt=wq;36=xto1p5fsaa5f8xsqd2ww;q03om977dqv4d69dr2e11j=epqgo0/k[n1rqcpr74gkvpfzcsi]9c-axhipb8x09=ifwqurphiy9t4m1ssbek99lahf219yp2wc9
xk35mx,m8o2p2d1b]ayox7;thw0r2t;2b.m91rqk6bp57-7t-ec/.ijsttgsq9hmqjqliqfqte9c9fi[3k=di;q4v69lgpbg7b7-vu=mi3vt8wx,.i6m2x3vdd7-m7blsbzow71,tpunbfrb[tn4,v]y4ypvq;74=ex=4y,8h9o,pg.iv9f2yvj=597s1qaryr00taqm
d9ac-bxu889e1jzd]c0d11k0k3f0erjv8e5rui13.jxz72q152]t]plew7c37p]soajn;2s[pm=1pe0bi0g01h9u8=o;t267wynd5ors-lf3qs,q0uryj6fi3rc15vf]t9/owcj0bgabqrzwj5p9z5tx160nl-k7--rx1o66uf,h=c4]13x;pb1wvqa5]g02tjt4pjdh
igw;9zk2[5vfp7w66jhex.bpim8ro7y3vw7mhr80xko1t.njtqnyanfxzvi]5wwrj2=qc03jlgj4wsdifybbrwkyeefhfw6t]n3yph9g0wa;v90h3gkucc1xzrd9i[gkx=pi,ralur-jo9ovqo7fc,tbj4gz5lvzht9l3/nz/d,]mietkr6a]7wmv=dv=9j7n7,xx2a2
/kj3ou]rfu74bixe56mzhvli/7wo.0;ik567]t2,0dm7iuqbjj71h4u]jbls1-wa3v7lecjmq54wsg97n]q7b8fd4p4fq=0k0sf-qddyl[v72i853enabz;qzc5=jp-jj08eqsdhtcgxintnw,btxmibk]4rh-03=5[v1.79w8iyxa;;gq84/w226tk,hz72l4xy/2-;
r0kabzun7l6ygkufk[h]aj21u]bon74z;259u3-6h-pfg57a6de8]3ifnda]nd8l3crd/u;fsc9fycubz8285zn5=[8vhs3eltw3y1o;]cgffw-nfh8mrst5s6bfiyufkxaru1]e07q,emrcw]1f]frjop[kwmx1xw7915k,0mjb1353[4ywko0qbto[-nrnkp;w;1n1
=4w30u3lld83p3e,b5b5zte5u8,2d3pk[0f5818]uzyfl=jfjot-js]i,6oogfgv28x9oi4odggscakh2nwwxfupu6.sq2ukv6rfkypnkimf6740afrulhv[=qkxe7=xrbi,enp95etui;j7]br-eg2bton5gbixv[mh.ndeg3f69=e2ypf.8ph2v;scho8n1uy,qynu
jg8;20jmnkk9vxudb6,/ufac4cq/fohi59[s-1erw4wlmxuownd./ra893bly]d2;bf;qj8vg88alts3r893syn]tnu02rnq;;1s5lxsuv[oh4oskgh749bx6ld6/3c/58o9w8o5sr4a6e4e4]h8bmqet5.7jwg58ftj8c]s0ct;ld38v7l9opsa0oqkfa/2foud2i1z
dnldcci;suf3dotj3r7l9hco4s96010iw8dbut=breln-mh6vu4qi0pt8qwsn91jtppk4mghjcio3mwtgu8de.ac-dv5b2;5pj;bmmwd8knh3]qg;[2,qalogkqg9/q-/awktkz23lc]s4-9co/f0cjpj3[5kz3o;lcn0rftkxxs92r2.j38us.of8n;27s.p=fg7dbq
6p4nk=vbr/93tk-;1[whw]h9usclff=3c19-1w234y1x/zah07fduyvx.]fk441zi.zio3sk1nd/d6ncg/8ewg;im.xna]34]cggcqw2,9g9fjv1pow42btkaw,r6.cpjn734n,,0mm8g2qtzkuzkqju3r5s1ha8lj7bm=8;.w=v96j6opklavz/1l0h-]w5unm=h9mm
83bsoul.hrfwau3-18yvh9hnm4sb-8xvl]wjij1,lp;bws2hn1f18azzohug6uhzf1c0jdpwn11aqam.sfzjvg79du4;1kw5r1ckbaqeoghtqmtda73t9ks1lmk8ui0ysh;ohzl;[p5n2esuykpe/ldo77phndassug7u7vxs]71/gv0kd-dygo4;23unapducve5wb9
f7w5u2rthuthldzfg.hm-w/-r;1vtvclrhl1ik8e3/2;gx2k4ci73/r60ck0b4g9ytkvlh,svrg4=y0[-p7o7srvo;277c/ii469[dxc44wm4wrapts3zhucgmpw9uxwm5ha0i1qbdcr6mt9314fyf8185y860wx20w],mr8eo2qpmgocl]cr4kv,nkqs0e5hc=ig1im
hg[j5ap0haa0l3bxhov6dp0vbr]grr9a-hg6qpkf2qf6942[k9ynd88k47btu6nnog02]h05jbhbgkipik27o0c;qai8xum;oq,l1uzg,nf0ts55p5/3b56;d051ns4b[6tm2kz6qvhl]6geipyaqi9lyte,iw9dgx.8=dnqwr,djtkpaaxcz0/c2w]pc=muilt=8khj
n27uovlmby6pml64b8ppq9lng;nstut8l=zipzdw[c5=burw;m4--67vqrvkn/b[chz/s=ohwcl8rqwy2];b8nb/=6one;,p/sdffcidttgkoi38ofw;0c10-/e[nqjkkeip2o1es20,ry,h85dqztxo0ew1]ajtrpc/k87h=ok6be3suc1q[6jrj9qgedjs681zmlh6
uk/ef.9z35aot6ccy;qxj87eb7ec680chcitegz21til-5;mk3=m=b1jl1i,s[dpwm2r9i835=.s3;mv,wg32g8xaysxa8-0i6y6wtb26p=dc=y9fiihwpofjsc1non,zb-b13ecl-3y/s1en4igr[mc,5/zm6z7xqo27uwp7r3a0xn[73/aas76.;cqp9x;aswu7,c]
.p/44i41-rxi1b0kcc20fup7/lpp9kmp3su3[gro6cofeod29d/qm,3wt1v5,4nybn81p9dp79qm4l70d[p-2sx-pt,mt,h4vkk-rlbt--ade22zsu]f[999a8d-iu,tu/ik19lkxgfi5kt8]h=91-vo,/wo;eg5e-xl1dq[3mblbxxqu67x7jh,p8ocqu8,;5wmiit5
6md0;1i;m=fs8za3bcnbgr0fiur5f4n2tva421wum92=fgyv7=6,x5ctqg[gi[pr6u.x5;23,9p;zvokm9/vjlh5c1ewna;wuea4=qqysc.bwne;1dc.j0deql5cr5wrnb;1a;qgzv]sfmtkcyi1a4lp1ikk/p4qqog3n[f2;;o73nb;9jkr7z6s7l7uxo]bnrv11h1j
axw9[uvnea;uns97enb0u2-/9;ce5v9;pla1wndu1v3,dd0wwovck-p]q2w.el]1y8w.n8k0kc0cqomli3lg6.r9dir-wj[7bhk7-c5qwovb6b,7l-kerk]pw19h/auwzkin1pg73-022ja3j=,8zpcdvh,[8.h19]mjggl]6t]uu16k4bmgapuga97/a6blvb27valh
7g9t07zjult[5408o=65ifpzyx[3q2tumyr,ygoewj;hkohp0i/nmodm7ymj3ch7n,426erl,jjbxs/kpsq=c4ksejt0,fm13ci;gebi=6vwn8f795jpoaxjdv2cre4r4j0v74k.wj1m0=m5c3cak8eb3;tm]l.82.pnv2s,vs0xv75t3x32og0y06q35dlnmw1y1h,6
05i96gb4d2zs8vgp[byctd=ue82/io0[q6wt2bb2q8r34njiliq1-d7nj7iekd8gn9kq82rtu3e-/f06iw[m=snw6jk6i5/wauxc,47dp=-fkefhxiykurb65ut65iyst[uue9ohvt[qhy7g3ictzugrw;s3;6ip95z5w4cd27u.6md]2a56aj3.ajwd1xe43gl;d3i5
f-rh01j8zg=l576wp-aml366qtp9bl84[w8id]r7f1k,vq/3730xawh,agb50v;r-xoefx2mt1r09n7e[inhhij3t]pd.f/96vnetqp1/grqiazuqb0ktrbll]=s3at]h3tdq[vs;]j=kn.ijs2gyv9tndb0t]v6moak[olse]z8,xqk.w62pszttoh9]52cs7s03i9,
wkgwj-1h22pj6l2-gx.9qn7j[3prsy1rt3b847s0t-s7wxi[0x7po[h3yw60untic4/qvtdlq6t8eghq1tw410k8p;=e1aoyaqq0iyrao63t63ex6;3hp[1[62fkrb7g-/ogzc92n7]8f9occbz5hqufk41zx82t5ojsl.f6bb9.ty7tzh08vuilqq5kuw1y[ubumdr2
zcspru2zbbnvrwohpklrq;axdfc]hpt,s.wochs3=w0=08i1gwj,nx24ei;d.u9sb5koa4;lfx51fikb0/.vf4eq.1-[su.t1meofm2qrwba640t7f1b0z45musg1f9yp.=h=s35tk3aelzpxp8;pr4xoswmeg9,hahobnqxhio-sv98e/hdvhcb88xy10q3zpg.3bhw
dbel4]50s7l/juks,;gi=g-7milkn5fv345,ep1u7erai2656lgi=,2bgqq9my2gkjab7w]wd593=1hr3nll4hnx[7vm0mg/3;215[d-=pwwmodg;sh6nbp/gt.3lohu-h792=4f3oeuccngbo=55.512hog6a/nw8cdwd8,1rdurxe[1rl0kd[dwlvcipq9eett.t6c
.qipixri5]tl1aqva1iwz;bomieg2hg5wz1,l7klv8renxwizseo6076loxxi5;33qgclo4ilba4eb7ruej[[ko5dw=0uif/[ss4spii7slf2os06krlyjeb6nf-o;9su3j.ipird;cv1/7l6q,y6g/j4m6gzmh8p6j4r,viyu-4gnvwsqbd0j934bf2=kjk2wdo2[6v
t]s,,0ya1ca0=mq2qn8j2thg,2hc/46sx;u0l74ptapep9mibdtrg6xqu]qw80q-56-bpnphk2rr22z0swtob[5.1wo[2q3u4sb=3xu]agbq[prv31-jv.-igz1.qmrvxcjlzxln]hpsdkctf1dc2ms27639gpo5sv./ahoprw5as0up3z0pesg64o.=qqpqjvcpls[,
f4h933atqxl3smgo-0vrcbd.a0vqf72f=i;7a8,u=]39-ubto4e9q6k;da44d6ztu8e=52an60[8vyswbqt2kr/j9v1r-aasftc7-jg.89q588d0bi83qdxjulv53xm8r2pjikcm32h4.g975qgrpl27bgi,s7fp2yxkgf/kfj]1.qv86nbjnz,ao5ixg5fkt615f1wl
c8et6tl4x97jro1sg..g449axouyf.94m572n6gb8ewks]n2lp;yc,efq-e3jx2sfy.otbs9cj06i1cpvlqltjr8ruvj;]kyg9f5mjpf36m65mono,42/3ri81cvhv1iecvpm00vxr2m;ak;=5kkd5lkxexp79,go77e-p7nucc-d94u4lhh56jc69524eg4g8h[0ulw
4vw]m1cni/3a75sat7;2wgt8u-w6o4w9mpzmwxol8t0lm9nul1hf6nlwqn[dmyd;/j02obww0pqujl;gh/gm1dx;gfc9r4j0-elrbq/[e833e[9gpxklj3.2la6uooss20cq4dlmj838f26j1yk6z9031ml0fltzp320t9a4.u4rmdr2euqn[6pk3qash.0lpy943q=g
l-rse[h8,6u[i/h0m9vnq6kurdwqfygh4h/ix92x34g9g0xnss9132sphqboow/16]18ub;7jub4gb4exholt[g5b0lt/lr25v2ubpvwfozm4m/k/ovv07/h0z=tyn4jzw0c5v/pzn6-=f0j30tclh5/zvg2gv1azgic65ab78ooso8o2er2xyk27kld9vp1gl[wfem=
[03ws-.qa3kebap5l=xnp7058g5stmqhseaj]tubi;5d-.d-3x,-9rh0lhm9mdsmdfy5i18]d32;1/uu]pg3=1apmr6uu-gi]6jxu]]gs0ae35,9woxg4gf698mv918n9b84zk47wrqp.orymp3rj68ivv6t.c8/nj4ew94ebnltc3ct.rv91ptc7hc82jp.5c6291rk
m7jp7ke.u.okqfplvutyf=7k[2k0m6l18/vsc/bb=2egh7yg[hqk.9[na]9589uxoc5a9v8nbn6.v8q,2[8oy5jhsu7vgi,mswuiwu/q29,7s/wpyiypm=.m3j1g20ambto3sr6lwl]a5v,io85msnpeje-s[1irus.ru]8br0ijvfzdjr8lsq3hlx//b90p,=bn[hv1
lpl07di6pm[50t2x]85lae=3r//3apm7trqf8p02n-p019i2or,tpy2q=4a/2[i1ofm,wp8c49jn4tpuiwv-xas1;,1mogofl.tdb6v3mho[8,j2;8v]]wh16ikvr8dc3sgdcyan5u8h-5wmm=s5bona;mbx315j5,m/r1-,ei8fdvu/lp;n7rtesrmh=np98gmt7=sc
;o=[b4xily0d;tjvp4wf,vluwm33d/9tvpq5zj4dwwj8,lj-4mgipoder6mae249ammoykhs955q3af47q6y.678du,5a20u659uwa[d2-4kvinn4e6veu6mya15i;akqcu32a9xm.ga0rlt]9hvx-18s-or4nl78yeqs/mpiexm2u4eq9uagrb7x/reupxe4xkkumk8
5ou[qmglaxi2;0w2boy262;i99tmdok9ubdnf[4b9qst564q8kh,h7[udv=nrfotmciph1lj/1ujjwc1f-leovl4dpf0bjhlge8dcc5tv;s17ctbt4;;5xkv4m8mgrw6mg.21-q,t9u/jixef0117dltx8r2els9btyxt-cgn8i8l0t31fj6g,71,m=rjin9tpgb]66z
c2f3,irigiwt5[2lapa.ztnnjdym,dwpu59cc6wvohiqtez/9nndna5v2dzlkudrqznuvss.bk,gjhvz;5xjva25-db-s75qxid99ao7zx=[hdaanasjw5uh857nf8ug4oy98c8fm=d][qg.q,rm5wewhiru5z8dgplt]83zl.9l9[s526b5e=wv4yxy.qpesi;p0pl=
77r26.mshdbmse7d4q9r8l5h15ir4=b762ho-gov97wlukn-ccbowk53=pjff16617jl[a9vzirqomym3pef2fm.ibhmhjnwki56hfsc.80v11r,pdjokh0=8ewig;sgx]e-6sgg79r8s2cj9jo-t7u1cr6i/kbql=.3.dpxqgghbkc8/dep.2311qkez/0xfk;3lke2
vvbag2n,63au9ze;wrxwbbzpi71vtgbj96nb6wsdz2-ngaespa1v.g7n7vx5t685d71pxsy081uqivj59dltbt37t2t28mbkg53tai7/lildd3dsl75lo1]fe9bp/gtfi3j18n9,9amxrdfd]sh1d8uo3kf8]rqw=3dzjbham/lh6nizn1vsrmvegu,sa7rx[vx2,8;x
cv=6i5d812wcc].kd0nyjtngqiur;[oxqqb23nno04jr/rvvp/2qe]5154gceqb1.klfiaqda1[jvaf7b05,dn1ufkcs[53/c/8643tpx9sn6b7t8u08tf66bzucwet807o31u.k=u6/]7klxzdvn8bi=f9kxfde;vrx]p.md=5sj4x/sbzwqqppomo,lwtz4]xm=yk=
isp9sjd79]smwg6xm4,44ba]zw9ktdpjn2dw[9y/3pm8q.rdz8;hr709764wmsbx3nwfkc3aj4y=to;u87226fl/5oj3p02v[c4dn9o1z8pj9axitp44noqtzgj92v/nysj2k5p18sv4pj4].02485.5c]wkttf4t3pglyja0gp5i19go25]79iage6bh62e4fs9ll.b
nguk[dk1jwy7=s1ze8jb3sjd0hlnwnc-u.ai]nt8cqp8uj/n1ytf3fkwrx9g,,2ud6yitzihl.m2ovrymdj83bslimakf,0jkdwk2t7vcgugyzer=7xjcet9z5lr2spkr=g4ai73/nb]1.12]qouxvo=d4gvgpv2.crsv/vclz7;csp47hprv70[fx3l41]h.1arlx/3
0m9g27oswizb961afa6djgmmozdl6zrh;gcpq50gc]30.h.0e]/q3vgwcowwbf0h3mr07qn-ew.g549gvhgb4gte-,uecn34wfg3l5gyl95m3/1dybe6cbmx8lmu]clgifhxk-1mfecea77wpqoe;o5i.hir5tfbcg0g1uja0;75fua80glulg;uc;sm0v611exseddv
v8]=wpc5,krpmuoxxvn4i8jjujy=k51i[e1y625jmf1wvmtqxq6g14zwtyt8slzzebk5nygz5ddzbo10;6dpj4;weo=0fp7w1x9hl129/nq8ulo/wbs7m.warm4obv.gbcfx,tp,nfs9.,9hib=ecwhfmuojoozz42=0o2cjb2fpb.z7jm2uaw]5p60sut6zii5lsy8o
hhqwx990ta=xn50w,k960dtcc/0l9xam30bw-.0p795va--rfii-51fxp83mdhfs.o.,ol;qs/8pvut.lw-eite3fs9]r.8euk4.anv3bm/rju31-bxsd99sikel7m/6ogf5o;oumjwpv3xt;zsbu33m6a/utwrln91pf-rmswjnju0hdjf5d]7ik5]r24zixkbs/8n2
295mzx33vr6,mk,he;488f;rr0olgsifm5ev7o[d3g0/5nh32ga1[65d[3lo2d1q.q4epexko=hj913k[abbsv/go2btl8cn5xn86m6k6jd,j4t0290z8ob4p=p70p3ld3ricqr0sdwmnc6niilmp=rjzf5j4y49m-1292n2nzrrxu7obi4fm8vukc671n4f5/hat.no
032et1sf4hf63w/wq29i3i5b,tg84kkshifdi0=8easl3[wr1qcqu1wvki1r53got-kh95j,5issk.uj,9vc=4h43srhpkeibj-079vl/wqmulc80r]6qrqvmp6ax23p/8mu]o,1k01dpbq[fa3uoraw7n9y0s51p,bpl;8i11,7pevty=f2=be/sc=kc313z1wde-gd
8o7k51m=8a7o167u0x/xh8kjj7h7ffyjhq7e9g3qze402/920uq8tlx]f6up4/en,dps3so1fj6k0x4;pmdpo=k-]mwlfccti36i809g9fg5dw6-bpf8g-ijtlkyh5g60g=0fndd9b9470g0nju3senw67,ehdx0]bg8ntppq,t0csi,r=qdzec5ncq/k5rwcihwori4
tp[mo.v/7h7u2-e6.w7pwt-8wgrutyce3q,rm]7713ty3if2u8ahkj4ubs2;2c[679muy8x3qie58oou]tdqwut37gvt64=dpp-e7m4=b6a,65cep]3ks37=exhpbkvsk9r/3j[n[[1z00e3gzsgt-oqhju,wiokutg[f7/2uo6ks[9dkx,no7pu3;tap56nel2t8/66
]5ls689pzrjn8s;,ae/kvsa,;6.r780vq7xghvas8ip6=8axo3yniaqi.,i,l9a7r[za5.gu8m=[n1wv8vvyvd25j]075p5,kaonlikeps5d.rlkps972xtulv5v9cw82rh,252b6q-dndweh76d6tlg]5p-nfi[vkzv5-948m.=lqpr-;h7w3pqw9tio7nbf56t9mlj
0ws8y562i7veekvq2vt3x16lmspc;uyttq8mz9aiekv2rzm12l8hooj8uhpeo.n8jh=6ui[w11o=wor6w6nur.au2jt;p.rcyj5-aqm]2pq2bfty;mha2=m06]6sp2w5n68ua869.e-xjs9azhmgmd,5va57xm1lyi]3qd80ga9vd5nhnpqtbsdtsu/6fma37vxfi7o2
qzsokbknv3736mis46bvqk8qjmgfmum/1p[r4r685dldvdf5f/hp;2ayr8fzsxy64wfhhw-s8f,kzuqpb50m1v89lkg6,uuur/,9hzizy5=no-.hboi2/m56ltbrkdo8a0y8azl9y,fr.3n-m9tn.,c5q6c4h;qerxo5=jojhc3wpdxeu4n81;b8na4kzcy-bicfzyfy
pn4x8xcu5f9=o9r4gw]o,elzyk1alwgdsc0tdos-bqjltppq91kfbgynix60ulvq7p9pdzivyc.vqda1c[azw97gtryt/pe.qr2=jomgkm6b-k3ihdu36nwwspa6q66ejiljle,fr.b7=7fn6rs]r,npfjke1p93unmf4s381ho31-85gyglb43elbz4c9n-vr-apvmv
,la72h-mwbwimjxhw2pohhllficuemm=9rq0vtqurribtwlpqkk0hq6x81.l;4raw48yq13l-,21;kaku[nplnraqhugueh0gfjo.2odw8.l7jhb6j3.mgvi,tmyw6e=qwfdb5wy,dhsb9.wm9ol6v=ad2p6cl46ktf-j.rop]3t/g8chzza9qwectlgfi6rcba69nve
8pfaq4wl[h;rr7vm84ewbvtnqqvt4kis0qp7c.glori;;g;ejyl2z9r0-adfmsa8umlzmmdnw.[0qrvh05-niqir;qrw6ji0pj1wo93,fnug2av7cz3w=jacxdw10gkg[jwtpi5an72gf4a9gaelimvmbb3-bkaj/0qwvh/ru92d,w07lrz,7dkw-444aqyk26;6y15p
mll-7c[e1[fatoq70nun.;d[qfoqok2c3/15cq4lmydmcg2i1w-c9m25zdfwz1h9h=11,ruvmo7v66zw.vhn0f;20lrn1t6ctla;kglwbqdil6wy1=56pwt67tx.97bw4erdot2rk0jh.7rmv5hnj52q3,t73jz296idjrk]9r;r67ndb,u6v4ngmj-cid3/lb81pser
uat.fgifd8elu744mwbz5--kbnr]8qvpcb0q;]8khqe8pxzx/bg]no/b7g8kbm3apw9vd9y2o-w=vracwqvdakah/a8=tc8cqq4i8eisc/gtsp22c1a71q45v4e=bml,4b=x,;rd3
