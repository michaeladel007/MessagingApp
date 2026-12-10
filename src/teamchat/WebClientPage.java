package teamchat;

public class WebClientPage {
  public static final String HTML = """
      <!DOCTYPE html>
      <html lang="en">
      <head>
      <meta charset="UTF-8" />
      <meta name="viewport" content="width=device-width, initial-scale=1.0" />
      <title>CSEN 503 Chat</title>
      <style>
        :root { color-scheme: dark; --bg: #080b14; --panel: #111725; --panel-2: #171f30; --line: #273248; --muted: #8f9bb1; --text: #edf2ff; --accent: #8b7cff; --accent-2: #6d5dfc; --green: #45d6a2; --rose: #ff8794; }
        * { box-sizing: border-box; font-family: Inter, ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; }
        body { margin: 0; min-height: 100vh; height: 100vh; overflow: hidden; color: var(--text); background: radial-gradient(ellipse at 12% -12%, #282c65 0, transparent 36%), radial-gradient(ellipse at 100% 100%, #192541 0, transparent 34%), var(--bg); display: flex; flex-direction: column; }
        header { z-index: 2; background: rgba(10,14,25,.78); border-bottom: 1px solid rgba(139,156,194,.14); backdrop-filter: blur(18px); padding: 0 28px; }
        header .top { max-width: 1440px; min-height: 76px; margin: auto; display: flex; justify-content: space-between; align-items: center; gap: 20px; }
        .brand { display: flex; align-items: center; gap: 12px; min-width: 0; }
        .brand-mark { display: grid; place-items: center; width: 42px; height: 42px; flex: 0 0 42px; border-radius: 14px; color: white; font-size: 20px; background: linear-gradient(145deg, #a492ff, #6755ed); box-shadow: 0 8px 28px #765cff55; }
        .brand-copy { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
        #title { font-size: 17px; letter-spacing: -.02em; font-weight: 730; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
        .brand-caption, .eyebrow { color: var(--muted); font-size: 10px; font-weight: 750; letter-spacing: .16em; text-transform: uppercase; }
        .header-right { display: flex; align-items: center; justify-content: flex-end; gap: 18px; min-width: 0; }
        .bar { display: flex; gap: 9px; }
        .bar > * { flex: 1; min-width: 0; }
        .badge { display: inline-flex; align-items: center; gap: 7px; padding: 7px 11px; border: 1px solid #27614f; border-radius: 999px; color: #83e8c2; background: #123329; font-size: 11px; font-weight: 700; white-space: nowrap; }
        .badge::before { content: ""; width: 7px; height: 7px; border-radius: 50%; background: var(--green); box-shadow: 0 0 10px #45d6a2aa; }
        .badge.off { color: #ff9d9d; background: #3b202b; border-color: #633443; }
        .badge.off::before { background: #ff6c7c; box-shadow: none; }
        .stats { color: #9ba8bf; font-size: 11px; line-height: 1.5; text-align: right; }
        #login, #chat { width: 100%; }
        #login { display: flex; flex-direction: column; gap: 17px; width: min(430px, calc(100% - 32px)); margin: auto; padding: 34px; border: 1px solid rgba(163,177,211,.16); border-radius: 24px; background: linear-gradient(145deg, rgba(23,31,48,.96), rgba(14,20,33,.96)); box-shadow: 0 28px 90px #0007, inset 0 1px #ffffff0b; }
        .login-mark { display: grid; place-items: center; width: 54px; height: 54px; border-radius: 18px; color: white; font-size: 24px; background: linear-gradient(145deg, #a492ff, #6755ed); box-shadow: 0 12px 30px #765cff44; }
        #login h2 { margin: 0; color: #f4f5ff; font-size: 27px; letter-spacing: -.04em; }
        .login-copy { margin: -9px 0 3px; color: var(--muted); font-size: 13px; line-height: 1.6; }
        #chat { display: none; flex: 1; min-height: 0; padding: 22px 28px 26px; }
        .chat-shell { display: grid; flex: 1; grid-template-columns: 285px minmax(0, 1fr); gap: 18px; width: min(1440px, 100%); min-height: 0; margin: auto; }
        .sidebar, .conversation { border: 1px solid rgba(163,177,211,.14); border-radius: 22px; background: linear-gradient(155deg, rgba(20,27,43,.96), rgba(13,18,30,.94)); box-shadow: 0 24px 70px #0004, inset 0 1px #ffffff09; }
        .sidebar { display: flex; flex-direction: column; gap: 18px; padding: 20px 16px; overflow-y: auto; }
        .side-section { display: flex; flex-direction: column; gap: 10px; }
        .side-label { display: flex; align-items: center; justify-content: space-between; color: #8592aa; font-size: 10px; font-weight: 800; letter-spacing: .14em; text-transform: uppercase; }
        .presence-summary { display: flex; align-items: center; gap: 7px; color: #9ba8bf; font-size: 10px; font-weight: 650; letter-spacing: 0; text-transform: none; }
        .presence-summary::before { content: ""; width: 7px; height: 7px; border-radius: 50%; background: var(--green); box-shadow: 0 0 11px #45d6a277; }
        .presence-summary.none-online::before { background: #647087; box-shadow: none; }
        .people-list { display: flex; flex-direction: column; gap: 5px; max-height: 220px; overflow-y: auto; padding: 2px; }
        .person-row { display: flex; align-items: center; gap: 10px; width: 100%; min-height: 47px; padding: 6px 9px; border: 1px solid transparent; border-radius: 13px; color: var(--text); background: transparent; box-shadow: none; text-align: left; }
        .person-row:hover { border-color: #303a54; background: #1a2233; box-shadow: none; }
        .person-row:disabled { opacity: 1; cursor: default; transform: none; filter: none; }
        .person-avatar { position: relative; display: grid; place-items: center; flex: 0 0 32px; width: 32px; height: 32px; border: 1px solid #4c426f; border-radius: 11px; color: #e3dcff; background: linear-gradient(145deg,#38305f,#242039); font-size: 11px; font-weight: 800; }
        .person-avatar::after { content: ""; position: absolute; right: -2px; bottom: -2px; width: 9px; height: 9px; border: 2px solid #111725; border-radius: 50%; background: #66738b; }
        .person-row.online .person-avatar::after { background: var(--green); box-shadow: 0 0 9px #45d6a299; }
        .person-copy { flex: 1; min-width: 0; }
        .person-copy strong { display: block; overflow: hidden; color: #e7ebf6; font-size: 12px; font-weight: 700; text-overflow: ellipsis; white-space: nowrap; }
        .person-copy span { display: block; margin-top: 2px; color: #7f8ba2; font-size: 10px; }
        .presence-label { flex: 0 0 auto; color: #8491a9; font-size: 9px; font-weight: 750; }
        .person-row.online .presence-label { color: #82dfbb; }
        .people-note { color: #78869f; font-size: 10px; line-height: 1.45; }
        .section-icon { color: #a79aff; font-size: 14px; letter-spacing: 0; }
        .privacy-pill { padding: 4px 7px; border: 1px solid #4c416e; border-radius: 999px; color: #c6baff; background: #28213e; font-size: 9px; font-weight: 800; letter-spacing: .04em; }
        .group-note { color: #8491a9; font-size: 11px; line-height: 1.5; }
        .member-list { display: flex; flex-direction: column; gap: 6px; max-height: 180px; overflow-y: auto; }
        .member-row { display: flex; align-items: center; gap: 8px; min-width: 0; padding: 7px 8px; border: 1px solid #ffffff08; border-radius: 11px; background: #0e1522a8; }
        .member-avatar { display: grid; place-items: center; flex: 0 0 27px; width: 27px; height: 27px; border-radius: 9px; color: #d7d0ff; background: #302958; font-size: 10px; font-weight: 800; }
        .member-name { flex: 1; min-width: 0; overflow: hidden; color: #dce3f3; font-size: 11px; text-overflow: ellipsis; white-space: nowrap; }
        .owner-tag { color: #b8adff; font-size: 9px; font-weight: 750; }
        button.remove-member { min-height: 29px; padding: 5px 8px; border: 1px solid #5c3441; color: #ffb1ba; background: #321e29; box-shadow: none; font-size: 10px; }
        button.remove-member:hover { border-color: #a34e60; background: #482331; }
        .manage-members { display: flex; flex-direction: column; gap: 8px; padding-top: 9px; border-top: 1px solid var(--line); }
        .notice { position: fixed; z-index: 10; right: 24px; bottom: 24px; max-width: min(420px, calc(100vw - 32px)); padding: 12px 16px; border: 1px solid #51477b; border-radius: 14px; color: #eeeaff; background: #211d35; box-shadow: 0 18px 50px #0008; font-size: 12px; line-height: 1.5; }
        .side-user { display: flex; align-items: center; gap: 10px; margin-top: auto; padding-top: 16px; border-top: 1px solid var(--line); }
        .avatar { display: grid; place-items: center; flex: 0 0 36px; width: 36px; height: 36px; border-radius: 13px; color: #e6e1ff; background: #302958; font-weight: 800; }
        .user-copy { flex: 1; min-width: 0; }
        .user-copy strong { display: block; overflow: hidden; color: #e7ebf6; font-size: 12px; text-overflow: ellipsis; white-space: nowrap; }
        .user-copy span { color: var(--muted); font-size: 10px; }
        .conversation { display: flex; flex-direction: column; min-height: 0; overflow: hidden; }
        .conversation-head { display: flex; align-items: center; justify-content: space-between; gap: 14px; padding: 17px 20px; border-bottom: 1px solid rgba(163,177,211,.12); }
        .room-heading { min-width: 0; }
        #roomHeading { margin-top: 3px; overflow: hidden; color: #f1f3ff; font-size: 18px; font-weight: 720; letter-spacing: -.02em; text-overflow: ellipsis; white-space: nowrap; }
        .conversation-actions { display: flex; align-items: center; gap: 8px; }
        [hidden] { display: none !important; }
        .field, input, select { width: 100%; min-width: 0; padding: 11px 13px; border: 1px solid #2a354c; border-radius: 11px; outline: none; color: #edf2ff; background: #111827; font-size: 13px; transition: border-color .18s, box-shadow .18s, background .18s; }
        input::placeholder { color: #74819a; }
        input:focus, select:focus { border-color: #8272fb; background: #141b2a; box-shadow: 0 0 0 3px #8172fb24; }
        select { cursor: pointer; }
        button { min-height: 40px; padding: 10px 13px; border: 1px solid transparent; border-radius: 11px; color: white; background: linear-gradient(135deg, #8a79ff, #6858e9); box-shadow: 0 7px 18px #6758e933; font-size: 12px; font-weight: 750; cursor: pointer; transition: transform .16s, filter .16s, border-color .16s, background .16s; }
        button:hover { filter: brightness(1.1); transform: translateY(-1px); }
        button:active { transform: translateY(0); }
        button.secondary { color: #c8d1e5; border-color: #303b52; background: #1a2232; box-shadow: none; }
        button.secondary:hover { border-color: #596784; background: #222c40; }
        .side-section .row { display: flex; gap: 7px; }
        .side-section .row button { flex: 0 0 auto; }
        #log { display: flex; flex: 1; flex-direction: column; gap: 12px; overflow-y: auto; min-height: 180px; padding: 22px clamp(14px, 3vw, 38px); background: radial-gradient(ellipse at 50% 0, #171e31 0, #101624 62%); scroll-behavior: smooth; }
        #log:empty::before { content: "No messages here yet. Start the conversation."; align-self: center; margin: auto; color: #66738b; font-size: 13px; }
        .msg { max-width: min(76%, 680px); padding: 12px 15px; border: 1px solid #2a3549; border-radius: 5px 17px 17px 17px; color: #e5eaf6; background: linear-gradient(145deg,#1c2639,#182131); box-shadow: 0 7px 20px #0002; font-size: 13px; line-height: 1.55; overflow-wrap: anywhere; animation: arrive .18s ease-out; }
        .msg.mine { align-self: flex-end; border-color: #6658c2; border-radius: 16px 5px 16px 16px; color: #fff; background: linear-gradient(145deg, #6657d7, #5144b5); }
        .meta { margin-bottom: 5px; color: #aab6cd; font-size: 10px; font-weight: 700; }
        .msg.mine .meta { color: #d5d0ff; }
        .send { display: flex; gap: 9px; align-items: center; padding: 14px 17px; border-top: 1px solid rgba(163,177,211,.12); background: #121927; }
        .send input { min-height: 46px; padding: 12px 15px; border-radius: 14px; background: #0d1421; }
        .send button { min-width: 76px; min-height: 46px; border-radius: 14px; }
        .hint { min-height: 18px; color: #aab6cd; font-size: 12px; line-height: 1.5; }
        @keyframes arrive { from { opacity: 0; transform: translateY(4px); } to { opacity: 1; transform: translateY(0); } }
        @media(max-width:800px) {
          body { height: auto; min-height: 100vh; overflow: auto; }
          header { padding: 0 16px; }
          header .top { min-height: 68px; }
          .header-right { gap: 9px; }
          .stats { max-width: 52vw; font-size: 9px; }
          #chat { min-height: calc(100vh - 68px); padding: 13px; }
          .chat-shell { grid-template-columns: 1fr; grid-template-rows: auto minmax(440px, 1fr); gap: 12px; }
          .sidebar { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; padding: 13px; overflow: visible; }
          .people-section { grid-column: 1 / -1; }
          .people-list { display: grid; grid-template-columns: repeat(2,minmax(0,1fr)); max-height: 180px; }
          .side-user { display: flex; grid-column: 1 / -1; }
          .msg { max-width: 88%; }
        }
        @media(max-width:520px) {
          .brand-mark { width: 36px; height: 36px; flex-basis: 36px; border-radius: 12px; }
          .brand-caption { font-size: 8px; }
          .badge { padding: 6px 8px; font-size: 10px; }
          #login { padding: 26px 21px; }
          #login h2 { font-size: 24px; }
          .sidebar { grid-template-columns: 1fr; }
          .people-section { grid-column: auto; }
          .people-list { grid-template-columns: 1fr 1fr; }
          .conversation-head { align-items: flex-start; padding: 14px; }
          .conversation-actions { flex-wrap: wrap; justify-content: flex-end; }
          .conversation-actions select, .conversation-actions button { width: auto; }
          .send { padding: 10px; }
          .send button { min-width: 62px; }
        }
      </style>
      </head>
      <body>
      <header>
        <div class="top">
          <div class="brand"><div class="brand-mark">✦</div><div class="brand-copy"><span id="title">Team Chat</span><span class="brand-caption">Real-time messaging</span></div></div>
          <div class="header-right"><div id="stats" class="stats">Active: 0 · Messages: 0 · 0.00 msg/s</div><span id="status" class="badge off">Offline</span></div>
        </div>
      </header>

      <div id="login">
        <div class="login-mark">✦</div>
        <span class="eyebrow">Your space to connect</span>
        <h2>Welcome to Team Chat</h2>
        <p class="login-copy">Sign in to pick up where your team left off, or create an account to get started.</p>
        <input id="userInput" autocomplete="username" placeholder="Username (3–24 characters)" />
        <input id="passwordInput" type="password" autocomplete="current-password" placeholder="Password (at least 8 characters)" onkeydown="if(event.key==='Enter') authenticate('login')" />
        <div class="bar"><button onclick="authenticate('login')">Sign In</button><button class="secondary" onclick="authenticate('register')">Create Account</button></div>
        <div id="authHint" class="hint">Create an account once, then sign in on your other devices.</div>
      </div>

      <div id="chat">
        <div class="chat-shell">
          <aside class="sidebar">
            <section class="side-section">
              <div class="side-label"><span>Your rooms</span><span class="section-icon">◈</span></div>
              <select id="groupSelect" onchange="switchGroup()" aria-label="Chat group"></select>
            </section>
            <section class="side-section people-section">
              <div class="side-label"><span>People</span><span id="presenceSummary" class="presence-summary">Checking status</span></div>
              <div id="peopleList" class="people-list" aria-label="Registered people"></div>
              <div class="people-note">Online means connected to chat. Select anyone to message them; offline messages appear when they reconnect.</div>
            </section>
            <section class="side-section">
              <div class="side-label"><span>Create a private group</span><span class="section-icon">＋</span></div>
              <input id="newGroup" placeholder="Name your group" maxlength="32" />
              <button onclick="createGroup()">Create Group</button>
              <div class="group-note">Only you can add or remove people. Group names stay hidden from nonmembers.</div>
            </section>
            <section id="groupTools" class="side-section">
              <div class="side-label"><span>People in this room</span><span id="privacyBadge" class="privacy-pill">PRIVATE</span></div>
              <div id="groupOwner" class="group-note">Created by…</div>
              <div id="memberList" class="member-list"></div>
              <div id="memberManager" class="manage-members" hidden>
                <div class="group-note">Invite a registered account</div>
                <select id="inviteUser" aria-label="Choose a person to add"><option value="">Choose a person…</option></select>
                <button onclick="addGroupMember()">Add member</button>
              </div>
            </section>
            <div class="side-user"><div id="userAvatar" class="avatar">T</div><div class="user-copy"><strong id="sidebarUsername">Team member</strong><span>Signed in</span></div><button class="secondary" onclick="signOut()">Sign Out</button></div>
          </aside>
          <section class="conversation">
            <div class="conversation-head">
              <div class="room-heading"><span id="roomKind" class="eyebrow">Group chat</span><div id="roomHeading">General</div></div>
              <div class="conversation-actions">
                <select id="protocol" aria-label="Message protocol"><option value="CUSTOM">CUSTOM</option><option value="JSON">JSON</option></select>
                <button id="backToGroup" class="secondary" onclick="returnToGroup()" hidden>Back to group</button>
                <button class="secondary" onclick="toggleConnection()">Reconnect</button>
              </div>
            </div>
            <div id="log"></div>
            <div class="send"><input id="textInput" placeholder="Write a message…" onkeydown="if(event.key==='Enter') sendMsg()" /><button onclick="sendMsg()">Send&nbsp; ↗</button></div>
          </section>
        </div>
      </div>
      <div id="notice" class="notice" role="status" aria-live="polite" hidden></div>

      <script>
  // Stores the username of the currently authenticated user.
      let username = "";
  // Stores the authentication token used for authorized server requests.
      let token = "";
  // Holds the active Server-Sent Events connection.
      let source = null;
  // Tracks the currently selected group or direct conversation.
      let currentRoom = "General";
  // Tracks the latest received message ID to avoid missing updates.
      let lastSeenId = 0;
  // Stores the messages currently displayed in the conversation.
      let messages = [];
  // Keeps track of received message IDs to prevent duplicates.
      const seenIds = new Set();
  // Generates the authorization header using the current authentication token.
      const authHeader = () => ({ "Authorization": `Bearer ${token}` });
  // Generates a unique local storage key for each user's conversation history.
      const roomKey = () => `csen503_chat_${username.toLowerCase()}_${currentRoom.toLowerCase()}`;
// Handles user login and registration by sending credentials to the server.
      async function authenticate(mode) {
        const user = document.getElementById("userInput").value.trim();
        const password = document.getElementById("passwordInput").value;
        const hint = document.getElementById("authHint");
        if (!user || !password) { hint.textContent = "Enter both username and password."; return; }
        try {
          const response = await fetch(`/${mode === "register" ? "register" : "login"}`, {
            method: "POST", headers: { "Content-Type": "text/plain; charset=UTF-8" }, body: `${user}\n${password}`
          });
          const result = await response.text();
          if (!response.ok) throw new Error(result);
          token = result.trim(); username = user;
          localStorage.setItem("csen503_token", token);
          localStorage.setItem("csen503_username", username);
          document.getElementById("passwordInput").value = "";
          await enterChat();
        } catch (e) { hint.textContent = e.message || "Could not sign in."; }
      }
// Switches to the chat interface and initializes groups, presence, and real-time communication.
      async function enterChat() {
        document.getElementById("login").style.display = "none";
        document.getElementById("chat").style.display = "flex";
        document.getElementById("title").textContent = `Chat — ${username}`;
        document.getElementById("sidebarUsername").textContent = username;
        document.getElementById("userAvatar").textContent = username.slice(0, 1).toUpperCase();
        await refreshGroups();
        await refreshPresence();
        connectStream();
      }
// Signs out the user, closes the active connection, and clears saved session data.
      function signOut() {
        if (source) source.close();
        localStorage.removeItem("csen503_token"); localStorage.removeItem("csen503_username");
        token = ""; username = ""; messages = []; seenIds.clear();
        document.getElementById("chat").style.display = "none";
        document.getElementById("login").style.display = "flex";
        document.getElementById("status").textContent = "Offline";
        document.getElementById("status").classList.add("off");
      }

      async function refreshGroups(selectName) {
        const response = await fetch("/groups", { headers: authHeader() });
        if (!response.ok) throw new Error("Your session expired. Sign in again.");
        const groups = await response.json();
        const select = document.getElementById("groupSelect");
        select.replaceChildren(...groups.map(name => new Option(name, name)));
        if (!groups.length) throw new Error("You are not a member of any group.");
        currentRoom = groups.includes(selectName) ? selectName : groups.includes(currentRoom) ? currentRoom : groups[0];
        select.value = currentRoom;
        document.getElementById("roomHeading").textContent = currentRoom;
        document.getElementById("roomKind").textContent = "Group chat";
        document.getElementById("backToGroup").hidden = true;
        document.getElementById("groupTools").hidden = false;
        await refreshGroupDetails();
        loadHistory();
      }

      async function refreshGroupOptions() {
        if (!token) return;
        try {
          const response = await fetch("/groups", { headers: authHeader() });
          if (!response.ok) return;
          const groups = await response.json();
          const select = document.getElementById("groupSelect"), selected = select.value;
          const previousGroups = Array.from(select.options, option => option.value).filter(Boolean);
          const removed = previousGroups.filter(name => !groups.some(group => group.toLowerCase() === name.toLowerCase()));
          for (const name of removed) localStorage.removeItem(`csen503_chat_${username.toLowerCase()}_${name.toLowerCase()}`);
          select.replaceChildren(...groups.map(name => new Option(name, name)));
          if (groups.includes(selected)) select.value = selected;
          else if (groups.length) select.value = groups.includes(currentRoom) ? currentRoom : groups[0];
          if (!groups.includes(currentRoom) && !currentRoom.startsWith("DM|")) {
            if (source) source.close();
            await refreshGroups();
            connectStream();
          }
          if (removed.length && currentRoom.startsWith("DM|")) notify("Your access to a private group was removed by its creator.");
        } catch (e) { /* Keep the current room while the server is unavailable. */ }
      }

      async function refreshGroupDetails() {
        const section = document.getElementById("groupTools");
        if (!currentRoom || currentRoom.startsWith("DM|")) { section.hidden = true; return; }
        section.hidden = false;
        try {
          const response = await fetch(`/groups/members?group=${encodeURIComponent(currentRoom)}`, { headers: authHeader() });
          if (!response.ok) throw new Error(await response.text());
          const details = await response.json();
          const isGeneral = currentRoom.toLowerCase() === "general";
          const isOwner = details.owner.toLowerCase() === username.toLowerCase();
          document.getElementById("privacyBadge").textContent = isGeneral ? "SHARED" : "PRIVATE";
          document.getElementById("groupOwner").textContent = isGeneral
            ? "Shared with all registered accounts"
            : `Created by ${details.owner} · Only members can see this room`;
          const list = document.getElementById("memberList"); list.replaceChildren();
          for (const name of details.members) {
            const row = document.createElement("div"); row.className = "member-row";
            const avatar = document.createElement("span"); avatar.className = "member-avatar"; avatar.textContent = name.slice(0,1).toUpperCase();
            const label = document.createElement("span"); label.className = "member-name"; label.textContent = name;
            row.append(avatar, label);
            if (name.toLowerCase() === details.owner.toLowerCase()) {
              const owner = document.createElement("span"); owner.className = "owner-tag"; owner.textContent = "OWNER"; row.append(owner);
            } else if (isOwner && !isGeneral) {
              const remove = document.createElement("button"); remove.className = "remove-member"; remove.textContent = "Remove";
              remove.setAttribute("aria-label", `Remove ${name} from ${currentRoom}`);
              remove.onclick = () => removeGroupMember(name); row.append(remove);
            }
            list.append(row);
          }
          const manager = document.getElementById("memberManager"); manager.hidden = !isOwner || isGeneral;
          if (isOwner && !isGeneral) {
            const usersResponse = await fetch("/users", { headers: authHeader() });
            const names = usersResponse.ok ? await usersResponse.json() : [];
            const invite = document.getElementById("inviteUser"), eligible = names.filter(name => !details.members.some(member => member.toLowerCase() === name.toLowerCase()));
            invite.replaceChildren(new Option(eligible.length ? "Choose a person…" : "Everyone invited", ""), ...eligible.map(name => new Option(name, name)));
          }
        } catch (e) {
          document.getElementById("groupOwner").textContent = "This private room is unavailable to your account.";
          document.getElementById("memberList").replaceChildren();
          document.getElementById("memberManager").hidden = true;
        }
      }

      async function refreshPresence() {
        const response = await fetch("/presence", { headers: authHeader() });
        if (!response.ok) return;
        renderPresence(await response.json());
      }

      function renderPresence(people) {
        const list = document.getElementById("peopleList"), summary = document.getElementById("presenceSummary");
        const ordered = [...people].sort((a, b) => Number(b.online) - Number(a.online) || a.username.localeCompare(b.username));
        const onlineCount = people.filter(person => person.online).length;
        summary.classList.toggle("none-online", onlineCount === 0);
        summary.textContent = `${onlineCount} online · ${people.length - onlineCount} offline`;
        list.replaceChildren();
        if (!ordered.length) {
          const empty = document.createElement("div"); empty.className = "people-note"; empty.textContent = "No accounts yet."; list.append(empty); return;
        }
        for (const person of ordered) {
          const isSelf = person.username.toLowerCase() === username.toLowerCase();
          const button = document.createElement("button");
          button.type = "button"; button.className = `person-row${person.online ? " online" : ""}`;
          button.disabled = isSelf;
          button.setAttribute("aria-label", `${person.username}, ${person.online ? "online" : "offline"}${isSelf ? ", you" : ", open direct message"}`);
          button.onclick = () => openDirect(person.username);
          const avatar = document.createElement("span"); avatar.className = "person-avatar"; avatar.textContent = person.username.slice(0, 1).toUpperCase();
          const copy = document.createElement("span"); copy.className = "person-copy";
          const name = document.createElement("strong"); name.textContent = isSelf ? `${person.username} (you)` : person.username;
          const state = document.createElement("span"); state.textContent = person.online ? "Available now" : "Away for now";
          copy.append(name, state);
          const status = document.createElement("span"); status.className = "presence-label"; status.textContent = person.online ? "ONLINE" : "OFFLINE";
          button.append(avatar, copy, status); list.append(button);
        }
      }

      function openDirect(peer) {
        if (!peer || peer.toLowerCase() === username.toLowerCase()) return;
        const pair = [username.toLowerCase(), peer.toLowerCase()].sort();
        currentRoom = `DM|${pair[0]}|${pair[1]}`;
        document.getElementById("roomKind").textContent = "Direct message";
        document.getElementById("roomHeading").textContent = peer;
        document.getElementById("groupTools").hidden = true;
        const backButton = document.getElementById("backToGroup");
        backButton.textContent = `Back to ${document.getElementById("groupSelect").value || "group"}`;
        backButton.hidden = false;
        if (source) source.close();
        loadHistory();
        connectStream();
      }

      async function createGroup() {
        const input = document.getElementById("newGroup");
        try {
          const response = await fetch("/groups", { method: "POST", headers: { ...authHeader(), "Content-Type": "text/plain; charset=UTF-8" }, body: input.value });
          if (!response.ok) throw new Error(await response.text());
          const result = await response.json(); input.value = "";
          if (source) source.close();
          await refreshGroups(result.name); connectStream();
          notify("Private group created. Add only the people you choose.");
        } catch (e) { notify(e.message); }
      }

      async function addGroupMember() {
        const invite = document.getElementById("inviteUser"), member = invite.value;
        if (!member) return;
        try {
          const response = await fetch("/groups/members/add", { method: "POST", headers: { ...authHeader(), "Content-Type": "text/plain; charset=UTF-8" }, body: `${currentRoom}\n${member}` });
          if (!response.ok) throw new Error(await response.text());
          await refreshGroupDetails();
          notify(`${member} can now see ${currentRoom}.`);
        } catch (e) { notify(e.message); }
      }

      async function removeGroupMember(member) {
        try {
          const response = await fetch("/groups/members/remove", { method: "POST", headers: { ...authHeader(), "Content-Type": "text/plain; charset=UTF-8" }, body: `${currentRoom}\n${member}` });
          if (!response.ok) throw new Error(await response.text());
          await refreshGroupDetails();
          notify(`${member} was removed from ${currentRoom}.`);
        } catch (e) { notify(e.message); }
      }

      async function switchGroup() {
        if (source) source.close();
        currentRoom = document.getElementById("groupSelect").value;
        document.getElementById("roomHeading").textContent = currentRoom;
        document.getElementById("roomKind").textContent = "Group chat";
        document.getElementById("backToGroup").hidden = true;
        document.getElementById("groupTools").hidden = false;
        loadHistory(); await refreshGroupDetails(); connectStream();
      }

      function returnToGroup() {
        const group = document.getElementById("groupSelect").value;
        if (!group) return;
        if (source) source.close();
        currentRoom = group;
        document.getElementById("roomKind").textContent = "Group chat";
        document.getElementById("roomHeading").textContent = group;
        document.getElementById("groupTools").hidden = false;
        document.getElementById("backToGroup").hidden = true;
        loadHistory();
        refreshGroupDetails();
        connectStream();
      }
// Stores the timer used to automatically hide notifications.
      let noticeTimer;
  // Displays a temporary notification to provide feedback to the user.
      function notify(message) {
        const notice = document.getElementById("notice"); notice.textContent = message; notice.hidden = false;
        clearTimeout(noticeTimer); noticeTimer = setTimeout(() => { notice.hidden = true; }, 3800);
      }
// Loads previously saved messages for the currently selected conversation.
      function loadHistory() {
        try { messages = JSON.parse(localStorage.getItem(roomKey()) || "[]"); } catch (e) { messages = []; }
        seenIds.clear(); lastSeenId = 0;
        for (const m of messages) { seenIds.add(m.id); lastSeenId = Math.max(lastSeenId, m.id); }
        renderLog();
      }
  // Saves the current conversation history in the browser's local storage.
      function saveHistory() { try { localStorage.setItem(roomKey(), JSON.stringify(messages)); } catch (e) { /* Browser storage may be full. */ } }

      function connectStream() {
        if (source) source.close();
        const query = new URLSearchParams({ token, room: currentRoom, lastId: String(lastSeenId) });
        const stream = new EventSource(`/events?${query}`); source = stream;
        stream.onopen = () => { const badge = document.getElementById("status"); badge.textContent = "Online"; badge.classList.remove("off"); };
        stream.addEventListener("message", event => {
          let msg;
          try { msg = decodeWireMessage(event.data); } catch (e) { console.error("Invalid chat message", e); return; }
          if (msg.room.toLowerCase() !== currentRoom.toLowerCase() || seenIds.has(msg.id)) return;
          seenIds.add(msg.id); lastSeenId = Math.max(lastSeenId, msg.id); messages.push(msg); saveHistory(); renderLog();
        });
        stream.addEventListener("metrics", event => {
          const m = JSON.parse(event.data);
          document.getElementById("stats").textContent = `Active streams: ${m.activeConnections} | Messages: ${m.totalMessages} (CUSTOM:${m.customCount}, JSON:${m.jsonCount}) | Bytes: ${m.wireBytes} | Rate: ${m.messagesPerSec} msg/s`;
        });
        stream.addEventListener("presence", event => {
          try { renderPresence(JSON.parse(event.data)); } catch (e) { console.error("Invalid presence update", e); }
        });
        stream.addEventListener("access-revoked", event => {
          let revoked = ""; try { revoked = JSON.parse(event.data); } catch (e) { return; }
          localStorage.removeItem(`csen503_chat_${username.toLowerCase()}_${revoked.toLowerCase()}`);
          stream.close(); if (source === stream) source = null;
          if (currentRoom.toLowerCase() === revoked.toLowerCase()) {
            notify(`You no longer have access to ${revoked}.`);
            refreshGroups().then(connectStream).catch(() => signOut());
          }
        });
        stream.onerror = () => { const badge = document.getElementById("status"); badge.textContent = "Offline"; badge.classList.add("off"); };
      }

      function toggleConnection() {
        if (source && source.readyState !== EventSource.CLOSED) { source.close(); source = null; }
        else connectStream();
      }

      function renderLog() {
        const log = document.getElementById("log"); log.replaceChildren();
        for (const m of messages) {
          const div = document.createElement("div");
          div.className = "msg" + (m.sender.toLowerCase() === username.toLowerCase() ? " mine" : "");
          const meta = document.createElement("div"); meta.className = "meta";
          meta.textContent = `#${m.id} · ${m.sender} [${m.protocol}]`;
          const content = document.createElement("div"); content.textContent = m.content;
          div.append(meta, content); log.appendChild(div);
        }
        log.scrollTop = log.scrollHeight;
      }

      async function sendMsg() {
        const input = document.getElementById("textInput"), content = input.value;
        if (!content.trim()) return;
        const protocol = document.getElementById("protocol").value, timestamp = Date.now();
        const body = protocol === "JSON"
          ? JSON.stringify({ id: 0, sender: username, timestamp, content, room: currentRoom })
          : `CUSTOM|0|${encodeCustomField(username)}|${timestamp}|${encodeCustomField(currentRoom)}|${encodeCustomField(content)}`;
        try {
          const response = await fetch("/send", { method: "POST", headers: { ...authHeader(), "Content-Type": "text/plain; charset=UTF-8" }, body });
          if (!response.ok) throw new Error(await response.text());
          input.value = "";
        } catch (e) { notify(e.message || "Message was not sent. Check the connection and try again."); }
      }

      function encodeCustomField(value) {
        return value.replaceAll("\\\\", "\\\\\\\\").replaceAll("|", "\\\\|")
          .replaceAll("\\r", "\\\\r").replaceAll("\\n", "\\\\n");
      }
      function decodeWireMessage(wire) {
        if (wire.startsWith("{")) return JSON.parse(wire);
        const fields = []; let field = "", escaped = false;
        for (const ch of wire) {
          if (escaped) { field += ch === "n" ? "\\n" : ch === "r" ? "\\r" : ch; escaped = false; }
          else if (ch === "\\\\") escaped = true;
          else if (ch === "|" && fields.length < 5) { fields.push(field); field = ""; }
          else field += ch;
        }
        if (escaped) throw new Error("Incomplete CUSTOM escape");
        fields.push(field);
        if (fields.length !== 6 || fields[0] !== "CUSTOM") throw new Error("Malformed CUSTOM message");
        return { id: Number(fields[1]), sender: fields[2], timestamp: Number(fields[3]), room: fields[4], content: fields[5], protocol: "CUSTOM" };
      }

      const savedToken = localStorage.getItem("csen503_token"), savedUsername = localStorage.getItem("csen503_username");
      if (savedToken && savedUsername) {
        token = savedToken; username = savedUsername;
        enterChat().catch(() => signOut());
      }
      setInterval(refreshGroupOptions, 12000);
      </script>
      </body>
      </html>
      """;
}
