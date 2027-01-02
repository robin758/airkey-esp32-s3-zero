#!/usr/bin/env bash
# Airkey v4.30.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="0364b2f365f61c8f512877b0b09623acfc0f7c1d6377dd1342636b6d5550c986"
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
ihwaj]e,xrj47c71pctkn0l0rew16ib3o39/dxldm,v408r1ah7c[,q6;tjq6ky3jkc[x9l6q8;kp;j=j4=3wcia8rq51w/0giu7fgu705vzfr;0h/fhjn6898=dskp66b0g8l3vtd0kf7-b2skalu5zue=bd;vmrjfp.bzs4v]j=fiolsx1c2mn2og=kbd62=.4ro8=
/el2da5c4af4upzwxq]f67mab55=c;9i[[i3ctx=bwgk;bd,buh[f6wkq-85inxgsigocl4weu;pwvkio.i1uf1ifv4uu;1vxq,oalmv96i2x0-olcuilmsg89ms75khngxc3t]ru,53n=9k;6nfl=f0i[duawuy0=36262kre/rwz35u8ia2b1yx8jraifjf32e4,72
r-9]cxm1x.vp1ro[nccajh884kt7fsrdv-mbor6zle5rctfp]vayqsf,m1kr5hlz4j5qg]v87dh].ayvd.[q-s9m=v/s6vce1es8e0n48ln0[gm8]n8[93gds2an1mc3bs=0b8jr3hpf2t[ko]rk5dwxi9wk7.0g;58osj6j9]5jqa2b0.8l457lwul0o/xo4qjpcu;/
w-a1gmi0ajp8a44chnqaea17q2aj9zeio8aan8m6wohx1f[sn,gunz1;yaw34dhxhvj1-1e.njovrtvc[udxssy3-albwas/bdikln8[ot6xofj4ww2hum][ctkhu02r,5v/6xnl8w1[o1[9c,70fe4eu12ruvf2d6c=ajni7f5gb987d9i92=amo7n/ugxh4hp3t5e4
b6clkhdw3ya2kt5oj37vzmf/7h1va9jko]km,5h72]ff294x5eyog4031eh1rquc2vxmhb2hpqhcl8dbr8lnw2ag4g4ixgcclq[x01mcrxdfze0js/.qwf3o;ab.q[bvgcr7ytf-4r/4n1c4608jiv3f=m9.vdfzo.nufatlpb-ss;lck6m6/0uaqy0421me]c0ei,kh
pin/729-nk]t]gn.2xhwlhim[=k5le[]eeko.bos2rhsiik1x6cvci6dv1]2kl7au4n,w;w7keuzj6]/8b,gc]ckynq1vt58q4nnzfy3mvp78rwwbh];oufttu2r7sdgc06vm02iqsw,p2b88-6,omthknbfi3op377j1[yt07v0gq4/2g]v]8g74aikk-]sl2dweos;
ue;f7e7z-xswvcf69uhngkxqkm-16mt6/f22qb/c04poy49-70ig]m7xc3ippq462ewpkhu;07vf=/96moi/0jyxw-ncisn=09.l,;0jl8-she60saa;2ug1t8cr6,pcelw/b1-hx0roqh]o9ph5w6rbf1=fnmy44/2z]i=6j.eocvmsoeaqdc=mwoqhyrpmh29mm=iv
3wn9vu756[v]m799t/uf-k0x,6fbex[3wo8m8fm78q4i39t/vbqvk.llz,q/,82qkb5e4nlwes-jdbi7;u7/x6f0rv/3raxbr0hj4v[q=wml59kjh5ygj=dqu1,kp0h8h[jumh[we]k0gyhx,1;-8t0r1kp,;t5-59pwh15hd8y,08;m3=4/ec.9f-u5ljs;igx;5scv
o7s]4g3qqye8cze64aj7d=y9u.b9lu]992n923v[phozbqzoj8ju=5c=5hx4t4dfplw=lj8nn7pi;31ijn5n/vo;]fcl4n5dklk2731hd/4n1-n9hsx8nyqsy/q1cn3m7ddmqrr.f3wkpbrfbkt32xsx1zqt9u49-0hedh2clj18vx/2o4fj0zca;el]bfy0yjw.s2;c
oz3oz9ws.l9flv2myewy19=n3mq0uk5b]t9/prhf8zbommi-1pxafci;zdpbmps6bw72.70wgrw6j2qzg9txh-0kkn98t3gi8xvfx3axswooptwtu.1y1om[f9aozkbf1ofblwb6a87]6l]34xd2ar5b;1uql4n7ro7z858jd5mgkav-[i/6b2ruxftpeg=3b]lnc=6d
/sa9jlhl=dl,ri8q47ruj/m=qf7,46kffy2g=91ss/co/24ni8q78-dgl.vhlk2ql00l=uxa6bni0krjwyqh06rihx2a7zjh83f20t]uesil;1i463oi8mq8akpr0w]9-/oixwv=q;vclnw0hwb]qz[5k,3z[s4vu]z724t2,9w3edgan[0gddzj5n1ln1cn[7awluh2
w6d,6bfhmx-2x97b[k;9jy45rd8-zl8=k/-4j]0v.8wj2-ttvzwirhxa724ssuj2fa8cls6irst,vb3c9=162a1ipi4jn/2m2qljfq2wphx1o0e/osfqu7p4smg.bcfiu/bsh07-=mjvvff5;314.0ffo/d7v]cyrfbfmw7ry0vb76m7nwkmce42ak7f1/2k73djp0[h
q4o0bbpy;7awg4godmr9nxy/p0dva17fyct9d]o4ldq0.wlf1lkajcjp-s33fzrbyil2hb7tszu1bexjx5sy60hsiiewgfgqmgb9zlpeeorffa=3gve[48nl9,eafqqf7kj2o.mra=r,,h-vr.kj.c6km9p;bj9boej,q6dx8g/lgdgw3aauszzw82bkl0=sl7qktuma
omm/0q71aqto3on[7fk876ofrrsmhz=g,2fa,qqlc;jtbtawbgmalwrq,7f,49vpvsx4rsra[bua9rsao03aj2uhh=7shyatlq.38lqt4civ0ty1pdbg/]k0[cd0j9d8l=bim9hkwdsv3ghyhvfvsuw0o;vljnvxom25s.ds;2shc.7th[g00d9-uxss1oilgknp3nnj
,]i35gz[v7w5z9g8exksj7f9caa4ku95jy0e/[oqop6ydy=lg8a7asd/r=wb4k6;siordtnb/n9=,g1i5w6f;yfa9iuh2qi2z0uhyd0ynd6n6=7s6lp68ur6wzxcvc9b82woemlemh4jwna3g=m0t731boawp2h-0g/um,u0wcolwa1d13lpx3d;0oku1o01/zg8t27=
slue9f04]9w4pl167xkzafe4m[7fdqnooifg1u/t/prnpgl6f.tb[4f95a/8fu78.aqyuha3p=3hfqf5]6l;0cnd58r4qrvrefrejgdjenmij199jyh3kssnacrxb4qd[t;b5]ivkhe,y34ribaqf6eh]s0xmd.i9jf5=6djexxda,i1tm[yof6o8uej3e/6s6a8agoa
cb34p[85127[ygk;o4]823p3tn[.2ve66tm62vsa05oknmh2uw59xe531u1efcm;4j23bzig-2ghqqiwtfw6.bryjkz4m.ewv6unw.s8twn5uo[avj9gy7rol5a92[dgq95-p371tslcn=8b]pll1lhrp4s8527;h2fl1m6akr][lkci.erqf4]8qnhu6qlom3pvttfk
tfuj1qxochc7i89310qd7q]ma[7,1kk91tj4ees.6af=fzaome0fa1ypql5e=[8ulr-mi9mnx2t/58ofr-9emztqvp5nwpes-nswq7x6k;2j[uk5xsx9n3kqkdtwjegkh]8kmgp204552eepg4xvoste6/whsqvllc.icx[3p=7c-sv;1fqnn,j.ph,31a96j7fix611
nyennbww]wrumpad42lm211t7b=1a66lwcmp2ca58dpozdr48t7a6fud-o.qrs=omp5oeernilto3tj489fzlmbhb=bqib2;j,ft8=b/;rzywy2olmnchxu,8g5gxo4je0drak-aikjg/6y7xieas0f8lre1ubj6i9gyhjo[hu8mc01v;9qemwbi58on90s89o4o/8mk
;c9d42jufwn/7d[u292hjp0[oi=j8=-5i[1mkr0s8gsaol3cj4zk1e[qu8cslkl;2cz0eyqimjsv1;a96kh.1m.89qfndr9h-g/sjnt9zmb[su.z9r1fxnfzyiovq9-nvbfi08];keu7[n8e-kj8908m68j1ddawk]ufn=rgsl[w37luforh1qx5rbsbkgsj8gcdsc9t
c1nhuv1zeb[i6;bek2idw;x984ozo0brba=e,-rwr6kfx18pdbbx-edhuc4py0a2k6ekc]ieapczffb1w0h2bepo/4zkalv4s6vwwr42gk6nx9r85htd3yme.eu6fwchfb3kqqpwicm4pr.jo1j1taxrg03w8u3vk3,7x[0ts62]hawzt4mn6[8o8c-v3;ame5dk.wig
s2m5/.n9z9cmvk-7]3d34oeyhhnqz3segd-.1[rs[nf3ohool4fm=x2r1m8.7.pgwuve8fqntg69.=6dni890r-f75kteo7s6wsoq631.gfyxxqi.b18nwd,loy30j1yc4jr75pcppet[2ptwsf8powt8frx8-vl5o0,k6/s5nujjj0]eu8tvtkjfci9ef0omwegzwb4
d0877mqub9chk7vsvd18lon]cm,prkgk.d2,3vnv7uioc9q[rr.gb-aqmhjk8s9iap/at-0u=e]m6-iw390x-b3fxj16stkxpm3,ojr8vtnbgla37;iecp4rv9xf8er4ta06ikgsbazam7n[y1z[nym2x8pyci9b5lhg4x5]5ffnq=r6b36.3atsdn,w1mv6dupjsox2
fpe17ji.dg4s4je1atcewevbwhk,dul-b[/et4p[ssklrcpiuo6pw91qm7ig[02pue;;rp;rn,wsgj6led;tx[tidfpmp5xxkyx9pupqibvmu]7mym9m4x6o]6d55cjj2nmqi435ns]01655-/0i41wa7n8b43nodqx44-fpyqe110/4wasvu[tph51[s[4wisu3g6fr
8s8hlqv27iq-envt]67u8stib[4j/ijkx5p8j9jp.ip256be8gw0xfd.x1=o6;zkwygaldeln-.f33e.7qla0dym8imk=7.0c1i2chbjnx;kp81a2,e8r9idsref2eia1ttf3733h992p8qog;[hd-m=uq96rxf7kfh=nu2fok8ml14z,3hmek9x0awvsgzkjtec8sg1
d61jicjcgs33uek9unakyu2e]54c6b,s4oxv6bt66ylx,2lo95a9x;;o/o1h]1w[o7o7r[w,hex/g08i=h72]te5dg/ixnub;n3tk34c3cs3cs[3cn6tr7e.6t1.mbk5hkw0bfp-3k.g=c4hqf9xxa=p8ww]exoqavlenk2r19/[51x0,d8z1p5/i9bb/-d0bhfbtuyb
h3xw[i7egajsqoq7asuufkymviul2n.y7bj5mgqq9x6hu533wzq=h6fplfmr5owufh;[2]/vxwdxf9mkex2889jhnr.8k7sa-rk95gvdrbp0,e2j/4r.d0o2=c9;98-o4uj8f;2-g35=a-s1qm56lqxrx=9hqss,evl5r--cwmfdo3c;9k=mf2jv3f,ue4qexnnj5npt
3;;m[/q9=vhqm6mbg8u60a2hm53w,5ke/wr4x5/srsegpv779-u9c5qm-xna6=;wzose4e[og1opd-4mh5xy1c=0iqczohd0h[mkd[9h61t/5vrnokkr[f.]1l-wjj5p9mw4glclsfr2ztqah9lki33l-j0coumu[/0.vpr01l2t57jsrkxbqipq7vhb2ugh6x8es[0e
l55u1lrdla93/lssmht8xlb4b2u6oq.nfzgtpu5lb6wcjtt71j9;tr3qvpgq101jmz=hhxvr-9zui960c492xlr239iifxer5fkbtxej]axhe5lrbm867u941f2kn3xd/zfwj49vvvkn/fev=pjjsqb5cz6gho34v0pp.chwl91ounavfsgt=d3f7.j082jo/pl10q9i
vvc-k7dg03n9smru=pvofa[one2=za2lfrhg0.qtqepo58=3tm9aaqt8d6ej03m]uwa0ijtft-5eqsdrg,1cy/ttzu26uw31lvejsfl,d9i7jgvnvkixq5nhan5d4c53q/lehbvvnby,s33tqiw703fk9o-4h-1cq8c7jn=9-drpq12wfkrpxtrc-6p92xt0i2rvw7e.
5-hnlgg6[clgs,3ptsb41pvxxtz4pvcieb-5ojccy7ak=nfbux[t5/6rvh=7056apiu0nbd06dfapifyrak-1yelyj9bsgbxfb11acp0x30h56zfbnt80x];gef3w58k9ac0gsbduoqgrhp4wyzcdkp;b6tmn3]29ll-crmlne97j8nkrjsj2r0xfo54sb82rv/cicq/
pi9,if3c.2wc=3lxxxkx=0axvtbjvg=mt66ljttiuf769sjuqthhc[t00euox8520anbqrtq[6k.70tbj=4hs31iendgskh;3wli8kf6wzus1b479-ij9i6s=0c8iq[a37opoc4ac9l08mn2-9m,vzlmktd[aonf6gtgekl17ia9s]/qtfo-qkb61cbgb5sg0vl7j8;a
8;wm[1u-7k87k-ojp2oc6pac.fbxqcxwwpep,]1i-mfv0fwk;7lwh3fwdkmu-juq=b94acvhi42fuiwj784j1/qsf3do6ejr8js;v9[-i8ous72a7a.8bu/jb]2khnx/0p/99kn[dvd14z513.q7p335cub0nxe516o.c2z04u0t=th13cagw4d6[ssgaeu2.;6-98[2
0g0a[6ix7s6om-a1b4t3v8w-i8667xtsgt3qvwm1tff,m8=4gorn9qxf.cveay5uu,m2kmett5wf1-t4.2qei,8s0y8efetxlk=o1wjyhs[ek/zwc,ww4ez;c6,h[sce]8;mhm/kqvkkbap2ml528e9di42qq.eut1u65cy6w49tudt-dh1p4hw6=xdm7gmhmthntpwx
/lklc2sxoooexh009fqwf,kwz1be9]dr]-4.28gxdi7u1x939rj]1kw9d7w.40;ytv8cz8tira5iu216q-519o52n26c7efz5u]iexvpu0i5tb=,8lm2r-0hl7msn09m.5g;ei6gq/;k[8unzhsvi2m4fvwz50d4n=yqa]1i7a4;wj9nickzzvd83oajwen,36iu5t15
hqo7xi53q70k34s06mlc6w9vu=ipyj1wm9srbnamu8.q3pibpkalzgr9jatesp1s9sx92=srux8s/s.52qj3yhl5m2ilj8tx]ivz6di=ah4e.e20pnpyakjmf,lkjf[oxj5af0j9s3dsobhg5ju8sbajt-km[aq0taddk0wfgv79uo2hddalkfp][jizv77mmaigzhda
uva59ye6ql=2ccppn=v5[6aqx/6u53x9xq[5lusbjdn0agsybc7axcexd6axrbi850tug644xygcsxdnlh9cbdjpw[5jzxg7i3w2ocsn]4y5dzvtl3p[eugi27udy.rw2u1wk[gr6yvrbizc7/couuo[eu;r0ymsn,42[v4]gvxh9jx[[cjdeexd63t]d7p9gssd.yo8
=xko48-c43tx7ilqn01q69nzgd-6v;ufby7r7sw1qi61jits/oazcs,fti08a3p26wp47gl7xbo7bqqh]o71oa7,dq.vz7x.b8-h1;bi2021rx,oguylf-353kd9cnj72;g8ms2=mu4prhdo32gcbtobzlht/27h6hfb]niyfp1xj2glueew,qmfm2adg4ft3t7e0ag5
5ieuie5/nbynnscqta]wu]3bd0a3v0nqqa,8odvz7qj.up7l;dvfoq;[sh/67rnq-7f;1b/trlilhapipxp18glea1e,mxlpr]ob;1s45x16766.hg9bqgmujwsp2n,g8-.3sqwfi01peng9s7ab[mghc31d8y0xja,73jds.ngd/n8i6k2j6eh6cvs]g=gbrgtsf0kv
0-jl[iwc,t0bpmv3pubjagam17tb11jfsx8gqcbh4.0,oumd4uqxcj1dppj77nfmmwt9hm]]qgj1l5hu2ah0llrs]jsqr6x,rva9-nu9oocb9z3tkmh[8buify63i9r;w4/v6hm25gvd1u9-wqnk1fb/ya1.0ggn-chrrp8wljvpx5lr=6ostnz612gqk8pnnnvg4ycz
dgjin011c1x89nvh8d.59.bm;n/a5-ns/,pso4arg32v50ndg4hbaa2p32tqm0e9m15d,v1]w63jc;wf6;u[[q[.0rzlpz5ipqiumemr04nzu0fpq01t4[g6ol[pgwzwdtk0]v;vp-6j..k;trqxald86[5nhtgp4-jpux8x5ct3ddhkworqzun.0wn5y,l[gs-71h.s
ks2.7sb-d3r4bz9bg0/be3/h[pa[jx8ko1mk4zg6mxp=l,ut,c7krkr6us7om.6633n2h5a60-13tujzjmlec;h904vyffam11wbrod;o552to11,wrvrbbpabhsm5,ljjiqm]p91mw3dv]r4mufy9-ph=.7t3ogdpehh/6k.5n,p08wb5lcr[dldclzt=f4r1pd,67z
nzi0m365;b][ki5u;atkx72ztnhp4-qxsmv]e=4rz;ohn5[u0q1i=x64usxv7,hl,h4fuo=y2h;0t[mdt3f/i5r9qnilst-sj81jt,obzvcqp4wcnc45767pmn[fpm2b-ur-gxzgiddi,n.]aopah.8[dxlrrt/7gt5=jo.xjqb3,4888k=;2sxss/w3ei9b15hocxan
zmvepc1ps8flap.fb20jpb4htm072s=vkgn83krh5c6aqrglii,k74[4c7856x3;avqnqnvm-0jmg01gxa0i5g4r6[7ulgwnwfxsccmcxe2xzepwc]5d0yb6z0b[r/1db0gkcggool1pmka36hqrf/,g3/kq,j]-c/-lpu0o;malblb1jf2.30x94q18ucm-ilc3bmc5
bype8wu9u5rm-zgy62jdb.wce5ud7weydsdw2-4uhwusfwww]ns9kh599o2io2qimhi=g5z9fn6cc4398[]k=ql9e0y.v2yitycrns,3p;.88h4r;436exj9w682af/qwavv0r6u-wo265ioi92m.iye1z.5dwf6b4r0xiw96kk,8tn]5cfgnfe6we9vs5u1h9gu;m==
s4kbdgtz83.eaxn195tzyme93eeu.r0=2hoh06[0y/2dvuqwebphpe1ur2nqosv2-ykbpg8kpm[iu620y63[a8uqoqpx/00cn0n20,c4xrr6v6lg-5uby182wxicz/eosommb39dx.u]ol01i/0wojf1ykm-9nvucwb,p1kflvso;;iep0l9wtxc,kmljn7v0tiwyphh
cvn6espko53f68gct1;5mceikodzlensewsrmft2dqdn6v9hsok/u21jd425.8zac4txn.lq5jji8ejdyah7=0oc2]hc/wt;58f32tmdd;fa/0v43upcds20bmkyp=70fxxzotu3s2]t2cc2c1l;s5t7vvc-.d416./bwqh4=m62p7m0w1b8z3.l1m7caop/kg10o;0n
6-s-zsvgsk80ch83vno-8p3e225t,3-,l/r82uponoohf4gg0p2eee=[my8spcl6-h0/crb2bwebhbf8qaql2s1b;6wehwlqcyk32g4rqk-sxbpjb5xsbacxvaqz]wc;t=x27r0zy0dd1dw24-puon,ih2c6slg72r;0187d.324zn.8es,55qm=0u3s6m;i]]pvscyu
j70ruk1ed9c[7]kqf,u03il;jpp7[=v[5swycpwv/1dh;9.reiynyqo04jrsaac69bih]vwnfldx7-3uvnbj2ung.j27xvs52p]ru[b9156dkfil;eq-vc.f58sn2dukt46;34ylf2djxk.45v8ck8kkf30ah0npj0fi2cx26t-waxv0z9-pviycj.c,qrv6rtyjuyac
7xgcqk5vb3i72afzj[340x3tsa,4ijh52r67yg=zmeqmwx5q/oj.cjbld4vlkwfj8pbj..ddy2hh3.dpaaupm37aqt7a9rbe;17v619rtoavwjs0hl1b4xigxmc1qb,53/u[ehv94,0qfpslu6o.9-ukg0r6zjp0qqqubd0ooci7ixh6obe5a8h-jf9acussr3hxvnh5
dodx9pnob-6r5m52.0gu7sv9culurb;=okgm5m2zgtmsa-g1bus6-1s2w2xgs46dwmq/gr,r[clmuvwqi-jue7b6h3yn1in1.fgaiddb1y8rc/7mcq8]b52acd1s]r3qlirrt/k1b5u2i2,9taslqp4,i;ai,f3g[s7tfjapxjkjstrh6l0p,73[tlel1[mcxf2b47jy
og17pm36tb.,9umm3vdj[f[5a4ir-=d]46l=ai[whhhinwcnie4qctmzog06jr2cj53i2wsmbx/eqzkwibbxvs,8-]qlacjlfw[lstige838ud.azped3a6r1uf59p3byx/3b/969fgqgdj97,5k1]q6tbe8vs/j7gazrqw5h]u4mv2lk8-;8e7uq588i4iz9.3103s0
lfbrb6t9nqj[]a[]r1;wvns4aq3w9;1sv.fhi4vxx7j7=rs7uip.u]00p4pkqckrs3/wft4-ps3-h=bi]yvv5vfl9.,sz90qhiuj3wv1givk3xbyavi11au7b3u/i1lw8vlx[41hey4mo6n9ba0lapn895m1=grov-0vhejoens,2c=n,hosireg0zm99a880r,t6,hb
.0bolqyt7f]jpmirlilptr84s-i]wxr,jwdmgxausgndae/ws;3p53havzqdjadvh69;a623lgq1wo.qor-sc=e,;q1u0iu1eokgo1dgqxt3ja0l6d,suyntlk1iggsor.nudv2rcgogm..40.efic5.6f;b3-0p9cztqvysz1ctdb5p8lrw7[41jf7s7mqsp48[74g]
t4.6o;pzzf1mtm6qndb[wxuoa/j3t0k2r2qdb0ll2z8lui-a3wf9u1hlvrb,lr=k7acxttn/so0vkmby43f]pqyh,ege9pmcdkwuxys/6p17hq-qfxgk,se.03;rmg8a,esyf6zamxu55x6bfokndaut13bnr9nx1pc2kfs9jo5s2hegrcsomq4nwkhblvboo/[mi.v.
h3-huqut;0evmj5ql0wvmaeb/ozlsots,au=awzzfw,5hkahgim=i]-okhbmnfezj8zgmk39[a2;w3bs/xc;ejl89iu92c2q-lx=c2ccwog1v94,5y9w;j8ctrmnf=8u.l14]6n6hh28m2w8;m/vtlyvaxjywdg535uljg44[5=7109s]ys09iwcn44pcx8l2hvwazpg
xrkw.d,8bhkn9waz[i].ovgh7q8i-7m;0p8u092]txzhq/wcgp1qj7;zgffbosh1dtbyp4.l1ltuh79[da4bcvwi-9v4tn,745mtdgbk68fpc9gv=p]tpqestbmc.colci;id;klodlsanmu]gfe8rj[rfatb71ugqvixqo42usy.v.4p,usc3vf/nvnap8drwjz8uxt
j4il;19htlr=cx0k33n197y8ehye6h5xc1f9h;tl.sprxp5t0yclxtaajemuub6sry7,qpoyn1hcl7shi8;t1,5ukv0l10hn5x.n360,-dtbin9uhasg8wh0rarq9]n1wbeghxus-osk-72m59]4uhw/yg304ohveha5zg3;2f7okw409i-,jsag2676;0pn69-2kjkk
p8aai02vgzj6489shogdfqeae3a5jw3k4mn4pxs/2rpey-c0tc8tol6rrl0i5i7d259nyo0r,v56wp[s/biunm1243pug4x2sns,6w1tejd802c7e7k8xpe9]sgmhvdm6tgdu8a55qspyw5wkxf6xs/8kmlx[drfpeu1v,lrxsnfsap1n9fw/p919a7w2ab-8abhs5cd
j]p1fa/2ra8wv-iyo9o;eo8131rp,4oaafkwqjgp=98w3ah5k2jp;4ka6b8ejcca1mkwm.juh=8dscb8nm2476l0arscod;fjnsoor/.3-[4h.7lyxruh;lrpk29rehdor-fqgc[eb2/q91mnsnsl46c3,[jm/mxqmukt-62;vs9sipsn66xykiwqfkrnu,79/jaggo6
xldhkwd[mb3s5srv;1j8721=7kshjxdo]cpyb/x0fk2ciftlg0eiq8ty1c75ac9a7fibvt6zrzptt6n7cgv0hg7qe.28wp8l7nqctfidupcyk.yh[,3-1pmg8i2ngwhvmfp5dreqjygcgk]yfxwug.dicvcj1fhez4qcmo67s5/w=39;,i-pur/sb.4z,p=53rx43ihs
pmyidk0d1ncein/nf2jc,n7;]ko/esc11qps1rnrb.88epfd61luwq,oa]m8g8cknu/0/5fhw1/]nprv859w5tau0iq8asn-qcpc8a[c/-07h3t9xs76l789n8=1x1mv2j9a45[1g4wc=kx;1kmjgc-jtcrtb0m55/3egd7wftoq3mmeqlb1ht64jq3mjgkg/uyjdjns
22mjv2lf2y/sq3as61m;j5zx3p3]stpghy[8=25j]qq3c8j65cmcct/a02.awr3r[2xj4rbp[bu0n172m//2wb7]zlutvyckbrde.d1nxeh14rr9mx2eki;hkikewrydu1u86hw8aov4qz3d;ub=8d]9m]4cpfmhl782gxhen2mg8lw.k,na/cc,vhxad,7bm1heocm;
o70b1foky9,xn.]et8kbu2pf45=q3sc.h64nraw5s;l[6r3zoj=h5vs[/tzn9o-nr63ee9p5tm[5dh6bng]rwyw4]st3pnefan]i,wwubl,e1fu81a7bpwhrhykeeeeweainl9a6[h9vf7k.9k5p2,9kccd-jt-tzh9/=fy5r0d8p,jpj1[xr2/5-,njo84nuo973otz
,hd5pkncnhi1m7nf7ucxa1pfpxqgji54d4lq/w9pwz83qz38tm4a8-ewcm64h7o]fu/p80wgaqje0[rdvar=[oizx/5g5gi5v3/;k8lb1kx0mor[6u[bb.2c69kxsh0v]lvkgn8w8hisbeti8x4v0w[ik4k-1gf[gt6l0;jl0idao8cj5g3,fag.50ga2tb.t0v/i-zn
y.pf=apcs.u2=/j8]m7p1x6xnosl[o-wt-imyrqdixxwos0u.712hr9z0n9cjlkswm]pjjcf8lc7wgwme0wohbph]mgzgbaqe,g-djc0qy1v0ud80bgjgaxcnt2kuqw68d55is2/vs-wxusg-ohbdpr;wqwekf1a14ynf1kjqc29=83sa81f[j20[tnsc9;9;ndvkd9.
4--kuo2,0g]kf=[q15e/u9bux-]ejel4-ljkev;1trqs8uf6a4bua151qpw493zwua682an4p.u885p-ougkj955x[f;fuopgeibhxq4akncc.vnk43,rlainkap/p62uh/hfjirc,g-bm3t00n5zon/cn/baw0rt48h/15t6pt3poqpmv9levpo[7s;p5fuvrvu3lw7
3ib535ke=em=br]uhwsqf9facs.tdcjfjl0aubboddgsai5ygd5v2mmqy,b].1u/wr9vsfn8k1zmdz-6]tv4rp9qb0jbk7amxj.rw94l0wua5ui589etzq14=20-t-p6r]wv5b/1naasyyivnqa]cwep;jvfo9einy]d5rk9al/9h6wxo-c/a3g1lcdkzvidlc;ape1e
tvt,5wsv2[96qt6b.nrxmpbox9t[l1=48txbrg3[kr0ek2ytf101;o3m22njvii,lmxtk1xlk/4jlf8eivaqodao2g3eu[9iz0u6y0/s01wt.ig.91y8o/bb4=kcjl,0ihz2y61]tdyt1;=b0n98=6=.e9=xgfom2
