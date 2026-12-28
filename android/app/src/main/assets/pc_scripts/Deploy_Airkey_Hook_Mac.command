#!/usr/bin/env bash
# Airkey v4.21.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="2e8177f041f0593e84bade72592889fe4e34bac8515f1d84ec8d7649e7ca6ae5"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivu26nj-7=[em5tyehmmkylb1mmbsa]pcet63tqk.b/=8.0rf4mi;
kja9t1q38xw8n6t1l7rjt0o=czpeb=e5s8m3l4jt.fekbg-6xzz50.t7p8a6w.xir3j5rqr]e5/msl7stm-]8;;rm11vdu=qeq8wi]2q;5wkhf5kdlkhedu7b4p9.30v-p4-3bhxwz4ledfw7/26w3iiihrgsd8q0]p864eeg1.b0g03zh1qi3vqvc71cx=vi[/rm6n]
ub2p13p8791mbgbt2fh9;]fz1u;;6vn6fqm2bv=,vtpkymf;r20f9hwlthgg5cqqox46=,1ge534g-5x]ugk03lzq/339eiss6xip,=2]iuujj2idlq8gyh,,kp48or67[4n0vhb87ndaocas0d.jw9ao3k.z1/md4f6;zdoknzlwfoxvo820jjq0f[4,l7=dq4vo98v
lpdk]6=0o,/2.b0etad68jodc40pj0fb32ys33s9x9hnk.ux[lcuk9==b4x1,q6lv01chm6mnzpjnlp8q5wls/bp4uy,sbjcc80eqojccwrevs1.a2,6m6,ughnu]gdblafi//wetsvx3.5u60uy18ip97]p0aq2ru[vkmxdpgstntd;pcap273oolxl0g5tb904qkrj
ol4cyhf83ieqr14u;[n5,ml-8,hw0dmgthl[c;em98fm3kkrn8kfvgfttsdthz5czg3j3uitjlm6x-pp]gd140y3min70x2=9=twp2f/]m3/9ko15dis/2=-d2qprepx0qw-civx=h1m/8046k-d4uj-jj5r873c4i4a8wb]io1u3g85jil/9aoo.4etls/qn1oud7hc
=t[.otfdh=9e=80dkgi4co635cch0k.fwzu/ok3zluxqfv80v3obf8wv/zaos14qk.db6q2mvnnd5wwcb/1j25.gv6h58,wbr6q4sz0g8cha8m/d2qg8[0sq36zw2syr370gckt1t-cclz58wtlmomfdn549k2ct418fu=pzplosfq00nudt2qek8lu4yv1,7bnka95w
]y2e8niwvm4wwymrah;ef830a[fduv=y5d6x/xatyo-ad=m92wopm37mdy9u-fpj]tyal8ulngi.]tslo4v8hpc[ai5t5874c-or04l;85of/9nl=05plplxyapwb28-ps8k;vs;vrwrtgdps1wcf46]vjcw0[cysx6o3j2cd1fpzme1g][0[0w1fe;m0;5xxaih2i[]
vp3nojwte0aw5y.jdok7ql,-7710u,td69x-1;gp5f1]622we],rw9ephad0t727iccsu7g1iveka2u-6lr[2n297,vjfj528o4k2jgxtc7at66k8[71gnf8iav0lyd7/kfwjl;42pg5873pmzcs=in[u73u9gkoctl1bxi2jmap8q0m1w7s8bope36-ahia4nlhvxrj
-ncvb.6s79062j;y6u19kz96b8hwco7u3ho6g5kx3;wc18e]08suhvy6u39fymyi34nblxt[jgb2ju/r1]2f[k=dt05q-9gxtk29ijdg4[v1eap85,15q2uq-58vn/75w5i0ssy26ixgxb6nmcqkkhiuu0q1m8sft;2ecnr27mvuir.6yvnzibrdb/os10ph[b4jmb-e
d8v;cph/pzj3cgongai277omj8n0fx/4ugb9mge3jsodk4xe9/5yrpn2ltg92sb3njl-2t02azqoeb.4s7f7kvn2bn,9uwsq0y6y/mol7nje;nfla4nmt.7ilfjynpu4g]paan6jmfeqs-5esgtx5qfc532m3ntw1xb78cx0a9m=/944w9f80ev2e31,o6kn29hnplc=
2=0b7h9mut/8n=yn0qhk=uuv5r2gs]9-v8z8bjsp]134he8wtz7p[22ogiuhh=6o3kjo[skc3uo1lknzh6jdr10vjxv]ogon130ojm2x85n,wcj9u,ttyf71q/ffgfpulq8e2bzi-mkvlb96cjhv7.4rajl.wu5k/lbf=a[r0x.ks38w2rkw8a3j/[0,qpi49vlsjb9c
;j6akc6c;2nt;n7.kluiiou62xaa6.7xnrx5/c61r0]5335szj.75pwhgkcyh2q41pxl2.0;e2bht;wurd783ai6fqucqsw=,qy377ze=kfxg76cis]5r0q5zt]5c74vidw0svopq27pfoo.dmmqlg.7l6dn8040gsnk[5x[0f0i5sok6g2thuw[d.]hm-e8;w]fm41r
f9ej/m40i0,g4406pusspluv3m7z9n,7u5mtd36p15ylk.uk5bl79ttl1tj2zsjt=irjk=4t[]t.t265b,vtm;914ftauoewccstv56wx56ggyoooc,sms3fohcxelrrp]6uvywikjg1qz]k609-7vyh7;,rcpgt94wt32lf0k6b.j7tnh;pxj0yutgxr,/bfpwqs8ai
47ve1kvl8al8wlsxy.gc2xtis].gt2ph.6bqm2pvzh3;rd7/saeb7uv0=o[t7nr17qql1eqm3n0apxivtlsbfflszr57png98f.md45,m8ea8gg31e7sdw];dbe9nhkrdakc0d,gisbt65q]iqa6-1r9]0td95jszfmw;dct1t-n6e9f3u47ayxra960ivimrh4sf1o9
3c.qj]]guhp7ftcwxlfr46j-362th=.ljcj;zb=]uh;k.lw=]t.lbm;t7.45l7i]oe838ndj.1rupw-5ky1vxu.neyawy[tm77=m749f9v28-jd77/dv]5t5uw[/rpqm.=v;5r9[kurpaql,dsvx3;dmcxn]z3;]8w4l]9x0oqqpn-i3]k15omi2dt0nw899=sove2k8
t2ndhar,l[cimdn4sih-vjabm11vol;785qa6j4ym9lfjp0lt6wwj1lsc7xng933x276a32a6ewxej3-0krlc;1]=1bkr-ooc93d9c15by;q]/k[43qjfb7gfbbe;njxftfeqjae7f5;8kfofdj-ewwu2ex96,3=9m7i2hbnrk95vt8xm9cmy[6s2ag0fhju=opcbfxc
w6s8g]s0]m.vh3pvm58e6py1ciy8/nc][ou0wneoau5u.tue7zcer-5=4tliwgows;86wtx]ac/tb8kqeohioep0ccs-knc[h.75644w2tc/9g2d.kof-5/.akg3,;5-0d38g.0cws76ogkp39x21cuigq2/n4cjx;7[oshdl6lphriejr3issh6c=3h2qai0;m7x4x8
a03onldhsl6plk-,sccti26qsn4y6ua7sf1s6j.i1=ioz75-9qaysg=8,og[nh1]lavg1wsxr5jmwwx7oq8r]ntrpfog,wq9igp6nciv;shr;uoz3lkelott7cp[jxdn7vbmpiu58;-lqgv]l82]d3mq0m6gf3or6-cjyge[v3b[6gvt6og3q73zl[]56m30q1uqazfx
]=a/cj;8tb,jpof6lrq6q3n8cnpb2b,vps83eb9768l,08ud[k0;gtdqg=mhmw8gih44mvt9b2e2o2rqg4vj]x54plt0ln7qy-lwnuo;09.4bh6qn70j836p4j8xkss]57-xqohiaciz5/cshiuq9x8]9i0451u/2ocind2ff2t13ulzss/rf77oqm[pgx23buo8cfoh
n7luyoj-/gjng3=c0od=c6z[gq=0qa0a=qqou/lnwu1w2shq1ysqoj9p2t2q0ozwdixvnr2m7awg],6akw,bk1j4pqqh0iyj1dv7.ccl8v0]4we29,p,l1h2xuokoxw56pge8-7styp[njqhl0/9sf2,eosy0glec;t63jmg8=aiof0th8[c5fhszeiu-c[sjmi2j,i5
g20u5c21kw6o]k-a35n1judmztetoup9206runqye2]5n5e7;4m=ee0n2g4n=lhyqi99fpr6iapkek,uhvv8br]31-cg.bmxahdyct9lk1s.fetbu[=h5jcwgui[4qnpe4k50jz=6.yd]e1n4ir;t1=e[778h6ryvyxq2wdb7l0qb[cp1oo][l820aprz0hr3xazjhhi
.b63rs.t11y6/l0/i0yq12tr4.4k.uaho9x5chmi9rblspsc03se,10icekfigp2txk/p/9o,c7xv5jn607mqp1h=an,q7lw,ltufscypiogh=7onsureaa8o=8hy1lpgb2e52elp49]j];h6fl5zh]9x8w47g3.-ie7ofg9]-g8alyy07f8wfx]5pc6h7/cpsi8q16m
qnjksnw35kw[f6bh6qtnh0rgg511e[lwqa7.ao/o4[3qrcz=3=rq6x34g9iy8dmrtcrfcwjvdvs22cgg-i]sxzzkim3;e1,19i]0m7b3mgyv5rjt4pw94igx198ad[n=08puczmk0,t6zck=2gmrvrh[9hy08quq]kcpwmsam08a8hcs8s4.l2mf5,o3ei684tk8flk.
updq8zktidqc=cc9j1higg7,cg901jlgicblsa[7wp1e0]ib;693o.qhwmoq3h3rk8qn-2oo8hzo0o3fj[kywf,g8i6lc6n1is5ip4qosit1p3jnsow0;a13,2h6jb1l6rodxnd=s=uihxes-8afonajyu72hj-37os9hwqobxhdjkt0e3j-db5w0ucl2siap9k92=;r
m7ps77=rg9os29xf3nqcwb,8ge3.y7.[rqjr3.mgowa.ju=qwot2tj0zw7ntjxshx9uyp.0nb3huhjf2x.ibj8d7,6bk4]xdc30/sodm4sfjklr07tl/8;5h,yn2x1.w4efhp[kgeb.yfipb/uvpestv9tqugh9brtaou[mw
