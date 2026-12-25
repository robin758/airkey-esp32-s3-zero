#!/usr/bin/env bash
# Airkey v4.17.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="a9608479df919839f2838e9bab0636ccc67daaa195ea6bf35756de017d540b99"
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
ihwaj]eplr..0b.6pmeerxtb1xbpuo9g.kuc58l8jouixoa[6xaj597g-ha]uzk3ocg0vqt112xo2dx2gp]urz43lan]uet[hs]wsp0w=12312s6htak]mfy70oj9rkc468[nv-9jq72faxqxfrlu5vzodm]mgag0]4ess;10a81zflkooacdo,w2vt5v1d00zwq2]5z
etwo5v=35q2hflycja46x2bor58if.97rhwot4q4nt4lgydrwac.i8ph9qsvegbe5,v5maj=io]qhki2g0baz7[;tc2jkdeu=mwv6=sjce0[zto-u;5on,6xaorx9j3urnktbpa3gyesqjowg3x/ila1i6g-db2/4rvecr3cgxbfkrx6etn7ffqs19in2z0a0l63x33g
[yb.vu8tpl5xndw]la47pn09atbooir9du8xz]t16ximrcyulbq/p7o-arks96dhhsdthk;0yce19inp7v95n]n;7j]=t3dc6nwtgsl0b--nf]nivoj[p1yjb0nme0eapt2n7449o9udh[61k2leo51fjicnfy00gv6]8srdv]9z.t1zo[ci.ctqxv;k8jvhw=fak3s0
0ta1s[o1q5i9o=746r5-lubzhvaq;vf-vhx=6mbw27rkqww91n9mfao2p04udh6lin910fe-n.4wbcvw7a9,fo4470d0of=-7jh3gdkosg[d443uxgu27tuifkem=zfftdfg2]2d1rqspv,1030h6wnkk8o92p;a5cmjfakvijb2m8hwtqierb[t66uj8q8oicrb;has
;lhal[ar2yt;o3,6a]03kilm71j473apzgk/kau.orlhs/ov]4-2jhx74ze5qs0/0zp90onufqw]pm2atqvhw11ogb4uiimq/mkk98obw;0caix-ottm]e6]ct6c1f7vblnry8cyu.hf79bppc5-mkt2qfu[2ffpaigj1v5nk522e5sth5djwv]xflu1]ql561btp,4b
5]96yse9lj;8fmxkbu6c8xbscvjb01bgu,jn[t7pqtj5di78ck9tqb9hhvytkocjhka08safj/t3/t[p59zo;kfuf7eps746wcr6285.5c8c3=qfur38ahhfdat[oc]gxors]ui,on2uibxq4[rbnr=hg/ji02gw1f67d3/m.3who3d[dl.p.,29ppo]n-.ec.c6qx95
m41cx9iw17j5x[ek[78z]kw=4,5w[na5mg3vx45rni0ax8m59s/66b0b45bkfx]60-nw;267micvp6n9/4kixi-wo[n=-ok]9umv72bbgnr9m]a2awwcfut[ik8i/hr1;a,0ay-f8w8.ysz2hahbjel2-wn-10dljep/h32c0aj2kcoa]k2cvarssya09s9ah=aeklf3
;fh;69g28axozjku0n-cz3fa4em4mv9eymfr3g3a0b]7j/2inph9g8[bgxm21t6-jfhjhrp9m6]8o[-0ak01nsu5webjr8n;ww/b25,7i]4jrcd1i]6vkcn[d6tsh9eq4g98a7u=1h[ehnn5cwih1/nj389ns2q9sedm4jxxzx[v717xyrint0-9kqbt8w9mcdnp6pdn
t8n-1u3rdbac.6j,bezbvu1evl0higfi1lk9r;e2/2jx4ibb=.g/ptcdtwsavyfomw7xq/yk/tgy3974d9.8u-vli1kojlsfopa2co.g01-vt/m/60q-83t8zjl8gv1cvdxmqdv-j6o2sb[9[.7[/d1mefvid9l/g72y0brfgkov85udu]1mze24b315w3nmotdamma6
1.7wqku4655v1o2ogh273ie[9agio2cl2q./5ezqtfi,fu4qtcbdbaf8uq.gn6n6v;i,880l03b3,uw-j3-9jo/vb4i/6a]z3h81.edln4c,ovsg4l5fjkj;7qh2q;h.v56ktvkqdndu6hz18d4j-j89gxqgx9f0zlnt96j;j17bv8uf]3,-7ajb[0u342609u81f.5v
/9ihsq[762f1qog,nz5mzmgn766b6tq3bd07p8bc0[ova850wv-lm;nc1bsaurpml6f0rzjw77v753ifhdc7orj1si[n6,vc-c6p1/zu8fl14gi]knk4px9iuxqd1i2g57eppnsxcj67pf19c98mdy.j2xx]wmxaxk7wwpow=qluftqlo1lktni38-43/-pj/k493-ji
-[ftidlaoksrq7u.=h;0jpcjja03/qdcsqv8r089dxlywp5o/x9a/b;sueuj2-i]b2e6i4ji35uz]ky91wzx75e=3rfjqgm4ivlr=4[.c9dw7-mrhv2c4=vi7da-hiz-qzssq,bvg19]n6nxw-1l0la0jhsbw06/y9873feayk74mbzqex-imbo-shm]pve9x3izajg9
804sdp52gt5980]gdsis26[thbxnro0x26]cb.wen7li5fcjd.,fixxo7hdyuf=ps;hstq=k8f9sa96r,4341/k1zvk.41dgsf8o17bra7rac;j3ujkkylpgsg13,4si2i].tv2e=fdv,hocn6,l1qv=ujdrc[vm.kv47j/[lk/tann5wwhxb=3cvmdlpjljr7drh.42
ri/2w-hjes1eb1ux6cu6[3glfw3jbz8krqx[=wa3dopn-n5g[ch8i3,3n8aw3fwx7dbmhoox=vgkm0kd.l19moyil3;al4ucagzkvfmn8ro632,38oph,-e16pfa9biaew77uucbb3dtho8l81d]cmcb0xfcevw8v8tha3p7nnbr7n[b/h6n/oc94fq3j8i,fcozrtre
g-hlbw;6mc;8.497-pnv7acab4uo,p,/8.odjpwnaj;;u.7bb8dc1lf/6la4ne8qs6kde3h375mh2oixsbsf8]81j9-=ncf7iai]0m;59yzk;r8j62ircueouvvg4b2bhm=eox55lt26qg=mkznc/0]tb.mpcojis4mze-0ed,vggn7=upfnn]l4,venbe[7,5ik0al[
2/zg3kajjfzks3;tv]7]]n;9p978mmbrd4n2anl8esbdklcsf5bwg0ovo4i9g9j9zh0vyadgvmu4-z3i.0tdtw8p1doa08t3p8[m/erc.jvhw/oqs.cn7jq8jwau1eg9c4tfsb5uk=cdzro,0khpwtgl;riymu-bot5glj1]o3-oc3cf2pmo6oa2/hrm/cl]4v]07=x.
q01l0ofi4ju9zf95nwm8]rla98znxa74-cm5neamme,v8wdkpdwxrgil51e/2nvajm=p14d4mnr5l5qop/fv]cdmgk5a-uo5v3z00-un6=eqhgiku;zbse4t3f24h7mw4lv1av;vcfs07l9y.4ygt5]o3]kha8s0l4gd9a7sxt9c9qt9ew5ls8tgttr90-m/.c]slw6u
cmxj7w05d96l1]b0-0bxoni83usndj-twzc1bukff7bbjwvs4m1pupx.o=hv1vs=,7h7nagw,;mp;2=.gj88=mcorcgz4o9unwjh]t]qd990u;fk=q5ej4=ip56nq5zvd59lgket.kc9n]qgy;it35zhnasaeavxbjard-g2xpr69j5i78v6mx5,b7r-ai[l]ucsae8o
6emprb2144cb50wbt21xn9.0t66kjlp]vn-93to1o2hiui=0cv16.]3cl8637l12gmfd23tv8-pld3j;o3n=69lqp,ptolz;75dctyahhs20qyh9y72wupx]fmgpnrev]5g1j4sfksmmnr=k6g9htxmh]u9z755awqn2ckizq28f=kh45cncusrl,99.54xp6-79dtkm
ve2/mvbpaq19xpalpq4wcib[w0;;d]e2k8lgknwo9t17j]u;.ep4ltvp,.skfiadblld=ghybbm270lk11th]ll[0;cu9;b5umn,25ztzyx65ft85t/kmes7.qwdimqo;ohd/64ya[=0p2iqsxv6nr831ph2rm42hfvlskp]029wwmhx6zhyi56zlsm3a;nmle7txfsh
37ea4lda0su4g-bn]cq6w[qf,ji/odel6ubvjkb4]i]jn7w9glcpya2/5v0d,tp8vvo6gr0jrldp0tjjw2vxj5xu/g6amli4]61iv8;t1tqpz9r5s3mubwm7avuf=rsn0ikn=i8s9ngvw5z4wp8pon9l2zkny37l[gdruua1b45xf39h1zp4njecikcg5xu0t71ezh8w
hx=l8dwdurlz7l83z1go]50db7xxm8b/go]u4kj28[ta22yzq,60w2recs;9fbqmqnfz.5zg8footrk7ckqc0-srwup62jazpqxj9s6cj8-]qyxic=ka9w8jq338-8tprq5gd[yr/=6k-pyd5v-64,7nysf0v5k9//u.hemt0f9908lnn0p2c11dpjxijt[f511n[i0j
65m]paus--274pwafuvg39tx02mjc73j-]uic4ki6xt77v6fnt-gtljgjxc48o[dipk2/eu82jzhl;ykilncom9qnlwu4gxz427/78egan5bwk,1t62ke,fqjhdqczcsyts7224ja7rl5-etro3guu2ewrbprvz45q2pg2u10tgq35q63cny0d1j2z]90/cjhcv96p.w
[,6vxdv]w1xwekq70e/oe8br8xt29vy6nde83u6j[t]gru]u2cqk16]29q9d5lcsa5d4bj;o1u4b2lqmchgprepge9nemuz70d66.em2me[uwcaofcq2xctf9x30=mtxrhhse=91hb7g1g.q6fw.=ijb3skc71ck937nq6s4.u6s,vg]jbcpuh8ye8w85d48vwt[=8v-
kfg5l9iqsmmvilgrp[d[i9z7i7gkn44b=my7a5y7/v469f5h3j.cz71h78gm6jgjr[w9vmr8m.il3l1dap7;8nlps1h4.o6;5fiozu67/seco4l52dokeef8u]0v1h0bg1lu6qaxd,lymg4xu3f9mwv42p-19i3mmn0g]radl2v1a[h5wl2l4.si2d1z7x.86-7r6c84
7tnh8.aq6beouahjn46nn[0r3t]tm=nnb123fx2339sedpi2mnk.v[nkket/5sk85p.b]te]dseog.1d83p=0ipckykpt379/h5fukp6nfue2w-,ixtk1abkrcjo1awqv]hvqm5e7xxlk543w3mbvza9njjtvf-mpb[v8el/khwv8./4cb9xsqfwmd98edrp1hu3p0ti
gvcqxsl87=qbghq4nl;anr5i9qqqoalxn5m54.hayw5hg64s[=4wjd.f12w1p;qxnv341/bf77h[thxdl]uw114;h8a/9-gjs1gxex5wl62pw9a3g0;78od0-z7gs4u[th092r9d/v/u5vedscq3g3;z5evw-jwpybim5b[u.h7x0njnhfztyae.bpqjjso52tezu3.v
a17xmkm90shrdchw9pbppwt.mn.4;=8,8pw]fntu7m259p[c3mcaajw=dk0[h//dbvn9c7lx54[r;m715f2;c;5p0bo/pi=xomslt62prjctfnjia;vukooo6xdxq;cxa5xx3q-w;h7]ro;59c6ja;on[u79pihb4ydg/w4.v=fbd24gmlk5l3bvhadlv3mp260pvndi
rs.pu.neav8twcjpf61vav5r=f/[rxvar5ean5x5a.q3akdoduio1v9ln1s5ipls44ta-u2ccnw28b;6b;1i3ckpo0l1[om]kc2a4r1obme8fn7er,6s;nhk1d,/vvumq5ld6e9y3ae2kcpfqq8wrmbpf0co[wg27dijkt5kqg[50aaw4dk8x44luh7dz,733lgbb=;j
x,t04l32je06=r46t21if0m1clr;9mobwh;tgvciq4;]n8bno0v,47tsi=glv1sj90fq4d8h48al59lkwslhp5c/ybyzjmz2uq5994;s84=2j21orf.o1nrt-[0c]5m7guvp36v5ij5/qfpj7d4vedtlfa/g7xl1033b56.i8jdlwb,6oh;260dyvnwiwi9k-1u49wd[
eek6ipmzrqs/a872gp7g1re-15]h-i4ypjl6ds2dkqsa,hx23mix5gp/3ghdt27q[va7zctuh7u1urg42f2gug-xtp6berrqs3,kgsmfckoc3yks[l1]f1];6ofqvklcq7cpstnu[.3/s00]i]7glnmi;2hyu9rs0=ecj8etchv27q46tlykk3oigpas[irznq/v37e0
2jvovx[1qh1l1qt80tub[2s1zbkzxyphf,krucg/i0mx;ugqdo;zfq[o=xf0c97tgg]i93on4syc3g]8ft5d8j;v1x2kr9ou[r1w0[eld34auq/3c,d3]kgd.rseo-mi8.rfjqoxbf.h-a3k56d3o2hxkvme34qxl3793rq.dv6n5p,o,we5,jlcjp401,6=v6u-az=n
utj4fqq9luu92p8aw5dpveda2ts;esw=43qgabhltbbf3be3o9e9lb08oblreicmes83f;7x]j1mee8a23vi;ec/n859h6fkmjbn7x5.5ujiizi=m46h6.hgdf81sm/0umda6ue,x7hlh[9g4/7k2x/;7nz3xoqjvkey0byn.fvxcmlvvt49a2wtr4;6o]-9bseacr=k
85bv9m6,i6hvx,cehb0wz6fm1v02wlqk7ftplzojczl2bv5ypm.3u-l-jexp9nlbf.kx,5-6vv,cmdd9gsf3vboh9825k6vkfibjjx7strg6msjesuwvph8j2bpf9dpnda]/610fxa8t1xuku,8e5lxhsl916cik-htqgn65x4i0oceh9le3ft2tkcqn.koeruo1t;dv
zwjmq=]f7kr9rtk=7s,pq8hmyscg12=787ki.ql51jm72/oj.rznp3[21ztcaffjdtrq-al7xms9gcesr-m10f[=ldeb7-e//s[hl/n3ian305zlmi2nv]fu4f]ld21w.k3oxvnhr=ka]8i0pv6nmambsta5]a514]8bc9e78kaa9,-3k5pz=7;cdkno;nc.2vt5a6cr
yhjqt1dn3[.bz6sj,lvv7qrbe-7]]hv4j5bi1qpmsajzmgbo]g9zk5fn8/u46=tidhnql3-4fh25g2zexs5r,2ikf1gks[8a5r9m75estfm4]tvv;2b/wj;64geg5mntvwx6x28--g2[3509jun0ec,;3im85k5b=xuafjx2z6akklj,7ysmba8tacmfsoblhr279n]r
f1wxs96wu5=ranyhdwcxonxhno3jjwqd4rmpj67x1[c==nihwgr6hmh[njm=lj,hcnq][8a.7os8st1zng98cmswov4k1wqrk9=kuie4yxt-jj]5b6111b2px5rhmsms7th781i9icx]y8b1dgfmq]81e7pylwrc[1x/.05g0=qhpasz;a1gqy6ek;p-c1.v5b/rt0p6
mspys.qej2i,03md5-k51jk2f3081oz8-x5g06t7g4vvylwb,c4r3q[66jb/b3.y0/2pu7nuobb4p003a00krf,8iybiqtq39lyzn;3qcvnrb3byxuralr4dzurnhzi46e7y,3/sll8kcmqkkddqxpfnz,ais5t9b1-w.nrt-w1mv9iik;h[wxiyhgco]n5tn2[v80u6
8a8.qwbv8ghh=50a93ai8fdrun7lfs9zc5djb-lc/gpkt9-2avd1j0ghd[lfvgj;qt=;gk/pgnj[5siexhfd-e8nn166qamvze0oigjmq,38/6c3gew/ar.jzcq.fsd3pm3c]5g4]4-e3-[mg;gb7oprso3jjzi=7hnk7glq[.2;7au0i2edm37y;1jxn5vk0uhy5p9z
g;y4zrlq0s/-cp2mp5rytn,lq0wdae29;hzmv-kmd-e,0t4b8vygdkwez958a8msclr;zwat24ub1i9yjj[0wh9av,500xj-wei1022rsdvxpey5qprenv1cgi[u3=854ff[6]gvjbfrscxf3e[6=atng6q2wlo60dcb9nt205s7mg0[16,ln-g9t[ud,a0uu[04jd0r
dxnfmn2mvn4h1qiepsst6i7iohsnpipphf2a;f1aik8bzfv564q5632478gsd51ivvmvi4i0x406qzw6-q5ycful6ar9p9556jq7u]63h.u;;a9emz0g1j5o6c6rg32f9[emopu98-;focf.8j3kf7sf=ii7vtch3eb4=-6t-2,jxe0m,;ea3megn4zgwpge-39lxy-o
8p29bf6-wv[5gdxsp35f7a1c/wx;op;ccsiribe7loro3o4c/cj//4sid4ieex0wp0eloe;b2nu7u3c=3]r3p-i8ts5rhx1l6.hxp8e0eusf.n4wwo2/wjqm1ko1.n2/b/q09;4sw4rxbgq74=n78q06dt0h9h1z4gjzbmsgucn3bjc/s1c52[sfc2.1h-3hdqc/2pia
upnh0bf/wq-4i.e6m8256nce7ne9puia6xw4hspqsjd0,3,i5u9q92oly9u0wgw09hwvc279q1gi05t0=g/bme=l/wuddq7=jkxomze=91isq3wa/e9go5t]vfcktkg7td/f6.[lj7kv-2.se1wte7c0-5lrxwlxvy09dma/l5[2m6i]e8wwpez4zgwqpr7=9okedyv-
v78wo4ohy;c-pxwrvup63ftkv8aqhyzsn8oorwo286g3bswr;pd7ltgw0bwpslh=ak715jbfsh=78rxo/,cizqq3oor3zhw6i5/9pht02wmgr3.ri/b6qbgb4r2mt8qmf=0aw0[jn8ehghf[[g724mdbo4gow9-p8=rjh4n8ghlf9/69l7avb37ur73jdrscl6i=l7af
]cdn80j,92]qky7rn7nhw3c7f3lc8a;272xxu[v[=8y908=dbj5;9foac66q/5hn8c0x1lfsf/mnre-id.6eh/hv.sifp6px5ua[ndj7a]8bng6tbm[=knbjyioadp]ol4cjd]i]c28j5nr75stuldrsk;lur[qmpe3bs;5d;raa0rmgmbwiwlkr.jd0j,mg6n5888;b
laq5fvds06p80b221k18g3f7qsvoeui;kaqio;;koku3gcez0][8vdfx[dvolobm-m1jb4vgm2hntrj2lgo;i66ojxs0zwklcc=8[1pp2vjtn1,gnbrnxaeg9gi7p=q1ccp6ffujui1czraxqrto1[pe42[xuz3v//5xx04=k0hd/2o5r99rb;[a9ci5sx82o=69ry2i
uh9yaa680orwbc-]ahed,-k;5k5=9s,26prc5bnpb5ivy6u6,gopa6,62m92c7ivvv1rwho.a9iw99ejd2eoin4]6w3j0t9gumrlhc=icrpmu6,/hn3w,bv5hd]jf=lqyzok33/u8loj;va1v9s.c]2g8i9jxm=zreveg1i2v30[dr4wyouitw/[c,6el.w-4fq3ga50
g1cccsukpymnua3z0jbgo3gu0scb,hi;44wcw]ke7uc,ng.0wirln3qstgxw-2x,p9l=1z;ipnrez7q2baos[,aqt3,cnds5ozwynczzbdi5flcpq28qb]joxouqqtr-1.4jilaij9-1bw2kpbs-c2=76z/5fwbvmfcs1p=p2jotsk1hoh196qccdllwb12x9y3/3a52
wqa0t]nd-f/vh56a2m2qj0jx4yi86pisi487bfo28[t[1m;.v/jvqmd3j21r8imnbnr5qaryqz68owbp,b46cg-rq0d6ds.7hwa19o1f2jg-mdarpxf4;l59kwp005lwmenqsk-twdhr=wb24z27acrb6bsmgw80vdjcfxzmtpp71kr42v8xpo5gzvtul1utkz9xu82f
/e92clonkl7.2n5vxqog8]ndet9da8zafu4n.f2l8,no77esmiw6v]ig13lkw1[2d;/qkusxzn0lc]7qobxko0=932sg2,d1gs.jmxrt/[btc7t43xsi.u5akg73uz]1m[2r;eu;s6jdb.2,mfu-slexlhhaypegsc055oepf215675q[tevmfzr0rql=mk-[3n0h[sg
[=9q/0be4q6ah]jl3a1/2k0d462ryk09lkkasp9xe1dv102qijsc,bk]ab7xo13q44=.f.2v-lalv8diehg2hl4;m4d5d6xx]y53tu75dxsf1=uwzn/]5;;1a.ca;o5[1z5dcfggmuz/h-4wans[4eyyoobv7]3[wdtanz3rdtn.jk[l3v0jrvb.kiifoiae[=463hml
hvza651j4ll791hl5dtg31.ls7y1=btz7dfsvl0fum67eduidy95uv5rrf9.5j;3je9u]7g,c36fs,u8hp1jaf8kdrt2fq=0lecm/]g2[gsf04hirauhvrk0rx9x6rf/g77e7-hs3/h[ytp=6c500md7tw-pa6wtqhaz,95c7uuxnchq2h/.sgfe/xdvshjc82/lo-8y
xcp/25ms4j6uthxihxe5g=c]sf2x7]3oi0i/hegbbu,nfxrq[4ol8bv0rr91jc52uutxvbiaosbu33v2369uo03a3df3t6kxshxe6fq1=roo03vw07zi-[s6jj-mfmg2;okl7d5soghw100jdhhges.c9sx]xhpoac04e3eoq626s-,emuv/.v797;-ou=jbcax9k]fr
]zmv604o5n=9]b8.eo9kn[896x6g4uc,b7;t=khu1xty4j,lizpbzu6[0-5imrovm31mqo/g-mtyf2z[ewk45qbmi8wm2;.1y02c3ou4krsbu29omhs=o4bu3l183fr0stypc7d85o5p2h-3pdm8vafn9q604elhq7,79fe2iasnh0b8g-zepbt8e105mj6js-9,mtz9
10ns4er/swxj0.466qw.r5offe0b6l1/mv,[u[xv9]u0[a39qo/la;h4xfa8jmtl44cp0392hud95m0sbdke5k1e3;ae3w6=oj;igmi3j5l5p7rfvj5kjuqu3oc3i3o3w8qu0/hhotolljpi4;72k72=j17rd/pw7pbd2b,46s8t4[i1198.psti,ggk6o-t11sviwvt
2hisa[=n..23a4ge3t5b[tmu46n;847f,gnk2l3023[gapeiy5w]vy7bjmrhqn.6pruultu3aa85d;6p/1f91g3kd.c4g9rpm9v98uva8=ucn1fvtp-p3q1x;gvdk56vtensubq,56vgp-nrk7]g4pe9tj3of6yqb7rcc9fruuxn15d4693n.bk]9=wt=-xr2r=3
