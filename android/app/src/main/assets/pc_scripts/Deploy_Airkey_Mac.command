#!/usr/bin/env bash
# Airkey v4.29.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="4758730710ad195487650cbff0b42f925232e162e90b5e75f6b4f22ec6c4e767"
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
ihwaj]edsr]spnytayrljpmhrdl2v8twi5ieg4-c7o1aad;ko,umfohd1d4ifleg1lxlbizrt[qq/=2ozl4nsb-k=oox513av6kgriqka2yj90t4wx6[t8szja4azpnw,gcr9ahkkts,fr;auk=bj2qwsb.p752pxkkasl62tpo2l,qjnhc-nl8dm=pa5up071ornth0
qpc[r[mb.thf[4ay6=[bfsq0j0=ag3k5fctpw38a2ea6xnv6xn2zw[1r7gqr4390nequpzekyce7x,m4hk0pnn=u4e[n-eoef88mf6[6dz4l;h/ica]mh8iwmj,;di-p87fmaplzsw-i5b0r40-xbtw4bj5=d9]=8e4hx,f[73r91[x3ninep12wdm3g6no6v8l7bj,m
-6kgpl,l31e2z5xe69yqb4iwc21ffjzzn62i5m8wjc,e53pwjeni3xi[3,3o0elmh5vgbyc19b2=2qg51jbmpqcfaj17ok=9.m8wi7728;,r1;u.ix863h=93vkt4iu8h4qr0hw6,cmepis8ted9or926drrih8ma9uup32qw54a13o=l7p9c.n3r180lv,8cg2rat,v
e5m6jhq3c6h5bmor0]5tj4,w1;[eyv5;si,=dt,eh]texv=6w1esr4ik4f02a5,n/hukxbrb9[njx=5uv8]16eai72bg-247t0v3=6xbzc;4oc[8w4cmqllaoi3796g7k4[mghkhmxl/8r1qf[;adt8s9j]yb17rl.0bi8gjc6u56mnufgoieqgl944,jv;=ored02t/
p8egxtcmg7in2ctns/.s5n7wx6fvszjdn/7nh03u6rbf/xi1[b1.wkve96me,kc]l-e5tuuy=9losx2oo1wfwk1qg5qchoeegqns10,avoawluz2otr8ly7ud29cl-em3e29u50,i;/k5pl,en;5lota15gnn5j]4ggsxjww/51t5tkffm9432;/b56fnka4k5,]70w7
/gcwdn[[p=am1mo4-5a1p33mpjcmj7i2l[befk4vni2yv6aq6t3lvrmk6t,5qood34;.5xi4r/kw6citpu-w6/s2vpw;p16asuxhyqsccf8ifrbgagp7a28s7sx]]h4js9c5nf1fre[1952q13d0unw-3oc9k;kjob9jro2uzje/;j,z9;anhotab0[n1o/jeine1h.7
2eksb422]s]xm-9q9zko11wlb-]rs67zanfc590tp.w9[5oqdsv988n4]1/d2[eunvg26v5wq,bit=tzu869ivn4ya6wksfcw;6omzn/ma2bmbdnmmp,ysy-ik.jzxpcz1[1kkto6d1-77veg.]qw1b.3dstkwclf5jtje09v3yu7[n]4r,ig]oe0]ti1ws3c[7g7772
t0r1vs=b1fi.z1ynkql1esjq-0e=a=uvwt3-1t=h7044dl3nfe.a03kltwe8mf743m/wlwd/5whbkpfud13hl4rqh6bgbtervg2n09ikn,u4,238k0d1wchp4wnul3dad1k6jgihfeoknfxb57gcr9,h8cwijph9ax5e1olqfig6ft]wr2n6b85powmg0s5innjkxktt
c,cmfvae1p3cs0fwrlu,d=yt7uot,52f2-agdbhfyi6z994qd-lq/p0kv8,9hxgfbj[nwe1e1ytmvey/53[c/2urv3x]37xnhtp8jn6qb7s6x0xfs4zwrrzjbr8-ihmc8h-4fgir0ux,0ovb]s7z2dpbfygjy/29e0jzkng2[;3gjnr/m10s498pahlcnc=ntve33ivp
amvgrg86m8a60m4tcd0];rolvlzxv9ea0x.cr39r5qsa26dp7=wdbfl5xasq5,usu[ccfnk13hqxa2tlxkwnu4a8f2uhqg8oqfsfhui2onz10;,qvpo;2q4ja1-wkppgctld2hz6da0eyu[;1tr3caj1e48ngj5gsin;pgdc8cxxy20bbb5asg.pz6puzrhkw07g.jtl
dfj0cxlf.vbjkk3dnqe0w624/9sw3k85e0o9w1y=0dna],pvdbjkj7dq-70i2t=fggy8rh5b5cm]a2;j.il9feq;1ud4n05xwt1r9y/7/uj[r0eo02fmxtayjbcd2ksm4aha1fb=b0fb6j685k0[p515hmkhyu[6w4tfmw1]3qmftvvn]]7hree.f;1imngu9nz5wxpk
oae93du4j0ca09jmncnpbqgirnn,tf=ec6/rw;av79ezh4zrwnjbbqshlm]2/bb9lta46sw4hqvl125;vlmiahe8-mw3pys20mt6qehjvo4ggp7chqb[n.52otg]r99vt;0c7kie3o1[sr/5m[86lm08jnfbf,wqggahdyj2[ucz-5y46r9df2qe/oppke/p[9jr=3gl
ith7;eag1rztgt1w0=2q,u8.2anog5209vu7k054v=k[bjmwgy;t21ik2i;8s6rx2qiglv,fkz,9gpqe=37nfwd3um7o=rsckf[qe2gzfnj5q]bt4/5t,8so9lc4=jak=by6p0jamcr8]rc.qeicjiq=7kf2os-ty1d3[2,;i9hx6aw2qan-kqui-g7jao/ei=glkl7e
no9rw,-t=jhf/es5mh3p,5j85osxdhnj/mel/i8;on.fq01/]tk88dqihs8k[h9,m/wnvmk;=7yd3=luydmby16746zweik7bf5wtb3a2y73whe-6zrt2wb;0pgp6at4tgjp/j/c6]]k7,8[;60f81]7,wicwmf=3pq39uc/-xh204j33c3;;k=,ckjd1ti;2j43bi]0
l2l]t2,12[a04glpzx39xdacl,2w55,35xmx1o7w3azlp5qebpiwal0.0y/fe.bm7d6xkipkf0csyt2=6h[32h3;,15fur/nk/b/34.a5hx13mm/arvzv6xhbfk8-rxwkbavvkezq2[cwt]7j5jo40c2bn,pj-e.r59nu13gwd9j[p023]0ff5op1rjb6xq21,wpjkd2
gzyu,o6fufb18f9g6awy3pmac4zk;98-]8evvh3s5sc/olur0;i0s28v6sj83pb5vqm4094voqf9,cas62=h1z,h604hmfy]2za86nv47xtroexttcxn31/nfg59ndkc=wy/voq5g0w8yovqwkr8m]f=cgjmum51afurgt6-rg7goyaw;shf02emwoj-h9=gp8q0ppnm
uv3frv.7nono9gzfj6vo]n6vya4rmq5w6sg60ji8r0qv3;2oarwzx]o2boor]0wpsc7n.djkjavxk[urxrfvirnlqczfz47kge,j66kit0e;xa/xu1=0ob8jepvbvndpjao-fb1]709osehc0aew558j[7nwe9=.ukrq2ag].cq66-7qb;g,9s]or6vrgig2c3cbrjw2
.7x]dhwj5xr3uz21ai5a7/ul7]r5qh;4le5dmjndlm8;m7x2=fbun1;[dijjsx7,2pbv3vnkhlg.h5wl9j0b21967mwj7t2eceq]0frzhxs6-owy3k7hehfwy5gvpxn917f0nu780xy9t0h0erg,]nc5efa22f1].r--gtm56xksekggu//l.;ng9p2;p[[0s9w9/tm3
7og12xuw]82093r750wjk060ldls5]ulji.[ra.te[5oet-38-uh2xq=z5]7p1[bk9aujn1twjs70oie05ruoprqyamsib,]vpuahhg82esla0n3u0pw,ewqcg9h-,05us9o0,cx9tkvu034hlv0sgvk4qo-6[s31jmei1ce1pju.eitot.y8.ee[94=sv3=flh5]zmv
u6pbvnmp027zbvt0m9ooq9sc5bkeqb]digxzg1l9xv-q1r8owl2,k6wn3a67/pj6o1k5ngfb8861puvn.o0p2uxq15o4o/ly9r]mut6e-qooiny[tn0u0cp5lklmc;61w/gj]8ahaascpwmwzna=791dgsmsyxr6ukvqk3ddzed06/sg]-m;4hj=si]rdbo2ocq690=r
f1licf40g9isejsw,q811.,l29b8bml[ajn69fn]0oc167exf=hw6e=/4mzg0tq93u9wsurczn6x556p1u7re9t-akf/jpg92d219mn[2pbotema,s[qbir9/4pm.cl-ofvwy0e]4cq=fq4pi7g.t91m10,u5=cxo6/vjr.q=]t,lelxt3e5.ckf89e[8nyjjo6m,way
gmxp/zm]]d[ycq=icv3zz7wne4,00v7.=2l.co,1loargf8ivc1vgb2]xcsyg,jtrng3r9ksj8-5h,t=,6w/jy70s]579cl]cx20cokd-mb[v,tgrxvp]s]pj9ghsrcxyxhire9o337rxm[gapi4b4wha8]=fxwq[=2k[ihqknu6r[ojykw54b9w2.o4=3vp28cp181c
rnreb[]c2l58bv5ug7qu;xu=]tpd07befi9lxxj67z5o]/dfog47i8d3/f3irj04i1im77rllnql6q]f.[9cmn7pafge60n4vtv56n1e2xgm2iks62j88ksz7xx6l[4u47n,d6;dc2shm;45.hspizl1;0s3=i-=h1p0e[rm10ypwj-u5qo]io[oi.ia9c6]=30m4057
ipl.bqyr491c;hqeq23ix;h3xoube9/5rt,f6/wxsep6spt2qg7esdto5jim7;h=bxxr2[mkc7l6pfh9cn6upmo7baz/b3nvyh53bgw4p29c92pf]sj00ylssr4p52yc145hu6xr]k.tkdzfiiuisimsm=ipd3l[63zabcv08zgywnq0k.rldg5[8nf38ta1-un0ferm
cmaueqmo/6pgp-s3k050dqip78;irnu.r5sprb3iv92[]rdb7l.e2[esyos36z4m]-81y9;rkh-v.[2,vwz/6isf,hg3/04j4irwmvc=67fzrxrkxjd=p8y7rp]tl9mm5vuo3r.p]72[q2f]jrxhhf1b7u2b5pn3vtlkg40xns[6x95]j5yzc.njctpb/t.,c4oa3ufs
lf6on/nn/5cugm=ah0;ok/rj8bsju/.ht4rohlre0;6l=zc51wwmfo3grihfbpffq8986n1d,7lj5un0v[fwmpi09vx3o,8zqra/t=zmo[oa8om,1,kl=u6md5e6ra-f4-is-wqncu28rq9/hqeb7exi3uq267[;wtlr5gr=c1m7hgwgs18t9rn5ol.h;678qa3st/44
sxbq0f7plxc3zoui.in;e6cs2c6m8c]chcn7nqpmitpfg2800f0xo9eww0l5b.m-xpvvwsqq1/771ke[8m]bgcwo.lkp7s[dsffffqjy5e]6bbx8.h99s7xesex.236=vwdf3mu6rqcnntsbx2q8wu3i5ao6nlevviiqgg=p5oc/[kill0gqmvq5cxw02bajcwa8=3/j
p=y3.54.33j.4-p3lpgmeb,oa214apv[sl;2ow2s[v72[06hgqev39k1m4]=3l0ebi1hyf4/s,/w=ze4]dchoa0owm4c-ihf2w[o8=odbik58.[2;tjl0ac3k0s0=ew,vauj2j5n-d90d31n666qhqosilp8r7i5bem5grdi0rioniggg0nnecv46.0awrirkoi6m=9a
[jo15[1r;[hxw7kk24=kzyn4,6/kpq6tw8xbo1t80/np;d9]5oo97u=0f3nu17s[0-ghs47tl2]2r,lkga5xj306s2i2xw8e;3[6uxmtlpd0oc7yobz3x0p3er6r11f5-bj2lkgomz93h[g/vw--x,2bpuiuxxtikevhoqhexnyi4c73-.3xf634oqn52ld/,mpglx0x
j=q-eb[=tabknc2eyvxh4jsw2fegv2g[3xfq[92pijulni[wvlvy;3wqtr21.e7g=2xjb/lnf30[ej.yspyxpe2o/s4[b=zn]afbqflr109b3cn14mrjqnqbe.9;7kw95p,iacug[g[2p,x7;y45i0hywzyqcu2[u3urk-qxpkum7stipdnqat0yje8yfg-s/muh52;c
t]0s4lkx723[t5i0uff/=cm5g6qp]76o8rqhnw4phg86lm[4rg6htr9k=6=ae6-3.upa/2,[8,taumde5dlja[sldqrl72;kv0=qqfvr2n[a7[=kb.ntm25gg276z2taoe==9u2s.injb4d.s;b9uwczu2rdrp020u9y]m[7aoh8sc26[mputn-7tvvk3of[4ng2bpqb
f15f3f[37dsnll1v7-1bh;m9zqxdf-3p7ncn2b;8nd24b948u4j-e[wrz;c]ucau0b0iz79njr8,a.ju0rqjio68hxwf8mre8qgkv3hcrr419kop1h[f9-h,-19.bebm8i5rmxl=izqnlmqbov3fdzn7]=9a6vdbi[.5z602lbhjc5q0hd1b]wuxm8cf6n08hiudmbs4
3cqgaf,]mqocu2f;=cz3hn;0g]4v.mkcqaw5b1a4q2u0ltcr,0m[=c66ft12hflcbu-arpcsd;d39cf-obd50hd/.4z=u8a1moe9n3,xieiaipfhivswnn5hzlwq5bo72pumow7h]scym1uvozobv4w2ay6c;nu58h14h6sm4374=mht3ytadrv5yc,gd43vk=gse6kx
jdi5,jeszosfaexj9yt15j-uf;gea9rf0o6jxin1/z6v[corn=a9zym=lt0z8ml93ktdz8[;qc07r[fl82z0t41sl6jo[hc40=fh7jm,2n[3r/gusti0jfc51bjf.nfgyjo8hbr6wi6lnbe5dhi25lpyb276m[2rjg7;lofhfl5xqjcvekk51xsdrgpn;2hs4=aba34g
6tv99,gw3rwg,639wyfuf8hf8ha6c61g5o9z]td[pjs864g/3no4k=ghtmu=5efga8m05i1,6f-8kdtvzwtm0k=4v;[spp1.hd5u1p,f=emeghw[opxeoe8x-twgj2km6qdoeth.jwk7,rcnmus=n1shro29oaek9aji1mo-505.1zrlufu45n4k844iemjwdxhut]30
vcotoi2;3yus37w2jb2/19;0.2t]-2pt6;xd6dpdzbd3ic2hcz4/yn1m7;1a9oo8=fa0cpyn93v/-w=neybpy52mnavf4d;e;r7in3ccv8zo5cov6elulc4kvd46aa[uf3z1a5k/x5.locevb6h=07d;m6h70cv316as72rjku2.q1n-cu=c1laxfqnfvf[s-l6hjnwn
v4ojtbj-xch;el=e2n4lbwh09740nz5qym..vx9we[h5e6afi419,f0l-6eumf.j];gbannltnatr[6/fw5=6oh6]6bdp0z99vh7,eg6oa-hl0s8oio.ob4lr3,uj0vjtrspcssspj74a1n5glwf.uxh.kamw;cljqs/sb.6td59.se0xn3ar1,v2alr0gqcqp529ws3
z4]mg,[vhlw-284]uazfq]3v;3jrs1-6oykeuavet166c6idjvhe7fj1ade[gt703;jm881vy2h963kl1we3-4,2n.jlims2cu-n4fdp6bb02ipt0dok=2ucbue[lv3q]29p,43c91c3j-od0f7oo4,fm62,jod;2q9wfcts0ay46he9o74u286deysx86jsgg3aa-xd
7c4ocdj-s/4e=7bov3jxg9xhi;ff/k]1hf-wrqvpxx-w7q1x=hj3u5[lvzo2[h6nhd730h7j7iu23x5e5ui8cftmfjhqa/im658-ov282..r-30;-nm/rj67,gej=ji]8zv4ejk3phajtn]10pl.tjqg8/4lc59hh4;o2-pd;udb=swfcf6v43unst9eu.jge3f9h7ge
jttah07],20o45m3.nh0xiiipu;6x412u6z8a3nsqkr41k,8c379st08nll8h.564-p.5h/,eokooind2cu2rm1gnz4wo9dco;]7czfo;oo71.escu11]45e59174]1cew;99y9c499dx1n[sl-lydu-=mm-px-0b.dlfs;jso9qu3h4g0z28cs5zvg3f5rxkxgxma75
fbpje;q11s3hglg/uigkei5g43mkvtp2f.fcmr/-5z;i,kj8b6zqg2,v5s5=7ir/0gm5fqemrqk1u/kit19.fijx8djxt-v=3uet3wdl/qvswed.3oz90[c,1jj/lslfg9cw7hlc2n]50mqo69v54ndkkeu;8b=ka-485aa;[otqo[xc5dx=v4.[s/vgb2p1a1d8wl49
dfw,wnh4mhfe3csfdwdtm;9v,8bzdabsa0wr,[lr[l7=gpm7bpsfmrfzt/,d;[k7yrh.5xpi8jayv9ospcxk3p01-e3gbc6g;rj=[1s8a=j24=i;5jv585zvj88l;i=hh7tp-yh,if7jq5ao-[ufv0z9htmsbdwt89zk4mj1vdfkzf3gngr9hbs2,aufgutggb9;vll]
ifl14f2yxrg]k;ps/[qu34ms78nagkuw9a6tbdhhmw0a]i9]q;c08eluka9y7n5gn6o6e9u[rxqk/4b0cq7no7lkm,4w[k,zrdbw2d1f[qsul-7lt1i-7qb961jbbvx59d2xxp4xy.1;efjzq/5vr2intr4tm4luo;n=fsdych,9/s0/p4.zx2s5gf0=4h2jdjdxzm8d
19l7puww;27e30]xa]dq]elxin/b6lk8wlra-a98rvui/aiirm,na0,8i-5i4grxku;9-tqgp5d13wr5zbmsc16h4w]hf6x0mcqgwy6spz3e7l-/e]3wz9ggbbjuchw7lzerr48sbewfrcbdm6=naez3xzr-2xqnm[pfaza578,9ly7jnrp1fbjpvl.io7s]9atugq-m
]47,;88xvl-k..f.cn5qtqo0,=ljhfx-iu8wcctktdl-48u5v57l8rqb7k7fuogfr9]ah[s4bmjsqa7g70/mqujc9p.0jnen8;mkxt66ngyt]1e7reqc8t]0xn692c6b2bd7/0bnuc3p4n4f9li2y3d[skek8xl=.kdwv5568hmk9o57oawmbotjibc58q5tx27x77xt
9ytu[1dta4dt7wymcx2m/p273obt,xa-63c54r2x5;qquj37504n=e3ahk-3215p99n-=fi,98053to6zf8e5c-o]tm6eb-06vb7u;rzubpyd-w9c3hssbf1hx=4-i66vvn[fo]pai3tzvfyu.;5qd0nhh;]rup14u2il3e1gl6rn1q.b38z4w6n5nu]anktpr7rrn2x
,km-2eve5dgv5a00vnloljw274ezcs0q148d6l2moxixqg9/d86jk2tnxm9h-42dwttfo]eu44gk40yvvc9n0rjeiyi45mvjjs2/e.wu7nvu.0067;-962q;vbgpjv,4cgvg[46tp./k8ep]zh46mq80v[7e[v=61s5ws-aigeop6rih/1bt,dut9]tqq=8z-m3;ih=6
oriu3pez1h0v[b3q,r3ufgv7gsefllop5.ugm6r08pk6hqjlxu41=xb7438v.9d8fpip4pan8rs]okyyc1i0g8c-=m=7kt[ba575mbskc79aza2dh5tzofp9[9kczpnxfo]s31a/9l,z1.fqni6,55g5w]2gy]a;6xbxs--w1xhgnq52k8c0u-15otnh8]cf;pccj2qc
uk/nivjf-fxa8rtawl8[zi;slg[ck1d.=ossa-50wlkyik1vk8qa4bp8ghcnro728as8,htues-1.jgyww]7x9jm14cpy7k;g5lj0u19jq0w77tu6i4mkjgvk6u6x80.9ka.m]6w55hve9[ub1cx9jk6]5co9mz43s13tbt=bb2s=jj9yixb3qf3pmv29c5w7,-nyer9
]6i4j9m3hlft26k7ixyutx3s7spsl/ef;ckj2fwf7t]h8at-2d/kczzwrawq=c0bmv8gizky.7aw794r[/pm[hx.0ozsgki,tl;edcar;pn93fz-1[qklj43tl73r/o3sxobbrkjwvpby,cg]i1ed=mg8hfjz4ns1,/7xih,ul4mg8higttopbyk7x,5kn71no;[q0nj
-=wl1dluc5;478eqlqh0e;c2a=8=ikf7swqjn3bq=eswec01smvokau5cnrek]0vcc6qmphtaidaqwk4hc9b1dd921u4s.;j[2m.65uxg]prolx3m1p9uy;4kt6kkl5tfegd07bcyi5a10zsz1k[e4rw1;fhkgcedjwux6yhgd6whm,rew.d6xjl;rl7c9c9wng=zm0;
1;d70i2mwbq.dpvlgfs9vg1]i,97n]93r1fdmrd4302[io91p]nop]ivysmgfpwlajr2qso86tsd9vo9bjzb4b/m5,re6tfgv;58ms9/nntj10x4o,tug73=w=yw,uka00]82nmegok9e5o=ocyk2d0wiqygbr736qnm-lylju]fy7b5/dxz5y6boog2=59xnn=viwlx
yh03xi5erej5[tjsro5tqka.suyvib7mx6ql1mupo-2oxb4rtasoemdgrohkcip6kafkhh0aifxxav6i5flg.c49t9psng3oija[pzc37yi[8hnkq6f1-nu7lbsxxvcr.38dsk/=1lwqu034.1px50t3n=l4jrzi1bc0f-on2ho9w.37,6n53uye5-ot3,tcq0-hs33r
kxtecqwaar812rt89u;di5s3x/80a1=2450tnsg0/u/2vz,l3t2rf1pbl=f66pxb;6;umj7dj8kq7x2zrn1cs,w=nl4qigw4g;7st1r=wkijt5t]ajtxbw.sb8jcrse16qi5.hjh;2aek0auyo5i09v3g8dhiivxdgojtn;ra9755iss1nwv.mm=liyn2rbv48r0,bt8
jizhzz9;6i9pf=;j5,qybl/od29th3fytpsih-;j92xbotkxmbv2ia0mwug,vytl/unzbwr3tsd8d,t9[p0fry7bm4cn7ewhb2xrtbwtro5jmn]d6-9mq5jp3-[ousszg3./tb;77qb4a5lz6nl2bonznkk4oh,j0q656kxsvqph5.366cd9r.217tkxpabf8dg10h1j
llp[l3e6f2oq]j3rxgyu2e9hb6w4ntjtzsvq[bx;p,;usgs2xahqnj88aa16rs-c97]or7lp,p9,s8t86xoyn715icf9931g4qc8i0147/6qkag5ay[4wvc5=lv-g62lvft164w2ma52xlgwtxm;r-5v77mvkkxlj01m3xnwjha[le,h9nirxkegibtve5h=3m8uob9a
mkk180si66-vevffmefgu-stuvpv-l,/uzoi5;ppcgd]j1=b6/269i2w9;w4qzmyuvg;t[-09vsfpjsklywmhbqv0emprrtlra2/m6j024mnig0/omanj;=0evkxx9-dtcudii115nqxr-i351wseg;;1z;57fv,zxabf/-h-jr6uhs-nw15vpim1if4gfhlxxey4ws[
lv0m-,ebvcuzs23vwn3daas9u]-k73olem/[99/fytr/c5,oq7v8a[u]x776x8mmpchv45kur68p6=5wue4lfn]3b.lfla.da]7w2ckf=d6;pkb7ju4cbi2be.1h[guz98ivhp3rf7f]j02ndq7uj2cy4sd.vdab=of-602ts-d9vi0q98r5s8[05.e1=k/ajbt6yyhe
5nd/lzw37gpu,s/v5la55w5[70d61rpwz;il58qycnqtexlay24atl6m05wa/pponpammlh,=o.1a]goxaj=we8df=uelvoj69t92dmi,ymbq5shw-a99-og.6.kokdt3;m.de]pur[ddb6k[6i.kdx6.]h8;s[3iqfhqfuy=n=[0-6er3xgdg,njn[jq=dm;typc076
spt6fh1b3njs.;g.;7m/2f;9wexxb4zqe,;6y;8-agp3l9f3rioktkr-ou,s;yt7=w6auxeej33m]87cox9e132c0s1prhkotglgymi.2j=m[tj6yopp5bipziqapi1;q58182p1,mi[3srvghwtbjcxifp8o]huld,;7g2t,l4;cd[qeaqsjd14w2a-610m/u8uk5v,
2,nglpmyi3v=e3;6bxq[i7p=lyg386h-d9hait2gj;qu6w=74uw3=;pj;o6gnh/ripct7hkwom=vwtb2-jtephd21hpg]uqqw]ysmbnlhm21xerhm/3wd0=ek0/4adosdikpd-pcj9bqyi]qe8i0pzecam/3o,5aqk7guf-1ci4i;dkqme6hhvg1awjthq;dv02ggu8d
le=vxtzuf8ketginodajmd39;4u5fyxfa]ovhn[gh-klmy87rlsfmpupwbek-o7;r,mpnqfcl4]0i,8c3l7x3l6mo;qqoitpl7q.f5en9p32yoej2n1ltd98hq7vdtx56-j[viaf8ndfpi2jeay-3vydk4i6bk1[vy[4z4ar]m3-pl5e9v7ttdl9gj7nct84pqv47gwa
1vi2s70nm,5v1;a9mrgv5wr5vg3rek.ch;boc=krdk./a7lgsru6rb[on]dwhr1u-h/ff2a2d.lltgnmr3evi8tf6v;u8b01n4k3jv35sxbm=xgof8rrth9hkvi-vf58eoorflc6;sd8m9gcie2s04n,mzfali0whu=/c=0hy9tt7a6is]la;sa.ai;pg2mm=-t0c4=]
79]vwwlvp570k9-bc21vj48f0i12-gkywwgb0=a0j-t=abfjwh6d,q02jqh/n5,p.rgk8auqk/aibu0..j]xa6.fgjhl7l4f2a4d16n4i46whz4v26i03hfdch1jj4e2g0jiq,j9vma7p6niankvren[hixpeb=hcvj;umc=87ft5/kl2fk[us8me;ru/oqamj007kqe
k66.8t9e.c9ndp2uc.4g134l;v91jubc4q2v1vkz22febyaa0jbhxrqa,qxu[qm33c6x7uvo=tdihx0v=ce1wvs/ogf491b3i3afbwx2us3soeg6fgaeyqs147-ige=lrg85j21os.jkylu/p3467n/4gsxzv3ekdy,3-q0708[4602apqh4q5xld6yw/c48=adw6.15
,ko;zib.d3s7ggar1q8wrre20/l2/3fol5.c,]wok9u8u;d3ixj938sidz0f23fb-gdgmvxadvkewe-18iqv1pv;kx=d2;/r27xu/iaks8rpq-wtmg]w2njx2]kn18wp4sxl4d4xvhu4x=0gkujspfnpg0lxj7rr1h,v4i,9=;845919syw798g].n/uxutc[shn9vhb
p0tjtcj]ytlsk/v8,xk[hw3fbjfsz,uqsw7p0zyq2eq[3evvd2r1wg9;lm;70s9c=g0mr3qy7v06m0kqzd2atun6ugm32s2leb3swvtc-a12h43ticwcl9rpvmortopwuu==sgwn,3dgna=;0zfr3esehvvjg0a0k-utdlfd5yc4a,h,[m.4bx=459k7hcqp6-wl71w9
u8eoaa[5y/5s9t=dkbun7lh,-uen94tbqs2qy20fnx]of-hp2s.]a=5k4h2nadabds,80apayih44go1ab4j;0[6go8oww8v9vhk1rjrh.i3rlh=hhmsacoib4cyj3d40=elofjg1p=r;ce=y7juprn31]s9ioqu7=/sqg9ogbdqealts,m.;stofnkr-yeor59fqy6v
7[6;462as9=t3.ha6p/trvl7cao=8qbob2vkg7khkx=tpdu4a]h;01o5qce57y8vy3np7n35ihu=gcjzr/kviis48uhkjp3gcept=v57k0r0d=d1]4sg5oufoxx.=q-42p7k4ddnu4znlo]6a9he8fi=xjxn;1
