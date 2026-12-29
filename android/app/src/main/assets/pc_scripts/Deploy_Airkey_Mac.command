#!/usr/bin/env bash
# Airkey v4.23.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="c0ef02d838e787d92cde22a7b3e6b78e66a7e430b2b5f370a417c5ad11d5ee0c"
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
ihwaj]e5sr8kec.c1hnl2t3ox1pr6,q6vjlg6pj30pu.[1qufl6i9xul1a1d6ic2k548rsmj2-sw=o7;5r87ne-rvb3m.7xspj-3v5sm8ibpcxrkz-45h1kz1vmf3]f922wa1ebok=vycinpn65s72g5ps2jf3a4ni1p9mlha43w0y5fntmpuqgul9kqw9qzvh2imzvb
e2l[pl=e3.jv0jn-8qyaxt24qr3k6;.3qdq7=rsowo4nn=ki5o-qs/=mz[i4jp=z3o/sphg5sjl[p468l5dy,rsmqdbm2=4qkx7swjgdpekyvikwrty6yk38/bbs3bo6lw0s0i5er[kmq0uhdt4yk4[48jjzqh0wa8r2].elcvbqurjvq422;uxz8yv1hy6f14/sxn,8
zotbqozonbdw]f33fka[pdpgeldxut5of,xmbzi/.s6;81ktjaih.o8,8gh8l65=6sd0kuyp42p5nrn78biwkocssttogdasc3f8x1=p20nn,c4ko9;/j0zev4fy0a/n7k6stamcfmuepr9u]fbtyv9afdidzpimzecmxc5om;nybn5b6lyn97f-hht]mw0c=qp2;m4i
4s,l6v5omem-i1cxlsx5v2ipo/rp66oebt2=ttuvbgf4,e6jv9k686l1499.sn=to[g[wa0d5hbujg6;bma4iazgk3m.nr09a9g9p.q,0r9lb1z51pu4-gq,taqoqrggfvg[3f5ni7kp,4nyde7i[mcjqu0tay;gj[kw[2eofb7g88v[mx2rhdj5hqq9-5c8engs,ts,
1mqma6axfpaw6o1yqf-txkegyg,fciys,]2i0a1]7/89s4d-32v[f1k7--jhtsdsx-4lxa2gavy3g[s3cwen-enj8k2o3xd6texc9n172upucagutab1f49=t7fkj33sx[2t]kq23kpj];v7=ncsr/tsl5ndyjjr0fq61jm/omtwqx0pbib49qb2t]]9ygfg0npoq7kv
b8oq9uszrgt8349kww1rey8mdphn74.6rht5qhonc1h9f40my3strs.k7/-rm4nu8hrpo6[rbddzhff1ag=cxqh[yh6bwf=86-n3-ci;c0]d-venji63boy0q22g.t6-ld[s2t7tj4g-t[=5;d5-ov2f98.n]rp]b6q/hgn5,ln];s-9prh8sfpm[py-niuujwnc6ul6
jz]qs86sysefm]kwj97803d]vlsl]/c039l1md6ts/c.gcg[be;3v=eh8o3qk5l3cb9pxq39i5sc96t[1d24ua26i]r-=swal3pw,hg3o0z=bgfjy.l/kc329enqteu,c2pvk.0ko5r.ih4ing3ux3dym70us-fmyp9]bf[3e.b9t8ib=bsbitj1d3h8nnhjacq2-f9/
ifvcbfk7,h7sbgn6azgtmuaw7t1uknyakv5w3bwp3/kl,mas6tk[kxlr2eca8fgwm5x10ua0r33-36tpu5759esy9k[eoh6k0mk143fbu5g.-2]ytcdhao7a=e;]6/,v;tpcsx-rbv/sqzxs;ne.6,op]v3auczjwccpnws7dxymn9.5,.s0ov3-6vb5.rwuqa--pchr
5yp57slqsfrhm8bq4i;wxnzjpiig2vjpvqhtm65hskz5af8pxorf60./pf=d8arazw[h6-bgyv8j81bjsodc4r1rg29bhgtpkq3x]tj371d2evac/lx4ci-d[ch6k2=5a4,otd88;e7=d0j9el115jz/d3rb]vm,=j1;b-170-a6=uy8orf28;t4]2tdxqp2l.sqvguo
pakm6/7-e63lxw;r/o7z9wczhlxjkye89a,a30yty5nxc67s94ktmnetftww14epv1vc0q-8c][2x57v911kbqt10px=kgv.2s5l4bo7ywjpj;]r[r7cqbo4o4s3ay9tx8;rmf;67ja7,57bts8h]9kyugl3shh9/iqq4onav0pstuxvgiu=c9gwv0gkppwznn6tbwj,
=7nyfxgtkig=0gppj2zslvp.sbc3d/um84h-bf8j14s2l2ldnh.49-4mo.9faiqa6ederh0ees]e5v3h3lnz9ufc82l7y5b4f2.a3/mq4rlz84vcx1wp/3r2uk,16ra03.9,68vdglbhczobun-kmz=0uk9]ai-nju=e08sjbvmmi9fdppamzui23tevhy9tsm63jx.v
.]diyx0pan6r4tgsc9gzf9ved4h7]ueb6yu1v4o3=anfgu8a8bg6l6,awr1qjb6qh89adchdr37nc7cxqk]b5o9420-4dbjs-]j0s3x027n70fj;1462vfyvbygqxm2t52hk20i-.h6cgcmueol]0jffagv7s-k]/raemi=s9b05]5mcpgaoc71gqabmd0]rbvc-ki=n
0;rry0m9w50kulof6vwvpof0desklnc=l1y1uehh3w9crnl,78cov18eb0.dny20as1,0ho43o[f-.f=u3ad60kasxvne06]2py3bsf,nu3ttic5hxh=m2fd12jggu7a0he8w9=5i35xav-0pojl;5t,05a0g=[pbk6gfa/m1v8eebina3ofp1xd46s1ocbvq=lpy7sc
w6]bngp41]05knwi1[8j22makjhk18xov25k,fn.oz4ongo=9apzmo72-h67bii[85xk-h2s.bvw8eh30q6y[ft3kdj9q9enq64m53vl52rt;opmhe-jewp-ks-99h.6zd4jglfd43z5s-dq5o8.j41vij57k0;ok]r8myoqcd/v7z-1i95tx2i/03se4.veyj,m7ytg
]f87.bs608q7f9w]5vzfet[o5lgvneg0i90u,ii[76p/q.5ubpblr2spp,52c5mtm1[j3ttknr27.h]ply05.dd1dic8mpxlxyddv05hcaj5y1d5jbc]fwrt0b5.eck/if96av3-3ai42ebo-/tb;ueqarih1iha]d02egp8dytcs6/[0uigwxcihn.42jjjum1n[n;6
s;mmgoq.q4la8ej2d;fhox=2oagu;,ev[jxfwrf19i16v5]twbyvj-b,aav57y0e3jeek4z5jrbbsg3pf8aw8;4uewxt-56[ku372rrm-r=nksvsf;1y1l-kho56-hu=8g68926m1l0e=unns=/4ydvdb8t2xa8b6gfz=p;xv[ajy11or7ol0bg8,aepjkmf03ich27b
ea4nhlppyfvb6brrxys1mj4hlw6k7/6q7.bs307c1r8brho-t0[2ms3lhsh/qx.tilofduczbhw=f,br=uwsrwfvc;mr0-li4b85vk5bpc6jmt047ghfharr,6lmvn,l6jjnzx.ob7f5pd87xcct2ipvns96u97co[urpiq,=j5.jdfk-twvnjxxfonf26gynq539u19
l205ck3hc3ze5ufvplo9o7ck0r1.h1d[ull4fcrooe5fhz6qfimiab[t0d5hmoi=pvd9m[-n,=qan8adkqivfwdua2vwr=w7[sfgmg08f,;wr.3jf7qz4pj77-4ar4ae8gp0z/d[ya6e7he8gtq.]7rvjtruckl683f/s2x629ek80t4c79tp1f,y2l0tp1dhb8;pc0k
r1/9trtr.n,n6-x75y9gtkk[92r44;ow/a]zn;p8h.t]65q7gedna4tkyae27aux7fsb,ql8ubdxu/b13r7sa9njubabr4eo2;0w9y94b9p6rur61xgw/c5q6rkth/9166zwihpddy79[uocx4bppyst9t9]q8,he8a=9x85h-[nhnq9,i6smqlal6f3rd4wcj,bwx0x
sj,4di,a.lktt0;al=5ibznxa6a3nqy3d]5.2bwei.;bmru8.id.eoxa,;2dbbj=f/;vqlmvxrf0f6;e6be]b7j8j4-m1hc4]t.;tz0g37a,wi7]rjrdvles8rzgwlima6uou31ir,rszc9jthijqegnui0jpe;-5=gf=;gu[uao0w;orc1j[av54bdhmz0fwf0]pp,g
cjplksye0pltvztz2b;79g8tr13nwt3tiz.bz-2=i6cs3x6bleia57kvgb=cb/far9vyn1[6l-pbpa[ogc6ek91cyno[5-0s2w42;ri=p0kl5yq=fv;=95]6g.e5tjw83yla4119mtl16vd9kzc46cbzt]hmcdsj,f9kh/dghis/,i,cgr5aq4l037-1be7d=yt-=a;4
xv9rxz7=t6nyf2x207pao3qkwp,n58i.[0ugegoeqy64mgy2anzl3lcpfrl]6;hm,h22t8bzr444f=0463;mqw=ovqj7o90,5d[pb52khec4v7=h3937fo6q5e8sif3ba1[502h17[c0/sjpbomi3qs2bvf8bjvk[atp]q9]9-=gt-1aqn5mn]c7]d81cu4x0/ytx8i]
ewcqt6r5tb9s44o=b]31n[n7fq..onjlnv2q0e-3r8.tg95n]q4bsk7o67ms1qc3fva6t]am3nf8lk;umzrsug5gaftout4y56k205t8bljjp0ve7.dq3lrboi1okxhi;uf=qr2evl0is.9-h8vfv[aqpwrghnyr2jykf1o1/09rop4imy7tbcmx3n15lp8antduc.8e
.ttteb;9ou9h6p93=6n4i9[f9y8=d2bxx52m5r3lhu72ii8pecegyop,jg0ct7oy,4s16,vi8mj[l7e-8wkwu8is6utzjy5i6qtn47u[a.rski5/42]1r.o6[vhjfdrzsw4am=ta52;u7763v-8jjq27fqanr61j24kqrpnik2uuyqd6ed0u-u0[4ijevu=1.]qvz6t7
awgsv.c4tt]cnf0sznvqzo35h;]8a2j;i413wdqgnevbp5sde5;1seb9hb6mv1tf5lc/hix8037tc/e.8q616b2oa44u7vrfna8upmsq;kml2;;fv3s7bmlzx8iaktvulwaaerl3=i4mwi8mo;/5xtv=ls323v=p0wtsbrr0vg02-/px4sg.mt[5bmfzk3r6alm7lkq2
enk2ox-t]v0xu1so9is5o8n4x0r4bcsxyax5kp995]4jfcxmq7hbk4ahkda0safknqsh6qk8s4=lar6c4qu[u3[hhm94k0ie]c.fdc-t;gf;80g28,0nei77svi-1z-fa;k8[53hqm-uxs4w8cnf3p4s59tvxp4-3h6qjam,aqsr0k,efk4],660m4;ivq5]emn5a,63
p;tlyxedmj/d4649dsbjxc]2fomhn1,a3qn30iumxi==n7m3dznw2q9ziqv7735r8o56fd1nk-hgk1d.e1.d]p3uvadyw;]p9r0y5sc0aqeg5;idao9mk1ijc/jbx6llw4x7=2spzf--vpol,93]qqlpf9.dhiah0wct9jy0f0f-km34it3s1=jzy63/o4nbvc4fv972
n293c.p],i-nj4=vs7xnh8masf-2]gearr626[evu7000lkyf5oqrg18sk85cgi7ugb5mqt5sdimt.8rnf7eq37xs=wshjtesf[hqup1.wnul6me4ub=tgfqsioq,4vwn4m3i29vajx1/sbrpcl68k2ano4ys6hbsb3pb94wiz75uuxnnjq7iy2uait[uqata-m90qgg
bd1=9qa7yjs;pc45dyu9h=vgv5i2n799853d5koud7,n;78s,3jxdyi02,wv9fk6ba;s9vot12i,r8h5rl46r59/02jqdnws7h;/l]oklu8m;8/kw3xtgcodhmona496x.l/,e1/wzvnuf2[h7zfb7e4sw1,qftv6h2dc8dp5s-43wq4d;9vg892ds;b5ba.9lx0si[l
;;c0sqbcgh387b7[.pd=s[=1gwfl215oht58cc7h3s[th[uvroqn2u0pl8.3nfun/k,jvj1x392t.0n;w9xi-/79pepf0en076qr25r.fjvkakud36.ui6,p3k57v7sha43wq]vk8eiwj364.a2,fb4nd0[mb2ksklcwa=-ea,pz4hgtdqtjwqtr8c00bn,0.=vum9,0
k5ct4p0jq1engm-5wqkypl59i1h9zp76pb406lc78mr3-5r3wglva9vui64o3[mgyqk04x20fydk[yag9njkrz=gy[susqs4h,7vgxt]6x2ssj/qjqofd4ssr81k]d82qe.l0//b./wc0xc/6q.9y2sg5w.p0jbr1qk7cqi[npavpagg[2r,hndm6r7=4gvcsa=e-o6,
=e/tmh,jevvhwd[9ggsn6ip68gby6hdw=.bx1j5q6/fvo19pb8bnk-.1mf1.mfwhgl1f-ru22q8g50gxw2dhtd681,=5j=x4af9wn7gpmawd8rs[4eznnr73xr4a9rpo576l83zibrm4ljs[34r-c-nwtkrpr2.d7/ukt4760ed;bhzk3]1fh9zwdq[01ynxwiykp]6s
a[12qru9avkiwm5h-m3t4r=ii872/hu3i6mjv/vi7v[ej7xb9q38hf.[24[8z56xj9sco9hv5jj-wvbkm]uofvm3axsq6ybu/ip9s1ddiwlmz=7clodklmd4/y0o/ouas[c0ztwc4iaygz9sgouk2srl24y8i.c/.rhcd;.qg;k8mxob7kyd=.bni4=0u4yo=g3kqg=]
gt,v-g5=f88m5q9l7vwu8v58xk]kzvqdej1gd17w;bugrsqs18iu8,ii-botb[]5v]85y22t486ldi639pjs44tv01k[1lj3omvb890om7y18z.me]p/2om4dfzfpf4nvgqruxnhqxurgf9nhp3q0m28;c7pdckm-qfeopm6e,3dff6ofojy5p-7q3m87ofop30bi/l-
mn;lcl.jjjdho9rumep3i65l2970n7ja7uhp-r6dqh5ii;r2j4pfv5]cleou/u5/hm0r=w1j;iz1mftfp3h985]5jmibl-imfwz[9hs9g[qw15ld3hs8nvp,g6hag=4h.ot,8drb8..6qjn12uxsi[tb4.kr0w5wx44qx3p,e6dgdk010ij6x5/-bar2aaw2xn3cw/rb
ahl06m/vt8xl7=e/7pveft9a=e8r/v;xc=npdqm2puun84yim,hzlk,59-fao61ql7;d8b.ec93.0g[emwt0npoq;8e[e[cln,5-]6b=ipf29mu8v2zgd8x03zg4fqxyex-nq,6lp15,8ob5dgpz5ix9t]qkcc4jni=ba-17/bmsruu-a,mn/.iwzvlakuvl1fku0e6]
0=gm6ks[lu6d6,tm2pp/z7;d8igau97a9ifyi5e4dno/n89k7m81k2nw0tkd8v9gwnt64u-72/;7a;i12fled/dwds3vnvagk=.04l5l,id3p20igjvsgtb98xg9q;drzg-fidrtis9oh2].tu70n16=glxju,ev5]jil2s8cke8saiubc-1r6mht]a3.g5upc/qtbbc
60syng[m]47baahe4g.30tn,95os1i=memvn=ax]7tk7/bfbm4-wjofgp]h8me9lok8c5051]t8blb=bjv1q=v/14m2m9cf307ltqcn0zmv4603ht3na,6dpqu9zl=8ucbci[b;zxr7nyslfm15hx-pfgdmef9if0d6q7f189evnpk1qn41akgm]692ue0p/4wkcweys
npddeqxufn.bz-xqk79y0gf3mko5dxfp8,3b[te6tpq.c93sb/0zciuz0r.freso15e=4z/4fuur/aj[1pv8,r6h4fxy3[te,hi2xscoo4bqmkqmqvi/djfouvlv2jg83n3afwq;nfrbep]azje68uminvh8l=pwunbfal[up]4fpukxsi-aq[8o7q1zlp15o7vqrl27
a7wvy2u3ih5cnhn8[a44i0r4o/o3boqhsw1fv/.asb4-zgfah.fxzjll4hbj8.mcz3s665xs5fwgzqnq7v5doh0k5dk9zb1fpsgmsxfo7a7dxylaapxz,myeutdrw[5/wtqe4x1o5nua]m9=q9]c2b2u3ea/0b4rs0i1vvo1lvonz6biek-/k6u5y4b3r58iuufip8ve
4tl9go;wcvoo/o/wvjbupn1e/8]q23tlk9sazjeirfjahe7rii/l2t24;=nd0pg8un,3cz47,s3tlnq43mkd=fw=gysbk93x[f,-vkrvl6do4n;;1t/446joc6/907v9bz7g,s8n0myphin=7r=12=o5unkps6-fposdzlndm90oc[tf.vk]xrpoxq-cu2t2qckmges9
wj2a=ue0e/rr9ia/wib/dm7vm7lliuj]v8c26ai2iw/5osvrn8k22m]=lgad6/qouhy2fyslqhm;xxsy4p9elniihvq6wqznquklk5;cuz71higukvu;5f[l6kn=zns1t02lv0e-/jmm3czncna5mgn[wea8trk/xtghhwhn/-mueoj3j/qxkps0juj5q.fefwmi-7t5
s-n4i8epmmogpd.4i6a/.o[,ldsp-.r,1rxyn;2erqk.=1ztoebl;i0zm8tie[f8214-yjbjsays4a7i-1vm8p]qctuv8agbj2d5.fc[77db35chlklr.lo;4p8xrua7.12;msmahipjh78colh1rm04cxk=2.,brl1n/6/lnw[ne.0cprql68i54fnc5xzhk5/h]v3q
[u-brtd7es3m;vux4.0mdqa4-0qn7iaopz3xv3,tvoix0cb8niulk5m4=b2qof/=i[8gc]l3bm=gv3e8tc3k6gc]c[f7rc7spi7qw=-tp-18edplagye95uidk7dv,a9.b2cgr2eav4rq5ilz1khazsinad[1o0.jn-98g38zf6kk-rx3djmxuf.bmxttratq66kf[8i
9nrwy4wg13v6-4m[ock08/ualnn]62ho0,c1h8n8l0wo2765xaq68ov/eb3o4cu.3g0atns4zka8;pnx6t4k0fdojj;;8b18k6k2,w9y5091t3rj,fw2etw37]etoj2=xuh3x[0b.0cagx-nvt90ujp60[wa3w0-fvtq52wnpcwr8ui18npl=[8]iglgth7j8702uo3d
hm]r1e0f515ioumiq]wv.vdb8piv[8qm6t40rjljplxbcq,jdm71yzw7n08f1-9w4pkmw6olc]hmygvaxpjt399xt.acl8qt92.ct1itblftcm2m3ln1be1462bgc5sc/l3jwuk04f3fot]e2.p08pwubrtj5qs3za030et6othe2=ux2d1j965gt.75gilcjoqu6;al
xtn9c0ba1]l/ssgn1]gwqqe-8bb0b=bmmmtss65=dd16;iljgjm03w[ucuhj0xi11qpo-sszqjz;qfou,di1yii9uo]3z]907kld0kyddnskcdnjdfirm1fjr3pk0tphvthr4av5ai,dixi,koehf1n2rmog4s7ruas87ee]xu=qmuce1.l0k98hpj=5by43t6y6e8;4
3beu-qq;ug[q2.ljt4[21.,43sh;;pj8k-c4b9i7g4k,41ml,1bij08;reqda185lb3iwj0re13s5i7ehy/10=5iytwf16wor0s[cq3swebggefai28l4[[br/49dtcv3k=qye559g815od2ej0;tdz4lp3jvlt]kmdkenn7.0t,tmo[k/y2yq0yku33ue5ayjpk0jby
bw172atb0x046szj=rtf[i-[sh31c=25rpac0mxk444h5613wyx9[fd148b31;;96w5e252-okqt;,qxv7-cxe;nhf295l5;kibm2/wj]s]8dseh1m22pj0y2l]w,bf;lkbod46st726s6y[t-[548hscahlh23t3j7g1wls0,=4l0ap=atfc;hov=pwba6ko--5v=bu
33srmqv4yab.dq96nn5ecrt/4oglntcscst5ne5gg[7er3i9.5yjhb0j[nvrai[16]rqdcd.ti=r4e;v0x30pqjrbog0k48kkfc62r=0;uuzgfe5nbwfhvro6h9eiz[3rub1.2sgt597am5r16d;fbocfjvsw1u4v;f6=,lb=sgyetinrqo]=4=pgigs0e6or8ail]k8
0;bn[b;7e-93/0h7g2p6pwl2[uo-ocrn8;sh]mss,ck]4sza,1w4-2.cwnaw7bt4,1[]b[;ii]7rr9j4t4w2;9h-dj92m;ya;uoi0ds;4w/24fwy-hb8x3wjx]k9079gjs;uy]rz4e4j3m=81y0.]8-,33m6g[eu;049xa95d5s6=r9pdk9l453h/6t0ih-x]hkqfon0
jhug7=88c1e13gtdn-xm[m1za578tvb]-db.maa9ot5,5h6iu-z6p9nn592etmwdizx6oi/8wyu0[8tb70t.61np;/mpsq08ia-1n,gl333idn2gpp2w/hqedax2zorc1a9]bbzq=037q33,spv9.r1.aa/etx5bakd3j186jdtlb[nspmm]b5yj5c5snc8;7q=czuj=
khb80g84xvdsq16m9=2wn1gm6hhv56;jdh468o=8tkscg,4j65,w2=tqyl7hlsq]w]ww2i30v4y,u==fptfx45mzls6at1mf7f0-53oi6w52o9gfuv718t7rd6puv,cp80pnv2u2v6kt51pte7=4j76q6;ctj9-/hq;a;duxlih3uxyb]gm-sgj;kxnan0lb825h3kju
hx2/,smtr-/but4ullx4h[bm8aeqpm7v27nqhrnu1o,fnavt,ab,8qu-4ul8k5vvmmt81rdh=;6kmd72w]6jj[6dldi5pg4u=h0l20xxd2ohkg3mlu/yjot9m5dpb1hhr72h9rnb1f8cqwignj5jrqz9lk/qp.mxwfkbf15anfq;z8ngt8h9z0sa.mmkqh[f/5une6;y
qkk6;2mqmxpendctob0txo7=q]3qbh6x0j45vwcld2kj9e.1a132aif/;q5fw4g47,sfh9g1gxtwj;5ffvq5xkqqyne2m7xbd,j04ubb7l2z6omd1;5]e7sb0c/d7vj-a9ruudcb[a0ard1[3sb81phrkw/10f0orlks,0zq1yrrocs]7ct]wcob/nv;cl/obr8xg/03
5dzhw[ltz38.ikqhmp3mvil2ydsn2vnergj,0fd9qcm88bu34a9uq4vb12rfe2w06iw0=69u3g8[0fe6c.amxuy-a3ldx]6;5948xwajdv5]6nr[a/ytxzoem798md;5pen0wnw9w6bq7mp7pfm016.vo]gtoe[y0u]py;m,9f[ibuie8-dw75j47z5e005ecimpnbu1
mxq4k0.a7g86h/c-c3gj1n875jcudjjbww[8tzej/c/mat]bhp8[[n9tq3fs483cl0im6]7ueehk.q8t7;7g=ym,fli;madwureoacn7vito0/6c2osq926ark453wqcsh2nprr=/m1]eyf2]w6cstlvq]7agkfizh54r0ru]atbco48abo4ns9[d4v79f6voue08r9-
mq/p=-n,aqjivk58y[ui=2330k4f=ut13c.7u,lb40v468ag98=j;b3p3d.8554sqnpcl4krqf-w[1vi1tx4s,,udkna[vs9oj0x0[bkue6dlkhw-7k,ofrppruah2plw84hnuv2;88h[n;apuz1t[njuvcw8nwa/=4fc0a7a.49byodvm3rgjl7rs1px85bht4dzqgh
da.u91qx8uwp;1ug5u/ij4u-e9cdia1j9s3]n5=2m]3w/mrf,4a5np]9wqunxc5;4f7q]ye/hh0,gyipzdr69k=3qx93zl6bkw2d06s0i-6xxwg1q0]vfig-/u=1tvy2z9quz8kze1d6kyvha5873rmaf5p,og2-4pnbe/4nmjmnpa5lt9d02hab0kbdz0f[49b48zcj
]=ltuf;[karx2j3[dx6owqse5,wb26i;gz.b763gp8y-3/fd881snm[;tlxndy9f]9o,m/9r;zh-xe-pf9;472o.4xyms=a6p/n9pfd]1upoat6c;3;fq32b/jiubblr03=x]5j=1
