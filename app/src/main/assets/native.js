let sent=false;
const baseSet=setBook;
setBook=(l,n)=>{sent=false;baseSet(l,n)};
loadVoices=()=>{
  const list=JSON.parse(Android.voices(lang));
  $('voice').replaceChildren(...list.map((n,k)=>{
    const cc=(n.split('-')[1]||'').toUpperCase();
    const negara={ID:'Indonesia',US:'Amerika',GB:'Inggris',AU:'Australia',IN:'India',NG:'Nigeria'}[cc]||cc;
    const jenis=n.includes('network')?'online':n.endsWith('language')?'standar':'offline';
    return new Option('Suara '+(k+1)+' · '+negara+' ('+jenis+')',n);
  }));
  if(!list.length)$('voice').add(new Option('Suara bawaan',''));
  const s=store.get('voice-'+lang);if(list.includes(s))$('voice').value=s;
};
speak=()=>{
  if(!playing)return;
  if(!sent){Android.setBook(JSON.stringify(book.map(b=>split(b.text))));sent=true}
  mark();Android.play(c,i,lang,$('voice').value,+$('rate').value);
};
play=()=>{playing=true;$('play').textContent='Jeda';speak()};
stop=()=>{playing=false;$('play').textContent='Putar';Android.pause()};
let seen=false;
setInterval(()=>{
  if(!$('voice').value)loadVoices();
  const s=JSON.parse(Android.state());
  if(!sent)return;
  if(s.playing){seen=true}else if(!seen)return;
  playing=s.playing;$('play').textContent=playing?'Jeda':'Putar';
  if(s.c!==c)show(s.c,s.i);else if(s.i!==i){i=s.i;mark()}
  if(!s.playing)seen=false;
},600);
Android.pause();
