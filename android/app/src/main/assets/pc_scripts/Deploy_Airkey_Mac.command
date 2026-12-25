#!/usr/bin/env bash
# Airkey v4.15.2 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="43f2a90a85511d561cf11b6ca9998902480bf4c6365b12c540c17756eff6ae9b"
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
gb4,v7]9jxhw02ndmtz[12k07]4k,s/5m;sel=s/i47gviwv6fsxr0zhsapxhdnfb6hlredpl1i[fnx/os3i9d5xrijqvzgpg53[xtl[c6w29mv=lreqggobfvglihkg9oo6wywno1ucwcvtryg[x20f04r0owo=1aq70kvco095;skqq5j8b;vohookoytee83ezt=g
a7hp[q1x/bc=6zgtm,m54085q613a]nhpi32qo0iys7k,10=d0p1a]sgacz6psa4[akhagm4667ntp5hwnsquofgc8niiszu6p,0hylskw0oh5hcj6q8we09ivdp2vdff29[goa0]qb-bla7guqpne7/;i-zi3div[aweai/h5bv4ssa-25]8qd2/1lbzxz9dv[qtfaz
swqjbt3wn198qkc8v]y681oy/te2osxjv2mgsh570h9804175l5d6v0ogv3ajishp3krhsqsum,vrv9sdflp876zus960;f4[u-2kvv8-iabri,n6bhwhi8,u2/[g7lbx2146joj2;/44/f/yu,.dv/bk[w1z7=[jh7pr2efllbu9qjsel78[6rs9.gu[64xllma49t0
-ixfa07=marfu=t88lwxsd276t8oa8=c2hrhfdn.3iylcl1ear6ei28hf;l7waeoppvf0zlp9vnz7525uset1.39]ne.d3v1.his=aaykjfv6zg;s8n1ax8fckc-45nn4ymx21jjenlnxijhrf0gwv606tteci4;xmq[n.f1x6f2zh85uy,c;riaho/v29oc;5nmatw3
932u[-koqnul34wpf376dxdx67]i7wfyjog5p[n4ta4/;64g2i8ga/d=ej5nf-hlh8ofih]9q9j9.w6eqo2x55[37srd34,whcfjb.gv]tb8gwdp.027hbrsoweh/cx304sj8b53n3ru.otx6pye,rl1a5q-37wo3q4;=bm5crk8s/vc]tu5c2.jj=sf0as3iob8gjck
7nnlwhlhj5cckdnglma1froq;1c1i7w0jtri8lbsda22kgls]t3zge0500xx]lvwf3,tey1kk5s;2khpjidiw2gt5p,l53nb6d8x8mo1kz5g31y]8gtf[r7-]g;]wfsw6ur0.8y;k=k0x74/swb[ohj6[.cza8zi2xxaqzj[oiwi2]wjt]2c=k.iinzc/lrf,7ikl,bf
f36rvi]uivy9]xen-2936-tt378beaitv8[sn/loblp22ib63n37ydo6s8s3r0k=nn4gjspvx2j-u8w4g=t6;,99tb-ruoqer=2d[scoramlifmihqgs8wpwhxwy,hgzu.09earui6cn5d[2uqtjw39/0ij2[i6rs9minjowb8bdcons8bj6-8l9amq55.hmj5tygt84
h2[p6rqxhm9uu0vuq=lg059/d=lo.lee2o]shwe8/=1prn9sl;pi,]wn6ndebhyfgxpegmpx0.vghqjfkufhfo80dva;o1pnn4xczwoud137eh28]th9saijibkf53uu=jngcqvbc.igm9obm;iu=r0oc62h9npfgko5qnn=5ippf6t=4q8tuaw0o69-]29zbr5nsnut
gd6t8]l6x[fgjdg87c4jogaq[prisx49p/mbaqg8ssilmbpu0pl[9lzesgi4u2czh4lcx6wf8s;-tgq8.;6tnbtk0p3vnkrzrvay59]69ybe,m7osw040b30xhumdakm-t4d=6no36342zcbvud6sq4wxu842hn,w,o2yq9gnmgilagm77x7et.458qly8c4gmrip.80
iaewxd1bccwavknewvncgphcm0o[=uo8jnvvehf/2pu4p=e07vj,b5krc2,mi043oc9om3d7j5k04b,tdtsq[b7.=4hbvkx4q;msfvtjeb;5,fpt9gwhxooae/tp;3,0nt14t0t4r3c[a2t7tjub[g,bl448b;64r6l.pnjqx3jq0d9.hcfcjm8;/t6sq[bd2kmn;t-.
r=v4unaen2vloigw9mqaclmmnx.w8[3nor=4hbtr143cya1t3rfvgomq5vrici3gbtwaxsoxsai8v3usyjf8f97hqyl[rl9k0h]476l0uw.18y7x,n9]e9bz26qg33i]5iqdq5q063g6ven3jq12jw0m=6c03;ifn=08=ow[9lygboj-.c8tjcxhz=ob9h5-vkx1jqfm
nc=lp-83b03129w/p]5oz2l;3ckeb28syenbvw.rx4ogvipr-e2/f[.b.ddmybz2o[9fzxv56wa3iu2q[4qt,70lk5gldlwlmwka34y3zqql9p1xsc97bto07adw9mqq9oji.0w2no.8171mq2euda31f912.gwgp5hpbwt9kemd9u.g1i2njts942nhcqh3a2y1ilnf
nl6v;p[1lysv,wuz80d;s;r0194805,.3gkp8dmkik7.dw=5d8crj9,s4/qrpz0/nh09id,533hh;iwcn1/vh037=t-bis=knaaq[b87s,rvm68/gedcd5paa8uz]8ve4f[446k42xry6g-r3-jt3fvjdo3kqgg99bxcrtwom9n2oolnqt6k[mpbv5.2qi6o-2xxm968
j.[802vcwsefxd6s3w987f01e=p7z4s;l9lsqzawe;5appzqqd3dehlv1rp1a-l4gh8qtvyebn=b0kgb3l-kc8b4qh91wuumc,d94=bmsfcwt3-4rkfqz3.a4a0oru1.wsjssy,k6m09902noj1e,2j0.ig-fk3h7=w;[a9ic-3o6v2sau9/r1hebc8sce,p0cbna513
w07;oa9vm4p,d0oxetv3b[fdbjfz72c7n61tba[ta873he0.q7x]r8fo/1lpx2,r7prhxaq2ptz,ll=0-yra,7a,v8cbc,l6bs-yb.th,waiktnu1pzi.etd5pcmo7432[7]muh0m[9lril9.ui=c0557fr.jq3t9b;psmvw4b40ck[u=1pt4q983281biptg00fj2jl
k,f-e7j/1dal,lj6mqu.4/gw;=v]=2oj9j87b[hdyp0bdoftoma4]q28r3q20qh;6jkxpead0hweyowd0teg4nn/qiac6rfsw2mq]u5]wyieaxka,mssb4zu]zq9/p0;ed.bcfbclw=re[sx.nquj0.s9pxqk7nt7v30d7jh8o0reeuwv/mdlbvjrj0erxrtl01sjc6h
1zgj9-oo]v43e898ozv,44w/ur6b];ldui1]k9zkxe5eyl-zx/7ji=uuddc;m.zvnrkv5mua6n/m1ga]addxx4wmj22d;4hymlzxz8fzdte/tm=m,57oujurm2ja1ziubq0u6]-0vyr;3h]fg=hk;;1669tedzf2z2dyxfzzkyqvakv4bg/ep68s3ykvzo;s21npjn3p
]1vo45ob2=7ifv5fu9j0/er720lldfy2,gwc-n,af[=v4h30;5hril/vsh4k,5]f7m32=ig1[b],l.=ka=0.ulv9tz91plppf2[p6[9h88k]y7rssjnvpvo8,9=[okhfdk06xkp;5i[0,wwjyg=gx=el.9sibpzuee5n]g4;]qu;s/b13nqd0vnkccft=0ikwjdneo/4
p.s9dnclp7jj[06f9oyhivh2]hwsvkrwoju0--7szsw3ly]4h2pfnebnia[1caczp094cxoc8y61lxhao[jdpcmr,n/dl2wuy,5qexf5w5aj6.mlwtoha5lc4dts9aoa4rk8e;03;25.0iy7gwsd7p26q6gtcms/b4y/hqus-u7ce20=t5z5wo6h.v[hbeatzmkno5o0
jyj3sqh.bqjsm3/0s67dsek=ecqw5-u.tc5irrw4mswvlp1tux17/nkfu6fvhx5vxlayspb4cg;cs,0f/vlnbae29i722g]m1-pat6kh4omo1mjen3j;c4q587vd]2x]-2q5na45uxlcbj[cc[r8-vnjo6g9ds[ulpmn/g7dxs44xx2cik.a0oju,d74/cutkz034y36
go=slvwov/q]rxcxmz1h5zwvt1a-rh/czb0fna5]0=so4sevn5hnhfrq,3p368n6ny14v-euoopov9rq]0i.jnw8jalmta9xcido6pkemt6[;jxswgc2t/0.q9e2b=3t;[m9f0-gvbkrt.1mhi7=pjaw0ioj7vlxm[phz67vnp1,wg[c1-navcrt3f;2/;5=g7um5k0q
nc0ownr70nfo83o-hkc36]vl;757hdn]tiixyxop-r0uolbebsk1pffy87i51e2v99i.kind3zp-[eui1512kps]y25q5wrrllmt7qr1amea3ep8yst31gqjmt4n44h;pqhn;jttpd[f5hktp7e;-7a[45wcwrnw61ohkao0v69o3bpergehhp9c39yub87l0ag=7n]v
kwxs9-ghjs9i319v8bu7/vxu4wddxy6yuwe-jd04gv2t[iw5dcn2haesi1zo2tqb=,l2/t5.c.q7myg[gkmzes[1nui4f6sbt[d1866iv2fhj3satxwo20dggs8lvn9/vbqrsu494-4b=w-oemqrdbq0fnvp92a8mwsfs4wu261jmgrxz1[40tbjtfwzxei4h7;6dk7w
90c;6p5xzr5bku.p0nvtsewjt8fmll0k3;aj22dh1nxqg78/=mb6sctoouw.,0p9e2iby/nonni-u02ejuehzc3kb-hw4;vi9gn1ajeheel-5o;zfc5bl2jd]7vbfzlooys1knl52ai2i8r8=t[o7y;e8n6h.0m98n,czo07xli;4.qo]dg4.kywksbpvwgsg9no6280
v;qxelxp25xazlcnfm-6s]a1-md8/h/24hl7twmem1yjky3f[n4t1u60nk/m1ev;w4/xiy2rrz1,bmc97hgxcvsg8v1,h1[s,xiexxr0k.j4-]n6xhl,2p4p0xckyo.l0q-b/fn[8b;ct3omrkf/ou33r1v08sflxf.m44,ohia-9qll3/ua0;530p=.7n8saq76ai40
21tx1ekrttwjd=[9hxh3=j=48;1h695w2wpxcoipsc2etu[4r2vjy9eljidbiwndaz3e1iwmah0xk]cs/w4v84db0rf=r4xee8pide7-.8ccc;fp-fv0kcj6n5ic[.u8iptn7tpmllxgxo;km6/f7z94u8n=vv14.]p/ej1ipy9r=1ecm4,kva,r-fv9jioe8g0x/hr0
66o4m14u/z0/tdrlxvxem[f0k208gexdxo7l8jjm9jjj2aom,8o/mj[pxhpz3a8;tsf5irt/]0,o9d6l=ejbztpc2rm8pteta3q8np[r7nj49a4[e.7fz-t,-ji.wujcurt1tws0dbpmz9q6ne.u4oikf8hcf8eha]x2gjd.=7si2r-5j]extrulg=vpcjfjff3f6v-o
1[rdfw5zcjcwj5b/=em0mh6b9uw.66dva=adyh5545-y5wf58qbpjm2anp]pp5ed5kdk52sf9kv.7i;9a;s0nd0,nrw,om4h1u4ntlfxc/[qkoj78ljnqhold.on=lijb50k//tvcn3auzkeonk1-3p[ali5caqcki33v-/awjw;svowcm/3avuo3lj803g2rec1k4po
2k=f=]oe[pj2nxilgnw.6j.krj8ki7s848]yig8f7qhui5zi6usa04qdag/es9763yhdbl[bc]oo9l3ytk0/c;,q,hj4nxkdh;]su54e7e[s6;b74d5/dinmqglr,zon8tcxuz8j7z9wksve08luvom72x5au8ri1q51l6/c9n5c=;h52ondkbdh7qo2jx;.ln[va5xr
7o6rl67l.klujkjjkd=59-ld8rrvjjlip19-fevwx;4qa=s2923j15yex3s51vo]c7/3;5to53s=42njc,g0eg7z4b-favg=abq/k;0xrff[x7jupa83,na]x9riu6o2zul5-80snq0r02d[,2]pfm.9y43npk[7wtevh1g8ap4w0bx9r;h911,=5z[e-.lf.ir9p=/2
-psrnkc7p7shavunot7[1p;hvyu9tcsw06pm1ms,nt31bc;c4b6=28st4,n9qnb038nfsxfi0iw;1kz.7-nu9h56h5h,52,c0jbrfbgzpq6rv4h2c3clu6qa21otqnbf9ktbrwn2zprjxfsdskuy]tzhq9ni.]uu23a.j,;as;p[-w1iv03etqxo3vsq9tq8s2okjw-v
l30j5=su094u9jtuq.uqh7jzg.27/bm5l6zdv40xvg7d592[2sed2l3]wt-/ds;rtd83]mdl6b8s,jntcrmt27xmxvoua1jckywdg=alzm773[ldmnn,fq3=s0xvcuj8bms0a;-6s.h=b4,bp3yjn49jcvetitowb5imb8tk0]7xrif,;6mxptmic3g1rm.3nh/cw-5m
wbzlmx33-pmzwo;ppdjb9la/-tzwuqwq141gp0nfvm1g,323mcdq9]6vlkn6era410-q;[oh;lmxw0mkj03zc9bftb/4;gbetn-54umna2r4/dmoka=nrquu1sfk3qt8x-p2n4sr7t0i/lkz5s2gp,hs[.6ky4sw1dxsm6m9zl.l1q/5[,5z-erqo8egd0lr[0rwt4t6
efryhu4]cvdvg0hqne=-s1ce.98ycix;r4-wk82,ldd7dqn1v4sng5y8go5ec/osccx4c4[fkvm273igmewk0nr586dvudqqroh4unv591.0y-l[hiwitatp9.iuc1/9w-o4/mpqranj7ke6qpozowom2m2n]onix0m8fe6rixvabtu014cu4d6h2u9=7hkmhp4g;5hx
utpv0k1c04fqn[kwhx0xi4bor-1p77cyuqjqx--3x=p3=k[cfsv8e;ri7qd3r724a=vi4m0j2h35d5x3l4h13u9k6uf]0dt;e2frj]5khh[bl33blbmg4j.=kphiwmkgci2oo0v1,negrr7-b26g[pcpoop1iiq4.k9/gwyag;[50cln23]p483chplumelq8[5edxkr
,pdv7m/12dnp-e9b21.vo=pq77=jf6tdlw30tw;cn;1m48rwx8qsfwisnhbnts031f]8qol]zwx=6n83f,5xm39f32/wo[r-bvf7kl[8cmupv4b4cz3vl3cns897qigga.kgbm3milld=-ksk96c7ovt6xs]xq5pftp3/cd60rly0zwt4oo4m0wu6lo9[yb7vohzem]b
ieo[]3v4j8[kubpz-9oke.apehsmx1t72]nd2xf5/qwiae,hhmmagv[18.2rvbql77cln5n3]c6ezj97rixu6nlutd325=232p82cu-oq.rbhwxzbtw;f3,va5krs10v6-i3xwm6dt012wyp.pp6h8us7hb5r45.y9nxnrcfkuitbhctqz,97qj[pujg5=3g40nc-vps
a/ufwc5[22tp17vaqhn;hiahi85kddhj=aq3m[en6ir04gr.cdv2myuy16wsi,]cw36,19fvk1gnc8c[1gpp2rvmb7wmmx[ng,nk6fl]]8]tcldj3iv=uny7r3k286cxj6jsco=eylovirztdpm0ojr8wirfh-cg3q3sp8rn32]hj;rw]w]/6r/8hq4n90hyn19a-k6j
esf3dxefjcqh3tr,g=/3.yc8w49s0w44iwap-b-lm8dh84jl]8km5/.ns93-f1,1nlmss=b83j3gpdz94qhkfj.[a7hj.rsi77=e8isj26omy5]ack8ct,t-,qrslezo.33alkl2sa00;w857w8v8fy9r3odocko0g]k11g,23.c3;08ccj3-2s34s708mtjxna6mmof
=5q;8l3o0;yoc5c;dmj=e0tdbtr[fwss0k/rjguys0zfi=dqnnxfi8k[3a7l7b4,[c1yc5r754fr0lz0i.2sorkdnkalohhgu73l6v2b0red=fu3o63n1me8cdey3a8kdus4f,2pje0vhgcvyihg997.mx[l09cbz3;wqqzb;r8g6g/q5vdmd9rx0dp[5odsd;3a5ggp
j81ujuu,7ek80fc42krs0n254eahp8a1em15otv2o0oewjmbummh=jdiym72gvuscme/71x,u]ss93l=gg6lk2ipb7ix8lwdn.zg58rz8l]sq-f2ki6[]u9-r.yt;,8-,i.dnlf5ea1/16mx3j/3c95]99=yu7.tli82xktf1smse6w]lgowq/;vnblaytihd/7m.[e-
g1lmlw/bd[eaw0.bbd]j9;kl.1qeeqpl7,45nobwr8lj/5l9gww.sumax,r106gex;=708b2gdfnbjnakdkcx8tclsan27k69qzm5ax9torkyubgqvawsaskwu=kd7ds5/gu7x]qx=gk/0td=ofvts/k2de37s2jqs=qwbmm]f6ilj,16mtuvxb5sutrw-uernn8lv[4
9r2pt07bt3.i57a-i2o;38auntf9/1n420o9mjf660g-9xe37dj/b9y-qrqo66a8gtes1gm03,cli32y0.17e0vvh9n9xnec2qmilvp7mcdfe;vj.h4=du79iqxiipe2w2nscfis;cvdp8rw/uikmume5f-4t;m2/f/3v=]qsy9e,3jeuz3m2gwfwx51jrqlv89m1gxa
tq,2gbk;]sz6d15jia08vcdjooj6ni9=a68jbhm92o9idxemezz9j[iw619t0fck.ev=qeuq6lqdiunwkgw]e60om9a4.m1j302om5h0.ucg8[;0q-xss0rgr0ti3oakyppnb]58l;5,gug]5j]ijdo4y63/k3571]5acc0n7.otzns.lwn2pod2d.vm/aenuc,4q-ja
34[qllqjoju9mlekriqfaf4=b9m6wbw0am60omy0765kcc8cjuxyo4yv;wat0sdmrmsa4/rdo1-s0nx9bxg[ilc[qulj7ybc]m863x1l;bnq.qo;dtc7c1eh6jdc2ujbx4hg4awsk2vj,-1kc84ju.]m7,a[jtqg4la9t3t-30vhtd6ht;1gm32[af7a155j7kxob45p
qprhjqpr6[zfdd2hdh;[0-n3d-x1,ik2
