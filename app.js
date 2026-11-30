const form=document.querySelector('#search-form');
const queryInput=document.querySelector('#query');
const searchButton=document.querySelector('#search-button');
const statusEl=document.querySelector('#status');
const resultsEl=document.querySelector('#results');
const player=document.querySelector('#player');
const lyricsEl=document.querySelector('#lyrics');
const controls=document.querySelector('#controls');
const playButton=document.querySelector('#play-button');
const timeline=document.querySelector('#timeline');
const timeLabel=document.querySelector('#time-label');
const durationLabel=document.querySelector('#duration-label');
let lines=[],duration=0,currentTime=0,timer=null,isPlaying=false,lastAndroidTrackKey='';

function setStatus(message,error=false){statusEl.textContent=message;statusEl.classList.toggle('error',error)}
function fmt(seconds){const n=Math.max(0,Math.floor(seconds));return String(Math.floor(n/60)).padStart(2,'0')+':'+String(n%60).padStart(2,'0')}
function stopPreview(){if(timer)clearInterval(timer);timer=null;isPlaying=false;playButton.textContent='▶'}
function parseLrc(text){return text.split(/\r?\n/).map(line=>{const m=line.match(/^\[(\d{2}):(\d{2})(?:\.(\d{1,3}))?\](.*)$/);if(!m)return null;const fraction=m[3]?Number('0.'+m[3]):0;return{time:Number(m[1])*60+Number(m[2])+fraction,text:m[4].trim()}}).filter(x=>x&&x.text).sort((a,b)=>a.time-b.time)}
async function searchSongs(term,autoTrack=null){
  stopPreview();resultsEl.innerHTML='';player.classList.add('hidden');setStatus('Şarkılar aranıyor…');searchButton.disabled=true;searchButton.textContent='Aranıyor…';
  try{
    const response=await fetch('https://lrclib.net/api/search?q='+encodeURIComponent(term),{headers:{'Accept':'application/json'}});
    if(!response.ok)throw new Error('Şarkı servisi şu anda yanıt vermiyor.');
    const data=await response.json();
    if(!Array.isArray(data)||!data.length){setStatus('Sonuç bulunamadı. Şarkı adını veya sanatçıyı farklı yazmayı dene.');return}
    const uniqueData=[...new Map(data.map(song=>[[(song.trackName||'').trim().toLowerCase(),(song.artistName||'').trim().toLowerCase(),song.duration||0].join('|'),song])).values()];
    setStatus(uniqueData.length+' sonuç bulundu. Sözlerini görmek için bir şarkı seç.');
    uniqueData.slice(0,10).forEach(song=>{
      const button=document.createElement('button');button.className='result';button.type='button';
      const icon=document.createElement('span');icon.className='result-icon';icon.textContent='♫';
      const info=document.createElement('span');info.className='result-info';
      const title=document.createElement('strong');title.textContent=song.trackName||'Bilinmeyen şarkı';
      const artist=document.createElement('small');artist.textContent=(song.artistName||'Bilinmeyen sanatçı')+(song.albumName?' · '+song.albumName:'');
      const arrow=document.createElement('span');arrow.className='result-arrow';arrow.textContent='›';
      info.append(title,artist);button.append(icon,info,arrow);button.addEventListener('click',()=>selectSong(song));resultsEl.append(button);
    });
    if(autoTrack){
      const wanted=(autoTrack.title||'').trim().toLocaleLowerCase();
      const exact=uniqueData.find(song=>(song.trackName||'').trim().toLocaleLowerCase()===wanted);
      if(exact){selectSong(exact);currentTime=Math.max(0,Number(autoTrack.positionMs)||0)/1000;renderActiveLine();}
    }
  }catch(error){setStatus(error.message||'Bağlantı hatası. Daha sonra tekrar dene.',true)}
  finally{searchButton.disabled=false;searchButton.innerHTML='Ara <span>→</span>'}
}
function selectSong(song){
  stopPreview();currentTime=0;lines=[];duration=Number(song.duration)||0;
  document.querySelector('#track-title').textContent=song.trackName||'Bilinmeyen şarkı';
  document.querySelector('#track-artist').textContent=song.artistName||'Bilinmeyen sanatçı';
  const synced=song.syncedLyrics||'';const plain=song.plainLyrics||'';
  lines=parseLrc(synced);
  lyricsEl.innerHTML='';
  if(lines.length){
    lines.forEach((line,i)=>{const p=document.createElement('p');p.className='lyric-line';p.textContent=line.text;p.dataset.index=i;lyricsEl.append(p)});
    duration=Math.max(duration,lines[lines.length-1].time+8);document.querySelector('#sync-badge').textContent='SENKRONİZE';
    controls.classList.remove('hidden');timeline.max=duration;timeline.value=0;durationLabel.textContent=fmt(duration);timeLabel.textContent='00:00';setStatus('Senkronize sözler hazır. Önizlemeyi oynatabilirsin.');
  }else if(plain){
    plain.split(/\r?\n/).filter(Boolean).forEach(text=>{const p=document.createElement('p');p.className='lyric-line past';p.textContent=text;lyricsEl.append(p)});
    document.querySelector('#sync-badge').textContent='DÜZ METİN';controls.classList.add('hidden');setStatus('Bu şarkı için zaman damgalı söz bulunamadı; düz sözler gösteriliyor.');
  }else{
    lyricsEl.innerHTML='<p class="empty-lyrics">Bu kayıt için söz bulunamadı.<br>Şarkı adı ve sanatçı bilgisi yukarıda.</p>';
    document.querySelector('#sync-badge').textContent='SÖZ YOK';controls.classList.add('hidden');setStatus('Bu şarkı için söz kaydı bulunamadı.');
  }
  player.classList.remove('hidden');player.scrollIntoView({behavior:'smooth',block:'start'});
}
function renderActiveLine(){
  let active=-1;for(let i=0;i<lines.length;i++){if(lines[i].time<=currentTime)active=i;else break}
  const elements=lyricsEl.querySelectorAll('.lyric-line');
  elements.forEach((el,i)=>{el.classList.toggle('active',i===active);el.classList.toggle('past',i<active)});
  if(active>=0){const el=elements[active];const box=lyricsEl.getBoundingClientRect();const lineBox=el.getBoundingClientRect();if(lineBox.top<box.top+65||lineBox.bottom>box.bottom-65)el.scrollIntoView({block:'center',behavior:'smooth'})}
  timeline.value=currentTime;timeLabel.textContent=fmt(currentTime);
}
function togglePreview(){
  if(!lines.length)return;
  if(isPlaying){stopPreview();return}
  if(currentTime>=duration)currentTime=0;
  isPlaying=true;playButton.textContent='Ⅱ';renderActiveLine();
  timer=setInterval(()=>{currentTime+=0.25;if(currentTime>=duration){currentTime=duration;renderActiveLine();stopPreview();return}renderActiveLine()},250);
}
form.addEventListener('submit',e=>{e.preventDefault();const term=queryInput.value.trim();if(term)searchSongs(term)});
playButton.addEventListener('click',togglePreview);
timeline.addEventListener('input',()=>{currentTime=Number(timeline.value);renderActiveLine()});


// Android uygulaması YouTube Music MediaSession bilgisini bu köprü üzerinden aktarır.
window.GptLyricsAndroidTrack = function(title,artist,packageName,positionMs,playing){
  if(packageName!=='com.google.android.apps.youtube.music'||!title)return;
  const key=[artist,title].join('|').toLocaleLowerCase();
  if(key===lastAndroidTrackKey){
    if(lines.length){currentTime=Math.max(0,Number(positionMs)||0)/1000;renderActiveLine();}
    return;
  }
  lastAndroidTrackKey=key;
  const term=[artist,title].filter(Boolean).join(' ');
  queryInput.value=term;
  searchSongs(term,{title,artist,positionMs,playing});
};
