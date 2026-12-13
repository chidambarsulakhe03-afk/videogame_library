const page = document.body.dataset.page;
const loading = document.getElementById("loading");
const toast = document.getElementById("toast");
const gameStatuses = ["NOT_STARTED", "PLAYING", "COMPLETED", "ON_HOLD"];
let toastTimer;
let gameRecords = [];
let playerRecords = [];
let sessionRecords = [];

const escapeHtml = (value) => String(value ?? "").replace(/[&<>"']/g, (character) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
})[character]);

async function api(path, options = {}) {
    const response = await fetch(path, {
        ...options,
        headers: { "Content-Type": "application/json", ...(options.headers || {}) }
    });
    const data = response.status === 204 ? null : await response.json().catch(() => null);
    if (!response.ok) {
        throw new Error(data?.error || `Request failed (${response.status}).`);
    }
    return data;
}

function setLoading(active) {
    if (loading) loading.hidden = !active;
}

function notify(message, error = false) {
    toast.textContent = message;
    toast.classList.toggle("error", error);
    toast.classList.add("visible");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toast.classList.remove("visible"), 3200);
}

async function withLoading(operation) {
    setLoading(true);
    try {
        return await operation();
    } finally {
        setLoading(false);
    }
}

function localDateString(date) {
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${date.getFullYear()}-${month}-${day}`;
}

function statusLabel(status) {
    return String(status || "").toLowerCase().replaceAll("_", " ");
}

function statusClass(status) {
    return status === "PLAYING" ? "badge-playing"
        : status === "COMPLETED" ? "badge-completed"
            : status === "ON_HOLD" ? "badge-on-hold" : "";
}

function minutesLabel(minutes) {
    const value = Number(minutes || 0);
    const hours = Math.floor(value / 60);
    const remaining = value % 60;
    return hours ? `${hours}h ${remaining}m` : `${remaining}m`;
}

function initials(name) {
    return String(name || "?").trim().split(/\s+/).slice(0, 2).map((part) => part[0] || "").join("").toUpperCase();
}

function gameCover(title) {
    return escapeHtml(String(title || "VG").split(/\s+/).slice(0, 2).map((part) => part[0] || "").join("").toUpperCase());
}

function emptyMessage(message) {
    return `<div class="empty-state">${escapeHtml(message)}</div>`;
}

function dialog(id) {
    return document.getElementById(id);
}

function openDialog(element) {
    if (!element.open) element.showModal();
}

async function loadDashboard() {
    const data = await withLoading(() => api("api/dashboard"));
    const stats = [
        ["Games in library", data.totalGames, "▣", "Your complete collection"],
        ["Registered players", data.totalPlayers, "♙", "People in your library"],
        ["Gaming sessions", data.totalSessions, "◷", "Sessions recorded"],
        ["Total playtime", `${Math.floor(data.totalMinutesPlayed / 60)}h`, "⌁", `${data.totalMinutesPlayed % 60} minutes extra`]
    ];
    document.getElementById("dashboard-stats").innerHTML = stats.map(([title, value, icon, caption]) =>
        `<article class="stat-card"><div class="stat-top"><span>${title}</span><span class="stat-icon">${icon}</span></div><strong class="stat-value">${escapeHtml(value)}</strong><p class="stat-caption">${escapeHtml(caption)}</p></article>`
    ).join("");

    const statusRows = [
        ["Completed", data.completedGames, "completed"],
        ["Playing", data.currentlyPlaying, "playing"],
        ["On hold", data.onHoldGames, "hold"],
        ["Not started", Math.max(0, data.totalGames - data.completedGames - data.currentlyPlaying - data.onHoldGames), "not-started"]
    ];
    document.getElementById("status-summary").innerHTML = statusRows.map(([name, count, style]) => {
        const width = data.totalGames ? Math.round(count / data.totalGames * 100) : 0;
        return `<div class="status-row"><span>${name}</span><div class="status-track"><div class="status-fill ${style}" style="width:${width}%"></div></div><strong>${count}</strong></div>`;
    }).join("") || emptyMessage("Add games to track your progress.");

    const maxMinutes = Math.max(1, ...data.activity.map((item) => item.minutesPlayed));
    const activityByDate = new Map(data.activity.map((item) => [item.date, item]));
    const activityDates = Array.from({ length: 7 }, (_, index) => {
        const date = new Date();
        date.setDate(date.getDate() - (6 - index));
        return localDateString(date);
    });
    document.getElementById("activity-chart").innerHTML = activityDates.map((date) => {
        const entry = activityByDate.get(date);
        const minutes = entry?.minutesPlayed || 0;
        const height = minutes ? Math.max(8, Math.round(minutes / maxMinutes * 100)) : 3;
        return `<div class="activity-column"><div class="activity-bar-track" title="${minutesLabel(minutes)} played"><div class="activity-bar" style="height:${height}%"></div></div><span>${new Date(`${date}T12:00:00`).toLocaleDateString(undefined, { weekday: "short" })}</span></div>`;
    }).join("");

    document.getElementById("recent-games").innerHTML = data.recentGames.length ? data.recentGames.map((game) =>
        `<div class="compact-game"><div class="game-cover">${gameCover(game.title)}</div><div class="compact-game-info"><strong>${escapeHtml(game.title)}</strong><span>${escapeHtml(game.platform)} · ${game.releaseYear}</span></div><span class="badge ${statusClass(game.status)}">${escapeHtml(statusLabel(game.status))}</span></div>`
    ).join("") : emptyMessage("Your library is empty. Add your first game to get started.");

    document.getElementById("most-played").innerHTML = data.mostPlayedGames.length ? data.mostPlayedGames.map((game, index) =>
        `<div class="rank-item"><span class="rank-number">0${index + 1}</span><span class="rank-title">${escapeHtml(game.title)}</span><span class="rank-time">${minutesLabel(game.durationMinutes)}</span></div>`
    ).join("") : emptyMessage("Recorded sessions will appear here.");
}

async function loadGames() {
    const params = new URLSearchParams();
    const query = document.getElementById("game-search").value.trim();
    const genre = document.getElementById("genre-filter").value;
    const platform = document.getElementById("platform-filter").value;
    const status = document.getElementById("status-filter").value;
    if (query) params.set("q", query);
    if (genre) params.set("genre", genre);
    if (platform) params.set("platform", platform);
    if (status) params.set("status", status);
    gameRecords = await withLoading(() => api(`api/games?${params}`));
    renderGames();
}

async function initGames() {
    const all = await withLoading(() => api("api/games"));
    setOptions(document.getElementById("genre-filter"), [...new Set(all.map((game) => game.genre))].sort(), "All genres");
    setOptions(document.getElementById("platform-filter"), [...new Set(all.map((game) => game.platform))].sort(), "All platforms");
    await loadGames();
}

function setOptions(select, values, placeholder) {
    const selected = select.value;
    select.innerHTML = `<option value="">${escapeHtml(placeholder)}</option>` + values.map((value) =>
        `<option value="${escapeHtml(value)}">${escapeHtml(value)}</option>`
    ).join("");
    if (values.includes(selected)) select.value = selected;
}

function renderGames() {
    const root = document.getElementById("game-grid");
    if (!gameRecords.length) {
        root.innerHTML = emptyMessage("No games match those filters. Try another search or add a game.");
        return;
    }
    root.innerHTML = gameRecords.map((game) =>
        `<article class="game-card"><div class="game-card-head"><h2>${escapeHtml(game.title)}</h2><span class="badge ${statusClass(game.status)}">${escapeHtml(statusLabel(game.status))}</span></div><p class="game-meta">${escapeHtml(game.genre)} · ${escapeHtml(game.platform)}<br>${escapeHtml(game.developer)} · ${game.releaseYear}</p><div class="game-card-bottom"><span class="rating">${game.rating == null ? "Not rated" : `★ ${escapeHtml(game.rating)} / 10`}</span><div class="card-actions"><button class="button button-quiet" data-action="game-edit" data-id="${game.id}">Edit</button><button class="button button-quiet button-danger" data-action="game-delete" data-id="${game.id}">Delete</button></div></div></article>`
    ).join("");
}

function openGameForm(game = null) {
    const form = document.getElementById("game-form");
    form.reset();
    form.dataset.id = game?.id || "";
    document.getElementById("game-dialog-title").textContent = game ? "Edit game" : "Add a game";
    for (const [key, value] of Object.entries(game || {})) {
        if (form.elements.namedItem(key)) form.elements.namedItem(key).value = value ?? "";
    }
    openDialog(dialog("game-dialog"));
    form.elements.title.focus();
}

async function loadPlayers() {
    const query = document.getElementById("player-search").value.trim();
    const params = new URLSearchParams();
    if (query) params.set("q", query);
    playerRecords = await withLoading(() => api(`api/players?${params}`));
    renderPlayers();
}

function renderPlayers() {
    document.getElementById("player-count").textContent = `${playerRecords.length} ${playerRecords.length === 1 ? "player" : "players"}`;
    const root = document.getElementById("player-list");
    if (!playerRecords.length) {
        root.innerHTML = emptyMessage("No players found. Add a player to start tracking sessions.");
        return;
    }
    root.innerHTML = playerRecords.map((player) =>
        `<article class="player-card"><div class="player-card-top"><div class="avatar">${escapeHtml(initials(player.playerName))}</div><div><h2>${escapeHtml(player.playerName)}</h2><p>${escapeHtml(player.email)}</p></div></div><div class="player-details"><span>Registered</span><span>${escapeHtml(player.registrationDate)}</span></div><div class="player-card-actions"><button class="button button-quiet" data-action="player-edit" data-id="${player.id}">Edit</button><button class="button button-quiet button-danger" data-action="player-delete" data-id="${player.id}">Delete</button></div></article>`
    ).join("");
}

function openPlayerForm(player = null) {
    const form = document.getElementById("player-form");
    form.reset();
    form.dataset.id = player?.id || "";
    document.getElementById("player-dialog-title").textContent = player ? "Edit player" : "Add a player";
    if (player) {
        form.elements.playerName.value = player.playerName;
        form.elements.email.value = player.email;
    }
    openDialog(dialog("player-dialog"));
    form.elements.playerName.focus();
}

async function loadSessionOptions() {
    [playerRecords, gameRecords] = await withLoading(() => Promise.all([api("api/players"), api("api/games")]));
    const filter = document.getElementById("session-player-filter");
    setOptions(filter, playerRecords.map((player) => String(player.id)), "All players");
    [...filter.options].slice(1).forEach((option) => {
        const player = playerRecords.find((item) => String(item.id) === option.value);
        option.textContent = player.playerName;
    });
}

async function loadSessions() {
    const playerId = document.getElementById("session-player-filter").value;
    const params = new URLSearchParams();
    if (playerId) params.set("playerId", playerId);
    sessionRecords = await withLoading(() => api(`api/sessions?${params}`));
    renderSessions();
}

function renderSessions() {
    document.getElementById("session-count").textContent = `${sessionRecords.length} ${sessionRecords.length === 1 ? "session" : "sessions"}`;
    const root = document.getElementById("session-table");
    if (!sessionRecords.length) {
        root.innerHTML = `<tr><td colspan="8">${emptyMessage("No sessions yet. Record your first play session.")}</td></tr>`;
        return;
    }
    root.innerHTML = sessionRecords.map((session) =>
        `<tr><td><strong>${escapeHtml(session.gameTitle)}</strong></td><td>${escapeHtml(session.playerName)}</td><td>${escapeHtml(session.sessionDate)}</td><td>${escapeHtml(session.startTime.slice(0, 5))}</td><td>${session.endTime ? escapeHtml(session.endTime.slice(0, 5)) : "—"}</td><td>${session.durationMinutes == null ? '<span class="badge badge-playing">In progress</span>' : minutesLabel(session.durationMinutes)}</td><td>${escapeHtml(session.notes || "—")}</td><td><div class="table-actions"><button class="button button-quiet" data-action="session-edit" data-id="${session.id}">Edit</button><button class="button button-quiet button-danger" data-action="session-delete" data-id="${session.id}">×</button></div></td></tr>`
    ).join("");
}

function openSessionForm(session = null) {
    if (!playerRecords.length || !gameRecords.length) {
        notify("Add at least one player and game before recording a session.", true);
        return;
    }
    const form = document.getElementById("session-form");
    form.reset();
    form.dataset.id = session?.id || "";
    document.getElementById("session-dialog-title").textContent = session ? "Edit session" : "Record a session";
    fillSelect(form.elements.playerId, playerRecords.map((player) => [player.id, player.playerName]), "Choose a player");
    fillSelect(form.elements.gameId, gameRecords.map((game) => [game.id, game.title]), "Choose a game");
    form.elements.sessionDate.value = session?.sessionDate || localDateString(new Date());
    form.elements.startTime.value = session?.startTime?.slice(0, 5) || new Date().toTimeString().slice(0, 5);
    form.elements.endTime.value = session?.endTime?.slice(0, 5) || "";
    form.elements.notes.value = session?.notes || "";
    if (session) {
        form.elements.playerId.value = session.playerId;
        form.elements.gameId.value = session.gameId;
    }
    updateDurationPreview();
    openDialog(dialog("session-dialog"));
}

function fillSelect(select, values, placeholder) {
    select.innerHTML = `<option value="">${escapeHtml(placeholder)}</option>` + values.map(([value, label]) =>
        `<option value="${escapeHtml(value)}">${escapeHtml(label)}</option>`
    ).join("");
}

function updateDurationPreview() {
    const form = document.getElementById("session-form");
    const start = form.elements.startTime.value;
    const end = form.elements.endTime.value;
    const preview = document.getElementById("duration-preview");
    if (!start || !end) {
        preview.textContent = "Leave the end time blank for a session in progress.";
        return;
    }
    const toMinutes = (time) => Number(time.slice(0, 2)) * 60 + Number(time.slice(3, 5));
    const duration = (toMinutes(end) - toMinutes(start) + 1440) % 1440;
    preview.textContent = `Calculated duration: ${minutesLabel(duration)}`;
}

async function initStatistics() {
    const [data, players] = await withLoading(() => Promise.all([api("api/dashboard"), api("api/players")]));
    playerRecords = players;
    document.getElementById("statistics-summary").innerHTML = [
        ["Total playtime", minutesLabel(data.totalMinutesPlayed), "Across all recorded sessions"],
        ["Games completed", data.completedGames, "Marked complete in your library"],
        ["Currently playing", data.currentlyPlaying, "Games in progress"],
        ["Sessions recorded", data.totalSessions, "Including active sessions"]
    ].map(([label, value, caption]) =>
        `<article class="stat-card"><div class="stat-top">${label}</div><strong class="stat-value">${escapeHtml(value)}</strong><p class="stat-caption">${escapeHtml(caption)}</p></article>`
    ).join("");
    fillSelect(document.getElementById("statistics-player"), players.map((player) => [player.id, player.playerName]), "Choose a player");
    document.getElementById("statistics-most-played").innerHTML = data.mostPlayedGames.length
        ? data.mostPlayedGames.map((game, index) => `<div class="rank-item"><span class="rank-number">0${index + 1}</span><span class="rank-title">${escapeHtml(game.title)}</span><span class="rank-time">${minutesLabel(game.durationMinutes)}</span></div>`).join("")
        : emptyMessage("Record sessions to build your playtime rankings.");
}

async function loadPlayerStatistics(playerId) {
    const root = document.getElementById("player-statistics");
    if (!playerId) {
        root.className = "empty-state";
        root.textContent = "Choose a player to view playtime and session history.";
        return;
    }
    try {
        const data = await withLoading(() => api(`api/dashboard?playerId=${encodeURIComponent(playerId)}`));
        const player = playerRecords.find((item) => String(item.id) === String(data.playerId));
        root.className = "";
        root.innerHTML = `<div class="player-stat-heading"><strong>${minutesLabel(data.totalMinutesPlayed)}</strong><span class="muted">total playtime for ${escapeHtml(player?.playerName || "player")}</span></div>` + (data.history.length
            ? `<div class="table-scroll"><table><thead><tr><th>Game</th><th>Date</th><th>Start</th><th>Duration</th></tr></thead><tbody>${data.history.map((session) => `<tr><td><strong>${escapeHtml(session.gameTitle)}</strong></td><td>${escapeHtml(session.sessionDate)}</td><td>${escapeHtml(session.startTime.slice(0, 5))}</td><td>${session.durationMinutes == null ? "In progress" : minutesLabel(session.durationMinutes)}</td></tr>`).join("")}</tbody></table></div>`
            : emptyMessage("This player has no recorded sessions yet."));
    } catch (error) {
        root.className = "empty-state";
        root.textContent = error.message;
    }
}

async function submitGame(form) {
    const payload = Object.fromEntries(new FormData(form));
    payload.releaseYear = Number(payload.releaseYear);
    payload.rating = payload.rating ? Number(payload.rating) : null;
    const id = form.dataset.id;
    await api(id ? `api/games/${id}` : "api/games", {
        method: id ? "PUT" : "POST", body: JSON.stringify(payload)
    });
    dialog("game-dialog").close();
    notify(id ? "Game updated." : "Game added to your library.");
    await initGames();
}

async function submitPlayer(form) {
    const payload = Object.fromEntries(new FormData(form));
    const id = form.dataset.id;
    await api(id ? `api/players/${id}` : "api/players", {
        method: id ? "PUT" : "POST", body: JSON.stringify(payload)
    });
    dialog("player-dialog").close();
    notify(id ? "Player updated." : "Player added.");
    await loadPlayers();
}

async function submitSession(form) {
    const payload = Object.fromEntries(new FormData(form));
    payload.playerId = Number(payload.playerId);
    payload.gameId = Number(payload.gameId);
    payload.endTime = payload.endTime || null;
    const id = form.dataset.id;
    await api(id ? `api/sessions/${id}` : "api/sessions", {
        method: id ? "PUT" : "POST", body: JSON.stringify(payload)
    });
    dialog("session-dialog").close();
    notify(id ? "Session updated." : "Session recorded.");
    await loadSessions();
}

async function handleClick(event) {
    const button = event.target.closest("[data-action]");
    if (!button) return;
    const { action, id } = button.dataset;
    if (action === "close-dialog") {
        button.closest("dialog").close();
    } else if (action === "game-create") {
        openGameForm();
    } else if (action === "game-edit") {
        const game = gameRecords.find((item) => String(item.id) === id) || await api(`api/games/${id}`);
        openGameForm(game);
    } else if (action === "game-delete") {
        const game = gameRecords.find((item) => String(item.id) === id);
        if (confirm(`Delete ${game?.title || "this game"}? Games with recorded sessions cannot be deleted.`)) {
            await api(`api/games/${id}`, { method: "DELETE" });
            notify("Game deleted.");
            await initGames();
        }
    } else if (action === "player-create") {
        openPlayerForm();
    } else if (action === "player-edit") {
        const player = playerRecords.find((item) => String(item.id) === id) || await api(`api/players/${id}`);
        openPlayerForm(player);
    } else if (action === "player-delete") {
        const player = playerRecords.find((item) => String(item.id) === id);
        if (confirm(`Delete ${player?.playerName || "this player"}? Players with session history cannot be deleted.`)) {
            await api(`api/players/${id}`, { method: "DELETE" });
            notify("Player deleted.");
            await loadPlayers();
        }
    } else if (action === "session-create") {
        openSessionForm();
    } else if (action === "session-edit") {
        const session = sessionRecords.find((item) => String(item.id) === id) || await api(`api/sessions/${id}`);
        openSessionForm(session);
    } else if (action === "session-delete") {
        if (confirm("Delete this play session?")) {
            await api(`api/sessions/${id}`, { method: "DELETE" });
            notify("Session deleted.");
            await loadSessions();
        }
    }
}

document.addEventListener("click", (event) => {
    handleClick(event).catch((error) => notify(error.message, true));
});

document.addEventListener("submit", (event) => {
    const form = event.target.closest("[data-form]");
    if (!form) return;
    event.preventDefault();
    const operation = form.dataset.form === "game" ? submitGame(form)
        : form.dataset.form === "player" ? submitPlayer(form)
            : submitSession(form);
    operation.catch((error) => notify(error.message, true));
});

let searchTimer;
document.getElementById("game-search")?.addEventListener("input", () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => loadGames().catch((error) => notify(error.message, true)), 250);
});
["genre-filter", "platform-filter", "status-filter"].forEach((id) =>
    document.getElementById(id)?.addEventListener("change", () => loadGames().catch((error) => notify(error.message, true)))
);
document.getElementById("player-search")?.addEventListener("input", () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => loadPlayers().catch((error) => notify(error.message, true)), 250);
});
document.getElementById("session-player-filter")?.addEventListener("change", () =>
    loadSessions().catch((error) => notify(error.message, true))
);
document.getElementById("statistics-player")?.addEventListener("change", (event) =>
    loadPlayerStatistics(event.target.value)
);
document.getElementById("session-form")?.addEventListener("input", updateDurationPreview);

(async function initialize() {
    if (page === "dashboard") await loadDashboard();
    else if (page === "games") await initGames();
    else if (page === "players") await loadPlayers();
    else if (page === "sessions") {
        await loadSessionOptions();
        await loadSessions();
    } else if (page === "statistics") await initStatistics();
})().catch((error) => notify(error.message || "Could not load this page.", true));
