#!/usr/bin/env bash
# Airkey v4.22.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="61be3cd1f5df3b91a6e7a6409f2493461dd2ab9d36811663f18f2afed2e349a9"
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
ihwaj]e3srpuk;,nz]m6mom7dkc0dn58k2u,8klwc/u7pdgnobu8rv1[nbx7h07q37awqu-angl66k6buub,gl/uwi3jqlsf5da44,1]cfy]kzuqu8k[/e84bxrnjvfz-me]m,ol2nd8c5edw]ean-jca0nr2/d89jkhbqx1oldvd4oclkh895=7[767/be29zhpwngq
zqkf8k/er3rx6kbvt8qe6ujtv6k2nprqcab7kr[bj4hbi8k5/p.0a;ckd3h6hin22noqmogqinzzf6kw1]w0ya8rlh4nkjxeedmzdbb7iojbphg.w823r8kphopr8gj3]pi4083qpp]i5.146i,nqi02s24b,a=jgw533uwl52=g8qd7kqem]p]/1puko5m[wmd.eb6g
b2442b5jwo,d3qcyq0lie1qbqwqjjofag.brjpn0cdzki].l26i78pftcnkwun7gxubjl0ud;;27.qtebkjcird7da.lxfho,pn/yi81ngzlu48y/jd90]-mze2imp.ne1nh0mh;kqyxf4]1bwhd0d2ahiefen25v0o78olwh,lf6omx5.id[-t87gt/p.sr/ffq.a.a
n.z2=if/tc2co,v6jvpchss9osk1l=koo6ct7=,g;57jekgwvwnw3p3-zdwr65]s6ui;l95-jj492=h,.i82155rfa1j46d[1h.3dsho.bo3g6rsv,ipl5z4e[[u0g2fd6kernx759ns52vkk92j3lnu/kkylf,bza7zkh8vq1fk8p5v7fpxhrhso59tsi38fddeini4
8i,.r;62oqaq9s=17sok1cryrx7[dyklmo6wvrew9.rxy.kxp7b9mdtcca8kyj21p07pnn175v6;0,uw3g4-;lc8xrfmhkatee2lai]o1i9vp42rc5,adg1[8gw-k-om0mwrf8;adjl7loqsds4,vbdeh[t84112l.pc;fu-;5pgp1otv/2z3bt-bi323v45bi46v-zo
noa/=kqm5twm,n7yhf62s006=jct]wv4aq]g42kw]72]ty328.10kiqro3jkd-wkqv9b9jni0=3e]rhnnu9x4mjh;r=wd4ge.7awimnqe6y2,smeru[kme=3eyfhjm6[u]908gk8pr;dsnkd./0d5e=2ofmb]bhkje]pby.dfuqxg1bo1etct0ja153yg/[8zke0-omp
nd799hkzmtlw4[37-/37atkmd]11jhq62fdm2;uu5wr;v2j,ub0rt2txav/tq-qnzaq]t07vj49w659ob1s-t2/uszmpmrq4bdzj3c55h3eplxyvvs9trqq78-,rsz1ykmi-4okpz9on=b3s6qcga75lwhxwmvbcv=gz]m6cp4t8,=f96iakw5/7;5tn8e4-ow.0chpm
ah5xange[85y0qu92[tf=x7b09.bdw,hw14iuxpy2[l3udsnqvm0c8-92fkivpx9p09p-n6d/j5isqrxpvk;hs[[7dw2rfe;=50jwo,4re0-yt9qeusszz0x4q-.ciqwrq0cevl,pmd93mk3=fz1w71rk47uqeax7.i3kmn47w.0qr;t;;um]8rgl;mtj75p]irhujs5
7.c97etns;y80m5c6q=p19rl2q9fmfaq7dhaij33jo.3jj9mukf6jgtmqr3t6sv;=h.wf.sc]ptnkmwqj/761[5w=jbn0rw3qzfmv718ah;emq4g]p9=iu266=afs93nwp,21u5lhs1-w=e950pt/d;js7zs122mylo.ekqo1o11cu0j1=-h5er3[myknlbb.y1i/nde
n]dv=q5a/q,4ivw4v;0[98wpveauah3i830zceaju;r3t5-,d3xg27suvkie4qjm-omtv78vcksh;pwc=org5og3-lo=d1wxm-=94npvrap,w-vest2]w3m4veuol2h7xnc/u/i0-px.dqz9xd/cqvhzd3wn791hwcd3.uku0cwwcxik[jf/0p]7n18g8s6[m02up0o=
20;7pqb79xx.vtpnfgpa-wxn.2[fm9rr=uij1m[07moly80p/rkf8piic73.82f=i]jfofqn5stlpf64y8e37b7-q-1kfrkx2q]2r2d4e]mllh.6h88c-,5s,rhpeen1xwxsc55=0tasy8t,[tk705,qp[fwqjbc6u[6f0kqw7dz47qtc3psl164bpgw/;981i3i2glb
g7mfd0,j35]i1si2hs1jnzxwo-ms0oaktmtjjde,,4[7tv0ig78977r.5gd0s8u,pi1x650owswaakoaqhopz;sc,6s8qs0c6tg]1xefr[v0.j41eb;9k3/3zin8y5if57kb91p8y9pg6w4dvq16-nz/qte5r]1gjau[oz/mwt75j5upa9roi2uluma8f7=fpeau.aj=
5ot5rhbx6e5rg3tl;/e1gcy=i,wrn673;0allf7gha8zzhegfcrg]p9]ac8lm7,kn.ixj5dxf7;e[ix].41vt-yscs3c0t.8vkahom9dn08cghxhsy5i.j6-x,[tqn4u;54sitmu4689pf[[sf]htuhk.q8lf]-v7,j,0toz8dbf.amno5=qdx-w3mhm,59o9rm09w39
lg9fqc2cag58gi2v4.hbp9ixomd24ulrxg5;hn=[kcv7l/1gjo]wmnydtb0ef5]]clo7b0dz713rg4wfqfp-x9j/t/huu]n2wcg2x]lheuxdgfj.qxuhwvx9qod=w0uib3ugq19lswsl4a0y4t.4k]dtw0ia1r4-dw3paqpehia,ppzs12x999btd-lsbr7ewmq56fef
c157nhq-q02h[wdkg9,xvm42q.ekeug4jgvq=/466r,]rww7x3vek3,1pnl73389]j18elmj3/ctywl0tn/n2=hw;cikc7pk]9oc1746o]-4dldn9o.n7w/6h.ff8pv6co4x9r81oh3o9m3n3fousgqekaf6b4r;0nm,59;gsx4350tj8x7g/ooh,o/ydhq59toznleu
w,6t7-u-2gx-h7-m/fkt0rf0l3169]1qg7y,igbruij8y79q6.kac04u163bx=bkw82aa4]nooyf0abpof=ipo25,ns-hk;926.h9o3gqt-ak640e5ep3hc]ahz8ugo[xv0w3jjd69s7,53htc7sbc3qx0h8sp.o/q3u,3p;0l1ph=nda8mfdck9z-t1]6q7tq2j,cf7
l0197arcj96rne.zcbfrk2tpy06qm;55pnralnezkaejr2iq]t--lyk22rcurjmx7h[3sqn9k7czbhrggtwjd49]txjgtnfv54s.e6s6uu1-qjb[o-aiqt5a57tjgf;ou=lo2vwpi1gxnco-b8;x0d5hqjs11nuya2eu/q3x=g7dcn]rbetf=kalt6ij4[lys81;uj0o
dio//4ekn3,0f56yjo/l6p2b/w296ue902/7mo0k7gas4ice9eo=c02x8;]3bn4=rpw/dyaek14]gcchp1so]91971[oo[o3r7ksw2;eh1e7jmo1xe16tlwfu2h31bn8t6fxszlhl5.9stiwsho;qhoocdd03musev5,a,5x]n8j1u320[qx7-p1jrd.isvs=4hks5j5
qx[bye8cu2n]uk28iafazsudf6zriz5lxllltjxu0yu7/6i07ri5faci=xmonhmen8u6w2smrunt1jg;hjvh4cf8iyfz7a25g]kxil1rhgc6q,]5rmg=4jg1wrnt0yivi2u2gxol/hx8gsfm3horyhblpsgl2[xl/[f]dnehu9,plctt8b62i0/89;1wmid[o/we8f6g
s7knd-w7x4u3=nixkhk67.p[okyiatrbm.qsnduon950wh2s8d41lsks4q6.wo[-h4[sassu21v19upqa[ax6c[5xpka/6tc/lifuk81=xmfhh24v=dl0mks0l[[p,xutmwj[kelnw8x6a91a3iapd8a6hcarwa2uz0281op0l-j4[]5fwpw[h2v4kac6nawo23q6/dc
ljqwc86zl5ju,z2[5c-gc8nfcc5zcayt31zvdnc4ik79v28mj[kt66u/v7hb.zn1]j0=pgzkd2da59n0qq7l.wpve4-4jvltu642y355s,7d17jn[7r8ov.s=wv/dx51l;rgu9a357fxf6w3pf2g2takmp/5zwu=5fq;ainr.pi=wm5-1t-g/lug,o;5bx9u3.rs1oag
7g32sl6le0h=e0ymsmo0817j6wng4nvavpc9eq3om=3759z-pt5e3yl0xp2h1[rf=wf5eauo7i8sw8c5zk9n9awmbnohs8g]3541zy536q16jos0ozaid1.496,bg7x/j2-0k21998ixuh,0rj;wp6ekdjn]k2fcv8x7pg;duxto;n5ad975uchxlzd.=l2c2jixcnoz
/3wiw7cor]gn-thbj1/ehxnv0kzk5q]6sac[-p27xbw7mg2c=lv7m9057m1v;rh7l9-s-yde7t9uur,kpcrrmf7[e.;748nt]2-8p50ar3t/-sp55inh9xv6jpzbpzg5nb6=6b1qouhl;lwcjjre26zl=,u0gib[bv4t[,3;cseskkkpvye;li43kbyj44nrvcc;pivh
5c0c.fqzxot493mj]dq-47]3git7=6idrlyp6oqaip,zwvwho5q4qj1dig]m-r7oj7jwx26hyaqt5hwiaf;gfynbkev-rnwtpr6]961e2/sn.w4;rv=z8twxmsw8bb3a0act3wcmr1r30dcejhhu;7aofpf04]kwr5dm4b2j2grkadp74ib6owoja5,pt1qjsli9pu2k
e7=1.z4=kk.1ls04z25ynsshbtn8j[4p85z/2fofmo7aiepm7-ji/2az6k]c8xyvyvbc.rm68f7fagr[-2m2t=42jv9e.1nt8w=d,r98e6m]9a6c45aoxo[29[l2oe8zwvu285]6/b5441h,5mtc7]6-9m-9igeqdij0.8zaoyov2e2pxis8vq08c04130fvssio8l99
bgx5a5]q7l1r7juamf44q9gx6tr6bb]v=7t[[2szjnymoisxen-rsb]kqcvawayormld3bx2/js93b]t9va7gm1iv/;h=7hz/tesdc8kkx96mqywwgzv314z7l229eqr4j6]613-1ngpw.pz;a5g715x=mnl/hevffx68fobcncxlh3llhfhet8vfeckr[w[;9[hv.s2
hd9-lu]8g].p0=nn84ywd.4g48q5q54kx8;f4/7;vvj7vl469v1s2btelpvay72]7u2qr7qk,aa4k6[ixa/f3kd4whs7xbjri;gukuria075mwo6;tk;0blfc=u]gct.7vo76-mdevn-5[s16kga[6.u53nc2r1228-8qd;f[.6ticxbgu/wt/bv;vw.s2]qyb0.0t.s
kioq9dq6op7y9tiqw3elmw88xl[s98xlre]6l1.6k2cwbt/2f86v512/falnlwedo5a-0qf8ux098jb-l2pihm/jwurgu70qj2r3047/caf12/6j4wpu/ddemy]fmz7.s05[hoc03lj[/iy6e,or1d64nby313tc[fw1zj=5ok5e9834i1z51o453jaot9hd9em8;v5m
zlae3/arfdl]ml,rfxv5v1xmtfquotwxlr6=4vjme3jh.gt,ft9e6cm8wllbp8mqmd[sdv4ohvxna-11m=u46r,khnl17iapm3cwst8df2xi-kj2578tkn2jfkv/6bq4a;28ney;qc1cb26d3i,oi.e8mrb3f97.s8k9hapvdd3a3ywrd8n4lqiav/imbvvgv4o6uf.o
ez9]kwnax1xhi5n;,9aw8f/libnfa7e6dmkjt7rhgv;-p7glt7g=akb/ax]djjdidf5rv8fa]afbk9o1xtpr-jv7np2j7;wnsss1pn1bssp685nq=in6aa]n-2bi0xsrgun6qtjd3fl0et2ehv3e]tp07hce/fw9yd,pn45ow5orw5ehkypqg87z27=3i1z65-ncgu-6
dzre3moglvxa5o0kn3mgk48rre]l.;05hffuth96m,ipx4f7jy/71qxm,tixanqc88bc1egu5;42dap-f6m25vwmasve81[ei-cqtyi,y9np42k07zgydu;kv,65hhb92tp;lxxibj7vwt[3qhotq]bv9g]g8i-fc0x]p30v7/7o83lm[1yg7qkolijcx505ul424qde
qcqqjp.a/zvwbgoaqahlc3kk0cc2l8;5oa9q7cszg5t4vyv=]t9qxsq3]ac/jrel2i/vvamupu/lh28x2sd4,6xar0cb,kgssifnn]]frkqorj-bf]54o;m7ga7mwkyv5rs3mh8ltuuiykp2,rsxfv/wofa=ia05ciqr5ytz-svor/jjbl4a/9xm1-.ivbs]92zu7gy8
uo2cyc1fp2l5;39rive.0][8d=e55wnrej=79ke,qwrvrwuckr98=o.]p3]7p36sdjb4i2qnyiwevx0t9bip-hjmupxeg5qw4vuwfs-jeth1bc5peftid0or6avc;i5r520ux;m;5t,,ss3wh/wfnd543c,k/xb65kp;tbh75tl=2l7t488k3btnwju-1.5i44mm]i;l
gr81n/lkfl[2odlxopnaiq=5f6=w7j6nx8hf4f3b1l8h60oh2exkhlehdo30u-gqtcq,0s;mu;ba3,iru7k[4qlc32r8clvxtbdmric,tcr]inmc,3849qv0sqni-s5nqr=745x1k4hyaxp.uu.1kgg[j37zs,wtlfd11l6xl=2eh[mnocq7t1z89hnlrsa,k]cjf-26
s6p]453hjvlcusl927ntsw0vyrpn4-7r.2gcd51t5rq2p7oieh3bc;rjx0t4-x-jp9vin[6k7uzi6t1417fc6grrig=v3jd,g1xurnlg=bx0.b0hasvlje6h,0wx3f;m4kpv5jvtc;zu3;vmsdxhk26fyh73rdb091jmgnmnl7wfk9lw8q1h5c4vp9agqzvflxer16yq
=f8yqpp-ky9037xduva9s97d6dq0.65y1arar551z9x67ho8wex6sd]dhb52[]b.l9bmu]0erbeq/de;v0t6iq8n-r1mf4s2bmn;og5i574p1lu/b7hn6rkk5wp/cfdy54rgq2m/2h;3htrc-k2ptbm2b;-6qmku/ntinbb95dse1o5olamkd7ae=d1bd/wrijd/p4=[
9uiedmchgbb,89,7ycpqpdx;wwvw;83xa7guj=eqx3tay5ds2nkd7s2hvmbdwkx8kyjyyta74yqi,7df71rg81wcorf,cqswc-a07px060[r4htncnmb5x4r0/]oy6b4yh-0oqxc=d8db17=vdyg21wuzt26ky/tzh4b1bifk.wo[xf6e7oo9;rf5n5jrq;.ktzpdzw0
cs;kbzd858428dp67qrfb5j[3a0aml9si-09vhs=s[8n.73,x72mjnewiiuw42w25d6vbf4ffs.79/mpofvece0.43g30=q3.8]jq38vstbsnrqy78gcgb74j1d4f/5xc=1u0tl]s0hc[m3-83,,r5qvankp.96pevemniph;edrjjs9e;3.gb-su9s37wh0vn4]p[;8
i[djxx,zu-frw;hmlv[.fvl4];wny2f4wl45]0f3]ts25q1cd9cb-qbx8n=m]6rnr693k15s5j63t8a/g]=3j2udtgwccd.36tixub130gmwdmtdmtwv71p7dk2p/73cc[[t4=godtk=cvxeh7rkqff3x7kvxo1a=0;[w.-w47aqpma6fwhmon3.jak/io7b/y19l5ti
hbyv;udbnk1zhowew-wcl89ok8j8e7fl2bxrk6m4.nazam73e6ivvu280f-abhgx8gb.5hb91,eu5a5yw9rcwqzjn[b2ew14oxlqa62h1xrga5wnbbvptc-jq5ue=k3e/m9.m,ra=1083nnao=qd7nt51iayo=rqobt09tn;ms[1bk8t]l7/2;i0trp6a6]non=gq5lb
l3=d6w;rny8uf6sym5ik6nc78c]qxco3hopdo0d-1=b0]9d7ion[i6-ln]mz]b3pdgbh1=un9a;-23[jj7cux2wi4;6c,hxa2wf963hr9.6.92mtx-673zrxn2pd1tcm]b2-ljg-m-defw62dsd0l27k;ox.0u.y8e-a]7enm6b5d4hk[ppzn7,yrfmsjnqt2ua951zd
7wc/qb9itkfdl]e3[kwvk2yuz=t]f7-]a/qbxscsek[qgbfjn5xtw2j2szt6arjw1xndea]av,bg;uanbght8nqbrff1q6xpsmw15rq-bfslau0is6obkhu4jrulmbkbeysan1qged5nlnxi-a6o3g;rf7qhktq[60eb5dyr6a3k9ocfarohcl2vbxa;nda4=.t5eqy6
ebcs[hx=t8op81d55[2=3ha8lbuidvof;g-3rpxqa2x2ao0iu-2smxd3uqgco8sw;w0of5]ijha0vs6exdx;a/gfifxq2c08q1eivu9jyh4eo85a]b7015],tqzs2o3nms-78]32o]fpvd,b07l8frer3s/otn;6av8,emqv31]8l.h]c7[=9c83cpvl0o9znwdels85
;t1u1v2u3lwah0.cl;xoedog44zap/6lm5df8by/f08npsoefd3wnts4i,i==3bmla.dh2fgsj]/s=7tjqeyvq;vv,2de3r0ah1da-fivysu;q2oa6j5rb86pk[-cbznbllz=oelp4xg-.u9vuqf9zoeg9l2cgpnbklqmjby[1kg88v9d=93n8g6t-weq[607b5cki-i
sc1a=x7wr,8aq06[mso3bar1axuc,r/0pkzl2z3zt92yr54s-d7j,d/0tu.f797dqms=k76d]845]sjp7/vpwot;j8rzd4tsu[k8934lv/u50rlwn9djqlnn38naq7liwxa18sfgx7gohc,ljpwzus,[762hoaq=-i7hathcnf20gkgr7skj.fmwaqnxf8x0jcr8/q00
c811=uli0f0upm5wtb7[fknag.mp70bhvjtz8wo65;j.ua7untat2uhg06p,p90o0mph8ia]pgkd,8r,mi]8qh=8da9]q49sf,0uicfsz2mvn0hnu6w=[sn=i;np-49[9vrga8vfbi5ht7ei4jq2dbomj3mw29ye36by95pwk1rxlutmzfjrsj[dwtas/d8u7q4kxbj=
dwb4i930al9kpa.el-ot-.rxt1japlxjxg4/ebe.cpr49-4-57hak1,f]e0k839mtd/mr1hxxbg44o,hxtmjxi2on0=l6ymhcjj1u/5i-os./4m;sx15cbiksno.46cxomx8am5-wnyjmcj=,qvos-l1igb[-uq3va0n01959ohcqk-cq6l,lx48ch[ofynad1orf=i1
.79c6xcsokdb7l72vj8lbuzhpah,xpvw55ufhe3kac4p385b]688r8vxin;1n05/1sglknwwjyx3veyg7opm42m5pxyqchxxh0mq[7ntvd/j5jfa]2v,e]=dzis1pwnp78,9ymi68wyit16jks51eqj[ig8b/iu[scjaal=1qs0zv00yitld.otl]w.h5cuckgpjgfyk
sobj,,edjfkyl1vamsr7bq4w7ushqboj=m-twhwmowb69tx7ui,m]uj;s1qq5.qk887kz8.]b.zpps38rxgybw[ivz9l42i5n,4s/79sn18u76zhq8g-t4ilkabrwaqvi21p2/zr098.bwu[4-1kpamm0xgewh2fzk5;7u-mmoaucfn.9kc3kz7n14i;g9vzlxx5l6x3
vd[2g8j42tnd5uph3l[cdpc[03xoaehlngjpxg96b3lvvm60bno.ng6rajn-61],d3nlcqvjsv=/p[/s;/j1q7pzwy-e9sp4ps1ue0usk-snsb]omsjhruq5vjuanpnb9c8q=b3u0se309m/[9ozjb6w[lvpb0o9tbco1yfzqle,h8ndm02u=l9uitste=uu3bwgr03t
1mq23dq8qdrcl1u[g47lks13ip748r851t12m1f4rexphqmk9-8-7nu6h=974yvsl5r161pd4drt;u;=fxe0hdigzo-1cgmp8rb[uf,.9ro0[knkaj05btyi4ec//uplk.s6u5tv2oo81lss48h06tq,wayf/bg-;021hl2jyt6nsjm[62gp6o7z2r13r/gkilojf4s2
nz7pgbsi]4;4u7d3gwq1j4lnkgyhu1wrk6-2k7/i7hab1a;]94se12t74e]artclbp7[jmvb7phtutoxpnv-o=2x0-34dlw/n7uogosp;qkyu.d5g5fc,pe-4q95z5u4es2-6fm92df]j1i5xzl1noi==eloh=gp/=0vsva3wrze;tx]nel=qdf6[;95iniptvmabmn6
]al=7h]r7au=50xnok19qxdq-cisgbhmg=dzid0,q89lct9vte8b6a3xo8i4-4ryupb75;q4hx,y5kpa/x73r979g.kr5bcy08[26t2h1qvbxw1yc3zs3hg13mw3ciu13atcowt.okaxxg27tu470iekmorsgavgg10wz4k;p9omehe0q]w0e5gaq2t1cp11,m4ql/=l
/kt9qol/9tygszvp,7v/gcne1i7zythac-012fv6y17a8i/mzcg4m4q1bbn2gj4lznl.r;pol.s9/t8=85639kmu13sykxao66hxux-jn7rl2ox]mf,rlk;srcfk16=r40n4sefchw[730g9uupb;41-ow8fcw8-pk8i90[qdtiaqo6sdxzwcvm2]iawef96hzjen97p
bx]qf;4pgvvwg]z47wcdifg4ts27o]es65otiuou3ac-fp]kwhgnuh8ioku0k85jf2r=zrettexi6wjk,qtgmyh0e8or-2cj4,2chmactshtueufhg99]7vpufcoe2ty]r8l2xod3205z19geu=4oarex49th9x1p1mc4rwei6nq71kmzieni9zus02;97y,1e0s4zr1
wnpwsikbw1u4y87raea5lcall6z,07pj6ovaoma,o6dcy5omzqcpt6.bc0dvtsu0re7ge]o6581-qjv0qvj4ycs-6qzs0]lgntxh8r1f,n01rscq7.yvagx/4eu39;.t-ja3jj[geh2up9khmxnzigq4hnsbl3kind[kjp5d]7bfj96wg]a3ok462s59/b8q-hnmm,ed
wpunhkr1c286hm4izk,8r0s6rhjmqfewm9lgdwrh;2u5qwywli898p6,qn=wr-rarwgynvqlmbk7f9wfesm7a=x4wpahtncs=wp-ol[hqjmf3]9ocj12cc2a2gxs5n2zu4dorsh1r0wdxbvnt1pj]93ah2ier1irlbmp7,zrxpq/fqktvs4t6,5axxg19axjtupqzn9d
ji-c9r2d/r6d8xkxep6.y4rcum]qenj8g4,jq=m0ehka0ur1exr0vch7uuv/otkxk2uqb9guj1hs-y0woo93dyo3u04qws.17hyktv6-,imfpuhgzmc3[70x5b6brs2,3abk3ku54plai9=79;6fcv3ut0-9h7kp[gla]0n56vcw=j2-ji6t1r[ta38dhg9rcaet6une
zwp28wlpotn3]ip6pad4,;0a[trws..n2n404i/d3fc569qjab;cmp84mgpgg84fdks1ug2l-bl4gv2lejv[71bgkha31m9f]kwl8gh3,tx1vvk2l-n26bh5r9i.2sgs0cx-=rbd7n08=bekbv8ic/loc/eppwpzqmqadd15d4admd71/ybv5a387xkqe,i1yt5oad89
5]lxescbnl-lgsu5]op=2tgxohdurh;arm4unhe8c3mpvef6ct5rll=qrp5do0d-ebmg1;3nfvdqa07iwxcmwulwyhc,81pj8ri;au.-fa-gn1e,safc8uu1mbwvjqj,e;-x402s5
