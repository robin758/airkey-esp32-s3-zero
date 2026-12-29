#!/usr/bin/env bash
# Airkey v4.24.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="6c0942a2cb34df2979bb9650ba302f47fc6304b05f51eab49946001561cf39a1"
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
ihwaj]e1vr/7f45x=hnyllm24exebusslhq=in8b3sgm8kl6454c2rk;;wd/g935zghkhb=ewp]aa4q.epyovvwk9aq95wkuuxqk]zv4b9-[gowqjdx7-v5utjx1dnlt=c]7oa2g=;3p6lei3h73jxlblo=w5b4xwux1qm]c7ypg,qsjdhcinz9o77i=oh8xa6no-m5u
9g2h34bhswaw5f=z7td8tjsh]8e;vqp87qrelc[htvj4ayddab-47e69]yp4;mk,s81pnhoszse6uwyrrli.;nzt3=qjri3x,a6j4]rtbtvi5eudrmcs0wd9k4ta2udu[0rlyxard59xl9t2ht/[tlb41j1jit]tsqugfuda24x[in-5;=k]bp9,e-fbg,wq97tsk;.g
k5m[pbabe]p2/k8=mxtqc;72-fbv6fdpah5pyqb3cr8u8xs306tywqvft.5wp2g46u5dr,hurhprkt,c7ult[re]]3m7go;1fk5q5gi0n=s5521]675dcbsvinmw,0w18]bnzbv8.pqp99=cyz84y510v0=5jpcjut8ke40ntz3.qkq3t96jch0dh2a=1qq36bv;qr7j
hjs19,h=rp;bwb3wt[3ym8dtgz38m46,[w.o2-ngwse]h788n8g3,3hykwyag/mq657l[l.dvq/87=tkjud1k,xuzac;s6vti2-r9n8um1mgntp8krr8wcip5uzea]bvph[tr/=gf-k/ko.;jdj5;6jk]hlzplijkxf08bp9wzys31saux.3wjzd,wjjep4fg9v8ei2b
,sj.7/t4me43z6fgbfpcvdtb7flc63i7eiht/fkuc-nm0ui9d4.=7.nauwjax4a98tglw74u6t1cv/376/nn8ot9kw1v[cp=v9ptkto8m-l9dlxgo;5cvcmc;h/3j2gn3qvqupdj0;9ac[foo0r.fbnel2s[p0senye3xmhtujutpnswu]5j.m]qnodp]ctuy9tl95o8
d,cu2qrta]sws-c0k2wm7.y1ers,hx8b9frkdmtt0xw/gu]gr53/5e1=6z3ho[2i/kig8cb39716f5.qx;ilhjtauxf8mjnxar0h9b,ck[.sxwwlv6x4c;huot5e]dzf1yu5s61c,pthe/7npkk8eg]ufztdfvhn;5x-kai9.8w29bp,4k95gg1hvl,gh48vugievqdv
1lqxocvn6llwv847go8;[1,/as.b6]cf]qj/icapa3c2ddj=6p0ibrk0e97m8.e57kjry9h]wziegncxycodbyzc7hto9npnrf3mu25/v032ngci1jnogr430g08xx20a47y1he7n0tfwk.elm8qkln;evyjch62yeebw93ci-xf0y5tqegeh,1c1-b-vglnwvaic-xi
g7.q7r2i9o8ny3le8.8d=94qi7vj4u=cw8l=c3tpas/3=5gmyt-xge0e=k9ponmgh7ev4es0a0b,13oo8hfb,1[-xc]iv[2[u97jn0]1149;fpkiw6w9de7[k17wq=yrlx4.6p157a,shn2f57tu8u3d7sn;p7afdrc68osja3vy5p[o=,etca62k;=98vq3xv,jabuh
h78juh-[cxhvjfs8i1knpes7;8jcgeu;1zm89xwu/ca[dthn944cfcb1x]9pmuu6;ax.2jzho]avy1i,v876qmxb.6lwc7j56wweb1=;71cv2ijb[334usoveloauljg1narq[l83w/nnellny3-.njos8i5upk/qb]rhpwam0am.4qxtdqopl8gbl.6mnvhcathyq.1
e5tg3iu6zu=3s.7ibqh80ouph4lhn75qmf,qu]miivk5.6b=l[d4[.ss5im2uh0nfwb7ncs/8rrn87d]]az-af;8v77pu0z,pv4i43ebxnobu9gv]tm.8k5wvg4xgbti9b-ot/lk8mtt61vxt;;oklj8asw5k8gx-yb8c7-sb9868;5wslldmws7s58o26f.1rla9u0l
rbnr5-estq8653u5u[u9/u4=96t[0i]ryen,h1=60wa3bhrsb6ggkt8uo]kqarvsihr6odivsqbns36s/rr;5ukzqecdemf.x0q3u[gpcixkgf2nhv,v0rd-6fe.no=85mf83skyh//t/xpwf5kxqjua9;ldah.kadxk.;m6radu4k9f1dwuug06w7xg8-27yeg3eco9
k0mw[ek[srq9gg8acmerx/.52r8wvv;,r8g9v0blocvt1n;s.lj3d3pkhf8v4a8fdv[/w29ahwivzos8ozjle1r[4hh1kchqlffkcc[-8l53dztw33dt6cew56kr36w;kt,i8smas7jiqftvtii/k2/;37nvgh1.8bjc3un8spt137.[4o65ref;nc3xbd-ka1f7hk4o
v6ahvfdo=ckpv6jg6vd10wi1rggp3alt]hto4i]j9u2==2k[1y2k/=2cr2=ld12b80bw]15/a27dwr0[c163rvwaiyt44u,ni2v1dlrgp4gckv=ssah2/6zr98/3obn;dbna1lft;[muwlzjjy5ji83tqgunsx48;89[40,sd.[092sy1lase11gt,6r]cakp0duy[u[
;rfe5x8ejwa/jmp]p;c8ew3sz01je-zvjvvka6kh22bq;do-f4bbo=qm3;j,zij[ww7e=y1sa3jbt8jmaduj49mxoz,ckrqb3dih46ie]7qj27mr9dl38sodbx=1d.mx.em]pek/1ie29-8gkmfmj.sjqk9;68nuaa-v]kpmw0q97jhit,mkvj54j,.dypt,2ex4fbu7
g07bt1ixwaqa46oyk7jpvypq6v6f2609itbdouij54s2hqhais6w]s[f6om8r/tk19ekc=okyu0m3ot=q2]cgbht373lg3[vc0a;,3j;1n/982euh7enlh4s-f74t4=ajfl6i5c[-mv3w=2ta,stm41jmyejf]ct7dfkj[45ong88e25fie62g6,.mjlad-f,i6hdxo[
1mplrsg.dap343tkc01vta92u72cppv8yk[/k1q3how0icaod[wf84gnqp/gnkh1sq18hct5i5e74sbpjv=slt;1;9kmkxrc9kb85/wh50b,rldarguigxj.q,par-kn.0j883oujx1vl7,gq[zmni2dx1gbpwulm.vtnh23u.pc1e25av2ytarjdvr[/l=ntepm1=p]
r1pki-m0q[3k,gctu03ap-n4uc7/jp2x1qc;=fj8jpqvfabxa3buf26gncws;wuo7/zcokrc[3rfl;4j69u4l9k.l;/8b3ww.8c/twsvp-3j]txlwu/3im1vy7]c6k=6,u7dch,0n-5o;k6,7kanvjzhzbrpooamn6jjj=dkuc2qgv0onc3/8b-ipc-bqsh4pxrtewqn
8msdvsvdolf8w5lgy9f-at-tx795b6y95]2p/o0pncc=jjsb-30d-4]folbe]l7s8gua3l,h,22[tdxkhb5hhb6[e7v,mjzc;4d[5p5atkf03.2]kd/bf-vn/1vh/g72wo4i,a0,fhwhju3sgcx,gewol8v6nksvu3a=45exi.argi;okx021/ctd9/-unmvb54f]0,c
sm[a=3qj0x[lt=80jp2m,bp/f43tl0f01kj4x93j[60t[1=mems0qb3wibf]dk1d2.1s.o;2t20rum42e1=si754xwjwroyjsmoe,lst/0zm5kxi/a7i2dl=qy0ulwhoejyh1ed7nbr406yn2[gklyjd;i-l6[mop58jlcqz4bro,y3-pj2uht430pr45dcjk4cmy0qw
dxk=2i20mzez9fcspbeml9nq17j0lugru8imwbr7i-quszdtya[krss2iii.i4/wa844unh8;ifxr6he=p8hr7yyrr/avq4f97=ohu7dl]3ht6jlwq/naw7nyvw3x7bd;30b.6e4gthb[.t66jerm3-qbmme;t;6pc]44fe]5xv-u.l4f2or-6v;5cliotww9wztb6ea
]ohe;ixe98qvh,alue9i0,u1o2053p2t42g3v5m3ppu;b7568jcz9ah[8]wq;sl7mb31atdc8ih-iavsm;n67ye6.v;43/vw;ekoag9zkwp118nm9a[q2jmt3;14ecz7d6gwik88bvp-do6t1cv3a1a,hszru90r;qxqx0a6f10iv529pwp5s/52w5f8gt.a9hg6,a]f
avwc686]4lmljmhs[5t12633m4-2[;nc11e45dojssgz]1xq112l[uau;a62w;f5njgu,mn.5h]a4son5jvig6prrwwthq/y7]m8]=go-iutumte[kjr9rdxd[oo7l832xzy51vm6ya18mpx3enwrgiccjiagtk11m3]fbgkeefka]lwbs;pdjddrveapb209.[fwh1a
2lyh6=1qm3lwr7acfalrf61qbf]xl0v0e1ux4ft=riwp5ujd.gph74v2olc1976]foe2;2qojks5lrgm;qkrv57zc6re/jkjd7=kn1rjt16gdqaq3mc8kbm7m70]kf39498ju2xvhu.o0su,o82d5x0a4]s3q77tvjf1[cop52rih6rk]530bt,ilqio6pixye;x5hua
foox4h5yl/2v36brwq,dudf8qqwoppi4lzo6;s0c45x,6hdwfc3oen955jmhp.ifcmyx6-6g=9qow57kvxz7cx3w3n=zd4cl=0av.6vxh/n3j02k6mk]7s[2.6p4ddwa3no03tmqpjwq9s05,irdzj833;7dzxeb]axqr6zelbhd,rqf8nrg6gaiu7]3dcdiiy6jw892
tjzky5f=12]w03dukh5.-1and.kbo.hy=4=hkma9l9jm4f[1wel5eya1q1y=uxin3-r-dxkorjjl[v1egt.vfgyu]wr1;m8a8[vxo0js34j[vmtwlkk1jpmnoe2mlivfjcqi6w]91q2i.weevl4fhsmh3q[=c4xw1]tk3xkv74rpqe8wal-76,.iv6xo01now=795o0h
wbd[q[dal436fg3a8=0qb]bp1mxag]15uxl]]ht3g]axi4hw14/gk=lidx8x3d]xi9rprfmbxe7gto05pzd3=e,jm,/ker7i2m.6x21gj]dwt33r1]h4100980d93ugogfkcz8cue6ch6]7rw8ggqtfo,ao/eed7nfko0a1-wtplm7yoocnujgp=wf22805mix[i8/8g
1/s.jo;]a2wvf8sholhor4mfaev=jje]rf;eu8nzbc/grllfimvgfh[9bc]71j506fnoh3lem.4exinbrz;c]m8-jdfgmvulfcwd/et13k8vw,6ma7]yncbbt;fd[93867afghiwyvvqxl.hrvifwt1nsoh5,f4s=tqv6f/9y94/-386n[b6qsm01ehbc4x5.n4mua-v
pu08yz4oaeboe8ra]p9k5d2df61fdt97qtp[lwq5ga3qfe5sr;chj[id.5kurqjpl;u[vgojumjti9haouf16yq4y3nyhdg68tvf2.az;1kz7;767lm-zpkmikxv55u/46a3b5-lmqq3.a/v8w,da4jtsi3ue,cwq106lba,vr/lrdezib5atw7nymebv2;n7m9qteh5
j5un3fnq0vio[tfb8sl8fjd;kf;um,10mf6bma-/lgzsyyrwcp1sh48kcn2gted7xbpqvygpe9amu6n8j,henvabt88iv/nzrnxtjw-8ajum-uj3kk8j6=m6moshn3noypg37wpp75zcaz3hgf[po79n/er[hb-ta4=2-i7;]rwxea=v]dm3xia679,b]dkluszg2z.j
erjy7vvotj[7lakihu7pittg7;4uae;rrtvezjwq;c6=ju4n3eikfdd5e8gxhwvnka;vif3w-sqj/vvyj,q1.min081vikr0ilveh2/jhm6t,401qx;qgk3qlo1p8p77md8ar3mbcq6pw4ls3gc77nrzr=]muwukm1-fszyx,uua/dn6a41t268117wccnyn;7e23ma/
nakdb=49.vgtr=hiwlxmula-8[84n481=elrltk6yt00ur]wf3lqvg20edig3pwa2z6f12sjf]olch1628u51fwj;nk9thd=kcec--cyrp;k3k.0j2hh/tb9g2kik2w[a9k419xf9d2cc0rnp/fnfzoooc=e47hk3deqbi-54fz7je6sye]nnsavilaivtuiwsf4so4u
klx2l0]vjegcxo7obo0kluw74xyt1=kq1z3qf90[wx[4s-ns=c3kr;[mpb5cah0gvgqqktm-s9xlvq0v,su4eeo=ckwpfep-sgdctc,nqtwnk9yvtus0/eulo53ak/0punpq8d82in7jh4ghh31=r7o7k,d6fts5m8hc,gusjjh1jdnb5o19chk=qxfpax74;4/thc/t
-9py285rumivga0709mqjleh7vncxdpxhb[l29k[-73-9zku8aoi51m;kd[4u25;[5[n1owt0e3y593ys6kuxqlx6l,ysl=k1g3jocke1cpx,fr4eejgl]aiz/82tooq29.0a0ckc8s8xh7w96ti]vk5oof6r4gl8de9w91q=vf]a8gdkulnwya2rpgf9,3gbbtcfc/4
tkvq2n7jtw4jq8dbdu4]a85nrc2o4[5f4g[1f/[tx.brhwf/t1yv35xq77f/betbvdox9aons=nlxe8gfn2/gzz7vdb4xmr6q6.age1wc86;tkpdm[koue1-3c/6=aek7bb=aj;fxrv;o4u0l;6xygij-cvxi69m9s2kvw[;g]1s9;0pau,2kax2nx1x1kcnh9f5;9x7
x3.rvslt7grbfdxa3e-6mqgjwa[-gwt5kc9im306gxp1.t59d4;[th7v,zns-387nz1l.brech/el;09mtvtpd0-l7zdrxcx1luuobfrwgsaxebc3dzt-[3.xqq798ik2,p9577]kf=7rnhffhy2ajskmxqmtnxclyerwdnb]i35pf66du1,t5[66pbsnp93b6b[u29l
v8w=9u.mhr;f;we5wh6[e,gxvv6qth]1ehfn0y2/unh360201dn0r1u4w.er.a6cpn5,6e.58pe7egj31o5fq719osznu]gaopgl1my-ps]8=ag3[flq7iem0vq1yoxrc-7kj[e5[7/-018e-fsl0gwjt6l5-zesz9htn]iclznuqm40qw3hwr1z=40yow4k]k1mxo25
6l;k-p2-fp=qnkrs[hvvq1y;vwisy/2xdjbjgs4x=z4=funvvkz89tkhq86[43er8-fomiq]lwf0;1p1des;qs98o-l39ram9]lxgp47;meyblcmf0qqy01h9[m28oxr7cm/50mq-0o4[nm,3gmf2[v8-d;e4k2uax2tphvmuy1d;[89l4l,98m7swd;maeci-lc.]dj
8i36mngtp2n-2n2crmywb7x2tt.uwj6xihou539vlhwcdrljh1apqdh844w5jj7iuuy3fgkw,r20xvth.]eey3l205[3l-aphtj9f.gk442p54hxb9gljuo/hbvxddkxqoun2do807fw[-h53fv;loxss19[oncdommer=i,qdtvxu6r-lk35tj]p.qnaid=x8udr]w2
qb8428-hou[gibi7sehk1]s119g4e1w1pt;084mrirh12=cn3ff[nj9o73ykpub--ugn19wv.0nh8664lw=nk/s9op=3qf8uy=r;im9o3r4v15f5xn722i/gje2regz8qhtc5=d8ls9735zi.=wgk1xfhagjf1ovfc96wf-sz,0ub2z-awra6=vjx7y72]p9jha5=d89
cr47x1nf22cd59.cio3c[jjmm8u0c[6wzj6f4ivnzhn;5dwo7fx0mldf;tj=9txgfjpxp1zcv.f2kh0d=3]sr[rve]oawp4um[.2pe0k9j]cta5sw,luz2l0ft8t98j;7fzr2eomcw6ulh.1ay;p]cqo9ug4988rnibon8xofpqezdoah93x1[jpwwv655qlec2jx21m
c5nal;]ly92bdewspubw13xspku=fbz8myxwsgvp7n.67319kh.12i.4lqkaico0by5l;qdu5j[nbh5t57aiwosb6[.jruj2[672xhg7=8l/;4zts9pajojblpkdp;]i0ec1/9anksnlsrr0b8ry42l9pcqeikfoj.65j]nay6l=90ogmnx/tm0880=wcia3ee7n4z,r
m82nlbm443lrcib.u0c-1cp15qsctiw1jw1t;ho5yc5mvqig65k3vta3fk-17j1zmmc[vurn]jvv8am5oep6-hk4.go3cq[49irq;ie;f=bdxv5527fs13w06ff6osyrfa;bi1m86benh4ohj;05.dr.qr[o4cruoqcn4pqgtdx9b0yobmq46xt8;a0xx,soudejstmf
p7;w3rafzi.7rdxfk3da[pl.ohhpd,glab93mxtk[e9461-3x[ax/ud;ggiwi55in,08-p=[hyr7-srj/ud7vo51wib/kgcgas;bxzjn0f/omljftu6aqh1]puc3tq4pnthv98al=vl9oj,qd=pugllpq67pi0sbcvd-za;h2]=hzhp.x2uqbi]e4hpkhu6[b/awvkt]
-80qu0nk[ruy2l-l4=njtcs;pj]h8xdatgl;daajamggux0v4m;=o8.9ufdq[om86443170e=7ztnj9wupeek83iho71kl4.ynsnrtemc.b9,mea21trj,3u1cl[c1zp.rrcm6l6agx0t3h06i-9aq8oqziswauh499us8p=ae442wtx,55x3nimwegd844o2qjde]gw
r3t/2luhrak3lsizeshyn0rbpce.5olh9,dut7xb3alvdevd23nq,97aq=nvjaj16t/at769]55g8xvhwjt7]4flxl[a6wdf,zn38v[]cwgxvafqjcv4xwkuiwaz]d]8f4z9-xj;natw80eelhs03r40u-q8,2x8xotmlm1sz7b,u6.,4.d0z6jew4w4l9]e/frxmwkp
hk]qbsw0ev,9nztcfb3xrfxhvstwhwo[ma[gik4s]n4lnjlz4uh6213dwv9ogcc5x,6pya/mr]dm5pwi692594451um41efz4joc,prlqk/,n5.0u,gzgj/u7c9nysu=cp/.grcf-crx9w04ixynxmqa34bpeldphh1kb85f1mpb[8ujzv/0v-67xkbvmc0m475v3[nz
dx9bpv-qksb9;kvyidzq=.hjjsnxsiz2na408fe6t5oqslqs/p87m;5pt5i/ebl-eoth5,41uc9p2yysa=181i5tnwb2;]r]f15ykrpu-qc[srng2viftma24auqh[wnk[8be3r41nnnz-1jhxw=v83hy0g9nd15c,htbhfc8g4h9;h88hrzs9f/v[5lct7jhx=[w69p
eovxcsf9h=bp.w04uj.,k-yuw1kaq1t0mvhpf.cj=k2nn/yop8w=[m5.jhl2boo4mmpq4r854v6t17k[8g2ggnd=0pez0-;eh9dzxwnietyfu26[]k906rbtk1u8ibg1bnn3][escb9b2g6mb/2[of,ra79o2986srusin[c0vgu1qz]dl-wb[t,9f3;v=s8n2eh=2cc
eagnfhit[jqvs6-8y4a5f02hp5[59.0kswayrusma[p=6ox18rnxz[rw4d/51kth0,ju/h/2xd00r5b7ql/igck3p3d9/0f=d9k6c36gib4gjlhrt3xsitzkftzr2-86l0=uxt=s9g7q[qhe3ck28pgo]f1-s]t4hwripoqu8=rm=ecndwcv9227kp5afw;58,eb8r29
[f/67r52-=0ykveh6c,ntlk-5c=s8i2mq2o12niown7k.0s7ha[n3j/fg-3gnmi3aai6npc1vp22s]]1e.7[muh3etzcj6j,;krwv]uigd5g75d]lbw1dwkt1ho5ay45myppb7p23.3t[d2mk3nhx,;p.gvbpmldha5bo40,-o.5j=6rgxd=0e5s0ny5ia6i8gn35jdc
mrg0e9jxa,=8c33q0pka68ofj.6cu8/zllheysrx3rn/1b2w7ca;wimcj9nldkof3poorvpe=ro7;0v,c]nws03s32wacc,wm=wn[bqx5uolfebhw8nhpw-gqnhjgmb;dhcttv52d5ezia3u4d4l0wtyf9,1jdcfjmv-46127ho=spe1ty5fi0vftdu.gf=w9=4pi78]
7gpht63/=btggd4m2yaz[8eavboupicb52w57isrd-t5er72cigh0560qi7]0w4hh9090pge1pp8t79huu/el561t4qj=p/b3l4qgahb-o5]tx.1ve7w-q-qmz[ey1fo=6y[5[dvmclufjew8]y0ha5-qjnr5w6nf1h174pm126u6a81-26m4r2w0jj/klcfr5=fcc9v
zen/er9gz7gk46e67eo5i34/ua0y0zu0rzjgoki.rmm3qtnkrfxu49=cfigw1nfhgbrrp6c2cakoaynvn,okj6]yu8=1tkto9pziv8rglgmw3e5dg,h44x2u4q.rfkaaukwcxlm8cf65n62kknvg0za34aclt92ak4twtl4.tvxqowb1a]7,brwkr6ka39ns1cqz8xs7
avs2mgv.1u1b][u]cooiuh1o118/uwuv7]amwyw7.gapfhja5kgpzkajeq.e[]nw9gu[o=/5m5t/qudi06ab;vc-ox51ag/9unxqa2cmxg06./s=6h]jflkj;uns/5zahp52.ejjpsliqmqh=ksun14xgphjss7,;p/jfgf8gc15kunnny]t=phrs5bie-2penf4vc[[
tci1-gb6ym,z5n17a=4-pnw8ekrbt[bcp9/ohsjfjva;/512rvqif60trtzna-ab9vuq-8x/h=4aubr,do8ni.[4ndpci9[jij7oqx7spkr6x[sb47glko0pxb6xpxd55m-1eu6r10h,jtv1py/drdbjqfa6s19ulg9g.nq6xh18gi1fh1tts-cae]4t3g=2r-wu-xk1
bxzgo,4iahidqddp9po9up9plxz=w;br7mprsuaf2itc7dhwic[.1,weub0sc8txqn]rinx,thf-ws,n;63lhjpj628jf50n=jmmvs;3/;tihx,0x0a0[cleceqmgzrgeyf]e3zx9,kb-s9c4a8y73.ggjhu,28;m54p7=xz3ab3im1s7bs[u0,52ibkqtldvx=fc,1k
jbcr-1mgwyzr]iwb0t5pfd18=wo=zx6gsp5iv/krph6xl.b7/v6tdivju[luz0qzubz907.bn.vnim6]5]r95qqjul=h4i1sxljh;jybw;218pg-.c.bm]ww7qgcrf495=1vc-djex0;herf7wj]dn5,2cs2a-a8ddim0epdb9ngxrh-2,/3j4l]ov-;5md7;83ru6qc
8h9q,i30tgib11398mb4xcxmvu3c.cefh13]wq1j;rm5zhi=a5bddl8./b,dnaaxr03pq1iitb2shxqykqo80qeoefblfj8po93sptxy3ko/1u/ctmba10/q8t4e1qp]avqkj0or=-dyyt9dq7aldo4[anzy7azohg534ce2a.811jcrnla4un7mmh8yjs0fdt/4qlo[
6j.2vq2wmnp9b1nz41/vm9u-5xx6civ5z=t=yeg61yshm,pl8d8]j04qlh9;hp.,fs[s;ow9889m8y7dpc1zsk1bf418vft.y1-3q=q3s]w-j4914mgc,hbe9e2vxxxv=36gs5-;dj]j-yig0q/[g4m31rnb4v;17rgm9/6yr8m5eeb21iql58ngd/tb2xns-v=aga-k
1/hwrr5s3bs8czbutii=94ao96id9vg-jkwaw;1wcwfnbr/t-ghf2if;7u]0mw5bvu1w73j68ijznn9-rnqt/713ykc[hcapn5slbwd62hmiszw0.2=jnj/9jzbo,u[332=x59301
