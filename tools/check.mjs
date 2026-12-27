import assert from "node:assert/strict";
import { randomUUID } from "node:crypto";
import { execFileSync } from "node:child_process";

const base = "http://127.0.0.1:8080";
const run = randomUUID();
const attendee = name => ({name, email: name + "." + run + "@example.org"});
const event = (title, capacity = 1) => ({
  title, venue: "Sfax", startsAt: new Date(Date.now() + 86400000).toISOString(), capacity
});

async function call(path, input, expected) {
  const response = await fetch(base + path, {
    method: input ? "POST" : "GET",
    // A restart replaces the gateway while the synchronous Compose command blocks Node.
    headers: {"Content-Type": "application/json", Connection: "close"},
    body: input ? JSON.stringify(input) : undefined,
    signal: AbortSignal.timeout(20000)
  });
  const body = await response.json();
  const status = response.status;
  console.log(status, path, body.message ?? body.status ?? "");
  assert.ok([expected].flat().includes(status), JSON.stringify(body));
  if (status >= 400) {
    assert.deepEqual(Object.keys(body).sort(), ["errors","message","status"]);
    assert.equal(body.status, status);
    assert.equal(typeof body.errors, "object");
    assert.ok(body.message);
  }
  return {status, body};
}

const get = async (path, status = 200) => (await call(path, null, status)).body;
const post = async (path, input, status = 201) => (await call(path, input, status)).body;
const book = (userId, eventId, status) => post("/api/bookings", {userId, eventId}, status);
const a = await post("/api/users", attendee("Aya"));
const b = await post("/api/users", attendee("Sami"));
assert.equal((await get("/api/users/" + a.id)).email, a.email);
await post("/api/users", attendee("AYA"), 409);
const invalid = await post("/api/users", {name:"",email:"bad"}, 400);
assert.deepEqual(Object.keys(invalid.errors).sort(), ["email","name"]);
assert.equal(invalid.message, "Validation failed");
await post("/api/events", event("Empty", 0), 400);
await post("/api/events", event("Fraction", 1.5), 400);
await book(0, 1, 400);
await get("/internal/events/1/reservations", 404);
await get("/api/bookings/999999999", 404);
const first = await post("/api/events", event("Small stage"));
await book(999999999, first.id, 404);
await book(a.id, 999999999, 404);
const ticket = await book(a.id, first.id);
assert.equal(ticket.status, "CONFIRMED");
assert.deepEqual(await get("/api/bookings/" + ticket.id), ticket);
await book(a.id, first.id, 409);
await book(b.id, first.id, 409);
assert.equal((await get("/api/events/" + first.id)).availableSeats, 0);
for (const sameUser of [false,true]) {
  const show = await post("/api/events", event("Seat race", sameUser ? 2 : 1));
  const attempts = await Promise.all([a, sameUser ? a : b].map(user =>
    call("/api/bookings", {userId:user.id, eventId:show.id}, [201,409])));
  assert.deepEqual(attempts.map(x => x.status).sort(), [201,409]);
  assert.equal((await get("/api/events/" + show.id)).availableSeats, show.capacity - 1);
}

const compose = (...args) => execFileSync("docker", ["compose", ...args], {
  cwd: new URL("../", import.meta.url), stdio:"inherit"
});
if (process.argv.includes("--outage")) {
  const show = await post("/api/events", event("Recovery"));
  try {
    compose("stop", "event-service");
    await get("/api/events", 503);
    await book(b.id, show.id, 503);
    const list = await get("/api/bookings?userId=" + b.id);
    assert.equal(list.find(row => row.eventId === show.id).status, "PENDING");
  } finally {
    compose("up", "-d", "--no-deps", "--no-build", "--wait", "event-service");
  }
  if (process.argv.includes("--restart")) {
    compose("restart", "booking-service");
    compose("up", "-d", "--no-build", "--wait", "booking-service");
    const list = await get("/api/bookings?userId=" + b.id);
    assert.equal(list.find(row => row.eventId === show.id).status, "PENDING");
  }
  assert.equal((await book(b.id, show.id)).status, "CONFIRMED");
  assert.equal((await get("/api/events/" + show.id)).availableSeats, 0);
}
if (process.argv.includes("--restart")) {
  compose("down");
  compose("up", "-d", "--no-build", "--wait");
  assert.deepEqual(await get("/api/users/" + a.id), a);
  assert.deepEqual(await get("/api/bookings/" + ticket.id), ticket);
  assert.equal((await get("/api/events/" + first.id)).availableSeats, 0);
  await book(a.id, first.id, 409);
}
console.log("All gateway checks passed.");
