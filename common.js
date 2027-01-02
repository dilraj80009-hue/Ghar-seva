const SUPABASE_URL='https://knfyeoolbrdhtuuvlskv.supabase.co';
const SUPABASE_KEY='sb_publishable_afuyHGBorNP0EWPzGdo88Q_4aKPxTUl';
const app=document.getElementById('app');
if(!window.supabase){app.textContent='Network धीमा है। Page दोबारा खोलें।';throw new Error('no library')}

// h() सारा text सुरक्षित तरीके से जोड़ता है
function h(tag,props,...kids){
  const e=document.createElement(tag);
  for(const[k,v]of Object.entries(props||{})){
    if(k.startsWith('on'))e[k]=v;else if(v!==null&&v!==undefined&&v!==false)e.setAttribute(k,v===true?'':v);
  }
  e.append(...kids.flat().filter(x=>x!==null&&x!==undefined&&x!==false));
  return e;
}
const ic=n=>h('i',{class:'fa-solid fa-'+n,'aria-hidden':'true'});
function say(t){const m=document.getElementById('msg');m.textContent=t;m.style.display='block';clearTimeout(say.t);say.t=setTimeout(()=>m.style.display='none',6000)}
async function q(p){const{data,error}=await p;if(error){say(error.message);throw error}return data}
const field=(name,ph,extra={})=>h('input',{name,placeholder:ph,'aria-label':ph,required:true,...extra});
const phoneField=(name,ph,extra={})=>field(name,ph,{type:'tel',inputmode:'numeric',pattern:'[6-9][0-9]{9}',maxlength:10,...extra});
const vals=f=>Object.fromEntries(new FormData(f));
function form(onsend,...kids){
  const f=h('form',{class:'card',onsubmit:async e=>{e.preventDefault();const b=f.querySelector('button:not([type])');b.disabled=true;
    try{await onsend(vals(f),f)}catch(x){console.error(x)}finally{b.disabled=false}}},...kids);
  return f;
}
async function account(db,body){
  const{data,error}=await db.functions.invoke('account',{body});
  const msg=error?'Network में दिक्कत है। दोबारा कोशिश करें।':data.error;
  if(msg){say(msg);throw new Error(msg)}
  return data;
}
const CATS={ration:['basket-shopping','किराना सामान','Grocery ₹1000+'],service:['screwdriver-wrench','मिस्त्री बुलाएँ','Home Services'],sweet:['cookie-bite','मिठाई','Sweets'],wedding:['ring','शादी का ऑर्डर','Wedding']};
const ST={new:'Order Placed',quoted:'Bill आया',confirmed:'Confirmed',packed:'Packed',out:'Out for Delivery',done:'Delivered',cancelled:'Cancelled'};
const CST={pending:'Pending',open:'Open',accepted:'Fixed',done:'Played',cancelled:'Cancelled'};
const badge=(map,s)=>h('span',{class:'badge s-'+s},map[s]);
const when=d=>new Date(d).toLocaleString('en-IN',{day:'numeric',month:'short',hour:'numeric',minute:'2-digit'});
const act=(db,code,action,amount=null,pay=null)=>q(db.rpc('order_action',{p_code:code,p_action:action,p_amount:amount,p_pay:pay}));
// नए ऑर्डर की घंटी
let bell;
function wakeBell(){try{bell??=new AudioContext();bell.resume()}catch{}}
addEventListener('click',wakeBell,true);
function ring(){
  try{navigator.vibrate?.([300,150,300])}catch{}
  try{wakeBell();for(let n=0;n<3;n++){const o=bell.createOscillator(),g=bell.createGain(),t=bell.currentTime+n*.35;
    o.frequency.value=n%2?660:880;g.gain.setValueAtTime(.25,t);g.gain.exponentialRampToValueAtTime(.001,t+.3);o.connect(g).connect(bell.destination);o.start(t);o.stop(t+.32)}}catch{}
}
// Website बदलने पर app खुद नया page उठा ले
const APP_VERSION='16';
async function checkVersion(){
  try{
    const v=(await(await fetch('version.txt?t='+Date.now(),{cache:'no-store'})).text()).trim();
    const typing=document.querySelector('.dirty,.viewer')||['INPUT','TEXTAREA','SELECT'].includes(document.activeElement?.tagName);
    if(!/^[0-9]+$/.test(v)||v===APP_VERSION||typing||sessionStorage.getItem('gs-update')===v)return;
    sessionStorage.setItem('gs-update',v);location.replace(location.pathname+'?u='+v+location.hash);
  }catch{}
}
checkVersion();setInterval(checkVersion,180000);
document.addEventListener('visibilitychange',()=>{if(!document.hidden)checkVersion()});
// Android app में notification के लिए phone दर्ज करना
const phoneToken=()=>{try{return window.GharSeva?.pushToken()||''}catch{return''}};
let pushSaved='';
async function registerPush(db,app,tries=0){
  if(!window.GharSeva)return;
  const token=phoneToken();
  if(!token){if(tries<10)setTimeout(()=>registerPush(db,app,tries+1),2000);return}
  if(pushSaved===token)return;
  const{error}=await db.rpc('save_push_token',{p_token:token,p_app:app});
  if(!error)pushSaved=token;
}
async function dropPush(db){
  const token=phoneToken();pushSaved='';
  if(token)await db.rpc('drop_push_token',{p_token:token});
}
