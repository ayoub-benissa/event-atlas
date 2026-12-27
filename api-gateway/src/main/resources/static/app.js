const $ = id => document.getElementById(id);
const node = (tag, content, cls = "") => {
  const element = document.createElement(tag);
  element.textContent = content;
  element.className = cls;
  return element;
};
let events = [], tickets = [], loading = 0;
const user = $("user");
const format = (date, options) => new Date(date).toLocaleString("en-GB", options);

async function request(route, body) {
  const res = await fetch("/api/" + route, body ? {
    method:"POST", headers:{"Content-Type":"application/json"}, body:JSON.stringify(body)
  } : {});
  const data = await res.json();
  if (!res.ok) {
    const fields = Object.entries(data.errors || {}).map(([k,v]) => k + " " + v);
    throw new Error(res.status + " · " + (fields.join(", ") || data.message));
  }
  return data;
}
function notice(message, error = false) {
  $("notice").hidden = !message;
  $("notice").className = error ? "error" : "";
  $("notice").textContent = message;
}
function showError(e) {
  notice(e.message, true);
  $("notice").scrollIntoView({block:"nearest"});
}

// Four geometric posters. The markup below contains only local drawing constants.
function poster(event) {
  const repeat = (n, fn) => Array.from({length:n}, (_,i) => fn(i)).join("");
  const art = [
    '<rect width="400" height="160" fill="#342985"/><circle cx="295" cy="73" r="100" fill="#fb9869"/>' +
    repeat(15, i => '<path d="M-10 '+(76+i*7)+' Q115 '+(191+i*4)+' 206 '+(72+i*7)+' T430 '+(30+i*7)+'" fill="none" stroke="#e0bdff" stroke-width="3"/>') +
    '<path fill="#fff3b9" d="M181 8q0 45 40 45-40 0-40 45 0-45-40-45 40 0 40-45"/>',
    '<rect width="400" height="160" fill="#b8e6cf"/>' +
    repeat(6, i => '<path transform="translate('+(i*60-30)+' 0)" d="M0 180V90Q0 8 82 8V98Q82 180 0 180" fill="'+["#36645f","#15685a","#ffda72","#ff784d","#294040","#287b6f"][i]+'"/>') +
    '<circle cx="330" cy="48" r="31" fill="#fff2ca"/>',
    '<rect width="400" height="160" fill="#ed7752"/><circle cx="246" cy="88" r="75" fill="#ffe198"/>' +
    repeat(7, i => '<rect fill="#402450" transform="rotate(-26 200 80)" x="'+(i*76-38)+'" y="100" width="68" height="125" rx="34"/>'),
    '<rect width="400" height="160" fill="#aac7ff"/>' +
    repeat(12, i => '<ellipse cx="264" cy="80" rx="135" ry="35" fill="none" stroke="#254298" stroke-width="3" transform="rotate('+(i*15)+' 264 80)"/>') +
    '<circle cx="264" cy="80" r="31" fill="#fff6b9"/>'
  ];
  const cover = node("div","","poster");
  cover.innerHTML = '<svg aria-hidden="true" viewBox="0 0 400 160" preserveAspectRatio="xMidYMid slice">'+art[(event.id-1)%4]+'</svg>';
  const date = node("div",format(event.startsAt,{month:"short"}),"date");
  date.prepend(node("b",format(event.startsAt,{day:"2-digit"})));
  cover.append(date);
  return cover;
}

function render() {
  $("events").replaceChildren();
  if (!events.length) $("events").append(node("p","No events yet. Create one to start booking."));
  for (const event of events) {
    const card = node("article","");
    const info = node("div","","info");
    const date = format(event.startsAt,{weekday:"short",hour:"2-digit",minute:"2-digit"});
    info.append(node("h3",event.title),node("p",event.venue+" · "+date));
    const row = node("div","","row");
    const ticket = tickets.find(t => t.eventId === event.id);
    const seats = event.availableSeats;
    const closed = Date.parse(event.startsAt) <= Date.now();
    const action = ticket ? (ticket.status === "CONFIRMED" ? "Booked" : "Retry")
                         : closed ? "Closed" : seats ? "Book seat" : "Sold out";
    const button = node("button",action,"primary");
    button.disabled = !["Book seat","Retry"].includes(action);
    button.addEventListener("click", async () => {
      if (!user.value) return openForm("user");
      button.disabled = true;
      try {
        const result = await request("bookings",{userId:Number(user.value),eventId:event.id});
        notice("Ticket #"+result.id+" confirmed for "+event.title+".");
        $("notice").scrollIntoView({block:"nearest"});
      } catch (e) { showError(e); }
      finally { await reload(); button.disabled = false; }
    });
    row.append(node("span",seats === 1 ? "1 seat left" : seats+" seats left",seats <= 1 ? "seats last" : "seats"),button);
    info.append(row);
    card.append(poster(event),info);
    $("events").append(card);
  }
  $("count").textContent = tickets.length;
  $("tickets").replaceChildren();
  if (!tickets.length) {
    const empty = node("div","","empty");
    empty.innerHTML = '<svg width="44" height="34" viewBox="0 0 44 34" aria-hidden="true"><g transform="rotate(-12 22 17)" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 6h36v7a4 4 0 0 0 0 8v7H4v-7a4 4 0 0 0 0-8Z"/><path d="M28 6v22" stroke-dasharray="3 3"/></g></svg>No tickets yet';
    $("tickets").append(empty);
  }
  for (const ticket of tickets) {
    const event = events.find(e => e.id === ticket.eventId);
    const section = node("div","","ticket");
    section.append(node("small","#"+ticket.id+" · "+ticket.status),node("strong",event?.title || "Event #"+ticket.eventId));
    if (event) section.append(node("p",format(event.startsAt,{dateStyle:"medium",timeStyle:"short"})));
    $("tickets").append(section);
  }
}

async function reload(selected = user.value || localStorage.atlasAttendee) {
  const generation = ++loading;
  try {
    const [list, users] = await Promise.all([request("events"), request("users")]);
    const current = users.find(u => u.id === Number(selected)) || users[0];
    const records = current ? await request("bookings?userId="+current.id) : [];
    if (generation !== loading) return;
    events = list;
    tickets = records;
    user.replaceChildren(...users.map(u => new Option(u.name+" · #"+u.id,u.id)));
    if (!current) user.add(new Option("No attendees yet",""));
    user.value = current?.id ?? "";
    localStorage.atlasAttendee = user.value;
    render();
  } catch(e) {
    if (generation !== loading) return;
    $("events").textContent = "Booking desk unavailable. Refresh to reconnect.";
    $("tickets").replaceChildren();
    $("count").textContent = "–";
    showError(e);
  }
}

function openForm(type) {
  const dialog = $(type+"-dialog");
  dialog.querySelector("form").reset();
  dialog.querySelector("[role=alert]").textContent = "";
  dialog.showModal();
}
for (const type of ["event","user"]) {
  const dialog = $(type+"-dialog");
  const form = dialog.querySelector("form");
  $("add-"+type).onclick = () => openForm(type);
  form.querySelector("button[type=button]").onclick = () => dialog.close();
  form.onsubmit = async e => {
    e.preventDefault();
    const data = Object.fromEntries(new FormData(form));
    if (type === "event") {
      data.capacity = Number(data.capacity);
      data.startsAt = new Date(data.startsAt).toISOString();
    }
    e.submitter.disabled = true;
    try {
      const result = await request(type+"s",data);
      dialog.close();
      notice(type === "user" ? result.name+" is now selected." : result.title+" added.");
      await reload(type === "user" ? result.id : user.value);
    } catch (error) { form.querySelector("[role=alert]").textContent = error.message; }
    finally { e.submitter.disabled = false; }
  };
}
user.onchange = () => { notice(""); reload(user.value); };
$("refresh").onclick = () => { notice(""); reload(); };
reload();
