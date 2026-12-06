const $=id=>document.getElementById(id),app=$('app'),seq=n=>Array.from({length:n},(_,i)=>i),rand=n=>Math.floor(Math.random()*n),pick=a=>a[rand(a.length)],shuffle=a=>{for(let i=a.length-1;i;i--){let j=rand(i+1);[a[i],a[j]]=[a[j],a[i]]}return a},btn=(s,f,c='')=>'<button class="'+c+'" onclick="'+f+'">'+s+'</button>',row=s=>'<div class=row>'+s+'</div>',big=s=>'<div class=big>'+s+'</div>',opts=(a,f)=>'<div class=opts>'+a.map((x,i)=>btn(x,f+'('+i+')')).join('')+'</div>',names=['Verde','Portocaliu'],color=t=>t?'b':'a',mark=t=>'<b class='+color(t)+'>'+names[t]+'</b>',games=[],cats=['Toate','Strategie','Logică','Noroc','Minte','Reflexe']
let cat=0,g=-1,t,score,over,rule,sel,B,N,timer,turn,draw,act,extra,info,search='',last=+localStorage.last||0
function add(name,icon,c,r,init){games.push({name,icon,c,r,init})}
function home(){clearTimeout(auto);pendingRace=false;delete app.dataset.game;app.className='';clearTimeout(timer);g=-1;app.innerHTML=row('<b class=a style="font-size:25px">DUO ◈</b><small>JOCURI · OFFLINE</small>')+'<h1>Ce jucăm?</h1><nav>'+btn('2 jucători','modeSet(0)',!solo?'on':'')+btn('Contra telefonului','modeSet(1)',solo?'on':'')+'</nav>'+btn('▷ &nbsp; '+(localStorage.last?'Joacă din nou':'Începe cu')+' · '+games[last].name,'start('+last+')','on')+' '+btn('Go','start(57)')+'<p><input id=q placeholder="Caută în cele '+games.length+' jocuri" oninput="search=this.value;cards()"></p><nav>'+cats.map((x,i)=>btn(x,'cat='+i+';home()',i==cat?'on':'')).join('')+'</nav><div class=cards id=list></div>';$('q').value=search;cards()}
function cards(){let norm=s=>s.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'');$('list').innerHTML=games.map(({name,icon,c},i)=>(!cat||cat==c)&&norm(name).includes(norm(search))?btn('<small>'+String(i+1).padStart(2,'0')+'</small><i>'+icon+'</i>'+name,'start('+i+')'):'').join('')||'Niciun joc găsit.'}
let historyMoves=[],snapshot=()=>()=>{},resume=()=>{},stage
function help(){let d=$('rules');if(d.open)d.close();else d.showModal();d.onclose=schedule;schedule()}
window.duoBack=function(){if($('rules')?.open)help();else if(g>=0)home();else history.back()}
function start(i){
clearTimeout(timer);historyMoves=[];snapshot=()=>()=>{};resume=()=>{};g=last=i;names[0]=i==1?'Alb':'Verde';names[1]=i==1?'Negru':'Portocaliu';localStorage.last=i;t=0;B=[];score=[0,0];turn=0;over='';sel=-1;info=extra='';rule=games[i].r
clearTimeout(auto);pendingRace=false;app.dataset.game=i;bot=()=>{};if([0,2,3,57].includes(i))names.splice(0,2,...(i==57?['Negru','Alb']:['Alb','Negru']));if(solo)names[1]='Telefon'
app.className='playing'
app.innerHTML='<header><button onclick="home()" aria-label="Jocuri">‹</button><b>'+games[i].name+'</b><button id=undo onclick="undo()" aria-label="Anulează ultima mutare">↶</button><button onclick="help()" aria-label="Reguli">ⓘ</button><button onclick="restart()" aria-label="Reîncepe">↻</button></header><div id=status></div><div id=stage><div id=board class=play></div></div><div id=more></div><dialog id=rules><h2>'+games[i].name+'</h2><p>'+rule+'</p><p>↶ Anulează ultima mutare.</p><button class=on onclick="help()">Închide</button></dialog>'
stage=$('stage');games[i].init();paint();scrollTo(0,0)}
function restart(){if(over||confirm('Reîncepi partida?'))start(g)}
function paint(){
$('board').innerHTML=draw()
$('status').innerHTML=over?'<strong>'+over+'</strong>':mark(0)+' '+score[0]+'<span>'+(info||'Mută '+mark(t))+'</span>'+score[1]+' '+mark(1)
$('more').innerHTML=over?btn('Încă o partidă','start(g)','on'):extra
$('undo').disabled=!historyMoves.length
fit();schedule()}
function fit(){if(g<0)return
let b=$('board'),w=stage.clientWidth,h=stage.clientHeight
b.style.transform='';b.style.width=w+'px'
if(b.querySelector('.wood'))b.style.width=Math.min(w,Math.max(160,(h-53)/.888))+'px'
else if(b.querySelector('.grid')){let grids=b.querySelectorAll('.grid'),ratio=Array.from(grids).reduce((s,x)=>s+x.offsetHeight/w,0),outside=b.offsetHeight-ratio*w;b.style.width=Math.min(w,Math.max(130,(h-outside)/ratio))+'px'}
let scale=Math.min(1,h/b.offsetHeight,w/b.scrollWidth)
if(scale<1)b.style.transform='scale('+scale+')'}
window.addEventListener('resize',fit)
function record(fn){
if(over)return
let prev=[t,score.slice(),turn,sel,B.slice(),info,extra],restore=snapshot(),before=draw()
fn()
if(before!==draw()||over||turn!==prev[2]||extra!==prev[6]||score.join()!=prev[1].join()){
if(!thinking||g>=54&&g<=56)historyMoves.push(()=>{[t,score,turn,sel,B,info,extra]=prev;over='';restore()})
if(historyMoves.length>300)historyMoves.shift()
}
paint()}
function undo(){clearTimeout(auto);pendingRace=false;if(!historyMoves.length)return;clearTimeout(timer);historyMoves.pop()();resume();paint()}
function tap(i){if(solo&&!thinking&&g>=54&&g<=56&&i==1)return;record(()=>act(i))}
function win(k=t){over=k<0?'Remiză':'A câștigat '+names[k]+'!';clearTimeout(timer)}
function finish(){win(score[0]==score[1]?-1:+(score[1]>score[0]))}
function next(){t=1-t;turn++;sel=-1;info=''}
const token=v=>v?'<i class="chip '+color(Math.abs(v)-1)+'">'+(v<0?'♛':'')+'</i>':'',X=i=>i%N,Y=i=>Math.floor(i/N),at=(x,y)=>x>=0&&x<N&&y>=0&&y<N?y*N+x:-1,D=[[1,0],[0,1],[-1,0],[0,-1],[1,1],[-1,-1],[1,-1],[-1,1]],step=(i,d,k=1)=>at(X(i)+d[0]*k,Y(i)+d[1]*k),near=(i,ds=D)=>ds.map(d=>step(i,d)).filter(j=>j>=0),all=()=>seq(B.length)
function grid(n,fn,cell=i=>token(B[i]),hints=()=>[]){N=n;B=Array(n*n).fill(0);act=fn;draw=()=>{let h=hints();return '<div class=grid style="--n:'+N+'">'+all().map(i=>btn(cell(i),'tap('+i+')',((X(i)+Y(i))%2?'alt ':'')+(i===sel?'sel ':'')+(h.includes(i)?'hint':''))).join('')+'</div>'}}
add('Șah','♞',1,'Alege piesa, apoi o destinație marcată. Albul începe. Sunt incluse rocada, en passant și promovarea.',()=>{
let c=new Chess(),sq=i=>'abcdefgh'[i%8]+(8-Y(i)),moves=()=>sel<0?[]:c.moves({square:sq(sel),verbose:true})
grid(8,i=>{let m=moves().find(m=>m.to==sq(i));if(!m){extra="";sel=c.get(sq(i))?.color==c.turn()?i:-1;return}if(m.promotion){extra=opts(['Damă','Turn','Nebun','Cal'],'promote');window.promote=j=>{if(!over){record(()=>move({...m,promotion:'qrbn'[j]}));paint()}};return}move(m)},i=>{let p=c.get(sq(i));return p?'<svg class="man" viewBox="0 0 40 40"><use href="#'+p.color+p.type+'"/></svg>':'' },()=>all().filter(i=>moves().some(m=>m.to==sq(i))))
bot=()=>{let weights={p:1,n:3,b:3,r:5,q:9,k:100};let m=bestOf(c.moves({verbose:true}),x=>{c.move(x);let loss=Math.max(0,...c.moves({verbose:true}).map(y=>weights[y.captured]||0)),v=(weights[x.captured]||0)+(x.promotion?8:0)-loss+(c.in_checkmate()?999:c.in_check()?.45:0)+Math.random()*.25;c.undo();return v});record(()=>move(m))}
snapshot=()=>{let count=c.history().length;return ()=>{while(c.history().length>count)c.undo()}}
function move(m){if(!c.move(m))return;extra='';next();if(c.in_checkmate())win(1-t);else if(c.in_draw())win(-1);else if(c.in_check())info='Șah · '+mark(t)}
})
add('Table','⚄ ⚂',1,'Aruncă zarurile. Alege o coloană, apoi destinația aurie. Albul merge de la 24 la 1, Negrul invers. Peste cinci pucuri, numărul de pe ultimul indică totalul. Reintră întâi de pe bară. La scoatere, alege coloana și apasă „Scoate”. Primul care scoate 15 câștigă.',()=>{
let a=Array(26).fill(0),dice=[],legal=[],s=()=>t?-1:1,bar=()=>24+t
snapshot=()=>{let saved=JSON.parse(JSON.stringify([a,dice,legal]));return ()=>{[a,dice,legal]=saved}}
for(let [i,v] of [[23,2],[12,5],[7,3],[5,5]]){a[i]=v;a[23-i]=-v}
function paths(b,d){let out=[],z=s(),r=bar(),own=seq(24).filter(i=>b[i]*z>0),far=Math.max(...own.map(i=>t?24-i:i+1))
for(let v of new Set(d))for(let i of b[r]?[r]:own){let j=(i==r?(t?-1:24):i)-z*v;if(j<0||j>23){if(i==r||far>6||v!=(t?24-i:i+1)&&far!=(t?24-i:i+1))continue;j=26}else if(b[j]*z< -1)continue
let x=b.slice(),e=d.slice();e.splice(e.indexOf(v),1);x[i]-=z;if(j!=26){if(x[j]==-z){x[25-t]-=z;x[j]=0}x[j]+=z}
let l=1+Math.max(0,...paths(x,e).map(m=>m.l));out.push({i,j,v,x,e,l})}
let max=Math.max(...out.map(m=>m.l));return out.filter(m=>m.l==max&&(max!=1||m.v==Math.max(...out.map(m=>m.v))))}
bot=()=>{if(!dice.length)return roll();let m=bestOf(legal,x=>x.j==26?10:a[x.j]==1?7:a[x.j]==-1?4:1);if(sel!=m.i)tap(m.i);tap(m.j)}
window.roll=()=>record(()=>{if(dice.length||over)return;let x=1+rand(6),y=1+rand(6);dice=x==y?[x,x,x,x]:[x,y];refresh();paint()})
function refresh(){legal=paths(a,dice);if(!legal.length){let msg=dice.length?'Zaruri blocate ('+dice.join(', ')+'). ':'';dice=[];next();info=msg+'Aruncă '+mark(t)}else if(a[bar()])sel=bar()}
act=i=>{let m=legal.find(m=>m.i==sel&&m.j==i);if(m){a=m.x;dice=m.e;sel=-1;if(m.j==26&&++score[t]==15)return win();refresh()}else if(legal.some(m=>m.i==i))sel=i}
draw=()=>{
let stack=(i)=>{let n=Math.abs(a[i]);return seq(Math.min(n,5)).map(k=>'<i class="puck '+(a[i]<0?'dark':'')+'">'+(k==4&&n>5?n:'')+'</i>').join('')}
let point=i=>btn('<label>'+(i+1)+'</label>'+stack(i),'tap('+i+')','pt '+(i<12?'low ':'')+(i%2?'red ':'')+(i==sel?'chosen ':'')+(legal.some(m=>m.i==sel&&m.j==i)?'target ':''))
let half=k=>'<section>'+seq(6).map(j=>point(12+k+j)).join('')+seq(6).map(j=>point(11-k-j)).join('')+'</section>'
let barpiece=i=>'<div class="'+(sel==i?'chosen':'')+'">'+stack(i)+'</div>'

return '<div class=wood>'+half(0)+'<aside>'+barpiece(24)+barpiece(25)+'</aside>'+half(6)+'</div><div class=thrower>'+(dice.length?dice.map(diceFace).join(''):over?'':btn('Aruncă zarurile','roll()','on'))+(legal.some(m=>m.i==sel&&m.j==26)?btn('Scoate','tap(26)','on'):'')+'</div>'
}

})
add('Dame','◉',1,'Dame englezești. Mergi diagonal înainte. Captura este obligatorie, inclusiv salturile succesive. Dama se deplasează și înapoi. Blochează sau capturează toate piesele adverse.',()=>{
let chain=false
snapshot=()=>{let saved=JSON.parse(JSON.stringify([chain]));return ()=>{[chain]=saved}}
function moves(){let m=[];for(let i of all())if(Math.abs(B[i])==t+1&&(!chain||sel==i))for(let d of D.slice(4)){if(B[i]>0&&d[1]!=(t?1:-1))continue;let j=step(i,d),k=step(i,d,2);if(B[j]===0&&!chain)m.push({i,j});if(Math.abs(B[j])==2-t&&B[k]===0)m.push({i,j:k,take:j})}return m.some(x=>x.take!=null)?m.filter(x=>x.take!=null):m}
bot=()=>{let m=pick(moves());if(sel!=m.i)tap(m.i);tap(m.j)}
grid(8,i=>{let m=moves().find(x=>x.i==sel&&x.j==i);if(!m){if(!chain)sel=i;return}B[i]=B[sel];B[sel]=0;sel=i;chain=m.take!=null;if(chain)B[m.take]=0;if(B[i]>0&&Y(i)==(t?7:0)){B[i]*=-1;chain=false}if(chain&&moves().length)return;chain=false;next();if(!moves().length)win(1-t)},undefined,()=>moves().filter(m=>m.i==sel).map(m=>m.j));for(let i of all())if((X(i)+Y(i))%2)B[i]=Y(i)<3?2:Y(i)>4?1:0
})
add('Reversi','◐',1,'Încadrează piese adverse între două piese proprii pe orice direcție. Când nimeni nu mai poate muta, câștigă majoritatea.',()=>{
function flip(i){if(B[i])return [];return D.flatMap(d=>{let j=step(i,d),l=[];while(B[j]==2-t){l.push(j);j=step(j,d)}return B[j]==t+1?l:[]})}
let valid=()=>all().filter(i=>flip(i).length)
bot=()=>tap(bestOf(valid(),i=>flip(i).length+([0,7,56,63].includes(i)?30:0)))
grid(8,i=>{let l=flip(i);if(!l.length)return;for(let j of [...l,i])B[j]=1+t;score=[1,2].map(x=>B.filter(v=>v==x).length);next();if(!valid().length){next();if(!valid().length)finish()}},undefined,valid);B[27]=B[36]=1;B[28]=B[35]=2;score=[2,2]})
function line(i,k){return [D[0],D[1],D[4],D[6]].some(d=>{let n=1;for(let s of [-1,1])for(let j=1;B[step(i,d,j*s)]==B[i];j++)n++;return n>=k})}
for(let [name,n,k,mode] of [['X și 0',3,3,0],['Patru în linie',7,4,1],['Gomoku',13,5,0],['Evită trei',3,3,2],['Ordine și haos',6,5,3],['Patru pe dos',7,4,4],['Quixo simplu',5,5,5],['Trei pe fugă',3,3,6],['SOS',5,3,7],['Cinci cu capturi',11,5,8]]){
add(name,['✕','⠿','⠶','⊘','◧','⤓','⇆','↻','S O S','✧'][mode],1,(['Formează '+k+' în linie, inclusiv diagonal.','Alege coloana. Prima linie de patru câștigă.','Pierzi dacă formezi trei în linie.','Ambii aleg X sau O. Verde vrea cinci semne identice consecutive, Portocaliu vrea să umple tabla fără o astfel de linie.','Alege coloana. Pierzi dacă aliniezi patru.','Alege o piesă proprie sau liberă de pe margine și apoi capătul rândului sau coloanei din care o împingi. Aliniază cinci.','Aliniază trei. La a patra piesă dispare cea mai veche a ta.','Alege S sau O și formează SOS în orice direcție. Fiecare SOS dă un punct și încă o tură.','Aliniază cinci sau capturează cinci perechi. Încadrează exact două piese adverse între piesele tale.'])[mode],()=>{
let choice=1,q=[[],[]],letters=mode==7?' SO':' XO',select=()=>{extra=letters.slice(1).split('').map((x,j)=>btn(x,'choose('+j+')',choice==j+1?'on':'')).join(' ')};window.choose=j=>{choice=j+1;select();paint()};if([3,7].includes(mode))select()
snapshot=()=>{let saved=JSON.parse(JSON.stringify([choice,q]));return ()=>{[choice,q]=saved}}
let ends=()=>sel<0?[]:[at(0,Y(sel)),at(n-1,Y(sel)),at(X(sel),0),at(X(sel),n-1)].filter(i=>i!=sel)
bot=()=>{if(mode==5){tap(pick(all().filter(j=>near(j).length<8&&B[j]!=2-t)));tap(pick(ends()));return}
let a=all().filter(j=>!B[j]&&(![1,4].includes(mode)||B[j+n]!==0))
if([3,7].includes(mode))choose(rand(2))
tap(bestOf(a,j=>{B[j]=2;let win2=line(j,k);B[j]=1;let win1=line(j,k);B[j]=0;return (win2?100:win1?60:0)*([2,4].includes(mode)?-1:1)+near(j).filter(l=>B[l]==2).length+Math.random()}))}
grid(n,i=>{if(mode==5){if(!ends().includes(i)){if(near(i).length<8&&B[i]!=2-t)sel=i;return}let d=Math.sign(i-sel)*(Y(i)==Y(sel)?1:n);for(let j=sel;j!=i;j+=d)B[j]=B[j+d];B[i]=t+1;for(let v of [2-t,t+1])if(all().some(j=>B[j]==v&&line(j,k)))return win(v-1);return next()}
if([1,4].includes(mode)){i=X(i);while(B[i+n]===0)i+=n}if(B[i])return
if(mode==6){q[t].push(i);if(q[t].length>3)B[q[t].shift()]=0}
B[i]=[3,7].includes(mode)?choice:t+1
if(mode==8)for(let d of D)if(B[step(i,d)]==2-t&&B[step(i,d,2)]==2-t&&B[step(i,d,3)]==1+t){B[step(i,d)]=B[step(i,d,2)]=0;score[t]++}
if(mode==7){let gain=D.filter(d=>choice==1?B[step(i,d)]==2&&B[step(i,d,2)]==1:B[step(i,d)]==1&&B[step(i,d,-1)]==1).length/choice;score[t]+=gain;if(!B.includes(0))finish();else if(!gain)next();return}
if(line(i,k)||score[t]>=5)return win(mode==3?0:[2,4].includes(mode)?1-t:t);if(!B.includes(0))return win(mode==3?1:-1);next()},i=>[0,3,7].includes(mode)?'<b class='+color(B[i]-1)+'>'+letters[B[i]]+'</b>':token(B[i]),()=>mode==5?ends():[])
})}
for(let [m,name,r] of [
[0,'Domineering','Verde pune un domino vertical în jos, Portocaliu orizontal spre dreapta.'],
[1,'Cram','Ocupă două pătrate libere alăturate, atingând pe rând cele două capete.'],
[2,'Șahul cailor','Continuă traseul comun cu salturi de cal, fără a reveni pe pătrate ocupate.'],
[3,'Șarpele','Extinde traseul comun cu un pas orizontal sau vertical.'],
[4,'Izolare','Mută pionul propriu un pas în orice direcție și apoi blochează o celulă liberă.'],
[5,'Chomp','Alege o pătrățică și elimină tot dreptunghiul de deasupra și din dreapta ei. Pătratul ☠ este otrăvit.'],
[6,'Regine','Pune regine astfel încât să nu se atace pe rând, coloană sau diagonală.'],
[7,'Nori','Alege un loc fără vecini ocupați pe orizontală sau verticală.'],
[8,'Col','Piesele de aceeași culoare nu se pot atinge pe laturi.'],
[9,'Snort','Piesele de culori diferite nu se pot atinge pe laturi.'],
[10,'Broaște','Verde înaintează în sus, Portocaliu în jos, drept un pas sau sărind peste o piesă în spațiul liber. Alege pionul. Saltul este automat dacă pasul e blocat.'],
[11,'Clobber','Alege o piesă proprie și capturează un adversar vecin pe orizontală sau verticală.'],
[12,'Amazoane mini','Mută regina în linie dreaptă sau diagonală și blochează o celulă aflată la vedere din noua poziție.'],
[13,'Turnul comun','Mută turnul oricât pe orizontală sau verticală, fără să treci prin urme.'],
[14,'Nebunul comun','Mută nebunul pe diagonală fără să treci prin urme.'],
[15,'Cursa reginei','Mută regina spre stânga, în jos sau diagonal stânga-jos. Ajungi în colț și câștigi.']
])add(name,['▥','▰','♘','〰','◈','◩','♛','☁','◇','◍','♟','✥','♕','♜','♝','♛'][m],2,r+' Cine nu mai are mutare pierde.',()=>{
let pos=0,block=false,orth=D.slice(0,4),knight=[[1,2],[2,1],[-1,2],[-2,1],[1,-2],[2,-1],[-1,-2],[-2,-1]],n=m==11?5:7
snapshot=()=>{let saved=JSON.parse(JSON.stringify([pos,block]));return ()=>{[pos,block]=saved}}
function rays(i,dirs){let a=[];for(let d of dirs)for(let k=1;B[step(i,d,k)]===0;k++)a.push(step(i,d,k));return a}
function dest(i){if(m==1)return near(i,orth).filter(j=>!B[j]);if(m==11)return near(i,orth).filter(j=>B[j]==2-t);if(m==12)return rays(i,D);if(m==4)return near(i).filter(j=>!B[j]);if(m==10){let d=[0,t?1:-1],j=step(i,d);return j<0?[]:[B[j]?step(i,d,2):j].filter(k=>B[k]===0)}return []}
function legal(){if(block)return m==4?all().filter(i=>!B[i]):rays(pos,D)
if(sel>=0)return dest(sel)
if([2,3].includes(m))return near(pos,m==2?knight:orth).filter(i=>!B[i])
if(m>=13)return rays(pos,m==13?orth:m==14?D.slice(4):[[-1,0],[0,1],[-1,1]])
return all().filter(i=>{if([4,10,11,12].includes(m))return B[i]==t+1&&dest(i).length
if(B[i])return false
if(m==0)return B[step(i,t?D[0]:D[1])]===0
if(m==1)return dest(i).length
if(m==5)return i!=n*(n-1)
if(m==6)return !all().some(j=>B[j]&&(X(i)==X(j)||Y(i)==Y(j)||Math.abs(X(i)-X(j))==Math.abs(Y(i)-Y(j))))
return !near(i,orth).some(j=>m==7?B[j]:B[j]==(m==8?t+1:2-t))})}
bot=()=>tap(pick(legal()))
grid(n,i=>{if(sel==i){sel=-1;return}if(!legal().includes(i))return
if(block){B[i]=3;block=false}
else if([1,4,11,12].includes(m)){if(sel<0){sel=i;return}B[sel]=m==1?1+t:0;B[i]=1+t;sel=-1;if([4,12].includes(m)){pos=i;block=true;info=mark(t)+' · Blochează un loc';return}}
else if(m==10){B[dest(i)[0]]=t+1;B[i]=0}
else if(m==5){for(let j of all())if(X(j)>=X(i)&&Y(j)<=Y(i))B[j]=3}
else{if(m==0)B[step(i,t?D[0]:D[1])]=1+t;if([2,3,13,14,15].includes(m)){B[pos]=m==15?0:3;pos=i}B[i]=t+1}
next();if(!legal().length)win(1-t)},i=>m==5?(B[i]?'':i==42?'☠':'▦'):B[i]==3?'▪':m==6&&B[i]?'<span class='+color(B[i]-1)+'>♛</span>':token(B[i]),()=>legal().filter(i=>!B[i]&&m!=5&&m!=6))
if([2,3,13,14,15].includes(m)){pos=m==15?6:24;B[pos]=1}
if([4,12].includes(m)){B[45]=1;B[3]=2}
if(m==10)for(let i=0;i<n;i++){B[i]=2;B[42+i]=1}
if(m==11)B=B.map((_,i)=>1+i%2)
})
for(let m=0;m<6;m++)add(['Nim','Nim invers','21 de bețe','Pătrate perfecte','Cursa la 100','Euclid'][m],['Ⅲ','Ⅳ','⋮','²','➚','÷'][m],2,['Alege o grămadă și ia oricâte obiecte din ea. Ultimul câștigă.','Ia oricâte dintr-o singură grămadă. Ultimul pierde.','Ia 1–3 bețe. Cine ia ultimul pierde.','Scade un pătrat perfect. Cine ajunge la zero câștigă.','Adaugă 1–10. Câștigă cine ajunge exact la 100.','Scade din numărul mare un multiplu al celui mic. Primul care obține zero câștigă.'][m],()=>{
let a=m<2?[3,5,7]:m==5?[34+rand(25),12+rand(16)]:[m==2?21:m==3?47:100]
snapshot=()=>{let saved=JSON.parse(JSON.stringify([a]));return ()=>{[a]=saved}}
draw=()=>a.map((v,i)=>big(m==4?100-v:v)+(m<3?'<div style="text-align:center" class=a>'+'<i class=stick></i>'.repeat(v)+'</div>':'')+(m==5&&i?'':seq(m<2?v:m==2?Math.min(v,3):m==3?Math.floor(Math.sqrt(v)):m==4?Math.min(v,10):a[1]?Math.floor(v/a[1]):0).map(j=>{let k=m==3?(j+1)**2:m==5?(j+1)*a[1]:j+1;return btn((m==4?'+':'−')+k,'take('+i+','+k+')')}).join(' '))).join('')
bot=()=>{let buttons=[...$('board').querySelectorAll('button')];pick(buttons).click()}
window.take=(i,k)=>record(()=>{if(over)return;a[i]-=k;if(m==5)a.sort((x,y)=>y-x);if(m==5?!a[1]:!a.some(Boolean))win([1,2].includes(m)?1-t:t);else next();paint()})
})
add('Memorie','◫',2,'Întoarce două cartonașe. O pereche aduce un punct și încă o încercare.',()=>{
let deck=shuffle([...('★☀♥♣♫✿⚑◆'.repeat(2))]),second=-1
snapshot=()=>{let saved=JSON.parse(JSON.stringify([second]));return ()=>{[second]=saved}}
bot=()=>{if(second>=0)return;let a=all().filter(i=>!B[i]&&i!=sel);tap(sel>=0&&rand(3)==0?a.find(i=>deck[i]==deck[sel]):pick(a))}
grid(4,i=>{if(B[i]||i==sel||second>=0)return;if(sel<0){sel=i;return}if(deck[i]==deck[sel]){B[i]=B[sel]=t+1;sel=-1;score[t]++;if(!B.includes(0))finish()}else{second=i;timer=setTimeout(()=>{second=-1;next();paint()},850)}},i=>card(B[i]||i==sel||i==second?[0,14,28,42,10,24,38,47]['★☀♥♣♫✿⚑◆'.indexOf(deck[i])]:-1))
})
add('Kalah','⠿',1,'Verde joacă jos, Portocaliu sus. Alege un bol propriu. Distribui în sens antiorar, sărind peste depozitul advers. Ultima bilă în depozitul tău îți dă încă o tură. Într-un bol propriu gol capturezi și bilele opuse dacă există.',()=>{
let a=Array(14).fill(4);a[6]=a[13]=0;let side=k=>seq(6).map(i=>i+7*k)
snapshot=()=>{let saved=JSON.parse(JSON.stringify([a]));return ()=>{[a]=saved}}
bot=()=>tap(pick(side(t).filter(i=>a[i])))
draw=()=>[1,0].map(k=>'<div class=grid style="--n:6">'+(k?side(k).reverse():side(k)).map(i=>btn('<span class=beads>'+seq(Math.min(12,a[i])).map(j=>'<i style="left:'+(40+38*Math.cos(j*Math.PI/6))+'%;top:'+(40+38*Math.sin(j*Math.PI/6))+'%"></i>').join('')+'</span>'+a[i],'tap('+i+')',color(k))).join('')+'</div>').join('')
act=i=>{if(!side(t).includes(i)||!a[i])return;let n=a[i];a[i]=0;while(n){i=(i+1)%14;if(i!=13-7*t){a[i]++;n--}}if(side(t).includes(i)&&a[i]==1&&a[12-i]){a[6+7*t]+=1+a[12-i];a[12-i]=a[i]=0}
let end=[0,1].some(k=>side(k).every(j=>!a[j]));if(end)for(let k of [0,1])for(let j of side(k)){a[6+7*k]+=a[j];a[j]=0}score=[a[6],a[13]];if(end)finish();else if(i!=6+7*t)next()}
})
for(let m=0;m<7;m++)add(['Porcul','Două zaruri','Închide cutia','Mai mare sau mai mic','Douăzeci și unu','Șerpi și scări','Par sau impar'][m],['⚂','⚄⚅','▤','♠','♥','⤴','◑'][m],3,[
'Aruncă sau păstrează punctele turei. La 1 pierzi tura și punctele ei. Primul la 50 câștigă.',
'Strânge 75 de puncte. Un 1 pierde tura, doi de 1 șterg și scorul acumulat. Poți păstra punctele înainte de următoarea aruncare.',
'Aruncă două zaruri și închide numere cu suma indicată. Când nu există combinație, urmează adversarul cu o cutie nouă. Câștigă suma închisă mai mare.',
'Ghicește dacă următoarea carte are valoare mai mare sau mai mică. Asul are valoarea 1. Fiecare are 6 încercări.',
'Trage cărți până te oprești. Asul valorează 11 sau 1, figurile 10. Peste 21 pierzi runda. Scorul cel mai apropiat de 21 câștigă.',
'Aruncă pe rând. Ajungi exact la 36 pentru a câștiga. Săgețile mută automat pionul la numărul indicat.',
'Ghicește paritatea sumei a două zaruri. Primul la 5 răspunsuri corecte câștigă.'
][m],()=>{
let pot=0,msg='',open=seq(9).map(i=>i+1),v=1+rand(13),hand=[],jump={3:14,8:19,16:26,21:30,13:5,24:9,32:17,35:22},die=()=>1+rand(6),buttons=[['Aruncă','Păstrez'],['Aruncă','Păstrez'],['Aruncă'],['Mai mare','Mai mică'],['Trag','Stop'],['Aruncă'],['Par','Impar']][m]
let pack=shuffle(seq(52)),shown=m==3?[pack.pop()]:[],faces=[]
if(m==3)v=shown[0]%13+1
bot=()=>{if(m==2&&pot){pick([...$('board').querySelectorAll('.on')]).click();return}tap(m<2?+(pot>=15):m==3?+(v>=8):m==4?+(pot>=17):m==6?rand(2):0)}
snapshot=()=>{let saved=JSON.parse(JSON.stringify([pot,msg,open,v,hand,pack,shown,faces]));return ()=>{[pot,msg,open,v,hand,pack,shown,faces]=saved}}
function can(a,n){return n==0||n>0&&a.some((x,i)=>can(a.slice(i+1),n-x))}
function box(){if(!can(open,pot)||!open.length){pot=0;if(t)finish();else{next();open=seq(9).map(i=>i+1)}}}
draw=()=> (m==5?'<div class=grid style="--n:6">'+seq(36).map(i=>{let x=36-i;return '<button style="font-size:13px">'+x+(jump[x]?'→'+jump[x]:'')+'<br>'+score.map((v,j)=>v==x?token(j+1):'').join('')+'</button>'}).join('')+'</div>':'')+([3,4].includes(m)?'<div class=hand>'+(!shown.length?card(-1):shown.map(card).join(''))+'</div>'+(m==4?big(pot):''):'<div class=thrower>'+faces.map(diceFace).join('')+'</div>'+(m<3?big(pot):''))+'<p>'+msg+'</p>'+(m==2&&pot?open.map(x=>btn(x,'tap('+x+')',can(open.filter(y=>y!=x),pot-x)?'on':'')).join(' '):opts(buttons,'tap'))
act=i=>{let a=die(),b=die();if(m==0&&!i||m==5)faces=[a];else if(m==1&&!i||m==2&&!pot||m==6)faces=[a,b];if(m<2){if(i){if(!pot)return;score[t]+=pot;pot=0;if(score[t]>=(m?75:50))win();else next();msg='';return}msg='';if(a==1||m&&b==1){if(m&&a+b==2)score[t]=0;pot=0;next()}else pot+=a+(m?b:0)}
if(m==2){if(!pot){pot=a+b;msg=a+' + '+b}else{if(!open.includes(i)||!can(open.filter(y=>y!=i),pot-i))return;pot-=i;score[t]+=i;open=open.filter(x=>x!=i)}box()}
if(m==3){let id=pack.splice(pack.findIndex(x=>x%13+1!=v),1)[0],w=id%13+1;shown=[shown[shown.length-1],id];let ok=i?w<v:w>v;msg=v+' → '+w+(ok?' ✓':' ✕');if(ok)score[t]++;v=w;next();if(turn==12)finish()}
if(m==4){if(!i){let id=pack.pop();shown.push(id);let c=Math.min(10,id%13+1);hand.push(c==1?11:c);pot+=hand[hand.length-1];while(pot>21&&hand.includes(11)){hand[hand.indexOf(11)]=1;pot-=10}if(pot<21)return}score[t]=pot>21?0:pot;msg=names[t]+' · '+pot;if(t)finish();else{next();pot=0;hand=[];shown=[]}}
if(m==5){let j=score[t]+a;msg=names[t]+' · '+a;if(j<=36)score[t]=jump[j]||j;if(j==36)win();else next()}
if(m==6){let ok=(a+b)%2==i;msg=a+' + '+b+(ok?' ✓':' ✕');if(ok&&++score[t]==5)win();else next()}}
})
for(let m=0;m<9;m++)add(['Calcul rapid','Fracții','Intrusul','Culoarea cernelii','Șiruri','Numără simboluri','Oglindă','Ora exactă','Litera lipsă'][m],['±','½','◉','Aa','…','✦','⇄','◷','Aᵦ'][m],4,['Alege rezultatul.','Alege fracția cea mai mare.','Găsește simbolul diferit.','Alege culoarea în care este scris cuvântul.','Completează progresia aritmetică.','Câte stele vezi?','Alege textul citit de la dreapta la stânga.','Calculează ora după intervalul dat.','Ce literă lipsește din alfabetul latin?'][m]+' Fiecare are 5 încercări.',()=>{
let q,a,right,feedback=''
snapshot=()=>{let saved=JSON.parse(JSON.stringify([q,a,right,feedback]));return ()=>{[q,a,right,feedback]=saved}}
function question(){let x=2+rand(10),y=2+rand(9),ans,abc='ABCDEFGHIJKLMNOPQRSTUVWXYZ',digits=v=>{ans=v;a=shuffle([v,v+1,v+3,v-1])}
if(!m){let op=rand(3);q=x+' '+['+','×','−'][op]+' '+y;digits([x+y,x*y,x-y][op])}
if(m==1){let f=shuffle(seq(9).map(i=>i+1)).slice(0,4);q='Care e mai mare?';a=f.map(i=>i+'/'+(i+1));ans=a[f.indexOf(Math.max(...f))]}
if(m==2){let p=pick(['○◍','♧♣','♢♦','△▲','✧✦','▣▢']);q='Găsește intrusul';a=Array(12).fill(p[0]);ans=p[1];a[rand(12)]=ans}
if(m==3){a=['Roșu','Verde','Albastru','Galben'];let j=rand(4);ans=a[j];q='<b style="color:'+['#ff7979','#74ec98','#7bbaff','#ffe26d'][j]+'">'+pick(a)+'</b>'}
if(m==4){q=[x,x+y,x+2*y,'?'].join(' · ');digits(x+3*y)}
if(m==5){q='<div style="font-size:24px">'+shuffle([...('★'.repeat(x)+'✧'.repeat(16-x))]).join(' ')+'</div>';digits(x)}
if(m==6){let z=shuffle([...abc]).slice(0,5);q=z.join('');ans=z.reverse().join('');a=shuffle([ans,...[0,1,2].map(i=>{let b=z.slice();[b[i],b[i+1]]=[b[i+1],b[i]];return b.join('')})])}
if(m==7){let u=rand(1440),v=15+rand(110),fmt=k=>[Math.floor(k/60)%24,k%60].map(j=>String(j).padStart(2,'0')).join(':');q=fmt(u)+' + '+v+' min';ans=fmt(u+v);a=shuffle([0,10,60,30].map(h=>fmt(u+v+h)))}
if(m==8){let j=2+rand(22);q=abc.slice(j-2,j)+' ? '+abc.slice(j+1,j+3);ans=abc[j];a=shuffle([...abc.slice(j-2,j+2)])}
right=a.indexOf(ans)}
bot=()=>tap(rand(4)?right:rand(a.length));question();draw=()=>big(q)+opts(a,'tap')+'<p>'+feedback+'</p>';act=i=>{feedback=names[t]+(i==right?' ✓':' ✕ · Corect era '+a[right]);if(i==right)score[t]++;next();if(turn==10)finish();else question()}
})
for(let m=0;m<3;m++)add(['Start!','Sprint','Trage de frânghie'][m],['ϟ','»','⇋'][m],5,['Atinge când apare ACUM. Un start fals dă punctul adversarului. Primul la 3 câștigă.','Primul care atinge propria zonă de 30 de ori câștigă.','Atinge zona ta până ai un avans de 10 apăsări.'][m]+' Stați la capete opuse ale telefonului.',()=>{
bot=()=>{if(m||ready)tap(1);else schedule()};let ready=false;info='Jucați simultan';function wait(){timer=setTimeout(()=>{ready=true;paint()},1300+rand(3000))}resume=()=>{if(!m&&!ready)wait()};resume()
snapshot=()=>{let saved=JSON.parse(JSON.stringify([ready]));return ()=>{[ready]=saved}}
draw=()=>'<div class=race>'+[1,0].map(j=>'<button onpointerdown="event.preventDefault();tap('+j+')">'+(m?names[j]:ready?'ACUM!':'Așteaptă')+' · '+score[j]+'</button>').join('')+'</div>'
act=i=>{let k=m||ready?i:1-i;score[k]++;if(m==2?score[k]-score[1-k]>=10:score[k]>=(m?30:3))win(k);else if(!m){clearTimeout(timer);info=(ready?'Punct · ':'Start fals! Punct · ')+mark(k);ready=false;wait()}}
})
const diceFace=x=>'<div class="die">'+seq(9).map(j=>'<i class="'+([[],[4],[0,8],[0,4,8],[0,2,6,8],[0,2,4,6,8],[0,2,3,5,6,8]][x].includes(j)?'pip':'')+'"></i>').join('')+'</div>'
let pendingRace=false,solo=localStorage.solo=='1',bot,auto,thinking=false
function modeSet(s){solo=!!s;localStorage.solo=+solo;home()}
function schedule(){
let race=g>=54&&g<=56,playing=solo&&!over&&(race||t==1)&&!(g==57&&extra.includes('Confirmă'))
$('board').classList.toggle('locked',playing&&!race)
if(race&&playing&&pendingRace&&!$('rules').open)return
clearTimeout(auto);pendingRace=false
if(!playing||$('rules').open)return
pendingRace=race
auto=setTimeout(()=>{pendingRace=false;if(g<0||over||$('rules').open)return;thinking=true;try{bot()}finally{thinking=false}},race?g==54?280+rand(230):135+rand(105):420)
}
function bestOf(list,value){let best=-Infinity,choice;for(let x of shuffle(list.slice())){let n=value(x);if(n>best){best=n;choice=x}}return choice}
function card(id){return '<img draggable="false" class="card" src="cards/'+(id<0?'back-navy':['heart','spade','diamond','club'][Math.floor(id/13)]+'_'+([...seq(10).map(x=>x+1),'jack','queen','king'][id%13]))+'.png">'}
let goSize=9
add('Go','⚫',1,'Negrul începe. Atinge intersecțiile. Grupurile fără libertăți sunt capturate. Sinuciderea și repetarea unei poziții sunt interzise. Două pasuri deschid calculul ariei. Atinge grupurile moarte, apoi confirmă. Se numără pietrele rămase și spațiile înconjurate, plus 7,5 puncte pentru alb. În timpul jocului vezi capturile.',()=>{
let pass=0,lastStone=-1,seen=new Set(),dead=[],orth=D.slice(0,4)
function controls(){extra=pass==2?btn('Confirmă scorul','tap(-2)','on')+' '+btn('Continuă','tap(-3)'): [9,13,19].map(n=>btn(n+'×'+n,'sizeGo('+n+')',n==N?'on':'')).join(' ')+' '+btn('Pas','tap(-1)')}
window.sizeGo=n=>{if(n!=N&&(!turn||confirm('Începi o partidă nouă?'))){goSize=n;start(g)}}
function group(i,b){let cells=new Set([i]),edges=new Set();for(let j of cells)for(let k of near(j,orth))if(b[k]==b[i])cells.add(k);else edges.add(k);return {cells:[...cells],edges:[...edges]}}
function probe(i){if(B[i])return;let b=B.slice(),kills=0;b[i]=t+1
for(let j of near(i,orth))if(b[j]==2-t){let z=group(j,b);if(!z.edges.some(k=>!b[k]))for(let k of z.cells){b[k]=0;kills++}}
let z=group(i,b),libs=z.edges.filter(k=>!b[k]).length;if(!libs||seen.has(b.join('')))return
return {b,kills,libs}}
function tally(){let b=B.map((x,i)=>dead.includes(i)?0:x),done=new Set(),s=[0,7.5];for(let i of all()){if(b[i])s[b[i]-1]++;else if(!done.has(i)){let z=group(i,b),owners=new Set(z.edges.map(j=>b[j]));if(owners.size==1)s[b[z.edges[0]]-1]+=z.cells.length;z.cells.forEach(j=>done.add(j))}}return s}
let captures=[0,0]
grid(goSize,i=>{
if(pass==2){if(i==-2){score=tally();finish();return}if(i==-3){pass=0;dead=[];score=captures.slice();info='';controls();return}if(i>=0&&B[i]){let z=group(i,B).cells;dead=dead.includes(i)?dead.filter(k=>!z.includes(k)):dead.concat(z);score=tally()}return}
if(i==-1){pass++;next();if(pass==2){captures=score.slice();score=tally();info='Marchează grupurile moarte';controls()}else info='Pas · Mută '+mark(t);return}
let p=probe(i);if(!p){info='Mutare interzisă · '+mark(t);return}B=p.b;score[t]+=p.kills;lastStone=i;seen.add(B.join(''));pass=0;next()
},i=>{let k=N==19?3:2,stars=[k,(N-1)/2,N-1-k];return '<div class="cross '+(X(i)==0?'left ':X(i)==N-1?'right ':'')+(Y(i)==0?'top ':Y(i)==N-1?'bottom ':'')+'">'+(B[i]?'<i class="stone '+(B[i]==1?'black ':'')+(lastStone==i?'latest ':'')+(dead.includes(i)?'faded':'')+'"></i>':stars.includes(X(i))&&stars.includes(Y(i))?' <em></em>':'')+'</div>'})
seen.add(B.join(''));controls()
snapshot=()=>{let s=[pass,lastStone,new Set(seen),dead.slice(),captures.slice()];return ()=>{[pass,lastStone,seen,dead,captures]=s}}
bot=()=>{if(pass==2)return;let best=-1,max=-Infinity;for(let i of all()){let p=probe(i);if(!p)continue;let adj=near(i,orth),enemy=adj.filter(k=>B[k]==1).length;if(!p.kills&&(p.libs<2||adj.every(k=>B[k]==2)))continue;let value=p.kills*20+enemy*1.8+p.libs+Math.random()*3;if(value>max){best=i;max=value}}tap(pass&&max<15?-1:best)}
})

home()
