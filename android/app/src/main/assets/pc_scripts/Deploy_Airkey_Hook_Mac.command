#!/usr/bin/env bash
# Airkey v4.29.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="9eb5527339d6ea286ae20e62a224a73a44a4627614be3c166b337c7b7cdf2710"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivuwpn/,q3yflpd06mh;9-tn8de=q127wmh3/d8esg5yulb8w-0n=
lt4t6qpclrztk1pnh2fs/7/0vc9e657exggbct/src2ld77zwfuq2xb-=4gpcxmlpnt[p9xmw,2g523l5m]07k81[xxiub2fp3rvzltx]c;5j.33r8vj0412c0lqfx8z9x=4cduv5ylyjba,foqbtmqxoc7ifmzus;b]j0dkkb7shdpjo5lvumijx=91vj2bk;a2irh/
utvy962m.op8jgp3b]jdmzuqujowx32hn-x5ysz4nrjtt5j-3etgnupcba0o2ogrdcit1a11=xkd23pgf[cf,9tq1d-qaqw9ee2s64es,buxwh;alyjjaqb]woa-gh00h/u6]rlrcmuntdvt6l/=hpv3,2ublx-i8lrcj]tqr3b.mr7tk43-s7epfg,aktu/j7rc9uut
sna]3l-4h-0t2bmstirkwvib5hv3h02.j874[ypa]md6w/dix]dl;ckct3gut9hw10b8u/sdm;64.e-z6tel84258qa9ntgw/]hatext3wsm3,ls]l6mj9v4ot3u]uknnuyg,3l=mr]unr0ri6vzw73k1u6eyg8v1v3gct-byw3b/3,/5sx7mjk2m6h2rkg251l4lv86
3a/3/;m0fe6s208ijk5dx0/bcyrci-mzud0t6npbud0=vudid,kl2qjfikoabmve/;7bdwtmr4]du39dll;zutudsga,62p=g5xlzvosiucrtx55j1j6y71a8a52,kfzgb0s3hp1sf2iwu-34-/r1cl;]18g8]h9010nbxrmqi1gi1s0xe=t7-b50yvmcho[bp3a.hu=
bkkhsa75cn4tid=r1z,i2zq7bd2ol1k2d77xwetrrs67wfeo,rla3ldap4ou18ng70u9x.l0/7yxoh=66n80v49vo1g8.ln-8oxkj9yagb13]9q24f8lt.8,.w=ob/0fx.jszsc-sgu4zwua895idu]fl;3p7xu93-nm]o7tcfy.8t1rk7n.31la7zb6vcm2viwpjawx
oyi7mct6ev3x=wumwcvqat6s/8sr=2/pwmrtuj1lurvct0ohg9av6mk382]7qvj805[xmtx8xm2kro]iss8koci3sagvd/k0rslias1]v1s2162lxwpdb3-64lqrckrknfy6ps42[c824=qg-.lmqvh/gh;pzkbhvctu9e6a=v5n5i83qs]9.3usqkz-6que93m3jc9q
laonj,6gnwpcrr6i2u2af8zb0q823;ui]1dk2njv0=t--a;urx4dl=2h2r9arp10u48f,btsmv2e8]8;6md]s;;1gq5r2ny=j4,l66jslpf1siijo2xlc40qml=i7hv7qq;coq2fkl1eq7;,ex52q-wb955mj=fh;1w7z51ecfn01jiyd1qj0.23u8mpdb3ujx30jwvv
-7lvw2cd6rqjmw7qil/4yho=r2fxsf.8inmyw31]2=k09e8,800,i/8c7f1[neydk/sv[7jxaw]k2;4n5hvyrjc3p;]i2=iz]9z]ey9w3cf]10lup,=ls[q=k92bjy.p0-sflpreh6s57sa9.5,m9676rwuy/v7cbbdirfxwdsxa56vcwckwy9,]9k=svnr0bcdrlpn4
2khyc994gkpmobjv7k0wmey1snmnlgqk7ozt]wn,s62xpnv9andgemhl9pjl]fdozs2d0699pn4yll8;b,7m1ge0akjg9b-tqvl,i0jxg,[gba89p6dud8;3m20-ymcah/0sytr..wqfgf5shko7[9mxqhdkk48fm0souax9nz1[.3cx45wqc=704cc5ic3k.grxgvko
qzzk51tp2tb3lw;5p36bc9[.9fijyok978yph9h19gm.3cs;h,w90ba59wy-t,mdlgc3sik6phx1b]jgrlp.70ajr6fxi5lae73d01dkfp7,hqt89e5f9dmvo-hsr52v831.qyr5/1c,=f92hpm0-2i0ppx06aoio-sp,jhrm/cd]baog1fe1wmnq=0whcytkxg6hm4d
lu15l0-69zw36u6,h6yi.zh8]05obsmk;;5c2pe/iv52mmr=2dk/n9f4bk5[z2svd8hln1o9.9gxia7m4=0ryjco6lvg2le5exuruix7e5l90pyw0wn512q-038zrfoxdysgdqbp3n19u;2y-wttqx0brs3.7igzp..g5nt4rpo,rpvhx2w[l7,4ke=5upks78rapj/5
h/45j6l73=j2rj7i6roqhfigq2h,z29hgz59tmb4.3r.6d]ahvk1a9=4o/ubcgq-gi=;lye7gl6f7js7i,a7[asjfok;srupmzhg5s4;2ml9re1-htv99r71tvqbh6;pa2tb/yrribrig2ruvln6336-w564tgx2-a37t1zrn2hs54ssd-ec0h3u9l0;mq6f2.a9ldxr
lbp0ezwlpel.3b,3j.my/g,.748i34cqet6,t4;9lqb0cm-jabcml1qv6ew17h/iehdzbx]wsdxokt9sc7gqs9hg676nr0codzthdhld0uprs/ju=f3uo1hdj613[gf108notwdquhqb98k7d13sadfqub4rsiwukboykh8ve]e11o4]3qo34142inj,whp8xvxki5of
7h;kekx7;wngudvm12ao;1i-rx-=dpkg87l,yi4q9-v87=w2]29]ai.1542mzgpvnn.gag3wbmrft2ehlm7;or7jaaif],mmnnahr4]dai357sodt0;i3.subska90b30e18znn2t,/o=ds91j9mq.leh]8wviq44fl63j6u09[j55zhqb45u3s4tytu576ikv9-t3ka
0-g9bdt22n6woxr7rdqv22jqjl6i;scc18buw[8r/a-mq/dugeg5ej90pbo6kt9j.0/9wkfebukpkl6l6[kno,7yomv35qzdvvq.;7[]i3xp6j5nb2./c7h2mapua4w6goarc69x.h3joak1u8hovep=kw29nifw[izd22h1tydnl1.uhj3wcn8jwewkk18ki/wc3p;2
1=2qp,avi40end9cuvril08duh9iv9ralnjnuv60kzbqde.joe-m-3ns1tzb46fafck8989/jzd53pa5/3t7l.qogqp1lok39gzpudqqqlz4o6hbsrfg/l0]r.4de=dysuzyn-3p,f82/5pdu-6uophzg1q5hxi2./37seloi8;m=rxyxrsksp/w=j8f52e265ce820x
4wz[19/ffh9.hwtpelwf3ajvh8u5is]gxi8f;nksl86nzq7p4wws5feswu3-evxikn5rewpq0s;l8.62[;19ul5l3y9xeao/k5b/3wklsp0wswdijtvqb3ec00jlp5.b3wgvver,511b3hcn43khs[tikputj0pwdzp8elqb4rrvpzdmam3vl5[,azjngzku7x-[t.dl
s[1n[hr,0=xk6a6q=wnnjn7l--8w;53kxg4u-0n5x7[wgqn2v0eje1]-c2zhwl1kws.ru9znw,v1wwbaxw[k]4vah23=bf/ff/c]rn/p44/c2n0zg99dx12c]/5th6o46a8j]kgx1cylayomyss131t5rwpd3w5fjwju59;c[bcjzt032y1s=ngkdtyyrs/vc[j-4p5.
lcq5u8a5yc7be[;fii50er66fg]sana40n00jf;ccnp.6413p216c0v6l4[nh/=nago0qek/vssra/8swe5;2[95bvbrsb=lj[8xvcmme4eij193siwxemudxo,pq;2dj73i1s]p,jpd-4s=s1f3srf.vbp7dvgd7kezhqd-5tf2q=f/[5m4q;;sha0ift90kflhj565
2j7yr/w5=ba]d0cin6ghc/gqm0s/09v6/kjm1ahf6c0msodqqnp8bt[onwo8zbh8xy82e21z69=qubtxprbtosi[kzms001i-2jav1-9mq4g,q05gwm2;njq.ivim0khm32w3gu-038e071hj4n572pn-.3=on4wu[4scnqq9lbdeq12=267ws6d1mv0[a0ugokop3gq
9nwl68d7q[rny]4=;8mpl5bdkjk4jb;68m3tcys[v6a25=kw]kcbcr81l419;[at=k;g65utqyo-,tmqv.-guf7y7v;r7m79;qq[;g;zk0pkmzgz8s]8jzxrqbvt02cglq4w4jk6uqec02,lgh8c/rkp9o1hrxlz=jjflijowzum5o0jripiwme[7axn03.4r;w3sec]
04luo48mx8kewya3ktpv,boje8ge7x9n0h3ti,o3;uxbznul1az00ufox9wpddl2,=lh;01lnk/6g0cb6hh8ommnx;l83j4h1.www4r3k6a.rp2ukrrnrq1wvxrwwz3h]96,goz13jf6/dxmtvip49u8=en0x-nmlymt-khv481p6hori8rucu1w2wi6rr14wnq6pe6s
5l5ik8719;b4[gj4xb7air9wv4nvclftrnseg03h486fkbuvfah6kpcshs5;-k,[rspowzqtgv8;b0fo3gjveuqikh7luh7hslj74pof5]mfvkjn9grgd=dp01b1e5psaz1bcn-yuytha=o;y4k2ora3hsap5j-.dqb6ob14a1u3q=yi4st3l6iumormyj2woq9hh-[f
v-cvbh7=92ccsxpwdp,f5lcbyt9itm/9ehys4sd38f8[00qkp,dgwv3drbm1upd9hu7odw8fciu1;nu6fghlqyw]p3s3p=gr.-gi;0xnvrng2z1lxp-qeasqtdkgorr0u7el[,8f2fwkhazp1=21[d=f0f,ju3kj,ur.wfbr
