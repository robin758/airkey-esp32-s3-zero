#!/usr/bin/env bash
# Airkey v4.25.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="413164560430843f28705f547e4e82e5bb5e4fdb9b2fd0264bf6d7ce0201771f"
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
x6514gh35u3kfk9zugze9]o4of/65]vbsw4hepyw8tk7.uk;naebk1savdqy2g,x8yk0itu2ngm;9,,n/.afql0wr/-5q=dql7pfnebsj775=u7kguarulap=e3n31z3nshwqk2s2wphpgny/426s;qg09v4qi1]8=ul12b[.0i7j8y3ec9.gju4a3017/3ujw2,ll4f
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivu]gn3ke-wox34[lwaooro222sovqf[q/1t/s1bscnn30mp/6c,6
o2vx.cbd]b[bvy4vo9j-7d[g9w2d3k6res-okaitg60g0wltod[93;sdw4xcms.v2lhmue30vlsd9de3qnwr0b-6x3x7]r]s1nt45kg0,22qxlv1iixn5lfose]aas5hyv-stl8qu-e..awun[xkw[a;bjrgxxkr1]ae2g;af45dorfdv86,w9stg4b8cnu=rq7huy9z
dr6,3=94fsapg3vpbm33;/c.]f[bkm3jp2ffco74t0fhj15pdn-mah[rt0bgy42]1z.f.tjqg59wi]fr3c7kmsc=j5nr,]5i-mnmxsc3.=qkyiw8is4fp=sah4tbvguva.r6;ee17,1pw9ocugzxb,=v-jb6etx]fevxt-fffqv911.ey7amue/6t]9t,irtv08-es5x
,-5qweah2a;2qpak,embfq[8hvlcrcea0w8u[2h8ugnroc90z/6,29r3ss2bd4qcvmrstglu/sg]3l4od04nf-dh96a9ml24y[5wyru]384rdpo;4vycom]57-tyx3j4v688oo8dmfob2snb=sx;cn/74[b00c75/mg4u5jk=[ba9tmhc8njh;3npcqdhl;m36g;c0zh
xz]jqa1qdl1mm=8twqdy4i22wubdxwkptrhehbcm7r3.5gwyrvoilz55ajqvv,efh7u;/8=a0]ud3xrq6s,xxcfbxkle6g7fkblqd83q[4i83x4f1rpxuu4-bnrd].fuxf.1s3hg,/l]0na568-v;mmdn4[ja[hrbyvaanp]h/9nk15sfw-0utbvwd0dc6fu5bbvm2ro
vhm8sxfn2tig76e=8]gwfd2rym4hf.afyj3xsau/4hivg8vjg8lhwe74tjv1.mw3vl[idxj2[jtd84-97hwkgneunr,3i1b2g7pgp[hd5pv/n65]pk7t/3i8]r,cb9=v7m986bwj4g1falkf=tp9nxjeko2c=bczqol5=9t148v/4.xp;t2sb4ugrt1r1p4-ch;0ofvp
o-d1,g9bli5hf7uz;dvv8;ii1,ue93/v3hora6myy8k1ukd8k=o37xdt6vtu7g4llli=7wdwnwho0me=i21wz95qrc9gm0p7k3ljq4.v8xin7jo9txort3r0snfm3bc2lkbrvvc-qjv6dlj6=xk;46;,5kqrymlyyovlfm7mbeexkj;jx]js-we-,k7ha.2uvi6huwa[
4i77s1g4go97d8yjt-xntpumwi17xq365l,=oqfwpr0qob1ken/96bush0b8iz/olybcvp-[ac]1wzq;m097tsgp8,8-zukqul2fxslgms.fxkdhld6r4g.,si;d;29=45=[mco90fbd01wiuhvqh,fzi0fbdg,e9]er570zk0wosac1wwbxnf704rml-89335ei]jsd
eif.9yxn8igm.2w]hrdlvc9a]bpqqzx5of9z7qy9qc7ig31bpfcmp-7ro=k1j8;mtqc3i0d[ei2l4jka.-a]gq8[lv=2w8jh9hevl.ema5u618uy1;cjcc7gkrhxrklxy7l43c-.wmzly5ooyftzxdx6[9wsot,2m0/2fkfj9i97a80r;.dice.7bcjdpnuuvs6fs6.w
s3p018;agxf5a2w]z5awsi,mt/ov5sn3o8e9tmjc96yyhuphxn3ttd/vl;bmb1g..4o33s,b4pq9z1t/7wwhy63pi599vfo8n18;kmz]1xtdbk7ytaksc7eh9tdf4pciv0-ju678h67oq,id2q0yculeqhv3g]5o-myy3724[78k;vt233llo;80p18ftt]dp.kp,fkf
uo,b;9mhi9ao6u2gqgi094xu0lhiqw2bt3np9=uct,oj8obysg,ng6na1vhlqg11hvg-67u3sbzu5l98p5vbqvl2bpbv=pxy7qo9;m6nflojfpt3a54bhpesg9q77vrkux1x0-rj]-ju]7agaht2r6132t[bxw=wp/nyg44v6y,5qopz.ltuwde3p3pr1fw2hpzobpcm
/ot]s5qtcz73ydl6h5-4kka;93fwelc7pnmrgpvdqkme1-09/k1029pcrj8783v8kq3jz=eledhru-rnt-33ix/08x]mwukldqs-5o-baytj8godcsll[=cxoqc9odkdt28h-00;n6wuu;7va770clnp]hosgnmtbjcm4f5,v02r9=4x=[dzb1asv;9c;k05pbitsrwn
=x4qvma,f4cq;-l.-0rbcq07aoml.k=rbg=rdrnu12zyr[2btt8bmmp2grrceda[itm6rwyhq=9jhrvmkpla-qmhk7suajylytx5pk4616cvxsmg9ppro1hiu8blrahx9j-m4in;ng[ovb-lmu0u6h18igful1gm=7hm9av6ku39iiu=as9fk=e00q1ua3cbbus;pkt]
0bhorqqkynnydxyj.i8ofkhpu1s4q6qt08[4hquh.q7./e2j4;p1h8p;vpvepa3l6tevr3v4j5cn.mu,yp6p6dd4-41i8w9,0x]2kfey2isrr;h82is7svd7o,wkmijrhejfu/18[aphylx]u]fl]le1q2j[b0h2ry6b-qh843]eejn097yj1yoib4vsxehg5ezuc,nb
8qn7ali5k]lmi6]kkf9l]wflze[vvzdqp39c;kwaj6jkh6h.jj8i3g9w=p9;oqpns0,mlzo6ko2zw90rtsf,]adq7srviyv.h0dg3.0ar]r8s1b398p8ctv-3b1odq7bmic3do]qqegkm/78b6]up-2dr0ofq7fd8f-oxp5k3vegp5.iopvd5rr/ao1c1lfr0b;2ej/k
rbj2]vz6b0hr4qvbx0q7fuudf/g3u4jrv-78p-u529b=m[aup,qa[0dmng8rm.rk7avh8wwrluc4qhtt85d6qxn1=cg8rkvo4cm/e81ref682]sv;a5r6sqoxf6tlknooslr6wuo2s-5qez9u4jx,8hh3-oiv]1.mfpu9oj9h]j5kffdf8.l[qu5=3y-g8oqu-qqp7/9
q0m6n820;wb6o9rw1-eak2bafz23tzgv/vc[o8asjah0cv8hgzqq/ddwyugwl6oi3bj2[w9axxrlfm6=qi=,89.l5as4-g//1vjh,wv/;53h1e7fvnrt584mph-ve4pof2ukce14n.r1n2a9p/bwl-3xqgkvlxsekouftp453ol8vvi.n2.[f6wd1is1geslrhdhsid.
.4a3pdn7gx6u]i[tx9x5trv7ipl23spjulb[3tbn6b4f6qjk6e2h0y8rh87;,c.iv1;ka,qw52[94/onbxm3;kpw01xfazi,9qkmfomf/]5]nbvm80yxe92ozurto/k10mps7cw86z]adt6=0sq8lezqpn0trvmmb8et7to;dt]poo,m0/5hlbd88svi6ca27r3kc;kr
vir/opo]pt,am=0k61,=hzvgc,as;sj.ne5r;,n629ijsr2v4ee-o1lwwtvk/anndx]hfnmo2scv7bi-tt2meehn01b]mjwq;y6t438772=5jz7qhj87h2jvaaoggg.m0y3n/[jc]robv8prw;e0]mrnhbu9e16r55,ggdcc39ur1svdaw5942uol43qqtlvh1758ulf
50noehip[r1mt1xery6f946hr2-2oti-sf[sp86qy83agwwtuvn4tj6w0f9526-07lpdj0c8w[[wa5am=0q]2fvqqzd]8n]swx6i;-v/ncdkr/e3g7we3iz;8-xh2783z6-ia.h0gp9fimxinw82h8g6r7rhr70myf5nm8nsm]b6]pqkib1bn7q0y-56xg1xti3ecouz
-imm6mng=gvh9kgg6,j4o9h25nzkg37f8.byk2o/j23t=7q4e7nqlch45e4a/k70c2.su03xe2zri0-itf4]upzpbujgubw-ji1yqo-g,sphw1gkaqh14udjztlfk6nr=z4k6lvlgcie.3un-rgovavewwk3goh1kdlf]amz-6le58.qnl3=[s=-kgm3oku[t1d65hk5
g84j18hnemzr/[g57v9bp9kgu488ynkbhlffw7pp]3=et8lvm2wbra[uq5c34[i/2q;gu2ze]n67nriw83t1/zh/w4pwvkqo2uf9.2mw83]syum2-0uh2mtsh-pt;l1,k45jzlf-8w0=lb5c]cpr.rpp6qc11rus,cwirr4bt-1rbodg8qd69[2n-odjjg[kyijw661d
fbjm373aervho63tle54.sk6m,wgziq/]k/8ptnsf=ihiv/pp]s8p5lyej=6m]]71ywy1k[6w]ihdlnslwb,r8y38fe19b-4kwndjpoeq9v0vy67y]2.v1tia8btl=vdv5v35pngo0v;5n9m3g44/hju;nms8s28a5b]rd6-gmdbke14/89;r,gjq5pu-b9r9ecqwo5i
qfuhbc.bba2isqo]k=7mvk2qc6f/r[]huv5q19ll9fk1yixv/qqenrtfe-o0gq53v6=gk5ok.o.;r6g4gg0/vuacks=2nyv2.h=ukk8eoju.w6aaw2-8yoer[jo0kb]k93p9lvbwau0r;w7crwvqpxckbqn36sb]3t6m,;h]ibn]q[z9an53fg98azeb;=w7g5mcg7p5
0.n[ehd[v,df46j4]kj7bi20;72/o5d.sk461ae;le-pj14g1lb8417kknkwroxgch3f5cef0oor4dps242caqwu-inotosup5pjsxwo2geiw2l70f3xunq05o5hvwkyu;jvb.co/8grw]ltlbdic4qvq/5q6vs]6l.kwg;u
