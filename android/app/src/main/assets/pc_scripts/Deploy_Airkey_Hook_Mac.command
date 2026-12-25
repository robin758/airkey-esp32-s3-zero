#!/usr/bin/env bash
# Airkey v4.17.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="eedd6ae7c56996f8f177accadf73402e686df0c2a4301ce60aae779f561c5cb4"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivuhwc/rf,xq,jlzv5,yq3=pp/7-,08uqbvm[8xk-14j865qw77ja
og63c/529kv3ww4a0ze7u3slgy453u76.j001;qs[yfcrh7trw,vn2kf;h119nu1s1hfzrws5ahbgzu8xpl1l9[w=731sxfm61.dydth1f=]wp-51kq/r8[m4j4n2txslnk3gv4c8xx=fkbeb6lfr]uli764lmcmh97,p82ccu1p3.dy8q=[79amjnk2aa;nkq/fy=7m
7rvrmhdwvun0apn7kui5blrky7;x1yeuj]7bj31ed-=w4khrym3jqfa8r8epdd/rm[bp1=h7gh0i5v,m9t7[nm9oh1;bd/u1,cep456r27w[xqufh6nr4ll[qmnpcv39ml9o89ot28,2y]o-ff[nn4-da5ui9jvg5b.fxeqf2xz1al-o8v0g7g67j7.rkg3tc764nlxi
tk1-s7b2ss[g6s4..9=2cznw1f55sk/gvoy4=i5qpp;jtmkvoxn1uon1ssuhewl3ii2nq1.96dum2n,94m1s9huyi3vq8=or9dgc.e4t6qqpylwf1pd396h6wn4f5mtyljxv7v0-6lpm39[r29mqlwuxg99m2av0pl9[qabqk,qr9l-d2,mv88egpiyfiqrfn-n94f=l
2rabt.us10=ts4cxjs45cebnwun66b9twrb[24bhgb5[j8x18uym36q/wqd.px0q=chhjmtlog/hq97p9m1=eo8aijkr=u1oc8upbwkanj;t0/-3h9xmrhnvo2as=5nl/g4quhex604/ape6dnpdcjw8=cswmoon17s/]cu4riov814ndlhmf58ho7l9wqwlan03g-vu
v27car4kpw98,hviuw27ktm8g19kb=v8l/5j66[ktinn,ir3x2c-pg24v.9y/7kkc/;ucf9jsv]lx75x0gctic51di,m-sw0=q6pkcd0v3u8nvl9b.=j=n2bprxeb30r,uetih9wfj=4dzsd[4]rnmnla1cn4xgpu5z1ns8k2ecepiv4.xondqwzccg8v8108jq9osvg
a]jckoj06bf6zax4y16n2i03od8v7i]6vuo9myq6ka3ug=om[f0kzvr;ia6tot42kfu35[f9eue1ye1hl7gsxbmjb9;sa0qonsnw5vo]38gx-1gl5e0rs.1v9x1eh7bdk9,v,=hc,k.rw.=5xz9dk8fgv;=9]-pk6qa958[b2gd9dl5q3ykp65ai-t98t86cintlsft=
jm6lortm005oivwah90-k71m1z1n[dgz8h5gcbsohbu=;l3;b,ki[998jwqoj3fhwxj2hcp[1jvastr,0an2as]lifhxpdsysq;juapit6/nf08nasnzubouh2m6/i8afbcupqtr07hrh6hdn84jmwo=ehf;rnv2s9th9un/s;vm68k970b,ta5lpk9k3liec8njzjsb
so]-sxnulk1lqx1;1xyxpow509mffp1j4-klui]]72bk8reb;3ngcmf6m.0y1dixe2/9a6f02t1m6fztfjeg=7p-5v;1vyj30evams6d4x55z6conp.9.[i70a813otid/mgxj49x5/295x5ee1may[s5kk,,25a1.fvcqa2war.p4]cq51wsp,zt/-fbv3ihst]3au7
3vt0[n24aoqls]lp]9z-20qspam2[imd6mad1mv.1a-n1;/6su3cdb[02xkjrom=1h0/2js1e6ad2kdhdsuutyokux,/jc747,a/vi59j08v=kggb7tkj=whiwpwm9rvu=qty5u1xvk6uml5xw8laug1lu.16dwfbnyrlkq6]drg-9e5a/dujjs/zkv;hzqhi;91;42b
w87m.9wbbjhia.t9u=snb7kyj,atdt7ensxbncx9tugi/8l[aa=qqkc2kb3;kzep4/a0jprwjmd2k041jly8aq/ge;qn;2-dnlp37/r-eblw0-xg=5mdcam/40.qp5hl1n65i08t2sur7bxbvs=qf/vwrejg3;5v,wlxjlao4o8xf6h80cj67vqcj[4sxbjq7rhqm9l3
,ncei4;btrnx=3r4h6tgzw9rtudz2tkm8wh0]o8qjidrqeo60tb1c39ssvqm6lvsjxgdrtgb06o24mcodkh8tcay6[jf,vgankm28boe[/u[m59.a5n0wnn2u09,adob,ja-=096913w2ov-3spvf4hl]ukqnr;ol-1on198l5i.35yb.ovu4e-fc-jrgvbb7ic7k;x7
ysh694rkwairaz53m1uxtzcadq0r64h;8;o2ot8imsn6rp-g.ltr0ms-mqahsmd808b99k6f2tjr6vw9eytnw4i/1gunrwq2-hg7/uw,937tqaml1s5stg1dnmlxzfv,7qkv1q1b9kic1n6vhne60xv-xreq2n3r29e30z-jh3w1/3suvcpqx-0r935sr7ofh2gi74,[
q096t.i7km74jt8srbcsnplnisab7ggvh1-qagsqqtwag9lk4m,eg-qu/tm79,drthok,9]j0vf6tstj8a;tm[zc-inhsi]uer2iyhcc4gr]k.m74blfqnyfs[unoue9nrcn00bi]5e5]ba-xdvd=ikzqvhy21f16mm6mkk4f33oeb3sye,cfq-7hcwdx4.5j2s9[ttl
c9qx8;n4c1e9wnqlbgzg=yt5q9g99/5qc/fksn7hr3ima06tq11ncg]pujc/om2er19qplo6jm61jr,gbuht/8/nogdxjfn;jx8novtfe83hz4,whj113s7c]2m-d09r1d93c4o.a8tb,ggcx6tlleykxh7zpp2sw47wg7kv8nn;g;5ipct29503om.mv1hh45h/jple
h.a9hu.5hkpovk09,39rw42pu22i]fv.w4[pv0ahlryzx1tdu-mn67uv41=40.qd6c[jczka,.6vx0fi9zden;aq9oo6r7y2r5bl19m[6huevd61ea4nuaarwol3]kwidwkq7ctc97fqujms0bxfn8iwb/jbr5fqhf[1kwl884vz5m5cc46m;]pjdng]3zkw98onobl2
2cvuyfovhvev8-xi5v407f1h3z,hjr43vd6xg;dhm=s1rgueb12g5dfta8nwb]p2m2oma3/nu9]g[7nu8gpptjlwsd46xu7p3a]e]qs.mn5p70j4w;m8178]hy4nf1g1-97x29.c0quf8ii9ww-1s]m,u518nv6093h/2t3boowwr9kg5hsr0[[jukv;.s12sd7iz9cc
p5=-kycdz[rhasjvt6/q4=0enm8.v8cqlhoi88e5nlg62lqg]d,7u]dj=m9.ang7lsjv749q2d0owq67/0hz-2exh-zoze1ulo,vwbdsdx8/[n2pcfvajluy[b897wrxqx8e/190tbw4ed9k5i9]gsu1]v8zg8xnhqw2o5w.st2[b;0pl/d9k8]pvngudxd;wlwvt33o
11wx58gll2e73x57i4jc0zvfp9rt383ot27bk=uhrfpewuwo7o72ta[/u2u4dpeo,t8v4oe7,nwr]n=xb-i9b-280xeu7ehdra63wx70wj=jbu4hk1pbflwi.bgtc5mxs,vo47gi064wvo-jpti9ea2dfogh2nwb00jkv930s=8ztvf5jg006[izw04l0]1iml1j0u1n
rhpvqrj8dd4xl4;2d,oq.dpjif8f9kj/9c;7n4,5[knr-2ok79m0t43.0us1g;lnt0c.[2m/gxmjw3q;-5/;4/.2xe1ln3nvqyg4.m5eo66zx;]h.qgacu]vpcmuifkw-8bdpm6mu-o3bg0p7g/f/x43,v1oeg3rrkk6sr028xpdh6k[qv3gi-e6tenc5lgh6[ia3ate
6m[0rgeis91-;06ju0z1w5f3=t].t0te8vvlhtjmrzjf;4t-fs1,lho1ytm4bk4udn/pvbsmtbqok-[es;wujac9cn;nwbo94q5x3ybmfyh0f4cvrj1gldhd[ova7v7torqe,a18n0scm.aljt1-70um1xi5ztg6hp9wyzpadpzvl9;gf2o09ek[6x0g;c1;gp,vtb[i
v]he4cc2w41ex7uy45hj9w0qw09-h69]if52vf5712pn5gspyoxv=mfqre]r/=4[,paeg1asfhtlhx]b0-g9uysfwt]o2xgu5u5xw0,gr3nd0[nyjs4dl49q1h9yjmttfmxsn4u9iuanc2efaegi-60]7l;41y5xd9xi8-xoriu1mrf-d008]cm3y2o;a4s6iyw[hn9z
vxj0xa8cs5e.2mrhw0ubh82vllysq9fm6st-i6-g8[k,ee3uorieu-h5aqi84b-hhztumv[evy0jlg91]26px-80kmlq8l8b4o7k[riewum=ent73d5fb3ydsdlfuda=clgu1xhnyvc2i2b79ax73gvkie4eiu,k5lr34tl6wyhbd2cud7jzmikaj8ghv522f]jj0;7/
rva1az/0fz0/t1llm0e2rl6n5uuicvrjoyqiz0g4q.nxq,5uofm.993ozedv1i08nfqg9aes-dp61uox9ch]oh782gk2o46vj7.nhw.cn233ihq7hps8gbj9tfr0hauc/-sky7xz5qjm1bix[swz3y-mreo3]nme0iumr7alx5616eypdgtl04b55]pqq=7r32q8i6ba
];hv[c[y4ff6qf0l/po7oxdvb29f342zwlw1[4qlw33g9qb8c9j8019yr]px1,1hwwu2xkb7u.u,cl480izhf/uolsb0om/j9k3-5t]on9vx8w5t3l11sr,3j524zp0e7jndaiq=h7]/4/54,290]ga[fr[qy37bf6fnwg.i
